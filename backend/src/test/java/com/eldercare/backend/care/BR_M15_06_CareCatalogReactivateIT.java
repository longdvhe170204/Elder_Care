package com.eldercare.backend.care;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.*;
import com.eldercare.backend.support.SwitchableUserConfig;
import com.eldercare.backend.support.fake.administration.*;
import com.eldercare.backend.support.fake.resident.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * BR-M15-06, Q-271: mục Danh mục chăm sóc đã Ngừng hiệu lực được Quản lý viện bật lại; trùng tên mục đang Hiệu lực thì
 * 409 DUPLICATE_NAME (lỗi thấy khi kiểm thử 2026-12-07: chỉ có lệnh Ngừng hiệu lực, không bật lại được).
 */
@AutoConfigureMockMvc
@WithMockUser
@Transactional
@Import({SwitchableUserConfig.class, FakeM15Config.class, FakeM01Config.class})
class BR_M15_06_CareCatalogReactivateIT extends MySqlIntegrationTestBase {
    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    SwitchableUser user;

    @Autowired
    JsonMapper json;

    private static final String REASON = "{\"reason\":\"Kiểm thử bật lại\"}";

    @BeforeEach
    void manager() {
        user.set(new TestUsers(jdbc, time).staff(Role.NURSING_HOME_MANAGER).user());
    }

    private MockHttpServletRequestBuilder write(MockHttpServletRequestBuilder request, String body) {
        var r = request.header("Idempotency-Key", "reactivate-" + TestUsers.nextId());
        return body == null ? r : r.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private JsonNode find(String path, String name) throws Exception {
        var body = mvc.perform(get(path))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        for (var row : json.readTree(body)) if (name.equals(row.get("name").asString())) return row;
        throw new AssertionError("Không thấy " + name + " ở " + path);
    }

    private long taskType(String name, String status) throws Exception {
        long id = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO catalog_item(id,catalog_type,module,name,status,attributes) VALUES(?,'M04.TASK_TYPE','M04',?,?,?)",
                id,
                name,
                status,
                "{\"group\":\"OTHER\",\"professional\":false,\"resultType\":\"PERFORMED\",\"defaultRole\":\"CAREGIVER\",\"defaultImportance\":\"NORMAL\",\"billable\":false,\"certificates\":[]}");
        return find("/api/v1/task-types", name).get("id").asLong();
    }

    @Test
    void BR_M15_06_inactiveTaskTypeIsReactivated() throws Exception {
        String name = "Loại bật lại " + TestUsers.nextId();
        long id = taskType(name, "INACTIVE");
        mvc.perform(write(post("/api/v1/task-types/" + id + "/reactivate"), REASON))
                .andExpect(status().isOk());
        Assertions.assertEquals(
                "ACTIVE", find("/api/v1/task-types", name).get("status").asString());
        // Mục đang hiệu lực thì không bật lại
        mvc.perform(write(post("/api/v1/task-types/" + id + "/reactivate"), REASON))
                .andExpect(status().isConflict());
    }

    @Test
    void BR_M15_06_duplicateActiveNameRejected() throws Exception {
        String name = "Loại trùng tên " + TestUsers.nextId();
        taskType(name, "ACTIVE");
        long id = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO catalog_item(id,catalog_type,module,name,status,attributes) VALUES(?,'M04.TASK_TYPE','M04',?,'INACTIVE',?)",
                id,
                name,
                "{\"group\":\"OTHER\",\"professional\":false,\"resultType\":\"PERFORMED\",\"defaultRole\":\"CAREGIVER\",\"defaultImportance\":\"NORMAL\",\"billable\":false,\"certificates\":[]}");
        long publicId = 0;
        var body =
                mvc.perform(get("/api/v1/task-types")).andReturn().getResponse().getContentAsString();
        for (var row : json.readTree(body))
            if (name.equals(row.get("name").asString())
                    && "INACTIVE".equals(row.get("status").asString()))
                publicId = row.get("id").asLong();
        mvc.perform(write(post("/api/v1/task-types/" + publicId + "/reactivate"), REASON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("DUPLICATE_NAME"));
    }

    @Test
    void BR_M15_06_routineDeactivatedThenReactivatedFromTomorrow() throws Exception {
        String name = "Mốc bật lại " + TestUsers.nextId();
        mvc.perform(write(post("/api/v1/daily-routines"), "{\"name\":\"" + name + "\",\"time\":\"10:00\"}"))
                .andExpect(status().isCreated());
        var row = find("/api/v1/daily-routines", name);
        mvc.perform(write(post("/api/v1/daily-routines/" + row.get("id").asLong() + "/deactivate"), null)
                        .header("If-Match", "\"" + row.get("version").asInt() + "\""))
                .andExpect(status().isOk());
        row = find("/api/v1/daily-routines", name);
        Assertions.assertFalse(row.get("active").asBoolean());

        mvc.perform(write(post("/api/v1/daily-routines/" + row.get("id").asLong() + "/reactivate"), null)
                        .header("If-Match", "\"" + row.get("version").asInt() + "\""))
                .andExpect(status().isOk());
        row = find("/api/v1/daily-routines", name);
        Assertions.assertTrue(row.get("active").asBoolean());
        Assertions.assertEquals(
                time.today().plusDays(1).toString(), row.get("effectiveFrom").asString());
    }

    @Test
    void BR_M15_06_reasonTypeDeactivatedThenReactivated() throws Exception {
        String name = "Lý do bật lại " + TestUsers.nextId();
        mvc.perform(write(post("/api/v1/non-performance-reason-types"), "{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated());
        long id = find("/api/v1/non-performance-reason-types", name).get("id").asLong();
        mvc.perform(write(post("/api/v1/non-performance-reason-types/" + id + "/deactivate"), REASON))
                .andExpect(status().isOk());
        mvc.perform(write(post("/api/v1/non-performance-reason-types/" + id + "/reactivate"), REASON))
                .andExpect(status().isOk());
        Assertions.assertEquals(
                "ACTIVE",
                find("/api/v1/non-performance-reason-types", name).get("status").asString());
    }
}
