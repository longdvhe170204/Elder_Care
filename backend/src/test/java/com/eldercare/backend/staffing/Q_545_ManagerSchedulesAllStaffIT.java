package com.eldercare.backend.staffing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.AssignmentKind;
import com.eldercare.backend.administration.account.api.spi.AssignmentView;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.time.TestClockControl;
import com.eldercare.backend.staffing.internal.shift.service.ShiftScheduleService;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.SwitchableUser;
import com.eldercare.backend.support.SwitchableUserConfig;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.fake.administration.FakeAssignments;
import com.eldercare.backend.support.fake.administration.FakeM15Config;
import java.time.Instant;
import java.time.YearMonth;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Q-545 (thay Q-511): Quản lý viện lập lịch cho toàn bộ nhân viên viện, ở phạm vi toàn viện, khu vực, tầng; Trưởng tầng
 * (kể cả tầng mình được giao) chỉ xem lịch, không lập.
 */
@Import({FakeM15Config.class, SwitchableUserConfig.class})
class Q_545_ManagerSchedulesAllStaffIT extends MySqlIntegrationTestBase {

    @Autowired
    ShiftScheduleService service;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    TestClockControl clock;

    @Autowired
    SwitchableUser current;

    @Autowired
    FakeAssignments duties;

    private final YearMonth month = YearMonth.of(2031, 5);
    private TestUsers users;
    private long floor;

    @BeforeEach
    void setup() {
        clock.setTo(Instant.parse("2026-10-24T00:00:00Z"));
        users = new TestUsers(jdbc, time);
        floor = TestUsers.nextId();
    }

    @AfterEach
    void resetClock() {
        clock.reset();
    }

    private void create(String scope, Long id) {
        service.createSchedule(month, scope, id, new Target("M09.SCHEDULE", null, null, id));
    }

    @Test
    void Q_545_manager_createsFloorAreaAndFacilitySchedules() {
        current.set(users.staff(Role.NURSING_HOME_MANAGER).user());
        create("FLOOR", floor);
        create("AREA", TestUsers.nextId());
        create("FACILITY", null);
        assertThat(service.schedules(month, floor)).hasSize(1);
    }

    @Test
    void Q_545_floorManager_ofOwnFloor_cannotCreate() {
        var user = users.staff(Role.FLOOR_MANAGER);
        duties.assign(
                user.staffId(),
                new AssignmentView(
                        AssignmentKind.FLOOR_MANAGER,
                        floor,
                        null,
                        null,
                        null,
                        Instant.parse("2026-01-01T00:00:00Z"),
                        Instant.parse("2032-01-01T00:00:00Z")));
        current.set(user.user());
        assertThatThrownBy(() -> create("FLOOR", floor)).isInstanceOf(PermissionDeniedException.class);
        assertThatThrownBy(() -> create("AREA", floor)).isInstanceOf(PermissionDeniedException.class);
        assertThatThrownBy(() -> create("FACILITY", null))
                .isInstanceOfAny(PermissionDeniedException.class, NotFoundException.class);
    }
}
