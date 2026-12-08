package com.eldercare.backend.billing.balance.internal.export.service;

import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.date;
import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.dateTime;
import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.money;
import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.transactionType;

import com.eldercare.backend.billing.balance.internal.export.domain.BalanceStatement;
import com.eldercare.backend.billing.balance.internal.export.domain.IncomeExpenseReport;
import com.eldercare.backend.billing.balance.internal.export.domain.IncomeExpenseReport.Debtor;
import com.eldercare.backend.billing.balance.internal.export.domain.IncomeExpenseReport.Movement;
import com.eldercare.backend.billing.balance.internal.export.domain.IncomeExpenseReport.Row;
import com.eldercare.backend.billing.balance.internal.export.domain.StatementText;
import com.eldercare.backend.billing.balance.internal.transaction.domain.Ledger;
import com.eldercare.backend.billing.balance.internal.transaction.domain.PaymentMethod;
import com.eldercare.backend.common.document.ExcelDocument;
import com.eldercare.backend.common.document.ExcelDocument.Column;
import com.eldercare.backend.common.document.ExcelDocument.Format;
import com.eldercare.backend.common.document.FacilityInfo;
import com.eldercare.backend.common.document.PdfDocument;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Dựng sao kê và tổng hợp số dư dạng Excel và PDF cùng số liệu (017 FR-025, SC-009; research E-11). Hàm thuần: nhận số
 * liệu đã tính ({@link BalanceStatement}, {@link IncomeExpenseReport}), trả nội dung file; lưu file, ghi lần xuất do lệnh
 * xuất làm.
 */
public final class BalanceExportDocument {

    private static final String STATEMENT_TITLE = "SAO KÊ SỐ DƯ";
    private static final String REPORT_TITLE = "TỔNG HỢP SỐ DƯ"; // Q-500 (2026-12-04): trước là "Báo cáo thu chi"

    // Nhãn tiếng Việt của phương thức (glossary 23; cùng chữ với màn số dư của web)
    // Loại giao dịch: DocumentFormat.transactionType (dùng chung với bảng quyết toán)
    private static final Map<PaymentMethod, String> METHODS = Map.of(
            PaymentMethod.CASH, "Tiền mặt",
            PaymentMethod.BANK_TRANSFER, "Chuyển khoản",
            PaymentMethod.INTERNAL, "Nội bộ",
            PaymentMethod.OTHER, "Khác");

    /**
     * Sao kê của một người cao tuổi kèm mã hồ sơ, họ tên để in. Q-502 (2026-12-04): theo khuôn sổ chi tiết thanh toán
     * (S31-DN) và sao kê ngân hàng: mỗi sổ một bảng có dòng đầu kỳ, cột tăng, giảm, số dư sau từng giao dịch, cộng phát
     * sinh, cuối kỳ; diễn giải, tham chiếu đọc được; mỗi người một trang (PDF), một trang tính (Excel); khối ký.
     */
    public record ResidentStatement(Person person, BalanceStatement statement) {}

    private BalanceExportDocument() {}

    private static <T> String label(Map<T, String> labels, T code) {
        return code == null ? "" : labels.getOrDefault(code, code.toString());
    }

    private static final List<String> STATEMENT_HEADERS =
            List.of("Thời điểm", "Loại", "Diễn giải", "Phương thức", "Tham chiếu", "Tăng", "Giảm", "Số dư");
    private static final List<String> STATEMENT_SIGNERS = List.of("Người lập biểu", "Kế toán");
    private static final List<String> STATEMENT_SIGN_NOTES = List.of("(Ký, ghi rõ họ tên)", "(Ký, ghi rõ họ tên)");

    /** Một dòng của bảng sổ: thời điểm rỗng ở dòng đầu kỳ, cộng phát sinh, cuối kỳ; số {@code null} thì để trống. */
    private record LedgerLine(
            Instant at,
            String type,
            String description,
            String method,
            String reference,
            Long increase,
            Long decrease,
            Long balance) {}

    /** Bảng của một sổ: đầu kỳ, từng giao dịch với số dư chạy, cộng phát sinh, cuối kỳ. */
    private static List<LedgerLine> ledgerLines(BalanceStatement statement, Ledger ledger) {
        long running = ledger == Ledger.BALANCE ? statement.openingBalance() : statement.openingDeposit();
        List<LedgerLine> lines = new ArrayList<>();
        lines.add(new LedgerLine(null, "Số dư đầu kỳ", null, null, null, null, null, running));
        long increase = 0;
        long decrease = 0;
        for (var e : statement.lines()) {
            if (e.ledger() != ledger) continue;
            running += e.amount();
            if (e.amount() >= 0) increase += e.amount();
            else decrease -= e.amount();
            lines.add(new LedgerLine(
                    e.at(),
                    transactionType(e.type()),
                    e.description(),
                    StatementText.showsMethod(e.type()) ? label(METHODS, e.method()) : null,
                    e.reference(),
                    e.amount() >= 0 ? e.amount() : null,
                    e.amount() < 0 ? -e.amount() : null,
                    running));
        }
        lines.add(new LedgerLine(null, "Cộng phát sinh", null, null, null, increase, decrease, null));
        lines.add(new LedgerLine(null, "Số dư cuối kỳ", null, null, null, null, null, running));
        return lines;
    }

    /** Sổ tiền cọc không có số dư và giao dịch thì chỉ ghi một dòng. */
    private static boolean emptyDeposit(BalanceStatement s) {
        return s.openingDeposit() == 0
                && s.closingDeposit() == 0
                && s.lines().stream().noneMatch(e -> e.ledger() == Ledger.DEPOSIT);
    }

    private static final String NO_DEPOSIT = "Không có tiền cọc trong khoảng.";

    /** Q-502: số dư cuối kỳ âm thì ghi rõ còn nợ (theo số dư, chưa tính chi phí chưa chốt). */
    private static String debtNote(BalanceStatement s, LocalDate to) {
        return s.closingBalance() < 0
                ? "Còn nợ " + money(-s.closingBalance()) + " đồng tại ngày " + date(to)
                        + " (theo số dư, chưa tính chi phí chưa chốt)."
                : null;
    }

    private static String residentLine(Person p) {
        return "Người cao tuổi: " + p.fullName() + "    Mã hồ sơ: " + p.profileCode();
    }

    public static byte[] statementPdf(
            FacilityInfo facility,
            byte[] logo,
            List<ResidentStatement> statements,
            LocalDate from,
            LocalDate to,
            Instant createdAt) {
        PdfDocument pdf = PdfDocument.a4LandscapeCompact(facility, logo, STATEMENT_TITLE);
        boolean first = true;
        for (ResidentStatement item : statements) {
            if (!first) pdf.newPage(facility, logo, STATEMENT_TITLE);
            first = false;
            BalanceStatement statement = item.statement();
            pdf.note("Từ ngày " + date(from) + " đến ngày " + date(to), true);
            pdf.paragraph(residentLine(item.person()));
            pdf.paragraph(UNIT + "    Lập lúc " + dateTime(createdAt));
            pdf.heading("A. Sổ số dư");
            ledgerPdf(pdf, ledgerLines(statement, Ledger.BALANCE));
            String debt = debtNote(statement, to);
            if (debt != null) pdf.paragraph(debt);
            pdf.heading("B. Sổ tiền cọc");
            if (emptyDeposit(statement)) pdf.paragraph(NO_DEPOSIT);
            else ledgerPdf(pdf, ledgerLines(statement, Ledger.DEPOSIT));
            pdf.note(DATE_LINE, false);
            pdf.signatures(STATEMENT_SIGNERS, STATEMENT_SIGN_NOTES);
        }
        return pdf.toBytes();
    }

    private static void ledgerPdf(PdfDocument pdf, List<LedgerLine> lines) {
        pdf.table(
                STATEMENT_HEADERS,
                lines.stream()
                        .map(l -> Arrays.asList(
                                l.at() == null ? "" : dateTime(l.at()),
                                l.type(),
                                l.description(),
                                l.method(),
                                l.reference(),
                                l.increase() == null ? "" : money(l.increase()),
                                l.decrease() == null ? "" : money(l.decrease()),
                                l.balance() == null ? "" : money(l.balance())))
                        .toList(),
                new float[] {1.65f, 2f, 2.75f, 1.15f, 2f, 1.25f, 1.25f, 1.3f},
                new boolean[] {false, false, false, false, false, true, true, true});
    }

    public static byte[] statementExcel(
            FacilityInfo facility,
            List<ResidentStatement> statements,
            LocalDate from,
            LocalDate to,
            Instant createdAt) {
        ExcelDocument excel = new ExcelDocument();
        int n = 0;
        for (ResidentStatement item : statements) {
            n++;
            BalanceStatement statement = item.statement();
            String code = item.person().profileCode();
            ExcelDocument.Sheet sheet = excel.sheet(code == null || code.isBlank() ? "Sao kê " + n : code)
                    .landscape()
                    .header(facility, STATEMENT_TITLE)
                    .line("Từ ngày " + date(from) + " đến ngày " + date(to))
                    .line(residentLine(item.person()))
                    .line(UNIT)
                    .line("Lập lúc " + dateTime(createdAt))
                    .cells(List.of(""), false)
                    .cells(List.of("A. Sổ số dư"), true);
            ledgerExcel(sheet, ledgerLines(statement, Ledger.BALANCE));
            String debt = debtNote(statement, to);
            if (debt != null) sheet.line(debt).cells(List.of(""), false);
            sheet.cells(List.of("B. Sổ tiền cọc"), true);
            if (emptyDeposit(statement)) sheet.line(NO_DEPOSIT).cells(List.of(""), false);
            else ledgerExcel(sheet, ledgerLines(statement, Ledger.DEPOSIT));
            sheet.line(DATE_LINE).cells(STATEMENT_SIGNERS, true).cells(STATEMENT_SIGN_NOTES, false);
        }
        return excel.toBytes();
    }

    private static void ledgerExcel(ExcelDocument.Sheet sheet, List<LedgerLine> lines) {
        sheet.table(
                List.of(
                        new Column("Thời điểm", Format.DATE_TIME),
                        new Column("Loại", Format.TEXT),
                        new Column("Diễn giải", Format.TEXT),
                        new Column("Phương thức", Format.TEXT),
                        new Column("Tham chiếu", Format.TEXT),
                        new Column("Tăng", Format.MONEY),
                        new Column("Giảm", Format.MONEY),
                        new Column("Số dư", Format.MONEY)),
                lines.stream()
                        .map(l -> Arrays.<Object>asList(
                                l.at() == null ? null : LocalDateTime.ofInstant(l.at(), BusinessTime.ZONE),
                                l.type(),
                                l.description(),
                                l.method(),
                                l.reference(),
                                l.increase(),
                                l.decrease(),
                                l.balance()))
                        .toList());
    }

    /** Q-501: in thời điểm lập; Excel và PDF cùng chữ. */
    private static final String UNIT = "Đơn vị tính: đồng";

    private static final String DATE_LINE = "……, ngày …… tháng …… năm ……";
    private static final List<String> SIGNERS = List.of("Người lập biểu", "Kế toán", "Quản lý viện");
    private static final List<String> SIGN_NOTES =
            List.of("(Ký, ghi rõ họ tên)", "(Ký, ghi rõ họ tên)", "(Ký, ghi rõ họ tên, đóng dấu)");
    private static final String DEBT_NOTE = "Còn nợ: số dư cuối ngày âm, chưa tính chi phí chưa chốt.";

    /** Mã hồ sơ và họ tên của người cao tuổi để in. */
    public record Person(String profileCode, String fullName) {}

    /** Dòng của bảng đối chiếu (phần I): nhãn và cách lấy số từ một sổ. */
    private record Item(String label, java.util.function.ToLongFunction<Movement> value) {}

    private static final List<Item> ITEMS = List.of(
            new Item("Số dư đầu kỳ", Movement::opening),
            new Item("Gia đình nộp (+)", Movement::paid),
            new Item("Trừ theo bảng chi phí đã chốt (−)", Movement::deducted),
            new Item("Tiền hoàn (−)", Movement::refunded),
            new Item("Cấn trừ tiền cọc (±)", Movement::offset),
            new Item("Điều chỉnh đã duyệt (±)", Movement::adjusted),
            new Item("Số dư cuối kỳ", Movement::closing));

    private static List<List<Object>> ledgerRows(IncomeExpenseReport report) {
        Movement balance = report.balanceTotals();
        Movement deposit = report.depositTotals();
        return ITEMS.stream()
                .map(item -> {
                    long b = item.value().applyAsLong(balance);
                    long d = item.value().applyAsLong(deposit);
                    return List.<Object>of(item.label(), b, d, b + d);
                })
                .toList();
    }

    private static Person person(Map<Long, Person> people, long residentId) {
        return people.getOrDefault(residentId, new Person("", "Mã hồ sơ " + residentId));
    }

    /** Phần III: sổ số dư của từng người, xếp theo mã hồ sơ. */
    private static List<Row> sortedRows(IncomeExpenseReport report, Map<Long, Person> people) {
        return report.rows().stream()
                .filter(row -> !row.balance().equals(new Movement(0, 0, 0, 0, 0, 0)))
                .sorted(Comparator.comparing(
                                (Row row) -> person(people, row.residentId()).profileCode())
                        .thenComparingLong(Row::residentId))
                .toList();
    }

    private static List<Debtor> sortedDebtors(IncomeExpenseReport report, Map<Long, Person> people) {
        return report.debtors().stream()
                .sorted(Comparator.comparing(
                                (Debtor d) -> person(people, d.residentId()).profileCode())
                        .thenComparingLong(Debtor::residentId))
                .toList();
    }

    private static String noDebtors(LocalDate to) {
        return "Không có người cao tuổi còn nợ tại ngày " + date(to) + ".";
    }

    public static byte[] incomeExpensePdf(
            FacilityInfo facility,
            byte[] logo,
            IncomeExpenseReport report,
            Map<Long, Person> people,
            LocalDate from,
            LocalDate to,
            Instant createdAt) {
        PdfDocument pdf = PdfDocument.a4Landscape(facility, logo, REPORT_TITLE);
        pdf.note("Từ ngày " + date(from) + " đến ngày " + date(to), true);
        pdf.paragraph(UNIT + "    Lập lúc " + dateTime(createdAt));

        pdf.heading("I. Đối chiếu theo sổ");
        boolean[] money4 = {false, true, true, true};
        pdf.table(
                List.of("Khoản", "Sổ số dư", "Sổ tiền cọc", "Cộng"),
                ledgerRows(report).stream()
                        .map(r ->
                                List.of((String) r.get(0), money((Long) r.get(1)), money((Long) r.get(2)), money((Long)
                                        r.get(3))))
                        .toList(),
                new float[] {3.2f, 1.6f, 1.6f, 1.6f},
                money4);

        pdf.heading("II. Người cao tuổi còn nợ tại ngày " + date(to));
        List<Debtor> debtors = sortedDebtors(report, people);
        if (debtors.isEmpty()) {
            pdf.paragraph(noDebtors(to));
        } else {
            List<List<String>> rows = new ArrayList<>();
            int n = 0;
            for (Debtor d : debtors) {
                Person p = person(people, d.residentId());
                rows.add(List.of(String.valueOf(++n), p.profileCode(), p.fullName(), money(d.debt())));
            }
            rows.add(List.of(
                    "",
                    "",
                    "Tổng cộng",
                    money(debtors.stream().mapToLong(Debtor::debt).sum())));
            pdf.table(
                    List.of("STT", "Mã hồ sơ", "Họ tên", "Số còn nợ"),
                    rows,
                    new float[] {0.6f, 2f, 3f, 1.6f},
                    new boolean[] {true, false, false, true});
            pdf.note(DEBT_NOTE, false);
        }

        pdf.heading("III. Sổ số dư theo người cao tuổi");
        List<Row> rows = sortedRows(report, people);
        if (rows.isEmpty()) {
            pdf.paragraph("Không có số dư hoặc giao dịch trong khoảng.");
        } else {
            List<List<String>> lines = new ArrayList<>();
            int n = 0;
            for (Row row : rows) {
                Person p = person(people, row.residentId());
                lines.add(movementLine(String.valueOf(++n), p.profileCode(), p.fullName(), row.balance()));
            }
            lines.add(movementLine("", "", "Tổng cộng", report.balanceTotals()));
            pdf.table(
                    List.of(
                            "STT",
                            "Mã hồ sơ",
                            "Họ tên",
                            "Đầu kỳ",
                            "Nộp",
                            "Trừ",
                            "Hoàn",
                            "Cấn trừ, điều chỉnh",
                            "Cuối kỳ"),
                    lines,
                    new float[] {0.5f, 2.2f, 2.2f, 1.2f, 1.2f, 1.2f, 1.2f, 1.2f, 1.2f},
                    new boolean[] {true, false, false, true, true, true, true, true, true});
        }

        pdf.note(DATE_LINE, false);
        pdf.signatures(SIGNERS, SIGN_NOTES);
        return pdf.toBytes();
    }

    private static List<String> movementLine(String no, String code, String name, Movement m) {
        return List.of(
                no,
                code,
                name,
                money(m.opening()),
                money(m.paid()),
                money(m.deducted()),
                money(m.refunded()),
                money(m.offset() + m.adjusted()),
                money(m.closing()));
    }

    public static byte[] incomeExpenseExcel(
            FacilityInfo facility,
            IncomeExpenseReport report,
            Map<Long, Person> people,
            LocalDate from,
            LocalDate to,
            Instant createdAt) {
        ExcelDocument excel = new ExcelDocument();
        ExcelDocument.Sheet sheet = excel.sheet("Tổng hợp số dư")
                .header(facility, REPORT_TITLE)
                .line("Từ ngày " + date(from) + " đến ngày " + date(to))
                .line(UNIT)
                .line("Lập lúc " + dateTime(createdAt))
                .cells(List.of(""), false)
                .cells(List.of("I. Đối chiếu theo sổ"), true)
                .table(
                        List.of(
                                new Column("Khoản", Format.TEXT),
                                new Column("Sổ số dư", Format.MONEY),
                                new Column("Sổ tiền cọc", Format.MONEY),
                                new Column("Cộng", Format.MONEY)),
                        ledgerRows(report))
                .cells(List.of("II. Người cao tuổi còn nợ tại ngày " + date(to)), true);
        List<Debtor> debtors = sortedDebtors(report, people);
        if (debtors.isEmpty()) {
            sheet.line(noDebtors(to)).cells(List.of(""), false);
        } else {
            List<List<Object>> rows = new ArrayList<>();
            int n = 0;
            for (Debtor d : debtors) {
                Person p = person(people, d.residentId());
                rows.add(Arrays.asList(++n, p.profileCode(), p.fullName(), d.debt()));
            }
            rows.add(Arrays.asList(
                    null,
                    null,
                    "Tổng cộng",
                    debtors.stream().mapToLong(Debtor::debt).sum()));
            sheet.table(
                            List.of(
                                    new Column("STT", Format.NUMBER),
                                    new Column("Mã hồ sơ", Format.TEXT),
                                    new Column("Họ tên", Format.TEXT),
                                    new Column("Số còn nợ", Format.MONEY)),
                            rows)
                    .line(DEBT_NOTE)
                    .cells(List.of(""), false);
        }
        sheet.cells(List.of("III. Sổ số dư theo người cao tuổi"), true);
        List<Row> rows = sortedRows(report, people);
        if (rows.isEmpty()) {
            sheet.line("Không có số dư hoặc giao dịch trong khoảng.").cells(List.of(""), false);
        } else {
            List<List<Object>> lines = new ArrayList<>();
            int n = 0;
            for (Row row : rows) {
                Person p = person(people, row.residentId());
                lines.add(movementCells(++n, p.profileCode(), p.fullName(), row.balance()));
            }
            lines.add(movementCells(null, null, "Tổng cộng", report.balanceTotals()));
            sheet.table(
                    List.of(
                            new Column("STT", Format.NUMBER),
                            new Column("Mã hồ sơ", Format.TEXT),
                            new Column("Họ tên", Format.TEXT),
                            new Column("Đầu kỳ", Format.MONEY),
                            new Column("Nộp", Format.MONEY),
                            new Column("Trừ", Format.MONEY),
                            new Column("Hoàn", Format.MONEY),
                            new Column("Cấn trừ, điều chỉnh", Format.MONEY),
                            new Column("Cuối kỳ", Format.MONEY)),
                    lines);
        }
        sheet.line(DATE_LINE).cells(SIGNERS, true).cells(SIGN_NOTES, false);
        return excel.toBytes();
    }

    private static List<Object> movementCells(Integer no, String code, String name, Movement m) {
        return Arrays.asList(
                no,
                code,
                name,
                m.opening(),
                m.paid(),
                m.deducted(),
                m.refunded(),
                m.offset() + m.adjusted(),
                m.closing());
    }
}
