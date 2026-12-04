package com.eldercare.backend.billing.balance;

import static com.eldercare.backend.billing.balance.BalanceEntries.detailed;
import static com.eldercare.backend.billing.balance.BalanceEntries.entry;
import static com.eldercare.backend.billing.balance.DocumentReaders.excelCells;
import static com.eldercare.backend.billing.balance.DocumentReaders.pdfText;
import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.billing.balance.internal.export.domain.BalanceStatement;
import com.eldercare.backend.billing.balance.internal.export.domain.IncomeExpenseReport;
import com.eldercare.backend.billing.balance.internal.export.service.BalanceExportDocument;
import com.eldercare.backend.billing.balance.internal.export.service.BalanceExportDocument.Person;
import com.eldercare.backend.billing.balance.internal.export.service.BalanceExportDocument.ResidentStatement;
import com.eldercare.backend.billing.balance.internal.transaction.domain.BalanceEntry;
import com.eldercare.backend.billing.balance.internal.transaction.domain.Ledger;
import com.eldercare.backend.billing.balance.internal.transaction.domain.PaymentMethod;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionType;
import com.eldercare.backend.common.document.FacilityInfo;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.dhatim.fastexcel.reader.Sheet;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

/** 017 T038 phần dựng file (FR-025, SC-009; quickstart Q29, Q30): sao kê (Q-502) và tổng hợp số dư (Q-500, Q-501), Excel và PDF cùng số liệu. */
class BalanceExportDocumentTest {

    private static final FacilityInfo FACILITY = new FacilityInfo(
            "Viện dưỡng lão Bình An", "12 đường Hoà Bình, Hà Nội", "0101234567", "024 3999 8888", null);
    private static final LocalDate FROM = LocalDate.parse("2026-10-01");
    private static final LocalDate TO = LocalDate.parse("2026-10-31");

    private static final Person ANH = new Person("NCT-2026-000007", "Nguyễn Thị Ánh");
    private static final Instant MADE = BalanceEntries.at("2026-11-01", "09:15");

    private static ResidentStatement statement() {
        BalanceEntry paid =
                entry(7, Ledger.BALANCE, TransactionType.BANK_TRANSFER_PAYMENT, 2_000_000, "2026-10-05", "08:30");
        BalanceEntry deducted =
                entry(7, Ledger.BALANCE, TransactionType.STATEMENT_PAYMENT, -1_300_000, "2026-10-31", "22:00");
        BalanceEntry before = entry(7, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 1_000_000, "2026-09-20", "09:00");
        return new ResidentStatement(ANH, BalanceStatement.of(List.of(before, paid, deducted), FROM, TO));
    }

    @Test
    void FR_025_statementPdfAndExcelCarryTheSameFigures() {
        List<ResidentStatement> statements = List.of(statement());

        String pdf = pdfText(BalanceExportDocument.statementPdf(FACILITY, null, statements, FROM, TO, MADE));
        List<String> excel = excelCells(BalanceExportDocument.statementExcel(FACILITY, statements, FROM, TO, MADE));

        assertThat(pdf)
                .contains("Viện dưỡng lão Bình An")
                .contains("SAO KÊ SỐ DƯ")
                .contains("01/10/2026")
                .contains("31/10/2026")
                .contains("Nguyễn Thị Ánh")
                .contains("1.000.000")
                .contains("2.000.000")
                .contains("1.300.000")
                .contains("1.700.000");
        assertThat(excel).contains("1000000", "2000000", "1300000", "3000000", "1700000");
        assertThat(String.join("\n", excel)).contains("Nguyễn Thị Ánh");
    }

    @Test
    void FR_025_statementShowsTypeAndMethodInVietnamese() {
        List<ResidentStatement> statements = List.of(statement());

        String pdf = pdfText(BalanceExportDocument.statementPdf(FACILITY, null, statements, FROM, TO, MADE));
        List<String> excel = excelCells(BalanceExportDocument.statementExcel(FACILITY, statements, FROM, TO, MADE));

        for (String text : List.of(pdf, String.join("\n", excel))) {
            assertThat(text)
                    .contains("Sổ số dư", "Nộp chuyển khoản", "Thanh toán bảng chi phí", "Tiền mặt")
                    .doesNotContain("BALANCE", "BANK_TRANSFER_PAYMENT", "STATEMENT_PAYMENT", "CASH");
        }
    }

    /**
     * Q-502: khuôn sổ chi tiết: dòng đầu kỳ, tăng, giảm, số dư sau từng giao dịch, cộng phát sinh, cuối kỳ; diễn giải,
     * tham chiếu; mã hồ sơ, đơn vị tính, lúc lập, khối ký; phương thức chỉ in với giao dịch có tiền vào, ra.
     */
    @Test
    void Q_502_statementFollowsTheLedgerLayout() {
        BalanceEntry paid = detailed(
                entry(7, Ledger.BALANCE, TransactionType.BANK_TRANSFER_PAYMENT, 2_000_000, "2026-10-05", "08:30"),
                PaymentMethod.BANK_TRANSFER,
                "Mã GD ngân hàng FT26278",
                "Người nộp: Trần Văn Dũng");
        BalanceEntry adjusted = detailed(
                entry(7, Ledger.BALANCE, TransactionType.ADJUSTMENT, -200_000, "2026-10-10", "14:30"),
                PaymentMethod.OTHER,
                "Điều chỉnh giao dịch lúc 05/10/2026 08:30",
                "Lý do: Nhập thừa");
        BalanceEntry deducted = detailed(
                entry(7, Ledger.BALANCE, TransactionType.STATEMENT_PAYMENT, -1_300_000, "2026-10-31", "22:00"),
                PaymentMethod.INTERNAL,
                "Bảng chi phí tháng 10/2026",
                null);
        BalanceEntry before = entry(7, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 1_000_000, "2026-09-20", "09:00");
        List<ResidentStatement> statements = List.of(
                new ResidentStatement(ANH, BalanceStatement.of(List.of(before, paid, adjusted, deducted), FROM, TO)));

        String pdf = pdfText(BalanceExportDocument.statementPdf(FACILITY, null, statements, FROM, TO, MADE));
        String excel = String.join(
                "\n", excelCells(BalanceExportDocument.statementExcel(FACILITY, statements, FROM, TO, MADE)));

        for (String text : List.of(pdf, excel)) {
            assertThat(text)
                    .contains("Mã hồ sơ: NCT-2026-000007", "Đơn vị tính: đồng", "Lập lúc 01/11/2026 09:15")
                    .contains("A. Sổ số dư", "B. Sổ tiền cọc", "Không có tiền cọc trong khoảng.")
                    .contains("Diễn giải", "Tăng", "Giảm", "Số dư đầu kỳ", "Cộng phát sinh", "Số dư cuối kỳ")
                    .contains("Người nộp: Trần Văn Dũng", "Mã GD ngân hàng FT26278", "Lý do: Nhập thừa")
                    .contains("Điều chỉnh giao dịch lúc 05/10/2026 08:30", "Bảng chi phí tháng 10/2026")
                    .contains("Chuyển khoản", "Người lập biểu", "Kế toán")
                    .doesNotContain("Nội bộ", "Khác");
        }
        // số dư sau từng giao dịch: 1.000.000 → 3.000.000 → 2.800.000 → 1.500.000; cộng tăng 2.000.000, giảm 1.500.000
        assertThat(pdf).contains("3.000.000", "2.800.000", "1.500.000");
        assertThat(excel).contains("3000000", "2800000", "1500000");
    }

    @Test
    void Q_502_negativeClosingBalanceIsWrittenAsDebt() {
        BalanceEntry deducted =
                entry(7, Ledger.BALANCE, TransactionType.STATEMENT_PAYMENT, -300_000, "2026-10-31", "22:00");
        List<ResidentStatement> statements =
                List.of(new ResidentStatement(ANH, BalanceStatement.of(List.of(deducted), FROM, TO)));

        String pdf = pdfText(BalanceExportDocument.statementPdf(FACILITY, null, statements, FROM, TO, MADE));
        String excel = String.join(
                "\n", excelCells(BalanceExportDocument.statementExcel(FACILITY, statements, FROM, TO, MADE)));

        for (String text : List.of(pdf, excel)) {
            assertThat(text).contains("Còn nợ 300.000 đồng tại ngày 31/10/2026");
        }
    }

    /** Q-502: nhiều người thì mỗi người một trang PDF có đầu trang, tiêu đề riêng, một trang tính Excel theo mã hồ sơ. */
    @Test
    void Q_502_eachResidentGetsItsOwnPageAndSheet() throws Exception {
        ResidentStatement other = new ResidentStatement(
                new Person("NCT-2026-000008", "Lê Văn Bình"),
                BalanceStatement.of(
                        List.of(entry(8, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 500_000, "2026-10-02", "09:00")),
                        FROM,
                        TO));
        List<ResidentStatement> statements = List.of(statement(), other);

        byte[] pdf = BalanceExportDocument.statementPdf(FACILITY, null, statements, FROM, TO, MADE);
        PdfReader reader = new PdfReader(pdf);
        PdfTextExtractor extractor = new PdfTextExtractor(reader);
        assertThat(reader.getNumberOfPages()).isEqualTo(2);
        assertThat(extractor.getTextFromPage(1))
                .contains("SAO KÊ SỐ DƯ", "Nguyễn Thị Ánh")
                .doesNotContain("Lê Văn Bình");
        assertThat(extractor.getTextFromPage(2)).contains("SAO KÊ SỐ DƯ", "Viện dưỡng lão Bình An", "Lê Văn Bình");
        reader.close();

        byte[] xlsx = BalanceExportDocument.statementExcel(FACILITY, statements, FROM, TO, MADE);
        try (ReadableWorkbook workbook = new ReadableWorkbook(new ByteArrayInputStream(xlsx))) {
            assertThat(workbook.getSheets().map(Sheet::getName)).containsExactly("NCT-2026-000007", "NCT-2026-000008");
        }
    }

    private static final Instant CREATED = BalanceEntries.at("2026-11-01", "09:15");
    private static final Map<Long, Person> PEOPLE = Map.of(
            7L, new Person("NCT-2026-000007", "Nguyễn Thị Ánh"),
            8L, new Person("NCT-2026-000008", "Lê Văn Bình"),
            9L, new Person("NCT-2026-000009", "Phạm Thị Cúc"));

    private static IncomeExpenseReport report() {
        List<BalanceEntry> entries = List.of(
                entry(7, Ledger.BALANCE, TransactionType.CASH_PAYMENT, 55_000_000, "2026-10-02", "09:00"),
                entry(7, Ledger.BALANCE, TransactionType.STATEMENT_PAYMENT, -48_000_000, "2026-10-31", "22:00"),
                entry(7, Ledger.BALANCE, TransactionType.REFUND, -2_000_000, "2026-10-20", "09:00"),
                entry(8, Ledger.BALANCE, TransactionType.STATEMENT_PAYMENT, -1_500_000, "2026-10-31", "22:00"),
                entry(9, Ledger.BALANCE, TransactionType.STATEMENT_PAYMENT, -300_000, "2026-10-31", "22:00"));
        return IncomeExpenseReport.of(entries, Map.of(7L, 5_000_000L, 8L, -1_500_000L, 9L, -300_000L), FROM, TO);
    }

    @Test
    void FR_025_incomeExpensePdfAndExcelCarryTheSameFigures() {
        String pdf =
                pdfText(BalanceExportDocument.incomeExpensePdf(FACILITY, null, report(), PEOPLE, FROM, TO, CREATED));
        List<String> excel =
                excelCells(BalanceExportDocument.incomeExpenseExcel(FACILITY, report(), PEOPLE, FROM, TO, CREATED));

        assertThat(pdf)
                .contains("TỔNG HỢP SỐ DƯ")
                .contains("55.000.000")
                .contains("48.000.000")
                .contains("2.000.000")
                .contains("Lê Văn Bình")
                .contains("1.500.000")
                .contains("Phạm Thị Cúc");
        assertThat(excel)
                .contains("55000000", "48000000", "2000000", "Lê Văn Bình", "1500000", "Phạm Thị Cúc", "300000");
    }

    /** Q-501: khuôn bảng tổng hợp công nợ: đơn vị tính, lúc lập, bảng đối chiếu, mã hồ sơ, dòng tổng, khối ký. */
    @Test
    void Q_501_incomeExpenseFollowsTheSummaryLayout() {
        String pdf =
                pdfText(BalanceExportDocument.incomeExpensePdf(FACILITY, null, report(), PEOPLE, FROM, TO, CREATED));
        String excel = String.join(
                "\n",
                excelCells(BalanceExportDocument.incomeExpenseExcel(FACILITY, report(), PEOPLE, FROM, TO, CREATED)));

        for (String text : List.of(pdf, excel)) {
            assertThat(text)
                    .contains("Đơn vị tính: đồng")
                    .contains("Lập lúc 01/11/2026 09:15")
                    .contains("Số dư đầu kỳ", "Số dư cuối kỳ", "Sổ số dư", "Sổ tiền cọc")
                    .contains(
                            "Gia đình nộp",
                            "Trừ theo bảng chi phí",
                            "Tiền hoàn",
                            "Cấn trừ tiền cọc",
                            "Điều chỉnh đã duyệt")
                    .contains("NCT-2026-000008", "Tổng cộng")
                    .contains("Người lập biểu", "Kế toán", "Quản lý viện");
        }
        assertThat(pdf).contains("1.800.000"); // tổng còn nợ 1.500.000 + 300.000
    }

    @Test
    void Q_501_noDebtorsIsStatedExplicitly() {
        IncomeExpenseReport none = IncomeExpenseReport.of(List.of(), Map.of(), FROM, TO);

        String pdf = pdfText(BalanceExportDocument.incomeExpensePdf(FACILITY, null, none, PEOPLE, FROM, TO, CREATED));
        List<String> excel =
                excelCells(BalanceExportDocument.incomeExpenseExcel(FACILITY, none, PEOPLE, FROM, TO, CREATED));

        assertThat(pdf).contains("Không có người cao tuổi còn nợ tại ngày 31/10/2026");
        assertThat(String.join("\n", excel)).contains("Không có người cao tuổi còn nợ tại ngày 31/10/2026");
    }

    @Test
    void Q_501_excelPrintsOnA4() throws Exception {
        byte[] xlsx = BalanceExportDocument.incomeExpenseExcel(FACILITY, report(), PEOPLE, FROM, TO, CREATED);
        Path file = Files.createTempFile("q501", ".xlsx");
        try {
            Files.write(file, xlsx);
            try (ZipFile zip = new ZipFile(file.toFile())) {
                String sheet = new String(
                        zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml"))
                                .readAllBytes(),
                        StandardCharsets.UTF_8);
                assertThat(sheet).contains("paperSize=\"9\"");
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
