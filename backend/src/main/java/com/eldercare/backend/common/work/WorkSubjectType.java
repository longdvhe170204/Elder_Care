package com.eldercare.backend.common.work;

public enum WorkSubjectType {
    ADMISSION_APPLICATION,
    RESIDENT,
    APPROVAL_REQUEST,
    SHIFT_SWAP,
    HANDOVER,
    PROCUREMENT_REQUEST,
    RESIDENCY_ENDING,
    FAMILY_RIGHT_REQUEST,
    FAMILY_STAY,
    FEEDBACK,
    INVENTORY_CHECK,
    SHIFT,
    MEDICATION_RECONCILIATION,
    WEEKLY_MENU,
    /** Kế hoạch chăm sóc của một người cao tuổi; mã đối tượng là mã người cao tuổi */
    CARE_PLAN,
    /** Yêu cầu điều chỉnh hợp đồng (BF-08); mã đối tượng là mã yêu cầu phê duyệt */
    RESIDENCY_CHANGE_REQUEST,
    /** Cần lập yêu cầu đổi mức chăm sóc; mã đối tượng là mã người cao tuổi */
    CARE_LEVEL_CHANGE,
    /** Kỳ chi phí còn bảng chờ chốt */
    COST_PERIOD,
    PURCHASE_ASSISTANCE_REQUEST,
    PICKUP_EXCEPTION,
    BED,
    ALERT,
    INCIDENT,
    CALL_REMINDER,
    /** Bản ghi qua đời (BF-10, Q-542); mã đối tượng là mã bản ghi qua đời */
    DEATH_RECORD,
    /** Bảng chi phí kỳ cuối hoặc bổ sung (Q-542); mã đối tượng là mã bảng */
    COST_STATEMENT
}
