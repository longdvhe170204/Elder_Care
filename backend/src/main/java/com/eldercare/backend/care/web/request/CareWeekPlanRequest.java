package com.eldercare.backend.care.web.request;

import io.swagger.v3.oas.annotations.media.Schema;

/** Lập theo tuần (chủ dự án 2026-11-30): người cao tuổi, mục kế hoạch và người làm đã chọn ở ca đang lập (có thể trống). */
@Schema(name = "CareWeekPlanRequest")
public record CareWeekPlanRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long residentId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long planItemId,

        @Schema(
                requiredMode = Schema.RequiredMode.REQUIRED,
                description = "Mốc đang lập; chỉ lập các mốc cùng giờ trong ngày")
        java.time.Instant plannedAt,

        Long performerId) {}
