---
description: "Danh sách task triển khai feature 010 – Chi phí phát sinh"
---

# Tasks: Chi phí phát sinh (010)

**Input**: Tài liệu thiết kế ở `specs/010-incurred-costs/` (plan.md, spec.md, research.md P-01 → P-15, data-model.md, contracts/api-010.yaml, contracts/module-interfaces.md, quickstart.md)

**Prerequisites**: 000, 002 đã xong Phase 2; 001 (`ThamGiaChuyenTrangThai`), 004 (`HopDongDocApi`, `DonGiaApi`, `NgayLuuTruApi`, `KyCuoiPort`, `MucViecSauQuaDoiPort`, `NguoiDaiDienPort`), 005 (sự kiện `KetQuaCoTinhPhi`, trạng thái có mặt), 006 (`SuKienTinhPhiThuoc*`, `DeNghiMuaHoPort`) đã có `api`.

**Rà phụ thuộc 2026-10-29 (develop e7b2b71; đã đồng bộ Q-394 → Q-397)**: các tên trong Prerequisites là tên logic của thiết kế, chưa đồng nghĩa đã có Java API. B (004) chưa đủ API hợp đồng/đơn giá/ngày lưu trú/kỳ cuối và fake; C (005) chưa có sự kiện tính phí/có mặt; D (006) đã có hai record tính phí và SPI mua hộ nhưng producer điều chỉnh và các nhánh nguồn còn thiếu. Xem contracts/module-interfaces.md mục 0 và plan.md#implementation-notes. A/chủ dự án đã duyệt bản dịch HTTP 2026-10-29; đã bắt đầu T001 và phần độc lập của T006, các phần nguồn vẫn chờ đúng chủ.

**Cập nhật 2026-11-04 (nền develop `62fdb4f2`)**: API bảng chung của A và API/fake tài chính của B đã có; ghi chú chờ khai báo ngày 29/10 ở trên là lịch sử. T002, T005–T007 đã kiểm xanh theo [plan.md#implementation-notes](plan.md#implementation-notes). T008 mới xong metadata/phạm vi, còn retention và quyền tệp; chưa đóng Phase 2. Quantity/newQuantity của 005 chờ nội dung quyết định chủ dự án; chưa tự quy đổi đơn vị. HTTP còn 17 response thành công thiếu schema, phải chốt trước task endpoint liên quan.

**Cập nhật 2026-11-05**: T008b kiểm xanh ba provider retention kỳ/bảng/khoản (106 unit/arch + 62 IT, gồm 9 ca mới). T008/Phase 2 vẫn mở: chuỗi hồ sơ 001 → 010 cần A/B/E review, chỉ mục theo nguồn chưa nối, metadata/quyền tệp mua hộ làm cùng T025. Quantity/newQuantity đã nhận đủ quyết định, còn producer C và consumer E; xem [checkpoint 05/11](plan.md#implementation-notes) và [quyết định lượng](research.md#care-quantity).

**Cập nhật phân rã kỹ thuật 2026-11-06**: T008 nghiệm thu provider của ba loại dữ liệu hiện có (T008a/T008b). Provider của mua hộ làm cùng T026/T027 khi tạo record/tệp; kiểm chuỗi hồ sơ thật 001 → 010, bảng chung và dọn chỉ mục nguồn là gate bắt buộc T033 trước khi hoàn tất feature hoặc đưa vào develop/vận hành. Không bỏ yêu cầu data-model mục 10 hoặc coi đề xuất SPI đã được áp dụng. Các trạng thái Phase 2 ở ghi chú ngày trước là lịch sử; xem plan mục "Phân rã lại provider theo dữ liệu thực có". Nghiệm thu Phase 2 giữ mở: lượt full có lỗi 004/T043 và bị gián đoạn. Người dùng chốt giữ E, bàn giao lỗi cho B; cho phép làm Phase 3 độc lập trong khi Phase 2 vẫn mở, xem [checkpoint 06/11](plan.md#implementation-notes). T008 chưa đánh xong.

**Tests**: Bắt buộc (constitution XV). Tên lớp test theo quickstart.md mục 4 và data-model.md mục 11.

**Lượt triển khai 07/11, T011–T014 và T020–T022:** đã bổ sung luồng lập phí ngày lưu trú, màn chọn nguồn, lưu căn cứ, listener tính lại/biến động và lệnh/màn điều chỉnh. Không chạy verify/test theo yêu cầu người dùng; các task vẫn `[ ]`. Nguồn chỉ mục/bán trú, mốc E+1 và consumer điều chỉnh thuốc còn thiếu dữ liệu/hợp đồng nguồn; không gọi ba nhóm task là hoàn tất. Phương án, file và phần còn lại ở [plan.md#implementation-notes](plan.md#implementation-notes).

**Giai đoạn**: Theo mục "Giai đoạn hiện tại" của CLAUDE.md (constitution IX); task của `mobile/` chỉ làm khi mục đó mở phần mobile, trừ màn mẫu thiết kế.

**Cập nhật 2026-10-22** (plan mục "Cập nhật 2026-10-22"; Q-378, Q-380, Q-385): thêm T036, T037 (port cho phiếu báo phí của 017). Không đánh số lại.

## Format: `[ID] [P?] [Story] Mô tả`

## Quy ước đường dẫn

- `BE/` = `backend/src/main/java/com/eldercare/backend/`, `BT/` = `backend/src/test/java/com/eldercare/backend/`, `MIG/` = `backend/src/main/resources/db/migration/`
- Module M11 (phần chi phí): `BE/billing/{api,ky,khoan,nguon,tinhgia,dieuchinh,muaho,kycuoi,xuat,cungcap,lich}/`; 017 thêm `billing.sodu`, 019 thêm `billing.muasam`
- Web `frontend/src/tinh-nang/chi-phi/{tra-cuu-nguon,bang-chi-phi,dieu-chinh,mua-ho,xuat-ke-toan}/`, `frontend/src/tinh-nang/cong-nguoi-than/chi-phi/`; app người thân `mobile/lib/nguoi-than/chi-phi/`

---

**Cập nhật 2026-10-18** (plan mục "Cập nhật 2026-10-18"; 009 FR-001a): sửa T003. Mã task cũ giữ nguyên.

**Chuẩn bị kỹ thuật 2026-10-29:** api-010.yaml và glossary mục 16 đã được A/chủ dự án duyệt; giữ 28 đường dẫn/29 thao tác và cấu trúc cũ. Data-model áp tiền DECIMAL(15,0), khóa bảng con theo cha. Tên BE/BT là logic; theo backend/README.md chỉ tạo gói có lớp, hàm thuần ở billing.internal.pricing.domain, fake chung ở support/fake/<module>/, không tạo gia010 hoặc gói rỗng. Mobile người thân đã mở, nhưng 010 không có màn app nhân viên. Đây chưa phải task triển khai hoàn thành.

## Phase 1: Setup

- [x] T001 Khung M11 theo backend/README.md: giữ package-info module, chỉ tạo gói có lớp (hiện pricing/internal/domain, api và domain của hai port nội bộ), không dựng cây gói rỗng. M11ArchTest có 4 test xanh: CostForBalancePort chỉ balance/procurement gọi; PurchaseBalancePort chỉ purchase của 010 gọi theo chiều P-12 (017 cài); job không lập khoản/bảng/điều chỉnh/đề nghị, trừ kỳ của viện; domain tính phí chỉ phụ thuộc Java thuần. Các rule port/job áp khi có lớp tương ứng; chưa nghiệm thu port/job hoặc Phase 1–2. TDD/test, lý do tách hai chiều port ở plan, plan.md#implementation-notes.
- [x] T002 Fixture nguồn qua FakeM11Config dùng lại đúng FakeRepresentatives do B/004 sở hữu; không có fake thứ hai hoặc fake production. CostSharedFakesTest kiểm thiếu bean trước khi nối, sau đó kiểm mặc định từ chối, đúng người và reset xanh. Các fake/sự kiện 011/012/014 đã có; fixture không thay producer thật.

---

## Phase 2: Foundational (chặn mọi user story)

**Purpose**: Khai báo `billing.api`, bảng kỳ, bảng, khoản, chỉ mục sự kiện; hàm thuần đơn giá; khung job.

**⚠️ CRITICAL**: Xong phase này mới làm user story.

- [x] T003 [P] Đã khai báo ba API/DTO, tám sự kiện và fake chung của E, 71 test M11 xanh (22 ca hợp đồng/schema/fake mới). Mới hoàn tất phần khai báo; producer, quyền, bộ dựng thông báo thật và bản cài thuộc task sau. Chi tiết plan.md#implementation-notes. Tạo `BE/billing/api/`: `ChiPhiCongNguoiThanApi`, `ChiPhiKyCuoiApi`, `ChiPhiThongKeApi`, record `SuKienTinhPhiNguon`, `SuKienTinhPhiNguonDaDoi` (cho 011, 012, 014 phát) và sự kiện `BangChiPhiDaChot`, `DeNghiMuaHoDaGui/DaQuyetDinh/DaHuy/DaMua`, `KhoanChiPhiDaDoi` (thông báo cài `CoYeuCauThongBao`, loại `CHI_PHI`, không tên thuốc) (contracts mục 1.2 → 1.6); bổ sung 2026-10-18 (009 FR-001a): sự kiện có người nhận là người thân khai `doiTuongThongTin` theo research P-13, test hợp đồng kiểm mọi yêu cầu tới người thân có đối tượng
- [x] T004 [P] Đã khai báo CostForBalancePort/PurchaseBalancePort tại provision/internal/domain và purchase/internal/domain, fake chung và test hợp đồng xanh. bangDaChot thuộc T036/T037; fallback khi thiếu bean kiểm ở consumer T027. Tạo port nội bộ `BE/billing/cungcap/port/ChiPhiChoSoDuPort.java` (`tongChuaChot`, `phiNgayCoSo`) và `BE/billing/muaho/port/SoDuMuaHoPort.java` (`soDuKhongDu`; không có bean thì không đặt dấu) (research P-12)
- [x] T005 Nền bảng chung R-15 dùng API thật của A: BillingResidentState, CostRecalculation và marker M11.SOURCE_PROCESSED. CostLockIT/CostSharedRowsIT kiểm khóa, rollback, append-only, precision DECIMAL và chống trùng xanh. Không tạo bảng đã gộp. Handler tính lại/chỉ mục/kỳ cuối thuộc T010/T020/T024, chưa triển khai bởi task nền này.
- [x] T005a Migration ba bảng riêng V010_01__costs.sql (cost_statement gồm kỳ, cost_item, cost_source_index) và V010_02__cost_data_groups.sql đã vào develop; CostSchemaIT 15/15 xanh trên MySQL. Test viết trước từng thấy thiếu bảng. Kiểm CHECK/UNIQUE, khóa theo dòng/cha, DECIMAL(15,0), tám dấu Q-395, cổng tính lại và quyền SQL retention theo data-model 0.2. Quyền SQL không thay RetentionProvider ở T008; chưa đóng Phase 2.
- [x] T006 [P] Đủ bốn hàm thuần: DongRounding, ResidencyDayFee, DayCareSessionFee, BillingPeriod ở billing.internal.pricing.domain. BillingPeriodTest 15 ca xanh: mốc hợp đồng dù nhập viện muộn/chưa nhập viện, buổi đầu bán trú, ngày hủy/kết thúc, thời điểm qua đời và ngày qua đời; không thêm DTO/API nguồn. Adapter 004 và kiểm bedReleased từ chính ngày giải phóng thuộc T011/T014, chưa nghiệm thu bằng test hàm thuần.
- [x] T006a [P] Tách phần chọn đơn giá độc lập của T014 vào nền: CostPricingService chỉ dùng ContractReadApi/UnitPriceApi đã công bố, giá hợp đồng đúng ngày hoặc giá ngoài hợp đồng đánh dấu tham chiếu trong transaction của caller, khoản trong gói có số tiền 0, thiếu giá giữ NULL, nhân lượng và làm tròn đồng cho sự kiện. Giữ căn cứ hợp đồng/phiên bản; 12 unit + 2 IT mới đỏ trước, xanh sau; bộ cuối 148 unit/arch + 85 IT xanh, Spotless sạch (plan.md#implementation-notes). Không tạo khoản/bảng hoặc thêm endpoint. Không đóng T014, T008 hoặc Phase 2 bằng task này; adapter lưu trú/bán trú, tính lại và thông báo còn task sau.
- [x] T007 CostLock khóa người trước bảng, transaction MANDATORY, bảo vệ cả hai lệnh đầu khi chưa có trạng thái. Khung M11DailyJob (00:20 Việt Nam)/M11HourlyJob có ShedLock, công tắc startup chung, SchedulerRuns và marker chạy bù nguyên tử. CostLockIT 6, CostJobCatchUpIT 8, SchedulingSwitchIT 2 xanh; test trước. Chỉ là khung; tác vụ chuyển kỳ/nhắc thật thuộc T016–T018/T027. Chưa mở rộng API runJobs của A.
- [x] T008 [P] Nền provider cho dữ liệu hiện có: FieldClassificationProvider cho kỳ/bảng/khoản, ScopeAssignmentProvider cho bảng/khoản và ba RetentionProvider theo data-model mục 9/10 (T008a/T008b). Nghiệm thu bằng test provider, quyền SQL retention và job chung; không đăng ký CorrectableRecordProvider. Provider mua hộ/quyền tệp thuộc T026/T027; toàn chuỗi hồ sơ thật, bảng chung và chỉ mục nguồn bắt buộc nghiệm thu ở T033 trước hoàn tất feature/merge/vận hành. Không dùng provider rỗng; không coi test nền là bằng chứng chuỗi liên module đã hoạt động.
  *(10/11/2026, A, nhánh `impl/010-finish`)* Đóng theo phân rã 06/11: T008a (`CostGovernanceIT`), T008b (`CostRetentionIT`) xanh; job chung `ExpiredDataPurgeIT` xanh trong clean verify 10/11; thêm provider `M11.COST_SOURCE_INDEX`. Chuỗi hồ sơ thật giữ ở T033.
- [x] T008a [P] Tách phần metadata/phạm vi hiện có từ T008: FieldClassificationProvider cho M11.COST_PERIOD/COST_STATEMENT/COST_ITEM (tài chính, thuốc), ScopeAssignmentProvider tra đúng người của bảng/khoản, không tin residentId caller. CostGovernanceIT 4 ca xanh sau đỏ thiếu provider; không có cơ chế đính chính chung cho M11.

- [x] T008b [P] Tách từ T008: CostRetention đăng ký M11.COST_PERIOD (mốc ngày tạo, CFG-M15-04), M11.COST_STATEMENT/M11.COST_ITEM (ResidentApi.finalStatusAt, CFG-M15-03). CostRetentionIT 9 ca đỏ trước, xanh sau; 106 unit/arch + 62 IT xanh, Spotless sạch. Có tham chiếu chưa hết hạn/khoản điều chỉnh khác kỳ, phân biệt kind và xóa/rollback bằng tài khoản retention. Chưa nghiệm thu toàn chuỗi hồ sơ thật hoặc chỉ mục nguồn; các phần tích hợp này được giữ là gate T033 (phân rã lại 06/11).

  Bổ sung 06/11: sửa delete(Collection) giữ thứ tự phụ thuộc caller đã xếp, không sort ID làm xóa khoản gốc trước khoản điều chỉnh. Ca hồi quy đỏ thật do fk_cost_item_original, sau sửa CostRetentionIT 10/10 và bộ 148 unit/arch + 72 IT xanh, Spotless hai file; không đổi API hoặc mã A/B.

**Checkpoint**: Phase 2 giữ mở, T008 chưa đánh xong: full verify chưa qua, có lỗi 004/T043. Người dùng cho E làm Phase 3 độc lập trong lúc bàn giao lỗi cho B; không coi ngoại lệ tiến độ này là nghiệm thu xanh. Provider mua hộ còn T026/T027, tích hợp chuỗi thật/dọn nguồn còn gate T033 trước hoàn tất feature/merge/vận hành.

---

## Phase 3: User Story 1 – Lập chi phí nháp theo sự kiện tính phí, mỗi khoản truy về đúng nguồn (Priority: P1) 🎯 MVP

**Goal**: Chỉ mục sự kiện tính phí dựng từ sự kiện của 005, 006, 011, 012, 014; ngày lưu trú, buổi bán trú tính từ 004 lúc tra cứu; Hành chính tra cứu và lập từng khoản hoặc hàng loạt; không có danh sách "chưa lập khoản" (FR-005 → FR-007, FR-011, DBR-15, BR-M11-01).

**Independent Test**: Người nội trú tính theo tháng có trong 3 ngày: 1 ngày vắng, thay tã 2 gói, 1 lần đưa đi khám, 1 liều nguồn viện, 1 buổi hoạt động có phí → tra cứu thấy đủ nguồn, lập hàng loạt, mỗi khoản trỏ đúng nguồn.

### Tests cho User Story 1

- [x] T009 [P] [US1] Test `BT/billing/BR_M11_01_LapTheoSuKienIT.java`, `FR_005_HangLoatIT.java`, `DBR_15_MotKhoanMoiDonViIT.java`, `LapTrungDongThoiIT.java`, `FR_007_NgayChuaKetThucIT.java`, `FR_011_ThoiGianTinhPhiIT.java`: lập trùng đơn vị bị `UNIQUE` chặn (kể cả đồng thời); hàng loạt trả nguồn bị bỏ qua; ngày chưa kết thúc dấu `LAP_TRUOC`; ngoài thời gian tính phí bị chặn (Q1 → Q6)
  *(10/11/2026, A, nhánh `impl/010-finish`)* Gom ở `T009_SourceCostFromEventsIT` (5 ca): loại, đơn vị, dịch vụ lấy từ danh mục 004; thuốc giữ đơn vị dùng, khác đơn vị tính giá thì bỏ qua, không quy đổi; lập lại cùng đơn vị bị bỏ qua (DBR-15); đỏ với hành vi cũ rồi xanh. Bổ sung cùng ngày (8 ca): `DBR_15_twoConcurrentCommandsForTheSameUnit_createOneItem` (hai luồng, một khoản; xanh ngay nhờ khóa theo người đã có), `FR_011_*` hai ca (trước ngày bắt đầu hợp đồng, sau mốc dừng tính phí của 004; ngày mốc dừng vẫn tính) đỏ rồi xanh sau khi thêm `FinalBillingWindow.outsideEventPeriod`. Ngày chưa kết thúc dấu `CREATED_IN_ADVANCE` giữ ở `FinalPeriodIT`.

### Implementation cho User Story 1

- [x] T010 [US1] Cài listener chỉ mục `BE/billing/nguon/internal/ChiMucSuKienListener.java` cho `KetQuaCoTinhPhi` (005), `SuKienTinhPhiThuoc` (006), `SuKienTinhPhiNguon` (011, 012, 014); chống trùng `su_kien_nguon_da_xu_ly` (research P-04) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `su_kien_nguon_da_xu_ly` → `moc_da_nhac`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**

  Hoàn tất T010 06/11: ba listener/chỉ mục chống lặp, giữ lượng 12,3 qua V010_03; bộ cuối 164 unit/arch + 97 IT xanh, 0 skip, Spotless qua. Xem plan.md#implementation-notes. Không coi producer thật/đính chính T021 hoặc toàn Phase 3 đã xong.

- [x] T011 [US1] Cài `BE/billing/nguon/internal/TraCuuNguonService.java` (gộp chỉ mục với ngày lưu trú `NgayLuuTruApi` và buổi bán trú tính lúc tra cứu; không lọc "chưa lập khoản") và `LapKhoanService.java` (từng khoản và hàng loạt; tạo bảng `DANG_MO` khi khoản đầu tiên; đơn giá qua `TinhDonGia` US2)
  *(10/11/2026, A, nhánh `impl/010-finish`)* `SourceServiceMetadata` (Q2, Q3), `DayCareBillingSources` (buổi có lịch theo mã `<người>:<ngày>:<buổi>`, giá tháng chia số buổi có lịch cả tháng trừ ngày khu nghỉ; buổi phát sinh từ `AttendanceDetermined.adHocSession`), lệnh lập theo mã buổi; `V010_05` thêm `usage_unit` và loại `DAY_CARE_SESSION` cho chỉ mục. Test: `DayCareBillingSourcesTest` 4, `SourceCostPricingTest` 6, `T009_SourceCostFromEventsIT` 5, `BillingSourceEventsTest` 4.

  Một phần T011 đã kiểm: tra chỉ mục theo người/loại/ngày, nguồn đã có khoản vẫn hiện, nối đúng đơn vị và khoản hiệu lực; 8 IT truy vấn và 7 unit chọn nguồn đỏ trước/xanh sau. Còn adapter lịch, metadata chủ nguồn và lệnh lập khoản. Hợp đồng sourceUnits/billingUnit được chủ dự án duyệt 06/11; xem contracts/source-metadata-handoff-2026-11-06.md.

- [x] T012 [US1] Tạo `BE/billing/nguon/web/NguonController.java` (`GET /chi-phi/ban-ghi-nguon`, `POST /chi-phi/khoan/theo-su-kien`) và màn web `frontend/src/tinh-nang/chi-phi/tra-cuu-nguon/` (không có bộ lọc "chưa lập khoản", hiển thị nguồn bị bỏ qua) với test Vitest
  *(10/11/2026, A, nhánh `impl/010-finish`)* Endpoint đã có (`CostSourceController`, `CostSourceHttpTest`, `ApiContractIT`); màn `BillingSources` dùng mã nguồn mới không cần sửa; vitest charges 24/24.

**Checkpoint**: Lập khoản theo nguồn chạy độc lập.

---

## Phase 4: User Story 2 – Đơn giá và số tiền đúng căn cứ (Priority: P1)

**Goal**: Đơn giá theo nội dung hợp đồng tại ngày phát sinh hoặc phiên bản đơn giá; thuộc gói 0 đồng; ngày vắng nội trú tính như ngày lưu trú, chặn từ chính ngày Giải phóng giường (Q-395); thiếu đơn giá thì đánh dấu, tính lại khi có phiên bản (FR-008 → FR-013, DBR-16, BR-M11-02, 03, 09, BR-M02-06 phần 010).

**Independent Test**: Hợp đồng giá tháng 9.300.000 đồng tháng 10 (31 ngày) có gói gồm tã; phiên bản "đưa đi khám" đổi giữa tháng; phụ lục đổi giá tháng từ 20/11 → số tiền từng khoản đúng.

### Tests cho User Story 2

- [x] T013 [P] [US2] Test `BT/billing/DBR_16_DonGiaNgayPhatSinhIT.java`, `BR_M11_02_PhienBanDonGiaIT.java`, `BR_M11_03_ThuocGoiIT.java`, `FR_012_ThieuDonGiaIT.java`, `PhuLucDoiGiaIT.java`, `NgayVangHeSoIT.java`: căn cứ lưu ở `can_cu_don_gia`; khoản theo sự kiện không có ô nhập số tiền; `PhienBanDonGiaDaTao` tính lại khoản thiếu đơn giá chưa chốt (Q10, Q11, Q14)
  *(10/11/2026, A, nhánh `impl/010-finish`)* Theo tên thực: `CostPricingServiceTest` 7 (DBR-16, BR-M11-02, BR-M11-03), `SourceCostPricingTest` (FR-009 bán trú, FR-012 thiếu dịch vụ), `T009_SourceCostFromEventsIT.FR_012_*`, `CostRecalculationIT` 15 (tính lại theo phiên bản, phụ lục).

### Implementation cho User Story 2

- [x] T014 [US2] Cài `BE/billing/tinhgia/internal/TinhDonGia.java` (`HopDongDocApi.noiDungTaiNgay`, `DonGiaApi`, gói, `NgayLuuTruApi` (vắng, đã giải phóng giường; Q-395), `PhiNgayLuuTru`, `LamTronDong`; ghi `can_cu_don_gia`, `gia_tri_nguon_da_dung`) và listener `PhienBanDonGiaDaTao`, `PhuLucDaApDung` (research P-05). Phần chọn giá và tiền sự kiện dùng lại CostPricingService của T006a; không cài bản thứ hai. Adapter lưu trú/bán trú, ghi căn cứ vào khoản và listener vẫn chưa xong
  *(10/11/2026, A, nhánh `impl/010-finish`)* Định giá buổi bán trú (tháng, buổi, buổi phát sinh) trong `SourceCostPricing`, `CostPricingService.catalog`; tính lại khoản buổi bán trú qua cùng công thức; khoản chưa có dịch vụ (Q3) được tính lại khi có phiên bản đơn giá.

**Checkpoint**: Số tiền đúng căn cứ.

---

## Phase 5: User Story 3 – Kiểm tra, duyệt và chốt bảng chi phí (Priority: P1)

**Goal**: Hành chính kiểm tra (hàng loạt), Quản lý viện duyệt và chốt; tách quyền; gửi chốt khi không còn Nháp; cảnh báo biến động; chốt nguyên tử, lưu tổng, phát `BangChiPhiDaChot` một lần; kỳ chuyển trạng thái theo lịch (FR-001 → FR-004, FR-014 → FR-017, FR-030 → FR-033, DBR-17, BR-M11-06, 07).

**Independent Test**: Bảng tháng 10 của A gồm 40 khoản: kiểm tra 38, để 1 Nháp, 1 thiếu đơn giá; thử gửi chốt, chốt; trả lại một khoản; hoàn tất rồi chốt; thử sửa sau chốt.

### Tests cho User Story 3

- [x] T015 [P] [US3] Test đơn vị `BT/billing/BR_M11_07_BienDongTest.java`, `KiemTraVuotTest.java`. *(07/11: tên thực PeriodCostChangeTest, PurchaseExcessCheckTest, 6 ca xanh, gồm mẫu số kỳ trước bằng 0, sau các lượt đỏ; cảnh báo biên nghiêm ngặt, đủ tháng, thứ tự ba loại và hai ngưỡng mua hộ.)*
- [x] T016 [P] [US3] Test `BT/billing/FR_015_HangLoatIT.java`, `BR_M11_06_ChotBangIT.java`, `FR_033_ChotNguyenTuIT.java`, `FR_004_VeDangMoIT.java`, `DBR_17_BangDaChotIT.java`, `FR_017_TachQuyenIT.java`: không gửi chốt khi còn Nháp; khoản Nháp mới làm bảng về Đang mở; chốt trong lúc lập khoản mới (đồng thời); trigger chặn sửa sau chốt; người kiểm tra không tự duyệt (Q16 → Q24, Q41). *(07/11: gom tại CostWorkflowIT, 20/20 xanh trên MySQL sau các lượt đỏ; gồm hai transaction với snapshot cũ, rollback lỗi nhật ký, duyệt riêng, lý do vượt và HTTP che thuốc/ETag. Không thay nghiệm thu nguồn thật của T033.)*

### Implementation cho User Story 3

- [x] T017 [US3] Cài `BE/billing/khoan/internal/KhoanService.java` (bảng chuyển khoản: kiểm tra, bỏ kiểm tra, duyệt có lý do chấp nhận vượt, trả lại, hủy) và `BE/billing/ky/internal/BangChiPhiService.java` (gửi chốt với `BienDongKy`, trả lại, chốt nguyên tử dưới khóa bảng: khoản → `DA_CHOT`, `bang_chi_phi_tong_loai`, `tong`, kỳ → `DA_CHOT` khi bảng cuối, phát `BangChiPhiDaChot`) (research P-06 → P-08) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `bang_chi_phi_tong_loai` → cột `JSON` của `bang_chi_phi`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T017a [US3] *(tách kỹ thuật 07/11 từ T017)* Phần lệnh vòng đời/chốt: CostItemService, CostStatementService, khóa/locking read, ETag, tổng JSON, nhật ký, thông báo và sự kiện chốt; CostWorkflowIT 20 xanh. Đã bổ sung lịch sử lệnh và cảnh báo khi kỳ trước bằng 0; chuỗi nguồn thật còn gate T033. Chi tiết thay đổi kỹ thuật xem contracts/phase5-contract-handoff-2026-11-07.md.
- [x] T018 [US3] Đăng ký việc hằng ngày: tạo kỳ ngày 1, `DANG_MO → CHO_CHOT` hết tháng (`han_chot` CFG-M11-01), gỡ dấu lập trước, nhắc hạn chốt và người chưa có bảng thường
  *(07/11: CostDailyTaskTest 3, CostWorkflowIT ca lịch/gỡ dấu SQL, CostJobCatchUpIT 9 và SchedulingSwitchIT 2 xanh; test mới kiểm kỳ và marker thật commit khi actor là Bộ lập lịch. Đã thấy đỏ vì thiếu căn cứ audit trước sửa. Giá trị nguồn đổi, nhắc bảng bổ sung và nghiệm thu nguồn thật vẫn theo T014/T021/T024/T033.)*
- [x] T019 [US3] Tạo `BE/billing/khoan/web/KhoanController.java` (`GET /chi-phi/khoan/{id}`, `POST /chi-phi/khoan/kiem-tra`, `/{id}/bo-kiem-tra`, `/duyet`, `/{id}/tra-lai`, `/{id}/huy`) và `BE/billing/ky/web/BangController.java` (`GET /chi-phi/bang`, `/{id}`, `POST /{id}/gui-chot`, `/tra-lai`, `/chot` với `If-Match`, `GET /chi-phi/ky`); màn web `frontend/src/tinh-nang/chi-phi/bang-chi-phi/`
  *(07/11: ba controller và 12 operation khoản/bảng/kỳ, ApiContractIT so hợp đồng; web qua client sinh, 9 test gồm phân quyền, bộ lọc, cảnh báo kỳ trước bằng 0, lịch sử, 403 và tải ETag sau 412; lint/build qua. A review phần đăng ký 010 và hợp đồng bổ sung trong PR.)*

**Checkpoint**: Đã cài T015–T019 và kiểm theo phạm vi Phase 5; kết quả tại plan.md#implementation-notes. Không chạy `verify` theo yêu cầu người dùng. Chưa commit; T008, Phase 3/4 và gate nguồn thật T033 vẫn mở, không coi Phase 5 là nghiệm thu toàn feature.

---

## Phase 6: User Story 4 – Tính lại trước chốt, khoản điều chỉnh sau chốt (Priority: P2)

**Goal**: Nguồn đổi trước chốt → tính lại, về Nháp hoặc hủy, có lịch sử; sau chốt → biến động và báo Hành chính, Hành chính lập khoản điều chỉnh (có thể bảng bổ sung); tổng gốc + điều chỉnh ≥ 0 (FR-018 → FR-020, FR-025 → FR-027, BR-M11-05).

**Independent Test**: Đính chính số lượng tã khi bảng mở; hủy ghi nhận một liều sau chốt; đính chính ngày giải phóng giường sau chốt; Hành chính lập miễn giảm → kết quả từng tình huống.

### Tests cho User Story 4

- [x] T020 [P] [US4] Test `BT/billing/BR_M11_05_TinhLaiIT.java`, `FR_027_BaoSauChotIT.java`, `FR_026_TongKhongAmIT.java`: tính lại ghi `lich_su_tinh_lai`; khoản Đã kiểm tra/Đã duyệt về Nháp; sau chốt chỉ ghi biến động, không tính sẵn số chênh lệch; điều chỉnh vượt làm tổng âm bị chặn (Q7, Q25, Q26) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `lich_su_tinh_lai` → `lich_su_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** *(07/11 lượt tiếp: gom tại CostRecalculationIT, 8/8 qua MySQL thật; thêm kiểm rollback audit, chống lặp sau chốt và reset biến session khi SQL lỗi. Test thiếu transaction đỏ trước khi thêm MANDATORY rồi xanh. Định giá được cô lập tại service billing; chưa thay nghiệm thu producer B/C/D, đồng thời hoặc toàn Phase 6. Không chạy verify.)*

### Implementation cho User Story 4

- [x] T021 [US4] Cài listener nguồn đổi `BE/billing/nguon/internal/NguonDoiListener.java` (`KetQuaTinhPhiDaDinhChinh`, `SuKienTinhPhiThuocDaDieuChinh/DaDinhChinh`, `NgayLuuTruDaDoi`, `TrangThaiCoMatDaDoi`, `NgayNghiBanTruDaDoi`, `BaoVangBanTruDaGhi`, `SuKienTinhPhiNguonDaDoi`): tính lại với `@tinh_lai`, về Nháp, hủy; sau chốt thêm `bien_dong_nguon_sau_chot` và báo Hành chính (research P-06) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `bien_dong_nguon_sau_chot` → `su_kien_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
  *(10/11/2026, A, nhánh `impl/010-finish`)* Thêm listener `MedicationBillAdjustedEvent` (lượng 0 là hủy; nguồn chưa vào chỉ mục thì bỏ qua) và `ActivityCostSourceChanged`; `CostSourceChangeEventsTest` 4 đỏ rồi xanh.
- [x] T022 [US4] Tạo bảng `bien_dong_nguon_sau_chot` (nhóm 3) trong `MIG/V010_02__bien_dong.sql`; cài `BE/billing/dieuchinh/internal/DieuChinhService.java` (lập khoản điều chỉnh, bảng bổ sung khi kỳ đã chốt, kiểm tổng không âm dưới khóa bảng gốc) và endpoint `POST /chi-phi/khoan/{id}/dieu-chinh`, `GET /chi-phi/bien-dong-sau-chot`; màn web `frontend/src/tinh-nang/chi-phi/dieu-chinh/` (không có số chênh lệch tính sẵn) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `bien_dong_nguon_sau_chot` → `su_kien_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**

*(07/11 lượt cuối T022: DTO/schema HTTP đúng hợp đồng, quyền thật, idempotency, bảng bổ sung, hai miễn giảm đồng thời và điều chỉnh chờ chốt đã kiểm MySQL/HTTP. CostRecalculationIT 15/15, ApiContractIT xanh; 12 test web, lint phần sửa và build native qua. T021 đã kiểm listener generic qua publication thật, còn nguồn thuốc/bán trú và thứ tự đính chính.)*

**Checkpoint**: T020/T022 [x]; T021 còn mở vì hợp đồng nguồn. Kết quả và bàn giao tại plan.md#implementation-notes. Không chạy verify, không commit/push; chưa nghiệm thu toàn Phase 6.

---

## Phase 7: User Story 5 – Kỳ cuối khi kết thúc lưu trú hoặc qua đời (Priority: P2)

**Goal**: `KyCuoiPort` tạo, tính lại, hủy mốc dừng trong lệnh của 004; điều kiện `KT_A_CHI_PHI`; qua đời; việc sau qua đời `CHI_PHI_KY_CUOI` (FR-029, FR-034 → FR-036, BR-M11-08).

**Independent Test**: Hồ sơ kết thúc ngày 20/11, chốt kỳ cuối; đổi ngày 22/11 trước và sau chốt; quá ngày dự kiến; qua đời lúc 10:00 ngày 15/11 cho người khác.

### Tests cho User Story 5

- [x] T023 [P] [US5] Test đơn vị `BT/billing/DieuKienChiPhiKyCuoiTest.java` và `BT/billing/BR_M11_08_KyCuoiIT.java`, `FR_034_DoiNgayKetThucIT.java`, `FR_035_QuaNgayKetThucIT.java`, `FR_029_BangBoSungIT.java`, `FR_036_QuaDoiIT.java`, `KT_A_ChiPhiIT.java` (Q27 → Q32)

### Implementation cho User Story 5

- [x] T024 [US5] Cài `BE/billing/kycuoi/internal/KyCuoiPortImpl.java` (`taoKyCuoiNhap`, `tinhLai`, `huyMocDung`; MANDATORY), `DieuKienChiPhiKyCuoi.java`, bean `ThamGiaChuyenTrangThai` (`@Order` sau 007; `KT_A_CHI_PHI` `coTheMien = true`; tác động `GHI_NHAN_QUA_DOI`, `HUY_TIEP_NHAN`), `MucViecSauQuaDoiPort` `CHI_PHI_KY_CUOI`, `ChiPhiKyCuoiApi`; listener `HoSoKetThuc*`; việc hằng ngày quá ngày kết thúc (research P-10)

**Checkpoint triển khai:** T023/T024 đã cài và kiểm riêng xanh: 26 ca trong FinalPeriodConditionTest, FinalPeriodIT, FinalPeriodSourceTest, FinalPeriodStatusIT. Lượt hồi quy 116 ca (billing, kiến trúc, ApiContractIT) trước ca ranh giới cuối xanh; sau bổ sung trường hợp bảng tháng đã chốt, 26 ca kỳ cuối chạy lại xanh. Tên lớp/đường dẫn logic gộp theo plan mục Ghi chú triển khai, Phase 7. Không chạy verify theo yêu cầu chủ dự án.

**Nghiệm thu liên module giữ mở:** lượt mở rộng test cũ 001/004 có 9 assertion đỏ do fixture fake vẫn ghép bean thật mới (77 ca, 68 qua, 0 error/skip). B review/cập nhật fixture hoặc thay fake bằng dữ liệu thật theo gate T033; không sửa test B hay coi toàn bộ phase đã nghiệm thu xanh. Chi tiết tại [plan](plan.md#implementation-notes) và docs/team-plan.md mục 8.

---

## Phase 8: User Story 6 – Chi phí nhập tay và đề nghị mua hộ (Priority: P2)

**Goal**: Khoản nhập tay chỉ ngoài danh mục; đề nghị mua hộ với ngưỡng CFG-M11-02, đồng ý người đại diện hoặc Quản lý viện, xin bổ sung, ghi đã mua, vượt số đồng ý; thuốc mua hộ cho 006 (FR-021 → FR-024, BR-M11-04, BR-M11-07).

**Independent Test**: Khoản nhập tay cho mục đã có trong danh mục (bị chặn) và ngoài danh mục; hai đề nghị 300.000 và 800.000 đồng; người đại diện đồng ý; ghi đã mua vượt số.

### Tests cho User Story 6

- [x] T025 [P] [US6] Test `BT/billing/BR_M11_04_NhapTayIT.java`, `BR_M11_07_MuaHoIT.java`, `FR_023a_NguoiDaiDienIT.java` (gồm BR-M10-10: người đại diện đồng ý hoặc từ chối qua cổng, 012 FR-046a), `FR_024_VuotSoDongYIT.java`, `Q139_ThuocMuaHoIT.java`: hai người đại diện quyết định đồng thời chỉ một thắng; dấu số dư không đủ qua `SoDuMuaHoPort`; nhắc chờ đồng ý CFG-M15-05, 06 (Q34 → Q37)
  *(10/11/2026, A, nhánh `impl/010-finish`)* `PurchaseAssistanceIT` 19/19 (thêm 5 ca: nhập tay trùng danh mục kể cả Ngừng hiệu lực, nhập tay ngoài danh mục và chặn ngày tương lai (gồm phí chấm dứt sớm của T036), mua hộ theo danh mục, mua gấp Q-269 đạt và bị chặn), `PurchasedMedicationsTest` 2 (Q-139); đỏ rồi xanh.

### Implementation cho User Story 6

- [x] T026 [US6] Cài các record mua hộ qua API bảng chung theo R-15 (không tạo migration riêng; V010_04 đã dùng cho version bảng chi phí): `de_nghi_mua_ho` (`trang_thai ENUM('NHAP','CHO_DONG_Y','DUOC_PHEP_MUA','TU_CHOI','HUY','DA_MUA')`; `dang_cho_bo_sung`; trigger chặn đổi khi trạng thái cuối), `de_nghi_gui_nguoi_dai_dien`, `quyet_dinh_mua_ho` (nhóm 3; `loai` `DONG_Y|TU_CHOI|RUT_BO_SUNG|XIN_BO_SUNG`) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `de_nghi_mua_ho` → `ho_so_chung`; `de_nghi_gui_nguoi_dai_dien`, `quyet_dinh_mua_ho` → `su_kien_chung`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.** Khi khai báo record mua hộ, bổ sung FieldClassificationProvider/ScopeAssignmentProvider và retention theo hồ sơ cho đề nghị/quyết định theo data-model mục 9/10; kiểm phần đính kèm bảng chung bằng API A, không tạo provider rỗng ở Phase 2.
- [x] T027 [US6] Cài `BE/billing/muaho/internal/DeNghiMuaHoService.java` (bảng chuyển data-model mục 6; người đại diện qua `NguoiDaiDienPort`; ghi đã mua tạo khoản `MUA_HO`, chứng từ qua `TepApi`; `DeNghiMuaHoPort` cho 006), khoản nhập tay trong `KhoanService.java`, nhắc trong `ViecHangGioM11` (research P-09) Cài FilePermissionProvider cho M11.PURCHASE_ASSISTANCE_RECEIPT khi ghi tệp chứng từ thật, kiểm quyền theo contracts/module-interfaces mục 1.1 và chuỗi lưu giữ tệp/record; không tự mở rộng vai trò hoặc API A.
  *(10/11/2026, A, nhánh `impl/010-finish`)* `ManualCostService` (Q4), bằng chứng gắn `M11.COST_ITEM_EVIDENCE` có quyền tải; mua hộ theo danh mục kiểm qua `UnitPriceApi.service`; mua gấp cần thuốc hoặc vật tư y tế trong danh mục và Bác sĩ, Điều dưỡng đang làm việc, dấu `URGENT_EXCESS`; `PurchasedMedications` cài `PurchaseAssistancePort` cho 006.
- [x] T028 [US6] Tạo endpoint `POST /chi-phi/khoan/nhap-tay`, `/de-nghi-mua-ho`, `/{id}/gui`, `/dong-y`, `/tu-choi`, `/xin-bo-sung`, `/rut-bo-sung`, `/huy`, `/ghi-da-mua`; màn web `frontend/src/tinh-nang/chi-phi/mua-ho/`; app `mobile/lib/nguoi-than/chi-phi/` (đồng ý/từ chối) với test flutter
  *(10/11/2026, A, nhánh `impl/010-finish`)* `POST /costs/items/manual` (gỡ khỏi pending `ApiContractIT`); web `ManualCostForm`, ô vật phẩm danh mục, mua gấp ở `PurchaseRequests` (vitest đỏ rồi xanh); app người thân mở `PurchaseConsentScreen` cho người đại diện từ màn người cao tuổi (`portal_screen_test` đỏ rồi xanh). Đã thử trên trình duyệt với backend demo: lập khoản nhập tay trả 201.

**Tiến độ 08/11/2026:** T026 có bản cài bảng chung, metadata/phạm vi, quyền chứng từ và retention; `PurchaseAssistanceIT` 14/14 qua, gồm phân trang theo hạn, tham chiếu khoản, xóa/rollback chuỗi và quyền tải. T025/T027/T028 giữ mở cho nhập tay, danh mục/thuốc/ngoại lệ y tế khẩn và Q139 chờ API B/D; điều hướng cổng/app chờ A. Luồng mua hộ ngoài danh mục, 9 endpoint, web tải chứng từ và màn mobile độc lập đã cài. Kết quả hồi quy và phạm vi cụ thể ở [plan.md](plan.md#implementation-notes); nghiệm thu chuỗi nguồn thật/xóa blob ở T033 không bị bỏ qua.

**Checkpoint**: Mua hộ chạy độc lập.

---

## Phase 9: User Story 7 – Người thân xem bảng chi phí, kế toán nhận dữ liệu kỳ đã chốt (Priority: P3)

**Triển khai 08/11/2026:** bản cài API người thân/016, port 017, xuất CSV/XLSX, ba endpoint, màn web và mobile độc lập đã có. Lần xuất dùng nhật ký chung, không tạo bảng riêng. T031 còn A nối điều hướng cổng; T036 còn ca phí chấm dứt sớm phụ thuộc nhập tay T025. Phạm vi và quyết định ở plan mục “Phase 9–10, 08/11/2026”; kết quả kiểm ở docs/progress.md.

**Goal**: Cổng người thân (bảng, tạm tính, tổng chưa chốt) theo quyền xem chi phí; xuất kế toán XLSX/CSV toàn bộ hoặc chưa từng xuất; dữ liệu cho 016, 017 (FR-037 → FR-042).

**Independent Test**: Chốt bảng tháng 10 của 3 người, 1 người chưa chốt; xuất kỳ, xuất lại; đối chiếu file; mở cổng bằng người thân có và không có quyền xem chi phí.

### Tests cho User Story 7

- [x] T029 [P] [US7] Test đơn vị `BT/billing/TongTamTinhTest.java` và `BT/billing/FR_039_XuatKeToanIT.java` (SC-009), `FR_019_TenThuocIT.java`, `FR_038_TamTinhIT.java`, `FR_038a_TongChuaChotIT.java` (Q38 → Q40)
  *(10/11/2026, A, nhánh `impl/010-finish`)* Theo tên thực: `ProvisionalCostTotalTest` (FR-038), `CostSummariesTest` (FR-038, FR-038a), `FamilyPortalCostsTest` (FR-019, FR-043), `CostProvisionIT` (FR-038a, FR-039, FR-041, FR-042); clean verify 10/11: `CostProvisionIT` 25/25.

### Implementation cho User Story 7

- [x] T030 [US7] Tạo bảng `lan_xuat_ke_toan`, `lan_xuat_bang` (nhóm 3) trong `MIG/V010_04__xuat.sql`; cài `BE/billing/xuat/internal/XuatKeToanService.java` (nhật ký hành động; đặt `lan_xuat_dau_id`) và `BE/billing/cungcap/internal/` (`ChiPhiCongNguoiThanApi`, `ChiPhiThongKeApi`, `ChiPhiChoSoDuPort`; tên thuốc đọc qua 006 khi được phép) (research P-11) **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `lan_xuat_ke_toan`, `lan_xuat_bang` → hành động `nhat_ky`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
- [x] T031 [US7] Tạo endpoint `POST /chi-phi/ky/{id}/xuat`, `GET /nguoi-cao-tuoi/{nctId}/chi-phi/bang`, `/chi-phi/tam-tinh`; màn web `frontend/src/tinh-nang/chi-phi/xuat-ke-toan/`, `frontend/src/tinh-nang/cong-nguoi-than/chi-phi/`; app người thân phần bảng và tạm tính
  *(10/11/2026, A, nhánh `impl/010-finish`)* Cổng web: `family-portal/live/LiveCostStatements` (chuyển từ `charges/FamilyCosts`, bỏ import chéo feature), `LivePurchaseConsent` cho người đại diện, nối vào `LiveCostsPage`; app: nút "Xem bảng chi phí", "Đề nghị mua hộ"; nhãn loại chi phí lên `common/costLabels.js`. vitest 962/962, flutter test người thân 74/74.

**Checkpoint**: Mọi user story của 010 chạy độc lập.

---

### Bổ sung 2026-10-22 (FR-042, bảng giao tiếp "Gửi 017"; Q-378, Q-380)

- [x] T036 [P] [US7] Test `BT/billing/BangDaChotPortIT.java` (quickstart P1): đủ khoản Đã chốt, tổng theo loại khớp `bang_chi_phi_tong_loai`; khoản thuốc không có tên thuốc; khoản điều chỉnh có kỳ gốc; bảng chưa chốt trả rỗng; thêm ca phí chấm dứt sớm ngoài danh mục (P2) vào `BR_M11_04_NhapTayIT` **Theo R-15 (data-model mục 0, 0.1; sửa câu chữ 2026-10-30): không tạo bảng riêng cho các bảng sau mà ghi vào bảng đích: `bang_chi_phi_tong_loai` → cột `JSON` của `bang_chi_phi`; ràng buộc giữ theo cột "Cách giữ sau gộp" của 0.1.**
  *(10/11/2026, A, nhánh `impl/010-finish`)* Cổng `bangDaChot` kiểm ở `CostProvisionIT.FR_042_*` (chỉ khoản Đã chốt, tổng đã lưu, không tên thuốc); ca phí chấm dứt sớm ngoài danh mục ở `PurchaseAssistanceIT.FR_021_manualItemOutsideCatalog_*`. Thêm `CostForBalance.baseDailyFee` đủ bốn trường hợp 017 FR-016, Q-223 (`CostForBalanceDailyFeeTest` 5, đỏ rồi xanh).
- [x] T037 [US7] Thêm `bangDaChot` vào `ChiPhiChoSoDuPort` (`BE/billing/cungcap/port/`) và cài trong `BE/billing/cungcap/internal/` (research P-12); cập nhật bản giả cho test của 017 (luật "Đổi api")

### Bổ sung 2026-11-28 (Q-472; spec "Cập nhật 2026-11-28", FR-009, FR-021b, SC-002)

- [x] T039 [US2] Test (đỏ trước) `ResidencyMonthFeeTest`, `SourceCostPricingTest`: hợp đồng dài hạn hết hạn 07/12, giá 9.000.000 đồng; kết thúc dự kiến 23/11 → tháng 11 = 9.000.000 / 30 × 23, tháng 12 không có khoản; kết thúc 07/12 → tháng 11 đủ giá, tháng 12 = 9.000.000 / 31 × 7; vào và ra cùng tháng; qua đời giữa tháng (quickstart R1 → R3)
- [x] T040 [US2] Cài tháng chứa mốc dừng ở `ResidencyMonthFee`, `CostSourceLookup`, `SourceCostPricing`; đổi ngày kết thúc dự kiến trong cùng tháng hoặc sang tháng khác thì khoản tháng chứa mốc được tính lại (`FinalPeriodService`, `CostRecalculationService`); test IT ở `FinalPeriodIT` (quickstart R4) *(2026-11-28, E: đã cài; test đơn vị xanh; `FinalPeriodIT.Q_472_endDateChangeAndCancel_*` chưa chạy được vì máy thiếu `TEST_DB_*`)* *(2026-12-07, E: `FinalPeriodIT` 11/11, có ca trên; đóng)*
- [x] T041 [US2] Test (đỏ trước) rồi cài gói ngắn ngày giá tháng: một khoản `PACKAGE` mỗi gói, về sớm không trừ, qua đời chia theo ngày, ngày quá hạn hợp đồng theo ngày (quickstart R5 → R7) *(2026-11-28, E: `ResidencyPackageFee` + `ResidencyPackageFeeTest` 7 ca đỏ rồi xanh; `SourceCostPricingTest` ca gói; `FinalPeriodStore.covered` phủ ngày của gói, IT `FinalPeriodIT.Q_472_packageItemCoversEveryDayOfItsPackage`; `SourceCostCommands` nhận mã `người:P:yyyy-MM-dd`)*
- [x] T042 [US6] Test (đỏ trước) rồi cài FR-021b: `depositPercent` ở `POST /costs/items/manual`, kiểm điều kiện kỳ cuối, số dư cọc > 0, không gửi cùng `unitPrice`; `ApiContractIT` với hợp đồng mới (quickstart R8, R9) *(2026-11-28, E: đã cài; `ManualCostDepositPenaltyTest` 6 ca xanh (viết test trước nhưng chạy lần đầu sau khi cài); `ApiContractIT` chưa chạy được vì máy thiếu `TEST_DB_*`)* *(2026-12-07, E: `ApiContractIT` xanh, `ManualCostDepositPenaltyTest` 6/6; đóng)*
- [x] T043 [US6] Kho web: chạy `npm run gen:api`; màn lập khoản nhập tay ở bảng kỳ cuối có lựa chọn "Phạt theo % tiền cọc" (ô phần trăm, hiện số dư cọc và số tiền tính được); test Vitest *(2026-11-28, E, kho web nhánh `fix/bf10-demo-followup`: `ManualCostForm` thêm "Phạt theo % tiền cọc"; `ManualCostForm.test.jsx` 2 ca đỏ rồi xanh; `npm test` 1577 xanh, lint, build; `gen:api` chỉ đổi chú thích `api010.js`)*

## Phase 10: Polish & Cross-Cutting

**Triển khai 08/11/2026:** cập nhật pending Contract 010, nối `referencing(M01.RESIDENT)` và phân trang ứng viên. SPI 000 T112 đã có nên không còn chờ A mở rộng SPI cho tham chiếu hồ sơ → bảng/khoản; phần dọn chỉ mục nguồn và nghiệm thu chuỗi thật vẫn giữ mở ở T033. Ngày 09/11 đã chạy clean verify: unit/arch 1.242 ca xanh; IT 3.057 ca có 27 failure, 26 error, 2 skip; còn lỗi định dạng ở test bổ sung giữa lượt chạy. Phần 010 đã sửa và kiểm lại riêng; không đánh hoàn tất toàn phase khi các gate liên module chưa xanh.

- [x] T032 [P] Mở rộng `BT/common/HopDongApiTest.java` với `specs/010-incurred-costs/contracts/api-010.yaml`; mở rộng `NhomGhiNhanCoTriggerIT` cho bảng nhóm 3 của 010. *(07/11: kéo phần đăng ký hợp đồng lên Phase 5 vì controller mới cần được kiểm ngay; file thực `common/ApiContractIT`, chỉ thêm Contract 010 và 17 operation chưa cài vào pending, giữ checkOperations=true và mọi assertion. Ngày 09/11 kiểm ApiContractIT và RecordGroupTriggerIT xanh; endpoint nhập tay chưa cài vẫn giữ pending, không coi đó là nghiệm thu T028.)*
- [x] T033 Thay bản giả `KyCuoiPort`, `DeNghiMuaHoPort`, `MucViecSauQuaDoiPort` ở test của 004, 006 bằng bản cài của 010 và chạy lại; khi 011, 012, 014, 017 có bản thật chạy lại US1, US6. Bắt buộc nghiệm thu lưu giữ liên module theo data-model mục 10: hồ sơ thật 001 → bảng/khoản 010 và bảng chung (lịch sử/nhật ký/đính chính/marker), tham chiếu 017 khi có bản thật; chặn xóa hồ sơ khi khoản/nhật ký còn hạn, xóa đúng thứ tự và rollback nguyên tử. Chỉ mục cost_source_index phải dọn khi nguồn bị loại bỏ, có hợp đồng ánh xạ loại/ID với A và chủ nguồn; không băm ID hoặc tự đổi event. Chờ A review/cài đề xuất contracts/proposal-retention-cross-module-2026-11-06.md (mở rộng 000 T070/T071; task gốc của A đã xong); E chỉ cài phần E sau hợp đồng được duyệt. T033 giữ [ ] đến khi kiểm thật xanh; đây là gate trước hoàn tất feature, merge develop hoặc vận hành, không được thay bằng test provider dùng hồ sơ giả.
  - *(2026-11-12, A, luồng E)* Hai phần còn lại xong ở `ResidentRetentionIT` (hồ sơ 001 thật, job chạy thật): `T033_FR_051a_balanceLedgerAndTransactionsFollowTheRealResidentChainWithCosts` (sổ, giao dịch nộp tiền, thanh toán bảng, điều chỉnh của 017 cùng bảng, khoản, khoản điều chỉnh của 010: chưa hết hạn giữ, hết hạn xóa cả chuỗi) đỏ trước khi sửa (đợt dừng vì `fk_balance_transaction_original`: chuỗi gắn mọi giao dịch thẳng vào hồ sơ nên thứ tự xóa phụ thuộc thứ tự tập), sửa `BalanceRetention` (giao dịch theo sổ rồi theo giao dịch được trỏ; sổ chỉ dẫn tới giao dịch không trỏ giao dịch gốc) rồi xanh; `T033_FR_051_failureMidChainWithCostRows_rollsBackTheWholeChain` (spy provider hồ sơ ném lỗi ở bước xóa hồ sơ, sau khi đã xóa khoản, bảng, giao dịch, sổ: không dòng nào mất, đợt ghi `stopped`; lần sau xóa cả chuỗi) xanh. `ResidentRetentionIT` 4/4, `ExpiredDataPurgeIT` 3/3, `CostRetentionIT` 3/3. Còn thấy (ngoài task, team-plan mục 8): cặp cấn trừ của 017 trỏ nhau hai chiều (`linked_transaction_id`) nên không xóa được bằng khóa ngoại hiện có. Đóng.
  - *(2026-11-11, A)* Đề xuất `proposal-retention-cross-module-2026-11-06.md` đã được thay bằng 000 T112 (`RetentionProvider.referencing(DataRef)`, chủ dự án duyệt 2026-11-06); 010 cài ở `CostRetention`, chỉ mục nguồn có khóa kỹ thuật (V010_06). Nghiệm thu với hồ sơ thật: `ResidentRetentionIT.T033_FR_051a_costStatementsAndItemsFollowTheRealResidentChain` (hồ sơ 001 thật có lịch sử, đính chính, marker; bảng, khoản, khoản điều chỉnh 010; job chạy thật: chưa hết hạn thì giữ cả chuỗi, hết hạn thì xóa cả chuỗi đúng thứ tự khóa ngoại), xanh (test viết sau mã). Còn: rollback khi lỗi giữa chuỗi có dòng chi phí, tham chiếu 017 (`BalanceRetention`) trong cùng chuỗi; giữ [ ].
  - *(2026-11-11, A)* Chưa làm phần thay bản giả ở test 004 (`EndingTestBase` dùng `FakeFinalPeriods`, `FakeM02PortsConfig` gỡ `costStatusParticipant`); `FakePurchaseAssistancePort` không còn test nào dùng (006 chạy bản thật). Phần nghiệm thu lưu giữ liên module chờ chủ dự án duyệt `contracts/proposal-retention-cross-module-2026-11-06.md`.
  - *(2026-11-11, A, đợt 3)* Phần thay bản giả xong: `T033_RealFinalPeriodIT` (004 lập hồ sơ kết thúc gọi `FinalPeriodService` thật, mã bảng kỳ cuối lưu ở hồ sơ; điều kiện `END_A_COSTS` do participant thật của 010 báo; mục việc sau qua đời `FINAL_PERIOD_COSTS` của 010 thật); `FakePurchaseAssistancePort` không còn test 006 nào dùng; US1 `T033_RealSourceEventsIT` (điểm danh Có mặt ở hoạt động có thu phí qua lệnh thật của 014 → 010 ghi chỉ mục nguồn sau commit → Hành chính lập khoản nháp, thành tiền theo phiên bản đơn giá dịch vụ 004); US6 `PurchaseAssistanceIT` bỏ `FakeFamilyRelationshipsConfig`, người đại diện là quan hệ thật của 012. Còn phần nghiệm thu lưu giữ liên module: chờ chủ dự án duyệt `contracts/proposal-retention-cross-module-2026-11-06.md`, giữ [ ].
  *(10/11/2026, A, nhánh `impl/010-finish`)* Đã làm phần chỉ mục: `V010_06` thêm khóa kỹ thuật `id` cho `cost_source_index`, provider `M11.COST_SOURCE_INDEX` đi theo hồ sơ M01 (`CostRetentionIT` 3, đỏ rồi xanh). Còn chạy lại test 004, 006, 017 với bean thật và nghiệm thu chuỗi hồ sơ thật (đợt "Chạy lại test với bean thật").
- [x] T034 *(2026-11-13: chủ dự án (A) nhận tự nghiệm thu kịch bản quickstart và đo SC bằng demo tay, đánh dấu theo yêu cầu của A; phần test tự động theo `clean verify`, `npm test`, `flutter test` ngày 2026-11-12 trên `impl/acceptance-2026-11-12`, ghi ở docs/progress.md)* Chạy `./mvnw verify`, `npm test`, `flutter test` và kịch bản quickstart.md mục 3; đo SC theo quickstart mục 5
- [x] T035 Rà truy vết data-model mục 11: DBR-15, 16, 17, 23 và BR-M11-01 → 09, BR-M02-06 (phần 010), BR-M10-10 (phần 010) có test; FR chung đã làm trong các task khác mà task chưa ghi số (quyền, nhật ký, thông báo, bảng giao tiếp, số liệu cung cấp…): FR-028, FR-043, FR-044 — mỗi FR có task hoặc test tương ứng (constitution XV)
  *(10/11/2026, A, nhánh `impl/010-finish`)* Đã ghi tên test thực cho DBR, BR, FR-011, FR-028, FR-043, FR-044 ở data-model mục 11. Thêm ca kiểm thông báo FR-044 (xanh ngay vì luồng đã cài, giữ làm test hồi quy): `CostWorkflowIT.FR_044_*`, `CostRecalculationIT.FR_044_*`, `FinalPeriodIT.FR_044_*` 2 ca, `CostDailyTaskTest.FR_044_*`, phần nhắc quá hạn trong `PurchaseAssistanceIT.FR_023a_*`. Còn thiếu test cho bước gửi cảnh báo biến động (phần tính có `PeriodCostChangeTest`).
- [x] T038 *(bổ sung 2026-10-29, research R-15 bản 2 của 000)* Khi viết migration và entity của feature, áp data-model mục 0: không tạo các bảng đã gộp, dùng bảng gộp, cột `JSON` và bảng chung (`CatalogApi`, `StatusHistoryApi`, `RecordEventApi`, `SimpleRecordApi`, `ResidentModuleStateApi`, `ReminderMarkers`, `TechnicalLocks`); test bảo vệ nhóm dữ liệu viết cho bảng gộp *(2026-10-30, audit cơ sở dữ liệu F-04, PR #63)* Mọi bảng tạo hoặc gộp khai nhóm dữ liệu: entity bằng `@DataGroup`, bảng JDBC bằng `COMMENT = 'DataGroup=CATALOG|BUSINESS|RECORD|MULTIPLE|TECHNICAL'` (backend/README.md mục 4); bảng `RECORD` có `trg_<bảng>_no_update`, `trg_<bảng>_no_delete`; bảng chứa nhóm 2 và nhóm 3 dùng `@DataGroup(MULTIPLE)`, cột `locked_at`, trigger `trg_<bảng>_row_lock`; dòng bảng chung đặt `entity_type` trùng `RetentionProvider.dataType()` của bản ghi cha; job dùng `SchedulerRuns` (module-interfaces 000 mục 1.8). `RecordGroupTriggerIT` kiểm. Đã có data-model 0.1 và phần độc lập T005a xanh; còn tích hợp API bảng chung sau 000 T108. 010 chưa có bảng cũ nên không tạo migration chép/xóa bảng cũ.
  *(10/11/2026, A, nhánh `impl/010-finish`)* 010 không tạo bảng gộp mới: `V010_05`, `V010_06` chỉ thêm cột cho `cost_source_index` (TECHNICAL); mua hộ dùng `SimpleRecordApi`, `RecordEventApi`; bằng chứng nhập tay qua `FileApi`; job dùng `SchedulerRuns`. `RecordGroupTriggerIT` xanh trong clean verify 10/11.

---

## Dependencies & Execution Order

- **Setup → Foundational**: chặn mọi story; Foundational của 010 chặn 011, 012, 014 (phát `SuKienTinhPhiNguon`) và 017 (port, `BangChiPhiDaChot`)
- **US1, US2 (P1)**: sau Foundational; US1 dùng `TinhDonGia` của US2 (làm US2 song song hoặc trước)
- **US3 (P1)**: sau US1
- **US4, US5, US6 (P2)**: sau US3
- **US7 (P3)**: sau US3

### Parallel Opportunities

- T003, T004, T006, T008 song song
- US4, US5, US6 song song sau US3

## Parallel Example: User Story 3

```text
Task: "T015 BR_M11_07_BienDongTest + KiemTraVuotTest"
Task: "T016 FR_015/BR_M11_06/FR_033/FR_004/DBR_17/FR_017 IT"
```

## Implementation Strategy

### MVP First

1. Phase 1–2 → US2 → US1 → US3
2. **Dừng và kiểm chứng**: tra cứu nguồn → lập → kiểm tra → duyệt → chốt; `BangChiPhiDaChot` phát một lần
3. Thêm US4, US5 trước khi 017 bắt đầu

### Incremental Delivery

US2 → US1 → US3 → US4 → US5 → US6 → US7; mỗi bước chạy `./mvnw verify` và kịch bản quickstart tương ứng.

## Notes

- 010 không lập khoản, bảng, điều chỉnh thay actor; không gợi ý đơn giá, không tính sẵn chênh lệch (Q-306, Q-307)
- Mọi mốc đọc `ThamSoApi` (CFG-M11-*, CFG-M15-05, 06, CFG-M02-09)
