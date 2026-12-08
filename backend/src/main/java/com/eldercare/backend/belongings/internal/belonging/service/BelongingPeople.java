package com.eldercare.backend.belongings.internal.belonging.service;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.AccountView;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.StaffStatus;
import com.eldercare.backend.belongings.api.dto.BelongingView;
import com.eldercare.backend.belongings.api.dto.HolderType;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.notification.FamilyRight;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.family.api.FamilyRightsApi;
import com.eldercare.backend.family.api.dto.FamilyMemberView;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.staffing.api.ShiftApi;
import com.eldercare.backend.staffing.api.dto.StaffPublicView;
import java.text.Collator;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Chọn người theo tên trên màn đồ gửi và tên hiển thị trong danh sách đồ (013 FR-033, Q-503; test luồng BF-14
 * 2026-12-04): nhân viên nhận giữ được, người thân của người cao tuổi, họ tên người giữ, người cao tuổi. Danh sách chỉ để
 * chọn; điều kiện người giao, người nhận vẫn kiểm ở lệnh.
 */
@Service
public class BelongingPeople {

    /** Vai trò có dòng "Đồ gửi" ở ma trận quyền, như {@code BelongingQueries}. */
    private static final Set<Role> READERS =
            Set.of(Role.NURSING_HOME_MANAGER, Role.FLOOR_MANAGER, Role.NURSING_STAFF, Role.OFFICE_STAFF);

    /** Người giữ đồ (16.3): Hành chính, Điều dưỡng. */
    private static final List<Role> CUSTODIAN_ROLES = List.of(Role.OFFICE_STAFF, Role.NURSING_STAFF);

    /** Nhân viên nhận giữ được. */
    public record Custodian(long staffId, String fullName, String position) {}

    /** Người thân có quan hệ Hiệu lực, kèm vai trò, quyền đón. */
    public record FamilyContact(
            long familyMemberId,
            String fullName,
            String relationship,
            boolean representative,
            boolean primaryContact,
            boolean pickupAllowed) {}

    private final AccountApi accounts;
    private final ShiftApi shifts;
    private final FamilyRightsApi family;
    private final ResidentApi residents;
    private final BusinessTime time;
    private final ObjectProvider<CurrentUser> users;

    BelongingPeople(
            AccountApi accounts,
            ShiftApi shifts,
            FamilyRightsApi family,
            ResidentApi residents,
            BusinessTime time,
            ObjectProvider<CurrentUser> users) {
        this.accounts = accounts;
        this.shifts = shifts;
        this.family = family;
        this.residents = residents;
        this.time = time;
        this.users = users;
    }

    /** Hành chính, Điều dưỡng có tài khoản Hoạt động và hồ sơ Đang làm việc, xếp theo họ tên. */
    @Transactional(readOnly = true)
    public List<Custodian> custodians() {
        if (users.getObject().roles().stream().noneMatch(READERS::contains)) {
            throw new PermissionDeniedException("Không xem được danh sách người giữ đồ");
        }
        Set<Long> staffIds = new LinkedHashSet<>();
        for (Role role : CUSTODIAN_ROLES) {
            accounts.activeWithRole(role).stream()
                    .map(AccountView::staffId)
                    .filter(id -> id != null)
                    .forEach(staffIds::add);
        }
        Collator vi = Collator.getInstance(Locale.forLanguageTag("vi"));
        return staffIds.stream()
                .map(shifts::staff)
                .flatMap(Optional::stream)
                .filter(s -> s.status() == StaffStatus.WORKING)
                .map(s -> new Custodian(s.id(), s.fullName(), s.position()))
                .sorted(Comparator.comparing(Custodian::fullName, vi))
                .toList();
    }

    /** Người thân có quan hệ Hiệu lực với người cao tuổi (quyền xem đồ gửi của người đó). */
    @RequiresPermission(function = Function.BELONGINGS, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public List<FamilyContact> familyContacts(Target resident) {
        long residentId = resident.residentId();
        Instant now = time.now();
        Optional<Long> primary = family.primaryContact(residentId).map(FamilyMemberView::familyMemberId);
        return family.activeMembers(residentId).stream()
                .map(m -> new FamilyContact(
                        m.familyMemberId(),
                        m.fullName(),
                        m.relationship() == null ? null : m.relationship().name(),
                        family.isRepresentative(m.familyMemberId(), residentId, now),
                        primary.filter(id -> id == m.familyMemberId()).isPresent(),
                        family.rightEffective(m.familyMemberId(), residentId, FamilyRight.PICKUP_ALLOWED, now)))
                .toList();
    }

    /** Tên hiển thị cho một lần đọc danh sách (tra mỗi người một lần). */
    public Names names() {
        return new Names();
    }

    /** Họ tên người giữ, người cao tuổi của các đồ trong một danh sách. */
    public final class Names {
        private final Map<Long, Optional<String>> staff = new HashMap<>();
        private final Map<Long, String> resident = new HashMap<>();

        private Names() {}

        public String resident(long residentId) {
            return resident.computeIfAbsent(
                    residentId, id -> residents.identity(id).fullName());
        }

        /** Nhân viên giữ: họ tên hồ sơ; người cao tuổi đang dùng: tên người cao tuổi; không có người giữ: {@code null}. */
        public String holder(BelongingView b) {
            if (b.holderType() == HolderType.RESIDENT) {
                return resident(b.residentId());
            }
            if (b.holderType() == HolderType.STAFF && b.holderId() != null) {
                return staff.computeIfAbsent(
                                b.holderId(), id -> shifts.staff(id).map(StaffPublicView::fullName))
                        .orElse(null);
            }
            return null;
        }
    }
}
