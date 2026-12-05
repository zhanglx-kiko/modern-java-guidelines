package com.lingxiao.order.domain;

import java.util.Objects;

/**
 * 幂等协议冲突或并发处理中异常 [TXN-05][ERR-02]。
 */
public final class IdempotencyConflictException extends RuntimeException {

    private final OrderErrorCode errorCode;

    public IdempotencyConflictException(OrderErrorCode errorCode, String message) {
        super(message);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
    }

    public OrderErrorCode errorCode() {
        return errorCode;
    }
}
