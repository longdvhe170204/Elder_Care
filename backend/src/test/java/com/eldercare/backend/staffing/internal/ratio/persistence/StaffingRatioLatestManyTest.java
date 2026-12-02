package com.eldercare.backend.staffing.internal.ratio.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.shared.api.RecordEventApi;
import com.eldercare.backend.administration.shared.api.dto.EntityRef;
import com.eldercare.backend.administration.shared.api.dto.RecordEvent;
import com.eldercare.backend.staffing.internal.domain.StaffingEventData;
import com.eldercare.backend.staffing.internal.ratio.domain.StaffingRatioCalculation;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** Tỷ lệ mới nhất của nhiều ca đọc một lần (đo 2026-12-03: {@code GET /shift-schedules} 310 lần, mỗi ca một lần). */
class StaffingRatioLatestManyTest {
    private static final Instant T0 = Instant.parse("2026-12-01T01:00:00Z");

    private static RecordEvent<StaffingEventData.Ratio> ratio(long id, long shift, Instant at, int staff) {
        var content = new StaffingEventData.Ratio(
                at, "PUBLISHED", BigDecimal.TEN, staff, BigDecimal.valueOf(staff), BigDecimal.ONE, true, null);
        return new RecordEvent<>(id, new EntityRef("M09.SHIFT", shift), content, null, 1L, false, at, null, at, null);
    }

    @Test
    void latestOfManyShifts_oneRead_sameAsLatestPerShift() {
        var events = mock(RecordEventApi.class);
        when(events.listMany(eq(StaffingEventData.RATIO), any(), any()))
                .thenReturn(Map.of(
                        1L, List.of(ratio(10, 1, T0, 2), ratio(11, 1, T0.plusSeconds(60), 3)),
                        2L, List.of(ratio(20, 2, T0, 4))));
        var store = new StaffingRatioStore(mock(JdbcTemplate.class), events);

        Map<Long, StaffingRatioCalculation> latest = store.latest(List.of(1L, 2L, 3L));

        assertThat(latest).containsOnlyKeys(1L, 2L);
        assertThat(latest.get(1L).id()).isEqualTo(11L);
        assertThat(latest.get(2L).id()).isEqualTo(20L);
        verify(events).listMany(StaffingEventData.RATIO, "M09.SHIFT", List.of(1L, 2L, 3L));
        verify(events, never()).list(any(), any());
    }
}
