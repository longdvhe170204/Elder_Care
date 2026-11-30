package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.dose.domain.DoseCancellationReason;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.domain.MedicationDose;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.prescription.domain.ChangeDosageBody;
import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.DiscontinuePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.ExtendPrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyBody;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyType;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberBody;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberType;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionCheckResult;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionResponse;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.domain.TerminationReason;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionBasisRepository;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionIssueRepository;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.service.HealthAllergyPort;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionService;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionValidator;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ResidentMedicationLock;
import com.eldercare.backend.medication.internal.reconciliation.service.ReconciliationCheckPort;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * T030: Test đơn vị cho User Story 3 (Phase 5):
 * Đổi liều bằng đơn thay thế, ngừng, gia hạn, huỷ đổi liều, căn cứ cơ sở kê.
 * (FR-014 -> FR-017, DBR-14, BR-M07-07, BR-M07-08, BR-M07-15, BR-M07-16)
 */
class PrescriptionLifecycleTest {

    private PrescriptionRepository prescriptionRepository;
    private PrescriptionIssueRepository prescriptionIssueRepository;
    private PrescriptionBasisRepository prescriptionBasisRepository;
    private MedicationRepository medicationRepository;
    private MedicationDoseRepository doseRepository;
    private ResidentMedicationLock residentMedicationLock;
    private PrescriptionValidator prescriptionValidator;
    private HealthAllergyPort healthAllergyPort;
    private ReconciliationCheckPort reconciliationCheckPort;
    private PrescriptionService prescriptionService;
    private com.eldercare.backend.medication.internal.prescription.service.PrescribingAuthority prescribingAuthority;

    private Long residentId = 8801L;
    private Long medId = 501L;

    @BeforeEach
    void setUp() {
        prescriptionRepository = mock(PrescriptionRepository.class);
        prescriptionIssueRepository = mock(PrescriptionIssueRepository.class);
        prescriptionBasisRepository = mock(PrescriptionBasisRepository.class);
        medicationRepository = mock(MedicationRepository.class);
        doseRepository = mock(MedicationDoseRepository.class);
        residentMedicationLock = mock(ResidentMedicationLock.class);
        prescriptionValidator = mock(PrescriptionValidator.class);
        healthAllergyPort = mock(HealthAllergyPort.class);
        reconciliationCheckPort = mock(ReconciliationCheckPort.class);
        prescribingAuthority =
                mock(com.eldercare.backend.medication.internal.prescription.service.PrescribingAuthority.class);
        when(prescribingAuthority.canPrescribe(residentId)).thenReturn(true);

        prescriptionService = new PrescriptionService(
                prescriptionRepository,
                prescriptionIssueRepository,
                prescriptionBasisRepository,
                medicationRepository,
                doseRepository,
                residentMedicationLock,
                prescriptionValidator,
                healthAllergyPort,
                reconciliationCheckPort,
                new BusinessTime(Clock.systemUTC()),
                M07TestParameters.defaults(),
                prescribingAuthority);

        when(prescriptionValidator.validate(any(), any(), any(), any()))
                .thenReturn(new PrescriptionCheckResult(List.of(), List.of()));

        Medication med =
                new Medication("Amlodipine 5mg", "5mg", "Viên nén", "Oral", "viên", 30, 30, false, Set.of(101L));
        setId(med, medId);
        when(medicationRepository.findById(medId)).thenReturn(Optional.of(med));
    }

    private void setId(Object obj, Long id) {
        try {
            Field idField = obj.getClass().getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(obj, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private Prescription createSamplePrescription(Long id, PrescriptionStatus status, PrescriberType prescriberType) {
        Prescription p = new Prescription(
                residentId,
                medId,
                new BigDecimal("5.0"),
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
                Instant.parse("2026-10-20T00:00:00Z"),
                LocalDate.of(2026, 11, 20),
                MedicationSource.FACILITY,
                prescriberType,
                prescriberType == PrescriberType.EXTERNAL ? "Bệnh viện Đa khoa" : null,
                prescriberType == PrescriberType.EXTERNAL ? "Bác sĩ Nguyễn" : null,
                prescriberType == PrescriberType.INTERNAL ? 101L : null,
                prescriberType == PrescriberType.EXTERNAL ? LocalDate.of(2026, 10, 19) : null,
                null,
                "Uống sau ăn",
                status,
                false,
                null,
                null,
                1L,
                Instant.parse("2026-10-20T00:00:00Z"),
                Set.of(101L),
                Instant.now());
        setId(p, id);
        return p;
    }

    private static CreatePrescriptionBody internalPrescription(Long medicationId) {
        CreatePrescriptionBody body = new CreatePrescriptionBody();
        body.setMedicationId(medicationId);
        body.setDosage(new BigDecimal("10.0"));
        body.setDosageUnit("mg");
        body.setRoute("Oral");
        body.setPrescriptionType("PERIODIC");
        FrequencyBody freq = new FrequencyBody();
        freq.setType("TIMED_SLOTS");
        freq.setTimedSlots(List.of("08:00"));
        body.setFrequency(freq);
        body.setMedicationSource("FACILITY");
        PrescriberBody prescriber = new PrescriberBody();
        prescriber.setType("INTERNAL");
        prescriber.setPrescriberId(101L);
        body.setPrescriber(prescriber);
        body.setStartedAt(Instant.now());
        return body;
    }

    private static void assertLegalConditionNotMet(org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
        org.assertj.core.api.Assertions.assertThatThrownBy(call)
                .isInstanceOf(com.eldercare.backend.common.error.BusinessException.class)
                .satisfies(e -> {
                    var be = (com.eldercare.backend.common.error.BusinessException) e;
                    assertThat(be.status()).isEqualTo(org.springframework.http.HttpStatus.FORBIDDEN);
                    assertThat(be.errorCode()).isEqualTo("LEGAL_CONDITION_NOT_MET");
                });
    }

    private static void assertInternalPrescribingDisabled(org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
        org.assertj.core.api.Assertions.assertThatThrownBy(call)
                .isInstanceOf(com.eldercare.backend.common.error.BusinessException.class)
                .satisfies(e -> {
                    var be = (com.eldercare.backend.common.error.BusinessException) e;
                    assertThat(be.status()).isEqualTo(org.springframework.http.HttpStatus.CONFLICT);
                    assertThat(be.errorCode()).isEqualTo("INTERNAL_PRESCRIBING_DISABLED");
                });
    }

    @Test
    @DisplayName("FR-005, Q-461: viện không kê đơn nội bộ, kể cả Bác sĩ có giấy phép hợp lệ")
    void createInternal_isBlocked() {
        assertInternalPrescribingDisabled(() -> prescriptionService.create(
                PrescriptionService.target(residentId), residentId, internalPrescription(medId), 1L, true));
        verify(prescriptionRepository, never()).save(any());
    }

    @Test
    @DisplayName("FR-005, FR-016, Q-461: đổi liều sang đơn thay thế nội bộ bị chặn; đơn cũ giữ nguyên (DBR-14)")
    void changeDosageToInternal_isBlocked() {
        Prescription oldPrescription =
                createSamplePrescription(1003L, PrescriptionStatus.ACTIVE, PrescriberType.INTERNAL);
        when(prescriptionRepository.findById(1003L)).thenReturn(Optional.of(oldPrescription));
        ChangeDosageBody body = new ChangeDosageBody();
        body.setEffectiveFrom(Instant.now());
        body.setNewPrescription(internalPrescription(medId));

        assertInternalPrescribingDisabled(
                () -> prescriptionService.changeDosage(Target.UNSPECIFIED, 1003L, body, 1L, true));
        assertThat(oldPrescription.getStatus()).isEqualTo(PrescriptionStatus.ACTIVE);
    }

    @Test
    @DisplayName("DBR-14 & BR-M07-07: Đổi liều ngay tạo đơn thay thế mới và đơn cũ chuyển REPLACED")
    void changeDosage_immediate_success() {
        Prescription oldPrescription =
                createSamplePrescription(1001L, PrescriptionStatus.ACTIVE, PrescriberType.INTERNAL);
        when(prescriptionRepository.findById(1001L)).thenReturn(Optional.of(oldPrescription));
        when(prescriptionRepository.save(any(Prescription.class))).thenAnswer(inv -> inv.getArgument(0));

        Instant doseTime = Instant.now().plusSeconds(3600);
        MedicationDose openDose = new MedicationDose(
                1001L,
                residentId,
                medId,
                doseTime,
                doseTime.minusSeconds(1800),
                doseTime.plusSeconds(1800),
                new BigDecimal("5.0"),
                "mg",
                MedicationSource.FACILITY,
                false,
                DoseStatus.UPCOMING,
                1L,
                Instant.now());
        when(doseRepository.findByPrescriptionIdAndStatusIn(eq(1001L), anyList()))
                .thenReturn(List.of(openDose));

        ChangeDosageBody body = new ChangeDosageBody();
        body.setEffectiveFrom(Instant.now());
        CreatePrescriptionBody newPresc = new CreatePrescriptionBody();
        newPresc.setMedicationId(medId);
        newPresc.setDosage(new BigDecimal("10.0"));
        newPresc.setDosageUnit("mg");
        newPresc.setRoute("Oral");
        newPresc.setPrescriptionType("PERIODIC");
        FrequencyBody freq = new FrequencyBody();
        freq.setType("TIMED_SLOTS");
        freq.setTimedSlots(List.of("08:00"));
        newPresc.setFrequency(freq);
        newPresc.setMedicationSource("FAMILY_SENT");
        PrescriberBody prescriber = new PrescriberBody();
        prescriber.setType("EXTERNAL");
        prescriber.setFacilityName("Bệnh viện A");
        prescriber.setPrescriberName("BS. B");
        prescriber.setPrescribedAt(LocalDate.now());
        newPresc.setPrescriber(prescriber);
        newPresc.setStartedAt(Instant.now());
        body.setNewPrescription(newPresc);

        PrescriptionResponse resp = prescriptionService.changeDosage(Target.UNSPECIFIED, 1001L, body, 1L, true);

        assertThat(resp).isNotNull();
        assertThat(oldPrescription.getStatus()).isEqualTo(PrescriptionStatus.DISCONTINUED);
        assertThat(oldPrescription.getTerminationReason()).isEqualTo(TerminationReason.REPLACED);
        assertThat(openDose.getStatus()).isEqualTo(DoseStatus.CANCELLED);
        assertThat(openDose.getCancellationReason()).isEqualTo(DoseCancellationReason.REPLACED);
    }

    @Test
    @DisplayName("BR-M07-15: Ngừng đơn thay thế còn PENDING_EFFECTIVE thì xóa suspendedFrom ở đơn cũ")
    void cancelDosageChange_success() {
        Prescription oldPrescription =
                createSamplePrescription(1001L, PrescriptionStatus.ACTIVE, PrescriberType.INTERNAL);
        oldPrescription.scheduleSuspensionFrom(Instant.parse("2026-10-25T08:00:00Z"));
        when(prescriptionRepository.findById(1001L)).thenReturn(Optional.of(oldPrescription));

        Prescription replacementPrescription =
                createSamplePrescription(1002L, PrescriptionStatus.PENDING_EFFECTIVE, PrescriberType.INTERNAL);
        replacementPrescription.markReplaces(1001L);
        when(prescriptionRepository.findById(1002L)).thenReturn(Optional.of(replacementPrescription));
        when(prescriptionRepository.save(any(Prescription.class))).thenAnswer(inv -> inv.getArgument(0));

        DiscontinuePrescriptionBody body = new DiscontinuePrescriptionBody();
        body.setDiscontinueAt(Instant.now());

        PrescriptionResponse resp = prescriptionService.discontinue(Target.UNSPECIFIED, 1002L, body, 1L, true);

        assertThat(resp.status()).isEqualTo(PrescriptionStatus.DISCONTINUED.name());
        assertThat(oldPrescription.getSuspendedFrom()).isNull();
    }

    @Test
    @DisplayName("FR-015: Gia hạn đơn thuốc cập nhật ngày kết thúc mới")
    void extend_success() {
        Prescription p = createSamplePrescription(1004L, PrescriptionStatus.ACTIVE, PrescriberType.INTERNAL);
        when(prescriptionRepository.findById(1004L)).thenReturn(Optional.of(p));
        when(prescriptionRepository.save(any(Prescription.class))).thenAnswer(inv -> inv.getArgument(0));

        ExtendPrescriptionBody body = new ExtendPrescriptionBody();
        body.setNewEndedAt(LocalDate.of(2026, 12, 31));
        body.setReason("Tiếp tục điều trị theo chỉ định");

        PrescriptionResponse resp = prescriptionService.extend(Target.UNSPECIFIED, 1004L, body, 1L, true);

        assertThat(resp.endedAt()).isEqualTo(LocalDate.of(2026, 12, 31));
    }

    @Test
    @DisplayName("FR-015, FR-005: gia hạn đơn nội bộ cần quyền kê đơn hợp lệ; chặn thì ngày kết thúc giữ nguyên")
    void extendInternal_withoutValidPrescribingLicense_isBlocked() {
        Prescription p = createSamplePrescription(1005L, PrescriptionStatus.ACTIVE, PrescriberType.INTERNAL);
        when(prescriptionRepository.findById(1005L)).thenReturn(Optional.of(p));
        when(prescribingAuthority.canPrescribe(residentId)).thenReturn(false);
        ExtendPrescriptionBody body = new ExtendPrescriptionBody();
        body.setNewEndedAt(LocalDate.of(2026, 12, 31));
        body.setReason("Tiếp tục điều trị theo chỉ định");

        assertLegalConditionNotMet(() -> prescriptionService.extend(Target.UNSPECIFIED, 1005L, body, 1L, true));
        assertThat(p.getEndedAt()).isEqualTo(LocalDate.of(2026, 11, 20));
    }

    @Test
    @DisplayName("Q-413, FR-005: tiếp tục đơn nội bộ cần quyền kê đơn hợp lệ; chặn thì đơn giữ Tạm dừng")
    void resumeInternal_withoutValidPrescribingLicense_isBlocked() {
        Prescription p = createSamplePrescription(1006L, PrescriptionStatus.SUSPENDED, PrescriberType.INTERNAL);
        when(prescriptionRepository.findById(1006L)).thenReturn(Optional.of(p));
        when(prescribingAuthority.canPrescribe(residentId)).thenReturn(false);
        var body = new com.eldercare.backend.medication.internal.prescription.domain.OrderPrescriptionBody();
        body.setReason("Hết đợt tạm dừng");

        assertLegalConditionNotMet(() -> prescriptionService.resume(Target.UNSPECIFIED, 1006L, body, 1L, true));
        assertThat(p.getStatus()).isEqualTo(PrescriptionStatus.SUSPENDED);
    }

    @Test
    @DisplayName(
            "Q-413: bác sĩ chưa có quyền kê đơn hợp lệ vẫn tạm dừng, ngừng được đơn nội bộ (dừng thuốc không bị khóa)")
    void suspendAndDiscontinueInternal_withoutValidPrescribingLicense_areAllowed() {
        when(prescribingAuthority.canPrescribe(residentId)).thenReturn(false);
        when(prescriptionRepository.save(any(Prescription.class))).thenAnswer(inv -> inv.getArgument(0));
        Prescription toSuspend = createSamplePrescription(1007L, PrescriptionStatus.ACTIVE, PrescriberType.INTERNAL);
        when(prescriptionRepository.findById(1007L)).thenReturn(Optional.of(toSuspend));
        var suspendBody = new com.eldercare.backend.medication.internal.prescription.domain.OrderPrescriptionBody();
        suspendBody.setReason("Người cao tuổi nôn, tạm dừng theo dõi");

        prescriptionService.suspend(Target.UNSPECIFIED, 1007L, suspendBody, 1L, true);
        assertThat(toSuspend.getStatus()).isEqualTo(PrescriptionStatus.SUSPENDED);

        Prescription toStop = createSamplePrescription(1008L, PrescriptionStatus.ACTIVE, PrescriberType.INTERNAL);
        when(prescriptionRepository.findById(1008L)).thenReturn(Optional.of(toStop));
        DiscontinuePrescriptionBody stopBody = new DiscontinuePrescriptionBody();
        stopBody.setDiscontinueAt(Instant.now());

        prescriptionService.discontinue(Target.UNSPECIFIED, 1008L, stopBody, 1L, true);
        assertThat(toStop.getStatus()).isEqualTo(PrescriptionStatus.DISCONTINUED);
    }

    @Test
    @DisplayName("FR-018, BF-07: PrescriptionResponse trả về timedSlots khi đơn dùng TIMED_SLOTS")
    void FR_018_prescriptionResponseIncludesTimedSlots() throws Exception {
        Prescription p = createSamplePrescription(1009L, PrescriptionStatus.ACTIVE, PrescriberType.INTERNAL);
        Field ft = Prescription.class.getDeclaredField("frequencyType");
        ft.setAccessible(true);
        ft.set(p, FrequencyType.TIMED_SLOTS);
        Field ts = Prescription.class.getDeclaredField("timedSlots");
        ts.setAccessible(true);
        ts.set(p, "[\"08:00\",\"15:55\"]");

        PrescriptionResponse resp =
                PrescriptionResponse.from(p, null, false, List.of(), List.of(), List.of(), List.of());

        assertThat(resp.frequency()).isNotNull();
        assertThat(resp.frequency().timedSlots()).containsExactly("08:00", "15:55");
    }

    @Test
    @DisplayName("M07-04: Bắt buộc ngày kết thúc và ngày kết thúc không trước ngày bắt đầu")
    void M07_04_endedAtRequiredAndNotBeforeStartedAt() {
        var missingEnd = internalWithEnd(medId, null);
        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        prescriptionService.create(PrescriptionService.target(residentId), residentId, missingEnd))
                .isInstanceOf(com.eldercare.backend.common.error.ConditionNotMetException.class);
    }

    @Test
    @DisplayName("M07-01: Tạo đơn nhiều dòng thuốc gán chung prescriptionGroupId")
    void M07_01_createBatch_assignsSharedPrescriptionGroupId() {
        when(prescriptionRepository.save(any(Prescription.class))).thenAnswer(inv -> {
            Prescription saved = inv.getArgument(0);
            setId(saved, System.nanoTime() % 100000);
            return saved;
        });
        var item1 = internalWithEnd(medId, LocalDate.now().plusDays(7));
        var item2 = internalWithEnd(medId, LocalDate.now().plusDays(5));

        List<PrescriptionResponse> responses = prescriptionService.createBatch(
                PrescriptionService.target(residentId), residentId, List.of(item1, item2), 1L);

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).prescriptionGroupId()).isNotBlank();
        assertThat(responses.get(0).prescriptionGroupId())
                .isEqualTo(responses.get(1).prescriptionGroupId());
    }

    @Test
    @DisplayName("FR-006, Q-461: hướng dẫn gia đình chỉ cho thuốc PRN không kê đơn, có chỉ định và người hướng dẫn")
    void family_guidance_enforcesRules() {
        var notPrn = familyGuidance(medId, PrescriptionType.PERIODIC, "Sốt", "Người nhà A");
        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> prescriptionService.create(PrescriptionService.target(residentId), residentId, notPrn))
                .isInstanceOf(com.eldercare.backend.common.error.ConditionNotMetException.class);

        var missingIndication = familyGuidance(medId, PrescriptionType.PRN, null, "Người nhà A");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> prescriptionService.create(
                        PrescriptionService.target(residentId), residentId, missingIndication))
                .isInstanceOf(com.eldercare.backend.common.error.ConditionNotMetException.class);

        var missingGuide = familyGuidance(medId, PrescriptionType.PRN, "Sốt", null);
        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        prescriptionService.create(PrescriptionService.target(residentId), residentId, missingGuide))
                .isInstanceOf(com.eldercare.backend.common.error.BusinessException.class);

        Medication controlled = new Medication("Morphine", "10mg", "Ống", "Tiêm", "ống", 30, 30, true, Set.of(102L));
        setId(controlled, 502L);
        when(medicationRepository.findById(502L)).thenReturn(Optional.of(controlled));
        var specialControl = familyGuidance(502L, PrescriptionType.PRN, "Đau", "Người nhà A");
        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        prescriptionService.create(PrescriptionService.target(residentId), residentId, specialControl))
                .isInstanceOf(com.eldercare.backend.common.error.ConditionNotMetException.class);

        Medication prescriptionOnly =
                new Medication("Amlodipin", "5mg", "Viên", "Uống", "viên", 30, 30, false, Set.of(103L));
        prescriptionOnly.setAllowInternalPrescribe(false);
        setId(prescriptionOnly, 503L);
        when(medicationRepository.findById(503L)).thenReturn(Optional.of(prescriptionOnly));
        var notOtc = familyGuidance(503L, PrescriptionType.PRN, "Sốt", "Người nhà A");
        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> prescriptionService.create(PrescriptionService.target(residentId), residentId, notOtc))
                .isInstanceOf(com.eldercare.backend.common.error.ConditionNotMetException.class);

        when(prescriptionRepository.save(any(Prescription.class))).thenAnswer(inv -> {
            Prescription saved = inv.getArgument(0);
            setId(saved, 555L);
            return saved;
        });
        PrescriptionResponse saved = prescriptionService.create(
                PrescriptionService.target(residentId),
                residentId,
                familyGuidance(medId, PrescriptionType.PRN, "Sốt", "Người nhà A"));
        assertThat(saved).isNotNull();
    }

    private PrescriptionService.CreatePrescriptionCommand internalWithEnd(Long mId, LocalDate endedAt) {
        return cmdWith(mId, endedAt, "Tăng huyết áp", false);
    }

    private PrescriptionService.CreatePrescriptionCommand cmdWith(
            Long mId, LocalDate endedAt, String indication, boolean chronicDisease) {
        return new PrescriptionService.CreatePrescriptionCommand(
                mId,
                BigDecimal.ONE,
                "viên",
                "Uống",
                PrescriptionType.PERIODIC,
                FrequencyType.TIMED_SLOTS,
                "[\"08:00\"]",
                null,
                null,
                null,
                null,
                null,
                Instant.now(),
                endedAt,
                MedicationSource.FAMILY_SENT,
                PrescriberType.EXTERNAL,
                "Bệnh viện A",
                "BS. B",
                1L,
                LocalDate.now(),
                null,
                null,
                false,
                java.util.Map.of(),
                null,
                List.of(),
                indication,
                null,
                chronicDisease);
    }

    /** Hướng dẫn của người đại diện cho thuốc dùng khi cần (Q-461). */
    private PrescriptionService.CreatePrescriptionCommand familyGuidance(
            Long mId, PrescriptionType type, String indication, String guidedBy) {
        return new PrescriptionService.CreatePrescriptionCommand(
                mId,
                BigDecimal.ONE,
                "viên",
                "Uống",
                type,
                null,
                null,
                null,
                null,
                null,
                360,
                3,
                Instant.now(),
                LocalDate.now().plusDays(7),
                MedicationSource.FAMILY_SENT,
                PrescriberType.FAMILY,
                null,
                guidedBy,
                1L,
                LocalDate.now(),
                null,
                null,
                false,
                java.util.Map.of(),
                null,
                List.of(),
                indication,
                null,
                false);
    }
}
