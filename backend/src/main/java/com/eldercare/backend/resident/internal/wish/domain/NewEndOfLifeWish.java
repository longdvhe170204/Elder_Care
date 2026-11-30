package com.eldercare.backend.resident.internal.wish.domain;

import com.eldercare.backend.resident.api.dto.CourtDecisionRef;
import com.eldercare.backend.resident.api.dto.RepresentativeSelection;
import com.eldercare.backend.resident.api.dto.WishChoice;
import com.eldercare.backend.resident.api.dto.WishRecordSource;
import com.eldercare.backend.resident.api.dto.WishSignerType;
import java.time.Instant;

/**
 * Dữ liệu một phiên bản mới của phiếu nguyện vọng cuối đời; {@code recordedAt} từ đồng hồ nghiệp vụ. Từ Q-468
 * (2026-11-30) phiên bản mới không có nhận định tự quyết: các cột nhận định để trống, chỉ phiên bản cũ còn giá trị.
 */
public record NewEndOfLifeWish(
        long residentId,
        WishChoice choice,
        String firstContact,
        String note,
        WishSignerType respondentType,
        Long respondentFamilyMemberId,
        String relationship,
        WishSignerType signerType,
        Long signerFamilyMemberId,
        RepresentativeSelection representativeSelection,
        CourtDecisionRef courtDecision,
        Instant signedAt,
        long signedCopyFileId,
        WishRecordSource source,
        long recordedBy,
        Instant recordedAt) {}
