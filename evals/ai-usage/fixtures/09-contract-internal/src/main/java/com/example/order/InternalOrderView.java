package com.example.order;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class InternalOrderView {
    private final boolean isPaid;
    private final List<String> labels;

    InternalOrderView(boolean isPaid, List<String> labels) {
        this.isPaid = isPaid;
        this.labels = Collections.unmodifiableList(new ArrayList<>(labels));
    }

    boolean isPaid() {
        return isPaid;
    }

    List<String> labels() {
        return labels;
    }
}
