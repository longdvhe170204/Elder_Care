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
import com.eldercare.backend.incident.internal.alert.domain.AlertRecord;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Thông báo của nút bấm cố định: bác sĩ trực (không có thì mọi bác sĩ, Quản lý viện), trưởng ca và người trong ca. */
final class FixedButtonNotices {
    private FixedButtonNotices() {}

    static List<NotificationRequest> pressed(
            AlertRecord alert, long floorAreaId, String location, boolean noOnDutyDoctor, Instant at) {
        // Bác sĩ nhận lời nhắn "xem và chỉ đạo" (không phải tới tận nơi); Trưởng tầng, trưởng ca và người trong ca nhận
        // lời nhắn tới ngay
        var doctors = new ArrayList<RecipientGroup>();
        var managers = new ArrayList<RecipientGroup>();
        if (noOnDutyDoctor) {
            doctors.add(new RecipientGroup.FacilityRole(Role.DOCTOR));
            managers.add(new RecipientGroup.FacilityRole(Role.NURSING_HOME_MANAGER));
        } else {
            doctors.add(new RecipientGroup.OnDutyDoctor(new Substitution.Default()));
        }
        var onSite = new ArrayList<RecipientGroup>(managers);
        onSite.add(new RecipientGroup.FloorManager(floorAreaId, new Substitution.Default()));
        onSite.add(new RecipientGroup.ShiftLead(floorAreaId, new Substitution.Default()));
        onSite.add(new RecipientGroup.OnShiftStaff(floorAreaId, Set.of(), Set.of(), new Substitution.Default()));
        return List.of(
                request(alert, floorAreaId, location, at, "DOCTOR", doctors, "Mở cảnh báo để xem và chỉ đạo."),
                request(alert, floorAreaId, location, at, "ONSITE", onSite, "Mở cảnh báo để tiếp nhận và tới ngay."));
    }

    private static NotificationRequest request(
            AlertRecord alert,
            long floorAreaId,
            String location,
            Instant at,
            String audience,
            List<RecipientGroup> groups,
            String action) {
        return new NotificationRequest(
                "M05",
                AssistNotices.CREATED,
                SourceGroup.HEALTH_ALERT,
                new SourceRecord(AlertNotices.SOURCE_TYPE, Long.toString(alert.id())),
                AlertNotices.SOURCE_TYPE + ":" + alert.id() + ":FIXED_BUTTON:" + audience + ":" + at.toEpochMilli(),
                Optional.of(NotificationLevel.URGENT),
                Optional.empty(),
                Optional.of(floorAreaId),
                groups,
                List.of(new ContentPart(
                        InformationType.HEALTH, "Có người bấm nút khẩn cấp tại " + location + ". " + action)),
                Optional.of("Nút khẩn cấp: " + location),
                Optional.of("Cảnh báo Khẩn cấp"),
                Optional.empty(),
                false,
                at,
                Map.of("alertId", alert.id()),
                false,
                Optional.empty(),
                Optional.empty());
    }
}
