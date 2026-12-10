package com.eldercare.backend.staffing.internal.shift.persistence;

import com.eldercare.backend.staffing.internal.shift.domain.StaffAbsence;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PostPublicationStore {
    private final JdbcTemplate jdbc;
    private final com.eldercare.backend.staffing.internal.persistence.StaffingHistoryStore histories;

    public PostPublicationStore(
            JdbcTemplate jdbc, com.eldercare.backend.staffing.internal.persistence.StaffingHistoryStore histories) {
        this.jdbc = jdbc;
        this.histories = histories;
    }

    public Optional<StaffAbsence> absence(long id) {
        return jdbc
                .query(
                        "SELECT * FROM shift_staff WHERE id=? AND absent_at IS NOT NULL",
                        (r, i) -> new StaffAbsence(
                                r.getLong("id"),
                                r.getLong("shift_id"),
                                r.getLong("staff_id"),
                                r.getObject("absence_recorded_by", Long.class),
                                r.getObject("absent_at", LocalDateTime.class).toInstant(ZoneOffset.UTC)),
                        id)
                .stream()
                .findFirst();
    }

    public long memberId(long shift, long staff) {
        return jdbc.queryForObject(
                "SELECT id FROM shift_staff WHERE shift_id=? AND staff_id=?", Long.class, shift, staff);
    }

    public void add(long shift, long staff, Instant at, String entry, String reason) {
        jdbc.update(
                "INSERT INTO shift_staff(shift_id,staff_id,added_at,entry_basis,addition_reason) VALUES (?,?,?,?,?)",
                shift,
                staff,
                ShiftStore.sql(at),
                entry,
                reason);
        bump(shift);
    }

    /** Q-513: nhân viên thêm vào ca toàn viện bằng import là Bác sĩ trực. */
    public void markDoctor(long shift, long staff) {
        jdbc.update("UPDATE shift_staff SET on_duty_doctor=TRUE WHERE shift_id=? AND staff_id=?", shift, staff);
    }

    public void absent(long shift, long staff, Instant at, String reason, long actor) {
        jdbc.update(
                "UPDATE shift_staff SET absent_at=?,absence_reason=?,absence_recorded_by=? WHERE shift_id=? AND staff_id=?",
                ShiftStore.sql(at),
                reason,
                actor,
                shift,
                staff);
        bump(shift);
    }

    public void changeLead(long shift, Long staff, Instant at, String basis, long actor, String reason) {
        histories.closeShiftLeadClamped(shift, at, null);
        jdbc.update(
                "UPDATE work_shift SET lead_staff_id=?,missing_lead=?,version=version+1 WHERE id=?",
                staff,
                staff == null,
                shift);
        if (staff != null) histories.addShiftLead(shift, staff, at, basis, actor, reason);
    }

    public Optional<Long> reassignDraft(long shift, long staff) {
        var ids = jdbc.queryForList(
                "SELECT id FROM shift_handover WHERE shift_id=? AND status IN ('DRAFT','FEEDBACK') FOR UPDATE",
                Long.class,
                shift);
        if (ids.isEmpty()) return Optional.empty();
        long id = ids.getFirst();
        jdbc.update("UPDATE shift_handover SET handover_staff_id=?,version=version+1 WHERE id=?", staff, id);
        return Optional.of(id);
    }

    public void cancel(long shift, String reason, Instant at) {
        histories.closeShiftLeadClamped(shift, at, null);
        jdbc.update(
                "UPDATE work_shift SET status='CANCELLED',cancellation_reason=?,version=version+1 WHERE id=?",
                reason,
                shift);
    }

    public void leave(long shift, long staff, Instant at, String basis, Long leaveRequest) {
        jdbc.update(
                "UPDATE shift_staff SET left_at=?,departure_basis=?,approved_leave_request_id=? WHERE shift_id=? AND staff_id=?",
                ShiftStore.sql(at),
                basis,
                leaveRequest,
                shift,
                staff);
        bump(shift);
    }

    private void bump(long shift) {
        jdbc.update("UPDATE work_shift SET version=version+1 WHERE id=?", shift);
    }
}
