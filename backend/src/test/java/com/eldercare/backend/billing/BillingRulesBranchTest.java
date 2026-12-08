package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.admission.api.dto.PostDeathItemStatus;
import com.eldercare.backend.billing.api.dto.CostType;
import com.eldercare.backend.billing.balance.internal.settlement.domain.SettlementConditions;
import com.eldercare.backend.billing.balance.internal.settlement.domain.SettlementRules;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionChecks;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionType;
import com.eldercare.backend.billing.internal.item.domain.CostItemSelection;
import com.eldercare.backend.billing.internal.pricing.domain.BillingPeriod;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.UnmetCondition;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** FR-011, FR-015 (010), FR-011, FR-014, FR-023, FR-024, FR-034 (017): nhánh của các quy tắc thuần của chi phí và số dư. */
class BillingRulesBranchTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    // ---- chọn khoản chi phí --------------------------------------------------------------------------------------

    @Test
    void costItemSelection_needsExactlyOneOfIdsOrFilter() {
        var filter = new CostItemSelection.Filter(5L, CostType.SERVICE, null, null);

        assertThatThrownBy(() -> new CostItemSelection(null, null)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> new CostItemSelection(List.of(), null)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> new CostItemSelection(List.of(1L), filter)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> new CostItemSelection(Arrays.asList(1L, null), null))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> new CostItemSelection(List.of(0L), null)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> new CostItemSelection(List.of(-3L), null)).isInstanceOf(BusinessException.class);
    }

    @Test
    void costItemSelection_aFilterNeedsAStatement() {
        assertThatThrownBy(() -> new CostItemSelection(null, new CostItemSelection.Filter(null, null, null, null)))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> new CostItemSelection(List.of(), new CostItemSelection.Filter(0L, null, null, null)))
                .isInstanceOf(BusinessException.class);

        var byFilter = new CostItemSelection(null, new CostItemSelection.Filter(5L, null, null, null));

        assertThat(byFilter.itemIds()).isEmpty();
        assertThat(byFilter.individual()).isFalse();
    }

    @Test
    void costItemSelection_idsAreDistinctSortedAndOneIdIsIndividual() {
        var many = new CostItemSelection(List.of(9L, 3L, 9L, 5L), null);
        var one = new CostItemSelection(List.of(4L), null);

        assertThat(many.itemIds()).containsExactly(3L, 5L, 9L);
        assertThat(many.individual()).isFalse();
        assertThat(one.individual()).isTrue();
    }

    // ---- điều kiện giao dịch -------------------------------------------------------------------------------------

    private static TransactionChecks.Facts facts(
            TransactionType type,
            long amount,
            long balance,
            long deposit,
            long unfinalized,
            boolean finalStatus,
            Boolean representative,
            TransactionType original) {
        return new TransactionChecks.Facts(
                type, amount, balance, deposit, unfinalized, finalStatus, representative, original);
    }

    private static List<String> codes(TransactionChecks.Facts facts) {
        return TransactionChecks.unmet(facts).stream().map(UnmetCondition::code).toList();
    }

    @Test
    void transactionChecks_aRefundIsLimitedByTheBalanceThenByUnfinalizedCosts() {
        // vượt số dư
        assertThat(codes(facts(TransactionType.REFUND, -500, 400, 0, 0, true, null, null)))
                .containsExactly(TransactionChecks.BALANCE_EXCEEDED);
        // số tiền không dương cũng không hợp lệ
        assertThat(codes(facts(TransactionType.REFUND, 0, 400, 0, 0, true, null, null)))
                .containsExactly(TransactionChecks.BALANCE_EXCEEDED);
        // trong số dư nhưng vượt số dư trừ chi phí chưa chốt
        assertThat(codes(facts(TransactionType.REFUND, -300, 400, 0, 200, false, null, null)))
                .containsExactly(TransactionChecks.REFUND_LIMIT_EXCEEDED);
        // hồ sơ ở trạng thái cuối thì chi phí chưa chốt không trừ
        assertThat(codes(facts(TransactionType.REFUND, -300, 400, 0, 200, true, null, null)))
                .isEmpty();
        assertThat(codes(facts(TransactionType.REFUND, -200, 400, 0, 200, false, null, null)))
                .isEmpty();
    }

    @Test
    void transactionChecks_aDepositRefundIsLimitedByTheDepositBalance() {
        assertThat(codes(facts(TransactionType.DEPOSIT_REFUND, -600, 0, 500, 0, true, null, null)))
                .containsExactly(TransactionChecks.DEPOSIT_BALANCE_EXCEEDED);
        assertThat(codes(facts(TransactionType.DEPOSIT_REFUND, -500, 0, 500, 0, true, null, null)))
                .isEmpty();
    }

    @Test
    void transactionChecks_otherTypesHaveNoAmountLimit() {
        assertThat(codes(facts(TransactionType.CASH_PAYMENT, 9_000_000, 0, 0, 0, true, null, null)))
                .isEmpty();
        assertThat(codes(facts(TransactionType.ADJUSTMENT, -9_000_000, 0, 0, 0, true, null, null)))
                .isEmpty();
    }

    @Test
    void transactionChecks_theRecipientMustStillBeTheRepresentativeWhenKnown() {
        assertThat(codes(facts(TransactionType.CASH_PAYMENT, 1, 0, 0, 0, true, false, null)))
                .containsExactly(TransactionChecks.RECIPIENT_NO_LONGER_REPRESENTATIVE);
        assertThat(codes(facts(TransactionType.CASH_PAYMENT, 1, 0, 0, 0, true, true, null)))
                .isEmpty();
        assertThat(codes(facts(TransactionType.CASH_PAYMENT, 1, 0, 0, 0, true, null, null)))
                .isEmpty();
    }

    @Test
    void transactionChecks_aStatementPaymentCannotBeAdjusted() {
        assertThat(codes(facts(TransactionType.ADJUSTMENT, 1, 0, 0, 0, true, null, TransactionType.STATEMENT_PAYMENT)))
                .containsExactly(TransactionChecks.STATEMENT_PAYMENT_NOT_ADJUSTABLE);
        assertThat(codes(facts(TransactionType.ADJUSTMENT, 1, 0, 0, 0, true, null, TransactionType.CASH_PAYMENT)))
                .isEmpty();
    }

    // ---- khoảng tính phí -----------------------------------------------------------------------------------------

    @Test
    void billingPeriod_residentialEndsAtTheEarlierOfEndingAndCancellation() {
        var start = LocalDate.of(2026, 1, 1);
        var both = BillingPeriod.residential(start, start, LocalDate.of(2026, 6, 30), LocalDate.of(2026, 5, 1), null);
        var laterCancel =
                BillingPeriod.residential(start, start, LocalDate.of(2026, 6, 30), LocalDate.of(2026, 7, 1), null);
        var onlyEnding = BillingPeriod.residential(start, start, LocalDate.of(2026, 6, 30), null, null);
        var onlyCancel = BillingPeriod.residential(start, start, null, LocalDate.of(2026, 5, 1), null);
        var open = BillingPeriod.residential(start, start, null, null, null);

        assertThat(both.endsOn()).isEqualTo(LocalDate.of(2026, 5, 1));
        assertThat(laterCancel.endsOn()).isEqualTo(LocalDate.of(2026, 6, 30));
        assertThat(onlyEnding.endsOn()).isEqualTo(LocalDate.of(2026, 6, 30));
        assertThat(onlyCancel.endsOn()).isEqualTo(LocalDate.of(2026, 5, 1));
        assertThat(open.endsOn()).isNull();
        assertThatThrownBy(() -> new BillingPeriod(null, null, null, null, null, true))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void billingPeriod_dayCareStartsAtTheFirstSession() {
        var contractStart = LocalDate.of(2026, 3, 1);
        var first = Instant.parse("2026-03-10T01:00:00Z");

        assertThat(BillingPeriod.dayCare(contractStart, null, null, null, null, ZONE))
                .isEmpty();
        var period = BillingPeriod.dayCare(contractStart, first, null, null, null, ZONE)
                .orElseThrow();
        assertThat(period.startsOn()).isEqualTo(LocalDate.of(2026, 3, 10));
        assertThat(period.residential()).isFalse();
        assertThatThrownBy(() -> BillingPeriod.dayCare(LocalDate.of(2026, 3, 11), first, null, null, null, ZONE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BillingPeriod.dayCare(null, first, null, null, null, ZONE))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void billingPeriod_containsChecksDatesFirstSessionAndDeath() {
        var first = Instant.parse("2026-03-10T03:00:00Z");
        var death = Instant.parse("2026-03-20T10:00:00Z");
        var period = BillingPeriod.dayCare(
                        LocalDate.of(2026, 3, 1), first, LocalDate.of(2026, 3, 31), null, death, ZONE)
                .orElseThrow();

        assertThat(period.contains(first, ZONE)).isTrue();
        assertThat(period.contains(first.minusSeconds(1), ZONE)).isFalse();
        assertThat(period.contains(death, ZONE)).isTrue();
        assertThat(period.contains(death.plusSeconds(1), ZONE)).isFalse();
        // hết kỳ: ngày sau ngày kết thúc
        var late = BillingPeriod.dayCare(LocalDate.of(2026, 3, 1), first, LocalDate.of(2026, 3, 12), null, null, ZONE)
                .orElseThrow();
        assertThat(late.contains(Instant.parse("2026-03-12T05:00:00Z"), ZONE)).isTrue();
        assertThat(late.contains(Instant.parse("2026-03-13T05:00:00Z"), ZONE)).isFalse();
    }

    @Test
    void billingPeriod_containsDayKeepsTheDeathDayAndResidentialAdmission() {
        var start = LocalDate.of(2026, 1, 1);
        var death = Instant.parse("2026-01-20T10:00:00Z");
        var period = BillingPeriod.residential(start, LocalDate.of(2026, 1, 5), null, null, death);
        var noDeath = BillingPeriod.residential(start, null, LocalDate.of(2026, 1, 31), null, null);

        assertThat(period.containsDay(LocalDate.of(2026, 1, 20), ZONE)).isTrue();
        assertThat(period.containsDay(LocalDate.of(2026, 1, 21), ZONE)).isFalse();
        assertThat(period.containsDay(LocalDate.of(2025, 12, 31), ZONE)).isFalse();
        assertThat(noDeath.containsDay(LocalDate.of(2026, 1, 31), ZONE)).isTrue();
        assertThat(noDeath.containsDay(LocalDate.of(2026, 2, 1), ZONE)).isFalse();
        // chưa nhập viện
        assertThat(period.notYetAdmitted(LocalDate.of(2026, 1, 4))).isTrue();
        assertThat(period.notYetAdmitted(LocalDate.of(2026, 1, 5))).isFalse();
        assertThat(noDeath.notYetAdmitted(LocalDate.of(2026, 1, 10))).isTrue();
        var dayCare = BillingPeriod.dayCare(start, Instant.parse("2026-01-10T01:00:00Z"), null, null, null, ZONE)
                .orElseThrow();
        assertThat(dayCare.notYetAdmitted(LocalDate.of(2026, 1, 1))).isFalse();
    }

    // ---- quyết toán ----------------------------------------------------------------------------------------------

    private static SettlementConditions.Result result(
            boolean finalPaid, long balance, long deposit, int pending, boolean confirmed, boolean newer) {
        return SettlementConditions.evaluate(
                new SettlementConditions.Input(finalPaid, balance, deposit, pending, confirmed, newer));
    }

    @Test
    void settlementRules_confirmationNeedsABasisSettledMoneyAndNoPendingTransactions() {
        var settled = result(true, 0, 0, 0, true, false);
        var moneyOpen = result(false, 10, 5, 0, true, false);
        var pending = result(true, 0, 0, 2, true, false);

        assertThat(SettlementRules.confirmationUnmet(SettlementRules.Basis.POST_DEATH, settled, false))
                .isEmpty();
        assertThat(codesOf(SettlementRules.confirmationUnmet(null, settled, false)))
                .containsExactly(SettlementRules.NO_BASIS);
        assertThat(codesOf(SettlementRules.confirmationUnmet(SettlementRules.Basis.POST_DEATH, moneyOpen, false)))
                .containsExactly(SettlementRules.MONEY_NOT_SETTLED);
        assertThat(SettlementRules.confirmationUnmet(SettlementRules.Basis.POST_DEATH, moneyOpen, true))
                .isEmpty();
        assertThat(codesOf(SettlementRules.confirmationUnmet(SettlementRules.Basis.POST_DEATH, pending, true)))
                .containsExactly(SettlementRules.PENDING_REMAIN);
        assertThat(codesOf(SettlementRules.confirmationUnmet(null, result(false, 1, 0, 1, false, false), false)))
                .containsExactly(
                        SettlementRules.NO_BASIS, SettlementRules.MONEY_NOT_SETTLED, SettlementRules.PENDING_REMAIN);
    }

    private static List<String> codesOf(List<SettlementRules.Unmet> unmet) {
        return unmet.stream().map(SettlementRules.Unmet::code).toList();
    }

    @Test
    void settlementRules_postDeathItemFollowsTheMoneyAndConfirmation() {
        var settled = result(true, 0, 0, 0, true, false);
        var moneyOpen = result(false, 10, 0, 0, true, false);
        var notConfirmed = result(true, 0, 0, 0, false, false);

        assertThat(SettlementRules.postDeathItem(false, settled, false).status())
                .isEqualTo(PostDeathItemStatus.NOT_APPLICABLE);
        var done = SettlementRules.postDeathItem(true, settled, false);
        assertThat(done.status()).isEqualTo(PostDeathItemStatus.COMPLETED);
        assertThat(done.basis()).isEqualTo("Đã xác nhận quyết toán");
        var byException = SettlementRules.postDeathItem(true, moneyOpen, true);
        assertThat(byException.status()).isEqualTo(PostDeathItemStatus.COMPLETED);
        assertThat(byException.basis()).contains("ngoại lệ");
        var open = SettlementRules.postDeathItem(true, moneyOpen, false);
        assertThat(open.status()).isEqualTo(PostDeathItemStatus.NOT_COMPLETED);
        assertThat(open.basis()).contains("Bảng kỳ cuối chưa chốt").contains("Số dư chưa bằng 0");
        var needsConfirmation = SettlementRules.postDeathItem(true, notConfirmed, true);
        assertThat(needsConfirmation.status()).isEqualTo(PostDeathItemStatus.NOT_COMPLETED);
        assertThat(needsConfirmation.basis()).isEqualTo("Chưa xác nhận quyết toán");
    }

    @Test
    void settlementRules_reminderAfterTheFinalStatusDependsOnTheStatementOrTheBalances() {
        // điều kiện chung không đạt
        assertThat(SettlementRules.afterFinalReminderDue(false, false, true, true, true, 1, 1))
                .isFalse();
        assertThat(SettlementRules.afterFinalReminderDue(true, true, true, true, true, 1, 1))
                .isFalse();
        assertThat(SettlementRules.afterFinalReminderDue(true, false, false, true, true, 1, 1))
                .isFalse();
        // đã có bảng quyết toán: nhắc khi chưa phủ giao dịch mới
        assertThat(SettlementRules.afterFinalReminderDue(true, false, true, true, true, 0, 0))
                .isTrue();
        assertThat(SettlementRules.afterFinalReminderDue(true, false, true, true, false, 5, 5))
                .isFalse();
        // chưa từng xác nhận: nhắc khi một trong hai sổ khác 0
        assertThat(SettlementRules.afterFinalReminderDue(true, false, true, false, false, 5, 0))
                .isTrue();
        assertThat(SettlementRules.afterFinalReminderDue(true, false, true, false, false, 0, 7))
                .isTrue();
        assertThat(SettlementRules.afterFinalReminderDue(true, false, true, false, false, 0, 0))
                .isFalse();
    }

    @Test
    void settlementRules_textJoinsEveryReason() {
        var all = List.of(SettlementConditions.Reason.values());

        var text = SettlementRules.text(all);

        assertThat(text)
                .contains("Bảng kỳ cuối chưa chốt")
                .contains("Số dư chưa bằng 0")
                .contains("Số dư cọc chưa bằng 0")
                .contains("Còn giao dịch Chờ duyệt")
                .contains("Chưa xác nhận quyết toán")
                .contains("Có giao dịch mới sau lần xác nhận quyết toán");
        assertThat(text.split("; ")).hasSize(6);
        assertThat(SettlementRules.text(List.of())).isEmpty();
    }
}
