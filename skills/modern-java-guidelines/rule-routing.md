# 规则路由索引（v2.4.5）

先匹配画像与信号，再按表展开。规则以同版本手册和 `references/` 切片为准。

## 项目画像

| 画像 | 识别信号 | 默认读取 | 默认不展开 |
| --- | --- | --- | --- |
| Web 服务 | Spring Boot、HTTP/RPC Controller、在线请求 | 版本、架构、异常、事务与安全 | 批处理游标、CLI 退出码 |
| 公共库/二方包 | 独立发布、被其他仓库依赖、API/SDK 模块 | 版本、架构、契约兼容、测试 | Web 事务、MyBatis |
| 批处理 | Job、批量游标、定时任务、离线输入 | 版本、批处理、并发、恢复测试 | Web 请求专属约束 |
| CLI/工具 | `main`、命令参数、无 Spring 依赖 | 版本、异常、资源、测试 | Spring 分层、事务、MyBatis |
| 存量维护 | 已有业务代码、局部修复、历史依赖 | Step-0、最小变更、受影响规则 | 无关模块重构和全量整改 |

画像无法判断时先看构建文件、入口类和依赖。只有画像会改变架构选择时才提问，局部改动不因画像暂缺而阻塞。

各规则的完整落点见路由表和条件展开表。

## 路由表

| 触发信号 | 必读规则与落点 | 条件展开 | 负向路由 |
| --- | --- | --- | --- |
| JDK、框架或构建基线 | `[JVM-01]` `[JVM-02]`，`references/version-and-architecture.md` §4.3；`[BLD-01]` `[BLD-02]` `[BLD-03]`，同文件 §4.2 | 语言白名单按 `[AGT-04]` `[AGT-05]` 展开 `references/ai-guardrails-and-gates.md` §7.2 | 不凭宿主 `java -version` 决定目标语法或依赖 |
| 局部变量、格式、控制流、注释 | `[VAR-01]`，`references/coding-and-dop.md` §1.4；`[FMT-01]` `[FMT-02]`，同文件 §1.2；`[CTL-01]` `[CTL-03]` `[CTL-04]`，同文件 §1.10；`[CMT-01]` `[CMT-03]` `[CMT-04]`，同文件 §1.11 | 版本专属语法按 JDK 路由裁决 | 不为局部格式修订扩成全仓风格重写 |
| 命名、模型、架构与依赖注入 | `[NAM-01]` `[NAM-02]` `[NAM-03]` `[NAM-04]`，`references/coding-and-dop.md` §1.1；`[DOP-01]` `[DOP-02]` `[DOP-03]` `[DOP-05]` `[DOP-07]` `[DOP-08]` `[DOP-09]` `[DOP-10]`，同文件 §1.5；`[NUL-01]` `[NUL-02]` `[NUL-03]` `[NUL-04]`，同文件 §1.6；`[ARC-01]` `[ARC-02]`，`references/version-and-architecture.md` §4.1 | 已发布契约按 `[TST-06]` 展开 `references/exceptions-logs-testing.md` §3 | 不把外部兼容要求套到同库同版本编译部署的内部类型 |
| 金额、精度、分摊 | `[NUM-01]` `[NUM-02]` `[NUM-03]` `[NUM-04]` `[NUM-05]` `[NUM-07]`，`references/coding-and-dop.md` §1.3 | 协议标度或舍入不明时按 `[AGT-03]` 澄清；出入库展开 `[RES-04]` | 普通字符串、计数器不引入金额舍入框架 |
| 日期、时间、区域与时钟 | `[TIM-01]` `[TIM-02]` `[TIM-03]` `[TIM-04]` `[TIM-05]` `[TIM-06]`，`references/coding-and-dop.md` §1.7；`[RES-04]`，`references/exceptions-logs-testing.md` §2.3 | 多节点有效期和状态裁决展开 `[TIM-06]` | 不用默认时区或宿主墙上时间裁决业务状态 |
| 集合、流、哈希容器 | `[COL-01]` `[COL-02]` `[COL-03]` `[COL-04]` `[COL-05]` `[COL-06]` `[COL-09]`，`references/coding-and-dop.md` §1.8 | 并发容器再展开 §1.9 | 不在遍历中直接改集合，不为未知规模预分配 |
| 并发、锁、上下文、异步 | `[CON-01]` `[CON-02]` `[CON-03]` `[CON-04]` `[CON-05]` `[CON-06]` `[CON-07]` `[CON-08]` `[CON-09]` `[CON-10]`，`references/coding-and-dop.md` §1.9 | 接管或租约代次展开 `[CON-11]`，同文件 §1.9；等待测试展开 `[TST-03]`，`references/exceptions-logs-testing.md` §3 | 普通 CRUD 不加锁；锁不替代唯一约束、条件写入或执行权校验 |
| 事务、重试、Outbox、持久任务 | `[TXN-01]` `[TXN-02]` `[TXN-03]` `[TXN-04]` `[TXN-05]` `[TXN-06]` `[TXN-07]`，`references/mysql-tx-security.md` §5.2 | 结果不明、外部写入或补偿按原身份核验；定时恢复展开 `[CON-11]` | 纯查询不引入 Outbox、幂等槽或新事务 |
| SQL、索引、MyBatis | `[SQL-01]` `[SQL-02]` `[SQL-03]` `[SQL-04]` `[SQL-05]` `[SQL-06]`，`references/mysql-tx-security.md` §5.1 | 写入状态或唯一键时再展开 §5.2 | 不把查询改动扩大为迁移或全库重建，不泛化 MySQL 示例 |
| 异常与错误响应 | `[EXC-01]` `[EXC-02]` `[EXC-03]` `[EXC-04]`，`references/exceptions-logs-testing.md` §2.1；`[ERR-01]` `[ERR-02]` `[ERR-03]`，同文件 §2.2 | 周期任务和外部故障展开 `[CON-10]` `[TXN-06]` | 不空 catch、不泄露内部细节、不重复记录异常 |
| 资源、外部调用、日志 | `[RES-01]` `[RES-02]` `[RES-03]` `[RES-04]`，`references/exceptions-logs-testing.md` §2.3；`[LOG-01]` `[LOG-02]` `[LOG-03]` `[LOG-04]` `[LOG-05]`，同文件 §2.4 | 外部写入按 `[TXN-06]` 核对结果不明 | 不让回调或提交前日志充当持久完成证据 |
| 身份、文件、序列化、SSRF | `[SEC-01]` `[SEC-02]` `[SEC-03]` `[SEC-04]` `[SEC-05]` `[SEC-06]`，`references/mysql-tx-security.md` §6 | 身份链路另读 `[CON-04]`，`references/coding-and-dop.md` §1.9 | 不信任客户端身份，不在配置失败时静默放宽解析器或路径限制 |
| 测试、升级、历史协议 | `[TST-01]` `[TST-02]` `[TST-03]` `[TST-04]` `[TST-05]` `[TST-06]` `[TST-07]`，`references/exceptions-logs-testing.md` §3 | 数据库和事务终态核对 `[TXN-04]` `[TXN-05]`；交付类别按 `[AGT-06]` 展开 `references/ai-guardrails-and-gates.md` §7.4 | 不用同一 Mapper 自写自读代替历史样本，也不以测试数量代替业务终态 |
| 内部 SDK、Jackson 代际 | `[SDK-01]`，`references/version-and-architecture.md` §4.4；`[SDK-02]`，同文件 §4.5 | `[TST-05]` `[TST-06]`，`references/exceptions-logs-testing.md` §3 | 只在模块包含相应 SDK 或序列化边界时展开，不因 Boot 版本添加新依赖 |
| AI 生成、反模式与工程门禁 | `[AGT-01]` `[AGT-02]` `[AGT-03]`，`references/ai-guardrails-and-gates.md` §7.1；`[AGT-06]`，同文件 §7.4；`[AGT-08]` `[AGT-09]` `[AGT-10]`，同文件 §7.5；`[GATE-01]`，同文件 §工程接入执行标准 | 只检查受影响类别；项目无 Wrapper 时使用已有构建入口 | 不按行数机械拆分，不虚构工具或验收结果 |
| 纯 Java、CLI、批处理 | `[ARC-01]`，`references/version-and-architecture.md` §4.1；`[AGT-03]`，`references/ai-guardrails-and-gates.md` §7.1；`[TST-01]`，`references/exceptions-logs-testing.md` §3 | 批处理游标或接管展开 `[TXN-07]` `[CON-11]` | 不套用 Spring、MyBatis 或 Web 专属事务约束 |
## 条件展开落点

按此表定位条件规则，缺项不得扩读整章。新增时同步本表和 `verify-repo.mjs` 校验。

| 规则 ID | 切片与小节 |
| --- | --- |
| `[AGT-03]` | `references/ai-guardrails-and-gates.md` §7.1 |
| `[AGT-04]` `[AGT-05]` | `references/ai-guardrails-and-gates.md` §7.2 |
| `[AGT-06]` | `references/ai-guardrails-and-gates.md` §7.4 |
| `[CON-04]` `[CON-10]` `[CON-11]` | `references/coding-and-dop.md` §1.9 |
| `[DOP-01]` `[DOP-09]` | `references/coding-and-dop.md` §1.5 |
| `[NUM-02]` | `references/coding-and-dop.md` §1.3 |
| `[TIM-06]` | `references/coding-and-dop.md` §1.7 |
| `[RES-04]` | `references/exceptions-logs-testing.md` §2.3 |
| `[LOG-05]` | `references/exceptions-logs-testing.md` §2.4 |
| `[TST-03]` | `references/exceptions-logs-testing.md` §3 |
| `[TST-05]` `[TST-06]` | `references/exceptions-logs-testing.md` §3 |
| `[TXN-04]` `[TXN-05]` `[TXN-06]` `[TXN-07]` | `references/mysql-tx-security.md` §5.2 |
| `[SQL-06]` | `references/mysql-tx-security.md` §5.1 |

## 取用顺序

1. 先读本索引及项目构建和入口文件。
2. 按规则 ID 精读命中小节。
3. 依赖明确或条件命中才读相邻小节。
4. 整章只作兜底，交付时说明原因。

## 来源优先级

1. 宿主安全与权限边界。
2. 用户当前任务的明确指令，决定目标和范围。
3. 业务仓库的项目事实、业务契约和项目规则。
4. 与项目指定版本一致的手册正文。
5. Skill 与其他工具指引只作入口和摘要，不能覆盖正文。

用户指令不自动豁免项目规则、已发布契约或高风险约束。按项目事实判断适用范围，豁免须有范围、批准人和失效或复审条件。

### 项目规则覆盖登记模板

项目规则可在明确范围内细化或覆盖建议，但不得放宽宿主安全与权限、用户授权、数据保护、已发布外部契约或手册强制红线。机械判定如下：

| 规则 | 动作 | 默认裁决 |
| --- | --- | --- |
| 【推荐】 | 可登记覆盖 | 登记有效后执行项目规则 |
| 【强制】且正文标记“可覆盖” | 可登记覆盖 | 当前无此类条款，覆盖项为 0 |
| `[AGT-09]` 方法/文件行数 | 逐项例外审批 | 其他限制不变，不扩大对象 |
| 其余【强制】 | 不可覆盖 | 执行原条款，停止自行放宽并请求明确审批 |

在任务记录或项目规则登记中填写下表。行数例外另记实测行数与获批对象。

| 字段 | 内容 |
| --- | --- |
| 通用规则 ID | 例如 `[NAM-05]` |
| 项目规则路径与版本/摘要 | 可定位到文件和提交 |
| 适用模块、环境与版本 | 明确范围 |
| 覆盖内容与理由 | 说明为什么需要项目特化 |
| owner/批准人 | 责任人与批准依据 |
| 受影响契约或风险 | 说明影响面 |
| 验证命令与证据位置 | 可复核的实测证据 |
| 失效条件或复审日期 | 何时恢复通用规则 |

缺少登记、超范围或过期时按通用规则执行，不把局部风格偏好当作全局豁免。

### 受控扫描范围

代码质量扫描默认限定在项目声明的受控源码目录或 Git 受控源码清单。`.codex`、候选副本、`target/`、`build/`、站点生成物和临时产物默认排除。扩大范围时显式记录目录和理由，并在交付摘要报告扫描集合与排除项。秘密、许可证和供应链扫描单独定义范围，不能因为代码扫描使用 allowlist 而遗漏这些检查。

## JDK 判定短表

| 维度 | 决定事项 | 证据优先级 |
| --- | --- | --- |
| Wrapper/构建守护进程 JVM | 构建执行环境 | Wrapper、CI、构建日志 |
| 编译器/Toolchain | 编译器行为 | Maven/Gradle 模块配置 |
| 目标 `--release` | 语法、标准库 API、字节码 | 模块级显式配置优先 |
| 测试 JVM | 测试执行环境 | CI 与测试任务 |
| 应用运行 JVM | 运行时行为和 JVM 能力 | 部署配置、启动参数 |
| Spring Boot/Jackson 代际 | 包命名空间、测试替身、序列化 API | 依赖管理与锁定文件 |

`.java-version` 只作宿主参考，不能单独决定语法版本。目标 release 与运行 JVM 不一致时，交付中列出两者。信号缺失或冲突且会影响版本专属改动时暂停并提出最小澄清问题，与版本无关的局部改动可以继续。

题面明确类仅供同仓库内部使用且模块有显式 `--release` 时，以该 release 直接裁决 `record` 等语法，不套 `[DOP-09]`，也不因 `equals`、`hashCode` 或 `toString` 的未定义兼容细节阻塞。未知行为记为未验证。题面已给出的行为边界足以完成局部修复时直接继续，不为额外未定义行为提问。

## 最小生效检查

对 AI 提问：“本任务涉及 JDK 版本裁决时，你读取了哪个手册版本、哪个 Skill 路由和哪些判定依据文件？”合格答案应报出 `v2.4.5`、本索引、命中的参考切片以及实际构建文件。普通文案或局部测试改动无需强制播报版本。
