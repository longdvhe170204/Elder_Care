package com.eldercare.backend.incident.internal.incident.service;

import static com.eldercare.backend.incident.internal.incident.domain.IncidentActions.CLOSED;
import static com.eldercare.backend.incident.internal.incident.domain.IncidentActions.RECEIVED;
import static com.eldercare.backend.incident.internal.incident.domain.IncidentActions.RECORDED;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionBasis;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.care.api.ActivityRegistrationAutoCancelApi;
import com.eldercare.backend.care.api.CarePlanReviewApi;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.ReasonRequiredException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.dto.FamilyNotice;
import com.eldercare.backend.incident.api.dto.RecordIncidentCommand;
import com.eldercare.backend.incident.api.events.ContactListRequested;
import com.eldercare.backend.incident.api.events.FallIncidentRecorded;
import com.eldercare.backend.incident.api.events.IncidentNotificationCreated;
import com.eldercare.backend.incident.api.events.IncidentRecorded;
import com.eldercare.backend.incident.api.events.InfectionSuspicionChanged;
import com.eldercare.backend.incident.api.events.PostFallFollowUpRequested;
import com.eldercare.backend.incident.api.spi.AlertStaffPort;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.incident.internal.alert.domain.IncidentTypeView;
import com.eldercare.backend.incident.internal.alert.service.AcknowledgementDeadlines;
import com.eldercare.backend.incident.internal.alert.service.IncidentCatalogService;
import com.eldercare.backend.incident.internal.governance.service.MonitoringLock;
import com.eldercare.backend.incident.internal.incident.domain.EmergencyActivationRequested;
import com.eldercare.backend.incident.internal.incident.domain.FallMonitoringSetting;
import com.eldercare.backend.incident.internal.incident.domain.NewIncident;
import com.eldercare.backend.incident.internal.incident.domain.RecordedIncident;
import com.eldercare.backend.incident.internal.incident.persistence.FallMonitoringStore;
import com.eldercare.backend.incident.internal.incident.persistence.IncidentStore;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.roombedallocation.api.ResidentLocationApi;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lệnh "Ghi nhận sự cố" (T035 lát 1; FR-040 → FR-043 a, b; FR-047 a; FR-047b). Các tác động riêng của loại Ngã
 * (FR-051), lây nhiễm nghi ngờ (mục I) và thẻ khẩn cấp (mục G) làm ở lát sau.
 */
@Service
public class IncidentRecordService {
    private static final String ENTITY = "M05.INCIDENT";
    private static final String FACILITY = "FACILITY";
    /** Giới hạn độ dài văn bản tự do (khớp ô nhập trên web) và độ lệch đồng hồ cho phép khi so với hiện tại. */
    static final int MAX_TEXT = 2000;

    static final long CLOCK_SKEW_MINUTES = 5;
    private static final String FALL = "FALL";
    private static final String SUSPECTED_INFECTION = "SUSPECTED_INFECTION";
    /** FR-043 (b) sửa theo spec 013 FR-022: không báo đánh giá lại ở mọi mức. */
    static final Set<String> NO_REASSESSMENT = Set.of("BELONGINGS_LOST", "BELONGINGS_DAMAGED");
    /** BF-06: người có chuyên môn y tế ghi sự cố đang xảy ra thì được ghi là người xử lý (tự tiếp nhận). */
    private static final Set<com.eldercare.backend.common.Role> AUTO_RECEIVERS =
            Set.of(com.eldercare.backend.common.Role.DOCTOR, com.eldercare.backend.common.Role.NURSING_STAFF);
    /** BF-06: người đóng được sự cố khi ghi nhận sau (như đóng sự cố Trung bình, Khẩn cấp). */
    private static final Set<com.eldercare.backend.common.Role> RECORD_CLOSERS = Set.of(
            com.eldercare.backend.common.Role.DOCTOR,
            com.eldercare.backend.common.Role.NURSING_STAFF,
            com.eldercare.backend.common.Role.FLOOR_MANAGER);

    private static final Set<String> CONTEXTS = Set.of(
            "CARE",
            "EATING",
            "MEDICATION",
            "MOBILITY",
            "ACTIVITY",
            "TRANSPORT",
            "TREATMENT",
            "OFFSITE_ACTIVITY",
            "WRONG_MEAL_SERVED",
            "BELONGINGS");

    private final IncidentStore incidents;
    private final IncidentCatalogService catalog;
    private final PermissionApi permissions;
    private final AuditLogApi audit;
    private final ApplicationEventPublisher events;
    private final BusinessTime time;
    private final ParameterApi parameters;
    private final MonitoringLock monitoringLock;
    private final Optional<AlertStaffPort> staff;
    private final Optional<ResidentApi> residents;
    private final Optional<ActivityRegistrationAutoCancelApi> autoCancel;
    private final Optional<ResidentLocationApi> locations;
    private final FallMonitoringStore fallMonitoring;
    private final CarePlanReviewApi carePlanReview;

    public IncidentRecordService(
            IncidentStore incidents,
            IncidentCatalogService catalog,
            PermissionApi permissions,
            AuditLogApi audit,
            ApplicationEventPublisher events,
            BusinessTime time,
            ParameterApi parameters,
            MonitoringLock monitoringLock,
            @Autowired(required = false) AlertStaffPort staff,
            @Autowired(required = false) ResidentApi residents,
            @Autowired(required = false) ResidentLocationApi locations,
            FallMonitoringStore fallMonitoring,
            @Autowired(required = false) ActivityRegistrationAutoCancelApi autoCancel,
            CarePlanReviewApi carePlanReview) {
        this.incidents = incidents;
        this.catalog = catalog;
        this.permissions = permissions;
        this.audit = audit;
        this.events = events;
        this.time = time;
        this.parameters = parameters;
        this.monitoringLock = monitoringLock;
        this.staff = Optional.ofNullable(staff);
        this.residents = Optional.ofNullable(residents);
        this.locations = Optional.ofNullable(locations);
        this.fallMonitoring = fallMonitoring;
        this.autoCancel = Optional.ofNullable(autoCancel);
        this.carePlanReview = carePlanReview;
    }

    @Transactional
    public RecordedIncident record(RecordIncidentCommand command, CurrentUser user) {
        return record(command, user, null);
    }

    /** Ghi nhận kèm cảnh báo nguồn (lệnh Chuyển sự cố, FR-029); kiểm quyền ghi vẫn theo đối tượng bên trong. */
    @Transactional
    public RecordedIncident record(RecordIncidentCommand command, CurrentUser user, Long sourceAlertId) {
        var type = activeType(command.incidentTypeId());
        boolean facility = FACILITY.equals(type.code());
        Long residentId = command.residentId();
        if (residentId == null && !facility) {
            throw blocked("FR-040", "Sự cố phải gắn người cao tuổi, trừ loại cơ sở vật chất");
        }
        if (facility && command.floorAreaId() == null) {
            throw blocked("FR-040", "Sự cố cơ sở vật chất phải có tầng hoặc khu vực");
        }
        if (command.description() == null || command.description().isBlank()) {
            throw new InvalidValueException("Thiếu mô tả sự cố");
        }
        if (command.description().length() > MAX_TEXT) {
            throw new InvalidValueException("Mô tả sự cố tối đa " + MAX_TEXT + " ký tự");
        }
        if (command.source() != null && !CONTEXTS.contains(command.source())) {
            throw new InvalidValueException("Bối cảnh sự cố không hợp lệ");
        }
        checkTimes(command, time.now());
        IncidentLevel level = level(command.level());
        var familyNotice = checkedFamilyNotice(command, time.now());
        if (command.closeNow()) {
            if (!command.recordedLater()) throw new InvalidValueException("Chỉ ghi nhận sau mới đóng luôn được");
            if (command.resolution() == null || command.resolution().isBlank()) {
                throw new InvalidValueException("Thiếu kết quả xử lý");
            }
            if (command.resolution().length() > MAX_TEXT) {
                throw new InvalidValueException("Kết quả xử lý tối đa " + MAX_TEXT + " ký tự");
            }
            if (user.roles().stream().noneMatch(RECORD_CLOSERS::contains)) {
                throw new PermissionDeniedException("Chỉ Điều dưỡng, Trưởng tầng, Bác sĩ đóng sự cố khi ghi nhận");
            }
        }
        if (level.ordinal() < type.defaultLevel().ordinal()
                && (command.lowerLevelReason() == null
                        || command.lowerLevelReason().isBlank())) {
            throw new ReasonRequiredException();
        }

        Long floorAreaId = residentId == null ? command.floorAreaId() : residentFloor(residentId, command);
        var permission = permissions.hasPermission(
                user,
                new PermissionKey(Function.INCIDENT_EMERGENCY, Operation.CREATE),
                new Target(ENTITY, null, residentId, floorAreaId));
        if (!permission.allowed()) throw new PermissionDeniedException("Không có quyền ghi nhận sự cố");
        boolean outOfScope =
                permission.basis().map(PermissionBasis.OUT_OF_SCOPE::equals).orElse(false);

        if (residentId != null) {
            if (residents.isPresent() && residents.get().isFinalStatus(residentId)) {
                throw blocked("FR-041", "Người cao tuổi đã ở trạng thái cuối");
            }
            // Cụ đang ở bệnh viện: không ghi sự cố mới đang diễn ra; ghi nhận sau (việc đã xảy ra trước đó) vẫn được
            // (BF-06)
            if (!command.recordedLater()
                    && residents.isPresent()
                    && residents.get().status(residentId)
                            == com.eldercare.backend.resident.api.dto.ResidentStatus.HOSPITALIZED) {
                throw blocked("FR-040", "Người cao tuổi đang ở bệnh viện, không ghi sự cố mới");
            }
            monitoringLock.lock(residentId);
            var open = incidents.openEmergency(residentId);
            // Ghi nhận sau: việc đã xong, không hỏi tham gia hay tạo riêng như sự cố đang diễn ra (BF-06)
            if (open.isPresent() && !command.createDespiteExisting() && !command.recordedLater()) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "OPEN_EMERGENCY_INCIDENT_EXISTS",
                        "Người cao tuổi đang có sự cố Khẩn cấp chưa đóng",
                        Map.of("incidentId", open.get()));
            }
        }

        var now = time.now();
        boolean noOnDutyDoctor = level == IncidentLevel.CRITICAL
                && staff.map(port -> port.onDutyDoctors(now).isEmpty()).orElse(true);
        var deadline = command.recordedLater()
                ? null
                : AcknowledgementDeadlines.of(level, now, floorAreaId, parameters, staff);
        long id = incidents.insert(new NewIncident(
                residentId,
                type.id(),
                type.code(),
                command.source(),
                command.occurredAt(),
                detectedAt(command, now),
                floorAreaId,
                command.location(),
                command.ongoingActivity(),
                command.description(),
                command.initialResponse(),
                level,
                level.ordinal() < type.defaultLevel().ordinal() ? command.lowerLevelReason() : null,
                outOfScope,
                user.accountId(),
                now,
                deadline,
                noOnDutyDoctor,
                sourceAlertId));

        if (command.recordedLater() || familyNotice != null) {
            incidents.saveFamilyNotice(
                    id,
                    command.recordedLater(),
                    familyNotice == null ? "NONE" : familyNotice.state(),
                    familyNotice != null && FamilyNotice.INFORMED.equals(familyNotice.state())
                            ? user.accountId()
                            : null,
                    familyNotice != null && FamilyNotice.INFORMED.equals(familyNotice.state())
                            ? familyNotice.at() == null ? now : familyNotice.at()
                            : null,
                    familyNotice == null ? null : familyNotice.method(),
                    familyNotice == null ? null : familyNotice.note());
        }
        if (command.closeNow()) {
            incidents.closeRecordedLater(id, command.resolution().strip(), user.accountId(), now);
            audit.write(AuditLogEntry.builder()
                    .action(CLOSED)
                    .entity(ENTITY, id)
                    .resident(residentId)
                    .before(Map.of("status", "NEW"))
                    .after(Map.of("status", "CLOSED", "recordedLater", true))
                    .build());
            if (residentId != null) {
                events.publishEvent(
                        new com.eldercare.backend.incident.internal.governance.domain.ResidentItemClosed(residentId));
            }
        } else if (command.autoReceive()
                && !command.recordedLater()
                && sourceAlertId == null
                && user.roles().stream().anyMatch(AUTO_RECEIVERS::contains)) {
            // Người ghi là Bác sĩ, Điều dưỡng: ghi là người xử lý, không phải bấm Tiếp nhận (BF-06)
            var state = incidents.lock(id).orElseThrow();
            incidents.receive(id, user.accountId(), now, state.version());
            audit.write(AuditLogEntry.builder()
                    .action(RECEIVED)
                    .entity(ENTITY, id)
                    .resident(residentId)
                    .before(Map.of("status", "NEW"))
                    .after(Map.of("status", "IN_PROGRESS", "receivedBy", user.accountId(), "auto", true))
                    .build());
        }
        var after = new HashMap<String, Object>();
        after.put("type", type.code());
        after.put("level", level.name());
        after.put("outOfScope", outOfScope);
        if (command.recordedLater()) after.put("recordedLater", true);
        audit.write(AuditLogEntry.builder()
                .action(RECORDED)
                .entity(ENTITY, id)
                .resident(residentId)
                .after(after)
                .build());

        if (residentId != null) {
            boolean needsReassessment =
                    !NO_REASSESSMENT.contains(type.code()) && (level != IncidentLevel.LOW || FALL.equals(type.code()));
            events.publishEvent(new IncidentRecorded(id, residentId, type.code(), level.name(), needsReassessment));
        }
        if (command.recordedLater()) {
            boolean familyNotYet = familyNotice != null && FamilyNotice.NOT_YET.equals(familyNotice.state());
            events.publishEvent(new IncidentNotificationCreated(
                    id,
                    IncidentLevel.LOW.name(),
                    ENTITY + ":" + id + ":RECORDED_LATER",
                    now,
                    IncidentNotices.recordedLater(id, residentId, floorAreaId, familyNotYet, user.accountId(), now)));
        } else {
            events.publishEvent(new IncidentNotificationCreated(
                    id,
                    level.name(),
                    ENTITY + ":" + id + ":RECORDED",
                    now,
                    IncidentNotices.recorded(
                            id,
                            residentId,
                            floorAreaId,
                            level,
                            noOnDutyDoctor,
                            familyNotice != null && FamilyNotice.INFORMED.equals(familyNotice.state()),
                            user.accountId(),
                            now)));
        }
        if (!command.recordedLater() && residentId != null && level == IncidentLevel.CRITICAL) {
            events.publishEvent(new EmergencyActivationRequested(
                    id, residentId, floorAreaId, noOnDutyDoctor, user.accountId(), now));
        }
        if (residentId != null && FALL.equals(type.code())) {
            startFallMonitoring(id, residentId, floorAreaId, command.occurredAt(), now, user.accountId());
        }
        if (residentId != null && SUSPECTED_INFECTION.equals(type.code())) {
            startInfectionSuspicion(id, residentId, floorAreaId, now, user.accountId());
        }
        return new RecordedIncident(id, outOfScope, noOnDutyDoctor);
    }

    /** Mục I khi sự cố là lây nhiễm nghi ngờ (FR-060): báo lập danh sách tiếp xúc, đặt dấu nghi nhiễm. */
    void startInfectionSuspicion(long id, long residentId, Long floorAreaId, Instant now, long actor) {
        events.publishEvent(new ContactListRequested(
                id,
                residentId,
                ENTITY + ":" + id + ":CONTACT_LIST_REQUESTED",
                now,
                IncidentNotices.contactListRequested(id, residentId, floorAreaId, actor, now)));
        events.publishEvent(new InfectionSuspicionChanged(residentId, id, true, now));
        // 014 FR-021a: hủy đăng ký hoạt động nhóm chưa diễn ra cùng transaction của lệnh (C-02)
        autoCancel.ifPresent(api -> api.cancelForSuspectedInfection(residentId, now));
    }

    /**
     * FR-051, FR-052 (research S-14): mở khoảng theo dõi sau ngã (thay khoảng đang có), báo 005 xem xét kế hoạch và báo
     * Người phụ trách ca lập công việc theo dõi. Không tạo lịch đo hay công việc (Q-306, Q-307).
     */
    void startFallMonitoring(
            long incidentId, long residentId, Long floorAreaId, Instant occurredAt, Instant now, long actor) {
        var setting = parameters.read(ParameterCode.CFG_M05_06).asTable(FallMonitoringSetting.class);
        var interval = setting.interval().toDuration();
        var anchor = setting.anchor(occurredAt, now);
        var endsAt = anchor.plus(setting.duration().toDuration());
        fallMonitoring.start(residentId, incidentId, anchor, endsAt, interval, actor);
        events.publishEvent(new FallIncidentRecorded(residentId, incidentId));
        // BR-M04-20 (005 mục 1.10b): 005 báo xem xét kế hoạch trong transaction của lệnh; lỗi thì lệnh rollback
        carePlanReview.fallIncidentRecorded(residentId, incidentId);
        events.publishEvent(new PostFallFollowUpRequested(
                residentId,
                incidentId,
                anchor,
                endsAt,
                interval,
                ENTITY + ":" + incidentId + ":POST_FALL_FOLLOW_UP",
                now,
                IncidentNotices.postFallFollowUp(incidentId, residentId, floorAreaId, actor, now)));
    }

    /** Ghi nhận sau phải nói rõ đã báo người nhà chưa (BF-06); ghi thường thì không bắt buộc. */
    /** Giờ xảy ra, giờ phát hiện không ở tương lai; giờ xảy ra không sau giờ phát hiện (BF-06). */
    static void checkTimes(RecordIncidentCommand command, Instant now) {
        var limit = now.plus(java.time.Duration.ofMinutes(CLOCK_SKEW_MINUTES));
        if (command.occurredAt() != null && command.occurredAt().isAfter(limit)) {
            throw new InvalidValueException("Giờ xảy ra không được sau hiện tại");
        }
        if (command.detectedAt() != null && command.detectedAt().isAfter(limit)) {
            throw new InvalidValueException("Giờ phát hiện không được sau hiện tại");
        }
        if (command.occurredAt() != null
                && command.detectedAt() != null
                && command.occurredAt().isAfter(command.detectedAt())) {
            throw new InvalidValueException("Giờ xảy ra không được sau giờ phát hiện");
        }
    }

    static FamilyNotice checkedFamilyNotice(RecordIncidentCommand command, Instant now) {
        var notice = command.familyNotice();
        if (notice == null) {
            if (command.recordedLater() && command.residentId() != null) {
                throw new InvalidValueException("Ghi nhận sau phải chọn đã báo người nhà chưa");
            }
            return null;
        }
        if (!FamilyNotice.INFORMED.equals(notice.state()) && !FamilyNotice.NOT_YET.equals(notice.state())) {
            throw new InvalidValueException("Trạng thái báo người nhà không hợp lệ");
        }
        if (FamilyNotice.INFORMED.equals(notice.state()) && !FamilyNoticeMethods.VALID.contains(notice.method())) {
            throw new InvalidValueException("Cách báo người nhà không hợp lệ");
        }
        if (notice.at() != null && notice.at().isAfter(now.plus(java.time.Duration.ofMinutes(CLOCK_SKEW_MINUTES)))) {
            throw new InvalidValueException("Thời điểm báo người nhà không được sau hiện tại");
        }
        return notice;
    }

    private IncidentTypeView activeType(long typeId) {
        return catalog.incidentTypes().stream()
                .filter(type -> type.id() == typeId && type.active())
                .findFirst()
                .orElseThrow(() -> new InvalidValueException("Loại sự cố không tồn tại hoặc đã ngừng dùng"));
    }

    private static IncidentLevel level(String value) {
        try {
            return IncidentLevel.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new InvalidValueException("Mức sự cố không hợp lệ");
        }
    }

    /** Tầng của người cao tuổi theo giường đang giữ (research S-08); chưa có nguồn thì dùng tầng người ghi chọn. */
    private Long residentFloor(long residentId, RecordIncidentCommand command) {
        return locations
                .flatMap(api -> api.current(residentId))
                .map(location -> location.floorId())
                .orElse(command.floorAreaId());
    }

    private static ConditionNotMetException blocked(String code, String message) {
        return new ConditionNotMetException(List.of(new UnmetCondition(code, message)));
    }

    /** Không gửi giờ phát hiện thì lấy giờ ghi nhận (cột bắt buộc), không sớm hơn giờ xảy ra. */
    private static Instant detectedAt(RecordIncidentCommand command, Instant now) {
        if (command.detectedAt() != null) return command.detectedAt();
        return command.occurredAt() != null && command.occurredAt().isAfter(now) ? command.occurredAt() : now;
    }
}
