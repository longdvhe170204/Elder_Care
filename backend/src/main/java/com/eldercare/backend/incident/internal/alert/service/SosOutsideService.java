package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.administration.shared.api.RecordEventApi;
import com.eldercare.backend.administration.shared.api.dto.EntityRef;
import com.eldercare.backend.administration.shared.api.dto.NewRecordEvent;
import com.eldercare.backend.administration.shared.api.dto.SharedKind;
import com.eldercare.backend.incident.api.dto.EmergencyFamilyContactView;
import com.eldercare.backend.incident.api.spi.EmergencyFamilyPort;
import com.eldercare.backend.incident.internal.alert.domain.AlertLocationReport;
import com.eldercare.backend.incident.internal.alert.domain.SosOutsideContent;
import com.eldercare.backend.incident.internal.alert.domain.SosOutsideNoticeRequested;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import java.time.Instant;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Báo khi người cao tuổi bấm SOS lúc không ở viện. Chạy trong giao dịch riêng vì lệnh SOS bị từ chối (409) nên giao dịch
 * của lệnh bị hủy; thông báo và bản ghi vị trí phải vẫn được ghi.
 */
@Service
class SosOutsideService {
    static final SharedKind<SosOutsideContent> KIND =
            SharedKind.of("M05.SOS_OUTSIDE", SosOutsideContent.class).notDeletable();

    private final ApplicationEventPublisher events;
    private final RecordEventApi records;
    private final Optional<EmergencyFamilyPort> family;

    SosOutsideService(
            ApplicationEventPublisher events,
            RecordEventApi records,
            @Autowired(required = false) EmergencyFamilyPort family) {
        this.events = events;
        this.records = records;
        this.family = Optional.ofNullable(family);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void notifyOutside(
            long residentId,
            long accountId,
            Long floorAreaId,
            ResidentStatus status,
            AlertLocationReport location,
            boolean noOnDutyDoctor,
            Instant at) {
        // Một dòng cho mỗi phút: bấm dồn dập không tạo thêm bản ghi và không gửi lặp thông báo
        String key = "SOS_OUTSIDE:" + residentId + ":" + at.getEpochSecond() / 60;
        var row = records.findByUniqueKey(KIND, key)
                .orElseGet(() -> records.add(
                        KIND,
                        new EntityRef("M01.RESIDENT", residentId),
                        new NewRecordEvent<>(
                                new SosOutsideContent(
                                        residentId,
                                        status.name(),
                                        location == null ? null : location.latitude(),
                                        location == null ? null : location.longitude(),
                                        location == null ? null : location.accuracyMeters(),
                                        location == null ? null : location.measuredAt()),
                                null,
                                accountId,
                                false,
                                at,
                                at,
                                at,
                                floorAreaId,
                                key)));
        events.publishEvent(new SosOutsideNoticeRequested(
                residentId,
                SosOutsideNotices.of(row.id(), residentId, floorAreaId, status, location != null, noOnDutyDoctor, at)));
    }

    /** Người liên hệ chính (họ tên, số điện thoại) để màn "Chưa gửi được" hiện nút gọi. */
    Optional<EmergencyFamilyContactView> callContact(long residentId) {
        // Số để cụ gọi là của người đại diện (người thứ nhất có số điện thoại); chưa có người đại diện thì dùng người
        // liên hệ chính
        return family.flatMap(port -> port.representatives(residentId).stream()
                .filter(c -> c.phoneNumber().filter(p -> !p.isBlank()).isPresent())
                .findFirst()
                .or(() -> port.primaryContact(residentId)));
    }
}
