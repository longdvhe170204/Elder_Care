package com.eldercare.backend.care;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.administration.account.api.spi.AssignmentKind;
import com.eldercare.backend.administration.account.api.spi.AssignmentView;
import com.eldercare.backend.care.api.spi.ShiftStaffPort.CareAssignmentView;
import com.eldercare.backend.care.api.spi.ShiftStaffPort.ShiftMemberView;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.support.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Q-475: Điều dưỡng phụ trách người cao tuổi trong ca thấy việc của Nhân viên chăm sóc của người đó trên checklist và ghi
 * kết quả thay, không cần lý do; Điều dưỡng không phụ trách người đó thì không ghi được.
 */
class Q475_NurseOnBehalfIT extends CareResultTestBase {

    private TestUsers.TestUser nurse(boolean assignedToResident) {
        var nurse = new TestUsers(jdbc, time).staff(Role.NURSING_STAFF);
        assignments.assign(
                nurse.staffId(),
                new AssignmentView(
                        AssignmentKind.SHIFT_MEMBER,
                        floor,
                        null,
                        null,
                        shift,
                        time.now().minusSeconds(3600),
                        null));
        shifts.members(
                shift,
                List.of(
                        new ShiftMemberView(performer, Role.FLOOR_MANAGER),
                        new ShiftMemberView(nurse.staffId(), Role.NURSING_STAFF)));
        shifts.onShift(nurse.staffId(), time.now(), true);
        if (assignedToResident)
            shifts.assignments(
                    resident, shift, List.of(new CareAssignmentView(nurse.staffId(), Role.NURSING_STAFF, true)));
        return nurse;
    }

    @org.springframework.beans.factory.annotation.Autowired
    com.eldercare.backend.administration.account.api.AccountApi accountApi;

    private String performerName() {
        var account = accountApi.byStaff(performer).orElseThrow();
        return accountApi.fullName(account.accountId()).orElse(Long.toString(performer));
    }

    @Test
    void Q475_assignedNurseSeesCaregiverTaskAndRecordsOnBehalf() throws Exception {
        var nurse = nurse(true);
        user.set(nurse.user());

        mvc.perform(get("/api/v1/checklist").param("shiftId", Long.toString(shift)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks[?(@.id==" + task + ")].allowedCommands[*]")
                        .value(org.hamcrest.Matchers.hasItem("record")))
                .andExpect(
                        jsonPath("$.tasks[?(@.id==" + task + ")].onBehalf").value(org.hamcrest.Matchers.contains(true)))
                // Người phụ trách là Nhân viên chăm sóc của việc, không phải Điều dưỡng đang xem
                .andExpect(jsonPath("$.tasks[?(@.id==" + task + ")].performer")
                        .value(org.hamcrest.Matchers.contains(performerName())));

        record("{\"numericValue\":100,\"performedAt\":\"" + time.now() + "\"}").andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT result_permission_basis FROM care_task WHERE id=?", String.class, task))
                .isEqualTo("NURSE_ON_BEHALF");
        assertThat(jdbc.queryForObject("SELECT result_recorded_by FROM care_task WHERE id=?", Long.class, task))
                .isEqualTo(nurse.accountId());
    }

    @Test
    void Q475_nurseNotAssignedToResidentCannotRecord() throws Exception {
        var nurse = nurse(false);
        user.set(nurse.user());

        record("{\"numericValue\":100,\"performedAt\":\"" + time.now() + "\"}").andExpect(status().isForbidden());
        assertThat(storedStatus()).isEqualTo("DUE");
    }
}
