package com.eldercare.backend.medication.internal.reconciliation.domain;

import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Medication reconciliation line item response (FR-036).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReconciliationItemResponse {

    private Long id;
    private String source;
    private Long prescriptionId;
    private Long admissionMedicationItemId;
    private String medicationDescription;
    private String decision;
    private String nurseFinding;
    private String comparisonSummary;
    private java.time.Instant lastHospitalDoseAt;
    private String reason;
    private CreatePrescriptionBody newPrescription;
    private Boolean discontinuedOutsideTicket;
    private Boolean medicationRemovedFromProfile;
    private Long createdPrescriptionId;
    private Long batchId;
    private java.math.BigDecimal receivedQuantity;
    private String receivedUnit;
    private java.time.LocalDate expiryDate;
    private Long createdBatchId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Long getPrescriptionId() {
        return prescriptionId;
    }

    public void setPrescriptionId(Long prescriptionId) {
        this.prescriptionId = prescriptionId;
    }

    public Long getAdmissionMedicationItemId() {
        return admissionMedicationItemId;
    }

    public void setAdmissionMedicationItemId(Long admissionMedicationItemId) {
        this.admissionMedicationItemId = admissionMedicationItemId;
    }

    public String getMedicationDescription() {
        return medicationDescription;
    }

    public void setMedicationDescription(String medicationDescription) {
        this.medicationDescription = medicationDescription;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public CreatePrescriptionBody getNewPrescription() {
        return newPrescription;
    }

    public void setNewPrescription(CreatePrescriptionBody newPrescription) {
        this.newPrescription = newPrescription;
    }

    public Boolean getDiscontinuedOutsideTicket() {
        return discontinuedOutsideTicket;
    }

    public void setDiscontinuedOutsideTicket(Boolean discontinuedOutsideTicket) {
        this.discontinuedOutsideTicket = discontinuedOutsideTicket;
    }

    public Boolean getMedicationRemovedFromProfile() {
        return medicationRemovedFromProfile;
    }

    public void setMedicationRemovedFromProfile(Boolean medicationRemovedFromProfile) {
        this.medicationRemovedFromProfile = medicationRemovedFromProfile;
    }

    public Long getCreatedPrescriptionId() {
        return createdPrescriptionId;
    }

    public void setCreatedPrescriptionId(Long createdPrescriptionId) {
        this.createdPrescriptionId = createdPrescriptionId;
    }

    public String getNurseFinding() {
        return nurseFinding;
    }

    public void setNurseFinding(String nurseFinding) {
        this.nurseFinding = nurseFinding;
    }

    public String getComparisonSummary() {
        return comparisonSummary;
    }

    public void setComparisonSummary(String comparisonSummary) {
        this.comparisonSummary = comparisonSummary;
    }

    public java.time.Instant getLastHospitalDoseAt() {
        return lastHospitalDoseAt;
    }

    public void setLastHospitalDoseAt(java.time.Instant lastHospitalDoseAt) {
        this.lastHospitalDoseAt = lastHospitalDoseAt;
    }

    public Long getBatchId() {
        return batchId;
    }

    public void setBatchId(Long batchId) {
        this.batchId = batchId;
    }

    public java.math.BigDecimal getReceivedQuantity() {
        return receivedQuantity;
    }

    public void setReceivedQuantity(java.math.BigDecimal receivedQuantity) {
        this.receivedQuantity = receivedQuantity;
    }

    public String getReceivedUnit() {
        return receivedUnit;
    }

    public void setReceivedUnit(String receivedUnit) {
        this.receivedUnit = receivedUnit;
    }

    public java.time.LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(java.time.LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public Long getCreatedBatchId() {
        return createdBatchId;
    }

    public void setCreatedBatchId(Long createdBatchId) {
        this.createdBatchId = createdBatchId;
    }

    private Boolean labelOk;

    private Boolean expiryOk;

    private Boolean packagingOk;

    private Boolean nameOk;

    public Boolean getLabelOk() {
        return labelOk;
    }

    public void setLabelOk(Boolean labelOk) {
        this.labelOk = labelOk;
    }

    public Boolean getExpiryOk() {
        return expiryOk;
    }

    public void setExpiryOk(Boolean expiryOk) {
        this.expiryOk = expiryOk;
    }

    public Boolean getPackagingOk() {
        return packagingOk;
    }

    public void setPackagingOk(Boolean packagingOk) {
        this.packagingOk = packagingOk;
    }

    public Boolean getNameOk() {
        return nameOk;
    }

    public void setNameOk(Boolean nameOk) {
        this.nameOk = nameOk;
    }
}
