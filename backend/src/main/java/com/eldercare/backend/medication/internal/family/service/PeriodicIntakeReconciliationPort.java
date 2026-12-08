package com.eldercare.backend.medication.internal.family.service;

import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.ReceiveBatchBody.ReconciliationOrderBody;

/**
 * Cổng đưa lô thuốc định kỳ / theo toa vừa tiếp nhận (luồng B hướng 1) vào phiếu đối chiếu gửi Bác sĩ duyệt.
 */
public interface PeriodicIntakeReconciliationPort {

    void attachReceivedBatchToReconciliation(
            long residentId, FamilyMedicationBatch batch, ReconciliationOrderBody order, long nurseAccountId);
}
