package com.eldercare.backend.medication.internal.prescription.domain;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Request body for creating a new prescription (schema DonThuocMoi in api-006.yaml).
 */
public class CreatePrescriptionBody {

    private Long medicationId;

    private String customMedicationName;

    private String customConcentration;

    private String customDosageForm;

    private String customUsageUnit;

    private String customActiveIngredient;

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal dosage;

    private String dosageUnit;

    @NotEmpty
    private String route;

    @NotEmpty
    private String prescriptionType; // PERIODIC | PRN

    @Valid
    private FrequencyBody frequency;

    private Integer minIntervalMinutes;

    private Integer maxDosesPer24h;

    @NotNull
    private Instant startedAt;

    private LocalDate endedAt;

    @NotEmpty
    private String medicationSource; // FACILITY | FAMILY_SENT

    @NotNull
    @Valid
    private PrescriberBody prescriber;

    private String instructionNote;

    private boolean pendingAdmission;

    /**
     * Đơn cũ mà đơn này thay thế (Thay đổi liều trên phiếu đối chiếu, BR-M07-07): chỉ gán trong hệ thống, không nhận từ
     * API; ghi lúc tạo vì trigger trg_prescription_lock chặn sửa replaces_id.
     */
    @com.fasterxml.jackson.annotation.JsonIgnore
    private Long replacesId;

    public Long getReplacesId() {
        return replacesId;
    }

    public void setReplacesId(Long replacesId) {
        this.replacesId = replacesId;
    }

    private String timeCriticality; // NORMAL | CRITICAL

    private List<String> requiredMeasurements;

    private String measurementConditions;

    private boolean chronicDisease;

    /** Q-512: mỗi lần dùng khi cần phải có Bác sĩ đồng ý. */
    private Boolean requiresDoctorAgreement;

    public Boolean getRequiresDoctorAgreement() {
        return requiresDoctorAgreement;
    }

    public void setRequiresDoctorAgreement(Boolean requiresDoctorAgreement) {
        this.requiresDoctorAgreement = requiresDoctorAgreement;
    }

    private String indication;

    @Valid
    private List<ConfirmedIssueBody> confirmedIssues;

    public Long getMedicationId() {
        return medicationId;
    }

    public void setMedicationId(Long medicationId) {
        this.medicationId = medicationId;
    }

    public String getCustomMedicationName() {
        return customMedicationName;
    }

    public void setCustomMedicationName(String customMedicationName) {
        this.customMedicationName = customMedicationName;
    }

    public String getCustomConcentration() {
        return customConcentration;
    }

    public void setCustomConcentration(String customConcentration) {
        this.customConcentration = customConcentration;
    }

    public String getCustomDosageForm() {
        return customDosageForm;
    }

    public void setCustomDosageForm(String customDosageForm) {
        this.customDosageForm = customDosageForm;
    }

    public String getCustomUsageUnit() {
        return customUsageUnit;
    }

    public void setCustomUsageUnit(String customUsageUnit) {
        this.customUsageUnit = customUsageUnit;
    }

    public String getCustomActiveIngredient() {
        return customActiveIngredient;
    }

    public void setCustomActiveIngredient(String customActiveIngredient) {
        this.customActiveIngredient = customActiveIngredient;
    }

    public BigDecimal getDosage() {
        return dosage;
    }

    public void setDosage(BigDecimal dosage) {
        this.dosage = dosage;
    }

    public String getDosageUnit() {
        return dosageUnit;
    }

    public void setDosageUnit(String dosageUnit) {
        this.dosageUnit = dosageUnit;
    }

    public String getUnit() {
        return dosageUnit;
    }

    public void setUnit(String unit) {
        this.dosageUnit = unit;
    }

    public String getRoute() {
        return route;
    }

    public void setRoute(String route) {
        this.route = route;
    }

    public String getPrescriptionType() {
        return prescriptionType;
    }

    public void setPrescriptionType(String prescriptionType) {
        this.prescriptionType = prescriptionType;
    }

    public FrequencyBody getFrequency() {
        return frequency;
    }

    public void setFrequency(FrequencyBody frequency) {
        this.frequency = frequency;
    }

    public Integer getMinIntervalMinutes() {
        return minIntervalMinutes;
    }

    public void setMinIntervalMinutes(Integer minIntervalMinutes) {
        this.minIntervalMinutes = minIntervalMinutes;
    }

    public Integer getMaxDosesPer24h() {
        return maxDosesPer24h;
    }

    public void setMaxDosesPer24h(Integer maxDosesPer24h) {
        this.maxDosesPer24h = maxDosesPer24h;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDate getEndedAt() {
        return endedAt;
    }

    public void setEndedAt(LocalDate endedAt) {
        this.endedAt = endedAt;
    }

    public String getMedicationSource() {
        return medicationSource;
    }

    public void setMedicationSource(String medicationSource) {
        this.medicationSource = medicationSource;
    }

    public PrescriberBody getPrescriber() {
        return prescriber;
    }

    public void setPrescriber(PrescriberBody prescriber) {
        this.prescriber = prescriber;
    }

    public String getInstructionNote() {
        return instructionNote;
    }

    public void setInstructionNote(String instructionNote) {
        this.instructionNote = instructionNote;
    }

    public String getTimeCriticality() {
        return timeCriticality;
    }

    public void setTimeCriticality(String timeCriticality) {
        this.timeCriticality = timeCriticality;
    }

    public List<String> getRequiredMeasurements() {
        return requiredMeasurements;
    }

    public void setRequiredMeasurements(List<String> requiredMeasurements) {
        this.requiredMeasurements = requiredMeasurements;
    }

    public String getMeasurementConditions() {
        return measurementConditions;
    }

    public void setMeasurementConditions(String measurementConditions) {
        this.measurementConditions = measurementConditions;
    }

    public boolean isChronicDisease() {
        return chronicDisease;
    }

    public void setChronicDisease(boolean chronicDisease) {
        this.chronicDisease = chronicDisease;
    }

    public String getIndication() {
        return indication;
    }

    public void setIndication(String indication) {
        this.indication = indication;
    }

    public boolean isPendingAdmission() {
        return pendingAdmission;
    }

    public void setPendingAdmission(boolean pendingAdmission) {
        this.pendingAdmission = pendingAdmission;
    }

    public List<ConfirmedIssueBody> getConfirmedIssues() {
        return confirmedIssues;
    }

    public void setConfirmedIssues(List<ConfirmedIssueBody> confirmedIssues) {
        this.confirmedIssues = confirmedIssues;
    }
}
