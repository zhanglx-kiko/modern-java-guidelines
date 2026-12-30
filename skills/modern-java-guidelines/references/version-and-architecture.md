# 现代 Java 开发手册（凌霄版）

* **文档版本**：v2.4.6（2026 LTS 基准）
* **适用范围**：JDK 8（存量维护） / JDK 21 LTS（主力生产） / JDK 25 LTS（新一代基线）
* **目标读者**：服务端研发工程师、架构师、静态代码门禁维护者、以及 **AI Coding Agent（Claude Code / Codex / Antigravity / Cursor 等）**
* **规范融合底座**：
  * 《阿里巴巴 Java 开发手册（黄山版）》—— 分级约束体例、领域后缀命名、集合/并发、错误码、工程与 MySQL 规约基座
  * 《华为 Java 语言编程规范》及安全编码实践 —— 数值溢出防御、信任边界校验、单调时钟、资源生命周期与安全编码红线
  * 《Google Java Style Guide》结构约定 + `palantir-java-format` —— 4 空格缩进 / 120 列宽 / 防阶梯式 Lambda 现代自动排版标准
  * OpenJDK 与业界权威指南 —— Stuart Marks《Local Variable Type Inference Style Guidelines》与 Brian Goetz《Data-Oriented Programming in Java》
  * 现代空安全契约 —— JSpecify 1.0（`@NullMarked` / `@Nullable`）+ Error Prone / NullAway 编译期空指针拦截体系
  * 可执行规则库 —— SonarSource Java Rules + PMD 7.x（7.16 起） + Spotless + ArchUnit

## 凡例、标签约定与 AI 执行协议

本手册中每一条规约均由 **`[唯一规则 ID]`** + **【约束等级】** + **`[版本作用域]`** 三元限定，人工 Code Review、CI 质量门禁及 AI Coding Agent 代码生成与审查均以此为准：

### 1. 规则标识、约束等级与门禁类型

* **规则 ID（如 `[NAM-01]`、`[CON-04]`）**：全局唯一语义锚点，供代码注释引用（`// Ref: [TXN-04]`）、PR 审查意见定位与 AI 规则检索。
* **【强制】**：编码与架构安全红线，**必须 100% 执行**。已接入自动化检查器的条款由编译器、Spotless、PMD、NullAway、ArchUnit 或 SonarQube 在 CI 阶段直接阻断合并；静态工具仅能覆盖局部语法或无法自动检测的条款（附录标注真实覆盖边界与 `人工` 门禁），必须由专项测试、Code Review 及 `[AGT-06]` AI 交付自检闭环兜底。
* **【推荐】**：经过大规模生产验证的最佳实践，原则上应当遵守；若因存量兼容或特殊性能场景确需偏离，须在代码注释或架构决策记录（ADR）中说明原因。
* **【参考】**：面向高并发、超低延迟或新一代架构演进的可选优化方向。

### 2. 版本作用域标签（集合语义与优先级裁决）

版本标签严格按**目标字节码集合语义**解释，正文与决策表统一按下表判定：

| 标签 | 适用目标字节码集合 | 语义说明 |
| :--- | :--- | :--- |
| **`[全版本]`** | `{8, 21, 25}` | 跨代通用规约；若条款内部出现 API 级子标签，以子标签限定为准 |
| **`[JDK 8]`** | `{8}` | 仅适用于存量 JDK 8 维护工程；现代 LTS 版本已有更优标准原语替代 |
| **`[JDK 21]`** | `{21}` | **仅针对 `--release 21` 工程**（含编译基线为 21、运行于 21/25 的跨代公共二方包） |
| **`[JDK 21+]`** | `{21, 25}` | 适用于 JDK 21 与 JDK 25 工程；**正例代码必须保证在 `--release 21` 且不开启 `--enable-preview` 时 100% 编译通过** |
| **`[JDK 25]`** | `{25}` | 仅适用于 `--release 25` 工程（含 JDK 22–25 期间正式转正的语言与标准库特性） |
| **`[版本分级]`** | 按子条款划分 | 同一规约在不同代际下存在互斥实现路径，须严格按子条款或互斥列对号入座 |

* **窄作用域优先原则**：同一编码场景命中多个条款时，**作用域集合更窄者优先**（`[JDK 25]` / `[JDK 21]` > `[JDK 21+]` > `[全版本]`；对照矩阵列头统一使用互斥标签 `[JDK 8]` / `[JDK 21]` / `[JDK 25]`）。
* **过渡期 JDK 11 / 17 仓库降级规则**：一律以 `[JDK 8]` 规约为底线，仅白名单放行对应版本已转正原语——`JDK 11+` 放行 `var`、`List/Set/Map.of`、`List/Set/Map.copyOf`、`Optional.isEmpty`、`Optional.orElseThrow()`、`String.isBlank/strip`、`Collection.toArray(IntFunction)`、`HttpClient`；`JDK 17` 额外放行文本块 `"""`、`record`、`sealed`、`instanceof` 类型模式、箭头 `switch ->`、`Stream.toList()`。**严禁在 JDK 17 中生成 `HashMap.newHashMap(n)`（19+）、`Math.clamp`（21+）、`SequencedCollection`（21+）、`switch` 类型/Record 模式解构与 `case null`（21+）及虚拟线程（21+）**。

### 3. AI Coding Agent 前置执行协议（Step-0 Protocol）

任何 AI 智能体在受本手册约束的仓库中编写、重构或审查代码前，**必须按以下四步建立精确上下文，严禁盲猜环境**：

1. **核对模块构建基线（Probe Baseline）**：优先读取目标模块与父工程的 `pom.xml`、`build.gradle(.kts)`、`gradle-wrapper.properties` 与 `.java-version`，按 `[BLD-01]` 确认 **Wrapper 版本、构建器运行 JVM、编译器 Toolchain、目标字节码版本（Maven `<release>` / Gradle `options.release`）及测试 JVM**，再核对 Spring Boot BOM 代际与模块已有依赖，严禁仅凭宿主机 `java -version` 或编译工具链推断目标运行语法版本。
2. **识别架构分层与契约边界（Locate Layer & Contract）**：确认待修改类归属的分层（`adapter` / `application` / `domain` / `infrastructure`）及是否属于**已对外发布的跨进程、持久化格式或二方包契约**；新建模型按 `[ARC-02]` 双轨制选型，存量已发布契约优先遵守 `[DOP-09]` 兼容演进原则。
3. **严守量化复杂度护栏（Cognitive Budget）**：所有代码规模、形参、嵌套与复杂度上限统一以 **`[AGT-09]` 为唯一权威阈值源**。方法与文件行数超限按该条评审，严禁为过门禁机械拆分。
4. **交付前闭环验证（Verify Before Completion）**：完成编码后，必须按 `[AGT-06]` 运行模块实际配置的增量格式化、静态检查与测试门禁，对无法自动检测的人工类【强制】红线逐条核验，未执行的检查项必须如实声明为“未验证”。

### 4. 规则冲突裁决优先级

**宿主安全与权限边界 > 用户当前明确指令 > 项目规则、已发布契约与当前构建事实 > 适用的手册正文 > Skill 与 AI 摘要 > 历史风格**。先用构建和契约事实判断条款是否适用。优先级决定适用依据，不能代替授权。

项目可细化或收紧要求。按以下机械规则裁决，不让 AI 猜测：

| 规则等级或标记 | 允许动作 | 当前范围 |
| --- | --- | --- |
| 【推荐】 | 可在明确模块、环境和版本范围内登记项目覆盖，用项目规则细化或替换推荐做法 | 所有【推荐】条款 |
| 【强制】且正文明确标记“可覆盖” | 可登记覆盖，但只限正文写明的对象、范围和差异 | 当前正文没有此类条款，登记覆盖项为 0 |
| `[AGT-09]` 的方法行数或文件行数 | 只能逐项例外审批，不属于项目覆盖 | 仅限获批对象，保留该条其他限制 |
| 其余全部【强制】条款 | 不可登记项目覆盖，也没有通用例外路径 | 必须执行原条款，冲突时停止自行放宽并请求针对对象的明确审批 |

当前手册的【强制】条款没有可登记覆盖项。`[AGT-09]` 的例外只能改变获批对象的指定方法或文件行数限制，不能豁免形参数、嵌套、认知复杂度、Lambda、布尔参数或其他规则，也不能扩大到同类对象。不得借覆盖、例外、项目惯例、注释、开关或兼容分支突破宿主安全与权限、用户授权、数据保护和已发布外部契约。

覆盖记录须包含规则 ID、项目规则路径与版本、模块与环境、版本范围、差异与理由、责任人及批准依据、契约风险、验证证据和失效或复审条件。完整模板见 `docs/ai-governance.md`。登记缺失、超范围或过期时执行通用条款。存量改动遵守 `[AGT-03]`。

## 第四章 工程结构与多版本混合治理

### 4.1 分层架构与对象模型双轨制

1. **[ARC-01]【推荐】** `[全版本]` 服务端工程自顶向下划分为单向依赖的四层（由 **ArchUnit** 守护依赖方向）：
   * **接口适配层（`adapter` / `web` / `rpc` / `mq`）**：路由暴露、协议格式校验（`@Valid`）、可信认证上下文提取与全局错误码转译；
   * **应用编排层（`application`）**：用例编排、外部只读查询前置、最小粒度事务控制、幂等与并发协调、以及应用层输出端口接口声明（如幂等记录端口），不含核心计价/状态规则计算；
   * **领域核心层（`domain`）**：聚合根、实体、值对象、领域服务、领域错误码枚举、领域事件、以及**仓储端口（Repository Interface）与外部网关防腐接口**；
   * **基础设施层（`infrastructure`）**：ORM 持久化实现、`DO`/`PO` 映射、缓存实现、本地消息表投递器、三方 RPC 防腐层实现（ACL）。
   * **依赖铁律**：`adapter -> application -> domain <- infrastructure`（`infrastructure` 亦可实现 `application` 层声明的输出端口接口；**`domain` 层严禁依赖任何外层包，`application` 层严禁反向依赖 `adapter` 或 `infrastructure` 具体实现**）。
   * **分别评估领域、工程、部署和事务边界**。独立领域可以是同一进程中的独立模块。多个状态长期要求同步生效、原子提交和共同回滚时，优先评估同一事务资源上的本地事务。拆服务或分库前，权衡独立扩缩容、故障隔离、数据归属、发布节奏与团队协作收益，以及一致性、幂等、重试、补偿、迁移、对账和运维成本。
   * **案例**。更换头像时，若审核状态与文件引用必须一起提交，却长期依赖跨服务预占、双向回调和反复对账，可重新划分数据归属。文件领域保留独立模块，审核和引用在同一进程、同一本地事务中更新。对象存储中的字节仍按 `[TXN-06]` 处理。网关与调度器可按隔离或扩缩容需要独立部署。

2. **[ARC-02]【强制】** `[JDK 21+]` 对新建及内部可控模型实行<strong>“双轨制建模”</strong>，严禁将数据库 `DO`/`PO` 直接穿透返回给前端或跨进程暴露：
   * **可变实体轨（`class`）**：需要 ORM 反射回填/代理增强的 `DO` / `PO` / JPA `@Entity`，以及承载状态演进的聚合根与可变业务对象（Stateful `BO`）；
   * **不可变契约轨（`record`）**：新建的 `Request`、`Response`、`Cmd`、`Qry`、`DTO`、`VO`、只读上下文快照（Immutable `BO`）、值对象与 `DomainEvent`（已有外部二进制调用方或特殊框架回填要求的存量类型按 `[DOP-09]` 保持兼容）；跨轨对象转换统一采用显式 `Assembler` 或编译期生成代码的 **MapStruct**，**严禁在核心链路使用基于反射、字段名或类型不一致时静默跳过且不支持 `record` 构造的 `BeanUtils.copyProperties`**。

### 4.2 构建工具链隔离规范

1. **[BLD-01]【强制】** `[全版本]` 严格区分并锁定工程构建的五个版本维度——**Wrapper 版本、启动构建守护进程的宿主 JDK、运行 `javac` 与注解处理器的编译 JDK、目标字节码 `--release` 版本、以及运行单测的测试 JDK**：
   * 开发机与 CI 节点的宿主 `JAVA_HOME` 统一使用高版本 LTS（JDK 21 或 JDK 25），所有仓库根目录**必须提交**构建包装器（`mvnw` / `gradlew`）及 `.java-version`；
   * 框架插件、构建器与 JDK 必须取各自官方支持矩阵的**真实交集**（例如在宿主 JDK 21 上构建存量 JDK 8 Gradle 工程时，守护进程必须使用支持 Java 21 的 **Gradle 8.5+** 并通过 Toolchain 指定编译与测试目标为 JDK 8；在 JDK 25 上运行 Gradle 守护进程必须使用 **Gradle 9.1.0+**）；
   * OpenJDK 发行版全团队统一（推荐 **Eclipse Temurin** 或 **BellSoft Liberica JDK**），存量 JDK 8 容器基础镜像须统一升级至支持 **cgroup v2** 容器内存感知的更新版本（**`8u372+`**；`8u191`–`8u362` 仅识别 cgroup v1，在现代 K8s cgroup v2 节点上会误读宿主机物理内存导致容器被 OOMKilled）。

2. **[BLD-02]【强制】** `[全版本]` Maven 工程必须结合 `maven-toolchains-plugin` 与 `<release>` 锁定目标 API 边界；**自 JDK 23 起（含 `[JDK 25]`）`javac` 默认禁用隐式注解处理器扫描，使用 Lombok、MapStruct 或配置元数据处理器的模块必须在 `maven-compiler-plugin` 中显式声明 `annotationProcessorPaths`**（同时在 `<dependencies>` 中分别声明 `provided` 作用域的 `lombok` 与 `compile` 作用域的 `mapstruct` API；注解处理器版本必须匹配**实际运行 `javac` 的编译器 JDK 版本**而非目标低版本字节码！）。
   * **正例（`[JDK 25]` Maven 3.9.x Lombok + MapStruct 标准插件配置）**：
     ```xml
     <plugin>
       <groupId>org.apache.maven.plugins</groupId>
       <artifactId>maven-compiler-plugin</artifactId>
       <version>3.14.0</version>
       <configuration>
         <release>25</release>
         <parameters>true</parameters>
         <annotationProcessorPaths>
           <path>
             <groupId>org.projectlombok</groupId>
             <artifactId>lombok</artifactId>
             <version>1.18.42</version>
           </path>
           <path>
             <groupId>org.projectlombok</groupId>
             <artifactId>lombok-mapstruct-binding</artifactId>
             <version>0.2.0</version>
           </path>
           <path>
             <groupId>org.mapstruct</groupId>
             <artifactId>mapstruct-processor</artifactId>
             <version>1.6.3</version>
           </path>
         </annotationProcessorPaths>
       </configuration>
     </plugin>
     ```

3. **[BLD-03]【强制】** `[全版本]` Gradle 工程统一在 `build.gradle.kts` 中显式声明 `java.toolchain.languageVersion` 及独立的 `annotationProcessor` 依赖配置；使用 JDK 25 Toolchain 或用 JDK 25 运行 Gradle 时，按官方支持矩阵选 **Gradle 9.1.0+**；同时核对 Spring Boot 插件支持的 Gradle 版本。[Gradle Java 兼容矩阵](https://docs.gradle.org/current/userguide/compatibility.html#java_runtime)

### 4.3 跨版本生态矩阵与 JVM 参数基线

1. **[JVM-01]【强制】** `[全版本]` 各代际工程的框架选型与容器 JVM 启动参数必须严格对照下表执行，**严禁跨代直接复制启动脚本**（尤其注意 ZGC 参数变更及 Spring Boot 3.x / 4.x 代际生命周期）：

| 治理维度 | JDK 8 工程（存量维护） | JDK 21 LTS 工程（主力生产） | JDK 25 LTS 工程（新一代基线） |
| :--- | :--- | :--- | :--- |
| **字节码版本** | `source/target 1.8`（Major 52） | `--release 21`（Major 65） | `--release 25`（Major 69） |
| **构建器基线** | Maven 3.9.x GA；宿主 JDK 21 下用 **Gradle 8.5+** 配 Toolchain 8（原生 JDK 8 守护进程最高 Gradle 8.14.x） | Maven 3.9.x GA / Gradle 8.5+（Boot 4 需 Gradle 8.14+ 或 9.x） | Maven 3.9.x GA / **Gradle 9.1.0+** |
| **Spring Boot 代际** | 2.7.18（`javax.*`；OSS 维护已于 2023-11 结束，**严禁新建工程**） | **新建首选 4.0.x+**（Java 17+ 基线）；存量 3.2–3.5.x（注：3.5 OSS 社区维护已于 2026-06 结束，3.5.16 为末个 OSS 版本） | **4.0.x+ 首选**（存量 3.5 需支持 25 的后期补丁；其 Gradle 插件最高支持 8.x，与 JDK 25 Toolchain 的官方支持范围无交集，该组合使用 Maven 3.9.x） |
| **JSON 与测试栈** | Jackson 2 + JUnit 5 + Mockito 4.x | 按模块实际 Spring Boot 代际对齐：Boot 3 用 Jackson 2 + Jupiter 5（3.4+ 用 `@MockitoBean`）；**Boot 4 默认用 Jackson 3（`tools.jackson.*` 核心 + `com.fasterxml.jackson.annotation.*`）+ Jupiter 6 + `@MockitoBean`** | 按实际选用的 Boot 4（或存量 Boot 3.5）BOM 对齐 |
| **Lombok 最低版本** | `1.18.20+`（若用高版本 javac 编译须随 javac 升级） | `1.18.32+`（初始支持自 1.18.30） | **`1.18.42+`**（初始支持 1.18.40，1.18.42 修复 Javadoc/AST 解析，强制显式配 Processor） |
| **低延迟 GC 参数** | `-XX:+UseG1GC` | 分代 ZGC **必须同时传两个参数**：`-XX:+UseZGC -XX:+ZGenerational`（单传 `UseZGC` 为旧非分代模式） | 非分代已移除（JEP 490），**单传 `-XX:+UseZGC` 即为分代 ZGC**（勿再传 `ZGenerational`）；所用 JDK 构建包含分代 Shenandoah 时，也可使用 `-XX:+UseShenandoahGC -XX:ShenandoahGCMode=generational`（JEP 521） |
| **容器内存与对象头** | `8u372+`（兼容 cgroup v1/v2；`8u191`–`8u362` 仅支持 cgroup v1）：`-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0` | 同左 | 同左；内存敏感型服务经压测可显式开启产品级紧凑对象头 **`-XX:+UseCompactObjectHeaders`**（JEP 519，对象头缩至 64 位） |
| **冷启动与预热加速** | 视发行版支持 | AppCDS | AOT 类加载与方法画像缓存（JEP 514 / JEP 515）：训练生成 `-XX:AOTCacheOutput=app.aot`，生产加载 `-XX:AOTCache=app.aot` |

2. **[JVM-02]【强制】** `[全版本]` 所有生产容器 JVM（JDK 8 需 `8u92+`）必须显式配置 OOM 快速退出与现场转储参数：**`-XX:+ExitOnOutOfMemoryError -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/data/dumps/`**（挂载持久化卷并做好敏感内存访问管控），严防实例 OOM 后处于假死态继续承接流量。

### 4.4 内部公共二方库（Common SDK）拆分铁律

1. **[SDK-01]【强制】** `[全版本]` 跨团队复用的内部基础二方包必须按字节码与框架代际物理拆分为纯净底座与框架装配层，严禁塞成单一胖 Jar：
   * **`xxx-common-core`（全版本纯净底座层）**：仅含纯算法、编解码工具、统一返回体与错误码契约接口，强制以 **JDK 8 Toolchain** 编译，**严禁引入 Servlet API、Lombok 运行期传递依赖或特定版本 Spring**；
   * **`xxx-spring-boot-starter`（现代框架装配层）**：以 **JDK 21** 为最低编译基线；注意 Spring Boot 3（Spring 6 / Jackson 2）与 Spring Boot 4（Spring 7 / Jackson 3 / 模块化自动配置）存在包级不兼容，跨 Boot 3/4 的 Starter 必须分模块或分主版本发行线维护并分别运行双 BOM 消费方启动测试；
   * **多版本特化增强**：通用底座包若需在 JDK 21/25 运行时自动启用高版本原语优化，须采用标准 **Multi-Release JAR（MRJAR，JEP 238，Manifest 声明 `Multi-Release: true`）** 在 `META-INF/versions/21` 或 `25` 下保持相同公开 API 签名隔离编译，并在目标三代 JVM 上实跑验收。

### 4.5 Spring Boot 3/4 与 Jackson 2/3 适配层

1. **[SDK-02]【强制】** `[全版本]` 按 Spring Boot 与 Jackson 代际隔离适配层，双栈共存时每个通道显式绑定唯一的 Mapper。
   * **公共核心与框架适配分离**。公共二方库的核心模块只依赖中立的 Codec/SPI 接口和协议模型，不直接暴露某一代 `ObjectMapper`、`JsonNode` 或 Spring MVC 类型。Boot 3/Jackson 2 与 Boot 4/Jackson 3 分别由独立 starter/adapter 模块绑定各自 BOM，启动测试必须在对应 BOM 下实跑。
   * **同一进程双栈的受控共存**。确有存量接口需要同时保留 Jackson 2 与 Jackson 3 时，必须显式命名并隔离两个 Mapper、模块注册表和消息转换器，每个端点、消息通道或缓存结构固定唯一 Mapper。禁止依赖自动装配顺序、同名 Bean 或类路径偶然选择。双栈仅作为有退出条件的过渡方案，登记边界、调用方、淘汰条件和回归样本。
   * **代际迁移验证**。从 Boot 3/Jackson 2 迁移到 Boot 4/Jackson 3，先核对 BOM、包名和 starter。Boot 4 默认使用 Jackson 3，数据绑定包从 `com.fasterxml.jackson.databind` 迁至 `tools.jackson.databind`，注解仍在 `com.fasterxml.jackson.annotation`。Jackson 2 仅在显式隔离和适配后受控共存。按 `[TST-06]` 保留跨代兼容测试，用历史真实脱敏报文验证金额、日期时间、枚举未知值、缺省字段和显式 `null`。不得用新版本同一个 Mapper 自写自读作为唯一证据。
   * **失败即显式**。适配层缺少目标代际依赖、任一通道的 Mapper 绑定不唯一或历史报文无法按契约解析时，构建或启动检查必须失败，不能静默回退到另一代 Mapper。
