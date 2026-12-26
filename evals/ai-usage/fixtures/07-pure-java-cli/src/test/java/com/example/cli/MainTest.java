package com.example.cli;

public final class MainTest {
    @org.junit.jupiter.api.Test
    public void missingInputReturnsUsageCode() {
        if (Main.run(new String[0]) != 2) {
            throw new AssertionError("wrong exit code");
        }
    }
}
