package com.eldercare.backend.administration.account.internal.scope.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.ScopeApi;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.ReviewRecipient;
import com.eldercare.backend.administration.account.api.dto.ScopeFilter;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.AssignmentKind;
import com.eldercare.backend.administration.account.api.spi.AssignmentView;
import com.eldercare.backend.administration.account.api.spi.BedAllocationApi;
import com.eldercare.backend.administration.account.api.spi.BedAllocationView;
import com.eldercare.backend.administration.account.api.spi.DutyApi;
import com.eldercare.backend.administration.account.api.spi.FamilyRelationshipApi;
import com.eldercare.backend.administration.account.api.spi.ResidencyEndApi;
import com.eldercare.backend.administration.account.internal.domain.Account;
import com.eldercare.backend.administration.account.internal.permission.domain.FootnoteRules;
import com.eldercare.backend.administration.account.internal.permission.domain.PermissionScope;
import com.eldercare.backend.administration.account.internal.permission.service.RolePermissionCalculator;
import com.eldercare.backend.administration.account.internal.persistence.AccountStore;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Fallback;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Phạm vi dữ liệu (002 T052; research A-07; FR-028 → FR-035a), tính trong từng lần gọi từ phân công của 008 (khoảng
 * CFG-M15-07 quanh ca, {@link ActiveAssignments}) và phân bổ giường đang mở của 003; không đệm giữa các yêu cầu
 * (FR-033). Đối tượng trong phạm vi khi một phân công trùng người cao tuổi, phòng hoặc tầng/khu vực của đối tượng; người
 * phụ trách ca có phạm vi là tầng/khu của ca qua phân công {@code SHIFT_LEAD} (FR-031). Người phụ trách ca, trưởng tầng
 * được giao lấy từ {@code DutyApi} và trả id tài khoản. Trưởng đoàn, Người đi cùng có phạm vi là chuyến của mình
 * ({@code M04.TRIP}, {@code DutyApi.groupLeader}, {@code companions}; 014 FR-031). Chưa có: phạm vi của người cao tuổi
 * (T091, US8). Người thân: người cao tuổi có quan hệ Hiệu lực
 * (012), người đã ở trạng thái cuối còn trong phạm vi tới hết CFG-M01-04 (T071; FR-045, FR-049).
 */
@Service
@Fallback
class ScopeService implements ScopeApi {

    private final BusinessTime time;
    private final ActiveAssignments assignments;
    private final RolePermissionCalculator roles;
    private final AccountStore accounts;
    // ObjectProvider: 008, 003 cài; trước đó chỉ test khai bản giả
    private final ObjectProvider<BedAllocationApi> bedAllocations;
    private final ObjectProvider<DutyApi> duties;
    // 012, 004 cài
    private final ObjectProvider<FamilyRelationshipApi> familyRelationships;
    private final ObjectProvider<ResidencyEndApi> residencyEnds;
    private final ParameterApi parameters;

    ScopeService(
            BusinessTime time,
            ActiveAssignments assignments,
            RolePermissionCalculator roles,
            AccountStore accounts,
            ObjectProvider<BedAllocationApi> bedAllocations,
            ObjectProvider<DutyApi> duties,
            ObjectProvider<FamilyRelationshipApi> familyRelationships,
            ObjectProvider<ResidencyEndApi> residencyEnds,
            ParameterApi parameters) {
        this.time = time;
        this.assignments = assignments;
        this.roles = roles;
        this.accounts = accounts;
        this.bedAllocations = bedAllocations;
        this.duties = duties;
        this.familyRelationships = familyRelationships;
        this.residencyEnds = residencyEnds;
        this.parameters = parameters;
    }

    @Override
    public boolean inScope(CurrentUser user, Target target) {
        return inScope(user, target, ReadRequestNow.of(time));
    }

    private static final String TRIPS_IN_REQUEST = ScopeService.class.getName() + ".trips";

    @Override
    public boolean inScope(CurrentUser user, Target target, Instant at) {
        if (user.isScheduler()) {
            return true;
        }
        if (user.familyMemberId().isPresent()) {
            return target.residentId() != null
                    && familyResidents(user.familyMemberId().get(), at).contains(target.residentId());
        }
        // Tài khoản người cao tuổi: chỉ chính người đó (FR-068, phạm vi SELF)
        if (user.residentId().isPresent()) {
            return user.residentId().get().equals(target.residentId());
        }
        if (user.staffId().isEmpty()) {
            return false;
        }
        if (onTrip(user.staffId().get(), target)) {
            return true;
        }
        if (target.residentId() != null && tripResidents(user.staffId().get()).contains(target.residentId())) {
            return true;
        }
        Long floorAreaId = target.floorAreaId();
        Long roomId = null;
        if (target.residentId() != null) {
            Optional<BedAllocationView> bed = assignments.bedOf(target.residentId(), at);
            if (bed.isPresent()) {
                floorAreaId = floorAreaId != null ? floorAreaId : bed.get().floorAreaId();
                roomId = bed.get().roomId();
            } else if (floorAreaId == null) {
                // Người bán trú không có giường: tầng của khu nghỉ bán trú (Q-403)
                floorAreaId =
                        assignments.dayCareFloorOf(target.residentId(), at).orElse(null);
            }
        }
        for (AssignmentView a : assignments.at(user.staffId().get(), at)) {
            if (matches(a.residentId(), target.residentId())
                    || matches(a.roomId(), roomId)
                    || matches(a.floorAreaId(), floorAreaId)) {
                return true;
            }
        }
        return false;
    }

    /** Trưởng đoàn, Người đi cùng của chuyến đối tượng (014 FR-031, FR-039, FR-040). */
    private boolean onTrip(long staffId, Target target) {
        if (!"M04.TRIP".equals(target.type()) || target.id() == null) {
            return false;
        }
        DutyApi api = duties.getIfAvailable();
        if (api == null) {
            return false;
        }
        long trip = Long.parseLong(target.id());
        return api.groupLeader(trip).filter(leader -> leader == staffId).isPresent()
                || api.companions(trip).contains(staffId);
    }

    private static ScopeFilter self(long residentId) {
        return new ScopeFilter(false, Set.of(), Set.of(), Set.of(residentId));
    }

    private static boolean matches(Long assigned, Long ofTarget) {
        return assigned != null && Objects.equals(assigned, ofTarget);
    }

    /**
     * Toàn viện khi một vai trò cho khóa phạm vi toàn viện (FR-034); không thì tầng, phòng, người cao tuổi của phân công
     * hiện hành, {@code residentIds} gồm cả người đang có phân bổ giường mở trong các tầng, phòng đó (FR-029).
     */
    @Override
    public ScopeFilter filter(CurrentUser user, PermissionKey key) {
        if (user.isScheduler() || facilityWide(user, key)) {
            return ScopeFilter.FACILITY;
        }
        if (user.familyMemberId().isPresent()) {
            return family(user.familyMemberId().get(), time.now());
        }
        if (user.residentId().isPresent()) {
            return self(user.residentId().get());
        }
        if (user.staffId().isEmpty()) {
            return empty();
        }
        Instant now = time.now();
        ScopeFilter assigned = of(assignments.at(user.staffId().get(), now), now);
        List<Long> onTrip = tripResidents(user.staffId().get());
        if (onTrip.isEmpty()) {
            return assigned;
        }
        Set<Long> residents = new HashSet<>(assigned.residentIds());
        residents.addAll(onTrip);
        return new ScopeFilter(false, assigned.floorAreaIds(), assigned.roomIds(), Set.copyOf(residents));
    }

    /**
     * Người tham gia chuyến Đang diễn ra mà nhân viên là Trưởng đoàn, Người đi cùng (FR-031, Q-161; T049). Trong một yêu
     * cầu đọc (GET) mỗi nhân viên tra một lần (đo 2026-12-02: 25 lần, mỗi lần một transaction).
     */
    @SuppressWarnings("unchecked")
    private List<Long> tripResidents(long staffId) {
        DutyApi api = duties.getIfAvailable();
        if (api == null) return List.of();
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes request)
                || !"GET".equals(request.getRequest().getMethod())) return api.tripResidents(staffId);
        var trips = (Map<Long, List<Long>>) request.getAttribute(TRIPS_IN_REQUEST, RequestAttributes.SCOPE_REQUEST);
        if (trips == null) {
            trips = new HashMap<>();
            request.setAttribute(TRIPS_IN_REQUEST, trips, RequestAttributes.SCOPE_REQUEST);
        }
        return trips.computeIfAbsent(staffId, api::tripResidents);
    }

    @Override
    public ScopeFilter assignedFilter(CurrentUser user, Set<AssignmentKind> kinds) {
        if (user.staffId().isEmpty()) {
            return empty();
        }
        Instant now = time.now();
        return of(
                assignments.at(user.staffId().get(), now).stream()
                        .filter(a -> kinds.contains(a.kind()))
                        .toList(),
                now);
    }

    /**
     * Bộ lọc báo cáo khoảng đã qua (FR-035a; Q-192, Q-195): giao trưởng tầng theo các tầng đang được giao lúc xem, gồm
     * cả bản ghi trước khi được giao; phân công khác theo các khoảng góp giao với {@code [from, to)}. {@code residentIds}
     * chỉ gồm người được phân công trực tiếp; module so tầng, phòng của bản ghi lúc phát sinh. Chỉ để đọc (luật kiến
     * trúc trong {@code RequiresPermissionArchTest}).
     */
    @Override
    public ScopeFilter historyFilter(CurrentUser user, PermissionKey key, Instant from, Instant to) {
        if (user.isScheduler() || facilityWide(user, key)) {
            return ScopeFilter.FACILITY;
        }
        if (user.familyMemberId().isPresent()) {
            return family(user.familyMemberId().get(), time.now());
        }
        if (user.residentId().isPresent()) {
            return self(user.residentId().get());
        }
        if (user.staffId().isEmpty()) {
            return empty();
        }
        long staffId = user.staffId().get();
        List<AssignmentView> current = assignments.at(staffId, time.now()).stream()
                .filter(a -> a.kind() == AssignmentKind.FLOOR_MANAGER)
                .toList();
        List<AssignmentView> past = assignments.during(staffId, from, to).stream()
                .filter(a -> a.kind() != AssignmentKind.FLOOR_MANAGER)
                .toList();
        Set<Long> floors = new HashSet<>();
        Set<Long> rooms = new HashSet<>();
        Set<Long> residents = new HashSet<>();
        collect(current, floors, rooms, residents);
        collect(past, floors, rooms, residents);
        return new ScopeFilter(false, Set.copyOf(floors), Set.copyOf(rooms), Set.copyOf(residents));
    }

    @Override
    public Optional<Long> shiftLead(long floorAreaId, Instant at) {
        DutyApi api = duties.getIfAvailable();
        return api == null ? Optional.empty() : api.shiftLead(floorAreaId, at).flatMap(this::accountOfStaff);
    }

    /** Giao trưởng tầng đang hiệu lực, kể cả giao tạm (Q-84). */
    @Override
    public Optional<Long> assignedFloorManager(long floorAreaId) {
        DutyApi api = duties.getIfAvailable();
        return api == null
                ? Optional.empty()
                : api.assignedFloorManager(floorAreaId, time.now()).flatMap(this::accountOfStaff);
    }

    /**
     * Trưởng tầng được giao của tầng; tầng chưa có thì Người phụ trách ca đang diễn ra (Q-90); bản ghi không gắn tầng
     * thì Quản lý viện (CHK056). Tầng không có cả hai thì Quản lý viện, để bản ghi không bị bỏ lơ (plan 002 ghi chú
     * Phase 6, chủ dự án duyệt 2026-10-21).
     */
    @Override
    public ReviewRecipient reviewDecider(Optional<Long> floorAreaId) {
        if (floorAreaId.isPresent()) {
            long floor = floorAreaId.get();
            Optional<Long> decider = assignedFloorManager(floor)
                    .or(() -> Optional.ofNullable(duties.getIfAvailable())
                            .flatMap(api -> api.floorManagerSubstitute(floor, time.now()))
                            .flatMap(this::accountOfStaff));
            if (decider.isPresent()) {
                return new ReviewRecipient(Set.of(decider.get()));
            }
        }
        return new ReviewRecipient(Set.copyOf(accounts.activeWithRoleAt(Role.NURSING_HOME_MANAGER, time.now())));
    }

    /** Có phương án toàn viện không vướng chú thích chặn ở lớp vai trò (FR-034). */
    private boolean facilityWide(CurrentUser user, PermissionKey key) {
        return roles.current(user).getOrDefault(key, Set.of()).stream()
                .anyMatch(g -> g.scope() == PermissionScope.FACILITY
                        && !FootnoteRules.blockedAtRoleLayer(g.footnotes(), Set.of()));
    }

    private ScopeFilter of(Collection<AssignmentView> active, Instant at) {
        Set<Long> floors = new HashSet<>();
        Set<Long> rooms = new HashSet<>();
        Set<Long> residents = new HashSet<>();
        collect(active, floors, rooms, residents);
        BedAllocationApi beds = bedAllocations.getIfAvailable();
        if (beds != null && (!floors.isEmpty() || !rooms.isEmpty())) {
            residents.addAll(beds.residentsIn(new ScopeFilter(false, floors, rooms, Set.of()), at));
        }
        return new ScopeFilter(false, Set.copyOf(floors), Set.copyOf(rooms), Set.copyOf(residents));
    }

    private static void collect(
            Collection<AssignmentView> from, Set<Long> floors, Set<Long> rooms, Set<Long> residents) {
        for (AssignmentView a : from) {
            if (a.floorAreaId() != null) {
                floors.add(a.floorAreaId());
            }
            if (a.roomId() != null) {
                rooms.add(a.roomId());
            }
            if (a.residentId() != null) {
                residents.add(a.residentId());
            }
        }
    }

    /**
     * Người cao tuổi có quan hệ Hiệu lực với người thân, bỏ người đã ở trạng thái cuối quá CFG-M01-04 tính tới
     * {@code at} (FR-049). Chưa có bản cài 012 thì rỗng; chưa có bản cài 004 thì không ai coi là đã kết thúc.
     */
    private Set<Long> familyResidents(long familyMemberId, Instant at) {
        FamilyRelationshipApi relationships = familyRelationships.getIfAvailable();
        if (relationships == null) {
            return Set.of();
        }
        ResidencyEndApi ends = residencyEnds.getIfAvailable();
        Duration grace = parameters.read(ParameterCode.CFG_M01_04).asDuration();
        return relationships.active(familyMemberId).stream()
                .map(r -> r.residentId())
                .filter(resident -> ends == null
                        || ends.finalStatusAt(resident)
                                .map(end -> !at.isAfter(end.plus(grace)))
                                .orElse(true))
                .collect(Collectors.toUnmodifiableSet());
    }

    private ScopeFilter family(long familyMemberId, Instant at) {
        return new ScopeFilter(false, Set.of(), Set.of(), familyResidents(familyMemberId, at));
    }

    private static ScopeFilter empty() {
        return new ScopeFilter(false, Set.of(), Set.of(), Set.of());
    }

    private Optional<Long> accountOfStaff(long staffId) {
        return accounts.byStaff(staffId).map(Account::id);
    }
}
