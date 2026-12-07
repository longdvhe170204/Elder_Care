package com.eldercare.backend.resident;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.HealthItemCheckSource;
import com.eldercare.backend.resident.api.dto.HealthItemType;
import com.eldercare.backend.resident.internal.assessment.domain.Assessment;
import com.eldercare.backend.resident.internal.assessment.domain.AssessmentStatus;
import com.eldercare.backend.resident.internal.assessment.domain.AssessmentType;
import com.eldercare.backend.resident.internal.health.domain.HealthItem;
import com.eldercare.backend.resident.internal.health.domain.HealthItemStatus;
import com.eldercare.backend.resident.internal.health.domain.InitialHealthRecord;
import com.eldercare.backend.resident.internal.health.domain.InitialHealthRecordContent;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** FR-009, FR-012, FR-014 (002): các nhánh còn lại của lớp domain module Hồ sơ người cao tuổi. */
class ResidentRemainingDomainBranchTest {
    private static final Instant T0 = Instant.parse("2026-11-04T08:00:00Z");

    private static HealthItem item(HealthItemType type, Long allergenId) {
        return new HealthItem(1L, type, allergenId, "ghi chú", 2L, 3L, 4L, T0);
    }

    // ---- HealthItem
    // -----------------------------------------------------------------------------------------------------

    @Test
    void newItem_onlyAnAllergyWithAKnownAllergenWaitsForTheAutomaticChecks() {
        var checkable = item(HealthItemType.ALLERGY, 9L);
        var freeText = item(HealthItemType.ALLERGY, null);
        var chronic = item(HealthItemType.CHRONIC_CONDITION, 9L);

        assertThat(checkable.isPendingCheck()).isTrue();
        assertThat(checkable.isNotAutoChecked()).isFalse();
        assertThat(freeText.isPendingCheck()).isFalse();
        assertThat(freeText.isNotAutoChecked()).isTrue();
        assertThat(chronic.isPendingCheck()).isFalse();
        assertThat(chronic.isNotAutoChecked()).isFalse();
    }

    @Test
    void markChecked_clearsOnlyTheCheckOfTheGivenSourceAndReturnsWhetherItWasPending() {
        var health = item(HealthItemType.ALLERGY, 9L);

        assertThat(health.markChecked(HealthItemCheckSource.MEDICATION)).isTrue();
        assertThat(health.isPendingCheck()).isTrue();
        assertThat(health.markChecked(HealthItemCheckSource.MEDICATION)).isFalse();
        assertThat(health.markChecked(HealthItemCheckSource.NUTRITION)).isTrue();
        assertThat(health.isPendingCheck()).isFalse();
        assertThat(health.markChecked(HealthItemCheckSource.NUTRITION)).isFalse();
    }

    @Test
    void markChecked_nutritionFirstLeavesTheMedicationCheckPending() {
        var health = item(HealthItemType.ALLERGY, 9L);

        health.markChecked(HealthItemCheckSource.NUTRITION);

        assertThat(health.isPendingCheck()).isTrue();
        assertThat(health.markChecked(HealthItemCheckSource.MEDICATION)).isTrue();
    }

    @Test
    void isActive_isFalseOnceTheItemIsExcluded() {
        var health = item(HealthItemType.MEDICAL_HISTORY, null);

        assertThat(health.isActive()).isTrue();
        assertThat(health.getStatus()).isEqualTo(HealthItemStatus.ACTIVE);

        health.exclude(7L, T0.plusSeconds(60), "nhập nhầm");

        assertThat(health.isActive()).isFalse();
        assertThat(health.getExcludedBy()).isEqualTo(7L);
        assertThat(health.getExclusionReason()).isEqualTo("nhập nhầm");
        assertThat(health.getRecordedAt()).isEqualTo(T0);
    }

    // ---- Assessment
    // -----------------------------------------------------------------------------------------------------

    @Test
    void assessment_startsAsADraftAndMovesToConfirmedOrDiscarded() {
        var draft = new Assessment(1L, AssessmentType.INITIAL, "cơ sở", 2L, T0);
        var confirmed = new Assessment(1L, AssessmentType.INITIAL, "cơ sở", 2L, T0);
        var discarded = new Assessment(1L, AssessmentType.REASSESSMENT, "cơ sở", 2L, T0);

        confirmed.confirm(3L, T0.plusSeconds(60));
        discarded.discard(3L, T0.plusSeconds(60), "sai");

        assertThat(draft.isDraft()).isTrue();
        assertThat(draft.isConfirmed()).isFalse();
        assertThat(confirmed.isDraft()).isFalse();
        assertThat(confirmed.isConfirmed()).isTrue();
        assertThat(confirmed.getConfirmedBy()).isEqualTo(3L);
        assertThat(discarded.isDraft()).isFalse();
        assertThat(discarded.isConfirmed()).isFalse();
        assertThat(discarded.getStatus()).isEqualTo(AssessmentStatus.DISCARDED);
    }

    @Test
    void editDraft_replacesTheCareNeedsWithTheGivenSet() {
        var assessment = new Assessment(1L, AssessmentType.INITIAL, "cơ sở", 2L, T0);

        assessment.editDraft("cơ sở 2", "nhận xét", "lưu ý", CareLevel.REGULAR, Set.of(1L, 2L));
        assessment.editDraft("cơ sở 3", "nhận xét", "lưu ý", CareLevel.SPECIAL, Set.of(2L, 3L));

        assertThat(assessment.getCareNeedIds()).containsExactlyInAnyOrder(2L, 3L);
        assertThat(assessment.getCareLevel()).isEqualTo(CareLevel.SPECIAL);
    }

    // ---- InitialHealthRecord ------------------------------------------------------------------------------------

    @Test
    void isConfirmed_dependsOnTheConfirmationTime() {
        var content = new InitialHealthRecordContent("A", "đi lại", "tự chăm sóc", "tỉnh", "nhu cầu", "ăn", "thuốc");
        var draft = new InitialHealthRecord(1L, content, 2L, T0);
        var confirmed = new InitialHealthRecord(5L, 1L, content, 2L, T0, 3L, T0.plusSeconds(60), 1);

        assertThat(draft.isConfirmed()).isFalse();
        assertThat(confirmed.isConfirmed()).isTrue();
        assertThat(confirmed.getConfirmedBy()).isEqualTo(3L);
        assertThat(draft.content()).isEqualTo(content);
    }
}
