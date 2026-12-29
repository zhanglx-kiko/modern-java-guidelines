# Modern Java Development Manual (Lingxiao Edition)

[简体中文](./README.md) · **English**

[![Version](https://img.shields.io/badge/version-v2.4.5-2563eb)](https://github.com/zhanglx-kiko/modern-java-guidelines/releases/tag/v2.4.5)
[![CI](https://github.com/zhanglx-kiko/modern-java-guidelines/actions/workflows/verify.yml/badge.svg)](https://github.com/zhanglx-kiko/modern-java-guidelines/actions/workflows/verify.yml)
[![JDK](https://img.shields.io/badge/JDK-8%20%7C%2021%20%7C%2025-0f766e)](#versioning-and-maintenance)
[![IntelliJ IDEA](https://img.shields.io/badge/IntelliJ%20IDEA-Zero--Plugin%20Inspections-ea580c)](#configure-intellij-idea-for-projects)
[![AI Coding](https://img.shields.io/badge/AI%20Coding-Skill%20%26%20Rules-7c3aed)](#connect-ai-coding-tools)
[![License](https://img.shields.io/badge/License-Apache%202.0-475569)](./LICENSE)

**Executable modern Java engineering rules for JDK 8, 21, and 25 teams and AI coding assistants.**
Import a single settings archive into IntelliJ IDEA for real-time diagnostics and `Alt+Enter` quick-fixes with zero third-party plugins, backed by Maven / Gradle CI gates and drop-in guardrails for Claude Code, Codex, Cursor, Antigravity, JetBrains Junie, and GitHub Copilot.

[**Online Docs (EN)**](https://zhanglx-kiko.github.io/modern-java-guidelines/en/) · [**Rule Reference (130 Rules, EN)**](https://zhanglx-kiko.github.io/modern-java-guidelines/en/rule-reference) · [**Full Manual (ZH)**](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md) · [**Download IDEA Settings ZIP**](./idea/dist/lingxiao-idea-settings.zip) · [**Releases (PDF & ZIP)**](https://github.com/zhanglx-kiko/modern-java-guidelines/releases) · [**Run Reference Sample**](#explore-examples-and-run-the-order-coupon-sample) · [**AI Integration**](#connect-ai-coding-tools) · [**CI Gates**](#connect-build-and-ci-quality-gates)

---

## Why Lingxiao Edition?

The manual synthesizes Java conventions from Alibaba and Huawei, OpenJDK guides on Local Variable Type Inference (Stuart Marks) and Data-Oriented Programming (Brian Goetz), JSpecify 1.0 nullness contracts, and SonarSource Java rules, paired with locked `palantir-java-format` formatting. It closes the gap between legacy JDK 8 style guides and modern LTS + AI-assisted workflows:

| Dimension | Legacy Guidelines & Plugin Pain Points | Lingxiao Edition (v2.4.5) |
| --- | --- | --- |
| **Target JDK Generations** | Focused on JDK 8; lacks boundaries for modern LTS primitives | Scoped by `[JDK 8]`, `[JDK 21]`, and `[JDK 25]`, covering `record`, `sealed`, pattern matching, virtual threads, `ScopedValue`, and `Gatherers`, plus a JDK 11 / 17 transitional whitelist |
| **Local IntelliJ Inspections** | Legacy `p3c` plugin AST parser fails on `record`, `sealed`, pattern matching, and JDK 25 syntax | Built on IntelliJ IDEA native inspections + Structural Search & Replace (SSR) in one settings ZIP (**no third-party plugins required**), with `Alt+Enter` quick-fixes and `lx*` live templates |
| **AI Coding Collaboration** | Written only for humans; AI tools emit outdated boilerplate, `@Data`/`@Autowired`, or cross-version API hallucinations | Ships a Step-0 environment probe protocol, **23 high-frequency AI anti-patterns**, standalone English repository guardrails, and a cross-project Agent Skill |
| **Null Safety & CI Gates** | Relies on runtime null checks or unaligned formatters | Rule IDs map directly to `lombok.config`, Spotless (`palantir-java-format`), PMD 7.x (7.16 or later), JSpecify + Error Prone / NullAway, ArchUnit, and SonarQube |

> **Language Coverage Note**:
> - **Pure-English Assets**: Standalone English AI guardrails ([`ai/AGENTS.en.md`](./ai/AGENTS.en.md), [`ai/.cursor/rules/lingxiao-java.en.mdc`](./ai/.cursor/rules/lingxiao-java.en.mdc), and [`ai/.github/copilot-instructions.md`](./ai/.github/copilot-instructions.md)) and the online 130-rule [**Rule & Gate Reference**](https://zhanglx-kiko.github.io/modern-java-guidelines/en/rule-reference) are written in English.
> - **Using the configurations**. Match your target JDK and plugin versions, supply the required dependencies and adjust package names and scan scopes before enabling gates. The examples target Java 21. Some comments and custom diagnostics are in Chinese. When a diagnostic includes a manual ID, look it up in the [English Rule Reference](./site/en/rule-reference.md). Native tool messages may show only the tool’s rule name.

### Real-Time Editor Diagnostics & `Alt+Enter` Quick-Fixes

Once imported, IntelliJ IDEA flags violations as you type and previews modern Java replacements before applying. The animation below walks through two real SSR quick-fixes (`[COL-05]` and `[NUM-02]`; inside IntelliJ IDEA, custom SSR tooltips show the ASCII rule ID with a Chinese description while the `Alt+Enter` replacement code is identical. Expand below for actual IDE screenshots):

![Animated walkthrough of zero-plugin IntelliJ IDEA SSR inspections and Alt+Enter quick-fixes](./docs/images/idea-quickfix-demo.gif)

<details>
<summary>View actual IntelliJ IDEA screenshots: <code>HashMap.newHashMap</code> (<code>[COL-05]</code>), JDBC <code>toPlainString()</code> (<code>[NUM-02]</code>), and fixed-capacity handling</summary>

![In JDK 21 examples, IDEA replaces manual load-factor math with HashMap.newHashMap](./docs/images/idea-quickfix-col05.jpg)

![IDEA replaces BigDecimal.toString() with toPlainString() in JDBC parameters](./docs/images/idea-preview-num02.jpg)

`[COL-05]` allows explicit integer-literal capacities (such as `new HashMap<>(16)`, no diagnostic), flags `new HashMap<>(orderNos.size())` for manual migration, and provides an `Alt+Enter` quick-fix on both target-typed diamond `new HashMap<>((int) (orderNos.size() / 0.75F + 1.0F))` (non-`var`) and explicit-type `new HashMap<K, V>((int) (orderNos.size() / 0.75F + 1.0F))` calls to `HashMap.newHashMap(orderNos.size())` (`HashMap.<K, V>newHashMap(orderNos.size())` when type arguments are explicit) on JDK 21+:

![Fixed literal capacity 16 passes cleanly while passing orderNos.size() directly is flagged](./docs/images/idea-col05-capacity.png)

</details>

---

## Connect AI Coding Tools

### Option 1. Use repository instructions

Choose one file per tool and language from the table. If the destination already exists, merge the relevant rules and keep the repository’s own constraints. For Cursor, retain the file patterns in the rule header.

Each English or Chinese file works on its own. For offline access to full clauses and examples, you can also place the matching edition of [现代 Java 开发手册（凌霄版）](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md) at the repository root. The file chooses the smallest effective validation for the task instead of imposing a full acceptance run on every change. If a rule is missing, report the gap and preserve existing data, published contracts and approval requirements.

For existing downstream projects, use the [v2.4.5 upgrade checklist](./docs/upgrade-v2.4.5.md) to synchronize the Skill, AI instructions, routing, gates, documentation, and test evidence. High-risk deliveries should record the files actually read, rule IDs, build basis, scan scope, and unverified items.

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

### Option 2. Install the Agent Skill across projects

For Claude Code, Codex, Antigravity or Cursor with Agent Skills support, run the following command with Node.js and access to GitHub. Choose the English repository file above for English-only environments.

```bash
npx skills add zhanglx-kiko/modern-java-guidelines
```

For offline use, copy the entire [skills/modern-java-guidelines/](./skills/modern-java-guidelines/) directory into the tool's skills folder, such as ~/.claude/skills/ for Claude Code or ~/.agents/skills/ for Codex. Keep SKILL.md, rule-routing.md, and references/ together, and preserve the modern-java-guidelines/ subdirectory. On Windows, ~ denotes %USERPROFILE%.

The Skill is written in Chinese. Start with [SKILL.md](./skills/modern-java-guidelines/SKILL.md), then use [rule-routing.md](./skills/modern-java-guidelines/rule-routing.md) to select the relevant rule IDs and sections in references/. Read only what the task needs. For support commitments or acceptance criteria, use AGT-03, AGT-06, and GATE-01 in [references/ai-guardrails-and-gates.md](./skills/modern-java-guidelines/references/ai-guardrails-and-gates.md). The package works offline without an extra manual or docs/ directory. If the target repository has no docs/ai-governance.md, use the Skill's built-in guardrails and these reference rules without stopping or weakening them. Repository-specific constraints still apply.

### Check which rules are active

Open a Java module in a new session and ask the assistant to do a read-only check.

> Can this module use a Java `record`? Name the instruction file and edition you used, the build file and setting that determine the target release, and the rule you consulted. Flag missing evidence.

Check the response against the module’s `pom.xml` or `build.gradle(.kts)` and any inherited settings. With the Skill, verify that the assistant followed `rule-routing.md` to a specific section. With a standalone file, check the cited passage in that file. If the assistant only reports the host JDK or cannot locate the instructions, check the installation path and file scope before relying on the result.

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
   - `RES-04` (`Lingxiao-JDK21` / `JDK25`): Flag `String.formatted(...)` in protocol modules. Specify the protocol locale explicitly. Use `Locale.ROOT` for neutral formats and `Locale.ENGLISH` for English date names.
   - `TST-05` (`Lingxiao-JDK21` / `JDK25`): Replace `@MockBean` with `@MockitoBean` in Spring Boot 3.4+ / 4.x test modules.

> **IDE Prerequisites & Upgrade Notes**: Compatible with both IntelliJ IDEA Community and Ultimate, requiring no scripts, third-party plugins, or project dependency changes. Use an IDE release that supports your target Java language level (2022.3+ for JDK 8/11/17, 2023.3+ for JDK 21, 2025.3+ for JDK 25). Keep the bundled **Structural Search** plugin enabled; if the bundled **Groovy** plugin has been disabled, re-enable it, otherwise the three `[COL-05]` script-filtered inspections in `Lingxiao-JDK21` and `Lingxiao-JDK25` will silently not run. Re-importing a newer ZIP overwrites global profiles of the same name (use project-level profiles when customizing `<scope>` bindings). Teams versioning `.idea/` files must also update `.idea/inspectionProfiles/` and `.idea/codeStyles/` XMLs while preserving custom `<scope>` entries and `.idea/scopes/`.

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

## Explore Examples and Run the Order-Coupon Sample

### 1. Inspect Paired Examples in IntelliJ IDEA

Open [examples](./examples/) in IntelliJ IDEA as a Maven project with JDK 21 or later. The project preloads the `Lingxiao Examples JDK21` inspection profile with example scopes enabled. Browse [compliant](./examples/src/main/java/com/lingxiao/guidelines/compliant/) and intentional [violations](./examples/src/main/java/com/lingxiao/guidelines/violations/) Java sources (expected-diagnostic comments combine ASCII rule IDs with Chinese notes), and press `Alt+Enter` on lines marked `QUICK_FIX`.

### 2. Run the §7.3 Order-Coupon Reference Sample & Build Gates

[examples](./examples/) ships a runnable 4-layer implementation of Manual [§7.3 (Order Coupon Redemption)](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#73-现代-java-端到端标杆代码样板) under [`com.lingxiao.order`](./examples/src/main/java/com/lingxiao/order/) (`adapter` / `application` / `domain` / `infrastructure`), backed by [H2 / MySQL schema](./examples/src/main/resources/schema-order-coupon.sql) and [persistent state integration tests](./examples/src/test/java/com/lingxiao/order/application/) wired into the [Verify workflow](./.github/workflows/verify.yml). During `mvn verify`, PMD directly loads [`configs/pmd/lingxiao-pmd.xml`](./configs/pmd/lingxiao-pmd.xml), Spotless and Error Prone + NullAway run from the plugin configurations in [`examples/pom.xml`](./examples/pom.xml), and ArchUnit executes the sample's architecture test classes ([`LingxiaoArchitectureTest`](./examples/src/test/java/com/lingxiao/guidelines/arch/LingxiaoArchitectureTest.java) and [`LingxiaoArchitectureRuleScopeTest`](./examples/src/test/java/com/lingxiao/guidelines/arch/LingxiaoArchitectureRuleScopeTest.java)); [`configs/lombok.config`](./configs/lombok.config) is distributed in the repository for downstream Lombok projects, while `examples/` itself does not run the Lombok annotation processor.

- **Prerequisites**: Maven 3.9+. The sample compiles with `--release 21` (Java 21 target bytecode) and enables NullAway `JSpecifyMode=true`. When running Maven on **JDK 21** as the host `JAVA_HOME`, use an **OpenJDK 21.0.8 or newer 21.0.x patch release** that supports `-XDaddTypeAnnotationsToSymbol=true` (such as **Eclipse Temurin 21.0.8+**; **Oracle JDK 21 is not applicable**, nor are patches earlier than `21.0.8`); **JDK 22+ (such as JDK 25 LTS)** can also serve as the host `JAVA_HOME`.
- **Working Directory**: Repository root (`modern-java-guidelines`).
- **Commands**:

```bash
# Run the coupon, recovery and lock ordering suites separately
mvn -f examples/pom.xml -B "-Dtest=OrderCoupon*IntegrationTest" test
mvn -f examples/pom.xml -B "-Dtest=RecoveryProtocolIntegrationTest" test
mvn -f examples/pom.xml -B "-Dtest=LockedTransactionExecutorTest" test

# Run all unit/integration tests, ArchUnit rules, and Spotless / PMD / NullAway checks
mvn -f examples/pom.xml -B verify

pwsh -File ./scripts/verify-pmd-examples.ps1
pwsh -File ./scripts/verify-mysql.ps1
```

- **Observable Expected Results**:
  1. **Targeted §7.3 integration suite**: Prints `Tests run: 25, Failures: 0, Errors: 0` and `BUILD SUCCESS`, verifying persisted database rows (`t_user_coupon`, `t_trade_order`, `t_idempotency_record`) via a real `DataSourceTransactionManager` without test-method `@Transactional`:
     - **First redemption, DB-time expiry & discount bounds**: Both same-DB quote lookup and the final redeem `UPDATE` adjudicate `valid_until` via database `CURRENT_TIMESTAMP(3)` (a fast-skewed application `Clock` still redeems DB-valid coupons, whereas DB-expired coupons persist `A7101`); full discount to `0.00` succeeds (`00000`), while an over-discount coupon (e.g., a `40.00` valid coupon on a `30.00` order) is rejected before coupon redemption with `COUPON_AMOUNT_EXCEEDS_ORDER` (`A7107`), persisting a replayable rejection receipt while leaving the coupon `UNUSED` and the order unchanged;
     - **Same-key replay, parameter mismatch, real same-key concurrent race & pre-existing `PROCESSING` record**: Replaying the same key and parameters returns `00000` without re-querying the quote gateway; reusing the key with different parameters returns `IDEMPOTENCY_PARAMETER_MISMATCH` (`A7105`); when two independent transactions race concurrently into `tryClaimKey` with the same buyer, order, coupon, and idempotency key, the contender waits on the unique-key lock, rolls back its empty transaction after the winner commits, and reads the winner's committed receipt outside the transaction—**both callers receive the identical `00000` receipt, the coupon and order each advance once, and only one `COMPLETED/APPLIED` row exists in DB**; when a committed `PROCESSING` record already exists in DB, a request returns `IDEMPOTENCY_IN_PROGRESS` (`A7106`) and replays `00000` once completed;
     - **Order version conflict rollback, retry with original key & single-coupon race**: When a concurrent update bumps `t_trade_order.version` after the coupon was marked `USED` and the idempotency slot entered `PROCESSING` inside the transaction, `updateWithVersionOrThrow` throws `OrderVersionConflictException`, rolling back **both** the coupon (`UNUSED`, `order_id=NULL`, `version=0`) and the idempotency claim (0 rows) and returning `ORDER_VERSION_CONFLICT` (`A7104`); retrying with the **original idempotency key** then succeeds on the updated unpaid order (or commits and replays `ORDER_STATE_CONFLICT` / `A7103` if the order became `PAID`), and concurrent virtual threads with distinct keys racing on one coupon redeem at most once.
     - **Pricing and identifier boundaries**. A previously discounted order receives a replayable `A7103`. Corrupt totals abort the transaction without consuming the key. Case, accents and Unicode composition distinguish keys and coupon codes.
  2. [Recovery tests](./examples/src/test/java/com/lingxiao/order/application/RecoveryProtocolIntegrationTest.java) run 7 cases. Check that stale writes affect zero rows, a failed report rolls back the checkpoint, interrupted registration reconciles by original ID, duplicate matching objects remain unresolved, and a cursor cannot skip unfinished work. The tests use a controlled clock and a separate database as a storage double. They simulate expiry and interruption without restarting a process or calling an object store.
  3. The eight [lock ordering tests](./examples/src/test/java/com/lingxiao/order/application/LockedTransactionExecutorTest.java) use a recording lock and transaction manager to check [`LockedTransactionExecutor`](./examples/src/main/java/com/lingxiao/order/application/LockedTransactionExecutor.java) (`[CON-08]`). They cover release after commit or rollback, rejection of an active outer transaction, lock contention, interruption and release failure. They do not exercise a distributed lock service.
  4. **Full Maven verification**. This run reported `Tests run: 69, Failures: 0, Errors: 0` and `BUILD SUCCESS`. This includes 20 [compliant example tests](./examples/src/test/java/com/lingxiao/guidelines/compliant/), one `CouponApplyResult` unit test, 32 H2 integration tests, 8 lock ordering tests and 8 [ArchUnit tests](./examples/src/test/java/com/lingxiao/guidelines/arch/), plus NullAway, Spotless and PMD. Spotless and the normal PMD gate exclude the intentional `violations/` package.
  5. **Gate coverage**. IntelliJ profiles provide real-time AST/SSR diagnostics and `Alt+Enter` quick-fixes. Maven `verify` checks nullness, formatting, imports, PMD rules, dependency direction and transactional behavior. Cross-service contracts, downstream timeouts and authorization semantics still need code review and contract tests.

- **Additional CI checks** require PowerShell 7. [PMD regression](./scripts/verify-pmd-examples.ps1) includes intentional violations and expects exactly 12 diagnostics by class, method and rule, with none on compliant sources including [PeriodicTask](./examples/src/main/java/com/lingxiao/guidelines/compliant/PeriodicTask.java). [MySQL verification](./scripts/verify-mysql.ps1) requires local Docker running Linux containers. It starts a disposable `mysql:8.4.11` instance on a random loopback port, runs 25 coupon cases, 7 recovery cases and one schema upgrade test (`Tests run: 33`), then removes the container. Only the `mysql-it` profile adds Oracle Connector/J 9.6.0 to the test classpath. First use requires access to the Docker image and Maven dependencies.

### 3. Upgrade an existing order-coupon sample

This example rejects stacking or replacing a discount. Coupon codes and request keys use exact matching, including case, accents and Unicode composition. Check that this matches your business policy and that callers retry with the original spelling.

1. Use the [schema](./examples/src/main/resources/schema-order-coupon.sql) for new tables. `CREATE TABLE IF NOT EXISTS` leaves existing tables unchanged. The [upgrade script](./examples/src/main/resources/upgrade-order-coupon-identifiers.sql) targets only the previous sample schema. Check `SHOW CREATE TABLE`, unique indexes, receipts and original request logs on an isolated copy. Resolve pending retries under alternate spellings before switching. DDL cannot reconstruct identifiers previously treated as equivalent. An alternate spelling could now execute as a new request.
2. Pause writes, drain in-flight transactions, back up and verify recovery. Apply both `ALTER TABLE` statements in order. MySQL DDL implicitly commits. If only part succeeds, keep writes paused, inspect columns and indexes and complete the remaining steps.
3. Verify `utf8mb4_0900_bin` on `t_user_coupon.coupon_code` and on `biz_op`, `idempotency_key` and `coupon_code` in `t_idempotency_record`. Check the columns and order of both unique indexes against the schema. On the isolated copy, test historical replay, payload mismatch, distinct raw keys and pricing boundaries with the updated code before resuming writes. After accepting new writes, pause and reconcile keys and receipts before considering any reversal that could merge identifiers.

### 4. Check language and API examples on JDK 8, 11, 17, 21 and 25

The [standalone examples](./examples/jdk-baselines/) exercise selected language and standard library features on each JDK. The Maven order-coupon sample still targets `--release 21`.

For JDK 17, check that `javac -version` and `java -version` both report 17. Create an empty `target/baselines` directory at the repository root and run the following commands from that root.

```bash
javac -encoding UTF-8 -d target/baselines examples/jdk-baselines/Jdk17.java
java -cp target/baselines com.lingxiao.baseline.Jdk17
```

Both commands should exit with code 0. The program prints nothing on success. To check another version, switch both tools to that JDK and replace `17` in both commands with `8`, `11`, `21` or `25`.

---

## Connect Build and CI Quality Gates

Configure build checks independently from editor inspections according to each module's target JDK and build tool. Per `[BLD-01]`, run developer and CI build daemons on **JDK 21 or JDK 25** as the host `JAVA_HOME`, isolating legacy JDK 8 / 11 / 17 bytecode via `<release>` or Toolchains so modern formatter and static-analysis plugins run cleanly. Existing codebases can roll out gates incrementally using Spotless `ratchetFrom`, submodule-scoped `lombok.config`, package-by-package `@NullMarked`, PMD `<exclude-pattern>` entries in `lingxiao-pmd.xml`, ArchUnit `FreezingArchRule.freeze(...)`, and SonarQube New Code Quality Gates.

| Tool | Configuration & Scope |
| --- | --- |
| Lombok | [lombok.config](./configs/lombok.config) turns `@SneakyThrows`, `@Data`, `@Cleanup`, `val`, and `@Synchronized` into compiler errors (`[DOP-10]`; place at root for new repositories or inside migrated submodules). |
| PMD 7.x (7.16 or later) | [PMD Ruleset](./configs/pmd/lingxiao-pmd.xml) (usable with Maven `maven-pmd-plugin` or Gradle `pmd` plugin) checks numeric handling, locale safety, resource lifecycle, exceptions, and complexity. Limits business methods and ordinary constructors to 5 parameters; single-constructor Spring components (`@Service`, `@RestController`, etc.) and `@Autowired` / `@Inject` constructors are exempt (custom composed Spring annotations are exempt on single-constructor classes when added to the `ClassDeclaration` annotation list in `ExcessiveParameterList`'s XPath; its violation message is prefixed with `[AGT-09]`). |
| SonarQube | [JDK 21 Quality Profile](./configs/sonar/lingxiao-sonar-profile-jdk21.xml) (import via `Quality Profiles → Restore`). For **JDK 25** modules, set `sonar.java.source=25`, enable `java:S7467` (`_`), `java:S7481` (`Gatherers`), and `java:S8432` (`ScopedValue`), and disable `java:S6906` (`synchronized` pinning resolved by JEP 491); for **JDK 8 / 11 / 17**, set `sonar.java.source` accordingly. `S107` sets `constructorMax=255` because PMD checks ordinary constructor parameter counts. IDEA method and lambda length checks count **non-comment statements** (limits `80` and `5`), whereas SonarQube checks **effective lines of code** (`<= 80` and `<= 5`). Running `./mvnw verify` alone does not trigger Sonar merge blocking; pipelines must run the Sonar scanner and verify the Quality Gate (e.g., `-Dsonar.qualitygate.wait=true`). |
| Spotless | [Maven Config](./configs/spotless/maven-spotless-snippet.xml) · [Gradle Config](./configs/spotless/gradle-spotless-snippet.kts). Locks `palantir-java-format` (`2.103.0`), forbids production wildcard imports, and permits only three test static wildcard imports: `org.junit.jupiter.api.Assertions.*`, `org.assertj.core.api.Assertions.*`, and `org.mockito.Mockito.*`. On **JDK 25** modules, also uncomment `<forbidModuleImports />` / `forbidModuleImports()` (`[FMT-02]`). |
| Error Prone & NullAway | [Maven Snippet](./configs/errorprone-nullaway/maven-nullaway-snippet.xml) (for `[JDK 21+]` modules; Gradle projects can pass the same compiler flags) checks `@NullMarked` packages at compile time with `org.jspecify:jspecify:1.0.0`. Keep `-XDcompilePolicy=simple` and `--should-stop=ifError=FLOW`, keep `-Xplugin:ErrorProne` plus all `-Xep*` flags inside a **single `<arg>` element**, and pass both `--add-exports` and `--add-opens` `jdk.compiler` module-access flags according to how `javac` is launched (`.mvn/jvm.config` in-process vs `-J` prefixes for `<fork>true</fork>` or Toolchains). When running `javac` on JDK 21, use **OpenJDK 21.0.8+** (such as **Eclipse Temurin 21.0.8+**; **Oracle JDK 21 is not applicable**) and uncomment `-XDaddTypeAnnotationsToSymbol=true` (JDK 22+/25 support JSpecify type annotations natively). [JSpecify Dependency Guide](https://jspecify.dev/docs/using/) · [Error Prone Maven Flags](https://errorprone.info/docs/installation#maven) |
| ArchUnit | [Architecture Test Template](./configs/archunit/LingxiaoArchitectureTest.java) (`archunit-junit5`; Javadocs and `.because(...)` failure strings are in Chinese prefixed with rule IDs) checks 4-layer unidirectional dependencies, no field injection, no `System.out`/`java.util.logging`, no no-arg `now()` or `ZoneId.systemDefault()`, no `parallelStream()` in online `..web..` / `..rpc..` packages (avoiding false positives on offline packages such as `adapter.batch`), and no public `ScopedValue` fields. Replace the root package name, scope business/online packages or classes as needed (time rules scan all production classes under the root package by default), and extend custom contract rules (such as raw enums in RPC DTOs) per project; review shared multi-entry code along actual call chains. |

**Review size exceptions individually.** Keep the method and file thresholds at 80 and 500 effective lines (`S138`, `S104`). Under `[AGT-09]`, only regular, single-purpose code that would be harder to maintain if split qualifies for documented approval. Record the specific finding, measured LOC, rationale, evidence, approver and review triggers. Rerun the gates. Other limits still apply. Use tests and review to verify recovery and transaction boundaries.

**Check the active SonarQube profile.** Bind the restored profile to the analysis project, export it with `Back up` as `backup.xml`, and run `pwsh -File ./scripts/verify-sonar-profile.ps1 -BackupPath ./backup.xml` from the repository root. It flags missing rules and differences in priorities or explicit parameters. Community Build 26.12.0.136340 (SonarJava 9.0) activated 38 of 41 rules. It skipped `java:S2095`, `javasecurity:S5145` and `javasecurity:S2083`. Cover gaps with PMD `CloseResource`, tests for logging and file path boundaries, and review. Treat `S6212` as a suggestion and keep explicit types where `[VAR-01]` requires them, including numeric literals. Inspect the issue list even when the first scan passes the default new-code gate.

The Spotless snippets run a full check by default, avoiding an empty diff when `origin/main` already points to the current commit on a main-branch push. A PR-only job may uncomment `ratchetFrom("origin/main")`, but main pushes and scheduled main-branch checks must also run one full check without `ratchetFrom`. Format with `./mvnw spotless:apply` (Gradle: `./gradlew spotlessApply`) and check with `./mvnw verify` (Gradle: `./gradlew check`). The IDEA `Lingxiao` code style aligns indentation, 120-column width, and braces during editing, while the locked Spotless formatter serves as the authoritative layout gate.

---

## Manual Chapter Overview

For concise English summaries of all 130 rules, see the online [**Rule & Gate Reference**](https://zhanglx-kiko.github.io/modern-java-guidelines/en/rule-reference). The full Chinese chapters below include extended rationales and positive/negative Java code samples:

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
- **Transitional JDK 11 / 17 Downgrade Rule**: Version-specific rules fall back to `[JDK 8]`, unlocking only finalized features on the whitelist. `JDK 11+` unlocks `var`, `List/Set/Map.of`, `List/Set/Map.copyOf`, `Optional.isEmpty()`, `Optional.orElseThrow()`, `String.isBlank/strip`, `Collection.toArray(IntFunction)`, and `HttpClient`. `JDK 17` additionally unlocks text blocks (`"""`), `record`, `sealed`, `instanceof` type patterns, arrow `switch ->`, and `Stream.toList()`. Never use `HashMap.newHashMap(n)` (19+), `Math.clamp` (21+), `SequencedCollection` (21+), `switch` type/record pattern matching or `case null` (21+), or virtual threads (21+) on `JDK 17`.
- **Artifact & Documentation Sync**:
  - After editing [IDEA configuration sources](./idea/), run `pwsh -File ./scripts/build-idea-artifacts.ps1` ([build script](./scripts/build-idea-artifacts.ps1)) from the repository root with cross-platform PowerShell 7 to regenerate `idea/project-template/`, `examples/.idea/`, and `idea/dist/lingxiao-idea-settings.zip`.
  - After editing the manual text, run `pwsh -File ./scripts/build-skill-references.ps1` ([sync script](./scripts/build-skill-references.ps1)) to refresh `skills/modern-java-guidelines/references/`; when rule IDs, mandatory guardrails, thresholds, or version boundaries change, also review `site/en/rule-reference.md`, `skills/modern-java-guidelines/SKILL.md`, `ai/`, `idea/`, `configs/`, `examples/`, and `README.md` / `README_EN.md`.
  - Previewing or building the [online docs site](./site/) requires Node.js 20+: run `npm --prefix site ci` followed by `npm --prefix site run docs:dev` or `npm --prefix site run docs:build` (the pre-build script syncs chapters from the root manual and copies `idea/dist/lingxiao-idea-settings.zip` into the site's direct download path). Set `Settings → Pages → Source` to `GitHub Actions`. A push to `main` or a manual [Verify](./.github/workflows/verify.yml) run on `main` [deploys](./.github/workflows/deploy-docs.yml) the artifact built and checked in that run only after verification succeeds. Pull requests do not deploy.
  - The [Verify workflow](./.github/workflows/verify.yml) and [`scripts/verify-repo.mjs`](./scripts/verify-repo.mjs) continuously validate example tests, artifact sync, links/anchors, and VitePress bilingual site search. See [CONTRIBUTING.md (ZH)](./CONTRIBUTING.md) before opening issues or pull requests.

Released under the Apache License 2.0. See [LICENSE](./LICENSE) for full terms.
