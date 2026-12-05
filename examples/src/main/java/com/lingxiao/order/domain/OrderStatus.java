package com.lingxiao.order.domain;

/**
 * 订单生命周期状态机枚举 [CMT-01][DOP-09]。
 */
public enum OrderStatus {
    /** 待支付状态；尚未绑定优惠券时允许核销用券，后续可流转为 PAID 或 CLOSED。 */
    UNPAID,
    /** 已支付终态；不允许再次叠加或变更优惠券。 */
    PAID,
    /** 已关单终态；不允许核销优惠券。 */
    CLOSED
}
