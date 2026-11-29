package com.eldercare.backend.medication.internal.dose.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.OfflineHandler;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.offline.SyncOutcome;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.api.dto.AdministerDoseRequest;
import com.eldercare.backend.medication.api.dto.RefuseDoseRequest;
import com.eldercare.backend.medication.api.dto.SkipDoseRequest;
import com.eldercare.backend.medication.api.events.MedicationAlertRequestedEvent;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.dose.domain.DoseDetailView;
import com.eldercare.backend.medication.internal.dose.domain.DoseResult;
import com.eldercare.backend.medication.internal.dose.domain.DoseResultType;
import com.eldercare.backend.medication.internal.dose.domain.DoseReview;
import com.eldercare.backend.medication.internal.dose.domain.MedicationAuditActions;
import com.eldercare.backend.medication.internal.dose.domain.MedicationDose;
import com.eldercare.backend.medication.internal.dose.persistence.DoseResultRepository;
import com.eldercare.backend.medication.internal.dose.persistence.DoseReviewRepository;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Offline synchronization handler for {@code M07.DOSE_RESULT} (FR-029, BR-M07-20; research D-11).
 */
@Component
public class DoseResultOfflineHandler implements OfflineHandler<DoseResultOfflineContent> {

    public static final String RECORD_TYPE = "M07.DOSE_RESULT";

    private final DoseAdministrationService doseAdministrationService;
    private final MedicationDoseRepository doseRepository;
    private final DoseResultRepository doseResultRepository;
    private final DoseReviewRepository doseReviewRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final MedicationRepository medicationRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final BusinessTime businessTime;
    private final CurrentUser user;
    private final AuditLogApi auditLog;

    public DoseResultOfflineHandler(
            DoseAdministrationService doseAdministrationService,
            MedicationDoseRepository doseRepository,
            DoseResultRepository doseResultRepository,
            DoseReviewRepository doseReviewRepository,
            PrescriptionRepository prescriptionRepository,
            MedicationRepository medicationRepository,
            ApplicationEventPublisher eventPublisher,
            BusinessTime businessTime,
            CurrentUser user,
            AuditLogApi auditLog) {
        this.doseAdministrationService = doseAdministrationService;
        this.doseRepository = doseRepository;
        this.doseResultRepository = doseResultRepository;
        this.doseReviewRepository = doseReviewRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.medicationRepository = medicationRepository;
        this.eventPublisher = eventPublisher;
        this.businessTime = businessTime;
        this.user = user;
        this.auditLog = auditLog;
    }

    @Override
    public String recordType() {
        return RECORD_TYPE;
    }

    @Override
    public PermissionKey permissionKey() {
        return new PermissionKey(Function.MEDICATION_ADMINISTRATION, Operation.PROFESSIONAL);
    }

    @Override
    public Target target(DoseResultOfflineContent content) {
        return new Target("MEDICATION_DOSE", content.doseKey(), content.residentId(), null);
    }

    @Override
    public void validate(DoseResultOfflineContent content) {
        DoseAdministrationService.ParsedDoseKey parsed = doseAdministrationService.parseDoseKey(content.doseKey());
        Prescription prescription =
                prescriptionRepository.findById(parsed.prescriptionId()).orElse(null);
        if (prescription != null) {
            Medication med = medicationRepository
                    .findById(prescription.getMedicationId())
                    .orElse(null);
            if (med != null && med.isSpecialControl()) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "REQUIRES_ONLINE",
                        "Special control medication requires online recording, cannot sync offline (BR-M07-20)");
            }
        }
    }

    @Override
    public String apply(DoseResultOfflineContent content, SyncOutcome outcome, Instant effectiveAt) {
        DoseAdministrationService.ParsedDoseKey parsed = doseAdministrationService.parseDoseKey(content.doseKey());
        DoseResultType type = content.resultType() != null ? content.resultType() : DoseResultType.ADMINISTERED;
        Optional<MedicationDose> optDose =
                doseRepository.findByPrescriptionIdAndScheduledTime(parsed.prescriptionId(), parsed.scheduledTime());

        // Check if dose is already closed (two offline devices recorded the same dose, BR-M07-20)
        if (optDose.isPresent()) {
            MedicationDose dose = optDose.get();
            Optional<DoseResult> existingResult = doseResultRepository.findByDoseId(dose.getId());
            if (existingResult.isPresent()) {
                // Route conflicting duplicate to dose_review
                DoseReview review = new DoseReview(
                        existingResult.get().getId(),
                        null,
                        dose.getFloorAreaId(),
                        null,
                        "Offline record rejected due to duplicate dose with pre-existing record (BR-M07-20)",
                        businessTime.now());
                doseReviewRepository.save(review);

                if (existingResult.get().getResultType() == DoseResultType.ADMINISTERED
                        && type == DoseResultType.ADMINISTERED) {
                    eventPublisher.publishEvent(new MedicationAlertRequestedEvent(
                            "POSSIBLE_DUPLICATE_DOSE",
                            "TRUNG_BINH",
                            content.residentId(),
                            "doseKey:" + content.doseKey(),
                            "dup:" + content.doseKey(),
                            effectiveAt,
                            List.of()));
                }

                return "dose_review:" + review.getId();
            }
        }

        if ((type == DoseResultType.ADMINISTERED || type == DoseResultType.REFUSED)
                && content.leaveHandoverId() == null) {
            recordReceipt(
                    content,
                    optDose.orElseGet(() -> doseAdministrationService.getOrMaterializeDose(parsed, effectiveAt, null)));
        }

        // Apply normal administration, refusal, or skip
        DoseDetailView view = switch (type) {
            case ADMINISTERED ->
                doseAdministrationService.administerDose(
                        content.doseKey(),
                        new AdministerDoseRequest(
                                content.administeredAt() != null ? content.administeredAt() : effectiveAt,
                                effectiveAt,
                                null,
                                null,
                                null,
                                null,
                                content.adverseReaction(),
                                content.note(),
                                true,
                                content.leaveHandoverId(),
                                content.measurements()),
                        user.accountId(),
                        null,
                        effectiveAt);
            case REFUSED ->
                doseAdministrationService.refuseDose(
                        content.doseKey(),
                        new RefuseDoseRequest(content.reason(), content.note(), effectiveAt, true),
                        user.accountId(),
                        null,
                        effectiveAt);
            case NOT_ADMINISTERED, MISSED ->
                doseAdministrationService.skipDose(
                        content.doseKey(),
                        new SkipDoseRequest(content.reason(), content.note(), effectiveAt, true),
                        user.accountId(),
                        null,
                        effectiveAt);
        };

        return "dose:" + view.doseId();
    }

    /**
     * Nhận thuốc ghi trên thiết bị (Q-463): chưa ai nhận thì ghi lần nhận theo giờ trên thiết bị; người khác đã nhận thì
     * từ chối (bản tới trước thắng, như BR-M07-20); không có giờ nhận thì từ chối DOSE_NOT_RECEIVED.
     */
    private void recordReceipt(DoseResultOfflineContent content, MedicationDose dose) {
        Long me = user.accountId();
        if (dose.isReceived()) {
            if (!dose.isReceivedBy(me)) {
                throw DoseAdministrationService.receivedByOther(dose);
            }
            return;
        }
        if (content.receivedAt() == null) {
            throw DoseAdministrationService.notReceived();
        }
        dose.receive(me, content.receivedAt());
        doseRepository.save(dose);
        auditLog.write(AuditLogEntry.builder()
                .action(MedicationAuditActions.DOSE_RECEIVED)
                .entity(MedicationAuditActions.DOSE_ENTITY, dose.getId())
                .resident(dose.getResidentId())
                .after(Map.of(
                        "receivedBy", me, "receivedAt", content.receivedAt().toString()))
                .deviceTime(content.receivedAt())
                .build());
    }
}
