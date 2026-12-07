package com.eldercare.backend.care;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** PUT /api/v1/result-values/{}: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PutResultValuesByIdHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/result-values/999999999";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.PUT, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.PUT, PATH);
    }
}
