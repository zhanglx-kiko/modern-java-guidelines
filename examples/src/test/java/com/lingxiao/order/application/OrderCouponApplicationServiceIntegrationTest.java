package com.lingxiao.order.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingxiao.order.adapter.CouponApplyResponse;
import com.lingxiao.order.adapter.OrderCouponEndpoint;
import com.lingxiao.order.application.OrderCouponDbSupport.PersistedCoupon;
import com.lingxiao.order.application.OrderCouponDbSupport.PersistedIdempotency;
import com.lingxiao.order.application.OrderCouponDbSupport.PersistedOrder;
import com.lingxiao.order.application.OrderCouponDbSupport.SameKeyRaceCoordinator;
import com.lingxiao.order.domain.AuthenticatedBuyer;
import com.lingxiao.order.domain.CouponQuote;
import com.lingxiao.order.domain.OrderStatus;
import com.lingxiao.order.domain.UserCouponRepository;
import com.lingxiao.order.infrastructure.JdbcCouponQuoteGateway;
import com.lingxiao.order.infrastructure.JdbcIdempotencyRepository;
import com.lingxiao.order.infrastructure.JdbcUserCouponRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 手册 §7.3「订单用券」端到端持久化集成测试 [TXN-01][TXN-04][TXN-05][SEC-06][TIM-03][TIM-06][TST-01][TST-05]。
 *
 * <p>不在测试方法上标注 {@code @Transactional}，通过真实 {@link DataSourceTransactionManager} 与独立物理连接
 * 验证首次核销、数据库权威时间裁决、超额面额前置业务拒绝、同键同参重放、同键并发竞争、核销后订单乐观锁冲突整笔回滚及原键重试的最终持久化状态。
 */
class OrderCouponApplicationServiceIntegrationTest extends OrderCouponIntegrationFixture {

    @Test
    void shouldRejectTemplateWithoutActualTransactionBeforeAnyWrite() {
        db.seedUnpaidOrder(1099L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5099L, "CPN-NO-TX", 9099L, "20.00");

        TransactionTemplate noTransactionTemplate =
                new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        noTransactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_NOT_SUPPORTED);
        OrderCouponEndpoint invalidEndpoint = buildEndpointWithTransactionTemplate(noTransactionTemplate);

        assertThatThrownBy(() -> invalidEndpoint.applyCoupon(new ApplyCouponCmd(1099L, "CPN-NO-TX", "idem-no-tx-01")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("TransactionTemplate must start an actual transaction");

        assertThat(db.loadCoupon(5099L).status()).isEqualTo("UNUSED");
        assertThat(db.loadOrder(1099L).payableAmount()).isEqualByComparingTo("100.00");
        assertThat(db.loadIdempotency("idem-no-tx-01")).isEmpty();
    }

    @Test
    void shouldRejectSupportsTemplateWithoutActualTransactionBeforeAnyWrite() {
        db.seedUnpaidOrder(1098L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5098L, "CPN-SUPPORTS", 9098L, "20.00");

        TransactionTemplate noTransactionTemplate =
                new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        noTransactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_SUPPORTS);
        OrderCouponEndpoint invalidEndpoint = buildEndpointWithTransactionTemplate(noTransactionTemplate);

        assertThatThrownBy(() ->
                        invalidEndpoint.applyCoupon(new ApplyCouponCmd(1098L, "CPN-SUPPORTS", "idem-supports-01")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("TransactionTemplate must start an actual transaction");

        assertThat(db.loadCoupon(5098L).status()).isEqualTo("UNUSED");
        assertThat(db.loadOrder(1098L).payableAmount()).isEqualByComparingTo("100.00");
        assertThat(db.loadIdempotency("idem-supports-01")).isEmpty();
    }

    @Test
    void shouldRedeemCouponAndPersistOrderDiscountAndIdempotencyReceiptOnFirstApply() {
        db.seedUnpaidOrder(1001L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5001L, "CPN-SAVE20", 9001L, "20.00");

        CouponApplyResponse response =
                endpoint.applyCoupon(new ApplyCouponCmd(1001L, "CPN-SAVE20", "idem-first-apply-01"));

        assertThat(response.code()).isEqualTo("00000");
        assertThat(response.orderId()).isEqualTo(1001L);
        assertThat(response.discountAmount()).isEqualTo("20.00");
        assertThat(response.payableAmount()).isEqualTo("80.00");
        assertThat(quoteInvocationCount.get()).isEqualTo(1);

        PersistedCoupon coupon = db.loadCoupon(5001L);
        assertThat(coupon.status()).isEqualTo("USED");
        assertThat(coupon.orderId()).isEqualTo(1001L);
        assertThat(coupon.version()).isEqualTo(1L);

        var domainOrder =
                orderRepository.findByIdAndBuyer(TENANT_ID, BUYER_ID, 1001L).orElseThrow();
        assertThat(domainOrder.getStatus()).isEqualTo(OrderStatus.UNPAID);
        assertThat(domainOrder.getTotalAmount()).isEqualByComparingTo("100.00");
        assertThat(domainOrder.getCouponTemplateId()).isEqualTo(9001L);
        assertThat(domainOrder.getDiscountAmount()).isEqualByComparingTo("20.00");
        assertThat(domainOrder.getPayableAmount()).isEqualByComparingTo("80.00");
        assertThat(domainOrder.getVersion()).isEqualTo(1L);

        PersistedIdempotency idem = db.loadIdempotency("idem-first-apply-01").orElseThrow();
        assertThat(idem.recordStatus()).isEqualTo("COMPLETED");
        assertThat(idem.outcomeType()).isEqualTo("APPLIED");
        assertThat(idem.discountAmount()).isEqualByComparingTo("20.00");
        assertThat(idem.payableAmount()).isEqualByComparingTo("80.00");
    }

    @Test
    void shouldReplayCommittedReceiptWithoutRequeryingQuoteOnSameKeySameParams() {
        db.seedUnpaidOrder(1002L, BUYER_ID, "150.00");
        db.seedUsableCoupon(5002L, "CPN-SAVE30", 9002L, "30.00");

        ApplyCouponCmd cmd = new ApplyCouponCmd(1002L, "CPN-SAVE30", "idem-replay-01");
        CouponApplyResponse first = endpoint.applyCoupon(cmd);
        CouponApplyResponse replay = endpoint.applyCoupon(cmd);

        assertThat(first.code()).isEqualTo("00000");
        assertThat(replay).isEqualTo(first);
        assertThat(replay.payableAmount()).isEqualTo("120.00");
        assertThat(quoteInvocationCount.get()).isEqualTo(1);
        assertThat(db.loadCoupon(5002L).version()).isEqualTo(1L);
        assertThat(db.loadOrder(1002L).version()).isEqualTo(1L);
    }

    @Test
    void shouldRejectUnknownPersistedOutcomeInsteadOfReplayingItAsRejected() {
        db.seedUnpaidOrder(1007L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5007L, "CPN-UNKNOWN-OUTCOME", 9007L, "10.00");
        ApplyCouponCmd cmd = new ApplyCouponCmd(1007L, "CPN-UNKNOWN-OUTCOME", "idem-unknown-outcome-01");

        assertThat(endpoint.applyCoupon(cmd).code()).isEqualTo("00000");
        jdbcClient
                .sql("""
                        UPDATE t_idempotency_record
                        SET outcome_type = 'UNRECOGNIZED', error_code = 'A7101'
                        WHERE tenant_id = :tenantId AND buyer_id = :buyerId
                          AND biz_op = 'ORDER_APPLY_COUPON' AND idempotency_key = :idempotencyKey
                        """)
                .param("tenantId", TENANT_ID)
                .param("buyerId", BUYER_ID)
                .param("idempotencyKey", cmd.idempotencyKey())
                .update();

        assertThatThrownBy(() -> new JdbcIdempotencyRepository(jdbcClient)
                        .findCommittedResult(TENANT_ID, BUYER_ID, cmd.idempotencyKey(), cmd))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Unknown persisted outcomeType: UNRECOGNIZED");
    }

    @Test
    void shouldRejectSameIdempotencyKeyWhenReusedWithDifferentParameters() {
        db.seedUnpaidOrder(1003L, BUYER_ID, "100.00");
        db.seedUnpaidOrder(1004L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5003L, "CPN-A", 9003L, "10.00");

        CouponApplyResponse first = endpoint.applyCoupon(new ApplyCouponCmd(1003L, "CPN-A", "idem-mismatch-01"));
        CouponApplyResponse conflict = endpoint.applyCoupon(new ApplyCouponCmd(1004L, "CPN-A", "idem-mismatch-01"));

        assertThat(first.code()).isEqualTo("00000");
        assertThat(conflict.code()).isEqualTo("A7105");
        assertThat(db.loadOrder(1004L).couponTemplateId()).isNull();
        assertThat(db.loadOrder(1004L).payableAmount()).isEqualByComparingTo("100.00");
    }

    @Test
    void shouldRollbackCouponAndIdempotencySlotOnOrderVersionConflictAndSucceedWhenRetriedWithOriginalKey() {
        db.seedUnpaidOrder(1005L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5005L, "CPN-RETRY20", 9005L, "20.00");

        AtomicBoolean inTxWritesObservedBeforeRollback = new AtomicBoolean(false);
        afterCouponRedeemHook.set(() -> db.observeInTxWritesAndBumpUnpaidOrderVersion(
                5005L, "idem-conflict-retry-01", 1005L, inTxWritesObservedBeforeRollback));

        ApplyCouponCmd originalCmd = new ApplyCouponCmd(1005L, "CPN-RETRY20", "idem-conflict-retry-01");
        CouponApplyResponse conflictResponse = endpoint.applyCoupon(originalCmd);

        assertThat(inTxWritesObservedBeforeRollback.get()).isTrue();
        assertThat(conflictResponse.code()).isEqualTo("A7104");
        assertThat(conflictResponse.orderId()).isNull();

        PersistedCoupon rolledBackCoupon = db.loadCoupon(5005L);
        assertThat(rolledBackCoupon.status()).isEqualTo("UNUSED");
        assertThat(rolledBackCoupon.orderId()).isNull();
        assertThat(rolledBackCoupon.version()).isZero();
        assertThat(db.loadIdempotency("idem-conflict-retry-01")).isEmpty();

        PersistedOrder bumpedOrder = db.loadOrder(1005L);
        assertThat(bumpedOrder.version()).isEqualTo(1L);
        assertThat(bumpedOrder.couponTemplateId()).isNull();
        assertThat(bumpedOrder.payableAmount()).isEqualByComparingTo("100.00");

        CouponApplyResponse retryResponse = endpoint.applyCoupon(originalCmd);
        CouponApplyResponse replayAfterRetry = endpoint.applyCoupon(originalCmd);

        assertThat(retryResponse.code()).isEqualTo("00000");
        assertThat(retryResponse.orderId()).isEqualTo(1005L);
        assertThat(retryResponse.discountAmount()).isEqualTo("20.00");
        assertThat(retryResponse.payableAmount()).isEqualTo("80.00");
        assertThat(replayAfterRetry).isEqualTo(retryResponse);
        assertThat(quoteInvocationCount.get()).isEqualTo(2);

        PersistedCoupon committedCoupon = db.loadCoupon(5005L);
        assertThat(committedCoupon.status()).isEqualTo("USED");
        assertThat(committedCoupon.orderId()).isEqualTo(1005L);
        assertThat(committedCoupon.version()).isEqualTo(1L);

        PersistedOrder committedOrder = db.loadOrder(1005L);
        assertThat(committedOrder.version()).isEqualTo(2L);
        assertThat(committedOrder.couponTemplateId()).isEqualTo(9005L);
        assertThat(committedOrder.payableAmount()).isEqualByComparingTo("80.00");

        PersistedIdempotency committedIdem =
                db.loadIdempotency("idem-conflict-retry-01").orElseThrow();
        assertThat(committedIdem.recordStatus()).isEqualTo("COMPLETED");
        assertThat(committedIdem.outcomeType()).isEqualTo("APPLIED");
    }

    @Test
    void shouldPersistAndReplayOrderStateConflictWhenOrderBecomesPaidBeforeRetryWithOriginalKey() {
        db.seedUnpaidOrder(1006L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5006L, "CPN-STATE20", 9006L, "20.00");

        afterCouponRedeemHook.set(() -> db.bumpOrderVersionConcurrently(1006L, "PAID"));

        ApplyCouponCmd cmd = new ApplyCouponCmd(1006L, "CPN-STATE20", "idem-paid-retry-01");
        CouponApplyResponse firstConflict = endpoint.applyCoupon(cmd);
        assertThat(firstConflict.code()).isEqualTo("A7104");
        assertThat(db.loadCoupon(5006L).status()).isEqualTo("UNUSED");
        assertThat(db.loadIdempotency("idem-paid-retry-01")).isEmpty();

        CouponApplyResponse retryRejected = endpoint.applyCoupon(cmd);
        CouponApplyResponse replayRejected = endpoint.applyCoupon(cmd);

        assertThat(retryRejected.code()).isEqualTo("A7103");
        assertThat(replayRejected).isEqualTo(retryRejected);
        assertThat(quoteInvocationCount.get()).isEqualTo(2);
        assertThat(db.loadCoupon(5006L).status()).isEqualTo("UNUSED");

        PersistedIdempotency idem = db.loadIdempotency("idem-paid-retry-01").orElseThrow();
        assertThat(idem.recordStatus()).isEqualTo("COMPLETED");
        assertThat(idem.outcomeType()).isEqualTo("REJECTED");
        assertThat(idem.errorCode()).isEqualTo("A7103");
    }

    @Test
    void shouldPersistUnavailableRejectionAndPreventCrossBuyerOrderAccess() {
        db.seedUnpaidOrder(1007L, 9999L, "100.00");
        db.seedUsableCoupon(5007L, "CPN-VALID10", 9007L, "10.00");

        ApplyCouponCmd otherBuyerOrderCmd = new ApplyCouponCmd(1007L, "CPN-VALID10", "idem-idor-guard-01");
        CouponApplyResponse notFound = endpoint.applyCoupon(otherBuyerOrderCmd);
        assertThat(notFound.code()).isEqualTo("A7102");
        assertThat(db.loadCoupon(5007L).status()).isEqualTo("UNUSED");

        ApplyCouponCmd missingCouponCmd = new ApplyCouponCmd(1007L, "CPN-NONEXISTENT", "idem-no-coupon-01");
        CouponApplyResponse unavailable = endpoint.applyCoupon(missingCouponCmd);
        CouponApplyResponse unavailableReplay = endpoint.applyCoupon(missingCouponCmd);
        assertThat(unavailable.code()).isEqualTo("A7101");
        assertThat(unavailableReplay).isEqualTo(unavailable);
    }

    @Test
    void shouldRejectOuterActiveTransactionAndMalformedCommandInputs() {
        ApplyCouponCmd validCmd = new ApplyCouponCmd(1008L, "CPN-OUTER", "idem-outer-tx-01");
        assertThatThrownBy(() -> transactionTemplate.execute(status -> applicationService.applyCoupon(validCmd)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("applyCoupon must not run inside an outer transaction");

        assertThatThrownBy(() -> new ApplyCouponCmd(0L, "CPN-OK", "idem-1"))
                .isInstanceOf(IllegalArgumentException.class);
        String tooLong = "\uD83C\uDF81".repeat(32) + "A";
        assertThatThrownBy(() -> new ApplyCouponCmd(1L, tooLong, "idem-ok"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ApplyCouponCmd(1L, "CPN-OK", tooLong))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ApplyCouponCmd(1L, "", "idem-ok")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ApplyCouponCmd(1L, "CPN-OK", "\u3000"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ApplyCouponCmd(1L, " CPN-LEADING-SPACE", "idem-1"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ApplyCouponCmd(1L, "bad-\uD800", "idem-ok"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ApplyCouponCmd(1L, "CPN-OK", "bad-\uDC00"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ApplyCouponCmd(1L, "CPN-OK", "idem-trailing-space "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldAllowAtMostOneOrderToRedeemSameCouponUnderConcurrentVirtualThreads() throws Exception {
        db.seedUnpaidOrder(1009L, BUYER_ID, "100.00");
        db.seedUnpaidOrder(1010L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5009L, "CPN-ONCE25", 9009L, "25.00");

        CountDownLatch bothAtRedemption = new CountDownLatch(2);
        CountDownLatch redemptionGate = new CountDownLatch(1);
        JdbcUserCouponRepository jdbcCouponRepository = new JdbcUserCouponRepository(jdbcClient);
        UserCouponRepository competingRepository = (tenantId, buyerId, couponCode, orderId, quote) -> {
            bothAtRedemption.countDown();
            awaitGate(redemptionGate, "Both transactions must reach coupon redemption");
            return jdbcCouponRepository.redeemIfUnusedAndUnexpired(tenantId, buyerId, couponCode, orderId, quote);
        };
        OrderCouponEndpoint racingEndpoint = new OrderCouponEndpoint(new OrderCouponApplicationService(
                () -> new AuthenticatedBuyer(TENANT_ID, BUYER_ID),
                quoteGateway,
                new JdbcIdempotencyRepository(jdbcClient),
                competingRepository,
                orderRepository,
                transactionTemplate));

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch startGate = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<CouponApplyResponse> f1 = executor.submit(OrderCouponDbSupport.awaitGateAndApply(
                    racingEndpoint, ready, startGate, new ApplyCouponCmd(1009L, "CPN-ONCE25", "idem-race-1009")));
            Future<CouponApplyResponse> f2 = executor.submit(OrderCouponDbSupport.awaitGateAndApply(
                    racingEndpoint, ready, startGate, new ApplyCouponCmd(1010L, "CPN-ONCE25", "idem-race-1010")));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            startGate.countDown();
            assertThat(bothAtRedemption.await(5, TimeUnit.SECONDS)).isTrue();
            redemptionGate.countDown();

            CouponApplyResponse r1 = f1.get(5, TimeUnit.SECONDS);
            CouponApplyResponse r2 = f2.get(5, TimeUnit.SECONDS);
            assertThat(List.of(r1.code(), r2.code())).containsExactlyInAnyOrder("00000", "A7101");
        }

        PersistedCoupon coupon = db.loadCoupon(5009L);
        assertThat(coupon.status()).isEqualTo("USED");
        assertThat(coupon.version()).isEqualTo(1L);
        assertThat(coupon.orderId()).isIn(1009L, 1010L);
    }

    private static void awaitGate(CountDownLatch gate, String failureMessage) {
        try {
            if (!gate.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException(failureMessage);
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(failureMessage, interrupted);
        }
    }

    @Test
    void shouldReturnIdenticalAppliedReceiptWhenTwoTransactionsRaceWithSameIdempotencyKey() throws Exception {
        db.seedUnpaidOrder(1018L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5018L, "CPN-SAMEKEY20", 9018L, "20.00");

        SameKeyRaceCoordinator raceCoordinator = new SameKeyRaceCoordinator(new JdbcIdempotencyRepository(jdbcClient));
        afterCouponRedeemHook.set(raceCoordinator::awaitContenderEnteringInsert);
        Clock alignedClock = Clock.fixed(dbBaselineNow.atZone(BIZ_ZONE).toInstant(), BIZ_ZONE);
        OrderCouponEndpoint racingEndpoint = new OrderCouponEndpoint(new OrderCouponApplicationService(
                () -> new AuthenticatedBuyer(TENANT_ID, BUYER_ID),
                new JdbcCouponQuoteGateway(jdbcClient, alignedClock),
                raceCoordinator,
                this::redeemAndRunHook,
                orderRepository,
                transactionTemplate));

        ApplyCouponCmd sameCmd = new ApplyCouponCmd(1018L, "CPN-SAMEKEY20", "idem-same-key-race-01");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch startGate = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<CouponApplyResponse> f1 =
                    executor.submit(OrderCouponDbSupport.awaitGateAndApply(racingEndpoint, ready, startGate, sameCmd));
            Future<CouponApplyResponse> f2 =
                    executor.submit(OrderCouponDbSupport.awaitGateAndApply(racingEndpoint, ready, startGate, sameCmd));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            startGate.countDown();

            CouponApplyResponse r1 = f1.get(5, TimeUnit.SECONDS);
            CouponApplyResponse r2 = f2.get(5, TimeUnit.SECONDS);
            assertThat(r1.code()).isEqualTo("00000");
            assertThat(r1.orderId()).isEqualTo(1018L);
            assertThat(r1.discountAmount()).isEqualTo("20.00");
            assertThat(r1.payableAmount()).isEqualTo("80.00");
            assertThat(r2).isEqualTo(r1);
        }

        assertThat(raceCoordinator.claimSuccessCount()).isEqualTo(1);
        assertThat(raceCoordinator.claimConflictCount()).isEqualTo(1);

        PersistedCoupon coupon = db.loadCoupon(5018L);
        assertThat(coupon.status()).isEqualTo("USED");
        assertThat(coupon.orderId()).isEqualTo(1018L);
        assertThat(coupon.version()).isEqualTo(1L);

        PersistedOrder order = db.loadOrder(1018L);
        assertThat(order.couponTemplateId()).isEqualTo(9018L);
        assertThat(order.discountAmount()).isEqualByComparingTo("20.00");
        assertThat(order.payableAmount()).isEqualByComparingTo("80.00");
        assertThat(order.version()).isEqualTo(1L);

        assertThat(db.countIdempotencyRecords("idem-same-key-race-01")).isEqualTo(1L);
        PersistedIdempotency idem = db.loadIdempotency("idem-same-key-race-01").orElseThrow();
        assertThat(idem.recordStatus()).isEqualTo("COMPLETED");
        assertThat(idem.outcomeType()).isEqualTo("APPLIED");
        assertThat(idem.discountAmount()).isEqualByComparingTo("20.00");
        assertThat(idem.payableAmount()).isEqualByComparingTo("80.00");
    }

    @Test
    void shouldReturnBusyWhenCommittedProcessingRecordAlreadyExistsAndReplayOnceCompleted() {
        db.seedUnpaidOrder(1011L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5011L, "CPN-INFLIGHT20", 9011L, "20.00");

        jdbcClient
                .sql("""
                        INSERT INTO t_idempotency_record (
                            tenant_id, buyer_id, biz_op, idempotency_key,
                            order_id, coupon_code, record_status
                        ) VALUES (
                            :tenantId, :buyerId, 'ORDER_APPLY_COUPON', 'idem-existing-proc-01',
                            1011, 'CPN-INFLIGHT20', 'PROCESSING'
                        )
                        """)
                .param("tenantId", TENANT_ID)
                .param("buyerId", BUYER_ID)
                .update();

        ApplyCouponCmd sameCmd = new ApplyCouponCmd(1011L, "CPN-INFLIGHT20", "idem-existing-proc-01");
        CouponApplyResponse busyResponse = endpoint.applyCoupon(sameCmd);
        assertThat(busyResponse.code()).isEqualTo("A7106");
        assertThat(db.loadCoupon(5011L).status()).isEqualTo("UNUSED");

        jdbcClient
                .sql("""
                        UPDATE t_idempotency_record
                        SET record_status = 'COMPLETED',
                            outcome_type = 'APPLIED',
                            discount_amount = 20.00,
                            payable_amount = 80.00
                        WHERE tenant_id = :tenantId
                          AND buyer_id = :buyerId
                          AND idempotency_key = 'idem-existing-proc-01'
                        """)
                .param("tenantId", TENANT_ID)
                .param("buyerId", BUYER_ID)
                .update();

        CouponApplyResponse replayed = endpoint.applyCoupon(sameCmd);
        assertThat(replayed.code()).isEqualTo("00000");
        assertThat(replayed.payableAmount()).isEqualTo("80.00");
    }

    @Test
    void shouldRedeemCouponWhenApplicationClockIsFastButDatabaseTimeStillValid() {
        db.seedUnpaidOrder(1015L, BUYER_ID, "100.00");
        db.seedCouponWithExpiry(5015L, "CPN-DB-VALID20", 9015L, "20.00", dbBaselineNow.plusMinutes(30));

        Clock fastSkewedAppClock =
                Clock.fixed(dbBaselineNow.plusHours(2).atZone(BIZ_ZONE).toInstant(), BIZ_ZONE);
        OrderCouponEndpoint fastClockEndpoint =
                buildEndpointWithGateway(new JdbcCouponQuoteGateway(jdbcClient, fastSkewedAppClock));

        CouponApplyResponse skewApplied =
                fastClockEndpoint.applyCoupon(new ApplyCouponCmd(1015L, "CPN-DB-VALID20", "idem-fast-clock-01"));
        assertThat(skewApplied.code()).isEqualTo("00000");
        assertThat(skewApplied.discountAmount()).isEqualTo("20.00");
        assertThat(skewApplied.payableAmount()).isEqualTo("80.00");

        PersistedCoupon usedCoupon = db.loadCoupon(5015L);
        assertThat(usedCoupon.status()).isEqualTo("USED");
        assertThat(usedCoupon.orderId()).isEqualTo(1015L);
        assertThat(usedCoupon.version()).isEqualTo(1L);

        PersistedOrder updatedOrder = db.loadOrder(1015L);
        assertThat(updatedOrder.couponTemplateId()).isEqualTo(9015L);
        assertThat(updatedOrder.discountAmount()).isEqualByComparingTo("20.00");
        assertThat(updatedOrder.payableAmount()).isEqualByComparingTo("80.00");
        assertThat(updatedOrder.version()).isEqualTo(1L);

        PersistedIdempotency appliedIdem =
                db.loadIdempotency("idem-fast-clock-01").orElseThrow();
        assertThat(appliedIdem.recordStatus()).isEqualTo("COMPLETED");
        assertThat(appliedIdem.outcomeType()).isEqualTo("APPLIED");
        assertThat(appliedIdem.discountAmount()).isEqualByComparingTo("20.00");
        assertThat(appliedIdem.payableAmount()).isEqualByComparingTo("80.00");
    }

    @Test
    void shouldRejectExpiredCouponByDatabaseTimeAtQuoteAndRedeem() {
        // 数据库判定已到期（哪怕应用时钟偏慢 2 小时认为仍有效）：同库报价拒绝并持久化 A7101
        db.seedUnpaidOrder(1016L, BUYER_ID, "100.00");
        db.seedCouponWithExpiry(5016L, "CPN-DB-EXPIRED20", 9016L, "20.00", dbBaselineNow.minusMinutes(1));

        Clock slowSkewedAppClock =
                Clock.fixed(dbBaselineNow.minusHours(2).atZone(BIZ_ZONE).toInstant(), BIZ_ZONE);
        OrderCouponEndpoint slowClockEndpoint =
                buildEndpointWithGateway(new JdbcCouponQuoteGateway(jdbcClient, slowSkewedAppClock));

        ApplyCouponCmd expiredCmd = new ApplyCouponCmd(1016L, "CPN-DB-EXPIRED20", "idem-db-expired-01");
        CouponApplyResponse expiredResp = slowClockEndpoint.applyCoupon(expiredCmd);
        CouponApplyResponse expiredReplay = slowClockEndpoint.applyCoupon(expiredCmd);
        assertThat(expiredResp.code()).isEqualTo("A7101");
        assertThat(expiredReplay).isEqualTo(expiredResp);

        PersistedCoupon expiredCoupon = db.loadCoupon(5016L);
        assertThat(expiredCoupon.status()).isEqualTo("UNUSED");
        assertThat(expiredCoupon.orderId()).isNull();
        assertThat(expiredCoupon.version()).isZero();

        PersistedOrder untouchedOrder = db.loadOrder(1016L);
        assertThat(untouchedOrder.status()).isEqualTo("UNPAID");
        assertThat(untouchedOrder.couponTemplateId()).isNull();
        assertThat(untouchedOrder.discountAmount()).isEqualByComparingTo("0.00");
        assertThat(untouchedOrder.payableAmount()).isEqualByComparingTo("100.00");
        assertThat(untouchedOrder.version()).isZero();

        PersistedIdempotency expiredIdem =
                db.loadIdempotency("idem-db-expired-01").orElseThrow();
        assertThat(expiredIdem.recordStatus()).isEqualTo("COMPLETED");
        assertThat(expiredIdem.outcomeType()).isEqualTo("REJECTED");
        assertThat(expiredIdem.errorCode()).isEqualTo("A7101");

        // 报价读取后、核销 UPDATE 执行时数据库已过有效期：保留核销 UPDATE 自身有效期条件拦截并落盘 A7101
        db.seedUnpaidOrder(1017L, BUYER_ID, "100.00");
        db.seedCouponWithExpiry(5017L, "CPN-EXP-AT-REDEEM", 9017L, "15.00", dbBaselineNow.minusSeconds(5));
        OrderCouponEndpoint preQuotedExpiredEndpoint = buildEndpointWithGateway(
                (t, b, c) -> Optional.of(new CouponQuote(5017L, 0L, 9017L, new BigDecimal("15.00"))));
        CouponApplyResponse redeemExpiredResp = preQuotedExpiredEndpoint.applyCoupon(
                new ApplyCouponCmd(1017L, "CPN-EXP-AT-REDEEM", "idem-redeem-expired-01"));
        assertThat(redeemExpiredResp.code()).isEqualTo("A7101");
        assertThat(db.loadCoupon(5017L).status()).isEqualTo("UNUSED");
        assertThat(db.loadOrder(1017L).version()).isZero();
        assertThat(db.loadIdempotency("idem-redeem-expired-01").orElseThrow().errorCode())
                .isEqualTo("A7101");
    }

    @Test
    void shouldSupportFullDiscountToZeroPayableAndPersistRejectionWhenDiscountExceedsOrderTotalOrQuoteStale() {
        db.seedUnpaidOrder(1012L, BUYER_ID, "50.00");
        db.seedUsableCoupon(5012L, "CPN-FULL50", 9012L, "50.00");

        CouponApplyResponse fullDiscount =
                endpoint.applyCoupon(new ApplyCouponCmd(1012L, "CPN-FULL50", "idem-full-discount-01"));
        assertThat(fullDiscount.code()).isEqualTo("00000");
        assertThat(fullDiscount.payableAmount()).isEqualTo("0.00");

        // 30 元订单使用 40 元有效券：核销前识别超额面额并返回稳定拒绝码 A7107，持久化可重放拒绝回执，券与订单保持未变更
        db.seedUnpaidOrder(1013L, BUYER_ID, "30.00");
        db.seedUsableCoupon(5013L, "CPN-OVER40", 9013L, "40.00");
        int quotesBeforeOverDiscount = quoteInvocationCount.get();
        ApplyCouponCmd overDiscountCmd = new ApplyCouponCmd(1013L, "CPN-OVER40", "idem-over-discount-01");

        CouponApplyResponse overDiscountResp = endpoint.applyCoupon(overDiscountCmd);
        CouponApplyResponse overDiscountReplay = endpoint.applyCoupon(overDiscountCmd);

        assertThat(overDiscountResp.code()).isEqualTo("A7107");
        assertThat(overDiscountResp.orderId()).isNull();
        assertThat(overDiscountReplay).isEqualTo(overDiscountResp);
        assertThat(quoteInvocationCount.get()).isEqualTo(quotesBeforeOverDiscount + 1);

        PersistedCoupon untouchedCoupon = db.loadCoupon(5013L);
        assertThat(untouchedCoupon.status()).isEqualTo("UNUSED");
        assertThat(untouchedCoupon.orderId()).isNull();
        assertThat(untouchedCoupon.version()).isZero();

        PersistedOrder untouchedOrder = db.loadOrder(1013L);
        assertThat(untouchedOrder.status()).isEqualTo("UNPAID");
        assertThat(untouchedOrder.couponTemplateId()).isNull();
        assertThat(untouchedOrder.discountAmount()).isEqualByComparingTo("0.00");
        assertThat(untouchedOrder.payableAmount()).isEqualByComparingTo("30.00");
        assertThat(untouchedOrder.version()).isZero();

        PersistedIdempotency overDiscountIdem =
                db.loadIdempotency("idem-over-discount-01").orElseThrow();
        assertThat(overDiscountIdem.recordStatus()).isEqualTo("COMPLETED");
        assertThat(overDiscountIdem.outcomeType()).isEqualTo("REJECTED");
        assertThat(overDiscountIdem.errorCode()).isEqualTo("A7107");

        // 报价读取后、进入事务核销前券版本号发生变更：redeemIfUnusedAndUnexpired 返回 0 行，提交 A7101 拒绝回执
        db.seedUnpaidOrder(1014L, BUYER_ID, "100.00");
        db.seedUsableCoupon(5014L, "CPN-STALE15", 9014L, "15.00");
        OrderCouponEndpoint staleQuoteEndpoint = buildEndpointWithGateway(
                (t, b, c) -> Optional.of(new CouponQuote(5014L, 99L, 9014L, new BigDecimal("15.00"))));
        CouponApplyResponse staleResp =
                staleQuoteEndpoint.applyCoupon(new ApplyCouponCmd(1014L, "CPN-STALE15", "idem-stale-quote-01"));
        assertThat(staleResp.code()).isEqualTo("A7101");
        assertThat(db.loadCoupon(5014L).status()).isEqualTo("UNUSED");
    }
}
