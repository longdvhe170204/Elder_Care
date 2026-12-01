package com.eldercare.backend.roombedallocation.web.request;

import com.eldercare.backend.roombedallocation.api.spi.CareLevelCode;
import com.eldercare.backend.roombedallocation.internal.structure.domain.StructureChange;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** T017: thân lệnh theo hợp đồng Phase 3 đã duyệt. */
public record FloorWrite(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotNull
        Long areaId,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank @Size(max = 20)
        String code,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank @Size(max = 100)
        String name,

        @Size(max = 100) String buildingName,

        // Q-480: mỗi tầng đúng một mức chăm sóc; phòng, giường của tầng theo mức này
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotNull
        CareLevelCode careLevel) {
    public StructureChange change() {
        return StructureChange.floor(areaId, code, name, buildingName, careLevel);
    }
}
