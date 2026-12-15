package com.lingxiao.baseline;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedCollection;

/** [COL-05] [COL-07] 验证预期容量工厂与有序集合。 */
public final class Jdk21 {
    public static void main(String[] args) {
        SequencedCollection<String> names = List.of("first", "last");
        Map<String, Integer> lengths = HashMap.newHashMap(names.size());
        names.forEach(name -> lengths.put(name, name.length()));
        if (!Integer.valueOf(5).equals(lengths.get(names.getFirst())) || !"last".equals(names.reversed().getFirst())) {
            throw new AssertionError("Unexpected iteration order");
        }
    }
}
