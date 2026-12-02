package com.eldercare.backend.incident.api;

import com.eldercare.backend.incident.api.dto.AlertHandoverView;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** 007 mục 1.5: đọc nguồn và chuyển trách nhiệm cùng transaction của 008. */
public interface AlertHandoverApi {
    List<AlertHandoverView> open(long floorAreaId, long shiftId);

    record SourceRef(String group, long id) {}

    Map<SourceRef, AlertHandoverView> currentStatus(Collection<SourceRef> sources);

    void onHandoverConfirmed(long handoverId, long previousShiftId, Long nextShiftId, long floorAreaId);

    /** Q-467: cảnh báo, sự cố đang mở mà tài khoản đang phụ trách. */
    default List<SourceRef> heldBy(long accountId) {
        return List.of();
    }

    /** Q-476: chỉ lấy mục của tầng mà đơn đang bàn giao. */
    default List<SourceRef> heldBy(long accountId, long floorAreaId) {
        return heldBy(accountId);
    }

    /** Q-467: lý do tài khoản nhận không phụ trách được các mục còn mở; rỗng là được. */
    default List<String> takeoverProblems(Collection<SourceRef> sources, long toAccountId) {
        return List.of();
    }

    /** Q-467, MANDATORY: đổi người phụ trách các mục còn mở và còn của người giao, kèm ghi chú. */
    default void transferHeld(Collection<SourceRef> sources, long fromAccountId, long toAccountId, String note) {}
}
