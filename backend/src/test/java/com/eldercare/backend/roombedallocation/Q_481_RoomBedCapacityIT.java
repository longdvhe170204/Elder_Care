package com.eldercare.backend.roombedallocation;

import static org.assertj.core.api.Assertions.*;

import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.roombedallocation.api.dto.GenderPolicy;
import com.eldercare.backend.roombedallocation.api.spi.CareLevelCode;
import com.eldercare.backend.roombedallocation.internal.bed.service.BedService;
import com.eldercare.backend.roombedallocation.internal.structure.domain.*;
import com.eldercare.backend.support.TestUsers;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/** Q-481 (thay BR-M03-22): phòng có tối đa số giường tiêu chuẩn của loại phòng; vượt thì chặn, không chỉ cảnh báo. */
@Transactional
class Q_481_RoomBedCapacityIT extends StructureTestSupport {
    @Autowired
    BedService beds;

    /** Loại phòng của fixture có 2 giường tiêu chuẩn; thêm giường thứ hai để phòng đủ 2/2. */
    @BeforeEach
    void fullRoom() {
        jdbc.update("INSERT INTO bed(id,room_id,code) VALUES(?,?,'G2')", TestUsers.nextId(), room);
    }

    private String messages(ConditionNotMetException e) {
        return e.unmetConditions().stream()
                .map(u -> u.code() + " " + u.description())
                .toList()
                .toString();
    }

    @Test
    void Q_481_addingBedBeyondStandardCountIsBlocked() {
        assertThatThrownBy(() -> beds.create(room, "G3"))
                .isInstanceOfSatisfying(
                        ConditionNotMetException.class,
                        e -> assertThat(messages(e)).contains("Q-481").contains("tối đa 2 giường, đã có 2 giường"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM bed WHERE room_id=?", Integer.class, room))
                .isEqualTo(2);
    }

    @Test
    void Q_481_loweringStandardBedsBelowExistingBedsIsBlocked() {
        long version = jdbc.queryForObject("SELECT version FROM room_type WHERE id=?", Long.class, type);
        assertThatThrownBy(() -> structures.update(
                        StructureKind.ROOM_TYPE,
                        type,
                        "\"" + version + "\"",
                        StructureChange.roomType("Loại " + type, 1, Set.of(CareLevelCode.BASIC), true, true)))
                .isInstanceOfSatisfying(
                        ConditionNotMetException.class,
                        e -> assertThat(messages(e)).contains("Q-481").contains("Phòng " + room + ": 2 giường"));
        assertThat(jdbc.queryForObject("SELECT standard_beds FROM room_type WHERE id=?", Integer.class, type))
                .isEqualTo(2);
    }

    @Test
    void Q_481_changingRoomToSmallerTypeIsBlocked() {
        long single = TestUsers.nextId();
        jdbc.update("INSERT INTO room_type(id,name,standard_beds) VALUES(?,?,1)", single, "Loại đơn " + single);
        jdbc.update("UPDATE room_type SET allowed_care_levels=JSON_ARRAY('BASIC') WHERE id=?", single);
        long version = jdbc.queryForObject("SELECT version FROM room WHERE id=?", Long.class, room);
        assertThatThrownBy(() -> structures.update(
                        StructureKind.ROOM,
                        room,
                        "\"" + version + "\"",
                        StructureChange.room(
                                floor,
                                single,
                                "R" + room,
                                "Phòng " + room,
                                GenderPolicy.UNRESTRICTED,
                                Set.of(CareLevelCode.BASIC))))
                .isInstanceOfSatisfying(
                        ConditionNotMetException.class,
                        e -> assertThat(messages(e))
                                .contains("Q-481")
                                .contains("tối đa 1 giường, phòng đang có 2 giường"));
        assertThat(jdbc.queryForObject("SELECT room_type_id FROM room WHERE id=?", Long.class, room))
                .isEqualTo(type);
    }
}
