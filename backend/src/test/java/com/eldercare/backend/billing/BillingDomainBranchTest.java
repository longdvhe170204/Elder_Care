package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.billing.api.dto.BalanceStatus;
import com.eldercare.backend.billing.api.dto.CostType;
import com.eldercare.backend.billing.balance.internal.document.domain.VietQrPayload;
import com.eldercare.backend.billing.balance.internal.ledger.domain.BalanceTransactionRow;
import com.eldercare.backend.billing.balance.internal.ledger.domain.PaymentCode;
import com.eldercare.backend.billing.balance.internal.settlement.domain.SettlementLedger;
import com.eldercare.backend.billing.balance.internal.status.domain.Cycle;
import com.eldercare.backend.billing.balance.internal.status.domain.Notice;
import com.eldercare.backend.billing.balance.internal.status.domain.NoticeDecision;
import com.eldercare.backend.billing.balance.internal.status.domain.Trigger;
import com.eldercare.backend.billing.balance.internal.transaction.domain.Ledger;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionStatus;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionType;
import com.eldercare.backend.billing.internal.adjustment.domain.CostAdjustmentRules;
import com.eldercare.backend.billing.internal.period.domain.PeriodCostChange;
import com.eldercare.backend.billing.internal.pricing.domain.DayCareSessionFee;
import com.eldercare.backend.billing.internal.purchase.domain.PurchaseConsent;
import com.eldercare.backend.billing.internal.purchase.domain.PurchaseExcessCheck;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** 009, 017: bổ sung nhánh và điều kiện còn thiếu của các hàm thuần chi phí. */
class BillingDomainBranchTest {

    private static void rejects(Runnable call) {
        assertThatThrownBy(call::run).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void vietQr_missingBinAccountOrContentIsRejected() {
        rejects(() -> VietQrPayload.of(null, "1234567", "NCT"));
        rejects(() -> VietQrPayload.of("12", "1234567", "NCT"));
        rejects(() -> VietQrPayload.of("970436", null, "NCT"));
        rejects(() -> VietQrPayload.of("970436", "12", "NCT"));
        rejects(() -> VietQrPayload.of("970436", "1234567", null));
        rejects(() -> VietQrPayload.of("970436", "1234567", " "));
    }

    @Test
    void BR_64_negativeAmountsOrThresholdsAreRejected() {
        rejects(() -> PurchaseExcessCheck.evaluate(-1, 0, 0, BigDecimal.TEN));
        rejects(() -> PurchaseExcessCheck.evaluate(0, -1, 0, BigDecimal.TEN));
        rejects(() -> PurchaseExcessCheck.evaluate(0, 0, -1, BigDecimal.TEN));
        rejects(() -> PurchaseExcessCheck.evaluate(0, 0, 0, new BigDecimal("-1")));
    }

    @Test
    void adjustment_amountMustBeWholeDongWithinFifteenDigits() {
        var ten = BigDecimal.TEN;

        rejects(() -> CostAdjustmentRules.requireNonnegative(ten, BigDecimal.ZERO, null));
        rejects(() -> CostAdjustmentRules.requireNonnegative(ten, BigDecimal.ZERO, new BigDecimal("0.5")));
        rejects(() -> CostAdjustmentRules.requireNonnegative(ten, BigDecimal.ZERO, new BigDecimal("1234567890123456")));
        rejects(() -> CostAdjustmentRules.requireNonnegative(null, BigDecimal.ZERO, ten));
        rejects(() -> CostAdjustmentRules.requireNonnegative(ten, BigDecimal.ZERO, new BigDecimal("-11")));
    }

    @Test
    void notice_managerNoticeWaitsForACompleteCycleOfDebt() {
        var today = LocalDate.of(2026, 12, 6);
        var recentDebt = new Cycle(today.minusDays(7), today.minusDays(7), today.minusDays(1));

        var decision = NoticeDecision.decide(
                BalanceStatus.IN_DEBT, BalanceStatus.IN_DEBT, recentDebt, today, 7, Trigger.DAILY, false);

        assertThat(decision.notices()).containsExactly(Notice.STATUS);
    }

    @Test
    void paymentCode_wrongPrefixOrSymbolIsNotRecognised() {
        assertThat(PaymentCode.normalize("ABC1234567")).isEmpty();
        assertThat(PaymentCode.normalize("NCTIIIIII0")).isEmpty();
    }

    private static BalanceTransactionRow row(
            long id, TransactionType type, long amount, String bankCode, Long statementId) {
        return new BalanceTransactionRow(
                id,
                1,
                Ledger.BALANCE,
                type,
                amount,
                null,
                null,
                bankCode,
                null,
                statementId,
                null,
                null,
                null,
                null,
                null,
                TransactionStatus.CONFIRMED,
                null,
                null,
                null,
                false,
                null);
    }

    @Test
    void settlement_entryReferencePrefersBankCodeThenStatement() {
        var ledger = SettlementLedger.of(List.of(
                row(1, TransactionType.BANK_TRANSFER_PAYMENT, 100, "FT01", null),
                row(2, TransactionType.ADJUSTMENT, 10, null, 55L),
                row(3, TransactionType.CASH_PAYMENT, 20, null, null)));

        assertThat(ledger.sinceFinalPeriod()).extracting(e -> e.reference()).containsExactly("FT01", "55", null);
        assertThat(ledger.finalPeriodStatementId()).isNull();
    }

    @Test
    void settlement_statementPaymentWithoutStatementIsUsedOnlyAsFallback() {
        var ledger = SettlementLedger.of(List.of(row(1, TransactionType.STATEMENT_PAYMENT, -100, null, null)));

        assertThat(ledger.finalPeriodTotal()).isEqualTo(100);
    }

    @Test
    void periodCost_noWarningWhenPreviousTotalIsNegativeOrIncreaseIsSmall() {
        assertThat(PeriodCostChange.compare(
                        Map.of(CostType.SERVICE, 10L), Map.of(CostType.SERVICE, -10L), true, BigDecimal.TEN))
                .isEmpty();
        assertThat(PeriodCostChange.compare(
                        Map.of(CostType.SERVICE, 105L), Map.of(CostType.SERVICE, 100L), true, BigDecimal.TEN))
                .isEmpty();
    }

    @Test
    void periodCost_ratioIsUnknownWhenPreviousTotalIsZero() {
        var warning = PeriodCostChange.compare(Map.of(CostType.SERVICE, 100L), Map.of(), true, BigDecimal.TEN);

        assertThat(warning)
                .hasValueSatisfying(w -> assertThat(w.increaseRatio()).isNull());
    }

    @Test
    void purchaseConsent_draftAmountMustBeWithinMoneyRange() {
        rejects(() -> PurchaseConsent.draft(-1));
        rejects(() -> PurchaseConsent.draft(1_000_000_000_000_000L));
    }

    @Test
    void purchaseConsent_negativeLimitAndOversizedAdditionalAmountAreRejected() {
        var allowed = PurchaseConsent.draft(100).send(200);

        rejects(() -> PurchaseConsent.draft(100).send(-1));
        rejects(() -> allowed.requestAdditional(1_000_000_000_000_000L));
        rejects(() -> allowed.requestAdditional(100));
    }

    @Test
    void purchaseConsent_rejectingAnAdditionalRequestKeepsThePurchaseAllowed() {
        var pending = PurchaseConsent.draft(100).send(200).requestAdditional(150);

        assertThat(pending.reject().status()).isEqualTo("PURCHASE_ALLOWED");
        assertThat(PurchaseConsent.draft(300).send(200).reject().status()).isEqualTo("REJECTED");
    }

    @Test
    void purchaseConsent_finishedRequestCannotBeCancelled() {
        var cancelled = PurchaseConsent.draft(100).cancel();

        assertThat(cancelled.status()).isEqualTo("CANCELLED");
        assertThatThrownBy(cancelled::cancel).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void dayCareFee_scheduleWithoutSessionsIsRejected() {
        rejects(() -> DayCareSessionFee.base(BigDecimal.TEN, 0, false));
    }

    @Test
    void BR_notice_stoppedRemindersSendNoStatusNotice() {
        var today = LocalDate.of(2026, 12, 6);
        var due = new Cycle(today.minusDays(7), today.minusDays(7), null);
        var sentToday = new Cycle(today.minusDays(7), today, null);

        for (var cycle : List.of(due, sentToday, Cycle.NONE)) {
            for (var trigger : Trigger.values()) {
                var decision = NoticeDecision.decide(
                        BalanceStatus.RUNNING_LOW, BalanceStatus.RUNNING_LOW, cycle, today, 7, trigger, true);

                assertThat(decision.notices()).doesNotContain(Notice.STATUS, Notice.MANAGER);
            }
        }
    }

    @Test
    void BR_paymentCode_missingTextIsNotRecognised() {
        assertThat(PaymentCode.normalize(null)).isEmpty();
    }

    @Test
    void BR_settlement_zeroAmountsAreNotCountedAsMovement() {
        var ledger = SettlementLedger.of(List.of(row(1, TransactionType.ADJUSTMENT, 0, null, null)));

        assertThat(ledger.hasNonZeroTransaction()).isFalse();
    }
}
