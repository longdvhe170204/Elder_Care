package com.eldercare.backend.care;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.eldercare.backend.administration.account.api.spi.*;
import com.eldercare.backend.admission.api.dto.AttendanceScheduleView;
import com.eldercare.backend.care.api.spi.ShiftStaffPort.*;
import com.eldercare.backend.care.api.spi.TaskSourcePort.*;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.dto.*;
import com.eldercare.backend.support.*;
import com.eldercare.backend.support.SwitchableUserConfig;
import com.eldercare.backend.support.fake.administration.*;
import com.eldercare.backend.support.fake.admission.*;
import com.eldercare.backend.support.fake.care.*;
import com.eldercare.backend.support.fake.resident.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.*;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** T019: HTTP thật/MySQL, nguồn fixture duy nhất do chủ interface công bố. */
@AutoConfigureMockMvc
@WithMockUser
@Transactional
@org.springframework.test.context.event.RecordApplicationEvents
@Import({SwitchableUserConfig.class, FakeM15Config.class, FakeM01Config.class, FakeM04Config.class, FakeM02Config.class
})
class BR_18_ShiftTaskPlanningIT extends MySqlIntegrationTestBase {
    @Autowired
    org.springframework.context.ApplicationContext context;

    @Autowired
    org.springframework.test.context.event.ApplicationEvents recorded;

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    com.eldercare.backend.common.time.TestClockControl clock;

    @Autowired
    SwitchableUser user;

    @Autowired
    FakeResidents residents;

    @Autowired
    FakeContracts contracts;

    @Autowired
    FakeAssignments assignments;

    @Autowired
    FakeBedAllocations beds;

    @Autowired
    FakeContractSchedules schedules;

    @Autowired
    FakeShiftStaff shifts;

    @Autowired
    JsonMapper json;

    long residentId, floor, shiftId, typeId, sourceId;
    Instant planned;
    TestUsers.TestUser manager, caregiver;

    @BeforeEach
    void fixture() {
        // DailyRoutineChanged quét ca đã gửi từ hôm trước; test bean thật có thể để lại việc của ca không có trong
        // FakeShiftStaff. Đặt ngày thử sau dữ liệu đang có để cả khoảng quét chỉ gồm ca của fixture này.
        var date = time.today();
        var lastTask = jdbc.queryForObject("SELECT MAX(planned_at) FROM care_task", LocalDateTime.class);
        if (lastTask != null && !lastTask.toLocalDate().isBefore(date.minusDays(1)))
            date = lastTask.toLocalDate().plusDays(2);
        clock.setTo(date.atTime(8, 0).atZone(BusinessTime.ZONE).toInstant());
        schedules.clear();
        residentId = TestUsers.nextId();
        floor = TestUsers.nextId();
        shiftId = TestUsers.nextId();
        typeId = TestUsers.nextId();
        planned = time.now().plusSeconds(1800);
        var users = new TestUsers(jdbc, time);
        manager = users.staff(Role.FLOOR_MANAGER);
        caregiver = users.staff(Role.CAREGIVER);
        user.set(manager.user());
        assignments.assign(
                manager.staffId(),
                new AssignmentView(
                        AssignmentKind.FLOOR_MANAGER,
                        floor,
                        null,
                        null,
                        null,
                        time.now().minusSeconds(86400),
                        null));
        residents.resident(residentId, "[Họ tên kiểm thử]", Gender.MALE, ResidentStatus.IN_RESIDENCE);
        contracts.period(
                residentId,
                new ResidenceTypePeriod(
                        ResidenceType.LONG_TERM_RESIDENTIAL, time.today().minusDays(1), Optional.empty()));
        beds.allocate(
                residentId, new BedAllocationView(TestUsers.nextId(), TestUsers.nextId(), TestUsers.nextId(), floor));
        shifts.shift(new ShiftView(
                shiftId, floor, time.now().minusSeconds(3600), time.now().plusSeconds(14400), true));
        shifts.assignments(
                residentId, shiftId, List.of(new CareAssignmentView(caregiver.staffId(), Role.CAREGIVER, true)));
        shifts.members(shiftId, List.of(new ShiftMemberView(caregiver.staffId(), Role.CAREGIVER)));
        shifts.onShift(caregiver.staffId(), planned, true);
        shifts.qualified(
                caregiver.staffId(), Set.of(), planned.atZone(BusinessTime.ZONE).toLocalDate(), true);
        jdbc.update(
                "INSERT INTO catalog_item(id,catalog_type,module,name,status,attributes) VALUES(?,'M04.TASK_TYPE','M04',?,'ACTIVE',?)",
                typeId,
                "Loại kiểm thử " + typeId,
                "{\"group\":\"OTHER\",\"professional\":false,\"resultType\":\"PERFORMED\",\"defaultRole\":\"CAREGIVER\",\"defaultImportance\":\"NORMAL\",\"billable\":false,\"certificates\":[]}");
        // 011 T042: căn cứ là mục kế hoạch chăm sóc Hiệu lực (nguồn thật của 005), không còn bản giả MEAL.
        sourceId =
                effectiveItem(1, time.today(), planned.atZone(BusinessTime.ZONE).toLocalTime());
    }

    @AfterEach
    void restoreClock() {
        clock.reset();
    }

    String row(long resident, long source, Instant at) {
        return "{\"residentId\":" + resident + ",\"taskTypeId\":" + typeId
                + ",\"basis\":{\"type\":\"CARE_PLAN_ITEM\",\"id\":"
                + source + "},\"content\":\"Nội dung kiểm thử\",\"plannedAt\":\"" + at
                + "\",\"windowBeforeMinutes\":15,\"windowAfterMinutes\":15,\"importance\":\"NORMAL\",\"performerId\":"
                + caregiver.staffId() + ",\"shared\":false}";
    }

    ResultActions plan(String body) throws Exception {
        return mvc.perform(post("/api/v1/shifts/" + shiftId + "/care-tasks/plan")
                .header("Idempotency-Key", "task-" + TestUsers.nextId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    long create() throws Exception {
        var result = plan("[" + row(residentId, sourceId, planned) + "]")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].status").value("NOT_YET_DUE"))
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString())
                .get(0)
                .get("id")
                .asLong();
    }

    @Test
    void BR_18_validBatchPersistsAndCanBeRead() throws Exception {
        long id = create();
        mvc.perform(get("/api/v1/care-tasks/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.residentId").value(residentId))
                .andExpect(jsonPath("$.basis.id").value(sourceId));
        mvc.perform(get("/api/v1/shifts/" + shiftId + "/care-tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM audit_log WHERE entity_type='M04.TASK' AND entity_id=?",
                        Integer.class,
                        Long.toString(id)))
                .isPositive();
    }

    @Test
    void Q_444_shiftLeadNurseCannotPlanShiftTasks() throws Exception {
        var nurse = new TestUsers(jdbc, time).staff(Role.NURSING_STAFF);
        shifts.shiftLead(shiftId, nurse.staffId());
        assignments.assign(
                nurse.staffId(),
                new AssignmentView(
                        AssignmentKind.SHIFT_LEAD,
                        floor,
                        null,
                        null,
                        shiftId,
                        time.now().minusSeconds(3600),
                        time.now().plusSeconds(14400)));
        user.set(nurse.user());
        plan("[" + row(residentId, sourceId, planned) + "]").andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM care_task WHERE shift_id=?", Integer.class, shiftId))
                .isZero();
    }

    @Test
    void DBR_12_duplicateBasisRejectedAndCancelledTaskCanBeReplanned() throws Exception {
        long id = create();
        plan("[" + row(residentId, sourceId, planned) + "]").andExpect(status().isConflict());
        mvc.perform(post("/api/v1/care-tasks/" + id + "/cancel")
                        .header("Idempotency-Key", "cancel-" + TestUsers.nextId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Điều chỉnh công việc\"}"))
                .andExpect(status().isOk());
        plan("[" + row(residentId, sourceId, planned) + "]").andExpect(status().isCreated());
    }

    @Test
    void Q452_sourceDataOffersOnlyOccurrencesOfThePlanEffectiveOnEachDate() throws Exception {
        var today = time.today();
        var tomorrow = today.plusDays(1);
        var starts = today.atTime(20, 0).atZone(BusinessTime.ZONE).toInstant();
        var ends = tomorrow.atTime(12, 0).atZone(BusinessTime.ZONE).toInstant();
        shifts.shift(new ShiftView(shiftId, floor, starts, ends, true));
        jdbc.update(
                "UPDATE care_plan SET status='EXPIRED',effective_to=? WHERE resident_id=? AND revision=1",
                today,
                residentId);
        var hour = LocalTime.of(6, 30);
        long tomorrowItem = effectiveItem(2, tomorrow, hour);
        var tomorrowAt = tomorrow.atTime(hour).atZone(BusinessTime.ZONE).toInstant();

        mvc.perform(get("/api/v1/shifts/" + shiftId + "/source-data"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.residents[0].planItems.length()").value(2))
                .andExpect(jsonPath("$.residents[0].planOccurrences.length()").value(1))
                .andExpect(jsonPath("$.residents[0].planOccurrences[0].itemId").value(tomorrowItem))
                .andExpect(
                        jsonPath("$.residents[0].planOccurrences[0].plannedAt").value(tomorrowAt.toString()));
    }

    ResultActions monthCommand(String path, String body) throws Exception {
        return mvc.perform(post("/api/v1/care-tasks/week-drafts" + path)
                .header("Idempotency-Key", "week-" + TestUsers.nextId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    /** Q-475: thứ Hai của tuần chứa hôm nay. */
    LocalDate weekStart() {
        return time.today().with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    String month() {
        return "{\"floorAreaId\":" + floor + ",\"weekStart\":\"" + weekStart() + "\"}";
    }

    int countStatus(String status) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM care_task WHERE resident_id=? AND status=?", Integer.class, residentId, status);
    }

    @Test
    void Q453_monthCopyCreatesDraftsOnceHiddenFromChecklistThenPublished() throws Exception {
        monthCommand("", month())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(1));
        assertThat(countStatus("DRAFT")).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                        "SELECT performer_id FROM care_task WHERE resident_id=? AND status='DRAFT'",
                        Long.class,
                        residentId))
                .isEqualTo(caregiver.staffId());
        // Chép lại không tạo trùng
        monthCommand("", month())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(0));
        assertThat(countStatus("DRAFT")).isEqualTo(1);
        mvc.perform(get("/api/v1/care-tasks/week-drafts")
                        .param("floorAreaId", Long.toString(floor))
                        .param("weekStart", weekStart().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.residentId==" + residentId + ")]").isNotEmpty());
        // Nhân viên không thấy việc Nháp trên checklist
        user.set(caregiver.user());
        mvc.perform(get("/api/v1/checklist").param("shiftId", Long.toString(shiftId)))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.tasks[?(@.residentId==" + residentId + ")]").isEmpty());
        user.set(manager.user());

        monthCommand("/publish", month())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(1));
        assertThat(countStatus("DRAFT")).isZero();
        assertThat(countStatus("NOT_YET_DUE")).isEqualTo(1);
    }

    @Test
    void Q453_draftCanBeRemovedBeforePublish() throws Exception {
        monthCommand("", month()).andExpect(status().isOk());
        long id = jdbc.queryForObject(
                "SELECT id FROM care_task WHERE resident_id=? AND status='DRAFT'", Long.class, residentId);
        mvc.perform(post("/api/v1/care-tasks/week-drafts/" + id + "/discard").header("Idempotency-Key", "del-" + id))
                .andExpect(status().isOk());
        assertThat(countStatus("DRAFT")).isZero();
        monthCommand("/publish", month()).andExpect(jsonPath("$.published").value(0));
    }

    @Test
    void Q453_pastOccurrencesAreNotCopied() throws Exception {
        // Mốc kế hoạch đã qua (ca vẫn đang diễn ra): không chép, công bố xong sẽ không thành Quá hạn ngay
        clock.setTo(planned.plusSeconds(60));
        monthCommand("", month())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(0));
        assertThat(countStatus("DRAFT")).isZero();
    }

    @Test
    void Q475_planWithoutPerformerIsAssignedByRole() throws Exception {
        var body = row(residentId, sourceId, planned)
                .replace("\"performerId\":" + caregiver.staffId(), "\"performerId\":null");
        plan("[" + body + "]").andExpect(status().isCreated());
        assertThat(jdbc.queryForObject(
                        "SELECT performer_id FROM care_task WHERE resident_id=? AND shift_id=?",
                        Long.class,
                        residentId,
                        shiftId))
                .isEqualTo(caregiver.staffId());
    }

    @Test
    void Q475_planWithoutMatchingRoleBecomesSharedTask() throws Exception {
        var nurse = new TestUsers(jdbc, time).staff(Role.NURSING_STAFF);
        shifts.assignments(
                residentId, shiftId, List.of(new CareAssignmentView(nurse.staffId(), Role.NURSING_STAFF, true)));
        shifts.onShift(nurse.staffId(), planned, true);
        var body = row(residentId, sourceId, planned)
                .replace("\"performerId\":" + caregiver.staffId(), "\"performerId\":null");
        plan("[" + body + "]").andExpect(status().isCreated());
        assertThat(jdbc.queryForObject(
                        "SELECT performer_id FROM care_task WHERE resident_id=? AND shift_id=?",
                        Long.class,
                        residentId,
                        shiftId))
                .isNull();
    }

    @Test
    void Q475_weekMustStartOnMonday() throws Exception {
        monthCommand(
                        "",
                        "{\"floorAreaId\":" + floor + ",\"weekStart\":\""
                                + weekStart().plusDays(1) + "\"}")
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void Q475_weekCopyCreatesEatingTaskFromMealUnlessPlanHasEatingItem() throws Exception {
        // Chỉ một loại Hỗ trợ ăn hiệu lực trong giao dịch test
        jdbc.update("UPDATE catalog_item SET status='INACTIVE' WHERE catalog_type='M04.TASK_TYPE'"
                + " AND JSON_UNQUOTE(JSON_EXTRACT(attributes,'$.group'))='EATING_ASSISTANCE'");
        long eating = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO catalog_item(id,catalog_type,module,name,status,attributes) VALUES(?,'M04.TASK_TYPE','M04','Hỗ trợ ăn kiểm thử','ACTIVE',?)",
                eating,
                "{\"group\":\"EATING_ASSISTANCE\",\"professional\":false,\"resultType\":\"EATING\",\"defaultRole\":\"CAREGIVER\",\"defaultImportance\":\"IMPORTANT\",\"billable\":false,\"certificates\":[]}");
        long dailyMeal = TestUsers.nextId();
        var mealAt = planned.plusSeconds(3600);
        org.mockito.Mockito.when(meals.mealsOnDate(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(new com.eldercare.backend.nutrition.api.dto.DailyMealView(
                        dailyMeal, 1, mealAt.atZone(BusinessTime.ZONE).toLocalDate(), mealAt, false)));
        org.mockito.Mockito.when(meals.isInMealSchedule(dailyMeal, residentId)).thenReturn(true);
        shifts.onShift(caregiver.staffId(), mealAt, true);

        monthCommand("", month())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(2));
        var meal = jdbc.queryForMap(
                "SELECT task_type_id, performer_id, importance FROM care_task WHERE resident_id=? AND basis_type='MEAL'",
                residentId);
        assertThat(((Number) meal.get("task_type_id")).longValue()).isEqualTo(eating);
        assertThat(((Number) meal.get("performer_id")).longValue()).isEqualTo(caregiver.staffId());
        assertThat(meal.get("importance")).isEqualTo("IMPORTANT");

        // Mục kế hoạch đã là việc hỗ trợ ăn (vd. mốc "Ăn sáng"): không lập thêm việc theo bữa
        jdbc.update("UPDATE care_task SET status='CANCELLED' WHERE resident_id=?", residentId);
        jdbc.update(
                "UPDATE catalog_item SET attributes=JSON_SET(attributes,'$.group','EATING_ASSISTANCE') WHERE id=?",
                typeId);
        monthCommand("", month()).andExpect(status().isOk());
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM care_task WHERE resident_id=? AND basis_type='MEAL' AND status<>'CANCELLED'",
                        Integer.class,
                        residentId))
                .isZero();
    }

    @Test
    void Q453_onlyFloorManagerCopiesMonth() throws Exception {
        user.set(caregiver.user());
        monthCommand("", month()).andExpect(status().isForbidden());
        assertThat(countStatus("DRAFT")).isZero();
    }

    /** Ca đã công bố cùng tầng, lệch [days] ngày so với ca của fixture, Nhân viên chăm sóc phụ trách người cao tuổi. */
    long addShift(int days) {
        long id = TestUsers.nextId();
        var start = time.now().minusSeconds(3600).plus(java.time.Duration.ofDays(days));
        shifts.shift(new ShiftView(id, floor, start, start.plusSeconds(18000), true));
        shifts.assignments(residentId, id, List.of(new CareAssignmentView(caregiver.staffId(), Role.CAREGIVER, true)));
        shifts.members(id, List.of(new ShiftMemberView(caregiver.staffId(), Role.CAREGIVER)));
        var at = planned.plus(java.time.Duration.ofDays(days));
        shifts.onShift(caregiver.staffId(), at, true);
        shifts.qualified(
                caregiver.staffId(), Set.of(), at.atZone(BusinessTime.ZONE).toLocalDate(), true);
        return id;
    }

    ResultActions planWeek(Long performer) throws Exception {
        return mvc.perform(post("/api/v1/shifts/" + shiftId + "/care-tasks/plan-week")
                .header("Idempotency-Key", "week-" + TestUsers.nextId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"residentId\":" + residentId + ",\"planItemId\":" + sourceId + ",\"plannedAt\":\"" + planned
                        + "\",\"performerId\":" + performer + "}"));
    }

    int tasksIn(long shift, String status) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM care_task WHERE shift_id=? AND resident_id=? AND status=?",
                Integer.class,
                shift,
                residentId,
                status);
    }

    @Test
    void weekPlanCreatesPlanItemInPublishedShiftsOfTheSameWeekOnly() throws Exception {
        // Tuần tính từ thứ Hai tới Chủ nhật; Chủ nhật thì ngày mai đã sang tuần sau
        org.junit.jupiter.api.Assumptions.assumeFalse(time.today().getDayOfWeek() == java.time.DayOfWeek.SUNDAY);
        long tomorrow = addShift(1), nextWeek = addShift(7);
        create();
        // Từ ngày mai mục có thêm một giờ khác trong ngày: chỉ lập mốc cùng giờ với mốc đang lập
        var otherHour = planned.plusSeconds(3600).atZone(BusinessTime.ZONE).toLocalTime();
        jdbc.update(
                "UPDATE care_plan SET status='EXPIRED',effective_to=? WHERE resident_id=? AND revision=1",
                time.today(),
                residentId);
        sourceId = effectiveItem(
                2, time.today().plusDays(1), planned.atZone(BusinessTime.ZONE).toLocalTime(), otherHour);
        planWeek(caregiver.staffId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(1));
        assertThat(tasksIn(tomorrow, "NOT_YET_DUE")).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                        "SELECT performer_id FROM care_task WHERE shift_id=? AND resident_id=?",
                        Long.class,
                        tomorrow,
                        residentId))
                .isEqualTo(caregiver.staffId());
        assertThat(tasksIn(nextWeek, "NOT_YET_DUE")).isZero();
        // Mốc ở ca đang lập đã có công việc: không tạo trùng; gọi lại cũng không tạo thêm
        assertThat(tasksIn(shiftId, "NOT_YET_DUE")).isEqualTo(1);
        planWeek(null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(0));
    }

    @Test
    void weekPlanOnlyFloorManager() throws Exception {
        user.set(caregiver.user());
        planWeek(null).andExpect(status().isForbidden());
        assertThat(tasksIn(shiftId, "NOT_YET_DUE")).isZero();
    }

    ResultActions planShift() throws Exception {
        return mvc.perform(post("/api/v1/shifts/" + shiftId + "/care-tasks/plan-from-care-plans")
                .header("Idempotency-Key", "shift-" + TestUsers.nextId()));
    }

    @Test
    void Q478_sendCreatesPublishedShiftTasksAssignedByRoleOnlyOnce() throws Exception {
        planShift().andExpect(status().isOk()).andExpect(jsonPath("$.created").value(1));
        assertThat(tasksIn(shiftId, "NOT_YET_DUE")).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                        "SELECT performer_id FROM care_task WHERE shift_id=? AND resident_id=?",
                        Long.class,
                        shiftId,
                        residentId))
                .isEqualTo(caregiver.staffId());
        // Gửi lại chỉ lập mốc còn thiếu
        planShift().andExpect(status().isOk()).andExpect(jsonPath("$.created").value(0));
        assertThat(tasksIn(shiftId, "NOT_YET_DUE")).isEqualTo(1);
    }

    /** Kế hoạch mới có hiệu lực (thay bản 1): mục cũ đổi sang giờ mới. Trả id mục mới. */
    long replacePlan(LocalTime due) {
        jdbc.update(
                "UPDATE care_plan SET status='EXPIRED',effective_from=?,effective_to=? WHERE resident_id=? AND revision=1",
                time.today().minusDays(1),
                time.today().minusDays(1),
                residentId);
        long item = effectiveItem(2, time.today(), due);
        long plan = jdbc.queryForObject("SELECT care_plan_id FROM care_plan_item WHERE id=?", Long.class, item);
        long previous = jdbc.queryForObject(
                "SELECT id FROM care_plan WHERE resident_id=? AND revision=1", Long.class, residentId);
        context.publishEvent(new com.eldercare.backend.care.api.events.CarePlanChanged(
                residentId,
                plan,
                Optional.of(previous),
                new com.eldercare.backend.care.api.dto.CareEventContext(
                        "M04.CARE_PLAN",
                        plan,
                        "EFFECTIVE:" + time.today(),
                        time.now(),
                        Optional.of(floor),
                        List.of())));
        return item;
    }

    // Q-507 (chủ dự án 2026-12-08): kế hoạch Bác sĩ sửa có hiệu lực thì ca Trưởng tầng đã gửi tự cập nhật: mốc mới giao
    // ngay cho người đã phân, mốc cũ chưa tới hạn tự hủy; không cần Trưởng tầng gửi lại
    @Test
    void Q500_planTakingEffectUpdatesSentShiftWithoutFloorManager() throws Exception {
        planShift().andExpect(status().isOk()).andExpect(jsonPath("$.created").value(1));
        var later = planned.plusSeconds(3600);
        shifts.onShift(caregiver.staffId(), later, true);
        long item = replacePlan(later.atZone(BusinessTime.ZONE).toLocalTime());

        assertThat(jdbc.queryForObject(
                        "SELECT status FROM care_task WHERE resident_id=? AND basis_id=?",
                        String.class,
                        residentId,
                        sourceId))
                .isEqualTo("CANCELLED");
        var task = jdbc.queryForMap(
                "SELECT shift_id, performer_id, status FROM care_task WHERE resident_id=? AND basis_type='CARE_PLAN_ITEM'"
                        + " AND basis_id=?",
                residentId,
                item);
        assertThat(((Number) task.get("shift_id")).longValue()).isEqualTo(shiftId);
        assertThat(((Number) task.get("performer_id")).longValue()).isEqualTo(caregiver.staffId());
        assertThat(task.get("status")).isEqualTo("NOT_YET_DUE");
    }

    // Q-507: ca Trưởng tầng chưa gửi việc nào thì giữ như cũ, việc mới vào ca ở lần gửi của Trưởng tầng
    @Test
    void Q500_unsentShiftIsLeftForFloorManager() throws Exception {
        replacePlan(planned.plusSeconds(3600).atZone(BusinessTime.ZONE).toLocalTime());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM care_task WHERE shift_id=?", Integer.class, shiftId))
                .isZero();
    }

    @Test
    void Q403_dayCareResidentWithoutBedBelongsToShiftOfRestAreaFloor() throws Exception {
        // Người bán trú không có giường: thuộc ca của tầng khu nghỉ bán trú khi lịch đến trùng giờ ca (07:00–12:00),
        // kể cả khi chưa có phân công
        beds.release(residentId).dayCare(residentId, floor);
        schedules.schedule(
                residentId, new AttendanceScheduleView(time.today(), LocalTime.of(7, 30), LocalTime.of(16, 30)));
        shifts.assignments(residentId, shiftId, List.of());
        mvc.perform(get("/api/v1/shifts/" + shiftId + "/source-data"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.residents.length()").value(1))
                .andExpect(jsonPath("$.residents[0].residentId").value(residentId));
    }

    @Test
    void Q286_dayCareResidentIsNotInShiftOutsideAttendanceSchedule() throws Exception {
        // Bán trú không qua đêm: lịch đến 13:00–16:30 không trùng ca 07:00–12:00 nên không có trong ca
        beds.release(residentId).dayCare(residentId, floor);
        schedules.schedule(
                residentId, new AttendanceScheduleView(time.today(), LocalTime.of(13, 0), LocalTime.of(16, 30)));
        shifts.assignments(residentId, shiftId, List.of());
        mvc.perform(get("/api/v1/shifts/" + shiftId + "/source-data"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.residents.length()").value(0));
    }

    @Test
    void BF02_residentAdmittedMidShiftGetsTasksForTheRestOfTheShift() throws Exception {
        // Ca bắt đầu lúc 07:00; người cao tuổi nhận giường lúc 07:50, Trưởng tầng bấm Gửi lúc 08:00
        beds.allocateFrom(
                residentId,
                new BedAllocationView(TestUsers.nextId(), TestUsers.nextId(), TestUsers.nextId(), floor),
                time.now().minusSeconds(600));
        // Chưa có phân công cho người mới: chỉ giường quyết định người đó thuộc ca
        shifts.assignments(residentId, shiftId, List.of());
        planShift().andExpect(status().isOk()).andExpect(jsonPath("$.created").value(1));
        assertThat(tasksIn(shiftId, "NOT_YET_DUE")).isEqualTo(1);
    }

    @Test
    void Q475_routineWithTaskTypeBecomesTaskForResidentWithoutPlan() throws Exception {
        // Người cao tuổi thứ hai cùng tầng, chưa có kế hoạch chăm sóc
        long other = TestUsers.nextId();
        residents.resident(other, "[Họ tên kiểm thử 2]", Gender.FEMALE, ResidentStatus.IN_RESIDENCE);
        contracts.period(
                other,
                new ResidenceTypePeriod(
                        ResidenceType.LONG_TERM_RESIDENTIAL, time.today().minusDays(1), Optional.empty()));
        beds.allocate(other, new BedAllocationView(TestUsers.nextId(), TestUsers.nextId(), TestUsers.nextId(), floor));
        shifts.assignments(other, shiftId, List.of(new CareAssignmentView(caregiver.staffId(), Role.CAREGIVER, true)));
        long routine = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO catalog_item(id,catalog_type,module,name,status,attributes) VALUES(?,'M04.DAILY_ROUTINE','M04',?,'ACTIVE',?)",
                routine,
                "Xoa bóp kiểm thử",
                "{\"versions\":[{\"from\":\"" + time.today() + "\",\"name\":\"Xoa bóp kiểm thử\",\"time\":\""
                        + planned.atZone(BusinessTime.ZONE).toLocalTime() + "\",\"active\":true,\"taskTypeId\":"
                        + typeId + "}]}");

        planShift().andExpect(status().isOk());
        var task = jdbc.queryForMap(
                "SELECT resident_id, task_type_id, performer_id, planned_at, status FROM care_task"
                        + " WHERE basis_type='DAILY_ROUTINE' AND basis_id=?",
                routine);
        assertThat(((Number) task.get("resident_id")).longValue()).isEqualTo(other);
        assertThat(((Number) task.get("task_type_id")).longValue()).isEqualTo(typeId);
        assertThat(((Number) task.get("performer_id")).longValue()).isEqualTo(caregiver.staffId());
        assertThat(task.get("status")).isEqualTo("NOT_YET_DUE");
        // Người đã có kế hoạch Hiệu lực làm theo kế hoạch: không lập thêm từ mốc
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM care_task WHERE basis_type='DAILY_ROUTINE' AND resident_id=?",
                        Integer.class,
                        residentId))
                .isZero();
        // Gửi lại không tạo trùng
        planShift().andExpect(status().isOk());
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM care_task WHERE basis_type='DAILY_ROUTINE' AND basis_id=?",
                        Integer.class,
                        routine))
                .isEqualTo(1);
    }

    @Test
    void Q499_routineTaskOnlyForResidentsWhoseCareLevelItAppliesTo() throws Exception {
        // Hai người cao tuổi cùng tầng, chưa có kế hoạch: một người mức Đặc biệt, một người mức Thường xuyên
        long special = residentWithoutPlan("[Họ tên kiểm thử Đặc biệt]", "SPECIAL");
        long regular = residentWithoutPlan("[Họ tên kiểm thử Thường xuyên]", "REGULAR");
        long routine = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO catalog_item(id,catalog_type,module,name,status,attributes) VALUES(?,'M04.DAILY_ROUTINE','M04',?,'ACTIVE',?)",
                routine,
                "Xoay trở kiểm thử",
                "{\"versions\":[{\"from\":\"" + time.today() + "\",\"name\":\"Xoay trở kiểm thử\",\"time\":\""
                        + planned.atZone(BusinessTime.ZONE).toLocalTime() + "\",\"active\":true,\"taskTypeId\":"
                        + typeId + ",\"careLevels\":[\"SPECIAL\"]}]}");

        planShift().andExpect(status().isOk());
        assertThat(jdbc.queryForList(
                        "SELECT resident_id FROM care_task WHERE basis_type='DAILY_ROUTINE' AND basis_id=?",
                        Long.class,
                        routine))
                .containsExactly(special)
                .doesNotContain(regular);
    }

    // Chủ dự án 2026-12-08: Quản lý viện thêm mốc có loại công việc thì việc vào luôn các ca đã gửi từ ngày hiệu lực,
    // giao
    // cho người đã phân cho người cao tuổi chưa có kế hoạch, kèm thông báo việc mới; không cần Trưởng tầng gửi lại
    @Test
    void routineAddedUpdatesSentShiftAndNotifiesPerformer() throws Exception {
        long regular = residentWithoutPlan("[Họ tên kiểm thử Thường xuyên]", "REGULAR");
        long special = residentWithoutPlan("[Họ tên kiểm thử Đặc biệt]", "SPECIAL");
        planShift().andExpect(status().isOk());
        long routine = TestUsers.nextId();
        var at = planned.plusSeconds(3600);
        shifts.onShift(caregiver.staffId(), at, true);
        jdbc.update(
                "INSERT INTO catalog_item(id,catalog_type,module,name,status,attributes) VALUES(?,'M04.DAILY_ROUTINE','M04',?,'ACTIVE',?)",
                routine,
                "Mốc mới kiểm thử",
                "{\"versions\":[{\"from\":\"" + time.today() + "\",\"name\":\"Mốc mới kiểm thử\",\"time\":\""
                        + at.atZone(BusinessTime.ZONE).toLocalTime() + "\",\"active\":true,\"taskTypeId\":"
                        + typeId + ",\"careLevels\":[\"REGULAR\"]}]}");
        recorded.clear();
        context.publishEvent(new com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineChanged(
                routine, time.today()));

        var task = jdbc.queryForMap(
                "SELECT id, resident_id, shift_id, performer_id, status FROM care_task"
                        + " WHERE basis_type='DAILY_ROUTINE' AND basis_id=?",
                routine);
        assertThat(((Number) task.get("resident_id")).longValue()).isEqualTo(regular);
        assertThat(((Number) task.get("shift_id")).longValue()).isEqualTo(shiftId);
        assertThat(((Number) task.get("performer_id")).longValue()).isEqualTo(caregiver.staffId());
        assertThat(task.get("status")).isEqualTo("NOT_YET_DUE");
        // Mức không áp dụng và người đã có kế hoạch không nhận việc
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM care_task WHERE basis_type='DAILY_ROUTINE' AND resident_id IN (?,?)",
                        Integer.class,
                        special,
                        residentId))
                .isZero();
        assertThat(recorded.stream(com.eldercare.backend.care.api.events.CareTaskAdded.class))
                .singleElement()
                .satisfies(e -> {
                    assertThat(e.taskId()).isEqualTo(((Number) task.get("id")).longValue());
                    assertThat(e.title()).contains("Mốc mới kiểm thử");
                });

        // Mốc ngừng thì việc chưa đến hạn tự hủy
        jdbc.update(
                "UPDATE catalog_item SET attributes=JSON_SET(attributes,'$.versions[0].active',false) WHERE id=?",
                routine);
        context.publishEvent(new com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineChanged(
                routine, time.today()));
        assertThat(jdbc.queryForObject(
                        "SELECT status FROM care_task WHERE basis_type='DAILY_ROUTINE' AND basis_id=?",
                        String.class,
                        routine))
                .isEqualTo("CANCELLED");
    }

    // Ca Trưởng tầng chưa gửi việc nào thì giữ như cũ
    @Test
    void routineAddedLeavesUnsentShiftForFloorManager() {
        residentWithoutPlan("[Họ tên kiểm thử Thường xuyên]", "REGULAR");
        long routine = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO catalog_item(id,catalog_type,module,name,status,attributes) VALUES(?,'M04.DAILY_ROUTINE','M04',?,'ACTIVE',?)",
                routine,
                "Mốc chưa gửi kiểm thử",
                "{\"versions\":[{\"from\":\"" + time.today() + "\",\"name\":\"Mốc chưa gửi kiểm thử\",\"time\":\""
                        + planned.atZone(BusinessTime.ZONE).toLocalTime() + "\",\"active\":true,\"taskTypeId\":"
                        + typeId + "}]}");
        context.publishEvent(new com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineChanged(
                routine, time.today()));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM care_task WHERE shift_id=?", Integer.class, shiftId))
                .isZero();
    }

    // Q-572: người đã có kế hoạch vẫn nhận việc riêng của mức chăm sóc; mốc mọi mức theo kế hoạch, việc trùng không lập
    @Test
    void Q571_careLevelRoutineAppliesToResidentWithPlan() throws Exception {
        careLevel(residentId, "SPECIAL");
        var later = planned.plusSeconds(3600);
        shifts.onShift(caregiver.staffId(), later, true);
        long own = levelRoutine(later, "[\"SPECIAL\"]");
        long everyLevel = levelRoutine(later, "[]");
        long otherLevel = levelRoutine(later, "[\"REGULAR\"]");
        long sameAsPlan = levelRoutine(planned, "[\"SPECIAL\"]");

        planShift().andExpect(status().isOk());
        planShift().andExpect(status().isOk());

        assertThat(routineTasks(own)).containsExactly("NOT_YET_DUE");
        assertThat(routineTasks(everyLevel)).isEmpty();
        assertThat(routineTasks(otherLevel)).isEmpty();
        assertThat(routineTasks(sameAsPlan)).isEmpty();
    }

    // Q-572: Quản lý viện thêm mốc của mức thì ca đã gửi có việc ngay, cả với người đã có kế hoạch
    @Test
    void Q571_newCareLevelRoutineReachesSentShiftOfResidentWithPlan() throws Exception {
        careLevel(residentId, "SPECIAL");
        planShift().andExpect(status().isOk());
        var later = planned.plusSeconds(3600);
        shifts.onShift(caregiver.staffId(), later, true);
        long own = levelRoutine(later, "[\"SPECIAL\"]");
        long everyLevel = levelRoutine(later, "[]");
        for (long id : new long[] {own, everyLevel})
            context.publishEvent(
                    new com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineChanged(id, time.today()));

        assertThat(routineTasks(own)).containsExactly("NOT_YET_DUE");
        assertThat(routineTasks(everyLevel)).isEmpty();
    }

    // Q-572: đổi mức thì ca đã gửi bỏ việc riêng của mức cũ, thêm việc riêng của mức mới; kế hoạch Bác sĩ giữ nguyên
    @Test
    void Q571_careLevelChangeSwapsLevelTasksInSentShift() throws Exception {
        careLevel(residentId, "REGULAR");
        var later = planned.plusSeconds(3600);
        shifts.onShift(caregiver.staffId(), later, true);
        long regular = levelRoutine(later, "[\"REGULAR\"]");
        long special = levelRoutine(later, "[\"SPECIAL\"]");
        planShift().andExpect(status().isOk());
        assertThat(routineTasks(regular)).containsExactly("NOT_YET_DUE");
        assertThat(routineTasks(special)).isEmpty();

        String planTask = """
                SELECT id, status FROM care_task
                WHERE shift_id=? AND resident_id=? AND basis_type='CARE_PLAN_ITEM' AND basis_id=?
                """;
        var before = jdbc.queryForMap(planTask, shiftId, residentId, sourceId);
        assertThat(before.get("status")).isEqualTo("NOT_YET_DUE");

        var from = time.startOfDay(time.today());
        ResidentHistoryRows.insertCareLevel(
                jdbc, residentId, "SPECIAL", from, "ASSESSMENT", TestUsers.nextId(), caregiver.staffId());
        context.publishEvent(new com.eldercare.backend.resident.api.events.CareLevelChanged(
                residentId,
                Optional.of(com.eldercare.backend.resident.api.dto.CareLevel.REGULAR),
                com.eldercare.backend.resident.api.dto.CareLevel.SPECIAL,
                from,
                com.eldercare.backend.resident.api.dto.CareLevelBasisType.RESIDENCY_CHANGE_REQUEST,
                1));

        assertThat(routineTasks(regular)).containsExactly("CANCELLED");
        assertThat(routineTasks(special)).containsExactly("NOT_YET_DUE");
        assertThat(jdbc.queryForMap(planTask, shiftId, residentId, sourceId)).isEqualTo(before);
    }

    private List<String> routineTasks(long routine) {
        return jdbc.queryForList(
                "SELECT status FROM care_task WHERE basis_type='DAILY_ROUTINE' AND basis_id=?", String.class, routine);
    }

    private long levelRoutine(Instant at, String careLevels) {
        long id = TestUsers.nextId();
        String name = "Mốc theo mức kiểm thử " + id;
        jdbc.update(
                "INSERT INTO catalog_item(id,catalog_type,module,name,status,attributes) VALUES(?,'M04.DAILY_ROUTINE','M04',?,'ACTIVE',?)",
                id,
                name,
                "{\"versions\":[{\"from\":\"" + time.today() + "\",\"name\":\"" + name + "\",\"time\":\""
                        + at.atZone(BusinessTime.ZONE).toLocalTime() + "\",\"active\":true,\"taskTypeId\":" + typeId
                        + ",\"careLevels\":" + careLevels + "}]}");
        return id;
    }

    private void careLevel(long id, String level) {
        ResidentHistoryRows.insertCareLevel(
                jdbc,
                id,
                level,
                time.startOfDay(time.today().minusDays(1)),
                "ASSESSMENT",
                TestUsers.nextId(),
                caregiver.staffId());
    }

    private long residentWithoutPlan(String name, String careLevel) {
        long id = TestUsers.nextId();
        residents.resident(id, name, Gender.FEMALE, ResidentStatus.IN_RESIDENCE);
        contracts.period(
                id,
                new ResidenceTypePeriod(
                        ResidenceType.LONG_TERM_RESIDENTIAL, time.today().minusDays(1), Optional.empty()));
        beds.allocate(id, new BedAllocationView(TestUsers.nextId(), TestUsers.nextId(), TestUsers.nextId(), floor));
        shifts.assignments(id, shiftId, List.of(new CareAssignmentView(caregiver.staffId(), Role.CAREGIVER, true)));
        ResidentHistoryRows.insertCareLevel(
                jdbc,
                id,
                careLevel,
                time.startOfDay(time.today().minusDays(1)),
                "ASSESSMENT",
                TestUsers.nextId(),
                caregiver.staffId());
        return id;
    }

    @Test
    void Q478_onlyFloorManagerSendsShiftAssignment() throws Exception {
        user.set(caregiver.user());
        planShift().andExpect(status().isForbidden());
        assertThat(tasksIn(shiftId, "NOT_YET_DUE")).isZero();
    }

    @Test
    void Q478_sourceDataListsShiftMembersAndTaskTypeMinutes() throws Exception {
        mvc.perform(get("/api/v1/shifts/" + shiftId + "/source-data"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[0].staffId").value(caregiver.staffId()))
                .andExpect(jsonPath("$.members[0].role").value("CAREGIVER"));
        jdbc.update(
                "UPDATE catalog_item SET attributes=JSON_SET(attributes,'$.estimatedMinutes',15) WHERE id=?", typeId);
        mvc.perform(get("/api/v1/task-types"))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$[?(@.id==" + typeId + ")].estimatedMinutes").value(15));
    }

    private long effectiveItem(int revision, LocalDate effectiveFrom, LocalTime... due) {
        long planId = TestUsers.nextId(), itemId = TestUsers.nextId();
        var data = new com.eldercare.backend.care.internal.careplan.domain.CarePlanItemData(
                typeId,
                "Mục kiểm thử",
                "TIMES_PER_DAY",
                null,
                due.length,
                null,
                List.of(due),
                List.of(),
                15,
                15,
                Role.CAREGIVER,
                com.eldercare.backend.care.api.dto.ResultType.PERFORMED,
                com.eldercare.backend.care.api.dto.Importance.NORMAL,
                false,
                null);
        jdbc.update(
                "INSERT INTO care_plan(id,resident_id,revision,status,effective_from,created_by,created_at) VALUES(?,?,?,'DRAFT',?,?,?)",
                planId,
                residentId,
                revision,
                effectiveFrom,
                manager.accountId(),
                LocalDateTime.ofInstant(time.now(), BusinessTime.ZONE));
        jdbc.update(
                "INSERT INTO care_plan_item(id,care_plan_id,kind,task_type_id,frequency_type,data) VALUES(?,?,'TASK',?,'TIMES_PER_DAY',?)",
                itemId,
                planId,
                typeId,
                json.writeValueAsString(data));
        jdbc.update("UPDATE care_plan SET status='EFFECTIVE' WHERE id=?", planId);
        return itemId;
    }

    @Autowired
    FakeM04Switches fakeSwitches;

    @org.springframework.test.context.bean.override.mockito.MockitoBean
    com.eldercare.backend.nutrition.api.MealScheduleApi meals;
}
