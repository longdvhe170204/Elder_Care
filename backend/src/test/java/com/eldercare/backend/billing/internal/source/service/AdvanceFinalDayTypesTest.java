package com.eldercare.backend.billing.internal.source.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Chạy thử BF-10 (2026-12-01): bán trú kết thúc đúng ngày có lịch thì buổi của ngày kết thúc phải lập được trước để chốt
 * kỳ cuối, như ngày lưu trú của nội trú (BR-M11-08); trước đó bị chặn "Ngày chưa kết thúc" nên không kết thúc được.
 */
class AdvanceFinalDayTypesTest {

    @Test
    void BR_M11_08_endingDaySessionOfDayCareMayBeBilledInAdvance() {
        assertThat(SourceCostCommands.advanceType("RESIDENCY_DAY")).isTrue();
        assertThat(SourceCostCommands.advanceType("DAY_CARE_SESSION")).isTrue();
        assertThat(SourceCostCommands.advanceType("DOSE")).isFalse();
    }
}
