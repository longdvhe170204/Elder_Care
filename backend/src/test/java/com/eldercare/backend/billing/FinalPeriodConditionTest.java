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

    // Chạy thử BF-10 (2026-12-01): bán trú kết thúc được dù chưa có khoản phí buổi nào; buổi đã điểm danh phải có khoản
    // thuộc bảng đã chốt như ngày lưu trú của nội trú
    @Test
    void FR_034a_dayCareSessionWithoutFinalizedFee_blocks() {
        assertThat(FinalPeriodCondition.reasons(true, Set.of(), Set.of(), Set.of(day), Set.of(), false, List.of()))
                .containsExactly("Còn buổi bán trú chưa có khoản phí thuộc bảng đã chốt");
        assertThat(FinalPeriodCondition.reasons(true, Set.of(), Set.of(), Set.of(day), Set.of(day), false, List.of()))
                .isEmpty();
    }

    // Góp ý demo BF-10 (2026-11-29): bảng thường tháng trước của người đó chưa chốt thì điều kiện chưa đạt
    @Test
    void openRegularStatementBeforeEnd_blocks_namingTheMonth() {
        assertThat(FinalPeriodCondition.reasons(true, Set.of(day), Set.of(day), false, List.of(YearMonth.of(2026, 10))))
                .containsExactly("Bảng chi phí 10/2026 chưa chốt");
    }
}
