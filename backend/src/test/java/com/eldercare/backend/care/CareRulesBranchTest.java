package com.eldercare.backend.care;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.care.internal.activity.domain.TemplateVersion;
import com.eldercare.backend.care.internal.result.domain.CareBillableQuantity;
import com.eldercare.backend.care.internal.session.domain.RegistrationConditions;
import com.eldercare.backend.care.internal.session.domain.Session;
import com.eldercare.backend.care.internal.session.domain.SessionTemplate;
import com.eldercare.backend.care.internal.trip.domain.TripPlan;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.UnmetCondition;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** FR-051 (005), FR-005, FR-009, FR-015 → FR-018 (014): nhánh của các quy tắc thuần của chăm sóc và hoạt động. */
class CareRulesBranchTest {

    // ---- lượng tính phí -------------------------------------------------------------------------------------------

    @Test
    void billableQuantity_performedIsOneAndItemQuantityIsTheRecordedValue() {
        assertThat(CareBillableQuantity.of("PERFORMED", null)).contains(BigDecimal.ONE);
        assertThat(CareBillableQuantity.of("PERFORMED", new BigDecimal("9"))).contains(BigDecimal.ONE);
        assertThat(CareBillableQuantity.of("ITEM_QUANTITY", new BigDecimal("3")))
                .contains(new BigDecimal("3"));
        assertThat(CareBillableQuantity.of("ITEM_QUANTITY", null)).isEmpty();
        assertThat(CareBillableQuantity.of("ML", new BigDecimal("200"))).isEmpty();
    }

    @Test
    void billableQuantity_onlyPerformedAndItemQuantityAreSupportedAndMustMatchThePeriod() {
        assertThat(CareBillableQuantity.supported("PERFORMED")).isTrue();
        assertThat(CareBillableQuantity.supported("ITEM_QUANTITY")).isTrue();
        assertThat(CareBillableQuantity.supported("EATING")).isFalse();

        assertThat(CareBillableQuantity.matches("PERFORMED", "OCCURRENCE")).isTrue();
        assertThat(CareBillableQuantity.matches("PERFORMED", "SESSION")).isTrue();
        assertThat(CareBillableQuantity.matches("PERFORMED", "UNIT")).isFalse();
        assertThat(CareBillableQuantity.matches("ITEM_QUANTITY", "UNIT")).isTrue();
        assertThat(CareBillableQuantity.matches("ITEM_QUANTITY", "OCCURRENCE")).isFalse();
        assertThat(CareBillableQuantity.matches("ML", "UNIT")).isFalse();
    }

    // ---- chuyến đi ------------------------------------------------------------------------------------------------

    @Test
    void tripPlan_needsDestinationTransportAndReturnAfterDeparture() {
        var out = Instant.parse("2026-12-10T01:00:00Z");
        var back = out.plusSeconds(3600);

        assertThatCode(() -> new TripPlan("Công viên", out, back, "Xe buýt", true).validate())
                .doesNotThrowAnyException();
        for (var bad : List.of(
                new TripPlan(null, out, back, "Xe", false),
                new TripPlan(" ", out, back, "Xe", false),
                new TripPlan("Công viên", out, back, null, false),
                new TripPlan("Công viên", out, back, " ", false),
                new TripPlan("Công viên", null, back, "Xe", false),
                new TripPlan("Công viên", out, null, "Xe", false),
                new TripPlan("Công viên", out, out, "Xe", false),
                new TripPlan("Công viên", back, out, "Xe", false))) {
            assertThatThrownBy(bad::validate).isInstanceOf(InvalidValueException.class);
        }
    }

    // ---- điều kiện đăng ký hoạt động ------------------------------------------------------------------------------

    private static RegistrationConditions.Facts base() {
        return facts(
                Session.SCHEDULED,
                false,
                false,
                0,
                10,
                false,
                false,
                false,
                false,
                false,
                false,
                null,
                Optional.empty());
    }

    private static RegistrationConditions.Facts facts(
            String status,
            boolean started,
            boolean groupOrTrip,
            int active,
            int max,
            boolean statusInvalid,
            boolean residentIsolated,
            boolean locationIsolated,
            boolean suspected,
            boolean openAlert,
            boolean overlap,
            RegistrationConditions.DayCare dayCare,
            Optional<String> note) {
        return new RegistrationConditions.Facts(
                status,
                started,
                groupOrTrip,
                active,
                max,
                statusInvalid,
                residentIsolated,
                locationIsolated,
                suspected,
                openAlert,
                overlap,
                dayCare,
                note);
    }

    private static List<String> blockers(RegistrationConditions.Facts f) {
        return RegistrationConditions.check(f).blockers().stream()
                .map(UnmetCondition::code)
                .toList();
    }

    private static List<String> warnings(RegistrationConditions.Facts f) {
        return RegistrationConditions.check(f).warnings().stream()
                .map(UnmetCondition::code)
                .toList();
    }

    @Test
    void registration_aCleanRegistrationHasNoBlockerOrWarning() {
        var result = RegistrationConditions.check(base());

        assertThat(result.blockers()).isEmpty();
        assertThat(result.warnings()).isEmpty();
    }

    @Test
    void registration_aSessionNotScheduledOrAlreadyStartedBlocks() {
        assertThat(blockers(facts(
                        "CANCELLED",
                        true,
                        false,
                        0,
                        10,
                        false,
                        false,
                        false,
                        false,
                        false,
                        false,
                        null,
                        Optional.empty())))
                .containsExactly("STATE_CHANGED");
        assertThat(blockers(facts(
                        Session.SCHEDULED,
                        true,
                        false,
                        0,
                        10,
                        false,
                        false,
                        false,
                        false,
                        false,
                        false,
                        null,
                        Optional.empty())))
                .containsExactly("SESSION_ALREADY_STARTED");
    }

    @Test
    void registration_capacityIsolationStatusAndOverlapBlock() {
        assertThat(blockers(facts(
                        Session.SCHEDULED,
                        false,
                        false,
                        10,
                        10,
                        false,
                        false,
                        false,
                        false,
                        false,
                        false,
                        null,
                        Optional.empty())))
                .containsExactly("CAPACITY_FULL");
        assertThat(blockers(facts(
                        Session.SCHEDULED,
                        false,
                        false,
                        9,
                        10,
                        false,
                        false,
                        false,
                        false,
                        false,
                        false,
                        null,
                        Optional.empty())))
                .isEmpty();
        assertThat(blockers(facts(
                        Session.SCHEDULED,
                        false,
                        false,
                        0,
                        10,
                        false,
                        true,
                        false,
                        false,
                        false,
                        false,
                        null,
                        Optional.empty())))
                .containsExactly("ISOLATION_ACTIVE");
        assertThat(blockers(facts(
                        Session.SCHEDULED,
                        false,
                        false,
                        0,
                        10,
                        false,
                        false,
                        true,
                        false,
                        false,
                        false,
                        null,
                        Optional.empty())))
                .containsExactly("ISOLATION_ACTIVE");
        assertThat(blockers(facts(
                        Session.SCHEDULED,
                        false,
                        false,
                        0,
                        10,
                        true,
                        false,
                        false,
                        false,
                        false,
                        false,
                        null,
                        Optional.empty())))
                .containsExactly("RESIDENT_STATUS_INVALID");
        assertThat(blockers(facts(
                        Session.SCHEDULED,
                        false,
                        false,
                        0,
                        10,
                        false,
                        false,
                        false,
                        false,
                        false,
                        true,
                        null,
                        Optional.empty())))
                .containsExactly("TIME_OVERLAP");
    }

    @Test
    void registration_dayCareResidentMustFitTheirArrivalSchedule() {
        var start = LocalTime.of(9, 0);
        var end = LocalTime.of(11, 0);
        java.util.function.Function<RegistrationConditions.DayCare, RegistrationConditions.Facts> with = d -> facts(
                Session.SCHEDULED, false, false, 0, 10, false, false, false, false, false, false, d, Optional.empty());

        assertThat(blockers(
                        with.apply(new RegistrationConditions.DayCare(start, end, null, LocalTime.of(16, 0), false))))
                .containsExactly("OUTSIDE_DAY_CARE_SCHEDULE");
        assertThat(blockers(
                        with.apply(new RegistrationConditions.DayCare(start, end, LocalTime.of(8, 0), null, false))))
                .containsExactly("OUTSIDE_DAY_CARE_SCHEDULE");
        assertThat(blockers(with.apply(new RegistrationConditions.DayCare(
                        start, end, LocalTime.of(9, 30), LocalTime.of(16, 0), false))))
                .containsExactly("OUTSIDE_DAY_CARE_SCHEDULE");
        assertThat(blockers(with.apply(new RegistrationConditions.DayCare(
                        start, end, LocalTime.of(8, 0), LocalTime.of(10, 0), false))))
                .containsExactly("LATE_RETURN_CONSENT_REQUIRED");
        assertThat(blockers(with.apply(
                        new RegistrationConditions.DayCare(start, end, LocalTime.of(8, 0), LocalTime.of(10, 0), true))))
                .isEmpty();
        assertThat(blockers(with.apply(new RegistrationConditions.DayCare(
                        start, end, LocalTime.of(9, 0), LocalTime.of(11, 0), false))))
                .isEmpty();
    }

    @Test
    void registration_suspectedInfectionBlocksGroupAndTripButOnlyWarnsOtherwise() {
        var group = facts(
                Session.SCHEDULED, false, true, 0, 10, false, false, false, true, false, false, null, Optional.empty());
        var single = facts(
                Session.SCHEDULED,
                false,
                false,
                0,
                10,
                false,
                false,
                false,
                true,
                false,
                false,
                null,
                Optional.empty());

        assertThat(blockers(group)).containsExactly("INFECTION_SUSPECTED");
        assertThat(warnings(group)).isEmpty();
        assertThat(blockers(single)).isEmpty();
        assertThat(warnings(single)).containsExactly("INFECTION_SUSPECTED");
    }

    @Test
    void registration_aCareNoteAndAnOpenAlertAreWarnings() {
        var noted = facts(
                Session.SCHEDULED,
                false,
                false,
                0,
                10,
                false,
                false,
                false,
                false,
                true,
                false,
                null,
                Optional.of("Đi lại khó"));
        var blank = facts(
                Session.SCHEDULED,
                false,
                false,
                0,
                10,
                false,
                false,
                false,
                false,
                false,
                false,
                null,
                Optional.of("  "));

        assertThat(warnings(noted)).containsExactly("CARE_NOTE", "OPEN_ALERT_OR_INCIDENT");
        assertThat(RegistrationConditions.check(noted).warnings().get(0).description())
                .contains("Đi lại khó");
        assertThat(warnings(blank)).isEmpty();
    }

    // ---- buổi theo mẫu ----------------------------------------------------------------------------------------------

    private static TemplateVersion weekly(List<Integer> days, LocalDate start, LocalDate end, String from, String to) {
        return new TemplateVersion(days, null, from, to, start, end, "lý do", 1);
    }

    private static TemplateVersion every(int interval, LocalDate start) {
        return new TemplateVersion(null, interval, "09:00", "10:00", start, null, "lý do", 1);
    }

    private static SessionTemplate.VersionFrom from(LocalDate effective, TemplateVersion version) {
        return new SessionTemplate.VersionFrom(effective, version);
    }

    @Test
    void template_weeklyVersionProducesTheSelectedWeekdaysInsideItsDates() {
        // 2026-12-07 là thứ hai
        var version = weekly(List.of(1, 3), LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 20), "08:00", "09:30");

        var slots = SessionTemplate.slots(
                List.of(from(LocalDate.of(2026, 12, 1), version)),
                LocalDate.of(2026, 12, 7),
                LocalDate.of(2026, 12, 24));

        // thứ hai 7 trước ngày bắt đầu, thứ tư 9, thứ hai 14, thứ tư 16, thứ hai 21 sau ngày kết thúc
        assertThat(slots).hasSize(3);
        assertThat(slots.get(0).startsAt()).isEqualTo(Instant.parse("2026-12-09T01:00:00Z"));
        assertThat(slots.get(0).endsAt()).isEqualTo(Instant.parse("2026-12-09T02:30:00Z"));
    }

    @Test
    void template_intervalVersionCountsFromTheStartDate() {
        var slots = SessionTemplate.slots(
                List.of(from(LocalDate.of(2026, 12, 1), every(3, LocalDate.of(2026, 12, 2)))),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 12));

        assertThat(slots)
                .extracting(s -> s.startsAt().toString())
                .containsExactly(
                        "2026-12-02T02:00:00Z", "2026-12-05T02:00:00Z", "2026-12-08T02:00:00Z", "2026-12-11T02:00:00Z");
    }

    @Test
    void template_aVersionWithoutWeekdaysOrAPositiveIntervalProducesNothing() {
        var noRule = new TemplateVersion(null, null, "09:00", "10:00", LocalDate.of(2026, 12, 1), null, "x", 1);
        var zero = new TemplateVersion(List.of(), 0, "09:00", "10:00", LocalDate.of(2026, 12, 1), null, "x", 1);

        assertThat(SessionTemplate.slots(
                        List.of(from(LocalDate.of(2026, 12, 1), noRule)),
                        LocalDate.of(2026, 12, 1),
                        LocalDate.of(2026, 12, 10)))
                .isEmpty();
        assertThat(SessionTemplate.slots(
                        List.of(from(LocalDate.of(2026, 12, 1), zero)),
                        LocalDate.of(2026, 12, 1),
                        LocalDate.of(2026, 12, 10)))
                .isEmpty();
    }

    @Test
    void template_eachDayUsesTheLatestVersionNotAfterThatDay() {
        var first = weekly(List.of(1, 2, 3, 4, 5, 6, 7), LocalDate.of(2026, 12, 1), null, "08:00", "09:00");
        var second = weekly(List.of(1, 2, 3, 4, 5, 6, 7), LocalDate.of(2026, 12, 1), null, "14:00", "15:00");
        // đưa vào không theo thứ tự để kiểm việc sắp theo ngày áp dụng
        var versions = List.of(from(LocalDate.of(2026, 12, 3), second), from(LocalDate.of(2026, 12, 1), first));

        var slots = SessionTemplate.slots(versions, LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 4));

        // 30/11 chưa có phiên bản nào; 1 và 2/12 dùng bản đầu; 3 và 4/12 dùng bản sau
        assertThat(slots)
                .extracting(s -> s.startsAt().toString())
                .containsExactly(
                        "2026-12-01T01:00:00Z", "2026-12-02T01:00:00Z", "2026-12-03T07:00:00Z", "2026-12-04T07:00:00Z");
        assertThat(SessionTemplate.slots(List.of(), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3)))
                .isEmpty();
    }
}
