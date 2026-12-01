package com.eldercare.backend.administration.account.api.spi;

/**
 * Phần hồ sơ người cao tuổi tài khoản cần.
 *
 * @param inResidence trạng thái Đang lưu trú (FR-067)
 * @param finalStatus đã ở trạng thái cuối: Kết thúc lưu trú, Qua đời, Hủy tiếp nhận (FR-072 (a), FR-073)
 * @param profileCode mã hồ sơ, gốc của tên đăng nhập tự sinh (FR-001a, Q-493)
 */
public record ResidentProfileView(String fullName, boolean inResidence, boolean finalStatus, String profileCode) {}
