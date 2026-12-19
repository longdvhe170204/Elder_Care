package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.internal.assessment.domain.AssessmentType;
import com.eldercare.backend.support.TestUsers.TestUser;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * FR-043j sửa theo Q-564 (D chốt 2026-12-19, thay Q-561): đổi mức chỉ do gia đình đề nghị hoặc Hành chính lập tại quầy;
 * Bác sĩ không lập. Tăng hay hạ đều chờ Bác sĩ đánh giá lại sau lúc lập yêu cầu; trùng mức đề nghị thì Hành chính hoàn
 * thiện; khác thì gia đình chọn tiếp tục ({@code POST …/continue-after-assessment}) hoặc hủy. Mức trùng hợp đồng thì 409
 * {@code CARE_LEVEL_NOT_FROM_ASSESSMENT}.
 */
@AutoConfigureMockMvc
@WithMockUser
class FR_043j_CareLevelFromAssessmentIT extends ChangeTestBase {

    private ObjectNode careLevelBody(Setup s, String level) {
        return (ObjectNode) JSON.readTree("""
                {"contractId": %d, "changeTypes": ["CARE_LEVEL"], "newValue": {"careLevel": "%s"},
                 "requestedEffectiveDate": "%s", "reason": "%s"}""".formatted(s.contractId(), level, today().plusDays(3), REASON));
    }

    /**
     * Bác sĩ xác nhận một lần đánh giá lại ra {@code level} (kể cả trùng lần trước). Fixture hợp đồng để người cao tuổi còn
     * Đang tiếp nhận; có hợp đồng Hiệu lực thì thực tế đã Đang ở viện, đánh giá lại khi đó mới báo kết quả (Q-564).
     */
    private void reassess(Setup s, CareLevel level) {
        jdbc.update("UPDATE resident SET status = 'IN_RESIDENCE' WHERE id = ?", s.residentId());
        user.runAs(
                doctor.user(),
                () -> confirmed(s.residentId(), AssessmentType.REASSESSMENT, level, "Đánh giá lại theo đề nghị", null));
    }

    /** Người đại diện đã đăng nhập ở {@link #familyAsks}; tạo tài khoản một lần. */
    private TestUser representative;

    private long familyAsks(Setup s, String level) throws Exception {
        families.representative(families.relate(lastRepresentative, s.residentId()));
        representative = users.family(lastRepresentative);
        user.set(representative.user());
        return JSON.readTree(createRaw("/api/v1/residency-change-requests", careLevelBody(s, level))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString())
                .get("approvalRequestId")
                .asLong();
    }

    private String review(long id) throws Exception {
        user.set(office.user());
        return getChange(id).path("careLevelReview").asString("");
    }

    /**
     * Nội dung thông báo "Kết quả Bác sĩ đánh giá mức chăm sóc" của người cao tuổi; listener chạy sau khi giao dịch xác nhận
     * đánh giá kết thúc nên chờ tới khi có đủ {@code count} thông báo (gia đình và Hành chính).
     */
    private List<String> assessedNotices(long residentId, int count) {
        String sql = "SELECT short_content FROM notification_request WHERE event_type = 'CARE_LEVEL_ASSESSED'"
                + " AND resident_id = ? ORDER BY id";
        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(jdbc.queryForList(sql, String.class, residentId))
                        .hasSizeGreaterThanOrEqualTo(count));
        return jdbc.queryForList(sql, String.class, residentId);
    }

    private String submitConflict(long id) throws Exception {
        user.set(office.user());
        return generic(id, "submit", "{}")
                .andExpect(status().isConflict())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    @Test
    void Q564_sameLevelAsContract_409_otherLevelWaitsForTheDoctor() throws Exception {
        Setup s = activeSetup();
        user.set(office.user());
        MvcResult same = createRaw("/api/v1/residency-change-requests", careLevelBody(s, "BASIC"))
                .andExpect(status().isConflict())
                .andReturn();
        assertThat(same.getResponse().getContentAsString()).contains("CARE_LEVEL_NOT_FROM_ASSESSMENT");
        // Hành chính lập tại quầy: vẫn chờ Bác sĩ đánh giá lại, chưa gửi duyệt được
        long id = createChange(careLevelBody(s, "REGULAR"))
                .get("approvalRequestId")
                .asLong();
        assertThat(review(id)).isEqualTo("AWAITING_ASSESSMENT");
        assertThat(submitConflict(id)).contains("CARE_LEVEL_AWAITING_ASSESSMENT");
    }

    @Test
    void Q564_periodicAssessmentDiffersFromTheContract_onlyNotifiesFamilyAndOffice() throws Exception {
        Setup s = activeSetup();
        reassess(s, CareLevel.SPECIAL);
        assertThat(assessedNotices(s.residentId(), 2))
                .hasSize(2)
                .allMatch(text -> text.contains("mức Đặc biệt, khác mức trong hợp đồng (Cơ bản)"));
        // Không tự lập yêu cầu (Q-306)
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM approval_request WHERE type = 'M02.RESIDENCY_CHANGE' AND resident_id = ?",
                        Integer.class,
                        s.residentId()))
                .isZero();
    }

    @Test
    void Q564_doctorMayNotCreateARequest() throws Exception {
        Setup s = activeSetup();
        user.set(doctor.user());
        createRaw("/api/v1/residency-change-requests", careLevelBody(s, "REGULAR"))
                .andExpect(status().isForbidden());
    }

    @Test
    void Q564_familyAsks_doctorAssessesTheSameLevel_officeCompletes() throws Exception {
        Setup s = activeSetup();
        currentRoomAllows(s.contractId(), CareLevel.REGULAR);
        long id = familyAsks(s, "REGULAR");

        // Bác sĩ có việc đánh giá lại và xem được yêu cầu; Hành chính chưa có việc, chưa gửi duyệt được
        assertThat(stepsOf(workItems(doctor), id)).containsExactly("REASSESS_CARE_LEVEL");
        user.set(doctor.user());
        mvc.perform(get("/api/v1/residency-change-requests/" + id)).andExpect(status().isOk());
        assertThat(stepsOf(workItems(office), id)).isEmpty();
        assertThat(submitConflict(id)).contains("CARE_LEVEL_AWAITING_ASSESSMENT");

        reassess(s, CareLevel.REGULAR);
        assertThat(assessedNotices(s.residentId(), 2))
                .hasSize(2)
                .allMatch(text -> text.contains("mức Thường xuyên, đúng mức gia đình đề nghị"));
        assertThat(review(id)).isEqualTo("MATCHED");
        assertThat(stepsOf(workItems(doctor), id)).isEmpty();
        // D yêu cầu 2026-12-19: Bác sĩ đánh giá xong thì Hành chính có việc mở lại phiếu
        assertThat(stepsOf(workItems(office), id)).containsExactly("CARE_LEVEL_ASSESSED");
        user.set(office.user());
        generic(id, "submit", "{}").andExpect(status().isOk());
    }

    @Test
    void Q564_doctorAssessesDifferently_familyDecidesToContinue_thenOfficeSubmits() throws Exception {
        Setup s = activeSetup();
        // Gửi duyệt kiểm đủ như duyệt (D yêu cầu 2026-12-19): mức Đặc biệt cần dịch vụ chăm sóc có đơn giá
        service("CARE", "Chăm sóc đặc biệt", "SPECIAL", 9_000_000);
        currentRoomAllows(s.contractId(), CareLevel.SPECIAL);
        long id = familyAsks(s, "SPECIAL");

        // Chưa có đánh giá lại thì chưa chọn tiếp tục được
        user.set(representative.user());
        mvc.perform(post("/api/v1/residency-change-requests/" + id + "/continue-after-assessment")
                        .header("Idempotency-Key", UUID.randomUUID().toString()))
                .andExpect(status().isConflict());

        reassess(s, CareLevel.REGULAR);
        assertThat(assessedNotices(s.residentId(), 2))
                .hasSize(2)
                .allMatch(text -> text.contains("mức Thường xuyên, khác mức gia đình đề nghị (Đặc biệt)"));
        assertThat(review(id)).isEqualTo("AWAITING_FAMILY_DECISION");
        assertThat(submitConflict(id)).contains("CARE_LEVEL_AWAITING_FAMILY_DECISION");
        // Gia đình gửi trên app: chờ gia đình quyết định, không phải việc của ai trong viện
        assertThat(stepsOf(workItems(office), id)).isEmpty();
        assertThat(stepsOf(workItems(doctor), id)).isEmpty();

        user.set(representative.user());
        JsonNode continued =
                JSON.readTree(mvc.perform(post("/api/v1/residency-change-requests/" + id + "/continue-after-assessment")
                                .header("Idempotency-Key", UUID.randomUUID().toString()))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString());
        assertThat(continued.get("careLevelReview").asString()).isEqualTo("CONTINUED");
        assertThat(stepsOf(workItems(office), id)).containsExactly("COMPLETE_CHANGE_REQUEST");
        user.set(office.user());
        generic(id, "submit", "{}").andExpect(status().isOk());
    }

    @Test
    void Q564_newerReassessmentAfterContinuing_needsANewDecision() throws Exception {
        Setup s = activeSetup();
        long id = familyAsks(s, "SPECIAL");
        reassess(s, CareLevel.REGULAR);
        user.set(representative.user());
        mvc.perform(post("/api/v1/residency-change-requests/" + id + "/continue-after-assessment")
                        .header("Idempotency-Key", UUID.randomUUID().toString()))
                .andExpect(status().isOk());
        assertThat(review(id)).isEqualTo("CONTINUED");

        // Bác sĩ đánh giá lại lần nữa, vẫn khác mức đề nghị: gia đình quyết định lại; yêu cầu không bị thay thế
        reassess(s, CareLevel.BASIC);
        assertThat(review(id)).isEqualTo("AWAITING_FAMILY_DECISION");
        assertThat(requestStatus(id)).isEqualTo("DRAFT");
    }

    private JsonNode workItems(TestUser who) throws Exception {
        user.set(who.user());
        return JSON.readTree(mvc.perform(get("/api/v1/me/work-items"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
    }

    /** Bước của việc thuộc yêu cầu {@code id} (dữ liệu của test khác vẫn còn trong schema test). */
    private static List<String> stepsOf(JsonNode list, long id) {
        var result = new ArrayList<String>();
        for (JsonNode item : list.get("items")) {
            if ("RESIDENCY_CHANGE_REQUEST"
                            .equals(item.get("subject").get("type").asString())
                    && item.get("subject").get("id").asLong() == id) {
                item.get("steps").forEach(step -> result.add(step.asString()));
            }
        }
        return result;
    }
}
