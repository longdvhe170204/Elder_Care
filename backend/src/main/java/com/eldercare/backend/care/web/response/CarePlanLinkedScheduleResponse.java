package com.eldercare.backend.care.web.response;

import com.eldercare.backend.care.api.dto.Importance;
import com.eldercare.backend.care.internal.careplan.service.CarePlanLinkedSchedule;
import com.eldercare.backend.common.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Q-475: thuốc và bữa trong ngày, chỉ xem cạnh danh sách việc. */
@Schema(name = "CarePlanLinkedSchedule")
public record CarePlanLinkedScheduleResponse(
        List<Entry> medications, List<Entry> meals, List<LevelTask> careLevelTasks) {
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");

    @Schema(name = "CarePlanLinkedEntry")
    public record Entry(Instant at, String name) {}

    /** Q-572: việc riêng của mức chăm sóc; {@code time} dạng HH:mm. */
    @Schema(name = "CarePlanLevelTask")
    public record LevelTask(
            String time,
            String name,
            long taskTypeId,
            Role performerRole,
            Importance importance,
            LocalDate effectiveFrom) {}

    public static CarePlanLinkedScheduleResponse of(CarePlanLinkedSchedule.Schedule schedule) {
        return new CarePlanLinkedScheduleResponse(
                schedule.medications().stream()
                        .map(e -> new Entry(e.at(), e.name()))
                        .toList(),
                schedule.meals().stream().map(e -> new Entry(e.at(), e.name())).toList(),
                schedule.careLevelTasks().stream()
                        .map(t -> new LevelTask(
                                HOUR.format(t.time()),
                                t.name(),
                                t.taskTypeId(),
                                t.performerRole(),
                                t.importance(),
                                t.effectiveFrom()))
                        .toList());
    }
}
