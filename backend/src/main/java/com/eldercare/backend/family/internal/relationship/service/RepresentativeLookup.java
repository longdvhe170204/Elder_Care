package com.eldercare.backend.family.internal.relationship.service;

import com.eldercare.backend.admission.api.dto.RepresentativeDetails;
import com.eldercare.backend.admission.api.spi.RepresentativePort;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.family.api.FamilyRightsApi;
import com.eldercare.backend.family.api.dto.IdDocumentView;
import com.eldercare.backend.family.internal.relationship.domain.FamilyRelationship;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Bản cài {@code NguoiDaiDienPort} của 004 (012 T006; contracts mục 1.1, research F-04). Ngày hôm nay xét tại lúc gọi;
 * ngày khác xét tại cuối ngày đó.
 */
@Service
class RepresentativeLookup implements RepresentativePort {

    private final RelationshipQueries queries;
    private final BusinessTime time;
    private final FamilyRightsApi rights;

    RepresentativeLookup(RelationshipQueries queries, BusinessTime time, FamilyRightsApi rights) {
        this.queries = queries;
        this.time = time;
        this.rights = rights;
    }

    @Override
    public boolean isActiveRepresentative(long familyMemberId, long residentId, LocalDate date) {
        Instant endOfDay = time.startOfDay(date.plusDays(1)).minusNanos(1000);
        Instant now = time.now();
        return queries.representativeAt(familyMemberId, residentId, now.isBefore(endOfDay) ? now : endOfDay);
    }

    @Override
    public boolean hasRepresentative(long residentId) {
        return queries.activeOfResident(residentId).stream().anyMatch(FamilyRelationship::representative);
    }

    @Override
    public Optional<Long> activeRepresentative(long residentId) {
        return queries.activeOfResident(residentId).stream()
                .filter(FamilyRelationship::representative)
                .map(FamilyRelationship::familyMemberId)
                .findFirst();
    }

    @Override
    public List<RepresentativeDetails> activeRepresentatives(long residentId) {
        return rights.representatives(residentId).stream()
                .map(m -> new RepresentativeDetails(
                        m.familyMemberId(),
                        m.fullName(),
                        m.phoneNumber(),
                        m.relationship(),
                        rights.idDocument(m.familyMemberId())
                                .map(IdDocumentView::number)
                                .orElse(null)))
                .toList();
    }
}
