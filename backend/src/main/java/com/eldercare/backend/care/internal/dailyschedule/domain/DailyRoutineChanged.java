package com.eldercare.backend.care.internal.dailyschedule.domain;

import java.time.LocalDate;

/**
 * Chủ dự án 2026-12-08: Quản lý viện lập, sửa, ngừng, bật lại mốc sinh hoạt; {@code from} là ngày phiên bản mới áp dụng.
 * Các ca đã gửi việc từ ngày đó tự cập nhật việc theo mốc (DailyRoutineTaskSync).
 */
public record DailyRoutineChanged(long routineId, LocalDate from) {}
