package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.administration.approval.api.events.RequestSubmitted;
import com.eldercare.backend.admission.api.events.AddendumAppliedNotice;
import com.eldercare.backend.admission.api.events.AddendumPendingSignatureNotice;
import com.eldercare.backend.admission.api.events.ResidencyChangeOutcomeNotice;
import com.eldercare.backend.admission.api.events.ResidencyChangeSubmittedNotice;
import com.eldercare.backend.common.notification.ContentPart;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.RecipientGroup;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import tools.jackson.databind.JsonNode;

/**
 * FR-043g (Q-422, R10, R16): người đại diện được báo khi yêu cầu liên quan tới gia đình được gửi duyệt (bỏ người đã xác
 * nhận), bị Từ chối, bị Hủy; thay đổi nhỏ không báo. Người nhận là nhóm người đại diện của người cao tuổi (009 phân giải
 * mọi người đại diện hiện tại).
 */
@AutoConfigureMockMvc
@WithMockUser
class FR_043g_RepresentativeNoticesIT extends ChangeTestBase {

    private long draftNonMinor(Setup s) throws Exception {
        long extra = service("ACTIVITY", "Giặt là riêng " + System.nanoTime(), null, 300_000);
        return createChange(request(
                        s.contractId(),
                        "[\"SERVICE\"]",
                        "{\"services\": [{\"serviceId\": " + extra + ", \"action\": \"ADD\"}]}",
                        today().plusDays(5)))
                .get("approvalRequestId")
                .asLong();
    }

    /** Người đại diện gửi đề nghị qua app (Nháp); Hành chính hoàn thiện, gửi duyệt sau. */
    private long portalDraft(Setup s) throws Exception {
        long extra = service("ACTIVITY", "Giặt là riêng " + System.nanoTime(), null, 300_000);
        families.representative(families.relate(lastRepresentative, s.residentId()));
        user.set(users.family(lastRepresentative).user());
        long id = JSON.readTree(createRaw(
                                "/api/v1/residency-change-requests",
                                request(
                                        s.contractId(),
                                        "[\"SERVICE\"]",
                                        "{\"services\": [{\"serviceId\": " + extra + ", \"action\": \"ADD\"}]}",
                                        today().plusDays(5)))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString())
                .get("approvalRequestId")
                .asLong();
        user.set(office.user());
        return id;
    }

    @Test
    void submitted_approverNoticeNamesResidentAndContract_shortContentDoesNot() throws Exception {
        Setup s = activeSetup();
        long id = draftNonMinor(s);
        submit(id);

        String name = jdbc.queryForObject("SELECT full_name FROM resident WHERE id = ?", String.class, s.residentId());
        String number =
                jdbc.queryForObject("SELECT contract_number FROM contract WHERE id = ?", String.class, s.contractId());
        NotificationRequest notice = events.stream(RequestSubmitted.class)
                .filter(e -> e.request().id() == id)
                .findFirst()
                .orElseThrow()
                .notificationRequests()
                .getFirst();
        String content = notice.content().stream().map(ContentPart::content).reduce("", String::concat);
        assertThat(content).contains(name, number, "Dịch vụ");
        assertThat(notice.shortContent().orElseThrow()).doesNotContain(name);
    }

    @Test
    void R10_submitted_rejected_notifyRepresentatives() throws Exception {
        Setup s = activeSetup();
        long id = portalDraft(s);
        submit(id);

        assertThat(events.stream(ResidencyChangeSubmittedNotice.class).filter(e -> e.requestId() == id))
                .singleElement()
                .satisfies(e -> assertThat(e.notificationRequests().getFirst().recipientGroups())
                        .contains(new RecipientGroup.Representative(s.residentId())));

        user.set(manager.user());
        generic(id, "reject", "{\"comment\":\"Chưa phù hợp\"}").andExpect(status().isOk());
        assertThat(outcomes(id, ResidencyChangeOutcomeNotice.Outcome.REJECTED)).isEqualTo(1);
    }

    @Test
    void R10_cancelled_notifiesRepresentatives() throws Exception {
        Setup s = activeSetup();
        long id = draftNonMinor(s);

        user.set(office.user());
        generic(id, "cancel", "{\"reason\":\"Gia đình đổi ý\"}").andExpect(status().isOk());
        assertThat(outcomes(id, ResidencyChangeOutcomeNotice.Outcome.CANCELLED)).isEqualTo(1);
    }

    @Test
    void R16_submittedNotice_excludesConfirmerAccountWhenAny() throws Exception {
        Setup s = activeSetup();
        long id = portalDraft(s);
        submit(id);
        ResidencyChangeSubmittedNotice notice = events.stream(ResidencyChangeSubmittedNotice.class)
                .filter(e -> e.requestId() == id)
                .findFirst()
                .orElseThrow();
        // Người đại diện tự gửi qua app không bị báo lại chính mình: causedBy là tài khoản đó
        assertThat(notice.confirmerAccountId()).isNotNull();
        assertThat(notice.notificationRequests().getFirst().notifyCauser()).isFalse();
        assertThat(notice.notificationRequests().getFirst().causedBy())
                .isEqualTo(java.util.Optional.ofNullable(notice.confirmerAccountId()));
    }

    /** BF-08 bước 3a (Q-420): duyệt xong, phụ lục Chờ ký thì người đại diện được báo một lần để hẹn ký. */
    @Test
    void BF08_approved_notifiesRepresentativesToSignAddendum() throws Exception {
        Setup s = activeSetup();
        long id = portalDraft(s);
        submit(id);
        managerApproves(id);

        assertThat(events.stream(AddendumPendingSignatureNotice.class).filter(e -> e.requestId() == id))
                .singleElement()
                .satisfies(e -> {
                    NotificationRequest n = e.notificationRequests().getFirst();
                    assertThat(n.recipientGroups()).containsExactly(new RecipientGroup.Representative(s.residentId()));
                    String content =
                            n.content().stream().map(ContentPart::content).reduce("", String::concat);
                    assertThat(content).contains("dịch vụ", "chữ ký");
                });
    }

    /**
     * Q-562 (D chốt 2026-12-19): người nhà đến viện làm trực tiếp, Hành chính lập: không báo gửi duyệt, không báo chờ ký;
     * chỉ báo khi phụ lục có hiệu lực.
     */
    @Test
    void Q562_requestedAtFacility_onlyAppliedNotice() throws Exception {
        Setup s = activeSetup();
        long id = draftNonMinor(s);
        assertThat(getChange(id).get("requestedAtFacility").asBoolean()).isTrue();
        submit(id);
        managerApproves(id);
        sign(id, today()).andExpect(status().isOk());
        applyDueOn(today().plusDays(5));

        assertThat(events.stream(ResidencyChangeSubmittedNotice.class).filter(e -> e.requestId() == id))
                .isEmpty();
        assertThat(events.stream(AddendumPendingSignatureNotice.class).filter(e -> e.requestId() == id))
                .isEmpty();
        assertThat(events.stream(AddendumAppliedNotice.class).filter(e -> e.residentId() == s.residentId()))
                .hasSize(1);

        // Người đại diện xem thay đổi, phụ lục đã ký trên app
        families.representative(families.relate(lastRepresentative, s.residentId()));
        user.set(users.family(lastRepresentative).user());
        JsonNode mine = JSON.readTree(mvc.perform(get("/api/v1/residency-change-requests?contractId=" + s.contractId()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        JsonNode row = java.util.stream.StreamSupport.stream(mine.spliterator(), false)
                .filter(r -> r.get("approvalRequestId").asLong() == id)
                .findFirst()
                .orElseThrow();
        long fileId = row.get("addendum").get("signedFileId").asLong();
        mvc.perform(get("/api/v1/files/" + fileId)).andExpect(status().isOk());
    }

    @Test
    void Q562_portalRequest_isNotRequestedAtFacility() throws Exception {
        Setup s = activeSetup();
        long id = portalDraft(s);
        assertThat(getChange(id).get("requestedAtFacility").asBoolean()).isFalse();
    }

    private long outcomes(long requestId, ResidencyChangeOutcomeNotice.Outcome outcome) {
        return events.stream(ResidencyChangeOutcomeNotice.class)
                .filter(e -> e.requestId() == requestId && e.outcome() == outcome)
                .count();
    }
}
