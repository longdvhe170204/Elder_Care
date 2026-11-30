package com.eldercare.backend.resident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.web.VersionEtag;
import com.eldercare.backend.resident.api.dto.CommandContext;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import com.eldercare.backend.resident.api.dto.StatusCommand;
import com.eldercare.backend.resident.api.dto.Warning;
import com.eldercare.backend.resident.api.dto.WishRecordSource;
import com.eldercare.backend.resident.api.spi.StatusTransitionParticipant;
import com.eldercare.backend.resident.internal.health.domain.InitialHealthRecordContent;
import com.eldercare.backend.resident.internal.health.service.InitialHealthRecordService;
import com.eldercare.backend.resident.internal.health.service.InitialHealthRecordService.RecordView;
import com.eldercare.backend.resident.internal.wish.domain.EndOfLifeWish;
import com.eldercare.backend.resident.internal.wish.domain.TreatmentWishStatus;
import com.eldercare.backend.resident.internal.wish.domain.WishStatus;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Q-476 (chủ dự án chốt 2026-11-30; FR-017, FR-018b, FR-023n, FR-023r): phần Hành chính ghi theo lời gia đình khi người
 * cao tuổi Đang tiếp nhận có hiệu lực ngay. Phiếu nguyện vọng là phiên bản Hiệu lực, không có nhận định tự quyết; hồ sơ sức
 * khỏe ban đầu không có bước xác nhận, Bác sĩ sửa trực tiếp; Hoàn tất tiếp nhận không còn cảnh báo chưa xác nhận, chưa
 * kiểm chứng.
 */
@AutoConfigureMockMvc
@WithMockUser
class Q_476_FamilyDeclaredEffectiveIT extends WishTestBase {

    @Autowired
    InitialHealthRecordService records;

    @Autowired
    MockMvc mvc;

    @Autowired
    List<StatusTransitionParticipant> participants;

    private long admittingResident() {
        long id = newResident();
        setStatus(id, "ADMISSION_IN_PROGRESS");
        return id;
    }

    @Test
    void FR_023n_officeRecordsEndOfLifeWish_activeAtOnce_withoutSelfDetermination() {
        long residentId = admittingResident();
        user.set(office.user());

        EndOfLifeWish wish =
                wishes.record(target(residentId), command(residentId).build(), WishRecordSource.ADMISSION);

        assertThat(wish.status()).isEqualTo(WishStatus.ACTIVE);
        assertThat(wish.recordedBy()).isEqualTo(office.accountId());
        assertThat(wish.canSelfDetermine()).isNull();
        assertThat(wish.reviewDate()).isNull();
        assertThat(wishes.hasActive(residentId)).isTrue();
        assertThat(wishes.get(target(residentId)).current())
                .map(EndOfLifeWish::id)
                .contains(wish.id());
        // Hành chính khác không thấy nội dung phiếu (FR-023q)
        user.set(users.staff(Role.OFFICE_STAFF).user());
        assertThat(wishes.get(target(residentId)).current()).isEmpty();
        // Hết Đang tiếp nhận thì Hành chính không ghi nữa (chú thích ⁵²)
        setStatus(residentId, "IN_RESIDENCE");
        user.set(office.user());
        assertThatThrownBy(() ->
                        wishes.record(target(residentId), command(residentId).build(), WishRecordSource.FAMILY_REQUEST))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void FR_023n_officeRecordsTreatmentWish_activeAtOnce() {
        long residentId = admittingResident();
        long child = relatedFamilyMember(residentId);
        user.set(office.user());

        var result = treatments.record(
                target(residentId), new TreatmentCommandBuilder().notify(child).build());

        assertThat(result.wish().status()).isEqualTo(TreatmentWishStatus.ACTIVE);
        assertThat(treatments.hasActive(residentId)).isTrue();
    }

    @Test
    void FR_017_healthRecord_hasNoConfirmStep_doctorEditsTheOfficeRecord() {
        long residentId = admittingResident();
        user.set(office.user());
        RecordView saved = records.saveDraft(target(residentId), null, content("Đi lại có gậy", "Tập đi sau tai biến"));
        assertThat(saved.confirmed()).isFalse();
        assertThat(saved.content().initialNeedsNote()).isEqualTo("Tập đi sau tai biến");

        user.set(doctor.user());
        RecordView edited = records.saveDraft(
                target(residentId), VersionEtag.of(saved.version()), content("Đi lại cần người dìu", null));

        assertThat(edited.content().mobility()).isEqualTo("Đi lại cần người dìu");
        assertThat(edited.confirmed()).isFalse();
        assertThat(InitialHealthRecordService.class.getMethods())
                .noneMatch(m -> m.getName().equals("confirm"));
    }

    @Test
    void FR_023r_completeAdmission_hasNoUnconfirmedOrUnverifiedWarnings() {
        long residentId = admittingResident();
        user.set(office.user());
        records.saveDraft(target(residentId), null, content("Tự đi lại", null));

        List<String> codes = participants.stream()
                .filter(p -> p.getClass().getSimpleName().startsWith("M01StatusParticipant"))
                .findFirst()
                .orElseThrow()
                .warnings(new CommandContext(
                        residentId,
                        ResidentStatus.ADMISSION_IN_PROGRESS,
                        StatusCommand.COMPLETE_ADMISSION,
                        office.user(),
                        Instant.now(),
                        null))
                .stream()
                .map(Warning::code)
                .toList();

        assertThat(codes).noneMatch(c -> c.startsWith("UNVERIFIED") || c.startsWith("UNCONFIRMED"));
    }

    /**
     * Hành chính không đọc hồ sơ sức khỏe ban đầu sau tiếp nhận (Q-400) nhưng hồ sơ người cao tuổi có cờ
     * {@code hasInitialHealthRecord} để Hồ sơ tiếp nhận ghi bước sức khỏe Xong (lỗi demo 2026-12-01: hiện "Chưa làm").
     */
    @Test
    void Q_400_officeSeesInitialHealthFlag_afterAdmission() throws Exception {
        long residentId = admittingResident();
        user.set(doctor.user());
        records.saveDraft(target(residentId), null, content("Tự đi lại", null));
        setStatus(residentId, "IN_RESIDENCE");

        user.set(office.user());
        assertThat(records.get(target(residentId))).isEmpty();
        mvc.perform(get("/api/v1/residents/" + residentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasInitialHealthRecord").value(true));
    }

    private static InitialHealthRecordContent content(String mobility, String needsNote) {
        return new InitialHealthRecordContent("O+", mobility, null, null, needsNote, null, "Amlodipin 5mg");
    }
}
