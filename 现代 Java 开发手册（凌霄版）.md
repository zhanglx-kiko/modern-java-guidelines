# 现代 Java 开发手册（凌霄版）

* **文档版本**：v2.4.5（2026 LTS 基准）
* **适用范围**：JDK 8（存量维护） / JDK 21 LTS（主力生产） / JDK 25 LTS（新一代基线）
* **目标读者**：服务端研发工程师、架构师、静态代码门禁维护者、以及 **AI Coding Agent（Claude Code / Codex / Antigravity / Cursor 等）**
* **规范融合底座**：
  * 《阿里巴巴 Java 开发手册（黄山版）》—— 分级约束体例、领域后缀命名、集合/并发、错误码、工程与 MySQL 规约基座
  * 《华为 Java 语言编程规范》及安全编码实践 —— 数值溢出防御、信任边界校验、单调时钟、资源生命周期与安全编码红线
  * 《Google Java Style Guide》结构约定 + `palantir-java-format` —— 4 空格缩进 / 120 列宽 / 防阶梯式 Lambda 现代自动排版标准
  * OpenJDK 与业界权威指南 —— Stuart Marks《Local Variable Type Inference Style Guidelines》与 Brian Goetz《Data-Oriented Programming in Java》
  * 现代空安全契约 —— JSpecify 1.0（`@NullMarked` / `@Nullable`）+ Error Prone / NullAway 编译期空指针拦截体系
  * 可执行规则库 —— SonarSource Java Rules + PMD 7.x（7.16 起） + Spotless + ArchUnit

---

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

---

## 目录

* [凡例、标签约定与 AI 执行协议](#凡例标签约定与-ai-执行协议)
* [第一章 编程规约](#第一章-编程规约)
  * [1.1 命名风格](#11-命名风格)
  * [1.2 代码格式与现代语法版式](#12-代码格式与现代语法版式)
  * [1.3 常量定义与数值安全](#13-常量定义与数值安全)
  * [1.4 局部变量类型推导与未命名变量](#14-局部变量类型推导与未命名变量)
  * [1.5 面向对象与面向数据编程（OOP 与 DOP）](#15-面向对象与面向数据编程oop-与-dop)
  * [1.6 空安全契约规约（JSpecify 与 NullAway）](#16-空安全契约规约jspecify-与-nullaway)
  * [1.7 日期、时间与分布式时钟规约](#17-日期时间与分布式时钟规约)
  * [1.8 集合处理与流式计算](#18-集合处理与流式计算)
  * [1.9 并发处理与上下文传递](#19-并发处理与上下文传递)
  * [1.10 控制语句、正则与信任边界防御](#110-控制语句正则与信任边界防御)
  * [1.11 注释与文档规约](#111-注释与文档规约)
* [第二章 异常、错误码、日志与资源安全](#第二章-异常错误码日志与资源安全)
  * [2.1 异常处理规约](#21-异常处理规约)
  * [2.2 错误码与对外响应契约规约](#22-错误码与对外响应契约规约)
  * [2.3 资源生命周期、外部调用与区域设置安全](#23-资源生命周期外部调用与区域设置安全)
  * [2.4 日志规约](#24-日志规约)
* [第三章 单元测试与契约测试规约](#第三章-单元测试与契约测试规约)
* [第四章 工程结构与多版本混合治理](#第四章-工程结构与多版本混合治理)
  * [4.1 分层架构与对象模型双轨制](#41-分层架构与对象模型双轨制)
  * [4.2 构建工具链隔离规范](#42-构建工具链隔离规范)
  * [4.3 跨版本生态矩阵与 JVM 参数基线](#43-跨版本生态矩阵与-jvm-参数基线)
  * [4.4 内部公共二方库（Common SDK）拆分铁律](#44-内部公共二方库common-sdk拆分铁律)
  * [4.5 Spring Boot 3/4 与 Jackson 2/3 适配层](#45-spring-boot-34-与-jackson-23-适配层)
* [第五章 MySQL 数据库、事务与缓存规约](#第五章-mysql-数据库事务与缓存规约)
  * [5.1 建表、索引与 SQL 编写规约](#51-建表索引与-sql-编写规约)
  * [5.2 事务管理、原子核销与幂等一致性规约](#52-事务管理原子核销与幂等一致性规约)
* [第六章 安全编码规约](#第六章-安全编码规约)
* [第七章 AI 智能体协同编码专项规约](#第七章-ai-智能体协同编码专项规约)
  * [7.1 AI 编码红线与防幻觉铁律](#71-ai-编码红线与防幻觉铁律)
  * [7.2 跨代 API 演进与模型选型决策矩阵](#72-跨代-api-演进与模型选型决策矩阵)
  * [7.3 现代 Java 端到端标杆代码样板](#73-现代-java-端到端标杆代码样板)
  * [7.4 智能体交付自检门禁与 AGENTS.md 挂载模板](#74-智能体交付自检门禁与-agentsmd-挂载模板)
  * [7.5 AI 反模式黑名单、量化护栏、生成前决策表与交付模板](#75-ai-反模式黑名单量化护栏生成前决策表与交付模板)
* [附录：可执行规则字典与自动化门禁映射表](#附录可执行规则字典与自动化门禁映射表)
  * [工程接入执行标准](#工程接入执行标准)

---

## 第一章 编程规约

### 1.1 命名风格

1. **[NAM-01]【强制】** `[全版本]` 代码中的标识符严禁使用拼音与英文混合的方式，更不允许直接使用中文命名（国际通用专有名词如 `alipay`、`renminbi`、`shanghai` 除外）；标识符严禁以单下划线 `_` 或美元符号 `$` 开始或结束（**`[JDK 25]` 中作为未命名变量/模式占位符的独立单下划线 `_`，以及数字字面量和全大写常量词间的合法下划线除外**）。
   * **正例**：`shanghaiTimeZone`、`alipayClient`、`catch (NumberFormatException _)`（仅限 `[JDK 25]`）。
   * **反例**：`_userId`、`getPingfenByName()`、`int $total`、`order_status`。

2. **[NAM-02]【强制】** `[全版本]` 类名使用 `UpperCamelCase` 风格，领域与分层模型后缀遵循阿里规约保持全大写或固定缩写统一（`DO` / `DTO` / `VO` / `BO` / `PO` / `Cmd` / `Qry` / `Event` / `Assembler`，此处明确以阿里规约为准，偏离 Google Style 的驼峰缩写）；方法名、参数名、成员变量、局部变量统一使用 `lowerCamelCase`；全局不可变常量（`static final`）全部大写，单词间用单下划线分隔，力求语义完整自解释。
   * **正例**：`OrderCreateCmd`、`UserAccountVO`、`MAX_RETRY_ATTEMPTS`、`DEFAULT_CONNECT_TIMEOUT_MS`。
   * **反例**：`orderCreateCMD`、`UserAccountVo`、`maxRetryAttempts`（用于 `static final` 不可变常量时）。

3. **[NAM-03]【强制】** `[全版本]` **布尔类型的成员变量、局部变量、DTO/DO 属性及 `record` 组件统一禁止添加 `is` 前缀**，防止 Jackson、Fastjson2、Spring、MyBatis、MapStruct 等序列化与映射框架出现属性名推导错乱（数据库 `is_xxx` 列的显式映射规则见 `[SQL-01]`）。
   * **说明**：在 `record UserState(boolean active) {}` 中，编译器生成的访问器为 `active()`；若定义为 `boolean isActive`，访问器将变为 `isActive()`，导致不同框架分别解析出 `active` 与 `isActive` 造成字段丢失。布尔返回值的业务判断方法正常使用 `isXxx()`、`hasXxx()`、`canXxx()`、`shouldXxx()`。
   * **已发布兼容边界**：本规则不要求破坏已经发布的 JavaBean getter、序列化字段或外部协议字段。存量外部契约若必须保留旧名，应在适配层使用显式序列化/映射注解或兼容别名，并按 `[DOP-09]` 写清旧名到内部属性的映射边界。内部新建或内部可控类型仍按本规则命名。

4. **[NAM-04]【强制】** `[全版本]` 自研工程包名统一使用小写字母，点分隔符之间有且仅有一个自然语义的英语单词，业务领域包名统一采用**单数形式**（如 `com.lingxiao.order.domain`，标准技术约定包如 `annotations` / `constants` 除外；工具类名若有复数含义可使用复数，如 `OrderUtils`）；抽象类命名以 `Abstract` 或 `Base` 开头，异常类命名以 `Exception` 结尾，测试类以被测类名加 `Test`（单测）或 `IT` / `IntegrationTest`（集成测试）结尾。

5. **[NAM-05]【推荐】** `[全版本]` 集合与映射变量命名应直接体现**业务领域语义与键值关系**，严禁使用 `list`、`map`、`data`、`res`、`obj`、`temp`、`val1` 等无意义技术容器名。
   * **正例**：`paidOrders`、`stockBySkuId`、`expiredCouponIds`。
   * **反例**：`orderList1`、`resultMap`、`retData`。

### 1.2 代码格式与现代语法版式

1. **[FMT-01]【强制】** `[全版本]` 版式采用锁定版本的 **`palantir-java-format`**，使用 **`PALANTIR`** 风格。**4 个空格缩进**，严禁使用 Tab 字符；单行字符数上限为 **120 列**（不可截断的长 URL 或协议常量除外）；格式化后仍超限的可拆表达式应调整代码结构；左大括号 `{` 不单独换行（K&R 风格），非空代码块的右大括号 `}` 另起一行，空体可写为 `{}`，后续关键字和闭合符号的位置以格式化器输出为准；二元/三元运算符左右、关键字（`if` / `for` / `while` / `switch` / `catch`）与左括号 `(` 之间、逗号 `,` 之后保留单个空格；**括号 `()` 内侧紧贴表达式，严禁留空格**。

2. **[FMT-02]【强制】** `[全版本]` 严禁使用通配符 `import xxx.*;` 导入类（测试源码只可按项目白名单放行以下静态导入： `org.junit.jupiter.api.Assertions.*`、`org.assertj.core.api.Assertions.*`、`org.mockito.Mockito.*`），且严禁残留未使用的 `import`；**`[JDK 25]` 企业生产代码同样严禁使用模块级通配导入 `import module ...;`（JEP 511）**，确保脱离 IDE 在纯文本 Diff 审查或 AI 上下文切片时仍能精确识别每一个类型的完整归属包。

3. **[FMT-03]【推荐】** `[JDK 21+]` 超过 2 行的 SQL、JSON、HTML、XML、脚本或复杂正则表达式统一使用**文本块（Text Blocks `"""`）**，禁止使用 `+ "\n" +` 字符串拼接；结束分隔符 `"""` 必须独立成行，利用编译器自动剥离公共前导空白（Incidental White Space）的机制对齐缩进。
   * **正例（租户和买家参数均取自已验证的身份上下文）**：
     ```java
     private static final String FIND_PAID_ORDERS_SQL = """
         SELECT id, order_no, pay_amount, gmt_create
         FROM t_trade_order
         WHERE tenant_id = :tenantId
           AND buyer_id = :buyerId
           AND delete_token = 0
           AND order_status = 'PAID'
         ORDER BY id DESC
         """;
     ```

4. **[FMT-04]【推荐】** `[JDK 21+]` `record` 声明或长方法链（`Stream`、`CompletableFuture`）超过 120 列时的断行排版统一以 `[FMT-01]` `palantir-java-format` 自动格式化输出为准，**严禁手工强行断行对抗格式化器输出**（否则 `spotless:check` 将阻断构建）。
   * **正例**：
     ```java
     /** 订单创建时记录的事件标识、交易金额及发生时间。 */
     public record TradeOrderCreatedEvent(
             String eventId, Long orderId, Long buyerId, BigDecimal payAmount, Instant occurredAt) {}
     ```

5. **[FMT-05]【推荐】** `[全版本]` 超过 5 位十进制数字或十六进制掩码的字面常量，推荐使用数字下划线分隔符增强可读性（如 `1_000_000L`、`0xFF00_FF00`），避免多写或少写 `0`。

### 1.3 常量定义与数值安全

1. **[NUM-01]【强制】** `[全版本]` 严禁任何魔法值（未经定义的字面常量）直接出现在业务代码中，具备枚举语义的状态码、错误码、类型码必须定义为 `enum` 而非零散 `int` / `String` 字面量；`long` 或 `Long` 赋值时数值后必须使用**大写 `L`**，严禁使用小写 `l`（极易与数字 `1` 混淆）。

2. **[NUM-02]【强制】** `[全版本]` 浮点数之间严禁使用 `==` 判断相等；涉及金额、费率、税率、清结算等精确计算场景**严禁在任何环节经过 `float` 或 `double`**。精确金额应从协议约定的十进制字符串或整数最小货币单位（如“分”）进入领域层，并严守以下四条 `BigDecimal` 铁律：
   1. **构造铁律**：十进制文本使用 `new BigDecimal(amountText)`，整数最小单位分转元使用 `BigDecimal.valueOf(cents, 2)`；**严禁调用 `new BigDecimal(double)`**（Sonar `java:S2111`），也严禁先用 `double` 运算再调 `BigDecimal.valueOf(double)`；
   2. **比较铁律**：比较数值相等必须使用 `a.compareTo(b) == 0`，**严禁使用 `equals()`**（`equals` 同时比对标度 `scale`，`1.0` 与 `1.00` 返回 `false`）；
   3. **除法与舍入铁律**：调用 `divide` **必须显式指定标度 `scale` 与舍入模式 `RoundingMode`**，严禁调用无舍入参数的 `a.divide(b)`（遇非终止无限循环小数时直接抛出 `ArithmeticException`）；**有效标度与舍入模式（如 `HALF_UP`、`HALF_EVEN`、`DOWN`）必须取自币种/清算协议定义或业务常量，需求未明确时按 `[AGT-03]` 询问确认，严禁 AI 私自硬编码默认舍入模式**；
   4. **序列化铁律**：转为字符串传输、入库或拼接验签原文时，**必须调用 `toPlainString()`**，严禁调用 `toString()`——当标度为负（如 `new BigDecimal("100").stripTrailingZeros().toString()` 实测输出 `"1E+2"`）或调整指数小于 `-6`（如 `"0.0000001"` 输出 `"1E-7"`）时，`toString()` 会输出科学计数法引发下游解析崩溃。
   * **反例**：
     ```java
     BigDecimal badInit = new BigDecimal(0.1); // 实际值为 0.100000000000000005551115...
     BigDecimal badDiv = new BigDecimal("10.00").divide(BigDecimal.valueOf(3)); // 非终止小数直接抛 ArithmeticException
     ```
   * **正例**：
     ```java
     BigDecimal totalAmount = BigDecimal.valueOf(1000L, 2); // 1000 分 -> 10.00 元
     BigDecimal unitShare = totalAmount.divide(BigDecimal.valueOf(3), 2, RoundingMode.DOWN);
     String wireAmount = unitShare.toPlainString();
     ```

3. **[NUM-03]【强制】** `[全版本]` 所有包装类对象（`Integer`、`Long`、`Boolean` 等）之间的值比较**必须使用 `equals` 或 `Objects.equals(a, b)`**，严禁使用 `==`（即使数值落在 `-128` 至 `127` 缓存区间内也严禁依赖）。**同时必须保证比较两侧与集合查找键的包装类型完全一致**：`Objects.equals(1L, 1)` 返回 `false`，对键类型为 `Long` 的映射调用 `get(intOrderId)` 时，`int` 会装箱为 `Integer`。`HashMap` 通常查不到对应的 `Long` 键并返回 `null`，使用自然排序的非空 `TreeMap` 则可能抛出 `ClassCastException`。跨层传递的主键 ID 统一固定为 `Long`。

4. **[NUM-04]【强制】** `[全版本]` **防范自动拆箱 `NullPointerException` 与三目运算符隐式拆箱陷阱**：
   * 数据库聚合查询结果、RPC 返回值或 Map 取值若可能为 `null`，严禁直接赋值给基本数据类型（`int` / `long` / `boolean`）；
   * 在三目运算符 `condition ? expr1 : expr2` 中，若一侧为基本类型（或字面量 `0`），另一侧为可能为 `null` 的包装类型，编译器会自动对包装类插桩调用 `xxxValue()` 拆箱，命中空分支立即触发 `NullPointerException`！两侧类型必须显式对齐。
   * **反例**：
     ```java
     Integer cachedCount = null;
     // 当 useDefault 为 false 时，执行 cachedCount.intValue() 直接抛 NullPointerException！
     Integer finalCount = useDefault ? 0 : cachedCount;
     ```
   * **正例**：
     ```java
     Integer cachedCount = null;
     Integer finalCount = useDefault ? Integer.valueOf(0) : cachedCount;
     ```

5. **[NUM-05]【强制】** `[全版本]`（数值溢出安全红线）涉及外部入参参与的分页偏移量、文件字节数、库存扣减、金额分值换算、过期毫秒数计算时，必须防范有符号整数溢出；高风险算术运算**必须使用 `Math.addExact()`、`Math.subtractExact()`、`Math.multiplyExact()`、`Math.toIntExact()`**，使溢出立即抛出 `ArithmeticException` 而非静默回绕为负数造成越权或资损。
   * **反例**：
     ```java
     // 当 ttlSeconds 为 int 且传入 3_000_000 时，乘法先按 32 位 int 溢出为负数，再拓宽为 long
     long expireAtMillis = clock.millis() + ttlSeconds * 1000;
     ```
   * **正例**：
     ```java
     long expireAtMillis = Math.addExact(clock.millis(), Math.multiplyExact((long) ttlSeconds, 1000L));
     ```

6. **[NUM-06]【推荐】** `[JDK 21+]` 将数值限制在上下界 `[min, max]` 区间内时，统一使用标准库 **`Math.clamp(value, min, max)`**，替代易写反边界参数的嵌套写法 `Math.max(min, Math.min(max, value))`（Sonar `java:S6885`、`java:S6913`）。

7. **[NUM-07]【强制】** `[全版本]` **金额按比例分摊（优惠券、满减、运费拆分至订单明细）必须同时满足“总额守恒 `Σ分摊额 == 总额`”与“逐行不越界 `0 <= 分摊额 <= 该行可抵扣上限`”**：
   * 严禁对每项独立四舍五入（产生总额不等对账差），**也严禁无脑将全部尾差一次性倒挤给固定末项或单一最大项**（当明细行多且末项极便宜时，实测会出现 `0.01` 元商品分到 `0.03` 元优惠导致行实付变为负数的严重错账！）；
   * 最大余额法先按约定权重计算各行份额，向下取整至最小货币单位，再按截断余数从大到小分配尾差，同余数按约定的稳定明细顺序。优惠抵扣以各行上限为权重时，要求总额不超过上限之和，且总额和各行上限均能以协议标度精确表示。若协议另定权重，还须按协议处理各行上限。逆向部分退款必须按落库的正向分摊明细原路回退，严禁重算比例。
   * **正例（按可抵扣上限分摊优惠）**：
     ```java
     /** 按可抵扣上限分摊优惠。调用方提供顺序稳定的明细；返回相同顺序的只读列表，同余数优先分给较早的明细。 */
     public static List<BigDecimal> allocateDiscount(BigDecimal total, List<BigDecimal> lineCaps, int scale) {
         if (scale < 0 || total.signum() < 0) {
             throw new IllegalArgumentException("scale and total must be non-negative");
         }
         BigDecimal normalizedTotal = total.setScale(scale, RoundingMode.UNNECESSARY);
         List<BigDecimal> caps = new ArrayList<>(lineCaps.size());
         BigDecimal capSum = BigDecimal.ZERO;
         for (BigDecimal lineCap : lineCaps) {
             Objects.requireNonNull(lineCap, "line cap must not be null");
             if (lineCap.signum() < 0) {
                 throw new IllegalArgumentException("line cap must be non-negative");
             }
             BigDecimal cap = lineCap.setScale(scale, RoundingMode.UNNECESSARY);
             caps.add(cap);
             capSum = capSum.add(cap);
         }
         if (caps.isEmpty() || normalizedTotal.compareTo(capSum) > 0) {
             throw new IllegalArgumentException("nonempty line caps must cover the total");
         }
         if (normalizedTotal.signum() == 0) {
             return Collections.nCopies(caps.size(), normalizedTotal);
         }

         List<BigDecimal> shares = new ArrayList<>(caps.size());
         List<BigDecimal> remainders = new ArrayList<>(caps.size());
         List<Integer> remainderOrder = new ArrayList<>(caps.size());
         BigDecimal allocated = BigDecimal.ZERO;
         for (BigDecimal cap : caps) {
             int lineIndex = shares.size();
             BigDecimal numerator = normalizedTotal.multiply(cap);
             BigDecimal share = numerator.divide(capSum, scale, RoundingMode.DOWN);
             BigDecimal remainder = numerator.subtract(share.multiply(capSum));
             shares.add(share);
             remainders.add(remainder);
             if (remainder.signum() > 0) {
                 remainderOrder.add(lineIndex);
             }
             allocated = allocated.add(share);
         }
         remainderOrder.sort((left, right) -> remainders.get(right).compareTo(remainders.get(left)));
         int remainingUnits =
                 normalizedTotal.subtract(allocated).movePointRight(scale).intValueExact();
         BigDecimal unit = BigDecimal.ONE.movePointLeft(scale);
         for (int line : remainderOrder.subList(0, remainingUnits)) {
             shares.set(line, shares.get(line).add(unit));
         }
         return Collections.unmodifiableList(shares);
     }
     ```

### 1.4 局部变量类型推导与未命名变量

1. **[VAR-01]【强制】** `[JDK 21+]` 局部变量类型推导 `var` 遵循 OpenJDK《LVTI Style Guidelines》（G1 至 G7）核心精神——**“阅读代码优先于编写代码，脱离 IDE 悬浮提示也能从当前上下文清晰判读变量类型”**。本手册从严规定以下四类场景**严禁使用 `var`**：
   1. 右侧为无泛型实参的钻石操作符或空泛型静态工厂，如 `var list = new ArrayList<>();`、`var empty = List.of();`、`var map = HashMap.newHashMap(128);`（类型会静默退化为 `Object` 容器，违反 G6；必须写明类型实参如 `HashMap.<Long, User>newHashMap(128)` 或在左侧显式声明接口类型）；
   2. 右侧为整数字面量或浮点字面量，如 `var mask = 0xFF;`、`var count = 0;`（本手册从严要求显式声明基本类型，避免混淆 `byte` / `short` / `int` / `long` / `double` 宽度意图，参考 G7）；
   3. 右侧为 `null`（编译期非法）或返回类型不自解释的业务方法且变量名未体现领域类型（如 `var res = execute(req);`，参考 G1、G3）；
   4. 局部变量作用域跨度超过 20 行（参考 G2），或包含跨复杂分支的多次重赋值。
   * **正例**（右侧构造器、带泛型实参的静态工厂或 `try-with-resources` 类型一目了然时，用 `var` 消除冗余噪声，Sonar `java:S6212`）：
     ```java
     var userCache = HashMap.<Long, UserProfile>newHashMap(128);
     try (var reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
         String headerLine = reader.readLine();
         if (headerLine == null) {
             throw new IllegalArgumentException("CSV header line missing");
         }
         return parseHeader(headerLine);
     }
     ```

2. **[VAR-02]【推荐】** `[JDK 25]` 明确不使用的 `catch` 异常参数、Lambda 参数、增强 `for` 循环元素、`try-with-resources` 作用域句柄或 `record` 解构组件，统一使用**未命名变量/模式 `_`** 占位（JEP 456，JDK 22 转正，本手册 LTS 矩阵下仅 `[JDK 25]` 启用；未使用异常参数对应 Sonar `java:S7467`），禁止再使用 `ignored`、`unused`、`e2` 等人工约定名。
   * **跨版本编译红线**：单下划线 `_` 在 JDK 8 中作普通变量名产生警告、**作 Lambda 形参直接编译报错**；**在 JDK 9 至 JDK 21 中属于保留关键字，任何位置用作标识符均直接编译失败**！因此在 **`[JDK 8]`、`[JDK 21]` 及跨 21/25 公共 SDK 中严禁出现占位符 `_`**。
   * **正例（仅限 `[JDK 25]`）**：
     ```java
     // 1. 未使用的 Lambda 参数
     orderMap.forEach((orderId, _) -> auditLoadedOrder(orderId));

     // 2. try-with-resources 中无需引用句柄的作用域许可令牌
     try (var _ = rateLimiter.acquireScope()) {
         dispatchPaymentInstruction(cmd);
     }
     ```

### 1.5 面向对象与面向数据编程（OOP 与 DOP）

1. **[DOP-01]【强制】** `[全版本]` 所有覆写父类或实现接口的方法必须添加 `@Override` 注解；对外暴露的 HTTP / RPC / MQ 接口契约**严禁使用 `Map<String, Object>`、`JSONObject`、`ResponseEntity<?>` 或 `Object` 万能容器替代强类型模型类**；废弃方法或类必须标注 `@Deprecated`（`[JDK 21+]` 须写明 `@Deprecated(since = "...", forRemoval = ...)`）并在 Javadoc 中通过 `@see` 指明精确替代 API。

2. **[DOP-02]【推荐】** `[JDK 21+]` 纯数据载体全面践行 Brian Goetz《Data-Oriented Programming in Java》四项原则：
   1. **建模数据、全部数据、且仅建模数据（Model the data, the whole data, and nothing but the data）**；
   2. **数据不可变（Data is immutable）**；
   3. **在边界处校验（Validate at the boundary）**；
   4. **让非法状态在类型层面不可表示（Make illegal states unrepresentable）**。
   * 对**新建且协议受控**的无状态载体（不需要 ORM 运行期代理回填或原地状态突变的 `Request`、`Response`、`Cmd`、`Qry`、`DTO`、`VO`、`DomainEvent` 及值对象如 `Money`），默认声明为 `record`（存量已发布契约的兼容性前置条件见 `[DOP-09]` 与 `[TST-06]`）。
   * **Lombok 互斥铁律**：**严禁在 `record` 上叠加 `@Data`、`@Value`、`@Setter`、`@NoArgsConstructor`、`@AllArgsConstructor`**；组件 ≤ 5 个的 `record` 直接使用规范构造器或具名静态工厂，仅当组件 > 5 个时允许谨慎添加 `@Builder`。

3. **[DOP-03]【强制】** `[JDK 21+]` `record` 仅提供组件引用的**浅不可变（Shallowly Immutable）**。若 `record` 组件包含 `List`、`Set`、`Map`，必须在紧凑构造器（Compact Constructor）中执行防御性不可变拷贝（`List.copyOf` / `Set.copyOf` / `Map.copyOf`，且其元素自身也应为不可变类型）与业务不变量校验；**严禁在 `record` 组件中使用原始数组 `T[]` 或 `byte[]`**（数组默认按对象身份判等。两个内容相同的不同数组会让自动生成的 `record.equals` 返回 `false`）。
   * **金额值对象的固定标度**。`record`（如 `Money`）中的 `BigDecimal` 组件参与值相等判定时，应在紧凑构造器中按币种标度执行 `amount = amount.setScale(currencyScale, RoundingMode.UNNECESSARY)`。它检查数值能否无舍入地表示，例如标度为 2 时 `1.230` 可精确转成 `1.23`，`1.231` 会抛出 `ArithmeticException`。协议若限制原文的小数位数，须在归一化前校验原文。严禁私自用 `HALF_UP` 舍入或用 `stripTrailingZeros()` 代替固定标度。后者保留数值，但可能改变 `equals` 结果、产生负标度或使 `toString()` 输出科学计数法（如 `100` 变为 `1E+2`）。
   * **正例**：
     ```java
     /** 单次批量审批的申请编号与说明，申请编号按提交顺序冻结。 */
     public record BatchApproveCmd(String approvalRemark, List<Long> applyIds) {
         private static final int MAX_BATCH_SIZE = 200;

         public BatchApproveCmd {
             Objects.requireNonNull(approvalRemark, "approvalRemark must not be null");
             if (applyIds == null || applyIds.isEmpty() || applyIds.size() > MAX_BATCH_SIZE) {
                 throw new IllegalArgumentException("applyIds size must be in [1, 200]");
             }
             applyIds = List.copyOf(applyIds); // 同时校验内部无 null 元素并冻结集合
         }
     }
     ```

4. **[DOP-04]【推荐】** `[JDK 21+]` 当**同一可部署单元内部**的业务返回值或领域动作存在固定且封闭的几种结构化形态时（如支付裁决、风控审核、优惠券核销结果），优先使用 **`sealed interface` 搭配 `record` 子类型**建模代数数据类型（ADT），并在消费侧使用**不带 `default` 分支的 `switch` 表达式 + Record Pattern 解构**（Sonar `java:S6878`），交由编译器强制执行分支穷尽性（Exhaustiveness）检查。
   * **跨单元演进边界**：“不写 `default`”**仅限于与消费侧同库同版本编译部署的内部 `sealed` / `enum` 类型**！若被匹配类型来自独立发版的外部二方包或远程协议，提供方新增子类型后未重编的旧消费方会在运行期抛出 `MatchException`——跨单元契约必须按 `[DOP-09]` 在防腐层显式保留 `default` 兜底映射；此外若待匹配引用可空，须显式处理 `null`。
   * **正例（100% 兼容 `[JDK 21+]`）**：
     ```java
     import java.math.BigDecimal;
     import java.math.RoundingMode;
     import java.util.Objects;

     /** 退款裁决结果格式化器。 */
     public final class RefundDecisionFormatter {
         /** 退款驳回原因枚举。 */
         public enum RefundRejectReason {
             /** 申请退款金额超过剩余可退金额。 */
             INSUFFICIENT_REFUNDABLE_AMOUNT("A7201", "可退金额不足"),
             /** 订单已超过售后退货有效期限。 */
             WINDOW_EXPIRED("A7202", "已超过售后退货有效期限");

             private final String code;
             private final String tip;

             RefundRejectReason(String code, String tip) {
                 this.code = code;
                 this.tip = tip;
             }

             public String code() {
                 return code;
             }

             public String tip() {
                 return tip;
             }
         }

         /** 退款裁决可能通过、驳回，或进入人工审核。 */
         public sealed interface RefundDecision
                 permits RefundDecision.Approved, RefundDecision.Rejected, RefundDecision.ManualReview {
             /** 退款已通过，金额与退款单号一并返回。 */
             record Approved(String refundNo, BigDecimal amount) implements RefundDecision {
                 public Approved {
                     Objects.requireNonNull(refundNo);
                     Objects.requireNonNull(amount);
                     amount = amount.setScale(2, RoundingMode.UNNECESSARY);
                 }
             }

             /** 退款被驳回，原因用于选择对外错误码。 */
             record Rejected(RefundRejectReason reason) implements RefundDecision {
                 public Rejected {
                     Objects.requireNonNull(reason);
                 }
             }

             /** 退款已转人工审核，以工单号跟踪。 */
             record ManualReview(String ticketId) implements RefundDecision {
                 public ManualReview {
                     Objects.requireNonNull(ticketId);
                 }
             }
         }

         public String formatDecision(RefundDecision decision) {
             Objects.requireNonNull(decision, "decision must not be null");
             return switch (decision) {
                 case RefundDecision.Approved(var no, var amt) -> "退款通过[" + no + "]，金额：" + amt.toPlainString();
                 case RefundDecision.Rejected(var reason) -> "退款驳回[" + reason.code() + "]：" + reason.tip();
                 case RefundDecision.ManualReview(var ticketId) -> "转人工审核，工单号：" + ticketId;
             };
         }
     }
     ```

5. **[DOP-05]【强制】** `[JDK 21+]` 类型检查后紧跟同类型强转的代码，必须重构为 `instanceof` 类型模式匹配（Sonar `java:S6201`）。
   * **反例**：
     ```java
     if (payload instanceof TextMessage) {
         TextMessage msg = (TextMessage) payload;
         return msg.getText();
     }
     ```
   * **正例**：
     ```java
     if (payload instanceof TextMessage msg) {
         return msg.getText();
     }
     ```

6. **[DOP-06]【推荐】** `[JDK 25]` 子类构造器在委托调用 `super(...)` 或 `this(...)` 之前需要校验入参、规范化参数或初始化本类自有字段时，直接在构造器前导块（Prologue）编写逻辑（**灵活构造器体，JEP 513**），无需再绕写 `private static` 校验辅助方法。
   * **早期构造上下文安全边界**：在 `super(...)` 之前的前导块中，允许调用入参对象的方法及写入正在构造的本类未初始化字段，但编译期**严禁读取正在构造的当前实例（`this`）、读取本类/父类实例字段或调用当前实例的方法**；同时 `[全版本]` 严禁在任何父类构造器中调用可被子类覆写的非 `final` 方法。
   * **正例（`[JDK 25]`）**：
     ```java
     /** 企业租户持有去除首尾空白并统一为大写的信用代码。 */
     public class EnterpriseTenant extends BaseTenant {
         private final String creditCode;

         public EnterpriseTenant(Long tenantId, String rawCreditCode) {
             if (rawCreditCode == null || rawCreditCode.isBlank()) {
                 throw new IllegalArgumentException("Unified social credit code required");
             }
             this.creditCode = rawCreditCode.strip().toUpperCase(Locale.ROOT);
             super(tenantId); // JEP 513：入参校验与本类字段赋值完成后再调用父类构造器
         }
     }
     ```

7. **[DOP-07]【强制】** `[JDK 25]` 企业级服务端工程与二方包**严禁使用无外层 `class` 声明的紧凑源文件及实例 `void main()` 方法（JEP 512）**；该特性仅允许在本地运维单文件脚本或原型演示中使用。

8. **[DOP-08]【推荐】** `[全版本]` 领域 `Repository` 端口、基础设施防腐层的外部网关、跨进程 RPC Facade，以及已有两种或更多实现且需要统一调用的扩展点，推荐用 `interface` 表达契约。只有单一实现的应用编排类或内部组件，推荐直接使用具体类，避免机械生成 `IXxxService` + `XxxServiceImpl`。

9. **[DOP-09]【强制】** `[全版本]` **跨进程与持久化契约演进兼容四铁律（只增不改、对未知值宽容）**：
   * **适用边界**：本规则约束已发布的跨进程协议、持久化格式和独立发版二方包；模块内部类型、同库同版本一起编译部署的内部接口按内部重构规则处理，不得把外部契约约束扩大到内部类名或局部字段。
   * **命名映射**：确需保留外部旧字段名时，在适配层显式声明序列化名、数据库列名或映射别名，内部模型可使用符合 `[NAM-03]` 的名称。是否采用过渡期双写或别名，须按调用方迁移证据和支持期限决定，不能为了摘要完整而默认双写。
   1. **二方包返回值与消息体禁裸传 `enum`**（阿里黄山版核心红线）：RPC 二方包出参 DTO 及 MQ 消息体中禁止直接使用 `enum` 类型字段（提供方新增枚举值会导致未升级消费方反序列化直接报错），应传输稳定的 `String` 编码并在消费方防腐层映射为本地枚举（未知编码显式降级为 `UNKNOWN` 或按协议拒绝）；
   2. **数据库严禁存枚举 `ordinal()`**：持久化枚举必须存储显式业务编码（配合 MyBatis `TypeHandler` 或 JPA `AttributeConverter`），**严禁使用 `EnumOrdinalTypeHandler` 或 JPA 默认的 `@Enumerated(EnumType.ORDINAL)`**（调整枚举声明顺序即造成历史数据全部错位）；
   3. **已发布模型演进保护**：已上线的 HTTP / MQ / SDK 模型只允许新增可选字段，严禁删除、重命名字段或将外部仍通过 `getXxx()` 二进制调用的存量 JavaBean 擅自替换为 `record`。公开二方包中的 `record` 若确需新增可选组件，保留旧签名的重载构造器只能维持旧构造调用点的链接；新增组件仍会改变规范构造器、`getRecordComponents()` 反射结果、序列化形状及生成的 `equals` / `hashCode` / `toString` 行为。旧构造器若以 `null` 填充新组件，在 `@NullMarked` 下须将该组件标注为 `@Nullable`。JSON Mapper 保持忽略未知属性（严禁全局开启 `FAIL_ON_UNKNOWN_PROPERTIES`）；
   4. **缓存与消息禁带全限定类名**：Redis 缓存与 MQ 严禁使用 JDK 原生序列化，严禁写入 `@class` / `activateDefaultTyping` 多态类名（重构包名即引发全量反序列化雪崩且构成安全漏洞）。

10. **[DOP-10]【强制】** `[全版本]` **依赖注入与 Lombok 受控白名单规范**：
    * Spring Bean 依赖统一采用**构造器注入 + `private final` 字段**（单构造器省略 `@Autowired`），**严禁字段注入 `@Autowired private Xxx`**（Sonar `java:S6813`）与 Setter 注入；严禁用 `@Lazy` 或开启 `allow-circular-references` 掩盖循环依赖（出现循环依赖必须重构拆分职责）；
    * **Lombok 允许白名单**：`@Getter`、`@Setter`（用于可变 `DO`/`PO`，以及无 `record` 可用的存量 `[JDK 8]` DTO）、`@RequiredArgsConstructor`、`@Slf4j`、`@Builder`（仅限 > 5 组件载体）、`@ToString.Exclude`；
    * **Lombok 严禁黑名单**：**严禁使用 `@SneakyThrows`**（隐藏受检异常声明；异常在运行时仍按原类型抛出。Spring 默认遇 `RuntimeException` 或 `Error` 回滚，受检异常是否回滚取决于实际事务配置）、`@Data`（JPA 关联实体易触发双向 `hashCode/toString` 栈溢出；`[JDK 21+]` 新建 DTO 统一用 `record`）、`@Cleanup`、`val`、`@Synchronized`；**新建工程**推荐在根目录提交 `lombok.config` 将上述黑名单设为 `flagUsage = error`（存量工程须分批治理，严禁一次性全局开启破坏存量编译，`[AGT-03]`）。

### 1.6 空安全契约规约（JSpecify 与 NullAway）

1. **[NUL-01]【强制】** `[全版本]` **方法返回值类型为集合（`List` / `Set` / `Map`）或数组时，严禁返回 `null`！** 查询无结果时必须返回对应类型的空集合（`[JDK 21+]` 用 `List.of()` / `Set.of()` / `Map.of()`；`[JDK 8]` 用 `Collections.emptyList()` 等）或具体元素类型的零长数组（如 `new String[0]`），彻底免除调用方重复判空负担。

2. **[NUL-02]【推荐】** `[JDK 21+]` 新建业务模块与公共二方库统一采用 **JSpecify（`org.jspecify.annotations`）** 建立编译期空安全契约（Spring Boot 4.0 / Spring Framework 7 官方默认标准，已废弃 `org.springframework.lang.Nullable`；Spring Boot 3.2–3.5 工程亦推荐引入 `org.jspecify:jspecify:1.0.0` 对齐）：
   * 在每个业务包的 `package-info.java` 上逐包标注 **`@NullMarked`**（注：Java 包注解**不递归作用于子包**，每个子包均须独立放置 `package-info.java`）。包内适用的未标注引用类型默认非空；局部变量自身的空性由赋值和控制流推断，泛型中的未标注类型变量保留其类型实参的空性。[JSpecify 空性指南](https://jspecify.dev/docs/user-guide/#local-variables)
   * 仅在确需允许 `null` 的位置显式标注 **`@org.jspecify.annotations.Nullable`**（JSpecify 为 `TYPE_USE` 注解：`List<@Nullable String>` 表示列表非空但元素可空，`@Nullable List<String>` 表示列表引用可空）；
   * 注意 `@NullMarked` 仅为静态契约，反序列化入口、外部驱动返回值（如 `BufferedReader.readLine()`）及未受检三方库边界仍须显式转换与校验；严禁在同一工程混用多套碎片化 `@Nullable` 注解。
   * **正例（`package-info.java`）**：
     ```java
     @NullMarked
     package com.lingxiao.order.domain.model;

     import org.jspecify.annotations.NullMarked;
     ```

3. **[NUL-03]【推荐】** `[全版本]` 跨层公开查询方法返回**单个对象且结果可能缺失**时，优先返回 `Optional<T>`；**严禁将 `Optional` 用作类的成员字段、`record` 组件、方法形参或集合元素类型**；**严禁未经显式守卫（`[JDK 21+]` `isEmpty()` / `isPresent()`，`[JDK 8]` `isPresent()`）直接裸调 `optional.get()`**，优先使用 `map(...)`、`orElse(...)`、`orElseGet(...)` 或 `orElseThrow(...)`（注：无参 `orElseThrow()` 需 JDK 10+，`[JDK 8]` 必须传入异常 `Supplier`）。

4. **[NUL-04]【强制】** `[JDK 21+]` **“结果缺失或业务失败”唯一表达决策表（同一方法严禁混用多种空语义，严禁对 `Optional` 调 `.orElse(null)` 后再做 `if (x == null)` 判空）**：

| 业务场景 | 唯一合规返回契约 | ❌ 严禁写法 |
| :--- | :--- | :--- |
| 查询返回集合或数组 | 按声明返回类型返回对应不可变空容器（`List.of()` / `Set.of()` / `Map.of()`，或具体类型的零长数组如 `new String[0]`） | 返回 `null` 或 `Optional<List<T>>` |
| 跨层公开单值查询，业务上允许不存在 | `Optional<T>` | 返回裸 `null`；调 `.orElse(null)` 退回空指针语义 |
| 包内私有辅助方法、内部缓存探测或可选配置字段 | `@Nullable T` | 强套 `Optional` 参数或字段增加包装开销 |
| 违反业务前置条件，且方法采用异常契约（未声明结果 ADT） | 抛出带 `A` 类错误码枚举的业务异常 | 返回 `Optional.empty()` 让上层漏判静默略过 |
| 存在多种预期内的结构化业务裁决分支 | 采用 `sealed interface` 结果代数类型时，常规前置条件拒绝返回 `Rejected`。[§7.3](#73-现代-java-端到端标杆代码样板) 中，券核销后发生订单版本冲突须抛出专用异常，整笔事务回滚后由异常处理器映射为 `A7104` | 用抛异常充当常规业务分支控制流 |

   * **NullAway 编译期门禁配置参考（Maven，`[JDK 21+]`）**：在 `maven-compiler-plugin` 的 `annotationProcessorPaths` 中加入 `error_prone_core` 与 `nullaway`；在 `<compilerArgs>` 中依次配置 `<arg>-XDcompilePolicy=simple</arg>`、`<arg>--should-stop=ifError=FLOW</arg>` 以及合并为**单一参数**的 `<arg>-Xplugin:ErrorProne -XepDisableAllChecks -Xep:NullAway:ERROR -XepOpt:NullAway:OnlyNullMarked=true -XepOpt:NullAway:JSpecifyMode=true</arg>`（切勿将 `-Xep` 拆成多个 `<arg>`；**当实际运行 `javac` 为 JDK 21 而非 JDK 22+/25 时，开启 `JSpecifyMode=true` 还必须使用支持该参数的 OpenJDK 21.0.8+ 发行版——如 Eclipse Temurin 21.0.8+，Oracle JDK 21 不适用——并追加 `<arg>-XDaddTypeAnnotationsToSymbol=true</arg>`**）；同时按实际运行 `javac` 的方式传递 `jdk.compiler` 模块 `--add-exports` / `--add-opens` 参数（进程内编译写入 `.mvn/jvm.config`，开启 `<fork>true</fork>` 或 Toolchains 派生子 `javac` 时使用 `<arg>-J--add-exports=...</arg>` 与 `<arg>-J--add-opens=...</arg>`）。

### 1.7 日期、时间与分布式时钟规约

1. **[TIM-01]【强制】** `[全版本]` 新写业务代码全面使用 **`java.time`（JSR-310）不可变线程安全时间体系**：物理时间点用 `Instant`，无时区日历日期/时间用 `LocalDate` / `LocalDateTime`，带时区时间用 `ZonedDateTime` / `OffsetDateTime`，时间跨度用 `Duration`（精确秒/纳秒）与 `Period`（年/月/日）。**严禁在新代码中声明 `java.util.Date`、`java.sql.Date`、`Calendar` 及非线程安全的 `SimpleDateFormat`**。

2. **[TIM-02]【强制】** `[全版本]` 日期格式化统一使用线程安全的 `DateTimeFormatter` 并声明为 `static final` 常量；日历年格式化**必须使用小写 `yyyy`（或严格模式 `ResolverStyle.STRICT` 下的 `uuuu`），严禁误用大写 `YYYY`（随 Locale 周规则变化的周历年 Week-based Year，跨年周的周历年可能与日历年相差 1 年，Sonar `java:S3986`）**；24 小时制使用大写 `HH`，严禁误用 12 小时制小写 `hh`；月份和星期文本须显式指定协议要求的区域。使用完整英文名称时可用 `DateTimeFormatter.ofPattern("MMMM EEEE", Locale.ENGLISH)`，不能依赖 `Locale.ROOT` 提供完整英语词形。
   * **正例**：`DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")`
   * **反例**：`DateTimeFormatter.ofPattern("YYYY-MM-dd hh:mm:ss")`

3. **[TIM-03]【强制】** `[全版本]` 跨时区系统、前后端接口或微服务间报文传输物理时间点，统一采用 **UTC 毫秒时间戳（`Instant.toEpochMilli()`）** 或带明确偏移量的 **ISO-8601 字符串（如 `2026-12-02T08:00:00Z`）**；执行 `Instant` 与 `LocalDateTime` 互转或配置数据库连接时必须显式锁定业务时区（如 `ZoneId.of("Asia/Shanghai")` 及 JDBC 显式时区参数），**严禁调用 `ZoneId.systemDefault()` 依赖容器宿主机操作系统默认时区**。

4. **[TIM-04]【强制】** `[全版本]`（单调时钟红线）业务代码获取当前墙上时间统一通过注入的 `clock.millis()` / `Instant.now(clock)`（见 `[TIM-06]`，严禁 `new Date().getTime()`，`System.currentTimeMillis()` 仅限不参与业务状态裁决的底层框架埋点）；**计算操作耗时、锁等待剩余预算、重试退避间隔等相对时间差（Elapsed Time）时，必须使用单调递增时钟 `System.nanoTime()`**，严禁使用受 NTP 时钟同步回拨影响而可能倒退产生负数的墙上时钟。
   * **正例**：
     ```java
     long startNanos = System.nanoTime();
     try {
         return gatewayClient.invoke(request);
     } finally {
         long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
         log.debug("Gateway invoked, elapsedMs={}", elapsedMs);
     }
     ```

5. **[TIM-05]【强制】** `[全版本]` 推算“一年后”、“月末最后一天”或校验闰年日期时，严禁硬编码 `365` 天或 `30 * 86400_000L` 毫秒算术加法（忽略闰年 366 天与大小月会导致账期错位）；必须使用 `LocalDate.plusYears(1)`、`plusMonths(1)`、`TemporalAdjusters.lastDayOfMonth()` 或 `Year.isLeap(year)`。

6. **[TIM-06]【强制】** `[全版本]` **多节点高并发环境下的线程安全 `Clock` 注入与防时钟偏斜红线**：
   1. **强制注入 `java.time.Clock`**：各目标版本 JDK 规范均要求所有 `Clock` 实现保证线程安全（JDK 内置 `Clock.system` / `fixed` 等实现均为不可变且线程安全）。Spring 工程统一声明全局单例 `Clock` Bean（如 `Clock.system(ZoneId.of("Asia/Shanghai"))`），应用与领域组件获取当前时间**必须通过构造器注入的 `clock` 调用 `Instant.now(clock)`、`LocalDate.now(clock)`、`LocalDateTime.now(clock)`**；**严禁在业务代码中调用无参 `LocalDate.now()` / `LocalDateTime.now()` / `ZonedDateTime.now()`**（其内部隐式调用 `ZoneId.systemDefault()`，既造成多节点容器时区不一致事故，又导致单测无法用 `Clock.fixed(...)` 精确覆盖跨年/零点过期边界）；
   2. **防范多节点时钟偏斜（Clock Skew）**：分布式多实例部署下不同物理节点的本地墙上时钟存在毫秒至秒级漂移，**严禁将应用节点本地生成的毫秒时间戳作为跨节点并发状态覆盖顺序、软删除唯一键或最终写库有效期核销的裁决依据**。本地 `Clock` 可用于展示或预判。并发状态演进按数据库前置状态、乐观锁版本号或单调序列裁决；核销有效期在写库时用权威数据库时间判定（见 `[TXN-04]`）。
   * **正例**：
     ```java
     /** 使用注入的时钟判断优惠券的展示状态。 */
     public final class CouponExpiryPolicy {
         private final Clock clock;

         public CouponExpiryPolicy(Clock clock) {
             this.clock = Objects.requireNonNull(clock);
         }

         /** 查询展示使用应用时钟；最终核销有效期由数据库裁决。 */
         public boolean isExpiredForPreview(Instant validUntil) {
             return !Instant.now(clock).isBefore(validUntil);
         }
     }
     ```

### 1.8 集合处理与流式计算

1. **[COL-01]【强制】** `[全版本]` 只要覆写 `equals` 就必须同时覆写 `hashCode`；存入 `Set` 的元素及作为 `Map` Key 的对象**必须具备不可变哈希特征**——严禁将运行期还会修改参与 `equals/hashCode` 计算字段的可变对象放入 `HashSet` 或用作 `HashMap` 的 Key，否则字段修改后哈希槽位漂移会导致元素无法检索并引发内存泄漏。

2. **[COL-02]【强制】** `[全版本]` 判断集合是否为空统一使用 `collection.isEmpty()`，禁止使用 `collection.size() == 0`。使用 `Collectors.toMap()` 转换流为 `Map` 时必须明确业务键唯一性与空值契约：
   1. **重复 Key 策略**：若 Value 非空且重复键代表上游脏数据，使用双参 `toMap(k, v)` 快速失败报错；若业务允许合并覆盖，必须显式定义确定性合并函数（如按版本号取最新值，严禁对无序流盲目写 `(v1, v2) -> v2` 造成随机覆盖）；
   2. **Value 为 `null` 陷阱**：`Collectors.toMap(...)` 的标准重载要求值映射函数返回非空。若业务允许空值，使用支持空值的 `Map`，同时执行已约定的重复键策略：重复键非法时用顺序循环，先用 `containsKey` 检查再 `put`（旧值为 `null` 也能检出）；仅当约定按输入顺序保留末值时，才可在有序流上使用 `stream.collect(LinkedHashMap::new, (m, e) -> m.put(e.key(), e.val()), Map::putAll)`。

3. **[COL-03]【强制】** `[全版本]` **严禁在 `foreach` 循环里直接对集合调用 `remove` / `add`**：多数情况下会抛出 `ConcurrentModificationException`；**而在 `ArrayList` 中删除倒数第二个元素时实测不会抛异常，但会导致最后一个元素被静默跳过漏处理**（比崩溃更隐蔽危险）！按条件删除元素必须使用 `collection.removeIf(predicate)` 或显式 `Iterator.remove()`。

4. **[COL-04]【强制】** `[全版本]` **警惕集合视图与数组转换三大陷阱**：
   1. **`Arrays.asList()` 陷阱**：返回与原数组共享存储的定长视图，`set` 可替换元素并写回数组。改变长度的操作（如 `add` 或删除已有元素）会抛 `UnsupportedOperationException`，`remove(Object)` 未找到目标时则可能返回 `false`；不可变列表在 `[JDK 21+]` 用 `List.of(...)`，可变列表在 `[JDK 21+]` 用 `new ArrayList<>(List.of(...))`、在 `[JDK 8]` 用 `new ArrayList<>(Arrays.asList(...))`；
   2. **`List.subList()` 陷阱**：返回原 `List` 的视图而非独立拷贝！严禁将 `subList` 强转为 `ArrayList` 或直接用于 RPC / 缓存序列化；大集合切片后长期持有 `subList` 会阻碍原大集合 GC 引发 OOM；需要独立子集时必须写为 `new ArrayList<>(list.subList(from, to))`；
   3. **集合转数组铁律**：`[JDK 21+]` 首选构造器引用 `collection.toArray(String[]::new)`，`[JDK 8]` 使用 `collection.toArray(new String[0])`，严禁调用无参 `toArray()` 强转。

5. **[COL-05]【强制】** `[版本分级]` 已知集合预期元素规模 `expectedSize` 时，预分配 `HashMap` / `HashSet` 容量的规范如下：
   * **`[JDK 8]`**：使用 `new HashMap<>((int) (expectedSize / 0.75F + 1.0F))` 或工程已引入的 Guava `Maps.newHashMapWithExpectedSize(expectedSize)`。
   * **`[JDK 21+]`**：**严禁手算 `0.75` 负载因子公式**，统一使用标准库静态工厂 **`HashMap.newHashMap(expectedSize)`**、**`LinkedHashMap.newLinkedHashMap(expectedSize)`**、**`HashSet.newHashSet(expectedSize)`**（JDK 19 引入）。

6. **[COL-06]【强制】** `[JDK 21+]` 严格区分各类不可变/不可修改集合的 `null` 契约、包含探测与泛型边界：
   * `List.of` / `Set.of` / `Map.of` / `copyOf`：**完全拒绝 `null` 元素、Key 或 Value**；且**对其调用 `contains(null)` 或 `containsKey(null)` 同样直接抛出 `NullPointerException`**（待查实参可能为 `null` 时必须前置判空）！
   * `stream.toList()`（Sonar `java:S6204`）：只读结果收集优先使用 `stream.toList()` 替代 `Collectors.toList()`；注意三点边界：① 返回不可修改列表，后续若需原地 `sort` / `add` 必须改用 `Collectors.toCollection(ArrayList::new)`；② 允许含 `null` 元素；③ 返回不变泛型 `List<T>`（若方法签名返回父类型 `List<CharSequence>`，需写 `Stream.<CharSequence>of("paid").toList()`）。

7. **[COL-07]【推荐】** `[JDK 21+]` 读取非空有序集合（`List`、`Deque`、`LinkedHashSet`、`SortedSet`）的首尾元素或逆序遍历时，优先使用 **`SequencedCollection` 接口方法（JEP 431）**：`getFirst()`、`getLast()`、`reversed()`（倒序遍历对应 Sonar `java:S6876`、`java:S6877`），避免手写易越界的 `list.get(list.size() - 1)` 或仅为只读倒序迭代而复制反转整个集合（注：空集合调 `getFirst/getLast` 会抛 `NoSuchElementException`；`reversed()` 返回逆序视图。若实现允许修改视图，修改会写回底层集合；底层集合的后续修改是否对视图可见，由实现决定）。

8. **[COL-08]【推荐】** `[JDK 25]` 在 `Stream` 管道中执行按固定批次切片（Chunking）、滑动窗口或带状态的中间折叠扫描时，统一使用标准库 **`Stream.gather(Gatherers.*)`（JEP 485）**，严禁在 `Stream.forEach` 中并发或带副作用地修改外部集合；自定义顺序聚集器优先使用 `Gatherer.ofSequential(...)`（Sonar `java:S7481`）。
   * **正例（`[JDK 25]`）**：
     ```java
     skuIds.stream().gather(Gatherers.windowFixed(200)).forEach(batch -> inventoryRpcClient.batchSync(batch));
     ```

9. **[COL-09]【强制】** `[全版本]` **在线 Web / RPC 请求处理链路中严禁使用 `collection.parallelStream()`**：其默认共享整个 JVM 唯一的 `ForkJoinPool.commonPool()`，一旦混入阻塞 I/O 或慢逻辑将直接阻塞同进程全部默认并行任务，且会导致请求安全上下文与 MDC 丢失。

### 1.9 并发处理与上下文传递

1. **[CON-01]【强制】** `[版本分级]` 线程与执行器创建双轨铁律：
   * **平台线程池（`[全版本]`）**：**严禁使用 `Executors` 创建 `FixedThreadPool`、`SingleThreadExecutor`（无界队列 `Integer.MAX_VALUE`）、`CachedThreadPool`（最大线程数 `Integer.MAX_VALUE`）或 `ScheduledThreadPool`（底层 `DelayedWorkQueue` 无界堆积导致 OOM）**；必须通过 `ThreadPoolExecutor`（或 Spring `ThreadPoolTaskExecutor`）显式指定核心/最大线程数、有界队列、明确拒绝策略及带业务域前缀的 `ThreadFactory`。
   * **虚拟线程执行器（`[JDK 21+]`）**：I/O 密集型高并发场景推荐使用 `Executors.newVirtualThreadPerTaskExecutor()`，或通过 `Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("order-vt-", 0).factory())` 创建带前缀的虚拟线程执行器（参考 Sonar `java:S6881`）。本条对 `Executors` 的受控白名单仅包括这两个方法。虚拟线程严守<strong>“三禁一限”</strong>：
     1. **严禁池化复用虚拟线程**（虚拟线程是一次性轻量任务载体，用完即弃）；
     2. **严禁用于纯 CPU 密集型长计算**（加解密、音视频转码、内存大排序仍使用定长平台线程池，防占满 Carrier 载体线程）；
     3. **严禁调用 `setDaemon(false)`、`setPriority()` 或依赖 `getThreadGroup()`**（恒为守护线程且固定 `NORM_PRIORITY`，调 `setDaemon(false)` 直接抛 `IllegalArgumentException`，Sonar `java:S6901`）；
     4. **限制下游并发度必须使用 `Semaphore` 信号量或连接池闸门**，而非塞回固定大小线程池。

2. **[CON-02]【强制】** `[版本分级]` 虚拟线程载体钉死（Carrier Thread Pinning）与锁等待链防护：
   * **`[JDK 21]`**：在虚拟线程可达的整条调用链上，**严禁在 `synchronized` 方法或代码块内执行任何阻塞 I/O 或调用 `Object.wait()`**（Sonar `java:S6906`），优先将外部 I/O 移出临界区，确需持锁等待时替换为 `ReentrantLock`；线上排查钉死使用 JFR 事件 `jdk.VirtualThreadPinned`，并确保 JDBC 驱动升级至无监视器钉死版本。
   * **`[JDK 25]`**：JVM 已解除 `synchronized` 监视器的常规载体钉死（JEP 491），无外层死锁风险的短内存临界区可正常使用 `synchronized`；但 **JNI `native` / FFM 外部函数回调 Java 阻塞及类静态初始化 `<clinit>` 等待仍会占用载体线程**，且替换锁类型不能消除锁顺序反转或连接池耗尽死锁，仍须最小化持锁范围。

3. **[CON-03]【强制】** `[全版本]` 使用显式锁 `Lock`（如 `ReentrantLock`）时，**`lock.lock()` 必须紧邻写在 `try` 块外部正上方，且 `lock()` 与 `try` 之间严禁插入任何可能抛异常的语句**；必须在 `finally` 第一行执行 `lock.unlock()`（`tryLock` 仅在返回 `true` 分支内进入 `try-finally` 解锁）。进程内多把锁并发加锁必须严格遵循全局一致的锁顺序（如按主键 ID 升序），避免锁顺序反转死锁。
   * **正例**：
     ```java
     balanceLock.lock();
     try {
         deductAccountBalance(accountId, amount);
     } finally {
         balanceLock.unlock();
     }
     ```

4. **[CON-04]【强制】** `[版本分级]` 认证安全上下文传递、防篡改与防泄漏规范：
   * **`[JDK 8]` / `[JDK 21]`**：`ThreadLocal` 必须声明为 `private static final`，由可信认证拦截器绑定并在 `finally` 块中调用 **`remove()`** 清理（存在嵌套绑定时恢复外层值）；开启虚拟线程的 `[JDK 21+]` 服务中**严禁使用 `ThreadLocal` 缓存大对象或充当对象池**。
   * **`[JDK 25]`**：单向透传的不可变请求上下文（认证主体 `VerifiedPrincipal`、租户 `TenantId`、`TraceId`）**优先采用 `ScopedValue`（JEP 506）替代 `ThreadLocal`**，并严守四条红线：
     1. **私有化身份绑定键与绑定入口**：承载认证身份的 `ScopedValue` 实例**必须声明为可信认证包内部的 `private static final`**，且**封装 `where(...).run/call` 的绑定入口方法同样严禁设为 `public`**（仅对同包可信认证 Filter/Interceptor 包级可见），向外部业务包仅暴露 `public` 只读获取方法（如 `requirePrincipal()`），彻底阻断业务代码在局部作用域伪造重绑身份！
     2. **严禁丢弃载体与严禁 `orElse(null)`**：`ScopedValue.where(KEY, val)` 返回不可变载体，必须调用 `.run(...)` 或 `.call(...)` 才生效（防丢弃对应 Sonar `java:S8432`），严禁调用已移除的预览旧方法 `runWhere` / `callWhere`；**JDK 25 正式版的 `ScopedValue.orElse(...)` 严禁传入 `null`（无论是否已绑定，传 `null` 实测 100% 立即抛出 `NullPointerException`！）**——必选身份用 `KEY.orElseThrow(...)`，可选上下文用 `KEY.isBound()` 或传入非空哨兵对象（如 `Principal.ANONYMOUS`），且严禁将 `null` 绑入 `ScopedValue`；
     3. **受检异常精细处理**：无返回值且无受检异常用 `.run(Runnable)`；单受检异常或有返回值用 `.call(CallableOp<R, X>)`；若内部同时抛出多个互不继承的受检异常（如 Jakarta `FilterChain.doFilter` 抛 `IOException` 与 `ServletException`），`X` 会被推导为 `Exception`，须在可信入口捕获并按原方法签名精准还原重抛；
     4. **跨线程池受控委托**：`ScopedValue` 不会随 `CompletableFuture` 或普通 `ExecutorService` 自动跨线程传播，确需异步委托时由可信调度包装器在父线程读取已验证主体并在工作线程入口受控重绑。
   * **正例（`[JDK 25]`，位于可信认证包 `com.lingxiao.security.auth` 内的 `AuthenticationContext.java`）**：
     ```java
     package com.lingxiao.security.auth;

     import jakarta.servlet.FilterChain;
     import jakarta.servlet.ServletException;
     import jakarta.servlet.ServletRequest;
     import jakarta.servlet.ServletResponse;
     import java.io.IOException;
     import java.util.Objects;

     /** 请求认证安全上下文（对外仅暴露只读访问，身份绑定入口包级私有）。 */
     public final class AuthenticationContext {
         private static final ScopedValue<UserPrincipal> PRINCIPAL = ScopedValue.newInstance();

         private AuthenticationContext() {}

         public static UserPrincipal requirePrincipal() {
             return PRINCIPAL.orElseThrow(() -> new IllegalStateException("No authenticated principal bound"));
         }

         public static UserPrincipal currentOrAnonymous() {
             return PRINCIPAL.orElse(UserPrincipal.ANONYMOUS); // 严禁传 null！
         }

         // 包级私有（非 public）：仅允许同包可信认证适配器/调度器调用，业务包不可见
         static <R, X extends Throwable> R callWithPrincipal(
                 UserPrincipal verifiedPrincipal, ScopedValue.CallableOp<R, X> op) throws X {
             Objects.requireNonNull(verifiedPrincipal, "verifiedPrincipal must not be null");
             return ScopedValue.where(PRINCIPAL, verifiedPrincipal).call(op);
         }

         static void doFilterWithPrincipal(
                 UserPrincipal verifiedPrincipal, ServletRequest req, ServletResponse resp, FilterChain chain)
                 throws IOException, ServletException {
             Objects.requireNonNull(verifiedPrincipal, "verifiedPrincipal must not be null");
             try {
                 ScopedValue.where(PRINCIPAL, verifiedPrincipal).call(() -> {
                     chain.doFilter(req, resp);
                     return null;
                 });
             } catch (IOException | ServletException | RuntimeException ex) {
                 throw ex;
             } catch (Exception ex) {
                 throw new ServletException(ex);
             }
         }
     }
     ```

5. **[CON-05]【强制】** `[全版本]` **`CompletableFuture` 异步编排四条铁律**：
   1. 所有 `*Async` 方法**必须显式传入业务自定义 `Executor`**，严禁缺省共用 `ForkJoinPool.commonPool()`；
   2. 每条异步链必须设超时上限：`[JDK 21+]` 用 `orTimeout` / `completeOnTimeout`，`[JDK 8]` 用 `get(timeout, unit)`；**注意 `orTimeout` 仅使外层 Future 异常完成，不会中断或停止底层正在阻塞的任务**——底层网络调用仍必须按 `[RES-03]` 独立配置连接与读取超时，且对可能已生效的远程写操作严禁因等待超时就盲目换新流水号二次扣款；
   3. 未配置超时的 Future 严禁裸调 `get()` / `join()`；
   4. 每条异步链必须通过 `exceptionally` / `handle` / `whenComplete` 显式收口异常，`join()` 捕获的 `CompletionException` 须解包 `getCause()` 转译。

6. **[CON-06]【推荐】** `[全版本]` 高并发写多读少的**近似指标统计**（如监控计数、QPS 采样）优先使用 `LongAdder` 替代 `AtomicLong`；但**注意 `LongAdder.sum()` 不是原子快照，严禁将其用于余额扣减、库存防超卖或硬配额准入裁决**（硬额度控制必须使用 CAS、`Semaphore` 或数据库条件更新）。

7. **[CON-07]【强制】** `[全版本]` **生产编译、测试及线上运行环境严禁添加 `--enable-preview` 开启任何预览特性，同时严禁依赖或启用 `--add-modules jdk.incubator.*` 孵化模块**（如已撤回的 `STR."..."` 字符串模板，以及 JDK 25 中仍处预览态的 `StructuredTaskScope` JEP 505、`StableValue` JEP 502、基本类型模式匹配 JEP 507 均严禁带入生产主干）。

8. **[CON-08]【强制】** `[全版本]` **分布式锁类型、持有连接与数据库事务顺序必须按实际实现区分**：
   * **Redis 锁**：对需要包住本地事务的 Redis/Redisson 锁，先在事务外使用带等待上限的 `tryLock(waitTime, unit)`，再开启本地事务，提交或回滚完成后在 `finally` 中释放。锁值必须包含唯一 owner/token，释放与续租都要原子校验 owner/token。禁止裸调 `DEL`，也不能把一次 `isHeldByCurrentThread()` 检查当成后续释放的安全保证。TTL、续租失败和进程失联都必须有明确处理，涉及外部副作用时按需要携带 fencing token。
   * **外部租约锁**：把租约过期视为执行权丢失。续租、业务写入和外部副作用必须核对当前租约代次或 fencing token，过期执行者必须被目标端拒写；不能只依赖“解锁”或进程退出。租约锁包住本地事务时仍遵循“事务完成后释放/失权后拒写”的顺序，未知结果按 `[TXN-06]` 核验。
   * **PostgreSQL advisory lock**：不得套用 Redis 的 token、TTL 或 `unlock()` 语义。transaction-level advisory lock（`pg_advisory_xact_lock` / `pg_try_advisory_xact_lock`）必须在同一数据库事务内获取，与业务写入共用同一物理连接，事务提交或回滚时自动释放。单独的自动提交语句无法保护下一条写入。`pg_try_advisory_xact_lock` 返回 `false` 时禁止进入受保护的写入路径。session-level advisory lock（`pg_advisory_lock` / `pg_try_advisory_lock`）绑定数据库会话，回滚不会释放。每次成功获取都须在同一物理连接上配对解锁后才能归池，关闭池化连接句柄不等于会话结束。数据库会话结束时 PostgreSQL 才会自动释放剩余会话锁。若需要锁住整个事务，优先使用 transaction-level 形式，不要写成“事务外获取、提交后再释放”的 Redis 顺序。
   * 对任何锁实现，锁只用于削峰或协调，最终正确性仍必须由 `[SQL-02]` 唯一索引、`[TXN-04]` 条件更新和必要的执行权校验（`[CON-11]`）兜底。解锁或租约续期异常不得覆盖原业务异常或掩盖已经提交的结果，必须保留日志、指标或告警。
   * **Redis/外部租约的默认样例路径**：非事务入口先显式断言当前没有活跃事务，再用限时 `tryLock` 获取锁，使用 `TransactionTemplate` 包裹纯数据库事务体。模板返回后，提交或回滚已经完成，再在 `finally` 中原子校验持有者并解锁。未成功加锁不得进入事务，也不得执行解锁；等待被中断时恢复中断标志并退出。
   * **有条件的声明式选项**：项目已有清晰的声明式事务服务边界时，可由非事务入口加 Redis/外部租约锁后调用另一个 Bean 的 `@Transactional` 方法，代理返回后解锁。入口无活跃事务、不存在同类自调用且传播行为已核对时才可使用。PostgreSQL transaction-level advisory lock 则按数据库事务边界获取，不适用该声明式选项。

   **Redis 或外部租约锁包住本地事务的样例（伪代码）**：

   ```java
   assertNoActiveTransaction();
   boolean locked = lock.tryLock(200, MILLISECONDS);
   if (!locked) {
       return busy();
   }
   try {
       return transactionTemplate.execute(status -> repository.redeemWithConditions(command));
   } finally {
       lock.unlockIfOwned();
   }
   ```

   需要用 Redis 或外部租约锁包住事务时，在 `@Transactional` 方法体内加锁并在 `finally` 解锁属于反例，因为解锁发生在代理提交之前。该样例仍须由项目测试覆盖外层事务快速失败、提交后解锁和解锁异常不覆盖业务结果。

9. **[CON-09]【强制】** `[全版本]` **`ConcurrentHashMap.computeIfAbsent` / `compute` / `merge` 铁律**：计算期间可能阻塞其他更新，函数体必须**保持轻量、严禁执行远程 RPC / DB 阻塞 I/O**，且**严禁在映射函数内修改同一个 `ConcurrentHashMap`**。递归更新可能无法完成，部分实现可检测到并抛出 `IllegalStateException`。不得依赖运行时检测。带远程加载的本地缓存统一使用工程已引入的 Caffeine `LoadingCache`，或采用“锁外预加载 + `putIfAbsent`”。

10. **[CON-10]【强制】** `[全版本]` **定时调度与线程池任务的异常兜底及 MDC 透传**：
    1. `ScheduledExecutorService.scheduleAtFixedRate` / `scheduleWithFixedDelay` 的某次执行若以异常结束，该任务的后续执行会被抑制。必须保留并监控 `ScheduledFuture`。异常完成时，`get` 抛出携带原始原因的 `ExecutionException`，与显式取消不同。仅在确认本轮可安全跳过时，才在任务最外层捕获相应异常、记录完整异常并正常返回。其他运行时异常记录后原样重抛。`Error` 单独 `catch (Error error)`，记录后 `throw error`，严禁统一捕获 `Throwable`。可运行示例见 `examples` 中的 `PeriodicTask`。
    2. 向线程池提交“触发即忘”任务应使用 `execute()` 或在任务内显式捕获记录异常，严禁调用 `submit()` 后丢弃返回的 `Future` 导致异常被彻底静默吞没；
    3. Spring `ThreadPoolTaskExecutor` 使用 `TaskDecorator` 透传日志上下文。提交任务时捕获允许传播的 MDC 字段（如 `traceId`）；执行前用 `MDC.getCopyOfContextMap()` 保存当前线程的原快照，在 `try` 内安装提交方快照（无值则 `MDC.clear()`）并执行任务，在 `finally` 中恢复原快照（原快照为 `null` 则 `clear()`，否则 `setContextMap(...)`）。这也适用于 `CallerRunsPolicy` 在提交线程执行任务的情况。

11. **[CON-11]【强制】** `[全版本]` **持久化任务的执行权与失权保护**。多实例消费、超时接管、失败重试或转移执行权时，必须能区分任务、当前领取者与本次领取。每次领取须原子判断是否可领取，并在成功时切换到新的执行代次或等效的唯一凭证。同一实例重新领取也要换代，业务幂等键保持不变。
    1. 续租、保存检查点、写业务结果、处理失败、登记补偿、更新审计汇总和最终确认时，均须核实执行权。数据库写入须在各自短事务内以条件更新或加锁复核将裁决和写入绑定，校验任务、领取者、代次、可执行状态及适用的租约期限。租约以权威时间为准，明确裁决时点。仅在开始时读一次、先查后无条件写或只在最后确认时检查均不合格。
    2. 裁决失败时停止推进，回滚本次事务中依赖该执行权的变更，严禁旧执行者续租、覆盖进度或结果、改写新一代审计或终态。例如，同一工作节点第 3 代已接管，第 2 代恢复后即使节点名相同也不能把已修复数从 2 改为 1。跨库或外部操作须由目标端拒绝过期写入，或以幂等、隔离写入和受保护的发布步骤保持不变量，按 `[TXN-06]` 核验已发生的副作用。
    3. 要求自动恢复时，重启与到期后均须有可重复触发的恢复入口，例如定期扫描未完成且可接管的任务。启动时扫描一次可能遇到尚未到期的租约，不能依赖人工请求再次触发。

### 1.10 控制语句、正则与信任边界防御

1. **[CTL-01]【强制】** `[全版本]` 在 `if` / `else` / `for` / `while` / `do` 语句中**必须始终使用大括号 `{}`**，单行执行体也严禁省略；方法控制流嵌套深度**不得超过 3 层**（Sonar `java:S134`），认知复杂度**不得超过 15**（Sonar `java:S3776`）。超过阈值时采用**卫语句（Guard Clauses）早返回**或按独立业务职责拆分子方法（禁止仅为刷低分数提炼无业务语义的一行转发方法）。

2. **[CTL-02]【推荐】** `[JDK 21+]` 多分支枚举映射、常量分发或密封类型路由，优先使用**箭头语法 `switch ->` 表达式或语句**及逗号合并多标签语法，替代传统易漏写 `break` 穿透的冒号 `switch :` 及冗长 `if-else` 链。Sonar 分别提示适合改为 `switch` 的 `if` 链（`java:S6880`）、可合并的冒号标签（`java:S6208`）及缺少终止的分支（`java:S128`）；箭头语法偏好由评审确认。类型模式可用 `when` 进一步限定匹配条件。
   * **`case null` 契约一致性**：在 `@NullMarked` 非空包内参数默认非空，无需冗余写 `case null`；仅当入参确实允许为空（标注 `@Nullable`）且需映射为默认分支时使用 `case null -> DEFAULT_VAL`，严禁出现“签名标 `@Nullable` 却在 `case null` 中抛 `IllegalArgumentException`”的自相矛盾写法。
   * **正例（100% 兼容 `[JDK 21+]`）**：
     ```java
     /** 按渠道及年度交易额选择费率。 */
     public final class FeeCalculator {
         private static final BigDecimal VIP_VOLUME_THRESHOLD = new BigDecimal("1000000");
         private static final BigDecimal VIP_TOP_RATE = new BigDecimal("0.001");
         private static final BigDecimal VIP_BASE_RATE = new BigDecimal("0.003");
         private static final BigDecimal STANDARD_RATE = new BigDecimal("0.006");

         /** 计费支持普通渠道和按交易额分档的 VIP 渠道。 */
         public sealed interface FeeChannel permits VipChannel, StandardChannel {}

         /** VIP 渠道以年度交易额确定费率档位。 */
         public record VipChannel(BigDecimal annualVolume) implements FeeChannel {
             public VipChannel {
                 Objects.requireNonNull(annualVolume, "annualVolume must not be null");
             }
         }

         /** 普通渠道使用固定标准费率。 */
         public record StandardChannel() implements FeeChannel {}

         /** VIP 年度交易额达到阈值即采用高交易额档费率。 */
         public BigDecimal resolveFeeRate(FeeChannel channel) {
             Objects.requireNonNull(channel, "channel must not be null");
             return switch (channel) {
                 case VipChannel(var volume) when volume.compareTo(VIP_VOLUME_THRESHOLD) >= 0 -> VIP_TOP_RATE;
                 case VipChannel vip -> VIP_BASE_RATE; // [JDK 25] 可写为 case VipChannel _ ->
                 case StandardChannel() -> STANDARD_RATE;
             };
         }
     }
     ```

3. **[CTL-03]【强制】** `[全版本]` **正则表达式预编译与防 ReDoS 红线**：
   * 高频方法或循环体内严禁直接调用 `String.matches/replaceAll/split` 反复编译复杂正则，必须预编译为 `private static final Pattern` 常量；
   * 严禁编写含嵌套量词的高危回溯正则（如 `(a+)+`、`([a-zA-Z]+)*`，Sonar `java:S5852`），匹配前必须先校验输入字符串长度上限（**超长直接报错拒绝，严禁静默截断后再继续做安全校验或验签！**）。

4. **[CTL-04]【强制】** `[全版本]`（信任边界一次性校验原则）在系统外部信任边界入口（HTTP Controller、RPC Facade、MQ 消费者、Webhook 回调、外部文件导入）**必须一次性完成严格输入校验**：
   * 必填非空、字符串最大长度（超限直接拒绝）、数值合法区间、枚举合法性。仅对协议允许的展示或搜索词去除首尾空白。若协议按 `Character.isWhitespace(int)` 定义空白，`[JDK 21+]` 可用 `String.strip()`，`[JDK 8]` 按同一规则处理首尾码点。**严禁静默截断或修改口令、签名原文、外部幂等号或金额文本**；
   * **批量操作集合单次硬上限（常规写接口 ≤ `200` 条，读接口 ≤ `500` 条）**，防大报文打穿内存与数据库锁；
   * 入口集合限额只约束一次请求。后台候选集、参数展开及结果存储另按 `[TXN-07]` 限制。
   * 数据越过信任边界转化为完成自校验的不可变领域对象（配合 `@NullMarked`）后，**内部领域核心层严禁再层层套写防御式判空代码**。

### 1.11 注释与文档规约

1. **[CMT-01]【强制】** `[全版本]` 公开类、领域服务接口、`record` 契约、核心算法方法及二方包公开 API 必须编写规范 Javadoc 文档注释，严禁使用普通单行注释 `//` 充当 API 文档（`[JDK 25]` 的 `///` Markdown 文档注释除外）；**每个枚举常量必须用注释说明业务含义**。状态机枚举还须说明终态或允许的后续状态。

2. **[CMT-02]【推荐】** `[JDK 25]` 在纯 `[JDK 25]` 工程中，优先采用 **Markdown 文档注释 `///`（JEP 467，JDK 23 正式引入）** 替代传统 `/** ... */`，直接使用原生 Markdown 反引号、列表与链接，免除繁琐易错的 `<p>`、`{@code}` 与 `&lt;` / `&gt;` HTML 实体转义。
   * **正例（`[JDK 25]`，`OrderPricingPolicy.java`）**：
     ```java
     import java.math.BigDecimal;

     /// 订单实付净额计价策略。
     public interface OrderPricingPolicy {
         /// 计算扣除平台券与店铺满减后的应付净额（跨境税费部分**不参与**优惠抵扣）。
         ///
         /// @param context 计价输入上下文
         /// @return 扣除优惠后的应付净额
         BigDecimal calculatePayableAmount(OrderPricingContext context);
     }
     ```

3. **[CMT-03]【强制】** `[全版本]` **注释只解释“为什么（Why：业务规则背景、特殊边界权衡、外部协议历史坑点）”，严禁逐行复述代码字面“做了什么（What）”**。代码本身可通过语义化方法名/变量名自解释时，优先优化命名而非堆砌 `// 1. 校验参数`、`// 2. 查询数据库` 等废话步骤注释。

4. **[CMT-04]【强制】** `[全版本]` **严禁将废弃代码大段注释掉留在源码中（Sonar `java:S125`）**——无用代码直接删除，历史记录由 Git 追溯；短期确需保留的待办项统一采用标准格式 `// TODO(责任人, yyyy-MM-dd): 待办原因与清理条件`。

---

## 第二章 异常、错误码、日志与资源安全

### 2.1 异常处理规约

1. **[EXC-01]【强制】** `[全版本]` 严禁捕获 `Throwable`。严禁捕获 `Error`，仅允许在 `[CON-10]` 周期任务最外层单独捕获 `Error`、记录后原样重抛；严禁将异常用于常规业务控制流分支；**严禁出现空的 `catch` 块静默吞掉异常**，也严禁在 `catch` 中仅打日志却向上层返回伪造的空数据掩盖系统故障。

2. **[EXC-02]【强制】** `[全版本]` 捕获底层技术异常向上转译抛出领域或基础设施自定义异常时，**必须将原始异常实例 `cause` 作为构造参数完整传入**，严禁只拼接 `e.getMessage()` 导致根因堆栈丢失，也严禁 `new XxxException(...)` 后漏写 `throw` 关键字（Sonar `java:S3984`）。
   * **反例**：`catch (IOException e) { throw new StorageException("Upload failed: " + e.getMessage()); }`
   * **正例**：`catch (IOException e) { throw new StorageException("Upload failed, objectKey=" + objectKey, e); }`

3. **[EXC-03]【强制】** `[全版本]` **`finally` 块中严禁出现 `return`、`break`、`continue` 或未受控的 `throw` 语句**，否则会直接吞没 `try` 块中原本抛出的真实异常。

4. **[EXC-04]【强制】** `[全版本]` **严禁生吞 `InterruptedException`（Sonar `java:S2142`）**！中断是协作取消的一种信号。`ExecutorService.shutdown()` 允许已提交任务继续执行；`Future.cancel(true)` 是否尝试中断执行线程取决于实现，`CompletableFuture` 忽略该参数。捕获 `InterruptedException` 后若不直接向上声明抛出，**必须第一时间调用 `Thread.currentThread().interrupt()` 恢复当前线程中断标志位，再封装转译异常退出**；严禁用宽泛的 `catch (Exception e)` 连带吞没中断信号。
   * **正例**：
     ```java
     public static RiskVerdict awaitVerdict(Future<RiskVerdict> future, long orderId) {
         try {
             return future.get(3, TimeUnit.SECONDS);
         } catch (InterruptedException ex) {
             Thread.currentThread().interrupt(); // 必须先恢复中断标志位！
             throw new RiskGatewayException("Risk check interrupted, orderId=" + orderId, ex);
         } catch (ExecutionException ex) {
             throw new RiskGatewayException("Risk check failed, orderId=" + orderId, ex.getCause());
         } catch (TimeoutException ex) {
             future.cancel(true);
             throw new RiskGatewayException("Risk check timeout, orderId=" + orderId, ex);
         }
     }
     ```

### 2.2 错误码与对外响应契约规约

1. **[ERR-01]【强制】** `[全版本]` 系统对外响应必须通过全局异常处理器统一封装：内部 RPC / 统一网关接口采用标准 `Result<T>`，纯 RESTful 错误响应可采用开放标准 **RFC 9457 `ProblemDetail`**（Spring Boot 3/4 原生支持；注意全局处理器须同时显式映射 `MethodArgumentNotValidException` 与反序列化紧凑构造器校验失败包装出的 `HttpMessageNotReadableException` 为 `400`）。

2. **[ERR-02]【强制】** `[全版本]`（对齐阿里黄山版错误码体系与监控告警大盘）错误码统一为 5 位定长编码（`00000` 表示成功，1 位责任源字母 + 4 位数字），**所有错误码必须定义为 `enum` 常量（`[NUM-01]`），业务代码中严禁裸写错误码字符串字面量**。按责任源选择错误码、日志级别和告警策略：
   * **`Axxxx`（用户/调用方侧原因）**：参数校验失败、未认证、越权访问、请求频控、同幂等键异参协议冲突、以及**预期内的业务前置条件拒绝（如优惠券不存在/已过期、账户余额不足、当前订单状态不允许取消）** -> 对应 HTTP `4xx`（或统一业务拒绝体），日志统一记 **`WARN`**，**不触发系统故障电话告警**（注：同幂等键同参合法重放按 `[TXN-05]` 返回首次处理结果，不属于错误拒绝）；
   * **`Bxxxx`（当前系统内部原因）**：程序未预期 Bug、空指针、配置缺失、内部执行超时、以及系统容灾降级/限流触发 -> 对应 HTTP `500` / `503`，缺陷故障记 **`ERROR` 并立即告警**（主动限流记 `WARN` 按比率告警）；
   * **`Cxxxx`（第三方/基础设施服务故障）**：数据库/缓存/MQ 故障、下游 RPC 超时、外部支付/短信通道不可用 -> 对应 HTTP `502` / `503` / `504`，日志记 **`ERROR`** 并触发依赖告警；
   * **号段纪律**：阿里黄山版标准附表已定义的编码必须保持原义，严禁篡改挪用（如 `A0410` 固定为“请求必填参数为空”，`B0200` 固定为“系统容灾功能被触发”，`B0210` 固定为“系统限流”）；各业务域自定义编码统一在团队独立规划号段（如 `A71xx`）内枚举登记。
   * **正例**：
     ```java
     /** 订单域错误码枚举。跨进程响应仅序列化 code() 与 userTip() 字符串 [ERR-02][DOP-09]。 */
     public enum OrderErrorCode {
         /** 优惠券不存在、已过期或已被核销；用户侧前置条件不满足，记 WARN。 */
         COUPON_UNAVAILABLE("A7101", "优惠券不存在或已不可用"),
         /** 订单不存在或非本人订单（统一提示防止遍历探测订单号），记 WARN。 */
         ORDER_NOT_FOUND("A7102", "订单不存在"),
         /** 订单已支付、已关闭、已绑券或已有其他优惠，不允许用券，记 WARN。 */
         ORDER_STATE_CONFLICT("A7103", "当前订单状态不允许使用优惠券"),
         /** 订单在本次操作期间被并发更新。事务已回滚，调用方可用原幂等键重试。 */
         ORDER_VERSION_CONFLICT("A7104", "订单已更新，请重试"),
         /** 同一幂等键被用于不同订单或券码参数，违反幂等契约，记 WARN。 */
         IDEMPOTENCY_PARAMETER_MISMATCH("A7105", "幂等键已绑定其他请求参数"),
         /** 相同幂等键的并发请求正在执行中，调用方可稍后按原键重试，记 WARN。 */
         IDEMPOTENCY_IN_PROGRESS("A7106", "相同请求正在处理中，请稍后重试"),
         /** 优惠券立减面额超过当前订单应付总额，不满足订单用券金额条件，记 WARN。 */
         COUPON_AMOUNT_EXCEEDS_ORDER("A7107", "优惠券面额超过订单金额");

         private final String code;
         private final String userTip;

         OrderErrorCode(String code, String userTip) {
             this.code = code;
             this.userTip = userTip;
         }

         public String code() {
             return code;
         }

         public String userTip() {
             return userTip;
         }
     }
     ```

3. **[ERR-03]【强制】** `[全版本]` **内外错误信息物理隔离**：透出给前端或外部调用方的提示语必须友好脱敏，**严禁将异常类名堆栈、`SQLException` 明细、表名/列名、内网 IP 或文件路径透出到响应报文中**；排障细节仅记录在服务端日志并通过响应头/响应体返回唯一 `traceId`。

### 2.3 资源生命周期、外部调用与区域设置安全

1. **[RES-01]【强制】** `[全版本]`（资源所有权与生命周期红线）明确区分<strong>“当前方法局部创建并独占的资源”</strong>与<strong>“容器/事务/连接池托管的共享资源”</strong>：
   * 局部创建的 `InputStream`、`OutputStream`、`Reader`、`Writer`、压缩流、流式 `HttpResponse` 的响应体流（`try (InputStream body = response.body())`，注意 `HttpResponse` 本身未实现 `AutoCloseable`！）、以及 **`Files.lines()`（`Stream<String>`）与 `Files.list()` / `Files.walk()` / `Files.find()`（`Stream<Path>`）返回的持有底层文件/目录句柄的流**，**必须由创建方置于 `try-with-resources` 中自动关闭**（Sonar `java:S2093` 提示改用自动关闭，未关闭资源另用 PMD `CloseResource` 及可用时的 `java:S2095` 检查）；
   * 全局复用的单例客户端（如 `HttpClient`）或 Spring 事务托管的 `Connection` / `SqlSession` 严禁在单次业务请求方法中手工 `close()`。
   * **正例**：
     ```java
     try (Stream<Path> pathStream = Files.list(exportDir)) {
         return pathStream.filter(Files::isRegularFile).count();
     }
     ```

2. **[RES-02]【强制】** `[全版本]` 字符串与字节数组互转、文件读写、I/O 流桥接及 URL 编解码**必须显式指定字符集 `StandardCharsets.UTF_8`**（注：`URLEncoder.encode(s, StandardCharsets.UTF_8)` 为 JDK 10+ API，存量 `[JDK 8]` 使用 `URLEncoder.encode(s, "UTF-8")`），严禁调用无参平台默认编码方法。

3. **[RES-03]【强制】** `[全版本]` **外部网络调用双超时、显式执行器与响应体读取期限红线**：
   * 所有 HTTP、RPC、对象存储与外部网关调用必须显式配置**连接超时（Connect Timeout）**与**请求/读取超时（Request / Read Timeout）**。写请求超时不能证明对端未执行，须按 `[TXN-06]` 核验。
   * `[JDK 21+]` 使用标准库 `java.net.http.HttpClient` 时，必须作为**全局单例组件复用**，且**必须显式配置 `.executor(...)`**（使用有界平台线程池，或使用虚拟线程执行器配合 `[CON-01]` `Semaphore` 下游并发闸门，严禁缺省落入内置无界平台缓存线程池！）；**特别注意：JDK 21 与 JDK 25 内置 `HttpRequest.timeout(...)` 仅计时至收到响应头为止（不含响应体读取耗时，无论 `ofString()` 还是 `ofInputStream()`）**——对接不可信或慢速下游时，优先选用底层具备完整 Socket Read Timeout 的客户端（如基于 Apache HttpClient 5 / Reactor Netty 的 Spring `RestClient`），或对响应体读取施加独立的总期限取消与最大字节数限制并在 `try-with-resources` 中关闭 `response.body()`。
   * **配置与调用形状示例（片段，`[JDK 21+]`）**：
     ```java
     @Configuration
     class PartnerHttpConfiguration {
         @Bean(destroyMethod = "close")
         ExecutorService partnerHttpExecutor() {
             return Executors.newVirtualThreadPerTaskExecutor();
         }

         @Bean
         HttpClient partnerHttpClient(ExecutorService partnerHttpExecutor) {
             return HttpClient.newBuilder()
                     .connectTimeout(Duration.ofSeconds(2))
                     .executor(partnerHttpExecutor)
                     .build();
         }
     }

     private static final int MAX_RESPONSE_BYTES = 1_048_576;
     private final Semaphore partnerGate = new Semaphore(32);
     private final HttpClient httpClient; // 注入上面的单例 Bean

     byte[] fetch(URI endpoint) throws IOException, InterruptedException, TimeoutException {
         if (!partnerGate.tryAcquire(100, MILLISECONDS)) {
             throw new TimeoutException("Partner concurrency limit reached");
         }
         try {
             HttpRequest request = HttpRequest.newBuilder(endpoint)
                     .timeout(Duration.ofSeconds(5)) // 只覆盖到响应头
                     .GET()
                     .build();
             HttpResponse<InputStream> response = httpClient.send(request, BodyHandlers.ofInputStream());
             try (InputStream body = response.body()) {
                 // 应用辅助器须在可取消的读取任务中执行，限制总读取期限与实际读取字节数。
                 // 超时或超限时取消读取并关闭响应体，不能只检查归档头或 Content-Length。
                 return readBodyWithDeadlineAndByteLimit(body, Duration.ofSeconds(5), MAX_RESPONSE_BYTES);
             }
         } finally {
             partnerGate.release();
         }
     }
     ```
     该片段展示客户端单例、虚拟线程执行器、并发闸门和响应流关闭。`readBodyWithDeadlineAndByteLimit(...)` 是应用必须实现并测试的辅助组件。它须按实际读取字节数执行上限，限制整次读取的总期限，并在超时或超限时取消读取、关闭响应流。此处没有提供该组件的实现，也没有实机行为验证。

4. **[RES-04]【强制】** `[全版本]` 机器可读文本的区域敏感操作必须显式指定 `Locale`。遵循协议指定的区域或语言，如英文月份、星期使用 `Locale.ENGLISH`（`[TIM-02]`）。区域中立的数字格式与大小写转换使用 `Locale.ROOT`，如 `String.format(Locale.ROOT, "%.4f", ratio)` 和 `str.toUpperCase(Locale.ROOT)`。要求原样比较的标识符禁止擅自转换大小写。严禁用依赖默认区域的 `"%.2f".formatted(val)` 格式化协议数字，在 `de_DE` 下小数点可能变为逗号。金额按 `[NUM-02]` 用 `toPlainString()`，禁用 `%f`。

### 2.4 日志规约

1. **[LOG-01]【强制】** `[全版本]` 业务与二方包代码中**严禁直接调用日志实现层 API**（`ch.qos.logback.*`、`org.apache.logging.log4j.*`、`java.util.logging.*`），严禁使用 `System.out.println`、`System.err.println` 或 `e.printStackTrace()`；必须统一使用日志门面 **SLF4J**（基础二方包显式声明 `private static final Logger log = LoggerFactory.getLogger(Xxx.class);`，已引 Lombok 的应用模块可使用 `@Slf4j`）。

2. **[LOG-02]【强制】** `[全版本]` 日志输出必须使用 `{}` 参数化占位符，**严禁使用 `+` 拼接字符串，严禁在占位参数中无条件直接调用高开销序列化方法**；对于 `debug` / `trace` 级别的高成本参数，`[全版本]` 使用 `if (log.isDebugEnabled())` 守卫，SLF4J 2.x（Spring Boot 3/4 默认）可使用 Fluent API `log.atDebug().setMessage(...).addArgument(() -> toJson(obj)).log()` 延迟求值——**严禁向经典 `log.debug("{}", ...)` 直接强转传入 `(Supplier<?>) () -> ...`**（实测只会打印 Lambda 对象哈希地址而不会求值！）。记录异常时，**必须将 `Throwable` 作为最后一个无 `{}` 对应的参数传入**。
   * **正例**：
     ```java
     if (log.isDebugEnabled()) {
         log.debug("Pricing snapshot, orderNo={}, detail={}", orderNo, toJson(snapshot));
     }
     log.error("Settle order failed, buyerId={}, orderNo={}", buyerId, orderNo, ex);
     ```

3. **[LOG-03]【强制】** `[全版本]` **严格对齐日志级别与监控告警语义**：`ERROR` 仅用于需要人工介入排查的系统故障、数据不一致或下游 `C` 类核心异常；客户端参数非法、权限拒绝及其他 `A` 类预期拒绝统一记 **`WARN`**，不触发系统故障电话告警；关键状态流转里程碑记 `INFO`（注意：在事务回调内部打印的日志不代表数据库最终提交成功，审计级完成信号以事务提交后或持久化事件为准），严禁在循环体内无节制打印 `INFO` 日志刷爆磁盘。

4. **[LOG-04]【强制】** `[全版本]` **严禁“底层 `catch` 打印 `log.error` 后又将同一异常原样（或包装后）向上抛出”**，防止全局异常拦截器重复记录造成多倍告警风暴。底层补充上下文后向上抛出，由信任边界统一记录。`[CON-10]` 周期任务最外层就是该任务的日志边界。记录后原样重抛，让调度器标记异常完成。监控端检测停止状态并告警，避免重复打印同一堆栈。

5. **[LOG-05]【强制】** `[全版本]` **防日志注入（CRLF Injection）与禁整包盲打**：将未经授信的外部输入（HTTP Header、查询参数、上传文件名）写入文本日志前必须过滤或转义 `\r`、`\n` 控制字符（或全量采用自动转义的 JSON 结构化日志编码器，参考 `javasecurity:S5145`）；严禁无差别打印 `log.info("req={}", request)`（`record` 默认生成的 `toString()` 会全字段展开潜在隐私或大报文）。

---

## 第三章 单元测试与契约测试规约

1. **[TST-01]【强制】** `[全版本]` 单元测试严格遵守 **AIR 原则**：**Automatic**（全自动非交互执行，严禁靠肉眼看 `System.out` 代替断言）、**Independent**（用例绝对独立，严禁依赖执行顺序或共享静态可变状态）、**Repeatable**（通过注入 `Clock.fixed(...)` 与隔离数据源保证在任何时区、任何时间、离线 CI 中均可确定性重现）。

2. **[TST-02]【强制】** `[全版本]` 测试用例覆盖严格遵循 **BCDE 原则**：**Border**（空集合、`0`、极值、最大批量上限、跨年/闰年/过期临界点）、**Correct**（合法输入断言精确结果与状态变更）、**Design**（对齐领域不变量契约）、**Error**（非法参数、跨用户越权、并发冲突、下游超时模拟，断言精确异常类型与错误码且无脏数据残留）。

3. **[TST-03]【强制】** `[全版本]` 测试代码置于 `src/test/java` 下，统一采用当前框架 BOM 托管的 **JUnit Jupiter（`org.junit.jupiter.api.Test`）+ AssertJ + Mockito**，严禁在新测试中混引遗留 JUnit 4（`org.junit.Test`）；多组边界输入优先使用 `@ParameterizedTest`；异步断言严禁硬写 `Thread.sleep(...)`。等待明确完成信号时使用有超时的 `Future.get` 或同步器，轮询异步状态时统一使用 **Awaitility**。
   * **正例（`[JDK 21+]`；存量 `[JDK 8]` 对应测试使用普通类与 `Collections.emptyList()`）**：
     ```java
     @Test
     void shouldRejectBatchApproveWhenApplyIdsEmpty() {
         assertThatThrownBy(() -> new BatchApproveCmd("季度结算审批", List.of()))
                 .isInstanceOf(IllegalArgumentException.class)
                 .hasMessageContaining("applyIds size must be in [1, 200]");
     }
     ```

4. **[TST-04]【推荐】** `[JDK 21+]` 领域核心层（Domain）保持**零 Spring 容器启动的纯内存毫秒级单测**；基础设施层 Mapper SQL、事务回滚、唯一索引与缓存集成测试采用切片测试搭配 **Testcontainers** 拉起瞬态隔离容器，严禁多条流水线并发污染同一套共享开发库。

5. **[TST-05]【强制】** `[版本分级]` **Spring Boot 代际测试栈与事务测试陷阱防护**：
   1. **Mock 注解代际**：Spring Boot 3.4+ 与 **Spring Boot 4.x** 统一使用 Spring Framework 原生 **`@MockitoBean` / `@MockitoSpyBean`**（`org.springframework.test.context.bean.override.mockito`）——**Spring Boot 4.0 已彻底移除 `@MockBean` / `@SpyBean`**，严禁再生成旧注解；
   2. **JUnit 与 Mockito 版本对齐**：Spring Boot 4.0 BOM 默认托管 **JUnit Jupiter 6**（包名仍为 `org.junit.jupiter.api.*`），严禁手工降级覆盖 BOM 版本；`[JDK 8]` 工程锁定支持 Java 8 的 JUnit Jupiter 5 + Mockito 4.x（Mockito 5 要求 Java 11+）；
   3. **JDK 21+ Mockito Agent 显式挂载**：自 JDK 21 起动态加载 Agent 会触发 JVM 警告且后续受限（JEP 451），使用 inline MockMaker 时须在 `maven-surefire-plugin` 中按实际锁定的 Mockito 版本显式挂载兼容 `-javaagent`（**Mockito `5.14.0+` 可直接挂载 `mockito-core` Jar；`5.14.0` 之前的早期 5.x 版本须挂载其匹配的 `byte-buddy-agent` Jar**）；
   4. **测试事务自动回滚盲区**：测试方法标注 `@Transactional` 时测试结束默认回滚，这会**掩盖延迟唯一约束冲突且不会触发 `AFTER_COMMIT` 监听器**！验证真实提交约束、并发条件更新与事务回调时，必须在无外层测试事务下通过真实服务代理入口执行并在测试后清理数据。

6. **[TST-06]【强制】** `[全版本]` **已发布协议与跨代升级契约兼容性测试**：涉及已上线 HTTP 接口、MQ 消息体、Redis 缓存结构变更，或从 Spring Boot 3（Jackson 2）升级至 Spring Boot 4（Jackson 3）时，严禁仅用新版本同一个 Mapper“自写自读”做回环测试——必须保留历史真实脱敏报文样本验证反序列化兼容（重点核对金额格式、日期时间、枚举未知值、缺省字段与显式 `null` 行为）。

7. **[TST-07]【强制】** `[全版本]` **证明目标场景发生并核对业务结果**。并发、异步、乱序、重试、故障恢复与迁移测试必须同时验证触发条件和业务不变量。
   1. 屏障、锁存器和测试钩子须有等待上限。断言等待成功、故障注入命中及关键先后顺序，超时或工作线程异常必须让测试失败。若两种顺序终态相同，必须观察中间状态或记录事件顺序。例如验证回调先于派发确认时，先阻塞确认，读到已提交的回调结果后再放行。仅断言最终执行一次，无法区分两种顺序。
   2. 从独立观察点核对提交后的数据、关联与未受影响的对象，按业务检查实际收件人和内容、外部资源及遗留恢复责任。方法返回、HTTP 成功、任务成功、队列清空或脚本退出码均不能单独证明业务正确。宣称支持接管时，须让旧执行者在接管后恢复写入，验证其被拒且新结果不变。
   3. 升级、重试和恢复须用独立于被测实现的基准，例如脱敏原请求、首次持久化回执与预先确定的期望值，重放并核对实际结果及副作用次数。修复可复现缺陷时，保留修复前失败、修复后通过的回归用例。

---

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

---

## 第五章 MySQL 数据库、事务与缓存规约

### 5.1 建表、索引与 SQL 编写规约

本章以 MySQL 为例。其他数据库先按 `[SQL-06]` 核对目标方言，再落实唯一性、判等和条件写等通用要求。

1. **[SQL-01]【强制】** `[全版本]` 库表与字段映射基础铁律：
   * 字符集统一使用 **`utf8mb4`**，严禁使用 3 字节 `utf8`（`utf8mb3`）。表名与字段名一律小写字母加下划线。按字段明确相等性，保证 Java 比较、数据库查询与唯一索引一致。`utf8mb4_0900_ai_ci` 忽略重音和大小写，不能用于区分这些差异的原样标识符。§7.3 在 MySQL 8.4 上对这类列使用 `utf8mb4_0900_bin`（`NO PAD`），并在入口校验原文。
   * 表达“是与否”的列命名为 `is_xxx`（`tinyint`，`1` 是 / `0` 否），**Java `DO`/`PO` 属性必须去掉 `is` 前缀并声明为包装类型 `Boolean`（如 `is_deleted` -> `Boolean deleted`，遵守 `[NAM-03]`，严禁用基本类型 `boolean` 防止默认 `false` 造成动态查询与局部更新误伤）**；**同时必须在 ORM 中显式声明列映射**（MyBatis `<result column="is_deleted" property="deleted"/>`、MyBatis-Plus `@TableField("is_deleted")`、JPA `@Column(name = "is_deleted")`），严禁仅依赖 `mapUnderscoreToCamelCase` 自动映射（否则会找 `isDeleted` 导致属性恒为 `null`！）；
   * 金额、费率等精确数值列**必须使用 `decimal(precision, scale)`** 或按最小货币单位存为有符号 `bigint`，严禁使用 `float` / `double`；
   * 任何业务表必备三个审计字段：`id`（推荐统一用**有符号 `bigint`** 主键，与 Java `Long` 值域严格对称，避免 `bigint unsigned` 在 JDBC `getObject` 时返回 `BigInteger` 引发类型转换异常）、`gmt_create`（`datetime(3)`）、`gmt_modified`（`datetime(3)`），所有表与字段必须写明 `COMMENT`。

2. **[SQL-02]【强制】** `[全版本]` 业务唯一键（订单号、幂等键、租户内唯一编码）**必须在数据库层创建唯一索引（`uk_字段名`；普通索引 `idx_字段名`）**，严禁仅靠应用层“先查后插”防重。
   * **唯一索引非空与软删除防碰撞铁律**：唯一索引包含的所有列**必须全部定义为 `NOT NULL`**（MySQL `UNIQUE` 索引允许多个 `NULL` 值并存，可空列会导致唯一约束静默失效！）；启用软删除且需复用业务编码的表，严禁建 `(tenant_id, biz_code, is_deleted)` 唯一索引，也严禁用可能同毫秒碰撞的时间戳当删除标，应增加 **`delete_token bigint NOT NULL DEFAULT 0`**（未删除时为 `0`，软删除时更新为该行永不复用的非零主键 `id`），在 `(tenant_id, biz_code, delete_token)` 上建立唯一索引。

3. **[SQL-03]【强制】** `[全版本]` SQL 性能红线：严禁 `SELECT *`；禁止超过 **3 张表** `JOIN` 且关联列类型与字符集必须完全一致；`WHERE` 索引列上**严禁使用函数、算术运算、前导模糊 `LIKE '%xxx'` 或隐式类型转换**（如 `varchar` 手机号传数字参数）；`IN` 元素个数严格 ≤ `500`，另按 `[TXN-07]` 约束整条语句的绑定参数总数；超深分页严禁直接 `LIMIT 500000, 20`，必须改用基于上次最大排序键的<strong>游标分页（Seek Pagination）</strong>或覆盖索引延迟关联。

4. **[SQL-04]【推荐】** `[JDK 21+]` 只读分页列表与报表查询，在 MyBatis 3.5+ 或 Spring Data JPA 3/4 中直接投影映射为不可变 `record` DTO，省去反射 `setter` 与 JPA 持久化上下文脏检查快照开销。

5. **[SQL-05]【强制】** `[全版本]` **MyBatis 动态 SQL 防条件“蒸发”全表事故红线**：
   1. `UPDATE` / `DELETE` 语句的核心定位条件（主键 `id`、业务单号、`tenant_id`）**必须写为静态必传 SQL，严禁包裹在 `<if>` 动态标签内**（否则参数为空时 `<where>` 条件全部蒸发，直接退化为全表更新/删库级事故！）；
   2. 含 `IN <foreach>` 的语句必须在 Java 调用前校验集合非空（空集合在读场景直接早返回空列表，在写场景严禁用 `<if>` 跳过 `IN` 子句）；
   3. MyBatis-Plus 工程必须注册 `BlockAttackInnerInterceptor` 阻断无 `WHERE` 全表写操作；若存量工程使用 `PageHelper.startPage(...)`，必须紧贴其后的第一条查询执行并在异常路径清理，防止 `ThreadLocal` 分页参数污染**同一工作线程**复用后的后续查询。
   * **正例**：
     ```xml
     <update id="closeUnpaidOrders">
       UPDATE t_trade_order
       SET order_status = 'CLOSED', gmt_modified = NOW(3)
       WHERE tenant_id = #{tenantId}
         AND buyer_id = #{buyerId}
         AND delete_token = 0
         AND order_status = 'UNPAID'
         AND id IN
         <foreach collection="orderIds" item="id" open="(" separator="," close=")">
           #{id}
         </foreach>
     </update>
     ```

6. **[SQL-06]【强制】** `[全版本]` **数据库方言适配边界**：
   * `[全版本]` 仅表示本条适用于全部受支持的 JDK 目标，数据库范围仍以项目声明的目标数据库和版本为准。
   * 本章通用不变量（唯一约束、条件更新、事务边界、幂等和资源预算）适用于所有受支持数据库；数据类型、时间语义、锁定读、UPSERT、生成键、JSON/数组、大小写、排序规则、NULL 排序、超时和 DDL 事务能力必须以目标数据库官方语义为准，不能把 MySQL 示例直接当作跨库规范。
   * 明确支持 MySQL 与 PostgreSQL 等多个数据库时，必须在应用层提供受控的 Dialect/Repository 适配边界，维护能力矩阵和分别版本化的迁移脚本；至少覆盖布尔类型（MySQL `tinyint` 与 PostgreSQL `boolean`）、时间及时区、NULL 排序、UPSERT（`ON DUPLICATE KEY` 与 `ON CONFLICT`）、生成键、锁定读、语句超时、DDL 事务、JSON/数组、标识符大小写和排序规则。禁止在业务层散落数据库分支，也禁止只用 H2 代替全部方言集成测试。
   * 仅支持单一数据库的项目不强制为不存在的第二方言机械抽象，但必须在项目规则中声明数据库、版本、字符集/排序规则和关键能力边界。新增或切换方言时，使用隔离的真实数据库集成测试核对最终持久化状态、约束冲突、并发锁定和迁移结果。

### 5.2 事务管理、原子核销与幂等一致性规约

1. **[TXN-01]【强制】** `[全版本]` Spring 事务管理**四大铁律**（AI 编码头号事故高发区）：
   1. **全异常回滚铁律**：方法级声明必须显式指定 **`@Transactional(rollbackFor = Exception.class)`**（`[JDK 21+]` Spring Framework 6.2+ **新建工程**可在全局开启 `@EnableTransactionManagement(rollbackOn = RollbackOn.ALL_EXCEPTIONS)` 兜底；存量工程严禁 AI 擅自添加该全局开关，以免改变既有受检异常的提交行为）；
   2. **代理入口有效铁律**：`@Transactional` 必须置于由 Spring 代理调用的公开服务边界方法上，**严禁同类内部 `this.innerTxMethod()` 自调用绕过代理**（注：Sonar `java:S2229` 仅能检测部分传播属性冲突，回滚有效性必须由集成测试与审查确认；传播行为见 [Spring 事务传播说明](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/tx-propagation.html)）。使用 `REQUIRES_NEW` 或挂起事务时须核对外层仍持有的连接与锁，预估连接池容量。内层不得等待只有当前外层结束才能释放的资源。例如外层锁住审核行，同步调用内层独立事务再更新该行，两者相互等待。需要共同回滚的更新应在同一事务中完成。
   3. **最小事务粒度铁律（严禁长事务）**：**严禁在数据库事务开启状态下（包括上游调用方已开启外层事务的情形！）执行任何远程 HTTP / RPC 调用、MQ 同步发送、文件上传或重计算**！混合远程查询与本地写库的编排入口应断言当前无活跃外层事务（如 `TransactionSynchronizationManager.isActualTransactionActive()`），将外部只读查询前置于事务外，再用编程式 **`TransactionTemplate`** 精确包裹纯 DB 写操作（注意：回调内若已发生业务表变更随后决定拒绝、或条件更新命中异常多行时，**必须抛异常或调用 `status.setRollbackOnly()` 回滚已写业务变更**；零业务表修改的预期前置拒绝允许与幂等拒绝回执一同提交）；
   4. **消除可避免的 N+1 查询和逐条远程调用**。可批量取得的数据优先分批读取，必要的逐项写入仅按 `[TXN-07]` 执行。改用 `Stream`、并行任务或逐项调用封装方法不会消除重复 I/O。

2. **[TXN-02]【强制】** `[JDK 21+]` 开启虚拟线程的服务**严禁随并发量盲目放大数据库连接池**。HikariCP 的 `maximum-pool-size` 仍围绕下游数据库 CPU 核数与连接水位设定（常规单实例 `10` 至 `50`），并显式收紧 `connection-timeout`（如 `3000ms`），以连接池自身充当下游数据库的反压保护闸门。

3. **[TXN-03]【推荐】** `[全版本]` Redis 缓存一致性规范：所有缓存 Key 必须包含**租户/业务域与结构版本号前缀**（如 `trade:order:v2:{tenantId}:{orderId}`），设置带随机抖动的 `TTL` 防雪崩；数据库与缓存双写采用<strong>“先更库，事务提交后删缓存（Cache-Aside）”</strong>，对删除失败配置重试或有限陈旧窗口兜底。

4. **[TXN-04]【强制】** `[全版本]` **资金、库存、优惠券与状态机变更的原子条件更新铁律**：
   * **严禁“先普通 `SELECT` 读出余量/状态 -> 在 Java 内存计算 -> 无条件 `UPDATE` 覆盖”**。在缺少其他并发控制时，多个请求可能依据同一旧状态写入，造成丢失更新、超卖或一券多用。
   * 扣减与状态流转必须在 SQL `WHERE` 中携带**归属主体、未软删除标识（如 `delete_token = 0`，防命中历史软删行）、前置状态、有效期条件、充足余量或乐观锁版本号 `version`**，且 `SET` 必须实际推进状态或版本号（如 `UPDATE t_coupon SET status = 'USED', order_id = #{orderId}, version = version + 1 WHERE tenant_id = #{tenantId} AND buyer_id = #{buyerId} AND coupon_code = #{couponCode} AND id = #{quote.couponId} AND version = #{quote.couponVersion} AND delete_token = 0 AND status = 'UNUSED' AND valid_until > CURRENT_TIMESTAMP(3)`）；
   * 事务外取得的报价必须绑定到同一券实例和报价时的版本。上例的 `couponId` 永不复用，`couponVersion` 取自本地权威券记录；任何影响折扣金额或适用条件的变更，都必须与该记录的版本递增在同一事务提交。
   * 上例按 MySQL 条件更新语句开始时的数据库时间判断，等于截止时刻即失效。若业务约定取得行锁后仍须有效，在同一短事务中先按归属及唯一键执行锁定读（`FOR UPDATE`），再单独执行上述条件更新，让有效期比较取锁后的数据库时间。PostgreSQL 的 `CURRENT_TIMESTAMP` 固定在事务开始时。若约定以取得锁后的下一条语句开始时刻为准，该语句应使用 `statement_timestamp()`，详见 [PostgreSQL 时间函数](https://www.postgresql.org/docs/current/functions-datetime.html#FUNCTIONS-DATETIME-CURRENT)。
   * **必须区分“零行未命中”与“异常多行命中”并精确校验更新行数**：期望更新单行时，`rows == 0` 代表未满足前置条件（在尚未修改任何业务表时可记录预期拒绝回执，若已修改前置表则必须回滚），而 **`rows > 1`（或任何偏离契约的异常行数）代表唯一约束缺失或谓词漏过滤，必须立即抛异常强制回滚整笔事务**，严禁当成普通业务拒绝提交！当 `SET` 实际改变状态或 `version` 时默认驱动计数与实际更新一致，严禁擅自改动存量数据源的 `useAffectedRows` 连接参数。

5. **[TXN-05]【强制】** `[全版本]` **可重放写入口幂等与可靠事件投递（Outbox）铁律**：
   1. **写入口强制幂等**。支付/退款回调、MQ 消费者和带重试的写接口必须在数据库中以 `tenant_id + verified_actor + biz_op + request_key` 为唯一键（`[SQL-02]`）。对已绑定的业务参数单独逐字段比较或校验按约定生成的摘要，**不得把请求参数或摘要追加到该唯一键中**。同键同参重放首次持久化结果（包括业务拒绝），同键异参必须拒绝。标识符相等性按 `[SQL-01]` 统一。严禁仅依赖 Redis `SETNX` 保证幂等。
      回执只能写入本事务已占用的那条幂等记录，并确认恰好更新一行。InnoDB 检测到死锁（1213）时会自动回滚被选中的整笔事务。锁等待超时（1205）默认只回滚超时语句，启用 `innodb_rollback_on_timeout` 时才会自动回滚整笔事务。本幂等写入口遇到 1205 时必须确保整笔事务回滚，避免提交此前的占位或业务写入。两种情况如需重试，均须在原事务结束后用原幂等键重新进入写入口，自动重试须限制次数。[MySQL 8.4 事务错误处理](https://dev.mysql.com/doc/refman/8.4/en/innodb-error-handling.html)
   2. **区分可靠事件与可丢失回调**：凡影响账务、履约或跨服务最终一致性的领域事件，**必须采用本地消息表（Transactional Outbox）与业务写库在同一个本地数据库事务中原子落盘**，由后台投递器重试发送并在消费端按事件唯一 ID 同事务去重；**严禁仅用进程内 `TransactionSynchronization.afterCommit` 异步直接发 MQ 承载关键业务事件**（数据库提交后、MQ 发出前若进程重启或网络闪断，事件将永久丢失！`afterCommit` 仅可用于唤醒 Outbox 投递器或触发容许丢失的本地缓存失效）。

6. **[TXN-06]【强制】** `[全版本]` **本地事务与外部写入的一致性**。对象存储、第三方业务写入等持久化副作用不能加入本地事务时，必须规定稳定的操作身份、成功依据、未知结果的核验方式及恢复或补偿责任。远程调用仍在数据库事务外执行。
   1. 关键操作必须能跨进程中断恢复。外部写入前先持久化操作意图或可靠任务，或保证能从持久数据重建并发现原操作，验证恢复路径。严禁仅靠 `catch`、`finally`、进程内回调或内存队列承担不可丢失的补偿。关键领域事件仍按 `[TXN-05]` 落 Outbox。
   2. 外部写入后本地登记前中断、提交结果不明、网络超时或响应构造失败时，先按原操作身份核对本地提交与外部结果。核实已成功且归属、版本仍符合要求后，恢复回执或补登记。仅在确认未生效或对端保证同键同参幂等时才可安全重试。暂不可判定时保留待核验记录，安排重查或人工处理，禁止盲目重做或反向删除。
   3. 补偿前重新确认资源归属、版本、有效引用及可补偿条件，防止复核后到执行前被并发接管。例如删除对象前，先原子确认无引用并标记清理中，阻止新绑定，再在事务外按不可复用的对象键或特定版本删除并核验。不能证明安全时保留责任，禁止误删共享资源。

7. **[TXN-07]【强制】** `[全版本]` **有界批处理与检查点**。禁止可避免的逐条 SQL、Redis 和 RPC。先分批取可复用的数据，按业务语义分批写入。仅在要求独立提交或回滚、隔离单项失败、逐项裁决执行权或幂等性，或下游仅支持单项操作时，才允许必要的逐项写入。明确批次大小、并发上限、超时、资源预算与失败处理，禁止借此重复读取或在事务内发起远程调用。
   1. 大批量任务必须从源头限制读取与候选构造，约束每批展开后的键数、整条 SQL 的绑定参数总数、驻留内存、在途请求、重试、汇总和异常明细存储。结合驱动与数据库上限预留固定参数，展开前分批。禁止先全量加载、排序或构造映射再切片冒充分页。例如每条 SQL 可用 1,000 个绑定参数，固定条件占 4 个，每个对象展开 6 个，则每批最多 166 个对象，还须满足 `[SQL-03]` 的单个 `IN` 限额。先为全部候选展开参数再取 200 行，仍可能超限。
   2. 区分已读取、已持久移交和已完成。恢复游标只能越过连续完成或已可靠移交的工作，完成统计只计实际完成。可靠移交须先持久化可重放的待办并有独立恢复入口。进度与处理结果或移交记录须原子提交，或保证中断后可重放、不丢项且不重复产生业务效果。采用稳定唯一顺序，说明并发增删下的扫描范围与补查策略。
   3. 例如第 1 项失败而第 501 项已成功时，不能把最大已读编号记为全部完成。可保留缺口从第 1 项重试并去重，或将第 1 项可靠移交后继续扫描。需要失败隔离时，单项失败不得阻塞其他独立项。

---

## 第六章 安全编码规约

1. **[SEC-01]【强制】** `[全版本]` **防 SQL 注入铁律**：严禁通过任何字符串拼接构造 SQL；MyBatis 参数绑定一律使用预编译 `#{}`（参考 Sonar `java:S2077`）。动态表名、`ORDER BY` 排序列名确需使用 `${}` 时，必须在 Java 层通过枚举或硬编码白名单集合做 `100%` 精确匹配转换，严禁拼入任何外部原始字符。

2. **[SEC-02]【强制】** `[全版本]` **反序列化与分解析器防 XXE 红线**：
   * 严禁对不可信输入执行原生 `ObjectInputStream.readObject()`、`XMLDecoder`、开启自由 `AutoType` 的 Fastjson、开启全局 `activateDefaultTyping` 的 Jackson 或无 `SafeConstructor` 的 SnakeYAML；遗留系统确需原生序列化时必须配置类白名单与对象图深度/字节上限（`jdk.serialFilter` JEP 290，JDK 8 需 `8u121+`；`jdk.serialFilterFactory` JEP 415，JDK 17+ 或 `8u311+` 子集）；
   * **分解析器严防 XXE（XML 外部实体注入）**：解析外部 XML 时必须按实际解析器类型精确关闭 DTD 与外部实体——DOM / SAX 显式开启 `http://apache.org/xml/features/disallow-doctype-decl = true`；StAX（`XMLInputFactory`）显式设置 `SUPPORT_DTD = false` 且 `IS_SUPPORTING_EXTERNAL_ENTITIES = false`；**严禁捕获配置不支持异常后静默忽略继续解析**！

3. **[SEC-03]【强制】** `[全版本]`（文件上传、下载与解压安全红线）不可信文件的最终磁盘落点必须由服务端全权受控：
   * **私有目录、服务端命名与排他创建**：文件落点使用服务端控制的私有根目录，根目录和操作涉及的祖先路径不得由不可信主体改写或替换。上传文件优先用服务端生成的无路径分隔符唯一键（如 UUID），以 `StandardOpenOption.CREATE_NEW` 排他写入，客户端原始文件名校验无控制字符后仅作元数据存储；
   * **防路径穿越与符号链接逃逸**：凡涉及路径解析，基准目录必须先转为绝对真实路径 `Path realRoot = baseDir.toAbsolutePath().normalize().toRealPath()`，目标路径 `target = realRoot.resolve(input).normalize()` 必须断言 `target.startsWith(realRoot) && !target.equals(realRoot)`，**拒绝任何符号链接（逐级检查已存在路径段 `Files.isSymbolicLink` 为真即拒绝），并在创建任何中间子目录之前，向上回溯至最近一级已存在的祖先目录（以及已存在的目标本身）执行 `toRealPath().startsWith(realRoot)` 复核**。不能保证上述目录在校验与使用期间持续受控时，拒绝该落点；
   * **防压缩炸弹（Zip Bomb）**：解压归档流时严禁采信归档头自报的未压缩大小，必须拒绝归档内软硬链接条目，并按**实际写出的字节流**硬性限制**最大条目数**、**单条目最大字节数**与**累计总写出字节数**，超限立即中断并清理残余文件（注：SonarJava 8.30 已弃用 Java 规则 `java:S5042`。该规则不能覆盖流式解压与软硬链接校验，必须以单测验证三项硬限额为准）。

4. **[SEC-04]【强制】** `[全版本]` **密码学与随机数安全基线**：
   * 验证码、会话凭证、幂等随机串、盐值（Salt）、IV 与密钥生成**必须使用 `java.security.SecureRandom`**（Sonar `java:S2245`），严禁用 `Random` 或 `ThreadLocalRandom`；
   * 安全摘要、签名与加密场景严禁使用脆弱算法：禁 MD5 / SHA-1（Sonar `java:S4790`），禁 DES / 3DES / RC4（`java:S5547`），禁任何 `ECB` 模式或不安全填充（`java:S5542`）；
   * 对称加密统一使用认证加密 **`AES/GCM/NoPadding`**（`Cipher` 非线程安全，必须每次加解密新建实例；认证标签固定 128 位；每次加密生成 12 字节 IV，同密钥跨实例须管控总加密调用预算并定期轮换密钥防止 IV 碰撞）；口令存储统一使用慢哈希 **`Argon2id`** 或 **`BCrypt`**；
   * **`[JDK 25]`**：密钥派生优先使用标准库 **`javax.crypto.KDF` 类（JEP 510，`public final class`，如 `KDF.getInstance("HKDF-SHA256")`）**（注意：HKDF 用于高熵密钥派生，严禁代替慢哈希直接存储用户明文口令！）。

5. **[SEC-05]【强制】** `[全版本]` **零硬编码凭据与防泄漏脱敏红线**：
   * 严禁在源码、配置文件、单测或注释中硬编码密码、AK/SK、JWT 私钥或特权 Token（Sonar `java:S2068`、`java:S6418`），统一由 KMS 或环境变量注入；
   * 含敏感凭据或隐私字段的配置类与模型，**必须显式覆写 `toString()` 屏蔽敏感值**，且严禁将该对象直接丢入基于字段反射的 JSON 日志序列化器打印。
   * **正例（`[JDK 21+]` `record` 示例；`[JDK 8]` 在普通 `class` 中同样覆写 `toString()`）**：
     ```java
     /** 短信网关凭据；日志表示只显示应用标识。 */
     public record SmsGatewayCredential(String appId, String appSecret) {
         @Override
         public String toString() {
             return "SmsGatewayCredential[appId=" + appId + ", appSecret=******]";
         }
     }
     ```

6. **[SEC-06]【强制】** `[全版本]` **防越权访问（IDOR）与全网段防服务端请求伪造（SSRF）**：
   * **防水平/垂直越权**：客户端请求仅允许提交目标业务资源标识与业务参数（如 `orderId`、`couponCode`），**严禁将客户端请求传入的 `userId` / `buyerId` / `tenantId` 当作当前操作者身份或租户归属依据**！服务端必须从可信安全上下文（如 `[CON-04]` `AuthenticationContext`）获取已验证的真实主体、租户与授权动作，并将其下沉到每一次读写 SQL 的 `WHERE` 条件中；
   * **全网段防 SSRF 与防 DNS 重绑定**：按外部传入 URL 发起出站请求时，强制限定 `https` 协议与端口白名单，关闭 HTTP 自动重定向；解析目标域名的全部 A / AAAA 地址，只允许策略认可、全球公网可达的单播目的地址；任一地址不符合即拒绝整次请求。对特殊用途地址按最具体前缀核对 IANA 登记的目的地址与全球可达属性。检查范围包括 `InetAddress` 内置判定（`isAnyLocalAddress` 仅匹配单地址 `0.0.0.0` / `::`，`isLoopbackAddress` `127.0.0.0/8` & `::1`，`isLinkLocalAddress` **`169.254.0.0/16` AWS/GCP/Azure 云元数据段** & `fe80::/10`，`isSiteLocalAddress` `10/8` & `172.16/12` & `192.168/16`，`isMulticastAddress`），也**必须额外按 CIDR 显式拦截内置方法未覆盖的整个 `0.0.0.0/8`、`100.64.0.0/10`（CGNAT 段，阿里云 ECS 元数据服务 `100.100.100.200` 位于此段！）、`198.18.0.0/15`、IPv6 唯一本地地址 `fc00::/7` 及 IPv4-mapped IPv6 地址**；**校验与实际建立 Socket 连接必须绑定同一次解析的合法 IP（或统一经隔离出网代理强控）**，防止 DNS Rebinding 绕过。[IANA IPv4 特殊用途地址](https://www.iana.org/assignments/iana-ipv4-special-registry/) · [IANA IPv6 特殊用途地址](https://www.iana.org/assignments/iana-ipv6-special-registry/)
   * **转换与隧道地址**：外部 URL 的目的地址属于 IPv4/IPv6 转换前缀（含出网网络配置的专用前缀）、6to4 或 Teredo 隧道地址时，默认拒绝。业务确需 NAT64 时，由受控出网代理按实际转换配置，对最终 IPv4 目的地址执行相同的公网与出网策略校验，并只连接校验通过的目的地址。无法确定最终目的地址时拒绝请求。[RFC 6052](https://www.rfc-editor.org/rfc/rfc6052.html) · [RFC 8215 §5](https://www.rfc-editor.org/rfc/rfc8215.html#section-5)

---

## 第七章 AI 智能体协同编码专项规约

> 本章专为 AI Coding Agent 设计，通过精确边界定义、互斥决策表、反模式黑名单与完整黄金样板，消除大模型训练语料滞后带来的版本幻觉、过度工程化与并发资损隐患。

### 7.1 AI 编码红线与防幻觉铁律

1. **[AGT-01]【强制】** `[全版本]` **零 API 幻觉、精确包命名空间与零擅自加依赖铁律**：
   * **严禁生成已撤回或预览态 API**：严禁生成已彻底移除的字符串模板 `STR."..."`；严禁在生产代码中生成 JDK 25 仍处预览态的 `StructuredTaskScope`、`StableValue`、`switch` 基本类型模式；严禁生成 `ScopedValue` 已删除的预览旧签名 `runWhere` / `callWhere` / `getWhere` 及必抛 NPE 的 `ScopedValue.orElse(null)`；
   * **精确区分 Jakarta EE 迁移包与 Java SE 原生 `javax.*` 包**：Spring Boot 3.x / 4.x 中已迁移的 Jakarta EE 规范包（`jakarta.servlet.*`、`jakarta.validation.*`、`jakarta.persistence.*`、`jakarta.annotation.*`、`jakarta.transaction.*`）必须 100% 使用 `jakarta.*`；**但 JDK 标准库自带的 `javax.sql.DataSource`、`javax.crypto.*`、`javax.net.ssl.*`、`javax.xml.*`、`javax.annotation.processing.*` 仍属 Java SE 核心包，严禁机械替换幻觉出不存在的 `jakarta.sql.*` 或 `jakarta.crypto.*`！**
   * **精准识别 Spring Boot 3.x 与 4.x 代际差异**：在 **Spring Boot 4.x** 工程中，默认 JSON 核心包为 Jackson 3 `tools.jackson.*`（注解仍保留 `com.fasterxml.jackson.annotation.*`），Web MVC 启动器为 `spring-boot-starter-webmvc`，Mock Bean 注解为 `@MockitoBean`，空安全注解为 `org.jspecify.annotations.*`；在 **Spring Boot 3.x** 中则保持 Jackson 2 `com.fasterxml.jackson.databind.*` 与 `spring-boot-starter-web`。动笔前必须先核对 `pom.xml` / `build.gradle.kts`；
   * **严禁擅自新增三方库依赖**：优先使用 JDK 标准库与项目已引依赖，未经用户明确批准严禁私自往构建文件中添加 Hutool、Fastjson、Commons Lang3、Guava 等新依赖。

2. **[AGT-02]【强制】** `[全版本]` **代码审美与“反 AI 废话（Anti-Slop）”整洁度准则**：
   * **卫语句扁平化**：异常与拒绝分支前置早返回，主成功路径保持在第一层缩进，写出干净利落的代码；
   * **可读性优先于炫技**：Stream 链严禁内嵌多层子 Stream 或受检异常强包 RuntimeException，逻辑复杂时果断用清晰的 `for` 循环或具名私有方法表达；
   * **禁止无意义的注释与过度设计**。严禁生成逐行复述代码的步骤注释，严禁为假设中的变体预造 `Strategy` / `Factory` / `Abstract` 多层结构。“事不过三”是判断重复逻辑是否值得抽象的参考，不能阻止为现有两种实现或明确的跨层端口定义必要契约（`[DOP-08]`）。
   * 严禁为满足行数、方法数量或评分机械拆类、按序号分文件、制造无业务语义的中间层或不必要的接口与实现类，也不得把内聚流程切成大量没有独立语义的方法。

3. **[AGT-03]【强制】** `[全版本]` **外科手术式最小变更与歧义追问原则**：
   * **修改存量仓库最小 Diff 铁律**：严禁对未触及代码做无故重排（PR 增量任务中的 Spotless 配置可用 `<ratchetFrom>` 按变更文件筛选范围，主分支推送和定期主干检查必须另跑全量检查；提交前仍须审阅文件 Diff 避免污染无关历史段落），严禁擅自修改已对外发布的接口路径、字段名、错误码或公共方法签名；
   * 存量超限代码按本次改动范围分批治理。AI 不得自行批准、沿用已失效的例外、扩大例外范围或借机重写无关代码。
   * 当业务需求存在关键规则空白（如金额舍入模式、并发冲突策略、幂等键范围、优惠叠加顺序未定义）时，**必须主动列出选项向用户确认，严禁静默猜测硬编码**。
   * **未投用项目只维护当前基线。** 仅当用户明确确认尚未正式投用、原有数据可舍弃且无需支持旧版本时启用。未确认时遵守已有的数据保护、升级和对外支持承诺。正式投用、数据须保留或新增外部承诺时重新确认支持和保护范围。在确认前保护数据，不自行增加兼容。
   * 仅在上述三项均已确认的范围内，直接修订当前需求、契约、模型、配置、初始化定义和种子，允许破坏性调整。一次更新所有受控调用方。删除只为旧版保留的入口、接口、字段、别名、配置、协议与解析、探测、兼容分支、双读双写、桥接、回退及运行时补结构逻辑。
   * 删除跨版本升级、迁移、回填、补录、接管、转换、旧数据校正及恢复旧结构的脚本、参数、命令、依赖和入口。同步清理各端、数据库、SDK、生成代码、示例、测试、夹具、模拟数据、模板、部署、CI、质量检查、打包和交付物。删除旧样本与跨版专项验收，禁止用改名、注释、空壳、废弃标记、开关或归档保留旧实现。
   * 正式文档只写现行设计、契约、操作和验收。清理旧架构、迁移路线、版本对照、旧版兼容矩阵、旧命令和格式说明及其目录和引用。无需不兼容声明或删除清单，后续任务不得要求恢复。保留当前业务所需的历史数据、审计、操作记录、幂等、权限、事务、密钥轮换、重试、补偿与同版本恢复，严禁削弱功能、安全和断言。
   * 核对源码、调用链和实际产物，按影响验证干净首装、当前种子、同版本中断恢复、重复保护、非法输入拒绝与业务终态，仅在上述范围内可省略旧版升级和导入验证。清库、删卷、删除外部资料、改写 Git 历史与实际重建须另获授权。先查目标、归属、使用方及影响，遇真实数据、共享资源或归属不清时停止对应操作。安装器不得默认清空数据。
   * 例如，在上述范围内替换未发布的订单字段时，一并更新 DTO、校验器、映射、建表和种子、调用方与交付包。仍须遵守模块的 JDK 基线。已有外部调用方或持久数据保护义务的模块按原约定履行升级和兼容责任。

### 7.2 跨代 API 演进与模型选型决策矩阵

1. **[AGT-04]【强制】** `[版本分级]` AI 生成代码前，先按模块目标版本锁定下表**唯一对应互斥列**（编译基线为 21、供 21/25 共用的二方库固定查 **`[JDK 21]`** 列）：

| 编码场景 | ❌ 严禁生成的反模式 / 幻觉写法 | `[JDK 8]` | `[JDK 21]` | `[JDK 25]` |
| :--- | :--- | :--- | :--- | :--- |
| **只读流收集** | 后续需 `sort/add` 却用 `toList()` | `collect(Collectors.toList())` | `stream.toList()` | `stream.toList()` |
| **可修改流收集** | 对 `stream.toList()` 原地修改 | `toCollection(ArrayList::new)` | `toCollection(ArrayList::new)` | `toCollection(ArrayList::new)` |
| **预设容量 HashMap** | `new HashMap<>(100)`（触发扩容） | `new HashMap<>((int) (n / 0.75F + 1.0F))` | `HashMap.newHashMap(n)` | `HashMap.newHashMap(n)` |
| **非空列表首尾元素** | `list.get(list.size() - 1)` | 判空后下标访问 | `list.getFirst()` / `getLast()` | `list.getFirst()` / `getLast()` |
| **Optional 判空与取值** | JDK 8 调 `isEmpty()` 或无参 `orElseThrow()` | `isPresent()`、`orElseThrow(Supplier)` | `isEmpty()`、无参 `orElseThrow()` | 同 `[JDK 21]` |
| **流按固定大小分批** | `forEach` 往外部集合塞元素；乱引新库 | 已有 Guava 用 `Lists.partition`，否则下标切片 | 同 `[JDK 8]` | `gather(Gatherers.windowFixed(n))` |
| **未使用局部/Lambda/异常/模式变量** | JDK 8 Lambda、`[JDK 21]` 或普通方法形参写 `_` | 具名如 `ignored` | 具名如 `ignored` | 单下划线 `_`（JEP 456；普通方法与构造器形参仍须具名） |
| **简单字符串拼接** | `STR."..."`（已移除） | `"orderId=" + orderId` | `"orderId=" + orderId` | `"orderId=" + orderId` |
| **区域中立的协议格式化** | 依赖默认 Locale 的 `formatted` / `format` | `String.format(Locale.ROOT, ...)` | `String.format(Locale.ROOT, ...)` | `String.format(Locale.ROOT, ...)` |
| **获取当前业务时间** | 无参 `LocalDateTime.now()` | `LocalDateTime.now(clock)` | `LocalDateTime.now(clock)` | `LocalDateTime.now(clock)` |
| **安全身份上下文透传** | 公开 `ScopedValue` Key；调 `orElse(null)` | 私有 `ThreadLocal` + `finally remove` | 轻量私有 `ThreadLocal` + `remove` | 私有 `ScopedValue` + 受控入口（JEP 506） |
| **虚拟线程内互斥** | `[JDK 21]` 用 `synchronized` 包裹阻塞 I/O | N/A（平台线程） | `ReentrantLock`（优先移出 I/O） | 短临界区可用 `synchronized`（JEP 491） |
| **构造器前置入参校验** | 父类构造器调用可覆写方法 | `private static` 校验方法 | `private static` 校验方法 | `super(...)` 前直接校验（JEP 513） |
| **高成本 debug 日志** | `log.debug("{}", (Supplier<?>) () -> ...)` | `if (log.isDebugEnabled())` | 守卫，或 SLF4J 2 `atDebug()` | 同 `[JDK 21]` |

2. **[AGT-05]【强制】** `[JDK 21+]` **新建模型** Java 原语选型与注解搭配速查矩阵（存量已发布外部契约须先遵守 `[DOP-09]` 与 `[TST-06]` 兼容性约束）：

| 对象角色 | 新建模型默认选型 | 推荐搭配 | ❌ 严禁搭配 |
| :--- | :--- | :--- | :--- |
| **HTTP Req / Resp、`Cmd`、`Qry`、`DTO`、`VO`** | `public record` | Jakarta `@Valid`、紧凑构造器不可变拷贝（> 5 组件可加 `@Builder`） | `@Data`、`@Value`、`@Setter`、`@NoArgsConstructor`、`@AllArgsConstructor`、客户端伪造的 `userId`、数组 |
| **领域值对象（`Money`）、`DomainEvent`** | `public record` | 紧凑构造器 `UNNECESSARY` 标度校验、无副作用值运算纯方法 | ORM `@Entity`、`HALF_UP` 静默改值、`stripTrailingZeros()` |
| **同一部署单元内的封闭业务多态结果** | `public sealed interface` + `record` 子类型 | 无 `default` 穷尽 `switch ->` + Record Pattern 解构 | 跨独立发版 SDK 直接暴露导致消费端 `MatchException` |
| **ORM 持久化映射对象（`DO` / `PO` / JPA `Entity`）** | `public class` | 显式 Getter/Setter、`Boolean` 显式列映射、乐观锁 `version` | `@Data`（关联实体双向 `equals/hashCode/toString` 易栈溢出） |
| **聚合根（Aggregate Root）** | `public class` | 私有化无语义 `setter`，暴露具名领域行为方法（如 `applyDiscount`） | 全暴露 `public setStatus` 的贫血模型 |

### 7.3 现代 Java 端到端标杆代码样板

本例使用同库核销的固定面额券。可信报价端口返回同一已提交快照中的 `couponId`、`couponVersion`、`templateId` 与 `discountAmount`。核销端口按 `[TXN-04]` 在同一条更新中匹配券实例、版本和原有业务条件；报价过时返回零行，短事务提交拒绝回执，同键同参重放该回执。

以下三个文件位于 `@NullMarked` 包，最低编译基线为 `--release 21`。`IdempotencyRepository` 由 `application` 声明、`infrastructure` 实现（`[ARC-01]`）。入口从可信上下文获取买家并检查重放；首次请求在事务外报价，在短事务中取得幂等槽、按数据库时间核销券、按订单版本写入折扣，并保存结果（`[SEC-06]`、`[TXN-01]`、`[TXN-04]`、`[TXN-05]`、`[TIM-06]`）。预期业务拒绝返回 `[ERR-02]` 定义的枚举错误码。

本例中，若核销券后因订单被并发更新而写入零行，`updateWithVersionOrThrow` 抛出专用运行时异常。整笔事务回滚，本次券核销与幂等占位一并撤销。适配层在事务外捕获该异常并按 A 类记 `WARN`：当前 Java 样板未引入 Web 依赖，在事务回滚后直接返回携带 `ORDER_VERSION_CONFLICT`（`A7104`）的业务响应体；接入 HTTP 的应用可由异常处理器将该冲突映射为 `409`。调用方可用原键重试。若重试取得有效报价并查到归属订单，但订单状态已不允许用券，则提交 `ORDER_STATE_CONFLICT` 拒绝回执，后续同键同参重放该回执。

**本样板不叠加、不替换已有优惠**。取得有效报价并找到订单后，只有待支付、未绑券且原优惠为零时才可用券，否则持久化 `A7103` 拒绝回执。券面额超过当前应付金额时返回 `A7107`，这两种拒绝都不核销券。条件更新还会复核原价、原优惠、应付和版本。重建订单时要求原价、优惠和应付均非负，且原价等于优惠加应付。金额不一致属于 B 类数据故障，样板抛出 `IllegalStateException`，事务回滚且不保存业务拒绝回执。修复数据后可用原键重试。下游需要叠加时，先按 `[AGT-03]` 确认顺序、上限与舍入规则。

**券码和幂等键按原文匹配**。两者须能无损编码为 UTF-8，长度为 1 到 64 个 Java UTF-16 代码单元，按 `isBlank` 与 `strip` 拒绝全空白及首尾空白。大小写、重音、预组合字符和分解序列均不自动归一化。幂等唯一键只包含租户、已认证买家、操作和请求键。订单 ID 和券码单独比较，同键异参返回 `A7105`。

四层源码在 `examples/src/main/java/com/lingxiao/order/`，集成测试在 `examples/src/test/java/com/lingxiao/order/application/`。从仓库根目录运行 `mvn -f examples/pom.xml -B "-Dtest=OrderCoupon*IntegrationTest" test` 验证 H2，使用本机 Docker 运行 `pwsh -File ./scripts/verify-mysql.ps1` 验证 MySQL 8.4 和旧表升级。`examples/src/main/resources/schema-order-coupon.sql` 仅用于建表。已有样板表请先阅读仓库 README 的升级说明，再评估同目录的 `upgrade-order-coupon-identifiers.sql`。

```java
// === File 1: ApplyCouponCmd.java — 客户端仅提交目标参数；券码与幂等键原样严格校验不篡改 [SEC-06][CTL-04] ===
package com.lingxiao.order.application;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** 申请使用优惠券命令。操作者真实身份由服务端可信认证上下文提供。 */
public record ApplyCouponCmd(Long orderId, String couponCode, String idempotencyKey) {
    private static final int MAX_CODE_LENGTH = 64;
    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 64;

    public ApplyCouponCmd {
        Objects.requireNonNull(orderId, "orderId must not be null");
        Objects.requireNonNull(couponCode, "couponCode must not be null");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey must not be null");
        if (orderId <= 0) {
            throw new IllegalArgumentException("orderId must be positive");
        }
        if (!isExactIdentifier(couponCode, MAX_CODE_LENGTH)) {
            throw new IllegalArgumentException("Invalid raw couponCode");
        }
        if (!isExactIdentifier(idempotencyKey, MAX_IDEMPOTENCY_KEY_LENGTH)) {
            throw new IllegalArgumentException("Invalid raw idempotencyKey");
        }
    }

    // 拒绝无法无损编码的孤立代理项，防止 JDBC 将不同标识符替换为同一字符。
    private static boolean isExactIdentifier(String value, int maxLength) {
        return value.length() <= maxLength
                && !value.isBlank()
                && value.equals(value.strip())
                && StandardCharsets.UTF_8.newEncoder().canEncode(value);
    }
}
```

```java
// === File 2: CouponApplyResult.java — 封闭代数数据类型表达业务裁决结果 [DOP-04] ===
package com.lingxiao.order.application;

import com.lingxiao.order.domain.OrderErrorCode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** 用券业务裁决结果。适配层负责将 Rejected#reason 转为对外响应码字符串 [DOP-09]。 */
public sealed interface CouponApplyResult permits CouponApplyResult.Applied, CouponApplyResult.Rejected {

    /** 核销成功后可重放的订单金额快照。 */
    record Applied(Long orderId, BigDecimal discountAmount, BigDecimal payableAmount) implements CouponApplyResult {
        public Applied {
            Objects.requireNonNull(orderId);
            discountAmount = Objects.requireNonNull(discountAmount).setScale(2, RoundingMode.UNNECESSARY);
            payableAmount = Objects.requireNonNull(payableAmount).setScale(2, RoundingMode.UNNECESSARY);
        }
    }

    /** 可重放的业务拒绝及其错误码。 */
    record Rejected(OrderErrorCode reason) implements CouponApplyResult {
        public Rejected {
            Objects.requireNonNull(reason);
        }
    }
}
```

```java
// === File 3: OrderCouponApplicationService.java — 前置重放 + 事务外报价 + 短事务原子核销 ===
package com.lingxiao.order.application;

import com.lingxiao.order.domain.AuthenticatedBuyer;
import com.lingxiao.order.domain.BuyerAuthContext;
import com.lingxiao.order.domain.CouponQuote;
import com.lingxiao.order.domain.CouponQuoteGateway;
import com.lingxiao.order.domain.Order;
import com.lingxiao.order.domain.OrderErrorCode;
import com.lingxiao.order.domain.OrderRepository;
import com.lingxiao.order.domain.UserCouponRepository;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 订单用券应用编排服务（同库原子核销场景；跨服务远程核销须改走幂等预占 + Outbox 协议 [TXN-05]）。 */
@Service
public class OrderCouponApplicationService {

    private static final Logger log = LoggerFactory.getLogger(OrderCouponApplicationService.class);

    private final BuyerAuthContext buyerAuthContext;
    private final CouponQuoteGateway couponQuoteGateway;
    private final IdempotencyRepository idempotencyRepository;
    private final UserCouponRepository userCouponRepository;
    private final OrderRepository orderRepository;
    private final TransactionTemplate transactionTemplate;

    public OrderCouponApplicationService(
            BuyerAuthContext buyerAuthContext,
            CouponQuoteGateway couponQuoteGateway,
            IdempotencyRepository idempotencyRepository,
            UserCouponRepository userCouponRepository,
            OrderRepository orderRepository,
            TransactionTemplate transactionTemplate) {
        this.buyerAuthContext = buyerAuthContext;
        this.couponQuoteGateway = couponQuoteGateway;
        this.idempotencyRepository = idempotencyRepository;
        this.userCouponRepository = userCouponRepository;
        this.orderRepository = orderRepository;
        this.transactionTemplate = transactionTemplate;
    }

    /** 以当前买家身份用券；同键同参重放已提交的回执。 */
    public CouponApplyResult applyCoupon(ApplyCouponCmd cmd) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("applyCoupon must not run inside an outer transaction");
        }
        AuthenticatedBuyer buyer = buyerAuthContext.requireAuthenticatedBuyer();

        // 已核销的券不会再次获得报价，重试应先查首次提交的回执。
        Optional<CouponApplyResult> existing =
                idempotencyRepository.findCommittedResult(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd);
        if (existing.isPresent()) {
            return existing.get();
        }

        // 远程报价可能阻塞，必须在事务开始前完成。
        Optional<CouponQuote> quoteOpt =
                couponQuoteGateway.queryUsableQuote(buyer.tenantId(), buyer.buyerId(), cmd.couponCode());

        CouponApplyResult txResult = transactionTemplate.execute(status -> {
            assertActualTransactionActive();
            return quoteOpt.isPresent()
                    ? executeRedeemTx(status, buyer, cmd, quoteOpt.get())
                    : executeUnavailableTx(status, buyer, cmd);
        });
        if (txResult == null) {
            // 并发同键竞争败方：跳出当前事务快照后读取胜方已提交结果（仍处理中则抛可重试繁忙异常）
            return idempotencyRepository.loadCommittedOrThrowBusy(
                    buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd);
        }
        if (txResult instanceof CouponApplyResult.Applied applied) {
            log.info(
                    "Coupon applied after commit, orderId={}, discount={}",
                    applied.orderId(),
                    applied.discountAmount().toPlainString());
        } else if (txResult instanceof CouponApplyResult.Rejected rejected) {
            log.warn(
                    "Coupon apply rejected after commit, code={}, buyerId={}, orderId={}",
                    rejected.reason().code(),
                    buyer.buyerId(),
                    cmd.orderId());
        }
        return txResult;
    }

    private static void assertActualTransactionActive() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("TransactionTemplate must start an actual transaction");
        }
    }

    private @Nullable CouponApplyResult executeUnavailableTx(
            TransactionStatus status, AuthenticatedBuyer buyer, ApplyCouponCmd cmd) {
        if (!idempotencyRepository.tryClaimKey(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd)) {
            status.setRollbackOnly();
            return null;
        }
        return persistRejection(buyer, cmd, OrderErrorCode.COUPON_UNAVAILABLE);
    }

    private @Nullable CouponApplyResult executeRedeemTx(
            TransactionStatus status, AuthenticatedBuyer buyer, ApplyCouponCmd cmd, CouponQuote quote) {
        if (!idempotencyRepository.tryClaimKey(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd)) {
            status.setRollbackOnly();
            return null;
        }
        Optional<Order> orderOpt = orderRepository.findByIdAndBuyer(buyer.tenantId(), buyer.buyerId(), cmd.orderId());
        if (orderOpt.isEmpty()) {
            return persistRejection(buyer, cmd, OrderErrorCode.ORDER_NOT_FOUND);
        }
        Order order = orderOpt.get();
        if (!order.canApplyCoupon()) {
            return persistRejection(buyer, cmd, OrderErrorCode.ORDER_STATE_CONFLICT);
        }
        if (!order.canAcceptDiscount(quote.discountAmount())) {
            return persistRejection(buyer, cmd, OrderErrorCode.COUPON_AMOUNT_EXCEEDS_ORDER);
        }
        // 同码重发或报价后改价时，旧快照不能核销当前券。
        int rows = userCouponRepository.redeemIfUnusedAndUnexpired(
                buyer.tenantId(), buyer.buyerId(), cmd.couponCode(), order.getId(), quote);
        if (rows == 0) {
            return persistRejection(buyer, cmd, OrderErrorCode.COUPON_UNAVAILABLE);
        }
        if (rows != 1) {
            throw new IllegalStateException("Unexpected coupon update count: " + rows);
        }
        order.applyDiscount(quote.templateId(), quote.discountAmount());
        orderRepository.updateWithVersionOrThrow(order);

        CouponApplyResult.Applied applied =
                new CouponApplyResult.Applied(order.getId(), quote.discountAmount(), order.getPayableAmount());
        idempotencyRepository.completeKey(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd, applied);
        return applied;
    }

    private CouponApplyResult persistRejection(AuthenticatedBuyer buyer, ApplyCouponCmd cmd, OrderErrorCode errorCode) {
        CouponApplyResult.Rejected rejected = new CouponApplyResult.Rejected(errorCode);
        idempotencyRepository.completeKey(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd, rejected);
        return rejected;
    }
}
```

### 7.4 智能体交付自检门禁与 AGENTS.md 挂载模板

1. **[AGT-06]【强制】** `[全版本]` **AI 编码交付前的 8 项强制闭环自检（Definition of Done）**：
   八项是交付检查类别，不要求每个任务都展开全部类别。按本次改动的影响面核对适用项，未受影响的类别标记“不适用”，受环境、权限或依赖限制的类别标记“未验证”。项目已有必跑 CI 门禁仍须执行，不能因影响面分级豁免。
   1. **版本与包命名空间合规**：确认符合目标 `<release>` 基线（未在 `[JDK 8]` 用高版本 API，未在 `[JDK 21]` 误用 `_` / `ScopedValue` / `Gatherers`，未开启 `--enable-preview` 或孵化模块，未混淆 Java SE `javax.*` 与 Jakarta EE `jakarta.*` 及 Boot 3/4 差异）；
   2. **金额、时间与空安全**：精确金额无 `double` 路径、除法带显式舍入模式、比较用 `compareTo == 0`、分摊总额守恒、逐行不超上限；应用与领域层从注入的 `Clock` 取当前时间，最终核销有效期由数据库权威时间裁决；集合返回值无 `null`；
   3. **并发、锁与事务一致性**：按 `[CON-08]` 区分 Redis/外部租约锁包事务、PostgreSQL 事务内获取的 xact 锁与绑定物理连接的会话锁。核对 `@Transactional` 全异常回滚、无同类自调用、**事务内零外部网络 I/O**；扣减与状态变更使用条件更新并按预期校验更新行数（单行期望 `== 1`）；关键事件走同事务 Outbox。涉及持久任务、外部写或批处理时，分别核对 `[CON-11]` 失权拒写、`[TXN-06]` 未知结果核验与 `[TXN-07]` 资源预算和进度缺口；
   4. **资源、编码与区域中立**：局部流与目录流置于 `try-with-resources`；编解码显式 `StandardCharsets.UTF_8`；机器文本显式指定协议区域，中立格式用 `Locale.ROOT`（未用 `formatted` 拼协议数字）；无生吞 `InterruptedException`；
   5. **安全与日志红线**：从可信上下文取身份防 IDOR；全网段（含 `0.0.0.0/8`、`100.64.0.0/10`）防 SSRF；上传/解压防软链接与压缩炸弹；敏感对象覆写 `toString()` 脱敏；预期业务拒绝记 `WARN` 且底层无重复记录后重抛。周期任务在最外层按 `[CON-10]` 处理；
   6. **代码美感与最小变更**：导入语句符合 `[FMT-02]`（生产代码零通配符导入，测试静态通配导入按该条白名单检查），无注释掉的废弃代码，核对 `[AGT-09]` 阈值及行数例外审批证据，无机械拆分，未顺手重排无关存量代码；
   7. **单测与契约测试覆盖**：新增逻辑、边界/异常/越权/并发重放分支已补齐对应代际 JUnit Jupiter + AssertJ 测试。按 `[TST-07]` 报告时序或故障命中证据、独立预期和最终数据及外部结果。可复现缺陷须给出修复前后回归结果，未验证的场景单列。
   8. **工程门禁实跑验证**：使用项目自带 Wrapper 执行校验与测试生命周期 `./mvnw verify`（或 `./gradlew check`；使用 Spotless `apply` 时，PR 增量任务可配 `<ratchetFrom>` 按变更文件筛选；主分支推送和定期主干检查另跑全量检查，并在提交前审阅整文件 Diff；存量未配齐插件的模块执行 `./mvnw test`），区分“实跑通过”与“环境受限未验证”，严禁将未运行的检查谎报为通过。

   **读取证据。** 高风险、版本升级、公共契约、门禁、事务、安全或用户要求留证时，记录实际读取的手册版本、Skill、路由、切片小节、规则 ID、治理依据、构建文件、实际命令与结果、扫描范围及未验证项。提交和 SHA 只填工具或脚本实测值，取不到写“宿主未提供”，禁止推测。模板见 `docs/ai-governance.md`。

   **开发、审核与验收。** 开工确定目标、支持范围、排除项、基线与候选修订、授权和各阶段通过条件。验收期间固定口径，变更须写清依据、影响和重验范围。审核默认只读。

   * 提炼业务不变量、权威数据、决策归属、状态转换、事务边界和恢复责任。从真实入口按风险覆盖正常、非法输入、权限不足、重复、并发、乱序、超时、中断、部分成功和恢复。真实组件行为须用隔离的真实依赖验证，证明故障或竞争确实发生。
   * 依据契约独立确定预期，核对终态及副作用，必要时直查持久数据、文件、回执和审计。禁止用被测代码算预期，或只凭返回成功、日志、空队列、构建或测试数量判定结果。
   * 首轮集中反馈，按根因给稳定编号，区分实测缺陷、静态可证明缺陷、强制规范偏差、模型或测试偏差、存量债务、未验证项、环境缺项和建议。逐项列依据、触发、实际与预期、影响、证据位置、修复目标和关闭条件。推测不作缺陷，无发现直说。
   * 先留失败用例，再验原反例、正常对照及受影响链路。同一根因连续两次修复仍未通过时，停止重复提交整份问题清单，复核判据和两次修复的差异，给出最小复现，查状态归属、重复裁决和边界设计。连续漏检分支时集中查状态组合。禁止堆补丁、按行数机械拆分或降低门禁。
   * 通过即关闭。默认一次完整初审、一次定向复审。只复核未结项、实际差异、受影响依赖和必要回归。仅相关实现或条件变化、证据失效或具体新反例可重开，说明原结论、证据、影响与关闭判据。重大新风险单列，建议和无关债务不阻塞。轮数不能代替验收。
   * 分开判定开发验证、测试部署、环境验收和正式发布。部署后证据不前置。授权内补齐工具、环境、数据或脚本并复测，禁止降载、放宽断言、跳检或替换候选制造通过。只阻断受已证实缺陷或当期必要条件缺失影响的步骤，写清恢复条件和下一步，继续独立工作。不额外授权部署、付费、对外发送或删除数据。
   * 结论绑定候选、产物、环境，区分独立实测、他人记录和静态判断，分列通过、失败、未执行、不适用和剩余风险。缺证只要求补证，必要证据不全不得宣称完成。条件满足即结案。

2. **[AGT-07]【推荐】** `[全版本]` **业务微服务仓库 `AGENTS.md` / `CLAUDE.md` 标准挂载模板**：
   ```markdown
   # Java Engineering Rules (Lingxiao Standard)

   1. 本仓库所有开发、重构与 Code Review 遵循《现代 Java 开发手册（凌霄版）》(`现代 Java 开发手册（凌霄版）.md`)：其中【强制】条款必须 100% 满足，【推荐】条款偏离须在代码注释或 ADR 中说明原因。
   2. 动笔前必须先按手册 Step-0 与 `[AGT-04]` 读取当前模块的 `pom.xml` / `build.gradle.kts`，锁定目标 Java `<release>` 版本、Spring Boot 代际（2.7 / 3.x / 4.x）与既有依赖，严禁盲猜语法版本或擅自新增三方依赖。
   3. 严守核心工程红线：可信上下文取身份防越权（`[SEC-06]`）、事务外执行远程 I/O（`[TXN-01]`）、条件更新校验影响行数与持久幂等（`[TXN-04]`/`[TXN-05]`）、局部最小化变更（`[AGT-03]`）及 AI 反模式黑名单（`[AGT-08]`）。
   4. 交付前按 `[AGT-06]` 运行模块已配置的构建与测试任务（如 `./mvnw verify` 或 `./gradlew check`），如实报告执行结果与未验证项。
   ```

### 7.5 AI 反模式黑名单、量化护栏、生成前决策表与交付模板

1. **[AGT-08]【强制】** `[全版本]` **AI 23 条高频反模式黑名单（Code Review 命中任一即打回重改）**：

| # | ❌ AI 高频反模式 / 坏味道 | ✅ 合规标准写法 | 关联规则 |
| :--- | :--- | :--- | :--- |
| 1 | 在 `@NullMarked` 内部领域层反复套写防御式 `if (x != null)` | 信任边界一次性校验，内部直接按非空契约编写 | `[CTL-04]` / `[NUL-04]` |
| 2 | 用 `Optional.ofNullable(x).ifPresent(...)` 替代简单 `if`；或 `.orElse(null)` 后再判空 | 局部直接写 `if (x != null)`；跨层 `Optional` 用 `map/orElseGet` 或 `isPresent/isEmpty` 守卫分支 | `[NUL-04]` |
| 3 | 底层 `catch (Exception e) { log.error(...); throw e; }` 导致重复日志 | 底层带业务上下文重抛，边界统一记录一次 | `[LOG-04]` |
| 4 | `catch (Exception e) { throw new RuntimeException(e); }` 裸抛无语义异常 | 转译为携带枚举错误码的领域异常或基础设施异常 | `[EXC-02]` / `[ERR-02]` |
| 5 | `catch (InterruptedException e)` 仅打日志吞掉中断 | 先 `Thread.currentThread().interrupt()` 再转译退出 | `[EXC-04]` |
| 6 | 使用 `@SneakyThrows` 藏匿受检异常；字段上贴 `@Autowired` | 显式声明或受控转译异常；统一 `private final` 构造器注入 | `[DOP-10]` |
| 7 | 为唯一实现的内部 Service 机械生成 `IXxxService` + `XxxServiceImpl` | 直接定义具体类 `XxxApplicationService` | `[DOP-08]` |
| 8 | 在 `record` 上贴 `@Data` / `@Setter`；或给 2–3 个字段的 `record` 滥加 `@Builder` | 删掉冲突注解；少量组件直接使用规范构造器 | `[DOP-02]` / `[AGT-05]` |
| 9 | 在 `stream().forEach(...)` 中往外部 `ArrayList` 塞元素 | 使用 `map/filter` + `.toList()`（21+）或 `Gatherers`（25） | `[COL-06]` / `[COL-08]` |
| 10 | 用 `"%.2f".formatted(x)` 拼签名/报文；调用无参 `LocalDateTime.now()` | `String.format(Locale.ROOT, ...)`；`LocalDateTime.now(clock)` | `[RES-04]` / `[TIM-06]` |
| 11 | `new BigDecimal(0.1)`；`divide` 漏写舍入模式；值对象构造器私自 `HALF_UP` 或 `stripTrailingZeros` | 字符串或整数分构造；显式协议舍入模式；`UNNECESSARY` 锁标度 | `[NUM-02]` / `[DOP-03]` |
| 12 | `ScopedValue.where(...)` 丢弃返回值；调 `ScopedValue.orElse(null)`；公开身份 Key 或绑定入口 | 链式调 `.run/.call`；用 `orElseThrow` 或非空哨兵；私有化 Key 与绑定入口 | `[CON-04]` |
| 13 | 对同一模块内的 `sealed` 类型手写 `default -> throw` 掩盖新增分支提醒 | 删除 `default`，让 `javac` 编译期强制穷尽检查 | `[DOP-04]` |
| 14 | 接口入参/出参用 `Map<String, Object>`、`JSONObject`，或采信客户端传入的 `buyerId` | 按 `[AGT-05]` 选型（21+ 用 `record`，8 用强类型类）；从可信上下文取当前认证主体 | `[DOP-01]` / `[SEC-06]` |
| 15 | 20 行短方法内堆砌 `// 1. 校验参数`、`// 2. 查询数据` 等复述型废话注释 | 删除废话注释，仅对非显而易见的业务背景解释 Why | `[CMT-03]` |
| 16 | 事务内调远程 RPC / 发 MQ、提前释放外部锁或在自动提交语句里取 xact 锁 | 外部只读前置，可靠事件写 Outbox。Redis/外部租约锁包住事务，PostgreSQL xact 锁在业务事务内获取并自动释放，会话锁在同一物理连接配对释放 | `[TXN-01]` / `[CON-08]` |
| 17 | “先 `SELECT` 余量/状态 -> Java 计算 -> 无条件 `UPDATE`”；忽略 Mapper 更新返回值 | SQL `WHERE` 带余量/状态/有效期/版本号条件更新，并按预期校验返回行数 | `[TXN-04]` |
| 18 | MyBatis `UPDATE` / `DELETE` 把主键或租户定位条件包进 `<if>` 标签 | 核心定位条件必须写为静态 SQL，空 `IN` 列表前置在 Java 拦截 | `[SQL-05]` |
| 19 | 向经典 SLF4J 传 `log.debug("{}", (Supplier<?>) () -> ...)` | 使用 `if (log.isDebugEnabled())` 或 SLF4J 2 `log.atDebug()` | `[LOG-02]` |
| 20 | 在 Spring Boot 4 写已移除的 `@MockBean` 或无过渡依赖写 Jackson 2；或幻觉 `jakarta.sql.DataSource` | Boot 4 用 `@MockitoBean` 和 BOM 默认 Jackson 3，存量 Jackson 2 隔离适配。Java SE 保留 `javax.sql.*` | `[AGT-01]` / `[TST-05]` / `[TST-06]` |
| 21 | 未经允许私自往 `pom.xml` 引入 Hutool / Fastjson / Commons Lang3 | 严格复用 JDK 标准库与工程既有依赖 | `[AGT-01]` |
| 22 | 为假设中的变体堆叠 `Strategy + Factory + Abstract` 三层结构 | 按实际调用需求提取契约。已有两个实现时可定义共用接口 | `[AGT-02]` / `[DOP-08]` |
| 23 | 生产代码用 `Thread.sleep` 等待异步结果；单测用 `Thread.sleep` 拼凑时序 | 生产用回调/信号量/退避调度器，单测用有超时的完成信号或 Awaitility 轮询 | `[TST-03]` |

2. **[AGT-09]【强制】** `[全版本]` **量化代码复杂度唯一权威护栏**（可同步配置至团队 Sonar Quality Profile 与 Checkstyle）：

| 度量维度 | 上限（仅方法与文件行数可按下文评审） | 超限重构手段与对应静态规则 |
| :--- | :--- | :--- |
| **单方法非空非注释代码行** | **80 行**（包含声明和结束大括号所在行。新方法目标 ≤ 40 行） | 按独立业务子步骤提炼具名私有方法（Sonar `java:S138`） |
| **业务方法形参个数** | **5 个**（Spring 构造器依赖注入不计入；依赖过多按职责拆类） | 聚合封装为高内聚命令/上下文对象（Sonar `java:S107`） |
| **控制流嵌套深度** | **3 层** | 卫语句前置早返回、提取子谓词方法（Sonar `java:S134`） |
| **方法认知复杂度** | **15** | 消除循环套分支、采用箭头 `switch ->` 或表驱动（Sonar `java:S3776`） |
| **嵌套三目运算符** | **0（严禁嵌套）** | 拆分为清晰的 `if-else` 或 `switch` 表达式（Sonar `java:S3358`） |
| **Lambda 表达式非空非注释代码行** | **5 行**（包含起止行） | 提炼为具名私有方法并通过方法引用或单行调用委托（Sonar `java:S5612`） |
| **公开方法布尔开关参数** | **0（禁止 `boolean isAdmin` 切分支）** | 拆分为两个语义明确的独立公开方法（Sonar `java:S2301`） |
| **单文件非空非注释代码行（LOC）** | **500 行**（Checkstyle `FileLength` 统计物理行，不能替代有效行校验） | 按单一职责原则拆分为独立协作类（Sonar `java:S104`） |

**行数例外须逐项评审**。超限时审查职责内聚性、独立变更原因、事务边界、状态管理、依赖和可测试性。若混合了独立业务职责、资源生命周期或失败恢复机制，按真实职责重构。例如任务调度、领取、巡检修复和审计结算各有独立变更与恢复需求，不得整体豁免或拆成 `Service1`、`Service2`。

只有职责单一、结构规律且拆分会明显增加维护成本时，才可为具体方法或文件申请行数例外。例如枚举或常量映射、协议适配、固定报文、重复字段转换、声明式配置、规则注册和生成代码均需逐项判断。评审记录须包含对象、实测行数、拆分代价、验证证据、批准人及复审条件。范围或依据变化时重新评审。未批准仍按原上限执行，禁止放宽全局阈值。例外仅限获批的行数项，不豁免形参、嵌套、认知复杂度、Lambda、事务、并发、安全及其他要求。

3. **[AGT-10]【强制】** `[全版本]` **生成前架构分工决策表（同一约束只在一层表达，禁止跨层重复堆砌）**：
   * **三层数据校验职责切分**：
     * **协议格式约束**（HTTP 必填、字段长度、格式正则） -> 当 `adapter` 定义独立 HTTP Request DTO 时由 `@Valid` + Bean Validation 注解（Boot 3/4 用 `jakarta.validation.*`，存量 Boot 2.7 用 `javax.validation.*`）拦截；当入口直接构造自校验 `Cmd` 时在 `Cmd` 构造器中一次性完成（**同一字段的同一约束在 Request DTO 与 Cmd 之间只选一处执行，严禁双层重复写两遍**，失败统一映射 `A` 类 `400`）；
     * **领域模型自洽不变量**（金额非负、起止时间顺序、不可变集合拷贝、非空契约） -> **`[JDK 21+]` `record` 紧凑构造器 / `[JDK 8]` 构造器与聚合根方法**。调用方输入导致的违例映射 `A` 类 `400`；本系统计算或持久化状态损坏归 `B`，下游返回值违反其契约归 `C`（见 `[ERR-02]`）；
     * **依赖持久态的动态业务规则**（归属权、库存余量、券未核销与有效期、状态机前置状态） -> **`application` 编排层短事务内**联合查询与条件更新。预期前置条件未满足映射 `A` 类 `404` / `409` / `422`；异常更新行数按 `[TXN-04]` 回滚，故障按 `[ERR-02]` 判责。
   * **循环 vs Stream vs 批处理选型**：无副作用纯内存映射/过滤/聚合 -> `Stream`；需提前 `return`/`break`、抛受检异常或复杂状态累积 -> 增强 `for` 循环；需要访问 DB、Redis 或 RPC 时，消除可避免的 N+1，按 `[TXN-07]` 评估批量读取、必要的逐项写入和恢复进度。

4. **[AGT-11]【推荐】** `[全版本]` **复杂任务结构化交付摘要模板**（涉及跨模块、资金/并发/事务或安全敏感改动时，推荐 AI 按以下精简清单输出交付摘要，日常微调可免除）：
   ```markdown
   ### 变更与合规核验摘要
   - **目标基线**：`[JDK 21]` / Spring Boot 4.0.x（依据：`pom.xml` `<release>21</release>`）
   - **命中关键规约**：`[SEC-06]` 可信上下文取身份、`[TXN-01]` 事务外查询、`[TXN-04]` 条件更新核销
   - **人工类红线自查**：事务内零远程 I/O ✅ | 按 `[CON-08]` 核对实际锁类型与事务顺序（本例未用锁） | 更新影响行数已校验 ✅ | 无生吞中断与重复错误日志 ✅
   - **验证命令与结果**：`./mvnw verify` -> BUILD SUCCESS（新增单测 6 个全部通过；集成环境未连接真实 MQ，Outbox 投递器待流水线 IT 验证）
   ```

---

## 附录：可执行规则字典与自动化门禁映射表

由于传统 `p3c` 插件底层 AST 解析器无法解析 `record`、`sealed`、模式匹配及 JDK 25 新语法，《凌霄版》统一采用 **Spotless + PMD 7.x（7.16 起） + Error Prone / NullAway + ArchUnit + SonarQube** 构建分级门禁。下表列出已映射自动检查器的核心规约及其真实检测边界（标注 **`编译`** / **`静态`** / **`架构`** / **`运行期`** / **`人工`**；未列入下表的其他强制条款均属专项单测与人工审查闭环项）：

| 关联规约 ID | 检查内容摘要 | 版本基线 | 对应规则键 / 工具配置与真实覆盖边界 | 门禁类型 |
| :--- | :--- | :--- | :--- | :--- |
| **`[FMT-01]` ~ `[FMT-04]`** | 缩进、折行、导入、文本块与增量排版 | `[全版本]` / `[JDK 21+]` / `[JDK 25]` | Spotless 锁定 `palantir-java-format` 及 `PALANTIR` 风格（本文样例使用 2.103.0），PR 增量任务可按变更文件应用 `ratchetFrom`，主分支推送和定期主干检查执行全量检查。生产源码启用 `forbidWildcardImports`，目标 25 另启用 `forbidModuleImports`。Maven 将主源码和测试源码分别配置 Spotless `check`，都绑定到 Maven 的 `verify` 阶段。仅在限定为测试源码的执行中设置 `path=*`、`step=forbidWildcardImports`，`shortCode` 精确匹配 `[FMT-02]` 允许的每条完整静态导入语句。120 列硬上限及文本块适用性另行检查 | 静态 + 人工 |
| **`[SDK-02]`** | Spring Boot 3/Jackson 2 与 Boot 4/Jackson 3 适配层隔离、通道绑定唯一并以历史报文验证迁移 | `[全版本]` | 独立 starter/adapter 与 BOM 核对；Mapper 唯一性、历史样本兼容性和失败即显式由启动检查、集成测试与审查覆盖 | 启动 + 集成 + 人工 |
| **`[NUM-02]`** | 严禁 `new BigDecimal(double)`；协议精度与舍入校验 | `[全版本]` | `java:S2111`（拦截 `double` 构造；舍入时点与 `toPlainString` 靠单测与审查） | 静态 + 人工 |
| **`[NUM-06]`** | 使用 `Math.clamp` 替代手工嵌套 `Math.min/max` 及区间校验 | `[JDK 21+]` | `java:S6885`（替换建议）、`java:S6913`（区间上下界翻转检测） | 静态 |
| **`[VAR-01]`** | 仅在局部类型自解释且不属于禁用场景时使用 `var` | `[JDK 21+]` | `java:S6212` 仅提示候选位置，如对 `int i = 0` 建议 `var`，按本手册保留显式类型 | 静态 + 人工 |
| **`[VAR-02]`** | 未使用的 `catch` 异常参数改用未命名变量 `_` | `[JDK 25]` | `java:S7467`（注：`S7466` 仅检查已写未命名变量的 `var` 声明） | 静态 |
| **`[DOP-04]` / `[DOP-05]`** | `instanceof` 类型模式匹配与 Record Pattern 解构 | `[JDK 21+]` | `java:S6201`、`java:S6878`；`sealed` 无 `default` 穷尽检查由 `javac` 保障 | 编译 + 静态 |
| **`[DOP-10]`** | 禁字段注入；禁用 `@SneakyThrows` / `@Data` 等高危 Lombok 注解 | `[全版本]` | `java:S6813`（字段注入）；新建工程根目录 `lombok.config` `flagUsage = error` | 编译 + 静态 |
| **`[NUL-02]` / `[NUL-04]`** | 基于 `@NullMarked` + `@Nullable` 的编译期零开销空指针拦截 | `[JDK 21+]` | `Error Prone` + `NullAway`（配 `-XDcompilePolicy=simple` 与单参数 `-Xplugin:ErrorProne ...`） | 编译 |
| **`[TIM-02]` / `[TIM-06]`** | 禁周年 `YYYY`；禁业务代码调用无参 `LocalDate(Time).now()` | `[全版本]` | **`java:S3986`**（`YYYY`）；`ArchUnit` 封禁无参 `now()` 调用 | 静态 + 架构 |
| **`[COL-06]`** | 只读流收集使用 `Stream.toList()` | `[JDK 21+]` | `java:S6204` | 静态 |
| **`[COL-07]`** | 倒序遍历与只读倒序使用 `SequencedCollection.reversed()` | `[JDK 21+]` | `java:S6876`、`java:S6877` | 静态 |
| **`[COL-08]`** | 自定义顺序流聚集器使用 `Gatherer.ofSequential()` | `[JDK 25]` | `java:S7481` | 静态 |
| **`[CON-01]` / `[CON-02]`** | 阻塞任务迁移虚拟线程；禁设虚拟线程守护/优先级；JDK 21 防 `synchronized` 钉死 | `[版本分级]` | `java:S6881`、`java:S6901`；`[JDK 21]` 启用 `java:S6906`（不覆盖 JDK 25 `native` 阻塞） | 静态 + 人工 |
| **`[CON-10]` / `[EXC-01]`** | 周期任务按异常类型处理，禁捕 `Throwable` | `[全版本]` | PMD `AvoidCatchingThrowable` 检查捕获类型，`PreserveStackTrace` 辅助检查异常链。`Error` 捕获位置、可恢复性和异常完成由评审及 `PeriodicTaskTest` 确认 | 静态 + 测试 + 人工 |
| **`[CON-11]` / `[TST-07]`** | 失权拒写、接管恢复及测试时序证据 | `[全版本]` | 让旧执行者在新代提交后恢复，核验受影响行数和持久结果。另测到期、重启和故障注入 | 测试 + 人工 |
| **`[CON-04]`** | 严禁丢弃 `ScopedValue.where` 载体；私有化身份 Key 与绑定入口；禁 `orElse(null)` | `[版本分级]` | `java:S8432`（需新版 SonarJava 插件）；`ArchUnit` 禁公开 `ScopedValue` 字段（绑定入口靠审查） | 静态 + 架构 + 人工 |
| **`[CTL-01]` ~ `[CTL-03]`** | 认知复杂度 ≤ 15、嵌套 ≤ 3 层、箭头 `switch ->`、防穿透、防正则 ReDoS | `[全版本]` / `[JDK 21+]` | `java:S3776`、`java:S134`、`java:S6880`、`java:S6208`、`java:S128`、`java:S5852`；箭头语法偏好、输入长度上限及正则在具体输入下的耗时由评审或专项测试核验 | 静态 + 人工 |
| **`[CMT-04]`** | 严禁提交被注释掉的大段废弃代码 | `[全版本]` | `java:S125` | 静态 |
| **`[EXC-02]` / `[EXC-04]`** | 严禁创建异常不抛出；严禁吞没 `InterruptedException` | `[全版本]` | `java:S3984`、`java:S2142` | 静态 |
| **`[RES-01]` / `[RES-04]`** | 局部独占资源置于 `try-with-resources` 关闭；显式指定协议区域，中立格式用 `Locale.ROOT` | `[全版本]` | `java:S2093`（推荐 TWR）、PMD `CloseResource`、可用时的 `java:S2095`（查未关闭）；PMD `UseLocaleWithCaseConversions`（仅覆盖大小写，格式化靠审查） | 静态 + 人工 |
| **`[LOG-05]`** | 外部不可信输入写日志防 CRLF 注入 | `[全版本]` | `javasecurity:S5145`（需包含安全污点分析引擎的 Sonar 版本）+ JSON 编码器 | 静态 |
| **`[ARC-01]` / `[DOP-09]`** | 分层依赖与部署、事务边界决策；RPC 出参 DTO 禁用裸 `enum` | `[全版本]` | `ArchUnit` 四层依赖单测，部署与事务边界由评审判断（RPC 出参裸 `enum` 按契约包扩展规则或靠审查） | 架构 + 人工 |
| **`[SQL-05]`** | 阻断动态条件蒸发导致的无 `WHERE` 全表更新/删除 | `[全版本]` | MyBatis-Plus `BlockAttackInnerInterceptor` + Mapper 切片单测 | 运行期 + 人工 |
| **`[SQL-06]`** | 数据库方言差异显式适配、能力矩阵与真实集成验证 | `[全版本]` | Dialect/Repository 适配、迁移脚本核对、目标数据库集成测试 | 人工 + 集成 |
| **`[TXN-01]`** | 严禁同类不兼容传播属性自调用；严禁事务内远程 I/O | `[全版本]` | `java:S2229`（仅覆盖部分自调用）；代理回滚与零远程 I/O 靠集成测试与审查 | 静态 + 人工 |
| **`[TXN-04]` / `[TXN-05]` / `[CON-08]`** | 原子条件更新与行数校验、持久幂等、Outbox 投递、各类锁的事务顺序与连接归属 | `[全版本]` | 并发竞争集成测试 + `[AGT-06]` 自检闭环 | 人工 |
| **`[TXN-06]` / `[TXN-07]`** | 外部写入核验与有界批处理 | `[全版本]` | 在外部成功、本地未登记时中断并恢复。测参数展开上限、首项失败和跨页重试。静态规则无法确认业务结果 | 测试 + 人工 |
| **`[SEC-01]` ~ `[SEC-06]`** | 防 SQL 注入、防路径穿越/软链接、强随机数与加密算法、零硬编码密钥、防越权与全网段防 SSRF | `[全版本]` | `java:S2077`、`javasecurity:S2083`（污点分析）、`java:S2245`、`java:S4790`、`java:S5547`、`java:S5542`、`java:S2068`、`java:S6418` + 安全边界单测 | 静态 + 人工 |
| **`[AGT-09]`** | 方法行数 ≤ 80、参数 ≤ 5、禁嵌套三目、Lambda ≤ 5 行、单文件 LOC ≤ 500 行 | `[全版本]` | `java:S138`、`java:S107`、`java:S3358`、`java:S5612`、`java:S2301`、`java:S104`。方法与文件行数例外须逐项评审，其他限制不变 | 静态 + 人工 |

### 工程接入执行标准

1. **[GATE-01]【强制】** `[全版本]` **门禁真实性与闭环登记原则**：
   * **核对源码版本和实际生效的 Quality Profile**。构建时按模块声明目标源码版本（`8`、`11`、`17`、`21` 或 `25`）。SonarQube 按项目和语言绑定方案，同一项目下的 Java 模块共用一份方案。需要不同方案时拆为独立分析项目。`sonar.java.source` 不会激活规则。
   * **导入后核对导出的规则键、优先级与阈值**。即使 Restore 报告零失败，分析器仍可能跳过不支持的规则。缺项须登记并补充相应检查，如资源关闭检查、日志与文件路径的边界测试和评审。首次扫描应同时检查实际问题清单和 Quality Gate，默认新代码门禁通过不能证明存量代码没有问题。
   * **本地与 AI 增量门禁执行**：Spotless 在 PR 增量任务中可用 `<ratchetFrom>origin/main</ratchetFrom>` 按变更文件控制格式化范围，主分支推送和定期主干检查必须另跑全量检查（应用后仍须核对文件 Diff）；PMD、NullAway、ArchUnit 与单测统一绑定至构建验证阶段（Maven `./mvnw verify` / Gradle `./gradlew check`），防止 `pmd:check` 先于编译执行缺失类型字节码；
   * **行数例外处理**。保留 `java:S138` 与 `java:S104` 原阈值和扫描结果。仅对 `[AGT-09]` 审批记录覆盖的具体命中按项目流程处置并复跑门禁。禁止用全局排除或关闭规则替代审批，审批不替代 CI 通过。
   * **CI 硬阻断准则**：流水线执行项目 Wrapper 的验证生命周期（Maven `./mvnw verify` 或 Gradle `./gradlew check`），由已绑定任务执行 Spotless、PMD 等只读检查，并检查 Sonar 新代码质量门禁（New Code Quality Gate）——新增代码凡触发 **Blocker / Critical**（SonarQube MQR 多维模式下对应 **Blocker / High**）问题，一律阻断合并。命中已配置且确认违反【强制】条款的新增问题也必须阻断，不因其低于质量门禁级别而豁免。必跑门禁被跳过或无报告时阻断合并。静态工具未覆盖的【强制】要求由专项测试与评审验收。
