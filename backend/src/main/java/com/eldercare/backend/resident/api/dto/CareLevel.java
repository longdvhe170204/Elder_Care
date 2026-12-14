package com.eldercare.backend.resident.api.dto;

/** Mức chăm sóc (3 mức); không có thang điểm. */
public enum CareLevel {
    BASIC("Cơ bản"),
    REGULAR("Thường xuyên"),
    SPECIAL("Đặc biệt");

    private final String label;

    CareLevel(String label) {
        this.label = label;
    }

    /** Tên hiển thị tiếng Việt, dùng trong thông báo và việc của tôi (kiểm thử 2026-12-17: không hiện mã SPECIAL). */
    public String label() {
        return label;
    }
}
