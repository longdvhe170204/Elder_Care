package com.eldercare.backend.medication.internal.family.persistence;

import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchStatus;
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

    @Query("select distinct e.residentId from FamilyMedicationBatch e where e.status in :statuses")
    List<Long> residentIdsWithStatusIn(@Param("statuses") List<FamilyMedicationBatchStatus> statuses);
}
