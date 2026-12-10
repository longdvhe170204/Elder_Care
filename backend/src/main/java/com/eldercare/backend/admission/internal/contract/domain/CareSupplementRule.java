package com.eldercare.backend.admission.internal.contract.domain;

import com.eldercare.backend.resident.api.dto.CareLevel;

/**
 * Q-509 (2026-12-10): phụ phí chăm sóc (cho ăn qua sonde, thay băng, mở khí quản, oxy, hút đàm) là việc kỹ thuật y tế của
 * Điều dưỡng cho người phụ thuộc, chỉ đăng ký khi mức chăm sóc là Chăm sóc đặc biệt; áp cho hợp đồng nháp và yêu cầu thay
 * đổi lưu trú (thêm phụ phí, hạ mức khi còn phụ phí).
 */
public final class CareSupplementRule {
    public static final String CODE = "CARE_SUPPLEMENT_REQUIRES_SPECIAL";
    public static final String TYPE = "CARE_SUPPLEMENT";
    public static final String MESSAGE =
            "Phụ phí chăm sóc (sonde, thay băng, mở khí quản, oxy…) chỉ đăng ký được với mức Chăm sóc đặc biệt";

    private CareSupplementRule() {}

    public static boolean allowed(CareLevel level) {
        return level == CareLevel.SPECIAL;
    }
}
