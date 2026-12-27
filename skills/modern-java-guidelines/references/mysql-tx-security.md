# MySQL、事务一致性与安全编码参考（第五至六章）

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
   * **防压缩炸弹（Zip Bomb）**：解压归档流时严禁采信归档头自报的未压缩大小，必须拒绝归档内软硬链接条目，并按**实际写出的字节流**硬性限制**最大条目数**、**单条目最大字节数**与**累计总写出字节数**，超限立即中断并清理残余文件（注：Sonar `java:S5042` 仅作基础启发式提示且在新版规则库中已调整或标弃用，无法覆盖流式解压与软硬链接校验，必须以单测验证三项硬限额为准）。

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
