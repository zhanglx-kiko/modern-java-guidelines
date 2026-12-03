# 现代 Java 开发手册（凌霄版）

《现代 Java 开发手册（凌霄版）》v2.3.2 面向使用 JDK 8、21 和 25 的 Java 开发团队。手册按规则编号说明适用版本、约束和示例。仓库提供 IntelliJ IDEA 检查方案、供编辑器检查的正反例、可运行的正例测试、构建检查配置及 AI 编程工具的项目指引。[阅读手册正文](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md)

手册参考了阿里巴巴和华为的 Java 编程规范、OpenJDK 的局部变量类型推断与面向数据编程指南，以及 JSpecify 和 SonarSource 的规则。代码格式使用项目指定版本的 `palantir-java-format`。

## 在 IDEA 中查看示例

用 IntelliJ IDEA 打开 [examples](./examples/) 并加载 Maven 项目，选择 JDK 21 或更高版本。示例自带检查方案 `Lingxiao Examples JDK21`。

浏览[正例](./examples/src/main/java/com/lingxiao/guidelines/compliant/)和[反例](./examples/src/main/java/com/lingxiao/guidelines/violations/)，对照源码注释查看预期诊断。在标有 `QUICK_FIX` 的位置按 `Alt+Enter` 查看修复建议。在 `examples/` 下运行 `mvn verify` 可执行[示例测试](./examples/src/test/java/com/lingxiao/guidelines/compliant/)。

`[COL-05]` 允许显式指定固定容量。直接把订单数传给构造器时，应手动改为 `HashMap.newHashMap(orderNos.size())`。

![同一检查下，固定容量 16 没有诊断，直接传入 orderNos.size() 的构造器被标出](./docs/images/idea-col05-capacity.png)

<details>
<summary>查看自动修复截图：集合容量与 JDBC 金额文本</summary>

![JDK 21 示例中，IDEA 将手算容量公式替换为 HashMap.newHashMap 调用](./docs/images/idea-quickfix-col05.jpg)

![IDEA 将 JDBC 金额文本参数的 toString() 替换为 toPlainString()](./docs/images/idea-preview-num02.jpg)

</details>

## 将 IDEA 配置用于业务项目

### 导入设置 ZIP

1. 下载 [IDEA 设置 ZIP](./idea/dist/lingxiao-idea-settings.zip)。在 IDEA 中选择 **文件 → 管理 IDE 设置 → 导入设置**（`File → Manage IDE Settings → Import Settings`），选择 ZIP 原文件，按提示重启。
2. 在 **设置 → 编辑器 → 检查** 中按项目的目标 JDK 选择 `Lingxiao-JDK8`、`Lingxiao-JDK21` 或 `Lingxiao-JDK25`。在 **设置 → 编辑器 → 代码样式 → Java** 中选择 `Lingxiao` 代码样式。
3. 通用方案默认关闭依赖业务上下文的部分检查。例如，可在检查设置中搜索 `TIM-06`，针对业务包启用三项无参 `now()` 检查。团队也可对在线请求包启用并行流检查、对验证码模块启用随机数检查。[JetBrains 检查作用域说明](https://www.jetbrains.com/help/idea/creating-custom-inspections.html)

ZIP 只含 IDEA 设置，直接导入即可，无需运行脚本、安装第三方插件或修改项目依赖。如已禁用 IDEA 自带的 Groovy 插件，请重新启用，以运行 JDK 21、25 方案中的两项 `[COL-05]` 检查。升级同名全局方案时，请重新导入 ZIP 并重启。团队已将方案复制到项目内时，还需更新项目内的 XML。

### 单独导入与团队共享

| 文件 | 使用方式 |
| --- | --- |
| [JDK 8 检查方案](./idea/inspections/lingxiao-jdk8.xml) · [JDK 21 检查方案](./idea/inspections/lingxiao-jdk21.xml) · [JDK 25 检查方案](./idea/inspections/lingxiao-jdk25.xml) | 首次导入单个方案时，在 `Settings → Editor → Inspections` 的齿轮菜单中选择 `Import Profile`。 |
| [IDEA 代码样式](./idea/codestyle/lingxiao-codestyle.xml) · [.editorconfig](./.editorconfig) | 在 `Settings → Editor → Code Style → Java` 中选择 `Import Scheme → IntelliJ IDEA code style XML`。将 `.editorconfig` 放在项目根目录，供支持 EditorConfig 的编辑器读取。 |
| [JDK 21 团队模板](./idea/project-template/.idea/) | 共享模板中的 `codeStyles/` 和 `inspectionProfiles/`。`Project Default` 采用 JDK 21 规则。 |
| JDK 8 或 25 团队项目 | 导入对应版本的 XML，在检查设置中选择 `Copy to Project`，保存并选中项目级方案，将生成的 `.idea/inspectionProfiles/` 纳入版本控制。混合 JDK 项目可按模块作用域配置高版本检查。[JetBrains 项目级检查方案说明](https://www.jetbrains.com/help/idea/customizing-profiles.html) |

### 实时代码模板

在 Java 编辑器中输入缩写并按 `Tab` 展开。`lxlog`、`lxnull` 和 `lxtest` 分别适用于已使用 SLF4J、JSpecify 和 JUnit Jupiter 的项目。[模板定义](./idea/templates/Lingxiao.xml)

| 缩写 | 用途 | 规则 |
| --- | --- | --- |
| `lxlog` | 声明 SLF4J 日志字段 | `[LOG-01]` |
| `lxnull` | 在 `package-info.java` 中声明 `@NullMarked` | `[NUL-02]` |
| `lxlock` | 在 `try/finally` 中释放已获取的锁 | `[CON-03]` |
| `lxbd` | 按两位小数将整数分转换为 `BigDecimal` | `[NUM-02]` |
| `lxtodo` | 记录待办事项的负责人、日期和清理条件 | `[CMT-04]` |
| `lxtest` | 创建 JUnit Jupiter 测试方法 | `[TST-03]` |

## 接入构建和持续集成

根据模块的 JDK、构建工具和所需规则选取配置。IDEA 的编辑器诊断和流水线中的构建检查分别配置。

| 工具 | 配置与适用范围 |
| --- | --- |
| Lombok | [lombok.config](./configs/lombok.config) 将 `@SneakyThrows`、`@Data`、`@Cleanup`、`val` 和 `@Synchronized` 的使用设为编译错误。 |
| PMD 7.16+ | [PMD 规则集](./configs/pmd/lingxiao-pmd.xml) 检查数值、区域设置、资源、异常及复杂度。业务方法和普通构造器最多五个形参，Spring 注入构造器豁免。使用自定义 Spring 组合注解时，将其全限定名加入规则中的组件列表。 |
| SonarQube | [JDK 21 Quality Profile](./configs/sonar/lingxiao-sonar-profile-jdk21.xml) 配置分析规则和阈值。安全污点分析规则需要相应分析器。若要阻止合并，流水线须执行分析并读取 Quality Gate 结果。IDEA 的方法与 Lambda 长度检查统计非注释语句数，手册中的有效代码行上限由 Sonar 检查。 |
| Spotless | [Maven 配置](./configs/spotless/maven-spotless-snippet.xml) · [Gradle 配置](./configs/spotless/gradle-spotless-snippet.kts)。使用 `palantir-java-format`，禁止生产代码通配符导入，测试代码仅允许手册列出的三条静态通配符导入。 |
| Error Prone 与 NullAway | [Maven 配置](./configs/errorprone-nullaway/maven-nullaway-snippet.xml) 使用 JSpecify 检查标有 `@NullMarked` 的代码。先在项目依赖中声明 JSpecify，再按编译器的启动方式传递模块访问参数。[JSpecify 依赖配置](https://jspecify.dev/docs/using/) · [Error Prone 的 Maven 参数清单](https://errorprone.info/docs/installation#maven) |
| ArchUnit | [架构测试模板](./configs/archunit/LingxiaoArchitectureTest.java) 检查分层依赖、时间 API 和在线请求包中的并行流。替换根包名后，时间规则默认扫描该根包下的生产类。按需限定业务包，并为并行流规则补充在线请求专用包。共享代码须结合实际调用链审查。 |

Spotless 默认以 `origin/main` 为增量基准，检出时须包含该引用。使用其他主分支的项目应调整 `ratchetFrom`。Maven 项目用 `./mvnw spotless:apply` 格式化，用 `./mvnw verify` 检查。Gradle 项目对应 `./gradlew spotlessApply` 和 `./gradlew check`。IDEA 代码样式提供缩进、列宽和大括号等设置，最终版式以项目锁定的格式化器为准。

## AI 编程工具的项目指引

将适用的文件复制到目标仓库中的指定路径，并提供手册正文，以便按规则编号查阅适用条件。

| 工具 | 源文件 | 目标路径（相对于项目根目录） |
| --- | --- | --- |
| Codex、Antigravity 及支持 AGENTS.md 的工具 | [AGENTS.md](./ai/AGENTS.md) | `AGENTS.md` |
| Claude Code | [CLAUDE.md](./ai/CLAUDE.md) | `CLAUDE.md` |
| Cursor | [项目规则](./ai/.cursor/rules/lingxiao-java.mdc) | `.cursor/rules/lingxiao-java.mdc` |
| JetBrains Junie | [项目指引](./ai/.junie/guidelines.md) | `.junie/guidelines.md` |
| GitHub Copilot | [仓库指引](./ai/.github/copilot-instructions.md) | `.github/copilot-instructions.md` |

## 版本与维护

手册的 `[全版本]` 指 JDK 8、21 和 25。`[JDK 8]`、`[JDK 21]`、`[JDK 25]` 分别限定到对应版本。`[JDK 21+]` 适用于本手册覆盖的 JDK 21 和 25。

维护者修改 [IDEA 配置源文件](./idea/) 后，在仓库根目录使用 PowerShell 7 运行 `pwsh -File ./scripts/build-idea-artifacts.ps1` 重新打包。[生成脚本](./scripts/build-idea-artifacts.ps1)

本项目按 Apache License 2.0 发布。[许可证全文](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/LICENSE)
