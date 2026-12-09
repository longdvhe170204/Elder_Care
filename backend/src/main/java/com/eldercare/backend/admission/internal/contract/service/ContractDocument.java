package com.eldercare.backend.admission.internal.contract.service;

import com.eldercare.backend.administration.account.api.spi.FamilyRelationshipType;
import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.api.dto.RepresentativeDetails;
import com.eldercare.backend.common.document.PdfDocument;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.Gender;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Bản hợp đồng PDF để in, ký (Q-482, chủ dự án chốt 2026-11-30): mẫu hợp đồng dịch vụ Bên A (viện), Bên B (người đại diện),
 * không in mã quy tắc. Hàm thuần: nhận số liệu đã gom ({@link Data}), trả nội dung file.
 */
final class ContractDocument {

    static final String TITLE = "HỢP ĐỒNG DỊCH VỤ CHĂM SÓC NGƯỜI CAO TUỔI";

    /** Bên A in tên hệ thống; thông tin còn lại của viện ghi tay (chủ dự án chọn 2026-11-30). */
    static final String PROVIDER = "Elder Care";

    /** Việc đã gồm trong phí chăm sóc theo mức, mọi mức như nhau (nghiệp vụ 6.4). */
    static final List<String> CARE_INCLUDES = List.of(
            "Hỗ trợ vệ sinh cá nhân, tắm rửa",
            "Hỗ trợ ăn, đút ăn",
            "Ăn 4 bữa mỗi ngày theo chế độ ăn",
            "Giặt quần áo, ga gối",
            "Đo chỉ số hằng ngày theo lịch",
            "Xoa bóp, tập nhẹ và sinh hoạt chung theo lịch của viện");

    private static final String BLANK = "..............................................";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Một dòng dịch vụ của hợp đồng với đơn giá áp dụng. */
    record ServiceRow(String name, String unit, BillingPeriod period, BigDecimal unitPrice, BigDecimal quantity) {}

    /** Số liệu của bản hợp đồng. {@code bedLocation}: "Phòng …, giường …" khi đã phân bổ, {@code null} khi chưa. */
    record Data(
            String contractNumber,
            LocalDate signedDate,
            List<RepresentativeDetails> representatives,
            String residentName,
            String residentCode,
            LocalDate residentBirthDate,
            Gender residentGender,
            ResidenceType residenceType,
            LocalDate startDate,
            LocalDate endDate,
            CareLevel careLevel,
            List<String> levelTasks,
            String roomTypeName,
            String bedLocation,
            List<String> arrivalSchedule,
            List<ServiceRow> services,
            BigDecimal depositAmount,
            String bedHoldPolicy,
            String terminationCondition) {}

    private ContractDocument() {}

    static byte[] pdf(Data d) {
        PdfDocument pdf = PdfDocument.agreement(TITLE, d.contractNumber() == null ? null : "Số: " + d.contractNumber());
        pdf.paragraph("Căn cứ Bộ luật Dân sự số 91/2015/QH13;");
        pdf.paragraph("Căn cứ Luật Người cao tuổi số 39/2009/QH12;");
        pdf.paragraph("Căn cứ nhu cầu và khả năng của hai bên,");
        pdf.paragraph((d.signedDate() == null
                        ? "Hôm nay, ngày ...... tháng ...... năm ........"
                        : "Hôm nay, ngày " + d.signedDate().format(DATE))
                + ", tại " + PROVIDER + ", chúng tôi gồm:");

        pdf.heading("BÊN A (BÊN CUNG CẤP DỊCH VỤ): " + PROVIDER.toUpperCase(Locale.ROOT));
        pdf.field("Địa chỉ", BLANK + BLANK);
        pdf.fields(2, "Điện thoại", BLANK, "Mã số thuế", BLANK);
        pdf.fields(2, "Đại diện", BLANK, "Chức vụ", BLANK);

        pdf.heading("BÊN B (BÊN SỬ DỤNG DỊCH VỤ, NGƯỜI ĐẠI DIỆN CỦA NGƯỜI CAO TUỔI)");
        if (d.representatives().isEmpty()) {
            representative(pdf, null);
        }
        for (RepresentativeDetails r : d.representatives()) {
            representative(pdf, r);
        }

        pdf.heading("NGƯỜI ĐƯỢC CHĂM SÓC");
        pdf.fields(
                2,
                "Họ và tên",
                d.residentName(),
                "Mã hồ sơ",
                d.residentCode(),
                "Ngày sinh",
                d.residentBirthDate() == null ? BLANK : d.residentBirthDate().format(DATE),
                "Giới tính",
                d.residentGender() == null ? BLANK : (d.residentGender() == Gender.MALE ? "Nam" : "Nữ"));
        pdf.paragraph("Hai bên thống nhất ký hợp đồng dịch vụ chăm sóc người cao tuổi với các điều khoản sau:");

        int article = 1;
        boolean dayCare = d.residenceType() == ResidenceType.DAY_CARE;
        pdf.heading("Điều " + article++ + ". Nội dung dịch vụ");
        pdf.paragraph("1. Hình thức: " + residenceType(d.residenceType()) + ".");
        pdf.paragraph("2. Mức chăm sóc: " + careLevel(d.careLevel()) + ". Phí chăm sóc theo mức đã gồm:");
        for (String task : CARE_INCLUDES) {
            pdf.paragraph("    - " + task + ";");
        }
        if (!d.levelTasks().isEmpty()) {
            pdf.paragraph("   Riêng mức " + careLevel(d.careLevel()).toLowerCase(Locale.ROOT) + " gồm thêm:");
            for (String task : d.levelTasks()) {
                pdf.paragraph("    - " + task + ";");
            }
        }
        pdf.paragraph("3. Các dịch vụ khác Bên B đăng ký ghi trong bảng giá tại Điều "
                + (dayCare ? 3 : 4)
                + ". Bên A không thực hiện khám, chữa bệnh; khi cần, Bên A đưa người cao tuổi đến cơ sở khám, chữa"
                + " bệnh và báo ngay cho Bên B.");
        if (dayCare && !d.arrivalSchedule().isEmpty()) {
            pdf.paragraph("4. Lịch đến: " + String.join("; ", d.arrivalSchedule()) + ".");
        }

        pdf.heading("Điều " + article++ + ". Thời hạn hợp đồng");
        pdf.paragraph("Từ ngày " + d.startDate().format(DATE)
                + (d.endDate() == null
                        ? ", không xác định thời hạn."
                        : " đến hết ngày " + d.endDate().format(DATE) + ".")
                + " Gia hạn hợp đồng được lập thành phụ lục.");

        if (!dayCare) {
            pdf.heading("Điều " + article++ + ". Phòng ở");
            pdf.paragraph("Loại phòng: " + orBlank(d.roomTypeName()) + "."
                    + (d.bedLocation() == null ? "" : " Vị trí: " + d.bedLocation() + "."));
            pdf.paragraph("Bên A được chuyển người cao tuổi sang giường khác cùng loại phòng khi cần cho việc chăm sóc,"
                    + " an toàn và báo cho Bên B.");
        }

        pdf.heading("Điều " + article++ + ". Giá dịch vụ và thanh toán");
        List<List<String>> rows = new ArrayList<>();
        int no = 1;
        for (ServiceRow row : d.services()) {
            rows.add(List.of(
                    String.valueOf(no++),
                    row.name(),
                    period(row.period(), row.unit()),
                    money(row.unitPrice()),
                    row.quantity() == null
                            ? "1"
                            : row.quantity().stripTrailingZeros().toPlainString()));
        }
        pdf.table(List.of("STT", "Dịch vụ", "Kỳ tính / đơn vị", "Đơn giá (đồng)", "Số lượng"), rows, new float[] {
            0.6f, 4f, 1.8f, 1.8f, 1f
        });
        pdf.paragraph("1. Phí lưu trú, phí chăm sóc tính theo kỳ từ ngày bắt đầu hợp đồng, kể cả khi người cao tuổi"
                + " vào ở muộn hơn. Đơn giá trên giữ nguyên trong thời hạn hợp đồng; thay đổi giá phải lập phụ lục.");
        pdf.paragraph("2. Các khoản phát sinh ngoài hợp đồng tính theo bảng giá hiện hành của Bên A.");
        pdf.paragraph("3. Bên B thanh toán bằng tiền mặt tại Bên A hoặc chuyển khoản vào tài khoản của Bên A theo phiếu"
                + " báo phí.");

        pdf.heading("Điều " + article++ + ". Đặt cọc");
        pdf.paragraph(
                "Bên B đặt cọc cho Bên A số tiền " + money(d.depositAmount()) + " đồng trước khi người cao tuổi"
                        + " vào ở. Khi kết thúc hợp đồng, tiền đặt cọc được hoàn trả cho Bên B hoặc trừ vào khoản Bên B còn nợ.");

        if (!dayCare) {
            pdf.heading("Điều " + article++ + ". Tạm vắng và giữ giường");
            pdf.paragraph(
                    "Người cao tuổi về thăm nhà, nằm viện hoặc vắng mặt có thời hạn phải được Bên A ghi nhận. Bên A"
                            + " giữ giường của người cao tuổi trong thời gian vắng.");
            if (d.bedHoldPolicy() != null && !d.bedHoldPolicy().isBlank()) {
                pdf.paragraph(d.bedHoldPolicy());
            }
        }

        pdf.heading("Điều " + article++ + ". Quyền và nghĩa vụ của Bên A");
        pdf.paragraph(
                "1. Chăm sóc người cao tuổi theo mức chăm sóc và các dịch vụ đã thỏa thuận; bảo đảm chỗ ở, ăn uống,"
                        + " vệ sinh, an toàn.");
        pdf.paragraph(
                "2. Theo dõi sức khỏe hằng ngày; báo ngay cho Bên B khi người cao tuổi có dấu hiệu bất thường, cần"
                        + " cấp cứu hoặc chuyển viện.");
        pdf.paragraph("3. Thông báo cho Bên B về tình hình chăm sóc, chi phí và số dư của người cao tuổi.");
        pdf.paragraph(
                "4. Giữ bí mật thông tin cá nhân, thông tin sức khỏe của người cao tuổi; chỉ chia sẻ theo sự đồng ý"
                        + " của người cao tuổi hoặc theo quy định của pháp luật.");
        pdf.paragraph(
                "5. Được thu phí theo hợp đồng; được đánh giá lại mức chăm sóc khi sức khỏe người cao tuổi thay đổi"
                        + " và đề nghị điều chỉnh hợp đồng.");
        // Q-512 (006): căn cứ hỗ trợ dùng thuốc; viện không khám chữa bệnh, không kê đơn (Q-461)
        pdf.paragraph(
                "6. Hỗ trợ người cao tuổi dùng thuốc do Bên B gửi: thuốc theo toa của cơ sở y tế khi Bác sĩ của Bên A"
                        + " đã đối chiếu, xác nhận; thuốc không kê đơn dùng khi cần theo hướng dẫn của người đại diện Bên B. Bên A"
                        + " không khám bệnh, chữa bệnh, không kê đơn; báo Bên B sau mỗi lần dùng thuốc khi cần và đề nghị đưa đi"
                        + " khám khi cần dùng kéo dài.");

        pdf.heading("Điều " + article++ + ". Quyền và nghĩa vụ của Bên B");
        pdf.paragraph("1. Thanh toán đầy đủ, đúng hạn các khoản phí và nộp tiền đặt cọc theo hợp đồng.");
        pdf.paragraph(
                "2. Cung cấp trung thực thông tin sức khỏe, bệnh nền, dị ứng, thuốc đang dùng của người cao tuổi và"
                        + " báo cho Bên A khi có thay đổi.");
        pdf.paragraph("3. Báo trước cho Bên A khi đón người cao tuổi về nhà hoặc đưa đi vắng.");
        pdf.paragraph("4. Được thăm, được xem thông tin chăm sóc, chi phí của người cao tuổi; được đề nghị điều chỉnh,"
                + " chấm dứt hợp đồng.");
        pdf.paragraph("5. Thực hiện nội quy của Bên A.");
        pdf.paragraph(
                "6. Ủy quyền cho Bên A hỗ trợ người cao tuổi dùng thuốc không kê đơn khi cần theo hướng dẫn do người"
                        + " đại diện Bên B cung cấp; xác nhận hoặc báo sai hướng dẫn đã ghi qua cổng người thân; gửi đủ thuốc, đúng"
                        + " hạn dùng.");

        pdf.heading("Điều " + article++ + ". Chấm dứt hợp đồng");
        pdf.paragraph("1. Hợp đồng kết thúc khi hết thời hạn mà không gia hạn.");
        pdf.paragraph(
                "2. Hợp đồng chấm dứt trước thời hạn khi một bên đề nghị chấm dứt, hoặc khi người cao tuổi qua đời.");
        if (d.terminationCondition() != null && !d.terminationCondition().isBlank()) {
            pdf.paragraph("3. " + d.terminationCondition());
        }
        pdf.paragraph("Khi hợp đồng kết thúc hoặc chấm dứt, hai bên quyết toán chi phí đến ngày kết thúc.");

        pdf.heading("Điều " + article + ". Điều khoản chung");
        pdf.paragraph("1. Mọi thay đổi nội dung hợp đồng được lập thành phụ lục có chữ ký của hai bên; phụ lục là bộ"
                + " phận không tách rời của hợp đồng.");
        pdf.paragraph(
                "2. Tranh chấp phát sinh được hai bên thương lượng giải quyết; không thương lượng được thì giải quyết"
                        + " theo quy định của pháp luật.");
        pdf.paragraph("3. Hợp đồng có hiệu lực từ ngày ký, lập thành 02 bản có giá trị như nhau, mỗi bên giữ 01 bản.");

        pdf.signatures(
                List.of("ĐẠI DIỆN BÊN A", "ĐẠI DIỆN BÊN B"),
                List.of("(Ký, ghi rõ họ tên, đóng dấu)", "(Ký, ghi rõ họ tên)"));
        return pdf.toBytes();
    }

    private static void representative(PdfDocument pdf, RepresentativeDetails r) {
        pdf.fields(
                2,
                "Ông/Bà",
                r == null ? BLANK : r.fullName(),
                "Quan hệ với người cao tuổi",
                r == null || r.relationship() == null ? BLANK : relationship(r.relationship()),
                "Số CCCD/giấy tờ",
                r == null || r.idDocumentNumber() == null ? BLANK : r.idDocumentNumber(),
                "Điện thoại",
                r == null || r.phoneNumber() == null ? BLANK : r.phoneNumber());
        pdf.field("Địa chỉ", BLANK + BLANK);
    }

    private static String orBlank(String value) {
        return value == null || value.isBlank() ? BLANK : value;
    }

    static String residenceType(ResidenceType type) {
        return switch (type) {
            case LONG_TERM_RESIDENTIAL -> "Nội trú dài hạn";
            case SHORT_TERM_RESIDENTIAL -> "Nội trú ngắn ngày";
            case DAY_CARE -> "Bán trú";
        };
    }

    static String careLevel(CareLevel level) {
        return switch (level) {
            case BASIC -> "Cơ bản";
            case REGULAR -> "Thường xuyên";
            case SPECIAL -> "Đặc biệt";
        };
    }

    private static String relationship(FamilyRelationshipType type) {
        return switch (type) {
            case SPOUSE -> "Vợ/chồng";
            case CHILD -> "Con";
            case GRANDCHILD -> "Cháu";
            case SIBLING -> "Anh/chị/em";
            case OTHER -> "Khác";
        };
    }

    private static String period(BillingPeriod period, String unit) {
        if (period == null) return unit == null ? "" : unit;
        return switch (period) {
            case MONTH -> "Tháng";
            case DAY -> "Ngày";
            case SESSION -> "Buổi";
            case OCCURRENCE -> "Lần";
            case UNIT -> unit == null ? "Đơn vị" : unit;
        };
    }

    private static String money(BigDecimal amount) {
        return amount == null
                ? BLANK
                : NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
                        .format(amount);
    }
}
