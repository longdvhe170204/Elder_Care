package com.eldercare.backend.medication.web;

import com.eldercare.backend.medication.internal.prescription.domain.ChangeDosageBody;
import com.eldercare.backend.medication.internal.prescription.domain.ConfirmedIssueBody;
import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.DiscontinuePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.ExtendPrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.ExternalBasisBody;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyBody;
import com.eldercare.backend.medication.internal.prescription.domain.OrderPrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberBody;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationItemBody;
import com.eldercare.backend.medication.web.request.ExternalBasisRequest;
import com.eldercare.backend.medication.web.request.NewPrescriptionRequest;
import com.eldercare.backend.medication.web.request.PrescriptionChangeRequests.ChangeDosageRequest;
import com.eldercare.backend.medication.web.request.PrescriptionChangeRequests.DiscontinueRequest;
import com.eldercare.backend.medication.web.request.PrescriptionChangeRequests.ExtendRequest;
import com.eldercare.backend.medication.web.request.PrescriptionCommandRequest;
import com.eldercare.backend.medication.web.request.ReconciliationRequests.ReconciliationItemRequest;

/** Chuyển thân request theo api-006 sang lệnh của service m07 (tách lớp web và service, R-02 của 000). */
final class M07RequestMapper {

    private M07RequestMapper() {}

    static CreatePrescriptionBody prescription(NewPrescriptionRequest r) {
        CreatePrescriptionBody b = new CreatePrescriptionBody();
        b.setMedicationId(r.medicationId());
        b.setCustomMedicationName(r.customMedicationName());
        b.setCustomConcentration(r.customConcentration());
        b.setCustomDosageForm(r.customDosageForm());
        b.setCustomUsageUnit(r.customUsageUnit());
        b.setCustomActiveIngredient(r.customActiveIngredient());
        b.setDosage(r.dosage());
        b.setRoute(r.route());
        b.setPrescriptionType(r.prescriptionType().name());
        if (r.frequency() != null) {
            FrequencyBody f = new FrequencyBody();
            f.setType(r.frequency().type().name());
            f.setTimedSlots(r.frequency().timedSlots());
            f.setEveryNHours(r.frequency().everyNHours());
            f.setFirstSlot(r.frequency().firstSlot());
            f.setDaysOfWeek(r.frequency().daysOfWeek());
            b.setFrequency(f);
        }
        b.setMinIntervalMinutes(r.minIntervalMinutes());
        b.setMaxDosesPer24h(r.maxDosesPer24h());
        b.setStartedAt(r.startedAt());
        b.setEndedAt(r.endedAt());
        b.setMedicationSource(r.medicationSource().name());
        PrescriberBody p = new PrescriberBody();
        p.setType(r.prescriber().type().name());
        p.setFacilityName(r.prescriber().facilityName());
        p.setPrescriberName(r.prescriber().prescriberName());
        p.setPrescribedAt(r.prescriber().prescribedAt());
        p.setPrescriptionFileId(r.prescriber().prescriptionFileId());
        b.setPrescriber(p);
        b.setInstructionNote(r.instructionNote());
        b.setTimeCriticality(
                r.timeCriticality() == null ? null : r.timeCriticality().name());
        b.setRequiredMeasurements(r.requiredMeasurements());
        if (r.measurementConditions() != null && !r.measurementConditions().isEmpty()) {
            try {
                b.setMeasurementConditions(new com.fasterxml.jackson.databind.ObjectMapper()
                        .writeValueAsString(r.measurementConditions()));
            } catch (Exception ignored) {
            }
        }
        b.setChronicDisease(Boolean.TRUE.equals(r.chronicDisease()));
        b.setRequiresDoctorAgreement(r.requiresDoctorAgreement());
        b.setIndication(r.indication());
        if (r.issueConfirmations() != null) {
            b.setConfirmedIssues(r.issueConfirmations().stream()
                    .map(c -> new ConfirmedIssueBody(c.issueCode(), c.reason()))
                    .toList());
        }
        return b;
    }

    static ExternalBasisBody basis(ExternalBasisRequest r) {
        if (r == null) {
            return null;
        }
        ExternalBasisBody b = new ExternalBasisBody();
        b.setFacilityName(r.facilityName());
        b.setPrescriberName(r.prescriberName());
        b.setPrescribedDate(r.prescribedDate());
        b.setBasisType(r.basisType().name());
        b.setCallerName(r.callerName());
        b.setReceiverName(r.receiverName());
        b.setCalledAt(r.calledAt());
        b.setDocumentFileId(r.documentFileId());
        return b;
    }

    static OrderPrescriptionBody order(PrescriptionCommandRequest r) {
        OrderPrescriptionBody b = new OrderPrescriptionBody();
        b.setReason(r.reason());
        b.setExternalBasis(basis(r.externalBasis()));
        return b;
    }

    static DiscontinuePrescriptionBody discontinue(DiscontinueRequest r) {
        DiscontinuePrescriptionBody b = new DiscontinuePrescriptionBody();
        b.setReason(r.reason());
        b.setDiscontinueAt(r.discontinueAt());
        b.setExternalBasis(basis(r.externalBasis()));
        return b;
    }

    static ExtendPrescriptionBody extend(ExtendRequest r) {
        ExtendPrescriptionBody b = new ExtendPrescriptionBody();
        b.setReason(r.reason());
        b.setNewEndedAt(r.newEndedAt());
        b.setExternalBasis(basis(r.externalBasis()));
        return b;
    }

    static ChangeDosageBody changeDosage(ChangeDosageRequest r) {
        ChangeDosageBody b = new ChangeDosageBody();
        b.setNewPrescription(prescription(r.newPrescription()));
        b.setEffectiveFrom(r.effectiveFrom());
        b.setReason(r.reason());
        b.setExternalBasis(basis(r.externalBasis()));
        return b;
    }

    static ReconciliationItemBody reconciliationItem(ReconciliationItemRequest r) {
        ReconciliationItemBody b = new ReconciliationItemBody();
        b.setId(r.id());
        b.setSource(r.source().name());
        b.setPrescriptionId(r.prescriptionId());
        b.setAdmissionMedicationItemId(r.admissionMedicationItemId());
        b.setMedicationDescription(r.medicationDescription());
        b.setDecision(r.decision() == null ? null : r.decision().name());
        b.setNurseFinding(r.nurseFinding() == null ? null : r.nurseFinding().name());
        b.setComparisonSummary(r.comparisonSummary());
        b.setLastHospitalDoseAt(r.lastHospitalDoseAt());
        b.setReason(r.reason());
        b.setNewPrescription(r.newPrescription() == null ? null : prescription(r.newPrescription()));
        b.setBatchId(r.batchId());
        b.setReceivedQuantity(r.receivedQuantity());
        b.setReceivedUnit(r.receivedUnit());
        b.setExpiryDate(r.expiryDate());
        if (r.intakeChecks() != null) {
            b.setLabelOk(r.intakeChecks().labelOk());
            b.setExpiryOk(r.intakeChecks().expiryOk());
            b.setPackagingOk(r.intakeChecks().packagingOk());
            b.setNameOk(r.intakeChecks().nameOk());
        }
        return b;
    }
}
