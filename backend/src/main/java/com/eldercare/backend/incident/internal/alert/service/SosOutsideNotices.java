package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.ContentPart;
import com.eldercare.backend.common.notification.InformationSubject;
import com.eldercare.backend.common.notification.InformationType;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.Q354Case;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.notification.SourceGroup;
import com.eldercare.backend.common.notification.SourceRecord;
import com.eldercare.backend.common.notification.Substitution;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

/**
 * Thông báo khi người cao tuổi bấm SOS lúc không ở viện (tạm vắng, nằm bệnh viện). Không tạo cảnh báo vì nhân viên không
 * tới được: người liên hệ chính được báo kèm vị trí (nếu máy gửi được) để tự gọi, tự tới; bác sĩ trực và trưởng tầng chỉ
 * được báo để biết, không có hạn tiếp nhận. Khóa theo phút để bấm dồn dập không gửi lặp.
 */
final class SosOutsideNotices {
    static final String FAMILY_EVENT_TYPE = "SOS_OUTSIDE_FAMILY";
    static final String STAFF_EVENT_TYPE = "SOS_OUTSIDE_STAFF";
    static final String SOURCE_TYPE = com.eldercare.backend.incident.api.SosOutsideApi.SOURCE_TYPE;

    private SosOutsideNotices() {}

    /** {@code outsideId} là mã bản ghi {@code M05.SOS_OUTSIDE}: người nhà mở thông báo để xem vị trí theo mã này. */
    static List<NotificationRequest> of(
            long outsideId,
            long residentId,
            Long floorAreaId,
            ResidentStatus status,
            boolean hasLocation,
            boolean noOnDutyDoctor,
            Instant at) {
        String where = status == ResidentStatus.HOSPITALIZED ? "đang ở bệnh viện" : "đang không ở viện";
        var params = new LinkedHashMap<String, Object>();
        params.put("residentId", residentId);
        params.put("sosOutsideId", outsideId);
        String locationText =
                hasLocation ? " Mở thông báo để xem vị trí lúc người thân bấm." : " Máy chưa gửi được vị trí.";
        var family = new NotificationRequest(
                "M05",
                FAMILY_EVENT_TYPE,
                SourceGroup.HEALTH_ALERT,
                new SourceRecord(SOURCE_TYPE, Long.toString(outsideId)),
                SOURCE_TYPE + ":" + outsideId + ":FAMILY",
                Optional.of(NotificationLevel.URGENT),
                Optional.of(residentId),
                Optional.ofNullable(floorAreaId),
                List.of(new RecipientGroup.PrimaryContact(residentId)),
                List.of(new ContentPart(
                        InformationType.GENERAL,
                        "Người thân của ông/bà vừa bấm nút SOS khi " + where
                                + ", nhân viên viện không tới được. Hãy gọi ngay cho người thân hoặc gọi 115 nếu cần."
                                + locationText)),
                Optional.of("Người thân bấm nút SOS"),
                Optional.of("Cảnh báo Khẩn cấp"),
                Optional.empty(),
                false,
                at,
                params,
                false,
                Optional.of(InformationSubject.ABOUT_RESIDENT),
                Optional.of(Q354Case.PRIMARY_CONTACT_EMERGENCY));
        var staffGroups = new ArrayList<RecipientGroup>();
        staffGroups.add(
                noOnDutyDoctor
                        ? new RecipientGroup.FacilityRole(Role.DOCTOR)
                        : new RecipientGroup.OnDutyDoctor(new Substitution.Default()));
        if (floorAreaId != null) {
            staffGroups.add(new RecipientGroup.FloorManager(floorAreaId, new Substitution.Default()));
        }
        var staff = new NotificationRequest(
                "M05",
                STAFF_EVENT_TYPE,
                SourceGroup.HEALTH_ALERT,
                new SourceRecord(SOURCE_TYPE, Long.toString(outsideId)),
                SOURCE_TYPE + ":" + outsideId + ":STAFF",
                Optional.of(NotificationLevel.LOW),
                Optional.of(residentId),
                Optional.ofNullable(floorAreaId),
                staffGroups,
                List.of(new ContentPart(
                        InformationType.HEALTH,
                        "Người cao tuổi bấm nút SOS khi " + where
                                + ". Không có cảnh báo cần xử lý; người liên hệ chính đã được báo. Bạn chỉ cần biết"
                                + " để hỗ trợ người nhà khi họ gọi.")),
                Optional.of("Người cao tuổi bấm SOS ngoài viện"),
                Optional.of("Cảnh báo Khẩn cấp"),
                Optional.empty(),
                false,
                at,
                params,
                false,
                Optional.empty(),
                Optional.empty());
        return List.of(family, staff);
    }
}
