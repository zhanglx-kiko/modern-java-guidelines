package com.lingxiao.order.adapter;

import com.lingxiao.order.application.ApplyCouponCmd;
import com.lingxiao.order.application.CouponApplyResult;
import com.lingxiao.order.application.OrderCouponApplicationService;
import com.lingxiao.order.domain.IdempotencyConflictException;
import com.lingxiao.order.domain.OrderErrorCode;
import com.lingxiao.order.domain.OrderVersionConflictException;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 订单用券接口适配入口 [ARC-01][DOP-04][ERR-01][ERR-03][LOG-03]。
 *
 * <p>负责将应用层密封结果代数类型及事务回滚后抛出的并发冲突异常统一转换为对外稳定响应契约，按 A 类事件记 {@code WARN} 日志。
 */
public class OrderCouponEndpoint {

    private static final Logger log = LoggerFactory.getLogger(OrderCouponEndpoint.class);

    private final OrderCouponApplicationService applicationService;

    public OrderCouponEndpoint(OrderCouponApplicationService applicationService) {
        this.applicationService = Objects.requireNonNull(applicationService, "applicationService must not be null");
    }

    /**
     * 处理订单用券请求。
     *
     * @param cmd 客户端用券命令
     * @return 对外脱敏响应体
     */
    public CouponApplyResponse applyCoupon(ApplyCouponCmd cmd) {
        try {
            CouponApplyResult result = applicationService.applyCoupon(cmd);
            return switch (result) {
                case CouponApplyResult.Applied(var orderId, var discount, var payable) ->
                    CouponApplyResponse.success(orderId, discount.toPlainString(), payable.toPlainString());
                case CouponApplyResult.Rejected(var reason) ->
                    CouponApplyResponse.rejected(reason.code(), reason.userTip());
            };
        } catch (OrderVersionConflictException ex) {
            OrderErrorCode errorCode = ex.errorCode();
            log.warn("Order version conflict rolled back cleanly, code={}, orderId={}", errorCode.code(), ex.orderId());
            return CouponApplyResponse.rejected(errorCode.code(), errorCode.userTip());
        } catch (IdempotencyConflictException ex) {
            OrderErrorCode errorCode = ex.errorCode();
            log.warn("Idempotency conflict on applyCoupon, code={}, orderId={}", errorCode.code(), cmd.orderId());
            return CouponApplyResponse.rejected(errorCode.code(), errorCode.userTip());
        }
    }
}
