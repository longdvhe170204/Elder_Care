package com.eldercare.backend.billing.balance.internal.settlement.service;

import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.date;
import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.dateTime;
import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.money;
import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.transactionType;

import com.eldercare.backend.billing.balance.internal.document.domain.PaymentNoticeData.TypeTotal;
import com.eldercare.backend.billing.balance.internal.settlement.domain.SettlementStatementData;
import com.eldercare.backend.common.document.PdfDocument;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dựng bảng quyết toán PDF (017 FR-034, BR-M11-22, DBR-38; research E-09). Hàm thuần: nhận số liệu chụp lúc xác nhận,
 * trả nội dung file; phiên bản, lưu file, nhật ký do lệnh Xác nhận quyết toán làm.
 */
public final class SettlementStatementDocument {

    private SettlementStatementDocument() {}

    /** Góp ý demo BF-10 (2026-12-01, E): không in đầu trang thông tin viện (tên, địa chỉ, mã số thuế, điện thoại). */
    public static byte[] pdf(SettlementStatementData data) {
        PdfDocument pdf = PdfDocument.a4(null, null, "BẢNG QUYẾT TOÁN");
        pdf.paragraph("Phiên bản " + data.version());
        pdf.paragraph("Người cao tuổi: " + data.residentName());
        if (data.representativeName() != null) {
            pdf.paragraph("Người đại diện: " + data.representativeName());
        }
        pdf.paragraph("Loại lưu trú: " + orDash(data.stayType()) + "    Hợp đồng: " + orDash(data.contractCode()));
        // hồ sơ chưa có hợp đồng đã ký, hoặc xác nhận lại sau trạng thái cuối: 004 không trả ngày
        pdf.paragraph("Ngày bắt đầu: " + (data.startDate() == null ? "—" : date(data.startDate()))
                + "    Ngày kết thúc dự kiến: "
                + (data.expectedEndDate() == null ? "—" : date(data.expectedEndDate())));
        pdf.paragraph("Trường hợp kết thúc: " + orDash(data.endCase()));
        costs(pdf, data);
        pdf.paragraph("Tiền cọc đã thu: " + money(data.depositReceived()) + " đ    đã cấn trừ: "
                + money(data.depositOffset()) + " đ    đã hoàn: " + money(data.depositRefunded()) + " đ");
        pdf.table(
                List.of("Thời điểm", "Loại giao dịch", "Số tiền"),
                data.transactions().stream()
                        .map(entry ->
                                List.of(dateTime(entry.at()), transactionType(entry.type()), money(entry.amount())))
                        .toList());
        if (data.remaining() < 0) {
            pdf.paragraph("Còn nợ: " + money(-data.remaining()) + " đ");
        } else if (data.remaining() > 0) {
            pdf.paragraph("Còn phải hoàn: " + money(data.remaining()) + " đ");
        }
        if (data.hasException()) {
            pdf.paragraph("Quyết toán theo ngoại lệ đã được duyệt.");
        }
        pdf.paragraph("Người xác nhận: " + data.confirmedBy() + "    Thời điểm: " + dateTime(data.confirmedAt()));
        pdf.paragraph("Chứng từ này không thay thế hóa đơn.");
        pdf.signatures("Kế toán", "Người đại diện");
        return pdf.toBytes();
    }

    /**
     * Nhóm chốt 2026-12-19, 2026-12-20: mọi kỳ của lần gom (Q-556) trong một bảng, mỗi tháng một dòng gộp rồi các loại chi
     * phí, cuối bảng là tổng. Nhiều bảng cùng tháng (bảng bổ sung) cộng chung; phiên bản chụp trước Q-556 không có kỳ.
     */
    private static void costs(PdfDocument pdf, SettlementStatementData data) {
        Map<String, Map<String, Long>> months = new LinkedHashMap<>();
        long sum = 0;
        if (data.periods() == null || data.periods().isEmpty()) {
            addTypes(months, "", data.finalPeriodTotalsByType());
            sum = data.finalPeriodTotal();
        } else {
            for (SettlementStatementData.PeriodCosts period : data.periods()) {
                addTypes(months, month(period.period()), period.totalsByType());
                sum += period.total();
            }
        }
        Map<String, Map<String, String>> printed = new LinkedHashMap<>();
        months.forEach((month, types) -> {
            Map<String, String> rows = new LinkedHashMap<>();
            types.forEach((type, total) -> rows.put(type, money(total) + " đ"));
            printed.put(month, rows);
        });
        pdf.groupedAmounts(printed, "Tổng", money(sum) + " đ");
    }

    private static void addTypes(Map<String, Map<String, Long>> months, String month, List<TypeTotal> totals) {
        Map<String, Long> types = months.computeIfAbsent(month, key -> new LinkedHashMap<>());
        totals.forEach(total -> types.merge(total.costType(), total.total(), Long::sum));
    }

    private static String month(String period) {
        return "Tháng " + period.substring(5) + "/" + period.substring(0, 4);
    }

    private static String orDash(String text) {
        return text == null ? "—" : text;
    }
}
