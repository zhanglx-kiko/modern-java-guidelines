package com.lingxiao.baseline;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;

/** [COL-04] [NUM-02] 定长视图和无舍入的标度转换。 */
public final class Jdk8 {
    public static void main(String[] args) {
        String[] names = {"one"};
        List<String> view = Arrays.asList(names);
        view.set(0, "two");
        if (!"two".equals(names[0]) || view.remove("one")) {
            throw new AssertionError("Unexpected fixed-size view behavior");
        }
        BigDecimal amount = new BigDecimal("1.230").setScale(2, RoundingMode.UNNECESSARY);
        if (!"1.23".equals(amount.toPlainString())) {
            throw new AssertionError("Unexpected amount");
        }
    }
}
