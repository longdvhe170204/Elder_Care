package com.eldercare.backend.incident;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** POST /api/v1/incident-types: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PostIncidentTypesHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/incident-types";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.POST, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.POST, PATH);
    }
}
