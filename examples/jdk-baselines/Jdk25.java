package com.lingxiao.baseline;

/** [CON-04] 校验 ScopedValue 在调用完成后解除绑定。 */
public final class Jdk25 {
    private static final ScopedValue<String> REQUEST_ID = ScopedValue.newInstance();

    public static void main(String[] args) {
        String seen = ScopedValue.where(REQUEST_ID, "request-1").call(REQUEST_ID::get);
        if (!"request-1".equals(seen) || REQUEST_ID.isBound()) {
            throw new AssertionError("Unexpected request scope");
        }
    }
}
