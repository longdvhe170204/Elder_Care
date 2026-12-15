package com.eldercare.backend.support.fake.administration;

import com.eldercare.backend.administration.account.api.dto.ScopeFilter;
import com.eldercare.backend.administration.account.api.spi.BedAllocationApi;
import com.eldercare.backend.administration.account.api.spi.BedAllocationView;
import com.eldercare.backend.administration.account.api.spi.InvalidPermissionDataException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Bản giả {@link BedAllocationApi} (003 cài): phân bổ test đặt sẵn, không xét thời điểm trừ khi đặt bằng {@link #allocateFrom}. */
public class FakeBedAllocations implements BedAllocationApi {

    private final Map<Long, BedAllocationView> allocations = new HashMap<>();
    private final Map<Long, InvalidPermissionDataException> invalid = new HashMap<>();
    private final Map<Long, Long> dayCareFloors = new HashMap<>();
    private final Map<Long, Instant> openFrom = new HashMap<>();
    private final Map<Long, Long> lastFloors = new HashMap<>();

    public FakeBedAllocations allocate(long residentId, BedAllocationView allocation) {
        allocations.put(residentId, allocation);
        invalid.remove(residentId);
        openFrom.remove(residentId);
        return this;
    }

    /** Phân bổ bắt đầu từ {@code from}: {@link #openAt} trước thời điểm đó trả rỗng (nhận giường giữa ca). */
    public FakeBedAllocations allocateFrom(long residentId, BedAllocationView allocation, Instant from) {
        allocate(residentId, allocation);
        openFrom.put(residentId, from);
        return this;
    }

    /** Người bán trú không có giường, khu nghỉ ở tầng {@code floorAreaId} (Q-403). */
    public FakeBedAllocations dayCare(long residentId, long floorAreaId) {
        dayCareFloors.put(residentId, floorAreaId);
        return this;
    }

    @Override
    public Optional<Long> dayCareFloorAt(long residentId, Instant at) {
        return allocations.containsKey(residentId)
                ? Optional.empty()
                : Optional.ofNullable(dayCareFloors.get(residentId));
    }

    public FakeBedAllocations release(long residentId) {
        var released = allocations.remove(residentId);
        if (released != null) lastFloors.put(residentId, released.floorAreaId());
        openFrom.remove(residentId);
        return this;
    }

    /** Dữ liệu nguồn lỗi: {@link #openAt} của người cao tuổi này ném lỗi (002 FR-041b). */
    public FakeBedAllocations invalid(long residentId, String errorKind) {
        invalid.put(residentId, new InvalidPermissionDataException("M03.BED_ALLOCATION", errorKind, residentId));
        return this;
    }

    @Override
    public Optional<BedAllocationView> openAt(long residentId, Instant at) {
        if (invalid.containsKey(residentId)) {
            throw invalid.get(residentId);
        }
        var from = openFrom.get(residentId);
        if (from != null && at.isBefore(from)) return Optional.empty();
        return Optional.ofNullable(allocations.get(residentId));
    }

    @Override
    public Optional<Long> lastFloorOf(long residentId) {
        return Optional.ofNullable(lastFloors.get(residentId));
    }

    @Override
    public Set<Long> residentsIn(ScopeFilter scope, Instant at) {
        return allocations.entrySet().stream()
                .filter(e -> scope.facilityWide()
                        || scope.floorAreaIds().contains(e.getValue().floorAreaId())
                        || scope.roomIds().contains(e.getValue().roomId()))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }
}
