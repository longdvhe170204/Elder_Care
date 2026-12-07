package com.eldercare.backend.reporting;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.TestUsers.TestUser;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * FR-005, FR-060 qua HTTP: khoảng ngày của báo cáo phải đủ hai đầu, đầu không sau cuối và không dài hơn giới hạn
 * CFG-M14-01 (quá giới hạn thì từ chối và nêu giới hạn, không tự cắt); báo cáo tại một ngày là khoảng một ngày; người
 * không có quyền báo cáo bị từ chối.
 */
@AutoConfigureMockMvc
class FR_005_ReportPeriodHttpIT extends MySqlIntegrationTestBase {

    private static final String REPORT = "/api/v1/reports/RESIDENTS";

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
    void FR_005_validPeriodAndSingleDateAreAccepted() throws Exception {
        LocalDate today = time.today();
        get(manager, "from", today.minusDays(6).toString(), "to", today.toString())
                .andExpect(status().isOk());
        get(manager, "date", today.minusDays(1).toString()).andExpect(status().isOk());
    }

    @Test
    void FR_005_missingOrReversedPeriodIsRefused() throws Exception {
        LocalDate today = time.today();
        get(manager).andExpect(status().isUnprocessableContent());
        get(manager, "from", today.toString()).andExpect(status().isUnprocessableContent());
        get(manager, "from", today.toString(), "to", today.minusDays(1).toString())
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void FR_005_periodLongerThanTheLimitIsRefusedWithTheLimit() throws Exception {
        LocalDate today = time.today();
        get(manager, "from", today.minusYears(30).toString(), "to", today.toString())
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("RANGE_EXCEEDS_MAXIMUM"))
                .andExpect(jsonPath("$.maximum").exists());
    }

    @Test
    void FR_005_unknownGroupAndUsersWithoutReportRightAreRefused() throws Exception {
        LocalDate today = time.today();
        mvc.perform(auth(manager, MockMvcRequestBuilders.get("/api/v1/reports/NO_SUCH_GROUP"))
                        .param("date", today.toString()))
                .andExpect(status().is4xxClientError());
        TestUser family = users.family(TestUsers.nextId());
        get(family, "date", today.toString()).andExpect(status().isForbidden());
    }

    private ResultActions get(TestUser user, String... params) throws Exception {
        var request = auth(user, MockMvcRequestBuilders.get(REPORT));
        for (int i = 0; i < params.length; i += 2) request.param(params[i], params[i + 1]);
        return mvc.perform(request);
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder auth(
            TestUser user, org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request) {
        return request.header("Authorization", TestUsers.bearer(users.session(user.accountId())));
    }
}
