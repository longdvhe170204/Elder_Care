package com.eldercare.backend.medication.internal.catalog.service;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.domain.MedicationStatus;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.resident.api.AllergenApi;
import com.eldercare.backend.resident.api.dto.AllergenView;
import java.text.Normalizer;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tự động tìm hoặc tạo mới thuốc khi tiếp nhận lô gia đình gửi hoặc kê/đối chiếu đơn (không yêu cầu tạo sẵn danh mục
 * cố định), đồng thời chuẩn hóa và trích xuất hoạt chất để kiểm tra trùng hoạt chất và dị ứng (BR-M07-06).
 */
@Service
public class MedicationAutoResolver {

    private final MedicationRepository medicationRepository;
    private final AllergenApi allergenApi;

    @Autowired
    public MedicationAutoResolver(
            MedicationRepository medicationRepository, @Autowired(required = false) AllergenApi allergenApi) {
        this.medicationRepository = medicationRepository;
        this.allergenApi = allergenApi;
    }

    /** Tìm thuốc khớp tên + hàm lượng đang hoạt động, hoặc tự sinh bản ghi mới nếu chưa có. */
    @Transactional
    public Medication resolveOrCreate(
            Long medicationId,
            String customName,
            String concentration,
            String dosageForm,
            String defaultRoute,
            String usageUnit,
            String activeIngredientText,
            Collection<Long> requestedAllergenIds) {
        if (medicationId != null) {
            Optional<Medication> byId = medicationRepository.findById(medicationId);
            if (byId.isPresent()) {
                return enrichActiveIngredientIfMissing(byId.get(), activeIngredientText);
            }
        }

        if (customName == null || customName.isBlank()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "MEDICATION_REQUIRED", "Vui lòng chọn thuốc hoặc nhập tên thuốc");
        }

        String cleanName = collapseSpaces(customName);
        String cleanConc = concentration == null ? "" : collapseSpaces(concentration);
        String cleanUnit = (usageUnit == null || usageUnit.isBlank()) ? "viên" : collapseSpaces(usageUnit);
        String cleanForm = (dosageForm == null || dosageForm.isBlank()) ? cleanUnit : collapseSpaces(dosageForm);
        String cleanRoute = (defaultRoute == null || defaultRoute.isBlank()) ? "Uống" : collapseSpaces(defaultRoute);
        String cleanIngredient = (activeIngredientText == null || activeIngredientText.isBlank())
                ? null
                : collapseSpaces(activeIngredientText);

        Optional<Medication> existing = findMatching(cleanName, cleanConc);
        if (existing.isPresent()) {
            return enrichActiveIngredientIfMissing(existing.get(), cleanIngredient);
        }

        Set<Long> matchedAllergenIds = matchAllergenIds(cleanIngredient, cleanName, requestedAllergenIds);
        Medication created = new Medication(
                cleanName, cleanConc, cleanForm, cleanRoute, cleanUnit, 30, 30, false, matchedAllergenIds);
        // Thuốc tự sinh không mặc định là thuốc không kê đơn (BR-M07-33): Bác sĩ hoặc Quản lý viện đánh dấu ở danh mục
        created.setAllowInternalPrescribe(false);
        created.setActiveIngredientText(cleanIngredient);

        try {
            return medicationRepository.save(created);
        } catch (BusinessException ex) {
            if (ex.status() == HttpStatus.CONFLICT) {
                return findMatching(cleanName, cleanConc).orElseThrow(() -> ex);
            }
            throw ex;
        }
    }

    /** Trích xuất bản đồ khóa hoạt chất chuẩn hóa -> tên hiển thị phục vụ kiểm tra trùng hoạt chất/dị ứng. */
    @Transactional(readOnly = true)
    public Map<String, String> ingredientDisplayMap(Medication med, Set<Long> prescriptionAllergenIds) {
        Map<String, String> result = new LinkedHashMap<>();
        Set<Long> combinedIds = new HashSet<>();
        if (prescriptionAllergenIds != null) {
            combinedIds.addAll(prescriptionAllergenIds);
        }
        if (med != null && med.getAllergenIds() != null) {
            combinedIds.addAll(med.getAllergenIds());
        }
        if (allergenApi != null && !combinedIds.isEmpty()) {
            for (Long id : combinedIds) {
                allergenApi.allergen(id).ifPresent(a -> putNormalized(result, a.name()));
            }
        }
        if (med != null
                && med.getActiveIngredientText() != null
                && !med.getActiveIngredientText().isBlank()) {
            for (String token : splitIngredients(med.getActiveIngredientText())) {
                putNormalized(result, token);
            }
        }
        if (result.isEmpty()
                && med != null
                && med.getName() != null
                && !med.getName().isBlank()) {
            putNormalized(result, med.getName());
        }
        return result;
    }

    public static String normalizeIngredientKey(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D');
        return decomposed.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    private Medication enrichActiveIngredientIfMissing(Medication existing, String ingredientText) {
        if (ingredientText == null || ingredientText.isBlank()) {
            return existing;
        }
        boolean hasText = existing.getActiveIngredientText() != null
                && !existing.getActiveIngredientText().isBlank();
        if (hasText) {
            return existing;
        }
        Set<Long> updatedAllergens = matchAllergenIds(ingredientText, existing.getName(), existing.getAllergenIds());
        existing.update(
                existing.getName(),
                existing.getConcentration(),
                existing.getDosageForm(),
                existing.getDefaultRoute(),
                existing.getUsageUnit(),
                existing.getBeforeWindowMinutes(),
                existing.getAfterWindowMinutes(),
                existing.isSpecialControl(),
                updatedAllergens);
        existing.setActiveIngredientText(collapseSpaces(ingredientText));
        return medicationRepository.save(existing);
    }

    private Optional<Medication> findMatching(String cleanName, String cleanConc) {
        String nameKey = normalizeIngredientKey(cleanName);
        String concKey = normalizeConcentration(cleanConc);
        return medicationRepository.search(null, MedicationStatus.ACTIVE).stream()
                .filter(m -> normalizeIngredientKey(m.getName()).equals(nameKey))
                // Hàm lượng phải trùng hẳn (kể cả cùng trống): không tự khớp thuốc khác hàm lượng
                .filter(m -> normalizeConcentration(m.getConcentration()).equals(concKey))
                .findFirst();
    }

    private Set<Long> matchAllergenIds(String ingredientText, String fallbackDrugName, Collection<Long> requestedIds) {
        Set<Long> matched = new HashSet<>();
        if (requestedIds != null) {
            matched.addAll(requestedIds);
        }
        if (allergenApi == null) {
            return matched;
        }
        List<AllergenView> activeAllergens = allergenApi.activeAllergens(null);
        List<String> tokens = splitIngredients(ingredientText);
        if (tokens.isEmpty() && fallbackDrugName != null && !fallbackDrugName.isBlank()) {
            tokens = List.of(fallbackDrugName);
        }
        for (String token : tokens) {
            String key = normalizeIngredientKey(token);
            for (AllergenView allergen : activeAllergens) {
                if (normalizeIngredientKey(allergen.name()).equals(key)) {
                    matched.add(allergen.id());
                }
            }
        }
        return matched;
    }

    /** Trả bảng ánh xạ mã hoạt chất sang tên hiển thị từ danh mục hoạt chất. */
    public Map<Long, String> allergenNamesById() {
        if (allergenApi == null) {
            return Map.of();
        }
        Map<Long, String> names = new java.util.HashMap<>();
        for (AllergenView allergen : allergenApi.activeAllergens(null)) {
            if (allergen.name() != null && !allergen.name().isBlank()) {
                names.put(allergen.id(), allergen.name());
            }
        }
        return names;
    }

    private static List<String> splitIngredients(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(raw.split("[,;+/]"))
                .map(MedicationAutoResolver::collapseSpaces)
                .filter(s -> !s.isBlank())
                .toList();
    }

    private static void putNormalized(Map<String, String> target, String displayName) {
        String clean = collapseSpaces(displayName);
        String key = normalizeIngredientKey(clean);
        if (!key.isEmpty()) {
            target.putIfAbsent(key, clean);
        }
    }

    private static String normalizeConcentration(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    private static String collapseSpaces(String raw) {
        return raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
    }
}
