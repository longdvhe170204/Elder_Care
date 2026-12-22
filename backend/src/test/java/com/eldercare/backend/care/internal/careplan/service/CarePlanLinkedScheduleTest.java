package com.eldercare.backend.care.internal.careplan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.care.api.spi.DailyMealPort;
import com.eldercare.backend.care.api.spi.MedicationChecklistPort;
import com.eldercare.backend.care.api.spi.MedicationChecklistPort.DoseView;
import com.eldercare.backend.care.api.spi.MedicationChecklistPort.MedicationSummary;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.dailyschedule.service.DailyRoutineTaskSource;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** Q-475: thuốc và bữa trong ngày, chỉ xem cạnh danh sách việc. */
class CarePlanLinkedScheduleTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);
    private static final Instant MORNING = Instant.parse("2026-12-01T01:00:00Z");
    private static final Instant NOON = Instant.parse("2026-12-01T05:00:00Z");

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T value) {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(value);
        return provider;
    }

    private static CarePlanLinkedSchedule schedule(MedicationChecklistPort medications, DailyMealPort meals) {
        return new CarePlanLinkedSchedule(
                provider(medications),
                provider(meals),
                mock(DailyRoutineTaskSource.class),
                mock(CarePlanQueries.class),
                mock(CareCatalogStore.class));
    }

    private static DoseView dose(Instant at, String name) {
        return new DoseView(
                "k" + at + name,
                7,
                1,
                at,
                at,
                at,
                "PENDING",
                false,
                false,
                false,
                false,
                "PHARMACY",
                Optional.empty(),
                Optional.of(new MedicationSummary(name)),
                false);
    }

    @Test
    void Q475_dosesAndMealsOfTheDaySortedByTime() {
        var medications = mock(MedicationChecklistPort.class);
        when(medications.inRange(eq(List.of(7L)), any(), any()))
                .thenReturn(List.of(dose(NOON, "Metformin 500 mg"), dose(MORNING, "Amlodipin 5 mg")));
        var meals = mock(DailyMealPort.class);
        when(meals.mealsOf(7, DAY))
                .thenReturn(List.of(
                        new DailyMealPort.MealSlot(NOON, "Bữa trưa"), new DailyMealPort.MealSlot(MORNING, "Bữa sáng")));
        var schedule = schedule(medications, meals).on(new Target("M04.CARE_PLAN", "0", 7L, null), 7, DAY);
        assertThat(schedule.medications())
                .extracting(CarePlanLinkedSchedule.Entry::name)
                .containsExactly("Amlodipin 5 mg", "Metformin 500 mg");
        assertThat(schedule.meals())
                .extracting(CarePlanLinkedSchedule.Entry::name)
                .containsExactly("Bữa sáng", "Bữa trưa");
    }

    @Test
    void Q475_missingSourcesGiveEmptyLists() {
        var schedule = schedule(null, null).on(new Target("M04.CARE_PLAN", "0", 7L, null), 7, DAY);
        assertThat(schedule.medications()).isEmpty();
        assertThat(schedule.meals()).isEmpty();
        assertThat(schedule.careLevelTasks()).isEmpty();
    }
}
