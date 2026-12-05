---
description: "Danh sách task triển khai feature 012 – Người thân và cổng thông tin gia đình"
---

# Tasks: Người thân và cổng thông tin gia đình (012)

**Input**: Tài liệu thiết kế ở `specs/012-family-portal/` (plan.md, spec.md, research.md F-01 → F-17, data-model.md, contracts/api-012.yaml, contracts/module-interfaces.md, quickstart.md)

**Prerequisites**: 000, 002 đã xong Phase 2 (002 khai báo `QuanHeNguoiThanApi` dạng SPI); 001, 003 → 011 đã có `api` (SPI 012 cài: `NguoiDaiDienPort`, `BanGhiDonPort`, `BanGhiDonBanTruPort`, `ThoiKhoaBieuNguonPort`, `NguoiThanKhanCapPort`, `NguoiThanNhanThongBaoPort`, `LuotOLaiAnPort`; API đọc cho cổng: `KetQuaChamSocCongApi`, `ThuocCongNguoiThanApi`, `SucKhoeCongNguoiThanApi`, `ChiPhiCongNguoiThanApi`, `CheDoAnApi`).

**Tests**: Bắt buộc (constitution XV). Tên lớp test theo quickstart.md mục 4.

**Giai đoạn**: Theo mục "Giai đoạn hiện tại" của CLAUDE.md (constitution IX); task của `mobile/` chỉ làm khi mục đó mở phần mobile, trừ màn mẫu thiết kế.

## Format: `[ID] [P?] [Story] Mô tả`

## Quy ước đường dẫn

- `BE/` = `backend/src/main/java/com/eldercare/backend/`, `BT/` = `backend/src/test/java/com/eldercare/backend/`, `MIG/` = `backend/src/main/resources/db/migration/`
- Module M10: `BE/family/{api,nguoithan,quyen,don,tham,olai,cong,phanhoi,lich}/`
- Web `frontend/src/tinh-nang/nguoi-than/{ho-so,yeu-cau-quyen,don,tham,o-lai,phan-hoi,cong-nguoi-than}/`; app nhân viên `mobile/lib/nhan-vien/nguoi-than/`; app người thân `mobile/lib/nguoi-than/`

---

**Cập nhật 2026-10-22** (plan mục "Cập nhật 2026-10-22"; Q-373, Q-374, Q-377 → Q-379): thêm T073, T074. Không đánh số lại.

**Cập nhật 2026-10-18** (plan mục "Cập nhật 2026-10-18"; Q-347, Q-348, Q-351 → Q-353): sửa T003, T006, T008, T014 → T017, T026, T027, T031, T032, T040; thêm T016a, T016b. Mã task cũ giữ nguyên. Phụ thuộc mới: `NguonYKienApi`, `BanDongYApi.daiDienPhapLuat` (001), `SuCoNguoiThanView` (007 T061a).

## Phase 1: Setup

- [x] T001 Tạo khung gói `BE/family/...` với `package-info.java`; ArchUnit `BT/family/M10ArchTest.java`: gói `..lich..` không lập khoản (Q-306); DTO người thân không có trường nhật ký (research F-01)
- [x] T002 [P] *(Bỏ theo Q-396, 2026-10-29)* Không có bản giả `HoatDongBanTinPort`

---

## Phase 2: Foundational (chặn mọi user story)

**Purpose**: Hồ sơ người thân, quan hệ, quyền có tác dụng, DBR-02, khai báo `family.api`, bản cài `QuanHeNguoiThanApi` (002, 001, 006, 011 cần), khung job.

**⚠️ CRITICAL**: Xong phase này mới làm user story.

- [x] T003 [P] Tạo `BE/family/api/`: `QuyenNguoiThanApi`, `NguoiThanThongKeApi`, sự kiện mục 1.5 (cài `CoYeuCauThongBao`; mỗi yêu cầu tới người thân khai `doiTuongThongTin` theo bảng research F-15, bổ sung 2026-10-18) (contracts mục 1.2 → 1.5) *(2026-11-04: `NguoiThanThongKeApi` và sự kiện chỉ 016 nghe khai cùng US4, US6 khi 016 cần (Q-194); sự kiện thông báo khai cùng lệnh; plan "Ghi chú triển khai")*
- [x] T004 Tạo `MIG/V012_01__nguoi_than.sql`: `nguoi_than_nct` (`nct_id` khóa chính), `nguoi_than` (số giấy tờ `CA_NHAN`; không xóa khi đã có quan hệ), `quan_he_nguoi_than` (`quan_he` `VO_CHONG|CON|CHAU|ANH_CHI_EM|KHAC`; sáu quyền; `trang_thai` `HIEU_LUC|DA_KET_THUC`; cột sinh `khoa_hieu_luc` với `UNIQUE (nguoi_than_id, nct_id, khoa_hieu_luc)`; cột sinh `khoa_lien_he_chinh` `UNIQUE`), `lich_su_quyen` (nhóm 3), `su_kien_m10_da_xu_ly`, `lan_chay_m10` (data-model mục 2, 10) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `nguoi_than_nct` → `trang_thai_nct`; `lich_su_quyen` → `lich_su_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T005 [P] Cài hàm thuần `BE/family/quyen/internal/QuyenCoTacDung.java` (quan hệ + bản đồng ý `BanDongYApi` tại thời điểm xem; DBR-03) và `BE/family/nguoithan/internal/KiemTraDbr02.java` (≥ 1 đại diện, đúng 1 liên hệ chính) với test `BT/family/QuyenCoTacDungTest.java`, `KiemTraDbr02Test.java` (research F-04, F-05)
- [x] T006 Cài bản cài SPI trong `BE/family/nguoithan/internal/`: `QuanHeNguoiThanApi` (`hieuLuc`, `soDienThoaiDaDangKy`, `laNguoiDaiDienHieuLuc`, `thuocNguoiCaoTuoi`, `quyenDangBat`), `DieuKienChuThich` ² (người đại diện), `NguoiDaiDienPort` (004), `NguoiThanNhanThongBaoPort` (009), `NguoiThanKhanCapPort` (`nguoiLienHeChinh`, `nguoiDaiDien`) (007), `QuyenNguoiThanApi` (contracts mục 1.1, 1.2)
- [x] T007 Cài khung job `BE/family/lich/ViecTheoPhutM10.java`, `ViecHangGioM10.java`, `ViecNuaDemM10.java` (ShedLock, chạy bù) và test `BT/family/ChayBuM10IT.java` (research F-17)
- [x] T008 [P] Cài provider: `PhanLoaiTruongProvider` (số giấy tờ → `CA_NHAN`), `LuuTruProvider` (`THEO_HO_SO`), `GanPhamViProvider` (`M10.*` theo người cao tuổi, gồm `M10.MONG_MUON` bổ sung 2026-10-18; `so_giay_to` của mong muốn → `CA_NHAN`), `QuyenTepProvider` (`M10.BANG_CHUNG`, `M10.PHIEU_DANG_KY`, `M10.PHAN_HOI`) *(2026-11-04: cài cho `family_member`, `family_relationship`; provider của đối tượng chưa có bảng cài cùng task tạo bảng, danh sách ở plan "Ghi chú triển khai")*

**Checkpoint**: Quan hệ và quyền sẵn sàng cho 001, 002, 006, 011.

---

## Phase 3: User Story 1 – Hồ sơ người thân, vai trò và quyền theo từng người thân (Priority: P1) 🎯 MVP

**Goal**: Lập hồ sơ, quan hệ, người đại diện, liên hệ chính, thứ tự liên hệ, phiếu đăng ký người thân; DBR-02 dưới khóa; điều kiện `DBR_02` cho Hoàn tất tiếp nhận; kết thúc quan hệ khóa tài khoản qua 002 (FR-001 → FR-012, DBR-02, DBR-03).

**Independent Test**: R, M, N cho A với vai trò, quyền khác nhau; thử bỏ liên hệ chính, bỏ người đại diện cuối cùng, bật xem sức khỏe cho N khi N không có trong bản đồng ý.

### Tests cho User Story 1

- [x] T009 [P] [US1] Test `BT/family/DBR_02_LienHeChinhIT.java`, `FR_008_PhieuDangKyIT.java`, `Q249_ThongBaoDaiDienKhacIT.java`, `FR_075_TrangThaiCuoiIT.java`: ≤ 1 liên hệ chính (`UNIQUE`); bỏ người đại diện cuối bị chặn; kết thúc quan hệ gọi `TaiKhoanApi.xetLaiNguoiThan` cùng transaction, bỏ khỏi danh sách đón, hủy lượt thăm; Hoàn tất tiếp nhận bị chặn khi thiếu `DBR_02` (Q1 → Q7) *(2026-11-04: tên tiếng Anh `DBR_02_PrimaryContactIT`, `FR_008_RegistrationFormIT`, `Q249_OtherRepresentativesNotifiedIT`, `FR_075_FinalStatusIT`, nền `FamilyCommandTestBase`; hủy lượt thăm, yêu cầu chờ khi kết thúc quan hệ và ở trạng thái cuối kiểm cùng US3, US4)*

### Implementation cho User Story 1

- [x] T010 [US1] Tạo bảng `phieu_dang_ky_nguoi_than`, `phieu_dang_ky_dong` (nhóm 3; tệp scan bắt buộc) trong `MIG/V012_02__phieu_dang_ky.sql` **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `phieu_dang_ky_nguoi_than` → `su_kien_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T011 [US1] Cài `BE/family/nguoithan/internal/NguoiThanService.java`: hồ sơ, lập quan hệ, đổi liên hệ chính, đặt người đại diện đầu tiên (lý do, bằng chứng), đổi thứ tự liên hệ, kết thúc quan hệ (không kích hoạt lại), phiếu đăng ký; khóa `nguoi_than_nct`; `KiemTraDbr02`; ghi `lich_su_quyen` (research F-04, F-05) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `nguoi_than_nct` → `trang_thai_nct`; `lich_su_quyen` → `lich_su_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T012 [US1] Cài bean `ThamGiaChuyenTrangThai` của 012 (`@Order` sau 010, trước 013; điều kiện `DBR_02` `coTheMien = false` cho `HOAN_TAT_TIEP_NHAN`; tác động vắng, trạng thái cuối) trong `BE/family/nguoithan/internal/ThamGiaM10.java`
- [x] T013 [US1] Tạo endpoint `/nguoi-than`, `/{id}`, `/nguoi-cao-tuoi/{nctId}/quan-he`, `/quan-he/{id}/{lenh}`, `/nguoi-cao-tuoi/{nctId}/phieu-dang-ky`; màn web `frontend/src/tinh-nang/nguoi-than/ho-so/` *(2026-11-04: T010 không có migration, phiếu ở `record_event`; T011 tạo kèm yêu cầu Hiệu lực `M10.RIGHT_CHANGE_REQUEST` của phiếu; T012 hiện chỉ điều kiện `DBR_02`; `pickup-list` thuộc T017; màn `features/relatives/FamilyMembersPage.jsx`; plan "Ghi chú triển khai" Phase 3)*

**Checkpoint**: Quan hệ người thân chạy độc lập.

---

## Phase 4: User Story 3 – Thay đổi danh sách đón và quyền qua xác nhận/duyệt (Priority: P1)

**Goal**: Yêu cầu quyền, dấu "được tự về", đặt/thôi đại diện theo BR-M10-07; một yêu cầu chờ mỗi (quyền, quan hệ); áp ngay khi tắt quyền đón; nhắc CFG-M10-11 (FR-013 → FR-020).

**Independent Test**: Yêu cầu thêm X vào danh sách đón, bật xem chi phí cho N, bỏ R khỏi danh sách đón; xác nhận, từ chối, hủy → quyền áp dụng ở lần kiểm tra kế tiếp.

### Tests cho User Story 3

- [x] T014 [P] [US3] Test đơn vị `BT/family/KiemTraYeuCauTest.java` (bổ sung 2026-10-18: trái mong muốn theo loại, chiều bật/tắt, ngoại lệ tắt đón, người đại diện theo pháp luật) và `BT/family/BR_M10_07_YeuCauQuyenIT.java`, `FR_020_MongMuonIT.java` (bổ sung 2026-10-18: US3 #9 → #11; mong muốn bất biến, thay thế; xác nhận cổng bị từ chối khi trái; Quản lý viện duyệt thiếu `traoDoiVoiNguoiCaoTuoi` → 422; dòng phiếu trái thành Chờ xác nhận; cảnh báo quyền trái): `UNIQUE khoa_cho`; yêu cầu bỏ thay thế yêu cầu chờ; người đại diện qua cổng và Hành chính kèm bản ký → `HIEU_LUC` ngay; hai người đại diện xác nhận đồng thời (Q8 → Q12) *(2026-11-05: tên tiếng Anh `RightRequestCheckTest` 17, `BR_65_RightChangeRequestIT` 19, `FR_020_VisitPickupWishIT` 9, nền `FamilyCommandTestBase`)*

### Implementation cho User Story 3

- [x] T015 [US3] Tạo `MIG/V012_03__yeu_cau_quyen.sql`: `yeu_cau_quyen` (`loai` `QUYEN|TU_VE|DAT_DAI_DIEN|THOI_DAI_DIEN`; `nguon` `QUAY|CONG|PHIEU_DANG_KY`; `trang_thai` `CHO_XAC_NHAN|HIEU_LUC|TU_CHOI|HUY`; `cach_xac_nhan` `CONG|BAN_KY|QL_DUYET`; cột sinh `khoa_cho` `UNIQUE`), `dau_tu_ve` (`nct_id` khóa chính) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `yeu_cau_quyen`, `dau_tu_ve` → `ho_so_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-05: không có migration; `simple_record` loại `M10.RIGHT_CHANGE_REQUEST`, `M10.SELF_RETURN_FLAG`, `khoa_cho` là `unique_key`; plan "Ghi chú triển khai" Phase 4)*
- [x] T016 [US3] Cài `BE/family/quyen/internal/YeuCauQuyenService.java` (lập, xác nhận, duyệt, từ chối, hủy; áp ngay khi tắt đón hoặc tắt tự về; người đón mới chưa có hồ sơ thì lập kèm; nhắc trong `ViecHangGioM10`) (research F-06) *(2026-11-05: `RightChangeRequestService`, `RightGrantRules`, nhắc `RightChangeReminders`)*
- [x] T016a [US3] Tạo `MIG/V012_03a__mong_muon.sql` (`mong_muon_nct` theo data-model mục 3a: `CHECK` người được nói tới; `loai ENUM('THAM','DON')`; mẫu cột nguồn 001; `trang_thai ENUM('HIEU_LUC','DUOC_THAY_THE')`; cột sinh `khoa_hieu_luc` `UNIQUE`; trigger bất biến) và thêm vào `yeu_cau_quyen` hai cột `trai_mong_muon_id`, `trao_doi_voi_nct` với `CHECK` ở data-model mục 3; cài `BE/family/quyen/internal/MongMuonService.java` (ghi, thay thế; `NguonYKienApi.kiemTra`; quyền Hành chính, Trưởng tầng, Điều dưỡng có phạm vi) (FR-020a; research F-06a) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `mong_muon_nct`, `yeu_cau_quyen` → `ho_so_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-05: không có migration; `simple_record` loại `M10.VISIT_PICKUP_WISH`, `khoa_hieu_luc` là `unique_key`, bản Được thay thế khóa dòng; `VisitPickupWishService`)*
- [x] T016b [US3] Mở rộng `KiemTraYeuCau` và `YeuCauQuyenService` cho FR-020b, FR-020c (trái mong muốn chỉ qua Quản lý viện; tắt đón áp ngay; người đại diện theo pháp luật qua `BanDongYApi.daiDienPhapLuat`; phiếu đăng ký: dòng trái thành `CHO_XAC_NHAN`), tính `quyenTraiMongMuon` lúc đọc (research F-06a) *(2026-11-05: `RightRequestCheck`; `quyenTraiMongMuon` chỉ ở `GET /visit-pickup-wishes` theo api-012, plan Phase 4 điểm báo lại)*
- [x] T017 [US3] Tạo endpoint `/yeu-cau-quyen`, `/yeu-cau-quyen/{id}/{lenh}`, `GET /nguoi-cao-tuoi/{nctId}/danh-sach-don`, `GET/POST /nguoi-cao-tuoi/{nctId}/mong-muon` (bổ sung 2026-10-18); màn web `frontend/src/tinh-nang/nguoi-than/yeu-cau-quyen/`; app người thân xác nhận yêu cầu *(2026-11-05: `RightChangeRequestController`; màn `features/relatives/right-change-requests/` trong `FamilyMembersPage`; app `mobile/lib/family/right_change_requests/`; mục menu `relatives` cho Trưởng tầng, Điều dưỡng còn là bản mẫu)*

**Checkpoint**: Thay đổi quyền chạy độc lập.

---

## Phase 5: User Story 2 – Quy trình đón người cao tuổi (Priority: P1)

**Goal**: Ghi đón (xác minh giấy tờ, danh sách tại thời điểm, ngoại lệ, tự về, viện đưa về); lần chặn; bản ghi đón hết hiệu lực CFG-M10-09; dùng một lần qua `daDung` của 004, 005 (FR-021 → FR-028, BR-M10-03, Q-295).

**Independent Test**: Danh sách đón của A gồm R, M; đón bởi R giấy tờ khớp; M giấy tờ không khớp; X ngoài danh sách có và không có ngoại lệ.

### Tests cho User Story 2

- [x] T018 [P] [US2] Test `BT/family/BR_M10_03_QuyTrinhDonIT.java`, `FR_024_NgoaiLeDonIT.java`, `FR_027_BanGhiDonHetHieuLucIT.java`, `Q295_VienDuaVeIT.java`: dùng lần hai → `BAN_GHI_DON_DA_DUNG` (`khoa_da_dung UNIQUE`); bỏ người đón cùng lúc ghi đón; ghi đón chỉ trực tuyến (app) (Q13 → Q20) *(2026-11-05: tên tiếng Anh `BR_66_PickupProcessIT` 13, `FR_024_PickupExceptionIT` 9, `FR_027_PickupRecordExpiryIT` 2, `Q295_InstituteReturnIT` 4, nền `PickupTestBase`)*

### Implementation cho User Story 2

- [x] T019 [US2] Tạo `MIG/V012_04__don.sql`: `ban_ghi_don` (nhóm 3; `loai` 6 giá trị; `can_cu` `DANH_SACH|NGOAI_LE_DAI_DIEN|NGOAI_LE_QL|TU_VE`; `het_hieu_luc_luc`), `ban_ghi_don_su_kien` (`loai` `DA_DUNG|KHONG_DUNG`; cột sinh `khoa_da_dung` `UNIQUE`), `lan_chan_don` (nhóm 3), `yeu_cau_ngoai_le_don` (`trang_thai` `CHO_XAC_NHAN|HIEU_LUC|DA_DUNG|HET_HAN|TU_CHOI|HUY`) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `yeu_cau_ngoai_le_don` → `ho_so_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-05: `V012_04__pickup_record.sql` chỉ có `pickup_record` kèm trigger nhóm 3; sự kiện kết quả, lần chặn là `record_event`, ngoại lệ là `simple_record`; plan "Ghi chú triển khai" Phase 5)*
- [x] T020 [US2] Cài `BE/family/don/internal/DonService.java` (ghi đón, lần chặn, ngoại lệ; `lich_su_quyen` tại thời điểm; `DinhChinhDuocProvider` `M10.BAN_GHI_DON`), bản cài `BanGhiDonPort` (004) và `BanGhiDonBanTruPort` (005) với `daDung` MANDATORY; việc theo phút hết hiệu lực, ngoại lệ hết hạn (research F-07) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `lich_su_quyen` → `lich_su_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-05: `PickupService`, `PickupPorts` (bản cài `PickupRecordPort`, `DayCarePickupPort`), `PickupOutcomes`, việc `PICKUP_RECORD_EXPIRY`, `PICKUP_EXCEPTION_EXPIRY`, `PickupCorrectionProvider`)*
- [x] T021 [US2] Tạo endpoint `/nguoi-cao-tuoi/{nctId}/don`, `/ban-ghi-don`, `/ngoai-le-don`, `/ngoai-le-don/{id}/{lenh}`; màn web `frontend/src/tinh-nang/nguoi-than/don/`; app `mobile/lib/nhan-vien/nguoi-than/` (ghi đón chỉ trực tuyến) với test flutter *(2026-11-05: backend xong, `PickupController` 4 endpoint, bỏ pending ở `ApiContractIT`; còn màn web, app)* *(2026-11-05: màn web `features/relatives/pickups/` (mục menu "Quy trình đón"), `PickupPage.test.jsx` 8; app `mobile/lib/staff/pickups/pickup_screen.dart`, `test/staff/pickups/pickup_screen_test.dart` 4; plan "Ghi chú triển khai" Phase 5 điểm báo lại 4, 5)*

**Checkpoint**: P1 hoàn tất.

---

## Phase 6: User Story 4 – Đăng ký thăm và ghi nhận vào/ra (Priority: P2)

**Goal**: Đăng ký tự duyệt theo khung CFG-M10-04 và sức chứa (khóa `khung_tham_ngay`); số người tối đa CFG-M10-06; vào/ra; Không đến; tự hủy khi vắng, khoanh vùng, trạng thái cuối (FR-029 → FR-039, BR-M10-02). *(R-15: `khung_tham_ngay` → `khoa_ky_thuat`)*

**Independent Test**: Khung 09:00–11:00 sức chứa 10; đăng ký tới đầy; ngoài khung; khi Tầng 2 khoanh vùng; khi A Tạm vắng.

### Tests cho User Story 4

- [x] T022 [P] [US4] Test đơn vị `BT/family/KiemTraDangKyThamTest.java` và `BT/family/BR_M10_02_DangKyThamIT.java`, `FR_037_KhoanhVungHuyThamIT.java`, `SC_004_SucChuaDongThoiIT.java` (20 đăng ký chỗ cuối) (Q21 → Q28) *(2026-11-05: tên tiếng Anh `VisitRegistrationCheckTest` 9, `BR_66_VisitRegistrationIT` 10, `FR_037_IsolationCancelsVisitIT` 3, `SC_004_ConcurrentCapacityIT` 1, nền `VisitTestBase`)*

### Implementation cho User Story 4

- [x] T023 [US4] Tạo `MIG/V012_05__tham.sql`: `khung_tham_ngay` (khóa chính `(ngay, gio_bat_dau, gio_ket_thuc)`; `so_nguoi_da_giu`), `luot_tham` (`trang_thai` `DA_DUYET|DA_VAO|DA_RA|KHONG_DEN|HUY`; `nguon` `CONG|QUAY`), `luot_tham_di_cung` **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `khung_tham_ngay` → `khoa_ky_thuat`; `luot_tham` → `ho_so_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-05: không có migration; `simple_record` loại `M10.VISIT` (ngày ở `effective_from`, người đi cùng trong JSON), khóa khung `technical_lock` `M10.VISIT_SLOT:<ngày>:<khung>`)*
- [x] T024 [US4] Cài `BE/family/tham/internal/ThamService.java` (đăng ký trả mọi lý do từ chối, hủy, vào, ra; listener `LuotVangDaMo`, `KhoanhVungDaTao`, kết thúc quan hệ; việc theo phút Không đến, nhắc ghi giờ ra; `NguoiThanKhanCapPort.luotThamTrongKhoang`; `ThoiKhoaBieuNguonPort` (005); `DinhChinhDuocProvider` `M10.LUOT_THAM`) (research F-08) *(2026-11-05: `VisitService`, `VisitAutomation` (nghe `ResidentStatusChanged`, `DayCareAbsenceNoticeRecorded`, `IsolationCreated`, `RelationshipChanged`), việc `VISIT_NO_SHOW`, `VISIT_CHECK_OUT_REMINDER`, `VisitQueries` (bản cài `TimetableSourcePort`, `EmergencyFamilyPort.visitsInRange`), `VisitCorrectionProvider`; plan "Ghi chú triển khai" Phase 6)*
- [x] T025 [US4] Tạo endpoint `/khung-tham`, `/luot-tham`, `/luot-tham/{id}/{lenh}`; màn web `frontend/src/tinh-nang/nguoi-than/tham/` với test Vitest; app người thân đăng ký thăm (SC-004 ≤ 2 phút) với test flutter *(2026-11-05: `VisitController`; màn `features/relatives/visits/` (mục menu "Đăng ký thăm"), `VisitsPage.test.jsx` 5; app `mobile/lib/family/visits/visit_registration_screen.dart`, `test/family/visits/visit_registration_test.dart` 3)*

**Checkpoint**: Thăm chạy độc lập.

---

## Phase 7: User Story 5 – Cổng thông tin theo quyền từng người thân (Priority: P2)

**Goal**: Bốn loại thông tin (chung, sức khỏe, chi phí, hợp đồng); phần sức khỏe đi qua 012 để kiểm quyền và ghi nhật ký lượt xem; REST của 010, 013, 014, 017 kiểm quyền qua `QuyenNguoiThanApi` (FR-046 → FR-050, BR-M10-01, NFR-08).

**Independent Test**: R (đại diện, xem chi phí), M (xem sức khỏe, trong bản đồng ý), N (không quyền riêng) mở từng phần → phần hiện, ẩn, nhật ký lượt xem.

### Tests cho User Story 5

- [x] T026 [P] [US5] Test `BT/family/BR_M10_01_CongTheoQuyenIT.java`, `FR_048_NhatKyXemIT.java`, `SC_002_SucKhoeTest.java`; bổ sung 2026-10-18: người thân không có quyền xem sức khỏe thấy phần chung của sự cố (kèm mức), không thấy phần sức khỏe, không có dòng nhật ký xem (FR-046, Q-352) *(2026-11-05: tên tiếng Anh `BR_65_PortalByRightsIT` 7, `FR_048_HealthViewLogIT` 3, `SC_002_HealthTest` 2)*

### Implementation cho User Story 5

- [x] T027 [US5] Tạo bảng `nhat_ky_xem_suc_khoe` (nhóm 3; `phan` 11 giá trị) trong `MIG/V012_06__nhat_ky_xem.sql`; cài `BE/family/cong/internal/CongService.java` (phần chung, gồm phần chung của sự cố từ `SucKhoeCongNguoiThanApi.suCo`; phần sức khỏe gọi `KetQuaChamSocCongApi`, `ThuocCongNguoiThanApi`, `SucKhoeCongNguoiThanApi`, `CheDoAnApi` sau khi `QuyenCoTacDung` thỏa và ghi nhật ký; hợp đồng qua `HopDongDocApi`) (research F-10, F-11) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `nhat_ky_xem_suc_khoe` → hành động `nhat_ky`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-05: không có migration; nhật ký lượt xem là hành động `HEALTH_SECTION_VIEWED` trên đối tượng `M10.HEALTH_VIEW`; `PortalService` ở `family/internal/portal/`; nguồn chưa cài báo chưa có dữ liệu; plan "Ghi chú triển khai" Phase 7)*
  - *(2026-11-17, A, đợt 3)* `PortalService` nối 011: thông tin chung thêm `menu` (thực đơn chung 7 ngày tới từ `nutrition.api.GeneralMenuApi.generalMenu`: `date`, `mealName`, `dishName`), bỏ `menu` khỏi `unavailable` khi có nguồn; phần sức khỏe `diet` đọc `nutrition.api.DietApi.current` (`dietName`, `texture`, `notAssigned`). Hạn chế riêng chỉ có mã (`personalRestrictions`), chưa hiện tên. Test `FR_046_PortalMenuDietTest` (3 ca, đỏ rồi xanh). Chưa làm: màn web, app hiện `menu`; kênh người cao tuổi `/resident-channel/menu` vẫn "chưa có dữ liệu".
- [x] T028 [US5] Tạo endpoint `/cong/nguoi-cao-tuoi`, `/{nctId}/chung`, `/{nctId}/suc-khoe/{phan}`, `/{nctId}/hop-dong`, `GET /nhat-ky-xem-suc-khoe`; màn web `frontend/src/tinh-nang/nguoi-than/cong-nguoi-than/` (ẩn phần không có quyền) với test Vitest; app người thân phần cổng *(2026-11-05: `PortalController` 5 endpoint; web `features/family-portal/live/` (Hôm nay, Sức khỏe, Hợp đồng khi có phiên thật; mục "Thêm" theo quyền thật), `LivePortal.test.jsx` 4; app `mobile/lib/family/portal/portal_screen.dart` (tab đầu của `FamilyRoot`, mở đăng ký thăm), `test/family/portal/portal_screen_test.dart` 3)*

**Checkpoint**: Cổng chạy độc lập.

---

## Phase 8: User Story 6 – Phản hồi, khiếu nại có hạn và leo thang (Priority: P2)

**Goal**: Phản hồi mức Cao/Thường, hạn theo CFG, Nhận xử lý, trả lời, quá hạn leo thang một lần mỗi hạn, mở lại, tự đóng (FR-058 → FR-066, BR-M10-05).

**Independent Test**: Hai phản hồi Cao và Thường; một quá hạn; trả lời rồi người thân mở lại, rồi tự đóng.

### Tests cho User Story 6

- [x] T029 [P] [US6] Test đơn vị `BT/family/HanPhanHoiTest.java` và `BT/family/BR_M10_05_PhanHoiIT.java` (Q43 → Q46) *(2026-11-05: `FeedbackDeadlineTest` (5), `BR_67_FeedbackIT` (12))*

### Implementation cho User Story 6

- [x] T030 [US6] Tạo bảng `phan_hoi` (`trang_thai` `MOI|DANG_XU_LY|DA_PHAN_HOI|MO_LAI|DONG`; `muc` `CAO|THUONG`), `phan_hoi_muc` (nhóm 3) trong `MIG/V012_07__phan_hoi.sql`; cài `BE/family/phanhoi/internal/PhanHoiService.java` (việc theo phút quá hạn, leo thang, tự đóng) và endpoint `/phan-hoi`, `/{id}`, `/{id}/{lenh}`; màn web `frontend/src/tinh-nang/nguoi-than/phan-hoi/`, app người thân gửi phản hồi (research F-13) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `phan_hoi_muc` → `su_kien_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-05: `V012_07__feedback.sql` chỉ có `feedback`; mục là `record_event` `M10.FEEDBACK_ITEM`; `FeedbackService`, `FeedbackController`; web `features/relatives/feedback/`, cổng `LiveFeedbackPage`; app `family/feedback/`; plan "Ghi chú triển khai" Phase 8)*

**Checkpoint**: Phản hồi chạy độc lập.

---

## Phase 9: User Story 7 – Bản tin tuần *(Bỏ theo Q-396, 2026-10-29)*

- [x] T031 *(Bỏ theo Q-396, 2026-10-29)*
- [x] T032 *(Bỏ theo Q-396, 2026-10-29)*
- [x] T033 *(Bỏ theo Q-396, 2026-10-29)*


---

## Phase 10: User Story 8 – Người thân ở lại chăm sóc (Priority: P3)

**Goal**: Đăng ký, Trưởng tầng xác nhận, bắt đầu, gia hạn, kết thúc; đêm tính phí tại mốc 00:00 phát `SuKienTinhPhiNguon` `DEM_O_LAI`; suất ăn cho 011 (FR-040 → FR-045, BR-M10-04).

**Independent Test**: M ở lại 18:00 ngày 01/11 → 08:00 ngày 03/11 có đăng ký ăn; bắt đầu khi chưa xác nhận bị chặn; số đêm tính phí là 2.

### Tests cho User Story 8

- [x] T034 [P] [US8] Test đơn vị `BT/family/SoDemTest.java` và `BT/family/BR_M10_04_DemOLaiIT.java`, `FR_040_GioiHanOLaiIT.java` (Q29 → Q33)

### Implementation cho User Story 8

- [x] T035 [US8] Tạo bảng `luot_o_lai` (`trang_thai` `CHO_XAC_NHAN|DA_XAC_NHAN|TU_CHOI|DANG_O_LAI|DA_KET_THUC|HUY`), `luot_o_lai_gia_han` (nhóm 3), `dem_o_lai` (`UNIQUE (luot_id, ngay)`) trong `MIG/V012_09__o_lai.sql`; cài `BE/family/olai/internal/OLaiService.java` (`ViecNuaDemM10` phát đêm; phát `LuotOLaiDaDoi`; `LuotOLaiAnPort` cho 011) và endpoint `/luot-o-lai`, `/{id}/{lenh}`; màn web `frontend/src/tinh-nang/nguoi-than/o-lai/` (research F-09) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `luot_o_lai` → `ho_so_chung`; `dem_o_lai` → `khoa_ky_thuat`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-06: phần backend và màn web xong, plan mục "Phase 10, US8"; còn phần cho 011, chờ D khai báo `LuotOLaiAnPort`, `LuotOLaiDaDoi`; 2026-11-08: phần cho 011 xong, `StayMeals` cài `nutrition.api.spi.StayMealPort` và phát `StayMealChanged` khi Bắt đầu, Gia hạn, Kết thúc, Hủy; plan mục "Phase 10, US8 – phần cho 011")*

**Checkpoint**: Mọi user story của 012 chạy độc lập.

---

## Phase 10a: User Story 9 – Người cao tuổi xem thông tin của mình và gửi phản hồi (Priority: P2) *(bổ sung 2026-10-18, Q-365 → Q-371)*

**Goal**: Kênh người cao tuổi với năm phần thông tin, phản hồi của người cao tuổi (kể cả ghi thay, loại Mong muốn), nút SOS và trạng thái trên app (FR-058 → FR-058b, FR-066, FR-069, FR-083 → FR-086, BR-M10-11, 12).

**Independent Test**: Quickstart "Kịch bản bổ sung 2026-10-18, lượt 3" K1 → K9 với bản giả 002, 007, 011, 013, 014.

### Tests cho User Story 9

- [x] T062 [P] [US9] Test `BT/family/FR_083_KenhNguoiCaoTuoiIT.java`, `FR_084_KenhKhongLoIT.java`: đủ năm phần; không có trường cấm; không mở được người khác; ArchUnit `family.kenhnct` không gọi API sức khỏe, thuốc, chi phí, số dư (K1, K2; SC-011)
- [x] T063 [P] [US9] Test `BT/family/FR_058a_PhanHoiNguoiCaoTuoiIT.java`, `BR_M10_12_MongMuonIT.java`: gửi qua kênh; ghi thay có và không có tài khoản; Mong muốn chỉ người cao tuổi; chặn Trả lời khi chưa gắn mục; `doi-loai` có lý do; ghi thay `dong-y-dong`; trả lời nhóm sức khỏe chỉ phần chung (K3, K4, K6 → K8)
- [x] T064 [P] [US9] Test `BT/family/FR_086_NguoiThanKhongThayIT.java`: người thân không thấy phản hồi của người cao tuổi ở `/phan-hoi`, cổng, thông báo (K5)

### Implementation cho User Story 9

- [x] T065 [US9] Tạo `MIG/V012_10__kenh_nguoi_cao_tuoi.sql`: cột `nguoi_gui_loai`, `ghi_thay_boi_id`, cột `chu_de_mong_muon`, giá trị `MONG_MUON`, `KENH_NGUOI_CAO_TUOI`, `GHI_TRUC_TIEP`, `GHI_THAY`, `DOI_LOAI` và `CHECK` mới cho `phan_hoi`, `phan_hoi_muc`; bảng `phan_hoi_y_kien` (data-model mục 9) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `phan_hoi_y_kien` → `su_kien_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T066 [US9] Mở rộng `BE/family/phanhoi/internal/`: người gửi người cao tuổi, ghi thay, loại Mong muốn và người phụ trách mặc định; lệnh `doi-loai`, `gan-y-kien` (kiểm `mong_muon_nct`; nghe `YKienDaGhiTuPhanHoi` của 014); chặn Trả lời theo BR-M10-12; lọc `nguoi_gui_loai` cho AC-10 (research F-13) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `mong_muon_nct` → `ho_so_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T067 [US9] *(2026-11-08, A rà: `ResidentChannelActivityPort`, `ResidentChannelBelongingPort` đã khai ở `family.api.spi`, 013 cài `ResidentChannelBelongingPortImpl`; bản giả `FakeResidentChannelActivities`, `FakeResidentChannelBelongings`, `FakeExpectedMealApi`; phần hoạt động đổi sang `care.api` chỉ đọc theo quyết định 2026-11-07, C khai, team-plan mục 8)* Khai báo `HoatDongKenhNctPort`, `DoGuiKenhNctPort` ở `BE/family/api/` và bản giả trong `BT/support/gia012/`; bản giả `SuatAnDuKienApi` của 011
  - *(2026-11-17, A, đợt 3)* Phần 011 xong: `ResidentChannelService.menu(week)` đọc `nutrition.api.ExpectedMealApi.ofResident` cho tuần chứa `week` (mặc định hôm nay, thứ hai → chủ nhật), trả `Section<ChannelMeal>` (`date`, `mealName`, `name`, `substitute`); không có chế độ ăn, dị ứng (FR-084). Cách hiểu FR-083 (b): suất ăn dự kiến của 011 chính là thực đơn tuần đã công bố áp cho người này (tuần chưa công bố thì rỗng), nên không gọi thêm `GeneralMenuApi`. Test `FR_083_ResidentChannelMenuTest` (2 ca, đỏ rồi xanh). Chưa làm: màn "Bữa ăn" của app hiện ngày, bữa, dấu món thay thế (hiện chỉ hiện `name`).
- [x] T068 [US9] Cài `BE/family/kenhnct/internal/KenhNguoiCaoTuoiService.java` và `web/KenhNguoiCaoTuoiController.java` cho `/kenh-nguoi-cao-tuoi/**` (contracts/api-012.yaml), DTO riêng (research F-18)
- [x] T069 [US9] Thêm hai thông báo cho nhóm `NguoiCaoTuoi` (FR-069): job `BE/family/lich/NhacLuotThamNct.java` lúc 00:05 và phát khi lượt tạo trong ngày; "phản hồi đã được trả lời" cho người gửi là người cao tuổi
- [x] T070 [P] [US9] Tạo `mobile/lib/nguoi-cao-tuoi/{hom-nay,thuc-don,hoat-dong,luot-tham,do-gui,phan-hoi}/` theo DESIGN.md mục 15 (chữ lớn, một việc mỗi màn) và test `mobile/test/nguoi-cao-tuoi/hom_nay_test.dart`, `phan_hoi_test.dart`
- [x] T071 [P] [US9] Tạo `mobile/lib/nguoi-cao-tuoi/sos/`: nút ở màn đầu, chạm một lần thì đếm ngược 3 giây có nút Hủy (Q-372), hết giờ hoặc chạm lần hai thì gọi `POST /sos` bằng token thiết bị, màn trạng thái hỏi lại 5 giây, lưu `lienHe` gần nhất, thông báo lần đầu "không thay chuông gọi"; test `mobile/test/nguoi-cao-tuoi/nut_sos_test.dart` (Hủy trong lúc đếm không gửi; chạm lần hai gửi ngay; mất kết nối hiện số liên hệ, không xếp hàng gửi sau) (FR-085, K9)
- [x] T072 [P] [US9] Màn web phản hồi: Hành chính, Điều dưỡng ghi thay cho người cao tuổi; lệnh đổi loại, gắn ý kiến trong `frontend/src/tinh-nang/phan-hoi/` và test Vitest
  - *(2026-11-15, A)* Mong muốn chủ đề khác: màn trước đây chỉ nhắc "ghi sở thích ở hồ sơ hoạt động" (sai: ghi ở đó không gắn vào phản hồi), nên phản hồi không chuyển được Đã phản hồi (BR-M10-12). Thêm khối "Ghi sở thích" (nhóm từ `GET /interest-groups`, mức, mô tả) gọi `link-opinion` kiểu `INTEREST`; 409 `PREFERENCE_REPLACEMENT_CONFIRMATION_REQUIRED` hiện mục cũ và nút "Thay mục cũ" (Q-363). Người dùng là người phụ trách của phản hồi (Trưởng tầng theo FR-059). Test `ResidentFeedback.test.jsx` sửa ca cũ thành ca ghi, gắn, xác nhận thay; đỏ rồi xanh.
- [x] T073 [P] [US5] *(Bổ sung 2026-10-22, FR-046 (3), Q-377 → Q-379)* Mục chứng từ trên cổng web `frontend/src/tinh-nang/cong-nguoi-than/` (phiếu báo phí PDF, Excel; bảng quyết toán; xuất sao kê Excel, PDF) gọi REST của 017 (`/cong/nguoi-cao-tuoi/{nctId}/chung-tu`, `/cong/chung-tu/{loai}/{id}/file`, `/cong/nguoi-cao-tuoi/{nctId}/sao-ke`), ẩn khi không có quyền xem chi phí; test Vitest `CongChungTu.test.jsx` (K12); app người thân tương ứng theo mục "Giai đoạn hiện tại" của CLAUDE.md. Phối hợp với 017 T036 (một màn, không làm hai lần)
  - *(2026-11-11, A)* Web: `frontend/src/features/family-portal/live/LiveDocuments.jsx` trong trang Chi phí, số dư của cổng (phiếu báo phí, bảng quyết toán tải đúng file theo định dạng; sao kê theo khoảng ngày PDF/Excel; 403 thì ẩn), cùng chữ với app `FamilyDocumentsScreen` (017 T036). `LiveDocuments.test.jsx` 3 ca đỏ rồi xanh; Vitest family-portal 28, eslint, prettier xanh. Chưa kiểm trực quan trên trình duyệt.
- [x] T074 [P] [US9] *(Bổ sung 2026-10-22, FR-085, Q-373, Q-374)* Mở rộng `mobile/lib/nguoi-cao-tuoi/sos/`: hiện "đang tới", "đã tới"; nút chọn nơi thêm hành lang, phòng sinh hoạt chung; xin quyền vị trí khi đang dùng ứng dụng và gửi `POST /sos/{lanBamId}/vi-tri` theo `chuKyGuiViTriGiay`, dừng theo `guiViTri` hoặc 409; mở rộng `nut_sos_test.dart` (K10, K11) — theo mục "Giai đoạn hiện tại" của CLAUDE.md (phần mobile chờ mở)

**Checkpoint**: K1 → K9 xanh.

---

## Phase 11: Polish & Cross-Cutting

- [x] T036 [P] Cài `NguoiThanThongKeApi` (016) *(2026-11-06: không làm ở giai đoạn này theo Q-194, 016 chưa dùng; chủ dự án duyệt)* *(Bỏ ở giai đoạn này, chủ dự án chốt 2026-11-11 đánh dấu [x])*
- [x] T037 [P] Mở rộng `BT/common/HopDongApiTest.java` với `specs/012-family-portal/contracts/api-012.yaml`; mở rộng `NhomGhiNhanCoTriggerIT` cho bảng nhóm 3 của 012 *(2026-11-06: `ApiContractIT` so đủ api-012; nhóm 3 sau R-15 kiểm ở `RecordGroupTriggerIT` và `M10RecordGroupTriggerIT`, ghi ở plan)*
- [x] T038 Thay bản giả của 002 (`QuanHeNguoiThanApi`), 004 (`NguoiDaiDienPort`, `BanGhiDonPort`), 005 (`BanGhiDonBanTruPort`), 007 (`NguoiThanKhanCapPort`), 009 (`NguoiThanNhanThongBaoPort`), 011 (`LuotOLaiAnPort`) bằng bản cài của 012 và chạy lại test các feature đó *(2026-11-06: phần của A xong — test 002 dùng bản thật, 009 giữ bản giả có lý do; B (001, 004), C (005) chờ ở team-plan mục 8; 011 chờ D; chi tiết ở plan)*
  - *(2026-11-11, A)* 004, 005 dùng `PickupPorts` thật (đón người); 005 lịch thăm qua `VisitQueries` thật (`T061_RealSourcesIT`); 007 `EmergencyFamilyPort` thật kiểm ở `T006_RelationshipSpiIT`; 011 `ClosingTestBase` bỏ `FakeStayMealPort` (nhóm IT chốt suất xanh với `StayMeals` thật); 009 giữ bản giả có lý do (plan). Xong.
- [x] T039 *(2026-11-06 lượt 2: thêm `Q48_PermissionDeniedIT` 2, `SC_001_HundredPickupsIT` 1 (100 lượt đón), `SC_008_ThirtyDayStaysIT` 1 (30 ngày, số đêm và ngày từng đêm khớp bảng tính tay), xanh; còn nghiệm thu sau khi chạy với người dùng: SC-004 phần thao tác của 10 người thân, SC-005 phần ba tháng; chờ feature khác: số suất ăn của SC-008 (011), K12 (017), mua hộ (010, T076), phần 011 của Q31; plan "T039")* *(2026-11-06: `clean verify` (lượt 000 T112), `npm test` 541, `flutter test` 187 xanh; quickstart mục 3 đối chiếu từng kịch bản với test tự động ở plan "T039"; còn chạy tay Q48, đo SC-001, SC-004 (10 người thân), SC-005 (ba tháng), SC-008 (30 ngày) và kịch bản chờ 010, 011, 017)* Chạy `./mvnw verify`, `npm test`, `flutter test` và kịch bản quickstart.md mục 3; đo SC theo quickstart mục 5
- [x] T040 Rà truy vết: DBR-02, 03, 25 và BR-M10-01 → 09, 11, 12 có test; FR chung đã làm trong các task khác mà task chưa ghi số (quyền, nhật ký, thông báo, bảng giao tiếp, số liệu cung cấp…): FR-067, FR-068, FR-069, FR-070, FR-071, FR-072, FR-074, FR-075, FR-046d (bổ sung 2026-10-10) — mỗi FR có task hoặc test tương ứng (constitution XV) *(2026-11-06: bảng mục → test ở plan "Ghi chú triển khai"; thêm cài FR-075 hủy ngoại lệ đón Chờ xác nhận; FR-046d phần ghi, rút thuộc 014 T012)*
- [x] T075 *(bổ sung 2026-10-29, research R-15 bản 2 của 000)* Khi viết migration và entity của feature, áp data-model mục 0: không tạo các bảng đã gộp, dùng bảng gộp, cột `JSON` và bảng chung (`CatalogApi`, `StatusHistoryApi`, `RecordEventApi`, `SimpleRecordApi`, `ResidentModuleStateApi`, `ReminderMarkers`, `TechnicalLocks`); test bảo vệ nhóm dữ liệu viết cho bảng gộp *(2026-10-30, audit cơ sở dữ liệu F-04, PR #63)* Mọi bảng tạo hoặc gộp khai nhóm dữ liệu: entity bằng `@DataGroup`, bảng JDBC bằng `COMMENT = 'DataGroup=CATALOG|BUSINESS|RECORD|MULTIPLE|TECHNICAL'` (backend/README.md mục 4); bảng `RECORD` có `trg_<bảng>_no_update`, `trg_<bảng>_no_delete`; bảng chứa nhóm 2 và nhóm 3 dùng `@DataGroup(MULTIPLE)`, cột `locked_at`, trigger `trg_<bảng>_row_lock`; dòng bảng chung đặt `entity_type` trùng `RetentionProvider.dataType()` của bản ghi cha; job dùng `SchedulerRuns` (module-interfaces 000 mục 1.8). `RecordGroupTriggerIT` kiểm. *(2026-11-06: rà xong, thêm provider lưu giữ `M10.FAMILY_STAY`, `M10.RIGHT_CHANGE_REQUEST`; kết quả ở plan "Ghi chú triển khai")*

---

## Dependencies & Execution Order

- **Setup → Foundational**: chặn mọi story; Foundational của 012 thay bản giả của 001, 002, 006, 011
- **US1 (P1)**: sau Foundational
- **US3 (P1)**: sau US1
- **US2 (P1)**: sau US3 (danh sách đón)
- **US4, US5, US6 (P2)**: sau US1, song song với nhau
- **US7, US8 (P3)**: sau US1 (US7 dùng cổng của US5)

### Parallel Opportunities

- T003, T005, T008 song song; US4, US5, US6 song song; US7, US8 song song

## Parallel Example: User Story 4

```text
Task: "T022 KiemTraDangKyThamTest + BR_M10_02 + FR_037 + SC_004"
# sau T023–T024:
Task: "T025 web tham + app người thân đăng ký thăm"
```

## Implementation Strategy

### MVP First

1. Phase 1–2 → US1 → US3 → US2
2. **Dừng và kiểm chứng**: quan hệ, quyền, đón; thay bản giả ở 002, 004, 005
3. Thêm US5 (cổng) và US4 (thăm)

### Incremental Delivery

US1 → US3 → US2 → US4 → US5 → US6 → US7 → US8; mỗi bước chạy `./mvnw verify`.

## Notes

- 012 không tạo khoản chi phí, không tự từ chối yêu cầu (Q-306, Q-307)
- Mọi mốc đọc `ThamSoApi` (CFG-M10-*)
- Ghi đón chỉ trực tuyến

## Phase 12: Convergence

*(/speckit-converge 2026-11-06. Việc đã có task đang mở không lặp lại ở đây: T035 phần 011, T036, T038, T039, T067 phần 011, T073.)*

- [x] T076 [US5] Cổng web `frontend/src/features/family-portal/`: người đại diện có quan hệ Hiệu lực xem và Đồng ý / Từ chối kèm lý do các đề nghị mua hộ Chờ đồng ý (mục cần mua, số lượng, số tiền dự kiến, lý do, người yêu cầu; tên thuốc chỉ hiện khi có quyền xem sức khỏe, Q-133), gọi `/purchase-assistance-requests/{id}/agree`, `/reject` của api-010; phần chi phí hiện khoản mua hộ có phần vượt số đã đồng ý (số cũ, số mới, Q-251); test Vitest viết trước. Chờ 010 T026 → T028; phối hợp với 010 T028 (app người thân do 010 làm), một màn không làm hai lần per FR-046a (missing)
  - *(2026-11-11, A)* Màn `LivePurchaseConsent` (có từ e03e7f62) thêm dòng "Đã đồng ý X, nay cần đồng ý Y" cho lần xin đồng ý bổ sung (Q-251); thêm `LivePurchaseConsent.test.jsx` 2 ca (đồng ý có bước xem lại, từ chối bắt buộc lý do, số dư không đủ chỉ để biết); ca Q-251 đỏ rồi xanh. Tên thuốc theo quyền sức khỏe do backend che ở `description` (api-010 không có trường tên thuốc riêng). Vitest family-portal 25 xanh.

## Bổ sung 2026-11-26 (test luồng BF-01, Q-448)

- [x] T113 Danh sách liên hệ người thân `GET /residents/{residentId}/family-contacts` (FR-077, Q-448): `Function.FAMILY_CONTACT_LIST` ("Danh sách liên hệ người thân"), migration nạp ma trận Phụ lục 27 (QL, TT, BS, ĐD, HC X); chỉ quan hệ Hiệu lực, không có quyền, giấy tờ, địa chỉ. Web `useFamilyMembers` đọc danh sách này. `PermissionMatrixMatchesSourceIT`, test đơn vị và Vitest viết trước.
  - *(2026-11-26, A)* `FamilyContact.listOf`, `FamilyMemberService.contacts` (`@RequiresPermission(FAMILY_CONTACT_LIST, VIEW)`), `GET /residents/{residentId}/family-contacts`, migration `V002_25`; web `useFamilyMembers` đọc danh sách này. `FamilyContactListTest` đỏ rồi xanh; `PermissionMatrixMatchesSourceIT`, `PermissionMatrixIT`, `DBR_02_PrimaryContactIT`, `ApiContractIT` xanh.

## Bổ sung 2026-12-03 (test luồng BF-16, Q-498)

- [x] T114 Người đại diện tự có quyền "xem chi phí" (FR-010a, Q-498): bật khi lập quan hệ có vai trò đại diện, đặt người đại diện đầu tiên, yêu cầu thêm người đại diện Hiệu lực; tắt khi yêu cầu thôi người đại diện Hiệu lực; yêu cầu tắt quyền này của người đại diện bị từ chối 409 `REQUEST_NOT_ALLOWED`; migration bật quyền cho người đại diện đang có; phiếu đăng ký (web) không có ô "Xem chi phí" cho người đại diện.
  - *(2026-12-03, A)* `FamilyMemberService` (lập quan hệ, đặt người đại diện đầu tiên), `RightChangeRequestService` (SET_REPRESENTATIVE, REMOVE_REPRESENTATIVE, chặn tắt), migration `V099_19`; web `RegistrationFormSheet`. `Q_498_RepresentativeViewCostsIT` đỏ rồi xanh; `BR_65_RightChangeRequestIT`, `BR_65_PortalByRightsIT`, `DBR_02_PrimaryContactIT`, `FR_020_VisitPickupWishIT`, `US1_BalanceIT`, `US9_PaymentNoticeIT`, `PaymentReceiptIT`, `PurchaseAssistanceIT`, `FR_014_015_ConsentAndDeathIT`, `BR_75_QuietHoursIT`, `FamilyScopeIT`, `ApiContractIT`, kiến trúc xanh; web vitest `src/features/relatives` 56/56, lint xanh.

## Bổ sung 2026-12-05 (test luồng BF-12, Q-504)

- [x] T115 Mẫu phiếu đăng ký người thân PDF `GET /residents/{residentId}/family-registration-forms/document` (FR-087, Q-504): người cao tuổi, người đại diện, bảng người thân Hiệu lực theo thứ tự liên hệ với ô đánh dấu "Xem sức khỏe", "Đăng ký thăm", "Được phép đón", ghi chú điều kiện có tác dụng, ô ký người đại diện và Hành chính; cùng quyền ghi phiếu đăng ký (`FAMILY_MEMBER_PERMISSION` CREATE). Dữ liệu mẫu demo `V900_36`: CCCD giả cho người thân mẫu, hai phản hồi Mới. Test viết trước.
  - *(2026-12-05, A)* `RegistrationFormDocument`, `RegistrationFormPdf`, `FamilyMemberController`; `Q_504_RegistrationFormDocumentIT` đỏ (404) rồi xanh; `DemoDataMigrationIT`, `ApiContractIT`, kiến trúc xanh.
- [x] T116 Web, test luồng BF-12 (chủ dự án duyệt làm hết đề xuất audit): màn mẫu "Người thân" thay bằng "Mong muốn khách thăm, người đón" (Trưởng tầng, Điều dưỡng ghi, FR-020a); ô chọn người cao tuổi ghi năm sinh, loại lưu trú, trạng thái; bảng quan hệ thêm cột "Được phép đón", "Tài khoản cổng", chi tiết có nút tạo tài khoản cổng; phiếu đăng ký có nút tải mẫu PDF, quyền đã bật ghi "(đang bật)" và khóa ô; quyền chưa có tác dụng ghi lý do; Đăng ký thăm mở ra lượt trong ngày của cả viện, tab theo trạng thái, lọc người cao tuổi, ô ngày DD/MM/YYYY, khung đăng ký tại quầy chọn người cao tuổi, đổi ngày, chọn sẵn người thân khi chỉ một, ghi số người tối đa (CFG-M10-06); Quy trình đón lọc loại đón theo loại lưu trú, ô loại giấy tờ, chọn sẵn nhân viên bàn giao khi chỉ một, danh sách trống có lối lập ngoại lệ; đầu màn Người thân và quyền, Quy trình đón có việc Chờ xác nhận của cả viện; khung ở lại chọn sẵn người thân, ghi số đêm và cách tính phí, nhắc hỏi người cùng phòng; Phản hồi có nút "Ghi phản hồi của người thân" (Hành chính, FR-058), mặc định "Cần xử lý", nút lọc có số đếm.
  - *(2026-12-05, A)* Vitest `src/features/relatives`, `accounts`, `common/layout` 128, `App`, `rootPage` 10 xanh; lint, build xanh. Cột "Tài khoản cổng" khớp theo `familyMemberId` qua các trang `GET /accounts?type=FAMILY_MEMBER` (bộ lọc `q` chỉ theo tên đăng nhập, không theo số điện thoại; thấy khi kiểm demo), test `BF12_cotTaiKhoanCong_…` đỏ rồi xanh, `src/features/relatives` 61 xanh. Bổ sung cùng ngày (chủ dự án duyệt "Làm hết"): khung ở lại ghi phòng (`GET /residents/{residentId}/location` của 003) và số giường Đang dùng của phòng (`GET /beds?roomId=`; bảng giường chưa trả `occupant` nên không ghi tên người cùng phòng; vai trò không xem được thì ẩn); khung ghi đón hiện giấy tờ đã đăng ký của người đón (từ quan hệ) kèm nút điền khi khớp; Phản hồi có "Cần tôi xử lý" (mặc định cho Trưởng tầng, Điều dưỡng, Hành chính: việc giao cho tài khoản mình hoặc nhóm vai trò mình khi chưa ai nhận), hợp đồng `Feedback` thêm `assigneeRole`, chuyển `assigneeId` từ `FeedbackDetail` lên; test `BF12_truongTangXacNhan_thayPhongVaSoGiuongDangDung`, `BF12_hanhChinhDangKy_thayPhong_phongMotNguoi`, `BF12_chonNguoiDon_hienGiayToDaDangKy_dienNhanh`, `BF12_macDinhCanToiXuLy_…` đỏ rồi xanh; `BR_67_FeedbackIT` thêm khẳng định danh sách trả `assigneeRole`, `assigneeId`.
- [x] T117 App người thân, test luồng BF-12: màn "Gia đình và quyền" (`GET /family-portal/residents/{id}/family-members`) ghi quyền từng người, lý do quyền chưa có tác dụng; đề nghị thay đổi (`POST /right-change-requests`): người đại diện bật, tắt quyền, thêm người đón mới, dấu được tự về, đặt, thôi người đại diện kèm ảnh bằng chứng; người thân khác chỉ tắt quyền của mình (FR-014). Ô "Yêu cầu chờ xác nhận" ghi số việc chờ, màn có câu giải thích. Đăng ký thăm: ngày có thứ, khung hôm nay đã qua giờ mờ đi, số người tối đa. Phản hồi gửi cho người đang chọn, gắn ảnh (`fileIds`).
  - *(2026-12-05, A)* `flutter analyze` sạch; `flutter test test/family` 136 xanh (thêm `family_rights_screen_test` 4, ca mới ở `visit_registration_test`, `feedback_screen_test`, `family_root_test`). Ô "Lịch thăm" mở thẳng màn Đăng ký thăm (đã có lượt thăm của bạn, nút hủy) khi có quyền, sửa ở `family_root.dart`; thiếu quyền vẫn mở `FamilyVisitsTab` để nói lý do. Test `lichTham_coQuyen_moThangManDangKy` đỏ rồi xanh; bỏ ca `lichTham_coQuyen_coNutDangKy` của tab trung gian; `flutter test test/family` 136 xanh.
