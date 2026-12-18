package com.eldercare.backend.care.internal.task.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.care.api.dto.CarePlanItemView;
import com.eldercare.backend.care.api.dto.Importance;
import com.eldercare.backend.care.api.dto.TaskStatus;
import com.eldercare.backend.care.api.spi.ShiftStaffPort;
import com.eldercare.backend.care.api.spi.TaskSourcePort.SourceType;
import com.eldercare.backend.care.internal.catalog.domain.CareCatalogKinds;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.dailyschedule.service.DailyRoutineTaskSource;
import com.eldercare.backend.care.internal.task.domain.CareShiftSources;
import com.eldercare.backend.care.internal.task.domain.CareTask;
import com.eldercare.backend.care.internal.task.domain.CareTaskDraft;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.data.CatalogStatus;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Q-475 (sửa Q-453, FR-054): Trưởng tầng lập công việc mỗi tuần một lần (thứ Hai → Chủ nhật). "Chép từ kế hoạch" tạo việc
 * Nháp cho mỗi mốc của mục kế hoạch Hiệu lực và mỗi bữa của người cao tuổi (việc "Hỗ trợ ăn") trong các ca đã công bố của
 * tầng; "Công bố công việc tuần" chuyển Nháp sang Chưa đến hạn. Chỉ chạy khi Trưởng tầng bấm. Mốc đã có công việc (trùng căn
 * cứ) hoặc không đạt kiểm tra của FR-017 thì bỏ qua và đếm. Liều thuốc không sinh công việc.
 */
@Service
public class CareWeekPlanning {
    private final CareTaskService commands;
    private final CareTaskQueries queries;
    private final CareTaskValidator validator;
    private final CareTaskStore tasks;
    private final CurrentUser user;
    private final AuditLogApi audit;
    private final BusinessTime time;
    private final CareCatalogStore catalogs;
    private final DailyRoutineTaskSource routines;

    public CareWeekPlanning(
            CareTaskService commands,
            CareTaskQueries queries,
            CareTaskValidator validator,
            CareTaskStore tasks,
            CurrentUser user,
            AuditLogApi audit,
            BusinessTime time,
            CareCatalogStore catalogs,
            DailyRoutineTaskSource routines) {
        this.catalogs = catalogs;
        this.routines = routines;
        this.commands = commands;
        this.queries = queries;
        this.validator = validator;
        this.tasks = tasks;
        this.user = user;
        this.audit = audit;
        this.time = time;
    }

    /** Kết quả lệnh chép: số việc tạo, số mốc bỏ qua, số ca đã duyệt. */
    public record CopyResult(int created, int skipped, int shifts) {}

    public static Target floorTarget(long floorAreaId) {
        return new Target("M04.TASK", "0", null, floorAreaId);
    }

    /** Tuần bắt đầu từ thứ Hai; ngày khác thứ Hai thì không hợp lệ. */
    public static LocalDate monday(LocalDate weekStart) {
        if (weekStart.getDayOfWeek() != DayOfWeek.MONDAY)
            throw new com.eldercare.backend.common.error.InvalidValueException("Tuần phải bắt đầu từ thứ Hai");
        return weekStart;
    }

    private static Instant start(LocalDate monday) {
        return monday.atStartOfDay(BusinessTime.ZONE).toInstant();
    }

    private static Instant end(LocalDate monday) {
        return start(monday.plusWeeks(1));
    }

    private void floorManager() {
        if (!user.roles().contains(Role.FLOOR_MANAGER))
            throw new PermissionDeniedException("Chỉ Trưởng tầng được lập công việc tuần");
    }

    /** Loại công việc "Hỗ trợ ăn" dùng cho việc theo bữa: loại hiệu lực đầu tiên của nhóm hỗ trợ ăn. */
    private Optional<
                    com.eldercare.backend.administration.shared.api.dto.CatalogItem<
                            com.eldercare.backend.care.internal.catalog.domain.TaskTypeAttributes>>
            eatingType() {
        return catalogs.list(CareCatalogKinds.TASK_TYPES).stream()
                .filter(t -> t.status() == CatalogStatus.ACTIVE
                        && "EATING_ASSISTANCE".equals(t.attributes().group()))
                .min(Comparator.comparingLong(t -> t.id()));
    }

    @RequiresPermission(function = Function.SHIFT_TASK_PLANNING, operation = Operation.CREATE)
    @BusinessCommand(requiresReason = false)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CopyResult copyFromPlans(Target target, long floorAreaId, LocalDate weekStart) {
        floorManager();
        var monday = monday(weekStart);
        Instant from = start(monday), to = end(monday), now = time.now();
        var eating = eatingType();
        var lookups = validator.lookups();
        var shifts = commands.staff().publishedShifts(floorAreaId, from, to).stream()
                // Ca đã kết thúc không còn mốc nào để chép
                .filter(s -> s.endsAt().isAfter(now))
                .sorted(Comparator.comparing(ShiftStaffPort.ShiftView::startsAt))
                .toList();
        int created = 0, skipped = 0;
        for (var shift : shifts) {
            var counts = copyShift(shift, from, to, now, eating, true, lookups);
            created += counts[0];
            skipped += counts[1];
        }
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("CARE_TASK_WEEK_COPIED", false))
                .entity("M04.FLOOR", floorAreaId)
                .after(Map.of("week", monday.toString(), "created", created, "skipped", skipped))
                .build());
        return new CopyResult(created, skipped, shifts.size());
    }

    /**
     * Q-478: Trưởng tầng bấm "Gửi" ở màn Phân công chăm sóc trong ca: lập việc đã công bố cho mọi mốc của mục kế hoạch
     * Hiệu lực và mỗi bữa (việc "Hỗ trợ ăn") của người cao tuổi trong ca, giao theo vai trò cho người phụ trách đã phân
     * trong ca. Mốc đã qua, đã có công việc hoặc không đạt kiểm tra FR-017 thì bỏ qua; gửi lại chỉ lập mốc còn thiếu.
     */
    @RequiresPermission(function = Function.SHIFT_TASK_PLANNING, operation = Operation.CREATE)
    @BusinessCommand(requiresReason = false)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CopyResult planShift(Target target, long shiftId) {
        floorManager();
        var shift = commands.shift(shiftId);
        if (!shift.published()) throw new BusinessException(HttpStatus.CONFLICT, "OUTSIDE_SHIFT", "Ca chưa công bố");
        var counts = copyShift(
                shift, shift.startsAt(), shift.endsAt(), time.now(), eatingType(), false, validator.lookups());
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("CARE_TASK_SHIFT_PLANNED", false))
                .entity("M04.FLOOR", shift.floorAreaId())
                .after(Map.of("shiftId", shiftId, "created", counts[0], "skipped", counts[1]))
                .build());
        return new CopyResult(counts[0], counts[1], 1);
    }

    /** Chép mốc kế hoạch và bữa trong [from, to) của một ca; asDraft: lưu Nháp, không thì lưu đã công bố. */
    private int[] copyShift(
            ShiftStaffPort.ShiftView shift,
            Instant from,
            Instant to,
            Instant now,
            Optional<
                            com.eldercare.backend.administration.shared.api.dto.CatalogItem<
                                    com.eldercare.backend.care.internal.catalog.domain.TaskTypeAttributes>>
                    eating,
            boolean asDraft,
            CareTaskValidator.Lookups lookups) {
        int created = 0, skipped = 0;
        CareShiftSources sources = queries.sources(commands.shiftTarget(shift.id()), shift.id());
        for (var resident : sources.residents()) {
            Map<Long, CarePlanItemView> items = new java.util.HashMap<>();
            resident.planItems().forEach(item -> items.put(item.id(), item));
            for (var occurrence : resident.planOccurrences()) {
                var item = items.get(occurrence.itemId());
                // Chỉ chép mốc từ bây giờ trở đi: mốc đã qua mà công bố thì thành Quá hạn ngay
                if (item == null
                        || occurrence.plannedAt().isBefore(from)
                        || !occurrence.plannedAt().isBefore(to)
                        || occurrence.plannedAt().isBefore(now)) continue;
                var performer = performer(resident.assignments(), item.performerRole());
                var draft = new CareTaskDraft(
                        resident.residentId(),
                        null,
                        null,
                        item.taskTypeId(),
                        SourceType.CARE_PLAN_ITEM,
                        item.id(),
                        null,
                        occurrence.plannedAt(),
                        item.windowBeforeMinutes(),
                        item.windowAfterMinutes(),
                        item.importance(),
                        performer.orElse(null),
                        performer.isEmpty());
                if (insert(draft, shift, now, asDraft, lookups)) created++;
                else skipped++;
            }
            // Q-475 (chủ dự án 2026-12-01): người chưa có kế hoạch Hiệu lực thì mốc sinh hoạt có loại công việc (Tắm,
            // xoa
            // bóp…) thành việc mặc định của người đó; đã có kế hoạch thì theo kế hoạch (Bác sĩ đã giữ, bỏ mục mặc
            // định).
            if (resident.planItems().isEmpty())
                for (var source : resident.otherSources()) {
                    if (source.type() != SourceType.DAILY_ROUTINE
                            || source.at().isBefore(from)
                            || !source.at().isBefore(to)
                            || source.at().isBefore(now)) continue;
                    var typeId = routines.taskType(source.id(), source.at());
                    if (typeId.isEmpty()) continue;
                    var type = lookups.taskType(typeId.get());
                    var performer =
                            performer(resident.assignments(), type.attributes().defaultRole());
                    var draft = new CareTaskDraft(
                            resident.residentId(),
                            null,
                            null,
                            type.id(),
                            SourceType.DAILY_ROUTINE,
                            source.id(),
                            source.description(),
                            source.at(),
                            null,
                            null,
                            Importance.valueOf(type.attributes().defaultImportance()),
                            performer.orElse(null),
                            performer.isEmpty());
                    if (insert(draft, shift, now, asDraft, lookups)) created++;
                    else skipped++;
                }
            // Q-508: việc của phụ phí chăm sóc trong hợp đồng (sonde, thay băng, oxy…) lập theo giờ làm của loại công
            // việc, cả khi người cao tuổi đã có kế hoạch; giao theo vai trò mặc định của loại (thường là Điều dưỡng).
            for (var source : resident.otherSources()) {
                if (source.type() != SourceType.CARE_SUPPLEMENT
                        || source.at().isBefore(from)
                        || !source.at().isBefore(to)
                        || source.at().isBefore(now)) continue;
                var type = lookups.taskType(source.id());
                var performer =
                        performer(resident.assignments(), type.attributes().defaultRole());
                var draft = new CareTaskDraft(
                        resident.residentId(),
                        null,
                        null,
                        type.id(),
                        SourceType.CARE_SUPPLEMENT,
                        source.id(),
                        null,
                        source.at(),
                        null,
                        null,
                        Importance.valueOf(type.attributes().defaultImportance()),
                        performer.orElse(null),
                        performer.isEmpty());
                if (insert(draft, shift, now, asDraft, lookups)) created++;
                else skipped++;
            }
            // Bữa của người cao tuổi thành việc "Hỗ trợ ăn" (Q-475); mục kế hoạch đã có việc hỗ trợ ăn trong ca
            // (vd. mốc sinh hoạt "Ăn sáng") thì không lập thêm để một bữa không có hai việc.
            if (eating.isEmpty() || hasEatingItemInShift(resident, items, lookups)) continue;
            var type = eating.get();
            for (var source : resident.otherSources()) {
                if (source.type() != SourceType.MEAL
                        || source.at().isBefore(from)
                        || !source.at().isBefore(to)
                        || source.at().isBefore(now)) continue;
                var performer =
                        performer(resident.assignments(), type.attributes().defaultRole());
                var draft = new CareTaskDraft(
                        resident.residentId(),
                        null,
                        null,
                        type.id(),
                        SourceType.MEAL,
                        source.id(),
                        null,
                        source.at(),
                        null,
                        null,
                        Importance.valueOf(type.attributes().defaultImportance()),
                        performer.orElse(null),
                        performer.isEmpty());
                if (insert(draft, shift, now, asDraft, lookups)) created++;
                else skipped++;
            }
        }
        return new int[] {created, skipped};
    }

    /**
     * Lưu việc (Nháp, hoặc đã công bố kèm lịch sử CREATED) khi đạt kiểm tra FR-017 và chưa có việc cùng căn cứ; trả false
     * khi bỏ qua.
     */
    private boolean insert(
            CareTaskDraft draft,
            ShiftStaffPort.ShiftView shift,
            Instant now,
            boolean asDraft,
            CareTaskValidator.Lookups lookups) {
        var result = validator.validate(draft, shift, now, user.accountId(), null, lookups);
        if (!result.codes().isEmpty()) return false;
        try {
            if (asDraft) tasks.insert(asDraft(result.task()));
            else commands.record(null, tasks.insert(result.task()), "CREATED", null, false);
            return true;
        } catch (DuplicateKeyException duplicate) {
            return false;
        }
    }

    private static boolean hasEatingItemInShift(
            CareShiftSources.ResidentSources resident,
            Map<Long, CarePlanItemView> items,
            CareTaskValidator.Lookups lookups) {
        return resident.planOccurrences().stream()
                .map(o -> items.get(o.itemId()))
                .filter(Objects::nonNull)
                .anyMatch(item -> lookups.taskTypes().stream()
                        .anyMatch(t -> t.id() == item.taskTypeId()
                                && "EATING_ASSISTANCE".equals(t.attributes().group())));
    }

    /**
     * Lập theo tuần (chủ dự án 2026-11-30): từ một mốc của mục kế hoạch đang lập ở ca {@code shiftId}, Trưởng tầng lập luôn
     * mục đó cho người cao tuổi ở mọi ca đã công bố của tầng trong tuần (thứ Hai → Chủ nhật) chứa ca, theo ngày, giờ của mục
     * kế hoạch, chỉ các mốc cùng giờ trong ngày với mốc [at] đang lập. Việc tạo ra đã công bố như lập theo ca. Người làm: [performerId] nếu được phân công người đó trong ca và đúng
     * vai trò, không thì người phụ trách khớp vai trò. Mốc đã qua, đã có công việc hoặc không đạt kiểm tra FR-017 thì bỏ qua.
     */
    @RequiresPermission(function = Function.SHIFT_TASK_PLANNING, operation = Operation.CREATE)
    @BusinessCommand(requiresReason = false)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CopyResult copyWeek(
            Target target, long shiftId, long residentId, long planItemId, Instant at, Long performerId) {
        floorManager();
        var origin = commands.shift(shiftId);
        if (!origin.published()) throw new BusinessException(HttpStatus.CONFLICT, "OUTSIDE_SHIFT", "Ca chưa công bố");
        var hour = at.atZone(BusinessTime.ZONE).toLocalTime();
        var monday = origin.startsAt()
                .atZone(BusinessTime.ZONE)
                .toLocalDate()
                .with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        Instant from = monday.atStartOfDay(BusinessTime.ZONE).toInstant(),
                to = monday.plusWeeks(1).atStartOfDay(BusinessTime.ZONE).toInstant(),
                now = time.now();
        var shifts = commands.staff().publishedShifts(origin.floorAreaId(), from, to).stream()
                .filter(s -> s.endsAt().isAfter(now))
                .sorted(Comparator.comparing(ShiftStaffPort.ShiftView::startsAt))
                .toList();
        int created = 0, skipped = 0;
        for (var shift : shifts) {
            CareShiftSources sources = queries.sources(commands.shiftTarget(shift.id()), shift.id());
            for (var resident : sources.residents()) {
                if (resident.residentId() != residentId) continue;
                var item = resident.planItems().stream()
                        .filter(i -> i.id() == planItemId)
                        .findFirst()
                        .orElse(null);
                if (item == null) continue;
                for (var occurrence : resident.planOccurrences()) {
                    if (occurrence.itemId() != planItemId
                            || !occurrence
                                    .plannedAt()
                                    .atZone(BusinessTime.ZONE)
                                    .toLocalTime()
                                    .equals(hour)
                            || occurrence.plannedAt().isBefore(from)
                            || !occurrence.plannedAt().isBefore(to)
                            || occurrence.plannedAt().isBefore(now)) continue;
                    var chosen = performerId != null
                                    && resident.assignments().stream()
                                            .anyMatch(a -> a.staffId() == performerId
                                                    && CareTaskValidator.roleMatches(item.performerRole(), a.role()))
                            ? Optional.of(performerId)
                            : performer(resident.assignments(), item.performerRole());
                    var draft = new CareTaskDraft(
                            residentId,
                            null,
                            null,
                            item.taskTypeId(),
                            SourceType.CARE_PLAN_ITEM,
                            item.id(),
                            null,
                            occurrence.plannedAt(),
                            item.windowBeforeMinutes(),
                            item.windowAfterMinutes(),
                            item.importance(),
                            chosen.orElse(null),
                            chosen.isEmpty());
                    var result = validator.validate(draft, shift, now, user.accountId(), null);
                    if (!result.codes().isEmpty()) {
                        skipped++;
                        continue;
                    }
                    try {
                        commands.record(null, tasks.insert(result.task()), "CREATED", null, false);
                        created++;
                    } catch (DuplicateKeyException duplicate) {
                        skipped++;
                    }
                }
            }
        }
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("CARE_TASK_WEEK_PLANNED", false))
                .entity("M04.FLOOR", origin.floorAreaId())
                .after(Map.of(
                        "week",
                        monday.toString(),
                        "residentId",
                        residentId,
                        "planItemId",
                        planItemId,
                        "time",
                        hour.toString(),
                        "created",
                        created,
                        "skipped",
                        skipped))
                .build());
        return new CopyResult(created, skipped, shifts.size());
    }

    /**
     * Q-475: tự giao theo vai trò của mục cho người phụ trách người cao tuổi trong ca có đúng vai trò đó (phụ trách chính
     * trước). Không có ai đúng vai trò thì là việc chung của tầng; Điều dưỡng vẫn ghi thay được việc của Nhân viên chăm sóc.
     */
    static Optional<Long> performer(List<ShiftStaffPort.CareAssignmentView> assignments, Role role) {
        return assignments.stream()
                .filter(a -> a.role() == role)
                .sorted(Comparator.comparing((ShiftStaffPort.CareAssignmentView a) -> !a.primary()))
                .map(ShiftStaffPort.CareAssignmentView::staffId)
                .findFirst();
    }

    private static CareTask asDraft(CareTask t) {
        return new CareTask(
                t.id(),
                t.residentId(),
                t.locationType(),
                t.locationId(),
                t.taskTypeId(),
                t.basisType(),
                t.basisId(),
                t.planId(),
                t.originalTaskId(),
                t.shiftId(),
                t.floorAreaId(),
                t.plannedAt(),
                t.windowFrom(),
                t.windowTo(),
                t.importance(),
                t.performerRole(),
                t.performerId(),
                TaskStatus.DRAFT,
                t.data(),
                t.createdBy(),
                t.createdAt(),
                t.version(),
                t.awaitingRemeasurement(),
                t.carryover());
    }

    @RequiresPermission(function = Function.SHIFT_TASK_PLANNING, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public List<CareTask> drafts(Target target, long floorAreaId, LocalDate weekStart) {
        var monday = monday(weekStart);
        return tasks.drafts(floorAreaId, start(monday), end(monday));
    }

    @RequiresPermission(function = Function.SHIFT_TASK_PLANNING, operation = Operation.CREATE)
    @BusinessCommand(requiresReason = false)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public int publish(Target target, long floorAreaId, LocalDate weekStart) {
        floorManager();
        var monday = monday(weekStart);
        int published = tasks.publishDrafts(floorAreaId, start(monday), end(monday));
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("CARE_TASK_WEEK_PUBLISHED", false))
                .entity("M04.FLOOR", floorAreaId)
                .after(Map.of("week", monday.toString(), "published", published))
                .build());
        return published;
    }

    @RequiresPermission(function = Function.SHIFT_TASK_PLANNING, operation = Operation.CREATE)
    @BusinessCommand(requiresReason = false)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void discard(Target target, long id) {
        floorManager();
        var task = tasks.get(id, true);
        if (task.status() != TaskStatus.DRAFT)
            throw new BusinessException(HttpStatus.CONFLICT, "NOT_DRAFT", "Chỉ bỏ được công việc Nháp");
        if (!Objects.equals(target.floorAreaId(), task.floorAreaId())) throw new NotFoundException();
        tasks.discardDraft(id);
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("CARE_TASK_DRAFT_DISCARDED", false))
                .entity("M04.TASK", id)
                .build());
    }
}
