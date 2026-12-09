package com.eldercare.backend.staffing.internal.assignment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.*;
import com.eldercare.backend.staffing.internal.assignment.persistence.AssignmentStore;
import com.eldercare.backend.staffing.internal.shift.domain.ShiftLeadPeriod;
import com.eldercare.backend.staffing.internal.shift.domain.WorkShift;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * 008 FR-060 ({@code GET /me/shifts}, {@code MyShift.scopeEndsAt}): đọc phân công một lần cho cả khoảng các ca, kết quả
 * như tính riêng từng ca (đo 2026-12-02: 61 ca, mỗi ca một lần đọc, 1.371 câu SQL).
 */
class ScopeEndsForShiftsTest {
    private static final Instant T0 = Instant.parse("2026-12-01T00:00:00Z");
    private static final long STAFF = 7;

    private final AssignmentStore store = mock(AssignmentStore.class);
    private final ShiftStore shifts = mock(ShiftStore.class);
    private final AssignmentQueries queries;

    private final WorkShift early = shift(1, 0, 8), late = shift(2, 8, 16), free = shift(3, 16, 24);

    ScopeEndsForShiftsTest() {
        var parameters = mock(ParameterApi.class);
        when(parameters.read(ParameterCode.CFG_M15_07))
                .thenReturn(new ParameterValue(
                        ParameterCode.CFG_M15_07,
                        ParameterKind.DURATION,
                        JsonMapper.builder().build().readTree("{\"value\":2,\"unit\":\"HOURS\"}")));
        queries = new AssignmentQueries(
                store,
                shifts,
                mock(AssignmentSources.class),
                parameters,
                mock(com.eldercare.backend.common.time.BusinessTime.class));
        for (var s : List.of(early, late, free))
            when(shifts.shift(s.id(), false)).thenReturn(s);
        // Phụ trách ca sớm đến giờ thứ 4 (kết thúc sớm), phụ trách cả ca muộn; ca cuối không có phân công
        when(shifts.leadPeriods(eq(STAFF), any(), any()))
                .thenReturn(List.of(
                        new ShiftLeadPeriod(1, 10, at(0), at(4), at(8)),
                        new ShiftLeadPeriod(2, 10, at(8), at(16), at(16))));
    }

    private static Instant at(int hours) {
        return T0.plus(Duration.ofHours(hours));
    }

    private static WorkShift shift(long id, int from, int to) {
        return new WorkShift(id, 1, 1, at(from), at(to), "FLOOR", 10L, false, "PUBLISHED", null, false, 0);
    }

    @Test
    void FR_060_oneReadForAllShifts_sameAsPerShift() {
        var ends = queries.scopeEndsAt(STAFF, List.of(early, late, free));

        assertThat(ends).containsOnlyKeys(1L, 2L);
        assertThat(ends.get(1L)).isEqualTo(at(4));
        assertThat(ends.get(2L)).isEqualTo(at(18));
        verify(shifts, times(1)).leadPeriods(eq(STAFF), any(), any());
        verify(store, times(1)).history(eq(STAFF), any(), any());

        for (var s : List.of(early, late, free))
            assertThat(queries.scopeEndsAt(STAFF, s.id())).isEqualTo(java.util.Optional.ofNullable(ends.get(s.id())));
    }

    /**
     * Kiểm quyền xem liên hệ nhân viên (FR-052) gọi {@code history} khi ghi JSON, ngoài transaction, mỗi nhân viên một lần:
     * không mở transaction riêng cho mỗi lần đọc (đo 2026-12-02: {@code GET /staff} 35 transaction, 5 câu mỗi transaction);
     * trong transaction của nơi gọi thì đọc trong đó.
     */
    @Test
    void FR_052_historyJoinsCallerTransaction_opensNoneOfItsOwn() throws Exception {
        var tx = AssignmentQueries.class
                .getMethod("history", long.class, Instant.class, Instant.class)
                .getAnnotation(org.springframework.transaction.annotation.Transactional.class);
        assertThat(tx).isNotNull();
        assertThat(tx.propagation()).isEqualTo(org.springframework.transaction.annotation.Propagation.SUPPORTS);
        assertThat(tx.readOnly()).isTrue();
    }
}
