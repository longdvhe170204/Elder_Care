package com.eldercare.backend.staffing.web.response;

import com.eldercare.backend.administration.account.api.*;
import com.eldercare.backend.administration.account.api.dto.*;
import com.eldercare.backend.staffing.internal.staff.domain.StaffProfile;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/** Schema StaffProfile: serializer của 002 bỏ liên hệ bị che và ghi tên vào hiddenFields. */
@Schema(name = "StaffProfile")
public record StaffProfileBody(
        long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String fullName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String position,
        String specialty,
        LocalDate startDate,
        @FieldGroup(InfoGroup.STAFF_CONTACT) String phoneNumber,
        @FieldGroup(InfoGroup.STAFF_CONTACT) String email,

        @Schema(
                allowableValues = {"WORKING", "RESIGNED"},
                accessMode = Schema.AccessMode.READ_ONLY)
        String status,

        @Schema(accessMode = Schema.AccessMode.READ_ONLY) Long accountId,

        @Schema(
                allowableValues = {"MANUAL", "IMPORT"},
                accessMode = Schema.AccessMode.READ_ONLY)
        String source,

        @Schema(accessMode = Schema.AccessMode.READ_ONLY) Long importBatchId,
        Long departmentId,
        Long workFloorId,
        List<String> hiddenFields)
        implements VisibilityTarget {
    public Target visibilityTarget() {
        return new Target("M09.STAFF", Long.toString(id), null, null);
    }

    public static StaffProfileBody of(StaffProfile s) {
        return new StaffProfileBody(
                s.id(),
                s.fullName(),
                s.position(),
                s.specialty(),
                s.startDate(),
                s.phoneNumber(),
                s.email(),
                s.status(),
                s.accountId(),
                s.source(),
                s.importBatchId(),
                s.departmentId(),
                s.workFloorId(),
                List.of());
    }
}
