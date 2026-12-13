package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.spi.AlertStaffPort;
import com.eldercare.backend.incident.internal.alert.domain.AlertNoticeRequested;
import com.eldercare.backend.incident.internal.alert.domain.AlertRecord;
import com.eldercare.backend.incident.internal.alert.domain.AlertStatus;
import com.eldercare.backend.incident.internal.alert.domain.CreateAlertCommand;
import com.eldercare.backend.incident.internal.alert.domain.FixedButton;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.incident.internal.alert.domain.TypeLock;
import com.eldercare.backend.incident.internal.alert.persistence.AlertStore;
import com.eldercare.backend.incident.internal.alert.persistence.FixedButtonStore;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Nút bấm cố định tại chỗ (nhà vệ sinh, phòng khách…): tạo cảnh báo Khẩn cấp chưa gắn người cao tuổi cho tầng của nút.
 * Dùng loại cảnh báo hỗ trợ khẩn cấp (cho phép chưa gắn người cao tuổi), phân biệt bằng khóa {@code FIXED_BUTTON:<id>};
 * gộp mọi lần bấm của một nút khi cảnh báo còn mở.
 */
@Service
public class FixedButtonService {
    private static final Set<AlertStatus> OPEN =
            Set.of(AlertStatus.NEW, AlertStatus.ESCALATED, AlertStatus.RECEIVED, AlertStatus.IN_PROGRESS);

    /** Trạng thái trả cho nút. */
    public record Status(long alertId, String status, String location, String receiverName, Instant arrivedAt) {}

    private final FixedButtonStore buttons;
    private final AlertService alerts;
    private final AlertStore store;
    private final BusinessTime time;
    private final AccountApi accounts;
    private final ApplicationEventPublisher events;
    private final Optional<AlertStaffPort> staff;

    public FixedButtonService(
            FixedButtonStore buttons,
            AlertService alerts,
            AlertStore store,
            BusinessTime time,
            AccountApi accounts,
            ApplicationEventPublisher events,
            @Autowired(required = false) AlertStaffPort staff) {
        this.buttons = buttons;
        this.alerts = alerts;
        this.store = store;
        this.time = time;
        this.accounts = accounts;
        this.events = events;
        this.staff = Optional.ofNullable(staff);
    }

    @Transactional
    public Status press(String key, String pressKey) {
        FixedButton button = button(key);
        // Nút gửi lại cùng một lần bấm (mất mạng): trả trạng thái cũ, không đếm thêm
        if (pressKey != null && Objects.equals(pressKey, button.lastPressKey()) && button.lastAlertId() != null) {
            return status(button, store.findById(button.lastAlertId()).orElseThrow());
        }
        Instant now = time.now();
        boolean noOnDutyDoctor =
                staff.map(port -> port.onDutyDoctors(now).isEmpty()).orElse(true);
        var alert = alerts.requestAlert(
                        new CreateAlertCommand(
                                null,
                                button.floorAreaId(),
                                EmergencyAssistService.ALERT_TYPE,
                                TypeLock.forFixedButton(button.id()),
                                IncidentLevel.CRITICAL,
                                now,
                                "M05.FIXED_BUTTON",
                                null,
                                "Nút khẩn cấp: " + button.locationLabel(),
                                null),
                        created -> FixedButtonNotices.pressed(
                                created, button.floorAreaId(), button.locationLabel(), noOnDutyDoctor, now))
                .orElseThrow();
        if (alert.occurrenceCount() == 1 && noOnDutyDoctor) store.markNoOnDutyDoctor(alert.id());
        if (alert.occurrenceCount() > 1
                && (alert.status() == AlertStatus.NEW || alert.status() == AlertStatus.ESCALATED)) {
            events.publishEvent(new AlertNoticeRequested(
                    alert.id(),
                    FixedButtonNotices.pressed(
                            alert, button.floorAreaId(), button.locationLabel(), noOnDutyDoctor, now)));
        }
        buttons.recordPress(button.id(), pressKey, alert.id());
        return status(button, alert);
    }

    /** Cảnh báo đang mở của lần bấm gần nhất; rỗng khi không có. */
    @Transactional
    public Optional<Status> current(String key) {
        FixedButton button = button(key);
        return Optional.ofNullable(button.lastAlertId())
                .flatMap(store::findById)
                .filter(alert -> OPEN.contains(alert.status()))
                .map(alert -> status(button, alert));
    }

    private FixedButton button(String key) {
        return buttons.lockByKeyHash(sha256(key == null ? "" : key))
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.UNAUTHORIZED, "INVALID_DEVICE", "Nút chưa được khai báo hoặc đã khóa"));
    }

    private Status status(FixedButton button, AlertRecord alert) {
        String receiver = alert.receiverId() == null
                ? null
                : accounts.fullName(alert.receiverId()).orElse(null);
        String text = alert.arrivedAt() != null ? "ARRIVED" : alert.receiverId() != null ? "RECEIVED" : "SENT";
        return new Status(alert.id(), text, button.locationLabel(), receiver, alert.arrivedAt());
    }

    static String sha256(String value) {
        try {
            return HexFormat.of()
                    .formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
