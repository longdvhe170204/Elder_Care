package com.eldercare.backend.care.internal.task.persistence;

import com.eldercare.backend.care.api.dto.*;
import com.eldercare.backend.care.api.spi.TaskSourcePort.SourceType;
import com.eldercare.backend.care.internal.task.domain.*;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.time.BusinessTime;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

/** SQL chỉ trên care_task; snapshot typed, lịch sử do API bảng chung ghi. */
@Repository
public class CareTaskStore {
    private final JdbcTemplate jdbc;
    private final JsonMapper json;

    public CareTaskStore(JdbcTemplate jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    private LocalDateTime local(Instant at) {
        return at == null ? null : LocalDateTime.ofInstant(at, BusinessTime.ZONE);
    }

    private Instant instant(ResultSet rs, String field) throws SQLException {
        var at = rs.getObject(field, LocalDateTime.class);
        return at == null ? null : at.atZone(BusinessTime.ZONE).toInstant();
    }

    private CareTask row(ResultSet r, int index) throws SQLException {
        return new CareTask(
                r.getLong("id"),
                r.getObject("resident_id", Long.class),
                r.getString("location_type"),
                r.getObject("location_id", Long.class),
                r.getLong("task_type_id"),
                SourceType.valueOf(r.getString("basis_type")),
                r.getObject("basis_id", Long.class),
                r.getObject("plan_id", Long.class),
                r.getObject("original_task_id", Long.class),
                r.getLong("shift_id"),
                r.getLong("floor_area_id"),
                instant(r, "planned_at"),
                instant(r, "window_from"),
                instant(r, "window_to"),
                Importance.valueOf(r.getString("importance")),
                Role.valueOf(r.getString("performer_role")),
                r.getObject("performer_id", Long.class),
                TaskStatus.valueOf(r.getString("status")),
                json.readValue(r.getString("data"), CareTaskData.class),
                r.getLong("created_by"),
                instant(r, "created_at"),
                r.getInt("version"),
                r.getBoolean("awaiting_remeasurement"),
                r.getString("carryover"));
    }

    public CareTask get(long id, boolean lock) {
        return jdbc.query("SELECT * FROM care_task WHERE id=?" + (lock ? " FOR UPDATE" : ""), this::row, id).stream()
                .findFirst()
                .orElseThrow(NotFoundException::new);
    }

    public List<CareTask> inShift(long id) {
        return jdbc.query("SELECT * FROM care_task WHERE shift_id=? ORDER BY planned_at,id", this::row, id);
    }

    public List<CareTask> checklist(long shiftId, long floor, long staffId, Instant from) {
        return jdbc.query(
                "SELECT * FROM care_task WHERE status<>'DRAFT' AND floor_area_id=? AND ((planned_at>=? AND shift_id=?) OR carryover IS NOT NULL) AND (performer_id=? OR (performer_id IS NULL AND status IN('NOT_YET_DUE','DUE','OVERDUE'))) ORDER BY (status='OVERDUE') DESC,planned_at,id",
                this::row,
                floor,
                local(from),
                shiftId,
                staffId);
    }

    /** Q-475: việc vai trò Nhân viên chăm sóc của các người cao tuổi trong ca, để Điều dưỡng phụ trách thấy và ghi thay. */
    public List<CareTask> caregiverTasks(long shiftId, java.util.Collection<Long> residentIds) {
        if (residentIds.isEmpty()) return List.of();
        var args = new java.util.ArrayList<Object>();
        args.add(shiftId);
        args.addAll(residentIds);
        return jdbc.query(
                "SELECT * FROM care_task WHERE status<>'DRAFT' AND shift_id=? AND performer_role='CAREGIVER' AND resident_id IN ("
                        + String.join(",", Collections.nCopies(residentIds.size(), "?"))
                        + ") ORDER BY (status='OVERDUE') DESC,planned_at,id",
                this::row,
                args.toArray());
    }

    public CareTask claim(CareTask task, long staffId) {
        int updated = jdbc.update(
                "UPDATE care_task SET performer_id=?,version=version+1 WHERE id=? AND version=? AND status IN('NOT_YET_DUE','DUE','OVERDUE')",
                staffId,
                task.id(),
                task.version());
        if (updated != 1)
            throw new com.eldercare.backend.common.error.BusinessException(
                    org.springframework.http.HttpStatus.CONFLICT, "CARE_TASK_CLOSED", "Công việc đã thay đổi");
        return get(task.id(), false);
    }

    public List<CareTask> notYetDueFrom(long resident, Instant at) {
        return jdbc.query(
                "SELECT * FROM care_task WHERE resident_id=? AND status='NOT_YET_DUE' AND planned_at>=? ORDER BY id",
                this::row,
                resident,
                local(at));
    }

    /** FR-020a: công việc đã Hủy vì vắng mặt, dự kiến sau mốc. */
    public List<CareTask> cancelledForAbsenceAfter(long resident, Instant at) {
        return jdbc.query(
                "SELECT * FROM care_task WHERE resident_id=? AND status='CANCELLED' AND closure_rule='ABSENCE_CANCELLED' AND planned_at>? ORDER BY planned_at,id",
                this::row,
                resident,
                local(at));
    }

    /** T059: công việc có thời điểm dự kiến trong [from, to) theo phạm vi dữ liệu của người xem 016. */
    public List<CareTask> inRange(
            com.eldercare.backend.administration.account.api.dto.ScopeFilter scope, Instant from, Instant to) {
        var args = new ArrayList<Object>(List.of(local(from), local(to)));
        String sql = "SELECT * FROM care_task WHERE status<>'DRAFT' AND planned_at>=? AND planned_at<?";
        if (!scope.facilityWide()) {
            var terms = new ArrayList<String>();
            if (!scope.floorAreaIds().isEmpty()) {
                terms.add("floor_area_id IN ("
                        + String.join(
                                ",", Collections.nCopies(scope.floorAreaIds().size(), "?")) + ")");
                args.addAll(scope.floorAreaIds());
            }
            if (!scope.residentIds().isEmpty()) {
                terms.add("resident_id IN ("
                        + String.join(
                                ",", Collections.nCopies(scope.residentIds().size(), "?")) + ")");
                args.addAll(scope.residentIds());
            }
            if (terms.isEmpty()) return List.of();
            sql += " AND (" + String.join(" OR ", terms) + ")";
        }
        return jdbc.query(sql + " ORDER BY planned_at,id", this::row, args.toArray());
    }

    public List<CareTask> forSource(SourceType type, long id) {
        return jdbc.query(
                "SELECT * FROM care_task WHERE basis_type=? AND basis_id=? ORDER BY id", this::row, type.name(), id);
    }

    public Set<Long> sourcesWithOpenTask(Set<SourceType> types, Collection<Long> sourceIds) {
        var args = new ArrayList<Object>(types.stream().map(Enum::name).toList());
        args.addAll(sourceIds);
        return new HashSet<>(jdbc.queryForList(
                "SELECT DISTINCT basis_id FROM care_task WHERE status IN('NOT_YET_DUE','DUE','OVERDUE') AND basis_type IN ("
                        + String.join(",", Collections.nCopies(types.size(), "?")) + ") AND basis_id IN ("
                        + String.join(",", Collections.nCopies(sourceIds.size(), "?")) + ")",
                Long.class,
                args.toArray()));
    }

    public List<CareTask> waiting(Instant now) {
        return jdbc.query(
                "SELECT * FROM care_task WHERE status IN('NOT_YET_DUE','DUE','OVERDUE') AND window_from<=? ORDER BY resident_id,id",
                this::row,
                local(now));
    }

    public boolean duplicate(CareTask t) {
        if (t.basisType() == SourceType.AD_HOC
                || t.basisType() == SourceType.AD_HOC_RECORDING
                || t.basisType() == SourceType.REWORK) return false;
        boolean special = t.basisType() == SourceType.SHIFT_START_CHECK || t.basisType() == SourceType.SUPERVISION;
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM care_task WHERE status<>'CANCELLED' AND basis_type=? AND "
                        + (special ? "shift_id=? AND performer_id=?" : "basis_id=? AND resident_id=? AND planned_at=?")
                        + ")",
                Boolean.class,
                special
                        ? new Object[] {t.basisType().name(), t.shiftId(), t.performerId()}
                        : new Object[] {t.basisType().name(), t.basisId(), t.residentId(), local(t.plannedAt())}));
    }

    public Instant overdueAt(long id) {
        return jdbc.queryForObject(
                "SELECT overdue_at FROM care_task WHERE id=?", (r, i) -> instant(r, "overdue_at"), id);
    }

    /** Điều kiện WHERE của lịch sử theo bộ lọc và phạm vi; null khi phạm vi không có tầng, người cao tuổi nào. */
    private String historyWhere(
            CareTaskHistoryFilter filter,
            com.eldercare.backend.administration.account.api.dto.ScopeFilter scope,
            List<Object> args) {
        var terms = new ArrayList<String>();
        if (filter.floor() != null) {
            terms.add("floor_area_id=?");
            args.add(filter.floor());
        }
        if (filter.resident() != null) {
            terms.add("resident_id=?");
            args.add(filter.resident());
        }
        if (filter.taskType() != null) {
            terms.add("task_type_id=?");
            args.add(filter.taskType());
        }
        if (filter.performer() != null) {
            terms.add("performer_id=?");
            args.add(filter.performer());
        }
        if (!scope.facilityWide()) {
            var any = new ArrayList<String>();
            if (!scope.floorAreaIds().isEmpty()) {
                any.add("floor_area_id IN ("
                        + String.join(
                                ",", Collections.nCopies(scope.floorAreaIds().size(), "?")) + ")");
                args.addAll(scope.floorAreaIds());
            }
            if (!scope.residentIds().isEmpty()) {
                any.add("resident_id IN ("
                        + String.join(
                                ",", Collections.nCopies(scope.residentIds().size(), "?")) + ")");
                args.addAll(scope.residentIds());
            }
            if (any.isEmpty()) return null;
            terms.add("(" + String.join(" OR ", any) + ")");
        }
        return terms.isEmpty() ? "" : " WHERE " + String.join(" AND ", terms);
    }

    /** Lịch sử công việc đã lập, không theo ca: việc lập gần nhất trước, phân trang. */
    public List<CareTask> history(
            CareTaskHistoryFilter filter,
            com.eldercare.backend.administration.account.api.dto.ScopeFilter scope,
            int offset,
            int limit) {
        var args = new ArrayList<Object>();
        var where = historyWhere(filter, scope, args);
        if (where == null) return List.of();
        args.add(limit);
        args.add(offset);
        return jdbc.query(
                "SELECT * FROM care_task" + where + " ORDER BY id DESC LIMIT ? OFFSET ?", this::row, args.toArray());
    }

    public long historyCount(
            CareTaskHistoryFilter filter, com.eldercare.backend.administration.account.api.dto.ScopeFilter scope) {
        var args = new ArrayList<Object>();
        var where = historyWhere(filter, scope, args);
        if (where == null) return 0;
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM care_task" + where, Long.class, args.toArray());
        return count == null ? 0 : count;
    }

    public List<CareTask> overdue(Long floor, com.eldercare.backend.administration.account.api.dto.ScopeFilter scope) {
        var args = new ArrayList<Object>();
        String sql = "SELECT * FROM care_task WHERE status='OVERDUE'";
        if (floor != null) {
            sql += " AND floor_area_id=?";
            args.add(floor);
        }
        if (!scope.facilityWide()) {
            var terms = new ArrayList<String>();
            if (!scope.floorAreaIds().isEmpty()) {
                terms.add("floor_area_id IN ("
                        + String.join(
                                ",", Collections.nCopies(scope.floorAreaIds().size(), "?")) + ")");
                args.addAll(scope.floorAreaIds());
            }
            if (!scope.residentIds().isEmpty()) {
                terms.add("resident_id IN ("
                        + String.join(
                                ",", Collections.nCopies(scope.residentIds().size(), "?")) + ")");
                args.addAll(scope.residentIds());
            }
            if (terms.isEmpty()) return List.of();
            sql += " AND (" + String.join(" OR ", terms) + ")";
        }
        return jdbc.query(sql + " ORDER BY planned_at,id", this::row, args.toArray());
    }

    /** Q-467: công việc chưa đóng của người làm trong một ca. */
    public List<CareTask> openOfPerformerInShift(long shiftId, long staffId) {
        return jdbc.query(
                "SELECT * FROM care_task WHERE shift_id=? AND performer_id=? AND status IN('NOT_YET_DUE','DUE','OVERDUE') ORDER BY planned_at,id",
                this::row,
                shiftId,
                staffId);
    }

    public List<CareTask> openOfPerformer(long staffId) {
        return jdbc.query(
                "SELECT * FROM care_task WHERE performer_id=? AND status IN('NOT_YET_DUE','DUE','OVERDUE') ORDER BY id",
                this::row,
                staffId);
    }

    /** FR-048: công việc của người cao tuổi có thời điểm dự kiến trong [from, to). */
    public List<CareTask> ofResidentBetween(long residentId, Instant from, Instant to) {
        return jdbc.query(
                "SELECT * FROM care_task WHERE status<>'DRAFT' AND resident_id=? AND planned_at>=? AND planned_at<? ORDER BY planned_at,id",
                this::row,
                residentId,
                local(from),
                local(to));
    }

    public List<CareTask> openOfResident(long residentId) {
        return jdbc.query(
                "SELECT * FROM care_task WHERE resident_id=? AND status IN('NOT_YET_DUE','DUE','OVERDUE') ORDER BY id",
                this::row,
                residentId);
    }

    /** Đổi tầng/khu, ca, người thực hiện của công việc chưa đóng; giữ dấu tồn và giờ dự kiến. */
    public CareTask relocate(CareTask task, long floorAreaId, long shiftId, Long performer) {
        int updated = jdbc.update(
                "UPDATE care_task SET floor_area_id=?,shift_id=?,performer_id=?,version=version+1 WHERE id=? AND version=? AND status IN('NOT_YET_DUE','DUE','OVERDUE')",
                floorAreaId,
                shiftId,
                performer,
                task.id(),
                task.version());
        if (updated != 1)
            throw new com.eldercare.backend.common.error.BusinessException(
                    org.springframework.http.HttpStatus.CONFLICT, "CARE_TASK_CLOSED", "Công việc đã thay đổi");
        return get(task.id(), false);
    }

    public CareTask carry(CareTask task, Long shiftId, Long performer, String carryover) {
        jdbc.update(
                "UPDATE care_task SET shift_id=?,performer_id=?,carryover=?,version=version+1 WHERE id=? AND version=?",
                shiftId == null ? task.shiftId() : shiftId,
                performer,
                carryover,
                task.id(),
                task.version());
        return get(task.id(), false);
    }

    public boolean overlapsOldPlan(CareTask t) {
        if (t.planId() == null) return false;
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM care_task WHERE resident_id=? AND task_type_id=? AND plan_id<>? AND status IN('DUE','OVERDUE') AND window_from<=? AND window_to>=?)",
                Boolean.class,
                t.residentId(),
                t.taskTypeId(),
                t.planId(),
                local(t.plannedAt()),
                local(t.plannedAt())));
    }

    /** Q-453: việc Nháp của tầng có thời điểm dự kiến trong [from, to). */
    public List<CareTask> drafts(long floor, Instant from, Instant to) {
        return jdbc.query(
                "SELECT * FROM care_task WHERE status='DRAFT' AND floor_area_id=? AND planned_at>=? AND planned_at<?"
                        + " ORDER BY planned_at,resident_id,id",
                this::row,
                floor,
                local(from),
                local(to));
    }

    /** Q-453: Công bố công việc tháng, Nháp → Chưa đến hạn; bộ chạy theo giờ chuyển tiếp như mọi công việc. */
    public int publishDrafts(long floor, Instant from, Instant to) {
        return jdbc.update(
                "UPDATE care_task SET status='NOT_YET_DUE', version=version+1 WHERE status='DRAFT' AND floor_area_id=?"
                        + " AND planned_at>=? AND planned_at<?",
                floor,
                local(from),
                local(to));
    }

    /** Q-453: bỏ một việc Nháp; bảng không cho xóa dòng nên chuyển Hủy với quy tắc đóng riêng. */
    public int discardDraft(long id) {
        return jdbc.update(
                "UPDATE care_task SET status='CANCELLED', closure_rule='DRAFT_DISCARDED',"
                        + " closure_reason='Trưởng tầng bỏ khỏi công việc tháng', version=version+1"
                        + " WHERE id=? AND status='DRAFT'",
                id);
    }

    public CareTask insert(CareTask t) {
        var keys = new GeneratedKeyHolder();
        jdbc.update(
                c -> {
                    var p = c.prepareStatement(
                            "INSERT INTO care_task(resident_id,location_type,location_id,task_type_id,basis_type,basis_id,plan_id,original_task_id,shift_id,floor_area_id,planned_at,window_from,window_to,importance,performer_role,performer_id,status,data,created_by,created_at,due_at,overdue_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                            Statement.RETURN_GENERATED_KEYS);
                    Object[] args = {
                        t.residentId(),
                        t.locationType(),
                        t.locationId(),
                        t.taskTypeId(),
                        t.basisType().name(),
                        t.basisId(),
                        t.planId(),
                        t.originalTaskId(),
                        t.shiftId(),
                        t.floorAreaId(),
                        local(t.plannedAt()),
                        local(t.windowFrom()),
                        local(t.windowTo()),
                        t.importance().name(),
                        t.performerRole().name(),
                        t.performerId(),
                        t.status().name(),
                        json.writeValueAsString(t.data()),
                        t.createdBy(),
                        local(t.createdAt()),
                        t.status() != TaskStatus.NOT_YET_DUE ? local(t.createdAt()) : null,
                        t.status() == TaskStatus.OVERDUE ? local(t.createdAt()) : null
                    };
                    for (int i = 0; i < args.length; i++) p.setObject(i + 1, args[i]);
                    return p;
                },
                keys);
        return get(keys.getKey().longValue(), false);
    }

    public CareTask transition(CareTask t, TaskStatus next, Instant at, String reason, String rule) {
        jdbc.update(
                "UPDATE care_task SET status=?,version=version+1,due_at=IF(?='DUE',?,due_at),overdue_at=IF(?='OVERDUE',?,overdue_at),closed_at=IF(? IN('CANCELLED','NOT_PERFORMED','COMPLETED','COMPLETED_LATE'),?,closed_at),closure_reason=?,closure_rule=? WHERE id=? AND version=?",
                next.name(),
                next.name(),
                local(at),
                next.name(),
                local(at),
                next.name(),
                local(at),
                reason,
                rule,
                t.id(),
                t.version());
        return get(t.id(), false);
    }

    public CareTaskClosure closure(long id) {
        return jdbc.queryForObject(
                "SELECT closure_reason,closure_rule,closed_at FROM care_task WHERE id=?",
                (rs, index) -> new CareTaskClosure(
                        rs.getString("closure_reason"), rs.getString("closure_rule"), instant(rs, "closed_at")),
                id);
    }
}
