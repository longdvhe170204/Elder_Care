package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.admission.api.dto.PostDeathItemCode;
import com.eldercare.backend.admission.api.dto.PostDeathItemStatus;
import com.eldercare.backend.support.TestUsers.TestUser;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import tools.jackson.databind.JsonNode;

/**
 * 000 FR-075b (BF-10 qua đời, Q-542): người cao tuổi đã mất mà danh sách việc sau qua đời còn mục Chưa hoàn thành hiện ở
 * "Việc của tôi" (GET /me/work-items) của đúng vai trò, luồng POST_DEATH, đối tượng DEATH_RECORD; xong hết thì không còn.
 */
@AutoConfigureMockMvc
@WithMockUser
class PostDeathWorkItemsIT extends DeathTestBase {

    private JsonNode itemOf(TestUser who, long residentId) throws Exception {
        JsonNode body = json(getAs(who, "/api/v1/me/work-items").andExpect(status().isOk()));
        for (JsonNode item : body.get("items")) {
            if ("POST_DEATH".equals(item.get("flow").asString())
                    && item.get("residentId").asLong() == residentId) {
                return item;
            }
        }
        return null;
    }

    private static List<String> steps(JsonNode item) {
        var steps = new ArrayList<String>();
        item.get("steps").forEach(s -> steps.add(s.asString()));
        return steps;
    }

    @Test
    void FR_075b_unfinishedPostDeathItems_showForTheirRoles_untilDone() throws Exception {
        long residentId = inResidence();
        allItems(residentId, PostDeathItemStatus.COMPLETED);
        item(PostDeathItemCode.BELONGINGS).status(residentId, PostDeathItemStatus.NOT_COMPLETED);
        item(PostDeathItemCode.SETTLEMENT).status(residentId, PostDeathItemStatus.NOT_COMPLETED);
        doctorRecordsDeath(residentId, null);

        JsonNode office = itemOf(this.office, residentId);
        assertThat(office).isNotNull();
        assertThat(office.get("subject").get("type").asString()).isEqualTo("DEATH_RECORD");
        assertThat(steps(office)).containsExactly("ENDING_BELONGINGS");
        assertThat(steps(itemOf(accountant, residentId))).containsExactly("ENDING_SETTLEMENT");

        allItems(residentId, PostDeathItemStatus.COMPLETED);
        assertThat(itemOf(this.office, residentId)).isNull();
        assertThat(itemOf(accountant, residentId)).isNull();
    }
}
