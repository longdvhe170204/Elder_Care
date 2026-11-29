package com.eldercare.backend.staffing.internal.handover.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.staffing.internal.handover.domain.HandoverRecord;
import com.eldercare.backend.staffing.internal.handover.persistence.HandoverStore;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-075b (BF-13 bước 14): bàn giao Đã lập vào "Việc của tôi" của người nhận được xác nhận (cùng điều kiện lệnh
 * {@code confirm} của {@link HandoverService#allowedCommands}). Chỉ đọc.
 */
@Component
class HandoverWorkItems implements WorkItemSource {

    private final HandoverStore store;
    private final HandoverService handovers;
    private final ObjectProvider<CurrentUser> currentUser;

    HandoverWorkItems(HandoverStore store, HandoverService handovers, ObjectProvider<CurrentUser> currentUser) {
        this.store = store;
        this.handovers = handovers;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        if (currentUser.getObject().type() != AccountType.STAFF) return List.of();
        var result = new ArrayList<WorkItem>();
        for (HandoverRecord h : store.prepared()) {
            if (!handovers.allowedCommands(h.id()).contains("confirm")) continue;
            result.add(new WorkItem(
                    WorkFlow.HANDOVER,
                    new WorkSubject(WorkSubjectType.HANDOVER, h.id()),
                    null,
                    "Bàn giao ca số " + h.shiftId(),
                    List.of(WorkStep.CONFIRM_HANDOVER),
                    h.finalizedAt() == null ? h.createdAt() : h.finalizedAt()));
        }
        return result;
    }
}
