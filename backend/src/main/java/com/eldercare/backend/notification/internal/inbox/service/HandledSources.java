package com.eldercare.backend.notification.internal.inbox.service;

import com.eldercare.backend.common.notification.NotificationSourceHandled;
import com.eldercare.backend.notification.internal.inbox.persistence.InboxStore;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Module nguồn báo việc đã xử lý: đánh dấu thông báo cùng nguồn trong cùng transaction (góp ý demo BF-10, 2026-11-27). */
@Component
class HandledSources {

    private final InboxStore store;

    HandledSources(InboxStore store) {
        this.store = store;
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    void on(NotificationSourceHandled event) {
        store.markHandled(event.sourceType(), event.sourceId(), event.eventTypes(), event.at());
    }
}
