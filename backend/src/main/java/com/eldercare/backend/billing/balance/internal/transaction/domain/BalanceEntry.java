package com.eldercare.backend.billing.balance.internal.transaction.domain;

import java.time.Instant;

/**
 * Một dòng giao dịch làm đầu vào cho sao kê, tổng hợp số dư (017 FR-025). {@code amount} có dấu (nộp dương, trừ bảng và
 * hoàn âm), đơn vị đồng; {@code reference} là chứng từ để in ở cột tham chiếu (mã giao dịch ngân hàng, bảng chi phí);
 * {@code description} là diễn giải của sao kê (người nộp, người nhận, lý do, ghi chú; Q-502), {@code null} khi không cần.
 */
public record BalanceEntry(
        long residentId,
        Ledger ledger,
        TransactionType type,
        long amount,
        Instant at,
        TransactionStatus status,
        PaymentMethod method,
        String reference,
        String description) {

    /** Dòng không có diễn giải (tổng hợp số dư, bảng quyết toán). */
    public BalanceEntry(
            long residentId,
            Ledger ledger,
            TransactionType type,
            long amount,
            Instant at,
            TransactionStatus status,
            PaymentMethod method,
            String reference) {
        this(residentId, ledger, type, amount, at, status, method, reference, null);
    }
}
