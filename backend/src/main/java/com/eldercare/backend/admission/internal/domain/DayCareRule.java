package com.eldercare.backend.admission.internal.domain;

import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;

public final class DayCareRule {

    public static final String CODE = "DAY_CARE_BASIC_ONLY";
    public static final String MESSAGE = "Bán trú chỉ áp dụng mức chăm sóc cơ bản.";

    private DayCareRule() {}

    public static boolean incompatible(ResidenceType type, CareLevel level) {
        return type == ResidenceType.DAY_CARE && level != CareLevel.BASIC;
    }

    public static void validate(ResidenceType type, CareLevel level) {
        if (incompatible(type, level)) {
            throw new InvalidValueException(MESSAGE);
        }
    }
}
