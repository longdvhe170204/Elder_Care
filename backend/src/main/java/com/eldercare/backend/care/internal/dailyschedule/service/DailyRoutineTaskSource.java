package com.eldercare.backend.care.internal.dailyschedule.service;

import static com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineKinds.DAILY_ROUTINES;

import com.eldercare.backend.care.api.dto.CarePlanItemView;
import com.eldercare.backend.care.api.spi.TaskSourcePort;
import com.eldercare.backend.care.internal.careplan.domain.CarePlanItemSequence;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineAttributes.Version;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.CareLevelApi;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.CareLevelAtDate;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Q-475 (chủ dự án 2026-12-01): mốc sinh hoạt có loại công việc (Tắm, xoa bóp…) là việc mặc định của mọi người cao tuổi;
 * căn cứ {@code DAILY_ROUTINE} là mã mốc, giờ là giờ mốc trong ngày theo phiên bản của ngày đó. Chỉ trả căn cứ, công việc
 * do Trưởng tầng lập (Q-306). Q-506: mốc chỉ là việc mặc định của người cao tuổi có mức chăm sóc (vào ngày đó) nằm trong
 * mức áp dụng của mốc.
 */
@Component
public class DailyRoutineTaskSource implements TaskSourcePort {
    private final CareCatalogStore catalogs;
    private final CareLevelApi careLevels;

    public DailyRoutineTaskSource(CareCatalogStore catalogs, CareLevelApi careLevels) {
        this.catalogs = catalogs;
        this.careLevels = careLevels;
    }

    @Override
    public Set<SourceType> managedTypes() {
        return EnumSet.of(SourceType.DAILY_ROUTINE);
    }

    @Override
    public SourceValidation validate(SourceType type, long sourceId, long residentId, Instant plannedAt) {
        if (type != SourceType.DAILY_ROUTINE) return new SourceValidation(false, false, false, false);
        var date = LocalDate.ofInstant(plannedAt, BusinessTime.ZONE);
        return version(sourceId, date)
                .map(v -> new SourceValidation(
                        true, v.appliesTo(level(residentId, date)), at(date, v).equals(plannedAt), false))
                .orElse(new SourceValidation(false, true, false, false));
    }

    @Override
    public List<SourceView> sources(long residentId, Instant from, Instant to) {
        var out = new ArrayList<SourceView>();
        var routines = catalogs.list(DAILY_ROUTINES);
        var last = LocalDate.ofInstant(to, BusinessTime.ZONE);
        for (var date = LocalDate.ofInstant(from, BusinessTime.ZONE); !date.isAfter(last); date = date.plusDays(1)) {
            var day = date;
            var level = level(residentId, day);
            for (var routine : routines)
                routine.attributes()
                        .on(day)
                        .filter(DailyRoutineTaskSource::isTask)
                        .filter(v -> v.appliesTo(level))
                        .ifPresent(v -> {
                            var at = at(day, v);
                            if (!at.isBefore(from) && at.isBefore(to))
                                out.add(new SourceView(SourceType.DAILY_ROUTINE, routine.id(), at, v.name()));
                        });
        }
        return out;
    }

    /**
     * Q-571: mốc có thành việc của người cao tuổi có các mục kế hoạch {@code items} không. Chưa có kế hoạch thì mọi mốc;
     * đã có thì chỉ mốc riêng của mức chăm sóc (mốc mọi mức theo kế hoạch, Bác sĩ đã giữ hoặc bỏ), trừ khi kế hoạch đã có
     * mục cùng loại công việc vào đúng giờ đó.
     */
    public boolean applies(long routineId, Instant at, List<CarePlanItemView> items) {
        if (items.isEmpty()) return true;
        return version(routineId, LocalDate.ofInstant(at, BusinessTime.ZONE))
                .filter(v -> !v.careLevels().isEmpty())
                .filter(v -> items.stream().noneMatch(item -> sameTask(item, v.taskTypeId(), at)))
                .isPresent();
    }

    private static boolean sameTask(CarePlanItemView item, long taskTypeId, Instant at) {
        if (item.taskTypeId() != taskTypeId) return false;
        var day = LocalDate.ofInstant(at, BusinessTime.ZONE);
        return CarePlanItemSequence.withinShift(
                        item,
                        day.atStartOfDay(BusinessTime.ZONE).toInstant(),
                        day.plusDays(1).atStartOfDay(BusinessTime.ZONE).toInstant())
                .contains(at);
    }

    /** Q-571: việc riêng của mức chăm sóc, hiện trong kế hoạch của người cao tuổi. */
    public record LevelTask(LocalTime time, String name, long taskTypeId, LocalDate effectiveFrom) {}

    /** Q-571: các việc riêng của mức vào ngày {@code day}, theo giờ, bỏ việc kế hoạch đã có. */
    public List<LevelTask> levelTasks(long residentId, LocalDate day, List<CarePlanItemView> items) {
        var level = level(residentId, day);
        return catalogs.list(DAILY_ROUTINES).stream()
                .flatMap(r -> r.attributes().on(day).stream())
                .filter(DailyRoutineTaskSource::isTask)
                .filter(v -> !v.careLevels().isEmpty() && v.appliesTo(level))
                .filter(v -> items.stream().noneMatch(item -> sameTask(item, v.taskTypeId(), at(day, v))))
                .map(v -> new LevelTask(v.time(), v.name(), v.taskTypeId(), v.from()))
                .sorted(Comparator.comparing(LevelTask::time).thenComparing(LevelTask::name))
                .toList();
    }

    /**
     * Tên mốc để hiện ở checklist: mốc đang dùng có cùng loại công việc và cùng giờ vào ngày của việc. Gồm việc theo mốc
     * và mục kế hoạch được điền sẵn từ mốc (Q-475). Đọc danh mục một lần cho cả checklist.
     */
    public java.util.function.BiFunction<Long, Instant, String> titles() {
        var routines = catalogs.list(DAILY_ROUTINES);
        return (taskTypeId, at) -> {
            if (taskTypeId == null || at == null) return null;
            var date = LocalDate.ofInstant(at, BusinessTime.ZONE);
            for (var routine : routines) {
                var match = routine.attributes()
                        .on(date)
                        .filter(DailyRoutineTaskSource::isTask)
                        .filter(v ->
                                taskTypeId.equals(v.taskTypeId()) && at(date, v).equals(at));
                if (match.isPresent()) return match.get().name();
            }
            return null;
        };
    }

    /** Loại công việc của mốc vào ngày của {@code at}; mốc ngừng hoặc không gắn loại thì trống. */
    public Optional<Long> taskType(long routineId, Instant at) {
        return version(routineId, LocalDate.ofInstant(at, BusinessTime.ZONE)).map(Version::taskTypeId);
    }

    /** Q-506: mức chăm sóc của người cao tuổi vào ngày đó (chưa có thì trống). */
    public Optional<CareLevel> level(long residentId, LocalDate date) {
        return careLevels.atDate(residentId, date).map(CareLevelAtDate::careLevel);
    }

    private Optional<Version> version(long routineId, LocalDate date) {
        return catalogs.list(DAILY_ROUTINES).stream()
                .filter(r -> r.id() == routineId)
                .findFirst()
                .flatMap(r -> r.attributes().on(date))
                .filter(DailyRoutineTaskSource::isTask);
    }

    private static boolean isTask(Version version) {
        return version.active() && version.taskTypeId() != null;
    }

    private static Instant at(LocalDate date, Version version) {
        return date.atTime(version.time()).atZone(BusinessTime.ZONE).toInstant();
    }
}
