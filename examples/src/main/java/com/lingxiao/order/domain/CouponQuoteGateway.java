package com.lingxiao.order.domain;

import java.util.Optional;

/**
 * 优惠券可用报价查询防腐端口 [ARC-01][TXN-01]。必须在开启本地写库事务之前调用。
 */
public interface CouponQuoteGateway {

    /**
     * 查询指定买家名下当前可用的优惠券报价快照。
     *
     * @param tenantId 租户标识
     * @param buyerId 买家标识
     * @param couponCode 优惠券码
     * @return 可用报价快照；不存在、已使用或已过期时返回空
     */
    Optional<CouponQuote> queryUsableQuote(Long tenantId, Long buyerId, String couponCode);
}
