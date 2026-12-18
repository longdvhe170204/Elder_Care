package com.eldercare.backend.billing.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.billing.web.request.RecordPurchasedRequest;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** api-010 RecordPurchased: urgentPurchase không bắt buộc; web chỉ gửi trường này khi mua gấp. */
class RecordPurchasedRequestTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void withoutUrgentPurchase_isReadAsANormalPurchase() {
        var request = json.readValue(
                "{\"actualAmount\":450000,\"purchasedOn\":\"2026-12-18\",\"receiptFileId\":2}",
                RecordPurchasedRequest.class);

        assertThat(request.actualAmount()).isEqualTo(450000L);
        assertThat(request.urgentPurchase()).isNotEqualTo(Boolean.TRUE);
    }
}
