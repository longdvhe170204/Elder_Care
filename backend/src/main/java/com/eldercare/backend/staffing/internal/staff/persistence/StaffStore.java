package com.eldercare.backend.staffing.internal.staff.persistence;

import com.eldercare.backend.staffing.internal.staff.domain.StaffInput;
import com.eldercare.backend.staffing.internal.staff.domain.StaffProfile;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Chỉ đọc/ghi bảng M09; dịch vụ chịu trách nhiệm kiểm quyền và ghi nhật ký. */
@Repository
public class StaffStore {
    private final JdbcTemplate jdbc;
    private final com.eldercare.backend.staffing.internal.persistence.StaffingCatalogStore catalogs;
    private final com.eldercare.backend.staffing.internal.persistence.StaffingRecordStore records;

    public StaffStore(
            JdbcTemplate jdbc,
            com.eldercare.backend.staffing.internal.persistence.StaffingCatalogStore catalogs,
            com.eldercare.backend.staffing.internal.persistence.StaffingRecordStore records) {
        this.jdbc = jdbc;
        this.catalogs = catalogs;
        this.records = records;
    }

    private static final String SELECT =
            "SELECT s.*, (SELECT d.department_id FROM staff_department d WHERE d.staff_id=s.id AND d.ends_at IS NULL) department_id FROM staff_profile s";

    public Optional<StaffProfile> find(long id) {
        return jdbc.query(SELECT + " WHERE s.id=?", this::map, id).stream().findFirst();
    }

    public Map<Long, Long> workFloors(Collection<Long> ids) {
        Map<Long, Long> floors = new HashMap<>();
        if (ids.isEmpty()) return floors;
        jdbc.query(
                "SELECT id, work_floor_id FROM staff_profile WHERE work_floor_id IS NOT NULL AND id IN ("
                        + String.join(",", Collections.nCopies(ids.size(), "?")) + ")",
                (org.springframework.jdbc.core.RowCallbackHandler) rs -> floors.put(rs.getLong(1), rs.getLong(2)),
                ids.toArray());
        return floors;
    }

    public Map<Long, String> fullNames(Collection<Long> ids) {
        Map<Long, String> names = new HashMap<>();
        if (ids.isEmpty()) return names;
        jdbc.query(
                "SELECT id, full_name FROM staff_profile WHERE id IN ("
                        + String.join(",", Collections.nCopies(ids.size(), "?")) + ")",
                (org.springframework.jdbc.core.RowCallbackHandler) rs -> names.put(rs.getLong(1), rs.getString(2)),
                ids.toArray());
        return names;
    }

    public StaffProfile lock(long id) {
        return jdbc.query(SELECT + " WHERE s.id=? FOR UPDATE", this::map, id).stream()
                .findFirst()
                .orElseThrow(com.eldercare.backend.common.error.NotFoundException::new);
    }

    /** Id hồ sơ có số (chỉ giữ chữ số) bằng một trong {@code digitForms} (002 FR-052a). */
    public List<Long> idsWithPhoneDigits(List<String> digitForms) {
        return jdbc.queryForList(
                "SELECT id FROM staff_profile WHERE REGEXP_REPLACE(phone_number,'[^0-9]','') IN ("
                        + String.join(",", Collections.nCopies(digitForms.size(), "?")) + ") ORDER BY id",
                Long.class,
                digitForms.toArray());
    }

    public List<StaffProfile> all() {
        return jdbc.query(SELECT + " ORDER BY s.id", this::map);
    }

    public long insert(StaffInput input, Long actor, Instant at) {
        var key = new GeneratedKeyHolder();
        jdbc.update(
                c -> {
                    var ps = c.prepareStatement(
                            "INSERT INTO staff_profile(full_name,position,specialty,start_date,phone_number,normalized_phone,email,created_at,created_by,work_floor_id) VALUES(?,?,?,?,?,?,?,?,?,?)",
                            Statement.RETURN_GENERATED_KEYS);
                    ps.setString(1, input.fullName().strip());
                    ps.setString(2, input.position().strip());
                    ps.setString(3, input.specialty());
                    ps.setObject(4, input.startDate());
                    ps.setString(5, input.phoneNumber());
                    ps.setString(6, normalize(input.phoneNumber()));
                    ps.setString(7, input.email());
                    ps.setObject(8, LocalDateTime.ofInstant(at, ZoneOffset.UTC));
                    ps.setObject(9, actor);
                    ps.setObject(10, input.workFloorId());
                    return ps;
                },
                key);
        long id = key.getKey().longValue();
        if (input.departmentId() != null)
            jdbc.update(
                    "INSERT INTO staff_department(staff_id,department_id,starts_at,actor_id,reason) VALUES (?,?,?,?,?)",
                    id,
                    catalogs.requireDepartment(input.departmentId(), false).id(),
                    LocalDateTime.ofInstant(at, ZoneOffset.UTC),
                    actor,
                    "Lập hồ sơ nhân viên");
        return id;
    }

    public void update(long id, StaffInput input) {
        jdbc.update(
                "UPDATE staff_profile SET full_name=?,position=?,specialty=?,start_date=?,phone_number=?,normalized_phone=?,email=?,work_floor_id=?,version=version+1 WHERE id=?",
                input.fullName().strip(),
                input.position().strip(),
                input.specialty(),
                input.startDate(),
                input.phoneNumber(),
                normalize(input.phoneNumber()),
                input.email(),
                input.workFloorId(),
                id);
    }

    private static String normalize(String value) {
        if (value == null) return null;
        String digits = value.replaceAll("[\\s.\\-]", "");
        // Khóa tra cứu chỉ chứa chữ số; giữ nguyên liên hệ gốc khi không chuẩn hoá được.
        return digits.matches("[0-9]{1,15}") ? digits : null;
    }

    private StaffProfile map(ResultSet r, int row) throws SQLException {
        return new StaffProfile(
                r.getLong("id"),
                r.getString("full_name"),
                r.getString("position"),
                r.getString("specialty"),
                r.getObject("start_date", LocalDate.class),
                r.getString("phone_number"),
                r.getString("email"),
                r.getString("status"),
                r.getObject("account_id", Long.class),
                r.getString("source"),
                records.importLogicalId(r.getObject("import_batch_id", Long.class)),
                catalogs.departmentLogicalId(r.getObject("department_id", Long.class)),
                r.getObject("work_floor_id", Long.class),
                r.getInt("version"));
    }

    public List<Long> idsByAccount(long accountId) {
        return jdbc.queryForList("SELECT id FROM staff_profile WHERE account_id=?", Long.class, accountId);
    }

    public int lockDepartmentCount(long departmentId) {
        catalogs.requireDepartment(departmentId, true);
        return 1;
    }

    public int activeDepartmentCount(long departmentId) {
        return catalogs.department(departmentId)
                        .filter(r -> r.status() == com.eldercare.backend.common.data.CatalogStatus.ACTIVE)
                        .isPresent()
                ? 1
                : 0;
    }

    public void changeDepartment(long staffId, long departmentId, Instant at, long actorId, String reason) {
        var sqlAt = LocalDateTime.ofInstant(at, ZoneOffset.UTC);
        jdbc.update("UPDATE staff_department SET ends_at=? WHERE staff_id=? AND ends_at IS NULL", sqlAt, staffId);
        jdbc.update(
                "INSERT INTO staff_department(staff_id,department_id,starts_at,actor_id,reason) VALUES (?,?,?,?,?)",
                staffId,
                catalogs.requireDepartment(departmentId, false).id(),
                sqlAt,
                actorId,
                reason);
        jdbc.update("UPDATE staff_profile SET version=version+1 WHERE id=?", staffId);
    }
}
