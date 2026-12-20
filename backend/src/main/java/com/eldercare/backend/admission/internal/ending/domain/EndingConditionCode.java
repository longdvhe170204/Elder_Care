package com.eldercare.backend.admission.internal.ending.domain;

/**
 * Mã điều kiện kết thúc lưu trú dùng chung với 006, 007, 010, 013, 017 (research T-09, module-interfaces mục 2.1; glossary
 * mục 10.3). (f) hợp đồng được xử lý và (g) giường được giải phóng do hệ thống làm khi lệnh chạy nên chỉ hiển thị "Tự động".
 * {@code END_E_HANDOVER} do 004 cài. Dòng (h) gộp {@code END_H_SETTLEMENT} (ba ý về tiền) và
 * {@code END_H_SETTLEMENT_CONFIRMATION} (không còn giao dịch Chờ duyệt, Kế toán đã xác nhận quyết toán). Không điều kiện
 * nào có ngoại lệ (Q-541 cho (a) → (d), Q-522 cho (h)); ngoại lệ đã duyệt trước đây chỉ còn để tra cứu.
 * {@code END_D_ALERTS_INCIDENTS} không còn là điều kiện (nhóm chốt 2026-12-19), giữ mã để đọc ngoại lệ cũ.
 */
public enum EndingConditionCode {
    END_A_COSTS(false),
    END_B_BELONGINGS(false),
    END_C_STORED_MEDICATION(false),
    END_D_ALERTS_INCIDENTS(false),
    END_E_HANDOVER(false),
    END_H_SETTLEMENT(false),
    END_H_SETTLEMENT_CONFIRMATION(false);

    private final boolean waivable;

    EndingConditionCode(boolean waivable) {
        this.waivable = waivable;
    }

    /** Luôn false từ Q-541, Q-522 (FR-064 đã bỏ). */
    public boolean waivable() {
        return waivable;
    }
}
