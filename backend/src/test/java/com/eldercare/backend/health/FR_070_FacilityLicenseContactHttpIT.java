package com.eldercare.backend.health;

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
 * FR-070, FR-071, FR-075 qua HTTP: Quản lý viện lưu giấy phép và đổi số liên hệ của viện; Bác sĩ xem được giấy phép;
 * vai trò khác bị từ chối; số liên hệ đổi có kiểm phiên bản và không được để trống.
 */
@AutoConfigureMockMvc
@Transactional
class FR_070_FacilityLicenseContactHttpIT extends MySqlIntegrationTestBase {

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
    void FR_071_managerSavesLicense_doctorViewsIt_nurseIsRefused() throws Exception {
        String number = "GP-HTTP-" + TestUsers.nextId();

        post(manager, "/api/v1/facility-licenses", license(number, true)).andExpect(status().isCreated());

        TestUser doctor = users.staff(Role.DOCTOR);
        get(doctor, "/api/v1/facility-licenses")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.number=='" + number + "')].coversMedicalPractice")
                        .value(true))
                .andExpect(jsonPath("$[?(@.number=='" + number + "')].active").value(true));

        TestUser nurse = users.staff(Role.NURSING_STAFF);
        get(nurse, "/api/v1/facility-licenses").andExpect(status().isForbidden());
        post(nurse, "/api/v1/facility-licenses", license(number + "-N", true)).andExpect(status().isForbidden());
    }

    @Test
    void FR_071_licenseWithExpiryBeforeIssueIsRefused() throws Exception {
        String invalid = "{\"number\":\"GP-BAD\",\"issuer\":\"Health Department\",\"issuedOn\":\"2026-05-01\","
                + "\"expiresOn\":\"2026-04-01\",\"coversMedicalPractice\":true,\"scopes\":[\"X\"]}";
        post(manager, "/api/v1/facility-licenses", invalid).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void FR_070_contactIsCreatedThenChangedWithVersionCheck_blankIsRefused() throws Exception {
        put(manager, "\"0\"", "{\"phoneNumber\":\"0900000001\",\"note\":\"Front desk\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneNumber").value("0900000001"));
        get(manager, "/api/v1/facility-contact")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneNumber").value("0900000001"))
                .andExpect(jsonPath("$.note").value("Front desk"));

        put(manager, "\"9\"", "{\"phoneNumber\":\"0900000002\"}").andExpect(status().isPreconditionFailed());
        put(manager, "\"0\"", "{\"phoneNumber\":\"0900000002\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneNumber").value("0900000002"));
        put(manager, "\"0\"", "{\"phoneNumber\":\"0900000003\"}").andExpect(status().isPreconditionFailed());
        put(manager, "\"1\"", "{\"phoneNumber\":\" \"}").andExpect(status().is4xxClientError());
        put(users.staff(Role.NURSING_STAFF), "\"1\"", "{\"phoneNumber\":\"0900000003\"}")
                .andExpect(status().isForbidden());
    }

    private static String license(String number, boolean medical) {
        return "{\"number\":\"" + number + "\",\"issuer\":\"Health Department\",\"issuedOn\":\"2020-01-01\","
                + "\"expiresOn\":\"2099-01-01\",\"coversMedicalPractice\":" + medical + ",\"scopes\":[\"SC-"
                + TestUsers.nextId() + "\"]}";
    }

    private ResultActions get(TestUser user, String url) throws Exception {
        return mvc.perform(as(user, MockMvcRequestBuilders.get(url)));
    }

    private ResultActions post(TestUser user, String url, String json) throws Exception {
        return mvc.perform(as(user, MockMvcRequestBuilders.post(url))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions put(TestUser user, String ifMatch, String json) throws Exception {
        return mvc.perform(as(user, MockMvcRequestBuilders.put("/api/v1/facility-contact"))
                .header("If-Match", ifMatch)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private MockHttpServletRequestBuilder as(TestUser user, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", TestUsers.bearer(users.session(user.accountId())));
    }
}
