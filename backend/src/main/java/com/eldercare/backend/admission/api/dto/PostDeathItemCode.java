package com.eldercare.backend.admission.api.dto;

/** Mục của danh sách việc sau qua đời (004 FR-071). Provisional: tên chờ A, D, E duyệt. */
public enum PostDeathItemCode {
    BELONGINGS,
    STORED_MEDICATION,
    FINAL_PERIOD_COSTS,
    /** Không còn trong danh sách (nhóm chốt 2026-12-19); giữ mã để đọc kết quả đã ghi trước đó. */
    ALERTS_INCIDENTS,
    SETTLEMENT
}
