package com.eldercare.backend.family;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.common.notification.FamilyRight;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.family.internal.right.domain.RightChangeRequest.Type;
import com.eldercare.backend.family.internal.right.domain.RightRequestCheck;
import com.eldercare.backend.family.internal.stay.domain.NightCount;
import com.eldercare.backend.family.internal.visit.domain.VisitRegistrationCheck;
import com.eldercare.backend.family.internal.visit.domain.VisitRegistrationCheck.Reason;
import com.eldercare.backend.family.internal.visit.domain.VisitSlot;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 012: bổ sung nhánh và điều kiện còn thiếu của các hàm thuần gia đình. */
class FamilyDomainBranchTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 7);
    private static final LocalTime NINE = LocalTime.of(9, 0);
    private static final LocalTime ELEVEN = LocalTime.of(11, 0);

    private static Instant at(int day, int hour) {
        return LocalDateTime.of(2026, 12, day, hour, 0)
                .atZone(BusinessTime.ZONE)
                .toInstant();
    }

    private static List<Reason> visit(
            LocalTime start, int visitors, boolean counter, boolean isolated, boolean present, Instant now) {
        return VisitRegistrationCheck.check(
                new VisitRegistrationCheck.Request(DAY, start, ELEVEN, visitors, counter),
                new VisitRegistrationCheck.Facts(
                        List.of(new VisitSlot(NINE, ELEVEN)),
                        5,
                        3,
                        3,
                        Duration.ofHours(2),
                        Duration.ofDays(7),
                        isolated,
                        present,
                        now));
    }

    @Test
    void BR_visit_slotCapacityVisitorsIsolationAndPresence() {
        var now = at(6, 9);

        assertThat(visit(NINE, 2, false, false, true, now)).isEmpty();
        assertThat(visit(LocalTime.of(10, 0), 1, false, false, true, now)).containsExactly(Reason.OUTSIDE_VISIT_SLOT);
        assertThat(visit(NINE, 4, false, true, false, now))
                .containsExactly(
                        Reason.VISIT_SLOT_FULL,
                        Reason.ISOLATION_ACTIVE,
                        Reason.RESIDENT_NOT_PRESENT,
                        Reason.TOO_MANY_VISITORS);
        assertThat(Reason.VISIT_SLOT_FULL.description()).isNotBlank();
    }

    @Test
    void BR_visit_registrationWindowIsSkippedOnlyAtCounterDuringTheSlot() {
        assertThat(visit(NINE, 1, true, false, true, at(7, 9))).isEmpty();
        assertThat(visit(NINE, 1, true, false, true, at(7, 10))).isEmpty();
        assertThat(visit(NINE, 1, false, false, true, at(7, 10))).containsExactly(Reason.OUTSIDE_REGISTRATION_WINDOW);
        assertThat(visit(NINE, 1, true, false, true, at(7, 8))).containsExactly(Reason.OUTSIDE_REGISTRATION_WINDOW);
        assertThat(visit(NINE, 1, true, false, true, at(7, 11))).containsExactly(Reason.OUTSIDE_REGISTRATION_WINDOW);
        assertThat(visit(NINE, 1, false, false, true, at(1, 9))).isEmpty();
        assertThat(visit(
                        NINE,
                        1,
                        false,
                        false,
                        true,
                        LocalDateTime.of(2026, 11, 20, 9, 0)
                                .atZone(BusinessTime.ZONE)
                                .toInstant()))
                .containsExactly(Reason.OUTSIDE_REGISTRATION_WINDOW);
    }

    @Test
    void BR_right_selfRestrictionOnlyWhenTurningOffOwnRight() {
        var right = FamilyRight.VIEW_HEALTH;

        assertThat(RightRequestCheck.selfRestriction(Type.RIGHT, right, false, true))
                .isTrue();
        assertThat(RightRequestCheck.selfRestriction(Type.SELF_RETURN, right, false, true))
                .isFalse();
        assertThat(RightRequestCheck.selfRestriction(Type.RIGHT, null, false, true))
                .isFalse();
        assertThat(RightRequestCheck.selfRestriction(Type.RIGHT, right, true, true))
                .isFalse();
        assertThat(RightRequestCheck.selfRestriction(Type.RIGHT, right, false, false))
                .isFalse();
    }

    @Test
    void BR_right_restrictionsApplyAtOnceAndRepresentativeCannotConfirmOwnRole() {
        assertThat(RightRequestCheck.appliesOnCreation(Type.RIGHT, FamilyRight.VIEW_HEALTH, false))
                .isFalse();
        assertThat(RightRequestCheck.appliesOnCreation(Type.RIGHT, FamilyRight.PICKUP_ALLOWED, false))
                .isTrue();
        assertThat(RightRequestCheck.appliesOnCreation(Type.SELF_RETURN, null, false))
                .isTrue();
        assertThat(RightRequestCheck.appliesOnCreation(Type.SELF_RETURN, null, true))
                .isFalse();
        assertThat(RightRequestCheck.mayConfirm(Type.SET_REPRESENTATIVE, 1, 1L)).isFalse();
        assertThat(RightRequestCheck.mayConfirm(Type.REMOVE_REPRESENTATIVE, 1, 2L))
                .isTrue();
        assertThat(RightRequestCheck.mayConfirm(Type.SET_REPRESENTATIVE, 1, null))
                .isTrue();
        assertThat(RightRequestCheck.mayConfirm(Type.RIGHT, 1, 1L)).isTrue();
    }

    @Test
    void BR_stay_midnightAtStartIsNotANight() {
        assertThat(NightCount.nights(at(6, 0), at(6, 20))).isEmpty();
        assertThat(NightCount.nights(at(6, 20), at(7, 0))).containsExactly(LocalDate.of(2026, 12, 6));
        assertThat(NightCount.nights(at(8, 0), at(7, 0))).isEmpty();
    }

    @Test
    void BR_right_representativeChangeDoesNotApplyOnCreation() {
        assertThat(RightRequestCheck.appliesOnCreation(Type.SET_REPRESENTATIVE, null, false))
                .isFalse();
    }
}
