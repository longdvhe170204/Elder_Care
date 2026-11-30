package com.eldercare.backend.roombedallocation.web.response;

import com.eldercare.backend.roombedallocation.api.spi.CareLevelCode;
import com.eldercare.backend.roombedallocation.internal.structure.domain.Floor;
import com.fasterxml.jackson.annotation.JsonInclude;

/** T017: phản hồi chỉ gồm trường hợp đồng, không serialize trực tiếp entity JPA. careLevel thiếu: tầng chưa gắn mức. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FloorResponse(
        long id, long areaId, String code, String name, String buildingName, CareLevelCode careLevel, String status) {
    public static FloorResponse of(Floor e) {
        return new FloorResponse(
                e.getId(),
                e.areaId(),
                e.code(),
                e.getName(),
                e.buildingName(),
                e.careLevel(),
                e.getStatus().name());
    }
}
