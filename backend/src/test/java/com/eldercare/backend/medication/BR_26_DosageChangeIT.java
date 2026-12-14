package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.dose.domain.DoseCancellationReason;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.domain.MedicationDose;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.family.domain.DelivererType;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchStatus;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationPrescription;
import com.eldercare.backend.medication.internal.prescription.domain.ChangeDosageBody;
import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyBody;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyType;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberBody;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionResponse;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionService;
import com.eldercare.backend.support.TestUsers;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * T030: Test BR-M07-07 & FR-016: Changing dosage or discontinuing a prescription cancels open doses
 * from the effective time, while preserving already-administered doses.
 */
class BR_26_DosageChangeIT extends M07IntegrationTestBase {

    @Autowired
    private PrescriptionService prescriptionService;

    @Autowired
    private PrescriptionRepository prescriptionRepository;

    @Autowired
    private MedicationRepository medicationRepository;

    @Autowired
    private MedicationDoseRepository doseRepository;

    private Long residentId = TestUsers.nextId();
    private Long medId = 8802L;

    @BeforeEach
    void setUp() {
        jdbc.update(
                "INSERT INTO resident_module_state (resident_id, module, data, version, updated_at)"
                        + " VALUES (?, 'M07', JSON_OBJECT(), 0, UTC_TIMESTAMP(6)) "
                        + "ON DUPLICATE KEY UPDATE version = version",
                residentId);

        Medication med = new Medication(
                "Metformin 500mg " + TestUsers.nextId(),
                "500mg",
                "Viên nén",
                "Oral",
                "viên",
                30,
                30,
                false,
                Set.of(102L));
        medicationRepository.save(med);
        medId = med.getId();
    }

    @Test
    @DisplayName("BR-M07-07: Changing dosage cancels unclosed doses from effective time, but keeps administered doses")
    void changeDosage_cancelsUnclosedDoses_keepsAdministered() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        // 1. Create prescription
        Prescription p = new Prescription(
                residentId,
                medId,
                new BigDecimal("500"),
                "mg",
                "Oral",
                PrescriptionType.PERIODIC,
                FrequencyType.TIMED_SLOTS,
                "[\"08:00\", \"12:00\", \"20:00\"]",
                null,
                null,
                null,
                null,
                null,
                now.minus(1, ChronoUnit.DAYS),
                null,
                MedicationSource.FACILITY,
                com.eldercare.backend.medication.internal.prescription.domain.PrescriberType.INTERNAL,
                null,
                null,
                10L,
                null,
                null,
                "Sau ăn",
                PrescriptionStatus.ACTIVE,
                false,
                null,
                null,
                10L,
                now.minus(1, ChronoUnit.DAYS),
                Set.of(102L),
                Instant.now());
        Prescription savedOld = prescriptionRepository.save(p);
        Long oldId = savedOld.getId();

        // 2. Materialize three doses:
        // Dose 1: 08:00 today - already administered
        Instant dose1Time = now.minus(4, ChronoUnit.HOURS);
        MedicationDose dose1 = new MedicationDose(
                oldId,
                residentId,
                medId,
                dose1Time,
                dose1Time.minus(30, ChronoUnit.MINUTES),
                dose1Time.plus(30, ChronoUnit.MINUTES),
                new BigDecimal("500"),
                "mg",
                MedicationSource.FACILITY,
                false,
                DoseStatus.ADMINISTERED,
                1L,
                Instant.now());
        doseRepository.save(dose1);

        // Dose 2: 12:00 today - due (open)
        Instant dose2Time = now.plus(1, ChronoUnit.HOURS);
        MedicationDose dose2 = new MedicationDose(
                oldId,
                residentId,
                medId,
                dose2Time,
                dose2Time.minus(30, ChronoUnit.MINUTES),
                dose2Time.plus(30, ChronoUnit.MINUTES),
                new BigDecimal("500"),
                "mg",
                MedicationSource.FACILITY,
                false,
                DoseStatus.DUE,
                1L,
                Instant.now());
        doseRepository.save(dose2);

        // Dose 3: 20:00 today - upcoming (open)
        Instant dose3Time = now.plus(7, ChronoUnit.HOURS);
        MedicationDose dose3 = new MedicationDose(
                oldId,
                residentId,
                medId,
                dose3Time,
                dose3Time.minus(30, ChronoUnit.MINUTES),
                dose3Time.plus(30, ChronoUnit.MINUTES),
                new BigDecimal("500"),
                "mg",
                MedicationSource.FACILITY,
                false,
                DoseStatus.UPCOMING,
                1L,
                Instant.now());
        doseRepository.save(dose3);

        // 3. Change dosage from 10:00 today (effective immediately)
        CreatePrescriptionBody newBody = new CreatePrescriptionBody();
        newBody.setMedicationId(medId);
        newBody.setDosage(new BigDecimal("1000"));
        newBody.setDosageUnit("mg");
        newBody.setRoute("Oral");
        newBody.setPrescriptionType("PERIODIC");

        FrequencyBody freq = new FrequencyBody();
        freq.setType("TIMED_SLOTS");
        freq.setTimedSlots(List.of("08:00", "20:00"));
        newBody.setFrequency(freq);
        newBody.setStartedAt(now);
        newBody.setMedicationSource("FAMILY_SENT");

        PrescriberBody prescriber = new PrescriberBody();
        prescriber.setType("EXTERNAL");
        prescriber.setFacilityName("Bệnh viện A");
        prescriber.setPrescriberName("BS. B");
        prescriber.setPrescribedAt(java.time.LocalDate.now());
        prescriber.setPrescriberId(10L);
        newBody.setPrescriber(prescriber);

        ChangeDosageBody changeCmd = new ChangeDosageBody();
        changeCmd.setNewPrescription(newBody);
        changeCmd.setEffectiveFrom(now);
        changeCmd.setReason("Đổi sang liều 1000mg");

        PrescriptionResponse replacement =
                prescriptionService.changeDosage(prescriptionService.targetOf(oldId), oldId, changeCmd, 10L, true);

        // 4. Assertions:
        // Dose 1 remains ADMINISTERED
        MedicationDose reloadedDose1 = doseRepository.findById(dose1.getId()).orElseThrow();
        assertThat(reloadedDose1.getStatus()).isEqualTo(DoseStatus.ADMINISTERED);

        // Dose 2 and Dose 3 were cancelled with reason REPLACED
        MedicationDose reloadedDose2 = doseRepository.findById(dose2.getId()).orElseThrow();
        assertThat(reloadedDose2.getStatus()).isEqualTo(DoseStatus.CANCELLED);
        assertThat(reloadedDose2.getCancellationReason()).isEqualTo(DoseCancellationReason.REPLACED);

        MedicationDose reloadedDose3 = doseRepository.findById(dose3.getId()).orElseThrow();
        assertThat(reloadedDose3.getStatus()).isEqualTo(DoseStatus.CANCELLED);
        assertThat(reloadedDose3.getCancellationReason()).isEqualTo(DoseCancellationReason.REPLACED);

        // Old prescription is discontinued with reason REPLACED
        Prescription reloadedOld = prescriptionRepository.findById(oldId).orElseThrow();
        assertThat(reloadedOld.getStatus()).isEqualTo(PrescriptionStatus.DISCONTINUED);
    }

    @org.springframework.beans.factory.annotation.Autowired
    com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationBatchRepository batches;

    @org.springframework.beans.factory.annotation.Autowired
    com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationPrescriptionRepository links;

    @Test
    @DisplayName("FR-043: đổi liều cùng thuốc gia đình gửi thì lô chuyển sang đơn thay thế")
    void changeDosage_sameFamilyMedication_movesBatchToReplacement() {
        Long oldId = familyPrescription(medId);
        Long batchId = familyBatchLinkedTo(oldId);

        Long newId = changeTo(oldId, medId);

        assertThat(links.findByPrescriptionIdAndBoundToIsNull(newId))
                .extracting(l -> l.getBatchId())
                .containsExactly(batchId);
        assertThat(batches.findById(batchId).orElseThrow().getStatus()).isEqualTo(FamilyMedicationBatchStatus.IN_USE);
    }

    @Test
    @DisplayName("FR-043: đổi sang thuốc khác thì lô cũ chuyển Chỉ giữ hộ")
    void changeDosage_otherMedication_putsBatchOnHold() {
        Long oldId = familyPrescription(medId);
        Long batchId = familyBatchLinkedTo(oldId);
        Medication other = new Medication(
                "Amlodipin " + TestUsers.nextId(), "5mg", "Viên nén", "Oral", "viên", 30, 30, false, Set.of(103L));
        medicationRepository.save(other);

        Long newId = changeTo(oldId, other.getId());

        assertThat(links.findByPrescriptionIdAndBoundToIsNull(newId)).isEmpty();
        assertThat(batches.findById(batchId).orElseThrow().getStatus())
                .isEqualTo(FamilyMedicationBatchStatus.HOLD_ONLY);
    }

    private Long familyPrescription(Long medication) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Prescription p = new Prescription(
                residentId,
                medication,
                new BigDecimal("500"),
                "mg",
                "Oral",
                PrescriptionType.PERIODIC,
                FrequencyType.TIMED_SLOTS,
                "[\"08:00\"]",
                null,
                null,
                null,
                null,
                null,
                now.minus(1, ChronoUnit.DAYS),
                null,
                MedicationSource.FAMILY_SENT,
                com.eldercare.backend.medication.internal.prescription.domain.PrescriberType.INTERNAL,
                null,
                null,
                10L,
                null,
                null,
                "Sau ăn",
                PrescriptionStatus.ACTIVE,
                false,
                null,
                null,
                10L,
                now.minus(1, ChronoUnit.DAYS),
                Set.of(102L),
                Instant.now());
        return prescriptionRepository.save(p).getId();
    }

    private Long familyBatchLinkedTo(Long prescriptionId) {
        Instant now = Instant.now();
        Long batchId = batches.save(new FamilyMedicationBatch(
                        residentId,
                        medId,
                        "Metformin",
                        "Metformin",
                        "500mg",
                        new BigDecimal("30"),
                        "viên",
                        java.time.LocalDate.now().plusMonths(6),
                        "Nguyên vẹn",
                        true,
                        null,
                        DelivererType.FAMILY_MEMBER,
                        200L,
                        "Con trai",
                        "Con",
                        null,
                        1L,
                        now,
                        FamilyMedicationBatchStatus.IN_USE,
                        null,
                        now))
                .getId();
        links.save(new FamilyMedicationPrescription(batchId, prescriptionId, now));
        return batchId;
    }

    private Long changeTo(Long oldId, Long medication) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        CreatePrescriptionBody body = new CreatePrescriptionBody();
        body.setMedicationId(medication);
        body.setDosage(new BigDecimal("1000"));
        body.setDosageUnit("mg");
        body.setRoute("Oral");
        body.setPrescriptionType("PERIODIC");
        FrequencyBody frequency = new FrequencyBody();
        frequency.setType("TIMED_SLOTS");
        frequency.setTimedSlots(List.of("08:00"));
        body.setFrequency(frequency);
        body.setStartedAt(now);
        body.setMedicationSource("FAMILY_SENT");
        PrescriberBody prescriber = new PrescriberBody();
        prescriber.setType("EXTERNAL");
        prescriber.setFacilityName("Bệnh viện A");
        prescriber.setPrescriberName("BS. B");
        prescriber.setPrescribedAt(java.time.LocalDate.now());
        prescriber.setPrescriberId(10L);
        body.setPrescriber(prescriber);
        ChangeDosageBody command = new ChangeDosageBody();
        command.setNewPrescription(body);
        command.setEffectiveFrom(now);
        command.setReason("Đổi liều theo toa mới");
        return prescriptionService
                .changeDosage(prescriptionService.targetOf(oldId), oldId, command, 10L, true)
                .id();
    }
}
