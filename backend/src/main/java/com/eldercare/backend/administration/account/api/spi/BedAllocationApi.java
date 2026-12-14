package com.eldercare.backend.administration.account.api.spi;

import com.eldercare.backend.administration.account.api.dto.ScopeFilter;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;

/**
 * SPI: phân bổ giường cho phạm vi dữ liệu (FR-029, FR-030). Khai báo ở 002 để tránh vòng M15 ↔ M03; M03 (003) cài
 * (002 contracts/module-interfaces.md mục 2; 003 contracts mục 1.1).
 */
public interface BedAllocationApi {

    /** Phân bổ đang hiệu lực của người cao tuổi tại thời điểm đã cho. */
    Optional<BedAllocationView> openAt(long residentId, Instant at);

    /** Người cao tuổi có phân bổ đang hiệu lực trong tập tầng/khu vực, phòng của bộ lọc tại thời điểm đã cho. */
    Set<Long> residentsIn(ScopeFilter scope, Instant at);

    /**
     * Tầng/khu vực của khu nghỉ bán trú của người cao tuổi không có phân bổ giường đang hiệu lực tại thời điểm đã cho (Q-403,
     * 014 FR-036: "tầng của người đó" của người bán trú); rỗng khi không phải người bán trú hoặc nguồn chưa cài.
     */
    default Optional<Long> dayCareFloorAt(long residentId, Instant at) {
        return Optional.empty();
    }

    /** Tầng/khu vực của người cao tuổi tại thời điểm đã cho: tầng của giường, không có giường thì tầng khu nghỉ bán trú. */
    /** Tầng của giường gần nhất đã đóng; dùng cho việc còn lại sau khi người cao tuổi rời viện (Q-536). */
    default Optional<Long> lastFloorOf(long residentId) {
        return Optional.empty();
    }

    static Optional<Long> floorAt(BedAllocationApi beds, long residentId, Instant at) {
        return beds.openAt(residentId, at)
                .map(BedAllocationView::floorAreaId)
                .or(() -> beds.dayCareFloorAt(residentId, at));
    }
}
