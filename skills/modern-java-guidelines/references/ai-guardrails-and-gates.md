# AI 协同专项规约与自动化门禁映射参考（第七章及附录）

## 第七章 AI 智能体协同编码专项规约

> 本章专为 AI Coding Agent 设计，通过精确边界定义、互斥决策表、反模式黑名单与完整黄金样板，消除大模型训练语料滞后带来的版本幻觉、过度工程化与并发资损隐患。

### 7.1 AI 编码红线与防幻觉铁律

1. **[AGT-01]【强制】** `[全版本]` **零 API 幻觉、精确包命名空间与零擅自加依赖铁律**：
   * **严禁生成已撤回或预览态 API**：严禁生成已彻底移除的字符串模板 `STR."..."`；严禁在生产代码中生成 JDK 25 仍处预览态的 `StructuredTaskScope`、`StableValue`、`switch` 基本类型模式；严禁生成 `ScopedValue` 已删除的预览旧签名 `runWhere` / `callWhere` / `getWhere` 及必抛 NPE 的 `ScopedValue.orElse(null)`；
   * **精确区分 Jakarta EE 迁移包与 Java SE 原生 `javax.*` 包**：Spring Boot 3.x / 4.x 中已迁移的 Jakarta EE 规范包（`jakarta.servlet.*`、`jakarta.validation.*`、`jakarta.persistence.*`、`jakarta.annotation.*`、`jakarta.transaction.*`）必须 100% 使用 `jakarta.*`；**但 JDK 标准库自带的 `javax.sql.DataSource`、`javax.crypto.*`、`javax.net.ssl.*`、`javax.xml.*`、`javax.annotation.processing.*` 仍属 Java SE 核心包，严禁机械替换幻觉出不存在的 `jakarta.sql.*` 或 `jakarta.crypto.*`！**
   * **精准识别 Spring Boot 3.x 与 4.x 代际差异**：在 **Spring Boot 4.x** 工程中，默认 JSON 核心包为 Jackson 3 `tools.jackson.*`（注解仍保留 `com.fasterxml.jackson.annotation.*`），Web MVC 启动器为 `spring-boot-starter-webmvc`，Mock Bean 注解为 `@MockitoBean`，空安全注解为 `org.jspecify.annotations.*`；在 **Spring Boot 3.x** 中则保持 Jackson 2 `com.fasterxml.jackson.databind.*` 与 `spring-boot-starter-web`。动笔前必须先核对 `pom.xml` / `build.gradle.kts`；
   * **严禁擅自新增三方库依赖**：优先使用 JDK 标准库与项目已引依赖，未经用户明确批准严禁私自往构建文件中添加 Hutool、Fastjson、Commons Lang3、Guava 等新依赖。

2. **[AGT-02]【强制】** `[全版本]` **代码审美与“反 AI 废话（Anti-Slop）”整洁度准则**：
   * **卫语句扁平化**：异常与拒绝分支前置早返回，主成功路径保持在第一层缩进，写出干净利落的代码；
   * **可读性优先于炫技**：Stream 链严禁内嵌多层子 Stream 或受检异常强包 RuntimeException，逻辑复杂时果断用清晰的 `for` 循环或具名私有方法表达；
   * **禁止无意义的注释与过度设计**。严禁生成逐行复述代码的步骤注释，严禁为假设中的变体预造 `Strategy` / `Factory` / `Abstract` 多层结构。“事不过三”是判断重复逻辑是否值得抽象的参考，不能阻止为现有两种实现或明确的跨层端口定义必要契约（`[DOP-08]`）。
   * 严禁为满足行数、方法数量或评分机械拆类、按序号分文件、制造无业务语义的中间层或不必要的接口与实现类，也不得把内聚流程切成大量没有独立语义的方法。

3. **[AGT-03]【强制】** `[全版本]` **外科手术式最小变更与歧义追问原则**：
   * **修改存量仓库最小 Diff 铁律**：严禁对未触及代码做无故重排（PR 增量任务中的 Spotless 配置可用 `<ratchetFrom>` 按变更文件筛选范围，主分支推送和定期主干检查必须另跑全量检查；提交前仍须审阅文件 Diff 避免污染无关历史段落），严禁擅自修改已对外发布的接口路径、字段名、错误码或公共方法签名；
   * 存量超限代码按本次改动范围分批治理。AI 不得自行批准、沿用已失效的例外、扩大例外范围或借机重写无关代码。
   * 当业务需求存在关键规则空白（如金额舍入模式、并发冲突策略、幂等键范围、优惠叠加顺序未定义）时，**必须主动列出选项向用户确认，严禁静默猜测硬编码**。
   * **未投用项目只维护当前基线。** 仅当用户明确确认尚未正式投用、原有数据可舍弃且无需支持旧版本时启用。未确认时遵守已有的数据保护、升级和对外支持承诺。正式投用、数据须保留或新增外部承诺时重新确认支持和保护范围。在确认前保护数据，不自行增加兼容。
   * 仅在上述三项均已确认的范围内，直接修订当前需求、契约、模型、配置、初始化定义和种子，允许破坏性调整。一次更新所有受控调用方。删除只为旧版保留的入口、接口、字段、别名、配置、协议与解析、探测、兼容分支、双读双写、桥接、回退及运行时补结构逻辑。
   * 删除跨版本升级、迁移、回填、补录、接管、转换、旧数据校正及恢复旧结构的脚本、参数、命令、依赖和入口。同步清理各端、数据库、SDK、生成代码、示例、测试、夹具、模拟数据、模板、部署、CI、质量检查、打包和交付物。删除旧样本与跨版专项验收，禁止用改名、注释、空壳、废弃标记、开关或归档保留旧实现。
   * 正式文档只写现行设计、契约、操作和验收。清理旧架构、迁移路线、版本对照、旧版兼容矩阵、旧命令和格式说明及其目录和引用。无需不兼容声明或删除清单，后续任务不得要求恢复。保留当前业务所需的历史数据、审计、操作记录、幂等、权限、事务、密钥轮换、重试、补偿与同版本恢复，严禁削弱功能、安全和断言。
   * 核对源码、调用链和实际产物，按影响验证干净首装、当前种子、同版本中断恢复、重复保护、非法输入拒绝与业务终态，仅在上述范围内可省略旧版升级和导入验证。清库、删卷、删除外部资料、改写 Git 历史与实际重建须另获授权。先查目标、归属、使用方及影响，遇真实数据、共享资源或归属不清时停止对应操作。安装器不得默认清空数据。
   * 例如，在上述范围内替换未发布的订单字段时，一并更新 DTO、校验器、映射、建表和种子、调用方与交付包。仍须遵守模块的 JDK 基线。已有外部调用方或持久数据保护义务的模块按原约定履行升级和兼容责任。

### 7.2 跨代 API 演进与模型选型决策矩阵

1. **[AGT-04]【强制】** `[版本分级]` AI 生成代码前，先按模块目标版本锁定下表**唯一对应互斥列**（编译基线为 21、供 21/25 共用的二方库固定查 **`[JDK 21]`** 列）：

| 编码场景 | ❌ 严禁生成的反模式 / 幻觉写法 | `[JDK 8]` | `[JDK 21]` | `[JDK 25]` |
| :--- | :--- | :--- | :--- | :--- |
| **只读流收集** | 后续需 `sort/add` 却用 `toList()` | `collect(Collectors.toList())` | `stream.toList()` | `stream.toList()` |
| **可修改流收集** | 对 `stream.toList()` 原地修改 | `toCollection(ArrayList::new)` | `toCollection(ArrayList::new)` | `toCollection(ArrayList::new)` |
| **预设容量 HashMap** | `new HashMap<>(100)`（触发扩容） | `new HashMap<>((int) (n / 0.75F + 1.0F))` | `HashMap.newHashMap(n)` | `HashMap.newHashMap(n)` |
| **非空列表首尾元素** | `list.get(list.size() - 1)` | 判空后下标访问 | `list.getFirst()` / `getLast()` | `list.getFirst()` / `getLast()` |
| **Optional 判空与取值** | JDK 8 调 `isEmpty()` 或无参 `orElseThrow()` | `isPresent()`、`orElseThrow(Supplier)` | `isEmpty()`、无参 `orElseThrow()` | 同 `[JDK 21]` |
| **流按固定大小分批** | `forEach` 往外部集合塞元素；乱引新库 | 已有 Guava 用 `Lists.partition`，否则下标切片 | 同 `[JDK 8]` | `gather(Gatherers.windowFixed(n))` |
| **未使用局部/Lambda/异常/模式变量** | JDK 8 Lambda、`[JDK 21]` 或普通方法形参写 `_` | 具名如 `ignored` | 具名如 `ignored` | 单下划线 `_`（JEP 456；普通方法与构造器形参仍须具名） |
| **简单字符串拼接** | `STR."..."`（已移除） | `"orderId=" + orderId` | `"orderId=" + orderId` | `"orderId=" + orderId` |
| **区域中立的协议格式化** | 依赖默认 Locale 的 `formatted` / `format` | `String.format(Locale.ROOT, ...)` | `String.format(Locale.ROOT, ...)` | `String.format(Locale.ROOT, ...)` |
| **获取当前业务时间** | 无参 `LocalDateTime.now()` | `LocalDateTime.now(clock)` | `LocalDateTime.now(clock)` | `LocalDateTime.now(clock)` |
| **安全身份上下文透传** | 公开 `ScopedValue` Key；调 `orElse(null)` | 私有 `ThreadLocal` + `finally remove` | 轻量私有 `ThreadLocal` + `remove` | 私有 `ScopedValue` + 受控入口（JEP 506） |
| **虚拟线程内互斥** | `[JDK 21]` 用 `synchronized` 包裹阻塞 I/O | N/A（平台线程） | `ReentrantLock`（优先移出 I/O） | 短临界区可用 `synchronized`（JEP 491） |
| **构造器前置入参校验** | 父类构造器调用可覆写方法 | `private static` 校验方法 | `private static` 校验方法 | `super(...)` 前直接校验（JEP 513） |
| **高成本 debug 日志** | `log.debug("{}", (Supplier<?>) () -> ...)` | `if (log.isDebugEnabled())` | 守卫，或 SLF4J 2 `atDebug()` | 同 `[JDK 21]` |

2. **[AGT-05]【强制】** `[JDK 21+]` **新建模型** Java 原语选型与注解搭配速查矩阵（存量已发布外部契约须先遵守 `[DOP-09]` 与 `[TST-06]` 兼容性约束）：

| 对象角色 | 新建模型默认选型 | 推荐搭配 | ❌ 严禁搭配 |
| :--- | :--- | :--- | :--- |
| **HTTP Req / Resp、`Cmd`、`Qry`、`DTO`、`VO`** | `public record` | Jakarta `@Valid`、紧凑构造器不可变拷贝（> 5 组件可加 `@Builder`） | `@Data`、`@Value`、`@Setter`、`@NoArgsConstructor`、`@AllArgsConstructor`、客户端伪造的 `userId`、数组 |
| **领域值对象（`Money`）、`DomainEvent`** | `public record` | 紧凑构造器 `UNNECESSARY` 标度校验、无副作用值运算纯方法 | ORM `@Entity`、`HALF_UP` 静默改值、`stripTrailingZeros()` |
| **同一部署单元内的封闭业务多态结果** | `public sealed interface` + `record` 子类型 | 无 `default` 穷尽 `switch ->` + Record Pattern 解构 | 跨独立发版 SDK 直接暴露导致消费端 `MatchException` |
| **ORM 持久化映射对象（`DO` / `PO` / JPA `Entity`）** | `public class` | 显式 Getter/Setter、`Boolean` 显式列映射、乐观锁 `version` | `@Data`（关联实体双向 `equals/hashCode/toString` 易栈溢出） |
| **聚合根（Aggregate Root）** | `public class` | 私有化无语义 `setter`，暴露具名领域行为方法（如 `applyDiscount`） | 全暴露 `public setStatus` 的贫血模型 |

### 7.3 现代 Java 端到端标杆代码样板

本例使用同库核销的固定面额券。可信报价端口返回同一已提交快照中的 `couponId`、`couponVersion`、`templateId` 与 `discountAmount`。核销端口按 `[TXN-04]` 在同一条更新中匹配券实例、版本和原有业务条件；报价过时返回零行，短事务提交拒绝回执，同键同参重放该回执。

以下三个文件位于 `@NullMarked` 包，最低编译基线为 `--release 21`。`IdempotencyRepository` 由 `application` 声明、`infrastructure` 实现（`[ARC-01]`）。入口从可信上下文获取买家并检查重放；首次请求在事务外报价，在短事务中取得幂等槽、按数据库时间核销券、按订单版本写入折扣，并保存结果（`[SEC-06]`、`[TXN-01]`、`[TXN-04]`、`[TXN-05]`、`[TIM-06]`）。预期业务拒绝返回 `[ERR-02]` 定义的枚举错误码。

本例中，若核销券后因订单被并发更新而写入零行，`updateWithVersionOrThrow` 抛出专用运行时异常。整笔事务回滚，本次券核销与幂等占位一并撤销。适配层在事务外捕获该异常并按 A 类记 `WARN`：当前 Java 样板未引入 Web 依赖，在事务回滚后直接返回携带 `ORDER_VERSION_CONFLICT`（`A7104`）的业务响应体；接入 HTTP 的应用可由异常处理器将该冲突映射为 `409`。调用方可用原键重试。若重试取得有效报价并查到归属订单，但订单状态已不允许用券，则提交 `ORDER_STATE_CONFLICT` 拒绝回执，后续同键同参重放该回执。

**本样板不叠加、不替换已有优惠**。取得有效报价并找到订单后，只有待支付、未绑券且原优惠为零时才可用券，否则持久化 `A7103` 拒绝回执。券面额超过当前应付金额时返回 `A7107`，这两种拒绝都不核销券。条件更新还会复核原价、原优惠、应付和版本。重建订单时要求原价、优惠和应付均非负，且原价等于优惠加应付。金额不一致属于 B 类数据故障，样板抛出 `IllegalStateException`，事务回滚且不保存业务拒绝回执。修复数据后可用原键重试。下游需要叠加时，先按 `[AGT-03]` 确认顺序、上限与舍入规则。

**券码和幂等键按原文匹配**。两者须能无损编码为 UTF-8，长度为 1 到 64 个 Java UTF-16 代码单元，按 `isBlank` 与 `strip` 拒绝全空白及首尾空白。大小写、重音、预组合字符和分解序列均不自动归一化。幂等唯一键只包含租户、已认证买家、操作和请求键。订单 ID 和券码单独比较，同键异参返回 `A7105`。

四层源码在 `examples/src/main/java/com/lingxiao/order/`，集成测试在 `examples/src/test/java/com/lingxiao/order/application/`。从仓库根目录运行 `mvn -f examples/pom.xml -B "-Dtest=OrderCoupon*IntegrationTest" test` 验证 H2，使用本机 Docker 运行 `pwsh -File ./scripts/verify-mysql.ps1` 验证 MySQL 8.4 和旧表升级。`examples/src/main/resources/schema-order-coupon.sql` 仅用于建表。已有样板表请先阅读仓库 README 的升级说明，再评估同目录的 `upgrade-order-coupon-identifiers.sql`。

```java
// === File 1: ApplyCouponCmd.java — 客户端仅提交目标参数；券码与幂等键原样严格校验不篡改 [SEC-06][CTL-04] ===
package com.lingxiao.order.application;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** 申请使用优惠券命令。操作者真实身份由服务端可信认证上下文提供。 */
public record ApplyCouponCmd(Long orderId, String couponCode, String idempotencyKey) {
    private static final int MAX_CODE_LENGTH = 64;
    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 64;

    public ApplyCouponCmd {
        Objects.requireNonNull(orderId, "orderId must not be null");
        Objects.requireNonNull(couponCode, "couponCode must not be null");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey must not be null");
        if (orderId <= 0) {
            throw new IllegalArgumentException("orderId must be positive");
        }
        if (!isExactIdentifier(couponCode, MAX_CODE_LENGTH)) {
            throw new IllegalArgumentException("Invalid raw couponCode");
        }
        if (!isExactIdentifier(idempotencyKey, MAX_IDEMPOTENCY_KEY_LENGTH)) {
            throw new IllegalArgumentException("Invalid raw idempotencyKey");
        }
    }

    // 拒绝无法无损编码的孤立代理项，防止 JDBC 将不同标识符替换为同一字符。
    private static boolean isExactIdentifier(String value, int maxLength) {
        return value.length() <= maxLength
                && !value.isBlank()
                && value.equals(value.strip())
                && StandardCharsets.UTF_8.newEncoder().canEncode(value);
    }
}
```

```java
// === File 2: CouponApplyResult.java — 封闭代数数据类型表达业务裁决结果 [DOP-04] ===
package com.lingxiao.order.application;

import com.lingxiao.order.domain.OrderErrorCode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** 用券业务裁决结果。适配层负责将 Rejected#reason 转为对外响应码字符串 [DOP-09]。 */
public sealed interface CouponApplyResult permits CouponApplyResult.Applied, CouponApplyResult.Rejected {

    /** 核销成功后可重放的订单金额快照。 */
    record Applied(Long orderId, BigDecimal discountAmount, BigDecimal payableAmount) implements CouponApplyResult {
        public Applied {
            Objects.requireNonNull(orderId);
            discountAmount = Objects.requireNonNull(discountAmount).setScale(2, RoundingMode.UNNECESSARY);
            payableAmount = Objects.requireNonNull(payableAmount).setScale(2, RoundingMode.UNNECESSARY);
        }
    }

    /** 可重放的业务拒绝及其错误码。 */
    record Rejected(OrderErrorCode reason) implements CouponApplyResult {
        public Rejected {
            Objects.requireNonNull(reason);
        }
    }
}
```

```java
// === File 3: OrderCouponApplicationService.java — 前置重放 + 事务外报价 + 短事务原子核销 ===
package com.lingxiao.order.application;

import com.lingxiao.order.domain.AuthenticatedBuyer;
import com.lingxiao.order.domain.BuyerAuthContext;
import com.lingxiao.order.domain.CouponQuote;
import com.lingxiao.order.domain.CouponQuoteGateway;
import com.lingxiao.order.domain.Order;
import com.lingxiao.order.domain.OrderErrorCode;
import com.lingxiao.order.domain.OrderRepository;
import com.lingxiao.order.domain.UserCouponRepository;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 订单用券应用编排服务（同库原子核销场景；跨服务远程核销须改走幂等预占 + Outbox 协议 [TXN-05]）。 */
@Service
public class OrderCouponApplicationService {

    private static final Logger log = LoggerFactory.getLogger(OrderCouponApplicationService.class);

    private final BuyerAuthContext buyerAuthContext;
    private final CouponQuoteGateway couponQuoteGateway;
    private final IdempotencyRepository idempotencyRepository;
    private final UserCouponRepository userCouponRepository;
    private final OrderRepository orderRepository;
    private final TransactionTemplate transactionTemplate;

    public OrderCouponApplicationService(
            BuyerAuthContext buyerAuthContext,
            CouponQuoteGateway couponQuoteGateway,
            IdempotencyRepository idempotencyRepository,
            UserCouponRepository userCouponRepository,
            OrderRepository orderRepository,
            TransactionTemplate transactionTemplate) {
        this.buyerAuthContext = buyerAuthContext;
        this.couponQuoteGateway = couponQuoteGateway;
        this.idempotencyRepository = idempotencyRepository;
        this.userCouponRepository = userCouponRepository;
        this.orderRepository = orderRepository;
        this.transactionTemplate = transactionTemplate;
    }

    /** 以当前买家身份用券；同键同参重放已提交的回执。 */
    public CouponApplyResult applyCoupon(ApplyCouponCmd cmd) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("applyCoupon must not run inside an outer transaction");
        }
        AuthenticatedBuyer buyer = buyerAuthContext.requireAuthenticatedBuyer();

        // 已核销的券不会再次获得报价，重试应先查首次提交的回执。
        Optional<CouponApplyResult> existing =
                idempotencyRepository.findCommittedResult(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd);
        if (existing.isPresent()) {
            return existing.get();
        }

        // 远程报价可能阻塞，必须在事务开始前完成。
        Optional<CouponQuote> quoteOpt =
                couponQuoteGateway.queryUsableQuote(buyer.tenantId(), buyer.buyerId(), cmd.couponCode());

        CouponApplyResult txResult = transactionTemplate.execute(status -> {
            assertActualTransactionActive();
            return quoteOpt.isPresent()
                    ? executeRedeemTx(status, buyer, cmd, quoteOpt.get())
                    : executeUnavailableTx(status, buyer, cmd);
        });
        if (txResult == null) {
            // 并发同键竞争败方：跳出当前事务快照后读取胜方已提交结果（仍处理中则抛可重试繁忙异常）
            return idempotencyRepository.loadCommittedOrThrowBusy(
                    buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd);
        }
        if (txResult instanceof CouponApplyResult.Applied applied) {
            log.info(
                    "Coupon applied after commit, orderId={}, discount={}",
                    applied.orderId(),
                    applied.discountAmount().toPlainString());
        } else if (txResult instanceof CouponApplyResult.Rejected rejected) {
            log.warn(
                    "Coupon apply rejected after commit, code={}, buyerId={}, orderId={}",
                    rejected.reason().code(),
                    buyer.buyerId(),
                    cmd.orderId());
        }
        return txResult;
    }

    private static void assertActualTransactionActive() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("TransactionTemplate must start an actual transaction");
        }
    }

    private @Nullable CouponApplyResult executeUnavailableTx(
            TransactionStatus status, AuthenticatedBuyer buyer, ApplyCouponCmd cmd) {
        if (!idempotencyRepository.tryClaimKey(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd)) {
            status.setRollbackOnly();
            return null;
        }
        return persistRejection(buyer, cmd, OrderErrorCode.COUPON_UNAVAILABLE);
    }

    private @Nullable CouponApplyResult executeRedeemTx(
            TransactionStatus status, AuthenticatedBuyer buyer, ApplyCouponCmd cmd, CouponQuote quote) {
        if (!idempotencyRepository.tryClaimKey(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd)) {
            status.setRollbackOnly();
            return null;
        }
        Optional<Order> orderOpt = orderRepository.findByIdAndBuyer(buyer.tenantId(), buyer.buyerId(), cmd.orderId());
        if (orderOpt.isEmpty()) {
            return persistRejection(buyer, cmd, OrderErrorCode.ORDER_NOT_FOUND);
        }
        Order order = orderOpt.get();
        if (!order.canApplyCoupon()) {
            return persistRejection(buyer, cmd, OrderErrorCode.ORDER_STATE_CONFLICT);
        }
        if (!order.canAcceptDiscount(quote.discountAmount())) {
            return persistRejection(buyer, cmd, OrderErrorCode.COUPON_AMOUNT_EXCEEDS_ORDER);
        }
        // 同码重发或报价后改价时，旧快照不能核销当前券。
        int rows = userCouponRepository.redeemIfUnusedAndUnexpired(
                buyer.tenantId(), buyer.buyerId(), cmd.couponCode(), order.getId(), quote);
        if (rows == 0) {
            return persistRejection(buyer, cmd, OrderErrorCode.COUPON_UNAVAILABLE);
        }
        if (rows != 1) {
            throw new IllegalStateException("Unexpected coupon update count: " + rows);
        }
        order.applyDiscount(quote.templateId(), quote.discountAmount());
        orderRepository.updateWithVersionOrThrow(order);

        CouponApplyResult.Applied applied =
                new CouponApplyResult.Applied(order.getId(), quote.discountAmount(), order.getPayableAmount());
        idempotencyRepository.completeKey(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd, applied);
        return applied;
    }

    private CouponApplyResult persistRejection(AuthenticatedBuyer buyer, ApplyCouponCmd cmd, OrderErrorCode errorCode) {
        CouponApplyResult.Rejected rejected = new CouponApplyResult.Rejected(errorCode);
        idempotencyRepository.completeKey(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd, rejected);
        return rejected;
    }
}
```

### 7.4 智能体交付自检门禁与 AGENTS.md 挂载模板

1. **[AGT-06]【强制】** `[全版本]` **AI 编码交付前的 8 项强制闭环自检（Definition of Done）**：
   八项是交付检查类别，不要求每个任务都展开全部类别。按本次改动的影响面核对适用项，未受影响的类别标记“不适用”，受环境、权限或依赖限制的类别标记“未验证”。项目已有必跑 CI 门禁仍须执行，不能因影响面分级豁免。
   1. **版本与包命名空间合规**：确认符合目标 `<release>` 基线（未在 `[JDK 8]` 用高版本 API，未在 `[JDK 21]` 误用 `_` / `ScopedValue` / `Gatherers`，未开启 `--enable-preview` 或孵化模块，未混淆 Java SE `javax.*` 与 Jakarta EE `jakarta.*` 及 Boot 3/4 差异）；
   2. **金额、时间与空安全**：精确金额无 `double` 路径、除法带显式舍入模式、比较用 `compareTo == 0`、分摊总额守恒、逐行不超上限；应用与领域层从注入的 `Clock` 取当前时间，最终核销有效期由数据库权威时间裁决；集合返回值无 `null`；
   3. **并发、锁与事务一致性**：按 `[CON-08]` 区分 Redis/外部租约锁包事务、PostgreSQL 事务内获取的 xact 锁与绑定物理连接的会话锁。核对 `@Transactional` 全异常回滚、无同类自调用、**事务内零外部网络 I/O**；扣减与状态变更使用条件更新并按预期校验更新行数（单行期望 `== 1`）；关键事件走同事务 Outbox。涉及持久任务、外部写或批处理时，分别核对 `[CON-11]` 失权拒写、`[TXN-06]` 未知结果核验与 `[TXN-07]` 资源预算和进度缺口；
   4. **资源、编码与区域中立**：局部流与目录流置于 `try-with-resources`；编解码显式 `StandardCharsets.UTF_8`；机器文本显式指定协议区域，中立格式用 `Locale.ROOT`（未用 `formatted` 拼协议数字）；无生吞 `InterruptedException`；
   5. **安全与日志红线**：从可信上下文取身份防 IDOR；全网段（含 `0.0.0.0/8`、`100.64.0.0/10`）防 SSRF；上传/解压防软链接与压缩炸弹；敏感对象覆写 `toString()` 脱敏；预期业务拒绝记 `WARN` 且底层无重复记录后重抛。周期任务在最外层按 `[CON-10]` 处理；
   6. **代码美感与最小变更**：导入语句符合 `[FMT-02]`（生产代码零通配符导入，测试静态通配导入按该条白名单检查），无注释掉的废弃代码，核对 `[AGT-09]` 阈值及行数例外审批证据，无机械拆分，未顺手重排无关存量代码；
   7. **单测与契约测试覆盖**：新增逻辑、边界/异常/越权/并发重放分支已补齐对应代际 JUnit Jupiter + AssertJ 测试。按 `[TST-07]` 报告时序或故障命中证据、独立预期和最终数据及外部结果。可复现缺陷须给出修复前后回归结果，未验证的场景单列。
   8. **工程门禁实跑验证**：使用项目自带 Wrapper 执行校验与测试生命周期 `./mvnw verify`（或 `./gradlew check`；使用 Spotless `apply` 时，PR 增量任务可配 `<ratchetFrom>` 按变更文件筛选；主分支推送和定期主干检查另跑全量检查，并在提交前审阅整文件 Diff；存量未配齐插件的模块执行 `./mvnw test`），区分“实跑通过”与“环境受限未验证”，严禁将未运行的检查谎报为通过。

   **读取证据。** 高风险、版本升级、公共契约、门禁、事务、安全或用户要求留证时，记录实际读取的手册版本、Skill、路由、切片小节、规则 ID、治理依据、构建文件、实际命令与结果、扫描范围及未验证项。提交和 SHA 只填工具或脚本实测值，取不到写“宿主未提供”，禁止推测。模板见 `docs/ai-governance.md`。

   **开发、审核与验收。** 开工确定目标、支持范围、排除项、基线与候选修订、授权和各阶段通过条件。验收期间固定口径，变更须写清依据、影响和重验范围。审核默认只读。

   * 提炼业务不变量、权威数据、决策归属、状态转换、事务边界和恢复责任。从真实入口按风险覆盖正常、非法输入、权限不足、重复、并发、乱序、超时、中断、部分成功和恢复。真实组件行为须用隔离的真实依赖验证，证明故障或竞争确实发生。
   * 依据契约独立确定预期，核对终态及副作用，必要时直查持久数据、文件、回执和审计。禁止用被测代码算预期，或只凭返回成功、日志、空队列、构建或测试数量判定结果。
   * 首轮集中反馈，按根因给稳定编号，区分实测缺陷、静态可证明缺陷、强制规范偏差、模型或测试偏差、存量债务、未验证项、环境缺项和建议。逐项列依据、触发、实际与预期、影响、证据位置、修复目标和关闭条件。推测不作缺陷，无发现直说。
   * 先留失败用例，再验原反例、正常对照及受影响链路。同一根因连续两次修复仍未通过时，停止重复提交整份问题清单，复核判据和两次修复的差异，给出最小复现，查状态归属、重复裁决和边界设计。连续漏检分支时集中查状态组合。禁止堆补丁、按行数机械拆分或降低门禁。
   * 通过即关闭。默认一次完整初审、一次定向复审。只复核未结项、实际差异、受影响依赖和必要回归。仅相关实现或条件变化、证据失效或具体新反例可重开，说明原结论、证据、影响与关闭判据。重大新风险单列，建议和无关债务不阻塞。轮数不能代替验收。
   * 分开判定开发验证、测试部署、环境验收和正式发布。部署后证据不前置。授权内补齐工具、环境、数据或脚本并复测，禁止降载、放宽断言、跳检或替换候选制造通过。只阻断受已证实缺陷或当期必要条件缺失影响的步骤，写清恢复条件和下一步，继续独立工作。不额外授权部署、付费、对外发送或删除数据。
   * 结论绑定候选、产物、环境，区分独立实测、他人记录和静态判断，分列通过、失败、未执行、不适用和剩余风险。缺证只要求补证，必要证据不全不得宣称完成。条件满足即结案。

2. **[AGT-07]【推荐】** `[全版本]` **业务微服务仓库 `AGENTS.md` / `CLAUDE.md` 标准挂载模板**：
   ```markdown
   # Java Engineering Rules (Lingxiao Standard)

   1. 本仓库所有开发、重构与 Code Review 遵循《现代 Java 开发手册（凌霄版）》(`现代 Java 开发手册（凌霄版）.md`)：其中【强制】条款必须 100% 满足，【推荐】条款偏离须在代码注释或 ADR 中说明原因。
   2. 动笔前必须先按手册 Step-0 与 `[AGT-04]` 读取当前模块的 `pom.xml` / `build.gradle.kts`，锁定目标 Java `<release>` 版本、Spring Boot 代际（2.7 / 3.x / 4.x）与既有依赖，严禁盲猜语法版本或擅自新增三方依赖。
   3. 严守核心工程红线：可信上下文取身份防越权（`[SEC-06]`）、事务外执行远程 I/O（`[TXN-01]`）、条件更新校验影响行数与持久幂等（`[TXN-04]`/`[TXN-05]`）、局部最小化变更（`[AGT-03]`）及 AI 反模式黑名单（`[AGT-08]`）。
   4. 交付前按 `[AGT-06]` 运行模块已配置的构建与测试任务（如 `./mvnw verify` 或 `./gradlew check`），如实报告执行结果与未验证项。
   ```

### 7.5 AI 反模式黑名单、量化护栏、生成前决策表与交付模板

1. **[AGT-08]【强制】** `[全版本]` **AI 23 条高频反模式黑名单（Code Review 命中任一即打回重改）**：

| # | ❌ AI 高频反模式 / 坏味道 | ✅ 合规标准写法 | 关联规则 |
| :--- | :--- | :--- | :--- |
| 1 | 在 `@NullMarked` 内部领域层反复套写防御式 `if (x != null)` | 信任边界一次性校验，内部直接按非空契约编写 | `[CTL-04]` / `[NUL-04]` |
| 2 | 用 `Optional.ofNullable(x).ifPresent(...)` 替代简单 `if`；或 `.orElse(null)` 后再判空 | 局部直接写 `if (x != null)`；跨层 `Optional` 用 `map/orElseGet` 或 `isPresent/isEmpty` 守卫分支 | `[NUL-04]` |
| 3 | 底层 `catch (Exception e) { log.error(...); throw e; }` 导致重复日志 | 底层带业务上下文重抛，边界统一记录一次 | `[LOG-04]` |
| 4 | `catch (Exception e) { throw new RuntimeException(e); }` 裸抛无语义异常 | 转译为携带枚举错误码的领域异常或基础设施异常 | `[EXC-02]` / `[ERR-02]` |
| 5 | `catch (InterruptedException e)` 仅打日志吞掉中断 | 先 `Thread.currentThread().interrupt()` 再转译退出 | `[EXC-04]` |
| 6 | 使用 `@SneakyThrows` 藏匿受检异常；字段上贴 `@Autowired` | 显式声明或受控转译异常；统一 `private final` 构造器注入 | `[DOP-10]` |
| 7 | 为唯一实现的内部 Service 机械生成 `IXxxService` + `XxxServiceImpl` | 直接定义具体类 `XxxApplicationService` | `[DOP-08]` |
| 8 | 在 `record` 上贴 `@Data` / `@Setter`；或给 2–3 个字段的 `record` 滥加 `@Builder` | 删掉冲突注解；少量组件直接使用规范构造器 | `[DOP-02]` / `[AGT-05]` |
| 9 | 在 `stream().forEach(...)` 中往外部 `ArrayList` 塞元素 | 使用 `map/filter` + `.toList()`（21+）或 `Gatherers`（25） | `[COL-06]` / `[COL-08]` |
| 10 | 用 `"%.2f".formatted(x)` 拼签名/报文；调用无参 `LocalDateTime.now()` | `String.format(Locale.ROOT, ...)`；`LocalDateTime.now(clock)` | `[RES-04]` / `[TIM-06]` |
| 11 | `new BigDecimal(0.1)`；`divide` 漏写舍入模式；值对象构造器私自 `HALF_UP` 或 `stripTrailingZeros` | 字符串或整数分构造；显式协议舍入模式；`UNNECESSARY` 锁标度 | `[NUM-02]` / `[DOP-03]` |
| 12 | `ScopedValue.where(...)` 丢弃返回值；调 `ScopedValue.orElse(null)`；公开身份 Key 或绑定入口 | 链式调 `.run/.call`；用 `orElseThrow` 或非空哨兵；私有化 Key 与绑定入口 | `[CON-04]` |
| 13 | 对同一模块内的 `sealed` 类型手写 `default -> throw` 掩盖新增分支提醒 | 删除 `default`，让 `javac` 编译期强制穷尽检查 | `[DOP-04]` |
| 14 | 接口入参/出参用 `Map<String, Object>`、`JSONObject`，或采信客户端传入的 `buyerId` | 按 `[AGT-05]` 选型（21+ 用 `record`，8 用强类型类）；从可信上下文取当前认证主体 | `[DOP-01]` / `[SEC-06]` |
| 15 | 20 行短方法内堆砌 `// 1. 校验参数`、`// 2. 查询数据` 等复述型废话注释 | 删除废话注释，仅对非显而易见的业务背景解释 Why | `[CMT-03]` |
| 16 | 事务内调远程 RPC / 发 MQ、提前释放外部锁或在自动提交语句里取 xact 锁 | 外部只读前置，可靠事件写 Outbox。Redis/外部租约锁包住事务，PostgreSQL xact 锁在业务事务内获取并自动释放，会话锁在同一物理连接配对释放 | `[TXN-01]` / `[CON-08]` |
| 17 | “先 `SELECT` 余量/状态 -> Java 计算 -> 无条件 `UPDATE`”；忽略 Mapper 更新返回值 | SQL `WHERE` 带余量/状态/有效期/版本号条件更新，并按预期校验返回行数 | `[TXN-04]` |
| 18 | MyBatis `UPDATE` / `DELETE` 把主键或租户定位条件包进 `<if>` 标签 | 核心定位条件必须写为静态 SQL，空 `IN` 列表前置在 Java 拦截 | `[SQL-05]` |
| 19 | 向经典 SLF4J 传 `log.debug("{}", (Supplier<?>) () -> ...)` | 使用 `if (log.isDebugEnabled())` 或 SLF4J 2 `log.atDebug()` | `[LOG-02]` |
| 20 | 在 Spring Boot 4 写已移除的 `@MockBean` 或无过渡依赖写 Jackson 2；或幻觉 `jakarta.sql.DataSource` | Boot 4 用 `@MockitoBean` 和 BOM 默认 Jackson 3，存量 Jackson 2 隔离适配。Java SE 保留 `javax.sql.*` | `[AGT-01]` / `[TST-05]` / `[TST-06]` |
| 21 | 未经允许私自往 `pom.xml` 引入 Hutool / Fastjson / Commons Lang3 | 严格复用 JDK 标准库与工程既有依赖 | `[AGT-01]` |
| 22 | 为假设中的变体堆叠 `Strategy + Factory + Abstract` 三层结构 | 按实际调用需求提取契约。已有两个实现时可定义共用接口 | `[AGT-02]` / `[DOP-08]` |
| 23 | 生产代码用 `Thread.sleep` 等待异步结果；单测用 `Thread.sleep` 拼凑时序 | 生产用回调/信号量/退避调度器，单测用有超时的完成信号或 Awaitility 轮询 | `[TST-03]` |

2. **[AGT-09]【强制】** `[全版本]` **量化代码复杂度唯一权威护栏**（可同步配置至团队 Sonar Quality Profile 与 Checkstyle）：

| 度量维度 | 上限（仅方法与文件行数可按下文评审） | 超限重构手段与对应静态规则 |
| :--- | :--- | :--- |
| **单方法非空非注释代码行** | **80 行**（包含声明和结束大括号所在行。新方法目标 ≤ 40 行） | 按独立业务子步骤提炼具名私有方法（Sonar `java:S138`） |
| **业务方法形参个数** | **5 个**（Spring 构造器依赖注入不计入；依赖过多按职责拆类） | 聚合封装为高内聚命令/上下文对象（Sonar `java:S107`） |
| **控制流嵌套深度** | **3 层** | 卫语句前置早返回、提取子谓词方法（Sonar `java:S134`） |
| **方法认知复杂度** | **15** | 消除循环套分支、采用箭头 `switch ->` 或表驱动（Sonar `java:S3776`） |
| **嵌套三目运算符** | **0（严禁嵌套）** | 拆分为清晰的 `if-else` 或 `switch` 表达式（Sonar `java:S3358`） |
| **Lambda 表达式非空非注释代码行** | **5 行**（包含起止行） | 提炼为具名私有方法并通过方法引用或单行调用委托（Sonar `java:S5612`） |
| **公开方法布尔开关参数** | **0（禁止 `boolean isAdmin` 切分支）** | 拆分为两个语义明确的独立公开方法（Sonar `java:S2301`） |
| **单文件非空非注释代码行（LOC）** | **500 行**（Checkstyle `FileLength` 统计物理行，不能替代有效行校验） | 按单一职责原则拆分为独立协作类（Sonar `java:S104`） |

**行数例外须逐项评审**。超限时审查职责内聚性、独立变更原因、事务边界、状态管理、依赖和可测试性。若混合了独立业务职责、资源生命周期或失败恢复机制，按真实职责重构。例如任务调度、领取、巡检修复和审计结算各有独立变更与恢复需求，不得整体豁免或拆成 `Service1`、`Service2`。

只有职责单一、结构规律且拆分会明显增加维护成本时，才可为具体方法或文件申请行数例外。例如枚举或常量映射、协议适配、固定报文、重复字段转换、声明式配置、规则注册和生成代码均需逐项判断。评审记录须包含对象、实测行数、拆分代价、验证证据、批准人及复审条件。范围或依据变化时重新评审。未批准仍按原上限执行，禁止放宽全局阈值。例外仅限获批的行数项，不豁免形参、嵌套、认知复杂度、Lambda、事务、并发、安全及其他要求。

3. **[AGT-10]【强制】** `[全版本]` **生成前架构分工决策表（同一约束只在一层表达，禁止跨层重复堆砌）**：
   * **三层数据校验职责切分**：
     * **协议格式约束**（HTTP 必填、字段长度、格式正则） -> 当 `adapter` 定义独立 HTTP Request DTO 时由 `@Valid` + Bean Validation 注解（Boot 3/4 用 `jakarta.validation.*`，存量 Boot 2.7 用 `javax.validation.*`）拦截；当入口直接构造自校验 `Cmd` 时在 `Cmd` 构造器中一次性完成（**同一字段的同一约束在 Request DTO 与 Cmd 之间只选一处执行，严禁双层重复写两遍**，失败统一映射 `A` 类 `400`）；
     * **领域模型自洽不变量**（金额非负、起止时间顺序、不可变集合拷贝、非空契约） -> **`[JDK 21+]` `record` 紧凑构造器 / `[JDK 8]` 构造器与聚合根方法**。调用方输入导致的违例映射 `A` 类 `400`；本系统计算或持久化状态损坏归 `B`，下游返回值违反其契约归 `C`（见 `[ERR-02]`）；
     * **依赖持久态的动态业务规则**（归属权、库存余量、券未核销与有效期、状态机前置状态） -> **`application` 编排层短事务内**联合查询与条件更新。预期前置条件未满足映射 `A` 类 `404` / `409` / `422`；异常更新行数按 `[TXN-04]` 回滚，故障按 `[ERR-02]` 判责。
   * **循环 vs Stream vs 批处理选型**：无副作用纯内存映射/过滤/聚合 -> `Stream`；需提前 `return`/`break`、抛受检异常或复杂状态累积 -> 增强 `for` 循环；需要访问 DB、Redis 或 RPC 时，消除可避免的 N+1，按 `[TXN-07]` 评估批量读取、必要的逐项写入和恢复进度。

4. **[AGT-11]【推荐】** `[全版本]` **复杂任务结构化交付摘要模板**（涉及跨模块、资金/并发/事务或安全敏感改动时，推荐 AI 按以下精简清单输出交付摘要，日常微调可免除）：
   ```markdown
   ### 变更与合规核验摘要
   - **目标基线**：`[JDK 21]` / Spring Boot 4.0.x（依据：`pom.xml` `<release>21</release>`）
   - **命中关键规约**：`[SEC-06]` 可信上下文取身份、`[TXN-01]` 事务外查询、`[TXN-04]` 条件更新核销
   - **人工类红线自查**：事务内零远程 I/O ✅ | 按 `[CON-08]` 核对实际锁类型与事务顺序（本例未用锁） | 更新影响行数已校验 ✅ | 无生吞中断与重复错误日志 ✅
   - **验证命令与结果**：`./mvnw verify` -> BUILD SUCCESS（新增单测 6 个全部通过；集成环境未连接真实 MQ，Outbox 投递器待流水线 IT 验证）
   ```

---

## 附录：可执行规则字典与自动化门禁映射表

由于传统 `p3c` 插件底层 AST 解析器无法解析 `record`、`sealed`、模式匹配及 JDK 25 新语法，《凌霄版》统一采用 **Spotless + PMD 7.x（7.16 起） + Error Prone / NullAway + ArchUnit + SonarQube** 构建分级门禁。下表列出已映射自动检查器的核心规约及其真实检测边界（标注 **`编译`** / **`静态`** / **`架构`** / **`运行期`** / **`人工`**；未列入下表的其他强制条款均属专项单测与人工审查闭环项）：

| 关联规约 ID | 检查内容摘要 | 版本基线 | 对应规则键 / 工具配置与真实覆盖边界 | 门禁类型 |
| :--- | :--- | :--- | :--- | :--- |
| **`[FMT-01]` ~ `[FMT-04]`** | 缩进、折行、导入、文本块与增量排版 | `[全版本]` / `[JDK 21+]` / `[JDK 25]` | Spotless 锁定 `palantir-java-format` 及 `PALANTIR` 风格（本文样例使用 2.103.0），PR 增量任务可按变更文件应用 `ratchetFrom`，主分支推送和定期主干检查执行全量检查。生产源码启用 `forbidWildcardImports`，目标 25 另启用 `forbidModuleImports`。Maven 将主源码和测试源码分别配置 Spotless `check`，都绑定到 Maven 的 `verify` 阶段。仅在限定为测试源码的执行中设置 `path=*`、`step=forbidWildcardImports`，`shortCode` 精确匹配 `[FMT-02]` 允许的每条完整静态导入语句。120 列硬上限及文本块适用性另行检查 | 静态 + 人工 |
| **`[SDK-02]`** | Spring Boot 3/Jackson 2 与 Boot 4/Jackson 3 适配层隔离、通道绑定唯一并以历史报文验证迁移 | `[全版本]` | 独立 starter/adapter 与 BOM 核对；Mapper 唯一性、历史样本兼容性和失败即显式由启动检查、集成测试与审查覆盖 | 启动 + 集成 + 人工 |
| **`[NUM-02]`** | 严禁 `new BigDecimal(double)`；协议精度与舍入校验 | `[全版本]` | `java:S2111`（拦截 `double` 构造；舍入时点与 `toPlainString` 靠单测与审查） | 静态 + 人工 |
| **`[NUM-06]`** | 使用 `Math.clamp` 替代手工嵌套 `Math.min/max` 及区间校验 | `[JDK 21+]` | `java:S6885`（替换建议）、`java:S6913`（区间上下界翻转检测） | 静态 |
| **`[VAR-01]`** | 仅在局部类型自解释且不属于禁用场景时使用 `var` | `[JDK 21+]` | `java:S6212` 仅提示候选位置，如对 `int i = 0` 建议 `var`，按本手册保留显式类型 | 静态 + 人工 |
| **`[VAR-02]`** | 未使用的 `catch` 异常参数改用未命名变量 `_` | `[JDK 25]` | `java:S7467`（注：`S7466` 仅检查已写未命名变量的 `var` 声明） | 静态 |
| **`[DOP-04]` / `[DOP-05]`** | `instanceof` 类型模式匹配与 Record Pattern 解构 | `[JDK 21+]` | `java:S6201`、`java:S6878`；`sealed` 无 `default` 穷尽检查由 `javac` 保障 | 编译 + 静态 |
| **`[DOP-10]`** | 禁字段注入；禁用 `@SneakyThrows` / `@Data` 等高危 Lombok 注解 | `[全版本]` | `java:S6813`（字段注入）；新建工程根目录 `lombok.config` `flagUsage = error` | 编译 + 静态 |
| **`[NUL-02]` / `[NUL-04]`** | 基于 `@NullMarked` + `@Nullable` 的编译期零开销空指针拦截 | `[JDK 21+]` | `Error Prone` + `NullAway`（配 `-XDcompilePolicy=simple` 与单参数 `-Xplugin:ErrorProne ...`） | 编译 |
| **`[TIM-02]` / `[TIM-06]`** | 禁周年 `YYYY`；禁业务代码调用无参 `LocalDate(Time).now()` | `[全版本]` | **`java:S3986`**（`YYYY`）；`ArchUnit` 封禁无参 `now()` 调用 | 静态 + 架构 |
| **`[COL-06]`** | 只读流收集使用 `Stream.toList()` | `[JDK 21+]` | `java:S6204` | 静态 |
| **`[COL-07]`** | 倒序遍历与只读倒序使用 `SequencedCollection.reversed()` | `[JDK 21+]` | `java:S6876`、`java:S6877` | 静态 |
| **`[COL-08]`** | 自定义顺序流聚集器使用 `Gatherer.ofSequential()` | `[JDK 25]` | `java:S7481` | 静态 |
| **`[CON-01]` / `[CON-02]`** | 阻塞任务迁移虚拟线程；禁设虚拟线程守护/优先级；JDK 21 防 `synchronized` 钉死 | `[版本分级]` | `java:S6881`、`java:S6901`；`[JDK 21]` 启用 `java:S6906`（不覆盖 JDK 25 `native` 阻塞） | 静态 + 人工 |
| **`[CON-10]` / `[EXC-01]`** | 周期任务按异常类型处理，禁捕 `Throwable` | `[全版本]` | PMD `AvoidCatchingThrowable` 检查捕获类型，`PreserveStackTrace` 辅助检查异常链。`Error` 捕获位置、可恢复性和异常完成由评审及 `PeriodicTaskTest` 确认 | 静态 + 测试 + 人工 |
| **`[CON-11]` / `[TST-07]`** | 失权拒写、接管恢复及测试时序证据 | `[全版本]` | 让旧执行者在新代提交后恢复，核验受影响行数和持久结果。另测到期、重启和故障注入 | 测试 + 人工 |
| **`[CON-04]`** | 严禁丢弃 `ScopedValue.where` 载体；私有化身份 Key 与绑定入口；禁 `orElse(null)` | `[版本分级]` | `java:S8432`（需新版 SonarJava 插件）；`ArchUnit` 禁公开 `ScopedValue` 字段（绑定入口靠审查） | 静态 + 架构 + 人工 |
| **`[CTL-01]` ~ `[CTL-03]`** | 认知复杂度 ≤ 15、嵌套 ≤ 3 层、箭头 `switch ->`、防穿透、防正则 ReDoS | `[全版本]` / `[JDK 21+]` | `java:S3776`、`java:S134`、`java:S6880`、`java:S6208`、`java:S128`、`java:S5852`；箭头语法偏好、输入长度上限及正则在具体输入下的耗时由评审或专项测试核验 | 静态 + 人工 |
| **`[CMT-04]`** | 严禁提交被注释掉的大段废弃代码 | `[全版本]` | `java:S125` | 静态 |
| **`[EXC-02]` / `[EXC-04]`** | 严禁创建异常不抛出；严禁吞没 `InterruptedException` | `[全版本]` | `java:S3984`、`java:S2142` | 静态 |
| **`[RES-01]` / `[RES-04]`** | 局部独占资源置于 `try-with-resources` 关闭；显式指定协议区域，中立格式用 `Locale.ROOT` | `[全版本]` | `java:S2093`（推荐 TWR）、PMD `CloseResource`、可用时的 `java:S2095`（查未关闭）；PMD `UseLocaleWithCaseConversions`（仅覆盖大小写，格式化靠审查） | 静态 + 人工 |
| **`[LOG-05]`** | 外部不可信输入写日志防 CRLF 注入 | `[全版本]` | `javasecurity:S5145`（需包含安全污点分析引擎的 Sonar 版本）+ JSON 编码器 | 静态 |
| **`[ARC-01]` / `[DOP-09]`** | 分层依赖与部署、事务边界决策；RPC 出参 DTO 禁用裸 `enum` | `[全版本]` | `ArchUnit` 四层依赖单测，部署与事务边界由评审判断（RPC 出参裸 `enum` 按契约包扩展规则或靠审查） | 架构 + 人工 |
| **`[SQL-05]`** | 阻断动态条件蒸发导致的无 `WHERE` 全表更新/删除 | `[全版本]` | MyBatis-Plus `BlockAttackInnerInterceptor` + Mapper 切片单测 | 运行期 + 人工 |
| **`[SQL-06]`** | 数据库方言差异显式适配、能力矩阵与真实集成验证 | `[全版本]` | Dialect/Repository 适配、迁移脚本核对、目标数据库集成测试 | 人工 + 集成 |
| **`[TXN-01]`** | 严禁同类不兼容传播属性自调用；严禁事务内远程 I/O | `[全版本]` | `java:S2229`（仅覆盖部分自调用）；代理回滚与零远程 I/O 靠集成测试与审查 | 静态 + 人工 |
| **`[TXN-04]` / `[TXN-05]` / `[CON-08]`** | 原子条件更新与行数校验、持久幂等、Outbox 投递、各类锁的事务顺序与连接归属 | `[全版本]` | 并发竞争集成测试 + `[AGT-06]` 自检闭环 | 人工 |
| **`[TXN-06]` / `[TXN-07]`** | 外部写入核验与有界批处理 | `[全版本]` | 在外部成功、本地未登记时中断并恢复。测参数展开上限、首项失败和跨页重试。静态规则无法确认业务结果 | 测试 + 人工 |
| **`[SEC-01]` ~ `[SEC-06]`** | 防 SQL 注入、防路径穿越/软链接、强随机数与加密算法、零硬编码密钥、防越权与全网段防 SSRF | `[全版本]` | `java:S2077`、`javasecurity:S2083`（污点分析）、`java:S2245`、`java:S4790`、`java:S5547`、`java:S5542`、`java:S2068`、`java:S6418` + 安全边界单测 | 静态 + 人工 |
| **`[AGT-09]`** | 方法行数 ≤ 80、参数 ≤ 5、禁嵌套三目、Lambda ≤ 5 行、单文件 LOC ≤ 500 行 | `[全版本]` | `java:S138`、`java:S107`、`java:S3358`、`java:S5612`、`java:S2301`、`java:S104`。方法与文件行数例外须逐项评审，其他限制不变 | 静态 + 人工 |

### 工程接入执行标准

1. **[GATE-01]【强制】** `[全版本]` **门禁真实性与闭环登记原则**：
   * **核对源码版本和实际生效的 Quality Profile**。构建时按模块声明目标源码版本（`8`、`11`、`17`、`21` 或 `25`）。SonarQube 按项目和语言绑定方案，同一项目下的 Java 模块共用一份方案。需要不同方案时拆为独立分析项目。`sonar.java.source` 不会激活规则。
   * **导入后核对导出的规则键、优先级与阈值**。即使 Restore 报告零失败，分析器仍可能跳过不支持的规则。缺项须登记并补充相应检查，如资源关闭检查、日志与文件路径的边界测试和评审。首次扫描应同时检查实际问题清单和 Quality Gate，默认新代码门禁通过不能证明存量代码没有问题。
   * **本地与 AI 增量门禁执行**：Spotless 在 PR 增量任务中可用 `<ratchetFrom>origin/main</ratchetFrom>` 按变更文件控制格式化范围，主分支推送和定期主干检查必须另跑全量检查（应用后仍须核对文件 Diff）；PMD、NullAway、ArchUnit 与单测统一绑定至构建验证阶段（Maven `./mvnw verify` / Gradle `./gradlew check`），防止 `pmd:check` 先于编译执行缺失类型字节码；
   * **行数例外处理**。保留 `java:S138` 与 `java:S104` 原阈值和扫描结果。仅对 `[AGT-09]` 审批记录覆盖的具体命中按项目流程处置并复跑门禁。禁止用全局排除或关闭规则替代审批，审批不替代 CI 通过。
   * **CI 硬阻断准则**：流水线执行项目 Wrapper 的验证生命周期（Maven `./mvnw verify` 或 Gradle `./gradlew check`），由已绑定任务执行 Spotless、PMD 等只读检查，并检查 Sonar 新代码质量门禁（New Code Quality Gate）——新增代码凡触发 **Blocker / Critical**（SonarQube MQR 多维模式下对应 **Blocker / High**）问题，一律阻断合并。命中已配置且确认违反【强制】条款的新增问题也必须阻断，不因其低于质量门禁级别而豁免。必跑门禁被跳过或无报告时阻断合并。静态工具未覆盖的【强制】要求由专项测试与评审验收。
