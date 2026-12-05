# 参与贡献与仓库维护指南

欢迎通过 Issue 或 Pull Request 参与《现代 Java 开发手册（凌霄版）》及配套工具链的共建与改进。

---

## 1. 提交问题与规则建议

为便于快速定位与复现，建议优先使用仓库内置的结构化 Issue 模板：

- **[规则探讨 / 修订建议](./.github/ISSUE_TEMPLATE/rule-proposal.yml)**：讨论既有规则（如 `[COL-05]`、`[TXN-04]`、`[AGT-08]`）的适用边界、例外条件，或提议补充新的现代 Java / Spring Boot / 数据库 / 安全 / AI 协同规约（表单必填：关联规则或目标章节、提议类型、真实工程痛点与理由；可选附正反例代码与 OpenJDK JEP / Javadoc 等参考依据）。新增规则建议先提 Issue 达成共识后再提交 PR。
- **[检查规则 / 门禁或 AI 指引问题反馈](./.github/ISSUE_TEMPLATE/inspection-feedback.yml)**：反馈 IntelliJ IDEA 检查方案（`Lingxiao-JDK8` / `JDK21` / `JDK25`）误报或漏报、CI 门禁配置问题、Agent Skill / AI 指引偏差、在线文档站或 [GitHub Releases](https://github.com/zhanglx-kiko/modern-java-guidelines/releases) 附件异常（表单必填：受影响组件、运行环境信息、最小复现代码或步骤、实际与预期表现）。

---

## 2. 单一事实源（SSOT）与派生文件同步关系

仓库内多处产物由源文件自动生成，**请勿跳过源文件直接手改派生文件**，否则线上 CI（[`.github/workflows/verify.yml`](./.github/workflows/verify.yml)）会检测到未同步差异并阻断合并：

| 修改的源文件 | 必须同步运行的命令与需核对的关联文件 |
| --- | --- |
| [现代 Java 开发手册（凌霄版）.md](./%E7%8E%B0%E4%BB%A3%20Java%20%E5%BC%80%E5%8F%91%E6%89%8B%E5%86%8C%EF%BC%88%E5%87%8C%E9%9C%84%E7%89%88%EF%BC%89.md) | 1. **必跑切片同步**：在仓库根目录使用 PowerShell 7 运行 `pwsh -File ./scripts/build-skill-references.ps1`，更新 [`skills/modern-java-guidelines/references/`](./skills/modern-java-guidelines/references/)；<br>2. **按变更性质联动核对**：若新增、删除或修改了规则编号、【强制】条款、量化阈值、跨版本适用边界或自动化门禁映射，请同步核对手册「附录门禁表」、英文规则速查索引 [`site/en/rule-reference.md`](./site/en/rule-reference.md)（`verify-repo.mjs` 会自动对账全部规则编号 1:1 对齐）、[`skills/modern-java-guidelines/SKILL.md`](./skills/modern-java-guidelines/SKILL.md)、[`ai/`](./ai/) 下 7 份中英文项目指引、[`idea/`](./idea/) 检查规则、[`configs/`](./configs/) 门禁配置、[`examples/`](./examples/) 配对示例及 [`README.md`](./README.md) / [`README_EN.md`](./README_EN.md) 中的统计说明。 |
| [`idea/codestyle/`](./idea/codestyle/) · [`idea/inspections/`](./idea/inspections/) · [`idea/templates/`](./idea/templates/) | 1. **必跑归档打包**：在仓库根目录使用 PowerShell 7 运行 `pwsh -File ./scripts/build-idea-artifacts.ps1`，重新生成 [`idea/project-template/`](./idea/project-template/)（代码样式与 JDK 21 默认检查方案）、[`examples/.idea/`](./examples/.idea/) 示例检查方案及 [`idea/dist/lingxiao-idea-settings.zip`](./idea/dist/lingxiao-idea-settings.zip)；<br>2. 若新增或修改了实时代码模板（`Lingxiao.xml`）或默认关闭的上下文检查项，请同步更新 [`README.md`](./README.md)、[`README_EN.md`](./README_EN.md)、[`site/getting-started.md`](./site/getting-started.md) 与 [`site/en/getting-started.md`](./site/en/getting-started.md) 中对应的说明表格。 |
| [`README.md`](./README.md) / [`README_EN.md`](./README_EN.md) 中的接入说明 | 若改动涉及 AI、IDEA 或 CI 接入步骤，请保持中英文 README 与在线文档站 [`site/getting-started.md`](./site/getting-started.md)、[`site/en/getting-started.md`](./site/en/getting-started.md) 口径一致。 |
| [`site/`](./site/) 在线文档站 | `site/guide/` 与 `site/public/` 为构建期自动生成目录（已在 `.gitignore` 中排除），执行 `npm --prefix site run docs:dev` 或 `docs:build` 时会自动从根目录手册正文与 `idea/dist/` 同步（若刚修改过 `idea/`，请先运行 `build-idea-artifacts.ps1` 再构建站点）。 |

### 条款编写与版本号约定

- **规则条目格式**：正文规则统一采用 `序号. **[分类缩写-两位编号]【约束等级】** \`[版本作用域]\` 规则描述`（如 `1. **[NAM-01]【强制】** \`[全版本]\` ...`），章节标题保持二级（`##`）至三级（`###`）连续层级，避免跳级。
- **版本号管理**：日常问题修复、规则修订与补充 PR **请保持当前版本号不变**；发版时由维护者统一递增全仓版本号并发布 GitHub Release（含更新设置 ZIP 与带书签 PDF）。

---

## 3. 提交 Pull Request 前的本地自检流程

### 环境前置要求

- **Git**（仓库 [`.gitattributes`](./.gitattributes) 已锁定文本文件 `LF` 换行，Windows 下请保持 UTF-8 无 BOM 与 `LF` 换行）
- **宿主 JDK（运行 Maven 与 `javac`）**：样板工程通过 `<release>21</release>` 锁定目标字节码为 Java 21，并启用了 NullAway `JSpecifyMode=true` 与 `-XDaddTypeAnnotationsToSymbol=true`。当使用 JDK 21 运行 Maven 时，须使用支持该 `javac` 参数的 **OpenJDK 21.0.8 或更新的 21 系列补丁**（如 **Eclipse Temurin 21.0.8+**；**Oracle JDK 21 不适用**，早于 `21.0.8` 的 21 补丁亦不支持）；也可使用 **JDK 22+（如 JDK 25 LTS）** 作为宿主 `JAVA_HOME`。若本机默认 `JAVA_HOME` 指向 JDK 8 或不兼容发行版，执行 Maven 前请先在当前终端切换 `JAVA_HOME`（PowerShell：`$env:JAVA_HOME = '你的Temurin21或JDK25路径'`；Bash：`export JAVA_HOME=/path/to/temurin-21`）
- **Maven 3.9+**（已加入 `PATH`，`examples/` 使用系统 `mvn` 命令）
- **Node.js 20+**（含 `npm`；线上 CI 使用 Node.js 22 与 Eclipse Temurin JDK 21）
- **跨平台 PowerShell 7（`pwsh`）**（两个 `.ps1` 脚本均声明了 `#Requires -Version 7.0`，不可使用 Windows 旧版 `powershell.exe` 5.1 替代）

### 本地完整校验命令

在仓库根目录依次执行以下命令：

```bash
# 1. 重新生成并同步 IDEA 与 Agent Skill 派生文件
pwsh -File ./scripts/build-idea-artifacts.ps1
pwsh -File ./scripts/build-skill-references.ps1

# 2. 编译并执行示例工程单测、§7.3 集成测试及 Spotless / PMD / NullAway / ArchUnit 门禁（宿主 JAVA_HOME 为 OpenJDK 21.0.8+ 如 Temurin 21.0.8+，或 JDK 25）
mvn -f examples/pom.xml -B verify

# 3. 使用锁定的依赖构建在线文档站，并运行全仓一致性与站内搜索回归校验
npm --prefix site ci
npm --prefix site run docs:build
node ./scripts/verify-repo.mjs --with-site

# 4. 检查工作区变更，确保脚本更新的派生文件（如 references/、.idea/、.zip）一并纳入 git add
git status
```

> **本地自检与线上 CI 的关系**：本地执行第 1 步会直接更新工作区内的派生文件，第 4 步通过 `git status` 确认将其一并提交（若本次 PR 未修改 `idea/` 目录，却因跨平台底层 zlib 压缩流差异使 `lingxiao-idea-settings.zip` 出现变更，执行 `git checkout -- idea/dist/lingxiao-idea-settings.zip` 还原即可）；线上 [Verify 工作流](./.github/workflows/verify.yml) 会在重跑同步脚本后校验派生目录零未提交差异，并通过 `verify-repo.mjs` 逐条目解压校验 `lingxiao-idea-settings.zip` 与 `idea/` 源文件字节完全一致。

`scripts/verify-repo.mjs --with-site` 会自动执行以下 6 项门禁断言：
1. 全部受管文本文件符合 [`.editorconfig`](./.editorconfig)（UTF-8 无 BOM、非 `.bat`/`.cmd` 统一 `LF` 换行、文件末尾保留换行符）；
2. 手册规则编号全局唯一且与英文规则速查索引 `site/en/rule-reference.md` 1:1 对齐，全仓 19 处核心版本标识（含手册、中英文 `README`、`examples/pom.xml`、`site/*`、`SKILL.md` 与 `ai/*`）严格一致；
3. `SKILL.md` Frontmatter 与 `agents/openai.yaml` 符合 Agent Skills 规范；
4. 全仓 Markdown 相对路径、徽章与嵌套链接、精确 GitHub 标题锚点及本仓文件 URL 零断链；
5. `lingxiao-idea-settings.zip` 内部条目顺序、正斜杠路径及解压后字节与 `idea/` 源文件完全一致；
6. 在线文档站分章标题层级连续无跳级（`H1 -> H2 -> H3`）、编译产物 HTML 全站链接与锚点可达、且站内搜索对规则编号与中英文高频词精准命中。

---

## 4. 格式与开源许可约定

- **最小化变更**：请仅修改与当前 PR 主题相关的文件与段落，使用 `npm --prefix site ci` 而非 `npm install` 以免无故改写 `site/package-lock.json`。
- **许可证**：提交的贡献默认按照本仓库的 [Apache License 2.0](./LICENSE) 授权发布。
