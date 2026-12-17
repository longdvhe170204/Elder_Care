package com.eldercare.backend.incident.internal.incident.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.incident.internal.incident.domain.IncidentDetails;
import com.eldercare.backend.incident.internal.incident.domain.IncidentView;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** Kiểm thử 2026-12-15 (BF-06): sự cố chưa ai tiếp nhận đã báo tới Trưởng tầng, Quản lý viện mà "Việc của tôi" trống. */
class IncidentWorkItemsTest {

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

    private static IncidentDetails row(long id, IncidentLevel level, int escalation, String... commands) {
        var incident = mock(IncidentView.class);
        when(incident.id()).thenReturn(id);
        when(incident.residentId()).thenReturn(9105L);
        when(incident.level()).thenReturn(level);
        when(incident.escalationLevel()).thenReturn(escalation);
        when(incident.discoveredAt()).thenReturn(Instant.parse("2026-12-15T09:00:00Z"));
        return new IncidentDetails(incident, null, List.of(), List.of(), List.of(), List.of(), Set.of(commands));
    }

    private static List<Long> ids(CurrentUser user, WorkStep step, IncidentDetails... rows) {
        var incidents = mock(IncidentQueryService.class);
        when(incidents.listNotReceived(user)).thenReturn(List.of(rows));
        var permissions = mock(PermissionApi.class);
        when(permissions.permissions(user))
                .thenReturn(Set.of(new PermissionKey(Function.INCIDENT_EMERGENCY, Operation.VIEW)));
        var items = new IncidentWorkItems(incidents, residents(), permissions, provider(user)).items();
        assertThat(items).allSatisfy(i -> assertThat(i.steps()).containsExactly(step));
        return items.stream().map(i -> i.subject().id()).toList();
    }

    @Test
    void BF06_floorManagerReceives_criticalOrEscalatedToLevel1() {
        assertThat(ids(
                        FakePermissions.user(1, Role.FLOOR_MANAGER),
                        WorkStep.RECEIVE_INCIDENT,
                        row(1, IncidentLevel.CRITICAL, 0, "receive", "assign-handler"),
                        row(2, IncidentLevel.MEDIUM, 1, "receive", "assign-handler"),
                        row(3, IncidentLevel.MEDIUM, 0, "receive", "assign-handler")))
                .containsExactly(1L, 2L);
    }

    @Test
    void BF06_managerAssigns_criticalOrEscalatedToLevel2() {
        assertThat(ids(
                        FakePermissions.user(1, Role.NURSING_HOME_MANAGER),
                        WorkStep.ASSIGN_INCIDENT,
                        row(1, IncidentLevel.CRITICAL, 0, "assign-handler"),
                        row(2, IncidentLevel.MEDIUM, 1, "assign-handler"),
                        row(3, IncidentLevel.MEDIUM, 2, "assign-handler")))
                .containsExactly(1L, 3L);
    }

    @Test
    void BF06_nurse_noItems() {
        assertThat(ids(
                        FakePermissions.user(1, Role.NURSING_STAFF),
                        WorkStep.RECEIVE_INCIDENT,
                        row(1, IncidentLevel.CRITICAL, 0, "receive")))
                .isEmpty();
    }
}
