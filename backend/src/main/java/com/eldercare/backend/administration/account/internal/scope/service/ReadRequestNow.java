package com.eldercare.backend.administration.account.internal.scope.service;

import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Mốc "bây giờ" của kiểm quyền, kiểm phạm vi: trong một yêu cầu đọc (GET), danh sách kiểm cho từng dòng, mốc lấy một lần
 * để phân bổ giường tại mốc đó đọc một lần (đo 2026-12-02: Điều dưỡng {@code GET /residents} 25 lần đọc phân bổ ở các
 * mốc lệch vài mili giây); yêu cầu kế tiếp lấy mốc mới (FR-033). Ngoài yêu cầu đọc thì là {@link BusinessTime#now()}.
 */
public final class ReadRequestNow {
    private static final String KEY = ReadRequestNow.class.getName();

    private ReadRequestNow() {}

    public static Instant of(BusinessTime time) {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes request)
                || !"GET".equals(request.getRequest().getMethod())) return time.now();
        Object now = request.getAttribute(KEY, RequestAttributes.SCOPE_REQUEST);
        if (now == null) {
            now = time.now();
            request.setAttribute(KEY, now, RequestAttributes.SCOPE_REQUEST);
        }
        return (Instant) now;
    }
}
