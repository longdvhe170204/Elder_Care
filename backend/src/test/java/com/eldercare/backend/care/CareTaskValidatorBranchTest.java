package com.eldercare.backend.care;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import com.eldercare.backend.administration.shared.api.dto.CatalogItem;
import com.eldercare.backend.care.api.DayCareAttendanceApi;
import com.eldercare.backend.care.api.dto.AttendanceStatus;
import com.eldercare.backend.care.api.dto.AttendanceView;
import com.eldercare.backend.care.api.dto.CarePlanItemView;
import com.eldercare.backend.care.api.dto.CarePlanStatus;
import com.eldercare.backend.care.api.dto.CarePlanView;
import com.eldercare.backend.care.api.dto.Importance;
import com.eldercare.backend.care.api.dto.ResultType;
import com.eldercare.backend.care.api.dto.TaskStatus;
import com.eldercare.backend.care.api.spi.ShiftStaffPort;
import com.eldercare.backend.care.api.spi.TaskSourcePort;
import com.eldercare.backend.care.api.spi.TaskSourcePort.SourceType;
import com.eldercare.backend.care.api.spi.TaskSourcePort.SourceValidation;
import com.eldercare.backend.care.internal.careplan.service.CarePlanQueries;
import com.eldercare.backend.care.internal.catalog.domain.CareCatalogKinds;
import com.eldercare.backend.care.internal.catalog.domain.TaskTypeAttributes;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.task.domain.CareTaskDraft;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.care.internal.task.service.CareTaskValidator;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.CatalogStatus;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.ResidentStatusApi;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import com.eldercare.backend.resident.api.dto.StatusPeriod;
import com.eldercare.backend.resident.api.spi.ContractApi;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** FR-017 (005): các nhánh của đường kiểm dùng chung cho lập lô và phát sinh công việc chăm sóc. */
class CareTaskValidatorBranchTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 1);

    private final Instant now = Instant.parse("2026-11-01T01:00:00Z");
    private final Instant at = now.plusSeconds(1800);
    private final ShiftStaffPort.ShiftView shift =
            new ShiftStaffPort.ShiftView(5, 3, now, now.plusSeconds(14400), true);

    private CareCatalogStore catalogs;
    private ResidentApi residents;
    private ResidentStatusApi statuses;
    private ShiftStaffPort staff;
    private TaskSourcePort source;
    private CarePlanQueries plans;
    private CareTaskStore tasks;
    private ParameterApi parameters;
    private ContractApi contract;
    private DayCareAttendanceApi attendance;
    private ObjectProvider<ContractApi> contractProvider;
    private ObjectProvider<DayCareAttendanceApi> attendanceProvider;
    private ObjectProvider<ShiftStaffPort> staffingProvider;
    private CareTaskValidator validator;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        catalogs = mock(CareCatalogStore.class);
        residents = mock(ResidentApi.class);
        statuses = mock(ResidentStatusApi.class);
        staff = mock(ShiftStaffPort.class);
        source = mock(TaskSourcePort.class);
        plans = mock(CarePlanQueries.class);
        tasks = mock(CareTaskStore.class);
        parameters = mock(ParameterApi.class);
        contract = mock(ContractApi.class);
        attendance = mock(DayCareAttendanceApi.class);
        contractProvider = (ObjectProvider<ContractApi>) mock(ObjectProvider.class);
        attendanceProvider = (ObjectProvider<DayCareAttendanceApi>) mock(ObjectProvider.class);
        staffingProvider = (ObjectProvider<ShiftStaffPort>) mock(ObjectProvider.class);
        when(contractProvider.getIfAvailable()).thenReturn(contract);
        when(attendanceProvider.getIfAvailable()).thenReturn(attendance);
        when(staffingProvider.getIfAvailable()).thenReturn(staff);

        type(9, "OTHER", Role.CAREGIVER, "NORMAL", 15, 15, CatalogStatus.ACTIVE);
        when(residents.status(77)).thenReturn(ResidentStatus.IN_RESIDENCE);
        when(contract.currentResidenceType(77, DATE)).thenReturn(Optional.of(ResidenceType.LONG_TERM_RESIDENTIAL));
        when(staff.assignments(77, 5))
                .thenReturn(List.of(new ShiftStaffPort.CareAssignmentView(22, Role.CAREGIVER, true)));
        when(staff.onShift(anyLong(), any())).thenReturn(true);
        when(staff.qualified(anyLong(), anySet(), any())).thenReturn(true);
        when(source.managedTypes()).thenReturn(Set.of(SourceType.MEAL, SourceType.MEASUREMENT));
        when(source.validate(any(), anyLong(), anyLong(), any()))
                .thenReturn(new SourceValidation(true, true, true, false));
        validator = newValidator(List.of(source));
    }

    private CareTaskValidator newValidator(List<TaskSourcePort> sources) {
        return new CareTaskValidator(
                catalogs,
                residents,
                contractProvider,
                attendanceProvider,
                staffingProvider,
                sources,
                plans,
                tasks,
                parameters,
                statuses);
    }

    private void type(
            long id, String group, Role role, String importance, Integer before, Integer after, CatalogStatus status) {
        var attributes = new TaskTypeAttributes(
                group,
                false,
                "PERFORMED",
                role,
                importance,
                before,
                after,
                false,
                null,
                null,
                null,
                Set.of(),
                null,
                null,
                null);
        when(catalogs.require(CareCatalogKinds.TASK_TYPES, id))
                .thenReturn(new CatalogItem<>(id, null, "Loại " + id, null, 0, status, attributes, null, null, 0));
    }

    /** Bản nháp có thể đổi từng trường; mặc định là một việc hợp lệ của người cao tuổi 77. */
    private final class Draft {
        Long resident = 77L;
        String locationType;
        Long locationId;
        long type = 9;
        SourceType basis = SourceType.MEAL;
        Long basisId = 90L;
        String content = "Nội dung kiểm thử";
        Instant planned = at;
        Integer before = 15;
        Integer after = 15;
        Importance importance = Importance.NORMAL;
        Long performer = 22L;
        boolean shared;

        CareTaskDraft build() {
            return new CareTaskDraft(
                    resident,
                    locationType,
                    locationId,
                    type,
                    basis,
                    basisId,
                    content,
                    planned,
                    before,
                    after,
                    importance,
                    performer,
                    shared);
        }
    }

    private List<String> codes(Draft d) {
        return validator.validate(d.build(), shift, now, 1, null).codes();
    }

    // ---- căn cứ, ca, danh mục ---------------------------------------------------------------------------------

    @Test
    void validate_reworkNeedsAnOriginalTask() {
        var d = new Draft();
        d.basis = SourceType.REWORK;
        d.shared = true;
        d.performer = null;

        assertThat(validator.validate(d.build(), shift, now, 1, null).codes()).contains("INVALID_BASIS");
        assertThat(validator.validate(d.build(), shift, now, 1, 4L).codes()).doesNotContain("INVALID_BASIS");
    }

    @Test
    void validate_withoutAStaffingSourceTheCallFailsWithServiceUnavailable() {
        when(staffingProvider.getIfAvailable()).thenReturn(null);

        assertThatThrownBy(() -> codes(new Draft()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Chưa có nguồn ca");
    }

    @Test
    void validate_aTimeOutsideThePublishedShiftIsRejected() {
        var before = new Draft();
        before.planned = now.minusSeconds(60);
        var atEnd = new Draft();
        atEnd.planned = shift.endsAt();
        var lastSecond = new Draft();
        lastSecond.planned = shift.endsAt().minusSeconds(1);
        var inside = new Draft();
        inside.planned = shift.startsAt();

        assertThat(codes(before)).contains("OUTSIDE_SHIFT");
        assertThat(codes(atEnd)).contains("OUTSIDE_SHIFT");
        assertThat(codes(lastSecond)).doesNotContain("OUTSIDE_SHIFT");
        assertThat(codes(inside)).doesNotContain("OUTSIDE_SHIFT");

        var unpublished = new ShiftStaffPort.ShiftView(5, 3, now, now.plusSeconds(14400), false);
        assertThat(validator
                        .validate(new Draft().build(), unpublished, now, 1, null)
                        .codes())
                .contains("OUTSIDE_SHIFT");
    }

    @Test
    void validate_anInactiveTaskTypeAndAMedicationTypeAreRejected() {
        type(10, "OTHER", Role.CAREGIVER, "NORMAL", 15, 15, CatalogStatus.INACTIVE);
        type(11, "MEDICATION", Role.CAREGIVER, "NORMAL", 15, 15, CatalogStatus.ACTIVE);
        var inactive = new Draft();
        inactive.type = 10;
        var medication = new Draft();
        medication.type = 11;

        assertThat(codes(inactive)).contains("INVALID_BASIS");
        assertThat(codes(medication)).contains("MEDICATION_IS_NOT_A_TASK");
        assertThat(codes(new Draft())).isEmpty();
    }

    @Test
    void validate_aResidentIsRequiredUnlessTheTaskIsShiftLevel() {
        var d = new Draft();
        d.resident = null;
        d.basis = SourceType.AD_HOC;
        d.performer = null;

        assertThat(codes(d)).contains("INVALID_BASIS");
    }

    // ---- người cao tuổi ------------------------------------------------------------------------------------------

    @Test
    void validate_absentResidentStatusesAreRejectedAndOthersAreNotStaying() {
        for (var absent : List.of(
                ResidentStatus.TEMPORARILY_ABSENT, ResidentStatus.OFF_SITE_ACTIVITY, ResidentStatus.HOSPITALIZED)) {
            when(residents.status(77)).thenReturn(absent);
            assertThat(codes(new Draft())).contains("RESIDENT_ABSENT").doesNotContain("RESIDENT_NOT_STAYING");
        }
        when(residents.status(77)).thenReturn(ResidentStatus.RESIDENCY_ENDED);
        assertThat(codes(new Draft())).contains("RESIDENT_NOT_STAYING").doesNotContain("RESIDENT_ABSENT");
    }

    @Test
    void validate_aPastTimeInsideAnAbsencePeriodIsAbsent() {
        var past = new Draft();
        past.planned = now.minusSeconds(600);
        when(statuses.statusPeriods(anyLong(), anySet(), any(), any()))
                .thenReturn(List.of(
                        new StatusPeriod(ResidentStatus.HOSPITALIZED, now.minusSeconds(3600), Optional.empty())));

        assertThat(codes(past)).contains("RESIDENT_ABSENT");

        when(statuses.statusPeriods(anyLong(), anySet(), any(), any())).thenReturn(List.of());
        assertThat(codes(past)).doesNotContain("RESIDENT_ABSENT");

        // thời điểm chưa tới thì không tra lịch sử vắng mặt
        when(statuses.statusPeriods(anyLong(), anySet(), any(), any()))
                .thenReturn(List.of(
                        new StatusPeriod(ResidentStatus.HOSPITALIZED, now.minusSeconds(3600), Optional.empty())));
        assertThat(codes(new Draft())).doesNotContain("RESIDENT_ABSENT");
    }

    @Test
    void validate_aMissingContractSourceFailsAndAnUnknownResidenceTypeIsInvalid() {
        when(contract.currentResidenceType(77, DATE)).thenReturn(Optional.empty());
        assertThat(codes(new Draft())).contains("INVALID_BASIS");

        when(contractProvider.getIfAvailable()).thenReturn(null);
        assertThatThrownBy(() -> codes(new Draft()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("hợp đồng");
    }

    private AttendanceView presence(
            AttendanceStatus status, Optional<Instant> arrived, Optional<LocalTime> currentExpectedReturn) {
        return new AttendanceView(
                1,
                77,
                DATE,
                status,
                Optional.empty(),
                Optional.empty(),
                currentExpectedReturn,
                arrived,
                Optional.empty(),
                false);
    }

    @Test
    void validate_aDayCareResidentMustBePresentAndTheTimeInsideTheSession() {
        when(contract.currentResidenceType(77, DATE)).thenReturn(Optional.of(ResidenceType.DAY_CARE));
        var arrived = Optional.of(Instant.parse("2026-11-01T01:10:00Z"));
        var returnAt = Optional.of(LocalTime.of(12, 0));

        when(attendance.onDate(77, DATE)).thenReturn(Optional.empty());
        assertThat(codes(new Draft())).contains("DAY_CARE_NOT_PRESENT");

        when(attendance.onDate(77, DATE)).thenReturn(Optional.of(presence(AttendanceStatus.LEFT, arrived, returnAt)));
        assertThat(codes(new Draft())).contains("DAY_CARE_NOT_PRESENT");

        when(attendance.onDate(77, DATE))
                .thenReturn(Optional.of(presence(AttendanceStatus.PRESENT, Optional.empty(), returnAt)));
        assertThat(codes(new Draft())).contains("DAY_CARE_NOT_PRESENT");

        when(attendance.onDate(77, DATE))
                .thenReturn(Optional.of(presence(AttendanceStatus.PRESENT, arrived, Optional.empty())));
        assertThat(codes(new Draft())).contains("DAY_CARE_NOT_PRESENT");

        // đến lúc 08:10 (giờ Việt Nam) nhưng việc dự kiến 08:05
        var early = new Draft();
        early.planned = now.plusSeconds(300);
        when(attendance.onDate(77, DATE))
                .thenReturn(Optional.of(presence(AttendanceStatus.PRESENT, arrived, returnAt)));
        assertThat(codes(early)).contains("DAY_CARE_NOT_PRESENT");

        // sau giờ về dự kiến 08:20
        when(attendance.onDate(77, DATE))
                .thenReturn(Optional.of(presence(AttendanceStatus.PRESENT, arrived, Optional.of(LocalTime.of(8, 20)))));
        assertThat(codes(new Draft())).contains("DAY_CARE_NOT_PRESENT");

        when(attendance.onDate(77, DATE))
                .thenReturn(Optional.of(presence(AttendanceStatus.PRESENT, arrived, returnAt)));
        assertThat(codes(new Draft())).doesNotContain("DAY_CARE_NOT_PRESENT");
    }

    @Test
    void validate_aDayCareResidentWithoutAnAttendanceSourceIsNotPresent() {
        when(contract.currentResidenceType(77, DATE)).thenReturn(Optional.of(ResidenceType.DAY_CARE));
        when(attendanceProvider.getIfAvailable()).thenReturn(null);

        assertThat(codes(new Draft())).contains("DAY_CARE_NOT_PRESENT");
    }

    // ---- căn cứ là mục kế hoạch chăm sóc ------------------------------------------------------------------------

    private CarePlanItemView item(
            long id,
            long taskTypeId,
            String frequency,
            Optional<LocalTime> startsAt,
            List<LocalTime> times,
            int before,
            int after,
            Importance importance) {
        return new CarePlanItemView(
                id,
                taskTypeId,
                "Nội dung của kế hoạch",
                frequency,
                Optional.empty(),
                Optional.empty(),
                startsAt,
                times,
                Optional.empty(),
                before,
                after,
                Role.CAREGIVER,
                ResultType.EATING,
                importance,
                true,
                Optional.empty());
    }

    private CarePlanItemView timedItem() {
        return item(500, 9, "TIMES_PER_DAY", Optional.empty(), List.of(LocalTime.of(8, 30)), 15, 15, Importance.NORMAL);
    }

    private void plan(CarePlanItemView... items) {
        when(plans.effectiveOn(77, DATE))
                .thenReturn(Optional.of(
                        new CarePlanView(88, 77, 1, CarePlanStatus.EFFECTIVE, DATE, Optional.empty(), List.of(items))));
    }

    private Draft planDraft() {
        var d = new Draft();
        d.basis = SourceType.CARE_PLAN_ITEM;
        d.basisId = 500L;
        return d;
    }

    @Test
    void validate_aMatchingPlanItemFreezesThePlanSnapshot() {
        plan(timedItem());

        var result = validator.validate(planDraft().build(), shift, now, 1, null);

        assertThat(result.codes()).isEmpty();
        assertThat(result.task().planId()).isEqualTo(88L);
        assertThat(result.task().data().content()).isEqualTo("Nội dung của kế hoạch");
        assertThat(result.task().data().resultType()).isEqualTo("EATING");
        assertThat(result.task().data().billable()).isTrue();
    }

    @Test
    void validate_aPlanItemThatIsMissingOrDifferentIsAMismatch() {
        // không có kế hoạch hiệu lực
        when(plans.effectiveOn(77, DATE)).thenReturn(Optional.empty());
        assertThat(codes(planDraft())).contains("PLAN_ITEM_MISMATCH");

        // kế hoạch không có mục này
        plan(item(999, 9, "TIMES_PER_DAY", Optional.empty(), List.of(LocalTime.of(8, 30)), 15, 15, Importance.NORMAL));
        assertThat(codes(planDraft())).contains("PLAN_ITEM_MISMATCH");

        // khác loại công việc
        plan(item(500, 8, "TIMES_PER_DAY", Optional.empty(), List.of(LocalTime.of(8, 30)), 15, 15, Importance.NORMAL));
        assertThat(codes(planDraft())).contains("PLAN_ITEM_MISMATCH");

        // khác mức quan trọng
        plan(item(
                500, 9, "TIMES_PER_DAY", Optional.empty(), List.of(LocalTime.of(8, 30)), 15, 15, Importance.MANDATORY));
        assertThat(codes(planDraft())).contains("PLAN_ITEM_MISMATCH");

        // giờ dự kiến không nằm trong các giờ của mục
        plan(timedItem());
        var other = planDraft();
        other.planned = at.plusSeconds(1800);
        assertThat(codes(other)).contains("PLAN_ITEM_MISMATCH");
    }

    @Test
    void validate_aDraftWindowThatDiffersFromThePlanItemIsAMismatch() {
        plan(timedItem());
        var before = planDraft();
        before.before = 20;
        var after = planDraft();
        after.after = 5;
        var unspecified = planDraft();
        unspecified.before = null;
        unspecified.after = null;

        assertThat(codes(before)).contains("PLAN_ITEM_MISMATCH");
        assertThat(codes(after)).contains("PLAN_ITEM_MISMATCH");
        assertThat(codes(unspecified)).isEmpty();
    }

    @Test
    void validate_aPlanItemWithoutTimesOrOncePerShiftTakesTheWholeShiftAsWindow() {
        plan(item(500, 9, "TIMES_PER_DAY", Optional.empty(), List.of(), 15, 15, Importance.NORMAL));
        var noTimes = planDraft();
        noTimes.planned = shift.startsAt();

        var result = validator.validate(noTimes.build(), shift, now, 1, null);

        assertThat(result.codes()).isEmpty();
        assertThat(result.task().windowFrom()).isEqualTo(shift.startsAt());
        assertThat(result.task().windowTo()).isEqualTo(shift.endsAt());

        plan(item(500, 9, "ONCE_PER_SHIFT", Optional.of(LocalTime.of(8, 30)), List.of(), 15, 15, Importance.NORMAL));
        var once = validator.validate(noTimes.build(), shift, now, 1, null);

        assertThat(once.task().windowFrom()).isEqualTo(shift.startsAt());
        assertThat(once.task().windowTo()).isEqualTo(shift.endsAt());
    }

    @Test
    void validate_aTimedPlanItemKeepsAWindowAroundThePlannedTime() {
        plan(timedItem());

        var result = validator.validate(planDraft().build(), shift, now, 1, null);

        assertThat(result.task().windowFrom()).isEqualTo(at.minusSeconds(900));
        assertThat(result.task().windowTo()).isEqualTo(at.plusSeconds(900));
    }

    // ---- căn cứ cấp ca ------------------------------------------------------------------------------------------

    private Draft shiftCheck() {
        type(12, "SHIFT_START_CHECK", Role.NURSING_STAFF, "IMPORTANT", null, null, CatalogStatus.ACTIVE);
        when(staff.members(5)).thenReturn(List.of(new ShiftStaffPort.ShiftMemberView(30, Role.NURSING_STAFF)));
        var d = new Draft();
        d.resident = null;
        d.locationType = "FLOOR";
        d.locationId = 3L;
        d.type = 12;
        d.basis = SourceType.SHIFT_START_CHECK;
        d.basisId = null;
        d.importance = Importance.IMPORTANT;
        d.performer = 30L;
        configure(20);
        return d;
    }

    private void configure(int minutes) {
        var value = mock(ParameterValue.class);
        when(value.asDuration()).thenReturn(Duration.ofMinutes(minutes));
        when(parameters.read(ParameterCode.CFG_M04_02)).thenReturn(value);
    }

    @Test
    void validate_aShiftLevelCheckIsValidAndUsesTheWholeShift() {
        var d = shiftCheck();

        var result = validator.validate(d.build(), shift, now, 1, null);

        assertThat(result.codes()).isEmpty();
        assertThat(result.task().windowFrom()).isEqualTo(shift.startsAt());
        assertThat(result.task().windowTo()).isEqualTo(shift.endsAt());
    }

    @Test
    void validate_eachShiftLevelRuleBreakIsAnInvalidBasis() {
        var withResident = shiftCheck();
        withResident.resident = 77L;
        var noLocation = shiftCheck();
        noLocation.locationId = null;
        var otherFloor = shiftCheck();
        otherFloor.locationId = 4L;
        var badLocationType = shiftCheck();
        badLocationType.locationType = "ROOM";
        var wrongGroup = shiftCheck();
        wrongGroup.basis = SourceType.SUPERVISION;
        var wrongImportance = shiftCheck();
        wrongImportance.importance = Importance.NORMAL;
        var shared = shiftCheck();
        shared.shared = true;
        shared.performer = null;
        type(13, "SHIFT_START_CHECK", Role.CAREGIVER, "IMPORTANT", null, null, CatalogStatus.ACTIVE);
        var wrongRole = shiftCheck();
        wrongRole.type = 13;

        for (var d : List.of(
                withResident,
                noLocation,
                otherFloor,
                badLocationType,
                wrongGroup,
                wrongImportance,
                shared,
                wrongRole)) {
            assertThat(codes(d)).contains("INVALID_BASIS");
        }
    }

    @Test
    void validate_aSupervisionCheckAlsoCountsAsShiftLevel() {
        type(14, "SUPERVISION", Role.NURSING_STAFF, "NORMAL", null, null, CatalogStatus.ACTIVE);
        when(staff.members(5)).thenReturn(List.of(new ShiftStaffPort.ShiftMemberView(30, Role.NURSING_STAFF)));
        configure(20);
        var d = shiftCheck();
        d.type = 14;
        d.basis = SourceType.SUPERVISION;
        d.importance = Importance.NORMAL;

        assertThat(codes(d)).isEmpty();
    }

    // ---- căn cứ do module khác quản --------------------------------------------------------------------------

    @Test
    void validate_theBasisMustBeManagedByExactlyOneSourceAndHaveIds() {
        var unmanaged = new Draft();
        unmanaged.basis = SourceType.ACTIVITY_SESSION;
        assertThat(codes(unmanaged)).contains("INVALID_BASIS");

        var second = mock(TaskSourcePort.class);
        when(second.managedTypes()).thenReturn(Set.of(SourceType.MEAL));
        validator = newValidator(List.of(source, second));
        assertThat(codes(new Draft())).contains("INVALID_BASIS");

        validator = newValidator(List.of(source));
        var noBasisId = new Draft();
        noBasisId.basisId = null;
        assertThat(codes(noBasisId)).contains("INVALID_BASIS");
    }

    @Test
    void validate_aSourceThatRejectsTheBasisMakesItInvalid() {
        when(source.validate(any(), anyLong(), anyLong(), any()))
                .thenReturn(new SourceValidation(false, true, true, false));
        assertThat(codes(new Draft())).contains("INVALID_BASIS");

        when(source.validate(any(), anyLong(), anyLong(), any()))
                .thenReturn(new SourceValidation(true, false, true, false));
        assertThat(codes(new Draft())).contains("INVALID_BASIS");

        when(source.validate(any(), anyLong(), anyLong(), any()))
                .thenReturn(new SourceValidation(true, true, false, false));
        assertThat(codes(new Draft())).contains("INVALID_BASIS");

        // đo theo chỉ định: chỉ công việc bắt buộc mới hợp lệ; không có chỉ định thì mức nào cũng được
        when(source.validate(any(), anyLong(), anyLong(), any()))
                .thenReturn(new SourceValidation(true, true, true, false));
        var plain = new Draft();
        plain.basis = SourceType.MEASUREMENT;
        assertThat(codes(plain)).isEmpty();
    }

    // ---- khung giờ ------------------------------------------------------------------------------------------------

    @Test
    void validate_theDraftWindowIsUsedBeforeTheTypeWindow() {
        type(15, "OTHER", Role.CAREGIVER, "NORMAL", 30, 40, CatalogStatus.ACTIVE);
        var d = new Draft();
        d.type = 15;
        d.before = 5;
        d.after = null;

        var result = validator.validate(d.build(), shift, now, 1, null);

        assertThat(result.task().windowFrom()).isEqualTo(at.minusSeconds(5 * 60));
        assertThat(result.task().windowTo()).isEqualTo(at.plusSeconds(40 * 60));
    }

    @Test
    void validate_aMissingWindowFallsBackToTheConfiguredParameter() {
        type(16, "OTHER", Role.CAREGIVER, "NORMAL", null, null, CatalogStatus.ACTIVE);
        configure(20);
        var bothMissing = new Draft();
        bothMissing.type = 16;
        bothMissing.before = null;
        bothMissing.after = null;
        var onlyAfterMissing = new Draft();
        onlyAfterMissing.type = 16;
        onlyAfterMissing.before = 10;
        onlyAfterMissing.after = null;
        var onlyBeforeMissing = new Draft();
        onlyBeforeMissing.type = 16;
        onlyBeforeMissing.before = null;
        onlyBeforeMissing.after = 10;

        var both = validator.validate(bothMissing.build(), shift, now, 1, null).task();
        var afterOnly = validator
                .validate(onlyAfterMissing.build(), shift, now, 1, null)
                .task();
        var beforeOnly = validator
                .validate(onlyBeforeMissing.build(), shift, now, 1, null)
                .task();

        assertThat(both.windowFrom()).isEqualTo(at.minusSeconds(1200));
        assertThat(both.windowTo()).isEqualTo(at.plusSeconds(1200));
        assertThat(afterOnly.windowFrom()).isEqualTo(at.minusSeconds(600));
        assertThat(afterOnly.windowTo()).isEqualTo(at.plusSeconds(1200));
        assertThat(beforeOnly.windowFrom()).isEqualTo(at.minusSeconds(1200));
        assertThat(beforeOnly.windowTo()).isEqualTo(at.plusSeconds(600));
    }

    @Test
    void validate_aNegativeWindowIsInvalidAndClampedToZero() {
        var d = new Draft();
        d.before = -5;

        var result = validator.validate(d.build(), shift, now, 1, null);

        assertThat(result.codes()).contains("INVALID_BASIS");
        assertThat(result.task().windowFrom()).isEqualTo(at);
    }

    @Test
    void validate_theInitialStatusFollowsTheWindowAndTheCurrentTime() {
        var due = new Draft();
        due.planned = now;
        var overdue = new Draft();
        overdue.planned = now.minusSeconds(3600);

        assertThat(validator.validate(due.build(), shift, now, 1, null).task().status())
                .isEqualTo(TaskStatus.DUE);
        assertThat(validator
                        .validate(overdue.build(), shift, now, 1, null)
                        .task()
                        .status())
                .isEqualTo(TaskStatus.OVERDUE);
        assertThat(validator
                        .validate(new Draft().build(), shift, now, 1, null)
                        .task()
                        .status())
                .isEqualTo(TaskStatus.NOT_YET_DUE);
    }

    // ---- người thực hiện -----------------------------------------------------------------------------------------

    @Test
    void validate_withoutAPerformerTheOnShiftCaregiverIsAssignedPrimaryFirst() {
        when(staff.assignments(77, 5))
                .thenReturn(List.of(
                        new ShiftStaffPort.CareAssignmentView(23, Role.CAREGIVER, false),
                        new ShiftStaffPort.CareAssignmentView(22, Role.CAREGIVER, true)));
        var d = new Draft();
        d.performer = null;

        var result = validator.validate(d.build(), shift, now, 1, null);

        assertThat(result.codes()).isEmpty();
        assertThat(result.task().performerId()).isEqualTo(22L);
    }

    @Test
    void validate_withoutAnExactRoleOrAnOnShiftPersonTheTaskBecomesShared() {
        when(staff.assignments(77, 5))
                .thenReturn(List.of(
                        new ShiftStaffPort.CareAssignmentView(9, Role.NURSING_STAFF, true),
                        new ShiftStaffPort.CareAssignmentView(24, Role.CAREGIVER, false)));
        when(staff.onShift(24L, at)).thenReturn(false);
        var d = new Draft();
        d.performer = null;

        var result = validator.validate(d.build(), shift, now, 1, null);

        assertThat(result.codes()).isEmpty();
        assertThat(result.task().performerId()).isNull();
    }

    @Test
    void validate_aSharedTaskCannotHaveAPerformerOrBypassAnAvailableCaregiver() {
        var withPerformer = new Draft();
        withPerformer.shared = true;
        var bypass = new Draft();
        bypass.shared = true;
        bypass.performer = null;

        assertThat(codes(withPerformer)).contains("INVALID_PERFORMER");
        assertThat(codes(bypass)).contains("INVALID_PERFORMER");
    }

    @Test
    void validate_aSharedReworkIsAllowedEvenWhenACaregiverIsAvailable() {
        var d = new Draft();
        d.basis = SourceType.REWORK;
        d.shared = true;
        d.performer = null;

        assertThat(validator.validate(d.build(), shift, now, 1, 4L).codes()).doesNotContain("INVALID_PERFORMER");
    }

    @Test
    void validate_aNamedPerformerMustBeAssignedOnShiftAndQualified() {
        var stranger = new Draft();
        stranger.performer = 99L;
        var offShift = new Draft();
        when(staff.onShift(22L, at)).thenReturn(false);

        assertThat(codes(stranger)).contains("INVALID_PERFORMER");
        assertThat(codes(offShift)).contains("INVALID_PERFORMER");

        when(staff.onShift(22L, at)).thenReturn(true);
        when(staff.qualified(22L, Set.of(), DATE)).thenReturn(false);
        assertThat(codes(new Draft())).contains("MISSING_CERTIFICATE").doesNotContain("INVALID_PERFORMER");
    }

    @Test
    void validate_aShiftLevelTaskWithoutAPerformerIsInvalid() {
        var d = shiftCheck();
        d.performer = null;

        assertThat(codes(d)).contains("INVALID_PERFORMER");
    }

    // ---- nội dung và trùng lặp ---------------------------------------------------------------------------------

    @Test
    void validate_missingContentFallsBackToTheCatalogName() {
        var d = new Draft();
        d.content = null;

        var result = validator.validate(d.build(), shift, now, 1, null);

        assertThat(result.task().data().content()).isEqualTo("Loại 9");
    }

    @Test
    void validate_duplicateAndOldPlanOverlapAreReported() {
        when(tasks.duplicate(any())).thenReturn(true);
        when(tasks.overlapsOldPlan(any())).thenReturn(true);

        assertThat(codes(new Draft())).containsExactly("DUPLICATE_BASIS", "OLD_REVISION_WINDOW_OVERLAP");
        assertThat(codes(shiftCheck())).contains("SHIFT_CHECK_ALREADY_EXISTS").doesNotContain("DUPLICATE_BASIS");
    }

    // ---- hàm tĩnh -------------------------------------------------------------------------------------------------

    @Test
    void roleMatches_exactRoleOrNurseStandingInForTheCaregiver() {
        assertThat(CareTaskValidator.roleMatches(Role.CAREGIVER, Role.CAREGIVER))
                .isTrue();
        assertThat(CareTaskValidator.roleMatches(Role.NURSING_STAFF, Role.NURSING_STAFF))
                .isTrue();
        assertThat(CareTaskValidator.roleMatches(Role.CAREGIVER, Role.NURSING_STAFF))
                .isTrue();
        assertThat(CareTaskValidator.roleMatches(Role.NURSING_STAFF, Role.CAREGIVER))
                .isFalse();
        assertThat(CareTaskValidator.roleMatches(Role.CAREGIVER, Role.DOCTOR)).isFalse();
    }
}
