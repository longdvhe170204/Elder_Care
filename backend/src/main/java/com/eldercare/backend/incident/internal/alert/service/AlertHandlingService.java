package com.eldercare.backend.incident.internal.alert.service;

import static com.eldercare.backend.incident.internal.alert.domain.AlertActions.ARRIVED;
import static com.eldercare.backend.incident.internal.alert.domain.AlertActions.ASSIGNED;
import static com.eldercare.backend.incident.internal.alert.domain.AlertActions.CLOSED;
import static com.eldercare.backend.incident.internal.alert.domain.AlertActions.HANDLING_STARTED;
import static com.eldercare.backend.incident.internal.alert.domain.AlertActions.LEVEL_CHANGED;
import static com.eldercare.backend.incident.internal.alert.domain.AlertActions.RECEIVED;
import static com.eldercare.backend.incident.internal.alert.domain.AlertActions.RESIDENT_ATTACHED;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.ApproverApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.FailedLayer;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.shared.api.RecordEventApi;
import com.eldercare.backend.administration.shared.api.dto.EntityRef;
import com.eldercare.backend.administration.shared.api.dto.SharedKind;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.error.AlreadyProcessedException;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.ReasonRequiredException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.events.AlertLevelRaised;
import com.eldercare.backend.incident.api.events.AssigneeChanged;
import com.eldercare.backend.incident.api.spi.AlertStaffPort;
import com.eldercare.backend.incident.internal.alert.domain.AlertNoticeRequested;
import com.eldercare.backend.incident.internal.alert.domain.AlertRecord;
import com.eldercare.backend.incident.internal.alert.domain.AlertResidentAttaching;
import com.eldercare.backend.incident.internal.alert.domain.AlertStatus;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.incident.internal.alert.domain.TypeLock;
import com.eldercare.backend.incident.internal.alert.persistence.AlertStore;
import com.eldercare.backend.incident.internal.critical.persistence.CriticalCareStore;
import com.eldercare.backend.incident.internal.governance.domain.ResidentItemClosed;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lệnh xử lý cảnh báo sau Tiếp nhận (bảng FR-029): Bắt đầu xử lý, Nâng/Hạ mức, Đóng, Giao người phụ trách. Người xử lý
 * theo FR-036 (quyền Sửa "Xử lý cảnh báo" trong phạm vi, gồm Người phụ trách ca theo nhiệm vụ); Quản lý viện chỉ được giao
 * khi là người phụ trách (Q-71). Chú thích quyền ở mức Xem như lệnh Tiếp nhận; quyền Sửa trong phạm vi kiểm trong lệnh.
 */
@Service
public class AlertHandlingService {
    private static final String ENTITY = AlertNotices.SOURCE_TYPE;
    private static final Set<AlertStatus> OPEN =
            Set.of(AlertStatus.NEW, AlertStatus.ESCALATED, AlertStatus.RECEIVED, AlertStatus.IN_PROGRESS);
    private static final PermissionKey HANDLING = new PermissionKey(Function.ALERT_HANDLING, Operation.UPDATE);
    /** Khóa loại của cảnh báo công việc Bắt buộc quá hạn (research S-08): đóng phải có lý do (BR-M04-06). */
    private static final String OVERDUE_TASK_PREFIX = TypeLock.OVERDUE_TASK_PREFIX;
    /**
     * Q-442, sửa theo chốt BF-06 (2026-11-25): Điều dưỡng, Trưởng tầng (trong phạm vi tầng) và Bác sĩ đóng cảnh báo; Quản lý
     * viện không đóng (chỉ giao người). Nhân viên chăm sóc đóng riêng cảnh báo nhắc việc chăm sóc mức Nhẹ ({@link #isCareReminder}).
     */
    static final Set<Role> CLOSERS = Set.of(Role.NURSING_STAFF, Role.FLOOR_MANAGER, Role.DOCTOR);
    /** Loại cảnh báo nhắc việc chăm sóc (uống nước thiếu, việc chăm sóc quá hạn): nhân viên chăm sóc đóng được khi mức Nhẹ. */
    private static final Set<String> CARE_REMINDER_TYPES = Set.of("LOW_WATER_INTAKE", "OVERDUE_CARE_TASK");
    /** Cảnh báo từ nút SOS, nút hỗ trợ khẩn cấp: luồng khẩn cấp gác lại, giữ người đóng như FR-036 (2026-11-22). */
    static final Set<String> PRESSED_TYPES = Set.of("RESIDENT_HELP_REQUEST", "STAFF_ASSIST_REQUEST");
    /** FR-087: người ghi kết quả theo dõi. */
    static final Set<Role> FOLLOWERS = Set.of(Role.NURSING_STAFF, Role.CAREGIVER, Role.FLOOR_MANAGER, Role.DOCTOR);

    private static final PermissionKey VIEW = new PermissionKey(Function.ALERT_HANDLING, Operation.VIEW);
    private static final AuditAction FOLLOW_UP_RECORDED = new AuditAction("ALERT_FOLLOW_UP_RECORDED", false);

    private final AlertStore alerts;
    private final PermissionApi permissions;
    private final ApproverApi approvers;
    private final AccountApi accounts;
    private final AuditLogApi audit;
    private final ApplicationEventPublisher events;
    private final ParameterApi parameters;
    private final BusinessTime time;
    private final Optional<AlertStaffPort> staff;
    private final AlertHistory history;
    private final AlertFollowUps followUps;
    private final Optional<RecordEventApi> records;

    // Gắn người cao tuổi lúc đóng cảnh báo chưa gắn ai (nút bấm tại chỗ, nút hỗ trợ)
    public AlertHandlingService(
            AlertStore alerts,
            PermissionApi permissions,
            ApproverApi approvers,
            AccountApi accounts,
            AuditLogApi audit,
            ApplicationEventPublisher events,
            ParameterApi parameters,
            BusinessTime time,
            @Autowired(required = false) AlertStaffPort staff,
            @Autowired(required = false) RecordEventApi records) {
        this.alerts = alerts;
        this.permissions = permissions;
        this.approvers = approvers;
        this.accounts = accounts;
        this.audit = audit;
        this.events = events;
        this.parameters = parameters;
        this.time = time;
        this.staff = Optional.ofNullable(staff);
        this.history = new AlertHistory(records);
        this.followUps = new AlertFollowUps(records);
        this.records = Optional.ofNullable(records);
    }

    /** Đã tiếp nhận → Đang xử lý; người ra lệnh nhận cảnh báo (FR-031 "nhận từ người khác bằng Bắt đầu xử lý"). */
    @Transactional
    public void startHandling(long alertId, CurrentUser user) {
        var alert = lockForReceiver(alertId, user);
        requireStatus(alert, AlertStatus.RECEIVED);
        alerts.startHandling(alertId, user.accountId(), alert.version());
        var now = time.now();
        history.add(alertId, "HANDLING_STARTED", Map.of("by", user.accountId()), now);
        write(HANDLING_STARTED, alert, Map.of("status", AlertStatus.IN_PROGRESS.name()), null);
    }

    /**
     * "Đã tới nơi" (FR-047j, BR-M05-30): cảnh báo từ nút SOS hoặc nút hỗ trợ, Đã tiếp nhận hoặc Đang xử lý, chỉ người
     * phụ trách hoặc người đã tiếp nhận; một lần, không đổi trạng thái.
     */
    @Transactional
    public void markArrived(long alertId, CurrentUser user) {
        var alert = lockForReceiver(alertId, user);
        if (!Set.of("RESIDENT_HELP_REQUEST", "STAFF_ASSIST_REQUEST").contains(alert.type())) {
            throw blocked("FR-047j", "Chỉ cảnh báo từ nút SOS hoặc nút hỗ trợ khẩn cấp có mốc tới nơi");
        }
        if (alert.status() != AlertStatus.RECEIVED && alert.status() != AlertStatus.IN_PROGRESS) {
            throw blocked("FR-047j", "Chỉ ghi tới nơi khi cảnh báo Đã tiếp nhận hoặc Đang xử lý");
        }
        long me = user.accountId();
        if (!Long.valueOf(me).equals(alert.assigneeId()) && !Long.valueOf(me).equals(alert.receiverId())) {
            throw new PermissionDeniedException("Chỉ người phụ trách cảnh báo ghi đã tới nơi");
        }
        if (alert.arrivedAt() != null) throw new AlreadyProcessedException("Đã ghi tới nơi");
        var now = time.now();
        alerts.markArrived(alertId, me, now);
        history.add(alertId, "ARRIVED", Map.of("by", me), now);
        write(ARRIVED, alert, Map.of("arrivedAt", now.toString()), null);
    }

    /** Nâng/Hạ mức khi đang mở; hạ từ Khẩn cấp chỉ Bác sĩ; Mới, Leo thang tính lại hạn từ lúc đổi (bảng FR-029). */
    @BusinessCommand
    @RequiresPermission(function = Function.ALERT_HANDLING, operation = Operation.VIEW)
    @Transactional
    public void changeLevel(Target scopeTarget, long alertId, IncidentLevel newLevel, Reason reason, CurrentUser user) {
        if (reason == null) throw new ReasonRequiredException();
        if (newLevel == null) throw new InvalidValueException("Thiếu mức mới");
        var alert = lockForHandler(alertId, user);
        if (!OPEN.contains(alert.status())) throw blocked("FR-029", "Cảnh báo đã kết thúc");
        if (alert.level() == newLevel) throw new InvalidValueException("Mức mới phải khác mức hiện tại");
        if (alert.level() == IncidentLevel.CRITICAL && !user.roles().contains(Role.DOCTOR)) {
            throw new PermissionDeniedException("Chỉ Bác sĩ được hạ cảnh báo khỏi mức Khẩn cấp");
        }
        var now = time.now();
        boolean waiting = alert.status() == AlertStatus.NEW || alert.status() == AlertStatus.ESCALATED;
        Instant deadline =
                waiting ? AcknowledgementDeadlines.of(newLevel, now, alert.floorAreaId(), parameters, staff) : null;
        alerts.changeLevel(alertId, newLevel, deadline, alert.version());
        history.add(alertId, "LEVEL_CHANGED", Map.of("from", alert.level().name(), "to", newLevel.name()), now);
        write(LEVEL_CHANGED, alert, Map.of("level", newLevel.name()), reason);
        if (newLevel.ordinal() > alert.level().ordinal()) {
            // Người nhận theo mức mới: chờ task 007 T016a (dòng chờ chủ dự án ở team-plan mục 8), như lần gộp nâng mức.
            events.publishEvent(new AlertLevelRaised(
                    alertId,
                    newLevel.name(),
                    alert.noOnDutyDoctor(),
                    ENTITY + ":" + alertId + ":LEVEL_RAISED:" + newLevel.name() + ":" + now.toEpochMilli(),
                    now,
                    List.of()));
        }
    }

    /**
     * Đang xử lý → Đã đóng: kết quả bắt buộc; cảnh báo công việc Bắt buộc quá hạn cần lý do (BR-M04-06); cảnh báo nguy
     * kịch cần kết quả xác nhận lại và lựa chọn đã ghi (FR-050d).
     */
    public void close(long alertId, String resolution, Reason reason, CurrentUser user) {
        close(alertId, resolution, reason, false, user);
    }

    /**
     * Như {@link #close(long, String, Reason, CurrentUser)}; {@code falseAlarm} chỉ cho cảnh báo SOS: người cao tuổi bấm
     * nhầm, nhân viên tới thấy bình thường. Điều dưỡng, trưởng tầng, bác sĩ đóng được dù có Bác sĩ trực, kết quả ghi rõ
     * "Báo nhầm" và bác sĩ trực được báo. Không áp cho cảnh báo đã gắn cờ nguy kịch.
     */
    @Transactional
    public void close(long alertId, String resolution, Reason reason, boolean falseAlarm, CurrentUser user) {
        close(alertId, resolution, reason, falseAlarm, null, user);
    }

    /** Như trên; {@code residentId} gắn người liên quan vào cảnh báo chưa gắn ai, trong cùng lệnh đóng. */
    @Transactional
    public void close(
            long alertId, String resolution, Reason reason, boolean falseAlarm, Long residentId, CurrentUser user) {
        boolean careOnly = isCareOnly(user);
        var alert = careOnly ? lockForCareReminder(alertId, user) : lockForReceiver(alertId, user);
        if (falseAlarm) {
            if (!SosService.ALERT_TYPE.equals(alert.type())) {
                throw new InvalidValueException("Báo nhầm chỉ áp dụng cho cảnh báo SOS");
            }
            if (alert.criticalFlagId() != null) {
                throw new InvalidValueException("Cảnh báo đã ghi nguy kịch, không đóng là báo nhầm");
            }
            if (resolution != null && !resolution.isBlank()) resolution = "Báo nhầm: " + resolution.trim();
        }
        if (!careOnly && !senderShortcut(alert, user)) {
            boolean allowed = falseAlarm ? user.roles().stream().anyMatch(CLOSERS::contains) : mayClose(alert, user);
            if (!allowed) {
                throw new PermissionDeniedException(
                        "Cảnh báo SOS do Bác sĩ đóng; không có Bác sĩ trực thì Điều dưỡng, Trưởng tầng đóng. Cảnh báo khác: Điều dưỡng, Trưởng tầng, Bác sĩ (Q-442, BF-06)");
            }
            requireStatus(alert, AlertStatus.IN_PROGRESS);
        }
        if (resolution == null || resolution.isBlank()) throw new InvalidValueException("Thiếu kết quả xử lý");
        if (resolution.length() > 200) throw new InvalidValueException("Kết quả xử lý tối đa 200 ký tự");
        boolean overdueTask =
                alert.typeLock().startsWith(OVERDUE_TASK_PREFIX) || "OVERDUE_CARE_TASK".equals(alert.type());
        if (reason == null && (careOnly || overdueTask)) {
            throw new ReasonRequiredException();
        }
        if (alert.criticalFlagId() != null) requireCriticalOutcome(alertId);
        var now = time.now();
        // Kho chỉ đóng cảnh báo Đang xử lý: Nhân viên chăm sóc đóng cảnh báo chưa ai nhận thì ghi hai bước đó trước
        int version = careOnly && alert.status() != AlertStatus.IN_PROGRESS
                ? receiveAndStart(alert, user, now, alert.version(), "byCaregiver")
                : startAsSender(alert, user, now, alert.version());
        Long resident = alert.residentId();
        if (residentId != null && resident == null) {
            events.publishEvent(new AlertResidentAttaching(alertId, residentId));
            alerts.attachResident(alertId, residentId);
            resident = residentId;
            version++;
        }
        alerts.close(alertId, resolution, reason == null ? null : reason.value(), user.accountId(), now, version);
        history.add(alertId, "CLOSED", Map.of("by", user.accountId()), now);
        write(CLOSED, alert, Map.of("status", AlertStatus.CLOSED.name(), "falseAlarm", falseAlarm), reason);
        if (falseAlarm) {
            events.publishEvent(new AlertNoticeRequested(alertId, SosNotices.falseAlarm(alert, resolution, now)));
        }
        if (resident != null) events.publishEvent(new ResidentItemClosed(resident));
    }

    /** Tài khoản chỉ có vai trò Nhân viên chăm sóc (không có vai trò xử lý nào khác). */
    static boolean isCareOnly(CurrentUser user) {
        return user.roles().contains(Role.CAREGIVER) && user.roles().stream().noneMatch(CLOSERS::contains);
    }

    /** Cảnh báo nhắc việc chăm sóc (uống nước, việc quá hạn; không phải Khẩn cấp): nhân viên chăm sóc có người cao tuổi trong phạm vi đóng được, kèm lý do (BF-06). */
    static boolean isCareReminder(AlertRecord alert) {
        return alert.level() != IncidentLevel.CRITICAL && CARE_REMINDER_TYPES.contains(alert.type());
    }

    /** Khóa cảnh báo cho nhân viên chăm sóc đóng: chỉ cần quyền xem trong phạm vi, như ghi theo dõi (FR-087). */
    private AlertRecord lockForCareReminder(long alertId, CurrentUser user) {
        var alert = alerts.lock(alertId).orElseThrow(NotFoundException::new);
        var permission = permissions.hasPermission(user, VIEW, target(alert));
        if (!permission.allowed()) {
            if (permission.failedLayer().orElse(null) == FailedLayer.SCOPE) throw new NotFoundException();
            throw new PermissionDeniedException("Không có quyền xem cảnh báo");
        }
        if (!isCareReminder(alert)) {
            throw new PermissionDeniedException(
                    "Nhân viên chăm sóc chỉ đóng cảnh báo nhắc việc chăm sóc (uống nước, việc chăm sóc quá hạn)");
        }
        if (!OPEN.contains(alert.status())) throw blocked("FR-029", "Cảnh báo đã kết thúc");
        return alert;
    }

    /** Q-442 sửa BF-06: Điều dưỡng, Trưởng tầng, Bác sĩ; cảnh báo nút SOS, nút hỗ trợ giữ người đóng của FR-036 (gác lại). */
    static boolean mayClose(AlertRecord alert, CurrentUser user) {
        boolean closer = user.roles().stream().anyMatch(CLOSERS::contains);
        // SOS của người cao tuổi là Khẩn cấp: Bác sĩ đóng; lúc bấm không có Bác sĩ trực thì Điều dưỡng, Trưởng tầng
        // đóng để
        // cảnh báo không tồn đọng (đề xuất 2026-11-30)
        if (SosService.ALERT_TYPE.equals(alert.type())) {
            return user.roles().contains(Role.DOCTOR) || (alert.noOnDutyDoctor() && closer);
        }
        return PRESSED_TYPES.contains(alert.type()) || closer;
    }

    /**
     * Ghi kết quả theo dõi vào cảnh báo đang mở (FR-087, Q-443): Điều dưỡng, Nhân viên chăm sóc có người cao tuổi trong
     * phạm vi, Trưởng tầng, Bác sĩ; không đổi trạng thái, mức hay cấp leo thang.
     */
    @Transactional
    public void recordFollowUp(long alertId, String content, CurrentUser user) {
        if (content == null || content.isBlank()) throw new InvalidValueException("Thiếu nội dung theo dõi");
        if (content.length() > 2000) throw new InvalidValueException("Nội dung theo dõi tối đa 2000 ký tự");
        var alert = alerts.lock(alertId).orElseThrow(NotFoundException::new);
        if (user.roles().stream().noneMatch(FOLLOWERS::contains)) {
            throw new PermissionDeniedException("Chỉ nhân viên chăm sóc người cao tuổi ghi theo dõi cảnh báo");
        }
        var permission = permissions.hasPermission(user, VIEW, target(alert));
        if (!permission.allowed()) {
            if (permission.failedLayer().orElse(null) == FailedLayer.SCOPE) throw new NotFoundException();
            throw new PermissionDeniedException("Không có quyền xem cảnh báo");
        }
        if (!OPEN.contains(alert.status())) throw blocked("FR-087", "Chỉ ghi theo dõi khi cảnh báo đang mở");
        var now = time.now();
        followUps.add(alertId, content.strip(), user.accountId(), now);
        history.add(alertId, "FOLLOW_UP", Map.of("by", user.accountId()), now);
        write(FOLLOW_UP_RECORDED, alert, Map.of("followUp", content.strip()), null);
    }

    /**
     * Gắn người cao tuổi vào cảnh báo nút bấm chưa gắn ai khi còn đang mở (một lần): người tới nơi nhận ra cụ thì ghi ngay
     * để gọi 115 có tên, dị ứng. Tầng của nút thành tầng báo thêm, người đã tiếp nhận ở tầng đó vẫn xử lý được.
     */
    @Transactional
    public void attachResident(long alertId, Long residentId, CurrentUser user) {
        if (residentId == null) throw new InvalidValueException("Chưa chọn người cao tuổi");
        var alert = alerts.lock(alertId).orElseThrow(NotFoundException::new);
        if (user.roles().stream().noneMatch(FOLLOWERS::contains)) {
            throw new PermissionDeniedException("Chỉ nhân viên chăm sóc người cao tuổi gắn người vào cảnh báo");
        }
        var permission = permissions.hasPermission(user, VIEW, target(alert));
        if (!permission.allowed()) {
            if (permission.failedLayer().orElse(null) == FailedLayer.SCOPE) throw new NotFoundException();
            throw new PermissionDeniedException("Không có quyền xem cảnh báo");
        }
        if (!OPEN.contains(alert.status())
                || alert.residentId() != null
                || !EmergencyAssistService.ALERT_TYPE.equals(alert.type())) {
            throw blocked("FR-029", "Chỉ gắn người cao tuổi vào cảnh báo nút bấm đang mở và chưa gắn ai");
        }
        events.publishEvent(new AlertResidentAttaching(alertId, residentId));
        try {
            alerts.attachResident(alertId, residentId);
        } catch (org.springframework.dao.DuplicateKeyException sameOpenAlert) {
            // Khóa cảnh báo mở (người + nguồn): người này đã có cảnh báo cùng nút đang mở, không gắn thêm được
            throw blocked(
                    "FR-029",
                    "Người này đang có một cảnh báo khác của cùng nút bấm chưa đóng. Xử lý hoặc đóng cảnh báo đó trước, rồi gắn lại.");
        }
        if (alert.floorAreaId() != null) alerts.setExtraFloor(alertId, alert.floorAreaId());
        write(RESIDENT_ATTACHED, alert, Map.of("residentId", residentId), null);
    }

    private void requireCriticalOutcome(long alertId) {
        if (none(CriticalCareStore.RECONFIRMATION_TYPE, alertId)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "WISH_NOT_RECONFIRMED", "Chưa có kết quả xác nhận lại nguyện vọng");
        }
        if (none(CriticalCareStore.CHOICE_TYPE, alertId)) {
            throw new BusinessException(HttpStatus.CONFLICT, "CHOICE_NOT_RECORDED", "Chưa ghi lựa chọn thực hiện");
        }
    }

    private boolean none(String kind, long alertId) {
        return records.map(api -> api.list(SharedKind.of(kind, Map.class), new EntityRef(ENTITY, alertId))
                        .isEmpty())
                .orElse(true);
    }

    /**
     * Giao người phụ trách: Quản lý viện khi là người phụ trách, cảnh báo Đã tiếp nhận; người được giao là Điều dưỡng,
     * Trưởng tầng hoặc Bác sĩ có quyền xử lý cảnh báo với người cao tuổi đó; ghi chú bắt buộc (bảng FR-029).
     * {@code staffId} là mã nhân viên theo api-007.
     */
    @Transactional
    public void assign(long alertId, long staffId, String note, CurrentUser user) {
        if (note == null || note.isBlank()) throw new InvalidValueException("Giao người phụ trách phải có ghi chú");
        var alert = alerts.lock(alertId).orElseThrow(NotFoundException::new);
        if (!user.roles().contains(Role.NURSING_HOME_MANAGER)
                || !Objects.equals(alert.assigneeId(), user.accountId())) {
            throw new PermissionDeniedException("Chỉ Quản lý viện đang là người phụ trách được giao cảnh báo");
        }
        requireStatus(alert, AlertStatus.RECEIVED);
        var assignee =
                accounts.byStaff(staffId).orElseThrow(() -> blocked("FR-029", "Nhân viên được giao chưa có tài khoản"));
        boolean eligible = approvers.approvers(HANDLING, target(alert)).contains(assignee.accountId())
                && accounts.hasRole(assignee.accountId(), Role.NURSING_STAFF, Role.FLOOR_MANAGER, Role.DOCTOR);
        if (!eligible) {
            throw blocked(
                    "FR-029",
                    "Người được giao phải là Điều dưỡng, Trưởng tầng hoặc Bác sĩ có quyền với người cao tuổi");
        }
        var now = time.now();
        alerts.reassign(alertId, assignee.accountId(), alert.version());
        history.add(alertId, "ASSIGNED", Map.of("by", user.accountId(), "to", assignee.accountId(), "note", note), now);
        write(ASSIGNED, alert, Map.of("assignee", assignee.accountId()), null);
        events.publishEvent(new AssigneeChanged(
                ENTITY,
                alertId,
                assignee.accountId(),
                ENTITY + ":" + alertId + ":ASSIGNED:" + assignee.accountId() + ":" + now.toEpochMilli(),
                now,
                AlertNotices.assigned(alert, staffId, now)));
    }

    /** Đối tượng của cảnh báo cho lớp phạm vi của {@code @RequiresPermission} (lệnh {@code @BusinessCommand}). */
    public Target target(long alertId) {
        return target(alerts.findById(alertId).orElseThrow(NotFoundException::new));
    }

    /**
     * Người bấm nút hỗ trợ có quyền xử lý ghi kết quả bằng một lệnh (đề xuất 2026-11-23): cảnh báo Mới, Leo thang, Đã
     * tiếp nhận mà chưa ai khác tiếp nhận. Không áp cho người khác hay cảnh báo loại khác.
     */
    public static boolean senderShortcut(AlertRecord alert, CurrentUser user) {
        long me = user.accountId();
        return EmergencyAssistService.ALERT_TYPE.equals(alert.type())
                && Long.valueOf(me).equals(alert.requesterId())
                && Set.of(AlertStatus.NEW, AlertStatus.ESCALATED, AlertStatus.RECEIVED)
                        .contains(alert.status())
                && (alert.receiverId() == null || alert.receiverId() == me);
    }

    /**
     * Đường tắt của người bấm ({@link #senderShortcut}): cùng lệnh ghi lần lượt Tiếp nhận, Bắt đầu xử lý với người thực
     * hiện là người bấm, như lệnh Kích hoạt khẩn cấp từ cảnh báo. Không thuộc đường tắt thì không ghi gì.
     *
     * @return phiên bản kế tiếp của cảnh báo
     */
    int startAsSender(AlertRecord alert, CurrentUser user, Instant now, int version) {
        if (!senderShortcut(alert, user)) return version;
        return receiveAndStart(alert, user, now, version, "bySender");
    }

    private int receiveAndStart(AlertRecord alert, CurrentUser user, Instant now, int version, String mark) {
        if (alert.status() != AlertStatus.RECEIVED) {
            alerts.receive(alert.id(), user.accountId(), now, alert.level(), version++);
            history.add(alert.id(), "RECEIVED", Map.of("by", user.accountId()), now);
            write(RECEIVED, alert, Map.of("status", AlertStatus.RECEIVED.name(), mark, true), null);
        }
        alerts.startHandling(alert.id(), user.accountId(), version++);
        history.add(alert.id(), "HANDLING_STARTED", Map.of("by", user.accountId()), now);
        return version;
    }

    /**
     * Như {@link #lockForHandler}, nhưng người của tầng báo thêm (SOS) đã là người tiếp nhận của cảnh báo cũng được ghi Đã
     * tới nơi, bắt đầu xử lý và đóng: họ là người đang có mặt. Đổi mức, chuyển sự cố vẫn chỉ nhóm tầng giường, bác sĩ, quản lý.
     */
    private AlertRecord lockForReceiver(long alertId, CurrentUser user) {
        var alert = alerts.lock(alertId).orElseThrow(NotFoundException::new);
        if (!user.roles().contains(Role.NURSING_HOME_MANAGER)
                && Long.valueOf(user.accountId()).equals(alert.receiverId())
                && AlertExtraFloorAccess.canHandle(alerts, permissions, alertId, alert.residentId(), user)) {
            return alert;
        }
        return lockForHandler(alertId, user);
    }

    AlertRecord lockForHandler(long alertId, CurrentUser user) {
        var alert = alerts.lock(alertId).orElseThrow(NotFoundException::new);
        if (user.roles().contains(Role.NURSING_HOME_MANAGER)) {
            throw new PermissionDeniedException("Quản lý viện không xử lý cảnh báo (Q-71)");
        }
        var permission = permissions.hasPermission(user, HANDLING, target(alert));
        if (permission.allowed()) return alert;
        if (permission.failedLayer().orElse(null) == FailedLayer.SCOPE) throw new NotFoundException();
        throw new PermissionDeniedException("Không có quyền xử lý cảnh báo");
    }

    private static Target target(AlertRecord alert) {
        return new Target(ENTITY, Long.toString(alert.id()), alert.residentId(), alert.floorAreaId());
    }

    private static void requireStatus(AlertRecord alert, AlertStatus expected) {
        if (alert.status() != expected) throw blocked("FR-029", "Trạng thái cảnh báo không cho phép lệnh này");
    }

    private void write(AuditAction action, AlertRecord alert, Map<String, Object> after, Reason reason) {
        var before = new HashMap<String, Object>();
        before.put("status", alert.status().name());
        before.put("level", alert.level().name());
        if (alert.assigneeId() != null) before.put("assignee", alert.assigneeId());
        var entry = AuditLogEntry.builder()
                .action(action)
                .entity(ENTITY, alert.id())
                .resident(alert.residentId())
                .before(before)
                .after(after);
        if (reason != null) entry.reason(reason);
        audit.write(entry.build());
    }

    private static ConditionNotMetException blocked(String code, String message) {
        return new ConditionNotMetException(List.of(new UnmetCondition(code, message)));
    }
}
