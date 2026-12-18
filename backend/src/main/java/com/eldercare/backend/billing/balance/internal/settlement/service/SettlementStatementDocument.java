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
        if (data.periods() == null || data.periods().isEmpty()) {
            pdf.table(
                    List.of("Bảng kỳ cuối, theo loại", "Tổng"),
                    data.finalPeriodTotalsByType().stream()
                            .map(total -> List.of(total.costType(), money(total.total())))
                            .toList());
            pdf.paragraph("Tổng bảng kỳ cuối: " + money(data.finalPeriodTotal()) + " đ");
        } else {
            // Q-556: mọi kỳ của lần gom chi phí kết thúc lưu trú, mỗi kỳ cộng theo loại
            long sum = 0;
            for (var period : data.periods()) {
                pdf.table(
                        List.of(
                                "Tháng " + period.period().substring(5) + "/"
                                        + period.period().substring(0, 4) + " - " + period.statement(),
                                "Tổng"),
                        period.totalsByType().stream()
                                .map(total -> List.of(total.costType(), money(total.total())))
                                .toList());
                pdf.paragraph("Cộng tháng: " + money(period.total()) + " đ");
                sum += period.total();
            }
            pdf.paragraph("Tổng chi phí các kỳ: " + money(sum) + " đ    trong đó bảng kỳ cuối: "
                    + money(data.finalPeriodTotal()) + " đ");
        }
        pdf.paragraph("Số dư trước quyết toán: " + money(data.balanceBeforeSettlement()) + " đ");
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

    private static String orDash(String text) {
        return text == null ? "—" : text;
    }
}
