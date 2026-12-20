package com.eldercare.backend.admission.internal.change.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.admission.internal.change.domain.Addendum;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * 000 FR-075b (BF-08, bổ sung 2026-12-14): yêu cầu điều chỉnh hợp đồng đang chờ Hành chính vào "Việc của tôi". Nháp chờ
 * hoàn thiện, xác nhận với người đại diện và gửi duyệt (người đại diện gửi qua cổng, Bác sĩ lập, bị trả về nháp); Nháp mà
 * người đại diện không đồng ý trên ứng dụng thì sửa, gửi lại hoặc hủy; Nháp đang chờ người đại diện trả lời không phải việc
 * của Hành chính. Đã duyệt mà phụ lục Chờ ký thì ghi nhận phụ lục đã ký. Chờ duyệt thuộc hộp duyệt (FR-075a). Chỉ đọc;
 * phạm vi theo {@code ResidencyChangeService.list} (yêu cầu không xem được bị bỏ qua). Không mở transaction bao ngoài, như
 * {@code list}.
 */
@Component
class ResidencyChangeWorkItems implements WorkItemSource {

    private final ResidencyChangeService changes;
    private final ResidencyChangeHandler handler;
    private final ResidentApi residents;
    private final ObjectProvider<CurrentUser> currentUser;

    ResidencyChangeWorkItems(
            ResidencyChangeService changes,
            ResidencyChangeHandler handler,
            ResidentApi residents,
            ObjectProvider<CurrentUser> currentUser) {
        this.changes = changes;
        this.handler = handler;
        this.residents = residents;
        this.currentUser = currentUser;
    }

    @Override
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        if (user.type() != AccountType.STAFF) return List.of();
        boolean office = user.roles().contains(Role.OFFICE_STAFF);
        boolean doctor = user.roles().contains(Role.DOCTOR);
        if (!office && !doctor) return List.of();
        var result = new ArrayList<WorkItem>();
        for (ResidencyChangeService.View view : changes.list(null, Set.of("DRAFT", "APPROVED"))) {
            var request = view.details().request();
            Long residentId = view.target().residentId();
            // Q-564: nháp đổi mức chờ Bác sĩ đánh giá lại là việc của Bác sĩ; đánh giá khác mức đề nghị thì việc vẫn
            // của Bác sĩ tới khi ghi quyết định của người đại diện (Q-565)
            var review = "DRAFT".equals(request.status()) ? view.careLevelReview() : null;
            boolean decide = doctor && review == ResidencyChangeHandler.CareLevelReview.AWAITING_FAMILY_DECISION;
            // D yêu cầu 2026-12-19: yêu cầu lập tại quầy thì Hành chính cũng được báo để mở phiếu
            if (!decide
                    && review == ResidencyChangeHandler.CareLevelReview.AWAITING_FAMILY_DECISION
                    && !view.requestedAtFacility()) {
                continue;
            }
            boolean reassess = review == ResidencyChangeHandler.CareLevelReview.AWAITING_ASSESSMENT;
            WorkStep step;
            Instant since;
            if (decide) {
                step = WorkStep.DECIDE_CARE_LEVEL;
                since = view.assessed()
                        .map(a -> a.confirmedAt())
                        .filter(at -> at != null)
                        .orElse(request.createdAt());
            } else if (reassess) {
                if (!doctor) continue;
                step = WorkStep.REASSESS_CARE_LEVEL;
                since = request.createdAt();
            } else if (!office) {
                continue;
            } else if ("APPROVED".equals(request.status())) {
                Addendum addendum = view.addendum().orElse(null);
                if (addendum == null || addendum.status() != Addendum.Status.PENDING_SIGNATURE) continue;
                step = WorkStep.SIGN_ADDENDUM;
                since = request.decidedAt() != null ? request.decidedAt() : addendum.createdAt();
            } else if (review == ResidencyChangeHandler.CareLevelReview.MATCHED
                    || review == ResidencyChangeHandler.CareLevelReview.AWAITING_FAMILY_DECISION) {
                // D yêu cầu 2026-12-19: Bác sĩ đánh giá xong thì Hành chính mở lại phiếu để tiếp tục
                step = WorkStep.CARE_LEVEL_ASSESSED;
                since = view.assessed()
                        .map(a -> a.confirmedAt())
                        .filter(at -> at != null)
                        .orElse(request.createdAt());
            } else {
                // Q-557: không còn chờ người đại diện xác nhận; nháp là việc hoàn thiện rồi gửi duyệt
                step = WorkStep.COMPLETE_CHANGE_REQUEST;
                since = request.createdAt();
            }
            String title = "Yêu cầu #" + request.id();
            if (residentId != null) {
                IdentityView identity = residents.identity(residentId);
                title = identity.fullName() + " · " + identity.profileCode();
            }
            result.add(new WorkItem(
                    WorkFlow.RESIDENCY_CHANGE,
                    new WorkSubject(WorkSubjectType.RESIDENCY_CHANGE_REQUEST, request.id()),
                    residentId,
                    title,
                    List.of(step),
                    since));
        }
        return result;
    }
}
