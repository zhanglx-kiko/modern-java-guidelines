package com.example.text;

import java.util.List;

public final class TextSummary {
    private final List<String> values;

    public TextSummary(List<String> values) {
        this.values = List.copyOf(values);
    }

    public List<String> values() {
        return values;
    }
}
