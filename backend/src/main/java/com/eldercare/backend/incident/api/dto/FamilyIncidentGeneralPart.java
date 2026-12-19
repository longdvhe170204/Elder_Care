package com.eldercare.backend.incident.api.dto;

import java.time.Instant;

/**
 * Phần chung không chứa chẩn đoán, chỉ số, thuốc hay nội dung điều trị (research S-19a). {@code familyInformedAt} là
 * giờ nhân viên ghi đã báo người nhà (BF-06), để người thân thấy viện đã liên hệ; trống khi chưa ghi.
 */
public record FamilyIncidentGeneralPart(
        String typeName, Instant occurredAt, String level, String processingStatus, Instant familyInformedAt) {

    public FamilyIncidentGeneralPart(String typeName, Instant occurredAt, String level, String processingStatus) {
        this(typeName, occurredAt, level, processingStatus, null);
    }

    public FamilyIncidentGeneralPart withFamilyInformedAt(Instant at) {
        return new FamilyIncidentGeneralPart(typeName, occurredAt, level, processingStatus, at);
    }
}
