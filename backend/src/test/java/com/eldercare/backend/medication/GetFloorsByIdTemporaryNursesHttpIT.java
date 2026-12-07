package com.eldercare.backend.medication;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/floors/{}/temporary-nurses: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetFloorsByIdTemporaryNursesHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/floors/999999999/temporary-nurses";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
