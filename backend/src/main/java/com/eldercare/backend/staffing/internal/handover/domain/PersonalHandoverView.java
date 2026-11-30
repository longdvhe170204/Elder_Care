package com.eldercare.backend.staffing.internal.handover.domain;

import java.time.Instant;
import java.util.List;

/** Q-467: gói bàn giao việc còn lại như người xem thấy; {@code mine} là gói của chính người xem. */
public record PersonalHandoverView(
        String key,
        long fromStaffId,
        String fromName,
        long shiftId,
        long floorAreaId,
        Instant givenAt,
        boolean mine,
        List<Item> items) {
    public PersonalHandoverView {
        items = List.copyOf(items);
    }

    /** {@code type}: CARE_TASK, INCIDENT, ALERT. */
    public record Item(String type, long id, String title, String status) {}
}
