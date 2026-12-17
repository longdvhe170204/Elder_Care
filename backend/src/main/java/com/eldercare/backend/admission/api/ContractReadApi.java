package com.eldercare.backend.admission.api;

import com.eldercare.backend.admission.api.dto.AttendanceScheduleView;
import com.eldercare.backend.admission.api.dto.ContractAddendumView;
import com.eldercare.backend.admission.api.dto.ContractContentView;
import com.eldercare.backend.admission.api.dto.ContractServiceLineView;
import com.eldercare.backend.admission.api.dto.ContractView;
import com.eldercare.backend.admission.api.dto.DepositAmountView;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Đọc hợp đồng cho 003, 005, 010, 012, 017, 018 (tên logic {@code HopDongDocApi}; contracts mục 1.2). Chỉ đọc; trường
 * tài chính mang nhóm {@code FINANCE}.
 */
public interface ContractReadApi {

    /** FR-024: nội dung hiệu lực tại ngày, kèm đơn giá đã ghi; rỗng khi không có hợp đồng hiệu lực ngày đó. */
    Optional<ContractContentView> contentAtDate(long residentId, LocalDate date);

    Optional<ContractView> contract(long contractId);

    List<ContractView> ofResident(long residentId);

    /** 017 (FR-030): khoản đặt cọc cần có. */
    Optional<DepositAmountView> depositAmount(long contractId);

    /** Phụ lục của hợp đồng theo số phụ lục. */
    default List<ContractAddendumView> addenda(long contractId) {
        return List.of();
    }

    /** Dịch vụ trong nội dung đang áp dụng tại {@code date}; rỗng khi hợp đồng chưa có phiên bản. */
    default List<ContractServiceLineView> servicesAt(long contractId, LocalDate date) {
        return List.of();
    }

    /**
     * 017 (Q-484, Q-485): ứng trước tháng đầu, một tháng phí cố định không gồm phụ phí chăm sóc; rỗng khi thiếu đơn giá.
     * Sổ số dư trả cho Kế toán làm số cần thu ban đầu vì Kế toán không xem hợp đồng.
     */
    Optional<BigDecimal> advanceAmount(long contractId);

    /** HopDongDocApi.lichDenTaiNgay: 005 điểm danh, 008 nhân lực ca, 011 suất ăn; không trả trường tài chính. */
    List<AttendanceScheduleView> attendanceOn(long residentId, LocalDate date);

    /** Nơi gọi sắp hỏi {@link #attendanceOn} cho nhiều người: đọc trước trong vài câu; không đổi kết quả. */
    default void prefetchAttendance(Collection<Long> residentIds, LocalDate date) {}
}
