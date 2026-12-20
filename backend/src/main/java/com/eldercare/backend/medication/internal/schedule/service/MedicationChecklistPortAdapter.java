package com.eldercare.backend.medication.internal.schedule.service;

import com.eldercare.backend.care.api.dto.MedicationChecklistItem;
import com.eldercare.backend.care.api.spi.MedicationChecklistPort;
import com.eldercare.backend.medication.api.MedicationScheduleApi;
import com.eldercare.backend.medication.api.dto.DoseDisplayView;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Adapter implementing SPI port for Module M04 (005): {@link MedicationChecklistPort}.
 */
@Component
public class MedicationChecklistPortAdapter implements MedicationChecklistPort {

    private static final List<PrescriptionStatus> UNENDED =
            List.of(PrescriptionStatus.ACTIVE, PrescriptionStatus.SUSPENDED, PrescriptionStatus.PENDING_EFFECTIVE);

    private final MedicationScheduleApi medicationScheduleApi;
    private final PrescriptionRepository prescriptions;

    public MedicationChecklistPortAdapter(
            MedicationScheduleApi medicationScheduleApi, PrescriptionRepository prescriptions) {
        this.medicationScheduleApi = medicationScheduleApi;
        this.prescriptions = prescriptions;
    }

    @Override
    public Set<Long> withMedication(Collection<Long> residentIds) {
        var result = new HashSet<Long>();
        for (long residentId : residentIds)
            if (!prescriptions.findByResidentIdAndStatusIn(residentId, UNENDED).isEmpty()) result.add(residentId);
        return result;
    }

    public List<MedicationChecklistItem> byShift(Collection<Long> residentIds, Instant from, Instant to) {
        if (residentIds == null || residentIds.isEmpty()) {
            return List.of();
        }
        List<MedicationChecklistItem> results = new ArrayList<>();
        for (Long resId : residentIds) {
            for (DoseDisplayView view : medicationScheduleApi.byResident(resId, from, to)) {
                results.add(toItem(view));
            }
        }
        return results;
    }

    public List<MedicationChecklistItem> byDate(long residentId, LocalDate date) {
        Instant from = date.atStartOfDay(MedicationScheduleCalculator.ZONE_VN).toInstant();
        Instant to = date.atTime(LocalTime.MAX)
                .atZone(MedicationScheduleCalculator.ZONE_VN)
                .toInstant();
        return medicationScheduleApi.byResident(residentId, from, to).stream()
                .map(this::toItem)
                .toList();
    }

    @Override
    public List<DoseView> inRange(Collection<Long> residentIds, Instant from, Instant to) {
        return residentIds.stream()
                .flatMap(residentId -> medicationScheduleApi.byResident(residentId, from, to).stream())
                .filter(dose -> !dose.scheduledTime().isBefore(from)
                        && dose.scheduledTime().isBefore(to))
                .map(dose -> new DoseView(
                        dose.doseKey(),
                        dose.residentId(),
                        dose.prescriptionId(),
                        dose.scheduledTime(),
                        dose.windowStart(),
                        dose.windowEnd(),
                        dose.status().name(),
                        dose.floorSharedDose(),
                        dose.pendingHandoverConfirmation(),
                        dose.awaitingRecordAfterReturn(),
                        dose.requiresOnline(),
                        dose.source().name(),
                        dose.dispenseRecordId(),
                        dose.medication().map(medication -> new MedicationSummary(medication.name())),
                        false))
                .toList();
    }

    private MedicationChecklistItem toItem(DoseDisplayView v) {
        String medName = v.medication().isPresent() ? v.medication().get().name() : "";
        String dosage = v.medication().isPresent() ? v.medication().get().strength() : "";
        return new MedicationChecklistItem(
                v.doseKey(),
                v.residentId(),
                v.prescriptionId(),
                v.scheduledTime(),
                v.windowStart(),
                v.windowEnd(),
                v.status() != null ? v.status().name() : null,
                v.floorSharedDose(),
                v.source() != null ? v.source().name() : null,
                medName,
                dosage);
    }
}
