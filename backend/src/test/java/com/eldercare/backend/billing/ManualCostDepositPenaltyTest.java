package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.admission.api.ResidencyEndingReadApi;
import com.eldercare.backend.admission.api.UnitPriceApi;
import com.eldercare.backend.admission.api.dto.SettlementInfoView;
import com.eldercare.backend.billing.balance.internal.ledger.domain.LedgerState;
import com.eldercare.backend.billing.balance.internal.ledger.persistence.LedgerStore;
import com.eldercare.backend.billing.internal.governance.service.CostAccess;
import com.eldercare.backend.billing.internal.item.domain.ManualCost;
import com.eldercare.backend.billing.internal.item.persistence.ManualCostStore;
import com.eldercare.backend.billing.internal.item.service.CostDestination;
import com.eldercare.backend.billing.internal.item.service.ManualCostService;
import com.eldercare.backend.billing.internal.period.domain.CostStatementRecord;
import com.eldercare.backend.billing.internal.period.persistence.CostStatementStore;
import com.eldercare.backend.billing.internal.period.service.CostLock;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.file.FileApi;
import com.eldercare.backend.common.time.BusinessTime;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/** Q-463, FR-021b: khoản phạt vi phạm hợp đồng nhập theo phần trăm tiền cọc đang giữ. */
class ManualCostDepositPenaltyTest {
    private static final long RESIDENT = 42;
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 28);
    private static final Reason REASON = new Reason("Vi phạm điều 7 hợp đồng");

    private final CostDestination destination = mock(CostDestination.class);
    private final ManualCostStore store = mock(ManualCostStore.class);
    private final ResidencyEndingReadApi endings = mock(ResidencyEndingReadApi.class);
    private final LedgerStore ledgers = mock(LedgerStore.class);
    private ManualCostService service;

    @BeforeEach
    void setup() {
        var access = mock(CostAccess.class);
        when(access.require(any(), any(), any(), any(), anyLong(), any())).thenReturn(1L);
        var catalog = mock(UnitPriceApi.class);
        when(catalog.servicesNamed(any())).thenReturn(List.of());
        var time = mock(BusinessTime.class);
        when(time.today()).thenReturn(TODAY);
        when(time.now()).thenReturn(Instant.EPOCH);
        when(destination.finalizedFinalPeriod(RESIDENT)).thenReturn(Optional.empty());
        when(destination.regular(eq(RESIDENT), eq(YearMonth.from(TODAY)), anyLong()))
                .thenReturn(new CostStatementRecord(
                        10, 20, RESIDENT, YearMonth.from(TODAY), "REGULAR", true, TODAY, "OPEN", null, 0));
        when(endings.settlementInfo(RESIDENT)).thenReturn(Optional.of(mock(SettlementInfoView.class)));
        deposit(10_000_000);
        service = new ManualCostService(
                access,
                mock(CostLock.class),
                destination,
                mock(CostStatementStore.class),
                store,
                catalog,
                mock(FileApi.class),
                mock(AuditLogApi.class),
                time,
                mock(ApplicationEventPublisher.class),
                endings,
                ledgers);
    }

    private void deposit(long amount) {
        when(ledgers.find(RESIDENT))
                .thenReturn(Optional.of(new LedgerState(
                        RESIDENT, 1, "NCT", 0, amount, null, null, null, null, null, false, null, null, 0)));
    }

    private long create(BigDecimal quantity, Long unitPrice, String percent) {
        return service.create(
                RESIDENT,
                "Phạt vi phạm hợp đồng",
                TODAY,
                quantity,
                "lần",
                unitPrice,
                percent == null ? null : new BigDecimal(percent),
                REASON,
                null);
    }

    @Test
    void FR_021b_percentOfDepositHeld_becomesUnitPrice_withBasis() {
        create(BigDecimal.ONE, null, "30");

        var saved = ArgumentCaptor.forClass(ManualCost.class);
        verify(store).create(saved.capture(), anyLong(), any());
        assertThat(saved.getValue().unitPrice()).isEqualTo(3_000_000);
        assertThat(saved.getValue().amount()).isEqualByComparingTo("3000000");
        assertThat(saved.getValue().priceBasis())
                .containsEntry("depositPercent", new BigDecimal("30"))
                .containsEntry("depositBalance", 10_000_000L);
    }

    @Test
    void FR_021b_roundsToDong() {
        deposit(3_333_333);

        create(BigDecimal.ONE, null, "12.5");

        var saved = ArgumentCaptor.forClass(ManualCost.class);
        verify(store).create(saved.capture(), anyLong(), any());
        assertThat(saved.getValue().unitPrice()).isEqualTo(416_667);
    }

    @Test
    void FR_021b_invalidInput_rejected() {
        assertThatThrownBy(() -> create(BigDecimal.ONE, 100L, "30")).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> create(BigDecimal.ONE, null, "120")).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> create(BigDecimal.ONE, null, "0")).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> create(BigDecimal.ONE, null, "10.123")).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> create(new BigDecimal("2"), null, "30")).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> create(BigDecimal.ONE, null, null)).isInstanceOf(InvalidValueException.class);
        verify(store, never()).create(any(), anyLong(), any());
    }

    @Test
    void FR_021b_withoutEndingOrPostDeathList_rejected() {
        when(endings.settlementInfo(RESIDENT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> create(BigDecimal.ONE, null, "30"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("hồ sơ kết thúc");
        verify(store, never()).create(any(), anyLong(), any());
    }

    @Test
    void FR_021b_noDepositHeld_rejected() {
        deposit(0);

        assertThatThrownBy(() -> create(BigDecimal.ONE, null, "30"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("tiền cọc");
    }

    @Test
    void FR_021_ordinaryManualItem_unchanged_noBasis() {
        create(new BigDecimal("2"), 150_000L, null);

        var saved = ArgumentCaptor.forClass(ManualCost.class);
        verify(store).create(saved.capture(), anyLong(), any());
        assertThat(saved.getValue().amount()).isEqualByComparingTo("300000");
        assertThat(saved.getValue().priceBasis()).isNull();
        verifyNoInteractions(ledgers);
    }
}
