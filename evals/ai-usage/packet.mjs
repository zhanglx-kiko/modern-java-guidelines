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
const sha = value => createHash('sha256').update(value).digest('hex');
const [action, group, ...args] = process.argv.slice(2);
const read = file => fs.readFileSync(file, 'utf8');
const save = (file, obj) => fs.writeFileSync(file, JSON.stringify(obj, null, 2) + '\n', {flag:'wx'});

if (action === 'prepare') {
  if (!['original', 'candidate'].includes(group) || !['1', '9'].includes(args[0])) {
    throw Error('prepare original|candidate 1|9');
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
  const manifest = {source: group === 'original' ? ref : 'working-tree', materials: {}, tasks: {}};
  for (const [name, rel] of Object.entries(sources)) {
    const data = group === 'original' ? execFileSync('git', ['show', ref + ':' + rel], {cwd:root}) :
      fs.readFileSync(path.join(root, rel));
    const dest = path.join(dir, 'material', name);
    fs.mkdirSync(path.dirname(dest), {recursive:true});
    fs.writeFileSync(dest, data);
    manifest.materials[name] = sha(data);
  }
  const names = fs.readdirSync(path.join(here, 'fixtures')).sort();
  for (const id of names.slice(Number(args[0]) - 1, Number(args[0]) + 7)) {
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
  save(path.join(dir, 'manifest.json'), manifest);
  fs.copyFileSync(fileURLToPath(import.meta.url), path.join(dir, 'packet.mjs'));
  console.log(dir);
} else {
  const manifest = JSON.parse(read(path.join(here, 'manifest.json')));
  const ids = Object.keys(manifest.tasks).sort();
  const events = [];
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
      const [task, ...selectors] = request.split(':');
      if (task !== '*' && !ids.includes(task)) throw Error(task);
      for (const part of selectors.join(':').split(',')) {
        const [name, section] = part.split('#');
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
              else if (line.trim() === fence) fence = null;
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
    save(path.join(here,'answers.json'),answers);
  } else throw Error('Use start, read or submit');
  fs.appendFileSync(path.join(here,'reads.jsonl'), JSON.stringify({time:new Date().toISOString(),action,events}) + '\n');
}
