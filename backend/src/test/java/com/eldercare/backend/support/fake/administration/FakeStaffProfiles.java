package com.eldercare.backend.support.fake.administration;

import com.eldercare.backend.administration.account.api.spi.PhoneNumbers;
import com.eldercare.backend.administration.account.api.spi.StaffProfileApi;
import com.eldercare.backend.administration.account.api.spi.StaffStatus;
import com.eldercare.backend.common.Role;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Bản giả {@link StaffProfileApi} (008 cài): mặc định Đang làm việc, chức danh không dùng hệ thống. */
public class FakeStaffProfiles implements StaffProfileApi {

    private final Map<Long, StaffStatus> statuses = new HashMap<>();
    private final Map<Long, Role> positionRoles = new HashMap<>();
    private final Map<Long, String> createdMinimal = new HashMap<>();
    private final Map<Long, String> names = new HashMap<>();
    private final Map<Long, String> phones = new HashMap<>();
    private final Map<Long, String> emails = new HashMap<>();
    // Dải riêng, không trùng support/TestUsers (từ 5.000.000) vì hai bên cùng ghi staff_id vào bảng account
    private long nextStaffId = 6_000_000;

    public FakeStaffProfiles staff(long staffId, Role positionRole) {
        positionRoles.put(staffId, positionRole);
        return this;
    }

    public FakeStaffProfiles status(long staffId, StaffStatus status) {
        statuses.put(staffId, status);
        return this;
    }

    @Override
    public StaffStatus status(long staffId, LocalDate date) {
        return statuses.getOrDefault(staffId, StaffStatus.WORKING);
    }

    @Override
    public Optional<Role> positionRole(long staffId) {
        return Optional.ofNullable(positionRoles.get(staffId));
    }

    /** Hồ sơ tối thiểu: id mới tăng dần, ghi lại họ tên để test kiểm. */
    @Override
    public synchronized long createMinimal(String fullName, Role positionRole) {
        long staffId = ++nextStaffId;
        createdMinimal.put(staffId, fullName);
        positionRoles.put(staffId, positionRole);
        return staffId;
    }

    public FakeStaffProfiles name(long staffId, String fullName) {
        names.put(staffId, fullName);
        return this;
    }

    /** Họ tên đặt bằng {@link #name} hoặc khi tạo hồ sơ tối thiểu. */
    @Override
    public Optional<String> fullName(long staffId) {
        return Optional.ofNullable(names.getOrDefault(staffId, createdMinimal.get(staffId)));
    }

    public FakeStaffProfiles phone(long staffId, String phoneNumber) {
        phones.put(staffId, phoneNumber);
        return this;
    }

    /** Số đặt bằng {@link #phone}; mặc định không có số. */
    @Override
    public Optional<String> phoneNumber(long staffId) {
        return Optional.ofNullable(phones.get(staffId));
    }

    /** Hồ sơ có số cùng khóa {@link PhoneNumbers#key}. */
    @Override
    public List<Long> staffIdsWithPhone(String phoneKey) {
        return phones.entrySet().stream()
                .filter(e ->
                        PhoneNumbers.key(e.getValue()).filter(phoneKey::equals).isPresent())
                .map(Map.Entry::getKey)
                .sorted()
                .toList();
    }

    public FakeStaffProfiles email(long staffId, String email) {
        emails.put(staffId, email);
        return this;
    }

    /** Email đặt bằng {@link #email} hoặc {@link #updateContact}; mặc định không có. */
    @Override
    public Optional<String> email(long staffId) {
        return Optional.ofNullable(emails.get(staffId));
    }

    /** Ghi liên hệ như bản thật (không ghi nhật ký); null là xóa. */
    @Override
    public void updateContact(long staffId, String phoneNumber, String email) {
        if (phoneNumber == null) phones.remove(staffId);
        else phones.put(staffId, phoneNumber);
        if (email == null) emails.remove(staffId);
        else emails.put(staffId, email);
    }

    /** Hồ sơ đã tạo bằng {@link #createMinimal}: id → họ tên. */
    public Map<Long, String> createdMinimal() {
        return Map.copyOf(createdMinimal);
    }
}
