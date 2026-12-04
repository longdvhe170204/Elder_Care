package com.eldercare.backend.roombedallocation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.spi.ContractApi;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.roombedallocation.api.dto.LocationView;
import com.eldercare.backend.roombedallocation.internal.allocation.domain.AllocationLocation;
import com.eldercare.backend.roombedallocation.internal.allocation.domain.AllocationStatus;
import com.eldercare.backend.roombedallocation.internal.allocation.persistence.AllocationStore;
import com.eldercare.backend.roombedallocation.internal.allocation.service.AllocationQueries;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Tầng tại ngày của nhiều người cao tuổi (016 báo cáo người cao tuổi theo tầng): đọc phân bổ tại đầu ngày một lần cho
 * cả lô, kết quả như đọc từng người (đo 2026-12-02: {@code GET /reports/RESIDENTS} 68 lần đọc toàn bộ phân bổ, mỗi
 * người một lần).
 */
class FloorsOnDateTest {

    private static LocationView at(long floor, long bed) {
        return new LocationView(1L, "A", floor, "T" + floor, 100 + bed, "P", bed, "G" + bed);
    }

    @Test
    void floorsOn_oneReadForAll_sameAsPerResident() {
        var store = mock(AllocationStore.class);
        when(store.at(any()))
                .thenReturn(List.of(
                        new AllocationLocation(1, 7, AllocationStatus.ACTIVE, at(10, 1)),
                        new AllocationLocation(2, 8, AllocationStatus.ACTIVE, at(20, 2))));
        var queries = new AllocationQueries(
                store, new BusinessTime(Clock.systemUTC()), mock(LocationStructureApi.class), mock(ContractApi.class));
        LocalDate date = LocalDate.parse("2026-12-02");

        assertThat(queries.floorOn(List.of(7L, 8L, 9L), date)).isEqualTo(Map.of(7L, 10L, 8L, 20L));
        verify(store, times(1)).at(any());
        assertThat(queries.floorOn(List.of(), date)).isEmpty();
        verify(store, times(1)).at(any());

        assertThat(queries.floorOn(7L, date)).isEqualTo(Optional.of(10L));
        assertThat(queries.floorOn(9L, date)).isEmpty();
    }

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    /**
     * Trong một yêu cầu đọc (GET), phân bổ tại cùng một thời điểm chỉ đọc một lần (đo 2026-12-02:
     * {@code GET /shifts/{id}/source-data} đọc toàn bộ phân bổ 46 lần, mỗi người cao tuổi một lần); yêu cầu kế tiếp đọc lại.
     */
    @Test
    void readRequest_allocationsAtSameInstantReadOnce() {
        var store = mock(AllocationStore.class);
        when(store.at(any())).thenReturn(List.of(new AllocationLocation(1, 7, AllocationStatus.ACTIVE, at(10, 1))));
        var queries = new AllocationQueries(
                store, new BusinessTime(Clock.systemUTC()), mock(LocationStructureApi.class), mock(ContractApi.class));
        var instant = java.time.Instant.parse("2026-12-02T01:00:00Z");
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest("GET", "/api/v1/shifts/17/source-data")));

        assertThat(queries.openAt(7, instant)).isPresent();
        assertThat(queries.openAt(8, instant)).isEmpty();
        verify(store, times(1)).at(instant);

        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest("GET", "/api/v1/shifts/17/source-data")));
        queries.openAt(7, instant);
        verify(store, times(2)).at(instant);
    }
}
