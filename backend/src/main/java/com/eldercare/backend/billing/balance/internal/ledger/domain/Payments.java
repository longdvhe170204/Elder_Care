package com.eldercare.backend.billing.balance.internal.ledger.domain;

import com.eldercare.backend.billing.balance.internal.transaction.domain.Ledger;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Dữ liệu lệnh ghi nhận tiền nộp (FR-005, FR-007; research E-05) và kết quả (schema {@code PaymentResult}). */
public final class Payments {

    private Payments() {}

    /** Tiền mặt; Q-484: một lệnh tối đa một dòng số dư và một dòng cọc như chuyển khoản. */
    public record Cash(List<TransferLine> lines, String payerName, Instant receivedAt, String note) {

        /** Một dòng (dạng trước Q-484). */
        public Cash(Ledger ledger, long amount, String payerName, Instant receivedAt, String note) {
            this(List.of(new TransferLine(ledger, amount)), payerName, receivedAt, note);
        }
    }

    public record TransferLine(Ledger ledger, long amount) {}

    public record Transfer(
            List<TransferLine> lines, LocalDate receivedOn, long billFileId, String payerName, String note) {}

    @Schema(name = "PaymentResult")
    public record Result(List<BalanceTransactionView> transactions, BalanceDetails balance) {}
}
