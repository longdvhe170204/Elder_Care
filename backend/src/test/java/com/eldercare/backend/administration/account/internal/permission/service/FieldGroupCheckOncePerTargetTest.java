package com.eldercare.backend.administration.account.internal.permission.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.FieldGroup;
import com.eldercare.backend.administration.account.api.FieldVisibilityApi;
import com.eldercare.backend.administration.account.api.VisibilityTarget;
import com.eldercare.backend.administration.account.api.dto.InfoGroup;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.dto.Visibility;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

/**
 * FR-022: mỗi trường có nhóm kiểm quyền xem lúc ghi JSON, cả khi ghi {@code hiddenFields}; trong một lần ghi, cùng đối
 * tượng và nhóm chỉ kiểm một lần (đo 2026-12-02: Điều dưỡng {@code GET /residents} 2 hồ sơ, 24 lần kiểm phạm vi sau khi
 * transaction đã đóng). Lần ghi sau kiểm lại.
 */
class FieldGroupCheckOncePerTargetTest {

    record Row(
            @FieldGroup(InfoGroup.HEALTH) String allergy,
            @FieldGroup(InfoGroup.HEALTH) String diagnosis,
            @FieldGroup(InfoGroup.CONTACT) String phone,
            List<String> hiddenFields,
            long resident)
            implements VisibilityTarget {
        @Override
        public Target visibilityTarget() {
            return new Target("M01.RESIDENT", Long.toString(resident), resident, null);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void FR_022_eachTargetAndGroupCheckedOncePerSerialization() {
        var visibility = mock(FieldVisibilityApi.class);
        when(visibility.canView(any(), eq(InfoGroup.HEALTH), any())).thenReturn(Visibility.FULL);
        when(visibility.canView(any(), eq(InfoGroup.CONTACT), any())).thenReturn(Visibility.NONE);
        ObjectProvider<CurrentUser> users = mock(ObjectProvider.class);
        when(users.getObject()).thenReturn(mock(CurrentUser.class));
        ObjectProvider<FieldVisibilityApi> api = mock(ObjectProvider.class);
        when(api.getObject()).thenReturn(visibility);
        var mapper = JsonMapper.builder()
                .addModule(new SimpleModule().setSerializerModifier(new FieldGroupSerializerModifier(users, api)))
                .build();
        var rows = List.of(new Row("a", "d", "p", null, 1), new Row("a", "d", "p", null, 2));

        String json = mapper.writeValueAsString(rows);

        assertThat(json).doesNotContain("\"phone\":").contains("\"hiddenFields\":[\"phone\"]", "\"allergy\":\"a\"");
        // 2 hồ sơ × 2 nhóm
        verify(visibility, times(4)).canView(any(), any(), any());

        mapper.writeValueAsString(rows);
        verify(visibility, times(8)).canView(any(), any(), any());
    }
}
