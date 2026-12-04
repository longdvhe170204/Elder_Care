package com.eldercare.backend.family;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.notification.FamilyRight;
import com.eldercare.backend.family.internal.relationship.domain.RelationshipAttribute;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/**
 * 012 FR-010a (Q-498, 2026-12-03): người đại diện tự có quyền "xem chi phí" khi được đặt, không tắt được trong thời gian là
 * người đại diện, tự tắt khi thôi vai trò.
 */
class Q_498_RepresentativeViewCostsIT extends FamilyCommandTestBase {

    @Test
    void firstRepresentative_hasViewCosts_andCannotTurnItOff() throws Exception {
        long a = resident(ResidentStatus.IN_RESIDENCE);
        long r = relate(a, member("Trần R"), true, true);

        assertThat(column(r, "view_costs")).isTrue();
        assertThat(history.valueAt(r, RelationshipAttribute.of(FamilyRight.VIEW_COSTS), time.now()))
                .isTrue();
        requestRight(office, a, r, "VIEW_COSTS", false).andExpect(status().isConflict());
        assertThat(column(r, "view_costs")).isTrue();
    }

    @Test
    void representativeSetByRequest_getsViewCosts_andLosesItWhenRemoved() throws Exception {
        long a = resident(ResidentStatus.IN_RESIDENCE);
        long rMember = member("Trần R");
        relate(a, rMember, true, true);
        long n = relate(a, member("Trần N"), false, false);
        assertThat(column(n, "view_costs")).isFalse();
        String representative = familySession(rMember);

        long set = id(representativeRequest(a, n, "SET_REPRESENTATIVE").andExpect(status().isCreated()));
        requestCommand(representative, set, "confirm", "{}").andExpect(status().isOk());
        assertThat(column(n, "view_costs")).isTrue();

        long remove = id(representativeRequest(a, n, "REMOVE_REPRESENTATIVE").andExpect(status().isCreated()));
        requestCommand(representative, remove, "confirm", "{}").andExpect(status().isOk());
        assertThat(column(n, "view_costs")).isFalse();
    }

    private ResultActions representativeRequest(long residentId, long relationshipId, String type) throws Exception {
        return createRequest(
                office,
                residentId,
                "\"type\": \"" + type + "\", \"relationshipId\": " + relationshipId + ", \"evidenceFileId\": "
                        + file());
    }
}
