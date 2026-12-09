package com.eldercare.backend.care.web.request;

import com.eldercare.backend.care.internal.catalog.domain.TaskTypeAttributes;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.CatalogStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Set;

/** Cùng hình dạng hợp đồng TaskType;id/status do lệnh và vòng đời quản lý. */
@Schema(name = "TaskTypeInput")
public record TaskTypeWrite(
        Long id,
        String name,
        String group,
        boolean professional,
        String resultType,
        @Schema(implementation = String.class) Role defaultRole,

        @Schema(allowableValues = {"NORMAL", "IMPORTANT", "MANDATORY"})
        String defaultImportance,

        Integer windowBeforeMinutes,
        Integer windowAfterMinutes,
        boolean billable,
        Long serviceId,
        Integer upperLimit,
        String vitalSignType,
        Set<String> certificates,
        Integer estimatedMinutes,

        @Schema(description = "Q-508: giờ làm mỗi ngày (HH:mm) của việc thuộc phụ phí chăm sóc")
        java.util.List<String> serviceTimes,

        CatalogStatus status) {
    public TaskTypeAttributes attributes() {
        return new TaskTypeAttributes(
                group,
                professional,
                resultType,
                defaultRole,
                defaultImportance,
                windowBeforeMinutes,
                windowAfterMinutes,
                billable,
                serviceId,
                upperLimit,
                vitalSignType,
                certificates,
                estimatedMinutes,
                serviceTimes,
                null);
    }
}
