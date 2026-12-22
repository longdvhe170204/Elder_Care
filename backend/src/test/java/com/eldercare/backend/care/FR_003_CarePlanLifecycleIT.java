package com.eldercare.backend.care;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.eldercare.backend.administration.account.api.spi.*;
import com.eldercare.backend.care.internal.scheduling.service.CareDailyWork;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.dto.*;
import com.eldercare.backend.support.*;
import com.eldercare.backend.support.SwitchableUserConfig;
import com.eldercare.backend.support.fake.administration.*;
import com.eldercare.backend.support.fake.resident.*;
import java.time.Duration;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** T011: HTTP thật, quyền thật, MySQL; chỉ dùng fake nguồn do chủ module công bố. */
@AutoConfigureMockMvc
@WithMockUser
@Transactional
@org.springframework.test.context.event.RecordApplicationEvents
@Import({SwitchableUserConfig.class, FakeM15Config.class, FakeM01Config.class})
class FR_003_CarePlanLifecycleIT extends MySqlIntegrationTestBase {
    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    SwitchableUser user;

    @Autowired
    FakeResidents residents;

    @Autowired
    FakeAssignments assignments;

    @Autowired
    FakeStaffProfiles staffProfiles;

    @Autowired
    JsonMapper json;

    @Autowired
    org.springframework.beans.factory.ObjectProvider<CareDailyWork> dailyWork;

    @Autowired
    org.springframework.context.ApplicationContext context;

    @Autowired
    org.springframework.test.context.event.ApplicationEvents recorded;

    @Autowired
    com.eldercare.backend.administration.parameter.api.ParameterApi parameters;

    @Autowired
    FakeBedAllocations bedAllocations;

    @Autowired
    com.eldercare.backend.care.api.CarePlanReviewApi reviewApi;

    long residentId, taskTypeId;
    long floorAreaId;
    TestUsers.TestUser nurse, author, doctor;

    @BeforeEach
    void setup() {
        residentId = TestUsers.nextId();
        floorAreaId = TestUsers.nextId();
        bedAllocations.allocate(
                residentId,
                new BedAllocationView(TestUsers.nextId(), TestUsers.nextId(), TestUsers.nextId(), floorAreaId));
        residents.resident(residentId, "[Họ tên kiểm thử]", Gender.MALE, ResidentStatus.IN_RESIDENCE);
        var users = new TestUsers(jdbc, time);
        nurse = users.staff(Role.NURSING_STAFF);
        author = users.staff(Role.DOCTOR);
        doctor = users.staff(Role.DOCTOR);
        assignments.assign(
                nurse.staffId(),
                new AssignmentView(
                        AssignmentKind.SHIFT_MEMBER,
                        null,
                        null,
                        residentId,
                        null,
                        time.now().minus(Duration.ofDays(1)),
                        null));
        user.set(author.user());
        taskTypeId = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO catalog_item(id,catalog_type,module,name,status,attributes) VALUES(?,'M04.TASK_TYPE','M04',?,'ACTIVE',?)",
                taskTypeId,
                "Loại kiểm thử " + taskTypeId,
                "{\"group\":\"OTHER\",\"professional\":false,\"resultType\":\"PERFORMED\",\"defaultRole\":\"CAREGIVER\",\"defaultImportance\":\"NORMAL\",\"billable\":false,\"certificates\":[]}");
    }

    private MockHttpServletRequestBuilder write(MockHttpServletRequestBuilder request, String body) {
        return request.header("Idempotency-Key", "plan-" + TestUsers.nextId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private String items() {
        return items(null);
    }

    /** Một mục; {@code id} là mã mục của kế hoạch đang mở để sửa (giữ gốc), null là mục mới. */
    private String items(Long id) {
        return "[{" + (id == null ? "" : "\"id\":" + id + ",") + "\"taskTypeId\":" + taskTypeId
                + ",\"content\":\"Nội dung kiểm thử\",\"frequencyType\":\"ONCE_PER_SHIFT\",\"performerRole\":\"CAREGIVER\",\"resultType\":\"PERFORMED\",\"importance\":\"NORMAL\",\"billable\":false}]";
    }

    private org.springframework.test.web.servlet.ResultActions saveRequest(Long basePlanId, String items)
            throws Exception {
        return mvc.perform(write(
                put("/api/v1/residents/" + residentId + "/care-plan"),
                "{\"basePlanId\":" + basePlanId + ",\"items\":" + items + "}"));
    }

    /** Q-477: Bác sĩ sửa thẳng kế hoạch đang mở ({@code basePlanId}, null khi chưa có) rồi Lưu một lần. */
    private long save(Long basePlanId) throws Exception {
        var result = saveRequest(basePlanId, items()).andExpect(status().isOk()).andReturn();
        return json.readTree(result.getResponse().getContentAsString())
                .get("id")
                .asLong();
    }

    /** Kế hoạch Hiệu lực đầu tiên của người cao tuổi, lưu qua API. */
    private long effectivePlan() throws Exception {
        return save(null);
    }

    private long itemOf(long planId) {
        return jdbc.queryForObject(
                "SELECT id FROM care_plan_item WHERE care_plan_id=? AND kind='TASK' AND active", Long.class, planId);
    }

    private String column(String name, long id) {
        return jdbc.queryForObject("SELECT " + name + " FROM care_plan WHERE id=?", String.class, id);
    }

    private int plans() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM care_plan WHERE resident_id=?", Integer.class, residentId);
    }

    private com.eldercare.backend.care.internal.careplan.service.CarePlanActivation activation() {
        return context.getBean(com.eldercare.backend.care.internal.careplan.service.CarePlanActivation.class);
    }

    @Test
    void Q477_onlyDoctorSavesAndNurseOnlyReads() throws Exception {
        user.set(nurse.user());
        saveRequest(null, items()).andExpect(status().isForbidden());
        assertThat(plans()).isZero();

        user.set(doctor.user());
        long id = save(null);
        assertThat(column("status", id)).isEqualTo("EFFECTIVE");
        user.set(nurse.user());
        mvc.perform(get("/api/v1/care-plans/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowedCommands").isEmpty());
    }

    @Test
    void Q477_emptyPlanAndUnknownItemAreRejected() throws Exception {
        saveRequest(null, "[]")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("EMPTY_PLAN"));
        assertThat(plans()).isZero();
        long current = save(null);
        saveRequest(current, items(TestUsers.nextId())).andExpect(status().isUnprocessableContent());
        assertThat(plans()).isEqualTo(1);
    }

    @Test
    void Q477_savingOnAPlanChangedSinceOpeningIsRejected() throws Exception {
        long first = save(null);
        // Người khác đã lưu từ khi mở: phải tải lại
        saveRequest(null, items())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("PLAN_CHANGED"));
        long second = save(first);
        saveRequest(first, items())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("PLAN_CHANGED"));
        save(second);
    }

    @Test
    void Q477_firstSaveTakesEffectToday() throws Exception {
        long id = save(null);
        assertThat(column("status", id)).isEqualTo("EFFECTIVE");
        assertThat(column("approved_by", id)).isEqualTo(Long.toString(author.accountId()));
        assertThat(column("effective_from", id)).isEqualTo(time.today().toString());
        assertThat(column("self_approved", id)).isEqualTo("0");
        mvc.perform(get("/api/v1/residents/" + residentId + "/care-plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].noEffectivePlan").value(false));
        assertThat(recorded.stream(com.eldercare.backend.care.api.events.CarePlanChanged.class)
                        .filter(e -> e.residentId() == residentId))
                .hasSize(1);
    }

    @Test
    void Q477_editStartsTomorrowKeepsCurrentPlanAndItemLineage() throws Exception {
        long current = save(null);
        long item = itemOf(current);
        var result =
                saveRequest(current, items(item)).andExpect(status().isOk()).andReturn();
        long revision = json.readTree(result.getResponse().getContentAsString())
                .get("id")
                .asLong();
        assertThat(column("status", revision)).isEqualTo("PENDING_EFFECT");
        assertThat(column("effective_from", revision))
                .isEqualTo(time.today().plusDays(1).toString());
        assertThat(column("previous_plan_id", revision)).isEqualTo(Long.toString(current));
        assertThat(column("status", current)).isEqualTo("EFFECTIVE");
        assertThat(jdbc.queryForObject(
                        "SELECT source_item_id FROM care_plan_item WHERE care_plan_id=? AND active",
                        Long.class,
                        revision))
                .isEqualTo(item);
    }

    @Test
    void Q447_editTakesOverAtMidnightAndKeepsPeriodValid() throws Exception {
        long current = save(null);
        long revision = save(current);
        activation().run(time.today().plusDays(1), time.now());
        assertThat(column("status", current)).isEqualTo("EXPIRED");
        assertThat(column("effective_to", current)).isEqualTo(time.today().toString());
        assertThat(column("status", revision)).isEqualTo("EFFECTIVE");
    }

    @Test
    void Q477_secondSaveSameDayReplacesThePendingOne() throws Exception {
        long current = save(null);
        long first = save(current);
        long second = save(first);
        assertThat(column("previous_plan_id", second)).isEqualTo(Long.toString(first));
        assertThat(column("status", first)).isEqualTo("CANCELLED");
        assertThat(column("end_reason", first)).isEqualTo("SUPERSEDED");
        assertThat(column("status", second)).isEqualTo("PENDING_EFFECT");
    }

    @Test
    void Q447_saveCancelsStalePendingEffectEvenWithoutEffective() throws Exception {
        var now = java.time.LocalDateTime.ofInstant(time.now(), BusinessTime.ZONE);
        jdbc.update(
                "INSERT INTO care_plan(resident_id,revision,status,effective_from,created_by,created_at,approved_by,approved_at)"
                        + " VALUES(?,1,'PENDING_EFFECT',?,?,?,?,?)",
                residentId,
                time.today().plusDays(30),
                nurse.accountId(),
                now,
                doctor.accountId(),
                now);
        long stale = jdbc.queryForObject(
                "SELECT id FROM care_plan WHERE resident_id=? AND revision=1", Long.class, residentId);
        long id = save(stale);
        assertThat(column("status", id)).isEqualTo("EFFECTIVE");
        assertThat(column("effective_from", id)).isEqualTo(time.today().toString());
        assertThat(column("status", stale)).isEqualTo("CANCELLED");
    }

    @Test
    void Q477_draftCommandsAreGone() throws Exception {
        long id = save(null);
        mvc.perform(write(post("/api/v1/residents/" + residentId + "/care-plans"), "{}"))
                .andExpect(status().is4xxClientError());
        mvc.perform(write(put("/api/v1/care-plans/" + id + "/items").header("If-Match", "\"0\""), items()))
                .andExpect(status().is4xxClientError());
        for (String command :
                java.util.List.of("issue", "cancel", "submit", "retract", "approve", "return", "withdraw-approval"))
            mvc.perform(write(post("/api/v1/care-plans/" + id + "/" + command), "{\"reason\":\"Kiểm thử\"}"))
                    .andExpect(status().is4xxClientError());
        assertThat(plans()).isEqualTo(1);
        assertThat(column("status", id)).isEqualTo("EFFECTIVE");
    }

    private org.springframework.test.web.servlet.ResultActions dismiss(String body) throws Exception {
        return mvc.perform(write(post("/api/v1/residents/" + residentId + "/care-plan-reviews/dismiss"), body));
    }

    @Test
    void Q448_dismissNeedsReasonClosesOpenReviewsThenNothingLeft() throws Exception {
        reviewApi.fallIncidentRecorded(residentId, TestUsers.nextId());

        dismiss("{}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("REASON_REQUIRED"));
        dismiss("{\"reason\":\"Đã xem, kế hoạch hiện hành vẫn phù hợp\"}").andExpect(status().isOk());
        dismiss("{\"reason\":\"Lần hai\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("NO_OPEN_REVIEW"));
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM audit_log WHERE action = 'CARE_PLAN_REVIEW_DISMISSED' AND entity_id = ?",
                        Integer.class,
                        residentId))
                .isEqualTo(1);
    }

    @Test
    void Q448_savedPlanAfterRaiseClosesReview() throws Exception {
        reviewApi.fallIncidentRecorded(residentId, TestUsers.nextId());

        effectivePlan();

        dismiss("{\"reason\":\"Không còn gì để xem\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("NO_OPEN_REVIEW"));
    }

    @Test
    void Q448_dismissOutsideScopeForbidden() throws Exception {
        reviewApi.fallIncidentRecorded(residentId, TestUsers.nextId());
        user.set(new TestUsers(jdbc, time).staff(Role.NURSING_STAFF).user());

        // Ngoài phạm vi: không lộ hồ sơ, như các lệnh khác
        dismiss("{\"reason\":\"Không thuộc phạm vi\"}").andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM reminder_marker WHERE kind = 'M04.CARE_PLAN_REVIEW_DISMISSED' AND entity_id = ?",
                        Integer.class,
                        residentId))
                .isZero();
    }

    private org.springframework.test.web.servlet.ResultActions queue() throws Exception {
        return mvc.perform(get("/api/v1/care-plan-reviews/queue")).andExpect(status().isOk());
    }

    private String row() {
        return "$[?(@.residentId==" + residentId + ")]";
    }

    @Test
    void Q448_fallPutsResidentInQueueUntilPlanIsSaved() throws Exception {
        long incident = TestUsers.nextId();
        long missingResident = TestUsers.nextId();
        reviewApi.fallIncidentRecorded(residentId, incident);
        jdbc.update(
                "INSERT INTO reminder_marker (kind, entity_type, entity_id, marker, marked_at, details)"
                        + " SELECT kind, entity_type, ?, marker, marked_at, details FROM reminder_marker"
                        + " WHERE kind='M04.CARE_PLAN_REVIEW_RAISED' AND entity_id=?",
                missingResident,
                residentId);

        queue().andExpect(
                        jsonPath("$[?(@.residentId==" + missingResident + ")]").isEmpty())
                .andExpect(jsonPath(row() + ".reasons[0].source").value("M05.INCIDENT"))
                .andExpect(jsonPath(row() + ".reasons[0].reference").value(Long.toString(incident)))
                .andExpect(jsonPath(row() + ".profileCode").value("NCT-2026-" + residentId));
        mvc.perform(get("/api/v1/residents/" + residentId + "/care-plan-reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].source").value("M05.INCIDENT"));

        save(null);

        queue().andExpect(jsonPath(row()).isEmpty());
        mvc.perform(get("/api/v1/residents/" + residentId + "/care-plan-reviews"))
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void Q448_queueHidesResidentsOutsideScope() throws Exception {
        reviewApi.fallIncidentRecorded(residentId, TestUsers.nextId());
        user.set(new TestUsers(jdbc, time).staff(Role.NURSING_STAFF).user());

        queue().andExpect(jsonPath(row()).isEmpty());
    }

    @Test
    void Q450_savedRevisionTakesReasonFromOpenReviews() throws Exception {
        long current = effectivePlan();
        reviewApi.fallIncidentRecorded(residentId, TestUsers.nextId());

        long revision = save(current);

        assertThat(column("status", revision)).isEqualTo("PENDING_EFFECT");
        assertThat(column("change_reason", revision)).startsWith("Theo sự cố ngã ngày ");
    }

    @Test
    void Q451_recentSavesIncludeEffectivePendingSupersededAndExpiredVersions() throws Exception {
        String approverName = "[Bác sĩ kiểm thử]";
        staffProfiles.name(author.staffId(), approverName);
        long original = effectivePlan();
        var approved = get("/api/v1/care-plan-reviews/approved");
        mvc.perform(approved)
                .andExpect(status().isOk())
                .andExpect(jsonPath(row() + ".planId").value(org.hamcrest.Matchers.contains((int) original)))
                .andExpect(jsonPath(row() + ".fullName").value(org.hamcrest.Matchers.contains("[Họ tên kiểm thử]")))
                .andExpect(jsonPath(row() + ".profileCode")
                        .value(org.hamcrest.Matchers.contains("NCT-2026-" + residentId)))
                .andExpect(jsonPath(row() + ".status").value(org.hamcrest.Matchers.contains("EFFECTIVE")))
                .andExpect(jsonPath(row() + ".approvedBy").value(org.hamcrest.Matchers.contains(approverName)))
                .andExpect(jsonPath(row() + ".approvedAt")
                        .value(org.hamcrest.Matchers.contains(
                                org.hamcrest.Matchers.not(org.hamcrest.Matchers.blankOrNullString()))))
                .andExpect(jsonPath(row() + ".effectiveFrom")
                        .value(org.hamcrest.Matchers.contains(time.today().toString())))
                .andExpect(jsonPath(row() + ".selfApproved").value(org.hamcrest.Matchers.contains(false)));

        long superseded = save(original);
        long current = save(superseded);

        mvc.perform(approved)
                .andExpect(status().isOk())
                .andExpect(jsonPath(row() + ".planId")
                        .value(org.hamcrest.Matchers.contains((int) current, (int) superseded, (int) original)))
                .andExpect(jsonPath(row() + ".status")
                        .value(org.hamcrest.Matchers.contains("PENDING_EFFECT", "CANCELLED", "EFFECTIVE")));

        activation().run(time.today().plusDays(1), time.now());
        mvc.perform(approved)
                .andExpect(status().isOk())
                .andExpect(jsonPath(row() + ".status")
                        .value(org.hamcrest.Matchers.contains("EFFECTIVE", "CANCELLED", "EXPIRED")));
    }

    @Test
    void Q451_approvedListHidesOutOfScopeAndFinalResidents() throws Exception {
        effectivePlan();
        user.set(new TestUsers(jdbc, time).staff(Role.NURSING_STAFF).user());
        mvc.perform(get("/api/v1/care-plan-reviews/approved"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(row()).isEmpty());

        user.set(doctor.user());
        residents.resident(residentId, "[Họ tên kiểm thử]", Gender.MALE, ResidentStatus.DECEASED);
        mvc.perform(get("/api/v1/care-plan-reviews/approved"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(row()).isEmpty());
    }

    @Test
    void Q451_approvedListUsesApprovalTimeAndHidesApprovalsOlderThanSevenDays() throws Exception {
        long id = effectivePlan();
        jdbc.update(
                "UPDATE care_plan SET approved_at=? WHERE id=?",
                java.time.LocalDateTime.ofInstant(time.now().minus(Duration.ofDays(8)), BusinessTime.ZONE),
                id);
        mvc.perform(get("/api/v1/care-plan-reviews/approved"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(row()).isEmpty());
    }

    private long taskType(String group) {
        long id = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO catalog_item(id,catalog_type,module,name,status,attributes) VALUES(?,'M04.TASK_TYPE','M04',?,'ACTIVE',?)",
                id,
                "Loại kiểm thử " + id,
                "{\"group\":\"" + group
                        + "\",\"professional\":false,\"resultType\":\"PERFORMED\",\"defaultRole\":\"CAREGIVER\",\"defaultImportance\":\"IMPORTANT\",\"billable\":false,\"certificates\":[]}");
        return id;
    }

    private org.springframework.test.web.servlet.ResultActions routine(String body) throws Exception {
        return mvc.perform(write(post("/api/v1/daily-routines"), body));
    }

    @Test
    void Q477_templateComesFromRoutinesWithTaskTypeAndSavesNothing() throws Exception {
        long hygiene = taskType("PERSONAL_HYGIENE");
        long medication = taskType("MEDICATION");
        user.set(new TestUsers(jdbc, time).staff(Role.NURSING_HOME_MANAGER).user());
        String name = "Vệ sinh buổi sáng kiểm thử " + hygiene;
        routine("{\"name\":\"" + name + "\",\"time\":\"06:00\",\"taskTypeId\":" + hygiene + "}")
                .andExpect(status().isCreated());
        routine("{\"name\":\"Giờ nghỉ kiểm thử " + hygiene + "\",\"time\":\"12:00\"}")
                .andExpect(status().isCreated());
        routine("{\"name\":\"Uống thuốc kiểm thử\",\"time\":\"08:00\",\"taskTypeId\":" + medication + "}")
                .andExpect(status().isUnprocessableContent());
        mvc.perform(get("/api/v1/daily-routines"))
                .andExpect(jsonPath("$[?(@.name=='" + name + "')].taskTypeId")
                        .value(org.hamcrest.Matchers.contains((int) hygiene)));

        user.set(author.user());
        mvc.perform(get("/api/v1/residents/" + residentId + "/care-plan-template"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.content=='" + name + "')].times[0]")
                        .value(org.hamcrest.Matchers.contains(org.hamcrest.Matchers.startsWith("06:00"))))
                .andExpect(jsonPath("$[?(@.content=='" + name + "')].performerRole")
                        .value(org.hamcrest.Matchers.contains("CAREGIVER")))
                .andExpect(jsonPath("$[?(@.content=='" + name + "')].importance")
                        .value(org.hamcrest.Matchers.contains("IMPORTANT")))
                .andExpect(jsonPath("$[?(@.content=='Giờ nghỉ kiểm thử " + hygiene + "')]")
                        .isEmpty());
        assertThat(plans()).isZero();
    }

    @Test
    void Q499_templateOnlyHasRoutinesForResidentCareLevel() throws Exception {
        long hygiene = taskType("PERSONAL_HYGIENE");
        user.set(new TestUsers(jdbc, time).staff(Role.NURSING_HOME_MANAGER).user());
        String special = "Xoay trở kiểm thử " + hygiene;
        String all = "Tắm kiểm thử " + hygiene;
        routine("{\"name\":\"" + special + "\",\"time\":\"07:00\",\"taskTypeId\":" + hygiene
                        + ",\"careLevels\":[\"SPECIAL\"]}")
                .andExpect(status().isCreated());
        // Đủ ba mức là mọi mức
        routine("{\"name\":\"" + all + "\",\"time\":\"08:00\",\"taskTypeId\":" + hygiene
                        + ",\"careLevels\":[\"BASIC\",\"REGULAR\",\"SPECIAL\"]}")
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/daily-routines"))
                .andExpect(jsonPath("$[?(@.name=='" + special + "')].careLevels[0]")
                        .value(org.hamcrest.Matchers.contains("SPECIAL")))
                .andExpect(jsonPath("$[?(@.name=='" + all + "')].careLevels[0]").isEmpty());
        ResidentHistoryRows.insertCareLevel(
                jdbc,
                residentId,
                "REGULAR",
                time.startOfDay(time.today().minusDays(1)),
                "ASSESSMENT",
                TestUsers.nextId(),
                author.staffId());

        user.set(author.user());
        mvc.perform(get("/api/v1/residents/" + residentId + "/care-plan-template"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.content=='" + all + "')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.content=='" + special + "')]").isEmpty());
        mvc.perform(get("/api/v1/residents/" + residentId + "/care-plan-linked-schedule"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.careLevelTasks[?(@.name=='" + special + "')]")
                        .isEmpty());
    }

    /** Q-571: việc riêng của mức có ngay trong kế hoạch, kể cả khi Bác sĩ chưa lập gì; không chép vào mẫu. */
    @Test
    void Q571_careLevelTasksArePartOfThePlanWithoutDoctorSaving() throws Exception {
        long hygiene = taskType("PERSONAL_HYGIENE");
        user.set(new TestUsers(jdbc, time).staff(Role.NURSING_HOME_MANAGER).user());
        String own = "Hỗ trợ thay đồ kiểm thử " + hygiene;
        routine("{\"name\":\"" + own + "\",\"time\":\"06:30\",\"taskTypeId\":" + hygiene
                        + ",\"careLevels\":[\"REGULAR\"]}")
                .andExpect(status().isCreated());
        ResidentHistoryRows.insertCareLevel(
                jdbc,
                residentId,
                "REGULAR",
                time.startOfDay(time.today().minusDays(1)),
                "ASSESSMENT",
                TestUsers.nextId(),
                author.staffId());

        user.set(author.user());
        mvc.perform(get("/api/v1/residents/" + residentId + "/care-plan-template"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.content=='" + own + "')]").isEmpty());
        var mine = "$.careLevelTasks[?(@.name=='" + own + "')]";
        mvc.perform(get("/api/v1/residents/" + residentId + "/care-plan-linked-schedule"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(mine + ".time").value(org.hamcrest.Matchers.contains("06:30")))
                .andExpect(jsonPath(mine + ".performerRole").value(org.hamcrest.Matchers.contains("CAREGIVER")))
                .andExpect(jsonPath(mine + ".effectiveFrom")
                        .value(org.hamcrest.Matchers.contains(
                                time.today().plusDays(1).toString())));
        effectivePlan();
        mvc.perform(get("/api/v1/residents/" + residentId + "/care-plan-linked-schedule"))
                .andExpect(jsonPath(mine).isNotEmpty());
    }

    @Test
    void Q450_revisionWithoutOpenReviewsNeedsNoReason() throws Exception {
        long revision = save(effectivePlan());

        assertThat(column("status", revision)).isEqualTo("PENDING_EFFECT");
        assertThat(column("change_reason", revision)).isNull();
    }
}
