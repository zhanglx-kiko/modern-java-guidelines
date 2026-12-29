<script setup>
import { withBase } from 'vitepress';
</script>

# Quick Start Guide (AI / IntelliJ IDEA / CI)

This guide covers integrating the **Modern Java Development Manual (Lingxiao Edition v2.4.5)** into AI coding assistants, IntelliJ IDEA, and Maven / Gradle CI pipelines.

::: tip Language Coverage Note
- **Pure-English Assets**: Standalone English AI guardrails ([`ai/AGENTS.en.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/AGENTS.en.md), [`ai/.cursor/rules/lingxiao-java.en.mdc`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.cursor/rules/lingxiao-java.en.mdc), and [`ai/.github/copilot-instructions.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.github/copilot-instructions.md)) and the 130-rule [Rule & Gate Reference](/en/rule-reference) are written in English.
- **Using the configurations**. Match your target JDK and plugin versions, supply the required dependencies and adjust package names and scan scopes before enabling gates. The examples target Java 21. Some comments and custom diagnostics are in Chinese. When a diagnostic includes a manual ID, look it up in the [Rule & Gate Reference](/en/rule-reference). Native tool messages may show only the tool’s rule name.
:::

## 1. Connect AI Coding Tools

### Option 1. Use repository instructions

Choose one file per tool and language from the table. If the destination already exists, merge the relevant rules and keep the repository’s own constraints. For Cursor, retain the file patterns in the rule header.

Each English or Chinese file works on its own. For offline access to full clauses and examples, you can also place the matching edition of [现代 Java 开发手册（凌霄版）](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md) at the repository root. The file chooses the smallest effective validation for the task instead of imposing a full acceptance run on every change. If a rule is missing, report the gap and preserve existing data, published contracts and approval requirements.

For existing downstream projects, follow the [v2.4.5 upgrade checklist](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/docs/upgrade-v2.4.5.md) to synchronize the Skill, AI instructions, routing, gates, documentation, and test evidence.

| Tool | Source File | Target Path (Relative to Repo Root) |
| --- | --- | --- |
| Codex, Antigravity & `AGENTS.md` tools (English, standalone) | [`ai/AGENTS.en.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/AGENTS.en.md) | `AGENTS.md` |
| Claude Code (English, standalone) | [`ai/AGENTS.en.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/AGENTS.en.md) | `CLAUDE.md` |
| Cursor (English, standalone) | [`ai/.cursor/rules/lingxiao-java.en.mdc`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.cursor/rules/lingxiao-java.en.mdc) | `.cursor/rules/lingxiao-java.mdc` |
| JetBrains Junie (English, standalone) | [`ai/AGENTS.en.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/AGENTS.en.md) | `.junie/guidelines.md` |
| GitHub Copilot (English, standalone) | [`ai/.github/copilot-instructions.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.github/copilot-instructions.md) | `.github/copilot-instructions.md` |
| Codex, Antigravity & `AGENTS.md` tools (Chinese) | [`ai/AGENTS.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/AGENTS.md) | `AGENTS.md` |
| Claude Code (Chinese) | [`ai/CLAUDE.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/CLAUDE.md) | `CLAUDE.md` |
| Cursor (Chinese) | [`ai/.cursor/rules/lingxiao-java.mdc`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.cursor/rules/lingxiao-java.mdc) | `.cursor/rules/lingxiao-java.mdc` |
| JetBrains Junie (Chinese) | [`ai/.junie/guidelines.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.junie/guidelines.md) | `.junie/guidelines.md` |

### Option 2. Install the Agent Skill across projects

For Claude Code, Codex, Antigravity or Cursor with Agent Skills support, run the following command with Node.js and access to GitHub. Choose the English repository file above for English-only environments.

```bash
npx skills add zhanglx-kiko/modern-java-guidelines
```

For offline use, copy the entire [skills/modern-java-guidelines/](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/skills/modern-java-guidelines) directory into the tool's skills folder, such as ~/.claude/skills/ for Claude Code or ~/.agents/skills/ for Codex. Keep SKILL.md, rule-routing.md, and references/ together, and preserve the modern-java-guidelines/ subdirectory. On Windows, ~ denotes %USERPROFILE%.

The Skill is written in Chinese. Start with [SKILL.md](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/skills/modern-java-guidelines/SKILL.md), then use [rule-routing.md](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/skills/modern-java-guidelines/rule-routing.md) to select the relevant rule IDs and sections in references/. Read only what the task needs. For support commitments or acceptance criteria, use AGT-03, AGT-06, and GATE-01 in [references/ai-guardrails-and-gates.md](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/skills/modern-java-guidelines/references/ai-guardrails-and-gates.md). The package works offline without an extra manual or docs/ directory. If the target repository has no docs/ai-governance.md, use the Skill's built-in guardrails and these reference rules without stopping or weakening them. Repository-specific constraints still apply.

### Check which rules are active

Open a Java module in a new session and ask the assistant to do a read-only check.

> Can this module use a Java `record`? Name the instruction file and edition you used, the build file and setting that determine the target release, and the rule you consulted. Flag missing evidence.

Check the response against the module’s `pom.xml` or `build.gradle(.kts)` and any inherited settings. With the Skill, verify that the assistant followed `rule-routing.md` to a specific section. With a standalone file, check the cited passage in that file. If the assistant only reports the host JDK or cannot locate the instructions, check the installation path and file scope before relying on the result.

---

## 2. Configure IntelliJ IDEA for Projects

### Import Settings ZIP

1. Download the <a :href="withBase('/downloads/lingxiao-idea-settings.zip')" download>IDEA Settings ZIP (Direct)</a> (or via [GitHub Raw](https://github.com/zhanglx-kiko/modern-java-guidelines/raw/main/idea/dist/lingxiao-idea-settings.zip) / [GitHub Releases](https://github.com/zhanglx-kiko/modern-java-guidelines/releases/tag/v2.4.5)). In IntelliJ IDEA, choose **`File → Manage IDE Settings → Import Settings`**, select the unextracted `.zip` file, and restart when prompted.
2. Under **`Settings → Editor → Inspections`**, select the profile matching your module's target bytecode:
   - Choose `Lingxiao-JDK8`, `Lingxiao-JDK21`, or `Lingxiao-JDK25` for JDK 8, 21, or 25 modules.
   - **Transitional JDK 11 / 17 projects**: Select **`Lingxiao-JDK8`** as the base profile. Language-level syntax bounds are enforced by `javac --release`, so `Lingxiao-JDK8` does **not** flag allowed JDK 11 / 17 syntax while avoiding JDK 19+/21+ migration suggestions (`RES-04` and `TST-05` SSR checks below reside only in `Lingxiao-JDK21`/`JDK25`; see [JDK 11 / 17 Transitional Whitelist](#jdk-11-17-transitional-whitelist)).
   - Under **`Settings → Editor → Code Style → Java`**, select the `Lingxiao` scheme.
3. **Enable context-dependent inspections by package scope**: Generic profiles disable checks that depend on architectural role by default. Search by rule ID in `Settings → Editor → Inspections` and enable them on custom scopes (to share across a team in Git, first click `Copy to Project` on the inspection profile, check **Share scope** on custom scopes, and commit both `.idea/inspectionProfiles/` and `.idea/scopes/`; see [JetBrains Scopes Documentation](https://www.jetbrains.com/help/idea/configuring-scopes-and-file-colors.html)):
   - `TIM-06`: 3 no-arg `now()` SSR checks (`LocalDate`, `LocalDateTime`, `Instant`) for business packages (inject `Clock` instead; `ZonedDateTime.now()` is additionally enforced by ArchUnit);
   - `COL-09`: Forbid `parallelStream()` in online Web/RPC request packages;
   - `SEC-04`: Require `SecureRandom` in OTP, token, or security-sensitive modules;
   - `AGT-08`: Flag `Thread.sleep` when awaiting async conditions;
   - `RES-04` (`Lingxiao-JDK21` / `JDK25`): Flag `String.formatted(...)` in protocol modules. Specify the protocol locale explicitly. Use `Locale.ROOT` for neutral formats and `Locale.ENGLISH` for English date names.
   - `TST-05` (`Lingxiao-JDK21` / `JDK25`): Replace `@MockBean` with `@MockitoBean` in Spring Boot 3.4+ / 4.x test modules.

::: info IDE Prerequisites & Profile Upgrades
- **Zero third-party plugins**: Works in both IntelliJ IDEA Community and Ultimate. Use an IDE version supporting your target language level (2022.3+ for JDK 8/11/17, 2023.3+ for JDK 21, 2025.3+ for JDK 25). Keep the bundled **Structural Search** plugin enabled; if the bundled **Groovy** plugin has been disabled, re-enable it, otherwise the three `[COL-05]` script-filtered inspections in `Lingxiao-JDK21` and `Lingxiao-JDK25` will silently not run.
- **Upgrading profiles**: Re-importing a newer ZIP overwrites global profiles of the same name (use project-level profiles if you customize `<scope>` bindings). Teams committing `.idea/` configs should also update `.idea/inspectionProfiles/` and `.idea/codeStyles/` XMLs while preserving custom `<scope>` nodes and `.idea/scopes/`.
:::

### JDK 11 / 17 Transitional Whitelist

Transitional JDK 11 / 17 modules use `[JDK 8]` rules as their baseline and unlock only finalized platform primitives:

- **Unlocked on `JDK 11+`**: `var` (when RHS type is explicit), `List/Set/Map.of`, `List/Set/Map.copyOf`, `Optional.isEmpty()`, `Optional.orElseThrow()`, `String.isBlank()` / `strip()`, `Collection.toArray(IntFunction)`, and `java.net.http.HttpClient`.
- **Unlocked on `JDK 17`**: Text blocks (`"""`), `record`, `sealed` classes/interfaces, `instanceof` type patterns, arrow `switch ->`, and `Stream.toList()`.
- **Still off-limits on `JDK 17`**: `HashMap.newHashMap(n)` / `HashSet.newHashSet(n)` (19+), `Math.clamp` (21+), `SequencedCollection` (`getFirst`/`getLast`/`reversed`, 21+), `switch` type/record pattern matching or `case null` (21+), virtual threads (21+), and all `JDK 25` primitives (`_`, `ScopedValue`, `Gatherers`).

### Individual XML Import & Team Sharing

| Asset | How to Use |
| --- | --- |
| [JDK 8 Profile](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/idea/inspections/lingxiao-jdk8.xml) · [JDK 21 Profile](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/idea/inspections/lingxiao-jdk21.xml) · [JDK 25 Profile](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/idea/inspections/lingxiao-jdk25.xml) | In `Settings → Editor → Inspections`, open the gear menu and select `Import Profile` (delete or rename any existing global profile of the same name first). |
| [IDEA Code Style](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/idea/codestyle/lingxiao-codestyle.xml) · [`.editorconfig`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/.editorconfig) | In `Settings → Editor → Code Style → Java`, select `Import Scheme → IntelliJ IDEA code style XML`. Place `.editorconfig` at your repository root. |
| [JDK 21 Project Template](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/idea/project-template/.idea) | Commit `codeStyles/` and `inspectionProfiles/` into your repository's `.idea/` directory (`Project Default` uses JDK 21 rules). |
| JDK 8 / 11 / 17 / 25 Team Projects | Import the base XML (`JDK 8` for 8/11/17, `JDK 25` for 25), click `Copy to Project`, select the project profile, and commit `.idea/inspectionProfiles/` (plus shared `.idea/scopes/` and `.idea/codeStyles/`). Multi-JDK monorepos can set the lowest baseline as project default and layer JDK 21/25 checks by module scope. [JetBrains Profile Docs](https://www.jetbrains.com/help/idea/customizing-profiles.html) |

### Live Templates

Live templates are included automatically when importing the Settings ZIP (for standalone installation, place [`Lingxiao.xml`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/idea/templates/Lingxiao.xml) inside your IDEA config `templates/` folder and restart). Type an abbreviation in a Java file and press `Tab`. `lxlog`, `lxnull`, and `lxtest` assume SLF4J, JSpecify, and JUnit Jupiter are on the classpath:

| Abbreviation | Expansion Purpose | Rule |
| --- | --- | --- |
| `lxlog` | Declare `private static final Logger log` via SLF4J | `[LOG-01]` |
| `lxnull` | Declare `@NullMarked` in `package-info.java` | `[NUL-02]` |
| `lxlock` | Acquire lock and release inside `try / finally` | `[CON-03]` |
| `lxbd` | Convert integer cents to 2-scale `BigDecimal` | `[NUM-02]` |
| `lxtodo` | Structured `TODO(owner, date): cleanup condition` | `[CMT-04]` |
| `lxtest` | JUnit Jupiter `shouldBehaviorWhenCondition` test method | `[TST-03]` |

### Explore Examples & Run the Order-Coupon Sample

Open [`examples/`](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/examples) in IntelliJ IDEA as a Maven project with JDK 21+. It preloads `Lingxiao Examples JDK21` with scoped context checks enabled. Browse [compliant](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/examples/src/main/java/com/lingxiao/guidelines/compliant), the [§7.3 4-layer Order-Coupon showcase](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/examples/src/main/java/com/lingxiao/order), and intentional [violations](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/examples/src/main/java/com/lingxiao/guidelines/violations) Java sources, and press `Alt+Enter` at `QUICK_FIX` markers.

From the **repository root** with Maven 3.9+ and host `JAVA_HOME` pointing to an **OpenJDK 21.0.8+ release** that supports `-XDaddTypeAnnotationsToSymbol=true` (such as **Eclipse Temurin 21.0.8+**; **Oracle JDK 21 is not applicable**) or **JDK 22+ / JDK 25** (the sample locks `--release 21` for target bytecode).

Run these commands from the repository root. The last two require PowerShell 7. The MySQL check also needs local Docker with Linux containers.

```bash
mvn -f examples/pom.xml -B "-Dtest=OrderCoupon*IntegrationTest" test
mvn -f examples/pom.xml -B "-Dtest=RecoveryProtocolIntegrationTest" test
mvn -f examples/pom.xml -B "-Dtest=LockedTransactionExecutorTest" test
mvn -f examples/pom.xml -B verify
pwsh -File ./scripts/verify-pmd-examples.ps1
pwsh -File ./scripts/verify-mysql.ps1
```

- The [order-coupon tests](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/examples/src/test/java/com/lingxiao/order/application) run 25 cases on H2 by default. They cover database-time expiry, full and excessive discounts, existing discounts, corrupt amounts, exact identifiers, contention, rollback and replay with the original key.
- [Recovery tests](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/examples/src/test/java/com/lingxiao/order/application/RecoveryProtocolIntegrationTest.java) run 7 cases. Check that stale writes affect zero rows, a failed report rolls back the checkpoint, interrupted registration reconciles by original ID, duplicate matching objects remain unresolved, and a cursor cannot skip unfinished work. The tests use a controlled clock and a separate database as a storage double. They simulate expiry and interruption without restarting a process or calling an object store.
- The eight [lock ordering tests](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/examples/src/test/java/com/lingxiao/order/application/LockedTransactionExecutorTest.java) use a recording lock and transaction manager to check [`LockedTransactionExecutor`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/examples/src/main/java/com/lingxiao/order/application/LockedTransactionExecutor.java) (`[CON-08]`). They cover release after commit or rollback, rejection of an active outer transaction, lock contention, interruption and release failure. They do not exercise a distributed lock service.
- `verify` ran 69 tests in this run (20 compliant example tests, one `CouponApplyResult` unit test, 32 H2 integration tests, 8 lock ordering tests and 8 ArchUnit checks), plus NullAway, Spotless and PMD. The PMD script checks 12 expected diagnostics and rejects any additional ones. The sample does not run Lombok annotation processing.
- The MySQL script runs the 25 coupon and 7 recovery cases and one [upgrade test](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/examples/src/test/java/com/lingxiao/order/application/OrderCouponUpgradeIT.java) in a disposable `mysql:8.4.11` container, for 33 tests. Connector/J is test-only. Read the [upgrade guide](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/README_EN.md#3-upgrade-an-existing-order-coupon-sample) before applying the migration to a copy of an older schema.

`[COL-05]` allows explicit integer-literal capacities (such as `new HashMap<>(16)`, no diagnostic), flags `new HashMap<>(orderNos.size())` for manual rewrite, and provides an `Alt+Enter` quick-fix on both target-typed diamond `new HashMap<>((int) (orderNos.size() / 0.75F + 1.0F))` (non-`var`) and explicit-type `new HashMap<K, V>((int) (orderNos.size() / 0.75F + 1.0F))` calls to `HashMap.newHashMap(orderNos.size())` (`HashMap.<K, V>newHashMap(orderNos.size())` when type arguments are explicit) on JDK 21+:

![Fixed literal capacity 16 passes cleanly while passing orderNos.size() directly is flagged](/images/idea-col05-capacity.png)

### Check language and API examples on JDK 8, 11, 17, 21 and 25

The [standalone examples](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/examples/jdk-baselines) exercise selected language and standard library features on each JDK. The Maven order-coupon sample still targets `--release 21`.

For JDK 17, check that `javac -version` and `java -version` both report 17. Create an empty `target/baselines` directory at the repository root and run the following commands from that root.

```bash
javac -encoding UTF-8 -d target/baselines examples/jdk-baselines/Jdk17.java
java -cp target/baselines com.lingxiao.baseline.Jdk17
```

Both commands should exit with code 0. The program prints nothing on success. To check another version, switch both tools to that JDK and replace `17` in both commands with `8`, `11`, `21` or `25`.

---

## 3. Connect Build & CI Quality Gates

Per `[BLD-01]`, run developer and CI build daemons on **JDK 21 or JDK 25** as the host `JAVA_HOME`, isolating legacy JDK 8 / 11 / 17 bytecode via `<release>` or Toolchains so modern formatter and static analysis plugins run cleanly. Legacy repositories can adopt gates incrementally via Spotless `ratchetFrom`, submodule-scoped `lombok.config`, package-by-package `@NullMarked`, PMD `<exclude-pattern>` entries in `lingxiao-pmd.xml`, ArchUnit `FreezingArchRule.freeze(...)`, and SonarQube New Code Quality Gates.

| Tool | Configuration & Scope |
| --- | --- |
| Lombok | [`lombok.config`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/lombok.config) flags `@SneakyThrows`, `@Data`, `@Cleanup`, `val`, and `@Synchronized` as compiler errors (`[DOP-10]`; place at root for greenfield repos or in migrated submodules). |
| PMD 7.x (7.16 or later) | [PMD Ruleset](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/pmd/lingxiao-pmd.xml) (usable with Maven `maven-pmd-plugin` or Gradle `pmd` plugin) checks numeric precision, locale usage, resource lifecycle, exceptions, and complexity. Limits business methods and ordinary constructors to 5 parameters; single-constructor Spring components and `@Autowired` / `@Inject` constructors are exempt (custom composed Spring annotations are exempt on single-constructor classes when added to the `ClassDeclaration` annotation list in `ExcessiveParameterList`'s XPath; its violation message is prefixed with `[AGT-09]`). |
| SonarQube | [JDK 21 Quality Profile](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/sonar/lingxiao-sonar-profile-jdk21.xml) (import via `Quality Profiles → Restore`). For **JDK 25** modules, set `sonar.java.source=25`, enable `java:S7467` (`_`), `java:S7481` (`Gatherers`), and `java:S8432` (`ScopedValue`), and disable `java:S6906` (`synchronized` pinning resolved by JEP 491); for **JDK 8 / 11 / 17**, set `sonar.java.source` accordingly. `S107` sets `constructorMax=255` because PMD checks ordinary constructor parameter counts. IDEA method and lambda length checks count **non-comment statements** (`80` per method, `5` per lambda), whereas Sonar enforces **effective lines of code** (`<= 80`, `<= 5`). `./mvnw verify` alone does not block merges via Sonar; run the Sonar scanner and check the Quality Gate (e.g., `-Dsonar.qualitygate.wait=true`). |
| Spotless | [Maven Snippet](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/spotless/maven-spotless-snippet.xml) · [Gradle Snippet](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/spotless/gradle-spotless-snippet.kts). Pins `palantir-java-format` (`2.103.0`), forbids production wildcard imports, and allows only 3 test static wildcard imports: `org.junit.jupiter.api.Assertions.*`, `org.assertj.core.api.Assertions.*`, and `org.mockito.Mockito.*`. On **JDK 25** modules, also uncomment `<forbidModuleImports />` / `forbidModuleImports()` (`[FMT-02]`). |
| Error Prone & NullAway | [Maven Snippet](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/errorprone-nullaway/maven-nullaway-snippet.xml) (for `[JDK 21+]` modules; Gradle projects can pass the same compiler flags). Checks `@NullMarked` packages at compile time using `org.jspecify:jspecify:1.0.0`. Keep `-XDcompilePolicy=simple` and `--should-stop=ifError=FLOW`, keep `-Xplugin:ErrorProne` plus all `-Xep*` flags inside a **single `<arg>` element**, configure both `--add-exports` and `--add-opens` `jdk.compiler` module-access flags via `.mvn/jvm.config` (in-process) or `-J` prefixes (forked / Toolchain `javac`), and when running `javac` on JDK 21, use **OpenJDK 21.0.8+** (such as **Eclipse Temurin 21.0.8+**; **Oracle JDK 21 is not applicable**) and uncomment `-XDaddTypeAnnotationsToSymbol=true` (JDK 22+/25 support JSpecify type annotations natively). [JSpecify Setup](https://jspecify.dev/docs/using/) · [Error Prone Maven Flags](https://errorprone.info/docs/installation#maven) |
| ArchUnit | [Architecture Test Template](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/archunit/LingxiaoArchitectureTest.java) (`archunit-junit5`; Javadocs and `.because(...)` failure strings are in Chinese prefixed with rule IDs) enforces 4-layer unidirectional dependencies, no field injection, no `System.out`/`java.util.logging`, no no-arg `now()` or `ZoneId.systemDefault()`, no `parallelStream()` in online `..web..` / `..rpc..` packages (avoiding false positives on offline packages such as `adapter.batch`), and no public `ScopedValue` fields. Replace the root package name, scope business/online packages or classes as needed (time rules scan all production classes under the root package by default), and extend custom contract rules (such as raw enums in RPC DTOs) per project; review shared multi-entry code along actual call chains. |

**Review size exceptions individually.** Keep the method and file thresholds at 80 and 500 effective lines (`S138`, `S104`). Under `[AGT-09]`, only regular, single-purpose code that would be harder to maintain if split qualifies for documented approval. Record the specific finding, measured LOC, rationale, evidence, approver and review triggers. Rerun the gates. Other limits still apply. Use tests and review to verify recovery and transaction boundaries.

**Check the active SonarQube profile.** Bind the restored profile to the analysis project, export it with `Back up` as `backup.xml`, and run `pwsh -File ./scripts/verify-sonar-profile.ps1 -BackupPath ./backup.xml` from the repository root. It flags missing rules and differences in priorities or explicit parameters. Community Build 26.12.0.136340 (SonarJava 9.0) activated 38 of 41 rules. It skipped `java:S2095`, `javasecurity:S5145` and `javasecurity:S2083`. Cover gaps with PMD `CloseResource`, tests for logging and file path boundaries, and review. Treat `S6212` as a suggestion and keep explicit types where `[VAR-01]` requires them, including numeric literals. Inspect the issue list even when the first scan passes the default new-code gate.

The Spotless snippets run a full check by default, avoiding an empty diff when `origin/main` already points to the current commit on a main-branch push. A PR-only job may uncomment `ratchetFrom("origin/main")`, but main pushes and scheduled main-branch checks must also run one full check without `ratchetFrom`. Format with `./mvnw spotless:apply` / `./gradlew spotlessApply` and verify with `./mvnw verify` / `./gradlew check`. The IDEA `Lingxiao` code style aligns indentation, 120-column width, and braces during editing, while Spotless serves as the authoritative formatting gate.
