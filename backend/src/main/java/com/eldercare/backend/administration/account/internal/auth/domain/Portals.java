package com.eldercare.backend.administration.account.internal.auth.domain;

import com.eldercare.backend.administration.account.api.dto.AccessChannel;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.common.Role;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Cổng của tài khoản (Q-462, chủ dự án chốt 2026-11-29): tài khoản liên kết cả hồ sơ nhân viên và hồ sơ người thân có
 * hai cổng, người dùng chọn sau khi đăng nhập; quyền của phiên chỉ gồm vai trò của cổng đang chọn để quyền nhân viên
 * không lọt sang cổng người thân và ngược lại. Phần nào mất vai trò (nghỉ việc, hết quan hệ) thì cổng đó không còn.
 */
public final class Portals {

    private Portals() {}

    /** Cổng dùng được: nhân viên khi có hồ sơ nhân viên và vai trò nhân viên, người thân khi có hồ sơ và vai trò AC-10. */
    public static List<AccountType> available(
            AccountType type, Optional<Long> staffId, Optional<Long> familyMemberId, Set<Role> roles) {
        if (type == AccountType.RESIDENT) {
            return List.of(AccountType.RESIDENT);
        }
        boolean staffRoles = roles.stream().anyMatch(r -> r != Role.FAMILY_MEMBER);
        boolean familyRole = roles.contains(Role.FAMILY_MEMBER);
        List<AccountType> portals = new ArrayList<>();
        if (staffId.isPresent() && (staffRoles || familyMemberId.isEmpty())) {
            portals.add(AccountType.STAFF);
        }
        if (familyMemberId.isPresent() && (familyRole || staffId.isEmpty())) {
            portals.add(AccountType.FAMILY_MEMBER);
        }
        return List.copyOf(portals);
    }

    /**
     * Cổng dùng được trên kênh (chủ dự án 2026-12-19, sửa Q-305; Q-365): web chỉ cho cổng nhân viên, người thân và người
     * cao tuổi dùng ứng dụng di động. Kênh app giữ nguyên.
     */
    public static List<AccountType> onChannel(List<AccountType> available, AccessChannel channel) {
        return channel == AccessChannel.WEB
                ? available.stream().filter(p -> p == AccountType.STAFF).toList()
                : available;
    }

    /** Tài khoản có cổng nhưng không cổng nào dùng được trên kênh này: từ chối đăng nhập, phiên cũ không còn dùng được. */
    public static boolean blocked(List<AccountType> available, AccessChannel channel) {
        return !available.isEmpty() && onChannel(available, channel).isEmpty();
    }

    /** Cổng của phiên: cổng duy nhất, hoặc cổng đã chọn còn dùng được; rỗng là phải chọn. */
    public static Optional<AccountType> current(List<AccountType> available, Optional<AccountType> chosen) {
        if (available.size() == 1) {
            return Optional.of(available.getFirst());
        }
        return chosen.filter(available::contains);
    }

    /** Vai trò của phiên theo cổng; chưa chọn cổng thì không có vai trò nào. */
    public static Set<Role> roles(Optional<AccountType> portal, Set<Role> roles) {
        if (portal.isEmpty()) {
            return Set.of();
        }
        Set<Role> kept = roles.isEmpty() ? EnumSet.noneOf(Role.class) : EnumSet.copyOf(roles);
        switch (portal.get()) {
            case STAFF -> kept.remove(Role.FAMILY_MEMBER);
            case FAMILY_MEMBER -> kept.retainAll(Set.of(Role.FAMILY_MEMBER));
            case RESIDENT -> {}
        }
        return Set.copyOf(kept);
    }

    /** Kênh app theo cổng (thời gian tự đăng xuất theo kênh, CFG-M15-10); web giữ kênh web. */
    public static AccessChannel channel(AccessChannel current, AccountType portal) {
        if (current != AccessChannel.STAFF_APP && current != AccessChannel.FAMILY_APP) {
            return current;
        }
        return portal == AccountType.FAMILY_MEMBER ? AccessChannel.FAMILY_APP : AccessChannel.STAFF_APP;
    }

    /** Người dùng của phiên theo cổng: loại, liên kết hồ sơ và vai trò chỉ của cổng đó. */
    public static ActiveSession session(
            long accountId,
            AccountType type,
            Optional<Long> staffId,
            Optional<Long> familyMemberId,
            Optional<Long> residentId,
            Set<Role> roles,
            Optional<AccountType> portal,
            String deviceId,
            AccessChannel channel) {
        AccountType shown = portal.orElse(type);
        return new ActiveSession(
                accountId,
                shown,
                portal.filter(p -> p == AccountType.STAFF).flatMap(p -> staffId),
                portal.filter(p -> p == AccountType.FAMILY_MEMBER).flatMap(p -> familyMemberId),
                roles(portal, roles),
                deviceId,
                channel,
                residentId);
    }
}
