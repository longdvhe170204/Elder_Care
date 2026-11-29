package com.eldercare.backend.staffing.internal.staff.domain;

/** Kết quả tạo hồ sơ (Q-465, FR-001d): account rỗng khi không tạo tài khoản; mật khẩu tạm chỉ đưa ra một lần. */
public record StaffCreation(StaffProfile profile, Account account) {
    public record Account(long accountId, String username, String temporaryPassword) {}
}
