package com.eldercare.backend.belongings.internal.belonging.service;

import com.eldercare.backend.common.document.PdfDocument;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Phiếu trả đồ, giấy đồng ý cho người cao tuổi tự giữ đồ dạng PDF để in, ký tay (013 FR-034, Q-503). Hàm thuần: nhận số
 * liệu đã gom, trả nội dung file; không in mã quy tắc, mã đồ.
 */
final class BelongingDocumentPdf {

    static final String RETURN_TITLE = "PHIẾU TRẢ ĐỒ GỬI";
    static final String CONSENT_TITLE = "GIẤY ĐỒNG Ý CHO NGƯỜI CAO TUỔI TỰ GIỮ ĐỒ";

    private static final String BLANK = "..............................................";
    private static final String DATE_LINE = "Ngày ...... tháng ...... năm ........";

    /** Một đồ in trên phiếu: mô tả, loại, số lượng hoặc số tiền đã định dạng, tình trạng hiện tại. */
    record Item(String description, String typeName, String amount, String condition) {}

    private BelongingDocumentPdf() {}

    static byte[] returnForm(String residentName, String profileCode, List<Item> items) {
        PdfDocument pdf = PdfDocument.agreement(RETURN_TITLE, null);
        pdf.field("Người cao tuổi", resident(residentName, profileCode));
        pdf.heading("Đồ trả");
        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            rows.add(List.of(String.valueOf(i + 1), it.description(), it.typeName(), it.amount(), it.condition()));
        }
        pdf.table(List.of("STT", "Đồ gửi", "Loại", "Số lượng, số tiền", "Tình trạng hiện tại"), rows, new float[] {
            0.6f, 3.2f, 1.6f, 1.6f, 2f
        });
        pdf.heading("Người nhận");
        pdf.field("Họ tên", BLANK + BLANK);
        pdf.field("Quan hệ với người cao tuổi", BLANK + BLANK);
        pdf.field("Giấy tờ tùy thân (loại, số)", BLANK + BLANK);
        pdf.field("Ý kiến về tình trạng (nếu có)", BLANK + BLANK);
        pdf.paragraph("Người nhận đã kiểm đồ, nhận đủ số lượng và tình trạng như bảng trên, trừ ý kiến đã ghi.");
        pdf.paragraph(DATE_LINE);
        pdf.signatures("Người nhận", "Người trả");
        return pdf.toBytes();
    }

    static byte[] consentForm(String residentName, String profileCode, Item item, List<String> representatives) {
        PdfDocument pdf = PdfDocument.agreement(CONSENT_TITLE, null);
        pdf.field("Người cao tuổi", resident(residentName, profileCode));
        pdf.field("Đồ gửi", item.description());
        pdf.fields(2, "Loại", item.typeName(), "Số lượng, số tiền", item.amount());
        pdf.field("Người đại diện", representatives.isEmpty() ? BLANK + BLANK : String.join(", ", representatives));
        pdf.paragraph(
                "Tôi, người đại diện của người cao tuổi nêu trên, đồng ý để người cao tuổi tự giữ và sử dụng đồ nêu"
                        + " trên trong thời gian ở viện. Tôi có thể rút lại đồng ý bất kỳ lúc nào; khi đó viện thu lại đồ để giữ hộ.");
        pdf.paragraph(DATE_LINE);
        pdf.signatures("Người đại diện", "Hành chính");
        return pdf.toBytes();
    }

    /** "4 bộ", "1", "2.000.000 đồng". */
    static String amount(BigDecimal quantity, BigDecimal cash, String unit) {
        if (cash != null) {
            return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi")).format(cash) + " đồng";
        }
        if (quantity == null) {
            return "";
        }
        String n = quantity.stripTrailingZeros().toPlainString();
        return unit == null || unit.isBlank() ? n : n + " " + unit.trim();
    }

    private static String resident(String name, String code) {
        return code == null ? name : name + " (mã hồ sơ " + code + ")";
    }
}
