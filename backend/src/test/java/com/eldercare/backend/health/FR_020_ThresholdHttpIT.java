package com.eldercare.backend.health;

import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.administration.parameter.api.dto.ParameterKind;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.TestUsers.TestUser;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * FR-020 → FR-023 qua HTTP: Bác sĩ thiết lập ngưỡng mặc định của viện; ngưỡng có hiệu lực ngay hoặc chờ hiệu lực;
 * thiết lập khi đã có phiên bản mở cần lý do; hủy phiên bản chờ hiệu lực cần lý do và chỉ làm một lần; ngưỡng sai thứ tự
 * bị từ chối; vai trò khác bị từ chối.
 */
@AutoConfigureMockMvc
@Transactional
class FR_020_ThresholdHttpIT extends MySqlIntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @MockitoSpyBean
    ParameterApi parameters;

    TestUsers users;
    TestUser doctor;
    long indicator;

    @BeforeEach
    void prepare() throws Exception {
        users = new TestUsers(jdbc, time);
        doctor = users.staff(Role.DOCTOR);
        String code = "THR_HTTP_" + TestUsers.nextId();
        doReturn(new ParameterValue(
                        ParameterCode.CFG_M06_03,
                        ParameterKind.TABLE,
                        JsonMapper.builder()
                                .build()
                                .readTree("{\"" + code + "\":{\"VALUE\":{\"min\":0,\"max\":100}}}")))
                .when(parameters)
                .read(ParameterCode.CFG_M06_03);
        mvc.perform(as(
                                users.staff(Role.NURSING_HOME_MANAGER),
                                MockMvcRequestBuilders.post("/api/v1/vital-sign-catalog"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\",\"name\":\"Threshold " + code
                                + "\",\"unit\":\"%\",\"vitalSign\":true,"
                                + "\"components\":[{\"code\":\"VALUE\",\"name\":\"Value\",\"decimalPlaces\":0}]}"))
                .andExpect(status().isCreated());
        indicator = jdbc.queryForObject(
                "SELECT id FROM catalog_item WHERE code=? ORDER BY id DESC LIMIT 1", Long.class, code);
    }

    @Test
    void FR_020_doctorSetsFacilityThreshold_effectiveNowAndListed() throws Exception {
        set(doctor, time.now().toString(), 90, 94, null).andExpect(status().isCreated());

        list(doctor)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("EFFECTIVE"))
                .andExpect(jsonPath("$[0].scope").value("FACILITY"))
                .andExpect(jsonPath("$[0].components[0].code").value("VALUE"))
                .andExpect(jsonPath("$[0].components[0].dangerBelow").value(90));
    }

    @Test
    void FR_022_secondVersionNeedsReason_pendingVersionCanBeCancelledOnce() throws Exception {
        set(doctor, time.now().toString(), 90, 94, null).andExpect(status().isCreated());
        String later = time.now().plus(Duration.ofDays(1)).toString();

        set(doctor, later, 88, 92, null).andExpect(status().isUnprocessableContent());
        set(doctor, later, 88, 92, "Doctor review").andExpect(status().isCreated());

        list(doctor)
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.status=='PENDING')].components[0].dangerBelow")
                        .value(88));
        long pending = jdbc.queryForObject(
                "SELECT id FROM monitoring_setting WHERE indicator_id=? AND status='PENDING'", Long.class, indicator);

        cancel(doctor, pending, "{\"reason\":\"Entered by mistake\"}").andExpect(status().isOk());
        list(doctor).andExpect(jsonPath("$[?(@.status=='CANCELLED')]").isNotEmpty());
        cancel(doctor, pending, "{\"reason\":\"Again\"}").andExpect(status().isConflict());
    }

    @Test
    void FR_021_invalidThresholdsAreRefused() throws Exception {
        // cận cảnh báo thấp hơn cận nguy hiểm
        set(doctor, time.now().toString(), 94, 90, null).andExpect(status().isUnprocessableContent());
        // thời điểm hiệu lực trước thời điểm lệnh
        set(doctor, time.now().minus(Duration.ofDays(1)).toString(), 90, 94, null)
                .andExpect(status().isConflict());
        // phạm vi sai
        mvc.perform(as(doctor, MockMvcRequestBuilders.post("/api/v1/thresholds"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scope\":\"OTHER\",\"indicatorId\":" + indicator + ",\"effectiveFrom\":\""
                                + time.now() + "\",\"components\":[]}"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void FR_020_otherRolesCannotSet_facilityThresholdCannotBeStopped() throws Exception {
        set(users.staff(Role.CAREGIVER), time.now().toString(), 90, 94, null).andExpect(status().isForbidden());

        set(doctor, time.now().toString(), 90, 94, null).andExpect(status().isCreated());
        long effective = jdbc.queryForObject(
                "SELECT id FROM monitoring_setting WHERE indicator_id=? AND status='EFFECTIVE'", Long.class, indicator);
        mvc.perform(as(doctor, MockMvcRequestBuilders.post("/api/v1/thresholds/{id}/stop", effective))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"No longer needed\"}"))
                .andExpect(status().isConflict());
    }

    private ResultActions set(TestUser user, String effectiveFrom, int dangerBelow, int warningBelow, String reason)
            throws Exception {
        String reasonJson = reason == null ? "" : ",\"reason\":\"" + reason + "\"";
        return mvc.perform(as(user, MockMvcRequestBuilders.post("/api/v1/thresholds"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"scope\":\"FACILITY\",\"indicatorId\":" + indicator + ",\"effectiveFrom\":\""
                        + effectiveFrom + "\"" + reasonJson + ",\"components\":[{\"code\":\"VALUE\",\"dangerBelow\":"
                        + dangerBelow + ",\"warningBelow\":" + warningBelow + "}]}"));
    }

    private ResultActions list(TestUser user) throws Exception {
        return mvc.perform(as(user, MockMvcRequestBuilders.get("/api/v1/thresholds"))
                .param("scope", "FACILITY")
                .param("indicatorId", String.valueOf(indicator)));
    }

    private ResultActions cancel(TestUser user, long id, String json) throws Exception {
        return mvc.perform(as(user, MockMvcRequestBuilders.post("/api/v1/thresholds/{id}/cancel", id))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private MockHttpServletRequestBuilder as(TestUser user, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", TestUsers.bearer(users.session(user.accountId())));
    }
}
