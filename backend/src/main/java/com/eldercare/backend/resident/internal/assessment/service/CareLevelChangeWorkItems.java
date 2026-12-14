package com.eldercare.backend.resident.internal.assessment.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Kiểm thử 2026-12-17 (BF-08 bước 1, FR-036): Bác sĩ đánh giá lại ra mức khác mà chưa có yêu cầu đổi mức thì việc "Lập
 * yêu cầu đổi mức chăm sóc" vào "Việc của tôi" của Hành chính, cùng điều kiện dừng nhắc với CFG-M03-02 (có yêu cầu đang
 * mở, đã ghi quyết định gia đình không đồng ý, có lần đánh giá mới, mức hiện hành đã bằng mức mới). Tiêu đề nêu mức mới để
 * web chọn sẵn khi mở form lập yêu cầu. Chỉ đọc.
 */
@Component
class CareLevelChangeWorkItems implements WorkItemSource {

    private final CareLevelChangeRequestReminderService reminders;
    private final ResidentApi residents;
    private final ObjectProvider<CurrentUser> currentUser;

    CareLevelChangeWorkItems(
            CareLevelChangeRequestReminderService reminders,
            ResidentApi residents,
            ObjectProvider<CurrentUser> currentUser) {
        this.reminders = reminders;
        this.residents = residents;
        this.currentUser = currentUser;
    }

    @Override
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        if (user.type() != AccountType.STAFF || !user.roles().contains(Role.OFFICE_STAFF)) return List.of();
        return reminders.pending().stream()
                .map(change -> {
                    IdentityView identity = residents.identity(change.residentId());
                    return new WorkItem(
                            WorkFlow.CARE_LEVEL_CHANGE,
                            new WorkSubject(WorkSubjectType.CARE_LEVEL_CHANGE, change.residentId()),
                            change.residentId(),
                            identity.fullName() + " · " + identity.profileCode() + " · Mức mới: "
                                    + change.newLevel().label(),
                            List.of(WorkStep.CREATE_CARE_LEVEL_CHANGE_REQUEST),
                            change.since());
                })
                .toList();
    }
}
