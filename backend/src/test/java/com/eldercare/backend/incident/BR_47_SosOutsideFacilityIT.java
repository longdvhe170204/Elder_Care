package com.eldercare.backend.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.incident.internal.alert.domain.SosOutsideNoticeRequested;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Cụ tạm vắng hoặc nằm bệnh viện bấm SOS: không tạo cảnh báo, người liên hệ chính được báo kèm vị trí, bác sĩ và trưởng
 * tầng được báo để biết; đã kết thúc lưu trú thì không báo ai. Lệnh vẫn trả 409 để app hiện nút gọi.
 */
class BR_47_SosOutsideFacilityIT extends SosTestBase {

    @Test
    void BR_47_temporarilyAbsentWithLocation_familyGetsPlace_staffGetsInfoOnly() throws Exception {
        when(residents.status(resident)).thenReturn(ResidentStatus.TEMPORARILY_ABSENT);

        mvc.perform(MockMvcRequestBuilders.post(SOS)
                        .header("X-Device-Token", deviceToken)
                        .header("Idempotency-Key", "out-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"latitude": 21.0285, "longitude": 105.8542, "accuracyMeters": 12,
                                 "measuredAt": "%s"}
                                """.formatted(time.now())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("NOT_AT_FACILITY"));

        assertThat(sosAlerts()).isZero();
        var requests = notices();
        assertThat(requests).hasSize(2);
        var family = requests.stream()
                .filter(r -> r.recipientGroups().get(0) instanceof RecipientGroup.PrimaryContact)
                .findFirst()
                .orElseThrow();
        assertThat(family.level()).contains(NotificationLevel.URGENT);
        assertThat(family.content().get(0).content()).contains("xem vị trí");
        var staff = requests.stream().filter(r -> r != family).findFirst().orElseThrow();
        assertThat(staff.level()).contains(NotificationLevel.LOW);
    }

    @Test
    void BR_47_hospitalizedWithoutLocation_stillNotifiesFamilyWithoutPlace() throws Exception {
        when(residents.status(resident)).thenReturn(ResidentStatus.HOSPITALIZED);

        press("out-2").andExpect(status().isConflict());

        var family = notices().stream()
                .filter(r -> r.recipientGroups().get(0) instanceof RecipientGroup.PrimaryContact)
                .findFirst()
                .orElseThrow();
        assertThat(family.content().get(0).content()).contains("chưa gửi được vị trí");
        assertThat(sosAlerts()).isZero();
    }

    @Test
    void BR_47_wrongLocation_isDropped_notificationStillSent() throws Exception {
        when(residents.status(resident)).thenReturn(ResidentStatus.TEMPORARILY_ABSENT);

        mvc.perform(MockMvcRequestBuilders.post(SOS)
                        .header("X-Device-Token", deviceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"latitude": 123, "longitude": 105.8542, "accuracyMeters": 12,
                                 "measuredAt": "%s"}
                                """.formatted(time.now())))
                .andExpect(status().isConflict());

        var family = notices().stream()
                .filter(r -> r.recipientGroups().get(0) instanceof RecipientGroup.PrimaryContact)
                .findFirst()
                .orElseThrow();
        assertThat(family.content().get(0).content()).contains("chưa gửi được vị trí");
    }

    @Test
    void BR_47_residencyEnded_notifiesNobody() throws Exception {
        when(residents.status(resident)).thenReturn(ResidentStatus.RESIDENCY_ENDED);

        press("out-3").andExpect(status().isConflict());

        assertThat(notices()).isEmpty();
    }

    private List<NotificationRequest> notices() {
        return events.stream(SosOutsideNoticeRequested.class)
                .flatMap(e -> e.notificationRequests().stream())
                .toList();
    }
}
