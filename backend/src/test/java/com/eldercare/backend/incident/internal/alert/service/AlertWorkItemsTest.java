package com.eldercare.backend.incident.internal.alert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkPriority;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.incident.internal.alert.domain.AlertDetails;
import com.eldercare.backend.incident.internal.alert.domain.AlertRecord;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.incident.internal.alert.domain.IncidentTypeView;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** Kiểm thử 2026-12-15 (BF-06): cảnh báo đã báo tới Trưởng tầng, Quản lý viện mà "Việc của tôi" trống. */
class AlertWorkItemsTest {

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

    private static AlertDetails row(long id, Long resident, IncidentLevel level, int escalation, String... commands) {
        var alert = mock(AlertRecord.class);
        when(alert.type()).thenReturn(id == 1 ? "CHI_SO" : "FALL");
        when(alert.typeLock()).thenReturn(id == 1 ? "VUOT_NGUONG:1" : "THU_CONG:2");
        when(alert.id()).thenReturn(id);
        when(alert.residentId()).thenReturn(resident);
        when(alert.level()).thenReturn(level);
        when(alert.escalationLevel()).thenReturn(escalation);
        when(alert.firstAt()).thenReturn(Instant.parse("2026-12-15T09:00:00Z"));
        return new AlertDetails(alert, null, List.of(), Set.of(commands));
    }

    private static AlertWorkItems source(CurrentUser user, AlertDetails... rows) {
        var alerts = mock(AlertQueryService.class);
        when(alerts.list(any(), any(), any(), any(), any())).thenReturn(List.of(rows));
        var permissions = mock(PermissionApi.class);
        when(permissions.permissions(user))
                .thenReturn(Set.of(new PermissionKey(Function.ALERT_HANDLING, Operation.VIEW)));
        var catalog = mock(IncidentCatalogService.class);
        var type = mock(IncidentTypeView.class);
        when(type.code()).thenReturn("FALL");
        when(type.name()).thenReturn("Té ngã");
        when(catalog.incidentTypes()).thenReturn(List.of(type));
        return new AlertWorkItems(alerts, residents(), permissions, provider(user), catalog);
    }

    @Test
    void BF06_floorManagerSeesCriticalOrEscalatedOnly() {
        var items = source(
                        FakePermissions.user(1, Role.FLOOR_MANAGER),
                        row(1, 9105L, IncidentLevel.CRITICAL, 0, "receive", "change-level"),
                        row(2, null, IncidentLevel.MEDIUM, 1, "receive"),
                        row(3, 9105L, IncidentLevel.MEDIUM, 0, "receive"),
                        row(4, 9105L, IncidentLevel.CRITICAL, 0, "start-handling"))
                .items();

        assertThat(items).extracting(i -> i.subject().id()).containsExactly(1L, 2L);
        assertThat(items).allSatisfy(i -> assertThat(i.steps()).containsExactly(WorkStep.RECEIVE_ALERT));
        assertThat(items).extracting(i -> i.priority()).containsExactly(WorkPriority.CRITICAL, WorkPriority.MEDIUM);
        assertThat(items.get(0).alertType()).isEqualTo("CHI_SO");
        assertThat(items.get(0).since()).isEqualTo(Instant.parse("2026-12-15T09:00:00Z"));
        assertThat(items.get(1).alertTypeName()).isEqualTo("Té ngã");
        assertThat(items.get(0).title()).isEqualTo("Vũ Văn Hải · NCT-2026-009105 · mức Khẩn cấp");
        assertThat(items.get(1).title()).isEqualTo("Cảnh báo số 2 · mức Trung bình");
    }

    @Test
    void BF06_managerWhoReceivedMustAssign() {
        assertThat(source(
                                FakePermissions.user(1, Role.NURSING_HOME_MANAGER),
                                row(5, 9105L, IncidentLevel.MEDIUM, 2, "assign"))
                        .items())
                .singleElement()
                .satisfies(i -> assertThat(i.steps()).containsExactly(WorkStep.ASSIGN_ALERT));
    }

    @Test
    void BF06_nurse_noItems() {
        assertThat(source(
                                FakePermissions.user(1, Role.NURSING_STAFF),
                                row(1, 9105L, IncidentLevel.CRITICAL, 0, "receive"))
                        .items())
                .isEmpty();
    }
}
