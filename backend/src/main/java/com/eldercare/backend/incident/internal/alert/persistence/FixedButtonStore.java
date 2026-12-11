package com.eldercare.backend.incident.internal.alert.persistence;

import com.eldercare.backend.incident.internal.alert.domain.FixedButton;
import com.eldercare.backend.incident.internal.alert.domain.FixedButtonRow;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Danh sách nút bấm cố định ({@code fixed_button}). */
@Repository
public class FixedButtonStore {
    private final JdbcTemplate jdbc;

    public FixedButtonStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Khóa dòng của nút tới hết transaction để hai lần bấm cùng lúc không tạo hai cảnh báo. */
    public Optional<FixedButton> lockByKeyHash(String keyHash) {
        return jdbc
                .query(
                        "SELECT * FROM fixed_button WHERE key_hash = ? AND active FOR UPDATE",
                        (rs, row) -> new FixedButton(
                                rs.getLong("id"),
                                rs.getLong("floor_area_id"),
                                rs.getString("location_label"),
                                rs.getString("last_press_key"),
                                (Long) rs.getObject("last_alert_id")),
                        keyHash)
                .stream()
                .findFirst();
    }

    public List<FixedButtonRow> list() {
        return jdbc.query(
                "SELECT id, floor_area_id, room_id, location_label, active FROM fixed_button ORDER BY id",
                (rs, row) -> new FixedButtonRow(
                        rs.getLong("id"),
                        rs.getLong("floor_area_id"),
                        (Long) rs.getObject("room_id"),
                        rs.getString("location_label"),
                        rs.getBoolean("active")));
    }

    public long insert(String keyHash, long floorAreaId, Long roomId, String locationLabel) {
        var keys = new GeneratedKeyHolder();
        jdbc.update(
                connection -> {
                    PreparedStatement insert = connection.prepareStatement(
                            "INSERT INTO fixed_button (key_hash, floor_area_id, room_id, location_label) VALUES (?, ?, ?, ?)",
                            Statement.RETURN_GENERATED_KEYS);
                    insert.setString(1, keyHash);
                    insert.setLong(2, floorAreaId);
                    insert.setObject(3, roomId);
                    insert.setString(4, locationLabel);
                    return insert;
                },
                keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }

    /** Phòng gắn với nút (nút cũ hoặc nút đặt ở nơi chung thì không có). */
    public Optional<Long> roomIdOf(long buttonId) {
        return jdbc
                .query(
                        "SELECT room_id FROM fixed_button WHERE id = ? AND room_id IS NOT NULL",
                        (rs, row) -> rs.getLong("room_id"),
                        buttonId)
                .stream()
                .findFirst();
    }

    public void updateRoom(long id, Long roomId, String locationLabel) {
        jdbc.update("UPDATE fixed_button SET room_id = ?, location_label = ? WHERE id = ?", roomId, locationLabel, id);
    }

    public boolean setActive(long id, boolean active) {
        return jdbc.update("UPDATE fixed_button SET active = ? WHERE id = ?", active, id) > 0;
    }

    public void recordPress(long id, String pressKey, long alertId) {
        jdbc.update(
                "UPDATE fixed_button SET last_press_key = ?, last_alert_id = ? WHERE id = ?", pressKey, alertId, id);
    }
}
