package com.eldercare.backend.common.work;

/** Thứ tự hiển thị FR-076, từ khẩn cấp đến thông thường. */
public enum WorkPriority {
    CRITICAL,
    HIGH,
    MEDIUM,
    NORMAL;

    static WorkPriority forFlow(WorkFlow flow) {
        return switch (flow) {
            case CALL_REMINDER -> CRITICAL;
            case HANDOVER -> HIGH;
            case BED_READINESS, SHIFT_ASSIGNMENT -> MEDIUM;
            default -> NORMAL;
        };
    }
}
