package com.lingxiao.order.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingxiao.order.adapter.CouponApplyResponse;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** 在隔离的真实 MySQL 库中复验旧表升级，包含升级前已提交的回执。 */
@EnabledIfSystemProperty(named = "lingxiao.test.mysql", matches = "true")
class OrderCouponUpgradeIT extends OrderCouponIntegrationFixture {

    @Test
    void shouldPreserveOriginalReceiptAndSeparateNewKeysAfterUpgrade() throws IOException {
        jdbcClient
                .sql("ALTER TABLE t_user_coupon CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci")
                .update();
        jdbcClient
                .sql("ALTER TABLE t_idempotency_record CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci")
                .update();
        db.seedUnpaidOrder(1025L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5025L, "Promo", 9025L, "25.00");
        ApplyCouponCmd original = new ApplyCouponCmd(1025L, "Promo", "Original");
        CouponApplyResponse receipt = new CouponApplyResponse("00000", "OK", 1025L, "25.00", "75.00");
        assertThat(endpoint.applyCoupon(original)).isEqualTo(receipt);
        assertOriginalReceipt();
        assertThat(db.countIdempotencyRecords("original")).isOne();

        OrderCouponDbSupport.executeSchemaScript(jdbcClient, "/upgrade-order-coupon-identifiers.sql");

        int exactColumns = jdbcClient.sql("""
                        SELECT COUNT(*) FROM information_schema.columns
                        WHERE table_schema = DATABASE() AND collation_name = 'utf8mb4_0900_bin'
                          AND ((table_name = 't_user_coupon' AND column_name = 'coupon_code')
                            OR (table_name = 't_idempotency_record'
                              AND column_name IN ('biz_op', 'idempotency_key', 'coupon_code')))
                        """).query(Integer.class).single();
        assertThat(exactColumns).isEqualTo(4);
        assertThat(db.countIdempotencyRecords("original")).isZero();
        assertThat(endpoint.applyCoupon(original)).isEqualTo(receipt);
        assertThat(db.loadCoupon(5025L).version()).isOne();
        assertThat(db.loadOrder(1025L).version()).isOne();
        db.seedUnpaidOrder(1026L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5026L, "promo", 9026L, "15.00");
        ApplyCouponCmd distinct = new ApplyCouponCmd(1026L, "promo", "original");
        assertThat(endpoint.applyCoupon(distinct).payableAmount()).isEqualTo("85.00");
        assertThat(endpoint.applyCoupon(original)).isEqualTo(receipt);
        assertOriginalReceipt();
        assertThat(db.loadCoupon(5025L).version()).isOne();
        assertThat(db.loadOrder(1025L).version()).isOne();
    }

    private void assertOriginalReceipt() {
        int matches = jdbcClient.sql("""
                        SELECT COUNT(*) FROM t_idempotency_record
                        WHERE tenant_id = 10 AND buyer_id = 2001
                          AND biz_op COLLATE utf8mb4_0900_bin = 'ORDER_APPLY_COUPON'
                          AND idempotency_key COLLATE utf8mb4_0900_bin = 'Original'
                          AND order_id = 1025 AND coupon_code COLLATE utf8mb4_0900_bin = 'Promo'
                          AND record_status = 'COMPLETED' AND outcome_type = 'APPLIED'
                          AND discount_amount = 25.00 AND payable_amount = 75.00 AND error_code IS NULL
                        """).query(Integer.class).single();
        assertThat(matches).isOne();
    }
}
