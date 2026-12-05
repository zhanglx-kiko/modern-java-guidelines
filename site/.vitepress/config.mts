import { defineConfig } from 'vitepress';
import { createMiniSearchConfig } from './search-tokenizer.mjs';

function normalizeBasePath(input?: string): string {
  const trimmed = (input || '/modern-java-guidelines/').trim();
  const withLeading = trimmed.startsWith('/') ? trimmed : `/${trimmed}`;
  return withLeading.endsWith('/') ? withLeading : `${withLeading}/`;
}

const base = normalizeBasePath(process.env.VITEPRESS_BASE);
const siteOrigin = (process.env.VITEPRESS_SITE_ORIGIN || 'https://zhanglx-kiko.github.io').replace(/\/+$/, '');

function gfmSlugify(str: string): string {
  return str
    .trim()
    .toLowerCase()
    .replace(/[^\p{L}\p{N}\s-]/gu, '')
    .replace(/\s+/g, '-');
}

export default defineConfig({
  title: '现代 Java 开发手册（凌霄版）',
  description:
    '面向 JDK 8、21 与 25 的现代 Java 工程规约：零第三方插件 IDEA 检查方案、CI 静态门禁配置与 AI 编程助手护栏（v2.3.3）',
  base,
  cleanUrls: true,
  lastUpdated: false,

  head: [
    ['link', { rel: 'icon', href: `${base}images/favicon.ico`, type: 'image/x-icon' }],
    ['meta', { name: 'theme-color', content: '#2563eb' }],
    ['meta', { property: 'og:type', content: 'website' }],
    ['meta', { property: 'og:title', content: '现代 Java 开发手册（凌霄版）v2.3.3' }],
    [
      'meta',
      {
        property: 'og:description',
        content: '面向 JDK 8 / 21 / 25 团队与 AI Coding Agent 的可执行 Java 开发规范与零插件 IDEA 检查方案'
      }
    ],
    ['meta', { property: 'og:image', content: `${siteOrigin}${base}images/social-preview.png` }],
    ['meta', { name: 'twitter:card', content: 'summary_large_image' }],
    ['meta', { name: 'twitter:image', content: `${siteOrigin}${base}images/social-preview.png` }]
  ],

  markdown: {
    anchor: {
      slugify: gfmSlugify
    }
  },

  locales: {
    root: {
      label: '简体中文',
      lang: 'zh-CN',
      themeConfig: {
        siteTitle: '现代 Java 开发手册（凌霄版）',
        nav: [
          { text: '快速接入', link: '/getting-started' },
          { text: '阅读手册', link: '/guide/overview' },
          { text: 'AI 协同规约', link: '/guide/ch07-ai-coding' },
          { text: '门禁字典', link: '/guide/appendix-gates' },
          { text: '单页全文 / 导出 PDF', link: '/guide/full-manual' },
          {
            text: 'v2.3.3',
            items: [
              {
                text: '下载 IDEA 设置 ZIP（同源直连）',
                link: `${base}downloads/lingxiao-idea-settings.zip`,
                target: '_self'
              },
              {
                text: 'GitHub Releases（含书签版 PDF）',
                link: 'https://github.com/zhanglx-kiko/modern-java-guidelines/releases/tag/v2.3.3'
              },
              {
                text: '浏览 GitHub 仓库',
                link: 'https://github.com/zhanglx-kiko/modern-java-guidelines'
              },
              {
                text: 'Apache-2.0 许可证',
                link: 'https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/LICENSE'
              }
            ]
          }
        ],
        sidebar: [
          {
            text: '工程落地指南',
            items: [
              { text: '快速接入（AI / IDEA / CI）', link: '/getting-started' },
              { text: '凡例、标签约定与 AI 执行协议', link: '/guide/overview' }
            ]
          },
          {
            text: '手册正文（v2.3.3）',
            items: [
              { text: '第一章 编程规约', link: '/guide/ch01-programming' },
              { text: '第二章 异常、错误码、日志与资源安全', link: '/guide/ch02-exception-logging' },
              { text: '第三章 单元测试与契约测试规约', link: '/guide/ch03-testing' },
              { text: '第四章 工程结构与多版本混合治理', link: '/guide/ch04-architecture-build' },
              { text: '第五章 MySQL 数据库、事务与缓存规约', link: '/guide/ch05-mysql-transaction' },
              { text: '第六章 安全编码规约', link: '/guide/ch06-security' },
              { text: '第七章 AI 智能体协同编码专项规约', link: '/guide/ch07-ai-coding' },
              { text: '附录：可执行规则字典与门禁映射', link: '/guide/appendix-gates' }
            ]
          },
          {
            text: '全文检索与打印',
            items: [{ text: '单页完整版（支持打印 PDF）', link: '/guide/full-manual' }]
          }
        ],
        outline: {
          level: [2, 3],
          label: '本页目录'
        },
        docFooter: {
          prev: '上一章',
          next: '下一章'
        },
        darkModeSwitchLabel: '外观主题',
        sidebarMenuLabel: '章节目录',
        returnToTopLabel: '返回顶部',
        langMenuLabel: '切换语言',
        footer: {
          message: '基于 Apache License 2.0 发布',
          copyright: '现代 Java 开发手册（凌霄版）v2.3.3'
        }
      }
    },
    en: {
      label: 'English',
      lang: 'en-US',
      link: '/en/',
      title: 'Modern Java Guidelines (Lingxiao Edition)',
      description:
        'Executable modern Java coding guidelines for JDK 8, 21, and 25: zero-plugin IntelliJ IDEA inspections, CI static gates, and AI coding guardrails (v2.3.3)',
      head: [
        ['meta', { property: 'og:title', content: 'Modern Java Guidelines (Lingxiao Edition) v2.3.3' }],
        [
          'meta',
          {
            property: 'og:description',
            content:
              'Executable modern Java engineering rules for JDK 8 / 21 / 25 teams and AI coding assistants, with zero-plugin IntelliJ IDEA inspections'
          }
        ]
      ],
      themeConfig: {
        siteTitle: 'Modern Java Guidelines',
        nav: [
          { text: 'Quick Start', link: '/en/getting-started' },
          { text: 'Rule Reference (124)', link: '/en/rule-reference' },
          { text: 'Full Manual (ZH)', link: '/guide/overview' },
          {
            text: 'v2.3.3',
            items: [
              {
                text: 'Download IDEA Settings ZIP (Direct)',
                link: `${base}downloads/lingxiao-idea-settings.zip`,
                target: '_self'
              },
              {
                text: 'GitHub Releases (PDF & ZIP)',
                link: 'https://github.com/zhanglx-kiko/modern-java-guidelines/releases/tag/v2.3.3'
              },
              {
                text: 'GitHub Repository',
                link: 'https://github.com/zhanglx-kiko/modern-java-guidelines'
              },
              {
                text: 'Apache-2.0 License',
                link: 'https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/LICENSE'
              }
            ]
          }
        ],
        sidebar: {
          '/en/': [
            {
              text: 'English Guide',
              items: [
                { text: 'Overview', link: '/en/' },
                { text: 'Quick Start (AI / IDEA / CI)', link: '/en/getting-started' },
                { text: 'Rule Reference (All 124 Rules)', link: '/en/rule-reference' }
              ]
            },
            {
              text: 'Full Manual & Examples (ZH)',
              items: [
                { text: 'Conventions & AI Protocol', link: '/guide/overview' },
                { text: 'Ch.1 · Programming Rules', link: '/guide/ch01-programming' },
                { text: 'Ch.2 · Exceptions & Logging', link: '/guide/ch02-exception-logging' },
                { text: 'Ch.3 · Unit & Contract Tests', link: '/guide/ch03-testing' },
                { text: 'Ch.4 · Architecture & Build', link: '/guide/ch04-architecture-build' },
                { text: 'Ch.5 · MySQL & Transactions', link: '/guide/ch05-mysql-transaction' },
                { text: 'Ch.6 · Secure Coding', link: '/guide/ch06-security' },
                { text: 'Ch.7 · AI Agent Guardrails', link: '/guide/ch07-ai-coding' },
                { text: 'Appendix · CI Gate Dictionary', link: '/guide/appendix-gates' }
              ]
            }
          ]
        },
        outline: {
          level: [2, 3],
          label: 'On this page'
        },
        footer: {
          message: 'Released under the Apache License 2.0',
          copyright: 'Modern Java Development Manual (Lingxiao Edition) v2.3.3'
        }
      }
    }
  },

  themeConfig: {
    i18nRouting: false,
    search: {
      provider: 'local',
      options: {
        detailedView: true,
        miniSearch: {
          options: createMiniSearchConfig().options
        },
        locales: {
          root: {
            translations: {
              button: {
                buttonText: '搜索规则编号或关键字（如 COL-05、虚拟线程）',
                buttonAriaLabel: '搜索文档'
              },
              modal: {
                displayDetails: '显示详细摘要',
                noResultsText: '未找到相关条款',
                resetButtonTitle: '清除查询条件',
                footer: {
                  selectText: '跳转',
                  navigateText: '切换',
                  closeText: '关闭'
                }
              }
            }
          },
          en: {
            translations: {
              button: {
                buttonText: 'Search rule IDs or keywords (e.g. COL-05, ScopedValue)',
                buttonAriaLabel: 'Search docs'
              }
            }
          }
        }
      }
    },

    socialLinks: [
      { icon: 'github', link: 'https://github.com/zhanglx-kiko/modern-java-guidelines' }
    ]
  }
});
