package com.eldercare.backend.admission;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/services/{}/mismatched-price-contracts: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetServicesByIdMismatchedPriceContractsHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/services/999999999/mismatched-price-contracts";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
