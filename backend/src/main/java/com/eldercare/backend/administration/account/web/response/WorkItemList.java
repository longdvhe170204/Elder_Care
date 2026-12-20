package com.eldercare.backend.administration.account.web.response;

import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkPriority;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubjectType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/** api-000 {@code WorkItemList}, {@code WorkItem} (000 FR-073 → FR-076). */
@Schema(name = "WorkItemList")
public record WorkItemList(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Item> items,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int total) {

    public static WorkItemList of(List<WorkItem> items) {
        return new WorkItemList(items.stream().map(Item::of).toList(), items.size());
    }

    @Schema(name = "WorkItem")
    public record Item(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            WorkFlow flow,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            Subject subject,

            @Schema(
                    types = {"integer", "null"},
                    format = "int64")
            Long residentId,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String title,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            List<WorkStep> steps,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            Instant since,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            WorkPriority priority,

            @Schema(types = {"string", "null"}) String alertType,

            @Schema(types = {"string", "null"}) String alertTypeName) {

        static Item of(WorkItem item) {
            return new Item(
                    item.flow(),
                    new Subject(item.subject().type(), item.subject().id()),
                    item.residentId(),
                    item.title(),
                    item.steps(),
                    item.since(),
                    item.priority(),
                    item.alertType(),
                    item.alertTypeName());
        }
    }

    @Schema(name = "WorkSubject")
    public record Subject(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            WorkSubjectType type,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            long id) {}
}
