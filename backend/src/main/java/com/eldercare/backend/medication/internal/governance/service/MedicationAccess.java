package com.eldercare.backend.medication.internal.governance.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.medication.internal.dose.domain.DoseDetailView;
import com.eldercare.backend.medication.internal.family.service.LeftoverMedications;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

/**
 * Quyền với thông tin thuốc của người cao tuổi. Đọc (FR-049): liều theo dòng "Phát thuốc" (Quản lý viện, Trưởng tầng, Bác
 * sĩ, Điều dưỡng trong phạm vi), thuốc gia đình gửi theo dòng "Đối chiếu thuốc" (thêm người thân có quan hệ Hiệu lực). Lệnh
 * giao, nhận lại thuốc mang theo, Không mang thuốc (FR-048a, 048b) và kết quả xem lại liều (FR-029): ghi theo dòng "Phát
 * thuốc", chỉ Điều dưỡng trong phạm vi. Service không tự kiểm vì việc định kỳ và module khác cũng gọi; controller gọi lớp
 * này trước.
 */
@Service
public class MedicationAccess {

    private static final PermissionKey DOSES = new PermissionKey(Function.MEDICATION_ADMINISTRATION, Operation.VIEW);

    private final ObjectProvider<PermissionApi> permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    private final ObjectProvider<LeftoverMedications> leftovers;

    public MedicationAccess(
            ObjectProvider<PermissionApi> permissions,
            ObjectProvider<CurrentUser> currentUser,
            ObjectProvider<LeftoverMedications> leftovers) {
        this.permissions = permissions;
        this.currentUser = currentUser;
        this.leftovers = leftovers;
    }

    /**
     * Như {@link #resident}, cho phần thuốc còn lại (lô gia đình gửi, thuốc mang theo): người đã ở trạng thái cuối được xét
     * theo tầng của giường gần nhất, chỉ với Điều dưỡng (Q-536).
     */
    public Target leftover(long residentId) {
        Long floor = currentUser.getObject().roles().contains(Role.NURSING_STAFF)
                ? leftovers.getObject().formerFloor(residentId).orElse(null)
                : null;
        return new Target(MedicationScopeAssignment.TYPE, null, residentId, floor);
    }

    /** Điều dưỡng xem được thuốc còn lại của người này (danh sách chờ hoàn trả, Q-536). */
    public boolean seesLeftover(long residentId) {
        return permissions
                .getObject()
                .hasPermission(
                        currentUser.getObject(),
                        new PermissionKey(Function.MEDICATION_RECONCILIATION, Operation.VIEW),
                        leftover(residentId))
                .allowed();
    }

    /** Đối tượng kiểm quyền: dữ liệu thuốc của một người cao tuổi. */
    public static Target resident(long residentId) {
        return new Target(MedicationScopeAssignment.TYPE, null, residentId, null);
    }

    /** Liều của một người cao tuổi: ngoài phạm vi là 404, thiếu quyền là 403 (002 FR-043). */
    @RequiresPermission(function = Function.MEDICATION_ADMINISTRATION, operation = Operation.VIEW)
    public void requireDoses(Target resident) {}

    @RequiresPermission(function = Function.MEDICATION_RECONCILIATION, operation = Operation.VIEW)
    public void requireFamilyMedications(Target resident) {}

    /** Lệnh trên thuốc gia đình gửi: tiếp nhận, xử lý vật lý, quyết định chuyên môn đều trong phạm vi (FR-049, 11.4). */
    @RequiresPermission(function = Function.MEDICATION_RECONCILIATION, operation = Operation.CREATE)
    public void requireFamilyIntake(Target resident) {}

    @RequiresPermission(function = Function.MEDICATION_RECONCILIATION, operation = Operation.UPDATE)
    public void requireFamilyHandling(Target resident) {}

    @RequiresPermission(function = Function.MEDICATION_RECONCILIATION, operation = Operation.CONFIRM)
    public void requireFamilyDecision(Target resident) {}

    /** Giao thuốc mang theo, Không mang thuốc. */
    @RequiresPermission(function = Function.MEDICATION_ADMINISTRATION, operation = Operation.CREATE)
    public void requireHandoverRecording(Target resident) {}

    /** Nhận lại thuốc mang theo. */
    @RequiresPermission(function = Function.MEDICATION_ADMINISTRATION, operation = Operation.UPDATE)
    public void requireHandoverReturn(Target resident) {}

    /** Kết quả xem lại; người xem lại khác người ghi do service kiểm. */
    @RequiresPermission(function = Function.MEDICATION_ADMINISTRATION, operation = Operation.CONFIRM)
    public void requireDoseReview(Target resident) {}

    /** Danh sách của nhân viên không gắn một người cao tuổi; từng dòng lọc bằng {@link #seesDoses(long)}. */
    public void requireDoseViewer() {
        if (!permissions.getObject().permissions(currentUser.getObject()).contains(DOSES)) {
            throw new PermissionDeniedException(
                    "PERMISSION_DENIED", "Không có quyền xem liều thuốc", Map.of("failedLayer", "ROLE"));
        }
    }

    public boolean seesDoses(long residentId) {
        return permissions
                .getObject()
                .hasPermission(currentUser.getObject(), DOSES, resident(residentId))
                .allowed();
    }

    /**
     * Liều của vòng phát thuốc (FR-026, FR-026a): Điều dưỡng thấy liều được phân công, liều mình đã ghi và liều chung trong
     * phạm vi; người xem khác thấy theo phạm vi.
     */
    public List<DoseDetailView> visibleInRound(List<DoseDetailView> round) {
        CurrentUser user = currentUser.getObject();
        var granted = permissions.getObject().permissions(user);
        // Bác sĩ theo vai trò: Điều dưỡng cũng có PRESCRIPTION:PROFESSIONAL (chú thích 4, đơn theo hướng dẫn người
        // nhà).
        boolean nurseOnly =
                granted.contains(new PermissionKey(Function.MEDICATION_ADMINISTRATION, Operation.PROFESSIONAL))
                        && !user.roles().contains(Role.DOCTOR);
        Map<Long, Boolean> inScope = new HashMap<>();
        return round.stream()
                .filter(dose -> {
                    boolean own = isAssignedNurse(dose) || Objects.equals(dose.recorderId(), user.accountId());
                    if (own) {
                        return true;
                    }
                    if (nurseOnly && dose.assignedNurseId() != null) {
                        return false;
                    }
                    return inScope.computeIfAbsent(dose.residentId(), this::seesDoses);
                })
                .toList();
    }

    /** Điều dưỡng được phân công liều đọc được liều đó, kể cả khi chỉ phụ trách tạm (BR-M07-31). */
    public boolean isAssignedNurse(DoseDetailView dose) {
        return currentUser
                .getObject()
                .staffId()
                .map(staffId -> Objects.equals(dose.assignedNurseId(), staffId))
                .orElse(false);
    }
}
