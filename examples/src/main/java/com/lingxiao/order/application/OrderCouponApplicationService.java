package com.lingxiao.order.application;

import com.lingxiao.order.domain.AuthenticatedBuyer;
import com.lingxiao.order.domain.BuyerAuthContext;
import com.lingxiao.order.domain.CouponQuote;
import com.lingxiao.order.domain.CouponQuoteGateway;
import com.lingxiao.order.domain.Order;
import com.lingxiao.order.domain.OrderErrorCode;
import com.lingxiao.order.domain.OrderRepository;
import com.lingxiao.order.domain.UserCouponRepository;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 订单用券应用编排服务（同库原子核销场景；跨服务远程核销须改走幂等预占 + Outbox 协议 [TXN-05]）。 */
@Service
public class OrderCouponApplicationService {

    private static final Logger log = LoggerFactory.getLogger(OrderCouponApplicationService.class);

    private final BuyerAuthContext buyerAuthContext;
    private final CouponQuoteGateway couponQuoteGateway;
    private final IdempotencyRepository idempotencyRepository;
    private final UserCouponRepository userCouponRepository;
    private final OrderRepository orderRepository;
    private final TransactionTemplate transactionTemplate;

    public OrderCouponApplicationService(
            BuyerAuthContext buyerAuthContext,
            CouponQuoteGateway couponQuoteGateway,
            IdempotencyRepository idempotencyRepository,
            UserCouponRepository userCouponRepository,
            OrderRepository orderRepository,
            TransactionTemplate transactionTemplate) {
        this.buyerAuthContext = buyerAuthContext;
        this.couponQuoteGateway = couponQuoteGateway;
        this.idempotencyRepository = idempotencyRepository;
        this.userCouponRepository = userCouponRepository;
        this.orderRepository = orderRepository;
        this.transactionTemplate = transactionTemplate;
    }

    /** 以当前买家身份用券；同键同参重放已提交的回执。 */
    public CouponApplyResult applyCoupon(ApplyCouponCmd cmd) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("applyCoupon must not run inside an outer transaction");
        }
        AuthenticatedBuyer buyer = buyerAuthContext.requireAuthenticatedBuyer();

        // 已核销的券不会再次获得报价，重试应先查首次提交的回执。
        Optional<CouponApplyResult> existing =
                idempotencyRepository.findCommittedResult(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd);
        if (existing.isPresent()) {
            return existing.get();
        }

        // 远程报价可能阻塞，必须在事务开始前完成。
        Optional<CouponQuote> quoteOpt =
                couponQuoteGateway.queryUsableQuote(buyer.tenantId(), buyer.buyerId(), cmd.couponCode());

        CouponApplyResult txResult = transactionTemplate.execute(status -> {
            assertActualTransactionActive();
            return quoteOpt.isPresent()
                    ? executeRedeemTx(status, buyer, cmd, quoteOpt.get())
                    : executeUnavailableTx(status, buyer, cmd);
        });
        if (txResult == null) {
            // 并发同键竞争败方：跳出当前事务快照后读取胜方已提交结果（仍处理中则抛可重试繁忙异常）
            return idempotencyRepository.loadCommittedOrThrowBusy(
                    buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd);
        }
        if (txResult instanceof CouponApplyResult.Applied applied) {
            log.info(
                    "Coupon applied after commit, orderId={}, discount={}",
                    applied.orderId(),
                    applied.discountAmount().toPlainString());
        } else if (txResult instanceof CouponApplyResult.Rejected rejected) {
            log.warn(
                    "Coupon apply rejected after commit, code={}, buyerId={}, orderId={}",
                    rejected.reason().code(),
                    buyer.buyerId(),
                    cmd.orderId());
        }
        return txResult;
    }

    private static void assertActualTransactionActive() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("TransactionTemplate must start an actual transaction");
        }
    }

    private @Nullable CouponApplyResult executeUnavailableTx(
            TransactionStatus status, AuthenticatedBuyer buyer, ApplyCouponCmd cmd) {
        if (!idempotencyRepository.tryClaimKey(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd)) {
            status.setRollbackOnly();
            return null;
        }
        return persistRejection(buyer, cmd, OrderErrorCode.COUPON_UNAVAILABLE);
    }

    private @Nullable CouponApplyResult executeRedeemTx(
            TransactionStatus status, AuthenticatedBuyer buyer, ApplyCouponCmd cmd, CouponQuote quote) {
        if (!idempotencyRepository.tryClaimKey(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd)) {
            status.setRollbackOnly();
            return null;
        }
        Optional<Order> orderOpt = orderRepository.findByIdAndBuyer(buyer.tenantId(), buyer.buyerId(), cmd.orderId());
        if (orderOpt.isEmpty()) {
            return persistRejection(buyer, cmd, OrderErrorCode.ORDER_NOT_FOUND);
        }
        Order order = orderOpt.get();
        if (!order.canApplyCoupon()) {
            return persistRejection(buyer, cmd, OrderErrorCode.ORDER_STATE_CONFLICT);
        }
        if (!order.canAcceptDiscount(quote.discountAmount())) {
            return persistRejection(buyer, cmd, OrderErrorCode.COUPON_AMOUNT_EXCEEDS_ORDER);
        }
        // 同码重发或报价后改价时，旧快照不能核销当前券。
        int rows = userCouponRepository.redeemIfUnusedAndUnexpired(
                buyer.tenantId(), buyer.buyerId(), cmd.couponCode(), order.getId(), quote);
        if (rows == 0) {
            return persistRejection(buyer, cmd, OrderErrorCode.COUPON_UNAVAILABLE);
        }
        if (rows != 1) {
            throw new IllegalStateException("Unexpected coupon update count: " + rows);
        }
        order.applyDiscount(quote.templateId(), quote.discountAmount());
        orderRepository.updateWithVersionOrThrow(order);

        CouponApplyResult.Applied applied =
                new CouponApplyResult.Applied(order.getId(), quote.discountAmount(), order.getPayableAmount());
        idempotencyRepository.completeKey(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd, applied);
        return applied;
    }

    private CouponApplyResult persistRejection(AuthenticatedBuyer buyer, ApplyCouponCmd cmd, OrderErrorCode errorCode) {
        CouponApplyResult.Rejected rejected = new CouponApplyResult.Rejected(errorCode);
        idempotencyRepository.completeKey(buyer.tenantId(), buyer.buyerId(), cmd.idempotencyKey(), cmd, rejected);
        return rejected;
    }
}
