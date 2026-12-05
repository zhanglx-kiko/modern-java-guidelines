package com.lingxiao.order.domain;

/**
 * 用户优惠券仓储端口 [ARC-01][TXN-04]。
 */
public interface UserCouponRepository {

    /**
     * 在单条 SQL 条件更新中校验归属、券实例、报价时的版本号、未使用状态与数据库当前时间有效期并原子核销。
     *
     * @param tenantId 租户标识
     * @param buyerId 买家标识
     * @param couponCode 优惠券码
     * @param orderId 绑定订单主键
     * @param quote 事务外获取的可用报价快照
     * @return 实际更新行数（单行期望为 1，条件不满足为 0）
     */
    int redeemIfUnusedAndUnexpired(Long tenantId, Long buyerId, String couponCode, Long orderId, CouponQuote quote);
}
