package com.eldercare.backend.billing.internal.purchase.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.billing.internal.purchase.domain.PurchaseDetails;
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
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-073 (BF-09, UC-63; kiểm thử 2026-12-15): đề nghị mua hộ Chờ đồng ý vào "Việc của tôi" của Quản lý viện, người
 * được đồng ý hoặc từ chối cùng người đại diện. Người đại diện trả lời trước thì việc tự hết. Chỉ đọc.
 */
@Component
class PurchaseAssistanceWorkItems implements WorkItemSource {

    private static final PermissionKey VIEW = new PermissionKey(Function.PURCHASE_ON_BEHALF, Operation.VIEW);
    private static final PermissionKey APPROVE = new PermissionKey(Function.PURCHASE_ON_BEHALF, Operation.APPROVE);

    private final PurchaseAssistanceService purchases;
    private final ResidentApi residents;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    PurchaseAssistanceWorkItems(
            PurchaseAssistanceService purchases,
            ResidentApi residents,
            PermissionApi permissions,
            ObjectProvider<CurrentUser> currentUser) {
        this.purchases = purchases;
        this.residents = residents;
        this.permissions = permissions;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        var keys = permissions.permissions(user);
        if (!user.roles().contains(Role.NURSING_HOME_MANAGER) || !keys.contains(VIEW) || !keys.contains(APPROVE))
            return List.of();
        var result = new ArrayList<WorkItem>();
        for (SimpleRecord<PurchaseDetails> row : purchases.list(null, "AWAITING_CONSENT")) {
            IdentityView identity = residents.identity(row.residentId());
            result.add(new WorkItem(
                    WorkFlow.PURCHASE_ASSISTANCE,
                    new WorkSubject(WorkSubjectType.PURCHASE_ASSISTANCE_REQUEST, row.id()),
                    row.residentId(),
                    identity.fullName() + " · " + identity.profileCode(),
                    List.of(WorkStep.DECIDE_PURCHASE_ASSISTANCE),
                    row.content().sentAt() == null
                            ? row.createdAt()
                            : row.content().sentAt()));
        }
        return result;
    }
}
