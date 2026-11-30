package com.eldercare.backend.administration.account.api.dto;

/**
 * Tài khoản nhân viên vừa tạo kèm lệnh tạo hồ sơ, import của 008 (Q-473): tên đăng nhập do hệ thống sinh (Q-493,
 * FR-001a) và mật khẩu tạm, chỉ để đưa ra một lần trong phản hồi.
 */
public record StaffAccountCredentials(long accountId, String username, String temporaryPassword) {}
