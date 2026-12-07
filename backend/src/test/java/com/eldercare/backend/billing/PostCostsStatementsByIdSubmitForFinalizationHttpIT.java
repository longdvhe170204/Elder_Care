package com.eldercare.backend.billing;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** POST /api/v1/costs/statements/{}/submit-for-finalization: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PostCostsStatementsByIdSubmitForFinalizationHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/costs/statements/999999999/submit-for-finalization";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.POST, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.POST, PATH);
    }
}
