package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.billing.internal.finalperiod.domain.FinalPeriodCondition;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FinalPeriodConditionTest {
    private final LocalDate day = LocalDate.of(2026, 11, 20);

    @Test
    void FR_034a_requiresFinalizedStatementAndEveryRequiredDay() {
        assertThat(FinalPeriodCondition.reasons(false, Set.of(day), Set.of(day), false, List.of()))
                .isNotEmpty();
        assertThat(FinalPeriodCondition.reasons(true, Set.of(day), Set.of(), false, List.of()))
                .isNotEmpty();
        assertThat(FinalPeriodCondition.reasons(true, Set.of(day), Set.of(day), false, List.of()))
                .isEmpty();
    }

    @Test
    void FR_035_overdueDayMustAlsoHaveFinalizedFee() {
        assertThat(FinalPeriodCondition.reasons(true, Set.of(day, day.plusDays(1)), Set.of(day), false, List.of()))
                .isNotEmpty();
    }

    @Test
    void FR_029_onlyEndingAffectingAdjustmentsBlock() {
        assertThat(FinalPeriodCondition.reasons(true, Set.of(day), Set.of(day), true, List.of()))
                .isNotEmpty();
        assertThat(FinalPeriodCondition.reasons(true, Set.of(day), Set.of(day), false, List.of()))
                .isEmpty();
    }

    // Góp ý demo BF-10 (2026-11-29): bảng thường tháng trước của người đó chưa chốt thì điều kiện chưa đạt
    @Test
    void openRegularStatementBeforeEnd_blocks_namingTheMonth() {
        assertThat(FinalPeriodCondition.reasons(true, Set.of(day), Set.of(day), false, List.of(YearMonth.of(2026, 10))))
                .containsExactly("Bảng chi phí 10/2026 chưa chốt");
    }
}
