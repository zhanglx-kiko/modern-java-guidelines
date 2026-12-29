package com.lingxiao.order.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingxiao.order.adapter.CouponApplyResponse;
import com.lingxiao.order.adapter.OrderCouponEndpoint;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * §7.3「订单用券」持久化集成测试的数据库种子数据、并发同步点与状态回读辅助类。
 */
final class OrderCouponDbSupport {

    private static final String BIZ_OP = "ORDER_APPLY_COUPON";

    private final DataSource dataSource;
    private final JdbcClient jdbcClient;
    private final Long tenantId;
    private final Long buyerId;
    private final LocalDateTime dbBaselineNow;

    OrderCouponDbSupport(
            DataSource dataSource, JdbcClient jdbcClient, Long tenantId, Long buyerId, LocalDateTime dbBaselineNow) {
        this.dataSource = Objects.requireNonNull(dataSource);
        this.jdbcClient = Objects.requireNonNull(jdbcClient);
        this.tenantId = Objects.requireNonNull(tenantId);
        this.buyerId = Objects.requireNonNull(buyerId);
        this.dbBaselineNow = Objects.requireNonNull(dbBaselineNow);
    }

    static void executeSchemaScript(JdbcClient client, String resource) throws IOException {
        String ddl;
        try (InputStream in =
                Objects.requireNonNull(OrderCouponDbSupport.class.getResourceAsStream(resource), resource)) {
            ddl = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (String statement : ddl.split(";")) {
            String sql = statement.strip();
            if (!sql.isEmpty()) {
                client.sql(sql).update();
            }
        }
    }

    static Callable<CouponApplyResponse> awaitGateAndApply(
            OrderCouponEndpoint targetEndpoint, CountDownLatch ready, CountDownLatch startGate, ApplyCouponCmd cmd) {
        return () -> {
            ready.countDown();
            if (!startGate.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out waiting for startGate");
            }
            return targetEndpoint.applyCoupon(cmd);
        };
    }

    void seedUnpaidOrder(Long orderId, Long targetBuyerId, String totalAmount) {
        BigDecimal total = new BigDecimal(totalAmount);
        jdbcClient
                .sql("""
                        INSERT INTO t_trade_order (
                            id, tenant_id, buyer_id, order_status,
                            total_amount, discount_amount, payable_amount, coupon_template_id, version
                        ) VALUES (
                            :id, :tenantId, :buyerId, 'UNPAID',
                            :total, 0.00, :total, NULL, 0
                        )
                        """)
                .param("id", orderId)
                .param("tenantId", tenantId)
                .param("buyerId", targetBuyerId)
                .param("total", total)
                .update();
    }

    void seedUsableCoupon(Long couponId, String couponCode, Long templateId, String discountAmount) {
        seedCouponWithExpiry(couponId, couponCode, templateId, discountAmount, dbBaselineNow.plusHours(1));
    }

    void seedCouponWithExpiry(
            Long couponId, String couponCode, Long templateId, String discountAmount, LocalDateTime validUntil) {
        jdbcClient
                .sql("""
                        INSERT INTO t_user_coupon (
                            id, tenant_id, buyer_id, coupon_code, template_id,
                            discount_amount, coupon_status, order_id, valid_until, version
                        ) VALUES (
                            :id, :tenantId, :buyerId, :code, :templateId,
                            :discount, 'UNUSED', NULL, :validUntil, 0
                        )
                        """)
                .param("id", couponId)
                .param("tenantId", tenantId)
                .param("buyerId", buyerId)
                .param("code", couponCode)
                .param("templateId", templateId)
                .param("discount", new BigDecimal(discountAmount))
                .param("validUntil", validUntil)
                .update();
    }

    void observeInTxWritesAndBumpUnpaidOrderVersion(
            Long couponId, String idempotencyKey, Long orderId, AtomicBoolean observedFlag) {
        String inTxCouponStatus = jdbcClient
                .sql("SELECT coupon_status FROM t_user_coupon WHERE id = :id")
                .param("id", couponId)
                .query(String.class)
                .single();
        String inTxIdemStatus = jdbcClient
                .sql("""
                        SELECT record_status FROM t_idempotency_record
                        WHERE tenant_id = :tenantId AND buyer_id = :buyerId AND biz_op = :bizOp
                          AND idempotency_key = :key
                        """)
                .param("tenantId", tenantId)
                .param("buyerId", buyerId)
                .param("bizOp", BIZ_OP)
                .param("key", idempotencyKey)
                .query(String.class)
                .single();
        observedFlag.set("USED".equals(inTxCouponStatus) && "PROCESSING".equals(inTxIdemStatus));
        bumpOrderVersionConcurrently(orderId, "UNPAID");
    }

    void bumpOrderVersionConcurrently(Long orderId, String nextStatus) {
        try (Connection independentConn = dataSource.getConnection();
                PreparedStatement ps = independentConn.prepareStatement(
                        "UPDATE t_trade_order SET order_status = ?, version = version + 1 WHERE id = ?")) {
            independentConn.setAutoCommit(true);
            ps.setString(1, nextStatus);
            ps.setLong(2, orderId);
            int updated = ps.executeUpdate();
            assertThat(updated).isEqualTo(1);
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to simulate concurrent order update", ex);
        }
    }

    PersistedOrder loadOrder(Long orderId) {
        return jdbcClient
                .sql("""
                        SELECT order_status, discount_amount, payable_amount, coupon_template_id, version
                        FROM t_trade_order WHERE id = :id
                        """)
                .param("id", orderId)
                .query((rs, rowNum) -> mapPersistedOrder(rs))
                .single();
    }

    PersistedCoupon loadCoupon(Long couponId) {
        return jdbcClient
                .sql("SELECT coupon_status, order_id, version FROM t_user_coupon WHERE id = :id")
                .param("id", couponId)
                .query((rs, rowNum) -> mapPersistedCoupon(rs))
                .single();
    }

    Optional<PersistedIdempotency> loadIdempotency(String idempotencyKey) {
        return jdbcClient
                .sql("""
                        SELECT record_status, outcome_type, discount_amount, payable_amount, error_code
                        FROM t_idempotency_record
                        WHERE tenant_id = :tenantId AND buyer_id = :buyerId AND biz_op = :bizOp
                          AND idempotency_key = :key
                        """)
                .param("tenantId", tenantId)
                .param("buyerId", buyerId)
                .param("bizOp", BIZ_OP)
                .param("key", idempotencyKey)
                .query((rs, rowNum) -> mapPersistedIdempotency(rs))
                .optional();
    }

    long countIdempotencyRecords(String idempotencyKey) {
        return jdbcClient
                .sql("""
                        SELECT COUNT(*)
                        FROM t_idempotency_record
                        WHERE tenant_id = :tenantId AND buyer_id = :buyerId AND biz_op = :bizOp
                          AND idempotency_key = :key
                        """)
                .param("tenantId", tenantId)
                .param("buyerId", buyerId)
                .param("bizOp", BIZ_OP)
                .param("key", idempotencyKey)
                .query(Long.class)
                .single();
    }

    private static PersistedOrder mapPersistedOrder(ResultSet rs) throws SQLException {
        long rawTpl = rs.getLong("coupon_template_id");
        Long tpl = rs.wasNull() ? null : rawTpl;
        return new PersistedOrder(
                Objects.requireNonNull(rs.getString("order_status")),
                Objects.requireNonNull(rs.getBigDecimal("discount_amount")),
                Objects.requireNonNull(rs.getBigDecimal("payable_amount")),
                tpl,
                rs.getLong("version"));
    }

    private static PersistedCoupon mapPersistedCoupon(ResultSet rs) throws SQLException {
        long rawOrderId = rs.getLong("order_id");
        Long ordId = rs.wasNull() ? null : rawOrderId;
        return new PersistedCoupon(Objects.requireNonNull(rs.getString("coupon_status")), ordId, rs.getLong("version"));
    }

    private static PersistedIdempotency mapPersistedIdempotency(ResultSet rs) throws SQLException {
        return new PersistedIdempotency(
                Objects.requireNonNull(rs.getString("record_status")),
                rs.getString("outcome_type"),
                rs.getBigDecimal("discount_amount"),
                rs.getBigDecimal("payable_amount"),
                rs.getString("error_code"));
    }

    /**
     * 用于真实同键并发竞争测试的同步包装器：保证两个独立事务同时跨过前置查询并进入 {@code tryClaimKey} 竞争唯一索引。
     */
    static final class SameKeyRaceCoordinator implements IdempotencyRepository {

        private final IdempotencyRepository delegate;
        private final CyclicBarrier bothEnteredTxBarrier = new CyclicBarrier(2);
        private final CountDownLatch winnerClaimedLatch = new CountDownLatch(1);
        private final CountDownLatch contenderEnteringInsertLatch = new CountDownLatch(1);
        private final AtomicInteger arrivalOrder = new AtomicInteger(0);
        private final AtomicInteger claimSuccessCount = new AtomicInteger(0);
        private final AtomicInteger claimConflictCount = new AtomicInteger(0);

        SameKeyRaceCoordinator(IdempotencyRepository delegate) {
            this.delegate = Objects.requireNonNull(delegate);
        }

        @Override
        public Optional<CouponApplyResult> findCommittedResult(
                Long tenantId, Long buyerId, String idempotencyKey, ApplyCouponCmd cmd) {
            return delegate.findCommittedResult(tenantId, buyerId, idempotencyKey, cmd);
        }

        @Override
        public boolean tryClaimKey(Long tenantId, Long buyerId, String idempotencyKey, ApplyCouponCmd cmd) {
            awaitBarrier(bothEnteredTxBarrier);
            int slot = arrivalOrder.getAndIncrement();
            if (slot == 0) {
                boolean claimed = delegate.tryClaimKey(tenantId, buyerId, idempotencyKey, cmd);
                recordClaimOutcome(claimed);
                winnerClaimedLatch.countDown();
                return claimed;
            }
            awaitLatch(winnerClaimedLatch);
            contenderEnteringInsertLatch.countDown();
            boolean claimed = delegate.tryClaimKey(tenantId, buyerId, idempotencyKey, cmd);
            recordClaimOutcome(claimed);
            return claimed;
        }

        @Override
        public void completeKey(
                Long tenantId, Long buyerId, String idempotencyKey, ApplyCouponCmd cmd, CouponApplyResult result) {
            delegate.completeKey(tenantId, buyerId, idempotencyKey, cmd, result);
        }

        @Override
        public CouponApplyResult loadCommittedOrThrowBusy(
                Long tenantId, Long buyerId, String idempotencyKey, ApplyCouponCmd cmd) {
            return delegate.loadCommittedOrThrowBusy(tenantId, buyerId, idempotencyKey, cmd);
        }

        void awaitContenderEnteringInsert() {
            awaitLatch(contenderEnteringInsertLatch);
        }

        int claimSuccessCount() {
            return claimSuccessCount.get();
        }

        int claimConflictCount() {
            return claimConflictCount.get();
        }

        private void recordClaimOutcome(boolean claimed) {
            if (claimed) {
                claimSuccessCount.incrementAndGet();
            } else {
                claimConflictCount.incrementAndGet();
            }
        }

        private static void awaitBarrier(CyclicBarrier barrier) {
            try {
                barrier.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while awaiting claim barrier", ex);
            } catch (BrokenBarrierException | TimeoutException ex) {
                throw new IllegalStateException("Timed out awaiting concurrent claim barrier", ex);
            }
        }

        private static void awaitLatch(CountDownLatch latch) {
            try {
                if (!latch.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out awaiting contention latch");
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while awaiting contention latch", ex);
            }
        }
    }

    record PersistedOrder(
            String status,
            BigDecimal discountAmount,
            BigDecimal payableAmount,
            @Nullable Long couponTemplateId,
            long version) {}

    record PersistedCoupon(String status, @Nullable Long orderId, long version) {}

    record PersistedIdempotency(
            String recordStatus,
            @Nullable String outcomeType,
            @Nullable BigDecimal discountAmount,
            @Nullable BigDecimal payableAmount,
            @Nullable String errorCode) {}
}
