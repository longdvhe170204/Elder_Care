package com.eldercare.backend.notification.internal.delivery.service;

import com.eldercare.backend.administration.account.api.spi.PasswordResetSmsPort;
import com.eldercare.backend.notification.api.spi.SmsProvider;
import com.eldercare.backend.notification.api.spi.SmsResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Gửi mã đặt lại mật khẩu của 002 qua nhà cung cấp tin nhắn (002 T105; FR-052a, Q-06, Q-399). Gửi thẳng tới số trong
 * hồ sơ, không qua chọn kênh và nhật ký gửi của thông báo (mã không được lưu); không gửi lại khi lỗi tạm, người dùng xin
 * mã mới. Nhà cung cấp "chưa cấu hình" thì chức năng ẩn.
 */
@Component
class PasswordResetSms implements PasswordResetSmsPort {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetSms.class);

    private final SmsProvider provider;

    PasswordResetSms(SmsProvider provider) {
        this.provider = provider;
    }

    @Override
    public boolean available() {
        return !(provider instanceof UnconfiguredSmsProvider);
    }

    @Override
    public boolean send(String phoneNumber, String content) {
        SmsResult result = provider.send(phoneNumber, content);
        if (result.outcome() == SmsResult.Outcome.SENT) {
            return true;
        }
        // Không ghi số, nội dung (có mã); chỉ mã lỗi nhà cung cấp để biết vì sao không gửi được (ví dụ eSMS 146 mẫu tin
        // chưa đăng ký, 103 hết tiền, 104 brandname sai).
        log.warn(
                "Không gửi được mã đặt lại mật khẩu: {} mã {} {}",
                result.outcome(),
                result.providerCode().orElse("-"),
                result.detail().orElse(""));
        return false;
    }
}
