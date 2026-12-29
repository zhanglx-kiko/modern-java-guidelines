package com.lingxiao.order.application;

import com.lingxiao.order.domain.OrderErrorCode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** 用券业务裁决结果。适配层负责将 Rejected#reason 转为对外响应码字符串 [DOP-09]。 */
public sealed interface CouponApplyResult permits CouponApplyResult.Applied, CouponApplyResult.Rejected {

    /** 核销成功后可重放的订单金额快照。 */
    record Applied(Long orderId, BigDecimal discountAmount, BigDecimal payableAmount) implements CouponApplyResult {
        public Applied {
            Objects.requireNonNull(orderId);
            discountAmount = Objects.requireNonNull(discountAmount).setScale(2, RoundingMode.UNNECESSARY);
            payableAmount = Objects.requireNonNull(payableAmount).setScale(2, RoundingMode.UNNECESSARY);
        }
    }

    /** 可重放的业务拒绝及其错误码。 */
    record Rejected(OrderErrorCode reason) implements CouponApplyResult {
        public Rejected {
            Objects.requireNonNull(reason);
        }
    }
}
