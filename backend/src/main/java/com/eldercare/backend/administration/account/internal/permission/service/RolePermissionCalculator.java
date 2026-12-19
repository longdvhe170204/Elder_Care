package com.eldercare.backend.administration.account.internal.permission.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.internal.permission.domain.RoleGrant;
import com.eldercare.backend.administration.account.internal.permission.domain.RolePermissionRules;
import com.eldercare.backend.administration.account.internal.permission.persistence.PermissionReads;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Quyền vai trò của một tài khoản (002 research A-05; FR-025, FR-026a, BR-M15-18), theo thứ tự:
 *
 * <ol>
 *   <li>với từng vai trò đang gán: ma trận trừ thu hẹp theo vai trò;
 *   <li>hợp các vai trò; cùng khóa thì gộp phương án (toàn viện thắng);
 *   <li>trừ thu hẹp theo tài khoản;
 *   <li>cộng quyền gán thêm (chỉ Duyệt kế hoạch chăm sóc, theo phân công như Điều dưỡng, FR-024), chỉ khi tài khoản
 *       đang có vai trò Điều dưỡng.
 * </ol>
 *
 * <p>Thứ tự ở {@link RolePermissionRules}; dòng đọc ở {@link PermissionReads}, tính được tại thời điểm quá khứ. Điều
 * kiện chú thích, nhiệm vụ, phạm vi dữ liệu, pháp lý tính ở {@code PermissionApi} (research A-10).
 */
@Component
public class RolePermissionCalculator {

    private final PermissionReads reads;
    private final RoleCatalog roles;
    private final BusinessTime time;
    private static final String CHECKED_IN_REQUEST = RolePermissionCalculator.class.getName() + ".checked";

    private final Map<CacheKey, Cached> cache = new ConcurrentHashMap<>();

    RolePermissionCalculator(PermissionReads reads, RoleCatalog roles, BusinessTime time) {
        this.reads = reads;
        this.roles = roles;
        this.time = time;
    }

    /**
     * Quyền hiện hành, có bộ đệm trong tiến trình theo {@code (account_id, account.permission_version, tổng số phiên bản
     * quyền của các vai trò đang gán)}: lệnh đổi quyền tăng số phiên bản nên yêu cầu kế tiếp tính lại (FR-027).
     */
    public Map<PermissionKey, Set<RoleGrant>> current(long accountId) {
        return current(accountId, null);
    }

    /**
     * Quyền hiện hành của người dùng, chỉ từ vai trò thuộc cổng của phiên (Q-462): cổng người thân chỉ vai trò Người
     * thân, cổng nhân viên mọi vai trò trừ Người thân; quyền nhân viên không lọt sang cổng người thân và ngược lại.
     */
    public Map<PermissionKey, Set<RoleGrant>> current(CurrentUser user) {
        return current(user.accountId(), portal(user));
    }

    /** Như {@link #at(long, Instant)}, chỉ vai trò thuộc cổng của phiên (Q-462). */
    public Map<PermissionKey, Set<RoleGrant>> at(CurrentUser user, Instant at) {
        return at(user.accountId(), at, portal(user));
    }

    private Map<PermissionKey, Set<RoleGrant>> current(long accountId, AccountType portal) {
        CacheKey key = new CacheKey(accountId, portal);
        Map<CacheKey, Map<PermissionKey, Set<RoleGrant>>> checked = checkedInReadRequest();
        if (checked != null && checked.containsKey(key)) {
            return checked.get(key);
        }
        Versions versions =
                new Versions(reads.accountPermissionVersion(accountId), roles.versionSum(reads.openRoles(accountId)));
        Cached cached = cache.get(key);
        Map<PermissionKey, Set<RoleGrant>> permissions;
        if (cached != null && cached.versions().equals(versions)) {
            permissions = cached.permissions();
        } else {
            permissions = at(accountId, time.now(), portal);
            cache.put(key, new Cached(versions, permissions));
        }
        if (checked != null) {
            checked.put(key, permissions);
        }
        return permissions;
    }

    /**
     * Quyền đã kiểm số phiên bản trong yêu cầu GET đang chạy: yêu cầu đọc không đổi quyền, nên chỉ kiểm một lần dù danh
     * sách kiểm quyền từng dòng (đo 2026-12-02: {@code GET /residents} 362 lần kiểm). Lệnh ghi, job: kiểm mỗi lần như cũ.
     */
    @SuppressWarnings("unchecked")
    private static Map<CacheKey, Map<PermissionKey, Set<RoleGrant>>> checkedInReadRequest() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes request)
                || !"GET".equals(request.getRequest().getMethod())) {
            return null;
        }
        Object checked = request.getAttribute(CHECKED_IN_REQUEST, RequestAttributes.SCOPE_REQUEST);
        if (checked == null) {
            checked = new HashMap<CacheKey, Map<PermissionKey, Set<RoleGrant>>>();
            request.setAttribute(CHECKED_IN_REQUEST, checked, RequestAttributes.SCOPE_REQUEST);
        }
        return (Map<CacheKey, Map<PermissionKey, Set<RoleGrant>>>) checked;
    }

    /** Quyền tại thời điểm {@code at}, không qua bộ đệm (FR-026a). */
    public Map<PermissionKey, Set<RoleGrant>> at(long accountId, Instant at) {
        return at(accountId, at, null);
    }

    private Map<PermissionKey, Set<RoleGrant>> at(long accountId, Instant at, AccountType portal) {
        Map<String, Map<PermissionKey, Set<RoleGrant>>> byRole = reads.matrixOfAssignedRoles(accountId, at);
        if (portal != null) {
            byRole = byRole.entrySet().stream()
                    .filter(e -> inPortal(e.getKey(), portal))
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        }
        Set<PermissionKey> extra = new java.util.HashSet<>();
        if (portal != AccountType.FAMILY_MEMBER) {
            extra.addAll(reads.nurseGrants(accountId, at));
            if (byRole.containsKey("AC-02") || byRole.containsKey("AC-04")) {
                extra.addAll(reads.delegated(accountId, at));
            }
        }
        return RolePermissionRules.combine(
                byRole, reads.roleRestrictionRules(accountId, at), reads.accountRestrictionRules(accountId, at), extra);
    }

    /** Cổng lọc vai trò của phiên; người cao tuổi và Bộ lập lịch không lọc. */
    private static AccountType portal(CurrentUser user) {
        return user.isScheduler() || user.type() == AccountType.RESIDENT ? null : user.type();
    }

    private static boolean inPortal(String roleCode, AccountType portal) {
        boolean family = Role.FAMILY_MEMBER.code().equals(roleCode);
        return portal == AccountType.FAMILY_MEMBER ? family : !family;
    }

    /**
     * Quyền tối đa (ma trận) và quyền hiện hành của một vai trò sau thu hẹp theo vai trò, tại {@code at} (002 T076;
     * {@code GET /roles/{code}/permissions}, FR-018, FR-020).
     */
    public RolePermissions ofRole(String role, Instant at) {
        Map<PermissionKey, Set<RoleGrant>> matrix = reads.matrixOfRole(role);
        return new RolePermissions(
                Map.copyOf(matrix),
                Map.copyOf(RolePermissionRules.ofRole(matrix, reads.restrictionRulesOfRole(role, at))));
    }

    /** Ma trận và quyền sau thu hẹp của một vai trò. */
    public record RolePermissions(
            Map<PermissionKey, Set<RoleGrant>> maximum, Map<PermissionKey, Set<RoleGrant>> current) {}

    private record Versions(long account, long roles) {}

    private record CacheKey(long accountId, AccountType portal) {}

    private record Cached(Versions versions, Map<PermissionKey, Set<RoleGrant>> permissions) {}
}
