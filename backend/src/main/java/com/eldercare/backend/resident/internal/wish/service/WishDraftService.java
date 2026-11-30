package com.eldercare.backend.resident.internal.wish.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.internal.health.service.SelfReportedHealth;
import com.eldercare.backend.resident.internal.profile.persistence.ResidentRepository;
import com.eldercare.backend.resident.internal.status.service.ProfileOpenGuard;
import com.eldercare.backend.resident.internal.wish.domain.EndOfLifeWishDraft;
import com.eldercare.backend.resident.internal.wish.domain.TreatmentWishDraft;
import com.eldercare.backend.resident.internal.wish.persistence.WishDraftStore;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bản Nháp tự khai của phiếu nguyện vọng do Hành chính lập trước Q-476 (001 T111; Q-412, BR-M01-18; FR-023p, FR-023q).
 * Từ 2026-11-30 Hành chính ghi thẳng phiên bản Hiệu lực ở {@link EndOfLifeWishService}, {@link TreatmentWishService}; không
 * lập Nháp mới. Bản Nháp còn lại: Bác sĩ, Điều dưỡng xem, Hủy nháp kèm lý do, kiểm chứng ở
 * {@link EndOfLifeWishService#verifyDraft}, {@link TreatmentWishService#verifyDraft}; Hành chính chỉ xem Nháp mình lập khi
 * người cao tuổi còn Đang tiếp nhận.
 */
@Service
public class WishDraftService {

    static final AuditAction DISCARDED = new AuditAction("WISH_DRAFT_DISCARDED", false);

    private final WishDraftStore drafts;
    private final ResidentRepository residents;
    private final ProfileOpenGuard guard;
    private final AuditLogApi auditLog;
    private final BusinessTime time;
    private final ObjectProvider<CurrentUser> currentUser;

    WishDraftService(
            WishDraftStore drafts,
            ResidentRepository residents,
            ProfileOpenGuard guard,
            AuditLogApi auditLog,
            BusinessTime time,
            ObjectProvider<CurrentUser> currentUser) {
        this.drafts = drafts;
        this.residents = residents;
        this.guard = guard;
        this.auditLog = auditLog;
        this.time = time;
        this.currentUser = currentUser;
    }

    static BusinessException noDraft() {
        return new BusinessException(HttpStatus.NOT_FOUND, "NO_DRAFT", "Không có bản Nháp tự khai");
    }

    @RequiresPermission(function = Function.END_OF_LIFE_WISHES, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public EndOfLifeWishDraft endOfLife(Target target) {
        EndOfLifeWishDraft draft = drafts.findEndOfLife(target.residentId()).orElseThrow(WishDraftService::noDraft);
        requireViewer(target.residentId(), draft.recordedBy());
        return draft;
    }

    @BusinessCommand
    @RequiresPermission(function = Function.END_OF_LIFE_WISHES, operation = Operation.UPDATE)
    @Transactional
    public EndOfLifeWishDraft discardEndOfLife(Target target, Reason reason) {
        requireClinician();
        long residentId = target.residentId();
        residents.lockById(residentId).orElseThrow(NotFoundException::new);
        guard.requireOpen(residentId);
        EndOfLifeWishDraft draft = drafts.findEndOfLife(residentId).orElseThrow(WishDraftService::noDraft);
        discard(draft.id(), EndOfLifeWishService.ENTITY_TYPE, residentId, reason);
        return drafts.findEndOfLifeById(draft.id()).orElseThrow();
    }

    @RequiresPermission(function = Function.ALLERGY_CONDITION, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public TreatmentWishDraft treatment(Target target) {
        TreatmentWishDraft draft = drafts.findTreatment(target.residentId()).orElseThrow(WishDraftService::noDraft);
        requireViewer(target.residentId(), draft.recordedBy());
        return draft;
    }

    @BusinessCommand
    @RequiresPermission(function = Function.ALLERGY_CONDITION, operation = Operation.UPDATE)
    @Transactional
    public TreatmentWishDraft discardTreatment(Target target, Reason reason) {
        requireClinician();
        long residentId = target.residentId();
        residents.lockById(residentId).orElseThrow(NotFoundException::new);
        guard.requireOpen(residentId);
        TreatmentWishDraft draft = drafts.findTreatment(residentId).orElseThrow(WishDraftService::noDraft);
        discard(draft.id(), TreatmentWishService.ENTITY_TYPE, residentId, reason);
        return drafts.findTreatmentById(draft.id()).orElseThrow();
    }

    /** Hành chính chỉ xem Nháp mình lập khi Đang tiếp nhận; ngoài Hành chính chỉ Bác sĩ, Điều dưỡng xem Nháp (FR-023q). */
    private void requireViewer(long residentId, long writer) {
        CurrentUser user = me();
        if (SelfReportedHealth.isOfficeOnly(user)) {
            if (!guard.isAdmitting(residentId)) {
                throw SelfReportedHealth.deniedForOffice(
                        "Hành chính chỉ xem bản Nháp tự khai khi người cao tuổi còn Đang tiếp nhận (BR-M01-18)");
            }
            if (writer != user.accountId()) {
                throw SelfReportedHealth.deniedForOffice("Hành chính chỉ xem bản Nháp do chính mình lập (FR-023q)");
            }
        } else if (!user.roles().contains(Role.DOCTOR) && !user.roles().contains(Role.NURSING_STAFF)) {
            throw SelfReportedHealth.deniedForOffice("Chỉ Bác sĩ, Điều dưỡng xem bản Nháp tự khai (FR-023q)");
        }
    }

    private void requireClinician() {
        if (SelfReportedHealth.isOfficeOnly(me())) {
            throw SelfReportedHealth.deniedForOffice("Hành chính không kiểm chứng, không Hủy nháp (FR-023p)");
        }
    }

    private void discard(long id, String entityType, long residentId, Reason reason) {
        drafts.discard(id, me().accountId(), time.now(), reason.value());
        auditLog.write(AuditLogEntry.builder()
                .action(DISCARDED)
                .entity(entityType, id)
                .resident(residentId)
                .after(Map.of("status", "DISCARDED", "reason", reason.value()))
                .build());
    }

    private CurrentUser me() {
        return currentUser.getObject();
    }
}
