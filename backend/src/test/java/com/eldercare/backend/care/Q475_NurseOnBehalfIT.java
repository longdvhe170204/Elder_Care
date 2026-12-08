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
 * Q-475: Điều dưỡng phụ trách người cao tuổi trong ca ghi kết quả thay việc của Nhân viên chăm sóc của người đó, không cần
 * lý do; Điều dưỡng không phụ trách người đó thì không ghi được. Sửa 2026-12-08 theo chủ dự án: checklist chỉ có việc của
 * chính mình (và việc chung chưa giao), không hiện việc của Nhân viên chăm sóc cho Điều dưỡng vì dễ gây hiểu lầm.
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

    @Test
    void Q475_assignedNurseChecklistHidesCaregiverTask_butRecordsOnBehalf() throws Exception {
        var nurse = nurse(true);
        user.set(nurse.user());

        // Checklist của Điều dưỡng không có việc đã giao cho Nhân viên chăm sóc
        mvc.perform(get("/api/v1/checklist").param("shiftId", Long.toString(shift)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks[?(@.id==" + task + ")]").isEmpty());
        // Người phụ trách thấy việc của mình
        user.set(baseManager.user());
        mvc.perform(get("/api/v1/checklist").param("shiftId", Long.toString(shift)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks[?(@.id==" + task + ")].onBehalf")
                        .value(org.hamcrest.Matchers.contains(false)));
        user.set(nurse.user());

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
