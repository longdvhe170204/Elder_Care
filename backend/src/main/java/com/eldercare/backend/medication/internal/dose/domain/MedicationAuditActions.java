package com.eldercare.backend.medication.internal.dose.domain;

import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;

/** Hành động nhật ký của liều thuốc (BR-M07-26, Q-490): Nhận thuốc, Trả lại thuốc. */
public final class MedicationAuditActions {

    public static final String DOSE_ENTITY = "M07.MEDICATION_DOSE";

    public static final AuditAction DOSE_RECEIVED = new AuditAction("DOSE_RECEIVED", false);
    public static final AuditAction DOSE_RECEIPT_RETURNED = new AuditAction("DOSE_RECEIPT_RETURNED", true);

    private MedicationAuditActions() {}
}
