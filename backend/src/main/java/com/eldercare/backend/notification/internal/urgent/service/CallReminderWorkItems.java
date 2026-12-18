package com.eldercare.backend.notification.internal.urgent.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.notification.internal.urgent.domain.Reminder;
import com.eldercare.backend.notification.internal.urgent.persistence.CallReminderStore;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-073 (009 FR-027, BR-75; kiểm thử 2026-12-15): lượt nhắc gọi Chờ kết quả đang nhắc đúng người xem vào "Việc của
 * tôi". Một sự cố có thể sinh nhiều lượt nên gộp một việc, mở ở lượt đầu; lượt đang nhắc người khác không tính. Chỉ đọc.
 */
@Component
class CallReminderWorkItems implements WorkItemSource {

    private final CallReminderStore store;
    private final ObjectProvider<CurrentUser> currentUser;

    CallReminderWorkItems(CallReminderStore store, ObjectProvider<CurrentUser> currentUser) {
        this.store = store;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        Long me = currentUser.getObject().staffId().orElse(null);
        if (me == null) return List.of();
        List<Reminder> mine =
                store.awaiting().stream().filter(r -> r.currentStaffId() == me).toList();
        if (mine.isEmpty()) return List.of();
        // Chờ từ lúc lượt đầu tiên được giao cho người xem
        Instant since = store.handoffs(mine.getFirst().id()).getLast().at();
        return List.of(new WorkItem(
                WorkFlow.CALL_REMINDER,
                new WorkSubject(WorkSubjectType.CALL_REMINDER, mine.getFirst().id()),
                null,
                mine.size() + " lượt nhắc gọi điện chờ ghi kết quả",
                List.of(WorkStep.RECORD_CALL),
                since));
    }
}
