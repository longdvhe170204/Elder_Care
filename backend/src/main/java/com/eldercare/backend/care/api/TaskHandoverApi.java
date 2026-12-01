package com.eldercare.backend.care.api;

import com.eldercare.backend.care.api.dto.TaskHandoverView;
import com.eldercare.backend.common.Role;
import java.util.*;

/** 005 mục 1.5; chủ phần C cài và giữ bản giả dùng chung. */
public interface TaskHandoverApi {
    List<TaskHandoverView> unclosed(long floorAreaId, long shiftId);

    Map<Long, TaskHandoverView> currentStatus(Collection<Long> taskIds);
    /** MANDATORY: ghi lịch sử cùng lệnh thêm mục của 008. */
    void recordedInHandover(long handoverId, Collection<Long> taskIds);

    /** Q-467: công việc chưa đóng của nhân viên trong ca (Chưa đến hạn, Đến hạn, Quá hạn). */
    default List<Long> openOf(long shiftId, long staffId) {
        return List.of();
    }

    /** Q-467: lý do người nhận không nhận được (vai trò, chứng chỉ); rỗng là nhận được. Việc đã đóng không tính. */
    default List<String> takeoverProblems(Collection<Long> taskIds, long toStaffId, Set<Role> toRoles) {
        return List.of();
    }

    /** Q-467, MANDATORY: đổi người làm; bỏ qua việc đã đóng hoặc không còn của người giao. */
    default void transfer(Collection<Long> taskIds, long fromStaffId, long toStaffId) {}
    /** Q-476: chuyển cả ca sở hữu để người nhận ở ca sau thấy việc trên checklist; giữ giờ dự kiến. */
    default void transfer(Collection<Long> ids, long fromStaffId, long toStaffId, long receivingShiftId) {
        transfer(ids, fromStaffId, toStaffId);
    }
}
