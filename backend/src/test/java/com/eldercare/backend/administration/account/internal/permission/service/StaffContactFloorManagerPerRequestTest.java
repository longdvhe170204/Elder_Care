package com.eldercare.backend.administration.account.internal.permission.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.ScopeApi;
import com.eldercare.backend.administration.account.api.dto.InfoGroup;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.dto.Visibility;
import com.eldercare.backend.administration.account.api.spi.*;
import com.eldercare.backend.administration.shared.api.CatalogApi;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * FR-052: Trưởng tầng xem liên hệ của nhân viên có ca trên tầng mình quản lý. Trong một yêu cầu đọc (GET), Trưởng tầng
 * hiện tại của mỗi tầng chỉ tra một lần (đo 2026-12-02: {@code GET /staff} 127 lần tra, mỗi lần một transaction, cho 35
 * nhân viên); yêu cầu kế tiếp tra lại (FR-033).
 */
class StaffContactFloorManagerPerRequestTest {
    private final AssignmentApi assignments = mock(AssignmentApi.class);
    private final DutyApi duties = mock(DutyApi.class);
    private final FieldVisibilityService service;
    private final CurrentUser manager = mock(CurrentUser.class);

    @SuppressWarnings("unchecked")
    StaffContactFloorManagerPerRequestTest() {
        ObjectProvider<AssignmentApi> assignmentProvider = mock(ObjectProvider.class);
        when(assignmentProvider.getIfAvailable()).thenReturn(assignments);
        ObjectProvider<DutyApi> dutyProvider = mock(ObjectProvider.class);
        when(dutyProvider.getIfAvailable()).thenReturn(duties);
        var time = new BusinessTime(Clock.systemUTC());
        service = new FieldVisibilityService(
                mock(CatalogApi.class),
                mock(RoleCatalog.class),
                mock(ScopeApi.class),
                mock(ObjectProvider.class),
                time,
                assignmentProvider,
                dutyProvider,
                mock(ObjectProvider.class),
                mock(FamilyRights.class));
        when(manager.roles()).thenReturn(Set.of(Role.FLOOR_MANAGER));
        when(manager.staffId()).thenReturn(Optional.of(99L));
        Instant shift = time.startOfDay(time.today());
        when(assignments.history(anyLong(), any(), any()))
                .thenReturn(List.of(new AssignmentView(
                        AssignmentKind.SHIFT_MEMBER, 10L, null, null, 5L, shift, shift.plusSeconds(3600))));
        when(duties.assignedFloorManager(eq(10L), any())).thenReturn(Optional.of(99L));
    }

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    private static void inRequest(String method) {
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest(method, "/api/v1/staff")));
    }

    private Visibility contactOf(long staff) {
        return service.canView(
                manager, InfoGroup.STAFF_CONTACT, new Target("M09.STAFF", Long.toString(staff), null, null));
    }

    @Test
    void FR_052_floorManagerLookedUpOncePerReadRequest() {
        inRequest("GET");
        assertThat(contactOf(1)).isEqualTo(Visibility.FULL);
        assertThat(contactOf(2)).isEqualTo(Visibility.FULL);
        verify(duties, times(1)).assignedFloorManager(eq(10L), any());

        inRequest("GET");
        contactOf(1);
        verify(duties, times(2)).assignedFloorManager(eq(10L), any());

        inRequest("POST");
        contactOf(1);
        contactOf(2);
        verify(duties, times(4)).assignedFloorManager(eq(10L), any());
    }
}
