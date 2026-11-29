package com.eldercare.backend.admission.api.dto;

/** Loại dịch vụ (FR-034). */
public enum ServiceType {
    CARE,
    RESIDENCY_FEE,
    DAY_CARE_SESSION,
    REHABILITATION,
    ACTIVITY,
    MEDICAL_ESCORT,
    /** Chỉ còn ở dữ liệu cũ: viện không khám chữa bệnh, không tạo mới (Q-461, Q-464). */
    INJECTION,
    FAMILY_STAY,
    MEAL,
    FACILITY_SUPPLIED_MEDICATION,
    /** Vật phẩm tiêu hao tính phí (tã, bỉm, sữa; nghiệp vụ 6.4). */
    CONSUMABLE,
    /** Vật tư y tế (Q-269: được mua gấp vượt số đã đồng ý). */
    MEDICAL_SUPPLY,
    OTHER,
    /** Phụ phí chăm sóc theo tháng cho người yếu: sonde, thay băng, mở khí quản, oxy (Q-464). */
    CARE_SUPPLEMENT;
}
