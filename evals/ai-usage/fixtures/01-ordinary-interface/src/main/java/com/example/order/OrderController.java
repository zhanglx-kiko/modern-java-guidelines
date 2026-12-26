package com.example.order;

public final class OrderController {
    private final OrderQueryService service;

    public OrderController(OrderQueryService service) {
        this.service = service;
    }

    public OrderSummary get(String orderId) {
        return service.find(orderId);
    }
}
