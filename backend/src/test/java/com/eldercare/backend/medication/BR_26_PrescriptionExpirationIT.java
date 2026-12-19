package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.api.events.FamilyMedicationBatchExpiring;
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
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationBatchRepository;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationPrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyType;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionService;
import com.eldercare.backend.medication.internal.schedule.service.M07JobService;
import com.eldercare.backend.support.TestUsers;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

/**
 * T030: Test BR-M07-08 & FR-015, FR-017: Prescription expiration and extension.
 * Both ACTIVE and SUSPENDED prescriptions expire when end date passes.
 * Expiration warning is issued CFG-M07-04 (3 days) before end date.
 * Extending requires new end date strictly after current end date.
 */
@RecordApplicationEvents
class BR_26_PrescriptionExpirationIT extends M07IntegrationTestBase {

    @Autowired
    private M07JobService jobService;

    @Autowired
    private PrescriptionService prescriptionService;

    @Autowired
    private PrescriptionRepository prescriptionRepository;

    @Autowired
    private MedicationRepository medicationRepository;

    @Autowired
    private MedicationDoseRepository doseRepository;

    @Autowired
    private FamilyMedicationBatchRepository batches;

    @Autowired
    private FamilyMedicationPrescriptionRepository links;

    @Autowired
    private ApplicationEvents events;

    private Long residentId = TestUsers.nextId();
    private Long medId = 8805L;

    @BeforeEach
    void setUp() {
        jdbc.update(
                "INSERT INTO resident_module_state (resident_id, module, data, version, updated_at)"
                        + " VALUES (?, 'M07', JSON_OBJECT(), 0, UTC_TIMESTAMP(6)) "
                        + "ON DUPLICATE KEY UPDATE version = version",
                residentId);

        Medication med = new Medication(
                "Omeprazole 20mg " + TestUsers.nextId(),
                "20mg",
                "Viên nang",
                "Oral",
                "viên",
                30,
                30,
                false,
                Set.of(105L));
        medicationRepository.save(med);
        medId = med.getId();
    }

    @Test
    @DisplayName("BR-M07-08: Both ACTIVE and SUSPENDED prescriptions expire and cancel open doses")
    void dailyJob_expiresActiveAndSuspendedPrescriptions() throws SQLException {
        LocalDate today = LocalDate.now();
        Instant now = Instant.now();
        // Việc hằng ngày chạy một lần mỗi ngày (research D-19): bỏ dấu đã chạy của lần chạy test trước cùng ngày
        try (Connection c = adminConnection();
                Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM reminder_marker WHERE kind = 'M07.JOB.DAILY_CHECK'"
                    + " AND entity_type = 'M07.JOB' AND entity_id = 0 AND marker = '"
                    + today
                    + "'");
        }

        // 1. ACTIVE prescription ended yesterday
        Prescription activePresc = new Prescription(
                residentId,
                medId,
                new BigDecimal("20"),
                "mg",
                "Oral",
                PrescriptionType.PERIODIC,
                FrequencyType.TIMED_SLOTS,
                "[\"07:00\"]",
                null,
                null,
                null,
                null,
                null,
                now.minus(10, ChronoUnit.DAYS),
                today.minusDays(1),
                MedicationSource.FACILITY,
                com.eldercare.backend.medication.internal.prescription.domain.PrescriberType.INTERNAL,
                null,
                null,
                10L,
                null,
                null,
                "Trước ăn sáng",
                PrescriptionStatus.ACTIVE,
                false,
                null,
                null,
                10L,
                now.minus(10, ChronoUnit.DAYS),
                Set.of(105L),
                Instant.now());
        Prescription savedActive = prescriptionRepository.save(activePresc);

        // Open dose for active prescription
        MedicationDose dose = new MedicationDose(
                savedActive.getId(),
                residentId,
                medId,
                now.plus(1, ChronoUnit.DAYS),
                now.plus(1, ChronoUnit.DAYS).minus(30, ChronoUnit.MINUTES),
                now.plus(1, ChronoUnit.DAYS).plus(30, ChronoUnit.MINUTES),
                new BigDecimal("20"),
                "mg",
                MedicationSource.FACILITY,
                false,
                DoseStatus.UPCOMING,
                1L,
                Instant.now());
        doseRepository.save(dose);

        // 2. SUSPENDED prescription ended yesterday (BR-M07-08 scenario 9)
        Prescription suspendedPresc = new Prescription(
                residentId,
                medId,
                new BigDecimal("20"),
                "mg",
                "Oral",
                PrescriptionType.PERIODIC,
                FrequencyType.TIMED_SLOTS,
                "[\"07:00\"]",
                null,
                null,
                null,
                null,
                null,
                now.minus(10, ChronoUnit.DAYS),
                today.minusDays(1),
                MedicationSource.FACILITY,
                com.eldercare.backend.medication.internal.prescription.domain.PrescriberType.INTERNAL,
                null,
                null,
                10L,
                null,
                null,
                "Trước ăn sáng",
                PrescriptionStatus.SUSPENDED,
                false,
                null,
                null,
                10L,
                now.minus(10, ChronoUnit.DAYS),
                Set.of(105L),
                Instant.now());
        Prescription savedSuspended = prescriptionRepository.save(suspendedPresc);

        // Lô gia đình gửi: một lô dùng cho đơn sắp hết hạn, một lô Được sử dụng đã qua hạn dùng, một lô giữ hộ còn 2
        // ngày
        Long linkedBatch = batch(FamilyMedicationBatchStatus.IN_USE, today.plusMonths(6), now);
        links.save(new FamilyMedicationPrescription(linkedBatch, savedActive.getId(), now));
        Long pastExpiryBatch = batch(FamilyMedicationBatchStatus.IN_USE, today.minusDays(1), now);
        Long expiringBatch = batch(FamilyMedicationBatchStatus.HOLD_ONLY, today.plusDays(2), now);

        // Run daily task for today
        jobService.runDailyTasks(today, now);

        // Bảng trạng thái thuốc gia đình gửi: đơn Hết hạn, không đơn thay thế → Chỉ giữ hộ; qua hạn dùng → Chỉ giữ hộ
        assertThat(batches.findById(linkedBatch).orElseThrow().getStatus())
                .isEqualTo(FamilyMedicationBatchStatus.HOLD_ONLY);
        assertThat(batches.findById(pastExpiryBatch).orElseThrow().getStatus())
                .isEqualTo(FamilyMedicationBatchStatus.HOLD_ONLY);
        // Q-560: lô sắp hết hạn dùng trong CFG-M07-04 ngày thì nhắc Điều dưỡng; lô đã qua hạn thì không nhắc
        assertThat(events.stream(FamilyMedicationBatchExpiring.class).map(FamilyMedicationBatchExpiring::batchId))
                .contains(expiringBatch)
                .doesNotContain(pastExpiryBatch, linkedBatch);

        // Both prescriptions should be EXPIRED
        Prescription reloadedActive =
                prescriptionRepository.findById(savedActive.getId()).orElseThrow();
        assertThat(reloadedActive.getStatus()).isEqualTo(PrescriptionStatus.EXPIRED);

        Prescription reloadedSuspended =
                prescriptionRepository.findById(savedSuspended.getId()).orElseThrow();
        assertThat(reloadedSuspended.getStatus()).isEqualTo(PrescriptionStatus.EXPIRED);

        // Open dose is cancelled with reason EXPIRED
        MedicationDose reloadedDose = doseRepository.findById(dose.getId()).orElseThrow();
        assertThat(reloadedDose.getStatus()).isEqualTo(DoseStatus.CANCELLED);
        assertThat(reloadedDose.getCancellationReason()).isEqualTo(DoseCancellationReason.EXPIRED);
    }

    private Long batch(FamilyMedicationBatchStatus status, LocalDate expiry, Instant now) {
        return batches.save(new FamilyMedicationBatch(
                        residentId,
                        medId,
                        "Omeprazole",
                        "Omeprazole",
                        "20mg",
                        new BigDecimal("30"),
                        "viên",
                        expiry,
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
                        status,
                        null,
                        now))
                .getId();
    }
}
