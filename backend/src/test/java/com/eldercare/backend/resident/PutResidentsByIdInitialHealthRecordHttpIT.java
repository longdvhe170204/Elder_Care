package com.eldercare.backend.resident;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** PUT /api/v1/residents/{}/initial-health-record: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PutResidentsByIdInitialHealthRecordHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/residents/999999999/initial-health-record";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.PUT, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.PUT, PATH);
    }
}
