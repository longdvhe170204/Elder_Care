package com.eldercare.backend.administration.account.api;

import com.eldercare.backend.administration.account.api.dto.AccountView;
import com.eldercare.backend.administration.account.api.dto.StaffAccountCredentials;
import com.eldercare.backend.administration.auditlog.api.dto.Basis;
import com.eldercare.backend.common.Role;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Tra cứu tài khoản và tác động kèm lệnh của module khác (002 contracts/module-interfaces.md mục 1.6). 000 khai báo
 * trước {@code hasRole} (000 T025; plan 004, Q-338); 002 thêm các hàm còn lại (T008).
 */
public interface AccountApi {

    /** Khóa tài khoản khi nhân viên nghỉ việc; gọi trong transaction lệnh Cho nghỉ việc của 008 (FR-009, BR-M09-04). */
    void lockOnResignation(long staffId, Basis basis);

    /** Xét lại tài khoản người thân khi quan hệ chấm dứt; gọi trong transaction lệnh của 012 (FR-049, BR-M15-14). */
    void recheckFamilyMember(long familyMemberId, Basis basis);

    /**
     * Một số điện thoại chỉ thuộc một tài khoản (Q-462): hồ sơ nhân viên đã có tài khoản mà số mới trùng số trong hồ sơ
     * của tài khoản khác thì 409 {@code PHONE_IN_USE}; hồ sơ chưa có tài khoản thì không kiểm. 008 gọi trước khi lưu số.
     */
    void requireStaffPhoneAvailable(long staffId, String phoneNumber);

    /** Như {@link #requireStaffPhoneAvailable} cho hồ sơ người thân; 012 gọi trước khi lưu số (Q-462). */
    void requireFamilyPhoneAvailable(long familyMemberId, String phoneNumber);

    /**
     * Khóa tài khoản người cao tuổi khi người đó sang trạng thái cuối (FR-072 (a), BR-M15-23; research A-16): M01 gọi từ
     * listener của sự kiện đổi trạng thái của chính nó, trong transaction của listener (002 không nghe sự kiện của M01
     * để tránh vòng M15 ↔ M01). Không có tài khoản hoặc đã khóa vì kết thúc lưu trú thì không làm gì.
     */
    void lockResidentOnFinalStatus(long residentId, Basis basis);

    /** Tài khoản theo id; 000 dùng để báo người yêu cầu theo hồ sơ nhân viên (000 FR-038; "Đổi api" 2026-10-22). */
    Optional<AccountView> byId(long accountId);

    Optional<AccountView> byStaff(long staffId);

    /** Như {@link #byStaff(long)} cho nhiều nhân viên trong một lần đọc; nhân viên chưa có tài khoản thì không có khóa. */
    Map<Long, AccountView> byStaff(Collection<Long> staffIds);

    Optional<AccountView> byFamilyMember(long familyMemberId);

    Optional<AccountView> byResident(long residentId);

    boolean hasRole(long accountId, Role... roles);

    /**
     * Tài khoản có vai trò, đang Hoạt động hoặc Khóa tạm (009 FR-008: Khóa tạm vẫn nhận thông báo; Đã khóa, Không hoạt
     * động thì không). 009 dùng cho nhóm người nhận theo vai trò toàn viện ("Đổi api" 2026-10-22).
     */
    List<AccountView> activeWithRole(Role role);

    /**
     * Họ tên theo hồ sơ liên kết của tài khoản (nhân viên 008, người thân 012; người cao tuổi 001 ở US8); rỗng khi chưa
     * có (002 T032a). Dùng cho {@code Actor.fullName} của 000 và {@code UserInfo.fullName}.
     */
    Optional<String> fullName(long accountId);

    /** Như {@link #fullName} cho nhiều tài khoản, dùng cho danh sách (NFR-03); không có tên thì không có khóa. */
    default Map<Long, String> fullNames(Collection<Long> accountIds) {
        Map<Long, String> names = new HashMap<>();
        accountIds.forEach(id -> fullName(id).ifPresent(name -> names.put(id, name)));
        return names;
    }

    /**
     * Tạo tài khoản nhân viên kèm lệnh tạo hồ sơ, import của 008 (Q-473; 002 module-interfaces mục 1.6): chính lệnh tạo
     * tài khoản nhân viên (FR-002 → FR-004a, chỉ Quản lý viện) với vai trò theo chức danh; chạy trong transaction của lệnh
     * gọi. Tên đăng nhập do hệ thống sinh (Q-493, FR-001a); mật khẩu tạm chỉ để đưa ra một lần trong phản hồi.
     */
    StaffAccountCredentials createStaffAccount(long staffId);

    /**
     * Gửi tên đăng nhập và mật khẩu tạm của tài khoản nhân viên vừa tạo tới số điện thoại trong hồ sơ (Q-474; 002
     * module-interfaces mục 1.6). Gọi sau khi lệnh tạo đã commit. {@code true} khi nhà cung cấp nhận tin; kênh chưa cấu
     * hình, hồ sơ không có số hoặc gửi không được thì {@code false}, không ném lỗi.
     */
    boolean sendStaffCredentials(long accountId, String temporaryPassword);
}
