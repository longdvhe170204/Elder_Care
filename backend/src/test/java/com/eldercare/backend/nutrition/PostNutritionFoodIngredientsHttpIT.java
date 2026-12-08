package com.eldercare.backend.nutrition;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** POST /api/v1/nutrition/food-ingredients: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PostNutritionFoodIngredientsHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/nutrition/food-ingredients";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.POST, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.POST, PATH);
    }
}
