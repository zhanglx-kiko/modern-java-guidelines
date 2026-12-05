package com.lingxiao.guidelines.arch.fixtures.adapter.web;

import java.util.List;

/**
 * 用于验证 ArchUnit {@code [COL-09]} 规则的在线 Web 链路反例夹具（应被检出违规）。
 */
public final class OnlineWebParallelViolationFixture {

    private OnlineWebParallelViolationFixture() {}

    public static long countNonBlankTokensOnWebThread(List<String> tokens) {
        return tokens.parallelStream().filter(token -> !token.isBlank()).count();
    }
}
