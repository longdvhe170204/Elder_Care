package com.eldercare.backend.medication.api;

import com.eldercare.backend.medication.api.dto.PrnGuidanceView;
import java.util.List;

/**
 * Hướng dẫn dùng thuốc khi cần theo lời gia đình cho cổng người thân (Q-512). Module gọi (012) kiểm người gọi là người
 * đại diện hiện tại của người cao tuổi trước khi gọi.
 */
public interface PrnGuidanceApi {

    /** Đơn dùng khi cần theo hướng dẫn gia đình còn Hiệu lực, Chờ hiệu lực hoặc Tạm dừng của người cao tuổi. */
    List<PrnGuidanceView> guidance(long residentId);

    /**
     * Người đại diện xác nhận (agree) hoặc báo sai hướng dẫn; mỗi đơn một ý kiến (409 GUIDANCE_DECISION_ALREADY_RECORDED).
     * Báo sai thì báo Điều dưỡng phụ trách và Bác sĩ trực xem lại đơn; không tự ngừng đơn.
     */
    void decide(long residentId, long prescriptionId, long familyMemberId, boolean agree, String note);
}
