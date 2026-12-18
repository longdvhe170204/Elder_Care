package com.eldercare.backend.family.internal.pickup.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.family.internal.pickup.domain.PickupException;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-073 (BF-12, 012 FR-024; kiểm thử 2026-12-15): ngoại lệ đón Chờ xác nhận vào "Việc của tôi" của nhân viên duyệt
 * được (khóa Duyệt "Quy trình đón, ngoại lệ đón", Quản lý viện). Người đại diện xác nhận trên cổng, không thuộc danh sách
 * này. Chỉ đọc.
 */
@Component
class PickupExceptionWorkItems implements WorkItemSource {

    private static final PermissionKey VIEW = new PermissionKey(Function.PICKUP, Operation.VIEW);
    private static final PermissionKey APPROVE = new PermissionKey(Function.PICKUP, Operation.APPROVE);

    private final PickupService pickups;
    private final ResidentApi residents;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    PickupExceptionWorkItems(
            PickupService pickups,
            ResidentApi residents,
            PermissionApi permissions,
            ObjectProvider<CurrentUser> currentUser) {
        this.pickups = pickups;
        this.residents = residents;
        this.permissions = permissions;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        var keys = permissions.permissions(user);
        if (user.type() != AccountType.STAFF || !keys.contains(VIEW) || !keys.contains(APPROVE)) return List.of();
        var result = new ArrayList<WorkItem>();
        for (SimpleRecord<PickupException> e :
                pickups.listExceptions(null, PickupException.Status.PENDING_CONFIRMATION)) {
            Target target = new Target(PickupException.KIND.code(), String.valueOf(e.id()), e.residentId(), null);
            if (!permissions.hasPermission(user, APPROVE, target).allowed()) continue;
            IdentityView identity = residents.identity(e.residentId());
            result.add(new WorkItem(
                    WorkFlow.PICKUP_EXCEPTION,
                    new WorkSubject(WorkSubjectType.PICKUP_EXCEPTION, e.id()),
                    e.residentId(),
                    identity.fullName() + " · " + identity.profileCode(),
                    List.of(WorkStep.DECIDE_PICKUP_EXCEPTION),
                    e.createdAt()));
        }
        return result;
    }
}
