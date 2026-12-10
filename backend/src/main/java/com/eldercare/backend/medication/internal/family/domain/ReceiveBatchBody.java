package com.eldercare.backend.medication.internal.family.domain;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class ReceiveBatchBody {

    private Instant receivedAt;

    private Long medicationId;

    private String customName;

    private String customActiveIngredient;

    private String customConcentration;

    private String dosageForm;

    private String route;

    private ReconciliationOrderBody reconciliationOrder;

    /** Thông tin toa thuốc gửi kèm khi tiếp nhận thuốc định kỳ / theo toa. */
    public static class ReconciliationOrderBody {
        private String reason;
        private String reasonDetail;
        private String facilityName;
        private String prescriberName;
        private LocalDate prescribedAt;
        private String comparisonSource;
        private Long attachmentFileId;
        private String attachmentName;
        private String nurseNote;
        private com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody newPrescription;

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }

        public String getReasonDetail() {
            return reasonDetail;
        }

        public void setReasonDetail(String reasonDetail) {
            this.reasonDetail = reasonDetail;
        }

        public String getFacilityName() {
            return facilityName;
        }

        public void setFacilityName(String facilityName) {
            this.facilityName = facilityName;
        }

        public String getPrescriberName() {
            return prescriberName;
        }

        public void setPrescriberName(String prescriberName) {
            this.prescriberName = prescriberName;
        }

        public LocalDate getPrescribedAt() {
            return prescribedAt;
        }

        public void setPrescribedAt(LocalDate prescribedAt) {
            this.prescribedAt = prescribedAt;
        }

        public String getComparisonSource() {
            return comparisonSource;
        }

        public void setComparisonSource(String comparisonSource) {
            this.comparisonSource = comparisonSource;
        }

        public Long getAttachmentFileId() {
            return attachmentFileId;
        }

        public void setAttachmentFileId(Long attachmentFileId) {
            this.attachmentFileId = attachmentFileId;
        }

        public String getAttachmentName() {
            return attachmentName;
        }

        public void setAttachmentName(String attachmentName) {
            this.attachmentName = attachmentName;
        }

        public String getNurseNote() {
            return nurseNote;
        }

        public void setNurseNote(String nurseNote) {
            this.nurseNote = nurseNote;
        }

        public com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody
                getNewPrescription() {
            return newPrescription;
        }

        public void setNewPrescription(
                com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody newPrescription) {
            this.newPrescription = newPrescription;
        }
    }

    @NotNull(message = "Initial quantity is required")
    @DecimalMin(value = "0.01", message = "Initial quantity must be > 0")
    private BigDecimal initialQuantity;

    @NotNull(message = "Unit is required")
    private String unit;

    private LocalDate expiryDate;

    private String packagingCondition;

    private boolean hasPrescription;

    private List<Long> fileIds;

    @NotNull(message = "Deliverer type is required")
    private String delivererType;

    private Long delivererId;

    private String delivererName;

    private String relationship;

    private Long purchaseRequestId;

    private Boolean labelOk;

    private Boolean expiryOk;

    private Boolean packagingOk;

    private Boolean nameOk;

    // Getters and Setters
    public Boolean getLabelOk() {
        return labelOk;
    }

    /** Q-512: đơn dùng khi cần theo hướng dẫn gia đình lập cùng lệnh tiếp nhận. */
    private com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody prnOrder;

    public com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody getPrnOrder() {
        return prnOrder;
    }

    public void setPrnOrder(
            com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody prnOrder) {
        this.prnOrder = prnOrder;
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

    public Long getMedicationId() {
        return medicationId;
    }

    public void setMedicationId(Long medicationId) {
        this.medicationId = medicationId;
    }

    public String getCustomName() {
        return customName;
    }

    public void setCustomName(String customName) {
        this.customName = customName;
    }

    public String getCustomActiveIngredient() {
        return customActiveIngredient;
    }

    public void setCustomActiveIngredient(String customActiveIngredient) {
        this.customActiveIngredient = customActiveIngredient;
    }

    public String getCustomConcentration() {
        return customConcentration;
    }

    public void setCustomConcentration(String customConcentration) {
        this.customConcentration = customConcentration;
    }

    public BigDecimal getInitialQuantity() {
        return initialQuantity;
    }

    public void setInitialQuantity(BigDecimal initialQuantity) {
        this.initialQuantity = initialQuantity;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public String getPackagingCondition() {
        return packagingCondition;
    }

    public void setPackagingCondition(String packagingCondition) {
        this.packagingCondition = packagingCondition;
    }

    public boolean isHasPrescription() {
        return hasPrescription;
    }

    public void setHasPrescription(boolean hasPrescription) {
        this.hasPrescription = hasPrescription;
    }

    public List<Long> getFileIds() {
        return fileIds;
    }

    public void setFileIds(List<Long> fileIds) {
        this.fileIds = fileIds;
    }

    public String getDelivererType() {
        return delivererType;
    }

    public void setDelivererType(String delivererType) {
        this.delivererType = delivererType;
    }

    public Long getDelivererId() {
        return delivererId;
    }

    public void setDelivererId(Long delivererId) {
        this.delivererId = delivererId;
    }

    public String getDelivererName() {
        return delivererName;
    }

    public void setDelivererName(String delivererName) {
        this.delivererName = delivererName;
    }

    public String getRelationship() {
        return relationship;
    }

    public void setRelationship(String relationship) {
        this.relationship = relationship;
    }

    public Long getPurchaseRequestId() {
        return purchaseRequestId;
    }

    public void setPurchaseRequestId(Long purchaseRequestId) {
        this.purchaseRequestId = purchaseRequestId;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(Instant receivedAt) {
        this.receivedAt = receivedAt;
    }

    public String getDosageForm() {
        return dosageForm;
    }

    public void setDosageForm(String dosageForm) {
        this.dosageForm = dosageForm;
    }

    public String getRoute() {
        return route;
    }

    public void setRoute(String route) {
        this.route = route;
    }

    public ReconciliationOrderBody getReconciliationOrder() {
        return reconciliationOrder;
    }

    public void setReconciliationOrder(ReconciliationOrderBody reconciliationOrder) {
        this.reconciliationOrder = reconciliationOrder;
    }
}
