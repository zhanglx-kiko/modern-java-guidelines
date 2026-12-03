# Modern Java Development Manual (Lingxiao Edition)

[简体中文](./README.md) · **English**

[![Version](https://img.shields.io/badge/version-v2.3.2-2563eb)](https://github.com/zhanglx-kiko/modern-java-guidelines/releases/tag/v2.3.2)
[![CI](https://github.com/zhanglx-kiko/modern-java-guidelines/actions/workflows/verify.yml/badge.svg)](https://github.com/zhanglx-kiko/modern-java-guidelines/actions/workflows/verify.yml)
[![JDK](https://img.shields.io/badge/JDK-8%20%7C%2021%20%7C%2025-0f766e)](#versioning-and-maintenance)
[![IntelliJ IDEA](https://img.shields.io/badge/IntelliJ%20IDEA-Zero--Plugin%20Inspections-ea580c)](#configure-intellij-idea-for-projects)
[![AI Coding](https://img.shields.io/badge/AI%20Coding-Skill%20%26%20Rules-7c3aed)](#connect-ai-coding-tools)
[![License](https://img.shields.io/badge/License-Apache%202.0-475569)](./LICENSE)

**Executable modern Java engineering rules for JDK 8, 21, and 25 teams and AI coding assistants.**
Import a single settings archive into IntelliJ IDEA for real-time diagnostics and `Alt+Enter` quick-fixes with zero third-party plugins, backed by Maven / Gradle CI gates and drop-in guardrails for Claude Code, Codex, Cursor, Antigravity, JetBrains Junie, and GitHub Copilot.

[**Online Docs (EN)**](https://zhanglx-kiko.github.io/modern-java-guidelines/en/) · [**Rule Reference (124 Rules, EN)**](https://zhanglx-kiko.github.io/modern-java-guidelines/en/rule-reference) · [**Full Manual (ZH)**](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md) · [**Download IDEA Settings ZIP**](./idea/dist/lingxiao-idea-settings.zip) · [**Releases (PDF & ZIP)**](https://github.com/zhanglx-kiko/modern-java-guidelines/releases) · [**AI Integration**](#connect-ai-coding-tools) · [**CI Gates**](#connect-build-and-ci-quality-gates)

---

## Why Lingxiao Edition?

The manual synthesizes Java conventions from Alibaba and Huawei, OpenJDK guides on Local Variable Type Inference (Stuart Marks) and Data-Oriented Programming (Brian Goetz), JSpecify 1.0 nullness contracts, and SonarSource Java rules, paired with locked `palantir-java-format` formatting. It closes the gap between legacy JDK 8 style guides and modern LTS + AI-assisted workflows:

| Dimension | Legacy Guidelines & Plugin Pain Points | Lingxiao Edition (v2.3.2) |
| --- | --- | --- |
| **Target JDK Generations** | Focused on JDK 8; lacks boundaries for modern LTS primitives | Scoped by `[JDK 8]`, `[JDK 21]`, and `[JDK 25]`, covering `record`, `sealed`, pattern matching, virtual threads, `ScopedValue`, and `Gatherers`, plus a JDK 11 / 17 transitional whitelist |
| **Local IntelliJ Inspections** | Legacy `p3c` plugin AST parser fails on `record`, `sealed`, pattern matching, and JDK 25 syntax | Built on IntelliJ IDEA native inspections + Structural Search & Replace (SSR) in one settings ZIP (**no third-party plugins required**), with `Alt+Enter` quick-fixes and `lx*` live templates |
| **AI Coding Collaboration** | Written only for humans; AI tools emit outdated boilerplate, `@Data`/`@Autowired`, or cross-version API hallucinations | Ships a Step-0 environment probe protocol, **23 high-frequency AI anti-patterns**, standalone English repository guardrails, and a cross-project Agent Skill |
| **Null Safety & CI Gates** | Relies on runtime null checks or unaligned formatters | Rule IDs map directly to `lombok.config`, Spotless (`palantir-java-format`), PMD 7.16+, JSpecify + Error Prone / NullAway, ArchUnit, and SonarQube |

> **Language Coverage Note**:
> - **Pure-English Assets**: Standalone English AI guardrails ([`ai/AGENTS.en.md`](./ai/AGENTS.en.md), [`ai/.cursor/rules/lingxiao-java.en.mdc`](./ai/.cursor/rules/lingxiao-java.en.mdc), and [`ai/.github/copilot-instructions.md`](./ai/.github/copilot-instructions.md)) and the online 124-rule [**Rule & Gate Reference**](https://zhanglx-kiko.github.io/modern-java-guidelines/en/rule-reference) are written in English.
> - **Configs & Chinese-Authored Text**: IDEA code styles, `.editorconfig`, `configs/**` (`lombok.config`, Spotless, PMD, Error Prone + NullAway, ArchUnit, SonarQube), and `examples/` execute directly in any Java repository, though inline file comments, XML `<description>` tags, Javadocs, custom SSR/ArchUnit/PMD messages, the root manual [`现代 Java 开发手册（凌霄版）.md`](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md), and the `skills/modern-java-guidelines` Agent Skill are written in Chinese. Every rule message is prefixed with an ASCII rule ID (`[COL-05]`, `[NUM-02]`, `[TXN-04]`) for direct lookup in the English Rule Reference, and all operational config switches are documented in English below.

### Real-Time Editor Diagnostics & `Alt+Enter` Quick-Fixes

Once imported, IntelliJ IDEA flags violations as you type and previews modern Java replacements before applying. The animation below walks through two real SSR quick-fixes (`[COL-05]` and `[NUM-02]`; inside IntelliJ IDEA, custom SSR tooltips show the ASCII rule ID with a Chinese description while the `Alt+Enter` replacement code is identical. Expand below for actual IDE screenshots):

![Animated walkthrough of zero-plugin IntelliJ IDEA SSR inspections and Alt+Enter quick-fixes](./docs/images/idea-quickfix-demo.gif)

<details>
<summary>View actual IntelliJ IDEA screenshots: <code>HashMap.newHashMap</code> (<code>[COL-05]</code>), JDBC <code>toPlainString()</code> (<code>[NUM-02]</code>), and fixed-capacity handling</summary>

![In JDK 21 examples, IDEA replaces manual load-factor math with HashMap.newHashMap](./docs/images/idea-quickfix-col05.jpg)

![IDEA replaces BigDecimal.toString() with toPlainString() in JDBC parameters](./docs/images/idea-preview-num02.jpg)

`[COL-05]` allows explicit integer-literal capacities (such as `new HashMap<>(16)`, no warning), flags `new HashMap<>(orderNos.size())` for manual migration, and provides an `Alt+Enter` quick-fix on explicit-type `new HashMap<K, V>((int) (col.size() / 0.75F + 1.0F))` calls (such as `var` declarations) to `HashMap.<K, V>newHashMap(col.size())` on JDK 21+:

![Fixed literal capacity 16 passes cleanly while passing orderNos.size() directly is flagged](./docs/images/idea-col05-capacity.png)

</details>

---

## Connect AI Coding Tools

### Option 1: Commit Repository-Level Instructions (Recommended for English-Only & Team Repos)

Version-controlled repository instructions work across Claude Code, Codex, Antigravity, Cursor, JetBrains Junie, and GitHub Copilot:

1. **English-only repositories** can copy [`ai/AGENTS.en.md`](./ai/AGENTS.en.md), [`ai/.cursor/rules/lingxiao-java.en.mdc`](./ai/.cursor/rules/lingxiao-java.en.mdc), and [`ai/.github/copilot-instructions.md`](./ai/.github/copilot-instructions.md) **standalone**. Each file inlines the full JDK 8/11/17/21/25 boundaries, 4-layer dependency rules, Spring Boot / Jakarta / Jackson 3 namespaces, transaction/concurrency/SSRF guardrails, and test import whitelists without requiring the Chinese manual file (for JetBrains Junie in English repos, copy [`ai/AGENTS.en.md`](./ai/AGENTS.en.md) to `.junie/guidelines.md`).
2. **Bilingual or Chinese repositories** using the `(Chinese)` templates below (or teams wanting agents to look up full clause code samples locally) should also copy [`现代 Java 开发手册（凌霄版）.md`](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md) with its original filename to the repository root.

| Tool | Source File | Target Path (Relative to Repo Root) |
| --- | --- | --- |
| Codex, Antigravity & `AGENTS.md` tools (English, standalone) | [AGENTS.en.md](./ai/AGENTS.en.md) | `AGENTS.md` |
| Claude Code (English, standalone) | [AGENTS.en.md](./ai/AGENTS.en.md) | `CLAUDE.md` |
| Cursor (English, standalone) | [Project Rule (EN)](./ai/.cursor/rules/lingxiao-java.en.mdc) | `.cursor/rules/lingxiao-java.mdc` |
| JetBrains Junie (English, standalone) | [AGENTS.en.md](./ai/AGENTS.en.md) | `.junie/guidelines.md` |
| GitHub Copilot (English, standalone) | [Repository Instructions](./ai/.github/copilot-instructions.md) | `.github/copilot-instructions.md` |
| Codex, Antigravity & `AGENTS.md` tools (Chinese) | [AGENTS.md](./ai/AGENTS.md) | `AGENTS.md` |
| Claude Code (Chinese) | [CLAUDE.md](./ai/CLAUDE.md) | `CLAUDE.md` |
| Cursor (Chinese) | [Project Rule (ZH)](./ai/.cursor/rules/lingxiao-java.mdc) | `.cursor/rules/lingxiao-java.mdc` |
| JetBrains Junie (Chinese) | [Project Guidelines (ZH)](./ai/.junie/guidelines.md) | `.junie/guidelines.md` |

### Option 2: Install as a Cross-Project Agent Skill

For tools supporting the Agent Skills specification (Claude Code, Codex, Antigravity, Cursor), [`skills/modern-java-guidelines`](./skills/modern-java-guidelines/SKILL.md) bundles chapter-split `references/` slices for offline lookup across repositories without per-repo file copies. *(Note: `SKILL.md`, `references/`, and `agents/openai.yaml` in this skill are authored in Chinese; bilingual LLMs follow them accurately, whereas strictly English-only environments should prefer Option 1 above.)*

```bash
npx skills add zhanglx-kiko/modern-java-guidelines
```

For offline or air-gapped environments, copy [`skills/modern-java-guidelines`](./skills/modern-java-guidelines/) directly to `~/.claude/skills/` (Claude Code) or `~/.agents/skills/` (Codex, Antigravity, Cursor; on Windows, `~` maps to `%USERPROFILE%`). If a developer has both the global Skill and a repository instruction file, repository-specific overrides take precedence.

---

## Configure IntelliJ IDEA for Projects

### Import Settings ZIP

1. Download the [IDEA Settings ZIP](./idea/dist/lingxiao-idea-settings.zip). In IntelliJ IDEA, choose **`File → Manage IDE Settings → Import Settings`**, select the unextracted `.zip` archive, and restart when prompted.
2. Under **`Settings → Editor → Inspections`**, select the profile matching your module's target bytecode:
   - Choose `Lingxiao-JDK8`, `Lingxiao-JDK21`, or `Lingxiao-JDK25` for JDK 8, 21, or 25 projects.
   - **Transitional JDK 11 / 17 projects**: Select **`Lingxiao-JDK8`** as the base profile. Because language-level syntax bounds are enforced by `javac --release`, `Lingxiao-JDK8` does **not** block allowed JDK 11 / 17 syntax (`var`, `record`, `List.of`, `Stream.toList()`), while omitting JDK 19+/21+ migration suggestions (`HashMap.newHashMap`, record deconstruction; note that `RES-04` and `TST-05` SSR checks below reside only in `Lingxiao-JDK21`/`JDK25`. See [Versioning and Maintenance](#versioning-and-maintenance) for the full whitelist).
   - Under **`Settings → Editor → Code Style → Java`**, select the `Lingxiao` code style scheme.
3. **Enable context-dependent inspections by package scope**: Generic profiles keep role-sensitive checks disabled by default. Search by rule ID in `Settings → Editor → Inspections` and enable them on custom package scopes (to share across a team in Git, first choose `Copy to Project` on the inspection profile, check **Share scope** on custom scopes, and commit both `.idea/inspectionProfiles/` and `.idea/scopes/`; see [JetBrains Scopes Documentation](https://www.jetbrains.com/help/idea/configuring-scopes-and-file-colors.html)):
   - `TIM-06`: Enable 3 no-arg `now()` SSR checks (`LocalDate`, `LocalDateTime`, `Instant`) on business packages (inject `Clock` instead; `ZonedDateTime.now()` is additionally covered by ArchUnit);
   - `COL-09`: Forbid `parallelStream()` on online Web/RPC request packages;
   - `SEC-04`: Enforce `SecureRandom` in OTP, token, and security-sensitive modules;
   - `AGT-08`: Flag `Thread.sleep` when awaiting asynchronous results;
   - `RES-04` (`Lingxiao-JDK21` / `JDK25`): Flag locale-sensitive JDK 15+ `String.formatted(...)` calls in machine-readable protocol modules (replace with `String.format(Locale.ROOT, ...)`);
   - `TST-05` (`Lingxiao-JDK21` / `JDK25`): Replace `@MockBean` with `@MockitoBean` in Spring Boot 3.4+ / 4.x test modules.

> **IDE Prerequisites & Upgrade Notes**: Compatible with both IntelliJ IDEA Community and Ultimate, requiring no scripts, third-party plugins, or project dependency changes. Use an IDE release that supports your target Java language level (2022.3+ for JDK 8/11/17, 2023.3+ for JDK 21, 2025.3+ for JDK 25). Keep the bundled **Structural Search** plugin enabled; if the bundled **Groovy** plugin has been disabled, re-enable it, otherwise the two `[COL-05]` script-filtered inspections in `Lingxiao-JDK21` and `Lingxiao-JDK25` will silently not run. Re-importing a newer ZIP overwrites global profiles of the same name (use project-level profiles when customizing `<scope>` bindings). Teams versioning `.idea/` files must also update `.idea/inspectionProfiles/` and `.idea/codeStyles/` XMLs while preserving custom `<scope>` entries and `.idea/scopes/`.

### Individual Import & Team Sharing

| Asset | Usage |
| --- | --- |
| [JDK 8 Profile](./idea/inspections/lingxiao-jdk8.xml) · [JDK 21 Profile](./idea/inspections/lingxiao-jdk21.xml) · [JDK 25 Profile](./idea/inspections/lingxiao-jdk25.xml) | In `Settings → Editor → Inspections`, open the gear menu and select `Import Profile` (delete or rename any existing global profile of the same name first). |
| [IDEA Code Style](./idea/codestyle/lingxiao-codestyle.xml) · [.editorconfig](./.editorconfig) | In `Settings → Editor → Code Style → Java`, select `Import Scheme → IntelliJ IDEA code style XML`. Place `.editorconfig` at your repository root. |
| [JDK 21 Team Template](./idea/project-template/.idea/) | Share `codeStyles/` and `inspectionProfiles/` in `.idea/`. `Project Default` enforces JDK 21 rules. |
| JDK 8 / 11 / 17 / 25 Team Projects | Import the base XML (`JDK 8` for 8/11/17, `JDK 25` for 25), choose `Copy to Project`, select the project profile, and commit `.idea/inspectionProfiles/` (plus shared `.idea/scopes/` and `.idea/codeStyles/`). Multi-JDK projects can set the lowest baseline as project default and enable JDK 21 / 25 checks per module scope. [JetBrains Profile Docs](https://www.jetbrains.com/help/idea/customizing-profiles.html) |

### Live Templates

Live templates are included automatically when importing the Settings ZIP (for standalone installation, copy [Lingxiao.xml](./idea/templates/Lingxiao.xml) into your IDEA configuration `templates/` directory and restart). Type an abbreviation in the Java editor and press `Tab`; `lxlog`, `lxnull`, and `lxtest` apply to modules with SLF4J, JSpecify, and JUnit Jupiter on the classpath:

| Abbreviation | Purpose | Rule |
| --- | --- | --- |
| `lxlog` | Declare SLF4J `Logger` field | `[LOG-01]` |
| `lxnull` | Declare `@NullMarked` in `package-info.java` | `[NUL-02]` |
| `lxlock` | Acquire lock and release inside `try / finally` | `[CON-03]` |
| `lxbd` | Convert integer cents to 2-decimal `BigDecimal` | `[NUM-02]` |
| `lxtodo` | Record `TODO` owner, date, and cleanup condition | `[CMT-04]` |
| `lxtest` | Scaffold JUnit Jupiter `shouldBehaviorWhenCondition` test | `[TST-03]` |

---

## Explore Paired Examples in IDEA

Open [examples](./examples/) in IntelliJ IDEA as a Maven project with JDK 21 or later. The project preloads the `Lingxiao Examples JDK21` inspection profile with example scopes enabled.

Browse [compliant](./examples/src/main/java/com/lingxiao/guidelines/compliant/) and [violations](./examples/src/main/java/com/lingxiao/guidelines/violations/) Java sources (expected-diagnostic comments combine ASCII rule IDs with Chinese notes), press `Alt+Enter` on lines marked `QUICK_FIX`, or run `mvn verify` in `examples/` with `JAVA_HOME` pointing to JDK 21+ to execute the [example test suite](./examples/src/test/java/com/lingxiao/guidelines/compliant/).

---

## Connect Build and CI Quality Gates

Configure build checks independently from editor inspections according to each module's target JDK and build tool. Per `[BLD-01]`, run developer and CI build daemons on **JDK 21 or JDK 25** as the host `JAVA_HOME`, isolating legacy JDK 8 / 11 / 17 bytecode via `<release>` or Toolchains so modern formatter and static-analysis plugins run cleanly. Existing codebases can roll out gates incrementally using Spotless `ratchetFrom`, submodule-scoped `lombok.config`, package-by-package `@NullMarked`, PMD `<exclude-pattern>` entries in `lingxiao-pmd.xml`, ArchUnit `FreezingArchRule.freeze(...)`, and SonarQube New Code Quality Gates.

| Tool | Configuration & Scope |
| --- | --- |
| Lombok | [lombok.config](./configs/lombok.config) turns `@SneakyThrows`, `@Data`, `@Cleanup`, `val`, and `@Synchronized` into compiler errors (`[DOP-10]`; place at root for new repositories or inside migrated submodules). |
| PMD 7.16+ | [PMD Ruleset](./configs/pmd/lingxiao-pmd.xml) (usable with Maven `maven-pmd-plugin` or Gradle `pmd` plugin) checks numeric handling, locale safety, resource lifecycle, exceptions, and complexity. Limits business methods and ordinary constructors to 5 parameters; single-constructor Spring components (`@Service`, `@RestController`, etc.) and `@Autowired` / `@Inject` constructors are exempt (custom composed Spring annotations are exempt on single-constructor classes when added to the `ClassDeclaration` annotation list in `ExcessiveParameterList`'s XPath; its violation message is prefixed with `[AGT-09]`). |
| SonarQube | [JDK 21 Quality Profile](./configs/sonar/lingxiao-sonar-profile-jdk21.xml) (import via `Quality Profiles → Restore`). For **JDK 25** modules, set `sonar.java.source=25`, enable `java:S7467` (`_`), `java:S7481` (`Gatherers`), and `java:S8432` (`ScopedValue`), and disable `java:S6906` (`synchronized` pinning resolved by JEP 491); for **JDK 8 / 11 / 17**, set `sonar.java.source` accordingly. If your SonarQube edition lacks taint analysis, remove the two `<rule>` blocks for `javasecurity:S5145` and `javasecurity:S2083` near the bottom of the XML before importing (note: `S107` sets `constructorMax=255` because constructor parameter caps are enforced by PMD). IDEA method and lambda length checks count **non-comment statements** (limits `80` and `5`), whereas SonarQube checks **effective lines of code** (`<= 80` and `<= 5`). Running `./mvnw verify` alone does not trigger Sonar merge blocking; pipelines must run the Sonar scanner and verify the Quality Gate (e.g., `-Dsonar.qualitygate.wait=true`). |
| Spotless | [Maven Config](./configs/spotless/maven-spotless-snippet.xml) · [Gradle Config](./configs/spotless/gradle-spotless-snippet.kts). Locks `palantir-java-format` (`2.103.0`), forbids production wildcard imports, and permits only three test static wildcard imports: `org.junit.jupiter.api.Assertions.*`, `org.assertj.core.api.Assertions.*`, and `org.mockito.Mockito.*`. On **JDK 25** modules, also uncomment `<forbidModuleImports />` / `forbidModuleImports()` (`[FMT-02]`). |
| Error Prone & NullAway | [Maven Snippet](./configs/errorprone-nullaway/maven-nullaway-snippet.xml) (for `[JDK 21+]` modules; Gradle projects can pass the same compiler flags) checks `@NullMarked` packages at compile time with `org.jspecify:jspecify:1.0.0`. Keep `-XDcompilePolicy=simple` and `--should-stop=ifError=FLOW`, keep `-Xplugin:ErrorProne` plus all `-Xep*` flags inside a **single `<arg>` element**, and pass both `--add-exports` and `--add-opens` `jdk.compiler` module-access flags according to how `javac` is launched (`.mvn/jvm.config` in-process vs `-J` prefixes for `<fork>true</fork>` or Toolchains). On **OpenJDK 21.0.8+** (`javac`), also uncomment `-XDaddTypeAnnotationsToSymbol=true`. [JSpecify Dependency Guide](https://jspecify.dev/docs/using/) · [Error Prone Maven Flags](https://errorprone.info/docs/installation#maven) |
| ArchUnit | [Architecture Test Template](./configs/archunit/LingxiaoArchitectureTest.java) (`archunit-junit5`; Javadocs and `.because(...)` failure strings are in Chinese prefixed with rule IDs) checks 4-layer unidirectional dependencies, no field injection, no `System.out`/`java.util.logging`, no no-arg `now()` or `ZoneId.systemDefault()`, no `parallelStream()` in online request packages, and no public `ScopedValue` fields. Replace the root package name, scope business/online packages as needed (time rules scan all production classes under the root package by default), and extend custom contract rules (such as raw enums in RPC DTOs) per project; review shared multi-entry code along actual call chains. |

Spotless uses `origin/main` as its default incremental baseline (`ratchetFrom`). Ensure CI checkouts include `origin/main` and merge-base history (for example, `fetch-depth: 0` in GitHub Actions `actions/checkout` or an explicit `git fetch origin main`), or update `ratchetFrom` if your default branch differs. Format with `./mvnw spotless:apply` (Gradle: `./gradlew spotlessApply`) and check with `./mvnw verify` (Gradle: `./gradlew check`). The IDEA `Lingxiao` code style aligns indentation, 120-column width, and braces during editing, while the locked Spotless formatter serves as the authoritative layout gate.

---

## Manual Chapter Overview

For concise English summaries of all 124 rules, see the online [**Rule & Gate Reference**](https://zhanglx-kiko.github.io/modern-java-guidelines/en/rule-reference). The full Chinese chapters below include extended rationales and positive/negative Java code samples:

| Section (Chinese Manual) | Core Topics Covered |
| --- | --- |
| [Conventions, Version Tags & AI Execution Protocol](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#凡例标签约定与-ai-执行协议) | Rule triad (`[ID]` + severity + version set), JDK 11 / 17 downgrade whitelist, AI Step-0 protocol, and conflict resolution priority |
| [Chapter 1 · Programming Conventions](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第一章-编程规约) | Naming, formatting, `BigDecimal` precision, `var` / `_`, OOP & DOP (`record` / `sealed`), JSpecify null safety, `Clock` time, streams, virtual threads & `ScopedValue` |
| [Chapter 2 · Exceptions, Error Codes, Logging & Resources](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第二章-异常错误码日志与资源安全) | Interrupt restoration, A/B/C error-code taxonomy, `try-with-resources`, `Locale.ROOT`, and SLF4J structured logging |
| [Chapter 3 · Unit & Contract Testing](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第三章-单元测试与契约测试规约) | JUnit Jupiter + AssertJ assertions, Awaitility async verification, and cross-process contract compatibility tests |
| [Chapter 4 · Project Structure & Multi-Version Governance](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第四章-工程结构与多版本混合治理) | 4-layer architecture, dual-track object models, Maven / Gradle toolchain isolation, Spring Boot 2.7 / 3.x / 4.x matrix & shared SDK rules |
| [Chapter 5 · MySQL, Transactions & Caching](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第五章-mysql-数据库事务与缓存规约) | Schema & indexing, MyBatis dynamic predicate safety, short transactions, conditional updates, durable idempotency & Outbox delivery |
| [Chapter 6 · Secure Coding](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第六章-安全编码规约) | SQLi defense, path-traversal & zip-bomb guards, modern cryptography, zero hardcoded secrets, IDOR prevention & full-range SSRF defense |
| [Chapter 7 · AI Coding Agent Rules](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第七章-ai-智能体协同编码专项规约) | Anti-hallucination rules, cross-generation API matrix, end-to-end reference implementation, 8-point DoD & **23 AI anti-patterns** |
| [Appendix · Executable Rule Dictionary & CI Gate Mapping](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#附录可执行规则字典与自动化门禁映射表) | Coverage boundaries across compile-time, static, architectural, runtime, and manual review gates |

---

## Versioning and Maintenance

- **Version Tag Semantics**: `All` (`[全版本]`) denotes `{8, 21, 25}` and applies equally to transitional JDK 11 / 17 projects. `[JDK 8]`, `[JDK 21]`, and `[JDK 25]` target their respective bytecode levels; `[JDK 21+]` covers JDK 21 and 25.
- **Transitional JDK 11 / 17 Downgrade Rule**: Version-specific rules fall back to `[JDK 8]`, unlocking only finalized features on the whitelist. `JDK 11+` unlocks `var`, `List/Set/Map.of`, `Optional.isEmpty()`, `Optional.orElseThrow()`, `String.isBlank/strip`, `Collection.toArray(IntFunction)`, and `HttpClient`. `JDK 17` additionally unlocks text blocks (`"""`), `record`, `sealed`, `instanceof` type patterns, arrow `switch ->`, and `Stream.toList()`. Never use `HashMap.newHashMap(n)` (19+), `Math.clamp` (21+), `SequencedCollection` (21+), `switch` type/record pattern matching or `case null` (21+), or virtual threads (21+) on `JDK 17`.
- **Artifact & Documentation Sync**:
  - After editing [IDEA configuration sources](./idea/), run `pwsh -File ./scripts/build-idea-artifacts.ps1` ([build script](./scripts/build-idea-artifacts.ps1)) from the repository root with cross-platform PowerShell 7 to regenerate `idea/project-template/`, `examples/.idea/`, and `idea/dist/lingxiao-idea-settings.zip`.
  - After editing the manual text, run `pwsh -File ./scripts/build-skill-references.ps1` ([sync script](./scripts/build-skill-references.ps1)) to refresh `skills/modern-java-guidelines/references/`; when rule IDs, mandatory guardrails, thresholds, or version boundaries change, also review `site/en/rule-reference.md`, `skills/modern-java-guidelines/SKILL.md`, `ai/`, `idea/`, `configs/`, `examples/`, and `README.md` / `README_EN.md`.
  - Previewing or building the [online docs site](./site/) requires Node.js 20+: run `npm --prefix site ci` followed by `npm --prefix site run docs:dev` or `npm --prefix site run docs:build` (the pre-build script syncs chapters from the root manual and copies `idea/dist/lingxiao-idea-settings.zip` into the site's direct download path). Pushes to `main` deploy automatically via [GitHub Actions](./.github/workflows/deploy-docs.yml) (after first switching `Settings → Pages → Source` to `GitHub Actions`, trigger the workflow manually once in `Actions` if needed; forks automatically adapt their base subpath and origin).
  - The [Verify workflow](./.github/workflows/verify.yml) and [`scripts/verify-repo.mjs`](./scripts/verify-repo.mjs) continuously validate example tests, artifact sync, links/anchors, and VitePress bilingual site search. See [CONTRIBUTING.md (ZH)](./CONTRIBUTING.md) before opening issues or pull requests.

Released under the Apache License 2.0. See [LICENSE](./LICENSE) for full terms.
