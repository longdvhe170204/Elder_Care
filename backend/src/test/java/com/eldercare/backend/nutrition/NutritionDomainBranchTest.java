package com.eldercare.backend.nutrition;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.admission.api.dto.AttendanceScheduleView;
import com.eldercare.backend.care.api.dto.AttendanceStatus;
import com.eldercare.backend.nutrition.api.dto.FamilyFoodStatus;
import com.eldercare.backend.nutrition.api.dto.StayMealView;
import com.eldercare.backend.nutrition.api.dto.Texture;
import com.eldercare.backend.nutrition.api.dto.TripOverlapView;
import com.eldercare.backend.nutrition.internal.assignment.domain.ProfessionalReasonRule;
import com.eldercare.backend.nutrition.internal.assignment.domain.ProfessionalReasonRule.Side;
import com.eldercare.backend.nutrition.internal.closing.domain.AdjustmentCalculator;
import com.eldercare.backend.nutrition.internal.closing.domain.CountedKind;
import com.eldercare.backend.nutrition.internal.closing.domain.CountedPerson;
import com.eldercare.backend.nutrition.internal.closing.domain.CountedResidents;
import com.eldercare.backend.nutrition.internal.conflict.domain.ConflictCheck.AllergyItem;
import com.eldercare.backend.nutrition.internal.familyfood.domain.FamilyFoodCheck;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 007: bổ sung nhánh và điều kiện còn thiếu của các hàm thuần dinh dưỡng. */
class NutritionDomainBranchTest {

    private static final Instant NOW = Instant.parse("2026-12-06T05:00:00Z");

    private static FamilyFoodCheck.Result food(FamilyFoodCheck.Food food, FamilyFoodCheck.Person person) {
        return FamilyFoodCheck.check(food, person, Set.of("Đồ sống"), NOW);
    }

    private static FamilyFoodCheck.Person person(List<AllergyItem> allergies, Texture texture, boolean treatment) {
        return new FamilyFoodCheck.Person(allergies, Set.of(), Set.of(), texture, treatment);
    }

    private static FamilyFoodCheck.Food clean(String type) {
        return new FamilyFoodCheck.Food(type, Set.of(), false, false, NOW.plusSeconds(60), true);
    }

    @Test
    void BR_familyFood_missingTypeIsAllowedAndForbiddenTypeIgnoresAccents() {
        var healthy = person(List.of(), Texture.REGULAR, false);

        assertThat(food(clean(null), healthy).status()).isEqualTo(FamilyFoodStatus.ALLOWED);
        assertThat(food(clean("  DO   SONG "), healthy).reasons()).containsExactly(FamilyFoodCheck.FORBIDDEN_TYPE);
    }

    @Test
    void BR_familyFood_everySuspicionNeedsConfirmation() {
        var suspicious = new FamilyFoodCheck.Food("Bánh", Set.of(), true, true, NOW.plusSeconds(60), false);
        var fragile = person(List.of(new AllergyItem(1L, true), new AllergyItem(null, false)), Texture.SOFT, true);

        var result = food(suspicious, fragile);

        assertThat(result.status()).isEqualTo(FamilyFoodStatus.NEEDS_CONFIRMATION);
        assertThat(result.reasons())
                .containsExactly(
                        FamilyFoodCheck.INGREDIENTS_UNKNOWN,
                        FamilyFoodCheck.OTHER_INGREDIENT,
                        FamilyFoodCheck.RESIDENT_OTHER_ALLERGY,
                        FamilyFoodCheck.TEXTURE_NOT_REGULAR,
                        FamilyFoodCheck.SENDER_NOT_RELATED,
                        FamilyFoodCheck.TREATMENT_DIET);
        assertThat(food(clean("Bánh"), person(List.of(new AllergyItem(null, false)), Texture.REGULAR, false))
                        .reasons())
                .containsExactly(FamilyFoodCheck.RESIDENT_OTHER_ALLERGY);
        assertThat(food(clean("Bánh"), person(List.of(new AllergyItem(1L, false)), Texture.REGULAR, false))
                        .status())
                .isEqualTo(FamilyFoodStatus.ALLOWED);
    }

    private static final LocalTime NOON = LocalTime.of(12, 0);

    private static CountedResidents.ResidentFacts dayCare(
            long id,
            ResidentStatus status,
            boolean adHoc,
            LocalTime arrive,
            LocalTime leave,
            AttendanceStatus attendance) {
        return new CountedResidents.ResidentFacts(
                id,
                status,
                true,
                false,
                null,
                List.of(),
                List.of(new AttendanceScheduleView(LocalDate.of(2026, 12, 6), arrive, leave)),
                attendance,
                adHoc,
                1L);
    }

    private static CountedResidents.ResidentFacts residential(
            long id, ResidentStatus status, boolean absenceOpen, Instant back, List<TripOverlapView> trips) {
        return new CountedResidents.ResidentFacts(
                id, status, false, absenceOpen, back, trips, List.of(), null, false, 1L);
    }

    private static List<Long> counted(
            boolean residentialMeal, boolean dayCareMeal, CountedResidents.ResidentFacts... residents) {
        var meal = new CountedResidents.MealSlot(NOW, NOON, residentialMeal, dayCareMeal);
        return CountedResidents.count(meal, List.of(residents), List.of(), Map.of()).stream()
                .map(CountedResidents.Counted::residentId)
                .toList();
    }

    @Test
    void BR_mealCount_dayCareNeedsPresenceInResidenceAtMealTime() {
        var morning = LocalTime.of(7, 0);
        var evening = LocalTime.of(17, 0);

        assertThat(counted(
                        true,
                        true,
                        dayCare(1, ResidentStatus.HOSPITALIZED, false, morning, evening, null),
                        dayCare(2, ResidentStatus.IN_RESIDENCE, true, evening, evening, null),
                        dayCare(3, ResidentStatus.IN_RESIDENCE, false, evening, evening, null),
                        dayCare(4, ResidentStatus.IN_RESIDENCE, false, morning, NOON, null),
                        dayCare(5, ResidentStatus.IN_RESIDENCE, false, morning, evening, null),
                        dayCare(6, ResidentStatus.IN_RESIDENCE, false, morning, evening, AttendanceStatus.NOT_ARRIVED),
                        dayCare(7, ResidentStatus.IN_RESIDENCE, false, morning, evening, AttendanceStatus.PRESENT),
                        dayCare(8, ResidentStatus.IN_RESIDENCE, false, morning, evening, AttendanceStatus.LEFT)))
                .containsExactly(2L, 5L, 6L, 7L);
        assertThat(counted(true, false, dayCare(2, ResidentStatus.IN_RESIDENCE, true, morning, evening, null)))
                .isEmpty();
    }

    @Test
    void BR_mealCount_absentResidentsCountOnlyWhenBackByMealTime() {
        var early = NOW.minusSeconds(60);
        var late = NOW.plusSeconds(60);

        assertThat(counted(
                        true,
                        true,
                        residential(1, ResidentStatus.TEMPORARILY_ABSENT, true, early, List.of()),
                        residential(2, ResidentStatus.TEMPORARILY_ABSENT, false, early, List.of()),
                        residential(3, ResidentStatus.TEMPORARILY_ABSENT, true, late, List.of()),
                        residential(4, ResidentStatus.TEMPORARILY_ABSENT, true, null, List.of()),
                        residential(5, ResidentStatus.OFF_SITE_ACTIVITY, false, null, List.of()),
                        residential(6, ResidentStatus.HOSPITALIZED, false, null, List.of())))
                .containsExactly(1L);
        assertThat(counted(false, true, residential(1, ResidentStatus.IN_RESIDENCE, false, null, List.of())))
                .isEmpty();
    }

    @Test
    void BR_mealCount_familyMealNeedsRegistrationStayAtMealTimeAndKnownFloor() {
        var meal = new CountedResidents.MealSlot(NOW, NOON, true, true);
        var from = NOW.minusSeconds(60);
        var stays = List.of(
                new StayMealView(1, 1, 11, from, null, true),
                new StayMealView(2, 1, 12, from, NOW, true),
                new StayMealView(3, 1, 13, null, null, true),
                new StayMealView(4, 1, 14, NOW.plusSeconds(60), null, true),
                new StayMealView(5, 1, 15, from, null, false),
                new StayMealView(6, 2, 16, from, null, true));

        assertThat(CountedResidents.count(meal, List.of(), stays, Map.of(1L, 3L)))
                .extracting(CountedResidents.Counted::stayId)
                .containsExactly(1L);
    }

    private static Side side(long diet, boolean treatment, Texture texture, Set<Long> restrictions) {
        return new Side(diet, treatment, texture, restrictions);
    }

    @Test
    void BR_dietReason_requiredForTreatmentChangesThatLoosenTheDiet() {
        var plain = side(1, false, Texture.SOFT, Set.of());
        var treatment = side(2, true, Texture.SOFT, Set.of(5L));

        assertThat(ProfessionalReasonRule.required(null, plain)).isFalse();
        assertThat(ProfessionalReasonRule.required(null, treatment)).isTrue();
        assertThat(ProfessionalReasonRule.required(treatment, plain)).isTrue();
        assertThat(ProfessionalReasonRule.required(plain, side(3, false, Texture.SOFT, Set.of())))
                .isFalse();
        assertThat(ProfessionalReasonRule.required(plain, side(1, false, Texture.REGULAR, Set.of())))
                .isFalse();
        assertThat(ProfessionalReasonRule.required(treatment, side(2, true, Texture.PUREED, Set.of(5L))))
                .isFalse();
        assertThat(ProfessionalReasonRule.required(treatment, side(2, true, Texture.REGULAR, Set.of(5L))))
                .isTrue();
        assertThat(ProfessionalReasonRule.required(treatment, side(2, true, Texture.SOFT, Set.of())))
                .isTrue();
    }

    private static CountedPerson counted(long floor, long diet, Texture texture) {
        return new CountedPerson(
                CountedKind.RESIDENTIAL, 1, null, null, floor, diet, null, texture, List.of(), Set.of(), false);
    }

    @Test
    void BR_mealAdjustment_movesAndPortionChanges() {
        var before = Map.of("RESIDENT:1", counted(1, 1, Texture.REGULAR));

        assertThat(AdjustmentCalculator.diff(before, Map.of("RESIDENT:1", counted(1, 2, Texture.REGULAR))))
                .extracting(AdjustmentCalculator.Delta::change)
                .containsExactly(AdjustmentCalculator.Change.MOVED_OUT, AdjustmentCalculator.Change.MOVED_IN);
        assertThat(AdjustmentCalculator.diff(before, Map.of("RESIDENT:1", counted(1, 1, Texture.SOFT))))
                .extracting(AdjustmentCalculator.Delta::change)
                .containsExactly(AdjustmentCalculator.Change.PORTION_CHANGED);
        assertThat(AdjustmentCalculator.diff(before, before)).isEmpty();
    }

    @Test
    void BR_familyFood_expiredFoodIsNotAllowed() {
        var expired = new FamilyFoodCheck.Food("Bánh", Set.of(), false, false, NOW, true);

        assertThat(food(expired, person(List.of(), Texture.REGULAR, false)).reasons())
                .containsExactly(FamilyFoodCheck.EXPIRED);
    }

    @Test
    void BR_mealCount_residentWithoutFloorIsNotCounted() {
        var noFloor = new CountedResidents.ResidentFacts(
                1, ResidentStatus.IN_RESIDENCE, false, false, null, List.of(), List.of(), null, false, null);

        assertThat(counted(true, true, noFloor)).isEmpty();
    }

    @Test
    void BR_dietReason_changingToATreatmentDietNeedsAReason() {
        assertThat(ProfessionalReasonRule.required(
                        side(1, false, Texture.SOFT, Set.of()), side(2, true, Texture.SOFT, Set.of())))
                .isTrue();
    }

    @Test
    void BR_mealAdjustment_changingFloorMovesThePortion() {
        var before = Map.of("RESIDENT:1", counted(1, 1, Texture.REGULAR));

        assertThat(AdjustmentCalculator.diff(before, Map.of("RESIDENT:1", counted(2, 1, Texture.REGULAR))))
                .hasSize(2);
    }
}
