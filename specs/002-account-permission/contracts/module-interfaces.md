# Giao diện giữa module: Feature 002

**Bổ sung được người dùng duyệt 2026-10-25, 008 Phase 8 (chờ A review)**: SPI chỉ đọc `administration.account.api.spi.StaffAbsenceApi.canViewReason(CurrentUser user, long absenceId)` do M09 cài. `absenceId` là id dòng thành viên ca đã ghi vắng, cũng là định danh `M09.STAFF_ABSENCE`. M09 xét người ghi, Trưởng tầng được giao trong phạm vi và Quản lý viện; không trả nội dung lý do qua SPI. `FieldVisibilityService` dùng SPI cho `InfoGroup.STAFF_REASON`, thiếu nguồn/định danh không hợp lệ thì che. Dùng chung `support/fake/administration/FakeStaffAbsences` (chỉ nạp Config khi test chủ động import); không có fake production. Không đổi endpoint HTTP 002 hay nhóm dữ liệu nhân viên khác.

**Bổ sung được người dùng duyệt 2026-10-23, khi triển khai 008 Phase 2**: `InfoGroup` thêm `STAFF_CONTACT`, `STAFF_RESTRICTED`, `STAFF_REASON` cho FR-052/FR-053 của 008; không dùng CONTACT chung cho nhân viên. `ProfessionalActivityApi` thêm hai hàm đọc `boolean usesCredentialType(String code)` và `boolean usesPracticeScope(long id)`; xét cả mục đã ngừng hiệu lực để job lưu giữ của 008 không xoá danh mục còn tham chiếu (000 R-11). Không đổi endpoint HTTP 002; ghi chú và test ở plan 008, team-plan mục 8 để A review.

**Ngày**: 2026-10-07 | **Plan**: [../plan.md](../plan.md)

Hợp đồng trong backend, ở gói `com.eldercare.backend.administration.taikhoan.api` (mã: `administration.account.api`; *sửa 2026-10-21*: record, enum ở `api.dto`, SPI module khác cài ở mục 1.7 → 1.9 và mục 2 ở `api.spi`, sự kiện ở `api.events`; 000 research R-02). Module khác chỉ dùng các giao diện này, không đọc bảng của 002 (constitution X). Chữ ký viết dạng Java rút gọn để mô tả hợp đồng; mã thật viết ở giai đoạn triển khai.

Mục 1 giữ đúng chữ ký mà feature 000 đã khai báo trước ([../../000-shared-foundation/contracts/module-interfaces.md](../../000-shared-foundation/contracts/module-interfaces.md) mục 2) và bổ sung phần còn thiếu. Chỗ khác với 000 được ghi rõ.

---

## 1. 002 cung cấp

### 1.1. Người dùng hiện tại

```java
interface NguoiDungHienTai {
  long taiKhoanId();
  LoaiTaiKhoan loai();                 // NHAN_VIEN | NGUOI_THAN
  Optional<Long> nhanVienId();  Optional<Long> nguoiThanId();
  Set<VaiTro> vaiTro();                // AC-xx đang gán
  boolean laBoLapLich();               // AC-11, FR-044
  String maThietBi();  KenhTruyCap kenh();
}
```

Bộ lập lịch có `NguoiDungHienTai` riêng, `laBoLapLich() = true`, được đặt khi job chạy (000 FR-045). *(Bổ sung 2026-12-08)* Listener `@ApplicationModuleListener` chạy nền sau commit, không có phiên, cũng chạy với Bộ lập lịch; nhật ký ghi trong listener phải có căn cứ.

*(Bổ sung 2026-11-29, Q-462)* Tài khoản liên kết cả hồ sơ nhân viên và hồ sơ người thân: `loai()`, `vaiTro()`, `nhanVienId()`, `nguoiThanId()` theo **cổng đang chọn** của phiên (`phien_dang_nhap.cong`). Cổng người thân: `loai() = NGUOI_THAN`, chỉ AC-10, `nhanVienId()` rỗng; cổng nhân viên: `loai() = NHAN_VIEN`, mọi vai trò trừ AC-10, `nguoiThanId()` rỗng. Quyền của `QuyenApi` cũng chỉ tính vai trò của cổng. Module khác không phải đổi cách đọc người dùng hiện tại.

### 1.2. `QuyenApi`: ba lớp BR-M15-01

```java
KetQuaQuyen coQuyen(NguoiDungHienTai nd, KhoaQuyen khoa, DoiTuong doiTuong);          // FR-041
KetQuaQuyen coQuyenTaiThoiDiem(NguoiDungHienTai nd, KhoaQuyen khoa, DoiTuong doiTuong, Instant t); // FR-041a
Set<KhoaQuyen> tapQuyen(NguoiDungHienTai nd);                                          // FR-042, GET /toi/quyen
Set<String> lenhDuocPhep(NguoiDungHienTai nd, DoiTuong doiTuong, Map<String,KhoaQuyen> lenh); // FR-042

record KhoaQuyen(ChucNang chucNang, LoaiThaoTac thaoTac) {}
record KetQuaQuyen(boolean duocPhep, Optional<Lop> lopKhongThoa,     // VAI_TRO | PHAM_VI | PHAP_LY | DU_LIEU_NGUON
                   Optional<GiayPhepView> giayPhep, CanCu canCu) {}   // canCu: VAI_TRO | NHIEM_VU(loai) | NGOAI_PHAM_VI | BO_LAP_LICH
```

- 000 khai báo `coQuyen(nd, KhoaQuyen, PhamVi)`. 002 đổi tham số thứ ba thành `DoiTuong` (loại, id, người cao tuổi, tầng/khu nếu có) để kiểm được phạm vi, giới hạn trường và ngoại lệ sự cố trên cùng một đối tượng. `PhamVi` của 000 vẫn dùng được: `DoiTuong.tuPhamVi(phamVi)`. Plan 000 không cần sửa vì 000 chỉ dùng qua bản giả.
- Chú thích dùng ở service: `@CanQuyen(chucNang = …, thaoTac = …)`; interceptor gọi `coQuyen` trước lệnh, ném `KhongCoQuyen` (403) hoặc `KhongTimThay` (404) theo FR-043.
- *(Bổ sung 2026-10-24, "Đổi api" cho 016 FR-010a, chủ dự án duyệt)* `ThuHepNhomChiTieu thuHepNhomChiTieu(NguoiDungHienTai nd)` (mã `PermissionApi.metricGroupRestrictions`, `MetricGroupRestrictions`): các dòng thu hẹp đang hiệu lực của `DASHBOARD_BAO_CAO` có `nhom_chi_tieu` hoặc `kenh` (loại `BO_THAO_TAC`, `HA_PHAM_VI`; kênh `DASHBOARD`, `BAO_CAO` mã `ReportChannel`), tách theo từng vai trò và theo tài khoản để 016 áp đúng thứ tự A-05. Thu hẹp mức khóa đã trừ trong `tapQuyen`. Mặc định của interface là không có thu hẹp.

- *(Bổ sung 2026-11-01, "Đổi api" cho 016 FR-016, chủ dự án duyệt)* `ghiLoiDuLieuQuyen(NguoiDungHienTai nd, DuLieuQuyenKhongHopLe loi)` (mã `PermissionApi.recordDataError`): người gọi bắt lỗi khi đọc phạm vi thì ghi và báo Quản lý viện như lần kiểm quyền (FR-041b); mặc định không ghi để bản giả cũ không phải sửa.

### 1.3. `PhamViApi`

```java
boolean trongPhamVi(NguoiDungHienTai nd, DoiTuong doiTuong);                    // khai báo ở 000
PhamViLoc boLoc(NguoiDungHienTai nd, KhoaQuyen khoa);                            // FR-035: TOAN_VIEN hoặc tập id
PhamViLoc boLocLichSu(NguoiDungHienTai nd, KhoaQuyen khoa, Instant tu, Instant den); // FR-035a; chỉ để đọc
PhamViLoc boLocPhanCong(NguoiDungHienTai nd, Set<LoaiPhanCong> loai);            // bổ sung 2026-11-01, "Đổi api" cho 016 FR-015; chỉ để đọc
Optional<Long> nguoiPhuTrachCa(long tangKhuVucId, Instant thoiDiem);             // khai báo ở 000; lấy từ 008
Optional<Long> truongTangDuocGiao(long tangKhuVucId);                            // khai báo ở 000; lấy từ 008
NguoiNhanXemLai nguoiQuyetDinhXemLai(Optional<Long> tangKhuVucId);               // FR-041c, CHK056

record PhamViLoc(boolean toanVien, Set<Long> tangKhuVucIds, Set<Long> phongIds, Set<Long> nguoiCaoTuoiIds) {}
```

ArchUnit cấm gọi `boLocLichSu` từ phương thức `@LenhNghiepVu` (FR-035a chỉ cho xem).

### 1.4. `QuyenXemTruongApi`

```java
MucXem duocXem(NguoiDungHienTai nd, NhomThongTin nhom, DoiTuong doiTuong);   // DAY_DU | CHI_CO_HAY_KHONG | KHONG
```

- 000 khai báo `duocXem(nd, NhomThongTin)`; 002 thêm `DoiTuong` vì giới hạn trường xét theo cặp (nhóm, phạm vi) của từng vai trò (FR-034). Bản rút gọn của 000 tương đương `duocXem(nd, nhom, DoiTuong.KHONG_CU_THE)` và chỉ dùng cho nhật ký toàn viện của Quản lý viện.
- *(Bổ sung 2026-10-24, "Đổi api" cho 016 Q-196, chủ dự án duyệt)* `MucXem duocXemTheoVaiTro(NguoiDungHienTai nd, NhomThongTin nhom)` (mã `FieldVisibilityApi.canViewByRole`): mức cao nhất của các vai trò, không xét phạm vi hiện hành; vai trò Người thân không góp mức cho nhóm cần bản đồng ý. Dùng cho dòng chi tiết báo cáo của người cao tuổi đã ngoài phạm vi. Mặc định của interface là `duocXem(nd, nhom, KHONG_CU_THE)`.
- *(Bổ sung 2026-10-24, "Đổi api" cho 001 FR-023m, chủ dự án chọn)* DTO có trường module tự kiểm quyền, không gắn được nhóm (ví dụ cờ `coNguyenVongDieuTri`: Hành chính thấy, Kế toán không) cài `DtoTuAnTruong` (mã `SelfHiddenFields.selfHiddenFields()`): trả tên các trường người xem hiện tại không được thấy; serializer bỏ các trường đó và ghi vào `truongBiAn` cùng trường bị ẩn theo nhóm, theo thứ tự khai báo. DTO không cài thì như cũ.
- Chú thích DTO: `@NhomTruong(NhomThongTin.SUC_KHOE)` trên trường; `BeanSerializerModifier` của 002 áp khi tuần tự hóa (research A-08).
- *(Bổ sung 2026-10-20, T023)* DTO có trường `@NhomTruong` cài `DoiTuongXemTruong` (mã `VisibilityTarget.visibilityTarget()`) để serializer biết đối tượng, xét phạm vi từng vai trò; không cài thì đối tượng là `KHONG_CU_THE`. DTO khai trường `truongBiAn` (mã `hiddenFields`), serializer ghi lại bằng tên các trường đã bỏ. Mức `CHI_CO_HAY_KHONG` cũng bỏ trường; DTO tự mang cờ có/không (ví dụ `coNguyenVong` của 001).

### 1.5. `NguoiDuyetApi` (khai báo ở 000)

```java
boolean coNguoiCoQuyen(KhoaQuyen khoa, DoiTuong doiTuong);   // BR-M15-09
List<Long> danhSach(KhoaQuyen khoa, DoiTuong doiTuong);      // để gửi nhắc (000 FR-031a)
                                                             // bổ sung theo plan 007 (Q-339): 007 kiểm người được giao xử lý sự cố có (SU_CO, XU_LY) với đối tượng (FR-045a);
                                                             // danhSach luôn xét phạm vi, không áp ngoại lệ ghi nhận sự cố FR-044a; trả id tài khoản
```

Duyệt danh sách tài khoản Hoạt động có quyền vai trò, nhiệm vụ và phạm vi bao đối tượng tại thời điểm hỏi.

### 1.6. `TaiKhoanApi`: tác động kèm lệnh của module khác

```java
void khoaDoNghiViec(long nhanVienId, CanCu canCu);         // gọi trong transaction lệnh Cho nghỉ việc của 008 (FR-009, BR-M09-04)
void xetLaiNguoiThan(long nguoiThanId, CanCu canCu);       // gọi trong transaction lệnh chấm dứt quan hệ của 012 (FR-049, BR-M15-14)
// Bổ sung 2026-11-29 (Q-462, FR-003): một số điện thoại chỉ thuộc một tài khoản; hồ sơ đã có tài khoản mà số mới trùng
// số của tài khoản khác thì 409 PHONE_IN_USE; hồ sơ chưa có tài khoản thì không kiểm. 008, 012 gọi trước khi lưu số.
// Tài khoản gộp (cả hai hồ sơ): khoaDoNghiViec, xetLaiNguoiThan chỉ bỏ phần tương ứng khi còn phần kia.
void kiemSoNhanVien(long nhanVienId, String soDienThoai);    // requireStaffPhoneAvailable
void kiemSoNguoiThan(long nguoiThanId, String soDienThoai);  // requireFamilyPhoneAvailable
List<TaiKhoanView> dangHoatDongCoVaiTro(VaiTro vaiTro); // bổ sung 2026-10-22: 009 nhóm (b); Hoạt động hoặc Khóa tạm (009 FR-008)
Optional<TaiKhoanView> theoId(long taiKhoanId);           // bổ sung 2026-10-22: 000 báo người yêu cầu khi áp dụng không thành (000 FR-038);
                                                          // TaiKhoanView thêm nhanVienId (null với người thân, người cao tuổi)
Optional<TaiKhoanView> theoNhanVien(long nhanVienId);      // 008: vai trò hệ thống để xếp ca (008 FR-002)
Map<Long, TaiKhoanView> theoNhanVien(Collection<Long> nhanVienIds); // theo lô, một lần đọc: 008 danh sách nhân viên (2026-12-02, chủ dự án duyệt); nhân viên chưa có tài khoản thì không có khóa
Optional<TaiKhoanView> theoNguoiThan(long nguoiThanId);    // 009: trạng thái tài khoản không chặn gửi ngoài ứng dụng (CHK036)
Optional<TaiKhoanView> theoNguoiCaoTuoi(long nguoiCaoTuoiId); // bổ sung 2026-10-18: 009 nhóm người nhận (f) (009 FR-007), 012 kênh người cao tuổi
boolean coVaiTro(long taiKhoanId, VaiTro... vaiTro);       // 008: chặn giao Phụ trách bộ phận cho AC-01, AC-14 (FR-019f);
                                                          // bổ sung theo plan 004 (Q-338): 000 lọc người duyệt theo gioiHanVaiTroDuyet;
                                                          // bổ sung theo plan 007 (Q-339): 007 kiểm vai trò người giao, người được giao sự cố (FR-045a)
Optional<String> hoTen(long taiKhoanId);                  // bổ sung 2026-10-20 (T032a): Actor.fullName của 000, UserInfo.fullName;
                                                          // đọc từ hồ sơ liên kết: nhân viên (008), người thân (012), người cao tuổi (001)
String taoTaiKhoanNhanVien(long nhanVienId, String tenDangNhap); // bổ sung 2026-11-29 (Q-473, chờ A duyệt): 008 tạo hồ sơ,
                                                          // import kèm tài khoản; vai trò theo chức danh; trả mật khẩu tạm
Set<String> tenDangNhapDaDung(Collection<String> tenDangNhap); // bổ sung 2026-11-29 (Q-473): 008 kiểm trùng ở xem trước import
boolean guiTaiKhoanNhanVien(long taiKhoanId, String matKhauTam); // bổ sung 2026-11-29 (Q-474, chờ A duyệt): 008 gọi sau khi
                                                          // lệnh tạo hồ sơ, import đã lưu; gửi tin tới số trong hồ sơ
```

Hai lệnh đầu dùng `Propagation.MANDATORY`. Chúng không tạo bản ghi nghiệp vụ mới ngoài chuyển trạng thái tài khoản và nhật ký, đúng FR-010a của 000.

*(Bổ sung 2026-11-29, Q-473)* `taoTaiKhoanNhanVien` là chính lệnh tạo tài khoản nhân viên (FR-002 → FR-004a, chỉ Quản lý viện, nhật ký ACCOUNT_CREATED, buộc đổi mật khẩu lần đầu) với vai trò lấy từ `StaffProfileApi.positionRole`; chạy trong transaction của lệnh tạo hồ sơ, import của 008 (`Propagation.MANDATORY`), lỗi thì cả lệnh rollback. Đây là bản ghi do actor lập bằng lệnh của chính họ (Q-306), không phải hệ thống tự tạo.

*(Bổ sung 2026-11-29, Q-474)* `guiTaiKhoanNhanVien` gọi ngoài transaction, sau khi lệnh của 008 đã commit: tài khoản nhân viên, số điện thoại lấy từ `StaffProfileApi.phoneNumber`, gửi tên đăng nhập và mật khẩu tạm qua `PasswordResetSmsPort` (009 cài, không ghi nội dung tin), ghi nhật ký `ACCOUNT_CREDENTIALS_SENT` chỉ có `accepted`; trả `true` khi nhà cung cấp nhận tin. Kênh chưa cấu hình hoặc hồ sơ không có số thì trả `false`, không ném lỗi.

### 1.7. Ngoại tuyến

```java
interface NgoaiTuyenHandler<T> {          // SPI, module ghi nhận cài (005, 006, 007, 011, 014…)
  String loaiBanGhi();                    // "M04.KET_QUA_CONG_VIEC"
  KhoaQuyen khoaQuyen();
  DoiTuong doiTuong(T noiDung);
  void kiemTraNoiDung(T noiDung);
  ThamChieu apDung(T noiDung, KetQuaDongBo ketQua, Instant thoiDiemHieuLuc); // ghi bản ghi thật
  default boolean batBuocTrucTuyen() { return false; }  // true: kích hoạt khẩn cấp, liều có kiểm soát đặc biệt (Q-01)
}

KetQuaDongBo xuLy(PhongBiNgoaiTuyen phongBi, Object noiDung);   // 002 điều phối, research A-11
```

`KetQuaDongBo` và `PhongBiNgoaiTuyen` là kiểu của `common` (000). Với `CHAP_NHAN_KEM_NHAN`, module lưu cột `nhan_dong_bo_sau_mat_quyen = true` trên bản ghi của mình.

### 1.8. Điều kiện chú thích

```java
interface DieuKienChuThich {               // SPI, module sở hữu điều kiện cài
  String maChuThich();                     // "1", "2", "10"…
  boolean thoa(NguoiDungHienTai nd, DoiTuong doiTuong, Instant t);
}
```

Chú thích chưa có bản cài thì `QuyenApi` từ chối với `lopKhongThoa = VAI_TRO` (mặc định an toàn) và ghi cảnh báo khởi động.

### 1.9. `GanPhamViProvider` (SPI)

```java
String loaiDoiTuong();                      // "M09.LICH_CA", "M10.PHAN_HOI"
DoiTuong ganPhamVi(long id);                // tầng/khu, người cao tuổi, hoặc nhân viên liên quan (FR-034, CHK049)
```

### 1.10. Sự kiện 002 phát (sau commit, qua outbox của 000)

| Sự kiện | Người nhận (009 xử lý) | FR |
| --- | --- | --- |
| `TaiKhoanDaTao(taiKhoanId, loai)` | Không gửi; dùng cho báo cáo | FR-015 |
| `TaiKhoanDoiTrangThai(taiKhoanId, tu, den, nguyenNhan)` *(2026-10-27: `nguyenNhan` là nguyên nhân khóa của trạng thái mới, rỗng khi trạng thái mới không có nguyên nhân khóa; phát ở mọi lần thêm dòng lịch sử trạng thái, kể cả Đã khóa đổi nguyên nhân)* | Không gửi thông báo; app nhận qua phiên kết thúc | FR-015 |
| `BanGhiDongBoSauMatQuyen(loaiBanGhi, id, tangKhuVucId)` | Trưởng tầng của tầng; Người phụ trách ca nếu chưa có Trưởng tầng; Quản lý viện nếu không gắn tầng | FR-041a, CHK056 |
| `BanGhiChoXemLai(id, tangKhuVucId)` | Như trên | FR-041c |
| `LoiDuLieuQuyen(nguon, banGhiId, loaiLoi)` | Quản lý viện | FR-041b |
| `GiayPhepSapHetHan(loai, giayPhepId, ngayHetHan, nghiepVuBiTat, nguoiLienQuan)` | Quản lý viện | FR-039 |
| `DatLaiMatKhauTuLam(taiKhoanId, nhanVienId, nguoiThanId, quanLyVien, luc)` *(bổ sung 2026-11-08, 002 T105)* | Chủ tài khoản; Quản lý viện khác khi tài khoản có vai trò Quản lý viện | FR-052a, BR-M15-25 |

Mức thông báo do 009 xếp theo nguyên tắc chung (009 FR-043b); 002 không tự gửi.

### 1.11. `ThietBiGanApi`: nút SOS *(bổ sung 2026-10-18, Q-369, Q-370)*

```java
Optional<NguoiCaoTuoiCuaThietBi> xacDinh(String tokenThietBi); // 007 FR-047d; không cần phiên; rỗng khi token sai, thiết bị đã gỡ, tài khoản Đã khóa
record NguoiCaoTuoiCuaThietBi(long nguoiCaoTuoiId, long taiKhoanId, String maThietBi) {}
```

Chỉ endpoint nút SOS của 007 gọi hàm này (ArchUnit kiểm). Token thiết bị không mở phiên, nên mọi endpoint khác vẫn qua bộ lọc phiên (research A-15).

---

## 2. 002 cần từ module khác

*(Bổ sung 2026-11-08, 002 T105)* SPI `GuiMaDatLaiMatKhauPort` (`PasswordResetSmsPort`) khai ở `administration.account.api.spi`, 009 cài: `boolean coKenh()` (kênh tin nhắn đã cấu hình, Q-06), `boolean gui(soDienThoai, noiDung)`. Khai ở 002 để tránh vòng M15 ↔ M13; không có bean thì tự đặt lại mật khẩu coi như chưa cấu hình.

| Giao diện | Module cung cấp (feature) | Dùng cho | Khi chưa có |
| --- | --- | --- | --- |
| `HoSoNhanVienApi.trangThai(nhanVienId, ngay)`; `chucDanhCoVaiTro(nhanVienId)`; *(bổ sung 2026-10-20)* `taoHoSoToiThieu(hoTen, chucDanh)` (T016, công cụ khởi tạo, BR-M15-22), `hoTen(nhanVienId)` (T032a); *(bổ sung 2026-10-23, 009 US3, luật "Đổi api")* `soDienThoai(nhanVienId)` (`phoneNumber`, tin nhắn của 009 FR-016, FR-019); *(bổ sung 2026-11-09, chủ dự án duyệt, trang Tài khoản của tôi)* `email(nhanVienId)`, `suaLienHe(nhanVienId, soDienThoai, email)` (`updateContact`: ghi hồ sơ và nhật ký STAFF_UPDATED, kiểm định dạng như import BR-M09-18; 002 kiểm mật khẩu và báo số cũ); *(bổ sung 2026-11-29, chủ dự án chốt quên mật khẩu bằng số điện thoại)* `nhanVienCoSo(khoaSo)` (`staffIdsWithPhone`: id hồ sơ có số trùng khóa số của `PhoneNumbers.key`) | M09 (008) | FR-004, FR-004a, FR-011, FR-004b; 009 FR-016; `PUT /me/contact` | Bản giả |
| `GiayPhepApi.hieuLuc(nhanVienId, loai, ngay)` trả giấy phép và mục phạm vi hành nghề | 008 (FR-006) | FR-037, FR-038, A-09 | Bản giả |
| `DanhMucPhamViHanhNgheApi` | 008 | FR-037, BR-M15-19 | Bản giả |
| `PhanCongApi.dangHieuLuc(nhanVienId, thoiDiem)`; `lichSu(nhanVienId, tu, den)`; *(bổ sung 2026-10-22 cho 009 FR-007 (a))* `nhanVienPhanCongChoNguoiCaoTuoi(nctId, thoiDiem)`, `nhanVienPhanCongChoPhong(phongId, thoiDiem)` (trực tiếp hoặc qua phòng, tầng theo luật 008) | 008 (FR-037a) | FR-028 → FR-035a; 009 BR-M13-04 | Bản giả |
| `NhiemVuApi`: người phụ trách ca, trưởng tầng được giao (kể cả tạm), ca không có trưởng tầng, Phụ trách bộ phận, trưởng đoàn, người đi cùng, người nhận tại tầng. Plan 008 thêm `nguoiThayTruongTang(tang, t)` (Q-90), `boPhanCua(nv, t)`, `laPhuTrachBoPhan(nv)`; *(bổ sung 2026-10-20)* `thayPhuTrachBoPhan(nvDangGiu, nvThay, lyDo)` (T031, khóa tài khoản người đang là Phụ trách bộ phận, Q-292; `MANDATORY`, 008 kiểm người thay) | 008 (014 cho chuyến đi qua 008) | FR-019a → f, FR-031; *(Đổi api 2026-11-12, T049)* `tripResidents(nv)`: người tham gia chuyến Đang diễn ra của Trưởng đoàn, Người đi cùng, góp vào phạm vi (FR-031, Q-161) | Bản giả |

`HoSoNhanVienApi`, `GiayPhepApi`, `DanhMucPhamViHanhNgheApi`, `PhanCongApi`, `NhiemVuApi` được khai báo trong `administration.taikhoan.api` dưới dạng SPI, M09 cài, để không có vòng M15 ↔ M09 (bổ sung theo plan 008, research N-02); chữ ký giữ nguyên. 002 cung cấp thêm cho 008 hàm đọc `NghiepVuChuyenMonApi.loaiYeuCau(maNghiepVu)` (loại giấy phép/đào tạo của nghiệp vụ chuyên môn; 008 FR-030).
| `PhanBoGiuongApi.dangMo(nguoiCaoTuoiId, thoiDiem)`; `nguoiCaoTuoiTai(phamVi, thoiDiem)`. Bổ sung 2026-11-07 (Q-403, chủ dự án duyệt; Java `dayCareFloorAt`, mặc định rỗng): `tangBanTru(nguoiCaoTuoiId, thoiDiem)` trả tầng của khu nghỉ bán trú của người không có giường, dùng làm tầng của người đó trong phạm vi; M03 cài. Khai báo trong `administration.taikhoan.api` dưới dạng SPI, M03 cài, để không có vòng M15 ↔ M03 (bổ sung theo plan 003, research G-02) | M03 (003) | FR-029, FR-030 | Bản giả |
| *(Bổ sung 2026-10-27, "Đổi api" trên M03, chủ dự án duyệt)* `TenTangKhuVucApi.ten(tangKhuVucId)` trả tên tầng để hiện ở màn bản ghi chờ xem lại. Khai báo trong `administration.taikhoan.api` dưới dạng SPI, M03 cài, để không có vòng M15 ↔ M03 | M03 (003) | FR-041c | Bản giả; chưa có bản cài thì `floorAreaName` rỗng |
| `NguoiCaoTuoiApi.trangThai(id)`; `nhanDang(id)`; điều kiện chú thích ¹ (bản đồng ý) | M01 (001) | FR-044a, FR-046, FR-049 | Bản giả |
| `QuanHeNguoiThanApi.hieuLuc(nguoiThanId)`; `soDienThoaiDaDangKy(nguoiThanId)`; *(bổ sung 2026-11-29, quên mật khẩu bằng số điện thoại)* `nguoiThanCoSo(khoaSo)` (`familyMembersWithPhone`: id người thân có số trùng khóa số của `PhoneNumbers.key`); *(bổ sung 2026-10-20)* `hoTenNguoiThan(nguoiThanId)` (T032a); *(bổ sung 2026-10-30, "Đổi api" chủ dự án duyệt)* `loaiQuanHe(nguoiThanId, nctId)` trả loại quan hệ Hiệu lực `LoaiQuanHe` (`VO_CHONG`, `CON`, `CHAU`, `ANH_CHI_EM`, `KHAC`, theo 012 data-model `quan_he_nguoi_than.quan_he`), rỗng khi không có quan hệ Hiệu lực, cho 001 (phiếu nguyện vọng khi điều trị) và 007 (phiếu tóm tắt chuyển viện); trả mã, web hiện nhãn tiếng Việt; *(bổ sung 2026-11-01, T100, "Đổi api" chủ dự án duyệt)* `quyenDangBat(nguoiThanId, nctId, quyen, t)` (012 mục 1.1) cho lớp quyền của người thân: `XEM_SUC_KHOE` cùng bản đồng ý cho ô chú thích ¹ và nhóm sức khỏe, thuốc, nguyện vọng; `XEM_CHI_PHI` cho "Chi phí, khoản điều chỉnh" và nhóm chi phí (FR-045 (3), FR-046); chưa có bản cài thì coi là đang bật; điều kiện chú thích ² (người đại diện) và quyền theo người thân. Khai báo trong `administration.taikhoan.api` dưới dạng SPI, M10 cài, để không có vòng M15 ↔ M10; 001, 006, 011 dùng cùng khai báo (bổ sung theo plan 012, research F-14; chữ ký hợp nhất ở hợp đồng 012 mục 1.1) | M10 (012) | FR-045 → FR-052 | Bản giả |
| `KetThucLuuTruApi.thoiDiemTrangThaiCuoi(nguoiCaoTuoiId)`. Khai báo trong `administration.taikhoan.api` dưới dạng SPI, M02 cài, để không có vòng M15 ↔ M02 (bổ sung theo plan 004, research T-02) | M02 (004) | FR-049, job `KhoaSauKetThucLuuTru` | Bản giả |
| `GiayPhepCoSoApi.coPhamVi(phamVi, ngay)`; `sapHetHan(trongVong)` *(khai báo 2026-10-20: `administration.account.api.FacilityLicenseApi.coversScope(operationScope, date)`, `expiringWithin(within)` trả `ExpiringFacilityLicense`)* | M06 (007, FR-070) | FR-037 (c), FR-039 | Bản giả `FakeFacilityLicenses` |
| `ThamSoApi`, `NhatKyApi`, `NhacQuaHan`, `common` | M15 (000) | Mọi lệnh | Có sẵn |
| Lắng nghe sự kiện mục 1.10 | M13 (009) | FR-039, FR-041a → c | Sự kiện lưu ở outbox |
| *(Bổ sung 2026-10-18)* `NguoiCaoTuoiApi.trangThai(id)` cho lệnh tạo, mở khóa tài khoản người cao tuổi; *(2026-10-20)* họ tên người cao tuổi cho `TaiKhoanApi.hoTen` (B khai báo trong `NguoiCaoTuoiApi`, 002 dùng ở T091); nghe `NguoiCaoTuoiDaChuyenTrangThai` sang trạng thái cuối để khóa. *(Sửa 2026-10-24, vòng M15 ↔ M01)* Thành SPI `ResidentProfileApi` (002 khai báo, M01 cài) và `AccountApi.lockResidentOnFinalStatus` do listener của M01 gọi; plan 002 ghi chú T091 | M01 (001) | FR-067, FR-072 (A-16) | `FakeResidentProfiles`; sự kiện qua `FakeResidentEvents` |
| *(Bổ sung 2026-10-18)* `LoaiYeuCauHandler` cho loại `M15.KHOA_TAI_KHOAN_NCT` (002 cài, 000 gọi) | M15 (000) | FR-072 (A-16) | Có sẵn |
