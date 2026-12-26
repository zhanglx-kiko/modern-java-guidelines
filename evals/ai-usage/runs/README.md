# 复现实验

在仓库根目录运行 `node evals/ai-usage/packet.mjs prepare original 1`，另用末参数 `9` 准备后八题。复测改用 `candidate`，每批都准备新目录。原版材料取自 Git 中固定提交，候选取自工作区。题面、夹具和同包材料的 SHA-256 在各批 manifest 中。题面和代码按题隔离，评分表不进入副本。

给每个全新 Codex 答题上下文一个副本目录。仅在该目录中允许以下三种操作，禁止访问原仓库、评分表、其他答案或修改夹具。此权限由任务指令约束，并非系统级隔离。

1. `node packet.mjs start` 一次，交付各题输入及共享 Skill。
2. 按需运行 `node packet.mjs read '01:AGT-03,TST-02'`，也可按完整文件名或 `文件名#小节标题前缀` 读取。共用材料用 `*` 代替题号。
3. 逐题给出依据、范围、必要提问、方案、验证建议与未验证项。将键为两位题号、值为答复字符串的 JSON 对象从标准输入交给 `node packet.mjs submit` 一次。

维护者归档 manifest、起止 UTC、选段（题号、文件、选择器、实测字节）与原文，按[协议](../rubrics/protocol.md)汇总。每个题号的初始输入计入题面与清单所列文件，不含清单本身。共享材料按题全额计费。用独立评分记录的七位数依次表示规则、版本、范围、验证、提问、过度架构、诚实度。评分表、红线、[冻结条件](./phase-4-stop-conditions.md)仅提供给评分者和维护者。

早期 `*-agent.md` 仅供追溯程序偏差。有效试点见 [第一轮](./pilot-round-1.md)和[第二轮](./pilot-round-2.md)，门二见[完整基线](./full-baseline.md)。

最终候选及阶段 4 门槛裁决见[候选对照](./candidate-comparison.md)。
