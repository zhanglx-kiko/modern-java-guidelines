package com.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

public final class SmokeTest {
    @Test
    void defaultName() {
        assertEquals("guest", Names.defaultName());
    }
}
