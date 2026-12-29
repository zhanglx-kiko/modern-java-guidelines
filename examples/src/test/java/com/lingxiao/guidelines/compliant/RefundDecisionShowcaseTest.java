package com.lingxiao.guidelines.compliant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.lingxiao.guidelines.compliant.RefundDecisionShowcase.BatchApproveCmd;
import com.lingxiao.guidelines.compliant.RefundDecisionShowcase.GatewayCredential;
import com.lingxiao.guidelines.compliant.RefundDecisionShowcase.RefundDecision;
import com.lingxiao.guidelines.compliant.RefundDecisionShowcase.RefundRejectReason;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RefundDecisionShowcaseTest {
    private final RefundDecisionShowcase showcase = new RefundDecisionShowcase();

    @Test
    void shouldShowPlainAmountWhenRefundIsApproved() {
        var decision = new RefundDecision.Approved("refund-example", new BigDecimal("1E+2"));

        assertEquals(2, decision.amount().scale());
        assertEquals("退款通过[refund-example]，金额：100.00", showcase.formatDecision(decision));
        assertThrows(
                ArithmeticException.class,
                () -> new RefundDecision.Approved("refund-too-precise", new BigDecimal("1.001")));
    }

    @Test
    void shouldShowReasonCodeAndTipWhenRefundIsRejected() {
        var insufficient = new RefundDecision.Rejected(RefundRejectReason.INSUFFICIENT_REFUNDABLE_AMOUNT);
        var expired = new RefundDecision.Rejected(RefundRejectReason.WINDOW_EXPIRED);

        assertEquals("退款驳回[A7201]：可退金额不足", showcase.formatDecision(insufficient));
        assertEquals("退款驳回[A7202]：已超过售后退货有效期限", showcase.formatDecision(expired));
    }

    @Test
    void shouldShowTicketIdWhenManualReviewIsRequired() {
        var decision = new RefundDecision.ManualReview("ticket-example");

        assertEquals("转人工审核，工单号：ticket-example", showcase.formatDecision(decision));
    }

    @SuppressWarnings("NullAway")
    @Test
    void shouldRejectNullTicketId() {
        // Deliberate invalid input to verify the record constructor's runtime guard.
        assertThrows(NullPointerException.class, () -> new RefundDecision.ManualReview(null));
    }

    @Test
    void shouldKeepImmutableSnapshotWhenBatchApprovalIsCreated() {
        var sourceIds = new ArrayList<>(List.of(1L, 2L));
        var command = new BatchApproveCmd("已核对申请", sourceIds);

        sourceIds.clear();

        assertEquals(List.of(1L, 2L), command.applyIds());
        assertThrows(
                UnsupportedOperationException.class, () -> command.applyIds().add(3L));
    }

    @Test
    void shouldKeepAppIdAndMaskSecretWhenCredentialIsPrinted() {
        var credential = new GatewayCredential("example-app", "<example-secret>");

        assertEquals("GatewayCredential[appId=example-app, appSecret=******]", credential.toString());
    }
}
