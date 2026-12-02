package com.eldercare.backend.incident.internal.alert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.FailedLayer;
import com.eldercare.backend.administration.account.api.dto.PermissionBasis;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.incident.internal.alert.persistence.AlertStore;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Tầng báo thêm của cảnh báo SOS (FR-047f): người có quyền xử lý ở tầng đó được tiếp nhận và ghi Đã tới nơi; không có tầng
 * báo thêm, hoặc không có quyền ở tầng đó thì không.
 */
class BR_47_ExtraFloorAccessTest {
    private final AlertStore alerts = mock(AlertStore.class);
    private final PermissionApi permissions = mock(PermissionApi.class);
    private final CurrentUser user = mock(CurrentUser.class);

    @Test
    void userAllowedAtExtraFloor_canHandle() {
        when(alerts.extraFloor(3L)).thenReturn(Optional.of(9L));
        when(permissions.hasPermission(
                        eq(user),
                        any(),
                        argThat(t -> t != null && Long.valueOf(9L).equals(t.floorAreaId()))))
                .thenReturn(PermissionResult.allowed(PermissionBasis.ROLE));

        assertThat(AlertExtraFloorAccess.canHandle(alerts, permissions, 3L, 100L, user))
                .isTrue();
    }

    @Test
    void userNotAllowedAtExtraFloor_cannotHandle() {
        when(alerts.extraFloor(3L)).thenReturn(Optional.of(9L));
        when(permissions.hasPermission(eq(user), any(), any())).thenReturn(PermissionResult.denied(FailedLayer.SCOPE));

        assertThat(AlertExtraFloorAccess.canHandle(alerts, permissions, 3L, 100L, user))
                .isFalse();
    }

    @Test
    void noExtraFloor_cannotHandle() {
        when(alerts.extraFloor(3L)).thenReturn(Optional.empty());

        assertThat(AlertExtraFloorAccess.canHandle(alerts, permissions, 3L, 100L, user))
                .isFalse();
    }
}
