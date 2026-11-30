package com.eldercare.backend.incident.internal.emergency.service;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.ContentPart;
import com.eldercare.backend.common.notification.InformationType;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.notification.SourceGroup;
import com.eldercare.backend.common.notification.SourceRecord;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Thông báo cho Quản lý viện khi có chuyển viện (BR-M05-14): giấy chuyển cơ sở khám bệnh, chữa bệnh do người đứng đầu cơ sở
 * hoặc người được ủy quyền ký, ngoài hệ thống; ca cấp cứu chuyển ngay rồi ký bổ sung (Luật Khám bệnh, chữa bệnh 2023,
 * Thông tư 14/2014/TT-BYT).
 */
final class TransferNotices {
    static final String EVENT_TYPE = "INCIDENT_TRANSFERRED_OUT";

    private TransferNotices() {}

    static NotificationRequest managerToSign(
            long incidentId,
            long residentId,
            Long floorAreaId,
            String transferUnit,
            String companion,
            boolean urgent,
            Instant at) {
        return new NotificationRequest(
                "M05",
                EVENT_TYPE,
                SourceGroup.HEALTH_ALERT,
                new SourceRecord("M05.INCIDENT", Long.toString(incidentId)),
                "M05.INCIDENT:" + incidentId + ":TRANSFERRED_OUT",
                Optional.of(urgent ? NotificationLevel.URGENT : NotificationLevel.MEDIUM),
                Optional.of(residentId),
                Optional.ofNullable(floorAreaId),
                List.of(new RecipientGroup.FacilityRole(Role.NURSING_HOME_MANAGER)),
                List.of(new ContentPart(
                        InformationType.GENERAL,
                        "Người cao tuổi đã được chuyển viện sang " + transferUnit + ", người đi kèm: " + companion
                                + ". Cần ký giấy chuyển cơ sở khám bệnh, chữa bệnh và xác nhận"
                                + (urgent ? " (ca Khẩn cấp chuyển ngay, ký bổ sung)." : "."))),
                Optional.of("Đã chuyển viện, cần ký giấy chuyển"),
                Optional.of("Chuyển viện"),
                Optional.empty(),
                false,
                at,
                Map.of("incidentId", incidentId),
                false,
                Optional.empty(),
                Optional.empty());
    }
}
