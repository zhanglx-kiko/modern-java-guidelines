---
layout: home

hero:
  name: 现代 Java 开发手册
  text: 凌霄版 · v2.4.0
  tagline: 面向 JDK 8 / 21 / 25 研发团队与 AI 编程助手的可执行工程规约。导入设置 ZIP 即可启用 IDEA 原生检查与自动修复，无需安装第三方插件。
  actions:
    - theme: brand
      text: 30 秒快速接入
      link: /getting-started
    - theme: alt
      text: 阅读手册正文
      link: /guide/overview
    - theme: alt
      text: 第七章 · AI 协同规约
      link: /guide/ch07-ai-coding
    - theme: alt
      text: GitHub 仓库
      link: https://github.com/zhanglx-kiko/modern-java-guidelines

features:
  - title: 跨代精确分级（JDK 8 / 21 / 25）
    details: 每条规则均按目标字节码集合标注适用版本，覆盖 record、sealed、模式匹配、虚拟线程、ScopedValue 与 Gatherers，并提供 JDK 11 / 17 过渡期降级白名单。
  - title: 零第三方插件 IDEA 检查与自动修复
    details: 基于 IntelliJ IDEA 内置检查与结构化搜索替换（SSR）构建，直接导入设置 ZIP 即可获得实时诊断、Alt+Enter 自动修复与 lx* 实时代码模板，不受第三方插件停更制约。
  - title: 专治 AI 编程老旧写法与跨代幻觉
    details: 内置 Step-0 环境核对协议与 23 条 AI 高频反模式黑名单，配套标准 Agent Skill（SKILL.md）及 AGENTS.md、CLAUDE.md、Cursor、Junie、Copilot 项目级指引。
  - title: 编译与 CI 全链路自动化门禁
    details: 规约条款与 Spotless（Maven / Gradle 增量锁版）、Lombok 编译拦截、PMD 7.x（7.16 起）、JSpecify + Error Prone / NullAway、ArchUnit 及 SonarQube 逐一映射。
---

## 编辑器诊断与自动修复预览

导入 `lingxiao-idea-settings.zip` 后，IDEA 直接在编码阶段标出违规写法并提供 `Alt+Enter` 修复预览（下图演示 `[COL-05]` 与 `[NUM-02]` 连续触发自动修复流程，下方可展开查看 IDEA 实机截图）：

![零第三方插件 IDEA 结构化搜索检查与 Alt+Enter 自动修复流程演示](/images/idea-quickfix-demo.gif)

<details>
<summary>展开查看 IDEA 实机诊断与自动修复截图</summary>

![JDK 21 示例中，IDEA 将手算容量公式替换为 HashMap.newHashMap 调用](/images/idea-quickfix-col05.jpg)

![IDEA 将 JDBC 金额文本参数的 toString() 替换为 toPlainString()](/images/idea-preview-num02.jpg)

</details>

## 接入 AI 编程工具

支持 Claude Code、Codex、Antigravity、Cursor 等兼容 Agent Skills 规范的工具一键安装跨项目技能；JetBrains Junie 与 GitHub Copilot（及仓库级固定规则场景）可直接使用仓库 [`ai/`](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/ai) 目录下的项目级指引文件（详见[快速接入指南](/getting-started)）：

```bash
npx skills add zhanglx-kiko/modern-java-guidelines
```
