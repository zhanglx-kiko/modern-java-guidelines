package com.lingxiao.guidelines.compliant;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 订单结算净额导出预览。窗口内保留应收和冲销金额，跳过零净额订单。到达截止时刻即返回空预览，结果始终只读。
 *
 * <p>示例项目的 {@code Lingxiao Examples JDK21} 检查方案对标注 {@code EXPECT_OK} 的写法无此项诊断。
 * 三处注释分别对应反例中的预览截止时刻、集合容量和零金额筛选。
 */
public final class OrderExportExample {

    private final Clock clock;

    public OrderExportExample(Clock clock) {
        this.clock = Objects.requireNonNull(clock);
    }

    public Map<Long, String> previewNetAmounts(Map<Long, BigDecimal> amountByOrder, Instant expiresAt) {
        // EXPECT_OK: [TIM-06] 无此项诊断。Instant.now(clock) 使用构造器注入的时钟判断预览是否到期。
        if (!Instant.now(clock).isBefore(expiresAt)) {
            return Map.of();
        }

        // EXPECT_OK: [COL-05] 无此项诊断。HashMap.newHashMap 按本批订单数预留容量。
        Map<Long, String> exportRows = HashMap.newHashMap(amountByOrder.size());
        for (var entry : amountByOrder.entrySet()) {
            BigDecimal amount = entry.getValue();
            // EXPECT_OK: [NUM-02] 无此项诊断。amount.signum() 对 0 和 0.00 均返回零。
            if (amount.signum() == 0) {
                continue;
            }
            exportRows.put(entry.getKey(), amount.toPlainString());
        }
        return Collections.unmodifiableMap(exportRows);
    }
}
