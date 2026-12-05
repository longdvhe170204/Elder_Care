package com.eldercare.backend.incident.internal.emergency.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import com.eldercare.backend.common.document.FacilityInfo;
import com.eldercare.backend.health.api.FacilityContactApi;
import com.eldercare.backend.health.api.dto.FacilityContactView;
import org.junit.jupiter.api.Test;

/**
 * Gọi 115 và phiếu tóm tắt chuyển viện lấy số điện thoại viện từ cùng nguồn với nút SOS của người cao tuổi
 * (FacilityContactApi), không từ thông tin viện in trên chứng từ (CFG-M11-11) vốn có thể bị bỏ trống.
 */
class EmergencyFacilityInfoTest {

    private final ParameterApi parameters = mock(ParameterApi.class);
    private final FacilityContactApi contact = mock(FacilityContactApi.class);
    private final EmergencyFacilityInfo info = new EmergencyFacilityInfo(parameters, contact);

    private void documentInfo(FacilityInfo value) {
        var parameter = mock(ParameterValue.class);
        when(parameter.isSet()).thenReturn(value != null);
        if (value != null) when(parameter.asTable(FacilityInfo.class)).thenReturn(value);
        when(parameters.read(ParameterCode.CFG_M11_11)).thenReturn(parameter);
    }

    private void contactPhone(String phone) {
        when(contact.current()).thenReturn(new FacilityContactView(phone, null, 1));
    }

    @Test
    void BF_06_phoneComesFromFacilityContactWhenDocumentInfoHasNone() {
        documentInfo(new FacilityInfo("Elder Care", null, null, null, null));
        contactPhone("02400000000");

        var result = info.current();

        assertThat(result.name()).isEqualTo("Elder Care");
        assertThat(result.phone()).isEqualTo("02400000000");
    }

    @Test
    void BF_06_facilityContactOverridesDocumentPhone() {
        documentInfo(new FacilityInfo("Elder Care", "12 Đường Láng", "0109999999", "0111111111", 5L));
        contactPhone("02400000000");

        var result = info.current();

        assertThat(result.phone()).isEqualTo("02400000000");
        assertThat(result.address()).isEqualTo("12 Đường Láng");
        assertThat(result.taxCode()).isEqualTo("0109999999");
        assertThat(result.logoFileId()).isEqualTo(5L);
    }

    @Test
    void BF_06_keepsDocumentPhoneWhenFacilityContactNotConfigured() {
        documentInfo(new FacilityInfo("Elder Care", null, null, "0111111111", null));
        contactPhone(null);

        assertThat(info.current().phone()).isEqualTo("0111111111");
    }

    @Test
    void BF_06_phoneOnlyWhenNoDocumentInfoAtAll() {
        documentInfo(null);
        contactPhone("02400000000");

        var result = info.current();

        assertThat(result.phone()).isEqualTo("02400000000");
        assertThat(result.name()).isNull();
    }

    @Test
    void BF_06_nullWhenNothingConfigured() {
        documentInfo(null);
        contactPhone("  ");

        assertThat(info.current()).isNull();
    }
}
