package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.admission.api.dto.ContractStatus;
import com.eldercare.backend.admission.api.dto.DepositStatus;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import com.eldercare.backend.support.TestUsers.TestUser;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 000 T115 (FR-073 → FR-076): "Việc của tôi" tính tại lúc xem từ điều kiện tiếp nhận BF-01; mỗi bước chỉ vào danh sách của
 * người làm được bước đó. Hành chính, Kế toán thấy lượt đăng ký; Bác sĩ không xem được lượt đăng ký nên thấy người cao
 * tuổi. Điều kiện (a) do 001, (d), (f) do bản giả {@code otherModules} (mặc định đạt), hợp đồng, cọc là bản giả của 004.
 */
@AutoConfigureMockMvc
@WithMockUser
class WorkItemsIT extends M02TestBase {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    MockMvc mvc;

    private long application(long residentId) throws Exception {
        user.set(office.user());
        mvc.perform(post("/api/v1/admission-applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody(residentId)))
                .andExpect(status().isCreated());
        return applicationIdOf(residentId);
    }

    private JsonNode workItems(TestUser who) throws Exception {
        user.set(who.user());
        return JSON.readTree(mvc.perform(get("/api/v1/me/work-items"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
    }

    /** Việc của người cao tuổi {@code residentId} trong danh sách (dữ liệu của test khác vẫn còn trong schema test). */
    private static Optional<JsonNode> itemOf(JsonNode list, long residentId) {
        for (JsonNode item : list.get("items")) {
            if (item.get("residentId").asLong() == residentId) return Optional.of(item);
        }
        return Optional.empty();
    }

    private static List<String> steps(JsonNode item) {
        var result = new ArrayList<String>();
        item.get("steps").forEach(s -> result.add(s.asString()));
        return result;
    }

    @Test
    void T115_office_seesApplicationWithContractStep_notAssessment() throws Exception {
        long residentId = admissionResident();
        long applicationId = application(residentId);

        JsonNode list = workItems(office);

        JsonNode item = itemOf(list, residentId).orElseThrow();
        assertThat(item.get("flow").asString()).isEqualTo("ADMISSION");
        assertThat(item.get("subject").get("type").asString()).isEqualTo("ADMISSION_APPLICATION");
        assertThat(item.get("subject").get("id").asLong()).isEqualTo(applicationId);
        assertThat(item.get("title").asString()).contains("·");
        assertThat(steps(item)).contains("CONTRACT").doesNotContain("ASSESSMENT", "DEPOSIT", "COMPLETE_ADMISSION");
        assertThat(list.get("total").asInt()).isEqualTo(list.get("items").size());
    }

    @Test
    void T115_accountant_seesDepositStep_onlyWhileActiveContractNotSatisfied() throws Exception {
        long residentId = admissionResident();
        application(residentId);
        long contractId = contracts.contract(
                residentId, ContractStatus.ACTIVE, ResidenceType.LONG_TERM_RESIDENTIAL, CareLevel.BASIC, today());
        deposits.status(contractId, DepositStatus.NOT_SATISFIED);
        TestUser accountant = users.staff(Role.ACCOUNTANT);

        JsonNode item = itemOf(workItems(accountant), residentId).orElseThrow();
        assertThat(steps(item)).containsExactly("DEPOSIT");
        // Q-485: Kế toán không xem lượt đăng ký, việc trỏ về người cao tuổi
        assertThat(item.get("subject").get("type").asString()).isEqualTo("RESIDENT");

        deposits.status(contractId, DepositStatus.SATISFIED);
        assertThat(itemOf(workItems(accountant), residentId)).isEmpty();
    }

    @Test
    void T115_doctor_seesResidentWaitingForAssessment() throws Exception {
        long residentId = admissionResident();
        application(residentId);

        JsonNode item = itemOf(workItems(doctor), residentId).orElseThrow();

        assertThat(item.get("subject").get("type").asString()).isEqualTo("RESIDENT");
        assertThat(item.get("subject").get("id").asLong()).isEqualTo(residentId);
        assertThat(steps(item)).containsExactly("ASSESSMENT");
    }

    @Test
    void T115_allConditionsMet_officeSeesCompleteAdmission_doctorNothing() throws Exception {
        long residentId = admissionResident();
        application(residentId);
        readyToAdmit(residentId);

        assertThat(steps(itemOf(workItems(office), residentId).orElseThrow())).containsExactly("COMPLETE_ADMISSION");
        assertThat(itemOf(workItems(doctor), residentId)).isEmpty();
    }

    // kiểm thử BF-01 2026-12-10: hợp đồng đã ký nhưng chưa tới ngày bắt đầu thì không còn việc hợp đồng, chưa Hoàn tất
    @Test
    void T115_activeContractStartsLater_noContractStep_untilStartDate() throws Exception {
        long residentId = admissionResident();
        application(residentId);
        confirmedAssessment(residentId, CareLevel.BASIC);
        contracts.active(residentId, CareLevel.BASIC, today().plusDays(4));

        assertThat(itemOf(workItems(office), residentId)).isEmpty();
    }

    @Test
    void T115_sortedByPriorityThenSince() throws Exception {
        long first = admissionResident();
        application(first);
        long second = admissionResident();
        application(second);

        JsonNode items = workItems(office).get("items");

        for (int i = 1; i < items.size(); i++) {
            var priorities = java.util.List.of("CRITICAL", "HIGH", "MEDIUM", "NORMAL");
            int previous = priorities.indexOf(items.get(i - 1).get("priority").asString());
            int current = priorities.indexOf(items.get(i).get("priority").asString());
            assertThat(previous).isBetween(0, current);
            if (previous == current) {
                assertThat(items.get(i - 1).get("since").asString())
                        .isLessThanOrEqualTo(items.get(i).get("since").asString());
            }
        }
    }

    @Test
    void T115_familyAccount_forbidden() throws Exception {
        TestUser family = users.family(com.eldercare.backend.support.TestUsers.nextId());
        user.set(family.user());

        mvc.perform(get("/api/v1/me/work-items")).andExpect(status().isForbidden());
    }
}
