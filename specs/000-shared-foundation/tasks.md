---
description: "Danh sách task triển khai feature 000 – Nền tảng quy tắc nghiệp vụ dùng chung"
---

# Tasks: Nền tảng quy tắc nghiệp vụ dùng chung (000)

**Input**: Tài liệu thiết kế ở `specs/000-shared-foundation/` (plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md)

**Prerequisites**: plan.md, spec.md, research.md (R-01 → R-14), data-model.md, contracts/api-000.yaml, contracts/module-interfaces.md

**Tests**: Bắt buộc. Constitution XV yêu cầu mỗi BR có ít nhất một kiểm thử tự động dựng từ kịch bản Given/When/Then; tên lớp test theo quickstart.md mục 4 và data-model.md mục 7. Tên phương thức test theo R-14 (`BR_M15_09_...`, `FR_037_...`).

**Giai đoạn**: Theo mục "Giai đoạn hiện tại" của CLAUDE.md (constitution IX); task của `mobile/` chỉ làm khi mục đó mở phần mobile, trừ màn mẫu thiết kế.

**Organization**: Task nhóm theo user story của spec 000 (US1–US5).

## Format: `[ID] [P?] [Story] Mô tả`

- **[P]**: chạy song song được (khác file, không phụ thuộc task chưa xong)
- **[USn]**: user story mà task phục vụ

## Quy ước đường dẫn (research R-02)

- Backend: `backend/src/main/java/com/eldercare/backend/` (viết tắt `BE/`), test `backend/src/test/java/com/eldercare/backend/` (viết tắt `BT/`), migration `backend/src/main/resources/db/migration/` (viết tắt `MIG/`)
- Web: `frontend/src/`; app chung: `mobile/lib/{chung, nhan-vien, nguoi-than, nguoi-cao-tuoi}/`, test `mobile/test/` cùng cấu trúc
- Feature 000 nằm ở `BE/common/` và `BE/administration/{thamso,nhatky,pheduyet,dinhchinh,luutru}/`, mỗi gói con chia `api/`, `internal/`, `web/` (và `lich/` cho job)

---

## Phase 1: Setup (hạ tầng kho mã chung)

**Purpose**: Dùng ba thư mục gốc và bộ công cụ mà mọi feature 001–019 dùng lại (R-01, R-02)

- [x] T001 Dùng ba thư mục gốc đã khởi tạo `backend/`, `frontend/`, `mobile/` (R-02); viết `README.md` gốc mô tả cấu trúc, và `.gitignore` gốc bỏ qua kết quả build và file IDE (`backend/target/`, `frontend/node_modules/`, `frontend/dist/`, `mobile/.dart_tool/`, `mobile/build/`, `.idea/` ở mọi cấp); gỡ `backend/.idea/`, `mobile/.idea/`, `mobile/mobile.iml` khỏi phần commit
- [x] T002 Hoàn thiện dự án đã khởi tạo trong `backend/pom.xml` (Spring Boot 4.1.x, Java 25, gói gốc `com.eldercare.backend`): giữ Web MVC, Data JPA (Hibernate 7), Security, Validation, Lombok; thêm Spring Modulith 2.x, Flyway (`spring-boot-starter-flyway`, `flyway-mysql`), springdoc-openapi 3.x, ShedLock, driver MySQL; test: JUnit 5, AssertJ, ArchUnit, openapi-diff. Đổi `application.properties` sang Flyway (`ddl-auto=validate`), bỏ `spring-boot-devtools` khỏi profile `prod` (R-01)
- [x] T003 [P] Giữ lớp khởi động `BE/BackendApplication.java` và tạo các gói rỗng `BE/common/`, `BE/resident/` … `BE/administration/` mỗi gói có `package-info.java` khai báo `@ApplicationModule` (R-02)
- [x] T004 [P] Cấu hình `backend/src/main/resources/application.yml` với ba profile `prod`, `test`, `demo`; `spring.jpa.properties.hibernate.jdbc.time_zone=UTC`, JDBC `connectionTimeZone=UTC`, MySQL `utf8mb4_0900_ai_ci`; hai datasource `eldercare_app` (chính) và `eldercare_luu_tru` (job loại bỏ) (R-04, R-05)
- [x] T005 [P] Hoàn thiện `frontend/` đã khởi tạo (React 19 + Vite, JavaScript, Tailwind CSS v4, shadcn/ui; giữ JavaScript, không chuyển TypeScript theo constitution X 3.1.0): bỏ file mẫu của Vite (`App.css`, `assets/hero.png`, `react.svg`, `vite.svg`); cài TanStack Query, React Router, Vitest, React Testing Library, thêm script `test` vào `frontend/package.json` (R-01)
- [x] T005a [P] Design system web và khung ứng dụng (giai đoạn thiết kế giao diện, 2026-10-16): biến màu teal, trắng ấm, sage có chế độ tối trong `frontend/src/index.css`; khung ứng dụng và menu theo vai trò căn cứ Phụ lục 27 ở `frontend/src/common/layout/`; màn mẫu dashboard (016) và danh sách người cao tuổi (001) dùng dữ liệu minh họa `frontend/src/common/demoData.js`, xóa khi màn hình lấy dữ liệu từ API (T010)
- [x] T006 [P] Hoàn thiện app Flutter chung `mobile/pubspec.yaml` (đã có http, flutter_test): thêm drift; `mobile/lib/main.dart` mở màn đăng nhập rồi chuyển sang phần nhân viên, phần người thân hoặc phần người cao tuổi theo loại tài khoản (Q-346, Q-365; R-01, R-13). *(Bổ sung 2026-10-19)* Phần người cao tuổi đăng nhập bằng mã QR, cài ở 002 T097 *(2026-10-27: `mobile/lib/app.dart` `ElderCareApp` một `MaterialApp`, màn theo trạng thái phiên, đăng nhập xong sang `StaffRoot`, `FamilyRoot`, `ResidentRoot` theo `UserInfo.type`; `main.dart` chạy `ElderCareApp`; thêm `drift` vào pubspec. Màn đăng nhập hiện là của người cao tuổi; đăng nhập nhân viên, người thân ở 002 T046, T047)*
- [x] T007 [P] Tạo khung thư mục ba phần của app chung: `mobile/lib/nhan-vien/`, `mobile/lib/nguoi-than/`, `mobile/lib/nguoi-cao-tuoi/` (tên logic, dịch theo glossary), dùng chung `mobile/lib/chung/` (phần người thân và phần người cao tuổi không có màn hình của 000). *(Bổ sung 2026-10-19)* Thêm `mobile/lib/nguoi-cao-tuoi/` theo Q-365; giao diện theo DESIGN.md 15.6 *(2026-10-27: `lib/staff/staff_root.dart`, `lib/family/family_root.dart` hiện trạng thái "chưa có màn" (DESIGN.md 7.3, widget chung `common/widgets/not_designed_state.dart`); `lib/resident/` có sẵn từ 002 T097; test `test/app_test.dart`)*
- [x] T008 [P] Cấu hình lint/format: Checkstyle hoặc Spotless trong `backend/pom.xml`, ESLint (`frontend/eslint.config.js` đã có, bổ sung cho file test Vitest) + Prettier. *(Tách 2026-10-19: phần mobile chuyển sang T008b.)*
- [x] T008b [P] Cấu hình lint `mobile/analysis_options.yaml` (làm khi mở phần mobile) *(2026-10-27: `flutter_lints` thêm `prefer_single_quotes`, `directives_ordering`, `always_declare_return_types`, `prefer_final_locals`, `unawaited_futures`, `avoid_dynamic_calls`, `strict-casts`, `strict-raw-types`; `formatter.page_width: 120` như mã đã có; bỏ qua `*.g.dart`)*
- [x] T009 [P] Dựng lớp cơ sở test tích hợp `BT/support/MySqlIntegrationTestBase.java` chạy trên MySQL 8.0 cài trên máy (schema `eldercare_test`, kết nối từ biến môi trường `TEST_DB_URL`, `TEST_DB_ADMIN_USER`, `TEST_DB_ADMIN_PASSWORD`), xóa và tạo lại schema, tạo hai tài khoản `eldercare_app` và `eldercare_luu_tru` với quyền đúng R-05 trước khi Flyway chạy (R-14)
- [x] T010 [P] Thiết lập sinh client API: script `frontend/scripts/gen-api.mjs` sinh `frontend/src/api/` từ `specs/*/contracts/api-*.yaml` (bản đã dịch tiếng Anh, R-03). *(Tách 2026-10-19: phần mobile chuyển sang T010b.)*
- [x] T010b *(2026-11-13: A đóng, KHÔNG LÀM: app đã viết xong màn bằng `ApiClient` viết tay, script sinh client không còn mã nào dùng; lý do ở plan.md "T010b đóng không làm")* [P] Script sinh client API cho `mobile/lib/chung/api/` (làm khi mở phần mobile)

---

## Phase 2: Foundational (điều kiện tiên quyết, chặn mọi user story)

**Purpose**: Gói `common`, đồng hồ, lỗi, nhật ký ghi, tham số đọc, bản giả của 002, sự kiện. Mọi user story của 000 và mọi feature sau dùng các phần này.

**⚠️ CRITICAL**: Không bắt đầu user story nào trước khi phase này xong.

### Thời gian (R-04, NFR-09, DBR-25, BR-M15-07)

- [x] T011 [P] Tạo bean `Clock` múi giờ `Asia/Ho_Chi_Minh` trong `BE/common/thoigian/DongHoConfig.java` và tiện ích `BE/common/thoigian/ThoiGianNghiepVu.java` với `homNay()`, `bayGio()`, `batDauNgay(LocalDate)` (00:00 +07:00), `trongKhoang(LocalDate, tu, den)` gồm cả hai đầu (FR-008, FR-046, BR-M15-07)
- [x] T012 [P] Tạo `BE/common/thoigian/DieuKhienDongHo.java` (đặt, tua) chỉ nạp ở profile `test`, `demo`, và controller `BE/common/thoigian/web/DongHoKiemThuController.java` cho `GET/POST /api/v1/kiem-thu/dong-ho` theo contracts/api-000.yaml (NFR-13)
- [x] T013 [P] Test kiến trúc `BT/common/ThoiGianArchTest.java`: cấm `Instant.now()`, `LocalDate.now()`, `LocalDateTime.now()` ngoài `DongHoConfig`; cấm hằng số `Duration` trong gói `service`/`internal` của module (DBR-25, constitution XIII)
- [x] T014 [P] Test đơn vị `BT/common/NgayHieuLucTest.java` cho `batDauNgay` và `trongKhoang` (BR-M15-07)

### Lỗi, API, chống lặp (R-03)

- [x] T015 [P] Tạo phân cấp `BE/common/loi/LoiNghiepVu.java` gồm `DieuKienChuaThoa(List<DieuKien>)`→409, `KhongCoQuyen`→403, `DaDuocXuLy`→409, `SaiPhienBan(giaTriHienHanh)`→412, `ThieuLyDo`→422, `GiaTriKhongHopLe`→422 (FR-006, FR-021, FR-040)
- [x] T016 Tạo `BE/common/loi/web/ProblemDetailsHandler.java` (`@RestControllerAdvice`) trả `application/problem+json` có `maLoi`, `dieuKienChuaThoa[]` (mã BR, mô tả), `giaTriHienHanh`; 404 cho đối tượng ngoài phạm vi không lộ tồn tại (R-03)
- [x] T017 [P] Tạo value object `BE/common/LyDo.java`: "Không rỗng, không chỉ có khoảng trắng, tối đa 2000 ký tự; sai thì `422 THIEU_LY_DO`" (FR-044, SC-008)
- [x] T018 [P] Tạo hỗ trợ ETag/`If-Match` trong `BE/common/web/PhienBanEtag.java`: trả `ETag` = `phien_ban`, bắt buộc `If-Match` cho lệnh sửa, sai thì `SaiPhienBan` (FR-021, FR-040)
- [x] T019 Tạo bảng kỹ thuật `khoa_lap_lai` trong `MIG/V000_01__khoa_lap_lai.sql`: khóa chính `(khoa, nguoi_dung_id)`, cột `ma_bam_yeu_cau`, `ket_qua_json`, `het_han_luc` (giữ 7 ngày, thông số kỹ thuật) (data-model mục 6)
- [x] T020 Tạo bộ lọc `BE/common/web/IdempotencyFilter.java`: cùng `Idempotency-Key` cùng người dùng trả lại kết quả lần đầu, không tạo bản ghi thứ hai (R-03)
- [x] T021 [P] Tạo `BE/common/ngoaituyen/PhongBiNgoaiTuyen.java` (`idempotencyKey`, `thoiDiemThietBi`, `ngoaiTuyen`) và enum `KetQuaDongBo` `CHAP_NHAN`, `CHAP_NHAN_KEM_NHAN`, `CHO_XEM_LAI`, `TU_CHOI` kèm lý do (FR-046, DBR-25, BR-M15-20; R-13)

### Nhóm dữ liệu – phần khung (R-05)

- [x] T022 [P] Tạo chú thích `BE/common/dulieu/NhomDuLieu.java` (`DANH_MUC | NGHIEP_VU | GHI_NHAN`) và `BE/common/dulieu/LenhNghiepVu.java` (`batBuocLyDo = true`) (FR-001, FR-005, FR-007)
- [x] T023 [P] Tạo `BE/common/dulieu/ChiThemRepository.java` chỉ có `them(T)`, `timTheoId`, truy vấn đọc; không có `save` cho bản ghi đã có, không có `delete` (FR-009)
- [x] T024 Tạo migration quyền tài khoản `MIG/V000_00__tai_khoan_csdl.sql` (chỉ chạy ở môi trường dựng sẵn; test dùng T009): `eldercare_app` không có `DELETE` trên bảng nhóm 3, chỉ `SELECT, INSERT` trên `nhat_ky`, `dinh_chinh`, `lich_su_tham_so`; `eldercare_luu_tru` có `DELETE` (R-05)

### Bản giả giao diện của 002 (R-12; thay bằng bản thật khi làm 002)

- [x] T025 [P] Khai báo giao diện tạm `NguoiDungHienTai`, `QuyenApi.coQuyen(nd, KhoaQuyen, DoiTuong)`, `PhamViApi`, `QuyenXemTruongApi`, `NguoiDuyetApi`, `TaiKhoanApi.coVaiTro` (bổ sung theo plan 004, Q-338) trong `BE/administration/taikhoan/api/` đúng chữ ký ở contracts/module-interfaces.md mục 2, và bản giả `BT/support/QuyenGia.java` (bảng vai trò → quyền tối thiểu)

### Nhật ký – phần ghi (R-06, FR-042 → FR-047)

- [x] T026 Tạo bảng `nhat_ky` trong `MIG/V000_02__nhat_ky.sql` phân vùng theo năm trên `thoi_diem`, khóa chính `(id, thoi_diem)`, cột theo data-model mục 5: `nguoi_thuc_hien_loai ENUM('NGUOI_DUNG','BO_LAP_LICH','KHOI_TAO')`, `nguoi_thuc_hien_id` "`NOT NULL` khi `NGUOI_DUNG`", `vai_tro VARCHAR(10)`, `hanh_dong VARCHAR(40)`, `doi_tuong_loai VARCHAR(40)`, `doi_tuong_id VARCHAR(64)`, `nguoi_cao_tuoi_id BIGINT NULL`, `du_lieu_truoc/du_lieu_sau JSON NULL`, `ly_do VARCHAR(2000) NULL`, `can_cu JSON NULL`, `chi_tiet JSON NULL`, `khong_loai_bo BOOLEAN`, `thoi_diem_thiet_bi DATETIME(6) NULL`; chỉ mục `(doi_tuong_loai, doi_tuong_id, thoi_diem)`, `(nguoi_thuc_hien_id, thoi_diem)`, `(hanh_dong, thoi_diem)`, `(nguoi_cao_tuoi_id)`; trigger `trg_nhat_ky_khong_sua`, `trg_nhat_ky_khong_xoa` theo data-model mục 1.4
- [x] T027 Tạo `BE/administration/nhatky/api/NhatKyApi.java` và `BanGhiNhatKy` (builder: `hanhDong`, `doiTuong`, `nguoiCaoTuoi`, `truoc`, `sau`, `lyDo`, `canCu`, `chiTiet`, `thoiDiemThietBi`); `build()` lỗi khi hành động thuộc tập bắt buộc lý do mà thiếu `lyDo`, hoặc người thực hiện là Bộ lập lịch mà thiếu `canCu` (FR-044, FR-045)
- [x] T028 Cài `BE/administration/nhatky/internal/NhatKyService.java`: `ghi()` với `Propagation.MANDATORY` (FR-047); `ghiNgoaiTransaction()` với `REQUIRES_NEW` chỉ cho FR-037b và FR-051; thời điểm từ `Clock` (FR-046); vai trò lấy từ `NguoiDungHienTai`

### Tham số – phần đọc (R-07; lệnh đổi ở US4)

- [x] T029 Tạo bảng `tham_so` và `lich_su_tham_so` trong `MIG/V000_03__tham_so.sql` theo data-model mục 2: `tham_so.ma VARCHAR(16)` khóa chính, `kieu ENUM('THOI_LUONG','SO_NGUYEN','TY_LE','SO_TIEN','GIO_TRONG_NGAY','BANG')`, `rang_buoc JSON`, `gia_tri_mac_dinh JSON`, `gia_tri_hien_hanh JSON NOT NULL`, `phien_ban INT`; `lich_su_tham_so` có `UNIQUE (ma, hieu_luc_tu)`, `ly_do VARCHAR(1000)` `NOT NULL` trừ lần nạp ban đầu, `la_khoi_phuc_mac_dinh BOOLEAN`; trigger chỉ thêm cho `lich_su_tham_so` (DBR-24)
- [x] T030 Tạo enum `BE/administration/thamso/api/MaThamSo.java` đủ 119 mã CFG hiện hành của Phụ lục 25 `docs/business/nghiep-vu.md` (đối chiếu lại số lượng với Phụ lục 25 lúc triển khai)
- [x] T031 Tạo migration nạp `MIG/V000_04__tham_so_nap_ban_dau.sql`: một dòng `tham_so` và một dòng `lich_su_tham_so` (người thực hiện Bộ lập lịch, `hieu_luc_tu` là thời điểm khởi tạo) cho mỗi mã; chuyển giá trị mặc định sang JSON có cấu trúc (ví dụ "48 giờ" → `{"giaTri":48,"donVi":"GIO"}`), rà tay từng mã; `rang_buoc` chỉ gồm ràng buộc kỹ thuật (thời lượng > 0, số nguyên ≥ 0, tỷ lệ 0–100) và ràng buộc có nguồn (CFG-M15-06 > CFG-M15-05) (plan "Điểm cần báo lại" #1)
- [x] T032 Cài `BE/administration/thamso/api/ThamSoApi.java`, `GiaTriThamSo` bất biến (`asDuration()`, `asInt()`, `asPercent()`, `asMoney()`, `asLocalTime()`, `asTable(Class<T>)`) và `BE/administration/thamso/internal/ThamSoService.java` với `doc(MaThamSo)` có bộ đệm trong tiến trình và `docTaiThoiDiem(ma, Instant)` (FR-018, FR-019)

### Sự kiện và bộ lập lịch (R-09, R-10)

- [x] T033 [P] Cấu hình Event Publication Registry của Spring Modulith lưu MySQL (bảng `event_publication`) trong `BE/common/sukien/SuKienConfig.java`; sự kiện chỉ giao sau commit, giao lại khi tiến trình chết (R-09)
- [x] T034 [P] Tạo `BE/common/thongbao/` theo plan 009 (research B-02): `YeuCauThongBao`, `CoYeuCauThongBao`, `NhomNhan`, `CachThay`, `MucThongBao`, `LoaiThongTin`, `TRUONG_SUC_KHOE` (contracts/module-interfaces.md mục 1.1)
- [x] T035 [P] Cấu hình ShedLock (bảng `shedlock`) và bảng `lan_chay_lich` (`id`, `job`, `bat_dau`, `ket_thuc`, `ket_qua`, `so_xu_ly`) trong `MIG/V000_05__lich.sql` và `BE/common/lich/LichConfig.java`; tiện ích `BE/common/lich/LanChayLich.java` cấp `lanChayLichId` cho `canCu` (FR-045)
- [x] T036 [P] Tạo `BE/common/tep/TepApi.java` (`taiLen(...)` trả `tepId`; `gan(tepId, loaiChuSoHuu, idChuSoHuu)` `MANDATORY`, tệp đã gắn không gắn lại) và SPI `QuyenTepProvider` (bổ sung theo plan 001, H-13; NFR-08)

### Kiến trúc

- [x] T037 [P] Test `BT/ModuleBoundaryTest.java` gọi `ApplicationModules.of(BackendApplication.class).verify()` (constitution X)
- [x] T038 [P] Test `BT/common/HopDongApiTest.java` so OpenAPI sinh bởi springdoc với `specs/000-shared-foundation/contracts/api-000.yaml` bằng openapi-diff; mở rộng dần cho `api-001.yaml` … `api-019.yaml` (R-14)
- [x] T039 Test `BT/administration/nhatky/NhatKyNguyenTuIT.java`: lệnh lỗi sau khi ghi nhật ký thì cả thay đổi và nhật ký cùng rollback; gọi `ghi()` ngoài transaction thì lỗi (US3 #6, FR-047)

**Checkpoint**: Nền sẵn sàng – các user story của 000 và plan của 002 bắt đầu được.

---

## Phase 3: User Story 1 – Mỗi loại dữ liệu chỉ cho phép đúng thao tác của nhóm mình (Priority: P1) 🎯 MVP

**Goal**: Ba lớp bảo đảm nhóm dữ liệu (mã, API, cơ sở dữ liệu) có mẫu và test để mọi module dùng lại (FR-001 → FR-010, BR-M15-03, BR-M15-06, BR-M15-07).

**Independent Test**: Dùng danh mục mẫu (nhóm 1), nghiệp vụ mẫu có phiên bản (nhóm 2), bản ghi mẫu `M15.GHI_NHAN_MAU` (nhóm 3); thử tạo, sửa, xóa, ngừng hiệu lực, đổi trạng thái trực tiếp; chỉ thao tác đúng nhóm được chấp nhận (quickstart K15, K20).

### Tests cho User Story 1

- [x] T040 [P] [US1] Test `BT/administration/NhomDuLieuArchTest.java`: mọi `@Entity` có đúng một `@NhomDuLieu`; entity nhóm 2, 3 không có setter trạng thái công khai và không mang Lombok `@Data`, `@Setter` (R-05); phương thức `@LenhNghiepVu(batBuocLyDo=true)` có tham số `LyDo` (FR-001, FR-005, FR-007)
- [x] T041 [P] [US1] Test `BT/administration/DanhMucMauIT.java`: xóa mục chưa dùng → 204; xóa mục đã được bản ghi nhóm 2/3 (kể cả Nháp, Hủy) tham chiếu → 409 `DANH_MUC_DA_DUOC_THAM_CHIEU`; nhật ký của chính mục không tính; mục Ngừng hiệu lực không chọn được cho nghiệp vụ mới nhưng vẫn hiển thị trong bản ghi cũ; kích hoạt lại khi có mục Hiệu lực trùng tên → 409; mỗi thao tác thành công có đúng một bản ghi nhật ký (US1 #1, #2, #8; FR-002, FR-003, FR-043, BR-M15-06)
- [x] T042 [P] [US1] Test `BT/administration/PhienBanKhongChongKhoangIT.java`: hai luồng đồng thời thêm phiên bản giao khoảng hiệu lực, chỉ một thành công (FR-008, BR-M15-07)
- [x] T043 [P] [US1] Test `BT/administration/NhomGhiNhanCoTriggerIT.java`: đối chiếu danh sách entity `@NhomDuLieu(GHI_NHAN)` với `information_schema.TRIGGERS`; `UPDATE`/`DELETE` trực tiếp bằng `eldercare_app` trên bảng mẫu nhóm 3 bị MySQL chặn (thiếu quyền hoặc `SQLSTATE 45000`) (US1 #7, SC-002, FR-009, FR-010, BR-M15-03)
- [x] T044 [P] [US1] Test `BT/administration/LenhNghiepVuLyDoTest.java`: lệnh nhóm 2 thiếu lý do → 422 `THIEU_LY_DO` trước khi chạm dữ liệu; không có endpoint `PUT/PATCH/DELETE` cho tài nguyên nhóm 2, 3 (FR-005, FR-007, SC-008)

### Implementation cho User Story 1

- [x] T045 [P] [US1] Viết mẫu migration và tài liệu quy ước `backend/docs/quy-uoc-nhom-du-lieu.md`: cột chuẩn nhóm 1 (`trang_thai ENUM('HIEU_LUC','NGUNG_HIEU_LUC')`, cột sinh `ten_hieu_luc = IF(trang_thai='HIEU_LUC', ten, NULL)` có `UNIQUE`, `phien_ban`), nhóm 2 (`trang_thai`, `phien_ban`, `tao_luc`, `tao_boi`; bảng phiên bản `hieu_luc_tu DATE`, `hieu_luc_den DATE NULL`, `CHECK (hieu_luc_den IS NULL OR hieu_luc_den >= hieu_luc_tu)`), nhóm 3 (`thoi_diem`, `thoi_diem_thiet_bi`, `nguoi_thuc_hien_id`, `thoi_diem_xac_nhan`, `tang_khu_vuc_id`) và hai trigger `trg_<bang>_khong_sua`, `trg_<bang>_khong_xoa` (data-model mục 1)
- [x] T046 [P] [US1] Tạo lớp cơ sở `BE/common/dulieu/DanhMucCoSo.java` (trạng thái, ngừng hiệu lực, kích hoạt lại có kiểm trùng tên; mỗi lần tạo, sửa, ngừng hiệu lực, kích hoạt lại, xóa ghi nhật ký qua `NhatKyApi` cùng transaction, tên hành động theo danh mục hành động của module sở hữu) và ánh xạ vi phạm khóa ngoại `ON DELETE RESTRICT` thành 409 `DANH_MUC_DA_DUOC_THAM_CHIEU` trong `BE/common/loi/web/ProblemDetailsHandler.java` (FR-002, FR-003, FR-043)
- [x] T047 [P] [US1] Tạo tiện ích `BE/common/dulieu/PhienBanHieuLuc.java`: khóa dòng cha `SELECT … FOR UPDATE`, kiểm `NOT EXISTS` phiên bản giao khoảng, rồi thêm (FR-004, FR-008)
- [x] T048 [US1] Tạo dữ liệu mẫu kiểm thử (chỉ profile `test`, `demo`) `BT/administration/mau/` và `MIG/demo/V000_90__du_lieu_mau.sql`: danh mục mẫu, bản ghi nhóm 3 `M15.GHI_NHAN_MAU` gắn tầng và một loại không gắn tầng, có trigger theo T045 (CHK029; quickstart mục 1)

**Checkpoint**: Khung nhóm dữ liệu chạy và được kiểm thử độc lập.

---

## Phase 4: User Story 2 – Sai sót trên bản ghi đã xác nhận được sửa bằng bản đính chính (Priority: P1)

**Goal**: Đính chính chỉ thêm, trỏ đúng bản gốc, chọn cách tạo A/B/C, giá trị hiện hành đọc qua view (FR-023 → FR-030, DBR-23).

**Independent Test**: Ghi bản ghi mẫu nhóm 3, xác nhận, đính chính; bản gốc không đổi, đính chính trỏ về gốc, giá trị hiện hành là bản đính chính, chuỗi xem lại được (quickstart K14, K16, K17).

### Tests cho User Story 2

- [x] T049 [P] [US2] Test đơn vị `BT/administration/dinhchinh/DinhChinhChonCachTest.java`: bảng quyết định A/B/B'/C/403 của data-model mục 4 "Chọn cách tạo", gồm bản ghi không gắn tầng với Trưởng tầng (403) (FR-026, CHK033, CHK051)
- [x] T050 [P] [US2] Test `BT/administration/dinhchinh/DinhChinhIT.java`: US2 #1–8 – bản gốc không đổi; `id_ban_ghi_goc` luôn là bản gốc ban đầu khi đính chính nhiều lần; bản gốc chưa xác nhận hoặc không tồn tại bị từ chối; loại không có provider → 409 `KHONG_HO_TRO_DINH_CHINH`; `HUY_GHI_NHAN` rồi `SUA_NOI_DUNG` → 409 `BAN_GHI_DA_HUY_GHI_NHAN` (DBR-23, FR-024, FR-027, FR-029)
- [x] T051 [P] [US2] Test `BT/administration/dinhchinh/DinhChinhDongThoiIT.java`: hai đính chính đồng thời trên cùng gốc nhận `so_thu_tu` liên tiếp, không trùng (FR-027, FR-028)
- [x] T052 [P] [US2] Test `BT/administration/dinhchinh/DinhChinhHienHanhViewIT.java`: `v_dinh_chinh_moi_nhat` trả bản `SUA_NOI_DUNG` có `so_thu_tu` lớn nhất; `v_ban_ghi_da_huy` có thời điểm hủy (FR-029, FR-030)

### Implementation cho User Story 2

- [x] T053 [US2] Tạo `MIG/V000_06__dinh_chinh.sql`: bảng `dinh_chinh` (`loai_ban_ghi VARCHAR(40)`, `id_ban_ghi_goc BIGINT NOT NULL`, `kieu ENUM('SUA_NOI_DUNG','HUY_GHI_NHAN')`, `noi_dung_dung JSON NULL` – "`NOT NULL` khi `SUA_NOI_DUNG` (`CHECK`)", `ly_do VARCHAR(2000) NOT NULL CHECK (CHAR_LENGTH(TRIM(ly_do)) > 0)`, `cach_tao ENUM('A','B','C')`, `yeu_cau_phe_duyet_id BIGINT NULL` – "`NOT NULL` khi `cach_tao='C'` (`CHECK`)", `so_thu_tu INT`, `UNIQUE (loai_ban_ghi, id_ban_ghi_goc, so_thu_tu)`), trigger chỉ thêm; bảng kỹ thuật `chuoi_dinh_chinh` (`so_ban`, `da_huy`, `phien_ban`); view `v_dinh_chinh_moi_nhat`, `v_ban_ghi_da_huy` (data-model mục 4)
- [x] T054 [P] [US2] Tạo entity `BE/administration/dinhchinh/internal/DinhChinh.java` (`@NhomDuLieu(GHI_NHAN)`, repository `ChiThemRepository`) và `ChuoiDinhChinh.java`
- [x] T055 [P] [US2] Tạo `BE/administration/dinhchinh/api/DinhChinhApi.java` (`taoDinhChinh`, `hienHanh`, `chuoi`), SPI `DinhChinhDuocProvider` (`loaiBanGhi`, `daXacNhan`, `nguoiGhiGoc`, `tangKhuVuc`, `coQuyenGhiNhan`, `kiemTraNoiDung`, `choPhep`, `sauKhiDinhChinh`) và sự kiện `DaDinhChinh` theo contracts/module-interfaces.md mục 1.6
- [x] T056 [US2] Cài `BE/administration/dinhchinh/internal/ChonCachDinhChinh.java` theo bảng quyết định data-model mục 4, dùng `PhamViApi.nguoiPhuTrachCa`, `truongTangDuocGiao` (FR-026)
- [x] T057 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [US2] Cài `BE/administration/dinhchinh/internal/DinhChinhService.java`: kiểm `provider.daXacNhan`, khóa `chuoi_dinh_chinh` theo `phien_ban`, cấp `so_thu_tu = so_ban + 1`, ghi nhật ký `DINH_CHINH_THEM` cùng transaction, gọi `sauKhiDinhChinh`, phát `DaDinhChinh`; cách C lập và gửi duyệt yêu cầu `M15.DINH_CHINH` qua `YeuCauPheDuyetApi` (phụ thuộc T090–T092) (FR-023 → FR-030)
- [x] T058 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [US2] Cài handler `BE/administration/dinhchinh/internal/DinhChinhYeuCauHandler.java` cho loại `M15.DINH_CHINH`: người duyệt Quản lý viện; áp dụng thì thêm `dinh_chinh` với `cach_tao='C'` và `yeu_cau_phe_duyet_id` (FR-026 c; phụ thuộc T090–T092)
- [x] T059 [US2] Tạo controller `BE/administration/dinhchinh/web/DinhChinhController.java`: `GET /dinh-chinh/{loaiBanGhi}/{idBanGhiGoc}` (chuỗi, `daDinhChinh`, giá trị hiện hành) và `POST` (201 cho A/B, 202 kèm yêu cầu cho C) theo contracts/api-000.yaml
- [x] T060 [US2] Cài provider mẫu `BT/administration/mau/GhiNhanMauProvider.java` cho `M15.GHI_NHAN_MAU` để chạy T049–T052 và quickstart K14, K16, K17
- [x] T106 *(2026-11-13: chủ dự án (A) nhận tự chạy phần demo, nghiệm thu còn lại của task này bằng demo tay, đánh dấu theo yêu cầu của A; phiên đánh dấu không chạy demo)* *(2026-10-27: 002 đã xong các task được chờ và dữ liệu demo T079a; còn chạy ở profile `demo` và đo SC-007)* *(2026-10-19: xong component và test Vitest; phần dùng ở profile `demo` và đo SC-007 chờ 002: T022, T023, T032, T044, T052, T054 và dữ liệu demo T079a)* [P] [US2] Tạo component web dùng chung `frontend/src/chung/dinh-chinh/` (đường dẫn thật `frontend/src/common/correction/`, R-03): nhãn "Đã đính chính", danh sách các lần đính chính, form đính chính (lý do bắt buộc; cách C hiện "đã gửi duyệt") theo `GET/POST /dinh-chinh/…`; test `DinhChinh.test.jsx` (thành `CorrectionSheet.test.jsx`); dùng cho bản ghi mẫu `M15.GHI_NHAN_MAU` ở profile `demo` để đo SC-007 (FR-028, SC-007). Điều kiện xong phần còn lại: profile `demo` có người dùng hiện tại và quyền (bản thật của 002, hoặc bản giả cho `demo` được chủ dự án duyệt) và provider `M15.SAMPLE_RECORD` nạp ở `demo`; có màn hiện bản ghi mẫu gắn `CorrectionBadge`, `CorrectionHistorySheet`; chạy được tạo đính chính đầu-cuối; đo SC-007 ở T103

**Checkpoint**: Đính chính chạy được trên bản ghi mẫu; module khác chỉ cần cài provider.

---

## Phase 5: User Story 3 – Mọi thay đổi quan trọng đều truy vết được qua nhật ký (Priority: P1)

**Goal**: Tra cứu nhật ký theo đối tượng, người, thời gian; che trường theo quyền; lưu giữ và loại bỏ theo chuỗi (FR-042 → FR-051a, BR-M15-11 → 13).

**Independent Test**: Sau một thay đổi nhóm 1/2/3, một lần đổi tham số, một lần đính chính, tra nhật ký theo đối tượng, người, khoảng thời gian và kiểm đủ trường mục 19.4 (quickstart K18, K19).

### Tests cho User Story 3

- [x] T061 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US3] Test `BT/administration/nhatky/NhatKyDayDuIT.java`: proxy đếm câu lệnh xác nhận mỗi lệnh thay đổi nhóm 2, 3 có đúng một `INSERT nhat_ky` cùng transaction (SC-001, DBR-23)
- [x] T062 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US3] Test `BT/administration/nhatky/NhatKyCheTruongIT.java`: Hành chính xem nhật ký hồ sơ mẫu có đổi `diaChi` và `diUng` → `diaChi` hiện giá trị, `diUng` hiện `{"daThayDoi": true}`, `lyDo` `null` và `lyDoBiAn = true`; thiếu `PhanLoaiTruongProvider` thì chỉ Quản lý viện xem (US3 #8, BR-M15-11, FR-049)
- [x] T063 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US3] Test `BT/administration/nhatky/NhatKyPhamViIT.java`: người ngoài phạm vi không thấy nhật ký đối tượng; người thân (AC-10) và người cao tuổi (AC-16, Phụ lục 27 cột NCT "—") bị chặn khỏi nhật ký (FR-049, NFR-08)
- [x] T064 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US3] Test `BT/administration/nhatky/NhatKyNgoaiTuyenIT.java`: bản ghi đồng bộ ngoại tuyến lưu cả `thoi_diem` máy chủ và `thoi_diem_thiet_bi` (US3 #12, DBR-25)
- [x] T065 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US3] Test `BT/administration/nhatky/NhatKyXuatBaoCaoIT.java`: lần xuất báo cáo ghi `XUAT_BAO_CAO` với `truoc`/`sau` rỗng và bộ lọc trong `chi_tiet` (US3 #11, FR-043a)
- [x] T066 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US3] Test `BT/administration/luutru/LoaiBoDuLieuIT.java` (đồng hồ giả lập): chỉ xóa chuỗi đã hết hạn toàn bộ; chuỗi còn phần tử chưa hết hạn được giữ; mỗi chuỗi một transaction; dừng giữa chừng vẫn ghi bản tóm tắt với số đếm thực tế, `khong_loai_bo = true`; `eldercare_app` xóa thì bị trigger chặn (US3 #4, #5; BR-M15-12, BR-M15-13; FR-050, FR-051, FR-051a)

### Implementation cho User Story 3

- [x] T067 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US3] Tạo SPI `BE/administration/nhatky/api/PhanLoaiTruongProvider.java` (`loaiDoiTuong()`, `phanLoaiTruong()`; trường không khai báo → `CONG_KHAI_NOI_BO`) (contracts mục 1.3)
- [x] T068 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [US3] Cài `BE/administration/nhatky/internal/NhatKyQueryService.java`: lọc theo đối tượng, người, hành động, khoảng thời gian, `tuDuyet`; phân trang theo khóa trên chỉ mục `(doi_tuong_loai, doi_tuong_id, thoi_diem)`; che trường và che `lyDo` bằng `PhanLoaiTruongProvider` + `QuyenXemTruongApi` (FR-049, BR-M15-11, SC-006)
- [x] T069 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [US3] Tạo controller `BE/administration/nhatky/web/NhatKyController.java` cho `GET /nhat-ky` và `GET /nhat-ky/doi-tuong/{doiTuongLoai}/{doiTuongId}` theo contracts/api-000.yaml
- [x] T070 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US3] Tạo SPI `BE/administration/luutru/api/LuuTruProvider.java` (`loaiDuLieu`, `loaiHan` `THEO_HO_SO`/`KHONG_GAN_HO_SO`/`DAI_HON(MaThamSo)`, `ungVienHetHan`, `thamChieuToi`, `xoa`) (contracts mục 1.7)
- [x] T071 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [US3] Cài job `BE/administration/luutru/lich/LoaiBoDuLieuHetHan.java` chạy hằng tháng bằng datasource `eldercare_luu_tru`: tính ứng viên theo CFG-M15-03, CFG-M15-04 đọc lúc chạy, dựng chuỗi (gốc, đính chính, nhật ký, bản ghi tham chiếu), loại chuỗi còn phần tử chưa hết hạn, xóa từng chuỗi một transaction, ghi tóm tắt `LOAI_BO_DU_LIEU_HET_HAN` bằng `ghiNgoaiTransaction` (R-11)
- [x] T072 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US3] Cài `LuuTruProvider` cho `nhat_ky`, `dinh_chinh`, `yeu_cau_phe_duyet` trong `BE/administration/luutru/internal/` (nhật ký gắn hồ sơ theo `nguoi_cao_tuoi_id`, FR-050). Điều kiện xong: có đủ ba provider; provider `yeu_cau_phe_duyet` (gồm tham chiếu tới `ket_qua_ap_dung`, FR-051a) làm khi bảng của T089 đã có, kèm trường hợp test trong `LoaiBoDuLieuIT` (T066)
- [x] T073 [P] [US3] Tạo màn tra nhật ký `frontend/src/tinh-nang/nhat-ky/NhatKyBang.jsx` (đường dẫn thật `frontend/src/features/audit-log/AuditLogTable.jsx`, R-03) (lọc đối tượng, người, thời gian; hiển thị "đã thay đổi" cho trường bị che; ngày dd/MM/yyyy) và test `frontend/src/tinh-nang/nhat-ky/NhatKyBang.test.jsx` (NFR-10, NFR-11)

**Checkpoint**: Nhật ký tra cứu, che trường và loại bỏ dữ liệu hoạt động.

---

## Phase 6: User Story 4 – Quản lý viện thay đổi tham số cấu hình (Priority: P2)

**Goal**: Đổi giá trị tham số có lý do, có hiệu lực ngay sau commit, lưu lịch sử, tra giá trị quá khứ, khôi phục mặc định (FR-011 → FR-022, BR-M15-04, DBR-24).

**Independent Test**: Đổi CFG-M05-01 hoặc CFG-M15-05, kích hoạt quy tắc trước và sau khi đổi, tra lịch sử và giá trị tại thời điểm quá khứ (quickstart K1–K5).

### Tests cho User Story 4

- [x] T074 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US4] Test đơn vị `BT/administration/thamso/KiemTraThamSoTest.java`: kiểm `kieu`, `rang_buoc`, tham chiếu chéo CFG-M15-06 > CFG-M15-05 (đổi mã nào cũng kiểm mã kia) → 422 `GIA_TRI_KHONG_HOP_LE` (FR-015)
- [x] T075 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US4] Test `BT/administration/thamso/ThamSoIT.java`: đổi giá trị → `tham_so.gia_tri_hien_hanh` bằng dòng lịch sử mới nhất; nhật ký `THAM_SO_DOI` có trước/sau; `If-Match` cũ → 412 kèm `giaTriHienHanh`; khôi phục mặc định có `la_khoi_phuc_mac_dinh` (US4 #1–3, #9; DBR-24, FR-020, FR-021)
- [x] T076 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US4] Test `BT/administration/thamso/ThamSoQuyenIT.java`: chỉ AC-01 đổi được; Điều dưỡng → 403 (US4 #6, BR-M15-04)
- [x] T077 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US4] Test `BT/administration/thamso/ThamSoBoDemSauCommitIT.java`: quy tắc chạy ngay sau commit dùng giá trị mới, không khởi động lại (SC-004, FR-016)
- [x] T078 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US4] Test `BT/administration/thamso/ThamSoTaiThoiDiemIT.java` và `ThamSoBangIT.java`: `docTaiThoiDiem` trả giá trị đúng thời điểm quá khứ; tham số dạng `BANG` đổi một dòng ghi đủ nội dung trước/sau (US4 #8, SC-005, FR-019, FR-022)

### Implementation cho User Story 4

- [x] T079 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [US4] Cài `BE/administration/thamso/internal/KiemTraThamSo.java` và lệnh `doiGiaTri` trong `ThamSoService.java`: `UPDATE tham_so … WHERE ma=? AND phien_ban=?` → 0 dòng thì 412; `INSERT lich_su_tham_so`; `INSERT nhat_ky` cùng transaction; khóa quyền `THAM_SO_DOI` qua `QuyenApi`; phát `ThamSoDaDoi` và xóa bộ đệm ở pha `AFTER_COMMIT` (FR-014 → FR-018, FR-020, FR-021)
- [x] T080 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [US4] Tạo controller `BE/administration/thamso/web/ThamSoController.java` cho `GET /tham-so`, `GET /tham-so/{ma}` (ETag), `POST /tham-so/{ma}/doi-gia-tri`, `GET /tham-so/{ma}/lich-su?taiThoiDiem=` theo contracts/api-000.yaml; không có API tạo hay xóa mã (FR-011)
- [x] T081 *(2026-10-19: đường dẫn thật `frontend/src/features/parameters/` (`ParameterList.jsx`, `ParameterForm.jsx`, `ParameterHistory.jsx`, `TableValueEditor.jsx`), gắn ở tab Tham số của `features/admin/AdminPage.jsx`, R-03; 17 test Vitest)* [P] [US4] Tạo màn `frontend/src/tinh-nang/tham-so/ThamSoDanhSach.jsx`, `ThamSoForm.jsx` (lý do bắt buộc; 412 hiện giá trị mới), `ThamSoLichSu.jsx`, và test `frontend/src/tinh-nang/tham-so/ThamSoForm.test.jsx`

**Checkpoint**: Tham số đổi được qua màn hình, có hiệu lực ngay.

---

## Phase 7: User Story 5 – Yêu cầu phê duyệt dùng chung (Priority: P2)

**Goal**: Vòng đời Nháp → Chờ duyệt → Đã duyệt → Đã áp dụng / Áp dụng không thành / Từ chối / Hủy; áp dụng đúng một lần; nhắc và báo Quản lý viện; SPI cho module (FR-031 → FR-041, BR-M15-08 → 10).

**Independent Test**: Dùng loại mẫu `M15.MAU` đi hết các nhánh; chạy job áp dụng lặp lại không tạo tác động lần hai (quickstart K6–K13).

### Tests cho User Story 5

- [x] T082 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US5] Test đơn vị `BT/administration/pheduyet/BangChuyenTrangThaiTest.java`: mọi cặp (trạng thái, lệnh) của bảng chuyển data-model mục 3, gồm chuyển bị cấm; `huy` thiếu `lyDo` bị từ chối (BR-M15-08; tên test `YeuCauHuyTest` gộp ở đây)
- [x] T083 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US5] Test `BT/administration/pheduyet/YeuCauVongDoiIT.java`: US5 #1–6 – lập, sửa nháp có lý do, gửi duyệt khóa nội dung, duyệt, từ chối bắt buộc ý kiến, hủy (FR-031 → FR-036)
- [x] T084 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US5] Test `BT/administration/pheduyet/ApDungMotLanIT.java`: chạy job áp dụng 3 lần → đúng 1 dòng `ket_qua_ap_dung` (US5 #7, #11, SC-003, FR-037)
- [x] T085 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US5] Test `BT/administration/pheduyet/ApDungBuIT.java`: Bộ lập lịch gián đoạn qua ngày hiệu lực → áp dụng theo thứ tự `(ngay_hieu_luc_thuc_te, thoi_diem_quyet_dinh)`, `apDungBu = true` (US5 #9, BR-M15-10, FR-037a)
- [x] T086 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US5] Test `BT/administration/pheduyet/ApDungLoiIT.java`: điều kiện không thỏa → `AP_DUNG_KHONG_THANH` và sự kiện báo người duyệt, người yêu cầu; lỗi khi áp dụng → vẫn `DA_DUYET`, nhật ký `YC_AP_DUNG_LOI` ghi transaction riêng, lần sau áp dụng được (US5 #8, #10; FR-037b, FR-038)
- [x] T087 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US5] Test `BT/administration/pheduyet/NhacYeuCauIT.java` (đồng hồ giả lập): quá CFG-M15-05 → `YeuCauCanNhacNguoiDuyet` một lần; quá CFG-M15-06 → `YeuCauCanBaoQuanLyVien`; không còn người duyệt → báo Quản lý viện ngay; không tự hủy; danh sách người duyệt trong sự kiện đã lọc theo `gioiHanVaiTroDuyet` (bổ sung theo plan 004) (US5 #4, BR-M15-09, FR-031a)
- [x] T088 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US5] Test `BT/administration/pheduyet/QuyetDinhDongThoiIT.java` và `TuDuyetIT.java`: hai quyết định cùng `If-Match` → một 200, một 409 `DA_DUOC_XU_LY`; tự duyệt thiếu ý kiến bị từ chối, có ý kiến thì 200 và nhật ký có `tuDuyet`; handler `choTuDuyet()=false` chặn tự duyệt (US5 #12, #13; FR-035, FR-040)
- [x] T105 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US5] Test `BT/administration/pheduyet/GioiHanVaiTroDuyetIT.java` với handler mẫu bật `gioiHanVaiTroDuyet = {QUAN_LY_VIEN}`: tài khoản có `quyenDuyet()` nhưng không có vai trò trong tập bị 403 khi Duyệt, Từ chối và tự duyệt, `lenhDuocPhep` không có `duyet`, `tu-choi`; danh sách người duyệt của `YeuCauDaGuiDuyet`, `YeuCauCanNhacNguoiDuyet` không có tài khoản đó; khi chỉ còn tài khoản đó thì `conNguoiDuyet = false` và báo Quản lý viện (BR-M15-09); người duyệt đều là Quản lý viện thì quá CFG-M15-06 không phát `YeuCauCanBaoQuanLyVien` (FR-031a); tắt giới hạn thì hành vi như cũ; giới hạn tính lại ở mỗi lần xét (bổ sung theo plan 004, Q-338; FR-034, FR-034a, FR-035, FR-031a)

### Implementation cho User Story 5

- [x] T089 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [US5] Tạo `MIG/V000_07__yeu_cau_phe_duyet.sql`: bảng `yeu_cau_phe_duyet` theo data-model mục 3 (`ma_hien_thi VARCHAR(20) UNIQUE`, `loai VARCHAR(40)`, `trang_thai VARCHAR(30)`, `noi_dung JSON`, `ly_do VARCHAR(2000) NOT NULL`, `ngay_hieu_luc_mong_muon DATE`, `ngay_hieu_luc_thuc_te DATE NULL`, `thoi_diem_gui_duyet`, `nguoi_quyet_dinh_id`, `thoi_diem_quyet_dinh`, `y_kien_quyet_dinh`, `tu_duyet BOOLEAN`, `ly_do_ket_thuc VARCHAR(2000) NULL`, `thoi_diem_ap_dung`, `ap_dung_bu BOOLEAN`, `da_nhac_luc`, `da_bao_qlv_luc`, `phien_ban INT`; bốn chỉ mục ở data-model) và `ket_qua_ap_dung` (khóa chính = `yeu_cau_phe_duyet_id`, `ket_qua_loai`, `ket_qua_id`, `thoi_diem`; trigger chỉ thêm)
- [x] T090 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US5] Tạo `BE/administration/pheduyet/api/YeuCauPheDuyetApi.java` (`lap`, `xem`, `ketQuaCua`, `chuyenMoRong`, `dongDoTrangThaiCuoi`), SPI `LoaiYeuCauHandler` (đủ phương thức mặc định `choTuDuyet`, `thamSoNhacRieng`, `chuyenMoRong`, `kiemTraKhiDuyet`, `khiDuyet`, `gioiHanVaiTroDuyet` (bổ sung theo plan 004)), `NhacQuaHan.kiemTra(...)` và các sự kiện `YeuCauDaLap`, `YeuCauDaGuiDuyet`, `YeuCauCanNhacNguoiDuyet`, `YeuCauCanBaoQuanLyVien`, `YeuCauDaQuyetDinh`, `YeuCauDaApDung`, `YeuCauApDungKhongThanh`, `YeuCauDaHuy` (cài `CoYeuCauThongBao`) theo contracts/module-interfaces.md mục 1.5
- [x] T091 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [US5] Cài máy trạng thái `BE/administration/pheduyet/internal/BangChuyenYeuCau.java` gồm bảng chuyển chung và cơ chế `BangChuyenMoRong` (chỗ cho `DUOC_THAY_THE` của 004 và các trạng thái của 015) không bỏ kiểm tra chung (lý do, nhật ký, khóa lạc quan, quyền tại lúc quyết định)
- [x] T092 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [US5] Cài `BE/administration/pheduyet/internal/YeuCauPheDuyetService.java`: lập, sửa nháp, gửi duyệt, duyệt (quyền, phạm vi và `gioiHanVaiTroDuyet` xét tại lúc quyết định, áp cho cả Từ chối và tự duyệt; `kiemTraKhiDuyet`, `khiDuyet` MANDATORY, `ngay_hieu_luc_thuc_te = max(mong muốn, ngày duyệt)`, ≤ hôm nay thì áp dụng ngay ở transaction riêng sau commit), từ chối, hủy, `dongDoTrangThaiCuoi`, `chuyenMoRong`; mỗi lệnh ghi nhật ký `YC_*` (FR-031 → FR-041)
- [x] T093 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [US5] Cài job `BE/administration/pheduyet/lich/ApDungYeuCauDenHan.java` (mỗi phút, sửa 2026-12-14 từ 15 phút, lý do ở plan; và lúc khởi động; ShedLock): lấy `DA_DUYET` đến hạn theo thứ tự `(ngay_hieu_luc_thuc_te, thoi_diem_quyet_dinh)`, mỗi yêu cầu một transaction, `INSERT ket_qua_ap_dung` chống áp dụng hai lần, `canCu` có `lanChayLichId` (BR-M15-10, FR-037, FR-037a, FR-037b)
- [x] T094 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [US5] Cài job `BE/administration/pheduyet/lich/NhacYeuCauChoDuyet.java` và `BE/administration/pheduyet/internal/NhacQuaHanImpl.java`: mốc CFG-M15-05, CFG-M15-06 (hoặc `thamSoNhacRieng()`); danh sách người duyệt, `conNguoiDuyet` và điều kiện "người duyệt không phải Quản lý viện" của mốc CFG-M15-06 tính theo contracts mục 1.5 "Danh sách người duyệt" (lọc `gioiHanVaiTroDuyet`); đặt `da_nhac_luc`, `da_bao_qlv_luc`, ghi `YC_NHAC`, `YC_BAO_QLV` có căn cứ CFG (BR-M15-09, FR-031a)
- [x] T095 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [US5] Tạo controller `BE/administration/pheduyet/web/YeuCauPheDuyetController.java`: `POST/GET /yeu-cau-phe-duyet`, `GET /yeu-cau-phe-duyet/{id}` (kèm `lenhDuocPhep`, tính cùng điều kiện quyền, phạm vi, `gioiHanVaiTroDuyet` như lệnh), `POST …/{id}/sua-noi-dung`, `…/gui-duyet`, `…/duyet`, `…/tu-choi`, `…/huy` với `If-Match` theo contracts/api-000.yaml
- [x] T096 *(2026-10-19: `./mvnw verify` qua trên JDK 25, MySQL 8.0.45, máy chủ dự án)* [P] [US5] Cài handler mẫu `BT/administration/mau/YeuCauMauHandler.java` cho `M15.MAU` (bật/tắt "điều kiện không thỏa", "lỗi khi áp dụng", "giới hạn vai trò duyệt") dùng cho T083–T088, T105 và quickstart K6–K13, K21
- [x] T097 *(2026-10-19: đường dẫn thật `frontend/src/features/approval-requests/` (`ApprovalInbox.jsx`, `ApprovalRequestDetail.jsx`), R-03; mục menu "Yêu cầu phê duyệt"; 10 test Vitest; nút sửa nội dung nháp chờ module có loại yêu cầu lập từ web, plan ghi chú T081, T097)* [P] [US5] Tạo hộp duyệt web `frontend/src/tinh-nang/yeu-cau-phe-duyet/HopDuyet.jsx`, `ChiTietYeuCau.jsx` (nút theo `lenhDuocPhep`, ý kiến bắt buộc khi từ chối hoặc tự duyệt, xử lý 409/412) và test `HopDuyet.test.jsx`
- [x] T098 *(2026-11-01: `mobile/lib/staff/approval_requests/` (`ApprovalInboxScreen`, `ApprovalRequestScreen`), mục "Phê duyệt" của `StaffRoot`; 18 test widget; bố cục chủ dự án xem ảnh render 2026-11-01; chưa kiểm trên máy ảo)* [P] [US5] Tạo hộp duyệt app nhân viên `mobile/lib/nhan-vien/yeu-cau-phe-duyet/hop_duyet.dart` (chỉ trực tuyến, R-13) và test `mobile/test/nhan-vien/hop_duyet_test.dart`

**Checkpoint**: Mọi user story của 000 chạy độc lập; module khác đăng ký handler và provider.

---

## Phase 8: Polish & Cross-Cutting

- [x] T099 *(2026-10-19: `frontend/src/common/problem.js` (`problemOf`), `ProblemAlert.jsx`, `formatDate` trong `dateTime.js`; form đính chính dùng lại; 11 test Vitest)* [P] Xử lý chung trên web `frontend/src/chung/loi.js`: hiển thị Problem Details, `dieuKienChuaThoa[]`, 412 hiện giá trị mới; định dạng ngày dd/MM/yyyy, giao diện tiếng Việt (NFR-11)
- [x] T100 [P] Hàng đợi ngoại tuyến dùng chung `mobile/lib/chung/ngoai_tuyen/hang_doi.dart` (drift): phong bì `Idempotency-Key`, `thoiDiemThietBi`, nhận `KetQuaDongBo`; chi tiết quy tắc ở plan 002, 005 (R-13) *(2026-10-27: `mobile/lib/common/offline/offline_database.dart` (drift, bảng `QueuedRecords`, mã sinh `offline_database.g.dart`), `offline_queue.dart` (`enqueue`, `unsynced`, `synced`, `sync`); `ApiClient.lastConnectedAt`; mỗi bản ghi giữ lần kết nối cuối đã biết lúc ghi, đồng bộ gửi giá trị nhỏ nhất (backend lấy giá trị nhỏ hơn với `device.last_connected_at`). Thêm `drift_flutter`, `drift_dev`, `build_runner` (cùng bộ drift đã duyệt). Test `test/common/offline/offline_queue_test.dart`)*
- [x] T101 *(2026-10-19: `backend/tools/data-generator/` (thủ tục SQL `generate_audit_log`); chạy thử 75 000 dòng trên cloud, chưa sinh đủ 22 triệu dòng, việc đo SC-006 thuộc T103)* [P] Công cụ sinh dữ liệu quy mô NFR-01 với 1 năm nhật ký (~22 triệu dòng) `backend/tools/sinh-du-lieu/` để đo SC-006 (quickstart mục 5)
- [x] T102 *(2026-10-19: `backend/docs/operations.md`; thiếu lệnh chạy tay job loại bỏ ở `prod`, báo lại ở plan)* Viết quy trình vận hành `backend/docs/van-hanh.md`: sao lưu hằng ngày giữ 30 ngày, bản khôi phục không làm sống lại dữ liệu đã loại bỏ, bảo trì ngoài khung giao ca (NFR-05, NFR-06)
- [x] T103 *(2026-11-13: chủ dự án (A) nhận tự nghiệm thu kịch bản quickstart và đo SC bằng demo tay, đánh dấu theo yêu cầu của A; phần test tự động theo `clean verify`, `npm test`, `flutter test` ngày 2026-11-12 trên `impl/acceptance-2026-11-12`, ghi ở docs/progress.md)* *(2026-11-01: K1–K21 chạy bằng `backend/tools/quickstart-000/` với `QuickstartDemoApplication` (`spring-boot:test-run`, chủ dự án chọn): 22/22 kiểm tra đạt sau khi sửa câu chữ K18 theo quyền thật (chủ dự án chọn); còn đo SC-006, SC-007 bằng người dùng)* *(2026-10-27: hết chờ 002; còn chạy quickstart mục 3 ở `demo` và đo SC)* Chạy `./mvnw verify` và toàn bộ quickstart.md mục 3 (K1–K21) ở profile `demo`; đo SC-006, SC-007 theo quickstart mục 5 (SC-007 đo trên T106)
- [x] T107 *(bổ sung 2026-10-29, Q-392, Q-393)* Tham số CFG-M08-08, CFG-M08-09 (kho nguyên liệu bỏ) và CFG-M07-06, CFG-M07-07 (mốc nhắc thuốc gia đình gửi bỏ): **giữ** dòng ở `parameter`, `parameter_history` và hằng ở `ParameterCode`, không gỡ, vì `parameter_history` chỉ thêm (trigger chặn xóa, khóa ngoại `RESTRICT`) và Phụ lục 25 giữ mã đánh dấu bỏ (`ParameterCodeTest` so enum với Phụ lục 25). Không mã nào còn đọc bốn tham số này; ghi chú bỏ ở Javadoc của `ParameterCode`
- [x] T108 *(2026-10-30: phần 2 xong trên nhánh `impl/000-shared-tables-2`: `@DataGroup(MULTIPLE)` và test, `LegacyRecordTypeSource`, `RecordTypeAliases` cho đính chính, nhật ký, lưu giữ (`LegacyRecordTypeIT`, `LegacyAuditLogTypeIT`), `SharedRowRetention` trong job loại bỏ (`ExpiredDataPurgeIT`, `SharedRowRetentionIT`), `SchedulerRuns` ghi `jobs.log` và `V000_11` bỏ `scheduler_run` (`Basis.schedulerRunId` thành UUID), `V000_12` kết quả áp dụng thành cột của `approval_request` kèm khóa theo dòng (`ApplyOnceIT`); `correction_chain` giữ bảng riêng, lý do ở plan)* *(2026-10-30: phần 1 xong trên nhánh `impl/000-shared-tables`: `V000_10` bảy bảng, trigger, quyền; `administration.shared` năm API (`CatalogApi` từ chối xóa mục của loại `notDeletable()`, FR-002); `ReminderMarkers`, `TechnicalLocks`; bản giả `support/fake/shared/`; test hợp đồng trên bản thật và bản giả, `SharedTablesIT`, `SharedKindArchTest`, `RecordGroupTriggerIT` kiểm bảng có `locked_at`. Còn phần 2: `application_result` thành cột, chuỗi đính chính, `scheduler_run` ra file log, job loại bỏ với bảng chung, `LegacyRecordTypeSource`, `@DataGroup` nhiều nhóm)* *(bổ sung 2026-10-29, research R-15 bản 2, constitution XII 3.2.0)* Bảng dùng chung sau gộp (data-model mục 8): migration `V000_10` tạo `danh_muc_chung`, `lich_su_chung`, `su_kien_chung`, `ho_so_chung`, `trang_thai_nct`, `moc_da_nhac`, `khoa_ky_thuat` kèm trigger (khóa theo dòng `khoa_luc`), quyền `eldercare_app`; phần `administration.shared` với `CatalogApi`, `StatusHistoryApi`, `RecordEventApi`, `SimpleRecordApi`, `ResidentModuleStateApi` ở `api` (kiểm JSON Schema theo `loai`, chỉ cho module ghi dòng của mình; `M15PartBoundaryArchTest` nhận phần mới); `ReminderMarkers`, `TechnicalLocks` ở `common`; `ket_qua_ap_dung` thành cột của `yeu_cau_phe_duyet`; `chuoi_dinh_chinh` thành cột gốc của `dinh_chinh` nếu không phá `v_latest_correction`; `lan_chay_lich` ra file `logs/jobs.log` (mã lần chạy UUID trong MDC và `can_cu.lanChayLichId`); job loại bỏ dữ liệu xóa dòng bảng chung theo chuỗi bản ghi (R-11); `RecordGroupTriggerIT` kiểm mọi bảng có `khoa_luc` có trigger theo dòng. Test: khóa theo dòng chặn UPDATE, DELETE dòng đã khóa kể cả tài khoản quản trị, `khoa_mo`, `khoa_duy_nhat`, `ten_hieu_luc` theo loại, `ExpiredDataPurgeIT` với bảng chung, FR-045 với mã lần chạy (nhật ký Bộ lập lịch tự đủ căn cứ, R-15 mục 4). *(Bổ sung sau /speckit-analyze)* `@NhomDuLieu(NHIEU_NHOM)` và sửa `NhomDuLieuArchTest`, `NhomGhiNhanCoTriggerIT` theo R-05; `CatalogApi` từ chối xóa mục của loại `xoaDuoc = false` (test 409, FR-002); ánh xạ `loaiBanGhi` và `doi_tuong_loai` cũ sang loại mới (R-15 mục 5) đặt ở `administration.correction`, `administration.auditlog`, module khai báo bảng ánh xạ qua SPI `LegacyRecordTypeSource`, test đọc lịch sử đính chính, nhật ký của bản ghi đã chuyển
- [x] T104 *(2026-10-19: bảng data-model mục 7 đã đổi sang tên lớp test thật; rà 58 FR: 55 có test; chủ dự án quyết thêm test cho FR-004 (`VersionedAttributeIT`, kèm `EffectiveVersioning.addVersionFrom`), FR-010a (`SchedulerScopeArchTest`), FR-017 (`ParameterChangeNoRecalculationIT`), qua trên cloud và `./mvnw verify` trên JDK 25 ở máy chủ dự án: 53 test đơn vị, 142 test tích hợp)* Rà truy vết: mỗi BR-M15-03, 04, 06 → 13 và DBR-23, 24, 25 có test theo bảng data-model mục 7; cập nhật bảng nếu tên lớp test đổi; FR chung đã làm trong các task khác mà task chưa ghi số (quyền, nhật ký, thông báo, bảng giao tiếp, số liệu cung cấp…): FR-010a — mỗi FR có task hoặc test tương ứng (constitution XV)

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: không phụ thuộc
- **Foundational (Phase 2)**: sau Setup; chặn mọi user story của 000 và mọi feature khác
- **US1 (Phase 3)**: sau Phase 2
- **US2 (Phase 4)**: sau Phase 2 và US1 (dùng mẫu nhóm 3, T045, T048); cách C (T057, T058) cần T090–T092 của US5
- **US3 (Phase 5)**: sau Phase 2; test đầy đủ cần dữ liệu do US1, US2, US4 sinh; T072 phần `yeu_cau_phe_duyet` cần T089 (US5)
- **US4 (Phase 6)**: sau Phase 2 (bảng và đọc tham số đã có ở T029–T032)
- **US5 (Phase 7)**: sau Phase 2 và US4 cho mốc CFG-M15-05/06 đổi được (đọc mặc định thì không cần US4)
- **Polish (Phase 8)**: sau các user story cần thiết
- **T108 (R-15, bổ sung 2026-10-29)**: sau Phase 2, không phụ thuộc T103, T106; chặn mọi task gộp R-15 của 001 → 019 (001 T084, 002 T098, 003 T066, 006 T069, 008 T050, 009 T043) và mọi migration mới dùng bảng chung; làm trước các task Polish còn lại

### Phụ thuộc với feature khác

- 002 thay bản giả T025 bằng bản thật; mọi feature 001–019 dùng `common`, `NhatKyApi`, `ThamSoApi`, `YeuCauPheDuyetApi`, `DinhChinhApi`, `LuuTruProvider`.
- 009 lắng nghe sự kiện của US5; khi 009 chưa có, sự kiện vẫn nằm ở `event_publication`.

### Within Each User Story

- Test viết trước và phải lỗi trước khi cài
- Migration → entity → service → controller → client

### Parallel Opportunities

- Phase 1: T003–T010 song song sau T002
- Phase 2: T011–T014, T015, T017, T018, T021–T023, T025, T033–T038 song song
- Mỗi story: mọi test [P] song song; US3 và US4 làm song song được sau Phase 2

---

## Parallel Example: User Story 5

```text
Task: "T082 BangChuyenTrangThaiTest"
Task: "T083 YeuCauVongDoiIT"
Task: "T084 ApDungMotLanIT"
Task: "T085 ApDungBuIT"
Task: "T087 NhacYeuCauIT"
# sau khi có T089–T092:
Task: "T097 HopDuyet.jsx"
Task: "T098 hop_duyet.dart"
```

---

## Implementation Strategy

### MVP First

1. Phase 1 + Phase 2 (nền cho toàn hệ thống)
2. Phase 3 (US1): khung nhóm dữ liệu
3. **Dừng và kiểm chứng**: K15, K20; `NhomGhiNhanCoTriggerIT` xanh
4. Chuyển sang plan 002 để thay bản giả quyền

### Incremental Delivery

1. Nền + US1 → US3 (nhật ký tra cứu) → US2 (đính chính A/B) → US4 (tham số) → US5 (phê duyệt) → cách C của US2
2. Mỗi bước chạy lại `./mvnw verify` và kịch bản quickstart tương ứng

### Parallel Team Strategy

- Một người làm `common` + nhật ký, một người làm tham số, một người làm phê duyệt sau Phase 2; web và app làm song song khi controller đã có.

---

## Notes

- [P] = khác file, không phụ thuộc task chưa xong
- Mọi task tham chiếu FR/BR để giữ truy vết (constitution XV)
- Không viết cứng mốc nghiệp vụ; đọc `ThamSoApi` (constitution XIII)
- Hai điểm báo lại ở plan (khoảng hợp lệ tham số; BR-M15-07 và FR-016) không chặn task; T031 và T079 theo cách plan đã chọn

## Phase 9: Convergence

*(/speckit-converge 2026-10-30. Việc đã có task đang mở không lặp lại ở đây: T108 bảng chung R-15, T103 và T106 chạy `demo` và đo SC-006, SC-007, T098 và T010b mobile.)*

- [x] T109 [US5] Thêm test cho phần còn thiếu của FR-034a trong `ApproverRoleRestrictionIT` hoặc lớp mới cùng gói: (1) quyết định đã ghi giữ nguyên khi người duyệt sau đó mất quyền duyệt hoặc bị khóa tài khoản (002); (2) người yêu cầu bị khóa hoặc mất quyền tạo: yêu cầu Chờ duyệt vẫn duyệt, từ chối được, yêu cầu Đã duyệt (chờ hiệu lực) vẫn được áp dụng, yêu cầu không tự đổi trạng thái per FR-034a (partial)
- [x] T110 Chuyển record, enum, sự kiện đang ở gốc `api` của `administration.approval`, `auditlog`, `correction`, `parameter` vào `api/dto`, `api/events` (gốc `api` chỉ còn interface, chú thích); với `RetentionDatabase` chọn chỗ hợp lệ hoặc ghi ngoại lệ có lý do trong `LayerArchTest`; xóa các dòng tương ứng khỏi `PENDING_API_ROOT_TYPES`, báo "Đổi api" cho các module đang dùng per plan: research R-02 (contradicts)
- [x] T111 Chuyển câu SQL của `DueRequestApplication`, `PendingRequestReminder` (approval), `AuditLogService`, `AuditLogQueryService` (auditlog), `CorrectionService` (correction), `ParameterService` (parameter) vào lớp `*Store` ở `internal/persistence` của từng phần; ghi nhật ký vẫn trong transaction của lệnh (FR-047); xóa các dòng tương ứng khỏi `PENDING_JDBC_OUTSIDE_PERSISTENCE` per plan: research R-02 (contradicts)

## Phase 10: Convergence

*(/speckit-converge 2026-11-06. Việc đã có task đang mở không lặp lại ở đây: T010b, T103, T106.)*

- [x] T112 *(2026-11-06, lượt hai: VOID đóng theo B (001 T011: `StatusHistoryCorrectionProvider.supports(VOID)=false`, `StatusHistoryCorrectionIT`); tệp có loại chủ sở hữu khác loại bản ghi khai bằng `FilePermissionProvider.recordType()` (ảnh người cao tuổi, giấy tờ bệnh viện, bằng chứng qua đời của M01), `ResidentRetentionIT` đỏ rồi xanh; tham chiếu chéo của module khác cài theo team-plan mục 8)* *(2026-11-06: xong tệp đính kèm, S3 (`AttachedFileRetention`); tham chiếu chéo (`referencing`), BATCH (phân trang) sau khi chủ dự án duyệt đổi SPI, cài cho provider của 000, 009, 012, module khác ở team-plan mục 8; còn VOID chờ B nhắc lại nội dung; plan Phase 10)* Rà và xử lý các điểm B báo 2026-10-27 về administration còn mở ở team-plan mục 8: loại bỏ dữ liệu hết hạn (`ExpiredDataPurge`) chưa xét tệp đính kèm (`common.file`) của bản ghi trong chuỗi và chưa xóa nội dung S3; `VOID` của chuỗi lịch sử trạng thái; tham chiếu chéo giữa module; `BATCH`. Mỗi điểm viết test trước; điểm nào chạm nghiệp vụ thì dừng, báo chủ dự án; xong thì xóa dòng team-plan per FR-050, FR-051a (partial)
  - *(2026-11-16, A, nhánh `impl/dot2-backend-foundation`)* Cài nốt hai hàm cho 11 provider còn thiếu (team-plan mục 8): `referencing` (bản ghi gắn hồ sơ `M01.RESIDENT`) cho 013 `BelongingRetention`, 005 `CareRetention` (loại theo hồ sơ), 003 `M03Retention` (phân bổ), 008 `HandoverRetention` (mục, đánh giá trong JSON), `M09Retention` (phân công chăm sóc `target_type = RESIDENT`), 000 `ApprovalRequestRetention`, 009 `NotificationRequestRetention`; phân trang `(at, id)` cho các provider đó và 001 `ResidentRetention`, `ResidentChildRetention`. Yêu cầu phê duyệt, yêu cầu thông báo gắn người cao tuổi trước đây không bao giờ hết hạn ("chưa có giao diện của 001"): nay hết hạn theo hồ sơ (CFG-M15-03 từ lúc sang trạng thái cuối: 000 qua `ResidencyEndApi`, 009 qua `ResidentApi`); `referencing` chỉ trả bản ghi xóa được (cùng tập ứng viên), nếu không `referencing` sẽ giữ hồ sơ mãi. Không đổi: 007 `ContainmentRetention` (không gắn hồ sơ, đã phân trang), `CatalogRetention` (không có ứng viên). Test: `T112_CareRetentionTest`, `T112_M03RetentionTest`, `T112_HandoverRetentionTest`, `T112_M09RetentionTest`, `T112_ResidentLinkedRetentionIT`.
- [x] T113 *(2026-11-06: không tái hiện được đúng lỗi; sửa gốc chung: `ParameterStore.addHistory` đặt mốc hiệu lực sau dòng mới nhất ít nhất 1 micro giây; test `ParameterChangeIT.DBR_24_clockMovedBack_laterChangeIsStillTheLatestHistoryRow` đỏ rồi xanh; plan Phase 10)* Tìm nguyên nhân `DuplicateKeyException` trên `uq_parameter_history` (CFG-M05-01, `effective_from` trùng tới micro giây) ở `ParameterChangeIT` US4_7, US4_9 (log Phase 8 của C, team-plan mục 8); sửa nếu là lỗi của `ParameterService`, hoặc ghi kết luận vào plan rồi xóa dòng team-plan per US4 (partial)

## Phase 11: Convergence

- [x] T114 Cho lưu giữ yêu cầu phê duyệt nhận trạng thái cuối mở rộng của handler (`RECIPIENT_DECLINED`, `EXPIRED`, `PARTIALLY_APPLIED` của 015) thay danh sách cố định bốn trạng thái ở `ApprovalRequestRetention.FINAL`, và xóa cùng yêu cầu các dòng `simple_record` có cha `M15.APPROVAL_REQUEST` (`M09.SWAP_DETAIL`, `M09.LEAVE_DETAIL`, `M09.OPEN_SHIFT_LOCK`, `M09.LEAVE_DAY`); test viết trước (team-plan mục 8, dòng A (000) của D ngày 2026-11-09) per FR-051, 015 FR-046 (partial)
  - *(2026-11-10, A)* `ApprovalRequestRetention` nhận thêm trạng thái cuối riêng của từng loại từ `RequestTypeHandler.extendedTransitions()` (đích không là nguồn của chuyển riêng nào và không phải `DRAFT`, `PENDING_APPROVAL`, `APPROVED`), chỉ áp cho đúng `type` của yêu cầu: 015 có `RECIPIENT_DECLINED`, `EXPIRED`, `PARTIALLY_APPLIED`, 004 có `SUPERSEDED`. Dòng `simple_record` của 015 đã ghi dưới đối tượng `M15.APPROVAL_REQUEST` nên `SharedRowRetention.deleteFor` xóa cùng yêu cầu, không cần provider riêng của D. Mốc tính hạn giữ công thức cũ (lập, quyết định, áp dụng): chuyển riêng không ghi thời điểm. `ExpiredDataPurgeIT.T_114_…` đỏ rồi xanh; IT lưu giữ 7 lớp, `SolidArchTest`, `LayerArchTest`, `ModuleBoundaryTest` xanh.

## Phase 12: Việc của tôi *(bổ sung 2026-11-29, chủ dự án duyệt; FR-073 → FR-076)*

- [x] T115 [US-F] Test: `WorkItemsIT` (`GET /me/work-items`): Hành chính thấy lượt tiếp nhận còn bước hợp đồng, phân bổ giường; Kế toán thấy bước ghi thu tiền cọc khi hợp đồng Chờ ký chưa đủ cọc, không thấy khi đã đủ; Bác sĩ thấy người cao tuổi chờ đánh giá đầu vào (đối tượng RESIDENT); mọi điều kiện đạt thì Hành chính thấy Hoàn tất tiếp nhận; người thân 403; sắp theo `since`
- [x] T116 [US-F] `common.work`: `WorkItemSource`, record, enum (module-interfaces 1.9); `WorkItemController` gộp, sắp, bỏ qua nguồn lỗi; `ApiContractIT` khớp api-000
- [x] T117 [US-F] `admission` `AdmissionWorkItems` (FR-075) cài `WorkItemSource`, dùng `AdmissionConditionApi.admissionConditions`, trạng thái đặt cọc của hợp đồng, `PermissionApi`
- [x] T118 [US-F] Web (kho Elder_Care_Frontend): `npm run gen:api`; Tổng quan thay thẻ "Cần chú ý" bằng "Việc của tôi" (việc chờ bạn theo luồng, rồi thông báo chưa xem); chỉ tiêu cần chú ý chuyển lên đầu thẻ Tình hình; bấm việc mở màn xử lý (lượt tiếp nhận: Hồ sơ tiếp nhận; người cao tuổi: khung Việc tiếp nhận); bỏ cách tính ở web của khối "Hồ sơ tiếp nhận chờ bạn"; sửa DESIGN.md cùng PR
- [x] T119 [US-F] FR-075a: `ApprovalWorkItems` (yêu cầu Chờ duyệt người dùng được duyệt, cùng `ApproverDirectory.canDecide`); hằng `APPROVAL`, `APPROVAL_REQUEST`, `APPROVE` ở api-000 và `common.work`; `ApprovalWorkItemsIT`
- [x] T120 [US-F] Web: Mở theo bước khi đối tượng là người cao tuổi (giường: khung phân bổ giường; người thân: màn Người thân và quyền; đánh giá: khung Việc tiếp nhận); yêu cầu phê duyệt mở màn Yêu cầu phê duyệt đúng yêu cầu; số đếm "Việc của tôi" trên mục Tổng quan của menu
- [x] T121 [US-F] FR-075b: nguồn việc `SwapWorkItems`, `HandoverWorkItems` (staffing), `ProcurementWorkItems` (billing), `EndingWorkItems` (admission), `RightRequestWorkItems`, `StayWorkItems`, `FeedbackWorkItems` (family), `InventoryWorkItems` (belongings); hằng ở api-000, `common.work`; test đơn vị từng nguồn; web mở màn của từng luồng
- [x] T122 [US-F] App nhân viên (kho Elder_Care_Mobile): khối "Việc của tôi" ở đầu Trang chủ (`lib/staff/my_work/my_work_section.dart`, `GET /me/work-items`), tối đa 5 dòng và Xem tất cả; yêu cầu chờ duyệt mở màn duyệt của app, việc khác ghi "Làm trên web"; test widget
