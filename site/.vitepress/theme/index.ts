import DefaultTheme from 'vitepress/theme';
import type { Theme } from 'vitepress';
import { inBrowser } from 'vitepress';
import { indexTokenize, queryTokenize } from '../search-tokenizer';
import './custom.css';

const theme: Theme = {
  extends: DefaultTheme,
  enhanceApp({ siteData }) {
    // VitePress 构建时 JSON.stringify(siteData) 会剥离函数属性，需在客户端运行时重新挂载分词器与前缀规则
    const search = siteData.value.themeConfig?.search;
    if (search?.provider === 'local') {
      search.options = search.options || {};
      search.options.detailedView = true;
      search.options.miniSearch = {
        ...search.options.miniSearch,
        options: {
          ...search.options.miniSearch?.options,
          tokenize: indexTokenize
        },
        searchOptions: {
          ...search.options.miniSearch?.searchOptions,
          tokenize: queryTokenize,
          combineWith: 'AND',
          fuzzy: false,
          prefix: (term: string) => /^[a-z0-9_-]{2,}$/i.test(term),
          boost: { title: 4, titles: 2, text: 1 }
        }
      };
    }

    // 为旧访客迁移开启搜索结果正文摘要视图（仍保留后续手动切换开关的能力）
    if (inBrowser) {
      try {
        const migratedKey = 'lingxiao:search-detailed-v2';
        if (!window.localStorage.getItem(migratedKey)) {
          window.localStorage.setItem('vitepress:local-search-detailed-list', 'true');
          window.localStorage.setItem(migratedKey, '1');
        }
      } catch {
        // ignore storage restrictions
      }
    }
  }
};

export default theme;
