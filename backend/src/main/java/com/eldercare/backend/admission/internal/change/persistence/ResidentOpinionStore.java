package com.eldercare.backend.admission.internal.change.persistence;

import com.eldercare.backend.admission.internal.change.domain.ResidentOpinion;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/**
 * Ý kiến người cao tuổi về yêu cầu thay đổi lưu trú ({@code residency_change_resident_opinion}, nhóm 3, chỉ thêm; FR-043h)
 * và dấu nội dung lúc người đại diện gửi qua cổng ({@code residency_change_portal_digest}, ghi một lần; FR-043i).
 */
@Repository
public class ResidentOpinionStore {

    private final JdbcTemplate jdbc;

    ResidentOpinionStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Thêm ý kiến; trả id. */
    public long insert(
            long approvalRequestId,
            long residentId,
            ResidentOpinion.Opinion opinion,
            ResidentOpinion.Source source,
            String note,
            Long evidenceFileId,
            String contentDigest,
            long recordedBy,
            Instant at) {
        var keys = new GeneratedKeyHolder();
        jdbc.update(
                connection -> {
                    var statement = connection.prepareStatement(
                            "INSERT INTO residency_change_resident_opinion (approval_request_id, resident_id, opinion,"
                                    + " source, note, evidence_file_id, content_digest, recorded_by, recorded_at)"
                                    + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                            java.sql.Statement.RETURN_GENERATED_KEYS);
                    statement.setLong(1, approvalRequestId);
                    statement.setLong(2, residentId);
                    statement.setString(3, opinion.name());
                    statement.setString(4, source.name());
                    statement.setObject(5, note);
                    statement.setObject(6, evidenceFileId);
                    statement.setString(7, contentDigest);
                    statement.setLong(8, recordedBy);
                    statement.setObject(9, LocalDateTime.ofInstant(at, ZoneOffset.UTC));
                    return statement;
                },
                keys);
        return keys.getKey().longValue();
    }

    /** Yêu cầu chứa ý kiến (quyền tải tệp bằng chứng). */
    public Optional<Long> requestOf(long opinionId) {
        return jdbc
                .queryForList(
                        "SELECT approval_request_id FROM residency_change_resident_opinion WHERE id = ?",
                        Long.class,
                        opinionId)
                .stream()
                .findFirst();
    }

    /** Mọi ý kiến của yêu cầu, mới nhất trước. */
    public List<ResidentOpinion> ofRequest(long approvalRequestId) {
        return jdbc.query(
                "SELECT * FROM residency_change_resident_opinion WHERE approval_request_id = ?"
                        + " ORDER BY recorded_at DESC, id DESC",
                (rs, i) -> map(rs),
                approvalRequestId);
    }

    /** Ý kiến hiện hành (mới nhất). */
    public Optional<ResidentOpinion> current(long approvalRequestId) {
        return ofRequest(approvalRequestId).stream().findFirst();
    }

    /** Dấu nội dung lúc người đại diện gửi qua cổng; ghi lặp thì giữ dấu đầu. */
    public void savePortalDigest(long approvalRequestId, String digest, Instant at) {
        jdbc.update(
                "INSERT IGNORE INTO residency_change_portal_digest (approval_request_id, digest, created_at)"
                        + " VALUES (?, ?, ?)",
                approvalRequestId,
                digest,
                LocalDateTime.ofInstant(at, ZoneOffset.UTC));
    }

    public Optional<String> portalDigest(long approvalRequestId) {
        return jdbc
                .queryForList(
                        "SELECT digest FROM residency_change_portal_digest WHERE approval_request_id = ?",
                        String.class,
                        approvalRequestId)
                .stream()
                .findFirst();
    }

    private static ResidentOpinion map(ResultSet rs) throws SQLException {
        return new ResidentOpinion(
                rs.getLong("id"),
                rs.getLong("approval_request_id"),
                rs.getLong("resident_id"),
                ResidentOpinion.Opinion.valueOf(rs.getString("opinion")),
                ResidentOpinion.Source.valueOf(rs.getString("source")),
                rs.getString("note"),
                rs.getString("content_digest"),
                rs.getLong("recorded_by"),
                rs.getObject("recorded_at", LocalDateTime.class).toInstant(ZoneOffset.UTC),
                rs.getObject("evidence_file_id", Long.class));
    }
}
