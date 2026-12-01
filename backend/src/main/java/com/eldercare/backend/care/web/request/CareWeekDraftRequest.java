package com.eldercare.backend.care.web.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/** Q-475: tầng và tuần (ngày thứ Hai) của lệnh lập, công bố công việc tuần. */
@Schema(name = "CareWeekDraftRequest")
public record CareWeekDraftRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long floorAreaId,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "2026-12-07")
        LocalDate weekStart) {}
