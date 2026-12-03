package com.lingxiao.guidelines.violations;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 订单结算净额导出预览反例。可与 {@link com.lingxiao.guidelines.compliant.OrderExportExample} 对照时间判断、集合容量和零金额筛选。
 *
 * <p>示例项目的 {@code Lingxiao Examples JDK21} 检查方案已为本文件启用业务时间检查。使用通用方案时，请按业务范围启用。
 */
public final class OrderExportViolations {

    public Map<Long, String> previewNetAmounts(Map<Long, BigDecimal> amountByOrder, Instant expiresAt) {
        // SCOPE_WARNING: [TIM-06] 预期警告。将 Instant.now() 改为 Instant.now(clock)，传入固定时钟即可测试截止时刻。
        if (!Instant.now().isBefore(expiresAt)) {
            return Map.of();
        }

        // EXPECT_ERROR + NO_QUICK_FIX: [COL-05] 预期错误。请手动改为 HashMap.newHashMap(amountByOrder.size())。
        Map<Long, String> exportRows = new HashMap<>(amountByOrder.size());
        for (var entry : amountByOrder.entrySet()) {
            BigDecimal amount = entry.getValue();
            // EXPECT_ERROR: [NUM-02] 预期错误。equals 会让 0.00 被错误导出。使用 amount.signum() == 0 可识别不同标度的零。
            if (amount.equals(BigDecimal.ZERO)) {
                continue;
            }
            exportRows.put(entry.getKey(), amount.toPlainString());
        }
        return Collections.unmodifiableMap(exportRows);
    }
}
