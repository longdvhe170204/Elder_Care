package com.eldercare.backend.family.internal.relationship.service;

import com.eldercare.backend.administration.account.api.spi.FamilyRelationshipType;
import com.eldercare.backend.common.document.PdfDocument;
import java.util.ArrayList;
import java.util.List;

/**
 * Mẫu phiếu đăng ký người thân PDF để người đại diện đánh dấu quyền, ký tay (012 FR-087, Q-504). Hàm thuần: nhận số liệu
 * đã gom, trả nội dung file; không in mã quy tắc.
 */
final class RegistrationFormPdf {

    static final String TITLE = "PHIẾU ĐĂNG KÝ NGƯỜI THÂN";

    private static final String BOX = "[  ]";
    private static final String BLANK = "..............................................";
    private static final String DATE_LINE = "Ngày ...... tháng ...... năm ........";

    /** Một người thân in trên phiếu. */
    record Line(String fullName, FamilyRelationshipType relationship, String phoneNumber, boolean representative) {}

    private RegistrationFormPdf() {}

    static byte[] form(String residentName, String profileCode, List<Line> lines, List<String> representatives) {
        PdfDocument pdf = PdfDocument.agreement(TITLE, null);
        pdf.field(
                "Người cao tuổi",
                profileCode == null ? residentName : residentName + " (mã hồ sơ " + profileCode + ")");
        pdf.field("Người đại diện", representatives.isEmpty() ? BLANK + BLANK : String.join(", ", representatives));
        pdf.paragraph(
                "Người đại diện đánh dấu X vào quyền đồng ý cấp cho từng người thân. Quyền không đánh dấu thì để tắt.");
        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            String name = line.representative() ? line.fullName() + " (người đại diện)" : line.fullName();
            rows.add(List.of(
                    String.valueOf(i + 1),
                    name,
                    relationship(line.relationship()),
                    line.phoneNumber() == null ? "" : line.phoneNumber(),
                    BOX,
                    BOX,
                    BOX));
        }
        pdf.table(
                List.of(
                        "STT",
                        "Người thân",
                        "Quan hệ",
                        "Số điện thoại",
                        "Xem sức khỏe",
                        "Đăng ký thăm",
                        "Được phép đón"),
                rows,
                new float[] {0.6f, 2.8f, 1.3f, 1.8f, 1.3f, 1.3f, 1.3f});
        pdf.paragraph(
                "Quyền Xem sức khỏe chỉ có tác dụng khi bản đồng ý chia sẻ dữ liệu của người cao tuổi gồm người thân đó."
                        + " Người được phép đón cần có giấy tờ tùy thân đã đăng ký với viện.");
        pdf.paragraph(DATE_LINE);
        pdf.signatures("Người đại diện", "Hành chính");
        return pdf.toBytes();
    }

    static String relationship(FamilyRelationshipType type) {
        return switch (type) {
            case SPOUSE -> "Vợ/chồng";
            case CHILD -> "Con";
            case GRANDCHILD -> "Cháu";
            case SIBLING -> "Anh chị em";
            case OTHER -> "Khác";
        };
    }
}
