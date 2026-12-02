package com.eldercare.backend.incident.internal.incident.persistence;

import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import java.time.Instant;

/** Sự cố đang mở của một người cao tuổi mà người nhà chưa được báo (nhắc quá hạn báo người nhà). */
public record FamilyNoticeCandidate(
        long id, long residentId, Long floorAreaId, IncidentLevel level, Instant createdAt) {}
