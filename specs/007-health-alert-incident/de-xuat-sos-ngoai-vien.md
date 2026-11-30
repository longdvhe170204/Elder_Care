# Đề xuất: SOS khi cụ không ở viện, báo cụ nhầm, bản đồ trong app

*Ngày 2026-12-01. Người đề xuất: Đức Anh (BF-06). Trạng thái: đã cài ở nhánh của Đức Anh, chờ chủ dự án duyệt phần trái Q-373.*

## 1. Vấn đề

- Cụ **tạm vắng** (ở nhà) hoặc **điều trị tại bệnh viện** bấm SOS: hệ thống từ chối (409 `NOT_AT_FACILITY`) và chỉ hiện số viện, 115. Nhân viên viện không tới được nên không cần cảnh báo, nhưng **người nhà không biết gì** và cụ không có nút gọi người nhà.
- Nhân viên mở GPS của cụ thì nhảy sang Google Maps ngoài app.
- SOS mà cụ vẫn bình thường (bấm nhầm) chỉ đóng được như xử lý thật, không có cách đóng "báo nhầm".

## 2. Đề xuất

### 2.1 Cụ tạm vắng hoặc nằm bệnh viện bấm SOS (`NOT_AT_FACILITY`)

| Việc | Cách làm |
| ---- | -------- |
| Cảnh báo | **Không tạo** (nhân viên viện không tới được). Lệnh vẫn trả 409 |
| Máy của cụ | App xin quyền vị trí khi mở màn SOS đỏ; gửi kèm vị trí **một lần lúc bấm** (chờ GPS tối đa 3 giây, không có thì gửi không kèm). Màn "Chưa gửi được" hiện nút **"Gọi người nhà"** to nhất, rồi 115, rồi "Gọi viện" |
| Số để gọi | Của **người đại diện** (người thứ nhất có số điện thoại; chưa có thì người liên hệ chính). App lưu sẵn trong máy qua `GET /sos/contacts` lúc mở màn Hôm nay |
| Người liên hệ chính | Thông báo khẩn (không nêu bệnh) kèm nút "Xem vị trí lúc bấm SOS": bản đồ trong app, vòng sai số, đường đi |
| Bác sĩ trực (không có thì mọi bác sĩ), Trưởng tầng | Thông báo mức **Nhẹ** để biết, không có hạn tiếp nhận |
| Đã kết thúc lưu trú, đã mất, hủy nhập viện | Không báo ai, chỉ hiện số để gọi |
| Chống lặp | Một bản ghi và một lần báo mỗi phút cho mỗi cụ |
| Vị trí sai (ngoài miền, ở tương lai hơn 5 phút) | Bỏ vị trí, vẫn báo người nhà |

Cụ **đang lưu trú** bấm SOS: giữ nguyên như cũ (chỉ báo nhân viên, không báo người nhà, không thêm nút gọi). Thêm một việc nhỏ: sau **3 phút** mà chưa ai tiếp nhận, màn "Đã gửi" hiện thêm "Chưa có ai tới? Gọi viện".

### 2.2 Đóng SOS là "báo nhầm" (đã duyệt trước, ghi lại cho đủ)

Nút "Báo nhầm, cụ bình thường": đóng ngay, kết quả lưu "Báo nhầm: ..." (tối đa 200 ký tự), chỉ cho SOS chưa gắn sự cố Khẩn cấp, mọi vai trò được đóng, bác sĩ trực nhận thông báo mức Nhẹ để biết, không cần duyệt.

### 2.3 Bản đồ trong app

Nhân viên xem GPS của cảnh báo và người nhà xem thông báo SOS ngoài viện đều mở **bản đồ trong app** (nền OpenStreetMap), có điểm đánh dấu, vòng sai số, "Chỉ đường từ chỗ tôi" vẽ đường đi và thời gian ước tính; nút "Mở Google Maps" giữ làm phương án phụ cho ai cần dẫn đường giọng nói. Plan 007 mục "Thư viện bản đồ" đã chọn OpenStreetMap từ 2026-10-22.

## 3. Phần trái quy định đã chốt (cần chủ dự án duyệt)

| Quy định | Nơi ghi | Đề xuất |
| -------- | ------- | ------- |
| Q-373: "người thân không thấy vị trí" | `docs/business/nghiep-vu.md` Q-373, BR-M05-28 | Chỉ khi cụ **không ở viện**, người liên hệ chính được xem vị trí **một lần** lúc cụ bấm |
| "Người thân không được báo khi cụ bấm nút" | `nghiep-vu.md` mục nút SOS (Q-369) | Ngoại lệ: cụ không ở viện thì người liên hệ chính được báo |
| FR-047h, kịch bản 12 "R không thấy vị trí" | spec 007 | Sửa theo hai dòng trên |
| Vị trí không nằm trong thông báo gửi người thân | spec 009 (Q-373, Q-374) | Thông báo không mang tọa độ; người nhận mở bản ghi nguồn `M05.SOS_OUTSIDE` để xem |
| Không đưa vị trí cho người thân | spec 012 (FR-085 nhận vị trí kèm lệnh) | Thêm màn xem vị trí lúc bấm cho người liên hệ chính |

Giữ nguyên các lớp bảo vệ: chỉ **người liên hệ chính hiện tại** xem được (người khác 403), chỉ một lần lúc bấm (không theo dõi liên tục), không xin quyền vị trí nền. Test kiến trúc `LocationNotExposedToFamilyArchTest` vẫn đạt vì gói `incident.api` không có tọa độ.

**Chưa sửa** các dòng trên trong `nghiep-vu.md`, spec 009, spec 012 vì thuộc người khác và do chủ dự án chốt. Sửa sau khi được duyệt.

## 4. Thay đổi hợp đồng `api-007.yaml`

- `POST /sos`: thân `LocationReport` **không bắt buộc**; lỗi 409 kèm `contacts.familyName`, `contacts.familyPhone`.
- `GET /sos/contacts` (token thiết bị): `facilityPhone`, `emergencyNumber`, `familyName`, `familyPhone`.
- `GET /family-portal/sos-outside/{id}` (người liên hệ chính): `residentStatus`, `latitude`, `longitude`, `accuracyMeters`, `measuredAt`, `pressedAt`; người khác 403.
- Đóng cảnh báo: trường `falseAlarm`.

## 5. Giới hạn đã biết

- Người liên hệ chính **chưa có tài khoản** thì không nhận thông báo và bản đồ; cụ vẫn gọi được người đại diện từ máy của mình. Cần viện tạo tài khoản cho người liên hệ chính của mọi cụ, hoặc làm kênh SMS (chưa làm, cần quyết nhà cung cấp và chi phí).
- Nền bản đồ và đường đi dùng dịch vụ **công cộng dùng thử** (OpenStreetMap, OSRM). Bản chạy thật cần máy chủ bản đồ riêng hoặc gói trả phí.
- Chưa thử bằng điện thoại thật (GPS thật, màn quay số): xem bảng kiểm `docs/kiem-thu-may-that-sos.md` ở kho app.

## 6. Mã đã làm (nhánh của Đức Anh)

Backend: `SosService.press` (nhánh `NOT_AT_FACILITY`), `SosOutsideService`, `SosOutsideNotices`, `SosOutsideQueries`, `SosOutsideController`, `SosController` (`/sos/contacts`, thân `/sos`). Test: `BR_47_SosOutsideFacilityIT`, `BR_47_SosContactsIT`, `ApiContractIT`.
App: `lib/resident/sos/sos_button.dart`, `lib/common/maps/place_map_screen.dart`, `lib/family/notifications/sos_outside_screen.dart`, màn cảnh báo nhân viên.
