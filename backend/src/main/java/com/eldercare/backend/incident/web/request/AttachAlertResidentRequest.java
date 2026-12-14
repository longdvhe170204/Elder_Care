package com.eldercare.backend.incident.web.request;

import io.swagger.v3.oas.annotations.media.Schema;

/** Thân lệnh gắn người cao tuổi vào cảnh báo nút bấm chưa gắn ai. */
public record AttachAlertResidentRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long residentId) {}
