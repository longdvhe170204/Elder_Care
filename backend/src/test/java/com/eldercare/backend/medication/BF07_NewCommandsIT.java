package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.medication.api.dto.AdministerDoseRequest;
import com.eldercare.backend.medication.api.dto.DoseMeasurement;
import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.api.dto.NursingShiftView;
import com.eldercare.backend.medication.api.dto.RefuseDoseRequest;
import com.eldercare.backend.medication.api.dto.SkipDoseRequest;
import com.eldercare.backend.medication.api.events.PrnEffectivenessReminder;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.domain.MedicationDose;
import com.eldercare.backend.medication.internal.dose.persistence.DoseResultRepository;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.dose.persistence.TemporaryFloorNurseAssignmentRepository;
import com.eldercare.backend.medication.internal.dose.service.DoseAdministrationService;
import com.eldercare.backend.medication.internal.dose.service.DoseWorkflowService;
import com.eldercare.backend.medication.internal.dose.service.PrnEffectivenessService;
import com.eldercare.backend.medication.internal.dose.service.TemporaryNurseAssignmentService;
import com.eldercare.backend.medication.internal.family.domain.ConfirmBatchUseBody;
import com.eldercare.backend.medication.internal.family.domain.DisposeBatchBody;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchResponse;
import com.eldercare.backend.medication.internal.family.domain.ReceiveBatchBody;
import com.eldercare.backend.medication.internal.family.service.FamilyMedicationService;
import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.ExternalBasisBody;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyBody;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyType;
import com.eldercare.backend.medication.internal.prescription.domain.OrderPrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberBody;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberType;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionResponse;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.domain.SuspensionReason;
import com.eldercare.backend.medication.internal.prescription.domain.TimeCriticality;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionService;
import com.eldercare.backend.medication.internal.reconciliation.domain.CreateReconciliationBody;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationItemBody;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationItemResponse;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationResponse;
import com.eldercare.backend.medication.internal.reconciliation.service.MedicationReconciliationService;
import com.eldercare.backend.medication.internal.schedule.service.MedicationScheduleCalculator;
import com.eldercare.backend.support.RealCareFixture;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.fake.medication.FakeM07Config;
import com.eldercare.backend.support.fake.medication.FakeNursingShifts;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

/**
 * Sửa BF-07 (Q-427 → Q-437): các lệnh mới chạy trên MySQL thật — Nhận liều, Hoãn, chỉ số trước khi dùng, Tiếp tục tạm,
 * hiệu quả và nhắc PRN, Điều dưỡng phụ trách tạm, kiểm tra tiếp nhận và Hủy do hết hạn của thuốc gia đình gửi.
 */
@Import(FakeM07Config.class)
@RecordApplicationEvents
class BF07_NewCommandsIT extends M07IntegrationTestBase {

    @Autowired
    PrescriptionService prescriptionService;

    @Autowired
    PrescriptionRepository prescriptionRepository;

    @Autowired
    MedicationRepository medicationRepository;

    @Autowired
    MedicationDoseRepository doseRepository;

    @Autowired
    DoseResultRepository doseResultRepository;

    @Autowired
    DoseAdministrationService administration;

    @Autowired
    DoseWorkflowService workflow;

    @Autowired
    PrnEffectivenessService prnEffectiveness;

    @Autowired
    TemporaryFloorNurseAssignmentRepository assignmentRepository;

    @Autowired
    FamilyMedicationService familyMedication;

    @Autowired
    MedicationReconciliationService reconciliationService;

    @Autowired
    ApplicationEvents events;

    @Autowired
    com.eldercare.backend.support.fake.medication.FakeShiftNursePort shiftNurses;

    @Autowired
    com.eldercare.backend.administration.account.api.CurrentUser currentUser;

    @Autowired
    com.eldercare.backend.administration.account.api.ProfessionalActivityApi activities;

    private final long residentId = TestUsers.nextId();
    private Long medicationId;
    private Instant now;

    @BeforeEach
    void setUp() {
        jdbc.update(
                "INSERT INTO resident_module_state (resident_id, module, data, version, updated_at)"
                        + " VALUES (?, 'M07', JSON_OBJECT(), 0, UTC_TIMESTAMP(6)) ON DUPLICATE KEY UPDATE version = version",
                residentId);
        Medication medication = new Medication(
                "Insulin " + TestUsers.nextId(), "100 IU/ml", "Tiêm", "Injection", "IU", 30, 30, false, Set.of(103L));
        medicationRepository.save(medication);
        medicationId = medication.getId();
        now = time.now();
        shiftNurses.assignNurse(residentId, currentUser.staffId().orElse(currentUser.accountId()));
    }

    private Prescription prescription(
            PrescriptionType type, TimeCriticality criticality, String measurementsJson, PrescriberType prescriber) {
        Prescription p = new Prescription(
                residentId,
                medicationId,
                new BigDecimal("10"),
                "IU",
                "Injection",
                type,
                type == PrescriptionType.PERIODIC ? FrequencyType.TIMED_SLOTS : null,
                type == PrescriptionType.PERIODIC ? "[\"08:00\"]" : null,
                null,
                null,
                null,
                type == PrescriptionType.PRN ? 60 : null,
                type == PrescriptionType.PRN ? 3 : null,
                now.minus(1, ChronoUnit.DAYS),
                null,
                MedicationSource.FACILITY,
                prescriber,
                prescriber == PrescriberType.EXTERNAL ? "Bệnh viện A" : null,
                prescriber == PrescriberType.EXTERNAL ? "BS Hùng" : null,
                10L,
                prescriber == PrescriberType.EXTERNAL ? LocalDate.now().minusDays(1) : null,
                null,
                "Trước ăn",
                PrescriptionStatus.ACTIVE,
                false,
                null,
                null,
                10L,
                now.minus(1, ChronoUnit.DAYS),
                Set.of(103L),
                now);
        p.applyBf07(criticality, measurementsJson, type == PrescriptionType.PRN ? "đau" : null);
        return prescriptionRepository.save(p);
    }

    private MedicationDose openDose(Prescription prescription, Instant scheduled) {
        MedicationDose dose = new MedicationDose(
                prescription.getId(),
                residentId,
                medicationId,
                scheduled,
                scheduled.minus(30, ChronoUnit.MINUTES),
                scheduled.plus(30, ChronoUnit.MINUTES),
                new BigDecimal("10"),
                "IU",
                MedicationSource.FACILITY,
                false,
                DoseStatus.DUE,
                1L,
                now);
        dose.markDue(now);
        return doseRepository.save(dose);
    }

    private static AdministerDoseRequest administer(Instant at, List<DoseMeasurement> measurements) {
        return new AdministerDoseRequest(at, null, null, null, null, null, null, null, false, null, measurements);
    }

    @Test
    void administer_blocksDuplicateConfirmation_andKeepsReceiver() {
        Prescription p = prescription(PrescriptionType.PERIODIC, TimeCriticality.NORMAL, null, PrescriberType.INTERNAL);
        Instant scheduled = now.minus(5, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES);
        MedicationDose dose = openDose(p, scheduled);
        String key = MedicationScheduleCalculator.doseKey(p.getId(), scheduled);
        long nurseA = TestUsers.nextId();
        long nurseB = TestUsers.nextId();

        workflow.receive(key, nurseA, now);
        administration.administerDose(key, administer(now, null), nurseA, null, now);
        MedicationDose closed = doseRepository.findById(dose.getId()).orElseThrow();
        assertThat(closed.getStatus()).isEqualTo(DoseStatus.ADMINISTERED);
        assertThat(closed.getReceivedById()).isEqualTo(nurseA);

        BusinessException duplicate = catchThrowableOfType(
                BusinessException.class,
                () -> administration.administerDose(key, administer(now, null), nurseB, null, now));
        assertThat(duplicate).isNotNull();
        assertThat(duplicate.status()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void administer_blocksUnassignedNurseWith403() {
        Prescription p = prescription(PrescriptionType.PERIODIC, TimeCriticality.NORMAL, null, PrescriberType.INTERNAL);
        Instant scheduled = now.minus(5, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES);
        openDose(p, scheduled);
        String key = MedicationScheduleCalculator.doseKey(p.getId(), scheduled);
        shiftNurses.assignNurse(residentId, TestUsers.nextId());

        BusinessException forbidden = catchThrowableOfType(
                BusinessException.class,
                () -> administration.administerDose(key, administer(now, null), TestUsers.nextId(), null, now));
        assertThat(forbidden).isNotNull();
        assertThat(forbidden.status()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(forbidden.errorCode()).isEqualTo("NURSE_NOT_ASSIGNED");
    }

    @Test
    void recordedAfterDisconnect_stillBlocksUnassignedNurseWith403() {
        Prescription p = prescription(PrescriptionType.PERIODIC, TimeCriticality.NORMAL, null, PrescriberType.INTERNAL);
        Instant scheduled = now.minus(5, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES);
        openDose(p, scheduled);
        String key = MedicationScheduleCalculator.doseKey(p.getId(), scheduled);
        shiftNurses.assignNurse(residentId, TestUsers.nextId());
        long other = TestUsers.nextId();

        AdministerDoseRequest offline =
                new AdministerDoseRequest(now, null, null, null, null, null, null, null, true, null, null);
        BusinessException administer = catchThrowableOfType(
                BusinessException.class, () -> administration.administerDose(key, offline, other, null, now));
        assertThat(administer).isNotNull();
        assertThat(administer.errorCode()).isEqualTo("NURSE_NOT_ASSIGNED");

        BusinessException refuse = catchThrowableOfType(
                BusinessException.class,
                () -> administration.refuseDose(
                        key, new RefuseDoseRequest("Từ chối", null, null, true), other, null, now));
        assertThat(refuse).isNotNull();
        assertThat(refuse.errorCode()).isEqualTo("NURSE_NOT_ASSIGNED");

        BusinessException skip = catchThrowableOfType(
                BusinessException.class,
                () -> administration.skipDose(key, new SkipDoseRequest("Lý do", null, null, true), other, null, now));
        assertThat(skip).isNotNull();
        assertThat(skip.errorCode()).isEqualTo("NURSE_NOT_ASSIGNED");
    }

    @Test
    void reportedBy_stillBlocksUnassignedNurseWith403() {
        Prescription p = prescription(PrescriptionType.PERIODIC, TimeCriticality.NORMAL, null, PrescriberType.INTERNAL);
        Instant scheduled = now.minus(5, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES);
        openDose(p, scheduled);
        String key = MedicationScheduleCalculator.doseKey(p.getId(), scheduled);
        shiftNurses.assignNurse(residentId, TestUsers.nextId());

        AdministerDoseRequest reported =
                new AdministerDoseRequest(now, null, "FAMILY", 1L, "Người nhà", "Con", null, null, false, null, null);
        BusinessException forbidden = catchThrowableOfType(
                BusinessException.class,
                () -> administration.administerDose(key, reported, TestUsers.nextId(), null, now));
        assertThat(forbidden).isNotNull();
        assertThat(forbidden.errorCode()).isEqualTo("NURSE_NOT_ASSIGNED");
    }

    @Test
    void postpone_requiresReason_keepsStatusAndAllowsLaterAdminister() {
        Prescription p = prescription(PrescriptionType.PERIODIC, TimeCriticality.NORMAL, null, PrescriberType.INTERNAL);
        Instant scheduled = now.minus(5, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES);
        MedicationDose dose = openDose(p, scheduled);
        String key = MedicationScheduleCalculator.doseKey(p.getId(), scheduled);
        long nurse = TestUsers.nextId();

        assertThat(catchThrowableOfType(ConditionNotMetException.class, () -> workflow.postpone(key, " ", nurse, now)))
                .isNotNull();

        workflow.postpone(key, "Đang ăn chưa xong", nurse, now);
        MedicationDose postponed = doseRepository.findById(dose.getId()).orElseThrow();
        assertThat(postponed.getStatus()).isEqualTo(DoseStatus.DUE);
        assertThat(postponed.getPostponedAt()).isNotNull();
        assertThat(postponed.getPostponedReason()).isEqualTo("Đang ăn chưa xong");

        workflow.receive(key, nurse, now);
        administration.administerDose(key, administer(now, null), nurse, null, now);
        assertThat(doseRepository.findById(dose.getId()).orElseThrow().getStatus())
                .isEqualTo(DoseStatus.ADMINISTERED);
    }

    @Test
    void Q514_measurementOptional_administerWithoutIt_andGivenValuesAreStored() {
        Prescription p = prescription(
                PrescriptionType.PERIODIC, TimeCriticality.CRITICAL, "[\"BLOOD_GLUCOSE\"]", PrescriberType.INTERNAL);
        long nurse = TestUsers.nextId();

        // Q-514: không đo vẫn ghi được Đã dùng
        Instant earlier = now.minus(10, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES);
        MedicationDose unmeasured = openDose(p, earlier);
        String earlierKey = MedicationScheduleCalculator.doseKey(p.getId(), earlier);
        workflow.receive(earlierKey, nurse, now);
        administration.administerDose(earlierKey, administer(now, null), nurse, null, now);
        assertThat(jdbc.queryForObject(
                        "SELECT pre_dose_measurements FROM dose_result WHERE dose_id = ?",
                        String.class,
                        unmeasured.getId()))
                .isNull();

        Instant scheduled = now.minus(5, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES);
        MedicationDose dose = openDose(p, scheduled);
        String key = MedicationScheduleCalculator.doseKey(p.getId(), scheduled);
        workflow.receive(key, nurse, now);

        administration.administerDose(
                key,
                administer(now, List.of(new DoseMeasurement("BLOOD_GLUCOSE", new BigDecimal("6.4")))),
                nurse,
                null,
                now);
        String stored = jdbc.queryForObject(
                "SELECT pre_dose_measurements FROM dose_result WHERE dose_id = ?", String.class, dose.getId());
        assertThat(stored).contains("BLOOD_GLUCOSE").contains("6.4");
    }

    @Test
    void resumeTemporarily_onlyCriticalWaitingReconciliation_withDischargePaper() {
        Prescription critical =
                prescription(PrescriptionType.PERIODIC, TimeCriticality.CRITICAL, null, PrescriberType.INTERNAL);
        critical.suspend(SuspensionReason.RECONCILIATION_PENDING);
        prescriptionRepository.save(critical);

        OrderPrescriptionBody wrongBasis = order("PHONE_ORDER");
        assertThat(catchThrowableOfType(
                        ConditionNotMetException.class,
                        () -> prescriptionService.resumeTemporarily(
                                prescriptionService.targetOf(critical.getId()),
                                critical.getId(),
                                wrongBasis,
                                doctor.user().accountId(),
                                true)))
                .isNotNull();

        PrescriptionResponse resumed = prescriptionService.resumeTemporarily(
                prescriptionService.targetOf(critical.getId()),
                critical.getId(),
                order("DISCHARGE_PAPER"),
                doctor.user().accountId(),
                true);
        assertThat(resumed.status()).isEqualTo("ACTIVE");
        assertThat(resumed.tempResumedAt()).isNotNull();
        assertThat(resumed.tempResumeBasis()).contains("Bệnh viện Đa khoa");

        Prescription normal =
                prescription(PrescriptionType.PERIODIC, TimeCriticality.NORMAL, null, PrescriberType.INTERNAL);
        normal.suspend(SuspensionReason.RECONCILIATION_PENDING);
        prescriptionRepository.save(normal);
        assertThat(catchThrowableOfType(
                        ConditionNotMetException.class,
                        () -> prescriptionService.resumeTemporarily(
                                prescriptionService.targetOf(normal.getId()),
                                normal.getId(),
                                order("DISCHARGE_PAPER"),
                                doctor.user().accountId(),
                                true)))
                .isNotNull();
    }

    private static OrderPrescriptionBody order(String basisType) {
        ExternalBasisBody basis = new ExternalBasisBody();
        basis.setFacilityName("Bệnh viện Đa khoa");
        basis.setPrescriberName("BS Lan");
        basis.setPrescribedDate(LocalDate.now().minusDays(1));
        basis.setBasisType(basisType);
        OrderPrescriptionBody body = new OrderPrescriptionBody();
        body.setReason("Về từ bệnh viện, thuốc không thể trễ");
        body.setExternalBasis(basis);
        return body;
    }

    @Test
    void prnEffectiveness_recordedOnce_andReminderSentOnceAfter60Minutes() {
        Prescription p = prescription(PrescriptionType.PRN, TimeCriticality.NORMAL, null, PrescriberType.INTERNAL);
        Instant used = now.minus(2, ChronoUnit.HOURS);
        jdbc.update(
                "INSERT INTO dose_result (kind, prescription_id, resident_id, result_type, administered_at, recorded_at,"
                        + " recorder_id, dosage, dosage_unit, exceeded_limit, reason) VALUES ('PRN', ?, ?, 'ADMINISTERED',"
                        + " ?, ?, ?, 1, 'IU', FALSE, 'đau')",
                p.getId(),
                residentId,
                java.sql.Timestamp.from(used),
                java.sql.Timestamp.from(used),
                nurse.user().accountId());
        Long prnId = jdbc.queryForObject(
                "SELECT id FROM dose_result WHERE kind = 'PRN' AND prescription_id = ?", Long.class, p.getId());

        prnEffectiveness.remind(now);
        prnEffectiveness.remind(now.plus(5, ChronoUnit.MINUTES));
        assertThat(events.stream(PrnEffectivenessReminder.class)
                        .filter(e -> e.prnAdministrationId() == prnId)
                        .count())
                .isEqualTo(1);

        prnEffectiveness.record(
                p.getId(), prnId, "Hết đau sau 30 phút", nurse.user().accountId());
        assertThat(catchThrowableOfType(
                                BusinessException.class,
                                () -> prnEffectiveness.record(
                                        p.getId(),
                                        prnId,
                                        "lần hai",
                                        nurse.user().accountId()))
                        .errorCode())
                .isEqualTo("EFFECTIVENESS_ALREADY_RECORDED");
        assertThat(prnEffectiveness.byAdministration(List.of(prnId))).containsKey(prnId);
    }

    @Test
    void temporaryNurse_onlyWhenFloorHasNoNurse_andNurseIsOnShiftElsewhere() {
        FakeNursingShifts shifts = new FakeNursingShifts();
        long floor = TestUsers.nextId();
        long otherFloor = TestUsers.nextId();
        long lender = TestUsers.nextId();
        long unlicensed = TestUsers.nextId();
        shifts.shift(
                new NursingShiftView(TestUsers.nextId(), floor, now.minusSeconds(3600), now.plusSeconds(3600)),
                List.of());
        shifts.shift(
                new NursingShiftView(TestUsers.nextId(), otherFloor, now.minusSeconds(3600), now.plusSeconds(7200)),
                List.of(lender, unlicensed));
        TemporaryNurseAssignmentService service =
                new TemporaryNurseAssignmentService(assignmentRepository, shifts, activities, licenses);
        long manager = TestUsers.nextId();
        // Chỉ định có giấy phép phát thuốc còn hiệu lực (BR-M07-31); người không có giấy phép bị 403
        jdbc.update(
                "UPDATE catalog_item SET attributes = JSON_SET(attributes, '$.requiredLicenseType', ?)"
                        + " WHERE catalog_type = 'M15.PROFESSIONAL_ACTIVITY' AND code = ?",
                PRESCRIBING_LICENSE,
                com.eldercare.backend.administration.account.api.ProfessionalActivityApi.MEDICATION_ADMINISTRATION);
        licenses.license(
                lender,
                PRESCRIBING_LICENSE,
                new com.eldercare.backend.administration.account.api.spi.LicenseValidity(
                        TestUsers.nextId(), "Giấy phép hành nghề", time.today().plusYears(1), java.util.Set.of()));
        assertThat(catchThrowableOfType(
                                com.eldercare.backend.common.error.PermissionDeniedException.class,
                                () -> service.assign(floor, unlicensed, manager, now))
                        .errorCode())
                .isEqualTo("LEGAL_CONDITION_NOT_MET");

        var assigned = service.assign(floor, lender, manager, now);
        assertThat(assigned.getExpiresAt()).isEqualTo(now.plusSeconds(3600));
        assertThat(service.hasActive(floor, now)).isTrue();
        assertThat(service.hasActive(floor, now.plusSeconds(3601))).isFalse();

        assertThat(catchThrowableOfType(
                                BusinessException.class, () -> service.assign(floor, TestUsers.nextId(), manager, now))
                        .errorCode())
                .isEqualTo("NURSE_NOT_ON_SHIFT");
        assertThat(catchThrowableOfType(BusinessException.class, () -> service.assign(otherFloor, lender, manager, now))
                        .errorCode())
                .isEqualTo("FLOOR_HAS_NURSE");
    }

    private ReceiveBatchBody batch(boolean nameOk, LocalDate expiry) {
        ReceiveBatchBody body = new ReceiveBatchBody();
        body.setCustomName("Paracetamol gia đình");
        body.setCustomConcentration("500 mg");
        body.setInitialQuantity(new BigDecimal("20"));
        body.setUnit("viên");
        body.setExpiryDate(expiry);
        body.setPackagingCondition("Còn nguyên");
        body.setDelivererType("FAMILY_MEMBER");
        body.setDelivererName("Con gái");
        body.setLabelOk(true);
        body.setExpiryOk(true);
        body.setPackagingOk(true);
        body.setNameOk(nameOk);
        return body;
    }

    @Test
    void familyMedication_failedIntakeCheckBlocksUse_andExpiredDisposeNeedsPastExpiry() {
        long actor = nurse.user().accountId();
        FamilyMedicationBatchResponse failed = familyMedication.receiveBatch(
                residentId, batch(false, LocalDate.now().plusMonths(6)), actor);
        assertThat(failed.getNameOk()).isFalse();

        ConfirmBatchUseBody use = new ConfirmBatchUseBody();
        use.setPrescriptionIds(List.of(1L));
        use.setPackagingRecognizable(true);
        assertThat(catchThrowableOfType(
                                BusinessException.class, () -> familyMedication.confirmUse(failed.getId(), use, actor))
                        .errorCode())
                .isEqualTo("INTAKE_CHECK_FAILED");

        DisposeBatchBody dispose = new DisposeBatchBody();
        dispose.setKind("EXPIRED");
        dispose.setQuantity(new BigDecimal("20"));
        dispose.setWitness("Điều dưỡng Mai");
        dispose.setReason("Thuốc hết hạn dùng");
        assertThat(catchThrowableOfType(
                                BusinessException.class,
                                () -> familyMedication.disposeBatch(failed.getId(), dispose, actor))
                        .errorCode())
                .isEqualTo("NOT_EXPIRED");

        FamilyMedicationBatchResponse expired = familyMedication.receiveBatch(
                residentId, batch(true, LocalDate.now().minusDays(2)), actor);
        familyMedication.disposeBatch(expired.getId(), dispose, actor);
        FamilyMedicationBatchResponse after = familyMedication.getBatch(expired.getId());
        assertThat(after.getStatus()).isEqualTo("DISPOSED");
        assertThat(after.getDisposeKind()).isEqualTo("EXPIRED");
        assertThat(after.getWitness()).isEqualTo("Điều dưỡng Mai");
    }

    @Test
    void flowA_Q512_prnIntakeAutoResolvesMedication_noInternalPrn_familyGuidanceOrderAutoBindsReadyBatch() {
        shiftNurses.assignNurse(residentId, nurse.staffId());
        user.set(nurse.user());

        String drugName = "HapacolFlowA-" + TestUsers.nextId();
        ReceiveBatchBody intake = batch(true, LocalDate.now().plusMonths(12));
        intake.setCustomName(drugName);
        intake.setCustomActiveIngredient("Paracetamol");
        intake.setHasPrescription(false);
        intake.setPackagingOk(true);
        FamilyMedicationBatchResponse prnBatch =
                familyMedication.receiveBatch(residentId, intake, nurse.user().accountId());
        assertThat(prnBatch.getMedicationId()).isNotNull();
        assertThat(prnBatch.getStatus()).isEqualTo("PENDING_RECONCILIATION");
        // Thuốc tự sinh không mặc định là thuốc không kê đơn; Bác sĩ đánh dấu ở danh mục (BR-M07-33)
        var med = medicationRepository.findById(prnBatch.getMedicationId()).orElseThrow();
        med.setAllowInternalPrescribe(true);
        medicationRepository.save(med);

        user.set(doctor.user());
        CreatePrescriptionBody doctorPrn = new CreatePrescriptionBody();
        doctorPrn.setCustomMedicationName(drugName);
        doctorPrn.setCustomConcentration("500 mg");
        doctorPrn.setCustomUsageUnit("viên");
        doctorPrn.setCustomActiveIngredient("Paracetamol");
        doctorPrn.setDosage(new BigDecimal("1"));
        doctorPrn.setRoute("Uống");
        doctorPrn.setPrescriptionType("PRN");
        doctorPrn.setMinIntervalMinutes(240);
        doctorPrn.setMaxDosesPer24h(4);
        doctorPrn.setStartedAt(now);
        doctorPrn.setEndedAt(LocalDate.now().plusDays(14));
        doctorPrn.setMedicationSource("FAMILY_SENT");
        doctorPrn.setIndication("Sốt trên 38.5 độ");
        PrescriberBody prescriber = new PrescriberBody();
        prescriber.setType("INTERNAL");
        doctorPrn.setPrescriber(prescriber);
        // Viện không kê đơn (Q-461, Q-512): Bác sĩ cũng không tạo đơn nội bộ
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> prescriptionService.create(
                        PrescriptionService.target(residentId),
                        residentId,
                        doctorPrn,
                        doctor.user().accountId(),
                        true))
                .hasFieldOrPropertyWithValue("errorCode", "INTERNAL_PRESCRIBING_DISABLED");
        prescriber.setType("FAMILY");
        prescriber.setPrescriberName("Con gái");
        prescriber.setPrescribedAt(LocalDate.now());

        PrescriptionResponse created = prescriptionService.create(
                PrescriptionService.target(residentId),
                residentId,
                doctorPrn,
                doctor.user().accountId(),
                true);
        assertThat(created.medicationId()).isEqualTo(prnBatch.getMedicationId());
        assertThat(created.status()).isEqualTo("ACTIVE");

        FamilyMedicationBatchResponse afterBind = familyMedication.getBatch(prnBatch.getId());
        assertThat(afterBind.getStatus()).isEqualTo("IN_USE");
        assertThat(afterBind.getBoundPrescriptionIds()).contains(created.id());
    }

    @Test
    void flowB_periodicIntakeSendsReconciliation_andDoctorConfirmAutoAppliesBatchAndNewDrug() {
        long resId = new RealCareFixture(jdbc, time).resident("IN_RESIDENCE", "LONG_TERM_RESIDENTIAL", now);
        jdbc.update(
                "INSERT INTO resident_module_state (resident_id, module, data, version, updated_at)"
                        + " VALUES (?, 'M07', JSON_OBJECT(), 0, UTC_TIMESTAMP(6)) ON DUPLICATE KEY UPDATE version = version",
                resId);

        // Hướng 1: Điều dưỡng tiếp nhận thuốc định kỳ kèm toa -> tự mở/gửi phiếu đối chiếu; Bác sĩ xác nhận -> IN_USE
        shiftNurses.assignNurse(resId, nurse.staffId());
        user.set(nurse.user());

        String drug1 = "GlucoFlowB1-" + TestUsers.nextId();
        ReceiveBatchBody intake = batch(true, LocalDate.now().plusMonths(10));
        intake.setCustomName(drug1);
        intake.setHasPrescription(true);

        CreatePrescriptionBody rx1 = new CreatePrescriptionBody();
        rx1.setCustomMedicationName(drug1);
        rx1.setCustomConcentration("500 mg");
        rx1.setCustomUsageUnit("viên");
        rx1.setDosage(new BigDecimal("1"));
        rx1.setRoute("Uống");
        rx1.setPrescriptionType("PERIODIC");
        FrequencyBody freq = new FrequencyBody();
        freq.setType("TIMED_SLOTS");
        freq.setTimedSlots(List.of("08:00", "20:00"));
        rx1.setFrequency(freq);
        rx1.setStartedAt(now);
        rx1.setMedicationSource("FAMILY_SENT");
        PrescriberBody extPrescriber = new PrescriberBody();
        extPrescriber.setType("EXTERNAL");
        extPrescriber.setFacilityName("Bệnh viện Bạch Mai");
        extPrescriber.setPrescriberName("BS. Minh");
        extPrescriber.setPrescribedAt(LocalDate.now());
        rx1.setPrescriber(extPrescriber);

        ReceiveBatchBody.ReconciliationOrderBody reconOrder = new ReceiveBatchBody.ReconciliationOrderBody();
        reconOrder.setReason("PROFESSIONAL_REQUEST");
        reconOrder.setReasonDetail("Thuốc định kỳ gia đình gửi kèm toa");
        reconOrder.setFacilityName("Bệnh viện Bạch Mai");
        reconOrder.setPrescriberName("BS. Minh");
        reconOrder.setPrescribedAt(LocalDate.now());
        reconOrder.setNewPrescription(rx1);
        intake.setReconciliationOrder(reconOrder);

        // Q-519 (thay ngoại lệ Q-517): cụ chưa có đơn nào đang dùng vẫn vào phiếu đối chiếu, Bác sĩ xác nhận rồi mới
        // dùng
        FamilyMedicationBatchResponse first =
                familyMedication.receiveBatch(resId, intake, nurse.user().accountId());
        assertThat(first.getStatus()).isEqualTo("PENDING_RECONCILIATION");
        assertThat(first.getBoundPrescriptionIds()).isEmpty();
        ReconciliationResponse firstTicket = reconciliationService.listByResident(resId).stream()
                .filter(t -> "PENDING_CONFIRMATION".equals(t.getStatus()))
                .findFirst()
                .orElseThrow();
        ReconciliationItemResponse firstLine = firstTicket.getItems().stream()
                .filter(i -> first.getId().equals(i.getBatchId()))
                .findFirst()
                .orElseThrow();
        user.set(doctor.user());
        ReconciliationItemBody addFirst = new ReconciliationItemBody();
        addFirst.setSource(firstLine.getSource());
        addFirst.setMedicationDescription(firstLine.getMedicationDescription());
        addFirst.setDecision("ADD_NEW");
        addFirst.setNewPrescription(rx1);
        addFirst.setBatchId(first.getId());
        reconciliationService.updateItems(
                firstTicket.getId(),
                String.valueOf(firstTicket.getVersion()),
                List.of(addFirst),
                doctor.user().accountId());
        long firstOrderId =
                reconciliationService.confirm(firstTicket.getId(), doctor.user().accountId(), true).getItems().stream()
                        .filter(i -> first.getId().equals(i.getBatchId()))
                        .findFirst()
                        .orElseThrow()
                        .getCreatedPrescriptionId();
        assertThat(familyMedication.getBatch(first.getId()).getStatus()).isEqualTo("IN_USE");
        user.set(nurse.user());

        // Đã có đơn đang dùng: thuốc của toa khác vào phiếu đối chiếu gửi Bác sĩ như trước
        ReceiveBatchBody intake2 = batch(true, LocalDate.now().plusMonths(10));
        intake2.setCustomName(drug1 + "-T2");
        intake2.setHasPrescription(true);
        CreatePrescriptionBody rx1b = new CreatePrescriptionBody();
        rx1b.setCustomMedicationName(drug1 + "-T2");
        rx1b.setCustomConcentration("500 mg");
        rx1b.setCustomUsageUnit("viên");
        rx1b.setDosage(new BigDecimal("1"));
        rx1b.setRoute("Uống");
        rx1b.setPrescriptionType("PERIODIC");
        rx1b.setFrequency(freq);
        rx1b.setStartedAt(now);
        rx1b.setMedicationSource("FAMILY_SENT");
        PrescriberBody otherToa = new PrescriberBody();
        otherToa.setType("EXTERNAL");
        otherToa.setFacilityName("Phòng khám Tim mạch");
        otherToa.setPrescriberName("BS. Hòa");
        otherToa.setPrescribedAt(LocalDate.now());
        rx1b.setPrescriber(otherToa);
        ReceiveBatchBody.ReconciliationOrderBody reconOrder2 = new ReceiveBatchBody.ReconciliationOrderBody();
        reconOrder2.setReason("PROFESSIONAL_REQUEST");
        reconOrder2.setReasonDetail("Thuốc định kỳ gia đình gửi kèm toa");
        reconOrder2.setFacilityName("Phòng khám Tim mạch");
        reconOrder2.setPrescriberName("BS. Hòa");
        reconOrder2.setPrescribedAt(LocalDate.now());
        reconOrder2.setNewPrescription(rx1b);
        intake2.setReconciliationOrder(reconOrder2);
        rx1 = rx1b;

        FamilyMedicationBatchResponse batch1 =
                familyMedication.receiveBatch(resId, intake2, nurse.user().accountId());
        assertThat(batch1.getStatus()).isEqualTo("PENDING_RECONCILIATION");

        List<ReconciliationResponse> tickets = reconciliationService.listByResident(resId);
        ReconciliationResponse pendingTicket = tickets.stream()
                .filter(t -> "PENDING_CONFIRMATION".equals(t.getStatus()))
                .findFirst()
                .orElseThrow();
        ReconciliationItemResponse attachedLine = pendingTicket.getItems().stream()
                .filter(i -> batch1.getId().equals(i.getBatchId()))
                .findFirst()
                .orElseThrow();
        assertThat(attachedLine.getReceivedQuantity()).isEqualByComparingTo("20");

        user.set(doctor.user());
        ReconciliationItemBody decisionLine = new ReconciliationItemBody();
        decisionLine.setSource(attachedLine.getSource());
        decisionLine.setMedicationDescription(attachedLine.getMedicationDescription());
        decisionLine.setDecision("ADD_NEW");
        decisionLine.setNewPrescription(rx1);
        decisionLine.setBatchId(batch1.getId());
        ReconciliationItemBody keepFirst = new ReconciliationItemBody();
        keepFirst.setSource("CURRENT_PRESCRIPTION");
        keepFirst.setPrescriptionId(firstOrderId);
        keepFirst.setMedicationDescription(drug1);
        keepFirst.setDecision("CONTINUE");
        reconciliationService.updateItems(
                pendingTicket.getId(),
                String.valueOf(pendingTicket.getVersion()),
                List.of(keepFirst, decisionLine),
                doctor.user().accountId());

        ReconciliationResponse confirmed1 = reconciliationService.confirm(
                pendingTicket.getId(), doctor.user().accountId(), true);
        ReconciliationItemResponse confirmedLine1 = confirmed1.getItems().stream()
                .filter(i -> batch1.getId().equals(i.getBatchId()))
                .findFirst()
                .orElseThrow();
        assertThat(confirmedLine1.getCreatedPrescriptionId()).isNotNull();
        assertThat(familyMedication.getBatch(batch1.getId()).getStatus()).isEqualTo("IN_USE");
        assertThat(familyMedication.getBatch(batch1.getId()).getBoundPrescriptionIds())
                .contains(confirmedLine1.getCreatedPrescriptionId());

        // Hướng 2: Bác sĩ đối chiếu trực tiếp thêm thuốc mới kèm số lượng & hạn dùng -> tự sinh cả đơn + lô IN_USE
        CreateReconciliationBody openB2 = new CreateReconciliationBody();
        openB2.setReason("NEW_PRESCRIPTION");
        openB2.setReasonDetail("Rà soát lại thuốc");
        openB2.setFacilityName("Phòng khám Lão khoa");
        openB2.setPrescriberName("BS. Lan");
        openB2.setPrescribedAt(LocalDate.now());
        ReconciliationResponse ticket2 =
                reconciliationService.create(resId, openB2, doctor.user().accountId(), true);

        String drug2 = "VitaminCFlowB2-" + TestUsers.nextId();
        CreatePrescriptionBody rx2 = new CreatePrescriptionBody();
        rx2.setCustomMedicationName(drug2);
        rx2.setCustomConcentration("1000 mg");
        rx2.setCustomUsageUnit("viên");
        rx2.setDosage(new BigDecimal("1"));
        rx2.setRoute("Uống");
        rx2.setPrescriptionType("PERIODIC");
        rx2.setFrequency(freq);
        rx2.setStartedAt(now);
        rx2.setMedicationSource("FAMILY_SENT");
        rx2.setPrescriber(extPrescriber);

        ReconciliationItemBody existingKeep = new ReconciliationItemBody();
        existingKeep.setSource("CURRENT_PRESCRIPTION");
        existingKeep.setPrescriptionId(confirmedLine1.getCreatedPrescriptionId());
        existingKeep.setMedicationDescription(drug1);
        existingKeep.setDecision("CONTINUE");
        ReconciliationItemBody keepFirstAgain = new ReconciliationItemBody();
        keepFirstAgain.setSource("CURRENT_PRESCRIPTION");
        keepFirstAgain.setPrescriptionId(firstOrderId);
        keepFirstAgain.setMedicationDescription(drug1);
        keepFirstAgain.setDecision("CONTINUE");

        ReconciliationItemBody newDrugLine = new ReconciliationItemBody();
        newDrugLine.setSource("DISCHARGE_PRESCRIPTION");
        newDrugLine.setMedicationDescription(drug2 + " 1000 mg");
        newDrugLine.setDecision("ADD_NEW");
        newDrugLine.setNewPrescription(rx2);
        newDrugLine.setReceivedQuantity(new BigDecimal("30"));
        newDrugLine.setReceivedUnit("viên");
        newDrugLine.setExpiryDate(LocalDate.now().plusYears(1));
        newDrugLine.setLabelOk(true);
        newDrugLine.setExpiryOk(true);
        newDrugLine.setPackagingOk(true);
        newDrugLine.setNameOk(true);

        reconciliationService.updateItems(
                ticket2.getId(),
                String.valueOf(ticket2.getVersion()),
                List.of(keepFirstAgain, existingKeep, newDrugLine),
                doctor.user().accountId());
        reconciliationService.saveDraft(ticket2.getId(), doctor.user().accountId(), true);
        ReconciliationResponse confirmed2 =
                reconciliationService.confirm(ticket2.getId(), doctor.user().accountId(), true);

        ReconciliationItemResponse createdItem2 = confirmed2.getItems().stream()
                .filter(i -> "ADD_NEW".equals(i.getDecision()))
                .findFirst()
                .orElseThrow();
        assertThat(createdItem2.getCreatedPrescriptionId()).isNotNull();
        assertThat(createdItem2.getCreatedBatchId()).isNotNull();

        FamilyMedicationBatchResponse autoBatch = familyMedication.getBatch(createdItem2.getCreatedBatchId());
        assertThat(autoBatch.getStatus()).isEqualTo("IN_USE");
        assertThat(autoBatch.getInitialQuantity()).isEqualByComparingTo("30");
        assertThat(autoBatch.getBoundPrescriptionIds()).contains(createdItem2.getCreatedPrescriptionId());
    }
}
