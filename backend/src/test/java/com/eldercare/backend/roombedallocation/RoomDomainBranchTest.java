package com.eldercare.backend.roombedallocation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.roombedallocation.api.dto.AssetStatus;
import com.eldercare.backend.roombedallocation.api.dto.BedStatus;
import com.eldercare.backend.roombedallocation.api.dto.LocationView;
import com.eldercare.backend.roombedallocation.internal.asset.domain.BedAssetRules;
import com.eldercare.backend.roombedallocation.internal.bed.domain.BedEvent;
import com.eldercare.backend.roombedallocation.internal.bed.domain.BedTransitions;
import com.eldercare.backend.roombedallocation.internal.vehicle.domain.VehicleBookingCheck;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 003: bổ sung nhánh và điều kiện còn thiếu của các hàm thuần phòng, giường, xe. */
class RoomDomainBranchTest {

    private static final Instant FROM = Instant.parse("2026-12-06T01:00:00Z");

    @Test
    void BR_bed_onlyCreationIsAllowedWithoutAPreviousState() {
        assertThat(BedTransitions.next(null, null, BedEvent.CREATE_BED, null, false))
                .isEqualTo(BedStatus.EMPTY);
        assertThatThrownBy(() -> BedTransitions.next(BedStatus.EMPTY, null, BedEvent.CREATE_BED, null, false))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> BedTransitions.next(null, null, BedEvent.SUSPEND, null, false))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void BR_bed_suitableBedsOnTheSameFloorAreNotListedAsOtherFloor() {
        var sameFloor = new LocationView(1L, "Khu A", 7L, "Tầng 7", 2L, "203", 3L, "G2");

        assertThat(BedAssetRules.otherFloorBeds(7, List.of(sameFloor)))
                .isEqualTo("không còn giường phù hợp trong viện");
    }

    @Test
    void BR_54_overdueFlagAloneBlocksTheVehicle() {
        var insuranceFlag = new VehicleBookingCheck.Vehicle(AssetStatus.READY, null, null, false, true);

        assertThat(VehicleBookingCheck.check(insuranceFlag, List.of(), FROM, FROM.plusSeconds(3600)))
                .extracting(UnmetCondition::code)
                .containsExactly("VEHICLE_INSPECTION_OR_INSURANCE_OVERDUE");
    }

    @Test
    void BR_54_inspectionOverdueFlagAloneBlocksTheVehicle() {
        var inspectionFlag = new VehicleBookingCheck.Vehicle(AssetStatus.READY, null, null, true, false);

        assertThat(VehicleBookingCheck.check(inspectionFlag, List.of(), FROM, FROM.plusSeconds(3600)))
                .hasSize(1);
    }
}
