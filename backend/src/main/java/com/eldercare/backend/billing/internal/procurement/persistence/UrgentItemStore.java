package com.eldercare.backend.billing.internal.procurement.persistence;

import com.eldercare.backend.billing.internal.procurement.domain.UrgentItem;
import com.eldercare.backend.common.time.BusinessTime;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** 019 FR-008e (Q-464): đọc, ghi {@code procurement_urgent_item}; tên không trùng trong một bộ phận do ràng buộc UNIQUE. */
@Repository
public class UrgentItemStore {
    private static final String COLUMNS = "id, department_id, name, type, max_amount, note, status, version";

    private final JdbcTemplate jdbc;

    public UrgentItemStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long insert(
            long departmentId,
            String name,
            UrgentItem.Type type,
            long maxAmount,
            String note,
            long staffId,
            Instant at) {
        var keys = new GeneratedKeyHolder();
        jdbc.update(
                connection -> {
                    PreparedStatement ps = connection.prepareStatement(
                            "INSERT INTO procurement_urgent_item (department_id, name, type, max_amount, note, status,"
                                    + " created_at, created_by_staff_id, updated_at, updated_by_staff_id)"
                                    + " VALUES (?, ?, ?, ?, ?, 'ACTIVE', ?, ?, ?, ?)",
                            Statement.RETURN_GENERATED_KEYS);
                    ps.setLong(1, departmentId);
                    ps.setString(2, name);
                    ps.setString(3, type.name());
                    ps.setLong(4, maxAmount);
                    ps.setString(5, note);
                    ps.setObject(6, local(at));
                    ps.setLong(7, staffId);
                    ps.setObject(8, local(at));
                    ps.setLong(9, staffId);
                    return ps;
                },
                keys);
        return keys.getKey().longValue();
    }

    public void update(
            long id, String name, UrgentItem.Type type, long maxAmount, String note, long staffId, Instant at) {
        jdbc.update(
                "UPDATE procurement_urgent_item SET name = ?, type = ?, max_amount = ?, note = ?, updated_at = ?,"
                        + " updated_by_staff_id = ?, version = version + 1 WHERE id = ?",
                name,
                type.name(),
                maxAmount,
                note,
                local(at),
                staffId,
                id);
    }

    public void setStatus(long id, UrgentItem.Status status, long staffId, Instant at) {
        jdbc.update(
                "UPDATE procurement_urgent_item SET status = ?, updated_at = ?, updated_by_staff_id = ?,"
                        + " version = version + 1 WHERE id = ?",
                status.name(),
                local(at),
                staffId,
                id);
    }

    public Optional<UrgentItem> find(long id) {
        return jdbc.query("SELECT " + COLUMNS + " FROM procurement_urgent_item WHERE id = ?", this::row, id).stream()
                .findFirst();
    }

    public Optional<UrgentItem> lock(long id) {
        return jdbc
                .query("SELECT " + COLUMNS + " FROM procurement_urgent_item WHERE id = ? FOR UPDATE", this::row, id)
                .stream()
                .findFirst();
    }

    /** {@code departmentIds} null là mọi bộ phận. */
    public List<UrgentItem> list(Set<Long> departmentIds, Long departmentId, UrgentItem.Status status) {
        var sql = new StringBuilder("SELECT " + COLUMNS + " FROM procurement_urgent_item WHERE 1 = 1");
        var args = new ArrayList<Object>();
        if (departmentIds != null) {
            sql.append(
                    departmentIds.isEmpty()
                            ? " AND 1 = 0"
                            : " AND department_id IN ("
                                    + String.join(",", Collections.nCopies(departmentIds.size(), "?")) + ")");
            args.addAll(departmentIds);
        }
        if (departmentId != null) {
            sql.append(" AND department_id = ?");
            args.add(departmentId);
        }
        if (status != null) {
            sql.append(" AND status = ?");
            args.add(status.name());
        }
        sql.append(" ORDER BY department_id, name, id");
        return jdbc.query(sql.toString(), this::row, args.toArray());
    }

    private UrgentItem row(ResultSet rs, int n) throws SQLException {
        return new UrgentItem(
                rs.getLong("id"),
                rs.getLong("department_id"),
                rs.getString("name"),
                UrgentItem.Type.valueOf(rs.getString("type")),
                rs.getLong("max_amount"),
                rs.getString("note"),
                UrgentItem.Status.valueOf(rs.getString("status")),
                rs.getInt("version"));
    }

    private static LocalDateTime local(Instant at) {
        return LocalDateTime.ofInstant(at, BusinessTime.ZONE);
    }
}
