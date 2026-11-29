package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.admission.api.events.AdmissionHandoffNotice;
import com.eldercare.backend.admission.api.events.ContractSentForSignature;
import com.eldercare.backend.common.notification.RecipientGroup;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import tools.jackson.databind.node.ObjectNode;

/**
 * Q-466 (004 FR-004c): lập lượt đăng ký báo Bác sĩ trực cần đánh giá đầu vào; gửi ký hợp đồng phát sự kiện cho bộ nghe
 * báo Kế toán, kèm có yêu cầu cọc hay không. Bộ nghe (bước 2 → 4) kiểm ở {@code AdmissionHandoffNoticesTest}.
 */
@AutoConfigureMockMvc
@WithMockUser
class Q_466_HandoffNoticesIT extends ContractTestBase {

    @Test
    void Q_466_newApplication_notifiesOnDutyDoctor() throws Exception {
        long residentId = admissionResident();
        user.set(office.user());
        mvc.perform(post("/api/v1/admission-applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody(residentId)))
                .andExpect(status().isCreated());

        var notice = events.stream(AdmissionHandoffNotice.class)
                .filter(e -> e.residentId() == residentId)
                .findFirst()
                .orElseThrow();
        assertThat(notice.kind()).isEqualTo(AdmissionHandoffNotice.Kind.ASSESSMENT_NEEDED);
        var request = notice.notificationRequests().getFirst();
        assertThat(request.recipientGroups()).singleElement().isInstanceOf(RecipientGroup.OnDutyDoctor.class);
        assertThat(request.sourceRecord().type()).isEqualTo("M01.RESIDENT");
    }

    @Test
    void Q_466_sendForSignature_carriesDepositRequired() throws Exception {
        long withDeposit = residentWithRepresentative();
        ObjectNode body = body(withDeposit);
        body.put("noDepositRequired", false);
        body.put("depositAmount", 3_000_000);
        long contractWithDeposit = create(body).get("contract").get("id").asLong();
        send(contractWithDeposit);

        long noDeposit = residentWithRepresentative();
        long contractNoDeposit =
                create(body(noDeposit)).get("contract").get("id").asLong();
        send(contractNoDeposit);

        assertThat(events.stream(ContractSentForSignature.class)
                        .filter(e -> e.contractId() == contractWithDeposit)
                        .findFirst()
                        .orElseThrow()
                        .depositRequired())
                .isTrue();
        assertThat(events.stream(ContractSentForSignature.class)
                        .filter(e -> e.contractId() == contractNoDeposit)
                        .findFirst()
                        .orElseThrow()
                        .depositRequired())
                .isFalse();
    }
}
