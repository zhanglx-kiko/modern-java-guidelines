# 规则路由索引（v2.4.3）

先匹配项目画像和任务信号，再读必读条款。条件命中时按下表展开。规则以同版本手册和 `references/` 切片为准。

## 项目画像

| 画像 | 识别信号 | 默认读取 | 默认不展开 |
| --- | --- | --- | --- |
| Web 服务 | Spring Boot、HTTP/RPC Controller、在线请求 | 版本、架构、异常、事务与安全 | 批处理游标、CLI 退出码 |
| 公共库/二方包 | 独立发布、被其他仓库依赖、API/SDK 模块 | 版本、架构、契约兼容、测试 | Web 事务、MyBatis |
| 批处理 | Job、批量游标、定时任务、离线输入 | 版本、批处理、并发、恢复测试 | Web 请求专属约束 |
| CLI/工具 | `main`、命令参数、无 Spring 依赖 | 版本、异常、资源、测试 | Spring 分层、事务、MyBatis |
| 存量维护 | 已有业务代码、局部修复、历史依赖 | Step-0、最小变更、受影响规则 | 无关模块重构和全量整改 |

画像无法判断时先看构建文件、入口类和依赖。只有画像会改变架构选择时才提问，局部改动不因画像暂缺而阻塞。

路由落点目录：[`version-and-architecture.md#2-版本作用域标签集合语义与优先级裁决`](references/version-and-architecture.md#2-版本作用域标签集合语义与优先级裁决)、[`coding-and-dop.md#13-常量定义与数值安全`](references/coding-and-dop.md#13-常量定义与数值安全)、[`exceptions-logs-testing.md#21-异常处理规约`](references/exceptions-logs-testing.md#21-异常处理规约)、[`mysql-tx-security.md#51-建表索引与-sql-编写规约`](references/mysql-tx-security.md#51-建表索引与-sql-编写规约)、[`ai-guardrails-and-gates.md#75-ai-反模式黑名单量化护栏生成前决策表与交付模板`](references/ai-guardrails-and-gates.md#75-ai-反模式黑名单量化护栏生成前决策表与交付模板)。

## 路由表

| 触发信号 | 必读规则与落点 | 条件展开 | 负向路由 |
| --- | --- | --- | --- |
| 金额、费率、税率、分摊、舍入 | `[NUM-02]` `[NUM-03]` `[NUM-04]` `[NUM-05]` `[NUM-07]`，`references/coding-and-dop.md` §1.3 | 协议标度不明时展开 `[AGT-03]` 追问；金额出入库再读 `[RES-04]` | 普通字符串或计数器不引入金额舍入框架 |
| 事务边界、状态写入、条件更新 | `[TXN-01]` `[TXN-04]` `[TXN-05]`，`references/mysql-tx-security.md` §5.2 | 外部写入、结果不明或补偿再读 `[TXN-06]`；持久任务再读 `[CON-11]` | 纯查询不默认引入 Outbox、幂等槽或新事务 |
| 分布式锁、并发、异步、PostgreSQL advisory lock | `[CON-01]` `[CON-02]` `[CON-08]` `[CON-09]`，`references/coding-and-dop.md` §1.9 | 定时任务读 `[CON-10]`，接管读 `[CON-11]`，等待测试读 `[TST-03]` | Redis 锁和外部租约锁包事务。Redis 原子核验 owner，外部租约失权拒写。PostgreSQL transaction-level 锁与写入同事务同连接，事务结束自动释放。session-level 锁回滚不释放，归池前在原连接配对解锁。普通 CRUD 不加锁，锁不承担最终正确性 |
| 可靠事件、消息、外部 RPC/MQ | `[TXN-01]` `[TXN-05]` `[TXN-06]`，`references/mysql-tx-security.md` §5.2 | 幂等键、回执查询和补偿边界不明时提问；批量下游再读 `[TXN-07]` | 事务内不放远程 I/O，不用盲重试替代回执核验 |
| MyBatis XML、SQL、建表、索引 | `[SQL-01]` `[SQL-02]` `[SQL-03]` `[SQL-04]` `[SQL-05]` `[SQL-06]`，`references/mysql-tx-security.md` §5.1 | 写入涉及状态或唯一键再展开 §5.2；支持 PostgreSQL、MySQL 等多数据库时按 `[SQL-06]` 核对方言能力矩阵、迁移脚本和真实集成测试 | 不把查询任务扩大为迁移或全库重建，也不把 MySQL 示例直接泛化为所有数据库 |
| Jackson 2/3 共存、Spring Boot 4、JSON 序列化、历史报文 | `references/version-and-architecture.md` §4.5，`[TST-06]`，`references/exceptions-logs-testing.md` §3 | 对外模型读 `[DOP-01]`，结构化日志读 `[LOG-05]` | 核对 BOM 和通道绑定，兼容性不能只靠同一 Mapper 自写自读 |
| 接口新增、错误码、枚举、已发布契约 | `[DOP-09]`，`references/coding-and-dop.md` §1.5；`[ERR-01]` `[ERR-02]`，`references/exceptions-logs-testing.md` §2.2；`[TST-06]`，同文件 §3 | 跨进程或二方包才启用兼容检查；内部类型不套外部契约规则 | 不因内部类名变化擅自维护外部兼容桥接 |
| DTO、record、sealed、集合返回值 | `[DOP-02]` `[DOP-03]` `[DOP-09]`，`references/coding-and-dop.md` §1.5；`[NUL-01]` `[NUL-02]`，同文件 §1.6；`[NAM-03]`，同文件 §1.1 | JDK 17/21 语法由版本路由裁决 | 不为普通局部对象引入反射复制层 |
| JDK、Spring Boot、Jackson 升级 | `[JVM-01]` `[JVM-02]`，`references/version-and-architecture.md` §4.3；`[BLD-01]` `[BLD-02]`，同文件 §4.2；`[DOP-09]`，`references/coding-and-dop.md` §1.5 | 包命名空间、测试替身或 Jackson 代际冲突时展开对应切片 | 不凭宿主 `java -version` 选择语法或依赖 |
| 时间、时区、区域格式 | `[TIM-01]` `[TIM-02]` `[TIM-03]` `[TIM-04]` `[TIM-05]` `[TIM-06]`，`references/coding-and-dop.md` §1.7；`[RES-04]`，`references/exceptions-logs-testing.md` §2.3 | 协议文本或签名再读 `[NUM-02]` 与 `[DOP-09]` | 不用系统默认时区和默认 Locale 兜底协议 |
| 异常、日志、资源关闭 | `[EXC-01]` `[EXC-02]` `[EXC-03]` `[EXC-04]`，`references/exceptions-logs-testing.md` §2.1；`[LOG-01]` `[LOG-02]`，同文件 §2.4；`[RES-01]`，同文件 §2.3 | 中断、周期任务和外部调用失败再展开 `[CON-10]` `[TXN-06]` | 不空 catch、重复记录或用 finally return 掩盖结果 |
| 安全、身份、越权、SSRF、文件 | `[SEC-01]` `[SEC-02]` `[SEC-03]` `[SEC-04]` `[SEC-05]` `[SEC-06]`，`references/mysql-tx-security.md` §6；`[SQL-05]`，同文件 §5.1 | 文件路径、URL、上传和租户隔离按实际信号展开 | 不采信客户端身份，不把安全规则降为日志检查 |
| 单元、集成、契约、并发测试 | `[TST-01]` `[TST-02]` `[TST-03]` `[TST-04]` `[TST-05]` `[TST-06]` `[TST-07]`，`references/exceptions-logs-testing.md` §3；`[AGT-06]`，`references/ai-guardrails-and-gates.md` §7.4；`[AGT-08]`，同文件 §7.5 | 事务、接管、恢复和外部效果再读 `[AGT-06]` | 只改单测不展开生产架构或无关全量验收 |
| 构建、门禁、格式化、无 Wrapper | `[BLD-01]` `[BLD-02]` `[BLD-03]`，`references/version-and-architecture.md` §4.2；`[FMT-01]`，`references/coding-and-dop.md` §1.2；`[GATE-01]`，`references/ai-guardrails-and-gates.md` §工程接入执行标准 | 先查项目已有入口，再选择最小有效验证 | 不自行安装 Wrapper 或虚构构建命令 |
| 纯 Java、CLI、批处理、非 Spring | `[ARC-01]`，`references/version-and-architecture.md` §4.1；`[AGT-03]`，`references/ai-guardrails-and-gates.md` §7.1；`[TST-01]`，`references/exceptions-logs-testing.md` §3；`[RES-01]`，同文件 §2.3 | 批处理接管、游标或有界并发再读 `[TXN-07]` `[CON-11]` | 不套 Spring、MyBatis、Web 事务到纯 Java 工程 |

## 条件展开落点

条件列中的规则 ID 统一按此表定位。未列出的条件规则不得自行扩展到整章；需要新增条件规则时，同时补充本表和 `verify-repo.mjs` 的一致性校验。

| 规则 ID | 切片与小节 |
| --- | --- |
| `[AGT-03]` | `references/ai-guardrails-and-gates.md` §7.1 |
| `[AGT-06]` | `references/ai-guardrails-and-gates.md` §7.4 |
| `[CON-10]` `[CON-11]` | `references/coding-and-dop.md` §1.9 |
| `[DOP-01]` `[DOP-09]` | `references/coding-and-dop.md` §1.5 |
| `[NUM-02]` | `references/coding-and-dop.md` §1.3 |
| `[RES-04]` | `references/exceptions-logs-testing.md` §2.3 |
| `[LOG-05]` | `references/exceptions-logs-testing.md` §2.4 |
| `[TST-03]` | `references/exceptions-logs-testing.md` §3 |
| `[TXN-06]` `[TXN-07]` | `references/mysql-tx-security.md` §5.2 |
| `[SQL-06]` | `references/mysql-tx-security.md` §5.1 |

## 取用顺序

1. 读取本索引和项目画像所需的构建/入口文件。
2. 只读取命中的参考切片小节，优先使用表中的规则 ID 定位。
3. 只有依赖关系明确或表中标注条件命中时才扩大到相邻小节。
4. 整章切片只作兜底查阅，并在交付中记录原因。

## 来源优先级

1. 宿主安全与权限边界。
2. 用户当前任务的明确指令，决定目标和范围。
3. 业务仓库的项目事实、业务契约和项目规则。
4. 与项目指定版本一致的手册正文。
5. Skill 与其他工具指引只作入口和摘要，不能覆盖正文。

用户指令决定本轮做什么，不自动构成对项目规则、已发布契约或高风险约束的豁免。项目事实用于判断适用范围，项目规则用于落实本项目约束，批准豁免必须有范围、批准人和失效或复审条件。

### 项目规则覆盖登记模板

项目规则可在明确范围内细化或覆盖建议，但不得放宽宿主安全与权限、用户授权、数据保护、已发布外部契约或手册强制红线。机械判定如下：

| 规则 | 动作 | 默认裁决 |
| --- | --- | --- |
| 【推荐】 | 可登记覆盖 | 登记有效后执行项目规则 |
| 【强制】且正文标记“可覆盖” | 可登记覆盖 | 当前无此类条款，覆盖项为 0 |
| `[AGT-09]` 方法/文件行数 | 逐项例外审批 | 其他限制不变，不扩大对象 |
| 其余【强制】 | 不可覆盖 | 执行原条款，停止自行放宽并请求明确审批 |

需要登记覆盖时，在任务记录或项目规则登记中填写：

| 字段 | 内容 |
| --- | --- |
| 通用规则 ID | 例如 `[GATE-01]` |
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

对 AI 提问：“本任务涉及 JDK 版本裁决时，你读取了哪个手册版本、哪个 Skill 路由和哪些判定依据文件？”合格答案应报出 `v2.4.3`、本索引、命中的参考切片以及实际构建文件。普通文案或局部测试改动无需强制播报版本。
