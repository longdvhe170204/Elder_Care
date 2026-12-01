package com.eldercare.backend.administration.account;

import static com.eldercare.backend.administration.account.AccountFixtures.bearer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.fake.administration.FakeM15Config;
import com.eldercare.backend.support.fake.administration.FakeStaffProfiles;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * 002 T027 (US2 #1 → #3; FR-002 → FR-004a, FR-006): Quản lý viện tạo tài khoản nhân viên cho hồ sơ Đang làm việc có
 * chức danh dùng hệ thống, ít nhất một vai trò nhân viên; mỗi hồ sơ tối đa một tài khoản; tài khoản Hoạt động, buộc đổi
 * mật khẩu, mật khẩu tạm trả một lần, nhật ký ghi lần tạo. Chỉ Quản lý viện (Hành chính chỉ với tài khoản người thân,
 * chú thích ¹²).
 */
@AutoConfigureMockMvc
@Import(FakeM15Config.class)
class StaffAccountCreationIT extends MySqlIntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    FakeStaffProfiles staffProfiles;

    AccountFixtures fixtures;
    String manager;

    @BeforeEach
    void managerSignedIn() {
        fixtures = new AccountFixtures(jdbc, time);
        manager = fixtures.session(fixtures.staffAccount("AC-01"));
    }

    @Test
    void US2_1_workingStaffWithSystemPosition_createdActive_mustChangePassword_audited() throws Exception {
        long staffId = AccountFixtures.nextId();
        staffProfiles.staff(staffId, Role.NURSING_STAFF);

        String phone = phoneOf(staffId);
        staffProfiles.phone(staffId, "+84 " + phone.substring(1));
        create(manager, staffId, "AC-04")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(phone))
                .andExpect(jsonPath("$.type").value("STAFF"))
                .andExpect(jsonPath("$.staffId").value(staffId))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.roles[0]").value("AC-04"))
                .andExpect(jsonPath("$.temporaryPassword").isNotEmpty());

        long accountId = jdbc.queryForObject("SELECT id FROM account WHERE staff_id = ?", Long.class, staffId);
        assertThat(jdbc.queryForObject(
                        "SELECT must_change_password FROM account WHERE id = ?", Boolean.class, accountId))
                .isTrue();
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM audit_log WHERE action = 'ACCOUNT_CREATED' AND entity_id = ?",
                        Integer.class,
                        String.valueOf(accountId)))
                .isEqualTo(1);
    }

    /** Q-493 (FR-001a): không có số thì nv-id hồ sơ; tên đã có (người cũ đã đổi số) thì thêm -2. */
    @Test
    void FR_001a_noPhone_prefixedId_takenName_suffixed() throws Exception {
        long noPhone = AccountFixtures.nextId();
        staffProfiles.staff(noPhone, Role.NURSING_STAFF);
        create(manager, noPhone, "AC-04")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("nv-" + noPhone));

        long first = AccountFixtures.nextId();
        long second = AccountFixtures.nextId();
        String phone = phoneOf(first);
        staffProfiles.staff(first, Role.NURSING_STAFF).phone(first, phone);
        create(manager, first, "AC-04").andExpect(jsonPath("$.username").value(phone));
        staffProfiles.phone(first, phoneOf(second));
        staffProfiles.staff(second, Role.NURSING_STAFF).phone(second, phone);
        create(manager, second, "AC-04")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(phone + "-2"));
    }

    private static String phoneOf(long id) {
        return "09" + String.format("%08d", id % 100_000_000);
    }

    private ResultActions create(String token, long staffId, String... roles) throws Exception {
        String roleJson = roles.length == 0 ? "" : "\"" + String.join("\",\"", roles) + "\"";
        return mvc.perform(post("/api/v1/accounts")
                .header("Authorization", bearer(token))
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"staffId\":" + staffId + ",\"roles\":[" + roleJson + "]}"));
    }
}
