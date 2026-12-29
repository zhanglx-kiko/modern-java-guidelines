package com.lingxiao.order.infrastructure;

import com.lingxiao.order.application.ApplyCouponCmd;
import com.lingxiao.order.application.CouponApplyResult;
import com.lingxiao.order.application.IdempotencyRepository;
import com.lingxiao.order.domain.IdempotencyConflictException;
import com.lingxiao.order.domain.OrderErrorCode;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * 基于数据库唯一约束的订单用券持久幂等实现 [SQL-02][TXN-05][DOP-04]。
 */
@Repository
public class JdbcIdempotencyRepository implements IdempotencyRepository {

    private static final String BIZ_OP = "ORDER_APPLY_COUPON";

    private static final String SELECT_BY_SCOPE_AND_KEY_SQL = """
            SELECT order_id, coupon_code, record_status, outcome_type,
                   discount_amount, payable_amount, error_code
            FROM t_idempotency_record
            WHERE tenant_id = :tenantId
              AND buyer_id = :buyerId
              AND biz_op = :bizOp
              AND idempotency_key = :idempotencyKey
            """;

    private static final String INSERT_CLAIM_SQL = """
            INSERT INTO t_idempotency_record (
                tenant_id, buyer_id, biz_op, idempotency_key,
                order_id, coupon_code, record_status
            ) VALUES (
                :tenantId, :buyerId, :bizOp, :idempotencyKey,
                :orderId, :couponCode, 'PROCESSING'
            )
            """;

    private static final String COMPLETE_CLAIM_SQL = """
            UPDATE t_idempotency_record
            SET record_status = 'COMPLETED',
                outcome_type = :outcomeType,
                discount_amount = :discountAmount,
                payable_amount = :payableAmount,
                error_code = :errorCode,
                gmt_modified = CURRENT_TIMESTAMP(3)
            WHERE tenant_id = :tenantId
              AND buyer_id = :buyerId
              AND biz_op = :bizOp
              AND idempotency_key = :idempotencyKey
              AND order_id = :orderId
              AND coupon_code = :couponCode
              AND record_status = 'PROCESSING'
            """;

    private final JdbcClient jdbcClient;

    public JdbcIdempotencyRepository(JdbcClient jdbcClient) {
        this.jdbcClient = Objects.requireNonNull(jdbcClient, "jdbcClient must not be null");
    }

    @Override
    public Optional<CouponApplyResult> findCommittedResult(
            Long tenantId, Long buyerId, String idempotencyKey, ApplyCouponCmd cmd) {
        Optional<StoredReceipt> receiptOpt = queryStoredReceipt(tenantId, buyerId, idempotencyKey);
        if (receiptOpt.isEmpty()) {
            return Optional.empty();
        }
        StoredReceipt receipt = receiptOpt.get();
        verifySameParameters(receipt, cmd, idempotencyKey);
        if (!"COMPLETED".equals(receipt.recordStatus())) {
            return Optional.empty();
        }
        return Optional.of(toDomainResult(receipt));
    }

    @Override
    public boolean tryClaimKey(Long tenantId, Long buyerId, String idempotencyKey, ApplyCouponCmd cmd) {
        try {
            int rows = jdbcClient
                    .sql(INSERT_CLAIM_SQL)
                    .param("tenantId", tenantId)
                    .param("buyerId", buyerId)
                    .param("bizOp", BIZ_OP)
                    .param("idempotencyKey", idempotencyKey)
                    .param("orderId", cmd.orderId())
                    .param("couponCode", cmd.couponCode())
                    .update();
            return rows == 1;
        } catch (DuplicateKeyException ignored) {
            return false;
        }
    }

    @Override
    public void completeKey(
            Long tenantId, Long buyerId, String idempotencyKey, ApplyCouponCmd cmd, CouponApplyResult result) {
        String outcomeType;
        BigDecimal discountAmount = null;
        BigDecimal payableAmount = null;
        String errorCode = null;
        switch (result) {
            case CouponApplyResult.Applied applied -> {
                outcomeType = "APPLIED";
                discountAmount = applied.discountAmount();
                payableAmount = applied.payableAmount();
            }
            case CouponApplyResult.Rejected(var reason) -> {
                outcomeType = "REJECTED";
                errorCode = reason.code();
            }
        }
        int rows = jdbcClient
                .sql(COMPLETE_CLAIM_SQL)
                .param("outcomeType", outcomeType)
                .param("discountAmount", discountAmount)
                .param("payableAmount", payableAmount)
                .param("errorCode", errorCode)
                .param("tenantId", tenantId)
                .param("buyerId", buyerId)
                .param("bizOp", BIZ_OP)
                .param("idempotencyKey", idempotencyKey)
                .param("orderId", cmd.orderId())
                .param("couponCode", cmd.couponCode())
                .update();
        if (rows != 1) {
            throw new IllegalStateException("Expected exactly 1 idempotency record updated, got: " + rows);
        }
    }

    @Override
    public CouponApplyResult loadCommittedOrThrowBusy(
            Long tenantId, Long buyerId, String idempotencyKey, ApplyCouponCmd cmd) {
        Optional<StoredReceipt> receiptOpt = queryStoredReceipt(tenantId, buyerId, idempotencyKey);
        if (receiptOpt.isEmpty()) {
            throw new IdempotencyConflictException(
                    OrderErrorCode.IDEMPOTENCY_IN_PROGRESS,
                    "Concurrent idempotency claim rolled back; retry with key=" + idempotencyKey);
        }
        StoredReceipt receipt = receiptOpt.get();
        verifySameParameters(receipt, cmd, idempotencyKey);
        if (!"COMPLETED".equals(receipt.recordStatus())) {
            throw new IdempotencyConflictException(
                    OrderErrorCode.IDEMPOTENCY_IN_PROGRESS, "Idempotency key is still processing: " + idempotencyKey);
        }
        return toDomainResult(receipt);
    }

    private Optional<StoredReceipt> queryStoredReceipt(Long tenantId, Long buyerId, String idempotencyKey) {
        return jdbcClient
                .sql(SELECT_BY_SCOPE_AND_KEY_SQL)
                .param("tenantId", tenantId)
                .param("buyerId", buyerId)
                .param("bizOp", BIZ_OP)
                .param("idempotencyKey", idempotencyKey)
                .query((rs, rowNum) -> mapReceiptRow(rs))
                .optional();
    }

    private static StoredReceipt mapReceiptRow(ResultSet rs) throws SQLException {
        ReceiptPayload payload = new ReceiptPayload(
                rs.getBigDecimal("discount_amount"), rs.getBigDecimal("payable_amount"), rs.getString("error_code"));
        return new StoredReceipt(
                rs.getLong("order_id"),
                Objects.requireNonNull(rs.getString("coupon_code")),
                Objects.requireNonNull(rs.getString("record_status")),
                rs.getString("outcome_type"),
                payload);
    }

    private static void verifySameParameters(StoredReceipt receipt, ApplyCouponCmd cmd, String idempotencyKey) {
        if (!Objects.equals(receipt.orderId(), cmd.orderId())
                || !Objects.equals(receipt.couponCode(), cmd.couponCode())) {
            throw new IdempotencyConflictException(
                    OrderErrorCode.IDEMPOTENCY_PARAMETER_MISMATCH,
                    "Idempotency key reused with mismatched parameters, key=" + idempotencyKey);
        }
    }

    private static CouponApplyResult toDomainResult(StoredReceipt receipt) {
        ReceiptPayload payload = receipt.payload();
        if ("APPLIED".equals(receipt.outcomeType())) {
            return new CouponApplyResult.Applied(
                    receipt.orderId(),
                    Objects.requireNonNull(payload.discountAmount()),
                    Objects.requireNonNull(payload.payableAmount()));
        }
        if (!"REJECTED".equals(receipt.outcomeType())) {
            throw new IllegalStateException("Unknown persisted outcomeType: " + receipt.outcomeType());
        }
        String code = Objects.requireNonNull(payload.errorCode(), "errorCode must not be null for REJECTED outcome");
        for (OrderErrorCode candidate : OrderErrorCode.values()) {
            if (candidate.code().equals(code)) {
                return new CouponApplyResult.Rejected(candidate);
            }
        }
        throw new IllegalStateException("Unknown persisted OrderErrorCode: " + code);
    }

    private record ReceiptPayload(
            @Nullable BigDecimal discountAmount,
            @Nullable BigDecimal payableAmount,
            @Nullable String errorCode) {}

    private record StoredReceipt(
            Long orderId,
            String couponCode,
            String recordStatus,
            @Nullable String outcomeType,
            ReceiptPayload payload) {}
}
