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
    /** BF-02 bước 1: ca sắp tới còn người cao tuổi chưa có người chăm sóc phụ trách (Trưởng tầng) */
    SHIFT_ASSIGNMENT,
    /** Phiếu đối chiếu thuốc chờ Bác sĩ xác nhận, bị trả lại (Q-515) */
    MEDICATION_RECONCILIATION,
    /** BF-03: thực đơn tuần chờ người duyệt công bố hoặc trả lại (Q-521) */
    WEEKLY_MENU,
    /** Người cao tuổi cần Bác sĩ lập hoặc sửa kế hoạch chăm sóc (hàng chờ FR-059, 2026-12-11) */
    CARE_PLAN_REVIEW,
    /** BF-08: yêu cầu điều chỉnh hợp đồng chờ Hành chính hoàn thiện, sửa lại hoặc ghi nhận phụ lục đã ký */
    RESIDENCY_CHANGE,
    /** BF-08 bước 1: đánh giá lại ra mức khác, Hành chính chưa lập yêu cầu đổi mức (kiểm thử 2026-12-17) */
    CARE_LEVEL_CHANGE,
    /** BF-09 bước 7: bảng chi phí chờ Quản lý viện chốt, mỗi kỳ một việc (kiểm thử 2026-12-15) */
    COST_STATEMENT,
    /** BF-09: đề nghị mua hộ chờ đồng ý, Quản lý viện quyết định thay người đại diện được (kiểm thử 2026-12-15) */
    PURCHASE_ASSISTANCE,
    /** BF-12: ngoại lệ đón chờ Quản lý viện duyệt (kiểm thử 2026-12-15) */
    PICKUP_EXCEPTION,
    /** BF-05: giường chờ xác nhận sẵn sàng (kiểm thử 2026-12-15) */
    BED_READINESS,
    /** BF-06: cảnh báo, sự cố chưa ai tiếp nhận đã tới cấp của Trưởng tầng, Quản lý viện (kiểm thử 2026-12-15) */
    ALERT,
    INCIDENT,
    /** BR-75, 009 FR-027: lượt nhắc gọi điện đang nhắc đúng người xem, gộp một việc (kiểm thử 2026-12-15) */
    CALL_REMINDER,
    /** BF-10 qua đời: danh sách việc sau qua đời còn mục Chưa hoàn thành (Q-542) */
    POST_DEATH,
    /** BF-09, BF-10: bảng chi phí Chờ chốt của Quản lý viện (Q-542) */
    COST_CLOSING
}
