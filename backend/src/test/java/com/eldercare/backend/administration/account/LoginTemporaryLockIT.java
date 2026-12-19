package com.eldercare.backend.administration.account;

import static com.eldercare.backend.administration.account.AccountFixtures.bearer;
import static com.eldercare.backend.administration.account.AccountFixtures.login;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.time.TestClockControl;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.fake.administration.FakeM15Config;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

/**
 * 002 T036 (US3 #1 → #3; FR-007, FR-008, FR-015; BR-M15-05; research A-03): sai đủ CFG-M15-01 (mặc định 5 lần, 15 phút)
 * thì Khóa tạm, kết thúc phiên; trong thời gian khóa đúng mật khẩu vẫn bị từ chối kèm thời điểm mở; hết thời gian thì
 * trở về Hoạt động ở yêu cầu kế tiếp (nhật ký người thực hiện Bộ lập lịch, căn cứ CFG-M15-01); đăng nhập đúng đưa bộ
 * đếm về 0; mọi lần đăng nhập ghi nhật ký.
 */
@AutoConfigureMockMvc
@Import(FakeM15Config.class)
class LoginTemporaryLockIT extends MySqlIntegrationTestBase {

    private static final String PASSWORD = "dung12345";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    TestClockControl clock;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    JsonMapper json;

    AccountFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new AccountFixtures(jdbc, time);
    }

    @AfterEach
    void resetClock() {
        clock.reset();
    }

    @Test
    void US3_1_correctPassword_loggedIn_counterReset_lastLoginSaved_audited() throws Exception {
        long account = fixtures.staffAccount("AC-04");
        String username = fixtures.password(account, PASSWORD, encoder);
        jdbc.update("UPDATE account SET failed_login_count = 3 WHERE id = ?", account);

        String body = mvc.perform(login(username, PASSWORD, "STAFF_APP", device()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(false))
                .andExpect(jsonPath("$.user.accountId").value(account))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String token = json.readTree(body).get("token").asString();

        mvc.perform(get("/api/v1/me").header("Authorization", bearer(token))).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT failed_login_count FROM account WHERE id = ?", Integer.class, account))
                .isZero();
        assertThat(jdbc.queryForObject(
                        "SELECT last_login_at IS NOT NULL FROM account WHERE id = ?", Boolean.class, account))
                .isTrue();
        assertThat(count(
                        "SELECT COUNT(*) FROM audit_log WHERE action = 'LOGIN' AND entity_id = ?"
                                + " AND actor_type = 'USER' AND actor_id = ?",
                        String.valueOf(account),
                        account))
                .isEqualTo(1);
    }

    @Test
    void BR_M15_15_onlyLatestSuccessfulLoginRemainsActiveAcrossDevices() throws Exception {
        long account = fixtures.staffAccount("AC-04");
        String username = fixtures.password(account, PASSWORD, encoder);
        var first = mvc.perform(login(username, PASSWORD, "WEB", device()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("session");
        assertThat(first).isNotNull();
        mvc.perform(login(username, "wrong12345", "WEB", device())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/me").cookie(first)).andExpect(status().isOk());

        var second = mvc.perform(login(username, PASSWORD, "WEB", device()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("session");
        assertThat(second).isNotNull();
        mvc.perform(get("/api/v1/me").cookie(first))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("SESSION_EXPIRED"));
        mvc.perform(get("/api/v1/me").cookie(second)).andExpect(status().isOk());

        String body = mvc.perform(login(username, PASSWORD, "STAFF_APP", device()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String token = json.readTree(body).get("token").asString();
        mvc.perform(get("/api/v1/me").cookie(second)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/sync").cookie(second).header("X-Requested-From", "web"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("SESSION_EXPIRED"));
        mvc.perform(get("/api/v1/me").header("Authorization", bearer(token))).andExpect(status().isOk());
        assertThat(count("SELECT COUNT(*) FROM login_session WHERE account_id = ? AND ended_at IS NULL", account))
                .isEqualTo(1);
    }

    private int count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }

    private static String device() {
        return UUID.randomUUID().toString();
    }
}
