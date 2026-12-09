package com.eldercare.backend.care;

import static com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineKinds.DAILY_ROUTINES;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.shared.api.dto.CatalogItem;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineAttributes;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineAttributes.Version;
import com.eldercare.backend.care.internal.dailyschedule.service.DailyRoutineTaskSource;
import com.eldercare.backend.common.data.CatalogStatus;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.CareLevelApi;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checklist ca hiện tên mốc sinh hoạt (cùng loại công việc, cùng giờ) làm tên chính của việc. */
class ChecklistRoutineTitleTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 9);

    private static CatalogItem<DailyRoutineAttributes> routine(long id, Version... versions) {
        return new CatalogItem<>(
                id,
                null,
                versions[0].name(),
                null,
                0,
                CatalogStatus.ACTIVE,
                new DailyRoutineAttributes(List.of(versions)),
                null,
                null,
                0);
    }

    @Test
    void tenMoc_cungLoaiCungGio_theoPhienBanCuaNgay() {
        var catalogs = mock(CareCatalogStore.class);
        when(catalogs.list(DAILY_ROUTINES))
                .thenReturn(List.of(
                        routine(
                                1,
                                new Version(
                                        DAY.minusDays(30),
                                        "Luyện tập xoa bóp buổi sáng",
                                        LocalTime.of(8, 30),
                                        true,
                                        9890L)),
                        routine(
                                2,
                                new Version(
                                        DAY.minusDays(30),
                                        "Luyện tập xoa bóp buổi chiều",
                                        LocalTime.of(15, 0),
                                        true,
                                        9890L)),
                        routine(3, new Version(DAY.minusDays(30), "Sinh hoạt chung", LocalTime.of(8, 30), true, null)),
                        // Mốc mới áp dụng từ ngày hôm sau chưa có tên ở ngày DAY
                        routine(4, new Version(DAY.plusDays(1), "Test", LocalTime.of(18, 10), true, 9892L)),
                        routine(5, new Version(DAY.minusDays(30), "Đã ngừng", LocalTime.of(9, 0), false, 9402L))));
        var titles = new DailyRoutineTaskSource(catalogs, mock(CareLevelApi.class)).titles();
        var zone = BusinessTime.ZONE;

        assertThat(titles.apply(9890L, DAY.atTime(8, 30).atZone(zone).toInstant()))
                .isEqualTo("Luyện tập xoa bóp buổi sáng");
        assertThat(titles.apply(9890L, DAY.atTime(15, 0).atZone(zone).toInstant()))
                .isEqualTo("Luyện tập xoa bóp buổi chiều");
        // Cùng loại nhưng khác giờ (việc Bác sĩ tự thêm vào kế hoạch) thì không có tên mốc
        assertThat(titles.apply(9890L, DAY.atTime(10, 0).atZone(zone).toInstant()))
                .isNull();
        assertThat(titles.apply(9892L, DAY.atTime(18, 10).atZone(zone).toInstant()))
                .isNull();
        assertThat(titles.apply(
                        9892L, DAY.plusDays(1).atTime(18, 10).atZone(zone).toInstant()))
                .isEqualTo("Test");
        assertThat(titles.apply(9402L, DAY.atTime(9, 0).atZone(zone).toInstant()))
                .isNull();
        verify(catalogs, times(1)).list(DAILY_ROUTINES);
    }
}
