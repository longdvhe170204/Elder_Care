package com.eldercare.backend.staffing;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.staffing.internal.assignment.domain.StaffAssignment;
import com.eldercare.backend.staffing.internal.credential.domain.CredentialInput;
import com.eldercare.backend.staffing.internal.shift.domain.ContinuousShiftChain;
import com.eldercare.backend.staffing.internal.shift.domain.ContinuousShiftChain.Interval;
import com.eldercare.backend.staffing.internal.shift.domain.ShiftInput;
import com.eldercare.backend.staffing.internal.staff.domain.StaffPositions;
import com.eldercare.backend.staffing.internal.swap.domain.LeaveDetail;
import com.eldercare.backend.staffing.internal.swap.domain.LeaveInput;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** FR-005, FR-014, FR-028 (009): các nhánh còn lại của lớp domain module Nhân sự và ca trực. */
class StaffingRemainingDomainBranchTest {
    private static final Instant T0 = Instant.parse("2026-11-04T00:00:00Z");

    private static Instant hour(int h) {
        return T0.plusSeconds(h * 3600L);
    }

    // ---- StaffAssignment
    // ----------------------------------------------------------------------------------------------

    private static StaffAssignment assignment(String status, Instant actualEndAt) {
        return new StaffAssignment(
                1L,
                2L,
                3L,
                "AREA",
                4L,
                null,
                Role.CAREGIVER,
                "REGULAR",
                false,
                hour(8),
                hour(16),
                status,
                actualEndAt,
                "SHIFT",
                1L);
    }

    @Test
    void effectiveEnd_isTheEarlierOfTheActualAndPlannedEnd() {
        assertThat(assignment("ACTIVE", null).effectiveEnd()).isEqualTo(hour(16));
        assertThat(assignment("ACTIVE", hour(12)).effectiveEnd()).isEqualTo(hour(12));
        assertThat(assignment("ACTIVE", hour(18)).effectiveEnd()).isEqualTo(hour(16));
    }

    @Test
    void activeAt_aDraftOrCancelledAssignmentIsNeverActive() {
        assertThat(assignment("DRAFT", null).activeAt(hour(10))).isFalse();
        assertThat(assignment("CANCELLED", null).activeAt(hour(10))).isFalse();
        assertThat(assignment("ACTIVE", null).activeAt(hour(10))).isTrue();
    }

    @Test
    void activeAt_theAssignmentCoversFromItsStartUntilItsEffectiveEnd() {
        var ended = assignment("ACTIVE", hour(12));

        assertThat(ended.activeAt(hour(7))).isFalse();
        assertThat(ended.activeAt(hour(8))).isTrue();
        assertThat(ended.activeAt(hour(11))).isTrue();
        assertThat(ended.activeAt(hour(12))).isFalse();
    }

    // ---- ContinuousShiftChain -------------------------------------------------------------------------------------

    @Test
    void duration_aCandidateInsideAnEarlierChainIsMeasuredWithThatChain() {
        var existing = List.of(new Interval(hour(8), hour(12)), new Interval(hour(14), hour(18)));

        assertThat(ContinuousShiftChain.duration(existing, new Interval(hour(9), hour(10))))
                .isEqualTo(Duration.ofHours(4));
    }

    @Test
    void duration_aCandidateInALaterChainIsMeasuredWithThatChain() {
        var existing = List.of(new Interval(hour(8), hour(9)), new Interval(hour(10), hour(11)));

        assertThat(ContinuousShiftChain.duration(existing, new Interval(hour(10), hour(12))))
                .isEqualTo(Duration.ofHours(2));
    }

    @Test
    void duration_touchingOrOverlappingShiftsFormOneChain() {
        var existing = List.of(new Interval(hour(8), hour(12)));

        assertThat(ContinuousShiftChain.duration(existing, new Interval(hour(12), hour(16))))
                .isEqualTo(Duration.ofHours(8));
        assertThat(ContinuousShiftChain.duration(existing, new Interval(hour(10), hour(11))))
                .isEqualTo(Duration.ofHours(4));
    }

    // ---- StaffPositions
    // ----------------------------------------------------------------------------------------------

    @Test
    void role_aVietnameseTitleOrAStaffRoleNameMapsToTheRole() {
        assertThat(StaffPositions.role(" Điều dưỡng ")).contains(Role.NURSING_STAFF);
        assertThat(StaffPositions.role("CAREGIVER")).contains(Role.CAREGIVER);
    }

    @Test
    void role_aRoleThatIsNotAStaffRoleOrAnUnknownTextGivesNothing() {
        assertThat(StaffPositions.role("FAMILY_MEMBER")).isEmpty();
        assertThat(StaffPositions.role("RESIDENT")).isEmpty();
        assertThat(StaffPositions.role("phi công")).isEmpty();
        assertThat(StaffPositions.role(null)).isEmpty();
    }

    // ---- LeaveDetail, LeaveInput, ShiftInput, CredentialInput ------------------------------------------------------

    private static LeaveDetail leave(Long approver, boolean selfApproved) {
        return new LeaveDetail(
                1L,
                LeaveDetail.LeaveKind.BY_DAY,
                2L,
                "AREA",
                3L,
                4L,
                false,
                "ốm",
                List.of(),
                approver,
                selfApproved,
                null,
                null);
    }

    @Test
    void withItems_keepsTheEarlierApproverUnlessANewOneIsGiven() {
        assertThat(leave(7L, false).withItems(List.of(), null, false).approverAccountId())
                .isEqualTo(7L);
        assertThat(leave(7L, false).withItems(List.of(), 9L, false).approverAccountId())
                .isEqualTo(9L);
        assertThat(leave(null, false).withItems(List.of(), null, false).approverAccountId())
                .isNull();
    }

    @Test
    void withItems_selfApprovalOnceSetStaysSet() {
        assertThat(leave(null, false).withItems(List.of(), null, false).selfApproved())
                .isFalse();
        assertThat(leave(null, false).withItems(List.of(), null, true).selfApproved())
                .isTrue();
        assertThat(leave(null, true).withItems(List.of(), null, false).selfApproved())
                .isTrue();
    }

    @Test
    void inputsWithoutListsOrSetsHaveEmptyOnes() {
        var leaveInput = new LeaveInput(LeaveDetail.LeaveKind.BY_DAY, 1L, null, null, null, null, "AREA", 2L, null);
        var shift = new ShiftInput(1L, null, hour(8), hour(16), null, null, false, null);
        var credential = new CredentialInput(1L, "N1", "Sở", null, null, null, null);

        assertThat(leaveInput.shiftIds()).isEmpty();
        assertThat(leaveInput.dates()).isEmpty();
        assertThat(shift.staff()).isEmpty();
        assertThat(credential.practiceScopes()).isEmpty();
        assertThat(new LeaveInput(LeaveDetail.LeaveKind.BY_SHIFT, 1L, List.of(5L), null, null, null, "AREA", 2L, null)
                        .shiftIds())
                .containsExactly(5L);
    }
}
