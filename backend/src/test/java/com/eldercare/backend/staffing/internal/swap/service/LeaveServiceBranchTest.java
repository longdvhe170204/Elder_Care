package com.eldercare.backend.staffing.internal.swap.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.AccountStatus;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.AccountView;
import com.eldercare.backend.administration.account.api.dto.FailedLayer;
import com.eldercare.backend.administration.account.api.dto.PermissionBasis;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.administration.approval.api.ApprovalRequestApi;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.care.api.ShiftTaskApi;
import com.eldercare.backend.care.api.TripDutyCommandApi;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.ReasonRequiredException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.staffing.api.events.SchedulePublished;
import com.eldercare.backend.staffing.api.spi.TripDutyPort;
import com.eldercare.backend.staffing.api.spi.TripInShiftView;
import com.eldercare.backend.staffing.internal.assignment.domain.StaffAssignment;
import com.eldercare.backend.staffing.internal.assignment.persistence.AssignmentStore;
import com.eldercare.backend.staffing.internal.assignment.service.AssignmentService;
import com.eldercare.backend.staffing.internal.ratio.service.StaffingRatioService;
import com.eldercare.backend.staffing.internal.shift.domain.ShiftMember;
import com.eldercare.backend.staffing.internal.shift.domain.ShiftSchedule;
import com.eldercare.backend.staffing.internal.shift.domain.WorkShift;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import com.eldercare.backend.staffing.internal.shift.service.ShiftCommandPort;
import com.eldercare.backend.staffing.internal.staff.domain.StaffProfile;
import com.eldercare.backend.staffing.internal.staff.persistence.StaffStore;
import com.eldercare.backend.staffing.internal.swap.domain.LeaveDetail;
import com.eldercare.backend.staffing.internal.swap.domain.LeaveDetail.Item;
import com.eldercare.backend.staffing.internal.swap.domain.LeaveDetail.LeaveKind;
import com.eldercare.backend.staffing.internal.swap.domain.LeaveDetail.Result;
import com.eldercare.backend.staffing.internal.swap.domain.LeaveInput;
import com.eldercare.backend.staffing.internal.swap.domain.SwapStatus;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import tools.jackson.databind.json.JsonMapper;

/** 015 FR-026 → FR-031: các nhánh của LeaveService (lập, duyệt, từ chối, hủy, hết hạn, nhắc, lịch công bố, đọc). */
class LeaveServiceBranchTest {
    private static final Instant NOW = Instant.parse("2026-11-04T01:00:00Z");
    private static final Instant X_START = NOW.plus(Duration.ofDays(1));
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 4);
    private static final long GIVER = 1L;
    private static final long RECIPIENT = 2L;
    private static final long APPROVER_STAFF = 3L;
    private static final long X = 10L;
    private static final long Y = 11L;
    private static final long ID = 500L;
    private static final long FLOOR = 7L;
    private static final long ACCOUNT = 900L;

    private final ShiftStore shifts = mock(ShiftStore.class);
    private final StaffStore staff = mock(StaffStore.class);
    private final AssignmentStore assignments = mock(AssignmentStore.class);
    private final AssignmentService assignmentCommands = mock(AssignmentService.class);
    private final AccountApi accounts = mock(AccountApi.class);
    private final ParameterApi parameters = mock(ParameterApi.class);
    private final PermissionApi permissions = mock(PermissionApi.class);
    private final CurrentUser me = mock(CurrentUser.class);
    private final BusinessTime time = mock(BusinessTime.class);
    private final ApprovalRequestApi approvals = mock(ApprovalRequestApi.class);
    private final SwapRecords records = mock(SwapRecords.class);
    private final ShiftCommandPort shiftPort = mock(ShiftCommandPort.class);
    private final ShiftTaskApi taskApi = mock(ShiftTaskApi.class);
    private final TripDutyCommandApi tripCommands = mock(TripDutyCommandApi.class);
    private final TripDutyPort tripPort = mock(TripDutyPort.class);
    private final AuditLogApi audit = mock(AuditLogApi.class);
    private final SwapNotices notices = mock(SwapNotices.class);
    private final StaffingRatioService ratios = mock(StaffingRatioService.class);
    private final JsonMapper json = JsonMapper.builder().build();

    private final Map<Long, WorkShift> shiftById = new HashMap<>();
    private final Map<Long, List<ShiftMember>> members = new HashMap<>();
    private final Map<Long, StaffProfile> profiles = new HashMap<>();
    private final Map<Long, AccountView> accountOf = new HashMap<>();
    private final Map<Long, String> approvalStatus = new HashMap<>();

    private LeaveService service;
    private LeaveService bare;

    @BeforeEach
    void setUp() {
        service = build(true);
        bare = build(false);
        when(time.now()).thenReturn(NOW);
        when(time.today()).thenReturn(TODAY);
        when(time.startOfDay(any()))
                .thenAnswer(call -> call.<LocalDate>getArgument(0)
                        .atStartOfDay(ZoneOffset.UTC)
                        .toInstant());
        when(me.staffId()).thenReturn(Optional.of(GIVER));
        when(me.accountId()).thenReturn(ACCOUNT);
        when(me.roles()).thenReturn(Set.of(Role.NURSING_STAFF));

        shiftById.put(X, shift(X, X_START, "PUBLISHED", null, "FLOOR", FLOOR));
        shiftById.put(Y, shift(Y, X_START.plus(Duration.ofHours(10)), "PUBLISHED", null, "FLOOR", FLOOR));
        when(shifts.shift(anyLong(), anyBoolean())).thenAnswer(call -> {
            var found = shiftById.get(call.<Long>getArgument(0));
            if (found == null) throw new NotFoundException();
            return found;
        });
        when(shifts.find(anyLong())).thenAnswer(call -> Optional.ofNullable(shiftById.get(call.<Long>getArgument(0))));
        members.put(X, List.of(member(GIVER)));
        members.put(Y, List.of(member(GIVER)));
        when(shifts.members(anyLong())).thenAnswer(call -> members.getOrDefault(call.<Long>getArgument(0), List.of()));
        when(shifts.members(anyLong(), anyBoolean()))
                .thenAnswer(call -> members.getOrDefault(call.<Long>getArgument(0), List.of()));

        profiles.put(GIVER, profile(GIVER, "WORKING"));
        profiles.put(RECIPIENT, profile(RECIPIENT, "WORKING"));
        when(staff.find(anyLong())).thenAnswer(call -> Optional.ofNullable(profiles.get(call.<Long>getArgument(0))));
        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.ACTIVE, Role.NURSING_STAFF));
        when(accounts.byStaff(anyLong()))
                .thenAnswer(call -> Optional.ofNullable(accountOf.get(call.<Long>getArgument(0))));

        var window = mock(ParameterValue.class);
        when(window.asDuration()).thenReturn(Duration.ofHours(2));
        when(parameters.read(ParameterCode.CFG_M09_11)).thenReturn(window);

        when(ratios.beforeAfter(anyLong(), any(), any())).thenReturn(Map.of("ok", true));
        when(assignments.inShift(anyLong(), anyBoolean())).thenReturn(List.of());
        when(tripPort.inShift(anyLong(), any(), any())).thenReturn(List.of());

        var created = mock(ApprovalRequestView.class);
        when(created.id()).thenReturn(ID);
        when(approvals.create(any())).thenReturn(created);
        when(approvals.find(anyLong())).thenAnswer(call -> {
            var status = approvalStatus.getOrDefault(call.<Long>getArgument(0), SwapStatus.PENDING_APPROVAL);
            var view = mock(ApprovalRequestView.class);
            when(view.status()).thenReturn(status);
            return Optional.of(view);
        });
    }

    private LeaveService build(boolean withOptionals) {
        return new LeaveService(
                shifts,
                staff,
                assignments,
                assignmentCommands,
                accounts,
                parameters,
                permissions,
                provider(me),
                time,
                approvals,
                records,
                shiftPort,
                provider(withOptionals ? taskApi : null),
                provider(withOptionals ? tripCommands : null),
                provider(withOptionals ? tripPort : null),
                audit,
                notices,
                json,
                ratios);
    }

    private static <T> ObjectProvider<T> provider(T value) {
        return new ObjectProvider<>() {
            @Override
            public T getObject(Object... args) {
                return value;
            }

            @Override
            public T getObject() {
                return value;
            }

            @Override
            public T getIfAvailable() {
                return value;
            }

            @Override
            public T getIfUnique() {
                return value;
            }
        };
    }

    // ---- dữ liệu mẫu --------------------------------------------------------------------------------------------

    private static WorkShift shift(long id, Instant start, String status, Long lead, String scopeType, Long scopeId) {
        return new WorkShift(
                id, 1L, 3L, start, start.plus(Duration.ofHours(8)), scopeType, scopeId, false, status, lead, false, 0);
    }

    private static ShiftMember member(long staffId) {
        return new ShiftMember(staffId, false, null, null, null, null, null);
    }

    private static StaffProfile profile(long id, String status) {
        return new StaffProfile(
                id, "Tên " + id, "Điều dưỡng", null, null, null, null, status, null, null, null, null, null, 0);
    }

    private static AccountView account(long staffId, AccountStatus status, Role... roles) {
        return new AccountView(900 + staffId, AccountType.STAFF, status, Set.of(roles), staffId);
    }

    private static Item pending(Long shiftId, LocalDate date) {
        return new Item(shiftId, date, Result.PENDING, null, null, null);
    }

    private static LeaveDetail leave(LeaveKind kind, String scopeType, Long scopeId, Item... items) {
        return new LeaveDetail(
                ID, kind, GIVER, scopeType, scopeId, ACCOUNT, false, "lý do", List.of(items), null, false, null, null);
    }

    private SimpleRecord<LeaveDetail> row(String status, LeaveDetail detail) {
        return new SimpleRecord<>(77L, null, null, status, detail, null, null, "k", null, NOW, 1, 0);
    }

    private SimpleRecord<LeaveDetail> open(LeaveDetail detail) {
        var row = row(SwapStatus.PENDING_APPROVAL, detail);
        when(records.lockLeave(ID)).thenReturn(row);
        when(records.leave(ID)).thenReturn(row);
        return row;
    }

    private SimpleRecord<LeaveDetail> openShiftLeave(Long... shiftIds) {
        var items = new Item[shiftIds.length];
        for (int i = 0; i < items.length; i++) items[i] = pending(shiftIds[i], null);
        return open(leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, items));
    }

    private void actAsApprover() {
        when(me.staffId()).thenReturn(Optional.of(APPROVER_STAFF));
        when(me.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
    }

    private void actAsFloorManager(boolean allowed) {
        when(me.staffId()).thenReturn(Optional.of(APPROVER_STAFF));
        when(me.roles()).thenReturn(Set.of(Role.FLOOR_MANAGER));
        when(permissions.hasPermission(any(), any(), any()))
                .thenReturn(
                        allowed
                                ? PermissionResult.allowed(PermissionBasis.ROLE)
                                : PermissionResult.denied(FailedLayer.SCOPE));
    }

    private void addCandidate() {
        members.put(X, List.of(member(GIVER), member(RECIPIENT)));
    }

    private static Reason reason() {
        return new Reason("Có việc gia đình");
    }

    private static LeaveInput byShift(Long staffId, List<Long> ids, LocalDate from, LocalDate to) {
        return new LeaveInput(LeaveKind.BY_SHIFT, staffId, ids, from, to, null, null, null, reason());
    }

    private static LeaveInput byDay(Long staffId, List<LocalDate> dates, String scopeType, Long scopeId) {
        return new LeaveInput(LeaveKind.BY_DAY, staffId, null, null, null, dates, scopeType, scopeId, reason());
    }

    private static void assertCode(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, String code) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo(code));
    }

    private static LeaveService.Decision decision(String reason, LeaveService.ItemDecision... items) {
        return new LeaveService.Decision(items.length == 0 ? null : List.of(items), reason);
    }

    private static Instant startOfDay(LocalDate date) {
        return date.atStartOfDay(ZoneOffset.UTC).toInstant().plusSeconds(3600);
    }

    // ---- create: theo ca -----------------------------------------------------------------------------------------

    @Test
    void create_aNonStaffAccountIsDenied() {
        when(me.staffId()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(byShift(null, List.of(X), null, null)))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void create_aMissingStaffProfileIsNotFoundAndAnInactiveOneIsRefused() {
        assertThatThrownBy(() -> service.create(byShift(99L, List.of(X), null, null)))
                .isInstanceOf(NotFoundException.class);
        profiles.put(GIVER, profile(GIVER, "LEFT"));

        assertCode(() -> service.create(byShift(null, List.of(X), null, null)), "INVALID_STAFF");
    }

    @Test
    void create_byShiftRefusesAShiftThatIsNotPublishedOrAlreadyStartedOrWithoutTheStaff() {
        shiftById.put(X, shift(X, X_START, "DRAFT", null, "FLOOR", FLOOR));
        assertCode(() -> service.create(byShift(null, List.of(X), null, null)), "INVALID_SHIFT");

        shiftById.put(X, shift(X, NOW.minusSeconds(60), "PUBLISHED", null, "FLOOR", FLOOR));
        assertCode(() -> service.create(byShift(null, List.of(X), null, null)), "INVALID_SHIFT");

        shiftById.put(X, shift(X, X_START, "PUBLISHED", null, "FLOOR", FLOOR));
        members.put(X, List.of(member(RECIPIENT)));
        assertCode(() -> service.create(byShift(null, List.of(X), null, null)), "INVALID_SHIFT");
    }

    @Test
    void create_byShiftWithNoShiftAtAllIsRefused() {
        assertCode(() -> service.create(byShift(null, List.of(), null, null)), "INVALID_SHIFT");
    }

    @Test
    void create_byShiftFilesOneRequestPerShiftAndNotifiesTheFloorManager() {
        var ids = service.create(byShift(null, List.of(X), null, null));

        assertThat(ids).containsExactly(ID);
        verify(records).acquire(X, GIVER, ID, ACCOUNT);
        verify(notices)
                .send(
                        eq("M09.LEAVE_REQUEST"),
                        eq(ID),
                        eq("LEAVE_REQUESTED"),
                        anyString(),
                        eq(List.of()),
                        eq(FLOOR),
                        eq(true),
                        eq(false));
    }

    @Test
    void create_byShiftCollectsTheShiftsOfADateRangeOnceEach() {
        when(shifts.staffRange(anyLong(), any(), any(), anyBoolean()))
                .thenReturn(List.of(shiftById.get(X), shiftById.get(Y)));

        var oneDay = service.create(byShift(null, List.of(X), TODAY.plusDays(1), null));
        var range = service.create(byShift(null, List.of(), TODAY.plusDays(1), TODAY.plusDays(2)));

        assertThat(oneDay).hasSize(1);
        assertThat(range).hasSize(1);
        verify(records, times(2)).acquire(eq(Y), eq(GIVER), eq(ID), eq(ACCOUNT));
    }

    @Test
    void create_byShiftSplitsTheShiftsOfDifferentScopesIntoSeparateRequests() {
        shiftById.put(Y, shift(Y, X_START.plus(Duration.ofHours(10)), "PUBLISHED", null, "AREA", 8L));

        var ids = service.create(byShift(null, List.of(X, Y), null, null));

        assertThat(ids).hasSize(2);
        verify(approvals, times(2)).create(any());
    }

    @Test
    void create_onBehalfNeedsAnApproverAndNotifiesTheStaffInstead() {
        members.put(X, List.of(member(RECIPIENT)));
        assertThatThrownBy(() -> service.create(byShift(RECIPIENT, List.of(X), null, null)))
                .isInstanceOf(PermissionDeniedException.class);

        actAsApprover();
        service.create(byShift(RECIPIENT, List.of(X), null, null));

        verify(notices)
                .send(
                        eq("M09.LEAVE_REQUEST"),
                        eq(ID),
                        eq("LEAVE_REQUESTED"),
                        anyString(),
                        eq(List.of(RECIPIENT)),
                        eq(FLOOR),
                        eq(false),
                        eq(false));
    }

    @Test
    void create_aFloorManagerMayFileOnBehalfOnlyWithPermissionAndAScope() {
        members.put(X, List.of(member(RECIPIENT)));
        actAsFloorManager(true);
        assertThat(service.create(byShift(RECIPIENT, List.of(X), null, null))).hasSize(1);

        actAsFloorManager(false);
        assertThatThrownBy(() -> service.create(byShift(RECIPIENT, List.of(X), null, null)))
                .isInstanceOf(PermissionDeniedException.class);

        actAsFloorManager(true);
        shiftById.put(X, shift(X, X_START, "PUBLISHED", null, "FACILITY", null));
        assertThatThrownBy(() -> service.create(byShift(RECIPIENT, List.of(X), null, null)))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void create_aFacilityWideShiftNotifiesTheManagerWhenFiledByTheStaffThemselves() {
        shiftById.put(X, shift(X, X_START, "PUBLISHED", null, "FACILITY", null));

        service.create(byShift(null, List.of(X), null, null));

        verify(notices)
                .send(
                        eq("M09.LEAVE_REQUEST"),
                        eq(ID),
                        eq("LEAVE_REQUESTED"),
                        anyString(),
                        eq(List.of()),
                        eq(null),
                        eq(true),
                        eq(true));
    }

    // ---- create: theo ngày ---------------------------------------------------------------------------------------

    @Test
    void create_byDayNeedsDatesAndAScope() {
        assertCode(() -> service.create(byDay(null, List.of(), "FLOOR", FLOOR)), "INVALID_VALUE");
        assertCode(() -> service.create(byDay(null, List.of(TODAY.plusDays(3)), null, null)), "INVALID_VALUE");
    }

    @Test
    void create_byDayRefusesTodayAPublishedMonthAndAnExistingLeaveDay() {
        assertCode(() -> service.create(byDay(null, List.of(TODAY), "FLOOR", FLOOR)), "INVALID_SHIFT");

        var published = new ShiftSchedule(1L, YearMonth.of(2026, 11), "FLOOR", FLOOR, "PUBLISHED", 1L, 0);
        when(shifts.schedules(any(), any())).thenReturn(List.of(published));
        assertCode(
                () -> service.create(byDay(null, List.of(TODAY.plusDays(3)), "FLOOR", FLOOR)),
                "MONTH_ALREADY_PUBLISHED");

        when(shifts.schedules(any(), any())).thenReturn(List.of());
        when(records.hasLeaveDay(GIVER, TODAY.plusDays(3))).thenReturn(true);
        assertCode(() -> service.create(byDay(null, List.of(TODAY.plusDays(3)), "FLOOR", FLOOR)), "LEAVE_DAY_EXISTS");
    }

    @Test
    void create_byDayIgnoresADraftOrAnotherScopeScheduleAndFilesSortedUniqueDates() {
        var draft = new ShiftSchedule(1L, YearMonth.of(2026, 11), "FLOOR", FLOOR, "DRAFT", 1L, 0);
        var other = new ShiftSchedule(2L, YearMonth.of(2026, 11), "AREA", FLOOR, "PUBLISHED", 1L, 0);
        when(shifts.schedules(any(), any())).thenReturn(List.of(draft, other));

        var ids = service.create(
                byDay(null, List.of(TODAY.plusDays(5), TODAY.plusDays(3), TODAY.plusDays(5)), "FLOOR", FLOOR));

        assertThat(ids).containsExactly(ID);
        verify(records).acquireDay(GIVER, TODAY.plusDays(3), ID, ACCOUNT);
        verify(records, times(1)).acquireDay(GIVER, TODAY.plusDays(5), ID, ACCOUNT);
    }

    @Test
    void create_byDayOnBehalfNeedsAnApprover() {
        assertThatThrownBy(() -> service.create(byDay(RECIPIENT, List.of(TODAY.plusDays(3)), "FLOOR", FLOOR)))
                .isInstanceOf(PermissionDeniedException.class);

        actAsApprover();
        assertThat(service.create(byDay(RECIPIENT, List.of(TODAY.plusDays(3)), "FLOOR", FLOOR)))
                .hasSize(1);
    }

    // ---- approve -------------------------------------------------------------------------------------------------

    @Test
    void approve_aChangedRequestStatusIsRefused() {
        openShiftLeave(X);
        approvalStatus.put(ID, SwapStatus.APPLIED);

        assertCode(() -> service.approve(ID, decision(null)), "STATE_CHANGED");
    }

    @Test
    void approve_onlyAnApproverMayDecide() {
        openShiftLeave(X);

        assertThatThrownBy(() -> service.approve(ID, decision(null))).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void approve_withoutExplicitDecisionsEveryPendingShiftIsApprovedWithItsEffects() {
        openShiftLeave(X, Y);
        actAsApprover();

        var effects = service.approve(ID, decision(null));

        assertThat(effects).hasSize(2);
        verify(shiftPort, times(2)).leaveShift(anyLong(), eq(GIVER), any());
        verify(taskApi).onApprovedLeave(GIVER, Set.of(X));
        verify(tripCommands).removeDuty(eq(GIVER), eq(X), any());
        verify(approvals).applyExtendedTransition(eq(ID), eq("APPLY"), any());
        verify(records).updateLeave(any(), eq(SwapStatus.APPLIED), any(), eq(true));
        verify(audit).write(any());
        verify(notices)
                .send(
                        eq("M09.LEAVE_REQUEST"),
                        eq(ID),
                        eq("LEAVE_DECIDED"),
                        anyString(),
                        eq(List.of(GIVER)),
                        eq(null),
                        eq(false),
                        eq(false));
    }

    @Test
    void approve_withoutTheOptionalModulesStillAppliesTheLeave() {
        openShiftLeave(X);
        actAsApprover();

        assertThat(bare.approve(ID, decision(null))).hasSize(1);
        verify(taskApi, never()).onApprovedLeave(anyLong(), any());
        verify(tripCommands, never()).removeDuty(anyLong(), anyLong(), any());
    }

    @Test
    void approve_rejectingOneShiftNeedsAReasonAndMakesTheRequestPartiallyApplied() {
        openShiftLeave(X, Y);
        actAsApprover();
        var reject = new LeaveService.ItemDecision(Y, null, false, null);

        assertThatThrownBy(() -> service.approve(ID, decision(null, reject)))
                .isInstanceOf(ReasonRequiredException.class);
        assertThatThrownBy(() -> service.approve(ID, decision("  ", reject)))
                .isInstanceOf(ReasonRequiredException.class);

        service.approve(ID, decision("Thiếu người", reject));

        verify(approvals).applyExtendedTransition(eq(ID), eq("APPLY_PARTIAL"), any());
        verify(records).updateLeave(any(), eq(SwapStatus.PARTIALLY_APPLIED), any(), eq(true));
    }

    @Test
    void approve_rejectingEverythingRejectsTheRequest() {
        openShiftLeave(X);
        actAsApprover();

        service.approve(ID, decision("Không đủ người", new LeaveService.ItemDecision(X, null, false, null)));

        verify(approvals).applyExtendedTransition(eq(ID), eq("REJECT"), any());
        verify(records).updateLeave(any(), eq(SwapStatus.REJECTED), any(), eq(true));
        verify(shiftPort, never()).leaveShift(anyLong(), anyLong(), any());
    }

    @Test
    void approve_approvingOwnRequestNeedsAReasonAndIsRecordedAsSelfApproved() {
        openShiftLeave(X);
        when(me.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));

        assertThatThrownBy(() -> service.approve(ID, decision(null))).isInstanceOf(ReasonRequiredException.class);

        service.approve(ID, decision("Tự duyệt vì khẩn cấp"));

        verify(audit).write(any());
    }

    @Test
    void approve_anItemAlreadyDecidedIsKeptAsItIs() {
        var decided = new Item(X, null, Result.APPROVED, null, null, null);
        open(leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, decided, pending(Y, null)));
        actAsApprover();

        service.approve(ID, decision(null));

        verify(shiftPort, times(1)).leaveShift(anyLong(), anyLong(), any());
    }

    @Test
    void approve_aShiftThatNoLongerFitsLeavesTheRequestAndNothingIsApplied() {
        openShiftLeave(X);
        actAsApprover();
        shiftById.put(X, shift(X, NOW.minusSeconds(60), "PUBLISHED", null, "FLOOR", FLOOR));

        service.approve(ID, decision(null));

        verify(approvals).applyExtendedTransition(eq(ID), eq("REJECT"), any());
        verify(shiftPort, never()).leaveShift(anyLong(), anyLong(), any());

        shiftById.put(X, shift(X, X_START, "DRAFT", null, "FLOOR", FLOOR));
        service.approve(ID, decision(null));
        members.put(X, List.of(member(RECIPIENT)));
        shiftById.put(X, shift(X, X_START, "PUBLISHED", null, "FLOOR", FLOOR));
        service.approve(ID, decision(null));
        verify(shiftPort, never()).leaveShift(anyLong(), anyLong(), any());
    }

    @Test
    void approve_aChosenNewLeadMustBeEligible() {
        shiftById.put(X, shift(X, X_START, "PUBLISHED", GIVER, "FLOOR", FLOOR));
        addCandidate();
        openShiftLeave(X);
        actAsApprover();

        assertCode(
                () -> service.approve(ID, decision(null, new LeaveService.ItemDecision(X, null, true, 99L))),
                "LEAD_REQUIRED");

        service.approve(ID, decision(null, new LeaveService.ItemDecision(X, null, true, RECIPIENT)));

        verify(shiftPort).changeLead(eq(X), eq(RECIPIENT), any());
        verify(shiftPort, never()).markMissingLead(anyLong(), any());
    }

    @Test
    void approve_Q527_aLeadLeavingWithoutAChosenLeadLeavesTheLeadMissingEvenWhenSomeoneEligibleRemains() {
        shiftById.put(X, shift(X, X_START, "PUBLISHED", GIVER, "FLOOR", FLOOR));
        addCandidate();
        openShiftLeave(X);
        actAsApprover();

        service.approve(ID, decision(null));

        verify(shiftPort).markMissingLead(eq(X), any());
        verify(shiftPort, never()).changeLead(anyLong(), anyLong(), any());
    }

    @Test
    void approve_aLeadLeavingWithNobodyEligibleLeavesTheLeadMissing() {
        shiftById.put(X, shift(X, X_START, "PUBLISHED", GIVER, "FLOOR", FLOOR));
        openShiftLeave(X);
        actAsApprover();

        var effects = service.approve(ID, decision(null));

        verify(shiftPort).markMissingLead(eq(X), any());
        assertThat(effects.get(0)).containsEntry("leadMissing", true);
    }

    @Test
    void approve_aCandidateWhoIsInactiveLockedOrWithoutALeadRoleIsNotEligible() {
        shiftById.put(X, shift(X, X_START, "PUBLISHED", GIVER, "FLOOR", FLOOR));
        addCandidate();
        openShiftLeave(X);
        actAsApprover();

        profiles.put(RECIPIENT, profile(RECIPIENT, "LEFT"));
        service.approve(ID, decision(null));
        profiles.put(RECIPIENT, profile(RECIPIENT, "WORKING"));
        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.LOCKED, Role.NURSING_STAFF));
        service.approve(ID, decision(null));
        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.ACTIVE, Role.CAREGIVER));
        service.approve(ID, decision(null));
        accountOf.remove(RECIPIENT);
        service.approve(ID, decision(null));

        verify(shiftPort, times(4)).markMissingLead(eq(X), any());
    }

    @Test
    void approve_aFloorManagerLeadCandidateIsEligibleToo() {
        shiftById.put(X, shift(X, X_START, "PUBLISHED", GIVER, "FLOOR", FLOOR));
        addCandidate();
        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.ACTIVE, Role.FLOOR_MANAGER));
        openShiftLeave(X);
        actAsApprover();

        service.approve(ID, decision(null, new LeaveService.ItemDecision(X, null, true, RECIPIENT)));

        verify(shiftPort).changeLead(eq(X), eq(RECIPIENT), any());
    }

    @Test
    void approve_byDayRemovesTheStaffFromTheDraftShiftsOfThatDayAndRecordsTheLeaveDay() {
        var date = TODAY.plusDays(3);
        var start = startOfDay(date);
        var draftId = 30L;
        shiftById.put(draftId, shift(draftId, start, "DRAFT", GIVER, "FLOOR", FLOOR));
        shiftById.put(31L, shift(31L, start, "PUBLISHED", null, "FLOOR", FLOOR));
        shiftById.put(32L, shift(32L, start.minus(Duration.ofDays(2)), "DRAFT", null, "FLOOR", FLOOR));
        shiftById.put(33L, shift(33L, start.plus(Duration.ofDays(2)), "DRAFT", null, "FLOOR", FLOOR));
        members.put(draftId, List.of(member(GIVER), member(RECIPIENT)));
        when(shifts.forStaff(eq(GIVER), any(), anyBoolean()))
                .thenReturn(
                        List.of(shiftById.get(draftId), shiftById.get(31L), shiftById.get(32L), shiftById.get(33L)));
        open(leave(LeaveKind.BY_DAY, "FLOOR", FLOOR, pending(null, date)));
        actAsApprover();

        var effects = service.approve(ID, decision(null));

        assertThat(effects).hasSize(1);
        assertThat(effects.get(0)).containsEntry("leadCleared", true);
        verify(assignmentCommands).removeDraftMembers(eq(draftId), eq(List.of(RECIPIENT)));
        verify(shifts).updateShift(any(), any(), any(), any(), any());
        verify(records).recordLeaveDay(any(), eq(ACCOUNT));
    }

    @Test
    void approve_byDayKeepsTheLeadWhenSomeoneElseLeads() {
        var date = TODAY.plusDays(3);
        var start = startOfDay(date);
        shiftById.put(30L, shift(30L, start, "DRAFT", RECIPIENT, "FLOOR", FLOOR));
        members.put(30L, List.of(member(GIVER), member(RECIPIENT)));
        when(shifts.forStaff(eq(GIVER), any(), anyBoolean())).thenReturn(List.of(shiftById.get(30L)));
        open(leave(LeaveKind.BY_DAY, "FLOOR", FLOOR, pending(null, date)));
        actAsApprover();

        var effects = service.approve(ID, decision(null, new LeaveService.ItemDecision(null, date, true, null)));

        assertThat(effects.get(0)).containsEntry("leadCleared", false);
    }

    // ---- reject / cancel / đóng bằng lệnh chung -------------------------------------------------------------------

    @Test
    void reject_rejectsEveryPendingItemAndKeepsTheDecidedOnes() {
        var decided = new Item(X, null, Result.APPROVED, null, null, null);
        open(leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, decided, pending(Y, null)));
        actAsApprover();

        service.reject(ID, reason());

        verify(records).release(Y, GIVER);
        verify(records).release(X, GIVER);
        verify(approvals).applyExtendedTransition(eq(ID), eq("REJECT"), any());
        verify(records).updateLeave(any(), eq(SwapStatus.REJECTED), any(), eq(true));
        verify(notices)
                .send(
                        eq("M09.LEAVE_REQUEST"),
                        eq(ID),
                        eq("LEAVE_DECIDED"),
                        anyString(),
                        eq(List.of(GIVER)),
                        eq(null),
                        eq(false),
                        eq(false));
    }

    @Test
    void reject_aChangedStatusOrAnOutsiderIsRefused() {
        openShiftLeave(X);
        assertThatThrownBy(() -> service.reject(ID, reason())).isInstanceOf(PermissionDeniedException.class);

        approvalStatus.put(ID, SwapStatus.CANCELLED);
        assertCode(() -> service.reject(ID, reason()), "STATE_CHANGED");
    }

    @Test
    void reject_byDayReleasesTheDayLockAndRejectingOwnRequestIsAllowed() {
        open(leave(LeaveKind.BY_DAY, "FLOOR", FLOOR, pending(null, TODAY.plusDays(3))));
        when(me.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));

        service.reject(ID, reason());

        verify(records).releaseDay(GIVER, TODAY.plusDays(3));
    }

    @Test
    void cancel_theOwnerOrTheFilerMayCancelAndAnOutsiderMayNot() {
        openShiftLeave(X);
        service.cancel(ID, reason());
        verify(approvals).applyExtendedTransition(eq(ID), eq("CANCEL"), any());
        verify(records).updateLeave(any(), eq(SwapStatus.CANCELLED), any(), eq(true));

        when(me.staffId()).thenReturn(Optional.of(APPROVER_STAFF));
        when(me.accountId()).thenReturn(901L);
        assertThatThrownBy(() -> service.cancel(ID, reason())).isInstanceOf(PermissionDeniedException.class);

        when(me.accountId()).thenReturn(ACCOUNT);
        service.cancel(ID, reason());
        verify(records, times(2)).updateLeave(any(), eq(SwapStatus.CANCELLED), any(), eq(true));
    }

    @Test
    void cancel_aChangedStatusIsRefused() {
        openShiftLeave(X);
        approvalStatus.put(ID, SwapStatus.APPLIED);

        assertCode(() -> service.cancel(ID, reason()), "STATE_CHANGED");
    }

    @Test
    void syncClosedByGenericCommand_onlyAPendingRequestIsClosedAndItsLocksReleased() {
        var pendingRow = row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null)));
        when(records.findLeave(ID)).thenReturn(Optional.of(pendingRow));
        service.syncClosedByGenericCommand(ID, SwapStatus.CANCELLED);
        verify(records).updateLeave(eq(pendingRow), eq(SwapStatus.CANCELLED), any(), eq(true));

        var done = row(SwapStatus.APPLIED, leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null)));
        when(records.findLeave(501L)).thenReturn(Optional.of(done));
        service.syncClosedByGenericCommand(501L, SwapStatus.CANCELLED);
        service.syncClosedByGenericCommand(502L, SwapStatus.CANCELLED);
        verify(records, times(1)).updateLeave(any(), eq(SwapStatus.CANCELLED), any(), eq(true));
    }

    // ---- expireDue -----------------------------------------------------------------------------------------------

    @SafeVarargs
    private void leavesAre(SimpleRecord<LeaveDetail>... rows) {
        when(records.leaves(any())).thenReturn(List.of(rows));
    }

    @Test
    void expireDue_aShiftThatStartedSplitsOffAndAnEmptyRequestExpires() {
        shiftById.put(X, shift(X, NOW.minusSeconds(60), "PUBLISHED", null, "FLOOR", FLOOR));
        var row = open(leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null)));
        leavesAre(row);

        assertThat(service.expireDue()).isEqualTo(1);

        verify(approvals).applyExtendedTransition(eq(ID), eq("EXPIRE"), any());
        verify(records).updateLeave(any(), eq(SwapStatus.EXPIRED), any(), eq(true));
        verify(notices)
                .send(
                        eq("M09.LEAVE_REQUEST"),
                        eq(ID),
                        eq("LEAVE_EXPIRED"),
                        anyString(),
                        eq(List.of(GIVER)),
                        eq(null),
                        eq(false),
                        eq(false));
    }

    @Test
    void expireDue_aMissingOrCancelledShiftCountsAsStarted() {
        shiftById.remove(X);
        var gone = open(leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null)));
        leavesAre(gone);
        assertThat(service.expireDue()).isEqualTo(1);

        shiftById.put(X, shift(X, X_START, "CANCELLED", null, "FLOOR", FLOOR));
        var cancelled = open(leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null)));
        leavesAre(cancelled);
        assertThat(service.expireDue()).isEqualTo(1);
    }

    @Test
    void expireDue_aDayLeaveReachedTodaySplitsOffAndAFutureOneIsLeftAlone() {
        var due = open(leave(LeaveKind.BY_DAY, "FLOOR", FLOOR, pending(null, TODAY)));
        leavesAre(due);
        assertThat(service.expireDue()).isEqualTo(1);

        var future = open(leave(LeaveKind.BY_DAY, "FLOOR", FLOOR, pending(null, TODAY.plusDays(2))));
        leavesAre(future);
        assertThat(service.expireDue()).isZero();
    }

    @Test
    void expireDue_aRequestWithOtherPendingItemsStaysOpenAndAShiftNotYetStartedIsLeftAlone() {
        shiftById.put(Y, shift(Y, NOW.minusSeconds(60), "PUBLISHED", null, "FLOOR", FLOOR));
        var row = open(leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null), pending(Y, null)));
        leavesAre(row);

        assertThat(service.expireDue()).isEqualTo(1);

        verify(records).updateLeave(any(), eq(SwapStatus.PENDING_APPROVAL), any(), eq(false));
        verify(approvals, never()).applyExtendedTransition(anyLong(), eq("EXPIRE"), any());
    }

    @Test
    void expireDue_aRequestThatChangedStatusMeanwhileIsSkipped() {
        var listed = row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null)));
        leavesAre(listed);
        when(records.lockLeave(ID)).thenReturn(row(SwapStatus.APPLIED, listed.content()));

        assertThat(service.expireDue()).isZero();
    }

    // ---- remindDue -----------------------------------------------------------------------------------------------

    @Test
    void remindDue_remindsOncePerRequestWhenTheEarliestPendingItemIsWithinTheWindow() {
        shiftById.put(X, shift(X, NOW.plus(Duration.ofHours(1)), "PUBLISHED", null, "FLOOR", FLOOR));
        var row = open(leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null)));
        leavesAre(row);
        when(records.markLeaveReminded(eq(ID), any())).thenReturn(true);

        assertThat(service.remindDue()).isEqualTo(1);
        verify(notices)
                .send(
                        eq("M09.LEAVE_REQUEST"),
                        eq(ID),
                        eq("REQUEST_DUE_SOON"),
                        anyString(),
                        eq(List.of(GIVER)),
                        eq(FLOOR),
                        eq(true),
                        eq(false));

        when(records.markLeaveReminded(eq(ID), any())).thenReturn(false);
        assertThat(service.remindDue()).isZero();
    }

    @Test
    void remindDue_aFarAwayOrAlreadyDecidedRequestIsNotReminded() {
        var far = open(leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null)));
        var decided = new Item(X, null, Result.APPROVED, null, null, null);
        var none = row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, decided));
        leavesAre(far, none);

        assertThat(service.remindDue()).isZero();
        verify(records, never()).markLeaveReminded(anyLong(), any());
    }

    @Test
    void remindDue_aDayItemUsesItsStartOfDayAndAMissingShiftUsesNow() {
        var day = open(leave(LeaveKind.BY_DAY, "FACILITY", null, pending(null, TODAY)));
        shiftById.remove(X);
        var gone = row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_SHIFT, "AREA", 8L, pending(X, null)));
        leavesAre(day, gone);
        when(records.markLeaveReminded(anyLong(), any())).thenReturn(true);

        assertThat(service.remindDue()).isEqualTo(2);
        verify(notices)
                .send(
                        eq("M09.LEAVE_REQUEST"),
                        eq(ID),
                        eq("REQUEST_DUE_SOON"),
                        anyString(),
                        eq(List.of(GIVER)),
                        eq(null),
                        eq(true),
                        eq(true));
        verify(notices)
                .send(
                        eq("M09.LEAVE_REQUEST"),
                        eq(ID),
                        eq("REQUEST_DUE_SOON"),
                        anyString(),
                        eq(List.of(GIVER)),
                        eq(8L),
                        eq(true),
                        eq(false));
    }

    // ---- onSchedulePublished -------------------------------------------------------------------------------------

    private SchedulePublished published() {
        return new SchedulePublished(5L, List.of(), NOW, List.of());
    }

    private ShiftSchedule schedule() {
        return new ShiftSchedule(5L, YearMonth.of(2026, 11), "FLOOR", FLOOR, "PUBLISHED", 1L, 0);
    }

    @Test
    void onSchedulePublished_aDayLeaveInTheMonthTurnsIntoRequestsOnTheShiftsOfThatStaff() {
        var date = LocalDate.of(2026, 11, 20);
        var start = startOfDay(date);
        when(shifts.schedule(5L, false)).thenReturn(schedule());
        shiftById.put(40L, shift(40L, start, "PUBLISHED", null, "FLOOR", FLOOR));
        shiftById.put(41L, shift(41L, start, "PUBLISHED", null, "FLOOR", FLOOR));
        shiftById.put(42L, shift(42L, start.plus(Duration.ofDays(2)), "PUBLISHED", null, "FLOOR", FLOOR));
        members.put(40L, List.of(member(GIVER)));
        members.put(41L, List.of(member(RECIPIENT)));
        members.put(42L, List.of(member(GIVER)));
        when(shifts.scheduleShifts(5L)).thenReturn(List.of(shiftById.get(40L), shiftById.get(41L), shiftById.get(42L)));
        var decided = new Item(null, date.plusDays(1), Result.APPROVED, null, null, null);
        var otherMonth = pending(null, LocalDate.of(2026, 12, 3));
        var row = row(
                SwapStatus.PENDING_APPROVAL,
                leave(LeaveKind.BY_DAY, "FLOOR", FLOOR, pending(null, date), decided, otherMonth));
        when(records.leaves(any())).thenReturn(List.of(row));

        service.onSchedulePublished(published());

        verify(records).releaseDay(GIVER, date);
        verify(records).acquire(40L, GIVER, ID, ACCOUNT);
        verify(records, never()).acquire(eq(41L), anyLong(), anyLong(), anyLong());
        verify(records).updateLeave(eq(row), eq(SwapStatus.PENDING_APPROVAL), any(), eq(false));
    }

    @Test
    void onSchedulePublished_aDayWithoutAShiftOfTheStaffKeepsTheKindAndOtherLeavesAreSkipped() {
        var date = LocalDate.of(2026, 11, 20);
        when(shifts.schedule(5L, false)).thenReturn(schedule());
        when(shifts.scheduleShifts(5L)).thenReturn(List.of());
        var day = row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_DAY, "FLOOR", FLOOR, pending(null, date)));
        var byShift = row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null)));
        var otherScope = row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_DAY, "AREA", FLOOR, pending(null, date)));
        var otherId = row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_DAY, "FLOOR", 99L, pending(null, date)));
        var untouched = row(
                SwapStatus.PENDING_APPROVAL,
                leave(LeaveKind.BY_DAY, "FLOOR", FLOOR, pending(null, LocalDate.of(2026, 12, 3))));
        when(records.leaves(any())).thenReturn(List.of(day, byShift, otherScope, otherId, untouched));

        service.onSchedulePublished(published());

        verify(records, times(1)).updateLeave(any(), any(), any(), eq(false));
        verify(records).updateLeave(eq(day), any(), any(), eq(false));
    }

    // ---- ApprovedLeaveDayPort ------------------------------------------------------------------------------------

    @Test
    void approvedLeaveDay_followsTheRecordedLeaveDays() {
        when(records.hasLeaveDay(GIVER, TODAY)).thenReturn(true);

        assertThat(service.approvedLeaveDay(GIVER, TODAY)).isTrue();
        assertThat(service.approvedLeaveDay(RECIPIENT, TODAY)).isFalse();
    }

    @Test
    void pendingLeaveDayStaff_listsDistinctStaffWithAPendingDayInThatMonthAndScope() {
        var december = LocalDate.of(2026, 12, 3);
        var match = row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_DAY, "FLOOR", FLOOR, pending(null, december)));
        var byShift = row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null)));
        var otherMonth = row(
                SwapStatus.PENDING_APPROVAL,
                leave(LeaveKind.BY_DAY, "FLOOR", FLOOR, pending(null, LocalDate.of(2027, 1, 3))));
        var otherScope =
                row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_DAY, "AREA", FLOOR, pending(null, december)));
        var otherId = row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_DAY, "FLOOR", 99L, pending(null, december)));
        var decided = new Item(null, december.plusDays(1), Result.APPROVED, null, null, null);
        var notPending = row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_DAY, "FLOOR", FLOOR, decided));
        when(records.leaves(any()))
                .thenReturn(List.of(match, match, byShift, otherMonth, otherScope, otherId, notPending));

        assertThat(service.pendingLeaveDayStaff("FLOOR", FLOOR, YearMonth.of(2026, 12)))
                .containsExactly(GIVER);
    }

    // ---- đọc -------------------------------------------------------------------------------------------------------

    @Test
    void list_showsOnlyTheRequestsOfTheCallerOrOnesTheyMayApproveNewestFirst() {
        var mine = row(SwapStatus.PENDING_APPROVAL, leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null)));
        var otherDetail = new LeaveDetail(
                ID + 1,
                LeaveKind.BY_SHIFT,
                RECIPIENT,
                "FLOOR",
                FLOOR,
                901L,
                false,
                "r",
                List.of(pending(Y, null)),
                null,
                false,
                null,
                null);
        var others = row(SwapStatus.APPLIED, otherDetail);
        when(records.leaves(any())).thenReturn(List.of(mine, others));

        var asStaff = service.list();
        assertThat(asStaff).extracting(v -> v.id()).containsExactly(ID);
        assertThat(asStaff.get(0).allowedCommands()).containsExactly("cancel");

        actAsApprover();
        var asManager = service.list();
        assertThat(asManager).extracting(v -> v.id()).containsExactly(ID + 1, ID);
        assertThat(asManager.get(0).allowedCommands()).isEmpty();
        assertThat(asManager.get(1).allowedCommands()).containsExactly("cancel", "approve", "reject");
    }

    @Test
    void get_anOutsiderGetsNotFoundAndTheFilerOrOwnerSeesTheRequest() {
        var detail = new LeaveDetail(
                ID,
                LeaveKind.BY_SHIFT,
                RECIPIENT,
                "FLOOR",
                FLOOR,
                ACCOUNT,
                true,
                "r",
                List.of(pending(X, null)),
                null,
                false,
                null,
                null);
        when(records.leave(ID)).thenReturn(row(SwapStatus.PENDING_APPROVAL, detail));

        var asFiler = service.get(ID);
        assertThat(asFiler.allowedCommands()).containsExactly("cancel");
        assertThat(asFiler.reason()).isEqualTo("r");

        when(me.accountId()).thenReturn(901L);
        assertThatThrownBy(() -> service.get(ID)).isInstanceOf(NotFoundException.class);

        when(me.staffId()).thenReturn(Optional.of(RECIPIENT));
        assertThat(service.get(ID).allowedCommands()).containsExactly("cancel");
    }

    @Test
    void preApproval_onlyAnApproverSeesTheEffectsOfEachShift() {
        shiftById.put(X, shift(X, X_START, "PUBLISHED", GIVER, "FLOOR", FLOOR));
        addCandidate();
        var detail = leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null), pending(null, TODAY.plusDays(2)));
        when(records.leave(ID)).thenReturn(row(SwapStatus.PENDING_APPROVAL, detail));
        assertThatThrownBy(() -> service.preApproval(ID)).isInstanceOf(NotFoundException.class);
        actAsApprover();

        var out = service.preApproval(ID);

        assertThat(out).hasSize(1);
        assertThat(out.get(0)).containsEntry("isLead", true);
        assertThat(out.get(0)).containsEntry("eligibleLeadCandidates", List.of(RECIPIENT));
    }

    private static StaffAssignment assignment(long id, long staffId, String status) {
        return new StaffAssignment(
                id,
                X,
                staffId,
                "RESIDENT",
                9L,
                4L,
                Role.NURSING_STAFF,
                "TASK",
                false,
                X_START,
                X_START,
                status,
                null,
                "MANUAL",
                0);
    }

    @Test
    void preApproval_listsTheOverlappingTripsOfTheStaffAndTheirAssignments() {
        var detail = leave(LeaveKind.BY_SHIFT, "FLOOR", FLOOR, pending(X, null));
        when(records.leave(ID)).thenReturn(row(SwapStatus.PENDING_APPROVAL, detail));
        actAsApprover();
        var mine = new TripInShiftView(1L, List.of(GIVER), X_START, List.of(), X_START);
        var other = new TripInShiftView(2L, List.of(RECIPIENT), X_START, List.of(), X_START);
        when(tripPort.inShift(anyLong(), any(), any())).thenReturn(List.of(mine, other));
        when(assignments.inShift(anyLong(), anyBoolean()))
                .thenReturn(List.of(
                        assignment(1L, GIVER, "ACTIVE"),
                        assignment(2L, GIVER, "ENDED"),
                        assignment(3L, RECIPIENT, "ACTIVE")));

        var out = service.preApproval(ID).get(0);

        assertThat(out.get("overlappingTrips")).isEqualTo(List.of(Map.of("tripId", 1L)));
        assertThat(out.get("assignments")).isEqualTo(List.of(1L));
    }

    @Test
    void preApproval_aShiftWithoutAScopeHasNoTripsAndWithoutTheTripModuleNeitherDoes() {
        shiftById.put(X, shift(X, X_START, "PUBLISHED", null, "FACILITY", null));
        var detail = leave(LeaveKind.BY_SHIFT, "FACILITY", null, pending(X, null));
        when(records.leave(ID)).thenReturn(row(SwapStatus.PENDING_APPROVAL, detail));
        actAsApprover();

        assertThat(service.preApproval(ID).get(0).get("overlappingTrips")).isEqualTo(List.of());
        assertThat(bare.preApproval(ID).get(0).get("overlappingTrips")).isEqualTo(List.of());
    }
}
