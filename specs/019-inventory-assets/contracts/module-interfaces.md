# Giao diện giữa module: Feature 019

**Ngày**: 2026-10-10 | **Plan**: [../plan.md](../plan.md)

Feature 019 thêm gói vào hai module: `billing.muasam`, `roombedallocation.taisan`, `roombedallocation.lichxe` (research W-01, W-02). Gói `nutrition.kho` bỏ theo Q-392. Hàm ghi có ghi chú `MANDATORY` chạy trong transaction của lệnh gọi.

---

## 1. Port nội bộ đã khai cho 019

| Port (module, người khai) | Vai trò của 019 |
| --- | --- |
| `GiuongTheoTaiSanPort` (M03, 003) | Dùng: `kiemTraLenhTaiSan`, `apLenhTaiSan`, `daGanDauChoChuyenNguoi`, `daGoDauChoChuyenNguoi`, `giuongTrongPhuHopChoNguoiDangNam` |
| `TaiSanGiuongPort` (M03, 003) | Cài: `ghiTangChoGiuong` (trong lệnh Tạo giường), `mangDauChoChuyenNguoi`, `giuongMangDau` |

---

## 2. Giao diện mới

### 2.1. SPI `roombedallocation.api.YeuCauMuaSamPort` (M11 cài cho M03; `billing.api.YeuCauMuaSamApi` cho kho bỏ theo Q-392)

```java
// M11 cài
List<DieuKien> kiemTraDuocDung(long yeuCauId, long boPhanId, LoaiMuaSam loai);
    // FR-008c: yêu cầu Đã duyệt, cùng bộ phận, loại phù hợp (TAI_SAN | DICH_VU)
void ganNguon(long yeuCauId, LoaiNguonMuaSam loaiNguon, long nguonId, long soTien);
    // MANDATORY: TAI_SAN | BAO_TRI; lỗi khi yêu cầu không còn Đã duyệt hoặc nguồn đã gắn (DBR-36)
```

M03 không gọi M11 trực tiếp vì M11 → M02 → M03; `YeuCauMuaSamPort` khai ở `roombedallocation.api`, M11 cài. Bean thiếu → lệnh ghi tăng tài sản mua mới, bảo trì thuê ngoài có chi phí bị chặn (mặc định an toàn).

### 2.2. `roombedallocation.api.LichXeApi`, `LichXeLenhApi` (014 gọi)

```java
interface LichXeApi {
  boolean coLichDaDat(long chuyenId, Instant gioRoi);                         // FR-019
  KetQuaKiemTraDoi kiemTraDoi(long chuyenId, Instant roiMoi, Instant veMoi);  // Q-239
}
interface LichXeLenhApi {   // MANDATORY, trong lệnh của 014
  void theoChuyen(long chuyenId, LoaiThayDoiChuyen loai, Instant roiDuKien, Instant veDuKien, Optional<Instant> thucTe);
      // DOI | HUY | ROI_VIEN_DAU | GIA_HAN | HUY_ROI_VIEN_CUOI | KET_THUC_VE (FR-018, Q-231, Q-236, Q-240)
}
```

Thay cho `LichXeChuyenPort` mà plan 014 khai ở `care.api` (đã sửa hợp đồng 014): M03 cài SPI ở `care.api` sẽ tạo vòng M03 ↔ M04.

### 2.3. Giao diện thống kê cho 016

```java
// roombedallocation.api.TaiSanThongKeApi
Stream<TaiSanQuaHanView> quaHan();                                  // bảo trì, đăng kiểm, bảo hiểm (18.5)
Stream<LichXeView> lichXe(LocalDate tu, LocalDate den);
// billing.api.MuaSamThongKeApi
Stream<YeuCauMuaSamView> theoBoPhan(LocalDate tu, LocalDate den);   // trạng thái, số được duyệt, thực tế (016 FR-055a)
```

*(Sửa 2026-11-06, chủ dự án duyệt: theo yêu cầu chung của 016 module-interfaces mục 2 — nhận phạm vi và khoảng, có hàm đếm cho dashboard. Chữ ký đã cài, tên theo glossary 25.6:)*

```java
// roombedallocation.api.AssetStatisticsApi
Stream<OverdueAssetView> overdue(ScopeFilter scope, LocalDate on);   // phạm vi theo tầng của vị trí
Map<AssetFlag, Long> countOverdue(ScopeFilter scope, LocalDate on);
Stream<VehicleScheduleView> vehicleSchedules(LocalDate from, LocalDate to);   // toàn viện
// billing.api.ProcurementStatisticsApi (ScopeFilter không có bộ phận: lọc departmentIds, rỗng là toàn viện)
Stream<ProcurementRequestView> byDepartment(Set<Long> departmentIds, LocalDate from, LocalDate to);
List<ProcurementTotalView> totals(Set<Long> departmentIds, LocalDate from, LocalDate to);   // theo bộ phận, trạng thái
```

**Xác nhận 2026-11-06 (Phase 10):** `overdue(scope, on)`, `countOverdue(scope, on)` lấy dấu và hạn **hiện tại**, chỉ gồm dấu có `dueOn < on`; không tái dựng dấu từng có trong quá khứ. Phạm vi theo tầng hiện tại; tài sản không gắn tầng chỉ có trong toàn viện. `countOverdue` đếm tại DB, không tải danh sách tài sản. `vehicleSchedules` lấy mọi trạng thái, ngày đi dự kiến theo `BusinessTime.ZONE` trong `[from, to]`. Nếu cần thống kê dấu quá khứ thì phải chốt nguồn tái dựng riêng.

*(Đổi api 2026-11-11, 016 T008, A duyệt qua phiên chính: FR-020 "số tài sản tới mốc nhắc CFG-M03-09")* Thêm `Stream<OverdueAssetView> dueSoon(ScopeFilter scope, LocalDate on)`: tài sản chưa thanh lý có hạn bảo trì, đăng kiểm, bảo hiểm trong `[on, on + CFG-M03-09]` và chưa mang dấu quá hạn của hạn đó (cùng cửa sổ với `AssetReminders`, BR-M03-17); `flag` là dấu sẽ gắn khi qua hạn, `dueOn` là hạn; phạm vi như `overdue`. Bản giả `FakeAssetStatistics.dueSoon(row)`; test `T008_AssetDueSoonStatisticsIT`.

Khoảng của `ProcurementStatisticsApi` tính theo ngày lập yêu cầu (ngày nghiệp vụ, hai đầu tính vào), A (016) xác nhận 2026-11-07. Bản giả: `support/fake/roombedallocation/FakeAssetStatistics`, `support/fake/billing/FakeProcurementStatistics` (mỗi lớp có `Config`).

---

## 3. SPI, provider 019 cài

| SPI | Bản cài | Dùng bởi |
| --- | --- | --- |
| `LoaiYeuCauHandler` (000) | `M03.THANH_LY_TAI_SAN`: `quyenTao` Phụ trách bộ phận quản lý tài sản, `quyenDuyet` Quản lý viện, `choTuDuyet = false`; `kiemTraKhiDuyet` theo FR-015 với giường; `apDung` chuyển `DA_THANH_LY` | 000 FR-031 |
| `DinhChinhDuocProvider` (000) | `M03.TAI_SAN_LICH_SU` (vị trí, bảo trì, hư hỏng), `M03.LICH_XE` | 000 FR-026 |
| `PhanLoaiTruongProvider`, `LuuTruProvider` (000) | Nguyên giá, chi phí `TAI_CHINH` | 000 |
| `YeuCauThuocCungUngPort` (`medication.api`, 006) *(bổ sung 2026-10-11, Q-337)* | Trả dòng của yêu cầu `THUOC` đã ghi đã mua (Chờ đối chiếu, Đã đối chiếu, Lệch), id nhân viên của người lập, `bo_phan_id` của yêu cầu (sửa 2026-10-11, lượt 3: 006 báo Phụ trách bộ phận hiện tại qua 009); khác thì rỗng | 006 FR-054, BR-M11-17 |
| `GanPhamViProvider` (002) | `M11.MUA_SAM`: bộ phận (với dòng loại `THUOC` do Điều dưỡng lập: thêm người cao tuổi của dòng, Q-337); `M03.TAI_SAN`: bộ phận quản lý và tầng của vị trí; `M03.LICH_XE`: toàn viện | 002 FR-034, FR-019f |
| `QuyenTepProvider` (`common.tep`) | `M11.CHUNG_TU_MUA_SAM`: người lập, Phụ trách bộ phận, Kế toán, Quản lý viện | NFR-08 |

---

## 4. 019 cần từ module khác

| Giao diện | Module | Dùng cho |
| --- | --- | --- |
| `NhiemVuApi.boPhanCua`, `laPhuTrachBoPhan`, `phuTrachBoPhan` (`administration.taikhoan.api`, 008 cài) | 002/008 | Quyền Phụ trách bộ phận, người nhận thông báo, chặn khi bộ phận chưa có Phụ trách (Q-292) |
| `HoSoNhanVienApi` (`administration.taikhoan.api`); `TaiKhoanApi.theoNhanVien` | 002/008 | Người lái; báo người lái có tài khoản (Q-298) |
| `DiNguyenApi` | 001 | FR-001 |
| `DonThuocApi.donNguonVienChuaKetThuc`, `TiepNhanThuocCungUngApi.theoYeuCau` (`medication.api`) *(bổ sung 2026-10-11)* | 006 | FR-008d: gắn dòng loại `THUOC` với đơn nguồn viện; hiển thị "Đã nhận" |
| `NhatKyApi`, `ThamSoApi` (CFG-M03-02, 09, CFG-M11-08, 09; CFG-M11-07 bỏ theo Q-543), kho tệp | 000 | Chung |

Sự kiện 019 phát: thông báo (cài `CoYeuCauThongBao`) theo FR-021, gồm Khẩn cấp cho báo hỏng giường có người mức "mất an toàn"; `TaiSanDaDoiTrangThai`, `YeuCauMuaSamDaDoi` cho 016.

### Bản dịch API lịch xe cho 014 (05/11/2026, chủ dự án duyệt hướng API)

`LichXeApi` → `roombedallocation.api.VehicleScheduleApi`: `boolean hasBookedSchedule(long tripId, Instant plannedDepartureAt)`, `VehicleScheduleChangeCheck checkChange(long tripId, Instant newDepartureAt, Instant newReturnAt)`.

`LichXeLenhApi` → `VehicleScheduleCommandApi.followTrip(long tripId, TripVehicleChangeType type, Instant plannedDepartureAt, Instant plannedReturnAt, Optional<Instant> actualAt)` (MANDATORY, chỉ trên phương thức lệnh).

DTO tại `roombedallocation.api.dto`: `VehicleScheduleChangeCheck(boolean allowed, List<String> unmetConditions)`; `TripVehicleChangeType` = `CHANGED`, `CANCELLED`, `FIRST_DEPARTURE`, `EXTENDED`, `LAST_DEPARTURE_UNDONE`, `RETURN_FINISHED` (đúng sáu loại ở mục 2.2). Chưa có provider production của 019. Fake duy nhất `support/fake/roombedallocation/FakeVehicleSchedules` và `FakeVehicleSchedules.Config`; mặc định chưa có lịch. Lệnh không tự lập lịch xe (Q-306).

### Đảo chiều phụ thuộc M11 ↔ M07 (06/11/2026, chủ dự án duyệt)

M11 đọc `medication.api` (mục 4: `DonThuocApi`, `TiepNhanThuocCungUngApi`) và cài `medication.api.spi.YeuCauThuocCungUngPort` (mục 3) tạo vòng `billing → medication → care → billing` (M07 cài SPI của `care.api`, M04 phát sự kiện chi phí của `billing.api`); `ModuleBoundaryTest` từ chối. Research W-02 giả định không vòng, nay không còn đúng. Thay bằng:

```java
// billing.api.spi (M11 khai, M07 cài) — đã khai 06/11/2026; bản giả support/fake/billing/FakeProcurementPrescriptions
interface ProcurementPrescriptionPort {
  boolean isUnendedFacilityPrescription(long residentId, long prescriptionId);   // thay DonThuocApi.donNguonVienChuaKetThuc
}
// chưa khai, làm cùng T027 sau khi chốt id dòng (team-plan mục 8)
interface ProcurementIntakePort { Set<Long> passedLineIds(long procurementRequestId); }   // billing.api.spi, M07 cài; thay TiepNhanThuocCungUngApi
interface ProcurementMedicationLineApi {                                                // billing.api, M11 cài, 006 đọc
  Optional<ProcurementMedicationLineView> lineRecordedPurchased(long lineId);           // thay medication.api.spi.ProcurementMedicationPort
}
```

Thiếu bean `ProcurementPrescriptionPort` thì lệnh lập, sửa yêu cầu loại thuốc trả 503 `SOURCE_UNAVAILABLE`.

**Sửa 08/11/2026 (chủ dự án duyệt), đã cài 10/11/2026 (019 T027):**

1. Bỏ `ProcurementPrescriptionPort` và bản giả `FakeProcurementPrescriptions`: M11 đọc thẳng `medication.api.PrescriptionApi.unendedFacilityPrescriptions(residentId)` (đơn nguồn viện Hiệu lực, Tạm dừng, Chờ hiệu lực; dòng hợp lệ khi có `prescriptionId` của dòng). `ModuleBoundaryTest` không báo vòng sau khi đổi. Thiếu bean `PrescriptionApi` thì lập, sửa yêu cầu loại thuốc vẫn trả 503 `SOURCE_UNAVAILABLE`.
2. Đã khai, cài:

```java
// billing.api (M11 cài: billing.internal.procurement.service.ProcurementMedicationLines; 006 đọc thay ProcurementMedicationPort)
interface ProcurementMedicationLineApi {
  Optional<ProcurementMedicationLineView> lineRecordedPurchased(long lineId);
}
// billing.api.dto — cùng trường với medication.api.spi.ProcurementMedicationLineView 006 khai trước
record ProcurementMedicationLineView(long procurementLineId, long procurementRequestId, long residentId, long prescriptionId,
    String medicationName, String activeIngredient, String strength, String dosageForm, BigDecimal quantity, String unit,
    long creatorStaffId, long departmentId) {}
// billing.api.spi (M11 khai, M07 cài); bản giả chung support/fake/billing/FakeProcurementIntakes (+ Config)
interface ProcurementIntakePort { Set<Long> passedLineIds(long procurementRequestId); }
```

- `lineRecordedPurchased`: dòng của yêu cầu loại MEDICATION ở Chờ đối chiếu, Lệch, Đã đối chiếu; trạng thái khác (gồm Đã duyệt sau khi trả lại đối chiếu), loại khác, id không có thì rỗng. `departmentId` là bộ phận của yêu cầu (không đổi khi người lập chuyển bộ phận), `medicationName` là tên dòng.
- Id dòng (`ProcurementRequestLine.id` của api-019, 006 gửi ở `requestLineId`): `requestId × 1.000.000 + thứ tự dòng (từ 1)`, tính khi đọc, không lưu trong cột `lines` nên không cần migration; nội dung khóa ngoài Nháp nên id ổn định từ khi gửi duyệt (sửa dòng trong Nháp thì id đổi theo thứ tự mới). Một yêu cầu tối đa 999.999 dòng (quá thì 422).
- "Đã nhận" (`received` của `ProcurementRequest`, `GET /procurement-requests`; api-019 không có `GET /{id}`): loại MEDICATION là `true` khi mọi id dòng nằm trong `passedLineIds`, `false` khi còn dòng chưa có lần Đạt; loại khác `null`; thiếu bean `ProcurementIntakePort` thì `null` (chưa biết), danh sách không trả 503. Thay hướng `medication.api.ProcurementIntakeApi.byProcurementRequest` (019 không đọc nữa).

**Sửa 11/11/2026 (A thay D, 019 T024; không đổi chữ ký):** M11 đọc `medication.api.PrescriptionApi` (mục 1 ở trên) nên M07 không phụ thuộc được `billing` (vòng `billing → medication → billing`, `ModuleBoundaryTest`). Vì vậy M11 cài cả hai đầu: `billing.internal.procurement.service.MedicationProcurementPort` cài `medication.api.spi.ProcurementMedicationPort` (ủy `ProcurementMedicationLines`), `MedicationIntakes` cài `billing.api.spi.ProcurementIntakePort` bằng `medication.api.ProcurementIntakeApi.byProcurementRequest` (dòng có ít nhất một lần `passed`). `SuppliedMedicationIntakeService` giữ `ProcurementMedicationPort`; `ProcurementMedicationLineApi` giữ, hiện chỉ test đọc.


### Đính chính tài sản và lịch xe (07/11/2026, chủ dự án chốt)

`CorrectableRecordProvider` loại `M03.ASSET_HISTORY` (lần bảo trì, hư hỏng) và `M03.VEHICLE_SCHEDULE` (lịch Đã hoàn thành). Thêm sự kiện `roombedallocation.api.events.VehicleScheduleCorrected(long scheduleId, long tripId, Instant plannedDepartureAt, Instant plannedReturnAt)`, phát khi đính chính đổi giờ dự kiến của lịch gắn chuyến; 014 nghe để đồng bộ giờ chuyến. Quy tắc trường và người đính chính ở plan mục "Đính chính tài sản và lịch xe".