package com.eldercare.backend.resident;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/residents/{}/health-items: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetResidentsByIdHealthItemsHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/residents/999999999/health-items";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
