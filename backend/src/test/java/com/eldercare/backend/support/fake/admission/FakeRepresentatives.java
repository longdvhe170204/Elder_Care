package com.eldercare.backend.support.fake.admission;

import com.eldercare.backend.admission.api.dto.RepresentativeDetails;
import com.eldercare.backend.admission.api.spi.RepresentativePort;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Bản giả {@link RepresentativePort} (012 cài): mặc định chưa ai có người đại diện. */
public class FakeRepresentatives implements RepresentativePort {

    private final Map<Long, Set<Long>> representatives = new HashMap<>();

    public FakeRepresentatives representative(long residentId, long familyMemberId) {
        representatives.computeIfAbsent(residentId, id -> new HashSet<>()).add(familyMemberId);
        return this;
    }

    public FakeRepresentatives reset() {
        representatives.clear();
        return this;
    }

    @Override
    public boolean isActiveRepresentative(long familyMemberId, long residentId, LocalDate date) {
        return representatives.getOrDefault(residentId, Set.of()).contains(familyMemberId);
    }

    @Override
    public boolean hasRepresentative(long residentId) {
        return !representatives.getOrDefault(residentId, Set.of()).isEmpty();
    }

    @Override
    public Optional<Long> activeRepresentative(long residentId) {
        return representatives.getOrDefault(residentId, Set.of()).stream().findFirst();
    }

    @Override
    public List<RepresentativeDetails> activeRepresentatives(long residentId) {
        return representatives.getOrDefault(residentId, Set.of()).stream()
                .sorted()
                .map(id -> new RepresentativeDetails(id, "Người đại diện " + id, null, null, null))
                .toList();
    }
}
