package com.eldercare.backend.roombedallocation.internal.allocation.service;

import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.roombedallocation.api.RoomTypeAvailabilityApi;
import com.eldercare.backend.roombedallocation.api.dto.BedStatus;
import com.eldercare.backend.roombedallocation.api.dto.RoomTypeRef;
import com.eldercare.backend.roombedallocation.api.spi.ResidencyType;
import com.eldercare.backend.roombedallocation.internal.allocation.persistence.AllocationCommandStore;
import com.eldercare.backend.roombedallocation.internal.bed.persistence.BedStore;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.LongPredicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 004 Q-548 (D chốt 2026-12-21): loại phòng còn giường Trống mà người cao tuổi có thể chuyển tới, theo đúng điều kiện
 * đặt trước phân bổ (FR-018: tầng có đúng mức chăm sóc của người cao tuổi, giới tính, loại lưu trú, tài sản, không trùng
 * phân bổ), để người đại diện chỉ thấy loại phòng chọn được.
 */
@Service
public class RoomTypeAvailability implements RoomTypeAvailabilityApi {
    private final BedStore beds;
    private final ScheduledTransfers scheduled;
    private final LocationStructureApi structure;
    private final AllocationCommandStore allocations;

    public RoomTypeAvailability(
            BedStore beds,
            ScheduledTransfers scheduled,
            LocationStructureApi structure,
            AllocationCommandStore allocations) {
        this.beds = beds;
        this.scheduled = scheduled;
        this.structure = structure;
        this.allocations = allocations;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasPendingTransfer(long residentId) {
        return !allocations.openCurrent(residentId, false, true).isEmpty();
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> roomTypeIdsWithFreeBed(long residentId, LocalDate effectiveDate) {
        return freeRoomTypes(bedId -> scheduled
                .checkReservation(residentId, bedId, effectiveDate, null)
                .isEmpty());
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> roomTypeIdsWithFreeBedForFirstAllocation(
            long residentId, LocalDate effectiveDate, boolean shortTerm) {
        ResidencyType type = shortTerm ? ResidencyType.SHORT_TERM : ResidencyType.LONG_TERM;
        return freeRoomTypes(bedId -> scheduled
                .checkFirstReservation(residentId, bedId, effectiveDate, null, type)
                .isEmpty());
    }

    private Set<Long> freeRoomTypes(LongPredicate reservable) {
        Set<Long> all = new HashSet<>();
        for (RoomTypeRef type : structure.activeRoomTypes()) {
            all.add(type.id());
        }
        Set<Long> found = new HashSet<>();
        for (var bed : beds.list(null, null, null, List.of(BedStatus.EMPTY))) {
            if (found.containsAll(all)) {
                break;
            }
            var type = structure.roomTypeOfBed(bed.id());
            if (type.isEmpty() || found.contains(type.get().id())) {
                continue;
            }
            if (reservable.test(bed.id())) {
                found.add(type.get().id());
            }
        }
        return found;
    }
}
