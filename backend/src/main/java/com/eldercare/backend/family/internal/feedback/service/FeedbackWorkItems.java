package com.eldercare.backend.family.internal.feedback.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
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

/**
 * 000 FR-075b (BF-12 bước 16): phản hồi, khiếu nại đang mở được giao cho người dùng (lệnh nhận xử lý hoặc trả lời trong
 * {@code allowedCommands}) vào "Việc của tôi". Chỉ đọc; lỗi quyền của vai trò không xem phản hồi thì không có việc.
 */
@Component
class FeedbackWorkItems implements WorkItemSource {

    private static final Set<String> HANDLING = Set.of("start-handling", "reply");

    private final FeedbackService feedback;
    private final ResidentApi residents;
    private final ObjectProvider<CurrentUser> currentUser;

    FeedbackWorkItems(FeedbackService feedback, ResidentApi residents, ObjectProvider<CurrentUser> currentUser) {
        this.feedback = feedback;
        this.residents = residents;
        this.currentUser = currentUser;
    }

    // Không mở giao dịch bao ngoài: list() ném PermissionDeniedException trong giao dịch của nó; nếu dùng chung giao
    // dịch thì giao dịch bị đánh dấu rollback-only và commit ở đây ném UnexpectedRollbackException dù đã bắt lỗi quyền.
    @Override
    public List<WorkItem> items() {
        if (currentUser.getObject().type() != AccountType.STAFF) return List.of();
        List<FeedbackService.FeedbackView> views;
        try {
            views = feedback.list(null, null);
        } catch (com.eldercare.backend.common.error.PermissionDeniedException e) {
            return List.of();
        }
        var result = new ArrayList<WorkItem>();
        for (FeedbackService.FeedbackView v : views) {
            if (v.allowedCommands().stream().noneMatch(HANDLING::contains)) continue;
            var f = v.feedback();
            IdentityView identity = residents.identity(f.residentId());
            result.add(new WorkItem(
                    WorkFlow.FEEDBACK,
                    new WorkSubject(WorkSubjectType.FEEDBACK, f.id()),
                    f.residentId(),
                    identity.fullName() + " · " + identity.profileCode(),
                    List.of(WorkStep.HANDLE_FEEDBACK),
                    f.submittedAt()));
        }
        return result;
    }
}
