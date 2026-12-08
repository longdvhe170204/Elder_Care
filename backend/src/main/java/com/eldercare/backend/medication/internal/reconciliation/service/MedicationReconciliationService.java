package com.eldercare.backend.medication.internal.reconciliation.service;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.web.VersionEtag;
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
import com.eldercare.backend.medication.internal.family.domain.ReceiveBatchBody.ReconciliationOrderBody;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationBatchRepository;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationPrescriptionRepository;
import com.eldercare.backend.medication.internal.family.service.PeriodicIntakeReconciliationPort;
import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberType;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionIssueResponse;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionResponse;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.TerminationReason;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.service.PrescribingAuthority;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionService;
import com.eldercare.backend.medication.internal.reconciliation.domain.CreateReconciliationBody;
import com.eldercare.backend.medication.internal.reconciliation.domain.MedicationReconciliation;
import com.eldercare.backend.medication.internal.reconciliation.domain.ProposeCorrectionBody;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationCorrectionRequest;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationCorrectionResponse;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationCorrectionStatus;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationDecision;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationItem;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationItemBody;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationItemResponse;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationItemSource;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationReason;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationResponse;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationStatus;
import com.eldercare.backend.medication.internal.reconciliation.persistence.MedicationReconciliationRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ReconciliationCorrectionRequestRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ReconciliationItemRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ResidentMedicationLock;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business service for Medication Reconciliation (FR-034 -> FR-039, BR-M07-09,
 * BR-M07-25, SC-014; research D-13, D-16).
 */
@Service
public class MedicationReconciliationService implements ReconciliationCheckPort, PeriodicIntakeReconciliationPort {

    private final MedicationReconciliationRepository reconciliationRepo;
    private final ReconciliationItemRepository itemRepo;
    private final ReconciliationCorrectionRequestRepository correctionRepo;
    private final PrescriptionRepository prescriptionRepo;
    private final MedicationDoseRepository doseRepo;
    private final PrescriptionService prescriptionService;
    private final ResidentMedicationLock residentMedicationLock;
    private final ObjectMapper objectMapper;
    private final BusinessTime businessTime;
    private final ReconciliationDeadlines deadlines;
    private final PrescribingAuthority prescribingAuthority;
    private final ResidentApi residents;
    private final FamilyMedicationBatchRepository familyBatchRepo;
    private final FamilyMedicationPrescriptionRepository familyBatchPrescriptionRepo;
    private final MedicationRepository medicationRepo;

    @Autowired
    public MedicationReconciliationService(
            MedicationReconciliationRepository reconciliationRepo,
            ReconciliationItemRepository itemRepo,
            ReconciliationCorrectionRequestRepository correctionRepo,
            PrescriptionRepository prescriptionRepo,
            @Autowired(required = false) MedicationDoseRepository doseRepo,
            PrescriptionService prescriptionService,
            ResidentMedicationLock residentMedicationLock,
            @Autowired(required = false) ObjectMapper objectMapper,
            BusinessTime businessTime,
            ReconciliationDeadlines deadlines,
            PrescribingAuthority prescribingAuthority,
            ResidentApi residents,
            @Autowired(required = false) FamilyMedicationBatchRepository familyBatchRepo,
            @Autowired(required = false) FamilyMedicationPrescriptionRepository familyBatchPrescriptionRepo,
            @Autowired(required = false) MedicationRepository medicationRepo) {
        this.residents = residents;
        this.deadlines = deadlines;
        this.prescribingAuthority = prescribingAuthority;
        this.reconciliationRepo = reconciliationRepo;
        this.itemRepo = itemRepo;
        this.correctionRepo = correctionRepo;
        this.prescriptionRepo = prescriptionRepo;
        this.doseRepo = doseRepo;
        this.prescriptionService = prescriptionService;
        this.residentMedicationLock = residentMedicationLock;
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper().findAndRegisterModules();
        this.businessTime = businessTime;
        this.familyBatchRepo = familyBatchRepo;
        this.familyBatchPrescriptionRepo = familyBatchPrescriptionRepo;
        this.medicationRepo = medicationRepo;
    }

    public MedicationReconciliationService(
            MedicationReconciliationRepository reconciliationRepo,
            ReconciliationItemRepository itemRepo,
            ReconciliationCorrectionRequestRepository correctionRepo,
            PrescriptionRepository prescriptionRepo,
            MedicationDoseRepository doseRepo,
            PrescriptionService prescriptionService,
            ResidentMedicationLock residentMedicationLock,
            ObjectMapper objectMapper,
            BusinessTime businessTime,
            ReconciliationDeadlines deadlines,
            PrescribingAuthority prescribingAuthority,
            ResidentApi residents) {
        this(
                reconciliationRepo,
                itemRepo,
                correctionRepo,
                prescriptionRepo,
                doseRepo,
                prescriptionService,
                residentMedicationLock,
                objectMapper,
                businessTime,
                deadlines,
                prescribingAuthority,
                residents,
                null,
                null,
                null);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasOpenOrPendingReconciliation(long residentId) {
        return reconciliationRepo.findOpenOrPendingByResidentId(residentId).isPresent();
    }

    @Transactional
    public ReconciliationResponse create(
            Long residentId, CreateReconciliationBody body, Long currentUserId, boolean isDoctor) {
        residentMedicationLock.lock(residentId);

        // 1. Check whether resident already has an open or pending reconciliation
        // ticket (FR-034)
        if (hasOpenOrPendingReconciliation(residentId)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "OPEN_RECONCILIATION_EXISTS",
                    "Resident already has an open or pending confirmation reconciliation ticket (FR-034)");
        }

        // 2. Classify ticket creation reason
        ReconciliationReason reason = parseReason(body.getReason());
        Instant deadlineAt = null;

        if (reason == ReconciliationReason.PROFESSIONAL_REQUEST) {
            // Professional request: reason detail is required (FR-034b)
            if (body.getReasonDetail() == null || body.getReasonDetail().isBlank()) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "INVALID_VALUE",
                        "Reason detail is required for professional request reconciliation (FR-034b)");
            }
            // Do not suspend prescriptions, no deadline (deadlineAt = null)
        } else {
            // Admission or hospital return: the CFG-M07-05 deadline runs from the Complete
            // admission / Record return
            // command (FR-034, FR-035); a ticket opened before Complete admission has none
            // yet (FR-034a). Prescriptions
            // are suspended by that command (ReconciliationDeadlines.begin), not when the
            // ticket is opened.
            deadlineAt = deadlines.currentDeadline(residentId).orElse(null);
        }

        MedicationReconciliation ticket = new MedicationReconciliation(
                residentId,
                reason,
                body.getReasonDetail(),
                deadlineAt,
                currentUserId,
                businessTime.now(),
                businessTime.now());
        ticket.updateMetadata(
                body.getFacilityName(),
                body.getPrescriberName(),
                body.getPrescribedAt(),
                body.getComparisonSource(),
                body.getAttachmentFileId(),
                body.getAttachmentName(),
                body.getNurseNote(),
                body.getDoctorConclusion());

        MedicationReconciliation saved = reconciliationRepo.save(ticket);
        return toResponse(saved, List.of());
    }

    @Transactional
    public ReconciliationResponse updateMetadata(Long id, CreateReconciliationBody body, boolean isDoctor) {
        MedicationReconciliation ticket = reconciliationRepo.findById(id).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(ticket.getResidentId());
        boolean doctorReview = (ticket.getStatus() == ReconciliationStatus.PENDING_CONFIRMATION
                        || ticket.getStatus() == ReconciliationStatus.DRAFT)
                && isDoctor;
        if (ticket.getStatus() != ReconciliationStatus.OPEN && !doctorReview) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_STATE",
                    "Chỉ cập nhật được ghi chú khi phiếu đang Mở hoặc Bác sĩ đang xử lý");
        }
        ticket.updateMetadata(
                body.getFacilityName(),
                body.getPrescriberName(),
                body.getPrescribedAt(),
                body.getComparisonSource(),
                body.getAttachmentFileId(),
                body.getAttachmentName(),
                body.getNurseNote(),
                body.getDoctorConclusion());
        MedicationReconciliation saved = reconciliationRepo.save(ticket);
        List<ReconciliationItem> items = itemRepo.findByReconciliationIdOrderByItemOrderAsc(id);
        return toResponse(saved, items);
    }

    @Transactional(readOnly = true)
    public ReconciliationResponse get(Long id) {
        MedicationReconciliation ticket = reconciliationRepo.findById(id).orElseThrow(NotFoundException::new);
        List<ReconciliationItem> items = itemRepo.findByReconciliationIdOrderByItemOrderAsc(id);
        return toResponse(ticket, items);
    }

    @Transactional(readOnly = true)
    public List<ReconciliationResponse> listByResident(Long residentId) {
        List<MedicationReconciliation> tickets = reconciliationRepo.findByResidentId(residentId);
        return tickets.stream()
                .map(t -> {
                    List<ReconciliationItem> items = itemRepo.findByReconciliationIdOrderByItemOrderAsc(t.getId());
                    return toResponse(t, items);
                })
                .toList();
    }

    @Transactional
    public ReconciliationResponse updateItems(
            Long id, String ifMatch, List<ReconciliationItemBody> itemsBody, Long currentUserId) {
        MedicationReconciliation ticket = reconciliationRepo.findById(id).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(ticket.getResidentId());

        boolean prescriber = prescribingAuthority.canPrescribe(ticket.getResidentId());
        boolean doctorPendingEdit = (ticket.getStatus() == ReconciliationStatus.PENDING_CONFIRMATION
                        || ticket.getStatus() == ReconciliationStatus.DRAFT)
                && prescriber;
        if (ticket.getStatus() != ReconciliationStatus.OPEN && !doctorPendingEdit) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_STATE",
                    "Items can only be updated when reconciliation sheet is in OPEN status (FR-035)");
        }

        if (ifMatch != null) {
            VersionEtag.requireMatch(ifMatch, ticket.getVersion(), toResponse(ticket, List.of()));
        }

        itemRepo.deleteByReconciliationId(id);

        List<ReconciliationItem> savedItems = new ArrayList<>();
        if (itemsBody != null) {
            int order = 1;
            for (ReconciliationItemBody b : itemsBody) {
                ReconciliationItemSource source = parseSource(b.getSource());
                ReconciliationDecision decision = b.getDecision() != null ? parseDecision(b.getDecision()) : null;
                if (!prescriber) {
                    if ((decision == ReconciliationDecision.DISCONTINUE
                                    || decision == ReconciliationDecision.CHANGE_DOSE)
                            && source == ReconciliationItemSource.CURRENT_PRESCRIPTION
                            && b.getPrescriptionId() != null) {
                        Prescription target =
                                prescriptionRepo.findById(b.getPrescriptionId()).orElse(null);
                        if (target != null && target.getPrescriberType() == PrescriberType.INTERNAL) {
                            throw new BusinessException(
                                    HttpStatus.CONFLICT,
                                    "INTERNAL_PRESCRIPTION_DOCTOR_REQUIRED",
                                    "Chỉ Bác sĩ có quyền kê đơn mới được ngừng hoặc thay đổi liều đơn nội bộ (Q-411, Q-413)");
                        }
                    }
                    requireExternalBasis(decision, b);
                }

                String newPrescriptionJson = null;
                if (b.getNewPrescription() != null) {
                    try {
                        newPrescriptionJson = objectMapper.writeValueAsString(b.getNewPrescription());
                    } catch (JsonProcessingException e) {
                        throw new BusinessException(
                                HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "New prescription data is invalid");
                    }
                }

                ReconciliationItem item = new ReconciliationItem(
                        id,
                        order++,
                        source,
                        b.getPrescriptionId(),
                        b.getAdmissionMedicationItemId(),
                        b.getMedicationDescription(),
                        decision,
                        b.getReason(),
                        newPrescriptionJson,
                        currentUserId,
                        businessTime.now(),
                        businessTime.now());
                item.setNurseFinding(b.getNurseFinding());
                item.setComparisonSummary(b.getComparisonSummary());
                item.setLastHospitalDoseAt(b.getLastHospitalDoseAt());
                item.setBatchId(b.getBatchId());
                item.setReceivedQuantity(b.getReceivedQuantity());
                item.setReceivedUnit(b.getReceivedUnit());
                item.setExpiryDate(b.getExpiryDate());
                item.recordIntakeChecks(b.getLabelOk(), b.getExpiryOk(), b.getPackagingOk(), b.getNameOk());

                savedItems.add(itemRepo.save(item));
            }
        }

        return toResponse(ticket, savedItems);
    }

    @Transactional
    public ReconciliationResponse submit(Long id, Long currentUserId) {
        MedicationReconciliation ticket = reconciliationRepo.findById(id).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(ticket.getResidentId());

        if (ticket.getStatus() != ReconciliationStatus.OPEN) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_STATE",
                    "Reconciliation sheet is not in OPEN status to submit for confirmation");
        }

        // A ticket may have no line when the resident has no prescription (FR-035,
        // Q-411). Lines for "current
        // medications at admission" are checked by the confirmer against the initial
        // health record (FR-034a, Q-411).
        List<ReconciliationItem> items = itemRepo.findByReconciliationIdOrderByItemOrderAsc(id);

        // Verify item completeness (FR-034, FR-034a, BR-M07-25, M07-06)
        for (ReconciliationItem item : items) {
            boolean hasFinding =
                    item.getNurseFinding() != null && !item.getNurseFinding().isBlank();
            if (item.getDecision() == null && !hasFinding) {
                throw new BusinessException(
                        HttpStatus.CONFLICT, "MISSING_ITEMS", "Item missing decision or nurse finding (FR-034)");
            }
            if (item.getDecision() == ReconciliationDecision.DISCONTINUE
                    && (item.getReason() == null || item.getReason().isBlank())) {
                throw new BusinessException(
                        HttpStatus.CONFLICT, "MISSING_ITEMS", "Discontinue item missing reason (FR-034)");
            }
            if (createsPrescription(item) && item.getNewPrescriptionJson() == null) {
                throw new BusinessException(
                        HttpStatus.CONFLICT, "MISSING_ITEMS", "Dòng tạo đơn thiếu nội dung đơn (FR-034a, FR-036)");
            }
        }

        // Kiểm tra độ bao phủ các đơn hiện tại của người cao tuổi (BR-M07-25, FR-034)
        List<Prescription> currentPrescriptions = prescriptionRepo.findByResidentIdAndStatusIn(
                ticket.getResidentId(),
                List.of(PrescriptionStatus.ACTIVE, PrescriptionStatus.SUSPENDED, PrescriptionStatus.PENDING_EFFECTIVE));

        Set<Long> itemPrescriptionIds = items.stream()
                .map(ReconciliationItem::getPrescriptionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        for (Prescription p : currentPrescriptions) {
            if (!itemPrescriptionIds.contains(p.getId())) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "MISSING_ITEMS",
                        "Thiếu dòng đối chiếu cho đơn thuốc ID=" + p.getId()
                                + " của người cao tuổi (FR-034, BR-M07-25)");
            }
        }

        ticket.submit(currentUserId, businessTime.now());
        MedicationReconciliation saved = reconciliationRepo.save(ticket);
        return toResponse(saved, items);
    }

    @Transactional
    public ReconciliationResponse returnForEdit(Long id, String reason, Long currentUserId) {
        MedicationReconciliation ticket = reconciliationRepo.findById(id).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(ticket.getResidentId());

        if (ticket.getStatus() != ReconciliationStatus.PENDING_CONFIRMATION
                && ticket.getStatus() != ReconciliationStatus.DRAFT) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "INVALID_STATE", "Chỉ có thể trả lại phiếu đang chờ xác nhận (FR-035)");
        }
        if (ticket.getSubmittedById() == null) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "INVALID_STATE", "Chỉ trả lại được phiếu do điều dưỡng gửi sang");
        }

        if (reason == null || reason.isBlank()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "Lý do trả lại bắt buộc (FR-035)");
        }

        ticket.returnForEdit(reason);
        MedicationReconciliation saved = reconciliationRepo.save(ticket);
        List<ReconciliationItem> items = itemRepo.findByReconciliationIdOrderByItemOrderAsc(id);
        return toResponse(saved, items);
    }

    /**
     * Hủy phiếu Mở hoặc Chờ xác nhận (Q-447): bắt buộc lý do; không đổi đơn, không đổi hạn đối chiếu (phiếu lập lại tiếp tục
     * mốc của {@link ReconciliationDeadlines}). Phiếu Đã xác nhận chỉ đính chính.
     */
    @Transactional
    public ReconciliationResponse cancel(Long id, String reason) {
        MedicationReconciliation ticket = reconciliationRepo.findById(id).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(ticket.getResidentId());

        if (ticket.getStatus() != ReconciliationStatus.OPEN
                && ticket.getStatus() != ReconciliationStatus.DRAFT
                && ticket.getStatus() != ReconciliationStatus.PENDING_CONFIRMATION) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "INVALID_STATE", "Chỉ hủy được phiếu Mở hoặc Chờ xác nhận (Q-447)");
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "Lý do hủy phiếu bắt buộc (Q-447)");
        }

        ticket.cancel(reason.trim());
        MedicationReconciliation saved = reconciliationRepo.save(ticket);
        return toResponse(saved, itemRepo.findByReconciliationIdOrderByItemOrderAsc(id));
    }

    @Transactional
    public ReconciliationResponse cancel(Long id, String reason, Long currentUserId) {
        return cancel(id, reason);
    }

    @Transactional
    public ReconciliationResponse saveDraft(Long id, Long currentUserId, boolean isDoctor) {
        MedicationReconciliation ticket = reconciliationRepo.findById(id).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(ticket.getResidentId());

        if (!isDoctor) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    "PRESCRIBING_DOCTOR_REQUIRED",
                    "Chỉ bác sĩ mới lưu phiếu ở trạng thái Bản nháp");
        }
        if (ticket.getStatus() != ReconciliationStatus.OPEN
                && ticket.getStatus() != ReconciliationStatus.PENDING_CONFIRMATION
                && ticket.getStatus() != ReconciliationStatus.DRAFT) {
            throw new BusinessException(HttpStatus.CONFLICT, "INVALID_STATE", "Chỉ lưu nháp được phiếu chưa xác nhận");
        }

        ticket.saveAsDraft();
        MedicationReconciliation saved = reconciliationRepo.save(ticket);
        List<ReconciliationItem> items = itemRepo.findByReconciliationIdOrderByItemOrderAsc(id);
        return toResponse(saved, items);
    }

    @Transactional
    public ReconciliationResponse confirm(Long id, Long currentUserId, boolean isDoctor) {
        // BF-07 bước 8 (Q-461): chỉ Bác sĩ xác nhận, được tự xác nhận phiếu do mình lập
        if (!isDoctor) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "DOCTOR_REQUIRED", "Chỉ Bác sĩ được xác nhận phiếu đối chiếu thuốc (BF-07)");
        }
        MedicationReconciliation ticket = reconciliationRepo.findById(id).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(ticket.getResidentId());

        if (ticket.getStatus() != ReconciliationStatus.PENDING_CONFIRMATION
                && ticket.getStatus() != ReconciliationStatus.DRAFT) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "INVALID_STATE", "Phiếu không ở trạng thái Chờ xác nhận (FR-036)");
        }

        Long actualUserId = currentUserId;
        List<ReconciliationItem> items = itemRepo.findByReconciliationIdOrderByItemOrderAsc(id);
        for (ReconciliationItem item : items) {
            if (item.getDecision() == null) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "MISSING_ITEMS",
                        "Chưa có quyết định điều trị của bác sĩ cho tất cả thuốc");
            }
            // Q-503: dòng sinh lô thuốc khi xác nhận phải có kết quả kiểm tra tiếp nhận (BR-M07-30)
            if (requiresIntakeChecks(item) && !item.hasIntakeChecks()) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "INTAKE_CHECKS_REQUIRED",
                        "Dòng " + item.getItemOrder() + ": cần ghi kết quả kiểm tra tiếp nhận thuốc (8 tiêu chí)");
            }
        }

        // Áp dụng quyết định từng dòng trong cùng giao dịch (FR-036):
        // Pass 1: ngừng các đơn cũ trước để không báo trùng hoạt chất oan với chính đơn sắp ngừng (BR-M07-06)
        Instant now = businessTime.now();
        for (ReconciliationItem item : items) {
            if (item.getDecision() == ReconciliationDecision.DISCONTINUE) {
                discontinuePrescriptionAndOpenDoses(item, TerminationReason.DISCONTINUED, now);
            } else if (item.getDecision() == ReconciliationDecision.CHANGE_DOSE) {
                // Thay đổi liều là thay thế đơn (BR-M07-07): đơn mới nối về đơn cũ khi tạo
                discontinuePrescriptionAndOpenDoses(item, TerminationReason.REPLACED, now);
            }
        }
        // Pass 2: tiếp tục đơn treo và tạo mới / thay thế đơn
        for (ReconciliationItem item : items) {
            ReconciliationDecision decision = item.getDecision();
            if (decision == ReconciliationDecision.CONTINUE && createsPrescription(item)) {
                createPrescriptionFromItem(ticket, item, actualUserId, isDoctor);
            } else if (decision == ReconciliationDecision.CONTINUE) {
                resumeSuspendedPrescription(item);
            } else if (decision == ReconciliationDecision.CHANGE_DOSE || decision == ReconciliationDecision.ADD_NEW) {
                createPrescriptionFromItem(ticket, item, actualUserId, isDoctor);
            }
        }

        ticket.confirm(actualUserId, now);
        MedicationReconciliation saved = reconciliationRepo.save(ticket);
        deadlines.complete(ticket.getResidentId());
        return toResponse(saved, items);
    }

    private void resumeSuspendedPrescription(ReconciliationItem item) {
        if (item.getPrescriptionId() == null) {
            return;
        }
        prescriptionRepo.findById(item.getPrescriptionId()).ifPresent(p -> {
            if (p.getStatus() == PrescriptionStatus.SUSPENDED) {
                p.resume();
                prescriptionRepo.save(p);
            }
        });
    }

    /** Ngừng đơn còn mở và hủy các liều chưa đóng của đơn đó. */
    private void discontinuePrescriptionAndOpenDoses(ReconciliationItem item, TerminationReason reason, Instant now) {
        if (item.getPrescriptionId() == null) {
            return;
        }
        prescriptionRepo.findById(item.getPrescriptionId()).ifPresent(p -> {
            if (p.getStatus() != PrescriptionStatus.ACTIVE
                    && p.getStatus() != PrescriptionStatus.SUSPENDED
                    && p.getStatus() != PrescriptionStatus.PENDING_EFFECTIVE) {
                return;
            }
            p.discontinue(reason);
            prescriptionRepo.save(p);
            if (doseRepo == null) {
                return;
            }
            List<MedicationDose> openDoses = doseRepo.findByPrescriptionIdAndStatusIn(
                    p.getId(), List.of(DoseStatus.UPCOMING, DoseStatus.DUE, DoseStatus.LATE, DoseStatus.SUSPENDED));
            for (MedicationDose d : openDoses) {
                d.cancel(DoseCancellationReason.DISCONTINUED, now);
                doseRepo.save(d);
            }
        });
    }

    /** Tạo đơn từ nội dung đơn mới ghi ở dòng và ghi mã đơn vừa tạo vào dòng. */
    /**
     * Dòng tạo đơn khi xác nhận (FR-036): Thêm mới, Thay đổi liều, và Tiếp tục
     * thuốc từ đơn ra viện hoặc thuốc đang dùng khi
     * tiếp nhận (chưa có đơn trong hệ thống, ghi kèm đơn; FR-034a, User Story 4
     * kịch bản 10).
     */
    private static boolean createsPrescription(ReconciliationItem item) {
        ReconciliationDecision decision = item.getDecision();
        return decision == ReconciliationDecision.ADD_NEW
                || decision == ReconciliationDecision.CHANGE_DOSE
                || (decision == ReconciliationDecision.CONTINUE
                        && item.getSource() != ReconciliationItemSource.CURRENT_PRESCRIPTION);
    }

    private void createPrescriptionFromItem(
            MedicationReconciliation ticket, ReconciliationItem item, Long userId, boolean isDoctor) {
        if (item.getNewPrescriptionJson() == null) {
            return;
        }
        try {
            CreatePrescriptionBody newPrescription =
                    objectMapper.readValue(item.getNewPrescriptionJson(), CreatePrescriptionBody.class);
            // Phiếu lập trước khi hồ sơ Đang tiếp nhận: đơn Chờ hiệu lực dấu "chờ tiếp
            // nhận", có hiệu lực tại lệnh
            // Hoàn tất tiếp nhận (FR-034a, Q-57).
            if (residents.status(ticket.getResidentId()) == ResidentStatus.ADMISSION_IN_PROGRESS) {
                newPrescription.setPendingAdmission(true);
            }
            // Thay đổi liều: đơn mới nối về đơn cũ ngay khi tạo (BR-M07-07)
            if (item.getDecision() == ReconciliationDecision.CHANGE_DOSE && item.getPrescriptionId() != null) {
                newPrescription.setReplacesId(item.getPrescriptionId());
            }
            PrescriptionResponse created;
            try {
                created = prescriptionService.createFromReconciliation(
                        PrescriptionService.target(ticket.getResidentId()),
                        ticket.getResidentId(),
                        newPrescription,
                        userId);
            } catch (BusinessException ex) {
                if ("ISSUES_REQUIRE_CONFIRMATION".equals(ex.errorCode())) {
                    Object rawIssues = ex.properties().get("issues");
                    if (rawIssues instanceof List<?> issueList) {
                        List<PrescriptionIssueResponse> withLine = issueList.stream()
                                .filter(PrescriptionIssueResponse.class::isInstance)
                                .map(PrescriptionIssueResponse.class::cast)
                                .map(i -> i.lineNumber() != null
                                        ? i
                                        : new PrescriptionIssueResponse(
                                                i.issueCode(),
                                                i.issueType(),
                                                i.activeIngredient(),
                                                i.duplicatePrescriptionId(),
                                                i.allergyItemId(),
                                                i.severity(),
                                                i.manualReviewRequired(),
                                                item.getItemOrder()))
                                .toList();
                        if (!withLine.isEmpty()) {
                            throw new BusinessException(
                                    ex.status(), ex.errorCode(), ex.getMessage(), Map.of("issues", withLine));
                        }
                    }
                }
                throw ex;
            }
            item.recordCreatedPrescription(created.id());
            bindOrAutoCreateBatch(ticket, item, created, userId, businessTime.now());
            itemRepo.save(item);
        } catch (JsonProcessingException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "ERROR", "Không thể xử lý dữ liệu đơn mới");
        }
    }

    /**
     * Luồng B hướng 1 & 2: gắn lô thuốc đã tiếp nhận sẵn (batchId) hoặc tự sinh lô thuốc mới ở trạng thái Đang sử dụng
     * gắn thẳng với đơn vừa tạo khi Bác sĩ xác nhận đối chiếu.
     */
    private void bindOrAutoCreateBatch(
            MedicationReconciliation ticket,
            ReconciliationItem item,
            PrescriptionResponse created,
            Long userId,
            Instant now) {
        if (familyBatchRepo == null || familyBatchPrescriptionRepo == null) {
            return;
        }
        if (item.getBatchId() != null) {
            FamilyMedicationBatch existingBatch =
                    familyBatchRepo.findById(item.getBatchId()).orElse(null);
            if (existingBatch != null
                    && existingBatch.getResidentId().equals(ticket.getResidentId())
                    && !existingBatch.intakeChecksFailed()
                    && (existingBatch.getExpiryDate() == null
                            || !existingBatch.getExpiryDate().isBefore(businessTime.today()))
                    && existingBatch.getStatus() != FamilyMedicationBatchStatus.DEPLETED
                    && existingBatch.getStatus() != FamilyMedicationBatchStatus.RETURNED
                    && existingBatch.getStatus() != FamilyMedicationBatchStatus.DISPOSED) {
                existingBatch.markInUse(created.medicationId(), now);
                familyBatchRepo.save(existingBatch);
                linkBatchIfAbsent(existingBatch.getId(), created.id(), now);
                item.recordCreatedBatch(existingBatch.getId());
                return;
            }
        }
        // Thay đổi liều: thuốc vẫn là lô đang dùng của đơn cũ, chuyển gắn sang đơn thay thế, không sinh lô mới
        if (item.getDecision() == ReconciliationDecision.CHANGE_DOSE && !item.hasIntakeChecks()) {
            if (item.getPrescriptionId() != null) {
                for (FamilyMedicationPrescription link :
                        familyBatchPrescriptionRepo.findByPrescriptionIdAndBoundToIsNull(item.getPrescriptionId())) {
                    familyBatchRepo
                            .findById(link.getBatchId())
                            .filter(b -> b.getStatus() == FamilyMedicationBatchStatus.IN_USE)
                            .ifPresent(b -> linkBatchIfAbsent(b.getId(), created.id(), now));
                }
            }
            return;
        }
        if (item.hasIntakeChecks() || requiresIntakeChecks(item)) {
            boolean hasExplicitQty = item.getReceivedQuantity() != null
                    && item.getReceivedQuantity().compareTo(java.math.BigDecimal.ZERO) > 0;
            java.math.BigDecimal initialQty = hasExplicitQty ? item.getReceivedQuantity() : java.math.BigDecimal.ONE;
            Medication med = medicationRepo == null
                    ? null
                    : medicationRepo.findById(created.medicationId()).orElse(null);
            String customName = med != null
                    ? med.getName()
                    : (item.getMedicationDescription() != null ? item.getMedicationDescription() : "Thuốc theo toa");
            String customIngredient = med != null ? med.getActiveIngredientText() : null;
            String customConc = (med != null
                            && med.getConcentration() != null
                            && !med.getConcentration().isBlank())
                    ? med.getConcentration()
                    : "-";
            String unit =
                    (item.getReceivedUnit() != null && !item.getReceivedUnit().isBlank())
                            ? item.getReceivedUnit()
                            : (med != null
                                            && med.getUsageUnit() != null
                                            && !med.getUsageUnit().isBlank()
                                    ? med.getUsageUnit()
                                    : "viên");
            java.time.LocalDate expiry = item.getExpiryDate() != null
                    ? item.getExpiryDate()
                    : businessTime.today().plusYears(1);

            // Q-503: lô sinh theo kết quả kiểm tra tiếp nhận ghi trên dòng; có mục Không đạt thì Chỉ giữ hộ,
            // không gắn đơn (BR-M07-30)
            boolean passed = item.intakeChecksPassed();
            FamilyMedicationBatch generated = new FamilyMedicationBatch(
                    ticket.getResidentId(),
                    created.medicationId(),
                    customName,
                    customIngredient,
                    customConc,
                    initialQty,
                    unit,
                    expiry,
                    passed ? "Đạt kiểm tra khi đối chiếu" : "Có mục Không đạt khi đối chiếu",
                    true,
                    null,
                    DelivererType.FAMILY_MEMBER,
                    null,
                    "Gia đình gửi cùng đơn đối chiếu",
                    null,
                    null,
                    userId,
                    now,
                    passed ? FamilyMedicationBatchStatus.IN_USE : FamilyMedicationBatchStatus.HOLD_ONLY,
                    passed ? null : "Có mục kiểm tra tiếp nhận Không đạt khi đối chiếu",
                    now);
            generated.recordIntakeChecks(
                    item.getLabelOk(), item.getExpiryOk(), item.getPackagingOk(), item.getNameOk());
            FamilyMedicationBatch savedBatch = familyBatchRepo.save(generated);
            if (passed) {
                linkBatchIfAbsent(savedBatch.getId(), created.id(), now);
            }
            item.recordCreatedBatch(savedBatch.getId());
        }
    }

    /**
     * Dòng Thêm mới thuốc do gia đình gửi mà chưa kèm lô đã tiếp nhận: khi xác nhận sẽ sinh lô thuốc, nên phải có
     * kết quả kiểm tra tiếp nhận (Q-503). Dòng tạo đơn khác chỉ sinh lô khi đã ghi kết quả kiểm tra.
     */
    private boolean requiresIntakeChecks(ReconciliationItem item) {
        if (item.getDecision() != ReconciliationDecision.ADD_NEW
                || item.getBatchId() != null
                || item.getNewPrescriptionJson() == null) {
            return false;
        }
        if (item.getReceivedQuantity() != null && item.getReceivedQuantity().signum() > 0) {
            return true;
        }
        try {
            CreatePrescriptionBody np =
                    objectMapper.readValue(item.getNewPrescriptionJson(), CreatePrescriptionBody.class);
            // Cùng mặc định với PrescriptionService: không ghi nguồn là thuốc gia đình gửi
            String src = np.getMedicationSource() == null
                    ? ""
                    : np.getMedicationSource().toUpperCase();
            return !"VIEN".equals(src) && !"FACILITY".equals(src);
        } catch (JsonProcessingException e) {
            return false;
        }
    }

    private void linkBatchIfAbsent(Long batchId, Long prescriptionId, Instant now) {
        boolean already = familyBatchPrescriptionRepo.findByBatchIdAndBoundToIsNull(batchId).stream()
                .anyMatch(l -> Objects.equals(l.getPrescriptionId(), prescriptionId));
        if (!already) {
            familyBatchPrescriptionRepo.save(new FamilyMedicationPrescription(batchId, prescriptionId, now));
        }
    }

    @Override
    @Transactional
    public void attachReceivedBatchToReconciliation(
            long residentId, FamilyMedicationBatch batch, ReconciliationOrderBody order, long nurseAccountId) {
        residentMedicationLock.lock(residentId);
        Instant now = businessTime.now();

        MedicationReconciliation ticket =
                reconciliationRepo.findOpenOrPendingByResidentId(residentId).orElse(null);
        // Phiếu đang Mở do người khác soạn dở thì chỉ thêm dòng, không tự gửi Bác sĩ thay họ
        boolean newTicket = ticket == null;
        List<ReconciliationItem> items;
        if (ticket == null) {
            ReconciliationReason reason = resolveIntakeReason(residentId, order.getReason());
            String reasonDetail = order.getReasonDetail();
            if (reason == ReconciliationReason.PROFESSIONAL_REQUEST
                    && (reasonDetail == null || reasonDetail.isBlank())) {
                reasonDetail = "Tiếp nhận thuốc định kỳ / theo toa gửi bác sĩ đối chiếu";
            }
            Instant deadlineAt = reason == ReconciliationReason.PROFESSIONAL_REQUEST
                    ? null
                    : deadlines.currentDeadline(residentId).orElse(null);
            ticket = new MedicationReconciliation(
                    residentId, reason, reasonDetail, deadlineAt, nurseAccountId, now, now);
            ticket.updateMetadata(
                    order.getFacilityName(),
                    order.getPrescriberName(),
                    order.getPrescribedAt(),
                    order.getComparisonSource() != null
                                    && !order.getComparisonSource().isBlank()
                            ? order.getComparisonSource()
                            : "Thuốc kèm toa gia đình gửi",
                    order.getAttachmentFileId(),
                    order.getAttachmentName(),
                    order.getNurseNote(),
                    null);
            ticket = reconciliationRepo.save(ticket);
            items = new ArrayList<>();
        } else {
            ticket.updateMetadata(
                    firstNonBlank(ticket.getFacilityName(), order.getFacilityName()),
                    firstNonBlank(ticket.getPrescriberName(), order.getPrescriberName()),
                    ticket.getPrescribedAt() != null ? ticket.getPrescribedAt() : order.getPrescribedAt(),
                    firstNonBlank(ticket.getComparisonSource(), order.getComparisonSource()),
                    ticket.getAttachmentFileId() != null ? ticket.getAttachmentFileId() : order.getAttachmentFileId(),
                    firstNonBlank(ticket.getAttachmentName(), order.getAttachmentName()),
                    mergeNotes(ticket.getNurseNote(), order.getNurseNote()),
                    ticket.getDoctorConclusion());
            ticket = reconciliationRepo.save(ticket);
            items = new ArrayList<>(itemRepo.findByReconciliationIdOrderByItemOrderAsc(ticket.getId()));
        }

        // Bảo đảm mọi đơn hiện hành đều có mặt trong phiếu (BR-M07-25) trước khi gửi Bác sĩ
        Set<Long> coveredPrescriptionIds = items.stream()
                .map(ReconciliationItem::getPrescriptionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<Prescription> currentPrescriptions = prescriptionRepo.findByResidentIdAndStatusIn(
                residentId,
                List.of(PrescriptionStatus.ACTIVE, PrescriptionStatus.SUSPENDED, PrescriptionStatus.PENDING_EFFECTIVE));
        int nextOrder =
                items.stream().mapToInt(ReconciliationItem::getItemOrder).max().orElse(0) + 1;
        for (Prescription existing : currentPrescriptions) {
            if (!coveredPrescriptionIds.contains(existing.getId())) {
                Medication existingMed = medicationRepo == null
                        ? null
                        : medicationRepo.findById(existing.getMedicationId()).orElse(null);
                ReconciliationItem currentRow = new ReconciliationItem(
                        ticket.getId(),
                        nextOrder++,
                        ReconciliationItemSource.CURRENT_PRESCRIPTION,
                        existing.getId(),
                        null,
                        existingMed != null ? existingMed.getName() : "Đơn #" + existing.getId(),
                        null,
                        null,
                        null,
                        nurseAccountId,
                        now,
                        now);
                currentRow.setNurseFinding("NO_CHANGE");
                currentRow.setComparisonSummary("Giữ nguyên theo đơn hiện tại");
                items.add(itemRepo.save(currentRow));
            }
        }

        // Thêm dòng thuốc mới tiếp nhận kèm lô & đơn thuốc dự kiến
        CreatePrescriptionBody np = order.getNewPrescription();
        if (np != null && np.getMedicationId() == null) {
            np.setMedicationId(batch.getMedicationId());
        }
        if (np != null && (np.getDosageUnit() == null || np.getDosageUnit().isBlank())) {
            np.setDosageUnit(batch.getUnit());
        }
        if (np != null && np.getPrescriber() == null) {
            var pb = new com.eldercare.backend.medication.internal.prescription.domain.PrescriberBody();
            pb.setType("EXTERNAL");
            pb.setFacilityName(order.getFacilityName());
            pb.setPrescriberName(order.getPrescriberName());
            pb.setPrescribedAt(order.getPrescribedAt() != null ? order.getPrescribedAt() : businessTime.today());
            pb.setPrescriptionFileId(order.getAttachmentFileId());
            np.setPrescriber(pb);
        }
        String newPrescriptionJson = null;
        if (np != null) {
            try {
                newPrescriptionJson = objectMapper.writeValueAsString(np);
            } catch (JsonProcessingException e) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "Dữ liệu đơn thuốc kèm theo không hợp lệ");
            }
        }

        String medDesc = batch.getCustomName() != null
                ? batch.getCustomName()
                        + (batch.getCustomConcentration() != null
                                        && !batch.getCustomConcentration().isBlank()
                                ? " " + batch.getCustomConcentration()
                                : "")
                : "Lô thuốc #" + batch.getId();
        ReconciliationItem newItem = new ReconciliationItem(
                ticket.getId(),
                nextOrder,
                ReconciliationItemSource.DISCHARGE_PRESCRIPTION,
                null,
                null,
                medDesc,
                null,
                null,
                newPrescriptionJson,
                nurseAccountId,
                now,
                now);
        newItem.setNurseFinding("NEW_MEDICATION");
        newItem.setComparisonSummary(formatComparisonSummary(batch, np));
        newItem.setBatchId(batch.getId());
        newItem.setReceivedQuantity(batch.getInitialQuantity());
        newItem.setReceivedUnit(batch.getUnit());
        newItem.setExpiryDate(batch.getExpiryDate());
        itemRepo.save(newItem);

        ticket = reconciliationRepo.findById(ticket.getId()).orElse(ticket);
        if (newTicket && ticket.getStatus() == ReconciliationStatus.OPEN) {
            ticket.submit(nurseAccountId, now);
            reconciliationRepo.save(ticket);
        }
    }

    private ReconciliationReason resolveIntakeReason(long residentId, String requestedReason) {
        if (requestedReason != null && !requestedReason.isBlank()) {
            ReconciliationReason parsed = parseReason(requestedReason);
            if (parsed == ReconciliationReason.ADMISSION
                    && !reconciliationRepo.findByResidentId(residentId).stream()
                            .filter(t -> t.getReason() == ReconciliationReason.ADMISSION
                                    && t.getStatus() != ReconciliationStatus.CANCELLED)
                            .findAny()
                            .isEmpty()) {
                return ReconciliationReason.PROFESSIONAL_REQUEST;
            }
            return parsed;
        }
        boolean hasAdmission =
                residents != null && residents.status(residentId) == ResidentStatus.ADMISSION_IN_PROGRESS;
        boolean alreadyHasAdmissionTicket = reconciliationRepo.findByResidentId(residentId).stream()
                .anyMatch(t -> t.getReason() == ReconciliationReason.ADMISSION
                        && t.getStatus() != ReconciliationStatus.CANCELLED);
        if (hasAdmission && !alreadyHasAdmissionTicket) {
            return ReconciliationReason.ADMISSION;
        }
        return ReconciliationReason.PROFESSIONAL_REQUEST;
    }

    private static String firstNonBlank(String a, String b) {
        return (a != null && !a.isBlank()) ? a : b;
    }

    private static String mergeNotes(String a, String b) {
        if (a == null || a.isBlank()) {
            return b;
        }
        if (b == null || b.isBlank() || a.contains(b)) {
            return a;
        }
        return a + "\n" + b;
    }

    private static String formatComparisonSummary(FamilyMedicationBatch batch, CreatePrescriptionBody np) {
        List<String> parts = new ArrayList<>();
        if (batch.getCustomConcentration() != null
                && !batch.getCustomConcentration().isBlank()) {
            parts.add(batch.getCustomConcentration());
        }
        if (np != null && np.getDosage() != null) {
            parts.add(np.getDosage().stripTrailingZeros().toPlainString() + " " + batch.getUnit());
        }
        if (np != null && np.getRoute() != null && !np.getRoute().isBlank()) {
            parts.add(np.getRoute());
        }
        if (np != null
                && np.getFrequency() != null
                && np.getFrequency().getTimedSlots() != null
                && !np.getFrequency().getTimedSlots().isEmpty()) {
            parts.add(String.join(", ", np.getFrequency().getTimedSlots()));
        }
        return "[Theo toa kèm lô #" + batch.getId() + "] " + String.join(" · ", parts);
    }

    @Transactional
    public ReconciliationCorrectionResponse proposeCorrection(Long id, ProposeCorrectionBody body, Long currentUserId) {
        MedicationReconciliation ticket = reconciliationRepo.findById(id).orElseThrow(NotFoundException::new);

        if (ticket.getStatus() != ReconciliationStatus.CONFIRMED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "INVALID_STATE", "Chỉ có thể đề nghị đính chính phiếu đã xác nhận (FR-039)");
        }

        Long actualUserId = currentUserId;

        // Chỉ người lập, người gửi hoặc người xác nhận phiếu mới được đề nghị đính
        // chính
        boolean isParticipant = Objects.equals(ticket.getCreatedById(), actualUserId)
                || Objects.equals(ticket.getSubmittedById(), actualUserId)
                || Objects.equals(ticket.getConfirmedById(), actualUserId);

        if (!isParticipant) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    "FORBIDDEN",
                    "Chỉ người liên quan phiếu mới được đề nghị đính chính (BR-M07-17)");
        }

        if (body.getReason() == null || body.getReason().isBlank()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "Lý do đính chính là bắt buộc (FR-039)");
        }

        String jsonContent;
        try {
            jsonContent = objectMapper.writeValueAsString(body.getCorrectedContent());
        } catch (JsonProcessingException e) {
            throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "Nội dung đúng không hợp lệ");
        }

        ReconciliationCorrectionRequest req = new ReconciliationCorrectionRequest(
                id, jsonContent, body.getReason(), actualUserId, businessTime.now(), businessTime.now());
        ReconciliationCorrectionRequest saved = correctionRepo.save(req);

        ReconciliationCorrectionResponse res = new ReconciliationCorrectionResponse();
        res.setId(saved.getId());
        res.setReconciliationId(saved.getReconciliationId());
        res.setCorrectedContent(body.getCorrectedContent());
        res.setReason(saved.getReason());
        res.setStatus(saved.getStatus().name());
        res.setCreatedById(saved.getCreatedById());
        res.setCreatedAt(saved.getCreatedAt());
        return res;
    }

    @Transactional
    public ReconciliationCorrectionResponse confirmCorrection(Long correctionId, Long currentUserId) {
        ReconciliationCorrectionRequest req =
                correctionRepo.findById(correctionId).orElseThrow(NotFoundException::new);

        if (req.getStatus() != ReconciliationCorrectionStatus.PENDING_CONFIRMATION) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "INVALID_STATE", "Đề nghị đính chính không ở trạng thái Chờ xác nhận");
        }

        Long actualUserId = currentUserId;
        if (Objects.equals(req.getCreatedById(), actualUserId)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "TWO_PERSON_RULE",
                    "Người xác nhận đính chính phải khác người lập đề nghị (BR-M07-17)");
        }

        req.confirm(actualUserId, businessTime.now(), correctionId);
        ReconciliationCorrectionRequest saved = correctionRepo.save(req);

        ReconciliationCorrectionResponse res = new ReconciliationCorrectionResponse();
        res.setId(saved.getId());
        res.setReconciliationId(saved.getReconciliationId());
        res.setReason(saved.getReason());
        res.setStatus(saved.getStatus().name());
        res.setCreatedById(saved.getCreatedById());
        res.setCreatedAt(saved.getCreatedAt());
        res.setConfirmedById(saved.getConfirmedById());
        res.setConfirmedAt(saved.getConfirmedAt());
        return res;
    }

    @Transactional
    public ReconciliationCorrectionResponse rejectCorrection(Long correctionId, String reason, Long currentUserId) {
        ReconciliationCorrectionRequest req =
                correctionRepo.findById(correctionId).orElseThrow(NotFoundException::new);

        if (req.getStatus() != ReconciliationCorrectionStatus.PENDING_CONFIRMATION) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "INVALID_STATE", "Đề nghị đính chính không ở trạng thái Chờ xác nhận");
        }

        Long actualUserId = currentUserId;
        req.reject(actualUserId, businessTime.now(), reason);
        ReconciliationCorrectionRequest saved = correctionRepo.save(req);

        ReconciliationCorrectionResponse res = new ReconciliationCorrectionResponse();
        res.setId(saved.getId());
        res.setReconciliationId(saved.getReconciliationId());
        res.setReason(saved.getReason());
        res.setStatus(saved.getStatus().name());
        res.setCreatedById(saved.getCreatedById());
        res.setCreatedAt(saved.getCreatedAt());
        res.setConfirmedById(saved.getConfirmedById());
        res.setConfirmedAt(saved.getConfirmedAt());
        return res;
    }

    // --- Helpers ---

    private ReconciliationReason parseReason(String reasonStr) {
        if (reasonStr == null) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "Lý do đối chiếu không được để trống");
        }
        return switch (reasonStr.toUpperCase()) {
            case "TIEP_NHAN", "ADMISSION" -> ReconciliationReason.ADMISSION;
            case "TRO_VE_BENH_VIEN", "HOSPITAL_RETURN" -> ReconciliationReason.HOSPITAL_RETURN;
            case "THEO_YEU_CAU_CHUYEN_MON", "PROFESSIONAL_REQUEST" -> ReconciliationReason.PROFESSIONAL_REQUEST;
            default ->
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "Lý do không hợp lệ: " + reasonStr);
        };
    }

    /**
     * Dòng Ngừng, Thay đổi liều của người không phải Bác sĩ có quyền kê đơn hợp lệ
     * ({@link PrescribingAuthority}) (FR-005): lý do ghi căn cứ từ cơ sở kê bên
     * ngoài, đơn thay thế là đơn bên ngoài có cơ sở kê (bảng FR-035, FR-006,
     * Q-411). Nội dung căn cứ do người xác nhận
     * kiểm.
     */
    private static void requireExternalBasis(ReconciliationDecision decision, ReconciliationItemBody line) {
        if (decision != ReconciliationDecision.DISCONTINUE && decision != ReconciliationDecision.CHANGE_DOSE) {
            return;
        }
        boolean hasBasis = line.getReason() != null && !line.getReason().isBlank();
        var replacement = line.getNewPrescription();
        boolean internalReplacement = replacement != null
                && (replacement.getPrescriber() == null
                        || !"EXTERNAL"
                                .equalsIgnoreCase(replacement.getPrescriber().getType()));
        if (!hasBasis || internalReplacement) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "EXTERNAL_BASIS_REQUIRED",
                    "Dòng Ngừng, Thay đổi liều của người không có quyền kê đơn phải ghi căn cứ từ cơ sở kê bên ngoài"
                            + " (cơ sở, người, ngày) trong lý do; đơn thay thế phải là đơn bên ngoài có cơ sở kê (Q-411)");
        }
    }

    private ReconciliationItemSource parseSource(String sourceStr) {
        if (sourceStr == null) {
            return ReconciliationItemSource.CURRENT_PRESCRIPTION;
        }
        return switch (sourceStr.toUpperCase()) {
            case "DON_HIEN_CO", "CURRENT_PRESCRIPTION", "EXISTING_PRESCRIPTION" ->
                ReconciliationItemSource.CURRENT_PRESCRIPTION;
            case "DON_RA_VIEN", "DISCHARGE_PRESCRIPTION" -> ReconciliationItemSource.DISCHARGE_PRESCRIPTION;
            case "THUOC_DANG_DUNG_TIEP_NHAN", "ADMISSION_CURRENT_MEDICATION", "ADMISSION_MEDICATION" ->
                ReconciliationItemSource.ADMISSION_CURRENT_MEDICATION;
            default -> ReconciliationItemSource.CURRENT_PRESCRIPTION;
        };
    }

    private ReconciliationDecision parseDecision(String decisionStr) {
        return switch (decisionStr.toUpperCase()) {
            case "TIEP_TUC", "CONTINUE" -> ReconciliationDecision.CONTINUE;
            case "NGUNG", "DISCONTINUE" -> ReconciliationDecision.DISCONTINUE;
            case "THAY_DOI_LIEU", "CHANGE_DOSE", "CHANGE_DOSAGE" -> ReconciliationDecision.CHANGE_DOSE;
            case "THEM_MOI", "ADD_NEW" -> ReconciliationDecision.ADD_NEW;
            default ->
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "Quyết định không hợp lệ: " + decisionStr);
        };
    }

    private ReconciliationResponse toResponse(MedicationReconciliation t, List<ReconciliationItem> items) {
        ReconciliationResponse res = new ReconciliationResponse();
        res.setId(t.getId());
        res.setResidentId(t.getResidentId());
        res.setReason(t.getReason().name());
        res.setReasonDetail(t.getReasonDetail());
        res.setFacilityName(t.getFacilityName());
        res.setPrescriberName(t.getPrescriberName());
        res.setPrescribedAt(t.getPrescribedAt());
        res.setComparisonSource(t.getComparisonSource());
        res.setAttachmentFileId(t.getAttachmentFileId());
        res.setAttachmentName(t.getAttachmentName());
        res.setNurseNote(t.getNurseNote());
        res.setDoctorConclusion(t.getDoctorConclusion());
        res.setStatus(t.getStatus().name());
        res.setDeadlineAt(t.getDeadlineAt());
        res.setOverdue(t.getOverdueAt() != null
                || (t.getDeadlineAt() != null && t.getDeadlineAt().isBefore(businessTime.now())));
        res.setCreatedBy(String.valueOf(t.getCreatedById()));
        if (t.getSubmittedById() != null) {
            res.setSubmittedBy(String.valueOf(t.getSubmittedById()));
        }
        if (t.getConfirmedById() != null) {
            res.setConfirmedBy(String.valueOf(t.getConfirmedById()));
        }
        res.setReturnReason(t.getReturnReason());
        res.setCancelReason(t.getCancelReason());
        res.setVersion(t.getVersion());

        List<ReconciliationItemResponse> itemResponses = new ArrayList<>();
        if (items != null) {
            for (ReconciliationItem item : items) {
                ReconciliationItemResponse ir = new ReconciliationItemResponse();
                ir.setId(item.getId());
                ir.setSource(item.getSource().name());
                ir.setPrescriptionId(item.getPrescriptionId());
                ir.setAdmissionMedicationItemId(item.getAdmissionMedicationItemId());
                ir.setMedicationDescription(item.getMedicationDescription());
                ir.setDecision(item.getDecision() != null ? item.getDecision().name() : null);
                ir.setNurseFinding(item.getNurseFinding());
                ir.setComparisonSummary(item.getComparisonSummary());
                ir.setLastHospitalDoseAt(item.getLastHospitalDoseAt());
                ir.setReason(item.getReason());
                ir.setDiscontinuedOutsideTicket(item.isDiscontinuedOutsideTicket());
                ir.setCreatedPrescriptionId(item.getCreatedPrescriptionId());
                ir.setBatchId(item.getBatchId());
                ir.setReceivedQuantity(item.getReceivedQuantity());
                ir.setReceivedUnit(item.getReceivedUnit());
                ir.setExpiryDate(item.getExpiryDate());
                ir.setCreatedBatchId(item.getCreatedBatchId());
                ir.setLabelOk(item.getLabelOk());
                ir.setExpiryOk(item.getExpiryOk());
                ir.setPackagingOk(item.getPackagingOk());
                ir.setNameOk(item.getNameOk());

                if (item.getNewPrescriptionJson() != null) {
                    try {
                        ir.setNewPrescription(
                                objectMapper.readValue(item.getNewPrescriptionJson(), CreatePrescriptionBody.class));
                    } catch (JsonProcessingException ignored) {
                    }
                }
                itemResponses.add(ir);
            }
        }
        res.setItems(itemResponses);

        List<String> actions = new ArrayList<>();
        if (t.getStatus() == ReconciliationStatus.OPEN) {
            actions.add("CAP_NHAT_DONG");
            actions.add("GUI_XAC_NHAN");
            actions.add("LUU_NHAP");
            actions.add("HUY");
        } else if (t.getStatus() == ReconciliationStatus.DRAFT) {
            actions.add("CAP_NHAT_DONG");
            actions.add("LUU_NHAP");
            actions.add("XAC_NHAN");
            if (t.getSubmittedById() != null) {
                actions.add("TRA_LAI");
            }
            actions.add("HUY");
        } else if (t.getStatus() == ReconciliationStatus.PENDING_CONFIRMATION) {
            actions.add("LUU_NHAP");
            if (t.getSubmittedById() != null) {
                actions.add("TRA_LAI");
            }
            actions.add("XAC_NHAN");
            actions.add("HUY");
        } else if (t.getStatus() == ReconciliationStatus.CONFIRMED) {
            actions.add("DE_NGHI_DINH_CHINH");
        }
        res.setPermittedActions(actions);

        if (t.getId() != null) {
            res.setCorrections(correctionRepo.findByReconciliationId(t.getId()).stream()
                    .sorted(java.util.Comparator.comparing(ReconciliationCorrectionRequest::getId)
                            .reversed())
                    .map(this::toCorrectionResponse)
                    .toList());
        }
        return res;
    }

    /** Một đề nghị đính chính để hiện trên phiếu (FR-039; 006 T076). */
    private ReconciliationCorrectionResponse toCorrectionResponse(ReconciliationCorrectionRequest req) {
        ReconciliationCorrectionResponse res = new ReconciliationCorrectionResponse();
        res.setId(req.getId());
        res.setReconciliationId(req.getReconciliationId());
        if (req.getCorrectedContentJson() != null) {
            try {
                res.setCorrectedContent(objectMapper.readValue(
                        req.getCorrectedContentJson(),
                        new com.fasterxml.jackson.core.type.TypeReference<java.util.Map<String, Object>>() {}));
            } catch (JsonProcessingException ignored) {
            }
        }
        res.setReason(req.getReason());
        res.setStatus(req.getStatus().name());
        res.setCreatedById(req.getCreatedById());
        res.setCreatedAt(req.getCreatedAt());
        res.setConfirmedById(req.getConfirmedById());
        res.setConfirmedAt(req.getConfirmedAt());
        res.setReturnReason(req.getReturnReason());
        return res;
    }
}
