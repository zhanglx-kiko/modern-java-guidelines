package com.lingxiao.guidelines.arch.fixtures.adapter.batch;

import java.util.List;

/**
 * 用于验证 ArchUnit {@code [COL-09]} 规则范围边界的离线批处理对照夹具（不应被在线规则误拦）。
 */
public final class OfflineBatchParallelControlFixture {

    private OfflineBatchParallelControlFixture() {}

    public static long summarizeOfflineBatchIds(List<Long> orderIds) {
        return orderIds.parallelStream().filter(id -> id > 0).count();
    }
}
