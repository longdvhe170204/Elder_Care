package com.eldercare.backend.staffing;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.notification.api.spi.SmsResult;
import com.eldercare.backend.support.*;
import com.eldercare.backend.support.fake.notification.FakeM13Config;
import com.eldercare.backend.support.fake.notification.FakeSmsProvider;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/**
 * T110 (Q-473, FR-001d): tạo hồ sơ kèm tài khoản trong một lệnh; kịch bản 15, 16 của US4. T116 (Q-474, FR-001e): gửi
 * tài khoản qua tin nhắn sau khi lưu; kịch bản 19, 20.
 */
@AutoConfigureMockMvc
@org.springframework.context.annotation.Import(FakeM13Config.class)
class StaffCreateWithAccountIT extends MySqlIntegrationTestBase {
    @Autowired
    MockMvc mvc;

    @Autowired
    FakeSmsProvider sms;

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
        sms.reset();
    }

    private String phone() {
        return String.format("09%08d", TestUsers.nextId() % 100_000_000L);
    }

    private List<FakeSmsProvider.SentSms> sentTo(String phone) {
        return sms.sent().stream().filter(s -> s.phoneNumber().equals(phone)).toList();
    }

    private Map<String, Object> withSms(Map<String, Object> body, String phone, boolean send) {
        if (phone != null) body.put("phoneNumber", phone);
        body.put("sendSms", send);
        return body;
    }

    @Test
    void Q_474_sendsUsernameAndTemporaryPasswordAfterSave() throws Exception {
        String phone = phone();
        var body = json.readTree(create(
                        withSms(profile("Điều dưỡng", medical, true), phone, true),
                        UUID.randomUUID().toString())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.smsSent").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString());
        String password = body.get("account").get("temporaryPassword").asString();
        var sent = sentTo(phone);
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().content()).contains(phone).contains(password);
        long accountId = body.get("account").get("accountId").asLong();
        // nhật ký ghi đã gửi, không có mật khẩu
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM audit_log WHERE action='ACCOUNT_CREDENTIALS_SENT' AND entity_id=?",
                        Integer.class,
                        accountId))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM audit_log WHERE CONCAT_WS('|',CAST(data_after AS CHAR),"
                                + "CAST(details AS CHAR),CAST(data_before AS CHAR)) LIKE ?",
                        Integer.class,
                        "%" + password + "%"))
                .isZero();
    }

    @Test
    void Q_474_notChosenSendsNothing() throws Exception {
        String phone = phone();
        create(
                        withSms(profile("Điều dưỡng", medical, true), phone, false),
                        UUID.randomUUID().toString())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.smsSent").value(false));
        assertThat(sentTo(phone)).isEmpty();
    }

    @Test
    void Q_474_noPhoneOrProviderRejectStillCreatesAccount() throws Exception {
        create(
                        withSms(profile("Điều dưỡng", medical, true), null, true),
                        UUID.randomUUID().toString())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.smsSent").value(false));
        sms.thenReturn(SmsResult.of(SmsResult.Outcome.PERMANENT_FAILURE));
        String phone = phone();
        create(
                        withSms(profile("Bác sĩ", medical, true), phone, true),
                        UUID.randomUUID().toString())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.smsSent").value(false));
        assertThat(sentTo(phone)).hasSize(1);
        assertThat(profiles()).isEqualTo(2);
    }

    /** Người thân đã có tài khoản, cùng số với nhân viên sắp thêm (Q-462). */
    private long familyAccount(String phone) {
        long member = AssignmentFixtures.insert(
                jdbc,
                "INSERT INTO family_member(full_name,phone_number,created_by,created_at)"
                        + " VALUES ('[Người thân trùng số]',?,1,UTC_TIMESTAMP(6))",
                phone);
        return new TestUsers(jdbc, time).family(member).accountId();
    }

    @Test
    void Q_462_linkedFamilyAccountHasNoTemporaryPasswordAndSendsNothing() throws Exception {
        String phone = phone();
        long familyAccount = familyAccount(phone);
        create(
                        withSms(profile("Điều dưỡng", medical, true), phone, true),
                        UUID.randomUUID().toString())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.accountId").value(familyAccount))
                .andExpect(jsonPath("$.account.temporaryPassword").isEmpty())
                .andExpect(jsonPath("$.account.smsSent").value(false));
        assertThat(sentTo(phone)).isEmpty();
    }

    @Test
    void Q_474_rejectedCommandSendsNothing() throws Exception {
        String phone = phone();
        create(
                        withSms(profile("Điều dưỡng", null, true), phone, true),
                        UUID.randomUUID().toString())
                .andExpect(status().isUnprocessableContent());
        assertThat(sentTo(phone)).isEmpty();
    }

    private ResultActions create(Map<String, Object> body, String key) throws Exception {
        return mvc.perform(post("/api/v1/staff")
                .header("Authorization", manager)
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body)));
    }

    private Map<String, Object> profile(String position, Long departmentId, boolean createAccount) {
        var body = new HashMap<String, Object>();
        body.put("fullName", "[" + tag + "] " + position);
        body.put("position", position);
        if (departmentId != null) body.put("departmentId", departmentId);
        if (createAccount) body.put("createAccount", true);
        return body;
    }

    private int profiles() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM staff_profile WHERE full_name LIKE ?", Integer.class, "[" + tag + "]%");
    }

    @Test
    void Q_473_createsProfileAndAccountTogether() throws Exception {
        // Q-493: tên đăng nhập là số điện thoại trong hồ sơ, do hệ thống sinh
        String username = phone();
        String key = UUID.randomUUID().toString();
        var body = json.readTree(create(withSms(profile("Điều dưỡng", medical, true), username, false), key)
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
        create(withSms(profile("Điều dưỡng", medical, true), username, false), key)
                .andExpect(status().isConflict());
        assertThat(profiles()).isEqualTo(1);
    }

    @Test
    void Q_473_withoutCreateAccountCreatesOnlyProfile() throws Exception {
        var body = json.readTree(
                create(profile("Điều dưỡng", medical, false), UUID.randomUUID().toString())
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
    void Q_493_noPhoneUsernameIsStaffId() throws Exception {
        var body = json.readTree(
                create(profile("Bác sĩ", medical, true), UUID.randomUUID().toString())
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString());
        assertThat(body.get("account").get("username").asString())
                .isEqualTo("nv-" + body.get("id").asLong());
    }

    @Test
    void Q_473_positionWithoutSystemRoleRejectsAccount() throws Exception {
        create(profile("Bảo vệ", null, true), UUID.randomUUID().toString())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("POSITION_NOT_SYSTEM_USER"));
        assertThat(profiles()).isZero();
    }

    @Test
    void Q_473_accountOutsideManagerNeedsDepartment() throws Exception {
        create(profile("Điều dưỡng", null, true), UUID.randomUUID().toString())
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("DEPARTMENT_REQUIRED"));
        assertThat(profiles()).isZero();
    }
}
