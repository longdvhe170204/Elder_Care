package com.eldercare.backend.administration.approval.internal.service;

import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.approval.api.dto.ApprovalStatus;
import com.eldercare.backend.administration.approval.api.dto.ResultRef;
import com.eldercare.backend.administration.approval.api.events.RequestApplied;
import com.eldercare.backend.administration.approval.api.events.RequestApplyFailed;
import com.eldercare.backend.administration.approval.api.spi.RequestTypeHandler;
import com.eldercare.backend.administration.approval.internal.domain.ApprovalActions;
import com.eldercare.backend.administration.approval.internal.domain.RequestTransitionTable;
import com.eldercare.backend.administration.approval.internal.domain.RequestTransitionTable.Command;
import com.eldercare.backend.administration.approval.internal.persistence.ApprovalRequestStore;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.auditlog.api.dto.Basis;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Một lần áp dụng yêu cầu Đã duyệt, trong transaction riêng (research R-10; FR-037, FR-037a, FR-038, FR-039): khóa dòng,
 * kiểm còn Đã duyệt và đã đến ngày, kiểm điều kiện, gọi handler, ghi kết quả áp dụng (chỉ ghi được
 * một lần, dòng khóa khi áp dụng), chuyển Đã áp dụng, ghi nhật ký. Handler ném lỗi thì cả transaction rollback.
 */
@Component
class ApplyTransaction {

    enum Outcome {
        APPLIED,
        APPLY_FAILED,
        NOT_APPLICABLE
    }

    private final ApprovalRequestStore store;
    private final ApproverDirectory directory;
    private final RequestTransitionTable table = new RequestTransitionTable();
    private final AuditLogApi auditLog;
    private final ApplicationEventPublisher events;
    private final BusinessTime time;

    ApplyTransaction(
            ApprovalRequestStore store,
            ApproverDirectory directory,
            AuditLogApi auditLog,
            ApplicationEventPublisher events,
            BusinessTime time) {
        this.store = store;
        this.directory = directory;
        this.auditLog = auditLog;
        this.events = events;
        this.time = time;
    }

    // [BF-08 B6] Mỗi yêu cầu 1 transaction: readyToApply → checkApplyConditions → handler.apply
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Outcome apply(long id, String schedulerRunId) {
        ApprovalRequestView request = store.lock(id).orElse(null);
        LocalDate today = time.today();
        if (request == null
                || !ApprovalStatus.APPROVED.equals(request.status())
                || request.actualEffectiveDate().isAfter(today)) {
            return Outcome.NOT_APPLICABLE;
        }
        RequestTypeHandler handler = directory.handler(request.type());
        if (!handler.readyToApply(request)) {
            // Loại yêu cầu hoãn áp dụng (000 FR-041a (2)): giữ Đã duyệt, lần chạy sau xét lại
            return Outcome.NOT_APPLICABLE;
        }
        Instant now = time.now();
        Basis basis = new Basis(null, id, null, schedulerRunId);
        List<UnmetCondition> unmet = handler.checkApplyConditions(request);
        if (!unmet.isEmpty()) {
            String reasons =
                    unmet.stream().map(c -> c.code() + ": " + c.description()).collect(Collectors.joining("; "));
            store.update(
                    id, "status = ?, closing_reason = ?", table.next(request.status(), Command.APPLY_FAILED), reasons);
            auditLog.write(AuditLogEntry.builder()
                    .action(ApprovalActions.APPLY_FAILED)
                    .entity(ApprovalActions.ENTITY, id)
                    .resident(request.target().residentId())
                    .before(Map.of("status", request.status()))
                    .after(Map.of("status", ApprovalStatus.APPLY_FAILED))
                    .basis(basis)
                    .details(Map.of("unmetConditions", reasons))
                    .build());
            ApprovalRequestView failed = store.find(id).orElseThrow();
            events.publishEvent(new RequestApplyFailed(failed, unmet, now, directory.requesterStaffId(failed)));
            return Outcome.APPLY_FAILED;
        }
        LocalDate effective = request.actualEffectiveDate();
        ResultRef result = handler.apply(request, effective);
        store.insertResult(id, result, now);
        boolean catchUp = effective.isBefore(today);
        store.update(
                id,
                // Yêu cầu đã áp dụng khóa theo dòng (constitution XII, R-15)
                "status = ?, applied_at = ?, catch_up_applied = ?, locked_at = ?",
                table.next(request.status(), Command.APPLY),
                ApprovalRequestStore.utc(now),
                catchUp,
                ApprovalRequestStore.utc(now));
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("actualEffectiveDate", effective.toString());
        details.put("appliedAt", now.toString());
        details.put("catchUpApplied", catchUp);
        details.put("result", Map.of("type", result.type(), "id", result.id()));
        auditLog.write(AuditLogEntry.builder()
                .action(ApprovalActions.APPLIED)
                .entity(ApprovalActions.ENTITY, id)
                .resident(request.target().residentId())
                .before(Map.of("status", request.status()))
                .after(Map.of("status", ApprovalStatus.APPLIED))
                .basis(basis)
                .details(details)
                .build());
        events.publishEvent(new RequestApplied(store.find(id).orElseThrow(), result));
        return Outcome.APPLIED;
    }
}
