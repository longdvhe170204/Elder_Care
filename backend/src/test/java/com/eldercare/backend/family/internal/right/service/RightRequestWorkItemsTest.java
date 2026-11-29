package com.eldercare.backend.family.internal.right.service;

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
import com.eldercare.backend.family.internal.right.domain.RightChangeRequest;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** 000 FR-075b (BF-12 bước 5): yêu cầu đổi quyền Chờ xác nhận vào việc của người có quyền duyệt. */
class RightRequestWorkItemsTest {

    @Test
    @SuppressWarnings("unchecked")
    void FR_075b_approverSeesPendingRequest_othersNothing() {
        SimpleRecord<RightChangeRequest> r = mock(SimpleRecord.class);
        when(r.id()).thenReturn(5L);
        when(r.residentId()).thenReturn(9109L);
        when(r.createdAt()).thenReturn(Instant.parse("2026-11-27T03:00:00Z"));
        var requests = mock(RightChangeRequestService.class);
        when(requests.list(null, RightChangeRequest.Status.PENDING_CONFIRMATION))
                .thenReturn(List.of(r));
        var residents = mock(ResidentApi.class);
        when(residents.identity(9109L))
                .thenReturn(new IdentityView(9109L, "NCT-2026-009109", "Đặng Văn Long", Optional.empty()));
        var permissions = mock(PermissionApi.class);
        CurrentUser manager = FakePermissions.user(1, Role.NURSING_HOME_MANAGER);
        CurrentUser office = FakePermissions.user(2, Role.OFFICE_STAFF);
        var view = new PermissionKey(Function.FAMILY_MEMBER_PERMISSION, Operation.VIEW);
        var approve = new PermissionKey(Function.FAMILY_MEMBER_PERMISSION, Operation.APPROVE);
        when(permissions.permissions(manager)).thenReturn(Set.of(view, approve));
        when(permissions.permissions(office)).thenReturn(Set.of(view));
        when(permissions.hasPermission(any(), any(), any()))
                .thenReturn(new PermissionResult(true, Optional.empty(), Optional.empty(), Optional.empty()));
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);

        when(provider.getObject()).thenReturn(manager);
        assertThat(new RightRequestWorkItems(requests, residents, permissions, provider).items())
                .singleElement()
                .satisfies(i -> assertThat(i.steps()).containsExactly(WorkStep.CONFIRM_FAMILY_REQUEST));

        when(provider.getObject()).thenReturn(office);
        assertThat(new RightRequestWorkItems(requests, residents, permissions, provider).items())
                .isEmpty();
    }
}
