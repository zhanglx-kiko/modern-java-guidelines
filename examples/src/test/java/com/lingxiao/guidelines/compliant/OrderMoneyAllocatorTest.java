package com.lingxiao.guidelines.compliant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OrderMoneyAllocatorTest {

    private static final int CNY_SCALE = 2;
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final OrderMoneyAllocator allocator = new OrderMoneyAllocator(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void shouldGiveTheLastCentToTheEarlierLineWhenLargestRemaindersTie() {
        List<BigDecimal> caps = List.of(cents(3), cents(4), cents(4), cents(0));

        List<BigDecimal> shares = allocator.allocateDiscount(cents(4), caps, CNY_SCALE);

        assertEquals(List.of(cents(1), cents(2), cents(1), cents(0)), shares);
    }

    @Test
    void shouldRejectTotalsAboveCapacityAndNegativeAmounts() {
        List<BigDecimal> caps = List.of(cents(2));
        BigDecimal overCapacity = cents(3);
        BigDecimal negative = cents(-1);
        List<BigDecimal> negativeCaps = List.of(negative);

        assertThrows(IllegalArgumentException.class, () -> allocator.allocateDiscount(overCapacity, caps, CNY_SCALE));
        assertThrows(IllegalArgumentException.class, () -> allocator.allocateDiscount(negative, caps, CNY_SCALE));
        assertThrows(
                IllegalArgumentException.class,
                () -> allocator.allocateDiscount(BigDecimal.ZERO, negativeCaps, CNY_SCALE));
    }

    @Test
    void shouldRejectFractionalCentsInTheTotalOrALineCap() {
        BigDecimal fraction = new BigDecimal("0.001");
        List<BigDecimal> caps = List.of(BigDecimal.ONE);
        List<BigDecimal> fractionalCaps = List.of(fraction);

        assertThrows(ArithmeticException.class, () -> allocator.allocateDiscount(fraction, caps, CNY_SCALE));
        assertThrows(
                ArithmeticException.class,
                () -> allocator.allocateDiscount(BigDecimal.ZERO, fractionalCaps, CNY_SCALE));
    }

    @Test
    void shouldExpirePreviewAtTheDeadlineAccordingToTheInjectedClock() {
        assertFalse(allocator.isExpiredForPreview(NOW.plusNanos(1)));
        assertTrue(allocator.isExpiredForPreview(NOW));
        assertTrue(allocator.isExpiredForPreview(NOW.minusNanos(1)));
    }

    @Test
    void shouldWritePlainDecimalProtocolAmountsWithTheirOriginalScale() {
        Map<Long, BigDecimal> amounts = Map.of(41L, new BigDecimal("1E+3"), 42L, new BigDecimal("12.30"));

        assertEquals(Map.of(41L, "CNY 1000", 42L, "CNY 12.30"), allocator.formatPayableAmounts(amounts));
    }

    private static BigDecimal cents(long value) {
        return BigDecimal.valueOf(value, CNY_SCALE);
    }
}
