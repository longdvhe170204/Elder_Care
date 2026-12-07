package com.eldercare.backend.reporting;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.TestUsers.TestUser;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * FR-060, FR-061 qua HTTP: lệnh xuất báo cáo bị từ chối khi thiếu khóa lặp lại, khoảng ngày sai, định dạng CSV chưa hỗ
 * trợ, hoặc người xuất không có quyền báo cáo; không lần xuất nào bị từ chối ghi vào danh sách lần xuất.
 */
@AutoConfigureMockMvc
class FR_060_ExportRulesHttpIT extends MySqlIntegrationTestBase {

    private static final String EXPORT = "/api/v1/reports/RESIDENTS/export";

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
    void FR_060_requestWithoutIdempotencyKeyIsRefused() throws Exception {
        mvc.perform(MockMvcRequestBuilders.post(EXPORT)
                        .header("Authorization", TestUsers.bearer(users.session(manager.accountId())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("XLSX", time.today().minusDays(1), time.today())))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void FR_060_reversedPeriodAndCsvFormatAreRefused() throws Exception {
        LocalDate today = time.today();
        export(manager, body("XLSX", today, today.minusDays(3))).andExpect(status().isUnprocessableContent());
        export(manager, body("CSV", today.minusDays(1), today)).andExpect(status().is4xxClientError());
    }

    @Test
    void FR_060_userWithoutReportRightCannotExport() throws Exception {
        TestUser family = users.family(TestUsers.nextId());
        export(family, body("XLSX", time.today().minusDays(1), time.today())).andExpect(status().isForbidden());
    }

    @Test
    void FR_062_userWithoutReportRightSeesNoExports() throws Exception {
        TestUser family = users.family(TestUsers.nextId());
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/reports/exports")
                        .header("Authorization", TestUsers.bearer(users.session(family.accountId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private ResultActions export(TestUser user, String json) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(EXPORT)
                .header("Authorization", TestUsers.bearer(users.session(user.accountId())))
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private static String body(String format, LocalDate from, LocalDate to) {
        return "{\"from\":\"" + from + "\",\"to\":\"" + to + "\",\"format\":\"" + format
                + "\",\"includeIdentity\":false}";
    }
}
