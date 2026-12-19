# Rà soát ủy quyền quản lý viện · Elder Care

**Bản để duyệt nghiệp vụ** · Chưa áp dụng các đề xuất mới. Căn cứ là [mục 19.2, 19.3 và Phụ lục 27](../../docs/business/nghiep-vu.md#L2263), hợp đồng quyền 002, các migration ma trận, menu web và mã xử lý liên quan. Đây là rà soát mã nguồn, chưa kiểm thử từng lệnh với dữ liệu thật.

Mục 19.2 hiện chỉ cho phép vượt ma trận khi gán duyệt kế hoạch chăm sóc cho Điều dưỡng đủ chuyên môn. Cần thống nhất sửa quy tắc này cho cả ba quyền đã triển khai lẫn những quyền bổ sung được chọn. Không ủy quyền tiếp, không làm mất quyền mặc định.

## 1. Các phương án để chọn

Đánh dấu [x] ở cột Chọn hoặc gửi mã cho người triển khai. Mã 06 và 07 là phương án thay thế 03. Dòng 26 cần xác minh trước khi thêm quyền. Cột người nhận là đề xuất, không phải quyền đã được cấp.

| Chọn | Mã | Thao tác | Người nhận | Tình trạng | Giới hạn và thay đổi cần thiết |
|---|---|---|---|---|---|
| [ ] | U01 | Thêm loại công việc, giá trị kết quả và lý do không thực hiện | Cả hai | Đã có | Một công tắc CARE_CREATE dùng chung cho ba loại mục. |
| [ ] | U02 | Sửa, ngừng và bật lại mục chăm sóc | Cả hai | Đã có | Một công tắc CARE_UPDATE. Nên tách ngừng sử dụng nếu muốn giới hạn tác động. |
| [ ] | U03 | Quản lý loại hoạt động và nhóm sở thích | Cả hai | Đã có | ACTIVITY_MANAGE. Hai danh mục dùng chung lệnh CREATE ở dịch vụ hiện tại. |
| [ ] | U04 | Thêm mốc sinh hoạt cố định | Cả hai | Mở rộng | Danh mục chung toàn viện. Chỉ giao cho người phụ trách chuẩn hóa lịch. |
| [ ] | U05 | Sửa, ngừng và bật lại mốc sinh hoạt | Cả hai | Mở rộng | Ảnh hưởng lịch chăm sóc theo mức chăm sóc. Cần ghi rõ tác động khi lưu. |
| [ ] | U06 | Quản lý nhóm sở thích riêng | Cả hai | Tách | Tách khỏi quyền 03 để nhân viên tổ chức sinh hoạt không cần sửa loại hoạt động. |
| [ ] | U07 | Quản lý loại hoạt động riêng | Cả hai | Tách | Thay 03 bằng 06 và 07 nếu duyệt tách. Sửa cả hợp đồng quyền và API ghi. |
| [ ] | U08 | Thêm, sửa tên bữa ăn | Điều dưỡng | Tách | Chỉ phần danh mục bữa ăn. Tách khỏi danh mục đồ ăn cấm và quyền duyệt thực đơn. |
| [ ] | U09 | Xem tổng hợp tiến độ chăm sóc nhiều tầng | Trưởng tầng | Phạm vi | Chỉ các tầng được giao thay. Giữ kiểm tra quyền dữ liệu nguồn. |
| [ ] | U10 | Xem tổng hợp kiểm tra chất lượng nhiều tầng | Trưởng tầng | Phạm vi | Không cấp quyền ghi kết quả kiểm tra của tầng khác. |
| [ ] | U11 | Xem tổng hợp nhân lực và tình hình ca trực | Trưởng tầng | Phạm vi | Chỉ số lượng, vị trí thiếu người ở các tầng được giao. Ẩn hồ sơ cá nhân và lý do nghỉ. |
| [ ] | U12 | Xem tổng hợp sức khỏe và thuốc theo tầng | Điều dưỡng | Phạm vi | Chỉ khi phụ trách tổng hợp. Không mở hồ sơ ngoài phân công hoặc xuất danh sách định danh. |
| [ ] | U13 | Xem tình trạng giường trống, chờ sẵn sàng liên tầng | Trưởng tầng | Phạm vi | Chỉ số giường và trạng thái. Không kèm hợp đồng, không duyệt chuyển giường. |
| [ ] | U14 | Xem lịch ca của cả tầng | Điều dưỡng | Phạm vi | Chỉ trong thời gian điều phối. Không hiển thị lý do nghỉ hay dữ liệu nhân sự khác. |
| [ ] | U15 | Xem đăng ký thăm, người thân ở lại | Điều dưỡng | Phạm vi | Chỉ lượt liên quan đến người được chăm sóc, chỉ thông tin cần cho ca. Không xác nhận thay. |
| [ ] | U16 | Lập và chỉnh lịch ca cho tầng được giao thay | Trưởng tầng | Điều kiện | Ưu tiên giao phụ trách tầng có thời hạn. Không cấp lại quyền chỉnh lịch của chính tầng khi đã có. |
| [ ] | U17 | Công bố lịch ca của tầng | Trưởng tầng | Điều kiện | Tách khỏi lập lịch. Kiểm tra ca của chính người duyệt, giữ quy tắc nhân lực và chứng chỉ. |
| [ ] | U18 | Duyệt đổi ca cho ca toàn viện | Trưởng tầng | Điều kiện | Chỉ khi thay Quản lý viện. Không tự duyệt hoặc duyệt khi là bên đổi ca. |
| [ ] | U19 | Duyệt nghỉ đột xuất cho ca toàn viện | Trưởng tầng | Điều kiện | Không tự duyệt, không duyệt đơn mình lập thay. Cần đổi tuyến phê duyệt và thông báo. |
| [ ] | U20 | Lập thay yêu cầu nghỉ cho nhân viên ca toàn viện | Trưởng tầng | Điều kiện | Độc lập với quyền duyệt. Giới hạn thời gian và nhóm nhân viên. |
| [ ] | U21 | Chỉ định, kết thúc Điều dưỡng phụ trách tạm | Trưởng tầng | Điều kiện | Chỉ với ca và tầng phụ trách. Kiểm tra chứng chỉ, thời gian và điều kiện của người nhận. Hiện controller chỉ nhận Quản lý viện. |
| [ ] | U22 | Tiếp nhận cảnh báo leo thang cấp 2 và giao người xử lý | Trưởng tầng | Điều kiện | Chỉ trong ca thay quản lý, có thông báo cho Quản lý viện. Không bao gồm đóng sự cố. |
| [ ] | U23 | Điều phối phản hồi vượt phạm vi người xử lý hiện tại | Trưởng tầng | Điều kiện | Chỉ các tầng giao thay. Trưởng tầng đã có thể chuyển xử lý trong điều kiện hiện hành. Khiếu nại liên quan chính người đó phải chuyển cấp. |
| [ ] | U24 | Điều phối đổi hoặc hủy lịch xe người khác đã đặt | Trưởng tầng | Điều kiện | Chỉ chuyến của tầng được giao thay. Trưởng tầng đã đặt được xe. Không kèm quyền quản lý tài sản. |
| [ ] | U25 | Đặt xe phục vụ người được phân công | Điều dưỡng | Điều kiện | Chỉ lập lịch và sửa lịch mình đặt khi được phép. Giữ kiểm tra xe, thời gian, đối tượng. |
| [ ] | U26 | Xem hạn chứng chỉ để kiểm tra phân ca | Trưởng tầng | Kiểm tra | Tài liệu đã ghi quyền xem, menu nhân sự đang ẩn. Chỉ mở phần còn thiếu sau khi kiểm tra API. Không cấp toàn bộ hồ sơ. |

**Phạm vi** cần giới hạn dữ liệu theo tầng, ca và thời gian. **Điều kiện** cần sửa quy tắc nghiệp vụ, xác thực người thực hiện và có thể cần thay tuyến duyệt. Không dùng quyền toàn viện để thay cho quyền theo tầng.

## 2. Đối chiếu toàn bộ 82 dòng Phụ lục 27

QL là Quản lý viện, TT là Trưởng tầng, ĐD là Điều dưỡng. C là cấu hình, T là thực hiện, D là duyệt, X là xem, P là xem trong phạm vi, — là không có. Số mũ dẫn đến chú thích trong tài liệu gốc. Các cột là ký hiệu gốc, không phải kết luận rằng mọi API đều cho phép. Mục 19.3 và điều kiện từng lệnh có thể giới hạn hoặc bổ sung quyền.

| STT | Chức năng | QL | TT | ĐD | Mã đề xuất | Nhận xét |
|---|---|---|---|---|---|---|
 | 1 | Hồ sơ người cao tuổi | X | P | P | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 2 | Bản đồng ý chia sẻ dữ liệu | X | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 3 | Dị ứng, bệnh nền | X | P | T | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 4 | Danh mục dị nguyên, mức độ dị ứng, nguồn thông tin, nhu cầu chăm sóc | C | — | X | — | Giữ cấu hình danh mục sức khỏe cho vai trò hiện có. Tác động dữ liệu chuyên môn toàn viện. |
 | 5 | Đánh giá, mức chăm sóc | X | P | T | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 6 | Tiếp nhận, hợp đồng, đặt cọc | X, D⁶ | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 7 | Danh sách chờ, dấu ưu tiên | X | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 8 | Yêu cầu điều chỉnh hợp đồng | D | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 9 | Tạm vắng, trở về | T⁸ | T | X | — | Giữ lệnh giải phóng giường của lượt vắng ở Quản lý viện. |
 | 10 | Kết thúc lưu trú, qua đời | D | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 11 | Chuyển viện | X | — | T | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 12 | Cấu hình phòng, giường | C³⁵ | X | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 13 | Đặt, gỡ cách ly phòng | T | X | X | — | Không giao quyền đặt hoặc gỡ cách ly bằng công tắc chung. |
 | 14 | Dịch vụ, đơn giá | C | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 15 | Phân bổ, chuyển giường | X, D | T | — | U13 | Không giao duyệt ngoại lệ chuyển giường cho người lập. |
 | 16 | Xử lý hư hỏng, đưa giường vào bảo trì | T | T | — | — | Trưởng tầng đã xử lý trong phạm vi. Không mở quyền quản lý tài sản toàn viện. |
 | 17 | Xác nhận giường sẵn sàng | X | T | T⁴⁰ | U13 | Hai vai trò có nghiệp vụ xác nhận theo điều kiện riêng. |
 | 18 | Kế hoạch chăm sóc | X | X | P | — | Duyệt kế hoạch cho Điều dưỡng đủ chuyên môn là ngoại lệ riêng ở mục 19.2. Quản lý viện chỉ xem. |
 | 19 | Lập công việc tháng, công việc phát sinh | X | T⁵³ | P⁴¹ | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 20 | Mốc sinh hoạt cố định | T | X | X | U04, U05 | Xem điều kiện ở bảng trên. |
 | 21 | Lịch chăm sóc hằng ngày | — | — | — | — | Quản lý viện không có quyền ở dòng này. |
 | 22 | Checklist, ghi nhận công việc | X | T | T | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 23 | Điểm danh bán trú đến/về | X | X | T²⁷ | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 24 | Xử lý việc quá hạn | X | T⁹ | — | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 25 | Hoạt động, ngoài viện | X | T | T²⁷ | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 26 | Đồng ý về muộn | X | X | — | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 27 | Kiểm tra chất lượng³⁶ | X | T | — | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 28 | Danh mục công việc chăm sóc | C | X | X | U01, U02 | Xem điều kiện ở bảng trên. |
 | 29 | Danh mục loại hoạt động, nhóm sở thích | C | X | X | U03, U06, U07 | Xem điều kiện ở bảng trên. |
 | 30 | Chỉ số sức khỏe | X | P | T | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 31 | Ngưỡng cảnh báo | X | P | X | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 32 | Xử lý cảnh báo | X | T | T | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 33 | Nút SOS | — | — | — | — | Quản lý viện không có quyền ở dòng này. |
 | 34 | Nút hỗ trợ khẩn cấp | T⁴⁹ | T⁴⁹ | T⁴⁹ | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 35 | Sự cố, khẩn cấp | X, T²³ ⁴³ | T¹⁰ ⁴³ | T¹⁰ | U22 | Giữ nguyên điều kiện ghi sự cố và kích hoạt khẩn cấp. |
 | 36 | Khoanh vùng lây nhiễm | T | X | X | — | Giữ quy trình khoanh vùng và gỡ khoanh vùng theo BR-M05-12. |
 | 37 | Danh sách tiếp xúc | X | P | T²⁴ | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 38 | Khám và điều trị | X | P | T | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 39 | Đơn thuốc | X | — | T⁴ | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 40 | Danh mục thuốc | C | — | X | — | Giữ cấu hình thuốc cho vai trò chuyên môn hiện có. |
 | 41 | Phát thuốc, thuốc khi cần | X | X | T | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 42 | Chỉ định Điều dưỡng phụ trách tạm | T | — | — | U21 | Xem điều kiện ở bảng trên. |
 | 43 | Đối chiếu thuốc, thuốc gia đình gửi | X | — | T | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 44 | Tiếp nhận thuốc cung ứng | X | — | T⁴⁴ | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 45 | Chế độ ăn | X | — | X | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 46 | Danh mục bữa ăn, loại đồ ăn cấm | C | — | X | U08 | Không giao chỉnh loại đồ ăn cấm bằng quyền quản lý bữa ăn. |
 | 47 | Món ăn, thực đơn | X | X | X | — | Bác sĩ duyệt thực đơn theo Q-521. |
 | 48 | Suất ăn đã chốt, phiếu bữa ăn | X | X | — | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 49 | Chuẩn bị, giao phiếu, lưu mẫu | X | X | — | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 50 | Nhận phiếu, báo sai lệch | X | T¹⁵ | T¹⁵ | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 51 | Đối chiếu đồ ăn gia đình | X | — | T | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 52 | Hồ sơ nhân viên, chứng chỉ | T | X | — | U26 | Giữ nhập Excel, tạo và sửa hồ sơ, chứng chỉ ở Quản lý viện. |
 | 53 | Lịch ca, phân công⁵⁵ | T, D | T, D | P | U14, U16, U17 | Giữ cấu hình mẫu ca và quản lý lịch toàn viện ở Quản lý viện. |
 | 54 | Giao Trưởng tầng | T | X | — | — | Chỉ Quản lý viện giao, rút ngắn hoặc kết thúc giao Trưởng tầng. |
 | 55 | Bàn giao ca | X | T, D | T | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 56 | Yêu cầu đổi ca | X | D | T | U18, U19, U20 | Mục 19.3 bổ sung duyệt và lập thay với ca toàn viện. Trưởng tầng đã duyệt trong tầng mình. |
 | 57 | Người thân và quyền | D¹⁸ | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 58 | Danh sách liên hệ người thân | X | X | X | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 59 | Đăng ký thăm | X | X | — | U15 | Xem điều kiện ở bảng trên. |
 | 60 | Quy trình đón, ngoại lệ đón | D¹⁹ | T¹⁹ | T²⁷ | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 61 | Mong muốn về khách thăm, người đón | X | T | T | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 62 | Người thân ở lại | X²⁰ | T²⁰ | — | U15 | Trưởng tầng đã xử lý tại tầng được giao. Quản lý viện xác nhận thay khi tầng thiếu Trưởng tầng. |
 | 63 | Phản hồi, khiếu nại | D | T | T | U23 | Xem điều kiện ở bảng trên. |
 | 64 | Kênh người cao tuổi | — | — | — | — | Quản lý viện không có quyền ở dòng này. |
 | 65 | Chi phí, khoản điều chỉnh | D | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 66 | Chốt kỳ, xuất kế toán | D¹⁷ | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 67 | Đề nghị mua hộ | D | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 68 | Đồ gửi | X | X | T | — | Giữ duyệt ngoại lệ người nhận và xử lý đồ không người nhận theo mục 19.3. |
 | 69 | Dashboard, báo cáo | X | P | P | U09, U10, U11, U12, U13 | Không mặc định cấp xuất tệp, chi phí, báo cáo định danh hoặc quyền vào hồ sơ nguồn. |
 | 70 | Tài khoản, phân quyền, tham số | C | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 71 | Tài khoản người cao tuổi | T | — | T⁴⁸ | — | Điều dưỡng đã có thao tác QR trong phạm vi. Giữ quyền quản lý tài khoản riêng. |
 | 72 | Nhật ký thay đổi | X | P | P | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 73 | Đính chính bản ghi không gắn tầng | D | T¹³ | T¹³ | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 74 | Khai báo tạm trú, lưu trú | X | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 75 | Nguyện vọng cuối đời | X | P | T | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 76 | Dấu nguy kịch, xác nhận lại nguyện vọng | X | X | T³¹ | — | Giữ quyền theo vai trò, nhiệm vụ và phạm vi. Không mở thêm quyền ghi từ quyền xem của quản lý. |
 | 77 | Số dư | D³² | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 78 | Sao kê, tổng hợp số dư | X | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 79 | Phiếu báo phí | X | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 80 | Bảng quyết toán | X | — | — | — | Giữ ở cấp quản lý đối với thao tác quản lý và dữ liệu ngoài phạm vi. Không thay đổi nghiệp vụ sẵn có. |
 | 81 | Tài sản, lịch xe | C, D³⁷ | T³³ ³⁷ | T³⁷ | U24, U25 | Giữ duyệt thanh lý, chuyển tài sản giữa bộ phận và cấu hình bộ phận ở cấp viện. |
 | 82 | Yêu cầu mua sắm | D | T³⁷ | T³⁷ ⁴⁴ | — | Giữ duyệt mua sắm, xử lý lệch và danh sách mua gấp ở cấp viện. Phụ trách bộ phận là nhiệm vụ riêng. |

## 3. Điểm cần đối chiếu khi triển khai

- Danh sách hiện tại nằm trong [Delegation.java](../../backend/src/main/java/com/eldercare/backend/administration/account/internal/permission/domain/Delegation.java). Cả ba quyền đều có phạm vi toàn viện. Không đưa các quyền theo tầng vào cơ chế đó khi chưa bổ sung giới hạn dữ liệu.
- [DailyRoutineService](../../backend/src/main/java/com/eldercare/backend/care/internal/dailyschedule/service/DailyRoutineService.java) kiểm tra CREATE và UPDATE riêng. [ActivityCatalogService](../../backend/src/main/java/com/eldercare/backend/care/internal/activity/service/ActivityCatalogService.java) dùng CREATE cho cả thao tác lưu loại hoạt động và nhóm sở thích.
- [SwapService](../../backend/src/main/java/com/eldercare/backend/staffing/internal/swap/service/SwapService.java) và [LeaveService](../../backend/src/main/java/com/eldercare/backend/staffing/internal/swap/service/LeaveService.java) có kiểm tra vai trò. Phải kiểm tra cả người nhận yêu cầu, quyền xem lý do và người được duyệt.
- [Menu web](../../../Elder_Care_Frontend/src/common/layout/navigation.js) có các mục ẩn theo vai trò. Hiện/ẩn menu không thay thế kiểm tra quyền trong API.
- Với mọi mã được chọn, cần kiểm thử cấp, thu hồi, hết hạn, đổi tầng, đổi vai trò, người ngoài phạm vi, tự duyệt, đồng thời lưu và nhật ký.
