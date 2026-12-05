package com.lingxiao.order.application;

import java.util.Optional;

/**
 * 订单用券持久幂等端口 [ARC-01][TXN-05]。由应用层声明、基础设施层基于数据库唯一约束实现。
 */
public interface IdempotencyRepository {

    /**
     * 在开启写事务前查询已提交的幂等回执；同键异参时抛出幂等参数冲突异常。
     *
     * @param tenantId 租户标识
     * @param buyerId 买家标识
     * @param idempotencyKey 幂等键
     * @param cmd 当前请求参数
     * @return 已提交的业务裁决回执；尚未提交时返回空
     */
    Optional<CouponApplyResult> findCommittedResult(
            Long tenantId, Long buyerId, String idempotencyKey, ApplyCouponCmd cmd);

    /**
     * 在当前写事务中尝试占用幂等键槽位。若唯一索引已存在同名记录则返回 {@code false}。
     *
     * @param tenantId 租户标识
     * @param buyerId 买家标识
     * @param idempotencyKey 幂等键
     * @param cmd 当前请求参数
     * @return 成功占用返回 {@code true}，已被其他请求占用返回 {@code false}
     */
    boolean tryClaimKey(Long tenantId, Long buyerId, String idempotencyKey, ApplyCouponCmd cmd);

    /**
     * 将本事务已占用的幂等记录更新为已完成状态并写入结果快照，必须校验恰好更新一行。
     *
     * @param tenantId 租户标识
     * @param buyerId 买家标识
     * @param idempotencyKey 幂等键
     * @param cmd 当前请求参数
     * @param result 最终业务裁决结果
     */
    void completeKey(Long tenantId, Long buyerId, String idempotencyKey, ApplyCouponCmd cmd, CouponApplyResult result);

    /**
     * 并发竞争败方退出自身回滚事务后，读取胜方已提交回执；若胜方仍在处理中则抛出可重试繁忙异常。
     *
     * @param tenantId 租户标识
     * @param buyerId 买家标识
     * @param idempotencyKey 幂等键
     * @param cmd 当前请求参数
     * @return 胜方已提交的业务裁决回执
     */
    CouponApplyResult loadCommittedOrThrowBusy(Long tenantId, Long buyerId, String idempotencyKey, ApplyCouponCmd cmd);
}
