package com.eldercare.backend.care.internal.dailyschedule.service;

import static com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineKinds.DAILY_ROUTINES;

import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.shared.api.dto.CatalogItem;
import com.eldercare.backend.care.internal.catalog.domain.CareCatalogKinds;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineAttributes;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineAttributes.Version;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.data.CatalogStatus;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.web.VersionEtag;
import com.eldercare.backend.resident.api.dto.CareLevel;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 005 FR-056 (Q-440): Quản lý viện lập, sửa, ngừng mốc sinh hoạt cố định của toàn viện; mọi thay đổi áp dụng từ ngày hôm
 * sau. Quyền theo dòng "Mốc sinh hoạt cố định" của Phụ lục 27: Quản lý viện cấu hình, nhân viên khác xem.
 */
@Service
public class DailyRoutineService {
    private final CareCatalogStore store;
    private final AuditLogApi audit;
    private final BusinessTime time;
    private final org.springframework.context.ApplicationEventPublisher events;

    public DailyRoutineService(
            CareCatalogStore store,
            AuditLogApi audit,
            BusinessTime time,
            org.springframework.context.ApplicationEventPublisher events) {
        this.store = store;
        this.audit = audit;
        this.time = time;
        this.events = events;
    }

    /** Chủ dự án 2026-12-08: ca đã gửi việc tự cập nhật theo mốc từ ngày áp dụng (DailyRoutineChanged). */
    private void changed(long id) {
        events.publishEvent(
                new com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineChanged(id, tomorrow()));
    }

    public record Routine(
            long id,
            String name,
            LocalTime time,
            boolean active,
            LocalDate effectiveFrom,
            int version,
            Long taskTypeId,
            List<CareLevel> careLevels) {}

    @RequiresPermission(function = Function.DAILY_ROUTINE, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public List<Routine> list() {
        return store.list(DAILY_ROUTINES).stream()
                .map(DailyRoutineService::view)
                .sorted(Comparator.comparing(Routine::time).thenComparing(Routine::name))
                .toList();
    }

    @RequiresPermission(function = Function.DAILY_ROUTINE, operation = Operation.CREATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public CatalogItem<DailyRoutineAttributes> create(
            String name, String at, Long taskTypeId, List<CareLevel> careLevels) {
        var version = new Version(
                tomorrow(),
                validName(name),
                validTime(at),
                true,
                validTaskType(taskTypeId),
                levels(taskTypeId, careLevels));
        var row = store.create(DAILY_ROUTINES, version.name(), new DailyRoutineAttributes(List.of(version)));
        log("CREATED", null, row);
        changed(row.id());
        return row;
    }

    @RequiresPermission(function = Function.DAILY_ROUTINE, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public CatalogItem<DailyRoutineAttributes> update(
            long id, String etag, String name, String at, Long taskTypeId, List<CareLevel> careLevels) {
        var before = matched(id, etag);
        // Mốc đã ngừng vẫn sửa được (đổi tên trước khi bật lại khi trùng tên mốc đang hiệu lực, BR-M15-06) và vẫn ngừng
        boolean active = before.status() == CatalogStatus.ACTIVE;
        var version = new Version(
                tomorrow(),
                validName(name),
                validTime(at),
                active,
                validTaskType(taskTypeId),
                levels(taskTypeId, careLevels));
        var row = store.update(
                DAILY_ROUTINES, before, version.name(), before.attributes().with(version));
        log("UPDATED", before, row);
        changed(row.id());
        return row;
    }

    @RequiresPermission(function = Function.DAILY_ROUTINE, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void deactivate(long id, String etag) {
        var before = matched(id, etag);
        requireActive(before);
        var last = before.attributes().latest().orElseThrow();
        var changed = store.update(
                DAILY_ROUTINES,
                before,
                before.name(),
                before.attributes()
                        .with(new Version(
                                tomorrow(), last.name(), last.time(), false, last.taskTypeId(), last.careLevels())));
        var row = store.deactivate(DAILY_ROUTINES, changed);
        log("DEACTIVATED", before, row);
        changed(row.id());
    }

    /**
     * BR-M15-06, Q-271: bật lại mốc đã ngừng, áp dụng từ ngày hôm sau như mọi thay đổi của mốc (FR-056); trùng tên mốc
     * đang hiệu lực thì 409 DUPLICATE_NAME; loại công việc của mốc đã ngừng thì phải sửa mốc sau khi bật lại.
     */
    @RequiresPermission(function = Function.DAILY_ROUTINE, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void reactivate(long id, String etag) {
        var before = matched(id, etag);
        if (before.status() != CatalogStatus.INACTIVE)
            throw new BusinessException(HttpStatus.CONFLICT, "CATALOG_ITEM_ACTIVE", "Mốc sinh hoạt đang hiệu lực");
        var last = before.attributes().latest().orElseThrow();
        // BR-M15-06: nêu rõ mốc đang hiệu lực trùng tên để người cấu hình biết đổi tên mốc nào
        list().stream()
                .filter(r -> r.active() && r.id() != id && r.name().equalsIgnoreCase(before.name()))
                .findFirst()
                .ifPresent(other -> {
                    throw new BusinessException(
                            HttpStatus.CONFLICT,
                            "DUPLICATE_NAME",
                            "Đã có mốc \"" + other.name() + "\" lúc " + other.time()
                                    + " đang hiệu lực. Đổi tên một trong hai mốc trước khi bật lại.");
                });
        var active = store.reactivate(DAILY_ROUTINES, before);
        var row = store.update(
                DAILY_ROUTINES,
                active,
                active.name(),
                active.attributes()
                        .with(new Version(
                                tomorrow(),
                                last.name(),
                                last.time(),
                                true,
                                validTaskType(last.taskTypeId()),
                                last.careLevels())));
        log("REACTIVATED", before, row);
        changed(row.id());
    }

    static Routine view(CatalogItem<DailyRoutineAttributes> row) {
        var last = row.attributes().latest().orElseThrow();
        return new Routine(
                row.id(),
                last.name(),
                last.time(),
                last.active(),
                last.from(),
                row.version(),
                last.taskTypeId(),
                last.careLevels());
    }

    private LocalDate tomorrow() {
        return time.today().plusDays(1);
    }

    private CatalogItem<DailyRoutineAttributes> matched(long id, String etag) {
        var row = store.require(DAILY_ROUTINES, id);
        VersionEtag.requireMatch(etag, row.version(), Map.of("id", id, "name", row.name(), "version", row.version()));
        return row;
    }

    private static void requireActive(CatalogItem<DailyRoutineAttributes> row) {
        if (row.attributes().latest().map(v -> !v.active()).orElse(true))
            throw new BusinessException(HttpStatus.CONFLICT, "CATALOG_ITEM_INACTIVE", "Mốc sinh hoạt đã ngừng");
    }

    /** Q-475: loại công việc của mốc phải hiệu lực và không thuộc nhóm uống thuốc (thuốc lấy từ đơn thuốc). */
    private Long validTaskType(Long taskTypeId) {
        if (taskTypeId == null) return null;
        var type = store.require(CareCatalogKinds.TASK_TYPES, taskTypeId);
        if (type.status() != CatalogStatus.ACTIVE
                || "MEDICATION".equals(type.attributes().group()))
            throw new InvalidValueException("Loại công việc phải hiệu lực và không thuộc nhóm uống thuốc");
        return taskTypeId;
    }

    /** Q-506: mức áp dụng chỉ có nghĩa với mốc có loại công việc; mốc chỉ hiện trên lịch chung áp dụng cho mọi người. */
    private static List<CareLevel> levels(Long taskTypeId, List<CareLevel> careLevels) {
        return taskTypeId == null ? null : careLevels;
    }

    static String validName(String name) {
        if (name == null || name.isBlank() || name.length() > 200)
            throw new InvalidValueException("Tên mốc sinh hoạt phải có từ 1 đến 200 ký tự");
        return name.strip();
    }

    static LocalTime validTime(String at) {
        try {
            if (at == null || !at.matches("[0-9]{2}:[0-9]{2}")) throw new DateTimeParseException("", "", 0);
            return LocalTime.parse(at);
        } catch (DateTimeParseException ex) {
            throw new InvalidValueException("Giờ mốc sinh hoạt phải dạng HH:mm");
        }
    }

    private void log(
            String action, CatalogItem<DailyRoutineAttributes> before, CatalogItem<DailyRoutineAttributes> after) {
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("DAILY_ROUTINE_" + action, false))
                .entity(DAILY_ROUTINES.code(), after.id())
                .before(before == null ? Map.of() : Map.of("attributes", before.attributes()))
                .after(Map.of(
                        "attributes",
                        after.attributes(),
                        "status",
                        after.status().name()))
                .build());
    }
}
