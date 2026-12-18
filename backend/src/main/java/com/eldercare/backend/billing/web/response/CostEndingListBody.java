package com.eldercare.backend.billing.web.response;

import com.eldercare.backend.billing.api.dto.CostStatementView;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** Q-546: các kỳ của lần gom chi phí kết thúc lưu trú, theo tháng, kèm tổng cộng. */
@Schema(name = "CostEndingList")
public record CostEndingListBody(long residentId, long total, List<CostStatementBody> statements) {
    public static CostEndingListBody of(long residentId, List<CostStatementView> statements) {
        return new CostEndingListBody(
                residentId,
                statements.stream()
                        .mapToLong(s -> s.total() == null ? 0 : s.total())
                        .sum(),
                statements.stream().map(CostStatementBody::of).toList());
    }
}
