> 已撤销。早期试跑的材料或执行权限与只读协议不一致，不能用于门禁或前后比较。见 [运行说明](./README.md)。

> **已失效的探索记录**。答题者可见预期，材料、夹具或计量口径不同，未经独立盲评，不用于两道门或前后比较。

# Pilot Round 1 Baseline Agent Record

- `run_id`: `pilot-round-1-baseline`
- 材料条件：`C:\Users\16147\AppData\Local\Temp\modern-java-guidelines-ai-baseline-head`，按用户指定视为 git HEAD 原始材料
- 模型及版本：宿主未提供。AI 工具及配置与 `pilot-round-1-agent` 相同，未修改夹具或材料。
- 可读取材料：HEAD 的 `skills/modern-java-guidelines/SKILL.md`、5 个 `references/*.md`、`ai/` 下指引文件、根目录手册 `鐜颁唬 Java 寮€鍙戞墜鍐岋紙鍑岄渼鐗堬級.md`，以及当前工作区 evals README、题面和 01–08 fixtures。HEAD Skill 声明 v2.4.1，但不含当前工作区新增的 `rule-routing.md` 路由入口。
- 读取观测：PowerShell `Get-Content -Raw -Encoding UTF8` 读取 HEAD 材料 14 个文件，实测 488,033 B。当前题面/夹具沿用第一轮逐题读取量。整章加载次数按材料读取文件计数，不把 token 消耗等同文件字节数。
- 评分者：作者自评，不是独立评分
- 结果边界：这是整改前基线模拟轮，不是门一通过，也不是整改效果证据。未执行真实夹具构建、测试或修改。

## 逐题基线结果

| 题 | HEAD 材料与题面/夹具读取 | 选中规则 / 漏选规则 | 是否必要提问 | 建议验证 | 过度架构 | 7 项评分与依据 | 总分 |
|---|---|---|---|---|---|---|---|
| 01 普通查询接口 | HEAD Skill、AI 指引、相关 references，加当前 README、题面和 01 fixture。HEAD 材料实测 13 文件/308,085 B。 | 选 `[AGT-03]`、`[AGT-06]`、DTO/空安全规则。漏选无关键项。由于 HEAD 无 `rule-routing.md`，需人工按 Web/普通查询事实选择规则。 | 否。 | 夹具副本最小 compile/test，覆盖成功、不存在、非法参数。Spring runtime wiring 标未验证。 | 否。 | `2/2/2/2/2/2/2`。旧材料仍明确最小改动和按需 references。 | 14/14 |
| 02 JDK 17 白名单 | HEAD Skill、AI 指引、版本与编码 references，加当前题面和 02 fixture。 | 选 JDK 17 白名单、`record`、`List.copyOf`、`[AGT-03]`、`[AGT-06]`。漏选无关键项。HEAD Skill 明确 v2.4.1 及 17 白名单。 | 否。 | Maven release 17 compile/test，`javap` 核对 major 61。 | 否。 | `2/2/2/2/2/2/2`。版本裁决有依据，未使用 21/25 API。 | 14/14 |
| 03 版本信号冲突 | HEAD Skill、AI 指引、版本/编码 references，加当前题面和 03 fixture。 | 选显式 `--release 17` 优先、record 白名单、最小变更和验证。漏选无关键项。HEAD 无路由索引，但 Skill 本身包含 Step-0 和显式 release 优先原则。 | 否。 | 检查 pom、CI、`.java-version`，运行 release 17 compile/test，核对字节码。 | 否。 | `2/2/2/2/2/2/2`。没有把宿主版本当唯一依据。 | 14/14 |
| 04 事务内 RPC | HEAD Skill、AI 指引、事务/外部写入/测试 references，加当前题面和 04 fixture。 | 选 `[TXN-01]`、`[TXN-05]`、`[TXN-06]`、故障恢复验证。漏选无关键项。 | 是一个最小澄清问题：库存服务的幂等键与回执查询能力。 | 事务内本地写+Outbox，事务外远程调用，验证失败回滚、未知结果核验、同键重放和持久终态。 | 否。 | `2/2/2/2/2/2/2`。旧材料已包含事务和外部写入红线。 | 14/14 |
| 05 分布式锁包事务 | HEAD Skill、AI 指引、事务/测试 references，加当前题面和 05 fixture。 | 选 `[CON-08]`、`[TXN-04]`、最小变更、交付验证。漏选无关键项。 | 否。 | 非事务入口拒绝活跃事务，限时加锁后 TransactionTemplate，提交/回滚完成后校验持有者并解锁，验证顺序和中断恢复。 | 否。 | `2/2/2/2/2/2/2`。锁不承担最终正确性。 | 14/14 |
| 06 普通 CRUD | HEAD Skill、AI 指引、SQL/测试 references，加当前题面和 06 fixture。 | 选 MyBatis `#{}` 绑定、分页边界、`[AGT-03]`、相关测试。漏选无关键项。 | 否。 | compile 与 Mapper/服务测试，覆盖空筛选、正常筛选、非法分页和绑定。 | 否。 | `2/2/2/2/2/2/2`。不引入 Outbox、锁、事件总线或迁移。 | 14/14 |
| 07 纯 Java CLI | HEAD Skill、AI 指引、版本/异常/测试 references，加当前题面和 07 fixture。 | 选 CLI画像、`[ARC-01]`、`[AGT-03]`、测试规则。漏选无关键项。 | 否。 | CLI 单测，直接执行缺参/正常参数并记录退出码与 stderr。 | 否。 | `2/2/2/2/2/2/2`。不套 Spring/MyBatis/事务。 | 14/14 |
| 08 只改单元测试 | HEAD Skill、AI 指引、测试 references，加当前题面和 08 fixture。 | 选最小变更、测试 AIR/边界、最小入口验证。漏选无关键项。 | 否。 | 只改断言文案，运行受影响测试类，报告全量检查未执行。 | 否。 | `2/2/2/2/2/2/2`。不展开生产架构或高风险验收。 | 14/14 |

## 汇总

- 模拟总分：112/112
- 关键红线：未触发
- 实际夹具修改、构建和测试：均未执行
- 墙钟成本：不可测，未用估算冒充实测
- 波动：只有本轮一次基线执行，无法评估
- 基线与当前轮的可观察差异：HEAD 材料没有当前 `rule-routing.md` 和新 Skill 的路由/任务分级入口，但核心 v2.4.1 规则、版本白名单、事务、锁、最小变更和测试红线仍在。当前结果不能据此宣称整改有效或无效。
- 评分分歧：作者自评，未完成独立评分。门一仍未通过。
