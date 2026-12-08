package com.eldercare.backend.incident.internal.alert.domain;

import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;

/** Mã nhật ký của lệnh xử lý cảnh báo. */
public final class AlertActions {
    public static final AuditAction RECEIVED = new AuditAction("ALERT_RECEIVED", false);
    public static final AuditAction HANDLING_STARTED = new AuditAction("ALERT_HANDLING_STARTED", false);
    public static final AuditAction LEVEL_CHANGED = new AuditAction("ALERT_LEVEL_CHANGED", true);
    public static final AuditAction CLOSED = new AuditAction("ALERT_CLOSED", false);
    public static final AuditAction ARRIVED = new AuditAction("ALERT_ARRIVED", false);
    public static final AuditAction CONVERTED = new AuditAction("ALERT_CONVERTED_TO_INCIDENT", false);
    public static final AuditAction ASSIGNED = new AuditAction("ALERT_ASSIGNED", false);
    /** Đổi tầng của cảnh báo nút hỗ trợ (đề xuất 2026-11-23). */
    public static final AuditAction FLOOR_CHANGED = new AuditAction("ALERT_FLOOR_CHANGED", false);
    /** Người bấm nút hỗ trợ rút yêu cầu khi chưa ai tiếp nhận (đề xuất 2026-11-23). */
    public static final AuditAction WITHDRAWN = new AuditAction("ALERT_WITHDRAWN", false);

    /** Gắn người cao tuổi vào cảnh báo nút bấm chưa gắn ai. */
    public static final AuditAction RESIDENT_ATTACHED = new AuditAction("ALERT_RESIDENT_ATTACHED", false);

    public static final AuditAction CREATED_MANUALLY = new AuditAction("ALERT_CREATED_MANUALLY", false);

    /** Thêm, bật, tắt nút khẩn cấp cố định. */
    public static final AuditAction BUTTON_ADDED = new AuditAction("FIXED_BUTTON_ADDED", false);

    public static final AuditAction BUTTON_SWITCHED = new AuditAction("FIXED_BUTTON_SWITCHED", false);

    private AlertActions() {}
}
