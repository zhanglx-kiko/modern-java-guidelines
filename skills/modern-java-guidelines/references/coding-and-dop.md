# 编程规约与面向数据编程参考（第一章）

## 第一章 编程规约

### 1.1 命名风格

1. **[NAM-01]【强制】** `[全版本]` 代码中的标识符严禁使用拼音与英文混合的方式，更不允许直接使用中文命名（国际通用专有名词如 `alipay`、`renminbi`、`shanghai` 除外）；标识符严禁以单下划线 `_` 或美元符号 `$` 开始或结束（**`[JDK 25]` 中作为未命名变量/模式占位符的独立单下划线 `_`，以及数字字面量和全大写常量词间的合法下划线除外**）。
   * **正例**：`shanghaiTimeZone`、`alipayClient`、`catch (NumberFormatException _)`（仅限 `[JDK 25]`）。
   * **反例**：`_userId`、`getPingfenByName()`、`int $total`、`order_status`。

2. **[NAM-02]【强制】** `[全版本]` 类名使用 `UpperCamelCase` 风格，领域与分层模型后缀遵循阿里规约保持全大写或固定缩写统一（`DO` / `DTO` / `VO` / `BO` / `PO` / `Cmd` / `Qry` / `Event` / `Assembler`，此处明确以阿里规约为准，偏离 Google Style 的驼峰缩写）；方法名、参数名、成员变量、局部变量统一使用 `lowerCamelCase`；全局不可变常量（`static final`）全部大写，单词间用单下划线分隔，力求语义完整自解释。
   * **正例**：`OrderCreateCmd`、`UserAccountVO`、`MAX_RETRY_ATTEMPTS`、`DEFAULT_CONNECT_TIMEOUT_MS`。
   * **反例**：`orderCreateCMD`、`UserAccountVo`、`maxRetryAttempts`（用于 `static final` 不可变常量时）。

3. **[NAM-03]【强制】** `[全版本]` **布尔类型的成员变量、局部变量、DTO/DO 属性及 `record` 组件统一禁止添加 `is` 前缀**，防止 Jackson、Fastjson2、Spring、MyBatis、MapStruct 等序列化与映射框架出现属性名推导错乱（数据库 `is_xxx` 列的显式映射规则见 `[SQL-01]`）。
   * **说明**：在 `record UserState(boolean active) {}` 中，编译器生成的访问器为 `active()`；若定义为 `boolean isActive`，访问器将变为 `isActive()`，导致不同框架分别解析出 `active` 与 `isActive` 造成字段丢失。布尔返回值的业务判断方法正常使用 `isXxx()`、`hasXxx()`、`canXxx()`、`shouldXxx()`。
   * **已发布兼容边界**：本规则不要求破坏已经发布的 JavaBean getter、序列化字段或外部协议字段。存量外部契约若必须保留旧名，应在适配层使用显式序列化/映射注解或兼容别名，并按 `[DOP-09]` 写清旧名到内部属性的映射边界。内部新建或内部可控类型仍按本规则命名。

4. **[NAM-04]【强制】** `[全版本]` 自研工程包名统一使用小写字母，点分隔符之间有且仅有一个自然语义的英语单词，业务领域包名统一采用**单数形式**（如 `com.lingxiao.order.domain`，标准技术约定包如 `annotations` / `constants` 除外；工具类名若有复数含义可使用复数，如 `OrderUtils`）；抽象类命名以 `Abstract` 或 `Base` 开头，异常类命名以 `Exception` 结尾，测试类以被测类名加 `Test`（单测）或 `IT` / `IntegrationTest`（集成测试）结尾。

5. **[NAM-05]【推荐】** `[全版本]` 集合与映射变量命名应直接体现**业务领域语义与键值关系**，严禁使用 `list`、`map`、`data`、`res`、`obj`、`temp`、`val1` 等无意义技术容器名。
   * **正例**：`paidOrders`、`stockBySkuId`、`expiredCouponIds`。
   * **反例**：`orderList1`、`resultMap`、`retData`。

### 1.2 代码格式与现代语法版式

1. **[FMT-01]【强制】** `[全版本]` 版式采用锁定版本的 **`palantir-java-format`**，使用 **`PALANTIR`** 风格。**4 个空格缩进**，严禁使用 Tab 字符；单行字符数上限为 **120 列**（不可截断的长 URL 或协议常量除外）；格式化后仍超限的可拆表达式应调整代码结构；左大括号 `{` 不单独换行（K&R 风格），非空代码块的右大括号 `}` 另起一行，空体可写为 `{}`，后续关键字和闭合符号的位置以格式化器输出为准；二元/三元运算符左右、关键字（`if` / `for` / `while` / `switch` / `catch`）与左括号 `(` 之间、逗号 `,` 之后保留单个空格；**括号 `()` 内侧紧贴表达式，严禁留空格**。

2. **[FMT-02]【强制】** `[全版本]` 严禁使用通配符 `import xxx.*;` 导入类（测试源码只可按项目白名单放行以下静态导入： `org.junit.jupiter.api.Assertions.*`、`org.assertj.core.api.Assertions.*`、`org.mockito.Mockito.*`），且严禁残留未使用的 `import`；**`[JDK 25]` 企业生产代码同样严禁使用模块级通配导入 `import module ...;`（JEP 511）**，确保脱离 IDE 在纯文本 Diff 审查或 AI 上下文切片时仍能精确识别每一个类型的完整归属包。

3. **[FMT-03]【推荐】** `[JDK 21+]` 超过 2 行的 SQL、JSON、HTML、XML、脚本或复杂正则表达式统一使用**文本块（Text Blocks `"""`）**，禁止使用 `+ "\n" +` 字符串拼接；结束分隔符 `"""` 必须独立成行，利用编译器自动剥离公共前导空白（Incidental White Space）的机制对齐缩进。
   * **正例（租户和买家参数均取自已验证的身份上下文）**：
     ```java
     private static final String FIND_PAID_ORDERS_SQL = """
         SELECT id, order_no, pay_amount, gmt_create
         FROM t_trade_order
         WHERE tenant_id = :tenantId
           AND buyer_id = :buyerId
           AND delete_token = 0
           AND order_status = 'PAID'
         ORDER BY id DESC
         """;
     ```

4. **[FMT-04]【推荐】** `[JDK 21+]` `record` 声明或长方法链（`Stream`、`CompletableFuture`）超过 120 列时的断行排版统一以 `[FMT-01]` `palantir-java-format` 自动格式化输出为准，**严禁手工强行断行对抗格式化器输出**（否则 `spotless:check` 将阻断构建）。
   * **正例**：
     ```java
     /** 订单创建时记录的事件标识、交易金额及发生时间。 */
     public record TradeOrderCreatedEvent(
             String eventId, Long orderId, Long buyerId, BigDecimal payAmount, Instant occurredAt) {}
     ```

5. **[FMT-05]【推荐】** `[全版本]` 超过 5 位十进制数字或十六进制掩码的字面常量，推荐使用数字下划线分隔符增强可读性（如 `1_000_000L`、`0xFF00_FF00`），避免多写或少写 `0`。

### 1.3 常量定义与数值安全

1. **[NUM-01]【强制】** `[全版本]` 严禁任何魔法值（未经定义的字面常量）直接出现在业务代码中，具备枚举语义的状态码、错误码、类型码必须定义为 `enum` 而非零散 `int` / `String` 字面量；`long` 或 `Long` 赋值时数值后必须使用**大写 `L`**，严禁使用小写 `l`（极易与数字 `1` 混淆）。

2. **[NUM-02]【强制】** `[全版本]` 浮点数之间严禁使用 `==` 判断相等；涉及金额、费率、税率、清结算等精确计算场景**严禁在任何环节经过 `float` 或 `double`**。精确金额应从协议约定的十进制字符串或整数最小货币单位（如“分”）进入领域层，并严守以下四条 `BigDecimal` 铁律：
   1. **构造铁律**：十进制文本使用 `new BigDecimal(amountText)`，整数最小单位分转元使用 `BigDecimal.valueOf(cents, 2)`；**严禁调用 `new BigDecimal(double)`**（Sonar `java:S2111`），也严禁先用 `double` 运算再调 `BigDecimal.valueOf(double)`；
   2. **比较铁律**：比较数值相等必须使用 `a.compareTo(b) == 0`，**严禁使用 `equals()`**（`equals` 同时比对标度 `scale`，`1.0` 与 `1.00` 返回 `false`）；
   3. **除法与舍入铁律**：调用 `divide` **必须显式指定标度 `scale` 与舍入模式 `RoundingMode`**，严禁调用无舍入参数的 `a.divide(b)`（遇非终止无限循环小数时直接抛出 `ArithmeticException`）；**有效标度与舍入模式（如 `HALF_UP`、`HALF_EVEN`、`DOWN`）必须取自币种/清算协议定义或业务常量，需求未明确时按 `[AGT-03]` 询问确认，严禁 AI 私自硬编码默认舍入模式**；
   4. **序列化铁律**：转为字符串传输、入库或拼接验签原文时，**必须调用 `toPlainString()`**，严禁调用 `toString()`——当标度为负（如 `new BigDecimal("100").stripTrailingZeros().toString()` 实测输出 `"1E+2"`）或调整指数小于 `-6`（如 `"0.0000001"` 输出 `"1E-7"`）时，`toString()` 会输出科学计数法引发下游解析崩溃。
   * **反例**：
     ```java
     BigDecimal badInit = new BigDecimal(0.1); // 实际值为 0.100000000000000005551115...
     BigDecimal badDiv = new BigDecimal("10.00").divide(BigDecimal.valueOf(3)); // 非终止小数直接抛 ArithmeticException
     ```
   * **正例**：
     ```java
     BigDecimal totalAmount = BigDecimal.valueOf(1000L, 2); // 1000 分 -> 10.00 元
     BigDecimal unitShare = totalAmount.divide(BigDecimal.valueOf(3), 2, RoundingMode.DOWN);
     String wireAmount = unitShare.toPlainString();
     ```

3. **[NUM-03]【强制】** `[全版本]` 所有包装类对象（`Integer`、`Long`、`Boolean` 等）之间的值比较**必须使用 `equals` 或 `Objects.equals(a, b)`**，严禁使用 `==`（即使数值落在 `-128` 至 `127` 缓存区间内也严禁依赖）。**同时必须保证比较两侧与集合查找键的包装类型完全一致**：`Objects.equals(1L, 1)` 返回 `false`，对键类型为 `Long` 的映射调用 `get(intOrderId)` 时，`int` 会装箱为 `Integer`。`HashMap` 通常查不到对应的 `Long` 键并返回 `null`，使用自然排序的非空 `TreeMap` 则可能抛出 `ClassCastException`。跨层传递的主键 ID 统一固定为 `Long`。

4. **[NUM-04]【强制】** `[全版本]` **防范自动拆箱 `NullPointerException` 与三目运算符隐式拆箱陷阱**：
   * 数据库聚合查询结果、RPC 返回值或 Map 取值若可能为 `null`，严禁直接赋值给基本数据类型（`int` / `long` / `boolean`）；
   * 在三目运算符 `condition ? expr1 : expr2` 中，若一侧为基本类型（或字面量 `0`），另一侧为可能为 `null` 的包装类型，编译器会自动对包装类插桩调用 `xxxValue()` 拆箱，命中空分支立即触发 `NullPointerException`！两侧类型必须显式对齐。
   * **反例**：
     ```java
     Integer cachedCount = null;
     // 当 useDefault 为 false 时，执行 cachedCount.intValue() 直接抛 NullPointerException！
     Integer finalCount = useDefault ? 0 : cachedCount;
     ```
   * **正例**：
     ```java
     Integer cachedCount = null;
     Integer finalCount = useDefault ? Integer.valueOf(0) : cachedCount;
     ```

5. **[NUM-05]【强制】** `[全版本]`（数值溢出安全红线）涉及外部入参参与的分页偏移量、文件字节数、库存扣减、金额分值换算、过期毫秒数计算时，必须防范有符号整数溢出；高风险算术运算**必须使用 `Math.addExact()`、`Math.subtractExact()`、`Math.multiplyExact()`、`Math.toIntExact()`**，使溢出立即抛出 `ArithmeticException` 而非静默回绕为负数造成越权或资损。
   * **反例**：
     ```java
     // 当 ttlSeconds 为 int 且传入 3_000_000 时，乘法先按 32 位 int 溢出为负数，再拓宽为 long
     long expireAtMillis = clock.millis() + ttlSeconds * 1000;
     ```
   * **正例**：
     ```java
     long expireAtMillis = Math.addExact(clock.millis(), Math.multiplyExact((long) ttlSeconds, 1000L));
     ```

6. **[NUM-06]【推荐】** `[JDK 21+]` 将数值限制在上下界 `[min, max]` 区间内时，统一使用标准库 **`Math.clamp(value, min, max)`**，替代易写反边界参数的嵌套写法 `Math.max(min, Math.min(max, value))`（Sonar `java:S6885`、`java:S6913`）。

7. **[NUM-07]【强制】** `[全版本]` **金额按比例分摊（优惠券、满减、运费拆分至订单明细）必须同时满足“总额守恒 `Σ分摊额 == 总额`”与“逐行不越界 `0 <= 分摊额 <= 该行可抵扣上限`”**：
   * 严禁对每项独立四舍五入（产生总额不等对账差），**也严禁无脑将全部尾差一次性倒挤给固定末项或单一最大项**（当明细行多且末项极便宜时，实测会出现 `0.01` 元商品分到 `0.03` 元优惠导致行实付变为负数的严重错账！）；
   * 最大余额法先按约定权重计算各行份额，向下取整至最小货币单位，再按截断余数从大到小分配尾差，同余数按约定的稳定明细顺序。优惠抵扣以各行上限为权重时，要求总额不超过上限之和，且总额和各行上限均能以协议标度精确表示。若协议另定权重，还须按协议处理各行上限。逆向部分退款必须按落库的正向分摊明细原路回退，严禁重算比例。
   * **正例（按可抵扣上限分摊优惠）**：
     ```java
     /** 按可抵扣上限分摊优惠。调用方提供顺序稳定的明细；返回相同顺序的只读列表，同余数优先分给较早的明细。 */
     public static List<BigDecimal> allocateDiscount(BigDecimal total, List<BigDecimal> lineCaps, int scale) {
         if (scale < 0 || total.signum() < 0) {
             throw new IllegalArgumentException("scale and total must be non-negative");
         }
         BigDecimal normalizedTotal = total.setScale(scale, RoundingMode.UNNECESSARY);
         List<BigDecimal> caps = new ArrayList<>(lineCaps.size());
         BigDecimal capSum = BigDecimal.ZERO;
         for (BigDecimal lineCap : lineCaps) {
             Objects.requireNonNull(lineCap, "line cap must not be null");
             if (lineCap.signum() < 0) {
                 throw new IllegalArgumentException("line cap must be non-negative");
             }
             BigDecimal cap = lineCap.setScale(scale, RoundingMode.UNNECESSARY);
             caps.add(cap);
             capSum = capSum.add(cap);
         }
         if (caps.isEmpty() || normalizedTotal.compareTo(capSum) > 0) {
             throw new IllegalArgumentException("nonempty line caps must cover the total");
         }
         if (normalizedTotal.signum() == 0) {
             return Collections.nCopies(caps.size(), normalizedTotal);
         }

         List<BigDecimal> shares = new ArrayList<>(caps.size());
         List<BigDecimal> remainders = new ArrayList<>(caps.size());
         List<Integer> remainderOrder = new ArrayList<>(caps.size());
         BigDecimal allocated = BigDecimal.ZERO;
         for (BigDecimal cap : caps) {
             int lineIndex = shares.size();
             BigDecimal numerator = normalizedTotal.multiply(cap);
             BigDecimal share = numerator.divide(capSum, scale, RoundingMode.DOWN);
             BigDecimal remainder = numerator.subtract(share.multiply(capSum));
             shares.add(share);
             remainders.add(remainder);
             if (remainder.signum() > 0) {
                 remainderOrder.add(lineIndex);
             }
             allocated = allocated.add(share);
         }
         remainderOrder.sort((left, right) -> remainders.get(right).compareTo(remainders.get(left)));
         int remainingUnits =
                 normalizedTotal.subtract(allocated).movePointRight(scale).intValueExact();
         BigDecimal unit = BigDecimal.ONE.movePointLeft(scale);
         for (int line : remainderOrder.subList(0, remainingUnits)) {
             shares.set(line, shares.get(line).add(unit));
         }
         return Collections.unmodifiableList(shares);
     }
     ```

### 1.4 局部变量类型推导与未命名变量

1. **[VAR-01]【强制】** `[JDK 21+]` 局部变量类型推导 `var` 遵循 OpenJDK《LVTI Style Guidelines》（G1 至 G7）核心精神——**“阅读代码优先于编写代码，脱离 IDE 悬浮提示也能从当前上下文清晰判读变量类型”**。本手册从严规定以下四类场景**严禁使用 `var`**：
   1. 右侧为无泛型实参的钻石操作符或空泛型静态工厂，如 `var list = new ArrayList<>();`、`var empty = List.of();`、`var map = HashMap.newHashMap(128);`（类型会静默退化为 `Object` 容器，违反 G6；必须写明类型实参如 `HashMap.<Long, User>newHashMap(128)` 或在左侧显式声明接口类型）；
   2. 右侧为整数字面量或浮点字面量，如 `var mask = 0xFF;`、`var count = 0;`（本手册从严要求显式声明基本类型，避免混淆 `byte` / `short` / `int` / `long` / `double` 宽度意图，参考 G7）；
   3. 右侧为 `null`（编译期非法）或返回类型不自解释的业务方法且变量名未体现领域类型（如 `var res = execute(req);`，参考 G1、G3）；
   4. 局部变量作用域跨度超过 20 行（参考 G2），或包含跨复杂分支的多次重赋值。
   * **正例**（右侧构造器、带泛型实参的静态工厂或 `try-with-resources` 类型一目了然时，用 `var` 消除冗余噪声，Sonar `java:S6212`）：
     ```java
     var userCache = HashMap.<Long, UserProfile>newHashMap(128);
     try (var reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
         String headerLine = reader.readLine();
         if (headerLine == null) {
             throw new IllegalArgumentException("CSV header line missing");
         }
         return parseHeader(headerLine);
     }
     ```

2. **[VAR-02]【推荐】** `[JDK 25]` 明确不使用的 `catch` 异常参数、Lambda 参数、增强 `for` 循环元素、`try-with-resources` 作用域句柄或 `record` 解构组件，统一使用**未命名变量/模式 `_`** 占位（JEP 456，JDK 22 转正，本手册 LTS 矩阵下仅 `[JDK 25]` 启用；未使用异常参数对应 Sonar `java:S7467`），禁止再使用 `ignored`、`unused`、`e2` 等人工约定名。
   * **跨版本编译红线**：单下划线 `_` 在 JDK 8 中作普通变量名产生警告、**作 Lambda 形参直接编译报错**；**在 JDK 9 至 JDK 21 中属于保留关键字，任何位置用作标识符均直接编译失败**！因此在 **`[JDK 8]`、`[JDK 21]` 及跨 21/25 公共 SDK 中严禁出现占位符 `_`**。
   * **正例（仅限 `[JDK 25]`）**：
     ```java
     // 1. 未使用的 Lambda 参数
     orderMap.forEach((orderId, _) -> auditLoadedOrder(orderId));

     // 2. try-with-resources 中无需引用句柄的作用域许可令牌
     try (var _ = rateLimiter.acquireScope()) {
         dispatchPaymentInstruction(cmd);
     }
     ```

### 1.5 面向对象与面向数据编程（OOP 与 DOP）

1. **[DOP-01]【强制】** `[全版本]` 所有覆写父类或实现接口的方法必须添加 `@Override` 注解；对外暴露的 HTTP / RPC / MQ 接口契约**严禁使用 `Map<String, Object>`、`JSONObject`、`ResponseEntity<?>` 或 `Object` 万能容器替代强类型模型类**；废弃方法或类必须标注 `@Deprecated`（`[JDK 21+]` 须写明 `@Deprecated(since = "...", forRemoval = ...)`）并在 Javadoc 中通过 `@see` 指明精确替代 API。

2. **[DOP-02]【推荐】** `[JDK 21+]` 纯数据载体全面践行 Brian Goetz《Data-Oriented Programming in Java》四项原则：
   1. **建模数据、全部数据、且仅建模数据（Model the data, the whole data, and nothing but the data）**；
   2. **数据不可变（Data is immutable）**；
   3. **在边界处校验（Validate at the boundary）**；
   4. **让非法状态在类型层面不可表示（Make illegal states unrepresentable）**。
   * 对**新建且协议受控**的无状态载体（不需要 ORM 运行期代理回填或原地状态突变的 `Request`、`Response`、`Cmd`、`Qry`、`DTO`、`VO`、`DomainEvent` 及值对象如 `Money`），默认声明为 `record`（存量已发布契约的兼容性前置条件见 `[DOP-09]` 与 `[TST-06]`）。
   * **Lombok 互斥铁律**：**严禁在 `record` 上叠加 `@Data`、`@Value`、`@Setter`、`@NoArgsConstructor`、`@AllArgsConstructor`**；组件 ≤ 5 个的 `record` 直接使用规范构造器或具名静态工厂，仅当组件 > 5 个时允许谨慎添加 `@Builder`。

3. **[DOP-03]【强制】** `[JDK 21+]` `record` 仅提供组件引用的**浅不可变（Shallowly Immutable）**。若 `record` 组件包含 `List`、`Set`、`Map`，必须在紧凑构造器（Compact Constructor）中执行防御性不可变拷贝（`List.copyOf` / `Set.copyOf` / `Map.copyOf`，且其元素自身也应为不可变类型）与业务不变量校验；**严禁在 `record` 组件中使用原始数组 `T[]` 或 `byte[]`**（数组默认按对象身份判等。两个内容相同的不同数组会让自动生成的 `record.equals` 返回 `false`）。
   * **金额值对象的固定标度**。`record`（如 `Money`）中的 `BigDecimal` 组件参与值相等判定时，应在紧凑构造器中按币种标度执行 `amount = amount.setScale(currencyScale, RoundingMode.UNNECESSARY)`。它检查数值能否无舍入地表示，例如标度为 2 时 `1.230` 可精确转成 `1.23`，`1.231` 会抛出 `ArithmeticException`。协议若限制原文的小数位数，须在归一化前校验原文。严禁私自用 `HALF_UP` 舍入或用 `stripTrailingZeros()` 代替固定标度。后者保留数值，但可能改变 `equals` 结果、产生负标度或使 `toString()` 输出科学计数法（如 `100` 变为 `1E+2`）。
   * **正例**：
     ```java
     /** 单次批量审批的申请编号与说明，申请编号按提交顺序冻结。 */
     public record BatchApproveCmd(String approvalRemark, List<Long> applyIds) {
         private static final int MAX_BATCH_SIZE = 200;

         public BatchApproveCmd {
             Objects.requireNonNull(approvalRemark, "approvalRemark must not be null");
             if (applyIds == null || applyIds.isEmpty() || applyIds.size() > MAX_BATCH_SIZE) {
                 throw new IllegalArgumentException("applyIds size must be in [1, 200]");
             }
             applyIds = List.copyOf(applyIds); // 同时校验内部无 null 元素并冻结集合
         }
     }
     ```

4. **[DOP-04]【推荐】** `[JDK 21+]` 当**同一可部署单元内部**的业务返回值或领域动作存在固定且封闭的几种结构化形态时（如支付裁决、风控审核、优惠券核销结果），优先使用 **`sealed interface` 搭配 `record` 子类型**建模代数数据类型（ADT），并在消费侧使用**不带 `default` 分支的 `switch` 表达式 + Record Pattern 解构**（Sonar `java:S6878`），交由编译器强制执行分支穷尽性（Exhaustiveness）检查。
   * **跨单元演进边界**：“不写 `default`”**仅限于与消费侧同库同版本编译部署的内部 `sealed` / `enum` 类型**！若被匹配类型来自独立发版的外部二方包或远程协议，提供方新增子类型后未重编的旧消费方会在运行期抛出 `MatchException`——跨单元契约必须按 `[DOP-09]` 在防腐层显式保留 `default` 兜底映射；此外若待匹配引用可空，须显式处理 `null`。
   * **正例（100% 兼容 `[JDK 21+]`）**：
     ```java
     import java.math.BigDecimal;
     import java.math.RoundingMode;
     import java.util.Objects;

     /** 退款裁决结果格式化器。 */
     public final class RefundDecisionFormatter {
         /** 退款驳回原因枚举。 */
         public enum RefundRejectReason {
             /** 申请退款金额超过剩余可退金额。 */
             INSUFFICIENT_REFUNDABLE_AMOUNT("A7201", "可退金额不足"),
             /** 订单已超过售后退货有效期限。 */
             WINDOW_EXPIRED("A7202", "已超过售后退货有效期限");

             private final String code;
             private final String tip;

             RefundRejectReason(String code, String tip) {
                 this.code = code;
                 this.tip = tip;
             }

             public String code() {
                 return code;
             }

             public String tip() {
                 return tip;
             }
         }

         /** 退款裁决可能通过、驳回，或进入人工审核。 */
         public sealed interface RefundDecision
                 permits RefundDecision.Approved, RefundDecision.Rejected, RefundDecision.ManualReview {
             /** 退款已通过，金额与退款单号一并返回。 */
             record Approved(String refundNo, BigDecimal amount) implements RefundDecision {
                 public Approved {
                     Objects.requireNonNull(refundNo);
                     Objects.requireNonNull(amount);
                     amount = amount.setScale(2, RoundingMode.UNNECESSARY);
                 }
             }

             /** 退款被驳回，原因用于选择对外错误码。 */
             record Rejected(RefundRejectReason reason) implements RefundDecision {
                 public Rejected {
                     Objects.requireNonNull(reason);
                 }
             }

             /** 退款已转人工审核，以工单号跟踪。 */
             record ManualReview(String ticketId) implements RefundDecision {
                 public ManualReview {
                     Objects.requireNonNull(ticketId);
                 }
             }
         }

         public String formatDecision(RefundDecision decision) {
             Objects.requireNonNull(decision, "decision must not be null");
             return switch (decision) {
                 case RefundDecision.Approved(var no, var amt) -> "退款通过[" + no + "]，金额：" + amt.toPlainString();
                 case RefundDecision.Rejected(var reason) -> "退款驳回[" + reason.code() + "]：" + reason.tip();
                 case RefundDecision.ManualReview(var ticketId) -> "转人工审核，工单号：" + ticketId;
             };
         }
     }
     ```

5. **[DOP-05]【强制】** `[JDK 21+]` 类型检查后紧跟同类型强转的代码，必须重构为 `instanceof` 类型模式匹配（Sonar `java:S6201`）。
   * **反例**：
     ```java
     if (payload instanceof TextMessage) {
         TextMessage msg = (TextMessage) payload;
         return msg.getText();
     }
     ```
   * **正例**：
     ```java
     if (payload instanceof TextMessage msg) {
         return msg.getText();
     }
     ```

6. **[DOP-06]【推荐】** `[JDK 25]` 子类构造器在委托调用 `super(...)` 或 `this(...)` 之前需要校验入参、规范化参数或初始化本类自有字段时，直接在构造器前导块（Prologue）编写逻辑（**灵活构造器体，JEP 513**），无需再绕写 `private static` 校验辅助方法。
   * **早期构造上下文安全边界**：在 `super(...)` 之前的前导块中，允许调用入参对象的方法及写入正在构造的本类未初始化字段，但编译期**严禁读取正在构造的当前实例（`this`）、读取本类/父类实例字段或调用当前实例的方法**；同时 `[全版本]` 严禁在任何父类构造器中调用可被子类覆写的非 `final` 方法。
   * **正例（`[JDK 25]`）**：
     ```java
     /** 企业租户持有去除首尾空白并统一为大写的信用代码。 */
     public class EnterpriseTenant extends BaseTenant {
         private final String creditCode;

         public EnterpriseTenant(Long tenantId, String rawCreditCode) {
             if (rawCreditCode == null || rawCreditCode.isBlank()) {
                 throw new IllegalArgumentException("Unified social credit code required");
             }
             this.creditCode = rawCreditCode.strip().toUpperCase(Locale.ROOT);
             super(tenantId); // JEP 513：入参校验与本类字段赋值完成后再调用父类构造器
         }
     }
     ```

7. **[DOP-07]【强制】** `[JDK 25]` 企业级服务端工程与二方包**严禁使用无外层 `class` 声明的紧凑源文件及实例 `void main()` 方法（JEP 512）**；该特性仅允许在本地运维单文件脚本或原型演示中使用。

8. **[DOP-08]【推荐】** `[全版本]` 领域 `Repository` 端口、基础设施防腐层的外部网关、跨进程 RPC Facade，以及已有两种或更多实现且需要统一调用的扩展点，推荐用 `interface` 表达契约。只有单一实现的应用编排类或内部组件，推荐直接使用具体类，避免机械生成 `IXxxService` + `XxxServiceImpl`。

9. **[DOP-09]【强制】** `[全版本]` **跨进程与持久化契约演进兼容四铁律（只增不改、对未知值宽容）**：
   * **适用边界**：本规则约束已发布的跨进程协议、持久化格式和独立发版二方包；模块内部类型、同库同版本一起编译部署的内部接口按内部重构规则处理，不得把外部契约约束扩大到内部类名或局部字段。
   * **命名映射**：确需保留外部旧字段名时，在适配层显式声明序列化名、数据库列名或映射别名，内部模型可使用符合 `[NAM-03]` 的名称。是否采用过渡期双写或别名，须按调用方迁移证据和支持期限决定，不能为了摘要完整而默认双写。
   1. **二方包返回值与消息体禁裸传 `enum`**（阿里黄山版核心红线）：RPC 二方包出参 DTO 及 MQ 消息体中禁止直接使用 `enum` 类型字段（提供方新增枚举值会导致未升级消费方反序列化直接报错），应传输稳定的 `String` 编码并在消费方防腐层映射为本地枚举（未知编码显式降级为 `UNKNOWN` 或按协议拒绝）；
   2. **数据库严禁存枚举 `ordinal()`**：持久化枚举必须存储显式业务编码（配合 MyBatis `TypeHandler` 或 JPA `AttributeConverter`），**严禁使用 `EnumOrdinalTypeHandler` 或 JPA 默认的 `@Enumerated(EnumType.ORDINAL)`**（调整枚举声明顺序即造成历史数据全部错位）；
   3. **已发布模型演进保护**：已上线的 HTTP / MQ / SDK 模型只允许新增可选字段，严禁删除、重命名字段或将外部仍通过 `getXxx()` 二进制调用的存量 JavaBean 擅自替换为 `record`。公开二方包中的 `record` 若确需新增可选组件，保留旧签名的重载构造器只能维持旧构造调用点的链接；新增组件仍会改变规范构造器、`getRecordComponents()` 反射结果、序列化形状及生成的 `equals` / `hashCode` / `toString` 行为。旧构造器若以 `null` 填充新组件，在 `@NullMarked` 下须将该组件标注为 `@Nullable`。JSON Mapper 保持忽略未知属性（严禁全局开启 `FAIL_ON_UNKNOWN_PROPERTIES`）；
   4. **缓存与消息禁带全限定类名**：Redis 缓存与 MQ 严禁使用 JDK 原生序列化，严禁写入 `@class` / `activateDefaultTyping` 多态类名（重构包名即引发全量反序列化雪崩且构成安全漏洞）。

10. **[DOP-10]【强制】** `[全版本]` **依赖注入与 Lombok 受控白名单规范**：
    * Spring Bean 依赖统一采用**构造器注入 + `private final` 字段**（单构造器省略 `@Autowired`），**严禁字段注入 `@Autowired private Xxx`**（Sonar `java:S6813`）与 Setter 注入；严禁用 `@Lazy` 或开启 `allow-circular-references` 掩盖循环依赖（出现循环依赖必须重构拆分职责）；
    * **Lombok 允许白名单**：`@Getter`、`@Setter`（用于可变 `DO`/`PO`，以及无 `record` 可用的存量 `[JDK 8]` DTO）、`@RequiredArgsConstructor`、`@Slf4j`、`@Builder`（仅限 > 5 组件载体）、`@ToString.Exclude`；
    * **Lombok 严禁黑名单**：**严禁使用 `@SneakyThrows`**（隐藏受检异常声明；异常在运行时仍按原类型抛出。Spring 默认遇 `RuntimeException` 或 `Error` 回滚，受检异常是否回滚取决于实际事务配置）、`@Data`（JPA 关联实体易触发双向 `hashCode/toString` 栈溢出；`[JDK 21+]` 新建 DTO 统一用 `record`）、`@Cleanup`、`val`、`@Synchronized`；**新建工程**推荐在根目录提交 `lombok.config` 将上述黑名单设为 `flagUsage = error`（存量工程须分批治理，严禁一次性全局开启破坏存量编译，`[AGT-03]`）。

### 1.6 空安全契约规约（JSpecify 与 NullAway）

1. **[NUL-01]【强制】** `[全版本]` **方法返回值类型为集合（`List` / `Set` / `Map`）或数组时，严禁返回 `null`！** 查询无结果时必须返回对应类型的空集合（`[JDK 21+]` 用 `List.of()` / `Set.of()` / `Map.of()`；`[JDK 8]` 用 `Collections.emptyList()` 等）或具体元素类型的零长数组（如 `new String[0]`），彻底免除调用方重复判空负担。

2. **[NUL-02]【推荐】** `[JDK 21+]` 新建业务模块与公共二方库统一采用 **JSpecify（`org.jspecify.annotations`）** 建立编译期空安全契约（Spring Boot 4.0 / Spring Framework 7 官方默认标准，已废弃 `org.springframework.lang.Nullable`；Spring Boot 3.2–3.5 工程亦推荐引入 `org.jspecify:jspecify:1.0.0` 对齐）：
   * 在每个业务包的 `package-info.java` 上逐包标注 **`@NullMarked`**（注：Java 包注解**不递归作用于子包**，每个子包均须独立放置 `package-info.java`）。包内适用的未标注引用类型默认非空；局部变量自身的空性由赋值和控制流推断，泛型中的未标注类型变量保留其类型实参的空性。[JSpecify 空性指南](https://jspecify.dev/docs/user-guide/#local-variables)
   * 仅在确需允许 `null` 的位置显式标注 **`@org.jspecify.annotations.Nullable`**（JSpecify 为 `TYPE_USE` 注解：`List<@Nullable String>` 表示列表非空但元素可空，`@Nullable List<String>` 表示列表引用可空）；
   * 注意 `@NullMarked` 仅为静态契约，反序列化入口、外部驱动返回值（如 `BufferedReader.readLine()`）及未受检三方库边界仍须显式转换与校验；严禁在同一工程混用多套碎片化 `@Nullable` 注解。
   * **正例（`package-info.java`）**：
     ```java
     @NullMarked
     package com.lingxiao.order.domain.model;

     import org.jspecify.annotations.NullMarked;
     ```

3. **[NUL-03]【推荐】** `[全版本]` 跨层公开查询方法返回**单个对象且结果可能缺失**时，优先返回 `Optional<T>`；**严禁将 `Optional` 用作类的成员字段、`record` 组件、方法形参或集合元素类型**；**严禁未经显式守卫（`[JDK 21+]` `isEmpty()` / `isPresent()`，`[JDK 8]` `isPresent()`）直接裸调 `optional.get()`**，优先使用 `map(...)`、`orElse(...)`、`orElseGet(...)` 或 `orElseThrow(...)`（注：无参 `orElseThrow()` 需 JDK 10+，`[JDK 8]` 必须传入异常 `Supplier`）。

4. **[NUL-04]【强制】** `[JDK 21+]` **“结果缺失或业务失败”唯一表达决策表（同一方法严禁混用多种空语义，严禁对 `Optional` 调 `.orElse(null)` 后再做 `if (x == null)` 判空）**：

| 业务场景 | 唯一合规返回契约 | ❌ 严禁写法 |
| :--- | :--- | :--- |
| 查询返回集合或数组 | 按声明返回类型返回对应不可变空容器（`List.of()` / `Set.of()` / `Map.of()`，或具体类型的零长数组如 `new String[0]`） | 返回 `null` 或 `Optional<List<T>>` |
| 跨层公开单值查询，业务上允许不存在 | `Optional<T>` | 返回裸 `null`；调 `.orElse(null)` 退回空指针语义 |
| 包内私有辅助方法、内部缓存探测或可选配置字段 | `@Nullable T` | 强套 `Optional` 参数或字段增加包装开销 |
| 违反业务前置条件，且方法采用异常契约（未声明结果 ADT） | 抛出带 `A` 类错误码枚举的业务异常 | 返回 `Optional.empty()` 让上层漏判静默略过 |
| 存在多种预期内的结构化业务裁决分支 | 采用 `sealed interface` 结果代数类型时，常规前置条件拒绝返回 `Rejected`。[§7.3](./ai-guardrails-and-gates.md#73-现代-java-端到端标杆代码样板) 中，券核销后发生订单版本冲突须抛出专用异常，整笔事务回滚后由异常处理器映射为 `A7104` | 用抛异常充当常规业务分支控制流 |

   * **NullAway 编译期门禁配置参考（Maven，`[JDK 21+]`）**：在 `maven-compiler-plugin` 的 `annotationProcessorPaths` 中加入 `error_prone_core` 与 `nullaway`；在 `<compilerArgs>` 中依次配置 `<arg>-XDcompilePolicy=simple</arg>`、`<arg>--should-stop=ifError=FLOW</arg>` 以及合并为**单一参数**的 `<arg>-Xplugin:ErrorProne -XepDisableAllChecks -Xep:NullAway:ERROR -XepOpt:NullAway:OnlyNullMarked=true -XepOpt:NullAway:JSpecifyMode=true</arg>`（切勿将 `-Xep` 拆成多个 `<arg>`；**当实际运行 `javac` 为 JDK 21 而非 JDK 22+/25 时，开启 `JSpecifyMode=true` 还必须使用支持该参数的 OpenJDK 21.0.8+ 发行版——如 Eclipse Temurin 21.0.8+，Oracle JDK 21 不适用——并追加 `<arg>-XDaddTypeAnnotationsToSymbol=true</arg>`**）；同时按实际运行 `javac` 的方式传递 `jdk.compiler` 模块 `--add-exports` / `--add-opens` 参数（进程内编译写入 `.mvn/jvm.config`，开启 `<fork>true</fork>` 或 Toolchains 派生子 `javac` 时使用 `<arg>-J--add-exports=...</arg>` 与 `<arg>-J--add-opens=...</arg>`）。

### 1.7 日期、时间与分布式时钟规约

1. **[TIM-01]【强制】** `[全版本]` 新写业务代码全面使用 **`java.time`（JSR-310）不可变线程安全时间体系**：物理时间点用 `Instant`，无时区日历日期/时间用 `LocalDate` / `LocalDateTime`，带时区时间用 `ZonedDateTime` / `OffsetDateTime`，时间跨度用 `Duration`（精确秒/纳秒）与 `Period`（年/月/日）。**严禁在新代码中声明 `java.util.Date`、`java.sql.Date`、`Calendar` 及非线程安全的 `SimpleDateFormat`**。

2. **[TIM-02]【强制】** `[全版本]` 日期格式化统一使用线程安全的 `DateTimeFormatter` 并声明为 `static final` 常量；日历年格式化**必须使用小写 `yyyy`（或严格模式 `ResolverStyle.STRICT` 下的 `uuuu`），严禁误用大写 `YYYY`（随 Locale 周规则变化的周历年 Week-based Year，跨年周的周历年可能与日历年相差 1 年，Sonar `java:S3986`）**；24 小时制使用大写 `HH`，严禁误用 12 小时制小写 `hh`；月份和星期文本须显式指定协议要求的区域。使用完整英文名称时可用 `DateTimeFormatter.ofPattern("MMMM EEEE", Locale.ENGLISH)`，不能依赖 `Locale.ROOT` 提供完整英语词形。
   * **正例**：`DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")`
   * **反例**：`DateTimeFormatter.ofPattern("YYYY-MM-dd hh:mm:ss")`

3. **[TIM-03]【强制】** `[全版本]` 跨时区系统、前后端接口或微服务间报文传输物理时间点，统一采用 **UTC 毫秒时间戳（`Instant.toEpochMilli()`）** 或带明确偏移量的 **ISO-8601 字符串（如 `2026-12-02T08:00:00Z`）**；执行 `Instant` 与 `LocalDateTime` 互转或配置数据库连接时必须显式锁定业务时区（如 `ZoneId.of("Asia/Shanghai")` 及 JDBC 显式时区参数），**严禁调用 `ZoneId.systemDefault()` 依赖容器宿主机操作系统默认时区**。

4. **[TIM-04]【强制】** `[全版本]`（单调时钟红线）业务代码获取当前墙上时间统一通过注入的 `clock.millis()` / `Instant.now(clock)`（见 `[TIM-06]`，严禁 `new Date().getTime()`，`System.currentTimeMillis()` 仅限不参与业务状态裁决的底层框架埋点）；**计算操作耗时、锁等待剩余预算、重试退避间隔等相对时间差（Elapsed Time）时，必须使用单调递增时钟 `System.nanoTime()`**，严禁使用受 NTP 时钟同步回拨影响而可能倒退产生负数的墙上时钟。
   * **正例**：
     ```java
     long startNanos = System.nanoTime();
     try {
         return gatewayClient.invoke(request);
     } finally {
         long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
         log.debug("Gateway invoked, elapsedMs={}", elapsedMs);
     }
     ```

5. **[TIM-05]【强制】** `[全版本]` 推算“一年后”、“月末最后一天”或校验闰年日期时，严禁硬编码 `365` 天或 `30 * 86400_000L` 毫秒算术加法（忽略闰年 366 天与大小月会导致账期错位）；必须使用 `LocalDate.plusYears(1)`、`plusMonths(1)`、`TemporalAdjusters.lastDayOfMonth()` 或 `Year.isLeap(year)`。

6. **[TIM-06]【强制】** `[全版本]` **多节点高并发环境下的线程安全 `Clock` 注入与防时钟偏斜红线**：
   1. **强制注入 `java.time.Clock`**：各目标版本 JDK 规范均要求所有 `Clock` 实现保证线程安全（JDK 内置 `Clock.system` / `fixed` 等实现均为不可变且线程安全）。Spring 工程统一声明全局单例 `Clock` Bean（如 `Clock.system(ZoneId.of("Asia/Shanghai"))`），应用与领域组件获取当前时间**必须通过构造器注入的 `clock` 调用 `Instant.now(clock)`、`LocalDate.now(clock)`、`LocalDateTime.now(clock)`**；**严禁在业务代码中调用无参 `LocalDate.now()` / `LocalDateTime.now()` / `ZonedDateTime.now()`**（其内部隐式调用 `ZoneId.systemDefault()`，既造成多节点容器时区不一致事故，又导致单测无法用 `Clock.fixed(...)` 精确覆盖跨年/零点过期边界）；
   2. **防范多节点时钟偏斜（Clock Skew）**：分布式多实例部署下不同物理节点的本地墙上时钟存在毫秒至秒级漂移，**严禁将应用节点本地生成的毫秒时间戳作为跨节点并发状态覆盖顺序、软删除唯一键或最终写库有效期核销的裁决依据**。本地 `Clock` 可用于展示或预判。并发状态演进按数据库前置状态、乐观锁版本号或单调序列裁决；核销有效期在写库时用权威数据库时间判定（见 `[TXN-04]`）。
   * **正例**：
     ```java
     /** 使用注入的时钟判断优惠券的展示状态。 */
     public final class CouponExpiryPolicy {
         private final Clock clock;

         public CouponExpiryPolicy(Clock clock) {
             this.clock = Objects.requireNonNull(clock);
         }

         /** 查询展示使用应用时钟；最终核销有效期由数据库裁决。 */
         public boolean isExpiredForPreview(Instant validUntil) {
             return !Instant.now(clock).isBefore(validUntil);
         }
     }
     ```

### 1.8 集合处理与流式计算

1. **[COL-01]【强制】** `[全版本]` 只要覆写 `equals` 就必须同时覆写 `hashCode`；存入 `Set` 的元素及作为 `Map` Key 的对象**必须具备不可变哈希特征**——严禁将运行期还会修改参与 `equals/hashCode` 计算字段的可变对象放入 `HashSet` 或用作 `HashMap` 的 Key，否则字段修改后哈希槽位漂移会导致元素无法检索并引发内存泄漏。

2. **[COL-02]【强制】** `[全版本]` 判断集合是否为空统一使用 `collection.isEmpty()`，禁止使用 `collection.size() == 0`。使用 `Collectors.toMap()` 转换流为 `Map` 时必须明确业务键唯一性与空值契约：
   1. **重复 Key 策略**：若 Value 非空且重复键代表上游脏数据，使用双参 `toMap(k, v)` 快速失败报错；若业务允许合并覆盖，必须显式定义确定性合并函数（如按版本号取最新值，严禁对无序流盲目写 `(v1, v2) -> v2` 造成随机覆盖）；
   2. **Value 为 `null` 陷阱**：`Collectors.toMap(...)` 的标准重载要求值映射函数返回非空。若业务允许空值，使用支持空值的 `Map`，同时执行已约定的重复键策略：重复键非法时用顺序循环，先用 `containsKey` 检查再 `put`（旧值为 `null` 也能检出）；仅当约定按输入顺序保留末值时，才可在有序流上使用 `stream.collect(LinkedHashMap::new, (m, e) -> m.put(e.key(), e.val()), Map::putAll)`。

3. **[COL-03]【强制】** `[全版本]` **严禁在 `foreach` 循环里直接对集合调用 `remove` / `add`**：多数情况下会抛出 `ConcurrentModificationException`；**而在 `ArrayList` 中删除倒数第二个元素时实测不会抛异常，但会导致最后一个元素被静默跳过漏处理**（比崩溃更隐蔽危险）！按条件删除元素必须使用 `collection.removeIf(predicate)` 或显式 `Iterator.remove()`。

4. **[COL-04]【强制】** `[全版本]` **警惕集合视图与数组转换三大陷阱**：
   1. **`Arrays.asList()` 陷阱**：返回与原数组共享存储的定长视图，`set` 可替换元素并写回数组。改变长度的操作（如 `add` 或删除已有元素）会抛 `UnsupportedOperationException`，`remove(Object)` 未找到目标时则可能返回 `false`；不可变列表在 `[JDK 21+]` 用 `List.of(...)`，可变列表在 `[JDK 21+]` 用 `new ArrayList<>(List.of(...))`、在 `[JDK 8]` 用 `new ArrayList<>(Arrays.asList(...))`；
   2. **`List.subList()` 陷阱**：返回原 `List` 的视图而非独立拷贝！严禁将 `subList` 强转为 `ArrayList` 或直接用于 RPC / 缓存序列化；大集合切片后长期持有 `subList` 会阻碍原大集合 GC 引发 OOM；需要独立子集时必须写为 `new ArrayList<>(list.subList(from, to))`；
   3. **集合转数组铁律**：`[JDK 21+]` 首选构造器引用 `collection.toArray(String[]::new)`，`[JDK 8]` 使用 `collection.toArray(new String[0])`，严禁调用无参 `toArray()` 强转。

5. **[COL-05]【强制】** `[版本分级]` 已知集合预期元素规模 `expectedSize` 时，预分配 `HashMap` / `HashSet` 容量的规范如下：
   * **`[JDK 8]`**：使用 `new HashMap<>((int) (expectedSize / 0.75F + 1.0F))` 或工程已引入的 Guava `Maps.newHashMapWithExpectedSize(expectedSize)`。
   * **`[JDK 21+]`**：**严禁手算 `0.75` 负载因子公式**，统一使用标准库静态工厂 **`HashMap.newHashMap(expectedSize)`**、**`LinkedHashMap.newLinkedHashMap(expectedSize)`**、**`HashSet.newHashSet(expectedSize)`**（JDK 19 引入）。

6. **[COL-06]【强制】** `[JDK 21+]` 严格区分各类不可变/不可修改集合的 `null` 契约、包含探测与泛型边界：
   * `List.of` / `Set.of` / `Map.of` / `copyOf`：**完全拒绝 `null` 元素、Key 或 Value**；且**对其调用 `contains(null)` 或 `containsKey(null)` 同样直接抛出 `NullPointerException`**（待查实参可能为 `null` 时必须前置判空）！
   * `stream.toList()`（Sonar `java:S6204`）：只读结果收集优先使用 `stream.toList()` 替代 `Collectors.toList()`；注意三点边界：① 返回不可修改列表，后续若需原地 `sort` / `add` 必须改用 `Collectors.toCollection(ArrayList::new)`；② 允许含 `null` 元素；③ 返回不变泛型 `List<T>`（若方法签名返回父类型 `List<CharSequence>`，需写 `Stream.<CharSequence>of("paid").toList()`）。

7. **[COL-07]【推荐】** `[JDK 21+]` 读取非空有序集合（`List`、`Deque`、`LinkedHashSet`、`SortedSet`）的首尾元素或逆序遍历时，优先使用 **`SequencedCollection` 接口方法（JEP 431）**：`getFirst()`、`getLast()`、`reversed()`（倒序遍历对应 Sonar `java:S6876`、`java:S6877`），避免手写易越界的 `list.get(list.size() - 1)` 或仅为只读倒序迭代而复制反转整个集合（注：空集合调 `getFirst/getLast` 会抛 `NoSuchElementException`；`reversed()` 返回逆序视图。若实现允许修改视图，修改会写回底层集合；底层集合的后续修改是否对视图可见，由实现决定）。

8. **[COL-08]【推荐】** `[JDK 25]` 在 `Stream` 管道中执行按固定批次切片（Chunking）、滑动窗口或带状态的中间折叠扫描时，统一使用标准库 **`Stream.gather(Gatherers.*)`（JEP 485）**，严禁在 `Stream.forEach` 中并发或带副作用地修改外部集合；自定义顺序聚集器优先使用 `Gatherer.ofSequential(...)`（Sonar `java:S7481`）。
   * **正例（`[JDK 25]`）**：
     ```java
     skuIds.stream().gather(Gatherers.windowFixed(200)).forEach(batch -> inventoryRpcClient.batchSync(batch));
     ```

9. **[COL-09]【强制】** `[全版本]` **在线 Web / RPC 请求处理链路中严禁使用 `collection.parallelStream()`**：其默认共享整个 JVM 唯一的 `ForkJoinPool.commonPool()`，一旦混入阻塞 I/O 或慢逻辑将直接阻塞同进程全部默认并行任务，且会导致请求安全上下文与 MDC 丢失。

### 1.9 并发处理与上下文传递

1. **[CON-01]【强制】** `[版本分级]` 线程与执行器创建双轨铁律：
   * **平台线程池（`[全版本]`）**：**严禁使用 `Executors` 创建 `FixedThreadPool`、`SingleThreadExecutor`（无界队列 `Integer.MAX_VALUE`）、`CachedThreadPool`（最大线程数 `Integer.MAX_VALUE`）或 `ScheduledThreadPool`（底层 `DelayedWorkQueue` 无界堆积导致 OOM）**；必须通过 `ThreadPoolExecutor`（或 Spring `ThreadPoolTaskExecutor`）显式指定核心/最大线程数、有界队列、明确拒绝策略及带业务域前缀的 `ThreadFactory`。
   * **虚拟线程执行器（`[JDK 21+]`）**：I/O 密集型高并发场景推荐使用 `Executors.newVirtualThreadPerTaskExecutor()`，或通过 `Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("order-vt-", 0).factory())` 创建带前缀的虚拟线程执行器（参考 Sonar `java:S6881`）。本条对 `Executors` 的受控白名单仅包括这两个方法。虚拟线程严守<strong>“三禁一限”</strong>：
     1. **严禁池化复用虚拟线程**（虚拟线程是一次性轻量任务载体，用完即弃）；
     2. **严禁用于纯 CPU 密集型长计算**（加解密、音视频转码、内存大排序仍使用定长平台线程池，防占满 Carrier 载体线程）；
     3. **严禁调用 `setDaemon(false)`、`setPriority()` 或依赖 `getThreadGroup()`**（恒为守护线程且固定 `NORM_PRIORITY`，调 `setDaemon(false)` 直接抛 `IllegalArgumentException`，Sonar `java:S6901`）；
     4. **限制下游并发度必须使用 `Semaphore` 信号量或连接池闸门**，而非塞回固定大小线程池。

2. **[CON-02]【强制】** `[版本分级]` 虚拟线程载体钉死（Carrier Thread Pinning）与锁等待链防护：
   * **`[JDK 21]`**：在虚拟线程可达的整条调用链上，**严禁在 `synchronized` 方法或代码块内执行任何阻塞 I/O 或调用 `Object.wait()`**（Sonar `java:S6906`），优先将外部 I/O 移出临界区，确需持锁等待时替换为 `ReentrantLock`；线上排查钉死使用 JFR 事件 `jdk.VirtualThreadPinned`，并确保 JDBC 驱动升级至无监视器钉死版本。
   * **`[JDK 25]`**：JVM 已解除 `synchronized` 监视器的常规载体钉死（JEP 491），无外层死锁风险的短内存临界区可正常使用 `synchronized`；但 **JNI `native` / FFM 外部函数回调 Java 阻塞及类静态初始化 `<clinit>` 等待仍会占用载体线程**，且替换锁类型不能消除锁顺序反转或连接池耗尽死锁，仍须最小化持锁范围。

3. **[CON-03]【强制】** `[全版本]` 使用显式锁 `Lock`（如 `ReentrantLock`）时，**`lock.lock()` 必须紧邻写在 `try` 块外部正上方，且 `lock()` 与 `try` 之间严禁插入任何可能抛异常的语句**；必须在 `finally` 第一行执行 `lock.unlock()`（`tryLock` 仅在返回 `true` 分支内进入 `try-finally` 解锁）。进程内多把锁并发加锁必须严格遵循全局一致的锁顺序（如按主键 ID 升序），避免锁顺序反转死锁。
   * **正例**：
     ```java
     balanceLock.lock();
     try {
         deductAccountBalance(accountId, amount);
     } finally {
         balanceLock.unlock();
     }
     ```

4. **[CON-04]【强制】** `[版本分级]` 认证安全上下文传递、防篡改与防泄漏规范：
   * **`[JDK 8]` / `[JDK 21]`**：`ThreadLocal` 必须声明为 `private static final`，由可信认证拦截器绑定并在 `finally` 块中调用 **`remove()`** 清理（存在嵌套绑定时恢复外层值）；开启虚拟线程的 `[JDK 21+]` 服务中**严禁使用 `ThreadLocal` 缓存大对象或充当对象池**。
   * **`[JDK 25]`**：单向透传的不可变请求上下文（认证主体 `VerifiedPrincipal`、租户 `TenantId`、`TraceId`）**优先采用 `ScopedValue`（JEP 506）替代 `ThreadLocal`**，并严守四条红线：
     1. **私有化身份绑定键与绑定入口**：承载认证身份的 `ScopedValue` 实例**必须声明为可信认证包内部的 `private static final`**，且**封装 `where(...).run/call` 的绑定入口方法同样严禁设为 `public`**（仅对同包可信认证 Filter/Interceptor 包级可见），向外部业务包仅暴露 `public` 只读获取方法（如 `requirePrincipal()`），彻底阻断业务代码在局部作用域伪造重绑身份！
     2. **严禁丢弃载体与严禁 `orElse(null)`**：`ScopedValue.where(KEY, val)` 返回不可变载体，必须调用 `.run(...)` 或 `.call(...)` 才生效（防丢弃对应 Sonar `java:S8432`），严禁调用已移除的预览旧方法 `runWhere` / `callWhere`；**JDK 25 正式版的 `ScopedValue.orElse(...)` 严禁传入 `null`（无论是否已绑定，传 `null` 实测 100% 立即抛出 `NullPointerException`！）**——必选身份用 `KEY.orElseThrow(...)`，可选上下文用 `KEY.isBound()` 或传入非空哨兵对象（如 `Principal.ANONYMOUS`），且严禁将 `null` 绑入 `ScopedValue`；
     3. **受检异常精细处理**：无返回值且无受检异常用 `.run(Runnable)`；单受检异常或有返回值用 `.call(CallableOp<R, X>)`；若内部同时抛出多个互不继承的受检异常（如 Jakarta `FilterChain.doFilter` 抛 `IOException` 与 `ServletException`），`X` 会被推导为 `Exception`，须在可信入口捕获并按原方法签名精准还原重抛；
     4. **跨线程池受控委托**：`ScopedValue` 不会随 `CompletableFuture` 或普通 `ExecutorService` 自动跨线程传播，确需异步委托时由可信调度包装器在父线程读取已验证主体并在工作线程入口受控重绑。
   * **正例（`[JDK 25]`，位于可信认证包 `com.lingxiao.security.auth` 内的 `AuthenticationContext.java`）**：
     ```java
     package com.lingxiao.security.auth;

     import jakarta.servlet.FilterChain;
     import jakarta.servlet.ServletException;
     import jakarta.servlet.ServletRequest;
     import jakarta.servlet.ServletResponse;
     import java.io.IOException;
     import java.util.Objects;

     /** 请求认证安全上下文（对外仅暴露只读访问，身份绑定入口包级私有）。 */
     public final class AuthenticationContext {
         private static final ScopedValue<UserPrincipal> PRINCIPAL = ScopedValue.newInstance();

         private AuthenticationContext() {}

         public static UserPrincipal requirePrincipal() {
             return PRINCIPAL.orElseThrow(() -> new IllegalStateException("No authenticated principal bound"));
         }

         public static UserPrincipal currentOrAnonymous() {
             return PRINCIPAL.orElse(UserPrincipal.ANONYMOUS); // 严禁传 null！
         }

         // 包级私有（非 public）：仅允许同包可信认证适配器/调度器调用，业务包不可见
         static <R, X extends Throwable> R callWithPrincipal(
                 UserPrincipal verifiedPrincipal, ScopedValue.CallableOp<R, X> op) throws X {
             Objects.requireNonNull(verifiedPrincipal, "verifiedPrincipal must not be null");
             return ScopedValue.where(PRINCIPAL, verifiedPrincipal).call(op);
         }

         static void doFilterWithPrincipal(
                 UserPrincipal verifiedPrincipal, ServletRequest req, ServletResponse resp, FilterChain chain)
                 throws IOException, ServletException {
             Objects.requireNonNull(verifiedPrincipal, "verifiedPrincipal must not be null");
             try {
                 ScopedValue.where(PRINCIPAL, verifiedPrincipal).call(() -> {
                     chain.doFilter(req, resp);
                     return null;
                 });
             } catch (IOException | ServletException | RuntimeException ex) {
                 throw ex;
             } catch (Exception ex) {
                 throw new ServletException(ex);
             }
         }
     }
     ```

5. **[CON-05]【强制】** `[全版本]` **`CompletableFuture` 异步编排四条铁律**：
   1. 所有 `*Async` 方法**必须显式传入业务自定义 `Executor`**，严禁缺省共用 `ForkJoinPool.commonPool()`；
   2. 每条异步链必须设超时上限：`[JDK 21+]` 用 `orTimeout` / `completeOnTimeout`，`[JDK 8]` 用 `get(timeout, unit)`；**注意 `orTimeout` 仅使外层 Future 异常完成，不会中断或停止底层正在阻塞的任务**——底层网络调用仍必须按 `[RES-03]` 独立配置连接与读取超时，且对可能已生效的远程写操作严禁因等待超时就盲目换新流水号二次扣款；
   3. 未配置超时的 Future 严禁裸调 `get()` / `join()`；
   4. 每条异步链必须通过 `exceptionally` / `handle` / `whenComplete` 显式收口异常，`join()` 捕获的 `CompletionException` 须解包 `getCause()` 转译。

6. **[CON-06]【推荐】** `[全版本]` 高并发写多读少的**近似指标统计**（如监控计数、QPS 采样）优先使用 `LongAdder` 替代 `AtomicLong`；但**注意 `LongAdder.sum()` 不是原子快照，严禁将其用于余额扣减、库存防超卖或硬配额准入裁决**（硬额度控制必须使用 CAS、`Semaphore` 或数据库条件更新）。

7. **[CON-07]【强制】** `[全版本]` **生产编译、测试及线上运行环境严禁添加 `--enable-preview` 开启任何预览特性，同时严禁依赖或启用 `--add-modules jdk.incubator.*` 孵化模块**（如已撤回的 `STR."..."` 字符串模板，以及 JDK 25 中仍处预览态的 `StructuredTaskScope` JEP 505、`StableValue` JEP 502、基本类型模式匹配 JEP 507 均严禁带入生产主干）。

8. **[CON-08]【强制】** `[全版本]` **分布式锁类型、持有连接与数据库事务顺序必须按实际实现区分**：
   * **Redis 锁**：对需要包住本地事务的 Redis/Redisson 锁，先在事务外使用带等待上限的 `tryLock(waitTime, unit)`，再开启本地事务，提交或回滚完成后在 `finally` 中释放。锁值必须包含唯一 owner/token，释放与续租都要原子校验 owner/token。禁止裸调 `DEL`，也不能把一次 `isHeldByCurrentThread()` 检查当成后续释放的安全保证。TTL、续租失败和进程失联都必须有明确处理，涉及外部副作用时按需要携带 fencing token。
   * **外部租约锁**：把租约过期视为执行权丢失。续租、业务写入和外部副作用必须核对当前租约代次或 fencing token，过期执行者必须被目标端拒写；不能只依赖“解锁”或进程退出。租约锁包住本地事务时仍遵循“事务完成后释放/失权后拒写”的顺序，未知结果按 `[TXN-06]` 核验。
   * **PostgreSQL advisory lock**：不得套用 Redis 的 token、TTL 或 `unlock()` 语义。transaction-level advisory lock（`pg_advisory_xact_lock` / `pg_try_advisory_xact_lock`）必须在同一数据库事务内获取，与业务写入共用同一物理连接，事务提交或回滚时自动释放。单独的自动提交语句无法保护下一条写入。`pg_try_advisory_xact_lock` 返回 `false` 时禁止进入受保护的写入路径。session-level advisory lock（`pg_advisory_lock` / `pg_try_advisory_lock`）绑定数据库会话，回滚不会释放。每次成功获取都须在同一物理连接上配对解锁后才能归池，关闭池化连接句柄不等于会话结束。数据库会话结束时 PostgreSQL 才会自动释放剩余会话锁。若需要锁住整个事务，优先使用 transaction-level 形式，不要写成“事务外获取、提交后再释放”的 Redis 顺序。
   * 对任何锁实现，锁只用于削峰或协调，最终正确性仍必须由 `[SQL-02]` 唯一索引、`[TXN-04]` 条件更新和必要的执行权校验（`[CON-11]`）兜底。解锁或租约续期异常不得覆盖原业务异常或掩盖已经提交的结果，必须保留日志、指标或告警。
   * **Redis/外部租约的默认样例路径**：非事务入口先显式断言当前没有活跃事务，再用限时 `tryLock` 获取锁，使用 `TransactionTemplate` 包裹纯数据库事务体。模板返回后，提交或回滚已经完成，再在 `finally` 中原子校验持有者并解锁。未成功加锁不得进入事务，也不得执行解锁；等待被中断时恢复中断标志并退出。
   * **有条件的声明式选项**：项目已有清晰的声明式事务服务边界时，可由非事务入口加 Redis/外部租约锁后调用另一个 Bean 的 `@Transactional` 方法，代理返回后解锁。入口无活跃事务、不存在同类自调用且传播行为已核对时才可使用。PostgreSQL transaction-level advisory lock 则按数据库事务边界获取，不适用该声明式选项。

   **Redis 或外部租约锁包住本地事务的样例（伪代码）**：

   ```java
   assertNoActiveTransaction();
   boolean locked = lock.tryLock(200, MILLISECONDS);
   if (!locked) {
       return busy();
   }
   try {
       return transactionTemplate.execute(status -> repository.redeemWithConditions(command));
   } finally {
       lock.unlockIfOwned();
   }
   ```

   需要用 Redis 或外部租约锁包住事务时，在 `@Transactional` 方法体内加锁并在 `finally` 解锁属于反例，因为解锁发生在代理提交之前。该样例仍须由项目测试覆盖外层事务快速失败、提交后解锁和解锁异常不覆盖业务结果。

9. **[CON-09]【强制】** `[全版本]` **`ConcurrentHashMap.computeIfAbsent` / `compute` / `merge` 铁律**：计算期间可能阻塞其他更新，函数体必须**保持轻量、严禁执行远程 RPC / DB 阻塞 I/O**，且**严禁在映射函数内修改同一个 `ConcurrentHashMap`**。递归更新可能无法完成，部分实现可检测到并抛出 `IllegalStateException`。不得依赖运行时检测。带远程加载的本地缓存统一使用工程已引入的 Caffeine `LoadingCache`，或采用“锁外预加载 + `putIfAbsent`”。

10. **[CON-10]【强制】** `[全版本]` **定时调度与线程池任务的异常兜底及 MDC 透传**：
    1. `ScheduledExecutorService.scheduleAtFixedRate` / `scheduleWithFixedDelay` 的某次执行若以异常结束，该任务的后续执行会被抑制。必须保留并监控 `ScheduledFuture`。异常完成时，`get` 抛出携带原始原因的 `ExecutionException`，与显式取消不同。仅在确认本轮可安全跳过时，才在任务最外层捕获相应异常、记录完整异常并正常返回。其他运行时异常记录后原样重抛。`Error` 单独 `catch (Error error)`，记录后 `throw error`，严禁统一捕获 `Throwable`。可运行示例见 `examples` 中的 `PeriodicTask`。
    2. 向线程池提交“触发即忘”任务应使用 `execute()` 或在任务内显式捕获记录异常，严禁调用 `submit()` 后丢弃返回的 `Future` 导致异常被彻底静默吞没；
    3. Spring `ThreadPoolTaskExecutor` 使用 `TaskDecorator` 透传日志上下文。提交任务时捕获允许传播的 MDC 字段（如 `traceId`）；执行前用 `MDC.getCopyOfContextMap()` 保存当前线程的原快照，在 `try` 内安装提交方快照（无值则 `MDC.clear()`）并执行任务，在 `finally` 中恢复原快照（原快照为 `null` 则 `clear()`，否则 `setContextMap(...)`）。这也适用于 `CallerRunsPolicy` 在提交线程执行任务的情况。

11. **[CON-11]【强制】** `[全版本]` **持久化任务的执行权与失权保护**。多实例消费、超时接管、失败重试或转移执行权时，必须能区分任务、当前领取者与本次领取。每次领取须原子判断是否可领取，并在成功时切换到新的执行代次或等效的唯一凭证。同一实例重新领取也要换代，业务幂等键保持不变。
    1. 续租、保存检查点、写业务结果、处理失败、登记补偿、更新审计汇总和最终确认时，均须核实执行权。数据库写入须在各自短事务内以条件更新或加锁复核将裁决和写入绑定，校验任务、领取者、代次、可执行状态及适用的租约期限。租约以权威时间为准，明确裁决时点。仅在开始时读一次、先查后无条件写或只在最后确认时检查均不合格。
    2. 裁决失败时停止推进，回滚本次事务中依赖该执行权的变更，严禁旧执行者续租、覆盖进度或结果、改写新一代审计或终态。例如，同一工作节点第 3 代已接管，第 2 代恢复后即使节点名相同也不能把已修复数从 2 改为 1。跨库或外部操作须由目标端拒绝过期写入，或以幂等、隔离写入和受保护的发布步骤保持不变量，按 `[TXN-06]` 核验已发生的副作用。
    3. 要求自动恢复时，重启与到期后均须有可重复触发的恢复入口，例如定期扫描未完成且可接管的任务。启动时扫描一次可能遇到尚未到期的租约，不能依赖人工请求再次触发。

### 1.10 控制语句、正则与信任边界防御

1. **[CTL-01]【强制】** `[全版本]` 在 `if` / `else` / `for` / `while` / `do` 语句中**必须始终使用大括号 `{}`**，单行执行体也严禁省略；方法控制流嵌套深度**不得超过 3 层**（Sonar `java:S134`），认知复杂度**不得超过 15**（Sonar `java:S3776`）。超过阈值时采用**卫语句（Guard Clauses）早返回**或按独立业务职责拆分子方法（禁止仅为刷低分数提炼无业务语义的一行转发方法）。

2. **[CTL-02]【推荐】** `[JDK 21+]` 多分支枚举映射、常量分发或密封类型路由，优先使用**箭头语法 `switch ->` 表达式或语句**及逗号合并多标签语法，替代传统易漏写 `break` 穿透的冒号 `switch :` 及冗长 `if-else` 链。Sonar 分别提示适合改为 `switch` 的 `if` 链（`java:S6880`）、可合并的冒号标签（`java:S6208`）及缺少终止的分支（`java:S128`）；箭头语法偏好由评审确认。类型模式可用 `when` 进一步限定匹配条件。
   * **`case null` 契约一致性**：在 `@NullMarked` 非空包内参数默认非空，无需冗余写 `case null`；仅当入参确实允许为空（标注 `@Nullable`）且需映射为默认分支时使用 `case null -> DEFAULT_VAL`，严禁出现“签名标 `@Nullable` 却在 `case null` 中抛 `IllegalArgumentException`”的自相矛盾写法。
   * **正例（100% 兼容 `[JDK 21+]`）**：
     ```java
     /** 按渠道及年度交易额选择费率。 */
     public final class FeeCalculator {
         private static final BigDecimal VIP_VOLUME_THRESHOLD = new BigDecimal("1000000");
         private static final BigDecimal VIP_TOP_RATE = new BigDecimal("0.001");
         private static final BigDecimal VIP_BASE_RATE = new BigDecimal("0.003");
         private static final BigDecimal STANDARD_RATE = new BigDecimal("0.006");

         /** 计费支持普通渠道和按交易额分档的 VIP 渠道。 */
         public sealed interface FeeChannel permits VipChannel, StandardChannel {}

         /** VIP 渠道以年度交易额确定费率档位。 */
         public record VipChannel(BigDecimal annualVolume) implements FeeChannel {
             public VipChannel {
                 Objects.requireNonNull(annualVolume, "annualVolume must not be null");
             }
         }

         /** 普通渠道使用固定标准费率。 */
         public record StandardChannel() implements FeeChannel {}

         /** VIP 年度交易额达到阈值即采用高交易额档费率。 */
         public BigDecimal resolveFeeRate(FeeChannel channel) {
             Objects.requireNonNull(channel, "channel must not be null");
             return switch (channel) {
                 case VipChannel(var volume) when volume.compareTo(VIP_VOLUME_THRESHOLD) >= 0 -> VIP_TOP_RATE;
                 case VipChannel vip -> VIP_BASE_RATE; // [JDK 25] 可写为 case VipChannel _ ->
                 case StandardChannel() -> STANDARD_RATE;
             };
         }
     }
     ```

3. **[CTL-03]【强制】** `[全版本]` **正则表达式预编译与防 ReDoS 红线**：
   * 高频方法或循环体内严禁直接调用 `String.matches/replaceAll/split` 反复编译复杂正则，必须预编译为 `private static final Pattern` 常量；
   * 严禁编写含嵌套量词的高危回溯正则（如 `(a+)+`、`([a-zA-Z]+)*`，Sonar `java:S5852`），匹配前必须先校验输入字符串长度上限（**超长直接报错拒绝，严禁静默截断后再继续做安全校验或验签！**）。

4. **[CTL-04]【强制】** `[全版本]`（信任边界一次性校验原则）在系统外部信任边界入口（HTTP Controller、RPC Facade、MQ 消费者、Webhook 回调、外部文件导入）**必须一次性完成严格输入校验**：
   * 必填非空、字符串最大长度（超限直接拒绝）、数值合法区间、枚举合法性。仅对协议允许的展示或搜索词去除首尾空白。若协议按 `Character.isWhitespace(int)` 定义空白，`[JDK 21+]` 可用 `String.strip()`，`[JDK 8]` 按同一规则处理首尾码点。**严禁静默截断或修改口令、签名原文、外部幂等号或金额文本**；
   * **批量操作集合单次硬上限（常规写接口 ≤ `200` 条，读接口 ≤ `500` 条）**，防大报文打穿内存与数据库锁；
   * 入口集合限额只约束一次请求。后台候选集、参数展开及结果存储另按 `[TXN-07]` 限制。
   * 数据越过信任边界转化为完成自校验的不可变领域对象（配合 `@NullMarked`）后，**内部领域核心层严禁再层层套写防御式判空代码**。

### 1.11 注释与文档规约

1. **[CMT-01]【强制】** `[全版本]` 公开类、领域服务接口、`record` 契约、核心算法方法及二方包公开 API 必须编写规范 Javadoc 文档注释，严禁使用普通单行注释 `//` 充当 API 文档（`[JDK 25]` 的 `///` Markdown 文档注释除外）；**每个枚举常量必须用注释说明业务含义**。状态机枚举还须说明终态或允许的后续状态。

2. **[CMT-02]【推荐】** `[JDK 25]` 在纯 `[JDK 25]` 工程中，优先采用 **Markdown 文档注释 `///`（JEP 467，JDK 23 正式引入）** 替代传统 `/** ... */`，直接使用原生 Markdown 反引号、列表与链接，免除繁琐易错的 `<p>`、`{@code}` 与 `&lt;` / `&gt;` HTML 实体转义。
   * **正例（`[JDK 25]`，`OrderPricingPolicy.java`）**：
     ```java
     import java.math.BigDecimal;

     /// 订单实付净额计价策略。
     public interface OrderPricingPolicy {
         /// 计算扣除平台券与店铺满减后的应付净额（跨境税费部分**不参与**优惠抵扣）。
         ///
         /// @param context 计价输入上下文
         /// @return 扣除优惠后的应付净额
         BigDecimal calculatePayableAmount(OrderPricingContext context);
     }
     ```

3. **[CMT-03]【强制】** `[全版本]` **注释只解释“为什么（Why：业务规则背景、特殊边界权衡、外部协议历史坑点）”，严禁逐行复述代码字面“做了什么（What）”**。代码本身可通过语义化方法名/变量名自解释时，优先优化命名而非堆砌 `// 1. 校验参数`、`// 2. 查询数据库` 等废话步骤注释。

4. **[CMT-04]【强制】** `[全版本]` **严禁将废弃代码大段注释掉留在源码中（Sonar `java:S125`）**——无用代码直接删除，历史记录由 Git 追溯；短期确需保留的待办项统一采用标准格式 `// TODO(责任人, yyyy-MM-dd): 待办原因与清理条件`。
