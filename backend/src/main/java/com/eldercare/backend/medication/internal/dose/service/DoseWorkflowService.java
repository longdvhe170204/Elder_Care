package com.eldercare.backend.medication.internal.dose.service;

import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.medication.internal.dose.domain.DoseDetailView;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.domain.MedicationAuditActions;
import com.eldercare.backend.medication.internal.dose.domain.MedicationDose;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ResidentMedicationLock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hoãn có chủ đích (BR-M07-26, Q-427), Nhận thuốc và Trả lại thuốc (Q-490). Cả ba không đổi trạng thái hay mốc Bỏ lỡ
 * của liều (BR-M07-02).
 */
@Service
public class DoseWorkflowService {

    private final DoseAdministrationService administration;
    private final MedicationDoseRepository doses;
    private final PrescriptionRepository prescriptions;
    private final ResidentMedicationLock residentLock;
    private final DoseAssigneeResolver assigneeResolver;
    private final AuditLogApi auditLog;

    public DoseWorkflowService(
            DoseAdministrationService administration,
            MedicationDoseRepository doses,
            PrescriptionRepository prescriptions,
            ResidentMedicationLock residentLock,
            DoseAssigneeResolver assigneeResolver,
            AuditLogApi auditLog) {
        this.administration = administration;
        this.doses = doses;
        this.prescriptions = prescriptions;
        this.residentLock = residentLock;
        this.assigneeResolver = assigneeResolver;
        this.auditLog = auditLog;
    }

    @Transactional
    public DoseDetailView postpone(String doseKey, String reason, Long accountId, Instant now) {
        if (reason == null || reason.isBlank()) {
            throw new ConditionNotMetException(
                    List.of(new UnmetCondition("REASON_REQUIRED", "Lý do hoãn có chủ đích bắt buộc (BR-M07-26)")));
        }
        MedicationDose dose = lockedOpenDose(doseKey, now);
        assigneeResolver.requireAuthorizedNurse(dose.getResidentId(), dose.getFloorAreaId(), accountId, now);
        dose.postpone(accountId, reason.trim(), now);
        doses.save(dose);
        return administration.getDoseDetail(doseKey, now);
    }

    /** Tạm giữ 1 liều vì chỉ số đo bất thường (M07-11): không ngừng cả đơn, không tính Bỏ lỡ. */
    @Transactional
    public DoseDetailView hold(String doseKey, String reason, Long accountId, Instant now) {
        if (reason == null || reason.isBlank()) {
            throw new ConditionNotMetException(
                    List.of(new UnmetCondition("REASON_REQUIRED", "Bắt buộc nhập lý do tạm giữ liều")));
        }
        MedicationDose dose = lockedOpenDose(doseKey, now);
        assigneeResolver.requireAuthorizedNurse(dose.getResidentId(), dose.getFloorAreaId(), accountId, now);
        dose.hold(accountId, reason.trim(), now);
        doses.save(dose);
        return administration.getDoseDetail(doseKey, now);
    }

    /** Nhận thuốc (Q-490): người được xác nhận liều; người khác đã nhận thì 409; chính mình nhận lại giữ giờ nhận đầu. */
    @Transactional
    public DoseDetailView receive(String doseKey, Long accountId, Instant now) {
        MedicationDose dose = lockedOpenDose(doseKey, now);
        if (dose.isReceived()) {
            if (!dose.isReceivedBy(accountId)) {
                throw DoseAdministrationService.receivedByOther(dose);
            }
            return administration.getDoseDetail(doseKey, now);
        }
        assigneeResolver.requireAuthorizedNurse(dose.getResidentId(), dose.getFloorAreaId(), accountId, now);
        dose.receive(accountId, now);
        doses.save(dose);
        auditLog.write(AuditLogEntry.builder()
                .action(MedicationAuditActions.DOSE_RECEIVED)
                .entity(MedicationAuditActions.DOSE_ENTITY, dose.getId())
                .resident(dose.getResidentId())
                .after(Map.of("receivedBy", accountId, "receivedAt", now.toString()))
                .build());
        return administration.getDoseDetail(doseKey, now);
    }

    /** Trả lại thuốc (Q-490): chỉ người nhận, liều chưa có kết quả, bắt buộc lý do (422). */
    @Transactional
    public DoseDetailView returnReceipt(String doseKey, String reason, Long accountId, Instant now) {
        Reason why = new Reason(reason == null ? null : reason.trim());
        MedicationDose dose = lockedOpenDose(doseKey, now);
        if (!dose.isReceived()) {
            throw DoseAdministrationService.notReceived();
        }
        if (!dose.isReceivedBy(accountId)) {
            throw DoseAdministrationService.receivedByOther(dose);
        }
        Map<String, Object> before = Map.of(
                "receivedBy",
                dose.getReceivedById(),
                "receivedAt",
                dose.getReceivedAt().toString());
        dose.returnReceipt(now);
        doses.save(dose);
        auditLog.write(AuditLogEntry.builder()
                .action(MedicationAuditActions.DOSE_RECEIPT_RETURNED)
                .entity(MedicationAuditActions.DOSE_ENTITY, dose.getId())
                .resident(dose.getResidentId())
                .before(before)
                .reason(why)
                .build());
        return administration.getDoseDetail(doseKey, now);
    }

    /** Liều đã vật hóa ở Đến giờ hoặc Trễ; liều khác trả 409 INVALID_TRANSITION. */
    private MedicationDose lockedOpenDose(String doseKey, Instant now) {
        DoseAdministrationService.ParsedDoseKey parsed = administration.parseDoseKey(doseKey);
        residentLock.lock(prescriptions
                .findById(parsed.prescriptionId())
                .map(Prescription::getResidentId)
                .orElse(0L));
        MedicationDose dose = administration.getOrMaterializeDose(parsed, now, null);
        if (dose.getStatus() != DoseStatus.DUE && dose.getStatus() != DoseStatus.LATE) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_TRANSITION",
                    "Chỉ liều Đến giờ hoặc Trễ mới Hoãn, Nhận thuốc, Trả lại thuốc (BR-M07-26); liều đang ở "
                            + dose.getStatus());
        }
        return dose;
    }
}
