package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.incident.internal.alert.persistence.AlertStore;

/**
 * Nhân viên tầng người cao tuổi báo đang ở (tầng báo thêm của cảnh báo SOS) được Tiếp nhận và ghi Đã tới nơi như người
 * của tầng giường: ai tới trước thì nhận, để cảnh báo dừng leo thang và màn của người cao tuổi hiện tên người tới. Các lệnh
 * khác (bắt đầu xử lý, đóng, đổi mức, chuyển sự cố) vẫn chỉ nhóm tầng giường, bác sĩ, quản lý.
 */
final class AlertExtraFloorAccess {
    private static final PermissionKey HANDLING = new PermissionKey(Function.ALERT_HANDLING, Operation.UPDATE);

    private AlertExtraFloorAccess() {}

    /** Người dùng có quyền xử lý ở tầng báo thêm của cảnh báo (rỗng tầng báo thêm thì không). */
    static boolean canHandle(
            AlertStore alerts, PermissionApi permissions, long alertId, Long residentId, CurrentUser user) {
        var extra = alerts.extraFloor(alertId);
        if (extra == null || extra.isEmpty()) return false;
        var result = permissions.hasPermission(
                user, HANDLING, new Target(AlertNotices.SOURCE_TYPE, Long.toString(alertId), residentId, extra.get()));
        return result != null && result.allowed();
    }
}
