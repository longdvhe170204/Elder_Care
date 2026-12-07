package com.eldercare.backend.health;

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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-001, FR-002 qua HTTP: chỉ Quản lý viện thêm, sửa, ngừng hiệu lực chỉ số sinh hiệu; sửa cần If-Match; nội dung sai
 * trả 422; vai trò khác trả 403; danh sách phản ánh thay đổi.
 */
@AutoConfigureMockMvc
@Transactional
class FR_002_VitalSignCatalogHttpIT extends MySqlIntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    TestUsers users;
    TestUser manager;
    String code;

    @BeforeEach
    void prepare() {
        users = new TestUsers(jdbc, time);
        manager = users.staff(Role.NURSING_HOME_MANAGER);
        code = "HTTP_CAT_" + TestUsers.nextId();
    }

    @Test
    void FR_002_managerAddsEditsAndDeactivatesIndicator_listFollows() throws Exception {
        String etag = send(manager, body(code, "Indicator A " + code, "mmHg"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("ETag"))
                .andReturn()
                .getResponse()
                .getHeader("ETag");

        list(manager)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code=='" + code + "')].name").value("Indicator A " + code))
                .andExpect(jsonPath("$[?(@.code=='" + code + "')].active").value(true));

        mvc.perform(as(manager, MockMvcRequestBuilders.put("/api/v1/vital-sign-catalog/{id}", idOf(code)))
                        .header("If-Match", etag)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(code, "Indicator B " + code, "kPa")))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"));
        list(manager).andExpect(jsonPath("$[?(@.code=='" + code + "')].unit").value("kPa"));

        mvc.perform(as(manager, MockMvcRequestBuilders.post("/api/v1/vital-sign-catalog/{id}/deactivate", idOf(code)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Replaced by another indicator\"}"))
                .andExpect(status().isOk());
        list(manager).andExpect(jsonPath("$[?(@.code=='" + code + "')].active").value(false));
    }

    @Test
    void FR_002_staleIfMatchIsRefused_codeCannotChange() throws Exception {
        send(manager, body(code, "Indicator A " + code, "mmHg")).andExpect(status().isCreated());
        long id = idOf(code);

        mvc.perform(as(manager, MockMvcRequestBuilders.put("/api/v1/vital-sign-catalog/{id}", id))
                        .header("If-Match", "\"99\"")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(code, "Indicator B " + code, "mmHg")))
                .andExpect(status().isPreconditionFailed());

        String current = mvc.perform(as(manager, MockMvcRequestBuilders.put("/api/v1/vital-sign-catalog/{id}", id))
                        .header("If-Match", etagOf(id))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(code, "Indicator A " + code, "mmHg")))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getHeader("ETag");
        mvc.perform(as(manager, MockMvcRequestBuilders.put("/api/v1/vital-sign-catalog/{id}", id))
                        .header("If-Match", current)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(code + "_X", "Indicator A " + code, "mmHg")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void FR_002_otherRolesAreRefused_invalidContentGives422() throws Exception {
        TestUser nurse = users.staff(Role.NURSING_STAFF);
        send(nurse, body(code, "Indicator A " + code, "mmHg")).andExpect(status().isForbidden());

        send(
                        manager,
                        "{\"code\":\"" + code + "\",\"name\":\"No components\",\"unit\":\"mmHg\",\"vitalSign\":true,"
                                + "\"components\":[]}")
                .andExpect(status().isUnprocessableEntity());
        send(manager, body(code, " ", "mmHg")).andExpect(status().isUnprocessableEntity());
    }

    private ResultActions send(TestUser user, String json) throws Exception {
        return mvc.perform(as(user, MockMvcRequestBuilders.post("/api/v1/vital-sign-catalog"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions list(TestUser user) throws Exception {
        return mvc.perform(as(user, MockMvcRequestBuilders.get("/api/v1/vital-sign-catalog")));
    }

    private long idOf(String indicatorCode) {
        return jdbc.queryForObject(
                "SELECT id FROM catalog_item WHERE code=? ORDER BY id DESC LIMIT 1", Long.class, indicatorCode);
    }

    private String etagOf(long id) {
        return "\"" + jdbc.queryForObject("SELECT version FROM catalog_item WHERE id=?", Integer.class, id) + "\"";
    }

    private static String body(String indicatorCode, String name, String unit) {
        return "{\"code\":\"" + indicatorCode + "\",\"name\":\"" + name + "\",\"unit\":\"" + unit
                + "\",\"vitalSign\":true,\"components\":[{\"code\":\"VALUE\",\"name\":\"Value\",\"decimalPlaces\":0}]}";
    }

    private MockHttpServletRequestBuilder as(TestUser user, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", TestUsers.bearer(users.session(user.accountId())));
    }
}
