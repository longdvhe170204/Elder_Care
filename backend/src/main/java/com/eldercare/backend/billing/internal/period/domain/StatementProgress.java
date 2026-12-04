package com.eldercare.backend.billing.internal.period.domain;

/**
 * Tiến độ của một bảng chi phí để màn danh sách nêu việc tiếp theo (BF-09, 2026-12-03): đếm khoản theo trạng thái, không
 * gợi ý hay chọn khoản thay người dùng (Q-306, Q-307). {@code checkedNeedingOwnApproval} là khoản nhập tay, mua hộ, điều
 * chỉnh Đã kiểm tra, phải duyệt riêng; {@code unpriced} là khoản chưa có đơn giá; {@code exported} là bảng đã có lần xuất
 * cho kế toán.
 */
public record StatementProgress(
        int draft, int checked, int checkedNeedingOwnApproval, int approved, int unpriced, boolean exported) {
    public static final StatementProgress EMPTY = new StatementProgress(0, 0, 0, 0, 0, false);
}
