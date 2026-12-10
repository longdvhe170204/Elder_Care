package com.eldercare.backend.staffing.internal.shift.service;

import com.eldercare.backend.administration.account.api.*;
import com.eldercare.backend.administration.account.api.dto.*;
import com.eldercare.backend.administration.auditlog.api.*;
import com.eldercare.backend.administration.auditlog.api.dto.*;
import com.eldercare.backend.administration.parameter.api.*;
import com.eldercare.backend.administration.parameter.api.dto.*;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.document.XlsxUpload;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ReasonRequiredException;
import com.eldercare.backend.common.notification.*;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.web.VersionEtag;
import com.eldercare.backend.staffing.api.events.ScheduleImported;
import com.eldercare.backend.staffing.api.events.ShiftChanged;
import com.eldercare.backend.staffing.internal.shift.domain.*;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import com.eldercare.backend.staffing.internal.staff.domain.StaffProfile;
import com.eldercare.backend.staffing.internal.staff.persistence.StaffStore;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.reader.CellType;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Import lịch ca bằng Excel: mỗi dòng một nhân viên, mỗi cột một ngày của tháng, ô ghi tên mẫu ca. Xem trước chạy đúng
 * các lệnh sửa ca trong một transaction rồi hoàn tác; xác nhận chạy lại cùng file và chỉ lưu khi không còn lỗi, có cảnh
 * báo thì cần xác nhận kèm lý do. Không lưu file gốc.
 *
 * <p>Q-513 (chủ dự án 2026-12-10): file là lịch đúng của tháng, import thay theo file: thêm người, ca mới, đổi người phụ
 * trách; người có trong lịch mà file bỏ đi thì gỡ khỏi ca, ca không còn trong file thì xóa (Nháp) hoặc hủy (đã công bố).
 * Nhận lịch Nháp và lịch đã công bố của tháng chưa bắt đầu; lịch đã công bố bắt lý do, mỗi nhân viên bị đổi ca nhận một
 * thông báo. Xuất Excel ({@link #export}) cho mọi lịch người quản lý lịch xem được.
 */
@Service
public class ShiftImportService {
    public static final String MIME = XlsxUpload.MIME;
    static final String SHEET = "LichCa";
    static final String STAFF_ID = "Mã NV";
    static final String NAME = "Họ tên";
    /** Một ô ghi nhiều ca cùng ngày (ca ngày nối ca đêm): Ca ngày; Ca đêm*. */
    static final String CELL_SEPARATOR = ";";

    private static final String[] WEEKDAYS = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
    private static final Pattern DAY = Pattern.compile("^(\\d{1,2})(\\D.*)?$");
    private static final Set<String> RATIO_WARNINGS = Set.of("BELOW_STAFFING_THRESHOLD", "STAFFING_RATIO_UNAVAILABLE");
    private static final Reason PREVIEW_REASON = new Reason("Xem trước import lịch ca");
    private static final DateTimeFormatter AT = DateTimeFormatter.ofPattern("HH:mm dd/MM");

    public record Error(int rowNumber, String column, String reason) {}

    public record Warning(String code, String description, LocalDate date, Long staffId) {}

    public record Preview(
            String fileName,
            int rowCount,
            int assignmentCount,
            int newShiftCount,
            int updatedShiftCount,
            int removedStaffCount,
            int removedShiftCount,
            boolean reasonRequired,
            List<Error> errors,
            List<Warning> warnings,
            boolean canConfirm) {}

    public record Result(
            int assignmentCount,
            int newShiftCount,
            int updatedShiftCount,
            int removedStaffCount,
            int removedShiftCount,
            List<Long> shiftIds) {}

    /** Số ca thêm, sửa, số người gỡ, số ca bỏ; nhân viên bị đổi ca (để báo khi lịch đã công bố). */
    private static final class Tally {
        int added;
        int removedStaff;
        int removedShifts;
        final Set<Long> updated = new LinkedHashSet<>();
        final Map<Long, Set<Long>> affected = new LinkedHashMap<>();

        void touch(long shiftId, Collection<Long> staffIds) {
            affected.computeIfAbsent(shiftId, k -> new TreeSet<>()).addAll(staffIds);
        }
    }

    /** Xác nhận không lưu: còn lỗi, hoặc có cảnh báo mà chưa xác nhận kèm lý do. */
    public static final class Rejected extends RuntimeException {
        private final transient Preview preview;

        Rejected(Preview preview) {
            super("File còn lỗi hoặc cảnh báo chưa xác nhận");
            this.preview = preview;
        }

        public Preview preview() {
            return preview;
        }
    }

    private record Cell(
            int rowNumber,
            String column,
            long staffId,
            LocalDate date,
            ShiftTemplate template,
            boolean lead,
            boolean doctor) {
        String key() {
            return date + "/" + template.id();
        }
    }

    private record Parsed(int rowCount, List<Cell> cells, List<Error> errors) {}

    private record Outcome(Preview preview, List<Long> shiftIds, boolean saved) {}

    private final ShiftScheduleService schedules;
    private final ShiftStore store;
    private final StaffStore staff;
    private final AccountApi accounts;
    private final ParameterApi parameters;
    private final AuditLogApi audit;
    private final PostPublicationService published;
    private final ObjectProvider<CurrentUser> users;
    private final BusinessTime time;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate tx;

    public ShiftImportService(
            ShiftScheduleService schedules,
            ShiftStore store,
            StaffStore staff,
            AccountApi accounts,
            ParameterApi parameters,
            AuditLogApi audit,
            PostPublicationService published,
            ObjectProvider<CurrentUser> users,
            BusinessTime time,
            ApplicationEventPublisher events,
            PlatformTransactionManager transactions) {
        this.schedules = schedules;
        this.store = store;
        this.staff = staff;
        this.accounts = accounts;
        this.parameters = parameters;
        this.audit = audit;
        this.published = published;
        this.users = users;
        this.time = time;
        this.events = events;
        tx = new TransactionTemplate(transactions);
    }

    /** File mẫu của lịch nhận import: nhân viên đủ điều kiện xếp ca và nhân viên đã có trong lịch, ô điền sẵn ca đang có. */
    @RequiresPermission(function = Function.SHIFT_SCHEDULE, operation = Operation.UPDATE)
    public byte[] template(long scheduleId, Target target) {
        return workbook(schedules.requireImport(scheduleId));
    }

    /** Q-513: xuất Excel lịch tháng để xem, cùng dạng file import (lịch nào xem được cũng xuất được). */
    @RequiresPermission(function = Function.SHIFT_SCHEDULE, operation = Operation.VIEW)
    public byte[] export(long scheduleId, Target target) {
        return workbook(schedules.requireExport(scheduleId));
    }

    private byte[] workbook(ShiftSchedule schedule) {
        long scheduleId = schedule.id();
        var shifts = store.scheduleShifts(scheduleId).stream()
                .filter(s -> !"CANCELLED".equals(s.status()))
                .toList();
        var members = store.scheduleMembers(scheduleId);
        var names = new HashMap<Long, String>();
        store.templates().forEach(t -> names.put(t.id(), t.name()));
        // ô sẵn có: nhân viên → ngày → tên mẫu ca kèm dấu phụ trách, bác sĩ trực
        var filled = new HashMap<Long, Map<Integer, String>>();
        boolean facility = "FACILITY".equals(schedule.scopeType());
        for (var shift : shifts)
            for (var m : members.getOrDefault(shift.id(), List.of())) {
                if (!current(m)) continue;
                String text = names.getOrDefault(shift.shiftTemplateId(), "")
                        + (Objects.equals(shift.leadStaffId(), m.staffId()) ? "*" : "")
                        // # chỉ hợp lệ ở lịch toàn viện: file xuất phải nhập lại được (dữ liệu cũ có thể sai luật)
                        + (m.onDutyDoctor() && facility ? "#" : "");
                filled.computeIfAbsent(m.staffId(), k -> new HashMap<>())
                        // hai ca cùng ngày (ca ngày nối ca đêm) ghi chung một ô, ngăn bằng ;
                        .merge(day(shift.startsAt()), text, (a, b) -> a + CELL_SEPARATOR + " " + b);
            }
        var people = staff.all().stream()
                .filter(p -> filled.containsKey(p.id()) || eligible(p))
                .sorted(Comparator.comparing(StaffProfile::fullName, Comparator.nullsLast(String::compareTo)))
                .toList();
        int days = schedule.month().lengthOfMonth();
        var out = new ByteArrayOutputStream();
        try {
            var workbook = new Workbook(out, "ElderCare", "1.0");
            var sheet = workbook.newWorksheet(SHEET);
            sheet.value(0, 0, STAFF_ID);
            sheet.value(0, 1, NAME);
            sheet.width(0, 10);
            sheet.width(1, 28);
            for (int d = 1; d <= days; d++) {
                sheet.value(0, d + 1, dayHeader(schedule.month().atDay(d)));
                sheet.width(d + 1, 12);
            }
            sheet.range(0, 0, 0, days + 1).style().bold().set();
            for (int r = 0; r < people.size(); r++) {
                var p = people.get(r);
                sheet.value(r + 1, 0, p.id());
                sheet.value(r + 1, 1, p.fullName());
                var own = filled.getOrDefault(p.id(), Map.of());
                for (var e : own.entrySet()) sheet.value(r + 1, e.getKey() + 1, e.getValue());
            }
            sheet.freezePane(2, 1);
            var list = workbook.newWorksheet("MauCa");
            list.value(0, 0, "Tên mẫu ca");
            list.value(0, 1, "Bắt đầu");
            list.value(0, 2, "Kết thúc");
            list.range(0, 0, 0, 2).style().bold().set();
            list.width(0, 30);
            int row = 1;
            for (var t : usable(schedule)) {
                list.value(row, 0, t.name());
                list.value(row, 1, t.startTime().toString());
                list.value(row, 2, t.endTime().toString());
                row++;
            }
            var help = workbook.newWorksheet("HuongDan");
            String[] lines = {
                "Mỗi dòng là một nhân viên, mỗi cột là một ngày của tháng " + schedule.month() + ".",
                "Ô ghi tên mẫu ca (trang MauCa, không phân biệt hoa thường); ô trống là không xếp ca ngày đó.",
                "Thêm * sau tên mẫu ca để giao người phụ trách ca (ví dụ: Ca sáng*); mỗi ca một người phụ trách.",
                "Thêm # sau tên mẫu ca để ghi Bác sĩ trực (chỉ lịch toàn viện, nhân viên có vai trò Bác sĩ).",
                "Hai ca cùng ngày ghi chung một ô, ngăn bằng dấu chấm phẩy (ví dụ: Ca ngày; Ca đêm*).",
                "Cột Mã NV bắt buộc: giữ như file mẫu. Không đổi tên trang LichCa và dòng tiêu đề.",
                "Import thay theo file: file là lịch đúng của tháng. Ô trống, hoặc dòng nhân viên không có trong file, là"
                        + " gỡ người đó khỏi ca của ngày đó; ca không còn ai trong file thì bị xóa (lịch Nháp) hoặc hủy"
                        + " (lịch đã công bố).",
                "Lịch đã công bố chỉ import được khi tháng chưa bắt đầu, phải ghi lý do; nhân viên bị đổi ca nhận thông báo.",
                "Xem trước để kiểm tra; hệ thống kiểm lại toàn bộ file khi xác nhận, còn lỗi thì không lưu ca nào."
            };
            for (int i = 0; i < lines.length; i++) help.value(i, 0, lines[i]);
            workbook.finish();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    @RequiresPermission(function = Function.SHIFT_SCHEDULE, operation = Operation.UPDATE)
    public Preview preview(long scheduleId, String name, String mime, byte[] file, Target target) {
        return run(scheduleId, name, mime, file, false, false, null).preview();
    }

    @RequiresPermission(function = Function.SHIFT_SCHEDULE, operation = Operation.UPDATE)
    public Result confirm(
            long scheduleId,
            String name,
            String mime,
            byte[] file,
            boolean confirmWarnings,
            Reason reason,
            Target target) {
        var outcome = run(scheduleId, name, mime, file, true, confirmWarnings, reason);
        var p = outcome.preview();
        return new Result(
                p.assignmentCount(),
                p.newShiftCount(),
                p.updatedShiftCount(),
                p.removedStaffCount(),
                p.removedShiftCount(),
                outcome.shiftIds());
    }

    private Outcome run(
            long scheduleId,
            String name,
            String mime,
            byte[] file,
            boolean commit,
            boolean confirmWarnings,
            Reason reason) {
        var outcome = tx.execute(status -> {
            // kiểm quyền trên lịch trước khi đọc file: người không sửa được lịch không nhận lỗi về file
            var schedule = schedules.requireImport(scheduleId);
            boolean live = !"DRAFT".equals(schedule.status());
            if (commit && live && reason == null) throw new ReasonRequiredException();
            XlsxUpload.requireSafe(name, mime, file);
            var parsed = parse(file, schedule);
            var existing = existing(schedule.id());
            var errors = new ArrayList<>(parsed.errors());
            errors.addAll(overlaps(parsed.cells(), existing, schedule.id()));
            var warnings = new LinkedHashSet<Warning>();
            var tally = new Tally();
            if (errors.isEmpty()) {
                if (live)
                    applyPublished(
                            schedule,
                            parsed.cells(),
                            existing,
                            reason == null ? PREVIEW_REASON : reason,
                            errors,
                            warnings,
                            tally);
                else applyDraft(schedule, parsed.cells(), existing, errors, warnings, tally);
            }
            errors.sort(Comparator.comparingInt(Error::rowNumber));
            var ids = new ArrayList<>(tally.updated);
            var preview = new Preview(
                    name,
                    parsed.rowCount(),
                    parsed.cells().size(),
                    tally.added,
                    tally.updated.size() - tally.added,
                    tally.removedStaff,
                    tally.removedShifts,
                    live,
                    List.copyOf(errors),
                    List.copyOf(warnings),
                    errors.isEmpty() && (!parsed.cells().isEmpty() || !existing.isEmpty()));
            boolean save =
                    commit && preview.canConfirm() && (warnings.isEmpty() || (confirmWarnings && reason != null));
            if (!save) {
                status.setRollbackOnly();
                return new Outcome(preview, List.of(), false);
            }
            audit.write(AuditLogEntry.builder()
                    .action(new AuditAction("SHIFT_SCHEDULE_IMPORTED", false))
                    .entity("M09.SCHEDULE", schedule.id())
                    .after(Map.of(
                            "fileName",
                            name,
                            "scheduleStatus",
                            schedule.status(),
                            "assignmentCount",
                            preview.assignmentCount(),
                            "newShiftCount",
                            preview.newShiftCount(),
                            "updatedShiftCount",
                            preview.updatedShiftCount(),
                            "removedStaffCount",
                            preview.removedStaffCount(),
                            "removedShiftCount",
                            preview.removedShiftCount(),
                            "shiftIds",
                            List.copyOf(ids)))
                    .reason(live || !warnings.isEmpty() ? reason : null)
                    .build());
            if (live) announce(schedule, tally);
            return new Outcome(preview, List.copyOf(ids), true);
        });
        if (commit && !outcome.saved()) throw new Rejected(outcome.preview());
        return outcome;
    }

    /** Ô của file theo ca (ngày, mẫu ca), theo thứ tự giờ bắt đầu. */
    private static LinkedHashMap<String, List<Cell>> groups(List<Cell> cells) {
        var groups = new LinkedHashMap<String, List<Cell>>();
        cells.stream()
                .sorted(Comparator.comparing(Cell::date)
                        .thenComparing(c -> c.template().startTime())
                        .thenComparingLong(c -> c.template().id())
                        .thenComparingInt(Cell::rowNumber))
                .forEach(c ->
                        groups.computeIfAbsent(c.key(), k -> new ArrayList<>()).add(c));
        return groups;
    }

    private static Long leadOf(List<Cell> group) {
        return group.stream().filter(Cell::lead).map(Cell::staffId).findFirst().orElse(null);
    }

    private static String dayColumn(WorkShift shift) {
        return dayHeader(LocalDate.ofInstant(shift.startsAt(), BusinessTime.ZONE));
    }

    private static boolean current(ShiftMember m) {
        return m.leftAt() == null && m.withdrawnAt() == null;
    }

    private void warn(List<PublicationWarning> found, LocalDate date, Set<Warning> warnings) {
        for (var w : found) {
            if (RATIO_WARNINGS.contains(w.code())) continue;
            warnings.add(new Warning(
                    w.code(),
                    w.description(),
                    date,
                    w.details().get("staffId") instanceof Number n ? n.longValue() : null));
        }
    }

    /**
     * Lịch Nháp: lượt một bớt người không còn trong file (ca không còn trong file thì xóa), lượt hai thêm người, ca mới,
     * đặt người phụ trách; bớt trước để người chuyển ca trong cùng lịch không vướng chồng giờ với ca cũ.
     */
    private void applyDraft(
            ShiftSchedule schedule,
            List<Cell> cells,
            Map<String, WorkShift> existing,
            List<Error> errors,
            Set<Warning> warnings,
            Tally tally) {
        var groups = groups(cells);
        var target = schedules.targetOfSchedule(schedule.id());
        for (var entry : existing.entrySet()) {
            var shift = entry.getValue();
            var group = groups.get(entry.getKey());
            var keep = group == null
                    ? Set.<Long>of()
                    : group.stream().map(Cell::staffId).collect(java.util.stream.Collectors.toSet());
            var members = store.members(shift.id());
            var remaining =
                    members.stream().filter(m -> keep.contains(m.staffId())).toList();
            if (remaining.size() == members.size() && group != null) continue;
            tally.removedStaff += members.size() - remaining.size();
            try {
                var now = store.shift(shift.id(), false);
                if (group == null) {
                    schedules.deleteShift(shift.id(), VersionEtag.of(now.version()), target);
                    tally.removedShifts++;
                    continue;
                }
                Long lead = remaining.stream().anyMatch(m -> Objects.equals(m.staffId(), now.leadStaffId()))
                        ? now.leadStaffId()
                        : null;
                schedules.editShift(
                        shift.id(),
                        VersionEtag.of(now.version()),
                        new ShiftInput(
                                now.shiftTemplateId(),
                                LocalDate.ofInstant(now.startsAt(), BusinessTime.ZONE),
                                now.startsAt(),
                                now.endsAt(),
                                remaining.stream()
                                        .map(m -> new ShiftInput.Member(m.staffId(), m.onDutyDoctor()))
                                        .toList(),
                                lead,
                                true,
                                PREVIEW_REASON),
                        target);
                tally.updated.add(shift.id());
            } catch (BusinessException ex) {
                errors.add(new Error(0, dayColumn(shift), ex.getMessage()));
            }
        }
        for (var group : groups.values()) {
            var first = group.getFirst();
            var shift = existing.get(first.key());
            var members = new LinkedHashMap<Long, Boolean>();
            group.forEach(c -> members.put(c.staffId(), c.doctor()));
            Long lead = leadOf(group);
            try {
                ShiftScheduleService.Mutation mutation;
                if (shift == null) {
                    var now = store.schedule(schedule.id(), false);
                    mutation = schedules.addShift(
                            schedule.id(),
                            VersionEtag.of(now.version()),
                            new ShiftInput(
                                    first.template().id(),
                                    first.date(),
                                    null,
                                    null,
                                    staffList(members),
                                    lead,
                                    true,
                                    PREVIEW_REASON),
                            target);
                    tally.added++;
                } else {
                    var now = store.shift(shift.id(), false);
                    var before = new LinkedHashMap<Long, Boolean>();
                    store.members(shift.id()).forEach(m -> before.put(m.staffId(), m.onDutyDoctor()));
                    if (lead == null && members.containsKey(now.leadStaffId())) lead = now.leadStaffId();
                    if (before.equals(members) && Objects.equals(lead, now.leadStaffId())) continue;
                    mutation = schedules.editShift(
                            shift.id(),
                            VersionEtag.of(now.version()),
                            new ShiftInput(
                                    first.template().id(),
                                    first.date(),
                                    now.startsAt(),
                                    now.endsAt(),
                                    staffList(members),
                                    lead,
                                    true,
                                    PREVIEW_REASON),
                            target);
                }
                tally.updated.add(mutation.shiftId());
                warn(mutation.warnings(), first.date(), warnings);
            } catch (BusinessException ex) {
                for (var c : group) errors.add(new Error(c.rowNumber(), c.column(), ex.getMessage()));
            }
        }
    }

    private static List<ShiftInput.Member> staffList(Map<Long, Boolean> members) {
        return members.entrySet().stream()
                .map(e -> new ShiftInput.Member(e.getKey(), e.getValue()))
                .toList();
    }

    /**
     * Lịch đã công bố của tháng chưa bắt đầu: lượt một gỡ người không còn trong file (rời ca, hủy phân công) và hủy ca
     * không còn trong file; lượt hai thêm người, ca mới (Đã công bố ngay) và đổi người phụ trách. Ca của tầng, khu vực
     * phải còn người phụ trách.
     */
    private void applyPublished(
            ShiftSchedule schedule,
            List<Cell> cells,
            Map<String, WorkShift> existing,
            Reason reason,
            List<Error> errors,
            Set<Warning> warnings,
            Tally tally) {
        var groups = groups(cells);
        boolean facility = "FACILITY".equals(schedule.scopeType());
        for (var entry : existing.entrySet()) {
            var shift = entry.getValue();
            var group = groups.get(entry.getKey());
            var staying = group == null
                    ? Set.<Long>of()
                    : group.stream().map(Cell::staffId).collect(java.util.stream.Collectors.toSet());
            var leaving = store.members(shift.id()).stream()
                    .filter(ShiftImportService::current)
                    .map(ShiftMember::staffId)
                    .filter(id -> !staying.contains(id))
                    .toList();
            try {
                if (group == null) {
                    published.importCancel(shift.id(), reason);
                    tally.removedShifts++;
                    tally.removedStaff += leaving.size();
                    tally.touch(shift.id(), leaving);
                    continue;
                }
                if (leaving.isEmpty()) continue;
                if (leaving.contains(shift.leadStaffId())) published.importLead(shift.id(), null, reason);
                for (long person : leaving) published.importLeave(shift.id(), person, reason);
                tally.removedStaff += leaving.size();
                tally.updated.add(shift.id());
                tally.touch(shift.id(), leaving);
            } catch (BusinessException ex) {
                errors.add(new Error(0, dayColumn(shift), ex.getMessage()));
            }
        }
        for (var group : groups.values()) {
            var first = group.getFirst();
            var shift = existing.get(first.key());
            Long lead = leadOf(group);
            try {
                if (shift == null) {
                    if (!facility && lead == null)
                        throw new BusinessException(
                                org.springframework.http.HttpStatus.CONFLICT,
                                "SHIFT_LEAD_REQUIRED",
                                "Ca mới của lịch đã công bố cần một người phụ trách (thêm * sau tên mẫu ca)");
                    var members = new LinkedHashMap<Long, Boolean>();
                    group.forEach(c -> members.put(c.staffId(), c.doctor()));
                    var mutation = schedules.addPublishedShift(
                            schedule,
                            new ShiftInput(
                                    first.template().id(),
                                    first.date(),
                                    null,
                                    null,
                                    staffList(members),
                                    lead,
                                    true,
                                    reason));
                    tally.added++;
                    tally.updated.add(mutation.shiftId());
                    tally.touch(mutation.shiftId(), members.keySet());
                    warn(mutation.warnings(), first.date(), warnings);
                    continue;
                }
                var before = new HashMap<Long, Boolean>();
                store.members(shift.id()).stream()
                        .filter(ShiftImportService::current)
                        .forEach(m -> before.put(m.staffId(), m.onDutyDoctor()));
                var joined = new ArrayList<Long>();
                for (var c : group) {
                    Boolean was = before.get(c.staffId());
                    if (was == null) {
                        warn(published.importAdd(shift.id(), c.staffId(), c.doctor(), reason), first.date(), warnings);
                        joined.add(c.staffId());
                    } else if (facility && was != c.doctor())
                        errors.add(new Error(
                                c.rowNumber(),
                                c.column(),
                                "Đổi Bác sĩ trực của ca đã công bố thì sửa ở từng ca, không qua import"));
                }
                var now = store.shift(shift.id(), false);
                var changedLead = new ArrayList<Long>();
                if (lead != null && !Objects.equals(lead, now.leadStaffId())) {
                    if (now.leadStaffId() != null) changedLead.add(now.leadStaffId());
                    published.importLead(shift.id(), lead, reason);
                    changedLead.add(lead);
                } else if (lead == null && now.leadStaffId() == null && shift.leadStaffId() != null && !facility)
                    // chỉ khi lần import này gỡ người phụ trách; ca vốn chưa có người phụ trách thì để nguyên
                    throw new BusinessException(
                            org.springframework.http.HttpStatus.CONFLICT,
                            "SHIFT_LEAD_REQUIRED",
                            "Người phụ trách ca bị gỡ; đánh dấu * cho người phụ trách mới của ca");
                if (joined.isEmpty() && changedLead.isEmpty()) continue;
                tally.updated.add(shift.id());
                tally.touch(shift.id(), joined);
                tally.touch(shift.id(), changedLead);
            } catch (BusinessException ex) {
                for (var c : group) errors.add(new Error(c.rowNumber(), c.column(), ex.getMessage()));
            }
        }
    }

    /**
     * Lịch đã công bố: sự kiện đổi ca cho các module theo ca (không kèm thông báo từng ca), và một thông báo cho mỗi nhân
     * viên bị đổi ca của lần import.
     */
    private void announce(ShiftSchedule schedule, Tally tally) {
        Instant now = time.now();
        var people = new TreeMap<Long, List<Long>>();
        tally.affected.forEach((shiftId, staffIds) -> {
            events.publishEvent(new ShiftChanged(shiftId, "SCHEDULE_IMPORT", List.copyOf(staffIds), now, List.of()));
            staffIds.forEach(
                    id -> people.computeIfAbsent(id, k -> new ArrayList<>()).add(shiftId));
        });
        if (people.isEmpty()) return;
        String month = String.format(
                "%02d/%d", schedule.month().getMonthValue(), schedule.month().getYear());
        String text = "Lịch ca tháng " + month + " của bạn đã thay đổi. Mở Ca của tôi để xem lại.";
        var requests = new ArrayList<NotificationRequest>();
        people.forEach((staffId, shiftIds) -> requests.add(new NotificationRequest(
                "M09",
                "SCHEDULE_IMPORTED",
                SourceGroup.SCHEDULE_CHANGE,
                new SourceRecord("M09.SCHEDULE", Long.toString(schedule.id())),
                "SCHEDULE_IMPORTED:" + schedule.id() + ":" + now + ":" + staffId,
                Optional.of(NotificationLevel.LOW),
                Optional.empty(),
                Optional.ofNullable(schedule.scopeId()),
                List.of(new RecipientGroup.Staff(staffId, "SCHEDULE_IMPORTED")),
                List.of(new ContentPart(InformationType.GENERAL, text)),
                Optional.of(text),
                Optional.of("Lịch ca"),
                Optional.of(users.getObject().accountId()),
                true,
                now,
                Map.of("month", schedule.month().toString(), "shiftIds", List.copyOf(shiftIds)),
                false,
                Optional.empty(),
                Optional.empty())));
        events.publishEvent(new ScheduleImported(schedule.id(), List.copyOf(people.keySet()), now, requests));
    }

    /** Ca đang có của lịch theo ngày và mẫu ca; cùng ngày, cùng mẫu có hai ca thì lấy ca đầu. */
    private Map<String, WorkShift> existing(long scheduleId) {
        var map = new HashMap<String, WorkShift>();
        for (var s : store.scheduleShifts(scheduleId))
            if (!"CANCELLED".equals(s.status()))
                map.putIfAbsent(LocalDate.ofInstant(s.startsAt(), BusinessTime.ZONE) + "/" + s.shiftTemplateId(), s);
        return map;
    }

    /** Chồng giờ giữa các ô của cùng nhân viên, và với ca đã có ở các lịch khác. */
    private List<Error> overlaps(List<Cell> cells, Map<String, WorkShift> existing, long scheduleId) {
        var errors = new ArrayList<Error>();
        var byStaff = new LinkedHashMap<Long, List<Cell>>();
        cells.forEach(c ->
                byStaff.computeIfAbsent(c.staffId(), k -> new ArrayList<>()).add(c));
        for (var entry : byStaff.entrySet()) {
            var own = entry.getValue();
            var stored = store.forStaff(entry.getKey(), null, false);
            for (int i = 0; i < own.size(); i++) {
                var c = own.get(i);
                var target = existing.get(c.key());
                Instant[] at = interval(c, target);
                for (int j = 0; j < i; j++) {
                    var o = own.get(j);
                    Instant[] other = interval(o, existing.get(o.key()));
                    if (at[0].isBefore(other[1]) && at[1].isAfter(other[0])) {
                        errors.add(new Error(
                                c.rowNumber(), c.column(), "Chồng giờ với ca cột " + o.column() + " của cùng dòng"));
                        break;
                    }
                }
                stored.stream()
                        // ca của chính lịch này theo file (thay theo file, Q-513), chồng giờ trong file đã kiểm ở trên
                        .filter(s -> s.scheduleId() != scheduleId)
                        .filter(s -> at[0].isBefore(s.endsAt()) && at[1].isAfter(s.startsAt()))
                        .findFirst()
                        .ifPresent(s -> errors.add(new Error(
                                c.rowNumber(),
                                c.column(),
                                "Chồng giờ với ca đã có lúc "
                                        + AT.format(s.startsAt().atZone(BusinessTime.ZONE)))));
            }
        }
        return errors;
    }

    private static Instant[] interval(Cell c, WorkShift shift) {
        if (shift != null) return new Instant[] {shift.startsAt(), shift.endsAt()};
        var t = c.template();
        var from = c.date().atTime(t.startTime()).atZone(BusinessTime.ZONE).toInstant();
        var to = c.date()
                .plusDays(!t.endTime().isAfter(t.startTime()) ? 1 : 0)
                .atTime(t.endTime())
                .atZone(BusinessTime.ZONE)
                .toInstant();
        return new Instant[] {from, to};
    }

    /** Đọc trang LichCa: dòng 1 là tiêu đề (Mã NV, Họ tên, các ngày); sai cấu trúc thì 422 như import nhân viên. */
    private Parsed parse(byte[] bytes, ShiftSchedule schedule) {
        int limit = parameters.read(ParameterCode.CFG_M09_13).asInt();
        var templates = new HashMap<String, List<ShiftTemplate>>();
        usable(schedule)
                .forEach(t -> templates
                        .computeIfAbsent(t.name().strip().toLowerCase(Locale.ROOT), k -> new ArrayList<>())
                        .add(t));
        var cells = new ArrayList<Cell>();
        var errors = new ArrayList<Error>();
        var people = new HashMap<Long, Optional<String>>();
        var seen = new HashMap<Long, Integer>();
        int rowCount = 0;
        try (var workbook = new ReadableWorkbook(new ByteArrayInputStream(bytes))) {
            var sheet = workbook.getSheets()
                    .filter(s -> SHEET.equals(s.getName()))
                    .findFirst()
                    .orElseThrow(XlsxUpload::invalid);
            try (var stream = sheet.openStream()) {
                var it = stream.iterator();
                if (!it.hasNext()) throw XlsxUpload.invalid();
                var header = it.next();
                if (header.getRowNum() != 1 || !STAFF_ID.equals(text(header, 0)) || !NAME.equals(text(header, 1)))
                    throw XlsxUpload.invalid();
                var days = new TreeMap<Integer, LocalDate>();
                var labels = new HashMap<Integer, String>();
                for (int c = 2; c < header.getCellCount(); c++) {
                    String label = text(header, c);
                    if (label == null) continue;
                    var m = DAY.matcher(label);
                    if (!m.matches()) throw XlsxUpload.invalid();
                    int d = Integer.parseInt(m.group(1));
                    if (d < 1
                            || d > schedule.month().lengthOfMonth()
                            || days.containsValue(schedule.month().atDay(d))) throw XlsxUpload.invalid();
                    days.put(c, schedule.month().atDay(d));
                    labels.put(c, label);
                }
                long cellCount = 0;
                while (it.hasNext()) {
                    var row = it.next();
                    cellCount += row.getCellCount();
                    if (cellCount > (long) (limit + 1) * 40 || row.getCellCount() > 2 + 31 + 5)
                        throw XlsxUpload.invalid();
                    if (row.stream().allMatch(c -> c == null || c.getText().isBlank())) continue;
                    if (++rowCount > limit)
                        throw new BusinessException(
                                org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY,
                                "IMPORT_ROW_LIMIT_EXCEEDED",
                                "File vượt số dòng được viện cấu hình");
                    int rowNumber = row.getRowNum();
                    Long staffId = staffId(row);
                    if (staffId == null) {
                        errors.add(new Error(rowNumber, STAFF_ID, "Cần ghi mã nhân viên (số)"));
                        continue;
                    }
                    var problem = people.computeIfAbsent(staffId, this::ineligible);
                    if (problem.isPresent()) {
                        errors.add(new Error(rowNumber, STAFF_ID, problem.get()));
                        continue;
                    }
                    Integer firstRow = seen.putIfAbsent(staffId, rowNumber);
                    if (firstRow != null) {
                        errors.add(new Error(rowNumber, STAFF_ID, "Nhân viên lặp với dòng " + firstRow));
                        continue;
                    }
                    var roles = accounts.byStaff(staffId).orElseThrow().roles();
                    for (var day : days.entrySet()) {
                        String raw = text(row, day.getKey());
                        if (raw == null) continue;
                        String column = labels.get(day.getKey());
                        for (String part : raw.split(CELL_SEPARATOR)) {
                            String value = part.strip();
                            if (value.isEmpty()) continue;
                            boolean lead = false, doctor = false;
                            while (value.endsWith("*") || value.endsWith("#")) {
                                if (value.endsWith("*")) lead = true;
                                else doctor = true;
                                value = value.substring(0, value.length() - 1).strip();
                            }
                            var found = templates.getOrDefault(value.toLowerCase(Locale.ROOT), List.of());
                            if (found.size() != 1) {
                                errors.add(new Error(
                                        rowNumber,
                                        column,
                                        found.isEmpty()
                                                ? "Không có mẫu ca đang dùng tên \"" + value + "\" cho phạm vi lịch"
                                                : "Có nhiều mẫu ca cùng tên \"" + value + "\""));
                                continue;
                            }
                            if (doctor && (!"FACILITY".equals(schedule.scopeType()) || !roles.contains(Role.DOCTOR))) {
                                errors.add(new Error(
                                        rowNumber, column, "Bác sĩ trực (#) chỉ cho Bác sĩ trong lịch toàn viện"));
                                continue;
                            }
                            if (lead && Collections.disjoint(roles, Set.of(Role.FLOOR_MANAGER, Role.NURSING_STAFF))) {
                                errors.add(new Error(
                                        rowNumber,
                                        column,
                                        "Phụ trách ca (*) phải có vai trò Trưởng tầng hoặc Điều dưỡng"));
                                continue;
                            }
                            cells.add(new Cell(
                                    rowNumber, column, staffId, day.getValue(), found.getFirst(), lead, doctor));
                        }
                    }
                }
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw XlsxUpload.invalid();
        }
        // mỗi ca một người phụ trách
        var leads = new HashMap<String, Cell>();
        for (var c : cells) {
            if (!c.lead()) continue;
            var other = leads.putIfAbsent(c.key(), c);
            if (other != null)
                errors.add(new Error(
                        c.rowNumber(), c.column(), "Ca này đã có người phụ trách ở dòng " + other.rowNumber()));
        }
        return new Parsed(rowCount, List.copyOf(cells), errors);
    }

    /** Lý do nhân viên không xếp ca được; đủ điều kiện thì rỗng. */
    private Optional<String> ineligible(long staffId) {
        var profile = staff.find(staffId);
        if (profile.isEmpty()) return Optional.of("Không có nhân viên mã " + staffId);
        if (accounts.byStaff(staffId).isEmpty()) return Optional.of("Nhân viên chưa có tài khoản liên kết");
        if (!eligible(profile.get())) return Optional.of("Nhân viên không còn đủ điều kiện xếp ca");
        return Optional.empty();
    }

    private boolean eligible(StaffProfile p) {
        return "WORKING".equals(p.status())
                && accounts.byStaff(p.id())
                        .map(a -> a.status() != AccountStatus.LOCKED)
                        .orElse(false);
    }

    /** Mẫu ca đang dùng, đúng loại phạm vi của lịch. */
    private List<ShiftTemplate> usable(ShiftSchedule schedule) {
        return store.templates().stream()
                .filter(t -> t.active() && t.scopeType().equals(schedule.scopeType()))
                .sorted(Comparator.comparing(ShiftTemplate::startTime))
                .toList();
    }

    private static Long staffId(org.dhatim.fastexcel.reader.Row row) {
        var cell = row.getOptionalCell(0).orElse(null);
        if (cell == null) return null;
        try {
            if (cell.getType() == CellType.NUMBER) return cell.asNumber().longValueExact();
            String text = cell.getText().strip();
            return text.isEmpty() ? null : Long.parseLong(text);
        } catch (ArithmeticException | NumberFormatException ex) {
            return null;
        }
    }

    private static String text(org.dhatim.fastexcel.reader.Row row, int index) {
        var cell = row.getOptionalCell(index).orElse(null);
        if (cell == null || cell.getText().isBlank()) return null;
        return cell.getText().strip();
    }

    private static int day(Instant at) {
        return LocalDate.ofInstant(at, BusinessTime.ZONE).getDayOfMonth();
    }

    private static String dayHeader(LocalDate date) {
        return String.format(
                "%02d %s", date.getDayOfMonth(), WEEKDAYS[date.getDayOfWeek().getValue() - 1]);
    }
}
