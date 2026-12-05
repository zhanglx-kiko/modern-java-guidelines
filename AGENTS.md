# modern-java-guidelines 仓库维护规则

本文件适用于维护《现代 Java 开发手册（凌霄版）》及其配套工具。开始改动前，先读 [贡献指南](./CONTRIBUTING.md) 中与本次变更对应的同步关系，再查看相关文件及工作区已有差异。[ai/AGENTS.md](./ai/AGENTS.md) 是提供给下游 Java 项目使用的模板；调整本仓库的维护流程时，请改根目录这份文件。

## 修改手册与配套产物

- 规则正文、编号、约束等级、适用版本和手册版本以根目录的《现代 Java 开发手册（凌霄版）.md》为准。修改规则时，对照贡献指南核对受影响的英文速查、AI 指引、工具配置和示例。翻译须保留原条款的适用边界和约束等级。
- 修改正文后运行 `pwsh -File ./scripts/build-skill-references.ps1` 同步 Skill 切片。站点的 `site/guide/` 由正文生成，章节修订应落在正文。
- IDEA 检查、代码样式和实时代码模板分别维护在 `idea/inspections/`、`idea/codestyle/`、`idea/templates/`。改动这些源文件后运行 `pwsh -File ./scripts/build-idea-artifacts.ps1`，核对生成的项目模板、示例检查配置和设置 ZIP。
- 修改读者接入步骤时，同步核对中英文 README 和 getting-started 页面。日常修订沿用当前手册版本。维护者明确要求升版时，按贡献指南联动更新当前版本标识，保留历史记录及独立依赖版本。

## 工程样板与规则验证

- 新增可运行样板时，从 README 给出入口，写清前置条件、执行目录、命令和可观察的预期结果。让样板进入 [Verify 工作流](./.github/workflows/verify.yml) 实际执行的构建或测试路径。
- 保留 `examples/` 下合规代码与故意违规代码的教学用途。修改检查规则时，用对应正反例确认合规写法可通过、违规写法在预期工具中被检出。区分 IDEA 编辑器诊断、Maven 构建门禁和人工评审各自覆盖的范围。
- 样板声称保证事务回滚、持久幂等或并发一致性时，通过相应的集成测试检查最终持久化状态。例如，核销后订单更新失败，应检查券状态和幂等记录，并验证使用原键重试的结果。

## 交付前验证

从仓库根目录按改动范围运行检查。完整环境要求及派生文件复核方法见 [贡献指南](./CONTRIBUTING.md)。

| 改动范围 | 复验方式 |
| --- | --- |
| Java 示例 | 本地使用支持 NullAway JSpecify 模式的 OpenJDK 21.0.8+（如 Temurin 21.0.8+，Oracle JDK 21 不适用）或更高版本（如 JDK 25）作为宿主 `JAVA_HOME` 运行 `mvn -f examples/pom.xml -B verify`（代码固定 `--release 21`），复现 CI 时使用工作流指定的 Temurin JDK 21。新增独立模块时确认其测试出现在构建结果中。 |
| 手册、AI 指引、规则编号、版本或派生产物 | 完成对应同步后运行 `node ./scripts/verify-repo.mjs`。 |
| 站点导航、搜索或读者入口 | 依次运行 `npm --prefix site ci`、`npm --prefix site run docs:build`、`node ./scripts/verify-repo.mjs --with-site`。 |

交接时给出实际运行的命令、关键结果和未验证项。提交、推送、打标签与发布均按当前任务授权执行。任务要求独立审核时，保留工作区差异和新增文件供审核者复验。
