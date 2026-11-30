# Q-493: Danh sách việc không qua duyệt, lập công việc theo tuần, tự giao theo vai trò — kế hoạch triển khai

**Căn cứ:** Q-493 (`docs/business/nghiep-vu.md` 24.2, chốt 2026-11-30, bản gọn); spec 005 mục "Cập nhật 2026-11-30". Mở lại Q-438; sửa Q-456, Q-453, Q-325, Q-440.

**Không làm (bản gọn):** công việc "Cho uống thuốc" (Điều dưỡng vẫn ghi liều trên lịch thuốc của 007); nhắc tuần chưa công bố (CFG-M04-14 tạm không dùng); kiểm tra đủ 1 Điều dưỡng + 1 Nhân viên chăm sóc khi công bố phân công; kiểm tra Nhân viên chăm sóc vắng trước khi Điều dưỡng ghi thay.

**Đã có sẵn:** commit `658e4a27` thêm `POST /shifts/{shiftId}/care-tasks/plan-week` (lập một mục kế hoạch cho mọi ca đã công bố trong tuần chứa ca, `CareMonthPlanning.copyWeek`). Phase 3 dùng lại cho việc chép lại giữa tuần.

**Ràng buộc:** không bảng mới; migration chỉ sửa enum, thêm cột, sửa dữ liệu. Viết test trước, test phải đỏ trước khi cài.

**Lệch khi cài (2026-12-01):**
- Phase 1: quyền "Duyệt kế hoạch chăm sóc" (`CARE_PLAN` `APPROVE`) chưa gỡ khỏi ma trận 002 vì dính bảng gán quyền thêm (`chk_additional_grant_key`) và màn gán quyền của 002; mã 005 không còn dùng quyền này. Gỡ hẳn là việc của 002.
- Phase 2: loại công việc của mốc sinh hoạt lưu trong `attributes` JSON của `catalog_item` (danh mục nhóm 1), không cần cột mới. Thuốc và bữa chỉ xem qua `GET /residents/{residentId}/care-plan-linked-schedule`.
- Phase 3: màn web chưa từng có phần lập theo tháng; thêm khối "Công việc tuần" vào màn Lập công việc ca. Lớp `CareMonthPlanning` đổi tên `CareWeekPlanning`, đường dẫn `/care-tasks/week-drafts`. Bữa của người cao tuổi sinh việc "Hỗ trợ ăn" (loại hiệu lực đầu tiên của nhóm hỗ trợ ăn); người có mục kế hoạch hỗ trợ ăn trong ca thì không sinh thêm để một bữa không có hai việc.
- Phase 4: không chọn người thì `CareTaskValidator` tự giao cho người phụ trách đúng vai trò (phụ trách chính trước), không có ai thì là việc chung; web thêm lựa chọn "Tự giao theo phân công". Điều dưỡng ghi thay lưu `result_permission_basis = NURSE_ON_BEHALF` (migration `V005_108`); checklist trả cờ `onBehalf`, app hiện nhãn "Việc của NV chăm sóc".

---

## Phase 1 — Bỏ bước duyệt, Bác sĩ Ban hành (backend + web)

Backend (`care/internal/careplan`, `care/web/CarePlanController`):
- `CarePlanTransitions`: thêm lệnh `ISSUE`: Nháp → Hiệu lực khi chưa có bản Hiệu lực; Nháp → Chờ hiệu lực (hiệu lực ngày hôm sau) khi đã có, bản Chờ hiệu lực trước → Đã hủy. Bỏ `SUBMIT`, `RETRACT`, `APPROVE`, `RETURN`.
- `CarePlanStatus.PENDING_APPROVAL` không còn lối vào; migration chuyển bản Chờ duyệt còn lại về Nháp. Giữ giá trị enum cho nhật ký cũ.
- Controller: thêm `POST /care-plans/{id}/issue`; bỏ `submit`, `retract`, `approve`, `return`. Sửa `api-005.yaml` cùng PR; kho web chạy `npm run gen:api`.
- Bỏ `CarePlanApprovalReminders`; gỡ quyền "Duyệt kế hoạch chăm sóc" (migration quyền 002); `CarePlanReviews` bỏ nhóm "Đang chờ Bác sĩ duyệt".
- Test: IT vòng đời (ban hành lần đầu → Hiệu lực; ban hành bản sửa → Chờ hiệu lực ngày mai; ban hành lần hai trong ngày → bản trước Đã hủy; 00:00 → Hiệu lực, bản cũ Hết hiệu lực, công việc Chưa đến hạn của mục cũ bị hủy theo FR-006). Chạy `CarePlan*IT`, `ApiContractIT`, test quyền 002.

Web (màn kế hoạch chăm sóc): "Gửi duyệt" thành "Ban hành", hộp xác nhận ghi ngày hiệu lực; bỏ Rút lại, Duyệt, Trả lại; hàng chờ bỏ nhóm chờ duyệt.

## Phase 2 — Mẫu mặc định, thuốc và bữa chỉ xem

- `dailyschedule`: mốc sinh hoạt thêm cột `task_type_id` (không bắt buộc); màn QLV "Mốc sinh hoạt" thêm một ô chọn loại công việc.
- `CarePlanService.create` (bản Nháp đầu tiên của người cao tuổi): điền các mốc có loại công việc thành mục kế hoạch (mỗi ngày, mốc giờ theo mốc, vai trò theo loại công việc).
- `CarePlanQueries`: trả thêm danh sách chỉ xem: giờ liều từ `MedicationScheduleApi` và giờ bữa từ nutrition, mỗi dòng có `source` = MEDICATION | MEAL. Không lưu vào bảng mục kế hoạch.
- Web: màn danh sách chia ba nhóm "Lịch sinh hoạt chung", "Việc riêng", "Thuốc và bữa ăn (chỉ xem)".
- Test: IT tạo Nháp đầu có mục từ mốc; mốc không có loại công việc không thành mục.

## Phase 3 — Lập theo tuần, sinh "Hỗ trợ ăn" từ giờ bữa

- `CareMonthPlanning`: chép theo tuần, tham số `weekStart` (Thứ Hai) thay `month`; nguồn = mục danh sách Hiệu lực tại từng thời điểm + giờ bữa (công việc "Hỗ trợ ăn", căn cứ là bữa).
- `CareMonthPlanningController` (`/care-tasks/month-drafts`) đổi thành `/care-tasks/week-drafts` (GET, POST, publish, discard); sửa hợp đồng. Job nhắc CFG-M04-14 tắt.
- Web: màn "Lập công việc ca" chọn tuần thay tháng.
- Test: `BR_18_ShiftTaskPlanningIT` thêm ca tuần (đủ 7 ngày, có Hỗ trợ ăn theo bữa, không trùng, công bố, người vào giữa tuần chép từ ngày muộn nhất).

## Phase 4 — Tự giao theo vai trò, Điều dưỡng ghi thay

- Chép tuần và lập lẻ (`CareMonthPlanning`, `CareTaskService`, `SharedCareTasks`): người thực hiện = phụ trách chính của người cao tuổi trong ca có vai trò khớp vai trò mục; không ai khớp thì việc chung. Bỏ ô chọn người ở màn lập lẻ (web).
- Checklist (`CareChecklistService`): Điều dưỡng thấy việc vai trò Nhân viên chăm sóc của người cao tuổi mình phụ trách trong ca, nhãn "Việc của NV chăm sóc", ghi kết quả được; người thực hiện ghi là Điều dưỡng.
- Mobile (checklist nhân viên): hiện nhãn; nút ghi như việc của mình.
- Test: IT giao tự động theo vai trò; Điều dưỡng thấy và ghi được việc của Nhân viên chăm sóc cùng người cao tuổi, không thấy của người cao tuổi khác.

## Cuối mỗi phase

Chạy IT của module sửa, `ApiContractIT`, `*ArchTest`, `ModuleBoundaryTest`; thêm phase "Q-493" vào tasks.md và đánh dấu; ghi một dòng `docs/progress.md`. Trước PR vào `develop`: `.\mvnw.cmd clean verify -Dit.forkCount=3`.
