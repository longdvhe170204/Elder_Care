---
description: "Danh sách task triển khai feature 006 – Quản lý thuốc"
---

# Tasks: Quản lý thuốc (006)

**Input**: Tài liệu thiết kế ở `specs/006-medication-management/` (plan.md, spec.md, research.md D-01 → D-20, data-model.md, contracts/api-006.yaml, contracts/module-interfaces.md, quickstart.md)

**Prerequisites**: 000, 002 đã xong Phase 2; 001 (`MucSucKhoeApi`, `DiNguyenApi`, `HoSoSucKhoeApi`, `BanDongYApi`, `ThamGiaChuyenTrangThai`, sự kiện dị ứng), 003 (`ViTriApi`), 004 (`MucViecSauQuaDoiPort`, `DonGiaApi`), 005 (`LieuThuocChecklistPort`, `ThoiKhoaBieuNguonPort`) đã có `api`.

**Tests**: Bắt buộc (constitution XV). Tên lớp test theo data-model.md mục 14 và quickstart.md mục 4.

**Giai đoạn**: Theo mục "Giai đoạn hiện tại" của CLAUDE.md (constitution IX); task của `mobile/` chỉ làm khi mục đó mở phần mobile, trừ màn mẫu thiết kế.

## Format: `[ID] [P?] [Story] Mô tả`

## Quy ước đường dẫn

- `BE/` = `backend/src/main/java/com/eldercare/backend/`, `BT/` = `backend/src/test/java/com/eldercare/backend/`, `MIG/` = `backend/src/main/resources/db/migration/`
- Module M07: `BE/medication/{api,danhmuc,donthuoc,lichthuoc,lieu,prn,doichieu,thuocgui,mangtheo,tiepnhanthuoc,trangthai,lich}/`
- Web `frontend/src/tinh-nang/{danh-muc-thuoc,don-thuoc,lich-thuoc,doi-chieu-thuoc,thuoc-gia-dinh-gui,thuoc-mang-theo,cong-nguoi-than/thuoc}/`; app nhân viên `mobile/lib/nhan-vien/{vong-phat-thuoc,xac-nhan-lieu,dong-bo,thuoc-mang-theo,thuoc-gia-dinh-gui,xem-lai-lieu}/`; app người thân `mobile/lib/nguoi-than/thuoc/`

---

**Cập nhật 2026-10-18** (plan mục "Cập nhật 2026-10-18"; 009 FR-001a): sửa T004. Mã task cũ giữ nguyên.

**Cập nhật 2026-11-28 (Q-461, chủ dự án)**: viện không kê đơn nội bộ và không cấp thuốc. Giữ nguyên mã task đã xong; ý nghĩa mới: (1) T014, T016 (nhập đơn): đơn nội bộ và nguồn viện bị chặn 409 (`INTERNAL_PRESCRIBING_DISABLED`, `FACILITY_SUPPLY_DISABLED`), thêm loại kê `FAMILY` (hướng dẫn của người đại diện, chỉ PRN, thuốc không kê đơn; migration `V099_13`); (2) US9, T061 → T065 (tiếp nhận thuốc cung ứng) và T057 phần 019: lệnh ghi bị chặn 409 `FACILITY_SUPPLY_DISABLED`, dữ liệu cũ chỉ để xem; web bỏ màn Tiếp nhận thuốc, app bỏ màn tiếp nhận thuốc cung ứng; (3) T025, BR-M07-14 (tính phí theo liều) chỉ còn áp cho đơn nguồn viện có từ trước. Cờ danh mục `allowInternalPrescribe` nay là "thuốc không kê đơn" (chưa đổi tên). Căn cứ: nghiep-vu.md 11.1, 11.4, 11.6 (BR-M07-05, 24, 33), 11.7, Q-461; spec 006 FR-005, FR-006, FR-054, FR-055.

## Phase 1: Setup

- [x] T001 Tạo khung gói `BE/medication/{api,danhmuc,donthuoc,lichthuoc,lieu,prn,doichieu,thuocgui,mangtheo,tiepnhanthuoc,trangthai,lich}/` với `package-info.java` (research D-01)
- [x] T002 [P] Tạo bản giả SPI 006 khai báo trong `BT/support/gia006/`: `DieuDuongCaPort` (008), `ChuyenDiThuocPort` (014), `DeNghiMuaHoPort` (010); công tắc `/api/v1/kiem-thu/gia-lap/{module}` (contracts mục 2.1)

---

## Phase 2: Foundational (chặn mọi user story)

**Purpose**: Khai báo `medication.api`, sự kiện, danh mục thuốc, bảng khóa theo người, khung hai job.

**⚠️ CRITICAL**: Xong phase này mới làm user story.

- [x] T003 [P] Tạo giao diện công khai `BE/medication/api/`: `DonThuocApi`, `LichThuocApi`, `LieuBanGiaoApi`, `MangThuocChuyenDiApi`, `ThuocGiaDinhGuiApi`, `ThuocCongNguoiThanApi`, `ThuocThongKeApi` (contracts mục 1.2 → 1.8) và SPI `DieuDuongCaPort`, `ChuyenDiThuocPort`, `DeNghiMuaHoPort` (mục 2.1) (research D-02)
- [x] T004 [P] Tạo sự kiện `BE/medication/api/sukien/` theo contracts mục 1.9 (yêu cầu cảnh báo, nhắc, thông báo, `SuKienTinhPhiThuoc` mang loại nguồn và id); sự kiện gửi 009 cài `CoYeuCauThongBao` (research D-17); bổ sung 2026-10-18 (009 FR-001a): sự kiện có người nhận là người thân khai `doiTuongThongTin` theo research D-17, test hợp đồng kiểm mọi yêu cầu tới người thân có đối tượng
- [x] T005 Tạo `MIG/V006_01__nen_m07.sql`: `thuoc_nct` (`nct_id` khóa chính; `han_doi_chieu`; `ly_do_doi_chieu ENUM('TIEP_NHAN','TRO_VE_BENH_VIEN') NULL` (chỉ hai lý do có hạn; phiếu theo yêu cầu chuyên môn không dùng, Q-340); `da_canh_bao_doi_chieu_luc`; `phien_ban`), `lan_chay_m07 (viec, moc)` khóa chính hai cột, `thuoc` (mẫu nhóm 1; `UNIQUE (ten, ham_luong, dang_bao_che)`; `cua_so_truoc_phut`, `cua_so_sau_phut SMALLINT NULL` – rỗng dùng CFG-M07-01; `kiem_soat_dac_biet BOOLEAN`), `thuoc_hoat_chat (thuoc_id, di_nguyen_id)` khóa chính hai cột (data-model mục 2, 3)
- [x] T006 Cài danh mục thuốc (AC-01; tạo, sửa, ngừng hiệu lực; xóa bị chặn khi có đơn bằng `ON DELETE RESTRICT`; dấu "chưa có mục vật phẩm" qua `DonGiaApi.thuocNguonVien`) trong `BE/medication/danhmuc/internal/ThuocService.java` và `BE/medication/danhmuc/web/ThuocController.java` (`/thuoc`, `/{id}`, `/{id}/ngung-hieu-luc`) (FR-001 → FR-003; research D-04)
- [x] T007 Cài `BE/medication/trangthai/internal/KhoaThuoc.java` (khóa `thuoc_nct` theo research D-03) và khung job `BE/medication/lich/ViecTheoPhutM07.java` (mỗi phút, ShedLock, chạy bù) và `ViecHangNgayM07.java` (`lan_chay_m07`) – việc đăng ký ở các story (research D-19)
- [x] T008 [P] Cài provider cho 000/002 trong `BE/medication/trangthai/internal/`: `PhanLoaiTruongProvider` (`SUC_KHOE` cho thuốc, hoạt chất, liều, đường dùng, ghi chú, phản ứng, lý do, vấn đề, dòng phiếu, tên thuốc gửi), `LuuTruProvider` theo data-model mục 13, `GanPhamViProvider`, `QuyenTepProvider` (`M07.ANH_DON_THUOC`, `M07.ANH_CAN_CU`, `M07.ANH_THUOC_GUI`)
- [x] T009 [P] Tạo màn web `frontend/src/tinh-nang/danh-muc-thuoc/`

**Checkpoint**: Nền 006 sẵn sàng.

---

## Phase 3: User Story 1 – Nhập đơn thuốc, kiểm trùng hoạt chất và dị ứng (Priority: P1) 🎯 MVP

**Goal**: Đơn định kỳ và PRN, nội bộ hoặc bên ngoài; `KiemTraDonMoi` trả vấn đề cần lý do; quyền kê; listener dị ứng mới (FR-004 → FR-013, BR-M07-05, BR-M07-06, BR-M06-05 phần 006).

**Independent Test**: A dị ứng Penicillin, đang dùng Amlodipin 5 mg; nhập Amoxicillin (xung đột dị ứng), thuốc phối hợp chứa amlodipin (trùng hoạt chất) và một đơn hợp lệ.

### Tests cho User Story 1

- [x] T010 [P] [US1] Test đơn vị `BR_30_DuplicateIngredientAllergyTest.java` (trùng hoạt chất, xung đột dị ứng, dị ứng "khác" cần xem)
- [x] T011 [P] [US1] Test `BR_25_PrescriberAuthorityIT.java`, `FR_012_NewAllergyIT.java`, `PrescriptionTriggerIT.java`: kê đơn nội bộ chỉ Bác sĩ có giấy phép; đơn bên ngoài bắt buộc cơ sở, người kê, ngày kê; vấn đề phải có lý do xác nhận; dị ứng mới ghi ở 001 tạo yêu cầu cảnh báo và báo `daKiemTra`; trigger khóa trường đơn đã lưu
- [x] T012 [US1] Tạo `V006_02__prescription.sql`: `prescription`, `prescription_active_ingredient`, `prescription_issue`, `prescription_basis`, triggers `trg_prescription_lock`, `trg_prescription_no_delete`
- [x] T013 [P] [US1] Tạo entity `Prescription.java`, `PrescriptionIssue.java`, `PrescriptionBasis.java` và repositories
- [x] T014 [US1] Cài `PrescriptionValidator.java` và `PrescriptionService.java` (nhập đơn `ACTIVE`/`PENDING_ADMISSION`, sửa ghi chú với ETag)
- [x] T015 [US1] Cài listener `PrescriptionAllergyListener.java` (idempotent theo `allergyId`)
- [x] T016 [US1] Tạo `PrescriptionController.java`: `/api/v1/nguoi-cao-tuoi/{nctId}/don-thuoc`, `POST …/don-thuoc/kiem-tra`, `GET/PUT /don-thuoc/{id}/ghi-chu`
- [x] T017 [P] [US1] Tạo màn web `frontend/src/features/medication/PrescriptionPanel.jsx`, `PrescriptionSheet.jsx` (nhập đơn, kiểm tra trùng & dị ứng, xác nhận lý do vấn đề)

**Checkpoint**: Nhập đơn chạy độc lập.

---

## Phase 4: User Story 2 – Lịch thuốc tính từ đơn; xác nhận từng liều trong cửa sổ (Priority: P1)

**Goal**: Lịch là hàm thuần; liều chỉ vật hóa ở đầu cửa sổ hoặc kèm lệnh; Trễ, Bỏ lỡ theo giờ; xác nhận Đã dùng/Từ chối/Không thực hiện; người phụ trách liều tính từ 008; liều chung của tầng; ngoại tuyến; từ chối liên tiếp; sự kiện tính phí (FR-018 → FR-023, FR-026 → FR-029, FR-031 → FR-033, DBR-13, BR-M07-01, 02, 12, 13, 14, 20, 21).

**Independent Test**: Đơn 08:00, 20:00 cho A; lịch hiện đúng các ngày tới; xác nhận 08:00 lúc 08:10; để 20:00 → 20:30 Trễ, 21:00 Bỏ lỡ.

### Tests cho User Story 2

- [x] T018 [P] [US2] Test đơn vị `BR_26_MedicationScheduleTest.java` (ba kiểu tần suất, khoảng vắng) và `BR_27_ConsecutiveRefusalTest.java`
- [x] T019 [P] [US2] Test `DBR_13_UniqueDoseIT.java`, `BR_M07_02_LateMissedIT.java`, `BR_M07_12_SingleConfirmationIT.java`: `UNIQUE (prescription_id, scheduled_time)`; Trễ, Bỏ lỡ (CFG-M07-02) đúng giờ với `dose_result` `MISSED` do Hệ thống; xác nhận lần hai bị chặn
- [x] T020 [P] [US2] Test `FR_026_ConfirmationAuthorityIT.java`, `BR_M07_21_FloorWithoutNurseIT.java`, `AdverseReactionIT.java`, `BR_M07_14_FeeEventIT.java`: điều dưỡng được phân công; liều chung của tầng khi không xác định người phụ trách; tầng không có điều dưỡng báo đầu ca; phản ứng tạo yêu cầu cảnh báo; nguồn viện phát sự kiện tính phí
- [x] T021 [P] [US2] Test `FR_029_TwoOfflineCopiesIT.java`, `FR_029_LateSyncIT.java`: hai thiết bị ghi cùng liều ngoại tuyến → một chấp nhận, một vào xem lại; thuốc kiểm soát đặc biệt bị từ chối ngoại tuyến (BR-M07-20)

### Implementation cho User Story 2

- [x] T022 [US2] Tạo `V006_03__medication_dose.sql`: `medication_dose` (`UNIQUE (prescription_id, scheduled_time)`; `status ENUM(...)`; triggers `trg_medication_dose_terminal_lock`, `trg_medication_dose_no_delete`), `dose_result` (nhóm 3 append-only; triggers `trg_dose_result_no_update`, `trg_dose_result_no_delete`), `dose_review` (nhóm 2)
- [x] T023 [P] [US2] Cài `MedicationScheduleCalculator.java` (hàm thuần; `doseKey = {prescriptionId}-{yyyyMMddHHmm}`), `DoseTransitionTable.java`, `ConsecutiveRefusalCounter.java`, entities `MedicationDose.java`, `DoseResult.java`, `DoseReview.java` và repositories
- [x] T024 [US2] Đăng ký việc theo phút trong `M07JobService.java`: vật hóa liều ở đầu cửa sổ (`DUE`/`SUSPENDED`/`LEAVE_MEDICATION`), `DUE → LATE` (nhắc một lần), `LATE → MISSED` sau CFG-M07-02 (thêm `dose_result` `MISSED`, `SYSTEM`), `SUSPENDED` qua cuối cửa sổ; `PENDING_EFFECTIVE → ACTIVE` của đơn
- [x] T025 [US2] Cài `DoseAssigneeResolver.java` (tính lúc đọc và ghi từ `ShiftNursePort`; liều chung của tầng) và `DoseAdministrationService.java` (`administerDose`, `refuseDose`, `skipDose`; `ConsecutiveRefusalCounter`; phản ứng → yêu cầu cảnh báo; nguồn viện → `MedicationBilledEvent`)
- [x] T026 [US2] Cài `DoseResultOfflineHandler.java` cho `M07.KET_QUA_LIEU` (từ chối thuốc kiểm soát đặc biệt; trùng liều → `dose_review`) và `DoseReviewService.java`
- [x] T027 [US2] Tạo `MedicationScheduleController.java` (`GET /api/v1/nguoi-cao-tuoi/{nctId}/lich-thuoc`, `GET /api/v1/lieu-thuoc/vong-phat-thuoc`, `GET /api/v1/lieu-thuoc/{doseKey}`) và `DoseController.java` (`POST /api/v1/lieu-thuoc/{doseKey}/da-dung`, `/tu-choi`, `/khong-thuc-hien`, `GET /api/v1/xem-lai-lieu`, `POST /api/v1/xem-lai-lieu/{id}/ket-qua`); cài `DefaultMedicationScheduleApi.java`, `MedicationChecklistPortAdapter.java` (`LieuThuocChecklistPort`, `ThoiKhoaBieuNguonPort`)
- [x] T028 [P] [US2] Tạo app `mobile/lib/nhan-vien/vong-phat-thuoc/` (tải, lưu ngoại tuyến, dấu "chưa cập nhật", chặn kiểm soát đặc biệt), `xac-nhan-lieu/`, `dong-bo/`, `xem-lai-lieu/` và test `mobile/test/nhan-vien/ket_qua_dong_bo_thuoc_test.dart` (BR-M15-20), `vong_phat_thuoc_ngoai_tuyen_test.dart`
  - Làm 2026-11-05 (D): `mobile/lib/staff/medication/` (plan mục "T028 app nhân viên"); test `test/staff/medication/medication_round_offline_test.dart` (vong_phat_thuoc_ngoai_tuyen), `medication_sync_result_test.dart` (ket_qua_dong_bo_thuoc, BR-M15-20), `dose_review_screen_test.dart` 13/13 xanh. Màn chưa gắn vào thanh dưới `staff_root.dart` (A, team-plan mục 8).
- [x] T029 [P] [US2] Màn web `frontend/src/features/medication/MedicationPage.jsx`, `DoseSheet.jsx`, `DoseTags.jsx` (lịch người cao tuổi, vòng phát thuốc web, xác nhận liều)

**Checkpoint**: Phát thuốc và xác nhận chạy độc lập, kể cả ngoại tuyến.

---

## Phase 5: User Story 3 – Đổi liều bằng đơn thay thế, ngừng, gia hạn, hết hạn (Priority: P1)

**Goal**: Không sửa đơn; đổi liều tạo đơn thay thế trỏ đơn cũ trong một transaction; tạm dừng/tiếp tục/ngừng có căn cứ cơ sở kê; gia hạn; hết hạn hằng ngày, nhắc trước (FR-014 → FR-017, DBR-14, BR-M07-07, 08, 15, 16).

**Independent Test**: Amlodipin 5 mg 08:00; thử sửa thành 10 mg bị chặn; Đổi liều từ 14:00 → đơn cũ Đã ngừng, đơn mới Hiệu lực trỏ về đơn cũ, liều 08:00 hôm nay vẫn giữ.

### Tests cho User Story 3

- [x] T030 [P] [US3] Test `BT/medication/DBR_14_DonThayTheIT.java`, `BR_M07_07_DoiLieuIT.java`, `BR_M07_15_HuyDoiLieuIT.java`, `BR_M07_16_CanCuCoSoKeIT.java`, `BR_M07_08_HetHanDonIT.java`: đổi liều ngay và tương lai; liều chưa đóng của đơn cũ → `DA_HUY`; ngừng đơn thay thế Chờ hiệu lực; đơn bên ngoài cần căn cứ cơ sở kê khi tạm dừng/ngừng/gia hạn/đổi liều; hết hạn đúng ngày và nhắc trước
- [x] T030b [P] [US3] Test đơn vị `PrescriptionLifecycleTest.java`: test đầy đủ 6 ca nghiệp vụ đổi liều, hủy đổi liều, căn cứ cơ sở kê, gia hạn

### Implementation cho User Story 3

- [x] T031 [US3] Cài các lệnh tạm dừng, tiếp tục, ngừng (ngay hoặc `ngung_tu`), đổi liều (ngay hoặc tương lai; `thay_the_cho_id`; chuyển liên kết thuốc gửi sang đơn mới), gia hạn trong `DonThuocService.java`; ghi `can_cu_co_so_ke` khi đơn bên ngoài; hủy liều đã vật hóa của đơn kết thúc (research D-05)
- [x] T032 [US3] Đăng ký việc theo phút `ngung_tu` và việc hằng ngày `HET_HAN_DON`, `NHAC_HET_HAN_DON` (`da_nhac_het_han_luc`) (FR-017)
- [x] T033 [US3] Bổ sung endpoint `POST /don-thuoc/{id}/tam-dung`, `/tiep-tuc`, `/ngung`, `/doi-lieu`, `/gia-han` vào `DonThuocController.java`; màn web chuỗi thay thế trong `frontend/src/tinh-nang/don-thuoc/`

**Checkpoint**: Vòng đời đơn đầy đủ.

---

## Phase 6: User Story 4 – Đối chiếu thuốc khi tiếp nhận và khi trở về từ bệnh viện (Priority: P1)

**Goal**: Đơn Tạm dừng chờ đối chiếu khi Hoàn tất tiếp nhận / Ghi nhận trở về; phiếu do Bác sĩ, Điều dưỡng lập; quy tắc hai người; hạn CFG-M07-05; phiếu lập trước tiếp nhận; đề nghị đính chính phiếu (FR-034 → FR-039, BR-M07-09, 17, 22).

**Independent Test**: A có 3 đơn Hiệu lực, chuyển viện rồi trở về với đơn ra viện 2 thuốc → 3 đơn cũ Tạm dừng, điều dưỡng được báo; lập phiếu, thử gửi khi thiếu dòng; xác nhận bởi người khác.

### Tests cho User Story 4

- [x] T034 [P] [US4] Test `MedicationReconciliationTest.java`: một phiếu mở mỗi người; người xác nhận ≠ người gửi và ≠ người ghi dòng (SC-014); xác nhận áp quyết định từng dòng (Tiếp tục, Ngừng, Thay đổi liều, Thêm mới); đề nghị đính chính và xác nhận đính chính tuân thủ quy tắc hai người
- [x] T060 [P] [US4] Test `MedicationReconciliationTest.java`: lập phiếu theo yêu cầu chuyên môn thiếu lý do → 422; có lý do → `MO`, không đơn nào tạm dừng, liều vẫn chạy, không hạn; gửi thiếu dòng cho đơn Hiệu lực → 409 `THIEU_DONG`; dòng Ngừng thiếu lý do → 409 `THIEU_DONG`; tự xác nhận bị chặn (Q-55)

### Implementation cho User Story 4

- [x] T035 [US4] Tạo `V006_04__medication_reconciliation.sql`: `medication_reconciliation` (`reason ENUM('ADMISSION','HOSPITAL_RETURN','PROFESSIONAL_REQUEST')`; `status ENUM('OPEN','PENDING_CONFIRMATION','CONFIRMED','CANCELLED')`; `uq_recon_open_resident`; trigger `trg_reconciliation_lock`), `reconciliation_item`, `reconciliation_correction_request`
- [x] T036 [US4] Cài `MedicationReconciliationService.java`: lập phiếu, cập nhật dòng (`If-Match`), gửi xác nhận kiểm đủ dòng, trả lại, xác nhận áp quyết định từng dòng trong một transaction, đề nghị đính chính và xác nhận đính chính
- [x] T037 [US4] Cài phần đối chiếu của bean `ThamGiaM07.java`: `HOAN_TAT_TIEP_NHAN`, `GHI_NHAN_TRO_VE` từ bệnh viện; việc theo phút đặt `overdue_at` và cảnh báo *(2026-11-08: `ReconciliationDeadlines` (tạm dừng đơn, đặt hạn CFG-M07-05, cảnh báo quá hạn một lần, gỡ hạn khi xác nhận phiếu) nối vào `MedicationStatusParticipant`, `MedicationReconciliationService.confirm`, `M07JobService`; `BR_31_ReconciliationDeadlineTest` 5, `BR_31_StatusParticipantDelegationTest` 2. Chưa có: yêu cầu 007 đóng cảnh báo `CHUA_DOI_CHIEU` khi phiếu xác nhận (007 chưa có API đóng theo nguồn))*
- [x] T038 [US4] Tạo `MedicationReconciliationController.java`: `POST/GET /api/v1/nguoi-cao-tuoi/{nctId}/phieu-doi-chieu`, `GET /api/v1/phieu-doi-chieu/{id}`, `PUT …/{id}/dong`, `POST …/gui-xac-nhan`, `/tra-lai`, `/xac-nhan`, `/de-nghi-dinh-chinh`, `POST /de-nghi-dinh-chinh-phieu/{id}/xac-nhan`, `/tra-lai`

**Checkpoint**: P1 hoàn tất.

---

## Phase 7: User Story 5 – Liều khi vắng mặt: Tạm dừng hoặc Mang theo (Priority: P2)

**Goal**: Khoảng vắng theo lệnh 001 (tạm vắng, bệnh viện, chuyến đi 014); liều Tạm dừng không nhắc; Mang theo, lần giao, nhận lại, ghi theo báo lại; lệnh không mang thuốc; trạng thái cuối (FR-021, FR-027, FR-047, FR-048 → FR-048b, BR-M07-03, BR-M04-16).

**Independent Test**: A có liều 08:00, 12:00, 20:00; Tạm vắng không mang thuốc 09:00–15:00 → liều 12:00 Tạm dừng, không nhắc; chuyến đi 07:00–13:00 hôm sau → liều 08:00, 12:00 Mang theo.

### Tests cho User Story 5

- [x] T039 [P] [US5] Test `BT/medication/BR_M07_03_VangMatIT.java`, `FR_027_MangTheoBaoLaiIT.java`, `BR_M07_22_NhieuLanGiaoIT.java` (phần giao): liều trong khoảng vắng Tạm dừng/Mang theo; trở về trước cuối cửa sổ quay lại; chỉ Điều dưỡng ghi liều Mang theo theo báo lại có người báo; nhiều lần giao trong một khoảng; nhận lại ≤ số giao; trạng thái cuối hủy liều và đóng đơn *(2026-11-08: gộp theo ngân sách test (AGENTS.md mục 4) thành một IT `BR_28_AbsenceFlowIT` (Tạm vắng không mang thuốc, trở về sớm, trạng thái cuối) cùng `MedicationStatusParticipantTest`, `BR_28_AbsenceScheduleContextTest`, `FR_048b_TripMedicationApiTest`; lần giao nhiều lần, nhận lại ≤ số giao có ở `MedicationHandoverTest`)*

### Implementation cho User Story 5

- [x] T040 [US5] Tạo `MIG/V006_05__vang_mang_theo.sql`: `khoang_vang_thuoc` (`loai` 5 giá trị ở data-model mục 9; cột sinh một khoảng mở mỗi người `UNIQUE`), `lan_giao_thuoc` (nhóm 3, chỉ cột `trang_thai` `DANG_MANG_THEO|CHO_NHAN_LAI|DA_NHAN_LAI` đổi), `lan_giao_thuoc_dong`, `lan_giao_lieu`, `lan_nhan_lai_thuoc` (`lan_giao_id UNIQUE`), `lan_nhan_lai_thuoc_dong` (`so_luong CHECK >= 0`), `lenh_khong_mang_thuoc` (`UNIQUE (nct_id, chuyen_id)`)
- [x] T041 [US5] Cài `BE/medication/mangtheo/internal/MangTheoService.java`: thuốc cần mang, lần giao (gắn liều, vật hóa trước đầu cửa sổ), nhận lại (biến động thuốc gửi), không mang thuốc (`ChuyenDiThuocPort.danhGiaDat`); `MangThuocChuyenDiApi` (014); `DinhChinhDuocProvider` `M07.LAN_GIAO_THUOC`, `M07.LAN_NHAN_LAI_THUOC`; listener `LuotVangDaGiaHan` (research D-15) *(2026-11-08: `DefaultTripMedicationApi`, `CareTripMedicationPreparation`, `CareTripMedicationPort`, lệnh Không mang thuốc kiểm Đạt; `FR_048b_TripMedicationApiTest` 3. Chưa có listener `LuotVangDaGiaHan` của 004: chờ B khai sự kiện)* *(2026-11-15, A: `AbsenceExtensionListener` nghe `admission.api.events.AbsenceExtended`, dời giờ về dự kiến của khoảng vắng đang mở (không áp cho khoảng vắng của chuyến đi); `BR_28_AbsenceExtendedTest` 2 đỏ rồi xanh)*
- [x] T042 [US5] Cài phần vắng và trạng thái cuối của `ThamGiaM07.java`: `CHO_TAM_VANG` (`chiTiet.mangThuoc`), `CHUYEN_VIEN`, `DIEM_DANH_ROI_VIEN` (khoảng đi qua `ChuyenDiThuocPort`), `GHI_NHAN_TRO_VE`, `DIEM_DANH_VE`, `KET_THUC_LUU_TRU`, `GHI_NHAN_QUA_DOI` (đơn → `DA_NGUNG`, liều → `DA_HUY`/`KHONG_THUC_HIEN` Hệ thống) (research D-16) *(2026-11-08: `MedicationStatusParticipant` + `AbsenceScheduleContexts`, `MedicationStatusParticipantTest` 6, `BR_28_AbsenceScheduleContextTest`; chưa có IT đầu cuối T039)*
- [x] T043 [US5] Tạo `BE/medication/mangtheo/web/MangTheoController.java` (`GET /nguoi-cao-tuoi/{nctId}/thuoc-can-mang`, `POST/GET …/lan-giao-thuoc`, `POST /lan-giao-thuoc/{id}/nhan-lai`, `POST /nguoi-cao-tuoi/{nctId}/khong-mang-thuoc`); màn web `frontend/src/tinh-nang/thuoc-mang-theo/`, app `mobile/lib/nhan-vien/thuoc-mang-theo/`

**Checkpoint**: Vắng mặt chạy độc lập.

---

## Phase 8: User Story 6 – Thuốc khi cần (PRN) có giới hạn (Priority: P2)

**Goal**: Lần dùng PRN nhóm 3; khoảng cách tối thiểu và số lần trong 24 giờ trượt; ngoại tuyến (FR-024 → FR-025a, BR-M07-04).

**Independent Test**: PRN Paracetamol, cách 4 giờ, tối đa 4 lần/ngày; ghi 08:00; thử 11:00 bị chặn; ghi 12:00, 16:00, 20:00; thử 23:59 bị chặn.

### Tests cho User Story 6

- [x] T044 [P] [US6] Test đơn vị `BT/medication/BR_M07_04_GioiHanPrnTest.java` và `PrnDongThoiIT.java` (hai lần ghi đồng thời không vượt giới hạn dưới khóa `thuoc_nct`)

### Implementation cho User Story 6

- [x] T045 [US6] Tạo `MIG/V006_06__prn.sql`: `lan_dung_prn` (nhóm 3; `CHECK (lieu_dung > 0)`; `ly_do` bắt buộc) và cài `BE/medication/prn/internal/KiemTraGioiHanPrn.java`, `PrnService.java` (không vượt liều đơn; trừ lô thuốc gửi; sự kiện tính phí nguồn viện; `DinhChinhDuocProvider` `M07.LAN_DUNG_PRN`), `NgoaiTuyenHandler` `M07.LAN_DUNG_PRN` (research D-10)
- [x] T046 [US6] Tạo endpoint `POST/GET /don-thuoc/{id}/lan-dung-prn` trong `BE/medication/prn/web/PrnController.java`; app xác nhận PRN trong `mobile/lib/nhan-vien/xac-nhan-lieu/`

**Checkpoint**: PRN chạy độc lập.

---

## Phase 9: User Story 7 – Thuốc gia đình gửi: đối chiếu trước khi dùng (Priority: P2) *(sửa 2026-10-29, Q-393)*

**Goal**: Lô Chờ đối chiếu không dùng được; gắn đơn khi Xác nhận sử dụng; *(sửa Q-393)* không theo dõi số lượng còn, Điều dưỡng ghi Đã dùng hết và Báo gia đình sắp hết; hoàn trả, hủy ghi số lượng đếm thực tế; hạn dùng; việc sau qua đời (FR-040 → FR-047, BR-M07-10, 11, 18, 19).

**Independent Test**: Tiếp nhận 30 viên Donepezil; Chờ đối chiếu, không gắn vào lịch; đối chiếu với đơn nguồn gia đình gửi; xác nhận liều không chọn lô; ghi Báo gia đình sắp hết; Ghi dùng hết.

### Tests cho User Story 7

- [x] T047 [P] [US7] Test đơn vị `BT/medication/BR_M07_11_SoNgayConLaiTest.java`, `BR_M07_18_LoDungChungTest.java`
- [x] T048 [P] [US7] Test `BT/medication/BR_M07_10_ThuocGuiChuaDoiChieuIT.java`, `ThuocGuiSapHetIT.java`, `BR_M07_19_HoanTraIT.java`: chọn lô Chờ đối chiếu bị chặn; trigger chặn đổi `so_luong_con` ngoài biến động, không âm (SC-007); về 0 → `DA_DUNG_HET`; mốc nhắc báo một lần mỗi mốc; hoàn trả, hủy bằng số còn; mua hộ qua `DeNghiMuaHoPort`

### Implementation cho User Story 7

- [x] T049 [US7] Tạo `MIG/V006_07__thuoc_gui.sql`: `thuoc_gia_dinh_gui` (`so_luong_ban_dau`, `so_luong_con DECIMAL(10,2)` với `CHECK (so_luong_con >= 0)`; `nguoi_giao_loai ENUM('NGUOI_THAN','TU_DO','NHAN_VIEN_MUA_HO')`; `trang_thai ENUM('CHO_DOI_CHIEU','DUOC_SU_DUNG','CHI_GIU_HO','DA_DUNG_HET','DA_HOAN_TRA','DA_HUY_THEO_YEU_CAU')`; trigger `trg_tgdg_so_luong` chỉ cho đổi khi `@m07_bien_dong = 1`), `thuoc_gui_don` (`lo_id`, `don_thuoc_id`, `tu`, `den`), `bien_dong_thuoc_gui` (nhóm 3; `loai` 9 giá trị; trigger đặt `@m07_bien_dong` và cập nhật `so_luong_con`), `moc_nhac_thuoc_gui` (khóa chính `(khoa_nhom, moc, so_thu_tu)`) (data-model mục 8)
- [x] T050 [US7] Cài `BE/medication/thuocgui/internal/ThuocGuiService.java`: tiếp nhận (ảnh qua `TepApi`), xác nhận sử dụng (gắn đơn cùng thuốc cùng người), chỉ giữ hộ, ngừng sử dụng, kiểm kê điều chỉnh, hoàn trả, hủy (người thân hoặc người đại diện qua 012); `TinhSoNgayConLai`, mốc nhắc; việc hằng ngày `HET_HAN_DUNG`; `ThuocGiaDinhGuiApi`; `MucViecSauQuaDoiPort` `THUOC_GUI`; điều kiện `KT_C_THUOC_GUI` trong `ThamGiaM07.java` (research D-14)
- [x] T051 [US7] Tạo `BE/medication/thuocgui/web/ThuocGuiController.java`: `POST/GET /nguoi-cao-tuoi/{nctId}/thuoc-gia-dinh-gui`, `GET /thuoc-gia-dinh-gui/{id}`, `POST …/xac-nhan-su-dung`, `/chi-giu-ho`, `/ngung-su-dung`, `/kiem-ke-dieu-chinh`, `/hoan-tra`, `/huy`; màn web `frontend/src/tinh-nang/thuoc-gia-dinh-gui/`, app `mobile/lib/nhan-vien/thuoc-gia-dinh-gui/`

### Sửa theo Q-393 (2026-10-29)

T047, T048 (phần số lượng, mốc nhắc), T049 (`so_luong_con`, biến động, mốc nhắc), T050 (Kiểm kê điều chỉnh, trừ số lượng), T051 (`/kiem-ke-dieu-chinh`) đã cài theo bản cũ; ba task dưới đây sửa lại theo spec, data-model, `api-006.yaml` mới.

- [x] T066 [US7] Test trước, phải đỏ: liều và lần dùng PRN nguồn gia đình gửi không nhận lô, không đổi số lượng, bị chặn khi đơn không còn lô Được sử dụng chưa hết hạn (FR-044); Hoàn trả, Hủy ghi `finalQuantity` đếm thực tế, không còn 409 `QUANTITY_DIFFERS_FROM_REMAINING` (FR-045); `mark-depleted`; `notify-running-low` gửi 009 đúng một yêu cầu mức Trung bình và ghi nhật ký (FR-046, SC-007); `ApiContractIT` khớp `api-006.yaml` mới. Bỏ `BR_M07_11_SoNgayConLaiTest`, `BR_M07_18_LoDungChungTest`, phần mốc nhắc của `ThuocGuiSapHetIT`, `ThuocGuiSoLuongTriggerIT`
- [x] T067 [US7] Migration mới (`MIG/V006_xx`): bỏ `family_medication_movement`, `family_medication_reminder`, `remaining_quantity` và `chk_batch_remaining_non_negative`, cột lô của `dose_result`, `prn_administration`; thêm `final_quantity`, `closed_at`, `closed_by_id`, `return_recipient_name`, `return_relationship`, `witness`; trigger chặn đổi `initial_quantity` và mọi đổi khi trạng thái cuối (data-model mục `thuoc_gia_dinh_gui`)
- [x] T068 [US7] Sửa `FamilyMedicationService`, `FamilyMedicationController`, DTO, `DoseViewService`, `PrnMedicationService`, `MedicationHandoverService` theo `api-006.yaml`: bỏ `adjust-inventory`, `calculateDaysRemaining`, trừ, cộng số lượng; thêm `mark-depleted`, `notify-running-low` (sự kiện `ThuocGuiSapHet` cho 009); `npm run gen:api` cho `api006.js` và sửa màn thuốc gửi; xong thì báo A gỡ CFG-M07-06, 07

**Checkpoint**: Thuốc gửi chạy độc lập.

---

## Phase 10: User Story 8 – Đính chính liều đã xác nhận và tra lịch sử thuốc (Priority: P3)

**Goal**: Đính chính `M07.KET_QUA_LIEU` (cách A/B theo tầng), sự kiện cho 010; quyền xem theo vai trò và bản đồng ý (FR-030, FR-049, DBR-17 phần 006, DBR-03 phần 006).

**Independent Test**: Xác nhận nhầm Đã dùng; thử sửa trực tiếp bị chặn; đính chính "Không thực hiện" có lý do; trạng thái hiện hành đổi, bản gốc còn, 010 nhận sự kiện.

### Tests cho User Story 8

- [x] T052 [P] [US8] Test `BT/medication/FR_030_DinhChinhChiPhiIT.java` và `FR_049_NguoiThanXemThuocIT.java`: đính chính phát sự kiện điều chỉnh cho 010; Hành chính, Bếp, Nhân viên chăm sóc không thấy thông tin thuốc; Trưởng tầng thấy liều, không thấy đơn và phiếu; người thân chỉ thấy đơn, phiếu khi có bản đồng ý

### Implementation cho User Story 8

- [x] T053 [US8] Cài `DinhChinhDuocProvider` `M07.KET_QUA_LIEU` trong `BE/medication/lieu/internal/KetQuaLieuDinhChinhProvider.java` (`tangKhuVuc` = `tang_khu_vuc_id` lúc đóng; `sauKhiDinhChinh` phát sự kiện tính phí điều chỉnh và cập nhật biến động thuốc gửi) (research D-12)
- [x] T054 [US8] Cài `ThuocCongNguoiThanApi` (012; thuốc gửi luôn; đơn, phiếu khi `BanDongYApi.baoGom`) và `ThuocThongKeApi` (016) trong `BE/medication/trangthai/internal/`; màn `frontend/src/tinh-nang/cong-nguoi-than/thuoc/` và app `mobile/lib/nguoi-than/thuoc/` (research D-18)

**Checkpoint**: Mọi user story của 006 chạy độc lập.

---

## Phase 10b: User Story 9 – Tiếp nhận thuốc cung ứng (Priority: P3) *(bổ sung 2026-10-11, Q-337)*

**Goal**: Điều dưỡng ghi lần tiếp nhận Đạt / Không đạt cho dòng của yêu cầu mua sắm loại "thuốc" đã ghi đã mua; không tồn kho, không tính phí, không đổi đơn, liều (FR-054, FR-055, BR-M07-24).

**Independent Test**: spec 006 User Story 9 với bản giả `YeuCauThuocCungUngPort`.

### Tests cho User Story 9

- [x] T061 [P] [US9] Test `BT/medication/BR_M07_24_TiepNhanThuocCungUngIT.java`: Đạt lưu gắn dòng, không đổi đơn, liều, không phát `SuKienTinhPhiThuoc`; Không đạt thiếu sai lệch hoặc lý do → 422, đủ thì lưu và phát `TiepNhanThuocKhongDat` (Nhẹ) mang `boPhanId` của yêu cầu, người nhận là người lập và `PhuTrachBoPhan(boPhanId)`; đổi Phụ trách bộ phận sau khi ghi đã mua thì người mới nhận, người cũ không nhận; người lập chuyển bộ phận thì vẫn dùng bộ phận của yêu cầu; giao bù là lần mới; yêu cầu chưa ghi đã mua (port trả rỗng) → 409; `daNhan` khi mọi dòng có lần Đạt; xác nhận liều của đơn chưa có lần tiếp nhận không bị chặn; trigger chặn `UPDATE`, `DELETE`; Điều dưỡng ngoài phạm vi phân công của người cao tuổi của dòng → 403 (spec 006 US9 #1 → #3; FR-054, FR-055, BR-M07-24, BR-M11-17)

### Implementation cho User Story 9

- [x] T062 [US9] Khai báo SPI `YeuCauThuocCungUngPort` và giao diện `TiepNhanThuocCungUngApi`, bổ sung `DonThuocApi.donNguonVienChuaKetThuc` trong `BE/medication/api/` (contracts mục 1.2, 1.8a, 2.1); bản giả có công tắc trong `BT/support/gia006/` cho port
- [x] T063 [US9] Tạo `MIG/V006_08__tiep_nhan_thuoc_cung_ung.sql`: `lan_tiep_nhan_thuoc_cung_ung` theo data-model mục 9a (`ket_qua ENUM('DAT','KHONG_DAT')`, `CHECK` sai lệch và lý do khi Không đạt, `CHECK (so_luong_nhan > 0)`, trigger nhóm 3)
- [x] T064 [US9] Cài `BE/medication/tiepnhanthuoc/internal/TiepNhanThuocCungUngService.java` (kiểm dòng qua port, quyền `TIEP_NHAN_THUOC_CUNG_UNG, TAO` và phạm vi theo người cao tuổi của dòng, phát `TiepNhanThuocKhongDat` cho 009 với nhóm `NhanVien`, `PhuTrachBoPhan(boPhanId)`, không tự gửi thông báo; không tự lập hay hủy yêu cầu, Q-307), `DinhChinhDuocProvider` `M07.LAN_TIEP_NHAN_THUOC`, bản cài `TiepNhanThuocCungUngApi`, `donNguonVienChuaKetThuc`
- [x] T065 [US9] Tạo `BE/medication/tiepnhanthuoc/web/TiepNhanThuocController.java` (`POST`, `GET /tiep-nhan-thuoc-cung-ung`), màn web `frontend/src/tinh-nang/tiep-nhan-thuoc/` và app `mobile/lib/nhan-vien/tiep-nhan-thuoc/`
  - *(2026-11-11, A; rà lại: ô [x] trước đó chưa có màn)* Q-410 (chủ dự án duyệt): người tiếp nhận đọc dòng thuốc chờ qua `GET /procurement-medication-lines` (api-019, `MedicationLinesAwaitingIntake`: đã ghi đã mua, chưa có lần Đạt, người cao tuổi trong phạm vi quyền Tiếp nhận thuốc, không giá). Web `frontend/src/features/medication/SuppliedMedicationIntakePage.jsx` (menu "Tiếp nhận thuốc", Điều dưỡng), app `mobile/lib/staff/medication/supplied_intake_screen.dart` (mục Thêm, quyền `MEDICATION_RECEIPT:CREATE`). Test đỏ rồi xanh: `FR_008d_MedicationRequestIT.Q410_…`, `SuppliedMedicationIntakePage.test.jsx` 4, `supplied_intake_screen_test.dart` 3; `ApiContractIT`, kiến trúc, `npm test` 979, `flutter test` 519 xanh. Chưa kiểm trực quan.

**Checkpoint**: Tiếp nhận thuốc cung ứng chạy độc lập với bản giả 019.

---

## Phase 11: Polish & Cross-Cutting

- [x] T055 [P] Cài `LieuBanGiaoApi` (008; liều chưa đóng của ca, BR-M09-06) trong `BE/medication/lieu/internal/`
- [x] T056 [P] Mở rộng `BT/common/HopDongApiTest.java` với `specs/006-medication-management/contracts/api-006.yaml`; mở rộng `NhomGhiNhanCoTriggerIT` cho bảng nhóm 3 của 006
- [x] T057 Khi 008, 010, 014 có bản thật, chạy lại test US2, US5, US7 với bean thật thay T002; khi 019 có bản thật `YeuCauThuocCungUngPort`, chạy lại test US9 thay bản giả của T062 (bổ sung 2026-10-11)
- [x] T058 Chạy `./mvnw verify`, `npm test`, `flutter test` và kịch bản quickstart.md mục 3; đo SC theo quickstart mục 5
- [x] T059 Rà truy vết data-model mục 14: DBR-03, 13, 14, 15, 17, 23, 25 và BR-M07-01 → 22, BR-M07-24, 25 có test (BR-M07-23 ngoài phạm vi, không có chức năng); FR chung đã làm trong các task khác mà task chưa ghi số (quyền, nhật ký, thông báo, bảng giao tiếp, số liệu cung cấp…): FR-034a, FR-050, FR-051, FR-052, FR-053 (bổ sung 2026-10-10) — mỗi FR có task hoặc test tương ứng (constitution XV). Bổ sung 2026-11-08 (rà chéo 2026-10-27): BR-M07-02 ở `BR_27_LateMissedTest`, BR-M07-14 ở `BR_58_FeeEventTest`, BR-M07-20 ở `BR_27_TwoOfflineCopiesTest`, BR-M07-21 ở `BR_27_FloorWithoutNurseTest`, BR-M07-22 ở `MedicationHandoverTest.BR_M07_22_multipleHandoversInOneAbsenceAreKeptAsSeparateRecords`
  - Truy vết test đã rà 2026-10-30: BR-M07-02 `BR_27_LateMissedTest`; BR-M07-14 `BR_58_FeeEventTest`; BR-M07-20 `BR_27_TwoOfflineCopiesTest`; BR-M07-21 `BR_27_FloorWithoutNurseTest`; BR-M07-22 `MedicationHandoverTest.BR_M07_22_multipleHandoversInOneAbsenceAreKeptAsSeparateRecords`.
- [x] T069 *(bổ sung 2026-10-29, research R-15 bản 2 của 000; 000 T108 đã xong 2026-10-30)* Gộp bảng đã cài theo data-model mục 0: migration `V006_95` tạo bảng gộp hoặc cột `JSON`, chép dữ liệu (dòng chép sang bảng chung ghi `chi_tiet.legacy`), đổi khóa ngoại và `tep.chu_so_huu_id`, `DROP TABLE` bảng cũ; giữ id của bảng nhóm 3 là đích của `dinh_chinh`, `nhat_ky` (R-15 mục 5); sửa entity, lớp truy cập dữ liệu, service sang `CatalogApi`, `StatusHistoryApi`, `RecordEventApi`, `SimpleRecordApi`, `ResidentModuleStateApi`, `ReminderMarkers`, `TechnicalLocks`; job ghi lần chạy ra file log. Test: giữ kịch bản nghiệp vụ, đổi bảng đích ở 10 file test, fixture liệt kê cuối data-model 0.1 (test, fixture của module khác: báo chủ module trong PR; fixture `support/` sửa trong cùng PR); bảng truy vết sau gộp ở 0.1 có test cho từng mã, test bảo vệ nhóm dữ liệu (trigger, quyền `eldercare_app`) cho bảng gộp, test migration chép đủ số dòng trên dữ liệu demo; không đổi API (`ApiContractIT` xanh)

  - Cập nhật 2026-10-31: 000 T108 không còn chặn. Phần nền migration, JSON con, checkpoint job và cấu trúc `internal/<chức năng>/<tầng>` đã cài; F-01, F-03, dữ liệu JSON và phiếu ở trạng thái cuối có test đỏ rồi xanh. 705 test đơn vị xanh; bộ IT cuối của 006 và hợp đồng/trigger 46/46 xanh, gồm 9 ca migration. `clean verify` chung chưa hoàn tất: dừng do chờ lifecycle sau 1308 IT; có lỗi nền và ca hiệu năng 003 đã báo mục 8. Chi tiết ở progress.md; chưa nghiệm thu toàn T069.
  - 2026-11-05: A chọn cách như `V001_95` (module-interfaces 006 mục 2.4 đã đóng), không còn phụ thuộc. Đã làm `V006_96` (PRN vào `dose_result`, test `PrnConsolidationMigrationIT`), `V006_97` (giao nhận vào `medication_handover`, test `HandoverConsolidationMigrationIT`), `V006_98` (năm loại sang `record_event`, `simple_record`, test `SharedRecordsMigrationIT`); `T069_ConsolidatedRecordsIT` ghi rồi đọc lại mọi loại đã gộp. 006 còn 6 bảng như data-model 0.1. Không đổi `tep.chu_so_huu_id`: 006 không gắn tệp cho bản ghi nào bị cấp id mới. Dữ liệu demo không có dòng 006 nên "chép đủ số dòng trên dữ liệu demo" kiểm bằng dữ liệu dựng trong ba test migration. Test medication 153 đơn vị và kiến trúc, 88 IT xanh; `clean verify` toàn kho chưa chạy hết (máy hết RAM, xem progress), chạy lại trước khi mở PR.

---

## Dependencies & Execution Order

- **Setup → Foundational**: chặn mọi story; Foundational của 006 chặn 007, 008, 010, 012, 014, 016 (cần `medication.api`)
- **US1 (P1)**: sau Foundational
- **US2 (P1)**: sau US1
- **US3 (P1)**: sau US2 (hủy liều đã vật hóa)
- **US4 (P1)**: sau US3 (quyết định Thay đổi liều, Ngừng)
- **US5 (P2)**: sau US2
- **US6 (P2)**: sau US1
- **US7 (P2)**: sau US2 (trừ lô khi xác nhận)
- **US8 (P3)**: sau US2
- **US9 (P3)** *(bổ sung 2026-10-11)*: sau US1 (đơn nguồn viện); 019 cài `YeuCauThuocCungUngPort` sau khi 006 xong

### Parallel Opportunities

- T003, T004, T008, T009 song song
- US6 song song với US2–US4; US5 và US7 song song sau US2
- Web và app song song khi controller đã có

## Parallel Example: User Story 2

```text
Task: "T018 BR_M07_01_LichThuocTest + BR_M07_13_TuChoiLienTiepTest"
Task: "T019 SC_001/DBR_13/BR_M07_02/BR_M07_12 IT"
Task: "T020 FR_026/BR_M07_21/PhanUng/BR_M07_14 IT"
Task: "T021 ngoại tuyến IT"
```

## Implementation Strategy

### MVP First

1. Phase 1–2 → US1 → US2
2. **Dừng và kiểm chứng**: SC-001 (không lập sẵn liều), phát thuốc và xác nhận, Trễ/Bỏ lỡ
3. Thêm US3, US4 cho vòng đời đơn và đối chiếu

### Incremental Delivery

US1 → US2 → US3 → US4 → US5 → US6 → US7 → US8 → US9; mỗi bước chạy `./mvnw verify` và kịch bản quickstart tương ứng.

## Notes

- 006 không lập sẵn liều, không tự tạo phiếu hay chi phí, không chọn sẵn lô (Q-306, Q-307)
- Mọi mốc đọc `ThamSoApi` (CFG-M07-*, CFG-M05-04)
- Ngoại tuyến chỉ cho xác nhận liều và PRN của thuốc không kiểm soát đặc biệt (Q-01)

## Phase 12: Convergence

- [x] T070 Sửa 17 lệch hợp đồng `api-006.yaml` ghi ở `backend/src/test/resources/contract/known-mismatches.txt` (mã sửa cho khớp hợp đồng; nếu hợp đồng sai thì hỏi chủ dự án trước khi đổi), xóa đúng từng dòng khi hết lệch, `ApiContractIT` xanh per plan: R-14 so hợp đồng (contradicts)
  - *(2026-11-10, A)* Hết 5/17 dòng: 409 `PrnProblem` (`earliestAllowedAt`, `violations` — runtime thêm `violations` MIN_INTERVAL, MAX_PER_24H), `IssuesProblem` (`issues`; JSON vấn đề ghi `notAutoChecked` theo api-006 `Issue`). Còn 12 dòng 409 `DoseAlreadyClosed` của administer, refuse, skip: hợp đồng đặt `status` là trạng thái liều, trùng `status` số của RFC 9457, và mã chưa trả `closedBy`, `closedAt`, `rejectedContent` (DBR-13); chờ chủ dự án chốt hợp đồng.
  - *(2026-11-10, A; chủ dự án chốt `currentStatus`)* Hết 12 dòng còn lại: api-006 `DoseAlreadyClosed` đổi trường trạng thái liều thành `currentStatus` (`status` giữ là mã HTTP của Problem); `DoseAdministrationService` chặn administer, refuse, skip trên liều ở trạng thái cuối bằng 409 `DOSE_ALREADY_CLOSED` kèm `closedBy`, `closedAt`, `currentStatus`, `rejectedContent` (DBR-13, quickstart Q8), schema `M07Problems.DoseAlreadyClosed`. `DBR_13_DoseAlreadyClosedTest` đỏ rồi xanh; `ApiContractIT` xanh.

---

## Phase 13: Giao diện web đối chiếu thuốc (User Story 4) *(bổ sung 2026-11-18, chủ dự án duyệt 2026-11-18)*

**Lý do**: backend Phase 6 (T034 → T038) đã xong, kho web có client sinh sẵn (`src/api/api006.js`), nhưng chưa có màn nào; bước 12 BF-01 ở màn Hồ sơ tiếp nhận ghi "Chưa có màn". Không đổi hợp đồng, không đổi nghiệp vụ.

**Independent Test**: hồ sơ Đang tiếp nhận; điều dưỡng D lập phiếu "tiếp nhận", thêm dòng cho từng thuốc đang dùng khi tiếp nhận, gửi xác nhận; D bấm Xác nhận thì thấy lỗi quy tắc hai người; bác sĩ B xác nhận hoặc trả lại có lý do; phiếu Đã xác nhận chỉ còn nút Đề nghị đính chính.

- [x] T071 [US4] Test web trước (Vitest, phải đỏ trước khi cài) `ReconciliationPanel.test.jsx`, `reconciliationView.test.js` ở kho web `src/features/medication/`: (a) chưa có phiếu thì hiện nút Lập phiếu theo quyền `MEDICATION_RECONCILIATION` `CREATE`; lý do "theo yêu cầu chuyên môn" thiếu chi tiết thì báo tại ô, không gọi API (FR-034b); (b) phiếu Mở: thêm, sửa, bỏ dòng rồi Lưu dòng gửi `PUT …/items` kèm `If-Match`; dòng Ngừng thiếu lý do báo tại ô; dòng Thay đổi liều, Thêm mới bắt buộc có đơn mới (FR-035); 409 `ISSUES_REQUIRE_CONFIRMATION` hiện vấn đề theo dòng; 412 báo dữ liệu đã đổi và tải lại; (c) Gửi xác nhận 409 `MISSING_ITEMS` hiện `Alert` trong khung (FR-034, FR-034a); (d) Chờ xác nhận: Trả lại bắt buộc lý do; Xác nhận 409 `TWO_PERSON_RULE`, 403 `PRESCRIBING_DOCTOR_REQUIRED` hiện lỗi (FR-038); (e) Đã xác nhận không còn nút sửa, chỉ có Đề nghị đính chính bắt buộc lý do (FR-039; xác nhận, trả lại đề nghị đính chính để sau theo chủ dự án 2026-11-18: `propose-correction` trả 201 không có id, hợp đồng chưa có lối liệt kê đề nghị); (f) nút lệnh chỉ theo `allowedCommands`; không có danh sách gợi ý hay nút chép sẵn (Q-307): thuốc đang dùng khi tiếp nhận của hồ sơ sức khỏe ban đầu (api-001, chữ tự do) chỉ hiện để đọc
- [x] T072 [US4] Cài kho web `src/features/medication/ReconciliationPanel.jsx` (danh sách phiếu của một người cao tuổi, chi tiết phiếu, các lệnh), `reconciliationApi.js` (gọi `src/api/api006.js`, khóa `Idempotency-Key`), `reconciliationView.js` (nhãn lý do, trạng thái, quyết định, nguồn dòng; chuyển phiếu sang dạng hiển thị). Dòng Thay đổi liều, Thêm mới lập đơn mới bằng form của `PrescriptionSheet` ở chế độ "ghi vào dòng" (không gọi `POST /prescriptions`, vẫn kiểm `…/prescriptions/check`). Dòng đơn hiện có chọn từ danh sách đơn của người đó (`GET …/prescriptions`); dòng thuốc đang dùng khi tiếp nhận người thực hiện tự gõ mô tả. Màn Phát thuốc thêm chế độ "Đối chiếu thuốc" (chọn người cao tuổi bằng `ResidentPicker`) cho phiếu trở về từ bệnh viện và theo yêu cầu chuyên môn. Theo DESIGN.md 5, 7.2 → 7.4, 9.2
- [x] T073 [US4] Lối vào màn đối chiếu thuốc trên web: chế độ "Đối chiếu thuốc" của màn Phát thuốc (`src/features/medication/MedicationPage.jsx`, chọn người cao tuổi bằng `ResidentPicker`) cho mọi lý do lập phiếu, kể cả phiếu "tiếp nhận" *(sửa 2026-11-18, chủ dự án: màn Hồ sơ tiếp nhận (004 T113) bỏ cả nhóm "Hoàn tất tiếp nhận", gồm dòng phiếu đối chiếu thuốc, nên không đặt lối vào ở đó; bản trước của task nối bước "reconciliation" và sửa DESIGN.md 5.3 đã gỡ)*
- [x] T074 [US4] *(bổ sung 2026-11-18, chủ dự án duyệt)* Lối vào từ đơn chờ đối chiếu: tab Đơn thuốc của màn Phát thuốc hiện chữ "Chờ đối chiếu thuốc" trên đơn Tạm dừng có `suspensionReason` `RECONCILIATION_PENDING` (api-006 `Prescription`), kèm dòng số đơn đang chờ và nút "Mở đối chiếu thuốc của <họ tên>" chuyển sang chế độ "Đối chiếu thuốc" với đúng người đó (FR-034; chỉ hiện trạng thái đã có, Q-307). Test `prescriptionView.test.js`, `PrescriptionPanel.test.jsx`, `MedicationPage.test.jsx` đỏ trước khi cài
- [x] T075 [US4] *(đề xuất 2026-11-18; chủ dự án duyệt đổi hợp đồng 2026-11-19, làm ở T076, T078)* Dải "Cần đối chiếu" ở chế độ "Đối chiếu thuốc": người cao tuổi có đơn chờ đối chiếu hoặc phiếu Mở, Chờ xác nhận, phiếu quá hạn đứng đầu (DESIGN.md 5 `now-strip`); cần endpoint liệt kê toàn viện trong api-006 (hiện chỉ đọc phiếu theo từng người). Cùng đợt: link từ cảnh báo "chưa đối chiếu thuốc" (007) và thông báo lập phiếu (FR-034) mở thẳng phiếu của người đó, sau khi xem 007, 009 có mang được đích mở hay không
- [x] T076 [US4] *(chủ dự án duyệt 2026-11-19)* Backend và hợp đồng: `POST …/propose-correction` trả 201 kèm `ReconciliationCorrection`; `Reconciliation` thêm `corrections` (mọi trạng thái, mới nhất trước; `allowedCommands` CONFIRM, RETURN chỉ khi Chờ xác nhận và người xem khác người lập, BR-M07-17); `GET /medication-reconciliation-worklist` (`ReconciliationWorklist`: người cao tuổi trong phạm vi quyền `MEDICATION_RECONCILIATION` VIEW có phiếu Mở, Chờ xác nhận hoặc đơn tạm dừng chờ đối chiếu; phiếu quá hạn trước, rồi theo hạn). Test `MedicationReconciliationTest`, `ReconciliationWorklistTest` đỏ trước khi cài; `ApiContractIT`
- [x] T077 [US4] *(chủ dự án duyệt 2026-11-19)* Web `ReconciliationPanel`: mỗi đề nghị đính chính hiện nội dung đúng, lý do, người lập, trạng thái, lý do trả lại; nút "Xác nhận đính chính", "Trả lại" (bắt buộc lý do) theo `allowedCommands`; gửi đề nghị xong hiện ngay trên phiếu. Test Vitest đỏ trước khi cài
- [x] T078 [US4] *(chủ dự án duyệt 2026-11-19)* Web: chế độ "Đối chiếu thuốc" có dải `NowStrip` "Cần đối chiếu (n)" từ `GET /medication-reconciliation-worklist` (họ tên từ api-001; phiếu quá hạn chữ đỏ; bấm tên mở phiếu người đó); màn Cảnh báo, cảnh báo `CHUA_DOI_CHIEU` có nút "Mở đối chiếu thuốc của <họ tên>" chuyển sang Phát thuốc, chế độ "Đối chiếu thuốc", đúng người (api-007 đã có `residentId`, loại). Test Vitest đỏ trước khi cài

## Phase 11: Sửa BF-07 (2026-11-22, Q-427 → Q-437)

**Mục đích**: đưa các thay đổi nghiệp vụ BF-07 (xác nhận liều, mức quan trọng, tiếp tục tạm, phiếu đối chiếu quá hạn, PRN, nguồn thuốc, chỉ định Điều dưỡng tạm) vào backend, hợp đồng, web, app. Làm theo yêu cầu sửa BF-07 của chủ dự án; không đổi nghiệp vụ ngoài nghiep-vu.md (BR-M07-26 → 32, BR-M11-22, CFG-M07-08 → 11, CFG-M11-12).

- [x] T079 [US2] Migration `V006_16__bf07_dose_prescription_family.sql` (cột Hoãn, nhận liều ở `medication_dose`; chỉ số ở `dose_result`, `prescription`; mức quan trọng, chỉ định, tiếp tục tạm ở `prescription`; `escalated_at` ở phiếu đối chiếu; kiểm tra tiếp nhận, loại hủy ở `family_medication_batch`; bảng mới `prn_effectiveness`, `temporary_floor_nurse_assignment`), `V019_08__procurement_submitted_at.sql`, `V099_10__parameter_bf07.sql` (CFG-M07-08 → 11, CFG-M11-12); `ParameterCode` thêm 5 mã. Chạy được trên MySQL 8.0 (qua `ApiContractIT`).
- [x] T080 [US2] Liều: lệnh Hoãn có chủ đích (`POST /medication-doses/{doseKey}/postpone`, dấu `postponed`, liều giữ Đến giờ hoặc Trễ, không đổi mốc Bỏ lỡ), Nhận liều (`/claim`, `/release`, tự hết sau CFG-M07-08, chặn 409 `DOSE_CLAIMED`; bản ghi ngoại tuyến không bị chặn), chỉ số đo trước khi dùng (`measurements`, 422 khi thiếu mã của `requiredMeasurements`), dấu `late` (đã dùng muộn). Bỏ lỡ → Đã dùng muộn đi qua đính chính của api-000 như Q-327; dữ liệu dùng lại `late_flag`, không thêm trạng thái.
- [x] T081 [US2] Đơn: `timeCriticality` (NORMAL, CRITICAL), `requiredMeasurements`, `indication` (PRN) khi nhập đơn, đổi liều, sửa tại chỗ (`PATCH …/instruction-note`); `M07JobService` Bỏ lỡ sau CFG-M07-09 với đơn Quan trọng, sự kiện `CriticalDoseMissed` báo Điều dưỡng phụ trách, Trưởng tầng, Bác sĩ trực.
- [x] T082 [US3] `POST /prescriptions/{id}/resume-temporarily` (Tiếp tục tạm đơn Quan trọng khi chờ đối chiếu, căn cứ DISCHARGE_PAPER; Bác sĩ có quyền kê đơn với đơn nội bộ, Điều dưỡng chỉ đơn bên ngoài, Q-413); `allowedCommands` thêm `RESUME_TEMPORARILY`.
- [x] T083 [US8] `temporary_floor_nurse_assignment`, `TemporaryNurseAssignmentService`, `POST|GET /floors/{floorAreaId}/temporary-nurses` (chỉ Quản lý viện); `M07JobService` không báo "tầng không có Điều dưỡng" khi đã có người được chỉ định.
- [x] T084 [US6] PRN: `indication`, `POST …/prn-administrations/{prnId}/effectiveness` (`prn_effectiveness`), nhắc sau CFG-M07-11 (`PrnEffectivenessReminder`, mức Nhẹ).
- [x] T085 [US4] Phiếu đối chiếu: Trả lại → Mở đã có (`returnForEdit`); thêm leo thang quá CFG-M07-10 (`escalated_at`, `ReconciliationEscalated` báo Trưởng tầng, Quản lý viện; cảnh báo `CHUA_DOI_CHIEU_QUA_8_GIO` mức Trung bình). Không tự lập phiếu "theo yêu cầu chuyên môn" (Q-306, Q-307, Q-340).
- [x] T086 [US5] Thuốc gia đình gửi: `intakeChecks` (nhãn, hạn, bao bì, tên; có mục Không đạt thì 422 `INTAKE_CHECK_FAILED` ở Xác nhận sử dụng), Hoàn trả bắt buộc `witness`, Hủy thêm `kind` FAMILY_REQUEST hoặc EXPIRED (409 `NOT_EXPIRED`). Yêu cầu mua thuốc mức Gấp chờ duyệt quá CFG-M11-12: `submitted_at`, `ProcurementReminders` báo Quản lý viện (BR-M11-22).
- [x] T087 Hợp đồng `api-006.yaml` cập nhật; `ApiContractIT` xanh.
- [x] T088 Test: `BF07_DoseRulesTest` (Bỏ lỡ theo mức quan trọng, Nhận liều, chỉ số bắt buộc); test cũ sửa theo hợp đồng mới (`M07TestParameters`, `MedicationScheduleControllerTest`, `ParameterCodeTest` 121).
- [x] T089 Web (kho Elder_Care_Frontend): khung xác nhận liều (Hoãn, Nhận liều, chỉ số, nhãn Quan trọng, đã dùng muộn), nhập đơn (mức quan trọng, chỉ số, chỉ định), Tiếp tục tạm, PRN (chỉ định, ghi hiệu quả), chế độ "Phụ trách tạm" cho Quản lý viện; `npm run gen:api`, lint, build xanh. Vitest thuốc 79 ca xanh (chạy từ shell mở ổ `C:` viết hoa; `c:` thường làm vitest lỗi nạp `src/test/setup.js`).
- [x] T090 App nhân viên (kho Elder_Care_Mobile): khung xác nhận liều thêm Hoãn, Nhận liều, chỉ số đo, nhãn Quan trọng; hàng đợi ngoại tuyến mang `measurements`; `flutter analyze`, `flutter test test/staff/medication` xanh.
- [x] T091 Màn thuốc gia đình gửi: web `FamilyMedicationPanel` (chế độ "Thuốc gia đình gửi": tiếp nhận kèm bốn mục kiểm tra, xác nhận sử dụng, giữ hộ, ngừng, báo sắp hết, dùng hết, hoàn trả và hủy kèm người chứng kiến, hủy do hết hạn dùng); app `family_medication_screen.dart` (mục "Thuốc gia đình gửi" ở shell nhân viên). Đính chính "Bỏ lỡ → Đã dùng muộn": `Dose.result.id` (api-006, chỉ đọc) rồi `POST /corrections/M07.DOSE_RESULT/{id}` (web `LateDoseSheet`, app `late_dose_dialog.dart`).
- [x] T092 IT `BF07_NewCommandsIT` (7 ca, MySQL): Nhận liều chặn người khác và tự hết sau 15 phút, Hoãn bắt buộc lý do, chỉ số bắt buộc và lưu cùng kết quả, Tiếp tục tạm (chỉ đơn Quan trọng, căn cứ giấy ra viện), hiệu quả PRN một lần và nhắc một lần, Điều dưỡng phụ trách tạm, thuốc gia đình gửi (kiểm tra Không đạt, hủy hết hạn). Web `bf07.test.jsx` (10 ca), app `bf07_medication_test.dart` (6 ca).

## Bổ sung 2026-11-26 (test luồng BF-01, Q-447)

- [x] T114 Lệnh Hủy phiếu đối chiếu `POST /medication-reconciliations/{id}/cancel` (FR-035 dòng "Hủy phiếu", Q-447): người có quyền `MEDICATION_RECONCILIATION` UPDATE; phiếu Mở hoặc Chờ xác nhận, bắt buộc lý do → Đã hủy, lưu `cancel_reason`; không đổi đơn, không đổi hạn (`ReconciliationDueStore` giữ nguyên); `allowedCommands` thêm `HUY`. Web `ReconciliationPanel` thêm nút Hủy phiếu kèm lý do. Test đơn vị, IT và Vitest viết trước.
  - *(2026-11-26, A)* `MedicationReconciliationService.cancel`, mã lệnh `HUY`, endpoint kiểm `MEDICATION_RECONCILIATION` UPDATE qua `PermissionApi`; web nút Hủy phiếu kèm lý do. `MedicationReconciliationTest` (13), `ReconciliationCancelPermissionTest` (2) đỏ rồi xanh; `FR_034a_AdmissionMedicationContinueIT`, `ApiContractIT` xanh; Vitest `Q_447_…` xanh.

## Bổ sung 2026-11-29 (Q-463, Nhận thuốc bắt buộc trước khi cho uống)

Thiết kế: [design-q463-nhan-thuoc.md](design-q463-nhan-thuoc.md); kế hoạch: [plan-q463.md](plan-q463.md).

- [x] T115 Nghiệp vụ, spec, data-model, hợp đồng api-006, glossary theo Q-463 (BR-M07-26, BF-07 bước 3a, 4, FR-026b).
- [x] T116 Backend: migration `V006_100` (người nhận, giờ nhận), `POST /medication-doses/{doseKey}/receive`, `/return`; Đã dùng, Từ chối chặn `DOSE_NOT_RECEIVED`, `DOSE_RECEIVED_BY_OTHER`; nhật ký `DOSE_RECEIVED`, `DOSE_RECEIPT_RETURNED`; đồng bộ `M07.DOSE_RESULT` kèm `receivedAt`. Test: `MedicationDoseReceiptTest`, `BR_M07_26_DoseReceiptIT` (18 ca).
- [x] T117 Web (kho Elder_Care_Frontend): màn Phát thuốc nút Nhận thuốc, Nhận tất cả thuốc giờ này, Trả lại; khóa Đã dùng, Từ chối khi chưa nhận.
- [x] T118 App nhân viên (kho Elder_Care_Mobile): khung liều và vòng phát thuốc như web; nhận khi mất mạng gửi kèm kết quả; thuốc kiểm soát đặc biệt nhận trực tuyến.
- [x] T119 Thử trọn luồng trên bản demo (web, máy ảo Android) sau khi backend demo chạy lại để áp `V006_100`.
  - *(2026-11-29)* Web đã thử trên demo (demo.dieuduong, 2 đơn thử 16:15 cho Nguyễn Thị An): Nhận tất cả, Trả lại thiếu lý do bị chặn, Trả lại có lý do, Đã dùng sau khi nhận; gọi Đã dùng liều chưa nhận trả 409 `DOSE_NOT_RECEIVED`. Lỗi tìm thấy: web đọc sai `accountId` của `/me` (đã sửa, kho web b15bf33). App (máy ảo Android, APK debug từ kho app 90d1062): Nhận thuốc mở khóa Đã dùng, Từ chối; Trả lại thiếu lý do bị chặn, có lý do thì liều về chưa nhận; nhận lại rồi Đã dùng lưu được; vòng thuốc hiện "Đã nhận: Bạn · HH:mm".
