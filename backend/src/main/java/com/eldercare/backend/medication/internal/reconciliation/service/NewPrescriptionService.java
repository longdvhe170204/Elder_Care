package com.eldercare.backend.medication.internal.reconciliation.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.file.FileApi;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.dose.domain.DoseCancellationReason;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.domain.MedicationDose;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.family.domain.DelivererType;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchStatus;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationPrescription;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationBatchRepository;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationPrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionIssueResponse;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionResponse;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.domain.TerminationReason;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionService;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ResidentMedicationLock;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Q-520: nhập đơn thuốc mới thay cho phiếu đối chiếu. Viện chép đúng đơn của nơi kê bên ngoài: mọi y lệnh theo đơn cũ
 * ngừng, y lệnh dùng khi cần theo dặn gia đình giữ hoặc ngừng theo ý kiến bác sĩ khám ghi trên danh sách thuốc mang
 * đi khám, y lệnh mới dùng từ lúc lưu (hồ sơ Đang tiếp nhận thì chờ Hoàn tất tiếp nhận, Q-57). Lô cũ cùng thuốc, cùng
 * hàm lượng chuyển sang y lệnh mới; lô của thuốc bị ngừng chuyển Chỉ giữ hộ để hoàn trả. Không kiểm 8 tiêu chí.
 */
@Service
public class NewPrescriptionService {

    private static final List<PrescriptionStatus> OPEN_ORDERS =
            List.of(PrescriptionStatus.ACTIVE, PrescriptionStatus.SUSPENDED, PrescriptionStatus.PENDING_EFFECTIVE);

    /** Một dòng thuốc của đơn: nội dung y lệnh và lô thuốc kèm theo (không bắt buộc). */
    public record Line(CreatePrescriptionBody prescription, BigDecimal quantity, String unit, LocalDate expiryDate) {}

    /** Ý kiến bác sĩ khám cho y lệnh dùng khi cần đang dùng: giữ hay ngừng. */
    public record PrnDecision(long prescriptionId, boolean keep) {}

    private final PrescriptionService prescriptions;
    private final PrescriptionRepository prescriptionRepo;
    private final MedicationDoseRepository doseRepo;
    private final FamilyMedicationBatchRepository batchRepo;
    private final FamilyMedicationPrescriptionRepository linkRepo;
    private final MedicationRepository medicationRepo;
    private final ResidentMedicationLock lock;
    private final ResidentApi residents;
    private final ReconciliationDeadlines deadlines;
    private final BusinessTime time;
    private final CurrentUser currentUser;
    private final PermissionApi permissions;
    private final FileApi files;

    public NewPrescriptionService(
            PrescriptionService prescriptions,
            PrescriptionRepository prescriptionRepo,
            MedicationDoseRepository doseRepo,
            FamilyMedicationBatchRepository batchRepo,
            FamilyMedicationPrescriptionRepository linkRepo,
            MedicationRepository medicationRepo,
            ResidentMedicationLock lock,
            ResidentApi residents,
            ReconciliationDeadlines deadlines,
            BusinessTime time,
            CurrentUser currentUser,
            PermissionApi permissions,
            FileApi files) {
        this.prescriptions = prescriptions;
        this.prescriptionRepo = prescriptionRepo;
        this.doseRepo = doseRepo;
        this.batchRepo = batchRepo;
        this.linkRepo = linkRepo;
        this.medicationRepo = medicationRepo;
        this.lock = lock;
        this.residents = residents;
        this.deadlines = deadlines;
        this.time = time;
        this.currentUser = currentUser;
        this.permissions = permissions;
        this.files = files;
    }

    /** Bác sĩ hoặc Điều dưỡng có quyền nhận thuốc, nhập đơn (Function MEDICATION_RECONCILIATION). */
    private void requireRecorder() {
        boolean clinical =
                currentUser.roles().contains(Role.DOCTOR) || currentUser.roles().contains(Role.NURSING_STAFF);
        var granted = permissions.permissions(currentUser);
        boolean allowed = granted.contains(new PermissionKey(Function.MEDICATION_RECONCILIATION, Operation.CREATE))
                || granted.contains(new PermissionKey(Function.MEDICATION_RECONCILIATION, Operation.CONFIRM));
        if (!clinical || !allowed) {
            throw new PermissionDeniedException(
                    "PERMISSION_DENIED",
                    "Chỉ Bác sĩ, Điều dưỡng được nhập đơn thuốc mới",
                    Map.of("failedLayer", "ROLE"));
        }
    }

    @Transactional
    public List<PrescriptionResponse> apply(
            long residentId, List<Line> lines, List<PrnDecision> prnDecisions, long recorderId) {
        if (lines == null || lines.isEmpty()) {
            throw invalid("ITEMS_REQUIRED", "Đơn thuốc phải có ít nhất một thuốc");
        }
        requireRecorder();
        lock.lock(residentId);
        Instant now = time.now();
        boolean admission = residents.status(residentId) == ResidentStatus.ADMISSION_IN_PROGRESS;

        List<Prescription> open = prescriptionRepo.findByResidentIdAndStatusIn(residentId, OPEN_ORDERS);
        Map<Long, Boolean> keepPrn = new HashMap<>();
        if (prnDecisions != null) {
            prnDecisions.forEach(d -> keepPrn.put(d.prescriptionId(), d.keep()));
        }
        List<Prescription> stopped = new ArrayList<>();
        for (Prescription p : open) {
            if (p.getPrescriptionType() == PrescriptionType.PRN) {
                Boolean keep = keepPrn.get(p.getId());
                if (keep == null) {
                    throw invalid(
                            "PRN_DECISION_REQUIRED",
                            "Chọn Tiếp tục hoặc Ngừng cho thuốc dùng khi cần theo danh sách bác sĩ khám (Q-520)");
                }
                if (keep) {
                    continue;
                }
            }
            stopped.add(p);
        }

        // Ngừng trước để y lệnh mới không báo trùng hoạt chất oan với chính y lệnh sắp ngừng (BR-M07-06)
        for (Prescription p : stopped) {
            p.discontinue(
                    p.getPrescriptionType() == PrescriptionType.PRN
                            ? TerminationReason.DISCONTINUED
                            : TerminationReason.REPLACED);
            prescriptionRepo.save(p);
            for (MedicationDose d : doseRepo.findByPrescriptionIdAndStatusIn(
                    p.getId(), List.of(DoseStatus.UPCOMING, DoseStatus.DUE, DoseStatus.LATE, DoseStatus.SUSPENDED))) {
                d.cancel(DoseCancellationReason.DISCONTINUED, now);
                doseRepo.save(d);
            }
        }

        List<PrescriptionResponse> created = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            CreatePrescriptionBody body = line.prescription();
            if (body == null) {
                throw invalid("ITEMS_REQUIRED", "Dòng " + (i + 1) + ": thiếu nội dung thuốc");
            }
            body.setStartedAt(now);
            body.setPendingAdmission(admission);
            if (body.getMedicationSource() == null || body.getMedicationSource().isBlank()) {
                body.setMedicationSource("FAMILY_SENT");
            }
            created.add(createLine(residentId, body, recorderId, i + 1));
        }

        attachDocument(lines, created);
        moveOldBatches(stopped, created, now);
        for (int i = 0; i < lines.size(); i++) {
            receiveBatch(residentId, lines.get(i), created.get(i), recorderId, now);
        }

        // Gỡ hạn, cảnh báo "chưa đối chiếu" còn sót từ luồng cũ; liều Tạm dừng của y lệnh còn dùng quay về lịch
        deadlines.complete(residentId);
        return created;
    }

    private PrescriptionResponse createLine(long residentId, CreatePrescriptionBody body, long recorderId, int lineNo) {
        try {
            return prescriptions.createForNewPrescription(residentId, body, recorderId);
        } catch (BusinessException ex) {
            if ("ISSUES_REQUIRE_CONFIRMATION".equals(ex.errorCode())
                    && ex.properties().get("issues") instanceof List<?> issues) {
                List<PrescriptionIssueResponse> withLine = issues.stream()
                        .filter(PrescriptionIssueResponse.class::isInstance)
                        .map(PrescriptionIssueResponse.class::cast)
                        .map(x -> x.lineNumber() != null
                                ? x
                                : new PrescriptionIssueResponse(
                                        x.issueCode(),
                                        x.issueType(),
                                        x.activeIngredient(),
                                        x.duplicatePrescriptionId(),
                                        x.allergyItemId(),
                                        x.severity(),
                                        x.manualReviewRequired(),
                                        lineNo))
                        .toList();
                throw new BusinessException(ex.status(), ex.errorCode(), ex.getMessage(), Map.of("issues", withLine));
            }
            throw ex;
        }
    }

    /** Lô đang dùng của y lệnh vừa ngừng: cùng thuốc, cùng hàm lượng với y lệnh mới thì chuyển sang, còn lại Chỉ giữ hộ. */
    private void moveOldBatches(List<Prescription> stopped, List<PrescriptionResponse> created, Instant now) {
        for (Prescription old : stopped) {
            for (FamilyMedicationPrescription link : linkRepo.findByPrescriptionIdAndBoundToIsNull(old.getId())) {
                FamilyMedicationBatch batch =
                        batchRepo.findById(link.getBatchId()).orElse(null);
                if (batch == null || batch.getStatus() != FamilyMedicationBatchStatus.IN_USE) {
                    continue;
                }
                PrescriptionResponse target = created.stream()
                        .filter(c -> Objects.equals(c.medicationId(), batch.getMedicationId())
                                && sameConcentration(batch.getCustomConcentration(), c.medicationId()))
                        .findFirst()
                        .orElse(null);
                if (target != null) {
                    linkIfAbsent(batch.getId(), target.id(), now);
                } else if (!stillUsedByOpenOrder(batch.getId(), old.getId())) {
                    batch.markHoldOnly("Y lệnh đã ngừng do có đơn mới: hoàn trả gia đình (Q-520)", now);
                    batchRepo.save(batch);
                }
            }
        }
    }

    private boolean stillUsedByOpenOrder(long batchId, long stoppedOrderId) {
        return linkRepo.findByBatchIdAndBoundToIsNull(batchId).stream()
                .filter(l -> !Objects.equals(l.getPrescriptionId(), stoppedOrderId))
                .map(l -> prescriptionRepo.findById(l.getPrescriptionId()).orElse(null))
                .anyMatch(p -> p != null && OPEN_ORDERS.contains(p.getStatus()));
    }

    /** Lô kèm dòng thuốc (có số lượng): Đang sử dụng, gắn y lệnh mới. Không kiểm 8 tiêu chí (Q-520). */
    private void receiveBatch(long residentId, Line line, PrescriptionResponse order, long recorderId, Instant now) {
        if (line.quantity() == null || line.quantity().signum() <= 0) {
            return;
        }
        Medication med = medicationRepo.findById(order.medicationId()).orElse(null);
        String unit = line.unit() != null && !line.unit().isBlank()
                ? line.unit()
                : (med != null
                                && med.getUsageUnit() != null
                                && !med.getUsageUnit().isBlank()
                        ? med.getUsageUnit()
                        : "viên");
        FamilyMedicationBatch batch = new FamilyMedicationBatch(
                residentId,
                order.medicationId(),
                med != null ? med.getName() : "Thuốc theo đơn",
                med != null ? med.getActiveIngredientText() : null,
                med != null
                                && med.getConcentration() != null
                                && !med.getConcentration().isBlank()
                        ? med.getConcentration()
                        : "-",
                line.quantity(),
                unit,
                line.expiryDate() != null ? line.expiryDate() : time.today().plusYears(1),
                "Nhận kèm đơn thuốc mới",
                true,
                null,
                DelivererType.FAMILY_MEMBER,
                null,
                "Gia đình gửi kèm đơn thuốc",
                null,
                null,
                recorderId,
                now,
                FamilyMedicationBatchStatus.IN_USE,
                null,
                now);
        FamilyMedicationBatch saved = batchRepo.save(batch);
        linkIfAbsent(saved.getId(), order.id(), now);
    }

    private boolean sameConcentration(String batchConcentration, Long medicationId) {
        Medication med = medicationRepo.findById(medicationId).orElse(null);
        String a = normalize(batchConcentration);
        String b = normalize(med != null ? med.getConcentration() : null);
        return a.isEmpty() || b.isEmpty() || "-".equals(a) || a.equals(b);
    }

    private static String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    private void linkIfAbsent(long batchId, long prescriptionId, Instant now) {
        boolean linked = linkRepo.findByBatchIdAndBoundToIsNull(batchId).stream()
                .anyMatch(l -> Objects.equals(l.getPrescriptionId(), prescriptionId));
        if (!linked) {
            linkRepo.save(new FamilyMedicationPrescription(batchId, prescriptionId, now));
        }
    }

    /** Ảnh/PDF đơn gốc (prescriber.prescriptionFileId): gắn vào y lệnh đầu tiên để không bị dọn sau 24 giờ. */
    private void attachDocument(List<Line> lines, List<PrescriptionResponse> created) {
        lines.stream()
                .map(l -> l.prescription().getPrescriber() == null
                        ? null
                        : l.prescription().getPrescriber().getPrescriptionFileId())
                .filter(Objects::nonNull)
                .distinct()
                .forEach(fileId -> files.attach(
                        fileId,
                        PrescriptionService.DOCUMENT_OWNER_TYPE,
                        created.get(0).id()));
    }

    private static BusinessException invalid(String code, String message) {
        return new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, code, message);
    }
}
