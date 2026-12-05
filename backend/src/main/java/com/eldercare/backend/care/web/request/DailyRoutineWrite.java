package com.eldercare.backend.care.web.request;

import com.eldercare.backend.resident.api.dto.CareLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 005 FR-056: tên mục và giờ HH:mm của mốc sinh hoạt cố định. */
public record DailyRoutineWrite(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 200)
        String name,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, pattern = "^[0-9]{2}:[0-9]{2}$")
        String time,

        /** Q-475: loại công việc (không bắt buộc); có thì mốc thành mục mặc định của kế hoạch đầu tiên. */
        Long taskTypeId,

        /** Q-499: mức chăm sóc được việc mặc định của mốc (chỉ với mốc có loại công việc); rỗng là mọi mức. */
        List<CareLevel> careLevels) {}
