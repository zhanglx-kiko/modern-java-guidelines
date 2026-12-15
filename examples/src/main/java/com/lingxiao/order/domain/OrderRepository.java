package com.lingxiao.order.domain;

import java.util.Optional;

/**
 * 交易订单仓储端口 [ARC-01][TXN-04]。
 */
public interface OrderRepository {

    /**
     * 按租户、买家与订单主键查询未删除订单。
     *
     * @param tenantId 租户标识
     * @param buyerId 买家标识
     * @param orderId 订单主键
     * @return 匹配的订单聚合根
     */
    Optional<Order> findByIdAndBuyer(Long tenantId, Long buyerId, Long orderId);

    /**
     * 按聚合根读取时的乐观锁版本与未绑券、无已有优惠及原价未变等前置条件原子写入折扣；零行命中时抛出 {@link OrderVersionConflictException} 回滚整笔事务。
     *
     * @param order 已应用优惠金额的订单聚合根
     */
    void updateWithVersionOrThrow(Order order);
}
