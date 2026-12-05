package com.lingxiao.order.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * 事务外读取的优惠券可用报价快照 [TXN-04][DOP-03]。
 *
 * @param couponId 券实例唯一主键
 * @param couponVersion 报价读取时的券记录乐观锁版本号
 * @param templateId 券模板标识
 * @param discountAmount 精确到分的固定立减面额
 */
public record CouponQuote(Long couponId, long couponVersion, Long templateId, BigDecimal discountAmount) {

    private static final int MONEY_SCALE = 2;

    public CouponQuote {
        Objects.requireNonNull(couponId, "couponId must not be null");
        Objects.requireNonNull(templateId, "templateId must not be null");
        Objects.requireNonNull(discountAmount, "discountAmount must not be null");
        if (couponId <= 0 || templateId <= 0 || couponVersion < 0) {
            throw new IllegalArgumentException("couponId, templateId and couponVersion must be valid");
        }
        discountAmount = discountAmount.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
        if (discountAmount.signum() <= 0) {
            throw new IllegalArgumentException("discountAmount must be positive");
        }
    }
}
