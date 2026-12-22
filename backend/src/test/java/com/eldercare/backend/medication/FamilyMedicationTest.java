package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.api.events.FamilyMedicationBatchReceived;
import com.eldercare.backend.medication.api.events.FamilyMedicationIntakeFailed;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.family.domain.ConfirmBatchUseBody;
import com.eldercare.backend.medication.internal.family.domain.DelivererType;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchStatus;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationPrescription;
import com.eldercare.backend.medication.internal.family.domain.ReceiveBatchBody;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationBatchRepository;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationPrescriptionRepository;
import com.eldercare.backend.medication.internal.family.service.FamilyMedicationService;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyType;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberType;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ResidentMedicationLock;
import com.eldercare.backend.medication.web.FamilyMedicationController;
import com.eldercare.backend.medication.web.request.*;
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
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class FamilyMedicationTest {

    private FamilyMedicationBatchRepository batchRepo;
    private FamilyMedicationPrescriptionRepository batchPrescriptionRepo;
    private PrescriptionRepository prescriptionRepo;
    private MedicationRepository medicationRepo;
    private ResidentMedicationLock residentMedicationLock;
    private ApplicationEventPublisher events;

    private FamilyMedicationService familyMedicationService;

    @BeforeEach
    void setUp() {
        batchRepo = mock(FamilyMedicationBatchRepository.class);
        batchPrescriptionRepo = mock(FamilyMedicationPrescriptionRepository.class);
        prescriptionRepo = mock(PrescriptionRepository.class);
        medicationRepo = mock(MedicationRepository.class);
        residentMedicationLock = mock(ResidentMedicationLock.class);
        events = mock(ApplicationEventPublisher.class);

        familyMedicationService = new FamilyMedicationService(
                batchRepo,
                batchPrescriptionRepo,
                prescriptionRepo,
                medicationRepo,
                residentMedicationLock,
                events,
                new BusinessTime(Clock.systemUTC()));
    }

    private void setField(Object entity, String name, Object value) {
        try {
            Field f = entity.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(entity, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private FamilyMedicationBatch createBatch(Long id, FamilyMedicationBatchStatus status) {
        FamilyMedicationBatch b = new FamilyMedicationBatch(
                100L,
                10L,
                "Donepezil",
                "Donepezil HCl",
                "5mg",
                new BigDecimal("30.0"),
                "viên",
                LocalDate.now().plusMonths(6),
                "Nguyên vẹn",
                true,
                null,
                DelivererType.FAMILY_MEMBER,
                200L,
                "Con trai",
                "Con",
                null,
                1L,
                Instant.now(),
                status,
                null,
                Instant.now());
        setField(b, "id", id);
        return b;
    }

    private Prescription createPrescription(Long id, Long residentId, Long medicationId) {
        Prescription p = new Prescription(
                residentId,
                medicationId,
                new BigDecimal("1.0"),
                "viên",
                "Oral",
                PrescriptionType.PERIODIC,
                FrequencyType.TIMED_SLOTS,
                "[\"08:00\"]",
                null,
                null,
                null,
                null,
                null,
                Instant.now(),
                LocalDate.now().plusMonths(1),
                MedicationSource.FAMILY_SENT,
                PrescriberType.INTERNAL,
                null,
                null,
                1L,
                null,
                null,
                null,
                PrescriptionStatus.ACTIVE,
                false,
                null,
                null,
                1L,
                Instant.now(),
                Set.of(medicationId),
                Instant.now());
        setField(p, "id", id);
        return p;
    }

    @Test
    @DisplayName("BR-M07-18: Xác nhận sử dụng thành công -> Được sử dụng và gắn đơn")
    void confirmUse_success() {
        FamilyMedicationBatch batch = createBatch(1L, FamilyMedicationBatchStatus.PENDING_RECONCILIATION);
        when(batchRepo.findById(1L)).thenReturn(Optional.of(batch));
        when(prescriptionRepo.findAllById(List.of(101L))).thenReturn(List.of(createPrescription(101L, 100L, 10L)));
        when(batchRepo.save(any(FamilyMedicationBatch.class))).thenReturn(batch);
        ConfirmBatchUseBody body = new ConfirmBatchUseBody();
        body.setPrescriptionIds(List.of(101L));
        body.setPackagingRecognizable(true);

        familyMedicationService.confirmUse(1L, body, 1L);

        assertThat(batch.getStatus()).isEqualTo(FamilyMedicationBatchStatus.IN_USE);
        verify(batchPrescriptionRepo).save(any(FamilyMedicationPrescription.class));
    }

    @Test
    @DisplayName("FR-041, FR-045 (Q-393): Ghi dùng hết -> Đã dùng hết, gỡ liên kết đơn")
    void markDepleted_inUse_becomesDepleted() {
        FamilyMedicationBatch batch = createBatch(1L, FamilyMedicationBatchStatus.IN_USE);
        when(batchRepo.findById(1L)).thenReturn(Optional.of(batch));
        FamilyMedicationPrescription link = new FamilyMedicationPrescription(1L, 101L, Instant.now());
        when(batchPrescriptionRepo.findByBatchIdAndBoundToIsNull(1L)).thenReturn(List.of(link));

        familyMedicationService.markDepleted(1L, 7L);

        assertThat(batch.getStatus()).isEqualTo(FamilyMedicationBatchStatus.DEPLETED);
        assertThat(batch.getClosedById()).isEqualTo(7L);
        assertThat(link.getBoundTo()).isNotNull();
    }

    @Test
    @DisplayName("FR-044 (Q-393): Đơn còn lô Được sử dụng chưa hết hạn thì xác nhận liều được; hết lô thì không")
    void hasUsableBatch_onlyInUseUnexpiredBound() {
        FamilyMedicationBatch inUse = createBatch(1L, FamilyMedicationBatchStatus.IN_USE);
        FamilyMedicationBatch expired = createBatch(2L, FamilyMedicationBatchStatus.IN_USE);
        setField(expired, "expiryDate", LocalDate.now().minusDays(1));
        when(batchPrescriptionRepo.findByPrescriptionIdAndBoundToIsNull(101L))
                .thenReturn(List.of(
                        new FamilyMedicationPrescription(1L, 101L, Instant.now()),
                        new FamilyMedicationPrescription(2L, 101L, Instant.now())));
        when(batchRepo.findByResidentIdAndStatus(100L, FamilyMedicationBatchStatus.IN_USE))
                .thenReturn(List.of(inUse, expired));

        assertThat(familyMedicationService.hasUsableBatch(100L, 101L)).isTrue();

        when(batchRepo.findByResidentIdAndStatus(100L, FamilyMedicationBatchStatus.IN_USE))
                .thenReturn(List.of(expired));
        assertThat(familyMedicationService.hasUsableBatch(100L, 101L)).isFalse();
    }

    @Test
    @DisplayName("M07-10: Thuốc gia đình gửi khác hàm lượng với đơn bị chặn chuyển Được sử dụng")
    void M07_10_confirmUse_concentrationMismatch_blockedWithHoldOnlyGuidance() {
        FamilyMedicationBatch batch = createBatch(10L, FamilyMedicationBatchStatus.PENDING_RECONCILIATION);
        setField(batch, "medicationId", 50L);
        setField(batch, "customConcentration", "250mg");
        when(batchRepo.findById(10L)).thenReturn(Optional.of(batch));
        var med = new com.eldercare.backend.medication.internal.catalog.domain.Medication(
                "Paracetamol", "500mg", "Viên", "Uống", "viên", 30, 30, false, java.util.Set.of(1L));
        setField(med, "id", 50L);
        when(medicationRepo.findById(50L)).thenReturn(Optional.of(med));

        ConfirmBatchUseBody body = new ConfirmBatchUseBody();
        body.setPackagingRecognizable(true);
        body.setPrescriptionIds(List.of(101L));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> familyMedicationService.confirmUse(10L, body, 7L))
                .isInstanceOf(com.eldercare.backend.common.error.BusinessException.class)
                .hasMessageContaining("khác hàm lượng");
    }

    @Test
    void BR_M07_30_receiveBatch_notifiesDoctorsForReconciliation() {
        when(batchRepo.save(any(FamilyMedicationBatch.class))).thenAnswer(inv -> {
            FamilyMedicationBatch b = inv.getArgument(0);
            setField(b, "id", 55L);
            return b;
        });
        ReceiveBatchBody body = new ReceiveBatchBody();
        body.setCustomName("Thuốc bổ");
        body.setCustomConcentration("20mg");
        body.setInitialQuantity(new BigDecimal("30"));
        body.setUnit("viên");
        body.setExpiryDate(LocalDate.now().plusMonths(3));
        body.setPackagingCondition("Nguyên vẹn");
        body.setHasPrescription(true);
        body.setDelivererType("FAMILY_MEMBER");
        body.setDelivererName("Con trai");
        body.setLabelOk(true);
        body.setExpiryOk(true);
        body.setPackagingOk(true);
        body.setNameOk(true);

        familyMedicationService.receiveBatch(100L, body, 7L);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(captor.capture());
        assertThat(captor.getValue()).isInstanceOf(FamilyMedicationBatchReceived.class);
        FamilyMedicationBatchReceived notice = (FamilyMedicationBatchReceived) captor.getValue();
        assertThat(notice.batchId()).isEqualTo(55L);
        assertThat(notice.residentId()).isEqualTo(100L);
        assertThat(notice.hasPrescription()).isTrue();
    }

    /** Q-553 (D chốt 2026-12-18): lô có mục kiểm tra Không đạt thì báo người liên hệ chính, người đại diện. */
    @Test
    void Q553_receiveBatch_failedIntakeCheck_notifiesFamily() {
        when(batchRepo.save(any(FamilyMedicationBatch.class))).thenAnswer(inv -> {
            FamilyMedicationBatch b = inv.getArgument(0);
            setField(b, "id", 56L);
            return b;
        });
        ReceiveBatchBody body = new ReceiveBatchBody();
        body.setCustomName("Thuốc bổ");
        body.setInitialQuantity(new BigDecimal("30"));
        body.setUnit("viên");
        body.setExpiryDate(LocalDate.now().plusMonths(3));
        body.setPackagingCondition("Rách vỏ");
        body.setDelivererType("FAMILY_MEMBER");
        body.setDelivererName("Con trai");
        body.setLabelOk(true);
        body.setExpiryOk(true);
        body.setPackagingOk(false);
        body.setNameOk(true);

        familyMedicationService.receiveBatch(100L, body, 7L);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(events, atLeastOnce()).publishEvent(captor.capture());
        assertThat(captor.getAllValues())
                .filteredOn(FamilyMedicationIntakeFailed.class::isInstance)
                .singleElement()
                .satisfies(e -> {
                    var failed = (FamilyMedicationIntakeFailed) e;
                    assertThat(failed.batchId()).isEqualTo(56L);
                    assertThat(failed.notificationRequests().getFirst().recipientGroups())
                            .contains(new RecipientGroup.PrimaryContact(100L), new RecipientGroup.Representative(100L));
                });
    }

    @Test
    void M07_11_4_controllerPermissions_doctorDecidesClinicalUse_doctorReceivesNurseHandlesDisposal() {
        FamilyMedicationService service = mock(FamilyMedicationService.class);
        CurrentUser user = mock(CurrentUser.class);
        PermissionApi permissionApi = mock(PermissionApi.class);
        FamilyMedicationController controller = new FamilyMedicationController(
                service,
                user,
                permissionApi,
                mock(com.eldercare.backend.medication.internal.governance.service.MedicationAccess.class),
                mock(com.eldercare.backend.medication.internal.family.service.LeftoverMedications.class),
                mock(com.eldercare.backend.resident.api.ResidentApi.class),
                mock(com.eldercare.backend.administration.account.api.spi.FamilyRelationshipApi.class));
        when(user.accountId()).thenReturn(9L);
        // Lệnh trên lô đọc người cao tuổi của lô để kiểm phạm vi
        var ofBatch = mock(com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchResponse.class);
        when(service.getBatch(1L)).thenReturn(ofBatch);
        when(permissionApi.permissions(user))
                .thenReturn(Set.of(
                        new PermissionKey(Function.MEDICATION_RECONCILIATION, Operation.CREATE),
                        new PermissionKey(Function.MEDICATION_RECONCILIATION, Operation.UPDATE),
                        new PermissionKey(Function.MEDICATION_RECONCILIATION, Operation.CONFIRM)));

        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        var confirmReq = new FamilyMedicationRequests.ConfirmUseRequest(List.of(101L), null, true, null);
        controller.confirmUse(1L, null, confirmReq);
        controller.holdOnly(1L, null, new ReasonRequest("Chờ xem lại"));
        controller.stopUse(1L, null, new ReasonRequest("Đổi phác đồ"));
        verify(service).confirmUse(eq(1L), any(), eq(9L));
        verify(service).holdOnly(1L, "Chờ xem lại", 9L);
        verify(service).stopUse(1L, "Đổi phác đồ", 9L);

        var receiveReq = new FamilyMedicationRequests.ReceiveFamilyMedicationRequest(
                null,
                "Thuốc bổ",
                null,
                "20mg",
                BigDecimal.TEN,
                "viên",
                LocalDate.now().plusMonths(1),
                "Nguyên vẹn",
                true,
                null,
                new DoseRequests.ExternalPersonRequest(DoseRequests.PersonType.FAMILY_MEMBER, null, "Con", "Con"),
                null,
                Instant.now(),
                null);
        // Q-530: chỉ Bác sĩ tiếp nhận lô; Hoàn trả, Ghi dùng hết vẫn của Điều dưỡng
        controller.receiveBatch(100L, null, receiveReq);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> controller.markDepleted(1L, null))
                .isInstanceOf(PermissionDeniedException.class);

        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> controller.receiveBatch(100L, null, receiveReq))
                .isInstanceOf(PermissionDeniedException.class);
        controller.confirmUse(1L, null, confirmReq);
        controller.markDepleted(1L, null);
        verify(service).receiveBatch(eq(100L), any(), eq(9L));
        verify(service).markDepleted(1L, 9L);
    }
}
