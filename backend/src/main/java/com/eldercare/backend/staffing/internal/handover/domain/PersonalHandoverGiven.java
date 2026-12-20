package com.eldercare.backend.staffing.internal.handover.domain;

import java.time.Instant;
import java.util.List;

/** Q-467: một lần giao gói việc còn lại (dòng {@code GIVEN} trên {@code reminder_marker}). */
public record PersonalHandoverGiven(long staffId, long shiftId, long millis, Instant givenAt, Details details) {
    /** {@code type}: CARE_TASK, INCIDENT, ALERT, MEDICATION_DOSE. Liều ảo dùng số thứ tự trong gói và khóa lịch thuốc. */
    public record Item(String type, long id, Long residentId, String doseKey, Instant plannedAt) {
        public Item(String type, long id) {
            this(type, id, null, null, null);
        }
    }

    public record Approval(long assignedStaffId, long approvedBy, Instant approvedAt) {}

    /** Ghi vào {@code details}: vai trò người giao, tầng, ca, danh sách mục. */
    public record Details(String role, long floorAreaId, long shiftId, List<Item> items) {
        public Details {
            items = List.copyOf(items);
        }
    }

    public String key() {
        return staffId + "-" + shiftId + "-" + millis;
    }

    /** Hậu tố chung của dòng GIVEN, RECEIVED, CANCELLED. */
    public String suffix() {
        return shiftId + ":" + millis;
    }
}
