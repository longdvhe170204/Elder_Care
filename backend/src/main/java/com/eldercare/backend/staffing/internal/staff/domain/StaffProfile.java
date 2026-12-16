package com.eldercare.backend.staffing.internal.staff.domain;

import java.time.LocalDate;

/** Dữ liệu hồ sơ nội bộ; phần trạng thái chỉ đổi qua lệnh riêng. */
public record StaffProfile(
        long id,
        String fullName,
        String position,
        String specialty,
        LocalDate startDate,
        String phoneNumber,
        String email,
        String status,
        Long accountId,
        String source,
        Long importBatchId,
        Long departmentId,
        /** Q-540: tầng làm việc (id logic tầng của 003); lịch ca tầng chỉ nhận người của tầng. */
        Long workFloorId,
        int version) {}
