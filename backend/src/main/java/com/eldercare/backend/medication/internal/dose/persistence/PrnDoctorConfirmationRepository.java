package com.eldercare.backend.medication.internal.dose.persistence;

import com.eldercare.backend.medication.internal.dose.domain.PrnDoctorConfirmation;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrnDoctorConfirmationRepository extends JpaRepository<PrnDoctorConfirmation, Long> {

    Optional<PrnDoctorConfirmation> findByDoseResultId(Long doseResultId);

    List<PrnDoctorConfirmation> findByDoseResultIdIn(Collection<Long> doseResultIds);
}
