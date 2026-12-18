package com.eldercare.backend.billing.internal.provision.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** P-12/T004: 010 cài, chỉ balance/procurement gọi; tiền nguyên đồng có dấu. */
public interface CostForBalancePort {
    long unfinalizedTotal(long residentId);

    Optional<Long> baseDailyFee(long residentId, LocalDate date);

    Optional<FinalizedCostStatement> finalizedStatement(long statementId);

    /**
     * Q-546: các bảng Đã chốt của lần gom chi phí kết thúc lưu trú (bảng chốt từ lúc lập bảng kỳ cuối
     * {@code finalStatementId}), theo tháng; tên thuốc bị che.
     */
    List<com.eldercare.backend.billing.api.dto.CostStatementView> endingStatements(
            long residentId, long finalStatementId);
}
