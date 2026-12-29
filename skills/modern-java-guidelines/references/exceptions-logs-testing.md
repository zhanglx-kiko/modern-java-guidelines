# 异常、错误码、日志、资源与测试参考（第二至三章）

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
