package com.eldercare.backend.care.internal.task.service;

import com.eldercare.backend.administration.account.api.*;
import com.eldercare.backend.administration.account.api.dto.*;
import com.eldercare.backend.administration.account.api.spi.BedAllocationApi;
import com.eldercare.backend.administration.auditlog.api.*;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.shared.api.StatusHistoryApi;
import com.eldercare.backend.administration.shared.api.dto.*;
import com.eldercare.backend.care.api.dto.*;
import com.eldercare.backend.care.api.spi.*;
import com.eldercare.backend.care.api.spi.TaskSourcePort.SourceType;
import com.eldercare.backend.care.internal.status.persistence.CareLockStore;
import com.eldercare.backend.care.internal.task.domain.*;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.common.*;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.error.*;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

/** T023: kiểm toàn bộ rồi ghi, khóa cư dân tăng dần; UNIQUE là chốt chống lệnh đồng thời. */
@Service
public class CareTaskService {
    public static final HistoryTrack<CareTaskHandling> HISTORY =
            new HistoryTrack<>("M04.TASK", "HANDLING", CareTaskHandling.class);
    private final CareTaskStore tasks;
    private final CareLockStore locks;
    private final CareTaskValidator validator;
    private final ObjectProvider<ShiftStaffPort> staffing;
    private final ObjectProvider<QualityCheckPort> quality;
    private final CurrentUser user;
    private final PermissionApi permissions;
    private final BusinessTime time;
    private final AuditLogApi audit;
    private final StatusHistoryApi history;
    private final CareTaskNotices notices;
    private final BedAllocationApi beds;

    public CareTaskService(
            CareTaskStore tasks,
            CareLockStore locks,
            CareTaskValidator validator,
            ObjectProvider<ShiftStaffPort> staffing,
            ObjectProvider<QualityCheckPort> quality,
            CurrentUser user,
            PermissionApi permissions,
            BusinessTime time,
            AuditLogApi audit,
            StatusHistoryApi history,
            CareTaskNotices notices,
            BedAllocationApi beds) {
        this.tasks = tasks;
        this.locks = locks;
        this.validator = validator;
        this.staffing = staffing;
        this.quality = quality;
        this.user = user;
        this.permissions = permissions;
        this.time = time;
        this.audit = audit;
        this.history = history;
        this.notices = notices;
        this.beds = beds;
    }

    public ShiftStaffPort staff() {
        var p = staffing.getIfAvailable();
        if (p == null)
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE, "CARE_SOURCE_UNAVAILABLE", "Chưa có nguồn ca/phân công chính thức");
        return p;
    }

    public ShiftStaffPort.ShiftView shift(long id) {
        return staff().shift(id).orElseThrow(NotFoundException::new);
    }

    public Target shiftTarget(long id) {
        var s = shift(id);
        return new Target("M04.SHIFT", Long.toString(id), null, s.floorAreaId());
    }

    public static Target target(CareTask t) {
        return new Target("M04.TASK", Long.toString(t.id()), t.residentId(), t.floorAreaId());
    }

    public Target target(long id) {
        return target(tasks.get(id, false));
    }

    private void permission(Function function, Operation op, Target target) {
        if (!permissions
                .hasPermission(user, new PermissionKey(function, op), target)
                .allowed()) throw new PermissionDeniedException("Không có quyền với đối tượng này");
    }

    /** Q-444 (chủ dự án 2026-11-23): chỉ Trưởng tầng lập công việc của ca, kể cả lập trước; Người phụ trách ca thì không. */
    private void floorManager(ShiftStaffPort.ShiftView shift) {
        if (!shift.published()) throw new BusinessException(HttpStatus.CONFLICT, "OUTSIDE_SHIFT", "Ca chưa công bố");
        if (!user.roles().contains(Role.FLOOR_MANAGER))
            throw new PermissionDeniedException("Chỉ Trưởng tầng được lập công việc của ca");
    }

    @RequiresPermission(function = Function.SHIFT_TASK_PLANNING, operation = Operation.CREATE)
    @BusinessCommand(requiresReason = false)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<CareTask> plan(Target target, long shiftId, List<CareTaskDraft> rows) {
        var s = shift(shiftId);
        floorManager(s);
        return saveRows(rows, s, null, Function.SHIFT_TASK_PLANNING);
    }

    @RequiresPermission(function = Function.TASK_CHECKLIST, operation = Operation.CREATE)
    @BusinessCommand(requiresReason = false)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CareTask adHoc(Target target, CareTaskDraft row) {
        if (Collections.disjoint(user.roles(), Set.of(Role.FLOOR_MANAGER, Role.NURSING_STAFF)))
            throw new PermissionDeniedException("Chỉ Trưởng tầng hoặc Điều dưỡng tạo công việc phát sinh");
        // FR-025 (007 FR-045b): việc tiếp theo của sự cố là công việc phát sinh có căn cứ sự cố
        if (row.basisType() != SourceType.AD_HOC && row.basisType() != SourceType.INCIDENT_FOLLOW_UP)
            throw new InvalidValueException("Công việc phát sinh phải có căn cứ AD_HOC hoặc INCIDENT_FOLLOW_UP");
        var s = shiftAt(target.floorAreaId(), row.plannedAt());
        return saveRows(List.of(row), s, null, Function.TASK_CHECKLIST).getFirst();
    }

    /**
     * Bác sĩ giao việc tiếp theo cho sự cố (BR-M05, Q-463 sửa 2026-12-10): chỉ có căn cứ sự cố, quyền theo dòng
     * xử lý sự cố của Phụ lục 27 (Bác sĩ có ở phạm vi cơ sở); các kiểm tra còn lại (ca, người làm, phạm vi tầng) như
     * Điều dưỡng và Trưởng tầng.
     */
    @RequiresPermission(function = Function.INCIDENT_EMERGENCY, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CareTask doctorIncidentFollowUp(Target target, CareTaskDraft row) {
        if (!user.roles().contains(Role.DOCTOR))
            throw new PermissionDeniedException("Chỉ Bác sĩ dùng lệnh này; vai trò khác giao việc phát sinh như cũ");
        if (row.basisType() != SourceType.INCIDENT_FOLLOW_UP)
            throw new InvalidValueException("Bác sĩ chỉ giao việc có căn cứ là sự cố (INCIDENT_FOLLOW_UP)");
        var s = shiftAt(target.floorAreaId(), row.plannedAt());
        return saveRows(List.of(row), s, null, Function.INCIDENT_EMERGENCY).getFirst();
    }

    private ShiftStaffPort.ShiftView shiftAt(long floorAreaId, Instant at) {
        return staff().shiftContaining(floorAreaId, at)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.CONFLICT, "OUTSIDE_SHIFT", "Giờ này tầng chưa có ca làm việc. Chọn giờ khác."));
    }

    /**
     * Người có thể nhận việc tiếp theo của sự cố: được phân công chăm sóc cụ trong ca chứa giờ làm và đang có mặt trong ca
     * lúc đó. Giờ sang ca sau thì lấy người của ca sau; chưa có ai thì trả rỗng (giao việc chung).
     */
    @RequiresPermission(function = Function.INCIDENT_EMERGENCY, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public List<Long> followUpPerformers(Target target, long residentId, Instant plannedAt) {
        return staff().shiftContaining(target.floorAreaId(), plannedAt)
                .map(shift -> staff().assignments(residentId, shift.id()).stream()
                        .map(ShiftStaffPort.CareAssignmentView::staffId)
                        .filter(id -> staff().onShift(id, plannedAt))
                        .distinct()
                        .toList())
                .orElse(List.of());
    }

    /** Lời báo dễ hiểu khi lô chỉ có một dòng (việc phát sinh); nhiều dòng thì giữ lời chung. */
    private static String rowMessage(List<Map<String, Object>> errors, int rows) {
        if (rows != 1 || errors.size() != 1) return "Có dòng chưa đủ điều kiện, chưa lưu lô công việc";
        Object codes = errors.getFirst().get("codes");
        String first = codes instanceof List<?> list && !list.isEmpty() ? String.valueOf(list.getFirst()) : "";
        return switch (first) {
            case "INVALID_PERFORMER" ->
                "Người này chưa được phân công cho cụ trong ca đó. Chọn người khác hoặc để trống (việc chung).";
            case "MISSING_CERTIFICATE" -> "Người này chưa đủ chứng chỉ cho loại việc này. Chọn người khác.";
            case "OUTSIDE_SHIFT" -> "Giờ này nằm ngoài ca làm việc. Chọn giờ khác.";
            default -> "Chưa giao được việc: dữ liệu chưa đủ điều kiện. Kiểm tra lại giờ và người làm.";
        };
    }

    @RequiresPermission(function = Function.QUALITY_CHECK, operation = Operation.CREATE)
    @BusinessCommand(requiresReason = false)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CareTask rework(
            Target target, long originalId, long checkId, Instant plannedAt, Long performer, boolean shared) {
        var original = tasks.get(originalId, false);
        var provider = quality.getIfAvailable();
        var check = provider == null
                ? Optional.<QualityCheckPort.FailedCheckView>empty()
                : provider.failed(checkId, originalId);
        if (check.isEmpty())
            throw new BusinessException(
                    HttpStatus.CONFLICT, "INVALID_BASIS", "Không có kết quả kiểm tra Không đạt cho công việc này");
        var s = shift(check.get().shiftId());
        var row = new CareTaskDraft(
                original.residentId(),
                original.locationType(),
                original.locationId(),
                original.data().publicTaskTypeId(),
                SourceType.REWORK,
                checkId,
                original.data().content(),
                plannedAt,
                Math.toIntExact(Duration.between(original.windowFrom(), original.plannedAt())
                        .toMinutes()),
                Math.toIntExact(Duration.between(original.plannedAt(), original.windowTo())
                        .toMinutes()),
                original.importance(),
                performer,
                shared);
        return saveRows(List.of(row), s, originalId, Function.QUALITY_CHECK).getFirst();
    }

    private List<CareTask> saveRows(
            List<CareTaskDraft> rows, ShiftStaffPort.ShiftView s, Long originalId, Function function) {
        locks.lock(rows.stream()
                .map(CareTaskDraft::residentId)
                .filter(Objects::nonNull)
                .toList());
        // Đọc lại ca sau khóa người; không giả rằng hàm đọc nguồn đồng nghĩa khóa dữ liệu 008.
        s = shift(s.id());
        var errors = new ArrayList<Map<String, Object>>();
        var validated = new ArrayList<CareTask>();
        var seen = new HashSet<String>();
        Instant now = time.now();
        for (int i = 0; i < rows.size(); i++) {
            var row = rows.get(i);
            if (row.residentId() != null) {
                var allocation = beds.openAt(row.residentId(), row.plannedAt());
                boolean belongsToShift = allocation.isPresent()
                        ? allocation.get().floorAreaId() == s.floorAreaId()
                        : !staff().assignments(row.residentId(), s.id()).isEmpty();
                if (!belongsToShift)
                    throw new PermissionDeniedException("Người cao tuổi không thuộc phạm vi tầng/khu của ca");
            }
            permission(function, Operation.CREATE, new Target("M04.TASK", "0", row.residentId(), s.floorAreaId()));
            CareTaskValidation result;
            try {
                result = validator.validate(row, s, now, user.accountId(), originalId);
            } catch (NotFoundException missing) {
                errors.add(Map.of("row", i + 1, "codes", List.of("INVALID_BASIS")));
                continue;
            }
            var codes = new ArrayList<>(result.codes());
            var t = result.task();
            boolean special = t.basisType() == SourceType.SHIFT_START_CHECK || t.basisType() == SourceType.SUPERVISION;
            if (t.basisType() != SourceType.AD_HOC && t.basisType() != SourceType.REWORK) {
                String key = t.basisType() + ":"
                        + (special
                                ? t.shiftId() + ":" + t.performerId()
                                : t.basisId() + ":" + t.residentId() + ":" + t.plannedAt());
                if (!seen.add(key)) codes.add(special ? "SHIFT_CHECK_ALREADY_EXISTS" : "DUPLICATE_BASIS");
            }
            if (!codes.isEmpty()) errors.add(Map.of("row", i + 1, "codes", List.copyOf(new LinkedHashSet<>(codes))));
            validated.add(t);
        }
        if (!errors.isEmpty())
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "UNMET_CONDITIONS",
                    rowMessage(errors, rows.size()),
                    Map.of("rowErrors", errors));
        var result = new ArrayList<CareTask>();
        for (int i = 0; i < validated.size(); i++) {
            CareTask saved;
            try {
                saved = tasks.insert(validated.get(i));
            } catch (DuplicateKeyException e) {
                var type = validated.get(i).basisType();
                String code = type == SourceType.SHIFT_START_CHECK || type == SourceType.SUPERVISION
                        ? "SHIFT_CHECK_ALREADY_EXISTS"
                        : "DUPLICATE_BASIS";
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "DUPLICATE_BASIS",
                        "Lô trùng công việc với lệnh đồng thời",
                        Map.of("rowErrors", List.of(Map.of("row", i + 1, "codes", List.of(code)))));
            }
            record(null, saved, "CREATED", null, false);
            if (saved.status() == TaskStatus.OVERDUE) notices.overdue(saved, now);
            result.add(saved);
        }
        return List.copyOf(result);
    }

    @RequiresPermission(function = Function.SHIFT_TASK_PLANNING, operation = Operation.UPDATE)
    @BusinessCommand
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancel(Target target, long id, Reason reason) {
        if (!user.roles().contains(Role.FLOOR_MANAGER))
            throw new PermissionDeniedException("Chỉ Trưởng tầng được hủy công việc");
        var before = locked(id);
        if (before.status() == TaskStatus.NOT_YET_DUE && !time.now().isBefore(before.windowFrom()))
            throw new BusinessException(
                    HttpStatus.CONFLICT, "TASK_CLOSED", "Công việc đã tới đầu khung, không được hủy");
        var next = CareTaskTransitions.next(before.status(), "CANCEL", before.importance())
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.CONFLICT, "TASK_CLOSED", "Chỉ hủy công việc Chưa đến hạn"));
        var after = tasks.transition(before, next, time.now(), reason.value(), "MANUAL_CANCEL");
        record(before, after, "CANCELLED", reason, false);
    }

    public CareTask locked(long id) {
        var t = tasks.get(id, false);
        if (t.residentId() != null) locks.lock(List.of(t.residentId()));
        return tasks.get(id, true);
    }

    public void record(CareTask before, CareTask after, String command, Reason reason, boolean system) {
        record(before, after, command, reason, system, null);
    }

    public void record(
            CareTask before, CareTask after, String command, Reason reason, boolean system, Long handoverId) {
        history.add(
                HISTORY,
                after.id(),
                new HistoryEntry<>(
                        HistoryKind.POINT,
                        before == null ? null : before.status().name(),
                        after.status().name(),
                        null,
                        time.now(),
                        command,
                        system ? null : user.accountId(),
                        system,
                        reason,
                        handoverId == null ? after.basisType().name() : "M09.HANDOVER",
                        handoverId == null ? after.basisId() : handoverId,
                        new CareTaskHandling(
                                after.data().content(),
                                before == null ? null : before.performerId(),
                                after.performerId(),
                                handoverId),
                        after.floorAreaId(),
                        null));
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("CARE_TASK_" + command, reason != null))
                .entity("M04.TASK", after.id())
                .before(before == null ? Map.of() : Map.of("status", before.status()))
                .after(Map.of("status", after.status(), "content", after.data().content()))
                .reason(reason)
                // FR-045 (000): thay đổi do hệ thống (job phút, sự kiện) ghi căn cứ; thiếu thì nhật ký từ chối và
                // cả bước chuyển Đến hạn, Quá hạn bị hủy
                .basis(
                        system
                                ? new com.eldercare.backend.administration.auditlog.api.dto.Basis(
                                        "FR-026",
                                        null,
                                        after.id(),
                                        org.slf4j.MDC.get(
                                                com.eldercare.backend.common.scheduling.SchedulerRuns.MDC_KEY))
                                : null)
                .build());
    }
}
