package com.lingxiao.order.domain;

import java.util.Objects;

/**
 * 服务端可信安全上下文解析出的当前认证买家身份 [SEC-06]。
 *
 * @param tenantId 租户主键（正整数）
 * @param buyerId 买家主键（正整数）
 */
public record AuthenticatedBuyer(Long tenantId, Long buyerId) {

    public AuthenticatedBuyer {
        Objects.requireNonNull(tenantId, "tenantId must not be null");
        Objects.requireNonNull(buyerId, "buyerId must not be null");
        if (tenantId <= 0 || buyerId <= 0) {
            throw new IllegalArgumentException("tenantId and buyerId must be positive");
        }
    }
}
