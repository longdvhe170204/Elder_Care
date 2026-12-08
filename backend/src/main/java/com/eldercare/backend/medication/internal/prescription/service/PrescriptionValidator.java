package com.eldercare.backend.medication.internal.prescription.service;

import com.eldercare.backend.medication.internal.catalog.service.MedicationAutoResolver;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionCheckResult;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionIssueView;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Pure function to check active ingredient duplication and allergy conflicts for new prescriptions (FR-007, FR-008, BR-M07-06; research D-05).
 * Shared across: new prescription creation, dosage changes (skipping replaced prescription), and reconciliation line checks.
 */
@Component
public class PrescriptionValidator {

    /**
     * Checks active ingredient duplication and allergy conflicts (bằng ID hoạt chất).
     */
    public PrescriptionCheckResult validate(
            Set<Long> newAllergenIds,
            Collection<Prescription> existingPrescriptions,
            Collection<AllergyItemView> activeAllergies,
            Long replacedPrescriptionId) {
        return validate(
                newAllergenIds, Map.of(), Map.of(), existingPrescriptions, activeAllergies, replacedPrescriptionId);
    }

    /**
     * Checks active ingredient duplication and allergy conflicts theo cả ID dị nguyên và tên hoạt chất tự sinh.
     */
    public PrescriptionCheckResult validate(
            Set<Long> newAllergenIds,
            Map<String, String> newIngredientKeys,
            Map<Long, Set<String>> existingIngredientKeysByPrescriptionId,
            Collection<Prescription> existingPrescriptions,
            Collection<AllergyItemView> activeAllergies,
            Long replacedPrescriptionId) {

        List<PrescriptionIssueView> issues = new ArrayList<>();
        List<PrescriptionIssueView> reviewItems = new ArrayList<>();

        if (newAllergenIds == null) {
            newAllergenIds = Set.of();
        }
        Map<String, String> safeNewIngredients = newIngredientKeys == null ? Map.of() : newIngredientKeys;

        // 1. Check duplicate active ingredient against unended prescriptions (excluding replaced prescription)
        if (existingPrescriptions != null) {
            for (Prescription prescription : existingPrescriptions) {
                if (replacedPrescriptionId != null && Objects.equals(prescription.getId(), replacedPrescriptionId)) {
                    continue; // Skip replaced prescription itself (BR-M07-06 scenario 4)
                }

                if (prescription.getStatus() != PrescriptionStatus.ACTIVE
                        && prescription.getStatus() != PrescriptionStatus.SUSPENDED
                        && prescription.getStatus() != PrescriptionStatus.PENDING_EFFECTIVE) {
                    continue;
                }

                Set<Long> intersection = new HashSet<>(prescription.getAllergenIds());
                intersection.retainAll(newAllergenIds);

                for (Long allergenId : intersection) {
                    issues.add(PrescriptionIssueView.duplicateIngredient(prescription.getId(), allergenId, null));
                }

                if (intersection.isEmpty() && existingIngredientKeysByPrescriptionId != null) {
                    Set<String> existingKeys =
                            existingIngredientKeysByPrescriptionId.getOrDefault(prescription.getId(), Set.of());
                    for (Map.Entry<String, String> entry : safeNewIngredients.entrySet()) {
                        if (existingKeys.contains(entry.getKey())) {
                            issues.add(PrescriptionIssueView.duplicateIngredientByName(
                                    prescription.getId(), entry.getKey(), entry.getValue()));
                            break;
                        }
                    }
                }
            }
        }

        // 2. Check allergy conflicts
        if (activeAllergies != null) {
            for (AllergyItemView allergy : activeAllergies) {
                if (allergy.fromCatalog() && allergy.allergenId() != null) {
                    boolean matchedById = newAllergenIds.contains(allergy.allergenId());
                    String allergyKey = MedicationAutoResolver.normalizeIngredientKey(allergy.allergenName());
                    boolean matchedByName = !allergyKey.isEmpty() && safeNewIngredients.containsKey(allergyKey);
                    if (matchedById || matchedByName) {
                        issues.add(PrescriptionIssueView.allergyConflict(
                                allergy.allergyId(), allergy.allergenName(), allergy.severity()));
                    }
                } else {
                    String allergyKey = MedicationAutoResolver.normalizeIngredientKey(allergy.allergenName());
                    if (!allergyKey.isEmpty() && safeNewIngredients.containsKey(allergyKey)) {
                        issues.add(PrescriptionIssueView.allergyConflict(
                                allergy.allergyId(), allergy.allergenName(), allergy.severity()));
                    } else {
                        // Free-text other allergy -> non-blocking review item (FR-008)
                        reviewItems.add(PrescriptionIssueView.otherAllergyReview(
                                allergy.allergyId(), allergy.allergenName(), allergy.severity()));
                    }
                }
            }
        }

        return new PrescriptionCheckResult(issues, reviewItems);
    }
}
