package com.eldercare.backend.billing.balance.internal.export.domain;

import com.eldercare.backend.billing.balance.internal.transaction.domain.BalanceEntry;
import java.time.Instant;

/**
 * Giao dịch Đã xác nhận kèm các trường để dựng diễn giải, tham chiếu của sao kê (017 FR-025 (a), Q-502): {@code entry}
 * chưa có tham chiếu, diễn giải; {@code recipient} là JSON người nhận tiền hoàn; {@code originalAt} là thời điểm của giao
 * dịch được điều chỉnh; {@code hasBill}: chuyển khoản ghi kèm ảnh bill (Q-483).
 */
public record StatementSource(
        BalanceEntry entry,
        String bankTransactionCode,
        boolean hasBill,
        Long costStatementId,
        String payerName,
        String recipient,
        String note,
        String reason,
        Instant originalAt) {}
