package com.eldercare.backend.staffing.web.request;

import com.eldercare.backend.staffing.internal.staff.domain.StaffInput;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

/** Thân {@code POST /staff} (Q-473, FR-001d): hồ sơ; {@code createAccount} thì tạo luôn tài khoản, tên do hệ thống sinh (Q-493). */
@Schema(name = "StaffCreateInput")
public record StaffCreateInput(
        @NotBlank String fullName,
        @NotBlank String position,
        String specialty,
        LocalDate startDate,
        String phoneNumber,
        String email,
        Long departmentId,
        Long workFloorId,
        Boolean createAccount,
        Boolean sendSms) {
    /** Q-493: không gửi trường này thì chỉ tạo hồ sơ. */
    public boolean createsAccount() {
        return Boolean.TRUE.equals(createAccount);
    }

    /** Q-474: không gửi trường này thì coi là không gửi tin. */
    public boolean sendsSms() {
        return Boolean.TRUE.equals(sendSms);
    }

    public StaffInput input() {
        return new StaffInput(fullName, position, specialty, startDate, phoneNumber, email, departmentId, workFloorId);
    }
}
