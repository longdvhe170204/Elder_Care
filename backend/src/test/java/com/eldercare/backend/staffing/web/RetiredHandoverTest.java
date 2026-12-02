package com.eldercare.backend.staffing.web;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.common.error.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.junit.jupiter.api.Test;

class RetiredHandoverTest {
    @Test
    void Q476_oldClientsCannotMutateEndOfShiftHandoversButCanReadHistory() {
        var controller = new HandoverController(null, null, null, null);
        var request = mock(HttpServletRequest.class);
        for (String method : List.of("POST", "PUT", "DELETE", "PATCH")) {
            when(request.getMethod()).thenReturn(method);
            assertThatThrownBy(() -> controller.historicalOnly(request))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            e -> assertThat(e.errorCode()).isEqualTo("END_OF_SHIFT_HANDOVER_RETIRED"));
        }
        when(request.getMethod()).thenReturn("GET");
        assertThatCode(() -> controller.historicalOnly(request)).doesNotThrowAnyException();
    }
}
