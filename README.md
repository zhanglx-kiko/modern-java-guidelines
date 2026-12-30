# 现代 Java 开发手册（凌霄版）

**简体中文** · [English](./README_EN.md)

[![Version](https://img.shields.io/badge/version-v2.4.6-2563eb)](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md)
[![CI](https://github.com/zhanglx-kiko/modern-java-guidelines/actions/workflows/verify.yml/badge.svg)](https://github.com/zhanglx-kiko/modern-java-guidelines/actions/workflows/verify.yml)
[![JDK](https://img.shields.io/badge/JDK-8%20%7C%2021%20%7C%2025-0f766e)](#版本与维护)
[![IntelliJ IDEA](https://img.shields.io/badge/IntelliJ%20IDEA-%E9%9B%B6%E7%AC%AC%E4%B8%89%E6%96%B9%E6%8F%92%E4%BB%B6%E6%A3%80%E6%9F%A5-ea580c)](#将-idea-配置用于业务项目)
[![AI Coding](https://img.shields.io/badge/AI%20Coding-Skill%20%26%20Rules-7c3aed)](#接入-ai-编程工具)
[![License](https://img.shields.io/badge/License-Apache%202.0-475569)](./LICENSE)

**面向 JDK 8 / 21 / 25 研发团队与 AI 编程助手的可执行现代 Java 工程规约。**
无需安装第三方插件即可导入 IntelliJ IDEA 获得实时诊断与 `Alt+Enter` 自动修复，并配套 Maven / Gradle 格式门禁与多工具静态检查配置，以及 Claude Code、Codex、Cursor、Antigravity、Junie、Copilot 编码护栏。

[**在线阅读文档站**](https://zhanglx-kiko.github.io/modern-java-guidelines/) · [**阅读手册正文（Markdown）**](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md) · [**下载 IDEA 设置 ZIP**](./idea/dist/lingxiao-idea-settings.zip) · [**PDF 书签版（Releases）**](https://github.com/zhanglx-kiko/modern-java-guidelines/releases) · [**运行订单用券样板**](#在-idea-中查看示例与运行订单用券样板) · [**接入 AI 编程工具**](#接入-ai-编程工具) · [**接入 CI 门禁**](#接入构建和持续集成)

---

## 为什么需要《凌霄版》？

手册参考了阿里巴巴和华为的 Java 编程规范、OpenJDK 的局部变量类型推断（Stuart Marks）与面向数据编程指南（Brian Goetz），以及 JSpecify 和 SonarSource 的规则；代码格式使用项目指定版本的 `palantir-java-format`。针对存量规约工具在现代 JDK 与 AI 协作场景下的断层，本仓库提供从文档条款到本地编辑器、CI 流水线和 AI 上下文的全链路配置：

| 维度 | 传统规约与插件痛点 | 《现代 Java 开发手册（凌霄版）》v2.4.6 |
| --- | --- | --- |
| **目标 JDK 代际** | 以 JDK 8 语法为主，缺少现代 LTS 原语边界 | 按 `[JDK 8]` / `[JDK 21]` / `[JDK 25]` 精确分级，覆盖 `record`、`sealed`、模式匹配、虚拟线程、`ScopedValue`、`Gatherers`，附 JDK 11 / 17 降级白名单 |
| **IDEA 本地检查** | 传统 `p3c` 插件底层 AST 无法解析 `record`、`sealed`、模式匹配及 JDK 25 新语法 | 基于 IDEA 内置检查 + 结构化搜索替换（SSR）打包设置 ZIP，**无需安装第三方插件**，支持 `Alt+Enter` 自动修复与 `lx*` 代码模板 |
| **AI 协同编码** | 面向人工阅读，AI 易生成过时样板、滥用 `@Data` / `@Autowired` 或产生跨版本 API 幻觉 | 内置 Step-0 环境核对协议与 **23 条 AI 高频反模式黑名单**，提供标准 `SKILL.md` 及多工具项目指引 |
| **空安全与构建门禁** | 依赖运行期判空或单一格式检查，规范与流水线脱节 | 规则编号对齐 `lombok.config`、Spotless（`palantir-java-format`）、PMD 7.x（7.16 起）、JSpecify + Error Prone / NullAway、ArchUnit 与 SonarQube |

### 编辑器实时诊断与 `Alt+Enter` 自动修复效果

导入设置后，IDEA 在编码阶段实时标出违规写法并提供现代语法替换预览（以下动图演示 `[COL-05]` 与 `[NUM-02]` 连续触发 `Alt+Enter` 自动修复的交互流程，下方可展开查看 IDEA 实机截图）：

![零第三方插件 IDEA 结构化搜索检查与 Alt+Enter 自动修复流程演示](./docs/images/idea-quickfix-demo.gif)

<details>
<summary>展开查看 IDEA 实机诊断与自动修复截图：<code>HashMap.newHashMap</code>（<code>[COL-05]</code>）、JDBC 金额文本（<code>[NUM-02]</code>）与固定容量区分</summary>

![JDK 21 示例中，IDEA 将手算容量公式替换为 HashMap.newHashMap 调用](./docs/images/idea-quickfix-col05.jpg)

![IDEA 将 JDBC 金额文本参数的 toString() 替换为 toPlainString()](./docs/images/idea-preview-num02.jpg)

`[COL-05]` 允许显式传入整数字面量固定容量（如 `new HashMap<>(16)`，没有诊断）；直接传入 `orderNos.size()` 会被标出（需手动改写）；在具备明确目标类型（非 `var` 推断）时使用钻石语法 `new HashMap<>((int) (orderNos.size() / 0.75F + 1.0F))`，或使用显式键值类型 `new HashMap<K, V>((int) (orderNos.size() / 0.75F + 1.0F))` 手算负载因子公式，均会被标出并支持 `Alt+Enter` 自动替换为 `HashMap.newHashMap(orderNos.size())`（显式类型保留为 `HashMap.<K, V>newHashMap(...)`）：

![同一检查下，固定容量 16 没有诊断，直接传入 orderNos.size() 的构造器被标出](./docs/images/idea-col05-capacity.png)

</details>

---

## 接入 AI 编程工具

### 方式一　跨项目安装 Agent Skill

Claude Code、Codex、Antigravity、Cursor 等支持 Agent Skills 的工具可以跨项目复用这份 Skill。已安装 Node.js 且可访问 GitHub 时运行以下命令。

```bash
npx skills add zhanglx-kiko/modern-java-guidelines
```

离线安装时，将 [skills/modern-java-guidelines/](./skills/modern-java-guidelines/) 整个目录复制到工具的技能目录，例如 Claude Code 的 ~/.claude/skills/ 或 Codex 的 ~/.agents/skills/。目录必须同时保留 SKILL.md、rule-routing.md 和 references/。保留 modern-java-guidelines/ 这一层目录。Windows 下 ~ 对应 %USERPROFILE%。

从 [SKILL.md](./skills/modern-java-guidelines/SKILL.md) 进入，先查 [rule-routing.md](./skills/modern-java-guidelines/rule-routing.md)，再按命中规则读取 references/ 对应原文小节。涉及支持范围或验收时，查包内 [references/ai-guardrails-and-gates.md](./skills/modern-java-guidelines/references/ai-guardrails-and-gates.md) 的 [AGT-03]、[AGT-06] 和 [GATE-01]。无需另外复制手册或 docs/ 目录。若业务仓库没有 docs/ai-governance.md，按 Skill 自带底线和上述治理条款继续，不能因为路径缺失停住或放宽约束。

升级现有下游项目时，按 [v2.4.6 下游升级清单](./docs/upgrade-v2.4.6.md) 同步 Skill、AI 指引、路由、门禁、文档和测试证据。高风险任务交付时记录实际读取文件、规则 ID、构建依据、扫描范围和未验证项。

### 方式二　在业务仓库中使用项目指引

按工具和语言从下表选择一份指引，放到业务仓库的对应路径。已有同名文件时，合并适用条款并保留项目约束。使用 Cursor 时保留规则头部的文件匹配条件。

中英文指引均可单独使用。需要离线查阅完整条款和示例时，可将同版 [现代 Java 开发手册（凌霄版）](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md) 放在业务仓库根目录。指引会按任务影响面选择最小有效验证，不要求每次全量验收。条款缺失时应说明缺口，继续保护已有数据、已发布契约和授权边界。

| 工具 | 源文件 | 目标路径（相对于业务仓库根目录） |
| --- | --- | --- |
| Codex、Antigravity 及支持 `AGENTS.md` 的工具（中文） | [AGENTS.md](./ai/AGENTS.md) | `AGENTS.md` |
| Codex、Antigravity 及支持 `AGENTS.md` / `CLAUDE.md` 的工具（英文） | [AGENTS.en.md](./ai/AGENTS.en.md) | `AGENTS.md`（或 `CLAUDE.md`） |
| Claude Code（中文） | [CLAUDE.md](./ai/CLAUDE.md) | `CLAUDE.md` |
| Cursor（中文 / 英文） | [中文规则](./ai/.cursor/rules/lingxiao-java.mdc) · [英文规则](./ai/.cursor/rules/lingxiao-java.en.mdc) | `.cursor/rules/lingxiao-java.mdc` |
| JetBrains Junie | [项目指引](./ai/.junie/guidelines.md) | `.junie/guidelines.md` |
| GitHub Copilot（英文） | [仓库指引](./ai/.github/copilot-instructions.md) | `.github/copilot-instructions.md` |

### 最小生效检查

在新会话中打开一个 Java 模块，请 AI 做一次只读判断。

> 这个模块能使用 `record` 吗？请给出实际读取的指引文件和版本、决定目标 Java 版本的构建文件与配置项，以及所依据的规则。缺少证据请明说。

对照模块的 `pom.xml` 或 `build.gradle(.kts)` 及其继承配置核实回答。使用 Skill 时，核对 `rule-routing.md` 命中的规则与原文小节。单文件接入时，核对指引内的对应条款即可。若只报宿主 JDK 或找不到指引，先检查安装路径和文件匹配范围。

---

## 将 IDEA 配置用于业务项目

### 导入设置 ZIP

1. 下载 [IDEA 设置 ZIP](./idea/dist/lingxiao-idea-settings.zip)。在 IDEA 中选择 **文件 → 管理 IDE 设置 → 导入设置**（`File → Manage IDE Settings → Import Settings`），直接选择未解压的 ZIP 原文件，按提示重启。
2. 在 **设置 → 编辑器 → 检查**（`Settings → Editor → Inspections`）中按模块的目标字节码版本选择方案：
   - 目标为 JDK 8、21、25 的项目分别选择 `Lingxiao-JDK8`、`Lingxiao-JDK21` 或 `Lingxiao-JDK25`；
   - **过渡期 JDK 11 / 17 项目请选择 `Lingxiao-JDK8` 作为基础方案**（语言级别边界由 `javac --release` 拦截，该方案不会拦截 `var`、`record`、`List.of`、`Stream.toList()` 等已放行语法，同时不启用 JDK 19+/21+ 的 `HashMap.newHashMap` 与记录模式解构提示；注意下方 `RES-04` 与 `TST-05` 两条 SSR 检查位于 `Lingxiao-JDK21` / `JDK25` 方案中，语法白名单见[版本与维护](#版本与维护)）。
   - 在 **设置 → 编辑器 → 代码样式 → Java** 中选择 `Lingxiao` 代码样式。
3. **按需启用依赖业务上下文的检查**：通用方案默认关闭需结合包职责判定的检查项。可在 `Settings → Editor → Inspections` 搜索框输入以下规则编号，针对自定义包作用域（Scope）启用（团队通过 Git 共享时，请先将该检查方案 `Copy to Project` 转为项目级方案，勾选自定义作用域的 **Share scope**，并将 `.idea/inspectionProfiles/` 与 `.idea/scopes/` 一并纳入版本控制；[JetBrains 检查作用域说明](https://www.jetbrains.com/help/idea/configuring-scopes-and-file-colors.html)）：
   - `TIM-06`：对业务包启用 3 项无参 `now()` 检查（`LocalDate`、`LocalDateTime`、`Instant`，改用构造器注入的 `Clock`；`ZonedDateTime.now()` 另由 ArchUnit 覆盖）；
   - `COL-09`：对在线 Web/RPC 请求包启用禁用 `parallelStream()` 检查；
   - `SEC-04`：对验证码、令牌等安全敏感模块启用 `SecureRandom` 检查；
   - `AGT-08`：对异步等待场景启用禁用 `Thread.sleep` 检查；
   - `RES-04`（`Lingxiao-JDK21` / `JDK25`）：在机器协议模块检查 `String.formatted(...)`。按协议显式指定区域，中立格式用 `Locale.ROOT`，英文日期名称用 `Locale.ENGLISH`。
   - `TST-05`（`Lingxiao-JDK21` / `JDK25`）：对 Spring Boot 3.4+ / 4.x 测试模块启用 `@MockitoBean` 替换 `@MockBean` 检查。

> **环境前提与升级说明**：ZIP 只含 IDEA 设置（Community 与 Ultimate 版本均支持），无需运行脚本、安装第三方插件或修改项目依赖。请使用支持目标 Java 语言级别的 IDEA 版本（如 JDK 8/11/17 建议 2022.3+，JDK 21 建议 2023.3+，JDK 25 需支持 Java 25 语言级别的 2025.3+），并保持启用 IDEA 自带的 **Structural Search（结构化搜索）** 插件；如已禁用自带的 **Groovy** 插件，请重新启用，否则 JDK 21、25 方案中的三项 `[COL-05]` 脚本检查不会运行。升级同名全局方案时，重新导入新版设置 ZIP 并重启即可（注意重新导入会覆盖同名全局方案上的本地改动，需定制 `<scope>` 时推荐改用项目级方案）；若团队已将配置纳入项目 `.idea/` 版本控制，还需同步更新 `.idea/inspectionProfiles/` 与 `.idea/codeStyles/` 下的对应 XML（并合并保留已自定义的 `<scope>` 节点与 `.idea/scopes/`）。

### 单独导入与团队共享

| 文件 | 使用方式 |
| --- | --- |
| [JDK 8 检查方案](./idea/inspections/lingxiao-jdk8.xml) · [JDK 21 检查方案](./idea/inspections/lingxiao-jdk21.xml) · [JDK 25 检查方案](./idea/inspections/lingxiao-jdk25.xml) | 导入单个方案时，在 `Settings → Editor → Inspections` 的齿轮菜单中选择 `Import Profile`（若已有同名全局方案，先删除或重命名旧方案再导入）。 |
| [IDEA 代码样式](./idea/codestyle/lingxiao-codestyle.xml) · [.editorconfig](./.editorconfig) | 在 `Settings → Editor → Code Style → Java` 中选择 `Import Scheme → IntelliJ IDEA code style XML`。将 `.editorconfig` 放在项目根目录，供支持 EditorConfig 的编辑器读取。 |
| [JDK 21 团队模板](./idea/project-template/.idea/) | 共享模板中的 `codeStyles/` 和 `inspectionProfiles/`。`Project Default` 采用 JDK 21 规则。 |
| JDK 8 / 11 / 17 / 25 团队项目 | 导入对应基础版本的 XML（8/11/17 选 `JDK 8`，25 选 `JDK 25`），在检查设置中选择 `Copy to Project`，保存并选中项目级方案，将生成的 `.idea/inspectionProfiles/`（及共享的 `.idea/scopes/`、`.idea/codeStyles/`）纳入版本控制。混合 JDK 多模块项目可将最低公共基线设为项目默认方案，再按模块 Scope 为高版本模块开启 JDK 21 / 25 检查。[JetBrains 项目级检查方案说明](https://www.jetbrains.com/help/idea/customizing-profiles.html) |

### 实时代码模板

导入设置 ZIP 后已自动包含实时代码模板（单独安装可将 [模板定义](./idea/templates/Lingxiao.xml) 放入 IDEA 配置目录的 `templates/` 子目录并重启）。在 Java 编辑器中输入缩写并按 `Tab` 展开；`lxlog`、`lxnull` 和 `lxtest` 分别适用于已引入 SLF4J、JSpecify 和 JUnit Jupiter 依赖的项目。

| 缩写 | 用途 | 规则 |
| --- | --- | --- |
| `lxlog` | 声明 SLF4J 日志字段 | `[LOG-01]` |
| `lxnull` | 在 `package-info.java` 中声明 `@NullMarked` | `[NUL-02]` |
| `lxlock` | 在 `try/finally` 中释放已获取的锁 | `[CON-03]` |
| `lxbd` | 按两位小数将整数分转换为 `BigDecimal` | `[NUM-02]` |
| `lxtodo` | 记录待办事项的负责人、日期和清理条件 | `[CMT-04]` |
| `lxtest` | 创建 JUnit Jupiter 测试方法 | `[TST-03]` |

---

## 在 IDEA 中查看示例与运行订单用券样板

### 1. 在 IDEA 中查看配对正反例诊断

用 IntelliJ IDEA 打开 [examples](./examples/) 并加载 Maven 项目，选择 JDK 21 或更高版本。示例自带检查方案 `Lingxiao Examples JDK21`（已针对示例作用域开启上述上下文检查）。浏览[合规正例](./examples/src/main/java/com/lingxiao/guidelines/compliant/)和[故意违规反例](./examples/src/main/java/com/lingxiao/guidelines/violations/)，对照源码注释查看预期诊断，在标有 `QUICK_FIX` 的位置按 `Alt+Enter` 预览自动修复。

### 2. 实跑手册 §7.3「订单用券」四层样板与构建门禁

[examples](./examples/) 内置手册 [§7.3「订单用券」](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#73-现代-java-端到端标杆代码样板)的可运行四层实现（[`com.lingxiao.order`](./examples/src/main/java/com/lingxiao/order/)：`adapter` / `application` / `domain` / `infrastructure`）、[H2 / MySQL 建表脚本](./examples/src/main/resources/schema-order-coupon.sql)与[持久化集成测试](./examples/src/test/java/com/lingxiao/order/application/)（已接入 [Verify 工作流](./.github/workflows/verify.yml)）。在 `mvn verify` 中，PMD 直接读取 [`configs/pmd/lingxiao-pmd.xml`](./configs/pmd/lingxiao-pmd.xml)，Spotless 与 Error Prone + NullAway 使用 [`examples/pom.xml`](./examples/pom.xml) 中的插件配置，ArchUnit 执行样板内的架构测试类（[`LingxiaoArchitectureTest`](./examples/src/test/java/com/lingxiao/guidelines/arch/LingxiaoArchitectureTest.java) 与 [`LingxiaoArchitectureRuleScopeTest`](./examples/src/test/java/com/lingxiao/guidelines/arch/LingxiaoArchitectureRuleScopeTest.java)）；[`configs/lombok.config`](./configs/lombok.config) 随仓库分发供下游项目接入，当前样板未运行 Lombok 注解处理器。

- **前置条件**：已安装 Maven 3.9+。样板代码通过 `--release 21` 固定目标字节码为 Java 21，并启用了 NullAway `JSpecifyMode=true`；运行 Maven 的宿主 `JAVA_HOME` 若选用 JDK 21，须为支持 `-XDaddTypeAnnotationsToSymbol=true` 的 **OpenJDK 21.0.8 或更新的 21 系列补丁**（如 **Eclipse Temurin 21.0.8+**；**Oracle JDK 21 不适用**，早于 `21.0.8` 的补丁亦不支持），也可使用 **JDK 22+（如 JDK 25 LTS）** 作为宿主 `JAVA_HOME`（若本机默认 `JAVA_HOME` 为 JDK 8 或不兼容发行版，请先在当前终端切换 `JAVA_HOME`）。
- **执行目录**：仓库根目录（`modern-java-guidelines`）。
- **执行命令**：

```bash
# 分别运行订单用券、恢复协议和锁与事务顺序测试
mvn -f examples/pom.xml -B "-Dtest=OrderCoupon*IntegrationTest" test
mvn -f examples/pom.xml -B "-Dtest=RecoveryProtocolIntegrationTest" test
mvn -f examples/pom.xml -B "-Dtest=LockedTransactionExecutorTest" test

# 运行全部示例单测、§7.3 集成测试、ArchUnit 架构门禁及 Spotless / PMD / NullAway 检查
mvn -f examples/pom.xml -B verify

pwsh -File ./scripts/verify-pmd-examples.ps1
pwsh -File ./scripts/verify-mysql.ps1
```

- **可观察的预期结果**：
  1. **单独运行 §7.3 样板测试**：输出 `Tests run: 25, Failures: 0, Errors: 0` 与 `BUILD SUCCESS`，在无外层测试事务下通过真实 `DataSourceTransactionManager` 校验 H2（MySQL 模式）最终持久化状态：
     - **首次核销、数据库时间裁决与面额边界**：同库报价与最终核销 `UPDATE` 均以数据库时间 `CURRENT_TIMESTAMP(3)` 裁决有效期（应用 `Clock` 偏快时仍正常核销有效券，数据库已到期券稳定拒绝并持久化 `A7101`）；面额等于订单总额时实付为 `0.00`（`00000`）；超额面额券（如 30 元订单用 40 元有效券）在核销前拦截并返回 `COUPON_AMOUNT_EXCEEDS_ORDER`（`A7107`），落盘可重放拒绝回执，券保持 `UNUSED` 且订单金额与版本不变；
     - **同键同参重放、异参拦截、真实同键并发竞争与已存在处理中记录**：同键同参重放直接返回首次提交回执（`00000`）且不重查报价；同键异参返回 `IDEMPOTENCY_PARAMETER_MISMATCH`（`A7105`）；两个独立事务以同买家、同订单、同券、同幂等键并发进入 `tryClaimKey` 申领路径时，败方等胜方提交后回滚空事务并在事务外读取胜方已提交回执，**双方得到相同的 `00000` 成功回执，券与订单各更新一次，数据库仅存一份 `COMPLETED/APPLIED` 回执**；若库中已存在先前独立提交的 `PROCESSING` 记录，则回滚并返回 `IDEMPOTENCY_IN_PROGRESS`（`A7106`），完成后重放返回 `00000`；
     - **订单版本冲突回滚、原键重试与同券争抢**：券在事务内更新为 `USED` 且幂等槽写入 `PROCESSING` 后，若并发更新使订单乐观锁条件更新零行命中，抛出 `OrderVersionConflictException` 触发整笔事务回滚——数据库券状态恢复为 `UNUSED`、幂等占位记录一并撤销不留残锁，接口返回 `ORDER_VERSION_CONFLICT`（`A7104`）；调用方随后使用**原幂等键**重试即可在新版本待支付订单上成功核销（若重试前订单已变为 `PAID`，则提交 `ORDER_STATE_CONFLICT` / `A7103` 拒绝回执并支持同键重放）；不同幂等键并发争抢同一张券时至多一单核销成功。
     - **金额和标识符边界**。已有优惠返回可重放的 `A7103`，金额损坏时回滚且不占用幂等键。券码和幂等键区分大小写、重音与 Unicode 组合形式。
  2. [恢复协议测试](./examples/src/test/java/com/lingxiao/order/application/RecoveryProtocolIntegrationTest.java) 共 7 项。验证失权写入影响 0 行、结果缺失时检查点一起回滚、外部写入中断后按原身份补登记、重复匹配对象保持待核验，以及游标不能越过尚未移交的失败项。测试使用可控时钟和独立数据库模拟到期、中断与对象存储，未重启真实进程或访问对象存储服务。
  3. 8 项[锁与事务顺序单测](./examples/src/test/java/com/lingxiao/order/application/LockedTransactionExecutorTest.java)使用记录调用顺序的锁和事务管理器替身，检查 [`LockedTransactionExecutor`](./examples/src/main/java/com/lingxiao/order/application/LockedTransactionExecutor.java)（`[CON-08]`）。覆盖提交或回滚后解锁、拒绝外层事务、抢锁失败、等待中断和解锁异常，未连接真实分布式锁服务。
  4. **全量 Maven 验证**本轮实测输出 `Tests run: 69, Failures: 0, Errors: 0` 与 `BUILD SUCCESS`。包含 20 项[正例示例测试](./examples/src/test/java/com/lingxiao/guidelines/compliant/)、1 项 `CouponApplyResult` 单测、32 项 H2 集成测试、8 项锁与事务顺序单测和 [8 项 ArchUnit 架构和范围测试](./examples/src/test/java/com/lingxiao/guidelines/arch/)，并执行 NullAway、Spotless 与 PMD 检查。教学反例包 `violations/` 在 Spotless 和常规 PMD 门禁中排除。
  5. **门禁职责边界**。IDEA 检查方案提供实时 AST/SSR 诊断与 `Alt+Enter` 快修。Maven `verify` 检查编译期空安全、版式导入、PMD 规则、四层依赖方向与事务持久化。跨服务业务契约演进、真实下游超时及权限边界语义仍需人工评审与契约测试。

- **额外 CI 检查**需要 PowerShell 7。[PMD 回归脚本](./scripts/verify-pmd-examples.ps1) 纳入反例包，按类、方法和规则逐项比对 12 条诊断，并要求包括[周期任务正例](./examples/src/main/java/com/lingxiao/guidelines/compliant/PeriodicTask.java)在内的合规源码零告警。[MySQL 脚本](./scripts/verify-mysql.ps1) 需要可运行 Linux 容器的本机 Docker。脚本启动一次性 `mysql:8.4.11`，仅绑定本机回环随机端口，运行 25 项用券测试、7 项恢复测试与 1 项旧表升级测试（`Tests run: 33`），结束后移除容器。仅 `mysql-it` 配置在测试期间引入 Oracle Connector/J 9.6.0。首次使用需能获取镜像和 Maven 依赖。

### 3. 已复用旧版订单用券样板时如何升级

本样板不叠加或替换已有优惠。券码与幂等键按原文比较，区分大小写、重音和 Unicode 组合形式。Java 与 MySQL 需同步使用这套语义。请先核对业务规则，尤其是历史客户端是否曾用不同大小写重试同一请求。

1. 新库用[建表脚本](./examples/src/main/resources/schema-order-coupon.sql)。`CREATE TABLE IF NOT EXISTS` 不会更新已有表。仅当旧表与本样板一致时，才评估[旧表升级脚本](./examples/src/main/resources/upgrade-order-coupon-identifiers.sql)。先在副本核对 `SHOW CREATE TABLE`、唯一索引、历史回执与实际请求原文。旧规则下已被当成同一键的不同拼写无法由 DDL 自动还原，须先核对并处理仍在重试的请求，防止切换后被作为新请求执行。
2. 在维护窗口停写并排空在途事务，备份并验证可恢复性。按脚本顺序执行两条 `ALTER TABLE`。MySQL DDL 会隐式提交。如果只完成了一部分，保持停写，核对实际列和索引后补齐未完成的步骤。
3. 确认 `t_user_coupon.coupon_code` 和 `t_idempotency_record` 的 `biz_op`、`idempotency_key`、`coupon_code` 均为 `utf8mb4_0900_bin`，两个唯一索引的列和顺序与建表脚本一致。用配套代码在隔离副本复验原键重放、异参拒绝、不同原键独立处理和金额边界，再恢复写入。新键写入后不可盲目改回旧排序规则，若有问题先停写并核对可能合并的键及新增回执。

### 4. 验证 JDK 8、11、17、21、25 的语法与标准库用法

[独立样板](./examples/jdk-baselines/)分别验证各版本有代表性的语法与标准库用法。Maven 订单用券样板仍固定使用 `--release 21`。

以 JDK 17 为例，先用 `javac -version` 和 `java -version` 确认两者均为 17。在仓库根目录创建空目录 `target/baselines`，从仓库根目录依次执行以下命令。

```bash
javac -encoding UTF-8 -d target/baselines examples/jdk-baselines/Jdk17.java
java -cp target/baselines com.lingxiao.baseline.Jdk17
```

两条命令均应以退出码 0 结束，程序成功时没有输出。验证其他版本时，将编译器和运行时一起切换到目标 JDK，并将两条命令中的 `17` 同时替换为 `8`、`11`、`21` 或 `25`。

---

## 接入构建和持续集成

根据模块的 JDK、构建工具和所需规则选取配置。IDEA 的编辑器诊断和流水线中的构建检查分别配置。按手册 `[BLD-01]`，开发机与 CI 构建守护进程的宿主 `JAVA_HOME` 统一使用 **JDK 21 或 JDK 25**（存量 JDK 8 / 11 / 17 模块通过 `<release>` 或 Toolchain 隔离目标字节码，以兼容新版格式化与静态分析插件）；存量工程可结合 Spotless `ratchetFrom`、按子模块放置 `lombok.config`、逐包添加 `@NullMarked`、PMD 排除历史包、ArchUnit `FreezingArchRule` 与 Sonar“新代码门禁（New Code）”渐进落地。

| 工具 | 配置与适用范围 |
| --- | --- |
| Lombok | [lombok.config](./configs/lombok.config) 将 `@SneakyThrows`、`@Data`、`@Cleanup`、`val` 和 `@Synchronized` 的使用设为编译错误（`[DOP-10]`；新建项目放根目录，存量项目可按已治理子模块启用）。 |
| PMD 7.x（7.16 起） | [PMD 规则集](./configs/pmd/lingxiao-pmd.xml)（可用于 Maven `maven-pmd-plugin` 或 Gradle `pmd` 插件）检查数值、区域设置、资源、异常及复杂度。业务方法和普通构造器最多 5 个形参；单构造器 Spring 组件类（如 `@Service`、`@RestController`）及标注 `@Autowired` / `@Inject` 的构造器自动豁免。使用自定义 Spring 组合注解时，将其全限定名加入规则集中 `ExcessiveParameterList` 的组件列表。 |
| SonarQube | [JDK 21 Quality Profile](./configs/sonar/lingxiao-sonar-profile-jdk21.xml) 配置分析规则和阈值（JDK 8 / 11 / 17 / 25 模块请对照手册附录调整 `sonar.java.source` 与激活规则）。`javasecurity:*` 需要支持污点分析的版本。IDEA 的方法与 Lambda 长度检查统计**非注释语句数**（上限分别为 `80` 和 `5`），而手册规定的**有效代码行上限**（单方法 `≤ 80`、Lambda `≤ 5`）由 Sonar 检查。仅运行 `./mvnw verify` 不会自动触发 Sonar 阻断合并，流水线须额外执行 Sonar 扫描并校验 Quality Gate 结果（如附加 `-Dsonar.qualitygate.wait=true`）。 |
| Spotless | [Maven 配置](./configs/spotless/maven-spotless-snippet.xml) · [Gradle 配置](./configs/spotless/gradle-spotless-snippet.kts)。使用 `palantir-java-format`（`2.103.0`），禁止生产代码通配符导入（JDK 25 模块请同时取消 `<forbidModuleImports />` / `forbidModuleImports()` 注释，`[FMT-02]`），测试代码仅允许三条静态通配符导入：`org.junit.jupiter.api.Assertions.*`、`org.assertj.core.api.Assertions.*`、`org.mockito.Mockito.*`。 |
| Error Prone 与 NullAway | [Maven 配置片段](./configs/errorprone-nullaway/maven-nullaway-snippet.xml)（面向 `[JDK 21+]` 模块，Gradle 项目可参考同组编译器参数自行接入）基于 JSpecify 检查标有 `@NullMarked` 的包。需先在依赖中声明 `org.jspecify:jspecify:1.0.0`，保留 `-XDcompilePolicy=simple` 与 `--should-stop=ifError=FLOW`，将 `-Xplugin:ErrorProne` 及所有 `-Xep*` 选项放在**同一个 `<arg>` 元素**内（使用 JDK 21 运行 `javac` 时须选用支持该参数的 OpenJDK 21.0.8+ 发行版——如 Eclipse Temurin 21.0.8+，Oracle JDK 21 不适用——并取消 `-XDaddTypeAnnotationsToSymbol=true` 注释；JDK 22+/25 原生支持），再按编译器启动方式（进程内 `.mvn/jvm.config` 或 `<fork>true</fork>` / Toolchain `-J` 前缀）配置 `jdk.compiler` 模块访问参数。[JSpecify 依赖配置](https://jspecify.dev/docs/using/) · [Error Prone 的 Maven 参数清单](https://errorprone.info/docs/installation#maven) |
| ArchUnit | [架构测试模板](./configs/archunit/LingxiaoArchitectureTest.java)（引入 `archunit-junit5` 即可随 Maven / Gradle 单测执行）已内置四层单向依赖、禁字段注入、禁标准流/JUL 日志、禁无参 `now()` 与 `ZoneId.systemDefault()`、禁在线 `..web..` / `..rpc..` 包 `parallelStream()`（避免误拦 `adapter.batch` 等离线包）及禁公开 `ScopedValue` 字段检查。替换根包名后，时间规则默认扫描该根包下的生产类；按需限定业务包、补充其他在线请求入口包或类，并根据团队契约包自行扩展 RPC 出参枚举等定制规则；多入口共享代码须结合实际调用链审查。 |

**逐项评审行数例外。** 方法和文件仍按 80 与 500 有效行检查（`S138`、`S104`）。仅当职责单一、结构规律且拆分明显增加维护成本时，按 `[AGT-09]` 记录具体对象、实测行数、拆分代价、验证证据、批准人及复审条件。按审批范围处理具体命中并复跑门禁，其他限制不变。执行权、恢复和事务边界由专项测试与评审验证。

**核对 SonarQube 实际生效的检查。** 在 `Quality Profiles → Restore` 导入后绑定到分析项目，再用 `Back up` 导出为 `backup.xml`。在仓库根目录运行 `pwsh -File ./scripts/verify-sonar-profile.ps1 -BackupPath ./backup.xml`。脚本会报告缺失的规则和不一致的优先级或显式参数。Community Build 26.12.0.136340（SonarJava 9.0）实测导入 38/41 项，未启用 `java:S2095`、`javasecurity:S5145` 和 `javasecurity:S2083`。缺项须另用 PMD `CloseResource`、日志和文件路径边界测试及评审补充。`S6212` 只提示候选位置，数字字面量等场景按 `[VAR-01]` 保留显式类型。首次扫描也要查问题清单，默认新代码门禁可能通过。

Spotless 配置片段默认执行全量检查，避免主分支推送时 `origin/main` 已指向当前提交而形成空增量。PR 专用任务可取消片段中的注释并以 `origin/main` 作为增量基线，但 main push 或定期主干检查必须另跑一次不带 `ratchetFrom` 的全量检查。Maven 项目用 `./mvnw spotless:apply` 格式化、用 `./mvnw verify` 检查；Gradle 项目对应 `./gradlew spotlessApply` 和 `./gradlew check`。IDEA `Lingxiao` 代码样式提供缩进、列宽和大括号等日常编辑辅助，最终代码版式以构建脚本锁定的 Spotless 格式化器为准。

---

## 手册章节导览

| 章节 | 核心内容 |
| --- | --- |
| [凡例、标签约定与 AI 执行协议](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#凡例标签约定与-ai-执行协议) | 规则三元标识、版本集合语义、JDK 11 / 17 降级白名单、AI Step-0 探针协议与冲突裁决优先级 |
| [第一章 编程规约](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第一章-编程规约) | 命名、版式、`BigDecimal` 精度、`var` / `_`、OOP 与 DOP（`record` / `sealed`）、JSpecify 空安全、`Clock` 时间、集合流、虚拟线程与 `ScopedValue` |
| [第二章 异常、错误码、日志与资源安全](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第二章-异常错误码日志与资源安全) | 异常中断恢复、A/B/C 三级错误码、`try-with-resources`、`Locale.ROOT` 与 SLF4J 结构化日志 |
| [第三章 单元测试与契约测试规约](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第三章-单元测试与契约测试规约) | JUnit Jupiter + AssertJ 测试断言、Awaitility 异步验证与跨进程契约兼容测试 |
| [第四章 工程结构与多版本混合治理](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第四章-工程结构与多版本混合治理) | 四层架构与双轨模型、Maven / Gradle 工具链隔离、Spring Boot 2.7 / 3.x / 4.x 跨代矩阵与二方包拆分 |
| [第五章 MySQL 数据库、事务与缓存规约](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第五章-mysql-数据库事务与缓存规约) | 建表索引、MyBatis 动态条件防护、短事务边界、原子条件更新、持久幂等与 Outbox 可靠事件 |
| [第六章 安全编码规约](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第六章-安全编码规约) | 防 SQL 注入、防路径穿越与压缩炸弹、加密算法选型、零硬编码密钥、防越权（IDOR）与全网段防 SSRF |
| [第七章 AI 智能体协同编码专项规约](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#第七章-ai-智能体协同编码专项规约) | 防幻觉铁律、跨代选型矩阵、端到端标杆样板、8 项交付自检门禁与 **23 条 AI 反模式黑名单** |
| [附录：可执行规则字典与自动化门禁映射表](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md#附录可执行规则字典与自动化门禁映射表) | 核心规约与编译 / 静态 / 架构 / 运行期 / 人工门禁的映射边界及 CI 硬阻断准则 |

---

## 版本与维护

- **版本标签语义**：手册的 `[全版本]` 对应主力代际 `{8, 21, 25}`，其通用工程规约同样覆盖过渡期 JDK 11 / 17 项目；`[JDK 8]`、`[JDK 21]`、`[JDK 25]` 分别限定到对应字节码版本，`[JDK 21+]` 适用于 JDK 21 和 25。
- **过渡期 JDK 11 / 17 降级规则**：代际差异条款统一以 `[JDK 8]` 规约为底线，仅白名单放行对应版本已转正原语——`JDK 11+` 放行 `var`、`List/Set/Map.of`、`List/Set/Map.copyOf`、`Optional.isEmpty`、`Optional.orElseThrow()`、`String.isBlank/strip`、`Collection.toArray(IntFunction)`、`HttpClient`；`JDK 17` 额外放行文本块 `"""`、`record`、`sealed`、`instanceof` 类型模式、箭头 `switch ->`、`Stream.toList()`；严禁在 `JDK 17` 中使用 `HashMap.newHashMap(n)`（19+）、`Math.clamp`（21+）、`SequencedCollection`（21+）、`switch` 类型/Record 模式解构与 `case null`（21+）及虚拟线程（21+）。
- **配置与文档同步维护**：
  - 修改 [IDEA 配置源文件](./idea/) 后，在仓库根目录使用跨平台 PowerShell 7 运行 `pwsh -File ./scripts/build-idea-artifacts.ps1`（[生成脚本](./scripts/build-idea-artifacts.ps1)），同步更新 `idea/project-template/`、`examples/.idea/` 检查方案及 `idea/dist/lingxiao-idea-settings.zip`。
  - 修改手册正文后，在仓库根目录使用 PowerShell 7 运行 `pwsh -File ./scripts/build-skill-references.ps1`（[同步脚本](./scripts/build-skill-references.ps1)）更新 Agent Skill 的 `references/` 切片；若涉及规则编号、核心强制红线、阈值或版本边界调整，请同步核对 `site/en/rule-reference.md`、`skills/modern-java-guidelines/SKILL.md`、`ai/`、`idea/`、`configs/`、`examples/` 与 `README.md` / `README_EN.md`。
  - [在线文档站](./site/) 本地预览或构建需 Node.js 20+，在仓库根目录执行 `npm --prefix site ci` 后运行 `npm --prefix site run docs:dev` 或 `npm --prefix site run docs:build`（前置脚本会自动从根目录手册正文同步全部章节，并将 `idea/dist/lingxiao-idea-settings.zip` 复制至站点同源下载目录）。首次启用请将 `Settings → Pages → Source` 设为 `GitHub Actions`。推送 `main` 或在 `main` 手动运行 [Verify](./.github/workflows/verify.yml) 时，只有验证成功后才会[发布](./.github/workflows/deploy-docs.yml)本次构建并检查过的站点产物。PR 仅验证。
  - 仓库通过 [Verify 工作流](./.github/workflows/verify.yml) 与 [`scripts/verify-repo.mjs`](./scripts/verify-repo.mjs) 自动校验示例编译测试、派生文件同步、链接锚点与站内搜索精度；提交问题或参与修订请阅读[参与贡献与仓库维护指南](./CONTRIBUTING.md)。

本项目按 Apache License 2.0 发布。[许可证全文](./LICENSE)
