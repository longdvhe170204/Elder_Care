package com.eldercare.backend.medication.internal.family.service;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.api.events.FamilyMedicationBatchReceived;
import com.eldercare.backend.medication.api.events.FamilyMedicationIntakeFailed;
import com.eldercare.backend.medication.api.events.FamilyMedicationRunningLow;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.catalog.service.MedicationAutoResolver;
import com.eldercare.backend.medication.internal.family.domain.ConfirmBatchUseBody;
import com.eldercare.backend.medication.internal.family.domain.DelivererType;
import com.eldercare.backend.medication.internal.family.domain.DisposeBatchBody;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchResponse;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchStatus;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationPrescription;
import com.eldercare.backend.medication.internal.family.domain.ReceiveBatchBody;
import com.eldercare.backend.medication.internal.family.domain.ReturnBatchBody;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationBatchRepository;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationPrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ResidentMedicationLock;
import com.eldercare.backend.medication.internal.status.domain.StoredMedicationClosed;
import com.eldercare.backend.medication.web.request.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FamilyMedicationService {

    private final FamilyMedicationBatchRepository batchRepo;
    private final FamilyMedicationPrescriptionRepository batchPrescriptionRepo;
    private final PrescriptionRepository prescriptionRepo;
    private final MedicationRepository medicationRepo;
    private final ResidentMedicationLock residentMedicationLock;
    private final ApplicationEventPublisher events;
    private final ObjectMapper objectMapper;
    private final BusinessTime businessTime;
    private final MedicationAutoResolver medicationAutoResolver;
    private final PeriodicIntakeReconciliationPort periodicIntakeReconciliationPort;
    private PrnGuidanceOrderPort prnGuidanceOrderPort;

    @Autowired
    public FamilyMedicationService(
            FamilyMedicationBatchRepository batchRepo,
            FamilyMedicationPrescriptionRepository batchPrescriptionRepo,
            PrescriptionRepository prescriptionRepo,
            MedicationRepository medicationRepo,
            ResidentMedicationLock residentMedicationLock,
            ApplicationEventPublisher events,
            BusinessTime businessTime,
            @Autowired(required = false) MedicationAutoResolver medicationAutoResolver,
            @Lazy @Autowired(required = false) PeriodicIntakeReconciliationPort periodicIntakeReconciliationPort,
            @org.springframework.context.annotation.Lazy PrnGuidanceOrderPort prnGuidanceOrderPort) {
        this.prnGuidanceOrderPort = prnGuidanceOrderPort;
        this.batchRepo = batchRepo;
        this.batchPrescriptionRepo = batchPrescriptionRepo;
        this.prescriptionRepo = prescriptionRepo;
        this.medicationRepo = medicationRepo;
        this.residentMedicationLock = residentMedicationLock;
        this.events = events;
        this.objectMapper = new ObjectMapper();
        this.businessTime = businessTime;
        this.medicationAutoResolver = medicationAutoResolver;
        this.periodicIntakeReconciliationPort = periodicIntakeReconciliationPort;
    }

    /** Constructor cho test đơn vị: phụ thuộc tùy chọn gán qua setter. */
    public FamilyMedicationService(
            FamilyMedicationBatchRepository batchRepo,
            FamilyMedicationPrescriptionRepository batchPrescriptionRepo,
            PrescriptionRepository prescriptionRepo,
            MedicationRepository medicationRepo,
            ResidentMedicationLock residentMedicationLock,
            ApplicationEventPublisher events,
            BusinessTime businessTime,
            MedicationAutoResolver medicationAutoResolver,
            PeriodicIntakeReconciliationPort periodicIntakeReconciliationPort) {
        this(
                batchRepo,
                batchPrescriptionRepo,
                prescriptionRepo,
                medicationRepo,
                residentMedicationLock,
                events,
                businessTime,
                medicationAutoResolver,
                periodicIntakeReconciliationPort,
                null);
    }

    public FamilyMedicationService(
            FamilyMedicationBatchRepository batchRepo,
            FamilyMedicationPrescriptionRepository batchPrescriptionRepo,
            PrescriptionRepository prescriptionRepo,
            MedicationRepository medicationRepo,
            ResidentMedicationLock residentMedicationLock,
            ApplicationEventPublisher events,
            BusinessTime businessTime) {
        this(
                batchRepo,
                batchPrescriptionRepo,
                prescriptionRepo,
                medicationRepo,
                residentMedicationLock,
                events,
                businessTime,
                null,
                null);
    }

    public void setPrnGuidanceOrderPort(@Lazy PrnGuidanceOrderPort prnGuidanceOrderPort) {
        this.prnGuidanceOrderPort = prnGuidanceOrderPort;
    }

    /**
     * Tiếp nhận lô thuốc gia đình gửi: tự sinh thuốc nếu chưa có, tự gắn nếu đã có đơn PRN hiệu lực (luồng A),
     * hoặc đưa thẳng vào phiếu đối chiếu gửi Bác sĩ nếu là thuốc định kỳ/theo toa đạt kiểm tra (luồng B hướng 1).
     */
    public FamilyMedicationBatchResponse receiveBatch(Long residentId, ReceiveBatchBody body, Long receiverId) {
        residentMedicationLock.lock(residentId);

        DelivererType delivererType;
        try {
            delivererType = DelivererType.valueOf(body.getDelivererType());
        } catch (Exception e) {
            delivererType = DelivererType.FAMILY_MEMBER;
        }

        String fileIdsJson = null;
        if (body.getFileIds() != null && !body.getFileIds().isEmpty()) {
            try {
                fileIdsJson = objectMapper.writeValueAsString(body.getFileIds());
            } catch (Exception ignored) {
            }
        }

        Long resolvedMedicationId = body.getMedicationId();
        String customName = body.getCustomName();
        String customIngredient = body.getCustomActiveIngredient();
        String customConc = body.getCustomConcentration();

        if (medicationAutoResolver != null
                && (resolvedMedicationId != null || (customName != null && !customName.isBlank()))) {
            Medication resolved = medicationAutoResolver.resolveOrCreate(
                    resolvedMedicationId,
                    customName,
                    customConc,
                    body.getDosageForm(),
                    body.getRoute(),
                    body.getUnit(),
                    customIngredient,
                    null);
            resolvedMedicationId = resolved.getId();
            if (customName == null || customName.isBlank()) {
                customName = resolved.getName();
            }
            if ((customIngredient == null || customIngredient.isBlank())
                    && resolved.getActiveIngredientText() != null) {
                customIngredient = resolved.getActiveIngredientText();
            }
        }

        // Q-513: gửi thêm thuốc đang dùng chỉ gắn ngay khi lô khớp hết thuốc của đơn; khác thì báo, không lưu lô
        assertMatchesCurrentOrders(residentId, body, resolvedMedicationId);

        Instant now = businessTime.now();
        FamilyMedicationBatch batch = new FamilyMedicationBatch(
                residentId,
                resolvedMedicationId,
                customName,
                customIngredient,
                customConc,
                body.getInitialQuantity(),
                body.getUnit(),
                body.getExpiryDate(),
                body.getPackagingCondition(),
                body.isHasPrescription(),
                fileIdsJson,
                delivererType,
                body.getDelivererId(),
                body.getDelivererName(),
                body.getRelationship(),
                body.getPurchaseRequestId(),
                receiverId,
                body.getReceivedAt() != null ? body.getReceivedAt() : now,
                FamilyMedicationBatchStatus.PENDING_RECONCILIATION,
                null,
                now);

        batch.recordIntakeChecks(body.getLabelOk(), body.getExpiryOk(), body.getPackagingOk(), body.getNameOk());
        FamilyMedicationBatch saved = batchRepo.save(batch);
        events.publishEvent(new FamilyMedicationBatchReceived(
                saved.getId(),
                saved.getResidentId(),
                medicationName(saved),
                saved.getCustomConcentration(),
                saved.isHasPrescription(),
                receiverId,
                saved.getReceivedAt()));

        List<Long> autoBoundIds = new ArrayList<>();
        boolean checksPassed = !saved.intakeChecksFailed();
        // Q-553: lô Không đạt thì báo gia đình gửi thuốc khác
        if (!checksPassed) {
            events.publishEvent(new FamilyMedicationIntakeFailed(
                    saved.getId(), saved.getResidentId(), medicationName(saved), receiverId, saved.getReceivedAt()));
        }
        boolean notExpired =
                saved.getExpiryDate() == null || !saved.getExpiryDate().isBefore(businessTime.today());

        // Thuốc gửi thêm cho đơn đang dùng (PRN, hoặc định kỳ theo Q-513): cùng thuốc, cùng hàm lượng thì gắn ngay
        if (checksPassed && notExpired && saved.getMedicationId() != null) {
            autoBoundIds = autoBindToExistingActivePrescriptions(saved, now);
        }

        // Q-512: thuốc dùng khi cần chưa có đơn thì lập luôn đơn theo hướng dẫn gia đình rồi gắn lô (một lần thao tác)
        if (!saved.isHasPrescription()
                && autoBoundIds.isEmpty()
                && checksPassed
                && notExpired
                && body.getPrnOrder() != null
                && prnGuidanceOrderPort != null) {
            long orderId = prnGuidanceOrderPort.createFamilyGuidancePrn(
                    residentId, familyGuidanceOrder(body.getPrnOrder(), saved, body.getRoute()), receiverId);
            if (batchPrescriptionRepo.findByBatchIdAndBoundToIsNull(saved.getId()).stream()
                    .noneMatch(l -> Objects.equals(l.getPrescriptionId(), orderId))) {
                batchPrescriptionRepo.save(new FamilyMedicationPrescription(saved.getId(), orderId, now));
            }
            if (saved.getStatus() != FamilyMedicationBatchStatus.IN_USE) {
                saved.markInUse(saved.getMedicationId(), now);
                batchRepo.save(saved);
            }
            autoBoundIds = List.of(orderId);
        }

        // Luồng B hướng 1: Thuốc định kỳ/theo toa mới (chưa có đơn) đạt kiểm tra -> đưa vào phiếu đối chiếu gửi Bác sĩ
        if (saved.isHasPrescription()
                && autoBoundIds.isEmpty()
                && checksPassed
                && notExpired
                && body.getReconciliationOrder() != null
                && periodicIntakeReconciliationPort != null) {
            periodicIntakeReconciliationPort.attachReceivedBatchToReconciliation(
                    residentId, saved, body.getReconciliationOrder(), receiverId);
        }

        return toResponse(saved, autoBoundIds);
    }

    /**
     * Đơn PRN theo hướng dẫn gia đình cho thuốc của lô: thuốc, nguồn, loại đơn lấy theo lô; người hướng dẫn mặc định là
     * người giao thuốc, ngày hướng dẫn là hôm nay; dùng tới hết hạn của lô nếu không ghi ngày kết thúc.
     */
    private com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody familyGuidanceOrder(
            com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody order,
            FamilyMedicationBatch batch,
            String route) {
        order.setMedicationId(batch.getMedicationId());
        order.setPrescriptionType("PRN");
        order.setMedicationSource("FAMILY_SENT");
        if (order.getRoute() == null || order.getRoute().isBlank()) {
            order.setRoute(route != null && !route.isBlank() ? route : "Uống");
        }
        if (order.getStartedAt() == null) {
            order.setStartedAt(businessTime.now());
        }
        if (order.getEndedAt() == null) {
            order.setEndedAt(batch.getExpiryDate());
        }
        var prescriber = order.getPrescriber() != null
                ? order.getPrescriber()
                : new com.eldercare.backend.medication.internal.prescription.domain.PrescriberBody();
        prescriber.setType("FAMILY");
        if (prescriber.getPrescriberName() == null
                || prescriber.getPrescriberName().isBlank()) {
            prescriber.setPrescriberName(batch.getDelivererName());
        }
        if (prescriber.getPrescribedAt() == null) {
            prescriber.setPrescribedAt(businessTime.today());
        }
        order.setPrescriber(prescriber);
        return order;
    }

    /**
     * Lô cùng thuốc, cùng hàm lượng với một đơn đang dùng (sẽ tự gắn theo Q-513) phải khớp cả hoạt chất, dạng thuốc,
     * đường dùng và đơn vị; ô để trống thì không so. Khác thì 409 BATCH_DIFFERS_FROM_ORDER, thuộc tính fields là các ô
     * khác để màn hình tô đỏ.
     */
    private void assertMatchesCurrentOrders(Long residentId, ReceiveBatchBody body, Long medicationId) {
        if (medicationId == null) {
            return;
        }
        Medication med = medicationRepo.findById(medicationId).orElse(null);
        if (med == null || !concentrationsMatch(body.getCustomConcentration(), med.getConcentration())) {
            return;
        }
        List<Prescription> candidates = prescriptionRepo.findByResidentIdAndStatusIn(
                residentId, List.of(PrescriptionStatus.ACTIVE, PrescriptionStatus.PENDING_EFFECTIVE));
        if (candidates == null) {
            return;
        }
        PrescriptionType type = body.isHasPrescription() ? PrescriptionType.PERIODIC : PrescriptionType.PRN;
        for (Prescription p : candidates) {
            if (p.getPrescriptionType() != type
                    || p.getMedicationSource() != MedicationSource.FAMILY_SENT
                    || !Objects.equals(p.getMedicationId(), medicationId)) {
                continue;
            }
            Map<String, String> diffs = new LinkedHashMap<>();
            addIfDiffers(
                    diffs,
                    "customActiveIngredient",
                    "hoạt chất",
                    body.getCustomActiveIngredient(),
                    med.getActiveIngredientText());
            addIfDiffers(diffs, "dosageForm", "dạng thuốc", body.getDosageForm(), med.getDosageForm());
            addIfDiffers(
                    diffs,
                    "route",
                    "đường dùng",
                    body.getRoute(),
                    p.getRoute() != null && !p.getRoute().isBlank() ? p.getRoute() : med.getDefaultRoute());
            addIfDiffers(diffs, "unit", "đơn vị", body.getUnit(), med.getUsageUnit());
            if (!diffs.isEmpty()) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "BATCH_DIFFERS_FROM_ORDER",
                        "Lô khác thuốc " + p.getId() + " " + med.getName() + " cụ đang dùng ở "
                                + String.join("; ", diffs.values())
                                + ". Sửa lại cho đúng thuốc đang dùng; thuốc khác thì nhập ở Nhận đơn thuốc mới.",
                        Map.of("fields", List.copyOf(diffs.keySet()), "prescriptionId", p.getId()));
            }
        }
    }

    private static void addIfDiffers(
            Map<String, String> diffs, String field, String label, String batchValue, String orderValue) {
        String a = normalizeText(batchValue);
        String b = normalizeText(orderValue);
        if (!a.isEmpty() && !b.isEmpty() && !a.equals(b)) {
            diffs.put(field, label + " (lô: " + batchValue.trim() + ", thuốc đang dùng: " + orderValue.trim() + ")");
        }
    }

    private static String normalizeText(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    private List<Long> autoBindToExistingActivePrescriptions(FamilyMedicationBatch batch, Instant now) {
        List<Prescription> candidates = prescriptionRepo.findByResidentIdAndStatusIn(
                batch.getResidentId(), List.of(PrescriptionStatus.ACTIVE, PrescriptionStatus.PENDING_EFFECTIVE));
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }
        Medication catalogMed = batch.getMedicationId() != null
                ? medicationRepo.findById(batch.getMedicationId()).orElse(null)
                : null;
        if (!concentrationsMatch(
                batch.getCustomConcentration(), catalogMed == null ? null : catalogMed.getConcentration())) {
            return List.of();
        }
        List<Long> matchedIds = candidates.stream()
                // Lô theo toa gắn đơn định kỳ, lô dùng khi cần gắn đơn PRN
                .filter(p -> p.getPrescriptionType()
                        == (batch.isHasPrescription() ? PrescriptionType.PERIODIC : PrescriptionType.PRN))
                .filter(p -> p.getMedicationSource() == MedicationSource.FAMILY_SENT)
                .filter(p -> Objects.equals(p.getMedicationId(), batch.getMedicationId()))
                .map(Prescription::getId)
                .toList();
        if (matchedIds.isEmpty()) {
            return List.of();
        }
        batch.markInUse(batch.getMedicationId(), now);
        batchRepo.save(batch);
        for (Long prescriptionId : matchedIds) {
            batchPrescriptionRepo.save(new FamilyMedicationPrescription(batch.getId(), prescriptionId, now));
        }
        return matchedIds;
    }

    /**
     * Confirms batch use and binds one or more FAMILY_SENT prescriptions (FR-041, FR-043, BR-M07-10, BR-M07-18).
     */
    public FamilyMedicationBatchResponse confirmUse(Long batchId, ConfirmBatchUseBody body, Long actorId) {
        FamilyMedicationBatch batch = batchRepo
                .findById(batchId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "NOT_FOUND", "Family-sent medication batch not found"));

        residentMedicationLock.lock(batch.getResidentId());

        if (batch.getStatus() != FamilyMedicationBatchStatus.PENDING_RECONCILIATION
                && batch.getStatus() != FamilyMedicationBatchStatus.HOLD_ONLY
                && batch.getStatus() != FamilyMedicationBatchStatus.IN_USE) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_STATE",
                    "Chỉ xác nhận sử dụng được khi lô đang Chờ đối chiếu, Chỉ giữ hộ hoặc Đang sử dụng.");
        }

        if (batch.intakeChecksFailed()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "INTAKE_CHECK_FAILED",
                    "Thuốc có mục kiểm tra tiếp nhận không đạt, không thể xác nhận sử dụng.");
        }

        if (body.getPackagingRecognizable() == null || !body.getPackagingRecognizable()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "PACKAGING_NOT_RECOGNIZABLE",
                    "Chưa xác nhận bao bì nhận diện được thuốc.");
        }

        if (batch.getExpiryDate() != null && batch.getExpiryDate().isBefore(businessTime.today())) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "EXPIRED_MEDICATION", "Thuốc đã hết hạn dùng, không thể xác nhận sử dụng.");
        }

        Long medicationId = body.getMedicationId() != null ? body.getMedicationId() : batch.getMedicationId();
        if (medicationId == null) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "MEDICATION_REQUIRED",
                    "Cần chọn thuốc khớp với lô trước khi xác nhận sử dụng.");
        }

        // M07-10: Thuốc khác hàm lượng với đơn phải giữ hộ và báo bác sĩ xử lý, không tự ý thay thế
        var catalogMed = medicationRepo.findById(medicationId).orElse(null);
        if (catalogMed != null && !concentrationsMatch(batch.getCustomConcentration(), catalogMed.getConcentration())) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "CONCENTRATION_MISMATCH",
                    "Thuốc gia đình gửi khác hàm lượng với đơn ("
                            + batch.getCustomConcentration()
                            + " != "
                            + catalogMed.getConcentration()
                            + "), chỉ giữ hộ và báo bác sĩ xử lý");
        }

        // Verify bound prescriptions
        List<Prescription> prescriptions = prescriptionRepo.findAllById(body.getPrescriptionIds());
        if (prescriptions.isEmpty()
                || prescriptions.size() != body.getPrescriptionIds().size()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_PRESCRIPTION", "Prescription does not exist");
        }

        for (Prescription p : prescriptions) {
            if (!p.getResidentId().equals(batch.getResidentId())) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "RESIDENT_MISMATCH",
                        "Đơn thuốc không thuộc người cao tuổi này.");
            }
            if (!p.getMedicationId().equals(medicationId)) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "MEDICATION_MISMATCH",
                        "Thuốc trên đơn không khớp với thuốc của lô gia đình gửi.");
            }
        }

        Instant now = businessTime.now();
        batch.markInUse(medicationId, now);
        batchRepo.save(batch);

        Set<Long> existingBound = new HashSet<>(boundPrescriptionIds(batch.getId()));
        for (Long pId : body.getPrescriptionIds()) {
            if (!existingBound.contains(pId)) {
                batchPrescriptionRepo.save(new FamilyMedicationPrescription(batch.getId(), pId, now));
            }
        }

        return getBatch(batchId);
    }

    private static boolean concentrationsMatch(String batchConc, String medConc) {
        if (batchConc == null || batchConc.isBlank() || medConc == null || medConc.isBlank()) {
            return true;
        }
        String a = batchConc.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
        String b = medConc.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
        return a.equals(b);
    }

    /**
     * Hold only (FR-041, BR-M07-10).
     */
    public FamilyMedicationBatchResponse holdOnly(Long batchId, String reason, Long actorId) {
        FamilyMedicationBatch batch = batchRepo
                .findById(batchId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "NOT_FOUND", "Family-sent medication batch not found"));

        residentMedicationLock.lock(batch.getResidentId());

        if (batch.getStatus() != FamilyMedicationBatchStatus.PENDING_RECONCILIATION
                && batch.getStatus() != FamilyMedicationBatchStatus.IN_USE) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_STATE",
                    "Chỉ chuyển sang Giữ hộ được khi lô đang Chờ đối chiếu hoặc Được sử dụng.");
        }

        // Unbind active prescriptions
        List<FamilyMedicationPrescription> activeLinks = batchPrescriptionRepo.findByBatchIdAndBoundToIsNull(batchId);
        for (FamilyMedicationPrescription link : activeLinks) {
            link.unbind(businessTime.now());
            batchPrescriptionRepo.save(link);
        }

        batch.markHoldOnly(reason != null ? reason : "Transitioned to hold only", businessTime.now());
        batchRepo.save(batch);

        return getBatch(batchId);
    }

    /**
     * Stop use (transition to HOLD_ONLY and unbind prescriptions) (FR-041).
     */
    public FamilyMedicationBatchResponse stopUse(Long batchId, String reason, Long actorId) {
        return holdOnly(batchId, reason, actorId);
    }

    /**
     * Return the whole batch to family (FR-041, FR-045, BR-M07-19). Records the quantity counted at return; Q-393 keeps
     * no remaining quantity, so any counted quantity is accepted.
     */
    public FamilyMedicationBatchResponse returnBatch(Long batchId, ReturnBatchBody body, Long actorId) {
        FamilyMedicationBatch batch = closable(batchId, "return");
        batch.markReturned(
                "Returned to " + body.getRecipientName(),
                body.getQuantity(),
                body.getRecipientName(),
                body.getRelationship(),
                body.getWitness(),
                actorId,
                body.getReturnedAt() != null ? body.getReturnedAt() : businessTime.now());
        batchRepo.save(batch);
        events.publishEvent(new StoredMedicationClosed(batch.getResidentId()));
        return getBatch(batchId);
    }

    /** Dispose the whole batch per family request (FR-041, FR-045, BR-M07-19); records counted quantity and witness. */
    public FamilyMedicationBatchResponse disposeBatch(Long batchId, DisposeBatchBody body, Long actorId) {
        FamilyMedicationBatch batch = closable(batchId, "dispose");
        FamilyMedicationBatch.DisposeKind kind = "EXPIRED".equalsIgnoreCase(body.getKind())
                ? FamilyMedicationBatch.DisposeKind.EXPIRED
                : FamilyMedicationBatch.DisposeKind.FAMILY_REQUEST;
        if (kind == FamilyMedicationBatch.DisposeKind.EXPIRED) {
            // Hủy do hết hạn dùng chỉ khi đã qua ngày hạn dùng (BR-M07-30)
            if (batch.getExpiryDate() == null || !batch.getExpiryDate().isBefore(businessTime.today())) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "NOT_EXPIRED",
                        "Thuốc chưa hết hạn, không thể hủy theo diện hết hạn dùng.");
            }
        } else if (body.getRepresentativeId() == null
                || body.getRequestMethod() == null
                || body.getRequestMethod().isBlank()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "REQUEST_BASIS_REQUIRED",
                    "Hủy theo yêu cầu gia đình cần đủ người đại diện và hình thức yêu cầu.");
        }
        batch.markDisposed(body.getReason(), body.getQuantity(), body.getWitness(), kind, actorId, businessTime.now());
        batchRepo.save(batch);
        events.publishEvent(new StoredMedicationClosed(batch.getResidentId()));
        return getBatch(batchId);
    }

    /** Ghi dùng hết (FR-041, FR-045, Q-393): lô Được sử dụng chuyển Đã dùng hết và gỡ liên kết đơn. */
    public FamilyMedicationBatchResponse markDepleted(Long batchId, Long actorId) {
        FamilyMedicationBatch batch = inUse(batchId);
        for (FamilyMedicationPrescription link : batchPrescriptionRepo.findByBatchIdAndBoundToIsNull(batchId)) {
            link.unbind(businessTime.now());
            batchPrescriptionRepo.save(link);
        }
        batch.markDepleted(actorId, businessTime.now());
        batchRepo.save(batch);
        return getBatch(batchId);
    }

    /** Báo gia đình sắp hết (FR-046, Q-393): không đổi trạng thái; 009 báo người liên hệ chính, người đại diện. */
    public void notifyRunningLow(Long batchId, String note, Long actorId) {
        FamilyMedicationBatch batch = inUse(batchId);
        events.publishEvent(new FamilyMedicationRunningLow(
                batch.getId(), batch.getResidentId(), medicationName(batch), note, actorId, businessTime.now()));
    }

    /** Đơn còn lô Được sử dụng chưa hết hạn dùng (FR-044): điều kiện xác nhận liều, lần dùng PRN nguồn gia đình gửi. */
    @Transactional(readOnly = true)
    public boolean hasUsableBatch(Long residentId, long prescriptionId) {
        Set<Long> bound = new HashSet<>();
        batchPrescriptionRepo
                .findByPrescriptionIdAndBoundToIsNull(prescriptionId)
                .forEach(l -> bound.add(l.getBatchId()));
        LocalDate today = businessTime.today();
        return batchRepo.findByResidentIdAndStatus(residentId, FamilyMedicationBatchStatus.IN_USE).stream()
                .anyMatch(b -> bound.contains(b.getId())
                        && (b.getExpiryDate() == null || !b.getExpiryDate().isBefore(today)));
    }

    /**
     * Trừ số lượng khi Điều dưỡng ghi liều Đã dùng (D yêu cầu 2026-12-22): lấy lô Được sử dụng gắn với đơn, chưa hết hạn
     * dùng, hạn dùng sớm nhất trước. Lô không đủ thì trừ hết lô đó rồi sang lô sau; thiếu thì dừng ở 0, vẫn ghi liều.
     * Lô về 0 thì báo gia đình sắp hết.
     */
    public void consumeForDose(Long residentId, long prescriptionId, BigDecimal amount, Long actorId) {
        if (amount == null || amount.signum() <= 0) return;
        Set<Long> bound = new HashSet<>();
        batchPrescriptionRepo
                .findByPrescriptionIdAndBoundToIsNull(prescriptionId)
                .forEach(l -> bound.add(l.getBatchId()));
        LocalDate today = businessTime.today();
        var usable = batchRepo.findByResidentIdAndStatus(residentId, FamilyMedicationBatchStatus.IN_USE).stream()
                .filter(b ->
                        bound.contains(b.getId()) && b.getRemainingQuantity().signum() > 0)
                .filter(b -> b.getExpiryDate() == null || !b.getExpiryDate().isBefore(today))
                .sorted(Comparator.comparing(
                        FamilyMedicationBatch::getExpiryDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        BigDecimal left = amount;
        for (FamilyMedicationBatch batch : usable) {
            if (left.signum() <= 0) break;
            left = left.subtract(batch.deduct(left));
            batchRepo.save(batch);
            if (batch.getRemainingQuantity().signum() == 0) {
                events.publishEvent(new FamilyMedicationRunningLow(
                        batch.getId(),
                        batch.getResidentId(),
                        medicationName(batch),
                        "Hệ thống: lô đã dùng hết số lượng",
                        actorId,
                        businessTime.now()));
            }
        }
    }

    @Transactional(readOnly = true)
    public FamilyMedicationBatchResponse getBatch(Long batchId) {
        return toResponse(find(batchId), boundPrescriptionIds(batchId));
    }

    @Transactional(readOnly = true)
    public List<FamilyMedicationBatchResponse> listBatches(Long residentId) {
        return batchRepo.findByResidentId(residentId).stream()
                .map(b -> toResponse(b, boundPrescriptionIds(b.getId())))
                .toList();
    }

    private List<Long> boundPrescriptionIds(Long batchId) {
        return batchPrescriptionRepo.findByBatchIdAndBoundToIsNull(batchId).stream()
                .map(FamilyMedicationPrescription::getPrescriptionId)
                .toList();
    }

    private FamilyMedicationBatch find(Long batchId) {
        return batchRepo
                .findById(batchId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy lô thuốc gia đình gửi"));
    }

    private FamilyMedicationBatch inUse(Long batchId) {
        FamilyMedicationBatch batch = find(batchId);
        residentMedicationLock.lock(batch.getResidentId());
        if (batch.getStatus() != FamilyMedicationBatchStatus.IN_USE) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "INVALID_STATE", "Chỉ lô Được sử dụng mới ghi dùng hết hoặc báo sắp hết");
        }
        return batch;
    }

    /** Hoàn trả, Hủy chỉ từ Chờ đối chiếu, Chỉ giữ hộ; lô Được sử dụng phải Ngừng sử dụng trước (11.4). */
    private FamilyMedicationBatch closable(Long batchId, String action) {
        FamilyMedicationBatch batch = find(batchId);
        residentMedicationLock.lock(batch.getResidentId());
        if (batch.getStatus() != FamilyMedicationBatchStatus.PENDING_RECONCILIATION
                && batch.getStatus() != FamilyMedicationBatchStatus.HOLD_ONLY) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_STATE",
                    "Chỉ thực hiện được khi lô đang Chờ đối chiếu hoặc Chỉ giữ hộ.");
        }
        return batch;
    }

    private String medicationName(FamilyMedicationBatch batch) {
        if (batch.getMedicationId() != null) {
            var med = medicationRepo.findById(batch.getMedicationId()).orElse(null);
            if (med != null) {
                return med.getName() + " " + med.getConcentration();
            }
        }
        return batch.getCustomName() != null ? batch.getCustomName() : "thuốc gia đình gửi";
    }

    /** Danh sách id tệp lưu dạng JSON ở cột file_ids. */
    private List<Long> fileIds(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return List.of(objectMapper.readValue(json, Long[].class));
        } catch (Exception e) {
            return List.of();
        }
    }

    private FamilyMedicationBatchResponse toResponse(FamilyMedicationBatch batch, List<Long> boundPrescriptionIds) {
        FamilyMedicationBatchResponse res = new FamilyMedicationBatchResponse();
        res.setId(batch.getId());
        res.setResidentId(batch.getResidentId());
        res.setMedicationId(batch.getMedicationId());
        res.setCustomName(batch.getCustomName());
        res.setCustomActiveIngredient(batch.getCustomActiveIngredient());
        res.setCustomConcentration(batch.getCustomConcentration());
        res.setInitialQuantity(batch.getInitialQuantity());
        res.setUnit(batch.getUnit());
        res.setExpiryDate(batch.getExpiryDate());
        res.setPackagingCondition(batch.getPackagingCondition());
        res.setHasPrescription(batch.isHasPrescription());
        res.setStatus(batch.getStatus().name());
        res.setStatusReason(batch.getStatusReason());
        res.setBoundPrescriptionIds(boundPrescriptionIds);
        res.setDelivererType(
                batch.getDelivererType() == null
                        ? null
                        : batch.getDelivererType().name());
        res.setDelivererId(batch.getDelivererId());
        res.setDelivererName(batch.getDelivererName());
        res.setRelationship(batch.getRelationship());
        res.setPurchaseRequestId(batch.getPurchaseRequestId());
        res.setReceivedAt(batch.getReceivedAt());
        res.setFileIds(fileIds(batch.getFileIds()));
        res.setFinalQuantity(batch.getFinalQuantity());
        res.setClosedAt(batch.getClosedAt());
        res.setLabelOk(batch.getLabelOk());
        res.setExpiryOk(batch.getExpiryOk());
        res.setPackagingOk(batch.getPackagingOk());
        res.setNameOk(batch.getNameOk());
        res.setWitness(batch.getWitness());
        res.setDisposeKind(
                batch.getDisposeKind() == null ? null : batch.getDisposeKind().name());
        if (batch.getMedicationId() != null) {
            medicationRepo.findById(batch.getMedicationId()).ifPresent(med -> {
                res.setDosageForm(med.getDosageForm());
                res.setRoute(med.getDefaultRoute());
            });
        }
        return res;
    }
}
