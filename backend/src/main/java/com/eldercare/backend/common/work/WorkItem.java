package com.eldercare.backend.common.work;

import java.time.Instant;
import java.util.List;

/** Một việc đang chờ người dùng (000 FR-074): đối tượng, các bước của người dùng ở đối tượng đó, lúc bắt đầu chờ. */
public record WorkItem(
        WorkFlow flow, WorkSubject subject, Long residentId, String title, List<WorkStep> steps, Instant since) {}
