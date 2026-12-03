# JetBrains Junie Guidelines — Modern Java (Lingxiao v2.3.2)

将本文件放在项目的 `.junie/guidelines.md`，供 Junie 在修改 Java 代码时遵循《现代 Java 开发手册（凌霄版）》v2.3.2。

## 修改前核对

- 检查 `pom.xml` 或 `build.gradle(.kts)`，确认目标 `<release>`（JDK 8、21 或 25）及 Spring Boot 版本（2.7、3.x 或 4.x）。
- 存量 Spring Boot 2.7 项目的 Servlet、Bean Validation、JPA 和 JTA API 使用 `javax.*`，Spring Boot 3.x 和 4.x 使用对应的 `jakarta.*` 包。迁移时逐项核对导入，保留 Java SE 的 `javax.sql.*`、`javax.crypto.*`、`javax.net.ssl.*` 和 `javax.transaction.xa.*`。
- Spring Boot 4.x 使用 `@MockitoBean` 和 Jackson 3。未经批准不得引入新依赖。

## 编码要求

- **数值与时间** 禁用 `new BigDecimal(double)`。比较 `BigDecimal` 的数值使用 `compareTo`，调用 `divide` 时显式指定协议标度与舍入模式。金额以文本传输、入库或构成验签原文时使用 `toPlainString()`。新业务代码禁用 `SimpleDateFormat`，不得以 `YYYY` 表示日历年。禁止调用 `ZoneId.systemDefault()`。通过构造器注入 `Clock` 获取业务当前时间，禁用无参 `now()`。协议格式化使用 `String.format(Locale.ROOT, ...)`。
- **对象与注解** 布尔字段和 `record` 组件禁用 `is` 前缀。在 JDK 21 及以上版本，新建 DTO、Cmd、Qry 和 VO 使用 `record`。禁用 `@Data`、`@SneakyThrows`、`@Cleanup`、`@Synchronized`、`@Autowired` 字段注入和 `BeanUtils.copyProperties`。
- **并发与事务** 禁止通过 `Executors` 创建队列或线程数无界的平台线程池。在线 Web/RPC 请求处理期间禁用 `parallelStream()`。禁止用 `Thread.sleep` 等待异步结果或控制测试步骤的执行顺序。在事务开始前获取分布式锁，事务结束后释放。使用 `@Transactional(rollbackFor = Exception.class)`，禁止通过同类自调用执行依赖事务代理的方法，事务内不得执行远程 I/O。核心扣减和状态变更必须使用条件更新并检查影响行数。
- **异常与安全** 禁止空 `catch`。直接向上抛出 `InterruptedException`，或在捕获后立即恢复中断标志，再转换异常并退出。禁止记录 `log.error` 后重新抛出同一异常。禁用 `System.out` 和 `printStackTrace`。用 `try-with-resources` 关闭局部独占的流，文本编解码显式使用 `StandardCharsets.UTF_8`。只从可信认证上下文取得操作者身份，防止越权访问其他用户的对象（IDOR）。
- **复杂度与改动范围** 单方法最多 80 行代码，新方法的目标为 40 行以内。单文件最多 500 行代码，两项均不计空行和注释。业务方法最多 5 个形参，Spring 构造器依赖注入除外。控制流最多嵌套 3 层，方法认知复杂度不得超过 15。禁止嵌套三元表达式。Lambda 表达式体最多 5 行。修改既有代码时，只调整完成任务所需的部分。

## 验收命令

使用项目自带的构建脚本运行 `./mvnw verify` 或 `./gradlew check`，报告实际执行的命令及结果。
