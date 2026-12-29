package com.lingxiao.order.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CouponApplyResultTest {

    @Test
    void shouldKeepAppliedAmountsAtTwoDecimalPlacesWithoutRounding() {
        CouponApplyResult.Applied applied =
                new CouponApplyResult.Applied(1L, new BigDecimal("1"), new BigDecimal("0.5"));

        assertThat(applied.discountAmount().scale()).isEqualTo(2);
        assertThat(applied.discountAmount()).isEqualByComparingTo("1.00");
        assertThat(applied.payableAmount().scale()).isEqualTo(2);
        assertThat(applied.payableAmount()).isEqualByComparingTo("0.50");
        assertThatThrownBy(() -> new CouponApplyResult.Applied(1L, new BigDecimal("1.001"), new BigDecimal("0.50")))
                .isInstanceOf(ArithmeticException.class);
    }
}
