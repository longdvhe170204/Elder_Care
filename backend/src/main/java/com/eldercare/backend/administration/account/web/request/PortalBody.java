package com.eldercare.backend.administration.account.web.request;

import com.eldercare.backend.administration.account.api.dto.AccountType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** {@code PUT /me/portal}: cổng dùng cho phiên (Q-462). */
public record PortalBody(
        @NotNull @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        Portal portal) {

    /** Cổng chọn được: nhân viên của viện hoặc người thân. */
    public enum Portal {
        STAFF,
        FAMILY_MEMBER;

        public AccountType type() {
            return AccountType.valueOf(name());
        }
    }
}
