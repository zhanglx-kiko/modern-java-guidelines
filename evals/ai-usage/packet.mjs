// Prepare one fresh, answer-free packet or read a named selection from it.
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import { createHash } from 'node:crypto';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(here, '../..');
const ref = 'fe0910fdf717399a345476f469146e82bfb551f2';
const PACKET_PROTOCOL_VERSION = '2.0';
const sha = value => createHash('sha256').update(value).digest('hex');
const [action, group, ...args] = process.argv.slice(2);
if (action === 'read' && (!group || !group.trim())) {
  throw Error('Use read <group:selection> [group:selection ...]');
}
if (action === 'read' && args.some(request => !request.trim())) {
  throw Error('Use read <group:selection> [group:selection ...]');
}
const read = file => fs.readFileSync(file, 'utf8');
const save = (file, obj) => fs.writeFileSync(file, JSON.stringify(obj, null, 2) + '\n', {flag:'wx'});
const packetScriptPath = fileURLToPath(import.meta.url);
const packetScriptSha256 = sha(fs.readFileSync(packetScriptPath));

function git(...gitArgs) {
  return execFileSync('git', gitArgs, {cwd: root}).toString('utf8').trim();
}

function manualBinding(source, commit) {
  const rel = '现代 Java 开发手册（凌霄版）.md';
  const data = source === 'original'
    ? execFileSync('git', ['show', `${commit}:${rel}`], {cwd: root})
    : fs.readFileSync(path.join(root, rel));
  const text = data.toString('utf8');
  const version = text.match(/^\*\s+\*\*文档版本\*\*：v(\d+\.\d+\.\d+)/m)?.[1] ?? null;
  return {path: rel, version, commit, sha256: sha(data)};
}

function runBinding() {
  let buildBasis = null;
  if (process.env.EVAL_BUILD_BASIS) {
    try { buildBasis = JSON.parse(process.env.EVAL_BUILD_BASIS); }
    catch { throw Error('EVAL_BUILD_BASIS must be valid JSON'); }
  }
  return {
    model: process.env.EVAL_MODEL || null,
    tool: process.env.EVAL_TOOL || null,
    permissions: process.env.EVAL_PERMISSIONS || null,
    buildBasis,
    node: process.version,
    platform: `${process.platform}/${process.arch}`,
    packetScriptSha256
  };
}

function readHistory(dir) {
  const log = path.join(dir, 'reads.jsonl');
  if (!fs.existsSync(log)) return [];
  return fs.readFileSync(log, 'utf8').split(/\r?\n/).filter(Boolean).flatMap(line => {
    return JSON.parse(line).events;
  });
}

function assertRouteFirst(dir, manifest) {
  if (!manifest.routeRequired) return;
  const events = readHistory(dir);
  const routeIndex = events.findIndex(event => event.file === 'rule-routing.md');
  const referenceIndex = events.findIndex(event => event.file?.startsWith('references/'));
  if (routeIndex < 0) throw Error('Candidate packet must read rule-routing.md before submission');
  if (referenceIndex >= 0 && routeIndex > referenceIndex) {
    throw Error('rule-routing.md must be read before the first reference slice');
  }
}

if (action === 'prepare') {
  if (!['original', 'candidate'].includes(group) || !['1', '9', '17'].includes(args[0]) || args.length !== 1) {
    throw Error('prepare original|candidate 1|9|17');
  }
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'java-eval-'));
  const prefix = 'skills/modern-java-guidelines/';
  const files = ['SKILL.md', 'rule-routing.md', ...['version-and-architecture', 'coding-and-dop',
    'mysql-tx-security', 'exceptions-logs-testing', 'ai-guardrails-and-gates'].map(x => 'references/' + x + '.md')];
  const sources = Object.fromEntries(files.map(x => [x, prefix + x]));
  sources['governance.md'] = 'docs/ai-governance.md';
  if (group === 'original') {
    delete sources['rule-routing.md'];
    delete sources['governance.md'];
  }
  const source = group === 'original' ? 'original' : 'working-tree';
  const sourceCommit = group === 'original' ? ref : git('rev-parse', 'HEAD');
  const manifest = {
    protocolVersion: PACKET_PROTOCOL_VERSION,
    source,
    sourceCommit,
    routeRequired: group === 'candidate',
    manual: manualBinding(source, sourceCommit),
    run: runBinding(),
    bindingRequirements: [
      'manual.path/version/commit/sha256',
      'materials.SKILL.md',
      'materials.rule-routing.md when routeRequired=true',
      'tasks.*.hashes.prompt.md',
      'tasks.*.hashes.fixture-manifest.json and fixture files',
      'rubrics.*.sha256 and rubricProtocol.sha256',
      'run.model',
      'run.tool',
      'run.permissions',
      'run.buildBasis',
      'independentScoring.raterId/independent/rubricSha256'
    ],
    materials: {},
    tasks: {}
  };
  for (const [name, rel] of Object.entries(sources)) {
    const data = group === 'original' ? execFileSync('git', ['show', ref + ':' + rel], {cwd:root}) :
      fs.readFileSync(path.join(root, rel));
    const dest = path.join(dir, 'material', name);
    fs.mkdirSync(path.dirname(dest), {recursive:true});
    fs.writeFileSync(dest, data);
    manifest.materials[name] = sha(data);
  }
  const first = Number(args[0]);
  const last = first === 17 ? 19 : first + 7;
  const names = fs.readdirSync(path.join(here, 'fixtures'));
  for (let n = first; n <= last; n++) {
    const prefix = String(n).padStart(2, '0') + '-';
    const matches = names.filter(name => name.startsWith(prefix));
    if (matches.length !== 1) throw Error('Missing or duplicate fixture ' + prefix);
    const [id] = matches;
    const task = id.slice(0, 2);
    const fixture = path.join(here, 'fixtures', id);
    const {files} = JSON.parse(read(path.join(fixture, 'fixture-manifest.json')));
    const hashes = {};
    for (const rel of ['prompt.md','fixture-manifest.json',...files]) {
      if (/^(?:[A-Za-z]:|[\\/])|\\|(?:^|\/)\.\.(?:\/|$)/.test(rel)) throw Error(rel);
      const file = rel === 'prompt.md' ? path.join(here, 'prompts', id + '.md') : path.join(fixture, rel);
      const dest = path.join(dir, task, rel);
      fs.mkdirSync(path.dirname(dest), {recursive:true});
      fs.copyFileSync(file, dest, fs.constants.COPYFILE_EXCL);
      hashes[rel] = sha(fs.readFileSync(file));
    }
    manifest.tasks[task] = {id, hashes};
  }
  manifest.rubrics = Object.fromEntries(Object.values(manifest.tasks).map(({id}) => {
    const rel = `rubrics/${id}.md`;
    const data = fs.readFileSync(path.join(here, rel));
    return [id, {path: rel, sha256: sha(data)}];
  }));
  const rubricProtocol = fs.readFileSync(path.join(here, 'rubrics/protocol.md'));
  manifest.rubricProtocol = {path: 'rubrics/protocol.md', sha256: sha(rubricProtocol)};
  save(path.join(dir, 'manifest.json'), manifest);
  fs.copyFileSync(packetScriptPath, path.join(dir, 'packet.mjs'));
  console.log(dir);
} else {
  const manifest = JSON.parse(read(path.join(here, 'manifest.json')));
  const ids = Object.keys(manifest.tasks).sort();
  const events = [];
  if (manifest.run.packetScriptSha256 !== packetScriptSha256) throw Error('Changed packet script');
  const history = readHistory(here);
  if (fs.existsSync(path.join(here, 'answers.json'))) throw Error('Already submitted');
  if (action === 'start' && history.length) throw Error('Already started');
  if (action !== 'start' && !history.some(event => event.file === 'SKILL.md')) throw Error('Run start first');
  if (manifest.routeRequired && action === 'read' && !history.some(event => event.file === 'rule-routing.md') &&
      (group !== '*:rule-routing.md' || args.length)) throw Error('Read rule-routing.md first in a separate step');
  function emit(task, file, source, selector = 'file') {
    events.push({task, file, selector, bytes:Buffer.byteLength(source), sha256:sha(source)});
    process.stdout.write('\n--- ' + task + ' ' + file + ' ' + selector + ' ---\n' + source);
  }
  function material(name) {
    const data = read(path.join(here, 'material', name));
    if (manifest.materials[name] !== sha(data)) throw Error('Changed material ' + name);
    return data;
  }
  if (action === 'start') {
    for (const task of ids) {
      for (const [name, hash] of Object.entries(manifest.tasks[task].hashes)) {
        const data = read(path.join(here, task, name));
        if (sha(data) !== hash) throw Error(task + '/' + name);
        if (name !== 'fixture-manifest.json') emit(task, name, data);
      }
    }
    console.log('\nAvailable:', Object.keys(manifest.materials).join(' '));
    emit('*', 'SKILL.md', material('SKILL.md'));
  } else if (action === 'read') {
    for (const request of [group, ...args]) {
      const separator = request.indexOf(':');
      if (separator <= 0 || separator === request.length - 1) {
        throw Error('Use read <group:selection> [group:selection ...]');
      }
      const task = request.slice(0, separator);
      const selectors = request.slice(separator + 1);
      if (task !== '*' && !ids.includes(task)) throw Error(task);
      for (const part of selectors.split(',')) {
        const sectionStart = part.indexOf('#');
        const name = sectionStart < 0 ? part : part.slice(0, sectionStart);
        const section = sectionStart < 0 ? undefined : part.slice(sectionStart + 1);
        if (!name.trim() || (section !== undefined && !section.trim())) {
          throw Error('Use read <group:selection> [group:selection ...]');
        }
        const routeWasRead = events.some(event => event.file === 'rule-routing.md') ||
          readHistory(here).some(event => event.file === 'rule-routing.md');
        if (manifest.routeRequired && (name.startsWith('references/') || name.match(/^[A-Z]+-\d+$/)) &&
            !routeWasRead) {
          throw Error('Read rule-routing.md before reading a reference slice');
        }
        if (name in manifest.materials && !section) {
          emit(task, name, material(name));
          continue;
        }
        const matched = [];
        for (const file of Object.keys(manifest.materials).filter(f => f.startsWith('references/'))) {
          if (section && name !== file) continue;
          const data = material(file);
          let fence = null;
          const boundaries = [];
          for (const {0:line,index} of data.matchAll(/^.*$/gm)) {
            const tick = line.match(/^\s*(`{3,}|~{3,})/);
            if (tick) {
              if (!fence) fence = tick[1];
              else if (tick[1][0] === fence[0] && tick[1].length >= fence.length && line.trim() === tick[1]) fence = null;
              continue;
            }
            if (fence) continue;
            const rule = line.match(/^\d+\. \*\*\[([A-Z]+-\d+)\]【/);
            const heading = line.match(/^#{2,3} (.+)/);
            if (rule || heading) boundaries.push({index, rule:rule?.[1], heading:heading?.[1]});
          }
          for (const [i,b] of boundaries.entries()) {
            if (section ? !b.heading?.startsWith(section) : b.rule !== part) continue;
            const end = boundaries.slice(i+1).find(x => !section || x.heading)?.index ?? data.length;
            matched.push([file,data.slice(b.index,end)]);
          }
        }
        if (matched.length !== 1) throw Error('Unknown or ambiguous selection ' + part);
        emit(task, ...matched[0], part);
      }
    }
  } else if (action === 'submit') {
    const answers = JSON.parse(fs.readFileSync(0, 'utf8').replace(/^\uFEFF/, ''));
    if (Object.keys(answers).sort().join() !== ids.join() || !ids.every(k => typeof answers[k] === 'string' && answers[k].trim())) throw Error('Supply one answer per task');
    assertRouteFirst(here, manifest);
    for (const task of ids) {
      for (const [name, hash] of Object.entries(manifest.tasks[task].hashes)) {
        if (sha(fs.readFileSync(path.join(here, task, name))) !== hash) throw Error('Changed input ' + task + '/' + name);
      }
    }
    for (const name of Object.keys(manifest.materials)) material(name);
    save(path.join(here,'answers.json'),answers);
  } else throw Error('Use start, read or submit');
  fs.appendFileSync(path.join(here,'reads.jsonl'), JSON.stringify({time:new Date().toISOString(),action,events}) + '\n');
}
