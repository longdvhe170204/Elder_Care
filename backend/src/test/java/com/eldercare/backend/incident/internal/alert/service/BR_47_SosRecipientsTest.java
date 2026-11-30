package com.eldercare.backend.incident.internal.alert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.incident.internal.alert.domain.AlertRecord;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Nhóm nhận của SOS (FR-047a, FR-047e): điều dưỡng phụ trách, người phụ trách ca, trưởng tầng, bác sĩ, cộng nhân viên chăm sóc
 * đang trực tầng giường (tới giúp, không tiếp nhận).
 */
class BR_47_SosRecipientsTest {

    private AlertRecord alert(Long floor) {
        var alert = mock(AlertRecord.class);
        when(alert.id()).thenReturn(3L);
        when(alert.residentId()).thenReturn(100L);
        when(alert.floorAreaId()).thenReturn(floor);
        return alert;
    }

    @Test
    void sosCreated_includesCaregiversOnShiftAtBedFloor() {
        var requests = SosNotices.created(alert(9L), false, Optional.empty(), Instant.parse("2026-11-30T03:00:00Z"));

        var groups = requests.get(0).recipientGroups();
        assertThat(groups).anySatisfy(g -> {
            assertThat(g).isInstanceOf(RecipientGroup.OnShiftStaff.class);
            var staff = (RecipientGroup.OnShiftStaff) g;
            assertThat(staff.floorAreaId()).isEqualTo(9L);
            assertThat(staff.roles()).containsExactly(Role.CAREGIVER);
        });
        assertThat(groups).anyMatch(g -> g instanceof RecipientGroup.AssignedNurse);
        assertThat(groups).anyMatch(g -> g instanceof RecipientGroup.ShiftLead);
        assertThat(groups).anyMatch(g -> g instanceof RecipientGroup.FloorManager);
    }

    @Test
    void sosCreated_noFloor_noCaregiverGroup() {
        var requests = SosNotices.created(alert(null), false, Optional.empty(), Instant.parse("2026-11-30T03:00:00Z"));

        assertThat(requests.get(0).recipientGroups()).noneMatch(g -> g instanceof RecipientGroup.OnShiftStaff);
    }
}
