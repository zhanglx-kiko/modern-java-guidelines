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
const RULE_DEFINITION_RE = /\[([A-Za-z]{3,4}-\d{2})\](?:\s*【(?:强制|推荐|参考)】|\s+(?:Mandatory|Recommended)\b)/g;
const COMPOUND_CJK_RE =
  /分布式锁|分布式时钟|虚拟线程|本地消息表|条件更新|模式匹配|字段注入|类型转换|线程安全|方法行数|参数个数|日志脱敏|反序列化/g;

function normalizeIndexSynonyms(text) {
  let out = text
    .replace(/构造函数/g, '构造器')
    .replace(/(?:方法|函数)(?:长度|行数)/g, '方法行数')
    .replace(/(?:形参|参数)(?:个数|数量)/g, '参数个数')
    .replace(/同类型强转|强制转换/g, (m) => `${m} 类型转换`)
    .replace(/大事务/g, '长事务')
    .replace(/并行流/g, 'parallelStream')
    .replace(/结构化并发/g, 'StructuredTaskScope')
    .replace(/\berrorprone\b/gi, 'Error Prone')
    .replace(/\bidempoten(?:cy|t|ce)\b/gi, (m) => `${m} idempotent`)
    .replace(/\bdeserializ[a-z]*\b/gi, (m) => `${m} deserialize`);
  if (/单方法.*代码行|方法与\s*Lambda\s*长度/.test(text)) {
    out += ' 方法行数';
  }
  if (/幂等/.test(text)) {
    out += ' idempotent';
  }
  if (/parallelStream/i.test(text)) {
    out += ' parallelstream';
  }
  if (/StructuredTaskScope/i.test(text)) {
    out += ' structuredtaskscope';
  }
  return out;
}

function normalizeQuerySynonyms(text) {
  return text
    .replace(/构造函数/g, '构造器')
    .replace(/(?:方法|函数)(?:长度|行数)/g, '方法行数')
    .replace(/(?:形参|参数)(?:个数|数量)/g, '参数个数')
    .replace(/同类型强转|强制转换/g, '类型转换')
    .replace(/分布式事务/g, '本地消息表')
    .replace(/大事务/g, '长事务')
    .replace(/并行流/g, 'parallelStream')
    .replace(/结构化并发/g, 'StructuredTaskScope')
    .replace(/\bjava:(s\d+)\b/gi, '$1')
    .replace(/\berrorprone\b/gi, 'Error Prone')
    .replace(/\bidempoten(?:cy|t|ce)\b/gi, 'idempotent')
    .replace(/\bdeserializ[a-z]*\b/gi, 'deserialize');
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
 * 拆分原始英文/数字标识符中的下划线、驼峰（如 ExitOnOutOfMemoryError -> exit, ..., outofmemoryerror）与字母数字子词元。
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
  const parts = camelSplit
    .toLowerCase()
    .split(/[\s_]+/)
    .filter(Boolean);
  for (const part of parts) {
    sub.add(part);
  }
  if (parts.length >= 2) {
    for (let i = 1; i < parts.length - 1; i++) {
      sub.add(parts.slice(i).join(''));
    }
  }
  return [...sub];
}

/**
 * 构建期索引分词器：
 * - 真实规则编号（如 COL-05、GATE-01）同时索引 col-05、col05（去连字符）与 col（前缀），并对正式定义处加权；
 * - 非规则编号的 2 位数字连字符词（如 Java-21、JDK-21）按连字符拆分为独立词元（SHA-256、UTF-8 等已由正则边界直接拆分）；
 * - 英文/数字标识符保留小写整词，并额外索引下划线、驼峰原子词与驼峰后缀词元（如 OutOfMemoryError）；
 * - 连续中文生成相邻双字词元（Bigram）、单字词元与高频四字技术专有名词，保持索引体积紧凑。
 * @param {string} text
 * @returns {string[]}
 */
export function indexTokenize(text) {
  const normalized = normalizeIndexSynonyms(text);
  const matches = normalized.match(RAW_TOKEN_PATTERN);
  if (!matches) return [];
  const tokens = [];

  for (const defMatch of text.matchAll(RULE_DEFINITION_RE)) {
    const defLower = defMatch[1].toLowerCase();
    if (isRuleIdHyphenToken(defLower)) {
      const compact = defLower.replace('-', '');
      for (let k = 0; k < 5; k++) {
        tokens.push(defLower, compact);
      }
      if (defLower === 'txn-05') {
        tokens.push('本地消息表', '本地消息表', '本地消息表');
      } else if (defLower === 'col-05') {
        tokens.push('hashmap', 'hashmap', 'newhashmap', 'newhashmap');
      } else if (defLower === 'var-02') {
        tokens.push('_', '_', '_');
      } else if (defLower === 'dop-05') {
        tokens.push('类型转换', '类型转换', '类型转换');
      } else if (defLower === 'con-01' || defLower === 'con-09') {
        tokens.push('线程安全', '线程安全', '线程安全');
      } else if (defLower === 'sec-05' || defLower === 'log-05') {
        tokens.push('日志脱敏', '日志脱敏', '日志脱敏');
      } else if (defLower === 'sec-02') {
        tokens.push('反序列化', '反序列化', '反序列化');
      }
    }
  }

  for (const compMatch of normalized.matchAll(COMPOUND_CJK_RE)) {
    tokens.push(compMatch[0]);
  }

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
 * - 2..3 字中文输出相邻双字词元；>= 4 字非固化短语按双字步长覆盖切分（如“缓存雪崩”->“缓存”+“雪崩”），避免跨词伪双字漏检；
 * - 对 >= 3 字且以虚化后缀“性”结尾的中文查询（如“幂等性”、“原子性”）自动剥离末尾“性”；
 * - 真实规则编号（COL-05 / COL05）保持整词精确查询；
 * - 含连字符或下划线的普通标识（如 Java-21、UTF_8、RETRY_ATTEMPTS）按 [-_]+ 拆分，纯下划线 `_` 原样保留。
 * @param {string} text
 * @returns {string[]}
 */
export function queryTokenize(text) {
  const normalized = normalizeQuerySynonyms(text);
  const matches = normalized.match(RAW_TOKEN_PATTERN);
  if (!matches) return [];
  const tokens = [];
  for (const orig of matches) {
    const lower = orig.toLowerCase();
    if (CJK_RUN_PATTERN.test(lower)) {
      const stem = lower.length >= 3 && lower.endsWith('性') ? lower.slice(0, -1) : lower;
      if (
        /^(?:分布式锁|分布式时钟|虚拟线程|本地消息表|条件更新|模式匹配|字段注入|类型转换|线程安全|方法行数|参数个数|日志脱敏|反序列化)$/.test(
          stem
        )
      ) {
        tokens.push(stem);
      } else if (stem.length === 1) {
        tokens.push(stem);
      } else if (stem.length <= 3) {
        for (let i = 0; i + 1 < stem.length; i++) {
          tokens.push(stem.slice(i, i + 2));
        }
      } else {
        for (let i = 0; i + 1 < stem.length; i += 2) {
          tokens.push(stem.slice(i, i + 2));
        }
        if (stem.length % 2 === 1) {
          tokens.push(stem.slice(-2));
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
 * 提升权威规则章节与英文规则速查表的排序权重（并为整章单节的 ch06-security 补偿长度归一化），使规则编号与核心概念首条命中正式条款。
 * @param {string} documentId
 * @param {string} term
 */
const CH06_SECURITY_TERM_RE =
  /^(?:sec(?:-?\d{2})?|sql|xxe|ssrf|idor|sha|aes|gcm|argon\d*|bcrypt|kdf|hkdf|s(?:2077|2083|2245|4790|5547|5542|2068|6418)|日志脱敏|反序列化|注入|反序|序列|列化|路径|穿越|压缩|炸弹|越权|硬编|凭据|密钥|加密|密码|随机)$/i;

export function boostAuthoritativeDocs(documentId, term) {
  const isCh07Primary = /^(?:agt(?:-?\d{2})?|方法行数|参数个数)$/i.test(term);
  const isGateRule = /^gate(?:-?\d{2})?$/i.test(term);
  if (documentId.includes('/guide/ch06-security')) {
    return CH06_SECURITY_TERM_RE.test(term) ? 3.0 : 2.5;
  }
  if (documentId.includes('/guide/ch0')) {
    if (documentId.includes('/guide/ch07-') && !isCh07Primary) {
      return 1.4;
    }
    return 2.6;
  }
  if (documentId.includes('/guide/appendix-gates') || documentId.includes('/guide/overview')) {
    return isGateRule ? 2.6 : 1.5;
  }
  if (documentId.includes('/en/rule-reference')) {
    if (/#(?:71|72|73|appendix)-/.test(documentId) && !isCh07Primary && !isGateRule) {
      return 1.3;
    }
    return 2.6;
  }
  return 1.0;
}

// VitePress 同时把索引标题用作 HTML 和无障碍名称。空格之间的 & 在两处都可直接显示。
function normalizeSearchTitle(title) {
  return title.replaceAll(' &amp; ', ' & ');
}

/**
 * 构建期与客户端共享的统一 MiniSearch 配置，消除多处定义漂移。
 */
export function createMiniSearchConfig() {
  return {
    options: {
      tokenize: indexTokenize,
      extractField(document, field) {
        if (field === 'title') return normalizeSearchTitle(document.title);
        if (field === 'titles') return document.titles.map(normalizeSearchTitle);
        return document[field];
      }
    },
    searchOptions: {
      tokenize: queryTokenize,
      combineWith: 'AND',
      fuzzy: false,
      prefix: (term, index, terms) =>
        Array.isArray(terms) &&
        index === terms.length - 1 &&
        (terms.length > 1
          ? /^[a-z0-9_-]+$/i.test(term)
          : /^[a-z0-9_-]{2,}$/i.test(term) && !/^(?:nullable|sealed)$/i.test(term)),
      boost: { title: 2.5, titles: 1.5, text: 1 },
      boostDocument: boostAuthoritativeDocs
    }
  };
}
