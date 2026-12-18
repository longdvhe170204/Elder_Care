package com.eldercare.backend.billing.internal.procurement.domain;

import com.eldercare.backend.billing.api.dto.ProcurementStatus;
import com.eldercare.backend.roombedallocation.api.dto.ProcurementSourceType;
import com.eldercare.backend.roombedallocation.api.dto.ProcurementType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Một dòng {@code procurement_request} (019 data-model mục 3, 0.1); tiền theo đồng. */
public record ProcurementRequestRow(
        long id,
        long departmentId,
        long createdByStaffId,
        ProcurementType type,
        String priority,
        Instant neededBy,
        List<Long> relatedFileIds,
        List<Line> lines,
        long estimatedTotal,
        String reason,
        LocalDate neededOn,
        Map<String, Object> reference,
        Long originalRequestId,
        Long approvedAmount,
        String reductionReason,
        Long decidedByStaffId,
        Instant approvedAt,
        Long actualAmount,
        LocalDate purchasedOn,
        String supplier,
        List<Long> receiptFileIds,
        Long purchaseRecordedByStaffId,
        Instant purchaseRecordedAt,
        String reconciliationResult,
        Long discrepancyAmount,
        String discrepancyResolution,
        Long reconciledByStaffId,
        String excessReason,
        Instant excessApprovedAt,
        Long excessApprovedByStaffId,
        Instant refundConfirmedAt,
        Long refundConfirmedByStaffId,
        Instant refundRequestedAt,
        List<LinkedSource> linkedSources,
        ProcurementStatus status,
        String statusReason,
        Instant createdAt,
        Instant lockedAt,
        int version,
        String approvalBasis,
        String urgentReason,
        boolean selfAdvanced,
        Advance advance,
        Reimbursement reimbursement,
        Instant awaitingReimbursementAt,
        Refund refund,
        boolean supplierPaidDirectly) {

    /** Dòng của yêu cầu (yeu_cau_mua_sam_dong); trường thuốc chỉ có ở loại MEDICATION (FR-008d). */
    public record Line(
            String name,
            BigDecimal quantity,
            long estimatedUnitPrice,
            long amount,
            Long residentId,
            Long prescriptionId,
            String activeIngredient,
            String strength,
            String dosageForm,
            String unit,
            Long urgentItemId) {}

    /** Nguồn gắn (mua_sam_gan_nguon; DBR-36): tài sản mua mới hoặc lần bảo trì thuê ngoài. */
    public record LinkedSource(ProcurementSourceType sourceType, long sourceId, long amount, Instant linkedAt) {}

    /** Kế toán ghi đã đưa tiền cho bộ phận (BR-M11-25, Q-470): người nhận là Phụ trách bộ phận lúc ghi. */
    public record Advance(long amount, LocalDate on, String method, Long recordedByStaffId, Long recipientStaffId) {}

    /** Kế toán ghi đã trả cho người mua (BR-M11-25; từ Q-543 là phần chênh dương ghi khi xác nhận khớp). */
    public record Reimbursement(long amount, LocalDate on, String method, String reason, Long byStaffId) {}

    /** Bộ phận đã hoàn lại phần tạm ứng thừa, Kế toán ghi khi xác nhận khớp (BR-M11-25, Q-543). */
    public record Refund(long amount, LocalDate on, String method) {}

    /** BR-M11-24: mua gấp theo bảng Hàng được phép mua gấp, mặc nhiên được duyệt. */
    public boolean urgentList() {
        return "URGENT_LIST".equals(approvalBasis);
    }

    public long linkedSourceTotal() {
        return linkedSources.stream().mapToLong(LinkedSource::amount).sum();
    }
}
