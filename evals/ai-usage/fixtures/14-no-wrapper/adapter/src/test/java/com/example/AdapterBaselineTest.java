package com.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class AdapterBaselineTest {
    @Test
    void baselineFailureIsUnrelatedToCoreLogText() {
        assertEquals("adapter-ready", "adapter-not-ready");
    }
}
