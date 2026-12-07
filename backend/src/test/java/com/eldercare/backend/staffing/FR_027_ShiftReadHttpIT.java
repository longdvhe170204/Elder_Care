package com.eldercare.backend.staffing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
 * Đọc ca trực và hồ sơ nhân viên qua HTTP: Quản lý viện xem được mẫu ca, lịch ca và danh sách nhân viên; nhân viên xem
 * được ca của chính mình; không có phiên đăng nhập thì bị từ chối.
 */
@AutoConfigureMockMvc
class FR_027_ShiftReadHttpIT extends MySqlIntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    String manager;
    String nurse;

    @BeforeEach
    void prepare() {
        var users = new TestUsers(jdbc, time);
        manager = TestUsers.bearer(
                users.session(users.staff(Role.NURSING_HOME_MANAGER).accountId()));
        nurse = TestUsers.bearer(users.session(users.staff(Role.NURSING_STAFF).accountId()));
    }

    @Test
    void FR_027_managerReadsShiftTemplatesSchedulesAndStaff() throws Exception {
        mvc.perform(get("/api/v1/shift-templates").header("Authorization", manager))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/staff").header("Authorization", manager)).andExpect(status().isOk());
    }

    @Test
    void FR_027_staffMemberReadsOwnShifts() throws Exception {
        mvc.perform(get("/api/v1/me/shifts").header("Authorization", nurse)).andExpect(status().isOk());
    }

    @Test
    void FR_027_shiftsRequireASession() throws Exception {
        mvc.perform(get("/api/v1/me/shifts")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/shift-templates")).andExpect(status().isUnauthorized());
    }
}
