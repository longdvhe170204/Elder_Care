package com.eldercare.backend.staffing.web.response;

import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverView;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/** Q-467: gói bàn giao việc còn lại (api-008 {@code PersonalHandover}). */
@Schema(name = "PersonalHandover")
public record PersonalHandoverBody(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String key,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long fromStaffId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String fromName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long shiftId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long floorAreaId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant givenAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean mine,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Item> items,

        @Schema(
                requiredMode = Schema.RequiredMode.REQUIRED,
                allowableValues = {"PENDING_APPROVAL", "APPROVED"})
        String status,

        Long assignedStaffId,
        String assignedName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> allowedCommands,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Recipient> recipients) {

    @Schema(name = "PersonalHandoverRecipient")
    public record Recipient(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            long staffId,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String fullName,

            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"NURSING_STAFF", "CAREGIVER"})
            String role) {}

    @Schema(name = "PersonalHandoverItem")
    public record Item(
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    allowableValues = {"CARE_TASK", "INCIDENT", "ALERT", "MEDICATION_DOSE"})
            String type,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            long id,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String title,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            String status) {}

    public static PersonalHandoverBody of(PersonalHandoverView v) {
        return new PersonalHandoverBody(
                v.key(),
                v.fromStaffId(),
                v.fromName(),
                v.shiftId(),
                v.floorAreaId(),
                v.givenAt(),
                v.mine(),
                v.items().stream()
                        .map(i -> new Item(i.type(), i.id(), i.title(), i.status()))
                        .toList(),
                v.status(),
                v.assignedStaffId(),
                v.assignedName(),
                v.allowedCommands(),
                v.recipients().stream()
                        .map(r -> new Recipient(r.staffId(), r.fullName(), r.role()))
                        .toList());
    }
}
