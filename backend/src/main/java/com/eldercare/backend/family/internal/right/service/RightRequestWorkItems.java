package com.eldercare.backend.family.internal.right.service;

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
import com.eldercare.backend.family.internal.right.domain.RightChangeRequest;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-075b (BF-12 bước 5): yêu cầu đổi quyền người thân Chờ xác nhận vào "Việc của tôi" của nhân viên duyệt được (khóa
 * Duyệt "Người thân và quyền", Quản lý viện). Người đại diện xác nhận trên cổng, không thuộc danh sách này. Chỉ đọc.
 */
@Component
class RightRequestWorkItems implements WorkItemSource {

    private static final PermissionKey VIEW = new PermissionKey(Function.FAMILY_MEMBER_PERMISSION, Operation.VIEW);
    private static final PermissionKey APPROVE =
            new PermissionKey(Function.FAMILY_MEMBER_PERMISSION, Operation.APPROVE);

    private final RightChangeRequestService requests;
    private final ResidentApi residents;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    RightRequestWorkItems(
            RightChangeRequestService requests,
            ResidentApi residents,
            PermissionApi permissions,
            ObjectProvider<CurrentUser> currentUser) {
        this.requests = requests;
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
        for (SimpleRecord<RightChangeRequest> r : requests.list(null, RightChangeRequest.Status.PENDING_CONFIRMATION)) {
            Target target = new Target(RightChangeRequest.KIND.code(), String.valueOf(r.id()), r.residentId(), null);
            if (!permissions.hasPermission(user, APPROVE, target).allowed()) continue;
            IdentityView identity = residents.identity(r.residentId());
            result.add(new WorkItem(
                    WorkFlow.FAMILY_RIGHT_REQUEST,
                    new WorkSubject(WorkSubjectType.FAMILY_RIGHT_REQUEST, r.id()),
                    r.residentId(),
                    identity.fullName() + " · " + identity.profileCode(),
                    List.of(WorkStep.CONFIRM_FAMILY_REQUEST),
                    r.createdAt()));
        }
        return result;
    }
}
