package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.billing.internal.period.domain.StatementSubmitWindow;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;

/**
 * Góp ý demo BF-10 (2026-11-29, E): bảng thường chốt khi đã qua ngày cuối tháng, hoặc từ ngày kết thúc dự kiến (ngày qua
 * đời) của người có hồ sơ kết thúc; bảng kỳ cuối chỉ chốt từ ngày kết thúc dự kiến; bảng bổ sung bất kỳ lúc nào.
 */
class StatementSubmitWindowTest {
    private static final YearMonth NOV = YearMonth.of(2026, 11);
    private static final YearMonth DEC = YearMonth.of(2026, 12);
    private static final LocalDate END = LocalDate.of(2026, 12, 8);

    private static String check(String type, boolean finalPeriod, YearMonth month, LocalDate stop, String today) {
        return StatementSubmitWindow.blockedReason(type, finalPeriod, month, stop, LocalDate.parse(today));
    }

    @Test
    void regular_withoutEnding_onlyAfterMonthEnd() {
        assertThat(check("REGULAR", false, NOV, null, "2026-11-29")).isEqualTo("Chưa qua ngày cuối của bảng");
        assertThat(check("REGULAR", false, NOV, null, "2026-12-01")).isNull();
    }

    @Test
    void regular_withEnding_fromExpectedEndDate_evenBeforeMonthEnd() {
        assertThat(check("REGULAR", false, NOV, LocalDate.of(2026, 11, 20), "2026-11-19"))
                .isEqualTo("Chưa qua ngày cuối của bảng");
        assertThat(check("REGULAR", false, NOV, LocalDate.of(2026, 11, 20), "2026-11-20"))
                .isNull();
    }

    @Test
    void finalPeriod_onlyFromExpectedEndDate() {
        assertThat(check("REGULAR", true, DEC, END, "2026-11-29"))
                .isEqualTo("Chưa tới ngày kết thúc dự kiến 08/12/2026");
        assertThat(check("REGULAR", true, DEC, END, "2026-12-08")).isNull();
        assertThat(check("REGULAR", true, DEC, END, "2026-12-10")).isNull();
    }

    @Test
    void supplementary_anytime() {
        assertThat(check("SUPPLEMENTARY", false, NOV, null, "2026-11-02")).isNull();
    }
}
