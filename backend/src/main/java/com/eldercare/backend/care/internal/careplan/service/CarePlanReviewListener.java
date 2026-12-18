package com.eldercare.backend.care.internal.careplan.service;

import com.eldercare.backend.administration.account.api.ApproverApi;
import com.eldercare.backend.administration.account.api.dto.*;
import com.eldercare.backend.administration.account.api.spi.BedAllocationApi;
import com.eldercare.backend.administration.account.api.spi.BedAllocationView;
import com.eldercare.backend.admission.api.events.AddendumApplied;
import com.eldercare.backend.care.api.CarePlanReviewApi;
import com.eldercare.backend.care.api.dto.CareEventContext;
import com.eldercare.backend.care.api.dto.CarePlanStatus;
import com.eldercare.backend.care.api.events.CarePlanReviewNeeded;
import com.eldercare.backend.care.internal.careplan.persistence.CarePlanReviewStore;
import com.eldercare.backend.care.internal.careplan.persistence.CarePlanStore;
import com.eldercare.backend.common.data.ReminderMarkers;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.notification.Substitution;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.AssessmentApi;
import com.eldercare.backend.resident.api.dto.AssessmentSummary;
import com.eldercare.backend.resident.api.events.AssessmentChangedCareLevelOrNeeds;
import com.eldercare.backend.resident.api.events.InitialAssessmentConfirmed;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * BR-M04-20: báo xem xét kế hoạch khi nguồn đã thay đổi. Nguồn 001, 004 qua sự kiện; nguồn 007 (ngã, chăm sóc giảm nhẹ) qua
 * lệnh {@link CarePlanReviewApi} 007 gọi (duyệt 08/11, 09/11/2026).
 */
@Component
class CarePlanReviewListener implements CarePlanReviewApi {
    private static final String CARE_PLAN = "M04.CARE_PLAN";
    private static final PermissionKey AUTHOR = new PermissionKey(Function.CARE_PLAN, Operation.UPDATE);
    private static final String REVIEW_MARKER = "M04.CARE_PLAN_REVIEW";
    private static final String INCIDENT = "M05.INCIDENT";
    private static final String INITIAL_ASSESSMENT = "M01.INITIAL_ASSESSMENT";
    private static final String PALLIATIVE = "M05.PALLIATIVE_CARE_CHOICE";
    private static final String SERVICE_ADDENDUM = "M02.SERVICE_ADDENDUM";

    private final ApproverApi approvers;
    private final BedAllocationApi allocations;
    private final BusinessTime time;
    private final ApplicationEventPublisher events;
    private final ReminderMarkers markers;
    private final AssessmentApi assessments;
    private final CarePlanStore plans;
    private final CarePlanReviewStore reviews;

    CarePlanReviewListener(
            ApproverApi approvers,
            BedAllocationApi allocations,
            BusinessTime time,
            ApplicationEventPublisher events,
            ReminderMarkers markers,
            AssessmentApi assessments,
            CarePlanStore plans,
            CarePlanReviewStore reviews) {
        this.reviews = reviews;
        this.approvers = approvers;
        this.allocations = allocations;
        this.time = time;
        this.events = events;
        this.markers = markers;
        this.assessments = assessments;
        this.plans = plans;
    }

    @EventListener
    public void onAssessment(AssessmentChangedCareLevelOrNeeds event) {
        review(event.residentId(), "M01.ASSESSMENT", event.assessmentId());
    }

    /**
     * Đánh giá đầu vào được xác nhận (Q-448, FR-011): có ít nhất một nhu cầu chăm sóc và người cao tuổi chưa có kế hoạch
     * Hiệu lực hay Chờ hiệu lực thì báo và ghi mốc yêu cầu xem xét; không có nhu cầu thì người cao tuổi theo lịch chung.
     * Sự kiện không mang nhu cầu nên đọc lần Đã xác nhận mới nhất (001 đã lưu trước khi phát), phải trùng lần vừa xác nhận.
     */
    @EventListener
    public void onInitialAssessment(InitialAssessmentConfirmed event) {
        long residentId = event.residentId();
        boolean hasNeeds = assessments
                .latestConfirmed(residentId)
                .filter(a -> a.id() == event.assessmentId())
                .map(a -> !a.careNeeds().isEmpty())
                .orElse(false);
        if (!hasNeeds) return;
        boolean hasPlan = plans.list(residentId, false).stream()
                .anyMatch(p -> p.status() == CarePlanStatus.EFFECTIVE || p.status() == CarePlanStatus.PENDING_EFFECT);
        if (!hasPlan) review(residentId, INITIAL_ASSESSMENT, event.assessmentId());
    }

    /**
     * Phụ lục đổi mức được áp dụng (BR-M04-20, Q-423): Điều dưỡng đã được báo ngay khi Bác sĩ xác nhận lần đánh giá lại ra
     * mức khác ({@link #onAssessment}); đã có phiên bản kế hoạch (không tính bản Đã hủy) lập sau lần xác nhận đó thì không
     * báo lần nữa, chưa có thì báo như cũ. Phụ lục thêm, bớt dịch vụ (Q-526) luôn báo, nguồn riêng: trước đó Bác sĩ chưa được
     * báo ở bước nào của yêu cầu. Q-552 (D chốt 2026-12-18): chỉ báo Bác sĩ, Điều dưỡng phụ trách, không mở yêu cầu xem xét
     * kế hoạch (bỏ BF-08 bước 6).
     */
    @EventListener
    public void onAddendum(AddendumApplied event) {
        if (event.changeTypes().contains("CARE_LEVEL") && !planRevisedAfterReassessment(event.residentId())) {
            notifyOnly(event.residentId(), "M02.ADDENDUM", event.addendumId());
        }
        if (event.changeTypes().contains("SERVICE")) {
            notifyOnly(event.residentId(), SERVICE_ADDENDUM, event.addendumId());
        }
    }

    private boolean planRevisedAfterReassessment(long residentId) {
        Optional<Instant> assessedAt = assessments.latestConfirmed(residentId).map(AssessmentSummary::confirmedAt);
        return assessedAt.isPresent()
                && plans.list(residentId, false).stream()
                        .anyMatch(p -> p.status() != CarePlanStatus.CANCELLED
                                && p.createdAt().isAfter(assessedAt.get()));
    }

    /** 007 gọi trong lệnh ghi sự cố ngã; dấu theo sự cố chống báo lặp. */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void fallIncidentRecorded(long residentId, long incidentId) {
        if (!markers.mark(REVIEW_MARKER, INCIDENT, incidentId, "FALL", null)) return;
        review(residentId, INCIDENT, incidentId, Long.toString(incidentId), "", time.now());
    }

    /**
     * 007 gọi trong lệnh ghi lựa chọn chăm sóc giảm nhẹ. Nguồn không có id số nên {@code sourceId} là người cao tuổi, khóa
     * của lần chọn ({@code eventKey}) vào mốc để hai lần chọn khác nhau cho hai bộ thông báo khác khóa; dấu theo băm của khóa
     * (cột {@code marker} 80 ký tự).
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void palliativeCareChoiceRecorded(long residentId, String eventKey, Instant occurredAt) {
        Objects.requireNonNull(eventKey);
        Objects.requireNonNull(occurredAt);
        if (!markers.mark(
                REVIEW_MARKER,
                "M01.RESIDENT",
                residentId,
                "PALLIATIVE:" + sha256(eventKey),
                Map.of("eventKey", eventKey))) return;
        review(residentId, PALLIATIVE, residentId, eventKey, eventKey + ":", occurredAt);
    }

    private void review(long residentId, String source, long sourceId) {
        review(residentId, source, sourceId, Long.toString(sourceId), "", time.now());
    }

    private void notifyOnly(long residentId, String source, long sourceId) {
        notifyApprovers(residentId, source, sourceId, Long.toString(sourceId), "", time.now());
    }

    private void review(
            long residentId, String source, long sourceId, String reference, String milestonePrefix, Instant now) {
        reviews.raise(residentId, source, sourceId, reference, now);
        notifyApprovers(residentId, source, sourceId, reference, milestonePrefix, now);
    }

    private void notifyApprovers(
            long residentId, String source, long sourceId, String reference, String milestonePrefix, Instant now) {
        var floor = allocations.openAt(residentId, now).map(BedAllocationView::floorAreaId);
        var target = new Target(CARE_PLAN, null, residentId, floor.orElse(null));
        var accounts = approvers.approvers(AUTHOR, target);
        publish(
                residentId,
                source,
                sourceId,
                reference,
                now,
                floor,
                milestonePrefix + "ASSIGNED_NURSE",
                new RecipientGroup.AssignedNurse(residentId, new Substitution.Default()));
        // Mỗi event duyệt mang một tài khoản để payload outbox có kích thước hữu hạn.
        for (long accountId : accounts.stream().distinct().toList()) {
            publish(
                    residentId,
                    source,
                    sourceId,
                    reference,
                    now,
                    floor,
                    milestonePrefix + "APPROVER:" + accountId,
                    new RecipientGroup.Approvers(CARE_PLAN, List.of(accountId)));
        }
    }

    private void publish(
            long residentId,
            String source,
            long sourceId,
            String reference,
            Instant now,
            Optional<Long> floor,
            String milestone,
            RecipientGroup recipient) {
        var context = new CareEventContext(source, sourceId, milestone, now, floor, List.of(recipient));
        events.publishEvent(new CarePlanReviewNeeded(residentId, source, reference, context));
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of()
                    .formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JDK thiếu SHA-256", e);
        }
    }
}
