package com.eldercare.backend.admission.internal.ending.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.admission.api.dto.ConditionStatus;
import com.eldercare.backend.admission.api.dto.ConditionView;
import com.eldercare.backend.admission.internal.ending.domain.EndingConditionCode;
import com.eldercare.backend.admission.internal.ending.domain.EndingStatus;
import com.eldercare.backend.admission.internal.ending.domain.ResidencyEnding;
import com.eldercare.backend.admission.internal.ending.persistence.ResidencyEndingStore;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-075b (BF-10): hồ sơ kết thúc lưu trú Đang chuẩn bị, mỗi điều kiện chưa đạt vào "Việc của tôi" của vai trò làm
 * điều kiện đó theo BF-10: chi phí kỳ cuối, bàn giao người cao tuổi, lệnh Kết thúc lưu trú (Hành chính); đồ gửi, thuốc gia
 * đình gửi (Hành chính, Điều dưỡng trong phạm vi); quyết toán số dư, tiền cọc (Kế toán). Điều kiện cảnh báo, sự cố do người
 * xử lý từng bản ghi đóng nên không vào đây. Chỉ đọc.
 */
@Component
class EndingWorkItems implements WorkItemSource {

    private static final PermissionKey VIEW_ENDING = new PermissionKey(Function.RESIDENCY_END_DEATH, Operation.VIEW);
    private static final PermissionKey BELONGINGS = new PermissionKey(Function.BELONGINGS, Operation.UPDATE);

    private final ResidencyEndingStore store;
    private final EndingConditionService conditions;
    private final ResidentApi residents;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    EndingWorkItems(
            ResidencyEndingStore store,
            EndingConditionService conditions,
            ResidentApi residents,
            PermissionApi permissions,
            ObjectProvider<CurrentUser> currentUser) {
        this.store = store;
        this.conditions = conditions;
        this.residents = residents;
        this.permissions = permissions;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        Set<Role> roles = user.roles();
        boolean office = roles.contains(Role.OFFICE_STAFF);
        boolean nurse = roles.contains(Role.NURSING_STAFF);
        boolean accountant = roles.contains(Role.ACCOUNTANT);
        if (user.type() != AccountType.STAFF || !(office || nurse || accountant)) return List.of();
        var result = new ArrayList<WorkItem>();
        for (ResidencyEnding ending : store.list(null, Set.of(EndingStatus.PREPARING))) {
            Target onEnding = ResidencyEndingService.target(ending.id(), ending.residentId());
            Target onResident =
                    new Target("M01.RESIDENT", String.valueOf(ending.residentId()), ending.residentId(), null);
            boolean seesEnding = can(user, VIEW_ENDING, onEnding);
            boolean handlesBelongings = (office || nurse) && can(user, BELONGINGS, onResident);
            List<ConditionView> lines = conditions.of(ending.id()).conditions();
            var steps = new ArrayList<WorkStep>();
            if (office && seesEnding && unmet(lines, EndingConditionCode.END_A_COSTS)) steps.add(WorkStep.ENDING_COSTS);
            if (handlesBelongings && unmet(lines, EndingConditionCode.END_B_BELONGINGS))
                steps.add(WorkStep.ENDING_BELONGINGS);
            if (handlesBelongings && unmet(lines, EndingConditionCode.END_C_STORED_MEDICATION))
                steps.add(WorkStep.ENDING_MEDICATION);
            if (office && seesEnding && unmet(lines, EndingConditionCode.END_E_HANDOVER))
                steps.add(WorkStep.ENDING_HANDOVER);
            if (accountant
                    && seesEnding
                    && (unmet(lines, EndingConditionCode.END_H_SETTLEMENT)
                            || unmet(lines, EndingConditionCode.END_H_SETTLEMENT_CONFIRMATION)))
                steps.add(WorkStep.ENDING_SETTLEMENT);
            if (office && seesEnding && lines.stream().noneMatch(l -> l.status() == ConditionStatus.NOT_MET))
                steps.add(WorkStep.COMPLETE_ENDING);
            if (steps.isEmpty()) continue;
            IdentityView identity = residents.identity(ending.residentId());
            result.add(new WorkItem(
                    WorkFlow.RESIDENCY_ENDING,
                    new WorkSubject(WorkSubjectType.RESIDENCY_ENDING, ending.id()),
                    ending.residentId(),
                    identity.fullName() + " · " + identity.profileCode(),
                    List.copyOf(steps),
                    ending.createdAt()));
        }
        return result;
    }

    private static boolean unmet(List<ConditionView> lines, EndingConditionCode code) {
        return lines.stream()
                .anyMatch(l ->
                        l.status() == ConditionStatus.NOT_MET && code.name().equals(l.code()));
    }

    private boolean can(CurrentUser user, PermissionKey key, Target target) {
        return permissions.hasPermission(user, key, target).allowed();
    }
}
