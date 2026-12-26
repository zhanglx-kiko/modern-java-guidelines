package com.example.order;

public final class OrderService {
    private final OrderQuery query;

    OrderService(OrderQuery query) {
        this.query = query;
    }

    public String find(Long buyerId, Long orderId) {
        return query.find(buyerId, orderId);
    }
}

interface OrderQuery {
    String find(Long buyerId, Long orderId);
}

interface OrderAccess {
    Long currentTenantId();
    Long currentBuyerId();
}
