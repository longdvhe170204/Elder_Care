package com.eldercare.backend.incident;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/trend-rules: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetTrendRulesHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/trend-rules";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
