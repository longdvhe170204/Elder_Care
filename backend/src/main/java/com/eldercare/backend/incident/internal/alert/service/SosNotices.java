package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.common.notification.ContentPart;
import com.eldercare.backend.common.notification.InformationType;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.notification.SourceGroup;
import com.eldercare.backend.common.notification.SourceRecord;
import com.eldercare.backend.common.notification.Substitution;
import com.eldercare.backend.incident.api.dto.SosTripView;
import com.eldercare.backend.incident.internal.alert.domain.AlertRecord;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Người nhận cảnh báo SOS lúc tạo (FR-047e, research S-23): nhóm FR-047a (Điều dưỡng phụ trách, Người phụ trách ca, Bác sĩ
 * trực, Trưởng tầng); không có Bác sĩ trực thì áp FR-047b (mọi Bác sĩ và Quản lý viện); Hoạt động bên ngoài thì thêm trưởng
 * đoàn, người đi cùng. Không có người liên hệ chính.
 */
final class SosNotices {
    static final String EVENT_TYPE = "SOS_ALERT_CREATED";

    static final String FLOOR_EVENT_TYPE = "SOS_ALERT_FLOOR_CHOSEN";

    private SosNotices() {}

    /**
     * Cụ báo đang ở tầng khác tầng của giường: cảnh báo chuyển sang tầng đó (như đổi tầng của nút hỗ trợ). Nhóm của tầng
     * mới (người phụ trách ca, nhân viên đang trực) được báo để tiếp nhận; người phụ trách ca và trưởng tầng của tầng
     * cũ được báo là cảnh báo đã chuyển, không còn trong danh sách của họ.
     */
    static List<NotificationRequest> floorChosen(AlertRecord alert, Long oldFloor, String newFloorName, Instant at) {
        var requests = new java.util.ArrayList<NotificationRequest>();
        requests.add(floorRequest(
                alert,
                "NEW",
                List.of(
                        new RecipientGroup.ShiftLead(alert.floorAreaId(), new Substitution.Default()),
                        new RecipientGroup.FloorManager(alert.floorAreaId(), new Substitution.Default()),
                        new RecipientGroup.OnShiftStaff(
                                alert.floorAreaId(),
                                java.util.Set.of(),
                                java.util.Set.of(),
                                new Substitution.Default())),
                "Có cảnh báo SOS: người cao tuổi báo đang ở "
                        + (newFloorName == null ? "tầng của bạn" : newFloorName)
                        + ". Mở cảnh báo để tiếp nhận và tới ngay.",
                "Người cao tuổi báo đang ở tầng của bạn",
                true,
                at));
        if (oldFloor != null) {
            requests.add(floorRequest(
                    alert,
                    "OLD",
                    List.of(
                            new RecipientGroup.ShiftLead(oldFloor, new Substitution.Default()),
                            new RecipientGroup.FloorManager(oldFloor, new Substitution.Default())),
                    "Cảnh báo SOS: người cao tuổi báo đang ở tầng khác"
                            + (newFloorName == null ? "" : " (" + newFloorName + ")")
                            + ". Cảnh báo đã chuyển sang tầng đó, không còn trong danh sách của bạn.",
                    "Cảnh báo SOS đã chuyển sang tầng khác",
                    false,
                    at));
        }
        return requests;
    }

    private static NotificationRequest floorRequest(
            AlertRecord alert,
            String audience,
            List<RecipientGroup> groups,
            String content,
            String subject,
            boolean aboutResident,
            Instant at) {
        return new NotificationRequest(
                "M05",
                FLOOR_EVENT_TYPE,
                SourceGroup.HEALTH_ALERT,
                new SourceRecord(AlertNotices.SOURCE_TYPE, Long.toString(alert.id())),
                AlertNotices.SOURCE_TYPE + ":" + alert.id() + ":SOS_FLOOR:" + audience + ":" + at.toEpochMilli(),
                Optional.of(NotificationLevel.URGENT),
                // Nhóm tầng cũ không còn quyền với người cao tuổi này: không gắn người cao tuổi để họ vẫn đọc được lý
                // do chuyển
                aboutResident ? Optional.of(alert.residentId()) : Optional.empty(),
                Optional.ofNullable(alert.floorAreaId()),
                groups,
                List.of(new ContentPart(InformationType.GENERAL, content)),
                Optional.of(subject),
                Optional.of("Cảnh báo Khẩn cấp"),
                Optional.empty(),
                false,
                at,
                Map.of("alertId", alert.id()),
                false,
                Optional.empty(),
                Optional.empty());
    }

    static List<NotificationRequest> created(
            AlertRecord alert, boolean noOnDutyDoctor, Optional<SosTripView> trip, Instant at) {
        var groups = new LinkedHashSet<>(AlertNotices.emergencyGroups(alert, noOnDutyDoctor));
        trip.ifPresent(t -> {
            groups.add(new RecipientGroup.TripLeader(t.tripId(), new Substitution.Default()));
            t.companionStaffIds().forEach(id -> groups.add(new RecipientGroup.Staff(id, "SOS_TRIP_COMPANION")));
        });
        return List.of(new NotificationRequest(
                "M05",
                EVENT_TYPE,
                SourceGroup.HEALTH_ALERT,
                new SourceRecord(AlertNotices.SOURCE_TYPE, Long.toString(alert.id())),
                AlertNotices.SOURCE_TYPE + ":" + alert.id() + ":SOS_CREATED",
                Optional.of(NotificationLevel.URGENT),
                Optional.of(alert.residentId()),
                Optional.ofNullable(alert.floorAreaId()),
                List.copyOf(groups),
                List.of(new ContentPart(
                        InformationType.HEALTH,
                        "Người cao tuổi vừa bấm nút SOS. Mở cảnh báo để tiếp nhận và tới ngay.")),
                Optional.of("Người cao tuổi bấm SOS"),
                Optional.of("Cảnh báo Khẩn cấp"),
                Optional.empty(),
                false,
                at,
                Map.of("alertId", alert.id()),
                false,
                Optional.empty(),
                Optional.empty()));
    }
}
