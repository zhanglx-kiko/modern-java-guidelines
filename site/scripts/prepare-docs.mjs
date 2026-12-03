import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const siteDir = path.resolve(__dirname, '..');
const repoRoot = path.resolve(siteDir, '..');

const manualPath = path.join(repoRoot, '现代 Java 开发手册（凌霄版）.md');
if (!fs.existsSync(manualPath)) {
  throw new Error(`Manual not found: ${manualPath}`);
}

const rawManual = fs.readFileSync(manualPath, 'utf8').replace(/\r\n/g, '\n');
const lines = rawManual.split('\n');

function findHeading(heading) {
  const idx = lines.findIndex((line) => line === heading);
  if (idx === -1) {
    throw new Error(`Heading not found in manual: ${heading}`);
  }
  return idx;
}

/**
 * 在非代码块区域执行两项转换：
 * 1. 分章页面将 ## / ### / #### 整体上移一级为 # / ## / ###，保证 H1 -> H2 -> H3 大纲连续；
 * 2. 为规则条目注入稳定的小写锚点（如 #nam-01、#col-05、#txn-04），并重写分章后的跨章锚点。
 */
function transformMarkdown(markdown, { promoteHeadings = false, rewriteCrossChapterLinks = false } = {}) {
  const srcLines = markdown.split('\n');
  let fence = null;
  const out = srcLines.map((line) => {
    const fenceMatch = line.match(/^\s*(`{3,}|~{3,})/);
    if (fenceMatch) {
      const marker = fenceMatch[1];
      if (!fence) {
        fence = marker;
      } else if (marker[0] === fence[0] && marker.length >= fence.length && line.trim() === marker) {
        fence = null;
      }
      return line;
    }
    if (fence) {
      return line;
    }

    let updated = line;
    if (promoteHeadings && /^#{2,6}\s+/.test(updated)) {
      updated = updated.slice(1);
    }

    if (rewriteCrossChapterLinks) {
      updated = updated.replace(
        /\]\(#73-现代-java-端到端标杆代码样板\)/g,
        '](/guide/ch07-ai-coding#73-现代-java-端到端标杆代码样板)'
      );
    }

    const ruleMatch = updated.match(/^(\s*\d+\.\s+)(\*\*\[([A-Z]+-\d+)\])/);
    if (ruleMatch) {
      const id = ruleMatch[3].toLowerCase();
      updated = updated.replace(
        /^(\s*\d+\.\s+)(\*\*\[[A-Z]+-\d+\])/,
        `$1<span id="${id}" class="rule-anchor"></span>$2`
      );
    }
    return updated;
  });
  return out.join('\n');
}

function sliceLines(start, endExclusive) {
  return lines
    .slice(start, endExclusive)
    .join('\n')
    .trim()
    .replace(/(\n---\s*)+$/, '')
    .trim();
}

const idxOverview = findHeading('## 凡例、标签约定与 AI 执行协议');
const idxToc = findHeading('## 目录');
const idxCh1 = findHeading('## 第一章 编程规约');
const idxCh2 = findHeading('## 第二章 异常、错误码、日志与资源安全');
const idxCh3 = findHeading('## 第三章 单元测试与契约测试规约');
const idxCh4 = findHeading('## 第四章 工程结构与多版本混合治理');
const idxCh5 = findHeading('## 第五章 MySQL 数据库、事务与缓存规约');
const idxCh6 = findHeading('## 第六章 安全编码规约');
const idxCh7 = findHeading('## 第七章 AI 智能体协同编码专项规约');
const idxAppendix = findHeading('## 附录：可执行规则字典与自动化门禁映射表');

const metaHeader = sliceLines(2, idxOverview);

const guideDir = path.join(siteDir, 'guide');
fs.rmSync(guideDir, { recursive: true, force: true });
fs.mkdirSync(guideDir, { recursive: true });

const overviewRaw = `## 凡例、标签约定与 AI 执行协议\n\n${metaHeader}\n\n---\n\n${sliceLines(idxOverview + 1, idxToc)}\n`;

const chapters = [
  { file: 'overview.md', raw: overviewRaw },
  { file: 'ch01-programming.md', raw: `${sliceLines(idxCh1, idxCh2)}\n` },
  { file: 'ch02-exception-logging.md', raw: `${sliceLines(idxCh2, idxCh3)}\n` },
  { file: 'ch03-testing.md', raw: `${sliceLines(idxCh3, idxCh4)}\n` },
  { file: 'ch04-architecture-build.md', raw: `${sliceLines(idxCh4, idxCh5)}\n` },
  { file: 'ch05-mysql-transaction.md', raw: `${sliceLines(idxCh5, idxCh6)}\n` },
  { file: 'ch06-security.md', raw: `${sliceLines(idxCh6, idxCh7)}\n` },
  { file: 'ch07-ai-coding.md', raw: `${sliceLines(idxCh7, idxAppendix)}\n` },
  { file: 'appendix-gates.md', raw: `${sliceLines(idxAppendix, lines.length)}\n` }
];

for (const chapter of chapters) {
  const processed = transformMarkdown(chapter.raw, {
    promoteHeadings: true,
    rewriteCrossChapterLinks: true
  });
  fs.writeFileSync(path.join(guideDir, chapter.file), processed, 'utf8');
}

const fullManualNote = [
  '---',
  'outline: [2, 3]',
  'search: false',
  '---',
  '',
  '<div class="no-print">',
  '',
  '::: tip 单页完整版与 PDF 打印导出',
  '本页完整展示《现代 Java 开发手册（凌霄版）》全文，适合 `Ctrl+F` 全局检索，或使用浏览器的 **打印 → 另存为 PDF**（打印版式已自动隐藏导航栏、侧边栏与本提示框）。日常按章节阅读与站内搜索请使用左侧目录。',
  ':::',
  '',
  '</div>',
  ''
].join('\n');

fs.writeFileSync(
  path.join(guideDir, 'full-manual.md'),
  `${fullManualNote}\n${transformMarkdown(rawManual, { promoteHeadings: false, rewriteCrossChapterLinks: false })}`,
  'utf8'
);

// 同步静态资源（截图与同源下载的 IDEA 设置归档）
const publicImagesDir = path.join(siteDir, 'public', 'images');
const publicDownloadsDir = path.join(siteDir, 'public', 'downloads');
fs.rmSync(path.join(siteDir, 'public'), { recursive: true, force: true });
fs.mkdirSync(publicImagesDir, { recursive: true });
fs.mkdirSync(publicDownloadsDir, { recursive: true });

const docsImagesDir = path.join(repoRoot, 'docs', 'images');
if (fs.existsSync(docsImagesDir)) {
  for (const img of fs.readdirSync(docsImagesDir)) {
    fs.copyFileSync(path.join(docsImagesDir, img), path.join(publicImagesDir, img));
  }
}

const ideaZipSrc = path.join(repoRoot, 'idea', 'dist', 'lingxiao-idea-settings.zip');
if (fs.existsSync(ideaZipSrc)) {
  fs.copyFileSync(ideaZipSrc, path.join(publicDownloadsDir, 'lingxiao-idea-settings.zip'));
}

console.log(`Prepared ${chapters.length} chapters + full-manual.md and static assets in ${siteDir}`);
