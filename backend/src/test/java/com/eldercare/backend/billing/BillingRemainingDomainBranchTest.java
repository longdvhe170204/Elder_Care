package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.billing.api.dto.BalanceStatus;
import com.eldercare.backend.billing.api.dto.CostType;
import com.eldercare.backend.billing.api.dto.ProcurementStatus;
import com.eldercare.backend.billing.balance.internal.document.domain.AmountInWords;
import com.eldercare.backend.billing.balance.internal.document.domain.CostTypeLabels;
import com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat;
import com.eldercare.backend.billing.balance.internal.export.domain.IncomeExpenseReport;
import com.eldercare.backend.billing.balance.internal.export.domain.StatementSource;
import com.eldercare.backend.billing.balance.internal.export.domain.StatementText;
import com.eldercare.backend.billing.balance.internal.ledger.domain.BalanceTransactionRow;
import com.eldercare.backend.billing.balance.internal.ledger.domain.BalanceTransactionView;
import com.eldercare.backend.billing.balance.internal.settlement.domain.SettlementLedger;
import com.eldercare.backend.billing.balance.internal.status.domain.BalanceNotices;
import com.eldercare.backend.billing.balance.internal.status.domain.BalanceNotices.Facts;
import com.eldercare.backend.billing.balance.internal.status.domain.Notice;
import com.eldercare.backend.billing.balance.internal.status.domain.TransactionNotices;
import com.eldercare.backend.billing.balance.internal.status.domain.TransactionNotices.Line;
import com.eldercare.backend.billing.balance.internal.transaction.domain.BalanceEntry;
import com.eldercare.backend.billing.balance.internal.transaction.domain.Ledger;
import com.eldercare.backend.billing.balance.internal.transaction.domain.PaymentMethod;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionStatus;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionType;
import com.eldercare.backend.billing.internal.period.domain.CostJobCadence;
import com.eldercare.backend.billing.internal.period.domain.StatementSubmitWindow;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementRequestRow;
import com.eldercare.backend.billing.internal.procurement.domain.UrgentItem;
import com.eldercare.backend.billing.internal.purchase.domain.PurchaseConsent;
import com.eldercare.backend.billing.internal.source.domain.CostSourceCandidate;
import com.eldercare.backend.billing.internal.source.domain.IndexedBillingSource;
import com.eldercare.backend.billing.internal.source.domain.ResidencyPackageFee;
import com.eldercare.backend.billing.internal.source.domain.ResidencyPackageFee.Package;
import com.eldercare.backend.billing.internal.source.domain.ResidencyPackageFee.Term;
import com.eldercare.backend.roombedallocation.api.dto.ProcurementType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** FR-008, FR-012, FR-021 (010, 011): các nhánh còn lại của lớp domain module Chi phí và số dư. */
class BillingRemainingDomainBranchTest {
    private static final Instant T0 = Instant.parse("2026-11-04T08:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    // ---- ResidencyPackageFee ---------------------------------------------------------------------------------------

    private static CostSourceCandidate source(String unit, LocalDate date, Map<String, Object> facts) {
        return new CostSourceCandidate(
                5L,
                "RESIDENCY_DAY",
                "k",
                unit,
                date,
                T0,
                9L,
                CostType.RESIDENCY_FEE,
                "ngày",
                "mô tả",
                BigDecimal.ONE,
                new BigDecimal("100"),
                Set.of(),
                null,
                null,
                null,
                facts);
    }

    private static Map<String, Object> shortTermMonthly(Object contractId) {
        var facts = new java.util.HashMap<String, Object>();
        facts.put("residenceType", "SHORT_TERM_RESIDENTIAL");
        facts.put("billingPeriod", "MONTH");
        if (contractId != null) facts.put("contractId", contractId);
        return facts;
    }

    private static final LocalDate START = LocalDate.of(2026, 11, 1);

    private static List<CostSourceCandidate> group(
            List<CostSourceCandidate> sources, Term term, boolean hasDailyItems, LocalDate death) {
        return ResidencyPackageFee.group(sources, id -> term, (id, start) -> new Package(77L, hasDailyItems), death);
    }

    @Test
    void packageEnd_whenThePackageStartIsNotOnAContractMonthBoundaryTheNextBoundaryEndsIt() {
        assertThat(ResidencyPackageFee.packageEnd(LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 15)))
                .isEqualTo(LocalDate.of(2026, 3, 30));
        assertThat(ResidencyPackageFee.packageEnd(START, START)).isEqualTo(LocalDate.of(2026, 11, 30));
    }

    @Test
    void group_aLineBilledByAnotherUnitIsKeptAsItIs() {
        var line = source("SESSION", START, shortTermMonthly(5L));

        assertThat(group(List.of(line), new Term(START, null), false, null)).containsExactly(line);
    }

    @Test
    void group_aLineWithoutANumericContractIdIsKeptAsItIs() {
        var withoutId = source("DAY", START, shortTermMonthly(null));
        var textId = source("DAY", START, shortTermMonthly("5"));

        assertThat(group(List.of(withoutId, textId), new Term(START, null), false, null))
                .containsExactly(withoutId, textId);
    }

    @Test
    void group_aLineWhoseContractHasNoTermIsKeptAsItIs() {
        var line = source("DAY", START, shortTermMonthly(5L));

        assertThat(group(List.of(line), null, false, null)).containsExactly(line);
    }

    @Test
    void group_aLineAfterTheEndOfTheTermIsKeptAndOneInsideTheTermJoinsAPackage() {
        var term = new Term(START, LocalDate.of(2026, 11, 10));
        var after = source("DAY", LocalDate.of(2026, 11, 11), shortTermMonthly(5L));
        var first = source("DAY", START, shortTermMonthly(5L));

        assertThat(group(List.of(after), term, false, null)).containsExactly(after);
        var packaged = group(List.of(first), term, false, null);
        assertThat(packaged).hasSize(1);
        assertThat(packaged.get(0).billingUnit()).isEqualTo(ResidencyPackageFee.UNIT);
        assertThat(packaged.get(0).existingItemId()).isEqualTo(77L);
    }

    @Test
    void group_aPackageWithDailyItemsKeepsEachDayAndOtherwiseOnlyTheFirstDayRepresentsIt() {
        var first = source("DAY", START, shortTermMonthly(5L));
        var second = source("DAY", START.plusDays(1), shortTermMonthly(5L));
        var term = new Term(START, null);

        assertThat(group(List.of(first, second), term, true, null)).containsExactly(first, second);
        assertThat(group(List.of(first, second), term, false, null)).hasSize(1);
        assertThat(group(List.of(second), term, false, null)).isEmpty();
    }

    @Test
    void group_theDeathDateCutsThePackageOnlyWhenItFallsInsideThePackage() {
        var first = source("DAY", START, shortTermMonthly(5L));
        var term = new Term(START, null);

        var noDeath = group(List.of(first), term, false, null).get(0).facts();
        var before =
                group(List.of(first), term, false, START.minusDays(1)).get(0).facts();
        var atEnd = group(List.of(first), term, false, LocalDate.of(2026, 11, 30))
                .get(0)
                .facts();
        var inside = group(List.of(first), term, false, LocalDate.of(2026, 11, 10))
                .get(0)
                .facts();

        assertThat(noDeath).doesNotContainKey("chargedDays");
        assertThat(before).doesNotContainKey("chargedDays");
        assertThat(atEnd).doesNotContainKey("chargedDays");
        assertThat(inside).containsEntry("chargedDays", 10).containsEntry("packageDays", 30);
    }

    // ---- StatementText --------------------------------------------------------------------------------------------

    private static StatementSource statement(
            TransactionType type,
            String bankCode,
            boolean hasBill,
            Long costStatementId,
            String payer,
            String note,
            String reason,
            Instant originalAt) {
        var entry = new BalanceEntry(
                1L, Ledger.BALANCE, type, 1000L, T0, TransactionStatus.CONFIRMED, PaymentMethod.CASH, null, null);
        return new StatementSource(entry, bankCode, hasBill, costStatementId, payer, null, note, reason, originalAt);
    }

    @Test
    void line_aNoteIsShownOnlyWhenItIsNotBlankAndDiffersFromTheReason() {
        var different = StatementText.line(
                statement(TransactionType.REFUND, null, false, null, null, "ghi chú", "lý do", null), "A", null);
        var same = StatementText.line(
                statement(TransactionType.REFUND, null, false, null, null, "lý do", "lý do", null), "A", null);
        var blank = StatementText.line(
                statement(TransactionType.REFUND, null, false, null, null, "  ", "lý do", null), "A", null);

        assertThat(different.description()).isEqualTo("Người nhận: A; ghi chú");
        assertThat(same.description()).isEqualTo("Người nhận: A");
        assertThat(blank.description()).isEqualTo("Người nhận: A");
    }

    @Test
    void line_aBlankPayerOrRecipientAddsNothingAndNoPartsMeansNoDescription() {
        var blankPayer = StatementText.line(
                statement(TransactionType.CASH_PAYMENT, null, false, null, " ", null, null, null), "A", null);
        var nullPayer = StatementText.line(
                statement(TransactionType.CASH_PAYMENT, null, false, null, null, null, null, null), "A", null);
        var withPayer = StatementText.line(
                statement(TransactionType.CASH_PAYMENT, null, false, null, " Lan ", null, null, null), "A", null);
        var adjustment = StatementText.line(
                statement(TransactionType.ADJUSTMENT, null, false, null, null, null, "sửa sai", null), "A", null);

        assertThat(blankPayer.description()).isNull();
        assertThat(nullPayer.description()).isNull();
        assertThat(withPayer.description()).isEqualTo("Người nộp: Lan");
        assertThat(adjustment.description()).isEqualTo("Lý do: sửa sai");
    }

    @Test
    void line_theReferenceFollowsTheBankCodeThenTheBillThenTheStatementThenTheAdjustedTransaction() {
        var bank = StatementText.line(
                statement(TransactionType.BANK_TRANSFER_PAYMENT, "FT1", false, null, null, null, null, null),
                "A",
                null);
        var blankBank = StatementText.line(
                statement(TransactionType.BANK_TRANSFER_PAYMENT, " ", true, null, null, null, null, null), "A", null);
        var labelled = StatementText.line(
                statement(TransactionType.STATEMENT_PAYMENT, null, false, 4L, null, null, null, null), "A", "Tháng 10");
        var unlabelled = StatementText.line(
                statement(TransactionType.STATEMENT_PAYMENT, null, false, 4L, null, null, null, null), "A", null);
        var adjusted = StatementText.line(
                statement(TransactionType.ADJUSTMENT, null, false, null, null, null, null, T0), "A", null);
        var adjustedWithoutOriginal = StatementText.line(
                statement(TransactionType.ADJUSTMENT, null, false, null, null, null, null, null), "A", null);
        var other = StatementText.line(
                statement(TransactionType.REFUND, null, false, null, null, null, null, T0), "A", null);

        assertThat(bank.reference()).isEqualTo("Mã GD ngân hàng FT1");
        assertThat(blankBank.reference()).isEqualTo("Theo bill chuyển khoản");
        assertThat(labelled.reference()).isEqualTo("Tháng 10");
        assertThat(unlabelled.reference()).isEqualTo("Bảng chi phí số 4");
        assertThat(adjusted.reference()).isEqualTo("Điều chỉnh giao dịch lúc 04/11/2026 15:00");
        assertThat(adjustedWithoutOriginal.reference()).isNull();
        assertThat(other.reference()).isNull();
    }

    // ---- TransactionNotices, BalanceNotices ---------------------------------------------------------------------

    private static String costText(com.eldercare.backend.billing.balance.internal.status.domain.BalanceNotice n) {
        return n.notificationRequests().get(0).content().get(1).content();
    }

    @Test
    void confirmed_anAdjustmentShowsItsSignWhileOtherLinesShowTheAbsoluteAmount() {
        var plus = TransactionNotices.confirmed(
                1L, "Bà A", List.of(new Line(TransactionType.ADJUSTMENT, 5000)), 10_000, 0, "k", T0);
        var minus = TransactionNotices.confirmed(
                1L, "Bà A", List.of(new Line(TransactionType.ADJUSTMENT, -5000)), 10_000, 0, "k", T0);
        var payment = TransactionNotices.confirmed(
                1L, "Bà A", List.of(new Line(TransactionType.CASH_PAYMENT, -5000)), 10_000, 0, "k", T0);

        assertThat(costText(plus)).contains("điều chỉnh +5.000 đ");
        assertThat(costText(minus)).contains("điều chỉnh -5.000 đ");
        assertThat(costText(payment)).contains("nộp tiền mặt 5.000 đ");
    }

    @Test
    void confirmed_aNegativeBalanceAfterTheTransactionIsReportedAsADebt() {
        var debt = TransactionNotices.confirmed(
                1L, "Bà A", List.of(new Line(TransactionType.REFUND, 1)), -2000, 500, "k", T0);
        var credit = TransactionNotices.confirmed(
                1L, "Bà A", List.of(new Line(TransactionType.REFUND, 1)), 2000, 500, "k", T0);

        assertThat(costText(debt)).contains("(còn nợ 2.000 đ)");
        assertThat(costText(credit)).doesNotContain("còn nợ");
    }

    @Test
    void closed_aRejectedRequestIsTurnedDownAndAnyOtherIsCancelled() {
        var rejected = TransactionNotices.closed(1L, "Bà A", TransactionType.REFUND, -300, true, "k", T0);
        var cancelled = TransactionNotices.closed(1L, "Bà A", TransactionType.REFUND, 300, false, "k", T0);

        assertThat(costText(rejected)).contains("đã bị từ chối").contains("300 đ");
        assertThat(costText(cancelled)).contains("đã bị hủy");
    }

    private static Facts facts(BalanceStatus status, String payment, LocalDate since, boolean reminder) {
        return new Facts(1L, "Bà A", status, -5000, 2000, payment, since, "k", T0, reminder);
    }

    @Test
    void of_theFamilyNoticeAddsThePaymentInstructionsOnlyWhenThereAreAny() {
        var with =
                BalanceNotices.of(facts(BalanceStatus.IN_DEBT, "Chuyển khoản ABC", null, false), Set.of(Notice.STATUS));
        var without = BalanceNotices.of(facts(BalanceStatus.RUNNING_LOW, null, null, true), Set.of(Notice.STATUS));

        assertThat(with.notificationRequests()).hasSize(2);
        assertThat(costText(with)).endsWith("Chuyển khoản ABC");
        assertThat(costText(without)).contains("Sắp hết tiền").doesNotContain("Chuyển khoản");
        assertThat(without.notificationRequests().get(1).shortContent().orElseThrow())
                .startsWith("Nhắc lại: Bà A");
    }

    @Test
    void of_theManagerNoticeShowsTheDebtStartDateOrNothingWhenUnknown() {
        var known = BalanceNotices.of(
                facts(BalanceStatus.IN_DEBT, null, LocalDate.of(2026, 10, 1), false), Set.of(Notice.MANAGER));
        var unknown = BalanceNotices.of(facts(BalanceStatus.IN_DEBT, null, null, false), Set.of(Notice.MANAGER));
        var none = BalanceNotices.of(
                facts(BalanceStatus.IN_DEBT, null, null, false),
                Set.of(Notice.PAYMENT_SUFFICIENT, Notice.PAYMENT_RECORDED));

        assertThat(known.notificationRequests().get(0).shortContent().orElseThrow())
                .contains("từ 01/10/2026");
        assertThat(unknown.notificationRequests().get(0).shortContent().orElseThrow())
                .contains("từ :");
        assertThat(none.notificationRequests()).isEmpty();
    }

    @Test
    void label_namesEachBalanceStatus() {
        assertThat(BalanceNotices.label(BalanceStatus.NORMAL)).isEqualTo("Bình thường");
        assertThat(BalanceNotices.label(BalanceStatus.RUNNING_LOW)).isEqualTo("Sắp hết tiền");
        assertThat(BalanceNotices.label(BalanceStatus.IN_DEBT)).isEqualTo("Còn nợ");
    }

    // ---- IncomeExpenseReport ---------------------------------------------------------------------------------------

    private static BalanceEntry entry(long resident, Ledger ledger, TransactionType type, long amount, Instant at) {
        return new BalanceEntry(
                resident, ledger, type, amount, at, TransactionStatus.CONFIRMED, PaymentMethod.CASH, null, null);
    }

    @Test
    void rows_aResidentWithOnlyDepositMovementOrNoMovementAtAll() {
        var in = Instant.parse("2026-11-10T03:00:00Z");
        var report = IncomeExpenseReport.of(
                List.of(
                        entry(1L, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 100, in),
                        entry(2L, Ledger.DEPOSIT, TransactionType.DEPOSIT_RECEIPT, 300, in),
                        entry(3L, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 0, in)),
                Map.of(1L, 100L, 4L, -50L),
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30));

        assertThat(report.rows())
                .extracting(IncomeExpenseReport.Row::residentId)
                .containsExactly(1L, 2L);
        assertThat(report.rows().get(1).balance().closing()).isZero();
        assertThat(report.rows().get(1).deposit().paid()).isEqualTo(300);
        assertThat(report.debtors()).hasSize(1);
        assertThat(report.balanceTotals().paid()).isEqualTo(100);
        assertThat(report.depositTotals().paid()).isEqualTo(300);
    }

    // ---- các lớp nhỏ ------------------------------------------------------------------------------------------------

    @Test
    void indexedBillingSource_theQuantityMustFitDecimal12x3() {
        assertThat(indexed("999999999.999")).isNotNull();
        assertThatThrownBy(() -> indexed("1.2345")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> indexed("1000000000")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> indexed("-1000000000")).isInstanceOf(IllegalArgumentException.class);
    }

    private static IndexedBillingSource indexed(String quantity) {
        return new IndexedBillingSource(
                "MEAL", "1", "UNIT", 5L, LocalDate.of(2026, 11, 4), T0, null, null, new BigDecimal(quantity));
    }

    @Test
    void withdraw_takesBackAnAdditionalRequestButNotWhenThereIsNone() {
        var allowed = PurchaseConsent.draft(100).send(100);
        var additional = allowed.requestAdditional(200);

        var back = additional.withdraw();

        assertThat(back.status()).isEqualTo("PURCHASE_ALLOWED");
        assertThat(back.additionalPending()).isFalse();
        assertThat(back.allowedAmount()).isEqualTo(100L);
        assertThatThrownBy(() -> PurchaseConsent.draft(500).send(100).withdraw())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("bổ sung");
    }

    private static BalanceTransactionRow row(long id, TransactionStatus status, Long createdBy, Long approvedBy) {
        return new BalanceTransactionRow(
                id,
                1L,
                Ledger.BALANCE,
                TransactionType.CASH_PAYMENT,
                100,
                T0,
                PaymentMethod.CASH,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                status,
                null,
                approvedBy,
                T0,
                false,
                createdBy);
    }

    @Test
    void confirmedAfter_isTrueWhenAnyConfirmedTransactionIsNewerThanTheGivenOne() {
        var ledger = SettlementLedger.of(List.of(
                row(1L, TransactionStatus.CONFIRMED, null, null), row(2L, TransactionStatus.CONFIRMED, null, null)));

        assertThat(ledger.confirmedAfter(null)).isTrue();
        assertThat(ledger.confirmedAfter(1L)).isTrue();
        assertThat(ledger.confirmedAfter(2L)).isFalse();
    }

    @Test
    void blockedReason_theFinalStatementWithoutAStopDateOrAfterItIsNotBlocked() {
        var month = YearMonth.of(2026, 11);
        var stop = LocalDate.of(2026, 11, 20);

        assertThat(StatementSubmitWindow.blockedReason("REGULAR", true, month, null, stop))
                .isNull();
        assertThat(StatementSubmitWindow.blockedReason("REGULAR", true, month, stop, stop))
                .isNull();
        assertThat(StatementSubmitWindow.blockedReason("REGULAR", true, month, stop, stop.minusDays(1)))
                .contains("20/11/2026");
        assertThat(StatementSubmitWindow.blockedReason("OTHER", true, month, stop, stop.minusDays(1)))
                .isNull();
    }

    @Test
    void transactionType_hasALabelForEachTypeAndNothingForNull() {
        assertThat(DocumentFormat.transactionType(null)).isEmpty();
        for (var type : TransactionType.values()) {
            assertThat(DocumentFormat.transactionType(type)).as(type.name()).isNotBlank();
        }
    }

    @Test
    void dong_anAmountThatIsNotPositiveIsRejected() {
        assertThatThrownBy(() -> AmountInWords.dong(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AmountInWords.dong(-5)).isInstanceOf(IllegalArgumentException.class);
        assertThat(AmountInWords.dong(1)).isEqualTo("Một đồng");
    }

    @Test
    void of_aTransactionViewNamesTheApproverAndFallsBackToTheAccountNumber() {
        var system = BalanceTransactionView.of(row(1L, TransactionStatus.CONFIRMED, null, null), id -> "Tên " + id);
        var named = BalanceTransactionView.of(row(1L, TransactionStatus.CONFIRMED, 3L, 4L), id -> "Tên " + id);
        var unnamed = BalanceTransactionView.of(row(1L, TransactionStatus.CONFIRMED, 3L, 4L), id -> null);

        assertThat(system.createdBy()).isEqualTo(BalanceTransactionView.SYSTEM);
        assertThat(system.approvedBy()).isNull();
        assertThat(named.createdBy()).isEqualTo("Tên 3");
        assertThat(named.approvedBy()).isEqualTo("Tên 4");
        assertThat(unnamed.approvedBy()).isEqualTo("Tài khoản 4");
    }

    @Test
    void of_everyCostTypeHasALabel() {
        for (var type : CostType.values()) {
            assertThat(CostTypeLabels.of(type)).as(type.name()).isNotBlank();
        }
        assertThat(CostTypeLabels.of(CostType.RESIDENCY_FEE)).isEqualTo("Phí lưu trú");
    }

    @Test
    void latest_aDailyJobIsDueAtTwentyPastMidnightAndAnHourlyJobOnTheHour() {
        var afterDue = Instant.parse("2026-11-04T10:30:00+07:00");
        var beforeDue = Instant.parse("2026-11-04T00:10:00+07:00");

        assertThat(CostJobCadence.DAILY.latest(afterDue, ZONE)).isEqualTo(Instant.parse("2026-11-04T00:20:00+07:00"));
        assertThat(CostJobCadence.DAILY.latest(beforeDue, ZONE)).isEqualTo(Instant.parse("2026-11-03T00:20:00+07:00"));
        assertThat(CostJobCadence.HOURLY.latest(afterDue, ZONE)).isEqualTo(Instant.parse("2026-11-04T10:00:00+07:00"));
    }

    @Test
    void next_aDailyJobRunsAgainADayLaterAndAnHourlyJobAnHourLater() {
        var slot = Instant.parse("2026-11-04T00:20:00+07:00");

        assertThat(CostJobCadence.DAILY.next(slot, ZONE)).isEqualTo(slot.plusSeconds(86_400));
        assertThat(CostJobCadence.HOURLY.next(slot, ZONE)).isEqualTo(slot.plusSeconds(3_600));
    }

    private static ProcurementRequestRow procurement(String excessReason, Instant excessApprovedAt) {
        return new ProcurementRequestRow(
                1L,
                2L,
                9L,
                ProcurementType.OTHER,
                "NORMAL",
                null,
                List.of(),
                List.of(),
                100,
                "Cần mua",
                null,
                null,
                null,
                100L,
                null,
                null,
                T0,
                null,
                null,
                null,
                List.of(),
                null,
                null,
                null,
                null,
                null,
                null,
                excessReason,
                excessApprovedAt,
                null,
                null,
                null,
                null,
                List.of(),
                ProcurementStatus.APPROVED,
                null,
                T0,
                null,
                1,
                null,
                null,
                false,
                null,
                null,
                null);
    }

    @Test
    void excessAwaitingApproval_isTrueOnlyWhenThereIsAnExcessReasonWithoutApproval() {
        assertThat(procurement(null, null).excessAwaitingApproval()).isFalse();
        assertThat(procurement(null, T0).excessAwaitingApproval()).isFalse();
        assertThat(procurement("vượt dự toán", null).excessAwaitingApproval()).isTrue();
        assertThat(procurement("vượt dự toán", T0).excessAwaitingApproval()).isFalse();
    }

    @Test
    void active_ofAnUrgentItemFollowsItsStatus() {
        assertThat(new UrgentItem(1L, 2L, "gạo", UrgentItem.Type.INGREDIENT, 100, null, UrgentItem.Status.ACTIVE, 1)
                        .active())
                .isTrue();
        assertThat(new UrgentItem(1L, 2L, "gạo", UrgentItem.Type.INGREDIENT, 100, null, UrgentItem.Status.INACTIVE, 1)
                        .active())
                .isFalse();
    }
}
