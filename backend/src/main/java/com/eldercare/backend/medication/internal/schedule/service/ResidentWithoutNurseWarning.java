package com.eldercare.backend.medication.internal.schedule.service;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.medication.api.dto.NursingShiftView;
import com.eldercare.backend.medication.api.events.MedicationAlertRequestedEvent;
import com.eldercare.backend.medication.api.spi.NursingShiftPort;
import com.eldercare.backend.medication.api.spi.ShiftNursePort;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.dose.service.TemporaryNurseAssignmentService;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.schedule.persistence.M07JobRunStore;
import com.eldercare.backend.roombedallocation.api.ResidentLocationApi;
import java.time.Instant;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * BR-M07-34 (Q-474): liều định kỳ sắp tới giờ trong CFG-M07-12 mà người cao tuổi chưa có Điều dưỡng được phân công trong
 * ca và tầng không có Điều dưỡng phụ trách tạm thì báo Trưởng tầng một cảnh báo mức Trung bình; mỗi người cao tuổi mỗi
 * ca báo một lần.
 */
@Component
public class ResidentWithoutNurseWarning {

    static final String ALERT_TYPE = "CHUA_PHAN_CONG_DIEU_DUONG";
    private static final String JOB_KEY = "RESIDENT_WITHOUT_NURSE";

    private final PrescriptionRepository prescriptions;
    private final MedicationRepository medications;
    private final MedicationScheduleCalculator scheduleCalculator;
    private final AbsenceScheduleContexts absenceContexts;
    private final ResidentLocationApi locations;
    private final NursingShiftPort shifts;
    private final ShiftNursePort assignments;
    private final TemporaryNurseAssignmentService tempNurses;
    private final M07JobRunStore jobRunStore;
    private final ParameterApi parameters;
    private final ApplicationEventPublisher events;

    public ResidentWithoutNurseWarning(
            PrescriptionRepository prescriptions,
            MedicationRepository medications,
            MedicationScheduleCalculator scheduleCalculator,
            AbsenceScheduleContexts absenceContexts,
            ResidentLocationApi locations,
            NursingShiftPort shifts,
            ShiftNursePort assignments,
            TemporaryNurseAssignmentService tempNurses,
            M07JobRunStore jobRunStore,
            ParameterApi parameters,
            ApplicationEventPublisher events) {
        this.prescriptions = prescriptions;
        this.medications = medications;
        this.scheduleCalculator = scheduleCalculator;
        this.absenceContexts = absenceContexts;
        this.locations = locations;
        this.shifts = shifts;
        this.assignments = assignments;
        this.tempNurses = tempNurses;
        this.jobRunStore = jobRunStore;
        this.parameters = parameters;
        this.events = events;
    }

    @Transactional
    public void run(Instant now) {
        Instant until = now.plus(parameters.read(ParameterCode.CFG_M07_12).asDuration());
        for (Prescription prescription : prescriptions.findByStatus(PrescriptionStatus.ACTIVE)) {
            if (prescription.getPrescriptionType() == PrescriptionType.PRN) {
                continue;
            }
            long residentId = prescription.getResidentId();
            Long floorId = locations
                    .at(residentId, now)
                    .map(location -> location.floorId())
                    .orElse(null);
            if (floorId == null) {
                continue;
            }
            NursingShiftView shift = shifts.shiftAt(floorId, now).orElse(null);
            if (shift == null
                    || assignments.assignedNurse(residentId, now).isPresent()
                    || tempNurses.hasActive(floorId, now)) {
                continue;
            }
            String checkpoint = residentId + ":" + shift.id();
            if (jobRunStore.isCompleted(JOB_KEY, checkpoint)) {
                continue;
            }
            Medication medication =
                    medications.findById(prescription.getMedicationId()).orElse(null);
            List<CalculatedDoseSlot> upcoming = scheduleCalculator.calculate(
                    prescription, medication, now, until, now, absenceContexts.of(residentId, floorId));
            boolean dueSoon = upcoming.stream()
                    .anyMatch(slot -> !slot.scheduledTime().isAfter(until)
                            && !slot.windowTo().isBefore(now));
            if (!dueSoon) {
                continue;
            }
            events.publishEvent(new MedicationAlertRequestedEvent(
                    ALERT_TYPE,
                    "TRUNG_BINH",
                    residentId,
                    "resident:" + residentId,
                    ALERT_TYPE + ":" + checkpoint,
                    now,
                    List.of()));
            jobRunStore.recordCompletion(JOB_KEY, checkpoint, "COMPLETED");
        }
    }
}
