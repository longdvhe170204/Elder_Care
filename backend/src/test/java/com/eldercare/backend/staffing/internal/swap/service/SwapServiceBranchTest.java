package com.eldercare.backend.staffing.internal.swap.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.ReasonRequiredException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.staffing.api.spi.TripDutyPort;
import com.eldercare.backend.staffing.api.spi.TripInShiftView;
import com.eldercare.backend.staffing.internal.assignment.domain.StaffAssignment;
import com.eldercare.backend.staffing.internal.assignment.persistence.AssignmentStore;
import com.eldercare.backend.staffing.internal.assignment.service.AssignmentCommandPort;
import com.eldercare.backend.staffing.internal.ratio.service.StaffingRatioService;
import com.eldercare.backend.staffing.internal.shift.domain.ShiftMember;
import com.eldercare.backend.staffing.internal.shift.domain.WorkShift;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import com.eldercare.backend.staffing.internal.shift.service.ShiftCommandPort;
import com.eldercare.backend.staffing.internal.staff.domain.StaffProfile;
import com.eldercare.backend.staffing.internal.staff.persistence.StaffStore;
import com.eldercare.backend.staffing.internal.swap.domain.SwapDetail;
import com.eldercare.backend.staffing.internal.swap.domain.SwapKind;
import com.eldercare.backend.staffing.internal.swap.domain.SwapStatus;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import tools.jackson.databind.json.JsonMapper;

/** 015 FR-019 → FR-025, BR-M09-10: các nhánh của SwapService (lập, phản hồi, duyệt, hết hạn, nhắc, đọc, kiểm tra). */
class SwapServiceBranchTest {
    private static final Instant NOW = Instant.parse("2026-11-04T01:00:00Z");
    private static final Instant X_START = NOW.plus(Duration.ofDays(1));
    private static final Instant X_END = X_START.plus(Duration.ofHours(8));
    private static final long GIVER = 1L;
    private static final long RECIPIENT = 2L;
    private static final long APPROVER_STAFF = 3L;
    private static final long X = 10L;
    private static final long Y = 11L;
    private static final long ID = 500L;
    private static final long FLOOR = 7L;

    private final ShiftStore shifts = mock(ShiftStore.class);
    private final StaffStore staff = mock(StaffStore.class);
    private final AssignmentStore assignments = mock(AssignmentStore.class);
    private final AccountApi accounts = mock(AccountApi.class);
    private final ParameterApi parameters = mock(ParameterApi.class);
    private final PermissionApi permissions = mock(PermissionApi.class);
    private final CurrentUser me = mock(CurrentUser.class);
    private final BusinessTime time = mock(BusinessTime.class);
    private final ApprovalRequestApi approvals = mock(ApprovalRequestApi.class);
    private final SwapRecords records = mock(SwapRecords.class);
    private final ShiftCommandPort shiftPort = mock(ShiftCommandPort.class);
    private final AssignmentCommandPort assignmentPort = mock(AssignmentCommandPort.class);
    private final ShiftTaskApi taskApi = mock(ShiftTaskApi.class);
    private final TripDutyCommandApi tripCommands = mock(TripDutyCommandApi.class);
    private final TripDutyPort tripPort = mock(TripDutyPort.class);
    private final AuditLogApi audit = mock(AuditLogApi.class);
    private final SwapNotices notices = mock(SwapNotices.class);
    private final StaffingRatioService ratios = mock(StaffingRatioService.class);
    private final JsonMapper json = JsonMapper.builder().build();

    private final Map<Long, WorkShift> shiftById = new HashMap<>();
    private final Map<Long, List<ShiftMember>> members = new HashMap<>();
    private final Map<Long, List<WorkShift>> others = new HashMap<>();
    private final Map<Long, StaffProfile> profiles = new HashMap<>();
    private final Map<Long, AccountView> accountOf = new HashMap<>();
    private final Map<Long, String> approvalStatus = new HashMap<>();

    private SwapService service;
    private SwapService bare;

    @BeforeEach
    void setUp() {
        service = build(true);
        bare = build(false);
        when(time.now()).thenReturn(NOW);
        when(time.today()).thenReturn(LocalDate.of(2026, 11, 4));
        when(me.staffId()).thenReturn(Optional.of(GIVER));
        when(me.accountId()).thenReturn(900L);
        when(me.roles()).thenReturn(Set.of(Role.NURSING_STAFF));

        shiftById.put(X, shift(X, X_START, "PUBLISHED", null, FLOOR));
        shiftById.put(Y, shift(Y, X_START.plus(Duration.ofHours(1)), "PUBLISHED", null, FLOOR));
        when(shifts.shift(anyLong(), anyBoolean())).thenAnswer(call -> {
            var found = shiftById.get(call.<Long>getArgument(0));
            if (found == null) throw new NotFoundException();
            return found;
        });
        members.put(X, List.of(member(GIVER)));
        members.put(Y, List.of(member(RECIPIENT)));
        when(shifts.members(anyLong())).thenAnswer(call -> members.getOrDefault(call.<Long>getArgument(0), List.of()));
        when(shifts.forStaff(anyLong(), any(), anyBoolean()))
                .thenAnswer(call -> others.getOrDefault(call.<Long>getArgument(0), List.of()));
        when(shifts.staffRange(anyLong(), any(), any(), anyBoolean())).thenReturn(List.of());

        profiles.put(GIVER, profile(GIVER, "WORKING"));
        profiles.put(RECIPIENT, profile(RECIPIENT, "WORKING"));
        when(staff.find(anyLong())).thenAnswer(call -> Optional.ofNullable(profiles.get(call.<Long>getArgument(0))));
        accountOf.put(GIVER, account(GIVER, AccountStatus.ACTIVE, Role.NURSING_STAFF));
        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.ACTIVE, Role.NURSING_STAFF));
        when(accounts.byStaff(anyLong()))
                .thenAnswer(call -> Optional.ofNullable(accountOf.get(call.<Long>getArgument(0))));

        var threshold = mock(ParameterValue.class);
        when(threshold.asDuration()).thenReturn(Duration.ofHours(12));
        when(parameters.read(ParameterCode.CFG_M09_02)).thenReturn(threshold);
        var window = mock(ParameterValue.class);
        when(window.asDuration()).thenReturn(Duration.ofHours(2));
        when(parameters.read(ParameterCode.CFG_M09_11)).thenReturn(window);

        when(ratios.beforeAfter(anyLong(), any(), any())).thenReturn(Map.of("ok", true));
        when(assignments.inShift(anyLong(), anyBoolean())).thenReturn(List.of());
        when(assignmentPort.validate(anyLong(), any())).thenReturn(List.of());
        when(tripPort.inShift(anyLong(), any(), any())).thenReturn(List.of());

        var created = mock(ApprovalRequestView.class);
        when(created.id()).thenReturn(ID);
        when(approvals.create(any())).thenReturn(created);
        when(approvals.find(anyLong())).thenAnswer(call -> {
            var status = approvalStatus.getOrDefault(call.<Long>getArgument(0), SwapStatus.AWAITING_RECIPIENT);
            var view = mock(ApprovalRequestView.class);
            when(view.status()).thenReturn(status);
            return Optional.of(view);
        });
    }

    private SwapService build(boolean withOptionals) {
        return new SwapService(
                shifts,
                staff,
                assignments,
                accounts,
                parameters,
                permissions,
                provider(me),
                time,
                approvals,
                records,
                shiftPort,
                assignmentPort,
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

    // ---- dữ liệu mẫu
    // --------------------------------------------------------------------------------------------------

    private static WorkShift shift(long id, Instant start, String status, Long lead, Long scopeId) {
        return new WorkShift(
                id, 1L, 3L, start, start.plus(Duration.ofHours(8)), "FLOOR", scopeId, false, status, lead, false, 0);
    }

    private static ShiftMember member(long staffId) {
        return new ShiftMember(staffId, false, null, null, null, null, null);
    }

    private static StaffProfile profile(long id, String status) {
        return new StaffProfile(
                id, "Tên " + id, "Điều dưỡng", null, null, null, null, status, null, null, null, null, 0);
    }

    private static AccountView account(long staffId, AccountStatus status, Role... roles) {
        return new AccountView(900 + staffId, AccountType.STAFF, status, Set.of(roles), staffId);
    }

    private void setShift(WorkShift shift) {
        shiftById.put(shift.id(), shift);
    }

    private void useShiftX(String status, Instant start, Long lead, Long scopeId) {
        setShift(shift(X, start, status, lead, scopeId));
    }

    private static SwapDetail detail(SwapKind kind) {
        return new SwapDetail(
                ID,
                kind,
                GIVER,
                X,
                RECIPIENT,
                kind == SwapKind.MUTUAL ? Y : null,
                "lý do",
                null,
                null,
                null,
                null,
                false,
                X_START,
                null,
                null);
    }

    private SimpleRecord<SwapDetail> row(String status, SwapDetail detail) {
        return new SimpleRecord<>(77L, null, null, status, detail, null, null, "k", null, NOW, 1, 0);
    }

    private SimpleRecord<SwapDetail> openRow(String status, SwapKind kind) {
        var row = row(status, detail(kind));
        when(records.lockSwap(ID)).thenReturn(row);
        when(records.swap(ID)).thenReturn(row);
        approvalStatus.put(ID, status);
        return row;
    }

    private void actAsApprover() {
        when(me.staffId()).thenReturn(Optional.of(APPROVER_STAFF));
        when(me.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
    }

    private void actAsRecipient() {
        when(me.staffId()).thenReturn(Optional.of(RECIPIENT));
    }

    private static Reason reason() {
        return new Reason("Có việc gia đình");
    }

    private static void assertCode(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, String code) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo(code));
    }

    private StaffAssignment assignment(long id, long staffId, String status) {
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
                X_END,
                status,
                null,
                "MANUAL",
                0);
    }

    // ---- create: kiểm đầu vào
    // -------------------------------------------------------------------------------------------

    @Test
    void create_aNonStaffAccountIsDenied() {
        when(me.staffId()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason()))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void create_aMutualSwapNeedsTheRecipientShiftAndATakeOverMustNotHaveOne() {
        assertCode(() -> service.create(SwapKind.MUTUAL, X, RECIPIENT, null, reason()), "INVALID_SHIFT");
        assertCode(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, Y, reason()), "INVALID_SHIFT");
    }

    @Test
    void create_theShiftMustBePublishedAndNotYetStarted() {
        useShiftX("DRAFT", X_START, null, FLOOR);
        assertCode(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason()), "INVALID_SHIFT");

        useShiftX("PUBLISHED", NOW.minusSeconds(60), null, FLOOR);
        assertCode(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason()), "INVALID_SHIFT");
    }

    @Test
    void create_theGiverMustBePresentInTheShift() {
        members.put(X, List.of());
        assertCode(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason()), "INVALID_SHIFT");

        members.put(X, List.of(new ShiftMember(GIVER, false, NOW.minusSeconds(60), null, null, null, null)));
        assertCode(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason()), "INVALID_SHIFT");
    }

    @Test
    void create_aMutualSwapNeedsTwoShiftsOfTheSameScope() {
        setShift(new WorkShift(Y, 1L, 3L, X_START, X_END, "AREA", FLOOR, false, "PUBLISHED", null, false, 0));
        assertCode(() -> service.create(SwapKind.MUTUAL, X, RECIPIENT, Y, reason()), "DIFFERENT_SCOPE");

        setShift(new WorkShift(Y, 1L, 3L, X_START, X_END, "FLOOR", 8L, false, "PUBLISHED", null, false, 0));
        assertCode(() -> service.create(SwapKind.MUTUAL, X, RECIPIENT, Y, reason()), "DIFFERENT_SCOPE");
    }

    @Test
    void create_theRecipientShiftMustBeSwappableAndTheRecipientPresentInIt() {
        setShift(shift(Y, X_START, "DRAFT", null, FLOOR));
        assertCode(() -> service.create(SwapKind.MUTUAL, X, RECIPIENT, Y, reason()), "INVALID_SHIFT");

        setShift(shift(Y, X_START, "PUBLISHED", null, FLOOR));
        members.put(Y, List.of());
        assertCode(() -> service.create(SwapKind.MUTUAL, X, RECIPIENT, Y, reason()), "INVALID_SHIFT");

        members.put(Y, List.of(member(RECIPIENT), member(GIVER)));
        assertCode(() -> service.create(SwapKind.MUTUAL, X, RECIPIENT, Y, reason()), "INVALID_RECIPIENT");
    }

    @Test
    void create_theRecipientMustBeAnotherWorkingColleagueWithAnOpenAccountAndASharedRole() {
        assertCode(() -> service.create(SwapKind.TAKE_OVER, X, GIVER, null, reason()), "INVALID_RECIPIENT");

        profiles.remove(RECIPIENT);
        assertThatThrownBy(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason()))
                .isInstanceOf(NotFoundException.class);
        profiles.put(RECIPIENT, profile(RECIPIENT, "WORKING"));

        accountOf.remove(RECIPIENT);
        assertCode(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason()), "INVALID_RECIPIENT");
        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.LOCKED, Role.NURSING_STAFF));
        assertCode(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason()), "INVALID_RECIPIENT");
        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.ACTIVE, Role.NURSING_STAFF));

        profiles.put(RECIPIENT, profile(RECIPIENT, "ON_LEAVE"));
        assertCode(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason()), "INVALID_RECIPIENT");
        profiles.put(RECIPIENT, profile(RECIPIENT, "WORKING"));

        members.put(X, List.of(member(GIVER), member(RECIPIENT)));
        assertCode(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason()), "INVALID_RECIPIENT");
        members.put(X, List.of(member(GIVER)));

        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.ACTIVE, Role.CAREGIVER));
        assertCode(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason()), "ROLE_MISMATCH");
        accountOf.remove(GIVER);
        assertCode(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason()), "ROLE_MISMATCH");
    }

    @Test
    void create_anOverlapOfTheRecipientBlocksTheRequest() {
        others.put(RECIPIENT, List.of(shift(20, X_START.plus(Duration.ofHours(1)), "PUBLISHED", null, FLOOR)));

        assertThatThrownBy(() -> service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason()))
                .isInstanceOf(ConditionNotMetException.class);
        verify(approvals, never()).create(any());
    }

    @Test
    void create_aTakeOverIsSavedLockedAndNotified() {
        var created = service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason());

        assertThat(created.id()).isEqualTo(ID);
        assertThat(created.checks().blocked()).isFalse();
        verify(records).acquire(X, GIVER, ID, 900L);
        verify(records, never()).acquire(eq(Y), anyLong(), anyLong(), anyLong());
        verify(records).createSwap(any(), eq(SwapStatus.AWAITING_RECIPIENT), eq(900L));
        verify(approvals).applyExtendedTransition(eq(ID), eq(SwapHandler.WAIT_RECIPIENT), any());
        verify(notices)
                .send(
                        anyString(),
                        eq(ID),
                        eq("SWAP_REQUESTED"),
                        anyString(),
                        eq(List.of(RECIPIENT)),
                        eq(FLOOR),
                        eq(false),
                        eq(false));
    }

    @Test
    void create_aMutualSwapLocksBothShiftsAndStartsAtTheEarlierOne() {
        setShift(shift(Y, X_START.minus(Duration.ofHours(2)), "PUBLISHED", null, FLOOR));

        service.create(SwapKind.MUTUAL, X, RECIPIENT, Y, reason());

        verify(records).acquire(X, GIVER, ID, 900L);
        verify(records).acquire(Y, RECIPIENT, ID, 900L);
        var captured = org.mockito.ArgumentCaptor.forClass(SwapDetail.class);
        verify(records).createSwap(captured.capture(), any(), anyLong());
        assertThat(captured.getValue().earliestStart()).isEqualTo(X_START.minus(Duration.ofHours(2)));
        assertThat(captured.getValue().shiftYId()).isEqualTo(Y);
    }

    @Test
    void create_aShiftWithoutAScopeIsStillSavedWithANullFloor() {
        useShiftX("PUBLISHED", X_START, null, null);

        service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason());

        verify(notices)
                .send(anyString(), eq(ID), eq("SWAP_REQUESTED"), anyString(), any(), eq(null), eq(false), eq(false));
    }

    // ---- kiểm tra FR-021 (evaluate) ---------------------------------------------------------------------------------

    @Test
    void create_aLongChainOfHoursIsReportedAsAWarningNotABlock() {
        others.put(RECIPIENT, List.of(shift(20, X_END, "PUBLISHED", null, FLOOR)));

        var created = service.create(SwapKind.TAKE_OVER, X, RECIPIENT, null, reason());

        assertThat(created.checks().continuousHours()).hasSize(1);
        assertThat(created.checks().blocked()).isFalse();
    }

    @Test
    void create_aMutualSwapAlsoChecksTheGiversOwnOtherShifts() {
        others.put(GIVER, List.of(shift(21, X_START.plus(Duration.ofHours(1)), "PUBLISHED", null, FLOOR)));

        assertThatThrownBy(() -> service.create(SwapKind.MUTUAL, X, RECIPIENT, Y, reason()))
                .isInstanceOf(ConditionNotMetException.class);
    }

    @Test
    void checks_theLeadAfterTheSwapFollowsEligibility() {
        useShiftX("PUBLISHED", X_START, GIVER, FLOOR);
        openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.TAKE_OVER);
        actAsRecipient();

        var eligible = service.checks(ID);
        assertThat(eligible.leadAfterSwap()).containsKey("shiftX");
        @SuppressWarnings("unchecked")
        var shiftX = (Map<String, Object>) eligible.leadAfterSwap().get("shiftX");
        assertThat(shiftX).containsEntry("before", GIVER).containsEntry("after", RECIPIENT);

        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.ACTIVE, Role.CAREGIVER));
        @SuppressWarnings("unchecked")
        var needsChoice =
                (Map<String, Object>) service.checks(ID).leadAfterSwap().get("shiftX");
        assertThat(needsChoice).containsEntry("requiresChoice", true);
    }

    @Test
    void checks_aShiftWhoseLeadIsSomeoneElseKeepsItsLead() {
        useShiftX("PUBLISHED", X_START, 99L, FLOOR);
        openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.TAKE_OVER);
        actAsRecipient();

        @SuppressWarnings("unchecked")
        var shiftX = (Map<String, Object>) service.checks(ID).leadAfterSwap().get("shiftX");

        assertThat(shiftX).containsEntry("before", 99L).containsEntry("after", 99L);
    }

    @Test
    void checks_aRecipientWhoIsNotWorkingCannotBeTheLead() {
        useShiftX("PUBLISHED", X_START, GIVER, FLOOR);
        openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.TAKE_OVER);
        actAsRecipient();
        profiles.put(RECIPIENT, profile(RECIPIENT, "ON_LEAVE"));

        @SuppressWarnings("unchecked")
        var shiftX = (Map<String, Object>) service.checks(ID).leadAfterSwap().get("shiftX");
        assertThat(shiftX).containsEntry("requiresChoice", true);

        profiles.put(RECIPIENT, profile(RECIPIENT, "WORKING"));
        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.LOCKED, Role.NURSING_STAFF));
        @SuppressWarnings("unchecked")
        var locked = (Map<String, Object>) service.checks(ID).leadAfterSwap().get("shiftX");
        assertThat(locked).containsEntry("requiresChoice", true);

        accountOf.remove(RECIPIENT);
        @SuppressWarnings("unchecked")
        var noAccount = (Map<String, Object>) service.checks(ID).leadAfterSwap().get("shiftX");
        assertThat(noAccount).containsEntry("requiresChoice", true);
    }

    @Test
    void checks_assignmentsThatCannotMoveAreListedButTheMissingNameIsIgnored() {
        openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.TAKE_OVER);
        actAsRecipient();
        when(assignments.inShift(X, false))
                .thenReturn(List.of(
                        assignment(1, GIVER, "SCHEDULED"),
                        assignment(2, GIVER, "DONE"),
                        assignment(3, 99L, "SCHEDULED"),
                        assignment(4, GIVER, "SCHEDULED")));
        when(assignmentPort.validate(eq(X), any()))
                .thenReturn(List.of(new UnmetCondition("A", "Người nhận không có tên trong ca")))
                .thenReturn(
                        List.of(new UnmetCondition("B", "Thiếu chứng chỉ"), new UnmetCondition("C", "Điều kiện khác")));

        var all = service.checks(ID);

        assertThat(all.nonTransferableAssignments()).hasSize(1);
        assertThat(all.nonTransferableAssignments().get(0))
                .containsEntry("assignmentId", 4L)
                .containsEntry("reason", "Thiếu chứng chỉ");
    }

    @Test
    void checks_aMutualSwapAlsoChecksTheOtherShiftAssignmentsAndTrips() {
        openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.MUTUAL);
        actAsRecipient();
        var onY = new StaffAssignment(
                8,
                Y,
                RECIPIENT,
                "RESIDENT",
                9L,
                4L,
                Role.NURSING_STAFF,
                "TASK",
                false,
                X_START,
                X_END,
                "SCHEDULED",
                null,
                "MANUAL",
                0);
        when(assignments.inShift(Y, false)).thenReturn(List.of(onY));
        when(assignmentPort.validate(eq(Y), any())).thenReturn(List.of(new UnmetCondition("B", "Không phù hợp")));
        when(tripPort.inShift(eq(FLOOR), any(), any()))
                .thenReturn(List.of(new TripInShiftView(5L, List.of(GIVER, RECIPIENT), null, List.of(), null)));

        var all = service.checks(ID);

        assertThat(all.nonTransferableAssignments()).hasSize(1);
        assertThat(all.overlappingTrips()).hasSize(2);
        assertThat(all.leadAfterSwap()).containsKeys("shiftX", "shiftY");
        assertThat(all.staffingRatioBeforeAfter()).containsKeys("shiftX", "shiftY");
    }

    @Test
    void checks_tripsAreSkippedForAShiftWithoutAScopeOrWithoutThePerson() {
        useShiftX("PUBLISHED", X_START, null, null);
        openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.TAKE_OVER);
        actAsRecipient();
        assertThat(service.checks(ID).overlappingTrips()).isEmpty();

        useShiftX("PUBLISHED", X_START, null, FLOOR);
        when(tripPort.inShift(eq(FLOOR), any(), any()))
                .thenReturn(List.of(new TripInShiftView(5L, List.of(99L), null, List.of(), null)));
        assertThat(service.checks(ID).overlappingTrips()).isEmpty();
        assertThat(bare.checks(ID).overlappingTrips()).isEmpty();
    }

    @Test
    void checks_onlyAnApproverSeesTheMonthlyHoursAndOnlyAPartySeesNothingElse() {
        openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.MUTUAL);
        others.put(GIVER, List.of(shift(30, X_START.minus(Duration.ofDays(3)), "PUBLISHED", null, FLOOR)));
        others.put(RECIPIENT, List.of(shift(31, X_START.minus(Duration.ofDays(2)), "PUBLISHED", null, FLOOR)));

        actAsApprover();
        var forApprover = service.checks(ID);
        assertThat(forApprover.monthlyHours()).containsKeys("giver", "recipient");

        when(me.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        actAsRecipient();
        assertThat(service.checks(ID).monthlyHours()).isNull();
        when(me.staffId()).thenReturn(Optional.of(GIVER));
        assertThat(service.checks(ID).monthlyHours()).isNull();

        when(me.staffId()).thenReturn(Optional.of(99L));
        assertThatThrownBy(() -> service.checks(ID)).isInstanceOf(NotFoundException.class);
        when(me.staffId()).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.checks(ID)).isInstanceOf(NotFoundException.class);
    }

    // ---- accept, decline, withdraw
    // -------------------------------------------------------------------------------------

    @Test
    void accept_onlyTheRecipientOfARequestStillAwaitingCanAccept() {
        openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.TAKE_OVER);
        assertThatThrownBy(() -> service.accept(ID)).isInstanceOf(PermissionDeniedException.class);

        actAsRecipient();
        approvalStatus.put(ID, SwapStatus.PENDING_APPROVAL);
        assertCode(() -> service.accept(ID), "STATE_CHANGED");

        approvalStatus.remove(ID);
        when(approvals.find(ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.accept(ID)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void accept_aChangedShiftOrPersonMakesTheRequestStale() {
        openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.TAKE_OVER);
        actAsRecipient();

        useShiftX("DRAFT", X_START, null, FLOOR);
        assertCode(() -> service.accept(ID), "STATE_CHANGED");

        useShiftX("PUBLISHED", NOW.minusSeconds(1), null, FLOOR);
        assertCode(() -> service.accept(ID), "STATE_CHANGED");

        useShiftX("PUBLISHED", X_START, null, FLOOR);
        members.put(X, List.of());
        assertCode(() -> service.accept(ID), "STATE_CHANGED");

        members.put(X, List.of(member(GIVER), member(RECIPIENT)));
        assertCode(() -> service.accept(ID), "STATE_CHANGED");
        members.put(X, List.of(member(GIVER)));

        profiles.put(RECIPIENT, profile(RECIPIENT, "ON_LEAVE"));
        assertCode(() -> service.accept(ID), "STATE_CHANGED");
        profiles.put(RECIPIENT, profile(RECIPIENT, "WORKING"));
        profiles.put(GIVER, profile(GIVER, "ON_LEAVE"));
        assertCode(() -> service.accept(ID), "STATE_CHANGED");
        profiles.remove(GIVER);
        assertCode(() -> service.accept(ID), "STATE_CHANGED");
        profiles.put(GIVER, profile(GIVER, "WORKING"));

        shiftById.remove(X);
        assertCode(() -> service.accept(ID), "STATE_CHANGED");
    }

    @Test
    void accept_aMutualRequestIsStaleWhenTheOtherShiftChanged() {
        openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.MUTUAL);
        actAsRecipient();

        setShift(shift(Y, X_START, "DRAFT", null, FLOOR));
        assertCode(() -> service.accept(ID), "STATE_CHANGED");
        setShift(shift(Y, NOW.minusSeconds(5), "PUBLISHED", null, FLOOR));
        assertCode(() -> service.accept(ID), "STATE_CHANGED");
        setShift(shift(Y, X_START, "PUBLISHED", null, FLOOR));
        members.put(Y, List.of());
        assertCode(() -> service.accept(ID), "STATE_CHANGED");
        members.put(Y, List.of(member(RECIPIENT), member(GIVER)));
        assertCode(() -> service.accept(ID), "STATE_CHANGED");
    }

    @Test
    void accept_anOverlapFoundNowBlocksAndOtherwiseTheRequestMovesToApproval() {
        var row = openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.TAKE_OVER);
        actAsRecipient();
        others.put(RECIPIENT, List.of(shift(20, X_START.plus(Duration.ofHours(1)), "PUBLISHED", null, FLOOR)));
        assertThatThrownBy(() -> service.accept(ID)).isInstanceOf(ConditionNotMetException.class);

        others.clear();
        others.put(RECIPIENT, List.of(shift(20, X_END, "PUBLISHED", null, FLOOR)));
        var checks = service.accept(ID);

        assertThat(checks.monthlyHours()).isNull();
        verify(approvals).applyExtendedTransition(eq(ID), eq(SwapHandler.RECIPIENT_AGREED), any());
        verify(records).updateSwap(eq(row), eq(SwapStatus.PENDING_APPROVAL), any(), eq(false));
        verify(notices)
                .send(
                        anyString(),
                        eq(ID),
                        eq("SWAP_ACCEPTED"),
                        anyString(),
                        eq(List.of(GIVER)),
                        eq(FLOOR),
                        eq(true),
                        eq(false));
    }

    @Test
    void decline_releasesTheLocksAndTellsTheGiver() {
        var row = openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.MUTUAL);
        actAsRecipient();

        service.decline(ID, reason());

        verify(records).updateSwap(eq(row), eq(SwapStatus.RECIPIENT_DECLINED), any(), eq(true));
        verify(records).release(X, GIVER);
        verify(records).release(Y, RECIPIENT);
        verify(notices)
                .send(
                        anyString(),
                        eq(ID),
                        eq("SWAP_DECLINED"),
                        anyString(),
                        eq(List.of(GIVER)),
                        eq(null),
                        eq(false),
                        eq(false));
    }

    @Test
    void decline_wrongStatusOrWrongPersonIsRefused() {
        openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.TAKE_OVER);
        assertThatThrownBy(() -> service.decline(ID, reason())).isInstanceOf(PermissionDeniedException.class);

        actAsRecipient();
        approvalStatus.put(ID, SwapStatus.APPLIED);
        assertCode(() -> service.decline(ID, reason()), "STATE_CHANGED");
    }

    @Test
    void withdraw_theRecipientTakesBackAnAcceptanceWithOrWithoutAReason() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        actAsRecipient();

        service.withdraw(ID, null);
        service.withdraw(ID, reason());

        verify(approvals, org.mockito.Mockito.times(2))
                .applyExtendedTransition(eq(ID), eq(SwapHandler.RECIPIENT_DECLINED), any());
        verify(records, org.mockito.Mockito.times(2)).release(X, GIVER);
    }

    @Test
    void withdraw_needsThePendingStatusAndTheRecipient() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        assertThatThrownBy(() -> service.withdraw(ID, null)).isInstanceOf(PermissionDeniedException.class);

        actAsRecipient();
        approvalStatus.put(ID, SwapStatus.AWAITING_RECIPIENT);
        assertCode(() -> service.withdraw(ID, null), "STATE_CHANGED");
    }

    // ---- cancel
    // ------------------------------------------------------------------------------------------------------

    @Test
    void cancel_theGiverWithdrawsAnOpenRequestAndTheRecipientIsTold() {
        var row = openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);

        service.cancel(ID, reason());

        verify(approvals).applyExtendedTransition(eq(ID), eq(SwapHandler.CANCEL), any());
        verify(records).updateSwap(eq(row), eq(SwapStatus.CANCELLED), any(), eq(true));
        verify(notices)
                .send(
                        anyString(),
                        eq(ID),
                        eq("SWAP_CANCELLED"),
                        anyString(),
                        eq(List.of(RECIPIENT)),
                        eq(null),
                        eq(false),
                        eq(false));
    }

    @Test
    void cancel_aClosedRequestOrAnotherPersonIsRefused() {
        openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.TAKE_OVER);
        approvalStatus.put(ID, SwapStatus.APPLIED);
        assertCode(() -> service.cancel(ID, reason()), "STATE_CHANGED");

        approvalStatus.put(ID, SwapStatus.AWAITING_RECIPIENT);
        actAsRecipient();
        assertThatThrownBy(() -> service.cancel(ID, reason())).isInstanceOf(PermissionDeniedException.class);
    }

    // ---- reject
    // ----------------------------------------------------------------------------------------------------------

    @Test
    void reject_aManagerRejectsAndBothPartiesAreTold() {
        var row = openRow(SwapStatus.PENDING_APPROVAL, SwapKind.MUTUAL);
        actAsApprover();

        service.reject(ID, reason());

        verify(approvals).applyExtendedTransition(eq(ID), eq(SwapHandler.REJECT), any());
        verify(records).updateSwap(eq(row), eq(SwapStatus.REJECTED), any(), eq(true));
        verify(notices)
                .send(
                        anyString(),
                        eq(ID),
                        eq("SWAP_REJECTED"),
                        anyString(),
                        eq(List.of(GIVER, RECIPIENT)),
                        eq(null),
                        eq(false),
                        eq(false));
    }

    @Test
    void reject_wrongStatusAndPeopleWithoutApprovalRightsAreRefused() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        approvalStatus.put(ID, SwapStatus.AWAITING_RECIPIENT);
        actAsApprover();
        assertCode(() -> service.reject(ID, reason()), "STATE_CHANGED");

        approvalStatus.put(ID, SwapStatus.PENDING_APPROVAL);
        when(me.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        assertThatThrownBy(() -> service.reject(ID, reason())).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void reject_aFloorManagerNeedsTheScopedPermissionAndAScopedShift() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        when(me.roles()).thenReturn(Set.of(Role.FLOOR_MANAGER));
        when(permissions.hasPermission(any(), any(), any())).thenReturn(PermissionResult.denied(FailedLayer.SCOPE));
        assertThatThrownBy(() -> service.reject(ID, reason())).isInstanceOf(PermissionDeniedException.class);

        when(permissions.hasPermission(any(), any(), any())).thenReturn(PermissionResult.allowed(PermissionBasis.ROLE));
        service.reject(ID, reason());
        verify(approvals).applyExtendedTransition(eq(ID), eq(SwapHandler.REJECT), any());

        useShiftX("PUBLISHED", X_START, null, null);
        assertThatThrownBy(() -> service.reject(ID, reason())).isInstanceOf(PermissionDeniedException.class);
    }

    // ---- approve
    // ---------------------------------------------------------------------------------------------------------

    @Test
    void approve_aTakeOverMovesThePersonAndTheFutureAssignments() {
        var row = openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        actAsApprover();
        when(assignments.inShift(X, true))
                .thenReturn(List.of(
                        assignment(1, GIVER, "SCHEDULED"),
                        assignment(2, GIVER, "DONE"),
                        assignment(3, 99L, "SCHEDULED")));

        var notTransferred = service.approve(ID, new SwapService.Decision(null, null, null, false));

        assertThat(notTransferred).isEmpty();
        verify(shiftPort).addToShift(eq(X), eq(RECIPIENT), any(), eq(true));
        verify(shiftPort).leaveShift(eq(X), eq(GIVER), any());
        verify(shiftPort, never()).changeLead(anyLong(), anyLong(), any());
        verify(assignmentPort).create(eq(X), any(), any());
        verify(tripCommands).removeDuty(eq(GIVER), eq(X), any());
        verify(approvals).applyExtendedTransition(eq(ID), eq(SwapHandler.APPLY), any());
        verify(records).updateSwap(eq(row), eq(SwapStatus.APPLIED), any(), eq(true));
        verify(audit).write(any());
        verify(notices)
                .send(
                        anyString(),
                        eq(ID),
                        eq("SWAP_APPLIED"),
                        anyString(),
                        eq(List.of(GIVER, RECIPIENT)),
                        eq(FLOOR),
                        eq(false),
                        eq(false));
    }

    @Test
    void approve_assignmentsThatCannotMoveAreReportedAndTheirTasksEnded() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        actAsApprover();
        when(assignments.inShift(X, true)).thenReturn(List.of(assignment(1, GIVER, "SCHEDULED")));
        when(assignmentPort.validate(eq(X), any())).thenReturn(List.of(new UnmetCondition("C", "Thiếu chứng chỉ")));

        var notTransferred = service.approve(ID, new SwapService.Decision(null, null, null, false));

        assertThat(notTransferred).hasSize(1);
        assertThat(notTransferred.get(0)).containsEntry("assignmentId", 1L).containsEntry("reason", "Thiếu chứng chỉ");
        verify(taskApi).onAssignmentEnded(1L, X);
        verify(assignmentPort, never()).create(anyLong(), any(), any());
    }

    @Test
    void approve_withoutTheCareModuleNothingBreaks() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        actAsApprover();
        when(assignments.inShift(X, true)).thenReturn(List.of(assignment(1, GIVER, "SCHEDULED")));
        when(assignmentPort.validate(eq(X), any())).thenReturn(List.of(new UnmetCondition("C", "Thiếu chứng chỉ")));

        var notTransferred = bare.approve(ID, new SwapService.Decision(null, null, null, false));

        assertThat(notTransferred).hasSize(1);
        verify(taskApi, never()).onAssignmentEnded(anyLong(), anyLong());
        verify(tripCommands, never()).removeDuty(anyLong(), anyLong(), any());
    }

    @Test
    void approve_aMutualSwapMovesBothShiftsAndNamesTheLeads() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.MUTUAL);
        actAsApprover();
        useShiftX("PUBLISHED", X_START, GIVER, FLOOR);
        setShift(shift(Y, X_START.plus(Duration.ofHours(1)), "PUBLISHED", RECIPIENT, FLOOR));

        service.approve(ID, new SwapService.Decision(null, null, null, false));

        verify(shiftPort).addToShift(eq(X), eq(RECIPIENT), any(), eq(true));
        verify(shiftPort).addToShift(eq(Y), eq(GIVER), any(), eq(true));
        verify(shiftPort).changeLead(eq(X), eq(RECIPIENT), any());
        verify(shiftPort).changeLead(eq(Y), eq(GIVER), any());
        verify(records).release(Y, RECIPIENT);
    }

    @Test
    void approve_aSelfApprovalOrAWarningNeedsAReason() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        when(me.staffId()).thenReturn(Optional.of(GIVER));
        when(me.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));

        assertThatThrownBy(() -> service.approve(ID, new SwapService.Decision(null, null, null, false)))
                .isInstanceOf(ReasonRequiredException.class);
        assertThatThrownBy(() -> service.approve(ID, new SwapService.Decision("  ", null, null, false)))
                .isInstanceOf(ReasonRequiredException.class);

        service.approve(ID, new SwapService.Decision("Tự duyệt vì thiếu người", null, null, false));
        verify(audit).write(any());
    }

    @Test
    void approve_aLongChainNeedsAReasonAndAnExplicitConfirmation() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        actAsApprover();
        others.put(RECIPIENT, List.of(shift(20, X_END, "PUBLISHED", null, FLOOR)));

        assertThatThrownBy(() -> service.approve(ID, new SwapService.Decision(null, null, null, true)))
                .isInstanceOf(ReasonRequiredException.class);
        assertCode(
                () -> service.approve(ID, new SwapService.Decision("Chấp nhận", null, null, false)),
                "WARNING_CONFIRMATION_REQUIRED");

        service.approve(ID, new SwapService.Decision("Chấp nhận", null, null, true));
        verify(approvals).applyExtendedTransition(eq(ID), eq(SwapHandler.APPLY), any());
    }

    @Test
    void approve_anOverlapBlocksTheApprovalAndAStaleRequestIsRefused() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        actAsApprover();
        others.put(RECIPIENT, List.of(shift(20, X_START.plus(Duration.ofHours(1)), "PUBLISHED", null, FLOOR)));
        assertThatThrownBy(() -> service.approve(ID, new SwapService.Decision(null, null, null, false)))
                .isInstanceOf(ConditionNotMetException.class);

        others.clear();
        useShiftX("DRAFT", X_START, null, FLOOR);
        assertCode(() -> service.approve(ID, new SwapService.Decision(null, null, null, false)), "STATE_CHANGED");

        approvalStatus.put(ID, SwapStatus.AWAITING_RECIPIENT);
        assertCode(() -> service.approve(ID, new SwapService.Decision(null, null, null, false)), "STATE_CHANGED");
    }

    @Test
    void approve_aPersonWithoutApprovalRightsIsRefused() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        when(me.roles()).thenReturn(Set.of(Role.CAREGIVER));

        assertThatThrownBy(() -> service.approve(ID, new SwapService.Decision(null, null, null, false)))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void approve_whenTheGiverWasLeadTheRecipientTakesOverOnlyIfEligible() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        actAsApprover();
        useShiftX("PUBLISHED", X_START, GIVER, FLOOR);
        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.ACTIVE, Role.CAREGIVER));

        assertCode(() -> service.approve(ID, new SwapService.Decision(null, null, null, false)), "LEAD_REQUIRED");
        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.ACTIVE, Role.NURSING_STAFF));
        service.approve(ID, new SwapService.Decision(null, null, null, false));
        verify(shiftPort).changeLead(eq(X), eq(RECIPIENT), any());
    }

    @Test
    void approve_aChosenLeadMustBeEligiblePresentAndNotTheLeavingPerson() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        actAsApprover();
        useShiftX("PUBLISHED", X_START, GIVER, FLOOR);
        profiles.put(40L, profile(40, "WORKING"));
        accountOf.put(40L, account(40, AccountStatus.ACTIVE, Role.FLOOR_MANAGER));

        // chọn chính người nhận nhưng người nhận không đủ điều kiện
        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.ACTIVE, Role.CAREGIVER));
        assertCode(() -> service.approve(ID, new SwapService.Decision(null, RECIPIENT, null, false)), "LEAD_REQUIRED");
        // chọn người khác nhưng chưa có tên trong ca
        assertCode(() -> service.approve(ID, new SwapService.Decision(null, 40L, null, false)), "LEAD_REQUIRED");
        // chọn người khác đã có tên nhưng không đủ điều kiện
        members.put(X, List.of(member(GIVER), member(41L)));
        profiles.put(41L, profile(41, "WORKING"));
        accountOf.put(41L, account(41, AccountStatus.ACTIVE, Role.CAREGIVER));
        assertCode(() -> service.approve(ID, new SwapService.Decision(null, 41L, null, false)), "LEAD_REQUIRED");
        // chọn chính người nhường
        assertCode(() -> service.approve(ID, new SwapService.Decision(null, GIVER, null, false)), "LEAD_REQUIRED");

        // chọn người khác đủ điều kiện và đã có tên
        members.put(X, List.of(member(GIVER), member(40L)));
        service.approve(ID, new SwapService.Decision(null, 40L, null, false));
        verify(shiftPort).changeLead(eq(X), eq(40L), any());
    }

    @Test
    void approve_aChosenLeadWhoIsTheEligibleRecipientIsAccepted() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        actAsApprover();
        useShiftX("PUBLISHED", X_START, GIVER, FLOOR);

        service.approve(ID, new SwapService.Decision(null, RECIPIENT, null, false));

        verify(shiftPort).changeLead(eq(X), eq(RECIPIENT), any());
    }

    @Test
    void approve_theSecondShiftOfAMutualSwapAlsoNeedsALead() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.MUTUAL);
        actAsApprover();
        setShift(shift(Y, X_START.plus(Duration.ofHours(1)), "PUBLISHED", RECIPIENT, FLOOR));
        accountOf.put(GIVER, account(GIVER, AccountStatus.ACTIVE, Role.CAREGIVER));

        assertThatThrownBy(() -> service.approve(ID, new SwapService.Decision(null, null, null, false)))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.getMessage()).contains("ca Y"));
    }

    @Test
    void approve_theFirstShiftWithoutAnEligibleLeadMentionsShiftX() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);
        actAsApprover();
        useShiftX("PUBLISHED", X_START, GIVER, FLOOR);
        accountOf.put(RECIPIENT, account(RECIPIENT, AccountStatus.ACTIVE, Role.CAREGIVER));

        assertThatThrownBy(() -> service.approve(ID, new SwapService.Decision(null, null, null, false)))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.getMessage()).contains("ca X"));
    }

    // ---- đồng bộ, hết hạn, nhắc
    // ---------------------------------------------------------------------------------------

    @Test
    void syncClosedByGenericCommand_copiesTheStatusOnlyForAnOpenRequest() {
        var open = row(SwapStatus.PENDING_APPROVAL, detail(SwapKind.MUTUAL));
        when(records.findSwap(1L)).thenReturn(Optional.of(open));
        when(records.findSwap(2L)).thenReturn(Optional.of(row(SwapStatus.APPLIED, detail(SwapKind.TAKE_OVER))));
        when(records.findSwap(3L)).thenReturn(Optional.empty());

        service.syncClosedByGenericCommand(1L, SwapStatus.CANCELLED);
        service.syncClosedByGenericCommand(2L, SwapStatus.CANCELLED);
        service.syncClosedByGenericCommand(3L, SwapStatus.CANCELLED);

        verify(records).updateSwap(eq(open), eq(SwapStatus.CANCELLED), any(), eq(true));
        verify(records).release(X, GIVER);
        verify(records).release(Y, RECIPIENT);
        verify(records, org.mockito.Mockito.times(1)).updateSwap(any(), anyString(), any(), anyBoolean());
    }

    @Test
    void expireDue_expiresRequestsWhoseShiftHasStartedOrIsNoLongerValid() {
        var late = row(SwapStatus.PENDING_APPROVAL, detail(SwapKind.MUTUAL));
        var fine = row(SwapStatus.AWAITING_RECIPIENT, detail(SwapKind.TAKE_OVER));
        var closed = row(SwapStatus.APPLIED, detail(SwapKind.TAKE_OVER));
        var started = new SwapDetail(
                ID,
                SwapKind.TAKE_OVER,
                GIVER,
                X,
                RECIPIENT,
                null,
                "x",
                null,
                null,
                null,
                null,
                false,
                NOW.minusSeconds(10),
                null,
                null);
        var due = row(SwapStatus.AWAITING_RECIPIENT, started);
        when(records.swaps(any())).thenReturn(List.of(fine, closed, due, late));
        when(records.lockSwap(ID)).thenReturn(fine, closed, due, late);

        int count = service.expireDue();

        assertThat(count).isEqualTo(1);
        verify(approvals).applyExtendedTransition(eq(ID), eq(SwapHandler.EXPIRE), any());
        verify(notices)
                .send(anyString(), eq(ID), eq("SWAP_EXPIRED"), anyString(), any(), eq(null), eq(false), eq(false));
    }

    @Test
    void expireDue_aRequestThatIsNoLongerValidExpiresEvenBeforeItsTime() {
        var future = row(SwapStatus.AWAITING_RECIPIENT, detail(SwapKind.TAKE_OVER));
        when(records.swaps(any())).thenReturn(List.of(future));
        when(records.lockSwap(ID)).thenReturn(future);
        useShiftX("DRAFT", X_START, null, FLOOR);

        assertThat(service.expireDue()).isEqualTo(1);
    }

    @Test
    void expireDue_withNothingOpenDoesNothing() {
        when(records.swaps(any())).thenReturn(List.of());

        assertThat(service.expireDue()).isZero();
    }

    @Test
    void remindDue_remindsTheRightPeopleOncePerStep() {
        var soon = new SwapDetail(
                ID,
                SwapKind.TAKE_OVER,
                GIVER,
                X,
                RECIPIENT,
                null,
                "x",
                null,
                null,
                null,
                null,
                false,
                NOW.plus(Duration.ofHours(1)),
                null,
                null);
        var awaiting = row(SwapStatus.AWAITING_RECIPIENT, soon);
        when(records.swaps(any())).thenReturn(List.of(awaiting));
        when(records.lockSwap(ID)).thenReturn(awaiting);

        assertThat(service.remindDue()).isEqualTo(1);

        verify(notices)
                .send(
                        anyString(),
                        eq(ID),
                        eq("REQUEST_DUE_SOON"),
                        anyString(),
                        eq(List.of(RECIPIENT, GIVER)),
                        eq(FLOOR),
                        eq(false),
                        eq(false));
        verify(records).updateSwap(eq(awaiting), eq(SwapStatus.AWAITING_RECIPIENT), any(), eq(false));
    }

    @Test
    void remindDue_aRequestPendingApprovalRemindsTheGiverAndTheFloorManager() {
        var soon = new SwapDetail(
                ID,
                SwapKind.TAKE_OVER,
                GIVER,
                X,
                RECIPIENT,
                null,
                "x",
                null,
                null,
                null,
                null,
                false,
                NOW.plus(Duration.ofHours(1)),
                null,
                null);
        var pending = row(SwapStatus.PENDING_APPROVAL, soon);
        when(records.swaps(any())).thenReturn(List.of(pending));
        when(records.lockSwap(ID)).thenReturn(pending);

        service.remindDue();

        verify(notices)
                .send(
                        anyString(),
                        eq(ID),
                        eq("REQUEST_DUE_SOON"),
                        anyString(),
                        eq(List.of(GIVER)),
                        eq(FLOOR),
                        eq(true),
                        eq(false));
    }

    @Test
    void remindDue_skipsRequestsAlreadyRemindedTooEarlyOrClosedMeanwhile() {
        var tooEarly = row(SwapStatus.AWAITING_RECIPIENT, detail(SwapKind.TAKE_OVER)); // ca bắt đầu sau 24 giờ
        var remindedDetail = detail(SwapKind.TAKE_OVER).reminded(NOW.minusSeconds(60));
        var already = row(SwapStatus.AWAITING_RECIPIENT, remindedDetail);
        var soon = new SwapDetail(
                ID,
                SwapKind.TAKE_OVER,
                GIVER,
                X,
                RECIPIENT,
                null,
                "x",
                null,
                null,
                null,
                null,
                false,
                NOW.plus(Duration.ofHours(1)),
                null,
                null);
        var closedByNow = row(SwapStatus.APPLIED, soon);
        var remindedByNow = row(SwapStatus.AWAITING_RECIPIENT, soon.reminded(NOW));
        when(records.swaps(any()))
                .thenReturn(List.of(
                        tooEarly,
                        already,
                        row(SwapStatus.AWAITING_RECIPIENT, soon),
                        row(SwapStatus.AWAITING_RECIPIENT, soon)));
        when(records.lockSwap(ID)).thenReturn(closedByNow, remindedByNow);

        assertThat(service.remindDue()).isZero();
        verify(notices, never())
                .send(anyString(), anyLong(), anyString(), anyString(), any(), any(), anyBoolean(), anyBoolean());
    }

    // ---- đọc: list, get, recipientShifts
    // -----------------------------------------------------------------------------

    @Test
    void list_showsRequestsOfThePartiesAndOfApproversNewestFirst() {
        var mine = row(SwapStatus.AWAITING_RECIPIENT, detail(SwapKind.TAKE_OVER));
        var older = new SimpleRecord<>(
                70L,
                null,
                null,
                SwapStatus.APPLIED,
                new SwapDetail(
                        ID - 1,
                        SwapKind.TAKE_OVER,
                        GIVER,
                        X,
                        RECIPIENT,
                        null,
                        "x",
                        "từ chối",
                        null,
                        null,
                        null,
                        false,
                        X_START,
                        null,
                        null),
                null,
                null,
                "k2",
                null,
                NOW,
                1,
                0);
        var other = new SimpleRecord<>(
                71L,
                null,
                null,
                SwapStatus.PENDING_APPROVAL,
                new SwapDetail(
                        ID + 7,
                        SwapKind.TAKE_OVER,
                        8L,
                        X,
                        9L,
                        null,
                        "x",
                        null,
                        null,
                        null,
                        null,
                        false,
                        X_START,
                        null,
                        null),
                null,
                null,
                "k3",
                null,
                NOW,
                1,
                0);
        when(records.swaps(any())).thenReturn(List.of(older, mine, other));

        var asGiver = service.list();
        assertThat(asGiver).extracting(v -> v.id()).containsExactly(ID, ID - 1);

        actAsApprover();
        var asApprover = service.list();
        assertThat(asApprover).extracting(v -> v.id()).containsExactly(ID + 7, ID, ID - 1);

        when(me.staffId()).thenReturn(Optional.empty());
        when(me.roles()).thenReturn(Set.of(Role.CAREGIVER));
        assertThat(service.list()).isEmpty();
    }

    @Test
    void list_anApproverWhoseShiftIsGoneDoesNotSeeTheRequest() {
        var other = new SimpleRecord<>(
                71L,
                null,
                null,
                SwapStatus.PENDING_APPROVAL,
                new SwapDetail(
                        ID + 7,
                        SwapKind.TAKE_OVER,
                        8L,
                        999L,
                        9L,
                        null,
                        "x",
                        null,
                        null,
                        null,
                        null,
                        false,
                        X_START,
                        null,
                        null),
                null,
                null,
                "k3",
                null,
                NOW,
                1,
                0);
        when(records.swaps(any())).thenReturn(List.of(other));
        actAsApprover();

        assertThat(service.list()).isEmpty();
    }

    @Test
    void get_showsTheViewToThePartiesAndApproversAndHidesItFromOthers() {
        var row = openRow(SwapStatus.AWAITING_RECIPIENT, SwapKind.TAKE_OVER);

        var asGiver = service.get(ID);
        assertThat(asGiver.allowedCommands()).containsExactly("cancel");

        actAsRecipient();
        var asRecipient = service.get(ID);
        assertThat(asRecipient.allowedCommands()).containsExactly("accept", "decline");

        actAsApprover();
        assertThat(service.get(ID).allowedCommands()).isEmpty();

        when(me.staffId()).thenReturn(Optional.empty());
        when(me.roles()).thenReturn(Set.of(Role.CAREGIVER));
        assertThatThrownBy(() -> service.get(ID)).isInstanceOf(NotFoundException.class);
        assertThat(row.status()).isEqualTo(SwapStatus.AWAITING_RECIPIENT);
    }

    @Test
    void get_theCommandsFollowTheStatusAndTheRole() {
        openRow(SwapStatus.PENDING_APPROVAL, SwapKind.TAKE_OVER);

        assertThat(service.get(ID).allowedCommands()).containsExactly("cancel");
        actAsRecipient();
        assertThat(service.get(ID).allowedCommands()).containsExactly("withdraw-acceptance");
        actAsApprover();
        assertThat(service.get(ID).allowedCommands()).containsExactly("approve", "reject");

        // người duyệt kiêm người nhường vẫn được duyệt khi có quyền
        when(me.staffId()).thenReturn(Optional.of(GIVER));
        when(me.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        assertThat(service.get(ID).allowedCommands()).containsExactly("cancel", "approve", "reject");
    }

    @Test
    void get_onlyTheGiverSeesTheDeclineReason() {
        var declined = new SwapDetail(
                ID,
                SwapKind.TAKE_OVER,
                GIVER,
                X,
                RECIPIENT,
                null,
                "x",
                "Bận việc",
                null,
                null,
                null,
                false,
                X_START,
                null,
                null);
        var row = row(SwapStatus.RECIPIENT_DECLINED, declined);
        when(records.swap(ID)).thenReturn(row);

        assertThat(service.get(ID).recipientDeclineReason()).isEqualTo("Bận việc");
        actAsRecipient();
        assertThat(service.get(ID).recipientDeclineReason()).isNull();
    }

    @Test
    void recipientShifts_listsOnlyPublishedFutureShiftsOfTheSameScopeThatAreFree() {
        var ok = shift(50, X_START.plus(Duration.ofDays(1)), "PUBLISHED", null, FLOOR);
        var draft = shift(51, X_START.plus(Duration.ofDays(1)), "DRAFT", null, FLOOR);
        var started = shift(52, NOW.minusSeconds(60), "PUBLISHED", null, FLOOR);
        var otherType = new WorkShift(53, 1L, 3L, X_START, X_END, "AREA", FLOOR, false, "PUBLISHED", null, false, 0);
        var otherScope = shift(54, X_START, "PUBLISHED", null, 8L);
        var same = shift(X, X_START, "PUBLISHED", null, FLOOR);
        var withGiver = shift(55, X_START, "PUBLISHED", null, FLOOR);
        var locked = shift(56, X_START, "PUBLISHED", null, FLOOR);
        members.put(55L, List.of(member(GIVER)));
        when(records.hasOpenLock(56L, RECIPIENT)).thenReturn(true);
        when(shifts.staffRange(eq(RECIPIENT), any(), any(), eq(true)))
                .thenReturn(List.of(ok, draft, started, otherType, otherScope, same, withGiver, locked));

        var result = service.recipientShifts(X, RECIPIENT);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).shiftId()).isEqualTo(50L);
    }

    @Test
    void recipientShifts_theGiverMustBePresentAndTheRecipientValid() {
        members.put(X, List.of());
        assertCode(() -> service.recipientShifts(X, RECIPIENT), "INVALID_SHIFT");

        members.put(X, List.of(member(GIVER)));
        assertCode(() -> service.recipientShifts(X, GIVER), "INVALID_RECIPIENT");

        when(me.staffId()).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.recipientShifts(X, RECIPIENT)).isInstanceOf(PermissionDeniedException.class);
        verify(shifts, atLeastOnce()).members(X);
    }
}
