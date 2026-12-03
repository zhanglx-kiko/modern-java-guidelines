package com.lingxiao.guidelines.violations;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * 演示布尔字段命名、数值比较、金额转换和日期时间处理中的常见错误。
 *
 * <p>在 IntelliJ IDEA 中打开 {@code examples} 项目，{@code Lingxiao Examples JDK21} 检查方案会按注释报告错误和警告。
 * {@code SCOPE_WARNING} 表示示例已为本文件启用该检查。使用通用 JDK 8、21 或 25 方案时，请按业务范围启用。
 * {@code QUICK_FIX} 和 {@code NO_QUICK_FIX} 表示当前表达式是否适用所述自动修复。
 */
public class NumericAndTimeViolations {

    private boolean isActive; // EXPECT_ERROR: [NAM-03] 预期错误。布尔字段 isActive 应命名为 active。

    // EXPECT_ERROR: [NUM-01] 预期错误。将 3000l 写成 3000L，以免小写 l 与数字 1 混淆。
    private static final long TIMEOUT_MS = 3000l;

    // EXPECT_ERROR: [TIM-02] 预期错误。YYYY 是按周计算的年份。此处表示日历日期，应将 YYYY 替换为 yyyy。
    private static final DateTimeFormatter BAD_YEAR_FORMATTER = DateTimeFormatter.ofPattern("YYYY-MM-dd HH:mm:ss");

    public String demonstrateNumericViolations(Integer left, Integer right, double rateA, double rateB) {
        // EXPECT_ERROR: [NUM-02] 预期错误。new BigDecimal(0.1) 会保留二进制浮点误差，应从十进制字符串 "0.1" 构造金额。
        BigDecimal price = new BigDecimal(0.1);

        // EXPECT_ERROR: [NUM-02] 预期错误。price.divide(...) 遇到无限循环小数会抛出异常，应指定业务要求的标度和舍入模式。
        BigDecimal share = price.divide(BigDecimal.valueOf(3));

        // EXPECT_ERROR: [NUM-02] 预期错误。price.equals(...) 同时比较数值和标度。仅比较金额时应使用 compareTo(...) == 0。
        boolean samePrice = price.equals(new BigDecimal("0.10"));

        // EXPECT_ERROR: [NUM-02] 预期错误。费率不应使用 double 和 == 比较，应从十进制数据构造 BigDecimal 并使用 compareTo。
        boolean sameRate = rateA == rateB;

        // EXPECT_ERROR: [NUM-03] 预期错误。left == right 比较两个 Integer 的引用。使用 Objects.equals(left, right) 比较值。
        boolean sameCount = left == right;

        Map<Long, String> orderTitles = HashMap.newHashMap(4);
        // EXPECT_ERROR: [NUM-03] 预期错误。get(1001) 使用 Integer 查找 Long 键，应写成 get(1001L)。
        String missingTitle = orderTitles.get(1001);

        // EXPECT_OK + NO_QUICK_FIX: [NUM-02] 无此项诊断。保留 share.toString() 可在重新构造时保留标度，例如 1E+2 的标度为 -2。
        BigDecimal restored = new BigDecimal(share.toString());

        return restored.toPlainString() + "|" + samePrice + sameRate + sameCount + missingTitle + isActive + TIMEOUT_MS;
    }

    public void bindAmount(PreparedStatement statement, BigDecimal amount) throws SQLException {
        // EXPECT_ERROR + QUICK_FIX: [NUM-02] 预期错误。IDEA 提供自动修复，将 JDBC 文本参数的 toString() 改为 toPlainString()。
        statement.setString(1, amount.toString());
    }

    public String demonstrateTimeViolations() {
        // EXPECT_ERROR: [TIM-01] 预期错误。将 SimpleDateFormat 替换为线程安全的 DateTimeFormatter。
        SimpleDateFormat legacyFormat = new SimpleDateFormat("yyyy-MM-dd");

        // EXPECT_ERROR: [TIM-03] 预期错误。ZoneId.systemDefault() 随主机配置而变。应传入业务约定的 ZoneId。
        ZoneId hostZone = ZoneId.systemDefault();

        // SCOPE_WARNING: [TIM-06] 预期警告。将 LocalDateTime.now() 改为 LocalDateTime.now(clock)，传入构造器注入的时钟。
        LocalDateTime nowDateTime = LocalDateTime.now();
        // SCOPE_WARNING: [TIM-06] 预期警告。将 LocalDate.now() 改为 LocalDate.now(clock)，按注入时钟的时区计算日期。
        LocalDate today = LocalDate.now();
        // SCOPE_WARNING: [TIM-06] 预期警告。将 Instant.now() 改为 Instant.now(clock)，使用同一个注入时钟。
        Instant instant = Instant.now();

        // EXPECT_ERROR: [TIM-01] 预期错误。new Date() 再次读取系统时钟，应直接用日期格式器格式化上面读到的业务日期。
        return legacyFormat.format(new Date())
                + "|"
                + BAD_YEAR_FORMATTER.format(nowDateTime)
                + "|"
                + today
                + "|"
                + instant
                + "|"
                + hostZone;
    }
}
