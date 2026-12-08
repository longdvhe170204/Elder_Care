package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.admission.api.dto.EndCase;
import com.eldercare.backend.admission.api.dto.PostDeathItemCode;
import com.eldercare.backend.admission.api.dto.PostDeathItemStatus;
import com.eldercare.backend.admission.internal.absence.domain.Absence;
import com.eldercare.backend.admission.internal.absence.domain.AbsenceType;
import com.eldercare.backend.admission.internal.application.domain.ApplicationStatus;
import com.eldercare.backend.admission.internal.change.domain.Addendum;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent;
import com.eldercare.backend.admission.internal.death.domain.PostDeathTask;
import com.eldercare.backend.admission.internal.domain.CareLevelCodes;
import com.eldercare.backend.admission.internal.domain.ResidencyState;
import com.eldercare.backend.admission.internal.ending.domain.EndingStatus;
import com.eldercare.backend.admission.internal.ending.domain.ResidencyEnding;
import com.eldercare.backend.admission.internal.waitinglist.domain.WaitingListStatus;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import com.eldercare.backend.roombedallocation.api.spi.CareLevelCode;
import com.eldercare.backend.roombedallocation.api.spi.ResidencyType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** FR-041, FR-043a, FR-052 (003): các nhánh còn lại của lớp domain module Tiếp nhận. */
class AdmissionRemainingDomainBranchTest {
    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final Instant T0 = Instant.parse("2026-11-04T08:00:00Z");

    private static ResidencyChangeContent parse(String types, String newValue, String extra) {
        return ResidencyChangeContent.parse(MAPPER.readTree(
                "{\"contractId\":7,\"changeTypes\":" + types + ",\"newValue\":" + newValue + extra + "}"));
    }

    // ---- ResidencyChangeContent ------------------------------------------------------------------------------------

    @Test
    void parse_aReferenceMayPointToAnAssessmentOrABedTransferOrder() {
        var assessment = parse(
                "[\"CARE_LEVEL\"]", "{\"careLevel\":\"BASIC\"}", ",\"reference\":{\"type\":\"ASSESSMENT\",\"id\":4}");
        var transfer =
                parse("[\"BED\"]", "{\"newBedId\":3}", ",\"reference\":{\"type\":\"BED_TRANSFER_ORDER\",\"id\":9}");

        assertThat(assessment.reference()).isNotNull();
        assertThat(assessment.urgentTransferAllocationId()).isNull();
        assertThat(transfer.urgentTransferAllocationId()).isEqualTo(9L);
        assertThat(transfer.afterUrgentTransfer()).isTrue();
    }

    @Test
    void parse_aReferenceOfAnotherTypeIsRejected() {
        assertThatThrownBy(() -> parse("[\"BED\"]", "{\"newBedId\":3}", ",\"reference\":{\"type\":\"OTHER\",\"id\":9}"))
                .isInstanceOf(InvalidValueException.class)
                .hasMessageContaining("reference.type");
    }

    @Test
    void parse_theServicesMustBeAnArrayOfLines() {
        assertThatThrownBy(() -> parse("[\"SERVICE\"]", "{\"services\":{\"a\":1}}", ""))
                .isInstanceOf(InvalidValueException.class)
                .hasMessageContaining("services");
    }

    @Test
    void parse_aServiceLineWithoutAServiceIdIsRejected() {
        assertThatThrownBy(() -> parse("[\"SERVICE\"]", "{\"services\":[{\"action\":\"ADD\"}]}", ""))
                .isInstanceOf(InvalidValueException.class)
                .hasMessageContaining("serviceId");
    }

    // ---- CareLevelCodes
    // -----------------------------------------------------------------------------------------------

    @Test
    void of_mapsEveryCareLevelCodeToACareLevelAndBack() {
        assertThat(CareLevelCodes.of(CareLevelCode.BASIC)).isEqualTo(CareLevel.BASIC);
        assertThat(CareLevelCodes.of(CareLevelCode.FREQUENT)).isEqualTo(CareLevel.REGULAR);
        assertThat(CareLevelCodes.of(CareLevelCode.SPECIAL)).isEqualTo(CareLevel.SPECIAL);
        assertThat(CareLevelCodes.of(CareLevel.BASIC)).isEqualTo(CareLevelCode.BASIC);
        assertThat(CareLevelCodes.of(CareLevel.REGULAR)).isEqualTo(CareLevelCode.FREQUENT);
        assertThat(CareLevelCodes.of(CareLevel.SPECIAL)).isEqualTo(CareLevelCode.SPECIAL);
    }

    @Test
    void of_mapsEveryResidenceTypeToAResidencyType() {
        assertThat(CareLevelCodes.of(ResidenceType.LONG_TERM_RESIDENTIAL)).isEqualTo(ResidencyType.LONG_TERM);
        assertThat(CareLevelCodes.of(ResidenceType.SHORT_TERM_RESIDENTIAL)).isEqualTo(ResidencyType.SHORT_TERM);
        assertThat(CareLevelCodes.of(ResidenceType.DAY_CARE)).isEqualTo(ResidencyType.DAY_CARE);
    }

    // ---- trạng thái
    // ----------------------------------------------------------------------------------------------------

    @Test
    void isOpen_ofAWaitingListEntryIsTrueWhileWaitingOrContacted() {
        for (var status : WaitingListStatus.values()) {
            var open = status == WaitingListStatus.WAITING || status == WaitingListStatus.CONTACTED;
            assertThat(status.isOpen()).as(status.name()).isEqualTo(open);
        }
    }

    @Test
    void isOpen_ofAnApplicationIsTrueWhileInProgressOrWaiting() {
        for (var status : ApplicationStatus.values()) {
            var open = status == ApplicationStatus.IN_PROGRESS || status == ApplicationStatus.WAITING;
            assertThat(status.isOpen()).as(status.name()).isEqualTo(open);
        }
    }

    @Test
    void open_ofAnAddendumIsTrueUntilItIsAppliedNotAppliedOrCancelled() {
        for (var status : Addendum.Status.values()) {
            var addendum = new Addendum(
                    1L,
                    2L,
                    3L,
                    Set.of(),
                    null,
                    null,
                    LocalDate.of(2026, 11, 5),
                    status,
                    null,
                    T0,
                    1,
                    false,
                    null,
                    null,
                    null,
                    null);
            var open = status == Addendum.Status.PENDING_SIGNATURE || status == Addendum.Status.PENDING_EFFECTIVE;
            assertThat(addendum.open()).as(status.name()).isEqualTo(open);
        }
    }

    @Test
    void preparing_ofAnEndingIsTrueOnlyWhilePreparing() {
        for (var status : EndingStatus.values()) {
            var ending = new ResidencyEnding(
                    1L, 2L, EndCase.DISCHARGE, false, null, null, null, null, null, null, null, status, null, 3L, T0);
            assertThat(ending.preparing()).as(status.name()).isEqualTo(status == EndingStatus.PREPARING);
        }
    }

    @Test
    void done_ofAPostDeathTaskIsTrueOnceItIsCompletedOrNotApplicable() {
        for (var status : PostDeathItemStatus.values()) {
            var task = new PostDeathTask(1L, PostDeathItemCode.BELONGINGS, status, null, T0);
            assertThat(task.done()).as(status.name()).isEqualTo(status != PostDeathItemStatus.NOT_COMPLETED);
        }
    }

    @Test
    void isTemporaryAbsence_isFalseOnlyForAHospitalStay() {
        for (var type : AbsenceType.values()) {
            assertThat(type.isTemporaryAbsence()).as(type.name()).isEqualTo(type != AbsenceType.HOSPITAL);
        }
    }

    @Test
    void holdBed_isTrueUntilTheBedIsReleased() {
        var held = absence(null);
        var released = absence(T0);

        assertThat(held.holdBed()).isTrue();
        assertThat(released.holdBed()).isFalse();
        assertThat(held.withTimes(T0, T0.plusSeconds(60)).returnedAt()).isEqualTo(T0.plusSeconds(60));
    }

    private static Absence absence(Instant bedReleasedAt) {
        return new Absence(
                1L,
                2L,
                AbsenceType.HOME_VISIT,
                null,
                null,
                T0,
                null,
                null,
                null,
                null,
                null,
                3L,
                false,
                null,
                bedReleasedAt,
                null,
                true,
                4L,
                null);
    }

    @Test
    void residencyState_withoutPostDeathItemsHasAnEmptyMap() {
        var state = new ResidencyState(null, null, null);
        var items = Map.of("BELONGINGS", new ResidencyState.PostDeathItem("DONE", null, T0));

        assertThat(state.postDeathItems()).isEmpty();
        assertThat(ResidencyState.empty().postDeathItems()).isEmpty();
        assertThat(state.withPostDeathItems(items).postDeathItems()).hasSize(1);
        assertThat(state.withAdmittedOn(LocalDate.of(2026, 11, 4)).admittedOn()).isNotNull();
        assertThat(state.withClosedAt(T0).closedAt()).isEqualTo(T0);
    }
}
