package com.eldercare.backend.billing.balance.internal.export.domain;

import com.eldercare.backend.billing.balance.internal.transaction.domain.BalanceEntry;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionType;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Chữ của từng dòng sao kê (017 FR-025 (a), Q-502): diễn giải (người nộp, người nhận, lý do, ghi chú), tham chiếu là
 * chứng từ người đọc hiểu được (mã giao dịch ngân hàng hoặc bill chuyển khoản, bảng chi phí theo kỳ, giao dịch được điều chỉnh), phương thức chỉ
 * in với giao dịch có tiền vào, ra.
 */
public final class StatementText {

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(BusinessTime.ZONE);

    /** Loại giao dịch có tiền thật vào hoặc ra viện; các loại khác là bút toán nội bộ, không in phương thức. */
    private static final Set<TransactionType> MONEY_MOVES = EnumSet.of(
            TransactionType.CASH_PAYMENT,
            TransactionType.BANK_TRANSFER_PAYMENT,
            TransactionType.REFUND,
            TransactionType.DEPOSIT_RECEIPT,
            TransactionType.DEPOSIT_REFUND);

    private StatementText() {}

    public static boolean showsMethod(TransactionType type) {
        return MONEY_MOVES.contains(type);
    }

    /**
     * Dòng sao kê đủ chữ. {@code recipientName} là họ tên người nhận tiền hoàn đã tra; {@code statementLabel} là tên bảng
     * chi phí (ví dụ "Bảng chi phí tháng 11/2026"), {@code null} khi không tra được.
     */
    public static BalanceEntry line(StatementSource source, String recipientName, String statementLabel) {
        BalanceEntry e = source.entry();
        return new BalanceEntry(
                e.residentId(),
                e.ledger(),
                e.type(),
                e.amount(),
                e.at(),
                e.status(),
                e.method(),
                reference(source, statementLabel),
                description(source, recipientName));
    }

    static String description(StatementSource s, String recipientName) {
        List<String> parts = new ArrayList<>();
        TransactionType type = s.entry().type();
        switch (type) {
            case CASH_PAYMENT, BANK_TRANSFER_PAYMENT, DEPOSIT_RECEIPT -> add(parts, "Người nộp: ", s.payerName());
            case REFUND, DEPOSIT_REFUND -> add(parts, "Người nhận: ", recipientName);
            case ADJUSTMENT -> add(parts, "Lý do: ", s.reason());
            default -> {}
        }
        if (s.note() != null && !s.note().isBlank() && !s.note().equals(s.reason())) {
            parts.add(s.note().strip());
        }
        return parts.isEmpty() ? null : String.join("; ", parts);
    }

    static String reference(StatementSource s, String statementLabel) {
        if (s.bankTransactionCode() != null && !s.bankTransactionCode().isBlank()) {
            return "Mã GD ngân hàng " + s.bankTransactionCode();
        }
        // Q-483: chuyển khoản mới không còn mã ngân hàng, ghi kèm ảnh bill
        if (s.hasBill()) {
            return "Theo bill chuyển khoản";
        }
        if (s.costStatementId() != null) {
            return statementLabel != null ? statementLabel : "Bảng chi phí số " + s.costStatementId();
        }
        if (s.entry().type() == TransactionType.ADJUSTMENT && s.originalAt() != null) {
            return "Điều chỉnh giao dịch lúc " + DATE_TIME.format(s.originalAt());
        }
        return null;
    }

    private static void add(List<String> parts, String label, String value) {
        if (value != null && !value.isBlank()) {
            parts.add(label + value.strip());
        }
    }
}
