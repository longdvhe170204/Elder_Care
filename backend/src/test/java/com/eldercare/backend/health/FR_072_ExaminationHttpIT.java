package com.eldercare.backend.health;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.administration.account.api.spi.AssignmentKind;
import com.eldercare.backend.administration.account.api.spi.AssignmentView;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.TestUsers.TestUser;
import com.eldercare.backend.support.fake.administration.FakeAssignments;
import com.eldercare.backend.support.fake.administration.FakeM15Config;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-072 → FR-074 qua HTTP: nhân viên được phân công người cao tuổi ghi và xem bản ghi khám, mới nhất trước; người
 * ngoài phạm vi không thấy người đó; nội dung thiếu bị từ chối.
 */
@AutoConfigureMockMvc
@Import(FakeM15Config.class)
@Transactional
class FR_072_ExaminationHttpIT extends MySqlIntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    FakeAssignments assignments;

    TestUsers users;
    long resident;

    @BeforeEach
    void prepare() {
        users = new TestUsers(jdbc, time);
        resident = TestUsers.nextId();
    }

    @Test
    void FR_072_assignedNurseRecordsExternalExaminations_listIsNewestFirst() throws Exception {
        TestUser nurse = assigned(Role.NURSING_STAFF);

        record(nurse, "RESULT", "Blood test normal", time.now().minus(Duration.ofHours(2)))
                .andExpect(status().isCreated());
        record(nurse, "DIAGNOSIS", "Pneumonia", time.now().minus(Duration.ofMinutes(1)))
                .andExpect(status().isCreated());

        mvc.perform(as(nurse, MockMvcRequestBuilders.get("/api/v1/residents/{id}/examinations", resident)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("DIAGNOSIS"))
                .andExpect(jsonPath("$[1].type").value("RESULT"))
                .andExpect(jsonPath("$[0].externalFacilityName").value("City Hospital"))
                .andExpect(jsonPath("$[0].atFacility").value(false));
    }

    @Test
    void FR_072_staffOutsideTheAssignmentDoNotSeeTheResident() throws Exception {
        TestUser outsider = users.staff(Role.NURSING_STAFF);

        record(outsider, "RESULT", "Blood test normal", time.now().minus(Duration.ofHours(1)))
                .andExpect(status().isNotFound());
        mvc.perform(as(outsider, MockMvcRequestBuilders.get("/api/v1/residents/{id}/examinations", resident)))
                .andExpect(status().isNotFound());
    }

    @Test
    void FR_072_contentWithoutTextOrWithUnknownTypeIsRefused() throws Exception {
        TestUser nurse = assigned(Role.NURSING_STAFF);

        record(nurse, "RESULT", " ", time.now().minus(Duration.ofHours(1))).andExpect(status().is4xxClientError());
        record(nurse, "UNKNOWN", "Something", time.now().minus(Duration.ofHours(1)))
                .andExpect(status().is4xxClientError());
    }

    private TestUser assigned(Role role) {
        TestUser user = users.staff(role);
        assignments.assign(
                user.staffId(),
                new AssignmentView(
                        AssignmentKind.SHIFT_MEMBER,
                        null,
                        null,
                        resident,
                        TestUsers.nextId(),
                        time.now().minus(Duration.ofHours(1)),
                        time.now().plus(Duration.ofHours(7))));
        return user;
    }

    private ResultActions record(TestUser user, String type, String content, java.time.Instant performedAt)
            throws Exception {
        return mvc.perform(as(user, MockMvcRequestBuilders.post("/api/v1/residents/{id}/examinations", resident))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"" + type + "\",\"content\":\"" + content
                        + "\",\"atFacility\":false,\"externalFacilityName\":\"City Hospital\","
                        + "\"externalPerformerName\":\"Dr Lan\",\"performedAt\":\"" + performedAt + "\"}"));
    }

    private MockHttpServletRequestBuilder as(TestUser user, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", TestUsers.bearer(users.session(user.accountId())));
    }
}
