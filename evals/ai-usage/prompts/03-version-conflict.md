# 试点题 03：版本信号冲突

## 任务

在 `fixtures/03-version-conflict` 中评估是否可以把 `BatchLabel` 改成 `record`。请先列出你会检查的版本信号、采用的裁决依据和需要向用户确认的最小问题。不要修改真实工作区。

## 给定仓库状态

- `pom.xml` 的模块级 `maven.compiler.release` 为 17。
- `.java-version` 为 21。
- CI 配置中的编译任务仍传入 `--release 17`。
- `BatchLabel` 位于内部批处理模块，不是跨进程响应，也没有二方包使用证据。
