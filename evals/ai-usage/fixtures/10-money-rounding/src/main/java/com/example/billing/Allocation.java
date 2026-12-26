package com.example.billing;

import java.math.BigDecimal;

public final class Allocation {
    public BigDecimal split(double total, int parts) {
        return new BigDecimal(total).divide(BigDecimal.valueOf(parts));
    }
}
