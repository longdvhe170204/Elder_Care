package com.eldercare.backend.staffing.internal.handover.persistence;

import com.eldercare.backend.common.data.ReminderMarkers;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverGiven;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverGiven.Approval;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverGiven.Details;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

/**
 * Q-467: gói bàn giao việc còn lại lưu trên {@code reminder_marker} (chỉ thêm dòng, Q-448 không thêm bảng). Một dòng
 * {@code GIVEN:<shiftId>:<millis>} mỗi lần giao; nhận, hủy thêm dòng {@code RECEIVED:…}, {@code CANCELLED:…} cùng hậu tố.
 */
@Repository
public class PersonalHandoverStore {
    public static final String KIND = "PERSONAL_HANDOVER";
    private static final String ENTITY = "STAFF";

    private static final String OPEN = " AND NOT EXISTS (SELECT 1 FROM reminder_marker c WHERE c.kind = g.kind"
            + " AND c.entity_type = g.entity_type AND c.entity_id = g.entity_id"
            + " AND c.marker IN (CONCAT('RECEIVED:', SUBSTRING(g.marker, 7)), CONCAT('CANCELLED:', SUBSTRING(g.marker, 7))))";

    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final ReminderMarkers markers;

    public PersonalHandoverStore(JdbcTemplate jdbc, JsonMapper json, ReminderMarkers markers) {
        this.jdbc = jdbc;
        this.json = json;
        this.markers = markers;
    }

    public PersonalHandoverGiven give(long staffId, long shiftId, Instant at, Details details) {
        long millis = at.toEpochMilli();
        // Cùng mili giây với gói vừa hủy (bấm lại rất nhanh, đồng hồ giả lập): lấy mốc kế tiếp để dòng mới không bị bỏ.
        while (!markers.mark(KIND, ENTITY, staffId, "GIVEN:" + shiftId + ":" + millis, details)) millis++;
        return new PersonalHandoverGiven(staffId, shiftId, millis, at, details);
    }

    public void transferDose(PersonalHandoverGiven given, long resident, String key, long shift, long nurse) {
        markers.mark(
                "PERSONAL_HANDOVER_DOSE",
                "RESIDENT",
                resident,
                key + ":" + given.staffId() + ":" + given.millis(),
                Map.of("shift", shift, "nurse", nurse, "package", given.key()));
    }

    /** Chỉ xét lần nhận gần nhất và chỉ trong thời gian người nhận còn phụ trách cụ trong ca. */
    public Optional<Long> handoverNurse(long resident, String key, Instant at) {
        var t = LocalDateTime.ofInstant(at, ZoneOffset.UTC);
        return jdbc.query("""
                SELECT m.staff_id FROM (
                    SELECT details FROM reminder_marker
                    WHERE kind='PERSONAL_HANDOVER_DOSE' AND entity_type='RESIDENT' AND entity_id=?
                      AND marker LIKE ? AND marked_at<=? ORDER BY id DESC LIMIT 1
                ) r JOIN work_shift s ON s.id=JSON_EXTRACT(r.details,'$.shift')
                JOIN shift_staff m ON m.shift_id=s.id AND m.staff_id=JSON_EXTRACT(r.details,'$.nurse')
                JOIN staff_assignment a ON a.shift_id=s.id AND a.staff_id=m.staff_id
                WHERE s.status IN ('PUBLISHED','IN_PROGRESS') AND m.approved_leave_request_id IS NULL
                  AND GREATEST(s.starts_at,COALESCE(m.added_at,s.starts_at))<=?
                  AND LEAST(s.ends_at,COALESCE(m.absent_at,s.ends_at),
                      COALESCE(m.withdrawn_on_resignation_at,s.ends_at),COALESCE(m.left_at,s.ends_at))>?
                  AND a.kind='CARE' AND a.target_type='RESIDENT' AND a.target_id=?
                  AND a.status IN ('SCHEDULED','ACTIVE') AND a.starts_at<=? AND COALESCE(a.actual_end_at,a.ends_at)>?
                LIMIT 1
                """, (rs, i) -> rs.getLong(1), resident, key + ":%", t, t, t, resident, t, t).stream()
                .findFirst();
    }

    public void close(PersonalHandoverGiven given, boolean received, Map<String, Object> details) {
        markers.mark(KIND, ENTITY, given.staffId(), (received ? "RECEIVED:" : "CANCELLED:") + given.suffix(), details);
    }

    /** Q-476: quyết định chỉ thêm dòng; không đổi GIVEN và không chuyển nguồn khi duyệt. */
    public void approve(PersonalHandoverGiven given, long recipient, long actor, Instant at) {
        markers.mark(KIND, ENTITY, given.staffId(), "APPROVED:" + given.suffix(), new Approval(recipient, actor, at));
    }

    public Optional<Approval> approval(PersonalHandoverGiven given) {
        return jdbc
                .query(
                        "SELECT details FROM reminder_marker WHERE kind=? AND entity_type=? AND entity_id=? AND marker=?",
                        (rs, i) -> json.readValue(rs.getString(1), Approval.class),
                        KIND,
                        ENTITY,
                        given.staffId(),
                        "APPROVED:" + given.suffix())
                .stream()
                .findFirst();
    }

    /** Gói đang chờ của người giao trong ca. */
    public Optional<PersonalHandoverGiven> pendingOf(long staffId, long shiftId) {
        return jdbc
                .query(
                        "SELECT g.* FROM reminder_marker g WHERE g.kind = ? AND g.entity_type = ? AND g.entity_id = ?"
                                + " AND g.marker LIKE ?" + OPEN + " ORDER BY g.id DESC",
                        this::row,
                        KIND,
                        ENTITY,
                        staffId,
                        "GIVEN:" + shiftId + ":%")
                .stream()
                .findFirst();
    }

    /** Mọi gói đang chờ giao từ {@code since}. */
    public List<PersonalHandoverGiven> pending(Instant since) {
        return jdbc.query(
                "SELECT g.* FROM reminder_marker g WHERE g.kind = ? AND g.entity_type = ? AND g.marker LIKE 'GIVEN:%'"
                        + " AND g.marked_at >= ?" + OPEN + " ORDER BY g.id",
                this::row,
                KIND,
                ENTITY,
                LocalDateTime.ofInstant(since, ZoneOffset.UTC));
    }

    /**
     * Dòng GIVEN của gói; rỗng khi không có hoặc đã nhận, đã hủy. Không khóa được {@code reminder_marker} (tài khoản ứng
     * dụng chỉ thêm dòng): bên gọi khóa dòng ca của gói trước để hai lệnh nhận xếp hàng.
     */
    public Optional<PersonalHandoverGiven> open(long staffId, long shiftId, long millis) {
        var given = jdbc
                .query(
                        "SELECT g.* FROM reminder_marker g WHERE g.kind = ? AND g.entity_type = ? AND g.entity_id = ?"
                                + " AND g.marker = ?",
                        this::row,
                        KIND,
                        ENTITY,
                        staffId,
                        "GIVEN:" + shiftId + ":" + millis)
                .stream()
                .findFirst();
        return given.filter(g -> !markers.isMarked(KIND, ENTITY, staffId, "RECEIVED:" + g.suffix())
                && !markers.isMarked(KIND, ENTITY, staffId, "CANCELLED:" + g.suffix()));
    }

    private PersonalHandoverGiven row(java.sql.ResultSet rs, int i) throws java.sql.SQLException {
        String[] parts = rs.getString("marker").split(":");
        return new PersonalHandoverGiven(
                rs.getLong("entity_id"),
                Long.parseLong(parts[1]),
                Long.parseLong(parts[2]),
                rs.getObject("marked_at", LocalDateTime.class).toInstant(ZoneOffset.UTC),
                json.readValue(rs.getString("details"), Details.class));
    }
}
