package com.eldercare.backend.medication.internal.reconciliation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.medication.internal.reconciliation.domain.MedicationReconciliation;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationStatus;
import com.eldercare.backend.medication.internal.reconciliation.persistence.MedicationReconciliationRepository;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Q-507 (000 FR-075b, BF-07): phiếu đối chiếu Chờ xác nhận là việc của Bác sĩ xem được người cao tuổi đó; phiếu bị trả lại
 * về Mở là việc của người đã gửi.
 */
class Q_507_ReconciliationWorkItemsTest {

    private static final Instant SUBMITTED = Instant.parse("2026-12-08T14:47:00Z");
    private static final long NURSE = 17L;

    private static MedicationReconciliation ticket(long id, ReconciliationStatus status, String returnReason) {
        MedicationReconciliation t = mock(MedicationReconciliation.class);
        when(t.getId()).thenReturn(id);
        when(t.getResidentId()).thenReturn(9107L);
        when(t.getStatus()).thenReturn(status);
        when(t.getSubmittedById()).thenReturn(NURSE);
        when(t.getSubmittedAt()).thenReturn(SUBMITTED);
        when(t.getReturnReason()).thenReturn(returnReason);
        return t;
    }

    @SuppressWarnings("unchecked")
    private static List<WorkItem> itemsFor(CurrentUser user, boolean canView, MedicationReconciliation... tickets) {
        MedicationReconciliationRepository repo = mock(MedicationReconciliationRepository.class);
        when(repo.findByStatusIn(anyCollection())).thenReturn(List.of(tickets));
        PermissionApi permissions = mock(PermissionApi.class);
        when(permissions.hasPermission(any(), any(), any()))
                .thenReturn(new PermissionResult(canView, Optional.empty(), Optional.empty(), Optional.empty()));
        ResidentApi residents = mock(ResidentApi.class);
        when(residents.identity(9107L))
                .thenReturn(new IdentityView(9107L, "NCT-2026-009107", "Bùi Văn Long", Optional.empty()));
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(user);
        return new ReconciliationWorkItems(repo, permissions, residents, provider).items();
    }

    @Test
    void Q507_pendingTicketIsDoctorsWork_openingTheTicket() {
        List<WorkItem> items = itemsFor(
                FakePermissions.user(4, Role.DOCTOR),
                true,
                ticket(14, ReconciliationStatus.PENDING_CONFIRMATION, null));

        assertThat(items)
                .containsExactly(new WorkItem(
                        WorkFlow.MEDICATION_RECONCILIATION,
                        new WorkSubject(WorkSubjectType.MEDICATION_RECONCILIATION, 14),
                        9107L,
                        "Bùi Văn Long · NCT-2026-009107",
                        List.of(WorkStep.CONFIRM_RECONCILIATION),
                        SUBMITTED));
    }

    @Test
    void Q507_doctorOutsideScopeAndNurseDoNotGetPendingTicket() {
        var pending = ticket(14, ReconciliationStatus.PENDING_CONFIRMATION, null);
        assertThat(itemsFor(FakePermissions.user(4, Role.DOCTOR), false, pending))
                .isEmpty();
        assertThat(itemsFor(FakePermissions.user(NURSE, Role.NURSING_STAFF), true, pending))
                .isEmpty();
    }

    @Test
    void Q507_returnedTicketIsWorkOfWhoSubmittedIt() {
        var returned = ticket(14, ReconciliationStatus.OPEN, "Thiếu liều cuối ở bệnh viện");

        assertThat(itemsFor(FakePermissions.user(NURSE, Role.NURSING_STAFF), true, returned))
                .singleElement()
                .satisfies(i -> assertThat(i.steps()).containsExactly(WorkStep.REVISE_RECONCILIATION));
        assertThat(itemsFor(FakePermissions.user(20, Role.NURSING_STAFF), true, returned))
                .isEmpty();
        // Phiếu Mở chưa từng bị trả lại không phải việc của ai trong danh sách này
        assertThat(itemsFor(
                        FakePermissions.user(NURSE, Role.NURSING_STAFF),
                        true,
                        ticket(15, ReconciliationStatus.OPEN, null)))
                .isEmpty();
    }
}
