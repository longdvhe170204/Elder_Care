package com.eldercare.backend.medication.internal.dose.service;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.api.events.BilledSource;
import com.eldercare.backend.medication.api.events.MedicationBilledEvent;
import com.eldercare.backend.medication.internal.dose.domain.PrnAdministration;
import com.eldercare.backend.medication.internal.dose.domain.PrnAdministrationResponse;
import com.eldercare.backend.medication.internal.dose.domain.PrnHistoryResponse;
import com.eldercare.backend.medication.internal.dose.domain.RecordPrnBody;
import com.eldercare.backend.medication.internal.dose.persistence.PrnAdministrationRepository;
import com.eldercare.backend.medication.internal.family.service.FamilyMedicationService;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ResidentMedicationLock;
import com.eldercare.backend.roombedallocation.api.ResidentLocationApi;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business service for PRN medication administrations with interval and 24-hour rolling limit checks (FR-024, FR-025, FR-025a, BR-M07-04).
 */
@Service
public class PrnMedicationService {

    private final PrnAdministrationRepository prnRepo;
    private final PrescriptionRepository prescriptionRepo;
    private final ResidentMedicationLock residentMedicationLock;
    private final BusinessTime businessTime;
    private final FamilyMedicationService familyMedication;
    private final ApplicationEventPublisher events;
    private final ResidentLocationApi locations;
    private final DoseAssigneeResolver assigneeResolver;

    public PrnMedicationService(
            PrnAdministrationRepository prnRepo,
            PrescriptionRepository prescriptionRepo,
            ResidentMedicationLock residentMedicationLock,
            BusinessTime businessTime,
            FamilyMedicationService familyMedication,
            ApplicationEventPublisher events,
            ResidentLocationApi locations) {
        this(
                prnRepo,
                prescriptionRepo,
                residentMedicationLock,
                businessTime,
                familyMedication,
                events,
                locations,
                null);
    }

    /** Constructor cho test đơn vị: phụ thuộc tùy chọn gán qua setter. */
    public PrnMedicationService(
            PrnAdministrationRepository prnRepo,
            PrescriptionRepository prescriptionRepo,
            ResidentMedicationLock residentMedicationLock,
            BusinessTime businessTime,
            FamilyMedicationService familyMedication,
            ApplicationEventPublisher events,
            ResidentLocationApi locations,
            DoseAssigneeResolver assigneeResolver) {
        this(
                prnRepo,
                prescriptionRepo,
                residentMedicationLock,
                businessTime,
                familyMedication,
                events,
                locations,
                assigneeResolver,
                null,
                null);
    }

    @Autowired
    public PrnMedicationService(
            PrnAdministrationRepository prnRepo,
            PrescriptionRepository prescriptionRepo,
            ResidentMedicationLock residentMedicationLock,
            BusinessTime businessTime,
            FamilyMedicationService familyMedication,
            ApplicationEventPublisher events,
            ResidentLocationApi locations,
            DoseAssigneeResolver assigneeResolver,
            @org.springframework.context.annotation.Lazy
                    com.eldercare.backend.administration.account.api.AccountApi accounts,
            @org.springframework.context.annotation.Lazy
                    com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository medications) {
        this.accounts = accounts;
        this.medications = medications;
        this.prnRepo = prnRepo;
        this.prescriptionRepo = prescriptionRepo;
        this.residentMedicationLock = residentMedicationLock;
        this.businessTime = businessTime;
        this.familyMedication = familyMedication;
        this.events = events;
        this.locations = locations;
        this.assigneeResolver = assigneeResolver;
    }

    // Q-512: kiểm người đồng ý là Bác sĩ, tìm nhân viên để báo; tên thuốc cho thông báo người thân
    private com.eldercare.backend.administration.account.api.AccountApi accounts;
    private com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository medications;

    public void setAccounts(com.eldercare.backend.administration.account.api.AccountApi accounts) {
        this.accounts = accounts;
    }

    public void setMedications(
            com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository medications) {
        this.medications = medications;
    }

    private static final Map<String, String> MEASUREMENT_NAMES = Map.of(
            "BODY_TEMPERATURE", "Nhiệt độ",
            "BLOOD_PRESSURE", "Huyết áp tâm thu",
            "HEART_RATE", "Mạch",
            "BLOOD_GLUCOSE", "Đường huyết",
            "SPO2", "SpO2");

    /**
     * Q-512: lần dùng cần Bác sĩ đồng ý khi đơn có dấu "Cần Bác sĩ đồng ý" hoặc chỉ số đo nằm ngoài điều kiện của đơn
     * (cảnh báo, không khóa). Trả lý do (ORDER_REQUIRES, CONDITION_NOT_MET, BOTH) hoặc null.
     */
    static String doctorAgreementReason(
            Prescription prescription, List<com.eldercare.backend.medication.api.dto.DoseMeasurement> given) {
        boolean order = prescription.isRequiresDoctorAgreement();
        boolean condition = false;
        if (given != null) {
            for (var c : com.eldercare.backend.medication.internal.prescription.domain.PrescriptionResponse
                    .parseMeasurementConditions(prescription.getMeasurementConditions())) {
                for (var m : given) {
                    if (m == null
                            || m.value() == null
                            || c.metric() == null
                            || !c.metric().equals(m.code())) {
                        continue;
                    }
                    if ((c.minValue() != null && m.value().compareTo(c.minValue()) < 0)
                            || (c.maxValue() != null && m.value().compareTo(c.maxValue()) > 0)) {
                        condition = true;
                    }
                }
            }
        }
        return order && condition ? "BOTH" : order ? "ORDER_REQUIRES" : condition ? "CONDITION_NOT_MET" : null;
    }

    private String medicationName(Prescription prescription) {
        if (medications == null || prescription.getMedicationId() == null) {
            return "thuốc dùng khi cần";
        }
        return medications
                .findById(prescription.getMedicationId())
                .map(m -> m.getConcentration() == null || m.getConcentration().isBlank()
                        ? m.getName()
                        : m.getName() + " " + m.getConcentration())
                .orElse("thuốc dùng khi cần");
    }

    private static String measurementsText(List<com.eldercare.backend.medication.api.dto.DoseMeasurement> given) {
        if (given == null || given.isEmpty()) {
            return null;
        }
        return String.join(
                ", ",
                given.stream()
                        .filter(m -> m != null && m.code() != null && m.value() != null)
                        .map(m -> MEASUREMENT_NAMES.getOrDefault(m.code(), m.code()) + " "
                                + m.value().stripTrailingZeros().toPlainString())
                        .toList());
    }

    @Transactional
    public PrnAdministrationResponse recordPrn(Long prescriptionId, RecordPrnBody body, Long currentUserId) {

        Prescription prescription = prescriptionRepo.findById(prescriptionId).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(prescription.getResidentId());

        if (prescription.getPrescriptionType() != PrescriptionType.PRN) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "INVALID_PRESCRIPTION_TYPE",
                    "Prescription is not a PRN (as-needed) type");
        }

        if (prescription.getStatus() != PrescriptionStatus.ACTIVE) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "INVALID_STATE", "PRN prescription is not in ACTIVE status");
        }

        // FR-044 (Q-393): nguồn gia đình gửi cần còn lô Được sử dụng chưa hết hạn; lần ghi theo báo lại (đang vắng)
        // không áp
        if (prescription.getMedicationSource() == MedicationSource.FAMILY_SENT
                && body.getReportedBy() == null
                && !familyMedication.hasUsableBatch(prescription.getResidentId(), prescriptionId)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "NO_MEDICATION_AVAILABLE",
                    "Đơn không còn lô thuốc gia đình gửi Được sử dụng chưa hết hạn dùng (FR-044)");
        }

        if (body.getReason() == null || body.getReason().isBlank()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "PRN reason is required (FR-024)");
        }

        if (body.getDosage() == null || body.getDosage().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "PRN dosage must be greater than 0");
        }

        if (prescription.getDosage() != null && body.getDosage().compareTo(prescription.getDosage()) > 0) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "EXCEEDS_PRESCRIBED_DOSE",
                    "Dosage (" + body.getDosage() + ") exceeds maximum single dose in prescription ("
                            + prescription.getDosage() + ")");
        }

        // Q-514: chỉ số đo trước khi dùng ghi nếu có, không bắt buộc; ngoài hướng dẫn mà chưa có Bác sĩ đồng ý thì vẫn
        // lưu và báo Bác sĩ trực (không chặn)
        String measurementsJson = PreDoseMeasurements.collect(body.getMeasurements());
        String agreementReason =
                body.getReportedBy() == null ? doctorAgreementReason(prescription, body.getMeasurements()) : null;
        if (body.getAgreedDoctorId() != null
                && accounts != null
                && !accounts.hasRole(body.getAgreedDoctorId(), com.eldercare.backend.common.Role.DOCTOR)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "Người đồng ý cho dùng phải là Bác sĩ (Q-512)");
        }

        Instant now = businessTime.now();
        // Thời điểm dùng do người ghi nhập (api-006 administeredAt); bản ngoại tuyến dùng giờ thiết bị
        Instant adminTime = body.getAdministeredAt() != null
                ? body.getAdministeredAt()
                : body.getOfflineDeviceTime() != null ? body.getOfflineDeviceTime() : now;
        Long floorAreaId = locations
                .at(prescription.getResidentId(), adminTime)
                .map(location -> location.floorId())
                .orElse(null);
        // Điều dưỡng phụ trách trực tiếp (kể cả ghi ngoại tuyến, ghi theo báo lại: các bản này kiểm theo giờ dùng)
        if (assigneeResolver != null) {
            assigneeResolver.requireAuthorizedNurse(
                    prescription.getResidentId(),
                    floorAreaId,
                    currentUserId,
                    body.isRecordedAfterDisconnect() ? adminTime : now);
        }

        // Collect all prescription IDs in the replacement chain (BR-M07-04)
        Set<Long> chainPrescriptionIds = getReplacementChainIds(prescription);

        // Check PRN limits
        Instant earliestAllowed = null;
        boolean limitExceeded = false;
        List<String> violations = new java.util.ArrayList<>();

        // 1. Minimum interval between doses (minIntervalMinutes)
        Integer minInterval = prescription.getMinIntervalMinutes();
        if (minInterval != null && minInterval > 0) {
            List<PrnAdministration> recentList =
                    prnRepo.findInWindow(chainPrescriptionIds, adminTime.minus(Duration.ofMinutes(minInterval)));
            if (!recentList.isEmpty()) {
                PrnAdministration mostRecent = recentList.get(0);
                Instant minAvailable = mostRecent.getAdministeredAt().plus(Duration.ofMinutes(minInterval));
                if (minAvailable.isAfter(adminTime)) {
                    limitExceeded = true;
                    violations.add("MIN_INTERVAL");
                    earliestAllowed = minAvailable;
                }
            }
        }

        // 2. Maximum doses in rolling 24-hour window (maxDosesPer24h)
        Integer maxDoses = prescription.getMaxDosesPer24h();
        if (maxDoses != null && maxDoses > 0) {
            Instant window24hStart = adminTime.minus(Duration.ofHours(24));
            List<PrnAdministration> list24h = prnRepo.findInWindow(chainPrescriptionIds, window24hStart);
            if (list24h.size() >= maxDoses) {
                limitExceeded = true;
                violations.add("MAX_PER_24H");
                // Expiry time of the oldest dose within the max-dose window
                PrnAdministration oldestInMaxWindow = list24h.get(maxDoses - 1);
                Instant maxAvailable = oldestInMaxWindow.getAdministeredAt().plus(Duration.ofHours(24));
                if (earliestAllowed == null || maxAvailable.isAfter(earliestAllowed)) {
                    earliestAllowed = maxAvailable;
                }
            }
        }

        if (limitExceeded) {
            if (body.isReported()) {
                // Saved but flagged limitExceeded = true (FR-027)
            } else {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "PRN_LIMIT_EXCEEDED",
                        earliestAllowed != null
                                ? "Chưa đủ khoảng cách giữa hai lần dùng hoặc đã đủ số lần trong 24 giờ. Sớm nhất dùng lúc "
                                        + DateTimeFormatter.ofPattern("HH:mm dd/MM")
                                                .withZone(BusinessTime.ZONE)
                                                .format(earliestAllowed)
                                : "Chưa đủ khoảng cách giữa hai lần dùng hoặc đã đủ số lần trong 24 giờ",
                        earliestAllowed != null
                                ? Map.of(
                                        "earliestAllowedAt",
                                        earliestAllowed.toString(),
                                        "earliestAllowed",
                                        earliestAllowed.toString(),
                                        "violations",
                                        List.copyOf(violations))
                                : Map.of("violations", List.copyOf(violations)));
            }
        }

        PrnAdministration prn = new PrnAdministration(
                prescriptionId,
                prescription.getResidentId(),
                adminTime,
                body.getDosage(),
                prescription.getDosageUnit(),
                body.getReason(),
                currentUserId,
                body.getReportedBy(),
                limitExceeded,
                body.getOfflineDeviceTime(),
                body.getAdverseReaction(),
                body.getNote(),
                body.isRecordedAfterDisconnect(),
                floorAreaId,
                businessTime.now());

        prn.recordPreDoseMeasurements(measurementsJson);
        prn.recordDoctorAgreement(body.getAgreedDoctorId(), agreementReason);
        PrnAdministration saved = prnRepo.save(prn);
        String medicationName = medicationName(prescription);
        // Q-512: Bác sĩ đồng ý (tại chỗ hoặc qua điện thoại) được báo để xác nhận lại trên hệ thống
        if (saved.getAgreedDoctorId() != null && !saved.getAgreedDoctorId().equals(currentUserId) && accounts != null) {
            accounts.byId(saved.getAgreedDoctorId())
                    .map(com.eldercare.backend.administration.account.api.dto.AccountView::staffId)
                    .ifPresent(staffId -> events.publishEvent(
                            new com.eldercare.backend.medication.api.events.PrnDoctorAgreementRecorded(
                                    saved.getId(),
                                    prescription.getResidentId(),
                                    staffId,
                                    medicationName,
                                    saved.getReason(),
                                    currentUserId,
                                    now)));
        }
        if (agreementReason != null && saved.getAgreedDoctorId() == null) {
            events.publishEvent(new com.eldercare.backend.medication.api.events.PrnOutsideGuidance(
                    saved.getId(),
                    prescription.getResidentId(),
                    medicationName,
                    agreementReason,
                    measurementsText(body.getMeasurements()),
                    now));
        }
        // Q-512: ghi theo báo lại mà vượt giới hạn gia đình đã hướng dẫn thì đề nghị đi khám
        if (saved.isExceededLimit()) {
            events.publishEvent(new com.eldercare.backend.medication.api.events.PrnProlongedUse(
                    prescription.getId(),
                    prescription.getResidentId(),
                    medicationName,
                    "EXCEEDED_LIMIT",
                    0,
                    String.valueOf(saved.getId()),
                    now));
        }
        // Q-512: báo người thân sau mỗi lần dùng (lần ghi theo báo lại do người khác cho dùng thì không báo lại)
        if (body.getReportedBy() == null) {
            events.publishEvent(new com.eldercare.backend.medication.api.events.PrnAdministeredForFamily(
                    saved.getId(),
                    prescription.getResidentId(),
                    medicationName,
                    saved.getReason(),
                    measurementsText(body.getMeasurements()),
                    currentUserId,
                    saved.getAdministeredAt()));
        }
        // Có phản ứng sau dùng thì báo người phụ trách như liều định kỳ (FR-031, Q-512)
        if (body.getAdverseReaction() != null && !body.getAdverseReaction().isBlank()) {
            events.publishEvent(new com.eldercare.backend.medication.api.events.MedicationAlertRequestedEvent(
                    "PHAN_UNG_THUOC",
                    "TRUNG_BINH",
                    prescription.getResidentId(),
                    "prn:" + saved.getId(),
                    "reaction:prn:" + saved.getId(),
                    now,
                    List.of()));
        }
        // Thuốc gia đình gửi: ghi lần dùng thì trừ số lượng lô (D yêu cầu 2026-12-22); ghi theo báo lại không áp
        if (prescription.getMedicationSource() == MedicationSource.FAMILY_SENT && body.getReportedBy() == null) {
            familyMedication.consumeForDose(
                    prescription.getResidentId(), prescriptionId, saved.getDosage(), currentUserId);
        }
        if (prescription.getMedicationSource() == MedicationSource.FACILITY) {
            events.publishEvent(new MedicationBilledEvent(
                    BilledSource.PRN_ADMINISTRATION,
                    saved.getId(),
                    prescription.getResidentId(),
                    prescription.getMedicationId(),
                    saved.getDosage(),
                    prescription.getDosageUnit(),
                    saved.getAdministeredAt()));
        }
        return toResponse(saved);
    }

    /** Người cao tuổi của đơn, để kiểm quyền trước khi trả lần dùng (FR-049); không có đơn thì 404. */
    @Transactional(readOnly = true)
    public long residentOf(Long prescriptionId) {
        return prescriptionRepo
                .findById(prescriptionId)
                .orElseThrow(NotFoundException::new)
                .getResidentId();
    }

    @Transactional(readOnly = true)
    public PrnHistoryResponse getPrnHistory(Long prescriptionId) {
        Prescription prescription = prescriptionRepo.findById(prescriptionId).orElseThrow(NotFoundException::new);
        Set<Long> chainPrescriptionIds = getReplacementChainIds(prescription);

        List<PrnAdministration> administrations =
                prnRepo.findByPrescriptionIdInOrderByAdministeredAtDesc(chainPrescriptionIds);

        Instant now = businessTime.now();
        Instant earliestAllowed = null;

        // Calculate earliest next allowed administration time
        Integer minInterval = prescription.getMinIntervalMinutes();
        if (minInterval != null && minInterval > 0 && !administrations.isEmpty()) {
            PrnAdministration mostRecent = administrations.get(0);
            Instant minAvailable = mostRecent.getAdministeredAt().plus(Duration.ofMinutes(minInterval));
            if (minAvailable.isAfter(now)) {
                earliestAllowed = minAvailable;
            }
        }

        Integer maxDoses = prescription.getMaxDosesPer24h();
        if (maxDoses != null && maxDoses > 0) {
            Instant window24hStart = now.minus(Duration.ofHours(24));
            List<PrnAdministration> list24h = administrations.stream()
                    .filter(a -> !a.getAdministeredAt().isBefore(window24hStart))
                    .toList();
            if (list24h.size() >= maxDoses) {
                PrnAdministration oldestInMax = list24h.get(maxDoses - 1);
                Instant maxAvailable = oldestInMax.getAdministeredAt().plus(Duration.ofHours(24));
                if (earliestAllowed == null || maxAvailable.isAfter(earliestAllowed)) {
                    earliestAllowed = maxAvailable;
                }
            }
        }

        PrnHistoryResponse res = new PrnHistoryResponse();
        res.setPrescriptionId(prescriptionId);
        res.setAdministrations(administrations.stream().map(this::toResponse).toList());
        res.setEarliestNextAllowedTime(earliestAllowed);
        res.setCanAdministerNow(earliestAllowed == null || !earliestAllowed.isAfter(now));
        // Q-512: màn biết trước hết thuốc thì không mở khung ghi rồi mới báo 409 (FR-044)
        res.setMedicationAvailable(prescription.getMedicationSource() != MedicationSource.FAMILY_SENT
                || familyMedication.hasUsableBatch(prescription.getResidentId(), prescriptionId));
        return res;
    }

    /**
     * Q-512: đơn dùng khi cần Hiệu lực của cả viện hoặc một tầng (theo vị trí hiện tại của người cao tuổi), kèm số lần dùng
     * trong 24 giờ, giờ sớm nhất được dùng tiếp và còn thuốc hay không, để Điều dưỡng xem một lượt.
     */
    @Transactional(readOnly = true)
    public List<com.eldercare.backend.medication.internal.dose.domain.PrnOrderSummary> activeOrders(Long floorAreaId) {
        Instant now = businessTime.now();
        List<com.eldercare.backend.medication.internal.dose.domain.PrnOrderSummary> out = new java.util.ArrayList<>();
        for (Prescription p : prescriptionRepo.findByStatus(PrescriptionStatus.ACTIVE)) {
            if (p.getPrescriptionType() != PrescriptionType.PRN) {
                continue;
            }
            Long floor = locations == null
                    ? null
                    : locations.at(p.getResidentId(), now).map(l -> l.floorId()).orElse(null);
            if (floorAreaId != null && !floorAreaId.equals(floor)) {
                continue;
            }
            PrnHistoryResponse h = getPrnHistory(p.getId());
            Instant since = now.minus(Duration.ofHours(24));
            List<PrnAdministrationResponse> recent = h.getAdministrations().stream()
                    .filter(a -> !a.getAdministeredAt().isBefore(since)
                            && !a.getAdministeredAt().isAfter(now))
                    .toList();
            out.add(new com.eldercare.backend.medication.internal.dose.domain.PrnOrderSummary(
                    p.getId(),
                    p.getResidentId(),
                    floor,
                    p.getMedicationId(),
                    p.getDosage(),
                    p.getDosageUnit(),
                    p.getIndication(),
                    recent.size(),
                    p.getMaxDosesPer24h(),
                    h.getAdministrations().isEmpty()
                            ? null
                            : h.getAdministrations().get(0).getAdministeredAt(),
                    h.canAdministerNow(),
                    h.getEarliestNextAllowedTime(),
                    h.isMedicationAvailable(),
                    p.isRequiresDoctorAgreement(),
                    recent.stream().map(PrnAdministrationResponse::getId).toList()));
        }
        return out;
    }

    private Set<Long> getReplacementChainIds(Prescription p) {
        Set<Long> ids = new HashSet<>();
        ids.add(p.getId());

        // Traverse backward through replacement chain (previous prescriptions)
        Long currentReplacesId = p.getReplacesId();
        while (currentReplacesId != null) {
            ids.add(currentReplacesId);
            currentReplacesId = prescriptionRepo
                    .findById(currentReplacesId)
                    .map(Prescription::getReplacesId)
                    .orElse(null);
        }

        return ids;
    }

    public PrnAdministrationResponse toResponse(PrnAdministration a) {
        PrnAdministrationResponse res = new PrnAdministrationResponse();
        res.setId(a.getId());
        res.setPrescriptionId(a.getPrescriptionId());
        res.setResidentId(a.getResidentId());
        res.setAdministeredAt(a.getAdministeredAt());
        res.setDosage(a.getDosage());
        res.setDosageUnit(a.getDosageUnit());
        res.setReason(a.getReason());
        res.setAdministeredById(a.getAdministeredById());
        res.setReportedBy(a.getReportedBy());
        res.setExceededLimit(a.isExceededLimit());
        res.setAdverseReaction(a.getAdverseReaction());
        res.setNote(a.getNote());
        res.setRecordedAfterDisconnect(a.isRecordedAfterDisconnect());
        res.setMeasurements(PreDoseMeasurements.parse(a.getPreDoseMeasurements()));
        res.setAgreedDoctorId(a.getAgreedDoctorId());
        res.setDoctorAgreementReason(a.getDoctorAgreementReason());
        return res;
    }
}
