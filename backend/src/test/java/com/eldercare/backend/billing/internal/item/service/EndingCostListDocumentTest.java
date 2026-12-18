package com.eldercare.backend.billing.internal.item.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.billing.api.dto.CostItemView;
import com.eldercare.backend.billing.api.dto.CostStatementType;
import com.eldercare.backend.billing.api.dto.CostStatementView;
import com.eldercare.backend.billing.api.dto.CostType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

/** Bảng kê chi phí kết thúc lưu trú (Q-556). */
class EndingCostListDocumentTest {

    // Demo 2026-12-18: cột Ngày hẹp nên ngày bị gãy thành "01/12/20" và "26"
    @Test
    void Q_556_dateStaysOnOneLine() throws Exception {
        var item = new CostItemView(
                1,
                CostType.RESIDENCY_FEE,
                "EVENT_BASED",
                null,
                "Phí lưu trú",
                null,
                null,
                LocalDate.of(2026, 12, 20),
                BigDecimal.ONE,
                "ngày",
                180_000L,
                Map.of(),
                null,
                180_000L,
                List.of(),
                "DRAFT",
                null,
                null,
                List.of(),
                List.of(),
                List.of(),
                180_000L,
                List.of());
        var statement = new CostStatementView(
                1, "2026-12", 1, CostStatementType.REGULAR, true, null, "OPEN", List.of(), 180_000L, List.of(item));

        byte[] pdf = EndingCostListDocument.pdf("Nguyễn Văn A", List.of(statement));

        PdfReader reader = new PdfReader(pdf);
        String text = new PdfTextExtractor(reader).getTextFromPage(1);
        reader.close();
        assertThat(text).contains("20/12/2026");
    }
}
