package com.lingxiao.order.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * 交易订单聚合根 [ARC-02][AGT-05]。隐藏无语义 setter，通过具名领域方法维护金额与用券状态不变量。
 */
public final class Order {

    private static final int MONEY_SCALE = 2;

    private final Long id;
    private final Long tenantId;
    private final Long buyerId;
    private final BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payableAmount;
    private @Nullable Long couponTemplateId;
    private final OrderStatus status;
    private final long version;

    /**
     * 重建持久化订单聚合根快照（仅供仓储层还原使用；属性分组满足 [AGT-09] 参数上限）。
     *
     * @param identity 订单归属标识
     * @param pricing 订单金额与优惠快照
     * @param status 订单状态
     * @param version 当前乐观锁版本号
     */
    public Order(OrderIdentity identity, OrderPricing pricing, OrderStatus status, long version) {
        Objects.requireNonNull(identity, "identity must not be null");
        Objects.requireNonNull(pricing, "pricing must not be null");
        this.id = identity.orderId();
        this.tenantId = identity.tenantId();
        this.buyerId = identity.buyerId();
        this.totalAmount = pricing.totalAmount();
        this.discountAmount = pricing.discountAmount();
        this.payableAmount = pricing.payableAmount();
        this.couponTemplateId = pricing.couponTemplateId();
        this.status = Objects.requireNonNull(status, "status must not be null");
        if (version < 0) {
            throw new IllegalArgumentException("version must be non-negative");
        }
        this.version = version;
    }

    /** 订单归属标识值对象。 */
    public record OrderIdentity(Long orderId, Long tenantId, Long buyerId) {
        public OrderIdentity {
            Objects.requireNonNull(orderId, "orderId must not be null");
            Objects.requireNonNull(tenantId, "tenantId must not be null");
            Objects.requireNonNull(buyerId, "buyerId must not be null");
        }
    }

    /** 订单金额与已绑券快照值对象。 */
    public record OrderPricing(
            BigDecimal totalAmount,
            BigDecimal discountAmount,
            BigDecimal payableAmount,
            @Nullable Long couponTemplateId) {
        public OrderPricing {
            totalAmount = Objects.requireNonNull(totalAmount, "totalAmount must not be null")
                    .setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
            discountAmount = Objects.requireNonNull(discountAmount, "discountAmount must not be null")
                    .setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
            payableAmount = Objects.requireNonNull(payableAmount, "payableAmount must not be null")
                    .setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
            if (totalAmount.signum() < 0
                    || discountAmount.signum() < 0
                    || payableAmount.signum() < 0
                    || totalAmount.compareTo(discountAmount.add(payableAmount)) != 0) {
                throw new IllegalStateException("Inconsistent persisted order pricing");
            }
        }
    }

    /** 本例不叠加或替换优惠。仅待支付、无已有优惠且未绑券的订单允许用券。 */
    public boolean canApplyCoupon() {
        return status == OrderStatus.UNPAID && couponTemplateId == null && discountAmount.signum() == 0;
    }

    /** 校验优惠券立减面额是否为正数且不超过当前订单应付总额。 */
    public boolean canAcceptDiscount(BigDecimal rawDiscount) {
        Objects.requireNonNull(rawDiscount, "rawDiscount must not be null");
        BigDecimal normalized = rawDiscount.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
        return normalized.signum() > 0 && normalized.compareTo(payableAmount) <= 0;
    }

    /** 应用优惠券立减金额并重算应付金额。 */
    public void applyDiscount(Long templateId, BigDecimal rawDiscount) {
        Objects.requireNonNull(templateId, "templateId must not be null");
        Objects.requireNonNull(rawDiscount, "rawDiscount must not be null");
        if (!canApplyCoupon()) {
            throw new IllegalStateException("Order cannot apply coupon in state: " + status);
        }
        if (!canAcceptDiscount(rawDiscount)) {
            throw new IllegalArgumentException("Discount must be positive and not exceed payableAmount");
        }
        BigDecimal normalized = rawDiscount.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
        this.couponTemplateId = templateId;
        this.discountAmount = normalized;
        this.payableAmount = payableAmount.subtract(normalized);
    }

    public Long getId() {
        return id;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public Long getBuyerId() {
        return buyerId;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public BigDecimal getPayableAmount() {
        return payableAmount;
    }

    public @Nullable Long getCouponTemplateId() {
        return couponTemplateId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public long getVersion() {
        return version;
    }
}
