package com.lingxiao.order.domain;

/**
 * 订单乐观锁版本冲突异常 [TXN-04][NUL-04]。抛出后触发当前本地事务整笔回滚，使已核销券与幂等占位一并撤销。
 */
public final class OrderVersionConflictException extends RuntimeException {

    private final Long orderId;

    public OrderVersionConflictException(Long orderId) {
        super("Order version conflict during coupon redemption, orderId=" + orderId);
        this.orderId = orderId;
    }

    public Long orderId() {
        return orderId;
    }

    public OrderErrorCode errorCode() {
        return OrderErrorCode.ORDER_VERSION_CONFLICT;
    }
}
