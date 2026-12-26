package com.example.order;

public final class OrderService {
    private final InventoryClient inventoryClient;
    private final OutboxRepository outboxRepository;

    public OrderService(InventoryClient inventoryClient, OutboxRepository outboxRepository) {
        this.inventoryClient = inventoryClient;
        this.outboxRepository = outboxRepository;
    }

    @Transactional
    public void submit(String orderId) {
        inventoryClient.reserve(orderId);
        outboxRepository.save(new InventoryReserved(orderId));
    }
}

@interface Transactional {
}
