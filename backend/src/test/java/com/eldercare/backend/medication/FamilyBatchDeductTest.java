package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Trừ số lượng lô thuốc gia đình gửi khi ghi liều Đã dùng (D yêu cầu 2026-12-22): không âm, trả phần trừ được. */
class FamilyBatchDeductTest {

    private static FamilyMedicationBatch batchWith(String remaining) {
        FamilyMedicationBatch batch = new FamilyMedicationBatch();
        ReflectionTestUtils.setField(batch, "remainingQuantity", new BigDecimal(remaining));
        return batch;
    }

    @Test
    void deduct_subtractsDose() {
        FamilyMedicationBatch batch = batchWith("20");
        BigDecimal taken = batch.deduct(new BigDecimal("1.5"));
        assertThat(taken).isEqualByComparingTo("1.5");
        assertThat(batch.getRemainingQuantity()).isEqualByComparingTo("18.5");
    }

    @Test
    void deduct_neverGoesBelowZero_andReturnsWhatWasTaken() {
        FamilyMedicationBatch batch = batchWith("1");
        BigDecimal taken = batch.deduct(new BigDecimal("3"));
        assertThat(taken).isEqualByComparingTo("1");
        assertThat(batch.getRemainingQuantity()).isEqualByComparingTo("0");
    }
}
