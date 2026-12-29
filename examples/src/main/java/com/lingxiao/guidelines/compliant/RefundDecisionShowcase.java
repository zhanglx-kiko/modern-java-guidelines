package com.lingxiao.guidelines.compliant;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/**
 * 退款审批示例。用 record 保存审批数据，用密封接口表示退款结果，并通过 switch 格式化每种结果。
 *
 * <p>对应手册中的 {@code [DOP-02]}、{@code [DOP-03]}、{@code [DOP-04]}、{@code [ERR-02]} 和 {@code [SEC-05]}。
 */
public final class RefundDecisionShowcase {

    /** 退款被驳回时返回的业务错误码和提示 [ERR-02]。 */
    public enum RefundRejectReason {
        /** 申请退款金额超过剩余可退金额。 */
        INSUFFICIENT_REFUNDABLE_AMOUNT("A7201", "可退金额不足"),
        /** 订单已超过售后退货有效期限。 */
        WINDOW_EXPIRED("A7202", "已超过售后退货有效期限");

        private final String code;
        private final String tip;

        RefundRejectReason(String code, String tip) {
            this.code = code;
            this.tip = tip;
        }

        public String code() {
            return code;
        }

        public String tip() {
            return tip;
        }
    }

    /** 一次审批 1 至 200 个退款申请。构造时复制申请编号，避免调用方随后修改该批次 [DOP-03]。 */
    public record BatchApproveCmd(String approvalRemark, List<Long> applyIds) {
        private static final int MAX_BATCH_SIZE = 200;

        public BatchApproveCmd {
            Objects.requireNonNull(approvalRemark, "approvalRemark must not be null");
            Objects.requireNonNull(applyIds, "applyIds must not be null");
            if (applyIds.isEmpty() || applyIds.size() > MAX_BATCH_SIZE) {
                throw new IllegalArgumentException("applyIds size must be in [1, 200]");
            }
            // EXPECT_OK: [DOP-03] 无此项诊断。List.copyOf(applyIds) 创建只读列表，保留构造时的申请编号。
            applyIds = List.copyOf(applyIds);
        }
    }

    /** 网关凭据的字符串表示隐藏应用密钥 [SEC-05]。 */
    public record GatewayCredential(String appId, String appSecret) {
        public GatewayCredential {
            Objects.requireNonNull(appId, "appId must not be null");
            Objects.requireNonNull(appSecret, "appSecret must not be null");
        }

        @Override
        public String toString() {
            return "GatewayCredential[appId=" + appId + ", appSecret=******]";
        }
    }

    /** 退款审批结果限定为通过、驳回或转人工审核三种 [DOP-04]。 */
    public sealed interface RefundDecision
            permits RefundDecision.Approved, RefundDecision.Rejected, RefundDecision.ManualReview {

        /** 退款已通过，返回退款单号与精确金额。 */
        record Approved(String refundNo, BigDecimal amount) implements RefundDecision {
            public Approved {
                Objects.requireNonNull(refundNo, "refundNo must not be null");
                Objects.requireNonNull(amount, "amount must not be null");
                amount = amount.setScale(2, RoundingMode.UNNECESSARY);
            }
        }

        /** 退款被驳回，返回驳回原因对应的错误码和提示。 */
        record Rejected(RefundRejectReason reason) implements RefundDecision {
            public Rejected {
                Objects.requireNonNull(reason, "reason must not be null");
            }
        }

        /** 退款已转人工审核，以工单号追踪。 */
        record ManualReview(String ticketId) implements RefundDecision {
            public ManualReview {
                Objects.requireNonNull(ticketId, "ticketId must not be null");
            }
        }
    }

    /** 将各类退款结果格式化为文本。新增结果类型时，编译器会指出缺少的分支 [DOP-04]。 */
    public String formatDecision(RefundDecision decision) {
        Objects.requireNonNull(decision, "decision must not be null");
        // EXPECT_OK: [DOP-04] 无此项诊断。switch 的三个分支覆盖 RefundDecision 的全部子类型。
        return switch (decision) {
            case RefundDecision.Approved(var no, var amt) -> "退款通过[" + no + "]，金额：" + amt.toPlainString();
            case RefundDecision.Rejected(var reason) -> "退款驳回[" + reason.code() + "]：" + reason.tip();
            case RefundDecision.ManualReview(var ticketId) -> "转人工审核，工单号：" + ticketId;
        };
    }
}
