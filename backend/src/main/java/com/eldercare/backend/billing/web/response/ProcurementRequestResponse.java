package com.eldercare.backend.billing.web.response;

import com.eldercare.backend.billing.api.dto.ProcurementStatus;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementLineId;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementRequestRow;
import com.eldercare.backend.billing.web.request.ProcurementRequestWrite;
import com.eldercare.backend.roombedallocation.api.dto.ProcurementType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * 019 T008, T027: phản hồi {@code ProcurementRequest} của api-019; id dòng theo {@link ProcurementLineId}.
 * {@code received} chỉ có ở loại MEDICATION (FR-008d), dịch vụ tính từ {@code ProcurementIntakePort} của 006.
 */
@Schema(name = "ProcurementRequest")
public record ProcurementRequestResponse(
        Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long departmentId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ProcurementType type,
        @Schema(allowableValues = {"NORMAL", "URGENT"}) String priority,
        Instant neededBy,
        List<Long> relatedFileIds,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ProcurementRequestWrite.Line> lines,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String reason,
        LocalDate neededOn,
        Map<String, Object> reference,
        Long originalRequestId,
        Long estimatedTotal,
        Long approvedAmount,
        Long actualAmount,

        @Schema(description = "Ngày mua đã ghi (BF-18, bổ sung 2026-12-04)")
        LocalDate purchasedOn,

        @Schema(description = "Nhà cung cấp đã ghi (bổ sung 2026-12-04)")
        String supplier,

        @Schema(description = "Chứng từ đã ghi, mở qua GET /files/{id} (bổ sung 2026-12-04)")
        List<Long> receiptFileIds,

        @Schema(description = "Lý do vượt số được duyệt quá CFG-M11-07 (BR-M11-18); có khi Phụ trách bộ phận ghi vượt")
        String excessReason,

        @Schema(description = "Quản lý viện đã chấp nhận phần vượt")
        Boolean excessApproved,

        @Schema(allowableValues = {"ACCEPT_DISCREPANCY", "REQUEST_REFUND"})
        String discrepancyResolution,

        ProcurementStatus status,
        Long linkedSourceTotal,
        @Schema(accessMode = Schema.AccessMode.READ_ONLY) Boolean received,

        @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Phiên bản cho If-Match của PUT")
        Integer version,

        @Schema(accessMode = Schema.AccessMode.READ_ONLY) Long createdByStaffId,

        @Schema(
                allowableValues = {"MANAGER", "URGENT_LIST"},
                description = "URGENT_LIST: mua gấp theo bảng Hàng được phép mua gấp, mặc nhiên được duyệt (Q-469)")
        String approvalBasis,

        @Schema(description = "Lý do không chờ duyệt được; chỉ khi approvalBasis = URGENT_LIST")
        String urgentReason,

        @Schema(description = "Người mua tự bỏ tiền: mua gấp theo bảng, hoặc yêu cầu đánh dấu tự ứng trước Q-543")
        Boolean selfAdvanced,

        @Schema(description = "Đã đưa tiền cho bộ phận (Q-470); chỉ có khi đã ghi")
        AdvanceBody advance,

        @Schema(
                description =
                        "Đã trả cho người mua (Q-470; từ Q-543 ghi ở confirm-match: phần chênh dương); chỉ có khi đã ghi")
        ReimbursementBody reimbursement,

        @Schema(description = "Bộ phận đã hoàn lại phần tạm ứng thừa khi đối chiếu (Q-543); chỉ có khi đã ghi")
        RefundBody refund,

        @Schema(description = "Kế toán ghi viện đã trả thẳng nhà cung cấp khi đối chiếu (Q-543)")
        Boolean supplierPaidDirectly,

        @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Chỉ để hiện nút")
        List<String> allowedCommands) {

    @Schema(name = "ProcurementAdvance")
    public record AdvanceBody(
            Long amount,
            LocalDate date,

            @Schema(allowableValues = {"CASH", "BANK_TRANSFER"})
            String method,

            Long recipientStaffId) {}

    @Schema(name = "ProcurementReimbursement")
    public record ReimbursementBody(
            Long amount,
            LocalDate date,

            @Schema(allowableValues = {"CASH", "BANK_TRANSFER"})
            String method,

            String reason) {}

    @Schema(name = "ProcurementRefund")
    public record RefundBody(
            Long amount,
            LocalDate date,

            @Schema(allowableValues = {"CASH", "BANK_TRANSFER"})
            String method) {}

    public static ProcurementRequestResponse of(
            ProcurementRequestRow row, Boolean received, List<String> allowedCommands) {
        return new ProcurementRequestResponse(
                row.id(),
                row.departmentId(),
                row.type(),
                row.priority(),
                row.neededBy(),
                row.relatedFileIds(),
                IntStream.range(0, row.lines().size())
                        .mapToObj(i -> ProcurementRequestWrite.Line.of(
                                ProcurementLineId.of(row.id(), i), row.lines().get(i)))
                        .toList(),
                row.reason(),
                row.neededOn(),
                row.reference(),
                row.originalRequestId(),
                row.estimatedTotal(),
                row.approvedAmount(),
                row.actualAmount(),
                row.purchasedOn(),
                row.supplier(),
                row.receiptFileIds() == null || row.receiptFileIds().isEmpty() ? null : row.receiptFileIds(),
                row.excessReason(),
                row.excessReason() == null ? null : row.excessApprovedAt() != null,
                row.discrepancyResolution(),
                row.status(),
                row.linkedSourceTotal(),
                received,
                row.version(),
                row.createdByStaffId(),
                row.approvalBasis(),
                row.urgentReason(),
                row.selfAdvanced(),
                row.advance() == null
                        ? null
                        : new AdvanceBody(
                                row.advance().amount(),
                                row.advance().on(),
                                row.advance().method(),
                                row.advance().recipientStaffId()),
                row.reimbursement() == null
                        ? null
                        : new ReimbursementBody(
                                row.reimbursement().amount(),
                                row.reimbursement().on(),
                                row.reimbursement().method(),
                                row.reimbursement().reason()),
                row.refund() == null
                        ? null
                        : new RefundBody(
                                row.refund().amount(),
                                row.refund().on(),
                                row.refund().method()),
                row.supplierPaidDirectly(),
                allowedCommands);
    }
}
