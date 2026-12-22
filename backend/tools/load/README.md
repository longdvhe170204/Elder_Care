# Script đo hiệu năng (Report 5.4, nhóm Performance)

Script Node.js (Node 24, không cần cài thêm gói) gọi API của một stack demo riêng. Đây là bản lưu của các script đã tạo số liệu trong Report 5.4; `load-result.json` là kết quả lần chạy ngày 08/12/2026.

| File | Ca | Việc làm |
|---|---|---|
| `load.mjs` | TC-PERF-001 đến 006 | 60 phiên ảo (20 Hành chính, 15 Bác sĩ, 25 Điều dưỡng) lặp công việc 300 giây, nghỉ 1 đến 3 giây; đo p50, p95, p99, max |
| `p5care.mjs` | TC-PERF-005 | Ghi kết quả chăm sóc dưới tải 60 người dùng, sau khi hàng đợi của scheduler đã lắng; cần `q.sh` (truy vấn MySQL trong container), file này chưa được lưu ở đây |
| `perf08.mjs` | TC-PERF-008 | Đo thời gian phản hồi của Firebase và eSMS |
| `api.mjs` | | Đăng nhập, gọi API |
| `load-result.json` | | Kết quả gốc: 17.695 yêu cầu, 0 lỗi |

## Chạy lại

Chỉ chạy trên stack demo riêng, không chạy lên môi trường dùng chung.

```powershell
$env:DEMO_PASSWORD = "<mật khẩu tài khoản demo, Report 5.0>"
$env:NFR_BASE_URL = "http://localhost:8091/api/v1"   # mặc định
node load.mjs 300
```

Tham số là số giây chạy (mặc định 300). Kết quả ghi vào `load-result.json`, nên lần chạy lại sẽ ghi đè bản gốc: đổi tên bản gốc trước khi chạy.

`perf08.mjs` lấy khóa từ biến môi trường (`FIREBASE_CREDENTIALS`, `FCM_TOKEN` và các biến của eSMS); xem phần đầu file.

## Giới hạn
- Tối đa 60 người dùng đồng thời; chưa stress test vượt mức này.
- Chỉ đo thời gian phản hồi của máy chủ, không đo thời gian hiển thị trên trình duyệt.
- Demo chưa có đủ 60 tài khoản, nên mỗi tài khoản giữ nhiều phiên trên các thiết bị khác nhau.
