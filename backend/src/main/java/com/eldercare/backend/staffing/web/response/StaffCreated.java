package com.eldercare.backend.staffing.web.response;

import com.eldercare.backend.common.web.SecretResponse;
import com.eldercare.backend.staffing.internal.staff.domain.StaffCreation;
import io.swagger.v3.oas.annotations.media.Schema;

/** Phản hồi 201 của {@code POST /staff} (Q-465): mật khẩu tạm chỉ ở đây; khóa lặp lại không giữ nội dung. */
@Schema(name = "StaffCreated")
public record StaffCreated(long id, CreatedStaffAccount account) implements SecretResponse {

    @Schema(name = "CreatedStaffAccount")
    public record CreatedStaffAccount(long accountId, String username, String temporaryPassword, boolean smsSent) {}

    public static StaffCreated of(StaffCreation c) {
        var a = c.account();
        return new StaffCreated(
                c.profile().id(),
                a == null
                        ? null
                        : new CreatedStaffAccount(a.accountId(), a.username(), a.temporaryPassword(), a.smsSent()));
    }
}
