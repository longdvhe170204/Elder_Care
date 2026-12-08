package com.eldercare.backend.care.internal.dailyschedule.domain;

import com.eldercare.backend.resident.api.dto.CareLevel;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

/**
 * Mốc sinh hoạt cố định (005 FR-056, Q-440): mỗi lần lập, sửa, ngừng thêm một phiên bản áp dụng từ ngày hôm sau; ngày D đọc
 * phiên bản mới nhất có {@code from} ≤ D. Sửa nhiều lần trong một ngày chỉ giữ lần cuối.
 */
public record DailyRoutineAttributes(List<Version> versions) {
    public DailyRoutineAttributes {
        versions = versions == null ? List.of() : List.copyOf(versions);
    }

    /**
     * Q-475: {@code taskTypeId} (không bắt buộc) thì mốc thành mục mặc định của kế hoạch chăm sóc đầu tiên. Q-506:
     * {@code careLevels} là các mức chăm sóc được việc mặc định này; rỗng (hoặc đủ ba mức) là mọi mức.
     */
    public record Version(
            LocalDate from, String name, LocalTime time, boolean active, Long taskTypeId, List<CareLevel> careLevels) {
        public Version {
            careLevels = normalized(careLevels);
        }

        public Version(LocalDate from, String name, LocalTime time, boolean active, Long taskTypeId) {
            this(from, name, time, active, taskTypeId, null);
        }

        public Version(LocalDate from, String name, LocalTime time, boolean active) {
            this(from, name, time, active, null, null);
        }

        /**
         * Q-506: người cao tuổi ở mức {@code level} có được việc mặc định của mốc không. Chưa có mức thì chỉ được mốc áp
         * dụng cho mọi mức.
         */
        public boolean appliesTo(Optional<CareLevel> level) {
            if (careLevels.isEmpty()) return true;
            return level.map(careLevels::contains).orElse(false);
        }

        /**
         * Rỗng, trùng, đủ ba mức hay có mức Cơ bản đều quy về rỗng (mọi mức); còn lại sắp theo thứ tự mức. Chủ dự án
         * 2026-12-08: lịch của mức Thường xuyên, Đặc biệt là lịch Cơ bản cộng mốc riêng của mức đó, nên mốc của mức Cơ bản
         * là mốc của mọi mức.
         */
        static List<CareLevel> normalized(List<CareLevel> levels) {
            if (levels == null || levels.isEmpty()) return List.of();
            var set = EnumSet.noneOf(CareLevel.class);
            for (var level : levels) if (level != null) set.add(level);
            return set.isEmpty() || set.contains(CareLevel.BASIC) || set.size() == CareLevel.values().length
                    ? List.of()
                    : List.copyOf(set);
        }
    }

    public Optional<Version> on(LocalDate date) {
        return versions.stream().filter(v -> !v.from().isAfter(date)).max(Comparator.comparing(Version::from));
    }

    /** Phiên bản mới thay phiên bản cùng ngày áp dụng (nếu có). */
    public DailyRoutineAttributes with(Version next) {
        var result = new ArrayList<Version>();
        for (var v : versions) if (!v.from().equals(next.from())) result.add(v);
        result.add(next);
        result.sort(Comparator.comparing(Version::from));
        return new DailyRoutineAttributes(result);
    }

    /** Phiên bản mới nhất, kể cả phiên bản chưa tới ngày áp dụng. */
    public Optional<Version> latest() {
        return versions.stream().max(Comparator.comparing(Version::from));
    }
}
