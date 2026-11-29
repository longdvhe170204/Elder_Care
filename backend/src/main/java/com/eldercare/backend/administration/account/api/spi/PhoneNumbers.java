package com.eldercare.backend.administration.account.api.spi;

import java.util.List;
import java.util.Optional;

/**
 * Khóa so số điện thoại cho tự đặt lại mật khẩu bằng số (FR-052a, sửa 2026-11-29): bỏ ký tự không phải chữ số, đầu
 * {@code 84} của số 11 chữ số coi như {@code 0}. Bản cài {@link StaffProfileApi#staffIdsWithPhone} và
 * {@link FamilyRelationshipApi#familyMembersWithPhone} so số trong hồ sơ theo cùng khóa.
 */
public final class PhoneNumbers {

    private PhoneNumbers() {}

    /** Khóa của số; rỗng khi không có chữ số nào hoặc quá 15 chữ số. */
    public static Optional<String> key(String phoneNumber) {
        if (phoneNumber == null) {
            return Optional.empty();
        }
        String digits = phoneNumber.replaceAll("[^0-9]", "");
        if (digits.isEmpty() || digits.length() > 15) {
            return Optional.empty();
        }
        if (digits.length() == 11 && digits.startsWith("84")) {
            digits = "0" + digits.substring(2);
        }
        return Optional.of(digits);
    }

    /** Các dạng chữ số trong hồ sơ cho cùng một khóa ({@code 0…} và {@code 84…}), để so bằng SQL. */
    public static List<String> digitForms(String key) {
        return key.length() == 10 && key.startsWith("0") ? List.of(key, "84" + key.substring(1)) : List.of(key);
    }
}
