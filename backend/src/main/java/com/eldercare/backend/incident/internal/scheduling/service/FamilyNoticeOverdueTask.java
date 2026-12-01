package com.eldercare.backend.incident.internal.scheduling.service;

import com.eldercare.backend.incident.internal.incident.service.FamilyNoticeOverdueService;
import java.time.Instant;
import org.springframework.stereotype.Component;

/** Việc theo phút: nhắc sự cố quá hạn báo người nhà mà chưa ghi (BF-06). */
@Component
public class FamilyNoticeOverdueTask implements M05MinuteTask {
    private final FamilyNoticeOverdueService overdue;

    public FamilyNoticeOverdueTask(FamilyNoticeOverdueService overdue) {
        this.overdue = overdue;
    }

    @Override
    public String name() {
        return "FAMILY_NOTICE_OVERDUE";
    }

    @Override
    public int run(Instant scheduledAt, Instant actualAt) {
        return overdue.run(actualAt);
    }
}
