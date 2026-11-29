package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.support.TestUsers.TestUser;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import tools.jackson.databind.JsonNode;

/**
 * 000 T119 (FR-075a): yêu cầu phê duyệt đang Chờ duyệt vào "Việc của tôi" của người được duyệt nó (cùng điều kiện với hộp
 * "Chờ tôi duyệt"); duyệt xong thì việc biến mất. Ví dụ bằng yêu cầu điều chỉnh hợp đồng (BF-08).
 */
@AutoConfigureMockMvc
@WithMockUser
class ApprovalWorkItemsIT extends ChangeTestBase {

    private JsonNode workItems(TestUser who) throws Exception {
        user.set(who.user());
        return JSON.readTree(mvc.perform(get("/api/v1/me/work-items"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
    }

    private static Optional<JsonNode> approvalItem(JsonNode list, long requestId) {
        for (JsonNode item : list.get("items")) {
            if (item.get("subject").get("type").asString().equals("APPROVAL_REQUEST")
                    && item.get("subject").get("id").asLong() == requestId) return Optional.of(item);
        }
        return Optional.empty();
    }

    @Test
    void T119_pendingRequest_inApproverWork_goneAfterDecision() throws Exception {
        Setup s = activeSetup();
        long id = createChange(request(
                        s.contractId(), "[\"CARE_LEVEL\"]", "{\"careLevel\": \"REGULAR\"}", today().plusDays(3)))
                .get("approvalRequestId")
                .asLong();
        submit(id);

        JsonNode item = approvalItem(workItems(manager), id).orElseThrow();
        assertThat(item.get("flow").asString()).isEqualTo("APPROVAL");
        assertThat(item.get("steps").get(0).asString()).isEqualTo("APPROVE");
        assertThat(item.get("residentId").asLong()).isEqualTo(s.residentId());
        assertThat(item.get("title").asString()).isNotBlank();
        assertThat(approvalItem(workItems(doctor), id)).isEmpty();

        managerApproves(id);
        assertThat(approvalItem(workItems(manager), id)).isEmpty();
    }
}
