# Giao diện giữa module: Feature 000

**Ngày**: 2026-10-06 | **Plan**: [../plan.md](../plan.md)

Đây là hợp đồng trong backend, ở gói `com.eldercare.backend.administration.<goi>.api` và `com.eldercare.backend.common`. *(Sửa 2026-10-21, research R-02)* SPI module khác cài nằm ở `api.spi`: `RequestTypeHandler` (`approval`), `FieldClassificationProvider` (`auditlog`), `CorrectableRecordProvider` (`correction`), `RetentionProvider` (`retention`); DTO phản hồi yêu cầu phê duyệt dùng chung ở `approval.api.dto`. *(Sửa 2026-10-30, T110)* Gốc `api` chỉ chứa interface; record, enum, hằng (`ApprovalStatus`, `*Permissions`) và `ParameterValue` ở `api.dto`, sự kiện (`Request*`, `ApproverReminderDue`, `ManagerEscalationDue`, `CorrectionMade`, `ParameterChanged`) ở `api.events`; `RetentionDatabase` là interface, bản cài ở `retention.internal.persistence`. Tên kiểu không đổi. Module khác chỉ được dùng các giao diện này, không đọc bảng của 000 (constitution X). Ngoại lệ duy nhất: báo cáo được `JOIN` hai view `v_dinh_chinh_moi_nhat` và `v_ban_ghi_da_huy` (data-model mục 4).

Chữ ký viết dạng Java rút gọn, chỉ để mô tả hợp đồng; mã thật viết ở giai đoạn triển khai.

---

## 1. 000 cung cấp

### 1.1. `common`: dùng ở mọi module

| Thành phần | Hợp đồng | FR |
| --- | --- | --- |
| `@NhomDuLieu(DANH_MUC \| NGHIEP_VU \| GHI_NHAN)` | Bắt buộc trên mọi entity nghiệp vụ; ArchUnit kiểm tra | FR-001 |
| `@LenhNghiepVu(batBuocLyDo = true)` | Đánh dấu phương thức lệnh nhóm 2; ArchUnit kiểm tham số `LyDo` | FR-005, FR-007 |
| `ChiThemRepository<T, ID>` | Chỉ có `them(T)`, `timTheoId`, truy vấn đọc | FR-009 |
| `LyDo` (value object) | Không rỗng, không chỉ có khoảng trắng, tối đa 2000 ký tự; sai thì `422 THIEU_LY_DO` | FR-044, SC-008 |
| `Clock` (bean), `ThoiGianNghiepVu` | `homNay()`, `bayGio()`, `batDauNgay(LocalDate)`, `trongKhoang(LocalDate, tu, den)` (gồm cả hai đầu) | FR-008, FR-046, BR-M15-07 |
| `LoiNghiepVu` | `DieuKienChuaThoa(List<DieuKien>)` → 409; `KhongCoQuyen` → 403; `DaDuocXuLy` → 409; `SaiPhienBan(giaTriHienHanh)` → 412 | FR-006, FR-021, FR-040 |
| `PhongBiNgoaiTuyen` | `idempotencyKey`, `thoiDiemThietBi`; `KetQuaDongBo` gồm `CHAP_NHAN`, `CHAP_NHAN_KEM_NHAN`, `CHO_XEM_LAI`, `TU_CHOI` kèm lý do | FR-046, DBR-25, BR-M15-20 |
| `common.thongbao` (bổ sung theo plan 009, research B-02) | `YeuCauThongBao`, `CoYeuCauThongBao`, `NhomNhan`, `CachThay`, `MucThongBao`, `LoaiThongTin`, `TRUONG_SUC_KHOE`: khuôn yêu cầu thông báo duy nhất; mọi sự kiện gửi 009 (kể cả các sự kiện của 000 ở mục 1.5) cài `CoYeuCauThongBao` | 009 FR-001, FR-043a |
| `TepApi` (`common.tep`; bổ sung theo plan 001, research H-13) | `taiLen(...)` trả `tepId`; `gan(tepId, loaiChuSoHuu, idChuSoHuu)` trong transaction của lệnh (MANDATORY), tệp đã gắn không gắn lại; SPI `QuyenTepProvider` của module sở hữu quyết quyền tải xuống. *(Bổ sung 2026-10-22, 017 research E-11)* `taiLen` nhận PDF, JPEG, PNG và `.xlsx` cho tệp hệ thống tạo; `POST /tep` chỉ PDF, JPEG, PNG (`FileTypes`) | NFR-08 |
| `common.bieumau` *(bổ sung 2026-10-22, 007 research S-25, T104)* | `PdfBieuMau` (A4, đầu trang thông tin viện CFG-M11-11 do module gọi truyền vào, bảng, ô ký, số trang, `dongDau`), `ExcelBieuMau` (ghi bảng có định dạng tiền, ngày; đọc `.xlsx` theo mẫu, sai mẫu 422) | 007 FR-050h; 008 FR-001b; 017 FR-025, FR-031 → FR-037 |

### 1.2. `administration.nhatky.api.NhatKyApi`

```java
void ghi(BanGhiNhatKy banGhi);   // Propagation.MANDATORY: phải nằm trong transaction của lệnh (FR-047)

BanGhiNhatKy.builder()
    .hanhDong(String)                 // lấy từ danh mục hành động của module
    .doiTuong(String loai, Object id)
    .nguoiCaoTuoi(Long)               // nếu gắn hồ sơ (FR-050)
    .truoc(Map<String,Object>).sau(Map<String,Object>)
    .lyDo(LyDo)                       // bắt buộc theo FR-044; build() báo lỗi nếu thiếu
    .canCu(CanCu)                     // bắt buộc khi người thực hiện là Bộ lập lịch (FR-045)
    .chiTiet(Map<String,Object>)      // FR-043a
    .thoiDiemThietBi(Instant)         // ngoại tuyến
    .build();
```

- `ghiNgoaiTransaction(BanGhiNhatKy)` dùng `REQUIRES_NEW`. Chỉ hai nơi được gọi: ghi lỗi áp dụng (FR-037b) và ghi bản tóm tắt loại bỏ dữ liệu (FR-051).
- Lần xuất báo cáo (016) và lần đăng nhập (002) gọi `ghi(...)` với `truoc`/`sau` rỗng (FR-043a). Riêng xuất báo cáo, 016 chỉ giao file sau khi transaction ghi nhật ký đã commit (FR-047).
- *(Đổi api 2026-10-24, 016 US9)* `banGhiDaGhi(hanhDong, loaiDoiTuong, doiTuongId, nguoiThucHienId)` (`AuditLogApi.recorded`, trả `AuditLogRecord`): bản ghi của một hành động trên một loại đối tượng, mới nhất trước, tối đa 200 dòng; tham số rỗng là không lọc. Cho module ghi đọc lại hành động của mình (016: danh sách lần xuất, quyền tải tệp xuất). Không kiểm quyền, không che trường: module gọi tự kiểm.
- *(Đổi api 2026-10-25, chủ dự án duyệt E cài; chờ A review)* `AuditLogApi.recordedBetween(String entityType, Instant from, Instant to, long afterId, int limit)` trả `List<AuditLogRecord>` hiện có: khoảng `[from,to)`, id tăng dần và lớn hơn `afterId` (trang đầu 0), `limit` từ 1 đến 200. Trang kế tiếp dùng id cuối trang trước; dừng khi ít hơn limit dòng. Module gọi tự kiểm quyền và che trường. 008 dùng đọc đủ lịch sử căn cứ nhiệm vụ; giữ nguyên `recorded` và kiểu bản ghi cũ. Test `AuditLogPagingIT` kiểm hơn 200 dòng, thứ tự/mốc thời gian, actor và API cũ.

### 1.3. `administration.nhatky.api.PhanLoaiTruongProvider` (SPI, module sở hữu cài)

```java
String loaiDoiTuong();
Map<String, NhomThongTin> phanLoaiTruong();   // ví dụ diUng → SUC_KHOE; trường không khai báo → CONG_KHAI_NOI_BO
```

`NhatKyQueryService` dùng SPI này cùng `QuyenXemTruongApi` (002) để che trường và che `lyDo` (FR-049, BR-M15-11). Thiếu provider cho một loại đối tượng thì chỉ Quản lý viện xem được lịch sử của loại đó. Đây là mặc định an toàn.

### 1.4. `administration.thamso.api.ThamSoApi`

```java
GiaTriThamSo doc(MaThamSo ma);                         // giá trị hiện hành; gọi một lần mỗi lần kiểm tra quy tắc (FR-018)
GiaTriThamSo docTaiThoiDiem(MaThamSo ma, Instant t);   // FR-019
// GiaTriThamSo: asDuration(), asInt(), asPercent(), asMoney(), asLocalTime(), asTable(Class<T>)
```

- Sự kiện `ThamSoDaDoi(ma, giaTriTruoc, giaTriSau, thoiDiem)` phát sau commit. Module chỉ dùng sự kiện để cập nhật bộ đệm của mình, không dùng để tính lại kết quả cũ (FR-017).
- *(Bổ sung 2026-10-22, 017 research E-04)* SPI `KiemTraGiaTriThamSo` (`administration.thamso.api`, module sở hữu dữ liệu liên quan cài): `ma()` trả mã tham số, `kiemTra(giaTri)` ném 422 kèm lý do. Lệnh đổi giá trị gọi mọi bản cài có mã trùng sau phần kiểm chung, trước khi lưu; khôi phục về "Theo cơ sở" thì không gọi. 017 cài cho CFG-M11-10.
- `MaThamSo` là enum của toàn bộ mã ở Phụ lục 25. Module không được viết cứng giá trị mặc định trong mã (constitution XIII); test ArchUnit cấm hằng số thời lượng trong gói `service` của module.

### 1.5. `administration.pheduyet.api.YeuCauPheDuyetApi`

```java
YeuCauView lap(LapYeuCau lenh);                 // dùng khi lệnh của một actor ở module khác lập kèm yêu cầu; người lập là actor đó (FR-010a, Q-307)
Optional<YeuCauView> xem(long id);
Optional<KetQuaApDung> ketQuaCua(long yeuCauId); // FR-039
void chuyenMoRong(long yeuCauId, String maChuyen, CanCu canCu);
    // bổ sung theo plan 001: chuyển mở rộng do hệ thống thực hiện kèm lệnh của actor ở module khác
    // (ví dụ DUOC_THAY_THE của M02.THAY_DOI_LUU_TRU khi bác sĩ xác nhận đánh giá lại, 001 FR-036a);
    // Propagation.MANDATORY; chỉ chuyển đã khai báo trong chuyenMoRong() của handler; ghi nhật ký kèm căn cứ
void dongDoTrangThaiCuoi(long yeuCauId, CanCu canCu);
    // bổ sung theo plan 004 (research T-06): Propagation.MANDATORY, kèm lệnh làm người cao tuổi sang trạng thái cuối
    // (004 FR-065, FR-070); Nháp, Chờ duyệt → Hủy; Đã duyệt (chờ hiệu lực) → Áp dụng không thành; trạng thái cuối thì không làm gì;
    // người thực hiện là hệ thống, căn cứ là lệnh; phát YeuCauDaHuy / YeuCauApDungKhongThanh
void apDungKhongThanh(long yeuCauId, List<DieuKienChuaDat> dieuKien, CanCu canCu);
    // bổ sung 2026-11-07 theo 003 FR-013a (chủ dự án duyệt; Java: failApplication): Propagation.MANDATORY, kèm lệnh của
    // actor ở module khác (giường hỏng trước ngày chuyển giường theo lịch); chỉ Đã duyệt → Áp dụng không thành, trạng
    // thái khác 409 INVALID_STATE; điều kiện ghi vào lý do đóng; nhật ký REQUEST_APPLY_FAILED kèm căn cứ; phát YeuCauApDungKhongThanh
YeuCauView suaNhap(long id, String ifMatch, JsonNode noiDung, LocalDate ngayHieuLucMongMuon, LyDo lyDo);
    // bổ sung 2026-11-03 theo plan 004 T043 (PUT /residency-change-requests/{id}), chủ dự án duyệt; Java: editDraft.
    // Propagation.MANDATORY, trong transaction lệnh của module sở hữu; cùng kiểm và nhật ký DRAFT_EDITED như
    // edit-content của HTTP; người sửa theo choThaoTacNhap() của handler; thiếu lý do → ReasonRequiredException;
    // ngày hiệu lực null thì giữ ngày cũ
```

**SPI `LoaiYeuCauHandler`**: mỗi loại yêu cầu do module sở hữu cài một handler.

```java
String maLoai();                                     // "M02.THAY_DOI_LUU_TRU"
Class<?> kieuNoiDung();                              // để kiểm schema JSON
void kiemTraNoiDung(Object noiDung);                 // lỗi → 422
KhoaQuyen quyenTao();  KhoaQuyen quyenDuyet();       // tra Phụ lục 27 qua QuyenApi (002)
PhamVi phamVi(YeuCauView yc);                        // để kiểm phạm vi duyệt (FR-034)
List<DieuKien> kiemTraDieuKienApDung(YeuCauView yc); // rỗng = thỏa (FR-038)
ThamChieu apDung(YeuCauView yc, LocalDate ngayHieuLucThucTe); // trong transaction; ném lỗi = rollback (FR-037b)
default boolean choTuDuyet() { return true; }        // 013 FR-027a: false
default Optional<MaThamSo> thamSoNhacRieng() { return Optional.empty(); } // FR-031a "MAY ngắn hơn"
default BangChuyenMoRong chuyenMoRong() { return BangChuyenMoRong.KHONG; } // 004 (DUOC_THAY_THE, kích hoạt từ 001), 015
default List<DieuKien> kiemTraKhiDuyet(YeuCauView yc) { return List.of(); }
    // bổ sung theo plan 003 (research G-07, G-13): gọi khi lệnh Duyệt, trước khi đổi trạng thái; không rỗng → 409, yêu cầu giữ Chờ duyệt
default void khiDuyet(YeuCauView yc, LocalDate ngayHieuLucThucTe) {}
    // bổ sung theo plan 003: Propagation.MANDATORY, trong transaction của lệnh Duyệt; tác động kèm quyết định
    // (ví dụ 004 giữ giường bằng phân bổ tương lai cho chuyển giường theo lịch, 003 FR-029); không gọi khi Từ chối
default Optional<Set<VaiTro>> gioiHanVaiTroDuyet(YeuCauView yc) { return Optional.empty(); }
    // bổ sung theo plan 004 (Q-338, 004 FR-043): rỗng = không giới hạn thêm (hành vi cũ của mọi loại khác).
    // Có giá trị thì người duyệt, ngoài quyenDuyet() và phạm vi (FR-034), MUST có ít nhất một vai trò trong tập
    // (kiểm bằng TaiKhoanApi.coVaiTro). Tính lại ở mỗi lần xét, không lưu (FR-034a). 000 áp nhất quán ở bốn chỗ:
    // lệnh Duyệt và Từ chối (kể cả tự duyệt, FR-035), lenhDuocPhep, danh sách người duyệt cho nhắc và BR-M15-09,
    // danh sách người nhận khi gửi duyệt. Chỉ dùng cho loại có người duyệt theo vai trò; loại có người duyệt
    // theo nhiệm vụ (Phụ trách bộ phận, Người phụ trách ca) hoặc theo dòng 19.3 giữ Optional.empty()
default boolean choThaoTacNhap(NguoiDungHienTai nd, YeuCauView yc) { return yc.nguoiYeuCauId() == nd.taiKhoanId(); }
    // bổ sung 2026-11-03 theo plan 004 FR-039 (Java: mayActOnDraft), chủ dự án duyệt: ai được Sửa nội dung, Gửi duyệt
    // khi yêu cầu còn Nháp, áp ở edit-content, submit, suaNhap và lenhDuocPhep. Mặc định chỉ người yêu cầu; 004 cho
    // Hành chính hoàn thiện yêu cầu người đại diện gửi. Người yêu cầu giữ nguyên; Hủy vẫn chỉ người yêu cầu
```

**`NhacQuaHan`**: dùng lại cho các vòng đời riêng (010, 012, 013, 017, 019). Module tự gọi nó từ job của mình, với mốc lấy từ CFG của module (FR-031a; đối chiếu Q-130).

```java
KetQuaNhac kiemTra(Instant moc, Instant daNhacLuc, Instant daBaoLuc, MaThamSo nhac, MaThamSo baoQlv, boolean conNguoiDuyet);
```

Sự kiện phát sau commit:
- `YeuCauDaLap`; `YeuCauDaGuiDuyet(yc, danhSachNguoiDuyet)` (bổ sung theo plan 004: mang danh sách đã lọc);
- `YeuCauCanNhacNguoiDuyet(yc, danhSachNguoiDuyet)`;
- `YeuCauCanBaoQuanLyVien(yc, lyDo: QUA_CFG_M15_06 | KHONG_CON_NGUOI_DUYET)`;
- `YeuCauDaQuyetDinh(yc, ketQua)`;
- `YeuCauDaApDung(yc, ketQua)`;
- `YeuCauApDungKhongThanh(yc, dieuKien, thoiDiem, nguoiYeuCauNhanVienId)` *(sửa 2026-10-22: báo người duyệt đã quyết định và người yêu cầu theo FR-038; người yêu cầu là nhóm (d) `NHAN_VIEN(id, NGUOI_YEU_CAU)` của 009, tra qua `TaiKhoanApi.theoId`)*;
- `YeuCauDaHuy`.

**Danh sách người duyệt** *(bổ sung theo plan 004, Q-338)*: `danhSachNguoiDuyet` là danh sách tài khoản do 000 tính tại thời điểm phát sự kiện: `NguoiDuyetApi.danhSach(handler.quyenDuyet(), DoiTuong.tuPhamVi(handler.phamVi(yc)))`, rồi nếu `gioiHanVaiTroDuyet(yc)` có giá trị thì giữ tài khoản có ít nhất một vai trò trong tập (`TaiKhoanApi.coVaiTro`). Cùng danh sách này quyết định `conNguoiDuyet` của `NhacQuaHan` (BR-M15-09) và điều kiện "người duyệt không phải Quản lý viện" ở mốc CFG-M15-06 (FR-031a): mọi tài khoản trong danh sách đều là Quản lý viện thì không phát `YeuCauCanBaoQuanLyVien(QUA_CFG_M15_06)`. Yêu cầu thông báo của các sự kiện trên dùng nhóm `NguoiCoQuyenDuyet` mang sẵn danh sách này (009 contracts mục 1.1); 009 không tự tra lại `NguoiDuyetApi` cho yêu cầu của 000.

**Bổ sung 2026-11-20 (FR-041a; Q-419 → Q-422, theo 004)**, mọi hàm mới có mặc định giữ hành vi cũ:

- `RequestTypeHandler`: `checkOnSubmit(ApprovalRequestView, Optional<Reason>)` (mặc định gọi `checkOnSubmit(request)`), `readyToApply(request)` (mặc định `true`; `false` thì Bộ lập lịch bỏ qua, yêu cầu giữ Đã duyệt), `allowReturnToDraft()` (mặc định `false`), `onReturnToDraft(request, reason)`, `onSubmit(submitted)`, `mayCancel(user, request)` (mặc định người yêu cầu; hủy Đã duyệt vẫn là người duyệt). *(2026-11-21)* `submittedNoticeSummary(submitted)` (mặc định rỗng): mô tả yêu cầu (người cao tuổi, hồ sơ, nội dung) đưa vào nội dung đầy đủ của thông báo `REQUEST_SUBMITTED` tới người duyệt; nội dung rút gọn chỉ nêu mã yêu cầu; sự kiện `RequestSubmitted` thêm trường `summary`.
- `ApprovalRequestApi.postponeEffectiveDate(long id, LocalDate newDate, Reason reason)` (Propagation.MANDATORY): chỉ yêu cầu Đã duyệt (khác thì 409 `INVALID_STATE`), ngày mới không sau ngày đang có thì bỏ qua; nhật ký `REQUEST_EFFECTIVE_DATE_POSTPONED`.
- `ApprovalRequestApi.applyAfterCommit(long id)` (Propagation.MANDATORY; bổ sung 2026-12-14 theo 004 Q-530): sau khi transaction của lệnh gọi commit, áp dụng yêu cầu ở transaction riêng như khi duyệt yêu cầu đã đến ngày (FR-037, FR-037b); chưa Đã duyệt, chưa đến ngày hoặc `readyToApply` chưa đạt thì không làm gì (job áp dụng sau), lỗi thì giữ Đã duyệt.
- Sự kiện `RequestReturnedToDraft(request, reason, at)`; lệnh HTTP `POST /approval-requests/{id}/return-to-draft`, `submit` nhận thân tùy chọn `{reason}`.

### 1.6. `administration.dinhchinh.api.DinhChinhApi`

```java
KetQuaDinhChinh taoDinhChinh(String loaiBanGhi, long idGoc, KieuDinhChinh kieu, Object noiDungDung, LyDo lyDo);
    // trả DaLuu(dinhChinh) cho cách A/B; ChoDuyet(yeuCau) cho cách C (FR-026)
Map<Long, GiaTriHienHanh> hienHanh(String loaiBanGhi, Collection<Long> idGoc); // FR-030; gồm cờ daHuyGhiNhan
ChuoiDinhChinhView chuoi(String loaiBanGhi, long idGoc);                       // FR-028
```

**SPI `DinhChinhDuocProvider`**: mỗi loại bản ghi nhóm 3 có đính chính do module sở hữu cài một provider.

```java
String loaiBanGhi();                         // "M07.LIEU_THUOC"
boolean daXacNhan(long id);
long nguoiGhiGoc(long id);
Optional<Long> tangKhuVuc(long id);          // rỗng = không gắn tầng (FR-026 c); bắt buộc khai báo (CHK051)
boolean coQuyenGhiNhan(NguoiDung nd);        // FR-026 (a), (c)
void kiemTraNoiDung(Object noiDungDung);
default boolean choPhep(NguoiDung nd, CachTao cach, long id) { return true; } // module thu hẹp thêm
default void sauKhiDinhChinh(DinhChinhView dc) {}  // tác động dây chuyền do module (ví dụ 010 lập khoản điều chỉnh)
Object noiDungGoc(long id);                  // bổ sung khi cài 000 (2026-10-19): API GET /corrections trả originalContent
default Optional<Long> nguoiCaoTuoi(long id) { return Optional.empty(); } // bổ sung 2026-10-27: dòng nhật ký đính chính mang resident_id (FR-049)
default boolean hoTroKieu(KieuDinhChinh kieu) { return true; } // bổ sung 2026-11-03 (`supports`): kiểu không hỗ trợ trả 409 KHONG_HO_TRO_DINH_CHINH trước khi chọn cách, không lập yêu cầu cách C (005 T029)
```

Sự kiện: `DaDinhChinh(loaiBanGhi, idGoc, kieu, dinhChinhId)`.

Không có provider nghĩa là loại đó không có đính chính: chi phí đã chốt, giao dịch số dư (1.5, DBR-17). Gọi đính chính cho các loại này thì trả 409 `KHONG_HO_TRO_DINH_CHINH`.

### 1.7. `administration.luutru.api.LuuTruProvider` (SPI)

```java
String loaiDuLieu();
LoaiHan loaiHan();                                   // THEO_HO_SO (CFG-M15-03) | KHONG_GAN_HO_SO (CFG-M15-04) | DAI_HON(MaThamSo)
Stream<UngVien> ungVienHetHan(LocalDate moc, int lo); // bản ghi đã qua hạn
Set<ThamChieuDuLieu> thamChieuToi(long id);          // ai đang trỏ tới bản ghi này (FR-051a)
// bổ sung 2026-11-06 (000 T112, chủ dự án duyệt); cả hai có mặc định nên provider cũ vẫn chạy
Set<ThamChieuDuLieu> dangTroToi(ThamChieuDuLieu dich); // bản ghi của loại này trỏ tới bản ghi loại khác, ví dụ hồ sơ người cao tuổi; mặc định rỗng
Stream<UngVien> ungVienHetHan(LocalDate moc, UngVien sau, int lo); // trang sau mốc (thoiDiem, id); mặc định chỉ trang đầu
// bổ sung 2026-11-07 (005 T064, chủ dự án duyệt; Java sharedRowEntityType): loại đối tượng của bản ghi ở bảng dùng chung R-15,
// mặc định trùng loaiDuLieu(); loại tách riêng để tính hạn nhưng ghi bảng chung bằng loại khác thì trả loại đó
String loaiDoiTuongBangChung();
void xoa(Collection<Long> ids);                      // chỉ được gọi bởi job, qua DataSource eldercare_luu_tru
```

Job `LoaiBoDuLieuHetHan` của 000 dùng các provider này để dựng chuỗi và xóa (research R-11). *(Bổ sung 2026-11-06, 000 T112)* Bản ghi trỏ tới một bản ghi gồm `thamChieuToi` của loại bị trỏ và `dangTroToi` của mọi provider: module có bản ghi gắn hồ sơ người cao tuổi (`M01.RESIDENT`) của module khác MUST cài `dangTroToi`, vì provider của hồ sơ không biết module khác. Job lấy ứng viên theo trang (`ungVienHetHan` có `sau`, xếp theo `(thoiDiem, id)`) tới khi hết, tối đa 100 trang mỗi loại mỗi đợt; provider chưa cài phân trang chỉ có trang đầu như trước. Tệp đính kèm (`common.file`) của bản ghi trong chuỗi được xóa cùng chuỗi (nội dung S3 rồi dòng `file`), sau bản ghi.

### 1.8. Bảng dùng chung sau gộp: `administration.shared.api`, `common` *(chủ dự án duyệt 2026-10-30; T108)*

Căn cứ: research R-15, data-model mục 8, glossary 6.6. Interface ở `administration.shared.api`, record và enum trong chữ ký ở `administration.shared.api.dto`. Tên theo glossary; lỗi theo `common.error` (409 `ConditionNotMetException`, 412 `VersionMismatchException`, 404 `NotFoundException`, 422 `InvalidValueException`). API không tự ghi nhật ký: module gọi ghi `AuditLogApi` trong cùng transaction bằng giá trị trước/sau API trả về, như hiện nay. Mọi lệnh ghi chạy trong transaction của lệnh gọi (`MANDATORY`).

**Loại dòng và quyền sở hữu.** Mỗi loại là một hằng `SharedKind<T>` khai ở gói của module sở hữu, mã `<module>.<KIND>` (`M03.FLOOR`); cột `module` của dòng lấy từ tiền tố. Nội dung `JSON` là record `T` của module: Jackson đọc ghi, Bean Validation kiểm khi ghi (thay JSON Schema, điểm cần duyệt 1). `SharedKindArchTest` kiểm: hằng `SharedKind` chỉ khai trong module có mã trùng tiền tố, mã không trùng nhau; API chỉ trả dòng loại của module khác khi loại đặt `sharedRead`.

```java
public record SharedKind<T>(String code, Class<T> content, boolean sharedRead, boolean deletable) {
    static <T> SharedKind<T> of(String code, Class<T> content);   // sharedRead = false, deletable = true
    SharedKind<T> readableByOtherModules();
    SharedKind<T> notDeletable();                                   // FR-002: loại có tham chiếu không qua khóa ngoại
    String module();                                                // "M03"
}
record Change<V>(V before, V after) {}
record EntityRef(String entityType, long entityId) {}             // entityType "M01.RESIDENT"
```

`CatalogApi` (`catalog_item`, nhóm 1; FR-002, FR-003, BR-M15-06):

```java
<T> CatalogItem<T> create(SharedKind<T> kind, NewCatalogItem<T> item);          // 409 khi trùng active_name hoặc code_key
<T> CatalogItem<T> require(SharedKind<T> kind, long id);                         // 404 khi không có hoặc khác loại
<T> CatalogItem<T> requireActive(SharedKind<T> kind, long id);                   // thêm 409 khi Ngừng hiệu lực (chọn cho nghiệp vụ mới)
<T> Optional<CatalogItem<T>> findByCode(SharedKind<T> kind, Long parentId, String code);
<T> List<CatalogItem<T>> list(SharedKind<T> kind, Long parentId, boolean activeOnly); // theo sort_order, name
<T> Change<CatalogItem<T>> update(SharedKind<T> kind, long id, int version, String name, int sortOrder, T attributes);
<T> Change<CatalogItem<T>> deactivate(SharedKind<T> kind, long id, int version);
<T> Change<CatalogItem<T>> reactivate(SharedKind<T> kind, long id, int version); // 409 nêu mục trùng tên đang Hiệu lực
<T> Change<CatalogItem<T>> confirm(SharedKind<T> kind, long id, int version, long confirmedBy); // xác nhận chuyên môn (món ăn)
<T> CatalogItem<T> delete(SharedKind<T> kind, long id);                           // 409 CATALOG_ITEM_IN_USE khi !deletable hoặc còn khóa ngoại
record NewCatalogItem<T>(String code, String name, Long parentId, int sortOrder, T attributes) {}
record CatalogItem<T>(long id, String code, String name, Long parentId, int sortOrder, CatalogStatus status, T attributes, Long confirmedBy, Instant confirmedAt, int version) {}
```

`StatusHistoryApi` (`status_history`, nhóm 3, chỉ thêm; `ends_at` đặt một lần):

```java
public record HistoryTrack<D>(String entityType, String attribute, Class<D> details, boolean reasonRequired) {} // module theo tiền tố entityType; hàm tạo 3 tham số = reasonRequired false
// reasonRequired (FR-046 của 001, 2026-11-04): add ném ReasonRequiredException (422) khi reasonRequired && !bySystem && reason == null && valueBefore != null; dòng đầu (không có "từ") tự được miễn
<D> long add(HistoryTrack<D> track, long entityId, HistoryEntry<D> entry);   // PERIOD: 409 khi đang có khoảng mở (open_key); unique_key trùng: 409
<D> Optional<HistoryRow<D>> closeOpen(HistoryTrack<D> track, long entityId, Instant endsAt);
<D> Optional<HistoryRow<D>> open(HistoryTrack<D> track, long entityId);
<D> Optional<HistoryRow<D>> at(HistoryTrack<D> track, long entityId, Instant at);
<D> List<HistoryRow<D>> list(HistoryTrack<D> track, long entityId);             // theo starts_at
<D> Map<Long, List<HistoryRow<D>>> listMany(HistoryTrack<D> track, Collection<Long> entityIds); // như list cho nhiều đối tượng, một lần đọc; không có dòng thì không có khóa (2026-12-02, A duyệt)
record HistoryEntry<D>(HistoryKind kind, String valueBefore, String value, Long valueId, Instant startsAt, String command, Long actorId, boolean bySystem, Reason reason, String basisType, Long basisId, D details, Long floorAreaId, String uniqueKey) {}
record HistoryRow<D>(long id, HistoryKind kind, String valueBefore, String value, Long valueId, Instant startsAt, Instant endsAt, String command, Long actorId, boolean bySystem, String reason, String basisType, Long basisId, D details, Long floorAreaId) {}
enum HistoryKind { POINT, PERIOD }
```

`RecordEventApi` (`record_event`, nhóm 3; loại có bản nháp sửa được tới khi xác nhận, mục 1.4):

```java
<T> RecordEvent<T> add(SharedKind<T> kind, EntityRef parent, NewRecordEvent<T> event); // unique_key trùng: 409 ALREADY_PROCESSED
<T> RecordEvent<T> updateDraft(SharedKind<T> kind, long id, T content);                 // 409 khi đã xác nhận
<T> RecordEvent<T> confirm(SharedKind<T> kind, long id, Instant confirmedAt);
<T> RecordEvent<T> require(SharedKind<T> kind, long id);
<T> Optional<RecordEvent<T>> findByUniqueKey(SharedKind<T> kind, String uniqueKey);
<T> List<RecordEvent<T>> list(SharedKind<T> kind, EntityRef parent);                     // theo occurred_at, id
<T> Map<Long, List<RecordEvent<T>>> listMany(SharedKind<T> kind, String entityType, Collection<Long> entityIds); // như list cho nhiều đối tượng cùng loại, một lần đọc; không có dòng thì không có khóa (2026-12-03, A duyệt)
record NewRecordEvent<T>(T content, Long replyToId, Long actorId, boolean bySystem, Instant occurredAt, Instant deviceAt, Instant confirmedAt, Long floorAreaId, String uniqueKey) {} // confirmedAt null là nháp
record RecordEvent<T>(long id, EntityRef parent, T content, Long replyToId, Long actorId, boolean bySystem, Instant occurredAt, Instant deviceAt, Instant confirmedAt, Long floorAreaId) {}
```

`SimpleRecordApi` (`simple_record`, nhóm 2, khóa theo dòng; máy trạng thái ở domain của module):

```java
<T> SimpleRecord<T> create(SharedKind<T> kind, NewSimpleRecord<T> record);
<T> SimpleRecord<T> require(SharedKind<T> kind, long id);
<T> SimpleRecord<T> lockForUpdate(SharedKind<T> kind, long id);                  // SELECT … FOR UPDATE
<T> Change<SimpleRecord<T>> change(SharedKind<T> kind, long id, int version, RecordChange<T> change); // 409 RECORD_LOCKED khi đã khóa
<T> Optional<SimpleRecord<T>> findByUniqueKey(SharedKind<T> kind, String uniqueKey);
<T> Map<String, SimpleRecord<T>> findByUniqueKeys(SharedKind<T> kind, Collection<String> uniqueKeys); // như findByUniqueKey cho nhiều khóa, một lần đọc; khóa không có dòng thì không có trong kết quả (2026-12-03, A duyệt)
<T> List<SimpleRecord<T>> listByResident(SharedKind<T> kind, long residentId, Set<String> statuses);
<T> List<SimpleRecord<T>> listByParent(SharedKind<T> kind, EntityRef parent);
<T> List<SimpleRecord<T>> listByStatus(SharedKind<T> kind, Set<String> statuses); // theo id; statuses không rỗng (đổi api 2026-10-30, 002 T098; chỉ mục (kind, status) ở V000_14)
record NewSimpleRecord<T>(Long residentId, EntityRef parent, String status, T content, LocalDate effectiveFrom, LocalDate effectiveTo, String uniqueKey, long createdBy, boolean lock) {}
record RecordChange<T>(String status, T content, LocalDate effectiveTo, String uniqueKey, boolean lock) {} // uniqueKey null để nhả ràng buộc khi hết hiệu lực
record SimpleRecord<T>(long id, Long residentId, EntityRef parent, String status, T content, LocalDate effectiveFrom, LocalDate effectiveTo, String uniqueKey, Instant lockedAt, Instant createdAt, long createdBy, int version) {}
```

`ResidentModuleStateApi` (`resident_module_state`, khóa `(resident_id, module)`):

```java
<T> Optional<T> get(SharedKind<T> kind, long residentId);
<T> Optional<T> lockForUpdate(SharedKind<T> kind, long residentId);              // SELECT … FOR UPDATE
<T> void save(SharedKind<T> kind, long residentId, T data);                       // thêm hoặc thay, sau lockForUpdate
// Bổ sung 2026-11-10 (014 M04.HOAT_DONG_NCT, quyết định 09/11 (6)): dòng riêng khóa (resident_id, kind.code()), không đụng dòng chung của module; cột module nới VARCHAR(40) (V000_18)
<T> Optional<T> getOwnRow(SharedKind<T> kind, long residentId);
<T> Optional<T> lockOwnRowForUpdate(SharedKind<T> kind, long residentId);
<T> void saveOwnRow(SharedKind<T> kind, long residentId, T data);
```

`common.data.ReminderMarkers`, `common.data.TechnicalLocks` (`reminder_marker`, `technical_lock`):

```java
boolean mark(String kind, String entityType, long entityId, String marker, Object details); // true khi vừa ghi, đã có thì false (INSERT IGNORE)
boolean isMarked(String kind, String entityType, long entityId, String marker);
void lock(String lockKey);                                                       // INSERT IGNORE rồi SELECT … FOR UPDATE, giữ tới hết transaction
```

Lưu giữ và đọc bản ghi đã chuyển (phần 2 của T108, cài 2026-10-30):

- `SharedRowRetention` (`administration.shared.api`; `administration.retention` gọi, và lớp cài `RetentionProvider` gọi cho dòng gắn bản ghi con của chuỗi, sửa 2026-10-30, 009 T043): `deleteFor(Collection<EntityRef>)` xóa dòng `status_history`, `record_event`, `simple_record`, `reminder_marker` có đối tượng là bản ghi (đối tượng `SharedRowRetention.RESIDENT` = `M01.RESIDENT` thì thêm `deleteForResidents`); `deleteForResidents(Collection<Long>)` xóa `simple_record`, `resident_module_state` theo `resident_id`; qua `RetentionDatabase`, trong transaction của chuỗi (R-11). Job loại bỏ gọi với mọi bản ghi của chuỗi: `entity_type` của dòng bảng chung trùng `RetentionProvider.dataType()` của bản ghi cha. *(Bổ sung 2026-11-03, 005 T028)* `rowsFor(EntityRef)` trả các dòng `record_event`, `simple_record` mà `deleteFor` sẽ xóa cùng bản ghi, dạng (loại dòng, id dòng); job xét phần đi kèm (đính chính, nhật ký) của các dòng này theo hạn của bản ghi sở hữu trước khi xóa, còn hạn thì giữ cả chuỗi (FR-051a).
- SPI `LegacyRecordTypeSource` (`administration.shared.api.spi`, module cài khi gộp bảng): `Map<String, String> legacyRecordTypes()` (loại bản ghi cũ → loại mới, R-15 mục 5); `administration.correction`, `administration.auditlog`, `administration.retention` đọc qua `RecordTypeAliases` (`administration.shared.api`: `withLegacy(type)` là loại cùng các loại cũ, `current(type)` là loại mới) khi đọc chuỗi đính chính, giá trị hiện hành, nhật ký và khi loại bỏ; bản đính chính mới của loại mới nối tiếp số thứ tự, Hủy ghi nhận của chuỗi loại cũ. Một loại cũ chỉ ánh xạ tới một loại mới (khởi động báo lỗi nếu trùng).

`Basis.schedulerRunId` (`administration.auditlog.api.dto`) đổi `Long` → `String` (UUID của lần chạy, `SchedulerRuns.start` trả về; research R-15 mục 4; "Đổi api" 2026-10-30, chủ dự án duyệt). `common.data.DataGroup.Group.MULTIPLE` cho entity của bảng chứa nhiều nhóm, bắt buộc trường `lockedAt` (R-05).

Bản giả cho module khác: `support/fake/shared/` (`FakeCatalogApi`, `FakeStatusHistoryApi`, `FakeRecordEventApi`, `FakeSimpleRecordApi`, `FakeResidentModuleStateApi`, giữ dữ liệu trong bộ nhớ); hợp đồng từng interface là test `*ApiContract` chạy trên cả bản thật (`*ApiIT`) và bản giả (`Fake*ApiTest`).

---

### 1.9. `common.work.WorkItemSource` (SPI, module sở hữu luồng cài) *(bổ sung 2026-11-29, chủ dự án duyệt; FR-073 → FR-076)*

Mỗi module có luồng nhiều vai trò cài một bean; `administration.account.web.WorkItemController` (`GET /me/work-items`, chỉ tài khoản nhân viên, cạnh các API `/me` của 002) gọi mọi bean, gộp, sắp theo `since`, bỏ qua bean lỗi (ghi log). `common` không phụ thuộc `administration` nên hàm không nhận người dùng: bean tự lấy `CurrentUser`, tự kiểm quyền và phạm vi bằng `PermissionApi` và luật vai trò của chính lệnh (ví dụ lệnh hợp đồng, Hoàn tất tiếp nhận chỉ Hành chính), đọc dữ liệu bằng hàm không gắn `@RequiresPermission` của chính module (người xem có thể không có quyền xem đối tượng, ví dụ Bác sĩ với lượt đăng ký). Chỉ đọc, không ghi.

```java
public interface WorkItemSource {
    List<WorkItem> items();   // việc của người dùng hiện tại
}
public record WorkItem(WorkFlow flow, WorkSubject subject, Long residentId, String title, List<WorkStep> steps, Instant since) {}
public record WorkSubject(WorkSubjectType type, long id) {}
public enum WorkFlow { ADMISSION, APPROVAL, SHIFT_SWAP, HANDOVER, PROCUREMENT, RESIDENCY_ENDING, FAMILY_RIGHT_REQUEST, FAMILY_STAY, FEEDBACK, INVENTORY_CHECK }
public enum WorkSubjectType { ADMISSION_APPLICATION, RESIDENT, APPROVAL_REQUEST, SHIFT_SWAP, HANDOVER, PROCUREMENT_REQUEST, RESIDENCY_ENDING, FAMILY_RIGHT_REQUEST, FAMILY_STAY, FEEDBACK, INVENTORY_CHECK }
public enum WorkStep { CONTACTS, ASSESSMENT, BED, CONTRACT, DEPOSIT, COMPLETE_ADMISSION, APPROVE,
                       ACCEPT_SWAP, CONFIRM_HANDOVER, APPROVE_PURCHASE, RECORD_PURCHASE, RECONCILE_PURCHASE, RESOLVE_DISCREPANCY, ENDING_COSTS, ENDING_BELONGINGS, ENDING_MEDICATION, ENDING_HANDOVER, ENDING_SETTLEMENT, COMPLETE_ENDING, CONFIRM_FAMILY_REQUEST, CONFIRM_STAY, HANDLE_FEEDBACK, COUNT_INVENTORY }
```

Bean: `admission` `AdmissionWorkItems` (BF-01, FR-075); `administration.approval` `ApprovalWorkItems` (yêu cầu Chờ duyệt, FR-075a); FR-075b: `staffing` `SwapWorkItems`, `HandoverWorkItems`; `billing` `ProcurementWorkItems`; `admission` `EndingWorkItems`; `family` `RightRequestWorkItems`, `StayWorkItems`, `FeedbackWorkItems`; `belongings` `InventoryWorkItems`. Luồng mới thêm hằng vào ba enum (đổi hợp đồng api-000 cùng lúc).

## 2. 000 cần từ module khác

Đây là giao diện 000 gọi tới. 000 khai báo trước; plan của module cung cấp phải giữ đúng chữ ký hoặc ghi rõ thay đổi.

| Giao diện | Module cung cấp (feature) | Dùng cho | Khi chưa có |
| --- | --- | --- | --- |
| `NguoiDungHienTai` (id, vai trò AC-xx, `laBoLapLich`) | M15 tài khoản (002) | Mọi lệnh và nhật ký (FR-045) | Bản giả trong test |
| `QuyenApi.coQuyen(nd, KhoaQuyen, PhamVi)`: ba lớp BR-M15-01. Plan 002 mở rộng tham số thứ ba thành `DoiTuong`, có `DoiTuong.tuPhamVi(phamVi)` | 002 | FR-013, FR-034, FR-034a | Bản giả: bảng vai trò → quyền tối thiểu |
| `PhamViApi.trongPhamVi(nd, doiTuong)`; `nguoiPhuTrachCa(tang, thoiDiem)`; `truongTangDuocGiao(tang)` | 002, 008 | FR-026 (b), CHK033, FR-049 | Bản giả |
| `QuyenXemTruongApi.duocXem(nd, NhomThongTin)`. Plan 002 thêm tham số `DoiTuong` (FR-034 của 002); bản không đối tượng dùng cho nhật ký toàn viện | 002 (19.3) | FR-049, BR-M15-11 | Bản giả: Quản lý viện xem hết |
| `NguoiDuyetApi.coNguoiCoQuyen(KhoaQuyen, PhamVi)`; `danhSach(...)` | 002 | FR-031a, BR-M15-09 | Bản giả |
| `TaiKhoanApi.coVaiTro(taiKhoanId, VaiTro...)` *(bổ sung theo plan 004, Q-338)* | 002 | Lọc người duyệt theo `gioiHanVaiTroDuyet` (FR-034, FR-031a, BR-M15-09) | Bản giả: theo vai trò của tài khoản giả |
| Lắng nghe sự kiện mục 1.5 và gửi thông báo | M13 thông báo (009) | FR-031a, FR-038 | Sự kiện vẫn được lưu ở `event_publication`; không có người nghe thì không gửi |
