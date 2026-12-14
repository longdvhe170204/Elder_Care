# Hướng dẫn chạy 19 kịch bản UAT (Report 5.5)

Người nghiệm thu tự thực hiện từng kịch bản, rồi ghi **Result** (Passed hoặc Failed) và **Feedback / Comments** kèm tên, ngày. Nội dung từng kịch bản ở tab UAT của Report 5.5; file này chỉ ghi phần chuẩn bị.

## Chuẩn bị trước buổi

1. Dùng dữ liệu demo mới nạp. Bản dữ liệu đang chạy có bản ghi đề ngày tháng 1/2027 và ca đã đóng trước hạn (do đồng hồ giả lập từng được tua), nên không dùng để nghiệm thu. Lệnh dưới **xóa toàn bộ dữ liệu demo hiện có**:

```powershell
cd "D:\FU learning\Fall26\Elder_Care"; docker compose pull; docker compose down -v; docker compose up -d
```

2. Mở `http://localhost:8081`. Mật khẩu các tài khoản demo ở file dữ liệu mẫu `backend/src/main/resources/db/demo/V002_90__sample_accounts.sql`.
3. Dữ liệu mẫu chỉ đánh dấu Bác sĩ trực ở ca của tầng, trong khi hệ thống chỉ nhận Bác sĩ trực ở ca toàn viện. Trước SC-03 và SC-13, Quản lý viện lập một ca phạm vi toàn viện đang diễn ra, có `demo.bacsi` đánh dấu Bác sĩ trực.
4. Đăng nhập app người cao tuổi bằng mã QR do điều dưỡng tạo trong hồ sơ.

## Tài khoản theo vai

| Vai | Tài khoản |
|---|---|
| Quản lý viện | `demo.quanly` |
| Trưởng tầng | `demo.truongtang` |
| Bác sĩ | `demo.bacsi` |
| Điều dưỡng | `demo.dieuduong` |
| Nhân viên chăm sóc | `demo.chamsoc` |
| Nhân viên bếp | `demo.bep` |
| Hành chính | `demo.hanhchinh` |
| Kế toán | `demo.ketoan` |
| Người thân | `demo.nguoithan` |

## Thứ tự nên chạy

Kịch bản đổi trạng thái người cao tuổi nên chạy sau cùng và dùng hồ sơ lập riêng, để không làm hỏng dữ liệu của kịch bản khác.

| Lượt | Kịch bản | Ưu tiên | Lưu ý |
|---|---|---|---|
| 1 | SC-01 | Critical | Hồ sơ tạo ở đây dùng được cho SC-05 hoặc SC-11 |
| 1 | SC-02, SC-15, SC-16 | Critical | Cần có ca đang diễn ra ở tầng |
| 1 | SC-03, SC-13 | Critical | Làm bước chuẩn bị 3 trước |
| 2 | SC-04, SC-06 | Critical, High | SC-06 cần qua hết kỳ: dùng đồng hồ giả lập, làm sau các kịch bản khác trong ngày |
| 2 | SC-07, SC-09, SC-10, SC-12 | High | SC-07 cần cả web và app người thân |
| 2 | SC-17, SC-18 | High, Medium | |
| 2 | SC-08, SC-14 | Medium | |
| 3 | SC-19 | High | Đưa người cao tuổi ra khỏi viện tạm thời |
| 3 | SC-05, SC-11 | Critical | Kết thúc lưu trú, ghi qua đời: chạy cuối |

Sau SC-06 (hoặc bất kỳ lần tua đồng hồ nào), khởi động lại backend để đồng hồ trở về hiện tại:

```powershell
cd "D:\FU learning\Fall26\Elder_Care"; docker compose restart backend
```

## Ghi kết quả

- **Passed:** làm được công việc và chấp nhận kết quả.
- **Failed:** ghi bước nào, thấy gì; thêm một dòng ở tab Exploratory kèm mức độ và mã lỗi nếu có.
