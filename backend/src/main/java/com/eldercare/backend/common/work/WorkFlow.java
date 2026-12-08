package com.eldercare.backend.common.work;

/** Luồng nghiệp vụ của việc (BF-01 = {@code ADMISSION}); thêm hằng khi có luồng mới (đổi api-000 cùng lúc). */
public enum WorkFlow {
    ADMISSION,
    /** Yêu cầu phê duyệt đang chờ người dùng duyệt (000 FR-075a), mọi luồng dùng vòng đời chung */
    APPROVAL,
    /** Luồng có nguồn việc riêng (000 FR-075b) */
    SHIFT_SWAP,
    HANDOVER,
    PROCUREMENT,
    RESIDENCY_ENDING,
    FAMILY_RIGHT_REQUEST,
    FAMILY_STAY,
    FEEDBACK,
    INVENTORY_CHECK,
    /** Phiếu đối chiếu thuốc chờ Bác sĩ xác nhận, bị trả lại (Q-507) */
    MEDICATION_RECONCILIATION
}
