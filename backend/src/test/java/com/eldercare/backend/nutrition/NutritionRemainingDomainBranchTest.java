package com.eldercare.backend.nutrition;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.common.data.CatalogStatus;
import com.eldercare.backend.nutrition.api.dto.DietAssignmentStatus;
import com.eldercare.backend.nutrition.api.dto.StayMealView;
import com.eldercare.backend.nutrition.internal.assignment.domain.DietAssignment;
import com.eldercare.backend.nutrition.internal.catalog.domain.Diet;
import com.eldercare.backend.nutrition.internal.catalog.domain.DietAttributes;
import com.eldercare.backend.nutrition.internal.catalog.domain.Meal;
import com.eldercare.backend.nutrition.internal.catalog.domain.MealAttributes;
import com.eldercare.backend.nutrition.internal.closing.domain.CountedResidents;
import com.eldercare.backend.nutrition.internal.closing.domain.CountedResidents.MealSlot;
import com.eldercare.backend.nutrition.internal.conflict.domain.ConflictCheck;
import com.eldercare.backend.nutrition.internal.conflict.domain.ConflictCheck.AllergyItem;
import com.eldercare.backend.nutrition.internal.familyfood.domain.FamilyFood;
import com.eldercare.backend.nutrition.internal.menu.domain.Menu;
import com.eldercare.backend.nutrition.internal.menu.domain.MenuContent;
import com.eldercare.backend.nutrition.internal.menu.domain.MenuDish;
import com.eldercare.backend.nutrition.internal.menu.domain.MenuStatus;
import com.eldercare.backend.nutrition.internal.sample.domain.DishesToRetain;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** FR-005, FR-012, FR-021 (008): các nhánh còn lại của lớp domain module Dinh dưỡng. */
class NutritionRemainingDomainBranchTest {
    private static final Instant T0 = Instant.parse("2026-11-04T05:00:00Z");
    private static final LocalDate DAY = LocalDate.of(2026, 11, 2);

    // ---- thực đơn
    // -----------------------------------------------------------------------------------------------------

    @Test
    void menuContent_dropsDuplicateDishesAndAcceptsNone() {
        var dish = new MenuDish(DAY, 1L, 10L);

        assertThat(new MenuContent(null).dishes()).isEmpty();
        assertThat(new MenuContent(List.of(dish, dish)).dishes()).containsExactly(dish);
    }

    @Test
    void dishesOf_returnsOnlyTheDishesOfTheGivenDayAndMeal() {
        var content = new MenuContent(List.of(
                new MenuDish(DAY, 1L, 10L),
                new MenuDish(DAY, 2L, 20L),
                new MenuDish(DAY.plusDays(1), 1L, 30L),
                new MenuDish(DAY, 1L, 11L)));

        assertThat(content.dishesOf(DAY, 1L)).containsExactly(10L, 11L);
        assertThat(content.dishesOf(DAY, 2L)).containsExactly(20L);
        assertThat(content.dishesOf(DAY.plusDays(2), 1L)).isEmpty();
    }

    @Test
    void published_isTrueForPublishedAndAppliedMenusOnly() {
        for (var status : MenuStatus.values()) {
            var expected = status == MenuStatus.PUBLISHED || status == MenuStatus.APPLIED;
            assertThat(status.published()).as(status.name()).isEqualTo(expected);
        }
    }

    @Test
    void menu_withoutConfirmedWarningsHasAnEmptyListAndEndsSixDaysAfterItsStart() {
        var menu = new Menu(
                1L,
                DAY,
                MenuStatus.DRAFT,
                new MenuContent(null),
                false,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                1);

        assertThat(menu.confirmedWarnings()).isEmpty();
        assertThat(menu.weekEnd()).isEqualTo(DAY.plusDays(6));
    }

    // ---- chế độ ăn, bữa ăn
    // ---------------------------------------------------------------------------------------------

    @Test
    void waiting_isTrueForAProposedOrPendingAssignmentOnly() {
        for (var status : DietAssignmentStatus.values()) {
            var assignment =
                    new DietAssignment(1L, 2L, 3L, null, List.of(), null, null, null, null, T0, null, status, null, 1);
            var expected = status == DietAssignmentStatus.PROPOSED || status == DietAssignmentStatus.PENDING_EFFECTIVE;
            assertThat(assignment.waiting()).as(status.name()).isEqualTo(expected);
        }
    }

    @Test
    void active_ofADietAndAMealFollowsTheCatalogStatus() {
        var attributes = new DietAttributes("mô tả", false, false, null);
        var meals = new MealAttributes(true, false);

        assertThat(new Diet(1L, "Thường", CatalogStatus.ACTIVE, attributes, 1).active())
                .isTrue();
        assertThat(new Diet(1L, "Thường", CatalogStatus.INACTIVE, attributes, 1).active())
                .isFalse();
        assertThat(new Meal(1L, "Sáng", CatalogStatus.ACTIVE, 1, meals).active())
                .isTrue();
        assertThat(new Meal(1L, "Sáng", CatalogStatus.INACTIVE, 1, meals).active())
                .isFalse();
    }

    @Test
    void dietAttributes_withoutRestrictionsHasAnEmptyListAndKeepsItsOtherFieldsWhenMadeDefault() {
        var plain = new DietAttributes("mô tả", true, false, null);
        var restricted = new DietAttributes("mô tả", true, false, List.of(4L));

        assertThat(plain.restrictions()).isEmpty();
        assertThat(restricted.restrictions()).containsExactly(4L);
        assertThat(restricted.withDefault(true).isDefault()).isTrue();
        assertThat(restricted.withDefault(true).restrictions()).containsExactly(4L);
    }

    // ---- thực phẩm từ người thân -----------------------------------------------------------------------------------

    @Test
    void familyFood_withoutIngredientsOrReasonsHasEmptyLists() {
        var bare = FamilyFood.recorded("Lan", 3L, "BÁNH", "bánh", null, true, null, "tủ lạnh", T0, null);
        var full =
                FamilyFood.recorded("Lan", 3L, "BÁNH", "bánh", List.of(1L), false, null, "tủ lạnh", T0, List.of("A"));

        assertThat(bare.ingredients()).isEmpty();
        assertThat(bare.systemReasons()).isEmpty();
        assertThat(full.ingredients()).containsExactly(1L);
        assertThat(full.systemReasons()).containsExactly("A");
        assertThat(full.movedByRule(List.of("B"), "vì").movedBecause()).isEqualTo("vì");
        assertThat(full.approved(9L, T0, "ok").confirmedBy()).isEqualTo(9L);
        assertThat(full.rejected(9L, T0, "hỏng").rejectReason()).isEqualTo("hỏng");
        assertThat(full.ended(9L, T0, "RETURN", "con").returnedTo()).isEqualTo("con");
    }

    // ---- xung đột
    // ------------------------------------------------------------------------------------------------------

    @Test
    void hasConflict_isTrueOnlyWhenSomeConflictTypeIsFound() {
        var allergies = List.of(new AllergyItem(5L, false), new AllergyItem(null, false), new AllergyItem(6L, true));

        assertThat(ConflictCheck.hasConflict(Set.of(5L), allergies, Set.of(), Set.of()))
                .isTrue();
        assertThat(ConflictCheck.hasConflict(Set.of(6L, 7L), allergies, Set.of(), Set.of()))
                .isFalse();
        assertThat(ConflictCheck.hasConflict(Set.of(7L), List.of(), Set.of(7L), Set.of()))
                .isTrue();
        assertThat(ConflictCheck.hasConflict(Set.of(7L), List.of(), Set.of(), Set.of(7L)))
                .isTrue();
    }

    @Test
    void notRecorded_listsTheRequiredDishesThatHaveNoRecordYet() {
        assertThat(DishesToRetain.notRecorded(List.of(1L, 2L, 3L), List.of(2L))).containsExactly(1L, 3L);
        assertThat(DishesToRetain.notRecorded(List.of(1L), List.of(1L))).isEmpty();
    }

    // ---- suất ăn người thân ----------------------------------------------------------------------------------------

    private static List<CountedResidents.Counted> countStay(StayMealView stay, Map<Long, Long> floors) {
        var meal = new MealSlot(T0, LocalTime.of(12, 0), true, true);
        return CountedResidents.count(meal, List.of(), List.of(stay), floors);
    }

    @Test
    void count_aFamilyMealIsCountedOnlyInsideTheStayWithAKnownFloor() {
        var inside = new StayMealView(1L, 7L, 3L, T0.minusSeconds(60), T0.plusSeconds(60), true);
        var openEnded = new StayMealView(1L, 7L, 3L, T0.minusSeconds(60), null, true);
        var notStarted = new StayMealView(1L, 7L, 3L, T0.plusSeconds(60), null, true);
        var unknownStart = new StayMealView(1L, 7L, 3L, null, null, true);
        var over = new StayMealView(1L, 7L, 3L, T0.minusSeconds(120), T0, true);
        var notRegistered = new StayMealView(1L, 7L, 3L, T0.minusSeconds(60), null, false);

        assertThat(countStay(inside, Map.of(7L, 2L))).hasSize(1);
        assertThat(countStay(openEnded, Map.of(7L, 2L))).hasSize(1);
        assertThat(countStay(notStarted, Map.of(7L, 2L))).isEmpty();
        assertThat(countStay(unknownStart, Map.of(7L, 2L))).isEmpty();
        assertThat(countStay(over, Map.of(7L, 2L))).isEmpty();
        assertThat(countStay(notRegistered, Map.of(7L, 2L))).isEmpty();
        assertThat(countStay(inside, Map.of())).isEmpty();
    }
}
