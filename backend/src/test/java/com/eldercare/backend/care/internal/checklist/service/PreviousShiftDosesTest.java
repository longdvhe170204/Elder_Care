package com.eldercare.backend.care.internal.checklist.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.eldercare.backend.care.api.spi.MedicationChecklistPort;
import com.eldercare.backend.care.api.spi.MedicationChecklistPort.DoseView;
import com.eldercare.backend.care.api.spi.ShiftStaffPort;
import com.eldercare.backend.care.api.spi.ShiftStaffPort.ShiftView;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;

class PreviousShiftDosesTest {
    @Test
    void Q494_previousClosedShiftOnlyLateAndMissedForAssignedResidents() {
        var start = Instant.parse("2026-12-20T00:00:00Z");
        var shift = new ShiftView(6, 9, start, start.plusSeconds(3600), true);
        var previous = new ShiftView(19, 9, start.minusSeconds(7200), start, false);
        var staff = mock(ShiftStaffPort.class);
        var source = mock(MedicationChecklistPort.class);
        when(staff.shiftContaining(9, start.minusNanos(1000))).thenReturn(Optional.of(previous));
        var ids = Set.of(1L);
        when(source.inRange(ids, previous.startsAt(), start))
                .thenReturn(List.of(
                        dose(1, "LATE", previous.startsAt()), dose(1, "MISSED", start.minusSeconds(1)),
                        dose(1, "SCHEDULED", start.minusSeconds(3)), dose(2, "LATE", start.minusSeconds(2)),
                        dose(1, "LATE", start),
                                dose(1, "MISSED", previous.startsAt().minusSeconds(1))));
        var result = CareChecklistService.previousDoses(staff, source, shift, ids, start);
        assertThat(result).extracting(DoseView::status).containsExactly("LATE", "MISSED");
        assertThat(result).allMatch(DoseView::previousShift);
        assertThat(CareChecklistService.previousDoses(staff, source, shift, ids, start.minusSeconds(1)))
                .isEmpty();
        assertThat(CareChecklistService.previousDoses(staff, source, shift, ids, shift.endsAt()))
                .isEmpty();
    }

    private DoseView dose(long id, String status, Instant at) {
        return new DoseView(
                status + at,
                id,
                1,
                at,
                at,
                at,
                status,
                false,
                false,
                false,
                false,
                "FAMILY_SENT",
                Optional.empty(),
                Optional.empty(),
                false);
    }
}
