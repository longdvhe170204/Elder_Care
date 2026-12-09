package com.eldercare.backend.care.web.response;

import com.eldercare.backend.care.api.dto.*;
import com.eldercare.backend.care.api.spi.ShiftStaffPort.CareAssignmentView;
import com.eldercare.backend.care.internal.task.domain.CareShiftSources;
import com.eldercare.backend.common.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.*;

@Schema(name = "CareShiftSourceData")
public record CareShiftSourceResponse(Shift shift, List<Member> members, List<Resident> residents) {
    @Schema(name = "CareSourceShift")
    public record Shift(long id, Instant startsAt, Instant endsAt, long floorAreaId) {}

    /** Q-478: nhân viên còn có mặt trong ca kèm vai trò, cho màn Phân công chăm sóc trong ca. */
    @Schema(name = "CareSourceMember")
    public record Member(
            long staffId,
            @Schema(implementation = String.class) Role role) {}

    @Schema(name = "CareSourceResident")
    public record Resident(
            long residentId,
            String attendance,
            List<CareAssignmentView> assignments,
            List<CarePlanItemResponse> planItems,
            List<CareShiftSources.PlanOccurrence> planOccurrences,
            List<OtherSource> otherSources) {}

    @Schema(name = "CareOtherSource")
    public record OtherSource(
            com.eldercare.backend.care.api.spi.TaskSourcePort.SourceType type,
            long id,
            Instant at,
            String description,

            @Schema(
                    description =
                            "Mốc sinh hoạt: loại công việc của mốc vào giờ đó (Q-475); phụ phí chăm sóc: mã căn cứ (Q-508)")
            Long taskTypeId) {}

    public static CareShiftSourceResponse of(
            CareShiftSources source, java.util.function.BiFunction<Long, Instant, Optional<Long>> routineTaskType) {
        var s = source.shift();
        return new CareShiftSourceResponse(
                new Shift(s.id(), s.startsAt(), s.endsAt(), s.floorAreaId()),
                source.members().stream()
                        .map(m -> new Member(m.staffId(), m.role()))
                        .toList(),
                source.residents().stream()
                        .map(r -> new Resident(
                                r.residentId(),
                                r.attendance(),
                                r.assignments(),
                                r.planItems().stream()
                                        .map(CareShiftSourceResponse::item)
                                        .toList(),
                                r.planOccurrences(),
                                r.otherSources().stream()
                                        .map(v -> new OtherSource(
                                                v.type(),
                                                v.id(),
                                                v.at(),
                                                v.description(),
                                                v.type()
                                                                == com.eldercare.backend.care.api.spi.TaskSourcePort
                                                                        .SourceType.DAILY_ROUTINE
                                                        ? routineTaskType
                                                                .apply(v.id(), v.at())
                                                                .orElse(null)
                                                        : v.type()
                                                                        == com.eldercare.backend.care.api.spi
                                                                                .TaskSourcePort.SourceType
                                                                                .CARE_SUPPLEMENT
                                                                ? Long.valueOf(v.id())
                                                                : null))
                                        .toList()))
                        .toList());
    }

    private static CarePlanItemResponse item(CarePlanItemView i) {
        var weekdays = new ArrayList<Integer>();
        for (int day = 1; day <= 7; day++) if ((i.weekdays().orElse(0) & (1 << (day - 1))) != 0) weekdays.add(day);
        return new CarePlanItemResponse(
                i.id(),
                null,
                i.taskTypeId(),
                i.content(),
                i.frequencyType(),
                i.intervalHours().orElse(null),
                i.timesPerDay().orElse(null),
                i.startsAt().orElse(null),
                i.times(),
                weekdays,
                i.windowBeforeMinutes(),
                i.windowAfterMinutes(),
                i.performerRole(),
                i.resultType(),
                i.importance(),
                i.billable(),
                i.waterTargetMl().orElse(null));
    }
}
