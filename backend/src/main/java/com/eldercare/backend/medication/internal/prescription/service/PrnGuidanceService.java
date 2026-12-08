package com.eldercare.backend.medication.internal.prescription.service;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.api.PrnGuidanceApi;
import com.eldercare.backend.medication.api.dto.PrnGuidanceView;
import com.eldercare.backend.medication.api.events.PrnGuidanceNotice;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberType;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.domain.PrnGuidanceDecision;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.persistence.PrnGuidanceDecisionRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hướng dẫn dùng thuốc khi cần theo lời gia đình (Q-504): người đại diện xem, xác nhận hoặc báo sai trên cổng; viện xem ý
 * kiến ở lịch sử dùng. Không chặn việc dùng thuốc.
 */
@Service
public class PrnGuidanceService implements PrnGuidanceApi {

    private static final List<PrescriptionStatus> OPEN =
            List.of(PrescriptionStatus.ACTIVE, PrescriptionStatus.PENDING_EFFECTIVE, PrescriptionStatus.SUSPENDED);

    private final PrescriptionRepository prescriptions;
    private final PrnGuidanceDecisionRepository decisions;
    private final MedicationRepository medications;
    private final BusinessTime businessTime;
    private final ApplicationEventPublisher events;

    public PrnGuidanceService(
            PrescriptionRepository prescriptions,
            PrnGuidanceDecisionRepository decisions,
            MedicationRepository medications,
            BusinessTime businessTime,
            ApplicationEventPublisher events) {
        this.prescriptions = prescriptions;
        this.decisions = decisions;
        this.medications = medications;
        this.businessTime = businessTime;
        this.events = events;
    }

    static boolean isFamilyGuidance(Prescription p) {
        return p.getPrescriptionType() == PrescriptionType.PRN && p.getPrescriberType() == PrescriberType.FAMILY;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PrnGuidanceView> guidance(long residentId) {
        List<Prescription> list = prescriptions.findByResidentIdAndStatusIn(residentId, OPEN).stream()
                .filter(PrnGuidanceService::isFamilyGuidance)
                .toList();
        Map<Long, PrnGuidanceDecision> byPrescription =
                decisions
                        .findByPrescriptionIdIn(
                                list.stream().map(Prescription::getId).toList())
                        .stream()
                        .collect(Collectors.toMap(PrnGuidanceDecision::getPrescriptionId, Function.identity()));
        return list.stream()
                .map(p -> {
                    PrnGuidanceDecision d = byPrescription.get(p.getId());
                    return new PrnGuidanceView(
                            p.getId(),
                            medicationName(p),
                            p.getDosage(),
                            p.getDosageUnit(),
                            p.getIndication(),
                            p.getMinIntervalMinutes(),
                            p.getMaxDosesPer24h(),
                            p.getPrescriberName(),
                            p.getPrescribedAt(),
                            p.getStatus().name(),
                            d == null ? null : d.getDecision(),
                            d == null ? null : d.getDecidedAt(),
                            d == null ? null : d.getNote());
                })
                .toList();
    }

    @Override
    @Transactional
    public void decide(long residentId, long prescriptionId, long familyMemberId, boolean agree, String note) {
        Prescription p = prescriptions
                .findById(prescriptionId)
                .filter(x -> x.getResidentId() == residentId && isFamilyGuidance(x))
                .orElseThrow(NotFoundException::new);
        if (decisions.findByPrescriptionId(prescriptionId).isPresent()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "GUIDANCE_DECISION_ALREADY_RECORDED",
                    "Hướng dẫn này đã có ý kiến của người đại diện");
        }
        String clean = note == null || note.isBlank() ? null : note.trim();
        if (!agree && clean == null) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "Báo sai hướng dẫn cần ghi điểm chưa đúng");
        }
        decisions.save(new PrnGuidanceDecision(
                prescriptionId, familyMemberId, agree ? "AGREE" : "DISPUTE", clean, businessTime.now()));
        if (!agree) {
            events.publishEvent(new PrnGuidanceNotice(
                    prescriptionId, residentId, medicationName(p), "DISPUTED", clean, businessTime.now()));
        }
    }

    /** Ý kiến của người đại diện cho màn nhân viên (lịch sử dùng thuốc khi cần). */
    @Transactional(readOnly = true)
    public Optional<PrnGuidanceDecision> decisionOf(long prescriptionId) {
        return decisions.findByPrescriptionId(prescriptionId);
    }

    /** Báo người đại diện xác nhận hướng dẫn vừa ghi (gọi khi lập đơn theo hướng dẫn gia đình). */
    public void announce(long prescriptionId) {
        prescriptions
                .findById(prescriptionId)
                .filter(PrnGuidanceService::isFamilyGuidance)
                .ifPresent(p -> events.publishEvent(new PrnGuidanceNotice(
                        p.getId(), p.getResidentId(), medicationName(p), "RECORDED", null, businessTime.now())));
    }

    private String medicationName(Prescription p) {
        if (p.getMedicationId() == null) {
            return "thuốc";
        }
        return medications
                .findById(p.getMedicationId())
                .map(m -> m.getConcentration() == null || m.getConcentration().isBlank()
                        ? m.getName()
                        : m.getName() + " " + m.getConcentration())
                .orElse("thuốc");
    }
}
