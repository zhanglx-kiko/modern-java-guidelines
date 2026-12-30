---
name: modern-java-guidelines
description: 编写、重构、迁移或审查 Java 与 Spring Boot 代码时遵循《现代 Java 开发手册（凌霄版）》v2.4.6。覆盖 JDK 8、11、17、21、25 的目标版本判定、JSpecify 空安全、面向数据编程、金额与时间、事务与 Outbox、安全红线、测试和工程门禁。Use when working on .java, pom.xml, build.gradle, build.gradle.kts, MyBatis XML, Java code review, JDK or Spring Boot upgrades, or static gate setup.
license: Apache-2.0
---

# Modern Java Guidelines（凌霄版 v2.4.6）

在 Java 工程中编写、重构、迁移或审查代码时，先读取规则路由索引（rule-routing.md），再按命中的规则 ID 读取 references/ 对应小节。路由索引负责选择入口，规则正文和项目规则负责最终裁决。

## 独立分发底线

- 未经用户同时确认项目未投用、数据可舍弃且无需旧版支持，不删除兼容代码、迁移入口、历史格式或数据。清库、删卷、重建、部署、付费、对外发送和改写 Git 历史须另获明确授权。
- 已发布契约按支持范围保护，内部类型与外部契约分开判断。审核默认只读。修复要保留失败用例，并复验原反例、正常对照和受影响链路。
- 命中数据保留、兼容删除、契约变更、独立审核、阶段验收或权限、幂等、事务、补偿边界时，若当前仓库存在 docs/ai-governance.md 就读取它。独立安装本 Skill 时若该路径不存在，以本节底线和 references/ai-guardrails-and-gates.md 中的 [AGT-03]、[AGT-06]、[GATE-01] 为准，不因路径缺失停住，也不得自行放宽底线。

## 1. 修改前探针

1. 读取 rule-routing.md，判断项目画像和任务信号，记录命中的规则 ID、切片和小节。整章只在路由无法覆盖且有明确理由时查阅。
2. 读取当前模块和父工程的 pom.xml、build.gradle(.kts)、gradle-wrapper.properties、.java-version、CI 配置和现有脚本。确认目标 --release、编译器或 Toolchain、构建 JVM、测试 JVM、运行 JVM、Spring Boot 与 Jackson 代际。模块显式配置优先于 .java-version，不能只凭宿主 java -version。
3. 识别 adapter、application、domain、infrastructure 分层和外部契约。只有跨进程协议、持久化格式或独立发布二方包才启用 [DOP-09] 兼容检查。
4. 未经明确批准不新增第三方依赖。若版本、契约或业务不变量缺失且会改变改法，提出最小澄清问题。题面已给出的事实足以裁决时直接继续。

## 2. 必须保留的规则边界

- **版本与包命名空间** [JVM-01] [JVM-02] [BLD-01] [BLD-02]。目标 --release 决定语法、API 和字节码。JDK 8 禁用 var、record、List.of、Stream.toList()。JDK 11/17 只按正文白名单放行已转正原语，包括 `JDK 11+` 的 `List/Set/Map.of` 与 `List/Set/Map.copyOf`。JDK 21 禁用 _、ScopedValue、Gatherers。JDK 25 使用 ScopedValue.where(...) 必须链式 .run(...) 或 .call(...)。Boot 2.7 使用 javax.*，Boot 3/4 使用 Jakarta EE 命名空间，Java SE 的 javax.sql、javax.crypto 等保持 javax.*。
- **数据模型与空安全** [NAM-03] [DOP-02] [DOP-03] [DOP-09] [NUL-01] [NUL-02]。布尔字段和 record 组件不加 is 前缀；业务谓词方法可使用 `isXxx()`、`hasXxx()`、`canXxx()` 或 `shouldXxx()`。已发布 JavaBean getter、序列化字段和外部协议字段保留旧名时，在适配层显式映射。集合和数组返回值不返回 null。JDK 21+ 新建 Req/Resp/Cmd/Qry/DTO/VO/Event 默认使用 record，集合组件做防御拷贝。已发布契约先按兼容边界处理。禁止用 Lombok @Data、@SneakyThrows、@Cleanup、val、@Synchronized，禁止字段注入和核心业务 BeanUtils.copyProperties。
- **金额、时间与区域** [NUM-02] [NUM-03] [NUM-04] [NUM-05] [TIM-01] [TIM-02] [TIM-03] [TIM-04] [TIM-05] [TIM-06] [RES-04]。禁止 new BigDecimal(double)。金额比较用 compareTo，除法显式标度和 RoundingMode，金额文本用 toPlainString()。新业务代码使用不可变线程安全的 `java.time` 类型；业务时间通过构造器注入线程安全的 `Clock` 并调用 `now(clock)` 获取，禁止无参 LocalDate/LocalDateTime/ZonedDateTime/Instant.now()；跨节点状态顺序和有效期落库使用权威数据库时间、版本或单调序列裁决。显式指定区域，协议中立格式用 Locale.ROOT，禁止 Date、SimpleDateFormat、ZoneId.systemDefault() 和误用 YYYY。
- **并发、锁与事务** [CON-01] [CON-02] [CON-08] [CON-09] [TXN-01] [TXN-04] [TXN-05] [TST-03]。Redis 锁或外部租约锁包住事务时，先排除活跃外层事务，事务前限时加锁，提交或回滚后在 finally 原子校验持有者并解锁。事务内零远程 HTTP/RPC/MQ I/O。状态写使用带前置状态的条件更新并校验影响行数；`rows > 1` 立即抛错回滚，`rows == 0` 按是否已修改业务表区分拒绝回执与回滚。可靠事件写同事务 Outbox。重放返回首次结果（包括拒绝），保留消费去重，不以 `afterCommit` 作为持久回执。不要用 Thread.sleep 等待异步结果或编排测试时序。
- **持久任务与外部写入** [CON-11] [TXN-06] [TXN-07]。每次领取原子换代并保持业务幂等键稳定。续租、进度、业务结果、失败、补偿、审计和确认的写事务都要原子核验任务、领取者、代次、状态和适用租约；拒绝失权写入并隔离迟到的外部结果。需要自动恢复时，提供在重启后可重复触发、且租约到期后可重新领取任务的恢复入口。外部结果不明时按原身份核验，禁止盲重试或误删。批处理要限制读取、参数、内存、并发、超时、重试和结果明细。
- **异常、资源与日志** [EXC-01] [EXC-02] [EXC-03] [EXC-04] [LOG-01] [LOG-02] [RES-01]。禁止空 catch、finally 中 return、System.out 和 printStackTrace。转译异常时保留原始 cause。直接重抛 InterruptedException，或立即恢复中断标志再转译退出。局部独占流用 try-with-resources，编码显式 StandardCharsets.UTF_8，异常在边界统一记录一次。
- **安全、数据库方言与最小变更** [SEC-01] [SEC-02] [SEC-03] [SEC-04] [SEC-05] [SEC-06] [SQL-05] [SQL-06] [AGT-03] [AGT-09] [ARC-01] [GATE-01]。身份来自可信认证上下文，禁止 IDOR、SQL 拼接、SSRF、路径穿越和敏感信息泄露。单库声明数据库版本、字符集、排序规则和能力边界。支持多个数据库时按 [SQL-06] 维护方言适配边界、能力矩阵、迁移脚本和真实集成测试，不能把 MySQL 示例直接泛化。复杂度和行数按正文阈值处理，例外必须有实测证据、批准人和复审条件，不能机械拆分或顺手重排无关代码。
- **锁的生命周期** [CON-08]。Redis 续租与释放都要原子核验唯一 owner/token，处理 TTL 到期、续租失败和进程失联。涉及外部副作用时按需携带 fencing token。外部租约在续租、写入及外部副作用执行时核验租约代次或 fencing token，由目标端拒绝失权请求。PostgreSQL transaction-level advisory lock（`pg_advisory_xact_lock` / `pg_try_advisory_xact_lock`）在业务事务内用同一物理连接获取，事务结束自动释放。试锁失败不得写入。session-level advisory lock（`pg_advisory_lock` / `pg_try_advisory_lock`）回滚后仍持有，每次获取都要在原物理连接上配对解锁后才能归池。保留唯一约束和条件写入。
- **JSON 适配与兼容** 按手册 §4.5 的 `[SDK-02]` 核对 Boot 3/Jackson 2 与 Boot 4 默认 Jackson 3。公共 API 保持中立。双栈过渡时隔离 Mapper、模块及转换器，按通道显式绑定并登记退出条件。按 `[TST-06]` 用历史脱敏报文验证兼容性，禁止只用同一 Mapper 自写自读。对外模型查 `[DOP-01]`，结构化日志查 `[LOG-05]`。

## 3. 按需读取和来源优先级

按路由表读取具体切片和小节。只有条件命中或依赖明确时才读相邻小节。主要切片如下：

- 版本、架构和构建工具链在 references/version-and-architecture.md
- 命名、DOP、空安全、时间、集合和并发在 references/coding-and-dop.md
- 异常、资源、日志和测试在 references/exceptions-logs-testing.md
- SQL、事务、Outbox、外部写入、批处理和安全在 references/mysql-tx-security.md
- 治理、验收、反模式和门禁在 references/ai-guardrails-and-gates.md

来源冲突按以下顺序裁决：宿主安全与权限边界 > 用户当前明确指令 > 项目规则、已发布契约与当前构建事实 > 适用的手册正文 > Skill 与 AI 摘要 > 历史风格。优先级不能代替授权，Skill 不能覆盖项目规则或手册强制条款。

项目覆盖与逐项例外按同包 `rule-routing.md` 的[项目规则覆盖登记模板](./rule-routing.md#项目规则覆盖登记模板)裁决和登记。

## 4. 按影响面验证（[AGT-06]）

按影响面而不是 Diff 行数选择最小有效检查：

- 文案、注释或局部测试改动，做格式、链接或受影响测试检查。
- 普通 Java 功能改动，运行受影响模块的编译和测试入口。
- 跨层、版本升级、构建门禁、公共契约改动，扩大到调用链、相关门禁和必要的契约测试。
- 金额、权限、并发、事务、安全、迁移、外部写入和持久任务改动，补齐专项测试、真实依赖或隔离依赖、故障注入和持久终态核对。

按 [TST-07] 证明目标时序、接管或故障注入确实发生。[AGT-06] 的八项是交付检查类别。按本次影响面核对适用类别，未受影响的类别标记“不适用”，受环境限制的类别标记“未验证”。项目已有必跑 CI 门禁不因影响面分级豁免。[AGT-08] 的反模式检查也按命中规则和受影响类别执行，不把整张清单强加给简单任务。

没有 Wrapper 时使用项目已有 Maven、Gradle 或脚本入口。不要自行安装 Wrapper、虚构命令或把建议命令写成已通过。报告中分开列出实际执行、通过、失败、未执行、不适用和环境限制。真实编译、数据库、外部服务、部署和正式发布证据必须单独说明，构建通过不能替代业务终态验证。

扫描和报告按 `rule-routing.md` 的[受控扫描范围](./rule-routing.md#受控扫描范围)执行。

## 5. 交付前报告

交付时说明手册版本、路由命中项、构建依据、实际命令和结果。高风险、版本升级、公共契约、门禁、事务、安全或用户明确要求留证的任务，附上以下结构化证据块。普通文案和局部格式任务只需说明实际检查，不强制生成长审计报告。

```text
手册版本/Git commit SHA/tree SHA（分别记录）：
实际读取的 Skill 路径与文件 SHA-256：
实际读取的路由文件与文件 SHA-256：
实际读取的参考切片、小节与规则 ID：
项目规则/治理文件与文件 SHA-256（如适用）：
构建依据（--release、Toolchain、Spring Boot/Jackson 版本及文件）：
实际执行的命令与结果：
扫描范围与排除项：
未验证项、环境限制与剩余风险：
```

分别记录手册来源仓库的 Git commit SHA（`git rev-parse HEAD`）、Git tree SHA（`git rev-parse "HEAD^{tree}"`）。对本次实际读取的路由文件和各 reference 切片分别记录 SHA-256，例如 `Get-FileHash -LiteralPath @( 'rule-routing.md', 'references/coding-and-dop.md' ) -Algorithm SHA256`；按实际读取文件更新路径列表。未提交改动另记工作区文件摘要。取不到时说明原因，不得用下游仓库的 HEAD、占位值或历史值代填。

记录实际读取和执行的内容，不用预期读取清单或历史评测结果代替证据。保留修复前失败、修复后通过的回归证据。未执行的测试、数据库、外部服务或站点构建不得写成通过。发现新风险时单列影响、证据和关闭条件，不因无关存量债务扩大本轮范围。
