---
layout: home

hero:
  name: Modern Java Guidelines
  text: Lingxiao Edition · v2.4.1
  tagline: Executable engineering rules for JDK 8, 21, and 25 teams and AI coding agents. Import a single ZIP into IntelliJ IDEA for native inspections and Alt+Enter quick-fixes with zero third-party plugins.
  actions:
    - theme: brand
      text: Quick Start
      link: /en/getting-started
    - theme: alt
      text: Rule Reference (128)
      link: /en/rule-reference
    - theme: alt
      text: Full Manual (ZH)
      link: /guide/overview
    - theme: alt
      text: GitHub Repository
      link: https://github.com/zhanglx-kiko/modern-java-guidelines

features:
  - title: Multi-LTS Precision (JDK 8 / 21 / 25)
    details: Every rule specifies its exact target bytecode set, covering records, sealed types, pattern matching, virtual threads, ScopedValue, and Gatherers, plus a JDK 11 / 17 transitional whitelist.
  - title: Zero-Plugin IntelliJ Inspections & Quick-Fixes
    details: Built entirely on IntelliJ IDEA's native inspections and Structural Search & Replace (SSR). Import one settings ZIP for real-time diagnostics, Alt+Enter fixes, and lx* live templates.
  - title: Guardrails Against AI Hallucinations
    details: Ships with a Step-0 environment probe protocol, 23 high-frequency AI anti-patterns, standalone English repository instructions for Claude Code, Codex, Cursor, Junie, and Copilot, and a cross-project Agent Skill (Chinese SKILL.md).
  - title: Compile-Time & CI Gate Alignment
    details: Rule IDs map directly to Spotless (palantir-java-format), Lombok compiler flags, PMD 7.x (7.16 or later), JSpecify + Error Prone / NullAway, ArchUnit, and SonarQube quality profiles.
---

## Connect AI Coding Assistants

English-only repositories can drop in standalone [`ai/AGENTS.en.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/AGENTS.en.md) (for `AGENTS.md` or `CLAUDE.md`), [`ai/.cursor/rules/lingxiao-java.en.mdc`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.cursor/rules/lingxiao-java.en.mdc), and [`ai/.github/copilot-instructions.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.github/copilot-instructions.md) (see [Quick Start](/en/getting-started)). Cross-project bilingual agents can also install the bundled Agent Skill (`SKILL.md` & `references/` in Chinese):

```bash
npx skills add zhanglx-kiko/modern-java-guidelines
```

## Real-Time Editor Diagnostics & `Alt+Enter` Quick-Fixes

Import `lingxiao-idea-settings.zip` to detect violations as you type and preview modern replacements before applying. The animation below illustrates two SSR quick-fixes (`[COL-05]` and `[NUM-02]`; inside IntelliJ IDEA, custom SSR tooltips show the ASCII rule ID with a Chinese description while the `Alt+Enter` replacement code is identical. Expand below for actual IDE screenshots):

![Animated walkthrough of zero-plugin IntelliJ IDEA SSR inspections and Alt+Enter quick-fixes](/images/idea-quickfix-demo.gif)

<details>
<summary>View actual IntelliJ IDEA screenshots (<code>[COL-05]</code> & <code>[NUM-02]</code>)</summary>

![IDEA replaces legacy HashMap capacity math with HashMap.newHashMap on JDK 21](/images/idea-quickfix-col05.jpg)

![IDEA replaces BigDecimal.toString() with toPlainString() for JDBC parameters](/images/idea-preview-num02.jpg)

</details>
