package com.lingxiao.baseline;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 过渡期 JDK 17 的 record 可与 JDK 11 白名单中的防御性拷贝配合使用。 */
public final class Jdk17 {
    sealed interface Selection permits SelectedOrders {}

    record SelectedOrders(List<String> ids) implements Selection {
        SelectedOrders {
            ids = List.copyOf(ids);
        }
    }

    public static void main(String[] args) {
        String input = """
                A
                B
                """;
        List<String> ids = new ArrayList<>(Arrays.stream(input.split("\n")).toList());
        Selection selection = new SelectedOrders(ids);
        ids.clear();
        int size = selection instanceof SelectedOrders orders ? orders.ids().size() : 0;
        String summary = switch (size) {
            case 0 -> "empty";
            case 1 -> "single";
            default -> "multiple";
        };
        if (!"multiple".equals(summary) || !selection.equals(new SelectedOrders(List.of("A", "B")))) {
            throw new AssertionError("Snapshot changed with its input");
        }
    }
}
