package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.common.Role;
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
    /** Báo tầng giường: người cao tuổi báo đang ở tầng khác; họ vẫn là người chịu trách nhiệm, tầng kia được báo thêm. */
    static final String FLOOR_NOTICE_EVENT_TYPE = "SOS_ALERT_FLOOR_NOTICE";

    static final String REPEATED_EVENT_TYPE = "SOS_ALERT_REPEATED";

    static final String FALSE_ALARM_EVENT_TYPE = "SOS_ALERT_FALSE_ALARM";

    static final String CANCELLED_EVENT_TYPE = "SOS_ALERT_CANCELLED";

    private SosNotices() {}

    /**
     * Nhóm nhận của SOS: nhóm FR-047a (điều dưỡng phụ trách, người phụ trách ca, trưởng tầng, bác sĩ) cộng nhân viên chăm
     * sóc đang trực tầng giường, vì họ thường ở gần người cao tuổi nhất. Nhân viên chăm sóc chỉ tới giúp, không tiếp nhận hay
     * xử lý y tế.
     */
    static LinkedHashSet<RecipientGroup> sosGroups(AlertRecord alert, boolean noOnDutyDoctor) {
        var groups = new LinkedHashSet<>(AlertNotices.emergencyGroups(alert, noOnDutyDoctor));
        if (alert.floorAreaId() != null) {
            groups.add(new RecipientGroup.OnShiftStaff(
                    alert.floorAreaId(),
                    java.util.Set.of(Role.CAREGIVER),
                    java.util.Set.of(),
                    new Substitution.Default()));
        }
        return groups;
    }

    /**
     * Người cao tuổi bấm lại khi cảnh báo cũ còn mở mà chưa ai tiếp nhận: bấm lại thường là vì chưa có ai tới, nên báo lại
     * cho nhóm nhận hiện hành của cảnh báo (tầng hiện tại, bác sĩ, quản lý). Khóa theo phút để bấm dồn dập không gửi lặp.
     */
    static List<NotificationRequest> repeated(AlertRecord alert, int pressCount, Instant at) {
        var groups = sosGroups(alert, alert.noOnDutyDoctor());
        return List.of(new NotificationRequest(
                "M05",
                REPEATED_EVENT_TYPE,
                SourceGroup.HEALTH_ALERT,
                new SourceRecord(AlertNotices.SOURCE_TYPE, Long.toString(alert.id())),
                AlertNotices.SOURCE_TYPE + ":" + alert.id() + ":SOS_REPEAT:" + (at.getEpochSecond() / 60),
                Optional.of(NotificationLevel.URGENT),
                Optional.of(alert.residentId()),
                Optional.ofNullable(alert.floorAreaId()),
                List.copyOf(groups),
                List.of(new ContentPart(
                        InformationType.HEALTH,
                        "Người cao tuổi bấm SOS lại (lần thứ " + pressCount
                                + "), chưa có ai tiếp nhận. Mở cảnh báo để tiếp nhận và tới ngay.")),
                Optional.of("Người cao tuổi bấm SOS lại"),
                Optional.of("Cảnh báo Khẩn cấp"),
                Optional.empty(),
                false,
                at,
                Map.of("alertId", alert.id()),
                false,
                Optional.empty(),
                Optional.empty()));
    }

    /** Cụ tự hủy ngay sau khi bấm (bấm nhầm): người đã nhận tin SOS biết không cần tới nữa. */
    static List<NotificationRequest> cancelled(AlertRecord alert, Instant at) {
        var groups = sosGroups(alert, alert.noOnDutyDoctor());
        return List.of(new NotificationRequest(
                "M05",
                CANCELLED_EVENT_TYPE,
                SourceGroup.HEALTH_ALERT,
                new SourceRecord(AlertNotices.SOURCE_TYPE, Long.toString(alert.id())),
                AlertNotices.SOURCE_TYPE + ":" + alert.id() + ":SOS_CANCELLED",
                Optional.of(NotificationLevel.MEDIUM),
                Optional.of(alert.residentId()),
                Optional.ofNullable(alert.floorAreaId()),
                List.copyOf(groups),
                List.of(new ContentPart(
                        InformationType.HEALTH, "Người cao tuổi vừa hủy SOS vì bấm nhầm, không cần tới nữa.")),
                Optional.of("Cụ hủy SOS"),
                Optional.of("Cảnh báo Khẩn cấp"),
                Optional.empty(),
                false,
                at,
                Map.of("alertId", alert.id()),
                false,
                Optional.empty(),
                Optional.empty()));
    }

    /**
     * Điều dưỡng, trưởng tầng đóng SOS là báo nhầm: bác sĩ trực (không có thì mọi bác sĩ) được báo để nắm, không phải duyệt.
     */
    static List<NotificationRequest> falseAlarm(AlertRecord alert, String result, Instant at) {
        RecipientGroup doctors = alert.noOnDutyDoctor()
                ? new RecipientGroup.FacilityRole(Role.DOCTOR)
                : new RecipientGroup.OnDutyDoctor(new Substitution.Default());
        return List.of(new NotificationRequest(
                "M05",
                FALSE_ALARM_EVENT_TYPE,
                SourceGroup.HEALTH_ALERT,
                new SourceRecord(AlertNotices.SOURCE_TYPE, Long.toString(alert.id())),
                AlertNotices.SOURCE_TYPE + ":" + alert.id() + ":SOS_FALSE_ALARM",
                Optional.of(NotificationLevel.LOW),
                Optional.of(alert.residentId()),
                Optional.ofNullable(alert.floorAreaId()),
                List.of(doctors),
                List.of(new ContentPart(
                        InformationType.HEALTH,
                        "Cảnh báo SOS đã đóng là báo nhầm, người cao tuổi bình thường. " + result)),
                Optional.of("SOS được đóng là báo nhầm"),
                Optional.of("Cảnh báo Khẩn cấp"),
                Optional.empty(),
                false,
                at,
                Map.of("alertId", alert.id()),
                false,
                Optional.empty(),
                Optional.empty()));
    }

    /**
     * Cụ báo đang ở tầng khác tầng của giường: tầng đó được báo thêm để ai gần thì tới giúp (nhóm tầng và nhân viên đang
     * trực), còn người chịu trách nhiệm vẫn là tầng giường (điều dưỡng phụ trách, người phụ trách ca, trưởng tầng) và
     * cũng được báo để cùng đi tìm. Cảnh báo không chuyển tầng.
     */
    static List<NotificationRequest> floorChosen(
            AlertRecord alert, Long extraFloor, String extraFloorName, Instant at) {
        var requests = new java.util.ArrayList<NotificationRequest>();
        String where = extraFloorName == null ? "tầng khác" : extraFloorName;
        requests.add(floorRequest(
                alert,
                "EXTRA",
                List.of(
                        new RecipientGroup.ShiftLead(extraFloor, new Substitution.Default()),
                        new RecipientGroup.FloorManager(extraFloor, new Substitution.Default()),
                        new RecipientGroup.OnShiftStaff(
                                extraFloor, java.util.Set.of(), java.util.Set.of(), new Substitution.Default())),
                "Có cảnh báo SOS: người cao tuổi báo đang ở " + where
                        + ". Mở cảnh báo để tới giúp; nhân viên tầng giường của người cao tuổi cũng đã được báo.",
                "Người cao tuổi báo đang ở tầng của bạn",
                false,
                FLOOR_EVENT_TYPE,
                NotificationLevel.URGENT,
                at));
        var responsible = new java.util.ArrayList<RecipientGroup>();
        responsible.add(new RecipientGroup.AssignedNurse(alert.residentId(), new Substitution.Default()));
        if (alert.floorAreaId() != null) {
            responsible.add(new RecipientGroup.ShiftLead(alert.floorAreaId(), new Substitution.Default()));
            responsible.add(new RecipientGroup.FloorManager(alert.floorAreaId(), new Substitution.Default()));
        }
        requests.add(floorRequest(
                alert,
                "BED",
                responsible,
                "Người cao tuổi bấm SOS nhưng báo đang ở " + where
                        + ", khác tầng giường. Bạn vẫn là người chịu trách nhiệm; nhân viên tầng đó cũng đã được báo để tới giúp.",
                "Người cao tuổi báo đang ở tầng khác",
                true,
                FLOOR_NOTICE_EVENT_TYPE,
                NotificationLevel.URGENT,
                at));
        return requests;
    }

    private static NotificationRequest floorRequest(
            AlertRecord alert,
            String audience,
            List<RecipientGroup> groups,
            String content,
            String subject,
            boolean aboutResident,
            String eventType,
            NotificationLevel level,
            Instant at) {
        return new NotificationRequest(
                "M05",
                eventType,
                SourceGroup.HEALTH_ALERT,
                new SourceRecord(AlertNotices.SOURCE_TYPE, Long.toString(alert.id())),
                AlertNotices.SOURCE_TYPE + ":" + alert.id() + ":SOS_FLOOR:" + audience + ":" + at.toEpochMilli(),
                Optional.of(level),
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
        var groups = sosGroups(alert, noOnDutyDoctor);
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
