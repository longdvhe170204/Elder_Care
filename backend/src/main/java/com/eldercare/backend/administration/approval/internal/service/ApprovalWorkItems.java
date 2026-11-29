package com.eldercare.backend.administration.approval.internal.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.approval.api.dto.ApprovalStatus;
import com.eldercare.backend.administration.approval.internal.persistence.ApprovalRequestStore;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 T119 (FR-075a): yêu cầu phê duyệt Chờ duyệt mà người dùng được duyệt (cùng điều kiện với hộp "Chờ tôi duyệt",
 * {@link ApproverDirectory#canDecide}) vào "Việc của tôi". Phủ phần duyệt của mọi luồng dùng vòng đời chung (BF-08, BF-13,
 * BF-18, hoàn tiền…). Chỉ đọc.
 */
@Component
class ApprovalWorkItems implements WorkItemSource {

    private final ApprovalRequestStore store;
    private final ApproverDirectory directory;
    private final ObjectProvider<CurrentUser> currentUser;

    ApprovalWorkItems(
            ApprovalRequestStore store, ApproverDirectory directory, ObjectProvider<CurrentUser> currentUser) {
        this.store = store;
        this.directory = directory;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        if (user.type() != AccountType.STAFF) return List.of();
        var result = new ArrayList<WorkItem>();
        for (ApprovalRequestView request : store.query("r.status = ? ORDER BY r.id", ApprovalStatus.PENDING_APPROVAL)) {
            // Loại không còn đăng ký thì bỏ riêng yêu cầu đó, không để cả nguồn việc duyệt bị bỏ qua
            var handler = directory.findHandler(request.type());
            if (handler.isEmpty() || !directory.canDecide(user, request, handler.get())) continue;
            result.add(new WorkItem(
                    WorkFlow.APPROVAL,
                    new WorkSubject(WorkSubjectType.APPROVAL_REQUEST, request.id()),
                    request.target() == null ? null : request.target().residentId(),
                    request.displayCode(),
                    List.of(WorkStep.APPROVE),
                    request.submittedAt() == null ? request.createdAt() : request.submittedAt()));
        }
        return result;
    }
}
