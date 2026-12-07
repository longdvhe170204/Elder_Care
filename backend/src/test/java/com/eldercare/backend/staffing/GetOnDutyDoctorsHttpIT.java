package com.eldercare.backend.staffing;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/on-duty-doctors: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetOnDutyDoctorsHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/on-duty-doctors";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
