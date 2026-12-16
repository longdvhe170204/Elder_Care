package com.eldercare.backend.billing.internal.procurement.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementRequestRow;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-075b (BF-18): yêu cầu mua sắm đang chờ một bước mà người dùng làm được, cùng {@code allowedCommands} của
 * yêu cầu: Chờ duyệt (Quản lý viện), Đã duyệt chờ ghi đã mua (Phụ trách bộ phận), Chờ đối chiếu, Chờ quyết toán (Kế toán; cả
 * yêu cầu cũ ở Lệch, Q-543). Chỉ đọc.
 */
@Component
class ProcurementWorkItems implements WorkItemSource {

    private static final PermissionKey VIEW = new PermissionKey(Function.PURCHASE_REQUEST, Operation.VIEW);
    private static final Map<String, WorkStep> STEP_OF_COMMAND = Map.of(
            "approve", WorkStep.APPROVE_PURCHASE,
            "record-purchased", WorkStep.RECORD_PURCHASE,
            "confirm-match", WorkStep.RECONCILE_PURCHASE,
            // Q-543: tài sản chưa khớp tổng nguyên giá chỉ còn Trả lại, vẫn là việc đối chiếu của Kế toán
            "return-for-reconciliation", WorkStep.RECONCILE_PURCHASE,
            // Q-543: Chờ quyết toán, Kế toán xác nhận đã trả người mua hoặc bộ phận đã trả lại
            "confirm-settlement", WorkStep.RECONCILE_PURCHASE);

    private final ProcurementRequestService requests;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    ProcurementWorkItems(
            ProcurementRequestService requests, PermissionApi permissions, ObjectProvider<CurrentUser> currentUser) {
        this.requests = requests;
        this.permissions = permissions;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        if (user.type() != AccountType.STAFF || !permissions.permissions(user).contains(VIEW)) return List.of();
        var result = new ArrayList<WorkItem>();
        for (ProcurementRequestRow row : requests.list(null, null)) {
            var steps = requests.allowedCommands(row).stream()
                    .map(STEP_OF_COMMAND::get)
                    .filter(java.util.Objects::nonNull)
                    .distinct()
                    .toList();
            if (steps.isEmpty()) continue;
            result.add(new WorkItem(
                    WorkFlow.PROCUREMENT,
                    new WorkSubject(WorkSubjectType.PROCUREMENT_REQUEST, row.id()),
                    null,
                    "Yêu cầu mua sắm số " + row.id(),
                    steps,
                    row.createdAt()));
        }
        return result;
    }
}
