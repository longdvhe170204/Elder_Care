package com.eldercare.backend.care.internal.catalog.domain;

import com.eldercare.backend.common.Role;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Set;

/** Dữ liệu riêng của loại công việc; null ở khung nghĩa là đọc CFG khi lập mục. */
public record TaskTypeAttributes(
        @NotNull
        @Pattern(
                regexp =
                        "PERSONAL_HYGIENE|BATHING|DRESSING|EATING_ASSISTANCE|DRINKING_ASSISTANCE|TOILETING_ASSISTANCE|MOVEMENT|REHABILITATION|VITAL_SIGN_MEASUREMENT|ACTIVITY|SLEEP|MOOD|BEHAVIOR|DIAPER_ITEM_CHANGE|SHIFT_START_CHECK|SUPERVISION|MEDICATION|OTHER")
        String group,

        boolean professional,

        @NotNull @Pattern(regexp = "EATING|ML|MEASURED_VALUE|MOVEMENT|SLEEP|MOOD|BEHAVIOR|ITEM_QUANTITY|PERFORMED|NONE")
        String resultType,

        @NotNull Role defaultRole,

        @NotNull @Pattern(regexp = "NORMAL|IMPORTANT|MANDATORY")
        String defaultImportance,

        @Min(-32768) @Max(32767) Integer windowBeforeMinutes,
        @Min(-32768) @Max(32767) Integer windowAfterMinutes,
        boolean billable,
        Long serviceId,
        Integer upperLimit,
        @Size(max = 100) String vitalSignType,
        Set<@NotNull @Size(max = 100) String> certificates,
        // Q-478: thời lượng dự kiến (phút) của một lần làm, để Trưởng tầng so tải nhân viên ở màn Phân công chăm sóc
        @Min(1) @Max(600) Integer estimatedMinutes,
        // Q-508: việc của phụ phí chăm sóc ({@code serviceId} loại CARE_SUPPLEMENT, không tính phí theo lần): giờ làm
        // mỗi
        // ngày (HH:mm) cho người cao tuổi có dịch vụ trong hợp đồng; trống là không phải việc của phụ phí
        List<@Pattern(regexp = "([01][0-9]|2[0-3]):[0-5][0-9]") String> serviceTimes,
        LegacyCatalogId legacy) {
    public TaskTypeAttributes {
        certificates = certificates == null ? Set.of() : Set.copyOf(certificates);
        serviceTimes = serviceTimes == null
                ? List.of()
                : serviceTimes.stream()
                        .filter(java.util.Objects::nonNull)
                        .distinct()
                        .sorted()
                        .toList();
    }
}
