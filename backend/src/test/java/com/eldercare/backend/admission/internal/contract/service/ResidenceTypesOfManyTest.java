package com.eldercare.backend.admission.internal.contract.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.admission.api.dto.ContractStatus;
import com.eldercare.backend.admission.internal.application.persistence.AdmissionApplicationStore;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.domain.ContractVersion;
import com.eldercare.backend.admission.internal.contract.persistence.ContractStore;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.node.JsonNodeFactory;

/**
 * Loại lưu trú của nhiều người cao tuổi đọc một lần (đo 2026-12-03: {@code GET /residents} 3 câu cho mỗi người), cùng kết
 * quả với từng người.
 */
class ResidenceTypesOfManyTest {
    private static final LocalDate D0 = LocalDate.parse("2026-12-01");

    private static Contract contract(long id, long resident, ContractStatus status) {
        var c = mock(Contract.class);
        when(c.id()).thenReturn(id);
        when(c.residentId()).thenReturn(resident);
        when(c.status()).thenReturn(status);
        return c;
    }

    private static ContractVersion version(long id, long contract, int sequence, LocalDate from, ResidenceType type) {
        var content = JsonNodeFactory.instance.objectNode().put("residenceType", type.name());
        return new ContractVersion(id, contract, sequence, from, null, content);
    }

    @Test
    void manyResidents_oneReadPerTable_sameAsEachResident() {
        var store = mock(ContractStore.class);
        var signed = contract(10, 1, ContractStatus.ACTIVE);
        var draft = contract(20, 2, ContractStatus.DRAFT);
        var versions = List.of(
                version(100, 10, 0, D0.minusDays(30), ResidenceType.LONG_TERM_RESIDENTIAL),
                version(101, 10, 1, D0.minusDays(2), ResidenceType.DAY_CARE));
        when(store.ofResident(1)).thenReturn(List.of(signed));
        when(store.ofResident(2)).thenReturn(List.of(draft));
        when(store.ofResident(3)).thenReturn(List.of());
        when(store.versions(10)).thenReturn(versions);
        when(store.ofResidents(List.of(1L, 2L, 3L))).thenReturn(Map.of(1L, List.of(signed), 2L, List.of(draft)));
        when(store.versions(List.of(10L))).thenReturn(Map.of(10L, versions));
        var service = new ContractReadService(store, mock(AdmissionApplicationStore.class), null, null, null);

        var many = service.currentResidenceTypes(List.of(1L, 2L, 3L), D0);

        assertThat(many).containsExactlyEntriesOf(Map.of(1L, ResidenceType.DAY_CARE));
        verify(store, never()).ofResident(anyLong());
        verify(store, never()).versions(anyLong());
        verify(store).versions(List.of(10L));
        for (long resident : List.of(1L, 2L, 3L))
            assertThat(service.currentResidenceType(resident, D0))
                    .isEqualTo(java.util.Optional.ofNullable(many.get(resident)));
    }
}
