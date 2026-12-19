package com.eldercare.backend.medication.internal.schedule.service;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.api.dto.NursingShiftView;
import com.eldercare.backend.medication.api.events.FloorWithoutNurse;
import com.eldercare.backend.medication.api.events.MedicationAlertRequestedEvent;
import com.eldercare.backend.medication.api.spi.NursingShiftPort;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.dose.domain.DoseAuthorityBasis;
import com.eldercare.backend.medication.internal.dose.domain.DoseCancellationReason;
import com.eldercare.backend.medication.internal.dose.domain.DoseResult;
import com.eldercare.backend.medication.internal.dose.domain.DoseResultType;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.domain.MedicationDose;
import com.eldercare.backend.medication.internal.dose.persistence.DoseResultRepository;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.dose.service.DoseAdministrationService;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.reconciliation.service.ReconciliationDeadlines;
import com.eldercare.backend.medication.internal.schedule.persistence.M07JobRunStore;
import com.eldercare.backend.roombedallocation.api.ResidentLocationApi;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates minute and daily scheduled tasks for Module M07 (research D-19, D-06, D-07, D-08; FR-018 -> FR-023).
 */
@Service
public class M07JobService {

    private static final Logger log = LoggerFactory.getLogger(M07JobService.class);

    private final M07JobRunStore jobRunStore;
    private final PrescriptionRepository prescriptionRepository;
    private final MedicationRepository medicationRepository;
    private final MedicationDoseRepository doseRepository;
    private final DoseResultRepository doseResultRepository;
    private final MedicationScheduleCalculator scheduleCalculator;
    private final DoseAdministrationService doseAdministrationService;
    private final ApplicationEventPublisher eventPublisher;
    private final BusinessTime businessTime;
    private final ParameterApi parameters;
    private final ResidentLocationApi locations;
    private final NursingShiftPort shifts;

    private final AbsenceScheduleContexts absenceContexts;

    private final ReconciliationDeadlines deadlines;

    /** BR-M07-31: Điều dưỡng tầng khác được chỉ định phụ trách tạm thì tầng không còn "không có Điều dưỡng". */
    private final com.eldercare.backend.medication.internal.dose.service.TemporaryNurseAssignmentService tempNurses;

    /** BR-M07-04: nhắc ghi hiệu quả thuốc khi cần sau CFG-M07-11. */
    private final com.eldercare.backend.medication.internal.dose.service.PrnEffectivenessService prnEffectiveness;

    /** Lô gia đình gửi của đơn vừa ngừng, hết hạn (bảng trạng thái thuốc gia đình gửi); không có ở test dựng tay. */
    private final com.eldercare.backend.medication.internal.family.service.FamilyBatchHolds familyBatchHolds;

    /** Constructor cho test đơn vị dựng tay: không có lô gia đình gửi. */
    public M07JobService(
            M07JobRunStore jobRunStore,
            PrescriptionRepository prescriptionRepository,
            MedicationRepository medicationRepository,
            MedicationDoseRepository doseRepository,
            DoseResultRepository doseResultRepository,
            MedicationScheduleCalculator scheduleCalculator,
            DoseAdministrationService doseAdministrationService,
            ApplicationEventPublisher eventPublisher,
            BusinessTime businessTime,
            ParameterApi parameters,
            ResidentLocationApi locations,
            NursingShiftPort shifts,
            AbsenceScheduleContexts absenceContexts,
            ReconciliationDeadlines deadlines,
            com.eldercare.backend.medication.internal.dose.service.TemporaryNurseAssignmentService tempNurses,
            com.eldercare.backend.medication.internal.dose.service.PrnEffectivenessService prnEffectiveness) {
        this(
                jobRunStore,
                prescriptionRepository,
                medicationRepository,
                doseRepository,
                doseResultRepository,
                scheduleCalculator,
                doseAdministrationService,
                eventPublisher,
                businessTime,
                parameters,
                locations,
                shifts,
                absenceContexts,
                deadlines,
                tempNurses,
                prnEffectiveness,
                null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public M07JobService(
            M07JobRunStore jobRunStore,
            PrescriptionRepository prescriptionRepository,
            MedicationRepository medicationRepository,
            MedicationDoseRepository doseRepository,
            DoseResultRepository doseResultRepository,
            MedicationScheduleCalculator scheduleCalculator,
            DoseAdministrationService doseAdministrationService,
            ApplicationEventPublisher eventPublisher,
            BusinessTime businessTime,
            ParameterApi parameters,
            ResidentLocationApi locations,
            NursingShiftPort shifts,
            AbsenceScheduleContexts absenceContexts,
            ReconciliationDeadlines deadlines,
            com.eldercare.backend.medication.internal.dose.service.TemporaryNurseAssignmentService tempNurses,
            com.eldercare.backend.medication.internal.dose.service.PrnEffectivenessService prnEffectiveness,
            @org.springframework.beans.factory.annotation.Autowired(required = false)
                    com.eldercare.backend.medication.internal.family.service.FamilyBatchHolds familyBatchHolds) {
        this.familyBatchHolds = familyBatchHolds;
        this.tempNurses = tempNurses;
        this.prnEffectiveness = prnEffectiveness;
        this.deadlines = deadlines;
        this.absenceContexts = absenceContexts;
        this.jobRunStore = jobRunStore;
        this.prescriptionRepository = prescriptionRepository;
        this.medicationRepository = medicationRepository;
        this.doseRepository = doseRepository;
        this.doseResultRepository = doseResultRepository;
        this.scheduleCalculator = scheduleCalculator;
        this.doseAdministrationService = doseAdministrationService;
        this.eventPublisher = eventPublisher;
        this.businessTime = businessTime;
        this.parameters = parameters;
        this.locations = locations;
        this.shifts = shifts;
    }

    /**
     * Runs minute-level tasks for M07:
     * (1) Transition PENDING_EFFECTIVE -> ACTIVE when startedAt is reached;
     * (2) Transition ACTIVE -> DISCONTINUED when discontinueAt is reached;
     * (3) Materialize doses at window start (DUE / SUSPENDED / LEAVE_MEDICATION);
     * (4) Transition DUE -> LATE (when windowTo expires) and trigger reminder;
     * (5) Transition LATE -> MISSED (after CFG-M07-02 grace period) with SYSTEM recording;
     * (6) Close SUSPENDED doses after window end.
     */
    @Transactional
    public void runMinuteTasks(Instant now) {
        // (1) PENDING_EFFECTIVE -> ACTIVE
        transitionPendingPrescriptions(now);

        // (2) ACTIVE -> DISCONTINUED when discontinueAt is reached
        transitionScheduledSuspensions(now);

        // BR-M07-21: thông báo một lần mỗi tầng/ca khi không có Điều dưỡng nhưng có liều sắp tới.
        notifyFloorsWithoutNurse(now);

        // BR-M07-09: tới hạn đối chiếu mà chưa có phiếu Đã xác nhận thì cảnh báo một lần
        deadlines.warnOverdue(now);

        // (3) Materialize doses at window start
        materializeWindowDoses(now);

        // (4) DUE -> LATE
        transitionDueToLate(now);

        // (5) LATE -> MISSED
        transitionLateToMissed(now);

        // (6) Close SUSPENDED doses past window end
        expireSuspendedDoses(now);

        // BR-M07-04: nhắc ghi hiệu quả thuốc khi cần
        if (prnEffectiveness != null) {
            prnEffectiveness.remind(now);
            // Q-512: dùng thuốc khi cần nhiều ngày liền thì đề nghị đi khám
            prnEffectiveness.warnProlongedUse(now);
        }
    }

    private void notifyFloorsWithoutNurse(Instant now) {
        Map<FloorShift, Integer> upcomingByShift = new LinkedHashMap<>();
        for (Prescription prescription : prescriptionRepository.findByStatus(PrescriptionStatus.ACTIVE)) {
            if (prescription.getPrescriptionType() == PrescriptionType.PRN) {
                continue;
            }
            Long floorId = locations
                    .at(prescription.getResidentId(), now)
                    .map(location -> location.floorId())
                    .orElse(null);
            if (floorId == null) {
                continue;
            }
            NursingShiftView shift = shifts.shiftAt(floorId, now).orElse(null);
            if (shift == null
                    || !shifts.nursesWithShift(floorId, now).isEmpty()
                    || (tempNurses != null && tempNurses.hasActive(floorId, now))) {
                continue;
            }
            Instant from = now.isAfter(shift.startsAt()) ? now : shift.startsAt();
            if (!from.isBefore(shift.endsAt())) {
                continue;
            }
            Medication medication = medicationRepository
                    .findById(prescription.getMedicationId())
                    .orElse(null);
            int count = Math.toIntExact(scheduleCalculator
                    .calculate(
                            prescription,
                            medication,
                            from,
                            shift.endsAt(),
                            now,
                            absenceContexts.of(prescription.getResidentId(), floorId))
                    .stream()
                    .filter(slot -> !slot.windowTo().isBefore(now))
                    .count());
            if (count > 0) {
                upcomingByShift.merge(new FloorShift(floorId, shift.id()), count, Integer::sum);
            }
        }

        for (Map.Entry<FloorShift, Integer> entry : upcomingByShift.entrySet()) {
            FloorShift key = entry.getKey();
            String checkpoint = key.floorAreaId() + ":" + key.shiftId();
            if (jobRunStore.isCompleted("FLOOR_WITHOUT_NURSE", checkpoint)) {
                continue;
            }
            eventPublisher.publishEvent(new FloorWithoutNurse(key.floorAreaId(), key.shiftId(), entry.getValue(), now));
            jobRunStore.recordCompletion("FLOOR_WITHOUT_NURSE", checkpoint, "COMPLETED");
        }
    }

    private record FloorShift(long floorAreaId, long shiftId) {}

    private void transitionPendingPrescriptions(Instant now) {
        List<Prescription> pending =
                prescriptionRepository.findByStatusAndStartedAtLessThanEqual(PrescriptionStatus.PENDING_EFFECTIVE, now);
        for (Prescription p : pending) {
            if (!p.isPendingAdmission()) {
                p.activate();
                prescriptionRepository.save(p);
                log.info("Activated prescription {} at startedAt {}", p.getId(), p.getStartedAt());
            }
        }
    }

    private void transitionScheduledSuspensions(Instant now) {
        List<Prescription> toSuspend =
                prescriptionRepository.findByStatusAndSuspendedFromLessThanEqual(PrescriptionStatus.ACTIVE, now);
        for (Prescription p : toSuspend) {
            p.discontinue();
            prescriptionRepository.save(p);
            if (familyBatchHolds != null) {
                familyBatchHolds.prescriptionEnded(p.getId(), now);
            }
            // Cancel remaining open doses
            List<MedicationDose> openDoses = doseRepository.findByPrescriptionIdAndStatusIn(
                    p.getId(), List.of(DoseStatus.UPCOMING, DoseStatus.DUE, DoseStatus.LATE, DoseStatus.SUSPENDED));
            for (MedicationDose d : openDoses) {
                d.cancel(DoseCancellationReason.DISCONTINUED, now);
                doseRepository.save(d);
            }
            log.info("Discontinued prescription {} and cancelled open doses at suspendedFrom {}", p.getId(), now);
        }
    }

    private void materializeWindowDoses(Instant now) {
        List<Prescription> activePrescriptions = prescriptionRepository.findByStatus(PrescriptionStatus.ACTIVE);
        Instant horizon = now.plus(30, ChronoUnit.MINUTES);

        for (Prescription p : activePrescriptions) {
            if (p.getPrescriptionType() == PrescriptionType.PRN) {
                continue;
            }
            Medication med = medicationRepository.findById(p.getMedicationId()).orElse(null);
            List<CalculatedDoseSlot> slots = scheduleCalculator.calculate(
                    p, med, now.minus(12, ChronoUnit.HOURS), horizon, now, absenceContexts.of(p.getResidentId()));

            for (CalculatedDoseSlot slot : slots) {
                if (!now.isBefore(slot.windowFrom()) && MedicationScheduleCalculator.openAfterCreation(p, slot)) {
                    doseAdministrationService.getOrMaterializeDose(
                            new DoseAdministrationService.ParsedDoseKey(slot.prescriptionId(), slot.scheduledTime()),
                            now,
                            null);
                }
            }
        }
    }

    private void transitionDueToLate(Instant now) {
        List<MedicationDose> dueDoses = doseRepository.findByStatusAndWindowToLessThanEqual(DoseStatus.DUE, now);
        for (MedicationDose d : dueDoses) {
            d.markLate(now);
            if (d.getLateRemindedAt() == null) {
                d.markLateReminded(now);
                log.info("Dose {} transitioned to LATE at window_to {}", d.getId(), d.getWindowTo());
            }
            doseRepository.save(d);
        }
    }

    private void transitionLateToMissed(Instant now) {
        java.time.Duration normalGrace =
                parameters.read(ParameterCode.CFG_M07_02).asDuration();
        java.time.Duration criticalGrace =
                parameters.read(ParameterCode.CFG_M07_09).asDuration();
        // Lấy theo mốc sớm hơn rồi lọc theo mức quan trọng của đơn (BR-M07-02, BR-M07-27)
        Instant missedThreshold = now.minus(criticalGrace.compareTo(normalGrace) < 0 ? criticalGrace : normalGrace);
        List<MedicationDose> lateDoses =
                doseRepository.findByStatusAndLateAtLessThanEqual(DoseStatus.LATE, missedThreshold);

        for (MedicationDose d : lateDoses) {
            boolean critical = prescriptionRepository
                    .findById(d.getPrescriptionId())
                    .map(p -> p.getTimeCriticality()
                            == com.eldercare.backend.medication.internal.prescription.domain.TimeCriticality.CRITICAL)
                    .orElse(false);
            if (d.getLateAt() != null && d.getLateAt().isAfter(now.minus(critical ? criticalGrace : normalGrace))) {
                continue;
            }
            d.closeMissedBySystem(now);
            doseRepository.save(d);

            DoseResult result = new DoseResult(
                    d.getId(),
                    d.getResidentId(),
                    d.getFloorAreaId(),
                    DoseResultType.MISSED,
                    null,
                    null,
                    null,
                    DoseAuthorityBasis.SYSTEM,
                    null,
                    null,
                    null,
                    null,
                    null,
                    "CFG-M07-02 grace period expired (BR-M07-02)",
                    null,
                    true,
                    false,
                    false,
                    null,
                    businessTime.now());
            doseResultRepository.save(result);

            // Alert missed dose
            eventPublisher.publishEvent(new MedicationAlertRequestedEvent(
                    "BO_LO_LIEU",
                    "TRUNG_BINH",
                    d.getResidentId(),
                    "dose:" + d.getId(),
                    "missed:" + d.getId(),
                    now,
                    List.of()));
            if (critical) {
                // BR-M07-27: đơn Quan trọng báo ngay Trưởng tầng, Bác sĩ trực cùng Điều dưỡng phụ trách
                Long floorId = d.getFloorAreaId() != null
                        ? d.getFloorAreaId()
                        : locations
                                .at(d.getResidentId(), now)
                                .map(location -> location.floorId())
                                .orElse(null);
                eventPublisher.publishEvent(new com.eldercare.backend.medication.api.events.CriticalDoseMissed(
                        d.getId(), d.getResidentId(), floorId, now));
            }
            log.warn("Dose {} marked MISSED by SYSTEM after grace period", d.getId());
        }
    }

    private void expireSuspendedDoses(Instant now) {
        List<MedicationDose> suspended =
                doseRepository.findByStatusAndEndedAtIsNullAndWindowToLessThanEqual(DoseStatus.SUSPENDED, now);
        for (MedicationDose d : suspended) {
            d.expireSuspension(now);
            doseRepository.save(d);
            log.info("Suspended dose {} expired after window_to {}", d.getId(), d.getWindowTo());
        }
    }

    /**
     * Runs daily tasks for M07:
     * (1) Expire prescriptions past their ended_at date -> EXPIRED;
     * (2) Cancel open doses for expired prescriptions.
     */
    @Transactional
    public void runDailyTasks(LocalDate today, Instant now) {
        String checkpoint = today.toString();
        if (jobRunStore.isCompleted("DAILY_CHECK", checkpoint)) {
            return;
        }

        // 1. Expire prescriptions past their ended_at date -> EXPIRED (applies to both ACTIVE and SUSPENDED -
        // BR-M07-08)
        List<Prescription> expiredPrescriptions = prescriptionRepository.findExpiredPrescriptions(today);

        for (Prescription p : expiredPrescriptions) {
            p.expire();
            prescriptionRepository.save(p);
            if (familyBatchHolds != null) {
                familyBatchHolds.prescriptionEnded(p.getId(), now);
            }

            List<MedicationDose> openDoses = doseRepository.findByPrescriptionIdAndStatusIn(
                    p.getId(), List.of(DoseStatus.UPCOMING, DoseStatus.DUE, DoseStatus.LATE, DoseStatus.SUSPENDED));
            for (MedicationDose d : openDoses) {
                d.cancel(DoseCancellationReason.EXPIRED, now);
                doseRepository.save(d);
            }
            log.info("Expired prescription {} on {}", p.getId(), today);
        }

        // 2. Warn of expiring prescriptions within CFG-M07-04 (default 3 days - FR-017)
        LocalDate warningThreshold = today.plusDays(
                parameters.read(ParameterCode.CFG_M07_04).asDuration().toDays());
        List<Prescription> expiringToWarn = prescriptionRepository.findExpiringPrescriptionsToWarn(warningThreshold);
        for (Prescription p : expiringToWarn) {
            p.markExpirationWarned(now);
            prescriptionRepository.save(p);

            eventPublisher.publishEvent(new MedicationAlertRequestedEvent(
                    "DON_SAP_HET_HAN",
                    "NHE",
                    p.getResidentId(),
                    "prescription:" + p.getId(),
                    "expiring:" + p.getId(),
                    now,
                    List.of()));
            log.info("Warned expiring prescription {} ending at {}", p.getId(), p.getEndedAt());
        }

        // 3. Lô gia đình gửi qua hạn dùng thì Chỉ giữ hộ; sắp hết hạn trong CFG-M07-04 ngày thì nhắc Điều dưỡng (Q-560)
        if (familyBatchHolds != null) {
            familyBatchHolds.daily(
                    today,
                    parameters.read(ParameterCode.CFG_M07_04).asDuration().toDays(),
                    now);
        }

        jobRunStore.recordCompletion("DAILY_CHECK", checkpoint, "COMPLETED");
    }
}
