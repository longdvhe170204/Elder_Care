package com.eldercare.backend.roombedallocation.internal.structure.service;

import com.eldercare.backend.common.data.CatalogBase;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.roombedallocation.api.RoomPolicyApi;
import com.eldercare.backend.roombedallocation.api.dto.AreaView;
import com.eldercare.backend.roombedallocation.api.dto.FloorView;
import com.eldercare.backend.roombedallocation.api.dto.LocationRef;
import com.eldercare.backend.roombedallocation.api.dto.LocationView;
import com.eldercare.backend.roombedallocation.api.dto.RoomAllocationProperties;
import com.eldercare.backend.roombedallocation.api.dto.RoomTypeRef;
import com.eldercare.backend.roombedallocation.api.dto.RoomView;
import com.eldercare.backend.roombedallocation.api.spi.AllocationInfectionStatus;
import com.eldercare.backend.roombedallocation.api.spi.CareLevelCode;
import com.eldercare.backend.roombedallocation.internal.bed.domain.BedAssetPort;
import com.eldercare.backend.roombedallocation.internal.bed.persistence.BedStore;
import com.eldercare.backend.roombedallocation.internal.structure.domain.Area;
import com.eldercare.backend.roombedallocation.internal.structure.domain.Floor;
import com.eldercare.backend.roombedallocation.internal.structure.domain.Room;
import com.eldercare.backend.roombedallocation.internal.structure.domain.RoomType;
import com.eldercare.backend.roombedallocation.internal.structure.domain.StructureKind;
import com.eldercare.backend.roombedallocation.internal.structure.persistence.StructureStore;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** T017: API đọc cơ cấu và chính sách, không đọc module khác ngoài cổng đã công bố. */
@Service
@Transactional(readOnly = true)
public class StructureQueries implements LocationStructureApi, RoomPolicyApi {
    private final StructureStore store;
    private final BedStore beds;
    private final ObjectProvider<AllocationInfectionStatus> infections;
    private final ObjectProvider<BedAssetPort> assets;
    private final BusinessTime time;

    public StructureQueries(
            StructureStore store,
            BedStore beds,
            ObjectProvider<AllocationInfectionStatus> infections,
            ObjectProvider<BedAssetPort> assets,
            BusinessTime time) {
        this.store = store;
        this.beds = beds;
        this.infections = infections;
        this.assets = assets;
        this.time = time;
    }

    private Optional<CatalogBase> find(StructureKind kind, long id) {
        try {
            return Optional.of(store.find(kind, id, false));
        } catch (NotFoundException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<LocationView> bed(long id) {
        return beds.details(id).map(d -> d.location());
    }

    @Override
    public Optional<RoomView> room(long id) {
        return find(StructureKind.ROOM, id).map(e -> {
            var r = (Room) e;
            return new RoomView(r.getId(), r.floorId(), r.roomTypeId(), r.code(), r.getName(), r.isActive());
        });
    }

    @Override
    public Optional<FloorView> floor(long id) {
        return find(StructureKind.FLOOR, id).map(e -> {
            var f = (Floor) e;
            return new FloorView(f.getId(), f.areaId(), f.code(), f.getName(), f.buildingName(), f.isActive());
        });
    }

    @Override
    public java.util.List<FloorView> activeFloors() {
        return store.list(StructureKind.FLOOR).stream()
                .map(e -> (Floor) e)
                .filter(Floor::isActive)
                .map(f -> new FloorView(f.getId(), f.areaId(), f.code(), f.getName(), f.buildingName(), f.isActive()))
                .toList();
    }

    @Override
    public java.util.List<RoomView> activeRooms(long floorId) {
        return store.list(StructureKind.ROOM).stream()
                .map(e -> (Room) e)
                .filter(r -> r.isActive() && r.floorId() == floorId)
                .map(r -> new RoomView(r.getId(), r.floorId(), r.roomTypeId(), r.code(), r.getName(), r.isActive()))
                .toList();
    }

    @Override
    public Optional<AreaView> area(long id) {
        return find(StructureKind.AREA, id).map(e -> {
            var a = (Area) e;
            return new AreaView(a.getId(), a.code(), a.getName(), a.isActive());
        });
    }

    @Override
    public boolean active(LocationRef location) {
        return store.activeLocation(location);
    }

    @Override
    public Set<Long> floorsInArea(long areaId) {
        return store.floorIds(areaId);
    }

    @Override
    public Optional<LocationRef> dayCareRestAreaLocation() {
        return store.dayCareLocation();
    }

    @Override
    public Optional<RoomTypeRef> roomTypeOfBed(long id) {
        return beds.details(id).map(d -> {
            var r = (Room) store.find(StructureKind.ROOM, d.roomId(), false);
            var t = (RoomType) store.find(StructureKind.ROOM_TYPE, r.roomTypeId(), false);
            return new RoomTypeRef(t.getId(), t.getName());
        });
    }

    @Override
    public Optional<RoomTypeRef> roomType(long roomTypeId) {
        return activeRoomTypes().stream().filter(t -> t.id() == roomTypeId).findFirst();
    }

    @Override
    public List<RoomTypeRef> activeRoomTypes() {
        return store.list(StructureKind.ROOM_TYPE).stream()
                .filter(CatalogBase::isActive)
                .map(t -> new RoomTypeRef(t.getId(), t.getName()))
                .toList();
    }

    @Override
    public boolean currentRoomAllows(long residentId, CareLevelCode level) {
        return store.currentRoomAllows(residentId, level);
    }

    public Boolean isolationBlocked(Room room) {
        if (room.isolated()) return true;
        var source = infections.getIfAvailable();
        if (source == null) return null;
        var floor = (Floor) store.find(StructureKind.FLOOR, room.floorId(), false);
        var zones = source.cordonedAt(time.now());
        return zones.floorIds().contains(floor.getId()) || zones.areaIds().contains(floor.areaId());
    }

    @Override
    public RoomAllocationProperties allocationProperties(long bedId) {
        var d = beds.details(bedId).orElseThrow(NotFoundException::new);
        var r = (Room) store.find(StructureKind.ROOM, d.roomId(), false);
        var t = (RoomType) store.find(StructureKind.ROOM_TYPE, r.roomTypeId(), false);
        var blocked = isolationBlocked(r);
        var source = assets.getIfAvailable();
        if (blocked == null || source == null)
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE, "SOURCE_UNAVAILABLE", "Chưa thể kiểm tra đủ điều kiện phân bổ");
        return new RoomAllocationProperties(
                r.genderPolicy(),
                r.careLevels(),
                t.servesLongTerm(),
                t.servesShortTerm(),
                blocked,
                store.hasFutureAllocation(bedId),
                source.awaitingResidentTransfer(bedId));
    }
}
