package com.eldercare.backend.administration.account.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

class WorkItemControllerTest {
    private WorkItem item(WorkFlow flow, long id) {
        return new WorkItem(
                flow,
                new WorkSubject(WorkSubjectType.valueOf(flow.name()), id),
                null,
                "Việc " + id,
                List.of(WorkStep.APPROVE),
                Instant.ofEpochSecond(id));
    }

    @Test
    @SuppressWarnings("unchecked")
    void FR_076_priorityBeforeAgeAcrossSources() {
        ObjectProvider<CurrentUser> current = mock(ObjectProvider.class);
        when(current.getObject()).thenReturn(FakePermissions.user(1, Role.FLOOR_MANAGER));
        var controller = new WorkItemController(
                current,
                List.of(
                        () -> List.of(item(WorkFlow.FEEDBACK, 1), item(WorkFlow.HANDOVER, 4)),
                        () -> List.of(item(WorkFlow.CALL_REMINDER, 5), item(WorkFlow.HANDOVER, 2))));
        assertThat(controller.workItems().items())
                .extracting(i -> i.subject().id())
                .containsExactly(5L, 2L, 4L, 1L);
    }
}
