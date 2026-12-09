package com.eldercare.backend.medication.internal.family.service;

import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.ReceiveBatchBody.ReconciliationOrderBody;

/**
 * Cổng đưa lô thuốc định kỳ / theo toa vừa tiếp nhận (luồng B hướng 1) vào phiếu đối chiếu gửi Bác sĩ duyệt.
 */
public interface PeriodicIntakeReconciliationPort {

    /**
     * Đưa lô theo toa vừa tiếp nhận vào phiếu đối chiếu; người cao tuổi chưa có đơn nào đang dùng thì lập đơn theo toa
     * và gắn lô ngay, không lập phiếu (Q-509). Trả mã đơn vừa lập, hoặc null khi lô vào phiếu.
     */
    Long attachReceivedBatchToReconciliation(
            long residentId, FamilyMedicationBatch batch, ReconciliationOrderBody order, long nurseAccountId);
}
