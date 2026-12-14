package com.eldercare.backend.care.internal.checklist.service;

import static com.eldercare.backend.care.internal.catalog.domain.CareCatalogKinds.TASK_TYPES;

import com.eldercare.backend.care.internal.catalog.domain.CareCatalogKinds;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.dailyschedule.service.DailyRoutineTaskSource;
import com.eldercare.backend.care.internal.task.domain.CareTask;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Tên chính của việc trên checklist ca. Việc theo mốc sinh hoạt lấy tên mốc (vd. "Luyện tập xoa bóp buổi sáng"). Q-525:
 * việc loại "Việc khác" (nhóm Khác, không gắn dịch vụ phụ phí) lấy dòng đầu của Nội dung, vì tên loại không cho biết
 * việc gì; người không xem được thông tin sức khỏe thì không lấy Nội dung (Nội dung vốn bị ẩn với họ). Không có tên
 * riêng thì null, client hiện tên loại công việc.
 */
@Component
public class ChecklistTaskTitles {
    static final int MAX_LENGTH = 80;

    private final CareCatalogStore catalogs;
    private final DailyRoutineTaskSource routines;

    public ChecklistTaskTitles(CareCatalogStore catalogs, DailyRoutineTaskSource routines) {
        this.catalogs = catalogs;
        this.routines = routines;
    }

    @FunctionalInterface
    public interface Titles {
        String of(CareTask task, boolean canSeeContent);
    }

    /** Đọc danh mục một lần cho cả checklist. */
    public Titles titles() {
        var routineTitles = routines.titles();
        var otherTypes = catalogs.list(TASK_TYPES).stream()
                .filter(t ->
                        "OTHER".equals(t.attributes().group()) && t.attributes().serviceId() == null)
                .map(CareCatalogKinds::publicId)
                .collect(Collectors.toSet());
        return (task, canSeeContent) -> {
            if (task.residentId() == null) return null;
            long typeId = task.data().publicTaskTypeId();
            if (otherTypes.contains(typeId))
                return canSeeContent ? shorten(task.data().content()) : null;
            return routineTitles.apply(typeId, task.plannedAt());
        };
    }

    private static String shorten(String content) {
        if (content == null || content.isBlank()) return null;
        var line = content.strip().lines().findFirst().orElse("").strip();
        return line.length() <= MAX_LENGTH ? line : line.substring(0, MAX_LENGTH) + "…";
    }
}
