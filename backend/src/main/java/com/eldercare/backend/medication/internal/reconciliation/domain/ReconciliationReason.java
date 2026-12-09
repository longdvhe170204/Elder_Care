package com.eldercare.backend.medication.internal.reconciliation.domain;

/**
 * Reason for creating medication reconciliation (FR-034, FR-034b, Q-340).
 */
public enum ReconciliationReason {
    /** Upon resident admission */
    ADMISSION,
    /** Upon resident return from hospital treatment */
    HOSPITAL_RETURN,
    /** Professional clinical request (requires explicit reason, does not suspend prescriptions or set deadline) */
    PROFESSIONAL_REQUEST,
    /**
     * Đối chiếu toa mới (Q-518): gộp trở về từ bệnh viện và rà soát chuyên môn; người cao tuổi đã có đơn và có toa mới.
     * Hạn đối chiếu chỉ có khi lệnh Ghi nhận trở về đã đặt hạn (BR-M07-09). Hai loại cũ chỉ còn ở phiếu đã lập.
     */
    NEW_PRESCRIPTION
}
