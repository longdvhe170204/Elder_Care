package com.eldercare.backend.billing.internal.period.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import com.eldercare.backend.administration.shared.api.ResidentModuleStateApi;
import com.eldercare.backend.billing.api.dto.CostType;
import com.eldercare.backend.billing.api.events.CostItemChanged;
import com.eldercare.backend.billing.api.events.CostStatementFinalized;
import com.eldercare.backend.billing.internal.governance.service.CostAccess;
import com.eldercare.backend.billing.internal.item.domain.CostItemRecord;
import com.eldercare.backend.billing.internal.item.persistence.CostItemStore;
import com.eldercare.backend.billing.internal.item.service.CostItemHistory;
import com.eldercare.backend.billing.internal.period.domain.BillingResidentState;
import com.eldercare.backend.billing.internal.period.domain.CostStatementRecord;
import com.eldercare.backend.billing.internal.period.persistence.CostStatementStore;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.VersionMismatchException;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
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
 * Nhánh của {@link CostStatementService}: gửi chốt (cửa sổ gửi, khoản nháp, cảnh báo tăng chi phí), trả lại bảng, chốt bảng
 * (duyệt cùng lệnh, tổng, thông báo người thân, Kế toán) và các hàm định dạng.
 */
class CostStatementServiceBranchTest {

    private static final Instant NOW = Instant.parse("2026-12-06T03:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 6);
    private static final Reason REASON = new Reason("Sai đơn giá");

    private CostStatementStore store;
    private CostItemStore items;
    private CostLock locks;
    private CostAccess access;
    private CostBillingCoverage coverage;
    private ParameterApi parameters;
    private AuditLogApi audit;
    private ApplicationEventPublisher events;
    private CostNotifications notifications;
    private CostItemHistory history;
    private ResidentApi residentApi;
    private ObjectProvider<ResidentApi> residents;
    private ResidentModuleStateApi states;
    private CostStatementService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        store = mock(CostStatementStore.class);
        items = mock(CostItemStore.class);
        locks = mock(CostLock.class);
        access = mock(CostAccess.class);
        coverage = mock(CostBillingCoverage.class);
        parameters = mock(ParameterApi.class);
        audit = mock(AuditLogApi.class);
        events = mock(ApplicationEventPublisher.class);
        notifications = mock(CostNotifications.class);
        history = mock(CostItemHistory.class);
        residentApi = mock(ResidentApi.class);
        residents = mock(ObjectProvider.class);
        states = mock(ResidentModuleStateApi.class);
        BusinessTime time = mock(BusinessTime.class);
        when(time.now()).thenReturn(NOW);
        when(time.today()).thenReturn(TODAY);
        CurrentUser user = mock(CurrentUser.class);
        when(user.accountId()).thenReturn(50L);
        when(access.user()).thenReturn(user);
        ParameterValue threshold = mock(ParameterValue.class);
        when(threshold.asPercent()).thenReturn(BigDecimal.TEN);
        when(parameters.read(any())).thenReturn(threshold);
        when(states.get(any(), anyLong())).thenReturn(Optional.empty());
        when(residents.getIfAvailable()).thenReturn(residentApi);
        when(notifications.request(
                        anyString(),
                        anyString(),
                        anyLong(),
                        any(),
                        anyString(),
                        anyString(),
                        any(),
                        any(),
                        any(),
                        any()))
                .thenReturn(mock(NotificationRequest.class));
        service = new CostStatementService(
                store,
                items,
                locks,
                access,
                coverage,
                parameters,
                time,
                audit,
                events,
                notifications,
                history,
                residents,
                states);
    }

    // --- dữ liệu -----------------------------------------------------------------------------------------------

    private static CostStatementRecord statement(String status) {
        return new CostStatementRecord(7, 100, 20, YearMonth.of(2026, 10), "REGULAR", false, null, status, null, 4);
    }

    private static CostStatementRecord statement(String status, String type, boolean finalPeriod, YearMonth month) {
        return new CostStatementRecord(7, 100, 20, month, type, finalPeriod, null, status, null, 4);
    }

    private void locked(CostStatementRecord s) {
        when(store.statement(7L)).thenReturn(s);
        when(store.lockedStatement(7L)).thenReturn(s);
    }

    private static CostItemRecord item(long id, String status, Long amount, CostType type) {
        return new CostItemRecord(id, 7, 20, 100, type, "EVENT", status, amount, Set.of(), null, 1, null);
    }

    private static CostItemRecord item(long id, String status, Long amount, Set<String> flags, Long checkedBy) {
        return new CostItemRecord(id, 7, 20, 100, CostType.SERVICE, "EVENT", status, amount, flags, checkedBy, 1, null);
    }

    private static CostItemRecord manual(long id, String status, Long amount, String origin, Long originalPeriodId) {
        return new CostItemRecord(
                id, 7, 20, 100, CostType.OTHER, origin, status, amount, Set.of(), null, 1, originalPeriodId);
    }

    private static List<String> codes(BusinessException e) {
        return List.of(e.errorCode());
    }

    private void expectError(Runnable action, String code) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(codes(e)).containsExactly(code));
    }

    // --- read, khóa --------------------------------------------------------------------------------------------

    @Test
    void read_checksTheViewPermissionAndReturnsTheStatement() {
        locked(statement("OPEN"));
        assertThat(service.read(7L).id()).isEqualTo(7L);
        verify(access).viewOrCommand(any(), any(), eq("M11.COST_STATEMENT"), eq(7L), eq(20L));
    }

    @Test
    void locked_finalizedStatementCannotBeChanged() {
        locked(statement("FINALIZED"));
        expectError(() -> service.submit(7L), "STATEMENT_FINALIZED");
        expectError(() -> service.finalizeStatement(7L, "\"4\""), "STATEMENT_FINALIZED");
        expectError(() -> service.returnStatement(7L, List.of(), REASON), "STATEMENT_FINALIZED");
    }

    @Test
    void locked_rolePermissionIsCheckedBeforeAndAfterReadingTheStatement() {
        locked(statement("OPEN"));
        service.submit(7L);
        verify(access).require(eq(Role.OFFICE_STAFF), any(), any(), eq("M11.COST_STATEMENT"), eq(0L), eq(null));
        verify(access).require(eq(Role.OFFICE_STAFF), any(), any(), eq("M11.COST_STATEMENT"), eq(7L), eq(20L));
        verify(locks).resident(20L);
        verify(store).lockPeriod(100L);
        verify(locks).statement(20L, 7L);
    }

    @Test
    void locked_refusedRoleStopsTheCommand() {
        when(store.statement(7L)).thenReturn(statement("OPEN"));
        when(access.require(any(), any(), any(), anyString(), anyLong(), any()))
                .thenThrow(new PermissionDeniedException("không có quyền"));
        assertThatThrownBy(() -> service.submit(7L)).isInstanceOf(PermissionDeniedException.class);
        verify(store, never()).lockedStatement(anyLong());
    }

    // --- submit ------------------------------------------------------------------------------------------------

    @Test
    void submit_statementNotOpenIsConflict() {
        locked(statement("AWAITING_FINALIZATION"));
        expectError(() -> service.submit(7L), "CONDITION_NOT_MET");
    }

    @Test
    void submit_monthNotEndedYetIsBlocked() {
        locked(statement("OPEN", "REGULAR", false, YearMonth.of(2026, 12)));
        expectError(() -> service.submit(7L), "PERIOD_NOT_ENDED");
    }

    @Test
    void submit_lastDayOfTheMonthIsStillBlocked() {
        locked(statement("OPEN", "REGULAR", false, YearMonth.of(2026, 12)));
        when(items.lockItems(7L)).thenReturn(List.of());
        expectError(() -> service.submit(7L), "PERIOD_NOT_ENDED");
    }

    @Test
    void submit_monthFinishedIsAllowed() {
        locked(statement("OPEN"));
        when(items.lockItems(7L)).thenReturn(List.of(item(1, "CHECKED", 100L, CostType.SERVICE)));
        assertThat(service.submit(7L)).isEmpty();
        verify(store).submit(7L, 50L, NOW, null);
    }

    @Test
    void submit_stopDateReachedAllowsTheCurrentMonth() {
        locked(statement("OPEN", "REGULAR", false, YearMonth.of(2026, 12)));
        when(states.get(any(), eq(20L)))
                .thenReturn(
                        Optional.of(new BillingResidentState(null, null, LocalDate.of(2026, 12, 1), null, 0, null)));
        when(items.lockItems(7L)).thenReturn(List.of());
        service.submit(7L);
        verify(store).submit(eq(7L), eq(50L), eq(NOW), any());
    }

    @Test
    void submit_finalPeriodBeforeTheStopDateIsBlocked() {
        locked(new CostStatementRecord(
                7, 100, 20, YearMonth.of(2026, 10), "REGULAR", true, LocalDate.of(2026, 12, 20), "OPEN", null, 4));
        expectError(() -> service.submit(7L), "PERIOD_NOT_ENDED");
    }

    @Test
    void submit_supplementaryStatementIsNeverBlockedByTheWindow() {
        locked(statement("OPEN", "SUPPLEMENTARY", false, YearMonth.of(2026, 12)));
        when(items.lockItems(7L)).thenReturn(List.of());
        service.submit(7L);
        verify(store).submit(7L, 50L, NOW, null);
    }

    // Q-555: gửi chốt là bước kiểm tra, mọi khoản Nháp chuyển Đã kiểm tra cùng lệnh (người gửi là người kiểm tra)
    @Test
    void submit_draftItemsAreCheckedByTheSubmission() {
        locked(statement("OPEN"));
        CostItemRecord first = item(1, "DRAFT", 10L, CostType.SERVICE);
        CostItemRecord checked = item(2, "CHECKED", 10L, CostType.SERVICE);
        CostItemRecord third = item(3, "DRAFT", 10L, CostType.OTHER);
        when(items.lockItems(7L)).thenReturn(List.of(first, checked, third));
        service.submit(7L);
        verify(items).transition(first, "CHECKED", 50L, NOW, null);
        verify(items).transition(third, "CHECKED", 50L, NOW, null);
        verify(items, never()).transition(eq(checked), anyString(), anyLong(), any(), any());
        verify(history).changed(first, "CHECKED", "CHECK", null);
        verify(history).changed(third, "CHECKED", "CHECK", null);
        verify(store).submit(7L, 50L, NOW, null);
    }

    @Test
    void submit_draftWithoutAPriceBlocksListingIt_nothingChecked() {
        locked(statement("OPEN"));
        when(items.lockItems(7L))
                .thenReturn(List.of(
                        item(1, "DRAFT", 10L, CostType.SERVICE),
                        item(3, "DRAFT", null, CostType.OTHER),
                        item(4, "DRAFT", 10L, Set.of("MISSING_UNIT_PRICE"), null)));
        assertThatThrownBy(() -> service.submit(7L)).isInstanceOfSatisfying(BusinessException.class, e -> {
            assertThat(e.errorCode()).isEqualTo("DRAFT_ITEMS_REMAIN");
            assertThat(e.properties().toString())
                    .contains("itemId=3", "itemId=4")
                    .doesNotContain("itemId=1");
        });
        verify(items, never()).transition(any(), anyString(), anyLong(), any(), any());
        verify(store, never()).submit(anyLong(), anyLong(), any(), any());
    }

    @Test
    void submit_notifiesTheManagerAndAuditsTheSubmission() {
        locked(statement("OPEN"));
        when(items.lockItems(7L)).thenReturn(List.of());
        service.submit(7L);
        verify(audit).write(any());
        verify(notifications)
                .staff(
                        eq("COST_STATEMENT_SUBMITTED"),
                        eq(7L),
                        eq(20L),
                        eq("M11:SUBMIT:7:5"),
                        anyString(),
                        eq(Role.NURSING_HOME_MANAGER),
                        eq(NOW),
                        eq(50L));
        verify(notifications, never())
                .staff(eq("COST_CHANGE_WARNING"), anyLong(), anyLong(), any(), any(), any(), any(), any());
    }

    private void withPrevious(List<CostItemRecord> current, List<CostItemRecord> previous, boolean fullMonths) {
        locked(statement("OPEN"));
        CostStatementRecord prev =
                new CostStatementRecord(6, 99, 20, YearMonth.of(2026, 9), "REGULAR", false, null, "FINALIZED", null, 2);
        when(store.previous(any())).thenReturn(Optional.of(prev));
        when(items.lockItems(7L)).thenReturn(current);
        when(items.lockItems(6L)).thenReturn(previous);
        when(coverage.fullMonth(anyLong(), any())).thenReturn(fullMonths);
    }

    @Test
    void submit_increaseAboveTheThresholdWarnsTheOfficeWithTheRatio() {
        withPrevious(
                List.of(item(1, "CHECKED", 2000L, CostType.SERVICE)),
                List.of(item(2, "FINALIZED", 1000L, CostType.SERVICE)),
                true);
        var warning = service.submit(7L);
        assertThat(warning).isPresent();
        ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
        verify(notifications)
                .staff(
                        eq("COST_CHANGE_WARNING"),
                        eq(7L),
                        eq(20L),
                        eq("M11:CHANGE:7:5"),
                        content.capture(),
                        eq(Role.OFFICE_STAFF),
                        eq(NOW),
                        eq(50L));
        assertThat(content.getValue())
                .startsWith("Chi phí tăng 100.000000% so với kỳ trước")
                .contains("Dịch vụ");
        verify(store).submit(eq(7L), eq(50L), eq(NOW), eq(warning.get()));
    }

    @Test
    void submit_increaseFromAZeroPreviousTotalSaysSo() {
        withPrevious(List.of(item(1, "CHECKED", 500L, CostType.MEDICATION)), List.of(), true);
        service.submit(7L);
        ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
        verify(notifications)
                .staff(eq("COST_CHANGE_WARNING"), anyLong(), anyLong(), any(), content.capture(), any(), any(), any());
        assertThat(content.getValue())
                .startsWith("Chi phí tăng từ tổng kỳ trước bằng 0 đồng")
                .contains("Thuốc");
    }

    @Test
    void submit_increaseBelowTheThresholdHasNoWarning() {
        withPrevious(
                List.of(item(1, "CHECKED", 1050L, CostType.SERVICE)),
                List.of(item(2, "FINALIZED", 1000L, CostType.SERVICE)),
                true);
        assertThat(service.submit(7L)).isEmpty();
    }

    @Test
    void submit_incompleteMonthsAreNotCompared() {
        withPrevious(
                List.of(item(1, "CHECKED", 5000L, CostType.SERVICE)),
                List.of(item(2, "FINALIZED", 1000L, CostType.SERVICE)),
                false);
        assertThat(service.submit(7L)).isEmpty();
    }

    @Test
    void submit_noPreviousStatementHasNoWarning() {
        locked(statement("OPEN"));
        when(store.previous(any())).thenReturn(Optional.empty());
        when(items.lockItems(7L)).thenReturn(List.of());
        assertThat(service.submit(7L)).isEmpty();
    }

    @Test
    void submit_comparisonIgnoresCancelledNullAmountAndLaterPeriodAdjustments() {
        withPrevious(
                List.of(
                        item(1, "CHECKED", 1000L, CostType.SERVICE),
                        item(2, "CANCELLED", 9000L, CostType.SERVICE),
                        item(3, "CHECKED", null, CostType.SERVICE),
                        manual(4, "CHECKED", 9000L, "ADJUSTMENT", 55L)),
                List.of(item(5, "FINALIZED", 1000L, CostType.SERVICE)),
                true);
        assertThat(service.submit(7L)).isEmpty();
    }

    @Test
    void submit_adjustmentOfTheSamePeriodCountsInTheComparison() {
        withPrevious(
                List.of(item(1, "CHECKED", 1000L, CostType.SERVICE), manual(4, "CHECKED", 5000L, "ADJUSTMENT", 100L)),
                List.of(item(5, "FINALIZED", 1000L, CostType.SERVICE)),
                true);
        assertThat(service.submit(7L)).isPresent();
    }

    @Test
    void submit_everyCostTypeHasAVietnameseLabelInTheWarning() {
        Map<CostType, String> labels = Map.of(
                CostType.RESIDENCY_FEE, "Phí lưu trú",
                CostType.DAY_CARE_SESSION_FEE, "Phí buổi bán trú",
                CostType.SERVICE, "Dịch vụ",
                CostType.CONSUMABLE, "Vật phẩm tiêu hao",
                CostType.ACTIVITY, "Hoạt động",
                CostType.MEDICATION, "Thuốc",
                CostType.FAMILY_OVERNIGHT_STAY, "Người thân ở lại",
                CostType.FAMILY_MEAL, "Suất ăn người thân",
                CostType.PURCHASE_ASSISTANCE, "Mua hộ",
                CostType.OTHER, "Khoản khác");
        assertThat(labels).hasSize(CostType.values().length);
        for (CostType type : CostType.values()) {
            org.mockito.Mockito.clearInvocations(notifications);
            withPrevious(List.of(item(1, "CHECKED", 500L, type)), List.of(), true);
            service.submit(7L);
            ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
            verify(notifications)
                    .staff(
                            eq("COST_CHANGE_WARNING"),
                            anyLong(),
                            anyLong(),
                            any(),
                            content.capture(),
                            any(),
                            any(),
                            any());
            assertThat(content.getValue()).endsWith(labels.get(type));
        }
    }

    // --- returnStatement ---------------------------------------------------------------------------------------

    @Test
    void returnStatement_onlyAwaitingStatementsCanBeReturned() {
        locked(statement("OPEN"));
        expectError(() -> service.returnStatement(7L, List.of(1L), REASON), "CONDITION_NOT_MET");
    }

    @Test
    void returnStatement_selectedItemMissingFromTheStatementIsRejected() {
        locked(statement("AWAITING_FINALIZATION"));
        when(items.lockItems(7L)).thenReturn(List.of(item(1, "CHECKED", 10L, CostType.SERVICE)));
        expectError(() -> service.returnStatement(7L, List.of(99L), REASON), "CONDITION_NOT_MET");
    }

    @Test
    void returnStatement_selectedItemNotCheckedOrApprovedIsRejected() {
        locked(statement("AWAITING_FINALIZATION"));
        when(items.lockItems(7L)).thenReturn(List.of(item(1, "DRAFT", 10L, CostType.SERVICE)));
        expectError(() -> service.returnStatement(7L, List.of(1L), REASON), "CONDITION_NOT_MET");
    }

    @Test
    void returnStatement_checkedAndApprovedItemsGoBackToDraft() {
        locked(statement("AWAITING_FINALIZATION"));
        CostItemRecord checked = item(1, "CHECKED", 10L, CostType.SERVICE);
        CostItemRecord approved = item(2, "APPROVED", 10L, CostType.SERVICE);
        CostItemRecord untouched = item(3, "CHECKED", 10L, CostType.SERVICE);
        when(items.lockItems(7L)).thenReturn(List.of(checked, approved, untouched));
        service.returnStatement(7L, List.of(2L, 1L, 2L), REASON);
        verify(items).transition(checked, "DRAFT", 50L, NOW, "Sai đơn giá");
        verify(items).transition(approved, "DRAFT", 50L, NOW, "Sai đơn giá");
        verify(items, never()).transition(eq(untouched), anyString(), anyLong(), any(), any());
        verify(history).changed(checked, "DRAFT", "RETURN", REASON);
        verify(store).touch(7L, true);
        verify(events).publishEvent(any(CostItemChanged.class));
        verify(notifications)
                .staff(
                        eq("COST_STATEMENT_RETURNED"),
                        eq(7L),
                        eq(20L),
                        eq("M11:RETURN_TABLE:7:5"),
                        anyString(),
                        eq(Role.OFFICE_STAFF),
                        eq(NOW),
                        eq(50L));
        verify(audit, times(3)).write(any());
    }

    // Q-555: không còn chọn khoản; trả lại bảng thì mọi khoản Đã kiểm tra, Đã duyệt về Nháp
    @Test
    void returnStatement_withoutSelectedItemsReturnsEveryCheckedOrApprovedItem() {
        locked(statement("AWAITING_FINALIZATION"));
        CostItemRecord checked = item(1, "CHECKED", 10L, CostType.SERVICE);
        CostItemRecord approved = item(2, "APPROVED", 10L, CostType.SERVICE);
        CostItemRecord cancelled = item(3, "CANCELLED", 10L, CostType.SERVICE);
        when(items.lockItems(7L)).thenReturn(List.of(checked, approved, cancelled));
        service.returnStatement(7L, null, REASON);
        verify(items).transition(checked, "DRAFT", 50L, NOW, "Sai đơn giá");
        verify(items).transition(approved, "DRAFT", 50L, NOW, "Sai đơn giá");
        verify(items, never()).transition(eq(cancelled), anyString(), anyLong(), any(), any());
        verify(store).touch(7L, true);
    }

    // --- finalizeStatement -------------------------------------------------------------------------------------

    private void finalizable(List<CostItemRecord> first, List<CostItemRecord> second) {
        locked(statement("AWAITING_FINALIZATION"));
        when(items.lockItems(7L)).thenReturn(first, second);
        when(items.checkedItemsNeedingOwnApproval(7L)).thenReturn(List.of());
        when(coverage.expected(any())).thenReturn(Set.of(20L));
    }

    @Test
    void finalizeStatement_staleVersionIsRejected() {
        locked(statement("AWAITING_FINALIZATION"));
        assertThatThrownBy(() -> service.finalizeStatement(7L, "\"3\"")).isInstanceOf(VersionMismatchException.class);
        assertThatThrownBy(() -> service.finalizeStatement(7L, null)).isInstanceOf(VersionMismatchException.class);
    }

    @Test
    void finalizeStatement_statementNotSentForFinalizationIsConflict() {
        locked(statement("OPEN"));
        expectError(() -> service.finalizeStatement(7L, "\"4\""), "CONDITION_NOT_MET");
    }

    private void blockedBy(CostItemRecord blocked) {
        finalizable(List.of(blocked), List.of(blocked));
        assertThatThrownBy(() -> service.finalizeStatement(7L, "\"4\""))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.errorCode()).isEqualTo("UNAPPROVED_ITEMS_REMAIN");
                    assertThat(e.properties().toString()).contains("itemId=" + blocked.id());
                });
        verify(store, never()).finalizeStatement(anyLong(), anyLong(), any(), any());
    }

    @Test
    void finalizeStatement_draftItemBlocksTheFinalization() {
        blockedBy(item(1, "DRAFT", 10L, Set.of(), null));
    }

    // Q-555: khoản nhập tay, mua hộ, điều chỉnh được duyệt cùng lệnh chốt, không còn duyệt riêng
    @Test
    void finalizeStatement_manualItemIsApprovedWithTheStatement() {
        CostItemRecord manual = manual(1, "CHECKED", 10L, "MANUAL", null);
        finalizable(List.of(manual), List.of(manual(1, "APPROVED", 10L, "MANUAL", null)));
        when(items.checkedItemsNeedingOwnApproval(7L)).thenReturn(List.of(1L));
        service.finalizeStatement(7L, "\"4\"");
        verify(items).transition(manual, "APPROVED", 50L, NOW, null);
        verify(store).finalizeStatement(eq(7L), eq(50L), eq(NOW), any());
    }

    @Test
    void finalizeStatement_checkedItemWithoutAnAmountBlocks() {
        blockedBy(item(1, "CHECKED", null, Set.of(), 9L));
    }

    @Test
    void finalizeStatement_checkedItemWithAMissingPriceFlagBlocks() {
        blockedBy(item(1, "CHECKED", 10L, Set.of("MISSING_UNIT_PRICE"), 9L));
    }

    // Q-555: khoản vượt số đã đồng ý cần một lý do cho cả bảng
    @Test
    void finalizeStatement_itemOverTheConsentWithoutAReasonBlocksListingIt() {
        CostItemRecord over = item(1, "CHECKED", 10L, Set.of("EXCEEDS_CONSENT"), 9L);
        CostItemRecord urgent = item(2, "CHECKED", 10L, Set.of("URGENT_EXCESS"), 9L);
        finalizable(List.of(over, urgent), List.of(over, urgent));
        for (String reason : java.util.Arrays.asList(null, " "))
            assertThatThrownBy(() -> service.finalizeStatement(7L, "\"4\"", reason))
                    .isInstanceOfSatisfying(BusinessException.class, e -> {
                        assertThat(e.errorCode()).isEqualTo("EXCESS_APPROVAL_REASON_REQUIRED");
                        assertThat(e.properties().toString()).contains("itemId=1", "itemId=2");
                    });
        verify(items, never()).transition(any(), anyString(), anyLong(), any(), any());
        verify(store, never()).finalizeStatement(anyLong(), anyLong(), any(), any());
    }

    @Test
    void finalizeStatement_itemOverTheConsentWithAReasonIsApprovedAndTheRepresentativeTold() {
        CostItemRecord over = item(1, "CHECKED", 10L, Set.of("EXCEEDS_CONSENT"), 9L);
        finalizable(List.of(over), List.of(item(1, "APPROVED", 10L, Set.of("EXCEEDS_CONSENT"), 9L)));
        when(items.purchaseAllowedAmount(1L)).thenReturn(8L);
        service.finalizeStatement(7L, "\"4\"", "Giá tăng");
        verify(items).transition(over, "APPROVED", 50L, NOW, "Giá tăng");
        verify(history).changed(over, "APPROVED", "APPROVE", new Reason("Giá tăng"));
        verify(notifications)
                .request(
                        eq("PURCHASE_EXCESS_APPROVED"),
                        eq("M11.COST_ITEM"),
                        eq(1L),
                        eq(20L),
                        anyString(),
                        org.mockito.ArgumentMatchers.contains("Lý do: Giá tăng"),
                        any(),
                        any(),
                        eq(NOW),
                        eq(50L));
        verify(store).finalizeStatement(eq(7L), eq(50L), eq(NOW), any());
    }

    @Test
    void finalizeStatement_itemCheckedByTheFinalizerBlocks() {
        blockedBy(item(1, "CHECKED", 10L, Set.of(), 50L));
    }

    @Test
    void finalizeStatement_approvedItemWithOtherStatusNeverApprovesTwice() {
        CostItemRecord approved = item(1, "APPROVED", 10L, Set.of(), null);
        finalizable(List.of(approved), List.of(approved));
        service.finalizeStatement(7L, "\"4\"");
        verify(items, never()).transition(any(), eq("APPROVED"), anyLong(), any(), any());
        verify(items).transition(approved, "FINALIZED", 50L, NOW, null);
    }

    @Test
    void finalizeStatement_checkedItemIsApprovedAndFinalizedInOneCommand() {
        CostItemRecord checked = item(1, "CHECKED", 100L, Set.of(), 9L);
        CostItemRecord cancelled = item(2, "CANCELLED", 100L, Set.of(), null);
        CostItemRecord approvedNow = item(1, "APPROVED", 100L, Set.of(), 9L);
        finalizable(List.of(checked, cancelled), List.of(approvedNow, cancelled));
        service.finalizeStatement(7L, "\"4\"");
        verify(items).transition(checked, "APPROVED", 50L, NOW, null);
        verify(history).changed(checked, "APPROVED", "APPROVE", null);
        verify(items).transition(approvedNow, "FINALIZED", 50L, NOW, null);
        verify(items, never()).transition(eq(cancelled), anyString(), anyLong(), any(), any());
        ArgumentCaptor<Map<CostType, Long>> totals = ArgumentCaptor.forClass(Map.class);
        verify(store).finalizeStatement(eq(7L), eq(50L), eq(NOW), totals.capture());
        assertThat(totals.getValue()).containsEntry(CostType.SERVICE, 100L).hasSize(1);
    }

    @Test
    void finalizeStatement_publishesTheFinalizedEventsAndNotifiesFamilyWithCostRights() {
        CostItemRecord approved = item(1, "APPROVED", 700L, Set.of(), null);
        CostItemRecord other = new CostItemRecord(
                2, 7, 20, 100, CostType.MEDICATION, "EVENT", "APPROVED", 300L, Set.of(), null, 1, null);
        finalizable(List.of(approved, other), List.of(approved, other));
        service.finalizeStatement(7L, "\"4\"");
        ArgumentCaptor<Object> published = ArgumentCaptor.forClass(Object.class);
        verify(events, org.mockito.Mockito.atLeastOnce()).publishEvent(published.capture());
        assertThat(published.getAllValues()).anyMatch(e -> e instanceof CostItemChanged);
        assertThat(published.getAllValues())
                .anySatisfy(e -> assertThat(e).isInstanceOfSatisfying(CostStatementFinalized.class, f -> {
                    assertThat(f.total()).isEqualTo(1000L);
                    assertThat(f.residentId()).isEqualTo(20L);
                }));
        verify(notifications)
                .request(
                        eq("COST_STATEMENT_FINALIZED"),
                        eq("M11.COST_STATEMENT"),
                        eq(7L),
                        eq(20L),
                        eq("M11:FINALIZED:7"),
                        eq("Bảng chi phí tháng 10/2026 đã chốt: tổng 1.000 đ, đã trừ vào số dư."),
                        any(),
                        any(),
                        eq(NOW),
                        eq(50L));
    }

    @Test
    void finalizeStatement_cancelledAndNullAmountItemsAreNotSummed() {
        CostItemRecord approved = item(1, "APPROVED", 700L, Set.of(), null);
        CostItemRecord noAmount = item(2, "CANCELLED", null, Set.of(), null);
        finalizable(List.of(approved, noAmount), List.of(approved, noAmount));
        service.finalizeStatement(7L, "\"4\"");
        ArgumentCaptor<Map<CostType, Long>> totals = ArgumentCaptor.forClass(Map.class);
        verify(store).finalizeStatement(eq(7L), eq(50L), eq(NOW), totals.capture());
        assertThat(totals.getValue()).containsEntry(CostType.SERVICE, 700L);
    }

    @Test
    void finalizeStatement_periodCompletedIsAudited() {
        CostItemRecord approved = item(1, "APPROVED", 700L, Set.of(), null);
        finalizable(List.of(approved), List.of(approved));
        when(store.finalizePeriodIfComplete(eq(100L), any(), any())).thenReturn(true);
        service.finalizeStatement(7L, "\"4\"");
        // một dòng cho khoản, một cho kỳ, một cho bảng
        verify(audit, times(3)).write(any());
    }

    @Test
    void finalizeStatement_periodNotCompletedIsNotAudited() {
        CostItemRecord approved = item(1, "APPROVED", 700L, Set.of(), null);
        finalizable(List.of(approved), List.of(approved));
        when(store.finalizePeriodIfComplete(eq(100L), any(), any())).thenReturn(false);
        service.finalizeStatement(7L, "\"4\"");
        verify(audit, times(2)).write(any());
    }

    // --- Kế toán được báo khi chi phí tới ngày kết thúc đã chốt ------------------------------------------------

    private void finalizeWithOneItem(CostStatementRecord s) {
        locked(s);
        CostItemRecord approved = item(1, "APPROVED", 700L, Set.of(), null);
        when(items.lockItems(7L)).thenReturn(List.of(approved));
        when(items.checkedItemsNeedingOwnApproval(7L)).thenReturn(List.of());
        when(coverage.expected(any())).thenReturn(Set.of());
        service.finalizeStatement(7L, "\"" + s.version() + "\"");
    }

    private static CostStatementRecord regular(String status, YearMonth month, boolean finalPeriod, Long total) {
        return new CostStatementRecord(7, 100, 20, month, "REGULAR", finalPeriod, null, status, total, 4);
    }

    private void accountantNotified(boolean expected) {
        if (expected) {
            verify(notifications)
                    .staff(
                            eq("COST_FINAL_STATEMENT_FOR_ACCOUNTANT"),
                            eq("M11.BALANCE"),
                            anyLong(),
                            anyLong(),
                            anyString(),
                            anyString(),
                            eq(Role.ACCOUNTANT),
                            eq(NOW),
                            eq(50L));
        } else {
            verify(notifications, never())
                    .staff(
                            eq("COST_FINAL_STATEMENT_FOR_ACCOUNTANT"),
                            anyString(),
                            anyLong(),
                            anyLong(),
                            any(),
                            any(),
                            any(),
                            any(),
                            any());
        }
    }

    @Test
    void accountant_untrackedRegularStatementIsNotReported() {
        finalizeWithOneItem(statement("AWAITING_FINALIZATION"));
        accountantNotified(false);
    }

    @Test
    void accountant_untrackedFinalPeriodStatementIsReportedWhenEverythingIsFinalized() {
        finalizeWithOneItem(regular("AWAITING_FINALIZATION", YearMonth.of(2026, 10), true, null));
        when(store.list(any(), eq(20L), any()))
                .thenReturn(List.of(regular("FINALIZED", YearMonth.of(2026, 10), true, 900L)));
        // lần chốt đầu tiên không thấy bảng đã chốt; chạy lại với dữ liệu danh sách
        org.mockito.Mockito.clearInvocations(notifications);
        locked(regular("AWAITING_FINALIZATION", YearMonth.of(2026, 10), true, null));
        when(store.regularFinalizedSince(eq(20L), any()))
                .thenReturn(List.of(regular("FINALIZED", YearMonth.of(2026, 10), true, 900L)));
        service.finalizeStatement(7L, "\"4\"");
        accountantNotified(true);
    }

    @Test
    void accountant_trackedStateWithAnUnfinishedEarlierStatementIsNotReported() {
        locked(regular("AWAITING_FINALIZATION", YearMonth.of(2026, 10), false, null));
        when(items.lockItems(7L)).thenReturn(List.of(item(1, "APPROVED", 700L, Set.of(), null)));
        when(coverage.expected(any())).thenReturn(Set.of());
        when(states.get(any(), eq(20L)))
                .thenReturn(Optional.of(new BillingResidentState(null, 7L, LocalDate.of(2026, 12, 6), null, 1, null)));
        when(store.list(any(), eq(20L), any()))
                .thenReturn(List.of(
                        regular("FINALIZED", YearMonth.of(2026, 10), false, 900L),
                        regular("OPEN", YearMonth.of(2026, 11), false, null)));
        service.finalizeStatement(7L, "\"4\"");
        accountantNotified(false);
    }

    @Test
    void accountant_laterMonthsAndSupplementaryStatementsDoNotHoldBackTheReport() {
        locked(regular("AWAITING_FINALIZATION", YearMonth.of(2026, 10), false, null));
        when(items.lockItems(7L)).thenReturn(List.of(item(1, "APPROVED", 700L, Set.of(), null)));
        when(coverage.expected(any())).thenReturn(Set.of());
        when(states.get(any(), eq(20L)))
                .thenReturn(Optional.of(new BillingResidentState(null, 7L, LocalDate.of(2026, 10, 20), null, 1, null)));
        CostStatementRecord supplementary = new CostStatementRecord(
                9, 100, 20, YearMonth.of(2026, 10), "SUPPLEMENTARY", false, null, "OPEN", null, 1);
        when(store.list(any(), eq(20L), any()))
                .thenReturn(List.of(
                        regular("FINALIZED", YearMonth.of(2026, 10), false, 900L),
                        regular("OPEN", YearMonth.of(2026, 11), false, null),
                        supplementary));
        when(store.regularFinalizedSince(eq(20L), any()))
                .thenReturn(List.of(
                        regular("FINALIZED", YearMonth.of(2026, 10), false, 900L),
                        regular("FINALIZED", YearMonth.of(2026, 11), false, 5000L)));
        service.finalizeStatement(7L, "\"4\"");
        ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
        verify(notifications)
                .staff(
                        eq("COST_FINAL_STATEMENT_FOR_ACCOUNTANT"),
                        anyString(),
                        anyLong(),
                        anyLong(),
                        eq("M11:FINAL_FOR_ACCOUNTANT:7"),
                        content.capture(),
                        any(),
                        any(),
                        any());
        assertThat(content.getValue())
                .contains("bảng 10/2026: 900 đ")
                .doesNotContain("11/2026")
                .contains("tổng 900 đ");
    }

    @Test
    void accountant_stateWithoutAStopDateFallsBackToTheStatementsOwnPeriod() {
        locked(regular("AWAITING_FINALIZATION", YearMonth.of(2026, 10), true, null));
        when(items.lockItems(7L)).thenReturn(List.of(item(1, "APPROVED", 700L, Set.of(), null)));
        when(coverage.expected(any())).thenReturn(Set.of());
        when(states.get(any(), eq(20L))).thenReturn(Optional.of(new BillingResidentState(null)));
        when(store.list(any(), eq(20L), any()))
                .thenReturn(List.of(regular("FINALIZED", YearMonth.of(2026, 10), true, 900L)));
        when(store.regularFinalizedSince(eq(20L), any()))
                .thenReturn(List.of(regular("FINALIZED", YearMonth.of(2026, 10), true, null)));
        service.finalizeStatement(7L, "\"4\"");
        ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
        verify(notifications)
                .staff(
                        eq("COST_FINAL_STATEMENT_FOR_ACCOUNTANT"),
                        anyString(),
                        anyLong(),
                        anyLong(),
                        eq("M11:FINAL_FOR_ACCOUNTANT:7"),
                        content.capture(),
                        any(),
                        any(),
                        any());
        assertThat(content.getValue()).contains("bảng kỳ cuối 10/2026: 0 đ").contains("tổng 0 đ");
    }

    private void trackedFinalization() {
        locked(regular("AWAITING_FINALIZATION", YearMonth.of(2026, 10), false, null));
        when(items.lockItems(7L)).thenReturn(List.of(item(1, "APPROVED", 700L, Set.of(), null)));
        when(coverage.expected(any())).thenReturn(Set.of());
        when(states.get(any(), eq(20L)))
                .thenReturn(Optional.of(new BillingResidentState(null, 7L, LocalDate.of(2026, 10, 20), null, 1, null)));
        when(store.list(any(), eq(20L), any()))
                .thenReturn(List.of(regular("FINALIZED", YearMonth.of(2026, 10), false, 900L)));
        when(store.regularFinalizedSince(eq(20L), any()))
                .thenReturn(List.of(regular("FINALIZED", YearMonth.of(2026, 10), false, 900L)));
    }

    private String accountantMessage() {
        service.finalizeStatement(7L, "\"4\"");
        ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
        verify(notifications)
                .staff(
                        eq("COST_FINAL_STATEMENT_FOR_ACCOUNTANT"),
                        anyString(),
                        anyLong(),
                        anyLong(),
                        anyString(),
                        content.capture(),
                        any(),
                        any(),
                        any());
        return content.getValue();
    }

    @Test
    void accountant_messageNamesTheResidentWhenTheProfileIsReadable() {
        trackedFinalization();
        when(residentApi.identity(20L)).thenReturn(new IdentityView(20, "NCT-1", "Nguyễn Văn A", Optional.empty()));
        assertThat(accountantMessage()).startsWith("Chi phí tới ngày kết thúc của Nguyễn Văn A đã chốt hết");
    }

    @Test
    void accountant_messageUsesTheIdWhenTheResidentModuleIsMissing() {
        trackedFinalization();
        when(residents.getIfAvailable()).thenReturn(null);
        assertThat(accountantMessage()).contains("người cao tuổi mã 20");
    }

    @Test
    void accountant_messageUsesTheIdWhenTheProfileCannotBeRead() {
        trackedFinalization();
        when(residentApi.identity(20L)).thenThrow(new IllegalStateException("không đọc được"));
        assertThat(accountantMessage()).contains("người cao tuổi mã 20");
    }

    // --- định dạng ---------------------------------------------------------------------------------------------

    private static CostStatementRecord kind(String type, boolean finalPeriod) {
        return new CostStatementRecord(7, 100, 20, YearMonth.of(2026, 3), type, finalPeriod, null, "OPEN", null, 1);
    }

    @Test
    void finalizedMessage_regularStatementSaysMonth() {
        assertThat(CostStatementService.finalizedMessage(kind("REGULAR", false), 1234567))
                .isEqualTo("Bảng chi phí tháng 03/2026 đã chốt: tổng 1.234.567 đ, đã trừ vào số dư.");
    }

    @Test
    void finalizedMessage_finalPeriodStatementSaysFinalMonth() {
        assertThat(CostStatementService.finalizedMessage(kind("REGULAR", true), 1000))
                .startsWith("Bảng chi phí kỳ cuối tháng 03/2026");
    }

    @Test
    void finalizedMessage_supplementaryStatementSaysSupplementary() {
        assertThat(CostStatementService.finalizedMessage(kind("SUPPLEMENTARY", false), 1000))
                .startsWith("Bảng chi phí bổ sung tháng 03/2026");
    }

    @Test
    void finalizedMessage_finalPeriodWinsOverSupplementary() {
        assertThat(CostStatementService.finalizedMessage(kind("SUPPLEMENTARY", true), 1000))
                .startsWith("Bảng chi phí kỳ cuối tháng");
    }

    @Test
    void finalizedMessage_negativeTotalIsAddedBackToTheBalance() {
        assertThat(CostStatementService.finalizedMessage(kind("REGULAR", false), -2500))
                .isEqualTo("Bảng chi phí tháng 03/2026 đã chốt: tổng -2.500 đ, đã cộng lại vào số dư.");
    }

    @Test
    void finalizedMessage_zeroAndSmallTotalsHaveNoSeparator() {
        assertThat(CostStatementService.finalizedMessage(kind("REGULAR", false), 0))
                .contains("tổng 0 đ, đã trừ");
        assertThat(CostStatementService.finalizedMessage(kind("REGULAR", false), 999))
                .contains("tổng 999 đ");
        assertThat(CostStatementService.finalizedMessage(kind("REGULAR", false), 1000))
                .contains("tổng 1.000 đ");
        assertThat(CostStatementService.finalizedMessage(kind("REGULAR", false), 1000000))
                .contains("tổng 1.000.000 đ");
    }
}
