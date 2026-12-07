package com.eldercare.backend.billing;

import static com.eldercare.backend.billing.api.dto.ProcurementStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.FieldVisibilityApi;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.ScopeApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.DutyApi;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import com.eldercare.backend.billing.api.dto.ProcurementStatus;
import com.eldercare.backend.billing.api.events.ProcurementRequestChanged;
import com.eldercare.backend.billing.api.spi.ProcurementIntakePort;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementCommandInput;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementContent;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementLineId;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementRequestRow;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementRequestRow.Advance;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementRequestRow.Line;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementRequestRow.LinkedSource;
import com.eldercare.backend.billing.internal.procurement.domain.UrgentItem;
import com.eldercare.backend.billing.internal.procurement.persistence.ProcurementRequestStore;
import com.eldercare.backend.billing.internal.procurement.persistence.UrgentItemStore;
import com.eldercare.backend.billing.internal.procurement.service.ProcurementNotices;
import com.eldercare.backend.billing.internal.procurement.service.ProcurementRequestService;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.ReasonRequiredException;
import com.eldercare.backend.common.error.VersionMismatchException;
import com.eldercare.backend.common.file.FileApi;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.roombedallocation.api.dto.ProcurementSourceType;
import com.eldercare.backend.roombedallocation.api.dto.ProcurementType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;

/**
 * 019 (FR-008 → FR-008e; BR-M11-17 → 19, 24): nhánh của vòng đời yêu cầu mua sắm còn lại: lập, sửa, gửi duyệt, rút, duyệt,
 * từ chối, đối chiếu, xử lý lệch, mua gấp, đọc và lệnh được phép.
 */
@SuppressWarnings("unchecked")
class ProcurementRequestFlowBranchTest {

    private static final long ME = 7L;
    private static final long ID = 100L;
    private static final long DEPARTMENT = 3L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 6);
    private static final Instant NOW = Instant.parse("2026-12-06T03:00:00Z");
    private static final Instant YESTERDAY = NOW.minusSeconds(86_400);

    private final ProcurementRequestStore store = mock(ProcurementRequestStore.class);
    private final DutyApi duty = mock(DutyApi.class);
    private final ObjectProvider<DutyApi> duties = mock(ObjectProvider.class);
    private final CurrentUser user = mock(CurrentUser.class);
    private final BusinessTime time = mock(BusinessTime.class);
    private final ParameterApi parameters = mock(ParameterApi.class);
    private final FileApi files = mock(FileApi.class);
    private final AuditLogApi audit = mock(AuditLogApi.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final PermissionApi permissions = mock(PermissionApi.class);
    private final UrgentItemStore urgentItems = mock(UrgentItemStore.class);
    private final ObjectProvider<ProcurementIntakePort> intakes = mock(ObjectProvider.class);
    private final ProcurementNotices notices = mock(ProcurementNotices.class);
    private ProcurementRequestService service;

    @BeforeEach
    void setUp() {
        when(duties.getObject()).thenReturn(duty);
        when(time.now()).thenReturn(NOW);
        when(time.today()).thenReturn(TODAY);
        when(user.staffId()).thenReturn(Optional.of(ME));
        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.of(ME));
        var percent = mock(ParameterValue.class);
        when(percent.asPercent()).thenReturn(BigDecimal.TEN);
        when(parameters.read(ParameterCode.CFG_M11_07)).thenReturn(percent);
        var allowed = mock(PermissionResult.class);
        when(allowed.allowed()).thenReturn(true);
        when(permissions.hasPermission(any(), any(), any())).thenReturn(allowed);
        service = new ProcurementRequestService(
                store,
                duties,
                user,
                time,
                parameters,
                files,
                audit,
                events,
                new ProcurementNotices(time, events),
                permissions,
                mock(ScopeApi.class),
                mock(FieldVisibilityApi.class),
                mock(ObjectProvider.class),
                intakes,
                urgentItems);
    }

    // ---- dữ liệu -----------------------------------------------------------------------------------------------

    /** Dựng yêu cầu mẫu; chỉ đổi trường mà nhánh đang thử cần. */
    private static final class R {
        ProcurementStatus status = DRAFT;
        ProcurementType type = ProcurementType.OTHER;
        long department = DEPARTMENT;
        long creator = ME;
        long estimated = 1_000;
        Long approved = 1_000L;
        Long actual = 1_000L;
        Long recorder = 50L;
        Long reconciledBy = null;
        List<Line> lines =
                List.of(new Line("Bút", BigDecimal.TEN, 100, 1_000, null, null, null, null, null, null, null));
        List<LinkedSource> linked = List.of();
        String excessReason = null;
        Instant excessApprovedAt = null;
        String resolution = null;
        String basis = null;
        boolean selfAdvanced = false;
        Advance advance = null;
        LocalDate purchasedOn = TODAY;
        int version = 4;

        R status(ProcurementStatus s) {
            status = s;
            return this;
        }

        R type(ProcurementType t) {
            type = t;
            return this;
        }

        R lines(List<Line> l) {
            lines = l;
            return this;
        }

        R self() {
            selfAdvanced = true;
            return this;
        }

        ProcurementRequestRow build() {
            return new ProcurementRequestRow(
                    ID,
                    department,
                    creator,
                    type,
                    "NORMAL",
                    null,
                    List.of(),
                    lines,
                    estimated,
                    "Cần mua",
                    null,
                    null,
                    null,
                    approved,
                    null,
                    null,
                    YESTERDAY,
                    actual,
                    purchasedOn,
                    "Nhà sách",
                    List.of(5L),
                    recorder,
                    NOW,
                    null,
                    null,
                    resolution,
                    reconciledBy,
                    excessReason,
                    excessApprovedAt,
                    null,
                    null,
                    null,
                    null,
                    linked,
                    status,
                    null,
                    YESTERDAY.minusSeconds(86_400),
                    null,
                    version,
                    basis,
                    null,
                    selfAdvanced,
                    advance,
                    null,
                    null);
        }
    }

    private static R r() {
        return new R();
    }

    private void lock(R r) {
        lock(r.build());
    }

    private void lock(ProcurementRequestRow row) {
        when(store.lock(ID)).thenReturn(Optional.of(row));
        when(store.find(ID)).thenReturn(Optional.of(row));
    }

    private void accountant() {
        when(user.roles()).thenReturn(Set.of(Role.ACCOUNTANT));
    }

    private static Line line(String name, long unit, String quantity) {
        return new Line(name, new BigDecimal(quantity), unit, 0, null, null, null, null, null, null, null);
    }

    private static Line urgentLine(long amount, Long urgentId) {
        return new Line("Gạo", BigDecimal.ONE, amount, amount, null, null, null, null, null, null, urgentId);
    }

    private static ProcurementContent draft(ProcurementType type, List<Line> lines) {
        return new ProcurementContent(
                DEPARTMENT, type, "NORMAL", null, List.of(), lines, 0, " Cần mua ", null, null, null);
    }

    private static ProcurementContent draft(List<Line> lines) {
        return draft(ProcurementType.OTHER, lines);
    }

    private static ProcurementCommandInput input(String reason) {
        return new ProcurementCommandInput(
                reason, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    private static ProcurementCommandInput urgentPurchase(
            Long actual, LocalDate on, String supplier, List<Long> receipts) {
        return new ProcurementCommandInput(
                "Hết gạo", null, actual, on, supplier, receipts, null, null, null, null, null, null, null, null);
    }

    private static ProcurementCommandInput resolution(String resolution, String reason) {
        return new ProcurementCommandInput(
                reason, null, null, null, null, null, null, resolution, null, null, null, null, null, null);
    }

    private void assertConflict(Runnable call, String code) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo(code));
    }

    private Map<String, Object> columns(ProcurementStatus to) {
        var columns = ArgumentCaptor.forClass(Map.class);
        verify(store).transition(eq(ID), eq(to), any(), any(), columns.capture());
        return columns.getValue();
    }

    private ProcurementRequestChanged lastEvent() {
        var event = ArgumentCaptor.forClass(Object.class);
        verify(events, org.mockito.Mockito.atLeastOnce()).publishEvent(event.capture());
        return (ProcurementRequestChanged)
                event.getAllValues().get(event.getAllValues().size() - 1);
    }

    private UrgentItem item(long department, UrgentItem.Type type, long max, UrgentItem.Status status) {
        return new UrgentItem(9L, department, "Gạo", type, max, null, status, 1);
    }

    // ---- target ------------------------------------------------------------------------------------------------

    @Test
    void target_requestOfAnotherTypeHasNoResident() {
        lock(r());
        assertThat(service.target(ID).residentId()).isNull();
        assertThat(service.target(ID).type()).isEqualTo(ProcurementRequestService.ENTITY);
    }

    @Test
    void target_unknownRequestHasNoResident() {
        when(store.find(ID)).thenReturn(Optional.empty());
        assertThat(service.target(ID).residentId()).isNull();
    }

    @Test
    void target_medicationRequestUsesTheFirstResidentOfItsLines() {
        var noResident = new Line("A", BigDecimal.ONE, 1, 1, null, null, null, null, null, null, null);
        var withResident = new Line("B", BigDecimal.ONE, 1, 1, 44L, 5L, "x", "y", "z", "u", null);
        lock(r().type(ProcurementType.MEDICATION).lines(List.of(noResident, withResident)));
        assertThat(service.target(ID).residentId()).isEqualTo(44L);
    }

    // ---- create ------------------------------------------------------------------------------------------------

    @Test
    void create_storesTheNormalizedContentAndPublishesTheDraft() {
        when(store.insert(any(), eq(ME), eq(NOW))).thenReturn(ID);
        long id = service.create(draft(List.of(line(" Bút ", 333, "1.5"))));
        assertThat(id).isEqualTo(ID);
        var content = ArgumentCaptor.forClass(ProcurementContent.class);
        verify(store).insert(content.capture(), eq(ME), eq(NOW));
        assertThat(content.getValue().estimatedTotal()).isEqualTo(500L);
        assertThat(content.getValue().lines().get(0).name()).isEqualTo("Bút");
        assertThat(content.getValue().lines().get(0).amount()).isEqualTo(500L);
        assertThat(content.getValue().reason()).isEqualTo("Cần mua");
        verify(audit).write(any());
        assertThat(lastEvent().to()).isEqualTo(DRAFT);
    }

    @Test
    void create_totalsEveryLine() {
        when(store.insert(any(), anyLong(), any())).thenReturn(ID);
        service.create(draft(List.of(line("A", 100, "2"), line("B", 50, "1"))));
        var content = ArgumentCaptor.forClass(ProcurementContent.class);
        verify(store).insert(content.capture(), anyLong(), any());
        assertThat(content.getValue().estimatedTotal()).isEqualTo(250L);
    }

    @Test
    void create_withoutTypeIsInvalid() {
        assertThatThrownBy(() -> service.create(draft(null, List.of(line("A", 1, "1")))))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void create_blankReasonIsRefused() {
        var content = new ProcurementContent(
                DEPARTMENT,
                ProcurementType.OTHER,
                null,
                null,
                List.of(),
                List.of(line("A", 1, "1")),
                0,
                " ",
                null,
                null,
                null);
        assertThatThrownBy(() -> service.create(content)).isInstanceOf(ReasonRequiredException.class);
    }

    @Test
    void create_noLinesIsInvalid() {
        assertThatThrownBy(() -> service.create(draft(List.of()))).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.create(draft(null))).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void create_medicationRequestsAreNotAcceptedAnyMore() {
        assertThatThrownBy(() -> service.create(draft(ProcurementType.MEDICATION, List.of(line("A", 1, "1")))))
                .isInstanceOf(InvalidValueException.class)
                .hasMessageContaining("Q-461");
    }

    @Test
    void create_priorityMustBeNormalOrUrgent() {
        var bad = new ProcurementContent(
                DEPARTMENT,
                ProcurementType.OTHER,
                "HIGH",
                null,
                List.of(),
                List.of(line("A", 1, "1")),
                0,
                "r",
                null,
                null,
                null);
        assertThatThrownBy(() -> service.create(bad)).isInstanceOf(InvalidValueException.class);
        when(store.insert(any(), anyLong(), any())).thenReturn(ID);
        for (var priority : new String[] {null, "NORMAL", "URGENT"}) {
            service.create(new ProcurementContent(
                    DEPARTMENT,
                    ProcurementType.OTHER,
                    priority,
                    null,
                    List.of(),
                    List.of(line("A", 1, "1")),
                    0,
                    "r",
                    null,
                    null,
                    null));
        }
    }

    @Test
    void create_originalRequestMustExist() {
        var withOriginal = new ProcurementContent(
                DEPARTMENT,
                ProcurementType.OTHER,
                null,
                null,
                List.of(),
                List.of(line("A", 1, "1")),
                0,
                "r",
                null,
                null,
                55L);
        when(store.exists(55L)).thenReturn(false);
        assertThatThrownBy(() -> service.create(withOriginal)).isInstanceOf(InvalidValueException.class);
        when(store.exists(55L)).thenReturn(true);
        when(store.insert(any(), anyLong(), any())).thenReturn(ID);
        assertThat(service.create(withOriginal)).isEqualTo(ID);
    }

    @Test
    void create_invalidLinesAreRefused() {
        var bad = List.of(
                line(null, 1, "1"), line(" ", 1, "1"), line("A", 1, "0"), line("A", 1, "-1"), line("A", -1, "1"));
        for (var one : bad)
            assertThatThrownBy(() -> service.create(draft(List.of(one)))).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.create(draft(java.util.Arrays.asList((Line) null))))
                .isInstanceOf(InvalidValueException.class);
        var noQuantity = new Line("A", null, 1, 1, null, null, null, null, null, null, null);
        assertThatThrownBy(() -> service.create(draft(List.of(noQuantity)))).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void create_zeroUnitPriceIsAccepted() {
        when(store.insert(any(), anyLong(), any())).thenReturn(ID);
        assertThat(service.create(draft(List.of(line("Quà tặng", 0, "1"))))).isEqualTo(ID);
    }

    @Test
    void create_withoutPermissionIsRefused() {
        var denied = mock(PermissionResult.class);
        when(denied.allowed()).thenReturn(false);
        when(permissions.hasPermission(any(), any(), any())).thenReturn(denied);
        assertThatThrownBy(() -> service.create(draft(List.of(line("A", 1, "1")))))
                .isInstanceOf(PermissionDeniedException.class);
        verify(permissions)
                .hasPermission(
                        user, new PermissionKey(Function.PURCHASE_REQUEST, Operation.CREATE), Target.UNSPECIFIED);
    }

    @Test
    void create_departmentWithoutALeadIsBlocked() {
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.empty());
        assertConflict(() -> service.create(draft(List.of(line("A", 1, "1")))), "DEPARTMENT_LEAD_MISSING");
    }

    @Test
    void create_onlyTheDepartmentLeadMayCreate() {
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.of(99L));
        assertThatThrownBy(() -> service.create(draft(List.of(line("A", 1, "1")))))
                .isInstanceOf(PermissionDeniedException.class);
        verify(store, never()).insert(any(), anyLong(), any());
    }

    @Test
    void create_assetRequestCannotUseTheUrgentTable() {
        assertConflict(
                () -> service.create(draft(ProcurementType.ASSET, List.of(urgentLine(100, 9L)))), "ASSET_NOT_URGENT");
    }

    @Test
    void create_urgentItemMustExist() {
        when(urgentItems.find(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(draft(List.of(urgentLine(100, 9L)))))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void create_urgentItemOfAnotherDepartmentIsRefused() {
        when(urgentItems.find(9L))
                .thenReturn(Optional.of(item(99L, UrgentItem.Type.OTHER, 500, UrgentItem.Status.ACTIVE)));
        assertConflict(() -> service.create(draft(List.of(urgentLine(100, 9L)))), "URGENT_ITEM_OTHER_DEPARTMENT");
    }

    @Test
    void create_inactiveUrgentItemIsRefused() {
        when(urgentItems.find(9L))
                .thenReturn(Optional.of(item(DEPARTMENT, UrgentItem.Type.OTHER, 500, UrgentItem.Status.INACTIVE)));
        assertConflict(() -> service.create(draft(List.of(urgentLine(100, 9L)))), "URGENT_ITEM_INACTIVE");
    }

    @Test
    void create_urgentItemOfAnotherTypeIsRefused() {
        when(urgentItems.find(9L))
                .thenReturn(Optional.of(item(DEPARTMENT, UrgentItem.Type.INGREDIENT, 500, UrgentItem.Status.ACTIVE)));
        assertConflict(() -> service.create(draft(List.of(urgentLine(100, 9L)))), "URGENT_ITEM_TYPE_MISMATCH");
    }

    @Test
    void create_lineAboveTheUrgentLimitIsRefused() {
        when(urgentItems.find(9L))
                .thenReturn(Optional.of(item(DEPARTMENT, UrgentItem.Type.OTHER, 500, UrgentItem.Status.ACTIVE)));
        assertConflict(() -> service.create(draft(List.of(urgentLine(501, 9L)))), "URGENT_LIMIT_EXCEEDED");
    }

    @Test
    void create_lineAtTheUrgentLimitIsAccepted() {
        when(urgentItems.find(9L))
                .thenReturn(Optional.of(item(DEPARTMENT, UrgentItem.Type.OTHER, 500, UrgentItem.Status.ACTIVE)));
        when(store.insert(any(), anyLong(), any())).thenReturn(ID);
        assertThat(service.create(draft(List.of(urgentLine(500, 9L))))).isEqualTo(ID);
    }

    // ---- update ------------------------------------------------------------------------------------------------

    @Test
    void update_replacesTheContentOfTheCreatorsDraft() {
        lock(r());
        service.update(null, ID, "\"4\"", draft(List.of(line("A", 10, "2"))));
        verify(store).updateContent(eq(ID), any());
        verify(audit).write(any());
    }

    @Test
    void update_requestPastDraftIsConflict() {
        lock(r().status(PENDING_APPROVAL));
        assertConflict(() -> service.update(null, ID, "\"4\"", draft(List.of(line("A", 1, "1")))), "STATE_CHANGED");
    }

    @Test
    void update_staleVersionIsRejected() {
        lock(r());
        assertThatThrownBy(() -> service.update(null, ID, "\"3\"", draft(List.of(line("A", 1, "1")))))
                .isInstanceOf(VersionMismatchException.class);
    }

    @Test
    void update_onlyTheCreatorMayEdit() {
        var other = r();
        other.creator = 99L;
        lock(other);
        assertThatThrownBy(() -> service.update(null, ID, "\"4\"", draft(List.of(line("A", 1, "1")))))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void update_departmentCannotChange() {
        lock(r());
        var moved = new ProcurementContent(
                99L,
                ProcurementType.OTHER,
                null,
                null,
                List.of(),
                List.of(line("A", 1, "1")),
                0,
                "r",
                null,
                null,
                null);
        assertThatThrownBy(() -> service.update(null, ID, "\"4\"", moved)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void update_leadChangedSinceCreationIsRefused() {
        lock(r());
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.of(99L));
        assertThatThrownBy(() -> service.update(null, ID, "\"4\"", draft(List.of(line("A", 1, "1")))))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void update_urgentLinesAreCheckedAgain() {
        lock(r());
        when(urgentItems.find(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(null, ID, "\"4\"", draft(List.of(urgentLine(100, 9L)))))
                .isInstanceOf(InvalidValueException.class);
    }

    // ---- submit, withdraw --------------------------------------------------------------------------------------

    @Test
    void submit_movesTheDraftToPendingApprovalAndNotifiesTheManager() {
        lock(r());
        service.submit(null, ID);
        assertThat(columns(PENDING_APPROVAL)).containsKey("submitted_at");
        var event = lastEvent();
        assertThat(event.from()).isEqualTo(DRAFT);
        assertThat(event.to()).isEqualTo(PENDING_APPROVAL);
        assertThat(event.notificationRequests()).hasSize(1);
    }

    @Test
    void submit_requestPastDraftIsConflict() {
        lock(r().status(APPROVED));
        assertConflict(() -> service.submit(null, ID), "STATE_CHANGED");
    }

    @Test
    void submit_onlyTheCreatorMaySubmit() {
        var other = r();
        other.creator = 99L;
        lock(other);
        assertThatThrownBy(() -> service.submit(null, ID)).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void submit_leadOfAnotherDepartmentIsRefused() {
        lock(r());
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.of(99L));
        assertThatThrownBy(() -> service.submit(null, ID)).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void withdraw_returnsAPendingRequestToDraft() {
        lock(r().status(PENDING_APPROVAL));
        service.withdraw(null, ID);
        verify(store).transition(eq(ID), eq(DRAFT), any(), any(), any());
        assertThat(lastEvent().notificationRequests()).isEmpty();
    }

    @Test
    void withdraw_onlyAPendingRequest() {
        lock(r());
        assertConflict(() -> service.withdraw(null, ID), "STATE_CHANGED");
    }

    @Test
    void withdraw_onlyTheCreator() {
        var other = r().status(PENDING_APPROVAL);
        other.creator = 99L;
        lock(other);
        assertThatThrownBy(() -> service.withdraw(null, ID)).isInstanceOf(PermissionDeniedException.class);
    }

    // ---- approve, reject ---------------------------------------------------------------------------------------

    @Test
    void approve_withoutAnAmountApprovesTheWholeEstimate() {
        lock(r().status(PENDING_APPROVAL));
        service.approve(null, ID, input(null));
        var saved = columns(APPROVED);
        assertThat(saved).containsEntry("approved_amount", 1_000L).containsEntry("reduction_reason", null);
        assertThat(saved).containsEntry("decided_by_staff_id", ME);
    }

    @Test
    void approve_reducedAmountNeedsAReason() {
        lock(r().status(PENDING_APPROVAL));
        var reduced = new ProcurementCommandInput(
                null, 600L, null, null, null, null, null, null, null, null, null, null, null, null);
        assertThatThrownBy(() -> service.approve(null, ID, reduced)).isInstanceOf(ReasonRequiredException.class);
    }

    @Test
    void approve_reducedAmountWithAReasonIsKept() {
        lock(r().status(PENDING_APPROVAL));
        var reduced = new ProcurementCommandInput(
                " Giảm bớt ", 600L, null, null, null, null, null, null, null, null, null, null, null, null);
        service.approve(null, ID, reduced);
        assertThat(columns(APPROVED))
                .containsEntry("approved_amount", 600L)
                .containsEntry("reduction_reason", " Giảm bớt ");
    }

    @Test
    void approve_theFullEstimateNeedsNoReason() {
        lock(r().status(PENDING_APPROVAL));
        var full = new ProcurementCommandInput(
                null, 1_000L, null, null, null, null, null, null, null, null, null, null, null, null);
        service.approve(null, ID, full);
        verify(store).transition(eq(ID), eq(APPROVED), any(), any(), any());
    }

    @Test
    void approve_zeroOrNegativeOrAboveTheEstimateIsInvalid() {
        lock(r().status(PENDING_APPROVAL));
        for (long amount : new long[] {0, -5, 1_001}) {
            var bad = new ProcurementCommandInput(
                    "r", amount, null, null, null, null, null, null, null, null, null, null, null, null);
            assertThatThrownBy(() -> service.approve(null, ID, bad)).isInstanceOf(InvalidValueException.class);
        }
        var one = new ProcurementCommandInput(
                "r", 1L, null, null, null, null, null, null, null, null, null, null, null, null);
        service.approve(null, ID, one);
    }

    @Test
    void approve_onlyAPendingRequest() {
        lock(r());
        assertConflict(() -> service.approve(null, ID, input(null)), "STATE_CHANGED");
    }

    @Test
    void reject_needsAReasonAndRecordsTheDecider() {
        lock(r().status(PENDING_APPROVAL));
        assertThatThrownBy(() -> service.reject(null, ID, input(" "))).isInstanceOf(ReasonRequiredException.class);
        service.reject(null, ID, input("Không cần"));
        assertThat(columns(REJECTED)).containsEntry("decided_by_staff_id", ME);
    }

    @Test
    void reject_onlyAPendingRequest() {
        lock(r());
        assertConflict(() -> service.reject(null, ID, input("r")), "STATE_CHANGED");
    }

    // ---- confirmMatch ------------------------------------------------------------------------------------------

    @Test
    void confirmMatch_matchedRequestIsReconciled() {
        accountant();
        lock(r().status(PENDING_RECONCILIATION));
        service.confirmMatch(null, ID);
        assertThat(columns(RECONCILED)).containsEntry("reconciliation_result", "MATCHED");
    }

    @Test
    void confirmMatch_selfAdvancedRequestWaitsForReimbursement() {
        accountant();
        lock(r().status(PENDING_RECONCILIATION).self());
        service.confirmMatch(null, ID);
        assertThat(columns(AWAITING_REIMBURSEMENT)).containsKey("awaiting_reimbursement_at");
    }

    @Test
    void confirmMatch_onlyWhilePendingReconciliation() {
        accountant();
        lock(r());
        assertConflict(() -> service.confirmMatch(null, ID), "STATE_CHANGED");
    }

    @Test
    void confirmMatch_thePurchaseRecorderCannotReconcile() {
        accountant();
        var own = r().status(PENDING_RECONCILIATION);
        own.recorder = ME;
        lock(own);
        assertConflict(() -> service.confirmMatch(null, ID), "PURCHASE_RECORDER_CANNOT_RECONCILE");
    }

    @Test
    void confirmMatch_onlyAnAccountantReconciles() {
        lock(r().status(PENDING_RECONCILIATION));
        assertThatThrownBy(() -> service.confirmMatch(null, ID)).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void confirmMatch_excessNotYetApprovedBlocks() {
        accountant();
        var excess = r().status(PENDING_RECONCILIATION);
        excess.excessReason = "Giá tăng";
        lock(excess);
        assertConflict(() -> service.confirmMatch(null, ID), "EXCESS_NOT_APPROVED");
    }

    @Test
    void confirmMatch_approvedExcessDoesNotBlock() {
        accountant();
        var excess = r().status(PENDING_RECONCILIATION);
        excess.excessReason = "Giá tăng";
        excess.excessApprovedAt = NOW;
        lock(excess);
        service.confirmMatch(null, ID);
        verify(store).transition(eq(ID), eq(RECONCILED), any(), any(), any());
    }

    @Test
    void confirmMatch_assetTotalMustEqualTheActualAmount() {
        accountant();
        var asset = r().status(PENDING_RECONCILIATION).type(ProcurementType.ASSET);
        asset.linked = List.of(new LinkedSource(ProcurementSourceType.ASSET, 1L, 900, NOW));
        lock(asset);
        assertConflict(() -> service.confirmMatch(null, ID), "RECEIPT_MISMATCH");
        asset.linked = List.of(new LinkedSource(ProcurementSourceType.ASSET, 1L, 1_000, NOW));
        lock(asset);
        service.confirmMatch(null, ID);
        verify(store).transition(eq(ID), eq(RECONCILED), any(), any(), any());
    }

    // ---- returnForReconciliation, recordDiscrepancy ------------------------------------------------------------

    @Test
    void returnForReconciliation_clearsThePurchaseAndGoesBackToApproved() {
        accountant();
        lock(r().status(PENDING_RECONCILIATION));
        service.returnForReconciliation(null, ID, input("Thiếu hóa đơn"));
        var saved = columns(APPROVED);
        assertThat(saved).containsEntry("actual_amount", null).containsEntry("supplier", null);
        assertThat(saved).containsEntry("self_advanced", false);
    }

    @Test
    void returnForReconciliation_keepsTheUrgentListSelfAdvance() {
        accountant();
        var urgent = r().status(PENDING_RECONCILIATION);
        urgent.basis = "URGENT_LIST";
        lock(urgent);
        service.returnForReconciliation(null, ID, input("Thiếu hóa đơn"));
        assertThat(columns(APPROVED)).containsEntry("self_advanced", true);
    }

    @Test
    void returnForReconciliation_rules() {
        accountant();
        lock(r());
        assertConflict(() -> service.returnForReconciliation(null, ID, input("r")), "STATE_CHANGED");
        lock(r().status(PENDING_RECONCILIATION));
        assertThatThrownBy(() -> service.returnForReconciliation(null, ID, input(null)))
                .isInstanceOf(ReasonRequiredException.class);
        var own = r().status(PENDING_RECONCILIATION);
        own.recorder = ME;
        lock(own);
        assertConflict(
                () -> service.returnForReconciliation(null, ID, input("r")), "PURCHASE_RECORDER_CANNOT_RECONCILE");
    }

    @Test
    void recordDiscrepancy_movesToDiscrepancyAndNotifiesTheManager() {
        accountant();
        lock(r().status(PENDING_RECONCILIATION));
        var lech = new ProcurementCommandInput(
                "Lệch hóa đơn", null, null, null, null, null, -200L, null, null, null, null, null, null, null);
        service.recordDiscrepancy(null, ID, lech);
        assertThat(columns(DISCREPANCY))
                .containsEntry("discrepancy_amount", -200L)
                .containsEntry("reconciliation_result", "DISCREPANCY");
        assertThat(lastEvent().notificationRequests()).hasSize(1);
    }

    @Test
    void recordDiscrepancy_needsAReasonAndANonZeroAmount() {
        accountant();
        lock(r().status(PENDING_RECONCILIATION));
        var noReason = new ProcurementCommandInput(
                null, null, null, null, null, null, 5L, null, null, null, null, null, null, null);
        assertThatThrownBy(() -> service.recordDiscrepancy(null, ID, noReason))
                .isInstanceOf(ReasonRequiredException.class);
        for (Long amount : new Long[] {null, 0L}) {
            var bad = new ProcurementCommandInput(
                    "r", null, null, null, null, null, amount, null, null, null, null, null, null, null);
            assertThatThrownBy(() -> service.recordDiscrepancy(null, ID, bad))
                    .isInstanceOf(InvalidValueException.class);
        }
    }

    @Test
    void recordDiscrepancy_rules() {
        accountant();
        lock(r());
        assertConflict(() -> service.recordDiscrepancy(null, ID, input("r")), "STATE_CHANGED");
        var own = r().status(PENDING_RECONCILIATION);
        own.recorder = ME;
        lock(own);
        var lech = new ProcurementCommandInput(
                "r", null, null, null, null, null, 5L, null, null, null, null, null, null, null);
        assertConflict(() -> service.recordDiscrepancy(null, ID, lech), "PURCHASE_RECORDER_CANNOT_RECONCILE");
    }

    // ---- resolveDiscrepancy, confirmRefund ---------------------------------------------------------------------

    private R discrepancy() {
        var d = r().status(DISCREPANCY);
        d.reconciledBy = 60L;
        return d;
    }

    @Test
    void resolveDiscrepancy_acceptingClosesTheRequestAndNotifiesTheReconciler() {
        lock(discrepancy());
        service.resolveDiscrepancy(null, ID, resolution("ACCEPT_DISCREPANCY", "Chấp nhận"));
        assertThat(columns(RECONCILED)).containsEntry("discrepancy_resolution", "ACCEPT_DISCREPANCY");
        assertThat(lastEvent().notificationRequests()).hasSize(1);
    }

    @Test
    void resolveDiscrepancy_acceptingASelfAdvancedRequestWaitsForReimbursement() {
        lock(discrepancy().self());
        service.resolveDiscrepancy(null, ID, resolution("ACCEPT_DISCREPANCY", "Chấp nhận"));
        assertThat(columns(AWAITING_REIMBURSEMENT)).containsKey("awaiting_reimbursement_at");
    }

    @Test
    void resolveDiscrepancy_requestingARefundKeepsTheDiscrepancy() {
        lock(discrepancy());
        service.resolveDiscrepancy(null, ID, resolution("REQUEST_REFUND", "Hoàn tiền"));
        assertThat(columns(DISCREPANCY)).containsKey("refund_requested_at");
    }

    @Test
    void resolveDiscrepancy_withoutAReconcilerNotifiesOnlyTheCreator() {
        var d = r().status(DISCREPANCY);
        lock(d);
        service.resolveDiscrepancy(null, ID, resolution("ACCEPT_DISCREPANCY", "ok"));
        var event = lastEvent();
        assertThat(event.notificationRequests()).hasSize(1);
        assertThat(event.notificationRequests().get(0).recipientGroups()).hasSize(1);
    }

    @Test
    void resolveDiscrepancy_rules() {
        lock(r());
        assertConflict(
                () -> service.resolveDiscrepancy(null, ID, resolution("ACCEPT_DISCREPANCY", "r")), "STATE_CHANGED");
        var decided = discrepancy();
        decided.resolution = "ACCEPT_DISCREPANCY";
        lock(decided);
        assertConflict(
                () -> service.resolveDiscrepancy(null, ID, resolution("ACCEPT_DISCREPANCY", "r")), "STATE_CHANGED");
        lock(discrepancy());
        assertThatThrownBy(() -> service.resolveDiscrepancy(null, ID, resolution("ACCEPT_DISCREPANCY", null)))
                .isInstanceOf(ReasonRequiredException.class);
        assertThatThrownBy(() -> service.resolveDiscrepancy(null, ID, resolution("OTHER", "r")))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.resolveDiscrepancy(null, ID, resolution(null, "r")))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void resolveDiscrepancy_selfAdvancedRequestCannotAskForARefund() {
        lock(discrepancy().self());
        assertConflict(
                () -> service.resolveDiscrepancy(null, ID, resolution("REQUEST_REFUND", "r")),
                "SELF_ADVANCED_NO_REFUND");
    }

    @Test
    void confirmRefund_accountantClosesARefundRequest() {
        accountant();
        var d = discrepancy();
        d.resolution = "REQUEST_REFUND";
        lock(d);
        service.confirmRefund(null, ID);
        assertThat(columns(RECONCILED))
                .containsEntry("refund_confirmed_by_staff_id", ME)
                .containsKey("refund_confirmed_at");
    }

    @Test
    void confirmRefund_rules() {
        accountant();
        lock(r());
        assertConflict(() -> service.confirmRefund(null, ID), "STATE_CHANGED");
        lock(discrepancy());
        assertConflict(() -> service.confirmRefund(null, ID), "STATE_CHANGED");
        var accepted = discrepancy();
        accepted.resolution = "ACCEPT_DISCREPANCY";
        lock(accepted);
        assertConflict(() -> service.confirmRefund(null, ID), "STATE_CHANGED");
        var refund = discrepancy();
        refund.resolution = "REQUEST_REFUND";
        lock(refund);
        when(user.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        assertThatThrownBy(() -> service.confirmRefund(null, ID)).isInstanceOf(PermissionDeniedException.class);
    }

    // ---- approveExcess -----------------------------------------------------------------------------------------

    @Test
    void approveExcess_managerAcceptsTheExcess() {
        var excess = r().status(PENDING_RECONCILIATION);
        excess.excessReason = "Giá tăng";
        lock(excess);
        service.approveExcess(null, ID, input("Chấp nhận"));
        assertThat(columns(PENDING_RECONCILIATION))
                .containsEntry("excess_approved_by_staff_id", ME)
                .containsKey("excess_approved_at");
        assertThat(lastEvent().notificationRequests()).hasSize(1);
    }

    @Test
    void approveExcess_rules() {
        lock(r());
        assertConflict(() -> service.approveExcess(null, ID, input("r")), "STATE_CHANGED");
        lock(r().status(PENDING_RECONCILIATION));
        assertConflict(() -> service.approveExcess(null, ID, input("r")), "STATE_CHANGED");
        var excess = r().status(PENDING_RECONCILIATION);
        excess.excessReason = "x";
        lock(excess);
        assertThatThrownBy(() -> service.approveExcess(null, ID, input(null)))
                .isInstanceOf(ReasonRequiredException.class);
        excess.excessApprovedAt = NOW;
        lock(excess);
        assertConflict(() -> service.approveExcess(null, ID, input("r")), "STATE_CHANGED");
    }

    // ---- recordUrgentPurchase ----------------------------------------------------------------------------------

    private void urgentItem() {
        when(urgentItems.find(9L))
                .thenReturn(Optional.of(item(DEPARTMENT, UrgentItem.Type.OTHER, 5_000, UrgentItem.Status.ACTIVE)));
    }

    private R urgentRequest() {
        var u = r().lines(List.of(urgentLine(1_000, 9L)));
        u.estimated = 1_000;
        return u;
    }

    @Test
    void recordUrgentPurchase_buysFromTheTableAndSelfAdvances() {
        urgentItem();
        lock(urgentRequest());
        service.recordUrgentPurchase(null, ID, urgentPurchase(1_100L, TODAY, " Chợ ", List.of(5L, 6L)));
        var saved = columns(PENDING_RECONCILIATION);
        assertThat(saved).containsEntry("approval_basis", "URGENT_LIST").containsEntry("self_advanced", true);
        assertThat(saved).containsEntry("approved_amount", 1_000L).containsEntry("supplier", "Chợ");
        verify(files).attach(5L, ProcurementRequestService.RECEIPT, ID);
        verify(files).attach(6L, ProcurementRequestService.RECEIPT, ID);
        assertThat(lastEvent().notificationRequests()).hasSize(1);
    }

    @Test
    void recordUrgentPurchase_aPendingRequestIsAlsoAccepted() {
        urgentItem();
        lock(urgentRequest().status(PENDING_APPROVAL));
        service.recordUrgentPurchase(null, ID, urgentPurchase(1_000L, TODAY, "Chợ", List.of(5L)));
        verify(store).transition(eq(ID), eq(PENDING_RECONCILIATION), any(), any(), any());
    }

    @Test
    void recordUrgentPurchase_statusAndRoleRules() {
        lock(urgentRequest().status(APPROVED));
        assertConflict(
                () -> service.recordUrgentPurchase(null, ID, urgentPurchase(1L, TODAY, "A", List.of(5L))),
                "STATE_CHANGED");
        var other = urgentRequest();
        lock(other);
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.of(99L));
        assertThatThrownBy(() -> service.recordUrgentPurchase(null, ID, urgentPurchase(1L, TODAY, "A", List.of(5L))))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void recordUrgentPurchase_assetsAreNotUrgent() {
        lock(urgentRequest().type(ProcurementType.ASSET));
        assertConflict(
                () -> service.recordUrgentPurchase(null, ID, urgentPurchase(1L, TODAY, "A", List.of(5L))),
                "ASSET_NOT_URGENT");
    }

    @Test
    void recordUrgentPurchase_needsAReason() {
        lock(urgentRequest());
        var noReason = new ProcurementCommandInput(
                null, null, 1L, TODAY, "A", List.of(5L), null, null, null, null, null, null, null, null);
        assertThatThrownBy(() -> service.recordUrgentPurchase(null, ID, noReason))
                .isInstanceOf(ReasonRequiredException.class);
    }

    @Test
    void recordUrgentPurchase_amountDateAndSupplierAreRequired() {
        lock(urgentRequest());
        for (var bad : List.of(
                urgentPurchase(null, TODAY, "A", List.of(5L)),
                urgentPurchase(0L, TODAY, "A", List.of(5L)),
                urgentPurchase(10L, null, "A", List.of(5L)),
                urgentPurchase(10L, TODAY, null, List.of(5L)),
                urgentPurchase(10L, TODAY, " ", List.of(5L))))
            assertThatThrownBy(() -> service.recordUrgentPurchase(null, ID, bad))
                    .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void recordUrgentPurchase_receiptsAreRequired() {
        lock(urgentRequest());
        assertConflict(
                () -> service.recordUrgentPurchase(null, ID, urgentPurchase(10L, TODAY, "A", null)),
                "RECEIPT_REQUIRED");
        assertConflict(
                () -> service.recordUrgentPurchase(null, ID, urgentPurchase(10L, TODAY, "A", List.of())),
                "RECEIPT_REQUIRED");
    }

    @Test
    void recordUrgentPurchase_everyLineMustComeFromTheTable() {
        lock(r());
        assertConflict(
                () -> service.recordUrgentPurchase(null, ID, urgentPurchase(10L, TODAY, "A", List.of(5L))),
                "URGENT_ITEM_REQUIRED");
    }

    @Test
    void recordUrgentPurchase_lineMustStillBeWithinItsTableItem() {
        when(urgentItems.find(9L))
                .thenReturn(Optional.of(item(DEPARTMENT, UrgentItem.Type.OTHER, 500, UrgentItem.Status.ACTIVE)));
        lock(urgentRequest());
        assertConflict(
                () -> service.recordUrgentPurchase(null, ID, urgentPurchase(10L, TODAY, "A", List.of(5L))),
                "URGENT_LIMIT_EXCEEDED");
    }

    @Test
    void recordUrgentPurchase_actualAmountIsLimitedByTheEstimatePlusTolerance() {
        urgentItem();
        lock(urgentRequest());
        assertConflict(
                () -> service.recordUrgentPurchase(null, ID, urgentPurchase(1_101L, TODAY, "A", List.of(5L))),
                "ACTUAL_ABOVE_ESTIMATE");
        service.recordUrgentPurchase(null, ID, urgentPurchase(1_100L, TODAY, "A", List.of(5L)));
    }

    @Test
    void recordUrgentPurchase_purchaseDateMustBeBetweenCreationAndToday() {
        urgentItem();
        lock(urgentRequest());
        var beforeCreation = TODAY.minusDays(10);
        assertConflict(
                () -> service.recordUrgentPurchase(null, ID, urgentPurchase(10L, beforeCreation, "A", List.of(5L))),
                "PURCHASE_DATE_BEFORE_REQUEST");
        assertConflict(
                () -> service.recordUrgentPurchase(null, ID, urgentPurchase(10L, TODAY.plusDays(1), "A", List.of(5L))),
                "PURCHASE_DATE_IN_FUTURE");
        verify(files, never()).attach(anyLong(), any(), anyLong());
    }

    // ---- list --------------------------------------------------------------------------------------------------

    @Test
    void list_withoutTheViewPermissionIsRefused() {
        when(permissions.permissions(user)).thenReturn(Set.of());
        assertThatThrownBy(() -> service.list(null, null)).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void list_managerAndAccountantSeeEveryRequest() {
        when(permissions.permissions(user))
                .thenReturn(Set.of(new PermissionKey(Function.PURCHASE_REQUEST, Operation.VIEW)));
        when(store.list(null, null, null, null)).thenReturn(List.of(r().build()));
        when(user.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        assertThat(service.list(null, null)).hasSize(1);
        when(user.roles()).thenReturn(Set.of(Role.ACCOUNTANT));
        assertThat(service.list(null, null)).hasSize(1);
    }

    @Test
    void list_departmentLeadSeesTheDepartmentAndOwnRequests() {
        when(permissions.permissions(user))
                .thenReturn(Set.of(new PermissionKey(Function.PURCHASE_REQUEST, Operation.VIEW)));
        when(duty.departmentOf(eq(ME), any())).thenReturn(Optional.of(DEPARTMENT));
        service.list(DEPARTMENT, DRAFT);
        verify(store).list(Set.of(DEPARTMENT), ME, DEPARTMENT, DRAFT);
    }

    @Test
    void list_staffWhoDoNotLeadSeeOnlyTheirOwnRequests() {
        when(permissions.permissions(user))
                .thenReturn(Set.of(new PermissionKey(Function.PURCHASE_REQUEST, Operation.VIEW)));
        when(duty.departmentOf(eq(ME), any())).thenReturn(Optional.of(DEPARTMENT));
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.of(99L));
        service.list(null, null);
        verify(store).list(Set.of(), ME, null, null);
        when(duty.departmentOf(eq(ME), any())).thenReturn(Optional.empty());
        service.list(null, null);
    }

    // ---- received ----------------------------------------------------------------------------------------------

    @Test
    void received_isUnknownForRequestsThatAreNotMedication() {
        assertThat(service.received(r().build())).isNull();
    }

    @Test
    void received_isUnknownWithoutTheIntakeSource() {
        when(intakes.getIfAvailable()).thenReturn(null);
        assertThat(service.received(r().type(ProcurementType.MEDICATION).build()))
                .isNull();
    }

    @Test
    void received_allLinesMustHavePassedTheIntake() {
        var port = mock(ProcurementIntakePort.class);
        when(intakes.getIfAvailable()).thenReturn(port);
        var two = r().type(ProcurementType.MEDICATION)
                .lines(List.of(line("A", 1, "1"), line("B", 1, "1")))
                .build();
        when(port.passedLineIds(ID)).thenReturn(Set.of(ProcurementLineId.of(ID, 0)));
        assertThat(service.received(two)).isFalse();
        when(port.passedLineIds(ID)).thenReturn(Set.of(ProcurementLineId.of(ID, 0), ProcurementLineId.of(ID, 1)));
        assertThat(service.received(two)).isTrue();
    }

    // ---- allowedCommands ---------------------------------------------------------------------------------------

    private List<String> commands(R r, Set<String> granted) {
        lock(r);
        when(permissions.allowedCommands(any(), any(), any())).thenReturn(granted);
        return service.allowedCommands(r.build());
    }

    private static final Set<String> UPDATE = Set.of("UPDATE");
    private static final Set<String> APPROVE = Set.of("APPROVE");
    private static final Set<String> BOTH = Set.of("UPDATE", "APPROVE");

    @Test
    void allowedCommands_nonStaffAccountHasNone() {
        when(user.staffId()).thenReturn(Optional.empty());
        assertThat(service.allowedCommands(r().build())).isEmpty();
    }

    @Test
    void allowedCommands_draftOfTheCreatorLead() {
        assertThat(commands(r(), UPDATE)).containsExactly("update", "submit", "cancel");
    }

    @Test
    void allowedCommands_draftWithoutPermissionHasNone() {
        assertThat(commands(r(), Set.of())).isEmpty();
    }

    @Test
    void allowedCommands_draftOfAnotherCreatorOffersOnlyUrgentPurchaseToTheLead() {
        var other = r();
        other.creator = 99L;
        other.lines = List.of(urgentLine(100, 9L));
        assertThat(commands(other, UPDATE)).containsExactly("record-urgent-purchase");
    }

    @Test
    void allowedCommands_creatorWhoIsNotTheLeadMayOnlyCancel() {
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.of(99L));
        assertThat(commands(r(), UPDATE)).containsExactly("cancel");
    }

    @Test
    void allowedCommands_urgentPurchaseNeedsEveryLineFromTheTableAndNoAsset() {
        var mixed = r().lines(List.of(urgentLine(100, 9L), urgentLine(100, null)));
        assertThat(commands(mixed, UPDATE)).doesNotContain("record-urgent-purchase");
        assertThat(commands(r().lines(List.of()), UPDATE)).doesNotContain("record-urgent-purchase");
        assertThat(commands(r().type(ProcurementType.ASSET).lines(List.of(urgentLine(100, 9L))), UPDATE))
                .doesNotContain("record-urgent-purchase");
        assertThat(commands(r().lines(List.of(urgentLine(100, 9L))), UPDATE)).contains("record-urgent-purchase");
    }

    @Test
    void allowedCommands_pendingRequestForTheCreatorAndTheManager() {
        assertThat(commands(r().status(PENDING_APPROVAL), BOTH)).containsExactly("withdraw", "approve", "reject");
        assertThat(commands(r().status(PENDING_APPROVAL), APPROVE)).containsExactly("approve", "reject");
        assertThat(commands(r().status(PENDING_APPROVAL), UPDATE)).containsExactly("withdraw");
        var urgent = r().status(PENDING_APPROVAL).lines(List.of(urgentLine(100, 9L)));
        urgent.creator = 99L;
        assertThat(commands(urgent, UPDATE)).containsExactly("record-urgent-purchase");
    }

    @Test
    void allowedCommands_approvedRequestForTheLeadAndTheAccountant() {
        assertThat(commands(r().status(APPROVED), UPDATE)).containsExactly("record-purchased", "cancel");
        accountant();
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.of(99L));
        assertThat(commands(r().status(APPROVED), UPDATE)).containsExactly("record-advance");
    }

    @Test
    void allowedCommands_advanceIsOfferedOnlyOnceAndNeverForSelfAdvance() {
        accountant();
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.of(99L));
        var advanced = r().status(APPROVED);
        advanced.advance = new Advance(1, TODAY, "CASH", 1L, 2L);
        assertThat(commands(advanced, UPDATE)).isEmpty();
        assertThat(commands(r().status(APPROVED).self(), UPDATE)).isEmpty();
    }

    @Test
    void allowedCommands_awaitingReimbursementForAReconcilingAccountant() {
        accountant();
        assertThat(commands(r().status(AWAITING_REIMBURSEMENT), UPDATE)).containsExactly("confirm-reimbursement");
        var own = r().status(AWAITING_REIMBURSEMENT);
        own.recorder = ME;
        assertThat(commands(own, UPDATE)).isEmpty();
        assertThat(commands(r().status(AWAITING_REIMBURSEMENT), Set.of())).isEmpty();
    }

    @Test
    void allowedCommands_pendingReconciliation() {
        accountant();
        assertThat(commands(r().status(PENDING_RECONCILIATION), UPDATE))
                .containsExactly("confirm-match", "return-for-reconciliation", "record-discrepancy");
        var excess = r().status(PENDING_RECONCILIATION);
        excess.excessReason = "x";
        assertThat(commands(excess, BOTH))
                .containsExactly("approve-excess", "return-for-reconciliation", "record-discrepancy");
        assertThat(commands(excess, APPROVE)).containsExactly("approve-excess");
        assertThat(commands(r().status(PENDING_RECONCILIATION), APPROVE)).isEmpty();
    }

    @Test
    void allowedCommands_discrepancy() {
        assertThat(commands(r().status(DISCREPANCY), APPROVE)).containsExactly("resolve-discrepancy");
        assertThat(commands(r().status(DISCREPANCY), UPDATE)).isEmpty();
        var refund = r().status(DISCREPANCY);
        refund.resolution = "REQUEST_REFUND";
        assertThat(commands(refund, APPROVE)).isEmpty();
        accountant();
        assertThat(commands(refund, APPROVE)).containsExactly("confirm-refund");
        var accepted = r().status(DISCREPANCY);
        accepted.resolution = "ACCEPT_DISCREPANCY";
        assertThat(commands(accepted, APPROVE)).isEmpty();
    }

    @Test
    void allowedCommands_closedRequestsHaveNone() {
        for (var status : new ProcurementStatus[] {RECONCILED, REJECTED, CANCELLED})
            assertThat(commands(r().status(status), BOTH)).isEmpty();
    }
}
