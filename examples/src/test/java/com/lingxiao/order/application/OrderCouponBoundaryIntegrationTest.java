package com.lingxiao.order.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingxiao.order.adapter.CouponApplyResponse;
import com.lingxiao.order.application.OrderCouponDbSupport.PersistedCoupon;
import com.lingxiao.order.application.OrderCouponDbSupport.PersistedIdempotency;
import com.lingxiao.order.application.OrderCouponDbSupport.PersistedOrder;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** §7.3 不叠加优惠、损坏快照回滚、标识符精确匹配及原键重放。 */
class OrderCouponBoundaryIntegrationTest extends OrderCouponIntegrationFixture {

    @Test
    void shouldNotReplayAnotherRawKeyForIdenticalParameters() {
        db.seedUnpaidOrder(1024L, BUYER_ID, "100.00");
        // 券码与两个键都取 64 个 UTF-16 代码单元；每个补充字符占两个代码单元。
        String couponCode = "券".repeat(64);
        String prefix = "\uD83C\uDF81".repeat(30);
        String firstKey = prefix + "ReqA";
        String secondKey = prefix + "reqa";
        db.seedUsableCoupon(5024L, couponCode, 9024L, "10.00");
        ApplyCouponCmd first = new ApplyCouponCmd(1024L, couponCode, firstKey);
        ApplyCouponCmd second = new ApplyCouponCmd(1024L, couponCode, secondKey);
        assertThat(endpoint.applyCoupon(first).code()).isEqualTo("00000");
        assertThat(endpoint.applyCoupon(second).code()).isEqualTo("A7101");
        assertThat(db.loadIdempotency(firstKey).orElseThrow().outcomeType()).isEqualTo("APPLIED");
        assertThat(db.loadIdempotency(secondKey).orElseThrow().outcomeType()).isEqualTo("REJECTED");
        assertThat(endpoint.applyCoupon(first).code()).isEqualTo("00000");
        assertThat(db.loadOrder(1024L).version()).isOne();
    }

    @Test
    void shouldRejectAnExistingDiscountBeforeRedeemingAndReplayTheRejection() {
        db.seedUnpaidOrder(1020L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5020L, "CPN-TEN", 9020L, "10.00");
        jdbcClient
                .sql("UPDATE t_trade_order SET discount_amount = 30.00, payable_amount = 70.00 WHERE id = 1020")
                .update();
        PersistedOrder before = db.loadOrder(1020L);
        PersistedCoupon unused = db.loadCoupon(5020L);
        ApplyCouponCmd cmd = new ApplyCouponCmd(1020L, "CPN-TEN", "idem-existing");

        CouponApplyResponse first = endpoint.applyCoupon(cmd);

        assertThat(first.code()).isEqualTo("A7103");
        assertThat(endpoint.applyCoupon(cmd)).isEqualTo(first);
        assertThat(quoteInvocationCount.get()).isOne();
        assertThat(db.loadOrder(1020L)).isEqualTo(before);
        assertThat(db.loadCoupon(5020L)).isEqualTo(unused);
        PersistedIdempotency receipt = db.loadIdempotency(cmd.idempotencyKey()).orElseThrow();
        assertThat(receipt.recordStatus()).isEqualTo("COMPLETED");
        assertThat(receipt.outcomeType()).isEqualTo("REJECTED");
        assertThat(receipt.errorCode()).isEqualTo("A7103");
    }

    @ParameterizedTest
    @CsvSource({"100.00,30.00,71.00", "100.00,-1.00,101.00", "100.00,101.00,-1.00", "-1.00,0.00,-1.00"})
    void shouldRollBackCorruptPricingAndAllowRetryAfterRepair(
            BigDecimal total, BigDecimal discount, BigDecimal payable) {
        db.seedUnpaidOrder(1021L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5021L, "CPN-REPAIR", 9021L, "10.00");
        jdbcClient.sql("""
                        UPDATE t_trade_order SET total_amount = ?, discount_amount = ?, payable_amount = ?
                        WHERE id = 1021
                        """).params(total, discount, payable).update();
        ApplyCouponCmd cmd = new ApplyCouponCmd(1021L, "CPN-REPAIR", "idem-repair");
        PersistedOrder before = db.loadOrder(1021L);
        PersistedCoupon unused = db.loadCoupon(5021L);

        assertThatThrownBy(() -> endpoint.applyCoupon(cmd))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("order pricing");
        assertThat(db.loadIdempotency(cmd.idempotencyKey())).isEmpty();
        assertThat(db.loadOrder(1021L)).isEqualTo(before);
        assertThat(db.loadCoupon(5021L)).isEqualTo(unused);

        jdbcClient.sql("""
                        UPDATE t_trade_order SET total_amount = 100, discount_amount = 0, payable_amount = 100,
                            version = version + 1 WHERE id = 1021
                        """).update();
        CouponApplyResponse retry = endpoint.applyCoupon(cmd);
        assertThat(retry.code()).isEqualTo("00000");
        assertThat(retry.payableAmount()).isEqualTo("90.00");
        assertThat(db.loadCoupon(5021L).status()).isEqualTo("USED");
        assertThat(db.loadOrder(1021L).payableAmount()).isEqualByComparingTo("90.00");
        assertThat(endpoint.applyCoupon(cmd)).isEqualTo(retry);
    }

    @ParameterizedTest
    @CsvSource({"ReqA,reqa", "café,cafe", "café,cafe\u0301"})
    void shouldKeepDistinctRequestKeysAndCouponCodes(String first, String second) {
        db.seedUnpaidOrder(1022L, BUYER_ID, "100.00");
        db.seedUnpaidOrder(1023L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5022L, first, 9022L, "10.00");
        ApplyCouponCmd unknown = new ApplyCouponCmd(1022L, second, "missing");
        assertThat(endpoint.applyCoupon(unknown).code()).isEqualTo("A7101");
        assertThat(db.loadCoupon(5022L).status()).isEqualTo("UNUSED");

        db.seedUsableCoupon(5023L, second, 9023L, "15.00");
        ApplyCouponCmd cmd1 = new ApplyCouponCmd(1022L, first, first);
        ApplyCouponCmd cmd2 = new ApplyCouponCmd(1023L, second, second);
        CouponApplyResponse applied1 = endpoint.applyCoupon(cmd1);
        CouponApplyResponse applied2 = endpoint.applyCoupon(cmd2);
        assertThat(applied1.code()).isEqualTo("00000");
        assertThat(applied2.code()).isEqualTo("00000");
        assertThat(db.loadCoupon(5022L).orderId()).isEqualTo(1022L);
        assertThat(db.loadCoupon(5023L).orderId()).isEqualTo(1023L);
        assertThat(db.loadIdempotency(first).orElseThrow().payableAmount()).isEqualByComparingTo("90.00");
        assertThat(db.loadIdempotency(second).orElseThrow().payableAmount()).isEqualByComparingTo("85.00");
        assertThat(endpoint.applyCoupon(new ApplyCouponCmd(1022L, second, first))
                        .code())
                .isEqualTo("A7105");
        assertThat(endpoint.applyCoupon(cmd1)).isEqualTo(applied1);
        assertThat(endpoint.applyCoupon(cmd2)).isEqualTo(applied2);
        assertThat(endpoint.applyCoupon(unknown).code()).isEqualTo("A7101");
    }
}
