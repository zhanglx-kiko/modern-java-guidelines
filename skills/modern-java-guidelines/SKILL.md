---
name: modern-java-guidelines
description: 编写、重构、迁移或审查 Java 与 Spring Boot 代码时遵循《现代 Java 开发手册（凌霄版）》v2.4.1，覆盖 JDK 8、21、25 版本分级语法（含 JDK 11/17 过渡降级白名单）、JSpecify 空安全、面向数据编程（record/sealed）、虚拟线程与 ScopedValue、BigDecimal 金额精度、MySQL 事务与 Outbox 一致性、安全红线及 23 条 AI 反模式黑名单。Use when working on .java, pom.xml, build.gradle, build.gradle.kts, MyBatis XML, Java code review, JDK or Spring Boot upgrades, or static gate setup.
license: Apache-2.0
---

# Modern Java Guidelines（凌霄版 v2.4.1）

在 Java 工程中编写、重构、迁移或审查代码时，按目标编译基线与分层边界执行《现代 Java 开发手册（凌霄版）》v2.4.1。按需加载 `references/` 下与当前任务相关的章节，避免一次性读取全部参考文件。

## 工作流程

### 1. 修改前探针（Step-0 Protocol）

动笔前必须先确认工程真实基线，严禁凭宿主机环境盲猜语法版本：

1. **锁定模块编译与运行基线**：读取当前模块与父工程的 `pom.xml`、`build.gradle(.kts)`、`gradle-wrapper.properties` 和 `.java-version`，确认目标字节码版本（主力代际 `8`、`21` 或 `25`，以及过渡期 `11` 或 `17`）、Spring Boot 版本（`2.7`、`3.x` 或 `4.x`）及既有依赖。未经明确批准不得新增第三方依赖（如 Hutool、Fastjson、Commons Lang3、Guava）。
2. **确认分层与外部契约**：识别待修改类所属分层（`adapter` / `application` / `domain` / `infrastructure`）。对已向外部进程或依赖方发布的 HTTP/RPC/MQ 契约及二方包，按 `[DOP-09]` 保持向后兼容，未经批准不得修改路径、字段名或错误码。
3. **跨代语法与包名硬边界**：
   - **全版本禁令**：任何版本均禁止使用已撤回或仍处于预览/孵化阶段的特性（如 `STR."..."`、`StructuredTaskScope`、`StableValue`）。`[全版本]` 通用规约同时覆盖主力代际（`8` / `21` / `25`）与过渡期（`11` / `17`）工程。
   - **主力代际边界**：`JDK 8` 禁用 `var`、`record`、`List.of`、`Stream.toList()`；`JDK 21` 禁用未命名变量 `_`、`ScopedValue`、`Gatherers`；`JDK 25` 使用 `ScopedValue.where(...)` 必须链式调用返回载体的 `.run(...)` 或 `.call(...)`，严禁调用会抛 `NullPointerException` 的 `ScopedValue.orElse(null)`。
   - **过渡期 `JDK 11 / 17` 降级白名单**：一律以 `[JDK 8]` 规约为底线，仅白名单放行对应版本已转正原语——`JDK 11+` 放行 `var`、`List/Set/Map.of`、`List/Set/Map.copyOf`、`Optional.isEmpty`、`Optional.orElseThrow()`、`String.isBlank/strip`、`Collection.toArray(IntFunction)`、`HttpClient`；`JDK 17` 额外放行文本块 `"""`、`record`、`sealed`、`instanceof` 类型模式、箭头 `switch ->`、`Stream.toList()`。严禁在 `JDK 17` 中使用 `HashMap.newHashMap(n)`（19+）、`Math.clamp`（21+）、`SequencedCollection`（21+）、`switch` 类型/Record 模式解构与 `case null`（21+）及虚拟线程（21+）。
   - **Spring Boot 包命名空间**：Boot `2.7` 的 Servlet、Bean Validation、JPA、JTA 使用 `javax.*`；Boot `3.x` / `4.x` 使用对应的 `jakarta.*`。Java SE 自带包（`javax.sql.*`、`javax.crypto.*`、`javax.net.ssl.*`、`javax.transaction.xa.*`）在所有版本均保留 `javax.*`，严禁幻觉出 `jakarta.sql.*`。Boot `4.x` 使用 `@MockitoBean` 及 Jackson 3（核心包 `tools.jackson.*`，注解仍为 `com.fasterxml.jackson.annotation.*`）。

### 2. 核心强制红线（冲突裁决优先级从高到低）

当不同诉求发生冲突时，依次优先满足：**安全与权限红线 > 资金精度、幂等与事务一致性 > 目标版本编译与二进制兼容 > 其他【强制】条款 > 【推荐】条款 > 存量代码局部历史风格**。

- **安全与权限（`[SEC-01]` ~ `[SEC-06]`、`[SQL-05]`）**：只从可信认证上下文获取操作者身份，严禁采信客户端传入的 `userId`、`buyerId`、`tenantId`（防 IDOR）；严禁拼接 SQL，MyBatis `UPDATE`/`DELETE` 严禁将主键或租户核心定位条件包入动态标签；安全敏感随机值必须使用 `SecureRandom`（`[SEC-04]`）；敏感模型必须重写 `toString()` 脱敏（`[SEC-05]`）。
- **金额与数值（`[NUM-02]` ~ `[NUM-05]`）**：严禁 `new BigDecimal(double)`；比较数值相等用 `compareTo == 0`；`divide` 显式传入协议标度与 `RoundingMode`（需求未明确时先向用户确认）；金额转文本传输、入库或参与验签统一用 `toPlainString()`；相同包装类型比较用 `Objects.equals`；溢出敏感整数运算用 `Math.*Exact`。
- **时间与区域（`[TIM-01]` ~ `[TIM-06]`、`[RES-04]`）**：新业务代码禁用 `Date`、`SimpleDateFormat`、`ZoneId.systemDefault()`，严禁误用周历年 `YYYY`；业务代码通过构造器注入 `java.time.Clock` 并调用 `now(clock)`，禁用无参 `now()`；显式指定协议要求的区域，区域中立格式和大小写转换用 `Locale.ROOT`，英文日期名称用 `Locale.ENGLISH`，严禁用 `String.formatted(...)` 拼接协议数字。
- **数据模型与空安全（`[NAM-03]`、`[DOP-02]` ~ `[DOP-10]`、`[ARC-02]`、`[NUL-01]` ~ `[NUL-04]`）**：布尔字段与 `record` 组件严禁加 `is` 前缀；集合/数组返回值严禁返回 `null`；在 `JDK 21` 及以上版本，新建 Req/Resp/Cmd/Qry/DTO/VO/Event 默认用 `record`，集合组件在紧凑构造器中用 `List.copyOf` 防御拷贝（过渡期 `JDK 17` 可按白名单使用 `record`）；禁用 Lombok `@Data`、`@SneakyThrows`、`@Cleanup`、`val`、`@Synchronized`（`[DOP-10]`），禁用 `@Autowired` 字段注入（`[DOP-10]`）与核心业务 `BeanUtils.copyProperties`（`[ARC-02]`）。
- **集合、并发、锁与事务（`[COL-09]`、`[CON-01]` ~ `[CON-10]`、`[TXN-01]` ~ `[TXN-05]`、`[TST-03]`）**：在线 Web/RPC 请求链路禁用 `parallelStream()`（`[COL-09]`）；禁用 `Executors` 创建无界队列或无界线程数的平台线程池（仅豁免 `newVirtualThreadPerTaskExecutor`）；严禁用 `Thread.sleep` 等待异步结果或编排单测时序（`[TST-03]`、`[AGT-08]`）；事务开始前限时获取分布式锁。提交或回滚完成后，在 `finally` 中原子校验持有者并解锁（`[CON-08]`）。使用 `@Transactional(rollbackFor = Exception.class)`，无同类自调用，**事务内零远程 HTTP/RPC/MQ I/O**（`[TXN-01]`）；扣减与状态流转必须使用带前置状态的 SQL 条件更新并校验影响行数（单行期望 `== 1`，`[TXN-04]`）；可靠事件写同事务 Outbox（`[TXN-05]`）。重试写入按租户、已验证操作者、操作和请求键建唯一索引，业务参数另行比对，同键异参拒绝。Java、SQL 查询与唯一索引按同样的标识符语义判等。周期任务监控 `ScheduledFuture`，仅可恢复异常可记录后继续，其他运行时异常及单独捕获的 `Error` 记录后原样重抛，禁捕 `Throwable`。
- **异常、资源与日志（`[EXC-01]` ~ `[LOG-05]`）**：禁止空 `catch` 和 `finally` 中 `return`；捕获 `InterruptedException` 若不直接上抛，必须立即 `Thread.currentThread().interrupt()` 再转译退出；禁止底层记录 `log.error` 后再重抛。异常在边界统一记录一次，周期任务最外层按 `[CON-10]` 记录后原样重抛。禁用 `System.out` 和 `printStackTrace`；局部独占流用 `try-with-resources` 关闭，文本编解码显式指定 `StandardCharsets.UTF_8`。
- **量化复杂度与最小改动（`[AGT-03]`、`[AGT-09]`、`[CTL-01]`）**：常规上限为单方法有效代码 ≤ 80 行（新方法目标 ≤ 40 行），单文件有效代码 ≤ 500 行（均不含空行与注释）；业务方法与普通构造器形参 ≤ 5 个（单构造器 Spring 组件类及显式标注 `@Autowired` / `@Inject` 的依赖注入构造器除外）；控制流嵌套 ≤ 3 层，认知复杂度 ≤ 15；零嵌套三目运算符；Lambda 体 ≤ 5 行；公开方法禁布尔开关参数；控制语句体必加 `{}`；修改存量文件仅触及任务必需代码，不顺手大面积重排无关代码。允许为两个真实实现定义共用接口，禁止为假设中的变体堆叠抽象层。资金舍入、优惠叠加、幂等或并发策略不明确时先向用户确认。
- **行数例外（`[AGT-09]`、`[GATE-01]`）** 先按职责、事务边界和恢复机制判断是否重构。只有单一职责、结构规律且拆分明显更难维护的方法或文件，才可凭实测行数、理由、验证证据、批准人及复审条件逐项例外。保留其他限制并复跑门禁。禁止机械拆分、编号分文件、添加无意义的层或接口。AI 不得自行批准、扩大或沿用已失效的例外。
- **持久化任务（`[CON-11]`）** 每次领取原子换代，保持业务幂等键不变。续租、保存进度、提交业务结果、失败处理、登记补偿、审计与确认都须在各自写事务内原子核验任务、领取者、代次、状态和适用的租约期限。失权拒写，隔离迟到的外部结果。需要自动恢复时，重启后还须能在到期时重新领取。
- **外部写入（`[TXN-06]`）** 关键操作先持久化意图或确保可发现、可重建。结果不明时按原身份核验，禁止盲重试或误删。补偿前防止归属、版本或引用并发变化。禁止只靠内存回调。使用 `REQUIRES_NEW` 时核对外层持有的连接与锁，避免相互等待。
- **有界批处理（`[TXN-07]`）** 批量读取可复用数据，消除可避免的 N+1。仅独立事务、失败隔离、逐项执行权或幂等裁决、下游无批量能力时可逐项写。限制源头读取、候选、SQL 参数、内存、并发、超时、重试和结果明细。游标只能越过连续完成或已可靠移交的工作，移交不计完成。
- **架构建议（`[ARC-01]`）** 分别评估领域、工程、部署与事务边界。需共同回滚时优先评估进程内模块与本地事务，拆服务前权衡隔离收益与补偿、对账及运维成本。

### 3. 按需查阅详细规约（Progressive Disclosure）

根据当前任务涉及的领域，只打开对应的参考文件核对完整规则编号、正反例与边界说明：

- **版本判定、分层双轨制、Maven/Gradle 工具链隔离与 Spring Boot 跨代矩阵**：阅读 [references/version-and-architecture.md](references/version-and-architecture.md)
- **命名、排版、数值金额、`var`/`_`、OOP 与 DOP（`record`/`sealed`）、JSpecify 空安全、时间 `Clock`、集合流与虚拟线程并发与持久任务执行权**：阅读 [references/coding-and-dop.md](references/coding-and-dop.md)
- **异常处理、A/B/C 三级错误码、资源生命周期、`Locale.ROOT`、SLF4J 日志与 JUnit Jupiter / AssertJ、时序及恢复测试**：阅读 [references/exceptions-logs-testing.md](references/exceptions-logs-testing.md)
- **MySQL 建表索引、MyBatis SQL 防护、短事务编排、条件更新幂等、Outbox、外部写入恢复、有界批处理与安全编码（防 IDOR/SSRF/路径穿越）**：阅读 [references/mysql-tx-security.md](references/mysql-tx-security.md)
- **项目支持范围与分阶段验收、AI 23 条高频反模式黑名单、端到端标杆样板代码、量化护栏、生成前架构分工表与 CI 门禁映射字典**：阅读 [references/ai-guardrails-and-gates.md](references/ai-guardrails-and-gates.md)

### 4. 交付前验证闭环（`[AGT-06]`）

按 `[TST-07]` 证明目标时序、接管或故障注入确实发生。断言限时等待、工作线程结果、关键中间状态、提交数据与外部效果。升级、重试与恢复须按独立预期和持久回执重放原请求。保留修复前失败、修复后通过的回归用例，报告证据及未验证项。

1. 对照 `[AGT-06]` 8 项交付清单与 `[AGT-08]` 23 条反模式黑名单逐项自检人工红线。
2. 优先使用项目自带 Wrapper 运行 `./mvnw verify` 或 `./gradlew check`（尚未配齐静态门禁的存量 Maven 模块运行 `./mvnw test`）。
3. 在回复中如实报告实际执行的验证命令与结果，明确区分“实跑通过”与“受环境限制未验证”，严禁将未执行的检查标为通过。涉及跨模块、资金、并发、事务或安全改动时，可按 `[AGT-11]` 附精简合规核验摘要。
