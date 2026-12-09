package com.eldercare.backend.administration.account;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Đọc quyền qua HTTP: tài khoản đăng nhập xem được quyền hiệu lực của chính mình; danh sách vai trò và quyền của vai
 * trò có dữ liệu; không có phiên đăng nhập thì bị từ chối.
 */
@AutoConfigureMockMvc
class FR_070_PermissionReadHttpIT extends MySqlIntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    String manager;
    String officeStaff;

    @BeforeEach
    void prepare() {
        var users = new TestUsers(jdbc, time);
        manager = TestUsers.bearer(
                users.session(users.staff(Role.NURSING_HOME_MANAGER).accountId()));
        officeStaff =
                TestUsers.bearer(users.session(users.staff(Role.OFFICE_STAFF).accountId()));
    }

    @Test
    void FR_070_loggedInUserReadsOwnEffectivePermissions() throws Exception {
        mvc.perform(get("/api/v1/me/permissions").header("Authorization", officeStaff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").isNotEmpty());
    }

    @Test
    void FR_070_managerListsRolesAndTheirPermissions() throws Exception {
        mvc.perform(get("/api/v1/roles").header("Authorization", manager))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").isNotEmpty());
        mvc.perform(get("/api/v1/roles/AC-01/permissions").header("Authorization", manager))
                .andExpect(status().isOk());
    }

    @Test
    void FR_070_permissionsRequireASession() throws Exception {
        mvc.perform(get("/api/v1/me/permissions")).andExpect(status().isUnauthorized());
    }
}
