package com.eldercare.backend.family;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/feedback/{}/assignable-staff: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetFeedbackByIdAssignableStaffHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/feedback/999999999/assignable-staff";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
