import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { fileURLToPath, pathToFileURL } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const DEFAULT_ROOTS = ['src', 'examples/src'];
const CODE_EXTENSIONS = new Set([
  '.java', '.kt', '.groovy', '.scala', '.xml', '.properties', '.yaml', '.yml', '.json', '.sql'
]);
// Match known repository-relative artifact paths. Do not treat a directory name
// such as `build` or `candidate` inside a controlled source root as an artifact
// by itself, because it may be a legitimate Java package name.
const EXCLUDED_PREFIXES = [
  '.codex/', 'target/', 'build/', 'out/', 'dist/', '.gradle/', 'node_modules/', '.vitepress/cache/',
  'site/.vitepress/dist/', 'site/node_modules/', 'site/guide/', 'site/public/', 'evals/ai-usage/runs/artifacts/',
  'evals/ai-usage/runs/candidate-', 'evals/ai-usage/runs/full-baseline/', 'full-baseline/', 'candidate/', 'candidates/',
  'examples/src/main/java/com/lingxiao/guidelines/violations/'
];
const CANDIDATE_PREFIXES = ['candidate-', 'candidate_'];

function isExcluded(rel) {
  const normalized = '/' + rel.toLowerCase();
  if (EXCLUDED_PREFIXES.some((prefix) => normalized.startsWith('/' + prefix))) return true;
  // Candidate directories are excluded only at the repository root. A source
  // package such as `org.sample.candidate` must remain in the scan scope.
  const firstDirectory = normalized.split('/')[1] ?? '';
  return CANDIDATE_PREFIXES.some((prefix) => firstDirectory.startsWith(prefix));
}

function isExcludedWithinRoots(rel, roots) {
  if (isExcluded(rel)) return true;
  return roots.some((dir) => {
    if (!rel.startsWith(dir + '/')) return false;
    // Source roots may legitimately contain packages named target, build, or
    // candidate. Apply intra-root artifact exclusions only to broader roots.
    if (/(?:^|\/)(?:src|source|sources)(?:\/|$)/i.test(dir)) return false;
    return isExcluded(rel.slice(dir.length + 1));
  });
}

function configuredRoots() {
  const raw = process.env.QUALITY_SCAN_ROOTS;
  const roots = new Set();
  for (const value of raw ? raw.split(',') : DEFAULT_ROOTS) {
    const rel = value.trim().replace(/\\/g, '/');
    if (!rel || path.win32.isAbsolute(rel) || /^[A-Za-z]:/.test(rel) || rel.split('/').includes('..')) {
      throw new Error('QUALITY_SCAN_ROOTS contains an empty or unsafe path: ' + rel);
    }
    const dir = path.posix.normalize(rel).replace(/\/$/, '');
    if (dir === '.' || isExcluded(dir + '/')) {
      throw new Error('QUALITY_SCAN_ROOTS must name a controlled source directory: ' + rel);
    }
    if (fs.statSync(path.join(root, dir), { throwIfNoEntry: false })?.isDirectory()) {
      roots.add(dir);
    } else if (raw) {
      throw new Error('Configured QUALITY_SCAN_ROOTS directory does not exist: ' + dir);
    }
  }
  if (!roots.size) throw new Error('No configured quality scan root exists. Requested: ' + DEFAULT_ROOTS.join(', '));
  return [...roots];
}

// Return every tracked or visible path before applying the code-quality filter.
// Encoding checks and other repository-wide checks require this broader list.
export function trackedAndVisibleFiles() {
  return execFileSync('git', ['ls-files', '-z', '--cached', '--others', '--exclude-standard'], { cwd: root })
    .toString('utf8').split('\0').filter(Boolean);
}

export function buildQualityScope(rawPaths = trackedAndVisibleFiles()) {
  const roots = configuredRoots();
  const files = [];
  let bytes = 0;
  for (const rel of rawPaths) {
    if (!roots.some((dir) => rel.startsWith(dir + '/')) || isExcludedWithinRoots(rel, roots)) continue;
    if (!CODE_EXTENSIONS.has(path.extname(rel).toLowerCase())) continue;
    const stat = fs.lstatSync(path.join(root, rel), { throwIfNoEntry: false });
    if (!stat?.isFile()) continue;
    files.push(rel);
    bytes += stat.size;
  }
  return {
    schemaVersion: 1,
    purpose: 'Controlled source scope for code-quality scanners',
    roots,
    excludedPrefixes: EXCLUDED_PREFIXES,
    excludedDirectoryPrefixes: CANDIDATE_PREFIXES,
    exclusionScope: 'Case-insensitive repository-relative prefixes; candidate directory prefixes apply only at the repository root',
    files: files.sort(),
    counts: { files: files.length, bytes },
    secretAndLicenseScans: 'separate coverage required. This scope does not narrow secret, license or supply-chain scans.'
  };
}

export function checkQualityScope({ roots, files }) {
  const violations = files.filter((rel) => isExcludedWithinRoots(rel, roots) || !roots.some((dir) => rel.startsWith(dir + '/')));
  if (violations.length) throw new Error('Quality scan contains excluded or out-of-root files: ' + violations.join(', '));
}

if (process.argv[1] && pathToFileURL(process.argv[1]).href === import.meta.url) {
  try {
    const result = buildQualityScope();
    if (process.argv.includes('--check')) checkQualityScope(result);
    if (process.argv.includes('--json')) {
      console.log(JSON.stringify(result, null, 2));
    } else {
      console.log('Quality scan scope: ' + result.counts.files + ' files, ' + result.counts.bytes + ' bytes');
      console.log('Roots: ' + result.roots.join(', '));
      console.log('Excluded repository-relative prefixes: ' + result.excludedPrefixes.join(', '));
      console.log('Excluded root directory prefixes: ' + result.excludedDirectoryPrefixes.join(', '));
    }
  } catch (error) {
    console.error('[QualityScan] ' + error.message);
    process.exitCode = 1;
  }
}
