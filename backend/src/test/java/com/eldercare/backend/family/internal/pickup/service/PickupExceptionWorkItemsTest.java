package com.eldercare.backend.family.internal.pickup.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.family.internal.pickup.domain.PickupException;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** Kiểm thử 2026-12-15 (BF-12): ngoại lệ đón chờ duyệt chỉ có thông báo, "Việc của tôi" của Quản lý viện trống. */
class PickupExceptionWorkItemsTest {

    @SuppressWarnings("unchecked")
    private static ObjectProvider<CurrentUser> provider(CurrentUser user) {
        ObjectProvider<CurrentUser> p = mock(ObjectProvider.class);
        when(p.getObject()).thenReturn(user);
        return p;
    }

    private static ResidentApi residents() {
        var residents = mock(ResidentApi.class);
        when(residents.identity(9105L))
                .thenReturn(new IdentityView(9105L, "NCT-2026-009105", "Vũ Văn Hải", Optional.empty()));
        return residents;
    }

    @Test
    @SuppressWarnings("unchecked")
    void BF12_approverSeesPendingException_staffWithoutApproveDoesNot() {
        SimpleRecord<PickupException> row = mock(SimpleRecord.class);
        when(row.id()).thenReturn(75L);
        when(row.residentId()).thenReturn(9105L);
        when(row.createdAt()).thenReturn(Instant.parse("2026-12-15T08:00:00Z"));
        var pickups = mock(PickupService.class);
        when(pickups.listExceptions(null, PickupException.Status.PENDING_CONFIRMATION))
                .thenReturn(List.of(row));
        var permissions = mock(PermissionApi.class);
        CurrentUser manager = FakePermissions.user(1, Role.NURSING_HOME_MANAGER);
        CurrentUser office = FakePermissions.user(2, Role.OFFICE_STAFF);
        var view = new PermissionKey(Function.PICKUP, Operation.VIEW);
        when(permissions.permissions(manager))
                .thenReturn(Set.of(view, new PermissionKey(Function.PICKUP, Operation.APPROVE)));
        when(permissions.permissions(office)).thenReturn(Set.of(view));
        when(permissions.hasPermission(any(), any(), any()))
                .thenReturn(new PermissionResult(true, Optional.empty(), Optional.empty(), Optional.empty()));

        assertThat(new PickupExceptionWorkItems(pickups, residents(), permissions, provider(manager)).items())
                .singleElement()
                .satisfies(i -> {
                    assertThat(i.subject().id()).isEqualTo(75);
                    assertThat(i.residentId()).isEqualTo(9105);
                    assertThat(i.title()).isEqualTo("Vũ Văn Hải · NCT-2026-009105");
                    assertThat(i.steps()).containsExactly(WorkStep.DECIDE_PICKUP_EXCEPTION);
                });
        assertThat(new PickupExceptionWorkItems(pickups, residents(), permissions, provider(office)).items())
                .isEmpty();
    }
}
