package com.eldercare.backend.staffing.internal.handover.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.VersionMismatchException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.roombedallocation.api.dto.LocationView;
import com.eldercare.backend.roombedallocation.api.dto.RoomView;
import com.eldercare.backend.staffing.internal.assignment.service.AssignmentSources;
import com.eldercare.backend.staffing.internal.handover.domain.HandoverItem;
import com.eldercare.backend.staffing.internal.handover.domain.HandoverItemInput;
import com.eldercare.backend.staffing.internal.handover.domain.HandoverRecord;
import com.eldercare.backend.staffing.internal.handover.domain.HandoverSource;
import com.eldercare.backend.staffing.internal.handover.persistence.HandoverStore;
import com.eldercare.backend.staffing.internal.shift.domain.WorkShift;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import com.eldercare.backend.staffing.internal.staff.domain.StaffProfile;
import com.eldercare.backend.staffing.internal.staff.persistence.StaffStore;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;

/** Nhánh của {@link HandoverService}: đọc, quyền xem, lập, thêm, sửa, xóa, hoàn tất, xác nhận, ý kiến và gửi lại. */
class HandoverServiceBranchTest {

    private static final Instant NOW = Instant.parse("2026-12-06T03:00:00Z");

    private HandoverStore store;
    private ShiftStore shifts;
    private StaffStore staff;
    private HandoverSources sources;
    private AssignmentSources positions;
    private LocationStructureApi structure;
    private CurrentUser user;
    private PermissionApi permissions;
    private HandoverAccess access;
    private ParameterApi parameters;
    private BusinessTime time;
    private AuditLogApi audit;
    private ApplicationEventPublisher events;
    private HandoverNotifications notifications;
    private HandoverContents contents;
    private Set<Role> roles;
    private WorkShift shift;
    private HandoverService service;

    @BeforeEach
    void setUp() {
        store = mock(HandoverStore.class);
        shifts = mock(ShiftStore.class);
        staff = mock(StaffStore.class);
        sources = mock(HandoverSources.class);
        positions = mock(AssignmentSources.class);
        structure = mock(LocationStructureApi.class);
        user = mock(CurrentUser.class);
        permissions = mock(PermissionApi.class);
        access = mock(HandoverAccess.class);
        parameters = mock(ParameterApi.class);
        time = mock(BusinessTime.class);
        audit = mock(AuditLogApi.class);
        events = mock(ApplicationEventPublisher.class);
        notifications = mock(HandoverNotifications.class);
        contents = mock(HandoverContents.class);
        roles = new HashSet<>(Set.of(Role.NURSING_HOME_MANAGER));
        when(user.roles()).thenAnswer(i -> roles);
        when(user.staffId()).thenReturn(Optional.of(500L));
        when(user.accountId()).thenReturn(7L);
        when(time.now()).thenReturn(NOW);
        ParameterValue gap = mock(ParameterValue.class);
        when(gap.asDuration()).thenReturn(Duration.ofMinutes(30));
        when(parameters.read(ParameterCode.CFG_M09_09)).thenReturn(gap);
        when(positions.structure()).thenReturn(structure);
        shift = shift(1, "IN_PROGRESS", NOW.minusSeconds(3600), NOW.minusSeconds(60), "FLOOR", 10L);
        when(shifts.shift(anyLong(), anyBoolean())).thenReturn(shift);
        when(access.permitted(any(), any(), anyBoolean(), any())).thenReturn(true);
        when(staff.find(500L)).thenReturn(Optional.empty());
        service = new HandoverService(
                store,
                shifts,
                staff,
                sources,
                positions,
                provider(user),
                permissions,
                access,
                parameters,
                time,
                audit,
                events,
                notifications,
                contents);
    }

    private static WorkShift shift(long id, String status, Instant start, Instant end, String scopeType, Long scope) {
        return new WorkShift(id, 1, 1, start, end, scopeType, scope, true, status, null, false, 1);
    }

    private static HandoverRecord rec(String status, Instant finalized) {
        return new HandoverRecord(5, 1, null, 500, 7L, status, NOW.minusSeconds(900), finalized, null, 3);
    }

    private HandoverRecord stubRecord(String status, Instant finalized) {
        HandoverRecord record = rec(status, finalized);
        when(store.record(5L, false)).thenReturn(record);
        when(store.record(5L, true)).thenReturn(record);
        return record;
    }

    private void nextShift() {
        WorkShift next = shift(2, "PUBLISHED", NOW.plusSeconds(600), NOW.plusSeconds(4000), "FLOOR", 10L);
        when(shifts.floorRange(anyLong(), any(), any())).thenReturn(List.of(shift, next));
    }

    private static HandoverItem item(long id, String group, String sourceType, String sourceId, String note) {
        return new HandoverItem(
                id, 5, group, sourceType, sourceId, 20L, null, "mô tả", note, false, "FINALIZED", null, null);
    }

    private static HandoverItemInput input(
            String group, String type, String id, Long resident, Long room, boolean done) {
        return new HandoverItemInput(group, type, id, resident, room, "mô tả", "ghi chú", done);
    }

    private static HandoverSource src(
            String group, String type, String id, Long resident, Long room, String status, boolean critical) {
        return new HandoverSource(group, type, id, resident, room, "mô tả", status, critical, false, false, null, NOW);
    }

    private static void code(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, String errorCode) {
        assertThatThrownBy(call)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).errorCode())
                .isEqualTo(errorCode);
    }

    // --- quyền xem -------------------------------------------------------------------------------------------

    @Test
    void record_returnsForAllowedRoleAndPermission() {
        HandoverRecord record = stubRecord("DRAFT", null);
        assertThat(service.record(5)).isEqualTo(record);
    }

    @Test
    void record_roleOutsideTheAllowedSetIsNotFound() {
        stubRecord("DRAFT", null);
        roles = Set.of(Role.OFFICE_STAFF);
        assertThatThrownBy(() -> service.record(5)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void record_withoutViewPermissionIsNotFound() {
        stubRecord("DRAFT", null);
        when(access.permitted(any(), any(), anyBoolean(), any())).thenReturn(false);
        assertThatThrownBy(() -> service.record(5)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void record_caregiverMaySeeWhenSomeItemBelongsToAVisibleResident() {
        stubRecord("DRAFT", null);
        roles = Set.of(Role.CAREGIVER);
        when(access.permitted(any(), any(), anyBoolean(), any())).thenReturn(false);
        when(store.items(5L)).thenReturn(List.of(item(1, "TASK", "M04.TASK", "9", null)));
        when(permissions.hasPermission(any(), any(), any()))
                .thenReturn(new PermissionResult(true, Optional.empty(), Optional.empty(), Optional.empty()));
        assertThat(service.record(5).id()).isEqualTo(5L);

        when(permissions.hasPermission(any(), any(), any()))
                .thenReturn(new PermissionResult(false, Optional.empty(), Optional.empty(), Optional.empty()));
        assertThatThrownBy(() -> service.record(5)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void record_presentInWindowOrReceiverCountsAsOwnMembership() {
        stubRecord("PREPARED", NOW.minusSeconds(100));
        nextShift();
        when(access.present(any(), any())).thenReturn(true);
        when(access.inWindow(any())).thenReturn(true);
        service.record(5);
        verify(access).permitted(eq(Operation.VIEW), any(), eq(true), any());

        when(access.inWindow(any())).thenReturn(false);
        when(access.receiver(any(), any())).thenReturn(true);
        service.record(5);
    }

    @Test
    void forShift_missingIsNotFoundAndFoundIsChecked() {
        assertThatThrownBy(() -> service.forShift(1)).isInstanceOf(NotFoundException.class);
        when(store.forShift(1L)).thenReturn(Optional.of(rec("DRAFT", null)));
        assertThat(service.forShift(1).id()).isEqualTo(5L);
    }

    @Test
    void target_usesTheShiftScope() {
        stubRecord("DRAFT", null);
        assertThat(service.target(5).floorAreaId()).isEqualTo(10L);
    }

    // --- đọc nội dung ----------------------------------------------------------------------------------------

    @Test
    void items_managerSeesAllCaregiverOnlyVisibleResidents() {
        stubRecord("DRAFT", null);
        HandoverItem a = item(1, "TASK", "M04.TASK", "1", null);
        HandoverItem b =
                new HandoverItem(2, 5, "TASK", "M04.TASK", "2", null, 4L, "d", null, false, "FINALIZED", null, null);
        when(contents.items(5L)).thenReturn(List.of(a, b));
        assertThat(service.items(5)).hasSize(2);

        roles = Set.of(Role.CAREGIVER);
        when(store.items(5L)).thenReturn(List.of(a));
        when(permissions.hasPermission(any(), any(), any()))
                .thenReturn(new PermissionResult(true, Optional.empty(), Optional.empty(), Optional.empty()));
        assertThat(service.items(5)).containsExactly(a);
    }

    @Test
    void assessments_filterByResidentVisibility() {
        stubRecord("DRAFT", null);
        Map<String, Object> row = Map.of("residentId", 20L);
        when(contents.assessments(5L)).thenReturn(List.of(row));
        assertThat(service.assessments(5)).hasSize(1);
        roles = Set.of(Role.CAREGIVER);
        when(store.items(5L)).thenReturn(List.of(item(1, "TASK", "M04.TASK", "1", null)));
        when(permissions.hasPermission(any(), any(), any()))
                .thenReturn(new PermissionResult(false, Optional.empty(), Optional.empty(), Optional.empty()));
        // người chăm sóc thấy bàn giao qua mục nhưng nhận định của người cao tuổi bị ẩn
        when(access.permitted(any(), any(), anyBoolean(), any())).thenReturn(true);
        assertThat(service.assessments(5)).isEmpty();
    }

    @Test
    void generalAndComments_caregiverDoesNotSeeComments() {
        stubRecord("DRAFT", null);
        when(contents.general(5L)).thenReturn("chung");
        when(contents.comments(5L)).thenReturn(List.of(Map.of("a", 1)));
        assertThat(service.general(5)).isEqualTo("chung");
        assertThat(service.comments(5)).hasSize(1);
        roles = Set.of(Role.CAREGIVER);
        assertThat(service.comments(5)).isEmpty();
    }

    @Test
    void visible_nullResidentIsHiddenFromCaregiver() {
        HandoverRecord record = rec("DRAFT", null);
        assertThat(service.visible(null, record)).isTrue();
        roles = Set.of(Role.CAREGIVER);
        assertThat(service.visible(null, record)).isFalse();
    }

    @Test
    void currentStates_emptyItemsGiveEmptyMap() {
        stubRecord("DRAFT", null);
        assertThat(service.currentStates(5)).isEmpty();
        HandoverItem a = item(1, "TASK", "M04.TASK", "1", null);
        when(contents.items(5L)).thenReturn(List.of(a));
        when(sources.current(any(), any()))
                .thenReturn(Map.of(1L, src("TASK", "M04.TASK", "1", 20L, null, "OPEN", false)));
        assertThat(service.currentStates(5)).containsKey(1L);
    }

    // --- nguồn gợi ý -----------------------------------------------------------------------------------------

    private HandoverSource at(HandoverSource s, Instant at) {
        return new HandoverSource(
                s.group(),
                s.sourceType(),
                s.sourceId(),
                s.residentId(),
                s.roomId(),
                s.description(),
                s.currentStatus(),
                s.critical(),
                false,
                s.dataUnavailable(),
                null,
                at);
    }

    @Test
    void sources_beforePreparationMarksTheIncludedOnes() {
        stubRecord("DRAFT", null);
        when(store.items(5L)).thenReturn(List.of(item(1, "TASK", "M04.TASK", "1", null)));
        when(sources.list(shift))
                .thenReturn(List.of(
                        src("TASK", "M04.TASK", "1", 20L, null, "OPEN", false),
                        src("TASK", "M04.TASK", "2", 20L, null, "OPEN", false),
                        src("FOLLOW_UP_ISSUE", "X", null, 20L, null, "OPEN", false)));
        List<HandoverSource> result = service.sources(5, false);
        assertThat(result).hasSize(3);
        assertThat(result.get(0).hasItem()).isTrue();
        assertThat(result.get(1).hasItem()).isFalse();
        assertThat(result.get(2).hasItem()).isFalse();
    }

    @Test
    void sources_caregiverDoesNotSeeRowsOfInvisibleResidents() {
        stubRecord("DRAFT", null);
        roles = Set.of(Role.CAREGIVER);
        when(access.permitted(any(), any(), anyBoolean(), any())).thenReturn(true);
        when(permissions.hasPermission(any(), any(), any()))
                .thenReturn(new PermissionResult(false, Optional.empty(), Optional.empty(), Optional.empty()));
        when(sources.list(shift)).thenReturn(List.of(src("TASK", "M04.TASK", "1", 20L, null, "OPEN", false)));
        assertThat(service.sources(5, false)).isEmpty();
    }

    @Test
    void sources_afterPreparationWithoutFinalizedTimeIsSkipped() {
        stubRecord("DRAFT", null);
        when(sources.list(shift)).thenReturn(List.of(src("TASK", "M04.TASK", "1", 20L, null, "OPEN", false)));
        assertThat(service.sources(5, true)).isEmpty();
    }

    @Test
    void sources_afterPreparationWithoutBaselineUsesTheEventTime() {
        stubRecord("PREPARED", NOW.minusSeconds(600));
        HandoverSource later = at(src("TASK", "M04.TASK", "1", 20L, null, "OPEN", false), NOW);
        HandoverSource earlier = at(src("TASK", "M04.TASK", "2", 20L, null, "OPEN", false), NOW.minusSeconds(900));
        HandoverSource noTime = at(src("TASK", "M04.TASK", "3", 20L, null, "OPEN", false), null);
        when(store.sourceKeys(5L)).thenReturn(Optional.empty());
        when(sources.list(shift)).thenReturn(List.of(later, earlier, noTime));
        assertThat(service.sources(5, true))
                .extracting(HandoverSource::sourceId)
                .containsExactly("1");
    }

    @Test
    void sources_afterPreparationWithBaselineSkipsKnownAndReportsUnavailableOnce() {
        stubRecord("PREPARED", NOW.minusSeconds(600));
        when(store.sourceKeys(5L)).thenReturn(Optional.of(Set.of("M04.TASK:1", "UNAVAILABLE:M04.DOSE")));
        HandoverSource known = src("TASK", "M04.TASK", "1", 20L, null, "OPEN", false);
        HandoverSource fresh = src("TASK", "M04.TASK", "9", 20L, null, "OPEN", false);
        HandoverSource unavailable1 = src("DOSE", "M04.DOSE", "1", 20L, null, "OPEN", false);
        HandoverSource unavailable2 = src("DOSE", "M04.DOSE", "2", 20L, null, "OPEN", false);
        HandoverSource gone =
                new HandoverSource("ALERT", "M07.ALERT", null, null, null, "x", null, false, false, true, null, null);
        when(sources.list(shift)).thenReturn(List.of(known, fresh, unavailable1, unavailable2, gone));
        List<HandoverSource> result = service.sources(5, true);
        assertThat(result).extracting(HandoverSource::sourceId).containsExactly("9", null, null);
        assertThat(result.get(1).dataUnavailable()).isTrue();
    }

    // --- lệnh cho phép ---------------------------------------------------------------------------------------

    @Test
    void allowedCommands_dependOnStatusAndRole() {
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(true);
        assertThat(service.allowedCommands(5)).containsExactly("addItem", "updateItem", "deleteItem", "assess");
        when(access.sender(any(), any())).thenReturn(true);
        assertThat(service.allowedCommands(5)).contains("complete");

        stubRecord("PREPARED", NOW);
        nextShift();
        assertThat(service.allowedCommands(5)).containsExactly("addItem");
        when(access.receiver(any(), any())).thenReturn(true);
        assertThat(service.allowedCommands(5)).containsExactly("addItem", "confirm", "comment");

        stubRecord("HAS_COMMENTS", NOW);
        assertThat(service.allowedCommands(5)).containsExactly("addItem", "supplementAndResubmit");
        when(access.sender(any(), any())).thenReturn(false);
        assertThat(service.allowedCommands(5)).isEmpty();

        stubRecord("CONFIRMED", NOW);
        assertThat(service.allowedCommands(5)).isEmpty();
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(false);
        assertThat(service.allowedCommands(5)).isEmpty();
    }

    @Test
    void canCreate_isAlwaysFalse() {
        assertThat(service.canCreate(1)).isFalse();
    }

    // --- createHandover --------------------------------------------------------------------------------------

    @Test
    void createHandover_shiftMustRequireHandoverAndBePublished() {
        when(shifts.shift(1L, true))
                .thenReturn(new WorkShift(1, 1, 1, NOW, NOW, "FLOOR", 10L, false, "IN_PROGRESS", null, false, 1));
        code(() -> service.createHandover(1), "CONDITION_NOT_MET");
        when(shifts.shift(1L, true))
                .thenReturn(new WorkShift(1, 1, 1, NOW, NOW, "FLOOR", 10L, true, "DRAFT", null, false, 1));
        code(() -> service.createHandover(1), "CONDITION_NOT_MET");
        when(shifts.shift(1L, true))
                .thenReturn(new WorkShift(1, 1, 1, NOW, NOW, "FLOOR", 10L, true, "CANCELLED", null, false, 1));
        code(() -> service.createHandover(1), "CONDITION_NOT_MET");
    }

    @Test
    void createHandover_needsSenderAndNoExistingHandover() {
        assertThatThrownBy(() -> service.createHandover(1)).isInstanceOf(PermissionDeniedException.class);
        when(access.sender(any(), any())).thenReturn(true);
        when(store.forShift(1L)).thenReturn(Optional.of(rec("DRAFT", null)));
        code(() -> service.createHandover(1), "HANDOVER_ALREADY_EXISTS");
    }

    @Test
    void createHandover_duplicateKeyIsReportedAsExisting() {
        when(access.sender(any(), any())).thenReturn(true);
        when(store.create(anyLong(), any(), anyLong(), anyLong(), any(), anyString()))
                .thenThrow(new DuplicateKeyException("x"));
        code(() -> service.createHandover(1), "HANDOVER_ALREADY_EXISTS");
    }

    @Test
    void createHandover_createsDraftAndLogsWithShiftLeadBasis() {
        when(access.sender(any(), any())).thenReturn(true);
        when(access.lead(any(), any())).thenReturn(true);
        nextShift();
        when(store.create(anyLong(), any(), anyLong(), anyLong(), any(), anyString()))
                .thenReturn(5L);
        stubRecord("DRAFT", null);
        assertThat(service.createHandover(1).status()).isEqualTo("DRAFT");
        verify(store).create(1L, 2L, 500L, 7L, NOW, "SHIFT_LEAD");
        verify(audit).write(any());
    }

    @Test
    void createHandover_withoutNextShiftStoresNullAndFloorManagerBasis() {
        when(access.sender(any(), any())).thenReturn(true);
        when(store.create(anyLong(), any(), anyLong(), anyLong(), any(), anyString()))
                .thenReturn(5L);
        stubRecord("DRAFT", null);
        service.createHandover(1);
        verify(store).create(1L, null, 500L, 7L, NOW, "FLOOR_MANAGER");
    }

    @Test
    void actor_withoutStaffProfileIsDenied() {
        when(access.sender(any(), any())).thenReturn(true);
        when(user.staffId()).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.createHandover(1)).isInstanceOf(PermissionDeniedException.class);
    }

    // --- addHandoverItem -------------------------------------------------------------------------------------

    @Test
    void addHandoverItem_permissionStateAndVersionGuards() {
        stubRecord("DRAFT", null);
        assertThatThrownBy(() ->
                        service.addHandoverItem(5, "\"3\"", input("FOLLOW_UP_ISSUE", null, null, 20L, null, false)))
                .isInstanceOf(PermissionDeniedException.class);
        stubRecord("PREPARED", NOW);
        assertThatThrownBy(() ->
                        service.addHandoverItem(5, "\"3\"", input("FOLLOW_UP_ISSUE", null, null, 20L, null, false)))
                .isInstanceOf(PermissionDeniedException.class);
        when(access.sender(any(), any())).thenReturn(true);
        assertThatThrownBy(() ->
                        service.addHandoverItem(5, "\"9\"", input("FOLLOW_UP_ISSUE", null, null, 20L, null, false)))
                .isInstanceOf(VersionMismatchException.class);
        stubRecord("CONFIRMED", NOW);
        code(
                () -> service.addHandoverItem(5, "\"3\"", input("FOLLOW_UP_ISSUE", null, null, 20L, null, false)),
                "STATE_CHANGED");
    }

    @Test
    void addHandoverItem_validationRules() {
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(true);
        for (HandoverItemInput bad : new HandoverItemInput[] {
            null,
            new HandoverItemInput(null, null, null, 20L, null, "d", null, false),
            new HandoverItemInput("FOLLOW_UP_ISSUE", null, null, 20L, null, " ", null, false),
            new HandoverItemInput("OTHER", null, null, 20L, null, "d", null, false),
            new HandoverItemInput("FOLLOW_UP_ISSUE", null, null, null, null, "d", null, false),
            new HandoverItemInput("FOLLOW_UP_ISSUE", "T", null, 20L, null, "d", null, false),
            new HandoverItemInput("FOLLOW_UP_ISSUE", null, "1", 20L, null, "d", null, false),
            new HandoverItemInput("TASK", null, null, 20L, null, "d", null, false)
        }) {
            code(() -> service.addHandoverItem(5, "\"3\"", bad), "CONDITION_NOT_MET");
        }
    }

    @Test
    void addHandoverItem_freeNoteNeedsResidentInTheShiftScope() {
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(true);
        code(
                () -> service.addHandoverItem(5, "\"3\"", input("FOLLOW_UP_ISSUE", null, null, 20L, null, false)),
                "OUTSIDE_SHIFT_SCOPE");
        when(positions.position(anyLong(), any()))
                .thenReturn(Optional.of(new LocationView(3L, "KV", 99L, "T", 1L, "P", 1, "G1")));
        code(
                () -> service.addHandoverItem(5, "\"3\"", input("FOLLOW_UP_ISSUE", null, null, 20L, null, false)),
                "OUTSIDE_SHIFT_SCOPE");
        when(positions.position(anyLong(), any()))
                .thenReturn(Optional.of(new LocationView(3L, "KV", 10L, "T", 1L, "P", 1, "G1")));
        when(store.add(anyLong(), any(), anyString(), anyString(), any())).thenReturn(33L);
        assertThat(service.addHandoverItem(5, "\"3\"", input("FOLLOW_UP_ISSUE", null, null, 20L, null, false)))
                .isEqualTo(33L);
        verify(store).add(eq(5L), any(), eq("FINALIZED"), anyString(), any());
        verify(store).bump(5L);
    }

    @Test
    void addHandoverItem_areaScopeComparesTheAreaOfTheResident() {
        shift = shift(1, "IN_PROGRESS", NOW.minusSeconds(3600), NOW.minusSeconds(60), "AREA", 3L);
        when(shifts.shift(anyLong(), anyBoolean())).thenReturn(shift);
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(true);
        when(positions.position(anyLong(), any()))
                .thenReturn(Optional.of(new LocationView(3L, "KV", 99L, "T", 1L, "P", 1, "G1")));
        when(store.add(anyLong(), any(), anyString(), anyString(), any())).thenReturn(34L);
        assertThat(service.addHandoverItem(5, "\"3\"", input("FOLLOW_UP_ISSUE", null, null, 20L, null, false)))
                .isEqualTo(34L);
    }

    @Test
    void addHandoverItem_roomMustBelongToTheFloorOrArea() {
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(true);
        code(
                () -> service.addHandoverItem(5, "\"3\"", input("BED_AWAITING_READINESS", null, null, null, 4L, false)),
                "OUTSIDE_SHIFT_SCOPE");
        when(structure.room(4L)).thenReturn(Optional.of(new RoomView(4, 99, 1, "P4", "P4", true)));
        code(
                () -> service.addHandoverItem(5, "\"3\"", input("BED_AWAITING_READINESS", null, null, null, 4L, false)),
                "OUTSIDE_SHIFT_SCOPE");
        when(structure.room(4L)).thenReturn(Optional.of(new RoomView(4, 10, 1, "P4", "P4", true)));
        when(store.add(anyLong(), any(), anyString(), anyString(), any())).thenReturn(35L);
        assertThat(service.addHandoverItem(5, "\"3\"", input("BED_AWAITING_READINESS", null, null, null, 4L, false)))
                .isEqualTo(35L);

        shift = shift(1, "IN_PROGRESS", NOW.minusSeconds(3600), NOW.minusSeconds(60), "AREA", 3L);
        when(shifts.shift(anyLong(), anyBoolean())).thenReturn(shift);
        when(structure.floorsInArea(3L)).thenReturn(Set.of(77L));
        code(
                () -> service.addHandoverItem(5, "\"3\"", input("BED_AWAITING_READINESS", null, null, null, 4L, false)),
                "OUTSIDE_SHIFT_SCOPE");
        when(structure.floorsInArea(3L)).thenReturn(Set.of(10L));
        service.addHandoverItem(5, "\"3\"", input("BED_AWAITING_READINESS", null, null, null, 4L, false));
    }

    @Test
    void addHandoverItem_sourceMustBeInTheShiftListAndMatchResidentAndRoom() {
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(true);
        HandoverItemInput task = input("TASK", "M04.TASK", "9", 20L, null, false);
        assertThatThrownBy(() -> service.addHandoverItem(5, "\"3\"", task)).isInstanceOf(BusinessException.class);
        when(sources.list(shift)).thenReturn(List.of(src("TASK", "M04.TASK", "9", 21L, null, "OPEN", false)));
        code(() -> service.addHandoverItem(5, "\"3\"", task), "CONDITION_NOT_MET");
        when(sources.list(shift)).thenReturn(List.of(src("TASK", "M04.TASK", "9", 20L, 8L, "OPEN", false)));
        code(() -> service.addHandoverItem(5, "\"3\"", task), "CONDITION_NOT_MET");
        when(sources.list(shift)).thenReturn(List.of(src("TASK", "M04.TASK", "9", 20L, null, "OPEN", false)));
        when(store.add(anyLong(), any(), anyString(), anyString(), any())).thenReturn(36L);
        assertThat(service.addHandoverItem(5, "\"3\"", task)).isEqualTo(36L);
        verify(sources).recorded(5L, task);
    }

    @Test
    void addHandoverItem_sourceOfAnUnavailableReadIsIgnored() {
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(true);
        HandoverSource unavailable =
                new HandoverSource("TASK", "M04.TASK", "9", 20L, null, "x", null, false, false, true, null, null);
        when(sources.list(shift)).thenReturn(List.of(unavailable));
        assertThatThrownBy(() -> service.addHandoverItem(5, "\"3\"", input("TASK", "M04.TASK", "9", 20L, null, false)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void addHandoverItem_afterPreparationUsesAfterPreparationSection() {
        stubRecord("PREPARED", NOW.minusSeconds(100));
        when(access.sender(any(), any())).thenReturn(true);
        when(positions.position(anyLong(), any()))
                .thenReturn(Optional.of(new LocationView(3L, "KV", 10L, "T", 1L, "P", 1, "G1")));
        service.addHandoverItem(5, "\"3\"", input("FOLLOW_UP_ISSUE", null, null, 20L, null, false));
        verify(store).add(eq(5L), any(), eq("AFTER_PREPARATION"), anyString(), any());
    }

    private void resolvedSetup(String group, String status) {
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(true);
        when(sources.list(shift)).thenReturn(List.of(src(group, "S", "9", 20L, null, status, false)));
        when(sources.current(any(), any())).thenReturn(Map.of(-1L, src(group, "S", "9", 20L, null, status, false)));
    }

    @Test
    void addHandoverItem_resolvedItemsAreCheckedAgainstTheCurrentSourceStatus() {
        String[][] cases = {
            {"TASK", "COMPLETED", "true"},
            {"TASK", "OPEN", "false"},
            {"DOSE", "GIVEN", "true"},
            {"DOSE", "MISSED", "false"},
            {"ALERT", "CLOSED", "true"},
            {"INCIDENT", "OPEN", "false"},
            {"BED_AWAITING_READINESS", "READY", "true"},
            {"BED_AWAITING_READINESS", "AWAITING_READINESS", "false"},
            {"STORED_BELONGING", "NOT_HELD", "true"},
            {"STORED_BELONGING", "HELD", "false"},
            {"FOLLOW_UP_ISSUE", "ANY", "false"}
        };
        for (String[] c : cases) {
            resolvedSetup(c[0], c[1]);
            HandoverItemInput in = input(c[0], "S", "9", 20L, null, true);
            if (Boolean.parseBoolean(c[2])) {
                service.addHandoverItem(5, "\"3\"", in);
            } else {
                code(() -> service.addHandoverItem(5, "\"3\"", in), "CONDITION_NOT_MET");
            }
        }
    }

    @Test
    void addHandoverItem_resolvedWithoutSourceOrOfVitalGroupIsRefused() {
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(true);
        when(positions.position(anyLong(), any()))
                .thenReturn(Optional.of(new LocationView(3L, "KV", 10L, "T", 1L, "P", 1, "G1")));
        code(
                () -> service.addHandoverItem(5, "\"3\"", input("FOLLOW_UP_ISSUE", null, null, 20L, null, true)),
                "CONDITION_NOT_MET");
        resolvedSetup("VITAL_SIGN", "X");
        code(
                () -> service.addHandoverItem(5, "\"3\"", input("VITAL_SIGN", "S", "9", 20L, null, true)),
                "CONDITION_NOT_MET");
    }

    // --- updateItem / deleteItem / assess --------------------------------------------------------------------

    @Test
    void updateItem_guards() {
        stubRecord("DRAFT", null);
        assertThatThrownBy(
                        () -> service.updateItem(5, 1, "\"3\"", input("FOLLOW_UP_ISSUE", null, null, 20L, null, false)))
                .isInstanceOf(PermissionDeniedException.class);
        when(access.editor(any(), any())).thenReturn(true);
        assertThatThrownBy(
                        () -> service.updateItem(5, 1, "\"9\"", input("FOLLOW_UP_ISSUE", null, null, 20L, null, false)))
                .isInstanceOf(VersionMismatchException.class);
        stubRecord("PREPARED", NOW);
        code(
                () -> service.updateItem(5, 1, "\"3\"", input("FOLLOW_UP_ISSUE", null, null, 20L, null, false)),
                "STATE_CHANGED");
    }

    @Test
    void updateItem_vitalGroupKeepsItsSource() {
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(true);
        when(store.item(5L, 1L)).thenReturn(item(1, "VITAL_SIGN", "M05.VITAL", "4", null));
        code(
                () -> service.updateItem(5, 1, "\"3\"", input("VITAL_SIGN", "M05.VITAL", "5", 20L, null, false)),
                "HANDOVER_ITEM_REMOVAL_NOT_ALLOWED");
        code(
                () -> service.updateItem(5, 1, "\"3\"", input("FOLLOW_UP_ISSUE", "M05.VITAL", "4", 20L, null, false)),
                "HANDOVER_ITEM_REMOVAL_NOT_ALLOWED");
    }

    @Test
    void updateItem_sameIdentityOnlyNeedsADescription() {
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(true);
        when(store.item(5L, 1L)).thenReturn(item(1, "TASK", "M04.TASK", "4", null));
        HandoverItemInput blank = new HandoverItemInput("TASK", "M04.TASK", "4", 20L, null, " ", null, false);
        code(() -> service.updateItem(5, 1, "\"3\"", blank), "CONDITION_NOT_MET");
        service.updateItem(5, 1, "\"3\"", input("TASK", "M04.TASK", "4", 20L, null, false));
        verify(store).update(eq(5L), eq(1L), any(), anyString());
        verify(store).bump(5L);
    }

    @Test
    void updateItem_changedIdentityIsValidatedAgain() {
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(true);
        when(store.item(5L, 1L)).thenReturn(item(1, "FOLLOW_UP_ISSUE", null, null, null));
        code(
                () -> service.updateItem(5, 1, "\"3\"", input("OTHER", null, null, 20L, null, false)),
                "CONDITION_NOT_MET");
    }

    @Test
    void updateItem_resolvedFlagIsValidated() {
        stubRecord("DRAFT", null);
        when(access.editor(any(), any())).thenReturn(true);
        when(store.item(5L, 1L)).thenReturn(item(1, "TASK", "S", "9", null));
        when(sources.current(any(), any())).thenReturn(Map.of(-1L, src("TASK", "S", "9", 20L, null, "OPEN", false)));
        code(() -> service.updateItem(5, 1, "\"3\"", input("TASK", "S", "9", 20L, null, true)), "CONDITION_NOT_MET");
    }

    @Test
    void deleteItem_vitalAndResidentChangeCannotBeRemoved() {
        stubRecord("DRAFT", null);
        assertThatThrownBy(() -> service.deleteItem(5, 1, "\"3\"")).isInstanceOf(PermissionDeniedException.class);
        when(access.editor(any(), any())).thenReturn(true);
        assertThatThrownBy(() -> service.deleteItem(5, 1, "\"9\"")).isInstanceOf(VersionMismatchException.class);
        when(store.item(5L, 1L)).thenReturn(item(1, "VITAL_SIGN", "S", "1", null));
        code(() -> service.deleteItem(5, 1, "\"3\""), "HANDOVER_ITEM_REMOVAL_NOT_ALLOWED");
        when(store.item(5L, 1L)).thenReturn(item(1, "RESIDENT_CHANGE", "S", "1", null));
        code(() -> service.deleteItem(5, 1, "\"3\""), "HANDOVER_ITEM_REMOVAL_NOT_ALLOWED");
        when(store.item(5L, 1L)).thenReturn(item(1, "TASK", "S", "1", null));
        service.deleteItem(5, 1, "\"3\"");
        verify(store).delete(5L, 1L);
    }

    @Test
    void assess_validatesTheResidentsAndStoresTheAssessment() {
        stubRecord("DRAFT", null);
        assertThatThrownBy(() -> service.assess(5, "\"3\"", "chung", Map.of()))
                .isInstanceOf(PermissionDeniedException.class);
        when(access.editor(any(), any())).thenReturn(true);
        assertThatThrownBy(() -> service.assess(5, "\"9\"", "chung", Map.of()))
                .isInstanceOf(VersionMismatchException.class);
        service.assess(5, "\"3\"", "chung", Map.of());
        verify(store).assess(5L, "chung", Map.of());

        code(() -> service.assess(5, "\"3\"", "chung", Map.of(20L, "ổn")), "OUTSIDE_SHIFT_SCOPE");
        when(positions.position(anyLong(), any()))
                .thenReturn(Optional.of(new LocationView(3L, "KV", 10L, "T", 1L, "P", 1, "G1")));
        Map<Long, String> nullValue = new LinkedHashMap<>();
        nullValue.put(20L, null);
        code(() -> service.assess(5, "\"3\"", "chung", nullValue), "CONDITION_NOT_MET");
        service.assess(5, "\"3\"", "chung", Map.of(20L, "ổn"));
    }

    // --- complete --------------------------------------------------------------------------------------------

    @Test
    void complete_guards() {
        stubRecord("DRAFT", null);
        assertThatThrownBy(() -> service.complete(5)).isInstanceOf(PermissionDeniedException.class);
        when(access.sender(any(), any())).thenReturn(true);
        stubRecord("PREPARED", NOW);
        code(() -> service.complete(5), "STATE_CHANGED");
        stubRecord("DRAFT", null);
        when(store.general(5L)).thenReturn(" ");
        code(() -> service.complete(5), "CONDITION_NOT_MET");
    }

    @Test
    void complete_criticalItemsNeedANote() {
        stubRecord("DRAFT", null);
        when(access.sender(any(), any())).thenReturn(true);
        when(store.general(5L)).thenReturn("chung");
        when(store.items(5L)).thenReturn(List.of(item(1, "TASK", "S", "1", null), item(2, "TASK", "S", "2", "đã ghi")));
        when(sources.current(any(), any()))
                .thenReturn(Map.of(
                        1L, src("TASK", "S", "1", 20L, null, "OPEN", true),
                        2L, src("TASK", "S", "2", 20L, null, "OPEN", true)));
        code(() -> service.complete(5), "CRITICAL_ITEM_NOTE_REQUIRED");
    }

    @Test
    void complete_freezesItemsClosesTheShiftAndPublishes() {
        stubRecord("DRAFT", null);
        when(access.sender(any(), any())).thenReturn(true);
        when(store.general(5L)).thenReturn("chung");
        when(store.items(5L)).thenReturn(List.of(item(1, "TASK", "S", "1", null)));
        when(sources.current(any(), any())).thenReturn(Map.of(1L, src("TASK", "S", "1", 20L, null, "DONE", false)));
        service.complete(5);
        verify(store).freezeItem(5L, 1L, "DONE");
        verify(shifts).transition(1L, "CLOSED");
        verify(store).closeLeadHistory(1L, shift.endsAt());
        verify(events, org.mockito.Mockito.times(2)).publishEvent((Object) any());
    }

    @Test
    void closeShift_variants() {
        WorkShift awaiting = shift(1, "AWAITING_HANDOVER", NOW.minusSeconds(3600), NOW.minusSeconds(60), "FLOOR", 10L);
        when(shifts.shift(anyLong(), anyBoolean())).thenReturn(awaiting);
        stubRecord("DRAFT", null);
        when(access.sender(any(), any())).thenReturn(true);
        when(store.general(5L)).thenReturn("chung");
        service.complete(5);
        verify(shifts).transition(1L, "CLOSED");
        verify(store, never()).closeLeadHistory(anyLong(), any());

        WorkShift running = shift(1, "IN_PROGRESS", NOW.minusSeconds(3600), NOW.plusSeconds(60), "FLOOR", 10L);
        when(shifts.shift(anyLong(), anyBoolean())).thenReturn(running);
        service.complete(5);
        verify(shifts).transition(1L, "CLOSED");

        WorkShift published = shift(1, "PUBLISHED", NOW.minusSeconds(3600), NOW.minusSeconds(60), "FLOOR", 10L);
        when(shifts.shift(anyLong(), anyBoolean())).thenReturn(published);
        service.complete(5);
        verify(shifts).transition(1L, "CLOSED");
    }

    // --- confirm / comment / resubmit ------------------------------------------------------------------------

    @Test
    void confirm_guards() {
        stubRecord("DRAFT", null);
        code(() -> service.confirm(5), "STATE_CHANGED");
        stubRecord("PREPARED", NOW);
        assertThatThrownBy(() -> service.confirm(5)).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void confirm_collectsTaskIdsAndPublishes() {
        stubRecord("PREPARED", NOW);
        nextShift();
        when(access.receiver(any(), any())).thenReturn(true);
        when(store.items(5L))
                .thenReturn(List.of(item(1, "TASK", "M04.TASK", "11", null), item(2, "DOSE", "M04.DOSE", "12", null)));
        service.confirm(5);
        verify(sources).confirm(5L, 1L, 2L, 10L, Set.of(11L), NOW);
        verify(store).confirm(5L, 2L, 7L, NOW, "FLOOR_MANAGER");
    }

    @Test
    void comment_guardsAndStoresTheTrimmedContent() {
        stubRecord("DRAFT", null);
        code(() -> service.comment(5, "ý kiến"), "STATE_CHANGED");
        stubRecord("PREPARED", NOW);
        nextShift();
        assertThatThrownBy(() -> service.comment(5, "ý kiến")).isInstanceOf(PermissionDeniedException.class);
        when(access.receiver(any(), any())).thenReturn(true);
        code(() -> service.comment(5, " "), "CONDITION_NOT_MET");
        code(() -> service.comment(5, null), "CONDITION_NOT_MET");
        when(store.comment(anyLong(), anyString(), anyString(), any())).thenReturn(44L);
        assertThat(service.comment(5, "  ý kiến ")).isEqualTo(44L);
        verify(store).state(5L, "HAS_COMMENTS");
    }

    @Test
    void resubmit_repliesMustAnswerEveryUnansweredComment() {
        stubRecord("PREPARED", NOW);
        code(() -> service.resubmit(5, Map.of(), List.of()), "STATE_CHANGED");
        stubRecord("HAS_COMMENTS", NOW);
        assertThatThrownBy(() -> service.resubmit(5, Map.of(), List.of()))
                .isInstanceOf(PermissionDeniedException.class);
        when(access.sender(any(), any())).thenReturn(true);
        when(store.unanswered(5L)).thenReturn(Set.of(1L, 2L));
        code(() -> service.resubmit(5, Map.of(1L, "đã rõ"), List.of()), "CONDITION_NOT_MET");
        code(() -> service.resubmit(5, Map.of(1L, "đã rõ", 2L, " "), List.of()), "CONDITION_NOT_MET");
    }

    @Test
    void resubmit_storesAdditionalItemsAndRepliesAndPublishesAgain() {
        stubRecord("HAS_COMMENTS", NOW);
        when(access.sender(any(), any())).thenReturn(true);
        nextShift();
        when(store.unanswered(5L)).thenReturn(Set.of(1L));
        when(positions.position(anyLong(), any()))
                .thenReturn(Optional.of(new LocationView(3L, "KV", 10L, "T", 1L, "P", 1, "G1")));
        HandoverItemInput extra = input("FOLLOW_UP_ISSUE", null, null, 20L, null, false);
        service.resubmit(5, Map.of(1L, " đã rõ "), List.of(extra));
        verify(store).add(eq(5L), eq(extra), eq("AFTER_PREPARATION"), anyString(), any());
        verify(store).reply(eq(1L), eq("đã rõ"), anyString(), any());
        verify(store).state(5L, "PREPARED");
    }

    @Test
    void author_usesTheStaffNameWhenKnown() {
        when(access.sender(any(), any())).thenReturn(true);
        when(staff.find(500L))
                .thenReturn(Optional.of(new StaffProfile(
                        500, "Nguyễn A", null, null, null, null, null, null, null, null, null, null, null, 1)));
        stubRecord("HAS_COMMENTS", NOW);
        when(store.unanswered(5L)).thenReturn(Set.of(1L));
        service.resubmit(5, Map.of(1L, "ok"), List.of());
        verify(store).reply(eq(1L), eq("ok"), eq("Nguyễn A"), any());
    }

    @Test
    void invalid_buildsAConflictError() {
        assertThat(HandoverService.invalid("X", "m").errorCode()).isEqualTo("X");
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
}
