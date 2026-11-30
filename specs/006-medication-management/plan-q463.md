# Nhận thuốc bắt buộc trước khi cho uống (Q-490): kế hoạch triển khai

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Điều dưỡng phải "Nhận thuốc" một liều (lưu người nhận, giờ nhận) trước khi ghi Đã dùng hoặc Từ chối; người khác không nhận, không ghi được liều đã có người nhận.

**Architecture:** Bản ghi liều `medication_dose` giữ người nhận và giờ nhận (đổi tên cột `claimed_by_id`, bỏ `claim_expires_at`). `DoseWorkflowService` có lệnh nhận và trả lại; `DoseAdministrationService` chặn Đã dùng, Từ chối khi chưa nhận. Ghi ngoại tuyến mang `receivedAt` trong nội dung `M07.DOSE_RESULT`, máy chủ ghi lần nhận lúc đồng bộ. App và web thêm nút Nhận thuốc, Nhận tất cả thuốc giờ này, Trả lại.

**Tech Stack:** Spring Boot 4.1, Java 25, Flyway, MySQL 8.0; Flutter (ChangeNotifier, drift); React 19, Vitest.

**Spec:** [design-q463-nhan-thuoc.md](design-q463-nhan-thuoc.md) (chủ dự án duyệt 2026-11-29).

## Global Constraints

- Nhánh hiện tại của cả ba kho (`fix/daily-care-and-meal-menu` ở kho này và kho web, `fix/daily-care-mobile` ở kho app); không đổi nhánh. Commit theo đợt, message không ghi attribution Claude.
- Không tạo bảng mới. Migration chỉ dùng cú pháp có ở cả MySQL 8.0 và 8.4.
- Không áp cho PRN, liều Mang theo (`leaveHandoverId != null`), ghi theo báo lại (`reportedByType` có giá trị), sửa Đã dùng muộn qua đính chính (`/corrections/M07.DOSE_RESULT/...`).
- Cần nhận: Đã dùng (`administer`), Từ chối (`refuse`). Không cần nhận: Không thực hiện (`skip`), Hoãn (`postpone`), Tạm giữ (`hold`).
- Người nhận được: như người xác nhận liều hiện nay, `DoseAssigneeResolver.requireAuthorizedNurse(residentId, floorAreaId, accountId, now)`.
- Liều nhận được: Đến giờ, Trễ, kể cả đang có dấu Hoãn (dùng `lockedOpenDose` của `DoseWorkflowService`).
- Thuốc kiểm soát đặc biệt (`requiresOnline`): không nhận ngoại tuyến.
- Mã lỗi: 409 `DOSE_NOT_RECEIVED` ("Chưa nhận thuốc của liều này (BR-M07-26)"), 409 `DOSE_RECEIVED_BY_OTHER` ("Liều đã có Điều dưỡng khác nhận (BR-M07-26)", properties `receivedBy`, `receivedByName`, `receivedAt`); trả lại thiếu lý do: 422 `REASON_REQUIRED`.
- Chữ trên màn: "Nhận thuốc", "Nhận tất cả thuốc giờ này", "Đã nhận: <tên> · HH:mm", "Trả lại", "Lý do trả lại".
- `docs/business/nghiep-vu.md` đang có thay đổi chưa commit không thuộc kế hoạch này: trước khi sửa, xem `git diff` của file; khi commit, chỉ đưa vào phần của Q-490 nếu phần kia không cùng người làm, còn không tách được thì hỏi chủ dự án.

## Review Focus

- Hai điều dưỡng cùng bấm Nhận thuốc một liều gần như cùng lúc: chỉ một người nhận được, người sau 409 `DOSE_RECEIVED_BY_OTHER` (khóa `residentMedicationLock` như lệnh ghi kết quả). Test ở Task 3.
- Người nhận đổi phân công giữa ca rồi người mới vào ghi: người mới bị 409 `DOSE_RECEIVED_BY_OTHER` cho tới khi người cũ Trả lại; sau Trả lại, người mới nhận được. Test ở Task 3.
- Đồng bộ ngoại tuyến khi liều đã có người khác nhận trực tuyến: bản ngoại tuyến bị từ chối vào kết quả đồng bộ, không ghi đè. Test ở Task 4.
- Liều đã có kết quả rồi bấm Trả lại: 409 `INVALID_TRANSITION`, giữ nguyên người nhận. Test ở Task 3.
- App mất mạng giữa Nhận thuốc và ghi kết quả: kết quả xếp hàng vẫn mang `receivedAt`, không bị máy chủ chặn `DOSE_NOT_RECEIVED`. Test ở Task 6.

---

### Task 1: Tài liệu nghiệp vụ, spec, data-model

**Files:**
- Modify: `docs/business/nghiep-vu.md` (bảng Q mục 24.2 thêm Q-490; BR-M07-26 đoạn "Nhận liều" quanh dòng 1460; Q-428 ghi "thay bằng Q-490"; CFG-M07-08 ghi "không còn dùng (Q-490)")
- Modify: `docs/business/luong-nghiep-vu.md:239-240` (BF-07 bước 3a viết lại; bước 4 bỏ "(liều chung của tầng: mọi Điều dưỡng có ca tại tầng)", thêm "Đã dùng, Từ chối phải đã Nhận thuốc")
- Modify: `specs/006-medication-management/spec.md` (mục "Cập nhật 2026-11-29 (Q-490)" dưới mục 2026-11-26; US2 thêm kịch bản nhận; FR-026 thêm điều kiện nhận)
- Modify: `specs/006-medication-management/data-model.md` (bảng liều: `received_by_id`, `received_at`; bỏ `claimed_by_id`, `claim_expires_at`)

- [ ] **Step 1:** Xem `git diff docs/business/nghiep-vu.md`, ghi lại phần đang có sẵn.
- [ ] **Step 2:** Viết Q-490: "Nhận thuốc bắt buộc, lưu lại. Điều dưỡng được xác nhận liều ghi Nhận thuốc cho liều Đến giờ, Trễ, Hoãn; lưu người nhận, giờ nhận, không hết hạn. Đã dùng, Từ chối phải đã nhận và do chính người nhận ghi; Không thực hiện, Hoãn, Tạm giữ không cần. Người nhận Trả lại được khi chưa có kết quả, bắt buộc lý do; nhật ký giữ lần nhận, trả lại. Không áp PRN, Mang theo, ghi theo báo lại. Ngoại tuyến: nhận cùng kết quả khi đồng bộ, bản tới trước thắng; thuốc kiểm soát đặc biệt nhận trực tuyến. Thay Q-428." Sửa BR-M07-26, BF-07, spec, data-model theo đúng nội dung này.
- [ ] **Step 3:** Kiểm không còn chữ "Nhận liều" ngoài ghi chú lịch sử: `grep -rn "Nhận liều" docs/business specs/006-medication-management` chỉ còn dòng Q-428 và dòng lịch sử 2026-11-26.
- [ ] **Step 4: Commit** `docs(006): Q-490 nhận thuốc bắt buộc trước khi cho uống`

### Task 2: Cột người nhận và hành vi của bản ghi liều

**Files:**
- Create: `backend/src/main/resources/db/migration/V006_100__dose_receipt.sql`
- Modify: `backend/src/main/java/com/eldercare/backend/medication/internal/dose/domain/MedicationDose.java:108-112, 287-301`
- Test: `backend/src/test/java/com/eldercare/backend/medication/MedicationDoseReceiptTest.java`

**Interfaces:**
- Produces: `void receive(Long nurseId, Instant now)`, `void returnReceipt(Instant now)`, `boolean isReceived()`, `boolean isReceivedBy(Long accountId)`, `Long getReceivedById()`, `Instant getReceivedAt()` trên `MedicationDose`. Bỏ `claim`, `clearClaim`, `isClaimActive`, `getClaimedById`, `getClaimExpiresAt`.

- [ ] **Step 1: Viết test hỏng** `MedicationDoseReceiptTest`:
  - `receive_storesNurseAndTime`: sau `receive(7L, T)` thì `getReceivedById() == 7`, `getReceivedAt() == T`, `isReceivedBy(7L)` đúng, `isReceivedBy(8L)` sai, trạng thái liều không đổi.
  - `returnReceipt_clearsBoth`: sau `returnReceipt(T2)` thì `isReceived()` sai, hai trường `null`.
- [ ] **Step 2:** Chạy `.\mvnw.cmd test "-Dtest=MedicationDoseReceiptTest"`; kỳ vọng lỗi biên dịch vì chưa có `receive`.
- [ ] **Step 3:** Migration: `ALTER TABLE medication_dose RENAME COLUMN claimed_by_id TO received_by_id, DROP COLUMN claim_expires_at, ADD COLUMN received_at DATETIME(6) NULL COMMENT 'Thời điểm Nhận thuốc (BR-M07-26, Q-490)';` và sửa COMMENT `received_by_id` thành "Điều dưỡng nhận thuốc của liều". Cài các hàm ở Interfaces; đổi tên trường `claimedById` → `receivedById`.
- [ ] **Step 4:** Chạy lại test; kỳ vọng PASS. Chạy `.\mvnw.cmd test-compile` để thấy mọi chỗ còn dùng hàm claim cũ (sửa ở Task 3).
- [ ] **Step 5:** Commit cùng Task 3 (Task 2 một mình không biên dịch được nếu còn chỗ gọi `getClaimedById`); nếu biên dịch được thì commit `feat(006): cột người nhận thuốc của liều (Q-490)`.

### Task 3: Lệnh Nhận thuốc, Trả lại và chặn ghi kết quả (trực tuyến)

**Files:**
- Modify: `backend/src/main/java/com/eldercare/backend/medication/internal/dose/service/DoseWorkflowService.java` (thêm `receive`, `returnReceipt`)
- Modify: `backend/src/main/java/com/eldercare/backend/medication/internal/dose/service/DoseAdministrationService.java:108, 230` (`administerDose`, `refuseDose`)
- Modify: `backend/src/main/java/com/eldercare/backend/medication/web/DoseController.java` (hai endpoint mới, cạnh `/hold`)
- Create: `backend/src/main/java/com/eldercare/backend/medication/web/request/ReturnDoseRequest.java` (`record ReturnDoseRequest(String reason)`)
- Modify: `backend/src/main/java/com/eldercare/backend/medication/internal/dose/service/DoseExtras.java`, `DoseExtrasService.java:64-67`, `web/response/DoseBodies.java:152-155, 196-197`
- Modify: `specs/006-medication-management/contracts/api-006.yaml` (`/medication-doses/{doseKey}/receive`, `/medication-doses/{doseKey}/return`; schema liều: `receivedBy`, `receivedByName`, `receivedAt` thay `claimedBy`, `claimExpiresAt`; mô tả `/postpone` dòng 299 bỏ `DOSE_CLAIMED`)
- Modify: `specs/000-shared-foundation/glossary.md` (Nhận thuốc `receive`, Trả lại thuốc `return`, người nhận thuốc `receivedBy`)
- Create: `backend/src/test/java/com/eldercare/backend/medication/BR_M07_26_DoseReceiptIT.java` (kế thừa nền như `BF07_NewCommandsIT`, dùng lại fixture `setUp` của lớp đó)
- Modify: `backend/src/test/java/com/eldercare/backend/medication/BF07_NewCommandsIT.java`, `BF07_DoseRulesTest.java`, `BR_58_FeeEventTest.java`, `DBR_13_DoseAlreadyClosedTest.java` (nhận trước khi `administer`, `refuse`)

**Interfaces:**
- Consumes: hàm của `MedicationDose` ở Task 2; `ActorNames.of(Long)`; `AuditLogApi.write(AuditLogEntry)` (xem cách dựng `AuditLogEntry` ở `AccountService`).
- Produces:
  - `DoseDetailView DoseWorkflowService.receive(String doseKey, Long accountId, Instant now)`
  - `DoseDetailView DoseWorkflowService.returnReceipt(String doseKey, String reason, Long accountId, Instant now)`
  - `POST /api/v1/medication-doses/{doseKey}/receive` (header `Idempotency-Key`, không body) → 200 `DoseBody`
  - `POST /api/v1/medication-doses/{doseKey}/return` (body `{reason}`) → 200 `DoseBody`
  - `DoseBody.receivedBy: Long`, `receivedByName: String`, `receivedAt: Instant`
  - `static void DoseAdministrationService.requireReceivedBy(MedicationDose dose, Long recorderId)` ném 409 theo Global Constraints (Task 4 dùng lại)

- [ ] **Step 1: Viết test hỏng** `BR_M07_26_DoseReceiptIT`:
  - `administer_withoutReceive_is409DoseNotReceived`
  - `refuse_withoutReceive_is409DoseNotReceived`
  - `skip_and_postpone_doNotNeedReceive` (200)
  - `receive_thenAdministerBySameNurse_succeeds_andKeepsReceiver` (sau Đã dùng, `GET` liều vẫn có `receivedBy`, `receivedAt`)
  - `receive_byOtherNurse_is409ReceivedByOther_withReceiverName`
  - `administer_byOtherNurseAfterReceive_is409ReceivedByOther`
  - `returnReceipt_requiresReason_422`, `returnReceipt_byNonReceiver_is409ReceivedByOther`, `returnReceipt_afterResult_is409InvalidTransition`
  - `returnReceipt_thenNewAssigneeCanReceive` (đổi phân công giữa ca theo fixture có sẵn)
  - `receive_isWrittenToAuditLog_andReturnToo` (đọc `AuditLogApi.recorded(...)` với `entityType` liều)
  - `administer_reportedByOrLeaveHandover_doesNotNeedReceive`
- [ ] **Step 2:** Chạy `.\mvnw.cmd verify "-Dit.test=BR_M07_26_DoseReceiptIT" "-Dtest=NONE" "-Dsurefire.failIfNoSpecifiedTests=false"`; kỳ vọng FAIL (404 ở `/receive`, 200 thay vì 409 ở `administer`).
- [ ] **Step 3:** Cài `receive`, `returnReceipt` trong `DoseWorkflowService` dùng `lockedOpenDose` và `requireAuthorizedNurse`; người khác đã nhận → `DOSE_RECEIVED_BY_OTHER`; chính mình nhận lại → trả về như cũ (không đổi `receivedAt`). Ghi `AuditLogApi.write` cho mỗi lần nhận, trả lại (lý do ở nội dung). Trong `administerDose`, `refuseDose`: sau `rejectIfClosed`, nếu không phải `offlineFlag`, không có `reportedByType`, không có `leaveHandoverId` thì gọi `requireReceivedBy(dose, recorderId)`. Thêm endpoint, trường phản hồi (tên qua `ActorNames`), hợp đồng, glossary.
- [ ] **Step 4:** Sửa bốn lớp test cũ: gọi `/receive` (hoặc `dose.receive(...)` ở test đơn vị) trước `administer`, `refuse`; `administer_blocksDuplicateConfirmation_andDoesNotSetClaim` đổi tên `..._andKeepsReceiver`.
- [ ] **Step 5:** Chạy IT mới, `BF07_NewCommandsIT`, `ApiContractIT`, `PermissionMatrixIT`, `ModuleBoundaryTest`, `*ArchTest` và test đơn vị của medication; kỳ vọng xanh. `.\mvnw.cmd spotless:apply`.
- [ ] **Step 6: Commit** `feat(006): nhận thuốc, trả lại và chặn ghi kết quả khi chưa nhận (Q-490)`

### Task 4: Ghi ngoại tuyến mang lần nhận

**Files:**
- Modify: `backend/src/main/java/com/eldercare/backend/medication/internal/dose/service/DoseResultOfflineContent.java` (thêm `Instant receivedAt` cuối record; constructor cũ truyền `null`)
- Modify: `backend/src/main/java/com/eldercare/backend/medication/internal/dose/service/DoseResultOfflineHandler.java:147-172`
- Modify: hợp đồng nội dung `M07.DOSE_RESULT` ở `specs/006-medication-management/contracts/api-006.yaml` hoặc `module-interfaces.md` (nơi đang mô tả nội dung đồng bộ)
- Test: `backend/src/test/java/com/eldercare/backend/medication/BR_27_TwoOfflineCopiesTest.java`, thêm ca vào `BR_M07_26_DoseReceiptIT`

**Interfaces:**
- Consumes: `MedicationDose.receive`, `DoseAdministrationService.requireReceivedBy` (Task 3).

- [ ] **Step 1: Viết test hỏng** trong `BR_M07_26_DoseReceiptIT`:
  - `offlineAdministered_withReceivedAt_recordsReceiptAtDeviceTime_andResult`
  - `offlineAdministered_withoutReceivedAt_isRejectedDoseNotReceived` (vào kết quả đồng bộ, liều không đổi)
  - `offlineAdministered_whenOtherNurseReceivedOnline_isRejectedReceivedByOther`
  - `offlineSkipped_withoutReceivedAt_isAccepted`
- [ ] **Step 2:** Chạy IT; kỳ vọng FAIL.
- [ ] **Step 3:** Trong handler, với ADMINISTERED, REFUSED (không có `leaveHandoverId`): chưa ai nhận và `receivedAt != null` → `dose.receive(user, receivedAt)`; đã có người khác nhận → từ chối `DOSE_RECEIVED_BY_OTHER`; `receivedAt == null` và chưa nhận → từ chối `DOSE_NOT_RECEIVED`. Từ chối theo cách handler đang từ chối bản thứ hai (BR-M07-20).
- [ ] **Step 4:** Chạy IT, `BR_27_TwoOfflineCopiesTest`, `ApiContractIT`; kỳ vọng xanh.
- [ ] **Step 5: Commit** `feat(006): đồng bộ ngoại tuyến kèm lần nhận thuốc (Q-490)`

### Task 5: Web, màn Phát thuốc

**Files (kho Elder_Care_Frontend):**
- Modify: `src/api/` qua `npm run gen:api`
- Modify: `src/features/medication/doseRound.js` (thêm `receiveDose(doseKey, key)`, `returnDose(doseKey, reason, key)`; `recordDoses` giữ nguyên)
- Modify: `src/features/medication/DoseSheet.jsx`, `doseRoundView.js` (cờ `received`, `receivedByMe`, `receiverLabel`)
- Test: `src/features/medication/doseRoundView.test.js`, `bf07.test.jsx`

**Interfaces:**
- Consumes: hai endpoint và ba trường của Task 3.

- [ ] **Step 1: Viết test hỏng:**
  - `doseRoundView.test.js`: liều `receivedBy == me` → `receivedByMe: true`, `receiverLabel: 'Đã nhận: Bạn · 07:52'`; liều người khác nhận → `receiverLabel: 'Đã nhận: Trần Thu Hà · 07:52'`, `locked: true`.
  - `bf07.test.jsx`: chưa nhận thì nhóm kết quả chỉ có Không thực hiện, Hoãn, nút "Nhận thuốc" có mặt; bấm "Nhận thuốc" gọi `POST /medication-doses/{key}/receive` rồi Đã dùng, Từ chối bật; "Nhận tất cả thuốc giờ này" gọi `/receive` cho mọi liều Đến giờ của người đó; "Trả lại" mở ô "Lý do trả lại", trống thì không gửi.
- [ ] **Step 2:** `npx vitest run src/features/medication/doseRoundView.test.js src/features/medication/bf07.test.jsx`; kỳ vọng FAIL.
- [ ] **Step 3:** Cài theo chữ ở Global Constraints và DESIGN.md (`dose-sheet`). Lỗi 409 `DOSE_RECEIVED_BY_OTHER` hiện "Liều đã có <tên> nhận lúc HH:mm" và tải lại liều.
- [ ] **Step 4:** `npx vitest run src/features/medication`, `npm run lint`, `npm run build`; kỳ vọng xanh.
- [ ] **Step 5: Commit** (kho web) `feat(006): nút Nhận thuốc, Trả lại trên màn Phát thuốc (Q-490)`

### Task 6: App, màn Phát thuốc và khung liều

**Files (kho Elder_Care_Mobile):**
- Modify: `lib/staff/medication/medication_round_gateway.dart` (`Future<void> receive(String doseKey, String key)`, `Future<void> returnDose(String doseKey, String reason, String key)`)
- Modify: `lib/staff/medication/medication_round_repository.dart` (`Future<RecordSaved> receive({required int accountId, required Map<String, dynamic> item, required String key})`; nhận khi mất mạng lưu `receivedAt` trên máy theo `doseKey`; `record(...)` đưa `'receivedAt'` vào nội dung xếp hàng; `requiresOnline` mất mạng → `RequiresOnline`)
- Modify: `lib/staff/medication/dose_sheet.dart` (nút, khóa kết quả; sửa chú thích dòng 13 bỏ "Nút Nhận liều giữ liều 15 phút")
- Modify: `lib/staff/medication/medication_round_screen.dart` (dòng "Đã nhận: … · HH:mm" dưới liều)
- Test: `test/staff/medication/medication_round_offline_test.dart`, tạo `test/staff/medication/dose_sheet_receipt_test.dart`

**Interfaces:**
- Consumes: hai endpoint và ba trường của Task 3, `receivedAt` trong nội dung `M07.DOSE_RESULT` của Task 4.

- [ ] **Step 1: Viết test hỏng:**
  - `dose_sheet_receipt_test.dart`: "chưa nhận thì Đã dùng, Từ chối bị khóa"; "bấm Nhận thuốc gọi gateway.receive rồi mở khóa"; "Nhận tất cả thuốc giờ này gọi receive cho từng liều Đến giờ"; "liều người khác nhận hiện Đã nhận: Trần Thu Hà · 07:52 và không cho ghi"; "Trả lại cần lý do".
  - `medication_round_offline_test.dart`: "nhận khi mất mạng rồi ghi Đã dùng thì nội dung xếp hàng có receivedAt"; "thuốc kiểm soát đặc biệt nhận khi mất mạng báo phải trực tuyến".
- [ ] **Step 2:** `flutter test test/staff/medication`; kỳ vọng FAIL.
- [ ] **Step 3:** Cài theo Interfaces, chữ ở Global Constraints, DESIGN.md mục 15.
- [ ] **Step 4:** `flutter analyze`, `flutter test`; kỳ vọng sạch, xanh.
- [ ] **Step 5: Commit** (kho app) `feat(006): nhận thuốc trước khi cho uống trên app (Q-490)`

### Task 7: Kiểm trọn luồng và ghi tiến độ

- [ ] **Step 1:** Chạy backend demo, đăng nhập `demo.dieuduong` trên web: một liều Đến giờ → Nhận thuốc → Đã dùng; với tài khoản điều dưỡng khác thử nhận cùng liều → thấy "Liều đã có … nhận". Chụp màn hình làm bằng chứng.
- [ ] **Step 2:** Máy ảo Android: nhận và ghi một liều; tắt mạng, nhận và ghi liều khác, bật mạng, xem kết quả đồng bộ thành công.
- [ ] **Step 3:** Thêm một dòng cuối `docs/progress.md` (kết quả test, việc còn lại); commit `docs(006): tiến độ Q-490`.

## Quyết định của người lập kế hoạch (chủ dự án xem khi đọc)

- Ngoại tuyến không có bản ghi "nhận" riêng trong hàng đợi; `receivedAt` đi kèm kết quả. Nhận khi mất mạng mà chưa ghi kết quả thì máy chủ chưa biết, điều dưỡng khác vẫn nhận được trực tuyến; khi đồng bộ, bản của người tới trước thắng. Cách này đỡ thêm một loại bản ghi đồng bộ mới.
- Lần trả lại xem ở Nhật ký hệ thống (bản ghi nhật ký theo liều), không thêm vào `GET /medication-doses/history`.
- Dòng liều trên Checklist ca không đổi: bấm dòng mở khung liều, nơi đã có Nhận thuốc.
- Đổi tên cột `claimed_by_id` thành `received_by_id` thay vì dùng tên cũ, để mã đọc đúng nghĩa.
