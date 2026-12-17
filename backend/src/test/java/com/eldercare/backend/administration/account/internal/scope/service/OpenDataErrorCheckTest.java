package com.eldercare.backend.administration.account.internal.scope.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.internal.scope.domain.PermissionDataErrorContent;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.shared.api.SimpleRecordApi;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * CHK059: lần kiểm phạm vi đọc được người cao tuổi thì đóng lỗi dữ liệu đang mở của người đó. Kiểm còn lỗi mở không bằng
 * một câu đọc chung kết nối với nơi gọi; chỉ khi có mới mở transaction riêng để đóng (đo 2026-12-02: mỗi lần kiểm một
 * transaction riêng, 16 transaction cho 2 hồ sơ ở {@code GET /residents}).
 */
class OpenDataErrorCheckTest {

    @Test
    @SuppressWarnings("unchecked")
    void CHK059_hasOpenOnlyForTheRecordWithAnOpenError() throws Exception {
        var records = mock(SimpleRecordApi.class);
        Instant now = Instant.parse("2026-12-02T00:00:00Z");
        when(records.listByStatus(eq(PermissionDataErrorContent.KIND), any()))
                .thenReturn(List.of(new SimpleRecord<>(
                        1,
                        null,
                        null,
                        PermissionDataErrorContent.OPEN,
                        new PermissionDataErrorContent("M05.BED_ALLOCATION", 9L, "MISSING", now, now, 1, null),
                        null,
                        null,
                        "k",
                        null,
                        now,
                        1,
                        0)));
        var errors = new PermissionDataErrors(
                records,
                new BusinessTime(Clock.systemUTC()),
                mock(ApplicationEventPublisher.class),
                mock(AuditLogApi.class));

        assertThat(errors.hasOpen(9)).isTrue();
        assertThat(errors.hasOpen(8)).isFalse();
        // Không tách khỏi transaction của nơi gọi: tách thì mỗi yêu cầu cần hai kết nối, cạn pool khi tải song song
        assertThat(PermissionDataErrors.class
                        .getMethod("hasOpen", long.class)
                        .getAnnotation(Transactional.class)
                        .propagation())
                .isEqualTo(Propagation.SUPPORTS);
    }
}
