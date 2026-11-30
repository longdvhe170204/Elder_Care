package com.eldercare.backend.care.internal.careplan.service;

import com.eldercare.backend.administration.account.api.*;
import com.eldercare.backend.administration.account.api.dto.*;
import com.eldercare.backend.administration.auditlog.api.*;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.parameter.api.*;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.care.api.dto.*;
import com.eldercare.backend.care.api.events.*;
import com.eldercare.backend.care.internal.careplan.domain.*;
import com.eldercare.backend.care.internal.careplan.persistence.CarePlanStore;
import com.eldercare.backend.care.internal.careplan.persistence.CareRiskStore;
import com.eldercare.backend.care.internal.catalog.domain.*;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.status.persistence.CareLockStore;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.data.*;
import com.eldercare.backend.common.error.*;
import com.eldercare.backend.common.notification.*;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.web.VersionEtag;
import com.eldercare.backend.resident.api.ResidentApi;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** FR-001–005: lệnh ghi khóa theo người, kiểm điều kiện, audit cùng transaction. */
@Service
public class CarePlanService {
    private final CarePlanStore store;
    private final CareLockStore locks;
    private final CareCatalogStore catalogs;
    private final ParameterApi parameters;
    private final ResidentApi residents;
    private final CurrentUser user;
    private final PermissionApi permissions;
    private final AuditLogApi audit;
    private final BusinessTime time;
    private final CareRiskStore risks;
    private final CarePlanActivation activation;
    private final CarePlanReviews reviews;

    public CarePlanService(
            CarePlanStore store,
            CareLockStore locks,
            CareCatalogStore catalogs,
            ParameterApi parameters,
            ResidentApi residents,
            CurrentUser user,
            PermissionApi permissions,
            AuditLogApi audit,
            BusinessTime time,
            CareRiskStore risks,
            CarePlanActivation activation,
            CarePlanReviews reviews) {
        this.reviews = reviews;
        this.store = store;
        this.locks = locks;
        this.catalogs = catalogs;
        this.parameters = parameters;
        this.residents = residents;
        this.user = user;
        this.permissions = permissions;
        this.audit = audit;
        this.time = time;
        this.risks = risks;
        this.activation = activation;
    }

    public Target target(long id) {
        var row = store.require(id);
        return residentTarget(row.residentId(), id);
    }

    public static Target residentTarget(long residentId, long id) {
        return new Target("M04.CARE_PLAN", Long.toString(id), residentId, null);
    }

    private CarePlan locked(long id) {
        var row = store.require(id);
        locks.lock(List.of(row.residentId()));
        return store.locked(id);
    }

    private void writable(long residentId) {
        residents.status(residentId);
        if (residents.isFinalStatus(residentId)) throw conflict("RESIDENT_FINAL_STATUS", "Hồ sơ đã ở trạng thái cuối");
    }

    @RequiresPermission(function = Function.CARE_PLAN, operation = Operation.CREATE)
    @BusinessCommand(requiresReason = false)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CarePlan create(Target target, long residentId) {
        locks.lock(List.of(residentId));
        writable(residentId);
        var revisions = store.list(residentId, true);
        if (revisions.stream()
                .anyMatch(p -> Set.of(CarePlanStatus.DRAFT, CarePlanStatus.PENDING_APPROVAL)
                        .contains(p.status()))) throw conflict("OPEN_REVISION_EXISTS", "Đã có phiên bản đang mở");
        // Q-447: bản sửa luôn chép bản mới nhất còn dùng, Chờ hiệu lực trước rồi tới Hiệu lực.
        var previous = revisions.stream()
                .filter(p -> p.status() == CarePlanStatus.PENDING_EFFECT)
                .findFirst()
                .or(() -> revisions.stream()
                        .filter(p -> p.status() == CarePlanStatus.EFFECTIVE)
                        .findFirst());
        var plan = store.create(
                residentId,
                revisions.stream().mapToInt(CarePlan::revision).max().orElse(0) + 1,
                previous.map(CarePlan::id).orElse(null),
                user.accountId(),
                time.now());
        if (previous.isPresent()) {
            store.saveItems(
                    plan.id(),
                    store.lockedItems(previous.get().id()).stream()
                            .map(item -> new CarePlanItem(
                                    0, plan.id(), item.lineage(), item.physicalTaskTypeId(), item.data()))
                            .toList());
            risks.copy(previous.get().id(), plan.id());
        } else store.saveItems(plan.id(), defaultItems(plan.id()));
        log("CREATED", null, plan, null);
        return plan;
    }

    @RequiresPermission(function = Function.CARE_PLAN, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void replaceItems(Target target, long id, String etag, List<CarePlanItem> requested) {
        var plan = locked(id);
        writable(plan.residentId());
        draft(plan);
        VersionEtag.requireMatch(etag, plan.version(), Map.of("id", id, "version", plan.version()));
        if (requested.stream()
                        .filter(item -> item.data().waterTargetMl() != null)
                        .count()
                > 1) throw new InvalidValueException("Mỗi phiên bản chỉ có một mục đặt mục tiêu lượng nước mỗi ngày");
        var existing = new HashMap<Long, CarePlanItem>();
        var oldItems = store.lockedItems(id);
        oldItems.forEach(item -> existing.put(item.id(), item));
        var seen = new HashSet<Long>();
        var items = new ArrayList<CarePlanItem>();
        for (var item : requested) {
            if (item.id() != 0 && (!existing.containsKey(item.id()) || !seen.add(item.id())))
                throw new InvalidValueException("Mục không thuộc bản Nháp hoặc bị lặp");
            var data = item.data();
            validate(data);
            var type = taskType(data.taskTypeId());
            var before = existing.get(item.id());
            if (item.sourceItemId() != null
                    && (before == null || !Objects.equals(item.sourceItemId(), before.sourceItemId())))
                throw new InvalidValueException("Không được tự chọn gốc sao chép");
            items.add(new CarePlanItem(item.id(), id, before == null ? null : before.sourceItemId(), type.id(), data));
        }
        store.saveItems(id, items);
        store.touch(id);
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("CARE_PLAN_ITEMS_REPLACED", false))
                .entity("M04.CARE_PLAN", id)
                .before(Map.of("status", plan.status(), "version", plan.version(), "items", oldItems))
                .after(Map.of("status", plan.status(), "version", plan.version() + 1, "items", store.lockedItems(id)))
                .build());
    }

    /**
     * Q-475: bản Nháp đầu tiên điền sẵn lịch sinh hoạt chung: mỗi mốc đang dùng có loại công việc thành một mục làm mỗi
     * ngày đúng giờ mốc; vai trò, kết quả, mức quan trọng, tính phí lấy theo loại công việc. Bác sĩ bỏ, sửa trước khi ban
     * hành.
     */
    private List<CarePlanItem> defaultItems(long planId) {
        var items = new ArrayList<CarePlanItem>();
        for (var routine : catalogs.list(
                com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineKinds.DAILY_ROUTINES)) {
            var version = routine.attributes().latest().orElse(null);
            if (version == null || !version.active() || version.taskTypeId() == null) continue;
            var type = catalogs.require(CareCatalogKinds.TASK_TYPES, version.taskTypeId());
            if (type.status() != CatalogStatus.ACTIVE
                    || "MEDICATION".equals(type.attributes().group())) continue;
            var attributes = type.attributes();
            items.add(new CarePlanItem(
                    0,
                    planId,
                    null,
                    type.id(),
                    new CarePlanItemData(
                            type.id(),
                            version.name(),
                            "TIMES_PER_DAY",
                            null,
                            1,
                            null,
                            List.of(version.time()),
                            List.of(),
                            null,
                            null,
                            attributes.defaultRole(),
                            ResultType.valueOf(attributes.resultType()),
                            Importance.valueOf(attributes.defaultImportance()),
                            attributes.billable(),
                            null)));
        }
        items.sort(Comparator.comparing(item -> item.data().times().getFirst()));
        return items;
    }

    private com.eldercare.backend.administration.shared.api.dto.CatalogItem<TaskTypeAttributes> taskType(long id) {
        var type = catalogs.require(CareCatalogKinds.TASK_TYPES, id);
        if (type.status() != CatalogStatus.ACTIVE
                || "MEDICATION".equals(type.attributes().group()))
            throw new InvalidValueException("Loại công việc phải hiệu lực và không thuộc nhóm uống thuốc");
        return type;
    }

    private void validate(CarePlanItemData item) {
        if (item.content() == null
                || item.content().isBlank()
                || item.content().length() > 1000
                || item.performerRole() == null
                || item.resultType() == null
                || item.importance() == null
                || item.frequencyType() == null
                || !Set.of("TIMES_PER_DAY", "EVERY_N_HOURS", "DAYS_OF_WEEK", "ONCE_PER_SHIFT")
                        .contains(item.frequencyType()))
            throw new InvalidValueException("Mục thiếu trường bắt buộc hoặc tần suất không hợp lệ");
        if (!CarePlanPerformers.allowed(item.performerRole()))
            throw new InvalidValueException("Vai trò thực hiện chỉ là Nhân viên chăm sóc hoặc Điều dưỡng (Q-449)");
        if ("EVERY_N_HOURS".equals(item.frequencyType())
                && (item.intervalHours() == null
                        || item.intervalHours() < 1
                        || item.intervalHours() > 23
                        || item.startsAt() == null))
            throw new InvalidValueException("Mỗi N giờ cần N từ 1 đến 23 và giờ bắt đầu");
        if ("TIMES_PER_DAY".equals(item.frequencyType()) && (item.timesPerDay() == null || item.timesPerDay() < 1))
            throw new InvalidValueException("Số lần trong ngày phải dương");
        if ("DAYS_OF_WEEK".equals(item.frequencyType()) && item.weekdays().isEmpty())
            throw new InvalidValueException("Cần chọn ngày trong tuần");
        if (item.weekdays().stream().anyMatch(day -> day < 1 || day > 7)
                || new HashSet<>(item.weekdays()).size() != item.weekdays().size()
                || new HashSet<>(item.times()).size() != item.times().size())
            throw new InvalidValueException("Ngày hoặc giờ bị lặp/không hợp lệ");
        if (item.windowBeforeMinutes() != null
                        && (item.windowBeforeMinutes() < 0 || item.windowBeforeMinutes() > Short.MAX_VALUE)
                || item.windowAfterMinutes() != null
                        && (item.windowAfterMinutes() < 0 || item.windowAfterMinutes() > Short.MAX_VALUE))
            throw new InvalidValueException("Khung phút không hợp lệ");
        var type = taskType(item.taskTypeId());
        if (item.waterTargetMl() != null
                && !"DRINKING_ASSISTANCE".equals(type.attributes().group()))
            throw new InvalidValueException("Mục tiêu ml chỉ dùng cho hỗ trợ uống nước");
    }

    private void draft(CarePlan plan) {
        if (plan.status() != CarePlanStatus.DRAFT) throw conflict("REVISION_LOCKED", "Chỉ sửa bản Nháp");
    }

    /**
     * Q-475: Bác sĩ Ban hành bản Nháp, không qua duyệt. Chưa có kế hoạch Hiệu lực thì hiệu lực ngay, đã có thì từ ngày
     * mai; bản Chờ hiệu lực cũ bị thay. Lý do thay đổi ghi từ các yêu cầu xem xét đang mở (Q-450).
     */
    @RequiresPermission(function = Function.CARE_PLAN, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void issue(Target target, long id) {
        var plan = locked(id);
        writable(plan.residentId());
        CarePlanTransitions.next(plan.status(), "ISSUE");
        var items = store.lockedItems(id);
        if (items.isEmpty()) throw conflict("EMPTY_PLAN", "Kế hoạch cần ít nhất một mục công việc");
        var reason = reviewReason(plan.residentId());
        var frozen = new ArrayList<CarePlanItem>();
        for (var item : items) {
            validate(item.data());
            var type = taskType(item.data().taskTypeId()).attributes();
            Integer before = item.data().windowBeforeMinutes(),
                    after = item.data().windowAfterMinutes();
            if (before == null) before = type.windowBeforeMinutes();
            if (after == null) after = type.windowAfterMinutes();
            if (before == null || after == null) {
                int configured = Math.toIntExact(
                        parameters.read(ParameterCode.CFG_M04_02).asDuration().toMinutes());
                if (before == null) before = configured;
                if (after == null) after = configured;
            }
            frozen.add(new CarePlanItem(
                    item.id(),
                    id,
                    item.sourceItemId(),
                    item.physicalTaskTypeId(),
                    item.data().windows(before, after)));
        }
        store.saveItems(id, frozen);
        var revisions = store.list(plan.residentId(), true);
        boolean hasEffective = revisions.stream().anyMatch(p -> p.status() == CarePlanStatus.EFFECTIVE);
        for (var pending : revisions) {
            if (pending.status() != CarePlanStatus.PENDING_EFFECT || pending.id() == id) continue;
            store.supersede(pending.id());
            log("SUPERSEDED", pending, store.locked(pending.id()), null);
        }
        var today = time.today();
        var now = time.now();
        store.transition(
                plan,
                CarePlanTransitions.issuedStatus(hasEffective),
                CarePlanTransitions.effectiveFromOnIssue(hasEffective, today),
                reason == null ? null : reason.value(),
                user.accountId(),
                now,
                false,
                now,
                null);
        var after = store.locked(id);
        log("ISSUED", plan, after, reason);
        if (!hasEffective) activation.announce(after, Optional.empty(), today, now);
    }

    @RequiresPermission(function = Function.CARE_PLAN, operation = Operation.VIEW)
    // Q-449: lý do kiểm trong lệnh (người lập tự bỏ bản Nháp của mình thì không cần), không để aspect chặn trước
    @BusinessCommand(requiresReason = false)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancel(Target target, long id, Reason reason) {
        var plan = locked(id);
        if (plan.createdBy() != user.accountId()
                && !permissions
                        .hasPermission(user, new PermissionKey(Function.CARE_PLAN, Operation.UPDATE), target)
                        .allowed()) throw new PermissionDeniedException("Chỉ người lập hoặc Bác sĩ được hủy");
        // Q-449: người lập tự bỏ bản Nháp của mình không cần lý do; nhật ký vẫn ghi người và thời điểm
        boolean ownDraft = plan.createdBy() == user.accountId() && plan.status() == CarePlanStatus.DRAFT;
        changeLocked(plan, "CANCEL", reason, !ownDraft);
    }

    private void changeLocked(CarePlan plan, String command, Reason reason, boolean reasonRequired) {
        if (reasonRequired && reason == null) throw new ReasonRequiredException();
        writable(plan.residentId());
        var next = CarePlanTransitions.next(plan.status(), command);
        store.transition(
                plan,
                next,
                plan.effectiveFrom(),
                plan.changeReason(),
                null,
                null,
                false,
                plan.submittedAt(),
                "CANCELLED");
        log(command, plan, store.locked(plan.id()), reason);
    }

    private void log(String action, CarePlan before, CarePlan after, Reason reason) {
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("CARE_PLAN_" + action, reason != null))
                .entity("M04.CARE_PLAN", after.id())
                .before(before == null ? Map.of() : Map.of("status", before.status(), "version", before.version()))
                .after(Map.of(
                        "status", after.status(), "version", after.version(), "selfApproved", after.selfApproved()))
                .reason(reason)
                .build());
    }

    /** Q-450: lý do sửa ghi từ các yêu cầu xem xét đang mở; không có thì để trống. */
    private Reason reviewReason(long residentId) {
        var open = reviews.open(residentId);
        if (open.isEmpty()) return null;
        var parts = open.stream()
                .map(r -> REVIEW_SOURCES.getOrDefault(r.source(), "Yêu cầu xem xét") + " ngày "
                        + LocalDate.ofInstant(r.raisedAt(), BusinessTime.ZONE).format(DAY))
                .distinct()
                .toList();
        String text = "Theo " + String.join("; ", parts);
        return Reason.of(text.length() <= Reason.MAX_LENGTH ? text : text.substring(0, Reason.MAX_LENGTH));
    }

    private static final java.time.format.DateTimeFormatter DAY =
            java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Map<String, String> REVIEW_SOURCES = Map.of(
            "M01.INITIAL_ASSESSMENT", "đánh giá đầu vào",
            "M01.ASSESSMENT", "Bác sĩ đánh giá lại",
            "M02.ADDENDUM", "phụ lục đổi mức chăm sóc",
            "M05.INCIDENT", "sự cố ngã",
            "M05.PALLIATIVE_CARE_CHOICE", "lựa chọn chăm sóc giảm nhẹ");

    private BusinessException conflict(String code, String message) {
        return new BusinessException(HttpStatus.CONFLICT, code, message);
    }
}
