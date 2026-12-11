package com.eldercare.backend.medication.internal.family.service;

import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.ReceiveBatchBody.ReconciliationOrderBody;

/**
 * Cổng đưa lô thuốc định kỳ / theo toa vừa tiếp nhận (luồng B hướng 1) vào phiếu đối chiếu gửi Bác sĩ duyệt.
 */
public interface PeriodicIntakeReconciliationPort {

    /**
     * Đưa lô theo toa vừa tiếp nhận vào phiếu đối chiếu gửi Bác sĩ, kể cả khi người cao tuổi chưa có đơn nào đang dùng
     * (Q-519 thay ngoại lệ Q-517).
     */
    void attachReceivedBatchToReconciliation(
            long residentId, FamilyMedicationBatch batch, ReconciliationOrderBody order, long nurseAccountId);
}
