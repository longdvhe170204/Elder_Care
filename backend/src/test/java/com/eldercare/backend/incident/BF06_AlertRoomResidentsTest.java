package com.eldercare.backend.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.incident.internal.alert.domain.AlertRecord;
import com.eldercare.backend.incident.internal.alert.persistence.AlertStore;
import com.eldercare.backend.incident.internal.alert.persistence.FixedButtonStore;
import com.eldercare.backend.incident.internal.alert.service.AlertRoomResidents;
import com.eldercare.backend.incident.internal.incident.domain.IncidentResident;
import com.eldercare.backend.incident.internal.incident.service.IncidentResidentQueries;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** BF-06: gợi ý các cụ trong phòng đặt nút khi gắn người cao tuổi vào cảnh báo nút khẩn cấp cố định. */
class BF06_AlertRoomResidentsTest {
    private final AlertStore alerts = mock(AlertStore.class);
    private final FixedButtonStore buttons = mock(FixedButtonStore.class);
    private final PermissionApi permissions = mock(PermissionApi.class);
    private final IncidentResidentQueries residents = mock(IncidentResidentQueries.class);
    private final CurrentUser user = mock(CurrentUser.class);
    private final AlertRoomResidents service = new AlertRoomResidents(alerts, buttons, permissions, residents);
    private final IncidentResident son = new IncidentResident(
            9109, "Nguyễn Văn Sơn", "NCT-2026-009109", "IN_RESIDENCE", "Phòng 201", 9002L, "Tầng 2");

    private AlertRecord alert(String lock, Long residentId) {
        var alert = mock(AlertRecord.class);
        when(alert.id()).thenReturn(75L);
        when(alert.typeLock()).thenReturn(lock);
        when(alert.residentId()).thenReturn(residentId);
        when(alert.floorAreaId()).thenReturn(9002L);
        when(alerts.findById(75)).thenReturn(Optional.of(alert));
        return alert;
    }

    private void allowed(boolean value) {
        var result = mock(PermissionResult.class);
        when(result.allowed()).thenReturn(value);
        when(permissions.hasPermission(any(), any(), any())).thenReturn(result);
    }

    @Test
    void buttonInRoom_suggestsResidentsOfThatRoom() {
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        allowed(true);
        alert("FIXED_BUTTON:5", null);
        when(buttons.roomIdOf(5)).thenReturn(Optional.of(77L));
        when(residents.inRoom(77)).thenReturn(List.of(son));
        assertThat(service.forAlert(75, user)).containsExactly(son);
    }

    @Test
    void buttonWithoutRoom_noSuggestion() {
        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        allowed(true);
        alert("FIXED_BUTTON:1", null);
        when(buttons.roomIdOf(1)).thenReturn(Optional.empty());
        assertThat(service.forAlert(75, user)).isEmpty();
    }

    @Test
    void alreadyAttachedOrOtherAlertType_noSuggestion() {
        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        allowed(true);
        alert("FIXED_BUTTON:5", 9109L);
        assertThat(service.forAlert(75, user)).isEmpty();
        alert("STAFF_ASSIST_REQUEST:3", null);
        assertThat(service.forAlert(75, user)).isEmpty();
    }

    @Test
    void roleWithoutFollowing_isRefused() {
        when(user.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        alert("FIXED_BUTTON:5", null);
        assertThatThrownBy(() -> service.forAlert(75, user)).isInstanceOf(PermissionDeniedException.class);
    }
}
