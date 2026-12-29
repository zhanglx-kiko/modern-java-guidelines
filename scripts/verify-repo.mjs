import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { buildQualityScope, checkQualityScope, trackedAndVisibleFiles } from './quality-scan-scope.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(__dirname, '..');
const withSite = process.argv.includes('--with-site');
const qualityScopeOnly = process.argv.includes('--quality-scan-scope');

const errors = [];
function fail(msg) {
  errors.push(msg);
}

// 1. 校验仓库受管文本文件的 UTF-8 无 BOM、换行符与末尾换行（遵循 .editorconfig）
const BINARY_EXTS = new Set([
  '.png',
  '.jpg',
  '.jpeg',
  '.gif',
  '.webp',
  '.ico',
  '.zip',
  '.jar',
  '.gz',
  '.pdf',
  '.woff',
  '.woff2',
  '.ttf',
  '.otf',
  '.mp4'
]);
const CRLF_EXTS = new Set(['.bat', '.cmd']);

const rawPaths = trackedAndVisibleFiles();
const visibleGitPaths = new Set(rawPaths);

// Only code-quality scanners consume this list. Secret, license and supply-chain
// scans keep independent coverage, and text checks below use all visible paths.
try {
  const scope = buildQualityScope(rawPaths);
  checkQualityScope(scope);
  for (const rel of [
    'module-a/target/generated/Leaked.java',
    'module-a/.codex/generated/Leaked.java',
    'module-a/build/generated/Leaked.java',
    'module-a/candidate-1/src/Leaked.java'
  ]) {
    try {
      checkQualityScope({ roots: ['module-a'], files: [rel] });
      fail(`[QualityScan] Excluded artifact entered scope under custom root: ${rel}`);
    } catch (error) {
      if (!String(error.message).startsWith('Quality scan contains excluded or out-of-root files:')) {
        fail(`[QualityScan] Unexpected custom-root exclusion check error for ${rel}: ${error.message}`);
      }
    }
  }
  for (const [root, rel] of [
    ['src', 'src/build/com/example/Build.java'],
    ['src', 'src/target/com/example/Target.java'],
    ['module-a/src', 'module-a/src/build/com/example/Build.java'],
    ['module-a/src', 'module-a/src/target/com/example/Target.java']
  ]) {
    try {
      checkQualityScope({ roots: [root], files: [rel] });
    } catch (error) {
      fail('[QualityScan] Legitimate source package was excluded under ' + root + ': ' + rel + ' (' + error.message + ')');
    }
  }
  const teachingViolationPrefix = 'examples/src/main/java/com/lingxiao/guidelines/violations/';
  if (scope.files.some((rel) => rel.startsWith(teachingViolationPrefix))) {
    fail('[QualityScan] Teaching violation examples entered the default quality scan scope');
  }
  if (qualityScopeOnly) {
    console.log(JSON.stringify(scope, null, 2));
  } else {
    console.log(`✓ Quality scan scope: ${scope.files.length} files under ${scope.roots.join(', ')}`);
  }
} catch (error) {
  if (qualityScopeOnly) {
    console.error(`[QualityScan] ${error.message}`);
    process.exitCode = 1;
  } else {
    fail(`[QualityScan] ${error.message}`);
  }
}
if (qualityScopeOnly) {
  // Allow stdout to drain even when the file list is larger than a pipe buffer.
  await new Promise((resolve) => process.stdout.write('', resolve));
  process.exit(process.exitCode ?? 0);
}

const utf8 = new TextDecoder('utf-8', { fatal: true });
let checkedTextFiles = 0;
for (const relPath of rawPaths) {
  const fullPath = path.join(repoRoot, relPath);
  if (!fs.existsSync(fullPath) || !fs.statSync(fullPath).isFile()) continue;
  const ext = path.extname(relPath).toLowerCase();
  if (BINARY_EXTS.has(ext)) continue;

  const buf = fs.readFileSync(fullPath);
  if (buf.length >= 2 && ((buf[0] === 0xff && buf[1] === 0xfe) || (buf[0] === 0xfe && buf[1] === 0xff))) {
    fail(`[Encoding] UTF-16 BOM detected in file: ${relPath}`);
    continue;
  }
  // 若前 8KB 含 NUL 字节则视为未登记扩展名的二进制文件并跳过文本换行检查
  if (buf.subarray(0, 8192).includes(0x00)) continue;

  checkedTextFiles++;
  if (buf.length >= 3 && buf[0] === 0xef && buf[1] === 0xbb && buf[2] === 0xbf) {
    fail(`[Encoding] UTF-8 BOM detected in text file: ${relPath}`);
  }
  let text;
  try {
    text = utf8.decode(buf);
  } catch {
    fail(`[Encoding] Invalid UTF-8 in text file: ${relPath}`);
    continue;
  }
  const replacement = text.indexOf('\uFFFD');
  if (replacement !== -1) {
    const line = text.slice(0, replacement).split('\n').length;
    fail(`[Encoding] U+FFFD replacement character in text file: ${relPath}:${line}`);
  }
  if (CRLF_EXTS.has(ext)) {
    const withoutCrLf = text.replace(/\r\n/g, '');
    if (withoutCrLf.includes('\r') || withoutCrLf.includes('\n')) {
      fail(`[EOL] CRLF-only file contains a bare CR or LF: ${relPath}`);
    }
  } else if (text.includes('\r')) {
    fail(`[EOL] CR detected in LF-only file: ${relPath}`);
  }
  if (text.length > 0 && !text.endsWith('\n')) {
    fail(`[EOF] Missing final newline: ${relPath}`);
  }
}
console.log(`✓ Checked encoding & line endings across ${checkedTextFiles} text files`);

// 2. 从手册正文动态提取权威版本号，校验规则编号唯一性与全仓核心版本标识对齐
const manualPath = path.join(repoRoot, '现代 Java 开发手册（凌霄版）.md');
const manualText = fs.readFileSync(manualPath, 'utf8');
const verMatch = manualText.match(/^\*\s+\*\*文档版本\*\*：v(\d+\.\d+\.\d+)/m);
if (!verMatch) {
  fail('[Version] Failed to extract authoritative version from 现代 Java 开发手册（凌霄版）.md');
}
const expectedVer = verMatch ? verMatch[1] : '2.4.5';
const escapedVer = expectedVer.replace(/\./g, '\\.');

const levels = new Map([['强制', 'Mandatory'], ['推荐', 'Recommended'], ['参考', 'Reference']]);
const scopes = new Map([['全版本', 'All'], ['版本分级', 'Versioned'], ['JDK 8', 'JDK 8'],
  ['JDK 21', 'JDK 21'], ['JDK 21+', 'JDK 21+'], ['JDK 25', 'JDK 25']]);
const manualRules = new Map();
let manualFence = null;
for (const line of manualText.split('\n')) {
  const fence = line.match(/^\s*(`{3,}|~{3,})/);
  if (fence) {
    if (!manualFence) manualFence = fence[1];
    else if (fence[1][0] === manualFence[0] && fence[1].length >= manualFence.length && line.trim() === fence[1]) {
      manualFence = null;
    }
    continue;
  }
  if (manualFence) continue;
  const [, id, suffix] = line.match(/^\s*\d+\.\s+\*\*\[([A-Z]+-\d+)\](.*)$/) ?? [];
  if (!id) continue;
  if (manualRules.has(id)) fail(`[Manual] Duplicate rule ID found: ${id}`);
  const [, level, scope] = suffix.match(/^【([^】]+)】\*\*\s*`\[([^\]]+)\]`/) || [];
  if (!levels.has(level) || !scopes.has(scope)) fail(`[Manual] Invalid level or JDK scope for ${id}`);
  manualRules.set(id, { level: levels.get(level), scope: scopes.get(scope) });
}
const seenRules = new Set(manualRules.keys());
if (manualText.includes('modern-java-manual-lingxiao.md')) {
  fail('[Manual] Stale filename reference modern-java-manual-lingxiao.md found in manual');
}

const upgradeChecklist = `docs/upgrade-v${expectedVer}.md`;
const versionChecks = [
  [upgradeChecklist, new RegExp(`^# [^\\n]*?v${escapedVer}(?![.\\d])[^\\n]*\\n+[^\\n]*?《现代 Java 开发手册（凌霄版）》\\s*v${escapedVer}(?![.\\d])`)],
  ['evals/ai-usage/README.md', new RegExp(`^# [^\\n]+\\n+[^\\n]*?《现代 Java 开发手册（凌霄版）》\\s*v${escapedVer}(?![.\\d])`)],
  ['现代 Java 开发手册（凌霄版）.md', new RegExp(`v${escapedVer}`)],
  ['README.md', new RegExp(`v${escapedVer}`)],
  ['README_EN.md', new RegExp(`v${escapedVer}`)],
  ['examples/pom.xml', new RegExp(`<version>${escapedVer}</version>`)],
  ['site/package.json', new RegExp(`"version":\\s*"${escapedVer}"`)],
  ['site/index.md', new RegExp(`v${escapedVer}`)],
  ['site/getting-started.md', new RegExp(`v${escapedVer}`)],
  ['site/en/index.md', new RegExp(`v${escapedVer}`)],
  ['site/en/getting-started.md', new RegExp(`v${escapedVer}`)],
  ['site/en/rule-reference.md', new RegExp(`v${escapedVer}`)],
  ['site/.vitepress/config.mts', new RegExp(`releases/tag/v${escapedVer}`)],
  ['skills/modern-java-guidelines/SKILL.md', new RegExp(`v${escapedVer}`)],
  ['ai/AGENTS.md', new RegExp(`v${escapedVer}`)],
  ['ai/AGENTS.en.md', new RegExp(`v${escapedVer}`)],
  ['ai/CLAUDE.md', new RegExp(`v${escapedVer}`)],
  ['ai/.cursor/rules/lingxiao-java.mdc', new RegExp(`v${escapedVer}`)],
  ['ai/.cursor/rules/lingxiao-java.en.mdc', new RegExp(`v${escapedVer}`)],
  ['ai/.junie/guidelines.md', new RegExp(`v${escapedVer}`)],
  ['ai/.github/copilot-instructions.md', new RegExp(`v${escapedVer}`)]
];
for (const [rel, pattern] of versionChecks) {
  if (!fs.existsSync(path.join(repoRoot, rel))) {
    fail(`[Version] Missing required version file: ${rel}`);
    continue;
  }
  if (!visibleGitPaths.has(rel)) {
    fail(`[Git] Required file "${rel}" is ignored by Git (check .gitignore / global gitignore)`);
  }
  const txt = fs.readFileSync(path.join(repoRoot, rel), 'utf8');
  if (['README.md', 'README_EN.md', 'site/getting-started.md', 'site/en/getting-started.md'].includes(rel)) {
    const links = [...txt.matchAll(/\[([^\]\n]+)\]\((?:\.\/|https:\/\/github\.com\/zhanglx-kiko\/modern-java-guidelines\/blob\/main\/)(docs\/upgrade-v[\d.]+\.md)\)/g)];
    const versionLabel = new RegExp(`\\bv${escapedVer}(?![.\\d])`);
    if (!links.length || links.some(([, label, target]) => target !== upgradeChecklist || !versionLabel.test(label))) {
      fail(`[Version] Expected a v${expectedVer} checklist link to ${upgradeChecklist} in ${rel}`);
    }
  }
  if (!pattern.test(txt)) {
    fail(`[Version] Expected version ${expectedVer} missing or mismatched in ${rel}`);
  }
}

// 规则索引必须对应同一条款、约束等级与版本。摘要含义仍需人工复核。
const enRuleRefPath = path.join(repoRoot, 'site/en/rule-reference.md');
const enRuleRefText = fs.readFileSync(enRuleRefPath, 'utf8');
const advertisedCount = Number(enRuleRefText.match(/^# .*\(All (\d+) Rules\)$/m)?.[1]);
if (seenRules.size < 128 || advertisedCount !== seenRules.size) {
  fail(`[Manual] Found ${seenRules.size} rules, EN heading says ${advertisedCount} (expected at least 128)`);
}
// 核对导航、简介和英文 README 中公开的规则数。
for (const rel of ['README_EN.md', 'site/.vitepress/config.mts', 'site/en/index.md',
  'site/en/getting-started.md', 'site/en/rule-reference.md']) {
  const text = fs.readFileSync(path.join(repoRoot, rel), 'utf8');
  const counts = [...text.matchAll(/(?:Rule Reference \((?:All )?|\ball |\*\*)(\d+)(?=\)| (?:engineering )?rules\b)|(\d+)-rule\b/gi)];
  if (!counts.length || counts.some((match) => Number(match[1] ?? match[2]) !== seenRules.size)) {
    fail(`[Manual] Expected ${seenRules.size} rules in ${rel}`);
  }
}
const recoveryRules = ['CON-11', 'TXN-06', 'TXN-07', 'TST-07'];
const appendix = manualText.split(/^## 附录/m)[1] ?? '';
if (!appendix.includes('[SDK-02]') ||
    !fs.readFileSync(path.join(repoRoot, 'skills/modern-java-guidelines/references/ai-guardrails-and-gates.md'), 'utf8').includes('[SDK-02]')) {
  fail('[Manual] Missing SDK-02 in the appendix or its Skill slice');
}
const delivery = manualText.split('**[AGT-06]')[1]?.split('**[AGT-07]')[0] ?? '';
for (const id of recoveryRules) {
  if (manualRules.get(id)?.level !== 'Mandatory' || manualRules.get(id)?.scope !== 'All' ||
      !appendix.includes(`[${id}]`) || !delivery.includes(`[${id}]`)) {
    fail(`[Manual] Expected mandatory all-version rule ${id} in the manual, AGT-06 and appendix`);
  }
}
for (const [rel] of versionChecks) {
  if (!rel.startsWith('ai/') && !rel.startsWith('skills/')) continue;
  const text = fs.readFileSync(path.join(repoRoot, rel), 'utf8');
  for (const id of [...recoveryRules, 'ARC-01', 'AGT-09', 'GATE-01']) {
    if (!text.includes(`[${id}]`)) fail(`[Agent] Missing ${id} in ${rel}`);
  }
  const checklist = text.split(/^#{1,6} /m).find((section) => /^[^\n]*\[AGT-06\]/.test(section));
  if (!checklist?.includes('[TST-07]')) {
    fail(`[Agent] Missing TST-07 in the delivery checklist of ${rel}`);
  }
}
const seenEnRules = new Set();
for (const [, id, tail] of enRuleRefText.matchAll(/^\|\s*\[\*\*\[([A-Z]+-\d+)\]\*\*\](.*)$/gm)) {
  if (seenEnRules.has(id)) fail(`[EN Rule Ref] Duplicate rule ID: ${id}`);
  seenEnRules.add(id);
  const rule = manualRules.get(id);
  if (!rule) {
    fail(`[EN Rule Ref] Unknown rule ID: ${id}`);
    continue;
  }
  const [, anchor, level, scope] = tail.match(/^\(\/guide\/[^#)]+#([^)]+)\)\s*\|\s*(\w+)\s*\|\s*`([^`]+)`\s*\|/) || [];
  if (anchor !== id.toLowerCase() || level !== rule.level || scope !== rule.scope) {
    fail(`[EN Rule Ref] ${id} must link to #${id.toLowerCase()} and use ${rule.level} / ${rule.scope}`);
  }
}
for (const id of seenRules) {
  if (!seenEnRules.has(id)) fail(`[EN Rule Ref] Missing rule: ${id}`);
}

// 各独立入口都要在 JDK 11 白名单中明确放行 copyOf，不能仅在 record 示例中使用它。
const whitelistFiles = versionChecks.map(([rel]) => rel).filter((rel) =>
  rel.startsWith('ai/') || rel.startsWith('skills/') || rel.startsWith('README') ||
  rel.endsWith('getting-started.md') || rel === path.basename(manualPath));
for (const rel of whitelistFiles) {
  const text = fs.readFileSync(path.join(repoRoot, rel), 'utf8');
  const whitelist = text.split('\n').find((line) => line.includes('`JDK 11+`') && line.includes('`List/Set/Map.of`'));
  if (!whitelist?.split('`JDK 17`')[0].includes('`List/Set/Map.copyOf`')) {
    fail(`[Whitelist] Missing JDK 11+ List/Set/Map.copyOf in ${rel}`);
  }
}

// §7.3 的完整文件按顺序与实际编译的源码逐一比对。只忽略代码围栏旁的空白。
const sampleFiles = ['ApplyCouponCmd.java', 'CouponApplyResult.java', 'OrderCouponApplicationService.java'];
const sample = manualText.match(/^### 7\.3 [^\n]*\n([\s\S]*?)^### 7\.4 /m)?.[1] || '';
const blocks = [...sample.matchAll(/^```java\n\/\/ === File (\d+): (\w+\.java) [^\n]*\n([\s\S]*?)^```$/gm)];
if (blocks.length !== sampleFiles.length) fail(`[Samples] Expected ${sampleFiles.length} complete files in §7.3`);
for (const [index, file] of sampleFiles.entries()) {
  const [, number, name, source] = blocks[index] || [];
  const rel = `examples/src/main/java/com/lingxiao/order/application/${file}`;
  if (Number(number) !== index + 1 || name !== file || !visibleGitPaths.has(rel) ||
      source?.trim() !== fs.readFileSync(path.join(repoRoot, rel), 'utf8').trim()) {
    fail(`[Samples] §7.3 File ${index + 1} must match ${rel}`);
  }
}
console.log(
  `✓ Checked ${seenRules.size} rule IDs, levels, scopes & anchors, ${whitelistFiles.length} JDK whitelists, ` +
  `${blocks.length} Java samples & version v${expectedVer} alignment across ${versionChecks.length} files`
);

// 规则路由索引必须落到现有规则与参考切片，且保持体积上限，避免入口退化为第二套规则源。
const routingRel = 'skills/modern-java-guidelines/rule-routing.md';
const routingPath = path.join(repoRoot, routingRel);
if (!visibleGitPaths.has(routingRel)) fail(`[Routing] Missing tracked route index: ${routingRel}`);
const routingText = fs.readFileSync(routingPath, 'utf8');
const routingBytes = Buffer.byteLength(routingText, 'utf8');
if (routingBytes > 12 * 1024) fail(`[Routing] ${routingRel} exceeds 12 KiB (${routingBytes} bytes)`);
const routeRuleIds = new Set([...routingText.matchAll(/\[([A-Z]+-\d+)\]/g)].map((m) => m[1]));
for (const id of routeRuleIds) {
  if (!seenRules.has(id)) fail(`[Routing] Unknown rule ID in ${routingRel}: ${id}`);
}
const importantRoutedRules = [
  'AGT-03', 'AGT-06', 'AGT-08', 'ARC-01', 'BLD-01', 'CON-08', 'CON-11',
  'DOP-09', 'EXC-01', 'GATE-01', 'NAM-03', 'NUM-02', 'RES-04', 'SEC-01',
  'SDK-02', 'SQL-05', 'TIM-01', 'TST-07', 'TXN-01', 'TXN-04', 'TXN-05', 'TXN-06', 'TXN-07'
];
const routeReferences = [...routingText.matchAll(/`(references\/[A-Za-z0-9_.-]+\.md)`/g)].map((m) => m[1]);
// 每个路由行必须把规则落到定义所在的切片和小节。只检查“规则 ID 存在”会让
// 反模式黑名单或附录中的重复引用遮蔽错误落点，进而让按路由读取的代理找不到正文。
const chineseChapter = new Map([
  ['一', '1'], ['二', '2'], ['三', '3'], ['四', '4'], ['五', '5'],
  ['六', '6'], ['七', '7'], ['八', '8'], ['九', '9'], ['十', '10']
]);
const ruleDefinitions = new Map();
for (const rel of new Set(routeReferences)) {
  const sliceRel = `skills/modern-java-guidelines/${rel}`;
  const slicePath = path.join(repoRoot, sliceRel);
  if (!visibleGitPaths.has(sliceRel) || !fs.existsSync(slicePath)) {
    fail(`[Routing] Missing referenced slice: ${sliceRel}`);
    continue;
  }
  const source = fs.readFileSync(slicePath, 'utf8');
  let section = null;
  for (const line of source.split(/\r?\n/)) {
    const heading = line.match(/^#{2,3}\s+(.+?)\s*$/);
    if (heading) {
      const text = heading[1];
      const numeric = text.match(/^(\d+(?:\.\d+)*)\b/);
      const chapter = text.match(/^第([一二三四五六七八九十]+)章/);
      section = numeric?.[1] ?? (chapter ? chineseChapter.get(chapter[1]) : null) ??
        (text === '工程接入执行标准' ? text : section);
    }
    const rule = line.match(/^\d+\.\s+\*\*\[([A-Z]+-\d+)\]【/);
    if (rule) ruleDefinitions.set(rule[1], { rel, section });
  }
}
const routeTable = routingText.split(/^## 路由表\s*$/m)[1]?.split(/^## /m)[0] ?? '';
const routeTargetLines = routeTable.split(/\r?\n/).filter((line) => line.startsWith('|')).slice(2);
const routeTargetRuleIds = new Set();
const conditionalRuleIds = new Set();
function checkLanding(id, slice, section) {
  const definition = ruleDefinitions.get(id);
  if (!definition) {
    fail(`[Routing] Rule ${id} has no parsed definition`);
  } else if (definition.rel !== slice || !(definition.section === section ||
      (section.includes('.') && definition.section?.startsWith(`${section}.`)))) {
    fail(`[Routing] Rule ${id} is routed to the wrong slice or section: ${slice} §${section}`);
  }
}
for (const line of routeTargetLines) {
  const [, , targetCell = '', conditionCell = ''] = line.split('|');
  for (const match of conditionCell.matchAll(/\[([A-Z]+-\d+)\]/g)) conditionalRuleIds.add(match[1]);
  // 分号隔开的每组规则只对应本组末尾的落点。“同文件”仅继承本行上一组的切片。
  let previousSlice = null;
  for (const group of targetCell.split(/[；;]/)) {
    const target = group.replaceAll('`', '').match(/^\s*((?:\[[A-Z]+-\d+\]\s*)+)[，,]?\s*(references\/[A-Za-z0-9_.-]+\.md|同文件)\s*§\s*([0-9]+(?:\.[0-9]+)*|工程接入执行标准)\s*$/);
    if (!target) {
      fail(`[Routing] Invalid rule group or missing landing: ${group}`);
      continue;
    }
    const [, ids, file, section] = target;
    const slice = file === '同文件' ? previousSlice : file;
    if (!slice) {
      fail(`[Routing] “同文件” appears before a slice in: ${line}`);
      continue;
    }
    previousSlice = slice;
    for (const [, id] of ids.matchAll(/\[([A-Z]+-\d+)\]/g)) {
      routeTargetRuleIds.add(id);
      checkLanding(id, slice, section);
    }
  }
}
if (!routeTargetRuleIds.size) fail(`[Routing] No rule-to-section targets found in ${routingRel}`);
for (const id of importantRoutedRules) {
  if (!routeTargetRuleIds.has(id) && (id === 'SDK-02' || !conditionalRuleIds.has(id))) {
    fail(`[Routing] Important rule ${id} has no route entry`);
  }
}
const conditionIndex = new Map();
let inConditionIndex = false;
for (const line of routingText.split(/\r?\n/)) {
  if (line.trim() === '## 条件展开落点') {
    inConditionIndex = true;
    continue;
  }
  if (inConditionIndex && /^##\s+/.test(line)) inConditionIndex = false;
  if (!inConditionIndex) continue;
  const row = line.match(/^\|\s*(.*?)\s*\|\s*`?(references\/[A-Za-z0-9_.-]+\.md)`?\s*§\s*([0-9]+(?:\.[0-9]+)*|工程接入执行标准)\s*\|/);
  if (!row) continue;
  for (const match of row[1].matchAll(/\[([A-Z]+-\d+)\]/g)) {
    conditionIndex.set(match[1], { slice: row[2], section: row[3] });
  }
}
for (const id of conditionalRuleIds) {
  const target = conditionIndex.get(id);
  if (!target) {
    fail(`[Routing] Conditional rule ${id} has no entry in the condition landing index`);
    continue;
  }
  checkLanding(id, target.slice, target.section);
}
console.log(`✓ Checked rule routing index (${routingBytes} bytes, ${routeRuleIds.size} rule IDs, ${new Set(routeReferences).size} slices, ${conditionalRuleIds.size} conditional rules)`);

// The official Skills upload limit is 25 MB uncompressed. Apply it to the
// shipped skill directory as a repository-level guardrail instead of inventing
// a smaller file-level limit.
const skillRootRel = 'skills/modern-java-guidelines';
const skillBundleBytes = rawPaths
  .filter((rel) => rel === skillRootRel || rel.startsWith(`${skillRootRel}/`))
  .filter((rel) => fs.existsSync(path.join(repoRoot, rel)) && fs.statSync(path.join(repoRoot, rel)).isFile())
  .reduce((sum, rel) => sum + fs.statSync(path.join(repoRoot, rel)).size, 0);
const officialSkillMaxBytes = 25 * 1000 * 1000;
if (skillBundleBytes > officialSkillMaxBytes) {
  fail(`[Skill] ${skillRootRel} exceeds the official 25 MB uncompressed limit (${skillBundleBytes} bytes)`);
}
console.log(`✓ Checked Skill bundle size (${skillBundleBytes} bytes / ${officialSkillMaxBytes} bytes maximum)`);

// 评测题面与夹具必须一一对应，夹具清单中的文件不得漂移或缺失。
const evalRoot = path.join(repoRoot, 'evals/ai-usage');
if (!fs.readFileSync(path.join(evalRoot, 'rubrics/19-jackson-coexistence.md'), 'utf8').includes('[SDK-02]')) {
  fail('[Eval] Missing SDK-02 in rubric 19');
}
const promptDir = path.join(evalRoot, 'prompts');
const fixtureDir = path.join(evalRoot, 'fixtures');
const promptFiles = fs.readdirSync(promptDir).filter((f) => /^\d{2}-.+\.md$/.test(f)).sort();
const fixtureDirs = fs.readdirSync(fixtureDir, { withFileTypes: true })
  .filter((entry) => entry.isDirectory())
  .map((entry) => entry.name)
  .sort();
if (promptFiles.length !== fixtureDirs.length) {
  fail(`[Eval] Prompt/fixture count mismatch: ${promptFiles.length} prompts vs ${fixtureDirs.length} fixtures`);
}
for (const promptFile of promptFiles) {
  const prefix = promptFile.slice(0, 2);
  const fixtureName = fixtureDirs.find((name) => name.startsWith(`${prefix}-`));
  if (!fixtureName) {
    fail(`[Eval] Missing fixture for prompt ${promptFile}`);
    continue;
  }
  const manifestRel = `evals/ai-usage/fixtures/${fixtureName}/fixture-manifest.json`;
  const manifestPath = path.join(repoRoot, manifestRel);
  if (!fs.existsSync(manifestPath)) {
    fail(`[Eval] Missing fixture manifest: ${manifestRel}`);
    continue;
  }
  let manifest;
  try {
    manifest = JSON.parse(fs.readFileSync(manifestPath, 'utf8'));
  } catch {
    fail(`[Eval] Invalid fixture manifest JSON: ${manifestRel}`);
    continue;
  }
  if (manifest.id !== fixtureName || !Array.isArray(manifest.files) || manifest.files.length === 0) {
    fail(`[Eval] Invalid fixture manifest identity or files: ${manifestRel}`);
    continue;
  }
  for (const relFile of manifest.files) {
    if (typeof relFile !== 'string' || relFile.startsWith('/') || relFile.includes('..')) {
      fail(`[Eval] Unsafe manifest path in ${manifestRel}: ${relFile}`);
      continue;
    }
    if (!fs.existsSync(path.join(fixtureDir, fixtureName, relFile))) {
      fail(`[Eval] Manifest file missing from ${fixtureName}: ${relFile}`);
    }
  }
}
for (const rel of [
  'evals/ai-usage/runs/pilot-round-1.md',
  'evals/ai-usage/runs/pilot-round-2.md',
  'evals/ai-usage/runs/full-baseline.md',
  'evals/ai-usage/runs/fixture-validation.md',
  'evals/ai-usage/runs/phase-4-stop-conditions.md'
]) {
  if (!visibleGitPaths.has(rel)) fail(`[Eval] Missing required run record: ${rel}`);
}
console.log(`✓ Checked AI evaluation inputs (${promptFiles.length} prompts, ${fixtureDirs.length} fixtures)`);

// 3. 校验 SKILL.md Frontmatter（兼容多行标量与嵌套映射）与 agents/openai.yaml 规范
const skillMdPath = path.join(repoRoot, 'skills/modern-java-guidelines/SKILL.md');
const skillMd = fs.readFileSync(skillMdPath, 'utf8');
if (!skillMd.includes('[SDK-02]')) fail('[Skill] Missing SDK-02 in the Skill summary');
const fmMatch = skillMd.match(/^---\n([\s\S]*?)\n---\n/);
if (!fmMatch) {
  fail('[Skill] Missing valid YAML frontmatter in skills/modern-java-guidelines/SKILL.md');
} else {
  const allowedKeys = new Set(['name', 'description', 'license', 'allowed-tools', 'metadata']);
  const topValues = new Map();
  let currentKey = null;

  for (const line of fmMatch[1].split('\n')) {
    if (!line.trim() || line.trim().startsWith('#')) continue;
    if (/^\s+/.test(line)) {
      if (!currentKey) {
        fail(`[Skill] Unexpected indented line in SKILL.md frontmatter: ${line}`);
      } else if (currentKey === 'description') {
        topValues.set('description', `${topValues.get('description') || ''} ${line.trim()}`.trim());
      }
      continue;
    }
    const m = line.match(/^([a-z-]+):(?:\s*(.*))?$/);
    if (!m) {
      fail(`[Skill] Invalid frontmatter line in SKILL.md: ${line}`);
      continue;
    }
    currentKey = m[1];
    if (!allowedKeys.has(currentKey)) {
      fail(`[Skill] Unexpected frontmatter key "${currentKey}" in SKILL.md`);
    }
    const rawVal = (m[2] || '').trim();
    const val = /^[>|][-+]?$/.test(rawVal) ? '' : rawVal.replace(/^['"]|['"]$/g, '');
    topValues.set(currentKey, val);
  }

  const skillName = topValues.get('name') || '';
  const skillDesc = topValues.get('description') || '';
  if (!/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(skillName) || skillName.length > 64) {
    fail(`[Skill] Invalid skill name "${skillName}"`);
  }
  if (!skillDesc || skillDesc.length > 1024 || /[<>]/.test(skillDesc)) {
    fail('[Skill] Invalid skill description (must be 1..1024 chars and contain no < or >)');
  }
}

const openaiYamlPath = path.join(repoRoot, 'skills/modern-java-guidelines/agents/openai.yaml');
const openaiYaml = fs.readFileSync(openaiYamlPath, 'utf8');
const shortDescMatch = openaiYaml.match(/short_description:\s*"([^"]+)"/);
const defaultPromptMatch = openaiYaml.match(/default_prompt:\s*"([^"]+)"/);
if (!shortDescMatch || shortDescMatch[1].length < 25 || shortDescMatch[1].length > 64) {
  fail('[Skill] openai.yaml short_description must be quoted and 25..64 chars');
}
if (!defaultPromptMatch || !defaultPromptMatch[1].includes('$modern-java-guidelines')) {
  fail('[Skill] openai.yaml default_prompt must explicitly mention $modern-java-guidelines');
}
console.log('✓ Checked Agent Skill frontmatter & openai.yaml constraints');

// 4. 校验 Markdown 相对路径、精确 GitHub Slugger 标题锚点与本仓 GitHub URL
function githubSlug(headingText) {
  const clean = headingText
    .replace(/<[^>]+>/g, '')
    .replace(/`([^`]*)`/g, '$1')
    .trim()
    .toLowerCase();
  // 与 github-slugger 对齐：保留字母、数字、下划线、空格与连字符，单空格逐一转为 -
  return clean.replace(/[^\p{L}\p{N}_\s-]/gu, '').replace(/ /g, '-');
}

function vitepressSlug(headingText) {
  const clean = headingText
    .replace(/<[^>]+>/g, '')
    .replace(/`([^`]*)`/g, '$1')
    .trim()
    .toLowerCase();
  return clean.replace(/[^\p{L}\p{N}\s-]/gu, '').replace(/\s+/g, '-');
}

const slugCache = new Map();
function getSlugs(absPath) {
  if (slugCache.has(absPath)) return slugCache.get(absPath);
  const lines = fs.readFileSync(absPath, 'utf8').split('\n');
  const slugs = new Set();
  const counts = new Map();
  let fence = null;
  for (const line of lines) {
    const fm = line.match(/^\s*(`{3,}|~{3,})/);
    if (fm) {
      if (!fence) fence = fm[1];
      else if (fm[1][0] === fence[0] && fm[1].length >= fence.length && line.trim() === fm[1]) fence = null;
      continue;
    }
    if (fence) continue;
    for (const [, anchor] of line.matchAll(/\bid=["']([^"']+)["']/g)) slugs.add(anchor);
    const m = line.match(/^#{1,6}\s+(.+)$/);
    if (m) {
      const isSiteMarkdown = absPath.startsWith(path.join(repoRoot, 'site') + path.sep);
      const baseSlug = isSiteMarkdown ? vitepressSlug(m[1]) : githubSlug(m[1]);
      const prev = counts.get(baseSlug) || 0;
      counts.set(baseSlug, prev + 1);
      slugs.add(prev === 0 ? baseSlug : `${baseSlug}-${prev}`);
    }
  }
  slugCache.set(absPath, slugs);
  return slugs;
}

/**
 * 提取单行 Markdown 中的全部链接/图片目标 URL：
 * - 先剥离行内反引号代码段（避免误判代码示例中的 `[x](y)`）；
 * - 支持外层徽章链接 `[![alt](imgSrc)](targetHref)` 与文本内嵌套一层方括号 `[`[BLD-01]`](href)`。
 */
function extractMarkdownLinkTargets(line) {
  // 仅剥离不含 ]( 的纯行内代码片段，保留带嵌套反引号标签的真实链接（如 [`[BLD-01]`](url)）
  const stripped = line.replace(/`+[^`]+`+/g, (seg, offset, full) => {
    const after = full.slice(offset + seg.length);
    if (/^\s*\]\(/.test(after)) return seg;
    return ' '.repeat(seg.length);
  });

  const targets = [];
  // 先提取嵌套图片徽章链接的外层目标与内层图片源：[![alt](imgSrc)](outerHref)
  const badgeRe = /\[!\[[^\]]*\]\((<[^>]+>|[^)\s]+)(?:\s+"[^"]*")?\)\]\((<[^>]+>|[^)\s]+)(?:\s+"[^"]*")?\)/g;
  const cleaned = stripped.replace(badgeRe, (_, imgUrl, outerUrl) => {
    targets.push(imgUrl.replace(/^<|>$/g, ''), outerUrl.replace(/^<|>$/g, ''));
    return ' ';
  });

  // 再提取普通链接与包含一层嵌套方括号的链接（如 [`[BLD-01]`](href)）
  const linkRe = /!?\[(?:[^\[\]]|\[[^\]]*\])*\]\((<[^>]+>|[^)\s]+)(?:\s+"[^"]*")?\)/g;
  let m;
  while ((m = linkRe.exec(cleaned)) !== null) {
    targets.push(m[1].replace(/^<|>$/g, ''));
  }
  return targets;
}

const mdFilesToVerify = [
  'AGENTS.md',
  'README.md',
  'README_EN.md',
  'CONTRIBUTING.md',
  '现代 Java 开发手册（凌霄版）.md',
  'ai/AGENTS.md',
  'ai/AGENTS.en.md',
  'ai/CLAUDE.md',
  'ai/.junie/guidelines.md',
  'ai/.github/copilot-instructions.md',
  'ai/.cursor/rules/lingxiao-java.mdc',
  'ai/.cursor/rules/lingxiao-java.en.mdc',
  'skills/modern-java-guidelines/SKILL.md',
  'skills/modern-java-guidelines/rule-routing.md',
  'docs/ai-governance.md',
  upgradeChecklist,
  'evals/ai-usage/README.md',
  ...fs.readdirSync(path.join(repoRoot, 'site')).filter((name) => name.endsWith('.md')).map((name) => `site/${name}`),
  ...fs.readdirSync(path.join(repoRoot, 'site/en')).filter((name) => name.endsWith('.md')).map((name) => `site/en/${name}`),
  ...fs
    .readdirSync(path.join(repoRoot, 'skills/modern-java-guidelines/references'))
    .map((f) => `skills/modern-java-guidelines/references/${f}`)
];

function checkRepositoryUrl(url, location) {
  const match = url.match(/^https:\/\/github\.com\/zhanglx-kiko\/modern-java-guidelines\/(?:blob|tree|raw)\/main\/([^#?]+)(?:#(.+))?/);
  if (!match) return;
  const target = path.join(repoRoot, decodeURIComponent(match[1]));
  if (!fs.existsSync(target)) {
    fail(`[Links] ${location} points to missing repository path: ${url}`);
  } else if (match[2] && target.endsWith('.md') && !getSlugs(target).has(decodeURIComponent(match[2]))) {
    fail(`[Links] ${location} points to missing repository anchor: ${url}`);
  }
}

let totalLinksChecked = 0;
for (const relMd of mdFilesToVerify) {
  if (!visibleGitPaths.has(relMd)) {
    fail(`[Git] Verified markdown/rule file "${relMd}" is ignored by Git (check .gitignore / global gitignore)`);
  }
  const absMd = path.join(repoRoot, relMd);
  if (!fs.existsSync(absMd)) {
    fail(`[Links] Expected markdown file missing: ${relMd}`);
    continue;
  }
  const baseDir = path.dirname(absMd);
  const selfSlugs = getSlugs(absMd);
  const lines = fs.readFileSync(absMd, 'utf8').split('\n');
  let fence = null;

  lines.forEach((line, idx) => {
    const fm = line.match(/^\s*(`{3,}|~{3,})/);
    if (fm) {
      if (!fence) fence = fm[1];
      else if (fm[1][0] === fence[0] && fm[1].length >= fence.length && line.trim() === fm[1]) fence = null;
      return;
    }
    if (fence) return;

    for (const rawUrl of extractMarkdownLinkTargets(line)) {
      totalLinksChecked++;
      checkRepositoryUrl(rawUrl, `${relMd}:${idx + 1}`);
      if (/^[a-zA-Z][a-zA-Z0-9+.-]*:/.test(rawUrl)) {
        if (!/^(?:https?|mailto):/i.test(rawUrl)) {
          fail(`[Links] ${relMd}:${idx + 1} unsupported URL scheme: ${rawUrl}`);
        }
        continue;
      }

      if (rawUrl.startsWith('#')) {
        const anchor = decodeURIComponent(rawUrl.slice(1));
        if (!selfSlugs.has(anchor)) {
          fail(`[Links] ${relMd}:${idx + 1} broken self-anchor: ${rawUrl}`);
        }
        continue;
      }

      const [relPart, hashPart] = rawUrl.split('#');
      let targetAbs;
      if (relMd.startsWith('site/') && relPart.startsWith('/')) {
        const siteRoute = decodeURIComponent(relPart).replace(/^\/+|\/+$/g, '');
        const candidates = [
          path.join(repoRoot, 'site', `${siteRoute}.md`),
          path.join(repoRoot, 'site', siteRoute, 'index.md'),
          path.join(repoRoot, 'site', 'public', siteRoute)
        ];
        targetAbs = candidates.find((candidate) => fs.existsSync(candidate)) || candidates[0];
      } else {
        targetAbs = path.resolve(baseDir, decodeURIComponent(relPart));
      }
      if (!fs.existsSync(targetAbs)) {
        fail(`[Links] ${relMd}:${idx + 1} missing target path: ${rawUrl}`);
        continue;
      }
      if (hashPart && fs.statSync(targetAbs).isFile() && targetAbs.endsWith('.md')) {
        const targetSlugs = getSlugs(targetAbs);
        const anchor = decodeURIComponent(hashPart);
        if (!targetSlugs.has(anchor)) {
          fail(`[Links] ${relMd}:${idx + 1} broken target-anchor: ${rawUrl}`);
        }
      }
    }
  });
}

for (const siteDoc of [
  'site/index.md',
  'site/getting-started.md',
  'site/en/index.md',
  'site/en/getting-started.md',
  'site/en/rule-reference.md',
  'site/.vitepress/config.mts'
]) {
  const txt = fs.readFileSync(path.join(repoRoot, siteDoc), 'utf8');
  const ghRe = /https:\/\/github\.com\/zhanglx-kiko\/modern-java-guidelines\/(?:blob|tree|raw)\/main\/[^\s)"'`<>]+/g;
  for (const [url] of txt.matchAll(ghRe)) {
    totalLinksChecked++;
    checkRepositoryUrl(url, siteDoc);
  }
}
console.log(`✓ Checked ${totalLinksChecked} Markdown & repository links (including badge & nested links)`);

// 5. 跨平台校验 idea/dist/lingxiao-idea-settings.zip 内部条目与源文件字节一致性
function readZipEntries(zipBuffer) {
  let eocdOffset = -1;
  for (let i = zipBuffer.length - 22; i >= Math.max(0, zipBuffer.length - 65557); i--) {
    if (zipBuffer.readUInt32LE(i) === 0x06054b50) {
      eocdOffset = i;
      break;
    }
  }
  if (eocdOffset === -1) throw new Error('Invalid ZIP: EOCD not found');
  const totalEntries = zipBuffer.readUInt16LE(eocdOffset + 10);
  const cdOffset = zipBuffer.readUInt32LE(eocdOffset + 16);

  const entries = [];
  let ptr = cdOffset;
  for (let idx = 0; idx < totalEntries; idx++) {
    if (zipBuffer.readUInt32LE(ptr) !== 0x02014b50) {
      throw new Error('Invalid ZIP: Central Directory signature mismatch');
    }
    const method = zipBuffer.readUInt16LE(ptr + 10);
    const compressedSize = zipBuffer.readUInt32LE(ptr + 20);
    const uncompressedSize = zipBuffer.readUInt32LE(ptr + 24);
    const nameLen = zipBuffer.readUInt16LE(ptr + 28);
    const extraLen = zipBuffer.readUInt16LE(ptr + 30);
    const commentLen = zipBuffer.readUInt16LE(ptr + 32);
    const localHeaderOffset = zipBuffer.readUInt32LE(ptr + 42);
    const name = zipBuffer.subarray(ptr + 46, ptr + 46 + nameLen).toString('utf8');

    if (zipBuffer.readUInt32LE(localHeaderOffset) !== 0x04034b50) {
      throw new Error(`Invalid ZIP local header for ${name}`);
    }
    const localNameLen = zipBuffer.readUInt16LE(localHeaderOffset + 26);
    const localExtraLen = zipBuffer.readUInt16LE(localHeaderOffset + 28);
    const dataStart = localHeaderOffset + 30 + localNameLen + localExtraLen;
    const rawSlice = zipBuffer.subarray(dataStart, dataStart + compressedSize);
    const data = method === 0 ? rawSlice : method === 8 ? zlib.inflateRawSync(rawSlice) : null;
    if (!data || data.length !== uncompressedSize) {
      throw new Error(`Failed to decompress ZIP entry ${name}`);
    }
    entries.push({ name, data });
    ptr += 46 + nameLen + extraLen + commentLen;
  }
  return entries;
}

const zipPath = path.join(repoRoot, 'idea/dist/lingxiao-idea-settings.zip');
const zipEntries = readZipEntries(fs.readFileSync(zipPath));
const expectedZipMap = [
  ['IntelliJ IDEA Global Settings', null],
  ['codestyles/Lingxiao.xml', 'idea/codestyle/lingxiao-codestyle.xml'],
  ['inspection/Lingxiao-JDK21.xml', 'idea/inspections/lingxiao-jdk21.xml'],
  ['inspection/Lingxiao-JDK25.xml', 'idea/inspections/lingxiao-jdk25.xml'],
  ['inspection/Lingxiao-JDK8.xml', 'idea/inspections/lingxiao-jdk8.xml'],
  ['templates/Lingxiao.xml', 'idea/templates/Lingxiao.xml']
];

if (zipEntries.length !== expectedZipMap.length) {
  fail(`[ZIP] Expected ${expectedZipMap.length} entries in lingxiao-idea-settings.zip, got ${zipEntries.length}`);
} else {
  expectedZipMap.forEach(([expectedName, srcRel], i) => {
    const actual = zipEntries[i];
    if (actual.name !== expectedName) {
      fail(`[ZIP] Entry #${i} expected "${expectedName}", got "${actual.name}"`);
      return;
    }
    if (srcRel === null) {
      if (actual.data.length !== 0) fail('[ZIP] Marker entry IntelliJ IDEA Global Settings should be empty');
    } else {
      const expectedBytes = fs.readFileSync(path.join(repoRoot, srcRel));
      if (!actual.data.equals(expectedBytes)) {
        fail(`[ZIP] Entry "${expectedName}" does not match source file "${srcRel}" — re-run build-idea-artifacts.ps1`);
      }
    }
  });
}
console.log('✓ Checked lingxiao-idea-settings.zip entry order & byte-for-byte source equality');

// 6. 可选：校验 VitePress 构建产物、全站 HTML 链接与锚点、以及站内搜索精准度回归测试
if (withSite) {
  const distDir = path.join(repoRoot, 'site/.vitepress/dist');
  const guideDir = path.join(repoRoot, 'site/guide');
  if (!fs.existsSync(distDir) || !fs.existsSync(guideDir)) {
    fail('[Site] site/.vitepress/dist or site/guide missing; run `npm --prefix site run docs:build` first');
  } else {
    // 6a. 检查分章与接入文档标题首级为 H1 且层级连续无跳级（禁止 H1 -> H3）
    const siteStructuredDocs = [
      ...fs
        .readdirSync(guideDir)
        .filter((x) => x.endsWith('.md') && x !== 'full-manual.md')
        .map((f) => path.join(guideDir, f)),
      path.join(repoRoot, 'site/getting-started.md'),
      path.join(repoRoot, 'site/en/getting-started.md'),
      path.join(repoRoot, 'site/en/rule-reference.md')
    ];
    for (const docPath of siteStructuredDocs) {
      const relDoc = path.relative(repoRoot, docPath).replace(/\\/g, '/');
      const lines = fs.readFileSync(docPath, 'utf8').split('\n');
      let fence = null;
      const levels = [];
      for (const l of lines) {
        const fm = l.match(/^\s*(`{3,}|~{3,})/);
        if (fm) {
          if (!fence) fence = fm[1];
          else if (fm[1][0] === fence[0] && fm[1].length >= fence.length && l.trim() === fm[1]) fence = null;
          continue;
        }
        if (fence) continue;
        const hm = l.match(/^(#{1,6})\s+/);
        if (hm) levels.push(hm[1].length);
      }
      if (levels.length === 0 || levels[0] !== 1) {
        fail(`[Site] Document ${relDoc} must start with an H1 heading`);
      }
      for (let i = 1; i < levels.length; i++) {
        if (levels[i] - levels[i - 1] > 1) {
          fail(`[Site] Heading jump H${levels[i - 1]} -> H${levels[i]} in ${relDoc}`);
        }
      }
    }

    // 6b. 扫描 dist 下所有编译后的 HTML 页面，校验同源链接、静态资源、锚点 ID 与非法协议（如 pathname://）
    function collectHtmlFiles(dir) {
      const res = [];
      for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
        const full = path.join(dir, e.name);
        if (e.isDirectory()) res.push(...collectHtmlFiles(full));
        else if (e.isFile() && e.name.endsWith('.html')) res.push(full);
      }
      return res;
    }

    const htmlFiles = collectHtmlFiles(distDir);
    const htmlIdCache = new Map();
    for (const hf of htmlFiles) {
      const html = fs.readFileSync(hf, 'utf8');
      const ids = new Set();
      const idRe = /\bid="([^"]+)"/g;
      let m;
      while ((m = idRe.exec(html)) !== null) {
        ids.add(decodeURIComponent(m[1]));
      }
      htmlIdCache.set(hf, ids);
    }

    const trimmedBase = (process.env.VITEPRESS_BASE || '/modern-java-guidelines/').trim();
    const withLeadSlash = trimmedBase.startsWith('/') ? trimmedBase : `/${trimmedBase}`;
    const siteBase = withLeadSlash.endsWith('/') ? withLeadSlash : `${withLeadSlash}/`;
    let checkedHtmlAttrs = 0;

    function resolveDistTarget(rawUrlPath) {
      if (!rawUrlPath.startsWith(siteBase)) {
        // 要求构建后 HTML 内同源链接/静态资源一律带 siteBase 前缀，杜绝相对路径在尾部斜杠 URL 下 404
        return null;
      }
      let relFromDist = rawUrlPath.slice(siteBase.length);
      relFromDist = decodeURIComponent(relFromDist).replace(/\/+$/, '');
      if (relFromDist === '..' || relFromDist.startsWith('../')) return null;
      if (relFromDist === '') return path.join(distDir, 'index.html');
      const direct = path.join(distDir, relFromDist);
      if (fs.existsSync(direct) && fs.statSync(direct).isFile()) return direct;
      if (fs.existsSync(`${direct}.html`)) return `${direct}.html`;
      if (fs.existsSync(path.join(direct, 'index.html'))) return path.join(direct, 'index.html');
      return null;
    }

    for (const hf of htmlFiles) {
      const relHf = path.relative(distDir, hf).replace(/\\/g, '/');
      const html = fs.readFileSync(hf, 'utf8');
      const attrRe = /<(?:a|img)\b[^>]*?\b(?:href|src)="([^"]*)"/g;
      let m;
      while ((m = attrRe.exec(html)) !== null) {
        const url = m[1].replace(/&amp;/g, '&').trim();
        if (!url) {
          fail(`[Site HTML] ${relHf} contains empty href/src attribute`);
          continue;
        }
        if (/^(?:https?|mailto|data):/i.test(url)) {
          checkRepositoryUrl(url, relHf);
          checkedHtmlAttrs++;
          continue;
        }
        if (/^[a-zA-Z][a-zA-Z0-9+.-]*:/.test(url)) {
          fail(`[Site HTML] ${relHf} contains unsupported or broken URL scheme: ${url}`);
          continue;
        }
        checkedHtmlAttrs++;
        if (url.startsWith('#')) {
          const anchor = decodeURIComponent(url.slice(1));
          if (anchor && !htmlIdCache.get(hf).has(anchor)) {
            fail(`[Site HTML] ${relHf} has broken in-page anchor: ${url}`);
          }
          continue;
        }
        const [pathPart, hashPart] = url.split('#');
        const targetFile = resolveDistTarget(pathPart.split('?')[0]);
        if (!targetFile) {
          fail(`[Site HTML] ${relHf} points to missing built resource/page: ${url}`);
          continue;
        }
        if (hashPart && targetFile.endsWith('.html')) {
          const anchor = decodeURIComponent(hashPart);
          const targetIds = htmlIdCache.get(targetFile);
          if (anchor && targetIds && !targetIds.has(anchor)) {
            fail(`[Site HTML] ${relHf} points to missing anchor #${anchor} in ${path.relative(distDir, targetFile)}`);
          }
        }
      }
    }

    const distZip = path.join(distDir, 'downloads/lingxiao-idea-settings.zip');
    const distSocial = path.join(distDir, 'images/social-preview.png');
    const distGif = path.join(distDir, 'images/idea-quickfix-demo.gif');
    if (!fs.existsSync(distZip) || !fs.readFileSync(distZip).equals(fs.readFileSync(zipPath))) {
      fail('[Site] Built downloads/lingxiao-idea-settings.zip missing or out of sync');
    }
    if (!fs.existsSync(distSocial)) {
      fail('[Site] Built images/social-preview.png missing in dist');
    }
    if (!fs.existsSync(distGif)) {
      fail('[Site] Built images/idea-quickfix-demo.gif missing in dist');
    }

    // 6c. 复用站点共享的 createMiniSearchConfig() 对中英文双语真实打包搜索索引执行全场景回归断言
    const chunksDir = path.join(distDir, 'assets/chunks');
    const rootIndexChunk = fs.readdirSync(chunksDir).find((f) => f.startsWith('@localSearchIndexroot.'));
    const enIndexChunk = fs.readdirSync(chunksDir).find((f) => f.startsWith('@localSearchIndexen.'));
    if (!rootIndexChunk) {
      fail('[Search] @localSearchIndexroot chunk not found in site/.vitepress/dist/assets/chunks');
    }
    if (!enIndexChunk) {
      fail('[Search] @localSearchIndexen chunk not found in site/.vitepress/dist/assets/chunks');
    }
    if (rootIndexChunk && enIndexChunk) {
      const { default: rootIndexJson } = await import(pathToFileURL(path.join(chunksDir, rootIndexChunk)).href);
      const { default: enIndexJson } = await import(pathToFileURL(path.join(chunksDir, enIndexChunk)).href);
      const { default: MiniSearch } = await import(
        pathToFileURL(path.join(repoRoot, 'site/node_modules/minisearch/dist/es/index.js')).href
      );
      const { createMiniSearchConfig, KNOWN_RULE_PREFIXES } = await import(
        pathToFileURL(path.join(repoRoot, 'site/.vitepress/search-tokenizer.mjs')).href
      );

      // 校验手册真实规则分类前缀集合与搜索分词器白名单严格一致，防止新增分类后漏入白名单
      const manualPrefixes = new Set([...seenRules].map((id) => id.split('-')[0].toLowerCase()));
      for (const mp of manualPrefixes) {
        if (!KNOWN_RULE_PREFIXES.has(mp)) {
          fail(`[Search] Manual rule prefix "${mp}" missing from KNOWN_RULE_PREFIXES in search-tokenizer.mjs`);
        }
      }

      const msCfg = createMiniSearchConfig();
      const msRoot = MiniSearch.loadJSON(rootIndexJson, {
        fields: ['title', 'titles', 'text'],
        storeFields: ['title', 'titles'],
        ...msCfg.options,
        searchOptions: msCfg.searchOptions
      });
      const msEn = MiniSearch.loadJSON(enIndexJson, {
        fields: ['title', 'titles', 'text'],
        storeFields: ['title', 'titles'],
        ...msCfg.options,
        searchOptions: msCfg.searchOptions
      });

      const vtResults = msRoot.search('虚拟线程');
      if (vtResults.length < 4 || vtResults.length > 10) {
        fail(`[Search:ZH] Query "虚拟线程" returned ${vtResults.length} hits (expected 4..10 precise hits)`);
      }
      if (!vtResults[0]?.id.includes('ch01-programming#19-并发处理与上下文传递')) {
        fail(`[Search:ZH] Top hit for "虚拟线程" unexpected: ${vtResults[0]?.id}`);
      }
      if (vtResults.some((r) => r.id.includes('full-manual') || r.id.includes('ch03-testing'))) {
        fail('[Search:ZH] Query "虚拟线程" matched duplicate full-manual or unrelated ch03-testing');
      }

      const requiredRootQueries = [
        ['失权保护', (r) => r[0]?.id.includes('ch01-programming#19-')],
        ['有界批处理', (r) => r[0]?.id.includes('ch05-mysql-transaction#52-')],
        ['行数例外', (r) => r.some((x) => x.id.includes('ch07-ai-coding#75-'))],
        ['故障注入', (r) => r.some((x) => x.id.includes('ch03-testing'))],
        ['COL-05', (r) => r[0]?.id.includes('ch01-programming#18-')],
        ['COL05', (r) => r[0]?.id.includes('ch01-programming#18-')],
        ['NUM-02', (r) => r[0]?.id.includes('ch01-programming#13-')],
        ['JDK-21', (r) => r.length >= 5],
        ['JDK21', (r) => r.length >= 5],
        ['Java-21', (r) => r.length >= 5],
        ['Java21', (r) => r.length >= 5],
        ['Java8', (r) => r.length >= 5],
        ['SHA-256', (r) => r[0]?.id.includes('ch06-security')],
        ['UTF-8', (r) => r.length >= 2],
        ['UTF8', (r) => r.length >= 2],
        ['UTF_8', (r) => r.length >= 3],
        ['RETRY_ATTEMPTS', (r) => r.some((x) => x.id.includes('ch01-programming#11-'))],
        ['_', (r) => r[0]?.id.includes('ch01-programming#14-')],
        ['幂等', (r) => r[0]?.id.includes('ch05-mysql-transaction#52-')],
        ['幂等性', (r) => r[0]?.id.includes('ch05-mysql-transaction#52-')],
        ['分布式锁', (r) => r[0]?.id.includes('ch01-programming#19-')],
        ['分布式事务', (r) => r[0]?.id.includes('ch05-mysql-transaction#52-')],
        ['模式匹配', (r) => r[0]?.id.includes('ch01-programming#15-')],
        ['字段注入', (r) => r[0]?.id.includes('ch01-programming#15-')],
        ['类型转换', (r) => r[0]?.id.includes('ch01-programming#15-') || r[0]?.id.includes('ch05-mysql-transaction#51-')],
        ['线程安全', (r) => r[0]?.id.includes('ch01-programming#19-') || r[0]?.id.includes('ch01-programming#17-')],
        ['本地消息表', (r) => r[0]?.id.includes('ch05-mysql-transaction#52-')],
        ['SQL 注入', (r) => r[0]?.id.includes('ch06-security')],
        ['SQL注入', (r) => r[0]?.id.includes('ch06-security')],
        ['反序列化', (r) => r[0]?.id.includes('ch06-security')],
        ['路径穿越', (r) => r[0]?.id.includes('ch06-security')],
        ['越权访问', (r) => r[0]?.id.includes('ch06-security')],
        ['HashMap.newHashMap', (r) => r[0]?.id.includes('ch01-programming#18-')],
        ['缓存雪崩', (r) => r[0]?.id.includes('ch05-mysql-transaction#52-')],
        ['日志脱敏', (r) => r[0]?.id.includes('ch02-exception-logging#24-') || r[0]?.id.includes('ch06-security')],
        ['参数个数', (r) => r[0]?.id.includes('ch07-ai-coding#75-')],
        ['大事务', (r) => r.some((x) => x.id.includes('ch05-mysql-transaction'))],
        ['并行流', (r) => r.some((x) => x.id.includes('ch01-programming#18-'))],
        ['结构化并发', (r) => r.some((x) => x.id.includes('ch01-programming#19-'))],
        ['方法长度', (r) => r[0]?.id.includes('ch07-ai-coding#75-')],
        ['MDC', (r) => r[0]?.id.includes('ch01-programming#19-')],
        ['java:S2111', (r) => r.length >= 1],
        ['ErrorProne', (r) => r.length >= 1],
        ['idempotent', (r) => r.length >= 1],
        ['原子性', (r) => r.length >= 1],
        ['构造函数', (r) => r.length >= 3],
        ['try-w', (r) => r.length >= 2],
        ['java:S', (r) => r.length >= 5],
        ['虚拟线程 synchronized', (r) => r.length >= 2 && r.length <= 5]
      ];

      for (const [q, predicate] of requiredRootQueries) {
        const res = msRoot.search(q);
        if (res.length === 0 || !predicate(res)) {
          fail(`[Search:ZH] Regression assertion failed for query "${q}" (hits=${res.length}, top=${res[0]?.id})`);
        }
      }

      const requiredEnQueries = [
        ['stale workers', (r) => r[0]?.id.includes('/en/rule-reference#19-')],
        ['durably handed-off', (r) => r.some((x) => x.id.includes('/en/rule-reference#52-'))],
        ['COL-05', (r) => r[0]?.id.includes('/en/rule-reference#18-')],
        ['COL05', (r) => r[0]?.id.includes('/en/rule-reference#18-')],
        ['NUM-02', (r) => r[0]?.id.includes('/en/rule-reference#13-')],
        ['TXN-04', ([first]) =>
          first?.id.includes('/en/rule-reference#52-') &&
          [...first.titles, first.title].every((title) => !title.includes(' &amp; '))],
        ['TXN04', (r) => r[0]?.id.includes('/en/rule-reference#52-')],
        ['SEC-06', (r) => r[0]?.id.includes('/en/rule-reference#61-')],
        ['AGT-08', (r) => r[0]?.id.includes('/en/rule-reference#73-')],
        ['GATE-01', (r) => r[0]?.id.includes('/en/rule-reference#appendix')],
        ['NAM-03', (r) => r[0]?.id.includes('/en/rule-reference#11-')],
        ['ScopedValue', (r) => r[0]?.id.includes('/en/rule-reference#19-')],
        ['Gatherers', (r) => r[0]?.id.includes('/en/rule-reference#18-')],
        ['Virtual Threads', (r) => r[0]?.id.includes('/en/rule-reference#19-')],
        ['BigDecimal', (r) => r[0]?.id.includes('/en/rule-reference#13-')],
        ['Outbox', (r) => r[0]?.id.includes('/en/rule-reference#52-')],
        ['idempotent', (r) => r[0]?.id.includes('/en/rule-reference#52-')],
        ['idempotency', (r) => r[0]?.id.includes('/en/rule-reference#52-') || r[0]?.id.includes('/en/rule-reference#51-')],
        ['SSRF', (r) => r[0]?.id.includes('/en/rule-reference#61-')],
        ['IDOR', (r) => r[0]?.id.includes('/en/rule-reference#61-')],
        ['SHA-256', (r) => r[0]?.id.includes('/en/rule-reference#61-')],
        ['HKDF-SHA256', (r) => r[0]?.id.includes('/en/rule-reference#61-')],
        ['OutOfMemoryError', (r) => r[0]?.id.includes('/en/rule-reference#42-')],
        ['java:S2111', (r) => r[0]?.id.includes('/en/rule-reference#13-')],
        ['untrusted deserialization', (r) => r[0]?.id.includes('/en/rule-reference#61-')],
        ['untrusted deserialize', (r) => r[0]?.id.includes('/en/rule-reference#61-')],
        ['path traversal', (r) => r[0]?.id.includes('/en/rule-reference#61-')],
        ['field injection', (r) => r[0]?.id.includes('/en/rule-reference#15-')],
        ['@Nullable', (r) => r[0]?.id.includes('/en/rule-reference#16-')],
        ['@NullMarked', (r) => r[0]?.id.includes('/en/rule-reference#16-')],
        ['sealed', (r) => r[0]?.id.includes('/en/rule-reference#15-')],
        ['ErrorProne', (r) => r.some((x) => x.id.includes('/en/rule-reference#16-') || x.id.includes('/en/getting-started'))],
        ['method length', (r) => r.some((x) => x.id.includes('/en/rule-reference#73-') || x.id.includes('/en/getting-started'))],
        ['pattern matching', (r) => r[0]?.id.includes('/en/rule-reference#15-')],
        ['MDC', (r) => r[0]?.id.includes('/en/rule-reference#19-')],
        ['NullAway', (r) => r.some((x) => x.id.includes('/en/getting-started') || x.id.includes('/en/rule-reference#16-'))],
        ['JSpecify', (r) => r[0]?.id.includes('/en/rule-reference#16-')],
        ['MockitoBean', (r) => r.some((x) => x.id.includes('/en/rule-reference#31-') || x.id.includes('/en/getting-started'))],
        ['Locale.ROOT', (r) => r[0]?.id.includes('/en/rule-reference#23-')],
        ['Quick Start', (r) => r.some((x) => x.id.includes('/en/getting-started'))],
        ['_', (r) => r[0]?.id.includes('/en/rule-reference#14-')],
        ['Java-21', (r) => r.length >= 2],
        ['Java21', (r) => r.length >= 2]
      ];

      for (const [q, predicate] of requiredEnQueries) {
        const res = msEn.search(q);
        if (res.length === 0 || !predicate(res)) {
          fail(`[Search:EN] Regression assertion failed for query "${q}" (hits=${res.length}, top=${res[0]?.id})`);
        }
      }

      // 全量穷举校验：每个规则编号在两个索引中各查带连字符和不带连字符两种写法，首条应命中手册或英文速查页
      for (const ruleId of seenRules) {
        const compactId = ruleId.replace('-', '');
        const zhHit1 = msRoot.search(ruleId);
        const zhHit2 = msRoot.search(compactId);
        if (!zhHit1[0]?.id.includes('/guide/') || !zhHit2[0]?.id.includes('/guide/')) {
          fail(`[Search:ZH] Rule ID "${ruleId}" or "${compactId}" failed to rank /guide/ #1 in root search index`);
        }
        const enHit1 = msEn.search(ruleId);
        const enHit2 = msEn.search(compactId);
        if (
          !enHit1[0]?.id.includes('/en/rule-reference') ||
          !enHit2[0]?.id.includes('/en/rule-reference')
        ) {
          fail(`[Search:EN] Rule ID "${ruleId}" or "${compactId}" failed to rank /en/rule-reference #1 in EN search index`);
        }
      }

      const totalSearchAssertions =
        requiredRootQueries.length + 1 + requiredEnQueries.length + seenRules.size * 4;
      console.log(
        `Checked VitePress HTML links and anchors (${checkedHtmlAttrs} refs across ${htmlFiles.length} pages) & ${totalSearchAssertions} bilingual search assertions`
      );
    }
  }
}

if (errors.length > 0) {
  console.error(`\nVerification FAILED with ${errors.length} error(s):`);
  for (const err of errors) {
    console.error(`  ✗ ${err}`);
  }
  process.exit(1);
}

console.log('\nAll repository verification checks PASSED.');
