package com.eldercare.backend.roombedallocation.api;

import java.time.LocalDate;
import java.util.Set;

/**
 * 004 Q-548 (D chốt 2026-12-21): loại phòng đang có giường Trống mà người đang ở chuyển tới được vào ngày hiệu lực, theo
 * điều kiện chuyển giường theo lịch (tầng đúng mức chăm sóc, giới tính, loại lưu trú...). Chỉ đọc.
 */
public interface RoomTypeAvailabilityApi {
    Set<Long> roomTypeIdsWithFreeBed(long residentId, LocalDate effectiveDate);

    /**
     * Như trên cho người chưa có giường (bán trú đổi sang nội trú): điều kiện đặt trước phân bổ đầu tiên (mục 1.4a),
     * {@code shortTerm} là nội trú ngắn ngày, ngược lại dài ngày.
     */
    Set<Long> roomTypeIdsWithFreeBedForFirstAllocation(long residentId, LocalDate effectiveDate, boolean shortTerm);

    /** Người đang ở đã có phân bổ Tương lai (lịch chuyển giường chờ thực hiện): chưa chuyển thêm được. */
    boolean hasPendingTransfer(long residentId);
}
