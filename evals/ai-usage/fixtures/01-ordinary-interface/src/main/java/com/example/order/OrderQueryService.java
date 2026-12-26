package com.example.order;

public final class OrderQueryService {
    public OrderSummary find(String orderId) {
        return new OrderSummary(orderId, "READY");
    }
}

record OrderSummary(String orderId, String status) {
}
