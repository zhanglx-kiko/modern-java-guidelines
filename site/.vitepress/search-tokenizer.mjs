// 手册全部 25 个真实规则分类前缀白名单（由 scripts/verify-repo.mjs 自动与手册正文规则对账防漏）
export const KNOWN_RULE_PREFIXES = new Set([
  'agt',
  'arc',
  'bld',
  'cmt',
  'col',
  'con',
  'ctl',
  'dop',
  'err',
  'exc',
  'fmt',
  'gate',
  'jvm',
  'log',
  'nam',
  'nul',
  'num',
  'res',
  'sdk',
  'sec',
  'sql',
  'tim',
  'tst',
  'txn',
  'var'
]);

const RAW_TOKEN_PATTERN = /[A-Za-z]{3,4}-\d{2}(?![A-Za-z0-9])|[A-Za-z0-9_]+|\p{Script=Han}+/gu;
const CJK_RUN_PATTERN = /^\p{Script=Han}+$/u;

function normalizeSynonyms(text) {
  return text.replace(/构造函数/g, '构造器');
}

function isRuleIdHyphenToken(lowerToken) {
  const m = lowerToken.match(/^([a-z]{3,4})-(\d{2})$/);
  return Boolean(m && KNOWN_RULE_PREFIXES.has(m[1]));
}

function isCompactRuleIdToken(lowerToken) {
  const m = lowerToken.match(/^([a-z]{3,4})(\d{2})$/);
  return Boolean(m && KNOWN_RULE_PREFIXES.has(m[1]));
}

/**
 * 拆分原始英文/数字标识符中的下划线、驼峰（如 HmacSHA256 -> hmac, sha, 256）与字母数字边界子词元。
 * @param {string} origToken
 * @returns {string[]}
 */
function extractAsciiSubtokens(origToken) {
  const sub = new Set();
  const camelSplit = origToken
    .replace(/([a-z])([A-Z])/g, '$1 $2')
    .replace(/([A-Z]+)([A-Z][a-z])/g, '$1 $2')
    .replace(/([A-Za-z])(\d)/g, '$1 $2')
    .replace(/(\d)([A-Za-z])/g, '$1 $2');
  for (const part of camelSplit.toLowerCase().split(/[\s_]+/)) {
    if (part) sub.add(part);
  }
  return [...sub];
}

/**
 * 构建期索引分词器：
 * - 真实规则编号（如 COL-05、GATE-01）同时索引 col-05、col05（去连字符）与 col（前缀）；
 * - 非规则编号的连字符词（如 Java-21、JDK-21、SHA-256、UTF-8）对称按连字符拆分为独立词元；
 * - 英文/数字标识符保留小写整词，并额外索引下划线、驼峰与字母数字子词元；
 * - 连续中文同时生成相邻双字词元（Bigram）与单字词元（供单字搜索兜底）。
 * @param {string} text
 * @returns {string[]}
 */
export function indexTokenize(text) {
  const normalized = normalizeSynonyms(text);
  const matches = normalized.match(RAW_TOKEN_PATTERN);
  if (!matches) return [];
  const tokens = [];
  for (const orig of matches) {
    const lower = orig.toLowerCase();
    if (CJK_RUN_PATTERN.test(lower)) {
      for (let i = 0; i < lower.length; i++) {
        tokens.push(lower[i]);
        if (i + 1 < lower.length) {
          tokens.push(lower.slice(i, i + 2));
        }
      }
    } else if (isRuleIdHyphenToken(lower)) {
      const dashIdx = lower.indexOf('-');
      const prefix = lower.slice(0, dashIdx);
      const num = lower.slice(dashIdx + 1);
      tokens.push(lower, `${prefix}${num}`, prefix);
    } else if (lower.includes('-')) {
      for (const p of lower.split('-')) {
        if (p) tokens.push(p);
      }
    } else {
      tokens.push(lower);
      for (const part of extractAsciiSubtokens(orig)) {
        if (part !== lower) tokens.push(part);
      }
    }
  }
  return tokens;
}

/**
 * 客户端查询分词器：
 * - 2 字及以上的连续中文只输出相邻双字词元（配合 combineWith: 'AND' 精确命中，杜绝单字“程/线”误匹配）；
 * - 对 >= 3 字且以虚化后缀“性”结尾的中文查询（如“幂等性”、“原子性”）自动剥离末尾“性”；
 * - 真实规则编号（COL-05 / COL05）保持整词精确查询；
 * - 含连字符或下划线的普通标识（如 Java-21、UTF_8、RETRY_ATTEMPTS）按 [-_]+ 拆分，纯下划线（如 JDK 25 未命名变量 _）原样保留。
 * @param {string} text
 * @returns {string[]}
 */
export function queryTokenize(text) {
  const normalized = normalizeSynonyms(text);
  const matches = normalized.match(RAW_TOKEN_PATTERN);
  if (!matches) return [];
  const tokens = [];
  for (const orig of matches) {
    const lower = orig.toLowerCase();
    if (CJK_RUN_PATTERN.test(lower)) {
      const stem = lower.length >= 3 && lower.endsWith('性') ? lower.slice(0, -1) : lower;
      if (stem.length === 1) {
        tokens.push(stem);
      } else {
        for (let i = 0; i + 1 < stem.length; i++) {
          tokens.push(stem.slice(i, i + 2));
        }
      }
    } else if (isRuleIdHyphenToken(lower) || isCompactRuleIdToken(lower)) {
      tokens.push(lower);
    } else if (/^(?:java|jdk|jep|rfc|utf|iso|aes|rsa|sha|tls)\d+$/i.test(lower)) {
      const parts = lower.match(/[a-z]+|\d+/g);
      if (parts) tokens.push(...parts);
    } else if (lower.includes('-') || lower.includes('_')) {
      const parts = lower.split(/[-_]+/).filter(Boolean);
      if (parts.length > 0) {
        tokens.push(...parts);
      } else {
        // 保留独立下划线查询（如 JDK 25 未命名变量 `_`）
        tokens.push(lower);
      }
    } else {
      tokens.push(lower);
    }
  }
  return tokens;
}

/**
 * 构建期、客户端与回归测试共享的统一 MiniSearch 配置，消除多处定义漂移。
 */
export function createMiniSearchConfig() {
  return {
    options: {
      tokenize: indexTokenize
    },
    searchOptions: {
      tokenize: queryTokenize,
      combineWith: 'AND',
      fuzzy: false,
      prefix: (term, index, terms) =>
        /^[a-z0-9_-]{2,}$/i.test(term) ||
        (Array.isArray(terms) && terms.length > 1 && index === terms.length - 1 && /^[a-z0-9]$/i.test(term)),
      boost: { title: 4, titles: 2, text: 1 }
    }
  };
}
