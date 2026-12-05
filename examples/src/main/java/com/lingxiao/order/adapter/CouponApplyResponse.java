package com.lingxiao.order.adapter;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * 订单用券对外响应契约 [DOP-09][ERR-01][NUM-02]。跨进程仅暴露稳定字符串错误码与普通十进制金额文本。
 *
 * @param code 5 位定长响应码（{@code 00000} 表示成功）
 * @param message 面向调用方的脱敏提示
 * @param orderId 成功核销时的订单号
 * @param discountAmount 成功核销时的立减金额十进制字符串
 * @param payableAmount 成功核销时的实付金额十进制字符串
 */
public record CouponApplyResponse(
        String code,
        String message,
        @Nullable Long orderId,
        @Nullable String discountAmount,
        @Nullable String payableAmount) {

    public static final String SUCCESS_CODE = "00000";

    public CouponApplyResponse {
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(message, "message must not be null");
    }

    /** 构造核销成功响应。 */
    public static CouponApplyResponse success(Long orderId, String discountAmount, String payableAmount) {
        return new CouponApplyResponse(SUCCESS_CODE, "OK", orderId, discountAmount, payableAmount);
    }

    /** 构造预期业务拒绝或冲突响应。 */
    public static CouponApplyResponse rejected(String code, String userTip) {
        return new CouponApplyResponse(code, userTip, null, null, null);
    }
}
