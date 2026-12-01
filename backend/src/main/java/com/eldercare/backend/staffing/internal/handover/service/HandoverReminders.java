package com.eldercare.backend.staffing.internal.handover.service;

import com.eldercare.backend.administration.auditlog.api.*;
import com.eldercare.backend.administration.auditlog.api.dto.*;
import com.eldercare.backend.administration.parameter.api.*;
import com.eldercare.backend.administration.parameter.api.dto.*;
import com.eldercare.backend.staffing.api.events.*;
import com.eldercare.backend.staffing.internal.handover.persistence.HandoverStore;
import com.eldercare.backend.staffing.internal.service.M09TimedTask;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import java.time.Instant;
import java.util.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/** FR-039/043: chỉ nhắc, chạy bù một lần mỗi mốc; không lập bàn giao hoặc mục. */
@Service
@org.springframework.core.annotation.Order(40)
public class HandoverReminders implements M09TimedTask {
    private final HandoverStore store;
    private final ShiftStore shifts;
    private final HandoverService service;
    private final ParameterApi parameters;
    private final HandoverNotifications notifications;
    private final ApplicationEventPublisher events;
    private final AuditLogApi audit;
    private final HandoverSources sources;

    public HandoverReminders(
            HandoverStore store,
            ShiftStore shifts,
            HandoverService service,
            ParameterApi parameters,
            HandoverNotifications notifications,
            ApplicationEventPublisher events,
            AuditLogApi audit,
            HandoverSources sources) {
        this.store = store;
        this.shifts = shifts;
        this.service = service;
        this.parameters = parameters;
        this.notifications = notifications;
        this.events = events;
        this.audit = audit;
        this.sources = sources;
    }

    public Cadence cadence() {
        return Cadence.MINUTE;
    }

    public int run(Instant scheduled, Instant now) {
        // Q-476: bỏ nhắc lập/nhận bàn giao cuối ca.
        return 0;
    }
}
