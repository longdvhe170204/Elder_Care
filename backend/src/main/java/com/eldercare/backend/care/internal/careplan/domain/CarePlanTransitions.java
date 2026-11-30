package com.eldercare.backend.care.internal.careplan.domain;

import com.eldercare.backend.care.api.dto.CarePlanStatus;
import com.eldercare.backend.common.error.BusinessException;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.http.HttpStatus;

/**
 * FR-003 (sửa Q-475): bảng chuyển thuần; quyền, lý do và điều kiện nội dung do lệnh kiểm riêng. Bỏ bước duyệt: Bác sĩ
 * Ban hành bản Nháp, trạng thái và ngày hiệu lực đặt theo {@link #issuedStatus}, {@link #effectiveFromOnIssue}.
 */
public final class CarePlanTransitions {
    private CarePlanTransitions() {}

    private static final Map<String, Map<CarePlanStatus, CarePlanStatus>> TRANSITIONS = Map.of(
            "ISSUE", Map.of(CarePlanStatus.DRAFT, CarePlanStatus.PENDING_EFFECT),
            "CANCEL", Map.of(CarePlanStatus.DRAFT, CarePlanStatus.CANCELLED));

    public static CarePlanStatus next(CarePlanStatus status, String command) {
        var target = TRANSITIONS.getOrDefault(command, Map.of()).get(status);
        if (target == null)
            throw new BusinessException(HttpStatus.CONFLICT, "REVISION_LOCKED", "Trạng thái không cho phép lệnh này");
        return target;
    }

    /** Ban hành: chưa có kế hoạch Hiệu lực thì hiệu lực ngay, đã có thì chờ tới ngày mai (Q-475). */
    public static CarePlanStatus issuedStatus(boolean hasEffective) {
        return hasEffective ? CarePlanStatus.PENDING_EFFECT : CarePlanStatus.EFFECTIVE;
    }

    public static LocalDate effectiveFromOnIssue(boolean hasEffective, LocalDate today) {
        return hasEffective ? today.plusDays(1) : today;
    }
}
