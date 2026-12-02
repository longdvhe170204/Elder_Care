package com.eldercare.backend.incident;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.incident.api.dto.EmergencyFamilyContactView;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Số để cụ gọi: của người đại diện (người thứ nhất có số điện thoại), chưa có người đại diện thì người liên hệ chính;
 * app lưu sẵn trong máy ({@code GET /sos/contacts}) và dùng cả khi lệnh SOS bị từ chối vì cụ không ở viện.
 */
class BR_47_SosContactsIT extends SosTestBase {
    static final String CONTACTS = "/api/v1/sos/contacts";

    @Test
    void BR_47_contacts_usesFirstRepresentativeWithPhone() throws Exception {
        when(family.representatives(resident))
                .thenReturn(List.of(
                        new EmergencyFamilyContactView(1, "Không có số", Optional.empty()),
                        new EmergencyFamilyContactView(2, "Lê Văn Cường", Optional.of("0911000101"))));
        when(family.primaryContact(resident))
                .thenReturn(Optional.of(new EmergencyFamilyContactView(3, "Liên hệ chính", Optional.of("0900000003"))));

        mvc.perform(get(CONTACTS).header("X-Device-Token", deviceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.familyName").value("Lê Văn Cường"))
                .andExpect(jsonPath("$.familyPhone").value("0911000101"))
                .andExpect(jsonPath("$.emergencyNumber").value("115"));
    }

    @Test
    void BR_47_contacts_noRepresentative_fallsBackToPrimaryContact() throws Exception {
        when(family.representatives(resident)).thenReturn(List.of());
        when(family.primaryContact(resident))
                .thenReturn(Optional.of(new EmergencyFamilyContactView(3, "Liên hệ chính", Optional.of("0900000003"))));

        mvc.perform(get(CONTACTS).header("X-Device-Token", deviceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.familyPhone").value("0900000003"));
    }

    @Test
    void BR_47_contacts_nobody_hasNoFamilyPhone() throws Exception {
        when(family.representatives(resident)).thenReturn(List.of());
        when(family.primaryContact(resident)).thenReturn(Optional.empty());

        mvc.perform(get(CONTACTS).header("X-Device-Token", deviceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.familyPhone").doesNotExist())
                .andExpect(jsonPath("$.emergencyNumber").value("115"));
    }

    @Test
    void BR_47_contacts_wrongToken_401() throws Exception {
        mvc.perform(get(CONTACTS).header("X-Device-Token", "sai")).andExpect(status().isUnauthorized());
    }

    @Test
    void BR_47_refusedWhenAbsent_carriesRepresentativePhone() throws Exception {
        when(residents.status(resident)).thenReturn(ResidentStatus.TEMPORARILY_ABSENT);
        when(family.representatives(resident))
                .thenReturn(List.of(new EmergencyFamilyContactView(2, "Lê Văn Cường", Optional.of("0911000101"))));

        press("k-contact")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.contacts.familyPhone").value("0911000101"))
                .andExpect(jsonPath("$.contacts.familyName").value("Lê Văn Cường"));
    }
}
