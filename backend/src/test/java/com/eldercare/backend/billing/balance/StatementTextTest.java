package com.eldercare.backend.billing.balance;

import static com.eldercare.backend.billing.balance.BalanceEntries.entry;
import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.billing.balance.internal.export.domain.StatementSource;
import com.eldercare.backend.billing.balance.internal.export.domain.StatementText;
import com.eldercare.backend.billing.balance.internal.transaction.domain.BalanceEntry;
import com.eldercare.backend.billing.balance.internal.transaction.domain.Ledger;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionType;
import org.junit.jupiter.api.Test;

/** 017 Q-502: diễn giải, tham chiếu của dòng sao kê đọc được, không in mã nội bộ. */
class StatementTextTest {

    private static StatementSource source(
            TransactionType type,
            long amount,
            String bankCode,
            boolean bill,
            Long statementId,
            String payer,
            String note,
            String reason,
            String originalDate) {
        Ledger ledger = type == TransactionType.DEPOSIT_RECEIPT ? Ledger.DEPOSIT : Ledger.BALANCE;
        return new StatementSource(
                entry(7, ledger, type, amount, "2026-10-10", "09:00"),
                bankCode,
                bill,
                statementId,
                payer,
                null,
                note,
                reason,
                originalDate == null ? null : BalanceEntries.at(originalDate, "08:30"));
    }

    @Test
    void Q_502_paymentShowsPayerNoteAndBankCode() {
        BalanceEntry line = StatementText.line(
                source(
                        TransactionType.BANK_TRANSFER_PAYMENT,
                        2_000_000,
                        "FT26278",
                        false,
                        null,
                        "Trần Văn Dũng",
                        "Nộp tháng 10",
                        null,
                        null),
                null,
                null);

        assertThat(line.description()).isEqualTo("Người nộp: Trần Văn Dũng; Nộp tháng 10");
        assertThat(line.reference()).isEqualTo("Mã GD ngân hàng FT26278");
    }

    /** Q-483: chuyển khoản mới không có mã ngân hàng, ghi kèm bill thì tham chiếu ghi theo bill. */
    @Test
    void Q_502_transferWithBillReferencesTheBill() {
        BalanceEntry line = StatementText.line(
                source(
                        TransactionType.BANK_TRANSFER_PAYMENT,
                        17_000_000,
                        null,
                        true,
                        null,
                        "Lý Văn Bò",
                        null,
                        null,
                        null),
                null,
                null);

        assertThat(line.reference()).isEqualTo("Theo bill chuyển khoản");
    }

    @Test
    void Q_502_statementPaymentShowsTheStatementPeriodNotItsId() {
        StatementSource s =
                source(TransactionType.STATEMENT_PAYMENT, -1_300_000, null, false, 123L, null, null, null, null);

        assertThat(StatementText.line(s, null, "Bảng chi phí tháng 10/2026").reference())
                .isEqualTo("Bảng chi phí tháng 10/2026");
        assertThat(StatementText.line(s, null, null).reference()).isEqualTo("Bảng chi phí số 123");
        assertThat(StatementText.line(s, null, null).description()).isNull();
    }

    @Test
    void Q_502_adjustmentShowsReasonAndTheTransactionItCorrects() {
        BalanceEntry line = StatementText.line(
                source(TransactionType.ADJUSTMENT, -200_000, null, false, null, null, null, "Nhập thừa", "2026-10-05"),
                null,
                null);

        assertThat(line.description()).isEqualTo("Lý do: Nhập thừa");
        assertThat(line.reference()).isEqualTo("Điều chỉnh giao dịch lúc 05/10/2026 08:30");
    }

    @Test
    void Q_502_refundShowsRecipient() {
        BalanceEntry line = StatementText.line(
                source(TransactionType.REFUND, -500_000, null, false, null, null, null, null, null),
                "Lê Thị Hoa",
                null);

        assertThat(line.description()).isEqualTo("Người nhận: Lê Thị Hoa");
    }

    @Test
    void Q_502_methodOnlyForMoneyMovingIntoOrOutOfTheFacility() {
        assertThat(StatementText.showsMethod(TransactionType.CASH_PAYMENT)).isTrue();
        assertThat(StatementText.showsMethod(TransactionType.DEPOSIT_REFUND)).isTrue();
        assertThat(StatementText.showsMethod(TransactionType.STATEMENT_PAYMENT)).isFalse();
        assertThat(StatementText.showsMethod(TransactionType.ADJUSTMENT)).isFalse();
        assertThat(StatementText.showsMethod(TransactionType.DEPOSIT_OFFSET)).isFalse();
    }
}
