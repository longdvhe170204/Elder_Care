package com.eldercare.backend.admission;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/contracts/{}/non-standard-terms: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetContractsByIdNonStandardTermsHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/contracts/999999999/non-standard-terms";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
