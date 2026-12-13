package com.eldercare.backend.incident.internal.alert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.notification.Substitution;
import com.eldercare.backend.incident.internal.alert.domain.AlertRecord;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Nhắc việc chăm sóc báo thêm cho Nhân viên chăm sóc được phân công người đó (BF-06). */
class BF_06_CareReminderRecipientTest {
    private static final RecipientGroup CAREGIVERS = new RecipientGroup.AssignedStaff(
            Optional.of(101L), Optional.empty(), Optional.of(Role.CAREGIVER), new Substitution.NoSubstitute());

    private static List<RecipientGroup> groups(String type, IncidentLevel level) {
        var alert = mock(AlertRecord.class);
        when(alert.id()).thenReturn(5L);
        when(alert.residentId()).thenReturn(101L);
        when(alert.floorAreaId()).thenReturn(7L);
        when(alert.type()).thenReturn(type);
        when(alert.level()).thenReturn(level);
        return AlertNotices.created(alert, null, false, Instant.parse("2026-12-08T02:00:00Z"))
                .getFirst()
                .recipientGroups();
    }

    @Test
    void BF_06_lightCareReminderAlsoNotifiesAssignedCaregiver() {
        assertThat(groups("LOW_WATER_INTAKE", IncidentLevel.LOW)).contains(CAREGIVERS);
        assertThat(groups("OVERDUE_CARE_TASK", IncidentLevel.MEDIUM)).contains(CAREGIVERS);
    }

    @Test
    void BF_06_otherAlertsKeepTheirRecipients() {
        assertThat(groups("FALL", IncidentLevel.LOW)).doesNotContain(CAREGIVERS);
        assertThat(groups("LOW_WATER_INTAKE", IncidentLevel.CRITICAL)).doesNotContain(CAREGIVERS);
    }
}
