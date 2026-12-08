package com.eldercare.backend.medication.internal.prescription.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Prescription detail response (schema DonThuoc in api-006.yaml).
 */
public record PrescriptionResponse(
        Long id,
        Long residentId,
        String prescriptionGroupId,
        Long medicationId,
        BigDecimal dosage,
        String unit,
        String route,
        String prescriptionType,
        FrequencyResponse frequency,
        Integer minIntervalMinutes,
        Integer maxDosesPer24h,
        Instant startedAt,
        LocalDate endedAt,
        Instant suspendedFrom,
        String medicationSource,
        PrescriberResponse prescriber,
        String instructionNote,
        String status,
        String suspensionReason,
        boolean pendingAdmission,
        Long replacesId,
        Long replacedById,
        boolean noMedicationAvailable,
        List<PrescriptionIssueResponse> confirmedIssues,
        List<Long> boundBatchIds,
        List<String> allowedCommands,
        List<String> hiddenFields,
        int version,
        String timeCriticality,
        List<String> requiredMeasurements,
        List<MeasurementCondition> measurementConditions,
        boolean chronicDisease,
        String indication,
        Instant tempResumedAt,
        String tempResumeBasis,
        boolean requiresDoctorAgreement) {

    public record MeasurementCondition(
            String metric, BigDecimal minValue, BigDecimal maxValue, String holdInstruction) {}

    public record FrequencyResponse(
            String type, List<String> timedSlots, Integer everyNHours, Instant firstSlot, List<Integer> daysOfWeek) {

        public String kieu() {
            return type;
        }

        public List<String> cacMoc() {
            return timedSlots;
        }

        public Integer nGio() {
            return everyNHours;
        }

        public Instant mocDau() {
            return firstSlot;
        }

        public List<Integer> ngayTrongTuan() {
            return daysOfWeek;
        }
    }

    public record PrescriberResponse(
            String type, String facilityName, String prescriberName, LocalDate prescribedAt, Long prescriptionFileId) {

        public String loai() {
            return type;
        }

        public String tenCoSo() {
            return facilityName;
        }

        public String nguoiKe() {
            return prescriberName;
        }

        public LocalDate ngayKe() {
            return prescribedAt;
        }

        public Long tepDonId() {
            return prescriptionFileId;
        }
    }

    /** Mã chỉ số cần đo trước khi dùng, lưu JSON mảng chuỗi. */
    public static List<String> parseMeasurements(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper()
                    .readValue(json, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    public static List<MeasurementCondition> parseMeasurementConditions(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper()
                    .readValue(
                            json, new com.fasterxml.jackson.core.type.TypeReference<List<MeasurementCondition>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    public static PrescriptionResponse from(
            Prescription p,
            Long replacedById,
            boolean noMedicationAvailable,
            List<PrescriptionIssue> issues,
            List<Long> boundBatchIds,
            List<String> allowedCommands,
            List<String> hiddenFields) {

        FrequencyResponse freq = null;
        if (p.getFrequencyType() != null) {
            freq = new FrequencyResponse(
                    p.getFrequencyType().name(),
                    p.getTimedSlots() != null && !p.getTimedSlots().isBlank()
                            ? parseMeasurements(p.getTimedSlots())
                            : null,
                    p.getEveryNHours(),
                    p.getFirstSlot(),
                    null);
        }

        PrescriberResponse prescriber = new PrescriberResponse(
                p.getPrescriberType() != null ? p.getPrescriberType().name() : null,
                p.getFacilityName(),
                p.getPrescriberName(),
                p.getPrescribedAt(),
                p.getPrescriptionFileId());

        List<PrescriptionIssueResponse> issueResponses = issues != null
                ? issues.stream()
                        .map(i -> new PrescriptionIssueResponse(
                                i.getIssueCode(),
                                i.getIssueType().name(),
                                i.getActiveIngredient(),
                                i.getDuplicatePrescriptionId(),
                                i.getAllergyItemId(),
                                i.getSeverity(),
                                i.isManualReviewRequired(),
                                i.getLineNumber()))
                        .toList()
                : List.of();

        return new PrescriptionResponse(
                p.getId(),
                p.getResidentId(),
                p.getPrescriptionGroupId(),
                p.getMedicationId(),
                p.getDosage(),
                p.getDosageUnit(),
                p.getRoute(),
                p.getPrescriptionType() != null ? p.getPrescriptionType().name() : null,
                freq,
                p.getMinIntervalMinutes(),
                p.getMaxDosesPer24h(),
                p.getStartedAt(),
                p.getEndedAt(),
                p.getSuspendedFrom(),
                p.getMedicationSource() != null ? p.getMedicationSource().name() : null,
                prescriber,
                p.getInstructionNote(),
                p.getStatus() != null ? p.getStatus().name() : null,
                p.getSuspensionReason() != null ? p.getSuspensionReason().name() : null,
                p.isPendingAdmission(),
                p.getReplacesId(),
                replacedById,
                noMedicationAvailable,
                issueResponses,
                boundBatchIds != null ? boundBatchIds : List.of(),
                allowedCommands != null ? allowedCommands : List.of(),
                hiddenFields != null ? hiddenFields : List.of(),
                p.getVersion(),
                p.getTimeCriticality() != null ? p.getTimeCriticality().name() : "NORMAL",
                parseMeasurements(p.getPreDoseMeasurements()),
                parseMeasurementConditions(p.getMeasurementConditions()),
                p.isChronicDisease(),
                p.getIndication(),
                p.getTempResumedAt(),
                p.getTempResumeBasis(),
                p.isRequiresDoctorAgreement());
    }
}
