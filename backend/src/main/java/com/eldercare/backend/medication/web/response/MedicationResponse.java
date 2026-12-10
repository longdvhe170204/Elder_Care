package com.eldercare.backend.medication.web.response;

import com.eldercare.backend.medication.internal.catalog.service.MedicationService.MedicationDetailView;
import java.util.List;

/**
 * Medication detail response per OpenAPI contract api-006.yaml (schema Thuoc).
 */
public record MedicationResponse(
        Long id,
        String name,
        String concentration,
        String dosageForm,
        String defaultRoute,
        String usageUnit,
        List<Long> allergenIds,
        Integer beforeWindowMinutes,
        Integer afterWindowMinutes,
        boolean specialControl,
        boolean allowInternalPrescribe,
        String activeIngredientText,
        boolean active,
        boolean missingPricingItem,
        int version) {

    public static MedicationResponse from(MedicationDetailView view) {
        return new MedicationResponse(
                view.id(),
                view.name(),
                view.concentration(),
                view.dosageForm(),
                view.defaultRoute(),
                view.usageUnit(),
                view.allergenIds(),
                view.beforeWindowMinutes(),
                view.afterWindowMinutes(),
                view.specialControl(),
                view.allowInternalPrescribe(),
                view.activeIngredientText(),
                view.active(),
                view.missingPricingItem(),
                view.version());
    }
}
