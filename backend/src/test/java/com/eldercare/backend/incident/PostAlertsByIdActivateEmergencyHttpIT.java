package com.eldercare.backend.incident;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** POST /api/v1/alerts/{}/activate-emergency: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PostAlertsByIdActivateEmergencyHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/alerts/999999999/activate-emergency";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.POST, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.POST, PATH);
    }
}
