package com.eldercare.backend.staffing;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/** T110 (Q-465, FR-001d): tạo hồ sơ kèm tài khoản trong một lệnh; kịch bản 15, 16 của US4. */
@AutoConfigureMockMvc
class StaffCreateWithAccountIT extends MySqlIntegrationTestBase {
    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    JsonMapper json;

    private String manager;
    private long medical;
    private String tag;

    @BeforeEach
    void setup() throws Exception {
        var users = new TestUsers(jdbc, time);
        manager = TestUsers.bearer(
                users.session(users.staff(Role.NURSING_HOME_MANAGER).accountId()));
        tag = "q465-" + TestUsers.nextId();
        // Tài khoản giả của TestUsers có staff_id không kèm hồ sơ: đẩy AUTO_INCREMENT của hồ sơ lên trên mọi staff_id
        // đã dùng (chèn một hồ sơ giữ chỗ id cao nhất), rồi cho bộ đếm TestUsers vượt qua các id hồ sơ test này sẽ tạo.
        long reserved = 1
                + jdbc.queryForObject(
                        "SELECT GREATEST(COALESCE((SELECT MAX(staff_id) FROM account),0),"
                                + "COALESCE((SELECT MAX(id) FROM staff_profile),0))",
                        Long.class);
        jdbc.update("INSERT INTO staff_profile(id,full_name,position) VALUES (?,'[q465 giữ chỗ]','Bảo vệ')", reserved);
        while (TestUsers.nextId() <= reserved + 100) {
            /* chừa id cho hồ sơ tạo qua HTTP */
        }
        var departments = json.readTree(mvc.perform(get("/api/v1/departments").header("Authorization", manager))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        for (var d : departments)
            if ("Y tế".equals(d.get("name").asString())) medical = d.get("id").asLong();
        assertThat(medical).isPositive();
    }

    private ResultActions create(Map<String, Object> body, String key) throws Exception {
        return mvc.perform(post("/api/v1/staff")
                .header("Authorization", manager)
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body)));
    }

    private Map<String, Object> profile(String position, Long departmentId, String username) {
        var body = new HashMap<String, Object>();
        body.put("fullName", "[" + tag + "] " + position);
        body.put("position", position);
        if (departmentId != null) body.put("departmentId", departmentId);
        if (username != null) body.put("username", username);
        return body;
    }

    private int profiles() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM staff_profile WHERE full_name LIKE ?", Integer.class, "[" + tag + "]%");
    }

    @Test
    void Q_465_createsProfileAndAccountTogether() throws Exception {
        String username = tag + ".dd";
        String key = UUID.randomUUID().toString();
        var body = json.readTree(create(profile("Điều dưỡng", medical, username), key)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.username").value(username))
                .andReturn()
                .getResponse()
                .getContentAsString());
        long staffId = body.get("id").asLong();
        String password = body.get("account").get("temporaryPassword").asString();
        assertThat(password).isNotBlank();
        var account = jdbc.queryForMap(
                "SELECT id, must_change_password FROM account WHERE username = ? AND staff_id = ?", username, staffId);
        assertThat(((Number) account.get("id")).longValue())
                .isEqualTo(body.get("account").get("accountId").asLong());
        assertThat(account.get("must_change_password")).isIn(true, 1, 1L);
        assertThat(jdbc.queryForList(
                        "SELECT role FROM permission_assignment WHERE account_id = ?", String.class, account.get("id")))
                .contains(Role.NURSING_STAFF.code());
        // Mật khẩu tạm không được lưu ở bảng khóa lặp lại; gửi lại cùng khóa không trả lại mật khẩu
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM idempotency_key WHERE key_value = ? AND result_json LIKE ?",
                        Integer.class,
                        key,
                        "%" + password + "%"))
                .isZero();
        create(profile("Điều dưỡng", medical, username), key).andExpect(status().isConflict());
        assertThat(profiles()).isEqualTo(1);
    }

    @Test
    void Q_465_withoutUsernameCreatesOnlyProfile() throws Exception {
        var body = json.readTree(
                create(profile("Điều dưỡng", medical, null), UUID.randomUUID().toString())
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString());
        assertThat(body.get("account") == null || body.get("account").isNull()).isTrue();
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM account WHERE staff_id = ?",
                        Integer.class,
                        body.get("id").asLong()))
                .isZero();
    }

    @Test
    void Q_465_takenUsernameRejectsWholeCommand() throws Exception {
        String username = tag + ".taken";
        create(profile("Bác sĩ", medical, username), UUID.randomUUID().toString())
                .andExpect(status().isCreated());
        create(profile("Điều dưỡng", medical, username), UUID.randomUUID().toString())
                .andExpect(status().isConflict());
        assertThat(profiles()).isEqualTo(1);
    }

    @Test
    void Q_465_positionWithoutSystemRoleRejectsUsername() throws Exception {
        create(profile("Bảo vệ", null, tag + ".bv"), UUID.randomUUID().toString())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("POSITION_NOT_SYSTEM_USER"));
        assertThat(profiles()).isZero();
    }

    @Test
    void Q_465_accountOutsideManagerNeedsDepartment() throws Exception {
        create(profile("Điều dưỡng", null, tag + ".nodept"), UUID.randomUUID().toString())
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("DEPARTMENT_REQUIRED"));
        assertThat(profiles()).isZero();
    }
}
