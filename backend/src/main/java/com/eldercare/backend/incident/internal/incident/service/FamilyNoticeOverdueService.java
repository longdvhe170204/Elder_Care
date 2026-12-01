package com.eldercare.backend.incident.internal.incident.service;

import com.eldercare.backend.incident.api.events.IncidentNotificationCreated;
import com.eldercare.backend.incident.internal.incident.persistence.IncidentStore;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Nhắc quá hạn báo người nhà (BF-06): sự cố còn mở, chưa ghi đã báo người nhà và đã quá hạn theo mức thì nhắc điều dưỡng
 * phụ trách, trưởng tầng. Khóa sự kiện cố định theo sự cố nên mỗi sự cố chỉ nhắc một lần dù việc chạy mỗi phút.
 */
@Service
public class FamilyNoticeOverdueService {
    private final IncidentStore incidents;
    private final ApplicationEventPublisher events;

    public FamilyNoticeOverdueService(IncidentStore incidents, ApplicationEventPublisher events) {
        this.incidents = incidents;
        this.events = events;
    }

    /** @return số sự cố được nhắc lần này */
    @Transactional
    public int run(Instant now) {
        int sent = 0;
        for (var c : incidents.openWithoutFamilyNotice(now)) {
            if (now.isBefore(c.createdAt().plus(IncidentFamilyNoticeService.dueAfter(c.level())))) continue;
            events.publishEvent(new IncidentNotificationCreated(
                    c.id(),
                    c.level().name(),
                    "M05.INCIDENT:" + c.id() + ":FAMILY_OVERDUE",
                    now,
                    IncidentNotices.familyOverdue(c.id(), c.residentId(), c.floorAreaId(), c.level(), now)));
            sent++;
        }
        return sent;
    }
}
