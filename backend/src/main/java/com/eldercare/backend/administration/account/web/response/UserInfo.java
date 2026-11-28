package com.eldercare.backend.administration.account.web.response;

import com.eldercare.backend.administration.account.api.dto.AccountType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Schema {@code UserInfo} của {@code GET /me} và phản hồi đăng nhập; {@code fullName} theo hồ sơ liên kết (T032a).
 * {@code sessionIdleTimeoutSeconds}: CFG-M15-10 của kênh phiên, chỉ {@code GET /me} trả, null khi kênh không tự đăng xuất
 * (T047a). {@code phoneNumber}, {@code email}: liên hệ trên hồ sơ nhân viên của tài khoản, chỉ {@code GET /me} và
 * {@code PUT /me/contact} trả (bổ sung 2026-11-09, chủ dự án duyệt). {@code staffId}: hồ sơ nhân viên liên kết, chỉ
 * {@code GET /me} trả, để người ghi đón, Cho tạm vắng tự chọn mình làm người bàn giao (bổ sung 2026-11-24, test BF-12).
 * {@code portals}: cổng tài khoản dùng được; {@code portal}: cổng của phiên, null khi tài khoản có hai cổng mà chưa
 * chọn; {@code type}, {@code roles}, {@code staffId} theo cổng đang chọn (Q-462).
 */
@Schema(name = "UserInfo")
public record UserInfo(
        long accountId,
        AccountType type,
        String fullName,
        List<String> roles,
        boolean mustChangePassword,
        Long sessionIdleTimeoutSeconds,
        @Schema(types = {"string", "null"}) String phoneNumber,
        @Schema(types = {"string", "null"}) String email,

        @Schema(
                types = {"integer", "null"},
                format = "int64")
        Long staffId,

        @Schema(types = {"string", "null"}) AccountType portal,
        List<AccountType> portals) {}
