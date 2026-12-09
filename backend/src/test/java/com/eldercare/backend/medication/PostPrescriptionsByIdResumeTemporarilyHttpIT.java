package com.eldercare.backend.medication;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** POST /api/v1/prescriptions/{}/resume-temporarily: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PostPrescriptionsByIdResumeTemporarilyHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/prescriptions/999999999/resume-temporarily";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.POST, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.POST, PATH);
    }
}
