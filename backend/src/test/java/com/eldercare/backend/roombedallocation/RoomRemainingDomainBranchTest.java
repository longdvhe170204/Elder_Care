package com.eldercare.backend.roombedallocation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.roombedallocation.api.dto.AssetFlag;
import com.eldercare.backend.roombedallocation.api.dto.AssetStatus;
import com.eldercare.backend.roombedallocation.api.dto.BedStatus;
import com.eldercare.backend.roombedallocation.api.spi.CareLevelCode;
import com.eldercare.backend.roombedallocation.internal.allocation.domain.ResidentPositionState;
import com.eldercare.backend.roombedallocation.internal.asset.domain.AssetRow;
import com.eldercare.backend.roombedallocation.internal.bed.domain.BedDetails;
import com.eldercare.backend.roombedallocation.internal.bed.domain.FutureAllocation;
import com.eldercare.backend.roombedallocation.internal.daycare.domain.DayCareAreaState;
import com.eldercare.backend.roombedallocation.internal.structure.domain.RoomType;
import com.eldercare.backend.roombedallocation.internal.structure.domain.StructureChange;
import com.eldercare.backend.roombedallocation.internal.vehicle.domain.VehicleBookingCheck;
import com.eldercare.backend.roombedallocation.internal.vehicle.domain.VehicleBookingCheck.Slot;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** FR-004, FR-018, FR-031 (005): các nhánh còn lại của lớp domain module Phòng, giường và tài sản. */
class RoomRemainingDomainBranchTest {
    private static final Instant T0 = Instant.parse("2026-11-04T08:00:00Z");

    // ---- FutureAllocation, ResidentPositionState, DayCareAreaState ------------------------------------------------

    @Test
    void hasLinkedSource_isTrueWhenAnyOfTheThreeLinksIsSet() {
        assertThat(new FutureAllocation(1L, 2L, null, null, null).hasLinkedSource())
                .isFalse();
        assertThat(new FutureAllocation(1L, 2L, "X", null, null).hasLinkedSource())
                .isTrue();
        assertThat(new FutureAllocation(1L, 2L, null, 5L, null).hasLinkedSource())
                .isTrue();
        assertThat(new FutureAllocation(1L, 2L, null, null, 7L).hasLinkedSource())
                .isTrue();
    }

    @Test
    void scheduledTransfer_needsAnApprovalRequestBasisWithAnId() {
        assertThat(new FutureAllocation(1L, 2L, "APPROVAL_REQUEST", 5L, null).scheduledTransfer())
                .isTrue();
        assertThat(new FutureAllocation(1L, 2L, "APPROVAL_REQUEST", null, null).scheduledTransfer())
                .isFalse();
        assertThat(new FutureAllocation(1L, 2L, "OTHER", 5L, null).scheduledTransfer())
                .isFalse();
        assertThat(new FutureAllocation(1L, 2L, null, 5L, null).scheduledTransfer())
                .isFalse();
    }

    @Test
    void residentPositionState_withoutWaitingBedsHasAnEmptyList() {
        assertThat(new ResidentPositionState(null, null).waitingHoldBedIds()).isEmpty();
        assertThat(new ResidentPositionState(T0, List.of(4L)).waitingHoldBedIds())
                .containsExactly(4L);
        assertThat(ResidentPositionState.EMPTY.withoutBedSince()).isNull();
    }

    @Test
    void location_ofADayCareAreaIsItsFloorWhenItHasOneAndOtherwiseItsArea() {
        var onFloor = new DayCareAreaState(1L, "A", "Khu A", 3L, null, "ACTIVE", 1).location();
        var onArea = new DayCareAreaState(1L, "A", "Khu A", null, 8L, "ACTIVE", 1).location();

        assertThat(onFloor.type()).isEqualTo("FLOOR");
        assertThat(onFloor.id()).isEqualTo(3L);
        assertThat(onArea.type()).isEqualTo("AREA");
        assertThat(onArea.id()).isEqualTo(8L);
    }

    // ---- AssetRow, BedDetails ---------------------------------------------------------------------------------------

    private static AssetRow asset(boolean maintenance, boolean inspection, boolean insurance, boolean awaiting) {
        return new AssetRow(
                1L,
                "TS-1",
                2L,
                "Xe",
                3L,
                "PURCHASE",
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
                AssetStatus.READY,
                "AREA",
                4L,
                null,
                maintenance,
                inspection,
                insurance,
                awaiting,
                1);
    }

    @Test
    void flags_listsEachOverdueOrWaitingConditionOfAnAsset() {
        assertThat(asset(false, false, false, false).flags()).isEmpty();
        assertThat(asset(true, false, false, false).flags()).containsExactly(AssetFlag.MAINTENANCE_OVERDUE);
        assertThat(asset(false, true, false, false).flags()).containsExactly(AssetFlag.VEHICLE_INSPECTION_OVERDUE);
        assertThat(asset(false, false, true, false).flags()).containsExactly(AssetFlag.INSURANCE_OVERDUE);
        assertThat(asset(false, false, false, true).flags()).containsExactly(AssetFlag.AWAITING_RESIDENT_TRANSFER);
        assertThat(asset(true, true, true, true).flags()).hasSize(4);
    }

    private static BedDetails bed(Instant readyDeadline) {
        return new BedDetails(
                1L,
                2L,
                "G1",
                BedStatus.AWAITING_READY,
                1,
                null,
                null,
                null,
                null,
                readyDeadline,
                false,
                null,
                List.of());
    }

    @Test
    void withAccess_theBedIsOverdueOnlyAfterItsReadyDeadline() {
        assertThat(bed(null).withAccess(T0, true, List.of("A")).readinessOverdue())
                .isFalse();
        assertThat(bed(T0.plusSeconds(1)).withAccess(T0, null, List.of()).readinessOverdue())
                .isFalse();
        assertThat(bed(T0).withAccess(T0, null, List.of()).readinessOverdue()).isFalse();
        var overdue = bed(T0.minusSeconds(1)).withAccess(T0, false, List.of("A"));
        assertThat(overdue.readinessOverdue()).isTrue();
        assertThat(overdue.allowedCommands()).containsExactly("A");
        assertThat(overdue.awaitingResidentTransfer()).isFalse();
    }

    // ---- RoomType, StructureChange ---------------------------------------------------------------------------------

    @Test
    void revise_aRoomTypeNeedsAtLeastOneBedAndAtLeastOneKindOfStay() {
        var type = new RoomType("Phòng đôi", 2, Set.of(CareLevelCode.BASIC), true, false);

        assertThatThrownBy(() -> type.revise("x", 0, Set.of(), true, true))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> type.revise("x", 2, Set.of(), false, false))
                .isInstanceOf(IllegalArgumentException.class);
        type.revise("Phòng ba", 3, Set.of(CareLevelCode.SPECIAL), false, true);

        assertThat(type.standardBeds()).isEqualTo(3);
        assertThat(type.servesLongTerm()).isFalse();
        assertThat(type.servesShortTerm()).isTrue();
        assertThat(type.careLevels()).containsExactly(CareLevelCode.SPECIAL);
    }

    @Test
    void floor_aFloorWithoutACareLevelHasNoCareLevelSet() {
        var withLevel = StructureChange.floor(1L, "T1", "Tầng 1", "Nhà A", CareLevelCode.BASIC);
        var without = StructureChange.floor(1L, "T1", "Tầng 1", "Nhà A", null);

        assertThat(withLevel.floorCareLevel()).isEqualTo(CareLevelCode.BASIC);
        assertThat(without.careLevels()).isNull();
    }

    // ---- VehicleBookingCheck
    // -----------------------------------------------------------------------------------------

    @Test
    void overlaps_aSlotThatEndedBeforeTheBookingOrStartsAfterItDoesNotOverlap() {
        var from = T0;
        var to = T0.plusSeconds(3600);
        var before = new Slot(1L, T0.minusSeconds(7200), T0.minusSeconds(60));
        var touching = new Slot(2L, T0.minusSeconds(60), T0);
        var inside = new Slot(3L, T0.plusSeconds(60), T0.plusSeconds(120));
        var after = new Slot(4L, to, to.plusSeconds(60));

        assertThat(VehicleBookingCheck.overlaps(List.of(before, touching, inside, after), from, to))
                .containsExactly(inside);
    }

    @Test
    void check_aVehicleOverdueByDateOrInTheWrongStatusListsTheUnmetConditions() {
        var unavailable = new VehicleBookingCheck.Vehicle(AssetStatus.DAMAGED, null, null, false, false);
        var lateInspection =
                new VehicleBookingCheck.Vehicle(AssetStatus.READY, LocalDate.of(2026, 11, 1), null, false, false);
        var lateInsurance =
                new VehicleBookingCheck.Vehicle(AssetStatus.READY, null, LocalDate.of(2026, 11, 1), false, false);
        var fine = new VehicleBookingCheck.Vehicle(AssetStatus.READY, LocalDate.of(2027, 1, 1), null, false, false);

        assertThat(VehicleBookingCheck.check(unavailable, List.of(), T0, T0.plusSeconds(60)))
                .extracting(c -> c.code())
                .containsExactly("VEHICLE_NOT_AVAILABLE");
        assertThat(VehicleBookingCheck.check(lateInspection, List.of(), T0, T0.plusSeconds(60)))
                .hasSize(1);
        assertThat(VehicleBookingCheck.check(lateInsurance, List.of(), T0, T0.plusSeconds(60)))
                .hasSize(1);
        assertThat(VehicleBookingCheck.check(fine, List.of(), T0, T0.plusSeconds(60)))
                .isEmpty();
    }
}
