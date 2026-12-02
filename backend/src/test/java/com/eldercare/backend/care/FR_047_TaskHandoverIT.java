package com.eldercare.backend.care;

import static org.assertj.core.api.Assertions.*;

import com.eldercare.backend.care.api.*;
import com.eldercare.backend.care.api.dto.*;
import com.eldercare.backend.care.api.spi.ShiftStaffPort.*;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.support.TestUsers;
import java.util.*;
import org.junit.jupiter.api.Test;

/** T043: gọi bean production cụ thể, không lấy FakeCareRequirements làm bằng chứng. */
class FR_047_TaskHandoverIT extends CareOverdueTestBase {

    /** BR-M04-07: hết ca, người lập bàn giao chỉ xem được công việc chưa đóng; đọc danh sách không đóng hay ghi gì. */
    @Test
    void BR_21_handoverWriterSeesOnlyUnclosedTasksAndReadingWritesNothing() throws Exception {
        long open = create();
        long done = createAnother();
        jdbc.update("UPDATE care_task SET status='OVERDUE' WHERE id=?", open);
        jdbc.update("UPDATE care_task SET status='COMPLETED' WHERE id=?", done);
        var api = context.getBean(com.eldercare.backend.care.internal.overdue.service.CareHandoverQueries.class);

        assertThat(api.unclosed(floor, shiftId))
                .extracting(HandoverTaskView::id)
                .containsExactly(open);
        assertThat(context.getBean(CareTaskStore.class).get(open, false).status())
                .isEqualTo(TaskStatus.OVERDUE);
    }

    @Test
    void Q476_retiredConfirmationDoesNotCloseNormalOverdue() throws Exception {
        long id = create();
        jdbc.update("UPDATE care_task SET status='OVERDUE' WHERE id=?", id);
        var api = context.getBean("careTaskHandover", ShiftTaskApi.class);
        long handover = TestUsers.nextId();
        var result = api.onHandoverConfirmed(handover, shiftId, null, Set.of(id), time.now());
        assertThat(result.closedTaskIds()).isEmpty();
        assertThat(context.getBean(CareTaskStore.class).get(id, false).status()).isEqualTo(TaskStatus.OVERDUE);
        assertThat(api.onHandoverConfirmed(handover, shiftId, null, Set.of(id), time.now())
                        .closedTaskIds())
                .isEmpty();
    }

    @Test
    void Q476_personalReceiptMovesTaskIntoReceiverShiftAndKeepsTimeAndStatus() throws Exception {
        long id = create();
        var before = taskStore.get(id, false);
        long next = TestUsers.nextId();
        long receiver = new TestUsers(jdbc, time)
                .staff(com.eldercare.backend.common.Role.NURSING_STAFF)
                .staffId();
        var old = shifts.shift(shiftId).orElseThrow();
        shifts.shift(new ShiftView(next, floor, old.endsAt(), old.endsAt().plusSeconds(28800), true));
        context.getBean(com.eldercare.backend.care.internal.overdue.service.CareTaskHandoverProjection.class)
                .transfer(List.of(id), caregiver.staffId(), receiver, next);
        var after = taskStore.get(id, false);
        assertThat(after.shiftId()).isEqualTo(next);
        assertThat(after.performerId()).isEqualTo(receiver);
        assertThat(after.carryover()).isEqualTo("FROM_PREVIOUS_SHIFT");
        assertThat(after.plannedAt()).isEqualTo(before.plannedAt());
        assertThat(after.status()).isEqualTo(before.status());
    }
}
