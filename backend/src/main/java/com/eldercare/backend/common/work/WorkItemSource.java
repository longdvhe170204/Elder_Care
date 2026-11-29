package com.eldercare.backend.common.work;

import java.util.List;

/**
 * 000 FR-073, FR-074 (module-interfaces 1.9): nguồn "Việc của tôi" của một luồng, do module sở hữu luồng cài. Trả việc của
 * người dùng hiện tại (bean tự lấy {@code CurrentUser}, tự kiểm quyền và phạm vi), tính tại lúc gọi; chỉ đọc, không ghi.
 */
public interface WorkItemSource {

    List<WorkItem> items();
}
