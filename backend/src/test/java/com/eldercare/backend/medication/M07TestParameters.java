package com.eldercare.backend.medication;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.administration.parameter.api.dto.ParameterKind;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import java.time.Instant;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;

/** Tham số của 006 cho test đơn vị không nạp context: giá trị mặc định như V000_04 (Phụ lục 25). */
final class M07TestParameters implements ParameterApi {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final Map<ParameterCode, String> DEFAULTS = Map.of(
            ParameterCode.CFG_M07_01, "{\"value\":30,\"unit\":\"MINUTES\"}",
            ParameterCode.CFG_M07_02, "{\"value\":30,\"unit\":\"MINUTES\"}",
            ParameterCode.CFG_M07_04, "{\"value\":3,\"unit\":\"DAYS\"}",
            ParameterCode.CFG_M07_05, "{\"value\":4,\"unit\":\"HOURS\"}",
            ParameterCode.CFG_M07_08, "{\"value\":15,\"unit\":\"MINUTES\"}",
            ParameterCode.CFG_M07_09, "{\"value\":15,\"unit\":\"MINUTES\"}",
            ParameterCode.CFG_M07_10, "{\"value\":8,\"unit\":\"HOURS\"}",
            ParameterCode.CFG_M07_11, "{\"value\":60,\"unit\":\"MINUTES\"}",
            ParameterCode.CFG_M07_12, "{\"value\":30,\"unit\":\"MINUTES\"}",
            ParameterCode.CFG_M07_13, "{\"value\":3,\"unit\":\"DAYS\"}");

    static ParameterApi defaults() {
        return new M07TestParameters();
    }

    @Override
    public ParameterValue read(ParameterCode code) {
        String raw = DEFAULTS.get(code);
        if (raw == null) {
            throw new IllegalArgumentException("Chưa có giá trị test cho " + code);
        }
        return new ParameterValue(code, ParameterKind.DURATION, MAPPER.readTree(raw));
    }

    @Override
    public ParameterValue readAt(ParameterCode code, Instant at) {
        return read(code);
    }
}
