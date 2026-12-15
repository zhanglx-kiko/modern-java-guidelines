package com.lingxiao.guidelines.compliant;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * 订单金额示例。按明细可抵扣上限分摊优惠，判断优惠券的展示期限，并将应付金额格式化为协议文本。
 *
 * <p>示例项目使用 {@code Lingxiao Examples JDK21} 检查方案。
 * 对应手册中的 {@code [NUM-02]}、{@code [NUM-07]}、{@code [TIM-06]}、{@code [COL-05]} 和 {@code [RES-04]}。
 */
public final class OrderMoneyAllocator {

    private final Clock clock;

    public OrderMoneyAllocator(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    /**
     * 按各行可抵扣上限的比例分摊优惠。剩余的最小货币单位依次分给余数最大的行，余数相同则优先分给靠前的行 [NUM-07]。
     *
     * @param total 待分摊优惠总额
     * @param lineCaps 按订单明细顺序排列的可抵扣上限
     * @param scale 金额的小数位数，例如以人民币元为单位、精确到分时取 2
     * @return 与明细顺序一致的只读列表，各行分摊额之和等于优惠总额，且每行均在可抵扣上限内
     */
    public List<BigDecimal> allocateDiscount(BigDecimal total, List<BigDecimal> lineCaps, int scale) {
        if (scale < 0 || total.signum() < 0) {
            throw new IllegalArgumentException("scale and total must be non-negative");
        }
        BigDecimal normalizedTotal = total.setScale(scale, RoundingMode.UNNECESSARY);
        List<BigDecimal> caps = validateAndNormalizeCaps(lineCaps, scale);
        BigDecimal capSum = caps.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (caps.isEmpty() || normalizedTotal.compareTo(capSum) > 0) {
            throw new IllegalArgumentException("nonempty line caps must cover the total");
        }
        if (normalizedTotal.signum() == 0) {
            return Collections.nCopies(caps.size(), normalizedTotal);
        }
        return distributeByLargestRemainder(normalizedTotal, caps, capSum, scale);
    }

    /** 使用注入的时钟判断优惠券是否已到展示截止时刻 [TIM-06]。核销时应以数据库中的时间条件为准 [TXN-04]。 */
    public boolean isExpiredForPreview(Instant validUntil) {
        Objects.requireNonNull(validUntil, "validUntil must not be null");
        // EXPECT_OK: [TIM-06] 无此项诊断。Instant.now(clock) 使用构造器注入的时钟。
        return !Instant.now(clock).isBefore(validUntil);
    }

    /** 按订单编号返回带 CNY 前缀的应付金额文本，格式与系统默认区域设置无关 [NUM-02][COL-05][RES-04]。 */
    public Map<Long, String> formatPayableAmounts(Map<Long, BigDecimal> amountByOrderId) {
        if (amountByOrderId.isEmpty()) {
            return Map.of();
        }
        // EXPECT_OK: [COL-05] 无此项诊断。HashMap.newHashMap 按预计写入的订单数预留容量。
        Map<Long, String> formatted = HashMap.newHashMap(amountByOrderId.size());
        for (Map.Entry<Long, BigDecimal> entry : amountByOrderId.entrySet()) {
            // EXPECT_OK: [NUM-02] 无此项诊断。toPlainString() 以普通十进制形式输出金额，即使金额带有指数也会展开。
            var amountText = entry.getValue().toPlainString();
            // EXPECT_OK: [RES-04] 无此项诊断。String.format 显式指定 Locale.ROOT，以固定格式生成协议文本。
            formatted.put(entry.getKey(), String.format(Locale.ROOT, "CNY %s", amountText));
        }
        return Collections.unmodifiableMap(formatted);
    }

    private List<BigDecimal> validateAndNormalizeCaps(List<BigDecimal> lineCaps, int scale) {
        List<BigDecimal> caps = new ArrayList<>(lineCaps.size());
        for (BigDecimal lineCap : lineCaps) {
            Objects.requireNonNull(lineCap, "line cap must not be null");
            if (lineCap.signum() < 0) {
                throw new IllegalArgumentException("line cap must be non-negative");
            }
            caps.add(lineCap.setScale(scale, RoundingMode.UNNECESSARY));
        }
        return caps;
    }

    private List<BigDecimal> distributeByLargestRemainder(
            BigDecimal normalizedTotal, List<BigDecimal> caps, BigDecimal capSum, int scale) {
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
        var remainingUnits =
                normalizedTotal.subtract(allocated).movePointRight(scale).intValueExact();
        BigDecimal unit = BigDecimal.ONE.movePointLeft(scale);
        for (int line : remainderOrder.subList(0, remainingUnits)) {
            shares.set(line, shares.get(line).add(unit));
        }
        return Collections.unmodifiableList(shares);
    }
}
