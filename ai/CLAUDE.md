# CLAUDE.md — Java Engineering Guidelines (Lingxiao Standard v2.4.0)

生成、重构或审查 Java 代码时，遵循《现代 Java 开发手册（凌霄版）》（`现代 Java 开发手册（凌霄版）.md`）。

## 1. 确认模块版本（Step-0）

先读取目标模块及父项目中适用的 `pom.xml`、`build.gradle(.kts)` 和 `.java-version`。确认目标 `<release>`（`8`、`21` 或 `25`；过渡期 `11` / `17` 按手册降级白名单执行）、Spring Boot 版本（`2.7`、`3.x` 或 `4.x`）和已有依赖。

- JDK 8 禁用 `var`、`record`、`List.of` 和 `stream.toList()`。
- 过渡期按 JDK 8 规约执行。`JDK 11+` 仅额外放行 `var`、`List/Set/Map.of`、`List/Set/Map.copyOf`、`Optional.isEmpty()`、`Optional.orElseThrow()`、`String.isBlank/strip`、`Collection.toArray(IntFunction)`、`HttpClient`。`JDK 17` 再放行文本块、`record`、`sealed`、`instanceof` 类型模式、箭头 `switch ->` 和 `Stream.toList()`。
- JDK 21 禁用未命名变量 `_`、`ScopedValue` 和 `Gatherers`。
- 各版本均禁用已撤回或仍在预览的特性，如 `STR."..."`、`StructuredTaskScope` 和 `StableValue`。在 JDK 25 上，认证身份 `ScopedValue` 字段须声明为 `private static final` 且绑定入口方法不得设为 `public`，使用 `ScopedValue.where(...)` 返回载体的 `run` 或 `call` 方法；`ScopedValue.orElse(null)` 会抛出 `NullPointerException`。
- 存量 Spring Boot 2.7 项目的 Servlet、Bean Validation、JPA 和 JTA API 使用 `javax.*`。Spring Boot 3.x 和 4.x 使用对应的 `jakarta.*` 包，例如 `jakarta.validation.Valid`。
- 迁移时逐项核对导入。`javax.sql.*`、`javax.crypto.*`、`javax.net.ssl.*` 和 `javax.transaction.xa.*` 属于 Java SE，各版本均保留原包名，不得引用不存在的 `jakarta.sql.*`。
- Spring Boot 3.4+ 与 4.x 使用 `@MockitoBean` / `@MockitoSpyBean`；Spring Boot 4.x 使用 Jackson 3（核心包为 `tools.jackson.*`，注解仍在 `com.fasterxml.jackson.annotation.*`）。未经批准不得新增第三方依赖。JDK 21+ 使用 inline MockMaker 时显式挂载兼容的 `-javaagent`。

## 2. 编写与审查要求

- **命名与格式（`[NAM-03]`、`[FMT-01]`、`[FMT-02]`、`[CTL-01]`）** 布尔字段和 `record` 组件禁用 `is` 前缀。用 4 个空格缩进，单行最多 120 列，不可截断的长 URL 或协议常量除外。生产代码禁用通配符导入，测试中的静态通配符导入须符合手册白名单。控制语句的执行体必须使用大括号。
- **金额与时间（`[NUM-02]` 至 `[NUM-05]`、`[TIM-01]` 至 `[TIM-06]`、`[RES-04]`）** 禁用 `new BigDecimal(double)`。比较数值相等使用 `compareTo`，调用 `divide` 时显式传入协议标度与舍入模式。金额以文本传输、入库或构成验签原文时使用 `toPlainString()`。相同包装类型比较使用 `Objects.equals`，溢出敏感整数运算使用 `Math.*Exact`。新业务代码禁用 `Date` 和 `SimpleDateFormat`，不得以 `YYYY` 表示日历年。禁止调用 `ZoneId.systemDefault()`。通过构造器注入 `Clock` 获取业务当前时间，禁用无参 `LocalDate.now()`、`LocalDateTime.now()` 和 `Instant.now()`。显式指定协议要求的区域，区域中立格式和大小写转换用 `Locale.ROOT`，英文日期名称用 `Locale.ENGLISH`，不得用 `String.formatted(...)` 拼接协议数字。
- **空安全、对象与注解（`[NUL-01]` 至 `[NUL-04]`、`[DOP-02]` 至 `[DOP-10]`、`[ARC-02]`）** 返回类型为集合或数组时不得返回 `null`。在 JDK 21 及以上版本，新建 Req、Resp、Cmd、Qry、DTO、VO 和 Event 默认使用 `record`，在紧凑构造器中用 `List.copyOf` 防御性复制列表组件。禁用 Lombok `@Data`、`@SneakyThrows`、`@Cleanup`、`val`、`@Synchronized` 和核心业务 `BeanUtils.copyProperties`。禁止 `@Autowired` 字段注入，依赖通过构造器注入并存入 `private final` 字段。
- **集合、并发与事务（`[COL-09]`、`[CON-01]` 至 `[CON-10]`、`[TXN-01]` 至 `[TXN-05]`、`[TST-03]`）** 在线 Web/RPC 请求处理期间禁用 `parallelStream()`（`[COL-09]`）。禁止通过 `Executors` 创建队列或线程数无界的平台线程池（仅豁免 `newVirtualThreadPerTaskExecutor`）。禁止用 `Thread.sleep` 等待异步结果或控制测试步骤的执行顺序（`[TST-03]`、`[AGT-08]`）。事务开始前限时获取分布式锁。提交或回滚完成后，在 `finally` 中原子校验持有者并解锁（`[CON-08]`）。使用 `@Transactional(rollbackFor = Exception.class)`，禁止通过同类自调用执行依赖事务代理的方法，事务内不得执行远程 I/O。扣减和状态变更必须使用条件更新并检查影响行数，单行更新要求 `== 1`。关键事件写入同一事务的 Outbox。重试写入按租户、已验证操作者、操作和请求键建唯一索引，业务参数另行比对，同键异参拒绝。Java、SQL 查询与唯一索引按同样的标识符语义判等。周期任务监控 `ScheduledFuture`，仅可恢复异常可记录后继续，其他运行时异常及单独捕获的 `Error` 记录后原样重抛，禁捕 `Throwable`。
- **异常、资源、日志与安全（`[EXC-01]` 至 `[SEC-06]`、`[SQL-05]`）** 禁止空 `catch` 和在 `finally` 中 `return`。直接向上抛出 `InterruptedException`，或在捕获后立即恢复中断标志，再转换异常并退出。禁止底层记录 `log.error` 后再重抛。异常在边界统一记录一次，周期任务最外层按 `[CON-10]` 记录后原样重抛。禁用 `System.out` 和 `printStackTrace`。用 `try-with-resources` 关闭局部独占资源，文本编解码显式使用 `StandardCharsets.UTF_8`。只从可信安全上下文取得操作者身份，防止越权访问其他用户的对象（IDOR）。禁止拼接 SQL，禁止用 `<if>` 包裹 `UPDATE` 或 `DELETE` 的核心定位条件。敏感类须重写 `toString()` 对敏感数据脱敏。
- **复杂度与改动范围（`[AGT-09]`、`[AGT-03]`）** 常规上限为单方法 80 行代码，新方法的目标为 40 行以内。单文件上限为 500 行代码，两项均不计空行和注释。业务方法与普通构造器最多 5 个形参（单构造器 Spring 组件类及显式标注 `@Autowired` / `@Inject` 的依赖注入构造器除外）。控制流最多嵌套 3 层，方法认知复杂度不得超过 15。禁止嵌套三元表达式，Lambda 表达式体最多 5 行。公开方法不得使用布尔开关参数。修改既有代码时，只调整完成任务所需的部分；资金舍入、优惠叠加、幂等或并发策略不明确时先向用户确认。允许为两个真实实现定义共用接口，禁止为假设中的变体堆叠抽象层。
- **行数例外（`[AGT-09]`、`[GATE-01]`）** 先按职责、事务边界和恢复机制判断是否重构。只有单一职责、结构规律且拆分明显更难维护的方法或文件，才可凭实测行数、理由、验证证据、批准人及复审条件逐项例外。保留其他限制并复跑门禁。禁止机械拆分、编号分文件、添加无意义的层或接口。AI 不得自行批准、扩大或沿用已失效的例外。
- **持久化任务（`[CON-11]`）** 每次领取原子换代，保持业务幂等键不变。续租、保存进度、提交业务结果、失败处理、登记补偿、审计与确认都须在各自写事务内原子核验任务、领取者、代次、状态和适用的租约期限。失权拒写，隔离迟到的外部结果。需要自动恢复时，重启后还须能在到期时重新领取。
- **外部写入（`[TXN-06]`）** 关键操作先持久化意图或确保可发现、可重建。结果不明时按原身份核验，禁止盲重试或误删。补偿前防止归属、版本或引用并发变化。禁止只靠内存回调。使用 `REQUIRES_NEW` 时核对外层持有的连接与锁，避免相互等待。
- **有界批处理（`[TXN-07]`）** 批量读取可复用数据，消除可避免的 N+1。仅独立事务、失败隔离、逐项执行权或幂等裁决、下游无批量能力时可逐项写。限制源头读取、候选、SQL 参数、内存、并发、超时、重试和结果明细。游标只能越过连续完成或已可靠移交的工作，移交不计完成。
- **架构建议（`[ARC-01]`）** 分别评估领域、工程、部署与事务边界。需共同回滚时优先评估进程内模块与本地事务，拆服务前权衡隔离收益与补偿、对账及运维成本。

## 3. 交付验证（`[AGT-06]`）

按 `[TST-07]` 证明目标时序、接管或故障注入确实发生。断言限时等待、工作线程结果、关键中间状态、提交数据与外部效果。升级、重试与恢复须按独立预期和持久回执重放原请求。保留修复前失败、修复后通过的回归用例，报告证据及未验证项。

按项目构建方式运行自带脚本 `./mvnw verify` 或 `./gradlew check`。尚未配置完整检查的既有 Maven 模块运行 `./mvnw test`。报告实际运行的命令、结果及未验证项。
