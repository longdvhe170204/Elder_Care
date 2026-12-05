package com.eldercare.backend.billing.balance.internal.export.domain;

import com.eldercare.backend.billing.balance.internal.transaction.domain.BalanceEntry;
import com.eldercare.backend.billing.balance.internal.transaction.domain.Ledger;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionStatus;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionType;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Tổng hợp số dư theo khoảng ngày (017 FR-025 (b); Q-386, tên theo Q-500, khuôn bảng tổng hợp công nợ theo Q-501;
 * research E-11): tổng tiền gia đình nộp (nộp tiền mặt, chuyển khoản, thu cọc), tổng đã trừ theo bảng chi phí (trị tuyệt
 * đối của giao dịch thanh toán bảng; bảng tổng âm làm giảm tổng), tổng tiền hoàn (hoàn tiền, hoàn cọc), danh sách hồ sơ có
 * số dư âm cuối khoảng kèm số còn nợ, và (Q-501) đầu kỳ, phát sinh, cuối kỳ của từng sổ theo từng hồ sơ để đối chiếu. Chỉ
 * giao dịch Đã xác nhận; không tách theo phương thức (Q-385).
 */
public record IncomeExpenseReport(
        long totalPaid, long totalDeducted, long totalRefunded, List<Debtor> debtors, List<Row> rows) {

    /** Hồ sơ còn nợ: {@code debt} là số dương = −số dư cuối khoảng. */
    public record Debtor(long residentId, long debt) {}

    /**
     * Đầu kỳ và phát sinh trong khoảng của một sổ: {@code deducted}, {@code refunded} là số dương làm giảm sổ;
     * {@code offset} (cấn trừ tiền cọc), {@code adjusted} (điều chỉnh đã duyệt) có dấu.
     */
    public record Movement(long opening, long paid, long deducted, long refunded, long offset, long adjusted) {

        static final Movement ZERO = new Movement(0, 0, 0, 0, 0, 0);

        public long closing() {
            return opening + paid - deducted - refunded + offset + adjusted;
        }

        Movement plus(Movement o) {
            return new Movement(
                    opening + o.opening,
                    paid + o.paid,
                    deducted + o.deducted,
                    refunded + o.refunded,
                    offset + o.offset,
                    adjusted + o.adjusted);
        }

        boolean isEmpty() {
            return equals(ZERO);
        }
    }

    /** Sổ số dư và sổ tiền cọc của một hồ sơ trong khoảng (Q-501, phần III). */
    public record Row(long residentId, Movement balance, Movement deposit) {}

    private static final Set<TransactionType> PAID = Set.of(
            TransactionType.CASH_PAYMENT, TransactionType.BANK_TRANSFER_PAYMENT, TransactionType.DEPOSIT_RECEIPT);
    private static final Set<TransactionType> REFUNDED = Set.of(TransactionType.REFUND, TransactionType.DEPOSIT_REFUND);

    /** Tổng các dòng của sổ số dư. */
    public Movement balanceTotals() {
        return rows.stream().map(Row::balance).reduce(Movement.ZERO, Movement::plus);
    }

    /** Tổng các dòng của sổ tiền cọc. */
    public Movement depositTotals() {
        return rows.stream().map(Row::deposit).reduce(Movement.ZERO, Movement::plus);
    }

    /**
     * @param entries giao dịch của mọi hồ sơ tới hết ngày {@code to} (lọc lại theo trạng thái ở đây; giao dịch trước
     *     {@code from} vào đầu kỳ)
     * @param balanceAtEnd số dư (sổ số dư) của từng hồ sơ tại hết ngày {@code to}
     */
    public static IncomeExpenseReport of(
            List<BalanceEntry> entries, Map<Long, Long> balanceAtEnd, LocalDate from, LocalDate to) {
        Instant start = from.atStartOfDay(BusinessTime.ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(BusinessTime.ZONE).toInstant();
        List<BalanceEntry> confirmed = entries.stream()
                .filter(entry -> entry.status() == TransactionStatus.CONFIRMED)
                .filter(entry -> entry.at().isBefore(end))
                .toList();
        List<BalanceEntry> inRange =
                confirmed.stream().filter(entry -> !entry.at().isBefore(start)).toList();
        List<Debtor> debtors = balanceAtEnd.entrySet().stream()
                .filter(balance -> balance.getValue() < 0)
                .map(balance -> new Debtor(balance.getKey(), -balance.getValue()))
                .sorted(Comparator.comparingLong(Debtor::debt).reversed().thenComparingLong(Debtor::residentId))
                .toList();
        return new IncomeExpenseReport(
                sum(inRange, PAID),
                -sum(inRange, Set.of(TransactionType.STATEMENT_PAYMENT)),
                -sum(inRange, REFUNDED),
                debtors,
                rows(confirmed, start));
    }

    private static List<Row> rows(List<BalanceEntry> confirmed, Instant start) {
        Map<Long, Movement[]> byResident = new TreeMap<>();
        for (BalanceEntry entry : confirmed) {
            Movement[] ledgers =
                    byResident.computeIfAbsent(entry.residentId(), id -> new Movement[] {Movement.ZERO, Movement.ZERO});
            int i = entry.ledger() == Ledger.DEPOSIT ? 1 : 0;
            ledgers[i] = ledgers[i].plus(movement(entry, entry.at().isBefore(start)));
        }
        return byResident.entrySet().stream()
                .filter(e -> !(e.getValue()[0].isEmpty() && e.getValue()[1].isEmpty()))
                .map(e -> new Row(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .toList();
    }

    private static Movement movement(BalanceEntry entry, boolean opening) {
        long a = entry.amount();
        if (opening) {
            return new Movement(a, 0, 0, 0, 0, 0);
        }
        return switch (entry.type()) {
            case CASH_PAYMENT, BANK_TRANSFER_PAYMENT, DEPOSIT_RECEIPT -> new Movement(0, a, 0, 0, 0, 0);
            case STATEMENT_PAYMENT -> new Movement(0, 0, -a, 0, 0, 0);
            case REFUND, DEPOSIT_REFUND -> new Movement(0, 0, 0, -a, 0, 0);
            case DEPOSIT_OFFSET -> new Movement(0, 0, 0, 0, a, 0);
            case ADJUSTMENT -> new Movement(0, 0, 0, 0, 0, a);
        };
    }

    private static long sum(List<BalanceEntry> entries, Set<TransactionType> types) {
        return entries.stream()
                .filter(entry -> types.contains(entry.type()))
                .mapToLong(BalanceEntry::amount)
                .sum();
    }
}
