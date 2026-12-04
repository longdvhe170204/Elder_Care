package com.eldercare.backend.billing.web.response;

import com.eldercare.backend.billing.api.dto.*;
import com.eldercare.backend.billing.internal.period.domain.StatementProgress;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(name = "CostStatement")
public record CostStatementBody(
        long id,
        String period,
        long residentId,
        CostStatementType statementType,
        boolean finalPeriod,
        LocalDate throughDate,

        @Schema(allowableValues = {"OPEN", "AWAITING_FINALIZATION", "FINALIZED"})
        String status,

        List<CostTypeTotal> totalsByType,
        Long total,
        List<CostItemBody> items,

        @Schema(
                description =
                        "Chỉ có ở danh sách: số khoản theo trạng thái và việc xuất kế toán (BF-09 việc tiếp theo)")
        Progress progress) {
    public static CostStatementBody of(CostStatementView v) {
        return of(v, null);
    }

    public static CostStatementBody of(CostStatementView v, StatementProgress progress) {
        return new CostStatementBody(
                v.id(),
                v.period(),
                v.residentId(),
                v.statementType(),
                v.finalPeriod(),
                v.throughDate(),
                v.status(),
                v.totalsByType(),
                v.total(),
                v.items() == null
                        ? null
                        : v.items().stream().map(CostItemBody::of).toList(),
                progress == null ? null : Progress.of(progress));
    }

    @Schema(name = "CostStatementProgress")
    public record Progress(
            @Schema(description = "Khoản Nháp, Hành chính cần kiểm tra hoặc hủy")
            int draftItems,

            @Schema(description = "Khoản Đã kiểm tra, chưa duyệt")
            int checkedItems,

            @Schema(description = "Trong số khoản Đã kiểm tra: khoản nhập tay, mua hộ, điều chỉnh phải duyệt riêng")
            int checkedItemsNeedingOwnApproval,

            @Schema(description = "Khoản Đã duyệt") int approvedItems,

            @Schema(description = "Khoản chưa có đơn giá, số tiền")
            int unpricedItems,

            @Schema(description = "Bảng đã có lần xuất cho kế toán")
            boolean exported) {
        static Progress of(StatementProgress p) {
            return new Progress(
                    p.draft(), p.checked(), p.checkedNeedingOwnApproval(), p.approved(), p.unpriced(), p.exported());
        }
    }
}
