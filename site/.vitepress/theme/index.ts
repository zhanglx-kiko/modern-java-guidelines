import DefaultTheme from 'vitepress/theme';
import type { Theme } from 'vitepress';
import { inBrowser } from 'vitepress';
import { toRaw, watch } from 'vue';
import { createMiniSearchConfig } from '../search-tokenizer.mjs';
import './custom.css';

const theme: Theme = {
  extends: DefaultTheme,
  enhanceApp({ siteData }) {
    // 1. 构建期 JSON.stringify(siteData) 会剥离函数属性；
    // 2. 开发模式（vitepress dev）下 siteData.value 被 Vue readonly() 包裹，需通过 toRaw 解包挂载，并监听 HMR 重载。
    watch(
      siteData,
      (val) => {
        const raw = toRaw(val);
        const search = raw?.themeConfig?.search;
        if (search?.provider === 'local') {
          search.options = search.options || {};
          search.options.detailedView = true;
          search.options.miniSearch = createMiniSearchConfig();
        }
      },
      { immediate: true }
    );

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
