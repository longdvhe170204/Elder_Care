package com.eldercare.backend.billing;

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

import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.shared.api.RecordEventApi;
import com.eldercare.backend.administration.shared.api.StatusHistoryApi;
import com.eldercare.backend.administration.shared.api.dto.EntityRef;
import com.eldercare.backend.administration.shared.api.dto.NewRecordEvent;
import com.eldercare.backend.administration.shared.api.dto.RecordEvent;
import com.eldercare.backend.billing.api.dto.CostType;
import com.eldercare.backend.billing.internal.adjustment.domain.PostFinalizationChange;
import com.eldercare.backend.billing.internal.item.domain.CostItemRecord;
import com.eldercare.backend.billing.internal.item.domain.CostRecalculation;
import com.eldercare.backend.billing.internal.item.domain.StoredCostCalculation;
import com.eldercare.backend.billing.internal.item.persistence.CostItemStore;
import com.eldercare.backend.billing.internal.item.persistence.CostRecalculationStore;
import com.eldercare.backend.billing.internal.item.service.CostRecalculationService;
import com.eldercare.backend.billing.internal.period.persistence.CostStatementStore;
import com.eldercare.backend.billing.internal.period.service.CostLock;
import com.eldercare.backend.billing.internal.period.service.CostNotifications;
import com.eldercare.backend.billing.internal.pricing.domain.CalculatedCost;
import com.eldercare.backend.billing.internal.pricing.service.CostPricingService;
import com.eldercare.backend.billing.internal.pricing.service.SourceCostPricing;
import com.eldercare.backend.billing.internal.source.domain.CostSourceCandidate;
import com.eldercare.backend.billing.internal.source.service.CostSourceLookup;
import com.eldercare.backend.common.time.BusinessTime;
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
import org.springframework.context.ApplicationEventPublisher;
import tools.jackson.databind.json.JsonMapper;

/** BR-M11-05: nhánh tính lại khoản khi nguồn đổi, khi có đơn giá mới, khi nguồn lịch đổi. */
class CostRecalculationBranchTest {
    private static final LocalDate DAY = LocalDate.of(2026, 11, 1);
    private static final Instant NOW = Instant.parse("2026-12-06T03:00:00Z");

    private final CostRecalculationStore store = mock(CostRecalculationStore.class);
    private final CostItemStore items = mock(CostItemStore.class);
    private final CostStatementStore statements = mock(CostStatementStore.class);
    private final CostLock locks = mock(CostLock.class);
    private final CostPricingService pricing = mock(CostPricingService.class);
    private final SourceCostPricing sourcePricing = mock(SourceCostPricing.class);
    private final CostSourceLookup lookup = mock(CostSourceLookup.class);
    private final StatusHistoryApi history = mock(StatusHistoryApi.class);
    private final RecordEventApi changes = mock(RecordEventApi.class);
    private final CostNotifications notifications = mock(CostNotifications.class);
    private final BusinessTime time = mock(BusinessTime.class);
    private CostRecalculationService service;

    @BeforeEach
    void setUp() {
        when(time.now()).thenReturn(NOW);
        when(time.today()).thenReturn(LocalDate.of(2026, 12, 6));
        service = new CostRecalculationService(
                store,
                items,
                statements,
                locks,
                pricing,
                sourcePricing,
                lookup,
                history,
                changes,
                notifications,
                mock(AuditLogApi.class),
                time,
                mock(ApplicationEventPublisher.class),
                JsonMapper.builder().build());
    }

    private StoredCostCalculation row(String status, String sourceType, Long serviceId, BigDecimal amount) {
        var row = new StoredCostCalculation(
                1,
                42,
                2,
                3,
                status,
                sourceType,
                "8",
                "UNIT",
                serviceId,
                DAY,
                NOW,
                new CostRecalculation.Calculation(new BigDecimal("2"), new BigDecimal("100"), null, amount),
                Map.of("quantity", 2));
        when(store.lock(1)).thenReturn(row);
        return row;
    }

    private void affected(StoredCostCalculation... rows) {
        when(store.affected(any(), any(), any(), any(), anyBoolean())).thenReturn(List.of(rows));
    }

    private void flags(String... flags) {
        when(items.item(1))
                .thenReturn(new CostItemRecord(
                        1, 2, 42, 3, CostType.CONSUMABLE, "EVENT_BASED", "DRAFT", 200L, Set.of(flags), null, 6L, null));
    }

    private static CostSourceCandidate candidate(String blockedCode, String blockedReason) {
        return new CostSourceCandidate(
                42,
                "RESIDENCY_DAY",
                "8",
                "UNIT",
                DAY,
                NOW,
                9L,
                CostType.SERVICE,
                "DAY",
                "Tiền giường",
                BigDecimal.ONE,
                null,
                Set.of(),
                null,
                blockedCode,
                blockedReason,
                Map.of("k", "v"));
    }

    private CalculatedCost recalculated() {
        var cost = ArgumentCaptor.forClass(CalculatedCost.class);
        verify(store).recalculate(eq(1L), cost.capture());
        return cost.getValue();
    }

    // ---- refresh / calendar ---------------------------------------------------------------------------------------

    @Test
    void calendar_monthlyResidencyItemsAreSearchedFromTheFirstOfTheMonth() {
        affected();

        service.calendar(42L, LocalDate.of(2026, 11, 15), LocalDate.of(2026, 11, 20), "RESIDENCY_DAY", "CAUSE");

        verify(store).affected(42L, null, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 20), false);
    }

    @Test
    void calendar_otherSourceTypesKeepTheGivenStartDate() {
        affected();

        service.calendar(42L, LocalDate.of(2026, 11, 15), LocalDate.of(2026, 11, 20), "DAY_CARE_SESSION", "CAUSE");
        service.calendar(42L, null, null, "RESIDENCY_DAY", "CAUSE");

        verify(store).affected(42L, null, LocalDate.of(2026, 11, 15), LocalDate.of(2026, 11, 20), false);
        verify(store).affected(42L, null, null, null, false);
    }

    @Test
    void calendar_itemsOfAnotherSourceTypeAreLeftAlone() {
        affected(row("DRAFT", "CARE_TASK_RESULT", 9L, null));

        service.calendar(42L, DAY, DAY, "RESIDENCY_DAY", "CAUSE");

        verify(store, never()).lock(anyLong());
    }

    @Test
    void refresh_priceVersionAlsoReachesItemsWhoseServiceWasNeverResolved() {
        var unresolved = row("DRAFT", "CARE_TASK_RESULT", null, null);
        var resolved = new StoredCostCalculation(
                5,
                42,
                2,
                3,
                "DRAFT",
                "CARE_TASK_RESULT",
                "9",
                "UNIT",
                9L,
                DAY,
                NOW,
                unresolved.calculation(),
                Map.of());
        when(store.affected(42L, 9L, DAY, DAY, true)).thenReturn(List.of());
        when(store.affected(42L, null, DAY, DAY, true)).thenReturn(List.of(unresolved, resolved));
        flags();
        when(lookup.serviceForUnresolved("CARE_TASK_RESULT")).thenReturn(Optional.of(9L));
        when(pricing.event(42, 9, DAY, new BigDecimal("2")))
                .thenReturn(
                        new CostPricingService.PriceQuote(new BigDecimal("50"), new BigDecimal("100"), false, null));

        service.refresh(42L, 9L, DAY, DAY, true, "PRICE_VERSION_CREATED");

        assertThat(recalculated().amount()).isEqualByComparingTo("100");
        verify(store, never()).lock(5);
    }

    @Test
    void refresh_cancelledOrAlreadyPricedOrFinalizedItemsAreSkippedWhenOnlyMissingOnes() {
        var cancelled = row("CANCELLED", "CARE_TASK_RESULT", 9L, null);
        affected(cancelled);
        service.refresh(42L, 9L, DAY, DAY, true, "C");

        var finalized = row("FINALIZED", "CARE_TASK_RESULT", 9L, null);
        affected(finalized);
        service.refresh(42L, 9L, DAY, DAY, true, "C");

        var priced = row("DRAFT", "CARE_TASK_RESULT", 9L, new BigDecimal("200"));
        affected(priced);
        service.refresh(42L, 9L, DAY, DAY, true, "C");

        verify(store, never()).recalculate(anyLong(), any());
        verify(store, never()).cancel(anyLong(), anyString(), any());
    }

    @Test
    void refresh_aCancelledItemIsAlsoSkippedWhenEverythingIsRefreshed() {
        affected(row("CANCELLED", "CARE_TASK_RESULT", 9L, null));

        service.refresh(42L, null, DAY, DAY, false, "C");

        verify(store, never()).recalculate(anyLong(), any());
    }

    // ---- calendar sources -----------------------------------------------------------------------------------------

    @Test
    void calendar_aSourceThatNoLongerReturnsTheBilledUnitNeedsReconciliation() {
        affected(row("DRAFT", "RESIDENCY_DAY", null, null));
        when(lookup.find(42, "RESIDENCY_DAY", DAY, DAY)).thenReturn(List.of());

        assertThatThrownBy(() -> service.calendar(42L, DAY, DAY, "RESIDENCY_DAY", "C"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void calendar_aSourceOfAnotherUnitIsNotTheBilledOne() {
        affected(row("DRAFT", "RESIDENCY_DAY", null, null));
        var otherId = new CostSourceCandidate(
                42,
                "RESIDENCY_DAY",
                "99",
                "UNIT",
                DAY,
                NOW,
                9L,
                CostType.SERVICE,
                "DAY",
                "x",
                BigDecimal.ONE,
                null,
                Set.of(),
                null,
                null,
                null,
                Map.of());
        var otherUnit = new CostSourceCandidate(
                42,
                "RESIDENCY_DAY",
                "8",
                "OTHER",
                DAY,
                NOW,
                9L,
                CostType.SERVICE,
                "DAY",
                "x",
                BigDecimal.ONE,
                null,
                Set.of(),
                null,
                null,
                null,
                Map.of());
        when(lookup.find(42, "RESIDENCY_DAY", DAY, DAY)).thenReturn(List.of(otherId, otherUnit));

        assertThatThrownBy(() -> service.calendar(42L, DAY, DAY, "RESIDENCY_DAY", "C"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void calendar_aBlockedSourceThatIsNotACancellationStopsWithItsReason() {
        affected(row("DRAFT", "DAY_CARE_SESSION", null, null));
        when(lookup.find(42, "DAY_CARE_SESSION", DAY, DAY))
                .thenReturn(List.of(new CostSourceCandidate(
                        42,
                        "DAY_CARE_SESSION",
                        "8",
                        "UNIT",
                        DAY,
                        NOW,
                        9L,
                        CostType.SERVICE,
                        "DAY",
                        "x",
                        BigDecimal.ONE,
                        null,
                        Set.of(),
                        null,
                        "MISSING_CONTRACT",
                        "Thiếu hợp đồng",
                        Map.of())));

        assertThatThrownBy(() -> service.calendar(42L, DAY, DAY, "DAY_CARE_SESSION", "C"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Thiếu hợp đồng");
    }

    @Test
    void calendar_aSourceThatIsNoLongerBillableCancelsTheItemWithTheCauseText() {
        for (var entry : Map.of(
                        "END_DATE_CHANGED", "Đổi ngày kết thúc dự kiến",
                        "RECORD_DEATH", "Ngày sau ngày qua đời",
                        "ADMISSION_CANCELLED", "Hủy tiếp nhận",
                        "OTHER_CAUSE", "OTHER_CAUSE")
                .entrySet()) {
            for (var blocked : List.of("NOT_A_BILLABLE_EVENT", "OUTSIDE_BILLING_PERIOD")) {
                org.mockito.Mockito.clearInvocations(store);
                affected(row("DRAFT", "RESIDENCY_DAY", null, null));
                when(lookup.find(42, "RESIDENCY_DAY", DAY, DAY)).thenReturn(List.of(candidate(blocked, "x")));

                service.calendar(42L, DAY, DAY, "RESIDENCY_DAY", entry.getKey());

                verify(store).cancel(1L, entry.getValue(), NOW);
            }
        }
    }

    @Test
    void calendar_aBillableSourceIsPricedAgainAndItsFlagsAreRefreshed() {
        affected(row("DRAFT", "RESIDENCY_DAY", null, null));
        when(lookup.find(42, "RESIDENCY_DAY", DAY, DAY)).thenReturn(List.of(candidate(null, null)));
        when(sourcePricing.calculate(any()))
                .thenReturn(new CalculatedCost(
                        BigDecimal.ONE,
                        new BigDecimal("300"),
                        null,
                        new BigDecimal("300"),
                        null,
                        Map.of("k", "v"),
                        Set.of("NEW_FLAG")));
        flags("MISSING_UNIT_PRICE", "INCLUDED_IN_PACKAGE", "NOT_YET_MOVED_IN", "CREATED_IN_ADVANCE", "KEEP");

        service.calendar(42L, DAY, DAY, "RESIDENCY_DAY", "C");

        assertThat(recalculated().flags()).containsExactlyInAnyOrder("NEW_FLAG", "KEEP");
    }

    @Test
    void calendar_aFutureDayKeepsTheCreatedInAdvanceFlag() {
        when(time.today()).thenReturn(DAY);
        affected(row("DRAFT", "RESIDENCY_DAY", null, null));
        when(lookup.find(42, "RESIDENCY_DAY", DAY, DAY)).thenReturn(List.of(candidate(null, null)));
        when(sourcePricing.calculate(any()))
                .thenReturn(new CalculatedCost(BigDecimal.ONE, null, null, null, null, Map.of(), Set.of()));
        flags("CREATED_IN_ADVANCE");

        service.calendar(42L, DAY, DAY, "RESIDENCY_DAY", "C");

        assertThat(recalculated().flags()).containsExactly("CREATED_IN_ADVANCE");
    }

    // ---- event sources --------------------------------------------------------------------------------------------

    @Test
    void sourceChanged_anItemWithoutAServiceTakesTheServiceOfItsSourceType() {
        var row = row("DRAFT", "CARE_TASK_RESULT", null, new BigDecimal("200"));
        when(store.source("CARE_TASK_RESULT", "8", "UNIT")).thenReturn(List.of(row));
        flags("MISSING_UNIT_PRICE");
        when(lookup.serviceForUnresolved("CARE_TASK_RESULT")).thenReturn(Optional.of(9L));
        when(pricing.event(42, 9, DAY, new BigDecimal("3")))
                .thenReturn(
                        new CostPricingService.PriceQuote(new BigDecimal("50"), new BigDecimal("150"), false, null));

        service.sourceChanged("CARE_TASK_RESULT", "8", "UNIT", new BigDecimal("3"), false, "C", "k1");

        assertThat(recalculated().flags()).isEmpty();
    }

    @Test
    void sourceChanged_noServiceAnywhereLeavesTheItemUnpricedAndFlagged() {
        var row = row("DRAFT", "CARE_TASK_RESULT", null, new BigDecimal("200"));
        when(store.source("CARE_TASK_RESULT", "8", "UNIT")).thenReturn(List.of(row));
        flags();
        when(lookup.serviceForUnresolved("CARE_TASK_RESULT")).thenReturn(Optional.empty());

        service.sourceChanged("CARE_TASK_RESULT", "8", "UNIT", null, false, "C", "k1");

        var cost = recalculated();
        assertThat(cost.unitPrice()).isNull();
        assertThat(cost.flags()).containsExactly("MISSING_UNIT_PRICE");
    }

    @Test
    void sourceChanged_aPackageItemIsFlaggedAndNotMissingAPrice() {
        var row = row("DRAFT", "CARE_TASK_RESULT", 9L, new BigDecimal("200"));
        when(store.source("CARE_TASK_RESULT", "8", "UNIT")).thenReturn(List.of(row));
        flags("MISSING_UNIT_PRICE");
        when(pricing.event(42, 9, DAY, null))
                .thenReturn(new CostPricingService.PriceQuote(null, BigDecimal.ZERO, true, null));

        service.sourceChanged("CARE_TASK_RESULT", "8", "UNIT", null, false, "C", "k1");

        assertThat(recalculated().flags()).containsExactly("INCLUDED_IN_PACKAGE");
    }

    @Test
    void sourceChanged_aCancelledItemIsNeverTouched() {
        var row = row("CANCELLED", "CARE_TASK_RESULT", 9L, null);
        when(store.source("CARE_TASK_RESULT", "8", "UNIT")).thenReturn(List.of(row));

        service.sourceChanged("CARE_TASK_RESULT", "8", "UNIT", null, false, "C", "k1");

        verify(store, never()).recalculate(anyLong(), any());
        verify(store, never()).cancel(anyLong(), anyString(), any());
    }

    @Test
    void sourceChanged_withoutAnyRealChangeNothingIsWritten() {
        var row = row("DRAFT", "CARE_TASK_RESULT", 9L, new BigDecimal("200"));
        when(store.source("CARE_TASK_RESULT", "8", "UNIT")).thenReturn(List.of(row));
        flags();
        when(pricing.event(42, 9, DAY, new BigDecimal("2")))
                .thenReturn(
                        new CostPricingService.PriceQuote(new BigDecimal("100"), new BigDecimal("200"), false, null));

        service.refresh(42L, 9L, DAY, DAY, false, "C");

        verify(store, never()).recalculate(anyLong(), any());
    }

    @Test
    void sourceChanged_aCheckedItemIsReopenedAndStaffAreNotified() {
        var row = row("APPROVED", "CARE_TASK_RESULT", 9L, new BigDecimal("200"));
        when(store.source("CARE_TASK_RESULT", "8", "UNIT")).thenReturn(List.of(row));
        flags();
        when(pricing.event(42, 9, DAY, new BigDecimal("5")))
                .thenReturn(
                        new CostPricingService.PriceQuote(new BigDecimal("100"), new BigDecimal("500"), false, null));

        service.sourceChanged("CARE_TASK_RESULT", "8", "UNIT", new BigDecimal("5"), false, "C", "k1");

        verify(notifications)
                .staff(eq("COST_RECALCULATED"), anyLong(), anyLong(), anyString(), anyString(), any(), any(), any());
    }

    // ---- finalized items ------------------------------------------------------------------------------------------

    private RecordEvent<PostFinalizationChange> earlierChange() {
        return new RecordEvent<>(
                10,
                new EntityRef("M11.COST_ITEM", 1),
                new PostFinalizationChange("c", Map.of("a", 1), Map.of("b", 2), "k", NOW),
                null,
                null,
                true,
                NOW,
                null,
                NOW,
                null);
    }

    @Test
    void finalized_aChangeAlreadyRecordedForTheSameEventKeyIsNotRecordedTwice() {
        var row = row("FINALIZED", "CARE_TASK_RESULT", 9L, new BigDecimal("200"));
        when(store.source("CARE_TASK_RESULT", "8", "UNIT")).thenReturn(List.of(row));
        when(changes.findByUniqueKey(PostFinalizationChange.KIND, "M11.CHANGE:1:k1"))
                .thenReturn(Optional.of(earlierChange()));

        service.sourceChanged("CARE_TASK_RESULT", "8", "UNIT", null, false, "C", "k1");

        verify(changes, never()).add(any(), any(), any());
    }

    @Test
    void finalized_aRefreshWithTheSameSourceFactsRecordsNothing() {
        var row = row("FINALIZED", "CARE_TASK_RESULT", 9L, new BigDecimal("200"));
        affected(row);

        service.refresh(42L, null, DAY, DAY, false, "C");

        verify(changes, never()).add(any(), any(), any());
    }

    @Test
    void finalized_theNextChangeStartsFromTheLastRecordedAfterValues() {
        var row = row("FINALIZED", "CARE_TASK_RESULT", 9L, new BigDecimal("200"));
        when(store.source("CARE_TASK_RESULT", "8", "UNIT")).thenReturn(List.of(row));
        when(changes.findByUniqueKey(eq(PostFinalizationChange.KIND), anyString()))
                .thenReturn(Optional.empty());
        when(changes.list(eq(PostFinalizationChange.KIND), any())).thenReturn(List.of(earlierChange()));
        when(changes.add(eq(PostFinalizationChange.KIND), any(), any())).thenReturn((RecordEvent) earlierChange());

        service.sourceChanged("CARE_TASK_RESULT", "8", "UNIT", null, false, "C", "k2");

        var added = ArgumentCaptor.forClass(NewRecordEvent.class);
        verify(changes).add(eq(PostFinalizationChange.KIND), any(), added.capture());
        assertThat(((PostFinalizationChange) added.getValue().content()).before())
                .isEqualTo(Map.of("b", 2));
    }

    @Test
    void finalized_aNullQuantityKeepsTheItemQuantityInTheRecordedFacts() {
        var row = row("FINALIZED", "CARE_TASK_RESULT", 9L, new BigDecimal("200"));
        when(store.source("CARE_TASK_RESULT", "8", "UNIT")).thenReturn(List.of(row));
        when(changes.findByUniqueKey(eq(PostFinalizationChange.KIND), anyString()))
                .thenReturn(Optional.empty());
        when(changes.add(eq(PostFinalizationChange.KIND), any(), any())).thenReturn((RecordEvent) earlierChange());

        service.sourceChanged("CARE_TASK_RESULT", "8", "UNIT", null, true, "C", "k3");

        var added = ArgumentCaptor.forClass(NewRecordEvent.class);
        verify(changes).add(eq(PostFinalizationChange.KIND), any(), added.capture());
        assertThat(((PostFinalizationChange) added.getValue().content()).after())
                .containsEntry("quantity", new BigDecimal("2"));
    }
}
