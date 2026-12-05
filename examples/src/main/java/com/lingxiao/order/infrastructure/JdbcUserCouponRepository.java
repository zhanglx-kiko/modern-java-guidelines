package com.lingxiao.order.infrastructure;

import com.lingxiao.order.domain.CouponQuote;
import com.lingxiao.order.domain.UserCouponRepository;
import java.util.Objects;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * 基于数据库权威时间与乐观锁版本的优惠券仓储实现 [TXN-04][TIM-06]。
 */
@Repository
public class JdbcUserCouponRepository implements UserCouponRepository {

    private static final String REDEEM_IF_UNUSED_AND_UNEXPIRED_SQL = """
            UPDATE t_user_coupon
            SET coupon_status = 'USED',
                order_id = :orderId,
                version = version + 1,
                gmt_modified = CURRENT_TIMESTAMP(3)
            WHERE tenant_id = :tenantId
              AND buyer_id = :buyerId
              AND coupon_code = :couponCode
              AND id = :couponId
              AND version = :couponVersion
              AND delete_token = 0
              AND coupon_status = 'UNUSED'
              AND valid_until > CURRENT_TIMESTAMP(3)
            """;

    private final JdbcClient jdbcClient;

    public JdbcUserCouponRepository(JdbcClient jdbcClient) {
        this.jdbcClient = Objects.requireNonNull(jdbcClient, "jdbcClient must not be null");
    }

    @Override
    public int redeemIfUnusedAndUnexpired(
            Long tenantId, Long buyerId, String couponCode, Long orderId, CouponQuote quote) {
        return jdbcClient
                .sql(REDEEM_IF_UNUSED_AND_UNEXPIRED_SQL)
                .param("orderId", orderId)
                .param("tenantId", tenantId)
                .param("buyerId", buyerId)
                .param("couponCode", couponCode)
                .param("couponId", quote.couponId())
                .param("couponVersion", quote.couponVersion())
                .update();
    }
}
