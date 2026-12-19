package com.eldercare.backend.admission.internal.change.service;

import com.eldercare.backend.administration.approval.api.ApprovalRequestApi;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.approval.api.dto.ApprovalStatus;
import com.eldercare.backend.admission.api.dto.ContractStatus;
import com.eldercare.backend.admission.api.events.CareLevelAssessedNotice;
import com.eldercare.backend.admission.api.events.CareLevelAssessedNotice.Kind;
import com.eldercare.backend.admission.api.events.RepresentativeRequestNeedsCompletion;
import com.eldercare.backend.admission.internal.change.domain.ChangeType;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent;
import com.eldercare.backend.admission.internal.change.persistence.AddendumStore;
import com.eldercare.backend.admission.internal.contract.persistence.ContractStore;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.events.AssessmentConfirmed;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Q-564 (D chốt 2026-12-19): Bác sĩ xác nhận lần đánh giá lại thì so với yêu cầu đổi mức của gia đình đang ở Nháp: trùng
 * mức đề nghị thì Hành chính hoàn thiện; khác thì gia đình chọn tiếp tục hoặc hủy. Không có yêu cầu nào mà mức khác hợp
 * đồng thì chỉ báo gia đình, Hành chính (không tự lập yêu cầu, Q-306).
 */
@Component
class CareLevelAssessedListener {

    private final AddendumStore addenda;
    private final ContractStore contracts;
    private final ResidencyChangeHandler handler;
    private final ApprovalRequestApi approvals;
    private final ApplicationEventPublisher events;

    CareLevelAssessedListener(
            AddendumStore addenda,
            ContractStore contracts,
            ResidencyChangeHandler handler,
            ApprovalRequestApi approvals,
            ApplicationEventPublisher events) {
        this.addenda = addenda;
        this.contracts = contracts;
        this.handler = handler;
        this.approvals = approvals;
        this.events = events;
    }

    @ApplicationModuleListener
    void onAssessment(AssessmentConfirmed event) {
        List<ApprovalRequestView> drafts = new ArrayList<>();
        for (long requestId : addenda.requestsOf(event.residentId(), ChangeType.CARE_LEVEL)) {
            approvals
                    .find(requestId)
                    .filter(r -> ApprovalStatus.DRAFT.equals(r.status()))
                    .ifPresent(drafts::add);
        }
        boolean answered = false;
        for (ApprovalRequestView request : drafts) {
            var review = handler.careLevelReview(request).orElse(null);
            CareLevel requested =
                    ResidencyChangeContent.parse(request.content()).careLevel();
            if (review == ResidencyChangeHandler.CareLevelReview.MATCHED) {
                events.publishEvent(new CareLevelAssessedNotice(
                        request.id(),
                        event.residentId(),
                        event.assessmentId(),
                        Kind.REQUEST_MATCHED,
                        event.careLevel(),
                        requested,
                        event.at()));
                events.publishEvent(
                        new RepresentativeRequestNeedsCompletion(request.id(), event.residentId(), event.at()));
                answered = true;
            } else if (review == ResidencyChangeHandler.CareLevelReview.AWAITING_FAMILY_DECISION) {
                events.publishEvent(new CareLevelAssessedNotice(
                        request.id(),
                        event.residentId(),
                        event.assessmentId(),
                        Kind.REQUEST_DIFFERENT,
                        event.careLevel(),
                        requested,
                        event.at()));
                answered = true;
            }
        }
        if (answered) {
            return;
        }
        contracts.ofResident(event.residentId()).stream()
                .filter(c -> c.status() == ContractStatus.ACTIVE)
                .findFirst()
                .flatMap(c -> handler.base(c.id()))
                .map(base -> base.content().path("careLevel").asString(""))
                .filter(code ->
                        !code.isEmpty() && !code.equals(event.careLevel().name()))
                .ifPresent(code -> events.publishEvent(new CareLevelAssessedNotice(
                        null,
                        event.residentId(),
                        event.assessmentId(),
                        Kind.CONTRACT_DIFFERENT,
                        event.careLevel(),
                        CareLevel.valueOf(code),
                        event.at())));
    }
}
