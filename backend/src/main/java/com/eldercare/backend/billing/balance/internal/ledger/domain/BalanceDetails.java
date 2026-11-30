package com.eldercare.backend.billing.balance.internal.ledger.domain;

import com.eldercare.backend.admission.api.dto.DepositStatus;
import com.eldercare.backend.billing.api.dto.BalanceStatus;
import java.util.List;

/**
 * Sổ theo schema {@code Balance} của api-017 (FR-002 → FR-004, FR-006): {@code debt} khi số dư âm; người xem là Hành
 * chính thì các trường ngoài số dư, số dư cọc, trạng thái đặt cọc, số cần thu ban đầu (Hành chính vẫn xem hợp đồng) để rỗng và liệt kê ở
 * {@code hiddenFields}. {@code depositRequired}, {@code advanceRequired}: khoản cọc, ứng trước tháng đầu của hợp đồng Hiệu
 * lực (Q-485: Kế toán không xem hợp đồng, lấy số cần thu ban đầu ở sổ).
 */
public record BalanceDetails(
        long residentId,
        String paymentCode,
        long balance,
        long depositBalance,
        Long debt,
        BalanceStatus status,
        Integer daysCovered,
        Long unfinalizedTotal,
        DepositStatus depositStatus,
        Long depositRequired,
        Long advanceRequired,
        Boolean remindersStopped,
        PaymentInstructions paymentInstructions,
        Representative representative,
        List<String> hiddenFields) {

    /** Người đại diện hiệu lực hiện tại (chủ dự án chọn 2026-11-22): Kế toán chọn người nhận hoàn tiền (FR-014). */
    public record Representative(long familyMemberId, String fullName) {}

    /** Trường Hành chính không xem (E-12: Hành chính chỉ thấy số dư, số dư cọc, trạng thái đặt cọc). */
    public static final List<String> OFFICE_HIDDEN = List.of(
            "paymentCode",
            "debt",
            "status",
            "daysCovered",
            "unfinalizedTotal",
            "remindersStopped",
            "paymentInstructions",
            "representative");

    public BalanceDetails forOfficeStaff() {
        return new BalanceDetails(
                residentId,
                null,
                balance,
                depositBalance,
                null,
                null,
                null,
                null,
                depositStatus,
                depositRequired,
                advanceRequired,
                null,
                null,
                null,
                OFFICE_HIDDEN);
    }
}
