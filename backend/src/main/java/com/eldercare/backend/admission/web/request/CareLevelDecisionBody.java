package com.eldercare.backend.admission.web.request;

import com.eldercare.backend.admission.internal.change.service.ResidencyChangeService;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Quyết định của gia đình sau khi Bác sĩ đánh giá lại khác mức đề nghị (Q-564, D chốt 2026-12-19; contracts/api-004.yaml,
 * schema {@code CareLevelDecision}). Bác sĩ ghi sau khi trao đổi với gia đình; rút đề nghị thì hủy yêu cầu như thường.
 */
@Schema(name = "CareLevelDecision")
public record CareLevelDecisionBody(
        @NotNull ResidencyChangeService.CareLevelDecision decision,
        @Size(max = 500) String note) {}
