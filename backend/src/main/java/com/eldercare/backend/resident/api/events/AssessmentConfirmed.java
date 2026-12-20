package com.eldercare.backend.resident.api.events;

import com.eldercare.backend.resident.api.dto.CareLevel;
import java.time.Instant;

/**
 * Bác sĩ xác nhận một lần đánh giá lại khi người cao tuổi đã lưu trú (Q-564, D chốt 2026-12-19): đánh giá lại không còn
 * thay thế yêu cầu đổi mức đang mở, không nhắc Hành chính lập yêu cầu. 004 nghe để so với yêu cầu đổi mức của gia đình
 * đang chờ đánh giá và với mức hợp đồng, rồi báo gia đình, Hành chính.
 */
public record AssessmentConfirmed(long residentId, long assessmentId, CareLevel careLevel, Instant at) {}
