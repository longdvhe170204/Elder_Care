package com.eldercare.backend.family;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.http.MediaType;

/**
 * 012 FR-087 (Q-504, test luồng BF-12 2026-12-05): mẫu phiếu đăng ký người thân in PDF để người đại diện ký, liệt kê người
 * thân có quan hệ Hiệu lực và các quyền đánh dấu trên phiếu; người không ghi phiếu được thì không tải được.
 */
class Q_504_RegistrationFormDocumentIT extends FamilyCommandTestBase {

    @Test
    void officeDownloadsForm_listingActiveRelativesAndRights() throws Exception {
        long a = resident(ResidentStatus.IN_RESIDENCE);
        relate(a, member("Trần Đại Diện"), true, true);
        relate(a, member("Trần Con Út"), false, false);

        byte[] pdf = mvc.perform(get("/api/v1/residents/" + a + "/family-registration-forms/document")
                        .header("Authorization", office))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        assertThat(new String(pdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
        String text = text(pdf);
        assertThat(text)
                .contains("PHIẾU ĐĂNG KÝ NGƯỜI THÂN")
                .contains("Trần Đại Diện")
                .contains("Trần Con Út")
                .contains("Đăng ký thăm")
                .contains("Được phép đón")
                .contains("Người đại diện");
    }

    @Test
    void staffWithoutRegistrationRight_cannotDownload() throws Exception {
        long a = resident(ResidentStatus.IN_RESIDENCE);
        relate(a, member("Trần Đại Diện"), true, true);

        mvc.perform(get("/api/v1/residents/" + a + "/family-registration-forms/document")
                        .header("Authorization", staffSession(Role.KITCHEN_STAFF)))
                .andExpect(status().isForbidden());
    }

    private static String text(byte[] pdf) {
        try {
            PdfReader reader = new PdfReader(pdf);
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            StringBuilder text = new StringBuilder();
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                text.append(extractor.getTextFromPage(page)).append('\n');
            }
            reader.close();
            return text.toString().replaceAll("\\s+", " ");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
