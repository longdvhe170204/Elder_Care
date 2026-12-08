package com.eldercare.backend.staffing.internal.handover.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.staffing.internal.handover.persistence.HandoverStore;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-075b (BF-13 bước 14): bàn giao Đã lập vào "Việc của tôi" của người nhận được xác nhận (cùng điều kiện lệnh
 * {@code confirm} của {@link HandoverService#allowedCommands}). Chỉ đọc.
 *
 * <p>Kiểm thử 2026-12-08: đơn bàn giao việc còn lại (Q-467, Q-476) chờ duyệt vào "Việc của tôi" của Trưởng tầng được giao
 * của tầng, mỗi đơn một việc, mở màn Bàn giao.
 */
@Component
class HandoverWorkItems implements WorkItemSource {

    private final HandoverStore store;
    private final HandoverService handovers;
    private final ObjectProvider<CurrentUser> currentUser;
    private final PersonalHandoverService personal;

    HandoverWorkItems(
            HandoverStore store,
            HandoverService handovers,
            ObjectProvider<CurrentUser> currentUser,
            PersonalHandoverService personal) {
        this.store = store;
        this.handovers = handovers;
        this.currentUser = currentUser;
        this.personal = personal;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        // Q-476: không còn việc xác nhận bản bàn giao cuối ca; còn đơn bàn giao việc còn lại chờ Trưởng tầng duyệt.
        return personal.awaitingMyApproval().stream()
                .map(e -> new WorkItem(
                        WorkFlow.HANDOVER,
                        new WorkSubject(WorkSubjectType.HANDOVER, e.getKey().millis()),
                        null,
                        e.getValue() + " bàn giao "
                                + e.getKey().details().items().size() + " việc còn lại, chờ duyệt",
                        List.of(WorkStep.APPROVE),
                        e.getKey().givenAt()))
                .toList();
    }
}
