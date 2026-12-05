package com.eldercare.backend.incident.internal.emergency.service;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.common.document.FacilityInfo;
import com.eldercare.backend.health.api.FacilityContactApi;
import org.springframework.stereotype.Component;

/**
 * Thông tin viện cho quy trình khẩn cấp (gọi 115, phiếu tóm tắt chuyển viện): tên, địa chỉ lấy từ thông tin viện trên
 * chứng từ (CFG-M11-11); số điện thoại lấy từ số liên hệ của viện, cùng nguồn với nút SOS của người cao tuổi
 * ({@link FacilityContactApi}) để màn nhân viên và app của cụ không lệch nhau. Chưa cấu hình số liên hệ thì giữ số ghi
 * trên chứng từ (nếu có).
 */
@Component
class EmergencyFacilityInfo {
    private final ParameterApi parameters;
    private final FacilityContactApi contact;

    EmergencyFacilityInfo(ParameterApi parameters, FacilityContactApi contact) {
        this.parameters = parameters;
        this.contact = contact;
    }

    /** Thông tin viện kèm số điện thoại liên hệ; {@code null} khi chưa có thông tin nào. */
    FacilityInfo current() {
        var value = parameters.read(ParameterCode.CFG_M11_11);
        FacilityInfo base = value.isSet() ? value.asTable(FacilityInfo.class) : null;
        String phone = contact.current().phoneNumber();
        if (phone == null || phone.isBlank()) return base;
        if (base == null) return new FacilityInfo(null, null, null, phone, null);
        return new FacilityInfo(base.name(), base.address(), base.taxCode(), phone, base.logoFileId());
    }
}
