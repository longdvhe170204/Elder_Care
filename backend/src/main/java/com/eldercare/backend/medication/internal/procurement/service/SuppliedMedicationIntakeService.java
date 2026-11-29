package com.eldercare.backend.medication.internal.procurement.service;

import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.medication.api.ProcurementIntakeApi;
import com.eldercare.backend.medication.api.dto.IntakeResultView;
import com.eldercare.backend.medication.internal.procurement.domain.SuppliedMedicationIntake;
import com.eldercare.backend.medication.internal.procurement.domain.SuppliedMedicationIntake.IntakeResult;
import com.eldercare.backend.medication.internal.procurement.persistence.SuppliedMedicationIntakeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lần tiếp nhận thuốc cung ứng (FR-054, FR-055, BR-M07-24, BR-M11-17): gắn một dòng của yêu cầu mua sắm loại "thuốc" đã
 * ghi đã mua; không tạo tồn kho, không tính phí, không đổi đơn hay liều. Một dòng có nhiều lần tiếp nhận (giao bù).
 */
@Service
public class SuppliedMedicationIntakeService implements ProcurementIntakeApi {

    static final String ENTITY_TYPE = "M07.SUPPLIED_MEDICATION_INTAKE";

    /** Thân lệnh ghi (api-006 {@code NewSuppliedMedicationIntake}). */
    public record RecordIntake(
            long requestLineId,
            String concentration,
            String dosageForm,
            BigDecimal receivedQuantity,
            String unit,
            LocalDate expiryDate,
            String condition,
            IntakeResult result,
            String discrepancy,
            String reason,
            String delivererName) {}

    private final SuppliedMedicationIntakeRepository intakes;

    public SuppliedMedicationIntakeService(SuppliedMedicationIntakeRepository intakes) {
        this.intakes = intakes;
    }

    /** Viện không cấp thuốc (Q-461): không còn dòng yêu cầu mua sắm thuốc để tiếp nhận. */
    @Transactional(readOnly = true)
    public Target targetOfLine(long requestLineId) {
        throw facilitySupplyDisabled();
    }

    @RequiresPermission(function = Function.MEDICATION_RECEIPT, operation = Operation.CREATE)
    @Transactional
    public SuppliedMedicationIntake record(Target target, RecordIntake command) {
        // Không còn lần tiếp nhận thuốc cung ứng mới, chỉ giữ dữ liệu cũ để xem (Q-461)
        throw facilitySupplyDisabled();
    }

    private static BusinessException facilitySupplyDisabled() {
        return new BusinessException(
                HttpStatus.CONFLICT,
                "FACILITY_SUPPLY_DISABLED",
                "Viện không cấp thuốc: thuốc do gia đình gửi, tiếp nhận ở mục thuốc gia đình gửi (Q-461)");
    }

    /** Đối tượng kiểm quyền khi xem: người cao tuổi của các lần tiếp nhận; chưa có lần nào thì không có dữ liệu để lộ. */
    @Transactional(readOnly = true)
    public List<SuppliedMedicationIntake> intakesOf(long purchaseRequestId) {
        return intakes.findByProcurementRequestId(purchaseRequestId);
    }

    @RequiresPermission(function = Function.MEDICATION_RECEIPT, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public List<SuppliedMedicationIntake> list(Target target, long purchaseRequestId) {
        return intakes.findByProcurementRequestId(purchaseRequestId);
    }

    public static Target residentTarget(long residentId) {
        return new Target(ENTITY_TYPE, null, residentId, null);
    }

    /** 019 tính "Đã nhận" (mọi dòng có ít nhất một lần Đạt) từ kết quả này (module-interfaces mục 1.8a). */
    @Override
    @Transactional(readOnly = true)
    public List<IntakeResultView> byProcurementRequest(long procurementRequestId) {
        return intakes.findByProcurementRequestId(procurementRequestId).stream()
                .map(i -> new IntakeResultView(
                        i.getId(),
                        i.getProcurementLineId(),
                        i.getMedicationName(),
                        i.getQuantityReceived(),
                        i.getIntakeResult() == IntakeResult.PASSED,
                        i.getDiscrepancy(),
                        i.getReceivedAt()))
                .toList();
    }
}
