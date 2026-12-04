package com.eldercare.backend.billing.balance;

import static com.eldercare.backend.billing.balance.BalanceEntries.entry;
import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.billing.balance.internal.export.domain.IncomeExpenseReport;
import com.eldercare.backend.billing.balance.internal.export.domain.IncomeExpenseReport.Debtor;
import com.eldercare.backend.billing.balance.internal.export.domain.IncomeExpenseReport.Movement;
import com.eldercare.backend.billing.balance.internal.export.domain.IncomeExpenseReport.Row;
import com.eldercare.backend.billing.balance.internal.transaction.domain.BalanceEntry;
import com.eldercare.backend.billing.balance.internal.transaction.domain.Ledger;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionStatus;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionType;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** 017 T037 (FR-025 (b), Q-386; quickstart Q30): báo cáo thu chi thu gọn, ba tổng và danh sách còn nợ. */
class IncomeExpenseReportTest {

    private static final LocalDate FROM = LocalDate.parse("2026-10-01");
    private static final LocalDate TO = LocalDate.parse("2026-10-31");

    @Test
    void FR_025_threeTotalsAndDebtors() {
        // Q30: nộp 55.000.000 (số dư và cọc), trừ 48.000.000, hoàn 2.000.000, B (id 8) nợ 1.500.000
        List<BalanceEntry> entries = List.of(
                entry(7, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 30_000_000, "2026-10-02", "09:00"),
                entry(7, Ledger.BALANCE, TransactionType.BANK_TRANSFER_PAYMENT, 20_000_000, "2026-10-03", "09:00"),
                entry(7, Ledger.DEPOSIT, TransactionType.DEPOSIT_RECEIPT, 5_000_000, "2026-10-04", "09:00"),
                entry(7, Ledger.BALANCE, TransactionType.STATEMENT_PAYMENT, -30_000_000, "2026-10-31", "10:00"),
                entry(8, Ledger.BALANCE, TransactionType.STATEMENT_PAYMENT, -18_000_000, "2026-10-31", "10:05"),
                entry(7, Ledger.BALANCE, TransactionType.REFUND, -1_500_000, "2026-10-20", "09:00"),
                entry(7, Ledger.DEPOSIT, TransactionType.DEPOSIT_REFUND, -500_000, "2026-10-21", "09:00"));

        IncomeExpenseReport report =
                IncomeExpenseReport.of(entries, Map.of(7L, 18_500_000L, 8L, -1_500_000L), FROM, TO);

        assertThat(report.totalPaid()).isEqualTo(55_000_000);
        assertThat(report.totalDeducted()).isEqualTo(48_000_000);
        assertThat(report.totalRefunded()).isEqualTo(2_000_000);
        assertThat(report.debtors()).containsExactly(new Debtor(8, 1_500_000));
    }

    @Test
    void Q_386_adjustmentsAndOffsetsAreNotTotalledAndOutOfRangeIsIgnored() {
        List<BalanceEntry> entries = List.of(
                entry(7, Ledger.BALANCE, TransactionType.ADJUSTMENT, 777, "2026-10-08", "09:00"),
                entry(7, Ledger.DEPOSIT, TransactionType.DEPOSIT_OFFSET, -3_000, "2026-10-09", "09:00"),
                entry(7, Ledger.BALANCE, TransactionType.DEPOSIT_OFFSET, 3_000, "2026-10-09", "09:00"),
                entry(7, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 9_999, "2026-09-30", "23:59"),
                entry(7, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 8_888, "2026-11-01", "00:00"));

        IncomeExpenseReport report = IncomeExpenseReport.of(entries, Map.of(), FROM, TO);

        assertThat(report.totalPaid()).isZero();
        assertThat(report.totalDeducted()).isZero();
        assertThat(report.totalRefunded()).isZero();
    }

    @Test
    void Q_501_eachLedgerReconcilesOpeningMovementsClosing_andRowsSumToTheBalanceLedger() {
        List<BalanceEntry> entries = List.of(
                // trước khoảng: đầu kỳ của 7 là 1.000.000 số dư, 500.000 cọc; của 8 là -200.000
                entry(7, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 1_000_000, "2026-09-20", "09:00"),
                entry(7, Ledger.DEPOSIT, TransactionType.DEPOSIT_RECEIPT, 500_000, "2026-09-20", "09:05"),
                entry(8, Ledger.BALANCE, TransactionType.STATEMENT_PAYMENT, -200_000, "2026-09-30", "22:00"),
                // trong khoảng
                entry(7, Ledger.BALANCE, TransactionType.BANK_TRANSFER_PAYMENT, 2_000_000, "2026-10-05", "08:30"),
                entry(7, Ledger.BALANCE, TransactionType.STATEMENT_PAYMENT, -1_300_000, "2026-10-31", "22:00"),
                entry(7, Ledger.BALANCE, TransactionType.ADJUSTMENT, -200_000, "2026-10-06", "10:00"),
                entry(7, Ledger.DEPOSIT, TransactionType.DEPOSIT_OFFSET, -300_000, "2026-10-07", "10:00"),
                entry(7, Ledger.BALANCE, TransactionType.DEPOSIT_OFFSET, 300_000, "2026-10-07", "10:00"),
                entry(8, Ledger.BALANCE, TransactionType.REFUND, -100_000, "2026-10-08", "10:00"),
                entry(8, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 50_000, "2026-10-09", "10:00"),
                BalanceEntries.withStatus(
                        entry(8, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 9_000_000, "2026-10-10", "10:00"),
                        TransactionStatus.PENDING_APPROVAL),
                // sau khoảng
                entry(7, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 7_777, "2026-11-01", "00:00"));

        IncomeExpenseReport report = IncomeExpenseReport.of(entries, Map.of(8L, -250_000L), FROM, TO);

        assertThat(report.rows())
                .containsExactly(
                        new Row(
                                7,
                                new Movement(1_000_000, 2_000_000, 1_300_000, 0, 300_000, -200_000),
                                new Movement(500_000, 0, 0, 0, -300_000, 0)),
                        new Row(8, new Movement(-200_000, 50_000, 0, 100_000, 0, 0), new Movement(0, 0, 0, 0, 0, 0)));
        assertThat(report.rows().get(0).balance().closing()).isEqualTo(1_800_000);
        assertThat(report.rows().get(1).balance().closing()).isEqualTo(-250_000);
        Movement balance = report.balanceTotals();
        assertThat(balance).isEqualTo(new Movement(800_000, 2_050_000, 1_300_000, 100_000, 300_000, -200_000));
        assertThat(balance.closing()).isEqualTo(1_550_000);
        assertThat(report.depositTotals().closing()).isEqualTo(200_000);
        // ba tổng cũ vẫn là tổng hai sổ trong khoảng
        assertThat(report.totalPaid()).isEqualTo(2_050_000);
        assertThat(report.totalRefunded()).isEqualTo(100_000);
    }

    @Test
    void FR_025_aNegativeStatementReducesTheDeductedTotal_andDebtorsAreOrderedByDebt() {
        // bảng tổng âm (hoàn chi phí) ghi giao dịch thanh toán dương, làm giảm tổng đã trừ
        List<BalanceEntry> entries = List.of(
                entry(7, Ledger.BALANCE, TransactionType.STATEMENT_PAYMENT, -10_000, "2026-10-10", "09:00"),
                entry(8, Ledger.BALANCE, TransactionType.STATEMENT_PAYMENT, 2_500, "2026-10-11", "09:00"));

        IncomeExpenseReport report =
                IncomeExpenseReport.of(entries, Map.of(9L, -300L, 10L, 0L, 11L, 50L, 12L, -900L, 13L, -300L), FROM, TO);

        assertThat(report.totalDeducted()).isEqualTo(7_500);
        assertThat(report.debtors()).containsExactly(new Debtor(12, 900), new Debtor(9, 300), new Debtor(13, 300));
    }
}
