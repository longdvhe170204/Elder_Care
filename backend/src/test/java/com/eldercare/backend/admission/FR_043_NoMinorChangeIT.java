package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Q-492 (chủ dự án chốt 2026-12-01): bỏ "thay đổi nhỏ" của điều chỉnh hợp đồng. Mọi yêu cầu cần người đại diện xác nhận,
 * chỉ Quản lý viện duyệt, phụ lục phải ký; dịch vụ chăm sóc không bớt được trong loại Dịch vụ. (Chưa có test cho nhánh
 * người đại diện không lập loại Dịch vụ qua cổng: lập qua cổng trong IT trả 404 chung.)
 */
@AutoConfigureMockMvc
@WithMockUser
class FR_043_NoMinorChangeIT extends ChangeTestBase {

    private static String removeJson(long serviceId) {
        return "{\"services\": [{\"serviceId\": " + serviceId + ", \"action\": \"REMOVE\"}]}";
    }

    @Test
    void Q477_removeInPackageService_isNoLongerMinor_needsConfirmation_officeCannotApprove() throws Exception {
        Setup s = activeSetup();
        JsonNode created =
                createChange(request(s.contractId(), "[\"SERVICE\"]", removeJson(meal), today().plusDays(3)));
        assertThat(created.has("minorChange"))
                .as("không còn trường minorChange")
                .isFalse();
        assertThat(created.get("representativeConfirmationRequired").asBoolean())
                .isTrue();
        long id = created.get("approvalRequestId").asLong();
        submit(id);

        user.set(office.user());
        approveRaw(id).andExpect(status().isForbidden());
        managerApproves(id);

        assertThat(addendumStatus(id)).isEqualTo("PENDING_SIGNATURE");
        assertThat(addenda(s.contractId())).hasSize(1);
    }

    @Test
    void Q477_removeInPackageService_withoutConfirmation_cannotBeSubmitted() throws Exception {
        Setup s = activeSetup();
        ObjectNode body = request(s.contractId(), "[\"SERVICE\"]", removeJson(meal), today().plusDays(3));
        body.remove("representativeConfirmation");
        long id = createChange(body).get("approvalRequestId").asLong();

        user.set(office.user());
        generic(id, "submit", "{}").andExpect(status().isConflict());
    }

    /** Q-297, Q-492: dịch vụ chăm sóc chỉ đổi qua loại Mức chăm sóc, bớt trong loại Dịch vụ bị chặn ngay lúc lập. */
    @Test
    void Q477_removeCareService_rejectedAtCreate() throws Exception {
        Setup s = activeSetup();
        user.set(office.user());
        MvcResult result = createRaw(
                        "/api/v1/residency-change-requests",
                        request(s.contractId(), "[\"SERVICE\"]", removeJson(basicCare), today().plusDays(3)))
                .andExpect(status().isUnprocessableContent())
                .andReturn();
        assertThat(result.getResponse().getContentAsString()).contains("Dịch vụ chăm sóc chỉ được thay đổi");
    }
}
