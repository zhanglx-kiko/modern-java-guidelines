package com.lingxiao.order.domain;

/** 订单域错误码枚举。跨进程响应仅序列化 code() 与 userTip() 字符串 [ERR-02][DOP-09]。 */
public enum OrderErrorCode {
    /** 优惠券不存在、已过期或已被核销；用户侧前置条件不满足，记 WARN。 */
    COUPON_UNAVAILABLE("A7101", "优惠券不存在或已不可用"),
    /** 订单不存在或非本人订单（统一提示防止遍历探测订单号），记 WARN。 */
    ORDER_NOT_FOUND("A7102", "订单不存在"),
    /** 订单当前状态不允许叠加优惠券（如已支付/已关闭或已用券），记 WARN。 */
    ORDER_STATE_CONFLICT("A7103", "当前订单状态不允许使用优惠券"),
    /** 订单在本次操作期间被并发更新。事务已回滚，调用方可用原幂等键重试。 */
    ORDER_VERSION_CONFLICT("A7104", "订单已更新，请重试"),
    /** 同一幂等键被用于不同订单或券码参数，违反幂等契约，记 WARN。 */
    IDEMPOTENCY_PARAMETER_MISMATCH("A7105", "幂等键已绑定其他请求参数"),
    /** 相同幂等键的并发请求正在执行中，调用方可稍后按原键重试，记 WARN。 */
    IDEMPOTENCY_IN_PROGRESS("A7106", "相同请求正在处理中，请稍后重试"),
    /** 优惠券立减面额超过当前订单应付总额，不满足订单用券金额条件，记 WARN。 */
    COUPON_AMOUNT_EXCEEDS_ORDER("A7107", "优惠券面额超过订单金额");

    private final String code;
    private final String userTip;

    OrderErrorCode(String code, String userTip) {
        this.code = code;
        this.userTip = userTip;
    }

    public String code() {
        return code;
    }

    public String userTip() {
        return userTip;
    }
}
