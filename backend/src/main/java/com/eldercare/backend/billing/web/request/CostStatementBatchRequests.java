package com.eldercare.backend.billing.web.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Thân lệnh gửi chốt, chốt nhiều bảng chi phí (BF-09, Q-486). */
public final class CostStatementBatchRequests {
    private CostStatementBatchRequests() {}

    @Schema(name = "CostStatementSubmitBatch")
    public record Submit(@NotEmpty @Size(max = 200) List<@NotNull @Positive Long> statementIds) {}

    @Schema(name = "CostStatementFinalizeBatch")
    public record Finalize(
            @NotEmpty @Size(max = 200) List<@NotNull @Valid Target> statements,
            @Size(max = 2000) String excessApprovalReason) {
        public Map<Long, Long> expectedTotals() {
            var totals = new LinkedHashMap<Long, Long>();
            statements.forEach(t -> totals.putIfAbsent(t.statementId(), t.expectedTotal()));
            return totals;
        }
    }

    @Schema(name = "CostStatementFinalizeTarget")
    public record Target(
            @NotNull @Positive Long statementId, @NotNull Long expectedTotal) {}
}
