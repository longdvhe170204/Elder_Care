---
description: "Danh sách task triển khai feature 004 – Tiếp nhận và lưu trú"
---

# Tasks: Tiếp nhận và lưu trú (004)

**Input**: Tài liệu thiết kế ở `specs/004-admission-residency/` (plan.md, spec.md, research.md T-01 → T-16, data-model.md, contracts/api-004.yaml, contracts/module-interfaces.md, quickstart.md)

**Prerequisites**: 000, 002 đã xong Phase 2; 001 có `resident.api` (SPI `ThamGiaChuyenTrangThai`, `YeuCauDoiMucApi`, `HopDongApi`, `LuotVangApi`); 003 có `PhanBoGiuongLenhApi`, `SucChuaBanTruApi`, SPI `NguonLuuTruChoPhanBo`, `DemLichDenBanTru`.

**Tests**: Bắt buộc (constitution XV). Tên lớp test theo quickstart.md mục 4 và data-model.md mục 15.

**Giai đoạn**: Theo mục "Giai đoạn hiện tại" của CLAUDE.md (constitution IX); task của `mobile/` chỉ làm khi mục đó mở phần mobile, trừ màn mẫu thiết kế.

**Cập nhật 2026-10-22** (plan mục "Cập nhật 2026-10-22"; Q-379, Q-385): sửa câu chữ T039 (điều chỉnh có duyệt thay giao dịch đảo); thêm T106 → T108; Q-387 (chốt sau plan) thêm T109. Không đánh số lại.

## Format: `[ID] [P?] [Story] Mô tả`

## Quy ước đường dẫn

- `BE/` = `backend/src/main/java/com/eldercare/backend/`, `BT/` = `backend/src/test/java/com/eldercare/backend/`, `MIG/` = `backend/src/main/resources/db/migration/`
- Module M02: `BE/admission/{api,dangky,danhsachcho,hopdong,dichvu,thaydoi,vang,ketthuc,quadoi,tinhphi,trangthai,lich}/`
- Web `frontend/src/tinh-nang/{dang-ky-tiep-nhan,danh-sach-cho,hop-dong,dich-vu-don-gia,yeu-cau-thay-doi,vang-mat,ket-thuc-luu-tru,qua-doi}/`; app nhân viên `mobile/lib/nhan-vien/vang-mat/`; app người thân `mobile/lib/nguoi-than/{hop-dong,yeu-cau-thay-doi,luu-tru}/`

---

**Cập nhật 2026-10-18** (plan mục "Cập nhật 2026-10-18"; Q-356, 009 FR-001a): sửa T011, T013, T015 → T019; thêm T016a. Mã task cũ giữ nguyên. Phụ thuộc mới: `NguonYKienApi` (001 T012a).

## Phase 1: Setup

- [x] T001 Tạo khung gói `BE/admission/{api,dangky,danhsachcho,hopdong,dichvu,thaydoi,vang,ketthuc,quadoi,tinhphi,trangthai,lich}/` với `package-info.java` (research T-01)
- [x] T002 [P] Tạo bản giả SPI 004 khai báo (contracts mục 2.1) trong `BT/support/gia004/`: `NguoiDaiDienPort`, `BanGhiDonPort` (012), `TrangThaiDatCocPort` (017), `KyCuoiPort` (010), `TrangThaiCoMatBanTruPort` (005), `MucViecSauQuaDoiPort` (010, 013, 006, 007, 017)

---

## Phase 2: Foundational (chặn mọi user story)

**Purpose**: Khai báo `admission.api`, SPI, sự kiện, bảng khóa theo người, dịch vụ và đơn giá (hợp đồng cần), job hằng ngày khung, bean trạng thái khung.

**⚠️ CRITICAL**: Xong phase này mới làm user story.

- [x] T003 [P] Tạo giao diện công khai `BE/admission/api/`: `HopDongDocApi`, `DonGiaApi`, `NgayLuuTruApi`, `DieuKienTiepNhanApi`, `LuuTruThongKeApi` (016), `DanhSachViecSauQuaDoiApi` (contracts mục 1.2 → 1.6) và SPI `NguoiDaiDienPort`, `BanGhiDonPort` (có `daDung` MANDATORY), `TrangThaiDatCocPort`, `KyCuoiPort` (mọi hàm MANDATORY), `TrangThaiCoMatBanTruPort`, `MucViecSauQuaDoiPort` (contracts mục 2.1)
- [x] T004 [P] Tạo sự kiện `BE/admission/api/sukien/` theo contracts mục 1.8 (gồm `TiepNhanHoanTat`, `HopDongDaDoiTrangThai`, `GiuongTrongCanChonHoSo`, `NgayLuuTruDaDoi`, `LoaiLuuTruDaDoi`, sự kiện nhắc, báo); sự kiện gửi 009 cài `CoYeuCauThongBao` (research T-12)
- [x] T005 Tạo `MIG/V004_01__luu_tru_nct.sql`: `luu_tru_nct` (`nct_id` khóa chính, `da_dong_luc DATETIME(6) NULL` đặt một lần, `phien_ban`) và bảng kỹ thuật `lan_chay_theo_ngay (viec, ngay)` khóa chính hai cột, `nhac_m02 (loai, doi_tuong_id)` khóa chính (data-model mục 2, 11) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `luu_tru_nct` → `trang_thai_nct`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T006 *(2026-11-02: ResidencyLockIT; khóa bằng M02RunStore.lockResident, không dùng TechnicalLocks (plan mục Tích hợp R-15))* Cài `BE/admission/trangthai/internal/KhoaLuuTru.java`: khóa `luu_tru_nct` `FOR UPDATE` cho mọi lệnh 004 trên cùng người; lệnh dẫn tới Hủy tiếp nhận đi qua 001 để chỉ có một thứ tự khóa (research T-03) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `luu_tru_nct` → `trang_thai_nct`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T007 Tạo `MIG/V004_02__dich_vu.sql`: `dich_vu` (`loai ENUM('CHAM_SOC','PHI_LUU_TRU','BUOI_BAN_TRU','PHUC_HOI','HOAT_DONG','DUA_DI_KHAM','TIEM','NGUOI_THAN_O_LAI','SUAT_AN','THUOC_NGUON_VIEN','KHAC')`; `ky_tinh ENUM('THANG','NGAY','BUOI','LAN','DON_VI')`; `CHECK ((loai='CHAM_SOC') = (ma_muc IS NOT NULL))`; cột sinh `muc_hieu_luc` `UNIQUE`; `ten_hieu_luc UNIQUE`) và `phien_ban_don_gia` (`don_gia DECIMAL(15,0) >= 0`; `CHECK (hieu_luc_den IS NULL OR hieu_luc_den >= hieu_luc_tu)`; `da_tham_chieu`; trigger `trg_phien_ban_don_gia_khong_chong`, `trg_phien_ban_don_gia_khong_sua`) (data-model mục 6) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `dich_vu` → `danh_muc_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T008 Cài `BE/admission/dichvu/internal/DonGiaService.java` (`DonGiaApi`: đơn giá tại ngày, đánh dấu `da_tham_chieu`) (research T-05)
- [x] T009 *(2026-11-02: BR_M02_19_CatchUpRunIT)* Cài khung bean `BE/admission/trangthai/internal/ThamGiaM02.java` (`@Order(1)`, `lenhQuanTam` gồm 7 lệnh; `kiemTraChiTiet` cho các kiểu `chiTiet` ở contracts mục 1.1) và khung job `BE/admission/lich/ViecHangNgayM02.java` (00:15 và khi khởi động, ShedLock; chạy bù từng ngày D theo `lan_chay_theo_ngay`; bốn việc `BAO_VANG_DAI`, `HOP_DONG`, `KET_THUC`, `NHAC` đăng ký dần ở các story; `TINH_DIEM`, `NGAY_VANG` bỏ theo Q-394, Q-395) (research T-11; FR-077, BR-M02-19) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `lan_chay_theo_ngay` → `moc_da_nhac`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T010 *(2026-11-02: AdmissionRealBedIT, M02StatusParticipantIT, ResidencyEndingReadApiIT)* [P] Cài SPI M02 cài cho module thấp hơn trong `BE/admission/trangthai/internal/`: `HopDongApi`, `LuotVangApi`, `YeuCauDoiMucApi` (001); `KetThucLuuTruApi` (002); `NguonLuuTruChoPhanBo`, `DemLichDenBanTru` (003) – khung trả dữ liệu từ bảng của các story, hoàn thiện ở story tương ứng (contracts mục 1.1)
- [x] T011 *(2026-11-02: M02ProvidersIT, M02RetentionIT, WaitingListRetentionIT; bằng chứng qua đời do 001 gắn vào M01.DEATH_EVIDENCE nên 004 không có QuyenTepProvider riêng)* [P] Cài provider cho 000/002 trong `BE/admission/trangthai/internal/`: `PhanLoaiTruongProvider` (`TAI_CHINH` cho giá, cọc, dòng ghi đè; `SUC_KHOE` cho `nguyenNhan` qua đời; `y_kien_vao_o` là `CONG_KHAI_NOI_BO`), `LuuTruProvider` theo data-model mục 14, `GanPhamViProvider`, `QuyenTepProvider` (`M02.BAN_SCAN_HOP_DONG`, `M02.BANG_CHUNG_QUA_DOI`) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `y_kien_vao_o` → `ho_so_tiep_nhan`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T012 [P] Test `BT/admission/BR_M02_19_ChayBuIT.java` (đồng hồ giả lập): tắt job 3 ngày rồi chạy → mỗi việc mỗi ngày chạy đúng một lần; chạy lại không trùng

**Checkpoint**: Nền 004 sẵn sàng.

---

## Phase 3: User Story 1 – Đăng ký tiếp nhận và danh sách điều kiện tiếp nhận (Priority: P1) 🎯 MVP

**Goal**: Lượt đăng ký, tiến trình, danh sách điều kiện tiếp nhận khớp lệnh Hoàn tất tiếp nhận của 001 (FR-001 → FR-006, FR-076, BR-M02-15, BR-M02-22).

**Independent Test**: 3 lượt đăng ký (đủ điều kiện; thiếu cọc; nội trú chưa có giường); kiểm danh sách điều kiện và kết quả Hoàn tất tiếp nhận.

### Tests cho User Story 1

- [x] T013 [P] [US1] Test `BT/admission/LuotDangKyIT.java`, `CapNhatLuotDangKyIT.java`, `TienTrinhIT.java`: một lượt mở mỗi người (`UNIQUE nct_dang_mo`); cập nhật có `If-Match` và lý do; `ngay_dang_ky` không đổi khi đã có hồ sơ chờ (BR-M02-15); bổ sung 2026-10-18 `FR_004a_YKienVaoOIT.java`: ghi ý kiến (thiếu nguồn, nguồn người thân không có quan hệ Hiệu lực → 422), ý kiến mới thay thế, cũ vẫn tra được, `UPDATE` trực tiếp bị trigger chặn; Hoàn tất tiếp nhận khi chưa có ý kiến → 200 kèm cảnh báo `CHUA_GHI_Y_KIEN_VAO_O`; khi "Không đồng ý" → cảnh báo `NCT_KHONG_DONG_Y_VAO_O`, lý do lưu ở lịch sử trạng thái của 001, `y_kien_luc_tiep_nhan_id` được đặt (Q1a → Q1c)
- [x] T014 [P] [US1] Test `BT/admission/FR_004_DanhSachKhopLenhIT.java`, `BR_M02_22_MucHopDongIT.java`, `FR_076_CanhBaoChuaVaoOIT.java` (cảnh báo hằng ngày "phí đang tính cho ngày chưa vào ở" khi nội trú chưa Hoàn tất tiếp nhận sau ngày bắt đầu hợp đồng; dừng khi Hoàn tất tiếp nhận, Hủy tiếp nhận hoặc phụ lục đổi ngày bắt đầu; không báo Quản lý viện): danh sách điều kiện bằng `xemDieuKien` của 001 khớp kết quả lệnh, gồm (f) DBR-02 do bean 012 giả trả Chưa đạt khi thiếu người đại diện (Q-343); mức hợp đồng khác mức hiện hành chặn Hoàn tất tiếp nhận (FR-004, FR-025b)

### Implementation cho User Story 1

- [x] T015 [US1] Tạo `MIG/V004_03__luot_dang_ky.sql`: `luot_dang_ky` (`loai_luu_tru_mong_muon ENUM('NOI_TRU_DAI_HAN','NOI_TRU_NGAN_NGAY','BAN_TRU')`, `muc_du_kien`, `trang_thai ENUM('DANG_XU_LY','DANG_CHO','DA_TIEP_NHAN','DA_HUY')`, cột sinh `nct_dang_mo` `UNIQUE`; `y_kien_luc_tiep_nhan_id BIGINT NULL`) và `y_kien_vao_o` (bổ sung 2026-10-18: `y_kien ENUM('DONG_Y','KHONG_DONG_Y','KHONG_BAY_TO_DUOC') NOT NULL`; mẫu cột nguồn 001 data-model mục 6a; `ghi_chu VARCHAR(2000) NULL`; `trang_thai ENUM('HIEU_LUC','DUOC_THAY_THE')`; cột sinh `luot_hieu_luc` `UNIQUE`; trigger chỉ cho `HIEU_LUC → DUOC_THAY_THE`, không xóa) (data-model mục 3) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `luot_dang_ky`, `y_kien_vao_o` → `ho_so_tiep_nhan`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T016 [US1] Cài `BE/admission/dangky/internal/LuotDangKyService.java` (lập khi người Đang tiếp nhận, cập nhật, tiến trình) và `DieuKienTiepNhanService.java` (`DieuKienTiepNhanApi` qua `TrangThaiNguoiCaoTuoiApi.xemDieuKien`, đủ (a) → (f), (f) lấy điều kiện `DBR_02` của 012; cảnh báo FR-076 trên danh sách và nhắc hằng ngày qua việc `NHAC` của `ViecHangNgayM02.java`) (research T-09)
- [x] T016a [US1] Cài `BE/admission/dangky/internal/YKienVaoOService.java`: ghi ý kiến dưới khóa `luu_tru_nct`, kiểm `NguonYKienApi.kiemTra`, thay thế dòng Hiệu lực cũ; đưa ý kiến hiện hành vào `DanhSachDieuKien.yKienVaoO` (FR-001, FR-004a; research T-09a) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `luu_tru_nct` → `trang_thai_nct`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T017 [US1] Cài trong `ThamGiaM02.java` phần `HOAN_TAT_TIEP_NHAN` (điều kiện 004: hợp đồng Hiệu lực, không sớm hơn ngày bắt đầu, mức trùng, đặt cọc qua `TrangThaiDatCocPort`; `canhBao`: `CHUA_GHI_Y_KIEN_VAO_O`, `NCT_KHONG_DONG_Y_VAO_O`, không chặn; tác động: lượt `DA_TIEP_NHAN`, đặt `y_kien_luc_tiep_nhan_id`, phát `TiepNhanHoanTat`) và `HUY_TIEP_NHAN` (lượt `DA_HUY`, hợp đồng Nháp/Chờ ký → `DA_HUY`, đóng hồ sơ chờ) (FR-002, FR-004)
- [x] T018 [US1] Tạo `BE/admission/dangky/web/LuotDangKyController.java`: `POST/GET /luot-dang-ky`, `GET /luot-dang-ky/{id}`, `POST …/{id}/cap-nhat`, `POST …/{id}/y-kien-vao-o` (bổ sung 2026-10-18), `GET …/{id}/dieu-kien-tiep-nhan`, `…/tien-trinh`
- [x] T019 *(2026-11-02: backend xong; còn màn web và app người thân, chờ duyệt bố cục (DESIGN.md mục 14, BL-76))* [P] [US1] Tạo màn web `frontend/src/tinh-nang/dang-ky-tiep-nhan/` (gồm khối ý kiến của người cao tuổi về việc vào ở: ghi, lịch sử, nguồn; danh sách điều kiện hiện ý kiến hiện hành tách khỏi các điều kiện) và test `DieuKienTiepNhan.test.jsx`; app người thân `mobile/lib/nguoi-than/luu-tru/` (tiến trình tiếp nhận) *(2026-11-06 (nhánh impl/004-next, G1 duyệt giao diện): màn web `frontend/src/features/admissions/ApplicationsPage.jsx` (+ `ApplicationParts.jsx`, test `ApplicationsPage.test.jsx` 7 test: bảng lọc theo trạng thái, khung chi tiết có tiến trình, điều kiện tách khỏi ý kiến về việc vào ở, ghi ý kiến, lập, cập nhật; app người thân `mobile/lib/family/admissions/admission_progress_screen.dart` + test 2 test, widget độc lập, gắn điều hướng khi nền của A vào develop)*

**Checkpoint**: Đăng ký và điều kiện tiếp nhận chạy được.

---

## Phase 4: User Story 2 – Danh sách chờ có dấu Ưu tiên (Priority: P1) *(sửa 2026-10-29, Q-394)*

**Goal**: Hồ sơ chờ, dấu Ưu tiên có lý do và nhật ký, danh sách phù hợp khi giường Trống (Ưu tiên trước, rồi ngày đăng ký), Hành chính tự chọn, giữ chỗ, hết hạn giữ chỗ, nhắc xác nhận còn nhu cầu (FR-007 → FR-018, BR-M02-01 → 03, 10).

**Independent Test**: 6 hồ sơ chờ khác mức, ngày, tình huống, giới tính; tua đồng hồ; giải phóng giường → thông báo, danh sách phù hợp, thứ tự.

### Tests cho User Story 2

- [x] T020 *(2026-11-02: kiểm ở WaitingListEntryIT, BR_07_MatchingEntriesIT)* [P] [US2] Test `BT/admission/BR_M02_10_UuTienIT.java`: đánh dấu, gỡ dấu Ưu tiên bắt buộc lý do, có nhật ký; danh sách phù hợp xếp Ưu tiên trước rồi ngày đăng ký (Q-394)
- [x] T021 *(2026-11-09: bỏ mock BedAllocationCommandApi không dùng, BR_07_MatchingEntriesIT xanh với bean thật của 003; 2026-11-02: BR_07_MatchingEntriesIT xanh với BedAllocationCommandApi là mock; chạy lại khi C có bean thật; 2026-11-06: develop 7c482677 vẫn chưa có bean `BedAllocationCommandApi`, chờ C (team-plan mục 8))* [P] [US2] Test `BT/admission/BR_M02_01_DanhSachPhuHopIT.java`, `FR_012_LuotTrongIT.java`, `BR_M02_02_GiuChoIT.java`, `GhiNhanLienHeDongThoiIT.java`: danh sách phù hợp không chọn sẵn; hồ sơ đã liên hệ/từ chối giường bị loại khỏi lượt trống hiện tại; bỏ qua thứ tự phải có lý do; giữ chỗ CFG-M02-02, hết hạn về `DANG_CHO`; hai Hành chính liên hệ cùng giường chỉ một thành công
- [x] T022 [P] [US2] Test `BT/admission/FR_002_TuChoiHuyTiepNhanIT.java`, `BR_M02_03_NhacHoSoChoIT.java`: Từ chối, Hủy chờ đi qua `HUY_TIEP_NHAN` của 001; nhắc cập nhật hồ sơ chờ theo CFG-M02-03

### Implementation cho User Story 2

- [x] T023 [US2] Tạo `MIG/V004_04__danh_sach_cho.sql`: `ho_so_cho` (`trang_thai ENUM('DANG_CHO','DA_LIEN_HE','DA_TIEP_NHAN','TU_CHOI','HUY_CHO')`, `uu_tien BOOLEAN`, `ly_do_uu_tien` bắt buộc khi `uu_tien` (`CHECK`), cột sinh `nct_dang_mo` `UNIQUE`, `CHECK` `giuong_dang_giu_id NOT NULL` khi `DA_LIEN_HE`), `lien_he_giuong` (nhóm 3; `ket_qua ENUM('LIEN_HE','TU_CHOI_GIUONG','HET_HAN')`, `ly_do_khong_theo_thu_tu NULL`) (data-model mục 4; Q-394) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `ho_so_cho` → `ho_so_tiep_nhan`; `lien_he_giuong` → `su_kien_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T024 [US2] *(Bỏ theo Q-394)* Không có `TinhDiemUuTien` và việc `TINH_DIEM`; listener `MucChamSocDaDoi` cập nhật mức chăm sóc của hồ sơ chờ làm ở T025
- [x] T025 *(2026-11-09: bỏ nhánh 503 BED_COMMAND_UNAVAILABLE, dùng bean thật; FR_014_RealBedHoldIT (giữ chỗ, từ chối giường thật) xanh; 2026-11-02: đã cài, test với mock; recordContacted, declineBed trả 503 BED_COMMAND_UNAVAILABLE tới khi C đăng ký BedAllocationCommandApi; 2026-11-06: develop 7c482677 vẫn chưa có bean `BedAllocationCommandApi`, chờ C (team-plan mục 8))* [US2] Cài `BE/admission/danhsachcho/internal/HoSoChoService.java`: đưa vào danh sách, đánh dấu ưu tiên (ghi nhật ký), danh sách phù hợp theo FR-012, FR-010, ghi nhận đã liên hệ, từ chối giường, từ chối, hủy chờ, xác nhận còn nhu cầu; listener `MucChamSocDaDoi`
- [x] T026 [US2] Tạo `BE/admission/danhsachcho/web/HoSoChoController.java`: `/ho-so-cho`, `/{id}`, `/{id}/danh-dau-uu-tien`, các lệnh trạng thái, `GET /giuong/{giuongId}/ho-so-phu-hop` (api-004)
- [x] T027 [US2] Đăng ký phần nhắc hồ sơ chờ (CFG-M02-03, `HO_SO_CHO_CAP_NHAT`, `PHAN_BO_LAI`) vào việc `NHAC` của `ViecHangNgayM02.java`
- [x] T028 *(2026-11-02: chưa làm, chờ duyệt bố cục (BL-76))* [P] [US2] Tạo màn web `frontend/src/tinh-nang/danh-sach-cho/` và test `HoSoPhuHop.test.jsx` (không chọn sẵn, lý do khi bỏ qua thứ tự) *(2026-11-06 (nhánh impl/004-next, G1 duyệt giao diện): `WaitingListPage.jsx`, `WaitingListParts.jsx`, test `WaitingListPage.test.jsx` 5 test: Ưu tiên trước, "từng lưu trú" chỉ hiển thị, hồ sơ phù hợp với giường trống không chọn sẵn, bỏ qua thứ tự cần lý do, gỡ Ưu tiên cần lý do)*

**Checkpoint**: Danh sách chờ chạy độc lập.

---

## Phase 5: User Story 3 – Hợp đồng bị khóa khi có hiệu lực, không chồng thời gian (Priority: P1)

**Goal**: Vòng đời hợp đồng, khóa nội dung ngoài Nháp, duyệt điều khoản khác chuẩn, phiên bản nội dung, nội dung tại ngày D, quá hạn hợp đồng (FR-019 → FR-029, DBR-02, DBR-06, BR-M02-05, 08, 09).

**Independent Test**: Lập Nháp, sửa, gửi ký, thử sửa, ghi nhận đã ký, thử sửa lại; hợp đồng thứ hai chồng thời gian; áp dụng hai phụ lục, hỏi nội dung tại ba ngày.

### Tests cho User Story 3

- [x] T029 [P] [US3] Test `BT/admission/HopDongVongDoiIT.java`, `HopDongKhoaNoiDungDbIT.java`, `DBR_06_HopDongKhongChongIT.java`: mọi chuyển của bảng hợp đồng; trigger chặn sửa nội dung ngoài Nháp (kể cả bảng con); trigger chặn hai Hiệu lực chồng khoảng
- [x] T030 [P] [US3] Test `BT/admission/FR_021_GhiNhanDaKyIT.java`, `XacDinhKhacChuanTest.java`, `DuyetDieuKhoanIT.java`: Ghi nhận đã ký cần người đại diện hiệu lực (DBR-02), ngày ký, bản scan; điều khoản khác chuẩn phải được duyệt cho đúng băm nội dung; sửa sau duyệt làm mất hiệu lực bản duyệt (FR-025a)
- [x] T031 [P] [US3] Test `BT/admission/BR_M02_09_NoiDungTaiNgayIT.java`, `BR_M02_05_NhacHopDongIT.java`, `FR_029_QuaHanHopDongIT.java`: nội dung tại D đúng phiên bản; nhắc hợp đồng sắp hết; dấu quá hạn đặt đúng ngày, báo Quản lý viện khi quá CFG-M02-10

### Implementation cho User Story 3

- [x] T032 [US3] Tạo `MIG/V004_05__hop_dong.sql`: `hop_dong` theo data-model mục 5 (`so_hop_dong VARCHAR(20) UNIQUE`; `ngay_ket_thuc` bắt buộc với `NOI_TRU_NGAN_NGAY` (`CHECK`); `ky_tinh_phi_luu_tru ENUM('THANG','NGAY','BUOI')`; `khoan_dat_coc DECIMAL(15,0) NULL`; `bam_noi_dung CHAR(64)`; `trang_thai ENUM('NHAP','CHO_KY','HIEU_LUC','KET_THUC','CHAM_DUT','DA_HUY')`; `CHECK (trang_thai <> 'CHAM_DUT' OR ly_do_cham_dut IS NOT NULL)`; trigger `trg_hop_dong_khoa_noi_dung`, `trg_hop_dong_khong_chong`), bảng con `hop_dong_dich_vu`, `hop_dong_lich_den` (`hop_dong_chinh_sach_vang` bỏ theo Q-395) (`CHECK (gio_ve > gio_den)`) có trigger khóa khi cha ngoài Nháp, `phien_ban_noi_dung_hop_dong` (nhóm 3; `UNIQUE (hop_dong_id, so_thu_tu)`, `UNIQUE (hop_dong_id, hieu_luc_tu)`) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `phien_ban_noi_dung_hop_dong` → `phien_ban_hop_dong`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T033 *(2026-11-09: vẫn chờ C xác nhận giả định đếm 28 ngày; 2026-11-02: đã cài, test với FakeDayCareCapacity và bản giả 012; kiểm sức chứa dùng giả định đếm 28 ngày, chờ C xác nhận (plan mục Tích hợp R-15); 2026-11-04: `DayCareCapacityApi` thật của 003 đã có trên develop, giả định đếm vẫn chờ C xác nhận (team-plan mục 8))* [US3] Cài `BE/admission/hopdong/internal/HopDongService.java`: lập (có người đại diện qua `NguoiDaiDienPort`), sửa Nháp (`If-Match`), gửi ký (đúng một dòng `CHAM_SOC` và mức trùng, FR-025), trả về nháp, ghi nhận đã ký (phiên bản 0, ghi `don_gia_ghi`, `da_tham_chieu`; bán trú kiểm sức chứa `SucChuaBanTruApi`; research T-10), hủy; khóa `luu_tru_nct`; nhật ký; phát `HopDongDaDoiTrangThai` (research T-04) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `luu_tru_nct` → `trang_thai_nct`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
  - *(2026-11-10, A thay C chốt giả định kỹ thuật)* Đếm sức chứa bán trú trong 28 ngày từ ngày hỏi (lịch theo thứ lặp mỗi 7 ngày nên 28 ngày đủ mọi thứ trong tuần), hoặc tới lịch theo ngày cụ thể xa nhất, như đã cài và test.
- [x] T034 [US3] Cài `BE/admission/hopdong/internal/XacDinhKhacChuan.java` và handler `M02.DUYET_DIEU_KHOAN_HOP_DONG` (`kiemTraDieuKienApDung`: hợp đồng còn Nháp, băm khớp) (FR-025a)
- [x] T035 [US3] Cài `HopDongDocApi` và `HopDongApi` (001) trên `phien_ban_noi_dung_hop_dong` (nội dung tại D: `hieu_luc_tu` lớn nhất `<= D`) trong `BE/admission/hopdong/internal/HopDongDocService.java` **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `phien_ban_noi_dung_hop_dong` → `phien_ban_hop_dong`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T036 [US3] Đăng ký việc `HOP_DONG` (dấu quá hạn, báo CFG-M02-10) và nhắc `HOP_DONG_SAP_HET`, `HOP_DONG_NGAN_NGAY`, `QUA_HAN_HOP_DONG` vào `ViecHangNgayM02.java` (FR-026, FR-029)
- [x] T037 [US3] Tạo `BE/admission/hopdong/web/HopDongController.java`: `/hop-dong`, `/{id}`, `/{id}/dieu-khoan-khac-chuan`, `/gui-duyet-dieu-khoan`, `/gui-ky`, `/tra-ve-nhap`, `/ghi-nhan-da-ky`, `/huy`, `GET /{id}/noi-dung?ngay=`, `GET /{id}/phu-luc`
- [x] T038 *(2026-11-02: chưa làm, chờ duyệt bố cục (BL-76))* [P] [US3] Tạo màn web `frontend/src/tinh-nang/hop-dong/` và test `HopDong.test.jsx` (`truongBiAn` tài chính); app người thân `mobile/lib/nguoi-than/hop-dong/` (người đại diện xem hợp đồng, phụ lục, đặt cọc) *(2026-11-06 (nhánh impl/004-next, G1 duyệt giao diện): `ContractsPage.jsx`, `ContractParts.jsx`, test `ContractsPage.test.jsx` 8 test: nút lệnh theo `allowedCommands`, trường tài chính ẩn theo `hiddenFields`, ghi nhận đã ký cần ngày ký, người đại diện, bản scan; app người thân `mobile/lib/family/admissions/contract_screen.dart` + `contract_test.dart` 4 test, chỉ xem)*

**Checkpoint**: Hợp đồng chạy độc lập.

---

## Phase 6: User Story 4 – Đặt cọc là điều kiện tiếp nhận, trạng thái lấy từ 017 (Priority: P1)

**Goal**: Điều kiện đặt cọc đọc qua `TrangThaiDatCocPort`; đặt cọc sau khi đã lưu trú; sự kiện cho 017, 018 (FR-030 → FR-033b).

**Independent Test**: Hợp đồng có và không yêu cầu cọc; kiểm điều kiện trước và sau khi Kế toán thu cọc ở 017 (bản giả); đảo một lần thu ghi nhầm.

### Tests cho User Story 4

- [x] T039 [P] [US4] Test `BT/admission/DatCocDieuKienIT.java`, `FR_032_DatCocSauLuuTruIT.java`, `SuKien017018IT.java`: điều kiện cọc `CHUA_DAP_UNG`/`DA_DAP_UNG`/`KHONG_YEU_CAU` theo port; điều chỉnh giảm thu cọc có duyệt ở 017 (sửa 2026-10-22, Q-385: không còn giao dịch đảo) làm điều kiện quay lại chưa đạt; phát sự kiện cho 017 và 018 khi hợp đồng, tiếp nhận đổi

### Implementation cho User Story 4

- [x] T040 *(2026-11-09: DepositStatusListener nghe DepositStatusChanged của 017 (đã có trên develop) gọi DepositRecheckService; FR_032_DepositUnmetAfterAdmissionIT, DepositStatusListenerTest xanh; 2026-11-02: điều kiện, endpoint xong; listener chờ sự kiện đổi trạng thái cọc của 017 (E); 2026-11-04: develop chưa có sự kiện này, vẫn chờ E)* [US4] Cài điều kiện đặt cọc trong `ThamGiaM02.java` và endpoint `GET /hop-dong/{id}/dat-coc` trong `HopDongController.java`; listener `TrangThaiDatCocDaDoi` của 017 làm mới màn điều kiện (FR-030 → FR-032)
- [x] T041 [US4] Phát sự kiện cho 017 (hợp đồng, khoản cọc) và 018 (tiếp nhận hoàn tất, hợp đồng; BR-M02-11 → 14 thuộc 018) trong `HopDongService.java` (FR-033a, FR-033b)

**Checkpoint**: P1 hoàn tất: đăng ký → chờ → hợp đồng → cọc → Hoàn tất tiếp nhận.

---

## Phase 7: User Story 5 – Thay đổi lưu trú qua yêu cầu có duyệt thành phụ lục (Priority: P2)

**Goal**: Yêu cầu `M02.THAY_DOI_LUU_TRU` dùng vòng đời 000; phụ lục và giữ giường trong transaction duyệt; áp dụng vào ngày hiệu lực; thay thế bởi đánh giá lại (FR-037 → FR-047, DBR-07, BR-M02-04, BR-M02-16).

**Independent Test**: Ba yêu cầu (đổi mức, gia hạn ngắn ngày, đổi giường khác giá) ngày hiệu lực tương lai; duyệt; tua tới ngày; kiểm phụ lục, nội dung hợp đồng, giường.

### Tests cho User Story 5

- [x] T042 *(2026-11-09: bean thật của 003, BR_09_ApplyAddendumIT xanh; 2026-11-02: phần phụ lục xanh; giữ giường, chuyển giường theo lịch chờ BedAllocationCommandApi (C); 2026-11-06: develop 7c482677 vẫn chưa có bean `BedAllocationCommandApi`, chờ C (team-plan mục 8))* [P] [US5] Test `BT/admission/BR_M02_04_ApDungPhuLucIT.java`, `DBR_07_PhuLucIT.java`, `FR_041_KiemTraKhiDuyetIT.java`: duyệt tạo phụ lục `CHO_HIEU_LUC` và giữ giường (`datTruocChuyenTheoLich`); áp dụng tạo phiên bản nội dung mới, đổi mức qua `MucChamSocApi`, chuyển giường theo lịch; phụ lục không sớm hơn ngày bắt đầu hợp đồng
- [x] T043 *(2026-11-11: nhánh đổi giường qua `BedAllocationCommandApi` thật: điều kiện áp dụng gọi `checkScheduledTransfer(requestId)` thay `checkScheduledReservation` (phân bổ Tương lai đã đặt lúc duyệt tự chặn), `applyScheduledTransfer` nhận 00:00 ngày hiệu lực; `FR_045_BedChangeApplyIT` 2 ca (chuyển đúng ngày, giường mới hết đạt FR-018 → Áp dụng không thành, phụ lục Không áp dụng, phân bổ theo lịch Đã hủy) đỏ rồi xanh cùng 8 IT thay đổi lưu trú; phần trùng thuộc tính ở `FR_046_DuplicateAttributeIT`. Nhánh chuyển gấp `requestCreatedAfterUrgentTransfer` chưa nối: yêu cầu thay đổi lưu trú chưa có trường mang mã phân bổ chuyển gấp, ghi ở team-plan mục 8)* *(2026-11-09: AddendumClosing gọi cancelScheduledAllocation của bean thật, chưa có test cho nhánh đổi giường; 2026-11-02: phần thuộc tính, đổi lịch xanh; 2026-11-04: sửa Nháp xong (`PUT /residency-change-requests/{id}`, `mayActOnDraft` cho Hành chính hoàn thiện Nháp của người đại diện, `FR_039_EditDraftIT`), bỏ pending ở ApiContractIT; còn hủy phân bổ theo lịch chờ C (`BedAllocationCommandApi`))* [P] [US5] Test `BT/admission/FR_046_TrungThuocTinhIT.java`, `ApDungKhongThanhIT.java`, `YeuCauNguoiDaiDienIT.java`, `DoiLichDenIT.java`: hai yêu cầu chờ hiệu lực cùng thuộc tính bị `UNIQUE` chặn khi duyệt; áp dụng không thành → phụ lục `KHONG_AP_DUNG`, hủy phân bổ theo lịch; người đại diện gửi yêu cầu ở Nháp qua app; đổi lịch đến bán trú (BR-M02-16); xác nhận đánh giá lại chuyển yêu cầu đổi mức sang `DUOC_THAY_THE`
- [x] T075 [P] [US5] Test `BT/admission/LaThayDoiNhoTest.java` (bảng: chỉ `DICH_VU` thuộc gói, ảnh hưởng chi phí 0 → đúng; có dịch vụ ngoài gói, có khoản đổi giá, có loại khác → sai) và `BT/admission/FR_043_ThayDoiNhoIT.java`: Hành chính lập rồi tự duyệt thay đổi nhỏ có lý do, nhật ký `tuDuyet`; Hành chính duyệt yêu cầu đổi loại lưu trú, đổi giường cùng giá hoặc thêm dịch vụ ngoài gói → 403; Quản lý viện duyệt mọi loại; hợp đồng đổi giữa lúc gửi và lúc duyệt làm yêu cầu hết là thay đổi nhỏ → Hành chính bị chặn; Hành chính không có trong danh sách nhắc của yêu cầu không phải thay đổi nhỏ (spec 004 US5 #6, #9; FR-043; 000 T105)

### Implementation cho User Story 5

- [x] T044 [US5] Tạo `MIG/V004_06__phu_luc.sql`: `phu_luc_hop_dong` (`yeu_cau_phe_duyet_id NOT NULL UNIQUE`; `loai_thay_doi SET('LOAI_LUU_TRU','MUC_CHAM_SOC','DICH_VU','THOI_GIAN','GIUONG','LICH_DEN')`; `trang_thai ENUM('CHO_HIEU_LUC','DA_AP_DUNG','KHONG_AP_DUNG')`; `CHECK` có `phien_ban_noi_dung_id` khi `DA_AP_DUNG`; trigger chặn sửa nội dung) và `yeu_cau_thay_doi_thuoc_tinh` (cột sinh `khoa = IF(cho_hieu_luc, CONCAT(nct_id,':',thuoc_tinh), NULL)` `UNIQUE`) (data-model mục 7) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `phu_luc_hop_dong` → `phien_ban_hop_dong`; `yeu_cau_thay_doi_thuoc_tinh` → `khoa_ky_thuat`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T045 [US5] Cài handler `BE/admission/thaydoi/internal/ThayDoiLuuTruHandler.java` cho `M02.THAY_DOI_LUU_TRU`: `kiemTraNoiDung`, `kiemTraKhiDuyet`, `khiDuyet` (tạo phụ lục, đặt `cho_hieu_luc`, giữ giường), `kiemTraDieuKienApDung`, `apDung` (phiên bản nội dung mới, `ngay_ket_thuc_hien_hanh`, mức qua 001, giường qua 003, phát `LoaiLuuTruDaDoi`), `chuyenMoRong` `DUOC_THAY_THE`, `gioiHanVaiTroDuyet` (thay đổi nhỏ, FR-043, Q-338; hàm thuần `LaThayDoiNho`), `thayDoiNho` tính lúc đọc, không lưu trong nội dung (research T-06)
  - *(2026-11-17, A, đợt 3; chủ dự án chốt 2026-11-16, duyệt khai báo 2026-11-17)* Đổi bán trú → nội trú kèm giường mới không còn bị chặn `ALLOCATION_NOT_ACTIVE`: `ResidencyChangeRules` gọi `checkFirstAllocationReservation` (lúc áp dụng gọi `checkScheduledTransfer`), `onApprove` gọi `reserveFirstAllocation`, `apply` gọi `applyScheduledTransfer` sau khi ghi phiên bản nội dung mới, `AddendumClosing` hủy phân bổ đặt trước cả khi phụ lục đổi loại lưu trú. Test `FR_041_DayCareToResidentialIT` (1 ca, đỏ rồi xanh: giường có người thì chặn duyệt và không ghi gì; duyệt giữ giường; ngày hiệu lực phân bổ Hiệu lực, hợp đồng có `bedId`, `roomTypeId` của giường mới).
  - *(2026-11-17, A, đợt 3; chủ dự án chốt 2026-11-16)* `AddendumContent`: mọi phụ lục có giường mới (`BED`, bán trú → nội trú kèm giường) đặt `roomTypeId` theo loại phòng của giường mới (trước chỉ nhánh sau chuyển gấp); `previousValue` của `BED` kèm `roomTypeId`. Test `FR_042_AddendumRoomTypeTest` (3 ca, đỏ rồi xanh). Không đổi api.
- [x] T046 [US5] Cài `YeuCauDoiMucApi.thayTheBoiDanhGia` (MANDATORY, qua `YeuCauPheDuyetApi.chuyenMoRong`) và `coYeuCauDoiMucChuaKetThuc`; listener `YeuCauApDungKhongThanh`, `YeuCauDaHuy` đặt phụ lục `KHONG_AP_DUNG` trong `BE/admission/thaydoi/internal/`
- [x] T047 *(2026-11-02: controller xong trừ PUT sửa Nháp (T043); 2026-11-04: PUT sửa Nháp xong; còn màn web, app người thân (BL-76))* [US5] Tạo `BE/admission/thaydoi/web/YeuCauThayDoiController.java` (`/yeu-cau-thay-doi-luu-tru`, `/{id}`), màn web `frontend/src/tinh-nang/yeu-cau-thay-doi/` và app người thân `mobile/lib/nguoi-than/yeu-cau-thay-doi/` *(2026-11-06 (nhánh impl/004-next, G1 duyệt giao diện): `ChangeRequestsPage.jsx`, `ChangeParts.jsx`, test `ChangeRequestsPage.test.jsx` 6 test; app người thân `change_request_screen.dart` + `change_request_test.dart` 3 test (đổi mức chăm sóc, loại lưu trú; loại khác làm tại quầy). api-004 chưa có danh sách yêu cầu thay đổi nên màn mở theo mã yêu cầu, ghi ở team-plan mục 8)*

**Checkpoint**: Phụ lục có ngày hiệu lực chạy độc lập.

---

## Phase 8: User Story 6 – Tạm vắng: tính như ngày lưu trú, giải phóng giường khi cần (Priority: P2) *(sửa 2026-10-29, Q-395)*

**Goal**: Lượt vắng, gia hạn, trở về, chuyển viện; dữ liệu ngày vắng cho 010 (tính như ngày lưu trú, trừ các ngày từ chính ngày giải phóng giường); báo Quản lý viện khi vắng tới CFG-M02-05 ngày; lệnh Giải phóng giường; báo vắng và ngày nghỉ bán trú (FR-048 → FR-061, BR-M02-06, 07, 18).

**Independent Test**: Về nhà 5 ngày, nằm viện 35 ngày; kiểm dữ liệu ngày lưu trú cho 010, giường, thông báo ngày 30, giải phóng giường.

### Tests cho User Story 6

- [x] T048 [P] [US6] *(Bỏ theo Q-395)* Không có bảng chính sách để test tra bảng
- [x] T049 *(2026-11-09: BR_11_ReleaseBedIT dùng giường, phân bổ thật; BR_M02_18, FR_057 đã bị bỏ ở develop d56a6ac3 (giảm test); 2026-11-02: BR_11_ReleaseBedIT, BR_M02_18_CorrectionIT, FR_057 xanh; lệnh giải phóng dùng mock BedAllocationCommandApi, chạy lại khi C có bean thật; 2026-11-06: develop 7c482677 vẫn chưa có bean `BedAllocationCommandApi`, chờ C (team-plan mục 8))* [P] [US6] Test `BT/admission/BR_M02_06_NgayVangTinhPhiIT.java`, `BR_M02_07_GiaiPhongGiuongIT.java`, `BR_M02_18_DinhChinhLuotVangIT.java`, `FR_057_ChuyenVienKhiTamVangIT.java`: ngày vắng nội trú tính như ngày lưu trú; báo Quản lý viện đúng một lần ở ngày CFG-M02-05; giải phóng giường dừng phí lưu trú từ ngày đó; đính chính báo 010 (Q-395)
- [x] T050 [P] [US6] Test `BT/admission/BanTruHeSoIT.java`, `NgayNghiBanTruIT.java`: báo vắng đủ hạn CFG-M02-06; ngày nghỉ bán trú khai báo muộn cần lý do; một ngày nghỉ Hiệu lực mỗi ngày

### Implementation cho User Story 6

- [x] T051 [US6] Tạo `MIG/V004_07__vang_mat.sql`: `luot_vang` (`loai_vang ENUM('VE_NHA','DI_CHOI_GIA_DINH','DI_KHAM_TRONG_NGAY','LY_DO_KHAC','BENH_VIEN')`; `du_kien_tro_lai` bắt buộc trừ `BENH_VIEN` (`CHECK`); `trang_thai ENUM('DANG_MO','DA_DONG')`; cột sinh `nct_dang_mo` `UNIQUE`; `da_bao_quan_ly_luc`, `giai_phong_giuong_luc`, `giai_phong_boi_id`, `ly_do_giai_phong`; trigger `trg_luot_vang_khong_sua`), `lich_su_du_kien_tro_lai`, `bao_vang_ban_tru` (nhóm 3), `ngay_nghi_ban_tru` (`trang_thai ENUM('HIEU_LUC','DA_HUY')`, cột sinh `ngay_hieu_luc` `UNIQUE`) (data-model mục 8; Q-395). Đặt giá trị mới cho CFG-M02-05 (số ngày báo, hai tỷ lệ bán trú) bằng `parameter_history` **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `lich_su_du_kien_tro_lai` → `lich_su_chung`; `bao_vang_ban_tru`, `ngay_nghi_ban_tru` → `luot_vang`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T052 [US6] Cài việc hằng ngày báo Quản lý viện khi lượt vắng tới ngày thứ CFG-M02-05 (một lần, `da_bao_quan_ly_luc`) và `NgayLuuTruApi` cho 010 (ngày vắng, đã giải phóng giường) (Q-395)
- [x] T053 *(2026-11-02: holdBedWhenAbsent luôn giữ, không hạn; AdmissionRealBedIT chuyển viện rồi về giữ đúng giường)* [US6] Cài phần vắng của `ThamGiaM02.java`: `CHO_TAM_VANG` (bản ghi đón qua `BanGhiDonPort` và `daDung`; mở lượt vắng), `CHUYEN_VIEN` (mở/đổi lượt loại `BENH_VIEN`), `GHI_NHAN_TRO_VE` (đóng lượt); cài `giuGiuongKhiVang`, `LuotVangApi.dangMo`
- [x] T054 *(2026-11-09: bỏ nhánh 503, lệnh giải phóng gọi bean thật, kiểm bởi BR_11_ReleaseBedIT; 2026-11-02: đã cài và test với mock; giải phóng giường trả 503 tới khi C đăng ký BedAllocationCommandApi; 2026-11-06: develop 7c482677 vẫn chưa có bean `BedAllocationCommandApi`, chờ C (team-plan mục 8))* [US6] Cài `BE/admission/vang/internal/LuotVangService.java`: gia hạn dự kiến trở lại, Giải phóng giường (chỉ Quản lý viện, kiểm `TaiKhoanApi.coVaiTro(QUAN_LY_VIEN)` trong service vì Trưởng tầng, Hành chính cũng có T ở dòng này, chú thích ⁸, Q-345; `giaiPhongGiuongKhiVang` của 003), báo vắng bán trú, ngày nghỉ bán trú; `DinhChinhDuocProvider` cho `M02.LUOT_VANG` (báo 010 tính lại); `TrangThaiCoMatBanTruPort` dùng cho ngày bán trú
- [x] T055 [US6] Tạo `BE/admission/vang/web/VangController.java`: `/luot-vang`, `/{id}`, `/{id}/gia-han-du-kien`, `/{id}/quyet-dinh-giu-giuong`, `/{id}/dinh-chinh`, `/bao-vang-ban-tru`, `/ngay-nghi-ban-tru`, `/{id}/huy`
- [x] T056 *(2026-11-09: app: form Cho tạm vắng trong resident_status_screen (loại vắng, dự kiến về, bản ghi đón 012, nhân viên bàn giao), cho_tam_vang_test.dart 5 test đỏ rồi xanh; Ghi nhận trở về không cần chi tiết. Lưu ý web StatusTab.jsx còn gửi details rỗng cho Cho tạm vắng; 2026-11-02: backend xong; còn màn web, app (BL-76))* [P] [US6] Tạo màn web `frontend/src/tinh-nang/vang-mat/` và app `mobile/lib/nhan-vien/vang-mat/` (Cho tạm vắng, Gia hạn, Ghi nhận trở về; chỉ trực tuyến) với test `mobile/test/nhan-vien/cho_tam_vang_test.dart`, `gia_han_du_kien_test.dart` *(2026-11-06 (nhánh impl/004-next, G1 duyệt giao diện): màn web `AbsencesPage.jsx`, `AbsenceParts.jsx`, `DayCareTab.jsx`, test `AbsencesPage.test.jsx` 8 test (lượt vắng, gia hạn, Giải phóng giường chỉ Quản lý viện, đính chính, báo vắng bán trú, ngày nghỉ bán trú); app nhân viên `mobile/lib/staff/absences/absences_screen.dart` + `gia_han_du_kien_test.dart` 4 test (xem lượt vắng, gia hạn). Còn app "Cho tạm vắng", "Ghi nhận trở về" (`cho_tam_vang_test.dart`): hai lệnh của 001 đi qua quy trình đón của 012, chờ xác nhận chỗ đặt màn với `lib/staff/pickups/` nên chưa đánh [x])*

**Checkpoint**: Vắng mặt và chính sách phí chạy độc lập.

---

## Phase 9: User Story 7 – Kết thúc lưu trú chỉ hoàn tất khi đủ điều kiện (Priority: P2)

**Goal**: Hồ sơ kết thúc, bảng kỳ cuối nháp ở 010, danh sách điều kiện (a)–(h), bàn giao, ngoại lệ có duyệt, quá ngày dự kiến (FR-062 → FR-068).

**Independent Test**: Hồ sơ kết thúc cho người còn 1 đồ gửi, 1 thuốc gửi, 1 cảnh báo mở → lệnh bị chặn đủ lý do; xử lý từng điều kiện; thử một ngoại lệ có duyệt.

### Tests cho User Story 7

- [x] T057 [P] [US7] Test `BT/admission/HoSoKetThucIT.java`, `DieuKienKetThucIT.java`, `NgoaiLeKetThucIT.java`, `FR_066_KyCuoiIT.java`, `FR_066a_QuaNgayDuKienIT.java`: một hồ sơ mở mỗi người; Bác sĩ lập phải `ly_do_y_te`; lập gọi `KyCuoiPort.taoKyCuoiNhap`, đổi ngày gọi `tinhLai`, hủy gọi `huyMocDung`; điều kiện đọc qua `xemDieuKien`; ngoại lệ có duyệt miễn đúng mã (không có `KT_E_BAN_GIAO`); dấu quá ngày dự kiến đúng ngày

### Implementation cho User Story 7

- [x] T058 [US7] Tạo `MIG/V004_08__ket_thuc.sql`: `ho_so_ket_thuc` (`truong_hop ENUM('HET_HOP_DONG','XUAT_VIEN','CHUYEN_CO_SO','CHAM_DUT_HOP_DONG')`; `CHECK (truong_hop <> 'CHUYEN_CO_SO' OR noi_chuyen_den IS NOT NULL)`; `trang_thai ENUM('DANG_CHUAN_BI','HOAN_TAT','DA_HUY')`; cột sinh `nct_dang_mo` `UNIQUE`), `ban_giao_nct` (nhóm 3; `loai_nguoi_nhan ENUM('NGUOI_THAN','CO_SO_TIEP_NHAN')`), `ngoai_le_dieu_kien` (nhóm 3; `ma_dieu_kien ENUM('KT_A_CHI_PHI','KT_B_DO_GUI','KT_C_THUOC_GUI','KT_D_CANH_BAO_SU_CO','KT_H_QUYET_TOAN')`; `yeu_cau_phe_duyet_id UNIQUE`) (data-model mục 9) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `ho_so_ket_thuc` → `ket_thuc_luu_tru`; `ban_giao_nct`, `ngoai_le_dieu_kien` → `su_kien_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T059 *(2026-11-02: backend xong trừ bàn giao gọi BanGhiDonPort.daDung: api-004 handover không có mã bản ghi đón, chờ quyết định (BL-77); 2026-11-04: vẫn chờ chủ dự án (team-plan mục 8))* [US7] Cài `BE/admission/ketthuc/internal/HoSoKetThucService.java` (lập, đổi ngày, hủy, bàn giao qua `BanGhiDonPort.daDung`; `DinhChinhDuocProvider` cho `M02.BAN_GIAO_NCT`) và handler `M02.NGOAI_LE_KET_THUC` (`quyenTao` gồm Kế toán khi `KT_H_QUYET_TOAN`; `apDung` thêm `ngoai_le_dieu_kien`) (research T-09) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `ngoai_le_dieu_kien` → `su_kien_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-06: A duyệt 004-2, `pickupRecordId` (không bắt buộc, chỉ khi người nhận là người thân) vào thân bàn giao ở api-004; `ResidencyEndingService.recordHandover` kiểm bản ghi qua `PickupRecordPort.validPickupRecord` rồi `markUsed("RESIDENCY_ENDING_HANDOVER", handoverId)` trong transaction của lệnh; không hợp lệ hoặc người nhận là cơ sở thì 422, dùng lần hai thì 409; `ResidencyEndingIT` thêm `FR_063_handoverToFamily_withPickupRecord…`, xanh. Nội dung lưu ở `record_event` (`HandoverContent.pickupRecordId`) nên không có migration)*
- [x] T060 [US7] Cài phần `KET_THUC_LUU_TRU` của `ThamGiaM02.java`: điều kiện (e) bàn giao; `mienDieuKien` từ `ngoai_le_dieu_kien`; tác động: hợp đồng `KET_THUC`/`CHAM_DUT`, hồ sơ `HOAN_TAT`, `luu_tru_nct.da_dong_luc`, phụ lục `KHONG_AP_DUNG`, `dongDoTrangThaiCuoi` cho yêu cầu mở (000); cài `KetThucLuuTruApi`; việc `KET_THUC` và nhắc `QUA_NGAY_DU_KIEN` của job **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `ngoai_le_dieu_kien` → `su_kien_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T061 *(2026-11-02: controller xong; còn màn web (BL-76))* [US7] Tạo `BE/admission/ketthuc/web/KetThucController.java`: `/ho-so-ket-thuc`, `/{id}`, `/{id}/dieu-kien`, `/doi-ngay`, `/huy`, `/ban-giao`, `/yeu-cau-ngoai-le`; màn web `frontend/src/tinh-nang/ket-thuc-luu-tru/` và test `DieuKienKetThuc.test.jsx` *(2026-11-06 (nhánh impl/004-next, G1 duyệt giao diện): `EndingsPage.jsx`, `EndingParts.jsx`, test `EndingsPage.test.jsx` 7 test. api-004 chưa có danh sách hồ sơ kết thúc nên màn mở theo mã hồ sơ, ghi ở team-plan mục 8)*
- [x] T106 [P] [US7] *(Bổ sung 2026-10-22)* Mở rộng `DieuKienKetThucIT`, `NgoaiLeKetThucIT` và thêm `BT/admission/HoSoKetThucDocApiIT.java` (quickstart Q38 → Q42): dòng (h) gộp `KT_H_QUYET_TOAN`, `KT_H_XAC_NHAN_QUYET_TOAN`; ngoại lệ (h) không miễn ý xác nhận; lập ngoại lệ với `KT_H_XAC_NHAN_QUYET_TOAN` → 422; duyệt ngoại lệ phát `NgoaiLeKetThucDaDuyet`; `thongTinQuyetToan` trả đủ trường cả khi qua đời (FR-063 (h), FR-064; 017 FR-022, FR-034)
- [x] T107 *(2026-11-02: backend xong; còn màn web hai ý của (h) (BL-76))* [US7] *(Bổ sung 2026-10-22)* Cài gộp dòng (h) trong màn điều kiện kết thúc, chặn ngoại lệ cho `KT_H_XAC_NHAN_QUYET_TOAN` trong handler `M02.NGOAI_LE_KET_THUC` và phát `NgoaiLeKetThucDaDuyet`; cài `BE/admission/ketthuc/internal/HoSoKetThucDocApiImpl.java` (`dangChuanBi`, `thongTinQuyetToan`, `coNgoaiLeQuyetToanDaDuyet`); màn web `ket-thuc-luu-tru/` hiện hai ý của (h) (research T-09) *(2026-11-06 (nhánh impl/004-next, G1 duyệt giao diện): màn điều kiện nhóm (h) thành hai ý (số dư và tiền cọc đã quyết toán; Kế toán đã xác nhận quyết toán), (e) và ý xác nhận quyết toán không có ngoại lệ, trong `EndingsPage.test.jsx`)*
- [x] T108 [P] *(Bổ sung 2026-10-22)* Khai báo `HoSoKetThucDocApi` và sự kiện `NgoaiLeKetThucDaDuyet` ở `BE/admission/api/`, thêm mã `KT_H_XAC_NHAN_QUYET_TOAN` vào danh sách mã điều kiện kết thúc; cập nhật bản giả `BT/support/fake/admission/` và bản giả bean 017 (T002) trả hai mã (luật "Đổi api") (module-interfaces mục 1.5b, 2.1)

**Checkpoint**: Kết thúc lưu trú chạy với bean giả của module khác.

---

## Phase 10: User Story 8 – Ghi nhận qua đời và danh sách việc sau qua đời (Priority: P2)

**Goal**: Bản ghi qua đời, tác động tức thời, danh sách việc tính từ `MucViecSauQuaDoiPort`, nhắc, đóng hồ sơ (FR-069 → FR-073, BR-M02-21).

**Independent Test**: Ghi nhận qua đời cho người còn đồ gửi, thuốc gửi, chi phí chưa chốt; kiểm tác động, danh sách việc, nhắc, đóng hồ sơ.

### Tests cho User Story 8

- [x] T062 [P] [US8] Test `BT/admission/GhiNhanQuaDoiIT.java`, `DanhSachViecSauQuaDoiIT.java`, `BR_M02_21_NguyenNhanTuVongIT.java`: Hành chính ghi phải có tệp bằng chứng; danh sách việc cập nhật theo port; nhắc `VIEC_SAU_QUA_DOI` tới khi hoàn thành; `nguyenNhan` chỉ vai trò được xem `SUC_KHOE` thấy

### Implementation cho User Story 8

- [x] T063 [US8] Tạo `MIG/V004_09__qua_doi.sql`: `ban_ghi_qua_doi` (nhóm 3; `nct_id UNIQUE`; `nguyen_nhan VARCHAR(2000) NULL`) và `muc_viec_sau_qua_doi` (khóa chính `(ban_ghi_qua_doi_id, ma_muc)`; `ma_muc ENUM('DO_GUI','THUOC_GUI','CHI_PHI_KY_CUOI','CANH_BAO_SU_CO','QUYET_TOAN')`; `trang_thai ENUM('CHUA_HOAN_THANH','HOAN_THANH','KHONG_AP_DUNG')`) (data-model mục 10) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `ban_ghi_qua_doi` → `ket_thuc_luu_tru`; `muc_viec_sau_qua_doi` → `trang_thai_nct`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T064 [US8] Cài phần `GHI_NHAN_QUA_DOI` của `ThamGiaM02.java` (bản ghi qua đời, hợp đồng `CHAM_DUT`, `dongDoTrangThaiCuoi`) và `BE/admission/quadoi/internal/ViecSauQuaDoiService.java` (`DanhSachViecSauQuaDoiApi`; tính lại theo `MucViecSauQuaDoiPort`; đóng hồ sơ khi đủ; nhắc CFG-M02-09) và `DinhChinhDuocProvider` `M02.BAN_GHI_QUA_DOI` (research T-13)
- [x] T065 *(2026-11-02: controller xong; còn màn web (BL-76))* [US8] Tạo `BE/admission/quadoi/web/QuaDoiController.java`: `GET /nguoi-cao-tuoi/{nctId}/ban-ghi-qua-doi`, `POST /ban-ghi-qua-doi/{id}/dinh-chinh`, `GET /nguoi-cao-tuoi/{nctId}/viec-sau-qua-doi`; màn web `frontend/src/tinh-nang/qua-doi/` *(2026-11-06 (nhánh impl/004-next, G1 duyệt giao diện): `DeathsPage.jsx`, test `DeathsPage.test.jsx` 7 test: bản ghi qua đời, nguyên nhân ẩn theo quyền, đính chính, danh sách việc sau qua đời)*
- [x] T109 *(2026-11-02: backend xong; còn nút trên màn web (BL-76))* [US8] *(Bổ sung 2026-10-22, FR-071a, Q-387)* Ngoại lệ mục quyết toán sau qua đời: cột `nct_id`, `ho_so_ket_thuc_id` rỗng được và `CHECK` ở `ngoai_le_dieu_kien` (migration của 004 lúc làm); endpoint `POST /nguoi-cao-tuoi/{nctId}/viec-sau-qua-doi/yeu-cau-ngoai-le-quyet-toan`; handler `M02.NGOAI_LE_KET_THUC` nhận căn cứ danh sách việc sau qua đời; `coNgoaiLeQuyetToanDaDuyet` trả cả hai căn cứ; nút trên màn danh sách việc sau qua đời; test mở rộng `NgoaiLeKetThucIT` (quickstart Q43) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `ngoai_le_dieu_kien` → `su_kien_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-06 (nhánh impl/004-next, G1 duyệt giao diện): nút "Xin ngoại lệ mục quyết toán…" ở `DeathsPage.jsx`, chỉ khi mục quyết toán chưa xong, trong `DeathsPage.test.jsx`)*

**Checkpoint**: Qua đời chạy độc lập.

---

## Phase 11: User Story 9 – Quản lý viện quản lý danh mục dịch vụ và phiên bản đơn giá (Priority: P3)

**Goal**: Lệnh dịch vụ và phiên bản đơn giá; không chồng khoảng; không sửa khi đã tham chiếu; hợp đồng lệch giá (FR-034 → FR-036, DBR-08).

**Independent Test**: Tạo dịch vụ, hai phiên bản đơn giá liên tiếp, thử phiên bản chồng khoảng, thử sửa phiên bản đã áp dụng.

### Tests cho User Story 9

- [x] T066 [P] [US9] Test `BT/admission/DichVuIT.java`, `DBR_08_PhienBanDonGiaIT.java`, `HopDongLechGiaIT.java`: chỉ AC-01; chồng khoảng bị khóa `dich_vu` và trigger chặn; phiên bản đã tham chiếu chỉ được đóng `hieu_luc_den`; một dịch vụ chăm sóc Hiệu lực mỗi mức (Q-297); liệt kê hợp đồng lệch giá **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `dich_vu` → `danh_muc_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**

### Implementation cho User Story 9

- [x] T067 [US9] Cài lệnh dịch vụ (tạo, sửa, ngừng hiệu lực) và phiên bản đơn giá (thêm dưới khóa `dich_vu`, đóng khoảng) trong `BE/admission/dichvu/internal/DichVuService.java` (research T-05) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `dich_vu` → `danh_muc_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T068 *(2026-11-02: controller xong; còn màn web (BL-76))* [US9] Tạo `BE/admission/dichvu/web/DichVuController.java`: `/dich-vu`, `/{id}`, `/{id}/ngung-hieu-luc`, `/{id}/phien-ban-don-gia`, `/{id}/hop-dong-lech-gia`; màn web `frontend/src/tinh-nang/dich-vu-don-gia/` *(2026-11-06 (nhánh impl/004-next, G1 duyệt giao diện): `ServicesPage.jsx`, `ServiceParts.jsx`, test `ServicesPage.test.jsx` 7 test: danh mục, phiên bản đơn giá, hợp đồng lệch giá, ngừng hiệu lực với If-Match theo version)*

**Checkpoint**: Mọi user story của 004 chạy độc lập.

---

## Phase 12: Polish & Cross-Cutting

- [x] T069 [P] Cài `NgayLuuTruApi` (010; chưa vào ở, mốc dừng, ngày qua đời, ngày vắng, bán trú) trong `BE/admission/tinhphi/internal/NgayLuuTruService.java` và test `BT/admission/NgayLuuTruApiIT.java`; cài `LuuTruThongKeApi` (016)
- [x] T070 *(2026-11-03: tên lớp theo mã: `BR_08_ContentAtDateIT`, `ContractSpiEdgeCasesIT` cho API hợp đồng; `AdmissionRealBedIT`, `ContractSpiEdgeCasesIT` cho nguồn lưu trú; `M02StatusParticipantIT`, `M02CommandRollbackIT` cho bảy lệnh và rollback)* [P] Test SPI `BT/admission/HopDongApiSpiIT.java`, `NguonLuuTruChoPhanBoIT.java`, `BeanThamGiaChuyenTrangThaiM02IT.java` (mỗi lệnh, rollback)
- [x] T071 [P] Mở rộng `BT/common/HopDongApiTest.java` với `specs/004-admission-residency/contracts/api-004.yaml`; mở rộng `NhomGhiNhanCoTriggerIT` cho bảng nhóm 3 của 004
- [x] T072 *(2026-11-12: 006 cài `StoredMedicationPostDeathItem` (`STORED_MEDICATION`, cùng điều kiện `KT_C_THUOC_GUI`; hoàn trả, hủy lô, nhận lại lần giao gọi `PostDeathTaskApi.refresh`), `T072_StoredMedicationPostDeathItemTest` đỏ (chưa có lớp) rồi xanh; đủ bản thật năm mục; chạy lại 50 IT admission với bean thật (3 JVM) xanh; test 004 vẫn giữ bản giả mục việc, `DepositStatusPort`, `FakeDayCareAttendance` để đặt Chưa đáp ứng)* *(2026-11-09: ContractTestBase, AbsenceTestBase đã dùng RepresentativePort, PickupRecordPort thật (RelationshipFixtures, dòng pickup_record), xóa FakePickupRecords; DepositStatusPort thật có nhưng test 004 giữ FakeDepositStatuses để đặt Chưa đáp ứng; FinalPeriodPort (010), DayCareAttendancePort (005) chưa có bản thật; 2026-11-02: chờ bản thật của 005, 006, 007, 010, 012, 013, 017; 2026-11-04: develop 62fdb4f2 đã có `RepresentativePort`, `PickupRecordPort` thật (012; 2026-11-06 `BR_66_PickupProcessIT`, `FR_027_PickupRecordExpiryIT` xanh cùng 472 IT admission; test 004 vẫn dùng `FakePickupRecords`, đổi sang bản thật ở dòng team-plan "012 T038"); còn `DepositStatusPort` (E, 017), `FinalPeriodPort` (E, 010), `DayCareAttendancePort` (C, 005), `PostDeathItemPort` (010, 013, 006, 007, 017))* Khi 005, 006, 007, 010, 012, 013, 017 có bản thật, chạy lại test US1, US4, US6, US7, US8 với bean thật thay T002
- [x] T073 *(2026-11-13: chủ dự án (A) nhận tự nghiệm thu kịch bản quickstart và đo SC bằng demo tay, đánh dấu theo yêu cầu của A; phần test tự động theo `clean verify`, `npm test`, `flutter test` ngày 2026-11-12 trên `impl/acceptance-2026-11-12`, ghi ở docs/progress.md)* *(2026-11-09: chạy lại IT admission, unit/arch (trừ SolidArchTest đỏ sẵn của D), vitest, lint, flutter test 483, analyze xanh; còn quickstart mục 3 và đo SC; 2026-11-03: `clean verify`, `npm test`, `flutter test` đã chạy, kết quả ở docs/progress.md; còn kịch bản quickstart và đo SC, cần màn web)* Chạy `./mvnw verify`, `npm test`, `flutter test` và kịch bản quickstart.md mục 3; đo SC theo quickstart mục 5
- [x] T074 *(2026-11-03: đủ test: BR-M02-20 ở `BR_07_MatchingEntriesIT`, DBR-23, DBR-25 ở `DBR_23_25_AuditAndTimeIT`, FR-074, FR-075a ở `ResidencyDayApiIT`, FR-075 ở `FR_004_*`, FR-078 ở `M02EventsTest`; BR-M02-17 đã bỏ theo Q-395)* Rà truy vết data-model mục 15: DBR-02, 06, 07, 08, 23, 25 và BR-M02-01 → 10, 15 → 22 có test; FR chung đã làm trong các task khác mà task chưa ghi số (quyền, nhật ký, thông báo, bảng giao tiếp, số liệu cung cấp…): FR-074, FR-075, FR-075a, FR-078 (bổ sung 2026-10-10) — mỗi FR có task hoặc test tương ứng (constitution XV)
- [x] T110 *(2026-11-02: RecordGroupTriggerIT, M02RecordGroupTriggerIT, SharedKindArchTest; TechnicalLocks không dùng, lý do ở plan)* *(bổ sung 2026-10-29, research R-15 bản 2 của 000)* Khi viết migration và entity của feature, áp data-model mục 0: không tạo các bảng đã gộp, dùng bảng gộp, cột `JSON` và bảng chung (`CatalogApi`, `StatusHistoryApi`, `RecordEventApi`, `SimpleRecordApi`, `ResidentModuleStateApi`, `ReminderMarkers`, `TechnicalLocks`); test bảo vệ nhóm dữ liệu viết cho bảng gộp *(2026-10-30, audit cơ sở dữ liệu F-04, PR #63)* Mọi bảng tạo hoặc gộp khai nhóm dữ liệu: entity bằng `@DataGroup`, bảng JDBC bằng `COMMENT = 'DataGroup=CATALOG|BUSINESS|RECORD|MULTIPLE|TECHNICAL'` (backend/README.md mục 4); bảng `RECORD` có `trg_<bảng>_no_update`, `trg_<bảng>_no_delete`; bảng chứa nhóm 2 và nhóm 3 dùng `@DataGroup(MULTIPLE)`, cột `locked_at`, trigger `trg_<bảng>_row_lock`; dòng bảng chung đặt `entity_type` trùng `RetentionProvider.dataType()` của bản ghi cha; job dùng `SchedulerRuns` (module-interfaces 000 mục 1.8). `RecordGroupTriggerIT` kiểm.

---

## Dependencies & Execution Order

- **Setup → Foundational**: chặn mọi story; Foundational của 004 chặn 005, 010, 012, 017, 018 (cần `HopDongDocApi`, `NgayLuuTruApi`, SPI)
- **US1 (P1)**: sau Foundational
- **US2 (P1)**: sau US1
- **US3 (P1)**: sau Foundational (dịch vụ dữ liệu test); US1 để chạy Hoàn tất tiếp nhận
- **US4 (P1)**: sau US3
- **US5 (P2)**: sau US3
- **US6 (P2)**: sau US3 (dòng ghi đè chính sách)
- **US7 (P2)**: sau US3, US6
- **US8 (P2)**: sau US3
- **US9 (P3)**: sau Foundational; độc lập
- *(2026-10-22)* T108 sớm (017 cần `HoSoKetThucDocApi`); T106, T107 sau T059 → T061

### Parallel Opportunities

- T003, T004, T010–T012 song song
- US2 và US3 song song sau US1; US5, US6, US8, US9 song song sau US3
- Test [P] trong mỗi story song song

## Parallel Example: User Story 3

```text
Task: "T029 HopDongVongDoiIT + HopDongKhoaNoiDungDbIT + DBR_06"
Task: "T030 FR_021 + XacDinhKhacChuanTest + DuyetDieuKhoanIT"
Task: "T031 BR_M02_09 + BR_M02_05 + FR_029"
```

## Implementation Strategy

### MVP First

1. Phase 1–2 → US1 → US3 → US4
2. **Dừng và kiểm chứng**: một người đi từ đăng ký → hợp đồng ký → cọc → Hoàn tất tiếp nhận (001) → phân bổ giường bắt đầu (003)
3. Thêm US2 cho danh sách chờ

### Incremental Delivery

US1 → US3 → US4 → US2 → US5 → US6 → US7 → US8 → US9; mỗi bước chạy `./mvnw verify` và kịch bản quickstart tương ứng.

## Notes

- 004 không tự lập yêu cầu, chi phí, hồ sơ; không đề xuất hồ sơ chờ (Q-306, Q-307)
- Mọi mốc đọc `ThamSoApi` (CFG-M02-02 → 10)
- Bảng kỳ cuối nháp ở 010 là tác động kèm lệnh lập hồ sơ kết thúc (FR-066)

## Phase 13: Convergence

- [x] T111 Sửa 20 lệch hợp đồng `api-004.yaml` ghi ở `backend/src/test/resources/contract/known-mismatches.txt` (mã sửa cho khớp hợp đồng; nếu hợp đồng sai thì hỏi chủ dự án trước khi đổi), xóa đúng từng dòng khi hết lệch, `ApiContractIT` xanh per plan: R-14 so hợp đồng (contradicts)
  - *(2026-11-10, A)* Hết 20 dòng api-004: trường bắt buộc của `AdmissionApplication`, `Service`, `residentId` của cập nhật lượt đăng ký; `ResidencyChangeRequestBody.reference` (schema `ResidencyChangeReference`), `costImpact` thành `List<CostImpactItem>` (runtime cùng dạng mảng). Sửa hợp đồng theo chính quy ước, quyết định đã có: `hiddenFields` cho `Addendum`, `ResidencyChangeRequest` (quy ước đầu api-004), enum `NonStandardTerm.type` chỉ còn `PRICE` (Q-395). `./mvnw clean verify -Dit.forkCount=3` 2026-11-10: unit 1099, IT 662 xanh (21 phút 37 giây).
- [x] T112 Cô lập `FR_076_NotYetAdmittedWarningIT.FR_076_dailyRun_remindsOncePerDay_untilTheStartDateIsNoLongerInThePast` khỏi ngày thật và thứ tự chạy (đỏ ở `clean verify -Dit.forkCount=3` 2026-11-09 và khi chạy qua nửa đêm, chạy riêng xanh) per FR-076, plan: quy ước test R-14 của 000 (partial)
  - *(2026-11-10, A)* `FR_076_NotYetAdmittedWarningIT` ghim đồng hồ 10:00 của ngày hiện tại trước khi chạy job, `today()` của test và ngày của job luôn trùng. `./mvnw clean verify -Dit.forkCount=3` 2026-11-10: unit 1099, IT 662 xanh (21 phút 37 giây).
- [x] T113 *(Bổ sung 2026-11-17, chủ dự án duyệt đề xuất A; DESIGN.md 5.3)* Web: màn "Hồ sơ tiếp nhận" (`features/admissions/AdmissionWorkspacePage`, khóa `admission-workspace`, màn con của Đăng ký tiếp nhận): các bước BF-01 chia giai đoạn, trạng thái từ `/progress` và `/admission-conditions` (ADM_A → ADM_F), nút mở form đang có (hồ sơ, ý kiến, phân bổ giường, hợp đồng) hoặc màn sở hữu (người thân, đặt cọc, khai báo cư trú, kế hoạch chăm sóc); cột điều kiện Hoàn tất. Không đổi hợp đồng, không đổi nghiệp vụ. Kho web nhánh `impl/ui-admission-dashboard-nav`; `AdmissionWorkspacePage.test.jsx` 5 ca, `ApplicationsPage.test.jsx` thêm 1 ca, đỏ rồi xanh.
- [x] T114 *(Bổ sung 2026-11-17, chủ dự án yêu cầu; DESIGN.md 5.3, 6.14.1)* Web: bấm tên người cao tuổi ở Đăng ký tiếp nhận mở thẳng màn Hồ sơ tiếp nhận (bỏ khung chi tiết của danh sách; `ApplicationDetail` bỏ vì không còn đường vào); bước thuộc hồ sơ người cao tuổi mở đúng phần của `ResidentDetail` qua `initialPart` (Đồng ý, Sức khỏe, Nguyện vọng, Đánh giá, Trạng thái; tách bước "Nguyện vọng cuối đời, nguyện vọng khi điều trị" khỏi bước hồ sơ sức khỏe ban đầu); đầu màn thêm "Cập nhật đăng ký" (quyền cập nhật, lượt còn mở). Kèm sửa 001 T106: `ResidentDetail` ẩn nhầm phần Sức khỏe với Hành chính (backend bỏ `activeHealthItems` nhưng trả `WRITE_INITIAL_HEALTH_RECORD`, `RECORD_HEALTH_ITEM` theo BR-M01-17), nay hiện khi có một trong hai lệnh. Không đổi hợp đồng, không đổi nghiệp vụ. Kho web nhánh `impl/admission-workspace-direct`; test trước, đỏ 8 ca rồi xanh: `ApplicationsPage.test.jsx` `004_T114_bamTenNguoiCaoTuoi_moThangHoSoTiepNhan` (bỏ hai ca của khung chi tiết, chuyển sang màn Hồ sơ tiếp nhận), `AdmissionWorkspacePage.test.jsx` `004_T114_buoc_<nút>_moDungPhanCuaHoSo` (5 ca), `004_T114_capNhatDangKy_moFormNgayTrenMan`, `FR_004a_ghiYKien_guiNguonVaYKien`, `ResidentDetail.test.jsx` `BR_M01_17_hanhChinhGhiTuKhai_coNutSucKhoe_duBackendAnPhanSucKhoe`; `npm run lint` sạch, `npx vitest run` 1038 test xanh, `npm run build` xanh.
- [x] T115 *(Bổ sung 2026-11-18, chủ dự án yêu cầu)* Web: luồng "Tiếp nhận mới" liền mạch BF-01 bước 1. Tạo hồ sơ người cao tuổi (ở Người cao tuổi, hoặc nút "Tiếp nhận mới" ở Đăng ký tiếp nhận) xong thì cùng khung chuyển ngay sang form lập đăng ký của chính người đó (chỉ hiện họ tên, kèm mã hồ sơ và cảnh báo khi tạo); lưu đăng ký xong mở màn Hồ sơ tiếp nhận của lượt vừa lập. "Lập đăng ký" cho người có sẵn cũng mở Hồ sơ tiếp nhận sau khi lưu. Mỗi bước vẫn do Hành chính bấm lưu (Q-306, Q-307). `features/admissions/NewAdmissionSheet`, `ApplicationParts` tách `ApplicationForm`. Không đổi hợp đồng, không đổi nghiệp vụ. Kho web nhánh `impl/admission-workspace-direct`; test trước, đỏ 3 ca rồi xanh: `ApplicationsPage.test.jsx` `tiepNhanMoi_taoHoSo_sangLapDangKy_luuXongMoHoSoTiepNhan`, `lapDangKy_choNguoiCoSan_luuXongMoHoSoTiepNhan`, `ResidentListPage.test.jsx` `taoHoSo_xongSangLapDangKy_luuXongMoHoSoTiepNhan`; `npm run lint` sạch, `npx vitest run` 1057 xanh, `npm run build` xanh; kiểm trên trình duyệt với backend demo trên máy (`demo.hanhchinh`).
- [x] T116 *(Bổ sung 2026-11-18, chủ dự án yêu cầu)* Web, màn Hồ sơ tiếp nhận: (1) các bước chỉ ghi việc, bỏ dòng vai trò người làm (Hành chính, Bác sĩ, Kế toán…); bỏ thanh "x / 8 bước đã xong" ở đầu màn; bỏ nhóm "Hoàn tất tiếp nhận" (dòng phiếu đối chiếu thuốc và dòng Hoàn tất) vì trùng cột Điều kiện Hoàn tất tiếp nhận, màn không còn gọi `/progress`; (2) bước mở một phần của hồ sơ (Đồng ý, Sức khỏe, Nguyện vọng, Đánh giá, Trạng thái, cả nút Hoàn tất tiếp nhận ở cột điều kiện) mở riêng phần đó bằng `ResidentPartSheet` (tách `PartContent` khỏi `ResidentDetail`, bỏ `initialPart` không còn dùng), đóng là về thẳng màn Hồ sơ tiếp nhận, không qua màn hồ sơ người cao tuổi; "Mở hồ sơ" vẫn mở hồ sơ đầy đủ. Không đổi hợp đồng, không đổi nghiệp vụ. Kho web nhánh `impl/admission-workspace-direct`; test trước, đỏ 6 ca rồi xanh: `AdmissionWorkspacePage.test.jsx` `buoc_<nút>_dongPhan_veThangHoSoTiepNhan` (5 ca), `cacBuoc_khongGhiVaiTroNguoiLam`; `npm run lint` sạch, `npx vitest run` 1063 xanh, `npm run build` xanh; kiểm trên trình duyệt (backend demo trên máy, lượt 4).
- [x] T117 *(Bổ sung 2026-11-19, chủ dự án yêu cầu sửa các điểm nhỏ của audit luồng tiếp nhận 2026-11-18)* Backend: danh sách điều kiện tiếp nhận trả cả cảnh báo lệnh Hoàn tất tiếp nhận sẽ trả (bản đồng ý, hồ sơ sức khỏe, nguyện vọng của 001…) để hiện trước lệnh, bỏ trùng mã (FR-004a; thêm `ResidentStatusApi.previewWarnings`, glossary dòng `ResidentStatusApi`); mô tả điều kiện, cảnh báo ghi tên mức chăm sóc, loại lưu trú tiếng Việt và ngày dd/MM/yyyy (`AdmissionTexts`), mã giữ nguyên; điều kiện giường của 003 khi chưa có phân bổ nào ghi "Chưa phân bổ giường" (mã `RESERVED_BED_NOT_READY` giữ nguyên). Web, màn Hồ sơ tiếp nhận: bước Phân bổ giường chỉ có nút khi điều kiện Chưa đạt, kèm "Mở Danh sách chờ" (BF-01 bước 7b); "Sửa nội dung" hợp đồng nháp mở form ngay trên màn; "Mở Số dư, thu chi" vào thẳng Ghi nhận tiền nộp với người cao tuổi đã chọn sẵn (`BalancePage`, `PaymentRecording` nhận `residentId`); không tải được hợp đồng thì báo, không hiện "Lập hợp đồng". Không đổi hợp đồng REST, không đổi nghiệp vụ. Không điền sẵn "Bắt đầu dự kiến" của phân bổ giường (tránh gợi ý thay người, Q-306). Test trước, đỏ rồi xanh: backend `FR_004_ConditionsMatchCommandIT.FR_004a_warningsOfTheCommand_shownBeforeCommand_withoutDuplicates`, `BR_08_ContractCareLevelIT.BR_08_mismatchText_usesVietnameseLevelNames`, `FR_024_AllocationStatusParticipantIT.FR_023_noAllocationYet_conditionSaysNotAllocated`; web `AdmissionWorkspacePage.test.jsx` `audit_*` (5 ca), `PaymentRecording.test.jsx` `audit_moTuHoSoTiepNhan_chonSanNguoiCaoTuoi`.
- [x] T118 *(Bổ sung 2026-11-20, D đề nghị; FR-043a thu hẹp, FR-043c)* Backend: thay đổi nhỏ không cần xác nhận (`ResidencyChangeHandler.confirmationRequired`); gửi người đại diện xác nhận trên ứng dụng: `POST /residency-change-requests/{id}/send-for-confirmation`, cổng `GET /family-portal/residency-change-confirmations`, `POST …/{id}/accept`, `…/{id}/decline`; lần gửi ở `simple_record` `M02.CHANGE_CONFIRMATION`, sửa nháp thì Bị thay thế; đồng ý thay cho xác nhận kèm bằng chứng ở `checkOnSubmit`; nhắc một lần quá CFG-M15-05 (việc `CHANGE_CONFIRMATION_REMINDER` của `M02_DAILY`); test `FR_043c_PortalConfirmationIT`, `FR_043b_RepresentativeConfirmationIT`
- [x] T119 *(Bổ sung 2026-11-20, FR-043c)* Web, màn Thay đổi lưu trú: nút "Gửi người đại diện xác nhận", trạng thái lần gửi (chờ, đồng ý, không đồng ý kèm lý do, bị thay thế), gửi lại; kho Elder_Care_Frontend
- [x] T120 *(Bổ sung 2026-11-20, FR-043c)* App người thân: danh sách đề nghị chờ xác nhận, màn xem nội dung kèm chi phí, Đồng ý, Không đồng ý kèm lý do, mở từ thông báo (nguồn `M02.CHANGE_CONFIRMATION`); kho Elder_Care_Mobile `lib/family`

## Phase 14: BF-08 sửa đổi (Q-415 → Q-424, chủ dự án chốt 2026-11-20)

Căn cứ: `plan-bf08.md` (cùng thư mục), luong-nghiep-vu.md BF-08, spec FR-043 → FR-043j. Tham số dùng CFG-M02-17, 18 (không dùng lại CFG-M02-14 → 16 đã bỏ theo Q-380; chủ dự án chọn 2026-11-20).

- [x] T121 *(Bước 2, 000)* Bộ máy phê duyệt: SPI `RequestTypeHandler` thêm `readyToApply`, `allowReturnToDraft`, `onReturnToDraft`, `mayCancel`, `checkOnSubmit(request, reason)` (mặc định giữ hành vi cũ); `ApplyTransaction` bỏ qua yêu cầu chưa sẵn sàng; lệnh `RETURN_TO_DRAFT` (`POST /approval-requests/{id}/return-to-draft`), sự kiện `RequestReturnedToDraft`; `submit` nhận lý do tùy chọn; `ApprovalRequestApi.postponeEffectiveDate`; test `RequestTransitionTableTest`, `ApprovalReturnToDraftIT`, `ApplyTransactionNotReadyIT`, `PostponeEffectiveDateIT`, `ApprovalCancelPermissionIT` *(2026-11-21: IT, ArchTest, ModuleBoundaryTest, ApiContractIT xanh, progress.md; còn clean verify toàn bộ trước PR)*
- [x] T122 *(Bước 3)* Phụ lục Chờ ký: migration `V004_07` (trạng thái `PENDING_SIGNATURE`, `CANCELLED`, cột ký, `addendum_no`, `signature_required`, trigger), tham số CFG-M02-17, 18 (`ParameterCode`, chủ dự án cho sửa); lệnh `POST /residency-change-requests/{id}/addendum-signature`; dời ngày hiệu lực khi ký muộn; nhắc ký; test `FR_043d_AddendumSignatureIT`, `AddendumSignatureReminderIT`; sửa IT có sẵn để ký trước khi áp dụng *(2026-11-21: IT, ArchTest, ModuleBoundaryTest, ApiContractIT xanh, progress.md; còn clean verify toàn bộ trước PR; tham số CFG-M02-17, 18 nạp ở V099_09; ca migration điền số phụ lục có sẵn, ca dời giữ giường chưa viết)*
- [x] T123 *(Bước 4)* Trả về nháp, hủy theo FR-043f, thông báo người đại diện (`ResidencyChangeOutcomeNotice`, `ResidencyChangeSubmittedNotice`), người đại diện đã xác nhận trong xác nhận 1a; test `FR_043b_RepresentativeConfirmationIT` (ca mới), `FR_043e_ReturnToDraftIT`, `FR_043f_CancelIT`, `FR_043g_RepresentativeNoticesIT` *(2026-11-21: IT, ArchTest, ModuleBoundaryTest, ApiContractIT xanh, progress.md; còn clean verify toàn bộ trước PR)*
- [x] T124 *(Bước 5)* Ý kiến người cao tuổi (`residency_change_resident_opinion`, `GET|POST …/resident-opinions`, cảnh báo `RESIDENT_OPINION_MISSING`, `RESIDENT_OPINION_OUTDATED`), xác nhận lại yêu cầu qua cổng (`residency_change_portal_digest`), thay đổi nhỏ theo hợp đồng hiện hành (bỏ `inPackage` của người lập), mức chăm sóc theo đánh giá (`CARE_LEVEL_NOT_FROM_ASSESSMENT`); test `FR_043h_ResidentOpinionIT`, `FR_043i_PortalReconfirmIT`, `FR_043_MinorChangeIT` (ca mới), `FR_043j_CareLevelFromAssessmentIT` *(2026-11-21: IT, ArchTest, ModuleBoundaryTest, ApiContractIT xanh, progress.md; còn clean verify toàn bộ trước PR)*
- [x] T125 *(Bước 6, 001 và 005)* Quyết định khi gia đình không đồng ý đổi mức (001 FR-036b): bảng `care_level_change_decision`, `POST|GET /residents/{residentId}/care-level-change-decisions`, dừng nhắc, nhắc ngày xem lại; `care.api.CareRiskAgreementApi`; test `CareLevelKeepDecisionIT`, `CareLevelLeaveDecisionIT` *(2026-11-21: IT, ArchTest, ModuleBoundaryTest, ApiContractIT xanh, progress.md; còn clean verify toàn bộ trước PR; cổng thỏa thuận là resident.api.spi.CareRiskAgreementPort do 005 cài)*
- [x] T126 *(Bước 7, 8)* Thông báo mới (spec 009 bảng FR-043); không báo lặp xem xét kế hoạch khi phụ lục đổi mức áp dụng (005 FR-011, Q-423); test `CarePlanReviewDedupIT`, `FR_070_FinalStateClosingIT` (ca phụ lục Chờ ký) *(2026-11-21: IT, ArchTest, ModuleBoundaryTest, ApiContractIT xanh, progress.md; còn clean verify toàn bộ trước PR)*
- [ ] T127 *(Bước 9, Đợt 2, chưa làm)* Chênh lệch giá khi chuyển giường gấp (Q-424 (c)) ở `billing`; test `UrgentTransferFeeIT`
- [ ] T128 *(Bước 10)* Web (kho Elder_Care_Frontend): W1 → W14 của `plan-bf08.md`; `npm run lint`, `npm test`, `npm run build` *(2026-11-20: W1 → W11, W13, W14 xong, nhánh `fix/residency-change-approval-content`; `ChangeRequestsBf08.test` 8, `CareLevelDecision.test` 3, `ChangeRequestsPage.test` 19 xanh; lint, build xanh. W12 còn: hộp thông báo nhân viên chưa truyền `onNavigate` (team-plan mục 8, A))*
- [ ] T129 *(Bước 10)* App người thân (kho Elder_Care_Mobile): M1 → M4 của `plan-bf08.md`; `flutter analyze`, `flutter test` *(2026-11-20: M1, M1a, nhãn của M2 xong; `flutter analyze` sạch, `test/family/admissions` 19 xanh. Còn: M2 nguồn dữ liệu phụ lục qua cổng, M3 mở từ thông báo, chờ endpoint cổng (team-plan mục 8, C); 2026-11-21: M3 xong (thông báo nguồn M02.RESIDENCY_CHANGE mở "Đề nghị đã gửi", `ChangeRequestHistoryFromNotice`; test_family 96 xanh, analyze sạch); còn M2 nguồn phụ lục qua cổng, chờ endpoint cổng 012 (ngoài mục 0a))*
- [ ] T130 *(R22, Q-445, FR-043l; 2026-11-23)* Loại thay đổi "Giường" đổi tên hiển thị thành "Loại phòng"; chặn giường cùng loại phòng 422 `BED_CHANGE_SAME_ROOM_TYPE` (`ResidencyChangeHandler.roomTypeConditions`, kiểm cả khi gửi duyệt, duyệt; không xét giường đầu tiên khi bán trú sang nội trú, yêu cầu sau chuyển gấp, hợp đồng chưa ghi loại phòng); test `FR_043l_RoomTypeChangeIT` (3 ca); `FR_043k` sửa gợi ý RESIDENCY_FEE. Web: chọn loại phòng mới rồi giường thuộc loại đó (`ChangeParts.jsx`), nhãn "Loại phòng" (`admissionLabels.js`, `changeRequestRules.js`), test `R22_loaiPhong_…` trong `ChangeRequestsPage.test.jsx`. *Đã viết mã và test, chưa chạy: cần `spotless:apply`, IT nhóm đổi lưu trú, `npm test`.*
- [x] T130 *(R21, Q-426, FR-043k)* Loại thay đổi Dịch vụ chỉ thêm 4 loại (phục hồi chức năng, hoạt động, đưa đi khám, tiêm), bớt mọi dòng (trừ dịch vụ chăm sóc, Q-297); 422 `SERVICE_TYPE_NOT_REGISTRABLE`, 409 cùng mã khi gửi duyệt, duyệt; web W15; test `FR_043k_RegistrableServiceTypeIT` *(2026-11-21: IT 004 nhóm BF-08 xanh, ApiContractIT, ArchTest; web admissions xanh; còn clean verify toàn bộ trước PR)*


## Phase 15: Kỳ tính phí theo loại lưu trú (Q-462, chủ dự án duyệt 2026-11-28)

- [x] T131 *(Q-462, FR-019)* Backend: `ContractRules` chặn kỳ tính không hợp loại lưu trú (422 `BILLING_PERIOD_NOT_ALLOWED`); Gửi ký hợp đồng bán trú chặn khi dòng "buổi bán trú" có kỳ tính khác kỳ của hợp đồng (`CONTRACT_DAY_CARE_FEE_MISMATCH`; `ServiceKind` thêm kỳ tính); test `ContractRulesTest`, IT hợp đồng
- [x] T132 *(Q-462, FR-037)* Backend: yêu cầu đổi loại lưu trú nhận `newValue.residencyFeeBillingPeriod`, bắt buộc khi kỳ hiện hành không hợp loại mới, kỳ mới phải hợp loại mới (422 `BILLING_PERIOD_NOT_ALLOWED`); phụ lục ghi kỳ mới (`AddendumContent`); api-004 mô tả `newValue`; test `ResidencyChangeContent`, `AddendumContent`
- [x] T133 *(Q-462, 010)* Backend `billing`: buổi phát sinh chỉ dùng dịch vụ "buổi bán trú" kỳ tính buổi (dòng của hợp đồng, không thì dịch vụ Hiệu lực duy nhất kỳ buổi), không dùng dòng giá tháng (`DayCareBillingSources.adHoc`); test `DayCareBillingSourcesTest`
- [x] T134 *(Q-462)* Web (kho Elder_Care_Frontend): form hợp đồng cho kỳ tính theo loại lưu trú (dài hạn Tháng; ngắn ngày Tháng, Ngày; bán trú Tháng, Buổi), dòng "buổi bán trú" chọn theo kỳ; form đổi loại lưu trú có ô kỳ tính phí; `npm run lint`, `npm test`, `npm run build`
- [x] T135 *(Q-462, chủ dự án chốt 2026-11-28)* Backend: phí lưu trú theo loại phòng và kỳ tính: `UnitPriceApi.residencyFeeServiceOf(roomTypeId, period)` (004 `ResidencyChangeRules`, `M02AllocationResidencySource`; 010 `CostSourceLookup`, `CostForBalance`); Gửi ký chặn dòng phí lưu trú khác kỳ (`CONTRACT_RESIDENCY_FEE_MISMATCH`); test `CostForBalanceDailyFeeTest`, `Q_462_BillingPeriodIT`
- [x] T136 *(Q-462)* Web: form hợp đồng nội trú gắn phí lưu trú của loại phòng có kỳ tính trùng kỳ đã chọn; test `ContractSheet.test.jsx`

## Phase 16: Phí chăm sóc theo mức, phụ phí chăm sóc, bỏ tiêm (Q-464, chủ dự án chốt 2026-11-29)

- [x] T137 *(Q-464 (4))* Backend: bỏ tiêm: không tạo dịch vụ `INJECTION` (422), `RegistrableServiceTypes` bỏ `INJECTION`; migration `V004_97` chuyển dịch vụ tiêm đang có sang Ngừng hiệu lực; demo; test `FR_043k_RegistrableServiceTypeIT`
- [x] T138 *(Q-464 (2))* Backend: loại dịch vụ `CARE_SUPPLEMENT` (phụ phí chăm sóc, kỳ tính tháng), đăng ký được trong hợp đồng và qua loại thay đổi Dịch vụ; demo `V900_23` thêm các phụ phí theo bảng giá tham khảo
- [x] T139 *(Q-464 (3), 010)* Backend `billing`: nguồn ngày lưu trú và buổi bán trú sinh thêm khoản cho mỗi dòng `CARE`, `CARE_SUPPLEMENT` của hợp đồng (đơn vị `DAY:<id>`, `MONTH:<id>`, `SESSION:<id>`), tính như phí lưu trú; test đơn vị và IT
- [x] T140 *(Q-464)* Web: form hợp đồng có mục "Phụ phí chăm sóc" và danh sách "Phí chăm sóc đã gồm"; bỏ tiêm khỏi nhãn, loại thêm được; nhãn nguồn phí dịch vụ tháng ở màn chi phí; `npm run lint`, `npm test`, `npm run build`
- [x] T141 *(Q-464, 012 FR-046)* App người thân (kho Elder_Care_Mobile): màn Hợp đồng hiện "Phí chăm sóc đã gồm" (cùng danh sách với cổng web); test `contract_test.dart`; `flutter analyze`, `flutter test`
- [x] T142 *(Q-464 (6), 017 FR-016)* Backend `billing`: số ngày còn đủ tiền cộng phí chăm sóc theo mức, phụ phí chăm sóc (`CostForBalance.baseDailyFee`); test `CostForBalanceDailyFeeTest`
- [x] T143 *(Q-464 (8), 010)* Backend `billing`: phí lưu trú có dấu "thuộc gói" (dữ liệu cũ, demo `V900_17`) vẫn thu (`SourceCostPricing`); test `Q_464_ContractServiceFeeTest`
- [x] T144 *(Q-466, FR-004c)* Backend `admission`: sự kiện `AdmissionHandoffNotice` (bốn loại), `ContractSentForSignature`; phát bước 1 trong `AdmissionApplicationService.create`, bước 2 → 4 ở `AdmissionHandoffNotices` (nghe `ContractSentForSignature`, `InitialAssessmentConfirmed`, `DepositStatusChanged`); test `Q_466_HandoffNoticesIT`, `AdmissionHandoffNoticesTest`. Web: nguồn `M02.ADMISSION_APPLICATION` mở Hồ sơ tiếp nhận
- [x] T145 *(Q-478, FR-025)* Backend `admission`: lập, sửa hợp đồng chặn khi chưa có đánh giá Đã xác nhận (409 `INITIAL_ASSESSMENT_REQUIRED`) hoặc mức khác mức hiện hành (409 `CARE_LEVEL_NOT_FROM_ASSESSMENT`); bỏ cảnh báo `CONTRACT_NOT_ASSESSED`; fixture `ContractTestBase.residentWithRepresentative` có đánh giá mức Cơ bản; test `Q_478_ContractAfterAssessmentIT`.
- [x] T146 *(Q-479, FR-030)* Backend `admission`: `DepositAmount` tính khoản cần đặt cọc (CFG-M02-19 tháng × phí cố định một tháng) khi lập, sửa Nháp (`ContractService.withDeposit`) và khi áp dụng phụ lục (`ResidencyChangeHandler.recomputeDeposit`, trừ phụ lục tự nêu cọc, hợp đồng cũ không yêu cầu cọc); thân lệnh bỏ `noDepositRequired`, `depositAmount`; tham số `CFG-M02-19` (`V099_15__parameter_q479.sql`); test `Q_479_DepositAmountTest`, `Q_478_ContractAfterAssessmentIT`, `ParameterCodeTest`.
- [x] T147 *(Q-477, FR-034)* Backend `admission`: thuộc tính `includedTasks` của dịch vụ chăm sóc theo mức (chỉ loại `CARE`, tối đa 2000 ký tự); giá trị khởi tạo `V004_100__care_level_included_tasks.sql`, demo `V900_27`.
- [x] T147a *(Q-477, sửa lỗi 2026-11-30)* `V004_100`, `V900_27` ghép danh sách việc bằng `CHAR(10)` không ghi `USING` nên cột JSON lưu chuỗi nhị phân (`base64:type15:…`), web hiện nguyên chuỗi đó: `V004_101__included_tasks_text.sql`, demo `V900_28` giải mã lại thành văn bản. Test `Q_477_IncludedTasksTextIT` (đỏ rồi xanh).
- [x] T148 *(Q-475, FR-043h)* Backend `admission`: ý kiến người cao tuổi ở yêu cầu điều chỉnh có `evidenceFileId`, bằng chứng theo nguồn (422 `OPINION_EVIDENCE_REQUIRED`, `OPINION_NOTE_REQUIRED`), quyền tải tệp `ResidencyChangeOpinionFilePermission`; migration `V004_99__residency_change_opinion_evidence.sql`.
- [x] T149 *(Q-477, Q-478, Q-479, Q-475)* Web: Hồ sơ tiếp nhận đánh số bước theo thứ tự mới, nút "Lập hợp đồng" ghi "Cần đánh giá đầu vào trước" khi chưa có đánh giá; form hợp đồng: mức chăm sóc lấy từ đánh giá (chỉ đọc), bỏ mục Đặt cọc, cọc hiện ở Tóm tắt chi phí, tách "Phụ phí chăm sóc" và "Dịch vụ đi kèm", danh sách việc của mức; form ý kiến ở yêu cầu điều chỉnh có ô tệp bằng chứng theo nguồn; danh mục dịch vụ sửa được danh sách việc. Đã làm 2026-11-30 ở kho web, nhánh `impl/ui-000-menu` (`00b4f98`, `256f017`, `458fa03`); vitest thư mục `admissions`.
- [x] T150 *(Q-482, FR-020, FR-020a, FR-021, chủ dự án chốt 2026-11-30)* Backend `admission`, `billing`, `family`, `common`: bỏ Chờ ký, Gửi ký, Trả về nháp; Ghi nhận đã ký từ Nháp với các kiểm của Gửi ký; sổ cọc mở khi Hiệu lực; `V004_102`; `GET /contracts/{id}/document` (PDF mẫu Bên A, Bên B); `RepresentativePort.activeRepresentatives`; test `Q_482_ContractSigningIT`, sửa các IT dùng Gửi ký (plan mục Q-482).
- [ ] T151 *(Q-482)* Web: khung hợp đồng ở Hồ sơ tiếp nhận bỏ Gửi ký, Trả về nháp; nút "Tải PDF hợp đồng" và "Ghi nhận đã ký" (ngày ký mặc định hôm nay, người đại diện, bản scan) ở hợp đồng Nháp; bước đặt cọc chờ hợp đồng Hiệu lực; chạy `npm run gen:api`.
- [x] T152 *(Q-558, FR-020a, D chốt 2026-12-18)* Backend `admission`: `GET /contracts/{id}/document` cho người đại diện hiệu lực tải bản PDF (người thân khác 403, hợp đồng Nháp 404); test `ContractDocumentIT`
- [x] T153 *(Q-558)* App người thân (kho Elder_Care_Mobile): màn Hợp đồng có nút "Xem bản hợp đồng (PDF)" tải tệp và mở bằng bảng chia sẻ (`share_plus`); test widget
- [x] T154 *(Q-559, FR-043m, D chốt 2026-12-18)* Backend `admission`: lệnh `POST /residency-change-requests/{id}/signing-appointment` (Hành chính, phụ lục Chờ ký, ngày không trước hôm nay), lưu `signing_appointment_date` ở phụ lục, sự kiện `AddendumSigningAppointmentNotice` báo người đại diện, nhật ký; api-004; test
- [x] T155 *(Q-559)* Web: bước Ký phụ lục của yêu cầu thay đổi có "Hẹn ngày ký" gửi gia đình, hiện ngày đã hẹn; app người thân: lịch sử đề nghị hiện ngày hẹn ký; test Vitest, test widget
