# CLAUDE.md — Java Engineering Guidelines (Lingxiao Standard v2.3.2)

生成、重构或审查 Java 代码时，遵循《现代 Java 开发手册（凌霄版）》（`现代 Java 开发手册（凌霄版）.md`）。

## 1. 确认模块版本（Step-0）

先读取目标模块及父项目中适用的 `pom.xml`、`build.gradle(.kts)` 和 `.java-version`。确认目标 `<release>`（`8`、`21` 或 `25`）、Spring Boot 版本（`2.7`、`3.x` 或 `4.x`）和已有依赖。

- JDK 8 禁用 `var`、`record`、`List.of` 和 `stream.toList()`。
- JDK 21 禁用未命名变量 `_`、`ScopedValue` 和 `Gatherers`。
- 各版本均禁用已撤回或仍在预览的特性，如 `STR."..."`、`StructuredTaskScope` 和 `StableValue`。在 JDK 25 上，`ScopedValue.orElse(null)` 会抛出 `NullPointerException`。
- 存量 Spring Boot 2.7 项目的 Servlet、Bean Validation、JPA 和 JTA API 使用 `javax.*`。Spring Boot 3.x 和 4.x 使用对应的 `jakarta.*` 包，例如 `jakarta.validation.Valid`。
- 迁移时逐项核对导入。`javax.sql.*`、`javax.crypto.*`、`javax.net.ssl.*` 和 `javax.transaction.xa.*` 属于 Java SE，各版本均保留原包名。
- Spring Boot 4.x 使用 `@MockitoBean` 和 Jackson 3。其核心包为 `tools.jackson.*`，注解仍在 `com.fasterxml.jackson.annotation.*`。未经批准不得新增第三方依赖。

## 2. 编写与审查要求

- **命名与格式** 布尔字段和 `record` 组件禁用 `is` 前缀（`[NAM-03]`）。用 4 个空格缩进，单行最多 120 列，不可截断的长 URL 或协议常量除外。生产代码禁用通配符导入（`[FMT-01]`、`[FMT-02]`）。控制语句的执行体必须使用大括号（`[CTL-01]`）。
- **金额与时间** 禁用 `new BigDecimal(double)`。比较数值相等使用 `compareTo`，调用 `divide` 时显式传入协议标度与舍入模式。金额以文本传输、入库或构成验签原文时使用 `toPlainString()`。新业务代码禁用 `SimpleDateFormat`，不得以 `YYYY` 表示日历年。禁止调用 `ZoneId.systemDefault()`。通过构造器注入 `Clock` 获取业务当前时间，禁用无参 `LocalDate.now()`、`LocalDateTime.now()` 和 `Instant.now()`。协议格式化使用 `String.format(Locale.ROOT, ...)`。
- **对象与注解** 在 JDK 21 及以上版本，新建 DTO、Cmd、Qry、VO 和 Event 使用 `record`。在紧凑构造器中用 `List.copyOf` 防御性复制列表组件。禁用 `@Data`、`@SneakyThrows`、`@Cleanup`、`@Synchronized` 和 `BeanUtils.copyProperties`。禁止 `@Autowired` 字段注入，依赖通过构造器注入并存入 `private final` 字段。
- **并发与事务** 禁止通过 `Executors` 创建队列或线程数无界的平台线程池。仅豁免 `newVirtualThreadPerTaskExecutor`。在线 Web/RPC 请求处理期间禁用 `parallelStream()`。禁止用 `Thread.sleep` 等待异步结果或控制测试步骤的执行顺序。在事务开始前获取分布式锁，事务结束后释放。使用 `@Transactional(rollbackFor = Exception.class)`，禁止通过同类自调用执行依赖事务代理的方法，事务内不得执行远程 I/O。扣减和状态变更必须使用条件更新并检查影响行数，单行更新要求 `== 1`。关键事件写入事务 Outbox。
- **异常、资源、日志与安全** 禁止空 `catch` 和在 `finally` 中 `return`。直接向上抛出 `InterruptedException`，或在捕获后立即恢复中断标志，再转换异常并退出。禁止记录 `log.error` 后重新抛出同一异常。禁用 `System.out` 和 `printStackTrace`。用 `try-with-resources` 关闭局部独占资源，文本编解码显式使用 `StandardCharsets.UTF_8`。只从可信安全上下文取得操作者身份，防止越权访问其他用户的对象（IDOR）。敏感类须重写 `toString()` 对敏感数据脱敏。
- **复杂度与改动范围（`[AGT-09]`、`[AGT-03]`）** 单方法最多 80 行代码，新方法的目标为 40 行以内。单文件最多 500 行代码，两项均不计空行和注释。业务方法最多 5 个形参，Spring 构造器依赖注入除外。控制流最多嵌套 3 层，方法认知复杂度不得超过 15。禁止嵌套三元表达式，Lambda 表达式体最多 5 行。修改既有代码时，只调整完成任务所需的部分。

## 3. 交付验证（`[AGT-06]`）

按项目构建方式运行自带脚本 `./mvnw verify` 或 `./gradlew check`。尚未配置完整检查的既有 Maven 模块运行 `./mvnw test`。报告实际运行的命令、结果及未验证项。
