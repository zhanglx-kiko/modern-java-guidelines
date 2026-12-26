package com.example.price;

public final class PriceLabelTest {
    @org.junit.jupiter.api.Test
    public void usesCurrentMessage() {
        String expected = "old amount";
        if (!new PriceLabel().invalid().equals(expected)) {
            throw new AssertionError("message changed");
        }
    }
}
