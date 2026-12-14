package com.eldercare.backend.roombedallocation;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.fake.administration.FakeM15Config;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * UC-37: Bác sĩ khoanh vùng lây nhiễm nên đọc được danh sách khu vực, tầng để chọn phạm vi, dù không có quyền cấu hình
 * phòng, giường.
 */
@AutoConfigureMockMvc
@Import(FakeM15Config.class)
class FR_001_ContainmentStructureReadIT extends MySqlIntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Test
    void theDoctorReadsAreasAndFloorsToChooseAContainmentScope() throws Exception {
        for (String path : new String[] {"/api/v1/areas", "/api/v1/floors"}) {
            assertThat(status(path, Role.DOCTOR)).as(path).isEqualTo(200);
            assertThat(status(path, Role.CAREGIVER)).as(path).isEqualTo(403);
        }
        assertThat(status("/api/v1/rooms", Role.DOCTOR)).isEqualTo(403);
    }

    private int status(String path, Role role) throws Exception {
        var users = new TestUsers(jdbc, time);
        var token = TestUsers.bearer(users.session(users.staff(role).accountId()));
        return mvc.perform(MockMvcRequestBuilders.get(path).header("Authorization", token))
                .andReturn()
                .getResponse()
                .getStatus();
    }
}
