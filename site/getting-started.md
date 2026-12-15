<script setup>
import { withBase } from 'vitepress';
</script>

# 快速接入指南（AI / IDEA / CI）

本页汇总将《现代 Java 开发手册（凌霄版）》v2.4.0 接入 AI 编程工具、IntelliJ IDEA 本地开发环境及构建流水线的完整步骤与前置条件。

## 1. 接入 AI 编程工具

### 方式一：安装标准 Agent Skill（推荐跨项目复用）

适用于支持 Agent Skills 规范的工具（如 Claude Code、Codex、Antigravity、Cursor）。在已安装 Node.js 且可访问 GitHub 的环境中执行（CLI 会自动识别仓库下的 `skills/modern-java-guidelines/SKILL.md`）：

```bash
npx skills add zhanglx-kiko/modern-java-guidelines
```

- **内网 / 离线安装**：直接将仓库中的 [`skills/modern-java-guidelines/`](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/skills/modern-java-guidelines) 目录复制到本机 `~/.claude/skills/`（Claude Code）或 `~/.agents/skills/`（Codex、Antigravity、Cursor 等；Windows 下 `~` 对应 `%USERPROFILE%`）。
- **自包含离线参考**：该技能目录自带按章节拆分的 `references/` 规则参考，独立安装即可离线查阅完整条款，无需在业务仓库额外放置手册正文。

### 方式二：放入业务仓库的项目级指引

覆盖上述工具及 JetBrains Junie、GitHub Copilot（适合团队随代码库统一版本控制）：

1. 按下表将适用的指引文件复制到目标业务仓库的指定路径；
2. 将本仓库根目录的 **`现代 Java 开发手册（凌霄版）.md` 按原文件名复制到目标业务仓库根目录**，供各工具按规则编号查阅适用条件（纯英文协作仓库可单独使用 [`ai/AGENTS.en.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/AGENTS.en.md)、[`ai/.cursor/rules/lingxiao-java.en.mdc`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.cursor/rules/lingxiao-java.en.mdc) 与 [`ai/.github/copilot-instructions.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.github/copilot-instructions.md)；若个人同时安装了全局 Skill，两者规则同源互补，项目特化约束以仓库内文件为准）。

| 工具 | 源文件 | 目标路径（相对于业务仓库根目录） |
| --- | --- | --- |
| Codex、Antigravity 及支持 `AGENTS.md` 的工具（中文） | [`ai/AGENTS.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/AGENTS.md) | `AGENTS.md` |
| Codex、Antigravity 及支持 `AGENTS.md` / `CLAUDE.md` 的工具（英文） | [`ai/AGENTS.en.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/AGENTS.en.md) | `AGENTS.md`（或 `CLAUDE.md`） |
| Claude Code（中文） | [`ai/CLAUDE.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/CLAUDE.md) | `CLAUDE.md` |
| Cursor（中文 / 英文） | [`lingxiao-java.mdc`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.cursor/rules/lingxiao-java.mdc) · [`lingxiao-java.en.mdc`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.cursor/rules/lingxiao-java.en.mdc) | `.cursor/rules/lingxiao-java.mdc` |
| JetBrains Junie | [`ai/.junie/guidelines.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.junie/guidelines.md) | `.junie/guidelines.md` |
| GitHub Copilot（英文） | [`ai/.github/copilot-instructions.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/.github/copilot-instructions.md) | `.github/copilot-instructions.md` |

---

## 2. 将 IDEA 配置用于业务项目

### 导入设置 ZIP

1. 下载 <a :href="withBase('/downloads/lingxiao-idea-settings.zip')" download>IDEA 设置 ZIP（本站直连）</a>（或从 [GitHub Raw 下载](https://github.com/zhanglx-kiko/modern-java-guidelines/raw/main/idea/dist/lingxiao-idea-settings.zip)）。在 IDEA 中选择 **文件 → 管理 IDE 设置 → 导入设置**（`File → Manage IDE Settings → Import Settings`），直接选择未解压的 ZIP 原文件，按提示重启。
2. 在 **设置 → 编辑器 → 检查**（`Settings → Editor → Inspections`）中按模块的目标字节码版本选择方案：
   - 目标为 JDK 8、21、25 的项目分别选择 `Lingxiao-JDK8`、`Lingxiao-JDK21` 或 `Lingxiao-JDK25`；
   - **过渡期 JDK 11 / 17 项目请选择 `Lingxiao-JDK8` 作为基础方案**（语言级别边界由 `javac --release` 拦截，该方案不会拦截 `var`、`record`、`List.of`、`Stream.toList()` 等已放行语法，同时不启用 JDK 19+/21+ 的 `HashMap.newHashMap` 与记录模式解构提示；注意下方 `RES-04` 与 `TST-05` 两条 SSR 检查位于 `Lingxiao-JDK21` / `JDK25` 方案中，语法放行白名单见[凡例第 2 节](/guide/overview#2-版本作用域标签集合语义与优先级裁决)）。
   - 以 JDK 8 规约为底线，`JDK 11+` 放行 `var`、`List/Set/Map.of`、`List/Set/Map.copyOf`、`Optional.isEmpty()`、`Optional.orElseThrow()`、`String.isBlank/strip`、`Collection.toArray(IntFunction)` 和 `HttpClient`。`JDK 17` 再放行文本块、`record`、`sealed`、`instanceof` 类型模式、箭头 `switch ->` 和 `Stream.toList()`。
   - 在 **设置 → 编辑器 → 代码样式 → Java** 中选择 `Lingxiao` 代码样式。
3. **按需启用依赖业务上下文的检查**：通用方案默认关闭需结合包职责判定的检查项。可在 `Settings → Editor → Inspections` 搜索框输入以下规则编号，针对自定义包作用域（Scope）启用（团队通过 Git 共享时，请先将该检查方案 `Copy to Project` 转为项目级方案，勾选自定义作用域的 **Share scope**，并将 `.idea/inspectionProfiles/` 与 `.idea/scopes/` 一并纳入版本控制；[JetBrains 检查作用域说明](https://www.jetbrains.com/help/idea/configuring-scopes-and-file-colors.html)）：
   - `TIM-06`：对业务包启用 3 项无参 `now()` 检查（`LocalDate`、`LocalDateTime`、`Instant`，改用构造器注入的 `Clock`；`ZonedDateTime.now()` 另由 ArchUnit 覆盖）；
   - `COL-09`：对在线 Web/RPC 请求包启用禁用 `parallelStream()` 检查；
   - `SEC-04`：对验证码、令牌等安全敏感模块启用 `SecureRandom` 检查；
   - `AGT-08`：对异步等待场景启用禁用 `Thread.sleep` 检查；
   - `RES-04`（`Lingxiao-JDK21` / `JDK25`）：在机器协议模块检查 `String.formatted(...)`。按协议显式指定区域，中立格式用 `Locale.ROOT`，英文日期名称用 `Locale.ENGLISH`。
   - `TST-05`（`Lingxiao-JDK21` / `JDK25`）：对 Spring Boot 3.4+ / 4.x 测试模块启用 `@MockitoBean` 替换 `@MockBean` 检查。

::: info 环境前提与版本升级说明
- **无需第三方插件，保持内置插件启用**：ZIP 兼容 IDEA Community 与 Ultimate 版本。请使用支持目标 Java 语言级别的 IDEA 版本（如 JDK 8/11/17 建议 2022.3+，JDK 21 建议 2023.3+，JDK 25 需支持 Java 25 语言级别的 2025.3+），并保持启用 IDEA 自带的 **Structural Search（结构化搜索）** 插件。如已禁用自带的 **Groovy** 插件，请重新启用，否则 JDK 21、25 方案中的三项 `[COL-05]` 脚本检查不会运行。
- **升级全局与项目级方案**：升级同名全局方案时，重新导入新版设置 ZIP 并重启即可（重新导入会覆盖同名全局方案上的本地改动，需定制 `<scope>` 时推荐改用项目级方案）。若团队已将配置纳入项目 `.idea/` 版本控制，还需同步更新 `.idea/inspectionProfiles/` 与 `.idea/codeStyles/` 下的对应 XML（并合并保留已自定义的 `<scope>` 节点与 `.idea/scopes/`）。
:::

### 单独导入与团队共享

| 文件 | 使用方式 |
| --- | --- |
| [JDK 8 检查方案](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/idea/inspections/lingxiao-jdk8.xml) · [JDK 21 检查方案](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/idea/inspections/lingxiao-jdk21.xml) · [JDK 25 检查方案](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/idea/inspections/lingxiao-jdk25.xml) | 导入单个方案时，在 `Settings → Editor → Inspections` 的齿轮菜单中选择 `Import Profile`（若已有同名全局方案，先删除或重命名旧方案再导入）。 |
| [IDEA 代码样式](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/idea/codestyle/lingxiao-codestyle.xml) · [`.editorconfig`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/.editorconfig) | 在 `Settings → Editor → Code Style → Java` 中选择 `Import Scheme → IntelliJ IDEA code style XML`。将 `.editorconfig` 放在项目根目录，供支持 EditorConfig 的编辑器读取。 |
| [JDK 21 团队模板](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/idea/project-template/.idea) | 共享模板中的 `codeStyles/` 和 `inspectionProfiles/`。`Project Default` 采用 JDK 21 规则。 |
| JDK 8 / 11 / 17 / 25 团队项目 | 导入对应基础版本的 XML（8/11/17 选 `JDK 8`，25 选 `JDK 25`），在检查设置中选择 `Copy to Project`，保存并选中项目级方案，将生成的 `.idea/inspectionProfiles/`（及共享的 `.idea/scopes/`、`.idea/codeStyles/`）纳入版本控制。混合 JDK 多模块项目可将最低公共基线设为项目默认方案，再按模块 Scope 为高版本模块开启 JDK 21 / 25 检查。[JetBrains 项目级检查方案说明](https://www.jetbrains.com/help/idea/customizing-profiles.html) |

### 实时代码模板（Live Templates）

导入设置 ZIP 后已自动包含实时代码模板（单独安装可将[模板定义](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/idea/templates/Lingxiao.xml)放入 IDEA 配置目录的 `templates/` 子目录并重启）。在 Java 编辑器中输入缩写并按 `Tab` 展开；`lxlog`、`lxnull` 和 `lxtest` 分别适用于已引入 SLF4J、JSpecify 和 JUnit Jupiter 依赖的项目。

| 缩写 | 用途 | 规则 |
| --- | --- | --- |
| `lxlog` | 声明 SLF4J 日志字段 | `[LOG-01]` |
| `lxnull` | 在 `package-info.java` 中声明 `@NullMarked` | `[NUL-02]` |
| `lxlock` | 在 `try/finally` 中释放已获取的锁 | `[CON-03]` |
| `lxbd` | 按两位小数将整数分转换为 `BigDecimal` | `[NUM-02]` |
| `lxtodo` | 记录待办事项的负责人、日期和清理条件 | `[CMT-04]` |
| `lxtest` | 创建 JUnit Jupiter 测试方法 | `[TST-03]` |

### 在 IDEA 中查看配对示例与运行订单用券样板

用 IntelliJ IDEA 打开仓库的 [`examples`](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/examples) 目录并加载 Maven 项目，选择 JDK 21 或更高版本。示例自带检查方案 `Lingxiao Examples JDK21`（已针对示例作用域开启上述上下文检查）。浏览[合规正例](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/examples/src/main/java/com/lingxiao/guidelines/compliant)、[§7.3 订单用券四层样板](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/examples/src/main/java/com/lingxiao/order)和[故意违规反例](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/examples/src/main/java/com/lingxiao/guidelines/violations)，对照源码注释查看预期诊断；在标有 `QUICK_FIX` 的位置按 `Alt+Enter` 查看修复建议。

已安装 Maven 3.9+，且运行 Maven 的宿主 `JAVA_HOME` 指向支持 `-XDaddTypeAnnotationsToSymbol=true` 的 **OpenJDK 21.0.8+**（如 **Eclipse Temurin 21.0.8+**；**Oracle JDK 21 不适用**）或 **JDK 22+ / JDK 25**（样板代码通过 `--release 21` 固定目标字节码为 Java 21）。

在仓库根目录依次执行以下命令。后两项需要 PowerShell 7，MySQL 检查还需要能运行 Linux 容器的本机 Docker。

```bash
mvn -f examples/pom.xml -B "-Dtest=OrderCoupon*IntegrationTest" test
mvn -f examples/pom.xml -B "-Dtest=RecoveryProtocolIntegrationTest" test
mvn -f examples/pom.xml -B verify
pwsh -File ./scripts/verify-pmd-examples.ps1
pwsh -File ./scripts/verify-mysql.ps1
```

- [订单用券集成测试](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/examples/src/test/java/com/lingxiao/order/application) 默认使用 H2，共 22 项。覆盖数据库时间裁决、等额与超额、已有优惠、损坏金额、标识符精确匹配、同键争抢、事务回滚及原键重放。
- [恢复协议测试](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/examples/src/test/java/com/lingxiao/order/application/RecoveryProtocolIntegrationTest.java) 共 6 项。验证失权写入影响 0 行、结果缺失时检查点一起回滚、外部写入中断后按原身份补登记，以及游标不能越过尚未移交的失败项。测试使用可控时钟和独立数据库模拟到期、中断与对象存储，未重启真实进程或访问对象存储服务。
- `verify` 共运行 54 项测试（含 8 项 ArchUnit），并执行 NullAway、Spotless 与 PMD 检查。PMD 脚本另行核对 12 项预期违规，多报或漏报均失败。样板未运行 Lombok 注解处理器。
- MySQL 脚本在一次性 `mysql:8.4.11` 容器中复跑上述 28 项并增加 1 项[旧表升级测试](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/examples/src/test/java/com/lingxiao/order/application/OrderCouponUpgradeIT.java)，共 29 项。Connector/J 仅用于测试。已有样板表请先阅读[升级说明](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/README.md#3-已复用旧版订单用券样板时如何升级)，在副本上验证。

`[COL-05]` 允许显式传入整数字面量固定容量（如 `new HashMap<>(16)`，无诊断）；直接传入 `orderNos.size()` 会被标出（需手动改写）；在具备明确目标类型（非 `var` 推断）时使用钻石语法 `new HashMap<>((int) (orderNos.size() / 0.75F + 1.0F))`，或使用显式键值类型 `new HashMap<K, V>((int) (orderNos.size() / 0.75F + 1.0F))` 手算容量公式均会被标出，并支持 `Alt+Enter` 自动替换为 `HashMap.newHashMap(orderNos.size())`（显式类型保留为 `HashMap.<K, V>newHashMap(...)`）：

![同一检查下，固定容量 16 没有诊断，直接传入 orderNos.size() 的构造器被标出](/images/idea-col05-capacity.png)

### 验证 JDK 8、11、17、21、25 的语法与标准库用法

[独立样板](https://github.com/zhanglx-kiko/modern-java-guidelines/tree/main/examples/jdk-baselines)分别验证各版本有代表性的语法与标准库用法。Maven 订单用券样板仍固定使用 `--release 21`。

以 JDK 17 为例，先用 `javac -version` 和 `java -version` 确认两者均为 17。在仓库根目录创建空目录 `target/baselines`，从仓库根目录依次执行以下命令。

```bash
javac -encoding UTF-8 -d target/baselines examples/jdk-baselines/Jdk17.java
java -cp target/baselines com.lingxiao.baseline.Jdk17
```

两条命令均应以退出码 0 结束，程序成功时没有输出。验证其他版本时，将编译器和运行时一起切换到目标 JDK，并将两条命令中的 `17` 同时替换为 `8`、`11`、`21` 或 `25`。

---

## 3. 接入构建和持续集成

根据模块的 JDK、构建工具和所需规则选取配置。IDEA 的编辑器诊断和流水线中的构建检查分别配置。按手册 [`[BLD-01]`](/guide/ch04-architecture-build#42-构建工具链隔离规范)，开发机与 CI 构建守护进程的宿主 `JAVA_HOME` 统一使用 **JDK 21 或 JDK 25**（存量 JDK 8 / 11 / 17 模块通过 `<release>` 或 Toolchain 隔离目标字节码，以兼容新版格式化与静态分析插件）；存量工程可结合 Spotless `ratchetFrom`、按子模块放置 `lombok.config`、逐包添加 `@NullMarked`、PMD 排除历史包、ArchUnit `FreezingArchRule` 与 Sonar“新代码门禁（New Code）”渐进落地。

| 工具 | 配置与适用范围 |
| --- | --- |
| Lombok | [`lombok.config`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/lombok.config) 将 `@SneakyThrows`、`@Data`、`@Cleanup`、`val` 和 `@Synchronized` 的使用设为编译错误（`[DOP-10]`；新建项目放根目录，存量项目可按已治理子模块启用）。 |
| PMD 7.x（7.16 起） | [PMD 规则集](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/pmd/lingxiao-pmd.xml)（可用于 Maven `maven-pmd-plugin` 或 Gradle `pmd` 插件）检查数值、区域设置、资源、异常及复杂度。业务方法和普通构造器最多 5 个形参；单构造器 Spring 组件类（如 `@Service`、`@RestController`）及标注 `@Autowired` / `@Inject` 的构造器自动豁免。使用自定义 Spring 组合注解时，将其全限定名加入规则集中 `ExcessiveParameterList` 的组件列表。 |
| SonarQube | [JDK 21 Quality Profile](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/sonar/lingxiao-sonar-profile-jdk21.xml) 配置分析规则和阈值（JDK 8 / 11 / 17 / 25 模块请对照[附录门禁字典](/guide/appendix-gates)调整 `sonar.java.source` 与激活规则）。`javasecurity:*` 需要支持污点分析的版本。IDEA 的方法与 Lambda 长度检查统计**非注释语句数**（上限分别为 `80` 和 `5`），而手册规定的**有效代码行上限**（单方法 `≤ 80`、Lambda `≤ 5`）由 Sonar 检查。仅运行 `./mvnw verify` 不会自动触发 Sonar 阻断合并，流水线须额外执行 Sonar 扫描并校验 Quality Gate 结果（如附加 `-Dsonar.qualitygate.wait=true`）。 |
| Spotless | [Maven 配置](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/spotless/maven-spotless-snippet.xml) · [Gradle 配置](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/spotless/gradle-spotless-snippet.kts)。使用 `palantir-java-format`（`2.103.0`），禁止生产代码通配符导入（JDK 25 模块请同时取消 `<forbidModuleImports />` / `forbidModuleImports()` 注释，`[FMT-02]`），测试代码仅允许三条静态通配符导入：`org.junit.jupiter.api.Assertions.*`、`org.assertj.core.api.Assertions.*`、`org.mockito.Mockito.*`。 |
| Error Prone 与 NullAway | [Maven 配置片段](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/errorprone-nullaway/maven-nullaway-snippet.xml)（面向 `[JDK 21+]` 模块，Gradle 项目可参考同组编译器参数自行接入）基于 JSpecify 检查标有 `@NullMarked` 的包。需先在依赖中声明 `org.jspecify:jspecify:1.0.0`，保留 `-XDcompilePolicy=simple` 与 `--should-stop=ifError=FLOW`，将 `-Xplugin:ErrorProne` 及所有 `-Xep*` 选项放在**同一个 `<arg>` 元素**内（使用 JDK 21 运行 `javac` 时须选用支持该参数的 OpenJDK 21.0.8+ 发行版——如 Eclipse Temurin 21.0.8+，Oracle JDK 21 不适用——并取消 `-XDaddTypeAnnotationsToSymbol=true` 注释；JDK 22+/25 原生支持），再按编译器启动方式（进程内 `.mvn/jvm.config` 或 `<fork>true</fork>` / Toolchain `-J` 前缀）配置 `jdk.compiler` 模块访问参数。[JSpecify 依赖配置](https://jspecify.dev/docs/using/) · [Error Prone 的 Maven 参数清单](https://errorprone.info/docs/installation#maven) |
| ArchUnit | [架构测试模板](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/configs/archunit/LingxiaoArchitectureTest.java)（引入 `archunit-junit5` 即可随 Maven / Gradle 单测执行）已内置四层单向依赖、禁字段注入、禁标准流/JUL 日志、禁无参 `now()` 与 `ZoneId.systemDefault()`、禁在线 `..web..` / `..rpc..` 包 `parallelStream()`（避免误拦 `adapter.batch` 等离线包）及禁公开 `ScopedValue` 字段检查。替换根包名后，时间规则默认扫描该根包下的生产类；按需限定业务包、补充其他在线请求入口包或类，并根据团队契约包自行扩展 RPC 出参枚举等定制规则；多入口共享代码须结合实际调用链审查。 |

**逐项评审行数例外。** 方法和文件仍按 80 与 500 有效行检查（`S138`、`S104`）。仅当职责单一、结构规律且拆分明显增加维护成本时，按 `[AGT-09]` 记录具体对象、实测行数、拆分代价、验证证据、批准人及复审条件。按审批范围处理具体命中并复跑门禁，其他限制不变。执行权、恢复和事务边界由专项测试与评审验证。

**核对 SonarQube 实际生效的检查。** 在 `Quality Profiles → Restore` 导入后绑定到分析项目，再用 `Back up` 导出为 `backup.xml`。在仓库根目录运行 `pwsh -File ./scripts/verify-sonar-profile.ps1 -BackupPath ./backup.xml`。脚本会报告缺失的规则和不一致的优先级或显式参数。Community Build 26.12.0.136340（SonarJava 9.0）实测导入 38/41 项，未启用 `java:S2095`、`javasecurity:S5145` 和 `javasecurity:S2083`。缺项须另用 PMD `CloseResource`、日志和文件路径边界测试及评审补充。`S6212` 只提示候选位置，数字字面量等场景按 `[VAR-01]` 保留显式类型。首次扫描也要查问题清单，默认新代码门禁可能通过。

Spotless 默认以 `origin/main` 为增量基准，CI 检出时须包含该引用及共同祖先提交（例如在 GitHub Actions `actions/checkout` 中设置 `fetch-depth: 0` 或显式执行 `git fetch origin main`）；使用其他主分支名称的项目请调整 `ratchetFrom`。Maven 项目用 `./mvnw spotless:apply` 格式化、用 `./mvnw verify` 检查；Gradle 项目对应 `./gradlew spotlessApply` 和 `./gradlew check`。IDEA `Lingxiao` 代码样式提供缩进、列宽和大括号等日常编辑辅助，最终代码版式以构建脚本锁定的 Spotless 格式化器为准。
