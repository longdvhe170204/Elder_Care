package com.eldercare.backend.billing.web.response;

import com.eldercare.backend.billing.internal.period.domain.StatementBatchResult;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** Kết quả gửi chốt, chốt nhiều bảng chi phí (BF-09, Q-469). */
@Schema(name = "CostStatementBatchResult")
public record CostStatementBatchBody(List<Long> succeededIds, List<Skipped> skipped) {
    public static CostStatementBatchBody of(StatementBatchResult result) {
        return new CostStatementBatchBody(
                result.succeededIds(),
                result.skipped().stream()
                        .map(s -> new Skipped(s.statementId(), s.errorCode(), s.reason()))
                        .toList());
    }

    @Schema(name = "CostStatementBatchSkipped")
    public record Skipped(long statementId, String errorCode, String reason) {}
}
