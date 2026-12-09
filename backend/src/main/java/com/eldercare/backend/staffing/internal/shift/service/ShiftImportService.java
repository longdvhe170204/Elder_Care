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
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.web.VersionEtag;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Import lịch ca Nháp bằng Excel: mỗi dòng một nhân viên, mỗi cột một ngày của tháng, ô ghi tên mẫu ca. Xem trước chạy
 * đúng các lệnh thêm, sửa ca của lịch Nháp trong một transaction rồi hoàn tác; xác nhận chạy lại cùng file và chỉ lưu khi
 * không còn lỗi, có cảnh báo thì cần xác nhận kèm lý do như lệnh thêm ca. Không lưu file gốc. Import chỉ thêm: ca đã có
 * (cùng ngày, cùng mẫu ca) được thêm nhân viên, không xóa người đang có.
 */
@Service
public class ShiftImportService {
    public static final String MIME = XlsxUpload.MIME;
    static final String SHEET = "LichCa";
    static final String STAFF_ID = "Mã NV";
    static final String NAME = "Họ tên";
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
            List<Error> errors,
            List<Warning> warnings,
            boolean canConfirm) {}

    public record Result(int assignmentCount, int newShiftCount, int updatedShiftCount, List<Long> shiftIds) {}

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
    private final TransactionTemplate tx;

    public ShiftImportService(
            ShiftScheduleService schedules,
            ShiftStore store,
            StaffStore staff,
            AccountApi accounts,
            ParameterApi parameters,
            AuditLogApi audit,
            PlatformTransactionManager transactions) {
        this.schedules = schedules;
        this.store = store;
        this.staff = staff;
        this.accounts = accounts;
        this.parameters = parameters;
        this.audit = audit;
        tx = new TransactionTemplate(transactions);
    }

    /** File mẫu của lịch: nhân viên đủ điều kiện xếp ca và nhân viên đã có trong lịch, ô điền sẵn ca đang có. */
    @RequiresPermission(function = Function.SHIFT_SCHEDULE, operation = Operation.UPDATE)
    public byte[] template(long scheduleId, Target target) {
        var schedule = schedules.requireDraftUpdate(scheduleId);
        var shifts = schedules.scheduleShifts(scheduleId);
        var members = schedules.scheduleMembers(scheduleId);
        var names = new HashMap<Long, String>();
        store.templates().forEach(t -> names.put(t.id(), t.name()));
        // ô sẵn có: nhân viên → ngày → tên mẫu ca kèm dấu phụ trách, bác sĩ trực
        var filled = new HashMap<Long, Map<Integer, String>>();
        for (var shift : shifts)
            for (var m : members.getOrDefault(shift.id(), List.of())) {
                String text = names.getOrDefault(shift.shiftTemplateId(), "")
                        + (Objects.equals(shift.leadStaffId(), m.staffId()) ? "*" : "")
                        + (m.onDutyDoctor() ? "#" : "");
                filled.computeIfAbsent(m.staffId(), k -> new HashMap<>())
                        .merge(day(shift.startsAt()), text, (a, b) -> a);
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
                "Cột Mã NV bắt buộc: giữ như file mẫu. Không đổi tên trang LichCa và dòng tiêu đề.",
                "Import chỉ thêm: ca đã có trong lịch (cùng ngày, cùng mẫu ca) được thêm nhân viên, không xóa người đang có.",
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
        return new Result(p.assignmentCount(), p.newShiftCount(), p.updatedShiftCount(), outcome.shiftIds());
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
            var schedule = schedules.requireDraftUpdate(scheduleId);
            XlsxUpload.requireSafe(name, mime, file);
            var parsed = parse(file, schedule);
            var existing = existing(schedule.id());
            var errors = new ArrayList<>(parsed.errors());
            errors.addAll(overlaps(parsed.cells(), existing));
            var warnings = new LinkedHashSet<Warning>();
            var ids = new ArrayList<Long>();
            int[] counts = {0, 0};
            if (errors.isEmpty()) apply(schedule, parsed.cells(), existing, errors, warnings, ids, counts);
            errors.sort(Comparator.comparingInt(Error::rowNumber));
            var preview = new Preview(
                    name,
                    parsed.rowCount(),
                    parsed.cells().size(),
                    counts[0],
                    counts[1],
                    List.copyOf(errors),
                    List.copyOf(warnings),
                    errors.isEmpty() && !parsed.cells().isEmpty());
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
                            "assignmentCount",
                            preview.assignmentCount(),
                            "newShiftCount",
                            counts[0],
                            "updatedShiftCount",
                            counts[1],
                            "shiftIds",
                            List.copyOf(ids)))
                    .reason(warnings.isEmpty() ? null : reason)
                    .build());
            return new Outcome(preview, List.copyOf(ids), true);
        });
        if (commit && !outcome.saved()) throw new Rejected(outcome.preview());
        return outcome;
    }

    /** Thêm ca mới hoặc thêm nhân viên vào ca đã có bằng đúng lệnh của lịch Nháp; lỗi của một ca ghi cho các ô của ca. */
    private void apply(
            ShiftSchedule schedule,
            List<Cell> cells,
            Map<String, WorkShift> existing,
            List<Error> errors,
            Set<Warning> warnings,
            List<Long> ids,
            int[] counts) {
        var groups = new LinkedHashMap<String, List<Cell>>();
        cells.stream()
                .sorted(Comparator.comparing(Cell::date)
                        .thenComparing(c -> c.template().startTime())
                        .thenComparingLong(c -> c.template().id())
                        .thenComparingInt(Cell::rowNumber))
                .forEach(c ->
                        groups.computeIfAbsent(c.key(), k -> new ArrayList<>()).add(c));
        var target = schedules.targetOfSchedule(schedule.id());
        for (var group : groups.values()) {
            var first = group.getFirst();
            var shift = existing.get(first.key());
            var members = new LinkedHashMap<Long, Boolean>();
            Long lead = null;
            if (shift != null) {
                store.members(shift.id()).forEach(m -> members.put(m.staffId(), m.onDutyDoctor()));
                lead = shift.leadStaffId();
            }
            boolean changed = shift == null;
            for (var c : group) {
                Boolean before = members.get(c.staffId());
                boolean doctor = c.doctor() || Boolean.TRUE.equals(before);
                if (before == null || before != doctor) changed = true;
                members.put(c.staffId(), doctor);
                if (c.lead() && !Objects.equals(lead, c.staffId())) {
                    lead = c.staffId();
                    changed = true;
                }
            }
            if (!changed) continue;
            var staffList = members.entrySet().stream()
                    .map(e -> new ShiftInput.Member(e.getKey(), e.getValue()))
                    .toList();
            try {
                ShiftScheduleService.Mutation mutation;
                if (shift == null) {
                    var current = store.schedule(schedule.id(), false);
                    mutation = schedules.addShift(
                            schedule.id(),
                            VersionEtag.of(current.version()),
                            new ShiftInput(
                                    first.template().id(),
                                    first.date(),
                                    null,
                                    null,
                                    staffList,
                                    lead,
                                    true,
                                    PREVIEW_REASON),
                            target);
                    counts[0]++;
                } else {
                    var current = store.shift(shift.id(), false);
                    mutation = schedules.editShift(
                            shift.id(),
                            VersionEtag.of(current.version()),
                            new ShiftInput(
                                    first.template().id(),
                                    first.date(),
                                    current.startsAt(),
                                    current.endsAt(),
                                    staffList,
                                    lead,
                                    true,
                                    PREVIEW_REASON),
                            target);
                    counts[1]++;
                }
                ids.add(mutation.shiftId());
                // tỷ lệ phục vụ là số liệu của lịch đang lập, xem ở bước công bố; lệnh thêm ca không bắt xác nhận
                // (FR-036)
                for (var w : mutation.warnings()) {
                    if (RATIO_WARNINGS.contains(w.code())) continue;
                    warnings.add(new Warning(
                            w.code(),
                            w.description(),
                            first.date(),
                            w.details().get("staffId") instanceof Number n ? n.longValue() : null));
                }
            } catch (BusinessException ex) {
                for (var c : group) errors.add(new Error(c.rowNumber(), c.column(), ex.getMessage()));
            }
        }
    }

    /** Ca đang có của lịch theo ngày và mẫu ca; cùng ngày, cùng mẫu có hai ca thì lấy ca đầu. */
    private Map<String, WorkShift> existing(long scheduleId) {
        var map = new HashMap<String, WorkShift>();
        for (var s : store.scheduleShifts(scheduleId))
            map.putIfAbsent(LocalDate.ofInstant(s.startsAt(), BusinessTime.ZONE) + "/" + s.shiftTemplateId(), s);
        return map;
    }

    /** Chồng giờ giữa các ô của cùng nhân viên, và với ca đã có ở mọi lịch (trừ ca sẽ được thêm người vào). */
    private List<Error> overlaps(List<Cell> cells, Map<String, WorkShift> existing) {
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
                        .filter(s -> target == null || s.id() != target.id())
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
                        String value = text(row, day.getKey());
                        if (value == null) continue;
                        String column = labels.get(day.getKey());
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
                                    rowNumber, column, "Phụ trách ca (*) phải có vai trò Trưởng tầng hoặc Điều dưỡng"));
                            continue;
                        }
                        cells.add(new Cell(rowNumber, column, staffId, day.getValue(), found.getFirst(), lead, doctor));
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
