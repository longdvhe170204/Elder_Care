package com.eldercare.backend.admission.api.dto;

import com.eldercare.backend.administration.account.api.spi.FamilyRelationshipType;

/**
 * Người đại diện hiệu lực in ở phần Bên B của bản hợp đồng (Q-482): họ tên, điện thoại, quan hệ với người cao tuổi, số giấy
 * tờ tùy thân đã đăng ký ({@code null} khi chưa có). Số giấy tờ là dữ liệu cá nhân.
 */
public record RepresentativeDetails(
        long familyMemberId,
        String fullName,
        String phoneNumber,
        FamilyRelationshipType relationship,
        String idDocumentNumber) {}
