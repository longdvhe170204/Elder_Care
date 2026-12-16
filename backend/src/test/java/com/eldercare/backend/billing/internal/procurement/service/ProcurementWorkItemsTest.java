package com.eldercare.backend.billing.internal.procurement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementRequestRow;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** 000 FR-075b (BF-18): bước của yêu cầu mua sắm theo đúng {@code allowedCommands} của người xem. */
class ProcurementWorkItemsTest {

    @SuppressWarnings("unchecked")
    private static ObjectProvider<CurrentUser> provider(CurrentUser user) {
        ObjectProvider<CurrentUser> p = mock(ObjectProvider.class);
        when(p.getObject()).thenReturn(user);
        return p;
    }

    private static ProcurementRequestRow row(long id) {
        var row = mock(ProcurementRequestRow.class);
        when(row.id()).thenReturn(id);
        when(row.createdAt()).thenReturn(Instant.parse("2026-11-20T02:00:00Z"));
        return row;
    }

    @Test
    void FR_075b_reconcileAndRecordPurchase_mappedFromCommands() {
        CurrentUser user = FakePermissions.user(9, Role.ACCOUNTANT);
        var permissions = mock(PermissionApi.class);
        when(permissions.permissions(user))
                .thenReturn(Set.of(new PermissionKey(Function.PURCHASE_REQUEST, Operation.VIEW)));
        var requests = mock(ProcurementRequestService.class);
        var a = row(1);
        var b = row(2);
        when(requests.list(null, null)).thenReturn(List.of(a, b));
        when(requests.allowedCommands(a)).thenReturn(List.of("confirm-match", "return-for-reconciliation"));
        when(requests.allowedCommands(b)).thenReturn(List.of("withdraw"));

        var items = new ProcurementWorkItems(requests, permissions, provider(user)).items();

        assertThat(items).singleElement().satisfies(i -> {
            assertThat(i.flow()).isEqualTo(WorkFlow.PROCUREMENT);
            assertThat(i.subject().id()).isEqualTo(1);
            assertThat(i.steps()).containsExactly(WorkStep.RECONCILE_PURCHASE);
        });
    }

    @Test
    void Q543_assetNotYetMatchingIsStillAReconcileTaskForTheAccountant() {
        CurrentUser user = FakePermissions.user(9, Role.ACCOUNTANT);
        var permissions = mock(PermissionApi.class);
        when(permissions.permissions(user))
                .thenReturn(Set.of(new PermissionKey(Function.PURCHASE_REQUEST, Operation.VIEW)));
        var requests = mock(ProcurementRequestService.class);
        var asset = row(12);
        when(requests.list(null, null)).thenReturn(List.of(asset));
        when(requests.allowedCommands(asset)).thenReturn(List.of("return-for-reconciliation"));

        assertThat(new ProcurementWorkItems(requests, permissions, provider(user)).items())
                .singleElement()
                .satisfies(i -> assertThat(i.steps()).containsExactly(WorkStep.RECONCILE_PURCHASE));
    }

    @Test
    void Q543_awaitingSettlementIsATaskForTheAccountant() {
        CurrentUser user = FakePermissions.user(9, Role.ACCOUNTANT);
        var permissions = mock(PermissionApi.class);
        when(permissions.permissions(user))
                .thenReturn(Set.of(new PermissionKey(Function.PURCHASE_REQUEST, Operation.VIEW)));
        var requests = mock(ProcurementRequestService.class);
        var waiting = row(13);
        when(requests.list(null, null)).thenReturn(List.of(waiting));
        when(requests.allowedCommands(waiting)).thenReturn(List.of("confirm-settlement"));

        assertThat(new ProcurementWorkItems(requests, permissions, provider(user)).items())
                .singleElement()
                .satisfies(i -> assertThat(i.steps()).containsExactly(WorkStep.RECONCILE_PURCHASE));
    }

    @Test
    void FR_075b_withoutViewPermission_noItems_listNotCalled() {
        CurrentUser user = FakePermissions.user(9, Role.CAREGIVER);
        var permissions = mock(PermissionApi.class);
        when(permissions.permissions(user)).thenReturn(Set.of());
        var requests = mock(ProcurementRequestService.class);

        assertThat(new ProcurementWorkItems(requests, permissions, provider(user)).items())
                .isEmpty();
        verify(requests, never()).list(any(), any());
    }
}
