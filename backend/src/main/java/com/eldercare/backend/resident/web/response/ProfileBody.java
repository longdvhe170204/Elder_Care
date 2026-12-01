package com.eldercare.backend.resident.web.response;

import com.eldercare.backend.administration.account.api.FieldGroup;
import com.eldercare.backend.administration.account.api.SelfHiddenFields;
import com.eldercare.backend.administration.account.api.VisibilityTarget;
import com.eldercare.backend.administration.account.api.dto.InfoGroup;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import com.eldercare.backend.resident.internal.profile.service.ResidentProfileService;
import com.eldercare.backend.resident.internal.profile.service.ResidentProfileService.ProfileView;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Hồ sơ cho nhân viên (contracts/api-001.yaml, schema {@code Profile}). Danh sách để rỗng nhu cầu, lưu ý chăm sóc, mục
 * sức khỏe; chi tiết nạp bằng {@link #withDetail}; loại hình lưu trú thuộc 004. {@code hasEndOfLifeWish} và
 * {@code hasTreatmentWish}, {@code hasInitialHealthRecord} là cờ có/không (FR-023e, FR-023m; Hồ sơ tiếp nhận của
 * Hành chính, Q-400) nên không gắn nhóm; {@code hiddenFields} do 002 điền khi
 * tuần tự hóa. Lưu ý chăm sóc hiện cho mọi nhân viên xem được hồ sơ (FR-009); người thân không có lưu ý và nhu cầu
 * (schema {@code FamilyProfile}).
 */
@Schema(name = "Profile")
public record ProfileBody(
        Long id,
        String profileCode,
        PersonalInfoBody personalInfo,
        ResidentStatus status,
        Instant statusSince,
        String currentResidenceType,

        @FieldGroup(InfoGroup.CARE_LEVEL) @Schema(allowableValues = {"BASIC", "REGULAR", "SPECIAL"})
        String currentCareLevel,

        @FieldGroup(InfoGroup.HEALTH) List<String> careNeeds,
        String careNote,
        @FieldGroup(InfoGroup.HEALTH) List<HealthItemBody> activeHealthItems,
        Boolean hasActiveConsent,
        Boolean hasEndOfLifeWish,
        Boolean hasTreatmentWish,
        Boolean hasInitialHealthRecord,
        Long previousProfileId,
        Set<String> allowedCommands,
        List<String> hiddenFields,
        @JsonIgnore @Schema(hidden = true) Target target,
        @JsonIgnore @Schema(hidden = true) boolean familyViewer)
        implements VisibilityTarget, SelfHiddenFields {

    /**
     * {@code hasTreatmentWish} là {@code null} khi người xem không có quyền với nội dung phiếu và không phải Hành chính
     * (Kế toán không có cờ, FR-023m).
     */
    public static ProfileBody of(
            ProfileView view,
            Set<String> allowedCommands,
            boolean hasActiveConsent,
            boolean hasEndOfLifeWish,
            Boolean hasTreatmentWish,
            Boolean hasInitialHealthRecord,
            boolean familyViewer) {
        return new ProfileBody(
                view.id(),
                view.profileCode(),
                PersonalInfoBody.of(view.personalInfo(), view.id()),
                view.status(),
                view.statusSince(),
                null,
                view.currentCareLevel(),
                List.of(),
                null,
                List.of(),
                hasActiveConsent,
                hasEndOfLifeWish,
                hasTreatmentWish,
                hasInitialHealthRecord,
                view.previousProfileId(),
                allowedCommands,
                List.of(),
                ResidentProfileService.target(view.id()),
                familyViewer);
    }

    /** Phần chi tiết của {@code GET /residents/{id}}: mục sức khỏe Hiệu lực, nhu cầu và lưu ý của lần Đã xác nhận gần nhất. */
    public ProfileBody withDetail(List<HealthItemBody> healthItems, List<String> needs, String note) {
        return new ProfileBody(
                id,
                profileCode,
                personalInfo,
                status,
                statusSince,
                currentResidenceType,
                currentCareLevel,
                needs,
                note,
                healthItems,
                hasActiveConsent,
                hasEndOfLifeWish,
                hasTreatmentWish,
                hasInitialHealthRecord,
                previousProfileId,
                allowedCommands,
                hiddenFields,
                target,
                familyViewer);
    }

    /** Loại lưu trú hiện hành từ hợp đồng Hiệu lực của 004 (api-001 {@code currentResidenceType}, FR-051). */
    public ProfileBody withResidenceType(String residenceType) {
        return new ProfileBody(
                id,
                profileCode,
                personalInfo,
                status,
                statusSince,
                residenceType,
                currentCareLevel,
                careNeeds,
                careNote,
                activeHealthItems,
                hasActiveConsent,
                hasEndOfLifeWish,
                hasTreatmentWish,
                hasInitialHealthRecord,
                previousProfileId,
                allowedCommands,
                hiddenFields,
                target,
                familyViewer);
    }

    @Override
    @JsonIgnore
    public Target visibilityTarget() {
        return target;
    }

    /**
     * Cờ phiếu nguyện vọng khi điều trị không theo nhóm thông tin nên module tự khai (FR-023m, research H-18): {@code null}
     * là người xem không được thấy cờ, 002 bỏ trường và ghi {@code hasTreatmentWish} vào {@code hiddenFields}.
     */
    @Override
    @JsonIgnore
    public Set<String> selfHiddenFields() {
        Set<String> hidden = new HashSet<>();
        if (hasTreatmentWish == null) {
            hidden.add("hasTreatmentWish");
        }
        if (familyViewer) {
            hidden.add("careNote");
            hidden.add("careNeeds");
        }
        return hidden;
    }
}
