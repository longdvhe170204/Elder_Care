package com.eldercare.backend.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.ScopeApi;
import com.eldercare.backend.administration.account.api.dto.PermissionBasis;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.incident.internal.incident.domain.IncidentView;
import com.eldercare.backend.incident.internal.incident.persistence.FallMonitoringStore;
import com.eldercare.backend.incident.internal.incident.persistence.IncidentProgressionStore;
import com.eldercare.backend.incident.internal.incident.persistence.IncidentStore;
import com.eldercare.backend.incident.internal.incident.service.IncidentCloseRule;
import com.eldercare.backend.incident.internal.incident.service.IncidentQueryService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Người ngoài chuyên môn chăm sóc chỉ thấy phần nhận dạng và phần chung của sự cố (FR-041, FR-082). */
class FR_041_IncidentHealthPartTest {
    private final IncidentStore incidents = mock(IncidentStore.class);
    private final IncidentProgressionStore progressions = mock(IncidentProgressionStore.class);
    private final PermissionApi permissions = mock(PermissionApi.class);
    private final ScopeApi scopes = mock(ScopeApi.class, org.mockito.Answers.RETURNS_DEEP_STUBS);
    private final CurrentUser user = mock(CurrentUser.class);
    private final IncidentQueryService service = new IncidentQueryService(
            incidents,
            progressions,
            permissions,
            scopes,
            mock(AccountApi.class),
            null,
            mock(FallMonitoringStore.class),
            mock(IncidentCloseRule.class));

    private static IncidentView incident(Long residentId) {
        var at = Instant.parse("2026-12-08T02:00:00Z");
        return new IncidentView(
                41,
                residentId,
                87,
                87,
                "bối cảnh",
                at,
                at,
                7L,
                "Phòng 201",
                "đang ăn",
                "khó thở",
                "cho thở oxy",
                IncidentLevel.MEDIUM,
                "lý do hạ",
                null,
                false,
                99,
                "IN_PROGRESS",
                IncidentLevel.MEDIUM,
                false,
                0,
                null,
                null,
                false,
                "đã ổn");
    }

    @BeforeEach
    void visibleByMatrix() {
        when(permissions.hasPermission(any(), any(), any())).thenReturn(PermissionResult.allowed(PermissionBasis.ROLE));
        when(progressions.list(41)).thenReturn(List.of(Map.of("content", "SpO2 88%")));
        when(progressions.levelChanges(41)).thenReturn(List.of(Map.of("reason", "tím tái")));
        when(incidents.view(41)).thenReturn(Optional.of(incident(101L)));
        when(incidents.search(any(), any(), any(), anyBoolean(), any(), any())).thenReturn(List.of(incident(101L)));
    }

    @Test
    void FR_041_staffOutsideCareSeeNoHealthPart() {
        for (var role : Set.of(Role.KITCHEN_STAFF, Role.OFFICE_STAFF)) {
            when(user.roles()).thenReturn(Set.of(role));
            var detail = service.detail(41, user);
            assertThat(detail.progressions()).isEmpty();
            assertThat(detail.levelChanges()).isEmpty();
            for (var view : List.of(
                    detail.incident(),
                    service.list(null, null, null, user).getFirst().incident())) {
                assertThat(view)
                        .extracting(
                                IncidentView::context,
                                IncidentView::ongoingActivity,
                                IncidentView::description,
                                IncidentView::initialResponse,
                                IncidentView::lowerLevelReason,
                                IncidentView::resolution)
                        .containsOnlyNulls();
                assertThat(view.residentId()).isEqualTo(101L);
                assertThat(view.location()).isEqualTo("Phòng 201");
                assertThat(view.level()).isEqualTo(IncidentLevel.MEDIUM);
            }
        }
    }

    @Test
    void FR_041_careRolesStillSeeEverything() {
        for (var role : Set.of(
                Role.DOCTOR, Role.NURSING_STAFF, Role.FLOOR_MANAGER, Role.CAREGIVER, Role.NURSING_HOME_MANAGER)) {
            when(user.roles()).thenReturn(Set.of(role));
            var detail = service.detail(41, user);
            assertThat(detail.incident().description()).as(role.name()).isEqualTo("khó thở");
            assertThat(detail.progressions()).hasSize(1);
        }
    }

    @Test
    void FR_041_staffOutsideCareSeeNoFollowUpTasks() {
        var tasks = mock(com.eldercare.backend.care.api.SourceTaskReadApi.class);
        var followUps = new com.eldercare.backend.incident.internal.incident.service.IncidentFollowUpQueries(
                incidents, permissions, tasks);
        when(user.roles()).thenReturn(Set.of(Role.KITCHEN_STAFF));

        assertThat(followUps.ofIncident(41, user)).isEmpty();
        org.mockito.Mockito.verifyNoInteractions(tasks);
    }

    @Test
    void FR_041_incidentWithoutResidentHasNoHealthPartToHide() {
        when(user.roles()).thenReturn(Set.of(Role.KITCHEN_STAFF));
        when(incidents.view(41)).thenReturn(Optional.of(incident(null)));

        assertThat(service.detail(41, user).incident().description()).isEqualTo("khó thở");
    }
}
