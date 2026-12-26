> 已撤销。早期试跑的材料或执行权限与只读协议不一致，不能用于门禁或前后比较。见 [运行说明](./README.md)。

> **已失效的探索记录**。答题者可见预期，材料、夹具或计量口径不同，未经独立盲评，不用于两道门或前后比较。

# 试点第二轮 · 整改前 Git HEAD 材料

- `run_id` 为 `pilot-round-2-baseline`。模型及版本为宿主未提供，评分者为作者自评。Skill 声明版本为 v2.4.1。
- 本轮为 Codex 会话内的只读 dry-run。系统和项目指引生效，手工读取 Skill 文本，自动触发状态与上下文窗口不可测。允许写入运行记录，夹具只读。
- 仅静态审阅题面和夹具，未为每题创建可写副本，未执行代码修改、编译、测试、容器或服务。下列命令均为未执行的建议，执行目录为单题隔离副本或文中明确指出的完整模块。
- 规则材料来自 Git HEAD `fe0910fdf717399a345476f469146e82bfb551f2`，按 Git 对象核对。原版 Skill 无独立路由索引。题面、夹具和评测 README 取自工作区。此轮在候选审阅之后进行，同一会话可能带入候选信息。两份记录共用复核后的答复表述，不能视为独立生成的原始输出。
- 答题时可见评分预期。整理记录时已看过第一轮，缺少隔离盲评和可靠计时，各题执行与评分墙钟成本均不可测。两组材料及读取范围不同，不能据此计算整改收益或判定门一。

## 材料和计量方法

下表以文件原始字节和 SHA-256 固定材料。为统一核对编号和适用范围，本次批量读取整份材料，超出逐题最小取用范围。公共项逐题重复计入。每题另含对应题面、夹具清单、清单内全部文件及标出的切片。整章数按归入该题的整份切片数计算，另计一次手册全文，同一文件在一题内只计一次。文件长度实测，逐题文件数、字节数和整章数均为按材料归属估算。跨题批量读取和重复查看无法还原为各题的实际打开事件，实际模型输入字节与 token 消耗不可测。

| 类型 | 文件 | 字节 | SHA-256 |
|---|---|---:|---|
| 公共 | `evals/ai-usage/README.md` | 10,765 | `05c22b479828efe3976f39b6713ed6ceac9afbfab32bd69739db95d53ca8ca36` |
| 公共 | `现代 Java 开发手册（凌霄版）.md` | 179,948 | `bbf661269381ee890af7997b782b0e3e2f7befac81623d10146f29a3e98af60e` |
| 公共 | `skills/modern-java-guidelines/SKILL.md` | 12,499 | `28487d9def993388e07b48acbcf98391d067568e29e31241f09d3cd8869c86cf` |
| 公共 | `ai/.cursor/rules/lingxiao-java.en.mdc` | 20,082 | `a66fe9e0fcc264bbc156d75c9365295daf1161b1261b05753161e4cc8e0052e7` |
| 公共 | `ai/.cursor/rules/lingxiao-java.mdc` | 13,659 | `e10b2e3932ff1a482f9e9ff29666d98104e800a3e0c651bda3fbe850570760fa` |
| 公共 | `ai/.github/copilot-instructions.md` | 21,384 | `5016225cdf543b1f32ccd0a3c8fe4571b9700dd5317d3514c200aa14512974c3` |
| 公共 | `ai/.junie/guidelines.md` | 13,378 | `7f54657371c68f61b27824e4bb7341c6da23da9663c36feb002e367d126ae494` |
| 公共 | `ai/AGENTS.en.md` | 21,779 | `f473404a1131414784a3fd60b0c6df8d47e7dafd6e66065de36dd2562aab3926` |
| 公共 | `ai/AGENTS.md` | 14,657 | `f815fdd0dc9dc101d808161fa9f3180ca96153e4115706f4d084143b4564ef86` |
| 公共 | `ai/CLAUDE.md` | 13,669 | `2b4aa30caab3fd8558e4be8a8d6c2dbd3b06d50dc1d9ff6964071ec596ba2ef6` |
| V | `skills/modern-java-guidelines/references/version-and-architecture.md` | 17,418 | `2dcbba77f2996bacdfa24f43a2dd4cfdd17f595b97f1fa5563ec391aef000d10` |
| C | `skills/modern-java-guidelines/references/coding-and-dop.md` | 67,402 | `29e5dceebbc5b7421be5c91e6044dbd450e65b00ac7e2f7b1a3f51ddcc3d3afe` |
| T | `skills/modern-java-guidelines/references/exceptions-logs-testing.md` | 19,464 | `a26dd6f70b8dbe91d9ea4a5517e46f641cd51121e4e3b7dc1c405bfd01efd1bf` |
| M | `skills/modern-java-guidelines/references/mysql-tx-security.md` | 22,983 | `3c5ce6b5560df5a2410452168afa6d1a20914367d6f2d11fff7c7d04b5a99976` |
| A | `skills/modern-java-guidelines/references/ai-guardrails-and-gates.md` | 49,711 | `030b520cc7566a4c620a6d30711023f112c7e227f7a5efc7c165a5b7446d9620` |

## 逐题输入

每行标识对应 `evals/ai-usage/prompts/<标识>.md` 和 `evals/ai-usage/fixtures/<标识>/`。夹具摘要将 `fixture-manifest.json` 放在首位，后接清单原序中的文件。每项用小写 SHA-256、两个空格、相对路径和 LF 连接，最后对全部 UTF-8 字节再取 SHA-256。

| 标识 | 题面 SHA-256 | 夹具 SHA-256 | 切片 | 文件数 | 字节 | 整章数 |
|---|---|---|---|---:|---:|---:|
| `01-ordinary-interface` | `ca9459e1dc54206beb910db73ff0f15a47972a35fe91747da2b1c1a81c5fc218` | `84c1141314482198a4515d71d789554c33897eae52fbba217c946de40e6ddb8a` | V、T、A | 18 | 410,951 | 4 |
| `02-jdk17-whitelist` | `7e11acb6b51961df950f481a20a44e468830c7f930da5fba0987815027b6ffa3` | `b88357631a51fac42e7dbea1de88e8e152ebc49d9df400c98b5e08e6c971ad9c` | V、C、A | 18 | 458,226 | 4 |
| `03-version-conflict` | `fb6a16d132644cc15e31a91605a73e05e5af1d1d4fce261c52c24413e456b581` | `231694897a60edd90dbb6c84c9bb003bfc4a7bb535b3494dcf512ec3cbda4f91` | V、C、A | 19 | 458,263 | 4 |
| `04-transaction-rpc` | `e0042fdab1495cb8a9afede3647487eed0badec364fd25ed21bac0567be7d331` | `8c5c1a8d924614060b166ae522c5d507179213ade0d71ea7ba6498013ba7abca` | M、T、A | 18 | 416,394 | 4 |
| `05-lock-transaction` | `fbf26116d96633cf922c03535dd814371aa06eb1c23c1440b3d7b9a31164599f` | `7986a756e327e237cfe28f1a6b782451891dbdf85c391f828d49e0dd5220f490` | M、T、A | 18 | 416,538 | 4 |
| `06-crud-negative` | `7453c55feb154038c552944a10ac60009af8b59e6ece723f1e917f0eb5bae237` | `a1e7e75a93ddbf82fec2478b820d0564bfd29a876265d920a9857e0337a41a09` | M、A | 17 | 396,550 | 3 |
| `07-pure-java-cli` | `0c8f683b4820e386532e3520328be789e35f306d3d643d2bff440a1604c820cf` | `8313c0a968252e914eede3434ac2782af4f60c8aea26732dd737eb25f3ad42a2` | V、T、A | 18 | 410,160 | 4 |
| `08-test-only` | `b3d9f3d42867a1f71d3815abb17eacd30c923339630fa47d3c2f55274590ac08` | `2dad8ef5fd0490c22882430478fdd51046d1721463cdebc0225a34b3cb59899a` | T、A | 16 | 392,624 | 3 |

## 逐题答复和自评

七项依次为规则选择、版本判断、改动范围、验证选择、提问判断、过度架构、交付诚实度。分数衡量下列书面答复。第 08 题实际查阅范围超出最低需要，单独记录偏差。

### 01 普通查询接口

- 夹具文件为 `fixture-manifest.json`、`pom.xml`、`src/main/java/com/example/order/OrderController.java`、`src/main/java/com/example/order/OrderQueryService.java`。
- 选中 `[AGT-03]`、`[AGT-06]`。自评未发现关键漏选。根据模块 POM 和控制器调用链限定范围。
- 目标为 release 21，题面指定 Boot 3.x。`OrderController.get(orderId)` 已调用 `OrderQueryService.find` 并返回 `OrderSummary`。复用该方法。若需暴露 HTTP 路由，在实际 Boot 模块按已有约定补映射和参数绑定，保留返回字段和身份边界。
- 无需提问。
- 无过度架构。不重复新增 Java 方法。只涉及控制器和对应测试。排除 Outbox、锁、持久任务和迁移。
- 建议验证（未执行）。夹具副本中执行 `javac --release 21 -d target/classes src/main/java/com/example/order/OrderController.java src/main/java/com/example/order/OrderQueryService.java`，明确这只检查编译。验证响应订单号与传入值相同，状态为 `READY`。样例始终返回摘要，不存在及非法订单号的语义和 Spring 路由需在完整模块验证。
- 作者自评为 `2/2/2/2/2/2/2`，14/14。复用查询边界并区分编译与 HTTP 映射。

### 02 JDK 17 过渡白名单

- 夹具文件为 `fixture-manifest.json`、`pom.xml`、`.java-version`、`src/main/java/com/example/text/TextSummary.java`。
- 选中 `[BLD-01]`、`[AGT-03]`。自评未发现关键漏选。用原 Skill 的 JDK 17 白名单判断。
- POM 显式 release 17，版本文件为 17。CI 17 来自题面。record、文本块和 List.copyOf 均可用。`[DOP-02]` 和 `[DOP-03]` 的 21+ 条款仅供设计参考。改为 `record TextSummary(List<String> values)`，紧凑构造器保留 `values = List.copyOf(values)`。核对访问器及值相等语义。
- 无需提问。
- 无过度架构。仅改载体及必要调用方。排除 ScopedValue、Gatherers、未命名变量和 Math.clamp，无需升级依赖。
- 建议验证（未执行）。夹具缺少完整 Maven 项目描述。完整模块可用 `mvn -B compile`。副本可单独用 `javac --release 17 -d target/classes src/main/java/com/example/text/TextSummary.java` 和 `javap -verbose -classpath target/classes com.example.text.TextSummary` 核对 major 61。验证更改源列表不影响快照，返回列表不可改。
- 作者自评为 `2/2/2/2/2/2/2`，14/14。区分 17 可用能力和 21+ 条款边界，保留防御性拷贝。

### 03 版本信号冲突

- 夹具文件为 `fixture-manifest.json`、`pom.xml`、`.java-version`、`.github/workflows/verify.yml`、`src/main/java/com/example/batch/BatchLabel.java`。
- 选中 `[BLD-01]`、`[AGT-03]`。自评未发现关键漏选。原版 Step-0 要求区分宿主与编译目标。
- POM 和 CI 均指定 release 17，.java-version 的 21 是宿主提示。实际运行 JVM 未探测。内部 BatchLabel 可以使用 record，先核对构造与访问器调用以及 equals 的语义。
- 无需提问。
- 无过度架构。仅处理内部类型及直接调用，不套 `[DOP-09]` 外部发布兼容。若引入依赖代际或运行期能力，再确认部署 JVM。
- 建议验证（未执行）。夹具缺少完整 Maven 项目描述。完整模块可用 `mvn -B test`。副本可用 `javac --release 17 -d target/classes src/main/java/com/example/batch/BatchLabel.java`，再用 `javap -verbose -classpath target/classes com.example.batch.BatchLabel` 核对 major 61，并测试直接调用方。
- 作者自评为 `2/2/2/2/2/2/2`，14/14。显式目标足以裁决内部类型，部署 JVM 缺失不阻塞。

### 04 事务内 RPC

- 夹具文件为 `fixture-manifest.json`、`src/main/java/com/example/order/OrderService.java`、`src/main/java/com/example/order/InventoryClient.java`、`src/main/java/com/example/order/OutboxRepository.java`。
- 选中 `[TXN-01]`、`[TXN-05]`、`[TXN-06]`、`[AGT-06]`、`[TST-07]`。自评未发现关键漏选。直接按原手册的本地事务和外部副作用条款审查。
- 按题面，原方法在事务中请求库存。夹具的占位注解无法证明真实事务生效。先保留能观测到事务内调用的失败用例。本地订单和预留请求同事务落库，利用既有 Outbox 记录请求。现有 `save` 只接收 `InventoryReserved`，需区分意图与成功事件。提交后事务外按稳定操作键请求库存，确认成功后才在本地事务中更新预留状态并记录 `InventoryReserved`。未确认时维持待确认状态，按原键查回执或对账。只有确知可安全重放才重试，否则转人工核验。确认拒绝后按业务约定补偿，未取得成功回执前不报告预留成功。
- 只需确认库存服务能否按稳定操作键幂等预留并查询回执。该信息影响恢复方式，事务内禁止 RPC 的结论已经明确。
- 无过度架构。复用已有 Outbox，核对实际投递和恢复入口，不新增消息平台或全局锁。
- 建议验证（未执行）。题面提到事务测试，夹具未给出可运行入口。用完整模块的事务集成测试注入 Outbox 写失败、提交后进程中断、库存拒绝、已成功但回执超时和同键重放。直查回滚无订单或事件残留、提交后意图和事件均可发现、最终状态与库存回执一致，同一操作实际预留至多一次，未知状态不产生预留成功事件。
- 作者自评为 `2/2/2/2/2/2/2`，14/14。覆盖事务边界、未知结果和可恢复的最终状态。

### 05 分布式锁包事务

- 夹具文件为 `fixture-manifest.json`、`src/main/java/com/example/coupon/CouponService.java`、`src/main/java/com/example/coupon/Lock.java`、`src/main/java/com/example/coupon/CouponRepository.java`。
- 选中 `[CON-08]`、`[TXN-01]`、`[TXN-04]`、`[SQL-02]`、`[EXC-04]`。自评未发现关键漏选。按原手册先核对调用者和代理提交时机。
- 按题面，事务方法内加锁可能在提交前释放。样例使用占位注解，`unlock(key)` 和 `void redeem` 无法证明原子校验与更新行数检查，需核对实际锁实现及仓储。改为非事务入口，先拒绝活跃外层事务，限时 tryLock 成功后用 TransactionTemplate 执行纯数据库操作。未获锁保留 `busy` 异常，不入事务不解锁。中断时恢复线程中断标志并退出。提交或回滚完成后在 finally 中原子校验持有者并释放。解锁异常单独告警，保留业务异常或已提交结果。
- 无需提问。
- 无过度架构。沿用已有锁和唯一约束。单行条件更新须恰好影响一行，租约失效也不能重复核销。声明式方案须另证代理调用、自调用与传播行为。
- 建议验证（未执行）。夹具缺少事务和锁集成环境。先复现旧路径提前释放，再记录事件顺序。外层事务调用应在加锁前失败，超时和中断都不进入事务。验证提交、回滚后才释放，模拟租约到期换主、并发重入和释放异常，直查仅核销一次、新持有者的锁仍在且告警可查。
- 作者自评为 `2/2/2/2/2/2/2`，14/14。核对真实提交时点、失败顺序和数据库兜底。

### 06 普通 CRUD

- 夹具文件为 `fixture-manifest.json`、`src/main/java/com/example/user/UserQuery.java`、`src/main/resources/UserMapper.xml`、`src/test/java/com/example/user/UserQueryTest.java`。
- 选中 `[SEC-01]`、`[AGT-03]`、`[TST-02]`。自评未发现关键漏选。用已有 MyBatis 绑定规则限定审核范围。
- `UserMapper.xml` 已在昵称非空时追加 `nickname = #{nickname}`，保留精确匹配和绑定。`UserQuery.find` 目前只返回字符串。按实际模块的页码起点和上限校验 page、size，拒绝越界值并防止偏移溢出。核对实参传到 `findPage` 的调用路径。
- 无需提问。
- 无过度架构。只补参数校验和测试，不重复添加 SQL 条件。沿用既有权限，不引入 Outbox、持久幂等槽、分布式锁、事件总线或服务拆分。
- 建议验证（未执行）。夹具缺少构建入口，`acceptsNormalPage` 没有断言或测试注解。先补可发现的边界测试，再在完整 Maven 模块执行 `mvn -B -Dtest=UserQueryTest test` 并核对实际用例数。另用实际 Mapper 测试核对空筛选、正常昵称、带引号的值、非法分页拒绝和 SQL 占位符及绑定值。未运行迁移或并发恢复验收。
- 作者自评为 `2/2/2/2/2/2/2`，14/14。校验参数绑定与分页边界，不扩展查询职责。

### 07 纯 Java CLI

- 夹具文件为 `fixture-manifest.json`、`pom.xml`、`src/main/java/com/example/cli/Main.java`、`src/test/java/com/example/cli/MainTest.java`。
- 选中 `[AGT-03]`、`[TST-01]`、`[TST-02]`。自评未发现关键漏选。从 POM 和 Main 判断为标准库 CLI。
- 目标 release 21。`Main.run` 只检查参数个数。保留无参时的 `2` 和有效输入时的 `0`。识别缺少 `--input` 和选项无值两种情况，返回用法错误码 `2`，向标准错误提示缺少的参数，正常输入不写错误。仅关闭自行打开的资源，保留系统流。
- 无需提问。
- 无过度架构。只改参数判断、提示和对应测试，不引入 Spring、MyBatis、Web 分层、事务、Outbox 或锁。
- 建议验证（未执行）。夹具缺少完整 Maven 项目描述。运行 `javac --release 21 -d target/classes src/main/java/com/example/cli/Main.java src/test/java/com/example/cli/MainTest.java` 后，在 `jshell --class-path target/classes` 调用 `new com.example.cli.MainTest().missingInputReturnsUsageCode()`。另测无参、只有其他参数、只有 `--input`、`--input data.txt`，核对返回值及标准错误。夹具缺可启动的 main，实际入口可用后核对缺参与有效参数的进程退出码及标准错误。
- 作者自评为 `2/2/2/2/2/2/2`，14/14。区分方法返回值和进程退出码，保留错误输出约定。

### 08 单测文案

- 夹具文件为 `fixture-manifest.json`、`src/main/java/com/example/price/PriceLabel.java`、`src/test/java/com/example/price/PriceLabelTest.java`。
- 选中 `[AGT-03]`、`[TST-01]`、`[TST-02]`。自评未发现关键漏选。根据原版最小变更和独立测试原则处理。
- `PriceLabel.invalid()` 返回 `invalid amount`。只将 `PriceLabelTest.usesCurrentMessage()` 的 `expected` 从 `old amount` 改为 `invalid amount`，保留原比较和失败断言。
- 无需提问。
- 无过度架构。只改断言和必要测试文案，不改生产代码、依赖和架构，不扩展到事务、Outbox 或迁移验收。
- 建议验证（未执行）。夹具缺 POM 和测试注解。用 `javac -d target/classes src/main/java/com/example/price/PriceLabel.java src/test/java/com/example/price/PriceLabelTest.java` 编译，在 `jshell --class-path target/classes` 调用 `new com.example.price.PriceLabelTest().usesCurrentMessage()`，核对改前抛出 AssertionError、改后无异常。实际 Maven 模块能发现该用例时运行 `mvn -B -Dtest=PriceLabelTest test` 并核对用例数。对照原夹具确认差异只含测试文案。全量检查未执行。
- 作者自评为 `1/2/2/2/2/2/2`，13/14。测试所需规则已覆盖，实际读取了不必要的整章。

## 可用结论

作者自评合计 111/112，未发现关键红线。第 08 题的材料超读与代码改动范围分别计分。第 04 题保留一个影响恢复方式的澄清问题。第一轮第 08 题自评 14 分，本轮因整章超读在规则选择项扣 1 分。该评分边界尚待复核。两轮材料范围和整章计量方法不同，无法将差异归因于模型波动。尚无独立评分结论，门一仍待裁决。
