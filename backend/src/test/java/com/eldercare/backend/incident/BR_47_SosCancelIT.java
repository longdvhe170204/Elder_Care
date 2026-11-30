package com.eldercare.backend.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.incident.internal.alert.domain.AlertNoticeRequested;
import org.junit.jupiter.api.Test;

/** Cụ bấm nhầm rồi hủy ngay: cảnh báo đóng, nhân viên nhận tin hủy; hủy lần hai hoặc người khác thì bị từ chối. */
class BR_47_SosCancelIT extends SosTestBase {

    @Test
    void BR_47_cancelRightAfterPress_closesAlertAndNotifiesStaff() throws Exception {
        var body = press("c1")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long pressId = com.jayway.jsonpath.JsonPath.parse(body).read("$.pressId", Long.class);
        assertThat(sosAlerts()).isEqualTo(1);

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
                                "/api/v1/sos/{id}/cancel", pressId)
                        .header("X-Device-Token", deviceToken))
                .andExpect(status().isNoContent());

        assertThat(events.stream(AlertNoticeRequested.class)
                        .flatMap(e -> e.notificationRequests().stream())
                        .anyMatch(r -> "SOS_ALERT_CANCELLED".equals(r.eventType())))
                .isTrue();
        String resolution = jdbc.queryForObject(
                "SELECT resolution FROM alert WHERE type = 'RESIDENT_HELP_REQUEST' ORDER BY id DESC LIMIT 1",
                String.class);
        assertThat(resolution).startsWith("Cụ tự hủy");
    }

    @Test
    void BR_47_cancelTwice_secondIsRefused() throws Exception {
        var body = press("c2")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long pressId = com.jayway.jsonpath.JsonPath.parse(body).read("$.pressId", Long.class);
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
                                "/api/v1/sos/{id}/cancel", pressId)
                        .header("X-Device-Token", deviceToken))
                .andExpect(status().isNoContent());

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
                                "/api/v1/sos/{id}/cancel", pressId)
                        .header("X-Device-Token", deviceToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ALREADY_RECEIVED"));
    }

    @Test
    void BR_47_cancelWithWrongToken_401() throws Exception {
        var body = press("c3")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long pressId = com.jayway.jsonpath.JsonPath.parse(body).read("$.pressId", Long.class);
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
                                "/api/v1/sos/{id}/cancel", pressId)
                        .header("X-Device-Token", "sai"))
                .andExpect(status().isUnauthorized());
    }
}
