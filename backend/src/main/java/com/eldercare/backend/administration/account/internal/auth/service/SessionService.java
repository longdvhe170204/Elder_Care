package com.eldercare.backend.administration.account.internal.auth.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccessChannel;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.internal.auth.domain.ActiveSession;
import com.eldercare.backend.administration.account.internal.auth.domain.Portals;
import com.eldercare.backend.administration.account.internal.auth.domain.SessionRow;
import com.eldercare.backend.administration.account.internal.auth.persistence.SessionStore;
import com.eldercare.backend.administration.account.internal.persistence.AccountStore;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

/**
 * Tra phiên theo token ở mỗi yêu cầu (002 research A-02; FR-013, FR-013a, BR-M15-21): tìm theo khóa chính
 * {@code token_hash}, không đệm giữa các yêu cầu. Không thao tác quá CFG-M15-10 của kênh thì kết thúc phiên
 * {@code TIMED_OUT} (không đổi trạng thái tài khoản); còn hạn thì đếm lại từ đầu và ghi lần kết nối của thiết bị.
 */
@Service
public class SessionService {

    private final SessionStore sessions;
    private final AccountStore accounts;
    private final BusinessTime time;
    private final ParameterApi parameters;

    SessionService(SessionStore sessions, AccountStore accounts, BusinessTime time, ParameterApi parameters) {
        this.sessions = sessions;
        this.accounts = accounts;
        this.time = time;
        this.parameters = parameters;
    }

    /**
     * Phiên của yêu cầu kèm cờ buộc đổi mật khẩu của tài khoản (FR-006, research A-03), đọc cùng lần tra phiên, và cờ
     * phải chọn cổng (tài khoản có hai cổng mà phiên chưa chọn, Q-462).
     */
    public record Resolved(ActiveSession session, boolean mustChangePassword, boolean portalRequired) {}

    /** Cổng dùng được của tài khoản và cổng của phiên (rỗng khi chưa chọn), cho {@code UserInfo} (Q-462). */
    public record PortalInfo(List<AccountType> available, Optional<AccountType> current) {}

    /** Phiên đang mở của token; rỗng khi token không có, phiên đã kết thúc hoặc vừa hết thời gian không thao tác. */
    public Optional<ActiveSession> resolve(String token) {
        return resolveRequest(token).map(Resolved::session);
    }

    /**
     * Phiên của token cho {@code POST /sync} (FR-041a, BR-M15-20; plan 002 ghi chú Phase 6): nhận cả phiên đã kết thúc
     * (trừ đăng xuất hoặc bị thay thế) vì bản ghi được ghi khi phiên còn mở. Phiên còn mở thì đếm lại giờ
     * như {@link #resolveRequest}; không ghi lần kết nối của thiết bị để lệnh đồng bộ đối chiếu lần kết nối trước khi
     * ngoại tuyến rồi mới cập nhật (T056).
     */
    public Optional<ActiveSession> resolveForSync(String token) {
        byte[] hash = SessionTokens.hash(token);
        Optional<SessionRow> row = sessions.forSync(hash);
        if (row.isEmpty()) {
            return Optional.empty();
        }
        SessionRow found = row.get();
        Instant now = time.now();
        if (found.open()) {
            if (idle(found, now)) {
                sessions.timeOut(hash, now);
            } else {
                sessions.touch(hash, now);
            }
        }
        return Optional.of(session(found, Set.copyOf(accounts.rolesAt(found.accountId(), now))));
    }

    /** Như {@link #resolve} kèm cờ buộc đổi mật khẩu cho bộ lọc phiên. */
    public Optional<Resolved> resolveRequest(String token) {
        return resolveRequest(token, false);
    }

    /**
     * {@code background}: yêu cầu tự làm mới không do người dùng thao tác ({@code X-Background-Refresh}, T047a) vẫn bị
     * kiểm hết hạn nhưng không đếm lại thời gian không thao tác (FR-013a).
     */
    public Optional<Resolved> resolveRequest(String token, boolean background) {
        byte[] hash = SessionTokens.hash(token);
        Optional<SessionRow> row = sessions.open(hash);
        if (row.isEmpty()) {
            return Optional.empty();
        }
        SessionRow open = row.get();
        Instant now = time.now();
        if (idle(open, now)) {
            sessions.timeOut(hash, now);
            return Optional.empty();
        }
        // Phiên web của người thân, người cao tuổi mở trước khi chặn, hoặc tài khoản vừa mất phần nhân viên
        Set<Role> roles = Set.copyOf(accounts.rolesAt(open.accountId(), now));
        if (Portals.blocked(available(open, roles), open.channel())) {
            return Optional.empty();
        }
        if (!background) {
            sessions.touch(hash, now);
        }
        sessions.recordConnection(open.deviceId(), now, open.accountId());
        ActiveSession session = session(open, roles);
        return Optional.of(new Resolved(
                session, open.mustChangePassword(), portalOf(session).isEmpty()));
    }

    /** Cổng của người dùng hiện tại; cổng của phiên suy từ liên kết hồ sơ mà phiên mang (Q-462). */
    public PortalInfo portals(CurrentUser user) {
        return new PortalInfo(available(user, time.now()), portalOf(user));
    }

    /**
     * Chọn cổng cho phiên của token (Q-462): cổng phải dùng được với tài khoản, không thì 409 {@code PORTAL_NOT_AVAILABLE};
     * trên web chỉ có cổng nhân viên. Kênh app đổi theo cổng để thời gian tự đăng xuất theo kênh giữ nguyên (CFG-M15-10).
     */
    public void choosePortal(String token, CurrentUser user, AccountType portal) {
        if (!available(user, time.now()).contains(portal)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "PORTAL_NOT_AVAILABLE", "Tài khoản không dùng được cổng này");
        }
        sessions.choosePortal(SessionTokens.hash(token), portal, Portals.channel(user.channel(), portal));
    }

    private static List<AccountType> available(SessionRow row, Set<Role> roles) {
        return Portals.available(row.type(), row.staffId(), row.familyMemberId(), roles);
    }

    private List<AccountType> available(CurrentUser user, Instant now) {
        return accounts.find(user.accountId())
                .map(a -> Portals.onChannel(
                        Portals.available(
                                a.type(),
                                Optional.ofNullable(a.staffId()),
                                Optional.ofNullable(a.familyMemberId()),
                                accounts.rolesAt(user.accountId(), now)),
                        user.channel()))
                .orElse(List.of());
    }

    private static Optional<AccountType> portalOf(CurrentUser user) {
        if (user.type() == AccountType.RESIDENT) {
            return Optional.of(AccountType.RESIDENT);
        }
        if (user.staffId().isPresent()) {
            return Optional.of(AccountType.STAFF);
        }
        return user.familyMemberId().map(id -> AccountType.FAMILY_MEMBER);
    }

    private boolean idle(SessionRow row, Instant now) {
        Optional<Duration> limit = idleLimit(row.channel());
        return limit.isPresent() && Duration.between(row.lastActiveAt(), now).compareTo(limit.get()) > 0;
    }

    /**
     * {@code roles}: vai trò đang hiệu lực lúc yêu cầu (research A-05: {@code effective_from <= t < effective_to}), chỉ của cổng
     * đang chọn (Q-462).
     */
    private ActiveSession session(SessionRow row, Set<Role> roles) {
        Optional<AccountType> portal =
                Portals.current(Portals.onChannel(available(row, roles), row.channel()), row.portal());
        return Portals.session(
                row.accountId(),
                row.type(),
                row.staffId(),
                row.familyMemberId(),
                row.residentId(),
                roles,
                portal,
                row.deviceId(),
                row.channel());
    }

    /** CFG-M15-10 theo kênh: {@code {"value", "unit"}} hoặc {@code {"noLimit": true}} (kênh người cao tuổi, BR-M15-24). */
    public Optional<Duration> idleLimit(AccessChannel channel) {
        JsonNode v = parameters.read(ParameterCode.CFG_M15_10).raw().get(channel.name());
        if (v == null) {
            throw new IllegalStateException("CFG-M15-10 thiếu kênh " + channel);
        }
        if (v.has("noLimit") && v.get("noLimit").asBoolean()) {
            return Optional.empty();
        }
        return Optional.of(Duration.of(
                v.get("value").longValue(), ChronoUnit.valueOf(v.get("unit").asString())));
    }
}
