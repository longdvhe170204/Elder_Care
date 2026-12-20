package com.eldercare.backend.administration.approval.internal.service;

import com.eldercare.backend.administration.approval.api.events.RequestApplyErrorReported;
import com.eldercare.backend.administration.approval.internal.domain.ApprovalActions;
import com.eldercare.backend.administration.approval.internal.persistence.ApprovalRequestStore;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.auditlog.api.dto.Basis;
import com.eldercare.backend.common.time.BusinessTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Áp dụng một yêu cầu; lỗi khi áp dụng thì mọi tác động đã bỏ (transaction riêng rollback), yêu cầu giữ Đã duyệt, nhật
 * ký lỗi kèm nguyên nhân ghi ở transaction riêng để lần sau áp dụng lại (FR-037b). Lỗi liên tiếp {@value #REPORT_AFTER} lần
 * thì báo Hành chính một lần (Q-569); bộ đếm giữ trong bộ nhớ, khởi động lại thì đếm lại.
 */
@Component
public class RequestApplier {

    private static final Logger LOG = LoggerFactory.getLogger(RequestApplier.class);

    static final int REPORT_AFTER = 3;

    private final ApplyTransaction transaction;
    private final AuditLogApi auditLog;
    private final ApprovalRequestStore store;
    private final ApplicationEventPublisher events;
    private final BusinessTime time;
    private final TransactionTemplate newTransaction;
    private final ConcurrentMap<Long, Integer> failures = new ConcurrentHashMap<>();

    RequestApplier(
            ApplyTransaction transaction,
            AuditLogApi auditLog,
            ApprovalRequestStore store,
            ApplicationEventPublisher events,
            BusinessTime time,
            PlatformTransactionManager transactions) {
        this.transaction = transaction;
        this.auditLog = auditLog;
        this.store = store;
        this.events = events;
        this.time = time;
        this.newTransaction = new TransactionTemplate(transactions);
    }

    /** Trả {@code true} khi lần này đã xử lý xong (áp dụng hoặc áp dụng không thành). */
    public boolean applySafely(long id, String schedulerRunId) {
        try {
            boolean done = transaction.apply(id, schedulerRunId) != ApplyTransaction.Outcome.NOT_APPLICABLE;
            failures.remove(id);
            return done;
        } catch (RuntimeException e) {
            LOG.warn("Áp dụng yêu cầu {} lỗi, giữ Đã duyệt", id, e);
            auditLog.writeOutsideTransaction(AuditLogEntry.builder()
                    .action(ApprovalActions.APPLY_ERROR)
                    .entity(ApprovalActions.ENTITY, id)
                    .basis(new Basis(null, id, null, schedulerRunId))
                    .details(Map.of("cause", String.valueOf(e.getMessage())))
                    .build());
            if (failures.merge(id, 1, Integer::sum) == REPORT_AFTER) {
                report(id);
            }
            return false;
        }
    }

    private void report(long id) {
        try {
            newTransaction.executeWithoutResult(status -> events.publishEvent(
                    new RequestApplyErrorReported(store.find(id).orElseThrow(), REPORT_AFTER, time.now())));
        } catch (RuntimeException e) {
            LOG.warn("Không báo được lỗi áp dụng lặp lại của yêu cầu {}", id, e);
        }
    }
}
