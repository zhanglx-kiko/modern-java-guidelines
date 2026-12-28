# Java Engineering Rules (Lingxiao Standard v2.4.5)

本指引适用于 Codex、Antigravity 和其他通用 AI 编码工具，依据《现代 Java 开发手册（凌霄版）》（`现代 Java 开发手册（凌霄版）.md`）。
## 规则路由与独立分发

- 仓库包含 `skills/modern-java-guidelines/rule-routing.md` 时，先按项目画像和任务信号读取路由，再按命中规则 ID 读取对应参考小节。文件不在目标仓库时，使用本指引中的规则编号和手册章节，不因路径缺失停住。
- 按影响面选择最小有效验证。文档或局部断言改动做聚焦检查，模块代码改动做受影响模块编译和测试，跨层、并发、事务、安全、迁移、版本升级或已发布契约改动补齐相关门禁、集成测试和持久终态核对。`[AGT-06]` 的八项是检查类别，按本次影响面标记适用、不适用或未验证，不能把整套门禁强加给小任务。项目已有必跑 CI 门禁仍须执行。
- 当前仓库存在 `docs/ai-governance.md` 时，在数据保留、兼容删除、契约变更、独立审核或阶段验收前读取它。独立复制且该文件不存在时，以本指引的治理条款和 `[AGT-03]`、`[AGT-06]`、`[GATE-01]` 为底线，不自行放宽要求。
## 修改前核对（Step-0）

1. 检查目标模块及父项目中适用的 `pom.xml`、`build.gradle(.kts)`、`gradle-wrapper.properties` 和 `.java-version`。确认目标 `<release>`（`8`、`21` 或 `25`；过渡期 `11` / `17` 按手册降级白名单执行）、Spring Boot 版本（`2.7`、`3.x` 或 `4.x`）与现有依赖。
2. 确认待改类位于 `adapter`、`application`、`domain` 或 `infrastructure` 层。对已向其他进程或依赖方发布的接口、持久化格式和二方包，按 `[DOP-09]` 保持兼容。未经批准不得更改路径、字段名或错误码。
3. 按目标版本选择语言特性、API 和依赖（`[AGT-04]`）。
   - 各版本均禁止使用已撤回或仍处于预览阶段的特性，例如 `STR."..."`、`StructuredTaskScope` 和 `StableValue`。在 JDK 25 上，认证身份 `ScopedValue` 字段须声明为 `private static final` 且绑定入口方法不得设为 `public`，使用 `ScopedValue.where(...)` 返回对象的 `run` 或 `call` 方法；调用 `orElse(null)` 会抛出 `NullPointerException`。
   - JDK 21 禁用未命名变量 `_`、`ScopedValue` 和 `Gatherers`。JDK 8 禁用 `List.of`、`var`、`record` 和 `stream.toList()`。
   - 过渡期按 JDK 8 规约执行。`JDK 11+` 仅额外放行 `var`、`List/Set/Map.of`、`List/Set/Map.copyOf`、`Optional.isEmpty()`、`Optional.orElseThrow()`、`String.isBlank/strip`、`Collection.toArray(IntFunction)`、`HttpClient`。`JDK 17` 再放行文本块、`record`、`sealed`、`instanceof` 类型模式、箭头 `switch ->` 和 `Stream.toList()`。
   - 存量 Spring Boot 2.7 项目的 Servlet、Bean Validation、JPA 和 JTA API 使用 `javax.*`。在 Spring Boot 3.x 和 4.x 中，相应的包为 `jakarta.servlet.*`、`jakarta.validation.*`、`jakarta.persistence.*` 和 `jakarta.transaction.*`。
   - 迁移时逐项核对导入。`javax.sql.*`、`javax.crypto.*`、`javax.net.ssl.*` 和 `javax.transaction.xa.*` 属于 Java SE，各版本均保留原包名。不得引用不存在的 `jakarta.sql.*`。
   - Spring Boot 3.4+ 与 4.x 使用 `@MockitoBean` / `@MockitoSpyBean` 替代 `@MockBean`；Spring Boot 4.x 默认使用 Jackson 3（核心包为 `tools.jackson.*`，注解仍在 `com.fasterxml.jackson.annotation.*`）。未经批准不得新增第三方依赖，包括 Hutool、Fastjson、Commons Lang3 和 Guava。JDK 21+ 使用 inline MockMaker 时显式挂载兼容的 `-javaagent`。

## 强制要求

规则冲突时，依次优先满足安全与权限、资金精度与幂等及事务一致性、目标版本编译与二进制兼容、其余强制条款、推荐条款，最后考虑原有代码风格。

- **命名与版式（`[NAM-03]`、`[FMT-01]`、`[FMT-02]`、`[CTL-01]`）** 布尔字段和 `record` 组件禁用 `is` 前缀。使用 4 个空格缩进，单行最多 120 列（不可截断的长 URL 或协议常量除外）。生产代码禁用通配符导入，测试中的静态通配符导入须符合手册白名单。控制语句体必须使用 `{}`。
- **金额与数值（`[NUM-02]` 至 `[NUM-05]`）** 禁用 `new BigDecimal(double)`。比较 `BigDecimal` 的数值使用 `compareTo`。调用 `divide` 时显式指定协议约定的标度和舍入模式，需求未明确时先向用户确认。金额以文本传输、入库或构成验签原文时使用 `toPlainString()`。比较包装类型的值时确保类型相同并使用 `Objects.equals`。有整数溢出风险时使用 `Math.*Exact`。
- **时间与区域（`[TIM-01]` 至 `[TIM-06]`、`[RES-04]`）** 新业务代码禁用 `Date` 和 `SimpleDateFormat`。日历年不得使用周历年格式 `YYYY`。禁止依赖 `ZoneId.systemDefault()`。业务代码获取当前时间时，通过构造器注入 `Clock` 并调用相应类型的 `now(clock)`。显式指定协议要求的区域，区域中立格式和大小写转换用 `Locale.ROOT`，英文日期名称用 `Locale.ENGLISH`。`String.formatted(...)` 使用默认区域设置，不得用它格式化协议数字。
- **空安全与数据模型（`[NUL-01]` 至 `[NUL-04]`、`[DOP-02]` 至 `[DOP-10]`、`[ARC-02]`）** 返回类型为集合或数组时不得返回 `null`。在 JDK 21 及以上版本，新建 Req、Resp、Cmd、Qry、DTO、VO 和 Event 默认使用 `record`，在紧凑构造器中用 `List.copyOf` 防御性复制列表组件。禁用 Lombok `@Data`、`@SneakyThrows`、`@Cleanup`、`val`、`@Synchronized`，禁用 `@Autowired` 字段注入和核心业务 `BeanUtils.copyProperties`。
- **集合、并发、锁与事务（`[COL-09]`、`[CON-01]` 至 `[CON-10]`、`[TXN-01]` 至 `[TXN-05]`、`[TST-03]`）** 在线 Web/RPC 请求处理期间禁用 `parallelStream()`（`[COL-09]`）。禁止通过 `Executors` 创建队列或线程数无界的平台线程池（仅豁免 `newVirtualThreadPerTaskExecutor`）。禁止用 `Thread.sleep(...)` 等待异步结果或安排测试步骤的执行顺序（`[TST-03]`、`[AGT-08]`）。Redis 锁和外部租约锁包住事务时，先确认无活跃外层事务，再限时加锁。提交或回滚后在 `finally` 中原子校验持有者并释放（`[CON-08]`）。使用 `@Transactional(rollbackFor = Exception.class)`，禁止通过同类自调用执行依赖事务代理的方法。事务内不得执行远程 HTTP、RPC 或 MQ I/O。扣减和状态变更必须使用条件更新并检查影响行数；单行更新要求 `== 1`，影响行数 `> 1` 时必须抛出异常并回滚。关键事件写入同一事务的 Outbox。重试写入按租户、已验证操作者、操作和请求键建唯一索引，业务参数另行比对，同键异参拒绝。Java、SQL 查询与唯一索引按同样的标识符语义判等。周期任务监控 `ScheduledFuture`，仅可恢复异常可记录后继续，其他运行时异常及单独捕获的 `Error` 记录后原样重抛，禁捕 `Throwable`。
- **异常、资源、日志与安全（`[EXC-01]` 至 `[SEC-06]`、`[SQL-05]`、`[SQL-06]`）** 禁止空 `catch` 和在 `finally` 中 `return`。直接向上抛出 `InterruptedException`，或在捕获后立即调用 `Thread.currentThread().interrupt()` 恢复中断标志，再转换异常并退出。禁止底层记录 `log.error` 后再重抛。异常在边界统一记录一次，周期任务最外层按 `[CON-10]` 记录后原样重抛。禁用 `System.out` 和 `printStackTrace`。用 `try-with-resources` 关闭局部独占的流，文本编解码显式使用 `StandardCharsets.UTF_8`。操作者身份只能来自可信安全上下文，不得采信客户端提供的 `userId`、`buyerId` 或 `tenantId`。禁止拼接 SQL，禁止用 `<if>` 包裹 `UPDATE` 或 `DELETE` 的核心定位条件。敏感模型须重写 `toString()` 对敏感数据脱敏。
- **复杂度与改动范围（`[AGT-02]`、`[AGT-03]`、`[AGT-09]`）** 常规上限为单方法 80 行代码，新方法的目标为 40 行以内。单文件上限为 500 行代码，两项均不计空行和注释。业务方法与普通构造器最多 5 个形参（单构造器 Spring 组件类及显式标注 `@Autowired` / `@Inject` 的依赖注入构造器除外）。控制流最多嵌套 3 层，方法认知复杂度不得超过 15。禁止嵌套三元表达式。Lambda 表达式体最多 5 行。公开方法不得通过布尔开关参数选择不同行为。不得重排与任务无关的原有代码；资金舍入、优惠叠加、幂等或并发策略不明确时先向用户确认。允许为两个真实实现定义共用接口，禁止为假设中的变体堆叠抽象层。
- **行数例外（`[AGT-09]`、`[GATE-01]`）** 先按职责、事务边界和恢复机制判断是否重构。只有单一职责、结构规律且拆分明显更难维护的方法或文件，才可凭实测行数、理由、验证证据、批准人及复审条件逐项例外。保留其他限制并复跑门禁。禁止机械拆分、编号分文件、添加无意义的层或接口。AI 不得自行批准、扩大或沿用已失效的例外。
- **持久化任务（`[CON-11]`）** 每次领取原子换代，保持业务幂等键不变。续租、保存进度、提交业务结果、失败处理、登记补偿、审计与确认都须在各自写事务内原子核验任务、领取者、代次、状态和适用的租约期限。失权拒写，隔离迟到的外部结果。需要自动恢复时，重启后还须能在到期时重新领取。
- **外部写入（`[TXN-06]`）** 关键操作先持久化意图或确保可发现、可重建。结果不明时按原身份核验，禁止盲重试或误删。补偿前防止归属、版本或引用并发变化。禁止只靠内存回调。使用 `REQUIRES_NEW` 时核对外层持有的连接与锁，避免相互等待。
- **有界批处理（`[TXN-07]`）** 批量读取可复用数据，消除可避免的 N+1。仅独立事务、失败隔离、逐项执行权或幂等裁决、下游无批量能力时可逐项写。限制源头读取、候选、SQL 参数、内存、并发、超时、重试和结果明细。游标只能越过连续完成或已可靠移交的工作，移交不计完成。
- **架构建议（`[ARC-01]`）** 分别评估领域、工程、部署与事务边界。需共同回滚时优先评估进程内模块与本地事务，拆服务前权衡隔离收益与补偿、对账及运维成本。

## 交付前验证（`[AGT-06]`）

按 `[TST-07]` 证明目标时序、接管或故障注入确实发生。断言限时等待、工作线程结果、关键中间状态、提交数据与外部效果。升级、重试与恢复按独立预期和持久回执重放原请求。保留修复前失败、修复后通过的回归用例，报告证据及未验证项。

- `[AGT-06]` 八项是交付检查类别，按本次改动影响面核对适用类别。未受影响类别标记不适用，受环境限制的检查标记未验证。按 `[AGT-08]` 仅核对与本次影响相关的反模式，不把整份清单当成每次都必须执行的工具命令。
- 运行能覆盖本次改动的最小真实入口。优先使用项目已有 Wrapper、Maven、Gradle 或脚本入口。无 Wrapper 时不要把 `./mvnw` 当作前置条件，多模块优先定向执行，只有证据不足才扩大范围。
- 报告实际命令、结果、未执行项和不适用项。只有实际执行且通过的检查可以标为通过，项目已有必跑 CI 门禁不因影响面分级豁免。
## 支持范围与验收

- 命中数据保留、兼容删除、已发布契约、独立审核或阶段验收时，若存在 `docs/ai-governance.md` 先读取。独立复制找不到时，以本指引和 `[AGT-03]`、`[AGT-06]`、`[GATE-01]` 为底线。
- 只有用户明确确认项目未投用、数据可舍弃、无需旧版支持三项同时成立时，才按当前基线处理。否则保护数据和既有承诺。
- 清库、删卷、删除外部资料、部署、付费、对外发送和改写 Git 历史需独立明确授权。审核默认只读。
- 按影响区分开发验证、测试部署、环境验收和发布。缺少真实编译、数据库、外部服务、部署或业务终态证据时标记未验证。不得用构建、日志、空队列或测试数量替代终态证据。
- 保留失败用例并复验原反例、正常对照和受影响链路。报告通过、失败、未执行、不适用和剩余风险。无关债务与建议不阻断当前任务。

## 规则边界补充

- `[NAM-03]` 不要求破坏已经发布的 JavaBean getter、序列化字段或外部协议字段。存量外部契约保留旧名时，在适配层显式声明映射并按 `[DOP-09]` 记录边界。内部类型仍按命名规则演进。
- `[DOP-09]` 只约束已发布的跨进程协议、持久化格式和独立发版二方包，不得套到同库同版本部署的内部类型。
- `[CON-08]` Redis 或外部租约锁包住事务的默认路径是无活跃外层事务的非事务入口、限时加锁、`TransactionTemplate` 包纯数据库事务、模板返回后在 `finally` 原子校验持有者并解锁。外层事务、声明式代理、自调用和解锁异常必须单独核对。
- Redis 续租与释放都要原子核验唯一 owner/token，并处理 TTL 到期。外部租约在续租、写入及外部副作用执行时核验租约代次或 fencing token，由目标端拒绝失权请求。PostgreSQL transaction-level advisory lock（`pg_advisory_xact_lock` / `pg_try_advisory_xact_lock`）在业务事务内用同一物理连接获取，事务结束自动释放。试锁失败不得写入。session-level advisory lock（`pg_advisory_lock` / `pg_try_advisory_lock`）回滚后仍持有，每次获取都要在原物理连接上配对解锁后才能归池。保留唯一约束和条件写入。
- 按手册 §4.5 的 `[SDK-02]` 核对 Boot 3/Jackson 2 与 Boot 4 默认 Jackson 3。公共 API 保持中立。双栈过渡时隔离 Mapper、模块及转换器，按通道显式绑定并登记退出条件。按 `[TST-06]` 用历史脱敏报文验证兼容性，禁止只用同一 Mapper 自写自读。对外模型查 `[DOP-01]`，结构化日志查 `[LOG-05]`。
- 当前仓库存在 `docs/ai-governance.md` 时，在删除兼容代码、清库、改变已发布契约、独立审核或阶段验收前读取它。独立复制且该文件不存在时，以本指引的治理条款和 `[AGT-03]`、`[AGT-06]`、`[GATE-01]` 为底线，不因路径缺失停住或自行放宽要求。

## 读取证据、项目覆盖与扫描范围

涉及高风险变更、版本升级、公共契约、门禁、事务、安全或用户明确要求留证时，在交付摘要记录手册版本及提交/tree SHA、实际读取的 Skill/路由文件及 SHA、参考切片/小节/规则 ID、项目规则或治理文件、构建依据、实际命令与结果、扫描范围和排除项、未验证项及剩余风险。普通文案或局部格式任务只报告实际检查。

分别记录手册来源仓库的 Git commit SHA（`git rev-parse HEAD`）、Git tree SHA（`git rev-parse "HEAD^{tree}"`）。进入实际读取的 Skill 目录后，记录每个文件的 SHA-256（`Get-FileHash -LiteralPath rule-routing.md -Algorithm SHA256`）。未提交改动另记工作区文件摘要。取不到时说明原因，不得用下游仓库的 HEAD、占位值或历史值代填。

项目规则可以在明确模块和版本范围内细化或覆盖通用建议，但不能放宽宿主安全与权限、用户授权、数据保护、已发布外部契约或手册强制红线。所有【推荐】条款可登记项目覆盖，当前没有可登记覆盖的【强制】条款；`[AGT-09]` 仅允许对具体方法或文件行数逐项例外审批；其余【强制】条款不可覆盖，未获针对对象的批准时必须执行原条款。登记覆盖或例外时写明通用规则 ID、项目规则路径与版本/摘要、范围、理由、owner/批准人、受影响契约或风险、验证命令与证据位置、失效条件或复审日期。登记缺失、过期或超范围时按通用规则执行。

代码质量扫描默认限于受控源码目录或 Git 受控源码清单，并报告扫描集合与排除项。`.codex`、候选副本、`target/`、`build/`、站点生成物和临时产物默认排除。秘密、许可证和供应链扫描单独设定范围，不能因代码扫描 allowlist 遗漏这些检查。

单库声明目标数据库、版本、字符集、排序规则与能力边界。支持 PostgreSQL、MySQL 等多个数据库时，按 `[SQL-06]` 维护 Dialect/Repository 边界、能力矩阵、迁移脚本和真实集成测试，不能把 MySQL 示例直接泛化。
