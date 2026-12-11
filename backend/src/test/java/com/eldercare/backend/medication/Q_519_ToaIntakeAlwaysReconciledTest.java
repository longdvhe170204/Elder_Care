package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationPrescription;
import com.eldercare.backend.medication.internal.family.domain.ReceiveBatchBody;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationBatchRepository;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationPrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberType;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.service.PrescribingAuthority;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionService;
import com.eldercare.backend.medication.internal.reconciliation.domain.MedicationReconciliation;
import com.eldercare.backend.medication.internal.reconciliation.persistence.MedicationReconciliationRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ReconciliationItemRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ResidentMedicationLock;
import com.eldercare.backend.medication.internal.reconciliation.service.MedicationReconciliationService;
import com.eldercare.backend.medication.internal.reconciliation.service.ReconciliationDeadlines;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Q-519 (2026-12-10, thay ngoại lệ Q-517): thuốc theo toa chưa có đơn luôn vào phiếu đối chiếu gửi Bác sĩ, kể cả khi người
 * cao tuổi chưa có đơn nào hoặc chỉ có đơn cùng toa; hồ sơ Đang tiếp nhận thì phiếu "Mới tiếp nhận" (Q-518).
 */
class Q_519_ToaIntakeAlwaysReconciledTest {

    private static final Instant NOW = Instant.parse("2026-12-09T03:00:00Z");
    private static final LocalDate TOA_DATE = LocalDate.of(2026, 12, 8);

    private final MedicationReconciliationRepository reconRepo = mock(MedicationReconciliationRepository.class);
    private final ReconciliationItemRepository itemRepo = mock(ReconciliationItemRepository.class);
    private final PrescriptionRepository rxRepo = mock(PrescriptionRepository.class);
    private final PrescriptionService prescriptionService = mock(PrescriptionService.class);
    private final ResidentApi residents = mock(ResidentApi.class);
    private final ReconciliationDeadlines deadlines = mock(ReconciliationDeadlines.class);
    private final FamilyMedicationBatchRepository batchRepo = mock(FamilyMedicationBatchRepository.class);
    private final FamilyMedicationPrescriptionRepository links = mock(FamilyMedicationPrescriptionRepository.class);
    private final FamilyMedicationBatch batch = mock(FamilyMedicationBatch.class);
    private final MedicationReconciliationService svc = new MedicationReconciliationService(
            reconRepo,
            itemRepo,
            rxRepo,
            mock(MedicationDoseRepository.class),
            prescriptionService,
            mock(ResidentMedicationLock.class),
            new ObjectMapper().findAndRegisterModules(),
            new BusinessTime(Clock.fixed(NOW, ZoneOffset.UTC)),
            deadlines,
            mock(PrescribingAuthority.class),
            residents,
            batchRepo,
            links,
            mock(MedicationRepository.class));

    private ReceiveBatchBody.ReconciliationOrderBody order() {
        when(batch.getId()).thenReturn(60L);
        when(batch.getMedicationId()).thenReturn(20L);
        when(batch.getUnit()).thenReturn("viên");
        when(batch.getCustomName()).thenReturn("Amlodipin");
        var order = new ReceiveBatchBody.ReconciliationOrderBody();
        order.setFacilityName("BV Bạch Mai");
        order.setPrescriberName("BS An");
        order.setPrescribedAt(TOA_DATE);
        var np = new CreatePrescriptionBody();
        np.setDosage(java.math.BigDecimal.ONE);
        np.setPrescriptionType("PERIODIC");
        order.setNewPrescription(np);
        return order;
    }

    private static Prescription external(String facility, PrescriptionStatus status) {
        Prescription p = mock(Prescription.class);
        when(p.getStatus()).thenReturn(status);
        when(p.getPrescriberType()).thenReturn(PrescriberType.EXTERNAL);
        when(p.getFacilityName()).thenReturn(facility);
        when(p.getPrescriberName()).thenReturn("BS An");
        when(p.getPrescribedAt()).thenReturn(TOA_DATE);
        return p;
    }

    private MedicationReconciliation[] ticketSaves() {
        MedicationReconciliation[] saved = {null};
        when(reconRepo.save(any())).thenAnswer(inv -> {
            saved[0] = inv.getArgument(0);
            return saved[0];
        });
        when(reconRepo.findById(any())).thenAnswer(inv -> Optional.ofNullable(saved[0]));
        when(itemRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(deadlines.currentDeadline(9L)).thenReturn(Optional.empty());
        return saved;
    }

    @Test
    void Q_519_chuaCoDonNao_thuocTheoToaVaoPhieuDoiChieuToaMoi_khongLapDonNgay() {
        var order = order();
        when(reconRepo.findOpenOrPendingByResidentId(9L)).thenReturn(Optional.empty());
        when(rxRepo.findByResidentIdAndStatusIn(eq(9L), any())).thenReturn(List.of());
        MedicationReconciliation[] saved = ticketSaves();

        svc.attachReceivedBatchToReconciliation(9L, batch, order, 5L);

        assertThat(saved[0].getReason())
                .isEqualTo(
                        com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationReason
                                .NEW_PRESCRIPTION);
        verify(batch, never()).markInUse(any(), any());
        verify(links, never()).save(any(FamilyMedicationPrescription.class));
        verify(itemRepo, org.mockito.Mockito.atLeastOnce()).save(any());
    }

    @Test
    void Q_519_conDonCungToa_thuocMoiVanVaoPhieu() {
        var order = order();
        when(reconRepo.findOpenOrPendingByResidentId(9L)).thenReturn(Optional.empty());
        Prescription sameToa = external("BV Bạch Mai", PrescriptionStatus.ACTIVE);
        when(sameToa.getId()).thenReturn(33L);
        when(sameToa.getMedicationId()).thenReturn(21L);
        when(rxRepo.findByResidentIdAndStatusIn(eq(9L), any())).thenReturn(List.of(sameToa));
        MedicationReconciliation[] saved = ticketSaves();

        svc.attachReceivedBatchToReconciliation(9L, batch, order, 5L);

        assertThat(saved[0]).isNotNull();
        verify(batch, never()).markInUse(any(), any());
    }

    @Test
    void Q_518_hoSoDangTiepNhan_thuocTheoToaVaoPhieuMoiTiepNhan_khongLapDonNgay() {
        var order = order();
        order.setReason("PROFESSIONAL_REQUEST");
        when(reconRepo.findOpenOrPendingByResidentId(9L)).thenReturn(Optional.empty());
        when(rxRepo.findByResidentIdAndStatusIn(eq(9L), any())).thenReturn(List.of());
        when(residents.status(9L)).thenReturn(ResidentStatus.ADMISSION_IN_PROGRESS);
        MedicationReconciliation[] saved = {null};
        when(reconRepo.save(any())).thenAnswer(inv -> {
            saved[0] = inv.getArgument(0);
            return saved[0];
        });
        when(reconRepo.findById(any())).thenAnswer(inv -> Optional.ofNullable(saved[0]));
        when(itemRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(deadlines.currentDeadline(9L)).thenReturn(Optional.empty());

        svc.attachReceivedBatchToReconciliation(9L, batch, order, 5L);
        assertThat(saved[0].getReason())
                .isEqualTo(
                        com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationReason.ADMISSION);
    }

    @Test
    void Q_519_conDonCuaToaKhac_vaoPhieuDoiChieuNhuTruoc() throws Exception {
        var order = order();
        when(reconRepo.findOpenOrPendingByResidentId(9L)).thenReturn(Optional.empty());
        Prescription other = external("BV Khác", PrescriptionStatus.ACTIVE);
        when(other.getId()).thenReturn(40L);
        when(other.getMedicationId()).thenReturn(21L);
        when(rxRepo.findByResidentIdAndStatusIn(eq(9L), any())).thenReturn(List.of(other));
        when(reconRepo.save(any())).thenAnswer(inv -> {
            MedicationReconciliation t = inv.getArgument(0);
            if (t.getId() == null) {
                Field f = MedicationReconciliation.class.getDeclaredField("id");
                f.setAccessible(true);
                f.set(t, 31L);
            }
            return t;
        });
        when(reconRepo.findById(any())).thenReturn(Optional.empty());
        when(itemRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(deadlines.currentDeadline(9L)).thenReturn(Optional.empty());

        svc.attachReceivedBatchToReconciliation(9L, batch, order, 5L);
        verify(reconRepo, org.mockito.Mockito.atLeastOnce()).save(any());
    }

    @Test
    void Q_519_dangCoPhieuMo_vaoPhieuNhuTruoc() {
        var order = order();
        when(reconRepo.findOpenOrPendingByResidentId(9L)).thenReturn(Optional.of(mock(MedicationReconciliation.class)));
        when(rxRepo.findByResidentIdAndStatusIn(eq(9L), any())).thenReturn(List.of());
        when(reconRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(reconRepo.findById(any())).thenReturn(Optional.empty());
        when(itemRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        svc.attachReceivedBatchToReconciliation(9L, batch, order, 5L);
    }
}
