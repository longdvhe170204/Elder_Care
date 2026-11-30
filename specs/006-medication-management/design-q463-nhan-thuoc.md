# Thiết kế: Nhận thuốc bắt buộc trước khi cho uống (đề xuất Q-490)

Ngày: 2026-11-29. Trạng thái: chờ chủ dự án duyệt.

## Vì sao

Điều dưỡng phụ trách tự soạn thuốc và cho uống (BF-07 bước 3a, 4). Hiện không có bản ghi nào cho biết ai đã lấy thuốc của liều nào, lúc nào. Chủ dự án muốn: điều dưỡng **xác nhận nhận thuốc** của liều trước, **sau đó mới cho uống và ghi kết quả**; người nhận và giờ nhận được **lưu lại**.

## Hiện trạng và chỗ lệch

- Nghiệp vụ còn bước 3a "Nhận liều" (Q-428, BR-M07-26): không bắt buộc, tự hết sau 15 phút (CFG-M07-08), không lưu lại.
- Commit `3c773dde` (2026-11-26, BF-07 Đợt 1 → 6) bỏ API `claim`/`release` và nút trên app; spec 006 ghi "Bỏ Nhận liều & Liều chung tầng". Tài liệu nghiệp vụ chưa sửa theo.
- Còn sót: cột `claimed_by_id`, `claim_expires_at` và hàm `claim()`, `clearClaim()` trong `MedicationDose`; `claimedBy`, `claimExpiresAt`, `DOSE_CLAIMED` trong api-006.
- Q-490 thay Q-428 và làm hết lệch giữa nghiệp vụ, spec và mã.

## Mục tiêu

- Mỗi liều định kỳ có **người nhận thuốc** và **thời điểm nhận**, lưu cùng bản ghi liều, xem lại được ở lịch sử liều.
- Kết quả cần đã cầm thuốc (Đã dùng, Đã dùng muộn, Từ chối) **bị chặn khi chưa nhận** hoặc khi người ghi không phải người nhận.
- Nhận được trên app và web, kể cả khi mất mạng (trừ thuốc kiểm soát đặc biệt).

## Không làm

- Không thêm người chuẩn bị riêng, không quản lý kho hay số lượng (Q-337, Q-392, Q-393 giữ nguyên).
- Không áp cho thuốc khi cần (PRN) và liều Mang theo (giữ như Q-428).
- Không thêm bảng mới.

## Cách đã cân nhắc

1. **Khôi phục Q-428 như cũ** (không bắt buộc, hết sau 15 phút): không trả lời được "ai đã lấy thuốc". Loại.
2. **Bắt buộc, lưu lại** (chủ dự án chọn): nhận là một bước có bản ghi; kết quả cần cầm thuốc phải có nhận trước, cùng người.
3. **Thêm người chuẩn bị và hai bước giao nhận**: viện không có người chuẩn bị riêng. Loại.

## Thiết kế

**Quy tắc (sửa BR-M07-26, BF-07 bước 3a)**

- Điều dưỡng được xác nhận liều đó (được phân công trong ca hoặc phụ trách tạm, BR-M07-31; có giấy phép còn hiệu lực) ghi **"Nhận thuốc"** cho liều Đến giờ, Trễ hoặc Hoãn.
- Hệ thống lưu người nhận và thời điểm nhận. Bản ghi không tự hết hạn.
- Liều đã có người nhận thì điều dưỡng khác không nhận được và không ghi kết quả được (409 `DOSE_RECEIVED_BY_OTHER`, kèm người nhận và giờ nhận).
- Ghi Đã dùng, Đã dùng muộn hoặc Từ chối thì phải đã nhận, và người ghi phải là người nhận; chưa nhận thì 409 `DOSE_NOT_RECEIVED`.
- Hoãn, Không thực hiện, Tạm giữ không cần nhận, vì có thể chưa lấy thuốc.
- **Trả lại thuốc**: người nhận bỏ nhận được khi chưa ghi kết quả, bắt buộc lý do (ví dụ đổi người phụ trách, cầm nhầm). Liều trở về chưa có người nhận. Lần nhận và lần trả lại vẫn xem được ở lịch sử liều, không bị xóa.
- Phân công đổi giữa ca khi liều đã có người nhận: người nhận cũ trả lại thì người mới mới nhận được. Hệ thống không tự chuyển.
- Ngoại tuyến: nhận và kết quả nằm trong hàng đợi theo đúng thứ tự. Khi đồng bộ, lần nhận trùng thì bản tới trước thắng, bản sau bị từ chối và vào "kết quả đồng bộ" (giống BR-M07-20). Thuốc kiểm soát đặc biệt phải nhận khi có mạng (FR-029).

**Màn hình (app nhân viên, web Phát thuốc, dòng liều trên Checklist ca)**

```
Nguyễn Thị Lan · P.203-A · dị ứng penicillin
  08:00 (07:30–08:30)  Amlodipin 5 mg · uống
  [ Nhận thuốc ]                          ← chưa nhận: chỉ có nút này, Hoãn, Không thực hiện
  ---------------------------------------------
  Đã nhận: Trần Thu Hà · 07:52   [Trả lại]
  ( Đã dùng | Từ chối | Không thực hiện | Hoãn )   [Lưu]
```

- Ở khung liều của một người có nút **"Nhận tất cả thuốc giờ này"**, nhận mọi liều Đến giờ của người đó cùng lúc. Mỗi liều vẫn lưu riêng.
- Liều người khác đã nhận thì hiện "Đã nhận: <tên> · <giờ>", không cho thao tác.

**Dữ liệu và API**

- `medication_dose`: dùng `claimed_by_id` làm người nhận; thêm cột `received_at`, thay `claim_expires_at` (migration mới của 006). Lần trả lại ghi vào nhật ký của liều (lịch sử liều đã có ở `GET /medication-doses/history`).
- api-006: thêm `POST /medication-doses/{doseKey}/receive` và `POST /medication-doses/{doseKey}/return` (có `reason`), kèm `Idempotency-Key`. `DoseView` có `receivedBy`, `receivedByName`, `receivedAt`, thay `claimedBy`, `claimExpiresAt`. Thêm lỗi `DOSE_NOT_RECEIVED`, `DOSE_RECEIVED_BY_OTHER`, bỏ `DOSE_CLAIMED`.
- Nhận không đổi trạng thái liều và không đổi các mốc Trễ, Bỏ lỡ (BR-M07-02).

## Việc phải sửa

- Tài liệu nghiệp vụ: Q-490 ở bảng Q, BR-M07-26, BF-07 bước 3a, 4 (bỏ chữ "liều chung của tầng" ở bước 4 theo đợt sửa 26/11); bỏ CFG-M07-08 nếu không còn dùng.
- Spec 006 (Session 2026-11-29, FR xác nhận liều, US2), data-model, api-006, tasks.
- Backend: lệnh nhận, trả lại; chặn ở lệnh ghi kết quả; ghi ngoại tuyến; test đơn vị, IT, `ApiContractIT`.
- App: `dose_sheet.dart`, `medication_round_screen.dart`, hàng đợi ngoại tuyến, dòng liều trên Checklist ca; sửa chú thích cũ về "Nhận liều 15 phút".
- Web: `DoseSheet.jsx`, `MedicationPage.jsx`, dòng liều trên Checklist ca; `npm run gen:api`.

## Để người làm tự chốt

- Tên trường, tên lớp, số migration.
- Cách trình bày nút trên từng màn, theo DESIGN.md.
