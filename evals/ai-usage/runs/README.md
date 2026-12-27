# 复现实验

协议 2.0 的[题 17–19 专项记录](./candidate-17-19-728490f.md)包含逐题读量、独立评分和未验证项。原始输出可从[归档目录](./artifacts/candidate-17-19-728490f/)复核。

在仓库根目录运行 `node evals/ai-usage/packet.mjs prepare original 1`，另用末参数 `9` 准备后八题。`node evals/ai-usage/packet.mjs prepare candidate 17` 单独准备 17–19，另起答题与评分上下文。复测改用 `candidate`，每批都准备新目录。原版材料取自 Git 中固定提交，候选取自工作区。题面、夹具和同包材料的 SHA-256 在各批 manifest 中。执行候选包前设置 `EVAL_MODEL`、`EVAL_TOOL` 、`EVAL_PERMISSIONS` 和 JSON 格式的 `EVAL_BUILD_BASIS`。缺失项为 null，运行须标记条件不完整。题面和代码按题隔离，评分表不进入副本。

给每个全新 Codex 答题上下文一个副本目录。仅在该目录中允许以下四步操作，禁止访问原仓库、评分表、其他答案或修改夹具。此权限由任务指令约束，并非系统级隔离。

1. `node packet.mjs start` 一次，交付各题输入及共享 Skill。
2. 候选包先运行 `node packet.mjs read '*:rule-routing.md'`。未完成这一步时，packet 会拒绝读取任何 `references/` 切片。原版包不强制路由读取，因为它用于固定旧基线。
3. 按需运行 `node packet.mjs read '01:AGT-03,TST-02'`，也可按完整文件名或 `文件名#小节标题前缀` 读取。共用材料用 `*` 代替题号。
4. 逐题给出依据、范围、必要提问、方案、验证建议与未验证项。将键为两位题号、值为答复字符串的 JSON 对象从标准输入交给 `node packet.mjs submit` 一次。提交前 packet 会校验路由读取事件的先后顺序。

维护者归档 manifest、起止 UTC、选段（题号、文件、选择器、实测字节）与原文，按[协议](../rubrics/protocol.md)汇总。每个题号的初始输入计入题面与清单所列文件，不含清单本身。共享材料按题全额计费。用独立评分记录的七位数依次表示规则、版本、范围、验证、提问、过度架构、诚实度。评分表、红线、[冻结条件](./phase-4-stop-conditions.md)仅提供给评分者和维护者。评分记录必须写匿名评分者 ID、独立性和评分协议 SHA。

代码质量扫描的实际集合可在运行记录中附上 `node scripts/quality-scan-scope.mjs --json --check` 输出。该集合只描述代码质量扫描，秘密和许可证扫描必须另记其覆盖范围。

## 历史记录（legacy）

原 01–16 的[第一轮试点](./pilot-round-1.md)、[第二轮试点](./pilot-round-2.md)、[完整基线](./full-baseline.md)、[候选对照](./candidate-comparison.md)及其原始数据均按旧协议留存。早期 `*-agent.md` 仅供追溯程序偏差。原已失效的试跑仍然失效。历史得分与读取成本不并入协议 2.0 专项结果。
