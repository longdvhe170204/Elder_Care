package com.eldercare.backend.billing.balance.web.request;

import com.eldercare.backend.billing.balance.internal.ledger.domain.Payments;
import com.eldercare.backend.billing.balance.internal.transaction.domain.Ledger;
import com.eldercare.backend.billing.balance.web.request.BankTransferPaymentRequest.Line;
import com.eldercare.backend.common.error.InvalidValueException;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/**
 * Thân {@code POST /residents/{residentId}/cash-payments} (FR-005): ghi chú ghi được số chứng từ của phần mềm kế toán. Q-484:
 * {@code lines} (một dòng số dư, một dòng cọc) ghi hai dòng trong một lệnh; có {@code lines} thì bỏ qua {@code ledger},
 * {@code amount}, không có thì hai trường đó bắt buộc.
 */
public record CashPaymentRequest(
        Ledger ledger,
        @Schema(minimum = "1") Long amount,
        @Size(min = 1, max = 2) List<@Valid Line> lines,
        @NotBlank String payerName,
        @NotNull Instant receivedAt,
        String note) {

    public Payments.Cash cash() {
        if (lines != null) {
            return new Payments.Cash(
                    lines.stream()
                            .map(l -> new Payments.TransferLine(l.ledger(), l.amount()))
                            .toList(),
                    payerName,
                    receivedAt,
                    note);
        }
        if (ledger == null || amount == null) {
            throw new InvalidValueException("Nhập sổ và số tiền, hoặc các dòng lines");
        }
        return new Payments.Cash(ledger, amount, payerName, receivedAt, note);
    }
}
