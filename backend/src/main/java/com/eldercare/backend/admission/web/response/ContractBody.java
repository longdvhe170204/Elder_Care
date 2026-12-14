package com.eldercare.backend.admission.web.response;

import com.eldercare.backend.administration.account.api.FieldGroup;
import com.eldercare.backend.administration.account.api.VisibilityTarget;
import com.eldercare.backend.administration.account.api.dto.InfoGroup;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.admission.api.dto.ContractStatus;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent;
import com.eldercare.backend.admission.internal.contract.service.ContractService;
import com.eldercare.backend.admission.web.request.ContractInputBody.ArrivalLineBody;
import com.eldercare.backend.admission.web.request.ContractInputBody.FeeBillingPeriod;
import com.eldercare.backend.admission.web.request.ContractInputBody.ServiceLineBody;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Hợp đồng (contracts/api-004.yaml, schema {@code Contract}; FR-019, FR-028). Nội dung tài chính (đơn giá, khoản cọc) thuộc
 * nhóm {@code FINANCE}: 002 bỏ khỏi phản hồi khi người xem không được xem và ghi tên vào {@code
 * hiddenFields}. {@code target} chỉ để xét phạm vi, không ra ngoài.
 */
@Schema(name = "Contract")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ContractBody(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long residentId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ResidenceType residenceType,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate startDate,
        LocalDate endDate,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) CareLevel careLevel,
        Long roomTypeId,
        Long bedId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) FeeBillingPeriod residencyFeeBillingPeriod,
        @FieldGroup(InfoGroup.FINANCE) List<ServiceLineBody> services,
        @FieldGroup(InfoGroup.FINANCE) Boolean noDepositRequired,
        @FieldGroup(InfoGroup.FINANCE) Long depositAmount,
        String bedHoldPolicy,
        List<ArrivalLineBody> arrivalSchedule,
        String terminationCondition,
        long id,
        String contractNumber,
        ContractStatus status,
        LocalDate currentEndDate,
        boolean awaitingTermsApproval,
        LocalDate overdueSince,
        LocalDate signedDate,

        @Schema(description = "Bản scan hợp đồng đã ký; tải qua /files/{id} khi được xem hợp đồng")
        Long scanFileId,

        String terminationReason,
        List<String> hiddenFields,
        List<String> allowedCommands,
        /** Loại lưu trú theo phiên bản đang hiệu lực hôm nay (sau phụ lục); trống khi chưa ký (kiểm thử BF-08 2026-12-14) */
        ResidenceType currentResidenceType,
        /** Mức chăm sóc theo phiên bản đang hiệu lực hôm nay */
        CareLevel currentCareLevel,
        @JsonIgnore @Schema(hidden = true) Target target)
        implements VisibilityTarget {

    public static ContractBody of(Contract contract) {
        ContractContent c = contract.content();
        return new ContractBody(
                contract.residentId(),
                c.residenceType(),
                c.startDate(),
                c.endDate(),
                c.careLevel(),
                c.roomTypeId(),
                c.bedId(),
                FeeBillingPeriod.valueOf(c.residencyFeeBillingPeriod().name()),
                services(c),
                c.noDepositRequired(),
                money(c.depositAmount()),
                c.bedHoldPolicy(),
                schedule(c),
                c.terminationCondition(),
                contract.id(),
                contract.contractNumber(),
                contract.status(),
                contract.currentEndDate(),
                contract.awaitingTermsApproval(),
                contract.overdueSince(),
                contract.signedDate(),
                contract.scanFileId(),
                contract.terminationReason(),
                List.of(),
                allowedCommands(contract),
                null,
                null,
                ContractService.target(contract.id(), contract.residentId()));
    }

    /** Bản kèm loại lưu trú, mức chăm sóc hiện hành (phiên bản sau phụ lục); bản gốc giữ nguyên ở các trường khác. */
    public ContractBody withCurrent(ResidenceType residenceType, CareLevel careLevel) {
        return new ContractBody(
                residentId,
                this.residenceType,
                startDate,
                endDate,
                this.careLevel,
                roomTypeId,
                bedId,
                residencyFeeBillingPeriod,
                services,
                noDepositRequired,
                depositAmount,
                bedHoldPolicy,
                arrivalSchedule,
                terminationCondition,
                id,
                contractNumber,
                status,
                currentEndDate,
                awaitingTermsApproval,
                overdueSince,
                signedDate,
                scanFileId,
                terminationReason,
                hiddenFields,
                allowedCommands,
                residenceType,
                careLevel,
                target);
    }

    /** Lệnh còn dùng được theo trạng thái (quyền của người dùng do từng lệnh kiểm). */
    static List<String> allowedCommands(Contract contract) {
        return switch (contract.status()) {
            case DRAFT ->
                contract.awaitingTermsApproval()
                        ? List.of("cancel")
                        : List.of("update", "submit-terms-for-approval", "record-signed", "cancel");
            default -> List.of();
        };
    }

    static List<ServiceLineBody> services(ContractContent c) {
        return c.services().stream()
                .map(line -> new ServiceLineBody(
                        line.serviceId(), line.inPackage(), line.quantity(), money(line.customUnitPrice())))
                .toList();
    }

    static List<ArrivalLineBody> schedule(ContractContent c) {
        return c.arrivalSchedule().stream()
                .map(line -> new ArrivalLineBody(
                        line.dayOfWeek(),
                        line.date(),
                        line.arrivalTime().toString(),
                        line.departureTime().toString()))
                .toList();
    }

    static Long money(BigDecimal amount) {
        return amount == null ? null : amount.longValueExact();
    }

    @Override
    @JsonIgnore
    public Target visibilityTarget() {
        return target;
    }
}
