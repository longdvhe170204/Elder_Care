package com.eldercare.backend.support.fake.resident;

import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.Gender;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Bản giả {@link ResidentApi} (001 cài) cho 002, 003, 007…: test đặt người cao tuổi bằng {@link #resident}, đổi trạng
 * thái bằng {@link #changeStatus}. Trạng thái cuối là Kết thúc lưu trú, Qua đời, Hủy tiếp nhận (mục 5.5).
 */
public class FakeResidents implements ResidentApi {

    private static final Set<ResidentStatus> FINAL_STATUSES =
            Set.of(ResidentStatus.RESIDENCY_ENDED, ResidentStatus.DECEASED, ResidentStatus.ADMISSION_CANCELLED);

    private record Entry(
            IdentityView identity, Optional<Gender> gender, ResidentStatus status, Optional<Instant> finalStatusAt) {}

    private final Map<Long, Entry> residents = new HashMap<>();

    public FakeResidents resident(long residentId, String fullName, Gender gender, ResidentStatus status) {
        IdentityView identity = new IdentityView(residentId, "NCT-2026-" + residentId, fullName, Optional.empty());
        residents.put(residentId, new Entry(identity, Optional.ofNullable(gender), status, Optional.empty()));
        return this;
    }

    /** Đổi trạng thái; sang trạng thái cuối thì ghi thời điểm {@code at}. */
    public FakeResidents changeStatus(long residentId, ResidentStatus status, Instant at) {
        Entry e = entry(residentId);
        Optional<Instant> finalAt = FINAL_STATUSES.contains(status) ? Optional.of(at) : Optional.empty();
        residents.put(residentId, new Entry(e.identity(), e.gender(), status, finalAt));
        return this;
    }

    /** Đã đặt người cao tuổi này chưa (test có truy vấn quét toàn bảng tự đặt người lạ do test khác để lại). */
    public boolean has(long residentId) {
        return residents.containsKey(residentId);
    }

    private Entry entry(long residentId) {
        Entry e = residents.get(residentId);
        if (e == null) {
            throw new IllegalArgumentException("Chưa đặt người cao tuổi " + residentId + " trong FakeResidents");
        }
        return e;
    }

    @Override
    public ResidentStatus status(long residentId) {
        return entry(residentId).status();
    }

    @Override
    public IdentityView identity(long residentId) {
        return entry(residentId).identity();
    }

    @Override
    public Optional<Instant> finalStatusAt(long residentId) {
        // Như bản thật (ResidentApiImpl): không có hồ sơ thì không có mốc trạng thái cuối. Job loại bỏ dữ liệu quét cả
        // dòng sót của test khác (000 T112), không được dừng vì mã chưa đặt ở bản giả.
        Entry e = residents.get(residentId);
        return e == null ? Optional.empty() : e.finalStatusAt();
    }

    @Override
    public boolean isFinalStatus(long residentId) {
        // Như bản thật (ResidentApiImpl: finalStatusAt rỗng thì không phải trạng thái cuối). Job số dư hằng ngày của
        // 017
        // quét mọi dòng số dư, gồm dòng sót của test khác chưa đặt ở bản giả; ném lỗi ở đây làm US5_BalanceStatusIT đỏ
        // tùy thứ tự chạy (CI develop sau #191, 2026-11-19)
        Entry e = residents.get(residentId);
        return e != null && FINAL_STATUSES.contains(e.status());
    }

    @Override
    public Optional<Gender> gender(long residentId) {
        return entry(residentId).gender();
    }

    @Override
    public Optional<LocalDate> dateOfBirth(long residentId) {
        return Optional.empty();
    }

    @Override
    public Optional<Long> previousProfileId(long residentId) {
        return Optional.empty();
    }

    @Override
    public List<Long> byStatus(Set<ResidentStatus> statuses) {
        return residents.entrySet().stream()
                .filter(e -> statuses.contains(e.getValue().status()))
                .map(Map.Entry::getKey)
                .sorted()
                .toList();
    }
}
