package com.eldercare.backend.administration.account.internal.permission.persistence;

import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.internal.permission.domain.Delegation;
import com.eldercare.backend.administration.account.internal.permission.domain.PermissionScope;
import com.eldercare.backend.administration.account.internal.permission.domain.PermissionViews.RestrictionKind;
import com.eldercare.backend.administration.account.internal.permission.domain.PermissionViews.RestrictionRow;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Component;

/**
 * Bảng {@code permission_matrix}, dòng thu hẹp và quyền gán thêm của {@code permission_assignment} cho lệnh đổi quyền
 * (002 T075, T098; research A-05): thay đổi là đóng dòng cũ ({@code effective_to}) hoặc thêm dòng mới, không xóa. Số
 * phiên bản quyền của vai trò ở danh mục vai trò ({@code RoleCatalog}).
 */
@Component
public class PermissionChanges {

    private final JdbcTemplate jdbc;
    private final BusinessTime time;

    PermissionChanges(JdbcTemplate jdbc, BusinessTime time) {
        this.jdbc = jdbc;
        this.time = time;
    }

    /** Phạm vi của ô ma trận của các vai trò đã cho cho một khóa; rỗng khi không vai trò nào có ô này (FR-025). */
    public Set<PermissionScope> matrixScopes(Set<String> roles, PermissionKey key) {
        if (roles.isEmpty()) {
            return Set.of();
        }
        String placeholders = roles.stream().map(r -> "?").collect(Collectors.joining(", "));
        Object[] args = new Object[roles.size() + 2];
        int i = 0;
        for (String role : roles) {
            args[i++] = role;
        }
        args[i++] = key.function().name();
        args[i] = key.operation().name();
        return Set.copyOf(jdbc.query(
                "SELECT scope FROM permission_matrix WHERE role IN (" + placeholders
                        + ") AND function_code = ? AND operation = ?",
                (rs, n) -> PermissionScope.valueOf(rs.getString(1)),
                args));
    }

    public List<RestrictionRow> activeRestrictions(String role, Long accountId) {
        LocalDateTime now = now();
        return jdbc.query(
                "SELECT id, role, account_id, function_code, operation, restriction_kind, metric_group, channel"
                        + " FROM permission_assignment WHERE kind = 'RESTRICTION' AND " + target(role)
                        + " AND effective_from <= ? AND (effective_to IS NULL OR effective_to > ?) ORDER BY id",
                (rs, i) -> new RestrictionRow(
                        rs.getLong(1),
                        rs.getString(2),
                        (Long) rs.getObject(3, Long.class),
                        new PermissionKey(Function.valueOf(rs.getString(4)), Operation.valueOf(rs.getString(5))),
                        RestrictionKind.valueOf(rs.getString(6)),
                        rs.getString(7),
                        rs.getString(8)),
                role != null ? role : accountId,
                now,
                now);
    }

    public long insertRestriction(
            String role,
            Long accountId,
            PermissionKey key,
            RestrictionKind kind,
            String metricGroup,
            String channel,
            long actorId,
            String reason) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(
                con -> {
                    var ps = con.prepareStatement("""
                            INSERT INTO permission_assignment (kind, applies_to, role, account_id, function_code,
                                operation, restriction_kind, metric_group, channel, effective_from, actor_id, reason)
                            VALUES ('RESTRICTION', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """, new String[] {"id"});
                    ps.setString(1, role != null ? "ROLE" : "ACCOUNT");
                    ps.setString(2, role);
                    ps.setObject(3, accountId);
                    ps.setString(4, key.function().name());
                    ps.setString(5, key.operation().name());
                    ps.setString(6, kind.name());
                    ps.setString(7, metricGroup);
                    ps.setString(8, channel);
                    ps.setObject(9, now());
                    ps.setLong(10, actorId);
                    ps.setString(11, reason);
                    return ps;
                },
                keys);
        return keys.getKey().longValue();
    }

    /** Đóng một dòng thu hẹp đang hiệu lực (khôi phục về mức ma trận). */
    public void closeRestriction(long id) {
        jdbc.update(
                "UPDATE permission_assignment SET effective_to = ? WHERE id = ? AND kind = 'RESTRICTION'"
                        + " AND effective_to IS NULL",
                now(),
                id);
    }

    /** Quyền Duyệt kế hoạch chăm sóc gán thêm đang hiệu lực của tài khoản (FR-024). */
    public boolean hasActiveGrant(long accountId) {
        LocalDateTime now = now();
        Integer rows = jdbc.queryForObject(
                "SELECT COUNT(*) FROM permission_assignment WHERE kind = 'ADDITIONAL_GRANT' AND account_id = ?"
                        + " AND effective_from <= ?"
                        + " AND (effective_to IS NULL OR effective_to > ?)",
                Integer.class,
                accountId,
                now,
                now);
        return rows != null && rows > 0;
    }

    public void insertCarePlanApprovalGrant(long accountId, long actorId, String reason) {
        jdbc.update(
                "INSERT INTO permission_assignment (kind, applies_to, account_id, function_code, operation,"
                        + " effective_from, actor_id, reason)"
                        + " VALUES ('ADDITIONAL_GRANT', 'ACCOUNT', ?, 'CARE_PLAN', 'APPROVE', ?, ?, ?)",
                accountId,
                now(),
                actorId,
                reason);
    }

    public void replaceDelegations(long accountId, long actorId, Set<Delegation> grants) {
        LocalDateTime at = now();
        List<Long> assignments = jdbc.queryForList(
                "SELECT id FROM permission_assignment WHERE account_id = ? AND kind = 'ROLE_ASSIGNMENT'"
                        + " AND role IN ('AC-02','AC-04') AND effective_from <= ? AND effective_to IS NULL"
                        + " ORDER BY role FOR UPDATE",
                Long.class,
                accountId,
                at);
        if (assignments.isEmpty()) throw new com.eldercare.backend.common.error.NotFoundException();
        for (long id : assignments) {
            jdbc.update(
                    "UPDATE management_delegation SET effective_to = ? WHERE assignment_id = ? AND effective_to IS NULL",
                    at,
                    id);
        }
        for (Delegation grant : grants) {
            jdbc.update(
                    "INSERT INTO management_delegation (assignment_id, capability, actor_id, effective_from)"
                            + " VALUES (?, ?, ?, ?)",
                    assignments.get(0),
                    grant.name(),
                    actorId,
                    at);
        }
    }

    public void closeGrant(long accountId) {
        jdbc.update(
                "UPDATE permission_assignment SET effective_to = ? WHERE kind = 'ADDITIONAL_GRANT' AND account_id = ?"
                        + " AND effective_to IS NULL",
                now(),
                accountId);
    }

    /**
     * Tài khoản Hoạt động đang có vai trò Quản lý viện; khóa các dòng gán vai trò để hai lệnh đồng thời không cùng thấy
     * "còn người khác" (FR-012; research A-05).
     */
    public List<Long> activeManagers() {
        return jdbc.queryForList(
                "SELECT ra.account_id FROM permission_assignment ra JOIN account a ON a.id = ra.account_id"
                        + " WHERE ra.kind = 'ROLE_ASSIGNMENT' AND ra.role = 'AC-01' AND ra.effective_to IS NULL"
                        + " AND a.status = 'ACTIVE' FOR UPDATE",
                Long.class);
    }

    private static String target(String role) {
        return role != null ? "applies_to = 'ROLE' AND role = ?" : "applies_to = 'ACCOUNT' AND account_id = ?";
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(time.now(), ZoneOffset.UTC);
    }
}
