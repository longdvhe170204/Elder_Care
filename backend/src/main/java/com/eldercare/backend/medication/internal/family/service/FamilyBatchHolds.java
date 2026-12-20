package com.eldercare.backend.medication.internal.family.service;

import com.eldercare.backend.medication.api.events.FamilyMedicationBatchExpiring;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchStatus;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationPrescription;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationBatchRepository;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationPrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Việc của hệ thống trên lô thuốc gia đình gửi (nghiep-vu mục 11, bảng trạng thái thuốc gia đình gửi): lô Được sử dụng
 * chuyển Chỉ giữ hộ khi đơn gắn chuyển Đã ngừng hoặc Hết hạn mà không còn đơn mở nào dùng lô, hoặc khi qua ngày hạn
 * dùng; nhắc Điều dưỡng lô sắp hết hạn dùng (Q-560).
 */
@Component
public class FamilyBatchHolds {

    static final String PRESCRIPTION_ENDED = "Đơn đã ngừng hoặc hết hạn, không có đơn thay thế cùng thuốc";
    static final String EXPIRED = "Qua ngày hạn dùng";
    private static final List<PrescriptionStatus> OPEN =
            List.of(PrescriptionStatus.ACTIVE, PrescriptionStatus.PENDING_EFFECTIVE, PrescriptionStatus.SUSPENDED);
    /** Lô còn trong viện (chưa hoàn trả, hủy, dùng hết). */
    private static final List<FamilyMedicationBatchStatus> IN_FACILITY = List.of(
            FamilyMedicationBatchStatus.PENDING_RECONCILIATION,
            FamilyMedicationBatchStatus.IN_USE,
            FamilyMedicationBatchStatus.HOLD_ONLY);

    private final FamilyMedicationBatchRepository batches;
    private final FamilyMedicationPrescriptionRepository links;
    private final PrescriptionRepository prescriptions;
    private final MedicationRepository medications;
    private final ApplicationEventPublisher events;

    public FamilyBatchHolds(
            FamilyMedicationBatchRepository batches,
            FamilyMedicationPrescriptionRepository links,
            PrescriptionRepository prescriptions,
            MedicationRepository medications,
            ApplicationEventPublisher events) {
        this.batches = batches;
        this.links = links;
        this.prescriptions = prescriptions;
        this.medications = medications;
        this.events = events;
    }

    /** Đơn vừa chuyển Đã ngừng hoặc Hết hạn: lô đang dùng của đơn không còn đơn mở nào khác thì Chỉ giữ hộ. */
    public void prescriptionEnded(long prescriptionId, Instant now) {
        for (FamilyMedicationPrescription link : links.findByPrescriptionIdAndBoundToIsNull(prescriptionId)) {
            FamilyMedicationBatch batch = batches.findById(link.getBatchId()).orElse(null);
            if (batch == null
                    || batch.getStatus() != FamilyMedicationBatchStatus.IN_USE
                    || usedByAnotherOpenPrescription(batch.getId(), prescriptionId)) {
                continue;
            }
            batch.markHoldOnly(PRESCRIPTION_ENDED, now);
            batches.save(batch);
        }
    }

    /**
     * Việc hằng ngày: lô Được sử dụng đã qua ngày hạn dùng thì Chỉ giữ hộ; lô còn trong viện có hạn dùng trong
     * {@code warnDays} ngày tới thì nhắc Điều dưỡng (mỗi lô một lần, khóa thông báo theo lô).
     */
    public void daily(LocalDate today, long warnDays, Instant now) {
        for (FamilyMedicationBatch batch :
                batches.findByStatusInAndExpiryDateLessThanEqual(IN_FACILITY, today.plusDays(warnDays))) {
            if (batch.getExpiryDate().isBefore(today)) {
                if (batch.getStatus() == FamilyMedicationBatchStatus.IN_USE) {
                    batch.markHoldOnly(EXPIRED, now);
                    batches.save(batch);
                }
                continue;
            }
            events.publishEvent(new FamilyMedicationBatchExpiring(
                    batch.getId(), batch.getResidentId(), nameOf(batch), batch.getExpiryDate(), now));
        }
    }

    private boolean usedByAnotherOpenPrescription(Long batchId, long endedId) {
        return links.findByBatchIdAndBoundToIsNull(batchId).stream()
                .filter(l -> !Objects.equals(l.getPrescriptionId(), endedId))
                .map(l -> prescriptions.findById(l.getPrescriptionId()).orElse(null))
                .anyMatch(p -> p != null && OPEN.contains(p.getStatus()));
    }

    private String nameOf(FamilyMedicationBatch batch) {
        if (batch.getMedicationId() != null) {
            var med = medications.findById(batch.getMedicationId()).orElse(null);
            if (med != null) {
                return med.getName() + " " + med.getConcentration();
            }
        }
        return batch.getCustomName() != null ? batch.getCustomName() : "";
    }
}
