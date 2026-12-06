package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import com.eldercare.backend.billing.api.dto.CostType;
import com.eldercare.backend.billing.internal.item.domain.CostItemRecord;
import com.eldercare.backend.billing.internal.item.persistence.CostItemStore;
import com.eldercare.backend.billing.internal.period.domain.CostPeriodRecord;
import com.eldercare.backend.billing.internal.period.domain.CostStatementRecord;
import com.eldercare.backend.billing.internal.period.persistence.CostPeriodStore;
import com.eldercare.backend.billing.internal.period.persistence.CostStatementStore;
import com.eldercare.backend.billing.internal.period.service.CostBillingCoverage;
import com.eldercare.backend.billing.internal.period.service.CostDailyTask;
import com.eldercare.backend.billing.internal.period.service.CostLock;
import com.eldercare.backend.billing.internal.period.service.CostNotifications;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.ReminderMarkers;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** FR-044, FR-045 (010): nhánh của việc hằng ngày: mở kỳ, gỡ dấu tạo trước, chốt kỳ, nhắc thiếu bảng và tới hạn chốt. */
class CostDailyTaskBranchTest {
    private static final Instant SLOT = Instant.parse("2026-12-06T00:00:00Z");
    private static final YearMonth OCTOBER = YearMonth.of(2026, 10);

    private final CostPeriodStore store = mock(CostPeriodStore.class);
    private final CostBillingCoverage coverage = mock(CostBillingCoverage.class);
    private final ParameterApi parameters = mock(ParameterApi.class);
    private final ReminderMarkers markers = mock(ReminderMarkers.class);
    private final CostNotifications notifications = mock(CostNotifications.class);
    private final CostStatementStore statements = mock(CostStatementStore.class);
    private final CostItemStore items = mock(CostItemStore.class);
    private final AuditLogApi audit = mock(AuditLogApi.class);
    private CostDailyTask task;

    @BeforeEach
    void setUp() {
        task = new CostDailyTask(
                store, coverage, parameters, markers, notifications, statements, items, mock(CostLock.class), audit);
        when(markers.mark(anyString(), anyString(), anyLong(), anyString(), any()))
                .thenReturn(true);
    }

    private static CostItemRecord item(long id, String status, String... flags) {
        return new CostItemRecord(
                id, 20, 30, 40, CostType.SERVICE, "EVENT_BASED", status, 100L, Set.of(flags), null, 6L, null);
    }

    private void dueConfig(String json) {
        var value = mock(ParameterValue.class);
        when(value.raw()).thenReturn(JsonMapper.builder().build().readTree(json));
        when(parameters.read(ParameterCode.CFG_M11_01)).thenReturn(value);
    }

    private static CostStatementRecord statement(long id, String status) {
        return new CostStatementRecord(id, 10, 123, OCTOBER, "STATEMENT", false, null, status, 0L, 1);
    }

    // ---- kỳ và khoản tạo trước ---------------------------------------------------------------------------------

    @Test
    void run_anExistingPeriodWritesNoOpeningAudit() {
        when(store.ensurePeriod(any(), any())).thenReturn(false);

        assertThat(task.run(SLOT)).isZero();

        verify(audit, never()).write(any());
    }

    @Test
    void run_onlyAnOpenAdvanceItemHasItsFlagReleased() {
        when(store.advanceItems(LocalDate.of(2026, 12, 6)))
                .thenReturn(List.of(item(1, "DRAFT"), item(2, "DRAFT"), item(3, "DRAFT"), item(4, "DRAFT")));
        when(items.lockedItem(1)).thenReturn(item(1, "FINALIZED", "CREATED_IN_ADVANCE"));
        when(items.lockedItem(2)).thenReturn(item(2, "CANCELLED", "CREATED_IN_ADVANCE"));
        when(items.lockedItem(3)).thenReturn(item(3, "DRAFT", "OTHER"));
        when(items.lockedItem(4)).thenReturn(item(4, "DRAFT", "CREATED_IN_ADVANCE", "OTHER"));

        assertThat(task.run(SLOT)).isEqualTo(1);

        verify(store).releaseAdvanceFlag(4);
        verify(store, never()).releaseAdvanceFlag(1);
        verify(store, never()).releaseAdvanceFlag(2);
        verify(store, never()).releaseAdvanceFlag(3);
        verify(statements).touch(20, false);
    }

    // ---- đóng kỳ --------------------------------------------------------------------------------------------------

    @Test
    void run_aFinalizedPeriodOrOneStillRunningIsLeftAlone() {
        when(store.periods())
                .thenReturn(List.of(
                        new CostPeriodRecord(10, OCTOBER, "FINALIZED", LocalDate.of(2026, 11, 30)),
                        new CostPeriodRecord(11, YearMonth.of(2026, 12), "OPEN", null)));

        assertThat(task.run(SLOT)).isZero();

        verify(store, never()).closePeriod(anyLong(), any(), any());
    }

    @Test
    void run_theLastDayRuleClosesTheOpenPeriodAtTheEndOfTheConfiguredMonth() {
        when(store.periods()).thenReturn(List.of(new CostPeriodRecord(10, OCTOBER, "OPEN", null)));
        dueConfig("{\"monthsAfterPeriodEnd\":1,\"dayOfMonth\":\"LAST\"}");
        when(store.closePeriod(10, LocalDate.of(2026, 11, 30), SLOT)).thenReturn(true);

        assertThat(task.run(SLOT)).isEqualTo(1);

        verify(audit).write(any());
    }

    @Test
    void run_aDayNumberBeyondTheMonthLengthIsCutToTheLastDay() {
        when(store.periods()).thenReturn(List.of(new CostPeriodRecord(10, OCTOBER, "OPEN", null)));
        dueConfig("{\"monthsAfterPeriodEnd\":1,\"dayOfMonth\":31}");
        when(store.closePeriod(10, LocalDate.of(2026, 11, 30), SLOT)).thenReturn(true);

        task.run(SLOT);

        verify(store).closePeriod(10, LocalDate.of(2026, 11, 30), SLOT);
    }

    @Test
    void run_aDayNumberInsideTheMonthIsKept() {
        when(store.periods()).thenReturn(List.of(new CostPeriodRecord(10, OCTOBER, "OPEN", null)));
        dueConfig("{\"monthsAfterPeriodEnd\":1,\"dayOfMonth\":5}");
        when(store.closePeriod(10, LocalDate.of(2026, 11, 5), SLOT)).thenReturn(true);

        assertThat(task.run(SLOT)).isEqualTo(1);
    }

    @Test
    void run_aPeriodThatIsAlreadyClosedByAnotherRunIsNotCountedTwice() {
        when(store.periods()).thenReturn(List.of(new CostPeriodRecord(10, OCTOBER, "OPEN", null)));
        dueConfig("{\"monthsAfterPeriodEnd\":1,\"dayOfMonth\":\"LAST\"}");
        when(store.closePeriod(anyLong(), any(), any())).thenReturn(false);

        assertThat(task.run(SLOT)).isZero();

        verify(audit, never()).write(any());
    }

    // ---- nhắc thiếu bảng ---------------------------------------------------------------------------------------

    private void awaiting(LocalDate due) {
        when(store.periods()).thenReturn(List.of(new CostPeriodRecord(10, OCTOBER, "AWAITING_FINALIZATION", due)));
    }

    @Test
    void run_aResidentWithoutARegularStatementIsRemindedOncePerDay() {
        awaiting(LocalDate.of(2026, 12, 31));
        when(coverage.expected(OCTOBER)).thenReturn(Set.of(7L));
        when(store.hasRegularStatement(10, 7)).thenReturn(false);

        assertThat(task.run(SLOT)).isEqualTo(1);

        verify(notifications)
                .staff(
                        eq("COST_STATEMENT_MISSING"),
                        anyString(),
                        eq(10L),
                        eq(7L),
                        anyString(),
                        anyString(),
                        eq(Role.OFFICE_STAFF),
                        eq(SLOT),
                        any());
    }

    @Test
    void run_noReminderWhenTheStatementExistsOrTheMarkerIsAlreadySet() {
        awaiting(LocalDate.of(2026, 12, 31));
        when(coverage.expected(OCTOBER)).thenReturn(Set.of(7L, 8L));
        when(store.hasRegularStatement(10, 7)).thenReturn(true);
        when(store.hasRegularStatement(10, 8)).thenReturn(false);
        when(markers.mark(anyString(), anyString(), anyLong(), anyString(), any()))
                .thenReturn(false);

        assertThat(task.run(SLOT)).isZero();

        verify(notifications, never())
                .staff(anyString(), anyString(), anyLong(), anyLong(), anyString(), anyString(), any(), any(), any());
    }

    // ---- tới hạn chốt ------------------------------------------------------------------------------------------

    @Test
    void run_beforeTheDueDateNoStatementIsListed() {
        awaiting(LocalDate.of(2026, 12, 31));
        when(coverage.expected(OCTOBER)).thenReturn(Set.of());

        task.run(SLOT);

        verify(statements, never()).list(anyLong(), any(), any());
    }

    @Test
    void run_aPeriodWithoutADueDateListsNoStatement() {
        awaiting(null);
        when(coverage.expected(OCTOBER)).thenReturn(Set.of());

        task.run(SLOT);

        verify(statements, never()).list(anyLong(), any(), any());
    }

    @Test
    void run_onTheDueDateOnlyUnfinalizedStatementsAreRemindedByTheirStage() {
        awaiting(LocalDate.of(2026, 12, 6));
        when(coverage.expected(OCTOBER)).thenReturn(Set.of());
        when(statements.list(10L, null, null))
                .thenReturn(List.of(statement(5, "FINALIZED"), statement(6, "OPEN"), statement(7, "CHECKED")));
        when(items.ofStatement(6)).thenReturn(List.of(item(1, "DRAFT", "OTHER")));

        assertThat(task.run(SLOT)).isEqualTo(2);

        verify(notifications)
                .staff(
                        eq("COST_FINALIZATION_DUE"),
                        eq(6L),
                        eq(123L),
                        anyString(),
                        anyString(),
                        eq(Role.OFFICE_STAFF),
                        eq(SLOT),
                        any());
        verify(notifications)
                .staff(
                        eq("COST_FINALIZATION_DUE"),
                        eq(7L),
                        eq(123L),
                        anyString(),
                        anyString(),
                        eq(Role.NURSING_HOME_MANAGER),
                        eq(SLOT),
                        any());
        verify(notifications, never())
                .staff(eq("COST_FINALIZATION_DUE"), eq(5L), anyLong(), anyString(), anyString(), any(), any(), any());
    }

    @Test
    void run_aMarkerAlreadySetSuppressesTheDueReminder() {
        awaiting(LocalDate.of(2026, 12, 6));
        when(coverage.expected(OCTOBER)).thenReturn(Set.of());
        when(statements.list(10L, null, null)).thenReturn(List.of(statement(6, "OPEN")));
        when(items.ofStatement(6)).thenReturn(List.of());
        when(markers.mark(anyString(), anyString(), anyLong(), anyString(), any()))
                .thenReturn(false);

        assertThat(task.run(SLOT)).isZero();
    }
}
