package com.eldercare.backend.staffing.swap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.support.TestUsers;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** BR-M09-10, FR-019 → FR-025, FR-045: đổi ca người nhận đồng ý, trưởng tầng duyệt, một yêu cầu mở mỗi (ca, nhân viên). */
class BR_51_ShiftSwapIT extends SwapTestBase {

    @Test
    void FR_019_onlyEligibleColleaguesAreListedForMyPublishedShift() throws Exception {
        long x = shift(base.plus(Duration.ofHours(7)), 8, null, giver, third);
        shift(base.plus(Duration.ofHours(16)), 8, null, recipient);
        person(Role.CAREGIVER);
        var otherFloor = person(Role.NURSING_STAFF);
        jdbc.update("UPDATE staff_profile SET work_floor_id = NULL WHERE id = ?", otherFloor.staffId());
        String path = "/api/v1/shift-swaps/recipients?shiftXId=" + x;
        fetch(path, giver)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(recipient.staffId()))
                .andExpect(jsonPath("$[0].fullName").isNotEmpty())
                .andExpect(jsonPath("$[0].phoneNumber").doesNotExist());
        fetch(path, recipient).andExpect(status().isConflict());
    }

    private String statusOf(long requestId) {
        return jdbc.queryForObject("SELECT status FROM approval_request WHERE id=?", String.class, requestId);
    }

    @Test
    void FR_022_mutualSwapIsAppliedAfterRecipientAgreesAndFloorManagerApproves() throws Exception {
        long x = shift(base.plus(Duration.ofHours(7)), 8, null, giver);
        long y = shift(base.plus(Duration.ofDays(1)).plus(Duration.ofHours(7)), 8, null, recipient);
        long id = createMutual(giver, x, recipient, y);
        assertThat(statusOf(id)).isEqualTo("AWAITING_RECIPIENT");

        send("/api/v1/shift-swaps/" + id + "/accept", recipient, null).andExpect(status().isOk());
        assertThat(statusOf(id)).isEqualTo("PENDING_APPROVAL");
        // FR-021 (f), 015 T002: tỷ lệ phục vụ trước/sau của X, Y do 008 tính (ở đây chưa cấu hình ngưỡng nên báo thiếu
        // nguồn).
        fetch("/api/v1/shift-swaps/" + id + "/checks", head)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.staffingRatioBeforeAfter.shiftX.shiftId").value(x))
                .andExpect(jsonPath("$.staffingRatioBeforeAfter.shiftY.shiftId").value(y));

        send("/api/v1/shift-swaps/" + id + "/approve", head, null).andExpect(status().isOk());
        assertThat(statusOf(id)).isEqualTo("APPLIED");
        assertThat(inShift(x, recipient)).isTrue();
        assertThat(inShift(x, giver)).isFalse();
        assertThat(inShift(y, giver)).isTrue();
        assertThat(inShift(y, recipient)).isFalse();
    }

    /** Người nhường rời ca trước giờ bắt đầu thì không còn hiện trong ca và trong "ca của tôi". */
    @Test
    void FR_024_afterATakeOverTheGiverIsNoLongerListedOnTheShift() throws Exception {
        long x = shift(base.plus(Duration.ofHours(7)), 8, null, giver);
        send(
                        "/api/v1/shift-swaps",
                        giver,
                        Map.of("kind", "TAKE_OVER", "shiftXId", x, "recipientId", recipient.staffId(), "reason", "Bận"))
                .andExpect(status().isCreated());
        long id = jdbc.queryForObject("SELECT MAX(id) FROM approval_request", Long.class);
        send("/api/v1/shift-swaps/" + id + "/accept", recipient, null).andExpect(status().isOk());
        send("/api/v1/shift-swaps/" + id + "/approve", head, null).andExpect(status().isOk());

        fetch("/api/v1/shifts/" + x, head)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.staff.length()").value(1))
                .andExpect(jsonPath("$.staff[0].staffId").value(recipient.staffId()));
        String day = java.time.LocalDate.ofInstant(base, java.time.ZoneId.of("Asia/Ho_Chi_Minh"))
                .toString();
        String next = java.time.LocalDate.parse(day).plusDays(2).toString();
        fetch("/api/v1/me/shifts?from=" + day + "&to=" + next, giver)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + x + ")]").isEmpty());
    }

    @Test
    void FR_019_recipientNeedsASharedSystemRole() throws Exception {
        TestUsers.TestUser chef = person(Role.KITCHEN_STAFF);
        long x = shift(base.plus(Duration.ofHours(7)), 8, null, giver);
        send(
                        "/api/v1/shift-swaps",
                        giver,
                        Map.of(
                                "kind",
                                "TAKE_OVER",
                                "shiftXId",
                                x,
                                "recipientId",
                                chef.staffId(),
                                "reason",
                                "[Lý do riêng tư]"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ROLE_MISMATCH"));
    }
}
