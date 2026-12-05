package com.lingxiao.order.infrastructure;

import com.lingxiao.order.domain.CouponQuote;
import com.lingxiao.order.domain.CouponQuoteGateway;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 同库优惠券可用报价查询实现 [TXN-01][TIM-01][TIM-06]。
 *
 * <p>校验调用时刻无活跃本地数据库写事务；可用性与最终核销统一以数据库权威时间 {@code CURRENT_TIMESTAMP(3)} 裁决，
 * 注入的应用 {@link Clock} 仅用于记录节点时钟偏斜观测日志，严禁以此过滤或拒绝数据库仍有效的优惠券。
 */
public class JdbcCouponQuoteGateway implements CouponQuoteGateway {

    private static final Logger log = LoggerFactory.getLogger(JdbcCouponQuoteGateway.class);

    private static final String QUERY_USABLE_COUPON_SQL = """
            SELECT id, version, template_id, discount_amount, valid_until
            FROM t_user_coupon
            WHERE tenant_id = :tenantId
              AND buyer_id = :buyerId
              AND coupon_code = :couponCode
              AND delete_token = 0
              AND coupon_status = 'UNUSED'
              AND valid_until > CURRENT_TIMESTAMP(3)
            """;

    private final JdbcClient jdbcClient;
    private final Clock clock;

    public JdbcCouponQuoteGateway(JdbcClient jdbcClient, Clock clock) {
        this.jdbcClient = Objects.requireNonNull(jdbcClient, "jdbcClient must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public Optional<CouponQuote> queryUsableQuote(Long tenantId, Long buyerId, String couponCode) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("CouponQuoteGateway must be called outside an active DB transaction");
        }
        LocalDateTime appNow = LocalDateTime.now(clock);
        return jdbcClient
                .sql(QUERY_USABLE_COUPON_SQL)
                .param("tenantId", tenantId)
                .param("buyerId", buyerId)
                .param("couponCode", couponCode)
                .query((rs, rowNum) -> mapQuoteRow(rs, appNow))
                .optional();
    }

    private static CouponQuote mapQuoteRow(ResultSet rs, LocalDateTime appNow) throws SQLException {
        long couponId = rs.getLong("id");
        LocalDateTime validUntil = Objects.requireNonNull(rs.getObject("valid_until", LocalDateTime.class));
        if (!appNow.isBefore(validUntil)) {
            log.warn(
                    "App clock ahead of DB-valid coupon [TIM-06], couponId={}, appNow={}, validUntil={}",
                    couponId,
                    appNow,
                    validUntil);
        }
        return new CouponQuote(
                couponId,
                rs.getLong("version"),
                rs.getLong("template_id"),
                Objects.requireNonNull(rs.getBigDecimal("discount_amount")));
    }
}
