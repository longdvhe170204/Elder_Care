package com.eldercare.backend.incident;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/incident-residents: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetIncidentResidentsHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/incident-residents";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
