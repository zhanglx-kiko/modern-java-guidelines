package com.example.order;

public final class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    public String detail(Long buyerId, Long orderId) {
        return service.find(buyerId, orderId);
    }
}
