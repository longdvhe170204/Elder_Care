package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.governance.service.ActorNames;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.service.PrescribingAuthority;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionService;
import com.eldercare.backend.medication.internal.reconciliation.domain.MedicationReconciliation;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationReason;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationResponse;
import com.eldercare.backend.medication.internal.reconciliation.persistence.MedicationReconciliationRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ReconciliationItemRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ResidentMedicationLock;
import com.eldercare.backend.medication.internal.reconciliation.service.MedicationReconciliationService;
import com.eldercare.backend.medication.internal.reconciliation.service.ReconciliationDeadlines;
import com.eldercare.backend.resident.api.ResidentApi;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Phiếu đối chiếu trả tên người lập, gửi, xác nhận: web không tra được nhân viên ngoài phạm vi của người xem (Bác sĩ xem
 * phiếu Điều dưỡng gửi hiện "tài khoản mã 17").
 */
class ReconciliationActorNamesTest {

    private static final Instant NOW = Instant.parse("2026-12-08T15:00:00Z");

    @Test
    void ticketResponseCarriesActorFullNames() throws Exception {
        MedicationReconciliationRepository repo = mock(MedicationReconciliationRepository.class);
        ReconciliationItemRepository items = mock(ReconciliationItemRepository.class);
        MedicationReconciliation ticket =
                new MedicationReconciliation(9107L, ReconciliationReason.HOSPITAL_RETURN, null, null, 17L, NOW, NOW);
        Field id = MedicationReconciliation.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(ticket, 17L);
        ticket.submit(17L, NOW);
        ticket.confirm(4L, NOW);
        when(repo.findById(17L)).thenReturn(Optional.of(ticket));
        when(items.findByReconciliationIdOrderByItemOrderAsc(17L)).thenReturn(List.of());
        ActorNames names = mock(ActorNames.class);
        when(names.of(17L)).thenReturn("Ngô Thị Hà");
        when(names.of(4L)).thenReturn("Phạm Đức Bình");

        MedicationReconciliationService service = new MedicationReconciliationService(
                repo,
                items,
                mock(PrescriptionRepository.class),
                mock(MedicationDoseRepository.class),
                mock(PrescriptionService.class),
                mock(ResidentMedicationLock.class),
                null,
                new BusinessTime(Clock.fixed(NOW, ZoneOffset.UTC)),
                mock(ReconciliationDeadlines.class),
                mock(PrescribingAuthority.class),
                mock(ResidentApi.class));
        service.setActorNames(names);

        ReconciliationResponse res = service.get(17L);

        assertThat(res.getCreatedByName()).isEqualTo("Ngô Thị Hà");
        assertThat(res.getSubmittedByName()).isEqualTo("Ngô Thị Hà");
        assertThat(res.getConfirmedByName()).isEqualTo("Phạm Đức Bình");
    }
}
