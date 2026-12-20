package com.eldercare.backend.billing.balance;

import static com.eldercare.backend.billing.balance.BalanceEntries.entry;
import static com.eldercare.backend.billing.balance.DocumentReaders.pdfText;
import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.billing.balance.internal.document.domain.PaymentNoticeData.TypeTotal;
import com.eldercare.backend.billing.balance.internal.settlement.domain.SettlementStatementData;
import com.eldercare.backend.billing.balance.internal.settlement.service.SettlementStatementDocument;
import com.eldercare.backend.billing.balance.internal.transaction.domain.Ledger;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 017 T032 phần dựng file (FR-034, BR-M11-22; quickstart Q17 → Q21): bảng quyết toán PDF. */
class SettlementStatementDocumentTest {

    private static SettlementStatementData data(boolean exception, long remaining) {
        return data(exception, remaining, null);
    }

    private static SettlementStatementData data(
            boolean exception, long remaining, List<SettlementStatementData.PeriodCosts> periods) {
        return new SettlementStatementData(
                3,
                Instant.parse("2026-11-05T03:00:00Z"),
                "Trần Thị Kế Toán",
                "Nguyễn Thị Ánh",
                "Nguyễn Văn Con",
                "Nội trú dài hạn",
                "HD-2026-0042",
                LocalDate.of(2026, 1, 15),
                LocalDate.of(2026, 12, 31),
                "Hết hạn hợp đồng",
                List.of(new TypeTotal("Phí lưu trú", 4_500_000), new TypeTotal("Thuốc", 120_000)),
                4_620_000,
                6_000_000,
                3_000_000,
                1_000_000,
                500_000,
                List.of(
                        entry(7, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 2_000_000, "2026-10-28", "09:00"),
                        entry(7, Ledger.DEPOSIT, TransactionType.DEPOSIT_REFUND, -500_000, "2026-11-04", "10:00")),
                remaining,
                exception,
                periods);
    }

    @Test
    void BR_63_pdfCarriesPartiesAmountsVersionAndNotAnInvoiceLine() {
        String pdf = pdfText(SettlementStatementDocument.pdf(data(false, 0)));

        assertThat(pdf)
                .contains("BẢNG QUYẾT TOÁN")
                .contains("Nguyễn Thị Ánh")
                .contains("Nguyễn Văn Con")
                .contains("Nội trú dài hạn")
                .contains("HD-2026-0042")
                .contains("15/01/2026")
                .contains("31/12/2026")
                .contains("Hết hạn hợp đồng")
                .contains("Phí lưu trú")
                .contains("4.620.000")
                .contains("3.000.000")
                .contains("2.000.000")
                .contains("Trần Thị Kế Toán")
                .contains("05/11/2026")
                .contains("Phiên bản 3")
                .contains("Chứng từ này không thay thế hóa đơn");
    }

    /** Góp ý demo BF-10 (2026-12-01, E): bảng quyết toán không in tên, địa chỉ, mã số thuế, điện thoại của viện. */
    @Test
    void pdfHasNoFacilityHeader() {
        String pdf = pdfText(SettlementStatementDocument.pdf(data(false, 0)));

        assertThat(pdf).doesNotContain("Địa chỉ:").doesNotContain("Mã số thuế:").doesNotContain("Điện thoại:");
    }

    /**
     * Q-556, nhóm chốt 2026-12-19, 2026-12-20: mọi kỳ của lần gom nằm trong một bảng, mỗi tháng một dòng gộp rồi các loại
     * chi phí, cuối bảng là tổng; bảng bổ sung cùng tháng cộng chung, không ghi loại bảng.
     */
    @Test
    void Q_556_listsEveryPeriodOfTheEndingGather() {
        String pdf = pdfText(SettlementStatementDocument.pdf(data(
                false,
                0,
                List.of(
                        new SettlementStatementData.PeriodCosts(
                                "2026-10",
                                "Bảng thường",
                                List.of(new TypeTotal("Suất ăn người thân", 300_000)),
                                300_000),
                        new SettlementStatementData.PeriodCosts(
                                "2026-11",
                                "Bảng kỳ cuối",
                                List.of(new TypeTotal("Phí lưu trú", 4_500_000), new TypeTotal("Thuốc", 120_000)),
                                4_620_000),
                        new SettlementStatementData.PeriodCosts(
                                "2026-11", "Bảng bổ sung", List.of(new TypeTotal("Thuốc", 30_000)), 30_000)))));

        assertThat(pdf)
                .containsPattern("Tháng 10/2026\\s*Suất ăn người thân\\s*300\\.000 đ\\s*Tháng 11/2026\\s*Phí lưu trú"
                        + "\\s*4\\.500\\.000 đ\\s*Thuốc\\s*150\\.000 đ\\s*Tổng\\s*4\\.950\\.000 đ")
                .containsOnlyOnce("Tháng 11/2026")
                .doesNotContainIgnoringCase("kỳ cuối")
                .doesNotContain("Bảng thường", "Bảng bổ sung")
                .doesNotContain("Cộng tháng");
    }

    /** Phiên bản chụp trước Q-556 không có danh sách kỳ: một bảng theo loại. */
    @Test
    void Q_556_withoutPeriods_listsTotalsByType() {
        String pdf = pdfText(SettlementStatementDocument.pdf(data(false, 0)));

        assertThat(pdf)
                .contains("Phí lưu trú")
                .containsPattern("Tổng\\s*4\\.620\\.000 đ")
                .doesNotContainIgnoringCase("kỳ cuối");
    }

    /** Nhóm chốt 2026-12-19: không in số dư trước quyết toán. */
    @Test
    void pdfHasNoBalanceBeforeSettlement() {
        String pdf = pdfText(SettlementStatementDocument.pdf(data(false, 0)));

        assertThat(pdf).doesNotContain("Số dư trước quyết toán").doesNotContain("6.000.000");
    }

    @Test
    void FR_034_transactionTypesArePrintedInVietnamese() {
        String pdf = pdfText(SettlementStatementDocument.pdf(data(false, 0)));

        assertThat(pdf).contains("Nộp tiền mặt").contains("Hoàn tiền cọc");
        assertThat(pdf).doesNotContain("CASH_PAYMENT").doesNotContain("DEPOSIT_REFUND");
    }

    @Test
    void BR_63_remainingAndExceptionAreShownOnlyWhenPresent() {
        String clean = pdfText(SettlementStatementDocument.pdf(data(false, 0)));
        String debt = pdfText(SettlementStatementDocument.pdf(data(true, -1_500_000)));
        String refund = pdfText(SettlementStatementDocument.pdf(data(true, 800_000)));

        assertThat(clean).doesNotContain("ngoại lệ").doesNotContain("Còn nợ").doesNotContain("Còn phải hoàn");
        assertThat(debt).contains("ngoại lệ").contains("Còn nợ").contains("1.500.000");
        assertThat(refund).contains("Còn phải hoàn").contains("800.000");
    }
}
