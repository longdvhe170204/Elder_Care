package com.eldercare.backend.medication.internal.reconciliation.service;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.api.events.MedicationAlertRequestedEvent;
import com.eldercare.backend.medication.api.events.ReconciliationCompleted;
import com.eldercare.backend.medication.api.events.ReconciliationNeeded;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.domain.MedicationDose;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.SuspensionReason;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.reconciliation.domain.MedicationReconciliation;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationReason;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationStatus;
import com.eldercare.backend.medication.internal.reconciliation.persistence.MedicationReconciliationRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ReconciliationDueStore;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Hạn đối chiếu thuốc (T037, research D-13; FR-034, FR-034a, FR-035, BR-M07-09): lệnh Hoàn tất tiếp nhận, Ghi nhận trở
 * về từ bệnh viện tạm dừng đơn chờ đối chiếu và đặt hạn CFG-M07-05; tới hạn mà chưa có phiếu Đã xác nhận thì yêu cầu
 * cảnh báo mức Trung bình một lần. Hệ thống không tạo phiếu, không tạo dòng (Q-306, Q-307). Liều đã Đến giờ, Trễ giữ
 * nguyên như bảng FR-021; chỉ liều Chưa đến giờ chuyển Tạm dừng.
 */
@Component
public class ReconciliationDeadlines {

    static final String ALERT_TYPE = "CHUA_DOI_CHIEU";
    static final String ESCALATED_ALERT_TYPE = "CHUA_DOI_CHIEU_QUA_8_GIO";

    private static final List<PrescriptionStatus> UNENDED =
            List.of(PrescriptionStatus.ACTIVE, PrescriptionStatus.PENDING_EFFECTIVE);
    private static final List<ReconciliationStatus> OPEN =
            List.of(ReconciliationStatus.OPEN, ReconciliationStatus.DRAFT, ReconciliationStatus.PENDING_CONFIRMATION);

    private final PrescriptionRepository prescriptions;
    private final MedicationDoseRepository doses;
    private final MedicationReconciliationRepository tickets;
    private final ReconciliationDueStore due;
    private final ParameterApi parameters;
    private final ApplicationEventPublisher events;
    private final BusinessTime time;

    /** Tầng của người cao tuổi để báo Trưởng tầng (BR-M07-29). */
    private final com.eldercare.backend.roombedallocation.api.ResidentLocationApi locations;

    public ReconciliationDeadlines(
            PrescriptionRepository prescriptions,
            MedicationDoseRepository doses,
            MedicationReconciliationRepository tickets,
            ReconciliationDueStore due,
            ParameterApi parameters,
            ApplicationEventPublisher events,
            BusinessTime time,
            com.eldercare.backend.roombedallocation.api.ResidentLocationApi locations) {
        this.locations = locations;
        this.prescriptions = prescriptions;
        this.doses = doses;
        this.tickets = tickets;
        this.due = due;
        this.parameters = parameters;
        this.events = events;
        this.time = time;
    }

    /**
     * Hoàn tất tiếp nhận (FR-034a): đã có phiếu "tiếp nhận" Đã xác nhận thì chỉ cho đơn chờ tiếp nhận Hiệu lực; chưa có thì
     * đặt hạn đối chiếu như trở về từ bệnh viện (BF-01 bước 12, Q-518 giữ phiếu "tiếp nhận").
     */
    public void completeAdmission(long residentId, Instant at) {
        // Q-520: không còn phiếu đối chiếu, không đặt hạn; y lệnh nhập lúc Đang tiếp nhận có hiệu lực tại lệnh này
        // (Q-57)
        for (Prescription p : prescriptions.findByResidentIdAndStatusIn(residentId, UNENDED)) {
            if (p.isPendingAdmission() && p.getStatus() == PrescriptionStatus.PENDING_EFFECTIVE) {
                p.activateAtAdmission(at);
                prescriptions.save(p);
            }
        }
    }

    /**
     * Q-520: trở về từ bệnh viện thì mọi y lệnh Tạm dừng tới khi nhập giấy ra viện (lệnh Nhập đơn thuốc mới) hoặc Tiếp
     * tục; không đặt hạn, không cảnh báo "chưa đối chiếu".
     */
    public void suspendForHospitalReturn(long residentId, Instant at) {
        for (Prescription p : prescriptions.findByResidentIdAndStatusIn(residentId, UNENDED)) {
            p.suspend(SuspensionReason.RECONCILIATION_PENDING);
            prescriptions.save(p);
            for (MedicationDose dose : doses.findByPrescriptionIdAndStatusIn(p.getId(), List.of(DoseStatus.UPCOMING))) {
                if (!dose.getScheduledTime().isBefore(at)) {
                    dose.suspend(time.now());
                    doses.save(dose);
                }
            }
        }
    }

    /** Tạm dừng đơn chờ đối chiếu, đặt hạn, báo người lập phiếu (FR-034). */
    public void begin(long residentId, ReconciliationReason reason, Instant at) {
        List<Prescription> unended = prescriptions.findByResidentIdAndStatusIn(residentId, UNENDED);
        // Q-517: trở về từ bệnh viện mà không còn đơn nào đang dùng thì không có gì để đối chiếu: không đặt hạn, không
        // cảnh
        // báo, không báo lập phiếu. Người mới tiếp nhận vẫn cần phiếu "tiếp nhận" (BF-01 bước 12, Q-518)
        boolean working =
                tickets.findByResidentIdAndStatusIn(residentId, OPEN).iterator().hasNext();
        if (reason == ReconciliationReason.HOSPITAL_RETURN && unended.isEmpty() && !working) {
            return;
        }
        Instant dueAt = at.plus(parameters.read(ParameterCode.CFG_M07_05).asDuration());
        for (Prescription p : unended) {
            p.suspend(SuspensionReason.RECONCILIATION_PENDING);
            prescriptions.save(p);
            for (MedicationDose dose : doses.findByPrescriptionIdAndStatusIn(p.getId(), List.of(DoseStatus.UPCOMING))) {
                if (!dose.getScheduledTime().isBefore(at)) {
                    dose.suspend(time.now());
                    doses.save(dose);
                }
            }
        }
        due.start(residentId, dueAt, reason.name());
        for (MedicationReconciliation ticket : tickets.findByResidentIdAndStatusIn(residentId, OPEN)) {
            ticket.assignDeadline(dueAt);
            tickets.save(ticket);
        }
        events.publishEvent(new ReconciliationNeeded(residentId, reason.name(), at));
    }

    /** Hạn CFG-M07-05 tính từ lệnh Hoàn tất tiếp nhận hoặc Ghi nhận trở về; trống khi chưa có lệnh (FR-034a). */
    public Optional<Instant> currentDeadline(long residentId) {
        return due.dueAt(residentId);
    }

    /** Phiếu được xác nhận: gỡ hạn, liều Tạm dừng của đơn đã Hiệu lực lại quay về lịch (FR-021, FR-036). */
    public void complete(long residentId) {
        Instant now = time.now();
        due.clear(residentId);
        events.publishEvent(new ReconciliationCompleted(residentId, now));
        for (Prescription p :
                prescriptions.findByResidentIdAndStatusIn(residentId, List.of(PrescriptionStatus.ACTIVE))) {
            for (MedicationDose dose :
                    doses.findByPrescriptionIdAndStatusIn(p.getId(), List.of(DoseStatus.SUSPENDED))) {
                if (dose.getEndedAt() == null && dose.getWindowTo().isAfter(now)) {
                    dose.resumeFromSuspension(now);
                    doses.save(dose);
                }
            }
        }
    }

    /** Việc theo phút (BR-M07-09): tới hạn chưa đối chiếu thì cảnh báo một lần và đặt quá hạn của phiếu mở. */
    public void warnOverdue(Instant now) {
        for (long residentId : due.overdueResidentIds(now)) {
            for (MedicationReconciliation ticket : tickets.findByResidentIdAndStatusIn(residentId, OPEN)) {
                ticket.markOverdue(now);
                tickets.save(ticket);
            }
            events.publishEvent(new MedicationAlertRequestedEvent(
                    ALERT_TYPE,
                    "TRUNG_BINH",
                    residentId,
                    "resident:" + residentId,
                    ALERT_TYPE + ":" + residentId + ":" + now.toEpochMilli(),
                    now,
                    List.of()));
            due.markWarned(residentId, now);
        }
        escalate(now);
    }

    /**
     * Quá CFG-M07-10 (8 giờ) kể từ lúc bắt đầu mà phiếu chưa được xác nhận thì báo thêm Trưởng tầng, Quản lý viện; mức giữ
     * Trung bình vì hệ thống chỉ có ba mức độ (BR-M07-29, Q-431).
     */
    private void escalate(Instant now) {
        var extra = parameters
                .read(ParameterCode.CFG_M07_10)
                .asDuration()
                .minus(parameters.read(ParameterCode.CFG_M07_05).asDuration());
        if (extra.isNegative()) {
            extra = java.time.Duration.ZERO;
        }
        for (MedicationReconciliation ticket : tickets.findNeedingEscalation(now.minus(extra))) {
            ticket.markEscalated(now);
            tickets.save(ticket);
            Long floorId = locations == null
                    ? null
                    : locations
                            .at(ticket.getResidentId(), now)
                            .map(location -> location.floorId())
                            .orElse(null);
            events.publishEvent(new com.eldercare.backend.medication.api.events.ReconciliationEscalated(
                    ticket.getId(), ticket.getResidentId(), floorId, now));
            events.publishEvent(new MedicationAlertRequestedEvent(
                    ESCALATED_ALERT_TYPE,
                    "TRUNG_BINH",
                    ticket.getResidentId(),
                    "resident:" + ticket.getResidentId(),
                    ESCALATED_ALERT_TYPE + ":" + ticket.getId(),
                    now,
                    List.of()));
        }
    }
}
