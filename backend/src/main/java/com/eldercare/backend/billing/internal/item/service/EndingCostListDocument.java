package com.eldercare.backend.billing.internal.item.service;

import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.date;
import static com.eldercare.backend.billing.balance.internal.document.domain.DocumentFormat.money;

import com.eldercare.backend.billing.api.dto.CostStatementView;
import com.eldercare.backend.billing.balance.internal.document.domain.CostTypeLabels;
import com.eldercare.backend.common.document.PdfDocument;
import java.util.List;
import java.util.Map;

/**
 * Bảng kê chi phí kết thúc lưu trú (Q-556): liệt kê từng kỳ, từng khoản (ngày, nội dung, loại, số lượng, đơn giá, thành
 * tiền) để người thân đối chiếu khi đến thanh toán; không phải bảng quyết toán. Hàm thuần.
 */
final class EndingCostListDocument {

    private static final Map<String, String> STATUS =
            Map.of("OPEN", "Đang mở", "AWAITING_FINALIZATION", "Chờ chốt", "FINALIZED", "Đã chốt");
    private static final Map<String, String> TYPE =
            Map.of("REGULAR", "Bảng thường", "SUPPLEMENTARY", "Bảng bổ sung", "FINAL_PERIOD", "Bảng kỳ cuối");

    private EndingCostListDocument() {}

    static byte[] pdf(String residentName, List<CostStatementView> statements) {
        PdfDocument pdf = PdfDocument.a4(null, null, "BẢNG KÊ CHI PHÍ KẾT THÚC LƯU TRÚ");
        pdf.paragraph("Người cao tuổi: " + residentName);
        long total = 0;
        for (var s : statements) {
            String[] month = s.period().split("-");
            pdf.heading("Tháng " + month[1] + "/" + month[0] + " - "
                    + (s.finalPeriod()
                            ? "Bảng kỳ cuối"
                            : TYPE.getOrDefault(s.statementType().name(), ""))
                    + " (" + STATUS.getOrDefault(s.status(), s.status()) + ")");
            pdf.table(
                    List.of("Ngày", "Nội dung", "Loại", "Số lượng", "Đơn giá", "Thành tiền"),
                    s.items().stream()
                            .map(i -> List.of(
                                    i.incurredOn() == null ? "" : date(i.incurredOn()),
                                    i.description() == null ? "" : i.description(),
                                    CostTypeLabels.of(i.costType()),
                                    i.quantity().stripTrailingZeros().toPlainString()
                                            + (i.unit() == null ? "" : " " + i.unit()),
                                    i.unitPrice() == null ? "" : money(i.unitPrice()),
                                    i.amount() == null ? "" : money(i.amount())))
                            .toList(),
                    new float[] {2.6f, 4.6f, 2.8f, 2f, 2.5f, 2.5f});
            long sum = s.total() == null ? 0 : s.total();
            total += sum;
            pdf.paragraph("Cộng tháng: " + money(sum) + " đ");
        }
        pdf.heading("Tổng cộng: " + money(total) + " đ");
        pdf.note(
                "Bảng kê để đối chiếu các khoản của lần thanh toán cuối, chưa phải bảng quyết toán. Khoản của bảng chưa"
                        + " chốt có thể thay đổi đến khi Quản lý viện chốt.",
                false);
        return pdf.toBytes();
    }
}
