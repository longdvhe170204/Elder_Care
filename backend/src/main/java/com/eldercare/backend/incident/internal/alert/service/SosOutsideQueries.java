package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.shared.api.RecordEventApi;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.incident.api.spi.EmergencyFamilyPort;
import com.eldercare.backend.incident.internal.alert.domain.SosOutsideContent;
import com.eldercare.backend.notification.api.spi.SourceRecordAccessPort;
import java.time.Instant;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Người liên hệ chính xem vị trí lúc cụ bấm SOS khi không ở viện (mở từ thông báo). Chỉ tài khoản người thân là người
 * liên hệ chính hiện tại của người cao tuổi đó xem được; người khác nhận 403.
 */
@Service
public class SosOutsideQueries implements SourceRecordAccessPort {
    private final RecordEventApi records;
    private final ObjectProvider<CurrentUser> users;
    private final Optional<EmergencyFamilyPort> family;

    public SosOutsideQueries(
            RecordEventApi records,
            ObjectProvider<CurrentUser> users,
            @Autowired(required = false) EmergencyFamilyPort family) {
        this.records = records;
        this.users = users;
        this.family = Optional.ofNullable(family);
    }

    /** Một lần bấm: tọa độ rỗng khi máy không gửi được vị trí. */
    public record View(
            long id,
            long residentId,
            String residentStatus,
            Double latitude,
            Double longitude,
            Double accuracyMeters,
            Instant measuredAt,
            Instant pressedAt) {}

    @Transactional(readOnly = true)
    public View view(long id) {
        var row = records.require(SosOutsideService.KIND, id);
        SosOutsideContent c = row.content();
        if (!isPrimaryContact(c.residentId())) {
            throw new PermissionDeniedException("Chỉ người liên hệ chính của người cao tuổi xem được vị trí");
        }
        return new View(
                row.id(),
                c.residentId(),
                c.residentStatus(),
                c.latitude() == null ? null : c.latitude().doubleValue(),
                c.longitude() == null ? null : c.longitude().doubleValue(),
                c.accuracyMeters() == null ? null : c.accuracyMeters().doubleValue(),
                c.measuredAt(),
                row.occurredAt());
    }

    private boolean isPrimaryContact(long residentId) {
        CurrentUser user = users.getObject();
        if (user.type() != AccountType.FAMILY_MEMBER || user.familyMemberId().isEmpty()) return false;
        return family.flatMap(port -> port.primaryContact(residentId))
                .map(c -> c.familyMemberId() == user.familyMemberId().get())
                .orElse(false);
    }

    @Override
    public String sourceRecordType() {
        return SosOutsideNotices.SOURCE_TYPE;
    }

    @Override
    public boolean canOpen(String sourceRecordId) {
        try {
            view(Long.parseLong(sourceRecordId));
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
