package com.eldercare.backend.roombedallocation;

import static org.assertj.core.api.Assertions.*;

import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.roombedallocation.api.dto.GenderPolicy;
import com.eldercare.backend.roombedallocation.api.spi.CareLevelCode;
import com.eldercare.backend.roombedallocation.internal.structure.domain.*;
import com.eldercare.backend.support.TestUsers;
import java.sql.Timestamp;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

/** Q-480: mỗi tầng một mức chăm sóc; phòng của tầng theo mức đó; đổi mức bị chặn khi người đang ở vi phạm. */
@Transactional
class Q_480_FloorCareLevelIT extends StructureTestSupport {

    private Floor setFloorLevel(CareLevelCode level) {
        long version = jdbc.queryForObject("SELECT version FROM floor WHERE id=?", Long.class, floor);
        return (Floor) structures.update(
                StructureKind.FLOOR,
                floor,
                "\"" + version + "\"",
                StructureChange.floor(area, "F" + floor, "Tầng " + floor, null, level));
    }

    private String roomLevels(long id) {
        return jdbc.queryForObject("SELECT allowed_care_levels FROM room WHERE id=?", String.class, id);
    }

    @Test
    void Q_480_floorLevelAppliesToEveryRoomOfFloor() {
        assertThat(setFloorLevel(CareLevelCode.SPECIAL).careLevel()).isEqualTo(CareLevelCode.SPECIAL);
        assertThat(roomLevels(room)).isEqualTo("[\"SPECIAL\"]");

        // Phòng mới hoặc sửa phòng trên tầng có mức: mức theo tầng, bỏ qua danh sách gửi lên
        var created = (Room) structures.create(
                StructureKind.ROOM,
                StructureChange.room(
                        floor,
                        type,
                        "N" + room,
                        "Phòng mới " + room,
                        GenderPolicy.UNRESTRICTED,
                        Set.of(CareLevelCode.BASIC, CareLevelCode.FREQUENT)));
        assertThat(created.careLevels()).containsExactly(CareLevelCode.SPECIAL);
        long version = jdbc.queryForObject("SELECT version FROM room WHERE id=?", Long.class, room);
        var revised = (Room) structures.update(
                StructureKind.ROOM,
                room,
                "\"" + version + "\"",
                StructureChange.room(
                        floor,
                        type,
                        "R" + room,
                        "Phòng " + room,
                        GenderPolicy.UNRESTRICTED,
                        Set.of(CareLevelCode.BASIC)));
        assertThat(revised.careLevels()).containsExactly(CareLevelCode.SPECIAL);
    }

    @Test
    void Q_480_changingFloorLevelBlockedWhenResidentDoesNotFit() {
        long resident = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO resident(id,full_name,date_of_birth,gender,status,status_since,current_care_level,created_at,created_by) VALUES(?,'[Họ tên NCT 1]','1950-01-01','MALE','IN_RESIDENCE',?,'BASIC',?,?)",
                resident,
                Timestamp.from(time.now()),
                Timestamp.from(time.now()),
                user.accountId());
        jdbc.update(
                "INSERT INTO bed_allocation(resident_id,bed_id,status,start_at,checked_care_level,care_level_source) VALUES(?,?,'ACTIVE',?,'BASIC','CURRENT')",
                resident,
                bed,
                Timestamp.from(time.now()));

        assertThatThrownBy(() -> setFloorLevel(CareLevelCode.SPECIAL))
                .isInstanceOfSatisfying(
                        ConditionNotMetException.class,
                        e -> assertThat(e.unmetConditions().getFirst().description())
                                .contains(Long.toString(resident)));
        assertThat(roomLevels(room)).isEqualTo("[\"BASIC\"]");

        assertThat(setFloorLevel(CareLevelCode.BASIC).careLevel()).isEqualTo(CareLevelCode.BASIC);
    }
}
