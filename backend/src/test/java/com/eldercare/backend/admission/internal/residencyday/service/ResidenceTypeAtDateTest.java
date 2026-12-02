package com.eldercare.backend.admission.internal.residencyday.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.dto.ScopeFilter;
import com.eldercare.backend.admission.api.dto.ContractStatus;
import com.eldercare.backend.admission.api.dto.ResidenceTypeAtDateView;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent;
import com.eldercare.backend.admission.internal.contract.domain.ContractVersion;
import com.eldercare.backend.admission.internal.contract.persistence.ContractStore;
import com.eldercare.backend.admission.internal.waitinglist.persistence.WaitingListStore;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * 016 FR-022 (Q-20): loại lưu trú tại ngày theo phiên bản nội dung có hiệu lực của hợp đồng; phiên bản của mọi hợp đồng
 * đọc một lần (đo 2026-12-02: {@code GET /reports/RESIDENTS} 44 lần đọc phiên bản, mỗi hợp đồng một lần).
 */
class ResidenceTypeAtDateTest {
    private static final LocalDate DAY = LocalDate.parse("2026-12-02");

    private static Contract contract(long id, long resident, ResidenceType type) {
        var content = new ContractContent(
                type, DAY.minusDays(30), null, null, null, null, null, List.of(), true, null, null, List.of(), null);
        return new Contract(
                id,
                "HD" + id,
                resident,
                content,
                null,
                null,
                DAY.minusDays(30),
                null,
                null,
                false,
                null,
                ContractStatus.ACTIVE,
                null,
                null,
                null,
                0,
                1,
                Instant.EPOCH);
    }

    @Test
    void FR_022_versionsOfAllContractsReadOnce_typeFromVersionElseContract() {
        var contracts = mock(ContractStore.class);
        when(contracts.list(isNull(), any(), isNull()))
                .thenReturn(List.of(
                        contract(11, 1, ResidenceType.LONG_TERM_RESIDENTIAL),
                        contract(12, 2, ResidenceType.LONG_TERM_RESIDENTIAL)));
        var dayCare = JsonMapper.builder().build().readTree("{\"residenceType\":\"DAY_CARE\"}");
        when(contracts.versionsAt(anyCollection(), eq(DAY)))
                .thenReturn(Map.of(11L, new ContractVersion(1, 11, 2, DAY.minusDays(1), 5L, dayCare)));
        var service = new ResidencyStatisticsService(contracts, mock(WaitingListStore.class));

        assertThat(service.residenceTypeAtDate(ScopeFilter.FACILITY, DAY))
                .containsExactly(
                        new ResidenceTypeAtDateView(1, ResidenceType.DAY_CARE, ContractStatus.ACTIVE),
                        new ResidenceTypeAtDateView(2, ResidenceType.LONG_TERM_RESIDENTIAL, ContractStatus.ACTIVE));
        verify(contracts, times(1)).versionsAt(anyCollection(), eq(DAY));
        verify(contracts, never()).versionAt(anyLong(), any());
    }
}
