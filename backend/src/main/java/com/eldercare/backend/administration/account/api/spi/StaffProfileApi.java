package com.eldercare.backend.administration.account.api.spi;

import com.eldercare.backend.common.Role;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * SPI: hồ sơ nhân viên cho tạo, khóa, mở khóa tài khoản (FR-004, FR-004a, FR-011). Khai báo ở 002 để tránh vòng M15 ↔
 * M09; M09 (008) cài (008 contracts mục 1.1).
 */
public interface StaffProfileApi {

    StaffStatus status(long staffId, LocalDate date);

    /** Vai trò hệ thống ứng với chức danh; rỗng khi chức danh không dùng hệ thống (FR-004a). */
    Optional<Role> positionRole(long staffId);

    /**
     * Tạo hồ sơ nhân viên tối thiểu (họ tên, chức danh ứng với vai trò) cho công cụ khởi tạo Quản lý viện đầu tiên;
     * trả id hồ sơ (002 T016; BR-M15-22, FR-004b). Chạy trong transaction của lệnh gọi.
     */
    long createMinimal(String fullName, Role positionRole);

    /** Họ tên trên hồ sơ nhân viên, cho {@code AccountApi.fullName} (002 T032a). */
    Optional<String> fullName(long staffId);

    /** Như {@link #fullName} cho nhiều hồ sơ, dùng cho danh sách (NFR-03); hồ sơ không có thì không có khóa. */
    default Map<Long, String> fullNames(Collection<Long> staffIds) {
        Map<Long, String> names = new HashMap<>();
        staffIds.forEach(id -> fullName(id).ifPresent(name -> names.put(id, name)));
        return names;
    }

    /**
     * Số điện thoại liên hệ trên hồ sơ nhân viên, cho tin nhắn của 009 (FR-016, FR-019; luật "Đổi api", chủ dự án duyệt
     * 2026-10-23); rỗng khi hồ sơ không có số.
     */
    Optional<String> phoneNumber(long staffId);

    /**
     * Id hồ sơ nhân viên có số điện thoại cùng khóa {@link PhoneNumbers#key} với {@code phoneKey}, cho tự đặt lại mật
     * khẩu bằng số (FR-052a; bổ sung 2026-11-29, chủ dự án chốt).
     */
    List<Long> staffIdsWithPhone(String phoneKey);

    /** Email trên hồ sơ nhân viên, cho trang Tài khoản của tôi ({@code GET /me}; bổ sung 2026-11-09, chủ dự án duyệt). */
    Optional<String> email(long staffId);

    /**
     * Nhân viên tự sửa liên hệ trên hồ sơ của mình ({@code PUT /me/contact}; bổ sung 2026-11-09, chủ dự án duyệt): ghi số
     * điện thoại, email (null là xóa) và nhật ký STAFF_UPDATED. 002 đã kiểm mật khẩu, định dạng và báo số cũ. Chạy trong
     * transaction của lệnh gọi.
     */
    void updateContact(long staffId, String phoneNumber, String email);
}
