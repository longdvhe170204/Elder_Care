package com.eldercare.backend.care;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.administration.shared.api.CatalogApi;
import com.eldercare.backend.administration.shared.api.dto.NewCatalogItem;
import com.eldercare.backend.administration.shared.api.dto.SharedKind;
import com.eldercare.backend.care.internal.task.service.CareTaskClockProcessor;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.time.TestClockControl;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.RealCareFixture;
import com.eldercare.backend.support.SwitchableUser;
import com.eldercare.backend.support.SwitchableUserConfig;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.TestUsers.TestUser;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/**
 * BR-M04-10, FR-034, BR-M06-04: công việc đo trong checklist ghi qua nguồn thật của 007 (không {@code FakeM04Config}).
 * Chỉ số riêng cho mỗi lần chạy nên ngưỡng không đụng dữ liệu test khác.
 */
@AutoConfigureMockMvc
@WithMockUser
@Import(SwitchableUserConfig.class)
class BR_M04_10_MeasuredTaskRealSourceIT extends MySqlIntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    TestClockControl clock;

    @Autowired
    SwitchableUser user;

    @Autowired
    JsonMapper json;

    @Autowired
    CatalogApi catalogs;

    @Autowired
    org.springframework.transaction.support.TransactionTemplate tx;

    @Autowired
    CareTaskClockProcessor clockProcessor;

    @Autowired
    com.eldercare.backend.health.internal.measurement.service.VitalSignMeasurementService measurements;

    RealCareFixture fixture;
    TestUser manager, caregiver;
    long resident, shift, task;
    String code;

    @BeforeEach
    void realData() {
        clock.setTo(time.today().atTime(8, 0).atZone(BusinessTime.ZONE).toInstant());
        Instant now = time.now();
        fixture = new RealCareFixture(jdbc, time);
        var place = fixture.place();
        resident = fixture.residentInBed(place, now.minus(Duration.ofDays(10)));
        manager = fixture.staff(Role.FLOOR_MANAGER);
        caregiver = fixture.staff(Role.CAREGIVER);
        fixture.floorManager(manager.staffId(), place.floor(), now.minus(Duration.ofDays(30)));
        shift = fixture.shift(place.floor(), now.minus(Duration.ofHours(1)), 8);
        fixture.member(shift, caregiver.staffId());
        fixture.lead(shift, manager.staffId(), now.minus(Duration.ofHours(1)));
        fixture.assignResident(
                shift,
                caregiver.staffId(),
                Role.CAREGIVER,
                resident,
                now.minus(Duration.ofHours(1)),
                now.plus(Duration.ofHours(7)));
    }

    @AfterEach
    void restore() {
        clock.reset();
        user.reset();
    }

    /** Chỉ số một thành phần, ngưỡng mặc định: cảnh báo dưới 94, nguy hiểm dưới 90. */
    private void indicator(String... components) {
        tx.executeWithoutResult(s -> createIndicator(components));
    }

    private void createIndicator(String... components) {
        code = "IT_" + TestUsers.nextId();
        long id = catalogs.create(
                        SharedKind.of("M06.VITAL_SIGN", Map.class).notDeletable(),
                        new NewCatalogItem<>(code, "Chỉ số " + code, null, 0, Map.of("unit", "%", "vitalSign", true)))
                .id();
        int order = 0;
        for (String component : components)
            catalogs.create(
                    SharedKind.of("M06.VITAL_SIGN_COMPONENT", Map.class).notDeletable(),
                    new NewCatalogItem<>(component, component, id, order++, Map.of("decimalPlaces", 0)));
        jdbc.update("""
                INSERT INTO monitoring_setting(id,kind,scope,indicator_id,effective_from,status,components,created_by,created_at)
                VALUES(?,'THRESHOLD','FACILITY',?,'2020-01-01','EFFECTIVE',
                    '{"VALUE":{"lowerDangerous":90,"lowerWarning":94}}',1,'2020-01-01')
                """, TestUsers.nextId(), id);
    }

    private void measurementTask() throws Exception {
        long type = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO catalog_item(id,catalog_type,module,name,status,attributes) VALUES(?,'M04.TASK_TYPE','M04',?,'ACTIVE',?)",
                type,
                "Đo " + type,
                "{\"group\":\"OTHER\",\"professional\":false,\"resultType\":\"MEASURED_VALUE\",\"vitalSignType\":\""
                        + code
                        + "\",\"defaultRole\":\"CAREGIVER\",\"defaultImportance\":\"NORMAL\",\"billable\":false,\"certificates\":[]}");
        Instant planned = time.now().plus(Duration.ofMinutes(5));
        user.set(manager.user());
        mvc.perform(post("/api/v1/shifts/" + shift + "/care-tasks/plan")
                        .header("Idempotency-Key", "measure-" + TestUsers.nextId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"residentId\":" + resident + ",\"taskTypeId\":" + type
                                + ",\"basis\":{\"type\":\"AD_HOC\"},\"content\":\"Đo\",\"plannedAt\":\"" + planned
                                + "\",\"windowBeforeMinutes\":15,\"windowAfterMinutes\":15,\"importance\":\"NORMAL\",\"performerId\":"
                                + caregiver.staffId() + ",\"shared\":false}]"))
                .andExpect(status().isCreated());
        task = jdbc.queryForObject("SELECT MAX(id) FROM care_task WHERE shift_id=?", Long.class, shift);
        clock.setTo(planned);
        clockProcessor.advance(task, time.now());
        user.set(caregiver.user());
    }

    private ResultActions record(String value) throws Exception {
        return mvc.perform(post("/api/v1/care-tasks/" + task + "/record")
                .header("Idempotency-Key", "record-" + TestUsers.nextId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"numericValue\":" + value + "}"));
    }

    private Map<String, Object> taskRow() {
        return jdbc.queryForMap(
                "SELECT status, awaiting_remeasurement, vital_sign_record_id FROM care_task WHERE id=?", task);
    }

    @Test
    void BR_M04_10_savedValueClosesTaskAndStoresRecord() throws Exception {
        indicator("VALUE");
        measurementTask();

        record("96")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.vitalSignRecordId").isNumber());

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM vital_sign_record WHERE task_id=?", Integer.class, task))
                .isOne();
        assertThat(taskRow().get("status")).isEqualTo("COMPLETED");
    }

    @Test
    void BR_M06_04_remeasurementClosesTaskWithConfirmedRecord() throws Exception {
        indicator("VALUE");
        measurementTask();
        record("85").andExpect(status().isAccepted());
        assertThat(taskRow().get("awaiting_remeasurement")).isEqualTo(true);
        long draft = jdbc.queryForObject("SELECT id FROM vital_sign_record WHERE task_id=?", Long.class, task);

        String response = mvc.perform(post("/api/v1/vital-sign-records/" + draft + "/remeasure")
                        .header("Idempotency-Key", "remeasure-" + TestUsers.nextId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"values\":{\"VALUE\":95}}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(taskRow().get("status")).isEqualTo("COMPLETED");
        assertThat(((Number) taskRow().get("vital_sign_record_id")).longValue())
                .isEqualTo(json.readTree(response).get("id").asLong());
    }

    @Test
    void BR_M06_04_overdueRemeasurementClosesTask() throws Exception {
        indicator("VALUE");
        measurementTask();
        record("85").andExpect(status().isAccepted());
        long draft = jdbc.queryForObject("SELECT id FROM vital_sign_record WHERE task_id=?", Long.class, task);
        clock.setTo(time.now().plus(Duration.ofHours(1)));

        assertThat(measurements.confirmOverdue(draft, time.now())).isTrue();

        assertThat(taskRow().get("awaiting_remeasurement")).isEqualTo(false);
        assertThat(((Number) taskRow().get("vital_sign_record_id")).longValue()).isEqualTo(draft);
    }

    private ResultActions recordComponents(String components) throws Exception {
        return mvc.perform(post("/api/v1/care-tasks/" + task + "/record")
                .header("Idempotency-Key", "record-" + TestUsers.nextId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"jsonValue\":" + components + "}"));
    }

    /** api-005: chỉ số nhiều thành phần gửi giá trị theo mã thành phần ở {@code jsonValue}. */
    @Test
    void FR_034_multiComponentValuesCloseTaskAndStoreEveryComponent() throws Exception {
        indicator("SYSTOLIC", "DIASTOLIC");
        measurementTask();

        recordComponents("{\"SYSTOLIC\":120,\"DIASTOLIC\":80}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.vitalSignRecordId").isNumber());

        assertThat(jdbc.queryForObject(
                        "SELECT JSON_LENGTH(components) FROM vital_sign_record WHERE task_id=?", Integer.class, task))
                .isEqualTo(2);
    }

    @Test
    void FR_034_multiComponentNeedsEveryComponent() throws Exception {
        indicator("SYSTOLIC", "DIASTOLIC");
        measurementTask();

        for (var attempt : new String[] {"{\"SYSTOLIC\":120}", "{\"SYSTOLIC\":120,\"OTHER\":80}"})
            recordComponents(attempt)
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.errorCode").value("VALUE_BLOCKED"));
        record("120")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("VALUE_BLOCKED"));
        recordComponents("{\"SYSTOLIC\":\"cao\"}").andExpect(status().isUnprocessableEntity());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM vital_sign_record WHERE task_id=?", Integer.class, task))
                .isZero();
    }
    /** FR-016: lịch sử trả cả bản đang chờ đo lại và bản đã đo lại, kèm công việc nguồn để đo lại ở checklist. */
    @Test
    void FR_016_historyShowsPendingRemeasurementWithTaskAndKeepsFirstReading() throws Exception {
        indicator("VALUE");
        measurementTask();
        record("85").andExpect(status().isAccepted());

        mvc.perform(get("/api/v1/residents/" + resident + "/vital-signs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].confirmationStatus").value("AWAITING_REMEASUREMENT"))
                .andExpect(jsonPath("$[0].taskId").value(task))
                .andExpect(jsonPath("$[0].threshold.scope").value("FACILITY"));

        long draft = jdbc.queryForObject("SELECT id FROM vital_sign_record WHERE task_id=?", Long.class, task);
        mvc.perform(post("/api/v1/vital-sign-records/" + draft + "/remeasure")
                        .header("Idempotency-Key", "remeasure-" + TestUsers.nextId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"values\":{\"VALUE\":95}}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/residents/" + resident + "/vital-signs"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(
                        jsonPath("$[?(@.id==" + draft + ")].confirmationStatus").value("REMEASURED"));
    }

    /** FR-024: bản ghi so theo ngưỡng cá nhân thì báo đúng loại ngưỡng. */
    @Test
    void FR_024_personalThresholdIsReportedAsPersonal() throws Exception {
        indicator("VALUE");
        jdbc.update("""
                INSERT INTO monitoring_setting(id,kind,scope,resident_id,indicator_id,effective_from,status,components,created_by,created_at)
                SELECT ?,'THRESHOLD','PERSONAL',?,id,'2020-01-01','EFFECTIVE',
                    '{"VALUE":{"lowerDangerous":80,"lowerWarning":84}}',1,'2020-01-01'
                FROM catalog_item WHERE catalog_type='M06.VITAL_SIGN' AND code=?
                """, TestUsers.nextId(), resident, code);
        measurementTask();
        record("96").andExpect(status().isOk());

        mvc.perform(get("/api/v1/residents/" + resident + "/vital-signs"))
                .andExpect(jsonPath("$[0].threshold.scope").value("PERSONAL"));
    }
}
