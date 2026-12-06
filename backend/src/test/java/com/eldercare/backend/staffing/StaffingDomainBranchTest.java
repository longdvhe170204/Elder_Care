package com.eldercare.backend.staffing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.administration.account.api.spi.InvalidPermissionDataException;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.document.ExcelDocument;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.staffing.internal.assignment.domain.PrimaryAssigneeResolver;
import com.eldercare.backend.staffing.internal.assignment.domain.PrimaryAssigneeResolver.TargetRef;
import com.eldercare.backend.staffing.internal.assignment.domain.StaffAssignment;
import com.eldercare.backend.staffing.internal.credential.domain.CredentialValidity;
import com.eldercare.backend.staffing.internal.handover.domain.CriticalHandoverItem;
import com.eldercare.backend.staffing.internal.ratio.domain.StaffingRatioCalculator;
import com.eldercare.backend.staffing.internal.shift.domain.ContinuousShiftChain;
import com.eldercare.backend.staffing.internal.shift.domain.ContinuousShiftChain.Interval;
import com.eldercare.backend.staffing.internal.staff.domain.StaffImportData;
import com.eldercare.backend.staffing.internal.staff.domain.StaffImportRowValidator;
import com.eldercare.backend.staffing.internal.swap.domain.SwapRules;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 011: bổ sung nhánh và điều kiện còn thiếu của các hàm thuần nhân sự và ca. */
class StaffingDomainBranchTest {

    private static Instant at(int day, int hour) {
        return LocalDateTime.of(2026, 12, day, hour, 0)
                .atZone(BusinessTime.ZONE)
                .toInstant();
    }

    private static List<String> importErrors(String... cells) {
        var bytes = StaffImportIT.file(List.of(Arrays.asList(cells)));
        var errors = new ArrayList<StaffImportData.Error>();
        StaffImportRowValidator.validate(
                ExcelDocument.read(bytes, StaffImportIT.HEADERS, 5).getFirst(), errors);
        return errors.stream().map(e -> e.column()).sorted().toList();
    }

    @Test
    void FR_001b_everyMissingRequiredCellIsReported() {
        assertThat(importErrors(null, null, null, null, "Lão khoa", null, null))
                .containsExactly("fullName", "phoneNumber", "position", "startDate");
    }

    @Test
    void FR_001b_wellFormedEmailAndFormattedPhoneAreAccepted() {
        assertThat(importErrors("An", "Điều dưỡng", "090 123-45.67", "25/10/2026", null, "an@example.com", "Y tế"))
                .isEmpty();
        assertThat(importErrors("An", "Điều dưỡng", "0901234567", "25/10/2026", null, "sai", "Y tế"))
                .containsExactly("email");
    }

    private static StaffingRatioCalculator.Member member(long id, Role role, boolean absent, boolean leave) {
        return new StaffingRatioCalculator.Member(id, Set.of(role), absent, leave);
    }

    private static StaffingRatioCalculator.Result ratio(
            List<StaffingRatioCalculator.Resident> residents,
            List<StaffingRatioCalculator.Member> members,
            String threshold) {
        return StaffingRatioCalculator.calculate(
                residents,
                members,
                Map.of(CareLevel.BASIC, BigDecimal.ONE, CareLevel.SPECIAL, BigDecimal.ZERO),
                threshold == null ? null : new BigDecimal(threshold));
    }

    @Test
    void BR_ratio_thresholdAndCareLevelWeightMustBePositive() {
        var special = List.of(new StaffingRatioCalculator.Resident(1, CareLevel.SPECIAL));
        var regular = List.of(new StaffingRatioCalculator.Resident(1, CareLevel.REGULAR));

        assertThatThrownBy(() -> ratio(List.of(), List.of(), null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ratio(List.of(), List.of(), "0")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ratio(special, List.of(), "5")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ratio(regular, List.of(), "5")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void BR_ratio_onlyPresentCareStaffAreCounted() {
        var residents = List.of(
                new StaffingRatioCalculator.Resident(1, CareLevel.BASIC),
                new StaffingRatioCalculator.Resident(1, CareLevel.BASIC),
                new StaffingRatioCalculator.Resident(2, CareLevel.BASIC));
        var members = List.of(
                member(1, Role.NURSING_STAFF, false, false),
                member(2, Role.CAREGIVER, true, false),
                member(3, Role.CAREGIVER, false, true),
                member(4, Role.KITCHEN_STAFF, false, false));

        var met = ratio(residents, members, "2");

        assertThat(met.staffCount()).isEqualTo(1);
        assertThat(met.totalWeight()).isEqualByComparingTo("2");
        assertThat(met.meetsThreshold()).isTrue();
        assertThat(ratio(residents, members, "1").meetsThreshold()).isFalse();
    }

    @Test
    void BR_ratio_withoutStaffMeetsThresholdOnlyWhenNobodyNeedsCare() {
        assertThat(ratio(List.of(), List.of(), "5").meetsThreshold()).isTrue();
        var alone = ratio(List.of(new StaffingRatioCalculator.Resident(1, CareLevel.BASIC)), List.of(), "5");

        assertThat(alone.meetsThreshold()).isFalse();
        assertThat(alone.ratio()).isNull();
    }

    @Test
    void BR_continuousShift_countsOnlyTheChainContainingTheCandidate() {
        var early = new Interval(at(6, 6), at(6, 14));
        var inside = new Interval(at(6, 8), at(6, 10));
        var later = new Interval(at(7, 6), at(7, 9));

        assertThat(ContinuousShiftChain.duration(List.of(early, later), inside)).isEqualTo(Duration.ofHours(8));
        assertThat(ContinuousShiftChain.duration(List.of(early), later)).isEqualTo(Duration.ofHours(3));
        assertThatThrownBy(() -> new Interval(null, at(6, 6))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Interval(at(6, 6), null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Interval(at(6, 6), at(6, 6))).isInstanceOf(IllegalArgumentException.class);
    }

    private static final BusinessTime TIME = new BusinessTime(Clock.systemUTC());
    private static final LocalDate ISSUED = LocalDate.of(2026, 1, 1);
    private static final LocalDate EXPIRES = LocalDate.of(2026, 12, 6);

    private static CredentialValidity.Status status(LocalDate expiry, LocalDate revoked, Instant at) {
        return CredentialValidity.status(ISSUED, expiry, revoked, false, at, TIME);
    }

    @Test
    void BR_credential_statusByRevocationIssueAndExpiryDate() {
        var now = at(6, 12);

        assertThat(status(null, LocalDate.of(2026, 12, 7), now)).isEqualTo(CredentialValidity.Status.VALID);
        assertThat(status(null, LocalDate.of(2026, 12, 6), now)).isEqualTo(CredentialValidity.Status.REVOKED);
        assertThat(status(EXPIRES, null, now)).isEqualTo(CredentialValidity.Status.VALID);
        assertThat(status(EXPIRES, null, at(7, 0))).isEqualTo(CredentialValidity.Status.EXPIRED);
        assertThat(CredentialValidity.status(EXPIRES, null, null, false, at(5, 12), TIME))
                .isEqualTo(CredentialValidity.Status.NOT_YET_ISSUED);
    }

    @Test
    void BR_credential_mustBeValidAtBothEndsOfThePeriod() {
        assertThat(CredentialValidity.covers(ISSUED, EXPIRES, null, false, at(6, 1), at(6, 2), TIME))
                .isTrue();
        assertThat(CredentialValidity.covers(ISSUED, EXPIRES, null, false, at(6, 2), at(6, 1), TIME))
                .isFalse();
        assertThat(CredentialValidity.covers(ISSUED, EXPIRES, null, false, at(6, 1), at(7, 1), TIME))
                .isFalse();
        assertThat(CredentialValidity.covers(ISSUED, EXPIRES, null, false, at(7, 1), at(7, 2), TIME))
                .isFalse();
    }

    private static StaffAssignment assignment(long id, String targetType, Long taskType) {
        return new StaffAssignment(
                id,
                1,
                id,
                targetType,
                1,
                taskType,
                Role.CAREGIVER,
                "PRIMARY",
                false,
                at(6, 0),
                at(7, 0),
                "PUBLISHED",
                null,
                "MANUAL",
                0);
    }

    private static final Set<TargetRef> POSITION = Set.of(
            new TargetRef("RESIDENT", 1),
            new TargetRef("ROOM", 1),
            new TargetRef("FLOOR", 1),
            new TargetRef("AREA", 1),
            new TargetRef("OTHER", 1));

    private static long resolved(Long taskType, StaffAssignment... rows) {
        return PrimaryAssigneeResolver.resolve(List.of(rows), POSITION, Role.CAREGIVER, taskType, at(6, 12))
                .map(StaffAssignment::id)
                .orElse(0L);
    }

    @Test
    void BR_primaryAssignee_mostSpecificTargetWins() {
        var other = assignment(1, "OTHER", null);
        var area = assignment(2, "AREA", null);
        var room = assignment(3, "ROOM", null);
        var resident = assignment(4, "RESIDENT", null);

        assertThat(resolved(null, other, area)).isEqualTo(2);
        assertThat(resolved(null, area, room)).isEqualTo(3);
        assertThat(resolved(null, room, resident, other)).isEqualTo(4);
        assertThat(resolved(null, assignment(5, "FLOOR", null))).isEqualTo(5);
        assertThat(resolved(9L, resident, assignment(6, "RESIDENT", 9L))).isEqualTo(6);
        assertThat(resolved(8L, assignment(6, "RESIDENT", 9L))).isZero();
    }

    @Test
    void BR_primaryAssignee_twoEquallySpecificRowsAreAnError() {
        assertThatThrownBy(() -> resolved(null, assignment(1, "ROOM", null), assignment(2, "ROOM", null)))
                .isInstanceOf(InvalidPermissionDataException.class);
    }

    @Test
    void BR_handover_itemsThatNeedANote() {
        assertThat(CriticalHandoverItem.requiresNote("ALERT", null, "CRITICAL")).isTrue();
        assertThat(CriticalHandoverItem.requiresNote("INCIDENT", null, "LOW")).isFalse();
        assertThat(CriticalHandoverItem.requiresNote("INCIDENT", null, null)).isFalse();
        assertThat(CriticalHandoverItem.requiresNote("DOSE", "MISSED", null)).isTrue();
        assertThat(CriticalHandoverItem.requiresNote("DOSE", "GIVEN", null)).isFalse();
        assertThat(CriticalHandoverItem.requiresNote("DOSE", null, null)).isFalse();
        assertThat(CriticalHandoverItem.requiresNote("TASK", "OVERDUE", "MANDATORY"))
                .isTrue();
        assertThat(CriticalHandoverItem.requiresNote("TASK", "OVERDUE", "NORMAL"))
                .isFalse();
        assertThat(CriticalHandoverItem.requiresNote("TASK", "DUE", "MANDATORY"))
                .isFalse();
        assertThat(CriticalHandoverItem.requiresNote("OTHER", "MISSED", "CRITICAL"))
                .isFalse();
    }

    @Test
    void BR_swap_overlapAndHoursInsideTheMonth() {
        var morning = new Interval(at(6, 6), at(6, 14));
        var evening = new Interval(at(6, 14), at(6, 22));
        var november = new Interval(
                LocalDateTime.of(2026, 11, 1, 6, 0).atZone(BusinessTime.ZONE).toInstant(),
                LocalDateTime.of(2026, 11, 1, 14, 0).atZone(BusinessTime.ZONE).toInstant());
        var acrossMonthStart = new Interval(
                LocalDateTime.of(2026, 11, 30, 22, 0).atZone(BusinessTime.ZONE).toInstant(), at(1, 6));

        assertThat(SwapRules.overlaps(morning, evening)).isFalse();
        assertThat(SwapRules.overlaps(evening, morning)).isFalse();
        assertThat(SwapRules.hoursInMonth(List.of(morning, november, acrossMonthStart), YearMonth.of(2026, 12)))
                .isEqualTo(Duration.ofHours(14));
    }

    @Test
    void BR_primaryAssignee_onlyPrimaryRowsOfTheRequestedRoleCount() {
        var primary = assignment(1, "ROOM", null);
        var support = new StaffAssignment(
                2,
                1,
                2,
                "ROOM",
                1,
                null,
                Role.CAREGIVER,
                "SUPPORT",
                false,
                at(6, 0),
                at(7, 0),
                "PUBLISHED",
                null,
                "MANUAL",
                0);
        var nurse = new StaffAssignment(
                3,
                1,
                3,
                "ROOM",
                1,
                null,
                Role.NURSING_STAFF,
                "PRIMARY",
                false,
                at(6, 0),
                at(7, 0),
                "PUBLISHED",
                null,
                "MANUAL",
                0);

        assertThat(resolved(null, primary, support, nurse)).isEqualTo(1);
    }

    @Test
    void BR_credential_replacedCredentialIsNeverValid() {
        assertThat(CredentialValidity.status(ISSUED, null, null, true, at(6, 12), TIME))
                .isEqualTo(CredentialValidity.Status.REPLACED);
    }

    private static byte[] dateColumnFile(List<Object> cells) {
        var excel = new ExcelDocument();
        excel.sheet("NhanVien")
                .table(
                        StaffImportIT.HEADERS.stream()
                                .map(h -> new ExcelDocument.Column(
                                        h,
                                        h.equals("Ngày bắt đầu làm việc")
                                                ? ExcelDocument.Format.DATE
                                                : ExcelDocument.Format.TEXT))
                                .toList(),
                        List.of(cells));
        return excel.toBytes();
    }

    @Test
    void FR_001b_excelDateCellIsAccepted() {
        List<Object> cells =
                Arrays.asList("An", "Điều dưỡng", "0901234567", LocalDate.of(2026, 10, 25), null, null, "Y tế");
        var errors = new ArrayList<StaffImportData.Error>();

        var row = StaffImportRowValidator.validate(
                ExcelDocument.read(dateColumnFile(cells), StaffImportIT.HEADERS, 5)
                        .getFirst(),
                errors);

        assertThat(errors).isEmpty();
        assertThat(row.startDate()).isEqualTo(LocalDate.of(2026, 10, 25));
    }
}
