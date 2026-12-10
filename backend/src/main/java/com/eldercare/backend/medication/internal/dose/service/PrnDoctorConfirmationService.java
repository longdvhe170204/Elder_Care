package com.eldercare.backend.medication.internal.dose.service;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.internal.dose.domain.PrnAdministration;
import com.eldercare.backend.medication.internal.dose.domain.PrnDoctorConfirmation;
import com.eldercare.backend.medication.internal.dose.persistence.PrnAdministrationRepository;
import com.eldercare.backend.medication.internal.dose.persistence.PrnDoctorConfirmationRepository;
import java.time.Duration;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bác sĩ xác nhận lại lần dùng thuốc khi cần đã đồng ý (Q-512): chỉ Bác sĩ được ghi tên đồng ý xác nhận, mỗi lần dùng
 * một lần. Danh sách chờ xác nhận giới hạn 7 ngày gần nhất (giới hạn kỹ thuật của danh sách, không phải mốc nghiệp vụ).
 */
@Service
public class PrnDoctorConfirmationService {

    // Phạm vi danh sách theo hợp đồng api-006 GET /prn-administrations/awaiting-doctor-confirmation ("7 ngày gần nhất",
    // Q-512), không phải mốc
    // nghiệp vụ có tham số CFG
    private final Duration awaitingWindow = Duration.ofDays(7);

    private final PrnAdministrationRepository administrations;
    private final PrnDoctorConfirmationRepository confirmations;
    private final BusinessTime businessTime;

    public PrnDoctorConfirmationService(
            PrnAdministrationRepository administrations,
            PrnDoctorConfirmationRepository confirmations,
            BusinessTime businessTime) {
        this.administrations = administrations;
        this.confirmations = confirmations;
        this.businessTime = businessTime;
    }

    @Transactional
    public PrnDoctorConfirmation confirm(Long prescriptionId, Long prnId, String note, Long doctorId) {
        PrnAdministration administration = administrations.findById(prnId).orElseThrow(NotFoundException::new);
        if (!administration.getPrescriptionId().equals(prescriptionId)) {
            throw new NotFoundException();
        }
        if (!Objects.equals(administration.getAgreedDoctorId(), doctorId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    "NOT_AGREED_DOCTOR",
                    "Chỉ Bác sĩ đã đồng ý cho lần dùng này mới xác nhận lại (Q-512)");
        }
        if (confirmations.findByDoseResultId(prnId).isPresent()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "DOCTOR_CONFIRMATION_ALREADY_RECORDED", "Lần dùng này Bác sĩ đã xác nhận");
        }
        String clean = note == null || note.isBlank() ? null : note.trim();
        return confirmations.save(new PrnDoctorConfirmation(prnId, doctorId, clean, businessTime.now()));
    }

    /** Lần dùng Bác sĩ đã đồng ý mà chưa xác nhận lại, mới nhất trước. */
    @Transactional(readOnly = true)
    public List<PrnAdministration> awaiting(Long doctorId) {
        return administrations.findAwaitingDoctorConfirmation(
                doctorId, businessTime.now().minus(awaitingWindow));
    }

    @Transactional(readOnly = true)
    public Map<Long, PrnDoctorConfirmation> byAdministration(Collection<Long> prnIds) {
        Map<Long, PrnDoctorConfirmation> map = new HashMap<>();
        if (prnIds.isEmpty()) {
            return map;
        }
        for (PrnDoctorConfirmation c : confirmations.findByDoseResultIdIn(prnIds)) {
            map.put(c.getDoseResultId(), c);
        }
        return map;
    }
}
