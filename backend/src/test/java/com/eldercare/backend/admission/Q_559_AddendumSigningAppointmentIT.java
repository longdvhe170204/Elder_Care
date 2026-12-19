package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.NotificationRequest;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Q-559 (D chốt 2026-12-18; FR-043m): phụ lục Chờ ký thì Hành chính hẹn ngày ký, người đại diện được báo; đổi ngày thì
 * báo lại; chỉ Hành chính; ngày trước hôm nay bị chặn; phụ lục đã ký không hẹn được nữa.
 */
@AutoConfigureMockMvc
@WithMockUser
@RecordApplicationEvents
class Q_559_AddendumSigningAppointmentIT extends ChangeTestBase {

    private static final String EVENT = "ADDENDUM_SIGNING_APPOINTMENT";

    @Autowired
    ApplicationEvents applicationEvents;

    private long approvedPendingSignature(Setup s) throws Exception {
        long extra = service("ACTIVITY", "Giặt là riêng " + System.nanoTime(), null, 300_000);
        String newValue = "{\"services\": [{\"serviceId\": " + extra + ", \"action\": \"ADD\"}]}";
        return createApproveUnsigned(request(s.contractId(), "[\"SERVICE\"]", newValue, today().plusDays(3)));
    }

    private ResultActions appoint(long requestId, LocalDate date) throws Exception {
        return mvc.perform(post("/api/v1/residency-change-requests/" + requestId + "/signing-appointment")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"date\":\"" + date + "\",\"reason\":\"Gia đình hẹn được ngày này\"}"));
    }

    private List<NotificationRequest> notices(long residentId) {
        return applicationEvents.stream(HasNotificationRequests.class)
                .flatMap(e -> e.notificationRequests().stream())
                .filter(r -> r.eventType().equals(EVENT) && r.residentId().orElse(0L) == residentId)
                .toList();
    }

    @Test
    void Q_559_office_appoints_representativeNotified_rescheduleNotifiesAgain() throws Exception {
        Setup s = activeSetup();
        long id = approvedPendingSignature(s);
        LocalDate first = today().plusDays(1);

        user.set(office.user());
        appoint(id, first)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.addendum.signingAppointmentDate").value(first.toString()));
        assertThat(notices(s.residentId())).hasSize(1);
        assertThat(notices(s.residentId()).getFirst().eventKey()).endsWith(":" + first);

        LocalDate second = today().plusDays(2);
        appoint(id, second)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.addendum.signingAppointmentDate").value(second.toString()));
        assertThat(notices(s.residentId())).hasSize(2);
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM audit_log WHERE action = 'M02_ADDENDUM_SIGNING_APPOINTED'"
                                + " AND resident_id = ?",
                        Integer.class,
                        s.residentId()))
                .isEqualTo(2);
        assertThat(addendumStatus(id))
                .as("ngày hẹn không đổi trạng thái phụ lục")
                .isEqualTo("PENDING_SIGNATURE");
    }

    @Test
    void Q_559_pastDate_rejected() throws Exception {
        Setup s = activeSetup();
        long id = approvedPendingSignature(s);

        user.set(office.user());
        appoint(id, today().minusDays(1))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("SIGNING_APPOINTMENT_DATE_INVALID"));
        assertThat(notices(s.residentId())).isEmpty();
    }

    @Test
    void Q_559_manager_forbidden() throws Exception {
        Setup s = activeSetup();
        long id = approvedPendingSignature(s);

        user.set(manager.user());
        appoint(id, today().plusDays(1)).andExpect(status().isForbidden());
    }

    @Test
    void Q_559_signedAddendum_notPendingSignature() throws Exception {
        Setup s = activeSetup();
        long id = approvedPendingSignature(s);
        sign(id, today()).andExpect(status().isOk());

        user.set(office.user());
        appoint(id, today().plusDays(1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ADDENDUM_NOT_PENDING_SIGNATURE"));
    }
}
