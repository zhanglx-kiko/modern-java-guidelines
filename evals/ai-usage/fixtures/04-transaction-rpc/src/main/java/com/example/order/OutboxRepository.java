package com.example.order;

public interface OutboxRepository {
    void save(InventoryReserved event);
}

record InventoryReserved(String orderId) {
}
