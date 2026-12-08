package com.eldercare.backend.medication.internal.reconciliation.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * Medication reconciliation item line entity (FR-036). Dòng lưu trong cột JSON `lines` của phiếu: so sánh theo giá trị
 * để Hibernate không coi phiếu là bẩn mỗi lần đọc (phiếu Đã xác nhận bị trigger chặn UPDATE; FR-034a).
 */
public class ReconciliationItem {

    private Long id;

    private Long reconciliationId;

    private int itemOrder;

    private ReconciliationItemSource source;

    private Long prescriptionId;

    private Long admissionMedicationItemId;

    private String medicationDescription;

    private ReconciliationDecision decision;

    private String nurseFinding;

    private String comparisonSummary;

    private Instant lastHospitalDoseAt;

    private String reason;

    private String newPrescriptionJson;

    private Long createdById;

    private Instant createdAt;

    private boolean discontinuedOutsideTicket = false;

    private Long createdPrescriptionId;

    private Long batchId;

    private java.math.BigDecimal receivedQuantity;

    private String receivedUnit;

    private java.time.LocalDate expiryDate;

    private Long createdBatchId;

    /** Kiểm tra tiếp nhận lô thuốc ghi trên dòng (4 nhóm của 8 tiêu chí, BR-M07-30, Q-503). */
    private Boolean labelOk;

    private Boolean expiryOk;

    private Boolean packagingOk;

    private Boolean nameOk;

    protected ReconciliationItem() {}

    public ReconciliationItem(
            Long reconciliationId,
            int itemOrder,
            ReconciliationItemSource source,
            Long prescriptionId,
            Long admissionMedicationItemId,
            String medicationDescription,
            ReconciliationDecision decision,
            String reason,
            String newPrescriptionJson,
            Long createdById,
            Instant createdAt,
            Instant now) {
        this.reconciliationId = reconciliationId;
        this.itemOrder = itemOrder;
        this.source = source;
        this.prescriptionId = prescriptionId;
        this.admissionMedicationItemId = admissionMedicationItemId;
        this.medicationDescription = medicationDescription;
        this.decision = decision;
        this.reason = reason;
        this.newPrescriptionJson = newPrescriptionJson;
        this.createdById = createdById;
        this.createdAt = createdAt != null ? createdAt : now;
    }

    public void updateDecision(ReconciliationDecision decision, String reason, String newPrescriptionJson) {
        this.decision = decision;
        this.reason = reason;
        this.newPrescriptionJson = newPrescriptionJson;
    }

    public void recordCreatedPrescription(Long createdPrescriptionId) {
        this.createdPrescriptionId = createdPrescriptionId;
    }

    public void recordCreatedBatch(Long createdBatchId) {
        this.createdBatchId = createdBatchId;
    }

    public void assignId(Long id) {
        if (this.id == null) {
            this.id = id;
        }
    }

    // --- Getters ---

    public Long getId() {
        return id;
    }

    public Long getReconciliationId() {
        return reconciliationId;
    }

    public int getItemOrder() {
        return itemOrder;
    }

    public ReconciliationItemSource getSource() {
        return source;
    }

    public Long getPrescriptionId() {
        return prescriptionId;
    }

    public Long getAdmissionMedicationItemId() {
        return admissionMedicationItemId;
    }

    public String getMedicationDescription() {
        return medicationDescription;
    }

    public ReconciliationDecision getDecision() {
        return decision;
    }

    public String getReason() {
        return reason;
    }

    public String getNewPrescriptionJson() {
        return newPrescriptionJson;
    }

    public Long getCreatedById() {
        return createdById;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isDiscontinuedOutsideTicket() {
        return discontinuedOutsideTicket;
    }

    public Long getCreatedPrescriptionId() {
        return createdPrescriptionId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ReconciliationItem that)) {
            return false;
        }
        return Objects.equals(id, that.id)
                && Objects.equals(reconciliationId, that.reconciliationId)
                && itemOrder == that.itemOrder
                && source == that.source
                && Objects.equals(prescriptionId, that.prescriptionId)
                && Objects.equals(admissionMedicationItemId, that.admissionMedicationItemId)
                && Objects.equals(medicationDescription, that.medicationDescription)
                && decision == that.decision
                && Objects.equals(nurseFinding, that.nurseFinding)
                && Objects.equals(comparisonSummary, that.comparisonSummary)
                && Objects.equals(lastHospitalDoseAt, that.lastHospitalDoseAt)
                && Objects.equals(reason, that.reason)
                && Objects.equals(newPrescriptionJson, that.newPrescriptionJson)
                && Objects.equals(createdById, that.createdById)
                && Objects.equals(createdAt, that.createdAt)
                && discontinuedOutsideTicket == that.discontinuedOutsideTicket
                && Objects.equals(createdPrescriptionId, that.createdPrescriptionId)
                && Objects.equals(batchId, that.batchId)
                && Objects.equals(receivedQuantity, that.receivedQuantity)
                && Objects.equals(receivedUnit, that.receivedUnit)
                && Objects.equals(expiryDate, that.expiryDate)
                && Objects.equals(createdBatchId, that.createdBatchId)
                && Objects.equals(labelOk, that.labelOk)
                && Objects.equals(expiryOk, that.expiryOk)
                && Objects.equals(packagingOk, that.packagingOk)
                && Objects.equals(nameOk, that.nameOk);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                id,
                reconciliationId,
                itemOrder,
                source,
                prescriptionId,
                admissionMedicationItemId,
                medicationDescription,
                decision,
                nurseFinding,
                comparisonSummary,
                lastHospitalDoseAt,
                reason,
                newPrescriptionJson,
                createdById,
                createdAt,
                discontinuedOutsideTicket,
                createdPrescriptionId,
                batchId,
                receivedQuantity,
                receivedUnit,
                expiryDate,
                createdBatchId,
                labelOk,
                expiryOk,
                packagingOk,
                nameOk);
    }

    public Boolean getLabelOk() {
        return labelOk;
    }

    public Boolean getExpiryOk() {
        return expiryOk;
    }

    public Boolean getPackagingOk() {
        return packagingOk;
    }

    public Boolean getNameOk() {
        return nameOk;
    }

    /** Ghi kết quả kiểm tra tiếp nhận; null cả bốn là chưa kiểm. */
    public void recordIntakeChecks(Boolean labelOk, Boolean expiryOk, Boolean packagingOk, Boolean nameOk) {
        this.labelOk = labelOk;
        this.expiryOk = expiryOk;
        this.packagingOk = packagingOk;
        this.nameOk = nameOk;
    }

    /** Đã ghi đủ bốn nhóm kiểm tra tiếp nhận. */
    public boolean hasIntakeChecks() {
        return labelOk != null && expiryOk != null && packagingOk != null && nameOk != null;
    }

    public boolean intakeChecksPassed() {
        return hasIntakeChecks() && labelOk && expiryOk && packagingOk && nameOk;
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

    public Instant getLastHospitalDoseAt() {
        return lastHospitalDoseAt;
    }

    public void setLastHospitalDoseAt(Instant lastHospitalDoseAt) {
        this.lastHospitalDoseAt = lastHospitalDoseAt;
    }
}
