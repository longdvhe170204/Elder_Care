package com.eldercare.backend.incident.internal.incident.service;

import static com.eldercare.backend.incident.internal.incident.domain.IncidentActions.CLOSED;
import static com.eldercare.backend.incident.internal.incident.domain.IncidentActions.JOINED;
import static com.eldercare.backend.incident.internal.incident.domain.IncidentActions.MOVED_TO_MONITORING;
import static com.eldercare.backend.incident.internal.incident.domain.IncidentActions.REOPENED;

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
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.events.InfectionSuspicionChanged;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.incident.internal.alert.service.IncidentCatalogService;
import com.eldercare.backend.incident.internal.governance.domain.ResidentItemClosed;
import com.eldercare.backend.incident.internal.incident.domain.IncidentState;
import com.eldercare.backend.incident.internal.incident.persistence.IncidentProgressionStore;
import com.eldercare.backend.incident.internal.incident.persistence.IncidentStore;
import com.eldercare.backend.incident.internal.infection.persistence.ContainmentStore;
import com.eldercare.backend.incident.internal.infection.service.ContactListService;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Các lệnh xử lý sự cố theo bảng FR-045: chuyển theo dõi, mở lại, đóng (BR-M05-09, FR-066), tham gia xử lý sự cố
 * Khẩn cấp (FR-041). Quản lý viện ghi nhận được nhưng mọi lệnh xử lý trả 403 (research S-11, Q-71).
 */
@Service
public class IncidentHandlingService {
    private static final String ENTITY = "M05.INCIDENT";
    private static final String SUSPECTED_INFECTION = "SUSPECTED_INFECTION";
    private static final Set<String> OPEN = Set.of("NEW", "IN_PROGRESS", "MONITORING");
    private static final Set<String> INFECTION_OUTCOMES = Set.of("CONFIRMED_INFECTION", "RULED_OUT", "UNDETERMINED");
    private static final Set<Role> HANDLER_ROLES = Set.of(Role.NURSING_STAFF, Role.FLOOR_MANAGER, Role.DOCTOR);

    private final IncidentStore incidents;
    private final IncidentProgressionStore progressions;
    private final IncidentCatalogService catalog;
    private final ContainmentStore containments;
    private final ContactListService contactLists;
    private final PermissionApi permissions;
    private final AuditLogApi audit;
    private final org.springframework.context.ApplicationEventPublisher events;
    private final BusinessTime time;
    private final IncidentCloseRule closeRule;
    private final java.util.Optional<com.eldercare.backend.resident.api.ResidentApi> residents;

    public IncidentHandlingService(
            IncidentStore incidents,
            IncidentProgressionStore progressions,
            IncidentCatalogService catalog,
            ContainmentStore containments,
            ContactListService contactLists,
            PermissionApi permissions,
            AuditLogApi audit,
            org.springframework.context.ApplicationEventPublisher events,
            BusinessTime time,
            IncidentCloseRule closeRule,
            java.util.Optional<com.eldercare.backend.resident.api.ResidentApi> residents) {
        this.incidents = incidents;
        this.progressions = progressions;
        this.catalog = catalog;
        this.containments = containments;
        this.contactLists = contactLists;
        this.permissions = permissions;
        this.audit = audit;
        this.events = events;
        this.time = time;
        this.closeRule = closeRule;
        this.residents = residents;
    }

    /** Đang xử lý → Đang theo dõi; cần ít nhất một diễn biến (đề xuất 2026-12-01, trước đây cần cả đánh giá và xử lý). */
    @Transactional
    public void moveToMonitoring(long incidentId, CurrentUser user) {
        var incident = lockForHandling(incidentId, user, HANDLER_ROLES);
        requireStatus(incident, "IN_PROGRESS");
        if (progressions.typeIds(incidentId).isEmpty()) {
            throw blocked("Cần ghi ít nhất một diễn biến trước khi chuyển sang theo dõi");
        }
        incidents.changeStatus(incidentId, "IN_PROGRESS", "MONITORING", incident.version());
        audit(MOVED_TO_MONITORING, incident, "MONITORING", null);
        publishFamilyProgress(incident, incidentId, false, user.accountId());
        // Cụ còn ở viện: báo Bác sĩ trực để bác sĩ quyết định lập kế hoạch theo dõi. Cụ đã đi bệnh viện thì không báo
        boolean atHospital = incident.residentId() != null
                && residents
                        .map(api -> api.status(incident.residentId())
                                == com.eldercare.backend.resident.api.dto.ResidentStatus.HOSPITALIZED)
                        .orElse(false);
        if (incident.residentId() != null && !atHospital) {
            var now = time.now();
            events.publishEvent(new com.eldercare.backend.incident.api.events.IncidentNotificationCreated(
                    incidentId,
                    incident.level().name(),
                    ENTITY + ":" + incidentId + ":MONITORING",
                    now,
                    IncidentNotices.movedToMonitoring(
                            incidentId, incident.residentId(), incident.floorAreaId(), user.accountId(), now)));
        }
    }

    /** Đối tượng của sự cố cho lớp phạm vi của {@code @RequiresPermission} (lệnh {@code @BusinessCommand}). */
    public Target target(long incidentId) {
        var incident = incidents.view(incidentId).orElseThrow(NotFoundException::new);
        return new Target(ENTITY, Long.toString(incidentId), incident.residentId(), incident.floorAreaId());
    }

    /** Đang theo dõi → Đang xử lý, bắt buộc lý do. */
    @BusinessCommand
    @RequiresPermission(function = Function.INCIDENT_EMERGENCY, operation = Operation.UPDATE)
    @Transactional
    public void reopen(Target target, long incidentId, Reason reason, CurrentUser user) {
        var incident = lockForHandling(incidentId, user, HANDLER_ROLES);
        requireStatus(incident, "MONITORING");
        incidents.changeStatus(incidentId, "MONITORING", "IN_PROGRESS", incident.version());
        audit(REOPENED, incident, "IN_PROGRESS", reason);
    }

    /** Đang xử lý, Đang theo dõi → Đã đóng (BR-M05-09; sự cố lây nhiễm theo FR-066). */
    @Transactional
    public void close(long incidentId, String resolution, String infectionOutcome, CurrentUser user) {
        var incident = incidents.lock(incidentId).orElseThrow(NotFoundException::new);
        // Nhẹ, Trung bình: Điều dưỡng, Trưởng tầng, Bác sĩ; Khẩn cấp: Bác sĩ (không có Bác sĩ trực thì như các mức kia)
        var closers = closeRule.closers(incident.level());
        requireHandler(incident, user, closers);
        if (resolution == null || resolution.isBlank()) throw new InvalidValueException("Thiếu kết quả xử lý");
        if (resolution.length() > IncidentRecordService.MAX_TEXT) {
            throw new InvalidValueException("Kết quả xử lý tối đa " + IncidentRecordService.MAX_TEXT + " ký tự");
        }
        requireStatus(incident, "IN_PROGRESS", "MONITORING");
        boolean infection = SUSPECTED_INFECTION.equals(incidents.currentTypeCode(incidentId));
        String outcome = null;
        if (infection) {
            if (infectionOutcome == null || !INFECTION_OUTCOMES.contains(infectionOutcome)) {
                throw new InvalidValueException(
                        "Sự cố lây nhiễm phải chọn kết quả: xác nhận nhiễm, loại trừ, không xác định");
            }
            if (containments.activeOnlyFor(incidentId)) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "ISOLATION_ONLY_FOR_THIS_INCIDENT",
                        "Còn vùng khoanh chỉ gắn với sự cố này: gỡ vùng hoặc gắn với sự cố lây nhiễm khác trước");
            }
            outcome = infectionOutcome;
        }
        var now = time.now();
        incidents.close(incidentId, resolution, outcome, user.accountId(), now, incident.version());
        audit(CLOSED, incident, "CLOSED", null);
        if (!infection) publishFamilyProgress(incident, incidentId, true, user.accountId());
        if (infection) contactLists.endForIncident(incidentId);
        if (infection && incident.residentId() != null) {
            events.publishEvent(new InfectionSuspicionChanged(incident.residentId(), incidentId, false, now));
        }
        if (incident.residentId() != null) events.publishEvent(new ResidentItemClosed(incident.residentId()));
    }

    /** Tham gia xử lý sự cố Khẩn cấp đang mở; không tạo sự cố mới (FR-041, FR-048b). */
    @Transactional
    public void join(long incidentId, CurrentUser user) {
        if (user.roles().contains(Role.NURSING_HOME_MANAGER)) {
            throw new PermissionDeniedException("Quản lý viện không tham gia xử lý sự cố");
        }
        var incident = incidents.lock(incidentId).orElseThrow(NotFoundException::new);
        var permission = permissions.hasPermission(
                user, new PermissionKey(Function.INCIDENT_EMERGENCY, Operation.CREATE), target(incident));
        if (!permission.allowed()) throw new PermissionDeniedException("Không có quyền tham gia xử lý sự cố");
        if (incident.level() != IncidentLevel.CRITICAL || !OPEN.contains(incident.status())) {
            throw blocked("Chỉ tham gia được sự cố Khẩn cấp đang mở");
        }
        progressions.join(incidentId, user.accountId(), time.now(), incident.floorAreaId());
        audit(JOINED, incident, incident.status(), null);
    }

    /** Báo người liên hệ chính khi sự cố chuyển theo dõi hoặc đã đóng; sự cố lây nhiễm không báo (chỉ hiện "có sự cố"). */
    private void publishFamilyProgress(IncidentState incident, long incidentId, boolean closed, long actorId) {
        if (incident.residentId() == null) return;
        if (!closed && SUSPECTED_INFECTION.equals(incidents.currentTypeCode(incidentId))) return;
        var now = time.now();
        var requests = IncidentNotices.familyProgress(
                incidentId, incident.residentId(), incident.floorAreaId(), incident.level(), closed, actorId, now);
        if (requests.isEmpty()) return;
        events.publishEvent(new com.eldercare.backend.incident.api.events.IncidentNotificationCreated(
                incidentId,
                incident.level().name(),
                ENTITY + ":" + incidentId + (closed ? ":CLOSED_FAMILY" : ":MONITORING_FAMILY"),
                now,
                requests));
    }

    private IncidentState lockForHandling(long incidentId, CurrentUser user, Set<Role> roles) {
        var incident = incidents.lock(incidentId).orElseThrow(NotFoundException::new);
        requireHandler(incident, user, roles);
        return incident;
    }

    private void requireHandler(IncidentState incident, CurrentUser user, Set<Role> roles) {
        if (roles.stream().noneMatch(user.roles()::contains)) {
            throw new PermissionDeniedException("Vai trò không được thực hiện lệnh này với sự cố");
        }
        var permission = permissions.hasPermission(
                user, new PermissionKey(Function.INCIDENT_EMERGENCY, Operation.UPDATE), target(incident));
        if (permission.allowed()) return;
        if (permission.failedLayer().orElse(null) == FailedLayer.SCOPE) throw new NotFoundException();
        throw new PermissionDeniedException("Không có quyền xử lý sự cố");
    }

    /**
     * Gắn một cảnh báo cùng vụ vào sự cố đang mở của cùng người cao tuổi (FR-029, FR-041): không tạo sự cố, không đổi trạng
     * thái, mức của sự cố; người gắn được ghi vào danh sách người xử lý như "Tham gia xử lý". Cảnh báo Khẩn cấp chỉ gắn
     * được vào sự cố Khẩn cấp, vì sự cố mức thấp hơn chưa chạy quy trình khẩn cấp (FR-047).
     */
    @Transactional
    public void linkAlert(long incidentId, Long alertResidentId, IncidentLevel alertLevel, CurrentUser user) {
        var incident = incidents.lock(incidentId).orElseThrow(NotFoundException::new);
        var permission = permissions.hasPermission(
                user, new PermissionKey(Function.INCIDENT_EMERGENCY, Operation.CREATE), target(incident));
        if (!permission.allowed()) throw new PermissionDeniedException("Không có quyền với sự cố này");
        if (!OPEN.contains(incident.status())) throw blocked("Chỉ gắn cảnh báo vào sự cố đang mở");
        if (incident.residentId() == null
                || (alertResidentId != null && !alertResidentId.equals(incident.residentId()))) {
            throw blocked("Cảnh báo và sự cố không cùng người cao tuổi");
        }
        if (alertLevel == IncidentLevel.CRITICAL && incident.level() != IncidentLevel.CRITICAL) {
            throw blocked("Cảnh báo Khẩn cấp chỉ gắn vào sự cố Khẩn cấp; nâng mức sự cố hoặc tạo sự cố riêng");
        }
        if (!incidents.assignee(incidentId).filter(id -> id == user.accountId()).isPresent()) {
            progressions.join(incidentId, user.accountId(), time.now(), incident.floorAreaId());
        }
    }

    /**
     * Người đã bấm "Tôi đến giúp" ở cảnh báo thành người tham gia xử lý của sự cố mà cảnh báo chuyển thành hoặc gắn vào
     * (đề xuất 2026-11-23): kèm lệnh Chuyển sự cố của người xử lý, không bỏ người phụ trách, gọi lại không ghi thêm.
     */
    @Transactional
    public void addHelpers(long incidentId, Collection<Long> accountIds) {
        if (accountIds.isEmpty()) return;
        var incident = incidents.lock(incidentId).orElseThrow(NotFoundException::new);
        Long assignee = incidents.assignee(incidentId).orElse(null);
        var now = time.now();
        accountIds.stream()
                .filter(id -> !id.equals(assignee))
                .forEach(id -> progressions.join(incidentId, id, now, incident.floorAreaId()));
    }

    /** Người cao tuổi của sự cố (null với sự cố cơ sở vật chất). */
    @Transactional(readOnly = true)
    public Long residentOf(long incidentId) {
        return incidents.view(incidentId).orElseThrow(NotFoundException::new).residentId();
    }

    private static Target target(IncidentState incident) {
        return new Target(ENTITY, Long.toString(incident.id()), incident.residentId(), incident.floorAreaId());
    }

    private static void requireStatus(IncidentState incident, String... allowed) {
        if (!List.of(allowed).contains(incident.status())) {
            throw blocked("Trạng thái sự cố không cho phép lệnh này");
        }
    }

    private void audit(AuditAction action, IncidentState incident, String status, Reason reason) {
        var after = new HashMap<String, Object>();
        after.put("status", status);
        var entry = AuditLogEntry.builder()
                .action(action)
                .entity(ENTITY, incident.id())
                .resident(incident.residentId())
                .before(Map.of("status", incident.status()))
                .after(after);
        if (reason != null) entry.reason(reason);
        audit.write(entry.build());
    }

    private static ConditionNotMetException blocked(String message) {
        return new ConditionNotMetException(List.of(new UnmetCondition("FR-045", message)));
    }
}
