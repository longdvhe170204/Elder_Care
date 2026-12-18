package com.eldercare.backend.admission.internal.contract.service;

import com.eldercare.backend.admission.internal.contract.domain.ContractContent;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent.ArrivalLine;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent.ServiceLine;
import com.eldercare.backend.admission.internal.domain.DayCareRule;
import com.eldercare.backend.admission.internal.domain.ResidencyFeeBillingPeriods;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;

/**
 * Kiểm tra nội dung hợp đồng khi lập và sửa (FR-019, Q-286; hàm thuần): sai thì 422. Kiểm dịch vụ có tồn tại
 * thuộc dịch vụ, không ở đây.
 */
final class ContractRules {

    private ContractRules() {}

    static void validate(ContractContent content) {
        DayCareRule.validate(content.residenceType(), content.careLevel());
        if (content.residenceType() == ResidenceType.SHORT_TERM_RESIDENTIAL && content.endDate() == null) {
            throw new InvalidValueException("endDate là bắt buộc với nội trú ngắn ngày (FR-019)");
        }
        if (content.residencyFeeBillingPeriod() != null
                && !ResidencyFeeBillingPeriods.isAllowed(
                        content.residenceType(), content.residencyFeeBillingPeriod())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    ResidencyFeeBillingPeriods.NOT_ALLOWED,
                    ResidencyFeeBillingPeriods.message(content.residenceType(), content.residencyFeeBillingPeriod()));
        }
        if (content.endDate() != null && content.endDate().isBefore(content.startDate())) {
            throw new InvalidValueException("endDate không được sớm hơn startDate");
        }
        if (content.noDepositRequired() && content.depositAmount() != null) {
            throw new InvalidValueException("Không thể vừa không yêu cầu đặt cọc vừa có khoản cần đặt cọc (FR-030)");
        }
        if (content.depositAmount() != null && content.depositAmount().signum() < 0) {
            throw new InvalidValueException("depositAmount không được âm");
        }
        services(content.services());
        arrival(content);
    }

    private static void services(List<ServiceLine> lines) {
        Set<Long> seen = new HashSet<>();
        for (ServiceLine line : lines) {
            if (!seen.add(line.serviceId())) {
                throw new InvalidValueException("Dịch vụ " + line.serviceId() + " xuất hiện hai lần");
            }
            if (line.quantity().signum() <= 0) {
                throw new InvalidValueException("quantity của dịch vụ " + line.serviceId() + " phải lớn hơn 0");
            }
            if (line.customUnitPrice() != null && line.customUnitPrice().signum() < 0) {
                throw new InvalidValueException("customUnitPrice của dịch vụ " + line.serviceId() + " không được âm");
            }
        }
    }

    private static void arrival(ContractContent content) {
        if (!content.arrivalSchedule().isEmpty() && content.residenceType() != ResidenceType.DAY_CARE) {
            throw new InvalidValueException("Lịch đến chỉ áp dụng cho bán trú (FR-019)");
        }
        for (ArrivalLine line : content.arrivalSchedule()) {
            if ((line.dayOfWeek() == null) == (line.date() == null)) {
                throw new InvalidValueException("Mỗi lịch đến cần đúng một trong dayOfWeek hoặc date");
            }
            if (line.dayOfWeek() != null && (line.dayOfWeek() < 1 || line.dayOfWeek() > 7)) {
                throw new InvalidValueException("dayOfWeek phải từ 1 đến 7");
            }
            if (!line.departureTime().isAfter(line.arrivalTime())) {
                throw new InvalidValueException("Giờ về phải sau giờ đến trong cùng một ngày, không qua 00:00 (Q-286)");
            }
        }
    }
}
