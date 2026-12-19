package com.eldercare.backend.medication.internal.family.persistence;

import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchStatus;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface FamilyMedicationBatchRepository extends JpaRepository<FamilyMedicationBatch, Long> {
    List<FamilyMedicationBatch> findByResidentId(Long residentId);

    List<FamilyMedicationBatch> findByResidentIdAndStatus(Long residentId, FamilyMedicationBatchStatus status);

    List<FamilyMedicationBatch> findByResidentIdAndStatusIn(
            Long residentId, List<FamilyMedicationBatchStatus> statuses);

    List<FamilyMedicationBatch> findByResidentIdAndMedicationIdAndStatus(
            Long residentId, Long medicationId, FamilyMedicationBatchStatus status);

    /** Lô còn trong viện có hạn dùng tới ngày cho trước (Q-560; qua hạn thì Chỉ giữ hộ, bảng trạng thái mục 11). */
    List<FamilyMedicationBatch> findByStatusInAndExpiryDateLessThanEqual(
            List<FamilyMedicationBatchStatus> statuses, LocalDate expiryDate);

    @Query("select distinct e.residentId from FamilyMedicationBatch e where e.status in :statuses")
    List<Long> residentIdsWithStatusIn(@Param("statuses") List<FamilyMedicationBatchStatus> statuses);
}
