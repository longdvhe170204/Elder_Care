package com.eldercare.backend.common.work;

import java.time.Instant;
import java.util.List;

/** Một việc đang chờ người dùng (000 FR-074): đối tượng, các bước của người dùng ở đối tượng đó, lúc bắt đầu chờ. */
public record WorkItem(
        WorkFlow flow,
        WorkSubject subject,
        Long residentId,
        String title,
        List<WorkStep> steps,
        Instant since,
        WorkPriority priority,
        String alertType,
        String alertTypeName) {
    public WorkItem(
            WorkFlow flow,
            WorkSubject subject,
            Long residentId,
            String title,
            List<WorkStep> steps,
            Instant since,
            WorkPriority priority) {
        this(flow, subject, residentId, title, steps, since, priority, null, null);
    }

    public WorkItem(
            WorkFlow flow, WorkSubject subject, Long residentId, String title, List<WorkStep> steps, Instant since) {
        this(flow, subject, residentId, title, steps, since, WorkPriority.forFlow(flow));
    }
}
