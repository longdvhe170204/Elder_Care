package com.eldercare.backend.staffing.internal.assignment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.staffing.internal.assignment.domain.StaffAssignment;
import com.eldercare.backend.staffing.internal.assignment.persistence.AssignmentStore;
import com.eldercare.backend.staffing.internal.shift.domain.ShiftMember;
import com.eldercare.backend.staffing.internal.shift.domain.WorkShift;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * BF-02 bước 1: người cao tuổi tiếp nhận giữa ca được phân công sau giờ bắt đầu ca vẫn có người phụ trách trong ca đang
 * diễn ra (lỗi thấy khi kiểm thử 2026-12-06: phân công chỉ xét tại giờ bắt đầu ca nên người mới không có ai phụ trách).
 */
class MidShiftCareAssignmentsTest {
    private static final Instant T0 = Instant.parse("2026-12-06T00:00:00Z");
    private static final long RESIDENT = 99, STAFF = 5, OTHER = 6, SHIFT = 1;

    private static Instant at(int hours) {
        return T0.plus(Duration.ofHours(hours));
    }

    private AssignmentQueries queries(Instant now) {
        return queries(
                now,
                new StaffAssignment(
                        7,
                        SHIFT,
                        STAFF,
                        "RESIDENT",
                        RESIDENT,
                        null,
                        Role.CAREGIVER,
                        "PRIMARY",
                        false,
                        at(3),
                        at(11),
                        "ACTIVE",
                        null,
                        "MANUAL",
                        0));
    }

    private AssignmentQueries queries(Instant now, StaffAssignment... rows) {
        var store = mock(AssignmentStore.class);
        var shifts = mock(ShiftStore.class);
        var sources = mock(AssignmentSources.class);
        when(shifts.shift(SHIFT, false))
                .thenReturn(
                        new WorkShift(SHIFT, 1, 1, at(0), at(11), "FLOOR", 10L, false, "PUBLISHED", null, false, 0));
        when(shifts.members(SHIFT))
                .thenReturn(List.of(
                        new ShiftMember(STAFF, false, null, null, null, null, null),
                        new ShiftMember(OTHER, false, null, null, null, null, null)));
        // Phân công lập lúc 3 giờ sau khi ca bắt đầu, khi người cao tuổi vừa nhận giường
        when(store.inShift(SHIFT, false)).thenReturn(List.of(rows));
        when(sources.matches(any(StaffAssignment.class), eq(RESIDENT), any(Instant.class)))
                .thenReturn(true);
        return new AssignmentQueries(
                store, shifts, sources, mock(ParameterApi.class), new BusinessTime(Clock.fixed(now, ZoneOffset.UTC)));
    }

    @Test
    void assignmentMadeMidShift_countsForTheRestOfTheOngoingShift() {
        assertThat(queries(at(4)).careAssignments(RESIDENT, SHIFT))
                .extracting(a -> a.staffId())
                .containsExactly(STAFF);
    }

    @Test
    void beforeTheAssignmentStarts_noOneIsAssigned() {
        assertThat(queries(at(2)).careAssignments(RESIDENT, SHIFT)).isEmpty();
    }

    private static StaffAssignment row(long id, long staff, String kind, int from, Integer actualEnd, String status) {
        return new StaffAssignment(
                id,
                SHIFT,
                staff,
                "RESIDENT",
                RESIDENT,
                null,
                Role.CAREGIVER,
                kind,
                false,
                at(from),
                at(11),
                status,
                actualEnd == null ? null : at(actualEnd),
                "MANUAL",
                0);
    }

    @Test
    void assignmentEndedMidShift_noLongerCountsForTheRestOfTheShift() {
        var ended = row(7, STAFF, "PRIMARY", 0, 5, "ENDED");
        assertThat(queries(at(6), ended).careAssignments(RESIDENT, SHIFT)).isEmpty();
    }

    @Test
    void supportAddedByHandoverMidShift_countsAlongsideTheEarlierPrimary() {
        var primary = row(7, STAFF, "PRIMARY", 0, null, "ACTIVE");
        var support = row(8, OTHER, "SUPPORT", 5, null, "ACTIVE");
        assertThat(queries(at(6), primary, support).careAssignments(RESIDENT, SHIFT))
                .extracting(a -> a.staffId())
                .containsExactlyInAnyOrder(STAFF, OTHER);
    }
}
