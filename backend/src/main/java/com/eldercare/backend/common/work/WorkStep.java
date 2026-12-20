package com.eldercare.backend.common.work;

/** Bước của việc, theo thứ tự của luồng (000 FR-075). */
public enum WorkStep {
    CONTACTS,
    ASSESSMENT,
    BED,
    CONTRACT,
    DEPOSIT,
    COMPLETE_ADMISSION,
    APPROVE,
    ACCEPT_SWAP,
    CONFIRM_HANDOVER,
    APPROVE_PURCHASE,
    RECORD_PURCHASE,
    RECONCILE_PURCHASE,
    RESOLVE_DISCREPANCY,
    ENDING_COSTS,
    ENDING_BELONGINGS,
    ENDING_MEDICATION,
    ENDING_HANDOVER,
    ENDING_SETTLEMENT,
    COMPLETE_ENDING,
    CONFIRM_FAMILY_REQUEST,
    CONFIRM_STAY,
    HANDLE_FEEDBACK,
    COUNT_INVENTORY,
    ASSIGN_CARE,
    CONFIRM_RECONCILIATION,
    REVISE_RECONCILIATION,
    PUBLISH_MENU,
    REVIEW_CARE_PLAN,
    COMPLETE_CHANGE_REQUEST,
    REVISE_CHANGE_REQUEST,
    SIGN_ADDENDUM,
    /** Bác sĩ đánh giá lại mức chăm sóc theo đề nghị đổi mức của gia đình (Q-561, Q-564) */
    REASSESS_CARE_LEVEL,
    /**
     * Bác sĩ đã đánh giá lại mức chăm sóc của nháp: Hành chính mở phiếu để tiếp tục (D yêu cầu 2026-12-19). Trùng mức đề nghị
     * thì hoàn thiện, gửi duyệt; khác mức mà yêu cầu lập tại quầy thì báo gia đình tiếp tục hoặc hủy.
     */
    CARE_LEVEL_ASSESSED,
    /** Bác sĩ ghi quyết định của người đại diện khi mức đánh giá khác mức đề nghị (Q-565; D yêu cầu 2026-12-20) */
    DECIDE_CARE_LEVEL,
    FINALIZE_STATEMENTS,
    DECIDE_PURCHASE_ASSISTANCE,
    DECIDE_PICKUP_EXCEPTION,
    CONFIRM_BED_READY,
    RECEIVE_ALERT,
    ASSIGN_ALERT,
    RECEIVE_INCIDENT,
    ASSIGN_INCIDENT,
    RECORD_CALL,
    /** Quản lý viện duyệt và chốt bảng chi phí (Q-542) */
    FINALIZE_STATEMENT
}
