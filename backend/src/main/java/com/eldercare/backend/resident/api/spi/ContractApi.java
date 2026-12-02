package com.eldercare.backend.resident.api.spi;

import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import com.eldercare.backend.resident.api.dto.ResidenceTypePeriod;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** SPI: M02 (004) cài (FR-009, FR-025, FR-052, FR-053). */
public interface ContractApi {

    Optional<ResidenceType> currentResidenceType(long residentId, LocalDate date);

    /**
     * Như {@link #currentResidenceType} cho nhiều người trong một lần đọc (danh sách hồ sơ); người không có loại lưu trú
     * tại ngày thì không có khóa.
     */
    default Map<Long, ResidenceType> currentResidenceTypes(Collection<Long> residentIds, LocalDate date) {
        Map<Long, ResidenceType> result = new HashMap<>();
        for (long id : residentIds) currentResidenceType(id, date).ifPresent(type -> result.put(id, type));
        return result;
    }

    List<ResidenceTypePeriod> residenceTypeHistory(long residentId);

    /**
     * Mức gia đình chọn: mức dự kiến của lượt đăng ký đang mở (Đang xử lý, Đang chờ); không có lượt mở thì rỗng. Phiếu đánh
     * giá đầu vào hiện để Bác sĩ tham khảo (Q-476, Q-477; 001 FR-025), không chọn sẵn mức (Q-307).
     */
    Optional<CareLevel> familyChosenCareLevel(long residentId);
}
