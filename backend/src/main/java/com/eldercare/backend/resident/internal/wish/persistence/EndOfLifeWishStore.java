package com.eldercare.backend.resident.internal.wish.persistence;

import com.eldercare.backend.resident.api.dto.CourtDecisionRef;
import com.eldercare.backend.resident.api.dto.RepresentativeSelection;
import com.eldercare.backend.resident.api.dto.WishChoice;
import com.eldercare.backend.resident.api.dto.WishOpinion;
import com.eldercare.backend.resident.api.dto.WishRecordSource;
import com.eldercare.backend.resident.api.dto.WishSignerType;
import com.eldercare.backend.resident.internal.wish.domain.EndOfLifeWish;
import com.eldercare.backend.resident.internal.wish.domain.NewEndOfLifeWish;
import com.eldercare.backend.resident.internal.wish.domain.WishStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/**
 * Phiếu nguyện vọng cuối đời: dòng {@code kind = END_OF_LIFE} của bảng {@code wish}, ý kiến khác ở {@link WishOpinionStore}
 * (data-model 001 mục 0.1). Cột sinh {@code active_key} có {@code UNIQUE} nên tối đa một phiên bản Hiệu lực mỗi người cao
 * tuổi (DBR-34); trigger chỉ cho đổi theo chiều Hiệu lực → Được thay thế.
 */
@Repository
public class EndOfLifeWishStore {

    private static final String SELECT = "SELECT id, resident_id, choice, first_contact, note, respondent_type,"
            + " respondent_family_member_id, relationship, assessing_doctor_id, can_self_determine, assessed_at,"
            + " support_method, review_date, signer_type, signer_family_member_id, representative_selection,"
            + " court_decision_number, court_decision_date, court_decision_court, court_decision_file_id, signed_at,"
            + " signed_copy_file_id, source, status, recorded_by, recorded_at, verified_by, verified_at FROM wish"
            + " WHERE kind = 'END_OF_LIFE' AND status IN ('ACTIVE', 'SUPERSEDED')";

    private static final String WISH_TYPE = "M01.END_OF_LIFE_WISH";

    private final JdbcTemplate jdbc;
    private final WishOpinionStore opinions;

    EndOfLifeWishStore(JdbcTemplate jdbc, WishOpinionStore opinions) {
        this.jdbc = jdbc;
        this.opinions = opinions;
    }

    /** Thêm phiên bản Hiệu lực cùng các ý kiến khác; trả id. Cột nhận định để trống (Q-476). */
    public long insert(NewEndOfLifeWish wish, List<WishOpinion> opinions) {
        var keys = new GeneratedKeyHolder();
        jdbc.update(
                connection -> {
                    var statement = connection.prepareStatement(
                            "INSERT INTO wish (kind, resident_id, choice, first_contact, note, respondent_type,"
                                    + " respondent_family_member_id, relationship, signer_type,"
                                    + " signer_family_member_id, representative_selection, court_decision_number,"
                                    + " court_decision_date, court_decision_court, court_decision_file_id, signed_at,"
                                    + " signed_copy_file_id, source, status, recorded_by, recorded_at)"
                                    + " VALUES ('END_OF_LIFE', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,"
                                    + " 'ACTIVE', ?, ?)",
                            Statement.RETURN_GENERATED_KEYS);
                    CourtDecisionRef court = wish.courtDecision();
                    statement.setLong(1, wish.residentId());
                    statement.setString(2, wish.choice().name());
                    statement.setString(3, wish.firstContact());
                    statement.setObject(4, wish.note());
                    statement.setString(5, wish.respondentType().name());
                    statement.setObject(6, wish.respondentFamilyMemberId());
                    statement.setObject(7, wish.relationship());
                    statement.setString(8, wish.signerType().name());
                    statement.setObject(9, wish.signerFamilyMemberId());
                    statement.setObject(
                            10,
                            wish.representativeSelection() == null
                                    ? null
                                    : wish.representativeSelection().name());
                    statement.setObject(11, court == null ? null : court.number());
                    statement.setObject(12, court == null ? null : court.date());
                    statement.setObject(13, court == null ? null : court.court());
                    statement.setObject(14, court == null ? null : court.fileId());
                    statement.setObject(15, utc(wish.signedAt()));
                    statement.setLong(16, wish.signedCopyFileId());
                    statement.setString(17, wish.source().name());
                    statement.setLong(18, wish.recordedBy());
                    statement.setObject(19, utc(wish.recordedAt()));
                    return statement;
                },
                keys);
        long id = keys.getKey().longValue();
        this.opinions.add(WISH_TYPE, id, opinions, wish.recordedBy(), wish.recordedAt());
        return id;
    }

    /**
     * Kiểm chứng bản Nháp (Q-412, FR-023p): ghi đủ nội dung phiên bản vào chính dòng Nháp, chuyển Hiệu lực kèm người, thời
     * điểm kiểm chứng (giữ id, người lập), ghi các ý kiến khác. Người gọi đã chuyển phiên bản Hiệu lực cũ sang Được thay thế.
     */
    public void activateDraft(
            long draftId, NewEndOfLifeWish wish, List<WishOpinion> opinions, long verifiedBy, Instant verifiedAt) {
        CourtDecisionRef court = wish.courtDecision();
        int updated = jdbc.update(
                "UPDATE wish SET choice = ?, first_contact = ?, note = ?, respondent_type = ?, respondent_family_member_id = ?,"
                        + " relationship = ?, signer_type = ?, signer_family_member_id = ?,"
                        + " representative_selection = ?, court_decision_number = ?, court_decision_date = ?,"
                        + " court_decision_court = ?, court_decision_file_id = ?, signed_at = ?, signed_copy_file_id = ?,"
                        + " source = ?, draft_opinions = NULL, status = 'ACTIVE', verified_by = ?, verified_at = ?"
                        + " WHERE id = ? AND kind = 'END_OF_LIFE' AND status = 'DRAFT'",
                wish.choice().name(),
                wish.firstContact(),
                wish.note(),
                wish.respondentType().name(),
                wish.respondentFamilyMemberId(),
                wish.relationship(),
                wish.signerType().name(),
                wish.signerFamilyMemberId(),
                wish.representativeSelection() == null
                        ? null
                        : wish.representativeSelection().name(),
                court == null ? null : court.number(),
                court == null ? null : court.date(),
                court == null ? null : court.court(),
                court == null ? null : court.fileId(),
                utc(wish.signedAt()),
                wish.signedCopyFileId(),
                wish.source().name(),
                verifiedBy,
                utc(verifiedAt),
                draftId);
        if (updated != 1) {
            throw new IllegalStateException("Bản Nháp " + draftId + " không còn ở Nháp");
        }
        this.opinions.add(WISH_TYPE, draftId, opinions, verifiedBy, verifiedAt);
    }

    /** Người cao tuổi của phiếu ở mọi trạng thái, kể cả Nháp (quyền tải tệp). */
    public Optional<Long> residentIdOf(long id) {
        return jdbc
                .queryForList("SELECT resident_id FROM wish WHERE id = ? AND kind = 'END_OF_LIFE'", Long.class, id)
                .stream()
                .findFirst();
    }

    public Optional<EndOfLifeWish> find(long id) {
        return jdbc.query(SELECT + " AND id = ?", (rs, i) -> map(rs), id).stream()
                .findFirst();
    }

    public Optional<EndOfLifeWish> findActive(long residentId) {
        return jdbc
                .query(SELECT + " AND resident_id = ? AND status = 'ACTIVE'", (rs, i) -> map(rs), residentId)
                .stream()
                .findFirst();
    }

    /** Người cao tuổi có phiếu Hiệu lực trong {@code residentIds}, một câu cho cả danh sách hồ sơ. */
    public Set<Long> residentsWithActive(Collection<Long> residentIds) {
        if (residentIds.isEmpty()) return Set.of();
        return Set.copyOf(jdbc.queryForList(
                "SELECT DISTINCT resident_id FROM wish WHERE kind = 'END_OF_LIFE' AND status = 'ACTIVE' AND resident_id IN ("
                        + String.join(",", Collections.nCopies(residentIds.size(), "?")) + ")",
                Long.class,
                residentIds.toArray()));
    }

    /** Lịch sử phiếu của người cao tuổi, mới nhất trước (FR-023b). */
    public List<EndOfLifeWish> listByResident(long residentId) {
        return jdbc.query(SELECT + " AND resident_id = ? ORDER BY id DESC", (rs, i) -> map(rs), residentId);
    }

    /** Chuyển phiên bản Hiệu lực sang Được thay thế; {@link #supersededBy} điền bản mới sau khi bản mới được thêm. */
    public int supersede(long id) {
        return jdbc.update(
                "UPDATE wish SET status = 'SUPERSEDED' WHERE id = ? AND kind = 'END_OF_LIFE' AND status = 'ACTIVE'",
                id);
    }

    public void supersededBy(long id, long newId) {
        jdbc.update("UPDATE wish SET superseded_by_id = ? WHERE id = ?", newId, id);
    }

    private EndOfLifeWish map(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        CourtDecisionRef court = rs.getString("court_decision_number") == null
                ? null
                : new CourtDecisionRef(
                        rs.getString("court_decision_number"),
                        rs.getObject("court_decision_date", LocalDate.class),
                        rs.getString("court_decision_court"),
                        rs.getObject("court_decision_file_id", Long.class));
        String selection = rs.getString("representative_selection");
        return new EndOfLifeWish(
                id,
                rs.getLong("resident_id"),
                WishChoice.valueOf(rs.getString("choice")),
                rs.getString("first_contact"),
                rs.getString("note"),
                WishSignerType.valueOf(rs.getString("respondent_type")),
                rs.getObject("respondent_family_member_id", Long.class),
                rs.getString("relationship"),
                rs.getObject("assessing_doctor_id", Long.class),
                rs.getObject("can_self_determine", Boolean.class),
                instantOrNull(rs.getObject("assessed_at", LocalDateTime.class)),
                rs.getString("support_method"),
                rs.getObject("review_date", LocalDate.class),
                WishSignerType.valueOf(rs.getString("signer_type")),
                rs.getObject("signer_family_member_id", Long.class),
                selection == null ? null : RepresentativeSelection.valueOf(selection),
                court,
                opinions.list(WISH_TYPE, id),
                rs.getObject("signed_at", LocalDateTime.class).toInstant(ZoneOffset.UTC),
                rs.getLong("signed_copy_file_id"),
                WishRecordSource.valueOf(rs.getString("source")),
                WishStatus.valueOf(rs.getString("status")),
                rs.getLong("recorded_by"),
                rs.getObject("recorded_at", LocalDateTime.class).toInstant(ZoneOffset.UTC),
                rs.getObject("verified_by", Long.class),
                rs.getObject("verified_at", LocalDateTime.class) == null
                        ? null
                        : rs.getObject("verified_at", LocalDateTime.class).toInstant(ZoneOffset.UTC));
    }

    private static LocalDateTime utc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private static Instant instantOrNull(LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }
}
