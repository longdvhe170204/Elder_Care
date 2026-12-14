package com.eldercare.backend.nutrition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.eldercare.backend.administration.account.api.spi.AssignmentKind;
import com.eldercare.backend.administration.account.api.spi.AssignmentView;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.fake.administration.FakeAssignments;
import com.eldercare.backend.support.fake.administration.FakeM15Config;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * BR-M08-14, Q-523: Nhân viên chăm sóc xem chế độ ăn trong hồ sơ người cao tuổi mình được phân công để đối chiếu khi phục
 * vụ; người ngoài phân công thì không.
 */
@AutoConfigureMockMvc
@Import(FakeM15Config.class)
class CareStaffDietViewIT extends MySqlIntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    FakeAssignments assignments;

    @Test
    void BR_M08_14_careStaffReadsTheDietOfAnAssignedResidentOnly() throws Exception {
        var users = new TestUsers(jdbc, time);
        var caregiver = users.staff(Role.CAREGIVER);
        long assigned = TestUsers.nextId();
        var now = time.now();
        assignments.assign(
                caregiver.user().staffId().orElseThrow(),
                new AssignmentView(
                        AssignmentKind.SHIFT_MEMBER,
                        null,
                        null,
                        assigned,
                        TestUsers.nextId(),
                        now.minus(Duration.ofHours(1)),
                        now.plus(Duration.ofHours(7))));
        String token = TestUsers.bearer(users.session(caregiver.accountId()));

        assertThat(status(assigned, token)).isEqualTo(200);
        assertThat(status(TestUsers.nextId(), token)).isIn(403, 404);
    }

    private int status(long resident, String token) throws Exception {
        return mvc.perform(get("/api/v1/residents/" + resident + "/diet-assignments")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andReturn()
                .getResponse()
                .getStatus();
    }
}
