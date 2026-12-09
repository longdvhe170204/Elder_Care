package com.eldercare.backend.medication.internal.prescription.persistence;

import com.eldercare.backend.medication.internal.prescription.domain.PrnGuidanceDecision;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrnGuidanceDecisionRepository extends JpaRepository<PrnGuidanceDecision, Long> {

    Optional<PrnGuidanceDecision> findByPrescriptionId(Long prescriptionId);

    List<PrnGuidanceDecision> findByPrescriptionIdIn(Collection<Long> prescriptionIds);
}
