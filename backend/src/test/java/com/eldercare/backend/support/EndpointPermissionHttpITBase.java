package com.eldercare.backend.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Cơ sở cho test phân quyền đọc một endpoint qua HTTP: nhân viên bếp và người cao tuổi bị từ chối (403); Quản lý viện
 * không bị từ chối (không 401, không 403).
 */
@AutoConfigureMockMvc
public abstract class EndpointPermissionHttpITBase extends MySqlIntegrationTestBase {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    private String manager;
    private String kitchenStaff;
    private String resident;

    @BeforeEach
    void startSessions() {
        var users = new TestUsers(jdbc, time);
        manager = TestUsers.bearer(
                users.session(users.staff(Role.NURSING_HOME_MANAGER).accountId()));
        kitchenStaff =
                TestUsers.bearer(users.session(users.staff(Role.KITCHEN_STAFF).accountId()));
        resident = TestUsers.bearer(users.session(users.staff(Role.RESIDENT).accountId()));
    }

    protected void assertKitchenStaffForbidden(String path) throws Exception {
        assertThat(statusOf(path, kitchenStaff))
                .as("GET %s as kitchen staff", path)
                .isEqualTo(403);
    }

    protected void assertResidentForbidden(String path) throws Exception {
        assertThat(statusOf(path, resident)).as("GET %s as resident", path).isEqualTo(403);
    }

    protected void assertManagerNotForbidden(String path) throws Exception {
        assertThat(statusOf(path, manager)).as("GET %s as manager", path).isNotIn(401, 403);
    }

    protected void assertStaffNotForbidden(String path, Role role) throws Exception {
        var users = new TestUsers(jdbc, time);
        var token = TestUsers.bearer(users.session(users.staff(role).accountId()));
        assertThat(statusOf(path, token)).as("GET %s as %s", path, role).isNotIn(401, 403);
    }

    private int statusOf(String path, String token) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(path).header("Authorization", token))
                .andReturn()
                .getResponse()
                .getStatus();
    }
}
