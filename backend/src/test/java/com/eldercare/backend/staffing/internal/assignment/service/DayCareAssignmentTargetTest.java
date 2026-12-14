package com.eldercare.backend.staffing.internal.assignment.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.admission.api.ContractReadApi;
import com.eldercare.backend.admission.api.dto.AttendanceScheduleView;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.roombedallocation.api.*;
import com.eldercare.backend.roombedallocation.api.dto.*;
import com.eldercare.backend.staffing.internal.assignment.domain.StaffAssignment;
import com.eldercare.backend.staffing.internal.shift.domain.WorkShift;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Q-403, Q-286: người bán trú không có giường được phân công theo khu nghỉ bán trú khi lịch đến trùng giờ ca; ca không
 * trùng lịch đến (ca đêm) thì từ chối. Lỗi thấy 2026-12-10: chọn người chăm sóc cho người bán trú luôn báo "Không xác
 * định được vị trí người cao tuổi".
 */
class DayCareAssignmentTargetTest {
    private static final long RESIDENT = 9031, FLOOR = 10;
    private static final LocalDate DAY = LocalDate.of(2026, 12, 10);

    private static Instant vn(LocalDate date, int hour) {
        return date.atTime(hour, 0).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant();
    }

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T api) {
        ObjectProvider<T> p = mock(ObjectProvider.class);
        when(p.getIfAvailable()).thenReturn(api);
        return p;
    }

    private AssignmentSources sources() {
        var residents = mock(ResidentApi.class);
        var locations = mock(ResidentLocationApi.class);
        when(locations.at(eq(RESIDENT), any(Instant.class))).thenReturn(Optional.empty());
        var structures = mock(LocationStructureApi.class);
        when(structures.dayCareRestAreaLocation()).thenReturn(Optional.of(new LocationRef("FLOOR", FLOOR)));
        when(structures.floor(FLOOR)).thenReturn(Optional.of(new FloorView(FLOOR, 1, "T1", "Tầng 1", null, true)));
        var contracts = mock(ContractReadApi.class);
        when(contracts.attendanceOn(eq(RESIDENT), any(LocalDate.class))).thenReturn(List.of());
        when(contracts.attendanceOn(RESIDENT, DAY))
                .thenReturn(List.of(new AttendanceScheduleView(DAY, LocalTime.of(7, 30), LocalTime.of(16, 30))));
        return new AssignmentSources(
                provider(residents),
                provider(locations),
                provider(structures),
                provider(mock(LocationHistoryApi.class)),
                provider(null),
                provider(null),
                provider(null),
                provider(null),
                provider(contracts));
    }

    private static void validate(AssignmentSources sources, Instant from, Instant to) {
        var shift = new WorkShift(1, 1, 1, from, to, "FLOOR", FLOOR, false, "PUBLISHED", null, false, 0);
        var assignment = new StaffAssignment(
                1,
                1,
                5,
                "RESIDENT",
                RESIDENT,
                null,
                Role.CAREGIVER,
                "PRIMARY",
                false,
                from,
                to,
                "ACTIVE",
                null,
                "MANUAL",
                0);
        sources.validateTarget(assignment, shift);
    }

    @Test
    void dayShiftOverlappingScheduleUsesRestAreaFloor() {
        // Ca 07:00–18:00, lịch đến 07:30–16:30: thuộc tầng khu nghỉ bán trú
        assertThatCode(() -> validate(sources(), vn(DAY, 7), vn(DAY, 18))).doesNotThrowAnyException();
    }

    @Test
    void nightShiftOutsideScheduleIsRejected() {
        // Ca 18:00–07:00 hôm sau: bán trú không qua đêm
        assertThatThrownBy(() -> validate(sources(), vn(DAY, 18), vn(DAY.plusDays(1), 7)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Không xác định được vị trí người cao tuổi");
    }
}
