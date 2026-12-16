package com.eldercare.backend.notification;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.TestUsers;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/**
 * FR-039, FR-040 qua HTTP: chỉ Quản lý viện xem và đổi kênh thông báo; danh sách kèm ETag; đổi với ETag cũ bị từ chối
 * (412); đổi đúng ETag thì ETag mới khác ETag cũ.
 */
@AutoConfigureMockMvc
class FR_039_ChannelConfigHttpIT extends MySqlIntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    JsonMapper json;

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

    /** Trả kênh SMS về mặc định tắt: để bật thì test chạy sau trên cùng schema có thêm một lần gửi qua SMS. */
    @AfterEach
    void disableSmsAgain() {
        jdbc.update("UPDATE catalog_item SET attributes = JSON_SET(attributes, '$.enabled', CAST('false' AS JSON))"
                + " WHERE catalog_type = 'M13.NOTIFICATION_CHANNEL' AND code = 'SMS'");
    }

    @Test
    void FR_039_managerListsChannelsWithAnETag() throws Exception {
        mvc.perform(get("/api/v1/notification-channels").header("Authorization", manager))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andExpect(jsonPath("$[?(@.code=='SMS')]").isNotEmpty());
    }

    @Test
    void FR_039_otherStaffCannotListOrChangeChannels() throws Exception {
        mvc.perform(get("/api/v1/notification-channels").header("Authorization", officeStaff))
                .andExpect(status().isForbidden());
        change(officeStaff, "SMS", "\"1\"", true, "Thử đổi kênh").andExpect(status().isForbidden());
    }

    @Test
    void FR_040_changeWithAStaleETagIsRefused() throws Exception {
        change(manager, "SMS", "\"stale\"", true, "Thử đổi kênh").andExpect(status().isPreconditionFailed());
    }

    @Test
    void FR_040_changeWithTheCurrentETagReturnsANewETag() throws Exception {
        String etag = mvc.perform(get("/api/v1/notification-channels").header("Authorization", manager))
                .andReturn()
                .getResponse()
                .getHeader("ETag");
        String changed = change(manager, "SMS", etag, true, "Giữ nguyên kênh để kiểm tra")
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andReturn()
                .getResponse()
                .getHeader("ETag");
        org.assertj.core.api.Assertions.assertThat(changed).isNotEqualTo(etag);
    }

    private ResultActions change(String token, String code, String ifMatch, boolean enabled, String reason)
            throws Exception {
        return mvc.perform(put("/api/v1/notification-channels/" + code)
                .header("Authorization", token)
                .header("If-Match", ifMatch)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("code", code, "enabled", enabled, "reason", reason))));
    }
}
