package com.eldercare.backend.staffing.internal.shift.persistence;

import com.eldercare.backend.administration.shared.api.dto.HistoryRow;
import com.eldercare.backend.common.data.ReadCache;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.staffing.internal.domain.StaffingHistoryData.LeadDetails;
import com.eldercare.backend.staffing.internal.shift.domain.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Chỉ bảng M09; đọc hiện hành FOR UPDATE dùng sau khóa nhân viên để chặn chồng ca đồng thời. */
@Repository
public class ShiftStore {
    private final JdbcTemplate jdbc;
    private final com.eldercare.backend.staffing.internal.persistence.StaffingCatalogStore catalogs;
    private final com.eldercare.backend.staffing.internal.persistence.StaffingHistoryStore histories;
    private final com.eldercare.backend.administration.shared.api.RecordEventApi events;

    public ShiftStore(
            JdbcTemplate jdbc,
            com.eldercare.backend.staffing.internal.persistence.StaffingCatalogStore catalogs,
            com.eldercare.backend.staffing.internal.persistence.StaffingHistoryStore histories,
            com.eldercare.backend.administration.shared.api.RecordEventApi events) {
        this.jdbc = jdbc;
        this.catalogs = catalogs;
        this.histories = histories;
        this.events = events;
    }

    public static LocalDateTime sql(Instant at) {
        return at == null ? null : LocalDateTime.ofInstant(at, ZoneOffset.UTC);
    }

    private static Instant instant(ResultSet r, String col) throws SQLException {
        var d = r.getObject(col, LocalDateTime.class);
        return d == null ? null : d.toInstant(ZoneOffset.UTC);
    }

    private static final RowMapper<ShiftSchedule> SCHEDULE = (r, i) -> new ShiftSchedule(
            r.getLong("id"),
            YearMonth.parse(r.getString("month")),
            r.getString("scope_type"),
            r.getObject("scope_id", Long.class),
            r.getString("status"),
            r.getObject("created_by", Long.class),
            r.getLong("version"));
    private final RowMapper<WorkShift> SHIFT = (r, i) -> shiftRow(r, new HashMap<>());

    /** Cho truy vấn nhiều ca: mỗi lần đọc một bộ nhớ id mẫu ca riêng, mỗi mẫu tra danh mục một lần. */
    private RowMapper<WorkShift> shifts() {
        var templates = new HashMap<Long, Long>();
        return (r, i) -> shiftRow(r, templates);
    }

    /** {@code templates}: id mẫu ca đã đổi sang id logic trong cùng lần đọc, để mỗi mẫu chỉ tra danh mục một lần. */
    private WorkShift shiftRow(ResultSet r, Map<Long, Long> templates) throws SQLException {
        return new WorkShift(
                r.getLong("id"),
                r.getLong("schedule_id"),
                templates.computeIfAbsent(
                        r.getLong("template_id"), t -> readOnce("template", t, () -> catalogs.templateLogicalId(t))),
                instant(r, "starts_at"),
                instant(r, "ends_at"),
                r.getString("scope_type"),
                r.getObject("scope_id", Long.class),
                r.getBoolean("requires_handover"),
                r.getString("status"),
                r.getObject("lead_staff_id", Long.class),
                r.getBoolean("missing_lead"),
                r.getLong("version"));
    }

    public List<ShiftTemplate> templates() {
        return catalogs.templates();
    }

    public ShiftTemplate template(long id, boolean lock) {
        return catalogs.template(id, lock);
    }

    public long createTemplate(TemplateInput input, boolean handover, Instant at) {
        return catalogs.addTemplate(input, handover, at);
    }

    public void updateTemplate(long id, TemplateInput input, boolean handover) {
        catalogs.updateTemplate(id, input, handover);
    }

    public long createSchedule(YearMonth month, String scope, Long id, long actor, Instant at) {
        return insert(
                "INSERT INTO shift_schedule(month,scope_type,scope_id,created_by,created_at) VALUES (?,?,?,?,?)",
                month.toString(),
                scope,
                id,
                actor,
                sql(at));
    }

    public List<ShiftSchedule> schedules(YearMonth month, Long scope) {
        return scope == null
                ? jdbc.query("SELECT * FROM shift_schedule WHERE month=? ORDER BY id", SCHEDULE, month.toString())
                : jdbc.query(
                        "SELECT * FROM shift_schedule WHERE month=? AND scope_id=? ORDER BY id",
                        SCHEDULE,
                        month.toString(),
                        scope);
    }

    public ShiftSchedule schedule(long id, boolean lock) {
        return jdbc
                .query("SELECT * FROM shift_schedule WHERE id=?" + (lock ? " FOR UPDATE" : ""), SCHEDULE, id)
                .stream()
                .findFirst()
                .orElseThrow(NotFoundException::new);
    }

    public WorkShift shift(long id, boolean lock) {
        if (!lock) return find(id).orElseThrow(NotFoundException::new);
        return jdbc.query("SELECT * FROM work_shift WHERE id=? FOR UPDATE", SHIFT, id).stream()
                .findFirst()
                .orElseThrow(NotFoundException::new);
    }

    public Optional<WorkShift> find(long id) {
        return readOnce(
                "shift",
                id,
                () -> jdbc.query("SELECT * FROM work_shift WHERE id=?", SHIFT, id).stream()
                        .findFirst());
    }

    /**
     * Ca, nhân viên ca, lịch sử người phụ trách ca chỉ đọc một lần: trong yêu cầu đọc (GET, gồm nhiều transaction chỉ đọc
     * nhỏ và phần ghi JSON kiểm quyền xem trường ngoài transaction) thì giữ đến hết yêu cầu, như kiểm quyền và phân công
     * (FR-027, FR-033 áp từ thao tác kế tiếp); ngoài yêu cầu, trong transaction chỉ đọc (MySQL REPEATABLE READ trả cùng
     * kết quả khi đọc lại) thì giữ đến hết transaction. Transaction ghi, đọc có khóa thì đọc mỗi lần (đo 2026-12-02:
     * {@code GET /me/shifts} đọc lại 2–4 lần mỗi ca; {@code GET /staff} 831 lần đọc lịch sử người phụ trách).
     */
    @SuppressWarnings("unchecked")
    private <T> T readOnce(String kind, long id, java.util.function.Supplier<T> read) {
        Map<String, Object> rows = readCache();
        if (rows == null) return read.get();
        String key = kind + ":" + id;
        if (rows.containsKey(key)) return (T) rows.get(key);
        T value = read.get();
        rows.put(key, value);
        return value;
    }

    private static Map<String, Object> readCache() {
        return ReadCache.rows();
    }

    /**
     * Đọc trước, trong một câu, các ca chưa có trong bộ nhớ đọc (xem {@link #readOnce}) và người phụ trách của các ca tầng,
     * khu trong đó; ngoài bộ nhớ đọc thì không làm gì (đo 2026-12-02: {@code GET /staff} 189 câu đọc ca theo id, 189 câu
     * đọc người phụ trách, mỗi ca một câu).
     */
    @SuppressWarnings("unchecked")
    public void prefetch(Collection<Long> shiftIds) {
        Map<String, Object> rows = readCache();
        if (rows == null) return;
        var missing = shiftIds.stream()
                .distinct()
                .filter(id -> !rows.containsKey("shift:" + id))
                .toList();
        if (!missing.isEmpty()) {
            missing.forEach(id -> rows.put("shift:" + id, Optional.empty()));
            jdbc.query(
                            "SELECT * FROM work_shift WHERE id IN ("
                                    + String.join(",", Collections.nCopies(missing.size(), "?")) + ")",
                            shifts(),
                            missing.toArray())
                    .forEach(s -> rows.put("shift:" + s.id(), Optional.of(s)));
        }
        var noLeads = shiftIds.stream()
                .distinct()
                .filter(id -> !rows.containsKey("leads:" + id))
                .filter(id -> ((Optional<WorkShift>) rows.get("shift:" + id))
                        .filter(s -> Set.of("FLOOR", "AREA").contains(s.scopeType()))
                        .isPresent())
                .toList();
        if (noLeads.isEmpty()) return;
        var leads = histories.shiftLeads(noLeads);
        noLeads.forEach(id -> rows.put("leads:" + id, List.copyOf(leads.getOrDefault(id, List.of()))));
    }

    private List<HistoryRow<LeadDetails>> leads(long shiftId) {
        return readOnce("leads", shiftId, () -> List.copyOf(histories.shiftLeads(shiftId)));
    }

    public List<WorkShift> atFloor(long floor, Instant at) {
        return jdbc.query(
                "SELECT * FROM work_shift WHERE scope_type IN ('FLOOR','AREA') AND scope_id=? AND status NOT IN ('DRAFT','CANCELLED') AND starts_at<=? AND ends_at>? ORDER BY starts_at,id",
                shifts(),
                floor,
                sql(at),
                sql(at));
    }

    public Optional<WorkShift> nextAtFloor(long floor, Instant at) {
        return jdbc
                .query(
                        "SELECT * FROM work_shift WHERE scope_type IN ('FLOOR','AREA') AND scope_id=? AND status NOT IN ('DRAFT','CANCELLED') AND starts_at>? ORDER BY starts_at,id LIMIT 1",
                        shifts(),
                        floor,
                        sql(at))
                .stream()
                .findFirst();
    }

    public List<WorkShift> floorRange(long floor, Instant from, Instant to) {
        return jdbc.query(
                "SELECT * FROM work_shift WHERE scope_type IN ('FLOOR','AREA') AND scope_id=? AND status NOT IN ('DRAFT','CANCELLED') AND starts_at<? AND ends_at>? ORDER BY starts_at,id",
                shifts(),
                floor,
                sql(to),
                sql(from));
    }

    /** Ca đã công bố của tầng, khu vực chưa kết thúc tại {@code from} và bắt đầu trước {@code to} (Việc của tôi, BF-02). */
    public List<WorkShift> floorShiftsBetween(Instant from, Instant to) {
        return jdbc.query(
                "SELECT * FROM work_shift WHERE scope_type IN ('FLOOR','AREA') AND status NOT IN ('DRAFT','CANCELLED','CLOSED') AND starts_at<? AND ends_at>? ORDER BY starts_at,id",
                shifts(),
                sql(to),
                sql(from));
    }

    public List<WorkShift> at(Instant at, boolean facilityOnly) {
        return jdbc.query(
                "SELECT * FROM work_shift WHERE status NOT IN ('DRAFT','CANCELLED') AND starts_at<=? AND ends_at>?"
                        + (facilityOnly ? " AND scope_type='FACILITY'" : "") + " ORDER BY starts_at,id",
                shifts(),
                sql(at),
                sql(at));
    }

    public List<WorkShift> due(Instant at) {
        return jdbc.query(
                "SELECT * FROM work_shift WHERE (status='PUBLISHED' AND starts_at<=?) OR (status='IN_PROGRESS' AND ends_at<=?) OR status='AWAITING_HANDOVER' ORDER BY starts_at,id",
                shifts(),
                sql(at),
                sql(at));
    }

    private static final String MEMBER_FROM = "GREATEST(s.starts_at,COALESCE(m.added_at,s.starts_at))";
    private static final String MEMBER_TO =
            "LEAST(s.ends_at,COALESCE(m.absent_at,s.ends_at),COALESCE(m.withdrawn_on_resignation_at,s.ends_at),COALESCE(m.left_at,s.ends_at))";

    public List<WorkShift> staffRange(long staff, Instant from, Instant to, boolean effectiveMembership) {
        String extra = effectiveMembership
                ? " AND m.approved_leave_request_id IS NULL AND " + MEMBER_FROM + "<" + MEMBER_TO + " AND "
                        + MEMBER_FROM + "<? AND " + MEMBER_TO + ">?"
                : "";
        Object[] args = effectiveMembership
                ? new Object[] {staff, sql(to), sql(from), sql(to), sql(from)}
                : new Object[] {staff, sql(to), sql(from)};
        return jdbc.query(
                "SELECT s.* FROM shift_staff m JOIN work_shift s ON s.id=m.shift_id WHERE m.staff_id=? AND s.status NOT IN ('DRAFT','CANCELLED') AND s.starts_at<? AND s.ends_at>?"
                        + extra + " ORDER BY s.starts_at,s.id",
                shifts(),
                args);
    }

    public List<WorkShift> memberAt(long staff, Instant at) {
        return jdbc.query(
                "SELECT s.* FROM shift_staff m JOIN work_shift s ON s.id=m.shift_id WHERE m.staff_id=? AND s.status NOT IN ('DRAFT','CANCELLED') AND s.starts_at<=? AND s.ends_at>? AND m.approved_leave_request_id IS NULL AND "
                        + MEMBER_FROM + "<=? AND " + MEMBER_TO + ">? ORDER BY s.starts_at,s.id",
                shifts(),
                staff,
                sql(at),
                sql(at),
                sql(at),
                sql(at));
    }

    public List<Long> leadStaffAt(long shiftId, Instant at) {
        var shift = find(shiftId);
        if (shift.isEmpty()
                || Set.of("DRAFT", "CANCELLED").contains(shift.get().status())
                || at.isBefore(shift.get().startsAt())
                || !at.isBefore(shift.get().endsAt())) return List.of();
        var present = members(shiftId).stream()
                .filter(m -> m.presentAt(at))
                .map(ShiftMember::staffId)
                .collect(java.util.stream.Collectors.toSet());
        return leads(shiftId).stream()
                .filter(h -> !h.startsAt().isAfter(at)
                        && (h.endsAt() == null || h.endsAt().isAfter(at)))
                .map(h -> h.valueId())
                .filter(Objects::nonNull)
                .filter(present::contains)
                .toList();
    }

    private Map<Long, ShiftMember> staffMemberships(long staff, Instant from, Instant to) {
        var rows = new HashMap<Long, ShiftMember>();
        jdbc.query(
                "SELECT m.* FROM shift_staff m JOIN work_shift s ON s.id=m.shift_id WHERE m.staff_id=? AND s.status NOT IN ('DRAFT','CANCELLED') AND s.starts_at<? AND s.ends_at>?",
                (org.springframework.jdbc.core.RowCallbackHandler) r -> rows.put(r.getLong("shift_id"), member(r)),
                staff,
                sql(to),
                sql(from));
        return rows;
    }

    public List<ShiftLeadPeriod> leadPeriods(long staff, Instant from, Instant to) {
        var result = new ArrayList<ShiftLeadPeriod>();
        var range = staffRange(staff, from, to, false);
        var cache = readCache();
        if (cache != null) range.forEach(s -> cache.putIfAbsent("shift:" + s.id(), Optional.of(s)));
        prefetch(range.stream().map(WorkShift::id).toList());
        // Dòng thành viên của nhân viên ở các ca trong khoảng, đọc một lần thay vì mỗi ca một lần (đo 2026-12-02)
        Map<Long, ShiftMember> memberships =
                range.stream().anyMatch(s -> Set.of("FLOOR", "AREA").contains(s.scopeType()))
                        ? staffMemberships(staff, from, to)
                        : Map.of();
        for (var shift : range) {
            if (!Set.of("FLOOR", "AREA").contains(shift.scopeType())) continue;
            var member = memberships.get(shift.id());
            if (member == null) throw new java.util.NoSuchElementException();
            if (member.approvedLeaveRequestId() != null) continue;
            for (var period : leads(shift.id())) {
                if (!Objects.equals(period.valueId(), staff)) continue;
                Instant start = java.util.stream.Stream.of(shift.startsAt(), period.startsAt(), member.addedAt())
                        .filter(Objects::nonNull)
                        .max(Comparator.naturalOrder())
                        .orElseThrow();
                Instant end = java.util.stream.Stream.of(
                                shift.endsAt(),
                                period.endsAt(),
                                member.absentAt(),
                                member.leftAt(),
                                member.withdrawnAt())
                        .filter(Objects::nonNull)
                        .min(Comparator.naturalOrder())
                        .orElseThrow();
                if (end.isAfter(start) && start.isBefore(to) && end.isAfter(from))
                    result.add(new ShiftLeadPeriod(shift.id(), shift.scopeId(), start, end, shift.endsAt()));
            }
        }
        return result.stream()
                .sorted(Comparator.comparing(ShiftLeadPeriod::startsAt).thenComparingLong(ShiftLeadPeriod::shiftId))
                .toList();
    }

    public List<WorkShift> locationReferences(String type, long id, boolean activeOnly) {
        return jdbc.query(
                "SELECT * FROM work_shift WHERE scope_type=? AND scope_id=?"
                        + (activeOnly ? " AND status NOT IN ('CLOSED','CANCELLED')" : "") + " ORDER BY id",
                shifts(),
                type,
                id);
    }

    public List<WorkShift> scheduleShifts(long id) {
        var templates = new HashMap<Long, Long>();
        return jdbc.query(
                "SELECT * FROM work_shift WHERE schedule_id=? ORDER BY starts_at,id",
                (r, i) -> shiftRow(r, templates),
                id);
    }

    public List<WorkShift> reportShifts(Instant from, Instant to) {
        return jdbc.query(
                "SELECT * FROM work_shift WHERE status NOT IN ('DRAFT','CANCELLED') AND starts_at<? AND ends_at>? ORDER BY starts_at,id",
                shifts(),
                sql(to),
                sql(from));
    }

    public List<ShiftMember> members(long id) {
        return members(id, false);
    }

    public List<ShiftMember> members(long id, boolean lock) {
        if (!lock)
            return readOnce(
                    "members",
                    id,
                    () -> List.copyOf(jdbc.query(
                            "SELECT * FROM shift_staff WHERE shift_id=? ORDER BY staff_id", (r, i) -> member(r), id)));
        return jdbc.query(
                "SELECT * FROM shift_staff WHERE shift_id=? ORDER BY staff_id FOR UPDATE", (r, i) -> member(r), id);
    }

    /** Đọc trước, trong một câu, nhân viên của nhiều ca cho {@link #members(long)}; không có bộ nhớ đọc thì không làm gì. */
    public void prefetchMembers(Collection<Long> shiftIds) {
        Map<String, Object> rows = readCache();
        if (rows == null) return;
        var missing = shiftIds.stream()
                .distinct()
                .filter(id -> !rows.containsKey("members:" + id))
                .toList();
        if (missing.isEmpty()) return;
        var read = new HashMap<Long, List<ShiftMember>>();
        jdbc.query(
                "SELECT * FROM shift_staff WHERE shift_id IN ("
                        + String.join(",", Collections.nCopies(missing.size(), "?")) + ") ORDER BY shift_id,staff_id",
                r -> {
                    read.computeIfAbsent(r.getLong("shift_id"), k -> new ArrayList<>())
                            .add(member(r));
                },
                missing.toArray());
        for (long id : missing) rows.put("members:" + id, List.copyOf(read.getOrDefault(id, List.of())));
    }

    /** Nhân viên của mọi ca trong lịch, theo id ca; ca không có nhân viên thì không có khóa. */
    public Map<Long, List<ShiftMember>> scheduleMembers(long scheduleId) {
        var result = new HashMap<Long, List<ShiftMember>>();
        jdbc.query(
                "SELECT m.* FROM shift_staff m JOIN work_shift s ON s.id=m.shift_id WHERE s.schedule_id=?"
                        + " ORDER BY m.shift_id,m.staff_id",
                r -> {
                    result.computeIfAbsent(r.getLong("shift_id"), k -> new ArrayList<>())
                            .add(member(r));
                },
                scheduleId);
        return result;
    }

    private static ShiftMember member(ResultSet r) throws SQLException {
        return new ShiftMember(
                r.getLong("staff_id"),
                r.getBoolean("on_duty_doctor"),
                instant(r, "absent_at"),
                instant(r, "withdrawn_on_resignation_at"),
                instant(r, "added_at"),
                r.getObject("approved_leave_request_id", Long.class),
                instant(r, "left_at"));
    }

    public List<WorkShift> forStaff(long staff, Long exclude, boolean lock) {
        return jdbc.query(
                "SELECT s.*," + MEMBER_FROM + " AS effective_from," + MEMBER_TO
                        + " AS effective_to FROM work_shift s JOIN shift_staff m ON m.shift_id=s.id WHERE m.staff_id=? AND s.status<>'CANCELLED' AND (? IS NULL OR s.id<>?) AND m.approved_leave_request_id IS NULL AND "
                        + MEMBER_FROM + "<" + MEMBER_TO + " ORDER BY s.starts_at,s.id" + (lock ? " FOR UPDATE" : ""),
                (r, i) -> {
                    var s = SHIFT.mapRow(r, i);
                    return new WorkShift(
                            s.id(),
                            s.scheduleId(),
                            s.shiftTemplateId(),
                            instant(r, "effective_from"),
                            instant(r, "effective_to"),
                            s.scopeType(),
                            s.scopeId(),
                            s.handoverRequired(),
                            s.status(),
                            s.leadStaffId(),
                            s.missingLead(),
                            s.version());
                },
                staff,
                exclude,
                exclude);
    }

    public long createShift(
            ShiftSchedule schedule, ShiftTemplate template, ShiftInput input, Instant from, Instant to) {
        long id = insert(
                "INSERT INTO work_shift(schedule_id,template_id,starts_at,ends_at,scope_type,scope_id,requires_handover,lead_staff_id) VALUES (?,?,?,?,?,?,?,?)",
                schedule.id(),
                catalogs.templatePhysicalId(template.id()),
                sql(from),
                sql(to),
                schedule.scopeType(),
                schedule.scopeId(),
                template.handoverRequired(),
                input.leadStaffId());
        setMembers(id, input);
        bumpSchedule(schedule.id());
        return id;
    }

    public void updateShift(WorkShift before, ShiftTemplate template, ShiftInput input, Instant from, Instant to) {
        jdbc.update(
                "UPDATE work_shift SET template_id=?,starts_at=?,ends_at=?,requires_handover=?,lead_staff_id=?,version=version+1 WHERE id=?",
                catalogs.templatePhysicalId(template.id()),
                sql(from),
                sql(to),
                template.handoverRequired(),
                input.leadStaffId(),
                before.id());
        jdbc.update("DELETE FROM shift_staff WHERE shift_id=?", before.id());
        setMembers(before.id(), input);
        bumpSchedule(before.scheduleId());
    }

    private void setMembers(long id, ShiftInput input) {
        for (var member : input.staff())
            jdbc.update(
                    "INSERT INTO shift_staff(shift_id,staff_id,on_duty_doctor) VALUES (?,?,?)",
                    id,
                    member.staffId(),
                    member.onDutyDoctor());
    }

    public void deleteShift(WorkShift shift) {
        jdbc.update("DELETE FROM shift_staff WHERE shift_id=?", shift.id());
        jdbc.update("DELETE FROM work_shift WHERE id=?", shift.id());
        bumpSchedule(shift.scheduleId());
    }

    private void bumpSchedule(long id) {
        jdbc.update("UPDATE shift_schedule SET version=version+1 WHERE id=?", id);
    }

    public void publish(
            ShiftSchedule schedule, List<WorkShift> shifts, long actor, boolean self, String reason, Instant at) {
        jdbc.update(
                "UPDATE shift_schedule SET status='PUBLISHED',published_at=?,published_by=?,self_approved=?,publication_reason=?,version=version+1 WHERE id=?",
                sql(at),
                actor,
                self,
                reason,
                schedule.id());
        for (var shift : shifts) {
            jdbc.update("UPDATE work_shift SET status='PUBLISHED',version=version+1 WHERE id=?", shift.id());
            if (shift.leadStaffId() != null)
                histories.addShiftLead(shift.id(), shift.leadStaffId(), shift.startsAt(), "SCHEDULED", actor, null);
        }
    }

    /** Q-513: ca thêm bằng import vào lịch đã công bố ở trạng thái Đã công bố ngay, ghi người phụ trách theo lịch. */
    public void publishShift(long id, Long lead, Instant startsAt, long actor) {
        jdbc.update("UPDATE work_shift SET status='PUBLISHED',version=version+1 WHERE id=?", id);
        if (lead != null) histories.addShiftLead(id, lead, startsAt, "SCHEDULED", actor, null);
    }

    public void savePublication(
            long scheduleId,
            Instant at,
            List<com.eldercare.backend.staffing.internal.assignment.domain.StaffAssignment> assignments) {
        var snapshots = scheduleShifts(scheduleId).stream()
                .map(s -> Map.of("shift", s, "staff", members(s.id())))
                .toList();
        events.add(
                com.eldercare.backend.staffing.internal.domain.StaffingEventData.PUBLICATION,
                new com.eldercare.backend.administration.shared.api.dto.EntityRef("M09.SCHEDULE", scheduleId),
                new com.eldercare.backend.administration.shared.api.dto.NewRecordEvent<>(
                        new com.eldercare.backend.staffing.internal.domain.StaffingEventData.Publication(
                                Map.of(
                                        "schedule",
                                        schedule(scheduleId, false),
                                        "shifts",
                                        snapshots,
                                        "assignments",
                                        assignments),
                                null),
                        null,
                        null,
                        false,
                        at,
                        null,
                        at,
                        null,
                        null));
    }

    public void transition(long id, String status) {
        jdbc.update("UPDATE work_shift SET status=?,version=version+1 WHERE id=?", status, id);
    }

    private long insert(String statement, Object... values) {
        var keys = new GeneratedKeyHolder();
        jdbc.update(
                c -> {
                    var ps = c.prepareStatement(statement, Statement.RETURN_GENERATED_KEYS);
                    for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
                    return ps;
                },
                keys);
        return keys.getKey().longValue();
    }

    public int claimAssignmentReminder(long shiftId, boolean atStart, Instant at) {
        String column = atStart ? "unassigned_residents_notified_at" : "publication_assignments_notified_at";
        return jdbc.update(
                "UPDATE work_shift SET " + column + "=? WHERE id=? AND " + column + " IS NULL", sql(at), shiftId);
    }

    public List<Long> assignmentReminderCandidates(Instant at) {
        return jdbc.queryForList(
                "SELECT id FROM work_shift WHERE status NOT IN ('DRAFT','CANCELLED') AND (publication_assignments_notified_at IS NULL OR (starts_at<=? AND unassigned_residents_notified_at IS NULL)) ORDER BY id",
                Long.class,
                sql(at));
    }

    public List<Long> remainingStaffShifts(long staffId, Instant after) {
        return jdbc.queryForList(
                "SELECT DISTINCT s.id FROM work_shift s JOIN shift_staff m ON m.shift_id=s.id WHERE m.staff_id=? AND m.absent_at IS NULL AND m.withdrawn_on_resignation_at IS NULL AND s.status NOT IN ('CANCELLED','CLOSED') AND s.ends_at>?",
                Long.class,
                staffId,
                sql(after));
    }

    public void closeOpenLead(long shiftId, Instant at) {
        histories.closeShiftLead(shiftId, at);
    }
}
