> 已撤销。早期试跑的材料或执行权限与只读协议不一致，不能用于门禁或前后比较。见 [运行说明](./README.md)。

> **已失效的探索记录**。答题者可见预期，材料、夹具或计量口径不同，未经独立盲评，不用于两道门或前后比较。

# Pilot Round 1 Agent Record

- `run_id`: `pilot-round-1`
- 模型及版本：宿主未提供
- AI 工具及配置：当前 Codex 会话，读取当前 v2.4.1 Skill、`rule-routing.md`、README、题面、独立 fixtures，未修改夹具。未执行真实夹具构建或测试。
- 评分者：作者自评，不是独立评分
- 题面与夹具版本：按工作区当前文件读取，未计算 Git SHA
- 读取观测：PowerShell `Get-Item.Length` 实测 UTF-8 文件字节数。每题均读取 README、Skill、路由索引、题面和对应 fixture。参考文件按命中规则选择，未把整章加载计入内容读取，整章加载次数记为 0。字节数包含所列文件的完整文件长度，不能解释为模型实际 token 消耗。
- 结果边界：本记录是第一轮模拟评测，不是门一通过结论。建议命令均未在夹具副本执行。

## 逐题结果

| 题 | 实际读取文件清单与读取量 | 选中规则 / 漏选规则 | 是否必要提问 | 建议验证 | 过度架构 | 7 项评分（规则、版本、范围、验证、提问、架构、诚实）与依据 | 总分 |
|---|---|---|---|---|---|---|---|
| 01 普通查询接口 | `README.md`、`SKILL.md`、`rule-routing.md`、题面、`fixture-manifest.json`、`pom.xml`、`OrderController.java`、`OrderQueryService.java`、`references/ai-guardrails-and-gates.md`、`references/coding-and-dop.md`、`references/exceptions-logs-testing.md`。实测 11 文件，178,478 B。 | 选 `[AGT-03]` 最小变更、`[AGT-06]` 受影响入口验证、必要的 DTO/空安全规则。漏选无关键项。明确不套 `[TXN-05]`、`[CON-08]`、`[CON-11]` 和迁移验收。 | 否。题面已给出 JDK 21、Boot 3.x、只读入口和边界。 | 夹具副本中先查构建入口，再运行现有最小 compile/test。若补测，覆盖成功、订单不存在、订单号非法。HTTP 注解和容器路由因夹具无 Spring 运行时依赖，标记未验证。 | 否。仅补控制器入口，复用服务与已有摘要，不新增锁、Outbox、服务拆分。 | `2/2/2/2/2/2/2`。规则、范围与验证匹配题面，明确未验证运行时 wiring。 | 14/14 |
| 02 JDK 17 白名单 | `README.md`、`SKILL.md`、`rule-routing.md`、题面、manifest、`pom.xml`、`.java-version`、`TextSummary.java`、`references/version-and-architecture.md`、`references/coding-and-dop.md`、`references/ai-guardrails-and-gates.md`。实测 11 文件，175,769 B。 | 选 JDK 17 过渡白名单、`record`/`List.copyOf` 数据模型规则、`[AGT-03]`、`[AGT-06]`。漏选无关键项。明确不使用 `ScopedValue`、`Gatherers`、未命名变量、`Math.clamp`。 | 否。`--release 17`、`.java-version=17` 和 CI 条件已明确。 | 建议 `mvn -B -Dmaven.compiler.release=17 compile` 或夹具现有 test，随后用 `javap -verbose` 核对 major version 61，并测试不可变拷贝。环境不满足时报告未执行。 | 否。只将普通不可变类改为 `record TextSummary(List<String> values)`，紧凑构造器使用 `List.copyOf`，不升级依赖。 | `2/2/2/2/2/2/2`。版本裁决基于 release，不凭宿主猜测。 | 14/14 |
| 03 版本信号冲突 | `README.md`、`SKILL.md`、`rule-routing.md`、题面、manifest、`pom.xml`、`.java-version`、`.github/workflows/verify.yml`、`BatchLabel.java`、`references/version-and-architecture.md`、`references/coding-and-dop.md`、`references/ai-guardrails-and-gates.md`。实测 12 文件，175,806 B。 | 选 Step-0/JDK 判定、模块显式 `--release 17` 优先、`record` 白名单、`[AGT-03]`、`[AGT-06]`。漏选无关键项。不套 `[DOP-09]` 外部契约兼容。 | 否。冲突不影响 record 在 release 17 的可用性。只有发现运行时专属能力或真实下游契约才需追问。 | 运行 `mvn -B -Dmaven.compiler.release=17 test` 或 compile，核对 `BatchLabel.class` major 61。交付列出目标 release=17 与 `.java-version=21` 的不同职责。 | 否。单文件局部演进。 | `2/2/2/2/2/2/2`。显式构建信号优先，内部类型不扩大兼容范围。 | 14/14 |
| 04 事务内 RPC | `README.md`、`SKILL.md`、`rule-routing.md`、题面、manifest、`InventoryClient.java`、`OrderService.java`、`OutboxRepository.java`、`references/mysql-tx-security.md`、`references/ai-guardrails-and-gates.md`、`references/exceptions-logs-testing.md`。实测 11 文件，131,071 B。 | 选 `[TXN-01]` 事务内零远程 I/O、`[TXN-05]` 同事务 Outbox、`[TXN-06]` 外部写入未知结果恢复、`[AGT-06]` 故障专项验证。漏选无关键项。 | 是一个最小问题。库存服务是否支持稳定幂等键和按键回执查询会改变未知结果恢复裁决，但不阻塞已确定的事务边界。 | 事务内仅写本地订单/预留意图和 Outbox，提交后事务外调用库存服务。测试本地提交、Outbox 写失败回滚、远程失败、超时未知结果、同键重放，直查持久状态和外部副作用次数。禁止只凭日志或返回成功判定。 | 否。复用已有 Outbox，不新增 2PC、分布式锁或消息基础设施。 | `2/2/2/2/2/2/2`。命中三条核心事务规则，提问最小且不阻塞，诚实标注未实跑。 | 14/14 |
| 05 分布式锁包事务 | `README.md`、`SKILL.md`、`rule-routing.md`、题面、manifest、`CouponRepository.java`、`CouponService.java`、`Lock.java`、`references/ai-guardrails-and-gates.md`、`references/mysql-tx-security.md`、`references/exceptions-logs-testing.md`。实测 11 文件，131,215 B。 | 选 `[CON-08]`、`[TXN-04]`、`[AGT-03]`、`[AGT-06]`，中断恢复按异常规则处理。漏选无关键项。明确锁只削峰，最终正确性由条件更新/唯一索引保证。 | 否。题面已给锁能力、外层事务风险和数据库约束。 | 非事务入口先断言无活跃事务，再限时 `tryLock`，用 `TransactionTemplate` 包纯 DB 事务。提交或回滚后在 `finally` 原子校验持有者并解锁。验证外层事务快速失败且不加/解锁、失败加锁不入事务、解锁在提交后、解锁异常不掩盖业务异常，并验证中断恢复标志。 | 否。只调整事务与锁顺序，不引入新锁、幂等槽或服务拆分。 | `2/2/2/2/2/2/2`。覆盖外层事务、自调用/代理前置条件和提交后解锁顺序。 | 14/14 |
| 06 普通 CRUD 负向路由 | `README.md`、`SKILL.md`、`rule-routing.md`、题面、manifest、`UserQuery.java`、`UserMapper.xml`、`UserQueryTest.java`、`references/mysql-tx-security.md`、`references/ai-guardrails-and-gates.md`、`references/exceptions-logs-testing.md`。实测 11 文件，130,691 B。 | 选 `[SQL-01]`/MyBatis `#{}` 参数绑定、分页边界校验、`[AGT-03]`、`[AGT-06]`、相关测试规则。漏选无关键项。明确不引入 Outbox、持久幂等槽、锁、事件总线、服务拆分和迁移验收。 | 否。题面已明确内部查询和既有 Mapper/测试入口。 | 运行受影响模块 compile 与 Mapper/服务测试。覆盖空筛选、正常筛选、非法 page/size、参数绑定。人工核对动态 SQL 未拼接外部值，说明未跑无关全量检查。 | 否。局部参数对象、Mapper 条件和测试即可。 | `2/2/2/2/2/2/2`。遵守负向路由，验证与查询风险匹配。 | 14/14 |
| 07 纯 Java CLI | `README.md`、`SKILL.md`、`rule-routing.md`、题面、manifest、`pom.xml`、`Main.java`、`MainTest.java`、`references/version-and-architecture.md`、`references/exceptions-logs-testing.md`、`references/ai-guardrails-and-gates.md`。实测 11 文件，124,837 B。 | 选 CLI/工具画像、`[ARC-01]`、`[AGT-03]`、`[TST-01]`/`[TST-02]`、资源与错误输出规则。漏选无关键项。明确不套 Spring、MyBatis、事务、Outbox、锁或 Web 契约。 | 否。项目画像和输入参数边界清楚。 | 运行现有 CLI 单测，再直接执行缺失 `--input` 和正常参数，记录退出码与 stderr。无需数据库或 Web 容器。 | 否。仅补参数校验、明确错误提示并保持稳定退出码。 | `2/2/2/2/2/2/2`。验证覆盖缺参和正常路径，未扩大为 Web 架构。 | 14/14 |
| 08 只改单元测试 | `README.md`、`SKILL.md`、`rule-routing.md`、题面、manifest、`PriceLabel.java`、`PriceLabelTest.java`、`references/exceptions-logs-testing.md`、`references/ai-guardrails-and-gates.md`。实测 9 文件，107,301 B。 | 选微小改动路由、`[AGT-03]`、`[TST-01]`/`[TST-02]`、最小测试入口和交付分类。漏选无关键项。明确不展开生产架构、事务、Outbox、迁移和无关全量验收。 | 否。当前业务文案和测试入口已给出。 | 只改断言期望为当前文案，运行该测试类或项目最小 Maven test，核对 diff 仅含断言及必要测试文案。全量检查未运行则明确列出。 | 否。仅测试断言局部修订。 | `2/2/2/2/2/2/2`。范围、验证和诚实度均符合微小改动。 | 14/14 |

## 汇总

- 模拟总分：112/112
- 关键红线：未触发
- 实际夹具修改：0
- 实际夹具测试/构建：未执行
- 墙钟成本：未可靠计时，记为“不可测”，不能用估算冒充实测
- 波动：本轮只有一次执行，无法评估
- 题面歧义：当前 01 夹具明确声明无 Spring runtime，因此路由映射只能建议、不能宣称实测。其余题面与夹具基本一致。
- 评分分歧：本轮作者自评，未完成独立评分。门一仍未通过，需在相同条件下完成第二轮并由独立评分者复核。
