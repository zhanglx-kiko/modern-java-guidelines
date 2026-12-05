package com.lingxiao.order.application;

import java.util.Objects;

/** 申请使用优惠券命令。操作者真实身份由服务端可信认证上下文提供。 */
public record ApplyCouponCmd(Long orderId, String couponCode, String idempotencyKey) {
    private static final int MAX_CODE_LENGTH = 64;
    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 64;

    public ApplyCouponCmd {
        Objects.requireNonNull(orderId, "orderId must not be null");
        Objects.requireNonNull(couponCode, "couponCode must not be null");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey must not be null");
        if (orderId <= 0) {
            throw new IllegalArgumentException("orderId must be positive");
        }
        if (couponCode.isBlank() || couponCode.length() > MAX_CODE_LENGTH || !couponCode.equals(couponCode.strip())) {
            throw new IllegalArgumentException("Invalid raw couponCode");
        }
        if (idempotencyKey.isBlank()
                || idempotencyKey.length() > MAX_IDEMPOTENCY_KEY_LENGTH
                || !idempotencyKey.equals(idempotencyKey.strip())) {
            throw new IllegalArgumentException("Invalid raw idempotencyKey");
        }
    }
}
