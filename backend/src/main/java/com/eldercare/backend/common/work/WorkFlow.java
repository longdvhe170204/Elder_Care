package com.eldercare.backend.common.work;

/** Luồng nghiệp vụ của việc (BF-01 = {@code ADMISSION}); thêm hằng khi có luồng mới (đổi api-000 cùng lúc). */
public enum WorkFlow {
    ADMISSION,
    /** Yêu cầu phê duyệt đang chờ người dùng duyệt (000 FR-075a), mọi luồng dùng vòng đời chung */
    APPROVAL
}
