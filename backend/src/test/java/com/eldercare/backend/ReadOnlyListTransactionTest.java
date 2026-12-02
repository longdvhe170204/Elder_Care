package com.eldercare.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.transaction.annotation.Transactional;

/**
 * Danh sách gọi dịch vụ cho từng dòng, mỗi lời gọi mở một transaction riêng (5 câu SQL mỗi transaction). Đo 2026-12-02:
 * {@code GET /residents} 101 transaction, khoảng 500 trên 656 câu; {@code GET /assets} 121 transaction. Các API đọc này
 * chạy trong một transaction chỉ đọc để lời gọi bên trong dùng chung.
 */
class ReadOnlyListTransactionTest {

    @ParameterizedTest
    @CsvSource({
        "com.eldercare.backend.resident.web.ResidentController, search",
        "com.eldercare.backend.resident.web.ResidentController, get",
        "com.eldercare.backend.roombedallocation.web.AssetController, list",
        "com.eldercare.backend.roombedallocation.web.RoomController, list"
    })
    void readEndpointRunsInOneReadOnlyTransaction(String controller, String method) throws Exception {
        Method found = Arrays.stream(Class.forName(controller).getDeclaredMethods())
                .filter(m -> m.getName().equals(method))
                .findFirst()
                .orElseThrow();
        Transactional tx = found.getAnnotation(Transactional.class);
        assertThat(tx).as(controller + "#" + method).isNotNull();
        assertThat(tx.readOnly()).isTrue();
    }
}
