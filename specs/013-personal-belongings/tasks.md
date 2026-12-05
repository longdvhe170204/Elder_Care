---
description: "Danh sách task triển khai feature 013 – Quản lý đồ gửi của người cao tuổi"
---

# Tasks: Quản lý đồ gửi của người cao tuổi (013)

**Input**: Tài liệu thiết kế ở `specs/013-personal-belongings/` (plan.md, spec.md, research.md K-01 → K-15, data-model.md, contracts/api-013.yaml, contracts/module-interfaces.md, quickstart.md)

**Prerequisites**: 000, 002 đã xong Phase 2; 001, 003, 004 (`MucViecSauQuaDoiPort`, `DanhSachViecSauQuaDoiApi`), 007 (`SuCoLenhApi`), 008 (`CaTrucApi`, SPI `DoGuiBanGiaoPort`), 009 (`ThongBaoTraCuuApi`), 012 (`QuyenNguoiThanApi`, `NguoiDaiDienPort`) đã có `api`.

**Tests**: Bắt buộc (constitution XV). Tên lớp test theo quickstart.md mục 4.

**Giai đoạn**: Theo mục "Giai đoạn hiện tại" của CLAUDE.md (constitution IX); task của `mobile/` chỉ làm khi mục đó mở phần mobile, trừ màn mẫu thiết kế.

## Format: `[ID] [P?] [Story] Mô tả`

## Quy ước đường dẫn

- `BE/` = `backend/src/main/java/com/eldercare/backend/`, `BT/` = `backend/src/test/java/com/eldercare/backend/`, `MIG/` = `backend/src/main/resources/db/migration/`
- Module M12: `BE/belongings/{api,danhmuc,dogui,tra,dongy,suco,ketthuc,kiemke,lich}/`
- Web `frontend/src/tinh-nang/do-gui/{danh-muc,tiep-nhan,ban-giao,tra,kiem-ke,xu-ly-do}/`, `frontend/src/tinh-nang/cong-nguoi-than/do-gui/`; app nhân viên `mobile/lib/nhan-vien/do-gui/`; app người thân `mobile/lib/nguoi-than/do-gui/`

---

**Cập nhật 2026-10-18** (plan mục "Cập nhật 2026-10-18"; 009 FR-001a): sửa T002. Mã task cũ giữ nguyên.

## Phase 1: Setup

- [x] T001 Tạo khung gói `BE/belongings/...` với `package-info.java`; ArchUnit `BT/belongings/M12ArchTest.java`: gói `..lich..` không tạo phiếu kiểm kê, không gọi `SuCoLenhApi` (Q-306, Q-307) (research K-01) *(2026-11-05: `belongings.M12ArchTest` 3 test (hai luật trên `belongings..scheduling..`, `SuCoLenhApi` = `IncidentCommandApi`; một test fixture chứng minh luật bắt được vi phạm); `belongings/package-info.java` có sẵn, gói con chưa tạo vì backend/README mục 2 cấm gói rỗng, tạo cùng lớp ở Phase 2 (plan mục "Kế hoạch triển khai R-15" điểm 4). Cùng phase: dịch api-013, glossary mục 19.)*

---

## Phase 2: Foundational (chặn mọi user story)

**Purpose**: Khai báo `belongings.api`, danh mục, bảng đồ gửi và bàn giao nhóm 3, hàm kiểm lệnh, khóa theo người và đồ, khung job.

**⚠️ CRITICAL**: Xong phase này mới làm user story.

- [x] T002 [P] Tạo `BE/belongings/api/`: `DoGuiApi`, `DoGuiThongKeApi`, sự kiện `DoGuiDaDoiTrangThai` và thông báo (cài `CoYeuCauThongBao`) (contracts mục 1.2 → 1.4); bổ sung 2026-10-18 (009 FR-001a): sự kiện có người nhận là người thân khai `doiTuongThongTin` theo research K-13, test hợp đồng kiểm mọi yêu cầu tới người thân có đối tượng *(2026-11-05: `belongings.api.BelongingApi`, `BelongingStatisticsApi`, dto `BelongingView`, `BelongingStatus`, `HolderType`, `BelongingEndingConditionView`, `BelongingReportView`, `InventoryCheckReportView`; sự kiện `BelongingStatusChanged`, `BelongingNotice` (chặn yêu cầu tới người thân thiếu `ABOUT_FAMILY_MATTER` hoặc có Q-354); `T002_BelongingNoticeTest` 4/4. Bản cài hai API làm ở US2, US5.)*
- [x] T003 Tạo `MIG/V013_01__do_gui.sql`: `do_gui_nct` (`nct_id` khóa chính), `loai_do` (`co_so_tien`, `can_dong_y_giao_su_dung`), `loai_do_lich_su_dau` (nhóm 3), `muc_tinh_trang` (`khong_dung_duoc` – đúng một mức cuối, cột sinh `UNIQUE`), `vi_tri_luu_giu`, `do_gui` (đúng một trong `so_luong`/`so_tien` theo `co_so_tien`; `trang_thai` `DANG_GIU|DANG_SU_DUNG|DA_TRA|THAT_LAC|HU_HONG|DA_XU_LY` suy ra; `ban_giao_hien_hanh_id`; `bi_loai`; `phien_ban`; ba chỉ mục), `ban_giao_do_gui` (nhóm 3; trigger chặn `UPDATE` ngoài `su_co_id` từ `NULL`, chặn `DELETE`; thuộc danh sách bảo vệ BR-M15-03), `ban_giao_anh`, `su_kien_m12_da_xu_ly`, `lan_chay_m12` (data-model mục 2 → 4) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `do_gui_nct` → `trang_thai_nct`; `loai_do`, `muc_tinh_trang`, `vi_tri_luu_giu` → `danh_muc_chung`; `loai_do_lich_su_dau` → `lich_su_chung`; `ban_giao_anh` → cột `JSON` của `ban_giao_do_gui`; `su_kien_m12_da_xu_ly`, `lan_chay_m12` → `moc_da_nhac`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-05: `V013_01__belongings.sql`: `belonging` (BUSINESS), `belonging_handover` (RECORD; trigger chỉ cho đặt `incident_id` một lần, xóa chỉ bằng tài khoản lưu giữ); danh mục mặc định 9 loại đồ, 4 mức tình trạng trên `catalog_item`; `T003_BelongingSchemaIT` 6/6, `RecordGroupTriggerIT` 6/6. Cột của lần trả, lần chặn trả thêm ở T017.)*
- [x] T004 [P] Cài hàm thuần `BE/belongings/dogui/internal/KiemTraLenhBanGiao.java`, `TachDo.java` và test `BT/belongings/KiemTraLenhBanGiaoTest.java`, `TachDoTest.java` (research K-04) *(2026-11-05: `internal.belonging.domain.HandoverCommandCheck`, `BelongingSplit`; `HandoverCommandCheckTest` 15/15, `BelongingSplitTest` 6/6; chọn "Ghi hư hỏng" ở FR-015 đổi lệnh thành Ghi hư hỏng, plan điểm 6.)*
- [x] T005 Cài `BE/belongings/dogui/internal/KhoaDoGui.java` (khóa `do_gui_nct` rồi từng đồ; so `phien_ban` mỗi đồ trong lệnh; research K-03) và danh mục (Quản lý viện; loại đồ, mức tình trạng, vị trí – ngừng bị chặn khi còn đồ Đang giữ/Hư hỏng) trong `BE/belongings/danhmuc/internal/DanhMucM12Service.java`, controller `/do-gui/loai-do`, `/{id}`, `/do-gui/muc-tinh-trang`, `/do-gui/vi-tri` **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `do_gui_nct` → `trang_thai_nct`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-05: `BelongingLocks` (khóa `resident_module_state` loại `M12.BELONGING_RESIDENT` rồi `belonging` theo id, 409 `STATE_CHANGED`), `BelongingCatalogService`, `BelongingCatalogController` (`/belongings/types`, `/{id}`, `/condition-levels`, `/storage-locations`); `T005_BelongingCatalogIT` 7/7, `T005_BelongingLockIT` 3/3. Quyền: plan điểm 8.)*
- [x] T006 Cài khung job `BE/belongings/lich/ViecTheoPhutM12.java`, `ViecHangNgayM12.java` (ShedLock, chạy bù) và test `BT/belongings/ChayBuM12IT.java` (research K-15) *(2026-11-05: chưa làm. Job mới của M12 cần A đăng ký ở `SchedulerScopeArchTest.ALLOWED`, `application.yml` (team-plan mục 8); khung chạy bù làm cùng việc định kỳ đầu tiên (US3 T018) sau khi A trả lời.)* *(2026-11-05, nhóm C, A cho B tự thêm (013-4): `belongings.scheduling.M12MinuteJob`, `M12DailyJob` (ShedLock, `SchedulerRuns`, chạy bù bằng lần chạy lúc khởi động), dòng `SchedulerScopeArchTest.ALLOWED`, `eldercare.jobs.m12-minute`, `m12-daily` (profile test cron `-`); test `M12JobCatchUpIT` (tên của `ChayBuM12IT`) 2/2; plan điểm 20.)*
- [x] T007 [P] Cài provider: `PhanLoaiTruongProvider`, `LuuTruProvider`, `GanPhamViProvider` (`M12.DO_GUI`, `M12.XAC_NHAN_NGUOI_NHAN`, `M12.DONG_Y_TU_GIU`, `M12.PHIEU_KIEM_KE`), `QuyenTepProvider` (`M12.ANH_DO_GUI`, `M12.BAN_KY`) (contracts mục 1.1) *(2026-11-05: xong phần bảng đã có: `BelongingFieldClassifications` (`M12.BELONGING`, `M12.BELONGING_HANDOVER`), `BelongingRetention` (`M12.BELONGING`, xóa cùng bản ghi bàn giao), `BelongingScopeAssignment` (`M12.BELONGING`), `BelongingPhotoPermission` (`M12.BELONGING_PHOTO`); `T007_M12ProvidersIT` 4/4. Còn `M12.RECIPIENT_CONFIRMATION`, `M12.SELF_CUSTODY_CONSENT`, `M12.INVENTORY_CHECK`, `M12.SIGNED_FORM`: thêm cùng bảng ở US1, US3, US5. 2026-11-05 (nhóm A): xong. `GanPhamViProvider` cho `M12.RECIPIENT_CONFIRMATION`, `M12.SELF_CUSTODY_CONSENT` (người cao tuổi của dòng `simple_record`), `M12.INVENTORY_CHECK` (toàn viện, không người cao tuổi) ở `BelongingRecordScopes`; phân loại trường `M12.RECIPIENT_CONFIRMATION` và quyền tệp `M12.SIGNED_FORM`, `M12.INVENTORY_PHOTO` đã có từ US1, US3, US5; lưu giữ dòng `simple_record` do `SharedRowRetention.deleteForResidents` xóa theo hồ sơ người cao tuổi nên không cần `LuuTruProvider` riêng; `T007_M12ProvidersIT` 7/7.)*

**Checkpoint**: Nền 013 sẵn sàng.

---

## Phase 3: User Story 1 – Tiếp nhận đồ gửi có vị trí và hình ảnh với đồ có giá trị (Priority: P1) 🎯 MVP

**Goal**: Lệnh Tiếp nhận tạo đồ và bản ghi `TIEP_NHAN` cùng transaction; ảnh bắt buộc với đồ có giá trị theo CFG-M12-01; Tiếp nhận và giao ngay khi có đồng ý cho tự giữ (FR-003 → FR-010, DBR-22, BR-M12-05, BR-M12-06).

**Independent Test**: A Đang lưu trú: tiếp nhận điện thoại không ảnh (bị chặn), rồi có ảnh; 2.000.000 đồng tiền mặt; 5 bộ quần áo giao ngay có đồng ý.

### Tests cho User Story 1

- [x] T008 [P] [US1] Test `BT/belongings/DBR_22_TiepNhanGocIT.java`, `BR_M12_06_DongYTuGiuIT.java`: mỗi đồ truy về đúng một `TIEP_NHAN`; thiếu ảnh với đồ có giá trị → 422; giao sử dụng cần đồng ý Hiệu lực (`khoa_hieu_luc UNIQUE`); rút đồng ý (Q1 → Q4, Q11 → Q13) *(2026-11-05: `DBR_22_IntakeOriginIT` 6/6 (Q1, Q2, Q4, FR-003, FR-006, FR-011), `BR_56_SelfCustodyConsentIT` 5/5 (Q3, Q12, một đồng ý Hiệu lực mỗi đồ, cổng chỉ người đại diện). Chưa có test rút đồng ý do Hành chính ghi bản ký, bật dấu "cần đồng ý" khi đồ đang sử dụng (FR-015a): làm ở US2.)*

### Implementation cho User Story 1

- [x] T009 [US1] Tạo bảng `dong_y_tu_giu` (`cach` `CONG|BAN_KY|TRONG_LENH_TIEP_NHAN`; `trang_thai` `HIEU_LUC|DA_RUT|HET_HIEU_LUC`; cột sinh `khoa_hieu_luc` `UNIQUE`) trong `MIG/V013_02__dong_y.sql` **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `dong_y_tu_giu` → `do_gui` (cột); ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-05: không tạo bảng; đồng ý ở `simple_record` loại `M12.SELF_CUSTODY_CONSENT` theo data-model mục 0 (không phải cột của `do_gui` như dòng trên), `unique_key` một bản Hiệu lực mỗi đồ, rút thì khóa dòng; plan điểm 11.)*
- [x] T010 [US1] Cài `BE/belongings/dogui/internal/TiepNhanService.java` (Tiếp nhận, Tiếp nhận và giao ngay; người thực hiện Hành chính hoặc Điều dưỡng trong phạm vi; ảnh qua `TepApi`; đồ có giá trị theo CFG-M12-01 lúc lệnh) và `BE/belongings/dongy/internal/DongYTuGiuService.java` (người đại diện qua cổng hoặc bản ký) (research K-04, K-06) *(2026-11-05: `internal.belonging.service.IntakeService` (Tiếp nhận, giao ngay, ảnh gắn `M12.BELONGING_PHOTO`, thông báo người đại diện khi đồ có giá trị), `internal.consent.service.SelfCustodyConsentService` (bản ký, cổng, rút; báo thu lại khi đồ đang sử dụng), `SignedFormPermission`.)*
- [x] T011 [US1] Tạo endpoint `/nguoi-cao-tuoi/{nctId}/do-gui`, `/do-gui/{id}`, `/dong-y-tu-giu`, `/dong-y-tu-giu/{id}/rut`, `/cong/dong-y-tu-giu`, `/cong/dong-y-tu-giu/{id}/rut`; màn web `frontend/src/tinh-nang/do-gui/tiep-nhan/`; app `mobile/lib/nhan-vien/do-gui/` (ảnh, chặn thao tác khi mất mạng) với test flutter *(2026-11-05: backend xong: `BelongingController` (`GET`/`POST /residents/{residentId}/belongings`, `GET /belongings/{id}`), `SelfCustodyConsentController` (`/self-custody-consents`, `/{id}/withdraw`, `/family-portal/self-custody-consents`, `/{id}/withdraw`). Web, app chờ chủ dự án duyệt hợp đồng và bố cục.)* *(2026-11-06, nhóm E: web `features/belongings` (`BelongingsPage` tìm người cao tuổi, bảng đồ gửi, khung chi tiết có lịch sử bàn giao; `IntakeForm` tiếp nhận, giao ngay kèm bản ký; `ConsentForm` ghi đồng ý theo bản ký), mục menu "Đồ gửi"; Vitest 12/12. App `lib/staff/belongings` (`BelongingsScreen`, `IntakeScreen` chụp ảnh bằng `image_picker`, mất mạng báo cần mạng, không xếp hàng); `ApiClient.uploadFile` (G2 (b)); flutter 4/4 + 2 test G2. G2 (a) ETag không cần cho 013 (api-013 không dùng `If-Match`), để 001 T042 làm. Còn: nút Rút đồng ý chờ A thêm cách đọc bản đồng ý (team-plan mục 8); gắn `BelongingsScreen` vào mục "Thêm" của phần nhân viên sau khi `impl/001-followup` (G4) vào develop; khóa quyền camera iOS (A).)*

**Checkpoint**: Tiếp nhận chạy độc lập.

---

## Phase 4: User Story 2 – Mọi lần bàn giao ghi ai giao, ai nhận, khi nào, vật gì, số lượng, tình trạng (Priority: P1)

**Goal**: Giao sử dụng, thu lại, chuyển giữ, tách đồ khi bàn giao một phần; trạng thái đồ suy ra từ bản ghi hiện hành; đính chính có giới hạn và tính lại đồ; nhắc khi hết ca, chuyển tầng; `DoGuiBanGiaoPort` cho 008 (FR-011 → FR-014a, FR-028, BR-M12-01, Q-160).

**Independent Test**: Điện thoại của A Đang giữ: giao A sử dụng, thu lại, chuyển điều dưỡng khác giữ tại kho tầng; ghi sai số lượng rồi đính chính.

### Tests cho User Story 2

- [x] T012 [P] [US2] Test `BT/belongings/BR_M12_01_BanGiaoIT.java`, `FR_011b_PhienBanIT.java`, `FR_011a_DinhChinhIT.java`: `UPDATE` bản ghi bị trigger chặn; hai bàn giao đồng thời cùng đồ chỉ một thành công; tách đồ khi bàn giao một phần; đính chính tính lại trạng thái đồ; hủy ghi nhận Tiếp nhận không có bản ghi sau → `bi_loai` (Q5 → Q10, Q27, Q28) *(2026-11-05: `BR_55_HandoverIT` 11/11 (Q5 tách, Q6 đếm thiếu → Báo thất lạc cùng lệnh, Q7, Q8 người giữ vắng mặt, tài khoản không Hoạt động, Q10, FR-015a đồng ý Hết hiệu lực và bật dấu, FR-027, trigger, Quản lý viện chỉ xem), `FR_011b_VersionIT` 2/2 (Q9 hai luồng đồng thời), `FR_011a_CorrectionIT` 8/8 (Hủy ghi nhận bản ghi gần nhất, chặn bản cũ, loại đồ, sửa số lượng Tiếp nhận tính lại phần tách, Q27 phần trạng thái và báo người đã nhận, Q28); thử đỏ trước khi cài 23/24 lỗi. Q27 phần người xử lý sự cố làm ở US4.)*

### Implementation cho User Story 2

- [x] T013 [US2] Cài `BE/belongings/dogui/internal/BanGiaoService.java` (lệnh bàn giao theo bảng chuyển data-model mục 3; cập nhật cột suy ra cùng transaction; `TachDo`) và `DinhChinhDuocProvider` `M12.BAN_GIAO_DO_GUI` (không gắn tầng; giới hạn FR-011a; `sauKhiDinhChinh` tính lại đồ) (research K-04, K-05) *(2026-11-05: `internal.belonging.service.BelongingHandoverService` (sáu lệnh, tách, đếm thiếu, người giữ vắng mặt qua `ShiftApi.onShift` và trạng thái tài khoản, đồng ý Hết hiệu lực, thông báo thất lạc/hư hỏng/tìm thấy), `BelongingHandoverCorrection`, `BelongingRecalculation` (bất biến SC-001 cuối mỗi lệnh). Sự cố `NEW`/`LINK` trả 422 tới T021; báo người xử lý sự cố khi Hủy ghi nhận (US4), `PostDeathTaskApi.refresh` (US5) chưa làm. Quyết định: plan điểm 12.)*
- [x] T014 [US2] Cài `DoGuiBanGiaoPort` (`dangGiu`, `conDangGiu`) cho 008 và listener `CaDaKetThuc` (008), `DaChuyenGiuong` (003) nhắc trong `BE/belongings/dogui/internal/` (research K-11) *(2026-11-05: `HeldBelongingsHandoverPortImpl` (`@Fallback` để bản giả của test 008 được chọn), `HeldBelongingReminders` + `HeldBelongingListeners` (idempotent, `reminder_marker` `M12.EVENT`); `FR_014a_HeldBelongingsIT` 3/3; `staffing.HandoverIT` xanh với bean thật.)*
- [x] T015 [US2] Tạo endpoint `POST /do-gui/ban-giao`, `GET /nhan-vien/{nhanVienId}/do-gui-dang-giu`; màn web `frontend/src/tinh-nang/do-gui/ban-giao/` (hiển thị chênh lệch tình trạng) với test Vitest *(2026-11-05: backend xong: `BelongingController` `POST /belongings/handovers`, `GET /staff/{staffId}/held-belongings` (bỏ hai dòng pending ở `ApiContractIT`). Web chờ chủ dự án duyệt hợp đồng và bố cục.)* *(2026-11-06, nhóm E: web `HandoverForm` trong khung chi tiết (sáu lệnh theo trạng thái đồ, số lượng bàn giao để tách, số đếm được, mức tình trạng và xử lý chênh lệch, người giữ vắng mặt, lý do bắt buộc với Chuyển giữ, Báo thất lạc, Ghi hư hỏng, sự cố NEW/LINK/NONE, ảnh), liên kết sự cố sau ở lịch sử bàn giao, tab "Nhân viên đang giữ" (`HeldBelongings`, nhập mã nhân viên vì `GET /me` không có `staffId`); Vitest 21/21 cho thư mục belongings.)*

**Checkpoint**: Bàn giao chạy độc lập.

---

## Phase 5: User Story 3 – Đồ gửi chỉ được trả cho người có quyền (Priority: P1)

**Goal**: `NguoiNhanHopLe` (người đại diện, người có quyền đón tại thời điểm, người cao tuổi); xác nhận người nhận khác (một lần dùng, hết hạn CFG-M10-08); duyệt thay của Quản lý viện khi không liên hệ được hoặc không có đại diện; Điều dưỡng chỉ trả đồ không có giá trị; lần chặn trả (FR-015 → FR-019, BR-M12-04).

**Independent Test**: Trả điện thoại của A cho R (đại diện); cho N không có quyền đón (bị chặn); R xác nhận cho N qua cổng rồi trả.

### Tests cho User Story 3

- [x] T016 [P] [US3] Test đơn vị `BT/belongings/NguoiNhanHopLeTest.java`, `DuBangChungLienHeTest.java` và `BT/belongings/BR_M12_04_TraDoIT.java`, `FR_017a_DuyetThayIT.java`: duyệt thay sau từ chối bị chặn; xác nhận dùng một lần; Trả trong lúc Kết thúc lưu trú (đồng thời) (Q14 → Q22) *(2026-11-05: `ReturnRecipientTest` 8, `ContactEvidenceTest` 4, `BR_56_ReturnIT` 14, `FR_017a_ApproveOnBehalfIT` 12 (tên glossary mục 19). Ca "Trả trong lúc Kết thúc lưu trú" chưa làm được vì `StatusTransitionParticipant` `END_B_BELONGINGS` của 013 thuộc T022 (US5): `K_03_twoConcurrentReturnsOfTheSameBelonging_oneSucceeds` kiểm khóa theo người rồi theo đồ giữa hai lệnh Trả; ca với Kết thúc lưu trú đưa sang test T022.)*

### Implementation cho User Story 3

- [x] T017 [US3] Tạo `MIG/V013_03__tra.sql`: `lan_tra` (nhóm 3; `nguoi_nhan_loai` `NGUOI_THAN|NGUOI_CAO_TUOI|NGUOI_KHAC`), `lan_chan_tra` (nhóm 3; `ly_do` 4 giá trị), `xac_nhan_nguoi_nhan` (`trang_thai` `CHO_XAC_NHAN|HIEU_LUC|TU_CHOI|HUY|DA_DUNG|HET_HAN`; `cach` `CONG|BAN_KY|QL_DUYET_THAY`; khóa sau khi lập), `xac_nhan_nguoi_nhan_do`, `bang_chung_lien_he` (nhóm 3) (data-model mục 5) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `lan_tra`, `lan_chan_tra` → `ban_giao_do_gui` (`loai`); `xac_nhan_nguoi_nhan` → `ho_so_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-05: số `V013_02__belonging_return.sql` (tasks ghi V013_03, chưa có V013_02): `ALTER belonging_handover` thêm `kind` `RETURN_BLOCKED` và cột giấy tờ xuất trình, căn cứ, kết quả xác minh, chữ ký, lý do không ký, ý kiến tình trạng, `block_reason`; tạo lại trigger `no_update` có cột mới; `CHECK` `block_reason` ⇔ `RETURN_BLOCKED`. Xác nhận người nhận khác ở `simple_record` `M12.RECIPIENT_CONFIRMATION`, bằng chứng liên hệ ở `record_event` `M12.CONTACT_EVIDENCE`: không bảng mới. Provider T007 cho US3: phân loại trường, quyền tải bản ký `M12.RETURN_SIGNATURE`.)*
- [x] T018 [US3] Cài `BE/belongings/tra/internal/TraService.java` (lệnh Trả theo `NguoiNhanHopLe` qua `QuyenNguoiThanApi`; lần chặn) và `XacNhanNguoiNhanService.java` (lập, xác nhận, từ chối, duyệt thay, hủy; việc theo phút Hết hạn; báo Quản lý viện khi đủ điều kiện duyệt thay) (research K-06) *(2026-11-05: `ReturnService` + `ReturnTransaction` (lần chặn ghi cùng commit rồi mới ném lỗi, plan điểm 13), `RecipientConfirmationService`, `RecipientConfirmationTimers` (`expireDue`, `notifyEligible`: không tạo `ScheduledJob`, job M12 chờ A, T006), `RecipientConfirmationListeners`.)*
- [x] T019 [US3] Tạo endpoint `POST /do-gui/tra`, `/xac-nhan-nguoi-nhan`, `/{id}/bang-chung-lien-he`, `/{id}/{lenh}`, `/cong/xac-nhan-nguoi-nhan/{id}/{lenh}`; màn web `frontend/src/tinh-nang/do-gui/tra/`; app người thân xác nhận người nhận khác với test flutter *(2026-11-05: backend xong: `ReturnController` (`POST /belongings/returns`, `GET`/`POST /recipient-confirmations`, `…/{id}/contact-evidence`, `…/{id}/{command}`, `POST /family-portal/recipient-confirmations/{id}/{command}`; bỏ 6 dòng pending ở `ApiContractIT`). Web, app người thân chờ chủ dự án duyệt hợp đồng và bố cục.)* *(2026-11-06, nhóm E: web `ReturnForm` (trả một hoặc nhiều đồ, số trả để trả một phần, mức tình trạng từng đồ, người nhận và giấy tờ, bản ký hoặc lý do không ký của người cao tuổi, mã xác nhận người nhận khác; bị chặn thì báo lý do, tải lại để thấy "Lần chặn trả" ở lịch sử), `RecipientConfirmations` (lập kèm bản ký tùy chọn, ghi lần liên hệ, duyệt thay của Quản lý viện có căn cứ và lý do, hủy); Vitest 29/29 thư mục belongings. App `family/belongings/RecipientConfirmationScreen` (xác nhận, từ chối bắt buộc lý do, chỉ trực tuyến); flutter 3/3. Còn: người đại diện chưa đọc được chi tiết yêu cầu và màn chưa mở được từ thông báo (team-plan mục 8, chờ A).)*

**Checkpoint**: Trả đồ an toàn.

---

## Phase 6: User Story 4 – Thất lạc, hư hỏng báo người liên hệ chính; người ghi quyết định ghi sự cố (Priority: P1)

**Goal**: Báo thất lạc, ghi hư hỏng, tìm thấy; một thông báo tới người liên hệ chính và Hành chính; người ghi chọn ghi sự cố mới qua `SuCoLenhApi.ghiNhan`, liên kết sự cố có sẵn, hoặc không (FR-020 → FR-025, BR-M12-02, Q-307).

**Independent Test**: Thất lạc điện thoại của A; hư hỏng kính của B có ảnh → mỗi lần đúng một thông báo; không tự tạo sự cố.

### Tests cho User Story 4

- [x] T020 [P] [US4] Test `BT/belongings/BR_M12_02_ThatLacHuHongIT.java`, `SC_012_ThongBaoTest.java`: ghi sự cố trong cùng transaction khi chọn; liên kết sau một lần (`su_co_id` từ `NULL`); tìm thấy thêm diễn biến vào sự cố; không tự hủy sự cố khi hủy ghi nhận (Q23 → Q26) *(2026-11-05: viết trước, đỏ 11/15; nay xanh 15/15. Một lớp `BR_57_LostDamageIncidentIT` gồm cả các ca thông báo FR-032 thay cho `SC_012_ThongBaoTest`: Q23 (ghi sự cố mới, liên kết, không ghi), Q24 (lỗi 007 thì lệnh không lưu), Q25 (liên kết sau một lần), Q26 (Tìm thấy ghi diễn biến "đã tìm thấy 3/5", sự cố vẫn mở), Hủy ghi nhận bản ghi có sự cố chỉ báo, không hủy sự cố, phần đếm thiếu liên kết riêng (FR-024). Dùng `FakeM05Config` chung, không tạo bản giả thứ hai)*

### Implementation cho User Story 4

- [x] T021 [US4] Cài `BE/belongings/suco/internal/SuCoDoGuiService.java` (lựa chọn của người ghi; `SuCoLenhApi.ghiNhan`, `themDienBien` MANDATORY; thông báo) và endpoint `POST /ban-giao-do-gui/{id}/lien-ket-su-co` (research K-07) *(2026-11-05: `internal.incident.service.BelongingIncidents` (cổng sang 007: `record`, `view`, `addProgression`), `BelongingIncidentLinks` (`POST /belonging-handovers/{id}/link-incident`), `IncidentTypeLookup` + `UnavailableIncidentTypes` (mặc định 503); `BelongingHandoverService` bỏ 422 của `NEW`/`LINK`; `BelongingHandoverStore.linkIncident`, `lossIncidentOf`; thông báo khi Hủy ghi nhận bản ghi có sự cố ở `BelongingHandoverCorrection`. Production chưa có bean `IncidentCommandApi`, `IncidentApi` và cách tra `incidentTypeId` nên NEW/LINK trả 503 `SOURCE_UNAVAILABLE` tới khi D cài (plan điểm 14, team-plan mục 8). Không có phần web/app trong task)*

**Checkpoint**: P1 hoàn tất.

---

## Phase 7: User Story 5 – Kết thúc lưu trú bị chặn khi còn đồ chưa trả (Priority: P2)

**Goal**: Điều kiện `KT_B_DO_GUI`; mục "đồ gửi" sau qua đời; đề nghị xử lý đồ không người nhận qua yêu cầu phê duyệt `M12.XU_LY_DO_KHONG_NGUOI_NHAN` (không tự duyệt); nhắc CFG-M12-02; kiểm kê đồ có giá trị theo chu kỳ (FR-025a → FR-028b, BR-M12-03, 07, 08).

**Independent Test**: Hồ sơ kết thúc cho A còn 2 đồ Đang giữ, 1 Đang sử dụng → điều kiện Chưa đạt kèm 3 đồ; trả dần → Đạt.

### Tests cho User Story 5

- [x] T022 [P] [US5] Test đơn vị `BT/belongings/DieuKienDoGuiTest.java`, `MucDoGuiSauQuaDoiTest.java` và `BT/belongings/BR_M12_03_DieuKienKetThucIT.java`, `FR_026_ViecSauQuaDoiIT.java`, `BR_M12_08_XuLyDoIT.java` (Q29 → Q36) *(2026-11-05: `BelongingEndingConditionTest`, `UnclaimedDisposalRulesTest`, `BR_68_EndingConditionIT` (4), `BR_57_DisposalIT` (6). Mục sau qua đời nằm ở `BR_68_EndingConditionIT`. Ca Trả đồng thời Kết thúc lưu trú chưa có test, ghi plan điểm 15.)*
- [x] T023 [P] [US5] Test `BT/belongings/BR_M12_07_KiemKeIT.java`: `UNIQUE (vi_tri_id, ma_ky)`; nhắc; hoàn thành phát sinh bản ghi bàn giao cho lệch; không có danh sách vị trí "gợi ý" (Q38 → Q41) *(2026-11-05: `BR_57_InventoryCheckIT` (6), `InventoryPeriodTest` (5).)*

### Implementation cho User Story 5

- [x] T024 [US5] Cài `BE/belongings/ketthuc/internal/DieuKienDoGui.java`, bean `ThamGiaChuyenTrangThai` (`@Order` sau 012; `KT_B_DO_GUI` `coTheMien = true`), `MucViecSauQuaDoiPort` `DO_GUI`, handler `M12.XU_LY_DO_KHONG_NGUOI_NHAN` (`choTuDuyet = false`; `apDung` ghi bản ghi `XU_LY`); listener `HoSoKetThucDaLap`, `NguoiCaoTuoiDaChuyenTrangThai`; nhắc CFG-M12-02 (research K-08, K-09) *(2026-11-05: `internal.ending`, `internal.transition`; plan điểm 15. Job nhắc chờ A (T006).)*
- [x] T025 [US5] Tạo bảng `phieu_kiem_ke` (`trang_thai` `CHO_KIEM_KE|HOAN_THANH|DA_HUY`; `UNIQUE (vi_tri_id, ma_ky)`), `phieu_kiem_ke_dong`, `do_khong_ro_chu` trong `MIG/V013_04__kiem_ke.sql`; cài `BE/belongings/kiemke/internal/KiemKeService.java` (Hành chính lập; hoàn thành phát sinh bản ghi; `DinhChinhDuocProvider` `M12.PHIEU_KIEM_KE`; nhắc chu kỳ) (research K-10) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `phieu_kiem_ke` → `ho_so_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-05: backend xong trừ `CorrectableRecordProvider` `M12.INVENTORY_CHECK`, giữ [ ]; không có migration `V013_04`, phiếu ở `simple_record`, plan điểm 15. 2026-11-05 (nhóm A): xong `InventoryCheckCorrection` (`CorrectableRecordProvider` `M12.INVENTORY_CHECK`): chỉ phiếu Hoàn thành, không gắn tầng, chỉ Hành chính, chỉ `AMEND_CONTENT` sửa `lineNotes` (ghi chú từng dòng, khóa là mã đồ); `VOID` 409 `CORRECTION_NOT_SUPPORTED` vì bản ghi bàn giao phiếu đã sinh có đính chính riêng (FR-011a). Spec không liệt kê trường sửa của phiếu nên đây là thu hẹp tối thiểu; A xác nhận 2026-11-05. `T025_InventoryCheckCorrectionIT` 6/6.)*
- [x] T026 [US5] Tạo endpoint `GET /nguoi-cao-tuoi/{nctId}/do-gui/dieu-kien-ket-thuc`, `/kiem-ke`, `/{id}`, `/{id}/{lenh}`; màn web `frontend/src/tinh-nang/do-gui/kiem-ke/`, `frontend/src/tinh-nang/do-gui/xu-ly-do/` *(2026-11-05: endpoint `ending-condition` và `belonging-inventory-checks` xong, bỏ dòng pending ở `ApiContractIT`; web chờ duyệt, giữ [ ].)* *(2026-11-06, nhóm E: web tab "Kiểm kê" (`InventoryChecks`: kỳ và hạn, vị trí có đồ có giá trị kèm phiếu của kỳ, không gợi ý; lập phiếu; hoàn thành với kết quả từng đồ, mức mới, ghi hư hỏng, ảnh, đồ thất lạc tìm thấy kèm ảnh, đồ không rõ chủ; hủy có lý do; tab chỉ hiện cho Hành chính, Quản lý viện), `EndingCondition` (Đạt/Chưa đạt, đồ chặn, đồ thất lạc có sự cố mở, mục sau qua đời) và đề nghị xử lý đồ không người nhận qua `POST /approval-requests` loại `M12.UNCLAIMED_BELONGING_DISPOSAL` (`submitImmediately`, duyệt ở màn Yêu cầu phê duyệt của 000); Vitest 45/45 (belongings + menu).)*

**Checkpoint**: Kết thúc và kiểm kê chạy độc lập.

---

## Phase 8: User Story 6 – Người thân xem đồ gửi và lịch sử bàn giao trên cổng (Priority: P3)

**Goal**: Chỉ người đại diện và người có quyền đón thấy; kiểm `QuyenNguoiThanApi.xemDoGui` mỗi lần gọi (FR-030, BR-M12-09).

**Independent Test**: A có 3 đồ; R (đại diện), M (quyền đón) thấy danh sách và lịch sử; N không thấy.

### Tests cho User Story 6

- [x] T027 [P] [US6] Test `BT/belongings/BR_M12_09_CongDoGuiIT.java` (Q42, Q43) *(2026-11-05: `BR_M12_09_PortalBelongingsIT` 3/3: đại diện và người được phép đón thấy, người thân khác 403, quyền kiểm mỗi lần, ảnh theo cùng quyền; thông báo SC-012 đã có ở `T002_BelongingNoticeTest`.)*

### Implementation cho User Story 6

- [x] T028 [US6] Tạo endpoint `GET /cong/nguoi-cao-tuoi/{nctId}/do-gui` trong `BE/belongings/dogui/web/CongDoGuiController.java`; màn web `frontend/src/tinh-nang/cong-nguoi-than/do-gui/`, app `mobile/lib/nguoi-than/do-gui/` (research K-12) *(2026-11-05: backend xong (`BelongingPortalController`, plan điểm 16); web, app chờ duyệt, giữ [ ].)* *(2026-11-06, nhóm E: web `PortalBelongings` (đồ, trạng thái, lịch sử, ảnh; không vị trí, không tên nhân viên; 403 nói rõ chỉ người đại diện, người được phép đón) Vitest 2/2; app `family/belongings/FamilyBelongingsScreen` flutter 2/2. Còn gắn vào màn P9 của cổng (thư mục `family-portal` của E) và thanh dưới phần người thân (G4): team-plan mục 8.)*

**Checkpoint**: Mọi user story của 013 chạy độc lập.

---

## Phase 9: Polish & Cross-Cutting

- [x] T033 [US6] *(Bổ sung 2026-10-18, Q-366)* Cài `BE/belongings/dogui/internal/DoGuiKenhNctPortImpl.java` và thêm AC-16 chủ đồ vào `QuyenTepProvider` `M12.ANH_DO_GUI`; test `BT/belongings/FR_030a_DoGuiKenhNguoiCaoTuoiIT.java` (quickstart G1; research K-16) *(2026-11-05: `ResidentChannelBelongingPortImpl`, AC-16 ở `BelongingPhotoPermission`, `FR_030a_ResidentChannelBelongingsIT` 2/2; plan điểm 17. Test tên `FR_030a_DoGuiKenhNguoiCaoTuoiIT` trong quickstart là `FR_030a_ResidentChannelBelongingsIT`.)*

- [x] T029 [P] Mở rộng `BT/common/HopDongApiTest.java` với `specs/013-personal-belongings/contracts/api-013.yaml`; mở rộng `NhomGhiNhanCoTriggerIT` cho `ban_giao_do_gui`, `lan_tra` (BR-M15-03) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `lan_tra` → `ban_giao_do_gui` (`loai`); ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(2026-11-05: ApiContractIT hết dòng pending; so operation và `TRANSLATED` chờ chủ dự án duyệt api-013, giữ [ ].)* *(2026-11-05, nhóm C: A duyệt api-013; `'013'` vào `TRANSLATED`, sinh `src/api/api013.js`; `checkOperations = true` xanh sau khi sửa lệch ở mã (plan điểm 20); còn 22 phản hồi lỗi ở `pendingResponses` chờ A chọn đổi schema `Problem` của api-013 sang schema chung (team-plan mục 8), giữ [ ].)* *(2026-11-06: làm theo phương án (a) dự kiến (commit 8f5114f2, chờ A review): `Problem` của api-013 theo api-004, khai 22 phản hồi lỗi bằng `ProblemBody`, bỏ `pendingResponses`; `ApiContractIT` xanh; plan điểm 21.)*
- [x] T030 Thay bản giả `DoGuiBanGiaoPort` (008), `MucViecSauQuaDoiPort` `DO_GUI` (004) bằng bản cài của 013 và chạy lại test 004, 008 *(2026-11-05: bản thật đã cài; test 004 (446 IT) và `staffing.HandoverIT` xanh; plan điểm 17.)*
- [x] T031 Chạy `./mvnw verify`, `npm test`, `flutter test` và kịch bản quickstart.md mục 3; đo SC theo quickstart mục 5 *(2026-11-05: `verify -Dit.forkCount=3` toàn kho đã chạy, kết quả ở progress.md; `npm test`, `flutter test` chưa có màn nên chưa chạy; giữ [ ].)* *(2026-11-06, nhóm F: `clean verify -Dit.forkCount=3` toàn kho lần 1 tìm ra hai lỗi của 013 (phạm vi `M12.INVENTORY_CHECK` khai trùng làm `FR_049_M03GovernanceIT` đỏ; so `Long` bằng `==` làm `FR_030a_ResidentChannelBelongingsIT` đỏ), đã sửa (commit b38bd208). Lần cuối: đơn vị, kiến trúc 1132/1132; IT 2743, đỏ 3 lớp không thuộc 013: `StaffCommandsHttpIT` (đỏ sẵn, team-plan mục 8 ghi E), `FR_014_015_ConsentAndDeathIT` (A, job nhả thông báo giờ yên tĩnh quét toàn bảng gặp dữ liệu sót, team-plan mục 8). Vitest 522/522, flutter 163/163, lint, analyze sạch. Đối chiếu quickstart mục 3 với test ở plan điểm 22.)* *(2026-11-08, B: ba "Đổi api" của api-013 đã duyệt 2026-11-07 (201 `{id}`, `selfCustodyConsent` kèm nút Rút đồng ý, `GET /family-portal/recipient-confirmations/{id}`) và bỏ `<div>` tạm ở `BelongingsPage`: plan điểm 27; không đổi nghiệp vụ.)*
- [x] T032 Rà truy vết: DBR-22, 23, 25 và BR-M12-01 → 09 có test; FR chung đã làm trong các task khác mà task chưa ghi số (quyền, nhật ký, thông báo, bảng giao tiếp, số liệu cung cấp…): FR-001, FR-001a, FR-002, FR-026, FR-026a, FR-027, FR-027a, FR-028a, FR-028c, FR-029, FR-031, FR-031a, FR-032 — mỗi FR có task hoặc test tương ứng (constitution XV) *(2026-11-05: bảng truy vết ở plan điểm 17; còn thiếu test đồng thời Trả/Kết thúc lưu trú, `ChayBuM12IT`, giữ [ ]. 2026-11-05 (nhóm A): đã rà các lớp test trong bảng đều tồn tại; thêm `K_03_EndingVsReturnConcurrencyIT` 2/2 (Q9 "Đồng thời"); còn thiếu `ChayBuM12IT` (T006, chờ A), SC-007, SC-008, `npm test`, `flutter test`, nên giữ [ ].)* *(2026-11-05, nhóm C: `M12JobCatchUpIT` thay `ChayBuM12IT` đã có (Q46); còn SC-007, SC-008, `npm test`, `flutter test`, giữ [ ].)* *(2026-11-06, nhóm F: bảng truy vết plan điểm 17 bổ sung test web, app ở plan điểm 22; thêm `SC_008_BelongingListFieldsIT` (SC-008 đo bằng test) và `FR_029_RoleAccessIT` (Q44). Còn SC-007 (thời gian thao tác tiếp nhận ≤ 2 phút, trả 5 đồ ≤ 5 phút) cần buổi nghiệm thu với người dùng thật (Hành chính), không đo được bằng test tự động, nên giữ [ ].)* *(2026-11-06, SC-007 đạt: B (vai Hành chính, `demo.hanhchinh`) đo trên web profile demo, schema `elder_care_demo_013`: tiếp nhận một đồ có giá trị (Điện thoại, có ảnh) dưới 2 phút, trả 5 đồ trong một lần dưới 5 phút, tính từ lúc chọn người cao tuổi tới lúc lưu. Người nhận khi đo là chính người cao tuổi (đồ không thuộc loại cần đồng ý, Q-253) vì demo chưa có dữ liệu người thân của 012; thao tác trên màn như trả cho người thân. Plan điểm 23.)*
- [x] T034 *(bổ sung 2026-10-29, research R-15 bản 2 của 000)* Khi viết migration và entity của feature, áp data-model mục 0: không tạo các bảng đã gộp, dùng bảng gộp, cột `JSON` và bảng chung (`CatalogApi`, `StatusHistoryApi`, `RecordEventApi`, `SimpleRecordApi`, `ResidentModuleStateApi`, `ReminderMarkers`, `TechnicalLocks`); test bảo vệ nhóm dữ liệu viết cho bảng gộp *(2026-10-30, audit cơ sở dữ liệu F-04, PR #63)* Mọi bảng tạo hoặc gộp khai nhóm dữ liệu: entity bằng `@DataGroup`, bảng JDBC bằng `COMMENT = 'DataGroup=CATALOG|BUSINESS|RECORD|MULTIPLE|TECHNICAL'` (backend/README.md mục 4); bảng `RECORD` có `trg_<bảng>_no_update`, `trg_<bảng>_no_delete`; bảng chứa nhóm 2 và nhóm 3 dùng `@DataGroup(MULTIPLE)`, cột `locked_at`, trigger `trg_<bảng>_row_lock`; dòng bảng chung đặt `entity_type` trùng `RetentionProvider.dataType()` của bản ghi cha; job dùng `SchedulerRuns` (module-interfaces 000 mục 1.8). `RecordGroupTriggerIT` kiểm. *(2026-11-05: migration V013_01, V013_02 theo R-15, nhóm dữ liệu khai đủ; phần `JOB` dùng `SchedulerRuns` chờ job M12 (T006), giữ [ ].)* *(2026-11-05, nhóm C: job M12 ghi lần chạy bằng `SchedulerRuns`; `RecordGroupTriggerIT` xanh.)*

---

## Dependencies & Execution Order

- **Setup → Foundational**: chặn mọi story
- **US1 (P1)** → **US2 (P1)** → **US3, US4 (P1)** song song
- **US5 (P2)**: sau US3
- **US6 (P3)**: sau US2

### Parallel Opportunities

- T002, T004, T007 song song; US3 và US4 song song; US6 song song với US5

## Parallel Example: User Story 3

```text
Task: "T016 NguoiNhanHopLeTest + DuBangChungLienHeTest + BR_M12_04 + FR_017a"
```

## Implementation Strategy

### MVP First

1. Phase 1–2 → US1 → US2 → US3
2. **Dừng và kiểm chứng**: tiếp nhận → bàn giao → trả đúng người
3. Thêm US4, US5

### Incremental Delivery

US1 → US2 → US3 → US4 → US5 → US6; mỗi bước chạy `./mvnw verify`.

## Notes

- 013 không tạo sự cố, phiếu kiểm kê, không gợi ý vị trí kiểm kê (Q-306, Q-307)
- Mọi mốc đọc `ThamSoApi` (CFG-M12-*, CFG-M10-08)
- Thao tác đồ gửi trên app chỉ trực tuyến

## Phase 10: Convergence

- [x] T035 Sửa 17 lệch hợp đồng `api-013.yaml` ghi ở `backend/src/test/resources/contract/known-mismatches.txt` (mã sửa cho khớp hợp đồng; nếu hợp đồng sai thì hỏi chủ dự án trước khi đổi), xóa đúng từng dòng khi hết lệch, `ApiContractIT` xanh per plan: R-14 so hợp đồng (contradicts)
  - *(2026-11-10, A)* Hết 17 dòng api-013: tiền `@Schema(types = {"integer"})` (springdoc bỏ qua `type`); tên schema riêng `HandoverCommandItem`, `ReturnCommandItem`, `InventoryItemCondition`, `InventoryCheckResult`, `IncidentOption` kèm trường bắt buộc (hai `ItemRequest` trùng tên làm mất `countedQuantity`, `incident`); `RecipientConfirmation` bắt buộc theo hợp đồng và có `signedForm` (người đại diện, tệp phiếu ký đã lưu). `./mvnw clean verify -Dit.forkCount=3` 2026-11-10: unit 1099, IT 662 xanh (21 phút 37 giây).

## Phase 11: Test luồng BF-14 dễ dùng (2026-12-04, Q-503)

**Mục tiêu**: chủ dự án duyệt làm hết đề xuất audit khi test BF-14 trên web: chọn người theo tên, khung bàn giao tách theo việc, phiếu trả và giấy đồng ý in PDF, thông báo rõ người và đồ.

- [x] T043 [P] Test `Q_503_EasierBelongingFlowIT` (custodians, family-contacts, trường mới của Belonging, hai PDF, nội dung thông báo thất lạc) phải đỏ trước khi cài
- [x] T044 `FamilyRightsApi.activeMembers` (012 cài, bản giả 012), `GET /residents/{id}/belongings/family-contacts`, `GET /belongings/custodians` (Hành chính, Điều dưỡng có tài khoản Hoạt động, hồ sơ Đang làm việc) per FR-033
- [x] T045 `Belonging` thêm `unit`, `holderName`, `conditionLevelId`, `residentName` (BelongingView có mức tình trạng; tên tra khi đọc) per FR-033 (c)
- [x] T046 PDF phiếu trả đồ `GET /residents/{id}/belongings/return-document`, giấy đồng ý `GET /belongings/{id}/self-custody-consent-document` (`PdfDocument`) per FR-034
- [x] T047 Nội dung thông báo thất lạc, hư hỏng, tìm thấy nêu người cao tuổi, đồ, số lượng, lý do per FR-032
- [x] T048 Web màn Đồ gửi (kho Elder_Care_Frontend): danh sách (tên người giữ, đơn vị, lọc đang ở viện, dòng phụ đồ tách), chi tiết, Tiếp nhận (tự chọn khi một người thân, gợi ý két cho đồ có giá trị), khung bàn giao tách nút theo việc, Trả (chọn tất cả, trạng thái, tình trạng điền sẵn, tải phiếu trả), đồng ý (tải giấy đồng ý), Kiểm kê (nhãn theo tên, đánh dấu tất cả Đúng), Nhân viên đang giữ (chọn theo tên), cổng người thân (đơn vị) per FR-033, FR-034
