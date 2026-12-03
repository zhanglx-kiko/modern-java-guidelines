const TOKEN_PATTERN = /[A-Za-z]+-\d+|[A-Za-z0-9_]+|[\u4e00-\u9fff]+/g;
const CJK_RUN_PATTERN = /^[\u4e00-\u9fff]+$/;

/**
 * 构建期索引分词器：
 * - 规则编号（如 COL-05、TXN-04）保留完整词元并同时索引字母前缀（如 col）；
 * - 英文/数字标识符转小写整词索引；
 * - 连续中文同时生成相邻双字词元（Bigram）与单字词元（供单字搜索兜底）。
 */
export function indexTokenize(text: string): string[] {
  const matches = text.toLowerCase().match(TOKEN_PATTERN);
  if (!matches) return [];
  const tokens: string[] = [];
  for (const raw of matches) {
    if (CJK_RUN_PATTERN.test(raw)) {
      for (let i = 0; i < raw.length; i++) {
        tokens.push(raw[i]);
        if (i + 1 < raw.length) {
          tokens.push(raw.slice(i, i + 2));
        }
      }
    } else {
      tokens.push(raw);
      const dashIdx = raw.indexOf('-');
      if (dashIdx > 0) {
        tokens.push(raw.slice(0, dashIdx));
      }
    }
  }
  return tokens;
}

/**
 * 客户端查询分词器：
 * - 2 字及以上的连续中文只输出相邻双字词元（例如“虚拟线程” -> ["虚拟", "拟线", "线程"]），
 *   配合 combineWith: 'AND' 实现精确短语级命中，彻底杜绝单字“程 / 线”误匹配“编程 / 红线”；
 * - 仅当用户输入单个汉字（如“锁”）时才使用单字匹配。
 */
export function queryTokenize(text: string): string[] {
  const matches = text.toLowerCase().match(TOKEN_PATTERN);
  if (!matches) return [];
  const tokens: string[] = [];
  for (const raw of matches) {
    if (CJK_RUN_PATTERN.test(raw)) {
      if (raw.length === 1) {
        tokens.push(raw);
      } else {
        for (let i = 0; i + 1 < raw.length; i++) {
          tokens.push(raw.slice(i, i + 2));
        }
      }
    } else {
      tokens.push(raw);
    }
  }
  return tokens;
}
