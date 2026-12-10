package com.eldercare.backend.care;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.administration.shared.api.dto.CatalogItem;
import com.eldercare.backend.care.api.dto.CheckoutType;
import com.eldercare.backend.care.api.dto.Importance;
import com.eldercare.backend.care.api.dto.ResultType;
import com.eldercare.backend.care.api.spi.DayCareCalendarPort.CalendarView;
import com.eldercare.backend.care.internal.activity.domain.ActivityTypeAttributes;
import com.eldercare.backend.care.internal.attendance.domain.AttendanceData;
import com.eldercare.backend.care.internal.attendance.domain.AttendanceDaySource;
import com.eldercare.backend.care.internal.careplan.domain.CarePlanDifference;
import com.eldercare.backend.care.internal.careplan.domain.CarePlanItem;
import com.eldercare.backend.care.internal.careplan.domain.CarePlanItemData;
import com.eldercare.backend.care.internal.careplan.domain.CareRiskAgreement;
import com.eldercare.backend.care.internal.catalog.domain.CareCatalogKinds;
import com.eldercare.backend.care.internal.catalog.domain.LegacyCatalogId;
import com.eldercare.backend.care.internal.catalog.domain.NonPerformanceReasonType;
import com.eldercare.backend.care.internal.catalog.domain.ReasonAttributes;
import com.eldercare.backend.care.internal.catalog.domain.ResultValueAttributes;
import com.eldercare.backend.care.internal.catalog.domain.TaskTypeAttributes;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineAttributes;
import com.eldercare.backend.care.internal.result.domain.CareResultInput;
import com.eldercare.backend.care.internal.trip.domain.TripTemplatePlan;
import com.eldercare.backend.care.internal.wellbeing.domain.Preference;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.CatalogStatus;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.resident.api.dto.OpinionSource;
import com.eldercare.backend.resident.api.dto.OpinionSourceType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** FR-005, FR-024, FR-044 (007): các nhánh còn lại của lớp domain module Chăm sóc hằng ngày. */
class CareRemainingDomainBranchTest {
    private static final Instant T0 = Instant.parse("2026-11-04T08:00:00Z");
    private static final LocalDate DAY = LocalDate.of(2026, 11, 4);

    // ---- CarePlanItemData, CarePlanDifference ----------------------------------------------------------------------

    private static CarePlanItemData data(String content, List<Integer> weekdays, Integer before, Integer after) {
        return new CarePlanItemData(
                1L,
                content,
                "DAILY",
                null,
                2,
                LocalTime.of(7, 0),
                null,
                weekdays,
                before,
                after,
                Role.NURSING_STAFF,
                ResultType.PERFORMED,
                Importance.NORMAL,
                false,
                null);
    }

    @Test
    void carePlanItemData_withoutTimesOrWeekdaysHasEmptyLists() {
        var item = data("x", null, 5, 5);

        assertThat(item.times()).isEmpty();
        assertThat(item.weekdays()).isEmpty();
    }

    @Test
    void view_anItemWithoutAFixedWindowCannotBeShown() {
        assertThatThrownBy(() -> data("x", null, null, 5).view(1L)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> data("x", null, 5, null).view(1L)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void view_theWeekdaysBecomeABitMaskAndNoWeekdaysMeansEveryDay() {
        var weekly = data("x", List.of(1, 3), 5, 10).view(9L);
        var everyDay = data("x", List.of(), 5, 10).view(9L);

        assertThat(weekly.id()).isEqualTo(9L);
        assertThat(weekly.weekdays()).contains(5);
        assertThat(weekly.windowAfterMinutes()).isEqualTo(10);
        assertThat(everyDay.weekdays()).isEmpty();
        assertThat(data("x", null, null, null).windows(3, 4).windowBeforeMinutes())
                .isEqualTo(3);
    }

    @Test
    void compare_listsAddedRemovedAndChangedItemsByTheirLineage() {
        var keptSame = new CarePlanItem(1L, 10L, null, 1L, data("a", null, 5, 5));
        var keptChanged = new CarePlanItem(2L, 10L, null, 1L, data("b", null, 5, 5));
        var removed = new CarePlanItem(3L, 10L, null, 1L, data("c", null, 5, 5));
        var nextSame = new CarePlanItem(11L, 20L, 1L, 1L, data("a", null, 5, 5));
        var nextChanged = new CarePlanItem(12L, 20L, 2L, 1L, data("b2", null, 5, 5));
        var added = new CarePlanItem(13L, 20L, null, 1L, data("d", null, 5, 5));

        var difference = CarePlanDifference.compare(
                List.of(keptSame, keptChanged, removed), List.of(nextSame, nextChanged, added));

        assertThat(difference.added()).containsExactly(added);
        assertThat(difference.removed()).containsExactly(removed);
        assertThat(difference.changed()).hasSize(1);
        assertThat(difference.changed().get(0).changedFields()).containsExactly("content");
        assertThat(nextSame.lineage()).isEqualTo(1L);
        assertThat(keptSame.lineage()).isEqualTo(1L);
    }

    @Test
    void lineage_ofARiskAgreementIsItsSourceOrItself() {
        var original = agreement(5L, null);
        var revision = agreement(6L, 5L);

        assertThat(original.lineage()).isEqualTo(5L);
        assertThat(revision.lineage()).isEqualTo(5L);
    }

    private static CareRiskAgreement agreement(long id, Long source) {
        return new CareRiskAgreement(
                id, 1L, source, "ACCEPT", "x", true, List.of(), 2L, null, T0, null, List.of(), null, 3L, T0);
    }

    // ---- TripTemplatePlan
    // ---------------------------------------------------------------------------------------------

    private static TripTemplatePlan trip(String from, String to) {
        return new TripTemplatePlan("Chợ", from, to, "xe", true);
    }

    @Test
    void on_aValidTemplateBecomesAPlanOnTheGivenDay() {
        var plan = trip("08:00", "10:30").on(DAY);

        assertThat(plan.destination()).isEqualTo("Chợ");
        assertThat(plan.plannedReturnAt()).isAfter(plan.plannedDepartureAt());
    }

    @Test
    void on_theTimesMustBeGivenAsHourAndMinute() {
        assertThatThrownBy(() -> trip(null, "10:30").on(DAY)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> trip("08:00", null).on(DAY)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> trip("8:00", "10:30").on(DAY)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> trip("08:00", "10h30").on(DAY)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> trip("25:00", "26:00").on(DAY))
                .isInstanceOf(InvalidValueException.class)
                .hasMessageContaining("hợp lệ");
    }

    @Test
    void on_theReturnMustComeAfterTheDepartureOnTheSameDay() {
        assertThatThrownBy(() -> trip("10:00", "10:00").on(DAY))
                .isInstanceOf(InvalidValueException.class)
                .hasMessageContaining("sau giờ rời");
        assertThatThrownBy(() -> trip("11:00", "10:00").on(DAY)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void on_aTemplateWithoutADestinationFailsThePlanValidation() {
        assertThatThrownBy(() -> new TripTemplatePlan(" ", "08:00", "09:00", "xe", false).on(DAY))
                .isInstanceOf(InvalidValueException.class);
    }

    // ---- CareResultInput
    // ------------------------------------------------------------------------------------------------

    @Test
    void values_listsOnlyTheFieldsThatWereGiven() {
        var empty = new CareResultInput(T0, null, null, null, false, null, null);
        var full = new CareResultInput(T0, new BigDecimal("36.5"), "OK", Map.of("a", 1), true, "ghi chú", null);

        assertThat(empty.values()).containsOnlyKeys("upperLimitConfirmed");
        assertThat(empty.jsonValue()).isEmpty();
        assertThat(full.values())
                .containsOnlyKeys("numericValue", "codeValue", "jsonValue", "upperLimitConfirmed", "note")
                .containsEntry("upperLimitConfirmed", true);
    }

    // ---- danh mục
    // ----------------------------------------------------------------------------------------------------

    private static <T> CatalogItem<T> item(long id, T attributes) {
        return new CatalogItem<>(id, "C" + id, "Tên", null, 1, CatalogStatus.ACTIVE, attributes, null, null, 1);
    }

    private static TaskTypeAttributes taskType(LegacyCatalogId legacy, Set<String> certificates) {
        return new TaskTypeAttributes(
                "OTHER",
                false,
                "NONE",
                Role.NURSING_STAFF,
                "NORMAL",
                null,
                null,
                false,
                null,
                null,
                null,
                certificates,
                null,
                null,
                legacy);
    }

    @Test
    void publicId_usesTheLegacyIdWhenTheRowCameFromTheOldTable() {
        var legacy = new LegacyCatalogId("task_type", 77L);

        assertThat(CareCatalogKinds.publicId(item(5L, taskType(legacy, null)))).isEqualTo(77L);
        assertThat(CareCatalogKinds.publicId(item(5L, taskType(null, null)))).isEqualTo(5L);
        assertThat(CareCatalogKinds.publicId(item(6L, new ResultValueAttributes("MOOD", "HAPPY", null, legacy))))
                .isEqualTo(77L);
        assertThat(CareCatalogKinds.publicId(item(6L, new ResultValueAttributes("MOOD", "HAPPY", null, null))))
                .isEqualTo(6L);
        assertThat(CareCatalogKinds.publicId(item(7L, new ReasonAttributes(true, legacy))))
                .isEqualTo(7L);
    }

    @Test
    void taskTypeAttributes_withoutCertificatesHasAnEmptySet() {
        assertThat(taskType(null, null).certificates()).isEmpty();
        assertThat(taskType(null, Set.of("A")).certificates()).containsExactly("A");
    }

    @Test
    void of_aNonPerformanceReasonUsesTheLegacyIdWhenThereIsOne() {
        var legacy = NonPerformanceReasonType.of(item(5L, new ReasonAttributes(true, new LegacyCatalogId("t", 50L))));
        var current = NonPerformanceReasonType.of(item(5L, new ReasonAttributes(false, null)));

        assertThat(legacy.getId()).isEqualTo(50L);
        assertThat(legacy.catalogId()).isEqualTo(5L);
        assertThat(current.getId()).isEqualTo(5L);
        assertThat(current.getName()).isEqualTo("Tên");
        assertThat(current.getStatus()).isEqualTo(CatalogStatus.ACTIVE);
        assertThat(current.getVersion()).isEqualTo(1);
    }

    @Test
    void activityTypeAttributes_withoutInterestGroupsHasAnEmptyList() {
        assertThat(new ActivityTypeAttributes(true, false, null).interestGroupIds())
                .isEmpty();
        assertThat(new ActivityTypeAttributes(true, false, List.of(1L)).interestGroupIds())
                .containsExactly(1L);
    }

    @Test
    void dailyRoutineAttributes_withoutVersionsIsEmpty() {
        assertThat(new DailyRoutineAttributes(null).versions()).isEmpty();
        assertThat(new DailyRoutineAttributes(null).latest()).isEmpty();
        assertThat(new DailyRoutineAttributes(null).on(DAY)).isEmpty();
    }

    // ---- điểm danh, mong muốn
    // --------------------------------------------------------------------------------------------

    @Test
    void scheduled_needsAnArrivalTimeAndADayThatIsNotAHoliday() {
        var working = new CalendarView(false, null, null);
        var holiday = new CalendarView(true, null, null);

        assertThat(new AttendanceDaySource(LocalTime.of(8, 0), null, working).scheduled())
                .isTrue();
        assertThat(new AttendanceDaySource(LocalTime.of(8, 0), null, holiday).scheduled())
                .isFalse();
        assertThat(new AttendanceDaySource(null, null, working).scheduled()).isFalse();
    }

    @Test
    void calendar_theCurrentReturnTimeFollowsTheDepartureUnlessAReturnWasRegistered() {
        var plain = attendance(null, LocalTime.of(16, 0));
        var registered = attendance(5L, LocalTime.of(17, 30));

        assertThat(plain.calendar(LocalTime.of(8, 0), LocalTime.of(15, 0), 1L, 2L)
                        .currentExpectedReturn())
                .isEqualTo(LocalTime.of(15, 0));
        assertThat(registered
                        .calendar(LocalTime.of(8, 0), LocalTime.of(15, 0), 1L, 2L)
                        .currentExpectedReturn())
                .isEqualTo(LocalTime.of(17, 30));
        assertThat(plain.arrive(1L, T0, true).adHocSession()).isTrue();
        assertThat(plain.leave(2L, T0, CheckoutType.PICKUP).checkoutType()).isEqualTo(CheckoutType.PICKUP);
        assertThat(plain.returnTime(LocalTime.of(18, 0), 9L).returnRegistrationId())
                .isEqualTo(9L);
    }

    private static AttendanceData attendance(Long registration, LocalTime currentReturn) {
        return new AttendanceData(
                1L,
                LocalTime.of(8, 0),
                LocalTime.of(16, 0),
                currentReturn,
                registration,
                null,
                null,
                null,
                null,
                null,
                false,
                null,
                null);
    }

    @Test
    void currentKey_ofAPreferenceNamesTheFamilyMemberOrZero() {
        var resident = new OpinionSource(OpinionSourceType.RESIDENT, null);
        var family = new OpinionSource(OpinionSourceType.FAMILY_MEMBER, 8L);

        assertThat(Preference.currentKey(1L, 2L, resident)).isEqualTo("1:2:RESIDENT:0");
        assertThat(Preference.currentKey(1L, 2L, family)).isEqualTo("1:2:FAMILY_MEMBER:8");
    }
}
