package com.eldercare.backend.care.internal.careplan.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.resident.api.ResidentApi;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Việc của Bác sĩ (đề xuất 2026-12-11, Đức Anh): người cao tuổi đang trong hàng chờ "Cần lập hoặc sửa kế hoạch chăm sóc"
 * (FR-059) hiện ở Việc của tôi, mở thẳng kế hoạch của người đó. Mỗi người một dòng, chờ lâu nhất trước; chỉ đọc, không thêm
 * thông báo. Phạm vi xem theo {@link CarePlanReviews#queue()}.
 */
@Component
class CarePlanReviewWorkItems implements WorkItemSource {

    private final CarePlanReviews reviews;
    private final ResidentApi residents;
    private final ObjectProvider<CurrentUser> currentUser;

    CarePlanReviewWorkItems(CarePlanReviews reviews, ResidentApi residents, ObjectProvider<CurrentUser> currentUser) {
        this.reviews = reviews;
        this.residents = residents;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        if (!currentUser.getObject().roles().contains(Role.DOCTOR)) return List.of();
        return reviews.queue().stream()
                .map(row -> {
                    var identity = residents.identity(row.residentId());
                    return new WorkItem(
                            WorkFlow.CARE_PLAN_REVIEW,
                            new WorkSubject(WorkSubjectType.CARE_PLAN, row.residentId()),
                            row.residentId(),
                            identity.fullName() + " · " + identity.profileCode(),
                            List.of(WorkStep.REVIEW_CARE_PLAN),
                            row.waitingSince());
                })
                .toList();
    }
}
