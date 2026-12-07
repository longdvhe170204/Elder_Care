package com.eldercare.backend.reporting;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.TestUsers.TestUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * FR-020, FR-021 (research O-06) qua HTTP: dashboard trả khối theo vai trò kèm ETag; gọi lại với {@code If-None-Match}
 * thì 304 khi nội dung không đổi (web hỏi lại mỗi 30 giây); ETag khác đi khi gửi giá trị lạ; người không có quyền báo
 * cáo bị từ chối.
 */
@AutoConfigureMockMvc
class FR_020_DashboardHttpIT extends MySqlIntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    TestUsers users;
    TestUser manager;

    @BeforeEach
    void prepare() {
        users = new TestUsers(jdbc, time);
        manager = users.staff(Role.NURSING_HOME_MANAGER);
    }

    @Test
    void FR_020_managerGetsBlocksWithEtag_sameEtagGives304() throws Exception {
        String etag = mvc.perform(auth(manager, MockMvcRequestBuilders.get("/api/v1/dashboard")))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andExpect(jsonPath("$.blocks").isArray())
                .andExpect(jsonPath("$.blocks.length()").isNotEmpty())
                .andReturn()
                .getResponse()
                .getHeader("ETag");

        mvc.perform(auth(manager, MockMvcRequestBuilders.get("/api/v1/dashboard"))
                        .header("If-None-Match", etag))
                .andExpect(status().isNotModified());
        mvc.perform(auth(manager, MockMvcRequestBuilders.get("/api/v1/dashboard"))
                        .header("If-None-Match", "\"unknown\""))
                .andExpect(status().isOk());
    }

    @Test
    void FR_020_userWithoutReportRightIsRefused() throws Exception {
        TestUser family = users.family(TestUsers.nextId());
        mvc.perform(auth(family, MockMvcRequestBuilders.get("/api/v1/dashboard")))
                .andExpect(status().isForbidden());
    }

    private MockHttpServletRequestBuilder auth(TestUser user, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", TestUsers.bearer(users.session(user.accountId())));
    }
}
