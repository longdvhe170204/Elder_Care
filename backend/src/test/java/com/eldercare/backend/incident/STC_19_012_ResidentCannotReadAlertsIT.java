package com.eldercare.backend.incident;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.support.TestUsers;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Báo lỗi hệ thống STC-19-012: phiên người cao tuổi (AC-16) không có quyền cảnh báo, sự cố nên không đọc được danh sách
 * cảnh báo, sự cố (app người cao tuổi không hiện dữ liệu sức khỏe).
 */
class STC_19_012_ResidentCannotReadAlertsIT extends SosTestBase {
    @Test
    void residentSessionIsRefusedTheAlertAndIncidentLists() throws Exception {
        press("stc19012").andExpect(status().isCreated());
        var testUsers = new TestUsers(jdbc, time);
        var session = TestUsers.bearer(testUsers.session(testUsers.resident(TestUsers.nextId())));

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/alerts").header("Authorization", session))
                .andExpect(status().isForbidden());
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/incidents").header("Authorization", session))
                .andExpect(status().isForbidden());
    }
}
