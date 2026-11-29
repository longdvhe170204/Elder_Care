package com.eldercare.backend.medication.internal.prescription.domain;

/**
 * Prescriber facility type (FR-005, FR-006, BR-M07-05).
 */
public enum PrescriberType {
    /** Đơn nội bộ cũ do Bác sĩ của viện kê: chỉ còn để xem lịch sử, không tạo mới (Q-461). */
    INTERNAL,
    /** External medical facility prescription (Hospital, Clinic) */
    EXTERNAL,
    /** Thuốc dùng khi cần do gia đình chuẩn bị, căn cứ là hướng dẫn của người đại diện, không có toa (Q-461). */
    FAMILY
}
