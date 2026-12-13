package com.eldercare.backend.care;

import static com.eldercare.backend.care.internal.catalog.domain.CareCatalogKinds.TASK_TYPES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.shared.api.dto.CatalogItem;
import com.eldercare.backend.care.internal.catalog.domain.TaskTypeAttributes;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.checklist.service.ChecklistTaskTitles;
import com.eldercare.backend.care.internal.dailyschedule.service.DailyRoutineTaskSource;
import com.eldercare.backend.care.internal.task.domain.CareTask;
import com.eldercare.backend.care.internal.task.domain.CareTaskData;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.CatalogStatus;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Q-522: việc loại "Việc khác" lấy Nội dung làm tên dòng checklist; loại khác giữ tên mốc sinh hoạt hoặc tên loại. */
class Q522_ChecklistOtherTaskTitleTest {
    private static final Instant AT = Instant.parse("2026-12-14T00:00:00Z");
    private static final long OTHER = 9901L;
    private static final long SUPPLEMENT = 9902L;
    private static final long BATH = 9402L;

    private static CatalogItem<TaskTypeAttributes> type(long id, String group, Long serviceId) {
        var attributes = new TaskTypeAttributes(
                group,
                false,
                "PERFORMED",
                Role.CAREGIVER,
                "NORMAL",
                null,
                null,
                false,
                serviceId,
                null,
                null,
                Set.of(),
                null,
                null,
                null);
        return new CatalogItem<>(id, "C" + id, "Tên", null, 1, CatalogStatus.ACTIVE, attributes, null, null, 1);
    }

    private static CareTask task(long typeId, String content) {
        return new CareTask(
                1L,
                5L,
                null,
                null,
                typeId,
                null,
                null,
                null,
                null,
                1L,
                7L,
                AT,
                AT,
                AT,
                null,
                null,
                null,
                null,
                new CareTaskData(typeId, "Tên loại", content, "PERFORMED", false, null, Set.of(), null, null, null),
                1L,
                AT,
                0,
                false,
                null);
    }

    private ChecklistTaskTitles.Titles titles() {
        var catalogs = mock(CareCatalogStore.class);
        when(catalogs.list(TASK_TYPES))
                .thenReturn(List.of(
                        type(OTHER, "OTHER", null), type(SUPPLEMENT, "OTHER", 9331L), type(BATH, "BATHING", null)));
        var routines = mock(DailyRoutineTaskSource.class);
        when(routines.titles()).thenReturn((typeId, at) -> typeId == BATH ? "Tắm buổi sáng" : null);
        return new ChecklistTaskTitles(catalogs, routines).titles();
    }

    @Test
    void viecKhac_layNoiDungLamTen() {
        assertThat(titles().of(task(OTHER, "Đo huyết áp sáng, ghi vào sổ theo dõi"), true))
                .isEqualTo("Đo huyết áp sáng, ghi vào sổ theo dõi");
    }

    @Test
    void viecKhac_noiDungDai_catBotVaChiLayDongDau() {
        var title = titles().of(task(OTHER, "a".repeat(120) + "\nDòng hai"), true);
        assertThat(title).hasSize(81).endsWith("…").doesNotContain("Dòng hai");
    }

    @Test
    void viecKhac_nguoiKhongXemDuocSucKhoe_khongLoNoiDung() {
        assertThat(titles().of(task(OTHER, "Đo huyết áp sáng"), false)).isNull();
    }

    @Test
    void loaiKhac_giuTenMocHoacTenLoai() {
        var titles = titles();
        assertThat(titles.of(task(BATH, "Tắm bằng khăn ướt"), true)).isEqualTo("Tắm buổi sáng");
        // Loại nhóm Khác có dịch vụ phụ phí (Q-508) không phải "Việc khác"
        assertThat(titles.of(task(SUPPLEMENT, "Cho ăn qua sonde 200 ml"), true)).isNull();
    }
}
