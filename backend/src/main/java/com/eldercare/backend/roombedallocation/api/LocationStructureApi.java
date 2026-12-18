package com.eldercare.backend.roombedallocation.api;

import com.eldercare.backend.roombedallocation.api.dto.AreaView;
import com.eldercare.backend.roombedallocation.api.dto.FloorView;
import com.eldercare.backend.roombedallocation.api.dto.LocationRef;
import com.eldercare.backend.roombedallocation.api.dto.LocationView;
import com.eldercare.backend.roombedallocation.api.dto.RoomTypeRef;
import com.eldercare.backend.roombedallocation.api.dto.RoomView;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Hợp đồng 003 LocationStructureApi (T003); bản cài thuộc user story tương ứng. */
public interface LocationStructureApi {
    Optional<LocationView> bed(long bedId);

    Optional<RoomView> room(long roomId);

    Optional<FloorView> floor(long floorId);

    /** Mọi tầng đang hoạt động, theo mã tầng (người cao tuổi chọn tầng khi bấm SOS). */
    List<FloorView> activeFloors();

    /** Phòng đang hoạt động của một tầng, theo mã phòng. */
    List<RoomView> activeRooms(long floorId);

    Optional<AreaView> area(long areaId);

    boolean active(LocationRef location);

    Set<Long> floorsInArea(long areaId);

    Optional<LocationRef> dayCareRestAreaLocation();

    Optional<RoomTypeRef> roomTypeOfBed(long bedId);

    /** Loại phòng đang Hiệu lực theo mã; không có hoặc ngừng thì rỗng (004 Q-548: người đại diện đề nghị loại phòng). */
    Optional<RoomTypeRef> roomType(long roomTypeId);

    /** Các loại phòng đang Hiệu lực, theo mã (004 Q-548). */
    List<RoomTypeRef> activeRoomTypes();
}
