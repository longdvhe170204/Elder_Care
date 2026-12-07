package com.eldercare.backend.reporting;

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
 * FR-003, FR-042a qua HTTP: danh mục chỉ tiêu cho mỗi chỉ tiêu mã, nhóm, tên, định nghĩa và nguồn; Quản lý viện thấy cả
 * nhóm sức khỏe, Hành chính không thấy nhóm sức khỏe; người không có quyền báo cáo nhận danh sách rỗng.
 */
@AutoConfigureMockMvc
class FR_003_MetricCatalogHttpIT extends MySqlIntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    TestUsers users;

    @BeforeEach
    void prepare() {
        users = new TestUsers(jdbc, time);
    }

    @Test
    void FR_003_everyMetricHasCodeGroupNameDefinitionAndSource() throws Exception {
        mvc.perform(auth(users.staff(Role.NURSING_HOME_MANAGER), "/api/v1/metric-catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").isNotEmpty())
                .andExpect(jsonPath("$[*].code").isNotEmpty())
                .andExpect(jsonPath("$[?(!@.name)]").isEmpty())
                .andExpect(jsonPath("$[?(!@.definition)]").isEmpty())
                .andExpect(jsonPath("$[?(!@.source)]").isEmpty())
                .andExpect(jsonPath("$[?(@.group=='RESIDENTS')]").isNotEmpty());
    }

    @Test
    void FR_042a_officeStaffDoesNotSeeHealthEventMetrics_managerDoes() throws Exception {
        mvc.perform(auth(users.staff(Role.NURSING_HOME_MANAGER), "/api/v1/metric-catalog"))
                .andExpect(jsonPath("$[?(@.group=='HEALTH_EVENTS')]").isNotEmpty());
        mvc.perform(auth(users.staff(Role.OFFICE_STAFF), "/api/v1/metric-catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.group=='HEALTH_EVENTS')]").isEmpty());
    }

    @Test
    void FR_003_userWithoutReportRightSeesAnEmptyCatalog() throws Exception {
        TestUser family = users.family(TestUsers.nextId());
        mvc.perform(auth(family, "/api/v1/metric-catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private MockHttpServletRequestBuilder auth(TestUser user, String url) {
        return MockMvcRequestBuilders.get(url)
                .header("Authorization", TestUsers.bearer(users.session(user.accountId())));
    }
}
