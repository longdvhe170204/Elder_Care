package com.eldercare.backend.care.web.response;

import com.eldercare.backend.care.internal.careplan.service.CarePlanLinkedSchedule;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/** Q-475: thuốc và bữa trong ngày, chỉ xem cạnh danh sách việc. */
@Schema(name = "CarePlanLinkedSchedule")
public record CarePlanLinkedScheduleResponse(List<Entry> medications, List<Entry> meals) {
    @Schema(name = "CarePlanLinkedEntry")
    public record Entry(Instant at, String name) {}

    public static CarePlanLinkedScheduleResponse of(CarePlanLinkedSchedule.Schedule schedule) {
        return new CarePlanLinkedScheduleResponse(
                schedule.medications().stream()
                        .map(e -> new Entry(e.at(), e.name()))
                        .toList(),
                schedule.meals().stream().map(e -> new Entry(e.at(), e.name())).toList());
    }
}
