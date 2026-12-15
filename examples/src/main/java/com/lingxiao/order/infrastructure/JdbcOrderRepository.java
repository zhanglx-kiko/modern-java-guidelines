package com.lingxiao.order.infrastructure;

import com.lingxiao.order.domain.Order;
import com.lingxiao.order.domain.Order.OrderIdentity;
import com.lingxiao.order.domain.Order.OrderPricing;
import com.lingxiao.order.domain.OrderRepository;
import com.lingxiao.order.domain.OrderStatus;
import com.lingxiao.order.domain.OrderVersionConflictException;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * 基于 Spring {@link JdbcClient} 的订单仓储实现 [SQL-01][SEC-01][TXN-04]。
 */
@Repository
public class JdbcOrderRepository implements OrderRepository {

    private static final String SELECT_BY_ID_AND_BUYER_SQL = """
            SELECT id, tenant_id, buyer_id, order_status, total_amount, discount_amount,
                   payable_amount, coupon_template_id, version
            FROM t_trade_order
            WHERE tenant_id = :tenantId
              AND buyer_id = :buyerId
              AND id = :orderId
              AND delete_token = 0
            """;

    private static final String UPDATE_DISCOUNT_WITH_VERSION_SQL = """
            UPDATE t_trade_order
            SET coupon_template_id = :couponTemplateId,
                discount_amount = :discountAmount,
                payable_amount = :payableAmount,
                version = version + 1,
                gmt_modified = CURRENT_TIMESTAMP(3)
            WHERE tenant_id = :tenantId
              AND buyer_id = :buyerId
              AND id = :orderId
              AND delete_token = 0
              AND order_status = 'UNPAID'
              AND coupon_template_id IS NULL
              AND discount_amount = 0
              AND payable_amount = total_amount
              AND total_amount = :expectedTotal
              AND version = :expectedVersion
            """;

    private final JdbcClient jdbcClient;

    public JdbcOrderRepository(JdbcClient jdbcClient) {
        this.jdbcClient = Objects.requireNonNull(jdbcClient, "jdbcClient must not be null");
    }

    @Override
    public Optional<Order> findByIdAndBuyer(Long tenantId, Long buyerId, Long orderId) {
        return jdbcClient
                .sql(SELECT_BY_ID_AND_BUYER_SQL)
                .param("tenantId", tenantId)
                .param("buyerId", buyerId)
                .param("orderId", orderId)
                .query((rs, rowNum) -> mapOrderRow(rs))
                .optional();
    }

    @Override
    public void updateWithVersionOrThrow(Order order) {
        int rows = jdbcClient
                .sql(UPDATE_DISCOUNT_WITH_VERSION_SQL)
                .param("couponTemplateId", order.getCouponTemplateId())
                .param("discountAmount", order.getDiscountAmount())
                .param("payableAmount", order.getPayableAmount())
                .param("tenantId", order.getTenantId())
                .param("buyerId", order.getBuyerId())
                .param("orderId", order.getId())
                .param("expectedTotal", order.getTotalAmount())
                .param("expectedVersion", order.getVersion())
                .update();
        if (rows == 0) {
            throw new OrderVersionConflictException(order.getId());
        }
        if (rows != 1) {
            throw new IllegalStateException("Unexpected order update count: " + rows);
        }
    }

    private static Order mapOrderRow(ResultSet rs) throws SQLException {
        Long id = rs.getLong("id");
        Long tenantId = rs.getLong("tenant_id");
        Long buyerId = rs.getLong("buyer_id");
        OrderStatus status = OrderStatus.valueOf(Objects.requireNonNull(rs.getString("order_status")));
        BigDecimal total = Objects.requireNonNull(rs.getBigDecimal("total_amount"));
        BigDecimal discount = Objects.requireNonNull(rs.getBigDecimal("discount_amount"));
        BigDecimal payable = Objects.requireNonNull(rs.getBigDecimal("payable_amount"));
        long rawTemplateId = rs.getLong("coupon_template_id");
        Long templateId = rs.wasNull() ? null : rawTemplateId;
        long version = rs.getLong("version");
        return new Order(
                new OrderIdentity(id, tenantId, buyerId),
                new OrderPricing(total, discount, payable, templateId),
                status,
                version);
    }
}
