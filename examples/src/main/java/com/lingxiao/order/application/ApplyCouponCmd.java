package com.lingxiao.order.application;

import java.nio.charset.StandardCharsets;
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
        if (!isExactIdentifier(couponCode, MAX_CODE_LENGTH)) {
            throw new IllegalArgumentException("Invalid raw couponCode");
        }
        if (!isExactIdentifier(idempotencyKey, MAX_IDEMPOTENCY_KEY_LENGTH)) {
            throw new IllegalArgumentException("Invalid raw idempotencyKey");
        }
    }

    // 拒绝无法无损编码的孤立代理项，防止 JDBC 将不同标识符替换为同一字符。
    private static boolean isExactIdentifier(String value, int maxLength) {
        return value.length() <= maxLength
                && !value.isBlank()
                && value.equals(value.strip())
                && StandardCharsets.UTF_8.newEncoder().canEncode(value);
    }
}
