# Nghiệp vụ Hệ thống Quản lý Viện Dưỡng Lão

## 1. Mục tiêu và phạm vi hệ thống

### 1.1. Mục tiêu

Hệ thống hỗ trợ viện dưỡng lão quản lý tập trung toàn bộ quá trình: Tiếp nhận → Đánh giá → Lưu trú → Lập kế hoạch chăm sóc → Phân công → Chăm sóc hằng ngày → Theo dõi sức khỏe → Quản lý thuốc → Dinh dưỡng → Hoạt động → Xử lý sự cố → Ghi nhận chi phí → Tương tác với người thân → Kết thúc lưu trú.

Hệ thống tập trung vào hai nhóm nghiệp vụ chính:

- Quản lý vận hành cơ sở chăm sóc người cao tuổi.
- Quản lý quá trình chăm sóc và theo dõi người cao tuổi trong thời gian lưu trú.

### 1.2. Ranh giới hệ thống

Hệ thống không thay thế:

- hệ thống kế toán chuyên nghiệp;
- hệ thống quản lý kho tổng thể;
- hệ thống bệnh án điện tử chuyên sâu;
- hệ thống quản lý camera chuyên dụng;
- hệ thống quản lý nhân sự/payroll chuyên sâu.

Hệ thống chỉ quản lý những dữ liệu và nghiệp vụ cần thiết để phục vụ vận hành viện, chăm sóc người cao tuổi và truy xuất lịch sử.

Hai ranh giới trên được thu hẹp như sau:

- Về kế toán: hệ thống tính tiền theo dịch vụ chăm sóc và theo dõi **số dư của từng người cao tuổi** (tiền cọc, tiền gia đình nộp, trừ theo bảng chi phí đã chốt, hoàn tiền) để biết người đó còn dư hay còn nợ (15.9, Q-385). Hệ thống không hạch toán, không lập báo cáo tài chính của viện, không quản lý quỹ tiền mặt, không đối soát sao kê ngân hàng, không cấp số phiếu thu, phiếu chi, không xuất hóa đơn và không thực hiện thanh toán trực tuyến; các việc này làm ở phần mềm kế toán bên ngoài, nhận file ở mục 23. Hệ thống phát hành cho gia đình phiếu báo phí và bảng quyết toán (15.9a, Q-377), ghi rõ không thay hóa đơn.
- Về kho: hệ thống không quản lý kho (Q-392); chỉ quản lý **tài sản của viện** (7.7). Kho nguyên liệu nấu ăn, kho thuốc, vật tư y tế và vật phẩm tiêu hao tính phí (bỉm, tã, sữa) vẫn nằm ngoài phạm vi. Việc cung ứng thuốc do viện cung cấp cho từng người cao tuổi vẫn được quản lý bằng yêu cầu mua sắm loại "thuốc" và lần tiếp nhận thuốc (11.7, 15.10, Q-337); hệ thống không theo dõi nhập, xuất, tồn thuốc.
- Tài sản do **bộ phận** sử dụng tự quản lý (13.1a); Quản lý viện không trực tiếp vận hành tài sản; Quản lý viện thực hiện các quyền phê duyệt cấp viện: duyệt yêu cầu mua sắm (15.10), duyệt thanh lý và chuyển tài sản giữa bộ phận (7.7), xử lý yêu cầu mua sắm "Lệch", cấu hình danh mục bộ phận (13.1a). Bộ phận tự mua, Kế toán đối chiếu chứng từ mua với số đã duyệt. Đối chiếu này không phải hạch toán.
- Hệ thống không tích hợp cổng thanh toán (ví dụ VNPay). Mọi khoản gia đình nộp đều là tiền mặt hoặc chuyển khoản vào tài khoản của viện, do Kế toán xác nhận thủ công theo sao kê (15.9).

### 1.3. Nguyên tắc nghiệp vụ

- Mọi thông tin quan trọng phải gắn với người cao tuổi, thời gian và người thực hiện.
- Mọi thay đổi quan trọng phải có lịch sử và người thực hiện.
- Thông tin y tế phải được quản lý theo phạm vi chuyên môn và quyền được cấp.
- Tiếng nói có chủ (Q-347): thông tin về mong muốn, sở thích, thói quen, lựa chọn và lưu ý chăm sóc của người cao tuổi luôn ghi nguồn (chính người cao tuổi, người thân nào, nhân viên quan sát), người ghi và thời điểm (BR-M01-14). Ý kiến của người cao tuổi và của gia đình là các mục riêng, không gộp; ý kiến không được chọn vẫn được giữ, không sửa hay xóa. Quyết định cuối cùng thuộc người có thẩm quyền theo loại quyết định (BR-M01-15).
- Năng lực quyết định xét theo từng quyết định (Q-348): người cao tuổi được coi là tự quyết cho đến khi có nghi ngờ cụ thể; năng lực được xét cho từng quyết định, có hỗ trợ để người cao tuổi hiểu thông tin và có ngày xem lại. Hệ thống không có dấu hay trường năng lực cố định gắn với người cao tuổi.
- Tự dùng hệ thống nếu muốn (Q-365): người cao tuổi đang lưu trú được có tài khoản riêng để xem thông tin của chính mình và gửi phản hồi, mong muốn (14.6a); không có tài khoản thì tiếng nói vẫn được nhân viên ghi theo Q-347.
- Loại hình lưu trú và mức độ chăm sóc là hai thuộc tính độc lập.
- Trạng thái lưu trú không tự động quyết định cách tính phí; chi phí phải dựa trên hợp đồng và chính sách của cơ sở.
- Chi phí phát sinh phải truy xuất được về hoạt động/dịch vụ/vật phẩm tạo ra chi phí.
- Công việc chăm sóc phải có người thực hiện, thời gian thực hiện và kết quả khi nghiệp vụ yêu cầu.
- Công việc chưa hoàn thành và cảnh báo chưa xử lý phải được đưa vào bàn giao ca.
- Hệ thống phải hỗ trợ nhiều mô hình vận hành khác nhau thay vì hard-code theo một viện cụ thể.
- Hệ thống không tự sinh dữ liệu hay công việc: công việc, chi phí, phiếu bữa ăn, lịch ca, buổi hoạt động, bàn giao, phiếu kiểm kê và khai báo do actor lập bằng lệnh (Q-306). Hệ thống không gợi ý, không đề xuất, không tự tạo yêu cầu hay sự cố và không tự thực hiện lệnh thay actor (Q-307); hệ thống chỉ tính số liệu để hiển thị. Hệ thống vẫn tự chuyển trạng thái theo thời gian, cảnh báo, leo thang, nhắc, thực hiện tác động kèm theo lệnh của actor và kiểm tra điều kiện.
- Bản ghi quan trọng đã xác nhận không sửa/xóa trực tiếp; mọi sai sót được xử lý bằng bản ghi đính chính hoặc khoản điều chỉnh có lý do.

### 1.4. Quy ước về quy tắc nghiệp vụ

- Mỗi module có mục **Quy tắc nghiệp vụ** với mã `BR-Mxx-yy`, viết dạng "Khi… thì hệ thống…".
- Giá trị trong ngoặc vuông, ví dụ \[30 phút\], là **tham số cấu hình** có giá trị mặc định, không phải giá trị cố định của sản phẩm.
- Các quy tắc là cơ sở để viết acceptance criteria và test tự động cho từng module.
- Trạng thái được thể hiện bằng bảng. Sơ đồ trạng thái (5.5, 8.3, 9.4, 11.2, 15.6) và sơ đồ luồng (20) chỉ để minh họa; bảng trạng thái và đoạn mô tả đi kèm là căn cứ.

### 1.5. Phân loại dữ liệu và thao tác được phép

Nguyên tắc: **dữ liệu danh mục được CRUD; dữ liệu nghiệp vụ thay đổi bằng lệnh có trạng thái; dữ liệu đã xác nhận chỉ ghi thêm.** Spec và API phải tuân theo bảng dưới đây; đối tượng thuộc nhóm 2 và 3 không có thao tác sửa/xóa trực tiếp.

| Nhóm                       | Ví dụ                                                                                                                                                          | Thao tác được phép                                                                                                                                                                     |
| -------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 1. Danh mục                | Dịch vụ, đơn giá, món ăn, phòng/giường, loại công việc, hồ sơ nhân viên, tham số cấu hình                                                                      | Tạo, sửa. Không xóa đối tượng đã được lịch sử tham chiếu, chỉ "Ngừng hiệu lực". Đơn giá thay đổi bằng phiên bản mới (6.4)                                                              |
| 2. Nghiệp vụ có trạng thái | Trạng thái người cao tuổi, hợp đồng, phân bổ giường, kế hoạch chăm sóc, đơn thuốc, chế độ ăn, dị ứng/bệnh nền, danh sách được phép đón, đồng ý chia sẻ dữ liệu | Chỉ thay đổi qua lệnh nghiệp vụ có điều kiện (ví dụ Chuyển giường, Ngừng đơn, Loại trừ dị ứng) hoặc tạo phiên bản mới có ngày hiệu lực; mọi lệnh lưu người thực hiện, thời điểm, lý do |
| 3. Ghi nhận đã xác nhận    | Kết quả công việc, liều thuốc, chỉ số, sự cố, bàn giao, bàn giao đồ gửi, chi phí đã chốt, thông báo đã gửi                                                     | Chỉ ghi thêm. Sai sót xử lý bằng bản ghi đính chính hoặc khoản điều chỉnh, bản gốc vẫn giữ nguyên                                                                                      |

Quy tắc chung cho bảng trên:

- Mọi lệnh nghiệp vụ trên dữ liệu nhóm 2, mọi đính chính, từ chối, hủy và thay đổi tham số bắt buộc có lý do.
- Bản đính chính chỉ được tạo bởi: người đã ghi bản gốc; hoặc người phụ trách ca / trưởng tầng của phạm vi đó (với bản ghi gắn tầng/khu vực). Bản ghi không gắn tầng (bàn giao đồ gửi, bản ghi của hành chính) thì nhân viên cùng vai trò với người ghi gốc lập yêu cầu phê duyệt loại "Đính chính", chỉ có hiệu lực khi quản lý viện duyệt. Module có thể thu hẹp thêm. Chi phí đã chốt không có bản đính chính; sai sót được xử lý bằng khoản điều chỉnh (15.6, DBR-17, UC-63): hành chính lập, quản lý viện duyệt.
- Bản ghi đính chính loại "Hủy ghi nhận" được dùng cho bản ghi ghi nhầm hoàn toàn; bản gốc vẫn giữ và xem lại được.
- Nhóm 2 gồm thêm: khai báo tạm trú (6.10), nguyện vọng cuối đời (5.2), tài sản của viện (7.7). Nhóm 3 gồm thêm: giao dịch số dư (15.9). Giao dịch số dư sai được xử lý bằng **giao dịch điều chỉnh** có lý do, có Quản lý viện duyệt, không có bản đính chính (Q-385).

Phụ lục mục 25 tập hợp toàn bộ tham số cấu hình được dùng trong các quy tắc nghiệp vụ.

Các quy tắc chi tiết của mục này mang mã BR-M15-06 → BR-M15-08 (19.5).

### 1.6. Nhóm chức năng

Nhóm chức năng là cách gom các module để trình bày (menu, báo cáo đồ án). Nhóm chức năng **không** đổi số module, mã quy tắc hay ranh giới của các spec đã có.

| Nhóm chức năng | Module, mục | Spec |
| -------------- | ----------- | ---- |
| Hồ sơ và đánh giá | Module 01 | 001 |
| Lưu trú và tạm trú | Module 02 (gồm khai báo tạm trú 6.10); Module 03 phần phòng, giường | 003, 004, 018 |
| Chăm sóc | Module 04 (kế hoạch chăm sóc, công việc hằng ngày, hoạt động); Module 06 phần theo dõi chỉ số (10.1); Module 10 người thân | 005, 007 (phần chỉ số), 012, 014 |
| Thuốc | Module 07 | 006 |
| Sự cố và cảnh báo | Module 05; Module 06 phần ngưỡng, khám điều trị, phạm vi y tế (10.2 → 10.4) | 007 |
| Dinh dưỡng | Module 08 (kho nguyên liệu bỏ theo Q-392) | 011 |
| Nhân sự và ca trực | Module 09 | 008, 015 |
| Tài chính | Module 11 (gồm số dư và thu chi 15.9; yêu cầu mua sắm của bộ phận 15.10) | 010, 017 (mua sắm: 019) |
| Tài sản và đồ gửi | Tài sản của viện (7.7); Module 12 | 013, 019 |
| Dịch vụ chung | Module 13, 14, 15 | 009, 016, 002 |

**Chỉ số sức khỏe trong công việc hằng ngày (Q-207).** Đo chỉ số theo lịch là một loại công việc chăm sóc (8.3). Công việc đo hiện trong checklist ca và được ghi nhận như mọi công việc khác (UC-26). Khi kết quả được ghi, các quy tắc của Module 06 vẫn áp dụng: khoảng hợp lệ, so ngưỡng, đo lại, tạo cảnh báo (UC-32, BR-M06-03, 04).

## 2. Quy mô và mô hình vận hành

### 2.1. Quy mô

Hệ thống được thiết kế cho cơ sở tối thiểu 100 người.

### 2.2. Cấu trúc cơ sở

Cấu trúc quản lý: Viện → Khu vực → Tòa nhà/Tầng → Phòng → Giường.

Một khu vực có thể:

- chứa nhiều phòng;
- có nhiều loại phòng;
- phục vụ nhiều mức độ chăm sóc;
- có nhiều nhóm nhân viên phụ trách.

### 2.3. Người dùng và vai trò

| Vai trò                    | Trách nhiệm chính                                                                                                                                           |
| -------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Quản lý viện               | Quản lý vận hành, duyệt thay đổi lưu trú, duyệt chi phí, xem báo cáo, cấu hình nghiệp vụ. Không vận hành tài sản; thực hiện các quyền phê duyệt cấp viện (1.2): duyệt yêu cầu mua sắm (15.10), thanh lý và chuyển tài sản (7.7). Quản lý hồ sơ mọi nhân viên, kể cả nhân viên không có tài khoản (13.1, Q-282) |
| Trưởng tầng/Điều phối tầng | Điều phối hoạt động, công việc, nhân viên và tình trạng người cao tuổi trong phạm vi tầng/khu vực                                                           |
| Bác sĩ                     | Đánh giá sức khỏe, ghi kết quả khám, chẩn đoán, điều trị của cơ sở y tế bên ngoài, nhập và ngừng đơn thuốc theo toa của cơ sở bên ngoài (viện không khám chữa bệnh, không kê đơn, Q-461), thiết lập ngưỡng cảnh báo. Kiêm nhiệm vụ dinh dưỡng: ghi dị ứng vào hồ sơ, gán chế độ ăn của từng người cao tuổi làm ghi chú cho người chăm sóc (chế độ ăn, bệnh lý, thực phẩm cần tránh), danh mục chế độ ăn (Module 08, Q-454); không xác nhận món ăn, không duyệt thực đơn |
| Điều dưỡng                 | Theo dõi sức khỏe, thực hiện y lệnh, quản lý việc dùng thuốc, theo dõi nhu cầu thuốc, lập yêu cầu cung ứng thuốc và tiếp nhận thuốc được cung ứng (11.7), xử lý cảnh báo, bàn giao ca. Được làm mọi việc của Nhân viên chăm sóc; chiều ngược lại không áp dụng |
| Nhân viên chăm sóc         | Chăm sóc sinh hoạt, hỗ trợ ăn uống, vệ sinh, vận động, ghi nhận kết quả                                                                                     |
| Nhân viên bếp              | Lập danh mục món ăn và thực đơn tuần chung của viện, gửi Quản lý viện duyệt; đổi món sau công bố (Q-454). Chuẩn bị và phân phối suất ăn. Chuẩn bị và giao suất ăn theo phiếu bữa ăn; xác nhận phát sinh. Bộ phận Bếp lập yêu cầu mua sắm nguyên liệu (15.10; không quản lý kho, Q-392) |
| Nhân viên hành chính       | Tiếp nhận, hợp đồng, người thân, đồ gửi, chi phí phát sinh. Khai báo tạm trú, lưu trú (6.10). Duyệt thay đổi lưu trú nhỏ (6.6, Q-338)                                          |
| Kế toán | Thu tiền cọc và tiền gia đình nộp (ghi nhận tiền mặt, chuyển khoản); theo dõi số dư người cao tuổi; phát hành phiếu báo phí, xác nhận quyết toán khi ra viện; xuất sao kê, báo cáo thu chi ra Excel và PDF, file kế toán ra Excel/CSV (15.9, Q-385). Đối chiếu chứng từ mua sắm của các bộ phận với số đã duyệt (15.10) |
| Người thân                 | Xem thông tin được phép, đăng ký thăm, đón người cao tuổi, nhận thông báo, xem chi phí và gửi phản hồi. Xem số dư, lịch sử giao dịch và thông tin nộp tiền |
| Người cao tuổi | Không bắt buộc. Khi có tài khoản người cao tuổi (Q-365): xem lịch sinh hoạt trong ngày, thực đơn và suất ăn, hoạt động sắp tới, lượt thăm, đồ gửi của mình; gửi phản hồi và mong muốn; nhận nhắc; bấm nút SOS khi cần giúp (14.6a, Q-369) |

### 2.4. Thuật ngữ vai trò và nhiệm vụ

Vai trò hệ thống là các vai trò ở bảng 2.3, được gán cho tài khoản. Nhiệm vụ là trách nhiệm được gán cho một nhân viên trong một ca hoặc một hoạt động cụ thể; nhiệm vụ không tạo thêm vai trò hệ thống.

| Thuật ngữ                           | Loại      | Định nghĩa                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             |
| ----------------------------------- | --------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Người phụ trách ca                  | Nhiệm vụ  | Nhân viên được chỉ định phụ trách một ca tại một tầng/khu vực (13.2). Không lập công việc của ca (chỉ Trưởng tầng, Q-444); nhận nhắc việc quá hạn, xác nhận bàn giao. Là ngoại lệ của quy tắc "nhiệm vụ không tạo quyền": trong tầng/khu vực và thời gian của ca, được xử lý việc quá hạn, tạo bản đính chính cho bản ghi gắn tầng và mở khóa sớm tài khoản nhân viên đang khóa tạm. Phải có vai trò Trưởng tầng hoặc Điều dưỡng và có tên trong ca; được ghi nhận vắng ca cho nhân viên trong ca mình phụ trách (Q-80); lập bàn giao cuối ca và tạm nhận cảnh báo, sự cố của ca trước khi bàn giao chưa được xác nhận (Q-78). Khi tầng tạm chưa có Trưởng tầng được giao, thực hiện các lệnh bàn giao và tạm nhận dành cho Trưởng tầng, trong phạm vi ca (13.3) |
| Bác sĩ trực                         | Nhiệm vụ  | Bác sĩ được xếp ca trực tại thời điểm xảy ra sự việc; nhận thông báo khẩn cấp                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| Điều dưỡng phụ trách                | Nhiệm vụ  | Điều dưỡng được phân công cho người cao tuổi trong ca hiện tại                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| Trưởng đoàn                         | Nhiệm vụ  | Nhân viên được chỉ định dẫn một chuyến hoạt động ngoài viện (8.9). Phải có vai trò Trưởng tầng hoặc Nhân viên chăm sóc (hoặc Điều dưỡng); giữ nhiệm vụ tới khi chuyến về, kể cả khi hết ca; được chuyển giữa chuyến cho người đi cùng đủ điều kiện                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| Người đại diện                      | Quan hệ   | Người thân do gia đình cử làm đầu mối với viện: ký hợp đồng, yêu cầu thay đổi dịch vụ, xác nhận các yêu cầu ở 14.1. Không đồng nhất với người đại diện theo pháp luật hay người đại diện của người bệnh; chỉ thay người cao tuổi ở tầng (1), (2) của BR-M01-15 khi đồng thời là người đó (Q-348) |
| Người đại diện theo pháp luật       | Khái niệm | Người giám hộ hoặc người do Tòa án chỉ định cho người cao tuổi đã bị Tòa án tuyên mất năng lực hành vi dân sự hoặc có khó khăn trong nhận thức, làm chủ hành vi (Bộ luật Dân sự 2015 Điều 22, 23, 136). Thay người cao tuổi thực hiện hành vi pháp lý, gồm đồng ý xử lý dữ liệu cá nhân (BR-M01-15 tầng 1) |
| Người đại diện của người bệnh       | Khái niệm | Người đại diện theo Luật Khám bệnh, chữa bệnh 2023 Điều 8: do người cao tuổi tự chọn; khi không tự chọn được và không có ủy quyền trước thì do thành viên gia đình chọn. Quyết định y tế thay người cao tuổi khi không có văn bản nguyện vọng (BR-M01-15 tầng 2) |
| Nguồn của ý kiến                    | Khái niệm | Người nói ra một mong muốn, sở thích, thói quen, lựa chọn: người cao tuổi, một người thân cụ thể, hoặc nhân viên quan sát (Q-347, BR-M01-14) |
| Kênh người cao tuổi | Khái niệm | Phần của ứng dụng di động chung (Q-346) dùng bằng tài khoản người cao tuổi; chỉ hiện dữ liệu của chính người cao tuổi đó (14.6a, Q-365) |
| Thỏa thuận lựa chọn có rủi ro       | Khái niệm | Mục trong kế hoạch chăm sóc ghi một lựa chọn có rủi ro của người cao tuổi, rủi ro đã trao đổi, người tham gia và ngày xem lại (8.1, Q-349) |
| Người liên hệ chính                 | Quan hệ   | Người thân nhận thông báo đầu tiên, đặc biệt là thông báo khẩn cấp; mỗi người cao tuổi có đúng một người                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| Lệnh nghiệp vụ                      | Khái niệm | Thao tác làm thay đổi trạng thái theo quy tắc (ví dụ Cho tạm vắng), thay cho sửa dữ liệu trực tiếp                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| Đính chính                          | Khái niệm | Bản ghi mới sửa sai cho một bản ghi đã xác nhận; bản gốc giữ nguyên                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| Phiên bản                           | Khái niệm | Một lần thay đổi của dữ liệu có ngày hiệu lực (hợp đồng, kế hoạch, đơn giá, ngưỡng)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| Nhận xét đánh giá                   | Khái niệm | Phần văn bản Bác sĩ ghi trong một lần đánh giá (5.3): tình trạng chung, khả năng vận động, tự chăm sóc, nhận thức, các nguy cơ cần lưu ý và lưu ý chăm sóc. Hệ thống không dùng thang điểm chuẩn hay quy đổi tự động; nhận xét là căn cứ lập tay kế hoạch chăm sóc |
| Mức chăm sóc                        | Khái niệm | Cường độ chăm sóc của người cao tuổi, đúng một trong ba mức: Chăm sóc cơ bản, Chăm sóc thường xuyên, Chăm sóc đặc biệt (mục 4). Mỗi người có đúng một mức hiện hành; mức dùng cho phòng phù hợp, trọng số tỷ lệ phục vụ, dịch vụ chăm sóc theo mức (Q-297) và thay đổi lưu trú |
| Nhu cầu chăm sóc                    | Khái niệm | Giá trị chọn từ danh mục nhu cầu chăm sóc (nhóm 1), ví dụ Hỗ trợ vận động, Phục hồi sau tai biến (mục 4). Mỗi người có không, một hoặc nhiều nhu cầu, do Bác sĩ chọn khi đánh giá; không có trọng số, không có giá, không tham gia phân bổ phòng |
| Bộ phận                             | Khái niệm | Đơn vị tổ chức của viện mà mỗi nhân viên thuộc về (13.1a), ví dụ Y tế, Chăm sóc, Bếp, Hành chính – Kế toán. Bộ phận tự quản lý tài sản của mình và lập yêu cầu mua sắm (15.10). Quản lý viện không thuộc bộ phận nào |
| Phụ trách bộ phận                   | Nhiệm vụ  | Nhân viên được Quản lý viện chỉ định phụ trách một bộ phận; lập, gửi yêu cầu mua sắm và các lệnh trên tài sản của bộ phận. Nhiệm vụ không tạo vai trò mới. Mỗi bộ phận luôn có đúng một Phụ trách bộ phận; không ai làm thay. Không giao cho Quản lý viện hay Kế toán |
| Yêu cầu mua sắm                     | Khái niệm | Đề nghị chi tiền của một bộ phận để mua nguyên liệu, tài sản, dịch vụ (sửa chữa, bảo trì); Quản lý viện duyệt về chi phí, bộ phận tự mua, Kế toán đối chiếu (15.10). Khác "đề nghị mua hộ" cho người cao tuổi (15.2) |
| Bản gán chế độ ăn                   | Khái niệm | Chế độ ăn, kết cấu thức ăn và hạn chế thực phẩm riêng áp cho một người cao tuổi trong một khoảng thời gian; là "chế độ ăn" nhóm 2 ở bảng 1.5 (12.1)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| Món an toàn                         | Khái niệm | *(Bỏ theo Q-454)* Trước đây là món bác sĩ khai sẵn cho mỗi chế độ ăn, hệ thống tự dùng khi suất thiếu món thay thế                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| Suất đặc biệt                       | Khái niệm | *(Bỏ theo Q-454)* Trước đây là suất có tên người trên phiếu bữa ăn vì cần món thay thế, kết cấu khác thường                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| Phát sinh                           | Khái niệm | Thay đổi số suất hoặc nội dung suất sau thời điểm chốt; loại cần giao (bếp xác nhận, chuẩn bị, giao) hoặc chỉ để ghi nhận (BR-M08-01, BR-M08-13)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| Suất giữ                            | Khái niệm | Suất của người chưa trở về đúng dự kiến, giữ tại tầng tới hết ngưỡng giao trễ (BR-M08-01)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| Phần bổ sung                        | Khái niệm | Suất của phát sinh cần giao, được giao sau khi phiếu bữa ăn đã Đã giao (12.5)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  |
| Người nhận tại tầng                 | Nhiệm vụ  | Trưởng tầng, Điều dưỡng hoặc Nhân viên chăm sóc trong phạm vi phân công, kiểm đếm và nhận phiếu bữa ăn, phần bổ sung (BR-M08-11)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| Danh sách cần đối chiếu khi phục vụ | Khái niệm | Người có dị ứng không kiểm tra tự động, phải được xác nhận phục vụ; chỉ nhân viên tại tầng thấy, bếp không thấy (12.5)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| Người giữ                           | Khái niệm | Người nhận ở bản ghi bàn giao gần nhất của một đồ gửi: nhân viên đang giữ hoặc chính người cao tuổi (16.3)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| Người có quyền nhận                 | Quan hệ   | Người đại diện hoặc người thân có quyền "được phép đón" đang hiệu lực, tại thời điểm trả đồ gửi (BR-M12-04)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| Xác nhận người nhận khác            | Khái niệm | Xác nhận của người đại diện (hoặc Quản lý viện duyệt thay) cho một người không có quyền nhận, kể cả chính người cao tuổi, nhận các đồ gửi cụ thể, dùng một lần (16.4). Người cao tuổi tự nhận lại đồ không thuộc loại "cần đồng ý khi giao sử dụng" thì không cần                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| Đồng ý cho tự giữ                   | Khái niệm | Đồng ý của người đại diện cho người cao tuổi tự giữ một đồ gửi là tiền mặt, trang sức (BR-M12-06)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| Đồ có giá trị                       | Khái niệm | Đồ gửi thuộc loại nằm trong CFG-M12-01; bắt buộc ảnh (BR-M12-05) và được kiểm kê định kỳ (BR-M12-07)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| Đồ không rõ chủ                     | Khái niệm | Đồ phát hiện khi kiểm kê mà không khớp đồ gửi nào; không phải đồ gửi (16.6)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| Người đi cùng                       | Nhiệm vụ  | Nhân viên có ca chồng thời gian chuyến đi, được phân công đi theo chuyến (8.9); Điều dưỡng đi cùng để ghi liều Mang theo                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| Buổi                                | Khái niệm | Một lần diễn ra cụ thể của một hoạt động, duy nhất theo (hoạt động, thời điểm bắt đầu) (8.8)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| Chuyến đi                           | Khái niệm | Buổi của hoạt động loại "ngoài viện" (8.9)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| Hoạt động nhóm                      | Khái niệm | *(Sửa theo Q-407)* Hoạt động có dấu "hoạt động nhóm"; là căn cứ chặn người mang dấu "nghi nhiễm" (BR-M04-15, Q-165) (8.8)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| Đồng ý về muộn                      | Khái niệm | Đồng ý của người đại diện cho người bán trú về muộn hơn giờ về theo lịch vì một buổi hoạt động cụ thể (3.4)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             |
| Ngày tính                           | Khái niệm | *(Bỏ theo Q-407)* Ngày được đếm cho cảnh báo nguy cơ cô lập (BR-M04-22)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| Không ghi nhận                      | Khái niệm | Kết quả hệ thống gán cho đăng ký chưa được điểm danh khi hết ngày của buổi; không phải Có mặt, không phải Vắng (8.8)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| Mẫu xoay ca                         | Khái niệm | *(Bỏ theo Q-397)* Chu kỳ nhiều ngày, mỗi ngày là một mẫu ca hoặc Nghỉ (ví dụ 2 ngày – 2 đêm – 2 nghỉ), dùng để lập lịch ca tháng (13.2)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| Nhóm xoay ca                        | Khái niệm | *(Bỏ theo Q-397)* Nhóm nhân viên của một tầng, khu vực hoặc toàn viện dùng chung một mẫu xoay ca và ngày gốc; mỗi thành viên có vị trí bắt đầu riêng trong chu kỳ; mỗi nhân viên thuộc tối đa một nhóm tại một thời điểm (13.2, Q-190)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| Phủ tối thiểu                       | Khái niệm | *(Bỏ theo Q-397)* Số người tối thiểu theo vai trò cho một ca (CFG-M09-07); ca có dòng không đạt là **thiếu phủ**. Nhân viên chỉ được tính cho một dòng và chỉ khi giấy phép, đào tạo bắt buộc với vai trò còn hiệu lực trong toàn ca (Q-181, Q-188)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |
| Thiếu ca                            | Khái niệm | *(Bỏ theo Q-397)* Ngày và mẫu ca có yêu cầu phủ tối thiểu áp dụng nhưng lịch không có ca nào; được báo khi lập lịch và khi công bố                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| Nghỉ có duyệt                       | Khái niệm | Tình trạng của nhân viên với một ca (dạng "theo ca") hoặc một ngày (dạng "theo ngày") thuộc yêu cầu nghỉ đột xuất đã được duyệt; không được tính phủ, tỷ lệ phục vụ, không là ứng viên thay (13.2, Q-184)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| Người nhường, người nhận ca         | Quan hệ   | Hai bên của yêu cầu đổi ca; **nhận thay** là dạng đổi ca một chiều, người nhận nhận ca mà không trả ca (BR-M09-10, Q-179)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| Lời mời nhận ca thay                | Khái niệm | *(Bỏ theo Q-397)* Lời mời trưởng tầng gửi nhân viên phù hợp cho ca thiếu phủ; người nhận đầu tiên được bổ sung ngay vào ca (BR-M09-11)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| Danh sách kiểm tra chất lượng       | Khái niệm | Các công việc người kiểm tra tự chọn trong một ca của một tầng để kiểm tra chất lượng (BR-M04-23)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| Số dư người cao tuổi                | Khái niệm | Số tiền gia đình đã nộp trừ đi các khoản đã thanh toán của một người cao tuổi, bằng tổng các giao dịch đã xác nhận; số dư âm là "còn nợ". Không phải tài khoản ngân hàng (15.9) |
| Giao dịch số dư                     | Khái niệm | Một lần tăng hoặc giảm số dư: nộp tiền, thanh toán bảng chi phí, hoàn tiền, cấn trừ tiền cọc, điều chỉnh; nhóm 3 ở bảng 1.5 (15.9) |
| Mã nộp tiền                         | Khái niệm | Mã riêng của mỗi người cao tuổi, ghi trong nội dung chuyển khoản, để Kế toán nhận ra khoản nộp của ai khi ghi nhận chuyển khoản (15.9) |
| Tiền cọc                            | Khái niệm | Khoản đặt cọc theo hợp đồng (6.5), theo dõi riêng, không cộng vào số dư; được hoàn hoặc cấn trừ khi quyết toán lúc kết thúc lưu trú. Thu được từ khi hợp đồng Chờ ký; trạng thái đặt cọc dẫn xuất từ sổ tiền cọc (Q-225) |
| Khai báo tạm trú                    | Khái niệm | Bản ghi việc viện đăng ký tạm trú hoặc thông báo lưu trú cho người cao tuổi nội trú với cơ quan công an theo pháp luật về cư trú; hệ thống chỉ ghi nhận và nhắc hạn, không nộp thay (6.10) |
| Nguyện vọng cuối đời                | Khái niệm | Lựa chọn của người cao tuổi hoặc gia đình về nơi chăm sóc khi nguy kịch: chuyển bệnh viện điều trị tích cực, đưa về nhà, hoặc ở lại viện chăm sóc giảm nhẹ; khảo sát khi tiếp nhận, có phiên bản (5.2) |
| Dấu nguy kịch                       | Khái niệm | Dấu gắn cho người cao tuổi khi Bác sĩ nhận định tình trạng nguy kịch; không phải trạng thái ở 5.5; kích hoạt cảnh báo thực hiện nguyện vọng cuối đời (BR-M05-15) |
| Tài sản của viện                    | Khái niệm | Vật có giá trị lớn, dùng lâu dài, thuộc viện: xe đưa đón, giường bệnh, thiết bị lớn. Khác đồ gửi (thuộc người cao tuổi, Module 12) và nguyên liệu nấu ăn (hàng tiêu hao, không quản lý trong hệ thống, Q-392) (7.7) |
| Nguyên liệu                         | Khái niệm | Hàng dùng để nấu ăn; chỉ là dòng của yêu cầu mua sắm loại nguyên liệu (15.10), không quản lý tồn (Q-392) |
| BR-Mxx-yy                           | Mã        | Quy tắc nghiệp vụ của module xx                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| CFG-Mxx-yy                          | Mã        | Tham số cấu hình (Phụ lục 25)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |

Quyền **Duyệt kế hoạch chăm sóc** là một quyền trong phân quyền (19.2), mặc định gán cho bác sĩ; cơ sở có thể gán thêm cho điều dưỡng có đủ chuyên môn.

**Điều dưỡng làm việc của Nhân viên chăm sóc.** Vai trò Điều dưỡng có mọi quyền thực hiện (T) của vai trò Nhân viên chăm sóc ở Phụ lục 27, trong phạm vi phân công (BR-M15-01), cùng các quyền riêng của Điều dưỡng. Nhân viên chăm sóc không có quyền của Điều dưỡng. Điều dưỡng được phân loại công việc chăm sóc (13.4) và được làm Trưởng đoàn, Người nhận tại tầng như Nhân viên chăm sóc. Điều dưỡng không được tính vào dòng phủ tối thiểu của Nhân viên chăm sóc (Q-221).

## 3. Loại hình lưu trú

### 3.1. Nội trú dài hạn

- Có hợp đồng dài hạn.
- Có chỗ ở/giường theo chính sách.
- Có dịch vụ đăng ký.
- Có kế hoạch chăm sóc dài hạn.
- Người nội trú tạm vắng được giữ giường tới khi trở về hoặc Quản lý viện Giải phóng giường (Q-395).

### 3.2. Nội trú ngắn ngày

- Có ngày bắt đầu.
- Có ngày kết thúc.
- Không tự động gia hạn.
- Có kế hoạch chăm sóc trong thời gian lưu trú.
- Giữ giường khi vắng: giữ tới khi trở về hoặc Quản lý viện Giải phóng giường; ngày vắng tính như ngày lưu trú (Q-395).

### 3.3. Bán trú

- Có lịch đến và về trong ngày.
- Điểm danh khi đến và khi về.
- Chỉ lập công việc trong khoảng thời gian người cao tuổi có mặt.
- Không nhất thiết có giường cố định.
- Chi phí có thể tính theo buổi/ngày/dịch vụ tùy hợp đồng.
- Bán trú **không qua đêm**: mỗi ngày có lịch, người cao tuổi đến và về trong cùng ngày, trước mốc 00:00. Người cần ở lại viện qua đêm thì phải thuê giường bằng **nội trú ngắn ngày** (3.2), với hợp đồng hoặc phụ lục riêng và phân bổ giường (Module 03); thời gian đó không ghi là bán trú. Giá bán trú tính theo dịch vụ đăng ký trong hợp đồng (6.4). Người thân ở lại chăm sóc (14.4) không làm thay đổi loại hình lưu trú của người cao tuổi.
- Viện có một khu nghỉ bán trú cho toàn viện. Sức chứa mỗi buổi là CFG-M03-01; mọi người bán trú tính chung.
- Mỗi buổi có khung giờ do cơ sở cấu hình. Lịch đến của người bán trú chiếm chỗ ở mọi buổi có khung giờ giao với khoảng từ giờ đến tới giờ về.

### 3.4. Trạng thái có mặt theo ngày của bán trú

Trạng thái "Đang lưu trú" không cho biết người bán trú hôm nay có ở viện hay không, nên mỗi ngày có lịch đến, người bán trú có thêm một trạng thái có mặt:

| Trạng thái có mặt | Ý nghĩa                                                            |
| ----------------- | ------------------------------------------------------------------ |
| Chưa đến          | Có lịch đến hôm nay, chưa điểm danh đến                            |
| Có mặt            | Đã điểm danh đến, chưa điểm danh về                                |
| Đã về             | Đã điểm danh về (qua quy trình đón tại 14.3). Với "Viện đưa về": khi người đưa về ghi bàn giao tại nơi nhận |
| Vắng có báo       | Gia đình báo vắng trước thời hạn \[24 giờ\]                        |
| Vắng không báo    | Quá giờ đến dự kiến \[2 giờ\] mà chưa điểm danh, không có báo vắng |

Trạng thái có mặt là căn cứ để lập công việc (BR-M04-02), chốt suất ăn (BR-M08-01) và tính phí buổi (BR-M11-01). Điểm danh đến và điểm danh về do Hành chính hoặc Nhân viên chăm sóc thực hiện (Điều dưỡng làm được theo 2.4); Trưởng tầng xem (UC-28, Phụ lục 27). Giờ đến, giờ về ghi sai được sửa bằng đính chính.

Người bán trú được điểm danh đến cả vào ngày không có lịch. Buổi đó là **buổi phát sinh**, tính 100% phí buổi, nằm ngoài giá tháng. Viện khai báo được **ngày khu bán trú nghỉ**. Buổi có lịch trùng ngày nghỉ không chuyển Vắng không báo, không tính phí và không được đếm khi chia giá tháng (BR-M11-09).

**Về muộn vì hoạt động.** Người bán trú được đăng ký một buổi hoạt động hoặc chuyến đi kết thúc sau giờ về theo lịch khi Hành chính đã ghi nhận **đồng ý về muộn** của người đại diện cho đúng buổi đó (qua cổng người thân hoặc bản ký). Khi đăng ký được lưu, giờ về dự kiến của ngày đó tự dời tới giờ kết thúc buổi (với chuyến đi: giờ về dự kiến của chuyến, kể cả khi gia hạn). Giờ về dự kiến theo ngày thuộc trạng thái có mặt theo ngày của mục này (Module 04 quản lý); lập công việc, chỗ khu nghỉ bán trú, suất ăn và phí buổi đều lấy giờ về từ đây. Người đại diện rút được đồng ý trước giờ bắt đầu của buổi (đăng ký bị hủy, giờ về trở lại theo lịch); từ giờ bắt đầu, đồng ý đã dùng và không rút được. Buổi bắt đầu trước giờ đến theo lịch hoặc vào ngày không có lịch thì không đăng ký được.

## 4. Mức độ chăm sóc

Mức độ chăm sóc được quản lý độc lập với loại hình lưu trú và gồm đúng ba mức theo cường độ chăm sóc:

- Chăm sóc cơ bản.
- Chăm sóc thường xuyên.
- Chăm sóc đặc biệt.

**Việc theo mức (Q-469).** Mỗi mức có danh sách việc theo cường độ (Cơ bản: tự đi lại, ăn, vệ sinh, nhân viên nhắc và hỗ trợ khi cần; Thường xuyên: hỗ trợ một phần hằng ngày, giám sát uống thuốc; Đặc biệt: phụ thuộc hoàn toàn hoặc nằm tại giường), ghi ở mô tả dịch vụ chăm sóc của mức (6.4), Quản lý viện sửa được. Danh sách chỉ để hiển thị ở hợp đồng, phiếu đánh giá và cổng người thân; hệ thống không tự chọn mức, không tự sinh công việc chăm sóc.

Mỗi người cao tuổi có đúng một mức chăm sóc hiện hành. Các nhu cầu cụ thể của người cao tuổi là **nhu cầu chăm sóc**, không phải mức chăm sóc: danh mục riêng (nhóm 1 ở 1.5), khởi tạo gồm Hỗ trợ vận động, Theo dõi sức khỏe thường xuyên, Phục hồi sau tai biến, Phục hồi chức năng khác. Mỗi người cao tuổi có không, một hoặc nhiều nhu cầu chăm sóc, do Bác sĩ chọn khi đánh giá (5.3). Nhu cầu chăm sóc là căn cứ lập kế hoạch chăm sóc và đăng ký dịch vụ; nhu cầu không có trọng số, không tham gia kiểm tra phòng phù hợp, tỷ lệ phục vụ hay giá theo mức.

Ví dụ: Nội trú dài hạn + Chăm sóc đặc biệt; Nội trú ngắn ngày + Chăm sóc đặc biệt, nhu cầu Phục hồi sau tai biến; Bán trú + Chăm sóc thường xuyên, nhu cầu Hỗ trợ vận động.

Mức độ chăm sóc được xác định từ quá trình đánh giá và có thể thay đổi khi tình trạng người cao tuổi thay đổi. Khi tiếp nhận, lượt đăng ký ghi mức dự kiến theo mong muốn của gia đình; Bác sĩ chọn mức khi đánh giá đầu vào, và hợp đồng lập sau đó lấy đúng mức này (Q-470, BR-M02-22).

Mỗi mức chăm sóc có một **trọng số chăm sóc** (cấu hình CFG-M09-12, ví dụ cơ bản = 1, đặc biệt = 2,5). Trọng số được dùng để tính tỷ lệ phục vụ khi lập ca (BR-M09-02). Việc kiểm tra loại phòng phù hợp (BR-M03-01) dùng danh sách mức chăm sóc được phép của phòng (7.1), không dùng trọng số.

## 5. Module 01 – Hồ sơ và đánh giá người cao tuổi

### 5.1. Hồ sơ cá nhân

Quản lý: họ tên; ngày sinh; giới tính; CCCD/giấy tờ định danh; ảnh; địa chỉ; thông tin liên hệ; thông tin đặc biệt. "Địa chỉ" tách thành hai trường: địa chỉ thường trú (theo giấy tờ định danh) và địa chỉ liên hệ. Địa chỉ thường trú là căn cứ để Hành chính xác nhận "thường trú cùng xã/phường với viện" khi khai báo cư trú (6.10). Thông tin người thân được quản lý tại Module 10.

**Đồng ý xử lý và chia sẻ dữ liệu.** Khi tiếp nhận, hệ thống ghi nhận bản đồng ý gồm: người đồng ý (người cao tuổi; người đại diện theo pháp luật chỉ trong trường hợp ở tầng (1) của BR-M01-15, kèm quyết định của Tòa án làm bằng chứng; Q-348, Q-355); phạm vi (chia sẻ thông tin sức khỏe cho những người thân nào, sử dụng hình ảnh, nhận thông báo không khẩn theo Q-353; "nhận thông báo" là một mục chung của bản đồng ý, áp cho mọi người thân có quan hệ Hiệu lực, Q-357); thời điểm; bằng chứng (bản ký được scan); trạng thái Hiệu lực / Đã rút lại. Căn cứ (Phụ lục 29): quy định bảo vệ dữ liệu cá nhân hiện hành (Luật Bảo vệ dữ liệu cá nhân số 91/2025/QH15 và Nghị định 356/2025/NĐ-CP, thay Nghị định 13/2023/NĐ-CP từ 01/01/2026; cần đối chiếu bản mới nhất khi triển khai). Dữ liệu cần cho chăm sóc, an toàn được xử lý theo hợp đồng chăm sóc và quy định pháp luật, không phụ thuộc bản đồng ý; bản đồng ý quyết định việc chia sẻ cho người thân. Nút SOS và thông báo khẩn cấp không phụ thuộc bản đồng ý (Q-354, Q-355, Q-369).

Chưa có bản đồng ý Hiệu lực không chặn việc tiếp nhận; hệ thống cảnh báo khi Hoàn tất tiếp nhận và nhắc hành chính mỗi \[1 ngày\] (CFG-M01-06) tới khi có bản đồng ý. Người đồng ý được rút lại đồng ý cả khi hồ sơ đã ở trạng thái cuối (BR-M01-05).

Người từng lưu trú (Kết thúc lưu trú hoặc Hủy tiếp nhận) đăng ký lại thì hệ thống tạo **hồ sơ mới** liên kết với hồ sơ cũ; hồ sơ cũ giữ nguyên chỉ đọc; hồ sơ mới không kế thừa tự động trạng thái, bản đồng ý hay đánh giá. CCCD chỉ phải duy nhất trong các hồ sơ chưa ở trạng thái cuối. Hồ sơ mới chỉ được liên kết với hồ sơ cũ khi trùng CCCD; không có CCCD thì hệ thống cảnh báo trùng họ tên và ngày sinh, không liên kết (Q-319).

### 5.2. Hồ sơ sức khỏe ban đầu

Quản lý: bệnh nền; tiền sử bệnh; dị ứng; nhóm máu nếu có (không bắt buộc); khả năng vận động; khả năng tự chăm sóc; khả năng nhận thức; ghi chú nhu cầu chăm sóc, phục hồi ban đầu (một ô văn bản tham khảo, gộp "ghi chú nhu cầu chăm sóc ban đầu" và "nhu cầu phục hồi chức năng" theo Q-468; nhu cầu chăm sóc chính thức, kể cả "Phục hồi sau tai biến", "Phục hồi chức năng khác", do Bác sĩ chọn từ danh mục khi đánh giá, 5.3); nhu cầu dinh dưỡng (tham khảo); thuốc đang sử dụng khi tiếp nhận; thông tin chăm sóc cuối đời nếu có. Thông tin thuốc được sử dụng trong thời gian lưu trú được quản lý tại Module 07.

Dị ứng, bệnh nền và tiền sử bệnh được lưu thành **từng mục riêng**, không phải một trường văn bản. Mỗi mục có: nội dung; mức độ (với dị ứng); nguồn thông tin; người ghi nhận; ngày ghi nhận; trạng thái Hiệu lực / Đã loại trừ; lý do loại trừ. Mục đã ghi không bị xóa hay sửa nội dung, chỉ được loại trừ (BR-M01-07).

**Thông tin gia đình khai khi tiếp nhận (Q-400, sửa theo Q-468).** Khi gia đình khai sức khỏe lúc đến viện, Hành chính được lập, sửa hồ sơ sức khỏe ban đầu và thêm mục dị ứng, bệnh nền, tiền sử bệnh với nguồn mặc định Người thân (hoặc Người cao tuổi), trong lúc người cao tuổi còn Đang tiếp nhận. Thông tin này có hiệu lực ngay (kiểm tra dị ứng với đơn thuốc, thực đơn chạy ngay, BR-M01-07), không cần Bác sĩ xác nhận hay kiểm chứng; Bác sĩ, Điều dưỡng xem, sửa hoặc bổ sung khi thấy sai, và ghi khi gia đình báo thay đổi sau tiếp nhận. Hồ sơ không có bước xác nhận: lưu là dùng được, sửa trực tiếp, mỗi lần sửa ghi nhật ký; hồ sơ đã được xác nhận trước 2026-11-30 giữ nguyên, chỉ sửa bằng đính chính. Hành chính không loại trừ mục, chỉ xem hồ sơ và các mục do chính mình ghi khi người cao tuổi còn Đang tiếp nhận; không xem chỉ số đo hay dữ liệu sức khỏe khác (19.3). Hồ sơ sức khỏe ban đầu không là điều kiện của Hoàn tất tiếp nhận, không có cảnh báo, nhắc (BR-M01-17).

**Nguyện vọng cuối đời.** "Thông tin chăm sóc cuối đời" ở trên được ghi thành **phiếu khảo sát nguyện vọng**, thực hiện khi tiếp nhận. Phiếu hỏi: khi người cao tuổi nguy kịch, gia đình muốn (a) chuyển bệnh viện điều trị tích cực, (b) đưa về nhà, hoặc (c) ở lại viện chăm sóc giảm nhẹ; kèm người cần liên hệ trước khi thực hiện và ghi chú. Phiếu còn ghi: người trả lời (người cao tuổi hoặc người đại diện) và quan hệ; thời điểm; người ghi nhận; bản ký được scan.

- Nguyện vọng là dữ liệu nhóm 2, có phiên bản. Mỗi người cao tuổi có tối đa một phiên bản Hiệu lực (DBR-34). Phiên bản mới thay phiên bản cũ; phiên bản cũ vẫn tra cứu được.
- Được đổi bất kỳ lúc nào theo yêu cầu của người cao tuổi hoặc người đại diện, và khi xác nhận lại lúc nguy kịch (BR-M05-16).
- **Người ghi (Q-217, Q-412, sửa theo Q-468):** Bác sĩ hoặc Điều dưỡng ghi phiếu cùng hồ sơ sức khỏe ban đầu; khi người cao tuổi còn Đang tiếp nhận, Hành chính cũng được ghi phiếu theo lời người cao tuổi hoặc gia đình (ghi nguồn, BR-M01-14), kèm bản ký được scan (Q-216). Phiếu được ghi là phiên bản Hiệu lực ngay, không có bản Nháp chờ kiểm chứng (DBR-34). Chưa có phiếu không chặn Hoàn tất tiếp nhận; hệ thống cảnh báo khi Hoàn tất tiếp nhận và nhắc mỗi \[1 ngày\] (CFG-M01-06) tới khi có phiếu, như bản đồng ý (5.1). Hành chính chỉ xem phiếu do chính mình ghi khi người cao tuổi còn Đang tiếp nhận (BR-M01-18).
- **Ngày xem lại nhận định (Q-360):** *(Bỏ theo Q-468)* Phiếu nguyện vọng không ghi nhận định khả năng tự quyết nên không có ngày xem lại.
- **Mẫu và chữ ký (Q-216):** Phiếu theo mẫu do viện ban hành, bắt buộc có bản ký được scan. Người cao tuổi tự quyết được thì tự ký. Không tự quyết được thì người đại diện của người bệnh (2.4) ký (Q-348). Khi ý kiến của người cao tuổi (tự quyết được) và gia đình khác nhau, phiếu ghi theo ý người cao tuổi; ý kiến của gia đình được ghi thành mục ghi chú riêng có nguồn (BR-M01-14). Phiếu ghi người trả lời và quan hệ; hệ thống không ghi nhận định người cao tuổi có tự quyết được hay không (Q-468).

**Nguyện vọng khi điều trị (Q-384).** Ngoài nguyện vọng cuối đời (chỉ cho lúc nguy kịch), hồ sơ sức khỏe có **phiếu nguyện vọng khi điều trị**, dùng khi người cao tuổi ốm cần đi khám hoặc chuyển viện mà chưa nguy kịch: bệnh viện ưu tiên, nơi đăng ký khám chữa bệnh bảo hiểm y tế ban đầu, có cần hỏi gia đình trước khi chuyển không, người cần báo, người đi kèm. Phiếu hiện ở lệnh Chuyển viện và in vào phiếu tóm tắt chuyển viện; người thực hiện lệnh tự chọn nơi chuyển, hệ thống không tự chọn (Q-306). Khi cấp cứu, viện đưa tới cơ sở gần nhất hoặc nơi cấp cứu 115 chỉ định, không theo nguyện vọng (BR-M01-16). Hành chính được ghi phiếu này khi người cao tuổi còn Đang tiếp nhận, như phiếu nguyện vọng cuối đời: phiếu có hiệu lực ngay (Q-468, BR-M01-18).

Các quy tắc chi tiết của mục này mang mã BR-M01-11 → BR-M01-12, BR-M01-16 → BR-M01-18 (5.7).

### 5.3. Đánh giá đầu vào

Khi tiếp nhận, bác sĩ thực hiện đánh giá với sự hỗ trợ của điều dưỡng khi cần. Đánh giá nhằm xác định: mức độ chăm sóc + nhu cầu dịch vụ + nhu cầu chăm sóc. Loại hình lưu trú do gia đình lựa chọn và được xác định trong hợp đồng (6.3). Đánh giá đầu vào làm trước khi lập hợp đồng: hợp đồng chỉ lập được khi đã có lần đánh giá Đã xác nhận, và mức của hợp đồng là mức Bác sĩ đã chọn (Q-470, BR-M02-22). Mức độ chăm sóc là một trong ba mức ở mục 4; nhu cầu chăm sóc chọn từ danh mục nhu cầu chăm sóc ở mục 4, có thể nhiều giá trị.

Kết quả đánh giá: được ghi nhận; có người thực hiện; có thời gian; có kết quả/phân loại; được lưu lịch sử; được sử dụng làm cơ sở lập kế hoạch chăm sóc.

**Cách đánh giá.** Hệ thống **không** dùng thang điểm chuẩn (Barthel, MMSE, Morse, Braden), không có bảng quy đổi, không tự đề xuất mức chăm sóc hay hoạt động chăm sóc, và không gắn cờ nguy cơ. Bác sĩ đánh giá như sau:

- Xem kết quả đo ban đầu: hồ sơ sức khỏe ban đầu (5.2) và các chỉ số đo khi tiếp nhận (10.1).
- Ghi **nhận xét đánh giá** bằng văn bản: tình trạng chung, khả năng vận động, tự chăm sóc, nhận thức, các nguy cơ cần lưu ý (ví dụ ngã, loét, đi lạc) và lưu ý chăm sóc.
- Chọn **mức chăm sóc** (mục 4) và **nhu cầu chăm sóc** nếu có. Với đánh giá đầu vào, phiếu hiện mức gia đình chọn (mức dự kiến của lượt đăng ký) và danh sách việc của từng mức (Q-469) để Bác sĩ cân nhắc; hệ thống không chọn sẵn mức (Q-307, Q-468). Mức khác mong muốn của gia đình thì Bác sĩ trao đổi với gia đình (ngoài hệ thống, ghi được vào nhận xét) trước khi xác nhận (Q-470).

Kế hoạch chăm sóc (8.1) được lập tay từ nhận xét này; hệ thống không chép sẵn hoạt động nào. Nhận xét được hiện trên hồ sơ cho các vai trò được xem kết quả đánh giá (19.3).

**Thông tin tự khai cho đánh giá đầu vào (Q-412).** *(Bỏ theo Q-468)* Phiếu đánh giá đầu vào không có phần "Gia đình khai": điều gia đình khai về sức khỏe, vận động, tự chăm sóc, nhận thức ghi ở hồ sơ sức khỏe ban đầu (5.2), Bác sĩ xem ở phần tham khảo của phiếu. Hành chính không lập, không xem phiếu đánh giá; chỉ xem mức chăm sóc (19.3).

Các quy tắc chi tiết của mục này mang mã BR-M01-13, BR-M01-18 (5.7).

### 5.4. Đánh giá lại

Đánh giá lại: theo định kỳ; sau sự cố; sau khi điều trị tại bệnh viện; khi tình trạng thay đổi đáng kể; khi có yêu cầu chuyên môn.

Nếu kết quả đánh giá làm thay đổi mức độ chăm sóc thì phải cập nhật kế hoạch chăm sóc và xem xét thay đổi lưu trú/dịch vụ nếu cần. Kết quả chỉ đổi nhu cầu chăm sóc (mức giữ nguyên) cũng được báo cho điều dưỡng phụ trách để xem xét kế hoạch chăm sóc (BR-M04-20), nhưng không cần yêu cầu thay đổi lưu trú.

### 5.5. Trạng thái người cao tuổi

| Trạng thái             | Có thể chuyển sang                                                                   |
| ---------------------- | ------------------------------------------------------------------------------------ |
| Đang tiếp nhận         | Đang lưu trú / Hủy tiếp nhận                                                         |
| Đang lưu trú           | Tạm vắng / Hoạt động bên ngoài / Điều trị tại bệnh viện / Kết thúc lưu trú / Qua đời |
| Tạm vắng               | Đang lưu trú / Điều trị tại bệnh viện / Kết thúc lưu trú / Qua đời                   |
| Hoạt động bên ngoài    | Đang lưu trú / Điều trị tại bệnh viện / Qua đời                                      |
| Điều trị tại bệnh viện | Đang lưu trú / Kết thúc lưu trú / Qua đời                                            |
| Kết thúc lưu trú       | Trạng thái cuối                                                                      |
| Qua đời                | Trạng thái cuối                                                                      |
| Hủy tiếp nhận          | Trạng thái cuối                                                                      |

Ghi chú về bảng:

- Sự cố không phải trạng thái. Khi người cao tuổi không trở về đúng kế hoạch, trạng thái giữ nguyên, hệ thống tạo cảnh báo Khẩn cấp và nhân viên ghi nhận sự cố (BR-M04-17, Q-307); trạng thái sau đó chuyển theo kết quả xử lý.
- "Tạm vắng → Qua đời" áp cho trường hợp mất tại nhà.
- Điều trị tại bệnh viện là trạng thái riêng, không phải một lý do tạm vắng (xem 6.7).

```mermaid
stateDiagram-v2
    [*] --> DangTiepNhan
    DangTiepNhan --> DangLuuTru
    DangTiepNhan --> HuyTiepNhan
    DangLuuTru --> TamVang
    DangLuuTru --> HoatDongNgoai
    DangLuuTru --> BenhVien
    DangLuuTru --> KetThuc
    DangLuuTru --> QuaDoi
    TamVang --> DangLuuTru
    TamVang --> BenhVien
    TamVang --> KetThuc
    TamVang --> QuaDoi
    HoatDongNgoai --> DangLuuTru
    HoatDongNgoai --> BenhVien
    HoatDongNgoai --> QuaDoi
    BenhVien --> DangLuuTru
    BenhVien --> KetThuc
    BenhVien --> QuaDoi
    KetThuc --> [*]
    QuaDoi --> [*]
    HuyTiepNhan --> [*]
```

Sơ đồ trên thể hiện cùng bảng chuyển trạng thái; hồ sơ ở trạng thái cuối chuyển sang chỉ đọc nhưng vẫn tra cứu được.

### 5.6. Điều kiện và tác động khi chuyển trạng thái

| Chuyển                                | Điều kiện (chặn nếu không đạt)                                                                                                                                                                                                                           | Hệ thống tự động                                                                                                                                                                   |
| ------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Đang tiếp nhận → Đang lưu trú         | Đánh giá đầu vào hoàn tất và lần đánh giá gần nhất chưa quá \[90 ngày\] (CFG-M01-02); hợp đồng có hiệu lực và thời điểm tiếp nhận không sớm hơn ngày bắt đầu hợp đồng (Q-22); mức chăm sóc của hợp đồng trùng mức chăm sóc hiện hành (BR-M02-22); đặt cọc đạt (6.5); nội trú đã có giường; có đúng một người liên hệ chính và ít nhất một người đại diện có quan hệ Hiệu lực (DBR-02, Q-343). Hồ sơ cơ bản đầy đủ được bảo đảm bởi các trường bắt buộc khi lập hồ sơ (5.1); khả năng đáp ứng được kiểm qua mức chăm sóc và phòng phù hợp (BR-M03-01). Hồ sơ sức khỏe ban đầu không là điều kiện; không còn bước xác nhận, kiểm chứng (5.2, Q-468). Bản đồng ý không chặn (5.1)       | Lịch cá nhân, lịch thuốc và suất ăn được tính từ ngày hiệu lực (Q-306)                                                                                                                            |
| Đang lưu trú → Tạm vắng               | Người đón thuộc danh sách được phép đón (14.3)                                                                                                                                                                                                           | Hủy công việc và suất ăn trong thời gian vắng; liều thuốc chuyển "Mang theo" hoặc "Tạm dừng"; giường chuyển Giữ chỗ hoặc Trống theo chính sách; áp chính sách phí vắng (BR-M02-06) |
| Đang lưu trú → Hoạt động bên ngoài    | Điểm danh rời viện của chuyến đi (8.9); do trưởng đoàn hoặc trưởng tầng thay, chỉ từ Đang lưu trú; ngược lại khi điểm danh về                                                                                                    | Hủy công việc Chưa đến hạn trong khoảng thời gian đi theo BR-M04-04 (không "tạm dừng"); khi trở về, Người phụ trách ca lập lại công việc (BR-M04-01); liều thuốc chuyển "Mang theo"            |
| → Điều trị tại bệnh viện              | Có sự cố hoặc chỉ định chuyển viện                                                                                                                                                                                                                       | Như Tạm vắng; thông báo người liên hệ chính                                                                                                                                        |
| Điều trị tại bệnh viện → Đang lưu trú | —                                                                                                                                                                                                                                                        | Tạm dừng mọi đơn thuốc cũ (đơn Quan trọng có trong giấy ra viện: Tiếp tục tạm, BR-M07-28); báo cần lập phiếu đối chiếu thuốc (BR-M07-09) và cần đánh giá lại (BR-M01-02); đính kèm được giấy ra viện, đơn thuốc (BR-M05-32); sự cố đã chuyển viện nhận diễn biến hệ thống "Đã về viện" và người xử lý sự cố được báo (Q-463) |
| → Kết thúc lưu trú                    | Không còn đồ gửi ở Đang giữ, Đang được sử dụng hoặc Hư hỏng (BR-M12-03, Q-148); không còn thuốc gửi đang giữ; chi phí kỳ cuối đã chốt theo trình tự 6.8 (Q-21); không còn cảnh báo/sự cố mở — trừ khi quản lý duyệt ngoại lệ; đã bàn giao người cao tuổi. Số dư và tiền cọc đã quyết toán (15.9), được quản lý duyệt ngoại lệ | Hủy mọi lịch tương lai; giải phóng giường; khóa tài khoản người thân sau \[30 ngày\] (CFG-M01-04)                                                                                               |
| → Qua đời                             | Có người xác nhận: bác sĩ khi mất tại viện; khi mất ngoài viện, bác sĩ hoặc hành chính kèm giấy tờ bằng chứng do cơ sở y tế hoặc cơ quan có thẩm quyền cấp (giấy báo tử, giấy chứng tử), là xác nhận chuyên môn về tử vong (Q-342)                                                                                                                                            | Như Kết thúc lưu trú; thông báo người liên hệ chính; hồ sơ chỉ đọc                                                                                                                 |
| Đang tiếp nhận → Hủy tiếp nhận        | Có lý do                                                                                                                                                                                                                                                 | Hủy giữ chỗ giường nếu có; đóng hồ sơ chờ liên quan                                                                                                                                |

### 5.7. Quy tắc nghiệp vụ Module 01

- **BR-M01-01:** Tạm vắng quá thời gian dự kiến trở lại \[2 giờ\] mà chưa điểm danh về thì hệ thống cảnh báo trưởng tầng và hành chính.
- **BR-M01-02:** Hệ thống báo Bác sĩ trực theo phân công ca (không có thì mọi Bác sĩ) cần đánh giá lại khi: đến hạn định kỳ \[90 ngày\]; sau sự cố ngã hoặc sự cố mức trung bình trở lên; khi trở về từ bệnh viện. Hệ thống không tạo yêu cầu đánh giá lại (Q-307). Quá \[48 giờ\] kể từ lúc báo mà chưa có lần đánh giá lại được xác nhận thì cảnh báo bác sĩ.
- **BR-M01-03:** Nếu kết quả đánh giá lại ra mức chăm sóc khác mức hiện tại, Hành chính được báo để lập yêu cầu thay đổi lưu trú đổi mức chăm sóc (6.6); chưa có yêu cầu thì hệ thống nhắc Hành chính mỗi \[1 ngày\] (CFG-M03-02) (Q-306), kể cả sau khi yêu cầu trước bị Từ chối, tới khi có yêu cầu mới hoặc lần đánh giá lại mới (Q-318). Kế hoạch chăm sóc cũ vẫn áp dụng đến ngày hiệu lực của thay đổi. Nếu đang có yêu cầu đổi mức chăm sóc chưa áp dụng, yêu cầu cũ chuyển "Được thay thế" (6.6). Nếu phòng hiện tại không cho phép mức mới, việc duyệt và áp dụng không bị chặn; hệ thống cảnh báo trên yêu cầu và nhắc trưởng tầng, hành chính chuyển giường mỗi \[1 ngày\] (CFG-M03-02) tới khi xong (Q-19). Điều dưỡng phụ trách được báo xem xét kế hoạch ngay khi lần đánh giá lại được xác nhận; kế hoạch có thể đổi trước khi phụ lục đổi mức được áp dụng (Q-423).
- **BR-M01-04:** Hệ thống chỉ cho phép các chuyển trạng thái có trong bảng 5.5; mọi chuyển trạng thái được ghi lịch sử kèm người thực hiện, thời điểm và lý do.
- **BR-M01-05:** Hồ sơ ở trạng thái cuối chỉ được xem; mọi thao tác thay đổi bị chặn. Ngoại lệ: (1) "Rút lại đồng ý" do hành chính thực hiện, có lý do và bằng chứng — quyền của chủ thể dữ liệu; (2) đính chính bản ghi đã xác nhận, chỉ có hiệu lực khi quản lý viện duyệt; (3) hoàn thành danh sách việc sau qua đời và các việc kết thúc trên đối tượng của module khác (đồ gửi, thuốc gửi, chi phí, sự cố); (4) thao tác tự động của hệ thống về lưu giữ và khóa tài khoản người thân.

- **BR-M01-06:** Không có thao tác "sửa trạng thái". Mỗi chuyển trạng thái là một lệnh nghiệp vụ riêng: Hoàn tất tiếp nhận, Hủy tiếp nhận, Cho tạm vắng, Ghi nhận trở về, Chuyển viện, Kết thúc lưu trú, Ghi nhận qua đời; mỗi lệnh kiểm tra điều kiện ở 5.6. Hai chuyển "Đang lưu trú → Hoạt động bên ngoài" và "Hoạt động bên ngoài → Đang lưu trú" do hệ thống thực hiện khi trưởng đoàn điểm danh rời viện và điểm danh về của chuyến đi (8.9). Cho tạm vắng và Ghi nhận trở về do hành chính hoặc trưởng tầng thực hiện trực tiếp, không qua duyệt. Chuyển viện do Điều dưỡng hoặc Bác sĩ thực hiện, kể cả khi chuyển viện từ một sự cố khẩn cấp: chính người đó thực hiện lệnh Chuyển viện từ sự cố, hệ thống không thực hiện thay (BR-M05-14, Q-307, Q-345).
- **BR-M01-07:** Dị ứng và bệnh nền không được xóa; chỉ bác sĩ hoặc điều dưỡng được chuyển một mục sang Đã loại trừ, bắt buộc có lý do. Khi thêm dị ứng mới, hệ thống kiểm tra lại toàn bộ đơn thuốc đang hiệu lực (BR-M07-06) và chế độ ăn, thực đơn đang phân bổ (BR-M08-02), tạo cảnh báo nếu có xung đột.
- **BR-M01-08:** Người thân chỉ xem được thông tin sức khỏe khi có bản đồng ý còn hiệu lực bao gồm người đó. Khi đồng ý bị rút lại, quyền xem sức khỏe tương ứng ở cổng người thân tự động bị tắt (liên kết 14.1). Căn cứ pháp lý: Phụ lục 29.

- **BR-M01-09:** Lần đánh giá (đầu vào hoặc đánh giá lại) gồm nhận xét đánh giá và mức chăm sóc do Bác sĩ ghi, sau khi xem hồ sơ sức khỏe ban đầu và chỉ số đo (5.3). Bác sĩ hoặc Điều dưỡng lập bản nháp; chỉ Bác sĩ xác nhận. Không xác nhận được khi thiếu nhận xét hoặc mức chăm sóc. Bác sĩ chọn đúng một mức chăm sóc và không, một hoặc nhiều nhu cầu chăm sóc (mục 4); chỉ việc đổi mức chăm sóc mới tạo yêu cầu thay đổi lưu trú (BR-M01-03), đổi nhu cầu thì không. Với đánh giá đầu vào, mức Bác sĩ chọn là mức chăm sóc hiện hành; nếu khác mức của hợp đồng đang có thì Hành chính được báo (BR-M02-22). Hệ thống không đề xuất mức chăm sóc, không chép hoạt động mẫu vào kế hoạch chăm sóc. Lần đánh giá đã xác nhận chỉ sửa bằng đính chính.
- **BR-M01-10:** Hệ thống không có cờ nguy cơ. Phần "lưu ý chăm sóc" trong nhận xét của lần đánh giá Đã xác nhận gần nhất hiện trên thẻ người cao tuổi trong checklist và trên thẻ thông tin khẩn cấp (9.5).
- **BR-M01-11:** Mức độ dị ứng và nguồn thông tin của mỗi mục dị ứng, bệnh nền, tiền sử bệnh chọn từ danh mục cấu hình được (nhóm 1); giá trị khởi tạo: mức độ Nhẹ / Trung bình / Nặng; nguồn thông tin Người cao tuổi / Người thân / Hồ sơ y tế kèm theo / Bác sĩ khám.
- **BR-M01-12:** Khi việc kiểm tra dị ứng với đơn thuốc (11.1) hoặc thực đơn (12.1) chưa chạy được, mục dị ứng vẫn được lưu và mang dấu "chờ kiểm tra"; hệ thống thử lại tới khi cả hai kiểm tra chạy xong rồi gỡ dấu; trong lúc đó mục vẫn hiện trên hồ sơ và thẻ thông tin khẩn cấp.
- **BR-M01-13:** Mỗi người cao tuổi có tối đa một lần đánh giá ở Nháp. Người tạo bản nháp hoặc Bác sĩ "Hủy nháp" được, kèm lý do; bản nháp chuyển Đã hủy, vẫn lưu và không sửa được.
- **BR-M01-14:** Mỗi mục thông tin về mong muốn, sở thích (8.10), thói quen sinh hoạt, lựa chọn có rủi ro (8.1) và lưu ý chăm sóc do nhân viên ghi có nguồn: người cao tuổi; một người thân có quan hệ Hiệu lực; hoặc nhân viên quan sát; kèm người ghi và thời điểm ghi. Khi người cao tuổi và người thân nói khác nhau, mỗi ý kiến là một mục riêng. Mục đã ghi không sửa nội dung; thay đổi bằng mục mới, mục cũ vẫn tra cứu được (Q-347). Thói quen sinh hoạt được ghi bằng mục sở thích (8.10), danh mục nhóm sở thích có thể có nhóm thói quen (Q-363).
- **BR-M01-15:** Quyết định liên quan đến người cao tuổi chia ba tầng (Q-348). (1) Hành vi pháp lý mà người cao tuổi là một bên: giao dịch về tiền, tài sản, ủy quyền của chính người cao tuổi, và bản đồng ý xử lý dữ liệu cá nhân (5.1). Hợp đồng lưu trú do người thân ký với tư cách một bên (6.3; Luật Người cao tuổi 2009 Điều 11) không thuộc tầng này. Người cao tuổi tự thực hiện; người đại diện theo pháp luật (2.4) chỉ thực hiện thay khi Tòa án đã tuyên người cao tuổi mất năng lực hành vi dân sự hoặc có khó khăn trong nhận thức, làm chủ hành vi, có quyết định của Tòa án làm bằng chứng (Bộ luật Dân sự 2015 Điều 22, 23, 136; Luật Bảo vệ dữ liệu cá nhân Điều 24). Viện, Bác sĩ, gia đình không tự xác định thay. (2) Quyết định y tế trong phạm vi khám, chữa bệnh được cấp phép của cơ sở (10.4), nguyện vọng cuối đời (5.2) và thỏa thuận lựa chọn có rủi ro (8.1): người cao tuổi quyết định; khi không tự quyết được thì theo văn bản nguyện vọng đã có trước, không có thì người đại diện của người bệnh (2.4), không có thì Bác sĩ quyết định theo BR-M05-16 (Luật Khám bệnh, chữa bệnh 2023 Điều 8, 15). Với thỏa thuận lựa chọn có rủi ro (8.1), Bác sĩ ghi nhận người cao tuổi có tự quyết được quyết định đó không, gắn với chính quyết định, kèm thời điểm, cách đã hỗ trợ người cao tuổi hiểu thông tin và ngày xem lại; phiếu nguyện vọng không ghi nhận định này, chỉ ghi người trả lời và bản ký (Q-468). (3) Đời sống và chăm sóc hằng ngày, gồm khách thăm và người được phép đón (14.1): người cao tuổi tự quyết; hệ thống không ghi nhận định năng lực cho tầng này. Người cao tuổi không tự ký được bản đồng ý mà chưa có quyết định của Tòa án: không ai ký thay; người thân không xem được thông tin sức khỏe (Q-355).
- **BR-M01-17 (Q-400, sửa theo Q-468):** Hành chính được lập, sửa hồ sơ sức khỏe ban đầu và thêm mục dị ứng, bệnh nền, tiền sử bệnh (tự khai của gia đình) khi người cao tuổi Đang tiếp nhận. Thông tin có hiệu lực ngay, không cần Bác sĩ xác nhận hay kiểm chứng, không có cảnh báo, nhắc. Hồ sơ sức khỏe ban đầu không có bước xác nhận: Hành chính (khi Đang tiếp nhận), Bác sĩ, Điều dưỡng sửa trực tiếp, mỗi lần sửa ghi nhật ký; hồ sơ đã xác nhận trước 2026-11-30 chỉ sửa bằng đính chính. Hành chính không loại trừ mục (BR-M01-07), không xem dữ liệu sức khỏe ngoài phần mình ghi (Phụ lục 27, chú thích ⁵⁰).
- **BR-M01-18 (Q-412, sửa theo Q-468):** Khi người cao tuổi còn Đang tiếp nhận, Hành chính được ghi phiếu nguyện vọng cuối đời và phiếu nguyện vọng khi điều trị theo lời người cao tuổi hoặc gia đình, ghi nguồn theo BR-M01-14, kèm bản ký theo Q-216; phiếu là phiên bản Hiệu lực ngay và thay phiên bản Hiệu lực trước (nếu có). Hành chính không lập, không xem phiếu đánh giá đầu vào. Hành chính chỉ xem phiếu do chính mình ghi khi người cao tuổi còn Đang tiếp nhận; hồ sơ rời trạng thái Đang tiếp nhận thì không còn xem. Bản Nháp tự khai còn lại từ trước 2026-11-30 do Bác sĩ hoặc Điều dưỡng kiểm chứng hoặc Hủy nháp kèm lý do; còn Nháp thì không ghi thẳng phiên bản mới; không có cảnh báo, nhắc cho bản Nháp.
- **BR-M01-16 (Q-384):** Bác sĩ hoặc Điều dưỡng ghi phiếu nguyện vọng khi điều trị cùng hồ sơ sức khỏe ban đầu, gồm: một hoặc hai bệnh viện ưu tiên (tên, địa chỉ); nơi đăng ký khám chữa bệnh bảo hiểm y tế ban đầu, số thẻ, hạn thẻ (nếu có); có cần hỏi gia đình trước khi chuyển viện không khẩn cấp (Có / Không, viện tự quyết rồi báo sau); người cần báo (chọn từ người thân có quan hệ Hiệu lực); người đi kèm khi chuyển (Gia đình / Viện cử nhân viên / Tùy tình huống); ghi chú; người trả lời và nguồn ý kiến (như phiếu nguyện vọng cuối đời; ý kiến người cao tuổi tự quyết được thắng ý kiến gia đình, BR-M01-14); bản ký không bắt buộc. Phiếu có phiên bản, mỗi người tối đa một phiên bản Hiệu lực (DBR-39), đổi được bất kỳ lúc nào. Chưa có phiếu không chặn Hoàn tất tiếp nhận; hệ thống chỉ cảnh báo lúc Hoàn tất tiếp nhận, không nhắc định kỳ. Phiếu là thông tin sức khỏe, quyền xem và ghi theo dòng "Dị ứng, bệnh nền" của Phụ lục 27; Hành chính chỉ thấy "đã có phiếu", trừ bản Nháp tự khai do chính mình ghi khi người cao tuổi còn Đang tiếp nhận (BR-M01-18). Nguyện vọng không ràng buộc khi cấp cứu; khi "cần hỏi trước" mà không liên lạc được người cần báo trong thời gian cho phép của tình trạng bệnh thì người thực hiện lệnh Chuyển viện tự quyết và ghi lý do.

## 6. Module 02 – Tiếp nhận và lưu trú

### 6.1. Đăng ký tiếp nhận

Quy trình: Đăng ký (mức chăm sóc dự kiến theo mong muốn của gia đình) → Thu thập thông tin → Đánh giá đầu vào (Bác sĩ chọn mức) → Phân bổ giường → Lập hợp đồng (gia đình chọn loại lưu trú, dịch vụ; mức chăm sóc theo đánh giá) → Đặt cọc → Kiểm tra điều kiện → Tiếp nhận. Hợp đồng chỉ lập được sau khi có đánh giá đầu vào Đã xác nhận (Q-470).

**Ý kiến của người cao tuổi về việc vào ở (Q-356).** Lượt đăng ký ghi ý kiến của chính người cao tuổi về việc vào ở tại viện: Đồng ý / Không đồng ý / Không bày tỏ được, kèm nguồn (BR-M01-14), người ghi, thời điểm và ghi chú; ý kiến đổi thì ghi mục mới, mục cũ vẫn tra cứu được. Ý kiến này không là điều kiện của Hoàn tất tiếp nhận. Khi Hoàn tất tiếp nhận mà chưa ghi ý kiến, hệ thống cảnh báo người thực hiện; khi ý kiến hiện hành là "Không đồng ý", lệnh Hoàn tất tiếp nhận bắt buộc lý do; đó là lý do của lệnh chuyển trạng thái (5.6), được nhập sau khi hệ thống hiển thị ý kiến "Không đồng ý", không có trường lý do riêng (Q-361). Căn cứ: quyền quyết định nơi sống của người cao tuổi (Luật Người cao tuổi 2009 Điều 3); hợp đồng vẫn do người thân ký (6.3).

### 6.2. Danh sách chờ

Khi chưa thể tiếp nhận: tạo hồ sơ chờ; ghi ngày đăng ký; nhu cầu; loại lưu trú; mức chăm sóc; mức ưu tiên; trạng thái.

Khi có khả năng tiếp nhận, Hành chính tìm người phù hợp bằng cách lọc và sắp danh sách chờ theo: mức ưu tiên; ngày đăng ký; loại lưu trú; mức chăm sóc; điều kiện phòng/giường.

Trạng thái hồ sơ chờ: Đang chờ → Đã liên hệ (đang giữ chỗ tạm) → Đã tiếp nhận / Từ chối / Hết hạn giữ chỗ (quay lại Đang chờ) / Hủy chờ.

- Gia đình từ chối giường được giữ chỗ nhưng vẫn muốn chờ: hồ sơ quay lại Đang chờ, giữ nguyên ngày đăng ký và dấu ưu tiên; Hành chính chọn người tiếp theo.
- **Từ chối** (gia đình không tiếp tục chờ) và **Hủy chờ** là trạng thái cuối, và kéo theo Hủy tiếp nhận hồ sơ người cao tuổi với cùng lý do, trong cùng một lần thực hiện.
- Hồ sơ chờ chuyển **Đã tiếp nhận** khi người đó được phân bổ giường, không đợi Hoàn tất tiếp nhận.
- Mỗi hồ sơ chờ giữ tối đa một giường tại một thời điểm; chọn người không đứng đầu danh sách phù hợp (BR-M02-01) thì bắt buộc lý do.

**Đánh dấu ưu tiên (sửa theo Q-394).** Hệ thống không tính điểm. Hành chính đánh dấu hoặc gỡ dấu "Ưu tiên" cho hồ sơ chờ, bắt buộc lý do (từng lưu trú tại viện, sống một mình, vừa ra viện…); mỗi lần đánh dấu, gỡ dấu được ghi nhật ký để Quản lý viện xem lại.

### 6.3. Hợp đồng lưu trú

Hợp đồng xác định: loại lưu trú; thời hạn; mức chăm sóc; dịch vụ; phòng/giường nếu có; người đại diện; chính sách chi phí; điều kiện đặt cọc; chính sách giữ giường; chính sách khi tạm vắng; điều kiện chấm dứt. Loại lưu trú và dịch vụ do Hành chính chọn theo thỏa thuận với gia đình khi lập hợp đồng; mức chăm sóc của hợp đồng là mức chăm sóc hiện hành từ đánh giá đầu vào Đã xác nhận, Hành chính không chọn (Q-470, BR-M02-22). Khoản cần đặt cọc do hệ thống tính (6.5, Q-471).

Trạng thái hợp đồng: Nháp → Chờ ký → Hiệu lực → Kết thúc / Chấm dứt. Hợp đồng chỉ sửa được ở trạng thái Nháp. Từ khi Hiệu lực, hợp đồng bị khóa; mọi thay đổi đi qua yêu cầu thay đổi (6.6) và trở thành phụ lục gắn với hợp đồng gốc, có ngày hiệu lực riêng.

Chi tiết vòng đời hợp đồng:

- Chờ ký có thể **Trả về nháp** (có lý do) để sửa. Hợp đồng Nháp hoặc Chờ ký có thể chuyển **Đã hủy** (có lý do; tự động khi người cao tuổi Hủy tiếp nhận).
- **Ghi nhận đã ký** bắt buộc ngày ký, người đại diện đã ký và bản scan. Với nội trú, chỉ ghi nhận đã ký được khi người cao tuổi đã có phân bổ giường (kể cả phân bổ trước cho ngày vào) bắt đầu không muộn hơn ngày bắt đầu hợp đồng (Q-28).
- **Kết thúc**: lưu trú kết thúc tại hoặc sau ngày kết thúc hợp đồng. **Chấm dứt**: lưu trú kết thúc trước hạn, người cao tuổi qua đời, hoặc Hủy tiếp nhận sau khi hợp đồng đã Hiệu lực; lưu lý do chấm dứt.
- **Điều khoản khác chuẩn** (giá khác phiên bản đơn giá hiện hành) phải được quản lý viện duyệt trước khi gửi ký; hợp đồng khớp chuẩn gửi ký trực tiếp (Q-23).
- **Kỳ tính phí lưu trú** (Q-462): nội trú dài hạn tính giá tháng; nội trú ngắn ngày giá tháng hoặc giá ngày; bán trú giá tháng hoặc giá buổi. Hợp đồng bán trú đăng ký dịch vụ "buổi bán trú" có kỳ tính trùng kỳ tính phí của hợp đồng. Phí lưu trú của nội trú theo loại phòng và kỳ tính: hợp đồng giá ngày dùng phí lưu trú giá ngày của loại phòng.
- **Đơn giá**: khi Hiệu lực, hợp đồng ghi lại đơn giá của mọi khoản trong hợp đồng; bảng giá mới chỉ áp cho hợp đồng ký sau đó; muốn đổi giá cho hợp đồng đang hiệu lực phải lập phụ lục (Q-25).
- **Mốc tính phí**: phí lưu trú nội trú tính từ ngày bắt đầu hợp đồng, kể cả khi người cao tuổi vào ở muộn hơn; không được tiếp nhận sớm hơn ngày bắt đầu hợp đồng, muốn vào sớm phải có phụ lục đổi ngày (Q-22). Nếu Hủy tiếp nhận sau ngày bắt đầu hợp đồng, phí tới hết ngày hủy được giữ; miễn giảm chỉ qua khoản điều chỉnh có duyệt (Q-27).
- Gia hạn hợp đồng (dài hạn hoặc ngắn ngày) được thực hiện bằng yêu cầu thay đổi thời gian thành phụ lục.

### 6.4. Dịch vụ và đơn giá

Dịch vụ có thể gồm: chăm sóc; phụ phí chăm sóc; phục hồi; hoạt động; đưa đi khám; dịch vụ khác. Viện không khám chữa bệnh nên không có dịch vụ tiêm, truyền, thủ thuật y tế (Q-461, Q-464).

**Phí chăm sóc theo mức đã gồm (Q-464):** hỗ trợ vệ sinh cá nhân, tắm rửa; hỗ trợ ăn, đút ăn; ăn 4 bữa mỗi ngày theo chế độ ăn (Module 08); giặt quần áo, ga gối; đo chỉ số hằng ngày theo lịch; xoa bóp, tập nhẹ và sinh hoạt chung theo lịch của viện. Hợp đồng và cổng người thân hiện danh sách này. Ngoài phần chung này, mỗi mức có danh sách việc theo cường độ (mục 4, Q-469).

**Phụ phí chăm sóc (Q-464):** loại dịch vụ tính theo tháng cho chăm sóc người yếu: nuôi ăn qua sonde, chăm sóc sonde tiểu, thay băng vết thương hoặc vết loét, chăm sóc mở khí quản, chăm sóc thở oxy và hút đàm (Quản lý viện lập trong danh mục, mỗi mức một dịch vụ). Đăng ký trong hợp đồng hoặc thêm, bớt qua phụ lục. Phí chăm sóc theo mức và phụ phí chăm sóc tính như phí lưu trú (15.2).

Mỗi dịch vụ có: tên; đơn vị tính; đơn giá; ngày hiệu lực; trạng thái; dịch vụ chăm sóc theo mức có thêm danh sách việc của mức (Q-469). Khi thay đổi giá phải tạo phiên bản đơn giá mới, không sửa lịch sử đã áp dụng.

**Dịch vụ chăm sóc theo mức.** Danh mục dịch vụ có dịch vụ "chăm sóc" riêng cho từng mức chăm sóc (Chăm sóc cơ bản, Chăm sóc thường xuyên, Chăm sóc đặc biệt; mục 4), mỗi dịch vụ có đơn giá theo phiên bản như trên. Hợp đồng đăng ký dịch vụ chăm sóc ứng với mức chăm sóc của hợp đồng (6.3); từ khi Hoàn tất tiếp nhận, mức này trùng mức chăm sóc hiện hành của người cao tuổi (BR-M02-22). Đổi mức chăm sóc thì phụ lục thay đổi lưu trú đổi luôn dịch vụ chăm sóc sang dịch vụ của mức mới (6.6, BR-M02-04). Nhu cầu chăm sóc không có giá; dịch vụ đi kèm như phục hồi được đăng ký riêng.

Danh mục có đơn giá gồm cả vật phẩm, thuốc nguồn viện, phí "buổi bán trú" (dùng cho buổi phát sinh ngoài lịch), phí "người thân ở lại" và suất ăn ngoài hợp đồng. Quản lý viện được tạo phiên bản đơn giá có ngày hiệu lực trong quá khứ, nhưng chỉ cho khoảng thời gian mục đó chưa có phiên bản nào (không chồng khoảng, DBR-08). Phiên bản đã có không bị sửa hay rút ngắn. Cách này dùng để bổ sung giá cho khoản chi phí "thiếu đơn giá" (15.3).

### 6.5. Đặt cọc

Hệ thống ghi nhận: khoản cần đặt cọc (hệ thống tính, Q-471); trạng thái đã/chưa đáp ứng; thời điểm xác nhận; người xác nhận; nguồn xác nhận.

**Khoản cần đặt cọc (Q-471).** Mọi hợp đồng đều đặt cọc. Khi lưu hợp đồng, hệ thống tính khoản cần đặt cọc = CFG-M02-19 tháng × phí cố định một tháng của hợp đồng (phí lưu trú hoặc buổi bán trú, phí chăm sóc theo mức, phụ phí chăm sóc; đơn giá tại ngày bắt đầu, hoặc đơn giá riêng của hợp đồng). Dòng giá tháng lấy đơn giá; dòng giá ngày lấy đơn giá × 30 (hợp đồng ngắn ngày dưới 30 ngày thì × số ngày của hợp đồng); dòng giá buổi lấy đơn giá × số buổi một tuần theo lịch đến × 4. Dịch vụ đi kèm không vào cọc. Hành chính không nhập, không sửa khoản cọc; thiếu đơn giá thì Gửi ký bị chặn. Phụ lục đổi các dòng này thì khoản cọc tính lại.

Việc thu tiền cọc được ghi trong hệ thống:

- **Kế toán** ghi nhận tiền cọc đã thu, bằng tiền mặt hoặc chuyển khoản. Chuyển khoản do Kế toán ghi nhận khi tiền về tài khoản của viện (15.9). Mỗi lần thu ghi: số tiền, phương thức, thời điểm, người thu, chứng từ.
- Đặt cọc chuyển "Đã đáp ứng" khi tổng tiền cọc đã thu không nhỏ hơn khoản cần đặt cọc của hợp đồng. Cọc chưa đủ thì Hoàn tất tiếp nhận vẫn bị chặn (5.6).
- Tiền cọc được theo dõi riêng, không cộng vào số dư. Khi kết thúc lưu trú, cọc được hoàn hoặc cấn trừ vào số dư âm (Q-219).
- Hệ thống không thực hiện thanh toán trực tuyến.

Sổ tiền cọc và trạng thái đặt cọc:

- Sổ tiền cọc (cùng sổ số dư và mã nộp tiền, 15.9) được mở khi hợp đồng đầu tiên chuyển **Chờ ký**, để Kế toán thu cọc lúc gia đình đến ký. Thu cọc có thể diễn ra trước khi hợp đồng Hiệu lực.
- Trạng thái đặt cọc là **dẫn xuất** từ sổ tiền cọc, không có lệnh "xác nhận đặt cọc": Chưa đáp ứng / Đã đáp ứng (trạng thái Không yêu cầu chỉ còn cho hợp đồng ghi không yêu cầu cọc trước Q-471, được coi là đạt). Trạng thái được tính lại khi sổ cọc hoặc khoản cần đặt cọc đổi (kể cả phụ lục đổi khoản cọc, điều chỉnh một lần thu). Sai sót sửa bằng giao dịch điều chỉnh có duyệt (BR-M11-10), không bằng đính chính. Trạng thái về Chưa đáp ứng khi người cao tuổi đã Đang lưu trú thì báo Quản lý viện, không đổi trạng thái lưu trú.
- Hợp đồng bị hủy trước khi Hiệu lực, hoặc Hủy tiếp nhận, mà còn tiền cọc: Kế toán được nhắc lập hoàn cọc (có Quản lý viện duyệt) mỗi \[1 ngày\] (CFG-M02-09) tới khi sổ cọc về 0. Hủy tiếp nhận không bị chặn vì cọc chưa hoàn. Hợp đồng Chờ ký được Trả về nháp thì tiền cọc giữ nguyên.
- Cấn trừ tiền cọc vào số dư chỉ làm được khi có hồ sơ kết thúc lưu trú đang chuẩn bị hoặc danh sách việc sau qua đời đang mở, và bảng kỳ cuối đã chốt; không vượt số dư cọc và không vượt phần còn nợ.

Việc chuyển sang trạng thái lưu trú chính thức phải tuân theo điều kiện của cơ sở/hợp đồng (xem 5.6).

### 6.6. Điều chỉnh hợp đồng (trước đây: Thay đổi lưu trú)

Tên hiển thị "Điều chỉnh hợp đồng" (Q-425, chủ dự án chốt 2026-11-21; trước đây gọi là "Thay đổi lưu trú"): yêu cầu gồm loại lưu trú, mức chăm sóc, dịch vụ, thời hạn, loại phòng (trước đây ghi "giường", Q-445), lịch đến, kết quả là phụ lục hợp đồng. Tên trong mã, API, mã loại yêu cầu (`M02.RESIDENCY_CHANGE`) giữ nguyên.

Có thể thay đổi: loại lưu trú (kèm kỳ tính phí hợp với loại mới, Q-462); mức chăm sóc; dịch vụ; thời gian; loại phòng (kèm giường trống thuộc loại phòng mới để giữ trước). Chuyển sang giường khác cùng loại phòng của hợp đồng không phải điều chỉnh hợp đồng: dùng Chuyển giường trực tiếp (7.4), không lập yêu cầu, không ký phụ lục (Q-445). Mọi yêu cầu thay đổi lưu trú đều phải được phê duyệt trước khi có hiệu lực (DBR-07): Quản lý viện duyệt mọi yêu cầu; riêng **thay đổi nhỏ** thì Hành chính cũng được duyệt (xem quy tắc "Người duyệt" bên dưới, Q-338). Chuyển giường trực tiếp theo 7.4 không phải thay đổi lưu trú.

Mọi thay đổi phải lưu: giá trị trước; giá trị sau; người yêu cầu; người duyệt; thời điểm; ngày hiệu lực; lý do.

Trạng thái yêu cầu thay đổi: Nháp → Chờ duyệt → Đã duyệt (chờ hiệu lực) → Đã áp dụng / Từ chối / Hủy; Chờ duyệt → Nháp (Trả về nháp, Q-419).

Vòng đời trên là vòng đời chung cho mọi yêu cầu phê duyệt của hệ thống, thêm các quy tắc:

- Thêm hai trạng thái kết thúc: **Áp dụng không thành** khi tới ngày hiệu lực mà điều kiện áp dụng không còn thỏa (không tạo tác động, báo người duyệt và người yêu cầu – Q-11); **Được thay thế** khi một đánh giá lại mới thay cho yêu cầu đổi mức chăm sóc chưa áp dụng.
- Người lập yêu cầu có quyền duyệt loại yêu cầu đó được tự duyệt, bắt buộc lý do, nhật ký đánh dấu "tự duyệt" (Q-10).
- Yêu cầu Chờ duyệt quá \[48 giờ\] (CFG-M15-05) thì nhắc người duyệt; quá \[96 giờ\] (CFG-M15-06) thì báo quản lý viện; không tự hủy.
- Yêu cầu duyệt muộn hơn ngày hiệu lực mong muốn thì tác động tính từ ngày duyệt; không tính lùi. Bộ lập lịch lỡ ngày hiệu lực thì áp dụng bù ở lần chạy kế tiếp.
- **Người duyệt (Q-338):** mọi thay đổi lưu trú đều phải được duyệt, vì mọi phụ lục phải gắn với một yêu cầu đã duyệt (DBR-07). Quản lý viện duyệt mọi yêu cầu. **Thay đổi nhỏ** là yêu cầu chỉ thuộc loại đổi dịch vụ (thêm/bớt) và mọi dịch vụ được thêm hoặc bớt đều thuộc gói của hợp đồng, nên đơn giá và khoản phí không đổi (ảnh hưởng chi phí bằng 0); thay đổi nhỏ do Hành chính hoặc Quản lý viện duyệt. Hệ thống xác định yêu cầu có là thay đổi nhỏ hay không khi gửi duyệt và kiểm tra lại khi duyệt; yêu cầu có bất kỳ thay đổi nào khác (loại lưu trú, mức chăm sóc, thời gian, phòng/giường, lịch đến, dịch vụ ngoài gói) chỉ Quản lý viện duyệt. Hành chính lập rồi tự duyệt thay đổi nhỏ theo quy tắc tự duyệt (Q-10). Chuyển giường trực tiếp theo 7.4 không phải là thay đổi lưu trú. Người đại diện gửi yêu cầu qua cổng người thân thì yêu cầu được tạo ở Nháp để hành chính hoàn thiện.
- **Xác nhận người đại diện (Q-415, Q-416, Q-418):** trước khi gửi duyệt, Hành chính xác nhận với người đại diện, gồm xác nhận kèm bằng chứng hoặc đồng ý trên ứng dụng (Q-416); thay đổi nhỏ không cần. Sửa phần thực chất sau khi xác nhận, kể cả yêu cầu người đại diện gửi qua cổng, thì xác nhận lại (Q-418).
- **Ý kiến người cao tuổi (Q-417):** ý kiến của người cao tuổi về thay đổi được ghi riêng, có nguồn và bằng chứng theo nguồn như Q-467; không chặn gửi duyệt; ý kiến "Không đồng ý" thì gửi duyệt bắt buộc lý do.
- **Ký phụ lục (Q-420):** phụ lục của yêu cầu không phải thay đổi nhỏ ở **Chờ ký** cho tới khi Hành chính ghi nhận bản đã ký (ngày ký, người đại diện ký, bản scan); chưa ký thì không áp dụng. Ngày hiệu lực thực tế là ngày muộn nhất trong ngày mong muốn, ngày duyệt, ngày ký. Trạng thái phụ lục: Chờ ký → Chờ hiệu lực → Đã áp dụng / Không áp dụng / Đã hủy. Chưa ký thì nhắc Hành chính mỗi [1 ngày] (CFG-M02-17); quá [7 ngày] (CFG-M02-18) kể từ ngày duyệt thì báo Quản lý viện.
- **Hủy (Q-421):** Nháp, Chờ duyệt do người lập, Hành chính, Quản lý viện; người đại diện chỉ hủy yêu cầu mình gửi; Đã duyệt do người duyệt. Phụ lục của yêu cầu bị hủy chuyển Đã hủy.
- **Nhiều người đại diện (Q-422):** một người xác nhận và ký là đủ; người đại diện khác được báo khi gửi duyệt và khi áp dụng.
- Ngoại lệ không dùng vòng đời chung này:
  - yêu cầu thuộc BR-M10-07 và ngoại lệ đón BR-M10-03, dùng vòng đời Chờ xác nhận → Hiệu lực / Từ chối / Hủy (Q-118);
  - đề nghị mua hộ, có vòng đời riêng (BR-M11-07, UC-79).

Các quy tắc chi tiết của mục này mang mã BR-M15-09 → BR-M15-10 (19.5).

### 6.7. Tạm vắng

Các trường hợp: về nhà; đi chơi với gia đình; đi khám trong ngày; lý do khác. Điều trị tại bệnh viện là trạng thái riêng (5.5) nhưng dùng chung cơ chế chính sách phí vắng dưới đây.

Hệ thống ghi nhận: thời gian rời viện; thời gian dự kiến trở lại; lý do; người đón; người bàn giao; tình trạng giường; chính sách tính phí áp dụng. Với Tạm vắng, lượt vắng ghi thêm **có mang thuốc hay không**; đây là căn cứ để liều trong thời gian vắng chuyển Mang theo hay Tạm dừng (BR-M07-03, 11.3).

**Phí khi vắng (sửa theo Q-395).** Tạm vắng không mặc định đồng nghĩa với miễn phí; không có bảng hệ số phí theo loại vắng và số ngày vắng.

- **Nội trú** (dài hạn, ngắn ngày): ngày vắng tính phí như ngày lưu trú và giường được giữ cho tới khi trở về, kể cả khi Điều trị tại bệnh viện.
- Lượt vắng kéo dài tới số ngày ở CFG-M02-05 (mặc định \[30 ngày\]) thì hệ thống báo Quản lý viện một lần. Quản lý viện dùng lệnh "Giải phóng giường" trên lượt vắng khi cần; từ ngày giải phóng, ngày vắng không còn tính phí lưu trú. *(2026-11-27, Q-459: dài hạn giá tháng thì tháng giải phóng giường vẫn thu đủ, các tháng sau không thu.)*
- Muốn giảm phí cho một lượt vắng (ví dụ nằm viện dài ngày), Hành chính lập khoản điều chỉnh có Quản lý viện duyệt (15.6).
- **Bán trú:** buổi Vắng có báo trước CFG-M02-06 và buổi Vắng không báo tính theo hai tỷ lệ ở CFG-M02-05 (mặc định 0% và 50%).
- Ngày vắng là mỗi ngày dương lịch có một phần thời gian vắng; ngày rời viện và ngày trở về đều là ngày vắng.
- Người đang Tạm vắng chuyển sang Điều trị tại bệnh viện: lượt vắng cũ đóng, lượt vắng loại "Bệnh viện" mở; giường giữ liên tục (Q-24).

### 6.8. Kết thúc lưu trú

Các trường hợp: hết hợp đồng; xuất viện; chuyển cơ sở; chấm dứt hợp đồng; qua đời.

Trước khi hoàn tất: chốt chi phí; hoàn trả đồ gửi; hoàn trả thuốc gia đình gửi; xử lý hợp đồng; bàn giao người cao tuổi; giải phóng giường nếu có. Các điều kiện này được hệ thống kiểm tra tự động (5.6).

Trường hợp qua đời, ghi nhận: thời điểm; địa điểm; người phát hiện; người xác nhận; thông tin nguyên nhân nếu được xác định; thông báo người liên hệ chính; xử lý đồ gửi; chốt chi phí; chấm dứt hợp đồng; giải phóng giường; chuyển trạng thái.

**Trình tự kết thúc lưu trú.**

1. Hành chính (hoặc bác sĩ, với xuất viện/chuyển cơ sở vì lý do y tế) lập **hồ sơ kết thúc lưu trú**: trường hợp, ngày kết thúc dự kiến, lý do, nơi chuyển đến (nếu chuyển cơ sở). Từ lúc này sự kiện sau ngày kết thúc dự kiến không còn là sự kiện tính phí (15.2), và lệnh lập hồ sơ tạo bảng kỳ cuối nháp.
2. Hệ thống tự kiểm tra danh sách điều kiện: chi phí kỳ cuối đã chốt; không còn đồ gửi ở Đang giữ, Đang được sử dụng hoặc Hư hỏng (đồ Thất lạc không tính ở điều kiện này, nhưng sự cố của nó thuộc điều kiện cảnh báo/sự cố mở); không còn thuốc gia đình gửi; không còn cảnh báo/sự cố mở; đã ghi nhận bàn giao người cao tuổi (người nhận, thời điểm, nhân viên bàn giao). Bốn điều kiện đầu có thể được quản lý viện duyệt ngoại lệ; bàn giao người cao tuổi không có ngoại lệ.
3. Khi mọi điều kiện đạt, lệnh **Kết thúc lưu trú** được thực hiện trong ngày kết thúc dự kiến; hợp đồng chuyển Kết thúc hoặc Chấm dứt, giường được giải phóng, lịch tương lai bị hủy.
4. Đổi ngày kết thúc dự kiến thì kỳ cuối được tính lại. Quá ngày kết thúc dự kiến mà lệnh chưa thực hiện được thì hồ sơ mang dấu "quá ngày dự kiến", Hành chính lập được chi phí cho các sự kiện sau ngày đó, điều kiện chi phí về chưa đạt, hành chính được nhắc hằng ngày đặt ngày mới.

Hồ sơ kết thúc lưu trú có trạng thái: Đang chuẩn bị → Hoàn tất (khi lệnh Kết thúc lưu trú thành công) / Đã hủy (bắt buộc lý do; tự hủy khi người cao tuổi qua đời, các điều kiện chưa đạt chuyển sang danh sách việc sau qua đời). Mỗi người cao tuổi có tối đa một hồ sơ kết thúc chưa ở trạng thái cuối.

**Quyết toán số dư và tiền cọc.** Danh sách điều kiện ở bước 2 còn gồm "số dư và tiền cọc đã quyết toán", đạt khi:

- bảng kỳ cuối đã chốt và đã trừ vào số dư (15.9);
- tiền cọc đã hoàn hoặc đã cấn trừ;
- số dư còn lại bằng 0: số dư dương đã hoàn cho người đại diện, số dư âm đã được gia đình nộp đủ;
- Kế toán đã **xác nhận quyết toán** (BR-M11-22, Q-379, Q-385): lệnh này dựng **bảng quyết toán** (PDF) từ số liệu lúc xác nhận. Ngoại lệ của Quản lý viện chỉ áp cho ba ý trên; Kế toán vẫn xác nhận quyết toán, bảng ghi số còn nợ hoặc còn phải hoàn. Bản có chữ ký của gia đình đính kèm sau nếu có, không chặn lệnh Kết thúc lưu trú.

Điều kiện còn đòi không còn giao dịch chờ duyệt của người đó. Bảng bổ sung chưa chốt **không** làm điều kiện này Chưa đạt, nhất quán với Q-134; khi bảng đó chốt sau khi hồ sơ đã ở trạng thái cuối, giao dịch mới xử lý theo Q-224. Kế toán thực hiện; Hành chính hoặc Kế toán lập yêu cầu ngoại lệ, Quản lý viện duyệt ngoại lệ như bốn điều kiện đầu, ví dụ khi còn nợ đang thu. Khi người cao tuổi qua đời, "quyết toán số dư và tiền cọc" là một mục của danh sách việc sau qua đời, do Kế toán thực hiện. **(Q-387)** Gia đình người đã qua đời còn nợ thì Hành chính hoặc Kế toán lập yêu cầu ngoại lệ cho mục này, Quản lý viện duyệt; ngoại lệ chỉ thay ba ý tiền, không thay ý không còn giao dịch chờ duyệt; Kế toán vẫn xác nhận quyết toán, bảng quyết toán ghi số còn nợ; mục chuyển Hoàn thành nên hồ sơ lưu trú đóng được. Khoản nợ vẫn nằm ở số dư và được báo theo BR-M11-13 tới khi về 0 hoặc Quản lý viện ghi "dừng nhắc". Khai báo xóa tạm trú (6.10) không phải điều kiện kết thúc lưu trú.

**Sau khi qua đời.** Lệnh Ghi nhận qua đời không bị chặn bởi đồ gửi, chi phí hay sự cố. Hệ thống chấm dứt hợp đồng, giải phóng giường, hủy lịch tương lai và dừng tính phí ngay; đồng thời mở **danh sách việc sau qua đời** (xử lý đồ gửi, hoàn trả thuốc gia đình gửi, chốt chi phí kỳ cuối, xử lý cảnh báo/sự cố mở) và nhắc hành chính mỗi \[1 ngày\] (CFG-M02-09) tới khi hoàn thành; khi đó hồ sơ lưu trú được đóng. Mỗi mục của danh sách có trạng thái Chưa hoàn thành / Hoàn thành / Không áp dụng, do hệ thống tự cập nhật từ module sở hữu. Người thực hiện từng mục là người có quyền ở module đó: đồ gửi theo 16 và 19.3 (Hành chính, Điều dưỡng); thuốc gia đình gửi và lần giao thuốc mang theo do Điều dưỡng (11.3, 11.4); chi phí kỳ cuối do Hành chính gửi chốt, Quản lý viện chốt (15.6); cảnh báo, sự cố do Điều dưỡng, Trưởng tầng, Bác sĩ (9.4). Khi mọi mục Hoàn thành hoặc Không áp dụng, hồ sơ lưu trú chuyển **Đã đóng** và không mở lại. Mục "xử lý đồ gửi" hoàn thành khi mọi đồ ở Đã trả, Thất lạc hoặc Đã xử lý (16.6); đồ Thất lạc được tìm thấy sau khi hồ sơ đã đóng không làm mở lại hồ sơ mà được nhắc theo CFG-M12-02. Bổ sung nguyên nhân tử vong về sau được ghi bằng đính chính.

Các quy tắc chi tiết của mục này mang mã BR-M02-15 → BR-M02-20 (6.9).

### 6.9. Quy tắc nghiệp vụ Module 02

- **BR-M02-01:** Khi một giường nội trú chuyển sang Trống, hệ thống báo hành chính. Danh sách phù hợp với giường gồm hồ sơ chờ Đang chờ khớp loại lưu trú, mức chăm sóc phù hợp loại phòng và ràng buộc giới tính của phòng, hồ sơ có dấu Ưu tiên đứng trước, trong mỗi nhóm sắp theo ngày đăng ký (Q-394); hành chính tự chọn người để liên hệ, hệ thống không đề xuất (Q-307). Không giữ chỗ được khi giường đã có phân bổ tương lai hoặc phòng đang cách ly/khoanh vùng.
- **BR-M02-02:** Hồ sơ chờ chuyển sang Đã liên hệ thì giường tương ứng chuyển Đang giữ chỗ trong \[48 giờ\]. Hết hạn mà không phản hồi thì trả giường về Trống, hồ sơ về Đang chờ, và hành chính được báo để chọn người tiếp theo.
- **BR-M02-03:** Hồ sơ chờ không cập nhật quá \[30 ngày\] thì hệ thống nhắc hành chính xác nhận gia đình còn nhu cầu.
- **BR-M02-04:** Thay đổi lưu trú đã duyệt có ngày hiệu lực trong tương lai được áp dụng tự động vào ngày đó: đổi kế hoạch chăm sóc, đổi đơn giá, chuyển giường. Chi phí trước ngày hiệu lực tính theo giá trị cũ. Thay đổi có đổi mức chăm sóc thì đổi luôn dịch vụ chăm sóc của hợp đồng sang dịch vụ của mức mới (6.4).
- **BR-M02-05:** Hợp đồng dài hạn được nhắc trước khi hết hạn \[30 ngày\]. Hợp đồng ngắn ngày đến ngày kết thúc mà chưa có quyết định thì hệ thống nhắc tạo Kết thúc lưu trú hoặc Thay đổi lưu trú; không tự gia hạn. Hợp đồng (dài hạn hoặc ngắn ngày) đã qua ngày kết thúc mà người cao tuổi vẫn lưu trú và chưa có phụ lục gia hạn hay Kết thúc lưu trú thì vẫn Hiệu lực với ngày kết thúc không đổi, mang dấu "quá hạn hợp đồng"; phí tính theo điều khoản cũ; hành chính được nhắc hằng ngày; quá \[7 ngày\] (CFG-M02-10) thì báo quản lý viện.
- **BR-M02-06:** *(Sửa theo Q-395)* Ngày vắng của nội trú tính phí như ngày lưu trú và giữ giường; buổi vắng của bán trú tính theo tỷ lệ có báo, không báo ở CFG-M02-05 (6.7).
- **BR-M02-07:** *(Sửa theo Q-395)* Lượt vắng kéo dài tới số ngày ở CFG-M02-05 thì hệ thống báo Quản lý viện một lần; Quản lý viện dùng lệnh "Giải phóng giường" trên lượt vắng khi cần, hệ thống không tạo yêu cầu (Q-307). Từ ngày giải phóng, ngày vắng không tính phí lưu trú. *(2026-11-27, Q-459: dài hạn giá tháng thì tháng giải phóng giường vẫn thu đủ, các tháng sau không thu.)*
- **BR-M02-08:** Hệ thống không cho tạo hai hợp đồng có hiệu lực chồng thời gian cho cùng một người cao tuổi.

- **BR-M02-09:** Hợp đồng ở trạng thái Hiệu lực không có thao tác sửa. Thông tin hợp đồng hiệu lực tại một ngày bất kỳ = hợp đồng gốc + các phụ lục đã áp dụng có ngày hiệu lực không muộn hơn ngày đó.

- **BR-M02-10:** *(Sửa theo Q-394)* Danh sách phù hợp (BR-M02-01) xếp hồ sơ có dấu Ưu tiên trước, trong mỗi nhóm theo ngày đăng ký. Đánh dấu, gỡ dấu Ưu tiên bắt buộc lý do và được ghi nhật ký, để bảo đảm công bằng giữa các gia đình. Không có điểm, không tính lại hằng ngày, không có điều chỉnh điểm có duyệt.

**Khai báo tạm trú**

- **BR-M02-11:** Khi lệnh Hoàn tất tiếp nhận của người nội trú thành công, hệ thống nhắc Hành chính lập khai báo tạm trú; khai báo được lập ở "Cần khai báo" (Q-306). Loại khai báo lấy theo thời gian lưu trú dự kiến của hợp đồng so với CFG-M02-11. Hạn khai báo là CFG-M02-12; quá hạn thì nhắc Hành chính mỗi ngày và báo Quản lý viện một lần vào ngày quá hạn đầu tiên. Khai báo tạm trú không chặn Hoàn tất tiếp nhận (Q-215). Thời gian lưu trú dự kiến tính cộng dồn từ ngày bắt đầu hợp đồng đầu tiên, gồm cả gia hạn. "Hợp đồng đầu tiên" là hợp đồng đầu của chuỗi hợp đồng nối tiếp không gián đoạn trong cùng hồ sơ (hợp đồng mới bắt đầu ngay ngày sau khi hợp đồng trước kết thúc). Có khoảng trống, hoặc hồ sơ mới theo Q-12, thì tính lại từ đầu. Người thường trú cùng xã/phường với viện, khi Hành chính xác nhận, luôn dùng loại thông báo lưu trú. Người bán trú chuyển sang nội trú (gồm nội trú ngắn ngày để ở lại qua đêm, 3.3) bằng hợp đồng mới hoặc phụ lục đổi loại lưu trú: khi phần nội trú có hiệu lực, Hành chính được nhắc lập khai báo như trên, thời gian lưu trú dự kiến tính từ ngày hiệu lực của phần nội trú. Căn cứ pháp lý: Phụ lục 29.
- **BR-M02-12:** Khai báo tạm trú Đã xác nhận mà còn CFG-M02-13 tới ngày hết hạn, trong khi người cao tuổi vẫn lưu trú, thì hệ thống nhắc Hành chính gia hạn. Qua ngày hết hạn mà chưa có khai báo mới thì khai báo chuyển Hết hạn và Quản lý viện được báo.
- **BR-M02-13:** Khi người cao tuổi Kết thúc lưu trú hoặc Qua đời mà có khai báo tạm trú Đã xác nhận, hệ thống nhắc Hành chính khai báo xóa tạm trú. Việc này được thực hiện cả khi hồ sơ đã ở trạng thái cuối (ngoại lệ (3) của BR-M01-05).
- **BR-M02-14:** Hợp đồng nội trú ngắn ngày được gia hạn làm tổng thời gian lưu trú vượt CFG-M02-11 thì hệ thống nhắc Hành chính chuyển từ thông báo lưu trú sang đăng ký tạm trú. Gia hạn mà tổng thời gian vẫn dưới CFG-M02-11, hoặc gia hạn của người thường trú cùng xã/phường với viện, thì hệ thống nhắc Hành chính lập khai báo thông báo lưu trú mới cho ngày kết thúc mới. Đã có khai báo đang xử lý thì không lập thêm được (DBR-33). Khai báo mới Đã xác nhận thì khai báo cũ chuyển Được thay thế.
- **BR-M02-15:** Lượt đăng ký được sửa bằng lệnh "Cập nhật lượt đăng ký"; dấu Ưu tiên bằng lệnh "Đánh dấu ưu tiên" (Q-394); ngày đăng ký không sửa được sau khi đã có hồ sơ chờ; hệ thống hiển thị "từng lưu trú tại viện" khi người đó có lượt lưu trú trước, không tự đánh dấu.
- **BR-M02-16:** Thay đổi lưu trú có thêm loại "đổi lịch đến (bán trú)".
- **BR-M02-17:** *(Bỏ theo Q-395; không còn dòng chính sách "Quản lý quyết định")*
- **BR-M02-18:** *(Sửa theo Q-395)* Đính chính một lượt vắng đã đóng thì chi phí các ngày bị ảnh hưởng được tính lại (BR-M11-05); không còn tra ngưỡng bảng chính sách.
- **BR-M02-19:** Các việc hằng ngày của Bộ lập lịch (nhắc, báo vắng tới CFG-M02-05 ngày, hết hạn hợp đồng) được chạy bù khi Bộ lập lịch gián đoạn, mỗi việc ghi thời điểm dự kiến và thời điểm thực tế.
- **BR-M02-20:** "Lượt trống hiện tại" của danh sách chờ là một giường Trống chưa có giữ chỗ (giường Chờ sẵn sàng chưa tính), phù hợp loại hình và mức chăm sóc của hồ sơ chờ; chu kỳ chờ tính từ ngày đăng ký.
- **BR-M02-21:** Thông tin nguyên nhân tử vong trong bản ghi qua đời là thông tin sức khỏe: Quản lý viện, Bác sĩ, và Điều dưỡng, Trưởng tầng trong phạm vi xem được; Hành chính và Kế toán không xem lại trường này, kể cả khi chính Hành chính đã ghi nhận lệnh; người thân chỉ xem khi có bản đồng ý Hiệu lực bao gồm mình (BR-M01-08).
- **BR-M02-22 (sửa theo Q-470):** Mức chăm sóc của hợp đồng là mức chăm sóc hiện hành (lần đánh giá Đã xác nhận gần nhất, BR-M01-09): hợp đồng chỉ lập được khi người cao tuổi đã có lần đánh giá Đã xác nhận, lưu hợp đồng Nháp mà mức khác mức hiện hành thì bị từ chối; Hành chính không chọn mức. Hợp đồng đăng ký dịch vụ chăm sóc ứng với mức đó (6.4). Hoàn tất tiếp nhận bị chặn khi mức của hợp đồng Hiệu lực khác mức chăm sóc hiện hành (Bác sĩ đánh giá lại sau khi lập hợp đồng); Hành chính sửa hợp đồng (Nháp; Chờ ký thì Trả về nháp) hoặc, khi hợp đồng đã Hiệu lực, lập yêu cầu đổi mức chăm sóc (6.6) và chờ phụ lục được áp dụng. Khi Bác sĩ xác nhận lần đánh giá có mức khác mức của hợp đồng Nháp, Chờ ký hoặc Hiệu lực của người đó, hệ thống báo Hành chính ở mức Trung bình (Q-302).

### 6.10. Khai báo tạm trú, lưu trú

Người cao tuổi vào ở nội trú tại viện phải được khai báo cư trú với cơ quan công an theo Luật Cư trú 2020 (Luật số 68/2020/QH14, sửa đổi bởi Luật số 118/2025/QH15 từ 01/7/2026) và các văn bản hướng dẫn (Phụ lục 29). Cần đối chiếu văn bản hiện hành khi triển khai (Q-215). Hệ thống **ghi nhận và nhắc hạn**. Hệ thống không nộp hồ sơ thay và không kết nối Cổng dịch vụ công (23).

**Loại khai báo (Q-215):**

| Loại | Áp dụng | Thời hạn |
| ---- | ------- | -------- |
| Đăng ký tạm trú | Nội trú có tổng thời gian lưu trú dự kiến từ \[30 ngày\] (CFG-M02-11) trở lên, tính cộng dồn từ ngày bắt đầu hợp đồng đầu tiên của chuỗi hợp đồng nối tiếp không gián đoạn trong cùng hồ sơ (Q-241) tới ngày kết thúc dự kiến mới nhất, gồm cả gia hạn; trừ người thường trú cùng xã/phường với viện | Theo ngày hết hạn tạm trú do cơ quan công an xác nhận; gia hạn bằng khai báo mới |
| Thông báo lưu trú | Nội trú có tổng thời gian lưu trú dự kiến dưới CFG-M02-11; hoặc người thường trú cùng xã/phường với viện (Hành chính xác nhận theo địa chỉ thường trú trên hồ sơ, 5.1, Q-244, khi khai báo còn Cần khai báo), bất kể thời gian | Tới ngày kết thúc lưu trú dự kiến; hợp đồng được gia hạn thì thông báo lại (BR-M02-14) |

Người bán trú không cần khai báo. Khi người bán trú chuyển sang nội trú, kể cả nội trú ngắn ngày để ở lại qua đêm (3.3), phần nội trú được khai báo như người vào ở nội trú (BR-M02-11).

**Nội dung ghi nhận (Q-414):** loại; ngày hết hạn (với đăng ký tạm trú); ảnh bằng chứng đã được cơ quan công an tiếp nhận; người thực hiện. Hành chính khai báo với công an ngoài hệ thống; hệ thống không ghi ngày nộp, kênh nộp, cơ quan tiếp nhận, mã hồ sơ và không liên kết cổng dịch vụ công.

**Trạng thái khai báo:**

| Trạng thái | Lệnh / sự kiện | Trạng thái mới | Người thực hiện |
| ---------- | -------------- | -------------- | --------------- |
| — | Lập khai báo khi được nhắc: sau Hoàn tất tiếp nhận nội trú, khi phần nội trú có hiệu lực, hoặc khi gia hạn hợp đồng chỉ có thông báo lưu trú (BR-M02-11, 14) | Cần khai báo | Hành chính |
| Cần khai báo | Xác nhận thường trú cùng xã/phường với viện, có ghi chú căn cứ: loại chuyển Thông báo lưu trú (Q-215) | Cần khai báo | Hành chính |
| Cần khai báo | Ghi đã tiếp nhận, kèm ảnh bằng chứng (đăng ký tạm trú kèm ngày hết hạn) (Q-414) | Đã xác nhận | Hành chính |
| — | Hành chính lập khai báo gia hạn khi được nhắc (BR-M02-12) | Cần khai báo | Hành chính |
| Đã xác nhận | Qua ngày hết hạn mà chưa có khai báo gia hạn Đã xác nhận (BR-M02-12); nếu chưa có khai báo gia hạn đang xử lý thì Hành chính được nhắc lập khai báo | Hết hạn | Bộ lập lịch |
| Đã xác nhận, Hết hạn | Ghi đã khai báo xóa tạm trú sau kết thúc lưu trú, qua đời (BR-M02-13) | Đã xóa | Hành chính |
| Đã xác nhận | Có khai báo gia hạn mới, hoặc khai báo mới sau gia hạn hợp đồng (BR-M02-14), Đã xác nhận | Được thay thế | Hệ thống |

Đã xóa, Được thay thế và Đã hủy là trạng thái cuối. Với mỗi người cao tuổi, tại một thời điểm có tối đa một khai báo Đã xác nhận và tối đa một khai báo đang xử lý (Cần khai báo) (DBR-33). Khi hồ sơ ở trạng thái cuối, khai báo đang xử lý chuyển Đã hủy, trừ việc khai báo xóa tạm trú.

## 7. Module 03 – Phòng và giường

### 7.1. Cấu trúc

Khu vực → Tòa nhà/Tầng → Phòng → Giường.

Mỗi phòng có thêm: loại phòng; các mức chăm sóc được phép; chính sách giới tính (nam / nữ / không giới hạn); trạng thái cách ly. Bán trú có khu nghỉ ban ngày với sức chứa theo buổi.

Loại phòng có thêm thuộc tính **loại hình lưu trú được phục vụ** (nội trú dài hạn, nội trú ngắn ngày, hoặc cả hai), là căn cứ cho điều kiện "phù hợp loại lưu trú" ở 7.3 và BR-M03-01. Việc đặt và gỡ cách ly phòng do bác sĩ hoặc quản lý viện thực hiện, bắt buộc lý do.

Lệnh tạo giường tự ghi tăng một tài sản loại "giường" (7.7) ở trạng thái Sẵn sàng trong cùng một lần. Phụ trách bộ phận Chăm sóc bổ sung ngày đưa vào sử dụng, nguyên giá, lịch bảo trì của tài sản sau. Giường không có lệnh Ngừng hiệu lực riêng. Giường ngừng dùng vĩnh viễn bằng cách Thanh lý tài sản của giường (giường chuyển Không sử dụng, 7.2). Khu vực, tầng, phòng vẫn Ngừng hiệu lực như nhóm 1 (1.5); phòng chỉ Ngừng hiệu lực được khi mọi giường trong phòng đã Không sử dụng. Giường Tạm ngừng sử dụng (7.2) chưa phải Không sử dụng, nên phòng còn giường Tạm ngừng sử dụng không Ngừng hiệu lực được; muốn đóng phòng tạm thời thì tạm ngừng mọi giường của phòng. Giường chỉ đổi được phòng khi chưa từng có phân bổ nào; giường đã có lịch sử phân bổ thì tạo giường mới ở phòng mới và Thanh lý giường cũ, để lịch sử "ai nằm giường nào, ở phòng nào" không bị đổi.

### 7.2. Trạng thái giường

Trống; Đang sử dụng; Đang giữ chỗ; Chờ sẵn sàng; Đang bảo trì; Tạm ngừng sử dụng; Không sử dụng.

**Chờ sẵn sàng**: giường vừa kết thúc phân bổ, chưa được xác nhận sẵn sàng cho người mới (BR-M03-09). Hệ thống không quản lý việc vệ sinh; Trưởng tầng (tầng mình) hoặc Người phụ trách ca của tầng thực hiện lệnh **Xác nhận giường sẵn sàng** sau khi giường đã được dọn ngoài hệ thống, và giường về Trống. Giường Chờ sẵn sàng chỉ được tạo phân bổ tương lai cho người mới, với thời điểm bắt đầu không sớm hơn hạn xác nhận sẵn sàng (CFG-M03-04); không phân bổ bắt đầu ngay. BR-M02-01 chỉ kích hoạt khi giường về Trống. Tới giờ bắt đầu mà giường chưa về Trống thì phân bổ chưa bắt đầu, và trưởng tầng, hành chính được báo.

Đang giữ chỗ có hai lý do, mỗi lý do có hạn giữ riêng: giữ cho người đang vắng (BR-M02-06) và giữ tạm cho hồ sơ chờ (BR-M02-02). Bảng trạng thái giường của spec 003 viết thành hai dòng "Đang giữ chỗ (hồ sơ chờ)" và "Đang giữ chỗ (người vắng)" để phân biệt hạn giữ và chuyển tiếp; đây vẫn là một trạng thái kèm thuộc tính lý do.

Khi giữ giường cho người đang vắng, bản ghi phân bổ của người đó giữ nguyên đang hiệu lực; khi người đó trở về, giường quay lại Đang sử dụng mà không tạo bản ghi mới. Chỉ khi giường được giải phóng (BR-M02-07) thì phân bổ mới được đóng.

Đang bảo trì và Không sử dụng chỉ phát sinh từ lệnh trên tài sản của giường (7.7, BR-M03-15); không có lệnh đổi trạng thái giường riêng. Báo hỏng hoặc Đưa vào bảo trì thì giường chuyển Đang bảo trì. Ghi kết quả bảo trì đạt thì giường về trạng thái theo phân bổ: không có phân bổ thì Trống, và kích hoạt BR-M02-01. Thanh lý thì giường chuyển Không sử dụng; đây là trạng thái cuối của giường và là cách duy nhất để ngừng dùng giường vĩnh viễn (Q-237, 7.1). Muốn tạm ngừng dùng một giường không vì hỏng thì dùng trạng thái Tạm ngừng sử dụng (đoạn dưới), không dùng Đưa vào bảo trì. Giường mang dấu "chờ chuyển người" (BR-M03-15) không nhận phân bổ mới và không kích hoạt BR-M02-01 cho tới khi dấu được xử lý.

**Tạm ngừng sử dụng**: giường còn dùng được nhưng viện tạm không đưa vào sử dụng (mùa thấp điểm, thiếu nhân sự, sửa chữa khu vực). Khác với Đang bảo trì và Không sử dụng, trạng thái này đổi bằng lệnh trên giường, không qua tài sản; trạng thái tài sản của giường giữ nguyên.

| Trạng thái | Lệnh / sự kiện | Trạng thái mới | Người thực hiện |
| ---------- | -------------- | -------------- | --------------- |
| Trống | Tạm ngừng sử dụng, bắt buộc lý do; chỉ khi giường không có phân bổ tương lai và không mang dấu "chờ chuyển người" | Tạm ngừng sử dụng | Quản lý viện |
| Tạm ngừng sử dụng | Sử dụng lại | Chờ sẵn sàng (BR-M03-09); Xác nhận giường sẵn sàng thì giường về Trống và kích hoạt BR-M02-01 | Quản lý viện |
| Tạm ngừng sử dụng | Báo hỏng, Đưa vào bảo trì tài sản của giường (7.7) | Đang bảo trì; ghi kết quả bảo trì đạt thì giường quay về Tạm ngừng sử dụng | Phụ trách bộ phận Chăm sóc, Trưởng tầng (tầng mình) |
| Tạm ngừng sử dụng | Thanh lý tài sản của giường | Không sử dụng | Phụ trách bộ phận Chăm sóc lập, Quản lý viện duyệt |

Giường Tạm ngừng sử dụng không nhận phân bổ, không kích hoạt BR-M02-01, và không tính vào "tổng giường có thể dùng" (18.5).

### 7.3. Phân bổ giường

Một giường không được đồng thời phân bổ cho hai người. Việc phân bổ phải phù hợp với: loại lưu trú; mức chăm sóc; chính sách phòng; tình trạng người cao tuổi.

Phân bổ giường được lưu thành **bản ghi phân bổ** gồm: người cao tuổi; giường; thời điểm bắt đầu; thời điểm kết thúc (trống khi đang sử dụng); lý do; người thực hiện. Không sửa giường trực tiếp trên hồ sơ người cao tuổi. Nhờ vậy hệ thống trả lời được "ngày X ai nằm giường nào", dùng cho truy vết lây nhiễm (BR-M05-10).

- **Q-42:** với người Đang tiếp nhận, phân bổ đặt trước chỉ bắt đầu khi lệnh Hoàn tất tiếp nhận được thực hiện; thời điểm bắt đầu thực tế là lúc đó. Trước đó giường vẫn bị giữ bởi phân bổ tương lai.
- **Q-50:** "Hoàn tất tiếp nhận" bị chặn khi giường đặt trước chưa về Trống, trừ khi người thực hiện chuyển phân bổ sang một giường Trống khác ngay trong lệnh.
- **Q-301:** giường thường được chọn cùng hợp đồng, trước khi Bác sĩ đánh giá đầu vào. Người Đang tiếp nhận chưa có mức chăm sóc hiện hành thì kiểm tra mức theo hợp đồng (Nháp, Chờ ký hoặc Hiệu lực), chưa có hợp đồng thì theo mức dự kiến của lượt đăng ký. Đánh giá đầu vào sau đó ra mức phòng không cho phép thì phân bổ đặt trước mang dấu "phòng không còn phù hợp" và Hành chính, Trưởng tầng phụ trách giường được báo; lúc Hoàn tất tiếp nhận, phân bổ được kiểm lại theo mức hiện hành.
- **Q-43:** Hành chính và Trưởng tầng (trong phạm vi) nhập bù trực tiếp một phân bổ có thời điểm bắt đầu trong quá khứ, nếu lùi không quá CFG-M03-07. Lùi xa hơn phải qua yêu cầu phê duyệt do Quản lý viện duyệt. Nhập bù chồng lên khoảng Tạm vắng hoặc Điều trị tại bệnh viện bị chặn.
- **Người phân bổ:** Hành chính, hoặc Trưởng tầng trong phạm vi tầng, tạo phân bổ giường, kể cả phân bổ đặt trước cho người Đang tiếp nhận và phân bổ cho người đang được giữ chỗ từ hồ sơ chờ; cùng hai vai trò này chuyển giường (UC-20, UC-21, Phụ lục 27).

### 7.4. Chuyển phòng/giường

Ghi nhận: vị trí cũ; vị trí mới; thời gian; lý do; người thực hiện. Sau khi chuyển, hệ thống cập nhật phạm vi phân công theo khu vực mới.

Trưởng tầng, hành chính chuyển giường trực tiếp (hiệu lực ngay) mà không cần duyệt khi giường mới không làm đổi đơn giá theo hợp đồng, hoặc khi lý do thuộc nhóm "y tế/an toàn" do cơ sở cấu hình (khi đó đơn giá giữ theo hợp đồng hiện hành tới khi có phụ lục; hành chính lập yêu cầu thay đổi lưu trú, xem đoạn dưới; Q-44, Q-52). Chuyển giường làm đổi đơn giá vì lý do khác phải qua yêu cầu thay đổi lưu trú (6.6).

- **Chuyển giường gấp sang phòng khác giá (Q-44, Q-52):** chuyển ngay. Hành chính và Quản lý viện được báo; Hành chính lập yêu cầu thay đổi lưu trú, chưa lập thì được nhắc mỗi \[1 ngày\] (CFG-M03-02) (Q-306); trưởng tầng chỉ nhận kết quả. Nếu được duyệt, đơn giá mới tính từ ngày chuyển (chênh lệch trước ngày hiệu lực thực tế là khoản điều chỉnh, 15.6). Nếu bị từ chối, đơn giá cũ giữ nguyên và hệ thống nhắc chuyển người về phòng cùng giá. Giường mới đơn giá cao hơn: từ ngày chuyển tới ngày phụ lục đổi phòng được áp dụng, phí lưu trú tính theo đơn giá cũ; giường mới đơn giá thấp hơn thì tính giá mới từ ngày chuyển (Q-424).
- **Trở về khi phòng đang cách ly (Q-46):** vẫn cho Ghi nhận trở về, nhưng cảnh báo người thực hiện và báo ngay bác sĩ, trưởng tầng. Người đó chỉ ở lại giường cũ khi bác sĩ xác nhận; nếu không thì chuyển ra giường ngoài vùng bằng lệnh chuyển có bác sĩ chỉ định. Thông báo này ở mức Khẩn cấp (Q-114).
- **Việc tự động chạy trễ (Q-48):** bản ghi phân bổ và lịch sử giường ghi giờ thực tế chạy, kèm giờ dự kiến. Trễ quá CFG-M03-08 thì Quản lý viện được báo.

### 7.5. Vệ sinh phòng và khu vực

Hệ thống không quản lý vệ sinh: không có lịch vệ sinh, công việc vệ sinh hay yêu cầu vệ sinh đột xuất. Việc dọn, vệ sinh và khử khuẩn do viện tổ chức ngoài hệ thống. Hệ thống chỉ ghi:

- **Xác nhận giường sẵn sàng** (7.2, BR-M03-09): bước bắt buộc trước khi giường vừa kết thúc phân bổ về Trống.
- **Xác nhận đã khử khuẩn** (BR-M03-10): khi người vừa rời giường thuộc danh sách nghi nhiễm hoặc tiếp xúc, lệnh Xác nhận giường sẵn sàng bắt buộc ghi đã khử khuẩn và đã dùng đồ bảo hộ.
- **Báo hư hỏng**: nhân viên phát hiện hư hỏng, kể cả khi dọn giường, báo theo BR-M03-18.

**Giường hỏng đã được đặt trước (Q-51):** vẫn cho đưa vào bảo trì. Ngoại lệ này áp cho lệnh trên tài sản của giường (7.7) trong ba trường hợp: Báo hỏng hoặc Đưa vào bảo trì gắn với hư hỏng phát hiện khi dọn giường; Báo hỏng lại giường mang dấu "chờ chuyển người"; Thanh lý. Báo hỏng hoặc Đưa vào bảo trì thông thường vẫn bị chặn khi giường có phân bổ tương lai. Trong cùng lệnh:

- phân bổ tương lai chuyển Đã hủy (lý do "giường hỏng"), hành chính và trưởng tầng được báo để đặt giường khác;
- với chuyển giường theo lịch, yêu cầu thay đổi lưu trú chuyển "Áp dụng không thành".

Các quy tắc chi tiết về phòng, giường mang mã BR-M03-19 → BR-M03-25 (7.6).

### 7.6. Quy tắc nghiệp vụ Module 03

- **BR-M03-01:** Khi phân bổ giường, hệ thống kiểm tra: loại phòng có cho phép mức chăm sóc (người Đang tiếp nhận chưa có mức chăm sóc hiện hành thì dùng mức của hợp đồng Nháp, Chờ ký hoặc Hiệu lực, chưa có hợp đồng thì mức dự kiến của lượt đăng ký; đánh giá đầu vào sau đó ra mức phòng không cho phép thì phân bổ mang dấu "phòng không còn phù hợp", không bị hủy, Q-301); giới tính phù hợp chính sách phòng; phòng không đang cách ly; giường không đang bảo trì hoặc không sử dụng (hoặc tạm ngừng sử dụng); thời gian không trùng với phân bổ khác, kể cả phân bổ tương lai; giường không mang dấu "chờ chuyển người" (BR-M03-15). Vi phạm bất kỳ điều kiện nào thì chặn. Người đang ở phòng cách ly hoặc vùng khoanh vùng không được chuyển sang phòng khác; ngoại lệ duy nhất là lệnh chuyển giường theo chỉ định kiểm soát lây nhiễm của bác sĩ (ghi bác sĩ chỉ định và lý do), khi đó giường đích được phép thuộc phòng cách ly.
- **BR-M03-02:** Nếu hai người dùng cùng phân bổ một giường cùng lúc, người thao tác sau nhận thông báo giường đã được phân bổ và phải chọn giường khác.
- **BR-M03-03:** Bán trú có sức chứa theo buổi. Đăng ký lịch đến vượt sức chứa thì hệ thống chặn.
- **BR-M03-04:** Khi chuyển phòng, các công việc chưa thực hiện được gán lại theo phân công của khu mới; công việc đã thực hiện giữ nguyên người thực hiện.
- **BR-M03-05:** Giường có người đang sử dụng không được chuyển sang Đang bảo trì hoặc Không sử dụng; phải chuyển người sang giường khác trước.
- **BR-M03-06:** Khi giường được giải phóng (tức là một phân bổ kết thúc, kể cả khi giường giữ cho người vắng được giải phóng theo quyết định ở BR-M02-07; hết hạn giữ chỗ không tự giải phóng giường), trạng thái chuyển Chờ sẵn sàng (BR-M03-09). Khi giường giữ tạm cho hồ sơ chờ (BR-M02-02) hết hạn hoặc bị hủy, giường chưa có người sử dụng nên chuyển thẳng Trống. Mỗi khi giường chuyển sang Trống thì kích hoạt BR-M02-01, trừ giường mang dấu "chờ chuyển người".

- **BR-M03-07:** Chuyển giường là một lệnh: đóng bản ghi phân bổ hiện tại tại thời điểm chuyển và mở bản ghi mới, trong cùng một giao dịch. Bản ghi phân bổ đã đóng không sửa được.

**Giải phóng giường và xác nhận sẵn sàng**

- **BR-M03-09:** Khi một phân bổ giường kết thúc (chuyển giường, kết thúc lưu trú, qua đời, giải phóng sau giữ chỗ), giường chuyển sang Chờ sẵn sàng. Trưởng tầng (tầng mình) hoặc Người phụ trách ca của tầng thực hiện lệnh Xác nhận giường sẵn sàng thì giường chuyển Trống. Quá \[4 giờ\] (CFG-M03-04) từ lúc giường chuyển Chờ sẵn sàng mà chưa xác nhận thì hệ thống nhắc Trưởng tầng. Lệnh Sử dụng lại một giường Tạm ngừng sử dụng (7.2) cũng đưa giường sang Chờ sẵn sàng như trên.
- **BR-M03-10:** Nếu người vừa rời giường thuộc danh sách nghi nhiễm hoặc tiếp xúc (BR-M05-10), lệnh Xác nhận giường sẵn sàng bắt buộc ghi đã khử khuẩn và đã dùng đồ bảo hộ. Người được đưa vào danh sách khi giường đang Chờ sẵn sàng thì điều kiện này áp ngay cho lần xác nhận đó.
- **BR-M03-13:** Hư hỏng phát hiện khi dọn giường được báo theo BR-M03-18. Nếu hư hỏng liên quan đến giường, Trưởng tầng quyết định chuyển giường sang Đang bảo trì (áp dụng BR-M03-05) bằng lệnh Báo hỏng hoặc Đưa vào bảo trì trên tài sản của giường (7.7). Giường đang có người thì áp BR-M03-15 (dấu "chờ chuyển người").

**Tài sản của viện**

- **BR-M03-15:** Tài sản là giường thì trạng thái tài sản và trạng thái giường (7.2) đi cùng nhau: tài sản Đang bảo trì hoặc Hỏng thì giường Đang bảo trì; tài sản Đã thanh lý thì giường Không sử dụng. Đổi trạng thái tài sản của giường đang có người bị chặn như BR-M03-05 (Q-220). Riêng Báo hỏng giường đang có người: hư hỏng vẫn được ghi vào lịch sử tài sản với dấu "chờ chuyển người", trạng thái tài sản và giường không đổi, hệ thống nhắc Trưởng tầng chuyển người mỗi \[1 ngày\] (CFG-M03-02) tới khi giường không còn người. Khi giường đã trống, trạng thái không tự đổi; Trưởng tầng hoặc Quản lý viện báo hỏng lại (hoặc đưa vào bảo trì) thì tài sản chuyển Hỏng (hoặc Đang bảo trì), giường chuyển Đang bảo trì và dấu "chờ chuyển người" được gỡ. Khi Báo hỏng giường đang có người, người báo bắt buộc chọn **mức ảnh hưởng**:
  - **Mất an toàn** (ví dụ gãy khung, hỏng thành giường, hỏng cơ cấu nâng hạ): ngoài dấu "chờ chuyển người", hệ thống báo ngay mức Khẩn cấp cho Trưởng tầng và Người phụ trách ca của tầng. Việc chuyển người dùng lệnh chuyển giường với lý do "y tế/an toàn" (7.4, Q-44), không chờ nhắc hằng ngày. Hư hỏng là "mất an toàn" khi nó có thể làm người nằm ngã, bị kẹt hoặc bị thương, hoặc làm mất một chức năng mà việc chăm sóc người đó đang cần (thành giường, phanh bánh xe, khung, sàn giường, cơ cấu nâng hạ với người cần đổi tư thế); các hư hỏng khác là "không mất an toàn"; khi không chắc thì chọn "mất an toàn". Nếu lúc báo hỏng tầng của giường không còn giường Trống nào đạt điều kiện phân bổ cho người đang nằm (BR-M03-01), thông báo Khẩn cấp gửi thêm cho Quản lý viện và Hành chính, kèm danh sách giường Trống phù hợp ở tầng khác (Q-256).
  - **Không mất an toàn**: như trên (dấu "chờ chuyển người", nhắc mỗi CFG-M03-02).

  Với cả hai mức, Trưởng tầng (tầng mình) hoặc Quản lý viện được gỡ dấu với lý do "đã sửa tại chỗ" ngay cả khi giường vẫn có người; hư hỏng và lần sửa được ghi vào lịch sử tài sản, trạng thái tài sản và giường không đổi. Với mức "mất an toàn", lần gỡ dấu "đã sửa tại chỗ" bắt buộc ghi nội dung đã sửa và người hoặc đơn vị sửa; ảnh không bắt buộc. Giường mang dấu không nhận phân bổ mới và không kích hoạt BR-M02-01. Khi giường mang dấu về Trống, hệ thống nhắc Trưởng tầng báo hỏng lại mỗi CFG-M03-02. Trưởng tầng (tầng mình) hoặc Quản lý viện có thể gỡ dấu kèm lý do (ví dụ hư hỏng nhẹ, đã sửa tại chỗ); gỡ khi giường Trống thì kích hoạt BR-M02-01. Phân bổ tương lai đã có khi gắn dấu được giữ; Hành chính và Trưởng tầng được báo kèm danh sách người bị ảnh hưởng; tới giờ bắt đầu mà dấu còn thì phân bổ chưa bắt đầu, như giường chưa xác nhận sẵn sàng (Q-40); báo hỏng lại thì phân bổ tương lai chuyển Đã hủy như Q-51, gỡ dấu thì chạy tiếp. Trạng thái Đang bảo trì, Không sử dụng của giường chỉ đổi qua lệnh trên tài sản của giường (7.2). Tạm ngừng sử dụng đổi bằng lệnh trên giường, không làm đổi trạng thái tài sản.
- **BR-M03-16:** Lịch sử dụng xe đưa đón không được chồng giờ trên cùng một xe. Xe Đang bảo trì, Hỏng, hoặc đã quá hạn đăng kiểm, bảo hiểm thì không được đặt lịch. Ngoại lệ: chuyến đi ngoài viện đang diễn ra được gia hạn giờ về thì giờ về dự kiến của lịch xe Đang dùng dời theo, kể cả khi chồng với lịch kế tiếp của cùng xe. Việc gia hạn không bị chặn; Quản lý viện và người đặt lịch kế tiếp được báo. Ngược lại, dời một chuyến đi ngoài viện còn Đã lên lịch mà lịch xe ở giờ mới chồng với lịch khác của cùng xe thì lệnh dời chuyến bị chặn với lý do "xe đã có lịch khác". Muốn dời thì chọn giờ khác, hoặc hủy lịch xe và đặt xe khác trước.
- **BR-M03-17:** Hệ thống nhắc Phụ trách bộ phận quản lý tài sản trước hạn bảo trì, kiểm định, đăng kiểm, bảo hiểm của tài sản \[30 ngày\] (CFG-M03-09). Quá hạn mà chưa ghi lần mới thì tài sản mang dấu "quá hạn bảo trì", nhắc lại mỗi ngày.
- **BR-M03-18:** Hư hỏng do nhân viên báo (kể cả khi dọn giường, BR-M03-13) được gắn với tài sản cụ thể nếu xác định được. Trưởng tầng (tài sản trong tầng mình) hoặc Phụ trách bộ phận quản lý tài sản chuyển tài sản sang Hỏng hoặc Đang bảo trì.
- **BR-M03-19:** Người nội trú trở về khi giường đã giải phóng (BR-M02-07): lệnh "Ghi nhận trở về" không bị chặn; Hành chính hoặc Trưởng tầng phân bổ giường mới, phân bổ bắt đầu ngay; từ lúc trở về tới khi có phân bổ, người đó mang dấu "chưa có giường" và hệ thống nhắc Hành chính theo chu kỳ CFG-M03-02.
- **BR-M03-20:** Trưởng tầng phân bổ ban đầu chỉ xét phạm vi theo giường (giường thuộc tầng mình), vì người chưa có giường chưa thuộc tầng nào.
- **BR-M03-21:** Bác sĩ chỉ định của lệnh "Chuyển giường theo chỉ định kiểm soát lây nhiễm" được chọn từ các tài khoản Bác sĩ đang Hoạt động, không nhập bằng văn bản, và được báo về lệnh.
- **BR-M03-22:** "Số giường tiêu chuẩn" của loại phòng là giá trị tham khảo: tạo giường làm số giường Hiệu lực của phòng vượt số tiêu chuẩn thì hệ thống cảnh báo Quản lý viện và vẫn cho tạo.
- **BR-M03-23:** Phân bổ Tương lai không còn hợp lệ do đổi giới tính, mức chăm sóc hoặc loại hình lưu trú thì không bị hủy tự động; nó mang dấu "phòng không còn phù hợp", Hành chính và Trưởng tầng phụ trách giường được báo một lần, và điều kiện phân bổ được kiểm lại khi phân bổ bắt đầu.
- **BR-M03-24:** Bản đính chính phân bổ làm đổi phòng hoặc khoảng thời gian trong khoảng đã dùng để lập một danh sách tiếp xúc thì hệ thống báo để xem lại danh sách đó (9.6).
- **BR-M03-25:** Khi đổi khung giờ các buổi của khu nghỉ bán trú, lịch đến đã đăng ký được đếm lại theo khung mới; buổi vượt sức chứa thì cảnh báo Quản lý viện và chặn đăng ký mới, không hủy lịch đã đăng ký.

### 7.7. Tài sản của viện

Tài sản là vật có giá trị lớn, dùng lâu dài, thuộc viện, ví dụ: xe đưa đón; giường bệnh; thiết bị lớn (máy tạo oxy, nệm chống loét, xe lăn, máy đo của viện); đồ nội thất có giá trị. Tài sản khác với:

- **đồ gửi**: thuộc người cao tuổi (Module 12);
- **nguyên liệu**: hàng tiêu hao, không quản lý trong hệ thống (Q-392).

Mỗi tài sản thuộc một **bộ phận quản lý** (13.1a), ví dụ: giường, xe lăn, nệm chống loét thuộc bộ phận Chăm sóc; máy tạo oxy, máy đo thuộc bộ phận Y tế; xe đưa đón thuộc bộ phận Hành chính – Kế toán; thiết bị bếp thuộc bộ phận Bếp. Phụ trách bộ phận quản lý tài sản thực hiện các lệnh trên tài sản (bảng dưới). Quản lý viện chỉ duyệt khi có yêu cầu: yêu cầu mua sắm để mua tài sản hoặc thuê bảo trì, sửa chữa có chi phí (15.10), và Thanh lý. Tài sản loại giường mặc định thuộc bộ phận Chăm sóc. Quản lý viện được chuyển tài sản sang bộ phận khác, bắt buộc lý do.

**Thông tin tài sản** (nhóm 1 ở 1.5, nhưng trạng thái chỉ đổi qua lệnh): mã tài sản; loại; tên; bộ phận quản lý; vị trí hiện tại (khu vực, tầng, phòng, hoặc "bãi xe"); ngày đưa vào sử dụng; nguyên giá (bắt buộc khi tài sản gắn yêu cầu mua sắm, dùng để đối chiếu theo BR-M11-19, Q-294; các trường hợp khác không bắt buộc); yêu cầu mua sắm đã dùng để mua (nếu có); lịch bảo trì hoặc kiểm định; với xe, thêm biển số, số chỗ, hạn đăng kiểm, hạn bảo hiểm. Giường ở 7.1 là một tài sản loại "giường": mỗi giường có đúng một bản ghi tài sản, được tạo tự động khi tạo giường (Q-238).

**Trạng thái tài sản:** "Phụ trách bộ phận" là Phụ trách của bộ phận quản lý tài sản.

| Trạng thái | Lệnh / sự kiện | Trạng thái mới | Người thực hiện |
| ---------- | -------------- | -------------- | --------------- |
| — | Ghi tăng tài sản (với tài sản mua mới: gắn yêu cầu mua sắm Đã duyệt, 15.10) | Sẵn sàng | Phụ trách bộ phận |
| Sẵn sàng | Đưa vào sử dụng tại vị trí (không áp cho tài sản loại giường, Q-242) | Đang sử dụng | Phụ trách bộ phận |
| Sẵn sàng, Đang sử dụng | Báo hỏng (BR-M03-18) | Hỏng | Phụ trách bộ phận, Trưởng tầng |
| Sẵn sàng, Đang sử dụng, Hỏng | Đưa vào bảo trì (bảo trì thuê ngoài có chi phí thì cần yêu cầu mua sắm Đã duyệt trước khi ghi kết quả, 15.10) | Đang bảo trì | Phụ trách bộ phận, Trưởng tầng |
| Đang bảo trì | Ghi kết quả bảo trì đạt | Sẵn sàng | Phụ trách bộ phận |
| Đang bảo trì | Ghi kết quả bảo trì không đạt (Q-406) | Hỏng | Phụ trách bộ phận |
| Mọi trạng thái trừ Đã thanh lý | Thanh lý, bắt buộc lý do; Phụ trách bộ phận gửi yêu cầu, Quản lý viện duyệt | Đã thanh lý | Phụ trách bộ phận (lập), Quản lý viện (duyệt) |

Đã thanh lý là trạng thái cuối. Yêu cầu thanh lý đi theo vòng đời yêu cầu phê duyệt chung (6.6); tài sản chuyển Đã thanh lý khi yêu cầu được duyệt (Q-314). Chuyển vị trí tài sản ghi vị trí cũ, vị trí mới, thời điểm, người thực hiện, lý do (DBR-32). Vị trí của tài sản loại giường luôn là phòng của giường (7.1) và chỉ đổi được khi giường chưa từng có phân bổ nào; giường đã có lịch sử phân bổ thì tạo giường mới ở phòng mới và Thanh lý giường cũ. Tài sản loại giường không dùng trạng thái Đang sử dụng: việc giường có người lấy theo phân bổ (7.3). Mỗi lần bảo trì ghi: ngày, nội dung, đơn vị thực hiện, chi phí (không bắt buộc), kết quả. Mỗi hư hỏng báo trên giường đang có người ghi thêm mức ảnh hưởng (mất an toàn / không mất an toàn).

**Lịch sử dụng xe đưa đón.** Trưởng tầng, Hành chính hoặc Quản lý viện đặt lịch dùng xe cho: chuyến đi ngoài viện (8.9), đưa đi khám, chuyển viện không cấp cứu, việc khác. Lịch gồm: xe; giờ đi và giờ về dự kiến; mục đích; tham chiếu (chuyến đi, người cao tuổi); người lái. Lịch không chồng giờ trên cùng xe (BR-M03-16). Chuyến đi ngoài viện dùng xe của viện thì phải có lịch xe trước khi điểm danh rời viện (Q-220).

**Trạng thái lịch xe:**

| Trạng thái | Lệnh / sự kiện | Trạng thái mới | Người thực hiện |
| ---------- | -------------- | -------------- | --------------- |
| — | Đặt lịch (BR-M03-16) | Đã đặt | Trưởng tầng, Hành chính, Quản lý viện |
| Đã đặt | Dời giờ (BR-M03-16 với giờ mới); chuyến đi ngoài viện đổi giờ | Đã đặt | Người đặt, Quản lý viện; hệ thống |
| Đã đặt | Ghi xuất phát; với chuyến đi ngoài viện (8.9): người đầu tiên được điểm danh rời viện | Đang dùng | Người đặt, Quản lý viện; hệ thống |
| Đang dùng | Chuyến đi ngoài viện được gia hạn giờ về: giờ về dự kiến dời theo (BR-M03-16, Q-236) | Đang dùng | Hệ thống |
| Đang dùng | Mọi bản ghi rời viện của chuyến đi ngoài viện bị Hủy ghi nhận (8.9, Q-240): bỏ thời điểm xuất phát thực tế | Đã đặt | Hệ thống |
| Đang dùng | Ghi trả xe; với chuyến đi ngoài viện: "Kết thúc điểm danh về" | Đã hoàn thành | Người đặt, Quản lý viện; hệ thống |
| Đã đặt | Hủy, bắt buộc lý do; chuyến đi ngoài viện bị hủy | Đã hủy | Người đặt, Quản lý viện; hệ thống |

Đã hoàn thành và Đã hủy là trạng thái cuối. Hủy, dời lịch thì báo người đặt lịch và Phụ trách bộ phận quản lý xe; người lái có tài khoản thì được báo thêm. Người lái là hồ sơ nhân viên (13.1), có thể không có tài khoản; khi đó viện báo người lái ngoài hệ thống. Lịch Đang dùng quá giờ về dự kiến thì nhắc người đặt; nếu chồng với lịch kế tiếp của cùng xe thì báo Quản lý viện.

## 8. Module 04 – Chăm sóc và sinh hoạt hằng ngày

Đây là module nghiệp vụ trung tâm.

### 8.1. Kế hoạch chăm sóc

Chỉ Bác sĩ lập và sửa kế hoạch chăm sóc, dựa trên nhận xét đánh giá (5.3). Bác sĩ lập tay từng hoạt động. Mỗi hoạt động chăm sóc có: nội dung; tần suất; thời gian; vai trò thực hiện; kết quả cần ghi; ngày hiệu lực.

Mỗi hoạt động có thêm: khung thời gian cho phép (ví dụ ±\[15 phút\]); mức quan trọng (Thường / Quan trọng / Bắt buộc); có tính phí hay không.

Ví dụ: xoay trở mỗi 2 giờ; hỗ trợ uống nước 3 giờ/lần; thay băng; tập phục hồi; hỗ trợ vệ sinh. Kế hoạch được lưu lịch sử khi thay đổi.

Kế hoạch chăm sóc được quản lý theo **phiên bản**: Nháp → Hiệu lực từ ngày X → Hết hiệu lực (khi phiên bản mới có hiệu lực). Không sửa phiên bản đang hiệu lực; mọi thay đổi tạo phiên bản mới, kèm người lập, người duyệt và lý do.

Vòng đời của phiên bản kế hoạch theo bảng dưới. Theo Q-456, giao diện hiện kế hoạch hiện hành và bản sửa đang xử lý. Bác sĩ bấm "Sửa kế hoạch" rồi gửi duyệt. Hệ thống xác định ngày hiệu lực khi duyệt.

| Trạng thái | Lệnh / sự kiện | Trạng thái mới | Người thực hiện |
| --- | --- | --- | --- |
| — | Lập kế hoạch, Sửa kế hoạch (chép phiên bản Chờ hiệu lực, không có thì phiên bản Hiệu lực) | Nháp | Bác sĩ |
| Nháp | Gửi duyệt | Chờ duyệt | Bác sĩ |
| Chờ duyệt | Rút lại | Nháp | Người lập |
| Chờ duyệt | Duyệt, người cao tuổi chưa có phiên bản Hiệu lực; ngày hiệu lực là ngày duyệt | Hiệu lực | Người có quyền Duyệt kế hoạch chăm sóc (2.4) |
| Chờ duyệt | Duyệt, người cao tuổi đã có phiên bản Hiệu lực; ngày hiệu lực là ngày hôm sau ngày duyệt (Q-34) | Chờ hiệu lực | Người có quyền Duyệt kế hoạch chăm sóc (2.4) |
| Chờ duyệt | Trả lại (bắt buộc lý do) | Nháp | Người có quyền duyệt |
| Nháp, Chờ duyệt | Hủy phiên bản (bắt buộc lý do) | Đã hủy | Người lập, người có quyền duyệt |
| Chờ hiệu lực | Phiên bản sau được duyệt | Đã hủy | Hệ thống |
| Chờ hiệu lực | Tới ngày hiệu lực | Hiệu lực | Bộ lập lịch |
| Hiệu lực | Phiên bản mới có hiệu lực; người cao tuổi chuyển trạng thái cuối | Hết hiệu lực | Hệ thống |
| Nháp, Chờ duyệt, Chờ hiệu lực | Người cao tuổi chuyển trạng thái cuối | Đã hủy | Hệ thống |

Mỗi người cao tuổi có tối đa một phiên bản Hiệu lực tại một ngày, tối đa một phiên bản ở Nháp hoặc Chờ duyệt và tối đa một phiên bản Chờ hiệu lực. Người duyệt không sửa nội dung; ngày hiệu lực do hệ thống đặt theo bảng trên.

- **Ngày hiệu lực (Q-34):** ngày hiệu lực sớm nhất của một phiên bản là ngày hôm sau ngày duyệt (DBR-11 giữ nguyên). Việc gấp trong ngày dùng công việc phát sinh (8.3).
- **Mục tiêu lượng nước (Q-30):** lấy từ mục tiêu ml/ngày của mục kế hoạch "hỗ trợ uống nước" trong phiên bản Hiệu lực. Người bán trú và người vắng một phần ngày được so với mục tiêu theo tỷ lệ số giờ có mặt, tính từ đầu ngày tới mốc kiểm tra. Không có mục tiêu thì không kiểm tra.
- **Thỏa thuận lựa chọn có rủi ro (Q-349):** phiên bản kế hoạch có thể có mục loại "thỏa thuận lựa chọn có rủi ro": người cao tuổi chọn gì (ví dụ vẫn uống trà thường dù khó nuốt), rủi ro đã trao đổi, người tham gia trao đổi (có người cao tuổi), nguồn của từng ý kiến (BR-M01-14), người quyết định theo BR-M01-15 và ngày xem lại. Mục này không tạo công việc và không chặn công việc; nó được duyệt cùng phiên bản kế hoạch, và hiển thị trên checklist của nhân viên chăm sóc người đó (Q-360). Tới ngày xem lại thỏa thuận hoặc ngày xem lại nhận định của Bác sĩ, hệ thống nhắc một lần (mức Nhẹ) Điều dưỡng phụ trách và Bác sĩ đã nhận định (Q-360). Cảnh báo theo BR-M07-13 vẫn áp dụng. Gia đình không đồng ý đổi mức chăm sóc theo đánh giá lại thì có thể giữ mức cũ kèm thỏa thuận lựa chọn có rủi ro (Q-424).

### 8.2. Thời khóa biểu cá nhân

Lịch được tổng hợp từ: lịch sinh hoạt; kế hoạch chăm sóc; lịch đo chỉ số; lịch thuốc; lịch ăn; hoạt động; lịch thăm; các công việc phát sinh. Với bán trú, chỉ tạo công việc trong khoảng thời gian có mặt.

**Lịch chăm sóc hằng ngày (bổ sung 2026-11-22, Q-440).** Màn hiển thị gộp theo giờ cho một người cao tuổi trong một ngày, cho người thân (14.6) và người cao tuổi (14.6a) xem; chỉ xem, không ai tick trên màn này. Màn ghép bốn nguồn, chỉ đọc từ module sở hữu:

| Nguồn | Ví dụ | Module | Có trạng thái |
| --- | --- | --- | --- |
| Giờ bữa | 07:00 ăn sáng, 12:00 ăn trưa | Module 08 (12) | Không |
| Buổi hoạt động người đó có tên tham gia hoặc mở cho toàn viện | 08:00 tập thể dục, 10:00 xem TV thể thao | Module 04 (8.8) | Không |
| Mốc sinh hoạt cố định | 06:30 thức dậy, 13:00 ngủ trưa, 21:00 đi ngủ | Module 04 | Không |
| Công việc chăm sóc riêng đã công bố | 08:30 hỗ trợ đi lại, 09:00 tập phục hồi chức năng | Module 04 (8.3) | Có |

- **Mốc sinh hoạt cố định**: Quản lý viện lập một danh sách chung cho toàn viện (giờ, tên mục), là danh mục nhóm 1; sửa thì áp dụng từ ngày hôm sau. Không tạo công việc, không ai tick.
- Người bán trú chỉ hiện các mục nằm trong giờ có mặt của ngày đó.
- Trạng thái công việc hiển thị: **Hoàn thành** (gồm Hoàn thành trễ); **Chưa hoàn thành** (Chưa đến hạn, Đến hạn, Quá hạn); **Không thực hiện**, không kèm loại lý do hay ghi chú. Công việc Đã hủy không hiện. Công việc phát sinh đã ghi cũng hiện.
- Kết quả ghi nhận không hiện, trừ kết quả đo chỉ số cho người thân có quyền xem sức khỏe có tác dụng (BR-M01-08); người cao tuổi không thấy kết quả đo (14.6a).
- Liều thuốc không hiện trên màn này.

### 8.3. Công việc chăm sóc

Bao gồm: vệ sinh; tắm; thay quần áo; hỗ trợ ăn; hỗ trợ uống nước; hỗ trợ đi vệ sinh; vận động; phục hồi; đo chỉ số; uống thuốc; hoạt động; công việc phát sinh.

"Uống thuốc" và "đo chỉ số" xuất hiện trong checklist nhưng không thành công việc trùng lặp: liều thuốc thuộc lịch thuốc của Module 07 và được hiển thị chung trong checklist; đo chỉ số là công việc lập từ lịch đo, kết quả đo được lưu ở Module 06.

"Vệ sinh" trong danh sách trên là vệ sinh cá nhân cho người cao tuổi. Hệ thống không có công việc vệ sinh phòng (7.5).

**Trạng thái công việc:**

```mermaid
stateDiagram-v2
    [*] --> Nhap
    Nhap --> ChuaDenHan: công bố
    [*] --> ChuaDenHan
    [*] --> HoanThanh
    ChuaDenHan --> DenHan
    ChuaDenHan --> Huy
    DenHan --> HoanThanh
    DenHan --> QuaHan
    DenHan --> KhongThucHien
    QuaHan --> HoanThanh
    QuaHan --> HoanThanhTre
    QuaHan --> KhongThucHien
    HoanThanh --> [*]
    HoanThanhTre --> [*]
    KhongThucHien --> [*]
    Huy --> [*]
```

Không thực hiện bắt buộc có lý do; Hủy do hệ thống thực hiện (vắng mặt, đã về, nguồn bị hủy, trạng thái cuối) hoặc trưởng tầng hủy có lý do, kể cả khi kế hoạch thay đổi (BR-M04-03).

Bảng dưới nêu lệnh, sự kiện và người thực hiện của từng chuyển. Hoàn thành, Hoàn thành trễ, Không thực hiện và Hủy là trạng thái cuối.

| Trạng thái | Lệnh / sự kiện | Trạng thái mới | Người thực hiện |
| --- | --- | --- | --- |
| — | Lập công việc tháng, gồm lệnh "Chép từ kế hoạch" (BR-M04-01, Q-439, áp dụng từ 2026-11-26 theo Q-453) | Nháp | Trưởng tầng |
| Nháp | Công bố công việc tháng (Q-439, áp dụng từ 2026-11-26 theo Q-453) | Chưa đến hạn | Trưởng tầng |
| Nháp | Bỏ khỏi bản Nháp | (xóa) | Trưởng tầng |
| — | Tạo công việc phát sinh | Chưa đến hạn | Trưởng tầng, Điều dưỡng trong ca |
| — | Ghi nhận phát sinh (Q-36) | Hoàn thành | Người ghi, trong phạm vi |
| Chưa đến hạn | Tới đầu khung thời gian | Đến hạn | Bộ lập lịch |
| Chưa đến hạn | Hủy tự động (vắng mặt, đã về, nguồn bị hủy, trạng thái cuối) | Hủy | Hệ thống |
| Chưa đến hạn | Hủy công việc (bắt buộc lý do) | Hủy | Trưởng tầng |
| Đến hạn | Ghi nhận hoàn thành / không thực hiện | Hoàn thành / Không thực hiện | Người được phân công, Trưởng tầng |
| Đến hạn | Hết khung thời gian | Quá hạn | Bộ lập lịch |
| Quá hạn | Ghi nhận hoàn thành, thời điểm thực hiện **trong** khung (ghi muộn, đồng bộ sau mất kết nối) | Hoàn thành | Người được phân công, Trưởng tầng, Người phụ trách ca (Q-35) |
| Quá hạn | Ghi nhận hoàn thành, thời điểm thực hiện sau khung | Hoàn thành trễ | Như trên |
| Quá hạn | Ghi nhận không thực hiện | Không thực hiện | Như trên |
| Quá hạn | Ca sau xác nhận bàn giao chứa công việc; chỉ mức Thường (Q-32, Q-37) | Không thực hiện | Hệ thống |
| Đến hạn, Quá hạn | Người cao tuổi chuyển trạng thái cuối (Q-38) | Không thực hiện | Hệ thống |

Công việc đã Đến hạn hoặc Quá hạn không bị hủy, kể cả khi người cao tuổi vắng mặt; người thực hiện hoặc trưởng tầng đóng bằng Không thực hiện có lý do (8.7).

- **Ghi nhận phát sinh (Q-36):** công việc phát sinh do nhân viên tự tạo để ghi việc vừa làm dùng lệnh "Ghi nhận phát sinh". Lệnh tạo và ghi kết quả trong một lần, vào thẳng Hoàn thành. Thời điểm thực hiện không được sau thời điểm ghi; nhãn ghi muộn áp như thường.
- **Người phụ trách ca ghi thay (Q-35):** Người phụ trách ca (không phải trưởng tầng) chỉ được ghi nhận thay công việc Quá hạn trong tầng và thời gian ca. Với công việc chưa Quá hạn, họ chỉ phân lại hoặc nhận việc về mình rồi ghi như người được giao. Hủy công việc Chưa đến hạn chỉ do Trưởng tầng.

### 8.4. Phân công

Hệ thống hỗ trợ: nhân viên phụ trách chính; nhân viên hỗ trợ; công việc chung của tầng/khu vực. Một nhân viên có thể phụ trách nhiều người cao tuổi. Một người cao tuổi có thể được nhiều nhân viên cùng chăm sóc. Số lượng người cao tuổi/nhân viên là cấu hình vận hành, không hard-code.

### 8.5. Checklist theo ca

**(Sửa 2026-11-22, Q-439, áp dụng từ 2026-11-26 theo Q-453)** Công việc của ca đã được Trưởng tầng lập và công bố theo tháng (BR-M04-01); Điều dưỡng và Nhân viên chăm sóc nhận checklist các việc được giao cho mình trong ca, trên ứng dụng di động và web, gồm: công việc chăm sóc; công việc chuyên môn; công việc phát sinh; công việc tồn từ ca trước. Tick Hoàn thành là thao tác chính; công việc cần số liệu thì nhập thêm kết quả theo 8.6. Lịch thuốc chỉ nhắc giờ trong checklist; liều được ghi ở chức năng phát thuốc (Module 07).

**Nhãn theo dõi (Q-443).** Trong lúc người cao tuổi có cảnh báo đang mở, thẻ người đó trên checklist của mọi ca có nhãn "Đang theo dõi: <loại cảnh báo>". Nhân viên chăm sóc người đó ghi kết quả theo dõi vào cảnh báo (9.4). Nhãn không tạo công việc; cần đo thêm thì Trưởng tầng lập công việc phát sinh.

Điều dưỡng có thêm: nhận bàn giao; kiểm tra đầu ca; giám sát; xử lý cảnh báo; lập bàn giao cuối ca.

### 8.6. Ghi nhận thực hiện

Quy trình: Mở công việc → Thực hiện → Nhập kết quả → Hoàn thành.

| Công việc             | Kết quả                                  |
| --------------------- | ---------------------------------------- |
| Ăn uống               | Ăn hết/phần lớn/một phần/không ăn/bỏ bữa |
| Uống nước             | Số ml                                    |
| Đo chỉ số             | Giá trị đo                               |
| Uống thuốc            | Đã uống/từ chối/không thực hiện          |
| Vận động              | Tự làm/cần hỗ trợ/không thể              |
| Ngủ                   | Thời gian/chất lượng                     |
| Tâm trạng             | Mức độ/trạng thái                        |
| Thay tã/bỉm | Số lượng vật phẩm đã dùng                |

Hệ thống lưu: người thực hiện; thời gian; người cao tuổi; công việc; kết quả; ghi chú.

**Lý do Không thực hiện (Q-350).** Lý do gồm loại lý do và ghi chú. Loại "Người cao tuổi từ chối" luôn có sẵn; các loại khác là danh mục cấu hình (nhóm 1). Tên loại lý do mô tả việc đã xảy ra, không gắn nhãn người cao tuổi (ví dụ "từ chối", không dùng "không hợp tác").

**Ghi nhận khi mất kết nối.** Ứng dụng nhân viên cho phép ghi nhận tạm trên thiết bị khi mất mạng và tự đồng bộ khi có mạng. Mỗi bản ghi lưu hai mốc: thời điểm ghi trên thiết bị và thời điểm đồng bộ. Ngoại lệ bắt buộc trực tuyến: kích hoạt sự cố khẩn cấp (cần thông báo ngay) và xác nhận liều thuốc có kiểm soát đặc biệt.

### 8.7. Công việc chưa hoàn thành

Nếu quá thời gian: Nhắc người thực hiện → Báo người phụ trách ca → Đưa vào bàn giao.

Nếu là công việc quan trọng: tạo cảnh báo; yêu cầu lý do; theo dõi đến khi xử lý. Mức quan trọng được xác định theo cấu hình ở 8.1 (xem BR-M04-06).

- **Báo người phụ trách ca (Q-31):** với công việc Thường quá hạn mà người thực hiện chưa xử lý, người phụ trách ca được báo sau CFG-M04-12 kể từ lúc Quá hạn.
- **Tự đóng sau bàn giao (Q-32, Q-37):** chỉ công việc Thường được tự chuyển Không thực hiện, với lý do "hệ thống đóng sau bàn giao". Việc này xảy ra khi bàn giao đầu tiên chứa công việc được ca sau xác nhận, và lúc xác nhận công việc vẫn đang Quá hạn. Công việc Quan trọng, Bắt buộc không tự đóng. Việc đã được người khác nhận ở ca sau cũng không tự đóng (Q-93, 13.5).
- **Trạng thái cuối (Q-38):** khi người cao tuổi chuyển trạng thái cuối (Kết thúc lưu trú, Qua đời, Hủy tiếp nhận), công việc Đến hạn / Quá hạn tự chuyển Không thực hiện với lý do trạng thái cuối, và cảnh báo quá hạn liên quan được đóng. Vắng mặt tạm thời vẫn đóng bằng tay.

Các quy tắc chi tiết của mục này mang mã BR-M04-24 → BR-M04-29 (8.11).

### 8.8. Hoạt động

Hoạt động có thể: giải trí; vận động; phục hồi; giao lưu; xem TV; vui chơi; đi dạo; hoạt động ngoài viện.

Quản lý: tên; loại; thời gian; địa điểm; người phụ trách; số lượng; đối tượng; người tham gia; điểm danh; kết quả. Hoạt động có thu phí có thể tạo chi phí phát sinh.

**Hoạt động định kỳ.** Hoạt động lặp lại được khai báo bằng mẫu lặp (ví dụ thể dục 08:00 thứ 2 đến thứ 6) để trưởng tầng tạo các buổi từ mẫu bằng một lệnh (BR-M04-21, Q-306). Người tham gia thường xuyên được đăng ký sẵn vào các buổi tạo từ mẫu. 

- **Buổi và địa điểm (Q-175):** mỗi lần diễn ra của một hoạt động là một **buổi**, duy nhất theo (hoạt động, thời điểm bắt đầu). Địa điểm của buổi trong viện là một phòng hoặc khu vực gắn tầng/khu vực (7.1); người phụ trách buổi là Trưởng tầng hoặc Nhân viên chăm sóc (hoặc Điều dưỡng). Hoạt động theo tầng do trưởng tầng của tầng quản lý; hoạt động toàn viện do trưởng tầng đã tạo hoặc trưởng tầng nơi đặt địa điểm của buổi quản lý. Mỗi hoạt động có dấu **hoạt động nhóm** (mặc định theo loại), là căn cứ chặn người mang dấu "nghi nhiễm" (BR-M04-15, Q-165); không còn dùng để cảnh báo nguy cơ cô lập (Q-407).
- **Mẫu lặp:** không tạo được buổi sau ngày kết thúc của mẫu; đổi mẫu có ngày áp dụng không sớm hơn hôm nay. Viện không có lịch ngày nghỉ hoạt động riêng; buổi rơi vào ngày không tổ chức được hủy có lý do.
- **Điểm danh:** với người có mặt, ghi mức độ tham gia (tích cực / bình thường / thụ động / bỏ giữa chừng), mức giao tiếp và tình trạng sau hoạt động. Lượt "bỏ giữa chừng" vẫn là Có mặt: tính phí, tính tham gia (Q-173). Người chưa đăng ký được thêm lúc điểm danh buổi trong viện nếu đủ điều kiện của BR-M04-15.
- **Buổi thiếu điểm danh (Q-169):** hết ngày của buổi mà đăng ký chưa có kết quả thì nhận kết quả **Không ghi nhận** (không tính phí, không là lượt tham gia); buổi chuyển Đã điểm danh kèm dấu "điểm danh không đủ", hoặc "Không điểm danh" nếu chưa có lượt nào; người phụ trách và trưởng tầng được báo. Kết quả sửa được bằng đính chính, gắn nhãn "ghi nhận muộn" theo CFG-M04-06.
- **Người mang dấu "nghi nhiễm" (Q-165):** không được đăng ký, điểm danh có mặt ở hoạt động nhóm và chuyến đi; đăng ký nhóm đã có tự hủy khi dấu được gắn; hoạt động cá nhân vẫn được, kèm cảnh báo.
- **Bán trú về muộn (Q-167, Q-176):** xem 3.4.
- **Tỷ lệ tham gia (Q-173):** số lượt Có mặt ÷ (số lượt Có mặt + số lượt Vắng vì từ chối, sức khỏe hoặc lý do khác); lượt vắng vì không có mặt tại viện, "Không ghi nhận" và đăng ký đã hủy không vào mẫu số.

### 8.9. Hoạt động ngoài viện

Trước khi đi: đánh giá khả năng tham gia; phân công người đi cùng; điểm danh; kiểm tra thuốc cần mang; ghi nhận thời gian rời viện.

Trong chuyến đi: theo dõi danh sách.

Khi trở về: điểm danh; cập nhật trạng thái; xử lý trường hợp thiếu người như sự cố.

- **Trưởng đoàn, người đi cùng, đánh giá (Q-161, Q-172):** trưởng đoàn là Trưởng tầng hoặc Nhân viên chăm sóc (hoặc Điều dưỡng); người đi cùng là nhân viên bất kỳ có ca chồng thời gian chuyến, kể cả Điều dưỡng. Trưởng tầng của tầng người cao tuổi đánh giá khả năng tham gia (Đạt / Không đạt kèm lý do), kể cả với chuyến toàn viện; Trưởng tầng tự cân nhắc khi đánh giá khả năng tham gia và phân công người đi cùng. Trưởng đoàn và người đi cùng giữ nhiệm vụ tới khi chuyến về, kể cả khi hết ca; giữa chuyến, trưởng đoàn được chuyển cho người đi cùng là Trưởng tầng, Nhân viên chăm sóc hoặc Điều dưỡng (Q-214); không còn ai đủ điều kiện thì trưởng tầng tạm chịu trách nhiệm và Quản lý viện được báo. Người đi cùng không có vai trò Trưởng tầng, Nhân viên chăm sóc hoặc Điều dưỡng chỉ có lệnh "Báo thiếu người" trong các lệnh của chuyến (quyền ghi sự cố vốn có).
- **Đăng ký và rời viện (Q-171):** đăng ký chuyến đóng khi người đầu tiên được điểm danh rời viện; người đã đăng ký được đi sau tới giờ về dự kiến. Chỉ người ở Đang lưu trú (bán trú: đã điểm danh đến) được điểm danh rời viện, sớm nhất trước giờ rời dự kiến CFG-M04-13. Rời viện bị chặn khi còn liều trong khoảng đi mà chưa có lần giao thuốc mang theo (11.3) hoặc quyết định "không mang thuốc" của Điều dưỡng (lệnh của Module 07; liều khi đó Tạm dừng như tạm vắng không mang thuốc). Chuyến bị hủy, hoặc người chuyển "Không đi" sau khi đã giao thuốc, thì điều dưỡng phụ trách được báo để ghi Nhận lại (Q-58). Chuyến dời sang ngày khác thì mọi đánh giá phải làm lại.
- **Người thân không đón thẳng từ điểm đến (Q-166):** 5.5 không có chuyển Hoạt động bên ngoài → Tạm vắng; người cao tuổi phải được điểm danh về viện trước, rồi mới Cho tạm vắng theo 14.3. Người chuyển viện hoặc qua đời trong chuyến được đánh dấu "rời đoàn", không bị tính là thiếu người.
- **Thiếu người:** trưởng đoàn, người đi cùng hoặc trưởng tầng "Báo thiếu người" được ngay trong chuyến; khi kết thúc điểm danh về, người chưa về và không rời đoàn chuyển "thiếu khi về". Lệnh "Báo thiếu người" ghi nhận sự cố khẩn cấp loại "đi lạc hoặc không trở về", nguồn "hoạt động ngoài viện"; với người "thiếu khi về", hệ thống tạo cảnh báo Khẩn cấp và trưởng đoàn hoặc trưởng tầng ghi nhận sự cố (Q-307). Hai lệnh này bắt buộc trực tuyến như kích hoạt sự cố khẩn cấp (8.6); mất kết nối thì gọi trưởng tầng để thực hiện thay.
- **Đính chính điểm danh rời/về (Q-170):** chỉ Trưởng tầng, có lý do; không đổi người, loại bản ghi; sửa thời điểm thực tế, hoặc "Hủy ghi nhận" khi chuyến chưa về (người bị ghi đi nhầm về lại Đang lưu trú, Module 04, 07, 08, 11 tính lại). Khi mọi bản ghi rời viện của chuyến đều bị Hủy ghi nhận, chuyến quay về Đã lên lịch, đăng ký mở lại theo quy tắc trước khi đi, và lịch xe (nếu có) quay về Đã đặt (7.7).
- **Dời chuyến dùng xe của viện:** bị chặn nếu lịch xe ở giờ mới chồng với lịch khác của cùng xe (BR-M03-16).
- **Chi phí:** với chuyến đi có thu phí, lượt có mặt là bản ghi điểm danh rời viện; ngày tính phí là ngày rời viện thực tế.

### 8.10. Theo dõi tinh thần

Ghi nhận: tâm trạng; giao tiếp; mức độ tham gia; hành vi bất thường; sở thích. Nếu bất thường kéo dài, có thể tạo cảnh báo.

Tâm trạng, hành vi bất thường được ghi qua công việc chăm sóc (8.6); mức độ tham gia và giao tiếp được ghi lúc điểm danh hoạt động; không có phiếu ghi tinh thần riêng. Sở thích gồm nhóm sở thích (danh mục liên kết loại hoạt động), mức (thích / không thích) và nguồn (BR-M01-14); mỗi nhóm có tối đa một mục hiện hành cho mỗi nguồn (người cao tuổi; từng người thân; nhân viên quan sát), mục cũ giữ trong lịch sử (Q-363); Trưởng tầng, Điều dưỡng, Nhân viên chăm sóc ghi trong phạm vi. Hồ sơ tinh thần tổng hợp các dữ liệu trên theo khoảng thời gian, chỉ để xem.

### 8.11. Quy tắc nghiệp vụ Module 04

**Lập công việc**

- **BR-M04-01:** **(Viết lại 2026-11-22, Q-439, áp dụng từ 2026-11-26 theo Q-453)** Trưởng tầng lập công việc **cho cả tháng** của tầng mình, sau khi lịch ca tháng của tầng đã công bố, và công bố công việc tháng trước ngày đầu tháng; nhân viên chỉ thấy công việc đã công bố. Trưởng tầng dùng lệnh "Chép từ kế hoạch" để có bản Nháp công việc tháng theo các mục của phiên bản kế hoạch Hiệu lực và phân công trong lịch ca, rồi xem, sửa và công bố; lệnh chỉ chạy khi Trưởng tầng bấm, hệ thống không tự lập (ngoại lệ có giới hạn của Q-307, Q-439, áp dụng từ 2026-11-26 theo Q-453). Người cao tuổi được phân vào tầng giữa tháng thì Trưởng tầng thêm lịch chăm sóc của người đó vào tháng, bắt đầu từ ngày muộn nhất trong: ngày hợp đồng có hiệu lực, ngày Hoàn tất tiếp nhận, ngày phiên bản kế hoạch có hiệu lực. Công việc phát sinh do Trưởng tầng hoặc Điều dưỡng trong ca tạo bất kỳ lúc nào. CFG-M04-01 không còn dùng. Người lập căn cứ kế hoạch chăm sóc (phiên bản đang hiệu lực), lịch đo, lịch ăn, hoạt động đã đăng ký và các việc theo dõi (sau ngã BR-M05-07, tiếp xúc BR-M05-10, hỗ trợ uống nước BR-M04-08, kiểm tra đầu ca và giám sát BR-M04-24) để lập công việc cho người đang có mặt hoặc dự kiến có mặt, ghi mục kế hoạch hoặc nguồn làm căn cứ; hệ thống không gợi ý hay chép sẵn công việc (Q-307). Lịch thuốc (Module 07) chỉ hiển thị chung trong checklist, không thành công việc. Ngày \[25\] hằng tháng (CFG-M04-14) hệ thống nhắc Trưởng tầng nếu công việc tháng sau của tầng chưa công bố; tới ngày đầu tháng vẫn chưa công bố thì báo Quản lý viện; hệ thống không tự công bố (Q-439, áp dụng từ 2026-11-26 theo Q-453).
- **BR-M04-02:** Với bán trú, công việc chỉ được lập sau khi điểm danh đến, và Trưởng tầng được báo khi người bán trú điểm danh đến (Q-444); khi điểm danh về, công việc Chưa đến hạn sau giờ về tự động chuyển Hủy (8.3).
- **BR-M04-03:** **(Sửa 2026-11-22, Q-439, áp dụng từ 2026-11-26 theo Q-453)** Khi phiên bản kế hoạch mới có hiệu lực, trong cùng lần chuyển hệ thống hủy các công việc Chưa đến hạn lập theo mục của phiên bản cũ, kể từ ngày hiệu lực, và báo Trưởng tầng rằng kế hoạch đã đổi; Trưởng tầng dùng "Chép từ kế hoạch" cho phần còn lại của tháng. Công việc đã Đến hạn, Quá hạn hoặc đã thực hiện không bị hủy hay sửa.
- **BR-M04-04:** Khi người cao tuổi chuyển sang Tạm vắng, Điều trị tại bệnh viện hoặc Hoạt động bên ngoài, công việc Chưa đến hạn trong khoảng thời gian vắng tự động chuyển Hủy (lý do: vắng mặt; 8.3).

**Thời hạn và mức quan trọng**

- **BR-M04-05:** Hết khung thời gian cho phép mà chưa hoàn thành thì công việc chuyển Quá hạn và hệ thống nhắc người thực hiện.
- **BR-M04-06:** Công việc Quan trọng quá hạn thì cảnh báo trưởng tầng. Công việc Bắt buộc (thuốc, đo chỉ số theo chỉ định, xoay trở) quá hạn thì tạo cảnh báo mức trung bình và bắt buộc ghi lý do khi đóng. "Cảnh báo trưởng tầng" với công việc Quan trọng là **thông báo** (Module 13) gửi Trưởng tầng, không tạo bản ghi cảnh báo của Module 05; chỉ công việc Bắt buộc tạo cảnh báo.
- **BR-M04-07:** Công việc chưa đóng khi kết thúc ca được người lập bàn giao xem và tự ghi vào bàn giao; hệ thống không lập sẵn mục (BR-M09-06).

**Kết quả kích hoạt quy tắc**

- **BR-M04-08:** Đến \[16:00\], nếu tổng lượng nước trong ngày dưới \[60%\] mục tiêu thì hệ thống tạo cảnh báo nhẹ; Người phụ trách ca quyết định lập công việc "hỗ trợ uống nước".
- **BR-M04-09:** \[3\] bữa liên tiếp ở mức "một phần", "không ăn" hoặc "bỏ bữa" thì hệ thống cảnh báo điều dưỡng và nhắc bác sĩ. Việc báo bác sĩ theo BR-M08-05, không gửi nhắc riêng.
- **BR-M04-10:** Kết quả đo chỉ số được so ngay với ngưỡng ở Module 06.
- **BR-M04-11:** Tâm trạng tiêu cực hoặc hành vi bất thường ghi nhận \[3\] ngày liên tiếp thì hệ thống tạo cảnh báo nhẹ.

**Thực hiện**

- **BR-M04-12:** Chỉ nhân viên được phân công hoặc trưởng tầng được ghi nhận công việc. Ghi nhận muộn hơn \[2 giờ\] so với thời điểm thực hiện bị gắn nhãn "ghi nhận muộn"; với bản ghi đồng bộ sau khi mất kết nối, hệ thống so theo thời điểm ghi trên thiết bị, không theo thời điểm đồng bộ.
- **BR-M04-13:** Khi nhân viên vắng ca, công việc của họ chuyển thành công việc chung của tầng để trưởng tầng phân lại.
- **BR-M04-14:** Công việc đã Hoàn thành không sửa kết quả trực tiếp; sửa sai bằng bản ghi đính chính có lý do. Khi ca của công việc còn diễn ra, người đã ghi kết quả được ghi nhận lại (bản đính chính kèm lý do); hết ca thì người ghi không tự đính chính nữa (Q-455).

**Hoạt động**

- **BR-M04-15:** Hệ thống chặn đăng ký khi hoạt động đã đủ số lượng tối đa hoặc khi khu vực đang bị khoanh vùng (BR-M05-11). Hệ thống không có cờ hay chỉ định hạn chế hoạt động gắn cho người cao tuổi (Q-287); hạn chế hoạt động (nếu có) do Bác sĩ ghi trong nhận xét đánh giá, người đăng ký tự đối chiếu. Hệ thống cũng chặn đăng ký hoạt động nhóm và chuyến đi của người mang dấu "nghi nhiễm" (9.6), và tự hủy các đăng ký đó khi dấu được gắn. Gỡ dấu không khôi phục đăng ký đã hủy.
- **BR-M04-16:** Khi điểm danh rời viện cho hoạt động ngoài viện, người tham gia chuyển sang Hoạt động bên ngoài; liều thuốc trong khoảng đi chuyển "Mang theo" và giao cho người đi cùng ghi nhận. Liều Mang theo chỉ do Điều dưỡng ghi nhận (11.3): điều dưỡng đi cùng ghi tại chỗ, không có thì điều dưỡng phụ trách ghi theo báo lại. Rời viện bị chặn khi chưa xử lý thuốc cần mang (8.9).
- **BR-M04-17:** Quá giờ về dự kiến \[30 phút\] mà chưa điểm danh về thì cảnh báo trưởng đoàn và trưởng tầng. Khi kết thúc điểm danh về mà thiếu người thì hệ thống tạo cảnh báo Khẩn cấp; trưởng đoàn hoặc trưởng tầng ghi nhận sự cố (Q-307). "Cảnh báo" ở đây là thông báo mức Trung bình (Module 13), không phải cảnh báo của Module 05; quá giờ về dự kiến cộng hai lần CFG-M04-07 mà chưa kết thúc điểm danh về và chưa gia hạn thì báo thêm Quản lý viện. Trưởng đoàn hoặc trưởng tầng gia hạn giờ về được, có lý do. Sự cố thiếu người thuộc loại "đi lạc hoặc không trở về", mức mặc định Khẩn cấp; lệnh "Báo thiếu người" trong chuyến (8.9) là lệnh ghi nhận sự cố này.
- **BR-M04-18:** Lượt Có mặt ở hoạt động có thu phí là sự kiện tính phí (BR-M11-01); lượt Vắng và "Không ghi nhận" thì không. Đính chính hủy lượt Có mặt thì chi phí đã lập được hủy hoặc điều chỉnh theo 15.6.

**Kế hoạch chăm sóc**

- **BR-M04-19:** Phiên bản kế hoạch đang hiệu lực không sửa được. Phiên bản mới chỉ có hiệu lực khi được người có quyền Duyệt kế hoạch chăm sóc (2.4) duyệt; từ ngày hiệu lực, công việc được lập theo phiên bản mới (BR-M04-01, 03).
- **BR-M04-20:** Khi đánh giá lại (BR-M01-03) hoặc sự cố ngã (BR-M05-07) xảy ra, khi phụ lục đổi mức chăm sóc có hiệu lực (6.6), hoặc khi Bác sĩ ghi lựa chọn "ở lại viện chăm sóc giảm nhẹ" (9.5), hệ thống báo điều dưỡng phụ trách và người có quyền Duyệt kế hoạch chăm sóc để xem xét kế hoạch. Hệ thống lưu yêu cầu xem xét kế hoạch (không hạn, không leo thang); yêu cầu đóng khi một bản kế hoạch lập sau lần phát sinh được duyệt, hoặc khi người có quyền Lập hay Duyệt kế hoạch chọn "Không cần thay đổi" kèm lý do (**sửa 2026-11-26, Q-457**, thay câu "không tạo yêu cầu" của Q-306). Đánh giá đầu vào được xác nhận có ít nhất một nhu cầu chăm sóc mà người cao tuổi chưa có kế hoạch Hiệu lực cũng tạo yêu cầu; không có nhu cầu thì người cao tuổi theo lịch chung của viện. "Đánh giá lại" ở đây là lần đánh giá lại được xác nhận có mức chăm sóc hoặc tập nhu cầu chăm sóc khác lần đánh giá Đã xác nhận trước đó; chỉ đổi nhu cầu cũng được báo. Phụ lục đổi mức được áp dụng không báo lại khi đã có phiên bản kế hoạch lập sau lần báo từ đánh giá lại (Q-423).

**Hoạt động định kỳ và đời sống tinh thần**

- **BR-M04-21:** Trưởng tầng tạo buổi từ mẫu hoạt động định kỳ bằng lệnh "Tạo buổi từ mẫu" cho khoảng ngày tự chọn; buổi đã có cùng thời điểm không bị tạo trùng. Thay đổi mẫu chỉ ảnh hưởng các buổi chưa diễn ra; buổi đã điểm danh giữ nguyên. Người tham gia thường xuyên chỉ được đăng ký sẵn khi đủ điều kiện của BR-M04-15; người không đủ được báo cho trưởng tầng. Buổi đã hủy thủ công không được tạo lại từ mẫu.
- **BR-M04-22:** *(Bỏ theo Q-407)* Hệ thống không đếm chuỗi ngày không tham gia hoạt động nhóm và không tạo cảnh báo "nguy cơ cô lập"; nhân viên tự theo dõi người cao tuổi ít tham gia và báo cáo khi thấy cần (tỷ lệ tham gia, số buổi đã tham gia vẫn xem được ở 8.8, 18.2).

**Giám sát chất lượng chăm sóc**

- **BR-M04-23:** Mỗi ca, người kiểm tra (Trưởng tầng được giao, hoặc Người phụ trách ca theo đoạn dưới) lập danh sách kiểm tra chất lượng rồi kiểm tra lại (Đạt / Không đạt + ghi chú). Kết quả Không đạt thì người kiểm tra lập công việc làm lại cho ca hiện tại và được ghi vào báo cáo chất lượng theo nhân viên (18.2). Bản ghi gốc của công việc không bị sửa. Cách chọn: người kiểm tra tự chọn công việc Hoàn thành hoặc Hoàn thành trễ của ca, đủ ít nhất \[5%\] (CFG-M04-11; làm tròn lên, tối thiểu 1); hệ thống không chọn mẫu, chỉ kiểm tra tỷ lệ (Q-307). Tới mốc CFG-M09-04 trước khi kết ca mà ca chưa có danh sách thì hệ thống nhắc người kiểm tra (Q-306). Hạn kiểm tra là hết ca; mục chưa kiểm tra thành "Quá hạn kiểm tra" và Quản lý viện được báo; trưởng tầng được giao ghi được trong thời gian ca dù không có tên trong ca. Công việc làm lại thuộc chính ca đó. Không chọn: công việc do chính trưởng tầng được giao thực hiện (không có người kiểm tra thay), liều thuốc, công việc đã bị hủy ghi nhận, công việc ngoại tuyến đồng bộ sau khi ca đã kết thúc. Chỉ Trưởng tầng được giao của tầng ghi kết quả; Người phụ trách ca không có quyền này. Tỷ lệ Đạt = Đạt ÷ (Đạt + Không đạt). Với ca mà Trưởng tầng được giao của tầng không có tên trong ca (ví dụ ca đêm), Người phụ trách ca của tầng trong ca đó cũng ghi được kết quả; Trưởng tầng vẫn ghi được như trên. Trong ca này, công việc do chính Người phụ trách ca thực hiện không được chọn vào mẫu (như Q-168). Báo cáo chất lượng ghi người kiểm tra là Trưởng tầng hay Người phụ trách ca. "Ca không có Trưởng tầng được giao" là ca mà Trưởng tầng được giao của tầng (a) không có tên trong lịch ca đã công bố, hoặc (b) có tên nhưng đã được ghi nhận vắng ca hoặc có nghỉ đột xuất đã duyệt cho ca đó (13.2, 13.4); ở trường hợp (b) quyền của Người phụ trách ca bắt đầu từ lúc bản ghi vắng hoặc quyết định duyệt có hiệu lực. Người phụ trách ca không ghi kết quả cho công việc do chính mình thực hiện, kể cả công việc đã vào mẫu trước đó. Việc loại công việc của Người phụ trách ca khỏi mẫu xét theo người giữ nhiệm vụ tại lúc công việc hoàn thành và không xét lại khi nhiệm vụ được chuyển giữa ca. Ca không có Trưởng tầng được giao mà cũng không có Người phụ trách ca thì mẫu vẫn được lập; mục hết ca chưa kiểm tra thành "Quá hạn kiểm tra" với lý do "ca không có người kiểm tra", tính riêng trong báo cáo.
- **BR-M04-24:** "Kiểm tra đầu ca" và "giám sát" (8.5) là hai loại công việc chuyên môn của danh mục, được lập mỗi loại một lần mỗi ca cho mỗi điều dưỡng có phân công trong ca, gắn tầng/khu vực của ca.
- **BR-M04-25:** **(Sửa 2026-11-22, Q-439, áp dụng từ 2026-11-26 theo Q-453)** Công việc được Trưởng tầng lập theo tháng; mỗi công việc vẫn thuộc đúng một ca (ca chứa thời điểm dự kiến) và có người thực hiện theo phân công của ca đó. Với tần suất "mỗi N giờ", chuỗi thời điểm dự kiến của mỗi ngày bắt đầu lại từ mốc giờ bắt đầu và lặp mỗi N giờ tới hết ngày đó, không nối sang ngày sau.
- **BR-M04-26:** Công việc lập khi khung thời gian đã qua vẫn lập được và chuyển thẳng Đến hạn hoặc Quá hạn; lập lại không tạo trùng (DBR-12). Bộ lập lịch gián đoạn thì các lần nhắc bị dồn được gộp thành một lần cho mỗi người nhận.
- **BR-M04-27:** Khi mất kết nối, thiết bị vẫn cho xem checklist đã tải lần gần nhất kèm dấu "chưa cập nhật" và cho ghi tạm; khi đồng bộ, bản ghi cho công việc đã Hủy hoặc đã được đóng bị từ chối đóng lần hai, người ghi được báo và nội dung được giữ để chuyển thành đính chính hoặc "Ghi nhận phát sinh"; với công việc đã bị hệ thống đóng vì người cao tuổi chuyển trạng thái cuối, bản ghi có thời điểm thực hiện trước thời điểm đó được nhận dưới dạng "Ghi nhận phát sinh", sau thời điểm đó thì bị từ chối.
- **BR-M04-28:** Đổi phân công chăm sóc giữa ca thì công việc chưa đóng của người cao tuổi đó trong ca được gán lại cho người được phân công mới, hoặc thành công việc chung nếu không còn ai; lập công việc theo phiên bản kế hoạch mới không tạo trùng công việc đã có cho cùng mục và thời điểm; ca không có ai đủ điều kiện thực hiện thì báo Trưởng tầng.
- **BR-M04-29:** Nhắc quá hạn cho một công việc chỉ gửi một lần; các bước sau theo leo thang của BR-M04-06.

## 9. Module 05 – Sự cố và cảnh báo

### 9.1. Nguồn phát sinh

Sự cố có thể phát sinh từ: chăm sóc; ăn uống; thuốc; vận động; hoạt động; đi lại; điều trị; hoạt động ngoài viện; phục vụ sai suất ăn (BR-M08-14); đồ gửi (thất lạc, hư hỏng; BR-M12-02), kể cả khi đồ mất lúc người cao tuổi đang ở ngoài viện.

Cảnh báo có thể được tạo tự động từ: chỉ số vượt ngưỡng; công việc quá hạn; bỏ ăn; từ chối thuốc; hành vi bất thường. Người cao tuổi tạo cảnh báo bằng nút SOS (BR-M05-27, Q-369). Nhân viên tạo cảnh báo bằng nút hỗ trợ khẩn cấp (BR-M05-29, Q-375).

**Phân biệt:** Cảnh báo là tín hiệu do hệ thống hoặc nhân viên phát hiện, cần xem xét. Sự cố là sự việc đã xảy ra cần xử lý và lưu hồ sơ. Một cảnh báo có thể được chuyển thành sự cố; sự cố có thể được tạo trực tiếp.

### 9.2. Ghi nhận

Bao gồm: người cao tuổi; thời gian; địa điểm; hoạt động; người phát hiện; mô tả; mức độ; xử lý ban đầu; người được thông báo. Cảnh báo loại "Nhân viên yêu cầu hỗ trợ" (BR-M05-29) là trường hợp duy nhất được không gắn người cao tuổi; khi đó cảnh báo gắn tầng, nơi và vị trí do người bấm gửi.

Mỗi loại trong danh mục loại sự cố có dấu "không thuộc sức khỏe" do Quản lý viện đặt, mặc định bật cho đồ gửi thất lạc, đồ gửi hư hỏng, cơ sở vật chất; đổi dấu được ghi nhật ký. Dấu quyết định Hành chính có thấy số liệu của loại sự cố đó trên báo cáo, dashboard hay không (19.3).

### 9.3. Mức độ

| Mức độ     | Ví dụ                            | Xử lý                                   | Thời hạn tiếp nhận |
| ---------- | -------------------------------- | --------------------------------------- | ---------------------------- |
| Nhẹ        | Bỏ bữa, khó ngủ                  | Nhân viên ghi nhận, điều dưỡng theo dõi | Trong ca                     |
| Trung bình | Chỉ số bất thường, từ chối thuốc | Điều dưỡng xử lý, báo bác sĩ khi cần    | \[15 phút\]                  |
| Khẩn cấp   | Ngã, mất ý thức, khó thở         | Kích hoạt quy trình khẩn cấp            | Ngay lập tức                 |

Sự cố ngã có mức mặc định là Khẩn cấp. Người ghi được chọn mức thấp hơn, kèm lý do. Tác động của BR-M05-07 áp cho mọi sự cố ngã, bất kể mức.

Cột "Xử lý" mô tả người làm việc chuyên môn. Người tiếp nhận ban đầu của cảnh báo ở mọi mức là Điều dưỡng phụ trách; chuỗi leo thang theo BR-M05-01.

**Danh mục loại sự cố khởi tạo (Q-398):**

Bên cạnh sự cố ngã (`NGA`, mức mặc định Khẩn cấp), đồ gửi thất lạc (`DO_GUI_THAT_LAC`), đồ gửi hư hỏng (`DO_GUI_HU_HONG`) và cơ sở vật chất (`CO_SO_VAT_CHAT`), hệ thống khởi tạo danh mục các loại sự cố lâm sàng & chăm sóc:

| Mã sự cố | Tên loại sự cố | Ưu tiên xử lý mặc định (`defaultPriority`) | Ngoài sức khỏe (`nonHealth`) | Cho phép không gắn NCT (`allowsNoResident`) |
|---|---|---|---|---|
| `KHO_THO_MAT_Y_THUC` | Khó thở cấp hoặc mất ý thức | `CRITICAL` (Khẩn cấp) | `false` | `false` |
| `THUOC` | Sự cố liên quan đến sử dụng thuốc | `MEDIUM` (Trung bình) | `false` | `false` |
| `AN_UONG` | Sặc/nghẹn thức ăn, nghi tắc đường thở | `CRITICAL` (Khẩn cấp) | `false` | `false` |
| `PHUC_VU_SAI_SUAT_AN` | Phục vụ sai suất ăn hoặc chế độ ăn | `MEDIUM` (Trung bình) | `false` | `false` |
| `HANH_VI` | Kích động, gây gổ liên quan đến người cao tuổi | `MEDIUM` (Trung bình) | `false` | `false` |
| `CHAN_THUONG_KHAC` | Chấn thương khác ở người cao tuổi | `MEDIUM` (Trung bình) | `false` | `false` |
| `KHAC` | Sự cố sức khỏe/chăm sóc khác của người cao tuổi | `MEDIUM` (Trung bình) | `false` | `false` |

*Quy tắc triển khai:*
- Mức mặc định là **ưu tiên xử lý ban đầu**, không phải mức tổn thương thực tế.
- Khi tạo sự cố, hệ thống điền mức mặc định; nhân viên có thẩm quyền được điều chỉnh, bắt buộc ghi lý do và lưu lịch sử.
- Tình huống nguy kịch được xử lý ngay theo quy trình cấp cứu, không chờ hoàn tất biểu mẫu.
- `nonHealth = false`: thuộc phạm vi sức khỏe, an toàn hoặc chăm sóc người cao tuổi.
- `allowsNoResident = false`: bắt buộc gắn ít nhất một người cao tuổi liên quan.
- `KHAC` bắt buộc nhập mô tả và xác nhận lại mức ưu tiên. Sự cố vận hành không liên quan người cao tuổi phải dùng loại riêng.
- Các giá trị trên dùng làm chuẩn cấu hình khởi tạo; các quy tắc đánh giá y khoa hoặc tự động nâng/hạ mức chưa được xác định thì để cấu hình riêng, không tự đặt.

### 9.4. Quy trình

Phát hiện → Ghi nhận → Đánh giá → Xử lý → Thông báo → Theo dõi → Đóng.

**Vòng đời cảnh báo:**

```mermaid
stateDiagram-v2
    [*] --> Moi
    Moi --> DaTiepNhan
    Moi --> LeoThang: quá hạn tiếp nhận
    LeoThang --> LeoThang: lên cấp kế tiếp
    LeoThang --> DaTiepNhan
    DaTiepNhan --> DangXuLy
    DangXuLy --> DaDong
    DangXuLy --> ChuyenSuCo
    Moi --> ChuyenSuCo: kích hoạt khẩn cấp
    LeoThang --> ChuyenSuCo: kích hoạt khẩn cấp
    DaTiepNhan --> ChuyenSuCo: kích hoạt khẩn cấp
    Moi --> DaDong: nguồn đã xử lý
    LeoThang --> DaDong: nguồn đã xử lý
    DaTiepNhan --> DaDong: nguồn đã xử lý
    DaDong --> [*]
    ChuyenSuCo --> [*]
```

Đóng cảnh báo bắt buộc có kết quả xử lý. **(Sửa 2026-11-22, Q-442)** Chỉ Trưởng tầng (tầng của người cao tuổi) và Bác sĩ đóng cảnh báo, khi thấy vấn đề đã ổn; không giới hạn thời gian theo dõi. Điều dưỡng, Người phụ trách ca tiếp nhận, xử lý và ghi theo dõi, không đóng. Hệ thống chỉ tự đóng cảnh báo sinh từ công việc hoặc liều thuốc quá hạn khi việc, liều đó đã được làm, và cảnh báo của người cao tuổi chuyển trạng thái cuối; cảnh báo về tình trạng sức khỏe (vượt ngưỡng, xu hướng, uống nước thiếu, ăn kém kéo dài, tâm trạng, tạo thủ công) luôn do người đóng. Vấn đề lặp lại sau khi đóng thì tạo cảnh báo mới. Cảnh báo từ nút SOS và nút hỗ trợ khẩn cấp thuộc luồng khẩn cấp riêng, giữ quy tắc đóng hiện hành (gác lại, chủ dự án 2026-11-22).

**Theo dõi cảnh báo (Q-443).** Trong lúc cảnh báo đang mở, Điều dưỡng, Nhân viên chăm sóc chăm sóc người đó trong ca ghi kết quả theo dõi vào cảnh báo (lần đo mới, nhận xét); ghi theo dõi không đổi trạng thái cảnh báo. Checklist của mọi ca hiện nhãn "Đang theo dõi" (8.5); hệ thống không tự tạo công việc theo dõi.

Bảng dưới nêu lệnh, sự kiện và người thực hiện của từng chuyển; "đang mở" là Mới, Leo thang, Đã tiếp nhận, Đang xử lý.

| Trạng thái | Lệnh / sự kiện | Trạng thái mới | Người thực hiện |
| --- | --- | --- | --- |
| — | Tạo cảnh báo; cùng khóa loại đang mở thì gộp (BR-M05-02; lần báo thủ công sau giữ người báo, thời điểm, mô tả trong lịch sử cảnh báo, Q-463) | Mới | Hệ thống; Trưởng tầng, Bác sĩ, Điều dưỡng; Người cao tuổi (nút SOS, BR-M05-27); nhân viên (nút hỗ trợ khẩn cấp, BR-M05-29) |
| Mới, Leo thang | Quá hạn tiếp nhận, chưa ở cấp cao nhất (BR-M05-01) | Leo thang (lên cấp kế tiếp) | Bộ lập lịch |
| Mới, Leo thang | Tiếp nhận | Đã tiếp nhận | Điều dưỡng, Trưởng tầng, Bác sĩ; Quản lý viện chỉ ở Leo thang cấp 2 (Q-71) |
| Đã tiếp nhận | Giao người phụ trách | Đã tiếp nhận | Quản lý viện, khi là người phụ trách |
| Đã tiếp nhận | Bắt đầu xử lý | Đang xử lý | Người phụ trách |
| Đã tiếp nhận, Đang xử lý | Ghi đã tới nơi (cảnh báo từ nút SOS hoặc nút hỗ trợ khẩn cấp; BR-M05-30) | Giữ nguyên | Người tiếp nhận, người phụ trách |
| Đang mở | Ghi kết quả theo dõi (Q-443) | Giữ nguyên | Điều dưỡng, Nhân viên chăm sóc trong phạm vi phân công; Trưởng tầng, Bác sĩ |
| Đang xử lý | Đóng cảnh báo (bắt buộc kết quả) | Đã đóng | Trưởng tầng (tầng của người cao tuổi), Bác sĩ (Q-442) |
| Đang xử lý | Chuyển sự cố | Chuyển sự cố | Điều dưỡng, Trưởng tầng, Bác sĩ |
| Mới, Leo thang, Đã tiếp nhận | Kích hoạt khẩn cấp từ cảnh báo (Q-67) | Chuyển sự cố | Điều dưỡng, Trưởng tầng, Bác sĩ |
| Đang mở | Gắn vào sự cố đang mở của cùng người cao tuổi (cảnh báo Khẩn cấp chỉ gắn vào sự cố Khẩn cấp; người thực hiện chọn, hệ thống không tự gộp; không tạo sự cố, không đổi trạng thái, mức của sự cố; người thực hiện thành người tham gia xử lý; Q-463) | Chuyển sự cố | Điều dưỡng, Trưởng tầng, Bác sĩ |
| Mới, Leo thang | Rút yêu cầu (cảnh báo từ nút hỗ trợ khẩn cấp, chưa ai tiếp nhận; BR-M05-29) | Đã đóng | Người gửi |
| Mới, Leo thang, Đã tiếp nhận | Đóng hoặc chuyển sự cố bằng một lệnh (cảnh báo từ nút hỗ trợ khẩn cấp; ghi kèm Tiếp nhận, Bắt đầu xử lý; BR-M05-29) | Đã đóng / Chuyển sự cố | Người gửi có quyền xử lý |
| Đang mở | "Tôi đến giúp" (cảnh báo từ nút SOS, nút hỗ trợ khẩn cấp; BR-M05-29) | Giữ nguyên | Người nhận khác người tiếp nhận |
| Đang mở | Mọi nguồn đã được xử lý, theo yêu cầu của module nguồn; chỉ cảnh báo quá hạn của công việc, liều thuốc và khi người cao tuổi chuyển trạng thái cuối (Q-442) | Đã đóng | Hệ thống |
| Đang mở | Nâng mức / hạ mức (hạ từ Khẩn cấp: chỉ Bác sĩ); bàn giao ca được xác nhận (BR-M05-05) | Giữ nguyên | Điều dưỡng, Trưởng tầng, Bác sĩ; Hệ thống |

Cảnh báo đã ở cấp 2 mà vẫn chưa tiếp nhận thì không leo thang thêm và mang dấu "đã leo thang tối đa". Cảnh báo mang dấu này được nhắc lại mức Trung bình cho Quản lý viện và Trưởng tầng của tầng người cao tuổi, mỗi khoảng bằng thời hạn tiếp nhận của mức cảnh báo (CFG-M05-01 với mức Trung bình; hết ca với mức Nhẹ), tới khi có người tiếp nhận. Lần nhắc lại không phải một lần leo thang: không đổi cấp, không ghi vào lịch sử leo thang và không tính vào chỉ tiêu "số lần leo thang" (18.3); hệ thống chỉ ghi lịch sử lần nhắc. Với mức Nhẹ, lần nhắc gửi khi hết mỗi ca của tầng và không thay việc người lập bàn giao ghi cảnh báo vào bàn giao (BR-M05-05, Q-312); tầng không có Trưởng tầng thì người nhận thay theo mục 17.

**Vòng đời sự cố.** Nội dung ghi nhận và diễn biến của sự cố là dữ liệu nhóm 3 (chỉ ghi thêm, sửa bằng đính chính); trạng thái xử lý đi theo bảng dưới.

| Trạng thái | Lệnh / sự kiện | Trạng thái mới | Người thực hiện |
| --- | --- | --- | --- |
| — | Ghi nhận sự cố (kể cả lệnh "Báo thiếu người" của chuyến đi); hệ thống không tự tạo sự cố (Q-307) | Mới | Mọi nhân viên (BR-M15-01) |
| — | Chuyển sự cố / Kích hoạt khẩn cấp từ cảnh báo | Đang xử lý | Điều dưỡng, Trưởng tầng, Bác sĩ |
| Mới | Tiếp nhận xử lý | Đang xử lý | Điều dưỡng, Trưởng tầng, Bác sĩ |
| Mới | Giao người xử lý (bắt buộc ghi chú; Q-339) | Đang xử lý | Trưởng tầng, Bác sĩ, Quản lý viện |
| Đang xử lý, Đang theo dõi | Giao người xử lý khác (bắt buộc ghi chú; Q-339) | Giữ nguyên | Người xử lý hiện tại, Trưởng tầng, Bác sĩ, Quản lý viện |
| Mới | Quá hạn tiếp nhận | Mới (cấp leo thang tăng) | Bộ lập lịch |
| Đang xử lý | Chuyển theo dõi; có ít nhất một diễn biến đánh giá và một diễn biến xử lý | Đang theo dõi | Điều dưỡng, Trưởng tầng, Bác sĩ |
| Đang theo dõi | Mở lại xử lý (bắt buộc lý do) | Đang xử lý | Điều dưỡng, Trưởng tầng, Bác sĩ |
| Đang xử lý, Đang theo dõi | Đóng sự cố (bắt buộc kết quả, BR-M05-09) | Đã đóng | Mức Nhẹ: Điều dưỡng, Trưởng tầng, Bác sĩ; mức Trung bình, Khẩn cấp: Điều dưỡng hoặc Bác sĩ |
| Mới, Đang xử lý, Đang theo dõi, Đã đóng | Đính chính "Hủy ghi nhận"; nguồn đồ gửi bị hủy ghi nhận | Đã hủy | Người được đính chính (1.5); Hệ thống |

Ghi diễn biến, nâng/hạ mức, chuyển viện và đính chính đổi loại không đổi trạng thái. Đã đóng và Đã hủy là trạng thái cuối (trừ đính chính). Sự cố lây nhiễm không đóng được khi vùng khoanh vùng liên quan còn hiệu lực. Quản lý viện không xử lý, không đóng sự cố (Q-71).

**Việc tiếp theo của sự cố (Q-463).** Trưởng tầng, Điều dưỡng giao việc tiếp theo cho sự cố đang mở bằng công việc phát sinh (8.2) có căn cứ là sự cố: nội dung, thời điểm, mức quan trọng, người làm hoặc việc chung của tầng; hệ thống không tự lập (Q-306, Q-307). Sự cố đã đóng, đã hủy hoặc của người khác thì chặn. Chi tiết sự cố hiện các việc này cùng việc theo dõi sau ngã kèm người làm, hạn, trạng thái, kết quả. Bàn giao ca hiện "Chưa ghi việc tiếp theo" khi sự cố đang mở không có việc nào chưa đóng. Đóng sự cố khi còn việc chưa xong chỉ nhắc, không chặn, không hủy việc; phòng ngừa lâu dài ghi ở kế hoạch chăm sóc.

**Phân công người xử lý (Q-339).** Sau khi ghi nhận và phân loại mức, sự cố được phân công theo một trong hai cách: người có quyền tự "Tiếp nhận xử lý", hoặc Trưởng tầng, Bác sĩ, Quản lý viện "Giao người xử lý". Người được giao là Điều dưỡng, Trưởng tầng hoặc Bác sĩ có quyền với người cao tuổi đó; lệnh bắt buộc ghi chú, ghi lịch sử phân công. Giao từ Mới thì sự cố chuyển Đang xử lý và dừng leo thang; giao lại khi Đang xử lý hoặc Đang theo dõi thì đổi người xử lý, trạng thái giữ nguyên. Người được giao nhận thông báo theo mức của sự cố. Giao người xử lý không phải xử lý nên Quản lý viện được thực hiện (Q-71).

- **Cảnh báo Khẩn cấp không tự tạo sự cố (Q-67):** hệ thống báo đồng thời cho Điều dưỡng phụ trách, Người phụ trách ca, Bác sĩ trực và Trưởng tầng. Người tiếp nhận chọn "Kích hoạt khẩn cấp từ cảnh báo" khi cần. Người liên hệ chính chỉ được báo khi có sự cố Khẩn cấp.
- **Nút SOS (Q-369):** người nhận như cảnh báo Khẩn cấp ở trên; khi người cao tuổi đang ở Hoạt động bên ngoài (đã điểm danh rời viện, chưa điểm danh về, 8.9) thì thêm trưởng đoàn và người đi cùng. Người thân không được báo khi người cao tuổi bấm nút; chỉ được báo khi có sự cố Khẩn cấp. Ứng dụng của người cao tuổi hiện "Đã gửi", rồi tên người đã tiếp nhận. Sau khi gửi, người cao tuổi có thể chọn nhanh nơi đang ở (phòng mình, nhà vệ sinh, hành lang, phòng sinh hoạt chung, sân, khác), không bắt buộc; ứng dụng gửi kèm vị trí GPS theo BR-M05-28 (Q-373). Người tiếp nhận ghi đã tới nơi khi tới (BR-M05-30, Q-374). Nhân viên tới nơi rồi xử lý như mọi cảnh báo: đóng kèm kết quả, chuyển sự cố hoặc kích hoạt khẩn cấp. Nút bổ sung, không thay chuông gọi đầu giường hay lịch kiểm tra phòng. Cách kích hoạt (Q-372): chạm nút một lần, ứng dụng đếm ngược 3 giây kèm nút Hủy lớn; hết 3 giây mà không Hủy, hoặc chạm nút lần nữa trong lúc đếm, thì gửi; Hủy thì không gửi gì tới hệ thống.
- **Nút hỗ trợ khẩn cấp của nhân viên (Q-375, Q-463):** nhân viên bấm trên app nhân viên hoặc web khi cần người tới giúp ngay (ngừng tim hoặc ngất, ngã, kích động hoặc bạo lực, khác). Hệ thống tạo cảnh báo Khẩn cấp loại "Nhân viên yêu cầu hỗ trợ", không tự tạo sự cố (Q-67); người nhận là Người phụ trách ca, Bác sĩ trực và nhân viên đang trong ca ở tầng xảy ra (BR-M05-29). Nút này khác nút SOS của người cao tuổi. Cháy không thuộc nút này mà theo quy trình phòng cháy của viện.
- **Quản lý viện (Q-71):** được tiếp nhận cảnh báo ở Leo thang cấp 2 rồi giao người phụ trách; được ghi nhận sự cố, kích hoạt khẩn cấp và giao người xử lý sự cố (Q-339). Quản lý viện không xử lý, không đóng cảnh báo hay sự cố.
- **Nguồn của cảnh báo đã Chuyển sự cố được xử lý (Q-76):** ví dụ liều được đính chính thành Đã dùng. Cảnh báo giữ trạng thái Chuyển sự cố; hệ thống thêm diễn biến "nguồn đã được xử lý" vào sự cố và báo người xử lý. Sự cố không tự đóng; người có quyền đóng kèm kết quả.
- **Sự cố bị hủy hoặc đổi loại (Q-73):**
  - Sự cố hủy chuyển Đã hủy (trạng thái cuối). Các tác động tự động đã tạo không tự thu hồi; hệ thống gửi Điều dưỡng phụ trách và Bác sĩ danh sách để đóng bằng lệnh riêng.
  - Đổi loại sang Ngã (hoặc lây nhiễm) tạo ngay tác động của loại mới; đổi loại khỏi Ngã được xử lý như hủy.

### 9.5. Quy trình khẩn cấp

Người phát hiện phải kích hoạt quy trình ngay theo quy định của cơ sở.

Hệ thống ghi nhận: thời gian phát hiện; người xử lý; hành động đã thực hiện; thời gian gọi hỗ trợ/cấp cứu; kết quả; người được thông báo. Thời gian gọi cấp cứu ghi qua nút "Gọi 115" (BR-M05-31, Q-376) hoặc nhập tay khi gọi bằng máy khác.

Nếu cần chuyển viện: Sự cố → Chuyển viện → Điều trị tại bệnh viện. Lệnh Chuyển viện in phiếu tóm tắt chuyển viện (PDF) để gửi kèm người cao tuổi và đính kèm được giấy tờ của bệnh viện (BR-M05-32, Q-383).

- **Không có Bác sĩ trực (Q-74):** khi có khẩn cấp mà ca hiện tại không có Bác sĩ trực, mọi Bác sĩ đang hoạt động của cơ sở nhận thông báo song song. Sự cố hoặc cảnh báo gắn dấu "không có Bác sĩ trực tại thời điểm", và Quản lý viện được báo.
- **Người ngoài nhóm chăm sóc chưa có bản đồng ý (Q-72):** người liên hệ chính không có bản đồng ý bao gồm mình chỉ nhận thông tin tối thiểu ("có tình huống khẩn cấp liên quan [họ tên người cao tuổi]…"). Người trong danh sách tiếp xúc chỉ được báo "có thể đã tiếp xúc tại [khu vực, khoảng thời gian], đề nghị làm theo hướng dẫn". Không nêu danh tính hay tình trạng của người nghi nhiễm.
- **Thông tin vượt phạm vi đồng ý (Q-354):** thông tin về người cao tuổi chỉ được gửi người thân ngoài phạm vi bản đồng ý (5.1) trong các trường hợp: thông báo Khẩn cấp tới người liên hệ chính, nội dung tối thiểu (Q-96, Q-72); báo danh sách tiếp xúc khi nghi nhiễm (Q-72); xác nhận lại nguyện vọng khi nguy kịch (BR-M05-16); chuyển viện, Điều trị tại bệnh viện (5.6); qua đời (6.8, nguyên nhân theo BR-M02-21). Căn cứ: Luật Bảo vệ dữ liệu cá nhân Điều 19 khoản 1 điểm a. Bản ghi gửi (BR-M10-06) ghi trường hợp áp dụng. Trường hợp mới phải mở Q mới.

Khi kích hoạt quy trình khẩn cấp, hệ thống hiển thị ngay cho người xử lý một **thẻ thông tin khẩn cấp**: nguyện vọng chăm sóc cuối đời (5.2), nguyện vọng khi điều trị (BR-M01-16), dị ứng đang hiệu lực, thuốc đang dùng, bệnh nền, người liên hệ chính và số điện thoại. Người xử lý xác nhận đã xem nguyện vọng cuối đời trước khi ghi nhận các biện pháp hồi sức.

**Khi người cao tuổi nguy kịch.** Bác sĩ ghi **dấu nguy kịch** cho người cao tuổi, bắt buộc nhận định. Khi không có Bác sĩ trực, Điều dưỡng được ghi dấu tạm (Q-218). Dấu nguy kịch không phải trạng thái ở 5.5. Khi dấu được ghi, hệ thống:

1. Tạo cảnh báo Khẩn cấp loại "nguy kịch – thực hiện nguyện vọng cuối đời", báo đồng thời Bác sĩ trực, Điều dưỡng phụ trách, Trưởng tầng, Quản lý viện. Cảnh báo hiển thị nguyện vọng Hiệu lực (5.2) hoặc dòng "chưa có nguyện vọng".
2. Báo người liên hệ chính và người đại diện ở mức Khẩn cấp. Nội dung tối thiểu theo Q-72 nếu người nhận không thuộc bản đồng ý.
3. Báo Bác sĩ trực và Điều dưỡng phụ trách gọi **xác nhận lại nguyện vọng** với người đại diện, theo thứ tự gọi của BR-M13-02 (23).

Kết quả xác nhận lại được ghi thành: giữ nguyện vọng, hoặc một phiên bản nguyện vọng mới (5.2). Mỗi kết quả ghi người xác nhận, kênh (gọi điện, trực tiếp), thời điểm, người ghi. Sau đó người xử lý thực hiện theo lựa chọn:

| Lựa chọn | Lệnh thực hiện | Căn cứ |
| -------- | -------------- | ------ |
| Chuyển bệnh viện điều trị tích cực | Chuyển viện | UC-16, BR-M05-14 |
| Đưa về nhà | Cho tạm vắng, lý do "về nhà theo nguyện vọng cuối đời"; Hành chính lập hồ sơ kết thúc lưu trú khi gia đình quyết định (Q-218) | 6.7, 6.8 |
| Ở lại viện chăm sóc giảm nhẹ | Ghi quyết định vào cảnh báo rồi đóng; điều dưỡng phụ trách được báo để xem xét kế hoạch chăm sóc (BR-M04-20) | 8.1 |

Dấu nguy kịch được Bác sĩ gỡ, bắt buộc lý do. Dấu tự gỡ khi người cao tuổi chuyển trạng thái cuối hoặc Điều trị tại bệnh viện. Sau khi dấu đã gỡ, ghi lại dấu nguy kịch sẽ tạo cảnh báo mới.

### 9.6. Sự cố lây nhiễm

Khi phát hiện dấu hiệu nghi ngờ: ghi nhận; khoanh vùng theo quy trình của cơ sở; lập danh sách người tiếp xúc; theo dõi; hạn chế hoạt động/thăm nom theo chính sách; thực hiện thông báo theo quy định.

- **Đơn vị khoanh vùng (Q-69):** "khu" khi khoanh vùng lây nhiễm là một hoặc nhiều tầng, hoặc toàn bộ một khu vực (2.2). Một phòng riêng dùng "Đặt cách ly phòng" (7.1).
- **Danh sách tiếp xúc (Q-68):** Điều dưỡng (trong phạm vi phân công) và Bác sĩ được xác nhận, bổ sung, loại người khỏi danh sách tiếp xúc; Quản lý viện chỉ xem.
- **Đặt khoanh vùng:** Bác sĩ hoặc Quản lý viện đặt khoanh vùng, bắt buộc lý do; cùng hai vai trò này gỡ khoanh vùng (BR-M05-12). Trưởng tầng, Hành chính và điều dưỡng có ca trong vùng được thông báo.

Các quy tắc chi tiết của mục này mang mã BR-M05-17 → BR-M05-26 (9.7).

### 9.7. Quy tắc nghiệp vụ Module 05

**Cảnh báo**

- **BR-M05-01:** Cảnh báo quá thời hạn tiếp nhận (9.3) thì leo thang theo thứ tự: nhân viên → điều dưỡng → trưởng tầng hoặc bác sĩ → quản lý. Mỗi lần leo thang được ghi lịch sử. Vì nhân viên chăm sóc chỉ xem cảnh báo (Phụ lục 27, UC-34), chuỗi được rút còn ba cấp: cấp 0 — Điều dưỡng phụ trách (người phụ trách ban đầu; nhân viên thực hiện công việc nguồn chỉ được thông báo, không là người tiếp nhận); cấp 1 — Trưởng tầng của tầng người cao tuổi **và** Bác sĩ trực, được báo đồng thời, một trong hai tiếp nhận là đủ; cấp 2 — Quản lý viện (Q-71). Mức Trung bình: mỗi cấp chờ CFG-M05-01 rồi lên cấp kế tiếp. Mức Nhẹ: hạn "trong ca" là hết ca hiện tại của tầng người cao tuổi; chưa tiếp nhận khi hết ca thì được người lập bàn giao ghi vào bàn giao (BR-M05-05, Q-312) và lên một cấp. Mức Khẩn cấp không leo thang theo cấp: mọi người nhận được báo đồng thời (9.4, Q-67). Cấp không có người nhận trong ca được bỏ qua, lên thẳng cấp kế tiếp. Sau cấp 2 không leo thang thêm, nhưng cảnh báo được nhắc lại theo chu kỳ tới khi có người tiếp nhận (9.4).
- **BR-M05-02:** Nếu cùng người cao tuổi đã có một cảnh báo cùng loại đang mở, hệ thống gộp vào cảnh báo đó và tăng số lần, không tạo cảnh báo mới. Một công việc đo Bắt buộc từ lịch đo bị bỏ chỉ sinh một cảnh báo: cảnh báo quá hạn của công việc đo được ghi với khóa "bỏ lỡ lần đo theo lịch: <chỉ số>"; các nguồn Không thực hiện hoặc Quá hạn cuối ca gộp vào cảnh báo đó; mức là mức cao nhất của các nguồn.
- **BR-M05-03:** Cảnh báo trung bình lặp lại \[3\] lần trong 24 giờ thì hệ thống báo người tiếp nhận số lần lặp; người tiếp nhận quyết định có nâng lên mức khẩn cấp hay không (Q-307).
- **BR-M05-04:** Quy tắc theo xu hướng (cấu hình được): cân nặng giảm ≥\[5%\] trong \[30\] ngày; bỏ lỡ lần đo theo lịch; từ chối cùng một thuốc \[2\] lần liên tiếp; mất ngủ \[3\] đêm liên tiếp.
- **BR-M05-05:** Cảnh báo và sự cố đang mở khi kết thúc ca được đưa vào bàn giao; sau khi ca sau xác nhận, người phụ trách chuyển sang ca mới. Người nhận là Điều dưỡng phụ trách người cao tuổi trong ca mới, nếu không có thì Người phụ trách ca mới; trạng thái, cấp leo thang, hạn tiếp nhận giữ nguyên. Từ giờ bắt đầu ca sau mà bàn giao chưa được xác nhận, Người phụ trách ca sau tạm nhận (Q-78, BR-M09-08).

**Sự cố**

- **BR-M05-06:** Sự cố khẩn cấp tạo từ bất kỳ nguồn nào đều kích hoạt thông báo đồng thời cho bác sĩ trực, trưởng tầng, quản lý và người liên hệ chính (BR-M13-01).
- **BR-M05-07:** Khi sự cố ngã được ghi, hệ thống báo bác sĩ cần đánh giá lại (BR-M01-02) và báo Người phụ trách ca để lập công việc theo dõi sau ngã (đo sinh hiệu mỗi \[4 giờ\] trong \[72 giờ\], BR-M04-01).
- **BR-M05-08:** Bản ghi sự cố khẩn cấp không được sửa hoặc xóa. Bổ sung hay sửa sai bằng bản ghi đính chính kèm lý do.
- **BR-M05-09:** Sự cố chỉ được đóng khi có kết quả xử lý và, với mức trung bình trở lên, có xác nhận của điều dưỡng hoặc bác sĩ.

**Lây nhiễm**

- **BR-M05-10:** Điều dưỡng lập danh sách tiếp xúc, tra cứu dữ liệu sẵn có theo các nhóm: người cùng phòng; người cùng tham gia hoạt động (theo điểm danh) trong \[5\] ngày; nhân viên được phân công chăm sóc; người thân đã đến thăm. Hệ thống không tự đề xuất danh sách (Q-307). Khoảng \[5 ngày\] (CFG-M05-07) áp cho mọi nguồn trên (người cùng phòng, người cùng tham gia hoạt động, nhân viên được phân công, người thân đã đến thăm), tính ngược từ thời điểm phát hiện.
- **BR-M05-11:** Khi một khu bị khoanh vùng, hệ thống chặn đăng ký thăm mới, chặn hoạt động chung và chặn phân bổ giường mới trong khu. Lượt thăm đã duyệt của người cao tuổi trong khu tự chuyển Hủy và báo người đăng ký (14.2). Buổi hoạt động trong viện chưa điểm danh có địa điểm trong khu và đăng ký hoạt động chưa diễn ra của người cao tuổi có giường trong khu tự chuyển Hủy, báo người phụ trách buổi và trưởng tầng; khi gỡ khoanh vùng, buổi và đăng ký không tự khôi phục. Chuyến đi đang diễn ra không bị ảnh hưởng; người trở về vùng khoanh được báo cho trưởng đoàn và trưởng tầng. Người phụ trách ca lập công việc đo nhiệt độ (BR-M04-01) cho người tiếp xúc \[2 lần/ngày\] trong thời gian theo dõi \[7 ngày\].
- **BR-M05-12:** Khoanh vùng chỉ được gỡ bởi vai trò có thẩm quyền (bác sĩ hoặc quản lý), có lý do; khi gỡ, các chặn ở BR-M05-11 tự động được bỏ.

**Khẩn cấp**

- **BR-M05-13:** Khi sự cố khẩn cấp được tạo, hệ thống hiển thị thẻ thông tin khẩn cấp (9.5). Nếu người cao tuổi có nguyện vọng cuối đời đã ghi nhận, bản ghi sự cố bắt buộc có xác nhận "đã đối chiếu nguyện vọng" trước khi ghi nhận biện pháp hồi sức.
- **BR-M05-14:** Khi sự cố khẩn cấp dẫn đến chuyển viện, Điều dưỡng hoặc Bác sĩ thực hiện lệnh Chuyển viện (5.6); lệnh tạo bản tóm tắt chuyển viện gồm dị ứng, thuốc đang dùng, chỉ số gần nhất và diễn biến sự cố. Thời điểm chuyển viện là "ngay bây giờ" (lúc thực hiện lệnh) hoặc giờ chọn, không trước lúc xảy ra sự cố, không sau hiện tại; người đi cùng chọn từ nhân viên cùng ca (Q-463). Khi người cao tuổi được Ghi nhận trở về, sự cố nhận diễn biến hệ thống "Đã về viện" và người xử lý được báo.

**Nguy kịch và nguyện vọng cuối đời**

- **BR-M05-15:** Khi dấu nguy kịch được ghi, hệ thống tạo cảnh báo Khẩn cấp "nguy kịch – thực hiện nguyện vọng cuối đời", hiển thị nguyện vọng Hiệu lực và báo theo 9.5. Cảnh báo này không gộp với cảnh báo khác theo BR-M05-02. Nó chỉ được đóng khi đã có kết quả xác nhận lại nguyện vọng (BR-M05-16) và đã ghi lựa chọn được thực hiện. Người cao tuổi chưa có nguyện vọng Hiệu lực thì cảnh báo mang dấu "chưa có nguyện vọng", và việc hỏi gia đình là bước đầu tiên.
- **BR-M05-16:** Việc xác nhận lại nguyện vọng dùng thứ tự gọi của BR-M13-02, bắt đầu từ người đại diện. Không liên lạc được ai thì người xử lý thực hiện theo nguyện vọng Hiệu lực và ghi "không liên lạc được". Chưa có nguyện vọng Hiệu lực thì Bác sĩ quyết định theo chuyên môn và ghi lý do. Mọi kết quả là bản ghi nhóm 3.
- **BR-M05-17:** Sự cố loại "cơ sở vật chất" có thể không gắn người cao tuổi, bắt buộc có địa điểm chọn từ cơ cấu tầng/khu vực; người nhận thông báo và người tiếp nhận là Người phụ trách ca và Trưởng tầng của tầng/khu vực đó.
- **BR-M05-18:** Sự cố "lây nhiễm nghi ngờ" luôn gắn một người cao tuổi; trường hợp người nghi nhiễm là nhân viên hoặc người thân nằm ngoài phạm vi, viện xử lý ngoài hệ thống và ghi sự cố cho từng người cao tuổi có dấu hiệu.
- **BR-M05-19:** Với người cao tuổi đang vắng mặt, "tầng" để xác định người phụ trách là tầng của giường đang giữ, không còn phân bổ thì là tầng của phân bổ gần nhất; hạn tiếp nhận và leo thang không dừng vì vắng mặt. Cảnh báo Nhẹ tạo sau mốc lập bàn giao (CFG-M09-04 trước giờ kết ca) có hạn tiếp nhận là hết ca kế tiếp. Cảnh báo, sự cố mức Nhẹ mà tầng không có ca hiện tại thì hạn tiếp nhận là hết ca kế tiếp của tầng; không có ca kế tiếp (kể cả khi đã qua mốc lập bàn giao) thì hạn theo CFG-M05-01 (Q-446).
- **BR-M05-20:** "Biện pháp hồi sức" (BR-M05-13) là các loại diễn biến mang dấu này trong danh mục do Quản lý viện cấu hình; giá trị khởi tạo: ép tim ngoài lồng ngực, hỗ trợ thông khí, sốc điện, đặt nội khí quản, dùng thuốc cấp cứu (cần Bác sĩ đối chiếu, 24.4).
- **BR-M05-21:** Với sự cố đang hoặc từng ở mức Khẩn cấp, đính chính "Hủy ghi nhận" và đổi loại chỉ do Điều dưỡng trong phạm vi hoặc Bác sĩ thực hiện; không hủy hay đổi loại được sự cố lây nhiễm khi còn vùng Đang khoanh vùng chỉ gắn với nó: phải gỡ vùng, hoặc gắn vùng với một sự cố lây nhiễm khác chưa đóng, trước.
- **BR-M05-22:** Hạ mức khỏi Khẩn cấp thì việc nhắc gọi điện chưa có kết quả (BR-M13-02) được dừng.
- **BR-M05-23:** Tạm vắng, đón, chuyển viện với người trong vùng khoanh vùng không bị chặn, chỉ cảnh báo người thực hiện.
- **BR-M05-24:** Hành chính chỉ thấy danh sách người thân cần liên hệ của danh sách tiếp xúc, không thấy thông tin sức khỏe; "số liên hệ của viện" dùng trong thông báo do Quản lý viện cấu hình (10.4).
- **BR-M05-25:** Bộ lập lịch gián đoạn rồi chạy lại: mỗi cảnh báo, sự cố quá hạn chỉ lên một cấp leo thang, hạn mới tính từ lúc chạy lại.
- **BR-M05-26:** *(Bỏ theo Q-396; không còn bản tin)*
- **BR-M05-27:** Người cao tuổi chạm nút SOS trên thiết bị đã gắn (BR-M15-24); ứng dụng đếm ngược 3 giây kèm nút Hủy, chạm lần nữa trong lúc đếm thì gửi ngay, Hủy thì không gửi gì (Q-372). Khi lệnh được gửi, hệ thống tạo cảnh báo mức Khẩn cấp loại "Người cao tuổi yêu cầu trợ giúp", nguồn là người cao tuổi, kèm phòng, giường hiện tại; bấm lại khi cảnh báo này đang mở thì gộp theo BR-M05-02. Nút chỉ gửi được khi người cao tuổi đang ở viện hoặc ở Hoạt động bên ngoài (chuyến đi của viện, 8.9): không ở Tạm vắng, Điều trị tại bệnh viện; người bán trú chỉ khi trạng thái có mặt trong ngày là Có mặt. Khi không gửi được (ngoài các trường hợp trên, mất kết nối, tài khoản Đã khóa, thiết bị đã bị gỡ), ứng dụng hiện số liên hệ của viện (BR-M05-24) và số cấp cứu 115 để gọi trực tiếp. Không ai tắt được nút SOS của một người cao tuổi (Q-369).
- **BR-M05-28 (Q-373):** Lệnh SOS gửi ngay khi kích hoạt, không chờ vị trí. Ứng dụng chỉ xin quyền vị trí khi đang dùng ứng dụng, không theo dõi vị trí nền. Có quyền và bắt được GPS thì ứng dụng gửi bổ sung tọa độ kèm sai số và thời điểm đo; trong khi cảnh báo đang mở mà chưa ghi đã tới nơi (BR-M05-30), ứng dụng gửi lại vị trí mỗi \[30 giây\] (CFG-M05-09). Không có quyền, tắt GPS hoặc không bắt được tín hiệu thì cảnh báo vẫn có phòng, giường hiện tại và nơi người cao tuổi tự chọn. Người nhận thấy: phòng, giường; nơi tự chọn; tọa độ mới nhất kèm sai số, thời điểm đo, dấu "có thể đã cũ" khi quá hai chu kỳ CFG-M05-09 không có cập nhật. Khi người cao tuổi ở Hoạt động bên ngoài (8.9), tọa độ là vị trí chính, hiện trên bản đồ kèm nút chỉ đường mở ứng dụng bản đồ của máy; trong viện tọa độ chỉ để tham khảo vì GPS không phân biệt tầng, phòng. Vị trí là một phần của cảnh báo, lưu và loại bỏ cùng cảnh báo, không có thời hạn riêng. Người thân không thấy vị trí. Vị trí không đổi người nhận (Q-67, Q-369).
- **BR-M05-29 (Q-375, sửa theo Q-463):** Nhân viên có hồ sơ nhân viên chạm nút hỗ trợ khẩn cấp trên app nhân viên (kích hoạt như BR-M05-27: đếm ngược 3 giây, nút Hủy) hoặc trên web (hộp xác nhận thay đếm ngược). Người không trong ca vẫn gửi được; cảnh báo mang dấu "Người gửi ngoài ca". Lệnh gửi ngay; người bấm chọn, không bắt buộc: loại sự việc (Ngừng tim hoặc ngất, Ngã, Kích động hoặc bạo lực, Khác); **tầng xảy ra** (chọn sẵn tầng đang trực, chọn được trong các tầng đang có ca) hoặc **Khu vực chung** (sân, sảnh, cầu thang); nơi (phòng, nhà vệ sinh, hành lang, phòng sinh hoạt chung, sân, khác) kèm ghi chú nơi gõ tự do tối đa 200 ký tự; người cao tuổi liên quan, tìm trong toàn viện (chỉ hiện họ tên, mã, phòng, tầng; nhập ít nhất 2 ký tự, tối đa 5 kết quả); vị trí GPS theo BR-M05-28 lấy từ máy nhân viên. Hệ thống tạo cảnh báo Khẩn cấp loại "Nhân viên yêu cầu hỗ trợ", nguồn là nhân viên, không tự tạo sự cố (Q-67); cảnh báo được không gắn người cao tuổi (9.2). Người nhận: Bác sĩ trực (không có thì theo Q-74); Người phụ trách ca và nhân viên đang trong ca của tầng xảy ra; Khu vực chung hoặc chưa chọn tầng thì Người phụ trách ca của mọi tầng đang có ca; đã chọn người cao tuổi thì thêm người nhận như Q-67 của người đó. Đổi tầng sau khi gửi thì báo thêm tầng mới, không thu hồi thông báo đã gửi; chưa ai tiếp nhận thì người phụ trách theo tầng mới; lịch sử ghi lần đổi. Người gửi nhắn thêm được tình hình; rút được yêu cầu khi chưa ai tiếp nhận; người gửi có quyền xử lý đóng hoặc chuyển sự cố bằng một lệnh từ Mới, Leo thang, Đã tiếp nhận (ghi kèm Tiếp nhận, Bắt đầu xử lý). Người nhận khác bấm "Tôi đến giúp" (cả với cảnh báo từ nút SOS): người tiếp nhận vẫn lo chính; khi chuyển sự cố, những người này thành người tham gia xử lý, người chuyển bỏ được. Chuyển sự cố điền sẵn loại, nơi, mô tả; đóng yêu cầu đã ghi Ngã hoặc Ngừng tim, ngất thì nhắc nên ghi sự cố (chỉ nhắc). Không báo người thân. Bấm lại khi cảnh báo của chính người bấm còn mở thì gộp (BR-M05-02). Chuyển sự cố hoặc kích hoạt khẩn cấp từ cảnh báo này bắt buộc chọn người cao tuổi; sự việc không liên quan người cao tuổi thì đóng cảnh báo kèm kết quả. Cháy không thuộc nút này.
- **BR-M05-30 (Q-374):** Với cảnh báo từ nút SOS hoặc nút hỗ trợ khẩn cấp, người đã tiếp nhận (hoặc người phụ trách) ghi "Đã tới nơi" một lần, thời điểm do hệ thống ghi; trạng thái cảnh báo không đổi. Ứng dụng người cao tuổi hiện "[họ tên] đang tới" sau khi tiếp nhận và "[họ tên] đã tới" sau mốc này; người bấm nút hỗ trợ khẩn cấp thấy như vậy trên app nhân viên. Ghi đã tới nơi thì ứng dụng dừng gửi lại vị trí (BR-M05-28). Đóng cảnh báo mà chưa ghi thì cảnh báo mang dấu "không ghi mốc tới nơi", trừ khi người gửi nút hỗ trợ khẩn cấp tự đóng hoặc chuyển sự cố bằng một lệnh (BR-M05-29, Q-463). Báo cáo tính thời gian từ khi tạo đến khi tiếp nhận và đến khi tới nơi (18.3).
- **BR-M05-31 (Q-376):** Màn cảnh báo và màn sự cố mức Khẩn cấp có nút "Gọi 115" cho người có quyền xử lý cảnh báo, sự cố. Bấm nút thì mở trình quay số của máy với số 115, hệ thống ghi thời điểm bấm và người bấm, rồi hỏi kết quả "Đã gọi được / Không gọi được"; "Đã gọi được" là mốc thời gian gọi cấp cứu của 9.5 và được thêm làm diễn biến của sự cố nếu có. Màn này hiện sẵn thông tin để đọc cho tổng đài: tên, địa chỉ, điện thoại của viện (CFG-M11-11); tầng, phòng hoặc nơi đã chọn; họ tên, tuổi, giới tính người cao tuổi; dị ứng, bệnh nền chỉ hiện cho người có quyền xem (Phụ lục 27). Hệ thống không kết nối tổng đài; gọi bằng máy khác thì ghi thời điểm gọi bằng tay.
- **BR-M05-32 (Q-383):** Bản tóm tắt chuyển viện (BR-M05-14) được in thành **phiếu tóm tắt chuyển viện** dạng PDF ngay trong lệnh Chuyển viện, gồm: thông tin viện (CFG-M11-11); họ tên, ngày sinh, giới tính, phòng, giường; dị ứng, bệnh nền, thuốc đang dùng, chỉ số gần nhất kèm thời điểm đo; diễn biến sự cố; nguyện vọng khi điều trị (BR-M01-16) và nguyện vọng cuối đời; người liên hệ chính và số điện thoại; cơ sở tiếp nhận; người lập, người đi kèm, thời điểm; ô ký tay của người lập. Phiếu ghi dòng "Phiếu thông tin bàn giao, không thay giấy chuyển cơ sở khám bệnh, chữa bệnh". File được lưu cùng lệnh, không sửa, không xóa; in lại mang dấu "Bản in lại"; mỗi lần in được ghi nhật ký (19.4). Lệnh Chuyển viện và lệnh Ghi nhận trở về từ Điều trị tại bệnh viện đính kèm được ảnh hoặc bản scan giấy tờ của bệnh viện (giấy chuyển viện, giấy ra viện, đơn thuốc), không bắt buộc; giấy ra viện, đơn thuốc là căn cứ đối chiếu thuốc (BR-M07-16). Hệ thống không lập giấy chuyển cơ sở khám bệnh, chữa bệnh theo mẫu của Bộ Y tế.

## 10. Module 06 – Sức khỏe

### 10.1. Theo dõi chỉ số

Quản lý: huyết áp; nhịp tim; nhiệt độ; SpO2; đường huyết; cân nặng; chỉ số khác. Bác sĩ có thể thiết lập lịch đo riêng cho từng người; lịch đo là căn cứ lập công việc đo chỉ số (BR-M04-01).

Theo dõi chỉ số thuộc nhóm chức năng "Chăm sóc" (1.6). Công việc đo được ghi nhận trong checklist như công việc chăm sóc hằng ngày. Các quy tắc 10.3 và 10.5 áp khi kết quả được ghi.

**Danh mục chỉ số sức khỏe khởi tạo (Q-398):**

| Mã chỉ số | Tên chỉ số | Thành phần (`chi_so_thanh_phan`) | Đơn vị (`unit`) | Số chữ số thập phân (`decimalPlaces`) | Sinh hiệu (`vitalSign`) |
|---|---|---|---|---:|---|
| `HUYET_AP` | Huyết áp | `TAM_THU` — Tâm thu; `TAM_TRUONG` — Tâm trương | `mmHg` | 0 cho mỗi thành phần | `true` |
| `NHIP_TIM` | Nhịp tim | `GIA_TRI` | `nhịp/phút` | 0 | `true` |
| `NHIET_DO` | Nhiệt độ cơ thể | `GIA_TRI` | `°C` | 1 | `true` |
| `SPO2` | Độ bão hòa oxy ngoại vi | `GIA_TRI` | `%` | 0 | `true` |
| `DUONG_HUYET` | Đường huyết | `GIA_TRI` | `mmol/L` | 1 | `false` |
| `CAN_NANG` | Cân nặng | `GIA_TRI` | `kg` | 1 | `false` |

*Quy tắc triển khai:*
- Huyết áp lưu hai giá trị riêng biệt (`TAM_THU` và `TAM_TRUONG`), không lưu chuỗi gộp như `"120/80"`.
- `unit` và `decimalPlaces` áp dụng tại từng thành phần.
- `vitalSign` dùng để phân nhóm sinh hiệu trong hệ thống; không tự động quyết định các phép đo bắt buộc sau sự cố ngã.
- Giới hạn nhập hợp lệ và ngưỡng cảnh báo là cấu hình riêng. Hệ thống không tự suy diễn các ngưỡng y khoa từ bảng này.

### 10.2. Khám và điều trị

*(Sửa theo Q-461)* Viện không khám bệnh, chữa bệnh. Hệ thống chỉ ghi nhận kết quả khám, chẩn đoán, chỉ định, điều trị do cơ sở y tế bên ngoài thực hiện (bệnh viện, phòng khám, khám ngoại trú): ngày, cơ sở thực hiện, người thực hiện, kết quả, tài liệu đính kèm. Bác sĩ của viện đánh giá để chọn mức chăm sóc (5.3), thiết lập ngưỡng (10.3), duyệt kế hoạch chăm sóc (8.1), nhập và đối chiếu đơn thuốc của cơ sở bên ngoài (11.1, 11.5); không ghi chẩn đoán hay chỉ định điều trị của chính viện.

### 10.3. Ngưỡng cảnh báo

Ngưỡng có thể: theo từng người; theo cấu hình mặc định của cơ sở.

Khi vượt ngưỡng: Ghi nhận → Tạo cảnh báo → Phân công xử lý → Theo dõi → Đóng.

Mỗi chỉ số có hai mức: ngưỡng **cảnh báo** và ngưỡng **nguy hiểm**, mỗi mức có cận dưới và cận trên. Ngưỡng cá nhân có người thiết lập, ngày hiệu lực và được lưu lịch sử.

### 10.4. Phạm vi y tế

*(Sửa theo Q-461)* Viện không có phạm vi hoạt động khám bệnh, chữa bệnh: hệ thống không lưu giấy phép hoạt động của cơ sở, không có quyền chẩn đoán, kê đơn theo giấy phép. Có bác sĩ không có nghĩa là viện được khám chữa bệnh hay kê đơn. Giấy phép hành nghề của nhân viên vẫn theo dõi ở hồ sơ nhân viên (13.1, BR-M09-05, CFG-M06-02).

### 10.5. Quy tắc nghiệp vụ Module 06

- **BR-M06-01:** Khi so ngưỡng, ngưỡng cá nhân còn hiệu lực được ưu tiên hơn ngưỡng mặc định của cơ sở.
- **BR-M06-02:** Người lưu trú quá \[7 ngày\] mà chưa có ngưỡng cá nhân thì hệ thống nhắc bác sĩ.
- **BR-M06-03:** Vượt ngưỡng cảnh báo thì tạo cảnh báo mức trung bình; vượt ngưỡng nguy hiểm thì tạo cảnh báo khẩn cấp.
- **BR-M06-04:** Giá trị ngoài khoảng hợp lệ về mặt vật lý (ví dụ SpO2 > 100, nhiệt độ < 30°C) bị chặn nhập. Giá trị ở mức nguy hiểm thì hệ thống yêu cầu đo lại để xác nhận, trừ khi người đo chọn "xử lý ngay". Quá \[10 phút\] (CFG-M06-04) mà chưa đo lại thì bản ghi được xác nhận với nhãn "chưa đo lại" và hệ thống tạo cảnh báo Khẩn cấp.
- **BR-M06-05:** *(Bỏ theo Q-461)* Viện không khám chữa bệnh, không kê đơn; không còn quyền chẩn đoán, kê đơn theo giấy phép của cơ sở và người hành nghề.
- **BR-M06-06:** Bản ghi chỉ số đã lưu không sửa trực tiếp; sửa sai bằng bản ghi đính chính có lý do, giá trị cũ vẫn được giữ.

## 11. Module 07 – Thuốc

Module quản lý đơn thuốc, lịch thuốc, thực hiện thuốc, đối chiếu thuốc, thuốc gia đình gửi và việc cung ứng, tiếp nhận thuốc do viện cung cấp (11.7); không quản lý kho thuốc tổng thể (nhập, xuất, tồn).

### 11.1. Đơn thuốc

Đơn thuốc có: người cao tuổi; thuốc; liều; đường dùng; thời gian; người kê; cơ sở kê; nguồn thuốc; ghi chú. Mọi thay đổi phải lưu lịch sử.

Đơn thuốc có thêm: nhóm đơn (`prescriptionGroupId`) cho phép một đơn gồm nhiều dòng thuốc; hoạt chất; ngày bắt đầu; ngày kết thúc bắt buộc (`>= ngày bắt đầu`); loại đơn (định kỳ / khi cần – PRN); với PRN: chỉ định dùng, khoảng cách tối thiểu giữa hai lần và số lần tối đa mỗi ngày (BR-M07-04); mức quan trọng về thời gian: Thường (mặc định) hoặc Quan trọng (BR-M07-27); chỉ số cần đo trước khi dùng kèm điều kiện ngưỡng an toàn và hướng dẫn tạm giữ 1 liều (nếu có, BR-M07-26); cờ điều trị mạn tính / dài ngày; nguồn thuốc (viện cung cấp / gia đình gửi). Trạng thái đơn: Chờ hiệu lực, Hiệu lực, Tạm dừng, Đã ngừng, Hết hạn (bảng dưới).

- **Phạm vi nhập đơn (sửa theo Q-461):** Viện không kê đơn nội bộ. Mọi đơn thuốc là đơn đã được kê tại cơ sở y tế bên ngoài, bắt buộc có cơ sở kê, người kê, ngày kê và căn cứ (toa, giấy ra viện); người nhập đơn nhập đúng theo toa. **Mọi đơn thuốc từ cơ sở bên ngoài** đều đi qua luồng **Đối chiếu thuốc (11.5)** để Bác sĩ rà soát với đơn hiện tại trước khi áp dụng; Điều dưỡng không tự nhập đơn mới trực tiếp.

Đơn thuốc đã Hiệu lực **không sửa liều, thuốc hay tần suất**. Đổi liều hoặc đổi thuốc = ngừng đơn cũ và tạo đơn thay thế, hai đơn liên kết với nhau ("thay thế cho"). Chỉ được sửa các trường không ảnh hưởng đến việc dùng thuốc, như ghi chú hướng dẫn, và vẫn lưu lịch sử. Mức quan trọng về thời gian và chỉ số cần đo trước khi dùng cũng sửa được theo cách này (không đổi thuốc, liều, tần suất), do người có quyền Tạm dừng đơn đó.

Vòng đời đơn thuốc; Đã ngừng và Hết hạn là trạng thái cuối.

| Trạng thái | Lệnh / sự kiện | Trạng thái mới | Người thực hiện |
| --- | --- | --- | --- |
| — | Nhập đơn | Hiệu lực (ngày bắt đầu không sau hôm nay) hoặc Chờ hiệu lực | Bác sĩ (đơn bên ngoài theo toa; BR-M07-05) |
| — | Phiếu đối chiếu "tiếp nhận" được xác nhận khi hồ sơ còn Đang tiếp nhận (Q-57) | Chờ hiệu lực (dấu "chờ tiếp nhận") | Hệ thống |
| Chờ hiệu lực | Tới ngày giờ bắt đầu; hoặc lệnh Hoàn tất tiếp nhận với đơn "chờ tiếp nhận" | Hiệu lực | Bộ lập lịch; Hệ thống |
| Hiệu lực | Tạm dừng đơn (bắt buộc lý do) | Tạm dừng | Bác sĩ; Điều dưỡng chỉ với đơn bên ngoài có căn cứ từ cơ sở kê |
| Hiệu lực | Tiếp nhận hoặc trở về từ bệnh viện (BR-M07-09) | Tạm dừng (lý do "chờ đối chiếu") | Hệ thống |
| Tạm dừng | Tiếp tục đơn, khi không đang chờ đối chiếu; phiếu đối chiếu xác nhận Tiếp tục; Tiếp tục tạm đơn Quan trọng có trong giấy ra viện khi đang chờ đối chiếu (BR-M07-28) | Hiệu lực | Bác sĩ hoặc Điều dưỡng, bắt buộc căn cứ từ cơ sở kê bên ngoài (Q-461, BR-M07-28); Hệ thống |
| Hiệu lực, Tạm dừng, Chờ hiệu lực | Ngừng đơn; đổi liều / đổi thuốc (tạo đơn thay thế); phiếu đối chiếu xác nhận Ngừng hoặc Thay đổi liều; người cao tuổi chuyển trạng thái cuối | Đã ngừng | Như Tạm dừng đơn; Hệ thống |
| Hiệu lực, Tạm dừng | Hết ngày kết thúc mà không được gia hạn (BR-M07-08) | Hết hạn | Bộ lập lịch |

Lệnh **Gia hạn** (đặt ngày kết thúc muộn hơn, hoặc bỏ ngày kết thúc, kèm lý do) do Bác sĩ hoặc Điều dưỡng thực hiện, bắt buộc căn cứ từ cơ sở kê bên ngoài (Q-461). Rút ngắn ngày kết thúc dùng lệnh Ngừng đơn.

### 11.2. Lịch thuốc

Lịch thuốc được tính từ đơn thuốc Hiệu lực; hệ thống không lập sẵn bản ghi liều (Q-306). Quản lý: thuốc; liều; thời gian; tần suất; hướng dẫn; người thực hiện.

Lịch thuốc được tính thành từng **liều** cụ thể; trạng thái của liều chưa được ghi nhận được tính theo giờ và các quy tắc dưới đây. Mỗi liều có cửa sổ thời gian cho phép \[±30 phút\], cấu hình được theo từng thuốc.

```mermaid
stateDiagram-v2
    [*] --> ChuaDenGio
    ChuaDenGio --> DenGio
    ChuaDenGio --> TamDung
    ChuaDenGio --> MangTheo
    DenGio --> DaDung
    DenGio --> TuChoi
    DenGio --> KhongThucHien
    DenGio --> Tre
    DenGio --> Hoan
    Tre --> Hoan
    Hoan --> DaDungMuon
    Hoan --> TuChoi
    Hoan --> KhongThucHien
    Hoan --> BoLo
    Tre --> DaDungMuon
    Tre --> BoLo
    MangTheo --> DaDung
    MangTheo --> KhongThucHien
    TamDung --> ChuaDenGio
    DaDung --> [*]
    DaDungMuon --> [*]
    TuChoi --> [*]
    KhongThucHien --> [*]
    BoLo --> [*]
```

Sơ đồ trên là vòng đời của một liều; Tạm dừng do vắng mặt hoặc đang chờ đối chiếu, Mang theo do hoạt động ngoài viện hoặc tạm vắng có mang thuốc. Hoãn là Hoãn có chủ đích do Điều dưỡng ghi kèm lý do; Đã dùng muộn là kết quả ghi giờ dùng thực tế khi liều đã Trễ, Hoãn hoặc Bỏ lỡ (BR-M07-26). Mức quan trọng của đơn đổi mốc từ Trễ sang Bỏ lỡ (BR-M07-02, 27).

Ngoài các chuyển ở sơ đồ trên, vòng đời liều có thêm các chuyển dưới đây.

| Trạng thái | Lệnh / sự kiện | Trạng thái mới | Người thực hiện |
| --- | --- | --- | --- |
| Tạm dừng | Trở về từ Tạm vắng; đơn Tiếp tục; phiếu đối chiếu xác nhận Tiếp tục; cuối cửa sổ chưa qua | Chưa đến giờ, hoặc Đến giờ nếu đã trong cửa sổ | Hệ thống |
| Mang theo | Người cao tuổi trở về trước cuối cửa sổ, liều chưa được ghi nhận (Q-60) | Chưa đến giờ, hoặc Đến giờ | Hệ thống |
| Đến giờ, Trễ | Hoãn có chủ đích (bắt buộc lý do; không đổi mốc Bỏ lỡ, BR-M07-26) | Hoãn | Điều dưỡng |
| Trễ, Hoãn | Ghi Từ chối / Không thực hiện (bắt buộc lý do) | Từ chối / Không thực hiện | Điều dưỡng |
| Hoãn | Ghi đã dùng, kèm giờ thực tế | Đã dùng muộn | Điều dưỡng |
| Hoãn | Tới mốc Bỏ lỡ mà chưa ghi (BR-M07-02) | Bỏ lỡ | Hệ thống |
| Bỏ lỡ | Ghi đã dùng, kèm giờ thực tế: tạo bản ghi kèm bản đính chính (Q-327, BR-M07-26) | Đã dùng muộn (hiện hành); lịch sử vẫn có Bỏ lỡ | Điều dưỡng |
| Chưa đến giờ, Đến giờ, Hoãn, Tạm dừng, Mang theo (chưa ghi nhận) | Ngừng đơn, đổi liều, Hết hạn, quyết định Ngừng hoặc Thay đổi liều trên phiếu đối chiếu (BR-M07-07) | **Đã hủy** | Hệ thống |
| Chưa đến giờ, Tạm dừng, Mang theo (chưa ghi nhận) | Người cao tuổi chuyển trạng thái cuối | Đã hủy | Hệ thống |
| Đến giờ, Trễ, Hoãn | Người cao tuổi chuyển trạng thái cuối | Không thực hiện | Hệ thống |

Trở về từ Điều trị tại bệnh viện không khôi phục liều: liều giữ Tạm dừng tới khi phiếu đối chiếu được xác nhận (BR-M07-09), trừ liều của đơn Quan trọng được Tiếp tục tạm (BR-M07-28). Đã dùng, Đã dùng muộn, Từ chối, Không thực hiện, Bỏ lỡ và Đã hủy là trạng thái cuối. Liều Tạm dừng đã qua cuối cửa sổ kết thúc ở Tạm dừng, không tính Bỏ lỡ, không cảnh báo và không tính phí (liều chỉ tính phí khi Đã dùng hoặc Đã dùng muộn, BR-M07-14). Việc này áp cho mọi lượt vắng mặt: nằm viện, về nhà, đi ngoài viện không mang thuốc.

Số lần tối đa mỗi ngày của thuốc khi cần (PRN) được tính theo 24 giờ trượt: đếm các lần Đã dùng trong 24 giờ liền trước thời điểm dùng mới.

### 11.3. Thực hiện thuốc

Ghi nhận: đã thực hiện (kể cả đã dùng muộn, ghi giờ thực tế); hoãn có chủ đích; không thực hiện; từ chối; chưa thực hiện; lý do (bắt buộc với hoãn, từ chối, không thực hiện); chỉ số đo trước khi dùng (khi đơn yêu cầu); phản ứng; hiệu quả (thuốc khi cần); ghi chú. Các trường hợp bất thường tạo cảnh báo/sự cố theo chính sách.

- **Phân quyền thực hiện liều & Bỏ Nhận liều (cập nhật 2026-11-26):** Bỏ chức năng Nhận liều / Bỏ nhận và bỏ quy chế Liều chung của tầng. Chỉ Điều dưỡng được phân công chăm sóc cho người cao tuổi trong ca (hoặc Điều dưỡng phụ trách tạm của tầng theo BR-M07-31) mới được xác nhận liều; backend kiểm tra quyền và chống xác nhận trùng liều.
- **Tạm giữ 1 liều (cập nhật 2026-11-26):** Khi chỉ số đo trước khi dùng vượt ngưỡng chỉ định, Điều dưỡng dùng lệnh **Tạm giữ 1 liều** (`hold`, bắt buộc lý do) để chuyển riêng liều đó sang `Tạm dừng`, không ngừng các liều khác của đơn và không tính là Bỏ lỡ.
- **Đính chính liều Bỏ lỡ & Phân loại sự cố (cập nhật 2026-11-26):** Khi ghi bổ sung cho liều đã Bỏ lỡ, Điều dưỡng phải chọn rõ **Uống thuốc muộn thực tế** hoặc **Đã uống đúng giờ nhưng quên ghi nhận**, đồng thời kiểm tra khoảng cách với liều kế tiếp để tránh dùng trùng. Khi ghi nhận liều đã dùng có phản ứng/sự cố, chọn phân loại sự cố đi kèm để phát cảnh báo cho người phụ trách.
- **Màn theo dõi liều theo ngày (cập nhật 2026-11-26):** Cho phép xem lịch sử trạng thái các liều thuốc của người cao tuổi theo khoảng ngày và lọc theo trạng thái mà không ảnh hưởng luồng checklist ca.
- **Liều Mang theo (Q-54):** chỉ Điều dưỡng ghi nhận. Điều dưỡng đi cùng thì ghi tại chỗ. Không có điều dưỡng đi cùng thì Điều dưỡng phụ trách ghi sau khi người cao tuổi trở về, theo báo lại của nhân viên đi cùng hoặc người thân; bản ghi gắn căn cứ "ghi theo báo lại" và lưu người báo lại.
- **Giao thuốc mang theo (Q-58):** khi người cao tuổi rời viện có mang thuốc, điều dưỡng ghi "Giao thuốc mang theo" với số lượng từng đơn. Với thuốc viện, lần giao là sự kiện tính phí (BR-M07-14); thuốc gia đình gửi chỉ ghi số lượng đã giao, không trừ số lượng của lô (Q-393). Khi trở về, điều dưỡng ghi "Nhận lại" với số lượng mang về; với thuốc viện, phần nhận lại giảm số tính phí. Liều ghi sau đó không tính phí lần nữa.
- **Trở về sớm (Q-60, Q-65):** liều Mang theo chưa tới giờ thôi thuộc lần giao. Điều dưỡng chỉ dùng viên thuốc đã giao cho liều ở viện sau khi đã ghi "Nhận lại". Liều dùng ở viện tính phí như bình thường (thuốc viện). Nếu lần giao còn mở khi xác nhận liều, hệ thống nhắc ghi nhận lại, không chặn.
- **Lần giao còn chờ nhận lại khi kết thúc lưu trú hoặc qua đời (Q-64):** xử lý như thuốc gia đình gửi. Lần giao chưa Đã nhận lại chặn Kết thúc lưu trú (trừ ngoại lệ được duyệt) và là một mục của danh sách việc sau qua đời (6.8). Điều dưỡng ghi Nhận lại, kể cả số lượng 0 với lý do "người thân giữ lại".
- **Thuốc kiểm soát đặc biệt khi mất kết nối (Q-62, Q-66):**
  - Vẫn cho dùng, ghi tạm ngoài hệ thống, rồi ghi trực tuyến ngay khi có kết nối với thời điểm dùng thực tế và nhãn "ghi sau mất kết nối". Trạng thái liều tính theo thời điểm dùng thực tế.
  - Bản ghi luôn chuyển "chờ xem lại" cho một Điều dưỡng khác người ghi: ưu tiên Điều dưỡng giữ nhiệm vụ Người phụ trách ca, nếu không có thì Điều dưỡng khác có ca tại tầng.
  - Người xem lại tự đính chính khi cần; Trưởng tầng chỉ được thông báo.
  - Kiểm soát pháp lý riêng (người chứng kiến, đếm số lượng còn) không thuộc phạm vi (Q-63; cần đối chiếu trước khi triển khai, 24.4).

### 11.4. Thuốc gia đình gửi

Khi tiếp nhận: tên thuốc; hàm lượng; số lượng; hạn dùng; bao bì; đơn thuốc/toa; người giao; người nhận; kết quả kiểm tra Đạt hoặc Không đạt cho **8 tiêu chí**: nhãn thuốc, hạn dùng, bao bì, đúng tên người cao tuổi, đúng hoạt chất, đúng hàm lượng, đúng dạng thuốc và điều kiện bảo quản (BR-M07-30, cập nhật 2026-11-26). Nếu lô thuốc khác hàm lượng với đơn/danh mục hoặc chưa có chỉ định hợp lệ, hệ thống chặn chuyển sang `Được sử dụng` và yêu cầu giữ hộ để báo bác sĩ xử lý.

Thuốc gia đình gửi không tự động trở thành lịch thuốc. Phải được đối chiếu với đơn thuốc hiện hành và xác nhận bởi vai trò được cơ sở phân quyền. Nếu không rõ nguồn gốc hoặc không có căn cứ sử dụng: chỉ ghi nhận/giữ hộ, không đưa vào lịch sử dụng.

Trạng thái thuốc gia đình gửi: Chờ đối chiếu, Được sử dụng (gắn với đơn thuốc), Chỉ giữ hộ, Đã dùng hết, Đã hoàn trả, Đã hủy theo yêu cầu gia đình, Đã hủy do hết hạn dùng (bảng dưới). Đã hoàn trả, Đã hủy theo yêu cầu gia đình, Đã hủy do hết hạn dùng và Đã dùng hết là trạng thái cuối.

| Trạng thái | Lệnh / sự kiện | Trạng thái mới | Người thực hiện |
| --- | --- | --- | --- |
| — | Tiếp nhận | Chờ đối chiếu | Điều dưỡng |
| Chờ đối chiếu, Chỉ giữ hộ | Xác nhận sử dụng, gắn với đơn nguồn "gia đình gửi" cùng thuốc; chỉ khi cả bốn mục kiểm tra tiếp nhận Đạt (BR-M07-30) | Được sử dụng | Bác sĩ, Điều dưỡng |
| Chờ đối chiếu | Chỉ giữ hộ (bắt buộc lý do) | Chỉ giữ hộ | Bác sĩ, Điều dưỡng |
| Được sử dụng | Ngừng sử dụng (bắt buộc lý do) | Chỉ giữ hộ | Bác sĩ, Điều dưỡng |
| Được sử dụng | Đơn gắn chuyển Đã ngừng hoặc Hết hạn mà không có đơn thay thế cùng thuốc; qua ngày hạn dùng | Chỉ giữ hộ | Hệ thống; Bộ lập lịch |
| Được sử dụng | Ghi dùng hết (Q-393) | Đã dùng hết | Điều dưỡng |
| Chờ đối chiếu, Chỉ giữ hộ | Hoàn trả, kèm người chứng kiến và thời điểm (BR-M07-30) | Đã hoàn trả | Điều dưỡng |
| Chờ đối chiếu, Chỉ giữ hộ | Hủy theo yêu cầu của người đại diện, kèm người chứng kiến và thời điểm (BR-M07-30) | Đã hủy theo yêu cầu gia đình | Điều dưỡng |
| Chờ đối chiếu, Chỉ giữ hộ | Hủy khi đã qua ngày hạn dùng, bắt buộc lý do, kèm người chứng kiến và thời điểm (BR-M07-30) | Đã hủy do hết hạn dùng | Điều dưỡng |

Thuốc Được sử dụng muốn hoàn trả hoặc hủy phải qua Ngừng sử dụng trước.

**Không theo dõi số lượng còn (Q-393).** Hệ thống chỉ lưu số lượng lúc tiếp nhận. Liều, lần dùng PRN và lần giao mang theo không trừ số lượng của lô, không chọn lô. Khi thấy thuốc sắp hết, Điều dưỡng ghi lệnh "Báo gia đình sắp hết" kèm ghi chú; hệ thống thông báo người thân (mức Trung bình, Q-116). Hoàn trả, hủy ghi số lượng đếm thực tế lúc trả.

Người thân không cần bản đồng ý chia sẻ dữ liệu để xem thuốc gia đình gửi của người cao tuổi (tên, số lượng lúc tiếp nhận, hạn dùng, trạng thái) và nhận thông báo sắp hết (do Điều dưỡng báo, Q-393) hoặc hết hạn dùng. Phiếu đối chiếu thuốc chỉ xem được khi có bản đồng ý đang hiệu lực bao gồm người thân đó.

Thuốc mua hộ (15.2) được tiếp nhận như thuốc gia đình gửi, có tham chiếu tới đề nghị mua hộ. Liều dùng thuốc này không là sự kiện tính phí thuốc (BR-M07-14 chỉ áp cho nguồn "viện cung cấp"); thuốc đã được tính một lần ở khoản mua hộ.

### 11.5. Đối chiếu thuốc *(cập nhật luồng mới 2026-11-26)*

Đối chiếu thuốc là bước bắt buộc khi tiếp nhận, khi người cao tuổi trở về từ bệnh viện và khi có thay đổi lớn về tình trạng điều trị theo quy trình của viện (phiếu "theo yêu cầu chuyên môn", BR-M07-25, Q-340).

- **Điều dưỡng lập phiếu:** Hệ thống tự động lấy toàn bộ đơn thuốc hiện tại của người cao tuổi để so sánh song song **Đơn hiện tại | Đơn đối chiếu | Khác biệt**, kèm nút thêm thuốc mới từ đơn đối chiếu, thông tin cơ sở/bác sĩ/ngày kê, tài liệu đính kèm và ghi chú. Điều dưỡng chỉ ghi nhận kết quả đối chiếu (`Không thay đổi`, `Có chỉ định tiếp tục`, `Có chỉ định ngừng`, `Khác liều lượng`, `Thuốc mới`, `Không tìm thấy trong đơn mới`, `Chưa rõ chỉ định`), không tự chọn quyết định điều trị; có nút **Lưu nháp** và **Gửi bác sĩ đối chiếu**. Khi lý do là `Trở về từ bệnh viện`, có thể ghi nhận thêm **thời điểm dùng liều cuối tại bệnh viện** trên từng dòng.
- **Bác sĩ xử lý & xác nhận:** Bác sĩ xem toàn bộ thông tin điều dưỡng đã nhập, tài liệu đính kèm và chọn 1 trong 4 quyết định cuối cùng cho từng thuốc (**Tiếp tục**, **Ngừng**, **Thay đổi liều**, **Thêm mới**), nhập kết luận chuyên môn và bấm **Xác nhận đối chiếu** (chỉ bật khi tất cả thuốc đã có quyết định), hoặc **Trả lại phiếu** kèm lý do bắt buộc để điều dưỡng chỉnh sửa.
- **Người xác nhận (sửa theo Q-461):** viện có một Bác sĩ nên không áp quy tắc hai người. Phiếu Điều dưỡng lập thì Bác sĩ xác nhận; Bác sĩ được trực tiếp lập phiếu và tự xác nhận. Dòng Thay đổi liều, Thêm mới bắt buộc căn cứ từ cơ sở kê bên ngoài (cơ sở, người, ngày); dòng Ngừng do Bác sĩ quyết kèm lý do, người khác ghi căn cứ từ cơ sở kê; không có căn cứ thì để Tiếp tục hoặc hỏi cơ sở kê.
- **Người mới tiếp nhận (Q-57):** phiếu "tiếp nhận" được lập, gửi, xác nhận khi hồ sơ còn Đang tiếp nhận. Đơn tạo ra ở trạng thái chờ và có hiệu lực ngay tại lệnh Hoàn tất tiếp nhận. Nếu tới lúc đó phiếu chưa được xác nhận thì chưa có liều, và hạn CFG-M07-05 tính từ Hoàn tất tiếp nhận.
- **Hạn xử lý (BR-M07-29):** quá 8 giờ chưa xác nhận thì báo thêm Trưởng tầng và Quản lý viện.

Các quy tắc chi tiết của mục này mang mã BR-M07-15 → BR-M07-23, BR-M07-25, BR-M07-28, BR-M07-29 (11.6).

### 11.6. Quy tắc nghiệp vụ Module 07

**Lịch liều và thời hạn**

- **BR-M07-01:** Lịch thuốc tính các liều cụ thể từ các đơn Hiệu lực loại định kỳ để Điều dưỡng xem và ghi nhận; hệ thống không lập sẵn bản ghi liều (Q-306).
- **BR-M07-02:** Quá cửa sổ thời gian mà chưa xác nhận thì liều chuyển Trễ và hệ thống nhắc điều dưỡng. Quá thêm \[30 phút\] (CFG-M07-02) thì chuyển Bỏ lỡ và tạo cảnh báo mức Trung bình. Đơn Quan trọng về thời gian: quá thêm \[15 phút\] (CFG-M07-09) thì chuyển Bỏ lỡ, cảnh báo vẫn mức Trung bình nhưng báo ngay đồng thời Điều dưỡng phụ trách, Trưởng tầng và Bác sĩ trực (BR-M07-27). Hoãn có chủ đích không đổi các mốc này (BR-M07-26).
- **BR-M07-03:** Khi người cao tuổi vắng mặt (Tạm vắng, Điều trị tại bệnh viện), các liều trong thời gian vắng chuyển Tạm dừng; khi đi hoạt động ngoài viện hoặc tạm vắng có mang thuốc thì chuyển Mang theo. Với chuyến đi, Điều dưỡng ghi được quyết định "không mang thuốc" (có lý do) trước khi rời viện; liều trong khoảng đi khi đó chuyển Tạm dừng như tạm vắng không mang thuốc. Chuyến bị hủy hoặc người không đi sau khi đã giao thuốc mang theo thì điều dưỡng phụ trách được nhắc ghi Nhận lại (Q-58).

**Thuốc khi cần (PRN)**

- **BR-M07-04:** Thuốc PRN không có lịch. Mỗi lần dùng phải ghi lý do. Hệ thống chặn nếu chưa đủ khoảng cách tối thiểu hoặc đã đạt số lần tối đa trong ngày. "Trong ngày" là 24 giờ trượt: đếm các lần Đã dùng trong 24 giờ liền trước thời điểm dùng mới (11.2). Đơn PRN ghi chỉ định dùng; lý do mỗi lần dùng đối chiếu với chỉ định đó. Sau \[60 phút\] (CFG-M07-11) kể từ lần dùng mà chưa ghi hiệu quả thì hệ thống nhắc Điều dưỡng đã ghi lần dùng (nhắc mức Nhẹ, không tạo cảnh báo).

**Kê và thay đổi đơn**

- **BR-M07-05:** *(Sửa theo Q-461)* Viện không kê đơn nội bộ; đơn thay thế (đổi liều, đổi thuốc) cũng là đơn bên ngoài có cơ sở kê. Mọi đơn từ cơ sở bên ngoài (tiếp nhận, trở về từ bệnh viện, khám ngoại trú mang toa về) đều đi qua Phiếu đối chiếu thuốc (11.5) để Bác sĩ kiểm tra và xác nhận áp dụng.
- **BR-M07-06:** Khi thêm đơn mới (kể cả đơn thay thế), hệ thống kiểm tra trùng hoạt chất với các đơn Hiệu lực và đối chiếu với dị ứng trong hồ sơ. Có vấn đề thì cảnh báo; chỉ được tiếp tục khi người nhập xác nhận lý do.
- **BR-M07-07:** Khi ngừng thuốc hoặc đổi liều (ngừng đơn cũ và tạo đơn thay thế), lịch thuốc từ thời điểm hiệu lực trở đi được tính lại; liều đã ghi nhận giữ nguyên.
- **BR-M07-08:** Đơn có ngày kết thúc được nhắc trước \[3 ngày\] để bác sĩ quyết định gia hạn hay ngừng; đến ngày kết thúc thì tự chuyển Hết hạn.

**Đối chiếu thuốc**

- **BR-M07-09:** Khi tiếp nhận hoặc trở về từ bệnh viện, mọi đơn cũ chuyển Tạm dừng (đối tượng tạm dừng là đơn; liều của đơn Tạm dừng được tính Tạm dừng theo 11.2); Bác sĩ hoặc Điều dưỡng lập phiếu đối chiếu (11.5), Điều dưỡng phụ trách được báo (Q-306). Lịch thuốc chỉ chạy lại khi phiếu được xác nhận, trừ đơn Quan trọng được Tiếp tục tạm khi trở về từ bệnh viện (BR-M07-28). Quá \[4 giờ\] (CFG-M07-05) chưa đối chiếu thì tạo cảnh báo mức Trung bình; quá \[8 giờ\] (CFG-M07-10) thì leo thang theo BR-M07-29.

**Thuốc gia đình gửi**

- **BR-M07-10:** Thuốc gia đình gửi ở trạng thái Chờ đối chiếu hoặc Chỉ giữ hộ không được gắn vào lịch dùng.
- **BR-M07-11:** *(Sửa theo Q-393)* Hệ thống không trừ số lượng thuốc gia đình gửi theo liều và không tự tính số ngày dùng còn lại. Khi thấy thuốc sắp hết, Điều dưỡng ghi lệnh "Báo gia đình sắp hết" kèm ghi chú; hệ thống thông báo người thân (mức Trung bình) và lưu lần báo vào lịch sử của lô. Lô Được sử dụng chuyển Đã dùng hết khi Điều dưỡng ghi dùng hết.

**Xác nhận và chi phí**

- **BR-M07-12:** Mỗi liều chỉ được xác nhận một lần; sửa sau khi xác nhận bằng bản ghi đính chính có lý do.
- **BR-M07-13:** Từ chối cùng một thuốc \[2\] lần liên tiếp hoặc ghi nhận phản ứng sau dùng thì tạo cảnh báo mức trung bình trở lên.
- **BR-M07-14:** Liều có nguồn "viện cung cấp" được xác nhận Đã dùng là sự kiện tính phí (BR-M11-01). Với thuốc viện giao mang theo, sự kiện tính phí là lần giao, trừ phần nhận lại; liều Mang theo ghi sau đó không là sự kiện tính phí lần nữa (11.3).
- **BR-M07-15:** Thay đổi liều chưa có hiệu lực được hủy bằng cách ngừng đơn thay thế còn Chờ hiệu lực; đơn cũ tiếp tục.
- **BR-M07-16:** "Căn cứ từ cơ sở kê" của lệnh trên đơn bên ngoài gồm: tên cơ sở kê, người chỉ định, ngày, hình thức (đơn hoặc toa mới, giấy ra viện, hoặc xác nhận qua điện thoại kèm người gọi, người trả lời, thời điểm); có giấy tờ thì đính kèm ảnh.
- **BR-M07-17:** Phiếu đối chiếu thuộc nhóm 2 khi Mở, Chờ xác nhận và nhóm 3 khi Đã xác nhận; bản đính chính của phiếu Đã xác nhận do người thực hiện hoặc người xác nhận của phiếu lập và phải được một Bác sĩ hoặc Điều dưỡng khác người lập xác nhận; nó không đổi đơn thuốc.
- **BR-M07-18:** Một lô thuốc gia đình gửi gắn được nhiều đơn cùng thuốc của cùng người. *(Phần tính số ngày còn lại bỏ theo Q-393.)*
- **BR-M07-19:** *(Sửa theo Q-393)* Hoàn trả, hủy theo yêu cầu gia đình áp cho cả lô và ghi số lượng đếm thực tế lúc trả; không hoàn trả một phần lô; không có Kiểm kê điều chỉnh.
- **BR-M07-20:** Hai bản ghi ngoại tuyến cho cùng một liều: bản hệ thống nhận trước đóng liều, bản sau bị từ chối; nếu cả hai đều là Đã dùng thì hệ thống tạo cảnh báo mức Trung bình "nghi dùng trùng liều" (9.1).
- **BR-M07-21:** Tầng/khu vực không có Điều dưỡng nào có ca thì hệ thống báo ngay Trưởng tầng và Quản lý viện mức Trung bình, kèm danh sách liều sắp tới giờ; không ai ngoài Điều dưỡng được xác nhận liều. Quản lý viện chỉ định được một Điều dưỡng tầng khác phụ trách tạm trong ca (BR-M07-31). Hệ thống chỉ có ba mức độ (9.3) nên không có mức "Cao": giữ Trung bình (Q-436).
- **BR-M07-22:** Một lượt vắng có thể có nhiều lần "Giao thuốc mang theo". Khi "thuốc đang sử dụng khi tiếp nhận" của hồ sơ sức khỏe ban đầu đổi sau khi phiếu đối chiếu tiếp nhận đã lập: phiếu còn Mở thì hệ thống báo người thực hiện để thêm dòng cho thuốc mới và tự sửa dòng của thuốc đã bỏ (dấu "thuốc đã bỏ" chỉ tính khi hiển thị, hệ thống không sửa phiếu); phiếu Chờ xác nhận hoặc Đã xác nhận không tự đổi, hệ thống báo người thực hiện và người xác nhận.
- **BR-M07-23:** Ngoài phạm vi: hệ thống không kiểm tra tương tác thuốc – thuốc và liều tối đa. Cơ sở kê bên ngoài chịu trách nhiệm kiểm tra tương tác thuốc và liều tối đa trước khi kê (viện không kê đơn, Q-461); người nhập đơn nhập đúng theo đơn của cơ sở kê. Việc hệ thống kiểm trùng hoạt chất và dị ứng (BR-M07-06) không thay trách nhiệm này (Q-437).
- **BR-M07-24:** Thuốc do viện cung cấp được cung ứng qua yêu cầu mua sắm loại "thuốc" (15.10) và được Điều dưỡng ghi lần tiếp nhận (11.7). Lần tiếp nhận ghi kết quả kiểm tra Đạt hoặc Không đạt; Không đạt bắt buộc ghi sai lệch và lý do. Lần tiếp nhận là dữ liệu nhóm 3, không tạo tồn kho và không là sự kiện tính phí; chi phí thuốc cho người cao tuổi vẫn tính theo liều (BR-M07-14). Đơn thuốc nguồn viện không bị chặn khi chưa có lần tiếp nhận (Q-337).
- **BR-M07-25:** Ngoài hai trường hợp ở BR-M07-09, Bác sĩ hoặc Điều dưỡng lập phiếu đối chiếu loại "theo yêu cầu chuyên môn" khi có thay đổi lớn về tình trạng điều trị theo quy trình của viện, bắt buộc lý do; hệ thống không tự xác định trường hợp này và không nhắc lập (Q-307). Phiếu chỉ lập cho người cao tuổi Đang lưu trú, Tạm vắng hoặc Hoạt động bên ngoài; lập phiếu không tạm dừng đơn, các quyết định từng dòng có hiệu lực khi phiếu được xác nhận. Phiếu theo quy tắc hai người (Q-55), mỗi người cao tuổi tối đa một phiếu Mở hoặc Chờ xác nhận; phiếu loại này không có hạn CFG-M07-05 và không tạo cảnh báo quá hạn (Q-340).

**Xác nhận liều, mức quan trọng và chuyển giao đơn (Q-427 → Q-437)**

- **BR-M07-26 (Q-427, Q-428):** Xác nhận liều có các kết quả: Đã dùng, Đã dùng muộn, Hoãn có chủ đích, Từ chối, Không thực hiện.
  - Đã dùng muộn: dùng khi liều đã Trễ, Hoãn hoặc Bỏ lỡ; bắt buộc ghi giờ dùng thực tế; tính như Đã dùng ở mọi quy tắc khác (tính phí BR-M07-14, đóng cảnh báo nguồn). Liều Bỏ lỡ vẫn là trạng thái cuối trong lịch sử (Q-327); hệ thống tạo kèm bản đính chính để trạng thái hiện hành là Đã dùng muộn, cảnh báo Bỏ lỡ đã tạo giữ trong lịch sử.
  - Hoãn, Từ chối, Không thực hiện bắt buộc lý do. Hoãn không phải xác nhận cuối: ghi tiếp được Đã dùng muộn, Từ chối, Không thực hiện. Hoãn dừng nhắc Trễ nhưng không đổi mốc Bỏ lỡ (BR-M07-02); tới mốc đó chưa ghi thì chuyển Bỏ lỡ.
  - Đơn có chỉ số cần đo trước khi dùng (ví dụ huyết áp, mạch, đường huyết, theo danh mục chỉ số 10): ghi Đã dùng hoặc Đã dùng muộn bắt buộc có giá trị chỉ số nhập tại lúc xác nhận; giá trị đi qua quy tắc chỉ số (BR-M06-01, 03, 04) và gắn với liều. Hoãn, Từ chối, Không thực hiện không cần chỉ số. Hệ thống không tự quyết định dùng hay không dùng thuốc theo chỉ số; Điều dưỡng quyết định và báo Bác sĩ khi cần.
  - Nhận liều: Điều dưỡng ghi "Nhận liều" cho liều Đến giờ, Trễ hoặc Hoãn trước khi soạn thuốc. Liều đã có người nhận thì Điều dưỡng khác xem được nhưng không xác nhận được. Nhận liều tự hết sau \[15 phút\] (CFG-M07-08) nếu chưa xác nhận; người nhận bỏ nhận được; xác nhận xong thì hết. Nhận liều không đổi trạng thái liều, không áp cho liều Mang theo và thuốc PRN; áp cho liều chung của tầng (Q-61). Nhận liều cần trực tuyến; bản ghi ngoại tuyến không bị chặn bởi lượt nhận của người khác mà theo BR-M07-20.
- **BR-M07-27 (Q-429):** Mỗi đơn có mức quan trọng về thời gian: Thường (mặc định) hoặc Quan trọng, do người nhập đơn chọn. Thường giữ BR-M07-02. Quan trọng: Bỏ lỡ sau \[15 phút\] (CFG-M07-09) kể từ khi Trễ; cảnh báo Bỏ lỡ báo ngay đồng thời Điều dưỡng phụ trách, Trưởng tầng và Bác sĩ trực, không chờ leo thang. Mức độ cảnh báo giữ Trung bình vì hệ thống chỉ có ba mức (9.3, Q-113); Khẩn cấp dành cho nguy cơ trực tiếp, kích hoạt quy trình khẩn cấp (9.5).
- **BR-M07-28 (Q-430):** Khi trở về từ bệnh viện (không áp khi tiếp nhận), đơn Quan trọng có trong giấy ra viện được Tiếp tục tạm cho tới khi phiếu đối chiếu được xác nhận. Lệnh bắt buộc ghi căn cứ là giấy ra viện (BR-M07-16, đính kèm ảnh); hệ thống không tự kiểm "có trong giấy ra viện". Người thực hiện: Bác sĩ hoặc Điều dưỡng (Q-461). Đơn chuyển Hiệu lực, liều tính từ lúc lệnh, liều trước đó giữ Tạm dừng. Phiếu đối chiếu được xác nhận thì quyết định từng dòng của phiếu thay cho Tiếp tục tạm.
- **BR-M07-29 (Q-431):** Phiếu đối chiếu: Mở → Chờ xác nhận → Đã xác nhận. Người xác nhận Trả lại phiếu Chờ xác nhận bắt buộc có lý do, phiếu về Mở để người thực hiện sửa rồi gửi lại. Phiếu lập khi trở về từ bệnh viện: người xác nhận so với giấy ra viện (BR-M05-32) và các đơn trước khi nhập viện; thiếu thì Trả lại. Quá \[8 giờ\] (CFG-M07-10) chưa được xác nhận thì ngoài cảnh báo ở BR-M07-09, báo thêm Trưởng tầng và Quản lý viện, mức độ giữ Trung bình (9.3, BR-M05-01). Hệ thống không tự lập phiếu "theo yêu cầu chuyên môn" khi nhập đơn bên ngoài (BR-M07-25, Q-306, Q-307, Q-340); khi nhập đơn bên ngoài trùng hoạt chất hoặc thay thuốc đang dùng, hệ thống cảnh báo theo BR-M07-06 và người nhập tự lập phiếu bằng lệnh nếu cần.

**Thuốc gia đình gửi, tầng thiếu Điều dưỡng và phạm vi**

- **BR-M07-30 (Q-434):** Khi tiếp nhận thuốc gia đình gửi, Điều dưỡng kiểm bốn mục, mỗi mục Đạt hoặc Không đạt: nhãn thuốc, hạn dùng, bao bì, đúng tên người cao tuổi. Có mục Không đạt thì không chọn được "Được sử dụng" (chỉ Chỉ giữ hộ, Hoàn trả, hoặc Hủy); sửa kết quả kiểm tra bằng bản đính chính có lý do. Khi đơn gắn bị ngừng, người cao tuổi chuyển đi hoặc qua đời, hoặc thuốc hết hạn dùng, Điều dưỡng ghi Hoàn trả hoặc Hủy; cả hai bắt buộc ghi người chứng kiến (một nhân viên khác người thực hiện, hoặc người đại diện nhận trả) và thời điểm. Hủy do hết hạn dùng chỉ khi đã qua ngày hạn dùng, bắt buộc lý do và người thân được thông báo như khi hết hạn dùng. Các điều kiện chặn Kết thúc lưu trú (5.6) và danh sách việc sau qua đời (6.8) giữ nguyên. Quy tắc này không áp cho thuốc kiểm soát đặc biệt ở mức pháp lý (Q-63).
- **BR-M07-31 (Q-436):** Khi tầng/khu vực không có Điều dưỡng nào có ca (BR-M07-21), Quản lý viện chỉ định một Điều dưỡng đang có ca ở tầng khác, có giấy phép còn hiệu lực (Q-61), phụ trách tạm; lệnh ghi tầng, ca, người chỉ định và lưu lịch sử. Người được chỉ định xác nhận được liều của tầng đó như Điều dưỡng có ca tại tầng (kể cả liều chung); quyền hết khi hết ca của tầng được chỉ định hoặc hết ca của chính người đó, mốc nào sớm hơn.
- **BR-M07-32 (Q-437):** Không có kho thuốc nên hệ thống không cảnh báo thuốc nguồn viện sắp hết hoặc sắp hết hạn; Điều dưỡng tự theo dõi và lập yêu cầu mua sắm (11.7). Đây là rủi ro đã chấp nhận (Q-337). Thuốc gây nghiện, hướng thần: sổ theo dõi, đếm số lượng còn, người chứng kiến quản lý ngoài hệ thống theo quy định của Bộ Y tế (Q-63, 24.4); hệ thống chỉ ghi liều và xử lý ghi sau mất kết nối (11.3).

### 11.7. Cung ứng và tiếp nhận thuốc do viện cung cấp

Khi thuốc nguồn viện của một người cao tuổi sắp hết, đã hết, có đơn mới, Bác sĩ đổi thuốc hoặc phát sinh nhu cầu điều trị mới, Điều dưỡng lập **yêu cầu mua sắm loại "thuốc"** (15.10). Mỗi dòng của yêu cầu gồm: người cao tuổi, đơn thuốc liên quan, tên thuốc, hoạt chất, hàm lượng, dạng thuốc, số lượng, đơn vị, đơn giá dự kiến; yêu cầu có thêm lý do, mức ưu tiên (Thường / Gấp), thời điểm cần thuốc và tài liệu liên quan nếu có. Dòng phải gắn một đơn thuốc nguồn "viện cung cấp" Hiệu lực, Tạm dừng hoặc Chờ hiệu lực của người cao tuổi đó. Hệ thống không tự lập yêu cầu (Q-307).

Quản lý viện duyệt hoặc từ chối có lý do như mọi yêu cầu mua sắm; Quản lý viện không đi mua. Yêu cầu mức Gấp chờ duyệt quá \[24 giờ\] thì Quản lý viện được báo (BR-M11-22, Q-435); Phụ trách bộ phận không duyệt. Phụ trách bộ phận của người lập ghi đã mua kèm ngày giao, nhà cung cấp, số tiền thực tế, chứng từ và người giao (BR-M11-18); Kế toán đối chiếu chứng từ (BR-M11-19).

Khi thuốc được giao, Điều dưỡng ghi **lần tiếp nhận thuốc cung ứng** gắn với yêu cầu: kiểm tra đúng thuốc, đúng hàm lượng, đúng dạng, đúng số lượng, hạn dùng, tình trạng; kết quả Đạt hoặc Không đạt (sai lệch, lý do). Một yêu cầu có thể có nhiều lần tiếp nhận (giao nhiều đợt, giao bù sau sai lệch). Không đạt thì người lập yêu cầu và Phụ trách bộ phận được báo để xử lý theo quy trình của viện (đổi, trả, giao bù).

Ánh xạ với trạng thái của tài liệu gốc: "Đang cung ứng" là yêu cầu Đã duyệt chưa ghi đã mua; "Đã giao" là yêu cầu đã ghi đã mua (Chờ đối chiếu trở đi); "Đã nhận" là yêu cầu có lần tiếp nhận Đạt cho mọi dòng.

## 12. Module 08 – Dinh dưỡng

### 12.1. Chế độ ăn

Quản lý: nhu cầu dinh dưỡng; dị ứng; hạn chế thực phẩm; chế độ ăn; bệnh lý liên quan đến chế độ ăn; thực đơn; suất ăn.

Chế độ ăn gán cho người cao tuổi có trạng thái: Đề xuất → (Chờ hiệu lực) → Hiệu lực → Ngừng, xem vòng đời đầy đủ bên dưới. Từ Q-454, chế độ ăn là **ghi chú trong hồ sơ** cho Điều dưỡng, Nhân viên chăm sóc khi phục vụ bữa ăn; chế độ ăn không gắn với thực đơn, món ăn hay suất ăn. Dị ứng của người cao tuổi do Bác sĩ ghi ở hồ sơ sức khỏe (5.2).

- **Danh mục món ăn** (nhóm 1, Q-454): Nhân viên bếp tạo món gồm tên, mô tả, hình ảnh; món không khai thành phần gây dị ứng, chế độ ăn phù hợp hay kết cấu. Vòng đời: Nháp → Hiệu lực (lệnh Đưa vào dùng của Nhân viên bếp) → Ngừng hiệu lực (có lý do); Nháp → Đã hủy. Không có bước Bác sĩ xác nhận; sửa món Hiệu lực áp dụng ngay. Chỉ món Hiệu lực được dùng trong thực đơn.

- **Danh mục chế độ ăn** (nhóm 1) gồm: tên; dấu "liên quan điều trị"; danh sách thành phần bị hạn chế của chế độ ăn (ví dụ "đường" với chế độ tiểu đường). Có đúng một chế độ ăn **mặc định của viện**, không liên quan điều trị, dùng cho người chưa được gán chế độ ăn và cho người thân ở lại. Bỏ món an toàn của chế độ ăn (Q-454).
- **Bản gán chế độ ăn** (nhóm 2, là "chế độ ăn" ở bảng 1.5) gồm: chế độ ăn; kết cấu thức ăn (thường / mềm / xay nhuyễn, danh sách cố định); **hạn chế thực phẩm riêng** của người đó (ví dụ kiêng thịt bò); ghi chú nhu cầu dinh dưỡng; thời điểm hiệu lực. Hạn chế thực phẩm ở mục này được lưu tại bản gán, vì hồ sơ sức khỏe (5.2) chỉ quản lý dị ứng, bệnh nền, tiền sử. Nội dung bản gán không sửa được; thay đổi kết cấu hay hạn chế cũng tạo bản gán mới.
- Mỗi người cao tuổi có tối đa một bản gán Hiệu lực và tối đa một bản gán đang chờ (Đề xuất, Chờ hiệu lực). Bản gán do Bác sĩ lập và áp dụng nên không có bước duyệt, không có trạng thái Chờ duyệt hay Từ chối (BR-M08-03). Vòng đời: Đề xuất → Chờ hiệu lực (nếu thời điểm hiệu lực ở tương lai) → Hiệu lực → Ngừng (khi có bản gán mới Hiệu lực, hoặc Kết thúc lưu trú, Qua đời). Bản gán có thời điểm hiệu lực không ở tương lai đi thẳng Đề xuất → Hiệu lực. Các thay đổi thuộc trường hợp (a) → (d) của BR-M08-03 bắt buộc lý do chuyên môn khi Áp dụng, không tạo thêm trạng thái. Bản gán Đề xuất hoặc Chờ hiệu lực bị Bác sĩ hủy (có lý do) hoặc gặp Kết thúc lưu trú, Qua đời thì chuyển **Đã hủy**. Ngừng, Đã hủy là trạng thái cuối. Không có lệnh Ngừng trực tiếp.
- Người Đang lưu trú chưa có bản gán Hiệu lực được hiểu là dùng chế độ ăn mặc định, kết cấu thường, và bác sĩ được nhắc. Việc thiếu bản gán không chặn Hoàn tất tiếp nhận.

### 12.2. Lập thực đơn

Nhân viên bếp lập thực đơn tuần; Quản lý viện duyệt (Q-454). Bác sĩ không tham gia lập hay duyệt thực đơn.

Thực đơn (theo tuần) có vòng đời: Nháp → Chờ công bố → Công bố → Đã áp dụng. Lệnh chuyển Nháp sang Chờ công bố là "Gửi duyệt" của Nhân viên bếp; Quản lý viện duyệt bằng lệnh Công bố hoặc Trả lại.

Chi tiết vòng đời thực đơn:

- Thực đơn là **một thực đơn chung của toàn viện**, theo tuần (thứ 2 → chủ nhật); mỗi tuần có tối đa một thực đơn chưa hủy. Nội dung gồm, với mỗi ngày và mỗi bữa trong danh mục bữa (sáng, trưa, tối và bữa phụ do Quản lý viện thêm): danh sách các món. Thực đơn không chia theo chế độ ăn, không có món thay thế (Q-454).
- **Thông tin cho Bếp khi lập.** Hệ thống tự hiển thị, cho mỗi ngày, bữa: số suất dự kiến (người cao tuổi, người thân ở lại, Quản lý viện và nhân viên có ca bao trùm giờ bữa); số người cao tuổi theo từng loại dị ứng ghi ở hồ sơ sức khỏe (5.2), không kèm tên. Nhân viên không khai dị ứng. Hệ thống không kiểm tra độ phủ, lặp món hay dị ứng: món nấu thế nào do Bếp quyết (không có tồn kho, Q-392; không đối chiếu định lượng, Q-220).
- **Nhân viên bếp lập, Quản lý viện duyệt (Q-454).** Nhân viên bếp lập thực đơn từ các món Hiệu lực rồi Gửi duyệt; Quản lý viện được báo. Quản lý viện xem danh sách thực đơn tuần được gửi tới và duyệt: Công bố, hoặc Trả lại về Nháp kèm lý do (Nhân viên bếp được báo).
- Các lệnh khác: Rút lại (Chờ công bố → Nháp, Nhân viên bếp); Hủy (Nháp → Đã hủy, Nhân viên bếp); thực đơn công bố khi tuần đã bắt đầu chuyển thẳng Đã áp dụng. Thực đơn Công bố hoặc Đã áp dụng không bị hủy, chỉ đổi món theo BR-M08-08.
- **Xem thực đơn.** Mọi người dùng app (nhân viên, người thân, người cao tuổi) xem được thực đơn hôm nay và thực đơn của tuần đã Công bố hoặc Đã áp dụng, thấy tất cả các món trong thực đơn.
- Khi tới thời điểm CFG-M08-07 trước ngày đầu tuần mà tuần kế tiếp chưa có thực đơn Công bố, hệ thống nhắc Nhân viên bếp và báo Quản lý viện (BR-M08-16). Nếu tới lúc chốt suất vẫn chưa có thực đơn, việc chốt vẫn chạy và phiếu mang dấu "chưa có thực đơn công bố".

### 12.3. Chuẩn bị suất ăn

Bếp nhận thông tin: thực đơn; số suất; số người cao tuổi theo từng loại dị ứng, không kèm tên (Q-454). Số suất được điều chỉnh theo người có mặt và chính sách của cơ sở.

### 12.4. Đồ ăn gia đình mang vào

Hệ thống hỗ trợ ghi nhận: người gửi; người cao tuổi; loại đồ ăn; thời gian; số lượng; tình trạng; ghi chú.

Đồ ăn không được sử dụng nếu vi phạm chính sách của cơ sở hoặc không phù hợp với các hạn chế/dị ứng đã được ghi nhận.

Chi tiết:

- Chính sách của cơ sở được thể hiện bằng danh mục **loại đồ ăn bị cấm** (ví dụ đồ uống có cồn, thực phẩm sống, thực phẩm không nhãn) do Quản lý viện quản lý. Điều dưỡng hoặc bác sĩ ghi nhận đồ ăn, gồm cả thành phần chính (chọn từ danh mục dị nguyên, được chọn "không rõ") và hạn dùng nếu có.
- Trạng thái: Không sử dụng / Cần xác nhận / Được sử dụng → Đã kết thúc (trả lại người gửi, hủy bỏ, đã dùng hết). Đồ ăn Không sử dụng không bao giờ chuyển sang Được sử dụng; nếu thông tin được làm rõ thì ghi nhận lại như một lần gửi mới.
- Với đồ ăn tự chế biến hoặc đã mở, người xác nhận cho dùng phải ghi hạn dùng. Đồ ăn Được sử dụng tới hạn dùng, hoặc trở nên xung đột do dị ứng mới hay bản gán chế độ ăn mới, được hệ thống chuyển Không sử dụng và điều dưỡng phụ trách được báo.
- Khi đồ ăn Không sử dụng, người gửi là người thân có tài khoản và quan hệ Hiệu lực được báo; lý do liên quan dị ứng, chế độ ăn chỉ hiện cho người có quyền xem sức khỏe.

### 12.5. Chuẩn bị và phân phối suất ăn

**Phiếu bữa ăn.** Lệnh Chốt suất (BR-M08-01) của Nhân viên bếp lập một phiếu bữa ăn cho mỗi tầng/khu, và một phiếu **nhân viên** cho suất của Quản lý viện và nhân viên trong ca, gồm:

- tên các món của bữa theo thực đơn chung;
- tổng số suất.

Phiếu không có suất đặc biệt, món thay thế hay thông tin sức khỏe (Q-454, 19.3). Khi phục vụ, Điều dưỡng và Nhân viên chăm sóc đối chiếu ghi chú dị ứng (5.2) và chế độ ăn (12.1) trong hồ sơ người cao tuổi.

**Trạng thái phiếu bữa ăn:**

| Trạng thái  | Người chuyển | Ý nghĩa                                                  |
| ----------- | ------------ | -------------------------------------------------------- |
| Đã chốt     | Hệ thống     | Phiếu được sinh sau thời điểm chốt suất                  |
| Đã chuẩn bị | Bếp          | Bếp đã chuẩn bị xong các suất trên phiếu                 |
| Đã giao     | Bếp          | Bếp đã giao phiếu và suất ăn tới tầng/khu (BR-M08-10)    |
| Đã nhận     | Tầng         | Người nhận tại tầng đã kiểm đếm và xác nhận (BR-M08-11)  |
| Có sai lệch | Tầng         | Tầng báo thiếu/sai; phiếu quay lại bếp xử lý (BR-M08-11) |

Luồng chính: Đã chốt → Đã chuẩn bị → Đã giao → Đã nhận; hoặc từ Đã giao sang Có sai lệch.

Chi tiết phiếu bữa ăn:

- Phiếu chỉ được lập cho tầng/khu có ít nhất một suất; tầng/khu chưa có phiếu mà nhận phát sinh "+" thì phiếu được lập khi Nhân viên bếp xác nhận nhận phát sinh đó (DBR-27 áp cho tầng/khu có suất). Người bán trú thuộc phiếu của khu bán trú; người thân ở lại thuộc phiếu của tầng người cao tuổi được gắn.
- Có sai lệch → Đã giao khi bếp ghi cách xử lý (bổ sung suất / đổi suất / khác), rồi tầng xác nhận Đã nhận; lịch sử sai lệch giữ nguyên. Đã chuẩn bị → Đã chốt khi có phát sinh làm thêm suất. Đã nhận là trạng thái cuối.
- Phát sinh tới sau khi phiếu Đã giao được giao như **phần bổ sung** của phiếu, có người, thời điểm giao và nhận, và có thể bị báo sai lệch riêng; phiếu không quay lại trạng thái trước. Sau Đã nhận, thiếu suất xử lý bằng yêu cầu suất bổ sung (BR-M08-01), suất sai đã phục vụ xử lý theo BR-M08-14 hoặc ghi sự cố.

**Suất đặc biệt, nhãn suất đặc biệt** *(Bỏ theo Q-454)*. Mọi suất trong bữa như nhau; Bếp tự quyết cách nấu theo số người cao tuổi theo loại dị ứng (12.2). Dị ứng, chế độ ăn của từng người do nhân viên tại tầng đối chiếu trong hồ sơ khi phục vụ (BR-M08-14).

**Lưu mẫu thức ăn (Q-39, Q-146).** Mỗi bữa có một bản ghi lưu mẫu, gồm danh sách **mọi món được nấu trong bữa** (các món của bữa trong thực đơn chung, mỗi món một mẫu), với mỗi món: đã lưu mẫu hay không và lý do nếu không lưu; thời điểm lưu; người lưu; thời điểm hủy mẫu. Món không lưu được có lý do thì không chặn giao phiếu, nhưng được báo cho bác sĩ và Quản lý viện. Mục này tham chiếu quy định kiểm thực ba bước và lưu mẫu thức ăn đối với bếp ăn tập thể của Bộ Y tế; hệ thống chỉ ghi nhận, không thay quy định đó; cần đối chiếu văn bản hiện hành khi triển khai.

### 12.6. Quy tắc nghiệp vụ Module 08

- **BR-M08-01:** Từ mốc \[2 giờ\] trước mỗi bữa, Nhân viên bếp thực hiện lệnh Chốt suất; hệ thống tính sẵn tổng số suất của bữa = số người cao tuổi dự kiến có mặt trong bữa (đã trừ Tạm vắng, Điều trị tại bệnh viện, Hoạt động bên ngoài, bán trú không có mặt) + người thân ở lại có đăng ký ăn + Quản lý viện và nhân viên có ca bao trùm giờ bữa (Q-454; không chia theo chế độ ăn). Thay đổi sau thời điểm chốt được gửi cho bếp dưới dạng phát sinh. Quá mốc mà bữa chưa được chốt thì hệ thống nhắc Nhân viên bếp (Q-306). Cách tính:
  - Người Tạm vắng hoặc Hoạt động bên ngoài **được tính** nếu lượt vắng hoặc chuyến đi có thời điểm dự kiến trở lại không muộn hơn giờ bữa dự kiến; suất mang dấu "dự kiến trở về". Tới giờ bữa mà người đó chưa trở về thì hệ thống ghi phát sinh "−1" chỉ để ghi nhận (không cần bếp xác nhận, không chặn giao phiếu); suất thành "suất giữ" tại tầng tới hết ngưỡng giao trễ (CFG-M08-04), người đó về trong khoảng này thì được phục vụ suất giữ. Lượt vắng không có thời điểm dự kiến trở lại, và người Điều trị tại bệnh viện, không được tính.
  - Người bán trú được tính khi có lịch đến bao trùm giờ bữa, ngày đó không phải ngày khu bán trú nghỉ, và trạng thái có mặt là Chưa đến hoặc Có mặt (3.4).
  - Người thân ở lại chỉ được tính khi lượt ở lại **Đang ở lại** (14.4); lượt bắt đầu sau thời điểm chốt và trước giờ bữa tạo phát sinh "+1".
  - Phát sinh chỉ được hệ thống tự tạo cho thay đổi xảy ra trước giờ bữa dự kiến; một thay đổi ảnh hưởng nhiều bữa tạo một phát sinh cho mỗi bữa đã chốt mà chưa tới giờ. Sau giờ bữa, người nhận tại tầng lập **yêu cầu suất bổ sung** có lý do cho người đang có mặt, tới hết ngưỡng giao trễ; yêu cầu này được gửi bếp như một phát sinh.
- **BR-M08-02:** *(Bỏ theo Q-454: không cảnh báo dị ứng, không chọn món thay thế, không dùng món an toàn khi lập thực đơn và khi chốt suất.)* Hệ thống chỉ hiển thị cho Bếp số người cao tuổi theo từng loại dị ứng, không kèm tên (12.2).
- **BR-M08-03:** Bác sĩ lập bản gán chế độ ăn và chịu trách nhiệm chuyên môn, nên bản gán không có bước duyệt: trường hợp (a) → (d) dưới đây bắt buộc ghi lý do chuyên môn và chuyển Hiệu lực (hoặc Chờ hiệu lực) ngay; bản gán không có trạng thái Chờ duyệt hay lệnh Từ chối. Bản gán mới bắt buộc lý do chuyên môn khi, so với bản gán Hiệu lực (hoặc chế độ ăn mặc định nếu chưa có): (a) chuyển sang một chế độ ăn liên quan điều trị khác chế độ đang dùng; (b) rời khỏi chế độ ăn liên quan điều trị đang dùng; (c) giữ chế độ ăn liên quan điều trị nhưng chuyển kết cấu cứng hơn (xay nhuyễn → mềm → thường); (d) giữ chế độ ăn liên quan điều trị nhưng bỏ bớt một hạn chế riêng (thay một hạn chế bằng hạn chế khác cũng tính là bỏ). Các thay đổi khác, gồm thêm hạn chế hoặc chuyển kết cấu mềm hơn khi đang dùng chế độ ăn liên quan điều trị, được bác sĩ áp dụng ngay.
- **BR-M08-04:** Đồ ăn gia đình mang vào được hệ thống đối chiếu với dị ứng và hạn chế đã ghi nhận. Vi phạm thì trạng thái là Không sử dụng; còn nghi vấn thì cần điều dưỡng hoặc bác sĩ xác nhận trước khi cho dùng. Vi phạm gồm: loại đồ ăn bị cấm, hạn dùng đã qua, thành phần trùng dị ứng Hiệu lực, hạn chế riêng hoặc hạn chế của chế độ ăn đang dùng. Nghi vấn gồm ít nhất: thành phần "không rõ" hoặc loại "khác"; người nhận có dị ứng không kiểm tra tự động; kết cấu thức ăn của người nhận khác "thường"; đồ ăn đã mở hoặc tự chế biến; người gửi không có quan hệ Hiệu lực; người nhận đang dùng chế độ ăn liên quan điều trị.
- **BR-M08-05:** Khi BR-M04-09 kích hoạt (ăn kém kéo dài) hoặc BR-M05-04 phát hiện sụt cân, hệ thống báo bác sĩ xem lại chế độ ăn; hệ thống không tạo yêu cầu (Q-307). Bác sĩ quyết định giữ nguyên hoặc lập bản gán chế độ ăn mới (BR-M08-03). Thông báo này là thông báo duy nhất tới bác sĩ cho sự kiện ăn kém kéo dài (thay cho nhắc riêng ở BR-M04-09).

- **BR-M08-06:** *(Bỏ theo Q-454: không kiểm tra độ phủ.)*
- **BR-M08-07:** *(Bỏ theo Q-454: không cảnh báo lặp món, dị ứng.)*
- **BR-M08-08:** Thực đơn đã công bố chỉ đổi món bằng lệnh Đổi món có lý do. Lệnh Đổi món do Nhân viên bếp thực hiện, chỉ dùng món Hiệu lực, có hiệu lực ngay khi có lý do, không cần duyệt; Quản lý viện được báo (Q-454). Thay đổi sau thời điểm chốt suất (BR-M08-01) được đánh dấu phát sinh; không áp cho bữa đã qua giờ bữa dự kiến. Nhân viên bếp và Quản lý viện xem được lịch sử đổi món.

**Chuẩn bị và phân phối suất ăn**

- **BR-M08-09:** Lệnh Chốt suất lập phiếu bữa ăn theo tầng/khu, và phiếu nhân viên cho Quản lý viện, nhân viên trong ca (Q-454). Suất của người thân ở lại có đăng ký ăn được tính vào tầng tương ứng.
- **BR-M08-10:** Khi bếp chuyển phiếu sang Đã giao, hệ thống ghi người giao và thời điểm giao (bỏ điều kiện suất đặc biệt, Q-454).
- **BR-M08-11:** Người nhận tại tầng kiểm đếm rồi xác nhận Đã nhận, hoặc báo Có sai lệch kèm nội dung. Bếp xử lý bổ sung hoặc đổi suất, và mọi sai lệch được lưu lịch sử. Người nhận tại tầng là Trưởng tầng, Điều dưỡng hoặc Nhân viên chăm sóc (kể cả Người phụ trách ca) có phạm vi phân công tại tầng/khu của phiếu trong ca đang diễn ra; với phiếu khu bán trú là nhân viên thuộc các vai trò đó được phân công tại tầng/khu vực mà khu nghỉ bán trú gắn vào (7.1); nếu tầng/khu vực đó không có ai được phân công trong ca, cảnh báo giao trễ (BR-M08-12) gửi Quản lý viện. Mỗi phiếu chỉ có một lần xác nhận Đã nhận. Người nhận tại tầng cũng xác nhận nhận, hoặc báo sai lệch, cho từng **phần bổ sung** của phiếu (12.5).
- **BR-M08-12:** Quá giờ bữa dự kiến \[30 phút\] (CFG-M08-04) mà phiếu chưa ở trạng thái Đã giao thì hệ thống cảnh báo nhẹ cho trưởng tầng và bếp.
- **BR-M08-13:** Thay đổi phát sinh sau thời điểm chốt (BR-M08-01, BR-M08-08) phải được bếp xác nhận đã nhận. Chưa xác nhận trước giờ bữa \[30 phút\] (CFG-M08-05) thì nhắc bếp.
- **BR-M08-14:** Khi phục vụ bữa ăn, Điều dưỡng và Nhân viên chăm sóc đối chiếu ghi chú dị ứng (5.2) và chế độ ăn (12.1) trong hồ sơ người cao tuổi trước khi phục vụ; hệ thống không xác nhận suất, không chặn ghi nhận (Q-454). Nếu người cao tuổi đã ăn món gây dị ứng, nhân viên ghi nhận sự cố, mức theo triệu chứng, nguồn "ăn uống" (Q-307).
- **BR-M08-15:** Mỗi bữa phải có bản ghi lưu mẫu trước khi phiếu chuyển Đã giao. Bản ghi gồm mọi món được nấu trong bữa, mỗi món một mẫu; món không lưu được thì ghi lý do và không chặn giao (12.5). Mẫu được nhắc hủy sau \[24 giờ\] (CFG-M08-06). (Q-39, Q-146)
- **BR-M08-16:** Tới thời điểm \[2 ngày\] trước ngày đầu tuần (CFG-M08-07) mà tuần kế tiếp chưa có thực đơn Công bố, hệ thống nhắc Nhân viên bếp và báo quản lý viện (12.2, Q-454).

**Kho nguyên liệu** *(Bỏ theo Q-392)*

- **BR-M08-17:** *(Bỏ theo Q-392; hệ thống không quản lý kho nguyên liệu)*
- **BR-M08-18:** *(Bỏ theo Q-392)*
- **BR-M08-19:** *(Bỏ theo Q-392)*
- **BR-M08-20:** *(Bỏ theo Q-392)*

### 12.7. Kho nguyên liệu nấu ăn *(Bỏ theo Q-392)*

Hệ thống không quản lý kho nguyên liệu (danh mục nguyên liệu, lô, phiếu nhập, phiếu xuất, phiếu kiểm kê, tồn). Bộ phận Bếp mua nguyên liệu bằng yêu cầu mua sắm loại "nguyên liệu" (15.10); kiểm tra nguyên liệu đầu vào (bước 1 của kiểm thực ba bước) làm ngoài hệ thống. Giữ số mục để không đánh số lại.

## 13. Module 09 – Nhân sự và ca trực

### 13.1. Hồ sơ nhân viên

Quản lý: họ tên; chức danh; chuyên môn; trạng thái làm việc; giấy phép hành nghề nếu thuộc đối tượng phải có; phạm vi hành nghề; đào tạo; đào tạo sơ cứu; thời hạn đào tạo; lịch sử. Hệ thống cảnh báo trước thời hạn cần gia hạn.

Trạng thái làm việc: Đang làm việc, Nghỉ việc (lệnh Cho nghỉ việc, Nhận lại làm việc). Giấy phép/đào tạo được ghi theo bản: gia hạn bằng bản mới thay thế bản cũ; giấy phép bị đình chỉ trước hạn được ghi nhận thu hồi kèm lý do và ngày hiệu lực; không xóa. Giấy phép/đào tạo còn hiệu lực tới hết ngày hết hạn.

Quản lý viện quản lý hồ sơ của **mọi** nhân viên, kể cả nhân viên không dùng hệ thống (ví dụ nhân viên vệ sinh, bảo vệ, lái xe). Hồ sơ nhân viên không kéo theo tài khoản: một nhân viên chỉ được cấp tài khoản khi chức danh của họ ứng với một vai trò ở 2.3, tức là khi họ có nghiệp vụ cần ghi nhận trên hệ thống. Nhân viên không có tài khoản không có trong lịch ca, phân công hay phủ tối thiểu của Module 09.

**Import danh sách nhân viên (Q-382).** Quản lý viện tạo được nhiều hồ sơ nhân viên một lần bằng file Excel theo mẫu của hệ thống. Hệ thống kiểm tra và hiện xem trước từng dòng; chỉ khi không còn dòng lỗi thì Quản lý viện xác nhận và mọi hồ sơ được tạo trong một lần. Import chỉ tạo hồ sơ mới: không tạo tài khoản, không gán bộ phận, không ghi giấy phép, đào tạo, không sửa hồ sơ đã có (BR-M09-18).

### 13.1a. Bộ phận

**Bộ phận** là danh mục (nhóm 1 ở 1.5) do Quản lý viện quản lý. Giá trị khởi tạo:

| Bộ phận | Nhân viên thường thuộc | Tài sản tự quản lý |
| --- | --- | --- |
| Y tế | Bác sĩ, Điều dưỡng | Thiết bị y tế của viện (máy tạo oxy, máy đo) |
| Chăm sóc | Trưởng tầng, Nhân viên chăm sóc | Giường, xe lăn, nệm chống loét, đồ dùng tại tầng |
| Bếp | Nhân viên bếp | Thiết bị bếp |
| Hành chính – Kế toán | Hành chính, Kế toán | Xe đưa đón, đồ nội thất, thiết bị văn phòng |

- Nhân viên có thể không có tài khoản (13.1). Mỗi tài khoản nhân viên thuộc đúng một bộ phận tại một thời điểm; đổi bộ phận được ghi lịch sử. Ngoại lệ: Quản lý viện không thuộc bộ phận nào. Bộ phận không phải vai trò và không tạo quyền ngoài các quyền nêu ở 7.7, 15.10.
- Quản lý viện chỉ định một **Phụ trách bộ phận** (nhiệm vụ, 2.4) cho mỗi bộ phận, trong số nhân viên của bộ phận đó. Nhân viên được giao nhiệm vụ Phụ trách bộ phận phải có tài khoản hệ thống đang hoạt động để thực hiện các lệnh tương ứng; nhân viên không có tài khoản không được giao nhiệm vụ này.
  - Mỗi bộ phận luôn có đúng một Phụ trách bộ phận; không ai làm thay, kể cả Quản lý viện.
  - Quản lý viện đổi Phụ trách bộ phận thì chỉ định người mới trong cùng lệnh. Nhân viên đang là Phụ trách bộ phận chỉ bị Cho nghỉ việc, khóa tài khoản hoặc chuyển bộ phận khi lệnh đó chỉ định luôn người thay.
  - Bộ phận mới tạo chưa có Phụ trách bộ phận thì các lệnh tài sản, yêu cầu mua sắm của bộ phận bị chặn và Quản lý viện được nhắc.
  - Quản lý viện và Kế toán không được giao nhiệm vụ Phụ trách bộ phận. Phụ trách bộ phận Hành chính – Kế toán là nhân viên vai trò Hành chính.
- Phụ trách bộ phận lập yêu cầu mua sắm (15.10) và quản lý tài sản của bộ phận (7.7).

### 13.2. Ca trực

Ca có: tên ca; thời gian; khu vực; nhân viên; người phụ trách. Thời gian ca phải cấu hình được.

Ví dụ khảo sát: Ca ngày 07:00–18:00; Ca đêm 18:00–07:00 hôm sau. Đây là cấu hình tham chiếu, không phải giá trị cố định của sản phẩm.

**Lịch ca (sửa theo Q-397).** Lịch ca do người lập lịch lập theo tháng bằng tay (feature 008); không có mẫu xoay ca, nhóm xoay ca, phủ tối thiểu, lời mời nhận ca thay. Lịch có trạng thái Nháp → Đã công bố; sau khi công bố, đổi ca và nghỉ đột xuất đi qua yêu cầu có duyệt, không sửa lịch trực tiếp. Ca thiếu người do Trưởng tầng tự bổ sung nhân viên vào ca.

- Phạm vi của ca là một tầng, một khu vực hoặc toàn viện. Mẫu ca khai báo có yêu cầu bàn giao hay không (mặc định: có với tầng/khu vực, không với toàn viện). Ca toàn viện dùng cho Bác sĩ trực và các vai trò phục vụ toàn viện; lịch toàn viện do Quản lý viện lập và công bố. Ca kéo qua hai tháng thuộc lịch của tháng chứa giờ bắt đầu.
- Ranh giới feature (Q-77): feature 008 sở hữu lịch ca (lập tay, công bố, các lệnh Ghi nhận vắng ca, Bổ sung nhân viên vào ca, Chuyển người phụ trách ca, Hủy ca); feature 015 sở hữu đổi ca và nghỉ đột xuất có duyệt (Q-397).
- Trạng thái ca: Nháp → Đã công bố → Đang diễn ra → Chờ bàn giao (tới giờ kết thúc mà bàn giao chưa lập xong) → Đã đóng; ca Đã công bố chưa bắt đầu có thể Hủy (chỉ Quản lý viện, có lý do).
- Lịch không công bố được khi còn ca thiếu người phụ trách, khi tầng/khu vực chưa có Trưởng tầng được giao cho cả tháng (Q-86), hoặc khi còn phân công soạn sẵn không hợp lệ. Người lập tự công bố được, bắt buộc lý do, nhật ký đánh dấu "tự duyệt" (Q-10).
- Ghi nhận vắng ca (Q-81) chỉ thực hiện được từ giờ bắt đầu ca trừ \[2 giờ\] (CFG-M15-07) tới giờ kết thúc ca, do Trưởng tầng hoặc Người phụ trách ca của ca đó (Q-80); vắng biết trước phải đi qua yêu cầu nghỉ đột xuất có duyệt. Một lần ghi nhận vắng ca chỉ ảnh hưởng ca đó (Q-91); ca tương lai của nhân viên giữ nguyên. Nghỉ nhiều ca đi qua yêu cầu nghỉ đột xuất; chuyển công việc tương lai về việc chung chỉ áp cho Nghỉ việc (BR-M09-04).

- *(Bỏ theo Q-397: mẫu xoay ca, nhóm xoay ca, lập lịch từ mẫu, thiếu phủ, thiếu ca.)*
- Nghỉ đột xuất có hai dạng: "theo ca" cho ca đã công bố chưa bắt đầu, và "theo ngày" cho ngày thuộc tháng chưa công bố lịch (Q-184). Nghỉ theo ngày đã duyệt được cảnh báo khi xếp nhân viên vào lịch Nháp (feature 008); "ngày nghỉ" là các ca bắt đầu trong ngày đó. Nhân viên tự lập; Trưởng tầng lập thay cho nhân viên tầng mình, Quản lý viện lập thay cho ca toàn viện. Dạng "theo ngày" mọi nhân viên lập được; người lập chọn phạm vi (tầng/khu vực hoặc toàn viện), Trưởng tầng của phạm vi đó duyệt, toàn viện thì Quản lý viện duyệt (Q-397). Người duyệt được duyệt một phần theo từng ca hoặc từng ngày (Q-182).
- Người duyệt yêu cầu đổi ca, nghỉ đột xuất là Trưởng tầng được giao của phạm vi; với ca toàn viện là Quản lý viện (Q-177).

**Phạm vi app ghi vắng ca, chủ dự án chốt2026-11-05:** triển khai phần trực tuyến trước theo lệnh ghi nhận vắng ca hiện có. Khi mất kết nối hoặc chưa nhận được xác nhận máy chủ, giữ nội dung để thử lại với cùng khóa chống trùng cho cùng lệnh; không tự ghi vắng vào hàng đợi hoặc đặt mốc hiệu lực/luật đồng bộ ngoại tuyến khi chưa có hợp đồng được chốt. Quyền, người thay và cửa sổ ghi vắng do backend kiểm theo quy tắc hiện có.

### 13.3. Trưởng tầng

Trưởng tầng có thể: xem người cao tuổi trong tầng; điều phối công việc; phân công; theo dõi thuốc; theo dõi cảnh báo; điều phối hoạt động; kiểm tra công việc chưa hoàn thành; tiếp nhận/bàn giao ca. Trưởng tầng không mặc định có quyền thay đổi y lệnh hoặc kê đơn.

Quản lý viện giao Trưởng tầng cho tầng/khu vực theo khoảng thời gian; một người được giao nhiều tầng, nhưng mỗi tầng có tối đa một Trưởng tầng được giao tại một thời điểm; thay tạm bằng giao có thời hạn (Q-84). Khi tầng tạm thời chưa có Trưởng tầng được giao, nhắc việc dành cho Trưởng tầng gửi Quản lý viện. Quản lý viện không làm thay các lệnh bàn giao và tạm nhận của Trưởng tầng, để giữ đúng quyền "X" ở Phụ lục 27. Quản lý viện được nhắc ngay để giao một Trưởng tầng tạm bằng giao có thời hạn. Trong lúc chờ, Người phụ trách ca đang diễn ra của tầng thực hiện các lệnh đó, trong phạm vi ca của mình.

### 13.4. Phân công

Hỗ trợ: phân công theo tầng; phòng; người cao tuổi; công việc; nhân viên chính; nhân viên hỗ trợ. Đối tượng phân công chỉ gồm tầng/khu vực, phòng, người cao tuổi; không có đối tượng "nhóm người cao tuổi".

Mỗi loại công việc khai báo vai trò và chứng chỉ/đào tạo yêu cầu, ví dụ phát thuốc yêu cầu điều dưỡng có giấy phép còn hiệu lực.

Mỗi người cao tuổi có tối đa một nhân viên chính cho mỗi vai trò tại mỗi thời điểm; phân công theo người cao tuổi thắng theo phòng, theo phòng thắng theo tầng; cùng mức, phân công giới hạn theo loại công việc thắng phân công không giới hạn. Phân công theo tầng/phòng tự áp cho người đang ở đó. Phân công soạn trên lịch Nháp chỉ có hiệu lực (phạm vi dữ liệu, gán công việc, liều) khi lịch được công bố, lúc đó được kiểm tra lại (Q-82).

Trưởng tầng (tầng của ca) và Quản lý viện lập, hủy, kết thúc phân công. Người phụ trách ca chỉ được kết thúc phân công đang hiệu lực trong ca của mình, khi đang có mặt và trong giờ ca, bắt buộc lý do; không lập, không hủy phân công (Q-465). Đổi nhân viên của một phân công là kết thúc phân công cũ và lập phân công mới.

Lịch sử phân công theo ca, giao Trưởng tầng (kể cả giao tạm có thời hạn), bổ sung và gỡ nhân viên khỏi ca, vắng ca và Người phụ trách ca được lưu theo thời gian, làm căn cứ tính phạm vi báo cáo cho khoảng đã qua (18.7, Q-192).

### 13.5. Bàn giao ca

Ca trước bàn giao: tình trạng người cao tuổi; thuốc; chỉ số; sự cố; công việc chưa hoàn thành; cảnh báo; vấn đề cần theo dõi.

Quy trình: Lập bàn giao → Ca sau tiếp nhận → Xác nhận → Công việc tồn chuyển sang ca mới. Nội dung bàn giao đã xác nhận phải được lưu lịch sử.

Trạng thái bàn giao: Bản nháp (Người phụ trách ca lập, BR-M09-06) → Đã lập (người bàn giao hoàn tất) → Đã xác nhận (ca sau) — hoặc Có ý kiến (ca sau phản hồi thiếu sót, quay lại người bàn giao).

- **(Sửa 2026-11-22, Q-441)** Bàn giao chỉ bắt buộc khi tới cửa sổ lập bàn giao (CFG-M09-04) mà ca còn công việc chưa đóng hoặc người cao tuổi trong phạm vi ca còn cảnh báo đang mở; ca không còn gì tồn thì không bắt buộc, vẫn lập được nếu Người phụ trách ca muốn ghi vấn đề cần theo dõi. Mỗi ca có tối đa một bàn giao. Người bàn giao là Người phụ trách ca; người xác nhận là Người phụ trách ca sau, bắt buộc có tên, đủ điều kiện làm việc trong đúng ca sau thuộc lịch đã công bố; khi người đó vắng ca hoặc chưa xác nhận, Trưởng tầng của phạm vi xác nhận thay, không cần có tên trong ca sau (Q-441 thay phần "không có ngoại lệ cho Trưởng tầng" của câu dưới). "Ca sau" là ca cùng phạm vi bắt đầu sớm nhất trong khoảng ca trước; nếu không có thì ca cùng phạm vi bắt đầu sớm nhất sau giờ kết thúc, trong vòng \[24 giờ\] (CFG-M09-09). Nếu không tìm được ca sau thì chưa được xác nhận; không có ngoại lệ cho Trưởng tầng xác nhận ngoài lịch ca sau. Điều kiện người nhận này áp dụng cả khi gửi ý kiến về bàn giao. *(Chủ dự án chốt ngày 2026-11-05.)*
- Ở Bản nháp, người bàn giao sửa được các mục; mục có nguồn đã kết thúc thì người bàn giao ghi đã xử lý hoặc bỏ (công việc đóng; liều được ghi hoặc đính chính; cảnh báo, sự cố đóng); chỉ số vượt ngưỡng và biến động người cao tuổi trong ca luôn được giữ (Q-88). Khi Đã lập, nội dung được chốt; mục phát sinh sau đó được ghi thêm vào phần "Phát sinh sau khi lập".
- Hoàn tất bàn giao bắt buộc có nhận định chung và ghi chú cho từng mục nghiêm trọng: cảnh báo, sự cố mức Khẩn cấp hoặc Trung bình; liều Bỏ lỡ, Từ chối; công việc Bắt buộc đang Quá hạn (Q-83).
- Bàn giao ở Có ý kiến được coi là chưa lập xong: ca không đóng, nằm ở Chờ bàn giao tới khi người bàn giao bổ sung và gửi lại (Q-87).
- **Tự đóng khi xác nhận (Q-93):** khi bàn giao được xác nhận, chỉ công việc vẫn là việc chung chưa ai nhận mới bị tự đóng. Việc Thường quá hạn đã chuyển tạm thành việc chung nhưng đã có nhân viên ca sau nhận thì không bị đóng.
- **Nhận công việc tồn (chủ dự án chốt 2026-11-05):** với lệnh Nhận việc tồn từ ca trước, kiểm ca, phân công/phạm vi, vai trò và chứng chỉ của người nhận tại thời điểm máy chủ xử lý lệnh nhận. Người nhận phải thuộc ca sau đã xếp và đủ điều kiện tại thời điểm đó. Giữ nguyên thời điểm dự kiến, trạng thái và lịch sử công việc; ghi thêm lịch sử nhận việc. Ví dụ việc dự kiến 13:50, người nhận có ca 14:00–22:00 và nhận lúc 14:10 thì kiểm điều kiện người nhận tại 14:10, không yêu cầu người đó có ca lúc 13:50. Đây là ngoại lệ kiểm mốc thời gian cho lệnh nhận việc tồn; không đổi quy tắc giao/phân lại công việc thông thường của BR-M04-13. Việc đã nhận vẫn được bảo vệ theo Q-93 khi xác nhận bàn giao.
- **Hai mục bàn giao trên checklist (chủ dự án chốt 2026-11-05):** “Lập bàn giao cuối ca” hiện cho người có trách nhiệm và được phép xử lý, từ cửa sổ CFG-M09-04 khi chưa lập xong; tắt ở Đã lập/Đã xác nhận; hiện lại ở Có ý kiến khi người đó còn được phép xử lý. “Nhận bàn giao đầu ca” hiện cho người đủ quyền thuộc đúng ca sau đã xếp khi bàn giao trước ở Đã lập; tắt khi Đã xác nhận hoặc đã gửi ý kiến thành Có ý kiến; bên giao bổ sung và gửi lại thành Đã lập thì hiện lại. Hai mục chỉ thể hiện việc cần làm, không tự tạo bản ghi công việc hoặc bàn giao. Không mở quyền xác nhận cho mọi người trong ca.
- **Tạm nhận cảnh báo (Q-94):** trong lúc cảnh báo ở trạng thái "tạm nhận" (BR-M09-08), người tạm nhận thay Điều dưỡng phụ trách ở mọi chỗ Module 05 dùng: là người nhận thông báo và bậc đầu của chuỗi leo thang. Các bậc sau giữ nguyên.

Các quy tắc chi tiết của mục này mang mã BR-M09-12 → BR-M09-17 (13.6).

### 13.6. Quy tắc nghiệp vụ Module 09

**Phân công và ca**

- **BR-M09-01:** Nhân viên có giấy phép hoặc đào tạo bắt buộc đã hết hạn thì không được phân vào loại công việc yêu cầu giấy phép/đào tạo đó.
- **BR-M09-02:** Khi lập ca, hệ thống tính tỷ lệ phục vụ của từng ca theo trọng số mức chăm sóc (mục 4) và cảnh báo ca vượt ngưỡng cấu hình. Quy tắc này chỉ cảnh báo, không chặn. Tỷ lệ phục vụ của một ca = tổng trọng số của người cao tuổi dự kiến có mặt ÷ số Điều dưỡng và Nhân viên chăm sóc có ca, không vắng (Trưởng tầng không tính trừ khi kiêm); ngưỡng là trọng số tối đa trên mỗi nhân viên, cấu hình riêng cho từng mẫu ca. Khi lịch đã công bố, cảnh báo gửi Trưởng tầng, và gửi thêm Quản lý viện khi ca bắt đầu trong vòng \[24 giờ\] (CFG-M09-08).
- **BR-M09-03:** Mỗi ca phải có người phụ trách. Hệ thống không cho xếp một nhân viên vào hai ca chồng giờ và cảnh báo khi số giờ làm liên tục vượt \[16 giờ\].
- **BR-M09-04:** Khi nhân viên chuyển trạng thái Nghỉ việc, tài khoản bị khóa ngay và công việc tương lai của họ chuyển về công việc chung của tầng.
- **BR-M09-05:** Hệ thống cảnh báo trước \[60 ngày\] khi giấy phép hành nghề hoặc đào tạo bắt buộc sắp hết hạn.

**Bàn giao tự động**

- **BR-M09-06:** Từ \[30 phút\] (CFG-M09-04) trước khi kết thúc ca, Người phụ trách ca lập bàn giao; chưa lập thì hệ thống nhắc (Q-306). Bàn giao do người bàn giao tự ghi, gồm các mục: công việc chưa hoàn thành; liều thuốc Trễ, Bỏ lỡ hoặc Từ chối; chỉ số vượt ngưỡng; cảnh báo và sự cố đang mở; người mới nhập, trở về hoặc tạm vắng trong ca. Hệ thống không lập sẵn mục (Q-307). Bàn giao còn gồm liều Mang theo chờ ghi nhận (feature 006); giường Chờ sẵn sàng quá hạn CFG-M03-04 của tầng; người đang vắng từ trước ca chỉ xuất hiện khi đã quá giờ dự kiến trở về. Hoàn tất bắt buộc ghi chú cho từng mục nghiêm trọng (Q-83); cách xác định mục "đã xử lý xong" theo 13.5 (Q-88).
- **BR-M09-07:** Không thể đóng ca khi chưa lập bàn giao. Ca sau chưa xác nhận sau \[30 phút\] từ đầu ca thì nhắc trưởng tầng. Bàn giao ở Có ý kiến được coi là chưa lập xong; ca ở Chờ bàn giao và người phụ trách ca cùng Trưởng tầng được nhắc.
- **BR-M09-08:** Sau khi ca sau xác nhận, công việc tồn chuyển sang checklist ca mới và trách nhiệm với cảnh báo đang mở chuyển sang ca mới: Điều dưỡng phụ trách người cao tuổi trong ca mới, nếu không có thì Người phụ trách ca mới. **(Sửa 2026-11-22)** Công việc tồn được giao cho người được phân công người cao tuổi đó trong ca mới, đúng vai trò thực hiện và đủ chứng chỉ, phân công chính trước; Điều dưỡng chỉ nhận thay việc của Nhân viên chăm sóc (Q-214) khi ca mới không có Nhân viên chăm sóc phù hợp; không có ai thì thành công việc chung. Cách chọn này cũng áp khi phân công thay đổi trong ca. Bàn giao đã xác nhận không sửa được. Từ giờ bắt đầu ca sau, nếu bàn giao chưa được xác nhận: cảnh báo và sự cố đang mở của người ca trước đã hết ca được Người phụ trách ca sau (không có thì Trưởng tầng) tạm nhận; công việc chưa đóng và liều chờ ghi nhận của họ tạm thành công việc chung, liều chung của tầng. Khi xác nhận, việc chuyển chính thức áp như trên.

**Lịch ca**

- **BR-M09-09:** *(Sửa theo Q-397)* Trưởng tầng (tầng được giao) hoặc Quản lý viện (lịch toàn viện) lập lịch ca tháng bằng tay (feature 008), không có mẫu xoay ca; không ghi đè lịch đã có; người lập lịch chọn người phụ trách ca.
- **BR-M09-10:** Yêu cầu đổi ca giữa hai nhân viên cần người nhận ca đồng ý và trưởng tầng duyệt. Trước khi duyệt, hệ thống kiểm tra BR-M09-01 (chứng chỉ) và BR-M09-03 (chồng giờ, giờ làm liên tục). Gồm đổi hai chiều và nhận thay một chiều, chỉ trong cùng phạm vi (Q-179). Hai người phải có chung ít nhất một vai trò hệ thống (Q-191, sửa theo Q-397). Phân công của người nhường chuyển cho người nhận nếu đạt BR-M09-01, không đạt thì thành việc chung. Người nhường là người phụ trách ca mà không có ai đủ điều kiện thay thì không duyệt được (Q-187). Yêu cầu hết hiệu lực khi tới giờ ca; nhắc trước CFG-M09-11. Ca toàn viện do Quản lý viện duyệt (Q-177).
- **BR-M09-11:** *(Sửa theo Q-397)* Không có phủ tối thiểu, cảnh báo thiếu phủ, lời mời nhận ca thay; khi nghỉ đột xuất, đổi ca hoặc vắng ca làm ca thiếu người, Trưởng tầng tự bổ sung nhân viên vào ca (feature 008). Nghỉ đột xuất vẫn được duyệt khi người nghỉ là người phụ trách ca (ca gắn dấu "thiếu người phụ trách", Q-187) hoặc là trưởng đoàn, người đi cùng của chuyến đi (nhiệm vụ bị gỡ, Q-185).
- **BR-M09-12:** Một ca dài tối đa 24 giờ; giờ bắt đầu bằng giờ kết thúc là ca 24 giờ.
- **BR-M09-13:** Đổi Người phụ trách ca thì người bàn giao của bàn giao đang dở đổi theo.
- **BR-M09-14:** Nhân viên có ca nhưng chưa có phân công vẫn được tính vào tỷ lệ phục vụ (BR-M09-02); yêu cầu đổi mức chăm sóc đang chờ duyệt không được tính trước.
- **BR-M09-15:** Chỉ phân công ở trạng thái đã công bố, đang hiệu lực mới tạo phạm vi dữ liệu; phân công Nháp, đã kết thúc hoặc đã hủy thì không.
- **BR-M09-16:** Danh sách "còn phân công" chặn Ngừng hiệu lực một tầng gồm cả phân công Nháp, giao Trưởng tầng còn hiệu lực và ca chưa đóng (7.1).
- **BR-M09-17:** Nghỉ dài ngày (thai sản, ốm dài) thể hiện bằng việc không xếp ca: tài khoản không tự khóa, Quản lý viện khóa tay khi cần; cảnh báo đào tạo, giấy phép sắp hết hạn vẫn chạy; người nghỉ là Trưởng tầng được giao thì Quản lý viện kết thúc hoặc rút ngắn giao và lập giao có thời hạn cho người thay (cần Quản lý viện đối chiếu, 24.4).
- **BR-M09-18 (Q-382):** Quản lý viện tải file mẫu Excel (.xlsx) của hệ thống; mỗi dòng một nhân viên gồm họ tên, chức danh, số điện thoại, ngày bắt đầu làm việc (bắt buộc), chuyên môn, email (không bắt buộc). Một file tối đa \[500 dòng\] (CFG-M09-13). Hệ thống kiểm tra từng dòng: đủ ô bắt buộc; ngày đúng định dạng; số điện thoại gồm 10 chữ số, bắt đầu bằng 0; email đúng định dạng nếu có; số điện thoại không trùng hồ sơ nhân viên đã có (mọi trạng thái làm việc) và không trùng dòng khác trong file. Kết quả xem trước liệt kê từng dòng: hợp lệ, hoặc lỗi kèm cột và lý do; bước xem trước không ghi dữ liệu. Còn ít nhất một dòng lỗi thì không nhập được dòng nào; Quản lý viện sửa file và tải lại. Không còn lỗi thì Quản lý viện xác nhận; hệ thống kiểm tra lại lúc xác nhận và tạo mọi hồ sơ trong một lần (hoặc toàn bộ, hoặc không), trạng thái Đang làm việc, nguồn "import"; có dòng mới trùng giữa hai bước thì lệnh xác nhận bị từ chối toàn bộ kèm danh sách dòng lỗi. Nhân viên đã Nghỉ việc quay lại dùng lệnh Nhận lại làm việc, không import. Mỗi lần import được ghi nhật ký: người thực hiện, thời điểm, tên file, số dòng, danh sách hồ sơ đã tạo; hệ thống không lưu file gốc.

## 14. Module 10 – Người thân và gia đình

Module này thuộc nhóm chức năng "Chăm sóc" (1.6).

### 14.1. Hồ sơ người thân

Quản lý: họ tên; quan hệ; số liên hệ; người đại diện; người liên hệ chính; người được phép đón; quyền nhận thông tin.

Quyền được cấp theo từng người thân, gồm: xem sức khỏe; xem chi phí; nhận thông báo khẩn; đăng ký thăm; được phép đón; được yêu cầu thay đổi dịch vụ. Mỗi người cao tuổi có đúng một người liên hệ chính và ít nhất một người đại diện.

Danh sách người được phép đón và quyền xem sức khỏe là dữ liệu kiểm soát, không sửa tự do: thêm hoặc bỏ một người phải có người đại diện xác nhận (qua cổng hoặc bản ký) hoặc quản lý duyệt, và được ghi lịch sử. Quyền xem sức khỏe chỉ bật được khi bản đồng ý chia sẻ dữ liệu (5.1) bao gồm người thân đó.

- **Quyền ban đầu (Q-126):** khi lập quan hệ, mọi quyền mặc định tắt. Quyền ban đầu được bật qua **phiếu đăng ký người thân** có chữ ký của người đại diện (người ký hợp đồng); Hành chính ghi nhận kèm bản scan, và mỗi quyền ghi trên phiếu có hiệu lực ngay, kể cả quyền của chính người đại diện. Không có phiếu thì quyền chỉ bật qua yêu cầu BR-M10-07 do Quản lý viện duyệt.
- **Người đại diện (Q-127):** người đại diện đầu tiên do Hành chính đặt kèm bằng chứng, không cần duyệt. Khi đã có người đại diện, việc thêm hoặc thôi người đại diện đi qua yêu cầu BR-M10-07. Yêu cầu chỉ có hiệu lực khi một người đại diện hiện có **khác** người bị tác động xác nhận, hoặc Quản lý viện duyệt.
- **Dấu "được tự về" (Q-125):** người cao tuổi bán trú có thể có dấu này. Dấu bật hoặc tắt qua yêu cầu BR-M10-07.
- **Người liên hệ chính (Q-96, spec 009):** luôn nhận thông báo Khẩn cấp; quyền "nhận thông báo khẩn" của người này không tắt được.
- **Mong muốn về khách thăm và người được phép đón (Q-351):** người cao tuổi có thể nêu mong muốn về người được thăm, người được đón mình (muốn hoặc không muốn một người cụ thể). Mong muốn được ghi kèm nguồn, người ghi, thời điểm (BR-M01-14), xem lại và thay được theo ý người cao tuổi. Hệ thống không tự đổi quyền theo mong muốn (Q-307); việc đổi quyền đi qua BR-M10-07. Yêu cầu BR-M10-07 hoặc quyền trên phiếu đăng ký người thân (Q-126) trái với mong muốn đang hiệu lực không có hiệu lực bằng xác nhận của người đại diện; chỉ có hiệu lực khi Quản lý viện duyệt, bắt buộc lý do và ghi đã trao đổi với người cao tuổi. Yêu cầu bỏ người được phép đón vẫn có hiệu lực ngay (BR-M10-07). Khi người cao tuổi đã bị Tòa án tuyên mất năng lực hành vi dân sự hoặc có khó khăn trong nhận thức, làm chủ hành vi, người đại diện theo pháp luật thực hiện theo quyết định của Tòa án; mong muốn đã ghi trước đó vẫn được giữ. Người ghi mong muốn: Hành chính, Trưởng tầng, Điều dưỡng có phạm vi với người cao tuổi; Quản lý viện xem (Q-364, Phụ lục 27).

### 14.2. Thăm nom

Quản lý: người thăm; người cao tuổi; thời gian; trạng thái; lịch sử vào/ra.

Trạng thái lượt thăm: Đã duyệt → Đã vào → Đã ra / Không đến / Hủy. Lượt thăm không có trạng thái Đăng ký hay Từ chối.

- **Tự duyệt (Q-119):** đăng ký đạt mọi kiểm tra của BR-M10-02 thì lượt được tạo thẳng ở Đã duyệt và giữ chỗ trong khung. Đăng ký không đạt bị từ chối ngay kèm lý do và không tạo lượt.
- **Tham số:** khung giờ và sức chứa theo CFG-M10-04; thời hạn đăng ký trước theo CFG-M10-05; số người tối đa mỗi lượt theo CFG-M10-06; nhắc ghi giờ ra theo CFG-M10-07.
- **Khoanh vùng (Q-120):** lượt Đã duyệt của người cao tuổi trong vùng vừa bị khoanh vùng tự chuyển Hủy với lý do "khu đang khoanh vùng", trả chỗ và báo người đăng ký. Gỡ vùng không khôi phục lượt đã hủy.

### 14.3. Đón người cao tuổi

Khi người thân đón: Kiểm tra người được phép đón → Xác nhận danh tính → Ghi nhận thời gian → Ghi nhận người bàn giao. Áp dụng cho: tạm vắng; đi chơi; bán trú về; kết thúc lưu trú.

- **Người thực hiện quy trình đón (Q-121):** là người có quyền thực hiện lệnh nguồn:
  - Hành chính, Trưởng tầng với Cho tạm vắng;
  - Hành chính, Nhân viên chăm sóc (Điều dưỡng làm được theo 2.4) với Điểm danh về bán trú;
  - Hành chính với Kết thúc lưu trú.
- **Ngoại lệ đón:** có hiệu lực trong CFG-M10-08 và dùng tối đa một lần. Bản ghi đón chưa dùng còn làm căn cứ trong CFG-M10-09.
- **Tự về (Q-125):** người bán trú có dấu "được tự về" đang bật được điểm danh về không cần người đón. Hệ thống vẫn ghi bản ghi đón loại "Tự về" với thời điểm và nhân viên tiễn.
- **Viện đưa về:** bản ghi đón có thêm loại "Viện đưa về" cho người bán trú. Người đưa về là người có quyền Điểm danh về bán trú (Hành chính, Nhân viên chăm sóc; Điều dưỡng, Q-214) và thực hiện quy trình đón tại nơi bàn giao: chọn người nhận thuộc danh sách được phép đón (hoặc có ngoại lệ đón Hiệu lực, BR-M10-03), xác minh danh tính, ghi thời điểm bàn giao. Trạng thái có mặt chuyển Đã về khi ghi bàn giao (3.4). Chưa bàn giao được thì người cao tuổi vẫn Có mặt; quy tắc chặn đón, ngoại lệ đón và quên điểm danh về áp như khi đón tại viện. Dùng xe của viện thì có lịch xe (7.7). Phí (nếu có) theo dịch vụ đăng ký trong hợp đồng (6.4).

### 14.4. Người thân ở lại chăm sóc

Hệ thống hỗ trợ ghi nhận trường hợp người thân được phép ở lại: người ở lại; người cao tuổi; thời gian bắt đầu; thời gian kết thúc; vị trí; lý do; trạng thái; chi phí nếu có.

- **Cho phép (Q-123):** Hành chính đăng ký lượt ở lại; Trưởng tầng được giao của tầng xác nhận thì mới bắt đầu được. Tầng không có Trưởng tầng thì Quản lý viện xác nhận.
- **Tính phí (Q-123):** theo số đêm, mỗi lần lượt ở lại đi qua mốc 00:00 là một đêm. Ở trong ngày, không qua đêm, thì không tính phí ở lại.
- **Giới hạn (Q-128):** với phòng có từ hai giường đang sử dụng, Trưởng tầng khi xác nhận phải ghi đã hỏi ý kiến người cùng phòng (hoặc người đại diện của họ) và kết quả. Mỗi người cao tuổi có tối đa CFG-M10-10 lượt Đã xác nhận hoặc Đang ở lại chồng thời gian. Một người thân không có hai lượt chồng thời gian.
- **Người cao tuổi rời viện khi có người ở lại (Q-344):** người cao tuổi chuyển Tạm vắng, Điều trị tại bệnh viện hoặc trạng thái cuối trong lúc có lượt Đang ở lại thì Hành chính và Trưởng tầng được nhắc kết thúc lượt; lượt không tự kết thúc.

### 14.5. Thông tin cho người thân

Có thể cung cấp: tình trạng chăm sóc; hoạt động; thông báo; thông tin sức khỏe phù hợp; sự cố theo quyền; bảng chi phí.

**Bản tin định kỳ.** *(Bỏ theo Q-396)* Không có bản tin định kỳ. Người thân xem trực tiếp trên cổng; sự cố được báo riêng qua thông báo (17).

**Phần chung và phần sức khỏe (Q-352).** Thông báo sự cố cho người thân chia hai phần theo Q-105. Phần chung: có sự cố, loại sự cố, mức sự cố (Q-358), thời điểm, viện đã xử lý. Mô tả, xử lý ban đầu và diễn biến thuộc phần sức khỏe (Q-358). Phần sức khỏe: tổn thương, khám, chỉ số, điều trị, thuốc và nguyên nhân y tế. Phần sức khỏe chỉ tới người thân có quyền xem sức khỏe theo bản đồng ý (BR-M01-08). Sự cố liên quan bệnh truyền nhiễm áp Q-72.

### 14.6. Cổng thông tin người thân

Người thân có thể: xem thông tin được cấp quyền; xem lịch sinh hoạt và "Lịch chăm sóc hằng ngày" của người cao tuổi có quan hệ Hiệu lực (8.2; bổ sung 2026-11-22, Q-440: mọi người thân thấy tên công việc chăm sóc và trạng thái, kết quả đo chỉ khi có quyền xem sức khỏe có tác dụng); đăng ký thăm; xem chi phí; nhận thông báo; gửi phản hồi. Camera, nếu có, được xem là tích hợp tùy chọn, không phải nghiệp vụ lõi của hệ thống. Cổng người thân có hai kênh cùng chức năng, cùng tài khoản và quyền: web trên trình duyệt và ứng dụng di động khi đăng nhập bằng tài khoản người thân (Q-305, Q-346).

**Người thân thực hiện các việc khác (Q-341).** Người thân đăng ký tiếp nhận, cung cấp hồ sơ, chọn hình thức lưu trú, mức chăm sóc và dịch vụ, ký hợp đồng trực tiếp với viện; Hành chính ghi các nội dung này vào hệ thống (6.1 → 6.3), hợp đồng ký là bản ký scan. Cổng người thân không có chức năng đăng ký tiếp nhận hay ký hợp đồng, vì người thân chỉ có tài khoản sau khi có quan hệ Hiệu lực với một người cao tuổi (14.1). Ở lại qua đêm do Hành chính đăng ký theo yêu cầu của người thân (14.4, Q-123). Người thân xem khoản phải trả, số dư và thông tin nộp tiền trên cổng; việc nộp tiền là tiền mặt hoặc chuyển khoản ngoài hệ thống (Q-285). Người thân gửi yêu cầu qua cổng gồm: yêu cầu thay đổi dịch vụ của người đại diện (6.6), yêu cầu BR-M10-07, phản hồi (14.7); đề nghị mua hộ do Hành chính lập theo yêu cầu của gia đình, người đại diện đồng ý qua cổng (15.2).

Đồ gửi: người đại diện và người có quyền "được phép đón" xem danh sách đồ gửi, lịch sử bàn giao và ảnh (BR-M12-09, Q-151); người đại diện xác nhận người nhận khác và ghi, rút đồng ý cho tự giữ (BR-M12-04, BR-M12-06). Người thân khác không thấy đồ gửi. Đây là quy tắc hiển thị riêng, không phải một loại thông tin mới của thông báo.

### 14.6a. Kênh người cao tuổi

Người cao tuổi đang lưu trú (nội trú, bán trú) có thể tự dùng hệ thống qua ứng dụng di động chung (Q-346) khi đăng nhập bằng tài khoản người cao tuổi; giao diện riêng, chữ lớn, ít bước; không có kênh web (Q-365). Có tài khoản hay không là việc đời sống hằng ngày (tầng (3) của BR-M01-15): chính người cao tuổi quyết định, không cần nhận định năng lực, không cần người thân đồng ý. Người cao tuổi không có tài khoản thì mọi quy trình giữ nguyên. Tài khoản, gắn thiết bị và đăng nhập bằng mã QR ở 19.1 (Q-370).

Người cao tuổi có thể (Q-366):

- **(Sửa 2026-11-22, Q-440)** Xem "Lịch chăm sóc hằng ngày" của mình (8.2): lịch sinh hoạt chung, giờ bữa, hoạt động và công việc chăm sóc riêng kèm trạng thái; không hiện kết quả đo.
- Xem thực đơn hôm nay và thực đơn tuần đã công bố (thực đơn chung, tất cả các món, Q-454); không hiện dị ứng, bệnh lý (12.5).
- Xem hoạt động sắp tới của tầng mình và toàn viện (8.8), kèm việc mình đã có tên tham gia chưa; không hiện kết quả đánh giá khả năng tham gia.
- Xem lượt thăm Đã duyệt của mình (14.2): ngày, khung giờ, người thăm.
- Xem đồ gửi của mình đang ở Đang giữ hoặc Đang được sử dụng: tên đồ, ảnh. Trả đồ và xác nhận người nhận giữ nguyên (BR-M12-04, BR-M12-06).
- Gửi phản hồi (14.7) loại Góp ý, Hỏi đáp, Khiếu nại hoặc Mong muốn.
- Nhận thông báo mức Nhẹ (17): nhắc lượt thăm và hoạt động của mình trong ngày, phản hồi của mình đã được trả lời.
- Bấm nút SOS khi cần giúp (9.4, BR-M05-27). Nút dùng được cả khi chưa đăng nhập, trên thiết bị đã gắn (BR-M15-24).

Không có trên kênh này: thông tin sức khỏe (chỉ số, chẩn đoán, đơn thuốc, thuốc, phần sức khỏe của sự cố theo Q-352), chi phí và số dư (Q-367); đăng ký thăm; đăng ký tham gia hoạt động (Trưởng tầng đánh giá, 8.8); xác nhận người nhận đồ gửi. Nút SOS bổ sung, không thay chuông gọi đầu giường hay lịch kiểm tra phòng của viện (Q-369).

Người thân không thấy việc người cao tuổi dùng kênh này, kể cả phản hồi người cao tuổi gửi (BR-M10-11). Nhân viên được giúp người cao tuổi thao tác trên thiết bị của người cao tuổi khi được nhờ, không đăng nhập hộ. Người cao tuổi dùng điện thoại riêng (Q-155); viện không cấp thiết bị.

### 14.7. Phản hồi và khiếu nại

Ghi nhận: người gửi (người thân hoặc chính người cao tuổi, 14.6a); người cao tuổi; nội dung; loại; mức ưu tiên; người phụ trách; hướng xử lý; kết quả; thời gian đóng.

Trạng thái: Mới → Đang xử lý → Đã phản hồi → Đóng (người gửi xác nhận hoặc tự đóng sau \[7 ngày\]) / Mở lại.

- **Giao tự động theo nhóm nội dung:** chăm sóc, sinh hoạt, ăn uống, sức khỏe, thuốc giao cho Trưởng tầng được giao của tầng (không có thì Quản lý viện); chi phí, hợp đồng, khác giao cho Hành chính.
- **Mức ưu tiên:** Khiếu nại mặc định Cao; Góp ý, Hỏi đáp và Mong muốn mặc định Thường. Người phụ trách đổi được mức, kèm lý do; hạn xử lý tính lại từ thời điểm gửi.
- **Mong muốn (Q-366):** loại chỉ người cao tuổi gửi, về sở thích, thói quen, khách thăm, người đón. Mong muốn về khách thăm, người đón giao Hành chính; mong muốn khác theo nhóm sinh hoạt ở trên. Người phụ trách ghi mục vào hồ sơ theo BR-M01-14 với nguồn "người cao tuổi" (khách thăm, người đón theo 14.1, Q-364) rồi trả lời (BR-M10-12).
- **Ghi thay người cao tuổi (Q-371):** Hành chính và Điều dưỡng có phạm vi ghi được phản hồi, kể cả loại Mong muốn, thay người cao tuổi khi người cao tuổi nói trực tiếp, dù có tài khoản hay không: người gửi là người cao tuổi, nguồn "ghi trực tiếp", kèm người ghi và thời điểm. Người cao tuổi có tài khoản thấy phản hồi này trên kênh của mình. Với người không có tài khoản, người phụ trách báo kết quả trực tiếp; Hành chính hoặc Điều dưỡng có phạm vi ghi thay ý kiến đóng hoặc mở lại của người cao tuổi; không ghi thì tự đóng theo CFG-M10-02.

### 14.8. Quy tắc nghiệp vụ Module 10

- **BR-M10-01:** Cổng người thân chỉ hiển thị dữ liệu theo quyền của từng người thân (14.1). Chỉ người đại diện mới được gửi yêu cầu thay đổi dịch vụ.
- **BR-M10-02:** Khi đăng ký thăm, hệ thống kiểm tra khung giờ thăm, sức chứa theo khung giờ, khu có đang khoanh vùng không (BR-M05-11) và trạng thái người cao tuổi (Điều trị tại bệnh viện hoặc Tạm vắng thì không nhận đăng ký).
- **BR-M10-03:** Người đón không có trong danh sách được phép đón thì bị chặn. Ngoại lệ phải có người đại diện xác nhận qua cổng hoặc quản lý duyệt, và được ghi lịch sử.
- **BR-M10-04:** Người thân ở lại là sự kiện tính phí theo đơn giá mỗi **đêm** (mỗi lần lượt ở lại đi qua mốc 00:00), sau khi lượt được Trưởng tầng xác nhận, và được tính vào số suất ăn nếu có đăng ký ăn (BR-M08-01).
- **BR-M10-05:** Phản hồi có hạn xử lý theo mức ưu tiên (cao \[24 giờ\], thường \[72 giờ\]). Quá hạn thì leo thang lên quản lý.
- **BR-M10-06:** Mỗi thông tin gửi người thân (thông báo sự cố và các thông báo khác; bản tin bỏ theo Q-396) được ghi nhận thời điểm gửi và thời điểm người thân đã xem.

- **BR-M10-07:**
  - **Vòng đời:** yêu cầu thêm/bỏ người được phép đón, thay đổi quyền của người thân, bật/tắt dấu "được tự về", hoặc thêm/thôi người đại diện (khi đã có người đại diện) có trạng thái Chờ xác nhận → Hiệu lực / Từ chối / **Hủy**. Đây là vòng đời riêng, không đi qua vòng đời phê duyệt chung ở 6.6.
  - **Hiệu lực:** xác nhận của người đại diện (qua cổng hoặc bản ký) hoặc duyệt của Quản lý viện đưa yêu cầu sang Hiệu lực ngay. Với yêu cầu thêm/thôi người đại diện, người xác nhận phải là người đại diện khác người bị tác động.
  - **Nhắc:** yêu cầu chờ lâu được nhắc theo CFG-M10-11.
  - **Trong lúc chờ:** quyền cũ vẫn áp dụng; riêng yêu cầu **bỏ** người được phép đón có hiệu lực ngay để bảo đảm an toàn.
  - **Báo người đại diện khác:** xác nhận của một người đại diện vẫn là đủ. Khi yêu cầu chuyển Hiệu lực (hoặc yêu cầu bỏ người được phép đón có hiệu lực ngay), mọi người đại diện Hiệu lực khác của người cao tuổi, trừ người đã lập hoặc xác nhận yêu cầu, nhận thông báo mức Nhẹ nêu nội dung thay đổi và người xác nhận, để phát hiện sớm bất đồng trong gia đình. Tập người đại diện được báo xét sau khi yêu cầu có hiệu lực. Với yêu cầu thôi người đại diện, người bị thôi không còn trong tập này; họ vẫn nhận thông báo kết quả với tư cách người bị tác động. Người đại diện vừa được thêm nhận thông báo kết quả, không nhận thêm thông báo này.

- **BR-M10-08:** *(Bỏ theo Q-396; không còn bản tin định kỳ)*
- **BR-M10-09:** *(Bỏ theo Q-396)*
- **BR-M10-10:** Người đại diện đồng ý hoặc từ chối đề nghị mua hộ vượt hạn mức qua cổng (BR-M11-07, UC-79), kể cả yêu cầu đồng ý bổ sung khi số tiền thực tế vượt số đã đồng ý quá CFG-M11-06; cổng hiện cả số đã đồng ý trước và số mới. Người thân có quyền xem chi phí xem bảng chi phí đã chốt và chi phí tạm tính trên cổng. Tên thuốc trên khoản chi phí chỉ hiện với người thân có quyền xem sức khỏe có tác dụng (Q-133).
- **BR-M10-11:** Kênh người cao tuổi chỉ hiển thị dữ liệu của chính người cao tuổi đăng nhập, trong phạm vi 14.6a; không hiển thị thông tin sức khỏe, chi phí, số dư (Q-367). Phản hồi do người cao tuổi gửi chỉ người gửi và nhân viên có quyền xử lý phản hồi xem được; người thân không thấy.
- **BR-M10-12:** Phản hồi loại Mong muốn chỉ chuyển Đã phản hồi khi đã gắn ít nhất một mục ghi theo BR-M01-14 có nguồn "người cao tuổi"; nếu nội dung không phải mong muốn, người phụ trách đổi loại sang Góp ý hoặc Hỏi đáp, kèm lý do.

## 15. Module 11 – Chi phí phát sinh

### 15.1. Nguyên tắc

Hệ thống: Ghi nhận → Kiểm tra → Duyệt → Chốt → Cung cấp dữ liệu cho kế toán.

Hệ thống kế toán: Thu tiền → Hạch toán → Đối soát → Quyết toán.

Trong hệ thống, Kế toán ghi nhận tiền gia đình nộp và theo dõi số dư của từng người cao tuổi (15.9): Nộp tiền → Chốt bảng chi phí trừ vào số dư → Cảnh báo số dư thấp → Quyết toán khi kết thúc lưu trú. Quỹ tiền mặt, đối soát ngân hàng, phiếu thu chi, hóa đơn, hạch toán và báo cáo tài chính của viện làm ở phần mềm kế toán bên ngoài, nhận file ở mục 23 (Q-385).

Chi phí do Hành chính lập theo kỳ (Q-306): mỗi khoản tham chiếu một **sự kiện tính phí** ở các module khác (bảng 15.2); đơn giá lấy theo hợp đồng hoặc phiên bản đơn giá (BR-M11-02). Hệ thống không gợi ý khoản (Q-307).

### 15.2. Nguồn chi phí

- Dịch vụ: chăm sóc theo mức; phụ phí chăm sóc; phục hồi; đưa đi khám; hoạt động.
- Thuốc: thuốc sử dụng; thuốc mua hộ.
- Vật phẩm tiêu hao: bỉm; tã; sữa; vật phẩm cá nhân khác.
- Khoản phát sinh khác: khoản ngoài danh mục được cơ sở cho phép.
- Phí lưu trú định kỳ theo hợp đồng; phí buổi bán trú; phí người thân ở lại.

**Bảng sự kiện tính phí** (các loại bản ghi nguồn được tính phí):

| Sự kiện nguồn                                                                                                                  | Module   | Khoản tính                                |
| ------------------------------------------------------------------------------------------------------------------------------ | -------- | ---------------------------------------------------- |
| Mỗi ngày lưu trú (nội trú), có mặt hoặc vắng; nguồn là **ngày lưu trú** tính từ dữ liệu M02 | M02, M11 | Phí lưu trú: dài hạn giá tháng thì một khoản trọn tháng (Q-459); còn lại phí ngày, ngày vắng tính như ngày lưu trú, trừ sau khi giải phóng giường (BR-M02-06, Q-395) |
| Mỗi ngày lưu trú nội trú hoặc buổi bán trú có lịch có dòng phí chăm sóc theo mức, phụ phí chăm sóc trong hợp đồng (Q-464) | M02, M11 | Phí dịch vụ tháng theo hợp đồng: tính như phí lưu trú (dài hạn trọn tháng khi dòng có hiệu lực cả tháng; còn lại chia theo ngày; bán trú chia theo buổi có lịch) |
| Điểm danh đến của bán trú / vắng không báo                                                                                     | M02, M04 | Phí buổi theo hợp đồng / theo chính sách vắng        |
| Công việc dịch vụ có tính phí hoàn thành (đưa đi khám, phục hồi ngoài gói)                                               | M04      | Phí dịch vụ theo đơn giá                             |
| Ghi nhận dùng vật phẩm tiêu hao (thay tã/bỉm, sữa)                                                                             | M04      | Số lượng × đơn giá vật phẩm                          |
| Điểm danh hoạt động có thu phí                                                                                                 | M04      | Phí hoạt động                                        |
| Liều thuốc nguồn viện xác nhận Đã dùng                                                                                         | M07      | Số lượng × đơn giá thuốc                             |
| Người thân ở lại (mỗi đêm qua mốc 00:00, BR-M10-04)                                                                            | M10      | Phí ở lại theo đơn giá                               |
| Người bán trú đến vào ngày không có lịch (buổi phát sinh, 3.4)                                         | M04      | Phí buổi 100%, ngoài giá tháng                       |
| Lần giao thuốc mang theo nguồn viện; suất ăn của người thân ở lại có đăng ký ăn                        | M07, M08 | Số lượng × đơn giá                                   |
| Ghi đã mua cho đề nghị mua hộ                                                                          | M11      | Số tiền thực tế trên chứng từ                        |

Không là sự kiện tính phí: liều thuộc một lần giao mang theo đã tính phí; liều thuốc gia đình gửi, kể cả thuốc mua hộ (Q-139); buổi trùng ngày khu bán trú nghỉ (Q-140). Sự kiện xảy ra ngoài thời gian tính phí (trước ngày bắt đầu hợp đồng, sau ngày kết thúc dự kiến, sau thời điểm qua đời) không lập được khoản; thời gian tính phí thay đổi sau đó thì lập được.

### 15.3. Ghi nhận chi phí

Mỗi khoản có: người cao tuổi; hoạt động/dịch vụ/vật phẩm; ngày; số lượng; đơn vị; đơn giá; số tiền; người tạo; ghi chú; trạng thái. Thêm: nguồn (theo sự kiện / nhập tay / điều chỉnh / mua hộ); tham chiếu đến bản ghi nguồn (công việc, liều thuốc, lượt điểm danh…); kỳ chi phí.

Ví dụ: Đưa cụ A đi khám → 1 lần → 300.000 đồng. Hoặc: Bỉm → 2 gói → 200.000 đồng.

Loại chi phí chuẩn: Phí lưu trú; Phí buổi bán trú; Dịch vụ; Vật phẩm tiêu hao; Hoạt động; Thuốc; Người thân ở lại; Suất ăn người thân; Mua hộ; Khoản khác (nhập tay). "Điều chỉnh" là nguồn, không phải loại. Khoản chưa xác định được đơn giá vẫn được lập ở Nháp, mang dấu "thiếu đơn giá", và được tính lại khi có phiên bản đơn giá (6.4, Q-135). Số tiền tính bằng đồng, làm tròn nửa lên.

Với khoản thuốc, tên thuốc và hàm lượng chỉ hiện với người có quyền xem thuốc của người cao tuổi đó (Quản lý viện; người thân có quyền xem sức khỏe có tác dụng). Hành chính, người thân chỉ có quyền xem chi phí, và file kế toán chỉ thấy loại "Thuốc", mã vật phẩm, số lượng, đơn giá, thành tiền.

### 15.4. Truy xuất nguồn gốc

Không chỉ lưu "Cụ A phát sinh 500.000 đồng", mà phải truy xuất được 500.000 đồng phát sinh từ những hoạt động, dịch vụ, thuốc hoặc vật phẩm nào. Quy tắc BR-M11-01 bảo đảm mỗi khoản lập theo sự kiện đều trỏ về bản ghi nguồn.

### 15.5. Chính sách tính phí khi vắng

Chi phí căn cứ: loại lưu trú + trạng thái/vắng mặt + hợp đồng. *(Sửa theo Q-395)* Không có bảng hệ số khi vắng; quy tắc tại mục 6.7.

### 15.6. Chốt kỳ

Quy trình: Chi phí phát sinh → Hành chính kiểm tra → Quản lý duyệt → Chốt → Tổng hợp → Gửi người thân/Kế toán.

Sau khi chốt: không sửa/xóa trực tiếp; sai sót tạo khoản điều chỉnh; khoản điều chỉnh phải có lý do; phải có người duyệt.

```mermaid
stateDiagram-v2
    [*] --> Nhap
    Nhap --> DaKiemTra
    Nhap --> Huy
    DaKiemTra --> DaDuyet
    DaKiemTra --> Nhap: trả lại / bỏ kiểm tra / nguồn đổi
    DaDuyet --> Nhap: trả lại / nguồn đổi (chưa chốt)
    DaDuyet --> DaChot
    DaChot --> [*]
    Huy --> [*]
```

Sơ đồ trên là vòng đời của một khoản chi phí; sai sót sau khi Đã chốt được xử lý bằng một khoản Điều chỉnh mới đi lại vòng đời này.

**Bảng chi phí và người chốt.**

- **Chốt theo từng bảng (Q-131):** việc chốt thực hiện trên **bảng chi phí** của từng người cao tuổi trong một kỳ, không chốt một lần cho cả viện.
- **Bảng thường và bảng bổ sung:** mỗi người, mỗi kỳ có một bảng thường. Khi bảng thường của kỳ hiện tại đã chốt, hoặc người đó không còn lưu trú, khoản điều chỉnh vào một **bảng bổ sung** của kỳ hiện tại.
- **Vòng đời bảng:** Đang mở → Chờ chốt → Đã chốt. Hành chính gửi chốt; Quản lý viện trả lại hoặc chốt.
- **Vòng đời kỳ của viện:** Đang mở → Chờ chốt (sau ngày cuối tháng) → Đã chốt (khi mọi bảng của kỳ đã chốt).
- **Hai cấp duyệt:** hành chính kiểm tra, được Bỏ kiểm tra khi bảng còn Đang mở. Quản lý viện duyệt từng khoản hoặc hàng loạt. Khoản nhập tay, mua hộ và điều chỉnh do hành chính lập phải được duyệt từng khoản.
- **Không đính chính khoản đã chốt:** khoản chi phí đã chốt không có bản đính chính theo 1.5; mọi sai sót đi qua khoản điều chỉnh (UC-63).
- Việc tải file kế toán (UC-64, 23) do **Kế toán** thực hiện (Q-212). Hành chính kiểm tra và gửi chốt bảng.
- **Chi phí tạm tính cho người thân (Q-136):** tổng theo loại của các khoản chưa hủy, chưa chốt, trừ khoản nhập tay và mua hộ chưa được duyệt. Không có chi tiết từng khoản; có nhãn "tạm tính, chưa chốt".

### 15.7. Kết thúc giữa kỳ

Khi người cao tuổi kết thúc lưu trú giữa kỳ: chốt chi phí đến ngày kết thúc; áp dụng chính sách theo hợp đồng; tạo bảng kỳ cuối. Việc chốt kỳ cuối diễn ra **trước** lệnh Kết thúc lưu trú, theo trình tự ở 6.8.

**Kỳ chi phí và cách chia phí tháng.** Kỳ chi phí là tháng dương lịch. Tham số CFG-M11-01 không đổi ranh giới kỳ; nó là **hạn chốt**, tức ngày mọi bảng của kỳ vừa kết thúc phải chốt xong. Mặc định là ngày cuối của tháng liền sau kỳ. Ngày qua đời được tính phí lưu trú trọn ngày theo hệ số của ngày đó; "dừng tính phí từ thời điểm qua đời" áp cho sự kiện có thời điểm sau đó và cho các ngày sau ngày qua đời. *(Sửa 2026-11-27, Q-459)* Với hợp đồng nội trú **dài hạn** tính giá theo tháng, phí lưu trú tính **trọn tháng**: mỗi tháng dương lịch có ít nhất một ngày trong thời gian tính phí thu đủ giá tháng bằng **một khoản**, kể cả tháng đầu và tháng cuối; ngày vắng không trừ; tháng có Giải phóng giường vẫn thu đủ, các tháng sau không thu. Giá là đơn giá của hợp đồng tại ngày tính phí đầu tiên của tháng; phụ lục đổi giá giữa tháng áp từ tháng sau; dài hạn quá hạn hợp đồng vẫn thu trọn tháng theo điều khoản cũ. Nội trú **ngắn ngày** tính giá theo tháng thu theo ngày: mỗi ngày bằng giá tháng chia số ngày của tháng, kể cả ngày quá hạn hợp đồng. Tháng có ít nhất một ngày nội trú ngắn ngày (đổi loại giữa tháng) thì cả tháng thu theo ngày.

### 15.8. Quy tắc nghiệp vụ Module 11

- **BR-M11-01:** Hành chính lập chi phí cho bảng chi phí của từng người cao tuổi, mỗi khoản tham chiếu một sự kiện tính phí (bảng 15.2) làm bản ghi nguồn; khoản được lập ở trạng thái Nháp. Mỗi sự kiện chỉ lập được một khoản; sự kiện ngoài thời gian tính phí không lập được khoản (Q-306, Q-307).
- **BR-M11-02:** Đơn giá lấy theo phiên bản có hiệu lực tại ngày phát sinh (6.4), không phải ngày chốt. Với khoản thuộc hợp đồng (phí lưu trú, dịch vụ đăng ký), đơn giá là đơn giá đã ghi trong nội dung hợp đồng hiệu lực tại ngày phát sinh (hợp đồng gốc hoặc phụ lục, BR-M02-09); quy tắc phiên bản đơn giá chỉ áp cho khoản phát sinh ngoài hợp đồng.
- **BR-M11-03:** Nếu dịch vụ hoặc vật phẩm đã nằm trong gói của hợp đồng, chi phí được ghi với số tiền 0 và vẫn giữ để truy xuất.
- **BR-M11-04:** Chi phí nhập tay chỉ dành cho khoản ngoài danh mục, bắt buộc có lý do và phải được quản lý duyệt.
- **BR-M11-05:** Nếu bản ghi nguồn bị hủy hoặc đính chính trước khi chốt, chi phí tương ứng (kể cả khoản ở trạng thái Đã kiểm tra hoặc Đã duyệt) về Nháp rồi bị hủy hoặc tính lại theo. Nếu sau khi chốt, hệ thống báo Hành chính; Hành chính lập khoản Điều chỉnh ở trạng thái Nháp. Khoản này trỏ về khoản gốc, nằm ở bảng chưa chốt của kỳ hiện tại hoặc bảng bổ sung, và đi lại vòng đời 15.6 (kiểm tra, duyệt, chốt).
- **BR-M11-06:** Không thể chốt một bảng chi phí khi bảng đó còn chi phí ở trạng thái Nháp hoặc Đã kiểm tra chưa duyệt. Khoản chưa duyệt của người này không chặn bảng của người khác.
- **BR-M11-07:** Khoản mua hộ vượt \[500.000 đồng\] phải có người đại diện đồng ý qua cổng hoặc quản lý duyệt trước khi mua. Tổng chi phí phát sinh trong kỳ vượt \[30%\] so với kỳ trước thì hệ thống cảnh báo hành chính. Hạn mức xét theo giá trị tham số lúc gửi đề nghị. Số tiền thực tế vượt số đã đồng ý (Q-137, Q-251):
  - không quá \[10%\] (CFG-M11-06), hoặc số thực tế vẫn không quá CFG-M11-02: vẫn ghi được đã mua; khoản mang dấu "vượt số tiền đã đồng ý", quản lý phải nhập lý do khi duyệt, và người đại diện được báo phần vượt;
  - quá CFG-M11-06 và số thực tế quá CFG-M11-02: Hành chính phải **xin đồng ý bổ sung** cho số tiền mới; người đại diện đồng ý (qua cổng, BR-M10-10) hoặc Quản lý viện duyệt trước khi mua; bị từ chối thì giữ số được phép cũ. "Số đã đồng ý" là số của lần đồng ý hoặc duyệt có hiệu lực gần nhất; CFG-M11-06 tính trên số đó; không giới hạn số lần xin đồng ý bổ sung, mỗi lần đều được lưu; chưa có thì không ghi được đã mua. Ngoại lệ: đồ mua gấp thuộc loại thuốc hoặc vật tư y tế được ghi đã mua trước, khoản mang dấu "mua gấp vượt số tiền đã đồng ý", Quản lý viện duyệt kèm lý do và người đại diện được báo. Ngoại lệ mua gấp chỉ dùng được khi mục mua thuộc loại "thuốc" hoặc "vật tư y tế" của danh mục vật phẩm (mục ngoài danh mục không dùng được) và Hành chính ghi tên Bác sĩ hoặc Điều dưỡng đã yêu cầu mua gấp. Lần xin đồng ý bổ sung theo cùng quy tắc như lần đồng ý đầu (người quyết định, nhắc chờ lâu); Hành chính được rút yêu cầu bổ sung khi chưa có quyết định, đề nghị về lại số được phép cũ.

  Cảnh báo biến động tính theo từng người cao tuổi, so bảng thường với bảng thường của kỳ liền trước, bỏ qua khi một trong hai bảng không đủ tháng.
- **BR-M11-08:** Khi hồ sơ kết thúc lưu trú được lập với ngày kết thúc dự kiến, sự kiện sau ngày đó không còn là sự kiện tính phí và lệnh lập hồ sơ tạo bảng kỳ cuối nháp; hành chính kiểm tra, quản lý duyệt và chốt kỳ cuối trước khi thực hiện lệnh Kết thúc lưu trú. Đổi ngày kết thúc dự kiến thì kỳ cuối được tính lại; quá ngày kết thúc dự kiến mà người cao tuổi vẫn ở viện thì Hành chính lập được chi phí cho các sự kiện sau ngày đó cho tới khi có ngày mới. Khi qua đời, sự kiện sau thời điểm qua đời không là sự kiện tính phí.
  - **Q-134:** sự kiện phát sinh sau khi kỳ cuối đã chốt, trước lệnh Kết thúc lưu trú, thành khoản điều chỉnh ở bảng bổ sung và không làm điều kiện "chi phí đã chốt" về Chưa đạt. Chỉ khoản điều chỉnh do đổi ngày kết thúc dự kiến hoặc do quá ngày dự kiến mới làm điều kiện về Chưa đạt, cho tới khi được chốt.
  - **Q-141:** ngày qua đời vẫn tính phí lưu trú trọn ngày.

- **BR-M11-09:** *(Sửa 2026-11-27, Q-459)* Phí lưu trú của hợp đồng nội trú dài hạn tính theo tháng thu trọn tháng, một khoản mỗi tháng; nội trú ngắn ngày tính theo tháng được chia theo số ngày của tháng, chênh lệch làm tròn dồn vào ngày cuối tháng (15.7); hợp đồng tính theo ngày hoặc buổi dùng đơn giá trực tiếp. Hợp đồng bán trú tính giá tháng được chia theo số buổi có lịch trong tháng (không đếm buổi trùng ngày khu nghỉ, không đếm buổi phát sinh), nhân hệ số trạng thái có mặt; chênh lệch làm tròn dồn vào buổi có lịch cuối cùng của tháng.

**Số dư và thu chi**

- **BR-M11-10:** Số dư của một người cao tuổi luôn bằng tổng các giao dịch số dư đã xác nhận (DBR-28). Giao dịch đã xác nhận không sửa, không xóa. Sai sót xử lý bằng giao dịch điều chỉnh có lý do, ghi tham chiếu giao dịch sai nếu có; điều chỉnh chỉ có hiệu lực khi Quản lý viện duyệt (Q-385).
- **BR-M11-11:** Khi một bảng chi phí (thường hoặc bổ sung) chuyển Đã chốt, hệ thống tạo ngay đúng một giao dịch "thanh toán bảng chi phí" bằng tổng của bảng (DBR-30). Tổng âm, ví dụ bảng bổ sung chỉ có khoản điều chỉnh giảm, thì làm tăng số dư. Số dư được phép âm; khi âm thì hiển thị "còn nợ".
- **BR-M11-12 (sửa theo Q-385):** Kế toán ghi nhận khoản nộp chuyển khoản khi thấy tiền về tài khoản của viện: người cao tuổi (nhận ra theo mã nộp tiền trong nội dung chuyển khoản), sổ (số dư hoặc cọc), số tiền, ngày nhận, mã giao dịch ngân hàng, người nộp, ghi chú. Một lần chuyển khoản gộp nhiều khoản (tiền cọc và tiền nộp, hoặc của hai người cao tuổi) được ghi thành nhiều giao dịch cùng mã giao dịch ngân hàng. Mã giao dịch ngân hàng đã dùng thì hệ thống cảnh báo trùng, không chặn. Hệ thống không nhập file sao kê, không tự khớp; đối soát với ngân hàng làm ở phần mềm kế toán.
- **BR-M11-13:** Hằng ngày, Bộ lập lịch tính **số ngày còn đủ tiền** của mỗi người cao tuổi đang lưu trú: (số dư − chi phí tạm tính chưa chốt theo Q-136) ÷ phí lưu trú một ngày theo hợp đồng hiệu lực, cộng phí chăm sóc theo mức và phụ phí chăm sóc của hợp đồng (giá tháng ÷ số ngày của tháng; sửa 2026-11-29 theo Q-464). "Chi phí tạm tính chưa chốt" là tổng các khoản của **mọi** bảng chi phí chưa chốt của người đó (bảng thường kỳ hiện tại và kỳ trước, bảng bổ sung), theo thành phần của Q-136. Phí một ngày của bán trú theo Q-223. Nếu kết quả dưới \[15 ngày\] (CFG-M11-04), hoặc số dư đã âm, thì hệ thống:
  - gửi thông báo "sắp hết tiền" hoặc "còn nợ" cho người đại diện, mức Trung bình, loại thông tin "chi phí";
  - báo Kế toán ở mức Nhẹ, kèm danh sách;
  - nhắc lại mỗi \[7 ngày\] (CFG-M11-05) tới khi số ngày còn đủ tiền vượt ngưỡng.

  Khi người cao tuổi đang ở tình trạng "sắp hết tiền" hoặc "còn nợ" mà một **giao dịch nộp tiền** (tiền mặt hoặc chuyển khoản do Kế toán ghi nhận) làm số ngày còn đủ tiền vượt ngưỡng, hệ thống tính lại ngay lúc ghi giao dịch, dừng nhắc và gửi người đại diện thông báo mức Nhẹ "đã ghi nhận khoản nộp, số dư đã đủ", loại thông tin "chi phí" (người không có quyền xem chi phí chỉ nhận phần "chung", không có số tiền). Các biến động làm số dư tốt lên khác (hủy khoản, điều chỉnh) vẫn không báo ngay. Giao dịch nộp tiền của người đang ở "sắp hết tiền" hoặc "còn nợ" mà sau khi tính lại vẫn chưa vượt ngưỡng thì người đại diện cũng nhận thông báo mức Nhẹ "đã ghi nhận khoản nộp", kèm tình trạng sau khi nộp (vẫn sắp hết tiền / vẫn còn nợ); chu kỳ nhắc CFG-M11-05 giữ nguyên. Người đang ở tình trạng bình thường nộp tiền thì không gửi thông báo này. Với chuyển khoản, thời điểm ghi giao dịch nộp tiền là lúc Kế toán ghi nhận. Thông báo "đã ghi nhận khoản nộp" vẫn gửi khi người đó đang ở chế độ "dừng nhắc", vì đây là xác nhận, không phải lần nhắc. Điều chỉnh giảm một khoản nộp (BR-M11-10) được duyệt thì hệ thống tính lại ngay; tình trạng xấu đi được báo như một lần chuyển tình trạng mới, không gửi thông báo thu hồi riêng.

  Số dư âm quá CFG-M11-05 thì Quản lý viện được báo thêm. Số dư thấp hoặc âm **không chặn** việc chăm sóc, cấp thuốc hay suất ăn (Q-219).

  Tình trạng số dư là Bình thường / Sắp hết tiền / Còn nợ. Chuyển theo chiều xấu đi (sang Sắp hết tiền, hoặc Sắp hết tiền → Còn nợ) được báo ngay và đặt lại chu kỳ nhắc; chuyển theo chiều tốt lên (Còn nợ → Sắp hết tiền) không báo ngay, giữ chu kỳ cũ. Thông báo tới người đại diện chia phần theo loại thông tin (Q-105): người đại diện không có quyền xem chi phí chỉ nhận phần "chung" đề nghị liên hệ Kế toán, không có số tiền. Hồ sơ đã ở trạng thái cuối mà còn nợ (ngoại lệ quyết toán) vẫn được nhắc cho tới khi số dư về 0 hoặc Quản lý viện ghi "dừng nhắc" có lý do.
- **BR-M11-14:** Hoàn tiền (trả số dư dương, trả tiền cọc) do Kế toán lập, có người nhận (người đại diện), phương thức, chứng từ. Hoàn tiền chỉ có hiệu lực khi Quản lý viện duyệt. Số tiền hoàn không vượt số dư hoặc tiền cọc hiện có. Khi người cao tuổi chưa ở trạng thái cuối, hoàn tiền (gia đình rút bớt) không vượt số dư − chi phí tạm tính chưa chốt (BR-M11-13), để không tạo nợ. Tại lúc duyệt, số tiền và người nhận được kiểm tra lại; người nhận không còn là người đại diện Hiệu lực thì lệnh duyệt bị chặn. Giao dịch cần duyệt có trạng thái Chờ duyệt → Đã xác nhận / Từ chối / Đã hủy (Kế toán hủy khi còn Chờ duyệt, có lý do), theo vòng đời yêu cầu phê duyệt chung (6.6).
- **BR-M11-15:** Chi phí mua hộ (BR-M11-07) đi qua bảng chi phí. Nếu khi gửi đề nghị mua hộ mà số dư không đủ trả số tiền dự kiến, thì đề nghị mang dấu "số dư không đủ" để người đại diện hoặc Quản lý viện thấy khi đồng ý (Q-219). Dấu được tính lại mỗi khi số dư hoặc chi phí chưa chốt đổi, tới khi đề nghị được quyết định.
- **BR-M11-16 (sửa theo Q-385):** Giao dịch nộp tiền mặt có hiệu lực ngay khi Kế toán ghi; số chứng từ của phần mềm kế toán (nếu có) ghi được ở ghi chú. Hệ thống không cấp số phiếu thu, phiếu chi và không quản lý quỹ tiền mặt (không chốt quỹ ngày); các việc này thuộc phần mềm kế toán. *(Sửa 2026-11-27, Q-460)* Khoản nộp đã xác nhận (tiền mặt, chuyển khoản, tiền cọc) tải được **biên nhận nộp tiền** PDF: thông tin viện, số theo mã giao dịch, người cao tuổi, người nộp, hình thức, nội dung, số tiền bằng số và bằng chữ, người thu; ghi "Chứng từ này không thay thế hóa đơn". Kế toán, Quản lý viện và người thân có quyền xem chi phí tải được. Khoản hoàn tiền, hoàn cọc đã xác nhận có **biên nhận hoàn tiền** (người nhận, người chi, người duyệt). Kế toán, Quản lý viện in được **bảng kê giao dịch** đã chọn, chia nhóm gia đình nộp, hoàn lại, trừ chi phí. Trừ chi phí theo bảng không có biên nhận vì không thu thêm tiền (chứng từ là phiếu báo phí).

### 15.9. Số dư và thu chi của người cao tuổi

Mỗi người cao tuổi có một **sổ số dư**, mở khi hợp đồng đầu tiên chuyển **Chờ ký**, và một **sổ tiền cọc** riêng (6.5). Số dư hiển thị trên hồ sơ người cao tuổi cho người có quyền xem chi phí (Phụ lục 27). Nhân viên chăm sóc, điều dưỡng, bác sĩ không xem số dư.

**Loại giao dịch số dư:**

| Loại | Tăng / giảm | Nguồn | Người thực hiện |
| ---- | ----------- | ----- | --------------- |
| Nộp tiền mặt | Tăng | Kế toán ghi nhận (BR-M11-16) | Kế toán |
| Nộp chuyển khoản | Tăng | Kế toán ghi nhận khi tiền về (BR-M11-12) | Kế toán |
| Thanh toán bảng chi phí | Giảm (hoặc tăng nếu tổng âm) | Bảng chi phí Đã chốt (BR-M11-11) | Hệ thống |
| Hoàn tiền | Giảm | Đề nghị hoàn (BR-M11-14) | Kế toán lập, Quản lý viện duyệt |
| Cấn trừ tiền cọc | Tăng | Quyết toán khi kết thúc lưu trú (6.8); là cặp với giao dịch giảm cùng tên ở sổ tiền cọc | Kế toán |
| Điều chỉnh | Tăng hoặc giảm | Lý do bắt buộc; sửa sai một giao dịch thì trỏ giao dịch đó (BR-M11-10) | Kế toán lập, Quản lý viện duyệt |

Sổ tiền cọc có các loại: Thu cọc (tiền mặt, chuyển khoản), Hoàn cọc, Cấn trừ tiền cọc (giảm), Điều chỉnh.

Mỗi giao dịch ghi: người cao tuổi; loại; số tiền (đồng); thời điểm; phương thức; tham chiếu (mã giao dịch ngân hàng, bảng chi phí, giao dịch được điều chỉnh, giao dịch liên kết của cặp cấn trừ); người lập; người duyệt nếu có; trạng thái Chờ duyệt / Đã xác nhận / Từ chối / Đã hủy. Chỉ giao dịch Đã xác nhận được tính vào số dư.

**Chuyển khoản.** Mỗi người cao tuổi có một **mã nộp tiền** không đổi. Cổng người thân hiển thị số tài khoản của viện, mã nộp tiền và mã QR theo chuẩn VietQR có sẵn nội dung chuyển khoản. Kế toán ghi nhận từng khoản khi tiền về tài khoản của viện (BR-M11-12). Hệ thống không nhập sao kê và không kết nối với ngân hàng (23, Q-385).

**Thông báo sắp hết tiền.** Hệ thống tự phát hiện và gửi thông báo theo BR-M11-13. Kế toán là người theo dõi danh sách số dư thấp và liên hệ gia đình.

**Sao kê và báo cáo thu chi.** Kế toán xuất ra Excel hoặc PDF, hai bản cùng số liệu (Q-381):

- sao kê số dư của một người hoặc nhiều người, trong một khoảng thời gian: số dư đầu kỳ, từng giao dịch (gồm giao dịch tiền cọc), số dư cuối kỳ;
- báo cáo thu chi theo khoảng (thu gọn, Q-386): tổng tiền gia đình nộp, tổng tiền đã trừ theo bảng chi phí, tổng tiền hoàn, danh sách người còn nợ kèm số còn nợ tại cuối khoảng.

Người thân có quyền xem chi phí xem được số dư, lịch sử giao dịch và tải sao kê (Excel hoặc PDF), phiếu báo phí, bảng quyết toán của người cao tuổi trên cổng (15.9a).

### 15.9a. Chứng từ thanh toán

Hệ thống phát hành cho gia đình hai loại chứng từ (Q-377, Q-385). Các chứng từ này **không thay hóa đơn**: mỗi chứng từ ghi dòng "Chứng từ này không thay thế hóa đơn"; hóa đơn, phiếu thu, phiếu chi lập ở phần mềm kế toán bên ngoài (1.2, 23).

| Chứng từ | Phát hành khi | Định dạng | Người phát hành |
| --- | --- | --- | --- |
| Phiếu báo phí | Bảng chi phí Đã chốt (bảng thường, bảng bổ sung, bảng kỳ cuối), tức hằng tháng và khi ra viện | PDF, Excel | Kế toán (BR-M11-21) |
| Bảng quyết toán | Lệnh Xác nhận quyết toán khi kết thúc lưu trú (6.8) hoặc trong danh sách việc sau qua đời | PDF | Kế toán (BR-M11-22) |

- **BR-M11-21 (Q-378):** Kế toán phát hành phiếu báo phí cho bảng chi phí Đã chốt; mỗi bảng tối đa một phiếu, mang mã duy nhất (DBR-37). Phiếu gồm: thông tin viện (CFG-M11-11); mã phiếu, ngày phát hành, người phát hành; người cao tuổi, người đại diện, kỳ, loại bảng; từng khoản (ngày phát sinh, loại, mô tả, số lượng, đơn giá, thành tiền) và tổng theo loại; tổng bảng; số dư trước và sau khi trừ bảng (BR-M11-11); số còn nợ nếu có, kèm mã nộp tiền, tài khoản thu và mã QR VietQR (CFG-M11-10). Bảng đã chốt không đổi nên phiếu không sửa; sai sót đi qua bảng bổ sung và phiếu của bảng đó. Kế toán có danh sách bảng Đã chốt chưa phát hành phiếu. Khi phát hành, người thân có quyền xem chi phí được báo (Nhẹ) và tải phiếu trên cổng.
- **BR-M11-22 (Q-379, sửa theo Q-385):** Kế toán thực hiện lệnh **Xác nhận quyết toán** khi hồ sơ kết thúc lưu trú Đang chuẩn bị (hoặc danh sách việc sau qua đời đang mở), ba ý tiền của điều kiện quyết toán ở 6.8 đã đạt hoặc đã có ngoại lệ được duyệt (kể cả mục của danh sách việc sau qua đời, Q-387), và không còn giao dịch chờ duyệt. Lệnh dựng **bảng quyết toán** (PDF) gồm: thông tin viện; người cao tuổi, người đại diện, loại lưu trú, hợp đồng, ngày bắt đầu, ngày kết thúc dự kiến, trường hợp kết thúc; tổng bảng kỳ cuối theo loại; số dư trước quyết toán; tiền cọc đã thu, đã cấn trừ, đã hoàn; các giao dịch nộp, hoàn trong quyết toán; số còn nợ hoặc còn phải hoàn (khác 0 chỉ khi có ngoại lệ); người xác nhận, thời điểm. Bản có chữ ký của gia đình đính kèm sau được, không bắt buộc. Sau khi xác nhận mà có giao dịch mới làm đổi số liệu thì điều kiện về Chưa đạt (nếu lệnh Kết thúc lưu trú chưa thực hiện) và Kế toán xác nhận lại; bảng bổ sung chốt muộn sau khi hồ sơ đã ở trạng thái cuối (Q-224) cũng xác nhận lại. Mỗi lần xác nhận tạo một phiên bản bảng mới, bản cũ giữ để tra cứu (DBR-38). Khi xác nhận, người thân có quyền xem chi phí được báo (Nhẹ) và tải bảng trên cổng.
- **BR-M11-23 (Q-377):** Chứng từ PDF được dựng từ số liệu tại lúc phát hành và lưu cùng chứng từ; tải lại trả đúng file đã lưu. Bản Excel của phiếu báo phí có cùng số liệu. Khoản thuốc trên chứng từ chỉ ghi "Thuốc" và mã vật phẩm (Q-133). Chứng từ đã phát hành không sửa, không xóa; mỗi lần phát hành, tải được ghi nhật ký (19.4).

### 15.10. Yêu cầu mua sắm của bộ phận

Bộ phận cần chi tiền (mua nguyên liệu, mua tài sản, thuê sửa chữa, bảo trì, mua thuốc do viện cung cấp cho người cao tuổi) thì lập **yêu cầu mua sắm**. Với yêu cầu mua sắm, Quản lý viện duyệt về mặt chi phí và xử lý chênh lệch (Quản lý viện không vận hành tài sản; các quyền phê duyệt cấp viện khác ở 7.7, 13.1a). Bộ phận tự mua và lưu chứng từ. Kế toán đối chiếu chứng từ với số đã duyệt. Yêu cầu mua sắm không sinh chi phí cho người cao tuổi; mua hộ cho người cao tuổi theo đề nghị mua hộ (15.2, BR-M11-07).

**Nội dung:** bộ phận; người lập; loại (nguyên liệu / tài sản / dịch vụ sửa chữa, bảo trì / thuốc / khác; loại "thuốc" có thêm các trường ở 11.7, Q-337); các dòng (tên hàng hoặc dịch vụ, số lượng, đơn giá dự kiến, thành tiền); tổng số tiền dự kiến; lý do; ngày cần; tham chiếu (tài sản cần sửa) nếu có.

**Trạng thái yêu cầu mua sắm:**

| Trạng thái | Lệnh / sự kiện | Trạng thái mới | Người thực hiện |
| --- | --- | --- | --- |
| — | Lập yêu cầu | Nháp | Phụ trách bộ phận; Điều dưỡng (chỉ loại "thuốc", Q-337) |
| Nháp | Gửi duyệt | Chờ duyệt | Người lập |
| Nháp | Hủy | Đã hủy | Người lập |
| Chờ duyệt | Duyệt, có thể giảm số tiền được duyệt (bắt buộc lý do khi giảm) | Đã duyệt | Quản lý viện |
| Chờ duyệt | Từ chối, bắt buộc lý do | Từ chối | Quản lý viện |
| Chờ duyệt | Rút lại | Nháp | Người lập |
| Đã duyệt | Ghi đã mua: số tiền thực tế, ngày mua, nhà cung cấp, chứng từ (BR-M11-18) | Chờ đối chiếu | Phụ trách bộ phận |
| Đã duyệt | Hủy (không mua nữa), bắt buộc lý do; chỉ khi chưa có tài sản hoặc kết quả bảo trì nào gắn với yêu cầu | Đã hủy | Phụ trách bộ phận |
| Chờ đối chiếu | Xác nhận khớp (BR-M11-19) | Đã đối chiếu | Kế toán |
| Chờ đối chiếu | Trả lại, bắt buộc lý do (thiếu hoặc sai chứng từ) | Đã duyệt | Kế toán |
| Chờ đối chiếu | Ghi lệch, bắt buộc lý do và số tiền lệch | Lệch | Kế toán |
| Lệch | Quản lý viện xử lý: chấp nhận lệch hoặc yêu cầu bộ phận hoàn tiền, bắt buộc lý do | Đã đối chiếu | Quản lý viện |

Đã đối chiếu, Từ chối, Đã hủy là trạng thái cuối. Yêu cầu đã gửi không sửa nội dung; muốn đổi thì Rút lại về Nháp.

**Quy tắc nghiệp vụ:**

- **BR-M11-17:** Không ghi tăng được tài sản mua mới (7.7) khi chưa có yêu cầu mua sắm Đã duyệt của đúng bộ phận đó, trừ hàng được tặng hoặc chuyển từ nơi khác (ghi nguồn). Ghi tăng tài sản, ghi kết quả bảo trì thuê ngoài có chi phí phải gắn yêu cầu mua sắm. Lần tiếp nhận thuốc cung ứng (11.7) chỉ ghi được trên yêu cầu loại "thuốc" đã ghi đã mua (Chờ đối chiếu, Đã đối chiếu hoặc Lệch), Q-337.
- **BR-M11-18:** "Ghi đã mua" bắt buộc có chứng từ (ảnh hóa đơn hoặc phiếu bán hàng). Số tiền thực tế vượt số được duyệt không quá \[10%\] (CFG-M11-07) thì được ghi; vượt hơn thì bị chặn, và bộ phận phải lập yêu cầu bổ sung cho phần vượt, Quản lý viện duyệt như yêu cầu mới, có tham chiếu yêu cầu gốc.
- **BR-M11-19:** Kế toán xác nhận khớp khi số tiền trên chứng từ bằng số tiền thực tế đã ghi, và, với loại tài sản, bằng tổng nguyên giá các tài sản gắn với yêu cầu; loại nguyên liệu chỉ so chứng từ với số tiền thực tế (Q-392). Nguyên giá bắt buộc khi tài sản gắn yêu cầu mua sắm (7.7). Kế toán không lập, không duyệt yêu cầu mua sắm; người ghi đã mua không tự đối chiếu.
- **BR-M11-20:** Yêu cầu Đã duyệt quá \[30 ngày\] (CFG-M11-08) mà chưa ghi đã mua thì hệ thống nhắc Phụ trách bộ phận. Yêu cầu Chờ đối chiếu quá \[7 ngày\] (CFG-M11-09) thì nhắc Kế toán. Báo cáo chi phí (18.4) có tổng chi mua sắm theo bộ phận, theo trạng thái.
- **BR-M11-22 (Q-435):** Yêu cầu mua sắm loại "thuốc" mức Gấp (11.7) vẫn do Quản lý viện duyệt; Phụ trách bộ phận không duyệt (Q-284). Chờ duyệt quá \[24 giờ\] (CFG-M11-12) thì hệ thống báo Quản lý viện mức Trung bình.

## 16. Module 12 – Đồ dùng và tài sản gửi

Module này quản lý đồ gửi của người cao tuổi, không phải quản lý kho tổng thể.

### 16.1. Loại đồ

Điện thoại; kính; quần áo; xe lăn; giấy tờ; đồ dùng cá nhân; thuốc gia đình gửi (quy tắc sử dụng tại 11.4); tài sản khác.

- **Thuốc gia đình gửi** được tiếp nhận, sử dụng và hoàn trả theo 11.4 (Điều dưỡng), không đi qua quy trình đồ gửi của Hành chính, vì Hành chính không xem thông tin thuốc (19.3).
- Danh mục loại đồ có thêm **trang sức** và **tiền mặt** (CFG-M12-01 đã dùng hai loại này). Tiền mặt ghi số tiền bằng đồng; ngoại tệ, vàng miếng, giấy tờ có giá ghi là "tài sản khác".
- **Xe lăn** ở đây là xe lăn riêng của người cao tuổi. Tài sản, thiết bị của viện không phải đồ gửi (tài sản theo 7.7; hư hỏng báo theo BR-M03-18).
- Mỗi loại đồ có dấu "cần đồng ý khi giao sử dụng", mặc định bật cho tiền mặt và trang sức (BR-M12-06). Bật, tắt dấu phải có lý do và được lưu lịch sử.

### 16.2. Tiếp nhận

Ghi nhận: người cao tuổi; vật phẩm; số lượng; tình trạng; người giao; người nhận; thời gian; vị trí lưu giữ; hình ảnh nếu cần.

Vị trí lưu giữ là danh mục (1.5 nhóm 1), có thể gắn tầng/khu vực; vị trí còn đồ đang giữ không được ngừng hiệu lực. Tình trạng ghi theo **danh mục mức tình trạng** (Q-156) kèm mô tả. Được tiếp nhận khi người cao tuổi ở Đang tiếp nhận, Đang lưu trú, Tạm vắng, Hoạt động bên ngoài hoặc Điều trị tại bệnh viện. Đồ dùng hằng ngày có thể được giao ngay cho người cao tuổi sử dụng trong cùng lần tiếp nhận (với tiền mặt, trang sức: chỉ khi người giao là người đại diện và ký đồng ý cho tự giữ trong lần đó).

### 16.3. Bàn giao

Mỗi lần bàn giao phải có: Ai giao → Ai nhận → Khi nào → Vật gì → Số lượng → Tình trạng.

- **Loại bàn giao:** Tiếp nhận; Giao sử dụng (cho người cao tuổi); Thu lại; Chuyển giữ (đổi người giữ hoặc vị trí); Trả; Báo thất lạc; Ghi hư hỏng; Tìm thấy; Xử lý (đồ không người nhận, 16.6). Mỗi lần là một bản ghi bàn giao (1.5 nhóm 3); trạng thái hiện tại là trạng thái của bản ghi gần nhất.
- **Người giữ** là người nhận ở bản ghi gần nhất. Người giao ghi trên lệnh phải là người giữ, trừ lệnh Trả từ người cao tuổi, Báo thất lạc, Tìm thấy, và Hành chính bàn giao thay khi người giữ vắng mặt (điều kiện theo Q-158).
- **Bàn giao một phần** số lượng thì đồ gửi được **tách**: phần được bàn giao thành đồ gửi mới trỏ về đồ gốc và lần tiếp nhận gốc. Đếm thiếu khi bàn giao thì phần thiếu được tách và ghi Báo thất lạc trong cùng lệnh.
- **Tình trạng xấu đi** so với lần trước thì người ghi chọn ghi nhận tình trạng mới hoặc Ghi hư hỏng; mức "không dùng được" chỉ ghi qua Ghi hư hỏng, trừ khi tiếp nhận đồ đã hỏng từ trước.
- **Đính chính** theo 1.5 (bản ghi không gắn tầng): không đổi loại bàn giao hay trạng thái đích; "Hủy ghi nhận" chỉ áp cho bản ghi gần nhất và làm trạng thái, sự cố liên quan được tính lại (Q-160).
- Tiếp nhận, bàn giao, trả đồ gửi phải thực hiện trực tuyến.

### 16.4. Trả lại

Khi trả: người nhận; người bàn giao; thời gian; tình trạng; trạng thái. Khi kết thúc lưu trú, hệ thống kiểm tra các đồ gửi chưa hoàn trả.

Trạng thái đồ gửi:

| Trạng thái                       | Có thể chuyển sang                                                                                                 |
| -------------------------------- | ------------------------------------------------------------------------------------------------------------------ |
| Đang giữ                         | Đang được người cao tuổi sử dụng (Giao sử dụng); Đang giữ (Chuyển giữ); Đã trả; Thất lạc; Hư hỏng; Đã xử lý (16.6) |
| Đang được người cao tuổi sử dụng | Đang giữ (Thu lại); Đã trả; Thất lạc; Hư hỏng                                                                      |
| Thất lạc                         | Đang giữ (Tìm thấy)                                                                                                |
| Hư hỏng                          | Hư hỏng (Chuyển giữ); Đã trả; Thất lạc; Đã xử lý (16.6)                                                            |
| Đã trả                           | Trạng thái cuối                                                                                                    |
| Đã xử lý                         | Trạng thái cuối                                                                                                    |

- **Người có quyền nhận:** người đại diện hoặc người thân có quyền "được phép đón" đang hiệu lực, xác minh danh tính như quy trình đón (14.3). Người nhận ký xác nhận trên phiếu trả, hệ thống lưu bản ký scan (không dùng chữ ký điện tử, Q-344); trả nhiều đồ một lần thì mỗi đồ một bản ghi, chung chữ ký. Người nhận xem tình trạng lúc tiếp nhận và được ghi ý kiến không đồng ý.
- **Người trả (Q-153):** Hành chính trả mọi đồ; Điều dưỡng chỉ trả đồ không có giá trị cho người có quyền nhận. Người cao tuổi thuộc ngoại lệ Q-253 được coi là người có quyền nhận với đồ của chính mình, nên Điều dưỡng trả được đồ không có giá trị thẳng cho người cao tuổi; đồ có giá trị vẫn chỉ Hành chính trả.
- **Người nhận khác (Q-149, Q-150):** kể cả chính người cao tuổi, cần **xác nhận người nhận khác** của người đại diện (qua cổng hoặc bản ký), cho đúng người nhận và đúng đồ, dùng một lần trong CFG-M10-08. Ngoại lệ: người cao tuổi tự nhận lại đồ của chính mình không cần xác nhận người nhận khác, khi đồ không thuộc loại "cần đồng ý khi giao sử dụng" (tiền mặt, trang sức); các đồ loại này vẫn theo BR-M12-06. Người trả vẫn theo BR-M12-04 (Hành chính mọi đồ; Điều dưỡng chỉ đồ không có giá trị). Không liên hệ được người đại diện sau CFG-M12-05, hoặc không còn người đại diện Hiệu lực, thì Quản lý viện duyệt thay có lý do và bằng chứng liên hệ (CFG-M12-06, Q-157); không duyệt thay khi người đại diện đã từ chối. Xác nhận này có vòng đời riêng: Chờ xác nhận → Hiệu lực / Từ chối / Hủy; Hiệu lực → Đã dùng / Hết hạn.
- Khi hồ sơ người cao tuổi đã ở trạng thái cuối, đồ gửi vẫn được thu lại, chuyển giữ, trả, báo thất lạc, ghi hư hỏng (ngoại lệ (3) của BR-M01-05); Hành chính được nhắc theo CFG-M12-02 tới khi hết đồ chưa trả.

### 16.5. Quy tắc nghiệp vụ Module 12

- **BR-M12-01:** Mọi lần chuyển trạng thái đồ gửi phải có người giao, người nhận và thời điểm; bản ghi bàn giao không sửa/xóa được. Báo thất lạc không có người nhận thực tế, Tìm thấy không có người giao; khi đó người ghi nhận được ghi thay.
- **BR-M12-02:** Đồ gửi chuyển sang Thất lạc hoặc Hư hỏng thì hệ thống thông báo người liên hệ chính và Hành chính; hệ thống không tự tạo sự cố (Q-307). Người ghi lệnh quyết định ghi nhận sự cố nguồn "đồ gửi" (9.1), loại "đồ gửi thất lạc" / "đồ gửi hư hỏng", và liên kết sự cố với lệnh đồ gửi; sự cố này không kéo theo việc báo đánh giá lại "sau sự cố" (BR-M01-02). Thông báo tới người thân chỉ nêu loại đồ và sự kiện; sau khi người cao tuổi qua đời chỉ gửi người đại diện.
- **BR-M12-03:** Kết thúc lưu trú bị chặn nếu còn đồ gửi ở trạng thái Đang giữ, Đang được sử dụng hoặc **Hư hỏng**, trừ khi quản lý duyệt ngoại lệ có lý do (5.6). Đồ Thất lạc không chặn điều kiện đồ gửi, nhưng sự cố của nó (nếu đã ghi nhận) vẫn chặn qua điều kiện "không còn sự cố mở" cho tới khi đóng.
- **BR-M12-04:** Đồ gửi chỉ được trả cho người thân có quyền đón hoặc người đại diện; người nhận khác, **kể cả chính người cao tuổi**, cần người đại diện xác nhận, trừ người cao tuổi tự nhận lại đồ không thuộc loại "cần đồng ý khi giao sử dụng" (Q-253, 16.4). Không liên hệ được người đại diện quá CFG-M12-05, hoặc không còn người đại diện Hiệu lực, thì Quản lý viện duyệt thay có lý do và bằng chứng (16.4). Điều dưỡng chỉ trả đồ không có giá trị cho người có quyền nhận. Người cao tuổi thuộc ngoại lệ Q-253 là người có quyền nhận với đồ của chính mình (16.4).
- **BR-M12-05:** Đồ có giá trị (theo danh mục cấu hình, ví dụ điện thoại, trang sức, tiền mặt) bắt buộc có hình ảnh khi tiếp nhận và khi trả. Cũng bắt buộc khi Tìm thấy; Ghi hư hỏng bắt buộc hình ảnh với mọi loại đồ.
- **BR-M12-06:** Tiền mặt, trang sức (loại có dấu "cần đồng ý khi giao sử dụng") chỉ được giao cho người cao tuổi tự giữ khi người đại diện đã đồng ý cho đúng đồ đó (qua cổng hoặc bản ký). Đồng ý bị rút khi đồ đang được sử dụng thì Hành chính và điều dưỡng phụ trách được báo để thu lại. Điện thoại giao sử dụng không cần đồng ý.
- **BR-M12-07:** Theo chu kỳ CFG-M12-04, Hành chính lập phiếu kiểm kê cho mỗi vị trí lưu giữ đang có đồ có giá trị ở Đang giữ rồi kiểm kê; tới kỳ mà chưa lập thì hệ thống nhắc Hành chính (Q-306); đồ không tìm thấy phải được ghi Báo thất lạc khi hoàn thành phiếu. Phiếu quá hạn được nhắc Hành chính hằng ngày và báo Quản lý viện.
- **BR-M12-08:** Hồ sơ người cao tuổi ở trạng thái cuối từ CFG-M12-03 trở lên mà còn đồ Đang giữ hoặc Hư hỏng không ai nhận thì Hành chính được lập đề nghị "Xử lý đồ không người nhận" (thanh lý, tiêu hủy, chuyển cơ quan có thẩm quyền) kèm biên bản và bằng chứng liên hệ (CFG-M12-07); Quản lý viện duyệt thì đồ chuyển Đã xử lý. Tiền mặt chỉ được chuyển cơ quan có thẩm quyền (Q-159).
- **BR-M12-09:** Trên cổng người thân, đồ gửi, lịch sử bàn giao và ảnh chỉ hiển thị cho người đại diện và người có quyền "được phép đón" đang hiệu lực.

### 16.6. Kiểm kê và đồ không người nhận

- **Kiểm kê (Q-154):** chỉ áp cho đồ có giá trị ở Đang giữ, theo từng vị trí lưu giữ. Phiếu kiểm kê: Chờ kiểm kê → Hoàn thành / Đã hủy (khi mọi đồ đã rời vị trí trước khi kiểm). Kết quả từng đồ: Đúng (không sinh bản ghi bàn giao); Lệch tình trạng; Không tìm thấy (Báo thất lạc). Đồ thừa: đồ Thất lạc thấy lại thì ghi Tìm thấy; số lượng nhiều hơn thì đính chính lần tiếp nhận; đồ không rõ chủ ghi ở phiếu kèm ảnh và báo Quản lý viện.
- **Đồ không người nhận (Q-152):** đề nghị "Xử lý đồ không người nhận" là một loại yêu cầu phê duyệt dùng chung (6.6); Quản lý viện không tự duyệt đề nghị do mình lập. Đồ được trả trong lúc đề nghị chờ duyệt thì bị loại khỏi phần áp dụng. Đồ Đang được sử dụng phải thu lại trước; đồ Thất lạc không thuộc đề nghị.
- **Đồ do nhân viên giữ khi hết ca:** đồ có giá trị ở Đang giữ mà người giữ hết ca được người bàn giao ghi vào bàn giao ca (13.5) và nhân viên được nhắc chuyển giữ (Q-158).

## 17. Module 13 – Thông báo

Thông báo là dịch vụ dùng chung, không phải nghiệp vụ độc lập.

Nguồn kích hoạt: sự cố; cảnh báo sức khỏe; thuốc; công việc quá hạn; thay đổi lịch; giấy phép sắp hết hạn; chi phí; thông báo người thân. Số dư thấp, còn nợ (BR-M11-13); nguy kịch (BR-M05-15); khai báo tạm trú tới hạn (BR-M02-11, 12); tài sản tới hạn bảo trì (BR-M03-17).

Kênh: thông báo nội bộ (gồm thông báo đẩy trên ứng dụng di động, Q-305); cổng người thân; tin nhắn; cuộc gọi theo chính sách; kênh khác được cấu hình.

Mức độ thông báo phụ thuộc vào mức độ nghiệp vụ.

**Xếp mức và nội dung.**

- **Nguyên tắc 3 bậc (Q-113):**

  - Nhẹ: thông tin hoặc nhắc không cần làm ngay.
  - Trung bình: cần hành động trong ca hoặc trong ngày, hoặc nhắc leo thang vì quá hạn.
  - Khẩn cấp: nguy cơ trực tiếp tới an toàn người cao tuổi, hoặc báo tin nghiêm trọng cho gia đình.

  Mức mặc định của từng thông báo nằm ở bảng mức của spec 009 (FR-043b). Module nguồn được ghi đè, có lý do.

- **Mức cụ thể đã chốt:**
  - Người cao tuổi trở về giường ở phòng cách ly hoặc vùng khoanh vùng: Khẩn cấp cho Bác sĩ trực và Trưởng tầng (Q-114).
  - Hết ngày mà người bán trú vẫn "Có mặt": Trung bình cho Người phụ trách ca, Nhẹ cho Trưởng tầng; mất dấu thì ghi sự cố đi lạc (Q-115).
  - Thuốc gia đình gửi sắp hết (Điều dưỡng báo bằng lệnh, Q-393): Trung bình cho người thân, nội dung chia phần "chung" và "sức khỏe" (Q-116).
  - Liều Bỏ lỡ của đơn Quan trọng về thời gian: Trung bình, báo ngay Điều dưỡng phụ trách, Trưởng tầng, Bác sĩ trực (BR-M07-27, Q-429). Phiếu đối chiếu thuốc quá \[8 giờ\]: Trung bình cho Trưởng tầng và Quản lý viện (BR-M07-29, Q-431). Yêu cầu mua thuốc mức Gấp chờ duyệt quá \[24 giờ\]: Trung bình cho Quản lý viện (BR-M11-22, Q-435).
  - Nhắc công việc quá hạn cho chính người thực hiện: Nhẹ; báo leo thang giữ Trung bình (Q-117).
  - Mức chăm sóc của đánh giá đầu vào khác mức của hợp đồng: Trung bình cho Hành chính (Q-302).
  - Nguy kịch: Khẩn cấp cho mọi người nhận ở 9.5 (Q-213). Số dư thấp, còn nợ: Trung bình cho người đại diện, Nhẹ cho Kế toán (Q-211). Phiếu báo phí, bảng quyết toán mới phát hành: Nhẹ cho người thân có quyền xem chi phí (Q-378, Q-379). Khai báo tạm trú quá hạn, tài sản quá hạn bảo trì, nguyên liệu sắp hết hạn: Nhẹ.
  - Giường đang có người bị báo hỏng mức "mất an toàn": Khẩn cấp cho Trưởng tầng và Người phụ trách ca của tầng (Q-245); tầng hết giường Trống phù hợp thì gửi thêm Quản lý viện và Hành chính (Q-256). Thuốc gia đình gửi nhắc lần hai: Trung bình cho người thân và Điều dưỡng phụ trách (Q-247). Nhắc lại cảnh báo "đã leo thang tối đa": Trung bình (Q-248). Thay đổi quyền, danh sách đón do người đại diện khác xác nhận: Nhẹ cho các người đại diện còn lại (Q-249). Khoản nộp của người đang bị nhắc số dư (đủ hoặc chưa đủ): Nhẹ cho người đại diện (Q-252, Q-257).
- **Yêu cầu không nêu mức (Q-108):** vẫn được gửi ở mức Nhẹ, gắn dấu "thiếu mức" và ghi vào danh sách lỗi gửi, để module nguồn bổ sung.
- **Nhiều loại thông tin (Q-105):** thông báo cho người thân mang nhiều loại thông tin (chung, sức khỏe, chi phí…) thì nội dung chia phần theo loại. Người thân nhận khi có quyền với ít nhất một loại và chỉ thấy các phần mình có quyền.
- **Mở lại thông báo cũ (Q-99):** hiển thị theo quyền hiện hành. Người đã mất quyền chỉ thấy tiêu đề, loại sự kiện, thời điểm; nội dung gốc vẫn được lưu.
- **Độ trễ và gửi lại (Q-106):** độ trễ xử lý là mục tiêu nghiệm thu, không phải tham số. Số lần tự gửi lại khi kênh ngoài ứng dụng lỗi là CFG-M13-05.

### 17.1. Quy tắc nghiệp vụ Module 13

- **BR-M13-01:** Kênh gửi theo mức độ: Nhẹ – chỉ thông báo trong ứng dụng; Trung bình – ứng dụng và tin nhắn; Khẩn cấp – đồng thời mọi kênh tự động đang dùng được, gửi song song cho tất cả người nhận (không tuần tự); gọi điện theo BR-M13-02, không gọi đồng thời.
  - **Nhân viên ngoài ca (Q-98):** thông báo Trung bình chỉ vào ứng dụng, không gửi tin nhắn. Áp cả cho yêu cầu đổi ca và nhắc gửi người đang ngoài ca; không có ngoại lệ.
  - **Vai trò không xếp ca (Q-111, Q-332):** Quản lý viện, Hành chính, Kế toán được coi là trong ca trong giờ hành chính CFG-M13-06.
  - **Gộp tin nhắn (Q-101, Q-107):** các thông báo Trung bình của cùng người nhận được gộp ở kênh tin nhắn theo khung cố định CFG-M13-03. Tin đầu gửi ngay; mỗi khung tối đa một tin tổng hợp. Khẩn cấp không gộp.
- **BR-M13-02:** Thông báo khẩn cấp không được xác nhận đã xem sau \[5 phút\] thì hệ thống nhắc người phụ trách gọi điện; người gọi ghi kết quả cuộc gọi bằng lệnh (Q-307).
  - **Người gọi (Q-95):** Người phụ trách ca của tầng người cao tuổi; không có thì Trưởng tầng được giao, rồi Quản lý viện. Không liên lạc được một người thân thì người gọi gọi người kế tiếp (người đại diện, rồi người thân có quyền nhận thông báo khẩn); hết người thì báo Quản lý viện.
  - **Hạn gọi (Q-103):** quá CFG-M13-04 kể từ lần nhắc mà chưa có kết quả gọi thì nhắc người kế tiếp trong thứ tự người gọi; người được nhắc hết ca thì nhắc Người phụ trách ca sau của cùng tầng.
  - **Gộp nhắc gọi (Q-100):** thông báo Khẩn cấp mới của cùng người cần gọi và cùng người cao tuổi được gộp vào lần nhắc gọi còn chờ kết quả.
  - **Không liên lạc được (Q-104):** khi mọi cuộc gọi không liên lạc được, thông báo chuyển trạng thái "Không liên lạc được"; người nhận vẫn tự xác nhận muộn được.
  - **Xác nhận khác tiếp nhận (Q-102):** "xác nhận đã nhận" không phải là tiếp nhận xử lý cảnh báo/sự cố. Người có quyền được chọn "Xác nhận và tiếp nhận" trong một thao tác, được ghi thành hai bản ghi.
- **BR-M13-03:** Thông báo không khẩn cho người thân và người cao tuổi không được gửi trong giờ yên tĩnh \[21:00–07:00\]; được giữ lại và gửi đầu giờ sau đó. Chỉ mức Khẩn cấp được gửi ngay trong giờ yên tĩnh; module nguồn muốn báo ngay ban đêm (qua đời, chuyển viện) phải dùng mức Khẩn cấp.
- **BR-M13-04:** Người nhận thông báo được xác định theo phân công hiện tại (ca, tầng, người cao tuổi) và quyền nhận thông tin của người thân (14.1), không cấu hình cứng theo tên người.
  - **Người thân nhận thông báo (Q-96):** người liên hệ chính luôn nhận thông báo Khẩn cấp; người thân khác nhận Khẩn cấp khi có quyền "nhận thông báo khẩn". Thông báo không khẩn được lọc theo loại thông tin. Mục "nhận thông báo" của bản đồng ý (5.1) không áp cho thông báo Khẩn cấp. Thông báo không khẩn có nội dung về người cao tuổi (chăm sóc, hoạt động, sự cố, sức khỏe) chỉ gửi người thân nằm trong phạm vi mục này (Q-353); thông báo về việc của chính người thân (lượt thăm, yêu cầu do họ lập hoặc phải xác nhận, khoản phải trả, thuốc gia đình gửi và đồ gửi, kể cả đồ thất lạc, hư hỏng, được tìm thấy, Q-362) không phụ thuộc mục này. Q-353 chỉ áp cho việc gửi; cổng người thân vẫn hiển thị theo quan hệ và quyền (Q-357).
  - **Tài khoản khóa tạm (Q-109):** tài khoản đang Khóa tạm vẫn là người nhận ở mọi mức; chỉ tài khoản Đã khóa hoặc Không hoạt động bị loại.
  - **Người cao tuổi nhận thông báo (Q-366):** chỉ khi có tài khoản người cao tuổi không ở Đã khóa hoặc Không hoạt động; chỉ các thông báo nêu ở 14.6a, mức Nhẹ. Người cao tuổi không nhận thông báo sự cố, cảnh báo, thuốc, chi phí về chính mình.
  - **Nhóm người nhận không có ai (Q-110):** mỗi nhóm khai cách thay: mặc định / người thay chỉ định / không thay. Thứ tự thay mặc định (Q-344): Điều dưỡng phụ trách → Người phụ trách ca của tầng → Trưởng tầng được giao → Quản lý viện; các nhóm nhân viên khác → Trưởng tầng được giao → Quản lý viện; tầng chưa có Trưởng tầng thì Người phụ trách ca đang diễn ra của tầng thay trước Quản lý viện (Q-90). Thay xong mà vẫn không có người nhận thì ghi vào danh sách lỗi gửi; với mức Khẩn cấp, mọi Quản lý viện và Trưởng tầng đang hoạt động nhận thay, người ngoài phạm vi chỉ thấy thông tin nhận dạng và loại sự kiện (BR-M15-01).
  - **Người gây ra sự kiện (Q-344):** mỗi người nhận tối đa một thông báo cho một sự kiện. Người thực hiện lệnh nguồn không nhận thông báo mức Nhẹ về chính lệnh đó, trừ khi module nguồn yêu cầu; ở mức Trung bình và Khẩn cấp vẫn nhận.
  - **Người thân được nêu trong bản ghi nguồn (Q-112):** ví dụ khách thăm trong danh sách tiếp xúc, là một nhóm người nhận riêng; họ chỉ nhận và chỉ thấy phần loại "chung".
- **BR-M13-05:** Mỗi thông báo lưu: nguồn kích hoạt, người nhận, kênh, thời điểm gửi, thời điểm đã xem. Thêm thời điểm xác nhận và trạng thái "Không liên lạc được".
  - **Danh sách lỗi gửi (Q-344):** Quản lý viện xem danh sách yêu cầu bị từ chối, yêu cầu "thiếu mức", không có người nhận, gửi thất bại mọi kênh, nội dung không hợp lệ cho kênh ngoài ứng dụng.
  - **Cần liên hệ trực tiếp (Q-344):** thông báo Trung bình gửi người thân thất bại ở mọi kênh thì người thân đó vào danh sách "cần liên hệ trực tiếp" của Hành chính, kèm nội dung rút gọn; Hành chính ghi kết quả liên hệ bằng lệnh (Chờ liên hệ → Đã liên hệ / Không liên hệ được, lý do bắt buộc). Mục còn Chờ liên hệ đầu mỗi ngày được nhắc Hành chính và báo Quản lý viện. Đây là danh sách hiển thị và nhắc, không phải yêu cầu do hệ thống tạo (Q-307). Mức Nhẹ chỉ ghi gửi thất bại.
  - **Khẩn cấp gửi thất bại (Q-344):** mọi lần gửi của một thông báo Khẩn cấp đều thất bại thì nhắc gọi điện (BR-M13-02) ngay, không chờ \[5 phút\] (CFG-M13-01).

## 18. Module 14 – Báo cáo và thống kê

### 18.1. Báo cáo người cao tuổi

Số lượng; loại lưu trú; mức chăm sóc; trạng thái; phân bố phòng; danh sách chờ.

### 18.2. Báo cáo chăm sóc

Công việc hoàn thành; chưa hoàn thành; quá hạn; theo nhân viên; theo ca; theo tầng; hoạt động; tỷ lệ tham gia. Tỷ lệ hoàn thành đúng hạn công việc Bắt buộc; số ghi nhận muộn (BR-M04-12); tỷ lệ Đạt của kiểm tra chất lượng theo nhân viên và theo tầng (BR-M04-23); thời gian giường ở trạng thái Chờ sẵn sàng (BR-M03-09); số phiếu bữa ăn giao trễ hoặc có sai lệch (BR-M08-11, BR-M08-12). Tỷ lệ tham gia theo công thức ở 8.8 (Q-173); số lượt "Không ghi nhận" theo hoạt động và tầng (Q-169); số mục kiểm tra chất lượng "Không kiểm tra được" và "Quá hạn kiểm tra" tính riêng; công việc do trưởng tầng thực hiện ghi rõ là ngoài phạm vi kiểm tra, không hiển thị tỷ lệ Đạt cho trưởng tầng (Q-168); chuyến đi quá giờ về và sự cố thiếu người. Tỷ lệ hoàn thành đúng hạn = Hoàn thành ÷ (Hoàn thành + Hoàn thành trễ + Không thực hiện); công việc Không thực hiện do hệ thống đóng (Q-32, Q-38) không vào mẫu số và được đếm riêng. "Quá hạn" là công việc đã từng ở Quá hạn trong khoảng. Phiếu giao trễ là phiếu Đã giao sau giờ bữa + CFG-M08-04 hoặc chưa giao khi tới mốc đó; phiếu có sai lệch là phiếu đã từng Có sai lệch. Chuyến quá giờ về tính theo CFG-M04-07, số chuyến tới mốc 2 × CFG-M04-07 (Q-172) tính riêng.

### 18.3. Báo cáo sức khỏe

Chỉ số; cảnh báo; sự cố; trường hợp cần theo dõi; tình trạng dùng thuốc. Thời gian trung bình từ khi tạo cảnh báo đến khi tiếp nhận, theo mức độ, tách riêng cảnh báo từ nút SOS (Q-369) và từ nút hỗ trợ khẩn cấp (Q-375); thời gian trung bình từ khi tạo đến khi tới nơi của hai loại này (BR-M05-30); số lần leo thang; tỷ lệ liều Bỏ lỡ/Từ chối theo người cao tuổi và theo ca; đánh giá lại và đối chiếu thuốc quá hạn. Số lần leo thang và thời gian từ khi tạo đến khi tiếp nhận xử lý của **sự cố** theo mức, tính riêng với cảnh báo. Mốc "tạo" của cảnh báo là lần tạo đầu tiên (không đặt lại khi gộp, DBR-18); mốc "tiếp nhận" với cảnh báo kích hoạt khẩn cấp là thời điểm kích hoạt, với cảnh báo Quản lý viện tiếp nhận ở cấp 2 là thời điểm Quản lý viện tiếp nhận (Q-71). Tỷ lệ liều = số liều Bỏ lỡ (hoặc Từ chối) ÷ số liều có trạng thái cuối Đã dùng, Từ chối, Không thực hiện, Bỏ lỡ; liều Đã hủy, Tạm dừng và liều Không thực hiện do người cao tuổi chuyển trạng thái cuối không vào mẫu số.

### 18.4. Báo cáo chi phí

Theo người cao tuổi; theo tháng; theo loại; theo dịch vụ; theo hoạt động; theo thuốc; theo vật phẩm. Đây là chi phí phát sinh của người cao tuổi, không phải báo cáo tài chính của viện. Tỷ lệ khoản lập theo sự kiện so với nhập tay; số khoản điều chỉnh sau chốt. Mặc định chỉ tính bảng chi phí Đã chốt, có chế độ "tạm tính" theo thành phần của Q-136; khoản điều chỉnh tính vào kỳ của bảng chứa nó, kèm kỳ gốc, để số kỳ khớp bảng đã chốt và file kế toán. Khoản Mua hộ tính là theo sự kiện; chỉ "Khoản khác (nhập tay)" là nhập tay. Sao kê số dư, báo cáo thu chi và sổ tiền cọc theo 15.9, do Kế toán xem và xuất; Quản lý viện xem.

### 18.5. Dashboard

Dashboard có thể hiển thị: số người đang lưu trú; tình trạng phòng/giường; công việc hôm nay; công việc quá hạn; cảnh báo; sự cố; hoạt động; chi phí; giấy phép sắp hết hạn; giấy phép hành nghề/đào tạo sắp hết hạn. Tỷ lệ phục vụ theo khu trong ca hiện tại (BR-M09-02); khu đang khoanh vùng; bàn giao chưa xác nhận. Số người cao tuổi có số dư thấp hoặc còn nợ (Kế toán, Quản lý viện); người đang mang dấu nguy kịch; khai báo tạm trú cần làm; tài sản quá hạn bảo trì.

Báo cáo và dashboard tuân theo phân quyền dữ liệu (19.2): trưởng tầng chỉ thấy tầng mình phụ trách.

"Bàn giao chưa xác nhận" là bàn giao Đã lập hoặc Có ý kiến, cộng ca đang Chờ bàn giao mà bàn giao còn Bản nháp. Tình trạng giường tách hai loại Đang giữ chỗ (hồ sơ chờ, người vắng) và có Không sử dụng; "tổng giường có thể dùng" không tính giường Không sử dụng. Tình trạng giường có thêm Tạm ngừng sử dụng, cũng không tính vào "tổng giường có thể dùng". "Khu đang khoanh vùng" và "bàn giao chưa xác nhận" chỉ có trên dashboard.

### 18.6. Báo cáo nhân sự và ca trực

Tỷ lệ phục vụ của từng ca đã diễn ra theo lần tính cuối trước khi ca kết thúc, kèm dấu "từng không đạt" nếu có lần tính nào trong ca không đạt; số ca không đạt đếm theo dấu này (Q-200). Số yêu cầu đổi ca, nghỉ đột xuất theo trạng thái cuối và thời gian từ lập tới quyết định. *(Bỏ phân bố số giờ làm trong tháng theo nhân viên theo Q-408.)* Không hiện lý do nghỉ, lý do đổi ca, không chia theo loại nghỉ. Chỉ Quản lý viện và trưởng tầng được giao xem (19.3).

Số liệu thăm, phản hồi (Module 10), đồ gửi (Module 12), thống kê thông báo (Module 13), số suất theo bữa và chế độ ăn (Module 08) thuộc giai đoạn sau.

### 18.7. Quy tắc chung của báo cáo và dashboard

- **Chỉ đọc:** báo cáo, dashboard không tạo, sửa dữ liệu nghiệp vụ, không gửi thông báo; trạng thái và kết quả lấy đúng như module sở hữu đã xác định. Bản ghi duy nhất được tạo là bản ghi lần xuất (19.4).
- **Nhóm chỉ tiêu theo vai trò:** một vai trò thấy một nhóm chỉ tiêu khi có quyền ở dòng "Dashboard, báo cáo" của Phụ lục 27 và có quyền ở **dòng nguồn chính** của nhóm; phạm vi lấy theo ký hiệu ở dòng "Dashboard, báo cáo"; "P" ở dòng "Lịch ca, phân công" chỉ là lịch của chính mình. Nhân viên chăm sóc, bếp và người thân không có dashboard, báo cáo. Quản lý viện được thu hẹp theo vai trò, tài khoản (Q-15).
- **Phạm vi theo thời gian (Q-192, Q-195):** dashboard theo phạm vi hiện hành (giờ ca ± CFG-M15-07). Báo cáo khoảng đã qua: trưởng tầng theo các tầng/khu đang được giao, gồm cả bản ghi trước khi được giao; điều dưỡng theo phân công trong các ca mình thật sự thuộc về (không tính ca vắng, nghỉ có duyệt, ca hủy); Người phụ trách ca thấy cả tầng/khu trong các ca mình phụ trách, với nhóm chỉ tiêu của Điều dưỡng, kể cả khi tầng tạm chưa có trưởng tầng (Q-90). Khi Người phụ trách ca là người kiểm tra chất lượng (BR-M04-23, Q-254), họ chỉ thấy danh sách kiểm tra chất lượng của ca mình phụ trách và số mục còn chờ; không thấy nhóm chỉ tiêu chất lượng, tỷ lệ Đạt theo nhân viên hay báo cáo chất lượng.
- **Bản ghi của người ngoài phạm vi (Q-196):** danh sách chi tiết chỉ hiện họ tên, phòng/giường lúc phát sinh và nội dung bản ghi (theo giới hạn trường); không mở hồ sơ hiện tại; mở bản ghi đầy đủ chỉ khi quyền ở module sở hữu cho phép.
- **Mốc và giá trị:** mọi số liệu dùng giá trị hiện hành sau đính chính; bản ghi ngoại tuyến xếp theo thời điểm trên thiết bị; bản ghi "chờ xem lại" được đếm theo giá trị đang ghi và nêu kèm số bản ghi chờ xem lại (Q-201). Mẫu số bằng 0 hiện "—".
- **Khoảng thời gian:** một lần xem, xuất không dài hơn CFG-M14-01 (Q-203).
- **Xuất file (Q-193, Q-197, Q-198):** ai có quyền xem báo cáo thì xuất được, đúng phạm vi và giới hạn trường. Chỉ Quản lý viện xuất được thông tin định danh người cao tuổi (họ tên, mã, phòng/giường, ngày sinh, CCCD, ảnh, nhóm chỉ có một người) và phải nhập mục đích; vai trò khác chỉ xuất số liệu tổng hợp. Tên nhân viên được xuất theo quyền xem; số giờ làm theo nhân viên chỉ Quản lý viện xuất. File đã xuất không bị sửa khi dữ liệu nguồn đổi.

## 19. Module 15 – Quản trị hệ thống

### 19.1. Tài khoản

Quản lý: tài khoản; trạng thái; đăng nhập; liên kết nhân viên; liên kết người thân; liên kết người cao tuổi. Tài khoản nhân viên phải bị khóa khi nhân viên không còn được phép sử dụng hệ thống.

Tài khoản nhân viên do Quản lý viện tạo. Tài khoản người thân do Hành chính (hoặc Quản lý viện) tạo, kích hoạt lại và cấp lại mật khẩu, sau khi xác minh danh tính trực tiếp tại viện bằng giấy tờ tùy thân hoặc gọi lại số điện thoại đã đăng ký; cách xác minh được ghi nhật ký. Khi cấp lại mật khẩu sau khi xác minh bằng cách gọi lại số đã đăng ký, mật khẩu tạm được đọc trong chính cuộc gọi đó (Q-399).

**Tự đặt lại mật khẩu (Q-399).** Nhân viên (mọi vai trò) và người thân quên mật khẩu thì tự đặt lại được, không cần đến viện: nhập tên đăng nhập, nhận mã một lần qua tin nhắn tới số điện thoại đã đăng ký trong hồ sơ (hồ sơ người thân, hồ sơ nhân viên), nhập mã và mật khẩu mới. Mã hết hạn sau CFG-M15-12; nhập sai quá CFG-M15-13 lần thì mã bị hủy; số lần xin mã giới hạn theo CFG-M15-14. Hồ sơ không có số điện thoại hợp lệ thì không tự đặt lại được, vẫn cấp lại theo cách trên. Người cao tuổi không tự đặt lại mật khẩu: họ đăng nhập bằng mã QR, cần đăng nhập lại thì nhân viên tạo mã mới (Q-370). Chức năng có hiệu lực khi kênh tin nhắn đã cấu hình (Q-06); trước đó không hiện (BR-M15-25).

Tài khoản người cao tuổi (Q-365, Q-368) do Hành chính (hoặc Quản lý viện) tạo khi chính người cao tuổi đang lưu trú yêu cầu hoặc đồng ý; nhật ký ghi người cao tuổi đã yêu cầu hay đồng ý trực tiếp với ai. Yêu cầu của người thân thay người cao tuổi không đủ. Mỗi người cao tuổi có tối đa một tài khoản, chỉ dùng ứng dụng di động. Hành chính kích hoạt lại, cấp lại mật khẩu khi người cao tuổi yêu cầu trực tiếp tại viện. Khóa tài khoản theo BR-M15-23.

**Đăng nhập không cần nhớ mật khẩu (Q-370).** Người cao tuổi đăng nhập bằng cách quét trên máy của mình một mã QR dùng một lần, hết hạn sau CFG-M15-11, do Hành chính, Quản lý viện hoặc Điều dưỡng có phạm vi tạo; lần quét đó gắn máy với tài khoản (BR-M15-24). Mật khẩu vẫn có để dự phòng. Phiên trên kênh người cao tuổi không tự kết thúc theo thời gian. Người cao tuổi có thể bật mở khóa bằng vân tay hoặc khuôn mặt của máy cho các màn xem; nút SOS không cần mở khóa. Không dùng mã PIN.

Mật khẩu phải đạt độ mạnh tối thiểu theo CFG-M15-09. Phiên đăng nhập tự kết thúc khi người dùng không thao tác quá CFG-M15-10, tính riêng cho từng kênh (web, ứng dụng nhân viên, ứng dụng người thân; kênh người cao tuổi không tự đăng xuất, Q-370); mỗi thao tác đếm lại từ đầu. Tự đăng xuất chỉ kết thúc phiên, không đổi trạng thái tài khoản (BR-M15-21, Q-309).

Tài khoản Quản lý viện đầu tiên được tạo một lần khi cài đặt hệ thống, bằng công cụ khởi tạo, cùng hồ sơ nhân viên tối thiểu của người đó; tài khoản buộc đổi mật khẩu ở lần đăng nhập đầu và việc khởi tạo được ghi nhật ký. Công cụ không chạy được khi hệ thống đã có tài khoản Quản lý viện. Sau đó mọi tài khoản nhân viên do Quản lý viện tạo (BR-M15-22, Q-310).

### 19.2. Vai trò và phân quyền

Phân quyền theo: vai trò; khu vực; tầng; phòng; người cao tuổi (không có đối tượng "nhóm người cao tuổi"); nghiệp vụ; trạng thái pháp lý; phạm vi chuyên môn.

Quyền được chia thành: xem; tạo; sửa; xác nhận; duyệt; chốt; thực hiện nghiệp vụ chuyên môn.

Permission Matrix (Phụ lục 27) là quyền tối đa của mỗi vai trò. Quản lý viện chỉ được thu hẹp quyền so với ma trận, theo vai trò hoặc theo từng tài khoản; ngoại lệ duy nhất được thêm vượt ma trận là quyền Duyệt kế hoạch chăm sóc cho điều dưỡng (2.4, Q-07). Khi một tài khoản có nhiều vai trò cùng đem lại một quyền, phạm vi của quyền đó là hợp các phạm vi.

Các quy tắc chi tiết của mục này mang mã BR-M15-14 → BR-M15-20 (19.5); mật khẩu, tự đăng xuất và khởi tạo ở BR-M15-21, 22 (19.1); khóa tài khoản và gắn thiết bị của người cao tuổi ở BR-M15-23, 24.

### 19.3. Các quyền quan trọng

- Bác sĩ không khám chữa bệnh, không kê đơn tại viện (Q-461): đánh giá, thiết lập ngưỡng, duyệt kế hoạch chăm sóc, nhập và đối chiếu đơn thuốc của cơ sở bên ngoài, tạm dừng, ngừng đơn khi cần.
- Điều dưỡng thực hiện nghiệp vụ theo phân công và phạm vi chuyên môn.
- Nhân viên chăm sóc chỉ xem/thực hiện trên phạm vi được phân công.
- Trưởng tầng chỉ điều phối trong phạm vi được giao.
- Giao Trưởng tầng (UC-104): chỉ Quản lý viện giao, rút ngắn hoặc kết thúc giao Trưởng tầng cho tầng/khu vực (13.3); Trưởng tầng chỉ xem giao của mình. Phân công trong ca do Trưởng tầng của tầng và Quản lý viện lập; Người phụ trách ca chỉ kết thúc phân công trong ca của mình (13.4, Q-465).
- Hành chính quản lý hồ sơ, hợp đồng và chi phí theo quyền.
- Quản lý viện phê duyệt các nghiệp vụ được quy định.
- Người thân chỉ xem dữ liệu được cấp quyền.
- Người cao tuổi chỉ xem dữ liệu của chính mình trên kênh người cao tuổi (14.6a, BR-M10-11) và gửi phản hồi của mình; không có quyền với dữ liệu của người cao tuổi khác.
- Bác sĩ xem đầy đủ hồ sơ sức khỏe và mọi kết quả ghi nhận chăm sóc (chỉ xem, không ghi).
- Nhân viên bếp chỉ xem số suất và số người cao tuổi theo từng loại dị ứng, không kèm tên (12.2, Q-454); không xem hồ sơ sức khỏe, bản gán chế độ ăn hay tên người có dị ứng.
- Bác sĩ có quyền thực hiện (T) ở dòng "Chế độ ăn": tự lập và áp dụng bản gán chế độ ăn (UC-45), không có người duyệt (BR-M08-03); danh mục chế độ ăn và món an toàn. Ở dòng "Món ăn, thực đơn" (UC-46), Nhân viên bếp thực hiện (T): lập món ăn, lập và gửi thực đơn tuần, đổi món; Quản lý viện duyệt (D): công bố hoặc trả lại thực đơn; Bác sĩ không có quyền ở dòng này (Q-454). Nhân viên bếp không thấy bản gán của từng người (12.5). Người nhận phiếu bữa ăn tại tầng (UC-76) là Trưởng tầng, Điều dưỡng, Nhân viên chăm sóc trong phạm vi phân công của tầng/khu và ca (BR-M08-11).

- Trưởng tầng xử lý việc quá hạn, kiểm tra chất lượng, tham gia xử lý phản hồi của người thân trong tầng và duyệt yêu cầu đổi ca; không duyệt thay đổi lưu trú hay chi phí.
- Quản lý viện có thể gỡ khoanh vùng lây nhiễm cùng bác sĩ (BR-M05-12) và là người duyệt các ngoại lệ (kết thúc lưu trú, người đón ngoài danh sách, điều chỉnh điểm ưu tiên).
- Người thân là người đại diện được gửi yêu cầu thay đổi dịch vụ và xác nhận thay đổi danh sách người được phép đón; người thân khác chỉ xem theo quyền và bản đồng ý.
- Hành chính chỉ xem mức chăm sóc của người cao tuổi; không xem dị ứng, bệnh nền, tiền sử, chỉ số, thuốc, kết quả đánh giá. Ngoại lệ: phần tự khai do chính Hành chính ghi khi người cao tuổi còn Đang tiếp nhận (hồ sơ sức khỏe ban đầu và mục dị ứng, bệnh nền, tiền sử bệnh theo BR-M01-17; phiếu nguyện vọng theo BR-M01-18; Q-468). Trưởng tầng xem đầy đủ hồ sơ sức khỏe trong phạm vi. Giới hạn này áp dụng cả với giá trị trước/sau trong nhật ký. Giới hạn "không xem thuốc" áp cả cho khoản chi phí loại Thuốc: hành chính chỉ thấy mã vật phẩm, số lượng, đơn giá, thành tiền, kể cả trong lịch sử tính lại, thông báo và file kế toán.
- Phạm vi của quyền thực hiện và duyệt theo vai trò: Trưởng tầng, Điều dưỡng, Nhân viên chăm sóc trong phạm vi phân công; Quản lý viện, Bác sĩ, Hành chính, Nhân viên bếp toàn viện. Dashboard, báo cáo của Bác sĩ và Hành chính là toàn viện, vẫn áp giới hạn trường ở trên.
- Khi không xác định được quyền vì dữ liệu nguồn thiếu hoặc lỗi (phân công, giấy phép, bản đồng ý…), hệ thống từ chối và báo Quản lý viện; riêng ghi nhận sự cố và kích hoạt khẩn cấp vẫn được thực hiện (BR-M15-01).

- Đồ gửi: Hành chính và Điều dưỡng (trong phạm vi) tiếp nhận, bàn giao; Điều dưỡng chỉ trả đồ không có giá trị cho người có quyền nhận, còn trả theo xác nhận người nhận khác, lập yêu cầu xác nhận, kiểm kê và lập đề nghị xử lý đồ không người nhận chỉ do Hành chính. Quản lý viện, ngoài quyền xem, duyệt thay xác nhận người nhận khác (BR-M12-04) và duyệt đề nghị xử lý đồ (BR-M12-08). Trưởng tầng chỉ xem đồ gửi của người cao tuổi trong tầng. Người thân: theo 14.6.

- Hoạt động, ngoài viện, kiểm tra chất lượng: Trưởng tầng khai báo hoạt động, mẫu lặp, buổi (tầng mình hoặc toàn viện, theo 8.8), phân công trưởng đoàn và người đi cùng, đánh giá khả năng tham gia, ghi kết quả kiểm tra chất lượng (chỉ Trưởng tầng được giao; trừ ca mà Trưởng tầng được giao không có tên trong ca, khi đó Người phụ trách ca của tầng cũng ghi được, Q-254). Nhân viên chăm sóc (và Điều dưỡng, Q-214) đăng ký, hủy đăng ký, điểm danh, phụ trách buổi, làm trưởng đoàn. Trưởng đoàn (Trưởng tầng, Nhân viên chăm sóc hoặc Điều dưỡng) điểm danh rời/về, gia hạn giờ về, chuyển trưởng đoàn; trưởng tầng làm thay được. Điều dưỡng ghi quyết định "không mang thuốc" (Module 07), làm người đi cùng (với mọi lệnh của Nhân viên chăm sóc trên chuyến; chỉ người đi cùng không có vai trò Trưởng tầng, Nhân viên chăm sóc, Điều dưỡng mới bị giới hạn ở "Báo thiếu người"). Trưởng tầng, Điều dưỡng, Nhân viên chăm sóc ghi sở thích và xem hồ sơ tinh thần trong phạm vi. Hành chính ghi nhận đồng ý về muộn của người đại diện cho bán trú (3.4). Người thân xem buổi đã đăng ký, chuyến đi, số hoạt động đã tham gia; không xem mức độ tham gia hay kết quả kiểm tra; người đại diện ghi, rút đồng ý về muộn qua cổng.

- Đổi ca, nghỉ đột xuất (mẫu xoay ca, phủ tối thiểu bỏ theo Q-397): Mọi nhân viên có ca lập yêu cầu đổi ca, nghỉ đột xuất cho chính mình; Trưởng tầng duyệt và lập thay yêu cầu nghỉ cho nhân viên tầng mình. Với ca toàn viện, Quản lý viện duyệt và lập thay; đây là ngoại lệ thứ hai của Q-15 so với dòng "Yêu cầu đổi ca" của Phụ lục 27 (Quản lý viện "X"). Người lập yêu cầu đổi ca chỉ thấy ngày, giờ, mẫu ca của các ca đổi được của người nhận. Lý do nghỉ, lý do đổi ca chỉ người lập, các bên, người duyệt và Quản lý viện xem; số giờ làm của người khác chỉ người nhận cảnh báo thiếu phủ và Quản lý viện xem. Người nhận cảnh báo thiếu phủ gồm Trưởng tầng được giao của tầng, là người nhận cố định (Q-178); vì vậy Trưởng tầng được giao xem được số giờ làm của nhân viên có phân công tại tầng trong báo cáo nhân sự (18.6); Người phụ trách ca không phải trưởng tầng thì không.

- Dashboard, báo cáo: nhóm chỉ tiêu theo vai trò và phạm vi theo 18.7. Chú thích ¹¹ của dòng "Dashboard, báo cáo" (Phụ lục 27): giới hạn trường chỉ áp cho Hành chính; Bác sĩ không có giới hạn trường riêng. Trạng thái 5.5 (kể cả Điều trị tại bệnh viện) là trạng thái lưu trú, Hành chính xem được; lý do, chẩn đoán thì không. Hành chính xem số liệu sự cố chỉ với loại sự cố mang dấu "không thuộc sức khỏe" trên danh mục loại sự cố (mặc định đồ gửi thất lạc, đồ gửi hư hỏng, cơ sở vật chất; dấu do Quản lý viện đặt), không xem mô tả, diễn biến (Q-202). Chỉ Quản lý viện xuất được danh sách có định danh người cao tuổi, kèm mục đích (Q-193, Q-198).

- Điều dưỡng có mọi quyền T của Nhân viên chăm sóc (2.4), gồm: điểm danh bán trú đến/về (UC-28), hoạt động và chuyến đi, kể cả làm Trưởng đoàn (UC-29, UC-30), quy trình đón theo lệnh điểm danh về bán trú (UC-58), xác nhận phục vụ suất đặc biệt (UC-77). Chiều ngược lại không áp dụng. Điều dưỡng cũng được làm người phụ trách buổi và có mọi lệnh của Nhân viên chăm sóc trên chuyến đi; giới hạn "chỉ có lệnh Báo thiếu người" chỉ áp cho người đi cùng không có vai trò Trưởng tầng, Nhân viên chăm sóc hoặc Điều dưỡng (8.8, 8.9, Q-214).

- Kế toán: ghi thu tiền cọc (từ khi hợp đồng Chờ ký, Q-225), tiền nộp (tiền mặt, chuyển khoản); lập hoàn tiền, điều chỉnh (chỉ có hiệu lực khi Quản lý viện duyệt); phát hành phiếu báo phí; xác nhận quyết toán khi kết thúc lưu trú; xuất file kế toán, sao kê, báo cáo thu chi (Q-385). Kế toán xem được hồ sơ người cao tuổi ở mức định danh, hợp đồng, bảng chi phí, số dư; giới hạn trường như Hành chính (không xem sức khỏe; khoản thuốc chỉ thấy mã vật phẩm, Q-133). Hành chính xem số dư, không lập giao dịch. Người thân có quyền xem chi phí xem số dư và giao dịch.

- Khai báo tạm trú do Hành chính thực hiện; Quản lý viện xem. Nguyện vọng cuối đời do Bác sĩ, Điều dưỡng ghi nhận (Q-217); Hành chính chỉ thấy "đã có / chưa có", trừ bản Nháp tự khai do chính mình lập khi người cao tuổi còn Đang tiếp nhận (Q-412, BR-M01-18); nội dung nguyện vọng là thông tin sức khỏe (người thân xem theo bản đồng ý). Dấu nguy kịch do Bác sĩ ghi, gỡ; Điều dưỡng ghi dấu tạm Q-218. Việc xác nhận lại nguyện vọng do Bác sĩ, Điều dưỡng thực hiện.

- Tài sản theo bộ phận (13.1a): Phụ trách bộ phận quản lý tài sản của bộ phận mình (ghi tăng, đưa vào sử dụng, báo hỏng, bảo trì, chuyển vị trí, lập yêu cầu thanh lý); Quản lý viện duyệt thanh lý, chuyển tài sản giữa bộ phận, xem toàn viện và cấu hình danh mục bộ phận. Trưởng tầng báo hỏng, đưa vào bảo trì tài sản trong tầng mình và đặt lịch xe. Hành chính đặt lịch xe. Quản lý viện không làm thay lệnh của Phụ trách bộ phận; bộ phận chưa có Phụ trách bộ phận thì lệnh bị chặn. Quản lý viện và Kế toán không được giao nhiệm vụ Phụ trách bộ phận. Yêu cầu mua sắm: Phụ trách bộ phận lập, gửi, ghi đã mua; Quản lý viện duyệt, từ chối, xử lý lệch; Kế toán đối chiếu (15.10). Khi báo hỏng giường đang có người, người báo chọn mức ảnh hưởng; Trưởng tầng (tầng mình) hoặc Quản lý viện gỡ dấu "chờ chuyển người" với lý do "đã sửa tại chỗ". Chỉ Quản lý viện đặt, gỡ trạng thái Tạm ngừng sử dụng của giường.

- Lập công việc của ca (UC-24, Q-306, **sửa 2026-11-23 theo Q-444**): chỉ Trưởng tầng, cho mọi ca của tầng được giao, kể cả lập trước. Người phụ trách ca không lập công việc của ca; Điều dưỡng (kể cả khi phụ trách ca) chỉ tạo công việc phát sinh.

Ma trận chi tiết theo từng use case và vai trò nằm ở Phụ lục 27; danh sách use case ở 26.2; khi hai nơi khác nhau, mục 19.3 này là căn cứ.

Các quy tắc chi tiết của mục này mang mã BR-M02-21 (6.9).

### 19.4. Nhật ký hệ thống

Ghi: người thực hiện; thời gian; hành động; đối tượng; dữ liệu trước; dữ liệu sau; lý do. Lý do là bắt buộc với mọi lệnh nghiệp vụ trên dữ liệu nhóm 2, đính chính, từ chối, hủy và thay đổi tham số (mục 1.5); các thao tác khác ghi lý do nếu có.

Đặc biệt quan trọng với: sức khỏe; thuốc; sự cố; chi phí; đồ gửi; phân quyền; hợp đồng; bàn giao. Đăng nhập thành công và thất bại cũng được ghi nhật ký. Mỗi lần xuất báo cáo được ghi (người xuất, vai trò, thời điểm, báo cáo, bộ lọc, khoảng, phạm vi, số dòng, dấu "có định danh", mục đích khi có định danh), lưu theo CFG-M15-04; lần xem báo cáo, dashboard của nhân viên không ghi nhật ký (NFR-08 chỉ đòi với người thân; cần đối chiếu theo Q-03, 24.4).

Quyền xem nhật ký: Quản lý viện xem toàn bộ; nhân viên xem lịch sử của đối tượng trong phạm vi mình đang được xem, trường không có quyền xem chỉ hiện "đã thay đổi"; người thân không xem nhật ký. Thời hạn lưu giữ theo NFR-07.

Các bản ghi quan trọng như thực hiện thuốc, cấp cứu và chi phí đã chốt phải được bảo vệ khỏi việc sửa/xóa trái phép.

Các quy tắc chi tiết của mục này mang mã BR-M15-11 → BR-M15-13 (19.5).

### 19.5. Quy tắc nghiệp vụ Module 15

- **BR-M15-01:** Quyền hiệu lực của một người dùng = quyền của vai trò ∩ phạm vi dữ liệu được phân công ∩ điều kiện pháp lý còn hiệu lực. Mọi API và màn hình kiểm tra đủ cả ba. Ngoại lệ: ghi nhận sự cố và kích hoạt khẩn cấp được miễn lớp phạm vi dữ liệu; người ghi ngoài phạm vi chỉ thấy thông tin nhận dạng (họ tên, ảnh, phòng/giường), không thấy thông tin sức khỏe, và nhật ký đánh dấu "ngoài phạm vi".
- **BR-M15-02:** Khi phân công thay đổi (chuyển tầng, đổi ca), phạm vi dữ liệu của nhân viên được cập nhật ngay, không cần quản trị cấp lại quyền. Phạm vi theo ca có hiệu lực từ \[2 giờ\] trước đến \[2 giờ\] sau giờ ca (CFG-M15-07), để ghi nhận muộn và lập bàn giao.
- **BR-M15-03:** Các bản ghi thuộc danh sách bảo vệ (liều thuốc đã xác nhận, sự cố khẩn cấp, chi phí đã chốt, bàn giao đã xác nhận, bàn giao đồ gửi) không có thao tác sửa/xóa; chỉ có đính chính hoặc điều chỉnh, được ghi nhật ký.
- **BR-M15-04:** Thay đổi phân quyền và cấu hình tham số (các giá trị trong ngoặc vuông) chỉ do quản lý thực hiện và được ghi nhật ký kèm giá trị trước/sau.
- **BR-M15-05:** Đăng nhập sai \[5\] lần liên tiếp thì khóa tài khoản tạm thời \[15 phút\]; tài khoản người thân không đăng nhập quá \[180 ngày\] chuyển trạng thái Không hoạt động. Ngoài Quản lý viện, Trưởng tầng hoặc Người phụ trách ca được mở khóa sớm tài khoản nhân viên đang khóa tạm, nếu người đó cùng tầng/khu vực và cùng ca, sau khi xác minh trực tiếp và có lý do.
- **BR-M15-06:** Mục danh mục đã Ngừng hiệu lực được người có quyền cấu hình kích hoạt lại; việc kích hoạt lại bị từ chối khi cùng danh mục đã có mục khác đang Hiệu lực trùng tên, người cấu hình đổi tên một trong hai mục trước.
- **BR-M15-07:** Ngày hiệu lực của phiên bản và yêu cầu là ngày lịch, có hiệu lực từ 00:00 của ngày đó. Giá trị tham số mới có hiệu lực ngay từ thời điểm lưu (Q-316).
- **BR-M15-08:** Hủy một yêu cầu còn ở Nháp cũng phải có lý do.
- **BR-M15-09:** Quy tắc chung của yêu cầu phê duyệt: khi tới mốc nhắc CFG-M15-05 mà không còn ai có quyền duyệt loại yêu cầu đó trong phạm vi, hệ thống báo Quản lý viện ngay tại mốc này, không chờ CFG-M15-06; hai mốc tính theo giờ liên tục.
- **BR-M15-10:** Khi nhiều yêu cầu cùng chờ áp dụng bù (Bộ lập lịch gián đoạn), chúng được áp dụng lần lượt theo ngày hiệu lực tăng dần, cùng ngày thì theo thời điểm duyệt; điều kiện áp dụng kiểm tra tại lúc áp dụng bù; kết quả đã sinh trong khoảng chờ không bị sửa mà xử lý bằng khoản điều chỉnh hoặc bản đính chính (DBR-17).
- **BR-M15-11:** Trường "lý do" của một bản ghi nhật ký bị ẩn với người xem khi bản ghi đó có ít nhất một trường mà người xem không được xem giá trị, vì lý do có thể chứa thông tin sức khỏe.
- **BR-M15-12:** Lưu giữ (NFR-07): dữ liệu nhóm 2, nhóm 3 gắn với một hồ sơ người cao tuổi được lưu theo CFG-M15-03 cùng hồ sơ đó; dữ liệu không gắn hồ sơ nào lưu tối thiểu theo CFG-M15-04.
- **BR-M15-13:** Đợt loại bỏ dữ liệu hết hạn bị gián đoạn thì mỗi chuỗi bản ghi hoặc đã được loại bỏ trọn vẹn hoặc còn nguyên; bản nhật ký tóm tắt ghi đúng số lượng đã loại bỏ và không bị loại bỏ.
- **BR-M15-14:** Khi quan hệ giữa người thân và một người cao tuổi chấm dứt (14.1), người cao tuổi đó ra khỏi phạm vi của người thân từ lần xem kế tiếp, không chờ CFG-M01-04; không còn quan hệ Hiệu lực nào thì tài khoản chuyển Đã khóa.
- **BR-M15-15:** Mỗi thiết bị chỉ giữ một phiên đăng nhập tại một thời điểm; tài khoản khác đăng nhập thì phiên trước kết thúc.
- **BR-M15-16:** Quản lý viện tra cứu được quyền và phạm vi của một tài khoản tại một thời điểm trong quá khứ.
- **BR-M15-17:** Thay đổi quyền có hiệu lực ngay, không đặt ngày hiệu lực tương lai; hai người cùng sửa quyền của một vai trò hay tài khoản thì lần lưu sau bị từ chối và phải tải lại.
- **BR-M15-18:** Thu hẹp quyền áp theo thứ tự: quyền tối đa của vai trò (Phụ lục 27), rồi thu hẹp theo vai trò của cơ sở, rồi thu hẹp theo tài khoản; thu hẹp không bao giờ mở rộng quyền.
- **BR-M15-19:** Phạm vi hành nghề của tài khoản đối chiếu theo cùng danh mục nghiệp vụ chuyên môn với hồ sơ nhân viên (13.1).
- **BR-M15-20:** Khi thiết bị kết nối lại, người dùng được báo kết quả đồng bộ của từng bản ghi ngoại tuyến (chấp nhận, chấp nhận kèm nhãn, chờ xem lại, từ chối kèm lý do).
- **BR-M15-21:** Mật khẩu mới (tự đổi hoặc đổi ở lần đăng nhập đầu) phải đạt độ mạnh tối thiểu CFG-M15-09, không đạt thì bị từ chối. Phiên đăng nhập không có thao tác quá CFG-M15-10 của kênh đó thì tự kết thúc (trừ kênh người cao tuổi, BR-M15-24); người dùng đăng nhập lại để dùng tiếp; trạng thái tài khoản không đổi (Q-309).
- **BR-M15-22:** Tài khoản Quản lý viện đầu tiên chỉ được tạo bằng công cụ khởi tạo khi cài đặt, khi hệ thống chưa có tài khoản nào có vai trò Quản lý viện; tài khoản buộc đổi mật khẩu ở lần đăng nhập đầu; nhật ký ghi người thực hiện là "khởi tạo hệ thống" (Q-310).
- **BR-M15-23:** Tài khoản người cao tuổi chuyển Đã khóa khi người cao tuổi kết thúc lưu trú (ngay, không chờ CFG-M01-04), khi chính người cao tuổi yêu cầu, hoặc khi Hành chính, Quản lý viện khóa có lý do (ví dụ người khác dùng hộ). Người thân không khóa được và không xem được việc dùng tài khoản này; người thân đề nghị khóa thì Hành chính lập yêu cầu khóa tài khoản người cao tuổi theo vòng đời yêu cầu phê duyệt chung (6.6), ghi lý do của người thân; tài khoản chỉ khóa khi Quản lý viện duyệt. Tài khoản bị khóa vì lý do khác kết thúc lưu trú được kích hoạt lại khi chính người cao tuổi yêu cầu (Q-368).
- **BR-M15-24:** Mỗi tài khoản người cao tuổi gắn tối đa một thiết bị; gắn máy mới thì máy cũ bị gỡ và phiên trên máy cũ kết thúc. Trên thiết bị đã gắn: nút SOS gửi được mà không cần phiên đăng nhập (BR-M05-27); phiên không tự kết thúc theo thời gian, chỉ kết thúc khi tài khoản Đã khóa, đổi mật khẩu, gỡ thiết bị hoặc người cao tuổi tự đăng xuất; không đăng nhập được tài khoản khác (ngoại lệ của BR-M15-15). Hành chính, Quản lý viện gỡ thiết bị khi người cao tuổi báo mất máy hoặc có lý do. Tài khoản người cao tuổi không chuyển Không hoạt động theo BR-M15-05 (Q-370).
- **BR-M15-25:** Tự đặt lại mật khẩu (19.1, Q-399): chỉ cho tài khoản nhân viên, người thân đang Hoạt động hoặc Khóa tạm và hồ sơ có số điện thoại hợp lệ; mã một lần gửi tới số trong hồ sơ, không tới số người yêu cầu nhập. Hệ thống trả cùng một phản hồi dù tên đăng nhập có tồn tại, có số điện thoại hay không. Mật khẩu mới phải đạt CFG-M15-09. Đặt lại thành công thì kết thúc mọi phiên của tài khoản, đưa bộ đếm đăng nhập sai về 0 (tài khoản Khóa tạm trở về Hoạt động), ghi nhật ký và báo chủ tài khoản; tài khoản có vai trò Quản lý viện thì báo thêm các Quản lý viện khác. Tài khoản Đã khóa, Không hoạt động không mở được bằng cách này (BR-M15-05, BR-M15-23).

## 20. Luồng nghiệp vụ tổng thể

Các bước dạng hình bình hành trong sơ đồ dưới đây là phần hệ thống tự thực hiện theo quy tắc nghiệp vụ (cảnh báo, leo thang, trừ số dư); mọi bước còn lại do người dùng thực hiện, hệ thống chỉ kiểm tra (Q-306, Q-307). Luồng chi tiết theo từng bước nằm ở docs/business/luong-nghiep-vu.md (BF-01 → BF-18).

```mermaid
flowchart TD
    A[Đăng ký] --> B[Đánh giá đầu vào]
    B --> C[Xác định lưu trú + chăm sóc + dịch vụ]
    C --> D[Hợp đồng]
    D --> E[Điều kiện tiếp nhận]
    E --> F[Phân bổ phòng/giường]
    F --> G[Đang lưu trú]
    G --> H[Kế hoạch chăm sóc + phân công]
    H --> I[Lập công việc của ca, chốt suất; lịch thuốc tính từ đơn]
    I --> J[Thực hiện và ghi nhận]
    J --> K{Bất thường?}
    K -- Có --> L[/Cảnh báo, leo thang, sự cố/]
    L --> J
    K -- Không --> M[Hành chính lập chi phí từ sự kiện tính phí]
    J --> N[Người phụ trách ca lập bàn giao]
    N --> H
    M --> O[Kiểm tra, duyệt, chốt]
    O --> P[Gửi người thân / kế toán]
    O --> T[/Trừ số dư, cảnh báo sắp hết tiền/]
    G --> Q[Kết thúc lưu trú]
    Q --> R[Chốt chi phí + hoàn trả đồ gửi]
    R --> S[Đóng hồ sơ]
```

## 21. Các điểm đã xác thực từ khảo sát

Các thông tin khảo sát được sử dụng để validate nghiệp vụ, không biến thành cấu hình bắt buộc của sản phẩm.

| Điểm khảo sát                                   | Được phản ánh tại                |
| ----------------------------------------------- | -------------------------------- |
| Quy mô khoảng 100 người                         | 2.1                              |
| Khoảng 40 nhân viên                             | 13, BR-M09-02                    |
| Có bác sĩ (không khám chữa bệnh, không kê đơn)  | 10.2, 10.4, Q-461                |
| Có trưởng tầng                                  | 13.3                             |
| Có 2 ca làm việc                                | 13.2 (cấu hình tham chiếu)       |
| Bàn giao hiện còn thực hiện bằng giấy           | 13.5, BR-M09-06                  |
| Hồ sơ người cao tuổi còn sử dụng sổ giấy        | Module 01                        |
| Nhân viên có thể phụ trách 3–5 người            | 8.4, BR-M09-02                   |
| Nhân viên có thể hỗ trợ chung cả tầng           | 8.4, BR-M04-13                   |
| Có lịch uống nước định kỳ                       | 8.1, BR-M04-08                   |
| Thuốc có thể do viện cung cấp hoặc gia đình gửi | 11.1, 11.4, BR-M07-10, BR-M07-11 |
| Có hoạt động chung và cá nhân                   | 8.8                              |
| Người thân có thể được phép ở lại chăm sóc      | 14.4, BR-M10-04                  |
| Tạm vắng có chính sách tính phí khác nhau       | 6.7, BR-M02-06                   |
| Có chi phí phát sinh từ bỉm, tã, sữa            | 15.2, BR-M11-01                  |

## 22. Yêu cầu phi chức năng

Các con số dưới đây là mục tiêu cho quy mô 100–300 người cao tuổi.

| Mã     | Nhóm               | Yêu cầu                                                                                                                                                                                                                                                                                                                                                                                                 |
| ------ | ------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| NFR-01 | Quy mô             | Phục vụ tối đa 300 người cao tuổi, 100 nhân viên, 60 người dùng đồng thời trong giờ giao ca, 600 tài khoản người thân, 300 tài khoản người cao tuổi                                                                                                                                                                                                                                                                                   |
| NFR-02 | Hiệu năng          | 95% thao tác ghi nhận trên app nhân viên phản hồi dưới 2 giây; mở checklist ca dưới 3 giây                                                                                                                                                                                                                                                                                                              |
| NFR-03 | Thông báo khẩn cấp | Đến thiết bị của người nhận trong ≤ 10 giây kể từ khi sự cố được tạo                                                                                                                                                                                                                                                                                                                                    |
| NFR-04 | Tác vụ định kỳ     | Tác vụ theo thời gian (chuyển Quá hạn, leo thang, nhắc) cho cả viện hoàn tất trong ≤ 5 phút; chạy lại không gửi trùng thông báo                                                                                                                                                                                                                                                                                                                       |
| NFR-05 | Khả dụng           | 99,5%/tháng; bảo trì có kế hoạch ngoài khung 06:00–08:00 và 17:00–19:00 (giờ giao ca)                                                                                                                                                                                                                                                                                                                   |
| NFR-06 | Sao lưu            | Sao lưu hằng ngày, giữ 30 ngày; mất dữ liệu tối đa 24 giờ (RPO), khôi phục trong 4 giờ (RTO)                                                                                                                                                                                                                                                                                                            |
| NFR-07 | Lưu trữ            | Hồ sơ người cao tuổi, sức khỏe, thuốc, sự cố lưu tối thiểu \[10 năm\] sau khi kết thúc lưu trú (CFG-M15-03); nhật ký hệ thống lưu \[10 năm\] (CFG-M15-04) và không bị loại bỏ trước hồ sơ liên quan (Q-04). Chỉ Bộ lập lịch được loại bỏ dữ liệu hết hạn; bản ghi còn được bản ghi chưa hết hạn tham chiếu được giữ tới khi cả chuỗi hết hạn; mỗi đợt loại bỏ ghi một bản nhật ký tóm tắt |
| NFR-08 | Bảo mật            | HTTPS cho mọi kết nối; mật khẩu băm; dữ liệu sức khỏe chỉ trả về theo phân quyền 3 lớp (BR-M15-01); mọi lần xem hồ sơ sức khỏe bởi người thân được ghi nhật ký                                                                                                                                                                                                                                          |
| NFR-09 | Thời gian          | Múi giờ Asia/Ho_Chi_Minh cho mọi quy tắc theo giờ; thời gian lấy từ đồng hồ máy chủ, không từ thiết bị (trừ bản ghi ngoại tuyến, 8.6)                                                                                                                                                                                                                                                                   |
| NFR-10 | Thiết bị           | Mọi chức năng có trên web cho máy tính; app nhân viên dùng tốt trên điện thoại và máy tính bảng (một tay, nút lớn); cổng người thân có hai kênh cùng chức năng: web trên trình duyệt điện thoại và app người thân (Q-305); app nhân viên và app người thân là một ứng dụng di động, chức năng theo loại tài khoản (Q-346)                                                                                                                                                                                                                                                 |
| NFR-11 | Ngôn ngữ           | Giao diện tiếng Việt; định dạng ngày dd/MM/yyyy, tiền VND                                                                                                                                                                                                                                                                                                                                               |
| NFR-12 | Khả năng cấu hình  | Mọi tham số ở Phụ lục 25 thay đổi được không cần triển khai lại                                                                                                                                                                                                                                                                                                                                         |
| NFR-13 | Khả năng kiểm thử  | Mọi quy tắc theo thời gian kiểm thử được bằng đồng hồ giả lập                                                                                                                                                                                                                                                                                                                                           |

## 23. Tích hợp với hệ thống bên ngoài

| Hệ thống         | Hướng    | Nội dung                                                                                                                                                                                                                                                                                                                                                                                                | Hình thức (giai đoạn đầu)                                                                                                                                        |
| ---------------- | -------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Kế toán (phần mềm kế toán bên ngoài; file do vai trò Kế toán xuất, Q-212) | Xuất     | Bảng chi phí đã chốt theo kỳ: mã người cao tuổi, họ tên, kỳ, loại chi phí, mô tả, số lượng, đơn giá, thành tiền, mã tham chiếu nguồn, khoản điều chỉnh. Thêm ngày phát sinh, đơn vị, dấu "thuộc gói", loại điều chỉnh, kỳ gốc; mô tả khoản thuốc là mã vật phẩm (Q-133); dòng tổng kiểm soát; đánh dấu bảng "xuất lần đầu" / "đã xuất trước đó" | File Excel/CSV tải về sau khi **bảng chi phí** được chốt (Q-131), theo phạm vi "toàn bộ bảng đã chốt của kỳ" hoặc "chỉ bảng chưa từng xuất"; API ở giai đoạn sau |
| Nhà cung cấp SMS | Gửi      | Thông báo mức trung bình và khẩn cấp cho nhân viên và người thân. Tin nhắn Trung bình cho nhân viên chỉ gửi khi đang trong ca, hoặc trong giờ hành chính CFG-M13-06 với vai trò không xếp ca; gộp theo CFG-M13-03                                                                                                                                                            | Qua cổng nhà cung cấp cấu hình được (chưa chọn)                                                                                                                  |
| Gọi điện         | Gửi      | Nhắc gọi khi thông báo khẩn cấp chưa được xác nhận (BR-M13-02). Người gọi: Người phụ trách ca → Trưởng tầng → Quản lý viện                                                                                                                                                                                                                                                          | Hệ thống nhắc người gọi; người gọi ghi kết quả (Q-307); không tự gọi ở giai đoạn đầu          |
| Ngân hàng | Không tích hợp | Mã QR nộp tiền theo chuẩn VietQR có mã nộp tiền trong nội dung (15.9) | Kế toán ghi nhận khoản chuyển khoản bằng tay; đối soát sao kê làm ở phần mềm kế toán (Q-385) |
| Cơ quan công an (cư trú) | Không tích hợp | Đăng ký tạm trú, thông báo lưu trú, khai báo xóa tạm trú (6.10) | Hành chính khai báo trên Cổng dịch vụ công hoặc trực tiếp, rồi ghi kết quả vào hệ thống |
| Camera           | Tùy chọn | Không thuộc nghiệp vụ lõi (14.6)                                                                                                                                                                                                                                                                                                                                                                        | Ngoài phạm vi giai đoạn đầu                                                                                                                                      |

## 24. Các quyết định

### 24.1. Quyết định còn mở

Khi phát sinh điểm chưa chốt, ghi vào mục này một bảng gồm các cột Mã, Vấn đề, Mặc định đề xuất, Người quyết định, Feature ảnh hưởng. Spec dùng một quyết định ở bảng này thì ghi "theo mặc định Q-xx" và viết yêu cầu, tiêu chí kiểm thử theo giá trị Mặc định; nhãn `[NEEDS CLARIFICATION]` (Q-xx) chỉ dùng khi quyết định chưa có Mặc định (Q-204).

Hiện không có quyết định còn mở (Q-355, Q-367 chốt 2026-10-19, chuyển sang 24.2).

### 24.2. Quyết định đã chốt

**Bổ sung2026-11-05,008T041b:** chủ dự án chốt làm ghi vắng ca trên app trực tuyến trước như13.2; chưa mở đồng bộ ngoại tuyến cho lệnh này hoặc chốt mốc hiệu lực khi đồng bộ muộn.

**Bổ sung ngày 2026-11-05, xác nhận bàn giao (008, mục 13.5):** chủ dự án chốt người xác nhận bắt buộc thuộc đúng ca sau trong lịch đã xếp; Trưởng tầng cũng phải đáp ứng điều kiện này. Bỏ ngoại lệ Trưởng tầng xác nhận khi không có ca sau hoặc không có tên trong ca sau. *(Sửa 2026-11-22, Q-441: Trưởng tầng của phạm vi xác nhận thay khi Người phụ trách ca sau vắng ca hoặc chưa xác nhận.)* Có tên trong ca không tự cấp quyền xác nhận cho mọi nhân viên; vẫn kiểm nhiệm vụ, vai trò, phạm vi và điều kiện thời gian hiện có. Quyết định về quyền xác nhận này tách biệt với mốc nhận việc tồn bên dưới và chưa chốt đủ vòng đời hai cờ checklist bàn giao.

**Bổ sung tiếp ngày 2026-11-05, mốc nhận việc tồn (005/008, mục 13.5):** chủ dự án chốt kiểm điều kiện người nhận theo thời điểm máy chủ xử lý lệnh nhận việc tồn, không theo giờ dự kiến cũ. Ca/phân công/phạm vi/vai trò/chứng chỉ phải hợp lệ tại mốc nhận thực tế; ca sau lấy từ lịch đã xếp. Giữ nguyên giờ dự kiến, trạng thái và lịch sử công việc, ghi thêm lịch sử nhận. Không đổi quy tắc giao/phân lại công việc thông thường. C/005 cài lệnh và allowedCommands; E/008 cung cấp dữ liệu ca/phân công/chứng chỉ. Không coi việc chốt quy tắc là bằng chứng mã 005 đã cài hoặc nguồn 008 đã được nghiệm thu.

**Bổ sung tiếp ngày 2026-11-05, vòng đời hai mục checklist (005/008, mục 13.5):** chủ dự án đồng ý vòng đời mục lập/nhận bàn giao như mô tả ở13.5. Chỉ hiển thị việc còn cần làm cho đúng người có trách nhiệm và quyền tại thời điểm hiện tại; gửi ý kiến làm tắt việc nhận cho tới khi gửi lại. Không tự sinh bản ghi. Không còn chờ quyết định hai cờ `receiveAtStart`/`prepareAtEnd`; E/008 cài nguồn và C/005 nghiệm thu consumer theo hợp đồng hiện có.

Các quyết định dưới đây đã được chốt và phản ánh vào các mục tương ứng của tài liệu này, Phụ lục 25 → 28 và docs/business/luong-nghiep-vu.md. Cột "Phản ánh tại" là nơi quy tắc được viết; cột "Spec" là feature liên quan. Một số quyết định do chủ dự án chốt trên đề xuất của nhóm phân tích, chưa có xác nhận của người vận hành hay người có chuyên môn; các điểm này được liệt kê ở 24.4 để đối chiếu trước khi triển khai. Khi kết quả đối chiếu khác, mở mã Q mới.

| Mã    | Vấn đề                                                                                                   | Quyết định                                                                                                                                                                                                                                 | Phản ánh tại                                               | Spec     |
| ----- | -------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------- | -------- |
| Q-01 | Ghi nhận khi mất kết nối (8.6) | Cho phép ghi tạm, đồng bộ sau; khẩn cấp bắt buộc trực tuyến. Quyền kiểm tra theo thời điểm ghi trên thiết bị; bản ghi ngoại tuyến quá \[24 giờ\] (CFG-M15-08) hoặc có thời điểm thiết bị bất hợp lý chuyển "chờ xem lại" cho trưởng tầng | 8.6, Phụ lục 25 | 002, 005, 006, 007, 012 |
| Q-02 | Ngưỡng quy đổi thang điểm (5.3) | Không còn áp dụng, thay bằng Q-280 | — | — |
| Q-03 | Căn cứ pháp lý và mẫu bản đồng ý chia sẻ dữ liệu (5.1) | Theo Luật Bảo vệ dữ liệu cá nhân số 91/2025/QH15 và Nghị định 356/2025/NĐ-CP, thay Nghị định 13/2023/NĐ-CP từ 01/01/2026; mẫu bản đồng ý do viện ban hành, hệ thống không phụ thuộc mẫu cụ thể. Không bổ sung nhật ký lần nhân viên xem dữ liệu sức khỏe ở giai đoạn này | 5.1, 19.4 | 001, 002, 012, 016 |
| Q-04  | Thời hạn lưu trữ hồ sơ và nhật ký                                                                        | Hồ sơ \[10 năm\] sau kết thúc lưu trú (CFG-M15-03); nhật ký \[10 năm\] (CFG-M15-04), không bị loại bỏ trước hồ sơ liên quan                                                                                                                | NFR-07, 19.4                                               | 000      |
| Q-05 | Định dạng xuất cho kế toán (23) | Excel/CSV theo cột ở mục 23, thêm các cột của spec 010 FR-039 | 23 | 010 |
| Q-06 | Nhà cung cấp SMS | Dùng kênh tin nhắn cho tự đặt lại mật khẩu của nhân viên, người thân (Q-399) và cho thông báo ngoài ứng dụng; nhà cung cấp là eSMS, gửi tin chăm sóc khách hàng có brandname (sửa 2026-11-03; chốt nhà cung cấp 2026-11-09). Chưa cấu hình nhà cung cấp thì chỉ thông báo trong ứng dụng và chưa có tự đặt lại mật khẩu | 17, 19.1, 23 | 009, 002 |
| Q-07 | Ai có quyền Duyệt kế hoạch chăm sóc (2.4) | Bác sĩ; cơ sở được gán thêm cho điều dưỡng (Q-15) | 2.4, 8.1 | 005 |
| Q-08 | Bảng chính sách phí khi vắng (6.7) | *(Bỏ theo Q-395)* Bảng ví dụ 6.7 là giá trị khởi tạo; bảng là dữ liệu cấu hình của viện. Trường hợp chưa có dòng chính sách xử lý bằng dấu "không có dòng chính sách" và quyết định của Quản lý viện | 6.7 | 004, 010 |
| Q-09 | Mẫu xoay ca thực tế (13.2) | *(Bỏ theo Q-397)* Cấu hình tham chiếu 2 ca ngày/đêm; mọi chu kỳ đều cấu hình được | 13.2 | 008, 015 |
| Q-10  | Người lập yêu cầu có quyền duyệt có được tự duyệt không                                                  | Được, bắt buộc lý do, nhật ký đánh dấu "tự duyệt"                                                                                                                                                                                          | 6.6                                                        | 000      |
| Q-11  | Yêu cầu đã duyệt nhưng tới ngày hiệu lực không còn áp dụng được                                          | Trạng thái kết thúc "Áp dụng không thành", không tạo tác động, báo người duyệt và người yêu cầu                                                                                                                                            | 6.6                                                        | 000      |
| Q-12  | Người từng lưu trú quay lại                                                                              | Tạo hồ sơ mới liên kết hồ sơ cũ; CCCD chỉ duy nhất trong các hồ sơ chưa ở trạng thái cuối                                                                                                                                                  | 5.1                                                        | 001      |
| Q-13 | Bác sĩ có được bỏ hoặc thêm cờ nguy cơ khi chấp nhận đánh giá | Không còn áp dụng, thay bằng Q-281 | — | — |
| Q-14  | Phạm vi dữ liệu theo ca ngoài giờ ca                                                                     | Giờ ca ± \[2 giờ\] (CFG-M15-07)                                                                                                                                                                                                            | BR-M15-02                                                  | 002      |
| Q-15  | Quản lý viện điều chỉnh quyền khác Permission Matrix                                                     | Chỉ thu hẹp; ngoại lệ duy nhất được thêm là quyền Duyệt kế hoạch chăm sóc cho điều dưỡng. Ngoại lệ thứ hai: Quản lý viện duyệt và lập thay yêu cầu đổi ca, nghỉ đột xuất của ca toàn viện                   | 19.2, 19.3                                                 | 002, 015 |
| Q-16  | Ai quản lý tài khoản người thân                                                                          | Hành chính (và Quản lý viện) tạo, kích hoạt lại, cấp lại mật khẩu, sau khi xác minh danh tính                                                                                                                                              | 19.1                                                       | 002      |
| Q-17  | Chuyển người trong/ra khỏi phòng cách ly                                                                 | Chặn; ngoại lệ duy nhất là chuyển theo chỉ định bác sĩ vì kiểm soát lây nhiễm                                                                                                                                                              | BR-M03-01                                                  | 003      |
| Q-18  | Phân bổ giường khi giữ giường cho người vắng                                                             | Bản ghi phân bổ giữ nguyên; giường Đang giữ chỗ, trở về thì Đang sử dụng lại                                                                                                                                                               | 7.2                                                        | 003      |
| Q-19  | Đổi mức chăm sóc khi phòng hiện tại không cho phép mức mới                                               | Không chặn; cảnh báo trên yêu cầu và nhắc chuyển giường theo \[1 ngày\] (CFG-M03-02)                                                                                                                                                       | BR-M01-03                                                  | 003      |
| Q-20  | Hợp đồng qua ngày kết thúc mà chưa có quyết định                                                         | Vẫn Hiệu lực, gắn dấu "quá hạn hợp đồng", phí theo điều khoản cũ; quá \[7 ngày\] (CFG-M02-10) báo Quản lý viện                                                                                                                             | BR-M02-05                                                  | 004      |
| Q-21  | Thứ tự chốt chi phí và Kết thúc lưu trú                                                                  | Chốt kỳ cuối trước lệnh, hai bước; từ khi lập hồ sơ kết thúc, sự kiện sau ngày kết thúc dự kiến không còn là sự kiện tính phí (Q-306)                                                                                                                                                             | 5.6, 6.8, BR-M11-08                                        | 004      |
| Q-22  | Mốc bắt đầu tính phí lưu trú                                                                             | Nội trú tính từ ngày bắt đầu hợp đồng; tiếp nhận không sớm hơn ngày đó                                                                                                                                                                     | 5.6, 6.3                                                   | 004      |
| Q-23  | Hợp đồng có giá riêng hoặc ghi đè chính sách vắng                                                        | Quản lý viện duyệt điều khoản khác chuẩn trước khi gửi ký                                                                                                                                                                                  | 6.3                                                        | 004      |
| Q-24  | Tạm vắng chuyển sang nằm viện                                                                            | Đếm lại ngày vắng từ 1 theo dòng "Bệnh viện"; giường giữ liên tục                                                                                                                                                                          | 6.7                                                        | 004      |
| Q-25  | Bảng giá mới có áp cho hợp đồng đang hiệu lực không                                                      | Không; hợp đồng giữ đơn giá lúc ký, đổi giá qua phụ lục; khoản ngoài hợp đồng theo giá tại ngày phát sinh                                                                                                                                  | 6.3, BR-M11-02                                             | 004      |
| Q-26  | Qua ngày kết thúc dự kiến mà chưa kết thúc được lưu trú                                                  | Gắn dấu "quá ngày dự kiến", Hành chính lập được chi phí cho sự kiện sau ngày đó (Q-306, Q-307), bắt đặt ngày kết thúc mới                                                                                                                                                                     | 6.8                                                        | 004      |
| Q-27  | Hủy tiếp nhận sau ngày bắt đầu hợp đồng                                                                  | Giữ phí tới hết ngày hủy; miễn giảm chỉ qua khoản điều chỉnh có duyệt                                                                                                                                                                      | 6.3                                                        | 004      |
| Q-28  | Hợp đồng nội trú khi chưa có giường                                                                      | Chỉ ghi nhận đã ký khi có phân bổ giường bắt đầu không muộn hơn ngày bắt đầu hợp đồng                                                                                                                                                      | 6.3                                                        | 004      |
| Q-29  | Hồ sơ chờ Từ chối hoặc Hủy chờ                                                                           | Kéo theo Hủy tiếp nhận hồ sơ người cao tuổi trong cùng một lần                                                                                                                                                                             | 6.2                                                        | 004      |
| Q-30  | Mục tiêu lượng nước mỗi ngày lấy từ đâu; áp thế nào khi có mặt một phần ngày                             | Mục tiêu ml/ngày của mục kế hoạch "hỗ trợ uống nước" đang hiệu lực; bán trú và người vắng một phần ngày tính theo tỷ lệ giờ có mặt; không có mục tiêu thì không kiểm tra                                                                   | 8.1                                                        | 005      |
| Q-31  | Công việc Thường quá hạn: khi nào báo người phụ trách ca                                                 | Sau CFG-M04-12 (mặc định \[30 phút\]) kể từ lúc Quá hạn                                                                                                                                                                                    | 8.7, Phụ lục 25                                            | 005      |
| Q-32  | Công việc Quá hạn qua nhiều ca có tự đóng không                                                          | Chỉ công việc Thường: tự Không thực hiện khi bàn giao đầu tiên chứa nó được ca sau xác nhận; Quan trọng, Bắt buộc không tự đóng                                                                                                            | 8.7                                                        | 005      |
| Q-33  | Bác sĩ có xem kết quả ghi nhận chăm sóc không                                           | Chỉ xem: Bác sĩ xem mọi kết quả, gồm ăn uống, lượng nước                                                                                                                                                               | 19.3, Phụ lục 27 (chú thích ²²)             | 005      |
| Q-34  | Kế hoạch duyệt với ngày hiệu lực hôm nay có áp dụng ngay không                                           | Không; hiệu lực sớm nhất là hôm sau; việc gấp dùng công việc phát sinh                                                                                                                                                                     | 8.1                                                        | 005      |
| Q-35  | Người phụ trách ca được ghi nhận thay công việc nào                                                      | Chỉ công việc Quá hạn trong tầng và thời gian ca; hủy công việc Chưa đến hạn chỉ do Trưởng tầng                                                                                                                                            | 8.3                                                        | 005      |
| Q-36  | Công việc phát sinh tự tạo để ghi việc vừa làm                                                           | Lệnh "Ghi nhận phát sinh": tạo và ghi kết quả trong một lệnh, vào thẳng Hoàn thành                                                                                                                                                         | 8.3                                                        | 005      |
| Q-37  | Trạng thái Quá hạn để tự đóng công việc Thường xét lúc nào                                               | Lúc ca sau xác nhận bàn giao; phải vừa có trong bàn giao vừa đang Quá hạn                                                                                                                                                                  | 8.7                                                        | 005      |
| Q-38  | Người cao tuổi chuyển trạng thái cuối: công việc đến hạn/quá hạn có tự đóng không                        | Có, chỉ với Kết thúc lưu trú, Qua đời, Hủy tiếp nhận; vắng tạm thời vẫn đóng tay                                                                                                                                                           | 8.7                                                        | 005      |
| Q-39  | Có đưa lưu mẫu thức ăn vào hệ thống không                                                                | Có, bản ghi đơn giản mỗi bữa; chưa có bản ghi thì phiếu không chuyển Đã giao                                                                                                                                                               | 12.5, BR-M08-15                                            | 011      |
| Q-40  | Giường Chờ sẵn sàng có được phân bổ trước cho người mới không                                             | Chỉ tạo phân bổ tương lai bắt đầu không sớm hơn hạn xác nhận sẵn sàng (CFG-M03-04); BR-M02-01 chỉ kích hoạt khi giường về Trống; tới giờ bắt đầu mà chưa về Trống thì phân bổ chưa bắt đầu, báo trưởng tầng và hành chính                 | 7.2                                                        | 003      |
| Q-41 | Vệ sinh trả giường bị hủy hoặc Không thực hiện | Không còn áp dụng, thay bằng Q-282 | — | — |
| Q-42  | Phân bổ đặt trước cho người Đang tiếp nhận bắt đầu khi nào                                               | Khi lệnh Hoàn tất tiếp nhận được thực hiện; trước đó giường vẫn bị giữ                                                                                                                                                                     | 7.3                                                        | 003      |
| Q-43  | Nhập bù phân bổ giường có thời điểm bắt đầu trong quá khứ                                                | Hành chính, Trưởng tầng nhập trực tiếp nếu lùi không quá CFG-M03-07 (mặc định \[24 giờ\]); xa hơn cần Quản lý viện duyệt; chặn khi chồng khoảng vắng                                                                                       | 7.3, Phụ lục 25                                            | 003      |
| Q-44  | Chuyển giường gấp vì y tế/an toàn sang phòng khác giá                                                    | Chuyển ngay; Hành chính lập yêu cầu thay đổi lưu trú (Q-306), đơn giá mới từ ngày chuyển nếu được duyệt; bị từ chối thì giữ giá cũ và nhắc chuyển về phòng cùng giá                                                                              | 7.4                                                        | 003      |
| Q-45  | Số khu nghỉ bán trú                                                                                      | Một khu cho toàn viện, sức chứa mỗi buổi CFG-M03-01                                                                                                                                                                                        | 3.3                                                        | 003      |
| Q-46  | Người tạm vắng trở về đúng lúc phòng đang cách ly                                                        | Vẫn ghi nhận trở về, cảnh báo và báo bác sĩ, trưởng tầng; ở lại giường cũ chỉ khi bác sĩ xác nhận                                                                                                                                          | 7.4                                                        | 003      |
| Q-47  | Lịch đến bán trú không trùng khít buổi                                                                   | Mỗi buổi có khung giờ cấu hình; chiếm chỗ ở mọi buổi giao với khoảng đến–về                                                                                                                                                                | 3.3                                                        | 003      |
| Q-48  | Việc tự động chạy trễ ghi giờ nào                                                                        | Giờ thực tế chạy, kèm giờ dự kiến; trễ quá CFG-M03-08 (mặc định \[30 phút\]) thì báo Quản lý viện                                                                                                                                          | 7.4, Phụ lục 25                                            | 003      |
| Q-49 | Mức quan trọng của công việc vệ sinh | Không còn áp dụng, thay bằng Q-282 | — | — |
| Q-50  | Hoàn tất tiếp nhận khi giường đặt trước còn Chờ sẵn sàng                                                  | Chặn, trừ khi chuyển phân bổ sang giường Trống khác ngay trong lệnh                                                                                                                                                                        | 7.3                                                        | 003      |
| Q-51  | Giường hỏng đã được đặt trước                                                                            | Cho đưa vào bảo trì; phân bổ tương lai Đã hủy, báo hành chính và trưởng tầng; chuyển giường theo lịch thành Áp dụng không thành                                                                                                            | 7.5                                                        | 003      |
| Q-52  | Ai là người yêu cầu của yêu cầu thay đổi lưu trú tự tạo khi chuyển giường gấp                            | Hành chính (Q-306); trưởng tầng chỉ nhận kết quả                                                                                                                                                                                | 7.4                                                        | 003      |
| Q-53 | Người vừa rời giường bị đưa vào danh sách nghi nhiễm khi giường đang chờ vệ sinh | Không còn áp dụng, thay bằng Q-282 | — | — |
| Q-54  | Ai ghi nhận liều Mang theo                                                                               | Chỉ Điều dưỡng; không có điều dưỡng đi cùng thì Điều dưỡng phụ trách ghi sau theo báo lại, gắn căn cứ "ghi theo báo lại"                                                                                                                   | 11.3                                                       | 006      |
| Q-55  | Ai xác nhận phiếu đối chiếu thuốc                                                                        | Bác sĩ hoặc Điều dưỡng lập, một Bác sĩ hoặc Điều dưỡng khác xác nhận; phiếu có đơn nội bộ chỉ Bác sĩ có quyền kê đơn xác nhận. *(Sửa bởi Q-461: không áp quy tắc hai người; phiếu Điều dưỡng lập do Bác sĩ xác nhận, Bác sĩ lập thì tự xác nhận)*                                                                                                              | 11.5                                                       | 006      |
| Q-56  | Giới hạn số lần PRN tính theo gì                                                                         | 24 giờ trượt                                                                                                                                                                                                                               | 11.2                                                       | 006      |
| Q-57  | Phiếu đối chiếu cho người mới tiếp nhận                                                                  | Lập và xác nhận khi còn Đang tiếp nhận; đơn có hiệu lực tại lệnh Hoàn tất tiếp nhận                                                                                                                                                        | 11.5                                                       | 006      |
| Q-58  | Thuốc giao mang theo tính số lượng, chi phí lúc nào                                                      | *(Sửa theo Q-393)* Lúc giao: với thuốc viện, lần giao là sự kiện tính phí (Q-306); thuốc gia đình gửi không trừ số lượng; khi về ghi Nhận lại, giảm số tính phí                                                                                                                                    | 11.3                                                       | 006      |
| Q-59  | Người thân không có bản đồng ý xem được gì về thuốc                                                      | Thuốc gia đình gửi và thông báo sắp hết/hết hạn không cần bản đồng ý; phiếu đối chiếu cần bản đồng ý                                                                                                                                       | 11.4                                                       | 006      |
| Q-60  | Trở về sớm, liều Mang theo chưa tới giờ                                                                  | Liều thôi thuộc lần giao; ghi Nhận lại; liều dùng ở viện trừ số lượng, tính phí bình thường                                                                                                                                                | 11.3                                                       | 006      |
| Q-61  | Người cao tuổi không có điều dưỡng được phân công trong ca                                               | Liều thành "liều chung của tầng"; mọi điều dưỡng có ca tại tầng xác nhận được                                                                                                                                                              | 11.3                                                       | 006      |
| Q-62  | Mất kết nối khi phát thuốc kiểm soát đặc biệt                                                            | Vẫn cho dùng, ghi ngay khi có kết nối với nhãn "ghi sau mất kết nối", luôn chờ xem lại                                                                                                                                                     | 11.3                                                       | 006      |
| Q-63 | Kiểm soát pháp lý riêng cho thuốc gây nghiện, hướng thần (11.6) | Không bổ sung người chứng kiến hay đếm số lượng còn; giữ xác nhận trực tuyến và xem lại khi mất kết nối | 11.6 | 006 |
| Q-64  | Qua đời hoặc kết thúc lưu trú khi lần giao thuốc còn chờ nhận lại                                        | Như thuốc gia đình gửi: chặn Kết thúc lưu trú (trừ ngoại lệ), là mục của danh sách việc sau qua đời                                                                                                                                        | 11.3                                                       | 006      |
| Q-65  | Dùng viên đã giao mang theo cho liều ở viện                                                              | Chỉ sau khi ghi Nhận lại vào lô                                                                                                                                                                                                            | 11.3                                                       | 006      |
| Q-66  | Ai xem lại bản ghi thuốc kiểm soát "ghi sau mất kết nối"                                                 | Điều dưỡng khác người ghi (ưu tiên Người phụ trách ca); Trưởng tầng chỉ được thông báo                                                                                                                                                     | 11.3                                                       | 006      |
| Q-67  | Cảnh báo Khẩn cấp có tự tạo sự cố khẩn cấp không                                                         | Không; báo đồng thời các vai trò; người tiếp nhận chọn "Kích hoạt khẩn cấp từ cảnh báo"                                                                                                                                                    | 9.4                                                        | 007      |
| Q-68  | Ai quản lý danh sách tiếp xúc                                                                            | Điều dưỡng (trong phạm vi) và Bác sĩ; Quản lý viện chỉ xem                                                                                                                                                                                 | 9.6, Phụ lục 27 (dòng "Danh sách tiếp xúc") | 007      |
| Q-69  | "Khu" khi khoanh vùng lây nhiễm là gì                                                                    | Một hoặc nhiều tầng, hoặc cả một khu vực; phòng riêng dùng cách ly phòng                                                                                                                                                                   | 9.6                                                        | 007      |
| Q-70  | Sự cố ngã có bắt buộc mức Khẩn cấp không                                                                 | Mặc định Khẩn cấp, được hạ kèm lý do; tác động BR-M05-07 áp mọi mức                                                                                                                                                                        | 9.3                                                        | 007      |
| Q-71  | Quản lý viện với cảnh báo leo thang và sự cố                                                             | Tiếp nhận ở Leo thang cấp 2 rồi giao người phụ trách; ghi sự cố, kích hoạt khẩn cấp, giao người xử lý sự cố (Q-339); không xử lý, không đóng                                                                                                                               | 9.4, Phụ lục 27 (chú thích ²³)              | 007      |
| Q-72  | Nội dung thông báo cho người ngoài nhóm chăm sóc chưa có bản đồng ý                                      | Chỉ thông tin tối thiểu ("có tình huống khẩn cấp…", "có thể đã tiếp xúc…"), không nêu tình trạng sức khỏe                                                                                                                                  | 9.5                                                        | 007      |
| Q-73  | Sự cố bị hủy hoặc đổi loại                                                                               | Hủy thành Đã hủy; tác động không tự thu hồi mà gửi danh sách để đóng; đổi loại tạo tác động loại mới                                                                                                                                       | 9.4                                                        | 007      |
| Q-74  | Khẩn cấp khi không có Bác sĩ trực                                                                        | Mọi Bác sĩ đang hoạt động nhận song song; gắn dấu và báo Quản lý viện                                                                                                                                                                      | 9.5                                                        | 007      |
| Q-75  | Công việc đo Bắt buộc bị bỏ sinh mấy cảnh báo                                                            | Một, gộp theo khóa "bỏ lỡ lần đo theo lịch"; mức cao nhất của các nguồn                                                                                                                                                                    | BR-M05-02                                                  | 007      |
| Q-76  | Nguồn của cảnh báo đã Chuyển sự cố được xử lý                                                            | Thêm diễn biến "nguồn đã được xử lý" vào sự cố và báo người xử lý; sự cố không tự đóng                                                                                                                                                     | 9.4                                                        | 007      |
| Q-77  | Ranh giới 008/015 về lịch ca (UC-50)                                                                     | *(Sửa theo Q-397: 015 chỉ còn đổi ca, nghỉ đột xuất)* 008: lập tay, công bố, vắng ca, bổ sung nhân viên, chuyển người phụ trách ca, hủy ca; 015: sinh từ mẫu xoay ca, đổi ca, nghỉ đột xuất, phủ tối thiểu                                                                                       | 13.2                                                       | 008      |
| Q-78  | Trách nhiệm cảnh báo, sự cố khi ca sau chưa xác nhận bàn giao                                            | Từ giờ bắt đầu ca sau, Người phụ trách ca sau (không có thì Trưởng tầng) tạm nhận; chuyển chính thức khi xác nhận                                                                                                                          | 2.4, BR-M05-05, BR-M09-08                                  | 008      |
| Q-79  | Công thức tỷ lệ phục vụ                                                                                  | Tính Điều dưỡng và Nhân viên chăm sóc; ngưỡng là trọng số tối đa trên mỗi nhân viên, theo mẫu ca                                                                                                                                           | BR-M09-02, CFG-M09-01                                      | 008      |
| Q-80  | Người phụ trách ca có được ghi nhận vắng ca không                                                        | Được, với ca mình phụ trách, trong thời gian phạm vi ca                                                                                                                                                                                    | 2.4, 13.2                                                  | 008      |
| Q-81  | Ghi nhận vắng ca được dùng từ lúc nào                                                                    | Từ giờ bắt đầu ca trừ \[2 giờ\] (CFG-M15-07) tới hết ca; vắng biết trước đi qua yêu cầu nghỉ đột xuất                                                                                                                                      | 13.2                                                       | 008      |
| Q-82  | Phân công soạn trên lịch Nháp                                                                            | Chỉ có hiệu lực khi lịch công bố, kiểm tra lại lúc công bố                                                                                                                                                                                 | 13.4                                                       | 008      |
| Q-83  | Ghi chú bắt buộc khi hoàn tất bàn giao                                                                   | Nhận định chung và ghi chú cho từng mục nghiêm trọng                                                                                                                                                                                       | 13.5, BR-M09-06                                            | 008      |
| Q-84  | Số Trưởng tầng của một tầng                                                                              | Tối đa một Trưởng tầng được giao tại một thời điểm; thay tạm bằng giao có thời hạn                                                                                                                                                         | 13.3                                                       | 008      |
| Q-85  | Công việc, liều của người ca trước khi bàn giao chưa xác nhận                                            | Từ giờ bắt đầu ca sau tạm thành công việc chung, liều chung của tầng                                                                                                                                                                       | BR-M09-08                                                  | 008      |
| Q-86  | Tầng chưa có Trưởng tầng được giao                                                                       | Lịch không công bố được; thiếu giữa chừng thì Quản lý viện thay các lệnh bàn giao, bắt buộc lý do. **(Đã được thay một phần)** Phần "Quản lý viện thay" đã được Q-90 thay; phần chặn công bố lịch giữ nguyên                    | 13.2, 13.3                                                 | 008      |
| Q-87  | Ca có đóng khi bàn giao ở Có ý kiến                                                                      | Không; ca ở Chờ bàn giao tới khi bàn giao được gửi lại                                                                                                                                                                                     | 13.5, BR-M09-07                                            | 008      |
| Q-88  | Khi nào mục bàn giao "đã xử lý xong"                                                                     | Khi nguồn kết thúc; chỉ số vượt ngưỡng và biến động người cao tuổi luôn giữ                                                                                                                                                                | 13.5, BR-M09-06                                            | 008      |
| Q-89  | Hai mốc 24 giờ trong bàn giao và tỷ lệ phục vụ                                                           | Tham số CFG-M09-08 và CFG-M09-09, mặc định \[24 giờ\]                                                                                                                                                                                      | BR-M09-02, 13.5, Phụ lục 25                                | 008      |
| Q-90  | Tầng tạm chưa có Trưởng tầng: ai làm các lệnh bàn giao, tạm nhận                                         | Không để Quản lý viện làm thay (thay phần làm thay của Q-86); nhắc Quản lý viện giao Trưởng tầng tạm có thời hạn; trong lúc chờ, Người phụ trách ca đang diễn ra của tầng làm trong phạm vi ca                                             | 13.3, 2.4                                                  | 008      |
| Q-91  | Ghi nhận vắng ca ảnh hưởng ca nào                                                                        | Chỉ ca đó; nghỉ nhiều ca đi qua yêu cầu nghỉ đột xuất; "các ca tương lai" chỉ áp cho Nghỉ việc                                                                                                                                             | 13.2                                                       | 008      |
| Q-92  | Phân công có đối tượng "nhóm người cao tuổi" không                                                       | Không; chỉ tầng/khu vực, phòng, người cao tuổi                                                                                                                                                                                             | 13.4, 19.2                                                 | 008      |
| Q-93  | Việc chung quá hạn đã có người ca sau nhận có bị tự đóng khi bàn giao xác nhận không                     | Không; chỉ việc chung chưa ai nhận mới tự đóng                                                                                                                                                                                             | 13.5                                                       | 008      |
| Q-94  | Cảnh báo đang "tạm nhận": thông báo, leo thang gửi ai                                                    | Người tạm nhận thay Điều dưỡng phụ trách ở bậc đầu; các bậc sau giữ nguyên                                                                                                                                                                 | 13.5                                                       | 008      |
| Q-95  | Ai gọi điện khi thông báo Khẩn cấp chưa được xác nhận; không liên lạc được thì sao                       | Người phụ trách ca → Trưởng tầng → Quản lý viện; không liên lạc được người thân thì gọi người kế tiếp, hết người thì báo Quản lý viện                                                                                                      | BR-M13-02, 23                                              | 009      |
| Q-96  | Người liên hệ chính, quyền nhận thông báo khẩn, bản đồng ý                                               | Người liên hệ chính luôn nhận Khẩn cấp; người khác cần quyền nhận thông báo khẩn; bản đồng ý không là điều kiện gửi (Q-353 sửa: mục "nhận thông báo" áp cho thông báo không khẩn về người cao tuổi)                                                                                                                        | 14.1, BR-M13-04                                            | 009      |
| Q-97  | Thông báo không khẩn cho người thân có gửi ngay trong giờ yên tĩnh không                                 | Không; báo ngay ban đêm phải dùng mức Khẩn cấp                                                                                                                                                                                             | BR-M13-03                                                  | 009      |
| Q-98  | Nhân viên ngoài ca có nhận tin nhắn mức Trung bình không                                                 | Không; chỉ trong ứng dụng                                                                                                                                                                                                                  | BR-M13-01, 23                                              | 009      |
| Q-99  | Người đã mất quyền mở lại thông báo cũ                                                                   | Hiển thị theo quyền hiện hành; nội dung gốc vẫn lưu                                                                                                                                                                                        | 17                                                         | 009      |
| Q-100 | Nhiều thông báo Khẩn cấp liên tiếp chưa xác nhận                                                         | Gộp vào lần nhắc gọi còn chờ kết quả của cùng người cần gọi, cùng người cao tuổi (Q-307)                                                                                                                                                               | BR-M13-02                                                  | 009      |
| Q-101 | Gộp tin nhắn mức Trung bình                                                                              | Có, chỉ kênh tin nhắn, theo CFG-M13-03; Khẩn cấp không gộp                                                                                                                                                                                 | BR-M13-01, Phụ lục 25                                      | 009      |
| Q-102 | "Xác nhận đã nhận" có là tiếp nhận xử lý cảnh báo/sự cố không                                            | Không; có thao tác "Xác nhận và tiếp nhận" ghi thành hai bản ghi                                                                                                                                                                           | BR-M13-02                                                  | 009      |
| Q-103 | Yêu cầu gọi điện chờ quá lâu hoặc người được giao hết ca                                                 | Hạn CFG-M13-04; quá hạn nhắc người kế tiếp; hết ca nhắc Người phụ trách ca sau (Q-307)                                                                                                                                                           | BR-M13-02, Phụ lục 25                                      | 009      |
| Q-104 | Khẩn cấp mà mọi cuộc gọi đều không liên lạc được                                                         | Trạng thái "Không liên lạc được"; vẫn xác nhận muộn được                                                                                                                                                                                   | BR-M13-02, BR-M13-05                                       | 009      |
| Q-105 | Thông báo người thân có nhiều loại thông tin                                                             | Nội dung chia phần theo loại; chỉ thấy phần mình có quyền                                                                                                                                                                                  | 17                                                         | 009      |
| Q-106 | Ba con số viết cứng trong gửi thông báo                                                                  | Độ trễ là mục tiêu nghiệm thu; số lần gửi lại là CFG-M13-05                                                                                                                                                                                | 17, Phụ lục 25                                             | 009      |
| Q-107 | Khung gộp tin nhắn                                                                                       | Khung cố định dài CFG-M13-03, tin đầu gửi ngay, mỗi khung tối đa một tin tổng hợp                                                                                                                                                          | BR-M13-01                                                  | 009      |
| Q-108 | Yêu cầu thông báo không nêu mức                                                                          | Gửi ở mức Nhẹ, gắn dấu "thiếu mức", ghi danh sách lỗi                                                                                                                                                                                      | 17                                                         | 009      |
| Q-109 | Nhân viên đang khóa tạm có nhận thông báo không                                                          | Có ở mọi mức; chỉ loại tài khoản Đã khóa hoặc Không hoạt động                                                                                                                                                                              | BR-M13-04                                                  | 009      |
| Q-110 | Nhóm người nhận không có ai                                                                              | Mỗi nhóm khai cách thay: mặc định / người thay chỉ định / không thay                                                                                                                                                                       | BR-M13-04                                                  | 009      |
| Q-111 | Vai trò không xếp ca nhận tin nhắn Trung bình                                                            | Coi là trong ca trong giờ hành chính CFG-M13-06                                                                                                                                                                                            | BR-M13-01, 23, Phụ lục 25                                  | 009      |
| Q-112 | Người thân được nêu trong bản ghi nguồn nhưng không thuộc người cao tuổi liên quan                       | Nhóm người nhận riêng; chỉ thấy phần "chung"                                                                                                                                                                                               | BR-M13-04                                                  | 009      |
| Q-113 | Nguyên tắc xếp mức thông báo                                                                             | Ba bậc Nhẹ / Trung bình / Khẩn cấp kèm bảng mức mặc định (spec 009 FR-043b); spec nguồn ghi đè có lý do                                                                                                                                    | 17                                                         | 009      |
| Q-114 | Người cao tuổi trở về giường ở phòng cách ly, vùng khoanh vùng                                           | Khẩn cấp cho Bác sĩ trực và Trưởng tầng                                                                                                                                                                                                    | 17                                                         | 009      |
| Q-115 | Hết ngày mà người bán trú vẫn "Có mặt"                                                                   | Trung bình cho Người phụ trách ca, Nhẹ cho Trưởng tầng; mất dấu thì ghi sự cố đi lạc                                                                                                                                                       | 17                                                         | 009      |
| Q-116 | Thuốc gia đình gửi sắp hết                                                                               | Trung bình, nội dung chia phần "chung" và "sức khỏe"; Điều dưỡng báo bằng lệnh (Q-393)                                                                                                                                                                                       | 17                                                         | 009      |
| Q-117 | Nhắc công việc quá hạn cho người thực hiện                                                               | Nhẹ; báo leo thang giữ Trung bình                                                                                                                                                                                                          | 17                                                         | 009      |
| Q-118 | Yêu cầu thay đổi quyền người thân, danh sách đón dùng vòng đời nào                                       | Vòng đời riêng Chờ xác nhận → Hiệu lực / Từ chối / Hủy, không qua vòng đời chung; nhắc theo CFG-M10-11                                                                                                                                     | BR-M10-07, 6.6, Phụ lục 25                                 | 012      |
| Q-119 | Lượt thăm đạt kiểm tra có tự duyệt không                                                                 | Có; tạo thẳng Đã duyệt; không đạt thì từ chối ngay, không tạo lượt                                                                                                                                                                         | 14.2                                                       | 012      |
| Q-120 | Lượt thăm đã duyệt khi khu bị khoanh vùng                                                                | Tự Hủy, trả chỗ, báo người đăng ký; gỡ vùng không khôi phục                                                                                                                                                                                | 14.2, BR-M05-11                                            | 012      |
| Q-121 | Ai thực hiện quy trình đón                                                                               | Người có quyền lệnh nguồn: Hành chính, Trưởng tầng (Cho tạm vắng); Hành chính, Nhân viên chăm sóc (Điểm danh về); Hành chính (Kết thúc lưu trú)                                                                                            | 14.3, Phụ lục 27 (chú thích ¹⁹)             | 012      |
| Q-122 | Giao phản hồi và mức ưu tiên                                                                             | Giao tự động theo nhóm nội dung; Khiếu nại mặc định Cao; đổi mức có lý do                                                                                                                                                                  | 14.7                                                       | 012      |
| Q-123 | Người thân ở lại: ai cho phép, tính phí thế nào                                                          | Hành chính đăng ký, Trưởng tầng xác nhận; tính theo đêm qua mốc 00:00                                                                                                                                                                      | 14.4, BR-M10-04, Phụ lục 27 (chú thích ²⁰)                        | 012      |
| Q-124 | Bản tin không được duyệt                                                                                 | *(Bỏ theo Q-396)* Quá CFG-M10-12 Trưởng tầng duyệt thay; tới kỳ sau vẫn chưa duyệt thì Không gửi, báo Quản lý viện                                                                                                                                           | BR-M10-08, Phụ lục 27 (chú thích ²¹), Phụ lục 25                  | 012      |
| Q-125 | Người bán trú tự về                                                                                      | Được khi dấu "được tự về" bật; vẫn ghi bản ghi đón loại "Tự về"                                                                                                                                                        | 14.1, 14.3, BR-M10-07                                      | 012      |
| Q-126 | Quyền người thân khi lập quan hệ lần đầu                                                                 | Qua phiếu đăng ký người thân có chữ ký người đại diện; không có phiếu thì quyền tắt                                                                                                                                                        | 14.1                                                       | 012      |
| Q-127 | Đặt hoặc thôi người đại diện                                                                             | Người đầu tiên do Hành chính đặt; sau đó thêm/thôi qua BR-M10-07, cần người đại diện khác xác nhận hoặc Quản lý viện duyệt                                                                                                                 | 14.1, BR-M10-07, Phụ lục 27 (chú thích ¹⁸)                        | 012      |
| Q-128 | Giới hạn lượt người thân ở lại                                                                           | Hỏi ý kiến người cùng phòng; tối đa CFG-M10-10 lượt chồng thời gian                                                                                                                                                                        | 14.4, Phụ lục 25                                           | 012      |
| Q-129 | "Sự cố mức trung bình trở lên" trong bản tin xét theo mức nào                                            | *(Bỏ theo Q-396)* Mức cao nhất từng có tới lúc duyệt; không tính sự cố Đã hủy                                                                                                                                                                                | BR-M10-09                                                  | 012      |
| Q-130 | Tham số nhắc yêu cầu người thân và duyệt thay bản tin                                                    | *(Phần bản tin, CFG-M10-12 bỏ theo Q-396)* Tách riêng CFG-M10-11 và CFG-M10-12                                                                                                                                                                                                        | Phụ lục 25                                                 | 012      |
| Q-131 | Chốt chi phí theo từng người hay cả viện                                                                 | Theo bảng chi phí của từng người cao tuổi; kỳ của viện Đã chốt khi mọi bảng của kỳ đã chốt                                                                                                                                                 | 15.6, BR-M11-06, 23                                        | 010      |
| Q-132 | CFG-M11-01 là ranh giới kỳ hay hạn chốt                                                                  | Kỳ luôn là tháng dương lịch; CFG-M11-01 là hạn chốt, mặc định ngày cuối của tháng liền sau kỳ                                                                                                                                              | 15.7, Phụ lục 25                                           | 010      |
| Q-133 | Ai thấy tên thuốc trên khoản chi phí                                                                     | Chỉ người có quyền xem thuốc của người cao tuổi đó; hành chính, người thân không có quyền sức khỏe và file kế toán thấy mã vật phẩm                                                                                                        | 15.3, 19.3, 23, BR-M10-10                                  | 010      |
| Q-134 | Chi phí phát sinh sau khi kỳ cuối đã chốt, trước Kết thúc lưu trú                                        | Vào bảng bổ sung, không làm điều kiện "chi phí đã chốt" về Chưa đạt; trừ khoản do đổi ngày kết thúc hoặc quá ngày dự kiến                                                                                                                  | 15.6, BR-M11-08                                            | 010      |
| Q-135 | Khoản thiếu đơn giá lấy giá ở đâu                                                                        | Quản lý viện tạo phiên bản đơn giá hiệu lực lùi cho khoảng chưa có phiên bản; hệ thống tự tính lại; không nhập giá tay                                                                                                                     | 6.4, 15.3                                                  | 010      |
| Q-136 | Chi phí tạm tính cho người thân gồm những khoản nào                                                      | Mọi khoản chưa hủy, chưa chốt, trừ nhập tay và mua hộ chưa duyệt; chỉ tổng theo loại                                                                                                                                                       | 15.6                                                       | 010      |
| Q-137 | Mua hộ vượt số đã đồng ý                                                                                 | Vẫn ghi đã mua; khoản có dấu; quản lý bắt buộc lý do khi duyệt; báo người đại diện                                                                                                                                                         | BR-M11-07; Mức vượt theo Q-251 | 010      |
| Q-138 | Chia giá tháng cho hợp đồng bán trú                                                                      | Theo số buổi có lịch trong tháng × hệ số có mặt; chênh lệch dồn vào buổi có lịch cuối tháng                                                                                                                                                | BR-M11-09                                                  | 010      |
| Q-139 | Thuốc mua hộ dùng theo liều có tính phí thêm không                                                       | Không; tiếp nhận như thuốc gia đình gửi, chỉ tính một lần ở khoản mua hộ                                                                                                                                                                   | 11.4, 15.2                                                 | 010      |
| Q-140 | Bán trú đến ngoài lịch, ngày khu bán trú nghỉ                                                            | Buổi phát sinh tính 100%, ngoài giá tháng; buổi trùng ngày nghỉ không tính, không đếm khi chia giá tháng                                                                                                                                   | 3.4, 15.2, BR-M11-09                                       | 010      |
| Q-141 | Có tính phí lưu trú ngày qua đời không                                                                   | Có, trọn ngày theo hệ số của ngày đó; dừng với sự kiện sau thời điểm qua đời                                                                                                                                                               | 15.7, BR-M11-08                                            | 010      |
| Q-142 | Ai duyệt để thực đơn tuần được công bố                                                                   | Nhân viên bếp lập và gửi; sau kiểm tra tự động, Bác sĩ duyệt (Công bố hoặc Trả lại). Sửa bởi Q-308                                                                                                                                | 12.2, 19.3                                                 | 011      |
| Q-143 | Ai là người nhận phiếu bữa ăn tại tầng                                                                   | Trưởng tầng, Điều dưỡng, Nhân viên chăm sóc (và Người phụ trách ca) trong phạm vi phân công của tầng/khu và ca                                                                                                                             | BR-M08-11, 19.3, 2.4                                       | 011      |
| Q-144 | Người đang vắng có dự kiến trở về trước giờ bữa có được tính suất không                                  | Có, dấu "dự kiến trở về"; chưa về tới giờ bữa thì phát sinh "−1" chỉ để ghi nhận, suất giữ tại tầng tới hết ngưỡng giao trễ                                                                                                                | BR-M08-01, 2.4                                             | 011      |
| Q-145 | Khi nào bản gán chế độ ăn cần bác sĩ duyệt                                                               | Không có bước duyệt (Q-283). Khi đổi, thêm hoặc bỏ chế độ ăn liên quan điều trị, chuyển kết cấu cứng hơn, hoặc bỏ hạn chế trong lúc dùng chế độ đó, Bác sĩ bắt buộc ghi lý do chuyên môn khi áp dụng; còn lại áp dụng không cần lý do                                                                                  | 12.1, BR-M08-03                                            | 011      |
| Q-146 | Bản ghi lưu mẫu gồm những món nào                                                                        | Mọi món được nấu trong bữa, kể cả món thay thế và món an toàn, mỗi món một mẫu; món không lưu được ghi lý do, không chặn giao                                                                                                              | 12.5, BR-M08-15                                            | 011      |
| Q-147 | Ai xử lý suất thiếu món thay thế khi bác sĩ không xử lý kịp                                     | Hệ thống tự dùng món an toàn của chế độ ăn nếu không xung đột (ngoài giờ hành chính, hoặc tới mốc CFG-M08-05); nếu vẫn xung đột thì báo điều dưỡng phụ trách                                                                               | 12.1, BR-M08-02, 2.4                                       | 011      |
| Q-148 | Thất lạc, Hư hỏng có phải trạng thái cuối của đồ gửi không                                               | Không. Thất lạc → Đang giữ khi tìm thấy; Hư hỏng → Đã trả; Hư hỏng chặn kết thúc lưu trú, Thất lạc không chặn (sự cố của nó vẫn chặn qua điều kiện sự cố mở)                                                                               | 16.4, BR-M12-03, 5.6, 6.8                                  | 013      |
| Q-149 | Người cao tuổi có được là người nhận khi trả đồ gửi không                                                | Được, cần xác nhận người nhận khác của người đại diện, trừ trường hợp người cao tuổi tự nhận lại đồ theo Q-253                                                                                                                                                                           | 16.4, BR-M12-04; Người cao tuổi tự nhận lại theo Q-253 | 013      |
| Q-150 | Quản lý viện có được duyệt thay người đại diện cho người nhận khác không                                 | Có, khi yêu cầu chờ quá CFG-M12-05 mà không liên hệ được người đại diện, hoặc không còn người đại diện Hiệu lực; bắt buộc lý do, bằng chứng; không duyệt thay khi người đại diện đã từ chối                                                | 16.4, BR-M12-04, 19.3                                      | 013      |
| Q-151 | Ai xem đồ gửi trên cổng người thân                                                                       | Chỉ người đại diện và người có quyền "được phép đón" đang hiệu lực                                                                                                                                                                         | 14.6, BR-M12-09                                            | 013      |
| Q-152 | Đồ không ai nhận sau khi hồ sơ ở trạng thái cuối                                                         | Sau CFG-M12-03, Hành chính lập đề nghị "Xử lý đồ không người nhận" kèm biên bản; Quản lý viện duyệt thì đồ chuyển Đã xử lý (trạng thái cuối)                                                                                               | 16.4, 16.6, BR-M12-08                                      | 013      |
| Q-153 | Ai được trả đồ gửi                                                                                       | Hành chính trả mọi đồ; Điều dưỡng chỉ trả đồ không có giá trị cho người có quyền nhận                                                                                                                                                      | 16.4, BR-M12-04, 19.3                                      | 013      |
| Q-154 | Có kiểm kê định kỳ đồ gửi không                                                                          | Có, theo CFG-M12-04, chỉ đồ có giá trị Đang giữ, theo vị trí; Hành chính kiểm kê; không tìm thấy thì Báo thất lạc                                                                                                                          | 16.6, BR-M12-07                                            | 013      |
| Q-155 | Đồ có giá trị có được giao cho người cao tuổi tự giữ không                                               | Điện thoại được; tiền mặt, trang sức chỉ khi người đại diện đồng ý cho đúng đồ đó                                                                                                                          | 16.1, 16.2, BR-M12-06                                      | 013      |
| Q-156 | Thang mức tình trạng đồ gửi                                                                              | Danh mục mức tình trạng cấu hình được, mặc định 4 mức: Tốt / Có dấu hiệu sử dụng / Hư hỏng một phần / Không dùng được; "Không dùng được" chỉ ghi qua Ghi hư hỏng (trừ khi tiếp nhận)                                                       | 16.2, 16.3                                                 | 013      |
| Q-157 | Bằng chứng liên hệ tối thiểu trước khi Quản lý viện duyệt thay người nhận khác hoặc lập đề nghị xử lý đồ | CFG-M12-06: mỗi người đại diện 2 lần qua 2 kênh; CFG-M12-07: 2 lần, cách nhau không dưới CFG-M12-02                                                                                                                                        | 16.4, BR-M12-04, BR-M12-08, Phụ lục 25                     | 013      |
| Q-158 | Khi nào Hành chính được bàn giao thay người giữ; đồ có giá trị do nhân viên giữ khi hết ca               | Người giữ không có ca đang diễn ra hoặc tài khoản không Hoạt động (bắt buộc lý do, báo người giữ); đồ có giá trị còn giữ lúc hết ca vào bản nháp bàn giao ca, nhắc chuyển giữ; xác nhận bàn giao ca không đổi người giữ                    | 16.3, 16.6                                                 | 013, 008 |
| Q-159 | Hình thức xử lý tiền mặt không người nhận                                                                | Chỉ chuyển cơ quan có thẩm quyền; tiền thu từ thanh lý đồ ghi biên bản, xử lý ngoài hệ thống, không sinh chi phí                                                                                                                           | 16.6, BR-M12-08                                            | 013      |
| Q-160 | Giới hạn đính chính bản ghi bàn giao đồ gửi                                                              | Không đổi loại bàn giao, trạng thái đích; "Hủy ghi nhận" chỉ áp cho bản ghi gần nhất, trạng thái được tính lại và sự cố do bản ghi đó tạo chuyển Đã hủy                                                                                    | 16.3                                                       | 013, 007 |
| Q-161 | Ai làm trưởng đoàn, người đi cùng, ai đánh giá khả năng tham gia chuyến đi                               | Trưởng đoàn: Trưởng tầng hoặc Nhân viên chăm sóc; người đi cùng: nhân viên bất kỳ có ca chồng thời gian chuyến, kể cả Điều dưỡng (chỉ có lệnh "Báo thiếu người"); Trưởng tầng đánh giá                                                     | 2.4, 8.9, 19.3                                             | 014      |
| Q-162 | Cờ "không đủ điều kiện" có phạm vi không; điều dưỡng có gắn tạm không | Không còn áp dụng, thay bằng Q-287 | — | — |
| Q-163 | Kiểm tra chất lượng chọn mẫu lúc nào, hạn bao lâu                                                        | Người kiểm tra tự chọn công việc, đủ ít nhất tỷ lệ CFG-M04-11, được nhắc ở mốc CFG-M09-04 (Q-306, Q-307); hạn là hết ca; người kiểm tra lập công việc làm lại trong cùng ca                                                                                                          | BR-M04-23; Người kiểm tra ca không có Trưởng tầng theo Q-254 | 014      |
| Q-164 | Buổi và đăng ký đã có khi khu bị khoanh vùng                                                             | Tự hủy buổi trong vùng và đăng ký của người trong vùng; gỡ vùng không khôi phục                                                                                                                                                            | BR-M05-11                                                  | 014      |
| Q-165 | Người mang dấu "nghi nhiễm" có tham gia hoạt động nhóm, chuyến đi không                                  | Chặn đăng ký, điểm danh có mặt; tự hủy đăng ký nhóm khi gắn dấu; hoạt động cá nhân vẫn được; ngày mang dấu không là ngày tính                                                                                                              | 8.8, BR-M04-15, BR-M04-22                                  | 014      |
| Q-166 | Người thân có đón thẳng người cao tuổi từ điểm đến của chuyến đi không                                   | Không; điểm danh về viện trước rồi Cho tạm vắng theo 14.3; giữ nguyên 5.5                                                                                                                                                                  | 8.9                                                        | 014      |
| Q-167 | Bán trú có đăng ký buổi, chuyến đi kết thúc sau giờ về theo lịch không                                   | Được khi Hành chính ghi nhận đồng ý về muộn của người đại diện cho đúng buổi; giờ về dự kiến của ngày tự dời                                                                                                                               | 2.4, 3.4, 19.3                                             | 014      |
| Q-168 | Công việc do chính trưởng tầng thực hiện có vào mẫu kiểm tra chất lượng không                            | Không; loại khỏi mẫu, không kiểm tra; báo cáo ghi rõ ngoài phạm vi                                                                                                                                                                         | BR-M04-23, 18.2; Mở rộng cho Người phụ trách ca theo Q-254 | 014      |
| Q-169 | Buổi hết ngày mà chưa điểm danh đủ                                                                       | Đăng ký chưa có kết quả nhận "Không ghi nhận"; buổi Đã điểm danh (dấu "điểm danh không đủ") hoặc Không điểm danh; ngày đó không là ngày tính; sửa bằng đính chính                                                                          | 2.4, 8.8, BR-M04-22, 18.2                                  | 014      |
| Q-170 | Đính chính điểm danh rời/về của chuyến đi                                                                | Chỉ Trưởng tầng; không đổi người, loại; sửa thời điểm hoặc Hủy ghi nhận khi chuyến chưa về, kéo theo chuyển trạng thái và tính lại                                                                                                         | 8.9                                                        | 014      |
| Q-171 | Thay đổi chuyến sau khi chuẩn bị                                                                         | Đăng ký đóng khi người đầu tiên rời viện; rời viện chỉ từ Đang lưu trú; "không mang thuốc" là lệnh của Module 07; hủy chuyến, Không đi báo Nhận lại thuốc; dời sang ngày khác thì đánh giá lại                                             | 8.9, 5.6, BR-M07-03                                        | 014      |
| Q-172 | An toàn chuyến đi                                                                                        | Quá giờ về + 2 × CFG-M04-07 báo Quản lý viện; chuyển trưởng đoàn giữa chuyến; nhiệm vụ giữ qua hết ca; mỗi người đi cùng kèm riêng tối đa một người                                                                                        | 2.4, 8.9, BR-M04-17                                        | 014      |
| Q-173 | Tham gia, phí và ngày tính                                                                               | "Bỏ giữa chừng" vẫn là Có mặt, tính phí, tính tham gia; công thức tỷ lệ tham gia; ngày có vắng một phần không là ngày tính                                                                                                                 | 8.8, BR-M04-22, 18.2                                       | 014      |
| Q-174 | Phạm vi kiểm tra chất lượng, ngoại tuyến, giường                                                         | Công việc ngoại tuyến xét khi đồng bộ nếu ca còn diễn ra; Không đạt không đổi trạng thái giường                                                                                                 | BR-M04-23                                                  | 014      |
| Q-175 | Địa điểm, người phụ trách, quyền trên hoạt động toàn viện                                                | Địa điểm là phòng/khu vực gắn tầng; người phụ trách là Trưởng tầng hoặc Nhân viên chăm sóc; hoạt động toàn viện do trưởng tầng tạo hoặc trưởng tầng nơi đặt địa điểm quản lý; chuyến toàn viện: mỗi người do trưởng tầng của mình đánh giá | 8.8, 8.9, 19.3                                             | 014      |
| Q-176 | Ai sở hữu giờ về theo ngày của bán trú; rút đồng ý về muộn                                               | Trạng thái có mặt theo ngày (3.4, Module 04) sở hữu; các module khác lấy từ đây; đồng ý đã dùng từ giờ bắt đầu buổi, không rút sau đó                                                                                                      | 3.4                                                        | 014      |
| Q-177 | Ai duyệt yêu cầu đổi ca, nghỉ đột xuất của ca toàn viện                                                  | Quản lý viện duyệt và lập thay; ngoại lệ thứ hai của Q-15 so với dòng "Yêu cầu đổi ca" của Phụ lục 27                                                                                                                                             | 13.2, BR-M09-10, 19.3, Q-15                                | 015      |
| Q-178 | Lịch còn ca thiếu phủ tối thiểu có công bố được không                                                    | *(Bỏ theo Q-397)* Được; chỉ cảnh báo, người công bố xác nhận kèm lý do; mỗi ca thiếu phủ mở cảnh báo cho Trưởng tầng từ lúc công bố                                                                                                                          | 13.2, BR-M09-09                                            | 015      |
| Q-179 | Đổi ca gồm những dạng nào                                                                                | Đổi hai chiều và nhận thay một chiều, chỉ trong cùng phạm vi; điều người giữa hai phạm vi dùng "Bổ sung nhân viên vào ca"                                                                                                                  | BR-M09-10, 2.4                                             | 015      |
| Q-180 | "Số giờ đã làm trong tháng" để sắp người thay                                                            | *(Bỏ theo Q-397)* Giờ đã làm cộng giờ đã xếp còn lại trong tháng chứa ca cần thay; hiển thị riêng hai phần                                                                                                                                                   | BR-M09-11                                                  | 015      |
| Q-181 | Nhân viên nhiều vai trò được tính cho mấy dòng phủ                                                       | *(Bỏ theo Q-397)* Một dòng; hệ thống phân sao cho số dòng đạt lớn nhất, hòa thì theo thứ tự khai báo                                                                                                                                                         | 2.4, BR-M09-11                                             | 015      |
| Q-182 | Duyệt một phần yêu cầu nghỉ đột xuất nhiều ca                                                            | Được; ca (ngày) không duyệt bị từ chối kèm lý do; yêu cầu "Đã áp dụng một phần"                                                                                                                                                            | 13.2                                                       | 015      |
| Q-183 | Người nhận lời mời nhận ca thay có cần trưởng tầng xác nhận                                              | *(Bỏ theo Q-397)* Không; người nhận đầu tiên được bổ sung ngay sau khi hệ thống kiểm tra lại                                                                                                                                                                 | 2.4, BR-M09-11                                             | 015      |
| Q-184 | Nghỉ biết trước cho tháng chưa công bố lịch                                                              | Yêu cầu nghỉ dạng "theo ngày"; duyệt thì không xếp khi lập, lập lại và gỡ khỏi lịch Nháp; lịch công bố khi còn chờ thì yêu cầu chuyển dạng "theo ca"                                                                                     | 2.4, 13.2                                                  | 015      |
| Q-185 | Đổi ca, nghỉ gỡ trưởng đoàn hoặc người đi cùng khỏi ca                                                   | Vẫn duyệt, cảnh báo trước; khi áp dụng, nhiệm vụ bị gỡ và Trưởng tầng được báo phân công lại; chặn điểm danh rời viện khi chưa có trưởng đoàn giữ nguyên                                                                                   | BR-M09-11, 8.9                                             | 015, 014 |
| Q-186 | Lời mời nhận ca thay gửi người ngoài ca có tin nhắn không                                                | *(Bỏ theo Q-397)* Không; giữ Q-98, chỉ trong ứng dụng                                                                                                                                                                                                        | BR-M13-01                                                  | 015      |
| Q-187 | Người rời ca là người phụ trách ca mà không có ai đủ điều kiện thay                                      | Đổi ca: không duyệt được; nghỉ đột xuất: vẫn duyệt, ca gắn dấu "thiếu người phụ trách"                                                                                                                                                     | BR-M09-10, BR-M09-11                                       | 015      |
| Q-188 | Phủ tối thiểu có xét giấy phép, đào tạo không                                                            | *(Bỏ theo Q-397)* Có; chỉ tính khi giấy phép, đào tạo bắt buộc với vai trò còn hiệu lực trong toàn ca; hết hiệu lực là sự kiện tính lại phủ                                                                                                                  | 2.4, BR-M09-11, Phụ lục 25                                 | 015      |
| Q-189 | Ngày và mẫu ca không có ai được xếp khi lập lịch từ mẫu                                                        | *(Bỏ theo Q-397)* Lệnh lập lịch không tạo ca rỗng; báo mục "thiếu ca" khi lập và khi công bố; công bố vẫn được, xác nhận bằng cùng lý do                                                                                                                                  | 2.4, 13.2, BR-M09-09                                       | 015      |
| Q-190 | Đổi mẫu xoay ca hoặc ngày gốc của nhóm đang dùng                                                         | *(Bỏ theo Q-397)* Không cho sửa khi nhóm đã có thành viên; lập nhóm mới và chuyển thành viên                                                                                                                                                                 | 2.4, 13.2                                                  | 015      |
| Q-191 | Điều kiện vai trò khi đổi ca                                                                             | *(Sửa theo Q-397: hai người có chung ít nhất một vai trò hệ thống)* Người nhận có vai trò của dòng phủ mà người nhường được tính; nếu không có dòng nào, hai người có chung ít nhất một vai trò hệ thống                                                                                                       | BR-M09-10                                                  | 015      |
| Q-192 | Phạm vi của trưởng tầng, điều dưỡng khi báo cáo khoảng thời gian đã qua                                  | Trưởng tầng theo tầng/khu đang được giao, gồm cả bản ghi trước khi được giao; điều dưỡng theo phân công trong các ca đã thật sự thuộc về (giờ ca ± CFG-M15-07)                                                                             | 13.4, 18.7                                                 | 016      |
| Q-193 | Có xuất báo cáo ra file không                                                                            | Có; ai có quyền xem báo cáo thì xuất được, đúng phạm vi và giới hạn trường; chỉ Quản lý viện xuất thông tin định danh người cao tuổi; mỗi lần xuất được ghi lại                                                                            | 18.7, 19.3, 19.4                                           | 016      |
| Q-194 | Nhóm báo cáo ngoài 18.1 → 18.5                                                                           | Thêm "nhân sự và ca trực"; thăm, phản hồi, đồ gửi, thông báo, số suất theo bữa để giai đoạn sau                                                                                                                                            | 18.6                                                       | 016      |
| Q-195 | Người phụ trách ca thấy gì trên dashboard, báo cáo                                                       | Cả tầng/khu của ca, nhóm chỉ tiêu của Điều dưỡng, trong giờ ca ± CFG-M15-07; không thêm nhóm của trưởng tầng khi tầng chưa có trưởng tầng                                                                                                  | 18.7                                                       | 016      |
| Q-196 | Bản ghi của người ngoài phạm vi trong danh sách chi tiết                                                 | Hiện họ tên, phòng/giường lúc phát sinh, nội dung bản ghi theo giới hạn trường; không mở hồ sơ hiện tại; mở bản ghi đầy đủ chỉ khi quyền ở module sở hữu cho phép                                                                          | 18.7                                                       | 016      |
| Q-197 | Tên nhân viên trong file xuất                                                                            | Được theo quyền xem; số giờ làm theo nhân viên chỉ Quản lý viện xuất *(phần số giờ làm hết hiệu lực theo Q-408)*                                                                                                                                                                       | 18.7                                                       | 016      |
| Q-198 | Mục đích khi xuất danh sách có định danh người cao tuổi                                                  | Quản lý viện bắt buộc nhập mục đích; lưu vào bản ghi lần xuất                                                                                                                                                                              | 18.7, 19.4                                                 | 016      |
| Q-199 | Có đếm leo thang của sự cố trong báo cáo sức khỏe                                                        | Có; số lần leo thang và thời gian tạo → tiếp nhận xử lý của sự cố theo mức, tính riêng với cảnh báo                                                                                                                                        | 18.3                                                       | 016      |
| Q-200 | Tỷ lệ phục vụ của ca đã qua lấy lần tính nào                                                             | Lần tính cuối trước khi ca kết thúc, kèm dấu "từng không đạt"; số ca không đạt đếm theo dấu                                                                                                                                                | 18.6                                                       | 016      |
| Q-201 | Bản ghi ngoại tuyến "chờ xem lại" có được đếm                                                            | Có, theo giá trị đang ghi, nêu kèm số bản ghi chờ xem lại                                                                                                                                                                                  | 18.7                                                       | 016      |
| Q-202 | Hành chính có thấy số liệu sự cố không                                                                   | Chỉ loại sự cố mang dấu "không thuộc sức khỏe" trên danh mục loại sự cố; không thấy mô tả, diễn biến                                                                                                                                       | 19.3                                                       | 016      |
| Q-203 | Độ dài tối đa của khoảng thời gian báo cáo                                                               | CFG-M14-01, mặc định 12 tháng; dài hơn thì từ chối                                                                                                                                                                                         | 18.7, Phụ lục 25                                           | 016      |
| Q-204 | Spec ghi thế nào khi dùng quyết định còn mở đã có Mặc định | Ghi "theo mặc định Q-xx" và dùng giá trị Mặc định để viết yêu cầu, test; `[NEEDS CLARIFICATION]` chỉ dùng khi 24.1 chưa có Mặc định | 24.1 | 000 |
| Q-205 | CFG-M09-01 gộp trọng số chăm sóc và ngưỡng tỷ lệ phục vụ | Tách: CFG-M09-01 chỉ là ngưỡng tỷ lệ phục vụ theo mẫu ca; thêm CFG-M09-12 là trọng số chăm sóc theo mức | Mục 4, Phụ lục 25 | 000, 008 |
| Q-206 | Có viết BF cho các luồng chỉ nằm trong spec không | Viết BF-12 → BF-15 cho người thân tự phục vụ (012), lịch ca và bàn giao (008, 015), đồ gửi (013), hoạt động và chuyến đi (014). Thông báo (009) và báo cáo (016) là dịch vụ phục vụ các luồng khác, giữ là tham chiếu tới spec | docs/business/luong-nghiep-vu.md | 000 |
| Q-207 | Theo dõi sức khỏe, chỉ số chăm sóc, người thân có gộp vào chăm sóc không | Gộp ở mức **nhóm chức năng** (1.6), không đổi module, mã quy tắc hay spec. Đo chỉ số theo lịch là công việc chăm sóc, ghi trong checklist; quy tắc ngưỡng của Module 06 vẫn áp | 1.6, 10.1, 14 | — |
| Q-208 | "Quản lý tạm trú" là gì | Khai báo tạm trú, thông báo lưu trú với cơ quan công an cho người cao tuổi nội trú; thêm 6.10 vào Module 02, nhóm "Lưu trú và tạm trú"; Hành chính thực hiện, hệ thống ghi nhận và nhắc hạn | 1.6, 2.3, 2.4, BR-M02-11 → 14, 6.10, 19.3, 23, Phụ lục 25 → 28 | — |
| Q-209 | Tài sản có khác kho không | Có. Thêm tài sản của viện (7.7): xe đưa đón, giường, thiết bị lớn; mỗi tài sản thuộc một bộ phận quản lý (Q-284) | 1.2, 1.6, 2.3, 2.4, BR-M03-15 → 18, 7.7, 19.3, Phụ lục 25 → 28 | — |
| Q-210 | Có quản lý kho nguyên liệu nấu ăn không; ai quản lý kho | *(Bỏ theo Q-392)* Không. Hệ thống không quản lý kho nguyên liệu; bộ phận Bếp mua nguyên liệu bằng yêu cầu mua sắm (15.10); giữ ranh giới 1.2 | 1.2, 1.6, 2.3, 2.4, BR-M08-17 → 20, 12.7, 19.3, Phụ lục 25 → 28 | — |
| Q-211 | Số dư, giao dịch tiền, chuyển khoản; ai báo khi sắp hết tiền | Mỗi người cao tuổi có sổ số dư (xem trên hồ sơ); Kế toán ghi thu chi, ghi nhận chuyển khoản bằng tay (không kết nối ngân hàng; sửa theo Q-385); chốt bảng chi phí tự trừ số dư; hệ thống tự báo người đại diện và Kế toán khi sắp hết tiền (BR-M11-13) | 1.2, 2.3, 2.4, 6.5, 15.1, BR-M11-10 → 15, 15.9, 17, 18.4, 18.5, 19.3, 20, 23, Phụ lục 25 → 28 | — |
| Q-212 | Có thêm actor Kế toán không | Có, vai trò Kế toán (AC-14): thu cọc (UC-12), thu chi, xuất sao kê, xuất file kế toán (UC-64, chuyển từ Hành chính) | 2.3, 6.5, 15.6, 15.9, 19.3, 23, Phụ lục 26, 27 | — |
| Q-213 | Nguyện vọng về nhà hay điều trị tích cực khi nguy kịch | Khảo sát nguyện vọng khi tiếp nhận (5.2); Bác sĩ ghi dấu nguy kịch, hệ thống tạo cảnh báo Khẩn cấp, báo gia đình, xác nhận lại nguyện vọng rồi thực hiện lựa chọn (9.5, BR-M05-15, 16) | 2.4, 5.2, 9.5, BR-M05-15, 16, 19.3, Phụ lục 26 → 28 | — |
| Q-214 | Điều dưỡng làm việc của Nhân viên chăm sóc | Điều dưỡng có mọi quyền T của Nhân viên chăm sóc; chiều ngược lại không. Thay phần "trưởng đoàn là Trưởng tầng hoặc Nhân viên chăm sóc; Điều dưỡng đi cùng chỉ Báo thiếu người" của Q-161 và phần "người phụ trách buổi" của Q-175 | 2.3, 2.4, 8.8, 8.9, 19.3, Phụ lục 27, BF-15 | 014 (đồng bộ 2026-09-28) |
| Q-215 | Căn cứ và cách áp khai báo cư trú cho người cao tuổi nội trú | Đăng ký tạm trú khi tổng thời gian lưu trú dự kiến (cộng dồn từ ngày bắt đầu hợp đồng đầu tiên, gồm cả gia hạn) từ CFG-M02-11 trở lên; dưới đó thì thông báo lưu trú. Người thường trú cùng xã/phường với viện (Hành chính xác nhận) luôn thông báo lưu trú. Gia hạn hợp đồng khi chỉ có thông báo lưu trú thì khai báo lại, kể cả khi vẫn dưới ngưỡng. Bán trú không khai báo; hạn khai báo CFG-M02-12; không chặn Hoàn tất tiếp nhận (theo mặc định đề xuất). Vẫn nên nhờ tư vấn pháp lý đối chiếu Luật Cư trú 2020 (Luật số 68/2020/QH14, sửa đổi bởi Luật số 118/2025/QH15 từ 01/7/2026) và văn bản hướng dẫn trước khi vận hành | 6.10, BR-M02-11, BR-M02-14, BF-01 | 018 |
| Q-216 | Giá trị pháp lý của phiếu nguyện vọng cuối đời | *(Sửa theo Q-468: bỏ việc Bác sĩ ghi nhận năng lực trên phiếu)* Mẫu do viện ban hành, bắt buộc bản ký scan. Người cao tuổi còn đủ năng lực tự ký, không còn thì người đại diện ký (người đại diện của người bệnh, Q-348); ý kiến khác nhau thì theo ý người cao tuổi, ý kiến gia đình ghi chú; Bác sĩ ghi nhận việc còn đủ năng lực | 5.2, BF-01, BF-17 | — |
| Q-217 | Ghi nhận nguyện vọng cuối đời khi tiếp nhận | *(Sửa theo Q-468: Hành chính cũng ghi khi Đang tiếp nhận, phiếu có hiệu lực ngay)* Bác sĩ hoặc Điều dưỡng ghi cùng hồ sơ sức khỏe ban đầu; không chặn Hoàn tất tiếp nhận; cảnh báo và nhắc mỗi CFG-M01-06 như bản đồng ý | 5.2, 19.3, UC-82, BF-01 | — |
| Q-218 | Người ghi dấu nguy kịch; thực hiện lựa chọn "đưa về nhà" | Bác sĩ ghi, gỡ; không có Bác sĩ trực thì Điều dưỡng ghi dấu tạm, mọi Bác sĩ đang hoạt động được báo để xác nhận. "Đưa về nhà" là Cho tạm vắng lý do "về nhà theo nguyện vọng cuối đời"; Hành chính lập hồ sơ kết thúc lưu trú khi gia đình quyết định | 9.5, 19.3, UC-83, Phụ lục 27 ³¹, BF-17 | — |
| Q-219 | Tiền cọc, số dư âm và mua hộ | Tiền cọc theo dõi riêng, không cộng vào số dư, hoàn hoặc cấn trừ khi kết thúc lưu trú; số dư thấp hoặc âm không chặn chăm sóc, thuốc, suất ăn; đề nghị mua hộ khi số dư không đủ chỉ mang dấu | 2.4, 6.5, BR-M11-13, 15, BF-16 | — |
| Q-220 | Chi tiết kho nguyên liệu và tài sản | *(Phần kho bỏ theo Q-392.)* Trạng thái tài sản của giường đồng bộ với trạng thái giường. Chuyến đi dùng xe của viện phải có lịch xe trước khi rời viện | 7.7, BR-M03-15, 12.7, 19.3, Phụ lục 27 ³⁴, BF-15; Người lập phiếu kiểm kê theo Q-233 | — |
| Q-221 | Điều dưỡng có được tính vào dòng phủ tối thiểu của Nhân viên chăm sóc không | *(Bỏ theo Q-397)* Không; phủ tối thiểu tính theo vai trò hệ thống, mỗi người một dòng (Q-181, Q-188); tỷ lệ phục vụ đã tính cả hai vai trò | 2.4 | — |
| Q-222 | Quyết toán số dư và tiền cọc có là điều kiện kết thúc lưu trú không | Có, và được Quản lý viện duyệt ngoại lệ; khi qua đời, là một mục của danh sách việc sau qua đời | 5.6, 6.8, BF-10, BF-11 | — |
| Q-223 | Phí lưu trú một ngày của hợp đồng bán trú khi tính số ngày còn đủ tiền | Bán trú giá tháng: giá tháng ÷ số ngày của tháng hiện tại; bán trú giá buổi: giá buổi × số buổi có lịch trong 7 ngày tới ÷ 7 | BR-M11-13 | 017 |
| Q-224 | Số dư khác 0 sau khi hồ sơ đã ở trạng thái cuối | Ghi giao dịch bình thường; nhắc Kế toán mỗi CFG-M02-09 tới khi số dư về 0; không mở lại hồ sơ (tương tự Q-134) | 6.8, BR-M11-13 | 017, 004 |
| Q-225 | Sổ số dư, sổ tiền cọc mở khi nào; trạng thái đặt cọc tính thế nào | *(Sửa theo Q-471: hợp đồng mới luôn đặt cọc, khoản cọc hệ thống tính)* Mở khi hợp đồng đầu tiên chuyển Chờ ký để thu cọc lúc ký; trạng thái đặt cọc dẫn xuất từ sổ cọc (Không yêu cầu / Chưa đáp ứng / Đã đáp ứng), không có lệnh xác nhận; hợp đồng hủy trước khi Hiệu lực hoặc Hủy tiếp nhận thì Kế toán lập hoàn cọc có duyệt, được nhắc mỗi CFG-M02-09 | 2.4, 6.5, 15.9, BF-01, BF-16 | 017, 004 |
| Q-226 | Kiểm soát tiền mặt của Kế toán | *(Bỏ theo Q-385)* Hệ thống không cấp số phiếu, không chốt quỹ ngày; quỹ tiền mặt do phần mềm kế toán quản lý | 15.9, BR-M11-16 | 017 |
| Q-227 | Một lần chuyển khoản gộp tiền cọc và tiền nộp, hoặc của hai người cao tuổi | *(Sửa theo Q-385)* Kế toán ghi thành nhiều giao dịch cùng mã giao dịch ngân hàng; không còn cặp điều chỉnh chuyển tiền | BR-M11-12, 15.9 | 017 |
| Q-228 | Cách tính và cách báo tình trạng số dư | Trừ tổng chi phí chưa chốt của mọi bảng chưa chốt; chiều tốt lên không báo ngay; thông báo chia phần theo Q-105, người đại diện không có quyền xem chi phí chỉ nhận phần "chung" | BR-M11-13; Báo khi nộp đủ theo Q-252 | 017, 010 |
| Q-229 | Hoàn tiền giữa kỳ và kiểm tra lúc duyệt | Không vượt số dư − chi phí chưa chốt khi chưa ở trạng thái cuối; kiểm tra lại số tiền, người nhận lúc duyệt; giao dịch cần duyệt có thêm trạng thái Đã hủy | BR-M11-14, 15.9 | 017 |
| Q-230 | Bảng bổ sung chưa chốt có chặn quyết toán số dư và tiền cọc không | Không, nhất quán với Q-134 | 6.8 | 017, 004, 010 |
| Q-231 | Ai, sự kiện nào chuyển trạng thái lịch xe | Chuyến đi ngoài viện: hệ thống chuyển Đang dùng khi người đầu tiên được điểm danh rời viện, Đã hoàn thành khi "Kết thúc điểm danh về", Đã hủy khi chuyến bị hủy, dời theo chuyến; việc khác: người đặt hoặc Quản lý viện ghi xuất phát, trả xe | 7.7, UC-90, BF-15 | 019, 014 |
| Q-232 | Báo hỏng giường đang có người | Vẫn ghi hư hỏng với dấu "chờ chuyển người", trạng thái không đổi, nhắc Trưởng tầng chuyển người mỗi CFG-M03-02; giường trống thì báo hỏng lại mới đổi trạng thái | BR-M03-15, UC-89, Phụ lục 25; Mức ảnh hưởng, gỡ dấu khi còn người theo Q-245 | 019, 003 |
| Q-233 | Ai lập phiếu kiểm kê kho nguyên liệu | *(Bỏ theo Q-392)* Không còn phiếu kiểm kê kho nguyên liệu | 12.7, BR-M08-19, 19.3, UC-92, Phụ lục 27 ³⁴ | 019 |
| Q-234 | Ai ra lệnh đổi trạng thái Đang bảo trì, Không sử dụng của giường | Chỉ lệnh trên tài sản của giường (019): Báo hỏng, Đưa vào bảo trì → Đang bảo trì; bảo trì đạt → theo phân bổ (Trống); Thanh lý → Không sử dụng, trạng thái cuối của giường. Giường không có lệnh riêng để đặt hai trạng thái này | 7.2, BR-M03-13, BR-M03-15; Tạm ngừng không vì hỏng theo Q-246 | 003, 019 |
| Q-235 | Giường mang dấu "chờ chuyển người" khi đã trống | Không nhận phân bổ mới, không kích hoạt BR-M02-01; nhắc Trưởng tầng báo hỏng lại mỗi CFG-M03-02; Trưởng tầng (tầng mình) hoặc Quản lý viện gỡ dấu kèm lý do. Phân bổ tương lai đã có khi gắn dấu được giữ; Hành chính và Trưởng tầng được báo kèm danh sách người bị ảnh hưởng; tới giờ bắt đầu mà dấu còn thì phân bổ chưa bắt đầu, như giường chưa xác nhận sẵn sàng (Q-40); báo hỏng lại thì phân bổ tương lai chuyển Đã hủy như Q-51, gỡ dấu thì chạy tiếp. | 7.2, BR-M03-01, BR-M03-06, BR-M03-15 | 003, 019, 004 |
| Q-236 | Chuyến đi đang diễn ra gia hạn giờ về khi lịch xe Đang dùng | Giờ về dự kiến của lịch xe dời theo; chồng lịch kế tiếp cùng xe không chặn gia hạn, báo Quản lý viện và người đặt lịch kế tiếp | 7.7, BR-M03-16, DBR-32, BF-15 | 019, 014 |
| Q-237 | Quan hệ giữa Ngừng hiệu lực giường, Không sử dụng và Đã thanh lý | Giường không có lệnh Ngừng hiệu lực; ngừng dùng vĩnh viễn chỉ bằng Thanh lý tài sản (giường Không sử dụng). Phòng chỉ Ngừng hiệu lực khi mọi giường đã Không sử dụng | 7.1, 7.2; Thêm Tạm ngừng sử dụng theo Q-246 | 003, 019 |
| Q-238 | Thứ tự tạo giường và tài sản giường | Lệnh tạo giường tự ghi tăng tài sản loại giường ở Sẵn sàng trong cùng một lần; Quản lý viện bổ sung thông tin tài sản sau | 7.1, 7.7, DBR-32 | 003, 019 |
| Q-239 | Dời chuyến làm lịch xe chồng lịch khác | Chặn lệnh dời chuyến, lý do "xe đã có lịch khác" | 8.9, BR-M03-16 | 014, 019 |
| Q-240 | Mọi bản ghi rời viện của chuyến bị Hủy ghi nhận | Chuyến quay về Đã lên lịch, lịch xe quay về Đã đặt, bỏ thời điểm xuất phát thực tế | 8.9, 7.7, BF-15 | 014, 019 |
| Q-241 | "Hợp đồng đầu tiên" khi tính mốc khai báo tạm trú | Đầu chuỗi hợp đồng nối tiếp không gián đoạn trong cùng hồ sơ; có khoảng trống hoặc hồ sơ mới (Q-12) thì tính lại | 6.10, BR-M02-11 | 018, 004 |
| Q-242 | Lệnh "Đưa vào sử dụng tại vị trí" với tài sản loại giường | Không áp; tài sản giường chỉ có Sẵn sàng, Hỏng, Đang bảo trì, Đã thanh lý; việc có người lấy theo phân bổ | 7.7 | 019, 003 |
| Q-243 | Chuyển giường đã có lịch sử sang phòng khác | Vị trí tài sản giường luôn là phòng của giường; chỉ đổi khi giường chưa từng có phân bổ; có lịch sử thì tạo giường mới và Thanh lý giường cũ | 7.7, 7.1 | 019, 003 |
| Q-244 | Hồ sơ cá nhân có tách địa chỉ thường trú không | Tách hai trường: địa chỉ thường trú (theo giấy tờ định danh) và địa chỉ liên hệ; địa chỉ thường trú là căn cứ xác nhận "thường trú cùng xã/phường" (6.10) | 5.1, 6.10 | 001, 018 |
| Q-245 | Báo hỏng giường đang có người có phân mức không | Người báo chọn mức ảnh hưởng. "Mất an toàn": thêm thông báo Khẩn cấp cho Trưởng tầng và Người phụ trách ca, chuyển người bằng chuyển giường lý do y tế/an toàn (Q-44). "Không mất an toàn": như Q-232. Cả hai mức: Trưởng tầng (tầng mình) hoặc Quản lý viện gỡ dấu "chờ chuyển người" với lý do "đã sửa tại chỗ" ngay khi giường còn người. Sửa Q-232 | BR-M03-15, 17 (mức thông báo) | 019, 003, 009 |
| Q-246 | Tạm ngừng dùng giường không vì hỏng | Thêm trạng thái giường Tạm ngừng sử dụng, đổi bằng lệnh trên giường (không qua tài sản), chỉ Quản lý viện, bắt buộc lý do; chỉ từ Trống, không có phân bổ tương lai, không mang dấu "chờ chuyển người"; Sử dụng lại qua Chờ sẵn sàng rồi về Trống và kích hoạt BR-M02-01 (Q-261); bảo trì trong lúc tạm ngừng xong thì quay về Tạm ngừng sử dụng; không tính vào tổng giường có thể dùng. Sửa Q-237, Q-234 | 7.2, BR-M03-01, BR-M03-15, 18.5, Phụ lục 27 ³⁵; phòng theo Q-260 | 003, 019, 016 |
| Q-247 | Thuốc gia đình gửi sắp hết: nhắc một lần có đủ không | *(Bỏ theo Q-393)* Không có mốc nhắc tự động; Điều dưỡng báo gia đình bằng lệnh "Báo gia đình sắp hết" | BR-M07-11, 17, Phụ lục 25 | 006, 009 |
| Q-248 | Cảnh báo "đã leo thang tối đa" chưa ai tiếp nhận | Không thêm cấp; nhắc lại mức Trung bình cho Quản lý viện và Trưởng tầng của tầng, mỗi khoảng bằng thời hạn tiếp nhận của mức (CFG-M05-01; mức Nhẹ là hết ca), tới khi có người tiếp nhận | 9.4, BR-M05-01, 17 | 007, 009 |
| Q-249 | Nhiều người đại diện khi thay đổi quyền, danh sách đón | Xác nhận của một người đại diện vẫn đủ; khi yêu cầu BR-M10-07 có hiệu lực, các người đại diện Hiệu lực còn lại (trừ người lập, người xác nhận) nhận thông báo mức Nhẹ | BR-M10-07, 17 | 012, 009 |
| Q-250 | Bác sĩ có được bỏ cờ nguy cơ đề xuất không | Không còn áp dụng, thay bằng Q-281 | — | — |
| Q-251 | Mua hộ vượt số đã đồng ý | Vượt không quá CFG-M11-06 (\[10%\]), hoặc số thực tế không quá CFG-M11-02: như Q-137. Vượt hơn: Hành chính xin đồng ý bổ sung, cần đồng ý của người đại diện hoặc Quản lý viện duyệt trước khi ghi đã mua; riêng thuốc, vật tư y tế mua gấp được ghi trước, mang dấu, Quản lý viện duyệt kèm lý do, báo người đại diện. Sửa Q-137 | BR-M11-07, Phụ lục 25 | 010, 012 |
| Q-252 | Báo người đại diện khi đã nộp đủ | Giao dịch nộp tiền làm số ngày còn đủ tiền vượt ngưỡng thì tính lại ngay, dừng nhắc, báo người đại diện mức Nhẹ (phần "chung" với người không có quyền xem chi phí); biến động tốt lên khác vẫn không báo ngay. Sửa một phần Q-228 | BR-M11-13, 17, BF-16 | 017, 009 |
| Q-253 | Người cao tuổi tự nhận lại đồ của mình | Không cần xác nhận người nhận khác khi đồ không thuộc loại "cần đồng ý khi giao sử dụng" (tiền mặt, trang sức theo BR-M12-06); người trả vẫn theo BR-M12-04. Sửa Q-149 | 2.4, 16.4, BR-M12-04, BF-14 | 013 |
| Q-254 | Ai kiểm tra chất lượng khi Trưởng tầng không có trong ca | Người phụ trách ca của tầng ghi được kết quả trong ca mà Trưởng tầng được giao không có tên; công việc của chính Người phụ trách ca không vào mẫu; báo cáo ghi người kiểm tra. Sửa một phần Q-163, Q-168 và câu "Người phụ trách ca không có quyền này" | BR-M04-23, 19.3, Phụ lục 27 ³⁶, BF-15 | 014, 016 |
| Q-255 | Bác sĩ bỏ cờ đề xuất khi cờ đó đang gắn từ trước | Không còn áp dụng, thay bằng Q-281 | — | — |
| Q-256 | Báo hỏng giường "mất an toàn" khi tầng hết giường Trống phù hợp | Thông báo Khẩn cấp gửi thêm Quản lý viện và Hành chính, kèm danh sách giường Trống phù hợp ở tầng khác; không thêm trạng thái hay lệnh. Bổ sung Q-245 | BR-M03-15, 17, BF-05 | 019, 003, 009 |
| Q-257 | Nộp tiền nhưng chưa đủ để số dư về bình thường | Mọi giao dịch nộp tiền của người đang ở "sắp hết tiền", "còn nợ" đều báo người đại diện mức Nhẹ "đã ghi nhận khoản nộp" kèm tình trạng sau khi nộp; chưa đủ thì chu kỳ nhắc giữ nguyên; người đang bình thường thì không báo. Bổ sung Q-252 | BR-M11-13, 17, BF-16 | 017, 009 |
| Q-258 | Điều dưỡng có trả đồ thẳng cho người cao tuổi theo Q-253 không | Có, với đồ không có giá trị: người cao tuổi thuộc ngoại lệ Q-253 là người có quyền nhận với đồ của chính mình; Hành chính trả mọi đồ. Làm rõ Q-253, Q-153 | BR-M12-04, 16.4 | 013 |
| Q-259 | CFG-M11-06 tính trên số nào sau khi đã có đồng ý bổ sung | Trên số của lần đồng ý hoặc duyệt có hiệu lực gần nhất; không giới hạn số lần xin bổ sung; mỗi lần được lưu. Làm rõ Q-251 | BR-M11-07 | 010 |
| Q-260 | Phòng có mọi giường Tạm ngừng sử dụng có Ngừng hiệu lực được không | Không; giữ Q-237 (chỉ khi mọi giường Không sử dụng). Đóng phòng tạm thời bằng cách tạm ngừng mọi giường của phòng. Làm rõ Q-246 | 7.1 | 003 |
| Q-261 | Sử dụng lại giường Tạm ngừng sử dụng có cần xác nhận sẵn sàng không | Có; giường chuyển Chờ sẵn sàng, Trưởng tầng hoặc Người phụ trách ca xác nhận sẵn sàng (hạn CFG-M03-04) thì về Trống và kích hoạt BR-M02-01 | 7.2, BR-M03-09, BF-05 | 003 |
| Q-262 | Thế nào là "ca không có Trưởng tầng được giao" | Trưởng tầng được giao không có tên trong lịch ca đã công bố, hoặc có tên nhưng đã được ghi nhận vắng ca / nghỉ đột xuất đã duyệt; quyền của Người phụ trách ca bắt đầu từ lúc đó; không tự ghi kết quả cho công việc của chính mình. Làm rõ Q-254 | BR-M04-23, BF-15 | 014, 002 |
| Q-263 | Người phụ trách ca kiểm tra chất lượng thì thấy gì | Chỉ danh sách kiểm tra chất lượng của ca mình phụ trách và số mục còn chờ; không thấy nhóm chỉ tiêu chất lượng, tỷ lệ Đạt theo nhân viên, báo cáo chất lượng. Giữ Q-195 | 18.7 | 016, 014 |
| Q-264 | Số ngày thuốc gia đình gửi rơi qua cả hai mốc nhắc cùng lúc | *(Bỏ theo Q-393)* Không còn mốc nhắc tự động | BR-M07-11 | 006 |
| Q-265 | Tiêu chí mức ảnh hưởng khi báo hỏng giường và điều kiện gỡ dấu | "Mất an toàn": có thể làm người nằm ngã, kẹt, bị thương, hoặc mất chức năng mà việc chăm sóc đang cần; không chắc thì chọn "mất an toàn". Gỡ dấu "đã sửa tại chỗ" ở mức này bắt buộc ghi nội dung đã sửa và người, đơn vị sửa. Làm rõ Q-245 | BR-M03-15, 7.7 | 019, 003 |
| Q-266 | Lần nhắc lại cảnh báo "đã leo thang tối đa" có là leo thang không | Không; không đổi cấp, không vào lịch sử leo thang và chỉ tiêu số lần leo thang; chỉ ghi lịch sử nhắc. Mức Nhẹ nhắc khi hết mỗi ca, không thay bàn giao. Làm rõ Q-248 | 9.4 | 007, 016 |
| Q-267 | Tập người đại diện được báo theo Q-249 xét lúc nào | Sau khi yêu cầu có hiệu lực; người bị thôi và người vừa được thêm chỉ nhận thông báo kết quả với tư cách người bị tác động. Làm rõ Q-249 | BR-M10-07 | 012 |
| Q-268 | Thông báo "đã ghi nhận khoản nộp": thời điểm, dừng nhắc, giao dịch bị đảo | Chuyển khoản tính lúc Kế toán ghi nhận; vẫn gửi khi đang "dừng nhắc"; điều chỉnh giảm khoản nộp được duyệt thì tính lại ngay (sửa theo Q-385), tình trạng xấu đi báo như lần chuyển mới, không có thông báo thu hồi. Làm rõ Q-252, Q-257 | BR-M11-13 | 017 |
| Q-269 | Căn cứ của ngoại lệ mua gấp và vòng đời lần đồng ý bổ sung | Mua gấp chỉ với mục thuộc loại thuốc, vật tư y tế của danh mục và có tên Bác sĩ hoặc Điều dưỡng yêu cầu. Lần bổ sung theo quy tắc như lần đầu; Hành chính rút được yêu cầu bổ sung khi chưa có quyết định. Làm rõ Q-251 | BR-M11-07 | 010 |
| Q-270 | Đổi Người phụ trách ca giữa ca; ca không có ai kiểm tra chất lượng | Loại khỏi mẫu xét theo người giữ nhiệm vụ lúc công việc hoàn thành, không xét lại. Ca không có Trưởng tầng lẫn Người phụ trách ca: mẫu vẫn lập, mục quá hạn ghi lý do "ca không có người kiểm tra". Làm rõ Q-254, Q-262 | BR-M04-23 | 014 |
| Q-271 | Nền tảng dùng chung: kích hoạt lại danh mục, ngày hiệu lực, yêu cầu không còn người duyệt, áp dụng bù, nhật ký, lưu giữ | Kích hoạt lại mục danh mục trừ khi trùng tên mục đang Hiệu lực; ngày hiệu lực là ngày lịch, từ 00:00; không còn ai có quyền duyệt thì báo Quản lý viện ngay ở mốc CFG-M15-05; thứ tự áp dụng bù theo ngày hiệu lực; ẩn trường "lý do" của nhật ký khi có trường bị ẩn; dữ liệu gắn hồ sơ lưu theo CFG-M15-03, không gắn hồ sơ theo CFG-M15-04; hủy yêu cầu Nháp cần lý do | 1.5, 6.6, 19.4, BR-M15-06 → BR-M15-13 | 000 |
| Q-272 | Hồ sơ sức khỏe ban đầu và đánh giá: danh mục dị ứng, bản nháp đánh giá, dấu "chờ kiểm tra" | Mức độ dị ứng và nguồn thông tin là danh mục cấu hình được; mỗi người tối đa một lần đánh giá Nháp, có lệnh "Hủy nháp"; mục dị ứng mang dấu "chờ kiểm tra" khi kiểm tra chưa chạy được | 5.2, 5.3, BR-M01-11 → BR-M01-13 | 001 |
| Q-273 | Tài khoản và phân quyền: quan hệ người thân chấm dứt, phiên theo thiết bị, tra cứu quyền, hiệu lực thay đổi quyền, thứ tự thu hẹp, phạm vi hành nghề, kết quả đồng bộ | Theo bảy điểm (a) → (g) ở cuối mục 19.2 | 19.1, 19.2, BR-M15-14 → BR-M15-20 | 002 |
| Q-274 | Phòng và giường: trở về khi giường đã giải phóng, phạm vi phân bổ ban đầu của Trưởng tầng, bác sĩ chỉ định, số giường thực tế, phân bổ tương lai không còn hợp lệ, đính chính phân bổ, đổi khung giờ khu nghỉ bán trú | Theo BR-M03-19 → BR-M03-25 (7.6); CFG-M03-02 dùng thêm cho nhắc "chưa có giường" | 7.3, 7.4, 7.6, Phụ lục 25 | 003, 007 |
| Q-275 | Tiếp nhận và lưu trú: lệnh cập nhật lượt đăng ký, đổi lịch đến bán trú, "Quản lý quyết định" từ ngày vắng thứ nhất, đính chính lượt vắng, quyền xem nguyên nhân tử vong, chạy bù, lượt trống | Theo bảy điểm (a) → (g) ở cuối mục 6.8; quyền xem nguyên nhân tử vong ghi ở cuối 19.3 | 6.1 → 6.8, 19.3, BR-M02-15 → BR-M02-21 | 004 |
| Q-276 | Chăm sóc hằng ngày: nguồn thứ ba của yêu cầu xem xét kế hoạch, công việc kiểm tra đầu ca và giám sát, hai chế độ CFG-M04-01, chạy bù, ngoại tuyến, gán lại công việc, nhắc quá hạn | Theo bảy điểm (a) → (g) ở cuối mục 8.7; BR-M04-20 thêm nguồn "phụ lục đổi mức chăm sóc". Phần sinh công việc (hai chế độ CFG-M04-01, chạy bù) và yêu cầu xem xét kế hoạch thay bằng Q-306 | 8.1 → 8.7, BR-M04-20, BR-M04-24 → BR-M04-29 | 005, 004 |
| Q-277 | Thuốc: hủy thay đổi liều, căn cứ từ cơ sở kê, nhóm dữ liệu và đính chính phiếu đối chiếu, lô gắn nhiều đơn, hoàn trả, "nghi dùng trùng liều", tầng không có điều dưỡng, thuốc mang theo | Theo tám điểm (a) → (h) ở cuối mục 11.5; không kiểm tra tương tác thuốc – thuốc và liều tối đa | 11.1 → 11.5, BR-M07-15 → BR-M07-23 | 006, 007 |
| Q-278 | Sự cố và cảnh báo: sự cố cơ sở vật chất, người nghi nhiễm không phải người cao tuổi, người phụ trách khi vắng mặt, biện pháp hồi sức, hủy sự cố từng Khẩn cấp, dừng gọi điện khi hạ mức, vùng khoanh vùng, danh sách tiếp xúc, chạy bù leo thang, sự cố hủy đã nêu trong bản tin | Theo mười điểm (a) → (k) ở cuối mục 9.6. Người nghi nhiễm là nhân viên hoặc người thân nằm ngoài phạm vi | 9.3 → 9.6, 10.4, BR-M05-17 → BR-M05-26 | 007, 009, 012 |
| Q-279 | Nhân sự và ca trực: ca tối đa 24 giờ, đổi Người phụ trách ca khi bàn giao dở, tỷ lệ phục vụ, phân công tạo phạm vi, danh sách "còn phân công", nghỉ dài ngày; sửa câu chữ 2.4 và BR-M09-02 | Theo sáu điểm (a) → (f) ở cuối mục 13.5. Mục 2.4 bỏ "thường là trưởng tầng hoặc điều dưỡng"; BR-M09-02 tính theo ca. Phụ lục 27 dòng "Ngưỡng cảnh báo": Trưởng tầng "P" cho khớp 19.3 | 13.2 → 13.5, 2.4, BR-M09-02, Phụ lục 27, BR-M09-12 → BR-M09-17 | 008, 003, 007 |
| Q-280 | Có dùng thang điểm chuẩn và quy đổi tự động để đề xuất mức chăm sóc cho Bác sĩ không | Không. Bỏ thang điểm (Barthel, MMSE, Morse, Braden), bảng quy đổi và hoạt động mẫu. Bác sĩ xem hồ sơ sức khỏe ban đầu và chỉ số đo, ghi nhận xét đánh giá và chọn mức chăm sóc; kế hoạch chăm sóc lập tay. Thay Q-02 | 5.3, BR-M01-09, 8.1, Phụ lục 25 → 28, BF-01 | 001, 005 |
| Q-281 | Có giữ cờ nguy cơ (ngã, loét, đi lạc) không | Không. Bỏ cờ nguy cơ; phần "lưu ý chăm sóc" của nhận xét đánh giá gần nhất hiện trên checklist và thẻ thông tin khẩn cấp. Bỏ điều kiện cờ đi lạc ở "được tự về", tự giữ, tự nhận lại đồ, người đi cùng kèm riêng; không có cơ chế thay thế. Thay Q-13, Q-250, Q-255; sửa Q-125, Q-155, Q-253 | 2.4, 5.3, BR-M01-10, 8.9, 14.3, 16.4, BR-M12-04, 06, 19.3, Phụ lục 27 ⁵ | 001, 005, 007, 012, 013, 014 |
| Q-282 | Có giữ vai trò Nhân viên vệ sinh và nghiệp vụ vệ sinh không | Không. Bỏ vai trò Nhân viên vệ sinh, lịch vệ sinh, công việc vệ sinh, yêu cầu vệ sinh đột xuất. Giường kết thúc phân bổ chuyển "Chờ sẵn sàng"; Trưởng tầng hoặc Người phụ trách ca "Xác nhận giường sẵn sàng" thì về Trống; người rời giường nghi nhiễm thì bắt buộc xác nhận đã khử khuẩn. Nhân viên vệ sinh vẫn có hồ sơ nhân viên, không có tài khoản; chỉ cấp tài khoản cho chức danh có nghiệp vụ trên hệ thống. Thay Q-41, Q-49, Q-53; sửa Q-40, Q-50, Q-174, Q-261 | 1.6, 2.3, 7.2, 7.5, BR-M03-06, 09, 10, 13, 18, 25, 8.4, BR-M04-01, 23, 13.1, 13.5, BR-M09-06, 19.3, Phụ lục 25 → 28 | 002, 003, 005, 008, 014, 015, 016 |
| Q-283 | Có giữ vai trò Dinh dưỡng viên không | Không. Gộp vào Bác sĩ: Bác sĩ lập bản gán chế độ ăn, xác nhận món ăn, duyệt thực đơn do Nhân viên bếp lập (Q-308), xem lại chế độ ăn khi được báo (Q-307). Bản gán do Bác sĩ lập không cần bước duyệt riêng (BR-M08-03). Sửa Q-33, Q-111, Q-142, Q-145, Q-220 | 2.3, Module 08, 17, 19.3, Phụ lục 26, 27 | 002, 005, 009, 011, 016, 019 |
| Q-284 | Ai quản lý kho, tài sản; Quản lý viện duyệt gì | Mỗi bộ phận (13.1a) tự quản lý kho, tài sản của mình qua Phụ trách bộ phận. Quản lý viện không vận hành kho, tài sản; chỉ thực hiện quyền phê duyệt cấp viện: duyệt yêu cầu mua sắm (15.10), duyệt thanh lý và chuyển tài sản giữa bộ phận, xử lý "Lệch", duyệt kiểm kê khi người lập là Phụ trách bộ phận Bếp; bộ phận tự mua, Kế toán đối chiếu chứng từ. Mỗi bộ phận luôn có một Phụ trách bộ phận, không ai làm thay (Q-292, Q-293). Thêm BR-M11-17 → 20, CFG-M11-07 → 09, UC-94, UC-95, DBR-36. Sửa Q-209, Q-210, Q-220, Q-233 | 1.2, 2.3, 2.4, 7.7, BR-M03-17, 18, 12.7, BR-M08-18, 19, 13.1a, 15.10, 19.3, Phụ lục 25 → 28 | 019, 002, 010, 016, 017 |
| Q-285 | Có tích hợp cổng thanh toán (VNPay) không | Không. Gia đình nộp tiền mặt hoặc chuyển khoản vào tài khoản của viện; Kế toán xác nhận thủ công theo sao kê (15.9, BR-M11-12). Mã QR VietQR chỉ là ảnh chứa số tài khoản và nội dung chuyển khoản, không phải cổng thanh toán. Giữ nguyên Q-211 | 1.2, 15.9, 23 | 012, 017 |
| Q-286 | Bán trú có được ở lại qua đêm không; giá bán trú | Không. Bán trú đến và về trong cùng ngày. Người cần ở lại qua đêm phải thuê giường bằng nội trú ngắn ngày (hợp đồng hoặc phụ lục riêng, phân bổ giường), không ghi là bán trú. Giá bán trú theo dịch vụ đăng ký trong hợp đồng. Người thân ở lại (14.4) không đổi loại hình lưu trú của người cao tuổi | 3.3 | 003, 004, 010 |
| Q-287 | Có giữ cờ "không đủ điều kiện" (chỉ định hạn chế hoạt động, chỉ định tạm) không | Không. Bỏ mọi loại cờ gắn cho người cao tuổi. Đăng ký hoạt động chỉ bị chặn theo số lượng tối đa, khoanh vùng và dấu "nghi nhiễm"; hạn chế hoạt động Bác sĩ ghi trong nhận xét đánh giá. Thay Q-162. Các dấu trạng thái (nghi nhiễm, nguy kịch, chờ chuyển người…) không phải cờ, giữ nguyên | 2.4, 8.8, 8.9, BR-M04-15, 22, 19.3, Phụ lục 25 | 014, 005 |
| Q-288 | Có làm ứng dụng cho người cao tuổi (gọi hỗ trợ, nhắc lịch bằng âm thanh, vị trí, hoạt động trí não) không | Không. Người cao tuổi không là người dùng của hệ thống | — | — |
| Q-289 | Người bán trú chuyển sang nội trú (gồm nội trú ngắn ngày để ở lại qua đêm, Q-286) có phải khai báo tạm trú, lưu trú không | Có. Khi hợp đồng mới hoặc phụ lục đổi loại lưu trú sang nội trú được áp dụng, Hành chính được nhắc lập khai báo ở "Cần khai báo" như khi Hoàn tất tiếp nhận nội trú (Q-306); thời gian lưu trú dự kiến tính từ ngày hiệu lực của phần nội trú. Bổ sung BR-M02-11 | 6.10, BR-M02-11, 3.3, BF-08 | 018, 004 |
| Q-290 | Yêu cầu mua sắm Đã duyệt mà đã có tài sản hoặc kết quả bảo trì gắn vào (phiếu nhập kho bỏ theo Q-392) thì có được Hủy không | Không. Phải ghi đã mua cho phần đã thực hiện để Kế toán đối chiếu tiền với hàng; chỉ Hủy được khi chưa có bản ghi nào gắn với yêu cầu | 15.10, BR-M11-17, 19, BF-18 | 019 |
| Q-291 | Mức độ chăm sóc đang trộn cường độ chăm sóc với nhu cầu cụ thể; có tách không | Có. **Mức chăm sóc** chỉ còn ba mức theo cường độ: Chăm sóc cơ bản, Chăm sóc thường xuyên, Chăm sóc đặc biệt; mỗi người có đúng một mức; mức có trọng số (CFG-M09-12), dùng cho phòng phù hợp, tỷ lệ phục vụ, giá (dịch vụ chăm sóc theo mức, Q-297) và thay đổi lưu trú. **Nhu cầu chăm sóc** là danh mục riêng, mỗi người có không, một hoặc nhiều giá trị (Hỗ trợ vận động, Theo dõi sức khỏe thường xuyên, Phục hồi sau tai biến, Phục hồi chức năng khác); Bác sĩ chọn khi đánh giá; không có trọng số, không tham gia điều kiện phân bổ phòng; đổi nhu cầu không cần yêu cầu thay đổi lưu trú; điều dưỡng phụ trách được báo xem xét kế hoạch chăm sóc (Q-296, Q-306) | Mục 4, 5.3, BR-M01-09, CFG-M09-12, BF-01 | 001 |
| Q-292 | Bộ phận chưa có Phụ trách bộ phận thì ai thực hiện các lệnh của Phụ trách bộ phận (13.1a) | Không ai làm thay; bỏ quyền làm thay của Quản lý viện. Mỗi bộ phận luôn có đúng một Phụ trách bộ phận có tài khoản đang hoạt động. Quản lý viện đổi Phụ trách bộ phận thì chỉ định người mới trong cùng lệnh; nhân viên đang là Phụ trách bộ phận chỉ bị Cho nghỉ việc, khóa tài khoản hoặc chuyển bộ phận khi lệnh đó chỉ định luôn người thay. Bộ phận mới tạo chưa có Phụ trách bộ phận thì các lệnh tài sản, yêu cầu mua sắm của bộ phận bị chặn và Quản lý viện được nhắc. Quản lý viện chỉ thực hiện quyền phê duyệt cấp viện (Q-284). Sửa Q-284 | 2.4, 13.1a, 19.3, Phụ lục 27 ³⁷, BF-18 | 019, 008, 002 |
| Q-293 | Kế toán đang là Phụ trách bộ phận Hành chính – Kế toán có được lập yêu cầu mua sắm không (chú thích ³⁸ khác BR-M11-19) | Không. Kế toán không được giao nhiệm vụ Phụ trách bộ phận; Phụ trách bộ phận Hành chính – Kế toán là nhân viên vai trò Hành chính. Giữ nguyên BR-M11-19 (Kế toán không lập, không duyệt yêu cầu mua sắm). Bỏ phần "Kế toán đang là Phụ trách bộ phận" ở chú thích ³⁸. Sửa Q-284 | 2.4, 13.1a, BR-M11-19, Phụ lục 27 ³⁸, BF-18 | 019, 017 |
| Q-294 | Kế toán đối chiếu yêu cầu mua sắm loại tài sản thế nào khi nguyên giá không bắt buộc (7.7, BR-M11-19) | Ghi tăng tài sản gắn yêu cầu mua sắm (BR-M11-17) bắt buộc nhập nguyên giá; tổng nguyên giá các tài sản gắn yêu cầu là số đối chiếu với chứng từ. Tài sản được tặng, chuyển từ nơi khác vẫn không bắt buộc nguyên giá. Sửa Q-284 | 7.7, BR-M11-19 | 019 |
| Q-295 | Trường hợp "viện đưa về" người bán trú (14.3) | Có. Bản ghi đón có thêm loại "Viện đưa về". Người đưa về là người có quyền Điểm danh về bán trú (Hành chính, Nhân viên chăm sóc, Q-121; Điều dưỡng, Q-214) và thực hiện quy trình đón tại nơi bàn giao: chọn người nhận thuộc danh sách được phép đón (hoặc có ngoại lệ đón Hiệu lực, BR-M10-03), xác minh danh tính, ghi thời điểm bàn giao. Trạng thái có mặt chuyển Đã về khi ghi bàn giao; chưa bàn giao được thì vẫn Có mặt, và các quy tắc chặn đón, ngoại lệ đón, quên điểm danh về áp như khi đón tại viện. Dùng xe của viện thì có lịch xe (7.7). Phí (nếu có) theo dịch vụ đăng ký trong hợp đồng (6.4) | 3.4, 14.3, UC-58, BF-02, BF-12 | 012, 005, 019 |
| Q-296 | Đánh giá lại chỉ đổi nhu cầu chăm sóc (mức giữ nguyên) có tạo yêu cầu xem xét kế hoạch chăm sóc không | Không tạo yêu cầu (Q-306); điều dưỡng phụ trách được báo. Lần đánh giá lại được xác nhận có mức chăm sóc hoặc tập nhu cầu chăm sóc khác lần đánh giá Đã xác nhận trước đó thì điều dưỡng phụ trách được báo để xem xét kế hoạch chăm sóc (BR-M04-20, Q-306). Chỉ đổi mức mới cần yêu cầu thay đổi lưu trú (BR-M01-03). Sửa Q-291 | 5.4, BR-M01-09, BR-M04-20, BF-08 | 001, 005 |
| Q-297 | Q-291 nói mức chăm sóc dùng cho giá, nhưng 6.4 chưa có giá theo mức | Danh mục dịch vụ có dịch vụ "chăm sóc" riêng cho từng mức (cơ bản, thường xuyên, đặc biệt), mỗi dịch vụ có đơn giá theo phiên bản (6.4). Hợp đồng đăng ký dịch vụ chăm sóc ứng với mức chăm sóc của hợp đồng (Q-300); đổi mức thì phụ lục đổi luôn dịch vụ chăm sóc theo mức mới (6.6, BR-M02-04). Nhu cầu chăm sóc không có giá; dịch vụ đi kèm (phục hồi…) đăng ký riêng. Sửa Q-291 | 6.4, 6.6, BR-M02-04, BF-08 | 004, 010 |
| Q-298 | Lịch xe "báo người lái" khi hủy, dời lịch, nhưng lái xe có thể không có tài khoản (13.1) | Người lái là hồ sơ nhân viên, có thể không có tài khoản. Hủy, dời lịch thì hệ thống báo người đặt lịch và Phụ trách bộ phận quản lý xe; người lái có tài khoản thì được báo thêm. Người lái không có tài khoản do viện báo ngoài hệ thống | 7.7 | 019 |
| Q-299 | Quản lý viện thuộc bộ phận nào (13.1a ghi mỗi tài khoản nhân viên thuộc đúng một bộ phận) | Quản lý viện không thuộc bộ phận nào và không được giao Phụ trách bộ phận. Tài khoản nhân viên của các vai trò khác thuộc đúng một bộ phận tại một thời điểm | 13.1a | 019, 002 |
| Q-300 | Thực tế gia đình chọn mức chăm sóc cùng loại lưu trú và dịch vụ khi lập hợp đồng, trong khi tài liệu cho Bác sĩ chọn mức khi đánh giá đầu vào | *(Thay bởi Q-470)* Mức chăm sóc của hợp đồng do Hành chính chọn theo thỏa thuận với gia đình khi lập hợp đồng; hợp đồng đăng ký dịch vụ chăm sóc ứng với mức đó. Bác sĩ vẫn đánh giá đầu vào, chọn mức và nhu cầu chăm sóc (BR-M01-09); đánh giá làm trước hay sau khi lập hợp đồng đều được. Mức chăm sóc hiện hành vẫn lấy từ lần đánh giá Đã xác nhận gần nhất. Hoàn tất tiếp nhận bị chặn khi mức của hợp đồng Hiệu lực khác mức hiện hành; Hành chính sửa hợp đồng (Nháp; Chờ ký thì Trả về nháp) hoặc, khi hợp đồng đã Hiệu lực, lập yêu cầu đổi mức và chờ phụ lục được áp dụng. Bác sĩ xác nhận đánh giá đầu vào có mức khác mức của hợp đồng đang có thì Hành chính được báo. Nhu cầu chăm sóc vẫn chỉ do Bác sĩ chọn. Sửa Q-297 | Mục 4, 5.3, 5.6, 6.1, 6.3, 6.4, BR-M01-09, BR-M02-22, BF-01 | 004, 001 |
| Q-301 | Thực tế giường được chọn cùng hợp đồng trước khi Bác sĩ đánh giá đầu vào, nhưng BR-M03-01 kiểm tra mức chăm sóc mà người Đang tiếp nhận chưa có mức hiện hành | *(Sửa theo Q-470: hợp đồng lập sau đánh giá, nên khi chưa có đánh giá chỉ còn kiểm theo mức dự kiến của lượt đăng ký)* Người chưa có mức chăm sóc hiện hành thì BR-M03-01 kiểm tra theo mức của hợp đồng Nháp, Chờ ký hoặc Hiệu lực; chưa có hợp đồng thì theo mức chăm sóc dự kiến của lượt đăng ký. Đánh giá đầu vào được xác nhận với mức mà phòng không cho phép thì phân bổ không bị hủy, mang dấu "phòng không còn phù hợp", Hành chính và Trưởng tầng phụ trách giường được báo; khi phân bổ bắt đầu, điều kiện được kiểm lại theo mức hiện hành | 7.3, BR-M03-01, BF-01 | 003, 004 |
| Q-302 | Mức của thông báo khi đánh giá đầu vào có mức chăm sóc khác mức của hợp đồng (BR-M02-22) | Trung bình cho Hành chính: lệch mức chặn Hoàn tất tiếp nhận, cần xử lý trong ngày (Q-113) | 17, BR-M02-22 | 004, 009 |
| Q-303 | Căn cứ pháp lý nằm rải rác ở 5.1, 6.10 và các dòng Q; khi văn bản thay đổi phải dò từng chỗ | Gom các văn bản pháp lý mà quy tắc dựa vào thành Phụ lục 29 (văn bản, hiệu lực, nội dung áp dụng, BR/CFG/Q dựa vào, người đối chiếu). BR dựa trực tiếp trên văn bản ghi "(Phụ lục 29)". Văn bản thay đổi thì rà các mục ở cột "Quy tắc dựa vào"; đổi quy tắc thì mở Q mới | Phụ lục 29, 5.1, 6.10, 10.4, BR-M01-08, BR-M02-11, BR-M06-05 | — |
| Q-304 | Đồ án không có viện và người vận hành thật để đối chiếu bảng 24.4 | Trong phạm vi đồ án, các dòng của 24.4 được chấp nhận là giả định; spec viết theo các quyết định đã chốt. Việc đối chiếu chỉ thực hiện khi triển khai tại một viện cụ thể. Q-63 là giả định có rủi ro pháp lý (Thông tư 27/2024/TT-BYT) | 24.4 | — |
| Q-305 | Kênh truy cập của nhân viên và người thân khi chọn công nghệ (NFR-10, 26.1 ghi cổng người thân chạy trên trình duyệt) | Mọi chức năng có trên web; nhân viên dùng thêm ứng dụng di động; người thân dùng cổng người thân qua hai kênh: web trên trình duyệt và ứng dụng di động, cùng chức năng, cùng tài khoản và quyền. Ứng dụng di động là một app chung cho nhân viên và người thân (Q-346). Thông báo trong ứng dụng (Q-06) gồm thông báo đẩy trên ứng dụng di động. Không đổi quy tắc nghiệp vụ | NFR-10, 14.6, 17, Phụ lục 26.1 | 002, 009, 012 |
| Q-306 | Hệ thống có tự sinh dữ liệu và công việc (công việc, liều, chi phí, buổi, lịch ca, bàn giao, bản tin, phiếu, khai báo, yêu cầu) không | Không. Mọi bản ghi do actor lập bằng lệnh; hệ thống không gợi ý (Q-307). Giữ: tự chuyển trạng thái theo thời gian; cảnh báo, leo thang, nhắc, thông báo; bản ghi và tác động kèm theo lệnh của actor (chấm dứt hợp đồng, giải phóng giường, hủy công việc, trừ số dư); số liệu tính để hiển thị; kiểm tra và chặn. Cụ thể: (a) Người phụ trách ca lập công việc của ca, sớm nhất CFG-M04-01 trước ca; Trưởng tầng lập được cho mọi ca của tầng, kể cả lập trước; tới giờ ca chưa có công việc thì nhắc; kế hoạch đổi thì báo, không tự hủy hay lập lại; (b) lịch thuốc tính từ đơn Hiệu lực, không lập sẵn bản ghi liều; Điều dưỡng ghi nhận từng liều; (c) Hành chính lập từng khoản chi phí, tham chiếu bản ghi nguồn; khoản điều chỉnh sau chốt do Hành chính lập; (d) Nhân viên bếp thực hiện lệnh Chốt suất từ CFG-M08-01, lệnh lập phiếu bữa ăn; (e) Trưởng tầng tạo buổi từ mẫu lặp; (f) Trưởng tầng hoặc Quản lý viện lập lịch ca từ mẫu xoay ca, được nhắc theo CFG-M09-06; (g) Người phụ trách ca lập bàn giao từ CFG-M09-04; (h) người kiểm tra chất lượng tự chọn công việc để kiểm tra; (i) Điều dưỡng phụ trách lập bản tin; (j) Hành chính lập phiếu kiểm kê đồ gửi, khai báo tạm trú, khai báo gia hạn, khai báo xóa khi được nhắc; (k) Bác sĩ hoặc Điều dưỡng lập phiếu đối chiếu thuốc; (l) Hành chính lập yêu cầu thay đổi lưu trú khi đánh giá lại ra mức khác hoặc chuyển giường gấp sang phòng khác giá, được nhắc theo CFG-M03-02; (m) bỏ yêu cầu xem xét kế hoạch chăm sóc: điều dưỡng phụ trách được báo và quyết định lập phiên bản mới hay không. Bỏ CFG-M04-08, CFG-M04-09, CFG-M07-03; CFG-M04-01, CFG-M08-01, CFG-M09-04, CFG-M09-06, CFG-M10-03 thành mốc lập hoặc mốc nhắc. Sửa Q-21, Q-26, Q-44, Q-52, Q-58, Q-163, Q-189, Q-276, Q-289, Q-296; sửa bởi Q-307 | 1.3, 2.4, 3.3, 3.4, 5.6, 6.8, 6.10, 7.4, 8.3 → 8.5, 8.8, 9.5, 10.1, 11.2, 11.3, 12.5, 13.2, 13.5, 14.5, 15.1 → 15.4, 16.6, 18.4, 19.3, 20, 22, BR-M01-03, BR-M02-11, 13, 14, BR-M04-01 → 03, 08, 18 → 21, 23 → 26, 28, BR-M05-07, 10, BR-M07-01, 07, 09, 14, BR-M08-01, 09, BR-M09-06, 09, BR-M10-04, 08, BR-M11-01, 05, 08, BR-M12-07, Phụ lục 25 → 28, BF-01 → 18 | 001, 004, 005, 006, 007, 008, 010, 011, 012, 013, 014, 015, 016, 018 |
| Q-307 | Sau Q-306, hệ thống còn tự gợi ý, tự đề xuất, tự tạo yêu cầu, tự tạo sự cố hay tự thực hiện lệnh thay actor không | Không. (a) Bỏ mọi gợi ý, đề xuất: công việc của ca, khoản chi phí, mục bàn giao, nội dung bản tin, mẫu kiểm tra chất lượng, danh sách tiếp xúc, hồ sơ chờ khi giường Trống, người thay ca, người phụ trách ca, hoạt động theo sở thích, người tham gia, nâng mức cảnh báo; actor tự lập, hệ thống chỉ kiểm tra. (b) Bỏ yêu cầu do hệ thống tạo: yêu cầu đánh giá lại, yêu cầu bác sĩ xem lại chế độ ăn, yêu cầu quyết định giữ giường, yêu cầu gọi điện, yêu cầu xác nhận lại nguyện vọng; thay bằng thông báo, nhắc, actor ghi kết quả bằng lệnh. (c) Bỏ sự cố do hệ thống tạo (đồ gửi thất lạc, hư hỏng; thiếu người khi về; phục vụ suất có thành phần gây dị ứng): hệ thống cảnh báo hoặc thông báo, nhân viên ghi nhận sự cố; lệnh "Báo thiếu người" là lệnh ghi nhận sự cố. (d) Bỏ việc hệ thống tự thực hiện lệnh Chuyển viện (BR-M05-14). (e) Giữ: cảnh báo do hệ thống tạo và leo thang; bản ghi, tác động kèm theo lệnh của actor; số liệu tính để hiển thị (lịch thuốc, số suất, điểm ưu tiên, số ngày còn đủ tiền, số liệu tổng hợp cho bản tin, số giờ làm); món thay thế và món an toàn chọn theo thứ tự Bác sĩ đặt sẵn (BR-M08-02); chuyển trạng thái theo giờ của kỳ chi phí và suất ăn (Q-333). Bỏ điều kiện chặn chốt bảng chi phí khi còn sự kiện chưa lập khoản. Bỏ CFG-M02-01, CFG-M08-02; CFG-M01-03, CFG-M05-02, CFG-M13-04 thành hạn nhắc. Sửa Q-26, Q-100, Q-103, Q-163, Q-283, Q-291, Q-306 | 1.3, 5.4 → 5.6, 6.2, 8.8 → 8.10, 9.4 → 9.6, 13.2, 13.5, 14.5, 15.1 → 15.3, 16.6, 17.1, 18.3, 18.4, 18.6, 19.3, 20, 23, BR-M01-02, BR-M02-01, 02, 07, 17, 18, BR-M04-01, 03, 08, 09, 11, 17, 22 → 25, BR-M05-03, 07, 10, 14, 16, 22, BR-M07-09, 22, BR-M08-05, 14, BR-M09-06, 09, 11, BR-M10-08, BR-M11-01, 05, 06, 08, BR-M12-02, 03, 07, BR-M13-02, Phụ lục 25, 26, BF-01 → 18 | 001, 004, 005, 006, 007, 008, 009, 010, 011, 012, 013, 014, 015, 016 |
| Q-308 | Ai lập món ăn và thực đơn tuần; ai duyệt | Bác sĩ xác định yêu cầu dinh dưỡng của từng người (bản gán chế độ ăn), danh mục chế độ ăn và món an toàn. Nhân viên bếp lập món ăn (Bác sĩ xác nhận thành phần và chế độ ăn phù hợp trước khi dùng), lập thực đơn tuần, tự xác nhận đã kiểm tra khả năng chế biến, nguyên liệu, suất ăn (hệ thống hiển thị số người theo chế độ ăn, không đối chiếu định lượng; không có tồn kho, Q-392), rồi gửi kiểm tra; Bác sĩ Công bố hoặc Trả lại kèm lý do. Nhân viên bếp đổi món sau công bố, có lý do, kiểm tra tự động, Bác sĩ được báo. Sửa Q-142, Q-283 | 2.3, 12.1, 12.2, BR-M08-07, 08, 16, 19.3, Phụ lục 26, 27, BF-03 | 011 |
| Q-309 | Độ mạnh mật khẩu và thời gian tự đăng xuất | Mật khẩu tối thiểu 8 ký tự, có cả chữ và số (CFG-M15-09). Phiên tự kết thúc khi không thao tác quá CFG-M15-10: web 30 phút, ứng dụng nhân viên 12 giờ, ứng dụng người thân 30 ngày; mỗi thao tác đếm lại từ đầu; chỉ kết thúc phiên, không đổi trạng thái tài khoản | 19.1, BR-M15-21, Phụ lục 25 | 002 |
| Q-310 | Ai tạo tài khoản Quản lý viện đầu tiên | Công cụ khởi tạo chạy một lần khi cài đặt, chỉ khi chưa có tài khoản Quản lý viện; tạo cùng hồ sơ nhân viên tối thiểu; buộc đổi mật khẩu lần đầu; nhật ký ghi "khởi tạo hệ thống" | 19.1, BR-M15-22, UC-68 | 002 |
| Q-311 | Mức của các thông báo mà spec chưa nêu mức; "bác sĩ" nhận báo ở BR-M01-02 là ai | Áp nguyên tắc 3 bậc của spec 009 FR-043b: Trung bình cho việc cần làm ngay, việc đã quá hạn hoặc lệnh đang bị chặn tới khi có người xử lý; Nhẹ cho nhắc theo chu kỳ chưa quá hạn và thông tin; Khẩn cấp chỉ khi tài liệu này đã nêu. Mức cụ thể ghi ở bảng thông báo của từng spec và bảng 009 FR-043b. Người nhận báo đánh giá lại ở BR-M01-02 là Bác sĩ trực theo phân công ca; không có Bác sĩ trực thì mọi Bác sĩ | 17.1, BR-M01-02 | 001, 003, 004, 005, 006, 007, 008, 009, 010, 013 |
| Q-312 | Câu chữ một số BR, DBR lệch quyết định đã chốt | Sửa theo spec và quyết định hiện hành, không đổi nghiệp vụ: lượt trống chỉ bắt đầu khi giường về Trống (BR-M02-20); hết hạn giữ chỗ cho người vắng không tự giải phóng giường (BR-M03-06, BR-M02-07); chỉ công việc Chưa đến hạn tự chuyển Hủy khi vắng, khi về (BR-M04-02, 04; 8.3); người lập bàn giao tự ghi công việc chưa đóng (BR-M04-07, BR-M09-06); khóa chống trùng công việc theo mọi căn cứ, chỉ xét công việc chưa Hủy (DBR-12); dấu "thuốc đã bỏ" trên phiếu đối chiếu tính khi hiển thị, người thực hiện tự sửa dòng (BR-M07-22) | BR-M02-20, BR-M03-06, BR-M04-02, 04, 07, BR-M05-01, 19, BR-M07-22, 9.4, Phụ lục 28, BF-06 | 003, 004, 005, 006 |
| Q-313 | Phụ lục 27 thiếu dòng hoặc chú thích cho một số quyền đã có ở spec | Thêm dòng "Chuyển viện" (UC-16: Bác sĩ, Điều dưỡng thực hiện); tách dòng "Xác nhận giường sẵn sàng" (Trưởng tầng, Người phụ trách ca của tầng thực hiện; Quản lý viện, Hành chính xem); Kế toán lập yêu cầu ngoại lệ điều kiện quyết toán khi kết thúc lưu trú (Q-222); ô T của Điều dưỡng ở dòng "Lập công việc của ca" chỉ là công việc phát sinh (19.3); Trưởng tầng chỉ báo hỏng tài sản có vị trí thuộc tầng mình; thêm dòng cấu hình danh mục dị ứng, nguồn thông tin, nhu cầu chăm sóc (Q-317) | Phụ lục 27 | 001, 002, 003, 004, 005, 019 |
| Q-314 | Thanh lý tài sản có vòng đời riêng không | Không; yêu cầu thanh lý đi theo vòng đời yêu cầu phê duyệt chung (6.6), tài sản chuyển Đã thanh lý khi yêu cầu được duyệt | 7.7 | 019 |
| Q-315 | Kiểu và khoảng hợp lệ của tham số | Không thêm cột vào Phụ lục 25. Kiểu suy từ đơn vị của giá trị mặc định; chỉ áp ràng buộc kỹ thuật (thời lượng > 0, tỷ lệ 0–100, số lượng ≥ 0) và ràng buộc ghi trong cột tham số (ví dụ CFG-M15-06 lớn hơn CFG-M15-05) | Phụ lục 25 | 000 |
| Q-316 | Giá trị tham số mới có hiệu lực từ lúc nào | Ngay từ thời điểm lưu, lịch sử theo thời điểm; tham số không có ngày hiệu lực tương lai. Ngày hiệu lực theo ngày lịch (BR-M15-07) chỉ áp cho phiên bản và yêu cầu | BR-M15-07 | 000 |
| Q-317 | Ai cấu hình danh mục dị nguyên nhóm "khác", mức độ dị ứng, nguồn thông tin (BR-M01-11) và nhu cầu chăm sóc (Q-291) | Quản lý viện (C); Bác sĩ, Điều dưỡng xem | Phụ lục 27 | 001 |
| Q-318 | Quản lý viện Từ chối yêu cầu đổi mức chăm sóc thì có dừng nhắc Hành chính không | Không. Mức hiện hành còn khác mức của lần đánh giá xác nhận gần nhất thì Hành chính vẫn được nhắc mỗi CFG-M03-02, tới khi có yêu cầu mới hoặc lần đánh giá lại mới | BR-M01-03 | 001, 004 |
| Q-319 | Người quay lại không có CCCD thì liên kết hồ sơ cũ thế nào | Chỉ liên kết hồ sơ cũ khi trùng CCCD. Không có CCCD thì hệ thống cảnh báo trùng họ tên và ngày sinh, không liên kết | 5.1 | 001 |
| Q-320 | Lệnh Tạo hồ sơ người cao tuổi có bắt buộc lý do không | Không. Lý do bắt buộc với lệnh chuyển trạng thái; Tạo hồ sơ không có trạng thái "từ" | — | 001 |
| Q-321 | Chuyển giường theo lịch khi người cao tuổi đang Điều trị tại bệnh viện | Vẫn thực hiện; giường mới nhận giữ chỗ với hạn còn lại | — | 003 |
| Q-322 | Chuyển giường theo lịch bị hoãn vì giường chưa sẵn sàng, tới lúc giường về Trống thì không còn hợp lệ | Hủy phân bổ tương lai, người cao tuổi ở lại giường cũ; báo Hành chính, Trưởng tầng, Quản lý viện. Yêu cầu thay đổi lưu trú đã áp dụng giữ nguyên; cần đổi lại đơn giá thì Hành chính lập yêu cầu mới | — | 003, 004 |
| Q-323 | Kiểm sức chứa khu nghỉ bán trú (BR-M03-03) ở lệnh nào | Khi Ghi nhận đã ký hợp đồng bán trú và khi duyệt yêu cầu đổi lịch đến hoặc đổi sang bán trú; số đăng ký gồm lịch của hợp đồng Hiệu lực và của phụ lục chờ hiệu lực | BR-M03-03 | 003, 004 |
| Q-324 | Buổi phát sinh của bán trú (Q-140) có kiểm sức chứa khu nghỉ không | Không | BR-M03-03 | 003, 005 |
| Q-325 | Ai được chọn làm người thực hiện công việc | Người lập chọn trong các nhân viên có phân công chăm sóc người cao tuổi ở ca đó với vai trò khớp, phụ trách chính hoặc hỗ trợ; không ai khớp thì là công việc chung. Hệ thống không điền sẵn (Q-307) | — | 005 |
| Q-326 | Lập công việc ở thời điểm tương lai cho người đang vắng | Chặn khi người đó đang vắng lúc lập; khi người đó trở về, Trưởng tầng được báo để lập (Q-444) | — | 005 |
| Q-327 | Liều đã Bỏ lỡ do mất kết nối mà thời điểm dùng nằm trong cửa sổ | Bỏ lỡ vẫn là trạng thái cuối. Bản ghi đồng bộ tạo kèm một bản đính chính (người tạo là người ghi) để trạng thái hiện hành là Đã dùng | 11.2 | 006 |
| Q-328 | Còn bản ghi ngoại tuyến chờ xem lại thì có chặn xác nhận bàn giao không | Không chặn. Bản ghi chờ xem lại hiện trong bàn giao và người xem lại được báo; SC-012 của spec 006 là chỉ tiêu theo dõi | — | 006, 008 |
| Q-329 | Liều đã xác nhận có thời điểm sau thời điểm qua đời | Chỉ hiển thị dấu "cần rà soát" khi xem; không đổi bản ghi, không thông báo, không giao người rà soát | — | 004, 006 |
| Q-330 | Ngưỡng cá nhân bị Ngừng sau khi đã có | Người đó lại thuộc diện thiếu ngưỡng cá nhân và được nhắc lại một lần | — | 007 |
| Q-331 | Có ghi nhật ký mỗi lần nhân viên xem bàn giao không | Không (Q-03, spec 000 FR-043a); hoàn tất, xác nhận, gửi ý kiến, bổ sung ghi nhật ký như mọi lệnh | — | 008 |
| Q-332 | Kế toán có tính là vai trò không xếp ca khi gửi tin nhắn mức Trung bình không | Có (Q-212): Quản lý viện, Hành chính, Kế toán là vai trò không xếp ca, "trong ca" theo CFG-M13-06 | Phụ lục 25 | 009 |
| Q-333 | Việc hệ thống tự làm theo giờ ở kỳ chi phí và suất ăn có trái Q-306, Q-307 không | Không trái; đây là chuyển trạng thái theo giờ: kỳ chi phí của viện chuyển Đang mở vào ngày 1 (mốc thời gian, không lập bảng hay khoản); tới mốc CFG-M08-05 suất chưa chốt dùng món an toàn; tới giờ bữa ghi phát sinh "−1" cho suất giữ. Sửa Q-307 | Q-307 | 010, 011 |
| Q-334 | Số ngày còn đủ tiền khi khoản chi phí của các ngày gần nhất chưa được lập | Chỉ tính trên các khoản Hành chính đã lập (Q-306); không ước tính phí của ngày chưa lập khoản | BR-M11-13 | 017 |
| Q-335 | Tài khoản thu của viện quản lý ở đâu | Thêm tham số CFG-M11-10; Quản lý viện đổi qua màn hình cấu hình | 15.9, Phụ lục 25 | 017 |
| Q-336 | Mốc phát sinh nghĩa vụ khai báo khi người bán trú chuyển nội trú | Ngày hiệu lực của phụ lục đổi loại lưu trú, hoặc ngày bắt đầu của hợp đồng nội trú mới; hạn khai báo tính từ ngày đó | 6.10 | 018 |
| Q-337 | Tài liệu gốc (17.6 → 17.11) có luồng yêu cầu mua/cung ứng thuốc; hệ thống có quản lý không | Có, nhưng không có kho thuốc. Điều dưỡng lập yêu cầu mua sắm loại "thuốc" (15.10) cho thuốc nguồn viện của từng người cao tuổi, gắn đơn thuốc, kèm mức ưu tiên và thời điểm cần; Quản lý viện duyệt hoặc từ chối có lý do; Phụ trách bộ phận ghi đã mua kèm chứng từ; Kế toán đối chiếu chứng từ; Điều dưỡng ghi lần tiếp nhận (Đạt / Không đạt kèm sai lệch). Lần tiếp nhận không tạo tồn kho, không là sự kiện tính phí; chi phí cho người cao tuổi vẫn tính theo liều. Hệ thống không tự lập yêu cầu | 1.2, 2.3, 11, 11.7, BR-M07-24, 15.10, BR-M11-17, Phụ lục 27 (⁴⁴), BF-07, BF-18 | 006, 019 |
| Q-338 | Tài liệu gốc (11) cho thay đổi lưu trú nhỏ do hành chính duyệt; "nhỏ" là gì | Thay đổi nhỏ là yêu cầu chỉ thêm/bớt dịch vụ thuộc gói của hợp đồng, không đổi đơn giá và khoản phí; Hành chính hoặc Quản lý viện duyệt, Hành chính tự duyệt theo Q-10. Mọi yêu cầu khác chỉ Quản lý viện duyệt. Hệ thống xác định loại khi gửi duyệt và kiểm tra lại khi duyệt. Phụ lục vẫn gắn yêu cầu đã duyệt (DBR-07) | 2.3, 6.6, Phụ lục 27 (⁴²), BF-08 | 004, 000 |
| Q-339 | Tài liệu gốc (20.1) có bước "phân công người xử lý" sự cố | Thêm lệnh "Giao người xử lý": Trưởng tầng, Bác sĩ, Quản lý viện giao sự cố Mới cho Điều dưỡng, Trưởng tầng hoặc Bác sĩ có quyền với người cao tuổi (sự cố chuyển Đang xử lý, dừng leo thang); khi Đang xử lý, Đang theo dõi thì người xử lý hiện tại hoặc các vai trò trên giao lại. Bắt buộc ghi chú, ghi lịch sử, người được giao nhận thông báo theo mức sự cố. Quản lý viện vẫn không xử lý, không đóng sự cố. Sửa Q-71 | 9.4, Phụ lục 27 (⁴³), BF-06 | 007, 009 |
| Q-340 | Tài liệu gốc (17.13) đối chiếu thuốc bắt buộc cả khi "có thay đổi lớn về tình trạng điều trị" | Thêm phiếu đối chiếu loại "theo yêu cầu chuyên môn": Bác sĩ hoặc Điều dưỡng lập, bắt buộc lý do; hệ thống không tự xác định trường hợp này, không nhắc; không tạm dừng đơn khi lập; quyết định từng dòng có hiệu lực khi xác nhận; quy tắc hai người (Q-55); không có hạn CFG-M07-05, không cảnh báo quá hạn | 11.5, BR-M07-25, BF-07 | 006 |
| Q-341 | Tài liệu gốc (28) cho người thân đăng ký tiếp nhận, cung cấp hồ sơ, ký hợp đồng, chọn dịch vụ, đăng ký ở lại, thanh toán, gửi yêu cầu; hệ thống thể hiện thế nào | Người thân làm các việc này trực tiếp với viện; Hành chính ghi vào hệ thống, hợp đồng là bản ký scan; cổng người thân không có đăng ký tiếp nhận, ký hợp đồng (người thân chỉ có tài khoản sau khi có quan hệ Hiệu lực). Ở lại theo Q-123; nộp tiền theo Q-285; cổng có xem khoản phải trả, số dư, thông tin nộp tiền và gửi yêu cầu thay đổi dịch vụ, yêu cầu BR-M10-07, phản hồi; đề nghị mua hộ do Hành chính lập, người đại diện đồng ý qua cổng | 14.6, BF-01, BF-12 | 004, 010, 012 |
| Q-342 | Tài liệu gốc (30.2) ghi "Bác sĩ xác nhận về mặt chuyên môn" khi qua đời; Hành chính ghi nhận qua đời ngoài viện có trái không | Không trái. Mất tại viện: Bác sĩ xác nhận. Mất ngoài viện: Bác sĩ hoặc Hành chính ghi nhận, bắt buộc kèm giấy tờ do cơ sở y tế hoặc cơ quan có thẩm quyền cấp (giấy báo tử, giấy chứng tử); giấy tờ này là xác nhận chuyên môn. Giữ Q-275 về quyền xem nguyên nhân tử vong | 5.6, BF-11 | 001, 004 |
| Q-343 | Tài liệu gốc (6.2, 9) có điều kiện "hồ sơ cơ bản đầy đủ", "người đại diện hợp lệ", "khả năng đáp ứng" khi tiếp nhận | Thêm điều kiện thứ sáu của Hoàn tất tiếp nhận: có đúng một người liên hệ chính và ít nhất một người đại diện có quan hệ Hiệu lực (DBR-02). Hồ sơ cơ bản đầy đủ bảo đảm bằng trường bắt buộc khi lập hồ sơ; khả năng đáp ứng bảo đảm bằng mức chăm sóc và phòng phù hợp (BR-M03-01) | 5.6, BF-01 | 001, 004, 012 |
| Q-344 | Các quy tắc spec còn ghi "đề xuất" chưa có trong tài liệu: thông báo (người thay, người gây ra sự kiện, danh sách cần liên hệ trực tiếp, khẩn cấp gửi thất bại, danh sách lỗi gửi), nhắc kết thúc lượt ở lại, hình thức ký khi trả đồ gửi | Chốt theo spec: thứ tự người thay mặc định; Khẩn cấp không có người nhận thì mọi Quản lý viện, Trưởng tầng đang hoạt động nhận thay; người thực hiện lệnh không nhận thông báo Nhẹ về chính lệnh; danh sách "cần liên hệ trực tiếp" cho Hành chính khi thông báo Trung bình gửi người thân thất bại mọi kênh (danh sách hiển thị và nhắc, không phải yêu cầu); Khẩn cấp gửi thất bại mọi kênh thì nhắc gọi ngay; Quản lý viện xem danh sách lỗi gửi; người cao tuổi rời viện khi có lượt Đang ở lại thì nhắc kết thúc, lượt không tự kết thúc; người nhận đồ gửi ký trên phiếu, lưu bản ký scan, không dùng chữ ký điện tử | 14.4, 16.4, BR-M13-01, BR-M13-04, BR-M13-05 | 009, 012, 013 |
| Q-345 | Câu chữ còn lệch quyết định đã chốt (rà soát 2026-10-11) | Sửa không đổi nghiệp vụ: chú thích ²⁶ Phụ lục 27 bỏ "xác nhận đặt cọc" (Q-225); chú thích ⁸ và ô của Quản lý viện ở dòng "Tạm vắng, trở về" là lệnh Quyết định giữ giường, không phải duyệt (Q-307); BR-M01-06 người ghi chuyển viện từ sự cố tự thực hiện lệnh Chuyển viện (Q-307); BR-M13-01 thêm Kế toán là vai trò không xếp ca (Q-332); tên CFG-M04-11 và các câu "chọn ngẫu nhiên" theo Q-163, Q-307 (người kiểm tra tự chọn); Q-86 bỏ dẫn chiếu tới mục 24.3 không tồn tại | 2.4, 9.4, 18.2, 19.3, BR-M01-06, BR-M13-01, Phụ lục 25, 27 | 000, 003, 004, 007, 009, 014 |
| Q-346 | Số ứng dụng di động khi triển khai (Q-305 ghi ứng dụng di động nhân viên và ứng dụng di động người thân) | Một ứng dụng di động chung cho nhân viên và người thân; sau khi đăng nhập, chức năng hiển thị theo loại tài khoản và quyền. "App nhân viên", "app người thân" trong tài liệu và spec là ứng dụng này khi dùng bằng tài khoản nhân viên, tài khoản người thân; mọi quy tắc theo kênh (phiên, thiết bị, thông báo đẩy) giữ nguyên. Không đổi quy tắc nghiệp vụ. Sửa Q-305 | NFR-10, 14.6, Phụ lục 26.1 | 002, 009, 012 |
| Q-347 | Mong muốn, sở thích, thói quen, lựa chọn của người cao tuổi ghi theo lời ai | Mỗi mục ghi nguồn (người cao tuổi, người thân nào, nhân viên quan sát), người ghi, thời điểm; ý kiến người cao tuổi và gia đình là mục riêng; mục không sửa, chỉ thêm mục mới | 1.3, 2.4, BR-M01-14 | 001, 005 |
| Q-348 | Năng lực quyết định của người cao tuổi; ai quyết thay; "người đại diện" có phải người đại diện theo pháp luật không | Năng lực xét theo từng quyết định, không có dấu năng lực cố định. Ba tầng: hành vi pháp lý mà người cao tuổi là một bên, gồm bản đồng ý dữ liệu (người đại diện theo pháp luật, chỉ khi Tòa án đã tuyên; hợp đồng lưu trú do người thân ký với tư cách một bên không thuộc tầng này); quyết định y tế trong phạm vi được cấp phép (văn bản nguyện vọng, người đại diện của người bệnh, Bác sĩ); đời sống hằng ngày (người cao tuổi tự quyết). Vai trò "người đại diện" của nghiệp vụ giữ tên, định nghĩa rõ là không đồng nhất với hai khái niệm pháp lý (chưa đổi tên) | 1.3, 2.4, 5.1, 5.2, BR-M01-15 | 001, 012 |
| Q-349 | Ghi lựa chọn có rủi ro của người cao tuổi | Mục "thỏa thuận lựa chọn có rủi ro" trong phiên bản kế hoạch chăm sóc: lựa chọn, rủi ro đã trao đổi, người tham gia, nguồn, người quyết định, ngày xem lại; không tạo hay chặn công việc | 2.4, 8.1 | 005 |
| Q-350 | Người cao tuổi từ chối một công việc chăm sóc ghi thế nào | Lý do Không thực hiện gồm loại lý do (luôn có "Người cao tuổi từ chối", còn lại là danh mục nhóm 1) và ghi chú; tên lý do không gắn nhãn người cao tuổi | 8.6 | 005 |
| Q-351 | Người ký hợp đồng có quyết thay người cao tuổi ai được thăm, ai được đón không | Không. Mong muốn của người cao tuổi về khách thăm, người đón được ghi và xem lại; yêu cầu trái mong muốn chỉ có hiệu lực khi Quản lý viện duyệt, có lý do và đã trao đổi với người cao tuổi; bỏ người đón vẫn hiệu lực ngay | 14.1 | 012 |
| Q-352 | Phần nào của thông báo sự cố là thông tin sức khỏe | Chia phần chung (có sự cố, loại, thời điểm, đã xử lý) và phần sức khỏe (tổn thương, khám, chỉ số, điều trị, thuốc, nguyên nhân y tế); phần sức khỏe theo bản đồng ý | 14.5 | 007, 009, 012 |
| Q-353 | Mục "nhận thông báo" của bản đồng ý có tác dụng không (Q-96 ghi không là điều kiện gửi) | Có tác dụng với thông báo không khẩn có nội dung về người cao tuổi; không áp cho thông báo Khẩn cấp và thông báo về việc của chính người thân. Sửa câu tương ứng của Q-96 | 5.1, BR-M13-04 | 001, 009 |
| Q-354 | Khi nào thông tin về người cao tuổi được gửi người thân ngoài phạm vi đồng ý | Chỉ các trường hợp liệt kê ở 9.5 (khẩn cấp tới người liên hệ chính với nội dung tối thiểu, danh sách tiếp xúc, xác nhận nguyện vọng khi nguy kịch, chuyển viện, qua đời); căn cứ Luật Bảo vệ dữ liệu cá nhân Điều 19 khoản 1 điểm a; bản ghi gửi ghi trường hợp áp dụng | 9.5 | 007, 009 |
| Q-356 | Có ghi ý kiến của chính người cao tuổi về việc vào ở không (hợp đồng do người thân ký) | Có. Lượt đăng ký ghi ý kiến Đồng ý / Không đồng ý / Không bày tỏ được, có nguồn; không chặn tiếp nhận; chưa ghi thì cảnh báo khi Hoàn tất tiếp nhận; "Không đồng ý" thì lệnh Hoàn tất tiếp nhận bắt buộc lý do | 6.1 | 001, 004 |
| Q-357 | Mục "nhận thông báo" của bản đồng ý là một mục chung hay danh sách từng người thân; Q-353 có áp cho cổng không | Một mục chung, áp cho mọi người thân có quan hệ Hiệu lực (cùng điều kiện nhóm, quyền); không có danh sách riêng. Q-353 chỉ áp cho việc gửi; cổng hiển thị theo quan hệ và quyền | 5.1, 14.5, BR-M13-04 | 001, 009, 012 |
| Q-358 | Mức sự cố thuộc phần chung hay phần sức khỏe (Q-352) | Phần chung: có sự cố, loại, mức, thời điểm, viện đã xử lý; mô tả, xử lý ban đầu, diễn biến thuộc phần sức khỏe; sự cố lây nhiễm theo Q-72 | 14.5 | 007, 009, 012 |
| Q-359 | Người đại diện theo pháp luật không phải người thân (người giám hộ do Tòa án chỉ định ngoài gia đình) ghi ở đâu | Hành chính lập hồ sơ người thân với quan hệ "Khác", ghi rõ là người đại diện theo quyết định của Tòa án; không thêm thực thể | 2.4, 5.1, 14.1 | 001, 012 |
| Q-360 | Ngày xem lại của nhận định năng lực và của thỏa thuận lựa chọn có rủi ro; thỏa thuận hiển thị ở đâu | *(Sửa theo Q-468: phiếu nguyện vọng không còn nhận định; giữ cho thỏa thuận lựa chọn có rủi ro)* Tới ngày xem lại, hệ thống nhắc một lần (Nhẹ) Bác sĩ đã nhận định và Điều dưỡng phụ trách; không chặn, không tự đổi. Thỏa thuận hiển thị trên checklist của nhân viên chăm sóc người đó | 5.2, 8.1 | 001, 005 |
| Q-361 | Lý do bắt buộc khi người cao tuổi "Không đồng ý" vào ở (Q-356) là trường riêng hay lý do của lệnh | Lý do của lệnh Hoàn tất tiếp nhận (lệnh chuyển trạng thái luôn có lý do), nhập sau khi hệ thống hiển thị ý kiến; không có trường riêng | 6.1 | 001, 004 |
| Q-362 | Thông báo về thuốc gia đình gửi và đồ gửi (kể cả thất lạc, hư hỏng, tìm thấy) là "về người cao tuổi" hay "về việc của chính người thân" (Q-353) | Về việc của chính người thân, vì người thân là người gửi, gửi thêm hoặc nhận lại; phần sức khỏe vẫn theo bản đồng ý | BR-M13-04 | 006, 009, 013 |
| Q-363 | Sở thích "mỗi nhóm một mục hiện hành" (8.10) và "mỗi ý kiến một mục riêng" (BR-M01-14); thói quen sinh hoạt ghi ở đâu | Tối đa một mục hiện hành cho mỗi (nhóm sở thích, nguồn); nguồn người thân ghi rõ người nào. Thói quen sinh hoạt ghi bằng mục sở thích, danh mục có thể có nhóm thói quen | 8.10, BR-M01-14 | 001, 014 |
| Q-364 | Ai ghi mong muốn của người cao tuổi về khách thăm, người đón (Q-351) | Hành chính, Trưởng tầng, Điều dưỡng có phạm vi; Quản lý viện xem; thêm dòng Phụ lục 27 | 14.1, Phụ lục 27 | 012 |
| Q-365 | Người cao tuổi có tự dùng hệ thống không (26.1 từng ghi "không phải actor"); dùng kênh nào; ai được cấp tài khoản | Có, qua kênh hạn chế. Actor AC-16 Người cao tuổi; kênh là ứng dụng di động chung (Q-346) với tài khoản người cao tuổi, giao diện riêng; không có web. Có tài khoản là việc tầng (3) của BR-M01-15: cấp khi chính người cao tuổi đang lưu trú yêu cầu hoặc đồng ý, không cần nhận định năng lực hay người thân đồng ý; người thân yêu cầu thay không đủ. Không bắt buộc. Hành chính (và Quản lý viện) tạo, cấp lại mật khẩu. Người cao tuổi dùng điện thoại riêng; nhân viên giúp thao tác khi được nhờ, không đăng nhập hộ. Bổ sung Q-346 | 1.3, 2.3, 2.4, 14.6a, 19.1, NFR-01, 26.1, 26.2, Phụ lục 27 | 002, 012 |
| Q-366 | Người cao tuổi làm được gì trên kênh của mình | Chỉ xem và gửi. Xem: lịch sinh hoạt trong ngày, thực đơn và suất ăn của mình, hoạt động sắp tới, lượt thăm Đã duyệt, đồ gửi Đang giữ hoặc Đang được sử dụng. Gửi phản hồi loại Góp ý, Hỏi đáp, Khiếu nại, Mong muốn (loại mới, chỉ người cao tuổi gửi; người phụ trách ghi mục theo BR-M01-14 với nguồn "người cao tuổi" rồi mới trả lời). Người thân không thấy phản hồi của người cao tuổi. Nhận thông báo Nhẹ: nhắc lượt thăm, hoạt động, phản hồi đã trả lời. Không có: đăng ký thăm, đăng ký hoạt động, xác nhận người nhận đồ gửi. Nút SOS theo Q-369 | 14.6a, 14.7, BR-M10-11, 12, 17, BR-M13-03, 04, CFG-M10-02, 19.3, Phụ lục 27 | 009, 011, 012, 013, 014 |
| Q-368 | Đăng nhập, tự đăng xuất, khóa tài khoản người cao tuổi | Đăng nhập, tự đăng xuất theo Q-370. Khóa ngay khi kết thúc lưu trú, khi người cao tuổi tự yêu cầu, hoặc khi Hành chính, Quản lý viện khóa có lý do. Người thân không khóa được, không xem được việc dùng tài khoản; người thân đề nghị khóa thì Hành chính lập yêu cầu theo vòng đời phê duyệt chung (6.6), Quản lý viện duyệt | 19.1, BR-M15-23 | 002, 009 |
| Q-369 | Ứng dụng người cao tuổi có nút gọi trợ giúp không; một hay hai mức | Có, một nút SOS. Kích hoạt theo Q-372 thì tạo cảnh báo Khẩn cấp loại "Người cao tuổi yêu cầu trợ giúp", không tự tạo sự cố (Q-67); bấm lặp lại gộp theo BR-M05-02. Người nhận như Q-67, thêm trưởng đoàn và người đi cùng khi ở Hoạt động bên ngoài; không báo người thân khi bấm. Người cao tuổi thấy "Đã gửi" rồi tên người tiếp nhận; chọn nhanh nơi đang ở, không bắt buộc. Chỉ gửi được khi ở viện hoặc ở Hoạt động bên ngoài; khác thì hiện số liên hệ của viện và 115. Không ai tắt được nút. Nút bổ sung, không thay chuông gọi. Sửa Q-366 | 9.1, 9.4, BR-M05-27, 14.6a, 18, 26.2, Phụ lục 27 | 007, 008, 009, 012, 014, 016 |
| Q-370 | Người cao tuổi đăng nhập thế nào để không phải đăng nhập lại nhiều lần và để nút SOS luôn dùng được | Gắn máy của người cao tuổi với tài khoản (tối đa một máy); nút SOS dùng thiết bị đã gắn, không cần phiên. Phiên trên kênh người cao tuổi không tự hết theo thời gian; tài khoản không chuyển Không hoạt động. Đăng nhập lại bằng mã QR dùng một lần (CFG-M15-11) do Hành chính, Quản lý viện hoặc Điều dưỡng có phạm vi tạo; mật khẩu để dự phòng. Tùy chọn mở khóa bằng vân tay, khuôn mặt cho màn xem; không dùng PIN. Máy đã gắn không đăng nhập được tài khoản khác. Sửa Q-368 | 14.6a, 19.1, 19.2, BR-M15-05, 21, 24, CFG-M15-02, 10, 11, 26.2, Phụ lục 27 | 002, 012 |
| Q-371 | Người cao tuổi không có tài khoản (hoặc muốn nói trực tiếp) gửi phản hồi thế nào | Hành chính và Điều dưỡng có phạm vi ghi thay, kể cả loại Mong muốn; người gửi là người cao tuổi, nguồn "ghi trực tiếp". Người không có tài khoản được báo kết quả trực tiếp; người ghi thay ghi ý kiến đóng hoặc mở lại, không ghi thì tự đóng. Kèm: đề nghị khóa tài khoản người cao tuổi của người thân đi theo vòng đời phê duyệt chung (6.6), sửa Q-368 | 14.7, BR-M15-23 | 002, 012 |
| Q-372 | Kích hoạt nút SOS bằng giữ 3 giây hay cách khác (người cao tuổi tay yếu, tay run, lúc hoảng khó giữ) | Chạm một lần, đếm ngược 3 giây kèm nút Hủy lớn; hết giờ mà không Hủy, hoặc chạm lần nữa, thì gửi; Hủy thì không gửi gì. Không đặt tham số. Sửa Q-369 | 9.4, BR-M05-27 | 007, 012 |
| Q-355 | Người cao tuổi không tự ký được bản đồng ý xử lý, chia sẻ dữ liệu (5.1) nhưng chưa bị Tòa án tuyên mất năng lực hành vi dân sự hoặc có khó khăn trong nhận thức, làm chủ hành vi: ai đồng ý; viện xử lý dữ liệu theo căn cứ nào | Theo tư vấn pháp lý 2026-10-19, giai đoạn đầu giữ chặt: người thân, người ký hợp đồng không tự động có quyền ký thay; chỉ nhận quyết định của Tòa án như BR-M01-15; chưa xác định được người có thẩm quyền thì người thân không xem được thông tin sức khỏe (BR-M01-08). Dữ liệu cần cho chăm sóc, an toàn vẫn được xử lý theo hợp đồng chăm sóc và quy định pháp luật, không phụ thuộc bản đồng ý; nút SOS và thông báo khẩn cấp theo quy trình riêng (Q-354, Q-369). Mở rộng tư cách đại diện khác (ví dụ văn bản ủy quyền), xác minh theo từng mục đích, ghi ở 24.4 | 5.1, BR-M01-15, 24.4 | 001, 009, 012 |
| Q-367 | Kênh người cao tuổi có hiển thị thông tin sức khỏe, thuốc, sự cố, chi phí, số dư không; bản đồng ý (5.1) có giới hạn việc người cao tuổi xem dữ liệu của chính mình không | Theo tư vấn pháp lý 2026-10-19: người cao tuổi được tiếp cận dữ liệu sức khỏe, chi phí của mình theo pháp luật; bản đồng ý không giới hạn quyền này. Giai đoạn đầu kênh người cao tuổi không hiển thị thông tin sức khỏe (chỉ số, chẩn đoán, đơn thuốc, phần sức khỏe của sự cố theo Q-352), chi phí, số dư; ưu tiên sinh hoạt, thực đơn, lịch thăm, góp ý, SOS. Người cao tuổi hỏi trực tiếp hoặc gửi Hỏi đáp; yêu cầu cung cấp dữ liệu cá nhân hợp lệ do Hành chính tiếp nhận, ngoài hệ thống. Nhóm dữ liệu được xem trực tiếp trên app xác định sau rà soát pháp lý, ghi ở 24.4 | 14.6a, BR-M10-11, 24.4 | 002, 007, 010, 011, 012, 017 |
| Q-373 | Nút SOS có gửi vị trí không; định vị bằng gì | Có, chỉ dùng GPS của máy đã gắn, không dùng beacon. Lệnh gửi ngay; tọa độ gửi bổ sung kèm sai số, gửi lại mỗi CFG-M05-09 tới khi có người tới nơi; chỉ xin quyền vị trí khi đang dùng ứng dụng, không theo dõi nền. Trong viện tọa độ chỉ để tham khảo, vị trí chính là phòng, giường và nơi tự chọn; ngoài viện tọa độ là vị trí chính, có bản đồ và chỉ đường. Vị trí lưu cùng cảnh báo; người thân không thấy; người nhận không đổi theo vị trí | 9.4, BR-M05-28, CFG-M05-09 | 007 |
| Q-374 | Đo thời gian nhân viên tới nơi khi có SOS | Thêm mốc "Đã tới nơi" do người tiếp nhận ghi, không đổi trạng thái cảnh báo; người cao tuổi thấy "đang tới", "đã tới"; báo cáo thời gian tới nơi | 9.4, BR-M05-30, 18.3 | 007, 016 |
| Q-375 | Nhân viên có nút gọi hỗ trợ khẩn cấp nội bộ không | Có. Nhân viên đang trong ca bấm như Q-372; cảnh báo Khẩn cấp "Nhân viên yêu cầu hỗ trợ", được không gắn người cao tuổi, không tự tạo sự cố (giữ Q-67); người nhận là Người phụ trách ca, Bác sĩ trực, nhân viên trong ca cùng tầng, thêm người nhận của người cao tuổi khi đã chọn; không gồm cháy | 9.1, 9.2, 9.4, BR-M05-29, UC-99, Phụ lục 27 | 007, 008, 002 |
| Q-376 | Hệ thống có gọi cấp cứu 115 không | Không kết nối tổng đài. Nút "Gọi 115" mở trình quay số, ghi mốc gọi cấp cứu và kết quả; màn hiện sẵn thông tin để đọc cho tổng đài | 9.5, BR-M05-31, CFG-M11-11 | 007 |
| Q-377 | Hệ thống có xuất hóa đơn không | Không xuất hóa đơn (giữ Q-211). Phát hành cho gia đình phiếu báo phí (PDF, Excel) và bảng quyết toán (PDF), ghi rõ không thay hóa đơn; không có phiếu thu, phiếu chi (sửa theo Q-385) | 1.2, 15.9a, BR-M11-23, CFG-M11-11 | 017, 012 |
| Q-378 | Phiếu báo phí phát hành khi nào, ai phát hành | Kế toán phát hành cho mỗi bảng chi phí Đã chốt (thường, bổ sung, kỳ cuối), tức hằng tháng và khi ra viện; mã duy nhất; người thân tải trên cổng, được báo mức Nhẹ | 15.9a, BR-M11-21, DBR-37, UC-100 | 017, 012, 009 |
| Q-379 | Quyết toán khi kết thúc lưu trú có biên bản không; có cần gia đình ký | Kế toán thực hiện lệnh Xác nhận quyết toán, dựng bảng quyết toán (PDF); điều kiện quyết toán đạt khi đã xác nhận. Bản ký của gia đình đính kèm sau, không bắt buộc. Ngoại lệ của Quản lý viện chỉ áp cho phần tiền. Số liệu đổi sau khi xác nhận thì xác nhận lại, tạo phiên bản bảng mới (sửa theo Q-385) | 6.8, 15.9a, BR-M11-22, DBR-38, UC-101 | 017, 004, 012 |
| Q-380 | Kết thúc trước hạn hợp đồng tính phí thế nào; phí đã nộp trước | *(Sửa theo Q-385)* Hệ thống không tính thời hạn báo trước. Hợp đồng có quy định phí chấm dứt sớm thì Hành chính lập khoản nhập tay có lý do vào bảng kỳ cuối, Quản lý viện duyệt từng khoản (15.6). Phí nộp trước nằm ở số dư, hoàn khi quyết toán. Cách chia giá tháng giữ BR-M11-09 | 6.8, 15.6 | 004, 010 |
| Q-381 | Những file xuất ra Excel có in được PDF không | Có: sao kê số dư (gồm giao dịch tiền cọc) và báo cáo thu chi xuất được cả Excel và PDF, cùng số liệu; phiếu báo phí có cả hai, bảng quyết toán là PDF (Q-377). File kế toán giữ Excel/CSV vì dùng để nhập phần mềm kế toán | 2.3, 15.9, UC-88 | 017, 012 |
| Q-382 | Có import danh sách nhân viên bằng Excel không | Có, Quản lý viện. Chỉ tạo hồ sơ nhân viên mới (không tài khoản, bộ phận, giấy phép; không sửa hồ sơ cũ). Xem trước từng dòng; còn dòng lỗi thì không nhập dòng nào (hoặc toàn bộ, hoặc không). Trùng số điện thoại với hồ sơ đã có hoặc với dòng khác trong file là lỗi | 13.1, BR-M09-18, CFG-M09-13, UC-102 | 008 |
| Q-383 | Chuyển viện có in giấy chuyển viện không | Không lập giấy chuyển cơ sở khám bệnh, chữa bệnh (chỉ cơ sở có giấy phép khám chữa bệnh mới cấp). Lệnh Chuyển viện in phiếu tóm tắt chuyển viện (PDF), ghi rõ là phiếu thông tin bàn giao; lệnh Chuyển viện và Ghi nhận trở về đính kèm được giấy tờ của bệnh viện | 9.5, 5.6, BR-M05-32 | 007, 001 |
| Q-384 | Người cao tuổi có nguyện vọng chuyển viện khi bị bệnh (chưa nguy kịch) không | Có phiếu nguyện vọng khi điều trị: bệnh viện ưu tiên, nơi đăng ký bảo hiểm y tế ban đầu, cần hỏi gia đình trước không, người cần báo, người đi kèm. Hiện ở lệnh Chuyển viện và phiếu tóm tắt; không ràng buộc khi cấp cứu; hệ thống không tự chọn bệnh viện | 5.2, BR-M01-16, DBR-39, UC-103 | 001, 007 |
| Q-385 | Phần tài chính có vượt ranh giới của hệ thống quản lý viện không | Có, thu gọn. Ranh giới: hệ thống tính tiền theo dịch vụ chăm sóc và theo dõi người cao tuổi còn nợ hay còn dư; quỹ tiền mặt, đối soát ngân hàng, phiếu thu chi, hóa đơn, hạch toán thuộc phần mềm kế toán. Bỏ: chốt quỹ ngày (Q-226), nhập sao kê và tự khớp, cặp điều chỉnh chuyển tiền (Q-227), giao dịch đảo (sai sót bằng điều chỉnh có duyệt), dãy số và in phiếu thu, phiếu chi, vòng đời biên bản quyết toán (thay bằng lệnh Xác nhận quyết toán kèm bảng quyết toán PDF), tính tự động số ngày thiếu báo trước và CFG-M02-14 → 16 (Q-380), file xuất sổ tiền cọc. Giữ: chi phí theo sự kiện, sổ số dư, tiền cọc, mã nộp tiền, VietQR, báo sắp hết tiền, hoàn tiền và điều chỉnh có duyệt, phiếu báo phí, sao kê, báo cáo thu chi, file kế toán | 1.2, 6.5, 6.8, 15.1, 15.9, 15.9a, 23, BR-M11-10, 12, 16, 22, Phụ lục 26 → 28 | 017, 010, 004, 012, 009, 002 |
| Q-386 | Sao kê số dư, báo cáo thu chi có cần không | Giữ sao kê số dư (Excel, PDF) cho Kế toán và người thân để đối chiếu. Báo cáo thu chi thu gọn: tổng nộp, tổng đã trừ theo bảng chi phí, tổng hoàn, danh sách người còn nợ; không tách theo phương thức, không có tổng điều chỉnh, tổng hoàn cọc (số liệu tài chính của viện thuộc phần mềm kế toán, Q-385). Vẫn đáp ứng Q-212 | 15.9, UC-88 | 017 |
| Q-387 | Người cao tuổi qua đời mà gia đình còn nợ thì mục quyết toán của danh sách việc sau qua đời đóng thế nào | Hành chính hoặc Kế toán lập yêu cầu ngoại lệ, Quản lý viện duyệt (như ngoại lệ điều kiện (h) khi kết thúc lưu trú); ngoại lệ chỉ thay ba ý tiền, không thay ý không còn giao dịch chờ duyệt; Kế toán vẫn xác nhận quyết toán, bảng ghi số còn nợ; mục Hoàn thành, hồ sơ lưu trú đóng. Khoản nợ vẫn theo dõi, báo tới khi về 0 hoặc Quản lý viện ghi dừng nhắc | 6.8, 15.9a, BR-M11-22 | 004, 017 |
| Q-388 | Không gọi được người thân nhận thông báo Khẩn cấp nhưng gọi được người thân kế tiếp trong chuỗi gọi thì thông báo của người đầu tiên ở trạng thái nào | Giữ nguyên chưa xác nhận: chỉ thông báo của chính người được gọi và nghe máy mới ghi "xác nhận qua cuộc gọi"; không chuyển "Không liên lạc được" vì chưa phải mọi cuộc gọi đều không liên lạc được (Q-104); chuỗi gọi dừng, không nhắc gọi lại người đầu tiên. Người đó vẫn tự xác nhận được; gọi bổ sung được chính người đó thì ghi "xác nhận muộn qua cuộc gọi". Module nguồn (sự cố) thấy mọi lượt nhắc gọi của chuỗi kèm người cần gọi và kết quả gọi | BR-M13-02, Q-95, Q-104 | 009, 007 |
| Q-389 | Chỉ tiêu "Giấy phép hành nghề, chứng chỉ đào tạo sắp hết hạn" trên dashboard của Trưởng tầng gồm nhân viên nào ("nhân viên có phân công tại tầng") | Nhân viên có phân công tại tầng được giao đang hiệu lực lúc xem hoặc đã công bố mà chưa kết thúc, trong cửa sổ cảnh báo của chỉ tiêu (CFG-M06-02 với giấy phép hành nghề, CFG-M09-03 với chứng chỉ đào tạo); không tính phân công Nháp, đã hủy, đã kết thúc. Cùng tập người với nhắc chứng chỉ đào tạo của feature 008 | 18.5, 19.3, BR-M09-05 | 016, 008 |
| Q-390 | Báo cáo thời gian giường Chờ sẵn sàng (feature 016 FR-033, 18.2) xếp một lần Chờ sẵn sàng vào khoảng báo cáo nào khi lần đó cắt ngang hai khoảng | Xếp theo lúc giường bắt đầu Chờ sẵn sàng; mỗi lần tính một lần với thời gian đầy đủ (kể cả phần sau cuối khoảng), lần còn đang mở tính tới lúc xem; số lần vượt hạn CFG-M03-04 đếm theo cùng mốc | 18.2, BR-M03-09 | 016, 003 |
| Q-391 | Phụ lục 27 chưa có dòng quyền cho danh mục loại công việc, giá trị kết quả và loại lý do Không thực hiện của Module 04 (feature 005 FR-038, FR-028a) | Thêm dòng "Danh mục công việc chăm sóc" gồm ba danh mục này: Quản lý viện cấu hình (C); Trưởng tầng, Bác sĩ, Điều dưỡng, Nhân viên chăm sóc xem (X) toàn viện vì dùng khi lập kế hoạch chăm sóc, lập công việc của ca, ghi nhận kết quả và chọn loại lý do Không thực hiện; Nhân viên bếp, Hành chính, Người thân, Kế toán, Người cao tuổi không có quyền | 2.3, 8.3, 8.6, Q-350 | 005, 002 |
| Q-392 | Hệ thống có quản lý kho nguyên liệu nấu ăn không | Không (sửa Q-210). Bộ phận Bếp chỉ lập yêu cầu mua sắm loại "nguyên liệu" (15.10): Quản lý viện duyệt, Phụ trách bộ phận ghi đã mua kèm chứng từ, Kế toán đối chiếu chứng từ với số tiền thực tế. Bỏ danh mục nguyên liệu, lô, phiếu nhập, phiếu xuất, phiếu đảo, phiếu kiểm kê kho, nhắc hạn dùng và tồn tối thiểu. Kiểm tra nguyên liệu đầu vào (bước 1 của kiểm thực ba bước) làm ngoài hệ thống. Tài sản của viện (7.7) giữ nguyên. Sửa Q-210, Q-220, Q-233, Q-290, Q-294, Q-308 | 1.1, 1.6, 2.3, 2.4, 12.1, 12.7, 13.1a, 15.10, 17, 18, 19.3, Phụ lục 25 → 28 (BR-M08-17 → 20, BR-M11-17, 19, DBR-31, 36, UC-91, 92, CFG-M08-08, 09) | 002, 011, 016, 019 |
| Q-393 | Thuốc gia đình gửi có theo dõi số lượng còn theo từng liều không | Không, làm đơn giản. Giữ: tiếp nhận (lưu số lượng lúc nhận), đối chiếu với đơn thuốc trước khi dùng (BR-M07-10), các trạng thái ở 11.4, qua ngày hạn dùng thì chuyển Chỉ giữ hộ. Bỏ: trừ số lượng theo liều, lần dùng PRN, lần giao mang theo; chọn lô mỗi liều; biến động số lượng và Kiểm kê điều chỉnh; tính số ngày còn và hai mốc nhắc tự động (CFG-M07-06, 07). Đã dùng hết do Điều dưỡng ghi. Thuốc sắp hết: Điều dưỡng ghi lệnh "Báo gia đình sắp hết", hệ thống thông báo người thân mức Trung bình. Hoàn trả, hủy ghi số lượng đếm thực tế lúc trả. Rủi ro chấp nhận: báo gia đình phụ thuộc Điều dưỡng để ý. Sửa Q-58, Q-116, Q-247, Q-264 | 11.3, 11.4, BR-M07-11, 18, 19, 17, 24.4, Phụ lục 25 | 006, 009, 012 |
| Q-394 | Danh sách chờ có cần điểm ưu tiên tự tính không | Không. Danh sách phù hợp xếp hồ sơ có dấu "Ưu tiên" trước, rồi theo ngày đăng ký. Hành chính đánh dấu, gỡ dấu Ưu tiên kèm lý do, ghi nhật ký. Bỏ điểm, CFG-M02-08, tính lại hằng ngày, lịch sử điểm, điều chỉnh điểm có duyệt. Sửa BR-M02-01, 10 | 6.2, BR-M02-01, 10, Phụ lục 25, 27 | 004, 016 |
| Q-395 | Phí khi vắng có cần bảng hệ số theo loại vắng và số ngày vắng không | Không. Nội trú: ngày vắng tính như ngày lưu trú, giữ giường tới khi trở về; vắng tới CFG-M02-05 ngày thì báo Quản lý viện một lần, Quản lý viện có lệnh Giải phóng giường, từ đó ngày vắng không tính phí lưu trú; giảm phí bằng khoản điều chỉnh có duyệt. Bán trú: tỷ lệ Vắng có báo, Vắng không báo ở CFG-M02-05. Bỏ bảng hệ số, ghi đè theo hợp đồng, ngưỡng giữ giường, quyết định giữ giường và tính lại. Sửa BR-M02-06, 07, Q-08 | 6.7, 15.5, BR-M02-06, 07, BR-M03-19, Phụ lục 25 | 003, 004, 010 |
| Q-396 | Có giữ bản tin định kỳ gửi người thân không | Không. Người thân xem trực tiếp trên cổng; sự cố đã có thông báo riêng. Bỏ bản tin, BR-M10-08, 09, BR-M05-26, CFG-M10-03, 12, UC-60, dòng "Bản tin định kỳ" của Phụ lục 27. Sửa Q-124, Q-129, Q-130 | 14.5, BR-M10-06, 08, 09, BR-M05-26, Phụ lục 25 → 27 | 007, 009, 012, 014 |
| Q-397 | Có lập lịch ca từ mẫu xoay ca và tính phủ tối thiểu không | Không. Lịch ca lập bằng tay ở 008; ca thiếu người do Trưởng tầng tự bổ sung nhân viên vào ca. 015 chỉ còn đổi ca và nghỉ đột xuất. Bỏ mẫu xoay ca, nhóm xoay ca, lập lịch từ mẫu, phủ tối thiểu, cảnh báo thiếu phủ, lời mời nhận ca thay, CFG-M09-06, 07, 10. Nghỉ "theo ngày" mở cho mọi nhân viên, người lập chọn phạm vi để xác định người duyệt (chủ dự án xác nhận 2026-10-29). Sửa BR-M09-09 → 11, Q-77, Q-191 | 13.2, BR-M09-09 → 11, 19.3, Phụ lục 25, 26 | 008, 015 |
| Q-398 | Danh mục chỉ số sức khỏe khởi tạo và danh mục loại sự cố lâm sàng & chăm sóc (feature 005, 007) | Chốt danh mục 6 chỉ số sức khỏe (`HUYET_AP` với 2 thành phần `TAM_THU`, `TAM_TRUONG`; `NHIP_TIM`; `NHIET_DO`; `SPO2`; `DUONG_HUYET`; `CAN_NANG`) và danh mục 7 loại sự cố lâm sàng & chăm sóc (`KHO_THO_MAT_Y_THUC`, `THUOC`, `AN_UONG`, `PHUC_VU_SAI_SUAT_AN`, `HANH_VI`, `CHAN_THUONG_KHAC`, `KHAC`) cùng mức ưu tiên mặc định và các cờ phân nhóm như bảng tại 9.3 và 10.1; không tự suy diễn các ngưỡng y khoa hay tự động nâng/hạ mức khi chưa có cấu hình riêng | 9.3, 10.1 | 005, 007 |
| Q-399 | Người dùng quên mật khẩu có tự đặt lại được không, không cần đến viện | Có, cho nhân viên (mọi vai trò, kể cả Quản lý viện) và người thân: mã một lần qua tin nhắn tới số điện thoại đã đăng ký trong hồ sơ, hết hạn CFG-M15-12, sai quá CFG-M15-13 lần thì hủy, số lần xin theo CFG-M15-14; đặt lại xong kết thúc mọi phiên, báo chủ tài khoản (Quản lý viện thì báo thêm các Quản lý viện khác); tài khoản Đã khóa, Không hoạt động không mở bằng cách này. Người cao tuổi không áp dụng (đăng nhập bằng mã QR, Q-370). Cấp lại bởi Hành chính sau khi gọi lại số đã đăng ký thì đọc mật khẩu tạm trong cuộc gọi đó. Có hiệu lực khi đã cấu hình nhà cung cấp tin nhắn (Q-06) | 19.1, BR-M15-25, Phụ lục 25 | 002, 009 |
| Q-400 | Hồ sơ sức khỏe ban đầu của gia đình tự khai lúc đến viện do ai nhập; Hành chính nhập có làm hỏng nguyên tắc dữ liệu sức khỏe chỉ do Bác sĩ, Điều dưỡng ghi không | *(Sửa theo Q-468: bỏ dấu "chưa kiểm chứng" và bước Bác sĩ xác nhận hồ sơ)* Hướng A (chủ dự án 2026-11-06): Hành chính được lập, sửa bản Nháp hồ sơ sức khỏe ban đầu và thêm mục dị ứng, bệnh nền, tiền sử bệnh (tự khai, nguồn mặc định Người thân hoặc Người cao tuổi) khi người cao tuổi còn Đang tiếp nhận. Mục do Hành chính thêm có hiệu lực ngay (không có trạng thái chờ duyệt, để kiểm tra thuốc BR-M07-06 và ăn BR-M08-02 vẫn bắt được) nhưng mang dấu "chưa kiểm chứng" tới khi Bác sĩ hoặc Điều dưỡng kiểm chứng (ghi người, thời điểm). Hành chính không loại trừ mục (BR-M01-07 giữ), không xác nhận hồ sơ (chỉ Bác sĩ), chỉ xem bản Nháp và mục chưa kiểm chứng do chính mình ghi. Hoàn tất tiếp nhận không bị chặn; cảnh báo khi hồ sơ chưa xác nhận hoặc còn mục chưa kiểm chứng và nhắc theo CFG-M01-06 | 5.2, 5.6, BR-M01-17, Phụ lục 27 (chú thích ⁵⁰) | 001 |
| Q-401 | Phụ lục 27 thiếu dòng hoặc ô cho: khám và điều trị (007 FR-072, FR-073), Hành chính xem người thân cần báo của danh sách tiếp xúc (BR-M05-24), danh mục bữa ăn và loại đồ ăn cấm của Quản lý viện (011 FR-007), danh mục loại hoạt động và nhóm sở thích (014 FR-001), ghi đồng ý về muộn (014 FR-016a) | Chủ dự án 2026-11-07: thêm dòng "Khám và điều trị" theo bảng quyền của spec 007 (Quản lý viện X, Trưởng tầng P, Bác sĩ T, Điều dưỡng T, Người thân X¹); ô Hành chính của "Danh sách tiếp xúc" là X⁵¹; thêm dòng "Danh mục bữa ăn, loại đồ ăn cấm" (Quản lý viện C; Bác sĩ, Điều dưỡng, Nhân viên bếp X), "Danh mục loại hoạt động, nhóm sở thích" (Quản lý viện C; Trưởng tầng, Điều dưỡng, Nhân viên chăm sóc X, như Q-391), "Đồng ý về muộn" (Hành chính T; người đại diện T² trên cổng; Quản lý viện, Trưởng tầng X) thay vì mở ô T của dòng "Hoạt động, ngoài viện" cho Hành chính | 007, 011, 014 |
| Q-402 | Ai nhận thông báo gỡ khoanh vùng (feature 007 FR-085 chỉ nêu mức Nhẹ) | Chủ dự án 2026-11-07: người nhận như lúc đặt khoanh vùng (Hành chính, Trưởng tầng, Điều dưỡng trong ca của tầng thuộc vùng), mức Nhẹ | 9.6 | 007, 009 |
| Q-403 | Người bán trú không có giường thì "tầng của người đó" là tầng nào khi Trưởng tầng đánh giá khả năng đi chuyến (feature 014 FR-036) | Chủ dự án 2026-11-07: tầng của khu nghỉ bán trú của người đó | 8.9 | 014, 002, 003 |
| Q-404 | Đính chính kết quả kiểm tra chất lượng (feature 014 FR-061, FR-064, FR-066) | Chủ dự án 2026-11-07: đổi được giữa Đạt, Không đạt, Không kiểm tra được, chỉ trong thời gian ca; đổi thành Không đạt thì lệnh đính chính kèm công việc làm lại như FR-064; đổi khỏi Không đạt thì công việc làm lại đã lập giữ nguyên, người kiểm tra tự hủy nếu cần (Q-306); không có Hủy ghi nhận, dùng Không kiểm tra được; người đính chính như người ghi (FR-066) | BR-M04-23, 8.11 | 014 |
| Q-405 | Khai báo tạm trú, lưu trú: ba quyết định B cài ở feature 018 (cập nhật 2026-11-06) và hai điểm còn hỏi | Chủ dự án 2026-11-07: (1) khai báo gia hạn đã lập chưa nộp là việc cần làm, có nhắc quá hạn; (2) hợp đồng nội trú mới nối tiếp hợp đồng nội trú coi như gia hạn (BR-M02-14, Q-241); (3) không báo Quản lý viện Hết hạn của người đã Kết thúc lưu trú, Qua đời; khai báo xóa áp cho cả Thông báo lưu trú; nội trú ngắn ngày qua đêm rồi về bán trú thì khai báo Đã xác nhận giữ tới Kết thúc lưu trú | 6.10 | 018, 016 |
| Q-406 | Ghi kết quả bảo trì tài sản từ trạng thái nào, và kết quả không đạt dẫn tới đâu (7.7 từng ghi "Đang bảo trì, Hỏng" → Sẵn sàng, không có dòng không đạt; feature 019 FR-013 chỉ từ Đang bảo trì, Không đạt → Hỏng) | Chủ dự án 2026-11-08: theo feature 019 FR-013. Chỉ ghi kết quả cho lần bảo trì đang mở (tài sản Đang bảo trì): đạt → Sẵn sàng, không đạt → Hỏng; mỗi kết quả đóng lần bảo trì. Tài sản Hỏng muốn dùng lại phải Đưa vào bảo trì trước, để lần sửa nào cũng có ngày, nội dung, đơn vị thực hiện. Bảng trạng thái 7.7 sửa theo | 7.7, BR-M03-15, 18 | 019 |
| Q-407 | Hệ thống có tự đếm chuỗi ngày không tham gia hoạt động nhóm và cảnh báo "nguy cơ cô lập" không (BR-M04-22) | Chủ dự án 2026-11-10: không. Việc này nhân viên theo dõi và báo cáo được, không cần hệ thống làm thay; hệ thống hỗ trợ các bộ phận phối hợp, không thay việc theo dõi của nhân viên (mục tiêu, ranh giới ở 1.1, 1.2). Bỏ BR-M04-22, CFG-M04-10, thuật ngữ "ngày tính", cảnh báo loại "nguy cơ cô lập" và danh sách nguy cơ cô lập của báo cáo chăm sóc (18.2); phần "ngày tính" ở Q-165, Q-169, Q-173 hết hiệu lực, phần còn lại của các quyết định đó giữ nguyên. Giữ dấu "hoạt động nhóm" (chặn nghi nhiễm), tỷ lệ tham gia, số hoạt động đã tham gia | 8.8, 8.10, 18.2, BR-M04-22, CFG-M04-10 | 014, 016, 007 |
| Q-408 | Báo cáo nhân sự, ca có cần phân bố số giờ làm trong tháng theo nhân viên (giờ đã làm, giờ đã xếp còn lại) không | Chủ dự án 2026-11-11: không. Hệ thống không theo dõi giờ công, lương; số giờ theo từng nhân viên đi sâu vào quản lý nhân sự, ngoài mục tiêu hỗ trợ phối hợp (1.1, 1.2), và Q-180 (dùng số giờ để sắp người thay) đã bỏ theo Q-397. Bỏ chỉ tiêu giờ làm theo nhân viên của 18.6 và phần "số giờ làm" của Q-197. Giữ cảnh báo chồng giờ, giờ làm liên tục (BR-M09-03) và số giờ đã xếp hiển thị khi duyệt đổi ca | 18.6, Q-180, Q-197, 19.3 | 016, 015 |
| Q-409 | Lệnh "Báo thiếu người" của chuyến đi khi người cao tuổi đang có sự cố Khẩn cấp khác chưa đóng | Chủ dự án 2026-11-11: luôn ghi nhận sự cố riêng loại "đi lạc hoặc không trở về"; không chặn, không tự gộp vào sự cố đang mở (đi lạc là sự việc mới, cần người xử lý và leo thang riêng). Ghi nhận sự cố trên màn sự cố vẫn hỏi gộp hay tạo riêng như cũ | 8.9, BR-M04-17, Q-307 | 014, 007 |
| Q-410 | Ai thấy dòng thuốc mua theo yêu cầu mua sắm để ghi tiếp nhận thuốc cung ứng | Chủ dự án 2026-11-11: người có quyền "Tiếp nhận thuốc" thấy các dòng thuốc của yêu cầu mua sắm loại thuốc đã ghi đã mua mà chưa có lần tiếp nhận Đạt, chỉ với người cao tuổi trong phạm vi của mình; chỉ thấy thông tin thuốc của dòng, không thấy giá, lý do, người duyệt của yêu cầu. Quyền xem danh sách yêu cầu mua sắm giữ nguyên | 11.7, 15.10, 19.3, Q-337 | 006, 019 |
| Q-411 | Phiếu đối chiếu thuốc: kiểm "thuốc đang dùng khi tiếp nhận đã có dòng" thế nào; phiếu không có dòng có gửi được không; dòng Ngừng, Thay đổi liều cần căn cứ gì để viện không quyết thay nơi điều trị | Chủ dự án 2026-11-18: (1) giữ phiếu đối chiếu thuốc ở cả ba lý do (tiếp nhận, trở về từ bệnh viện, theo yêu cầu chuyên môn). (2) "Thuốc đang sử dụng khi tiếp nhận" của hồ sơ sức khỏe ban đầu là chữ tự do, nên hệ thống không chặn tự động khi thuốc trong đó chưa có dòng; người xác nhận so phiếu với hồ sơ và trả lại phiếu khi thiếu (quy tắc hai người, Q-55). Hệ thống vẫn chặn gửi khi đơn Hiệu lực, Tạm dừng, Chờ hiệu lực của người đó chưa có dòng, dòng thiếu quyết định, dòng Ngừng thiếu lý do. (3) Người cao tuổi không có đơn nào phải đối chiếu thì phiếu không có dòng vẫn gửi, xác nhận được, để đóng hạn CFG-M07-05. (4) Dòng Ngừng, Thay đổi liều theo cùng điều kiện như lệnh đơn thuốc ngoài phiếu: Bác sĩ có quyền kê đơn hợp lệ (BR-M06-05) tự quyết; người khác ghi căn cứ từ cơ sở kê bên ngoài (đơn ra viện ghi ngừng, đổi liều hoặc ý kiến bác sĩ điều trị, kèm tên cơ sở, người, ngày) trong lý do của dòng, dòng Thay đổi liều có đơn thay thế là đơn bên ngoài có cơ sở kê (BR-M07-05); không có căn cứ thì để Tiếp tục hoặc hỏi cơ sở kê trước khi gửi. Người xác nhận kiểm căn cứ; hệ thống không đối chiếu nội dung căn cứ. Phiếu là việc đối chiếu và ghi theo đơn của nơi có thẩm quyền, không thay việc khám, chẩn đoán, kê đơn. *(Sửa bởi Q-461: viện không kê đơn; dòng Ngừng do Bác sĩ quyết kèm lý do, dòng Thay đổi liều, Thêm mới cần căn cứ từ cơ sở kê)* | 11.5, BR-M07-05, BR-M07-09, BR-M06-05, Q-55, Q-57, Q-306 | 006, 001 |
| Q-412 | Hành chính có được ghi đánh giá đầu vào, nguyện vọng cuối đời, nguyện vọng khi điều trị lúc tiếp nhận không | *(Sửa theo Q-468: bỏ phần "Gia đình khai" của phiếu đánh giá; phiếu nguyện vọng do Hành chính ghi có hiệu lực ngay)* Chủ dự án 2026-11-17: được ghi bản Nháp tự khai theo lời người cao tuổi hoặc gia đình khi người cao tuổi còn Đang tiếp nhận, như Q-400. Phiếu đánh giá đầu vào: chỉ phần "Gia đình khai" (trường riêng, tách khỏi nhận xét của Bác sĩ); Bác sĩ ghi nhận xét, chọn mức chăm sóc, xác nhận. Phiếu nguyện vọng: Bác sĩ hoặc Điều dưỡng kiểm chứng thì thành Hiệu lực; nhận định tự quyết chỉ Bác sĩ ghi. Khác Q-400: bản Nháp không có hiệu lực tới khi được kiểm chứng (nguyện vọng là căn cứ quyết định lúc nguy kịch). Hành chính chỉ xem bản Nháp do chính mình ghi. Hoàn tất tiếp nhận không bị chặn; cảnh báo và nhắc theo CFG-M01-06. Bổ sung cùng ngày: Hành chính ghi "Gia đình khai" vào lần đánh giá đầu vào Nháp đang mở (kể cả do Bác sĩ, Điều dưỡng lập), không hủy Nháp đánh giá; phiếu nguyện vọng tối đa một Nháp mỗi loại, kiểm chứng bằng lệnh mang đủ nội dung phiếu, Bác sĩ hoặc Điều dưỡng Hủy nháp kèm lý do, còn Nháp thì không ghi thẳng phiên bản mới; cảnh báo, nhắc thực tế chỉ với phiếu nguyện vọng (Nháp đánh giá đầu vào thì Hoàn tất đã bị từ chối theo 5.6) | 5.2, 5.3, 5.6, 19.3, BR-M01-16, BR-M01-18, Phụ lục 26, 27 (chú thích ³⁰, ⁵⁰, ⁵²) | 001 |
| Q-413 | Lệnh nào trên đơn nội bộ cần Bác sĩ có quyền kê đơn hợp lệ (BR-M06-05), ngoài lệnh tạo đơn | Chủ dự án 2026-11-19: Gia hạn (đã có ở 006 FR-015) và Tiếp tục đơn nội bộ là cho dùng thuốc tiếp, nên cần Bác sĩ có quyền kê đơn hợp lệ tại thời điểm lệnh. Tạm dừng, Ngừng đơn nội bộ chỉ cần vai trò Bác sĩ như bảng FR-011, để vẫn dừng được thuốc khi giấy phép của bác sĩ hoặc phạm vi khám chữa bệnh của cơ sở hết hiệu lực; Điều dưỡng vẫn chỉ ra lệnh trên đơn bên ngoài có căn cứ từ cơ sở kê. *(Bỏ theo Q-461: không còn đơn nội bộ)* | 11.1, BR-M06-05, BR-M07-05, BR-M07-07, Q-411 | 006 |
| Q-414 | Khai báo cư trú ghi những gì trên hệ thống | Chủ dự án 2026-11-20: Hành chính khai báo với công an ngoài hệ thống; trên hệ thống chỉ lập khai báo (Cần khai báo) rồi ghi đã tiếp nhận kèm ảnh bằng chứng (đăng ký tạm trú kèm ngày hết hạn) để chuyển Đã xác nhận. Bỏ trạng thái Đã nộp, lệnh Ghi đã nộp (ngày nộp, kênh, cơ quan, mã hồ sơ) và Ghi bị từ chối; bị từ chối thì khai báo vẫn Cần khai báo, nhắc quá hạn chạy theo hạn cũ. Không liên kết cổng dịch vụ công. Giữ nhắc gia hạn, Hết hạn, khai báo xóa | 6.10, BR-M02-11, DBR-33 | 018 |
| Q-415 | Yêu cầu thay đổi lưu trú do viện lập có cần ý kiến người đại diện trước khi duyệt | Chủ dự án 2026-11-20: Có, trừ thay đổi nhỏ: Hành chính xác nhận với người đại diện (gặp, gọi điện, tin nhắn) kèm bằng chứng và ghi người đại diện đã xác nhận trước khi gửi Quản lý viện duyệt; yêu cầu người đại diện tự gửi qua cổng không cần | 6.6 | 004 |
| Q-416 | Người đại diện xác nhận trên ứng dụng được không | Chủ dự án 2026-11-20: Được: Hành chính gửi xác nhận, người đại diện xem chi phí rồi Đồng ý hoặc Không đồng ý kèm lý do; Đồng ý thay cho xác nhận kèm bằng chứng; quá CFG-M15-05 nhắc một lần, không tự hủy | 6.6 | 004, 012 |
| Q-417 | Có ghi ý kiến người cao tuổi về thay đổi lưu trú không | Chủ dự án 2026-11-20: Có, mục riêng, có nguồn; không chặn gửi duyệt; "Không đồng ý" thì gửi duyệt bắt buộc lý do; thay đổi nhỏ không cần; ý kiến ghi trước khi nội dung thực chất đổi thì cảnh báo | 6.6, 1.3, BR-M01-14, 15 | 004 |
| Q-418 | Sửa yêu cầu sau khi người đại diện đã xác nhận, hoặc Hành chính sửa yêu cầu người đại diện gửi qua cổng | Chủ dự án 2026-11-20: Đổi phần thực chất (loại, giá trị mới, ngày hiệu lực, giường, lịch đến, dịch vụ) thì phải xác nhận lại; đổi ghi chú, tệp thì không | 6.6 | 004 |
| Q-419 | Người duyệt muốn sửa nội dung yêu cầu | Chủ dự án 2026-11-20: Không sửa trực tiếp; có lệnh Trả về nháp (Chờ duyệt → Nháp, bắt buộc lý do), xác nhận cũ bị bỏ | 6.6 | 000, 004 |
| Q-420 | Phụ lục có cần ký trước khi áp dụng | Chủ dự án 2026-11-20: Có, trừ thay đổi nhỏ: duyệt tạo phụ lục Chờ ký; Hành chính ghi nhận ngày ký, người đại diện ký, bản scan (người ký phía viện không bắt buộc) thì phụ lục Chờ hiệu lực; chưa ký không áp dụng; ngày hiệu lực thực tế là ngày muộn nhất trong ngày mong muốn, ngày duyệt, ngày ký; phụ lục có số tăng dần theo hợp đồng; nhắc theo CFG-M02-17, báo Quản lý viện theo CFG-M02-18 | 6.6, Phụ lục 25 | 000, 004 |
| Q-421 | Ai hủy yêu cầu thay đổi lưu trú, phụ lục của yêu cầu bị hủy thế nào | Chủ dự án 2026-11-20: Nháp, Chờ duyệt: người lập, Hành chính, Quản lý viện; người đại diện chỉ hủy yêu cầu mình gửi; Đã duyệt: người duyệt. Phụ lục Chờ ký, Chờ hiệu lực chuyển Đã hủy, giữ giường bị hủy | 6.6 | 000, 004 |
| Q-422 | Người cao tuổi có nhiều người đại diện | Chủ dự án 2026-11-20: Một người xác nhận và ký là đủ; người đại diện khác được báo mức Nhẹ khi gửi duyệt và khi áp dụng; báo người đại diện khi yêu cầu bị từ chối, hủy, áp dụng không thành | 6.6 | 004, 009 |
| Q-423 | Khi nào báo Điều dưỡng xem xét kế hoạch chăm sóc khi đổi mức | Chủ dự án 2026-11-20: Ngay khi xác nhận đánh giá lại; phụ lục đổi mức áp dụng không báo lại nếu đã có phiên bản kế hoạch lập sau lần báo đó; chi phí vẫn theo mức của hợp đồng tới khi phụ lục áp dụng | BR-M01-03, BR-M04-20 | 001, 005 |
| Q-424 | (a) Gia đình không đồng ý đổi mức theo đánh giá lại; (b) dừng nhắc lập yêu cầu đổi mức; (c) chênh lệch giá khi chuyển giường gấp | Chủ dự án 2026-11-20: (a) Hành chính ghi quyết định: giữ mức cũ kèm thỏa thuận lựa chọn có rủi ro và ngày xem lại, hoặc rời viện (BF-10); (b) có quyết định thì dừng nhắc CFG-M03-02, đánh giá lại mới thì nhắc lại; (c) giường mới đắt hơn: tính giá cũ tới khi phụ lục đổi phòng áp dụng; rẻ hơn: giá mới từ ngày chuyển | 7.4, 8.1, CFG-M03-02 | 001, 004, 005, 010 |
| Q-425 | Tên gọi của chức năng "Thay đổi lưu trú" (6.6, BF-08) | Chủ dự án 2026-11-21: đổi tên hiển thị thành "Điều chỉnh hợp đồng" vì yêu cầu gồm cả dịch vụ, giường, mức chăm sóc, thời hạn, lịch đến, không chỉ loại lưu trú; "yêu cầu thay đổi lưu trú" đọc là "yêu cầu điều chỉnh hợp đồng". Chỉ đổi tên hiển thị và tài liệu; tên trong mã, API, mã loại yêu cầu giữ nguyên. Phụ lục, trạng thái không đổi tên | 6.6, BF-08 | 004 |
| Q-426 | Loại dịch vụ nào được thêm vào hợp đồng qua yêu cầu thay đổi lưu trú | Chỉ phục hồi chức năng, hoạt động đăng ký dài hạn, đưa đi khám (dịch vụ đi kèm đăng ký riêng, 6.4) và phụ phí chăm sóc (sửa theo Q-464: bỏ tiêm theo y lệnh). Dịch vụ chăm sóc đổi qua mức chăm sóc; phí lưu trú qua giường; buổi bán trú qua loại lưu trú, lịch đến; suất ăn, người thân ở lại, thuốc nguồn viện, vật phẩm tiêu hao, vật tư y tế đi theo luồng riêng (15.2, BF-12, BR-M07-14, UC-79), không đăng ký trong hợp đồng. Bớt được mọi dòng đang có. Dịch vụ thuộc gói thì công việc, điểm danh không sinh phí riêng; ngoài gói tính theo lần | 6.4, 6.6, 15.2 | 004 |
| Q-427 | BF-07 bước 4: kết quả xác nhận liều có thêm "Đã dùng muộn", "Hoãn có chủ đích" không; lý do, chỉ số trước khi dùng, liều đã Bỏ lỡ | Có. Yêu cầu sửa BF-07 ngày 2026-11-22. Đã dùng muộn ghi giờ thực tế khi liều Trễ, Hoãn hoặc Bỏ lỡ, tính như Đã dùng. Hoãn, Từ chối, Không thực hiện bắt buộc lý do; Hoãn không đổi mốc Bỏ lỡ. Đơn có chỉ số cần đo thì phải nhập chỉ số mới ghi Đã dùng, Đã dùng muộn; hệ thống không tự quyết định dùng thuốc theo chỉ số. Mâu thuẫn với Q-327 ("Bỏ lỡ vẫn là trạng thái cuối"): giữ Q-327, liều Bỏ lỡ ghi Đã dùng muộn bằng bản ghi kèm bản đính chính | 11.2, 11.3, BR-M07-26 | 006 |
| Q-428 | Nhận liều trước khi soạn thuốc | Có. Điều dưỡng ghi "Nhận liều", người khác không xác nhận được; tự hết sau [15 phút] (CFG-M07-08). Không đổi trạng thái liều; áp cho liều chung của tầng (Q-61); ghi ngoại tuyến không bị chặn, trùng thì BR-M07-20 | 11.3, BR-M07-26 | 006 |
| Q-429 | Mức quan trọng về thời gian của đơn (Thường / Quan trọng) và mức cảnh báo "Cao" | Có hai mức, mặc định Thường. Quan trọng: Bỏ lỡ sau [15 phút] (CFG-M07-09). Yêu cầu nêu cảnh báo mức "Cao" mâu thuẫn Q-113 (ba mức Nhẹ, Trung bình, Khẩn cấp) nên giữ Trung bình, thể hiện khác biệt bằng người nhận: báo ngay Điều dưỡng phụ trách, Trưởng tầng, Bác sĩ trực | 11.1, 11.2, BR-M07-02, 27, 9.3 | 006, 007, 009 |
| Q-430 | Trở về từ bệnh viện: đối tượng tạm dừng; đơn Quan trọng có trong giấy ra viện | Đối tượng tạm dừng là đơn (đã đúng ở 11.1, bỏ câu "liều: Tạm dừng" ở BF-07 bước 6). Đơn Quan trọng có trong giấy ra viện được Tiếp tục tạm kèm căn cứ giấy ra viện; Điều dưỡng chỉ với đơn bên ngoài, đơn nội bộ cần Bác sĩ có quyền kê đơn hợp lệ (giữ Q-413). *(Sửa bởi Q-461: Bác sĩ hoặc Điều dưỡng, có căn cứ giấy ra viện)* | 5.6, 11.1, BR-M07-09, 28 | 006, 001 |
| Q-431 | Phiếu đối chiếu: Trả lại, hạn 8 giờ, phiếu trở về từ bệnh viện, tự lập phiếu "theo yêu cầu chuyên môn" | Phiếu Mở → Chờ xác nhận → Đã xác nhận; Trả lại có lý do đưa về Mở. Phiếu trở về từ bệnh viện so với giấy ra viện và đơn trước nhập viện. Quá [4 giờ] cảnh báo Trung bình (giữ), quá [8 giờ] báo thêm Trưởng tầng, Quản lý viện, mức giữ Trung bình (Q-113, "Cao" không có). Không tự lập phiếu khi nhập đơn bên ngoài: mâu thuẫn Q-306, Q-307, Q-340, giữ các quyết định đó; hệ thống chỉ cảnh báo trùng hoạt chất (BR-M07-06) và người nhập tự lập phiếu bằng lệnh | 11.5, BR-M07-09, 25, 29 | 006, 007, 009 |
| Q-432 | Thuốc khi cần (PRN): chỉ định, giới hạn, nhắc ghi hiệu quả | Đơn PRN ghi chỉ định; khoảng cách tối thiểu, số lần tối đa, lý do mỗi lần và không sinh lịch liều đã có (BR-M07-04, Q-56). Thêm nhắc mức Nhẹ sau [60 phút] (CFG-M07-11) nếu chưa ghi hiệu quả | 11.1, 11.3, BR-M07-04 | 006 |
| Q-433 | Liều khi người cao tuổi vắng mặt có trạng thái "Vắng mặt" riêng không | Không thêm trạng thái. Đã có Tạm dừng (nằm viện, về nhà không mang thuốc) và Mang theo (BR-M07-03): không thành Bỏ lỡ, không cảnh báo, không tính phí (liều chỉ tính phí khi Đã dùng, Đã dùng muộn). Chỉ làm rõ câu chữ ở 11.2 | 11.2, BR-M07-03 | 006 |
| Q-434 | Thuốc gia đình gửi: kiểm tra khi tiếp nhận; Trả, Hủy kèm người chứng kiến | Kiểm bốn mục (nhãn, hạn dùng, bao bì, đúng tên), có mục Không đạt thì không được chọn "Được sử dụng". Hoàn trả, Hủy kèm người chứng kiến và thời điểm; thêm trạng thái Đã hủy do hết hạn dùng. Không bổ sung quy trình thuốc kiểm soát pháp lý (giữ Q-63) | 11.4, BR-M07-30 | 006 |
| Q-435 | Yêu cầu mua thuốc mức "Khẩn": Phụ trách bộ phận duyệt trước, Quản lý viện duyệt bổ sung trong 24 giờ | Tên mức giữ "Gấp" (11.7). Mâu thuẫn Q-284, 15.10, BR-M11-19: Phụ trách bộ phận không duyệt yêu cầu mua sắm, chỉ Quản lý viện duyệt. Giữ quy định đó; thêm báo Quản lý viện mức Trung bình khi yêu cầu Gấp chờ duyệt quá [24 giờ] (CFG-M11-12) | 11.7, 15.10, BR-M11-22 | 006, 019 |
| Q-436 | Tầng không có Điều dưỡng: mức cảnh báo, chỉ định Điều dưỡng tầng khác | Mức "Cao" không có (Q-113): giữ Trung bình, người nhận Trưởng tầng và Quản lý viện như BR-M07-21. Quản lý viện chỉ định Điều dưỡng tầng khác có giấy phép còn hiệu lực phụ trách tạm; quyền hết khi hết ca | 11.3, BR-M07-21, 31, Phụ lục 27 | 006, 008 |
| Q-437 | Phạm vi: tương tác thuốc, liều tối đa, tồn kho thuốc viện, thuốc gây nghiện | Người kê đơn chịu trách nhiệm kiểm tương tác và liều tối đa; không có tồn kho nên không cảnh báo thuốc viện sắp hết, sắp hết hạn (rủi ro chấp nhận); thuốc gây nghiện, hướng thần quản lý ngoài hệ thống theo quy định của Bộ Y tế (giữ Q-63) | BR-M07-23, 32 | 006 |
| Q-438 | Ai lập kế hoạch chăm sóc; còn bước duyệt không | **Gác lại 2026-11-22**: lập và duyệt kế hoạch chăm sóc thuộc luồng tiếp nhận (BF-01), không thuộc luồng chăm sóc hằng ngày; giữ quy trình Điều dưỡng lập, Gửi duyệt, người có quyền Duyệt kế hoạch chăm sóc duyệt (8.1, Q-07); nội dung dưới chưa áp dụng. Chủ dự án 2026-11-22: Bác sĩ lập kế hoạch chăm sóc cho từng người cao tuổi, dựa trên đánh giá (nhận xét, nhu cầu chăm sóc), và ban hành; không còn Gửi duyệt, Duyệt, Trả lại, trạng thái Chờ duyệt và quyền "Duyệt kế hoạch chăm sóc". Phiên bản có hiệu lực sớm nhất từ ngày hôm sau ngày ban hành (thay "ngày duyệt" ở Q-34). Bác sĩ hủy bản Nháp, thu hồi bản Chờ hiệu lực. Điều dưỡng, Nhân viên chăm sóc, Trưởng tầng, Quản lý viện chỉ xem. Người khỏe bình thường thì phiên bản có thể không có mục nào. Thay Q-07, phần duyệt kế hoạch của Q-10, Q-15 | 2.4, 8.1, BR-M04-19, Phụ lục 27 | 005, 002 |
| Q-439 | Công việc chăm sóc được lập theo ca hay theo tháng; ai lập | **Mở lại 2026-11-26 (Q-453)**, trước đó gác lại 2026-11-22. Chủ dự án 2026-11-22: Trưởng tầng lập công việc cho cả tháng của tầng mình sau khi lịch ca tháng đã công bố, công bố trước ngày đầu tháng; công việc chưa công bố ở trạng thái Nháp, nhân viên không thấy. Lệnh "Chép từ kế hoạch" (Trưởng tầng bấm) cho bản Nháp theo mục của phiên bản Hiệu lực và phân công của lịch ca; đây là ngoại lệ có giới hạn của Q-306, Q-307 vì chỉ chạy theo lệnh và kết quả là bản Nháp người dùng xem, sửa rồi công bố. Mỗi công việc vẫn thuộc một ca, có người thực hiện, phải khớp mục kế hoạch (vai trò, giờ trong khung). Người cao tuổi vào tầng giữa tháng: thêm từ ngày muộn nhất trong ngày hợp đồng hiệu lực, ngày Hoàn tất tiếp nhận, ngày kế hoạch hiệu lực. Kế hoạch đổi giữa tháng: hệ thống hủy công việc Chưa đến hạn của phiên bản cũ từ ngày hiệu lực và báo Trưởng tầng. Ngày [25] (CFG-M04-14) nhắc Trưởng tầng nếu tháng sau chưa công bố; ngày đầu tháng vẫn chưa thì báo Quản lý viện. Công việc phát sinh: Trưởng tầng, Điều dưỡng trong ca. Người phụ trách ca không còn lập công việc của ca; bỏ CFG-M04-01 | 8.3, 8.5, BR-M04-01, 03, 25, Phụ lục 25, 27 | 005 |
| Q-440 | Người thân, người cao tuổi xem công việc chăm sóc trong ngày thế nào | Chủ dự án 2026-11-22: màn "Lịch chăm sóc hằng ngày" ghép giờ bữa (Module 08), buổi hoạt động người đó tham gia hoặc mở cho toàn viện, mốc sinh hoạt cố định (Quản lý viện lập một danh sách chung, áp dụng từ ngày hôm sau) và công việc chăm sóc riêng đã công bố; chỉ xem, không tick. Trạng thái hiện: Hoàn thành (gồm trễ), Chưa hoàn thành, Không thực hiện (không kèm lý do); việc Đã hủy không hiện; liều thuốc không hiện. Mọi người thân có quan hệ Hiệu lực thấy tên việc và trạng thái, xem được mọi ngày, kể cả các tháng trước (giới hạn theo tháng đã công bố gác lại cùng Q-439); kết quả đo chỉ cho người có quyền xem sức khỏe có tác dụng; người cao tuổi không thấy kết quả đo. Thay phần "không có công việc chăm sóc" của Q-366 | 8.2, 14.6, 14.6a, Phụ lục 27 | 005, 012 |
| Q-441 | Khi nào phải lập bàn giao ca; ai xác nhận khi người phụ trách ca sau vắng | Chủ dự án 2026-11-22: bàn giao chỉ bắt buộc khi tới cửa sổ CFG-M09-04 mà ca còn công việc chưa đóng hoặc còn cảnh báo đang mở trong phạm vi ca; ca không còn gì tồn thì không bắt buộc, vẫn lập được. Người phụ trách ca lập; Người phụ trách ca sau xác nhận; vắng ca hoặc chưa xác nhận thì Trưởng tầng của phạm vi xác nhận thay, không cần có tên trong ca sau (sửa ghi chú 2026-11-05 ở 24.2). Việc tồn chuyển ca lúc xác nhận như cũ | 13.5, BR-M09-06, 07 | 008 |
| Q-442 | Ai đóng cảnh báo; có giới hạn thời gian theo dõi không | Chủ dự án 2026-11-22: chỉ Trưởng tầng (tầng của người cao tuổi) và Bác sĩ đóng cảnh báo, khi thấy vấn đề đã ổn, không giới hạn thời gian; bắt buộc kết quả xử lý. Điều dưỡng, Người phụ trách ca tiếp nhận, xử lý, ghi theo dõi, không đóng. Hệ thống chỉ tự đóng cảnh báo quá hạn của công việc, liều thuốc khi nguồn đã được làm, và khi người cao tuổi chuyển trạng thái cuối; cảnh báo tình trạng sức khỏe luôn do người đóng. Lặp lại sau khi đóng thì tạo cảnh báo mới. Không áp cho cảnh báo từ nút SOS, nút hỗ trợ khẩn cấp (luồng khẩn cấp, gác lại) | 9.4, BR-M05-03 | 007 |
| Q-443 | "Các lần chăm sóc tiếp theo theo dõi vấn đề cảnh báo" làm thế nào | Chủ dự án 2026-11-22: trong lúc cảnh báo đang mở, checklist của mọi ca hiện nhãn "Đang theo dõi: <loại>" trên thẻ người cao tuổi; Điều dưỡng, Nhân viên chăm sóc trong phạm vi ghi kết quả theo dõi vào cảnh báo (lần đo mới, nhận xét), không đổi trạng thái. Hệ thống không tự tạo công việc theo dõi; cần đo thêm thì Trưởng tầng lập công việc phát sinh | 8.5, 9.4 | 005, 007 |
| Q-444 | Ai lập công việc của ca | Chủ dự án 2026-11-23: chỉ Trưởng tầng, cho mọi ca của tầng được giao, kể cả lập trước. Người phụ trách ca (mọi vai trò) không lập; Điều dưỡng chỉ tạo công việc phát sinh. Thông báo "cần lập công việc" (người bán trú điểm danh đến, người cao tuổi trở về sau vắng) gửi Trưởng tầng của tầng. Phụ lục 27 ô Điều dưỡng dòng "Lập công việc tháng, công việc phát sinh" đổi T⁴¹ → P⁴¹. Sửa Q-306 (a), Q-313 phần lập công việc của ca | 19.3, Phụ lục 27, UC-24, BR-M04-02, Q-326 | 005 |
| Q-445 | Loại thay đổi "Giường" của điều chỉnh hợp đồng: chuyển sang giường cùng loại phòng có cần lập yêu cầu, ký phụ lục không | Chủ dự án 2026-11-23: không. Hợp đồng ghi loại phòng và đơn giá, không ghi giường cụ thể, nên chuyển sang giường khác cùng loại phòng là sắp xếp vận hành, dùng Chuyển giường trực tiếp (7.4). Loại thay đổi đổi tên hiển thị thành "Loại phòng" (mã trong hệ thống giữ nguyên): chỉ dùng khi đổi sang loại phòng khác loại phòng của hợp đồng (đổi phí lưu trú, đi đủ luồng, ký phụ lục); người lập chọn loại phòng mới rồi chọn giường trống thuộc loại đó để giữ trước tới ngày hiệu lực. Yêu cầu chọn giường cùng loại phòng bị chặn, trừ khi đi kèm đổi bán trú sang nội trú (giường đầu tiên) hoặc lập sau chuyển giường gấp (7.4) | 6.6, 7.4, BF-08 | 004 |
| Q-446 | Hạn tiếp nhận mức Nhẹ khi tầng không có ca hiện tại | Chủ dự án 2026-11-23 (khi test luồng BF-14): cảnh báo, sự cố mức Nhẹ mà tầng của người cao tuổi không có ca hiện tại thì hạn tiếp nhận là hết ca kế tiếp của tầng; không có ca kế tiếp (kể cả khi đã qua mốc lập bàn giao CFG-M09-04) thì hạn theo CFG-M05-01 | 9.3, BR-M05-01, BR-M05-19 | 007 |
| Q-447 | Phiếu đối chiếu thuốc lập nhầm (sai lý do) thì xử lý thế nào | Chủ dự án 2026-11-26 (khi test luồng BF-01): thêm lệnh Hủy phiếu. Bác sĩ hoặc Điều dưỡng có quyền ghi phiếu đối chiếu (Phụ lục 27 dòng "Đối chiếu thuốc, thuốc gia đình gửi") hủy được phiếu Mở hoặc Chờ xác nhận, bắt buộc lý do; phiếu chuyển Đã hủy. Hủy phiếu không đổi đơn thuốc nào (đơn đang Tạm dừng vẫn Tạm dừng) và không tính lại hạn đối chiếu [4 giờ] cùng cảnh báo quá hạn: phiếu lập lại tiếp tục mốc cũ. Phiếu Đã xác nhận không hủy được, chỉ đính chính (BR-M07-17) | 11.5, BR-M07-09, Q-55, Q-57 | 006 |
| Q-448 | Bác sĩ, Điều dưỡng chọn người thân khi ghi phiếu nguyện vọng (BR-M01-16: người cần báo chọn từ người thân có quan hệ Hiệu lực) nhưng Phụ lục 27 dòng "Người thân và quyền" ô Bác sĩ, Điều dưỡng là "—" | Chủ dự án 2026-11-26 (khi test luồng BF-01): thêm dòng Phụ lục 27 "Danh sách liên hệ người thân" (UC-55): Quản lý viện, Trưởng tầng, Bác sĩ, Điều dưỡng, Hành chính X. Nội dung chỉ gồm người thân có quan hệ Hiệu lực: họ tên, quan hệ, số điện thoại, người đại diện, người liên hệ chính, thứ tự liên hệ; không gồm quyền của người thân, giấy tờ tùy thân, địa chỉ. Dòng "Người thân và quyền" giữ nguyên. Dùng khi chọn người cần báo (BR-M01-16), người ký và ý kiến người thân trong phiếu nguyện vọng, người thân trong thỏa thuận lựa chọn có rủi ro, và khi báo người thân | 5.2, 14.6, BR-M01-16, Phụ lục 27 | 012, 001 |
| Q-449 | Vai trò thực hiện của mục kế hoạch chăm sóc chọn được những vai trò nào | Chủ dự án 2026-11-26 (khi test luồng BF-01): chỉ Nhân viên chăm sóc hoặc Điều dưỡng, vì người thực hiện công việc lập từ mục được chọn trong phân công chăm sóc của ca theo vai trò thực hiện (Q-325), và phân công chăm sóc chỉ gồm hai vai trò này. Vai trò khác bị từ chối khi lưu mục | 8.1, 8.3, Q-325 | 005 |
| Q-450 | Ô "Lý do sửa" trong hộp thoại soạn kế hoạch thừa, Điều dưỡng gửi duyệt rồi không biết xem bản Chờ duyệt ở đâu | Chủ dự án 2026-11-26: bỏ ô "Lý do sửa", gửi duyệt không bắt lý do; hệ thống ghi lý do thay đổi từ các yêu cầu xem xét Đang mở, không có thì để trống; Bác sĩ xem thay đổi so với kế hoạch Hiệu lực. Màn Kế hoạch chăm sóc có nhóm "Đang chờ Bác sĩ duyệt" (người gửi, lúc gửi). Sửa một phần Q-456, Q-457 | Q-456, Q-457, BR-M04-19 | 005 |
| Q-451 | Điều dưỡng xem các kế hoạch vừa được duyệt ở đâu | Chủ dự án 2026-11-26: màn Kế hoạch chăm sóc có tab “Đã duyệt” liệt kê các bản được duyệt trong 7 ngày gần nhất theo thời điểm duyệt, mới nhất trước, theo phạm vi xem và bỏ hồ sơ ở trạng thái cuối. Giữ cả bản Hết hiệu lực và bản Chờ hiệu lực đã bị bản mới hơn thay thế. Hiện người duyệt, dấu Tự duyệt nếu có, thời điểm duyệt và ngày áp dụng. Nút “Xem kế hoạch” mở màn kế hoạch của người cao tuổi đó. Mỗi trang 10 dòng, đổi tab về trang đầu | 8.1, Q-456, Q-457, Q-450, FR-059 | 005 |
| Q-452 | Trưởng tầng có phải nhập lại mốc giờ đã có trong kế hoạch chăm sóc khi lập công việc của ca không | Trên web, Trưởng tầng chọn trực tiếp mục và mốc của kế hoạch Hiệu lực tại ngày của mốc trong ca đã chọn. Dòng lấy loại, nội dung, giờ, vai trò và mức quan trọng từ mục kế hoạch. Trưởng tầng chọn người phù hợp theo Q-325 và Q-214 rồi bấm Lưu. Chọn mốc chỉ điền dòng trên màn. Công việc chỉ được lập bằng lệnh Lưu và vẫn qua kiểm tra của FR-017. Đây là ngoại lệ của Q-307 cho thao tác chọn mốc cụ thể | 8.3, Q-214, Q-307, Q-325, Q-444, FR-017 | 005 |
| Q-453 | Màn Lập công việc ca chỉ lập được một ca một ngày; Trưởng tầng muốn lập mỗi tháng một lần, công việc lặp theo lịch đã định trong kế hoạch chăm sóc | Chủ dự án 2026-11-26: mở lại Q-439, áp dụng BR-M04-01, 03, 25, FR-054 (005) như đã viết. Điều chỉnh: người thực hiện lấy theo phân công ca của từng ngày nếu đã có; ngày chưa có phân công thì là việc chung của tầng và được gán lại khi phân công công bố (cơ chế FR-024). Giữ bước Nháp rồi Công bố. Trưởng tầng phụ trách một tầng nên màn không có ô chọn tầng; màn chọn tháng thay ô ngày, ca. Lập lẻ một việc trong ca (Q-452) giữ cho việc phát sinh và bổ sung | Q-439, Q-444, Q-452, BR-M04-01, 03, 25 | 005 |
| Q-454 | Ai lập, duyệt món ăn và thực đơn tuần; thực đơn có chia theo chế độ ăn không | Chủ dự án 2026-11-24: (a) Nhân viên bếp tạo món gồm tên, mô tả, hình ảnh, không khai thành phần dị ứng, chế độ ăn phù hợp, kết cấu; món Nháp → Hiệu lực bằng lệnh Đưa vào dùng của Bếp, không Bác sĩ xác nhận. (b) Cả viện dùng **một thực đơn chung** theo tuần, mỗi ngày, mỗi bữa (danh mục bữa, Quản lý viện thêm bữa phụ) một danh sách món; không chia theo chế độ ăn, không món thay thế, bỏ món an toàn. (c) Hệ thống tự hiện cho Bếp số suất mỗi bữa (người cao tuổi, người thân ở lại, Quản lý viện và nhân viên có ca bao trùm giờ bữa) và số người cao tuổi theo từng loại dị ứng, không kèm tên; nhân viên không khai dị ứng. Bỏ kiểm tra độ phủ, lặp món, dị ứng: món nấu thế nào do Bếp quyết. (d) Bếp Gửi duyệt, Quản lý viện được báo và duyệt (Công bố hoặc Trả lại có lý do); Bếp Rút lại được; không báo Bác sĩ. Đổi món sau công bố có lý do, báo Quản lý viện. Nhắc CFG-M08-07 gửi Bếp, báo Quản lý viện. (e) Mọi người dùng app xem thực đơn hôm nay và tuần, thấy tất cả món; Quản lý viện xem danh sách thực đơn tuần được gửi tới. (f) Dị ứng do Bác sĩ ghi ở hồ sơ sức khỏe; Điều dưỡng, Nhân viên chăm sóc đối chiếu khi phục vụ; hệ thống không xác nhận suất, không chặn ghi nhận. Bản gán chế độ ăn giữ, là ghi chú hồ sơ, không gắn thực đơn, suất ăn. (g) Chốt suất chỉ đếm tổng suất mỗi bữa; phiếu theo tầng/khu và phiếu nhân viên, ghi món và số suất; bỏ suất đặc biệt, nhãn, xác nhận phục vụ suất đặc biệt (UC-77); giữ phát sinh, lưu mẫu. Bỏ BR-M08-02, 06, 07, CFG-M08-03. Sửa Q-142, Q-147, Q-283, Q-308, Q-333, Q-307 (e) phần món thay thế, món an toàn | 2.3, 12.1 → 12.6, 19.3, BR-M08-01, 02, 06 → 10, 13 → 16, Phụ lục 25, 26, 27, 30, BF-03, BF-04 | 011 |
| Q-455 | Nhân viên đã ghi kết quả công việc (Hoàn thành, Hoàn thành trễ) có được ghi nhận lại không | Chủ dự án 2026-11-24: có, khi ca của công việc còn diễn ra. Người đã ghi bấm "Ghi nhận lại" trên app, nhập kết quả mới và lý do; hệ thống lưu bản đính chính (cách A), bản gốc giữ nguyên (BR-M04-14). Hết ca thì người ghi không tự đính chính nữa; Người phụ trách ca, Trưởng tầng vẫn đính chính theo 19.3. Kết quả đo chỉ số không ghi nhận lại ở đây | BR-M04-14 | 005 |
| Q-456 | Lập và duyệt kế hoạch chăm sóc quá nhiều bước (lập Nháp, lưu mục, gửi duyệt kèm ngày hiệu lực, duyệt, chờ hiệu lực; có danh sách, so sánh phiên bản, thu hồi duyệt); có tinh gọn không | Chủ dự án 2026-11-25: có. Dữ liệu vẫn lưu theo phiên bản, giao diện không hiện phiên bản. Bác sĩ "Sửa kế hoạch" (hệ thống chép nội dung mới nhất còn dùng) rồi "Gửi duyệt", không nhập ngày hiệu lực; người có quyền duyệt (mặc định Bác sĩ) duyệt hoặc trả lại. Người chưa có kế hoạch Hiệu lực thì kế hoạch có hiệu lực ngay khi duyệt; đã có thì bản sửa có hiệu lực từ ngày hôm sau ngày duyệt. Thêm lệnh Rút lại (Chờ duyệt → Nháp); bỏ Thu hồi duyệt; bản Chờ hiệu lực không chặn sửa tiếp, bản sau được duyệt thì bản Chờ hiệu lực trước bị hủy. Bỏ màn lịch sử và so sánh phiên bản; khi xem bản sửa Chờ duyệt thì hiện thay đổi so với kế hoạch Hiệu lực. Q-438 vẫn gác lại | 8.1, BR-M04-19, Q-34, BF-01, BF-08 | 005 |
| Q-457 | Điều dưỡng không biết ai đang cần lập hoặc sửa kế hoạch chăm sóc (sau đánh giá của Bác sĩ, sau sự cố); thông báo dễ bị trôi. Người mới vào ở khỏe, không cần kế hoạch riêng, thì sao | Chủ dự án 2026-11-26: (a) Hệ thống lưu **yêu cầu xem xét kế hoạch chăm sóc** khi có nguồn phát sinh (sửa phần "không tạo yêu cầu" của Q-306); vẫn gửi thông báo như cũ. Nguồn: đánh giá đầu vào được xác nhận có ít nhất một nhu cầu chăm sóc mà người cao tuổi chưa có kế hoạch Hiệu lực (nguồn mới), đánh giá lại đổi mức hoặc nhu cầu, sự cố ngã, phụ lục đổi mức được áp dụng (giữ Q-423), lựa chọn chăm sóc giảm nhẹ. Không đặt hạn, không leo thang; hiện thời gian đã chờ. (b) Yêu cầu tự đóng khi một bản kế hoạch lập sau thời điểm phát sinh được duyệt; hoặc người có quyền Lập hay Duyệt kế hoạch chăm sóc đóng bằng lệnh "Không cần thay đổi" kèm lý do bắt buộc. Bản đó bị hủy trước khi được duyệt thì yêu cầu vẫn mở. (c) Màn Kế hoạch chăm sóc có hàng chờ "Cần lập hoặc sửa kế hoạch" theo phạm vi xem: mỗi người cao tuổi một dòng, gom mọi yêu cầu đang mở, kèm người có bản Bác sĩ trả lại và bản đang soạn. (d) Người chưa có kế hoạch mà không có trong hàng chờ theo lịch chung của viện, vẫn được lập công việc từ lịch đo, lịch bữa, hoạt động; bỏ dấu "chưa có kế hoạch chăm sóc hiệu lực". Chủ dự án cắt cùng ngày: không có trạng thái kế hoạch riêng, số đếm trên menu, bộ lọc, phần mobile. Yêu cầu xem xét là tác động kèm lệnh của actor (Bác sĩ xác nhận đánh giá, ghi sự cố, áp dụng phụ lục, ghi lựa chọn chăm sóc giảm nhẹ), ghi trong cùng lệnh đó, nên không trái nguyên tắc "hệ thống không tự tạo" của Q-306 | 8.1, BR-M04-20, Q-306, Q-423, Q-456, FR-009 (005) | 005, 001 |
| Q-458 | Bỏ bản sửa kế hoạch đang soạn có cần lý do không, khi đã có "Lý do sửa" | Chủ dự án 2026-11-26: người lập tự bỏ bản Nháp của chính mình (chưa gửi Bác sĩ) thì không cần lý do, chỉ xác nhận; nhật ký ghi người và thời điểm. Bỏ bản Chờ duyệt, hoặc người có quyền duyệt bỏ bản của người khác, vẫn bắt buộc lý do. Sửa một phần Q-456 | Q-456, BR-M04-19 | 005 |
| Q-459 | Phí lưu trú của hợp đồng nội trú tính theo tháng thu theo ngày thực tế hay trọn tháng | Chủ dự án duyệt 2026-11-27 (góp ý demo BF-10): nội trú **dài hạn** thu trọn tháng, kể cả tháng đầu, tháng cuối và tháng quá hạn hợp đồng, không trừ ngày vắng, một khoản mỗi tháng; tháng có Giải phóng giường vẫn thu đủ; đổi giá giữa tháng áp từ tháng sau (giá tại ngày tính phí đầu tiên của tháng). Nội trú **ngắn ngày** giữ cách tính theo ngày (giá tháng chia số ngày của tháng), kể cả ngày quá hạn; tháng có ngày ngắn ngày thì cả tháng tính theo ngày. Hợp đồng giá ngày và bán trú giữ cách tính cũ | 15.7, BR-M11-09, BR-M02-06 | 010 |
| Q-460 | Hệ thống có in biên nhận cho gia đình nộp tiền không (Q-385 để phiếu thu cho phần mềm kế toán) | Chủ dự án duyệt 2026-11-27 (góp ý demo BF-10): có biên nhận nộp tiền PDF trình bày đầy đủ cho khoản nộp đã xác nhận, số theo mã giao dịch (không lập dãy số phiếu thu), ghi không thay hóa đơn; sửa cùng ngày: thêm biên nhận hoàn tiền, hoàn cọc và bảng kê giao dịch đã chọn; trừ chi phí không có biên nhận; hóa đơn vẫn ở phần mềm kế toán | BR-M11-16, 15.9 | 017 |
| Q-461 | Viện có tự khám, chẩn đoán, kê đơn thuốc nội bộ cho người cao tuổi không | Chủ dự án 2026-11-27: Không. (a) Viện không khám bệnh, chữa bệnh, không chẩn đoán, không kê đơn; hệ thống không lưu giấy phép hoạt động của cơ sở, bỏ quyền chẩn đoán, kê đơn theo giấy phép (BR-M06-05). Module 06 chỉ ghi kết quả khám, chẩn đoán, điều trị của cơ sở y tế bên ngoài (10.2). Giữ module Thuốc. (b) Mọi đơn thuốc là đơn của cơ sở y tế bên ngoài, bắt buộc cơ sở kê, nhập đúng theo toa và đi qua phiếu đối chiếu (11.5); bỏ đơn nội bộ, thời hạn 30/90 ngày của đơn nội bộ, chặn kê thuốc kiểm soát đặc biệt và cờ cho kê nội bộ trong danh mục thuốc. (c) Bác sĩ được Tạm dừng, Ngừng mọi đơn kèm lý do, không cần căn cứ bên ngoài (an toàn, ví dụ phản ứng thuốc); Điều dưỡng chỉ khi có căn cứ từ cơ sở kê. Tiếp tục, Tiếp tục tạm, Gia hạn, đổi liều, đổi thuốc do Bác sĩ hoặc Điều dưỡng, luôn cần căn cứ từ cơ sở kê bên ngoài. (d) Viện có một Bác sĩ nên không áp quy tắc hai người cho phiếu đối chiếu: phiếu Điều dưỡng lập do Bác sĩ xác nhận, Bác sĩ lập thì tự xác nhận; dòng Thay đổi liều, Thêm mới bắt buộc căn cứ từ cơ sở kê, dòng Ngừng như (c). (e) Giấy phép hành nghề của nhân viên vẫn theo dõi (BR-M09-05, CFG-M06-02). Sửa Q-55, Q-411, Q-413, Q-430 | 2.3, 10.2, 10.4, 11.1, 11.5, 19.3, 21, BR-M06-05, BR-M07-05, 23, 27, 28, CFG-M06-02, Phụ lục 26, 27, 29, 30, BF-07 | 006, 007, 002 |
| Q-462 | Kỳ tính phí lưu trú nào được dùng cho loại lưu trú nào (6.3 chỉ ghi "giá theo tháng / ngày / buổi") | Chủ dự án duyệt 2026-11-28: **nội trú dài hạn** chỉ giá tháng (thu trọn tháng, Q-459); **nội trú ngắn ngày** giá tháng (chia theo ngày, Q-459) hoặc giá ngày; **bán trú** giá tháng (chia theo buổi có lịch, BR-M11-09) hoặc giá buổi. Lập, sửa hợp đồng với tổ hợp khác bị chặn. Danh mục có thể có dịch vụ "buổi bán trú" kỳ tính tháng bên cạnh dịch vụ kỳ tính buổi; hợp đồng bán trú đăng ký dòng buổi bán trú có kỳ tính trùng kỳ tính phí của hợp đồng (chặn Gửi ký nếu không trùng), nên không cần giá khác chuẩn. Tương tự, mỗi loại phòng có thể có dịch vụ phí lưu trú kỳ tính tháng và kỳ tính ngày; hợp đồng nội trú đăng ký phí lưu trú của loại phòng có kỳ tính trùng kỳ tính phí của hợp đồng (chặn Gửi ký nếu khác), và tính phí, dự kiến chi phí, số ngày còn đủ tiền tra phí lưu trú theo loại phòng và kỳ tính của hợp đồng (chủ dự án chốt 2026-11-28). Buổi phát sinh luôn tính theo dịch vụ buổi bán trú kỳ tính buổi (giá buổi của hợp đồng nếu có, không thì phiên bản đơn giá). Yêu cầu đổi loại lưu trú mang kỳ tính phí mới; bắt buộc khi kỳ cũ không hợp loại mới. Hợp đồng đã Hiệu lực trước quyết định này giữ kỳ cũ tới khi có phụ lục | 6.3, 6.4, 6.6, BR-M11-09 | 004, 010 |
| Q-463 | Duyệt các đề xuất BF-06 của Đức Anh ngày 2026-11-23 (ba lượt, đã cài và gộp PR #226, #236) | Chủ dự án duyệt 2026-11-28: (1) cảnh báo cùng vụ được gắn vào sự cố đang mở của cùng người cao tuổi, khác vụ thì tạo sự cố riêng; (2) việc tiếp theo của sự cố là công việc phát sinh có căn cứ sự cố, bàn giao hiện "Chưa ghi việc tiếp theo"; (3) nút hỗ trợ khẩn cấp gửi được trên web, tầng xảy ra, Khu vực chung, người ngoài ca gửi được, tìm người cao tuổi toàn viện, nhắn thêm, rút yêu cầu, "Tôi đến giúp", người gửi đóng hoặc chuyển sự cố bằng một lệnh; (4) lần báo sau gộp vào cảnh báo thủ công giữ người báo, mô tả; (5) chuyển viện chọn "ngay bây giờ" hoặc giờ, người đi cùng chọn từ nhân viên cùng ca; Ghi nhận trở về ghi diễn biến "Đã về viện" vào sự cố và báo người xử lý; khối "Cần gọi điện" trên màn sự cố và lý do gọi ở thông báo (Q-388). Trên web, nút hỗ trợ khẩn cấp đặt ở thanh trên cùng của mọi màn nhân viên. Không làm: báo riêng hai tầng. Sửa Q-375, BR-M05-29 | 5.6, 9.4, BR-M05-14, 29, 30, UC-99 | 005, 007, 008, 009 |
| Q-464 | Phí chăm sóc theo mức gồm những gì; chăm sóc người yếu tính phí thế nào; phí tháng của dịch vụ trong hợp đồng thu thế nào; còn dịch vụ y tế nào không | *(Bổ sung theo Q-469: việc theo từng mức)* Chủ dự án chốt 2026-11-29 (đối chiếu bảng giá công khai của các viện tư nhân): **(1) Phí chăm sóc theo mức đã gồm:** hỗ trợ vệ sinh cá nhân, tắm rửa; hỗ trợ ăn, đút ăn; ăn 4 bữa mỗi ngày theo chế độ ăn (Module 08); giặt quần áo, ga gối; đo chỉ số hằng ngày theo lịch; xoa bóp, tập nhẹ và sinh hoạt chung theo lịch của viện. Hợp đồng và cổng người thân hiện danh sách này. Mức chăm sóc vẫn quyết định loại phòng (BR-M03-01). **(2) Phụ phí chăm sóc theo tháng** (loại dịch vụ mới): nuôi ăn qua sonde, chăm sóc sonde tiểu, thay băng vết thương hoặc vết loét (Quản lý viện lập các mức trong danh mục), chăm sóc mở khí quản, chăm sóc thở oxy và hút đàm. Đăng ký trong hợp đồng hoặc thêm, bớt qua phụ lục (sửa Q-426); vật tư tiêu hao đi theo luồng vật phẩm (15.2). **(3) Thu phí tháng của dịch vụ trong hợp đồng:** phí chăm sóc theo mức và phụ phí chăm sóc đi kèm nguồn ngày lưu trú (nội trú) hoặc buổi bán trú có lịch, tính như phí lưu trú: nội trú dài hạn trọn tháng một khoản (Q-459) khi dòng có hiệu lực cả tháng; nội trú ngắn ngày và tháng thêm, bớt dòng giữa chừng chia theo ngày; bán trú chia theo buổi có lịch kèm hệ số có mặt (BR-M11-09); ngày vắng nội trú vẫn tính, dừng từ ngày giải phóng giường (BR-M02-07). Trước đây chưa có nguồn nào lập khoản phí chăm sóc theo mức. **(4) Bỏ khám chữa bệnh** (tiếp Q-461): không có dịch vụ tiêm, truyền dịch, truyền đạm, khí dung, thụt tháo, rửa bàng quang, xét nghiệm, chiếu chụp; bỏ loại dịch vụ "Tiêm theo y lệnh" (dịch vụ đã có chuyển Ngừng hiệu lực, khoản đã lập giữ nguyên). Đưa đi khám giữ lại vì chỉ là đưa người tới cơ sở y tế ngoài. **(5) Không làm:** gói có số lần dịch vụ đi kèm, chăm sóc tại nhà, phụ phí lễ Tết. **(6) Số ngày còn đủ tiền** (BR-M11-13) cộng phí chăm sóc theo mức và phụ phí chăm sóc vào phí một ngày. **(7) Kỳ đã chốt trước Q-464** không có phí chăm sóc: hệ thống không tự thu lại; viện muốn thu thì Hành chính lập khoản nhập tay có lý do, Quản lý viện duyệt từng khoản (15.6). **(8)** Phí lưu trú, phí chăm sóc theo mức, phụ phí chăm sóc là phí cố định của hợp đồng, luôn thu: dấu "thuộc gói" trên các dòng này (dữ liệu cũ) không làm khoản bằng 0 (BR-M11-03 chỉ áp cho dịch vụ đi kèm, vật phẩm). Sửa Q-426, BR-M11-13 | 6.4, 6.6, 15.2, Q-426, BR-M11-09 | 004, 010, 012 |
| Q-465 | Người phụ trách ca có được kết thúc phân công trong ca không; giao Trưởng tầng có use case, dòng quyền riêng không | Chủ dự án chốt 2026-11-29 (bổ sung BF-13): **(1)** Người phụ trách ca được kết thúc phân công đang hiệu lực trong ca của mình, khi đang có mặt và trong giờ ca, bắt buộc lý do; không lập, không hủy phân công, không phân công trên lịch Nháp (vẫn chỉ Trưởng tầng, Quản lý viện). Lý do: ca không có Trưởng tầng (ví dụ ca đêm) vẫn có người gỡ nhân viên không làm được việc, trả công việc về việc chung; cùng hướng Q-35. Ghi lại theo spec 008 FR-027, không đổi hành vi. **(2)** Giao Trưởng tầng có use case riêng UC-104 và dòng riêng ở Phụ lục 27: chỉ Quản lý viện thực hiện, Trưởng tầng xem. **(3)** BF-13 thêm bước 1a (giao Trưởng tầng), 3a, 3b (lập, kiểm tra phân công), 9a (phân công trên lịch đã công bố) và ba nhánh ngoại lệ về phân công | 13.3, 13.4, 19.3, Phụ lục 26, 27, BF-13 | 008 |
| Q-466 | Trong luồng tiếp nhận nhiều vai trò (BF-01), người làm bước sau biết tới lượt mình thế nào | Chủ dự án chốt 2026-11-29: hệ thống gửi **thông báo tới lượt** cho bốn bước bàn giao của BF-01: (1) lập lượt đăng ký tiếp nhận thì báo Bác sĩ trực "hồ sơ mới cần đánh giá đầu vào"; (2) hợp đồng chuyển Chờ ký và có yêu cầu đặt cọc thì báo Kế toán "hợp đồng chờ thu tiền cọc"; (3) đánh giá đầu vào được xác nhận thì báo Hành chính; (4) đặt cọc của hợp đồng chuyển Đã đáp ứng thì báo Hành chính. Chỉ khi người cao tuổi còn Đang tiếp nhận và có lượt đăng ký mở. Mức Thông thường, mỗi lần một thông báo, không leo thang, không nhắc lại; nội dung chỉ thông tin chung (họ tên, mã hồ sơ; không sức khỏe, không số tiền). Việc còn lại hiện ở "Việc của tôi" (000 FR-073 → FR-076) tới khi làm xong. Luồng khác giữ thông báo hiện có | 6.1, 6.3, 6.5, BF-01 | 004, 009 |
| Q-467 | Ý kiến của người cao tuổi về việc vào ở (Q-356) có cần bằng chứng để tin được không | Chủ dự án chốt 2026-11-29: có, theo nguồn: nguồn là chính người cao tuổi và ý kiến Đồng ý hoặc Không đồng ý thì bắt buộc tệp bản ký hoặc điểm chỉ của người cao tuổi (scan hoặc ảnh); nguồn là người thân, nhân viên quan sát, hoặc ý kiến Không bày tỏ được thì bắt buộc ghi chú hoàn cảnh ghi nhận và người chứng kiến, tệp không bắt buộc. Tệp gắn vào ý kiến, xem được bởi người xem được lượt đăng ký; ý kiến đã ghi không sửa, thay bằng ý kiến mới (BR-M01-14). Không là điều kiện tiếp nhận (giữ Q-356). Chủ dự án chốt 2026-11-30: áp cùng luật cho ý kiến người cao tuổi ghi trong yêu cầu điều chỉnh hợp đồng (Q-417, 6.6): nguồn là người cao tuổi với Đồng ý, Không đồng ý thì bắt buộc tệp; nguồn nhân viên ghi nhận hoặc Chưa nói được thì bắt buộc ghi chú hoàn cảnh và người chứng kiến | 6.1, 6.6 | 004 |
| Q-468 | Phần gia đình khai lúc tiếp nhận (hồ sơ sức khỏe ban đầu; dị ứng, bệnh nền, tiền sử; nguyện vọng cuối đời và khi điều trị) có cần Bác sĩ xác nhận, kiểm chứng không; phiếu đánh giá đầu vào gồm những gì | Chủ dự án chốt 2026-11-30, sửa Q-216, Q-217, Q-360, Q-400, Q-412: **(1)** Phần do Hành chính ghi theo lời gia đình hoặc người cao tuổi (có nguồn, người trả lời; phiếu nguyện vọng cuối đời có bản ký) **có hiệu lực ngay**: không có bước Bác sĩ xác nhận hồ sơ, kiểm chứng mục hay kiểm chứng phiếu; bỏ dấu "chưa kiểm chứng", bản Nháp tự khai của phiếu nguyện vọng, cảnh báo và nhắc của BR-M01-17, BR-M01-18. Hồ sơ sức khỏe ban đầu không còn bước xác nhận: lưu là dùng được, sửa trực tiếp, mỗi lần sửa ghi nhật ký; hồ sơ đã được xác nhận trước ngày này giữ nguyên và chỉ sửa bằng đính chính. **(2)** Người ghi giữ như Q-400, Q-412: Hành chính ghi, sửa ba phần (hồ sơ sức khỏe ban đầu; mục dị ứng, bệnh nền, tiền sử; hai phiếu nguyện vọng) chỉ khi người cao tuổi Đang tiếp nhận và chỉ xem phần mình ghi; Bác sĩ, Điều dưỡng xem, ghi, sửa hoặc bổ sung khi thấy sai, và ghi khi gia đình báo thay đổi sau tiếp nhận. Bác sĩ làm việc chuyên môn: đánh giá đầu vào, đối chiếu thuốc, kế hoạch chăm sóc. **(3)** Phiếu nguyện vọng bỏ nhận định khả năng tự quyết và ngày xem lại của nhận định (BR-M01-15, Q-216, Q-360 phần phiếu nguyện vọng); phiếu vẫn ghi người trả lời, quan hệ, bản ký. Thỏa thuận lựa chọn có rủi ro (8.1) không đổi. **(4)** Phiếu đánh giá đầu vào bỏ phần "Gia đình khai" (trùng hồ sơ sức khỏe ban đầu) và bỏ "loại hình lưu trú đề xuất"; phiếu hiện mức gia đình chọn (mức dự kiến của lượt đăng ký) để Bác sĩ cân nhắc rồi tự chọn mức, hệ thống không chọn sẵn (Q-307). Hành chính không lập, không xem phiếu đánh giá, chỉ xem mức chăm sóc. **(5)** Hồ sơ sức khỏe ban đầu gộp "ghi chú nhu cầu chăm sóc ban đầu" và "nhu cầu phục hồi chức năng" thành một ô "ghi chú nhu cầu chăm sóc, phục hồi ban đầu" (văn bản tham khảo; dữ liệu cũ nối vào ô mới); nhóm máu giữ, không bắt buộc; nhu cầu dinh dưỡng giữ làm tham khảo. Không đổi Q-461 | 5.2, 5.3, 5.6, 19.3, BR-M01-15, 17, 18, BF-01 | 001 |
| Q-469 | Ba mức chăm sóc khác nhau ở việc gì (mục 4 chỉ có tên mức; Q-464 (1) ghi phần đã gồm chung cho cả ba mức) | Chủ dự án chốt 2026-11-30: giữ ba mức; mỗi mức có **danh sách việc theo cường độ**, ghi ở mô tả dịch vụ chăm sóc của mức (6.4), Quản lý viện sửa được. Khởi tạo: **Cơ bản**: người cao tuổi tự đi lại, ăn, vệ sinh; nhân viên nhắc và hỗ trợ khi cần; đo chỉ số theo lịch chung. **Thường xuyên**: hỗ trợ một phần hằng ngày (tắm, vệ sinh, thay đồ, đi lại, đưa đi ăn); giám sát uống thuốc; đo chỉ số dày hơn. **Đặc biệt**: phụ thuộc hoàn toàn hoặc nằm tại giường: tắm, vệ sinh, thay tã tại giường; đút ăn; xoay trở chống loét; theo dõi sát theo giờ; kỹ thuật (sonde, oxy, mở khí quản…) vẫn là phụ phí chăm sóc (Q-464 (2)). Danh sách chỉ để hiển thị ở hợp đồng, phiếu đánh giá và cổng người thân, cùng phần đã gồm chung của Q-464 (1); hệ thống không tự chọn mức, không tự sinh công việc chăm sóc (Q-280, Q-306, Q-307) | 4, 6.4, Q-464 | 001, 004 |
| Q-470 | Đánh giá đầu vào làm trước hay sau khi lập hợp đồng; mức chăm sóc của hợp đồng do ai chọn | Chủ dự án chốt 2026-11-30, thay Q-300, sửa Q-301: lượt đăng ký ghi mức dự kiến (mong muốn của gia đình) → Bác sĩ khám trực tiếp, ghi nhận xét, chọn mức (khác mức dự kiến thì trao đổi với gia đình ngoài hệ thống, ghi được vào nhận xét) và xác nhận đánh giá → Hành chính phân bổ giường theo mức đã đánh giá → Hành chính lập hợp đồng. **Chặn** lập hợp đồng khi người cao tuổi chưa có lần đánh giá Đã xác nhận; **mức của hợp đồng là mức chăm sóc hiện hành** (lần đánh giá Đã xác nhận gần nhất): Hành chính không chọn, không sửa; lưu hợp đồng Nháp mà mức khác mức hiện hành thì bị từ chối. Bán trú làm như nội trú. Màn tiếp nhận chỉ chặn các bước mà lệnh bị chặn (lập hợp đồng khi chưa có đánh giá; ghi nhận đã ký khi chưa có giường, Q-28; thu cọc khi hợp đồng chưa Chờ ký, Q-225); bước khác làm trước bước đứng trước thì chỉ nhắc. Đánh giá lại khi đang lưu trú đổi mức thì vẫn qua phụ lục (BR-M01-03, 6.6); cảnh báo lệch mức của BR-M02-22 còn cho hợp đồng Nháp, Chờ ký, Hiệu lực lập trước khi mức đổi | 4, 5.3, 6.1, 6.3, BR-M02-22, BF-01 | 004 |
| Q-471 | Hợp đồng có được không yêu cầu đặt cọc không; khoản cần đặt cọc do ai nhập | Chủ dự án chốt 2026-11-30, sửa Q-225, 6.5: **mọi hợp đồng đều đặt cọc**; bỏ lựa chọn "Không yêu cầu đặt cọc" và trạng thái Không yêu cầu (hợp đồng đã ghi không yêu cầu cọc trước ngày này giữ nguyên). Khoản cần đặt cọc do **hệ thống tính** khi lưu hợp đồng, Hành chính không nhập: CFG-M02-19 (số tháng, mặc định 1) × phí cố định một tháng của hợp đồng = phí lưu trú hoặc buổi bán trú + phí chăm sóc theo mức + phụ phí chăm sóc, theo đơn giá tại ngày bắt đầu (đơn giá riêng của hợp đồng nếu có). Quy ra một tháng: dòng giá tháng lấy đơn giá; dòng giá ngày lấy đơn giá × 30, hợp đồng ngắn ngày dưới 30 ngày thì × số ngày của hợp đồng; dòng giá buổi lấy đơn giá × số buổi một tuần theo lịch đến của hợp đồng × 4. Dịch vụ đi kèm không vào cọc. Thiếu đơn giá thì chưa tính được và Gửi ký bị chặn. Phụ lục đổi phí cố định thì khoản cọc tính lại (6.5). Khoản cọc hiện ở Tóm tắt chi phí và chi tiết hợp đồng | 6.3, 6.5, Q-225, CFG-M02-19, BF-01 | 004, 017 |

### 24.4. Điểm cần đối chiếu trước khi triển khai

Các quyết định dưới đây đã chốt để viết spec, nhưng dựa trên lập luận của nhóm phân tích. Trước khi đưa hệ thống vào vận hành tại một viện cụ thể, mỗi dòng cần được người nêu ở cột "Người đối chiếu" xác nhận. Đây không phải quyết định còn mở: spec không chờ các dòng này.

**Phạm vi đồ án (Q-304):** đồ án không có viện và người vận hành thật, nên mọi dòng dưới đây được chấp nhận là giả định của đồ án và chỉ đối chiếu khi triển khai thật. Riêng Q-63 là giả định có rủi ro pháp lý: nếu viện thuộc diện áp dụng Thông tư 27/2024/TT-BYT thì phải bổ sung sổ nhập, xuất, tồn thuốc gây nghiện, hướng thần. Văn bản pháp lý của các dòng nhóm "Pháp lý" nằm ở Phụ lục 29.

| Nhóm | Quyết định | Nội dung cần đối chiếu | Người đối chiếu | Nếu kết quả khác |
| --- | --- | --- | --- | --- |
| Pháp lý | Q-215 | Mốc 30 ngày đăng ký tạm trú, thông báo lưu trú, trường hợp thường trú cùng xã/phường (Luật Cư trú 2020 (Luật số 68/2020/QH14, sửa đổi bởi Luật số 118/2025/QH15 từ 01/7/2026), Điều 27, 30). Luật số 118/2025/QH15 mở rộng nghĩa vụ thông báo lưu trú qua đêm cho "cơ sở lưu trú khác": viện có thuộc diện này không, hạn thông báo (CFG-M02-12) | Tư vấn pháp lý | Sửa CFG-M02-11, CFG-M02-12; mở Q mới nếu đổi quy tắc |
| Pháp lý | Q-03 | Mẫu bản đồng ý theo Luật Bảo vệ dữ liệu cá nhân số 91/2025/QH15 và Nghị định 356/2025/NĐ-CP, thay Nghị định 13/2023/NĐ-CP từ 01/01/2026; có phải ghi nhật ký mỗi lần nhân viên xem dữ liệu sức khỏe không | Tư vấn pháp lý | Bổ sung cơ chế ở spec 002 và spec 016 FR-062 |
| Pháp lý | Q-348, Q-351, Q-353, Q-354, Q-355 | Đối chiếu văn bản gốc: Bộ luật Dân sự 2015 Điều 20, 22, 23, 136; Luật Bảo vệ dữ liệu cá nhân 91/2025/QH15 Điều 9, 19, 24 và Nghị định 356/2025/NĐ-CP; Luật Khám bệnh, chữa bệnh 2023 Điều 8, 10, 13, 15; Luật Người cao tuổi 2009 Điều 3. Các quyết định dựa trên trang tra cứu thứ cấp (2026-10-18) | Tư vấn pháp lý | Sửa BR-M01-15, 5.1, 14.1; mở Q mới |
| Pháp lý | Q-355 | Tư cách đại diện khác quyết định của Tòa án (ví dụ văn bản ủy quyền do người cao tuổi lập khi còn tự quyết): loại giấy tờ hợp lệ, cách xác minh, phạm vi theo từng mục đích xử lý, chia sẻ dữ liệu (tư vấn 2026-10-19) | Tư vấn pháp lý | Mở Q mới sửa BR-M01-15, 5.1; spec 001, 012 |
| Pháp lý | Q-367 | Nhóm dữ liệu sức khỏe, chi phí người cao tuổi được xem trực tiếp trên app; thời hạn, hình thức cung cấp khi có yêu cầu hợp lệ (tư vấn 2026-10-19) | Tư vấn pháp lý | Mở Q mới; spec 012 (FR-084), 007, 011, 017 |
| Pháp lý, chuyên môn | Q-63 | Thuốc gây nghiện, hướng thần: sổ theo dõi, đếm số lượng còn, người chứng kiến (đối chiếu Thông tư 20/2017/TT-BYT, sửa đổi bởi Thông tư 27/2024/TT-BYT từ 30/01/2025, và Luật Dược sửa đổi số 44/2024/QH15: sổ nhập, xuất, tồn, biên bản nhận lại thuốc); viện có thuộc diện áp dụng không | Dược sĩ, tư vấn pháp lý | Bổ sung yêu cầu ở spec 006 |
| Chuyên môn | Q-280, Q-281 | Bác sĩ đánh giá bằng nhận xét, không thang điểm, không cờ nguy cơ; nội dung bắt buộc của nhận xét (có cần mục "lưu ý chăm sóc" riêng) | Bác sĩ của cơ sở | Sửa mẫu nhận xét; mở Q mới nếu cần thang điểm lại |
| Vận hành | Q-300, Q-301, Q-302 | *(Q-470 đổi thứ tự 2026-11-30: đánh giá đầu vào trước, hợp đồng sau)* Thứ tự tiếp nhận thực tế: gia đình chọn loại lưu trú, mức chăm sóc, dịch vụ và giường khi lập hợp đồng, Bác sĩ đánh giá sau; cách xử lý khi mức Bác sĩ chọn khác hợp đồng; mức thông báo Trung bình cho Hành chính | Quản lý viện, Hành chính, Bác sĩ | Mở Q mới nếu đổi thứ tự hoặc điều kiện tiếp nhận |
| Chuyên môn | Q-291 | Danh mục nhu cầu chăm sóc khởi tạo; tiêu chí phân biệt ba mức chăm sóc; trọng số của ba mức | Bác sĩ, Quản lý viện | Sửa danh mục, tham số; không đổi spec |
| Tài chính | *(Bỏ theo Q-395)* Q-08 | Bảng chính sách phí khi vắng thực tế của viện, gồm dòng "Đi khám trong ngày", "Lý do khác" | Kế toán, Quản lý viện | Nhập bảng cấu hình; không đổi spec |
| Tài chính | Q-05 | Cột và định dạng file xuất cho phần mềm kế toán của viện | Kế toán | Sửa mục 23 và spec 010 FR-039 |
| Tài chính | Q-251, Q-259, Q-269; CFG-M11-06 | Mức vượt 10% khi mua hộ; căn cứ mua gấp | Kế toán, Quản lý viện | Sửa tham số; mở Q mới nếu đổi quy tắc |
| Tài chính | Q-252, Q-257, Q-268 | Thông báo "đã ghi nhận khoản nộp" | Kế toán | Mở Q mới |
| Vận hành | Q-245, Q-246, Q-256, Q-260, Q-261, Q-265 | Mức ảnh hưởng khi báo hỏng giường; Tạm ngừng sử dụng; xác nhận sẵn sàng khi dùng lại | Quản lý viện, Trưởng tầng | Mở Q mới |
| Vận hành | *(Bỏ theo Q-393)* Q-247, Q-264; CFG-M07-07 | Không còn mốc nhắc tự động | — | — |
| Vận hành | Q-248, Q-266 | Nhắc lại cảnh báo đã leo thang tối đa | Quản lý viện | Mở Q mới |
| Vận hành | Q-249, Q-267 | Báo các người đại diện còn lại khi quyền thay đổi | Hành chính | Mở Q mới |
| Vận hành | Q-253, Q-258 | Người cao tuổi tự nhận lại đồ; Điều dưỡng trả đồ | Hành chính | Mở Q mới |
| Vận hành | Q-254, Q-262, Q-263, Q-270 | Người phụ trách ca kiểm tra chất lượng khi ca không có Trưởng tầng | Quản lý viện, Trưởng tầng | Mở Q mới |
| Vận hành | Q-01, Q-06, Q-07 | Ghi ngoại tuyến; kênh tin nhắn; người duyệt kế hoạch chăm sóc | Quản lý viện | Cấu hình khi triển khai; mở Q mới nếu đổi quy tắc |
| Pháp lý, chuyên môn | Q-273 | Danh mục nghiệp vụ chuyên môn mặc định dùng để đối chiếu phạm vi hành nghề | Bác sĩ của cơ sở, tư vấn pháp lý | Sửa danh mục cấu hình; không đổi spec |
| Chuyên môn | Q-278 | Danh sách khởi tạo các loại diễn biến mang dấu "biện pháp hồi sức" | Bác sĩ của cơ sở | Sửa danh mục cấu hình; không đổi spec |
| Chuyên môn | Q-272, Q-277 | Danh mục mức độ dị ứng; không kiểm tra tương tác thuốc – thuốc và liều tối đa | Bác sĩ của cơ sở, dược sĩ | Sửa danh mục; mở Q mới nếu cần kiểm tra tương tác |
| Vận hành | Q-279 | Cách xử lý nghỉ dài ngày (thai sản, ốm dài) | Quản lý viện | Mở Q mới |
| Vận hành | Q-271, Q-274, Q-275, Q-276 | Các quy tắc chi tiết về nền tảng, phòng giường, tiếp nhận, chăm sóc (trở về khi giường đã giải phóng, lập công việc của ca theo Q-306) | Quản lý viện, Trưởng tầng | Mở Q mới |
| Vận hành | Q-282 | Bỏ nghiệp vụ vệ sinh: xác nhận giường sẵn sàng do Trưởng tầng làm có đủ kiểm soát lây nhiễm không; hạn 4 giờ | Quản lý viện, Trưởng tầng, Bác sĩ | Mở Q mới |
| Vận hành | Q-284, Q-292, Q-293 | Người phụ trách từng bộ phận (luôn có, không ai làm thay; Phụ trách bộ phận Hành chính – Kế toán là Hành chính), hạn đối chiếu; danh mục bốn bộ phận; mức vượt 10% (CFG-M11-07) | Quản lý viện, Kế toán | Sửa danh mục, tham số; mở Q mới nếu đổi quy tắc |
| Vận hành | Q-286, Q-289 | Bán trú không qua đêm; cách thuê giường qua đêm cho người bán trú; khai báo tạm trú, lưu trú cho phần nội trú | Hành chính, Quản lý viện | Mở Q mới |
| Vận hành | Q-295 | Viện có đưa người bán trú về không; ai đưa về; cách xử lý khi không bàn giao được tại nơi nhận | Hành chính, Trưởng tầng | Mở Q mới |
| Vận hành, pháp lý | Q-365, Q-366, Q-368, Q-369, Q-370, Q-371, Q-372 | Người cao tuổi tự dùng ứng dụng: bao nhiêu người muốn và dùng được; phạm vi chức năng. Nút SOS: mức Khẩn cấp có gây nhiều báo động giả không; đếm ngược 3 giây có đủ để hủy khi chạm nhầm không; thời gian tới nơi thực tế; trách nhiệm của viện khi nút không gửi được (viện phải nói rõ nút không thay chuông gọi). Phiên không tự hết khi người cao tuổi mất máy | Quản lý viện, Hành chính, tư vấn pháp lý | Mở Q mới |
| Tài chính | Q-297 | Đơn giá dịch vụ chăm sóc của từng mức; dịch vụ đi kèm đăng ký riêng | Kế toán, Quản lý viện | Nhập danh mục, đơn giá; không đổi spec |
| Pháp lý | Q-373 | Vị trí GPS khi bấm SOS và nút hỗ trợ khẩn cấp là dữ liệu cá nhân: căn cứ xử lý theo Luật Bảo vệ dữ liệu cá nhân 91/2025/QH15, có cần mục riêng trong bản đồng ý (5.1), thời hạn lưu | Tư vấn pháp lý | Sửa mẫu bản đồng ý; mở Q mới nếu cần thời hạn riêng |
| Pháp lý, tài chính | Q-377 | Tên và nội dung chứng từ thanh toán không bị coi là hóa đơn theo Nghị định 123/2020/NĐ-CP (sửa đổi bởi Nghị định 70/2025/NĐ-CP); viện có phải xuất hóa đơn điện tử cho từng kỳ không | Kế toán, tư vấn pháp lý | Đổi tên, mẫu chứng từ; mở Q mới nếu phải tích hợp hóa đơn điện tử |
| Vận hành | Q-375 | Nút hỗ trợ khẩn cấp của nhân viên: báo động giả; người nhận theo tầng có đủ không | Quản lý viện, Trưởng tầng | Mở Q mới |
| Pháp lý, chuyên môn | Q-383 | Viện có giấy phép khám chữa bệnh đúng phạm vi thì có phải tự lập giấy chuyển cơ sở khám bệnh, chữa bệnh theo mẫu Bộ Y tế không; phiếu tóm tắt có được bệnh viện chấp nhận | Bác sĩ của cơ sở, tư vấn pháp lý | Mở Q mới nếu cần lập giấy chuyển theo mẫu |
| Pháp lý | Q-384 | Lưu số thẻ bảo hiểm y tế và nơi đăng ký ban đầu (dữ liệu cá nhân) theo Luật Bảo vệ dữ liệu cá nhân 91/2025/QH15 | Tư vấn pháp lý | Sửa mẫu bản đồng ý; bỏ trường nếu không được lưu |

Căn cứ của tham số: CFG-M07-07 bỏ theo Q-393; CFG-M11-06 (10%) là biên chênh giá thông thường giữa lúc đề nghị và lúc mua, đủ nhỏ để không cần hỏi lại gia đình. Tham số này đổi được qua màn hình cấu hình.

## 25. Phụ lục – Bảng tham số cấu hình

Mọi giá trị trong ngoặc vuông ở các quy tắc nghiệp vụ được tập hợp dưới đây. Giá trị mặc định là tham chiếu; quản lý thay đổi được qua màn hình cấu hình, có ghi nhật ký (BR-M15-04). Mã tham số dùng thống nhất trong spec và code. Kiểu giá trị suy từ đơn vị của giá trị mặc định; chỉ áp ràng buộc kỹ thuật (thời lượng > 0, tỷ lệ 0–100, số lượng ≥ 0) và ràng buộc ghi trong cột tham số (Q-315).

| Mã         | Tham số                                                                                                                                                                                                                                                                                                             | Mặc định                                               | Dùng tại                                                                                               |
| ---------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------ | ------------------------------------------------------------------------------------------------------ |
| CFG-M01-01 | Quá hạn trở lại sau tạm vắng                                                                                                                                                                                                                                                                                        | 2 giờ                                                  | BR-M01-01                                                                                              |
| CFG-M01-02 | Chu kỳ đánh giá lại định kỳ; thời hạn hiệu lực của đánh giá khi tiếp nhận                                                                                                                                                                                                                                           | 90 ngày                                                | BR-M01-02, 5.6                                                                                         |
| CFG-M01-03 | Hạn đánh giá lại kể từ lúc bác sĩ được báo                                                                                                                                                                                                                                                                                 | 48 giờ                                                 | BR-M01-02                                                                                              |
| CFG-M01-04 | Khóa tài khoản người thân sau kết thúc lưu trú                                                                                                                                                                                                                                                                      | 30 ngày                                                | 5.6                                                                                                    |
| CFG-M01-06 | Chu kỳ nhắc khi đã tiếp nhận mà chưa có bản đồng ý Hiệu lực                                                                                                                                                                                                                                                         | 1 ngày                                                 | 5.1, 5.6                                                                                               |
| CFG-M02-02 | Thời hạn giữ chỗ tạm cho hồ sơ chờ                                                                                                                                                                                                                                                                                  | 48 giờ                                                 | BR-M02-02                                                                                              |
| CFG-M02-03 | Nhắc xác nhận hồ sơ chờ không cập nhật                                                                                                                                                                                                                                                                              | 30 ngày                                                | BR-M02-03                                                                                              |
| CFG-M02-04 | Nhắc trước khi hợp đồng dài hạn hết hạn                                                                                                                                                                                                                                                                             | 30 ngày                                                | BR-M02-05                                                                                              |
| CFG-M02-05 | *(Sửa theo Q-395)* Chính sách phí khi vắng: số ngày vắng nội trú để báo Quản lý viện; tỷ lệ phí buổi bán trú Vắng có báo, Vắng không báo | 30 ngày; 0%; 50% | 6.7, BR-M02-06, 07 |
| CFG-M02-06 | Thời hạn báo vắng trước của bán trú                                                                                                                                                                                                                                                                                 | 24 giờ                                                 | 3.4, 6.7                                                                                               |
| CFG-M02-07 | Coi là vắng không báo sau giờ đến dự kiến                                                                                                                                                                                                                                                                           | 2 giờ                                                  | 3.4                                                                                                    |
| CFG-M02-08 | *(Bỏ theo Q-394)* Bảng điểm ưu tiên danh sách chờ | — | — |
| CFG-M02-09 | Chu kỳ nhắc danh sách việc sau qua đời                                                                                                                                                                                                                                                                              | 1 ngày                                                 | 6.8                                                                                                    |
| CFG-M02-10 | Số ngày hợp đồng quá hạn trước khi báo Quản lý viện                                                                                                                                                                                                                                                                 | 7 ngày                                                 | BR-M02-05                                                                                              |
| CFG-M02-11 | Thời gian lưu trú dự kiến tối thiểu để đăng ký tạm trú; dưới ngưỡng thì thông báo lưu trú | 30 ngày | 6.10, BR-M02-11, BR-M02-14 |
| CFG-M02-12 | Hạn khai báo tạm trú, lưu trú sau Hoàn tất tiếp nhận | 1 ngày | BR-M02-11 |
| CFG-M02-13 | Nhắc gia hạn tạm trú trước ngày hết hạn | 30 ngày | BR-M02-12 |
| CFG-M02-17 | Chu kỳ nhắc ghi nhận phụ lục đã ký | 1 ngày | 6.6 |
| CFG-M02-18 | Báo Quản lý viện khi phụ lục chưa ký sau ngày duyệt | 7 ngày | 6.6 |
| CFG-M02-19 | Số tháng phí cố định của khoản cần đặt cọc (Q-471) | 1 tháng | 6.5 |
| CFG-M03-01 | Sức chứa khu nghỉ bán trú mỗi buổi                                                                                                                                                                                                                                                                                  | Theo cơ sở                                             | BR-M03-03                                                                                              |
| CFG-M03-02 | Chu kỳ nhắc chuyển giường khi phòng không còn phù hợp mức chăm sóc                                                                                                                                                                                                                                                  | 1 ngày                                                 | BR-M01-03, BR-M03-15, BR-M03-19 (nhắc khi người trở về chưa có giường)                                                                                              |
| CFG-M03-04 | Hạn xác nhận giường sẵn sàng                                                                                                                                                                                                                                                                                               | 4 giờ                                                  | BR-M03-09                                                                                              |
| CFG-M03-07 | Khoảng lùi tối đa khi nhập bù phân bổ giường không cần duyệt                                                                                                                                                                                                                              | 24 giờ                                                 | 7.3                                                                                                    |
| CFG-M03-08 | Độ trễ tối đa của việc tự động theo lịch (chuyển giường, bắt đầu/kết thúc phân bổ) trước khi báo Quản lý viện                                                                                                                                                                             | 30 phút                                                | 7.4                                                                                                    |
| CFG-M03-09 | Nhắc trước hạn bảo trì, kiểm định, đăng kiểm, bảo hiểm tài sản | 30 ngày | BR-M03-17 |
| CFG-M04-01 | Mốc sớm nhất Người phụ trách ca lập công việc của ca | 1 giờ trước giờ bắt đầu ca | BR-M04-01 |
| CFG-M04-02 | Khung thời gian cho phép mặc định của công việc                                                                                                                                                                                                                                                                     | ±15 phút                                               | 8.1, BR-M04-05                                                                                         |
| CFG-M04-03 | Mốc kiểm tra lượng nước / ngưỡng tối thiểu                                                                                                                                                                                                                                                                          | 16:00 / 60% mục tiêu                                   | BR-M04-08                                                                                              |
| CFG-M04-04 | Số bữa ăn kém liên tiếp để cảnh báo                                                                                                                                                                                                                                                                                 | 3                                                      | BR-M04-09                                                                                              |
| CFG-M04-05 | Số ngày tâm trạng tiêu cực liên tiếp                                                                                                                                                                                                                                                                                | 3                                                      | BR-M04-11                                                                                              |
| CFG-M04-06 | Ngưỡng ghi nhận muộn                                                                                                                                                                                                                                                                                                | 2 giờ                                                  | BR-M04-12; nhãn "ghi nhận muộn" và mốc nhắc của điểm danh buổi hoạt động (8.8) |
| CFG-M04-07 | Quá giờ về của hoạt động ngoài viện                                                                                                                                                                                                                                                                                 | 30 phút                                                | BR-M04-17                                                                                              |
| CFG-M04-10 | *(Bỏ theo Q-407)* Số ngày không tham gia hoạt động nhóm để cảnh báo cô lập | — | — |
| CFG-M04-11 | Tỷ lệ tối thiểu công việc người kiểm tra chọn để kiểm tra chất lượng                                                                                                                                                                                                                                                        | 5% mỗi ca                                              | BR-M04-23                                                                                              |
| CFG-M04-12 | Khoảng chờ từ lúc công việc Thường Quá hạn tới khi báo người phụ trách ca                                                                                                                                                                                                                 | 30 phút                                                | 8.7                                                                                                    |
| CFG-M04-13 | Thời gian sớm nhất được điểm danh rời viện trước giờ rời dự kiến của chuyến đi                                                                                                                                                                                                                  | 1 giờ                                                  | 8.9                                                                                                    |
| CFG-M04-14 | Ngày trong tháng nhắc Trưởng tầng công bố công việc tháng sau (Q-439, áp dụng từ 2026-11-26 theo Q-453) | Ngày 25 | BR-M04-01 |
| CFG-M04-15 | Khoảng thời gian hiển thị kế hoạch chăm sóc đã duyệt (Q-451) | 7 ngày | 005 FR-059 |
| CFG-M05-01 | Thời hạn tiếp nhận cảnh báo mức trung bình                                                                                                                                                                                                                                                                          | 15 phút                                                | 9.3, BR-M05-01                                                                                         |
| CFG-M05-02 | Số lần lặp cảnh báo trung bình để báo lặp lại                                                                                                                                                                                                                                                                  | 3 lần / 24 giờ                                         | BR-M05-03                                                                                              |
| CFG-M05-03 | Ngưỡng sụt cân                                                                                                                                                                                                                                                                                                      | 5% trong 30 ngày                                       | BR-M05-04                                                                                              |
| CFG-M05-04 | Số lần từ chối cùng một thuốc liên tiếp                                                                                                                                                                                                                                                                             | 2                                                      | BR-M05-04, BR-M07-13                                                                                   |
| CFG-M05-05 | Số đêm mất ngủ liên tiếp                                                                                                                                                                                                                                                                                            | 3                                                      | BR-M05-04                                                                                              |
| CFG-M05-06 | Theo dõi sau ngã                                                                                                                                                                                                                                                                                                    | Mỗi 4 giờ trong 72 giờ                                 | BR-M05-07                                                                                              |
| CFG-M05-07 | Khoảng thời gian truy vết tiếp xúc (người cùng phòng, hoạt động chung, nhân viên phân công, người thân thăm; spec 007)                                                                                                                                                                                                                                                                           | 5 ngày                                                 | BR-M05-10                                                                                              |
| CFG-M05-08 | Theo dõi người tiếp xúc                                                                                                                                                                                                                                                                                             | Đo nhiệt độ 2 lần/ngày trong 7 ngày                    | BR-M05-11                                                                                              |
| CFG-M05-09 | Chu kỳ ứng dụng gửi lại vị trí khi cảnh báo từ nút SOS, nút hỗ trợ khẩn cấp chưa có người tới nơi | 30 giây | BR-M05-28 |
| CFG-M06-01 | Nhắc thiết lập ngưỡng cá nhân                                                                                                                                                                                                                                                                                       | 7 ngày sau khi lưu trú                                 | BR-M06-02                                                                                              |
| CFG-M06-02 | Cảnh báo trước khi giấy phép hành nghề của nhân viên hết hạn (bỏ giấy phép cơ sở, Q-461)                                                                                                                                                                                                                                   | 60 ngày                                                | BR-M09-05                                                                                              |
| CFG-M06-03 | Khoảng giá trị hợp lệ vật lý của từng chỉ số                                                                                                                                                                                                                                                                        | Theo danh mục chỉ số                                   | BR-M06-04                                                                                              |
| CFG-M06-04 | Thời gian chờ đo lại giá trị ở mức nguy hiểm; hết hạn thì bản ghi được xác nhận với nhãn "chưa đo lại" | 10 phút | BR-M06-04 |
| CFG-M07-01 | Cửa sổ thời gian mặc định của liều                                                                                                                                                                                                                                                                                  | ±30 phút                                               | 11.2, BR-M07-02                                                                                        |
| CFG-M07-02 | Thời gian từ Trễ chuyển sang Bỏ lỡ                                                                                                                                                                                                                                                                                  | 30 phút                                                | BR-M07-02                                                                                              |
| CFG-M07-04 | Nhắc trước khi đơn thuốc hết hạn                                                                                                                                                                                                                                                                                    | 3 ngày                                                 | BR-M07-08                                                                                              |
| CFG-M07-05 | Hạn hoàn thành đối chiếu thuốc                                                                                                                                                                                                                                                                                      | 4 giờ                                                  | BR-M07-09                                                                                              |
| CFG-M07-06 | *(Bỏ theo Q-393)* Nhắc gia đình khi thuốc gửi sắp hết                                                                                                                                                                                                                                                                                 | — | — |
| CFG-M07-07 | *(Bỏ theo Q-393)* Mốc nhắc lần hai khi thuốc gia đình gửi sắp hết | — | — |
| CFG-M07-08 | Thời hạn nhận liều tự hết nếu chưa xác nhận | 15 phút | BR-M07-26 |
| CFG-M07-09 | Thời gian từ Trễ chuyển sang Bỏ lỡ của đơn Quan trọng về thời gian | 15 phút | BR-M07-27 |
| CFG-M07-10 | Hạn đối chiếu thuốc để báo thêm Trưởng tầng và Quản lý viện | 8 giờ | BR-M07-29 |
| CFG-M07-11 | Nhắc ghi hiệu quả sau lần dùng thuốc khi cần (PRN) | 60 phút | BR-M07-04 |
| CFG-M08-01 | Mốc Nhân viên bếp được chốt suất ăn                                                                                                                                                                                                                                                                                              | 2 giờ trước bữa                                        | BR-M08-01                                                                                              |
| CFG-M08-03 | *(Bỏ theo Q-454)* Số ngày lặp món liên tiếp để cảnh báo                                                                                                                                                                                                                                                                               | 3 ngày                                                 | BR-M08-07                                                                                              |
| CFG-M08-04 | Giờ bữa dự kiến / ngưỡng giao trễ                                                                                                                                                                                                                                                                                   | Theo cơ sở / 30 phút                                   | BR-M08-12                                                                                              |
| CFG-M08-05 | Nhắc xác nhận phát sinh trước bữa                                                                                                                                                                                                                                                                                   | 30 phút                                                | BR-M08-13                                                                                              |
| CFG-M08-06 | Thời gian giữ mẫu thức ăn                                                                                                                                                                                                                                                                                           | 24 giờ                                                 | BR-M08-15                                                                                              |
| CFG-M08-07 | Nhắc công bố thực đơn tuần kế tiếp                                                                                                                                                                                                                                                              | 2 ngày trước ngày đầu tuần                             | BR-M08-16                                                                                              |
| CFG-M08-08 | *(Bỏ theo Q-392)* Nhắc lô nguyên liệu sắp hết hạn dùng | — | — |
| CFG-M08-09 | *(Bỏ theo Q-392)* Chu kỳ kiểm kê kho nguyên liệu | — | — |
| CFG-M09-01 | Ngưỡng tỷ lệ phục vụ: trọng số tối đa trên mỗi nhân viên, theo mẫu ca (Q-79, Q-205; trọng số ở CFG-M09-12)                                                                                                                                                                                                          | Theo cơ sở                                             | BR-M09-02                                                                                       |
| CFG-M09-02 | Số giờ làm liên tục tối đa trước khi cảnh báo                                                                                                                                                                                                                                                                       | 16 giờ                                                 | BR-M09-03                                                                                              |
| CFG-M09-03 | Cảnh báo trước khi chứng chỉ đào tạo nhân viên hết hạn (giấy phép hành nghề dùng CFG-M06-02)                                                                                                                                                                                                                        | 60 ngày                                                | BR-M09-05                                                                                              |
| CFG-M09-04 | Mốc lập bàn giao trước khi kết ca                                                                                                                                                                                                                                                                              | 30 phút                                                | BR-M09-06; mốc nhắc lập danh sách kiểm tra chất lượng (BR-M04-23)                    |
| CFG-M09-05 | Nhắc khi ca sau chưa xác nhận bàn giao                                                                                                                                                                                                                                                                              | 30 phút từ đầu ca                                      | BR-M09-07                                                                                              |
| CFG-M09-06 | *(Bỏ theo Q-397)* Nhắc lập lịch ca tháng trước đầu tháng | — | — |
| CFG-M09-07 | *(Bỏ theo Q-397)* Yêu cầu phủ ca tối thiểu theo vai trò | — | — |
| CFG-M09-08 | Báo Quản lý viện khi ca dưới ngưỡng phục vụ sắp bắt đầu                                                                                                                                                                                                                                         | 24 giờ                                                 | BR-M09-02, Q-89                                                                                        |
| CFG-M09-09 | Khoảng tối đa tìm ca sau để nhận bàn giao                                                                                                                                                                                                                                                       | 24 giờ                                                 | 13.5, Q-89                                                                                             |
| CFG-M09-10 | *(Bỏ theo Q-397)* Nhắc công bố lịch ca tháng trước ngày đầu tháng | — | — |
| CFG-M09-11 | Nhắc yêu cầu đổi ca, nghỉ đột xuất chưa quyết định trước giờ bắt đầu ca                                                                                                                                                                                                                         | 24 giờ                                                 | BR-M09-10, BR-M09-11                                                                                   |
| CFG-M09-12 | Trọng số chăm sóc theo từng mức chăm sóc (Q-205; ba mức ở mục 4; nhu cầu chăm sóc không có trọng số) | Theo cơ sở (ví dụ cơ bản = 1, đặc biệt = 2,5) | Mục 4, BR-M09-02 |
| CFG-M09-13 | Số dòng tối đa của một file import danh sách nhân viên | 500 dòng | BR-M09-18 |
| CFG-M10-01 | Hạn xử lý phản hồi                                                                                                                                                                                                                                                                                                  | Cao 24 giờ / thường 72 giờ                             | BR-M10-05                                                                                              |
| CFG-M10-02 | Tự đóng phản hồi khi người gửi không phản hồi                                                                                                                                                                                                                                                                      | 7 ngày                                                 | 14.7                                                                                                   |
| CFG-M10-03 | *(Bỏ theo Q-396)* Kỳ bản tin / hạn duyệt bản tin | — | — |
| CFG-M10-04 | Khung giờ thăm và sức chứa mỗi khung                                                                                                                                                                                                                                                            | 09:00–11:00 và 15:00–17:00; 20 người mỗi khung         | 14.2, BR-M10-02                                                                                        |
| CFG-M10-05 | Thời hạn đăng ký thăm trước                                                                                                                                                                                                                                                                     | Tối thiểu 2 giờ, tối đa 14 ngày                        | 14.2, BR-M10-02                                                                                        |
| CFG-M10-06 | Số người tối đa mỗi lượt thăm                                                                                                                                                                                                                                                                   | 3                                                      | 14.2                                                                                                   |
| CFG-M10-07 | Nhắc ghi giờ ra sau khi hết khung thăm                                                                                                                                                                                                                                                          | 30 phút                                                | 14.2                                                                                                   |
| CFG-M10-08 | Hiệu lực của ngoại lệ đón; cũng là hiệu lực của xác nhận người nhận khác đồ gửi (spec 013)                                                                                                                                                                                                      | 4 giờ                                                  | 14.3, BR-M10-03, 16.4                                                                                  |
| CFG-M10-09 | Thời gian bản ghi đón chưa dùng còn làm căn cứ                                                                                                                                                                                                                                                  | 2 giờ                                                  | 14.3                                                                                                   |
| CFG-M10-10 | Số lượt người thân ở lại tối đa cùng lúc cho một người cao tuổi                                                                                                                                                                                                                          | 1                                                      | 14.4                                                                                                   |
| CFG-M10-11 | Nhắc / báo Quản lý viện khi yêu cầu BR-M10-07 Chờ xác nhận lâu                                                                                                                                                                                                                           | 48 giờ / 96 giờ                                        | BR-M10-07                                                                                              |
| CFG-M10-12 | *(Bỏ theo Q-396)* Mốc Trưởng tầng được duyệt thay bản tin | — | — |
| CFG-M11-01 | Hạn chốt bảng chi phí của kỳ vừa kết thúc (không đổi ranh giới kỳ; Q-132)                                                                                                                                                                                                                                           | Ngày cuối của tháng liền sau kỳ                        | 15.7                                                                                                   |
| CFG-M11-02 | Hạn mức mua hộ cần đồng ý/duyệt                                                                                                                                                                                                                                                                                     | 500.000 đồng                                           | BR-M11-07                                                                                              |
| CFG-M11-03 | Biến động tổng chi phí kỳ để cảnh báo                                                                                                                                                                                                                                                                               | 30% so với kỳ trước                                    | BR-M11-07                                                                                              |
| CFG-M11-04 | Ngưỡng số ngày còn đủ tiền để báo sắp hết tiền | 15 ngày | BR-M11-13 |
| CFG-M11-05 | Chu kỳ nhắc lại số dư thấp, còn nợ; số ngày còn nợ trước khi báo Quản lý viện | 7 ngày | BR-M11-13 |
| CFG-M11-06 | Mức vượt tối đa so với số tiền mua hộ đã đồng ý mà không cần đồng ý bổ sung | 10% (đối chiếu khi triển khai, 24.4) | BR-M11-07 |
| CFG-M11-07 | Mức vượt tối đa của số tiền mua thực tế so với số được duyệt của yêu cầu mua sắm | 10% | BR-M11-18 |
| CFG-M11-08 | Thời gian yêu cầu mua sắm Đã duyệt chưa ghi đã mua thì nhắc | 30 ngày | BR-M11-20 |
| CFG-M11-09 | Thời gian yêu cầu mua sắm Chờ đối chiếu thì nhắc Kế toán | 7 ngày | BR-M11-20 |
| CFG-M11-10 | Tài khoản thu của viện (ngân hàng, số tài khoản, tên chủ tài khoản) dùng cho sao kê và mã QR nộp tiền (Q-335) | Viện nhập khi cài đặt | 15.9 |
| CFG-M11-11 | Thông tin viện in trên chứng từ, phiếu tóm tắt chuyển viện và hiện ở màn gọi 115 (tên, địa chỉ, mã số thuế, điện thoại, logo) | Viện nhập khi cài đặt | 15.9a, BR-M05-31, BR-M05-32 |
| CFG-M11-12 | Thời gian yêu cầu mua thuốc mức Gấp chờ Quản lý viện duyệt thì báo Quản lý viện | 24 giờ | BR-M11-22 |
| CFG-M12-01 | Danh mục đồ có giá trị bắt buộc chụp ảnh                                                                                                                                                                                                                                                                            | Điện thoại, trang sức, tiền mặt                        | BR-M12-05                                                                                              |
| CFG-M12-02 | Chu kỳ nhắc đồ gửi chưa trả sau khi hồ sơ ở trạng thái cuối                                                                                                                                                                                                                                     | 7 ngày                                                 | 16.4, 6.8                                                                                              |
| CFG-M12-03 | Thời gian tối thiểu từ khi hồ sơ ở trạng thái cuối tới khi được lập đề nghị xử lý đồ không người nhận                                                                                                                                                                                    | 90 ngày                                                | BR-M12-08                                                                                              |
| CFG-M12-04 | Chu kỳ và hạn kiểm kê đồ có giá trị                                                                                                                                                                                                                                                      | Hằng tháng, hạn hoàn thành 3 ngày                      | BR-M12-07                                                                                              |
| CFG-M12-05 | Thời gian chờ người đại diện phản hồi trước khi Quản lý viện được duyệt thay xác nhận người nhận khác                                                                                                                                                                                    | 4 giờ                                                  | BR-M12-04                                                                                              |
| CFG-M12-06 | Bằng chứng liên hệ tối thiểu trước khi Quản lý viện duyệt thay                                                                                                                                                                                                                           | Mỗi người đại diện 2 lần qua 2 kênh                    | BR-M12-04                                                                                              |
| CFG-M12-07 | Bằng chứng liên hệ tối thiểu trước khi lập đề nghị xử lý đồ không người nhận                                                                                                                                                                                                             | 2 lần, cách nhau không dưới CFG-M12-02                 | BR-M12-08                                                                                              |
| CFG-M13-01 | Thời hạn xác nhận thông báo khẩn cấp trước khi gọi điện                                                                                                                                                                                                                                                             | 5 phút                                                 | BR-M13-02                                                                                              |
| CFG-M13-02 | Giờ yên tĩnh cho thông báo người thân                                                                                                                                                                                                                                                                               | 21:00–07:00                                            | BR-M13-03                                                                                              |
| CFG-M13-03 | Khung gộp tin nhắn mức Trung bình cho cùng người nhận                                                                                                                                                                                                                             | 5 phút                                                 | BR-M13-01                                                                                              |
| CFG-M13-04 | Hạn ghi kết quả gọi điện trước khi nhắc người kế tiếp                                                                                                                                                                                                                                                           | 5 phút                                                 | BR-M13-02                                                                                              |
| CFG-M13-05 | Số lần tự gửi lại khi kênh ngoài ứng dụng lỗi                                                                                                                                                                                                                                            | 1 lần                                                  | 17                                                                                                     |
| CFG-M13-06 | Giờ hành chính cho vai trò không xếp ca (Quản lý viện, Hành chính, Kế toán; Q-332)                                                                                                                                                                                                                                                  | 07:30–17:00, thứ 2 → thứ 7                             | BR-M13-01                                                                                              |
| CFG-M14-01 | Độ dài tối đa của khoảng thời gian một lần xem, xuất báo cáo                                                                                                                                                                                                                             | 12 tháng                                               | 18.7                                                                                                   |
| CFG-M15-01 | Khóa tạm tài khoản khi đăng nhập sai                                                                                                                                                                                                                                                                                | 5 lần / khóa 15 phút                                   | BR-M15-05                                                                                              |
| CFG-M15-02 | Tài khoản người thân không hoạt động                                                                                                                                                                                                                                                                                | 180 ngày                                               | BR-M15-05                                                                                              |
| CFG-M15-03 | Thời hạn lưu giữ hồ sơ người cao tuổi, sức khỏe, thuốc, sự cố                                                                                                                                                                                                                                                       | 10 năm sau khi kết thúc lưu trú                        | NFR-07                                                                                                 |
| CFG-M15-04 | Thời hạn lưu giữ nhật ký hệ thống                                                                                                                                                                                                                                                                                   | 10 năm                                                 | NFR-07, 19.4                                                                                           |
| CFG-M15-05 | Nhắc người duyệt khi yêu cầu ở Chờ duyệt quá lâu                                                                                                                                                                                                                                                                    | 48 giờ                                                 | 6.6                                                                                                    |
| CFG-M15-06 | Báo Quản lý viện khi yêu cầu vẫn chưa được duyệt (lớn hơn CFG-M15-05)                                                                                                                                                                                                                                               | 96 giờ                                                 | 6.6                                                                                                    |
| CFG-M15-07 | Khoảng phạm vi dữ liệu trước và sau giờ ca                                                                                                                                                                                                                                                                          | 2 giờ                                                  | BR-M15-02                                                                                              |
| CFG-M15-08 | Thời gian ngoại tuyến tối đa được tự động chấp nhận                                                                                                                                                                                                                                                                 | 24 giờ                                                 | 8.6, Q-01                                                                                              |
| CFG-M15-09 | Độ mạnh tối thiểu của mật khẩu | Tối thiểu 8 ký tự, có cả chữ và số | BR-M15-21 |
| CFG-M15-10 | Thời gian không thao tác thì tự đăng xuất, theo kênh | Web 30 phút / ứng dụng nhân viên 12 giờ / ứng dụng người thân 30 ngày / ứng dụng người cao tuổi không tự đăng xuất (BR-M15-24) | BR-M15-21 |
| CFG-M15-11 | Hiệu lực mã QR đăng nhập của người cao tuổi | 5 phút | 19.1, BR-M15-24 |
| CFG-M15-12 | Hiệu lực mã đặt lại mật khẩu gửi qua tin nhắn | 5 phút | 19.1, BR-M15-25 |
| CFG-M15-13 | Số lần nhập sai mã đặt lại mật khẩu trước khi mã bị hủy | 5 lần | BR-M15-25 |
| CFG-M15-14 | Giới hạn xin mã đặt lại mật khẩu của một tài khoản | Tối đa 5 lần mỗi ngày, cách nhau ít nhất 60 giây | BR-M15-25 |

## 26. Phụ lục – Actor và use case

Phụ lục 26 → 28 gồm actor, use case, ma trận quyền và quy tắc dữ liệu. Trong các spec, tham chiếu "4.1", "4.2", "4.4", "Permission Matrix", "tab Phân tích yêu cầu" được hiểu lần lượt là 26.1, 26.2, Phụ lục 27; "DBR-xx" là Phụ lục 28. Tên thực thể viết hoa (ví dụ HOP_DONG) là tên gọi khái niệm, không phải thiết kế dữ liệu. Luồng nghiệp vụ chính nằm ở docs/business/luong-nghiep-vu.md.

### 26.1. Actors

| Mã    | Actor                | Loại               | Mô tả                                                                                                                | Kênh sử dụng                             |
| ----- | -------------------- | ------------------ | -------------------------------------------------------------------------------------------------------------------- | ---------------------------------------- |
| AC-00 | Nhân viên            | Chính (trừu tượng) | Actor cha của AC-01 → AC-05, AC-07, AC-09 và AC-14: đăng nhập, tra cứu hồ sơ trong phạm vi, nhận thông báo, ghi nhận sự cố                  | —                                        |
| AC-01 | Quản lý viện         | Chính              | Cấu hình, phê duyệt, chốt kỳ chi phí, xem báo cáo. Duyệt yêu cầu mua sắm của bộ phận về chi phí; quản lý hồ sơ mọi nhân viên                                                                    | Web quản trị                             |
| AC-02 | Trưởng tầng          | Chính              | Điều phối tầng, phân công, xử lý việc quá hạn, kiểm tra chất lượng; thường là người phụ trách ca                     | App nhân viên, web                       |
| AC-03 | Bác sĩ               | Chính              | Đánh giá, ngưỡng, nhập và ngừng đơn thuốc theo toa bên ngoài (Q-461), duyệt kế hoạch chăm sóc. Chế độ ăn; xác nhận món ăn, duyệt thực đơn                                       | App nhân viên, web                       |
| AC-04 | Điều dưỡng           | Chính              | Thuốc, cảnh báo, kế hoạch chăm sóc, bàn giao ca                                                                      | App nhân viên, web                       |
| AC-05 | Nhân viên chăm sóc   | Chính              | Thực hiện và ghi nhận công việc chăm sóc, đo chỉ số                                                                  | App nhân viên, web                       |
| AC-07 | Nhân viên bếp        | Chính              | Lập món ăn, thực đơn tuần, đổi món; xem phiếu bữa ăn; chuẩn bị, dán nhãn và giao suất ăn; xác nhận phát sinh; ghi lưu mẫu                                | App nhân viên, web (màn hình bếp)        |
| AC-09 | Nhân viên hành chính | Chính              | Tiếp nhận, hợp đồng, tạm vắng, đón, đồ gửi, kiểm tra chi phí                                                         | Web                                      |
| AC-10 | Người thân           | Chính              | Xem thông tin được phép, đăng ký thăm, phản hồi, xác nhận thay đổi                                                   | Cổng người thân: web trên trình duyệt và app người thân (Q-305, Q-346) |
| AC-11 | Bộ lập lịch hệ thống | Hệ thống           | Khởi phát các use case theo thời gian: kiểm tra quá hạn, leo thang, nhắc hạn; không sinh dữ liệu (Q-306) | —                                        |
| AC-12 | Hệ thống kế toán     | Phụ (bên ngoài)    | Nhận file chi phí đã chốt                                                                                            | File Excel/CSV                           |
| AC-13 | Nhà cung cấp SMS     | Phụ (bên ngoài)    | Gửi tin nhắn thông báo                                                                                               | Cổng SMS                                 |
| AC-14 | Kế toán | Chính | Thu tiền cọc và tiền nộp (ghi nhận tiền mặt, chuyển khoản), theo dõi số dư, hoàn tiền, xác nhận quyết toán, phát hành phiếu báo phí, xuất sao kê, báo cáo thu chi và file kế toán (Q-378, Q-379, Q-385). Đối chiếu chứng từ mua sắm của bộ phận | Web |
| AC-15 | Ngân hàng | Phụ (bên ngoài) | *(Bỏ theo Q-385)* Hệ thống không nhận file sao kê; giữ mã để không đánh số lại | — |
| AC-16 | Người cao tuổi | Chính | Xem lịch sinh hoạt, thực đơn, hoạt động, lượt thăm, đồ gửi của mình; gửi phản hồi, mong muốn; nhận nhắc; bấm nút SOS. Không bắt buộc (Q-365, Q-369) | App, tài khoản người cao tuổi (Q-346) |

AC-12 là phần mềm kế toán bên ngoài (nếu có), nhận file do AC-14 xuất. Theo Q-214, Điều dưỡng (AC-04) thực hiện được mọi use case của Nhân viên chăm sóc (AC-05), nhưng quan hệ này không phải kế thừa actor: AC-05 không có use case của AC-04.

Người cao tuổi là actor (AC-16) khi tự dùng hệ thống bằng tài khoản người cao tuổi (Q-365); người không có tài khoản vẫn có tiếng nói qua nhân viên ghi (Q-347). Bộ lập lịch (AC-11) được mô hình hóa thành actor để các use case tự động (chuyển quá hạn, leo thang, nhắc…) xuất hiện rõ trên diagram; đây là phần làm hệ thống khác với CRUD.

### 26.2. Danh sách use case

Tên use case là **lệnh nghiệp vụ** (động từ + đối tượng), không gộp thành "Quản lý X" theo kiểu Thêm/Sửa/Xóa. Cột Feature là nhánh Spec Kit tương ứng.

| Mã    | Use case                              | Actor chính                             | Feature  | Quy tắc chính       |
| ----- | ------------------------------------- | --------------------------------------- | -------- | ------------------- |
| UC-01 | Tạo hồ sơ người cao tuổi              | Hành chính                              | 001      | 5.1, DBR-01         |
| UC-02 | Tra cứu hồ sơ                         | Nhân viên                               | 001      | 5.1, BR-M15-01      |
| UC-03 | Ghi nhận bản đồng ý chia sẻ dữ liệu   | Hành chính                              | 001      | 5.1, BR-M01-08      |
| UC-04 | Ghi nhận / loại trừ dị ứng, bệnh nền  | Bác sĩ, Điều dưỡng (Hành chính chỉ ghi nhận tự khai, Q-400) | 001      | BR-M01-07, BR-M01-17 |
| UC-05 | Đánh giá đầu vào (nhận xét và mức chăm sóc, không thang điểm)                      | Bác sĩ (Q-468 bỏ phần "Gia đình khai")                                  | 001      | 5.3, BR-M01-09, 10  |
| UC-06 | Đánh giá lại                          | Bác sĩ                                  | 001      | 5.4, BR-M01-03      |
| UC-07 | Nhắc đánh giá lại              | Bộ lập lịch                             | 001      | BR-M01-02           |
| UC-08 | Hoàn tất / hủy tiếp nhận              | Hành chính                              | 001, 004 | 5.6, BR-M01-06, BR-M02-22 |
| UC-09 | Đăng ký tiếp nhận                     | Hành chính                              | 004      | 6.1                 |
| UC-10 | Chọn hồ sơ chờ khi có giường trống | Hành chính                 | 004      | BR-M02-01, 02, 10   |
| UC-11 | Lập hợp đồng lưu trú                  | Hành chính                              | 004      | 6.3, BR-M02-08, 22  |
| UC-12 | Xác nhận đặt cọc                      | Kế toán  | 004      | 6.5                 |
| UC-13 | Yêu cầu điều chỉnh hợp đồng           | Hành chính, Bác sĩ                      | 004      | 6.6                 |
| UC-14 | Duyệt yêu cầu                         | Quản lý viện                            | 000, 004 | 1.5, BR-M02-04      |
| UC-15 | Cho tạm vắng / ghi nhận trở về        | Hành chính, Trưởng tầng                 | 004      | 6.7, 5.6, BR-M02-06 |
| UC-16 | Chuyển viện                           | Điều dưỡng, Bác sĩ                      | 004, 007 | 5.6, BR-M05-14      |
| UC-17 | Kết thúc lưu trú                      | Hành chính                              | 004      | 6.8, 5.6            |
| UC-18 | Ghi nhận qua đời                      | Bác sĩ                                  | 004      | 6.8                 |
| UC-19 | Cấu hình khu, tầng, phòng, giường     | Quản lý viện                            | 003      | 7.1, 7.2 (tạo giường tự ghi tăng tài sản, giường không Ngừng hiệu lực: Q-237, Q-238; Tạm ngừng sử dụng, Sử dụng lại giường: Q-246) |
| UC-20 | Phân bổ giường                        | Hành chính                              | 003      | BR-M03-01, 02       |
| UC-21 | Chuyển giường                         | Trưởng tầng, Hành chính                 | 003      | BR-M03-04, 07       |
| UC-22 | Lập phiên bản kế hoạch chăm sóc       | Bác sĩ                                  | 005      | 8.1                 |
| UC-23 | Duyệt kế hoạch chăm sóc               | Bác sĩ                                  | 005      | BR-M04-19           |
| UC-24 | Lập công việc của ca                | Trưởng tầng (Q-444)                                         | 005      | BR-M04-01 → 04      |
| UC-25 | Xem checklist ca                      | Nhân viên chăm sóc, Điều dưỡng  | 005      | 8.5                 |
| UC-26 | Ghi nhận thực hiện công việc          | Nhân viên chăm sóc, Điều dưỡng  | 005      | 8.6, BR-M04-12, 14  |
| UC-27 | Xử lý công việc quá hạn               | Trưởng tầng                             | 005      | BR-M04-05, 06       |
| UC-28 | Điểm danh bán trú đến/về              | Hành chính, Nhân viên chăm sóc          | 005      | 3.4, BR-M04-02      |
| UC-29 | Tổ chức hoạt động và điểm danh        | Trưởng tầng, Nhân viên chăm sóc         | 014      | 8.8, BR-M04-15, 21  |
| UC-30 | Tổ chức hoạt động ngoài viện          | Trưởng tầng                             | 014      | 8.9, BR-M04-16, 17  |
| UC-31 | Kiểm tra chất lượng ngẫu nhiên        | Trưởng tầng; Người phụ trách ca khi ca không có Trưởng tầng được giao (Q-254) | 014      | BR-M04-23 |
| UC-32 | Ghi nhận chỉ số sức khỏe              | Nhân viên chăm sóc, Điều dưỡng          | 007      | 10.1, BR-M06-03, 04 |
| UC-33 | Thiết lập ngưỡng cảnh báo             | Bác sĩ                                  | 007      | 10.3, BR-M06-01     |
| UC-34 | Tiếp nhận và xử lý cảnh báo           | Điều dưỡng                              | 007      | 9.4, BR-M05-01, 02  |
| UC-35 | Ghi nhận sự cố                        | Nhân viên                               | 007      | 9.2                 |
| UC-36 | Kích hoạt quy trình khẩn cấp          | Nhân viên                               | 007      | 9.5, BR-M05-06, 13  |
| UC-37 | Khoanh vùng lây nhiễm                 | Bác sĩ                                  | 007      | 9.6, BR-M05-10 → 12 |
| UC-38 | Leo thang cảnh báo quá hạn            | Bộ lập lịch                             | 007      | BR-M05-01           |
| UC-39 | Nhập đơn thuốc / đơn thay thế         | Bác sĩ                                  | 006      | 11.1, BR-M07-05, 06, 27 |
| UC-40 | Ngừng đơn thuốc                       | Bác sĩ                                  | 006      | BR-M07-07           |
| UC-41 | Phát thuốc và xác nhận liều           | Điều dưỡng; Quản lý viện (chỉ định tạm) | 006      | BR-M07-02, 12, 26, 27, 31 |
| UC-42 | Dùng thuốc khi cần (PRN)              | Điều dưỡng                              | 006      | BR-M07-04           |
| UC-43 | Đối chiếu thuốc                       | Bác sĩ, Điều dưỡng                      | 006      | 11.5, BR-M07-09, 28, 29 |
| UC-44 | Tiếp nhận thuốc gia đình gửi          | Điều dưỡng                              | 006      | 11.4, BR-M07-10, 11, 30 |
| UC-45 | Gán chế độ ăn  | Bác sĩ | 011 | BR-M08-03 |
| UC-46 | Lập và công bố thực đơn               | Nhân viên bếp (lập món, lập, gửi thực đơn, đổi món); Quản lý viện (công bố, trả lại) | 011      | BR-M08-08, 16, Q-454 |
| UC-47 | Xem số suất đã chốt và phiếu bữa ăn   | Nhân viên bếp                           | 011      | BR-M08-01, 09       |
| UC-48 | Đối chiếu đồ ăn gia đình              | Điều dưỡng, Bác sĩ             | 011      | BR-M08-04           |
| UC-49 | Quản lý hồ sơ nhân viên và chứng chỉ  | Quản lý viện                            | 008      | 13.1, BR-M09-05     |
| UC-50 | Lập và công bố lịch ca                | Quản lý viện, Trưởng tầng               | 008 | 13.2, BR-M09-09     |
| UC-51 | Phân công chăm sóc                    | Trưởng tầng                             | 008      | 13.4, BR-M09-01, 02 |
| UC-52 | Lập bàn giao cuối ca                  | Người phụ trách ca (Trưởng tầng hoặc Điều dưỡng; 2.4, 13.5) | 008      | BR-M09-06, 07       |
| UC-53 | Xác nhận bàn giao                     | Điều dưỡng, Trưởng tầng                 | 008      | BR-M09-08           |
| UC-54 | Yêu cầu đổi ca                        | Nhân viên                               | 015      | BR-M09-10           |
| UC-55 | Quản lý người thân và quyền           | Hành chính                              | 012      | 14.1, BR-M10-07     |
| UC-56 | Xem thông tin trên cổng               | Người thân                              | 012      | BR-M10-01           |
| UC-57 | Đăng ký thăm                          | Người thân                              | 012      | BR-M10-02           |
| UC-58 | Đón người cao tuổi (gồm "Viện đưa về" người bán trú) | Hành chính; Trưởng tầng, Nhân viên chăm sóc theo lệnh nguồn (Q-121) | 012      | 14.3, BR-M10-03     |
| UC-59 | Gửi phản hồi / khiếu nại              | Người thân, Người cao tuổi                              | 012      | 14.7, BR-M10-05     |
| UC-60 | *(Bỏ theo Q-396; không còn bản tin định kỳ)* | — | — | — |
| UC-61 | Kiểm tra chi phí phát sinh            | Hành chính                              | 010      | 15.6                |
| UC-62 | Duyệt và chốt kỳ chi phí (theo bảng chi phí từng người, Q-131) | Quản lý viện (Hành chính gửi chốt) | 010      | BR-M11-06           |
| UC-63 | Tạo khoản điều chỉnh                  | Hành chính                              | 010      | BR-M11-05           |
| UC-64 | Xuất dữ liệu cho kế toán              | Kế toán  | 010      | 23                  |
| UC-65 | Tiếp nhận, bàn giao, trả đồ gửi       | Hành chính                              | 013      | 16, BR-M12-01 → 05  |
| UC-66 | Nhận và xác nhận thông báo            | Nhân viên, Người thân, Người cao tuổi                   | 009      | BR-M13-01, 02       |
| UC-67 | Xem dashboard và báo cáo              | Quản lý viện, Trưởng tầng               | 016      | 18                  |
| UC-68 | Quản lý tài khoản và phân quyền       | Quản lý viện                            | 002      | 19.1, 19.2, BR-M15-22 |
| UC-69 | Cấu hình tham số                      | Quản lý viện                            | 000      | BR-M15-04           |
| UC-70 | Đăng nhập                             | Nhân viên, Người thân, Người cao tuổi                   | 002      | BR-M15-05, 21       |
| UC-74 | Xác nhận giường sẵn sàng; xử lý hư hỏng phát hiện khi dọn giường | Trưởng tầng, Người phụ trách ca | 003 | 7.2, BR-M03-09, 10, 13, 05 |
| UC-75 | Chuẩn bị và giao phiếu bữa ăn | Nhân viên bếp                      | 011      | 12.5, BR-M08-10, 12, 13 |
| UC-76 | Nhận phiếu bữa ăn / báo sai lệch | Người nhận tại tầng (Q-143)     | 011      | BR-M08-11           |
| UC-77 | *(Bỏ theo Q-454)* Xác nhận phục vụ suất đặc biệt | —                | 011, 005 | BR-M08-14           |
| UC-78 | Ghi nhận lưu mẫu thức ăn | Nhân viên bếp          | 011      | BR-M08-15           |
| UC-79 | Đề nghị và đồng ý mua hộ | Hành chính; Người thân (người đại diện); Quản lý viện | 010      | BR-M11-07, BR-M10-10, Q-137, Q-139, Q-251 (xin đồng ý bổ sung) |
| UC-80 | Ghi nhận khai báo tạm trú, lưu trú, xóa tạm trú | Hành chính | 018 | 6.10, BR-M02-11, 13, 14 |
| UC-81 | Nhắc khai báo, gia hạn tạm trú | Bộ lập lịch | 018 | BR-M02-11, 12 |
| UC-82 | Ghi nhận nguyện vọng cuối đời | Bác sĩ, Điều dưỡng (Q-217); Hành chính lập Nháp tự khai (Q-412) | 001 | 5.2, Q-216 |
| UC-83 | Ghi, gỡ dấu nguy kịch | Bác sĩ; Điều dưỡng ghi dấu tạm (Q-218) | 007 | 9.5, BR-M05-15 |
| UC-84 | Xác nhận lại và thực hiện nguyện vọng cuối đời | Bác sĩ, Điều dưỡng | 007, 004 | 9.5, BR-M05-16 |
| UC-85 | Ghi nộp tiền, hoàn tiền, điều chỉnh số dư | Kế toán; Quản lý viện duyệt | 017 | 15.9, BR-M11-10, 14 |
| UC-86 | Ghi nhận khoản nộp chuyển khoản | Kế toán | 017 | 15.9, BR-M11-12 |
| UC-87 | Báo sắp hết tiền, còn nợ | Bộ lập lịch | 017 | BR-M11-13 |
| UC-88 | Xuất sao kê, báo cáo thu chi | Kế toán | 017 | 15.9, 18.4 |
| UC-89 | Quản lý tài sản và bảo trì | Phụ trách bộ phận; Trưởng tầng báo hỏng; Quản lý viện duyệt thanh lý | 019 | 7.7, BR-M03-15, 17, 18, Q-232, Q-245 (mức ảnh hưởng khi báo hỏng giường đang có người) |
| UC-90 | Đặt lịch sử dụng xe đưa đón | Trưởng tầng, Hành chính, Quản lý viện | 019 | 7.7, BR-M03-16, Q-231 |
| UC-91 | *(Bỏ theo Q-392; hệ thống không quản lý kho nguyên liệu)* | — | — | — |
| UC-92 | *(Bỏ theo Q-392; hệ thống không quản lý kho nguyên liệu)* | — | — | — |
| UC-93 | *(Bỏ theo Q-385; chốt quỹ ngày thuộc phần mềm kế toán)* | — | — | — |
| UC-94 | Lập, duyệt yêu cầu mua sắm | Phụ trách bộ phận lập; Quản lý viện duyệt | 019 | 15.10, BR-M11-17, 18 |
| UC-95 | Ghi đã mua, đối chiếu chứng từ mua sắm | Phụ trách bộ phận; Kế toán đối chiếu; Quản lý viện xử lý lệch | 019 | 15.10, BR-M11-18 → 20 |
| UC-96 | Xem thông tin trên kênh người cao tuổi | Người cao tuổi | 012 | 14.6a, BR-M10-11 |
| UC-97 | Cấp, khóa tài khoản, gắn thiết bị người cao tuổi | Hành chính; Quản lý viện; Điều dưỡng (mã QR) | 002 | 19.1, BR-M15-23, 24 |
| UC-98 | Bấm nút SOS | Người cao tuổi | 007 | 9.4, BR-M05-27 |
| UC-99 | Bấm nút hỗ trợ khẩn cấp | Nhân viên (có hồ sơ nhân viên; ngoài ca vẫn gửi được, Q-463) | 007 | 9.4, BR-M05-29 |
| UC-100 | Phát hành phiếu báo phí | Kế toán | 017 | 15.9a, BR-M11-21 |
| UC-101 | Xác nhận quyết toán | Kế toán | 017 | 6.8, 15.9a, BR-M11-22 |
| UC-102 | Import danh sách nhân viên bằng Excel | Quản lý viện | 008 | 13.1, BR-M09-18 |
| UC-103 | Ghi nguyện vọng khi điều trị | Bác sĩ, Điều dưỡng | 001 | 5.2, BR-M01-16 |
| UC-104 | Giao Trưởng tầng phụ trách tầng/khu vực | Quản lý viện | 008 | 13.3, Q-84, BR-M09-17, Q-465 |

Người nhận tại tầng ở UC-76 là Trưởng tầng, Điều dưỡng, Nhân viên chăm sóc (kể cả Người phụ trách ca) trong phạm vi phân công của tầng/khu và ca (BR-M08-11, 2.4).

## 27. Phụ lục – Ma trận quyền (Permission Matrix)

Ký hiệu: **C** cấu hình; **T** thực hiện; **D** duyệt; **X** xem; **P** xem trong phạm vi được phân công; **—** không có quyền. Mọi quyền của nhân viên còn bị giới hạn bởi phạm vi dữ liệu và điều kiện pháp lý (BR-M15-01); ma trận này là quyền tối đa của vai trò.

Viết tắt cột: QL Quản lý viện, TT Trưởng tầng, BS Bác sĩ, ĐD Điều dưỡng, CS Nhân viên chăm sóc, Bếp Nhân viên bếp, HC Hành chính, NT Người thân, KT Kế toán, NCT Người cao tuổi.

| Chức năng | Use case | QL | TT | BS | ĐD | CS | Bếp | HC | NT | KT | NCT |
| ----------------------------------- | ----------------- | ---- | ---- | ---- | --- | --- | --- | --- | --- | --- | --- |
| Hồ sơ người cao tuổi | UC-01, 02 | X | P | X | P | P | — | T⁵ | X | X⁵ | — |
| Bản đồng ý chia sẻ dữ liệu | UC-03 | X | — | — | — | — | — | T | X | — | — |
| Dị ứng, bệnh nền | UC-04, 103 | X | P | T | T | P | — | T⁵⁰ | X¹ | — | — |
| Danh mục dị nguyên, mức độ dị ứng, nguồn thông tin, nhu cầu chăm sóc | BR-M01-11, Q-291 | C | — | X | X | — | — | X⁵⁰ | — | — | — |
| Đánh giá, mức chăm sóc | UC-05, 06 | X | P | T, D | T | — | — | T⁵² | — | — | — |
| Tiếp nhận, hợp đồng, đặt cọc | UC-08, 09, 11, 12 | X, D⁶ | — | — | — | — | — | T²⁶ | X⁷ | T²⁶ | — |
| Danh sách chờ, dấu ưu tiên | UC-10 | X | — | — | — | — | — | T | — | — | — |
| Yêu cầu điều chỉnh hợp đồng | UC-13, 14 | D | — | T | — | — | — | T, D⁴² | T² | — | — |
| Tạm vắng, trở về | UC-15 | T⁸ | T | — | X | — | — | T | X | — | — |
| Kết thúc lưu trú, qua đời | UC-17, 18 | D | — | T | — | — | — | T | X | T³⁹ | — |
| Chuyển viện | UC-16 | X | — | T | T | — | — | — | — | — | — |
| Cấu hình phòng, giường | UC-19 | C³⁵ | X | — | — | — | — | X | — | — | — |
| Đặt, gỡ cách ly phòng | UC-19, 37 | T | X | T | X | — | — | X | — | — | — |
| Dịch vụ, đơn giá | 6.4 | C | — | — | — | — | — | X | — | — | — |
| Phân bổ, chuyển giường | UC-20, 21, Q-43 | X, D | T | — | — | — | — | T | — | — | — |
| Xử lý hư hỏng, đưa giường vào bảo trì | UC-74 | T | T | — | — | — | — | X | — | — | — |
| Xác nhận giường sẵn sàng | UC-74 | X | T | — | T⁴⁰ | T⁴⁰ | — | X | — | — | — |
| Kế hoạch chăm sóc | UC-22, 23 | X | X | T, D | P | P | — | — | — | — | — |
| Lập công việc tháng, công việc phát sinh | UC-24 | X | T⁵³ | — | P⁴¹ | — | — | — | — | — | — |
| Mốc sinh hoạt cố định | Q-440 | T | X | X | X | X | — | — | — | — | — |
| Lịch chăm sóc hằng ngày | Q-440 | — | — | — | — | — | — | — | X⁵⁴ | — | X⁴⁵ |
| Checklist, ghi nhận công việc | UC-25, 26 | X | T | X²² | T | T | — | — | — | — | — |
| Điểm danh bán trú đến/về | UC-28 | X | X | — | T²⁷ | T | — | T | — | — | — |
| Xử lý việc quá hạn | UC-27 | X | T⁹ | — | — | — | — | — | — | — | — |
| Hoạt động, ngoài viện | UC-29, 30 | X | T | — | T²⁷ | T | — | — | X | — | X⁴⁵ |
| Đồng ý về muộn | 8.8, Q-401 | X | X | — | — | — | — | T | T² | — | — |
| Kiểm tra chất lượng³⁶ | UC-31 | X | T | — | — | — | — | — | — | — | — |
| Danh mục công việc chăm sóc | 8.3, 8.6, Q-391 | C | X | X | X | X | — | — | — | — | — |
| Danh mục loại hoạt động, nhóm sở thích | 8.8, Q-401 | C | X | — | X | X | — | — | — | — | — |
| Chỉ số sức khỏe | UC-32 | X | P | X | T | T | — | — | X¹ | — | — |
| Ngưỡng cảnh báo | UC-33 | X | P | T | X | — | — | — | — | — | — |
| Xử lý cảnh báo | UC-34 | X | T | T | T | X | — | — | — | — | — |
| Nút SOS | UC-98 | — | — | — | — | — | — | — | — | — | T⁴⁷ |
| Nút hỗ trợ khẩn cấp | UC-99 | T⁴⁹ | T⁴⁹ | T⁴⁹ | T⁴⁹ | T⁴⁹ | T⁴⁹ | T⁴⁹ | — | T⁴⁹ | — |
| Sự cố, khẩn cấp | UC-35, 36 | X, T²³ ⁴³ | T¹⁰ ⁴³ | T¹⁰ ⁴³ | T¹⁰ | T¹⁰ | T¹⁰ | T¹⁰ | X¹ | T¹⁰ | — |
| Khoanh vùng lây nhiễm | UC-37 | T | X | T | X | — | — | X | — | — | — |
| Danh sách tiếp xúc | 9.6 | X | P | T | T²⁴ | — | — | X⁵¹ | — | — | — |
| Khám và điều trị | 10.2, Q-401 | X | P | T | T | — | — | — | X¹ | — | — |
| Đơn thuốc | UC-39, 40 | X | — | T³ | T⁴ | — | — | — | X¹ | — | — |
| Danh mục thuốc | 11.1 | C | — | X | X | — | — | — | — | — | — |
| Phát thuốc, thuốc khi cần | UC-41, 42 | X | X | X | T | — | — | — | — | — | — |
| Chỉ định Điều dưỡng phụ trách tạm | UC-41, BR-M07-31 | T | — | — | — | — | — | — | — | — | — |
| Đối chiếu thuốc, thuốc gia đình gửi | UC-43, 44 | X | — | T | T | — | — | — | X | — | — |
| Tiếp nhận thuốc cung ứng | 11.7 | X | — | X | T⁴⁴ | — | — | — | — | X | — |
| Chế độ ăn | UC-45 | X | — | T | X | — | X | — | X | — | — |
| Danh mục bữa ăn, loại đồ ăn cấm | 12.1, Q-401 | C | — | X | X | — | X | — | — | — | — |
| Món ăn, thực đơn | UC-46 | D | X | X | X | X | T | X | X | X | X⁴⁵ |
| Suất ăn đã chốt, phiếu bữa ăn | UC-47 | X | X | X | — | — | X¹⁴ | — | — | — | — |
| Chuẩn bị, giao phiếu, lưu mẫu | UC-75, 78 | X | X | X | — | — | T | — | — | — | — |
| Nhận phiếu, báo sai lệch | UC-76 | X | T¹⁵ | X | T¹⁵ | T¹⁵ | X | — | — | — | — |
| Đối chiếu đồ ăn gia đình | UC-48 | X | — | T | T | — | — | — | — | — | — |
| Hồ sơ nhân viên, chứng chỉ | UC-49, 102 | T | X | — | — | — | — | — | — | — | — |
| Lịch ca, phân công⁵⁵ | UC-50, 51 | T, D | T, D | P | P | P | P | P | — | — | — |
| Giao Trưởng tầng | UC-104 | T | X | — | — | — | — | — | — | — | — |
| Bàn giao ca | UC-52, 53 | X | T | X | T | P²⁵ | — | — | — | — | — |
| Yêu cầu đổi ca | UC-54 | X | D | T | T | T | T | T | — | — | — |
| Người thân và quyền | UC-55 | D¹⁸ | — | — | — | — | — | T | T² | — | — |
| Danh sách liên hệ người thân | UC-55 | X | X | X | X | — | — | X | — | — | — |
| Đăng ký thăm | UC-57 | X | X | — | — | — | — | T | T | — | X⁴⁵ |
| Quy trình đón, ngoại lệ đón | UC-58 | D¹⁹ | T¹⁹ | — | T²⁷ | T¹⁹ | — | T | T² | — | — |
| Mong muốn về khách thăm, người đón | 14.1 | X | T | — | T | — | — | T | — | — | — |
| Người thân ở lại | 14.4 | X²⁰ | T²⁰ | — | — | — | — | T | X | — | — |
| Phản hồi, khiếu nại | UC-59 | D | T | — | T | — | — | T | T | — | T⁴⁶ |
| Kênh người cao tuổi | UC-96 | — | — | — | — | — | — | — | — | — | X⁴⁵ |
| Chi phí, khoản điều chỉnh | UC-61, 63 | D | — | — | — | — | — | T¹⁶ | X¹⁶ | X¹⁶ | — |
| Chốt kỳ, xuất kế toán | UC-62, 64 | D¹⁷ | — | — | — | — | — | T¹⁷ | — | T²⁸ | — |
| Đề nghị mua hộ | UC-79 | D | — | — | — | — | — | T | T² | — | — |
| Đồ gửi | UC-65 | X | X | — | T | — | — | T | X | — | X⁴⁵ |
| Dashboard, báo cáo | UC-67 | X | P | P¹¹ | P | — | — | P¹¹ | — | P²⁹ | — |
| Tài khoản, phân quyền, tham số | UC-68, 69 | C | — | — | — | — | — | T¹² | — | — | — |
| Tài khoản người cao tuổi | UC-97 | T | — | — | T⁴⁸ | — | — | T | — | — | — |
| Nhật ký thay đổi | 19.4 | X | P | P | P | P | P | P | — | P | — |
| Đính chính bản ghi không gắn tầng | 1.5 | D | T¹³ | T¹³ | T¹³ | T¹³ | T¹³ | T¹³ | — | T¹³ | — |
| Khai báo tạm trú, lưu trú | UC-80, 81 | X | — | — | — | — | — | T | — | — | — |
| Nguyện vọng cuối đời | UC-82 | X | P | T | T | P | — | T⁵² | X¹ | —³⁰ | — |
| Dấu nguy kịch, xác nhận lại nguyện vọng | UC-83, 84 | X | X | T | T³¹ | — | — | — | X¹ | — | — |
| Số dư, thu chi | UC-85, 86, 87 | D³² | — | — | — | — | — | X | X¹⁶ | T | — |
| Sao kê, báo cáo thu chi | UC-88 | X | — | — | — | — | — | — | X¹⁶ | T | — |
| Phiếu báo phí | UC-100 | X | — | — | — | — | — | — | X¹⁶ | T | — |
| Bảng quyết toán | UC-101 | X | — | — | — | — | — | — | X¹⁶ | T | — |
| Tài sản, lịch xe | UC-89, 90 | C, D³⁷ | T³³ ³⁷ | T³⁷ | T³⁷ | T³⁷ | T³⁷ | T³³ ³⁷ | — | T³⁷ | — |
| Yêu cầu mua sắm | UC-94, 95 | D | T³⁷ | T³⁷ | T³⁷ ⁴⁴ | T³⁷ | T³⁷ | T³⁷ | — | T³⁸ | — |

¹ Chỉ khi có bản đồng ý chia sẻ dữ liệu đang hiệu lực bao gồm người thân đó (BR-M01-08). ² Chỉ người đại diện; thao tác là gửi yêu cầu hoặc xác nhận, không trực tiếp thay đổi. ³ Viện không kê đơn (Q-461): Bác sĩ chỉ nhập đơn đã kê tại cơ sở y tế bên ngoài; Tạm dừng, Ngừng mọi đơn kèm lý do. ⁴ Chỉ nhập đơn đã được kê tại cơ sở y tế bên ngoài, bắt buộc có thông tin cơ sở kê (BR-M07-05).

⁵ Hành chính chỉ xem mức chăm sóc, không xem dị ứng, bệnh nền, tiền sử, chỉ số, thuốc, kết quả đánh giá (19.3). ⁶ Quản lý viện duyệt điều khoản hợp đồng khác chuẩn trước khi gửi ký (Q-23). ⁷ Chỉ người đại diện xem nội dung hợp đồng, phụ lục và trạng thái đặt cọc; người thân khác không xem. ⁸ Cho tạm vắng và Ghi nhận trở về không cần duyệt. Quản lý viện thực hiện lệnh "Giải phóng giường" của lượt vắng, sau khi được báo vắng tới CFG-M02-05 ngày; đây là lệnh, không phải yêu cầu phê duyệt (BR-M02-07, Q-307, Q-395). ⁹ Nhân viên giữ nhiệm vụ Người phụ trách ca có cùng quyền trong tầng/khu vực và thời gian của ca (2.4). ¹⁰ Miễn kiểm tra phạm vi dữ liệu; người ghi ngoài phạm vi chỉ thấy thông tin nhận dạng (BR-M15-01). ¹¹ Toàn viện, vẫn áp giới hạn trường của ⁵. ¹² Chỉ với tài khoản người thân: tạo, kích hoạt lại, cấp lại mật khẩu sau khi xác minh danh tính (Q-16); tài khoản nhân viên, phân quyền, tham số chỉ Quản lý viện. ¹³ Chỉ nhân viên cùng vai trò với người ghi bản gốc; bản đính chính là yêu cầu phê duyệt, có hiệu lực khi Quản lý viện duyệt (1.5). Bản ghi gắn tầng/khu vực được đính chính trực tiếp bởi người ghi gốc, trưởng tầng hoặc người phụ trách ca của phạm vi đó.

¹⁴ Bếp xem số suất, số người cao tuổi theo loại dị ứng không kèm tên; không xem dị ứng của từng người, bệnh lý hay thông tin sức khỏe khác (19.3, Q-454). ¹⁵ Người nhận tại tầng (BR-M08-11, Q-143): Trưởng tầng, Điều dưỡng, Nhân viên chăm sóc trong phạm vi phân công của tầng/khu và ca, kể cả Người phụ trách ca. Dòng "Xử lý hư hỏng" là ngoại lệ của dòng "Cấu hình phòng, giường": Trưởng tầng chỉ đưa giường sang Đang bảo trì khi phát hiện hư hỏng liên quan giường (BR-M03-13); lệnh Xác nhận giường sẵn sàng (UC-74) có dòng riêng (⁴⁰).

¹⁶ Với khoản chi phí loại Thuốc, hành chính và người thân chỉ có quyền xem chi phí thấy mã vật phẩm, không thấy tên thuốc. Tên thuốc chỉ hiện với Quản lý viện và người thân có quyền xem sức khỏe có tác dụng (Q-133, 19.3). ¹⁷ Chốt theo bảng chi phí của từng người (Q-131): hành chính gửi chốt, Quản lý viện chốt; Kế toán xuất file kế toán (²⁸). Dòng "Đề nghị mua hộ": người đại diện đồng ý hoặc từ chối đề nghị vượt hạn mức qua cổng (chú thích ², BR-M11-07).

- ¹⁸ Quản lý viện duyệt yêu cầu BR-M10-07, gồm yêu cầu thêm/thôi người đại diện khi không có người đại diện khác xác nhận (Q-127). Chú thích ² của dòng này: mọi người thân còn được tự bỏ mình khỏi danh sách đón hoặc tắt quyền của chính mình.
- ¹⁹ Quy trình đón do người có quyền lệnh nguồn thực hiện: Trưởng tầng với Cho tạm vắng, Nhân viên chăm sóc với Điểm danh về bán trú, Hành chính với mọi lệnh. Quản lý viện duyệt ngoại lệ đón; người đại diện xác nhận ngoại lệ (Q-121, BR-M10-03).
- ²⁰ Hành chính đăng ký, gia hạn, kết thúc, hủy lượt ở lại. Trưởng tầng được giao của tầng xác nhận, từ chối, bắt đầu, kết thúc. Quản lý viện xác nhận thay khi tầng không có Trưởng tầng (Q-123, Q-128).
- ²¹ *(Bỏ theo Q-396; không còn bản tin)*

- ²² Bác sĩ xem mọi kết quả ghi nhận chăm sóc, không ghi (Q-33).
- ²³ Quản lý viện được ghi nhận sự cố, kích hoạt khẩn cấp và tiếp nhận cảnh báo ở Leo thang cấp 2 rồi giao người phụ trách; không xử lý, không đóng cảnh báo hay sự cố (Q-71).
- ²⁴ Điều dưỡng xác nhận, bổ sung, loại người khỏi danh sách tiếp xúc trong phạm vi phân công (Q-68).

Phạm vi của T và D theo vai trò: Trưởng tầng, Điều dưỡng, Nhân viên chăm sóc trong phạm vi phân công (giờ ca ± CFG-M15-07); Quản lý viện, Bác sĩ, Hành chính, Kế toán, Nhân viên bếp toàn viện. Quản lý viện chỉ được thu hẹp quyền so với ma trận; ngoại lệ duy nhất được thêm là quyền Duyệt kế hoạch chăm sóc cho điều dưỡng.

²⁵ Nhân viên chăm sóc chỉ xem bàn giao trong phạm vi phân công (19.3, spec 008 FR-047). Ba dòng "Điểm danh bán trú đến/về", "Danh mục thuốc", "Đối chiếu đồ ăn gia đình" lấy theo spec 005 FR-049, 006 FR-002, 011 FR-052; ô QL X của hai dòng UC-28, UC-48 theo quyền xem toàn viện của Quản lý viện. Ở dòng "Chế độ ăn", Bác sĩ có T và không có bước duyệt riêng (BR-M08-03); ở dòng "Món ăn, thực đơn", Nhân viên bếp có T, Quản lý viện có D; mọi nhân viên xem thực đơn đã công bố trên app (Q-454). Các chức năng chưa có dòng lấy quyền theo spec sở hữu: thông báo (spec 009 FR-039); danh mục chỉ số, lịch đo, khám và điều trị, giấy phép cơ sở (spec 007 FR-002, FR-003, FR-070, FR-072); mẫu ca, danh mục giấy phép và đào tạo, giao trưởng tầng, ghi nhận vắng ca (spec 008 FR-048). Khi Phụ lục này khác 19.3, 19.3 là căn cứ.

Cột KT (Kế toán): ô của các dòng không nêu ở đây là "—", trừ dòng "Sự cố, khẩn cấp" (T¹⁰, như mọi nhân viên), "Nhật ký thay đổi" (P) và "Đính chính bản ghi không gắn tầng" (T¹³).

- ²⁶ Hành chính lập tiếp nhận, hợp đồng (UC-08, 09, 11). Kế toán ghi thu tiền cọc (UC-12, UC-85, 6.5); trạng thái đặt cọc dẫn xuất từ sổ cọc, không có lệnh xác nhận đặt cọc (Q-225, Q-345); Hành chính chỉ xem trạng thái đặt cọc.
- ²⁷ Điều dưỡng có quyền này vì làm được mọi việc của Nhân viên chăm sóc (Q-214, 2.4), trong phạm vi phân công.
- ²⁸ Kế toán xuất file kế toán (UC-64). Hành chính gửi chốt bảng; Quản lý viện chốt (UC-62).
- ²⁹ Kế toán chỉ xem báo cáo chi phí (18.4) và báo cáo thu chi (15.9), toàn viện, với giới hạn trường như Hành chính.
- ³⁰ Hành chính, Kế toán chỉ thấy "đã có / chưa có nguyện vọng", không thấy nội dung (19.3). Ngoại lệ: Hành chính xem bản Nháp tự khai do chính mình ghi (chú thích ⁵², BR-M01-18).
- ³¹ Điều dưỡng xác nhận lại nguyện vọng; ghi dấu nguy kịch tạm khi không có Bác sĩ trực (Q-218).
- ³² Quản lý viện duyệt hoàn tiền, điều chỉnh (BR-M11-10, 14), ghi "dừng nhắc" còn nợ (BR-M11-13) và xem số dư toàn viện.
- ³³ Trưởng tầng báo hỏng, đưa vào bảo trì tài sản có vị trí thuộc tầng mình và đặt lịch xe; tài sản ở vị trí không thuộc tầng nào (kho tài sản, bãi xe) do Phụ trách bộ phận quản lý tài sản báo hỏng; Hành chính đặt lịch xe (7.7). Các lệnh khác trên tài sản do Phụ trách bộ phận quản lý tài sản thực hiện (³⁷).
- ³⁴ *(Bỏ theo Q-392; không còn kho nguyên liệu)*
- ³⁵ "C" ở dòng này gồm tạo, sửa cơ cấu và Ngừng hiệu lực khu vực, tầng, phòng; không gồm đổi trạng thái giường. Đang bảo trì, Không sử dụng của giường chỉ đổi qua lệnh trên tài sản (dòng "Tài sản, lịch xe"); giường không có Ngừng hiệu lực riêng. "C" gồm cả lệnh Tạm ngừng sử dụng, Sử dụng lại giường (7.2), chỉ Quản lý viện.
- ³⁶ Người phụ trách ca (nhiệm vụ trong ca, không phải vai trò) của tầng ghi được kết quả kiểm tra chất lượng trong ca mà Trưởng tầng được giao không có tên trong ca; công việc do chính người đó làm không vào mẫu (BR-M04-23).
- ³⁷ Phụ trách bộ phận là nhiệm vụ (2.4, 13.1a), không phải vai trò: nhân viên đang giữ nhiệm vụ này, với bất kỳ vai trò nào, có quyền T với tài sản và yêu cầu mua sắm của bộ phận mình (ghi tăng, đưa vào sử dụng, bảo trì, chuyển vị trí, lập yêu cầu thanh lý; lập, gửi, rút lại, hủy yêu cầu mua sắm, ghi đã mua). Ô T³⁷ chỉ có hiệu lực khi người đó đang là Phụ trách bộ phận. Quản lý viện duyệt yêu cầu mua sắm, thanh lý tài sản, chuyển tài sản giữa bộ phận, xử lý yêu cầu "Lệch" và cấu hình danh mục bộ phận (15.10, 7.7). Quản lý viện không giữ nhiệm vụ Phụ trách bộ phận và không làm thay ô T³⁷.
- ³⁸ Kế toán đối chiếu chứng từ của yêu cầu mua sắm ở Chờ đối chiếu: xác nhận khớp, trả lại hoặc ghi lệch (BR-M11-19); Kế toán không duyệt yêu cầu. Kế toán không được giao nhiệm vụ Phụ trách bộ phận, nên không có quyền ³⁷; Kế toán không lập yêu cầu mua sắm (BR-M11-19).
- ³⁹ Kế toán chỉ lập yêu cầu ngoại lệ cho điều kiện quyết toán số dư, tiền cọc khi kết thúc lưu trú (Q-222, Q-313).
- ⁴⁰ Người phụ trách ca (nhiệm vụ, mọi vai trò) của tầng/khu vực xác nhận giường sẵn sàng cho giường thuộc tầng/khu vực của ca, trong khoảng phạm vi của ca (Q-313).
- ⁴¹ **(Sửa 2026-11-23, Q-444)** Điều dưỡng, kể cả khi giữ nhiệm vụ Người phụ trách ca, chỉ xem công việc của ca trong phạm vi phân công và tạo công việc phát sinh (dòng "Checklist"); công việc của ca chỉ Trưởng tầng lập. Trước đây: Điều dưỡng giữ nhiệm vụ Người phụ trách ca lập công việc của ca (19.3, Q-313).
- ⁴² Hành chính duyệt thay đổi nhỏ (chỉ thêm/bớt dịch vụ thuộc gói, không đổi đơn giá, khoản phí); mọi yêu cầu khác chỉ Quản lý viện duyệt (6.6, Q-338).
- ⁴³ Quản lý viện, Trưởng tầng, Bác sĩ giao người xử lý sự cố cho Điều dưỡng, Trưởng tầng hoặc Bác sĩ có quyền với người cao tuổi (9.4, Q-339); người xử lý hiện tại được giao lại cho người khác.
- ⁴⁴ Điều dưỡng lập, gửi, rút lại, hủy yêu cầu mua sắm loại "thuốc" kể cả khi không là Phụ trách bộ phận; ghi đã mua vẫn do Phụ trách bộ phận (³⁷). Điều dưỡng ghi lần tiếp nhận thuốc cung ứng (11.7, Q-337).
- ⁴⁵ Chỉ dữ liệu của chính người cao tuổi đó, qua kênh người cao tuổi (14.6a, BR-M10-11): lịch sinh hoạt trong ngày, thực đơn và suất ăn dự kiến của mình, hoạt động sắp tới, lượt thăm Đã duyệt của mình, đồ gửi ở Đang giữ hoặc Đang được sử dụng; không có thông tin sức khỏe, chi phí, số dư (Q-367).
- ⁴⁶ Người cao tuổi gửi phản hồi của chính mình, kể cả loại Mong muốn, và xác nhận đóng; người thân không thấy phản hồi này (BR-M10-11, BR-M10-12).
- ⁴⁷ Người cao tuổi bấm trên thiết bị đã gắn (BR-M05-27, BR-M15-24); cảnh báo tạo ra được xử lý theo dòng "Xử lý cảnh báo".
- ⁴⁸ Điều dưỡng trong phạm vi chỉ tạo mã QR đăng nhập cho người cao tuổi (19.1, Q-370); tạo, khóa tài khoản và gỡ thiết bị do Hành chính, Quản lý viện.
- ⁴⁹ Nhân viên có hồ sơ nhân viên; ngoài ca vẫn gửi được, cảnh báo mang dấu "Người gửi ngoài ca" (BR-M05-29, Q-463). Cảnh báo tạo ra được xử lý theo dòng "Xử lý cảnh báo".
- ⁵⁰ Hành chính chỉ ghi tự khai của gia đình khi người cao tuổi còn Đang tiếp nhận (Q-400, BR-M01-17): lập, sửa hồ sơ sức khỏe ban đầu và thêm mục dị ứng, bệnh nền, tiền sử bệnh, có hiệu lực ngay, không cần kiểm chứng (Q-468); không loại trừ mục; chỉ xem hồ sơ và các mục do chính mình ghi, không xem chỉ số đo hay dữ liệu sức khỏe khác (19.3). Phiếu nguyện vọng khi điều trị (quyền theo dòng này, BR-M01-16): Hành chính ghi theo chú thích ⁵². Dòng "Danh mục dị nguyên, mức độ dị ứng, nguồn thông tin, nhu cầu chăm sóc": Hành chính chỉ xem các mục Hiệu lực để chọn khi ghi tự khai, không tạo, sửa danh mục (chủ dự án 2026-11-20; trước đó ô này trống nên Hành chính không mở được form thêm mục).
- ⁵¹ Hành chính chỉ xem phần người thân cần liên hệ của danh sách tiếp xúc (họ tên, quan hệ, số điện thoại, nội dung cần báo; BR-M05-24, 007 FR-062, Q-401); không xem người cao tuổi, nhân viên trong danh sách.
- ⁵² Hành chính chỉ ghi phiếu nguyện vọng cuối đời, phiếu nguyện vọng khi điều trị khi người cao tuổi còn Đang tiếp nhận (Q-412, BR-M01-18, sửa theo Q-468): phiếu có hiệu lực ngay; không lập, không xem phiếu đánh giá đầu vào, không chọn mức chăm sóc, nhu cầu chăm sóc; chỉ xem phiếu do chính mình ghi (19.3).
- ⁵³ **(Bổ sung 2026-11-22)** Trưởng tầng lập và công bố công việc tháng của tầng mình (Q-439, áp dụng từ 2026-11-26 theo Q-453).
- ⁵⁴ **(Bổ sung 2026-11-22, Q-440)** Người thân có quan hệ Hiệu lực thấy tên công việc chăm sóc và trạng thái; kết quả đo chỉ khi có quyền xem sức khỏe có tác dụng (¹).
- ⁵⁵ **(Bổ sung 2026-11-29, Q-465)** Nhân viên giữ nhiệm vụ Người phụ trách ca được kết thúc phân công đang hiệu lực trong ca của mình, khi đang có mặt và trong giờ ca, bắt buộc lý do; không lập, không hủy phân công.

## 28. Phụ lục – Quy tắc dữ liệu (DBR)

Quy tắc dữ liệu là các ràng buộc luôn đúng trên dữ liệu (tính duy nhất, bội số, bất biến), khác với BR là quy tắc hành vi. Mỗi DBR cần xuất hiện trong spec của feature tương ứng dưới dạng yêu cầu có kịch bản chấp nhận.

| Mã     | Quy tắc                                                                                                                                                       | Thực thể                       | Nguồn             |
| ------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------ | ----------------- |
| DBR-01 | Mã hồ sơ người cao tuổi là duy nhất; CCCD là duy nhất trong các hồ sơ chưa ở trạng thái cuối (người quay lại có hồ sơ mới liên kết hồ sơ cũ, Q-12). Mỗi người cao tuổi có đúng một trạng thái hiện tại | NGUOI_CAO_TUOI                 | 5.1, 5.5          |
| DBR-02 | Người cao tuổi đang lưu trú có đúng một người liên hệ chính và ít nhất một người đại diện                                                                     | QUAN_HE_NGUOI_THAN             | 14.1              |
| DBR-03 | Người thân chỉ có quyền xem sức khỏe khi nằm trong phạm vi một bản đồng ý đang hiệu lực                                                                       | BAN_DONG_Y, QUAN_HE_NGUOI_THAN | BR-M01-08         |
| DBR-04 | Mục dị ứng, bệnh nền không bao giờ bị xóa; chỉ chuyển Đã loại trừ kèm lý do và người thực hiện                                                                | MUC_SUC_KHOE                   | BR-M01-07         |
| DBR-05 | Lần đánh giá Đã xác nhận bắt buộc có nhận xét đánh giá và mức chăm sóc                                                                            | DANH_GIA                       | BR-M01-09         |
| DBR-06 | Mỗi người cao tuổi có tối đa một hợp đồng hiệu lực tại một thời điểm; hợp đồng hiệu lực không bị sửa                                                          | HOP_DONG                       | BR-M02-08, 09     |
| DBR-07 | Phụ lục hợp đồng phải gắn với một yêu cầu phê duyệt đã duyệt; ngày hiệu lực không sớm hơn ngày bắt đầu hợp đồng                                               | PHU_LUC_HOP_DONG               | 6.6               |
| DBR-08 | Các phiên bản đơn giá của cùng một dịch vụ không chồng khoảng hiệu lực                                                                                        | PHIEN_BAN_DON_GIA              | 6.4               |
| DBR-09 | Tại một thời điểm, mỗi giường có tối đa một phân bổ đang hiệu lực; mỗi người cao tuổi nội trú có tối đa một phân bổ đang hiệu lực và tối đa một phân bổ tương lai; khoảng thời gian các phân bổ của cùng giường không chồng nhau | PHAN_BO_GIUONG                 | 7.3               |
| DBR-10 | Phân bổ chỉ được tạo khi giường Trống (hoặc đang giữ tạm cho hồ sơ chờ của chính người đó), phòng khớp loại hình lưu trú, mức chăm sóc, giới tính và không bị cách ly (trừ chuyển theo chỉ định kiểm soát lây nhiễm, Q-17). Giường Chờ sẵn sàng không nhận phân bổ bắt đầu ngay; phân bổ tương lai trên giường Chờ sẵn sàng theo Q-40 | PHAN_BO_GIUONG, GIUONG, PHONG  | BR-M03-01         |
| DBR-11 | Mỗi người cao tuổi có tối đa một phiên bản kế hoạch chăm sóc hiệu lực tại một ngày                                                                            | KE_HOACH_CHAM_SOC              | BR-M04-19         |
| DBR-12 | Công việc có căn cứ là duy nhất theo (căn cứ, thời điểm dự kiến), chỉ xét công việc chưa Hủy; căn cứ là mục kế hoạch hoặc bản ghi nguồn (lần đo, bữa, buổi, sự cố ngã, danh sách tiếp xúc); công việc phát sinh không chịu khóa này (Q-312) | CONG_VIEC                      | BR-M04-01, NFR-04 |
| DBR-13 | Liều thuốc là duy nhất theo (đơn thuốc, thời điểm dự kiến) và chỉ có một lần xác nhận                                                                         | LIEU_THUOC                     | BR-M07-12         |
| DBR-14 | Đơn thuốc hiệu lực không đổi thuốc, liều, tần suất. Đơn thay thế trỏ về đơn cũ, và đơn cũ chuyển Đã ngừng trong cùng giao dịch                                | DON_THUOC                      | 11.1              |
| DBR-15 | Mỗi khoản chi phí có đúng một nguồn: một bản ghi nguồn (ngày lưu trú, có mặt bán trú, công việc, liều thuốc hoặc lần giao thuốc mang theo, điểm danh, lượt ở lại, suất ăn người thân, đề nghị mua hộ) hoặc "nhập tay" kèm lý do và người duyệt. Mỗi bản ghi nguồn có tối đa một khoản đang hiệu lực cho mỗi đơn vị tính phí, không kể khoản điều chỉnh | CHI_PHI, NGAY_LUU_TRU, DE_NGHI_MUA_HO | BR-M11-01, 04     |
| DBR-16 | Đơn giá của khoản chi phí thuộc hợp đồng là đơn giá trong nội dung hợp đồng hiệu lực tại ngày phát sinh; khoản ngoài hợp đồng là phiên bản đơn giá hiệu lực tại ngày phát sinh (Q-25); khoản thuộc gói có số tiền 0 | CHI_PHI                        | BR-M11-02, 03     |
| DBR-17 | Khi bảng chi phí đã chốt, các khoản thuộc bảng không đổi; sai sót được ghi bằng khoản điều chỉnh mới trỏ về khoản gốc. Khoản bổ sung phát sinh muộn không có khoản gốc thì trỏ về bản ghi nguồn và kỳ gốc; tổng của khoản gốc và các điều chỉnh không âm | BANG_CHI_PHI, CHI_PHI | 15.6              |
| DBR-18 | Cùng một người cao tuổi không có hai cảnh báo cùng loại đang mở; cảnh báo mới được gộp vào cảnh báo cũ                                                        | CANH_BAO                       | BR-M05-02         |
| DBR-19 | Sự cố khẩn cấp không sửa, không xóa; nếu người cao tuổi có nguyện vọng cuối đời thì phải có xác nhận đã đối chiếu                                             | SU_CO                          | BR-M05-08, 13     |
| DBR-20 | Mỗi ca kết thúc có đúng một bàn giao (chỉ áp cho ca có yêu cầu bàn giao, 13.2); bàn giao đã xác nhận không sửa được                                                                                     | CA_TRUC, BAN_GIAO              | BR-M09-07, 08     |
| DBR-21 | Phân công không được gán nhân viên có chứng chỉ bắt buộc đã hết hạn; một nhân viên không có hai ca chồng giờ                                                  | PHAN_CONG, CHUNG_CHI           | BR-M09-01, 03     |
| DBR-22 | Mỗi đồ gửi có ít nhất một lần bàn giao (lần tiếp nhận); trạng thái hiện tại xác định theo lần bàn giao gần nhất                                               | DO_GUI, BAN_GIAO_DO_GUI        | 16                |
| DBR-23 | Mọi thay đổi dữ liệu nhóm 2 và 3 có bản ghi nhật ký; mỗi bản đính chính trỏ đúng một bản ghi gốc                                                              | NHAT_KY, DINH_CHINH            | 19.4, 1.5         |
| DBR-24 | Mỗi mã tham số có đúng một giá trị hiện hành; các giá trị cũ được lưu lịch sử                                                                                 | THAM_SO                        | BR-M15-04         |
| DBR-25 | Mọi mốc thời gian theo múi giờ Asia/Ho_Chi_Minh; bản ghi ngoại tuyến lưu cả thời điểm trên thiết bị và thời điểm đồng bộ                                      | Tất cả                         | NFR-09, 8.6       |
| DBR-26 | Giường Chờ sẵn sàng chỉ chuyển Trống khi có lệnh Xác nhận giường sẵn sàng sau lần đóng phân bổ gần nhất (kèm xác nhận đã khử khuẩn khi BR-M03-10 áp dụng); giường Chờ sẵn sàng không có phân bổ đang hiệu lực | GIUONG, PHAN_BO_GIUONG | BR-M03-06, 09, 10 |
| DBR-27 | Mỗi (bữa, tầng/khu) có đúng một phiếu bữa ăn; tổng suất trên các phiếu của một bữa bằng số suất đã chốt cộng phát sinh | PHIEU_BUA_AN, SUAT_AN | BR-M08-01, 09 |
| DBR-28 | Mỗi người cao tuổi có tối đa một sổ số dư; số dư luôn bằng tổng các giao dịch Đã xác nhận; giao dịch Đã xác nhận không sửa, không xóa, sai sót bằng giao dịch điều chỉnh có duyệt. Cặp cấn trừ tiền cọc gồm đúng hai giao dịch cùng số tiền, ngược chiều, cùng trạng thái | SO_DU, GIAO_DICH_SO_DU | BR-M11-10, 15.9 |
| DBR-29 | Mã nộp tiền là duy nhất và không đổi; mã giao dịch ngân hàng đã dùng ở giao dịch khác thì cảnh báo trùng, không chặn (Q-385) | SO_DU, GIAO_DICH_SO_DU | BR-M11-12 |
| DBR-30 | Mỗi bảng chi phí Đã chốt có đúng một giao dịch "thanh toán bảng chi phí" có số tiền bằng tổng bảng | BANG_CHI_PHI, GIAO_DICH_SO_DU | BR-M11-11 |
| DBR-31 | *(Bỏ theo Q-392; không còn kho nguyên liệu)* | — | — |
| DBR-32 | Mỗi tài sản có đúng một trạng thái và một vị trí hiện hành, lịch sử vị trí không chồng khoảng; mỗi giường có đúng một bản ghi tài sản; một xe không có hai lịch sử dụng chưa hủy chồng giờ, trừ chồng giờ do gia hạn giờ về của chuyến đi đang diễn ra (Q-236) | TAI_SAN, LICH_XE | 7.7, BR-M03-15, 16 |
| DBR-33 | Mỗi người cao tuổi có tối đa một khai báo tạm trú Đã xác nhận và tối đa một khai báo đang xử lý (Cần khai báo) tại một thời điểm | KHAI_BAO_TAM_TRU | 6.10 |
| DBR-34 | Mỗi người cao tuổi có tối đa một phiên bản nguyện vọng cuối đời Hiệu lực; phiên bản đã thay thế không sửa; mỗi dấu nguy kịch đang mở có đúng một cảnh báo "nguy kịch" | NGUYEN_VONG_CUOI_DOI, DAU_NGUY_KICH | 5.2, BR-M05-15 |
| DBR-35 | *(Bỏ theo Q-385; không còn số phiếu thu, chi và chốt quỹ ngày)* | — | — |
| DBR-36 | Mỗi yêu cầu mua sắm thuộc đúng một bộ phận; ghi tăng tài sản mua mới, kết quả bảo trì thuê ngoài có chi phí trỏ tới đúng một yêu cầu mua sắm Đã duyệt của cùng bộ phận (trừ hàng tặng, chuyển, ghi nguồn); tổng số tiền đã mua của một yêu cầu không vượt số được duyệt quá CFG-M11-07; mỗi tài khoản nhân viên thuộc đúng một bộ phận tại một thời điểm (nhân viên không có tài khoản không thuộc ràng buộc này) | YEU_CAU_MUA_SAM, BO_PHAN, TAI_SAN | BR-M11-17 → 19 |
| DBR-37 | Mã phiếu báo phí là duy nhất; mỗi bảng chi phí Đã chốt có tối đa một phiếu báo phí; phiếu đã phát hành không sửa, không xóa | PHIEU_BAO_PHI, BANG_CHI_PHI | BR-M11-21 |
| DBR-38 | Mỗi lần xác nhận quyết toán tạo một phiên bản bảng quyết toán; mỗi hồ sơ kết thúc lưu trú (hoặc danh sách việc sau qua đời) có tối đa một phiên bản hiện hành; bản cũ không sửa, không xóa | BANG_QUYET_TOAN | BR-M11-22 |
| DBR-39 | Mỗi người cao tuổi có tối đa một phiên bản phiếu nguyện vọng khi điều trị Hiệu lực; phiên bản mới chuyển phiên bản cũ sang Hết hiệu lực, không xóa | NGUYEN_VONG_DIEU_TRI | BR-M01-16 |

## 29. Phụ lục – Căn cứ pháp lý

Bảng dưới đây gom các văn bản pháp lý mà quy tắc nghiệp vụ dựa vào (Q-303). Tài liệu không chép nội dung văn bản: quy tắc hệ thống phải tuân theo nằm ở BR, con số do văn bản quy định nằm ở CFG. Khi một văn bản thay đổi, rà các mục ở cột "Quy tắc dựa vào"; đổi quy tắc thì mở Q mới. Hiệu lực ghi theo thông tin tra cứu ngày 2026-10-06, cần tư vấn pháp lý xác nhận trên văn bản gốc khi triển khai (24.4, Q-304).

| Văn bản | Hiệu lực | Nội dung áp dụng | Quy tắc dựa vào | Người đối chiếu |
| --- | --- | --- | --- | --- |
| Luật Cư trú số 68/2020/QH14, sửa đổi bởi Luật số 118/2025/QH15 | Luật gốc 01/7/2021; phần sửa đổi 01/7/2026 | Đăng ký tạm trú khi ở từ 30 ngày ngoài xã/phường nơi thường trú; thông báo lưu trú khi ở dưới 30 ngày, nghĩa vụ thông báo lưu trú qua đêm của cơ sở lưu trú; xóa tạm trú khi rời đi | 6.10, BR-M02-11 → 14, CFG-M02-11, 12, 13, DBR-33, Q-215, Q-289, BF-01 bước 15a, BF-10 bước 6b | Tư vấn pháp lý |
| Luật Bảo vệ dữ liệu cá nhân số 91/2025/QH15; Nghị định 356/2025/NĐ-CP (thay Nghị định 13/2023/NĐ-CP) | 01/01/2026 | Đồng ý xử lý, chia sẻ dữ liệu cá nhân, gồm dữ liệu sức khỏe; rút lại đồng ý; giới hạn người được xem | 5.1, 19.3, 19.4, BR-M01-05 (ngoại lệ rút lại đồng ý), BR-M01-08, BR-M15-01, Q-03, BR-M01-15, 9.5, 14.5, BR-M13-04, Q-348, Q-352, Q-353, Q-354, Q-355 | Tư vấn pháp lý |
| Luật Khám bệnh, chữa bệnh số 15/2023/QH15 | 01/01/2024 | Giấy phép hành nghề (thời hạn 5 năm) và phạm vi hành nghề; người đại diện của người bệnh (Điều 8); bí mật thông tin bệnh án (Điều 10); quyết định thay khi người bệnh không tự quyết được (Điều 15) | BR-M09-01, BR-M09-05, BR-M15-01, BR-M15-19, CFG-M06-02, Q-273, 2.4, 5.2, BR-M01-15, Q-348 | Bác sĩ của cơ sở, tư vấn pháp lý |
| Bộ luật Dân sự số 91/2015/QH13 | 01/01/2017 | Năng lực hành vi dân sự của người thành niên; mất năng lực, khó khăn trong nhận thức, làm chủ hành vi do Tòa án tuyên (Điều 20, 22, 23); người đại diện theo pháp luật (Điều 136) | 2.4, 5.1, BR-M01-15, 14.1, Q-348, Q-351, Q-355 | Tư vấn pháp lý |
| Luật Người cao tuổi số 39/2009/QH12 | 01/7/2010 | Quyền của người cao tuổi, gồm quyết định sống chung với con, cháu hoặc sống riêng (Điều 3) | 1.3, 6.1, BR-M01-15, 14.1, Q-351, Q-356 | Tư vấn pháp lý |
| Luật Dược số 105/2016/QH13, sửa đổi bởi Luật số 44/2024/QH15; Nghị định 54/2017/NĐ-CP; Thông tư 20/2017/TT-BYT, sửa đổi bởi Thông tư 27/2024/TT-BYT | Thông tư 27/2024/TT-BYT: 30/01/2025 | Thuốc gây nghiện, hướng thần, tiền chất: sổ nhập, xuất, tồn; biên bản nhận lại thuốc. Hệ thống hiện **không** áp các yêu cầu này (Q-63, giả định có rủi ro pháp lý) | 11.6, Q-63 | Dược sĩ, tư vấn pháp lý |
| Quy định về thời hạn lưu trữ hồ sơ sức khỏe và hồ sơ của cơ sở (chưa xác định văn bản) | — | Thời hạn lưu giữ hồ sơ người cao tuổi, sức khỏe, thuốc, sự cố và nhật ký hệ thống | CFG-M15-03, CFG-M15-04 | Tư vấn pháp lý |

## 30. Phụ lục – Quy tắc nghiệp vụ rút gọn (78 quy tắc)

*(Bổ sung 2026-11-13, chủ dự án yêu cầu)* Đồ án sinh viên trình bày quy tắc nghiệp vụ ở mức 78 quy tắc `BR-01` → `BR-78`, chia theo 16 nhóm `FE-01` → `FE-16`. Mỗi quy tắc gộp một số quy tắc chi tiết `BR-Mxx-nn` ở các mục 5 → 19; nội dung chi tiết, tham số (CFG) và quyết định (Q-xx) của các quy tắc đó giữ nguyên và vẫn là căn cứ khi hai bên khác nhau. Nội dung 78 quy tắc do chủ dự án viết (tiếng Anh, dùng cho báo cáo). Test của quy tắc nghiệp vụ mang mã mới theo bảng 30.2.

Khác bản chủ dự án đưa ngày 2026-11-13 ở ba chỗ: BR-38 bỏ câu cảnh báo nguy cơ cô lập sau 7 ngày không tham gia hoạt động nhóm (BR-M04-22 đã bỏ theo Q-407); BR-78 thêm BR-M15-24 (thiết bị đã gắn của người cao tuổi); BR-M02-18 chỉ còn ở BR-59 (bỏ ở BR-11).

### 30.1. Danh sách quy tắc

**FE-01 Resident Profile & Assessment**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-01 | Resident status changes only through dedicated business commands (complete admission, cancel admission, absence, return, hospital transfer, end stay, death) allowed by the status table. There is no “edit status” action, and each change is logged with actor, time and reason. | BR-M01-04, BR-M01-06 |
| BR-02 | A resident record in a final status is read-only. Exceptions: consent withdrawal, approved corrections, post-death closure tasks and automatic retention actions. | BR-M01-05 |
| BR-03 | Allergies and chronic conditions are never deleted. Only a doctor or nurse may mark an item as excluded, with a reason. New allergies are checked against prescriptions and menus; if the check cannot run, the item is flagged “awaiting check”. | BR-M01-07, BR-M01-11, BR-M01-12, BR-M01-17 |
| BR-04 | An assessment consists of the doctor’s written comments and a selected care level. There are no scores and no risk flags, and each resident has at most one draft assessment. Care notes from the latest confirmed assessment are shown on the care checklist. | BR-M01-09, BR-M01-10, BR-M01-13 |
| BR-05 | The on-duty doctor is reminded to re-assess every 90 days and after a fall or serious incident. If the care level changes, Administration is notified to raise a stay-change request. | BR-M01-02, BR-M01-03, BR-M05-07 |
| BR-06 | Decisions follow three tiers: (1) legal acts are made by the resident, or by a proxy only with a court decision; (2) medical decisions and end-of-life wishes are made by the resident, then by prior written wishes, then by the representative, then by the doctor; (3) daily-life decisions are made by the resident. Wishes and preferences are recorded with their source. | BR-M01-14, BR-M01-15, BR-M01-16 |

**FE-02 Admission & Stay**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-07 | When a bed becomes vacant, Administration receives a list of matching waiting-list entries, ordered by priority flag and then registration date. A contacted entry holds the bed for 48 hours. Entries not updated for 30 days trigger a reminder. | BR-M02-01, BR-M02-02, BR-M02-03, BR-M02-10, BR-M02-15, BR-M02-20 |
| BR-08 | A resident cannot have overlapping active contracts. An active contract cannot be edited; changes are made by annexes. Administration selects the contract’s care level as agreed with the family. | BR-M02-08, BR-M02-09, BR-M02-22 |
| BR-09 | Approved stay changes with a future effective date (care plan, price, bed, day-care schedule) are applied automatically on that date. | BR-M02-04, BR-M02-16 |
| BR-10 | Long-term contracts are reminded 30 days before expiry, short-term contracts on their end date. A short-term stay extended beyond the legal limit triggers a residence registration reminder. | BR-M02-05, BR-M02-14 |
| BR-11 | Residential absence days are charged and the bed is kept. Day-care absences are charged by an announced or unannounced rate. A long absence notifies the manager, who may release the bed. A return overdue by 2 hours raises an alert. | BR-M01-01, BR-M02-06, BR-M02-07, BR-M03-19 |
| BR-12 | The system reminds Administration to register temporary residence on admission, renew it before expiry, and deregister it when the stay ends. | BR-M02-11, BR-M02-12, BR-M02-13 |

**FE-03 Room & Bed**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-13 | Bed allocation checks that the room type allows the resident’s care level, gender and stay type. With concurrent allocations, the later one is rejected. Invalid future allocations are flagged, not cancelled. | BR-M03-01, BR-M03-02, BR-M03-20, BR-M03-22, BR-M03-23 |
| BR-14 | A bed transfer is one atomic command that closes the old allocation and opens a new one. Pending tasks are reassigned to the new area. | BR-M03-04, BR-M03-07 |
| BR-15 | An occupied bed cannot be set to maintenance or out-of-use. A released bed becomes “awaiting ready” until the floor head confirms it. Disinfection is mandatory if the previous occupant was on an infection or contact list. | BR-M03-05, BR-M03-06, BR-M03-09, BR-M03-10, BR-M03-13 |
| BR-16 | Day-care capacity is per session; registrations over capacity are blocked, and changing session times recounts registrations. | BR-M03-03, BR-M03-25 |

**FE-04 Care Plan & Daily Care**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-17 | Care plans are versioned; the active version cannot be edited, and a new version takes effect only after approval. The plan must be reviewed after re-assessment, a fall or a care-level change. | BR-M04-03, BR-M04-19, BR-M04-20 |
| BR-18 | The shift lead creates tasks per shift (from 1 hour before the shift) based on the care plan; the system never auto-generates tasks. Day-care tasks are created only after arrival, and tasks during an absence are cancelled. | BR-M04-01, BR-M04-02, BR-M04-04, BR-M04-24, BR-M04-25, BR-M04-26 |
| BR-19 | An overdue task is reminded once. An overdue Important task notifies the floor head; an overdue Mandatory task raises a medium alert and needs a reason to close. | BR-M04-05, BR-M04-06, BR-M04-29 |
| BR-20 | Only assigned staff or the floor head may record task results; records more than 2 hours late are labeled. The quality check list is recorded every shift. | BR-M04-12, BR-M04-23 |
| BR-21 | Tasks of absent staff or changed assignments are reassigned or become floor-common tasks. Unfinished tasks go into the shift handover. | BR-M04-07, BR-M04-13, BR-M04-28 |
| BR-22 | Light alerts are raised for: water intake below 60% of target by 16:00; 3 consecutive poor meals; negative mood for 3 days. Poor eating or weight loss also asks the doctor to review the diet. | BR-M04-08, BR-M04-09, BR-M04-11, BR-M08-05 |
| BR-23 | When offline, staff can view the last downloaded checklist and record results locally. On reconnection, each record’s sync result is reported. | BR-M04-27, BR-M15-20 |

**FE-05 Health Monitoring**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-24 | Physically invalid values are rejected and danger-level values must be confirmed. Measurements are compared immediately against the personal threshold, or the facility default if none exists. Exceeding the warning threshold raises a medium alert; exceeding the danger threshold raises an emergency alert. The doctor is reminded if no personal threshold exists after 7 days. | BR-M04-10, BR-M06-01, BR-M06-02, BR-M06-03, BR-M06-04 |
| BR-25 | The facility does not diagnose or prescribe. Every prescription comes from an external medical facility, records that facility, and goes through medication reconciliation before use. | BR-M07-05, Q-461 |

**FE-06 Medication**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-26 | The dose schedule is computed from active recurring prescriptions, with no pre-created records. Stopping a medication or changing a dose recalculates future doses. Prescriptions are reminded 3 days before their end date and expire automatically. | BR-M07-01, BR-M07-07, BR-M07-08, BR-M07-15 |
| BR-27 | Unconfirmed doses become Late and then Missed, and a missed dose raises an alert. Each dose is confirmed once. Refusing a medication twice or recording a reaction raises an alert. A floor with no nurse on shift alerts the floor head. | BR-M07-02, BR-M07-12, BR-M07-13, BR-M07-20, BR-M07-21 |
| BR-28 | Doses during an absence are paused. For outings, doses go through a take-along handover. | BR-M07-03, BR-M07-22, BR-M04-16 |
| BR-29 | PRN doses require a reason and respect a minimum interval and a maximum number per day. | BR-M07-04 |
| BR-30 | A new prescription is checked for a duplicate active ingredient and for allergies. Drug-drug interaction checks are out of scope. | BR-M07-06, BR-M07-16, BR-M07-23 |
| BR-31 | Medication reconciliation is mandatory at admission and on return from hospital, during which old prescriptions are paused. It is also done after major treatment changes. | BR-M07-09, BR-M07-17, BR-M07-25 |
| BR-32 | Family-supplied medication can be scheduled only after reconciliation. Quantities are not deducted automatically, and returns cover the whole lot. Facility-supplied medication is obtained through purchase requests. | BR-M07-10, BR-M07-11, BR-M07-18, BR-M07-19, BR-M07-24 |

**FE-07 Nutrition & Meals**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-33 | The doctor assigns the diet, with no separate approval step. | BR-M08-03 |
| BR-34 | The kitchen makes one weekly menu for the whole facility and sends it to the facility manager, who publishes it or returns it with a reason. The kitchen is reminded if next week’s menu is not published. | BR-M08-16, Q-454 |
| BR-35 | Meal counts are locked 2 hours before each meal, with tickets per floor. After publishing, dishes change only through a dish swap with a reason. Changes after the lock must be acknowledged by the kitchen. | BR-M08-01, BR-M08-08, BR-M08-09, BR-M08-13 |
| BR-36 | A ticket is marked delivered only when food samples are kept. The floor confirms receipt or reports a discrepancy. Delivery more than 30 minutes late raises an alert. | BR-M08-10, BR-M08-11, BR-M08-12, BR-M08-15 |
| BR-37 | Staff check right person, right meal before serving a special meal. Food brought by the family is checked against allergies and restrictions. | BR-M08-04, BR-M08-14 |

**FE-08 Activities & Engagement**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-38 | Activity registration is blocked when the activity is full or the zone is quarantined. Sessions are created from templates without duplicates. | BR-M04-15, BR-M04-21 |
| BR-39 | Departure roll call sets participants to “Outside”. A return more than 30 minutes late alerts the trip leader and floor head. A missing person at return roll call raises an emergency alert. | BR-M04-17 |

**FE-09 Incidents & Alerts**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-40 | Unacknowledged alerts escalate: staff, nurse, floor head or doctor, manager. After a scheduler outage, each alert escalates only one level. | BR-M05-01, BR-M05-25 |
| BR-41 | Open alerts of the same type for the same resident are merged; a medium alert repeated 3 times in 24 hours is reported. Trend rules cover weight loss, missed measurements and repeated medication refusal. | BR-M05-02, BR-M05-03, BR-M05-04 |
| BR-42 | An emergency incident notifies the doctor, floor head, manager and primary contact at the same time. The emergency info card is shown, with a “Call 115” button. | BR-M05-06, BR-M05-13, BR-M05-31 |
| BR-43 | An incident closes only with a result and, at medium level or above, nurse or doctor confirmation. Emergency records cannot be edited; only a nurse or doctor may cancel or reclassify them. | BR-M05-08, BR-M05-09, BR-M05-21, BR-M05-22 |
| BR-44 | Suspected infection leads to a contact list and quarantine, which blocks visits, group activities and bed allocation in the zone. Only a doctor or manager may lift quarantine. Absences are warned, not blocked. | BR-M05-10, BR-M05-11, BR-M05-12, BR-M05-18, BR-M05-23, BR-M05-24, BR-M03-21, BR-M03-24 |
| BR-45 | A hospital transfer from an emergency is performed by a nurse or doctor and produces a PDF summary. | BR-M05-14, BR-M05-32 |
| BR-46 | A critical-condition flag raises an emergency alert to carry out end-of-life wishes, with reconfirmation calls to the representative. | BR-M05-15, BR-M05-16, BR-M05-20 |
| BR-47 | The resident SOS button has a 3-second countdown and sends immediately, with location optional. Staff have an emergency button. The responder records “arrived”. | BR-M05-27, BR-M05-28, BR-M05-29, BR-M05-30 |
| BR-48 | Open alerts are transferred in the shift handover. An absent resident’s floor is the floor of the held bed. Facility incidents require a location. | BR-M05-05, BR-M05-17, BR-M05-19 |

**FE-10 Staff & Shifts**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-49 | Staff with an expired license or mandatory training cannot be assigned to work that requires it; expiry is warned 60 days ahead. | BR-M09-01, BR-M09-05, BR-M09-17 |
| BR-50 | Every shift has a lead. A staff member cannot have overlapping shifts. A shift is at most 24 hours, and more than 16 continuous hours is warned. The staffing ratio is weighted by care level. | BR-M09-02, BR-M09-03, BR-M09-12, BR-M09-14 |
| BR-51 | Schedules are made manually, with no auto-rotation. A shift swap needs the receiving staff’s consent and floor-head approval, after license checks. | BR-M09-09, BR-M09-10, BR-M09-11 |
| BR-52 | The handover is created from 30 minutes before the shift ends. A shift cannot close without a handover. After the next shift confirms, tasks and alerts transfer to it. | BR-M09-06, BR-M09-07, BR-M09-08, BR-M09-13 |
| BR-53 | A resignation locks the account and reassigns tasks. Only published assignments create data scope. Staff can be imported from an Excel template. | BR-M09-04, BR-M09-15, BR-M09-16, BR-M09-18 |

**FE-11 Assets & Personal Belongings**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-54 | Bed assets and bed status are linked. Maintenance, inspection and insurance are reminded 30 days ahead. Damage reports are linked to an asset. Vehicle bookings cannot overlap or use unusable vehicles. | BR-M03-15, BR-M03-16, BR-M03-17, BR-M03-18 |
| BR-55 | Every belongings transfer records giver, receiver and time, and cannot be edited. Valuables require photos at intake and return. | BR-M12-01, BR-M12-05 |
| BR-56 | Belongings are returned only to an authorized pickup person or the representative. Handing cash or jewelry to the resident needs consent. | BR-M12-04, BR-M12-06 |
| BR-57 | Lost or damaged belongings notify the primary contact. Valuables are inventoried periodically. Unclaimed items are handled after a set period. | BR-M12-02, BR-M12-07, BR-M12-08 |

**FE-12 Billing & Payment**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-58 | Every charge references a chargeable event, such as paid activities, facility medication or overnight family stays. The price comes from the version valid on the event date. Package items are charged at 0. Manual charges need a reason and approval. | BR-M11-01, BR-M11-02, BR-M11-03, BR-M11-04, BR-M04-18, BR-M07-14, BR-M10-04 |
| BR-59 | A charge whose source is cancelled before closing is recalculated. A bill cannot close while it has unapproved charges. | BR-M11-05, BR-M11-06, BR-M02-18 |
| BR-60 | Daily fees follow the formula in 15.7, and charging stops at the planned end date. | BR-M11-08, BR-M11-09 |
| BR-61 | A balance equals the sum of confirmed transactions, which cannot be edited. Closing a bill creates exactly one payment transaction. The system computes the days of funds remaining each day. | BR-M11-10, BR-M11-11, BR-M11-12, BR-M11-13, BR-M11-16 |
| BR-62 | Purchases on the resident’s behalf over 500,000 VND need representative consent or manager approval; requests with insufficient balance are flagged. | BR-M11-07, BR-M11-15, BR-M10-10 |
| BR-63 | Refunds are made by the accountant. Each bill has one payment notice with a unique code and a frozen PDF. The accountant confirms the final settlement. | BR-M11-14, BR-M11-21, BR-M11-22, BR-M11-23 |
| BR-64 | A new asset requires an approved purchase request. Recording a purchase requires a receipt and may exceed the approved amount by at most 10%. The accountant matches documents, and pending items are reminded. | BR-M11-17, BR-M11-18, BR-M11-19, BR-M11-20 |

**FE-13 Family**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-65 | The portal shows data according to each family member’s rights; health information requires valid consent. Only the representative may request changes. Ending a relationship removes access immediately. | BR-M01-08, BR-M10-01, BR-M10-06, BR-M10-07, BR-M12-09, BR-M15-14 |
| BR-66 | Visits are checked against time slots, capacity, quarantine and resident status. Pickups are only by listed persons; exceptions need the representative or manager. | BR-M10-02, BR-M10-03 |
| BR-67 | Feedback has deadlines of 24 hours for high priority and 72 hours otherwise, then escalates. A Wish is marked responded only after an item is recorded in the profile. | BR-M10-05, BR-M10-12 |

**FE-14 Discharge & Closure**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-68 | Ending a stay requires final cost closing, return of belongings and family medication, and bed release; belongings not yet returned block it. | BR-M12-03, mục 6.8 |
| BR-69 | Recording a death is never blocked. It ends the contract, releases the bed and opens a post-death checklist; the record closes when every item is done. Cause of death is health information. | BR-M02-21, mục 6.8 |

**FE-15 Admin, Notification & Reporting**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-70 | A user’s effective permission is role ∩ assigned data scope ∩ valid legal conditions. Scope updates immediately with assignments. Permissions can be looked up at a past point in time. | BR-M15-01, BR-M15-02, BR-M15-16, BR-M15-17, BR-M15-18 |
| BR-71 | Protected and confirmed records are never edited or deleted; mistakes are fixed by corrections with a reason, and the old value is kept. | BR-M15-03, BR-M04-14, BR-M06-06 |
| BR-72 | Only the manager changes permissions and parameters, and every change is logged with before and after values. Effective dates start at 00:00. Retention and purge run atomically. | BR-M15-04, BR-M15-06, BR-M15-07, BR-M15-11, BR-M15-12, BR-M15-13 |
| BR-73 | An account is locked for 15 minutes after 5 failed logins. Family accounts inactive for 180 days become inactive. Passwords must meet a strength rule. Each device has one session. The first manager account is created only through the bootstrap tool. | BR-M15-05, BR-M15-15, BR-M15-21, BR-M15-22, BR-M15-25 |
| BR-74 | Cancelling a request needs a reason. If no approver is available, the request is escalated. After a scheduler outage, pending work runs once, in date order. | BR-M15-08, BR-M15-09, BR-M15-10, BR-M02-19 |
| BR-75 | Notification channels depend on severity. An emergency notification not acknowledged within 5 minutes prompts a phone call. Non-emergency notifications to family and residents are held during quiet hours (21:00–07:00). | BR-M13-01, BR-M13-02, BR-M13-03 |
| BR-76 | Recipients are resolved from current assignments, and every delivery is logged with send and read times. | BR-M13-04, BR-M13-05 |
| BR-77 | Reports are read-only and scoped by role and time. Viewing or exporting is limited in date range. Only the manager exports personal identifiers. | mục 18.7 |

**FE-16 Resident Life**

| Mã | Quy tắc | Gộp từ |
| --- | --- | --- |
| BR-78 | The resident channel shows only the resident’s own data, with no health or cost information. Each account binds at most one device; binding a new device unbinds the old one, and SOS works on the bound device without a login session. The account is locked when the stay ends. | BR-M10-11, BR-M15-23, BR-M15-24 |

### 30.2. Ánh xạ mã chi tiết sang mã rút gọn

Mã đã bỏ không có trong bảng: BR-M02-17, BR-M04-22, BR-M05-26, BR-M08-17, BR-M08-18, BR-M08-19, BR-M08-20, BR-M10-08, BR-M10-09.

| Module | Mã chi tiết → mã rút gọn |
| --- | --- |
| M01 | 01 → BR-11; 02 → BR-05; 03 → BR-05; 04 → BR-01; 05 → BR-02; 06 → BR-01; 07 → BR-03; 08 → BR-65; 09 → BR-04; 10 → BR-04; 11 → BR-03; 12 → BR-03; 13 → BR-04; 14 → BR-06; 15 → BR-06; 16 → BR-06; 17 → BR-03 |
| M02 | 01 → BR-07; 02 → BR-07; 03 → BR-07; 04 → BR-09; 05 → BR-10; 06 → BR-11; 07 → BR-11; 08 → BR-08; 09 → BR-08; 10 → BR-07; 11 → BR-12; 12 → BR-12; 13 → BR-12; 14 → BR-10; 15 → BR-07; 16 → BR-09; 18 → BR-59; 19 → BR-74; 20 → BR-07; 21 → BR-69; 22 → BR-08 |
| M03 | 01 → BR-13; 02 → BR-13; 03 → BR-16; 04 → BR-14; 05 → BR-15; 06 → BR-15; 07 → BR-14; 09 → BR-15; 10 → BR-15; 13 → BR-15; 15 → BR-54; 16 → BR-54; 17 → BR-54; 18 → BR-54; 19 → BR-11; 20 → BR-13; 21 → BR-44; 22 → BR-13; 23 → BR-13; 24 → BR-44; 25 → BR-16 |
| M04 | 01 → BR-18; 02 → BR-18; 03 → BR-17; 04 → BR-18; 05 → BR-19; 06 → BR-19; 07 → BR-21; 08 → BR-22; 09 → BR-22; 10 → BR-24; 11 → BR-22; 12 → BR-20; 13 → BR-21; 14 → BR-71; 15 → BR-38; 16 → BR-28; 17 → BR-39; 18 → BR-58; 19 → BR-17; 20 → BR-17; 21 → BR-38; 23 → BR-20; 24 → BR-18; 25 → BR-18; 26 → BR-18; 27 → BR-23; 28 → BR-21; 29 → BR-19 |
| M05 | 01 → BR-40; 02 → BR-41; 03 → BR-41; 04 → BR-41; 05 → BR-48; 06 → BR-42; 07 → BR-05; 08 → BR-43; 09 → BR-43; 10 → BR-44; 11 → BR-44; 12 → BR-44; 13 → BR-42; 14 → BR-45; 15 → BR-46; 16 → BR-46; 17 → BR-48; 18 → BR-44; 19 → BR-48; 20 → BR-46; 21 → BR-43; 22 → BR-43; 23 → BR-44; 24 → BR-44; 25 → BR-40; 27 → BR-47; 28 → BR-47; 29 → BR-47; 30 → BR-47; 31 → BR-42; 32 → BR-45 |
| M06 | 01 → BR-24; 02 → BR-24; 03 → BR-24; 04 → BR-24; 05 → BR-25; 06 → BR-71 |
| M07 | 01 → BR-26; 02 → BR-27; 03 → BR-28; 04 → BR-29; 05 → BR-25; 06 → BR-30; 07 → BR-26; 08 → BR-26; 09 → BR-31; 10 → BR-32; 11 → BR-32; 12 → BR-27; 13 → BR-27; 14 → BR-58; 15 → BR-26; 16 → BR-30; 17 → BR-31; 18 → BR-32; 19 → BR-32; 20 → BR-27; 21 → BR-27; 22 → BR-28; 23 → BR-30; 24 → BR-32; 25 → BR-31 |
| M08 | 01 → BR-35; 02 → BR-34; 03 → BR-33; 04 → BR-37; 05 → BR-22; 06 → BR-34; 07 → BR-34; 08 → BR-35; 09 → BR-35; 10 → BR-36; 11 → BR-36; 12 → BR-36; 13 → BR-35; 14 → BR-37; 15 → BR-36; 16 → BR-34 |
| M09 | 01 → BR-49; 02 → BR-50; 03 → BR-50; 04 → BR-53; 05 → BR-49; 06 → BR-52; 07 → BR-52; 08 → BR-52; 09 → BR-51; 10 → BR-51; 11 → BR-51; 12 → BR-50; 13 → BR-52; 14 → BR-50; 15 → BR-53; 16 → BR-53; 17 → BR-49; 18 → BR-53 |
| M10 | 01 → BR-65; 02 → BR-66; 03 → BR-66; 04 → BR-58; 05 → BR-67; 06 → BR-65; 07 → BR-65; 10 → BR-62; 11 → BR-78; 12 → BR-67 |
| M11 | 01 → BR-58; 02 → BR-58; 03 → BR-58; 04 → BR-58; 05 → BR-59; 06 → BR-59; 07 → BR-62; 08 → BR-60; 09 → BR-60; 10 → BR-61; 11 → BR-61; 12 → BR-61; 13 → BR-61; 14 → BR-63; 15 → BR-62; 16 → BR-61; 17 → BR-64; 18 → BR-64; 19 → BR-64; 20 → BR-64; 21 → BR-63; 22 → BR-63; 23 → BR-63 |
| M12 | 01 → BR-55; 02 → BR-57; 03 → BR-68; 04 → BR-56; 05 → BR-55; 06 → BR-56; 07 → BR-57; 08 → BR-57; 09 → BR-65 |
| M13 | 01 → BR-75; 02 → BR-75; 03 → BR-75; 04 → BR-76; 05 → BR-76 |
| M15 | 01 → BR-70; 02 → BR-70; 03 → BR-71; 04 → BR-72; 05 → BR-73; 06 → BR-72; 07 → BR-72; 08 → BR-74; 09 → BR-74; 10 → BR-74; 11 → BR-72; 12 → BR-72; 13 → BR-72; 14 → BR-65; 15 → BR-73; 16 → BR-70; 17 → BR-70; 18 → BR-70; 19 → BR-25; 20 → BR-23; 21 → BR-73; 22 → BR-73; 23 → BR-78; 24 → BR-78; 25 → BR-73 |
