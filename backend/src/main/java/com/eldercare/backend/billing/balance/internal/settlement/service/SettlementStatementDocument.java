package com.eldercare.backend.billing.balance.internal.settlement.service;

import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.date;
import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.dateTime;
import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.money;
import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.transactionType;

import com.eldercare.backend.billing.balance.internal.settlement.domain.SettlementStatementData;
import com.eldercare.backend.common.document.PdfDocument;
import java.util.List;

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

    /** Nhóm chốt 2026-12-19: mọi kỳ của lần gom (Q-556) trong một bảng; phiên bản chụp trước Q-556 không có kỳ. */
    private static void costs(PdfDocument pdf, SettlementStatementData data) {
        if (data.periods() == null || data.periods().isEmpty()) {
            pdf.table(
                    List.of("Loại chi phí", "Thành tiền (đ)"),
                    data.finalPeriodTotalsByType().stream()
                            .map(total -> List.of(total.costType(), money(total.total())))
                            .toList(),
                    new float[] {7f, 3f},
                    new boolean[] {false, true});
            pdf.paragraph("Tổng chi phí: " + money(data.finalPeriodTotal()) + " đ");
            return;
        }
        pdf.table(
                List.of("Kỳ chi phí", "Loại chi phí", "Thành tiền (đ)"),
                data.periods().stream()
                        .flatMap(period -> period.totalsByType().stream()
                                .map(total -> List.of(month(period.period()), total.costType(), money(total.total()))))
                        .toList(),
                new float[] {3f, 4f, 3f},
                new boolean[] {false, false, true});
        pdf.paragraph("Tổng chi phí: "
                + money(data.periods().stream()
                        .mapToLong(SettlementStatementData.PeriodCosts::total)
                        .sum())
                + " đ");
    }

    private static String month(String period) {
        return "Tháng " + period.substring(5) + "/" + period.substring(0, 4);
    }

    private static String orDash(String text) {
        return text == null ? "—" : text;
    }
}
