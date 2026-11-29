package com.eldercare.backend.staffing.internal.staff.domain;

/**
 * Kết quả tạo hồ sơ (Q-465, FR-001d): account rỗng khi không tạo tài khoản; mật khẩu tạm chỉ đưa ra một lần.
 * {@code smsSent} (Q-466, FR-001e): nhà cung cấp đã nhận tin gửi tài khoản.
 */
public record StaffCreation(StaffProfile profile, Account account) {
    public record Account(long accountId, String username, String temporaryPassword, boolean smsSent) {}

    public StaffCreation withSmsSent(boolean sent) {
        return new StaffCreation(
                profile, new Account(account.accountId(), account.username(), account.temporaryPassword(), sent));
    }
}
