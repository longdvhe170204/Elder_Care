package com.eldercare.backend.medication;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** PATCH /api/v1/prescriptions/{}/instruction-note: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PatchPrescriptionsByIdInstructionNoteHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/prescriptions/999999999/instruction-note";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.PATCH, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.PATCH, PATH);
    }
}
