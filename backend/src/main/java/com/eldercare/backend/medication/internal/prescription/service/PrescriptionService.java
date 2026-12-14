package com.eldercare.backend.medication.internal.prescription.service;

import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.web.VersionEtag;
import com.eldercare.backend.medication.api.PrescriptionApi;
import com.eldercare.backend.medication.api.dto.ActiveMedicationView;
import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.api.dto.MedicationSummary;
import com.eldercare.backend.medication.api.dto.PrescriptionView;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.catalog.service.MedicationAutoResolver;
import com.eldercare.backend.medication.internal.dose.domain.DoseCancellationReason;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.domain.MedicationDose;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchStatus;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationPrescription;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationBatchRepository;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationPrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.domain.ChangeDosageBody;
import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.DiscontinuePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.ExtendPrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.ExternalBasisBody;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyType;
import com.eldercare.backend.medication.internal.prescription.domain.OrderPrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberType;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionBasis;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionBasisCommand;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionBasisType;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionCheckResult;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionIssue;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionIssueResponse;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionIssueView;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionResponse;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.domain.SuspensionReason;
import com.eldercare.backend.medication.internal.prescription.domain.TerminationReason;
import com.eldercare.backend.medication.internal.prescription.domain.TimeCriticality;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionBasisRepository;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionIssueRepository;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ResidentMedicationLock;
import com.eldercare.backend.medication.internal.reconciliation.service.ReconciliationCheckPort;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Nghiệp vụ Đơn thuốc (FR-004 -> FR-017, BR-M07-05 -> BR-M07-08; research D-05).
 */
@Service
public class PrescriptionService
        implements PrescriptionApi, com.eldercare.backend.medication.internal.family.service.PrnGuidanceOrderPort {

    static final String ENTITY_TYPE = "M07.PRESCRIPTION";

    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionIssueRepository prescriptionIssueRepository;
    private final PrescriptionBasisRepository prescriptionBasisRepository;
    private final MedicationRepository medicationRepository;
    private final MedicationDoseRepository doseRepository;
    private final ResidentMedicationLock residentMedicationLock;
    private final PrescriptionValidator prescriptionValidator;
    private final HealthAllergyPort healthAllergyPort;
    private final ReconciliationCheckPort reconciliationCheckPort;
    private final BusinessTime businessTime;
    private final ParameterApi parameters;
    private final PrescribingAuthority prescribingAuthority;
    private final MedicationAutoResolver medicationAutoResolver;
    private final FamilyMedicationBatchRepository familyBatchRepository;
    private final FamilyMedicationPrescriptionRepository familyBatchPrescriptionRepository;

    @Autowired
    public PrescriptionService(
            PrescriptionRepository prescriptionRepository,
            PrescriptionIssueRepository prescriptionIssueRepository,
            PrescriptionBasisRepository prescriptionBasisRepository,
            MedicationRepository medicationRepository,
            @Autowired(required = false) MedicationDoseRepository doseRepository,
            ResidentMedicationLock residentMedicationLock,
            PrescriptionValidator prescriptionValidator,
            HealthAllergyPort healthAllergyPort,
            @org.springframework.context.annotation.Lazy @Autowired(required = false)
                    ReconciliationCheckPort reconciliationCheckPort,
            BusinessTime businessTime,
            ParameterApi parameters,
            PrescribingAuthority prescribingAuthority,
            @Autowired(required = false) MedicationAutoResolver medicationAutoResolver,
            @Autowired(required = false) FamilyMedicationBatchRepository familyBatchRepository,
            @Autowired(required = false) FamilyMedicationPrescriptionRepository familyBatchPrescriptionRepository,
            @org.springframework.context.annotation.Lazy PrnGuidanceService guidance) {
        this.guidance = guidance;
        this.prescribingAuthority = prescribingAuthority;
        this.prescriptionRepository = prescriptionRepository;
        this.prescriptionIssueRepository = prescriptionIssueRepository;
        this.prescriptionBasisRepository = prescriptionBasisRepository;
        this.medicationRepository = medicationRepository;
        this.doseRepository = doseRepository;
        this.residentMedicationLock = residentMedicationLock;
        this.prescriptionValidator = prescriptionValidator;
        this.healthAllergyPort = healthAllergyPort;
        this.reconciliationCheckPort = reconciliationCheckPort != null ? reconciliationCheckPort : r -> false;
        this.businessTime = businessTime;
        this.parameters = parameters;
        this.medicationAutoResolver = medicationAutoResolver;
        this.familyBatchRepository = familyBatchRepository;
        this.familyBatchPrescriptionRepository = familyBatchPrescriptionRepository;
    }

    /** Constructor cho test đơn vị: phụ thuộc tùy chọn gán qua setter. */
    public PrescriptionService(
            PrescriptionRepository prescriptionRepository,
            PrescriptionIssueRepository prescriptionIssueRepository,
            PrescriptionBasisRepository prescriptionBasisRepository,
            MedicationRepository medicationRepository,
            MedicationDoseRepository doseRepository,
            ResidentMedicationLock residentMedicationLock,
            PrescriptionValidator prescriptionValidator,
            HealthAllergyPort healthAllergyPort,
            ReconciliationCheckPort reconciliationCheckPort,
            BusinessTime businessTime,
            ParameterApi parameters,
            PrescribingAuthority prescribingAuthority,
            MedicationAutoResolver medicationAutoResolver,
            FamilyMedicationBatchRepository familyBatchRepository,
            FamilyMedicationPrescriptionRepository familyBatchPrescriptionRepository) {
        this(
                prescriptionRepository,
                prescriptionIssueRepository,
                prescriptionBasisRepository,
                medicationRepository,
                doseRepository,
                residentMedicationLock,
                prescriptionValidator,
                healthAllergyPort,
                reconciliationCheckPort,
                businessTime,
                parameters,
                prescribingAuthority,
                medicationAutoResolver,
                familyBatchRepository,
                familyBatchPrescriptionRepository,
                null);
    }

    public PrescriptionService(
            PrescriptionRepository prescriptionRepository,
            PrescriptionIssueRepository prescriptionIssueRepository,
            PrescriptionBasisRepository prescriptionBasisRepository,
            MedicationRepository medicationRepository,
            MedicationDoseRepository doseRepository,
            ResidentMedicationLock residentMedicationLock,
            PrescriptionValidator prescriptionValidator,
            HealthAllergyPort healthAllergyPort,
            ReconciliationCheckPort reconciliationCheckPort,
            BusinessTime businessTime,
            ParameterApi parameters,
            PrescribingAuthority prescribingAuthority) {
        this(
                prescriptionRepository,
                prescriptionIssueRepository,
                prescriptionBasisRepository,
                medicationRepository,
                doseRepository,
                residentMedicationLock,
                prescriptionValidator,
                healthAllergyPort,
                reconciliationCheckPort,
                businessTime,
                parameters,
                prescribingAuthority,
                null,
                null,
                null);
    }

    public record CreatePrescriptionCommand(
            Long medicationId,
            BigDecimal dosage,
            String dosageUnit,
            String route,
            PrescriptionType prescriptionType,
            FrequencyType frequencyType,
            String timedSlots,
            Integer everyNHours,
            Instant firstSlot,
            String daysOfWeek,
            Integer minIntervalMinutes,
            Integer maxDosesPer24h,
            Instant startedAt,
            LocalDate endedAt,
            MedicationSource medicationSource,
            PrescriberType prescriberType,
            String facilityName,
            String prescriberName,
            Long prescriberId,
            LocalDate prescribedAt,
            Long prescriptionFileId,
            String instructionNote,
            boolean pendingAdmission,
            Map<String, String> confirmedIssues,
            String timeCriticality,
            List<String> requiredMeasurements,
            String indication,
            String measurementConditions,
            boolean chronicDisease) {

        /** Lệnh không nêu điều kiện chỉ số / mạn tính. */
        public CreatePrescriptionCommand(
                Long medicationId,
                BigDecimal dosage,
                String dosageUnit,
                String route,
                PrescriptionType prescriptionType,
                FrequencyType frequencyType,
                String timedSlots,
                Integer everyNHours,
                Instant firstSlot,
                String daysOfWeek,
                Integer minIntervalMinutes,
                Integer maxDosesPer24h,
                Instant startedAt,
                LocalDate endedAt,
                MedicationSource medicationSource,
                PrescriberType prescriberType,
                String facilityName,
                String prescriberName,
                Long prescriberId,
                LocalDate prescribedAt,
                Long prescriptionFileId,
                String instructionNote,
                boolean pendingAdmission,
                Map<String, String> confirmedIssues,
                String timeCriticality,
                List<String> requiredMeasurements,
                String indication) {
            this(
                    medicationId,
                    dosage,
                    dosageUnit,
                    route,
                    prescriptionType,
                    frequencyType,
                    timedSlots,
                    everyNHours,
                    firstSlot,
                    daysOfWeek,
                    minIntervalMinutes,
                    maxDosesPer24h,
                    startedAt,
                    endedAt,
                    medicationSource,
                    prescriberType,
                    facilityName,
                    prescriberName,
                    prescriberId,
                    prescribedAt,
                    prescriptionFileId,
                    instructionNote,
                    pendingAdmission,
                    confirmedIssues,
                    timeCriticality,
                    requiredMeasurements,
                    indication,
                    null,
                    false);
        }

        /** Lệnh không nêu mức quan trọng, chỉ số, chỉ định (đơn từ phiếu đối chiếu, thay thế cũ). */
        public CreatePrescriptionCommand(
                Long medicationId,
                BigDecimal dosage,
                String dosageUnit,
                String route,
                PrescriptionType prescriptionType,
                FrequencyType frequencyType,
                String timedSlots,
                Integer everyNHours,
                Instant firstSlot,
                String daysOfWeek,
                Integer minIntervalMinutes,
                Integer maxDosesPer24h,
                Instant startedAt,
                LocalDate endedAt,
                MedicationSource medicationSource,
                PrescriberType prescriberType,
                String facilityName,
                String prescriberName,
                Long prescriberId,
                LocalDate prescribedAt,
                Long prescriptionFileId,
                String instructionNote,
                boolean pendingAdmission,
                Map<String, String> confirmedIssues) {
            this(
                    medicationId,
                    dosage,
                    dosageUnit,
                    route,
                    prescriptionType,
                    frequencyType,
                    timedSlots,
                    everyNHours,
                    firstSlot,
                    daysOfWeek,
                    minIntervalMinutes,
                    maxDosesPer24h,
                    startedAt,
                    endedAt,
                    medicationSource,
                    prescriberType,
                    facilityName,
                    prescriberName,
                    prescriberId,
                    prescribedAt,
                    prescriptionFileId,
                    instructionNote,
                    pendingAdmission,
                    confirmedIssues,
                    null,
                    null,
                    null);
        }
    }

    /** Mã chỉ số cần đo trước khi dùng lưu JSON mảng chuỗi (BR-M07-26); rỗng thì không có. */
    static String measurementsJson(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return null;
        }
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper()
                    .writeValueAsString(codes.stream()
                            .filter(c -> c != null && !c.isBlank())
                            .map(String::trim)
                            .distinct()
                            .toList());
        } catch (Exception e) {
            return null;
        }
    }

    static TimeCriticality criticalityOf(String value) {
        return "CRITICAL".equalsIgnoreCase(value) ? TimeCriticality.CRITICAL : TimeCriticality.NORMAL;
    }

    /** Đối tượng kiểm quyền, phạm vi của lệnh đơn thuốc trên một người cao tuổi (kiểm ở {@code RequiresPermissionAspect}). */
    public static Target target(long residentId) {
        return new Target(ENTITY_TYPE, null, residentId, null);
    }

    /** Đối tượng kiểm quyền của một đơn: người cao tuổi của đơn; không có đơn thì 404. */
    @Transactional(readOnly = true)
    public Target targetOf(long prescriptionId) {
        Prescription p = prescriptionRepository.findById(prescriptionId).orElseThrow(NotFoundException::new);
        return new Target(ENTITY_TYPE, String.valueOf(prescriptionId), p.getResidentId(), null);
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public List<PrescriptionResponse> listByResident(
            Target target, long residentId, Collection<PrescriptionStatus> statuses) {
        List<Prescription> list = (statuses == null || statuses.isEmpty())
                ? prescriptionRepository.findByResidentId(residentId)
                : prescriptionRepository.findByResidentIdAndStatusIn(residentId, statuses);

        return list.stream().map(this::toResponse).toList();
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public List<PrescriptionResponse> listByResident(Target target, long residentId, List<String> statusStrings) {
        Collection<PrescriptionStatus> statuses = null;
        if (statusStrings != null && !statusStrings.isEmpty()) {
            statuses = statusStrings.stream()
                    .map(s -> {
                        try {
                            return PrescriptionStatus.valueOf(s.toUpperCase());
                        } catch (Exception e) {
                            return null;
                        }
                    })
                    .filter(java.util.Objects::nonNull)
                    .toList();
        }
        return listByResident(target, residentId, statuses);
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public PrescriptionResponse getById(Target target, long id) {
        Prescription p = prescriptionRepository.findById(id).orElseThrow(NotFoundException::new);
        return toResponse(p);
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public PrescriptionCheckResult check(Target target, long residentId, CreatePrescriptionCommand cmd) {
        return check(target, residentId, cmd, null);
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public PrescriptionCheckResult check(
            Target target, long residentId, CreatePrescriptionCommand cmd, Long replacedPrescriptionId) {
        Medication med = medicationRepository.findById(cmd.medicationId()).orElseThrow(NotFoundException::new);
        return validateForMedication(
                residentId, med.getAllergenIds(), ingredientMap(med, null, null), replacedPrescriptionId);
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public PrescriptionCheckResult check(Target target, long residentId, CreatePrescriptionBody body) {
        if (body.getMedicationId() != null) {
            return check(target, residentId, toCommand(body, 1L));
        }
        Medication existingMed =
                findExistingByCustomName(body.getCustomMedicationName(), body.getCustomConcentration());
        if (existingMed != null) {
            return validateForMedication(
                    residentId,
                    existingMed.getAllergenIds(),
                    ingredientMap(existingMed, body.getCustomMedicationName(), body.getCustomActiveIngredient()),
                    null);
        }
        return validateForMedication(
                residentId,
                java.util.Set.of(),
                ingredientMap(null, body.getCustomMedicationName(), body.getCustomActiveIngredient()),
                null);
    }

    private PrescriptionCheckResult validateForMedication(
            long residentId,
            java.util.Set<Long> newAllergenIds,
            Map<String, String> newIngredients,
            Long replacedPrescriptionId) {
        List<Prescription> existing = prescriptionRepository.findUnendedByResidentId(residentId);
        List<AllergyItemView> allergies = healthAllergyPort.getActiveAllergies(residentId);
        if (medicationAutoResolver == null && (newIngredients == null || newIngredients.isEmpty())) {
            return prescriptionValidator.validate(newAllergenIds, existing, allergies, replacedPrescriptionId);
        }
        Map<Long, java.util.Set<String>> existingIngredients = new java.util.HashMap<>();
        for (Prescription rx : existing) {
            Medication rxMed =
                    medicationRepository.findById(rx.getMedicationId()).orElse(null);
            existingIngredients.put(rx.getId(), ingredientMap(rxMed, null, null).keySet());
        }
        PrescriptionCheckResult extended = prescriptionValidator.validate(
                newAllergenIds, newIngredients, existingIngredients, existing, allergies, replacedPrescriptionId);
        PrescriptionCheckResult result = extended != null
                ? extended
                : prescriptionValidator.validate(newAllergenIds, existing, allergies, replacedPrescriptionId);
        return resolveIssueIngredientNames(result);
    }

    private PrescriptionCheckResult resolveIssueIngredientNames(PrescriptionCheckResult result) {
        if (result == null || medicationAutoResolver == null || result.issues().isEmpty()) {
            return result;
        }
        Map<Long, String> names = medicationAutoResolver.allergenNamesById();
        if (names.isEmpty()) {
            return result;
        }
        List<PrescriptionIssueView> resolved = result.issues().stream()
                .map(issue -> {
                    if (issue.issueType()
                                    == com.eldercare.backend.medication.internal.prescription.domain
                                            .PrescriptionIssueType.DUPLICATE_ACTIVE_INGREDIENT
                            && issue.activeIngredient() != null
                            && issue.activeIngredient().chars().allMatch(Character::isDigit)) {
                        try {
                            long id = Long.parseLong(issue.activeIngredient());
                            String name = names.get(id);
                            if (name != null) {
                                return new PrescriptionIssueView(
                                        issue.issueCode(),
                                        issue.issueType(),
                                        name,
                                        issue.duplicatePrescriptionId(),
                                        issue.allergyItemId(),
                                        issue.severity(),
                                        issue.manualReviewRequired(),
                                        issue.lineNumber());
                            }
                        } catch (NumberFormatException ignored) {
                            // Giữ nguyên chuỗi gốc nếu không phải mã số
                        }
                    }
                    return issue;
                })
                .toList();
        return new PrescriptionCheckResult(resolved, result.reviewItems());
    }

    private Map<String, String> ingredientMap(Medication med, String fallbackName, String fallbackIngredient) {
        if (medicationAutoResolver != null) {
            if (med != null) {
                Map<String, String> fromMed = medicationAutoResolver.ingredientDisplayMap(med, med.getAllergenIds());
                if (fallbackIngredient != null && !fallbackIngredient.isBlank()) {
                    Medication temp = new Medication(
                            med.getName(),
                            med.getConcentration(),
                            med.getDosageForm(),
                            med.getDefaultRoute(),
                            med.getUsageUnit(),
                            med.getBeforeWindowMinutes(),
                            med.getAfterWindowMinutes(),
                            med.isSpecialControl(),
                            med.getAllergenIds());
                    temp.setActiveIngredientText(fallbackIngredient);
                    Map<String, String> merged = new java.util.LinkedHashMap<>(fromMed);
                    merged.putAll(medicationAutoResolver.ingredientDisplayMap(temp, med.getAllergenIds()));
                    return merged;
                }
                return fromMed;
            }
            if ((fallbackIngredient != null && !fallbackIngredient.isBlank())
                    || (fallbackName != null && !fallbackName.isBlank())) {
                Medication virtual = new Medication(
                        fallbackName != null ? fallbackName : "",
                        "",
                        "viên",
                        "Uống",
                        "viên",
                        30,
                        30,
                        false,
                        java.util.Set.of());
                virtual.setActiveIngredientText(fallbackIngredient);
                return medicationAutoResolver.ingredientDisplayMap(virtual, java.util.Set.of());
            }
        }
        return Map.of();
    }

    private Medication findExistingByCustomName(String customName, String customConcentration) {
        if (customName == null || customName.isBlank()) {
            return null;
        }
        String nameKey = MedicationAutoResolver.normalizeIngredientKey(customName);
        String concKey = customConcentration == null
                ? ""
                : customConcentration.trim().toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", "");
        return medicationRepository
                .findByStatus(com.eldercare.backend.medication.internal.catalog.domain.MedicationStatus.ACTIVE)
                .stream()
                .filter(m -> MedicationAutoResolver.normalizeIngredientKey(m.getName())
                        .equals(nameKey))
                .filter(m -> concKey.isEmpty()
                        || m.getConcentration() == null
                        || m.getConcentration().isBlank()
                        || m.getConcentration()
                                .trim()
                                .toLowerCase(java.util.Locale.ROOT)
                                .replaceAll("\\s+", "")
                                .equals(concKey))
                .findFirst()
                .orElse(null);
    }

    private void resolveMedicationOnBody(CreatePrescriptionBody body) {
        if (body == null || body.getMedicationId() != null) {
            return;
        }
        if (medicationAutoResolver == null) {
            return;
        }
        String unit =
                body.getCustomUsageUnit() != null && !body.getCustomUsageUnit().isBlank()
                        ? body.getCustomUsageUnit()
                        : body.getDosageUnit();
        Medication resolved = medicationAutoResolver.resolveOrCreate(
                null,
                body.getCustomMedicationName(),
                body.getCustomConcentration(),
                body.getCustomDosageForm(),
                body.getRoute(),
                unit,
                body.getCustomActiveIngredient(),
                null);
        body.setMedicationId(resolved.getId());
        if (body.getDosageUnit() == null || body.getDosageUnit().isBlank()) {
            body.setDosageUnit(resolved.getUsageUnit());
        }
    }

    public CreatePrescriptionCommand toCommand(
            com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody body,
            Long currentUserId) {
        FrequencyType freqType = null;
        if (body.getFrequency() != null && body.getFrequency().getType() != null) {
            String type = body.getFrequency().getType().toUpperCase();
            if ("CAC_MOC".equals(type) || "TIMED_SLOTS".equals(type)) {
                freqType = FrequencyType.TIMED_SLOTS;
            } else if ("MOI_N_GIO".equals(type) || "EVERY_N_HOURS".equals(type)) {
                freqType = FrequencyType.EVERY_N_HOURS;
            } else if ("NGAY_TRONG_TUAN".equals(type) || "DAYS_OF_WEEK".equals(type)) {
                freqType = FrequencyType.DAYS_OF_WEEK;
            }
        }

        String timedSlots = null;
        Integer everyNHours = null;
        Instant firstSlot = null;
        String daysOfWeek = null;

        if (body.getFrequency() != null) {
            if (body.getFrequency().getTimedSlots() != null) {
                try {
                    timedSlots = new com.fasterxml.jackson.databind.ObjectMapper()
                            .writeValueAsString(body.getFrequency().getTimedSlots());
                } catch (Exception ignored) {
                }
            }
            everyNHours = body.getFrequency().getEveryNHours();
            firstSlot = body.getFrequency().getFirstSlot();
            if (body.getFrequency().getDaysOfWeek() != null) {
                daysOfWeek = String.join(
                        ",",
                        body.getFrequency().getDaysOfWeek().stream()
                                .map(String::valueOf)
                                .toList());
            }
        }

        PrescriptionType prescriptionType = PrescriptionType.PERIODIC;
        if (body.getPrescriptionType() != null) {
            String loai = body.getPrescriptionType().toUpperCase();
            if ("PRN".equals(loai)) {
                prescriptionType = PrescriptionType.PRN;
            }
        }

        // Viện không cấp thuốc (Q-461): không chỉ định nguồn thì là thuốc gia đình gửi
        MedicationSource medSource = MedicationSource.FAMILY_SENT;
        if (body.getMedicationSource() != null) {
            String src = body.getMedicationSource().toUpperCase();
            if ("VIEN".equals(src) || "FACILITY".equals(src)) {
                medSource = MedicationSource.FACILITY;
            }
        }

        PrescriberType prescriberType = PrescriberType.EXTERNAL;
        String facilityName = null;
        String prescriberName = null;
        Long prescriberId = currentUserId;
        LocalDate prescribedAt = businessTime.today();
        Long prescriptionFileId = null;

        if (body.getPrescriber() != null) {
            if ("EXTERNAL".equalsIgnoreCase(body.getPrescriber().getType())
                    || "BEN_NGOAI".equalsIgnoreCase(body.getPrescriber().getType())) {
                prescriberType = PrescriberType.EXTERNAL;
            } else if ("FAMILY".equalsIgnoreCase(body.getPrescriber().getType())
                    || "GIA_DINH".equalsIgnoreCase(body.getPrescriber().getType())) {
                prescriberType = PrescriberType.FAMILY;
            } else if ("INTERNAL".equalsIgnoreCase(body.getPrescriber().getType())
                    || "NOI_BO".equalsIgnoreCase(body.getPrescriber().getType())) {
                prescriberType = PrescriberType.INTERNAL;
            }
            facilityName = body.getPrescriber().getFacilityName();
            prescriberName = body.getPrescriber().getPrescriberName();
            if (body.getPrescriber().getPrescriberId() != null) {
                prescriberId = body.getPrescriber().getPrescriberId();
            }
            prescribedAt = body.getPrescriber().getPrescribedAt();
            prescriptionFileId = body.getPrescriber().getPrescriptionFileId();
        }

        Map<String, String> confirmedMap = new java.util.HashMap<>();
        if (body.getConfirmedIssues() != null) {
            for (var item : body.getConfirmedIssues()) {
                if (item.getIssueCode() != null && item.getReason() != null) {
                    confirmedMap.put(item.getIssueCode(), item.getReason());
                }
            }
        }

        // Đơn vị liều là đơn vị dùng của thuốc trong danh mục (api-006 NewPrescription không có trường đơn vị)
        String unit = body.getDosageUnit() != null && !body.getDosageUnit().isBlank()
                ? body.getDosageUnit()
                : body.getMedicationId() != null
                        ? medicationRepository
                                .findById(body.getMedicationId())
                                .map(Medication::getUsageUnit)
                                .orElse(body.getCustomUsageUnit())
                        : body.getCustomUsageUnit();

        return new CreatePrescriptionCommand(
                body.getMedicationId(),
                body.getDosage(),
                unit,
                body.getRoute(),
                prescriptionType,
                freqType,
                timedSlots,
                everyNHours,
                firstSlot,
                daysOfWeek,
                body.getMinIntervalMinutes(),
                body.getMaxDosesPer24h(),
                body.getStartedAt(),
                body.getEndedAt(),
                medSource,
                prescriberType,
                facilityName,
                prescriberName,
                prescriberId,
                prescribedAt,
                prescriptionFileId,
                body.getInstructionNote(),
                body.isPendingAdmission(),
                confirmedMap,
                body.getTimeCriticality(),
                body.getRequiredMeasurements(),
                body.getIndication(),
                body.getMeasurementConditions(),
                body.isChronicDisease());
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.CREATE)
    @Transactional
    public PrescriptionResponse create(
            Target target, long residentId, CreatePrescriptionBody body, Long currentUserId, boolean isDoctor) {
        resolveMedicationOnBody(body);
        return announced(withDoctorAgreement(
                create(residentId, toCommand(body, currentUserId), true, null, isDoctor),
                body.getRequiresDoctorAgreement()));
    }

    /** Đơn dùng khi cần theo hướng dẫn gia đình lập cùng lệnh tiếp nhận lô (Q-512); quyền do lệnh tiếp nhận kiểm. */
    @Override
    @Transactional
    public long createFamilyGuidancePrn(long residentId, CreatePrescriptionBody order, long recorderId) {
        return announced(withDoctorAgreement(
                        create(residentId, toCommand(order, recorderId), true, null, false),
                        order.getRequiresDoctorAgreement()))
                .id();
    }

    // Q-512: báo người đại diện xác nhận hướng dẫn vừa ghi
    private PrnGuidanceService guidance;

    public void setGuidance(PrnGuidanceService guidance) {
        this.guidance = guidance;
    }

    private PrescriptionResponse announced(PrescriptionResponse created) {
        if (guidance != null && created != null && created.id() != null) {
            guidance.announce(created.id());
        }
        return created;
    }

    /** Q-512: ghi dấu "Cần Bác sĩ đồng ý" của đơn vừa tạo (cột sửa được, không thuộc trường cố định của đơn). */
    private PrescriptionResponse withDoctorAgreement(PrescriptionResponse created, Boolean requiresDoctorAgreement) {
        if (!Boolean.TRUE.equals(requiresDoctorAgreement)) {
            return created;
        }
        return prescriptionRepository
                .findById(created.id())
                .map(p -> {
                    p.changeRequiresDoctorAgreement(true);
                    return toResponse(prescriptionRepository.save(p));
                })
                .orElse(created);
    }

    /**
     * Đơn tạo từ một dòng của phiếu đối chiếu đang được xác nhận (FR-036): thay đổi đã ghi trên phiếu nên không chặn theo
     * FR-037 như lệnh Nhập đơn ngoài phiếu.
     */
    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.CREATE)
    @Transactional
    public PrescriptionResponse createFromReconciliation(
            Target target, long residentId, CreatePrescriptionBody body, Long currentUserId) {
        resolveMedicationOnBody(body);
        return withDoctorAgreement(
                create(residentId, toCommand(body, currentUserId), false, null, true, body.getReplacesId()),
                body.getRequiresDoctorAgreement());
    }

    /** Q-520: loại chủ sở hữu của ảnh/PDF đơn thuốc nơi kê bên ngoài (gắn vào y lệnh đầu tiên của đơn). */
    public static final String DOCUMENT_OWNER_TYPE = "M07.PRESCRIPTION_DOCUMENT";

    /**
     * Q-520: y lệnh lập từ lệnh Nhập đơn thuốc mới (chép đơn của nơi kê bên ngoài); quyền do lệnh đó kiểm (Bác sĩ hoặc
     * Điều dưỡng có quyền nhận thuốc, nhập đơn).
     */
    @Transactional
    public PrescriptionResponse createForNewPrescription(
            long residentId, CreatePrescriptionBody body, long recorderId) {
        resolveMedicationOnBody(body);
        return withDoctorAgreement(
                create(residentId, toCommand(body, recorderId), false, null, true, null),
                body.getRequiresDoctorAgreement());
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.CREATE)
    @Transactional
    public PrescriptionResponse create(Target target, long residentId, CreatePrescriptionCommand cmd) {
        return create(residentId, cmd, true, null, false);
    }

    /** Kê đơn gồm nhiều dòng thuốc dùng chung {@code prescriptionGroupId} (M07-01). */
    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.CREATE)
    @Transactional
    public List<PrescriptionResponse> createBatch(
            Target target, long residentId, List<CreatePrescriptionCommand> commands, Long currentUserId) {
        return createBatch(target, residentId, commands, currentUserId, true);
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.CREATE)
    @Transactional
    public List<PrescriptionResponse> createBatch(
            Target target,
            long residentId,
            List<CreatePrescriptionCommand> commands,
            Long currentUserId,
            boolean isDoctor) {
        if (commands == null || commands.isEmpty()) {
            throw new ConditionNotMetException(
                    List.of(new UnmetCondition("ITEMS_REQUIRED", "Đơn thuốc phải có ít nhất một dòng thuốc")));
        }
        String groupId = java.util.UUID.randomUUID().toString();
        List<PrescriptionResponse> results = new ArrayList<>();
        for (CreatePrescriptionCommand cmd : commands) {
            results.add(create(residentId, cmd, true, groupId, isDoctor));
        }
        return results;
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.CREATE)
    @Transactional
    public List<PrescriptionResponse> createBatchBodies(
            Target target, long residentId, List<CreatePrescriptionBody> bodies, Long currentUserId, boolean isDoctor) {
        if (bodies == null || bodies.isEmpty()) {
            throw new ConditionNotMetException(
                    List.of(new UnmetCondition("ITEMS_REQUIRED", "Đơn thuốc phải có ít nhất một dòng thuốc")));
        }
        String groupId = java.util.UUID.randomUUID().toString();
        List<PrescriptionResponse> results = new ArrayList<>();
        for (CreatePrescriptionBody body : bodies) {
            resolveMedicationOnBody(body);
            results.add(create(residentId, toCommand(body, currentUserId), true, groupId, isDoctor));
        }
        return results;
    }

    private PrescriptionResponse create(
            long residentId, CreatePrescriptionCommand cmd, boolean outsideTicket, String groupId, boolean isDoctor) {
        return create(residentId, cmd, outsideTicket, groupId, isDoctor, null);
    }

    private PrescriptionResponse create(
            long residentId,
            CreatePrescriptionCommand cmd,
            boolean outsideTicket,
            String groupId,
            boolean isDoctor,
            Long replacesId) {
        // 1. Khóa trạng thái M07 theo người trên resident_module_state (research D-03, R-15)
        residentMedicationLock.lock(residentId);

        // 2. Kiểm tra nguồn thuốc & phạm vi kê: viện không kê đơn, không cấp thuốc (Q-461, Q-512)
        rejectFacilityPrescribingAndSupply(cmd, isDoctor);

        // 3. Phiếu đối chiếu đang mở không chặn lập đơn (Q-514): ngoài phiếu chỉ còn đơn theo hướng dẫn gia đình
        // 3a. Toa bên ngoài chỉ vào qua phiếu đối chiếu (BF-07 bước 1, Q-461); ngoài phiếu chỉ còn hướng dẫn gia đình
        if (outsideTicket && cmd.prescriberType() == PrescriberType.EXTERNAL) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "EXTERNAL_VIA_RECONCILIATION",
                    "Toa bên ngoài chỉ được nhập qua phiếu đối chiếu thuốc (BF-07, Q-461)");
        }

        if (cmd.prescriberType() == PrescriberType.FAMILY) {
            // Thuốc dùng khi cần do gia đình chuẩn bị: căn cứ là hướng dẫn của người đại diện, không có toa
            if (cmd.prescriptionType() != PrescriptionType.PRN) {
                throw conditionNotMet(
                        "FAMILY_GUIDANCE_PRN_ONLY", "Hướng dẫn của gia đình chỉ áp cho thuốc dùng khi cần (Q-461)");
            }
            if (cmd.indication() == null || cmd.indication().isBlank()) {
                throw conditionNotMet("INDICATION_REQUIRED", "Phải ghi chỉ định dùng theo hướng dẫn của gia đình");
            }
            if (cmd.prescriberName() == null || cmd.prescriberName().isBlank() || cmd.prescribedAt() == null) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "INVALID_VALUE",
                        "Bắt buộc ghi người đại diện hướng dẫn và ngày hướng dẫn (Q-461)");
            }
        } else {
            // Đơn bên ngoài bắt buộc có tên cơ sở, người kê và ngày kê (BR-M07-05)
            if (cmd.facilityName() == null
                    || cmd.facilityName().isBlank()
                    || cmd.prescriberName() == null
                    || cmd.prescriberName().isBlank()
                    || cmd.prescribedAt() == null) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "INVALID_VALUE",
                        "Đơn bên ngoài bắt buộc phải có thông tin cơ sở kê, người kê và ngày kê (BR-M07-05)");
            }
        }

        // 4. Kiểm tra thuốc trong danh mục & phạm vi kê đơn (M07-02)
        if (cmd.medicationId() == null) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "MEDICATION_REQUIRED", "Vui lòng chọn thuốc hoặc nhập tên thuốc");
        }
        Medication med = medicationRepository.findById(cmd.medicationId()).orElseThrow(NotFoundException::new);
        if (!med.isActive()) {
            throw new ConditionNotMetException(
                    List.of(new UnmetCondition("MEDICATION_INACTIVE", "Thuốc đã ngừng hiệu lực trong danh mục")));
        }
        // Q-514: thuốc dùng theo hướng dẫn gia đình không cần cờ "không kê đơn" trong danh mục (Điều dưỡng tự xem nhãn,
        // ngoài hệ thống); chỉ chặn thuốc kiểm soát đặc biệt
        if (cmd.prescriberType() == PrescriberType.FAMILY && med.isSpecialControl()) {
            throw new ConditionNotMetException(List.of(new UnmetCondition(
                    "SPECIAL_CONTROL_FAMILY_GUIDANCE_BLOCKED",
                    "Thuốc kiểm soát đặc biệt không dùng theo hướng dẫn của gia đình")));
        }

        // 5. Kiểm tra loại đơn, thời hạn và tần suất (FR-004, M07-04, M07-02)
        if (outsideTicket && cmd.endedAt() == null) {
            throw new ConditionNotMetException(List.of(
                    new UnmetCondition("ENDED_AT_REQUIRED", "Bắt buộc nhập ngày kết thúc cho thuốc trong đơn")));
        }
        if (cmd.endedAt() != null) {
            LocalDate startDate = cmd.startedAt()
                    .atZone(java.time.ZoneId.of("Asia/Ho_Chi_Minh"))
                    .toLocalDate();
            if (cmd.endedAt().isBefore(startDate)) {
                throw new ConditionNotMetException(List.of(
                        new UnmetCondition("INVALID_DATE_RANGE", "Ngày kết thúc không được trước ngày bắt đầu")));
            }
        }
        if (cmd.prescriptionType() == PrescriptionType.PERIODIC) {
            if (cmd.frequencyType() == null) {
                throw new ConditionNotMetException(List.of(
                        new UnmetCondition("FREQUENCY_REQUIRED", "Đơn định kỳ bắt buộc phải có kiểu tần suất")));
            }
        } else if (cmd.prescriptionType() == PrescriptionType.PRN) {
            if (cmd.minIntervalMinutes() == null
                    || cmd.minIntervalMinutes() <= 0
                    || cmd.maxDosesPer24h() == null
                    || cmd.maxDosesPer24h() < 1) {
                throw new ConditionNotMetException(List.of(new UnmetCondition(
                        "PRN_LIMITS_REQUIRED", "Đơn PRN bắt buộc có khoảng cách tối thiểu > 0 và số lần tối đa >= 1")));
            }
        }

        // 6. Kiểm tra trùng hoạt chất và dị ứng qua PrescriptionValidator (FR-007, FR-008, BR-M07-06)
        PrescriptionCheckResult checkResult =
                validateForMedication(residentId, med.getAllergenIds(), ingredientMap(med, null, null), null);

        if (checkResult.hasUnconfirmedIssues(cmd.confirmedIssues())) {
            List<PrescriptionIssueResponse> unconfirmed =
                    checkResult.findUnconfirmedIssues(cmd.confirmedIssues()).stream()
                            .map(PrescriptionIssueResponse::from)
                            .toList();
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "ISSUES_REQUIRE_CONFIRMATION",
                    "Còn vấn đề trùng hoạt chất hoặc xung đột dị ứng chưa có lý do xác nhận (FR-007, BR-M07-06)",
                    Map.of("issues", unconfirmed));
        }

        // 7. Xác định trạng thái ban đầu (FR-011, research D-05)
        PrescriptionStatus initialStatus;
        if (cmd.pendingAdmission()) {
            initialStatus = PrescriptionStatus.PENDING_EFFECTIVE;
        } else if (cmd.startedAt().isAfter(businessTime.now())) {
            initialStatus = PrescriptionStatus.PENDING_EFFECTIVE;
        } else {
            initialStatus = PrescriptionStatus.ACTIVE;
        }

        Prescription p = new Prescription(
                residentId,
                cmd.medicationId(),
                cmd.dosage(),
                cmd.dosageUnit(),
                cmd.route(),
                cmd.prescriptionType(),
                cmd.frequencyType(),
                cmd.timedSlots(),
                cmd.everyNHours(),
                cmd.firstSlot(),
                cmd.daysOfWeek(),
                cmd.minIntervalMinutes(),
                cmd.maxDosesPer24h(),
                cmd.startedAt(),
                cmd.endedAt(),
                cmd.medicationSource(),
                cmd.prescriberType(),
                cmd.facilityName(),
                cmd.prescriberName(),
                cmd.prescriberId(),
                cmd.prescribedAt(),
                cmd.prescriptionFileId(),
                cmd.instructionNote(),
                initialStatus,
                cmd.pendingAdmission(),
                replacesId,
                null,
                cmd.prescriberId(),
                businessTime.now(),
                med.getAllergenIds(),
                businessTime.now());

        p.applyBf07(
                criticalityOf(cmd.timeCriticality()), measurementsJson(cmd.requiredMeasurements()), cmd.indication());
        p.assignClinicalMetadata(cmd.chronicDisease(), cmd.measurementConditions(), groupId);
        Prescription saved = prescriptionRepository.save(p);

        // Lưu các vấn đề đã xác nhận vào prescription_issue
        if (!checkResult.issues().isEmpty()) {
            List<PrescriptionIssue> issuesToSave = new ArrayList<>();
            for (PrescriptionIssueView issueView : checkResult.issues()) {
                String reason =
                        cmd.confirmedIssues() != null ? cmd.confirmedIssues().get(issueView.issueCode()) : null;
                PrescriptionIssue issue = new PrescriptionIssue(
                        saved.getId(),
                        null,
                        null,
                        issueView.issueType(),
                        issueView.issueCode(),
                        issueView.duplicatePrescriptionId(),
                        issueView.allergyItemId(),
                        issueView.severity(),
                        issueView.activeIngredient(),
                        issueView.manualReviewRequired(),
                        reason,
                        cmd.prescriberId(),
                        businessTime.now(),
                        businessTime.now());
                issuesToSave.add(issue);
            }
            prescriptionIssueRepository.saveAll(issuesToSave);
        }

        // Luồng A (Cách 1): Tự động gắn các lô thuốc PRN sẵn sàng trong tủ của cụ vào đơn PRN vừa tạo
        if (outsideTicket
                && saved.getPrescriptionType() == PrescriptionType.PRN
                && saved.getMedicationSource() == MedicationSource.FAMILY_SENT
                && (saved.getStatus() == PrescriptionStatus.ACTIVE
                        || saved.getStatus() == PrescriptionStatus.PENDING_EFFECTIVE)) {
            autoBindReadyCabinetPrnBatches(saved, med, businessTime.now());
        }

        return toResponse(saved);
    }

    private void autoBindReadyCabinetPrnBatches(Prescription saved, Medication med, Instant now) {
        if (familyBatchRepository == null || familyBatchPrescriptionRepository == null) {
            return;
        }
        LocalDate today = businessTime.today();
        List<FamilyMedicationBatch> readyBatches = familyBatchRepository.findByResidentIdAndStatusIn(
                saved.getResidentId(),
                // Kể cả lô dùng khi cần đang dùng cho đơn khác cùng thuốc: web cho chọn ở "Tủ thuốc khi cần" (Q-512)
                List.of(
                        FamilyMedicationBatchStatus.PENDING_RECONCILIATION,
                        FamilyMedicationBatchStatus.HOLD_ONLY,
                        FamilyMedicationBatchStatus.IN_USE));
        for (FamilyMedicationBatch batch : readyBatches) {
            if (batch.isHasPrescription() || batch.intakeChecksFailed()) {
                continue;
            }
            if (batch.getExpiryDate() != null && batch.getExpiryDate().isBefore(today)) {
                continue;
            }
            if (!Objects.equals(batch.getMedicationId(), saved.getMedicationId())) {
                continue;
            }
            if (!concentrationMatches(batch.getCustomConcentration(), med.getConcentration())) {
                continue;
            }
            if (batch.getStatus() != FamilyMedicationBatchStatus.IN_USE) {
                batch.markInUse(saved.getMedicationId(), now);
                familyBatchRepository.save(batch);
            }
            boolean alreadyLinked =
                    familyBatchPrescriptionRepository.findByBatchIdAndBoundToIsNull(batch.getId()).stream()
                            .anyMatch(l -> Objects.equals(l.getPrescriptionId(), saved.getId()));
            if (!alreadyLinked) {
                familyBatchPrescriptionRepository.save(
                        new FamilyMedicationPrescription(batch.getId(), saved.getId(), now));
            }
        }
    }

    /**
     * FR-043: lô gia đình gửi đang dùng của đơn cũ chuyển sang đơn thay thế cùng thuốc, cùng hàm lượng, nguồn gia đình
     * gửi; không thì Chỉ giữ hộ. Đơn thay thế hiệu lực sau thì đơn cũ còn dùng lô tới lúc đó, chưa chuyển giữ hộ.
     */
    private void moveFamilyBatches(
            Long oldId, Prescription replacement, Medication med, boolean takesEffectLater, Instant now) {
        if (familyBatchRepository == null || familyBatchPrescriptionRepository == null) {
            return;
        }
        for (FamilyMedicationPrescription link :
                familyBatchPrescriptionRepository.findByPrescriptionIdAndBoundToIsNull(oldId)) {
            FamilyMedicationBatch batch =
                    familyBatchRepository.findById(link.getBatchId()).orElse(null);
            if (batch == null || batch.getStatus() != FamilyMedicationBatchStatus.IN_USE) {
                continue;
            }
            if (replacement.getMedicationSource() == MedicationSource.FAMILY_SENT
                    && Objects.equals(batch.getMedicationId(), replacement.getMedicationId())
                    && concentrationMatches(batch.getCustomConcentration(), med.getConcentration())) {
                familyBatchPrescriptionRepository.save(
                        new FamilyMedicationPrescription(batch.getId(), replacement.getId(), now));
            } else if (!takesEffectLater && !usedByAnotherOpenPrescription(batch.getId(), oldId)) {
                batch.markHoldOnly("Đơn đã được thay thế khi đổi liều, đổi thuốc (FR-043)", now);
                familyBatchRepository.save(batch);
            }
        }
    }

    private boolean usedByAnotherOpenPrescription(Long batchId, Long replacedId) {
        return familyBatchPrescriptionRepository.findByBatchIdAndBoundToIsNull(batchId).stream()
                .filter(l -> !Objects.equals(l.getPrescriptionId(), replacedId))
                .map(l -> prescriptionRepository.findById(l.getPrescriptionId()).orElse(null))
                .anyMatch(p -> p != null
                        && (p.getStatus() == PrescriptionStatus.ACTIVE
                                || p.getStatus() == PrescriptionStatus.PENDING_EFFECTIVE
                                || p.getStatus() == PrescriptionStatus.SUSPENDED));
    }

    private static boolean concentrationMatches(String batchConc, String medConc) {
        if (batchConc == null || batchConc.isBlank() || medConc == null || medConc.isBlank()) {
            return true;
        }
        String a = batchConc.trim().toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", "");
        String b = medConc.trim().toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", "");
        return a.equals(b);
    }

    /** Sửa mức quan trọng, chỉ số cần đo, chỉ định như ghi chú hướng dẫn (11.1): không đổi thuốc, liều, tần suất. */
    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.UPDATE)
    @Transactional
    public PrescriptionResponse updateEditableFields(
            Target target,
            long id,
            String ifMatch,
            String newNote,
            String timeCriticality,
            List<String> requiredMeasurements,
            String indication,
            Boolean requiresDoctorAgreement) {
        Prescription p = prescriptionRepository.findById(id).orElseThrow(NotFoundException::new);
        VersionEtag.requireMatch(ifMatch, p.getVersion(), toResponse(p));
        if (newNote != null) {
            p.changeInstructionNote(newNote);
        }
        if (timeCriticality != null) {
            p.changeTimeCriticality(criticalityOf(timeCriticality));
        }
        if (requiredMeasurements != null) {
            p.changePreDoseMeasurements(measurementsJson(requiredMeasurements));
        }
        if (indication != null) {
            p.changeIndication(indication);
        }
        if (requiresDoctorAgreement != null) {
            p.changeRequiresDoctorAgreement(requiresDoctorAgreement);
        }
        return toResponse(prescriptionRepository.save(p));
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.UPDATE)
    @Transactional
    public PrescriptionResponse updateInstructionNote(Target target, long id, String ifMatch, String newNote) {
        Prescription p = prescriptionRepository.findById(id).orElseThrow(NotFoundException::new);
        VersionEtag.requireMatch(ifMatch, p.getVersion(), toResponse(p));

        p.changeInstructionNote(newNote);
        Prescription saved = prescriptionRepository.save(p);
        return toResponse(saved);
    }

    /**
     * Đơn nội bộ chỉ do Bác sĩ có quyền kê đơn hợp lệ tại thời điểm lệnh (FR-005, BR-M07-05, BR-M06-05): lớp pháp lý của
     * 002 qua {@link PrescribingAuthority}, không chỉ vai trò.
     */
    /**
     * Chặn nguồn thuốc do viện cấp và đơn nội bộ (Q-461): viện không khám chữa bệnh, không kê đơn. Thuốc dùng khi cần
     * theo hướng dẫn gia đình; Bác sĩ xác nhận an toàn ở từng lần dùng, không kê đơn (Q-512).
     */
    private static void rejectFacilityPrescribingAndSupply(CreatePrescriptionCommand cmd, boolean isDoctor) {
        if (cmd.prescriberType() == PrescriberType.INTERNAL) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INTERNAL_PRESCRIBING_DISABLED",
                    "Viện không kê đơn (Q-461): toa bên ngoài qua phiếu đối chiếu; thuốc dùng khi cần lập theo hướng dẫn"
                            + " của gia đình");
        }
        if (cmd.medicationSource() == MedicationSource.FACILITY) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "FACILITY_SUPPLY_DISABLED",
                    "Viện không cấp thuốc: nguồn thuốc luôn là gia đình gửi (Q-461)");
        }
    }

    private void requirePrescribingDoctor(long residentId) {
        if (!prescribingAuthority.canPrescribe(residentId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    "LEGAL_CONDITION_NOT_MET",
                    "Chỉ Bác sĩ có giấy phép hành nghề hợp lệ mới được kê đơn nội bộ (BR-M07-05, BR-M06-05)");
        }
    }

    private static ConditionNotMetException conditionNotMet(String code, String description) {
        return new ConditionNotMetException(List.of(new UnmetCondition(code, description)));
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.UPDATE)
    @Transactional
    public PrescriptionResponse suspend(
            Target target, long id, OrderPrescriptionBody body, Long currentUserId, boolean isDoctor) {
        Prescription p = prescriptionRepository.findById(id).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(p.getResidentId());

        if (p.getStatus() != PrescriptionStatus.ACTIVE) {
            throw conditionNotMet("INVALID_STATE", "Prescription must be ACTIVE to suspend");
        }

        validateAndSaveBasis(p, body.getExternalBasis(), PrescriptionBasisCommand.SUSPEND, currentUserId, isDoctor);

        p.suspend(SuspensionReason.ORDER);
        Prescription saved = prescriptionRepository.save(p);

        // Chuyển các liều chưa đến giờ hoặc đến giờ thành TAM_DUNG
        if (doseRepository != null) {
            List<MedicationDose> openDoses = doseRepository.findByPrescriptionIdAndStatusIn(
                    p.getId(), List.of(DoseStatus.UPCOMING, DoseStatus.DUE));
            Instant now = businessTime.now();
            for (MedicationDose d : openDoses) {
                if (!d.getScheduledTime().isBefore(now.minusSeconds(60))) {
                    d.suspend(now);
                    doseRepository.save(d);
                }
            }
        }

        return toResponse(saved);
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.UPDATE)
    @Transactional
    public PrescriptionResponse resume(
            Target target, long id, OrderPrescriptionBody body, Long currentUserId, boolean isDoctor) {
        Prescription p = prescriptionRepository.findById(id).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(p.getResidentId());

        if (p.getStatus() != PrescriptionStatus.SUSPENDED) {
            throw conditionNotMet("INVALID_STATE", "Prescription must be SUSPENDED to resume");
        }

        if (p.getSuspensionReason() == SuspensionReason.RECONCILIATION_PENDING) {
            throw conditionNotMet(
                    "CHO_DOI_CHIEU",
                    "Prescription suspended for reconciliation can only be resumed via reconciliation ticket");
        }

        validateAndSaveBasis(p, body.getExternalBasis(), PrescriptionBasisCommand.RESUME, currentUserId, isDoctor);

        p.resume();
        Prescription saved = prescriptionRepository.save(p);

        // Khôi phục các liều Tạm dừng nếu cuối cửa sổ chưa qua
        if (doseRepository != null) {
            List<MedicationDose> suspendedDoses =
                    doseRepository.findByPrescriptionIdAndStatusIn(p.getId(), List.of(DoseStatus.SUSPENDED));
            Instant now = businessTime.now();
            for (MedicationDose d : suspendedDoses) {
                if (d.getWindowTo().isAfter(now)) {
                    d.resumeFromSuspension(now);
                    doseRepository.save(d);
                }
            }
        }

        return toResponse(saved);
    }

    /**
     * Tiếp tục tạm đơn Quan trọng có trong giấy ra viện khi đang chờ đối chiếu (BR-M07-28, Q-430): căn cứ bắt buộc là giấy ra
     * viện; Bác sĩ có quyền kê đơn với đơn nội bộ, Điều dưỡng chỉ với đơn bên ngoài (Q-413, như lệnh Tiếp tục).
     */
    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.UPDATE)
    @Transactional
    public PrescriptionResponse resumeTemporarily(
            Target target, long id, OrderPrescriptionBody body, Long currentUserId, boolean isDoctor) {
        Prescription p = prescriptionRepository.findById(id).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(p.getResidentId());

        if (p.getStatus() != PrescriptionStatus.SUSPENDED
                || p.getSuspensionReason() != SuspensionReason.RECONCILIATION_PENDING) {
            throw conditionNotMet("INVALID_STATE", "Chỉ đơn Tạm dừng chờ đối chiếu mới Tiếp tục tạm (BR-M07-28)");
        }
        if (p.getTimeCriticality() != TimeCriticality.CRITICAL) {
            throw conditionNotMet("NOT_CRITICAL", "Chỉ đơn Quan trọng về thời gian được Tiếp tục tạm (BR-M07-28)");
        }
        ExternalBasisBody basis = body.getExternalBasis();
        if (basis == null || parseBasisType(basis.getBasisType()) != PrescriptionBasisType.DISCHARGE_PAPER) {
            throw conditionNotMet(
                    "DISCHARGE_PAPER_REQUIRED", "Căn cứ Tiếp tục tạm phải là giấy ra viện (BR-M07-16, BR-M07-28)");
        }

        validateAndSaveBasis(p, basis, PrescriptionBasisCommand.RESUME, currentUserId, isDoctor);

        Instant now = businessTime.now();
        String summary = "Giấy ra viện: " + (basis.getFacilityName() == null ? "" : basis.getFacilityName());
        p.resumeTemporarily(currentUserId, summary, now);
        Prescription saved = prescriptionRepository.save(p);

        if (doseRepository != null) {
            for (MedicationDose d :
                    doseRepository.findByPrescriptionIdAndStatusIn(p.getId(), List.of(DoseStatus.SUSPENDED))) {
                if (d.getWindowTo().isAfter(now)) {
                    d.resumeFromSuspension(now);
                    doseRepository.save(d);
                }
            }
        }
        return toResponse(saved);
    }

    /**
     * Cảnh báo khi Ngừng đơn cũ sớm hơn hiệu lực của đơn thay thế (BR-M07-15, api-006 {@code warnings}): khoảng giữa
     * hai mốc không có liều. Không chặn lệnh.
     */
    @Transactional(readOnly = true)
    public List<String> discontinueWarnings(long id, Instant discontinueAt) {
        Instant at = discontinueAt != null ? discontinueAt : businessTime.now();
        return prescriptionRepository
                .findByReplacesId(id)
                .filter(next ->
                        next.getStartedAt() != null && next.getStartedAt().isAfter(at))
                .map(next -> List.of("NO_DOSE_GAP"))
                .orElse(List.of());
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.UPDATE)
    @Transactional
    public PrescriptionResponse discontinue(
            Target target, long id, DiscontinuePrescriptionBody body, Long currentUserId, boolean isDoctor) {
        Prescription p = prescriptionRepository.findById(id).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(p.getResidentId());

        if (p.getStatus() == PrescriptionStatus.DISCONTINUED || p.getStatus() == PrescriptionStatus.EXPIRED) {
            throw conditionNotMet("FINAL_STATE", "Final status prescription cannot be discontinued");
        }

        Instant now = businessTime.now();
        Instant discontinueAt = body.getDiscontinueAt() != null ? body.getDiscontinueAt() : now;
        if (discontinueAt.isBefore(now.minusSeconds(60))) {
            throw conditionNotMet("INVALID_TIME", "Discontinuation time cannot be before command time");
        }

        validateAndSaveBasis(p, body.getExternalBasis(), PrescriptionBasisCommand.DISCONTINUE, currentUserId, isDoctor);

        // Trường hợp đặc biệt (BR-M07-15): Ngừng đơn thay thế còn PENDING_EFFECTIVE -> hủy thay đổi
        if (p.getStatus() == PrescriptionStatus.PENDING_EFFECTIVE && p.getReplacesId() != null) {
            p.discontinue(TerminationReason.DISCONTINUED);
            Prescription saved = prescriptionRepository.save(p);

            // Đơn cũ thôi bị ngừng tại thời điểm đã hẹn
            prescriptionRepository.findById(p.getReplacesId()).ifPresent(old -> {
                old.cancelScheduledSuspension();
                prescriptionRepository.save(old);
            });

            return toResponse(saved);
        }

        // Trường hợp thông thường: Ngừng ngay hoặc ngừng tương lai
        if (discontinueAt.isAfter(now)) {
            p.scheduleSuspensionFrom(discontinueAt);
            Prescription saved = prescriptionRepository.save(p);
            return toResponse(saved);
        } else {
            p.discontinue(TerminationReason.DISCONTINUED);
            Prescription saved = prescriptionRepository.save(p);

            // Hủy các liều chưa đóng từ thời điểm ngừng (BR-M07-07)
            if (doseRepository != null) {
                List<MedicationDose> openDoses = doseRepository.findByPrescriptionIdAndStatusIn(
                        p.getId(),
                        List.of(
                                DoseStatus.UPCOMING,
                                DoseStatus.DUE,
                                DoseStatus.LATE,
                                DoseStatus.SUSPENDED,
                                DoseStatus.LEAVE_MEDICATION));
                for (MedicationDose d : openDoses) {
                    if (!d.getScheduledTime().isBefore(discontinueAt)) {
                        d.cancel(DoseCancellationReason.DISCONTINUED, now);
                        doseRepository.save(d);
                    }
                }
            }
            return toResponse(saved);
        }
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.UPDATE)
    @Transactional
    public PrescriptionResponse changeDosage(
            Target target, long id, ChangeDosageBody body, Long currentUserId, boolean isDoctor) {
        Prescription oldPrescription = prescriptionRepository.findById(id).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(oldPrescription.getResidentId());

        if (oldPrescription.getStatus() == PrescriptionStatus.DISCONTINUED
                || oldPrescription.getStatus() == PrescriptionStatus.EXPIRED) {
            throw conditionNotMet("FINAL_STATE", "Final status prescription cannot be changed");
        }

        Instant now = businessTime.now();
        Instant effectiveFrom = body.getEffectiveFrom() != null ? body.getEffectiveFrom() : now;
        if (effectiveFrom.isBefore(now.minusSeconds(60))) {
            throw conditionNotMet("INVALID_TIME", "Effective from time cannot be before command time");
        }

        validateAndSaveBasis(
                oldPrescription,
                body.getExternalBasis(),
                PrescriptionBasisCommand.CHANGE_DOSE,
                currentUserId,
                isDoctor);

        // Chuyển đổi và kiểm tra đơn thuốc mới (bỏ qua trùng hoạt chất với chính oldPrescription - BR-M07-06 scenario
        // 4)
        resolveMedicationOnBody(body.getNewPrescription());
        CreatePrescriptionCommand cmd = toCommand(body.getNewPrescription(), currentUserId);
        rejectFacilityPrescribingAndSupply(cmd, isDoctor);
        PrescriptionCheckResult checkResult =
                check(target, oldPrescription.getResidentId(), cmd, oldPrescription.getId());

        // Kiểm tra xem các vấn đề (issues) đã được người dùng xác nhận lý do chưa
        if (!checkResult.issues().isEmpty()) {
            boolean allConfirmed = checkResult.issues().stream()
                    .allMatch(issue -> cmd.confirmedIssues() != null
                            && cmd.confirmedIssues().containsKey(issue.issueCode())
                            && !cmd.confirmedIssues().get(issue.issueCode()).isBlank());
            if (!allConfirmed) {
                List<UnmetCondition> conditions = checkResult.issues().stream()
                        .map(i -> new UnmetCondition(
                                i.issueCode(),
                                i.activeIngredient() != null ? i.activeIngredient() : "Issue " + i.issueCode()))
                        .toList();
                throw new ConditionNotMetException(conditions);
            }
        }

        Medication med = medicationRepository.findById(cmd.medicationId()).orElseThrow(NotFoundException::new);

        // 1. Cập nhật đơn cũ: nếu hiệu lực ngay thì DA_NGUNG (lý do REPLACED); nếu tương lai thì đặt suspendedFrom
        if (effectiveFrom.isAfter(now)) {
            oldPrescription.scheduleSuspensionFrom(effectiveFrom);
            prescriptionRepository.save(oldPrescription);
        } else {
            oldPrescription.discontinue(TerminationReason.REPLACED);
            prescriptionRepository.save(oldPrescription);

            // Hủy các liều chưa đóng của đơn cũ từ thời điểm hiệu lực
            if (doseRepository != null) {
                List<MedicationDose> openDoses = doseRepository.findByPrescriptionIdAndStatusIn(
                        oldPrescription.getId(),
                        List.of(
                                DoseStatus.UPCOMING,
                                DoseStatus.DUE,
                                DoseStatus.LATE,
                                DoseStatus.SUSPENDED,
                                DoseStatus.LEAVE_MEDICATION));
                for (MedicationDose d : openDoses) {
                    if (!d.getScheduledTime().isBefore(effectiveFrom)) {
                        d.cancel(DoseCancellationReason.REPLACED, now);
                        doseRepository.save(d);
                    }
                }
            }
        }

        // 2. Tạo đơn thay thế mới
        PrescriptionStatus newStatus =
                effectiveFrom.isAfter(now) ? PrescriptionStatus.PENDING_EFFECTIVE : PrescriptionStatus.ACTIVE;

        Prescription newPrescription = new Prescription(
                oldPrescription.getResidentId(),
                cmd.medicationId(),
                cmd.dosage(),
                cmd.dosageUnit(),
                cmd.route(),
                cmd.prescriptionType(),
                cmd.frequencyType(),
                cmd.timedSlots(),
                cmd.everyNHours(),
                cmd.firstSlot(),
                cmd.daysOfWeek(),
                cmd.minIntervalMinutes(),
                cmd.maxDosesPer24h(),
                effectiveFrom,
                cmd.endedAt(),
                cmd.medicationSource(),
                cmd.prescriberType(),
                cmd.facilityName(),
                cmd.prescriberName(),
                cmd.prescriberId(),
                cmd.prescribedAt(),
                cmd.prescriptionFileId(),
                cmd.instructionNote(),
                newStatus,
                false,
                null,
                null,
                currentUserId,
                now,
                med.getAllergenIds(),
                businessTime.now());

        newPrescription.applyBf07(
                criticalityOf(cmd.timeCriticality()), measurementsJson(cmd.requiredMeasurements()), cmd.indication());
        newPrescription.markReplaces(oldPrescription.getId());
        Prescription savedNew = prescriptionRepository.save(newPrescription);
        moveFamilyBatches(oldPrescription.getId(), savedNew, med, effectiveFrom.isAfter(now), now);

        // Lưu các vấn đề đã xác nhận vào prescription_issue
        if (!checkResult.issues().isEmpty()) {
            List<PrescriptionIssue> issuesToSave = new ArrayList<>();
            for (PrescriptionIssueView issueView : checkResult.issues()) {
                String reason =
                        cmd.confirmedIssues() != null ? cmd.confirmedIssues().get(issueView.issueCode()) : null;
                PrescriptionIssue issue = new PrescriptionIssue(
                        savedNew.getId(),
                        null,
                        null,
                        issueView.issueType(),
                        issueView.issueCode(),
                        issueView.duplicatePrescriptionId(),
                        issueView.allergyItemId(),
                        issueView.severity(),
                        issueView.activeIngredient(),
                        issueView.manualReviewRequired(),
                        reason,
                        currentUserId,
                        now,
                        businessTime.now());
                issuesToSave.add(issue);
            }
            prescriptionIssueRepository.saveAll(issuesToSave);
        }

        return toResponse(savedNew);
    }

    @RequiresPermission(function = Function.PRESCRIPTION, operation = Operation.UPDATE)
    @Transactional
    public PrescriptionResponse extend(
            Target target, long id, ExtendPrescriptionBody body, Long currentUserId, boolean isDoctor) {
        Prescription p = prescriptionRepository.findById(id).orElseThrow(NotFoundException::new);
        residentMedicationLock.lock(p.getResidentId());

        if (p.getStatus() != PrescriptionStatus.ACTIVE && p.getStatus() != PrescriptionStatus.SUSPENDED) {
            throw conditionNotMet("INVALID_STATE", "Only ACTIVE or SUSPENDED prescriptions can be extended");
        }

        LocalDate newEndedAt = body.getNewEndedAt();
        if (newEndedAt != null && p.getEndedAt() != null && !newEndedAt.isAfter(p.getEndedAt())) {
            throw conditionNotMet("INVALID_END_DATE", "New end date must be strictly after current end date (FR-015)");
        }

        validateAndSaveBasis(p, body.getExternalBasis(), PrescriptionBasisCommand.EXTEND, currentUserId, isDoctor);

        p.changeEndDate(newEndedAt);
        if (newEndedAt == null
                || newEndedAt.isAfter(businessTime
                        .today()
                        .plusDays(parameters
                                .read(ParameterCode.CFG_M07_04)
                                .asDuration()
                                .toDays()))) {
            p.clearExpirationWarning();
        }

        Prescription saved = prescriptionRepository.save(p);
        return toResponse(saved);
    }

    private void validateAndSaveBasis(
            Prescription p,
            ExternalBasisBody basisBody,
            PrescriptionBasisCommand cmd,
            Long currentUserId,
            boolean isDoctor) {
        if (isDoctor) {
            // Gia hạn (FR-015), tiếp tục (Q-413) đơn nội bộ là cho dùng thuốc tiếp: cần quyền kê đơn hợp lệ (FR-005).
            // Tạm dừng, ngừng không bị khóa khi giấy phép có vấn đề, để vẫn dừng được thuốc.
            if (p.getPrescriberType() == PrescriberType.INTERNAL
                    && (cmd == PrescriptionBasisCommand.EXTEND || cmd == PrescriptionBasisCommand.RESUME)) {
                requirePrescribingDoctor(p.getResidentId());
            }
            if (basisBody != null
                    && basisBody.getFacilityName() != null
                    && !basisBody.getFacilityName().isBlank()) {
                saveBasis(p.getId(), basisBody, cmd, currentUserId);
            }
            return;
        }

        // Dành cho Điều dưỡng (hoặc phi bác sĩ)
        if (p.getPrescriberType() != PrescriberType.EXTERNAL) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    "FORBIDDEN",
                    "Only physicians can modify internal facility prescriptions (FR-011, FR-006)");
        }

        if (basisBody == null
                || basisBody.getFacilityName() == null
                || basisBody.getFacilityName().isBlank()
                || basisBody.getPrescriberName() == null
                || basisBody.getPrescriberName().isBlank()
                || basisBody.getPrescribedDate() == null
                || basisBody.getBasisType() == null
                || basisBody.getBasisType().isBlank()) {
            throw conditionNotMet(
                    "EXTERNAL_BASIS_REQUIRED",
                    "External prescription modification by nurse requires complete external basis (BR-M07-16, FR-013)");
        }

        PrescriptionBasisType type = parseBasisType(basisBody.getBasisType());
        if (type == null) {
            throw conditionNotMet("EXTERNAL_BASIS_REQUIRED", "Invalid basis type: " + basisBody.getBasisType());
        }

        if (type == PrescriptionBasisType.PHONE_ORDER) {
            if (basisBody.getCallerName() == null
                    || basisBody.getCallerName().isBlank()
                    || basisBody.getReceiverName() == null
                    || basisBody.getReceiverName().isBlank()
                    || basisBody.getCalledAt() == null) {
                throw conditionNotMet(
                        "EXTERNAL_BASIS_REQUIRED",
                        "Phone order basis requires callerName, receiverName, and calledAt (BR-M07-16)");
            }
        } else {
            if (basisBody.getDocumentFileId() == null) {
                throw conditionNotMet(
                        "EXTERNAL_BASIS_REQUIRED", "Document-based basis requires documentFileId (BR-M07-16)");
            }
        }

        saveBasis(p.getId(), basisBody, cmd, currentUserId);
    }

    private void saveBasis(
            Long prescriptionId, ExternalBasisBody basisBody, PrescriptionBasisCommand cmd, Long currentUserId) {
        PrescriptionBasisType type = parseBasisType(basisBody.getBasisType());
        PrescriptionBasis basis = new PrescriptionBasis(
                prescriptionId,
                cmd,
                basisBody.getFacilityName(),
                basisBody.getPrescriberName(),
                basisBody.getPrescribedDate(),
                type != null ? type : PrescriptionBasisType.NEW_PRESCRIPTION,
                basisBody.getCallerName(),
                basisBody.getReceiverName(),
                basisBody.getCalledAt(),
                basisBody.getDocumentFileId(),
                currentUserId,
                businessTime.now(),
                businessTime.now());
        prescriptionBasisRepository.save(basis);
    }

    private PrescriptionBasisType parseBasisType(String s) {
        if (s == null) return null;
        return switch (s.toUpperCase()) {
            case "DON_MOI", "NEW_PRESCRIPTION" -> PrescriptionBasisType.NEW_PRESCRIPTION;
            case "GIAY_RA_VIEN", "DISCHARGE_PAPER" -> PrescriptionBasisType.DISCHARGE_PAPER;
            case "DIEN_THOAI", "PHONE_ORDER" -> PrescriptionBasisType.PHONE_ORDER;
            default -> {
                try {
                    yield PrescriptionBasisType.valueOf(s.toUpperCase());
                } catch (Exception e) {
                    yield null;
                }
            }
        };
    }

    // --- Triển khai PrescriptionApi (M07.api) ---

    @Override
    @Transactional(readOnly = true)
    public List<PrescriptionView> unendedFacilityPrescriptions(long residentId) {
        return prescriptionRepository.findUnendedFacilityByResidentId(residentId).stream()
                .map(this::toPrescriptionView)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActiveMedicationView> activeMedications(long residentId) {
        return prescriptionRepository.findUnendedByResidentId(residentId).stream()
                .map(p -> {
                    Medication med =
                            medicationRepository.findById(p.getMedicationId()).orElse(null);
                    String medName = med != null ? med.getName() : "Unknown";
                    String strength = med != null ? med.getConcentration() : "";
                    String form = med != null ? med.getDosageForm() : "";
                    MedicationSummary summary = new MedicationSummary(p.getMedicationId(), medName, "", strength, form);
                    List<java.time.LocalTime> scheduledTimes = java.util.Collections.emptyList();
                    if (p.getTimedSlots() != null && !p.getTimedSlots().isBlank()) {
                        try {
                            com.fasterxml.jackson.databind.ObjectMapper mapper =
                                    new com.fasterxml.jackson.databind.ObjectMapper();
                            String[] arr = mapper.readValue(p.getTimedSlots(), String[].class);
                            scheduledTimes = java.util.Arrays.stream(arr)
                                    .map(java.time.LocalTime::parse)
                                    .toList();
                        } catch (Exception ignored) {
                        }
                    }
                    String prnLimits = "";
                    if (p.getMinIntervalMinutes() != null || p.getMaxDosesPer24h() != null) {
                        prnLimits = String.format(
                                "minInterval: %s min, max24h: %s", p.getMinIntervalMinutes(), p.getMaxDosesPer24h());
                    }
                    return new ActiveMedicationView(
                            p.getId(),
                            summary,
                            p.getDosage() != null ? p.getDosage().toPlainString() + " " + p.getDosageUnit() : "",
                            p.getRoute(),
                            scheduledTimes,
                            prnLimits,
                            p.getMedicationSource(),
                            p.getStatus().name());
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PrescriptionView> history(long residentId) {
        return prescriptionRepository.findHistoryByResidentId(residentId).stream()
                .map(this::toPrescriptionView)
                .toList();
    }

    // --- Helper mappers ---

    private PrescriptionView toPrescriptionView(Prescription p) {
        Medication med = medicationRepository.findById(p.getMedicationId()).orElse(null);
        MedicationSummary summary = med != null
                ? new MedicationSummary(med.getId(), med.getName(), "", med.getConcentration(), med.getDosageForm())
                : new MedicationSummary(p.getMedicationId(), "", "", "", "");

        Long replacedBy = prescriptionRepository
                .findByReplacesId(p.getId())
                .map(Prescription::getId)
                .orElse(null);

        return new PrescriptionView(
                p.getId(),
                p.getResidentId(),
                p.getPrescriptionType().name(),
                p.getStatus().name(),
                p.getMedicationSource(),
                p.getStartedAt() != null
                        ? LocalDate.ofInstant(p.getStartedAt(), java.time.ZoneId.of("Asia/Ho_Chi_Minh"))
                        : null,
                p.getEndedAt(),
                summary,
                p.getInstructionNote(),
                replacedBy);
    }

    private PrescriptionResponse toResponse(Prescription p) {
        Long replacedBy = prescriptionRepository
                .findByReplacesId(p.getId())
                .map(Prescription::getId)
                .orElse(null);
        List<PrescriptionIssue> issues = prescriptionIssueRepository.findByPrescriptionId(p.getId());

        List<String> allowedCommands = new ArrayList<>();
        if (p.getStatus() == PrescriptionStatus.ACTIVE) {
            allowedCommands.add("SUSPEND");
            allowedCommands.add("DISCONTINUE");
            allowedCommands.add("CHANGE_DOSE");
            allowedCommands.add("EXTEND");
        } else if (p.getStatus() == PrescriptionStatus.SUSPENDED) {
            allowedCommands.add("RESUME");
            allowedCommands.add("DISCONTINUE");
            allowedCommands.add("EXTEND");
            if (p.getSuspensionReason() == SuspensionReason.RECONCILIATION_PENDING
                    && p.getTimeCriticality() == TimeCriticality.CRITICAL) {
                allowedCommands.add("RESUME_TEMPORARILY");
            }
        }

        return PrescriptionResponse.from(p, replacedBy, false, issues, List.of(), allowedCommands, List.of());
    }
}
