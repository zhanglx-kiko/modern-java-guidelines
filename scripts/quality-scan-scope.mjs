import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const DEFAULT_ROOTS = ['src', 'examples/src'];
const CODE_EXTENSIONS = new Set([
  '.java', '.kt', '.groovy', '.scala', '.xml', '.properties', '.yaml', '.yml', '.json', '.sql'
]);
const EXCLUDED_PREFIXES = [
  '.codex/',
  'target/',
  'build/',
  'out/',
  'site/.vitepress/dist/',
  'site/node_modules/',
  'evals/ai-usage/runs/artifacts/',
  'evals/ai-usage/runs/candidate-',
  'evals/ai-usage/runs/full-baseline/'
];

function normalize(rel) {
  return rel.replace(/\\/g, '/').replace(/^\.\//, '');
}

function configuredRoots() {
  const raw = process.env.QUALITY_SCAN_ROOTS;
  const roots = (raw ? raw.split(',') : DEFAULT_ROOTS)
    .map((item) => normalize(item.trim()))
    .filter(Boolean);
  for (const rel of roots) {
    if (path.isAbsolute(rel) || rel === '..' || rel.startsWith('../') || rel.includes('/../')) {
      throw new Error(`QUALITY_SCAN_ROOTS contains an unsafe path: ${rel}`);
    }
  }
  const missing = roots.filter((rel) => !fs.existsSync(path.join(root, rel)));
  if (raw && missing.length > 0) {
    throw new Error(`Configured QUALITY_SCAN_ROOTS do not exist: ${missing.join(', ')}`);
  }
  const existing = roots.filter((rel) => fs.existsSync(path.join(root, rel)));
  if (existing.length === 0) {
    throw new Error(`No configured quality scan root exists. Requested: ${roots.join(', ')}`);
  }
  return existing;
}

function trackedAndVisibleFiles() {
  return execFileSync('git', ['ls-files', '-z', '--cached', '--others', '--exclude-standard'], {cwd: root})
    .toString('utf8')
    .split('\0')
    .filter(Boolean)
    .map(normalize);
}

function isExcluded(rel) {
  return EXCLUDED_PREFIXES.some((prefix) => rel === prefix.slice(0, -1) || rel.startsWith(prefix));
}

function inRoot(rel, roots) {
  return roots.some((base) => rel === base || rel.startsWith(`${base}/`));
}

const roots = configuredRoots();
const files = trackedAndVisibleFiles()
  .filter((rel) => inRoot(rel, roots))
  .filter((rel) => !isExcluded(rel))
  .filter((rel) => CODE_EXTENSIONS.has(path.extname(rel).toLowerCase()))
  .filter((rel) => fs.existsSync(path.join(root, rel)) && fs.statSync(path.join(root, rel)).isFile())
  .sort();

const result = {
  schemaVersion: 1,
  purpose: 'Controlled source scope for code-quality scanners',
  roots,
  excludedPrefixes: EXCLUDED_PREFIXES,
  files,
  counts: {files: files.length, bytes: files.reduce((sum, rel) => sum + fs.statSync(path.join(root, rel)).size, 0)},
  secretAndLicenseScans: 'separate coverage required. This scope does not authorize narrowing those scans.'
};

if (process.argv.includes('--check')) {
  const violations = files.filter((rel) => isExcluded(rel) || !inRoot(rel, roots));
  if (violations.length > 0) {
    console.error(`Quality scan scope contains excluded or out-of-root files: ${violations.join(', ')}`);
    process.exit(1);
  }
}

if (process.argv.includes('--json')) {
  process.stdout.write(`${JSON.stringify(result, null, 2)}\n`);
} else {
  process.stdout.write(`Quality scan scope: ${files.length} files, ${result.counts.bytes} bytes\n`);
  process.stdout.write(`Roots: ${roots.join(', ')}\n`);
  process.stdout.write(`Excluded: ${EXCLUDED_PREFIXES.join(', ')}\n`);
}
