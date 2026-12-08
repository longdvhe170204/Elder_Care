package com.eldercare.backend.common.error.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.UnmetCondition;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.server.ResponseStatusException;

/** Câu báo lỗi trả cho người dùng: tiếng Việt, không có mã đặc tả (NFR-02, TC-SEC-012). */
class ProblemDetailsMessageTest {

    private final ProblemDetailsHandler handler = new ProblemDetailsHandler();

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "Người cao tuổi đã có tài khoản (FR-067)|Người cao tuổi đã có tài khoản",
                "Đã có hợp đồng hiệu lực (BR-M01-09, 10; FR-020)|Đã có hợp đồng hiệu lực",
                "Chọn ngày sau ngày gần nhất (01/12/2026, Q-478)|Chọn ngày sau ngày gần nhất (01/12/2026)",
                "Không giới hạn (feature 016 FR-010a) cho vai trò này|Không giới hạn cho vai trò này",
                "Phòng đã đầy (tầng 1)|Phòng đã đầy (tầng 1)"
            })
    void NFR_02_boMaDacTaKhoiCauBao(String message, String shown) {
        var response = handler.handle(new BusinessException(HttpStatus.CONFLICT, "X", message));

        assertThat(response.getBody().getDetail()).isEqualTo(shown);
    }

    @Test
    void NFR_02_boMaDacTaKhoiMoTaDieuKien_giuNguyenMaDieuKien() {
        var response = handler.handle(new ConditionNotMetException(
                List.of(new UnmetCondition("FR-003", "Cần ít nhất một vai trò (FR-003)"))));

        @SuppressWarnings("unchecked")
        var conditions =
                (List<UnmetCondition>) response.getBody().getProperties().get("unmetConditions");
        assertThat(conditions).containsExactly(new UnmetCondition("FR-003", "Cần ít nhất một vai trò"));
    }

    @Test
    void NFR_02_loiCuaKhungMayChu_baoBangTiengViet() throws Exception {
        assertThat(detail(new HttpRequestMethodNotSupportedException("GET")))
                .isEqualTo("Máy chủ không hỗ trợ thao tác này.");
        assertThat(detail(new MissingServletRequestParameterException("shiftId", "Long")))
                .isEqualTo("Yêu cầu thiếu dữ liệu hoặc dữ liệu sai định dạng. Kiểm tra lại rồi gửi lại.");
    }

    @Test
    void NFR_02_cauBaoVietSanCuaLenh_giuNguyen() throws Exception {
        assertThat(detail(new ResponseStatusException(HttpStatus.NOT_FOUND, "Không có việc định kỳ này")))
                .isEqualTo("Không có việc định kỳ này");
    }

    private String detail(Exception exception) throws Exception {
        ResponseEntity<Object> response =
                handler.handleException(exception, new ServletWebRequest(new MockHttpServletRequest()));
        return ((ProblemDetail) response.getBody()).getDetail();
    }
}
