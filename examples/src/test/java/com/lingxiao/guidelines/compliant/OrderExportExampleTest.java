package com.lingxiao.guidelines.compliant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OrderExportExampleTest {

    private static final Instant DEADLINE = Instant.parse("2026-03-01T00:00:00Z");

    @Test
    void shouldExportChargesAndReversalsAndSkipZeroAtAnyScale() {
        OrderExportExample preview = new OrderExportExample(Clock.fixed(DEADLINE.minusNanos(1), ZoneOffset.UTC));
        Map<Long, BigDecimal> amounts = Map.of(
                101L, new BigDecimal("12.30"),
                102L, new BigDecimal("-0.07"),
                103L, BigDecimal.ZERO,
                104L, new BigDecimal("0.00"));

        Map<Long, String> rows = preview.previewNetAmounts(amounts, DEADLINE);

        assertEquals(Map.of(101L, "12.30", 102L, "-0.07"), rows);
        assertThrows(UnsupportedOperationException.class, () -> rows.put(101L, "0.00"));
    }

    @Test
    void shouldClosePreviewAtTheDeadlineAndKeepItClosedAfterwards() {
        Map<Long, BigDecimal> amounts = Map.of(101L, BigDecimal.TEN);
        OrderExportExample atDeadline = new OrderExportExample(Clock.fixed(DEADLINE, ZoneOffset.UTC));
        OrderExportExample afterDeadline = new OrderExportExample(Clock.fixed(DEADLINE.plusNanos(1), ZoneOffset.UTC));

        Map<Long, String> rowsAtDeadline = atDeadline.previewNetAmounts(amounts, DEADLINE);

        assertEquals(Map.of(), rowsAtDeadline);
        assertThrows(UnsupportedOperationException.class, () -> rowsAtDeadline.put(101L, "10.00"));
        assertEquals(Map.of(), afterDeadline.previewNetAmounts(amounts, DEADLINE));
    }
}
