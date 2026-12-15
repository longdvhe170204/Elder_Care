# Luồng nghiệp vụ chính (BF-01 → BF-18)

Tài liệu mô tả các luồng nghiệp vụ chính theo từng bước: ai thực hiện, làm gì, trạng thái thay đổi thế nào và căn cứ. Căn cứ là docs/business/nghiep-vu.md (ghi mã mục, BR, CFG, Q) và spec đã clarify (ghi "spec 0xx FR-yy"). Khi hai nguồn khác nhau, docs/business/nghiep-vu.md mục 19.3 là căn cứ về quyền.

Quy ước:

- Cột **Vai trò** dùng vai trò hệ thống (2.3) hoặc nhiệm vụ (2.4). "Hệ thống" là quy tắc tự động khi có sự kiện; "Bộ lập lịch" là tác vụ chạy theo thời gian (AC-11). Hệ thống và Bộ lập lịch không sinh dữ liệu hay công việc; chúng chỉ chuyển trạng thái theo thời gian, cảnh báo, nhắc, kiểm tra, tính số liệu để hiển thị và thực hiện tác động kèm theo lệnh của actor. Hệ thống không gợi ý, không đề xuất, không tự tạo yêu cầu hay sự cố và không tự thực hiện lệnh thay actor (Q-306, Q-307).
- Giá trị trong ngoặc vuông là tham số cấu hình (Phụ lục 25).
- Mỗi luồng có mục **Điểm đã làm rõ**, nêu các điểm đã chốt về vai trò và trạng thái.
- Luồng có nhánh ngoại lệ quan trọng thì có thêm bảng **Nhánh ngoại lệ**.
- Tài liệu này là nguồn duy nhất của mã BF. Actor, use case, ma trận quyền và DBR nằm ở Phụ lục 26 → 28 của docs/business/nghiep-vu.md.
- Số bước trong mỗi luồng giữ cố định để spec tham chiếu (ví dụ "BF-01 bước 12"), nên một số luồng có số bước không liền nhau.

**Phạm vi (Q-206).** Tài liệu gồm 18 luồng: 11 luồng lõi BF-01 → BF-11; BF-12 → BF-15 cho người thân, ca trực, đồ gửi, hoạt động; BF-16 số dư và thu chi; BF-17 nguy kịch; BF-18 mua sắm của bộ phận. Thông báo và báo cáo là dịch vụ phục vụ các luồng khác, không có BF riêng, và được mô tả trong spec sở hữu. Bảng dưới liệt kê spec sở hữu của BF-12 → BF-18 và các nghiệp vụ không có BF riêng.

| Luồng | Mã BF | Spec sở hữu | Mục nghiệp vụ |
| ----- | ----- | ----------- | ------------- |
| Người thân tự phục vụ: đăng ký thăm, đón, phản hồi, người thân ở lại (bản tin bỏ theo Q-396) | BF-12 | 012 | 14.1 → 14.7 |
| Lập lịch ca, đổi ca, nghỉ đột xuất, bàn giao ca (xoay ca bỏ theo Q-397) | BF-13 | 008, 015 | 13.2 → 13.5 |
| Đồ gửi: tiếp nhận, bàn giao, trả, kiểm kê | BF-14 | 013 | 16 |
| Hoạt động, chuyến đi ngoài viện, kiểm tra chất lượng | BF-15 | 014 | 8.8 → 8.10, BR-M04-23 |
| Số dư, báo sắp hết tiền, quyết toán | BF-16 | 017 | 6.5, 15.9 |
| Nguy kịch và thực hiện nguyện vọng cuối đời | BF-17 | 007, 004 (Q-213) | 5.2, 9.5 |
| Yêu cầu mua sắm của bộ phận, đối chiếu chứng từ | BF-18 | 019 | 13.1a, 15.10 |
| Khai báo tạm trú, tài sản của viện | Không có BF riêng; mô tả bằng bảng trạng thái ở mục nghiệp vụ. 7.7 có bảng trạng thái tài sản và lịch xe (Q-231, Q-236, Q-240, Q-242, Q-243); kho nguyên liệu (12.7) bỏ theo Q-392; giường tạo kèm tài sản và chỉ ngừng dùng bằng Thanh lý (7.1, Q-237, Q-238) | 018 (tạm trú), 019 (tài sản) | 6.10, 7.7 |
| Thông báo và nhắc gọi điện | Không có BF (dịch vụ) | 009 | 17 |
| Báo cáo và dashboard | Không có BF (dịch vụ) | 016 | 18 |

---

## BF-01 – Tiếp nhận người cao tuổi

Khởi phát: gia đình liên hệ trực tiếp với viện. Kết thúc: người cao tuổi ở trạng thái Đang lưu trú, có lịch thuốc và kế hoạch chăm sóc.

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | Hành chính | Tạo hồ sơ người cao tuổi (gồm địa chỉ thường trú theo giấy tờ định danh và địa chỉ liên hệ, Q-244); lập lượt đăng ký tiếp nhận (ngày đăng ký, người liên hệ, nhu cầu, loại lưu trú mong muốn, mức chăm sóc dự kiến, ngày mong muốn vào); ghi ý kiến của chính người cao tuổi về việc vào ở, có nguồn (Q-356); nguồn là chính người cao tuổi và ý kiến Đồng ý, Không đồng ý thì kèm bản ký hoặc điểm chỉ, nguồn khác hoặc Không bày tỏ được thì ghi hoàn cảnh và người chứng kiến (Q-475) | Hồ sơ: Đang tiếp nhận. Lượt đăng ký: Đang xử lý | UC-01, UC-09, 6.1, spec 004 FR-002 |
| 2 | Hành chính | Ghi nhận bản đồng ý chia sẻ dữ liệu (không chặn tiếp nhận) | Bản đồng ý: Hiệu lực | UC-03, 5.1 |
| 3 | Hành chính (tự khai của gia đình, Q-400); Bác sĩ, Điều dưỡng | Hành chính ghi hồ sơ sức khỏe ban đầu và thêm mục dị ứng, bệnh nền, tiền sử bệnh theo lời gia đình hoặc người cao tuổi (có nguồn), có hiệu lực ngay, không cần Bác sĩ xác nhận hay kiểm chứng (Q-476); Bác sĩ, Điều dưỡng xem, sửa hoặc bổ sung khi thấy sai, ghi thuốc đang dùng khi tiếp nhận nếu gia đình chưa khai. Không chặn bước 13 | Hồ sơ sức khỏe: đã ghi (không có bước xác nhận) | UC-04, 5.2, BR-M01-17, Q-476, spec 001 FR-017 |
| 3a | Hành chính (theo lời gia đình, Q-412); Bác sĩ hoặc Điều dưỡng (Q-217) | Ghi phiếu khảo sát nguyện vọng cuối đời: chuyển bệnh viện điều trị tích cực / đưa về nhà / ở lại viện chăm sóc giảm nhẹ; người trả lời và quan hệ; bản ký scan (người cao tuổi ký nếu còn đủ năng lực, không thì người đại diện). Phiếu nguyện vọng khi điều trị ghi cùng lúc. Phiếu có hiệu lực ngay, không có bản Nháp chờ kiểm chứng, không ghi nhận định tự quyết (Q-476). Không chặn tiếp nhận | Nguyện vọng: Hiệu lực | UC-82, 5.2, Q-213, Q-216, Q-412, Q-476, BR-M01-18 |
| 4 | Bác sĩ (Điều dưỡng hỗ trợ lập nháp) | Đánh giá đầu vào: khám trực tiếp; xem hồ sơ sức khỏe ban đầu (gồm phần gia đình khai), dị ứng, bệnh nền, tiền sử và chỉ số đo khi tiếp nhận; ghi nhận xét đánh giá (gồm lưu ý chăm sóc). Phiếu không có phần "Gia đình khai", không có loại hình lưu trú đề xuất (Q-476) | Lần đánh giá: Nháp | UC-05, 5.3, Q-476 |
| 6 | Bác sĩ | Xem mức gia đình chọn (mức dự kiến của lượt đăng ký) và danh sách việc của từng mức (Q-477), rồi tự chọn mức chăm sóc (một trong ba mức; hệ thống không chọn sẵn, Q-307), nhu cầu chăm sóc nếu có và xác nhận lần đánh giá. Mức khác mong muốn của gia đình thì trao đổi với gia đình (ngoài hệ thống, ghi được vào nhận xét). Bác sĩ lập kế hoạch chăm sóc bằng tay từ nhận xét (8.1, Q-491). Phòng của phân bổ đặt trước không cho phép mức mới thì phân bổ mang dấu "phòng không còn phù hợp" (Q-301) | Lần đánh giá: Đã xác nhận; mức chăm sóc hiện hành | BR-M01-09, BR-M03-01, Q-476, Q-478 |
| 7a | Hành chính | Có giường phù hợp: sang bước 8 | — | 6.1 |
| 7b | Hành chính, Hệ thống | Không có giường: đưa vào danh sách chờ; Hành chính đánh dấu "Ưu tiên" khi cần, kèm lý do (Q-394). Khi giường về Trống thì báo Hành chính. Hành chính tự chọn hồ sơ từ danh sách chờ phù hợp (hồ sơ Ưu tiên trước, rồi theo ngày đăng ký; chọn người không đứng đầu thì ghi lý do), liên hệ, giữ chỗ [48 giờ] | Hồ sơ chờ: Đang chờ → Đã liên hệ → Đã tiếp nhận (khi được phân bổ giường) | 6.2, BR-M02-01, 02, 10, Q-29, Q-307, Q-394 |
| 8 | Hành chính (hoặc Trưởng tầng trong phạm vi tầng) | Phân bổ giường theo mức đã đánh giá, có thể đặt trước cho ngày vào. Phân bổ khi chưa có đánh giá đầu vào thì kiểm tra phòng theo mức dự kiến của lượt đăng ký (Q-301); màn tiếp nhận nhắc làm đánh giá trước nhưng không chặn | Phân bổ tương lai; giường bị giữ | UC-20, BR-M03-01, Q-42, Q-301, Q-478 |
| 9 | Hành chính; Quản lý viện | Lập hợp đồng, chỉ khi đã có đánh giá đầu vào Đã xác nhận (Q-478): mức chăm sóc là mức Bác sĩ đã chọn, Hành chính không sửa; Hành chính chọn loại lưu trú và dịch vụ theo thỏa thuận với gia đình (dịch vụ chăm sóc ứng với mức). Khoản cần đặt cọc do hệ thống tính (CFG-M02-19 tháng phí cố định, Q-479), Hành chính không nhập. Kỳ tính phí theo loại lưu trú: dài hạn giá tháng; ngắn ngày giá tháng hoặc giá ngày; bán trú giá tháng hoặc giá buổi; phí lưu trú (nội trú) và buổi bán trú lấy dòng có kỳ tính trùng kỳ của hợp đồng (Q-462). Hợp đồng ghi rõ phần đã gồm trong phí chăm sóc; chăm sóc người yếu (sonde, thay băng, mở khí quản, oxy) đăng ký thêm là phụ phí chăm sóc theo tháng; dịch vụ đi kèm là phục hồi chức năng, hoạt động, đưa đi khám; viện không có dịch vụ khám chữa bệnh, tiêm (Q-461, Q-464). Hợp đồng có điều khoản khác chuẩn thì Quản lý viện duyệt trước khi ký. Lập xong, Hành chính xuất bản hợp đồng PDF để in, ký (Q-482); xuất PDF bị chặn như Ghi nhận đã ký (trừ giường, bản scan), gồm cả khi dòng phí lưu trú hoặc buổi bán trú khác kỳ tính của hợp đồng | Hợp đồng: Nháp | UC-11, 6.3, 6.4, 6.5, Q-23, Q-462, Q-464, Q-478, Q-479, Q-482 |
| 10 | Người đại diện, Hành chính | Người đại diện ký bản in; Hành chính ghi nhận đã ký (ngày ký mặc định hôm nay, người đại diện đã ký, bản scan PDF/JPG/PNG), không qua Gửi ký (Q-482). Với nội trú, phải có phân bổ giường trước | Hợp đồng: Nháp → Hiệu lực | 6.3, Q-28, Q-482 |
| 11 | Kế toán | Thu tiền ban đầu (Q-483, Q-484): cọc (sổ cọc) và ứng trước tháng đầu (số dư), cả hai bắt buộc trước Hoàn tất tiếp nhận; Kế toán nhập một số tiền nhận được, hệ thống lấp đủ cọc trước, phần còn lại vào số dư; tiền mặt hoặc chuyển khoản kèm bill, một lệnh (BF-16). Làm được từ khi hợp đồng Hiệu lực (Q-482), nên làm ngay sau bước 10 trong cùng buổi gia đình đến ký. Tổng tiền cọc đã thu đủ khoản cần đặt cọc thì đặt cọc tự chuyển Đã đáp ứng (trạng thái dẫn xuất, không có lệnh xác nhận) | Đặt cọc: Đã đáp ứng; số dư ≥ ứng trước tháng đầu | UC-12, 6.5, Q-225, Q-484, spec 004 FR-031, spec 017 FR-006 |
| 12 | Bác sĩ lập và xác nhận; Điều dưỡng tiếp nhận thuốc | Điều dưỡng chỉ tiếp nhận thuốc gia đình mang vào (BF-07 bước 2): lô theo toa tự thành dòng trên phiếu "Mới tiếp nhận" gửi Bác sĩ (Q-518). Bác sĩ lập phiếu đối chiếu thuốc "tiếp nhận" (chỉ Bác sĩ lập, Q-518), tự thêm dòng cho từng thuốc đang dùng khi tiếp nhận (người không dùng thuốc thì phiếu không có dòng), mỗi dòng chọn Dùng (lập đơn) hoặc Không dùng; Bác sĩ tự xác nhận (Q-461), so phiếu với thuốc đang dùng khi tiếp nhận trong hồ sơ sức khỏe ban đầu và kiểm căn cứ của dòng Ngừng, Thay đổi liều, thiếu thì trả lại | Phiếu: đã xác nhận; đơn tạo ra ở trạng thái chờ | 11.5, Q-55, Q-57, Q-411, Q-461 |
| 13 | Hành chính | Thực hiện lệnh Hoàn tất tiếp nhận | Hệ thống kiểm tra điều kiện ở bước 14 | UC-08, BR-M01-06 |
| 14 | Hệ thống | Kiểm tra điều kiện: đánh giá đầu vào chưa quá [90 ngày]; hợp đồng Hiệu lực và thời điểm tiếp nhận không sớm hơn ngày bắt đầu hợp đồng; mức chăm sóc của hợp đồng trùng mức chăm sóc hiện hành; đặt cọc đạt; nội trú có giường, và giường đó đã về Trống; có đúng một người liên hệ chính và ít nhất một người đại diện có quan hệ Hiệu lực (DBR-02). Thiếu điều kiện nào thì từ chối và liệt kê mọi điều kiện chưa đạt Không là điều kiện nhưng hiện cảnh báo: chưa ghi ý kiến của người cao tuổi; ý kiến "Không đồng ý" thì lệnh bắt buộc lý do (Q-356); chưa có phiếu nguyện vọng cuối đời | Hồ sơ: Đang lưu trú. Lượt đăng ký: Đã tiếp nhận. Phân bổ bắt đầu thực tế | 5.6, Q-22, Q-50, Q-343, BR-M02-22, DBR-02, spec 004 FR-004, Q-476 |
| 15 | Hệ thống | Đơn thuốc từ phiếu đối chiếu có hiệu lực; lịch thuốc, lịch cá nhân và suất ăn được tính từ lúc tiếp nhận. Người phụ trách ca được báo để lập công việc cho người mới (BF-02 bước 1) | — | 5.6, Q-57, BR-M07-01, Q-306 |
| 15a | Hành chính; Hệ thống | Với nội trú: hệ thống nhắc, Hành chính lập khai báo tạm trú "Cần khai báo" (đăng ký tạm trú hoặc thông báo lưu trú theo CFG-M02-11, tính cộng dồn cả gia hạn; người thường trú cùng xã/phường với viện, do Hành chính xác nhận theo địa chỉ thường trú trên hồ sơ, luôn thông báo lưu trú, Q-215, Q-244; cộng dồn theo chuỗi hợp đồng nối tiếp trong cùng hồ sơ, Q-241). Hành chính khai báo với công an trong CFG-M02-12 (ngoài hệ thống), rồi ghi đã tiếp nhận kèm ảnh bằng chứng, đăng ký tạm trú kèm ngày hết hạn (Q-414) | Khai báo: Cần khai báo → Đã xác nhận | UC-80, 6.10, BR-M02-11, Q-215, Q-306 |
| 16 | Bác sĩ; người có quyền Duyệt kế hoạch chăm sóc | Bác sĩ lập kế hoạch chăm sóc rồi gửi duyệt (không nhập ngày hiệu lực); người có quyền duyệt duyệt hoặc trả lại | Kế hoạch: Nháp → Chờ duyệt → Hiệu lực ngay khi duyệt (người chưa có kế hoạch Hiệu lực) | UC-22, UC-23, BR-M04-19, Q-34, Q-456 |
| 17 | — | Chuyển sang vòng ca hằng ngày (BF-02) | — | — |

**Nhánh ngoại lệ**

| Tình huống | Vai trò | Xử lý | Căn cứ |
| ---------- | ------- | ----- | ------ |
| Gia đình từ chối giường được giữ chỗ nhưng vẫn muốn chờ | Hành chính | Hồ sơ chờ về Đang chờ, giữ ngày đăng ký và điểm; Hành chính chọn người tiếp theo | 6.2, Q-29 |
| Hết hạn giữ chỗ [48 giờ] mà gia đình không phản hồi | Hệ thống | Giường về Trống, hồ sơ chờ về Đang chờ, Hành chính được báo để chọn người tiếp theo | BR-M02-02 |
| Gia đình không tiếp tục chờ | Hành chính | Hồ sơ chờ chuyển Từ chối hoặc Hủy chờ; trong cùng lần, lượt đăng ký chuyển Đã hủy và hồ sơ người cao tuổi chuyển Hủy tiếp nhận với cùng lý do | 6.2, Q-29, spec 004 FR-002 |
| Hủy tiếp nhận trực tiếp | Hành chính | Bắt buộc lý do. Hủy giữ chỗ giường, đóng hồ sơ chờ. Hợp đồng Nháp chuyển Đã hủy; hợp đồng đã Hiệu lực chuyển Chấm dứt, phí tới hết ngày hủy được giữ | 5.6, 6.3, Q-27 |
| Muốn vào ở sớm hơn ngày bắt đầu hợp đồng | Hành chính; Quản lý viện | Hoàn tất tiếp nhận bị chặn; phải có phụ lục đổi ngày bắt đầu qua yêu cầu thay đổi lưu trú (BF-08) | 6.3, Q-22 |
| Giường đặt trước chưa về Trống lúc Hoàn tất tiếp nhận | Hành chính | Lệnh bị chặn, trừ khi chuyển phân bổ sang một giường Trống khác ngay trong lệnh | 7.3, Q-50 |
| Bác sĩ đánh giá lại sau khi đã lập hợp đồng, mức mới khác mức của hợp đồng | Hành chính; Quản lý viện | Hoàn tất tiếp nhận bị chặn. Hợp đồng Nháp: lưu lại để lấy mức mới và dịch vụ chăm sóc của mức; Chờ ký: Trả về nháp rồi lưu lại; đã Hiệu lực: lập yêu cầu đổi mức chăm sóc (BF-08), chờ phụ lục được áp dụng | 6.3, 6.6, BR-M02-22, Q-478 |
| Phòng của giường đặt trước không cho phép mức Bác sĩ chọn | Hành chính, Trưởng tầng | Phân bổ mang dấu "phòng không còn phù hợp" và được nhắc; Hành chính chuyển phân bổ sang giường phù hợp trước khi Hoàn tất tiếp nhận; nếu không, lệnh bị chặn vì phân bổ không đạt BR-M03-01 khi bắt đầu | 7.3, BR-M03-01, Q-301 |
| Hành chính mở Lập hợp đồng khi chưa có đánh giá đầu vào Đã xác nhận | Hành chính | Lệnh bị chặn, nút ghi "Cần đánh giá đầu vào trước"; Bác sĩ làm bước 4, 6 rồi Hành chính lập hợp đồng | 6.1, BR-M02-22, Q-478 |
| Chưa có bản đồng ý chia sẻ dữ liệu | Hệ thống | Không chặn; cảnh báo khi Hoàn tất tiếp nhận và nhắc Hành chính mỗi [1 ngày] (CFG-M01-06) | 5.1 |

**Điểm đã làm rõ**

- Kênh đăng ký là liên hệ trực tiếp; Hành chính nhập vào hệ thống. Cổng người thân không có chức năng đăng ký tiếp nhận hay ký hợp đồng, vì người thân chỉ có tài khoản sau khi có quan hệ Hiệu lực (14.6, Q-341). Người thân vẫn là người đăng ký, cung cấp hồ sơ, chọn hình thức lưu trú, mức chăm sóc, dịch vụ và ký hợp đồng (bản ký scan) trực tiếp với viện.
- Thứ tự (Q-478, thay Q-300): đăng ký (mức dự kiến theo mong muốn của gia đình) → hồ sơ sức khỏe, nguyện vọng do Hành chính ghi theo lời gia đình (bước 3, 3a, có hiệu lực ngay, Q-476) → Bác sĩ đánh giá đầu vào, chọn mức (bước 4, 6) → phân bổ giường theo mức đã đánh giá (bước 8) → lập hợp đồng với mức đó (bước 9) → ký, đặt cọc → Hoàn tất tiếp nhận. Màn tiếp nhận chỉ chặn các bước mà lệnh bị chặn: lập hợp đồng khi chưa có đánh giá (Q-478), ghi nhận đã ký khi chưa có giường (Q-28), thu cọc khi hợp đồng chưa Hiệu lực (Q-225, Q-482); làm bước khác trước bước đứng trước thì chỉ nhắc. Phân bổ giường làm trước đánh giá thì kiểm phòng theo mức dự kiến của lượt đăng ký (Q-301).
- Nếu tới lúc Hoàn tất tiếp nhận mà phiếu đối chiếu chưa được xác nhận: người cao tuổi chưa có liều nào, và hạn đối chiếu [4 giờ] tính từ lúc Hoàn tất tiếp nhận (Q-57, BR-M07-09).
- Nếu tới lúc Hoàn tất tiếp nhận mà kế hoạch chăm sóc vẫn ở Nháp hoặc Chờ duyệt: lệnh **không bị chặn**. Người cao tuổi có đánh giá đầu vào có nhu cầu chăm sóc thì nằm trong hàng chờ của màn Kế hoạch chăm sóc (Q-457); không có nhu cầu nào thì theo lịch chung, không cần kế hoạch riêng. Người phụ trách ca vẫn lập công việc từ lịch đo, lịch bữa và hoạt động. Việc gấp dùng công việc phát sinh (spec 005 FR-009, Q-34).
- Chưa có bản gán chế độ ăn cũng không chặn tiếp nhận: người cao tuổi dùng chế độ ăn mặc định và Bác sĩ được nhắc (12.1).
- Với **bán trú**, khi lập hợp đồng (bước 9), gia đình thỏa thuận **lịch đến cố định theo tuần** (thứ trong tuần, giờ đến – giờ về trong ngày) và Hành chính nhập vào hợp đồng; khi ghi nhận đã ký (bước 10), hệ thống kiểm tra sức chứa từng buổi của khu nghỉ bán trú (`BR-M03-03`, `Q-323`).
- Phí chăm sóc theo mức và phụ phí chăm sóc tính cùng mốc và cùng cách với phí lưu trú: từ ngày bắt đầu hợp đồng, kể cả ngày chưa vào ở (Q-22); nội trú dài hạn trọn tháng, ngắn ngày chia theo ngày, bán trú chia theo buổi có lịch (Q-464). Phí lưu trú, phí chăm sóc luôn thu, dấu "thuộc gói" chỉ áp cho dịch vụ đi kèm, vật phẩm. Cổng người thân hiện phần đã gồm trong phí chăm sóc.

---

## BF-02 – Vòng ca chăm sóc hằng ngày

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 0 | Quản lý viện | Lập, sửa mốc sinh hoạt cố định của toàn viện (thức dậy, ngủ trưa…); sửa áp dụng từ ngày hôm sau | Hiển thị trên "Lịch chăm sóc hằng ngày" | 8.2, Q-440 |
| 1 | Trưởng tầng; Hệ thống | **(Sửa 2026-11-22, Q-439, áp dụng từ 2026-11-26 theo Q-453)** Sau khi lịch ca tháng của tầng đã công bố, lập công việc cho cả tháng: bấm "Chép từ kế hoạch" để có bản Nháp theo mục của phiên bản kế hoạch Hiệu lực và phân công của lịch ca, xem, sửa rồi công bố trước ngày đầu tháng. Người cao tuổi vào tầng giữa tháng: thêm từ ngày muộn nhất trong ngày hợp đồng hiệu lực, Hoàn tất tiếp nhận, kế hoạch hiệu lực. Kế hoạch đổi giữa tháng: hệ thống hủy việc Chưa đến hạn của phiên bản cũ từ ngày hiệu lực, báo Trưởng tầng chép lại. Ngày [25] (CFG-M04-14) nhắc nếu chưa công bố; ngày đầu tháng chưa công bố thì báo Quản lý viện. Liều thuốc không thành công việc | Công việc: Nháp → Chưa đến hạn (khi công bố) | BR-M04-01, 03, 25, Q-439, áp dụng từ 2026-11-26 theo Q-453 |
| 2 | Hệ thống | Với bán trú: ngày có lịch đến hiển thị trạng thái có mặt tính theo lịch đến | Có mặt: Chưa đến | 3.4, spec 005 FR-012 |
| 3 | Hành chính, Nhân viên chăm sóc hoặc Điều dưỡng | Điểm danh bán trú đến; công việc đã công bố của người bán trú chỉ Đến hạn trong khoảng có mặt; Trưởng tầng được báo khi người đó có mặt ngoài lịch để thêm công việc phát sinh nếu cần (sửa 2026-11-22, Q-439, áp dụng từ 2026-11-26 theo Q-453) | Có mặt: Chưa đến → Có mặt | UC-28, BR-M04-02, spec 005 FR-013 |
| 4 | Nhân viên chăm sóc, Điều dưỡng | Nhận checklist đầu ca (app và web); tick Hoàn thành, việc cần số liệu thì nhập kết quả theo loại công việc; thẻ người cao tuổi có cảnh báo đang mở mang nhãn "Đang theo dõi", ghi kết quả theo dõi vào cảnh báo (Q-443) | Công việc: Đến hạn → Hoàn thành / Không thực hiện (bắt buộc lý do) | UC-25, UC-26, 8.5, 8.6 |
| 5 | Hệ thống | Hết khung thời gian: chuyển Quá hạn, nhắc người thực hiện. Việc Thường: báo Người phụ trách ca sau CFG-M04-12. Việc Quan trọng: gửi thông báo cho Trưởng tầng (không tạo bản ghi cảnh báo). Việc Bắt buộc: tạo cảnh báo mức Trung bình (BF-06) | Công việc: Quá hạn → Hoàn thành trễ / Không thực hiện | BR-M04-05, 06, Q-31 |
| 6 | Trưởng tầng; Người phụ trách ca | Xử lý việc quá hạn, phân lại việc chung. Người phụ trách ca chỉ ghi thay việc đã Quá hạn | — | UC-27, Q-35 |
| 7 | Trưởng tầng được giao của tầng (hoặc Người phụ trách ca khi Trưởng tầng không có tên trong ca); Hệ thống | Lập danh sách kiểm tra chất lượng: tự chọn công việc Hoàn thành, Hoàn thành trễ của ca, đủ ít nhất [5%] (CFG-M04-11; làm tròn lên, tối thiểu 1); hệ thống chỉ kiểm tra tỷ lệ. Tới mốc CFG-M09-04 trước khi kết ca mà chưa có danh sách thì hệ thống nhắc | Danh sách kiểm tra chất lượng | BR-M04-23, Q-163, Q-306, Q-307 |
| 8 | Trưởng tầng được giao của tầng | Kiểm tra lại, ghi Đạt / Không đạt trước hết ca. Không đạt thì người kiểm tra lập công việc làm lại trong chính ca đó. Hết ca chưa kiểm tra thì mục thành "Quá hạn kiểm tra" và Quản lý viện được báo | — | BR-M04-23 |
| 9 | Hành chính, Nhân viên chăm sóc hoặc Điều dưỡng | Điểm danh bán trú về, qua quy trình đón; công việc sau giờ về chuyển Hủy. Viện đưa về: người đưa về ghi bàn giao tại nơi nhận (BF-12 bước 10) | Có mặt: Có mặt → Đã về (viện đưa về: khi ghi bàn giao) | 14.3, spec 005 FR-019, Q-295 |
| 10 | Người phụ trách ca (Trưởng tầng hoặc Điều dưỡng); Hệ thống | Lập bàn giao khi ca còn công việc chưa đóng hoặc cảnh báo đang mở (bắt buộc; ca không còn gì tồn thì không bắt buộc, Q-441), ghi công việc, cảnh báo còn mở (BF-13 bước 12) | — | BR-M04-07, BR-M09-06 |
| 11 | Người phụ trách ca sau có tên và đủ điều kiện trong đúng ca sau đã xếp; vắng ca hoặc chưa xác nhận thì Trưởng tầng của phạm vi xác nhận thay (Q-441) | Xác nhận bàn giao. Việc Thường vẫn Quá hạn lúc đó tự chuyển Không thực hiện theo ngoại lệ Q-93 | — | UC-53, Q-32, Q-37, Q-93, Q-441, 13.5 |

**Điểm đã làm rõ**

- "Lịch ăn" là **lịch bữa** do feature 011 cung cấp cho từng người (bữa, giờ dự kiến; bỏ suất đặc biệt theo Q-454). Giờ bữa là CFG-M08-04, do Quản lý viện cấu hình.
- "Lịch sinh hoạt" không phải căn cứ lập công việc. Thời khóa biểu cá nhân (8.2) chỉ để xem, tổng hợp từ công việc, liều thuốc, buổi hoạt động và lịch thăm (spec 005 US9).
- **(Bổ sung 2026-11-22, Q-440)** "Lịch chăm sóc hằng ngày" cho người thân, người cao tuổi ghép giờ bữa, buổi hoạt động, mốc sinh hoạt cố định và công việc chăm sóc riêng đã công bố; chỉ xem. Người khỏe bình thường chỉ có lịch sinh hoạt chung.
- Người bán trú quên điểm danh về: cuối ngày Người phụ trách ca được báo mức Trung bình, Trưởng tầng mức Nhẹ; trạng thái có mặt không tự chuyển (spec 005 FR-019).
- Bán trú không qua đêm: đến và về trong cùng ngày. Người bán trú cần ở lại qua đêm phải thuê giường bằng nội trú ngắn ngày (hợp đồng hoặc phụ lục riêng, phân bổ giường theo BF-01 bước 8 → 10); khoảng đó không ghi là bán trú. Giá bán trú theo dịch vụ đăng ký trong hợp đồng.
- **Vận hành ngày của bán trú (lịch cố định + báo vắng / buổi phát sinh):**
  - **Báo vắng bán trú (`FR-060`):** gia đình báo nghỉ vào ngày có lịch đến, Hành chính ghi nhận kèm thời điểm gia đình báo; hệ thống kiểm đủ hạn trước `[24 giờ]` (`CFG-M02-06`) để tính `Vắng có báo` (nếu quá giờ đến `[2 giờ]` chưa điểm danh và không có báo vắng thì thành `Vắng không báo`), làm căn cứ tính tỷ lệ phí vắng (`CFG-M02-05`).
  - **Buổi phát sinh (`3.4`, `Q-140`, `Q-324`):** người bán trú đến vào ngày không có trong lịch cố định vẫn được Hành chính, Nhân viên chăm sóc hoặc Điều dưỡng điểm danh đến trực tiếp ở màn Điểm danh bán trú; buổi này tự đánh dấu là **buổi phát sinh** (không kiểm sức chứa khu nghỉ, tính 100% đơn giá buổi bán trú ngoài giá tháng).
  - **Ngày khu bán trú nghỉ (`FR-060a`):** Hành chính khai báo ngày nghỉ của khu bán trú; buổi có lịch trùng ngày nghỉ tự hủy (`Đã hủy do ngày nghỉ`), không chuyển Vắng không báo và không tính phí.

---

## BF-03 – Lập và công bố thực đơn tuần

Nhân viên bếp lập món ăn, lập một thực đơn chung của cả viện và đổi món; Bác sĩ duyệt (Q-521). Bác sĩ không xác nhận món.

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | Bác sĩ | Ghi dị ứng của người cao tuổi vào hồ sơ sức khỏe; gán chế độ ăn (chế độ ăn, kết cấu, thực phẩm cần tránh) làm ghi chú cho người chăm sóc | Dị ứng (5.2); bản gán (nhóm 2) | 5.2, 12.1, BR-M08-03, Q-454 |
| 1a | Quản lý viện | Quản lý danh mục bữa: sáng, trưa, tối và bữa phụ | Danh mục bữa (nhóm 1) | 12.2, Q-401 |
| 1b | Nhân viên bếp | Tạo món ăn: tên, mô tả, hình ảnh; Đưa vào dùng. Sửa món Hiệu lực áp dụng ngay | Món: Nháp → Hiệu lực | 12.1, Q-454 |
| 2 | Nhân viên bếp; Hệ thống | Lập thực đơn tuần (thứ 2 → chủ nhật) từ các món Hiệu lực: mỗi ngày, mỗi bữa một danh sách món dùng chung cả viện. Hệ thống tự hiện số suất dự kiến mỗi bữa (người cao tuổi, người thân ở lại, Quản lý viện và nhân viên trong ca) và số người cao tuổi theo từng loại dị ứng, không kèm tên. Không kiểm tra độ phủ, lặp món, dị ứng | Thực đơn: Nháp | 12.2, Q-454 |
| 3 | Nhân viên bếp | Gửi duyệt | Nháp → Chờ công bố; Bác sĩ được báo | 12.2, Q-521 |
| 4 | Nhân viên bếp | Rút lại nếu cần sửa | Chờ công bố → Nháp | 12.2 |
| 5 | Bác sĩ | Xem danh sách thực đơn tuần được gửi tới và duyệt: Công bố; hoặc Trả lại kèm lý do, Bếp được báo | Chờ công bố → Công bố (nếu tuần đã bắt đầu: chuyển thẳng Đã áp dụng); hoặc Chờ công bố → Nháp | 12.2, Q-521 |
| 6 | Hệ thống | Tới ngày đầu tuần | Công bố → Đã áp dụng | 12.2 |
| 7 | Nhân viên bếp | Đổi món bằng lệnh có lý do, chỉ dùng món Hiệu lực, hiệu lực ngay; không áp cho bữa đã qua giờ. Bác sĩ được báo; đổi sau thời điểm chốt suất thì thành phát sinh | Thực đơn không bị hủy | BR-M08-08, Q-454 |
| 8 | Bộ lập lịch | Tới [2 ngày] trước ngày đầu tuần (CFG-M08-07) mà chưa có thực đơn Công bố: nhắc Nhân viên bếp; đang Chờ công bố thì báo thêm Bác sĩ | — | BR-M08-16, Q-521 |
| 9 | Mọi người dùng app | Xem thực đơn hôm nay và thực đơn tuần đã công bố, thấy tất cả các món | — | 12.2, Q-454 |

**Điểm đã làm rõ**

- Nhân viên bếp lập thực đơn; Bác sĩ duyệt bằng Công bố hoặc Trả lại (Chờ công bố → Nháp, có lý do). Bếp có Rút lại (Chờ công bố → Nháp) và Hủy (Nháp → Đã hủy) (Q-454).
- Món nấu thế nào do Bếp quyết theo số người cao tuổi theo loại dị ứng; hệ thống không cảnh báo, không chặn (Q-454).

---

## BF-04 – Chuẩn bị và phân phối suất ăn

| Bước | Vai trò | Hoạt động | Trạng thái phiếu / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------------- | ------ |
| 1 | Nhân viên bếp; Hệ thống | Từ mốc [2 giờ] trước bữa (CFG-M08-01), thực hiện lệnh Chốt suất: hệ thống tính sẵn tổng số suất của bữa (người cao tuổi có mặt, người thân ở lại, Quản lý viện và nhân viên có ca bao trùm giờ bữa). Lệnh lập phiếu bữa ăn theo tầng/khu và phiếu nhân viên, mỗi phiếu ghi các món của bữa và số suất. Quá mốc mà chưa chốt thì hệ thống nhắc Nhân viên bếp | Đã chốt | BR-M08-01, 09, Q-306, Q-454 |
| 2 | Nhân viên bếp | Chuẩn bị suất | Đã chốt → Đã chuẩn bị (có phát sinh làm thêm suất thì quay về Đã chốt) | 12.5 |
| 3 | Nhân viên bếp | Xác nhận đã nhận các phát sinh sau thời điểm chốt. Chưa xác nhận trước giờ bữa [30 phút] thì nhắc Bếp | — | BR-M08-13 |
| 4 | Nhân viên bếp | Ghi bản ghi lưu mẫu của bữa: mọi món được nấu, mỗi món một mẫu; món không lưu được thì ghi lý do | Bắt buộc có bản ghi trước bước 5 | BR-M08-15, Q-39, Q-146 |
| 5 | Nhân viên bếp | Giao phiếu và suất tới tầng/khu | Đã chuẩn bị → Đã giao | BR-M08-10 |
| 6 | Người nhận tại tầng | Kiểm đếm, rồi xác nhận nhận hoặc báo sai lệch kèm nội dung | Đã giao → Đã nhận (trạng thái cuối) / Có sai lệch | BR-M08-11 |
| 7 | Nhân viên bếp; Người nhận tại tầng | Bếp ghi cách xử lý (bổ sung, đổi suất, khác); tầng xác nhận lại | Có sai lệch → Đã giao → Đã nhận. Lịch sử sai lệch giữ nguyên | 12.5 |
| 8 | Nhân viên bếp; Người nhận tại tầng | Phát sinh tới sau khi phiếu Đã giao được giao như phần bổ sung, nhận hoặc báo sai lệch riêng | Phiếu không quay lại trạng thái trước | 12.5 |
| 9 | Điều dưỡng; Nhân viên chăm sóc | Phục vụ: đối chiếu ghi chú dị ứng và chế độ ăn trong hồ sơ người cao tuổi trước khi phục vụ; hệ thống không xác nhận suất, không chặn ghi nhận. Người đã ăn món gây dị ứng thì nhân viên ghi nhận sự cố | — | Q-307, BR-M08-14, Q-454 |
| 10 | Hệ thống | Quá giờ bữa [30 phút] (CFG-M08-04) mà phiếu chưa Đã giao: cảnh báo nhẹ cho Trưởng tầng và Bếp | — | BR-M08-12 |

**Điểm đã làm rõ**

- **Người nhận tại tầng** là Trưởng tầng, Điều dưỡng hoặc Nhân viên chăm sóc (kể cả Người phụ trách ca) có phân công tại tầng/khu của phiếu trong ca đang diễn ra. Với phiếu khu bán trú: người thuộc các vai trò đó được phân công tại tầng/khu vực mà khu nghỉ bán trú gắn vào (Q-143, 2.4).
- **Kết cấu thức ăn** lưu trên bản gán chế độ ăn, do Bác sĩ nhập, là ghi chú cho người chăm sóc; không ghi trên phiếu (Q-454).
- **Bỏ suất đặc biệt, món thay thế, món an toàn** (Q-454): mọi suất trong bữa như nhau; dị ứng của từng người được đối chiếu tại tầng khi phục vụ.

---

## BF-05 – Giải phóng giường và khoanh vùng lây nhiễm

Hệ thống không quản lý vệ sinh. Việc dọn giường, phòng và khử khuẩn do viện tổ chức ngoài hệ thống; hệ thống chỉ ghi bước xác nhận giường sẵn sàng.

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | Hệ thống | Một phân bổ giường kết thúc (chuyển giường, kết thúc lưu trú, qua đời, giải phóng sau giữ chỗ) | Giường: Chờ sẵn sàng | BR-M03-06, 09 |
| 2 | Hành chính (hoặc Trưởng tầng) | Có thể tạo phân bổ tương lai cho giường Chờ sẵn sàng, bắt đầu không sớm hơn hạn xác nhận [4 giờ] (CFG-M03-04) | — | 7.2, Q-40 |
| 3 | Trưởng tầng (tầng mình) hoặc Người phụ trách ca của tầng | Xác nhận giường sẵn sàng sau khi giường đã được dọn. Người rời giường thuộc danh sách nghi nhiễm hoặc tiếp xúc: bắt buộc ghi đã khử khuẩn và đã dùng đồ bảo hộ. Quá [4 giờ] chưa xác nhận thì nhắc Trưởng tầng | Giường: Chờ sẵn sàng → Trống; kích hoạt BR-M02-01 | BR-M03-09, 10, UC-74 |
| 4 | Trưởng tầng hoặc Phụ trách bộ phận Chăm sóc | Phát hiện hư hỏng khi dọn giường: gắn hư hỏng với tài sản của giường rồi Báo hỏng hoặc Đưa vào bảo trì (7.7, Q-234); giường đang có người thì hư hỏng mang dấu "chờ chuyển người" (Q-232, Q-235); người báo chọn mức ảnh hưởng, mức "mất an toàn" thì báo Khẩn cấp cho Trưởng tầng và Người phụ trách ca để chuyển giường gấp (Q-245); tầng hết giường Trống phù hợp thì báo thêm Quản lý viện và Hành chính kèm giường Trống ở tầng khác (Q-256) | Tài sản: Hỏng / Đang bảo trì; giường: Đang bảo trì (nếu không có người; phân bổ tương lai chuyển Đã hủy) | BR-M03-13, BR-M03-05, BR-M03-15, BR-M03-18, Q-51, Q-234 |
| 5 | Bác sĩ hoặc Quản lý viện | Đặt khoanh vùng lây nhiễm (một hoặc nhiều tầng, hoặc cả khu vực) | Vùng: Đang khoanh vùng | UC-37, 9.6, Q-69, spec 007 bảng trạng thái vùng |
| 6 | Hệ thống | Chặn thăm mới, hoạt động chung, phân bổ giường mới trong khu. Không sinh công việc khử khuẩn; viện tự tổ chức khử khuẩn | — | BR-M05-11 |
| 7 | Bác sĩ hoặc Quản lý viện | Gỡ khoanh vùng, có lý do; hệ thống bỏ các chặn | Vùng: Đã gỡ | BR-M05-12 |

**Điểm đã làm rõ**

- Giường mang dấu "chờ chuyển người" về Trống thì không được phân bổ, không kích hoạt BR-M02-01 cho tới khi báo hỏng lại hoặc gỡ dấu (Q-235).
- Hư hỏng nhẹ đã sửa tại chỗ: Trưởng tầng (tầng mình) hoặc Quản lý viện gỡ dấu "chờ chuyển người" với lý do "đã sửa tại chỗ", kể cả khi giường vẫn có người.
- Tạm đóng giường không vì hỏng (mùa thấp điểm, thiếu nhân sự): Quản lý viện đặt giường Trống sang Tạm ngừng sử dụng, có lý do; giường không nhận phân bổ, không tính vào giường có thể dùng; Sử dụng lại thì giường qua Chờ sẵn sàng, xác nhận sẵn sàng xong mới về Trống và Hành chính được báo để chọn hồ sơ chờ (BR-M02-01, Q-261).
- Người đặt khoanh vùng và người gỡ khoanh vùng là cùng hai vai trò: Bác sĩ, Quản lý viện.
- Q-40 đã chốt (24.2).

---

## BF-06 – Cảnh báo, leo thang và sự cố

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | Hệ thống; nhân viên | Tạo cảnh báo từ: chỉ số vượt ngưỡng, công việc Bắt buộc quá hạn, liều bỏ lỡ, từ chối thuốc, ăn kém, xu hướng. Cùng người, cùng loại đang mở thì gộp | Cảnh báo: Mới | 9.1, BR-M05-02, 04, BR-M06-03 |
| 2 | Hệ thống | Xác định hạn tiếp nhận: Nhẹ là hết ca hiện tại của tầng; Trung bình là [15 phút] (CFG-M05-01); Khẩn cấp là ngay lập tức | — | 9.3, spec 007 FR-031 |
| 3 | Điều dưỡng phụ trách (cấp 0) | Tiếp nhận. Nhân viên thực hiện công việc nguồn chỉ được thông báo | Mới → Đã tiếp nhận | BR-M05-01, spec 007 FR-033 |
| 4 | Bộ lập lịch | Quá hạn chưa tiếp nhận: lên **cấp 1**, gồm Trưởng tầng của tầng người cao tuổi **và** Bác sĩ trực, được báo đồng thời, một trong hai tiếp nhận là đủ. Tiếp tục quá hạn: lên **cấp 2**, Quản lý viện. Cấp không có người trong ca thì bỏ qua | Mới → Leo thang → Đã tiếp nhận | BR-M05-01, UC-38, Q-71 |
| 5 | Quản lý viện | Ở cấp 2: tiếp nhận rồi giao người phụ trách; không xử lý, không đóng | — | Q-71 |
| 6 | Điều dưỡng, Bác sĩ, Trưởng tầng | Xử lý; đóng kèm kết quả, hoặc chuyển thành sự cố. Cảnh báo SOS của người cao tuổi mà người cao tuổi vẫn bình thường: đóng bằng "Báo nhầm" (chưa gắn sự cố Khẩn cấp), Bác sĩ trực được báo, không cần duyệt. SOS còn lại do Bác sĩ đóng (không có Bác sĩ trực thì Điều dưỡng, Trưởng tầng). Cảnh báo uống nước thiếu, công việc chăm sóc quá hạn (không phải Khẩn cấp): Nhân viên chăm sóc làm xong thì đóng một bước kèm lý do, không cần Tiếp nhận | Đã tiếp nhận → Đang xử lý → Đã đóng / Chuyển sự cố | 9.4 |
| 7 | Mọi nhân viên | Ghi nhận sự cố; kích hoạt quy trình khẩn cấp (miễn kiểm tra phạm vi dữ liệu); hệ thống hiển thị thẻ thông tin khẩn cấp | Sự cố: Mới | UC-35, 36, BR-M05-13, BR-M15-01 |
| 7a | Người có quyền tiếp nhận; Trưởng tầng, Bác sĩ, Quản lý viện | Phân công người xử lý: Điều dưỡng, Trưởng tầng, Bác sĩ tự "Tiếp nhận xử lý", hoặc Trưởng tầng, Bác sĩ, Quản lý viện "Giao người xử lý" cho Điều dưỡng, Trưởng tầng, Bác sĩ có quyền với người cao tuổi, bắt buộc ghi chú. Người được giao nhận thông báo theo mức sự cố. Khi Đang xử lý, Đang theo dõi, người xử lý hiện tại hoặc các vai trò trên giao lại được | Sự cố: Mới → Đang xử lý; dừng leo thang | 9.4, Q-339 |
| 8 | Hệ thống | Sự cố Khẩn cấp: báo đồng thời Bác sĩ trực, Trưởng tầng, Quản lý viện, người liên hệ chính. Không có Bác sĩ trực: báo mọi Bác sĩ đang hoạt động | — | BR-M05-06, Q-74 |
| 9 | Hệ thống | Sự cố ngã: báo Bác sĩ cần đánh giá lại; báo Người phụ trách ca để lập công việc theo dõi sau ngã; báo Bác sĩ (người có quyền Lập, Duyệt kế hoạch chăm sóc) xem xét kế hoạch chăm sóc, Điều dưỡng phụ trách chỉ được báo để biết (Q-491). Không tạo yêu cầu | — | BR-M05-07, BR-M01-02, BR-M04-20, Q-306, Q-307 |
| 10 | Điều dưỡng, Bác sĩ | Cần chuyển viện: xem nguyện vọng khi điều trị, thực hiện lệnh Chuyển viện; chọn thời điểm ("ngay bây giờ" hoặc giờ) và người đi cùng; lệnh tạo bản tóm tắt chuyển viện và in phiếu tóm tắt chuyển viện (PDF) gửi kèm; đính kèm được giấy tờ của bệnh viện (Q-383, Q-384, Q-463) | Người cao tuổi: Điều trị tại bệnh viện | BR-M05-14, Q-307 |
| 10a | Điều dưỡng, Trưởng tầng; Hệ thống | Người cao tuổi về viện: Ghi nhận trở về; sự cố nhận diễn biến hệ thống "Đã về viện", người xử lý sự cố được báo | Người cao tuổi: Đang lưu trú | 5.6, BR-M05-14, Q-463 |
| 10b | Trưởng tầng, Điều dưỡng | Giao việc tiếp theo cho sự cố đang mở bằng công việc phát sinh có căn cứ sự cố; bàn giao ca hiện "Chưa ghi việc tiếp theo" khi chưa có việc nào chưa đóng | — | 9.4, Q-463 |
| 11 | Điều dưỡng, Trưởng tầng hoặc Bác sĩ | Đóng sự cố kèm kết quả. Sự cố mức Nhẹ, Trung bình do Điều dưỡng, Trưởng tầng hoặc Bác sĩ đóng (Q-524). Sự cố Khẩn cấp do Bác sĩ đóng; chỉ khi không có Bác sĩ trực thì Điều dưỡng, Trưởng tầng được đóng | Sự cố: Đã đóng | BR-M05-09 |

**Nhánh ngoại lệ**

| Tình huống | Vai trò | Xử lý | Căn cứ |
| ---------- | ------- | ----- | ------ |
| Nguồn của cảnh báo đang mở đã được xử lý (công việc hoàn thành đúng khung, liều được đính chính Đã dùng hoặc ghi Đã dùng muộn, phiếu đối chiếu được xác nhận) | Hệ thống | Cảnh báo tự chuyển Đã đóng với kết quả "nguồn đã được xử lý" | 9.4, spec 007 FR-032 |
| Nguồn của cảnh báo đã Chuyển sự cố được xử lý | Hệ thống | Cảnh báo giữ Chuyển sự cố; hệ thống thêm diễn biến "nguồn đã được xử lý" vào sự cố và báo người xử lý; sự cố không tự đóng | Q-76 |
| Cảnh báo cùng vụ với sự cố đang mở của cùng người cao tuổi | Điều dưỡng, Trưởng tầng, Bác sĩ | Gắn cảnh báo vào sự cố đó (cảnh báo Khẩn cấp chỉ gắn vào sự cố Khẩn cấp); khác vụ thì tạo sự cố riêng. Hệ thống không tự gộp | 9.4, Q-463 |
| Cảnh báo mức Khẩn cấp | Hệ thống; người tiếp nhận | Không tự tạo sự cố; báo đồng thời Điều dưỡng phụ trách, Người phụ trách ca, Bác sĩ trực, Trưởng tầng. Người tiếp nhận chọn "Kích hoạt khẩn cấp từ cảnh báo" khi cần | 9.4, Q-67 |
| Người cao tuổi bấm nút SOS | Người cao tuổi; Hệ thống; người tiếp nhận | Cảnh báo Khẩn cấp "Người cao tuổi yêu cầu trợ giúp" kèm phòng, giường, nơi tự chọn và tọa độ GPS (gửi lại mỗi [30 giây] CFG-M05-09 tới khi có người tới nơi; trong viện tọa độ chỉ tham khảo). Người tiếp nhận ghi "Đã tới nơi"; người cao tuổi thấy "đang tới", "đã tới" | BR-M05-27, 28, 30, Q-369, Q-373, Q-374 |
| Nhân viên bấm nút hỗ trợ khẩn cấp (app hoặc web) | Nhân viên (ngoài ca vẫn gửi được, Q-463); Hệ thống | Cảnh báo Khẩn cấp "Nhân viên yêu cầu hỗ trợ", được không gắn người cao tuổi, kèm loại sự việc, tầng, nơi, tọa độ nếu có; báo Người phụ trách ca, Bác sĩ trực, nhân viên trong ca cùng tầng. Chuyển sự cố phải chọn người cao tuổi; không liên quan người cao tuổi thì đóng kèm kết quả | BR-M05-29, Q-375 |
| Cần gọi cấp cứu | Người xử lý cảnh báo, sự cố Khẩn cấp | Bấm "Gọi 115": mở trình quay số, ghi mốc gọi cấp cứu và kết quả; màn hiện thông tin để đọc cho tổng đài. Gọi bằng máy khác thì ghi thời điểm bằng tay | BR-M05-31, Q-376 |
| Cảnh báo Trung bình lặp lại [3] lần trong 24 giờ | Hệ thống; người tiếp nhận | Hệ thống báo số lần lặp; người tiếp nhận quyết định có nâng lên mức Khẩn cấp hay không | BR-M05-03, Q-307 |
| Cảnh báo ở cấp 2 vẫn chưa ai tiếp nhận ("đã leo thang tối đa") | Hệ thống | Không leo thang thêm; nhắc lại mức Trung bình cho Quản lý viện và Trưởng tầng của tầng, mỗi khoảng bằng hạn tiếp nhận của mức (CFG-M05-01; mức Nhẹ là hết ca), tới khi có người tiếp nhận | 9.4, Q-248 |
| Sự cố bị "Hủy ghi nhận" | Người được đính chính | Sự cố chuyển Đã hủy. Tác động tự động đã tạo không tự thu hồi; Điều dưỡng phụ trách và Bác sĩ nhận danh sách để đóng bằng lệnh riêng | 9.4, Q-73 |
| Đổi loại sự cố sang Ngã (hoặc lây nhiễm) / khỏi Ngã | Người được đính chính | Sang Ngã: tạo ngay tác động của loại mới. Khỏi Ngã: xử lý như hủy | Q-73 |
| Người cao tuổi chuyển trạng thái cuối khi cảnh báo còn mở | Hệ thống | Dừng leo thang và nhắc; cảnh báo được liệt kê để đóng | spec 007 FR-038 |
| Bác sĩ nhận định người cao tuổi nguy kịch | Bác sĩ; Hệ thống | Ghi dấu nguy kịch; hệ thống tạo cảnh báo Khẩn cấp "nguy kịch – thực hiện nguyện vọng cuối đời", không gộp. Xử lý theo BF-17 | BR-M05-15, Q-213 |
| Sự cố loại "cơ sở vật chất" | Mọi nhân viên; Người phụ trách ca, Trưởng tầng | Có thể không gắn người cao tuổi, bắt buộc chọn địa điểm (tầng/khu vực). Người nhận thông báo và người tiếp nhận là Người phụ trách ca và Trưởng tầng của địa điểm đó | BR-M05-17 |
| Người cao tuổi đang vắng mặt khi có cảnh báo, sự cố | Hệ thống | Tầng để xác định người phụ trách là tầng của giường đang giữ (không còn phân bổ thì tầng của phân bổ gần nhất); hạn tiếp nhận và leo thang không dừng vì vắng mặt | BR-M05-19 |
| Hạ mức sự cố khỏi Khẩn cấp | Hệ thống | Dừng nhắc gọi điện chưa có kết quả | BR-M05-22 |

**Điểm đã làm rõ**

- Bước leo thang "trưởng tầng hoặc bác sĩ" không cần quy tắc chọn người: cả hai được báo cùng lúc, ai tiếp nhận trước là đủ (spec 007 FR-033).
- Cảnh báo mức Nhẹ chưa tiếp nhận khi hết ca: người lập bàn giao ghi vào bàn giao (BR-M05-05, Q-312) và lên một cấp.
- Cảnh báo mức Khẩn cấp không leo thang theo cấp: mọi người nhận được báo đồng thời (Q-67).

---

## BF-07 – Thuốc: đơn, liều và đối chiếu

> **Sửa 2026-12-11 (Q-520), thay các bước 2 (phần toa), 6–9 bên dưới:** viện in Danh sách thuốc đang dùng cho cụ mang đi khám; khi có đơn mới (đơn khám, giấy ra viện, thuốc đang dùng khi vào viện), Bác sĩ hoặc Điều dưỡng **Nhập đơn thuốc mới** một lần cho cả đơn: y lệnh theo đơn cũ ngừng hết, y lệnh mới dùng ngay, y lệnh dùng khi cần theo dặn gia đình chọn Tiếp tục hoặc Ngừng theo ý kiến bác sĩ khám; lô cũ cùng thuốc chuyển sang, lô thuốc bị ngừng Chỉ giữ hộ. Không còn phiếu đối chiếu, 8 tiêu chí, hạn 4 giờ/8 giờ. Trở về từ bệnh viện: y lệnh Tạm dừng tới khi nhập giấy ra viện. BF-01 bước 12 là "Nhập thuốc đang dùng" bằng cùng lệnh.

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | Người thân; Điều dưỡng | **(Sửa 2026-11-28, Q-461)** Viện không kê đơn nội bộ và không cấp thuốc: không còn bước Bác sĩ kê đơn. Thuốc theo toa của cơ sở bên ngoài đi qua luồng Đối chiếu thuốc (bước 7–8); lệnh nhập đơn ngoài phiếu chặn toa bên ngoài, chỉ nhận hướng dẫn của gia đình (Q-487). Thuốc nhẹ dùng khi cần (hạ sốt, giảm đau…) do người nhà chuẩn bị và gửi vào: người đại diện hướng dẫn cách dùng, Điều dưỡng nhập đơn dùng khi cần (PRN) gồm chỉ định, liều, khoảng cách tối thiểu, số lần tối đa mỗi 24 giờ, người hướng dẫn và ngày hướng dẫn; chỉ thuốc không kê đơn, không kiểm soát đặc biệt. Hệ thống kiểm tra trùng hoạt chất và dị ứng; có vấn đề thì cảnh báo, chỉ tiếp tục khi có lý do. Người kê (cơ sở kê bên ngoài hoặc người đại diện) tự chịu trách nhiệm kiểm tương tác thuốc và liều tối đa (hệ thống không kiểm). Đơn nội bộ, nguồn viện có từ trước giữ để xem và ngừng được | Đơn: Hiệu lực (hoặc Chờ hiệu lực nếu bắt đầu sau hiện tại) | UC-39, 11.1, 11.4, BR-M07-05, 06, 23, 33, Q-461, Q-487 |
| 2 | Điều dưỡng | Tiếp nhận thuốc gia đình gửi: kiểm tra Đạt hoặc Không đạt cho 8 tiêu chí (nhãn thuốc, hạn dùng, bao bì, đúng tên người cao tuổi, đúng hoạt chất, đúng hàm lượng, đúng dạng thuốc, điều kiện bảo quản; lưu thành 4 nhóm kiểm tra tiếp nhận). Có mục Không đạt hoặc khác hàm lượng với đơn/danh mục thì không chọn được "Được sử dụng" (chỉ giữ hộ, hoàn trả hoặc hủy). Thuốc mới kèm phiếu đối chiếu không qua bước này: kiểm 8 tiêu chí ngay trên dòng Thêm mới (bước 7–8, Q-511). Thuốc gửi thêm cho đơn đang dùng (cùng thuốc, cùng hàm lượng) đạt 8 tiêu chí thì gắn ngay vào đơn, Được sử dụng, không qua đối chiếu (Q-513); toa tái khám đổi liều thì lập phiếu "Đối chiếu toa ngoài", Bác sĩ chọn Thay đổi liều. **(Q-519)** Thuốc theo toa chưa có đơn luôn vào phiếu đối chiếu (bước 7–8), kể cả khi người cao tuổi chưa có đơn nào; Bác sĩ xác nhận rồi mới dùng, đơn không bắt đầu trước lúc xác nhận | Thuốc gia đình gửi: Chờ đối chiếu → Được sử dụng / Chỉ giữ hộ | UC-44, 11.4, BR-M07-30, Q-511, Q-513, Q-519 |
| 2a | Điều dưỡng; Hệ thống | Thấy thuốc gia đình gửi sắp hết: Điều dưỡng ghi "Báo gia đình sắp hết" kèm ghi chú; hệ thống thông báo người thân (Trung bình). Hệ thống không trừ số lượng theo liều, không tự tính số ngày còn | Lô giữ trạng thái; dùng hết thì Điều dưỡng ghi Đã dùng hết | BR-M07-11, Q-393 |
| 2b | Điều dưỡng | Đơn gắn với thuốc gia đình gửi bị ngừng, người cao tuổi chuyển đi hoặc qua đời, hoặc thuốc hết hạn dùng: ghi "Hoàn trả" hoặc "Hủy" kèm người chứng kiến (một nhân viên khác, hoặc người đại diện nhận trả) và thời điểm; Hủy khi hết hạn dùng chỉ thực hiện khi đã qua ngày hạn dùng và bắt buộc lý do. Hệ thống không tự nhắc, nhưng chặn Kết thúc lưu trú khi còn thuốc đang giữ (BF-10, BF-11) | Đã hoàn trả / Đã hủy theo yêu cầu gia đình / Đã hủy do hết hạn dùng | 11.4, BR-M07-19, 30 |
| 3 | Hệ thống | Lịch thuốc tính các liều từ đơn Hiệu lực loại định kỳ; không lập sẵn bản ghi liều. Bản ghi có khi Điều dưỡng ghi nhận (bước 4). Đơn khi cần (PRN) không có lịch: Điều dưỡng ghi từng lần dùng kèm lý do (bước 4a) | Liều: Chưa đến giờ | BR-M07-01, 04, Q-306 |
| 3a | Điều dưỡng (được phân công người cao tuổi trong ca hoặc phụ trách tạm) | Soạn thuốc rồi ghi "Nhận thuốc" cho liều Đến giờ, Trễ hoặc Hoãn (một lần được cho mọi liều Đến giờ của một người). Hệ thống lưu người nhận, giờ nhận, không hết hạn. Liều đã có người nhận thì Điều dưỡng khác không nhận, không xác nhận được. Người nhận "Trả lại thuốc" được khi chưa có kết quả, bắt buộc lý do. Không áp cho liều Mang theo, PRN, ghi theo báo lại | Liều: đã nhận thuốc (không đổi trạng thái) | BR-M07-26, Q-490 |
| 4 | Điều dưỡng đã Nhận thuốc | Xác nhận liều. Đã dùng, Đã dùng muộn, Từ chối chỉ ghi được khi chính người đó đã Nhận thuốc (bước 3a); Hoãn, Tạm giữ 1 liều, Không thực hiện không cần. Kết quả: Đã dùng; Đã dùng muộn (liều đã Trễ, Hoãn hoặc Bỏ lỡ, ghi giờ thực tế); Hoãn có chủ đích; Tạm giữ 1 liều (chuyển riêng liều đó sang Tạm dừng khi chỉ số bất thường, không ngừng cả đơn, không tính Bỏ lỡ); Từ chối; Không thực hiện. Hoãn, Tạm giữ 1 liều, Từ chối, Không thực hiện bắt buộc lý do. Đơn có chỉ số cần đo trước khi dùng (huyết áp, mạch, đường huyết): phải nhập chỉ số mới ghi được Đã dùng, Đã dùng muộn | Đến giờ → Đã dùng / Hoãn / Từ chối / Không thực hiện; Trễ, Hoãn → Đã dùng muộn; Bỏ lỡ → Đã dùng muộn (bản ghi kèm bản đính chính, Q-327) | UC-41, BR-M07-12, 26, Q-61, Q-427 |
| 4a | Điều dưỡng; Bác sĩ; Hệ thống | Thuốc khi cần (PRN): ghi từng lần dùng kèm lý do (chọn nhanh từ chỉ định gia đình ghi) và chỉ số đơn yêu cầu, hệ thống chặn khi chưa đủ khoảng cách tối thiểu, đã đủ số lần tối đa trong 24 giờ trượt hoặc hết lô dùng được. Đơn có dấu "Cần Bác sĩ đồng ý" hoặc chỉ số không đạt điều kiện thì cần Bác sĩ đồng ý (Điều dưỡng chọn Bác sĩ đã đồng ý, có mặt hoặc qua điện thoại; hệ thống báo Bác sĩ xác nhận lại). Sau mỗi lần dùng báo người thân; có phản ứng thì cảnh báo. Sau [60 phút] chưa ghi hiệu quả thì hệ thống nhắc Điều dưỡng (mức Nhẹ); dùng liên tiếp [3 ngày] thì báo Bác sĩ, người thân đề nghị đi khám (Q-512) | Lần dùng PRN: đã ghi; hiệu quả: đã ghi | UC-42, BR-M07-04, CFG-M07-11, CFG-M07-13, Q-432, Q-512 |
| 5 | Hệ thống | Quá cửa sổ: chuyển Trễ, nhắc. Đơn Thường: quá thêm [30 phút] chuyển Bỏ lỡ, tạo cảnh báo mức Trung bình (BF-06). Đơn Quan trọng về thời gian: quá thêm [15 phút] chuyển Bỏ lỡ, cảnh báo mức Trung bình báo ngay Điều dưỡng phụ trách, Trưởng tầng, Bác sĩ trực. Hoãn có chủ đích không đổi các mốc này | Trễ → Bỏ lỡ | BR-M07-02, 27, CFG-M07-02, 09, Q-429 |
| 6 | Hệ thống | Người cao tuổi trở về từ bệnh viện: mọi đơn cũ chuyển Tạm dừng (liều Chưa đến giờ của đơn Tạm dừng chuyển Tạm dừng); báo Bác sĩ cần đánh giá lại; báo Điều dưỡng phụ trách cần lập phiếu đối chiếu | Đơn: Tạm dừng | 5.6, BR-M07-09 |
| 6a | Bác sĩ; Điều dưỡng (chỉ đơn bên ngoài có căn cứ từ cơ sở kê) | Đơn Quan trọng có trong giấy ra viện: "Tiếp tục tạm", ghi căn cứ là giấy ra viện (đính kèm ảnh), cho tới khi phiếu đối chiếu được xác nhận. Viện không còn đơn nội bộ mới (Q-461); đơn nội bộ cũ chỉ để xem, không Tiếp tục tạm. Liều chạy từ lúc lệnh, liều trước đó giữ Tạm dừng | Đơn: Tạm dừng → Hiệu lực (tạm) | BR-M07-28, Q-413, Q-430 |
| 7 | Điều dưỡng hoặc Bác sĩ | Lập phiếu đối chiếu: hệ thống tự lấy các đơn hiện tại của người cao tuổi để so sánh song song với đơn đối chiếu (kèm nút thêm thuốc mới). Điều dưỡng ghi kết quả đối chiếu từng dòng (Không thay đổi / Có chỉ định tiếp tục / Có chỉ định ngừng / Khác liều lượng / Thuốc mới / Không tìm thấy trong đơn mới / Chưa rõ chỉ định) rồi gửi Bác sĩ (không ghi thời điểm liều cuối tại bệnh viện, Q-516). Bác sĩ được lập trực tiếp, lưu Bản nháp hoặc chọn quyết định từng dòng (Tiếp tục / Ngừng / Thay đổi liều / Thêm mới). Phiếu "theo yêu cầu chuyên môn" do người dùng tự lập, bắt buộc lý do, không tạm dừng đơn và không có hạn [4 giờ] | Phiếu: Mở / Bản nháp → Chờ xác nhận | 11.5, UC-43, BR-M07-05, 25, 29, Q-340, Q-411, Q-431 |
| 8 | Bác sĩ | Xác nhận phiếu: Bác sĩ xem ghi nhận của Điều dưỡng, chọn quyết định cuối cùng cho tất cả dòng thuốc (Tiếp tục / Ngừng / Thay đổi liều / Thêm mới), nhập kết luận chuyên môn và xác nhận. Chỉ Bác sĩ xác nhận (Điều dưỡng không); Bác sĩ được tự xác nhận phiếu do mình lập, không áp quy tắc hai người. Nếu thiếu hoặc cần chỉnh sửa thì Trả lại phiếu do Điều dưỡng gửi (bắt buộc lý do) về Mở. Có thể hủy phiếu Mở, Bản nháp, Chờ xác nhận kèm lý do (Q-447). **(Q-511)** Dòng Thêm mới thuốc gia đình gửi chưa gắn lô phải có kết quả 8 tiêu chí (ghi khi lập dòng hoặc khi Bác sĩ xác nhận), kèm số lượng, đơn vị, hạn dùng nếu có; xác nhận phiếu thì hệ thống tạo lô thuốc kèm lệnh: Đạt hết thì Được sử dụng gắn đơn mới, có mục Không đạt thì Chỉ giữ hộ. Lô có ngay ở tab Tiếp nhận thuốc, Điều dưỡng không tiếp nhận lại. Thay đổi liều: lô đang dùng của đơn cũ gắn sang đơn thay thế | Phiếu: Chờ xác nhận / Bản nháp → Đã xác nhận / Mở (Trả lại) / Đã hủy; lịch thuốc chạy lại; lô thuốc của dòng Thêm mới: Được sử dụng / Chỉ giữ hộ | 11.5, Q-55, Q-411, BR-M07-29, Q-431, Q-447, Q-511 |
| 9 | Hệ thống | Quá [4 giờ] chưa đối chiếu: tạo cảnh báo mức Trung bình. Quá [8 giờ]: báo thêm Trưởng tầng và Quản lý viện (mức giữ Trung bình, vì hệ thống chỉ có ba mức độ) | — | BR-M07-09, 29, CFG-M07-05, 10 |
| 10 – 12 | *(Bỏ 2026-11-28, Q-461)* | Viện không cấp thuốc nên không còn yêu cầu mua sắm loại "thuốc", duyệt, ghi đã mua và lần tiếp nhận thuốc cung ứng. Thuốc sắp hết thì Điều dưỡng báo gia đình (bước 2a), người thân tự mua bổ sung | — | BR-M07-24, 32, Q-461 |

**Nhánh ngoại lệ**

| Tình huống | Vai trò | Xử lý | Căn cứ |
| ---------- | ------- | ----- | ------ |
| Tầng/khu vực không có Điều dưỡng nào có ca | Hệ thống; Trưởng tầng, Quản lý viện | Báo ngay Trưởng tầng và Quản lý viện mức Trung bình (hệ thống chỉ có ba mức độ), kèm danh sách liều sắp tới giờ. Quản lý viện chỉ định một Điều dưỡng đang có ca ở tầng khác phụ trách tạm; người được chỉ định xác nhận được liều của tầng đó, quyền hết khi hết ca của tầng được chỉ định. Không ai ngoài Điều dưỡng được xác nhận liều | BR-M07-21, 31, Q-436 |
| Người cao tuổi chưa được phân công Điều dưỡng trong ca, tầng không có Điều dưỡng phụ trách tạm, mà liều định kỳ sắp tới giờ trong [30 phút] | Hệ thống; Trưởng tầng | Báo Trưởng tầng một cảnh báo mức Trung bình; mỗi người cao tuổi mỗi ca báo một lần. Trưởng tầng phân công Điều dưỡng, hoặc Quản lý viện chỉ định phụ trách tạm | BR-M07-34, CFG-M07-12, Q-489 |
| Hai bản ghi ngoại tuyến cho cùng một liều | Hệ thống | Bản tới trước đóng liều, bản sau bị từ chối; cả hai đều Đã dùng thì tạo cảnh báo Trung bình "nghi dùng trùng liều" (BF-06) | BR-M07-20 |
| Hủy thay đổi liều chưa có hiệu lực | Người có quyền ngừng đơn | Ngừng đơn thay thế còn Chờ hiệu lực; đơn cũ tiếp tục | BR-M07-15 |
| Thuốc đang dùng khi tiếp nhận đổi sau khi đã lập phiếu đối chiếu tiếp nhận | Hệ thống | Phiếu còn Mở: báo người thực hiện để thêm dòng thuốc mới, đánh dấu dòng thuốc đã bỏ. Phiếu Chờ xác nhận hoặc Đã xác nhận: không tự đổi, báo người thực hiện và người xác nhận | BR-M07-22 |
| Người cao tuổi vắng mặt (nằm viện, về nhà, đi ngoài viện) | Hệ thống | Liều trong thời gian vắng ở Tạm dừng hoặc Mang theo, không thành Bỏ lỡ, không cảnh báo, không tính phí | 11.2, BR-M07-03, 14, Q-433 |

**Điểm đã làm rõ**

- **Nhận thuốc bắt buộc, bỏ Liều chung của tầng (Q-490, 2026-11-29; thay cập nhật 2026-11-26):** Chỉ Điều dưỡng được phân công chăm sóc người cao tuổi trong ca (hoặc Điều dưỡng phụ trách tạm của tầng) mới được ghi "Nhận thuốc" (bước 3a) và xác nhận liều; Đã dùng, Đã dùng muộn, Từ chối phải do chính người đã Nhận thuốc ghi, người khác không nhận, không ghi được liều đã có người nhận. Nhận liều cũ (tự hết sau 15 phút, CFG-M07-08) không còn dùng. Backend chặn xác nhận trùng.
- Hệ thống không kiểm tra tương tác thuốc – thuốc và liều tối đa (BR-M07-23); bước 1 chỉ kiểm tra trùng hoạt chất và dị ứng. Người kê đơn chịu trách nhiệm kiểm tương tác và liều tối đa (Q-437).
- Hệ thống chỉ có ba mức độ cảnh báo (Nhẹ, Trung bình, Khẩn cấp; 9.3, Q-113), không có mức "Cao": liều Bỏ lỡ của đơn Quan trọng, phiếu đối chiếu quá 8 giờ và tầng không có Điều dưỡng đều giữ mức Trung bình, khác biệt thể hiện ở mốc thời gian và người nhận (Q-429, Q-431, Q-436).
- Hệ thống không tự lập phiếu đối chiếu "theo yêu cầu chuyên môn" (Q-306, Q-307, Q-340).
- Thuốc gây nghiện, hướng thần: sổ theo dõi, đếm số lượng còn, người chứng kiến quản lý ngoài hệ thống theo quy định của Bộ Y tế; hệ thống chỉ ghi liều (BR-M07-32, Q-63).
- **Viện không cấp thuốc, không kê đơn nội bộ (Q-461, 2026-11-28):** thuốc luôn do gia đình gửi. Thuốc theo toa của cơ sở bên ngoài: Điều dưỡng ghi, Bác sĩ xác nhận qua phiếu đối chiếu (bước 7–8), Bác sĩ không tự kê. Thuốc nhẹ không có toa: Điều dưỡng nhập đơn dùng khi cần theo hướng dẫn của người đại diện (bước 1), Bác sĩ không duyệt từng lô, trở về từ bệnh viện thì đơn Tạm dừng như mọi đơn (bước 6). Việc Điều dưỡng cho dùng thuốc không có y lệnh Bác sĩ cần đối chiếu pháp lý (24.4). *(Sửa 2026-12-08, Q-512)* Đơn dùng khi cần chỉ lập theo hướng dẫn của gia đình (Bác sĩ hoặc Điều dưỡng ghi, ghi được ngay khi tiếp nhận thuốc); Bác sĩ không kê đơn mà xác nhận an toàn từng lần dùng khi đơn yêu cầu hoặc chỉ số không đạt điều kiện.
- Người thực hiện và người xác nhận phiếu đối chiếu đã có quy định ở 11.5 (Q-55), áp như nhau khi tiếp nhận (BF-01 bước 12) và khi trở về từ bệnh viện. Sơ đồ có thể vẽ đủ các bước lập, xác nhận và chạy lại lịch thuốc.

---

## BF-08 – Điều chỉnh hợp đồng (trước đây: Thay đổi lưu trú; yêu cầu điều chỉnh và phụ lục hợp đồng)

Tên hiển thị "Điều chỉnh hợp đồng" (Q-425, chủ dự án chốt 2026-11-21; trước đây gọi là "Thay đổi lưu trú"): yêu cầu gồm loại lưu trú, mức chăm sóc, dịch vụ, thời hạn, loại phòng, lịch đến, kết quả là phụ lục hợp đồng. Loại thay đổi "Giường" đổi tên hiển thị thành "Loại phòng" (Q-445). Tên trong mã, API, mã loại yêu cầu (`M02.RESIDENCY_CHANGE`) giữ nguyên.

Khởi phát: người đại diện đề nghị thay đổi, Bác sĩ đánh giá lại ra mức chăm sóc khác, hoặc viện cần đổi người cao tuổi sang loại phòng khác. Kết thúc: yêu cầu Đã áp dụng, Từ chối, Hủy, Được thay thế hoặc Áp dụng không thành; kế hoạch chăm sóc đã được xem xét. Chuyển giường trực tiếp (7.4), tạm vắng (6.7) và đánh giá lại chỉ đổi nhu cầu chăm sóc không đi qua luồng này.

**Tóm tắt dễ hiểu (theo code hiện tại, 2026-11-27)**

Gia đình muốn đổi gì đó trong hợp đồng đang hiệu lực (ví dụ lên mức chăm sóc cao hơn, thêm dịch vụ, gia hạn). Viện làm theo 5 chặng:

1. **Lập yêu cầu (bước 1):** Hành chính lập, hoặc Bác sĩ lập nháp (Bác sĩ không tự gửi duyệt), hoặc người đại diện gửi từ app. Hệ thống tự điền giá trị trước đổi và chi phí tăng giảm bao nhiêu.
2. **Hỏi ý gia đình (bước 1a, 1b, 1c):** Hành chính hỏi người đại diện (gọi điện, gặp, hoặc gửi xác nhận trên app) và ghi lại. Ghi thêm ý kiến của chính người cao tuổi nếu có. Thiếu xác nhận người đại diện thì không gửi duyệt được; thiếu ý kiến người cao tuổi thì chỉ bị cảnh báo.
3. **Duyệt (bước 2, 3):** Quản lý viện duyệt, từ chối hoặc trả về nháp để sửa. Hành chính không duyệt (Q-492).
4. **Ký phụ lục (bước 3a):** sau khi duyệt, hệ thống tạo phụ lục. Hành chính hẹn người đại diện lên ký, rồi ghi nhận đã ký (ngày ký, người ký, bản scan).
5. **Có hiệu lực (bước 4 → 6):** tới ngày hiệu lực hệ thống tự áp dụng vào hợp đồng và báo người đại diện. Nếu là đổi mức chăm sóc hoặc thêm, bớt dịch vụ (Q-526), Bác sĩ được báo xem xét kế hoạch chăm sóc; Điều dưỡng chỉ nhận thông báo để biết (Q-491).

**Không còn "thay đổi nhỏ" (Q-492, chủ dự án chốt 2026-12-01):** mọi thay đổi, kể cả chỉ bớt một dịch vụ thuộc gói, đều phải có người đại diện xác nhận, Quản lý viện duyệt và ký phụ lục, vì bớt dịch vụ là giảm quyền lợi của gia đình dù phí gói giữ nguyên. Người đại diện không lập loại Dịch vụ qua cổng (không biết nên dùng hay bớt dịch vụ nào); dịch vụ chăm sóc chỉ đổi qua loại Mức chăm sóc.

**Hai điều cần nhớ:** (a) chăm sóc theo mức mới ngay khi Bác sĩ đánh giá lại, nhưng phí vẫn tính theo mức cũ tới ngày phụ lục áp dụng; (b) chỉ người đại diện hiện hành mới xác nhận và ký được, nếu người cao tuổi chưa có người đại diện thì chưa lập tiếp được (xem nhánh ngoại lệ).

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 0 | Bác sĩ; Hệ thống | Bác sĩ xác nhận lần đánh giá lại ra mức chăm sóc khác. Hệ thống báo ngay người có quyền Duyệt kế hoạch chăm sóc (Bác sĩ) để xem xét kế hoạch theo tình trạng mới, không chờ phụ lục, và báo Điều dưỡng phụ trách để biết; báo Hành chính lập yêu cầu đổi mức (bước 1). Chăm sóc theo đánh giá; mức của hợp đồng, dịch vụ chăm sóc và đơn giá đổi theo phụ lục. Trong lúc chờ phụ lục, chi phí tính theo mức cũ của hợp đồng | Mức của hợp đồng giữ nguyên tới bước 4 | BR-M01-03, BR-M04-20, Q-306, Q-423 |
| 1 | Hành chính, Bác sĩ; Người đại diện | Lập yêu cầu thay đổi: loại lưu trú, mức chăm sóc, dịch vụ, thời gian, loại phòng (chọn loại phòng khác loại phòng của hợp đồng, kèm giường trống thuộc loại đó để giữ trước; Q-445); ngày hiệu lực mong muốn; lý do. Đánh giá lại ra mức khác thì Hành chính lập yêu cầu đổi mức, chưa lập thì được nhắc mỗi [1 ngày] (CFG-M03-02) tới khi lập hoặc có quyết định ở nhánh "Gia đình không đồng ý đổi mức"; yêu cầu đổi mức chăm sóc chưa áp dụng trước đó chuyển Được thay thế. Người đại diện gửi qua cổng thì yêu cầu ở Nháp để Hành chính hoàn thiện (không lập loại Dịch vụ, Q-492). Bác sĩ lập thì yêu cầu ở Nháp, Hành chính được báo; Bác sĩ không tự gửi duyệt | Yêu cầu: Nháp | UC-13, 6.6, BR-M01-03, Q-306 |
| 1a | Hành chính (hoặc Quản lý viện) | Yêu cầu do Hành chính hoặc Bác sĩ lập: xác nhận ý định thay đổi với người đại diện (gặp trực tiếp, gọi điện hoặc tin nhắn), ghi cách xác nhận, ngày xác nhận và đính kèm bằng chứng; thiếu thì không gửi duyệt được. Xác nhận này dùng để gửi duyệt, không thay phụ lục đã ký ở bước 3a | Yêu cầu: Nháp (đã có xác nhận) | Q-415 |
| 1b | Hành chính; Người đại diện | Thay cho 1a khi gia đình dùng ứng dụng: Hành chính gửi người đại diện xác nhận; người đại diện xem loại thay đổi, giá trị trước, giá trị mới, ảnh hưởng chi phí, ngày hiệu lực rồi Đồng ý hoặc Không đồng ý kèm lý do. Đồng ý thì Hành chính gửi duyệt; Không đồng ý thì Hành chính sửa, hủy hoặc xử lý theo nhánh "Gia đình không đồng ý đổi mức". Quá [48 giờ] (CFG-M15-05) chưa trả lời thì nhắc người đại diện và báo Hành chính liên hệ trực tiếp, một lần, không tự hủy | Lần gửi xác nhận: Chờ người đại diện → Đồng ý / Không đồng ý / Bị thay thế; yêu cầu vẫn ở Nháp | Q-416 |
| 1c | Hành chính, Điều dưỡng, Bác sĩ | Ghi ý kiến của chính người cao tuổi về thay đổi, có nguồn (người cao tuổi tự nói hoặc nhân viên ghi nhận khi người cao tuổi không diễn đạt được); ý kiến người cao tuổi và người đại diện là hai mục riêng. Không chặn gửi duyệt: chưa có ý kiến thì cảnh báo; ý kiến "Không đồng ý" thì gửi duyệt bắt buộc lý do. | Ý kiến người cao tuổi: đã ghi / chưa ghi | 1.3, BR-M01-14, BR-M01-15, Q-347, Q-348, Q-417 |
| 1d | Hành chính; Hệ thống | Gửi duyệt. Hệ thống kiểm đủ xác nhận (1a hoặc 1b). Sửa phần thực chất (loại thay đổi, giá trị mới, ngày hiệu lực, giường, lịch đến, dịch vụ) sau khi đã xác nhận thì phải xác nhận lại; áp cả cho yêu cầu người đại diện tự gửi qua cổng khi Hành chính đổi phần thực chất | Yêu cầu: Nháp → Chờ duyệt | 6.6, Q-418 |
| 2 | Bộ lập lịch | Quá [48 giờ] chưa duyệt: nhắc người duyệt. Quá [96 giờ]: báo Quản lý viện. Không tự hủy | — | 6.6, CFG-M15-05, 06 |
| 3 | Quản lý viện | Duyệt, Từ chối kèm lý do, hoặc Trả về nháp kèm lý do khi muốn sửa nội dung (không sửa trực tiếp; trả về thì xác nhận cũ bị bỏ). Hệ thống kiểm điều kiện của từng loại thay đổi và chặn khi đã có yêu cầu cùng loại Đã duyệt (chờ hiệu lực). Người lập có quyền duyệt loại yêu cầu đó thì được tự duyệt, bắt buộc lý do. Từ chối thì người lập và người đại diện được báo. Duyệt thì mọi người đại diện hiện tại được báo mức Nhẹ, không kèm giá: yêu cầu đã duyệt, phụ lục cần chữ ký mới có hiệu lực, Hành chính sẽ liên hệ hẹn ngày ký (bổ sung 2026-12-03) | Đã duyệt (chờ hiệu lực) / Từ chối / Nháp. Duyệt: phụ lục Chờ ký; đổi giường thì giữ giường từ ngày hiệu lực | UC-14, 6.6, Q-10, Q-338, Q-419 |
| 3a | Người đại diện, Hành chính | Ký phụ lục: Hành chính in phụ lục (giá trị trước, giá trị sau, đơn giá, ngày hiệu lực), người đại diện ký; Hành chính ghi nhận đã ký (ngày ký, người đại diện ký, bản scan). Ngày hiệu lực thực tế là ngày muộn nhất trong ngày mong muốn, ngày duyệt, ngày ký; không tính lùi. Chưa ký thì Hành chính được nhắc mỗi [1 ngày] (CFG-M02-17) | Phụ lục: Chờ ký → Chờ hiệu lực | Bộ luật Dân sự 2015 Điều 421; 6.3; Q-420 |
| 4 | Bộ lập lịch | Tới ngày hiệu lực của phụ lục Chờ hiệu lực: áp dụng trong cùng một lần: đổi mức chăm sóc của hợp đồng, đổi dịch vụ chăm sóc sang dịch vụ của mức mới, đổi đơn giá từ ngày hiệu lực, đổi loại phòng và chuyển sang giường đã giữ, đổi ngày kết thúc, đổi dịch vụ đăng ký. Bỏ lỡ ngày thì áp dụng bù ở lần chạy kế tiếp. Điều kiện không còn thỏa thì Áp dụng không thành. Phụ lục còn Chờ ký thì không áp dụng, chờ bước 3a | Yêu cầu: Đã áp dụng / Áp dụng không thành. Phụ lục: Đã áp dụng / Không áp dụng | BR-M02-04, Q-11 |
| 4a | Hệ thống | Báo mọi người đại diện (mức Nhẹ; loại thay đổi, ngày hiệu lực, không kèm giá) khi phụ lục Đã áp dụng. Áp dụng không thành thì báo người duyệt, người lập và người đại diện kèm lý do | — | Q-11, Q-422 |
| 5 | Hệ thống | Báo người có quyền Duyệt kế hoạch chăm sóc (Bác sĩ) xem xét kế hoạch và lưu yêu cầu xem xét (hiện trong hàng chờ của màn Kế hoạch chăm sóc), trừ khi đã có phiên bản kế hoạch lập sau lần báo ở bước 0. Phụ lục thêm, bớt dịch vụ thì luôn báo, nguồn "phụ lục thêm, bớt dịch vụ" (Q-526). Không có hạn | Yêu cầu xem xét: Đang mở | BR-M04-20, Q-423, Q-457, Q-526 |
| 6 | Bác sĩ (người có quyền Lập, Duyệt kế hoạch chăm sóc) | Bác sĩ quyết định sửa kế hoạch hay giữ kế hoạch hiện hành (giữ thì chọn "Không cần thay đổi" kèm lý do, yêu cầu đóng; Q-457); sửa thì bấm "Sửa kế hoạch" (hệ thống chép nội dung hiện hành) rồi gửi duyệt. Điều dưỡng chỉ nhận thông báo, không quyết định, không bấm được hai lệnh này (Q-491). Việc gấp trước khi bản sửa có hiệu lực thì dùng công việc phát sinh | Bản sửa: Nháp → Chờ duyệt → Chờ hiệu lực → Hiệu lực từ ngày hôm sau ngày duyệt | BR-M04-19, Q-34, Q-456 |
| 7 | Người lập, Hành chính, Quản lý viện; Người đại diện | Hủy yêu cầu, bắt buộc lý do. Nháp: người lập, Hành chính. Chờ duyệt: người lập, Hành chính, Quản lý viện. Người đại diện chỉ hủy yêu cầu do mình gửi. Đã duyệt (chờ hiệu lực): người duyệt. Phụ lục Chờ ký, Chờ hiệu lực chuyển Đã hủy, giữ giường (nếu có) bị hủy. Người đại diện được báo | Yêu cầu: Hủy. Phụ lục: Đã hủy | 6.6, Q-421 |

**Nhánh ngoại lệ**

| Tình huống | Vai trò | Xử lý | Căn cứ |
| ---------- | ------- | ----- | ------ |
| Gia đình không đồng ý đổi mức chăm sóc mà Bác sĩ đánh giá là cần | Hành chính; Bác sĩ | Hành chính ghi quyết định cho lần đánh giá lại: (a) giữ mức cũ của hợp đồng, kèm thỏa thuận lựa chọn có rủi ro đang hiệu lực (Bác sĩ đã xác nhận) và ngày xem lại; viện vẫn chăm sóc theo tình trạng thực; dừng nhắc CFG-M03-02; tới ngày xem lại thì nhắc Bác sĩ và Hành chính; (b) rời viện: dừng nhắc, Hành chính lập hồ sơ kết thúc lưu trú (BF-10). Đánh giá lại mới thì quyết định cũ hết tác dụng | 8.1, Q-349, Q-424 |
| Người đại diện Không đồng ý ở 1b với thay đổi khác | Hành chính | Sửa rồi gửi lại, hoặc hủy (bước 7) | Q-416 |
| Người đại diện không ký phụ lục sau khi đã xác nhận ý định | Hành chính; Quản lý viện | Phụ lục giữ Chờ ký, Hành chính được nhắc mỗi [1 ngày] (CFG-M02-17); quá [7 ngày] (CFG-M02-18) từ ngày duyệt thì báo Quản lý viện. Gia đình đổi ý thì hủy (bước 7); với đổi mức chăm sóc thì xử lý như dòng đầu | Q-420 |
| Người cao tuổi chưa có người đại diện hiện hành (chưa khai, đã chấm dứt) | Hành chính; Hệ thống | Chưa hỗ trợ: không gửi người đại diện xác nhận trên ứng dụng (1b) và không ghi nhận phụ lục đã ký (3a) được, vì người xác nhận và người ký phải là người đại diện hiện hành vào ngày xác nhận, ngày ký. Hành chính cập nhật người đại diện ở hồ sơ trước khi lập tiếp | Q-415, Q-420 |
| Có nhiều người đại diện | Người đại diện; Hệ thống | Một người đại diện hiện tại xác nhận và ký là đủ; người đại diện khác được báo mức Nhẹ khi yêu cầu được gửi duyệt và khi phụ lục được áp dụng | Q-422 |
| Đánh giá lại mới ra mức khác khi yêu cầu đổi mức chưa áp dụng | Hệ thống; Hành chính | Yêu cầu cũ chuyển Được thay thế, phụ lục cũ (nếu có) Không áp dụng; Hành chính được báo lập yêu cầu mới | 6.6, BR-M01-03 |
| Viện phải chuyển giường gấp vì lý do vận hành hoặc an toàn | Hành chính, Trưởng tầng | Chuyển giường trực tiếp theo 7.4, không qua BF-08. Giường mới đơn giá cao hơn: tới khi phụ lục đổi phòng được áp dụng, phí tính theo đơn giá cũ; thấp hơn thì tính giá mới từ ngày chuyển. Hành chính lập yêu cầu đổi phòng nếu người cao tuổi ở lâu dài tại giường mới | 7.4, Q-306, Q-424 |
| Người cao tuổi chuyển trạng thái cuối khi yêu cầu chưa áp dụng | Hệ thống | Yêu cầu Nháp, Chờ duyệt chuyển Hủy; Đã duyệt chuyển Áp dụng không thành; phụ lục Chờ ký, Chờ hiệu lực chuyển Không áp dụng | 6.6 |
| Chuyển sang giường khác cùng loại phòng của hợp đồng | Hành chính, Trưởng tầng | Không qua BF-08: dùng Chuyển giường trực tiếp (7.4), hiệu lực ngay, không lập yêu cầu, không ký phụ lục, vì hợp đồng ghi loại phòng và đơn giá, không ghi giường cụ thể. Yêu cầu loại "Loại phòng" chọn giường cùng loại phòng bị hệ thống chặn | 7.4, Q-445 |
| Đổi loại lưu trú từ bán trú sang nội trú | Hành chính; Hệ thống | Yêu cầu kèm giường mới. Khi phần nội trú có hiệu lực, Hành chính được nhắc lập khai báo tạm trú, lưu trú "Cần khai báo" như BF-01 bước 15a | BR-M02-11, Q-286, Q-336 |

**Điểm đã làm rõ**

- Chăm sóc và hợp đồng tách nhau (bước 0): chăm sóc theo tình trạng thực từ lúc Bác sĩ đánh giá lại; mức của hợp đồng, dịch vụ chăm sóc và đơn giá chỉ đổi khi phụ lục được áp dụng. BR-M02-04 không tạo phiên bản kế hoạch tự động.
- Đánh giá lại chỉ đổi nhu cầu chăm sóc (mức giữ nguyên) không đi qua luồng này; Điều dưỡng phụ trách vẫn được báo như bước 0.
- Xác nhận ở 1a, 1b là xác nhận ý định để gửi duyệt; phụ lục đã ký ở 3a là căn cứ để áp dụng.
- Hai lần có mục đích khác nhau: xác nhận ở 1a, 1b là hỏi ý người đại diện để Quản lý viện biết gia đình đồng ý trước khi duyệt; ký phụ lục ở 3a là hẹn người đại diện lên ký chứng từ sau khi duyệt.
- Người duyệt không sửa nội dung yêu cầu; muốn sửa thì Trả về nháp, để nội dung gia đình đã xác nhận và ký trùng nội dung được áp dụng.
- Ý kiến người cao tuổi không chặn luồng, như BF-01; quyết định cuối thuộc người có thẩm quyền theo BR-M01-15.
- **Bán trú và đổi lịch đến (`BR-M02-16`):** lịch đến trong hợp đồng bán trú là lịch cố định hằng tuần; nghỉ lẻ ngày hoặc đi thêm ngày lẻ xử lý qua **Báo vắng bán trú** hoặc **Buổi phát sinh** ở BF-02 mà không sửa hợp đồng. Chỉ khi đổi lịch đến cố định mới lập yêu cầu điều chỉnh loại **Lịch đến** (lịch mới không được trùng lịch hiện tại và không trùng thứ/ngày giữa các dòng). Yêu cầu đổi **Loại lưu trú** không được chọn trùng loại lưu trú hiện hành của hợp đồng.

---

## BF-09 – Chốt chi phí kỳ

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | Hành chính; Hệ thống | Lập khoản theo sự kiện: mỗi khoản tham chiếu một sự kiện tính phí (bảng 15.2) làm bản ghi nguồn; đơn giá theo hợp đồng hoặc phiên bản đơn giá. Hệ thống không gợi ý khoản; sự kiện ngoài thời gian tính phí không lập được khoản. Phí lưu trú của ngày đã kết thúc do hệ thống tự lập mỗi ngày (sửa 2026-11-29) | Khoản: Nháp | BR-M11-01; 15.2, Q-306, Q-307 |
| 2 | Hành chính | Lập khoản nhập tay, mua hộ, điều chỉnh (bắt buộc lý do) | Khoản: Nháp | BR-M11-04, UC-63 |
| 3 | Hệ thống; Hành chính | Hủy khoản Nháp: hệ thống hủy khi bản ghi nguồn bị hủy hoặc khoản nằm ngoài thời gian tính phí; Hành chính hủy khoản do chính mình lập | Nháp → Đã hủy | spec 010 bảng trạng thái khoản, BR-M11-05 |
| 4 | Hành chính | Kiểm tra từng bảng, hoặc chọn nhiều bảng rồi kiểm tra mọi khoản Nháp của các bảng đó một lệnh (khoản thiếu đơn giá bị bỏ qua kèm lý do) (được Bỏ kiểm tra khi bảng còn Đang mở) | Nháp → Đã kiểm tra | 15.6, UC-61 |
| 5 | Quản lý viện | Duyệt riêng từng khoản nhập tay, mua hộ, điều chỉnh. Khoản theo sự kiện được duyệt hàng loạt, hoặc duyệt cùng lệnh chốt ở bước 7; được duyệt khi bảng Đang mở hoặc Chờ chốt | Đã kiểm tra → Đã duyệt | 15.6, sửa 2026-12-03 |
| 6 | Hành chính | Gửi chốt bảng chi phí của từng người cao tuổi, hoặc chọn nhiều bảng rồi gửi chốt một lệnh (bảng không đủ điều kiện được bỏ qua kèm lý do, không chặn các bảng khác) | Bảng: Đang mở → Chờ chốt. Bảng thường kỳ này so với kỳ liền trước: tổng tăng quá CFG-M11-03 thì Hành chính được cảnh báo kèm ba loại tăng nhiều nhất | Q-131, BR-M11-07 |
| 7 | Quản lý viện | Chốt hoặc trả lại, được chốt nhiều bảng một lệnh kèm tổng đã xem (tổng đổi thì bảng đó bị bỏ qua, phải tải lại) (chọn từng khoản trả về Nháp, bảng về Đang mở; trả lại thì làm từng bảng). Mọi bảng (thường, kỳ cuối, bổ sung): lệnh "Duyệt và chốt" duyệt luôn khoản theo sự kiện Đã kiểm tra (ghi người duyệt, lịch sử, nhật ký như lệnh Duyệt) rồi chốt. Không chốt được khi còn khoản Nháp, khoản nhập tay, mua hộ, điều chỉnh chưa duyệt riêng, khoản thiếu đơn giá, khoản vượt số đã đồng ý chưa duyệt kèm lý do, hoặc khoản do chính người chốt kiểm tra | Bảng: Chờ chốt → Đã chốt. Khoản: Đã duyệt → Đã chốt | BR-M11-06, BR-M11-08, UC-62, Q-467 (mở rộng cho mọi bảng 2026-12-03) |
| 8 | Hệ thống | Mọi bảng của kỳ đã chốt | Kỳ của viện: Đã chốt. Hạn chốt là CFG-M11-01 | 15.6, Q-132 |
| 9 | Kế toán | Tải file Excel/CSV cho kế toán: toàn bộ bảng đã chốt của kỳ, hoặc chỉ bảng chưa từng xuất | Lần xuất được ghi | UC-64, 23, spec 010 FR-039 |
| 10 | Hệ thống; Hành chính | Sai sót sau chốt: hệ thống báo Hành chính; Hành chính lập khoản điều chỉnh ở bảng chưa chốt hoặc bảng bổ sung, đi lại vòng đời từ bước 4 | — | BR-M11-05, Q-306 |
| 11 | Hệ thống | Ngay khi một bảng (thường hoặc bổ sung) Đã chốt: tạo giao dịch "thanh toán bảng chi phí" trừ vào số dư (BF-16) | Số dư giảm (tăng nếu tổng bảng âm) | BR-M11-11, Q-211 |
| 12 | Kế toán | Phát hành phiếu báo phí (PDF, Excel) cho bảng Đã chốt; người thân có quyền xem chi phí được báo và tải trên cổng | Phiếu báo phí: số liên tục | UC-100, BR-M11-21, Q-378 |

**Điểm đã làm rõ**

- Người "Chốt" là **Quản lý viện** (Q-131, chú thích ¹⁷ của Phụ lục 27).
- Chỉ **Kế toán** tải file cho kế toán (Q-212); Hành chính kiểm tra và gửi chốt.
- Hành chính không chốt bảng nào, kể cả bảng kỳ cuối (Q-467). Người kiểm tra không tự duyệt khoản mình kiểm tra, kể cả khi duyệt cùng lệnh chốt.
- Màn Chi phí (sửa 2026-12-03) nêu cho mỗi bảng **việc tiếp theo** và vai trò làm việc đó, tính từ trạng thái bảng, số khoản theo trạng thái, việc xuất file và phiếu báo phí: Đang mở còn Nháp → Hành chính kiểm tra; Đang mở hết Nháp → Hành chính gửi Quản lý viện chốt; Chờ chốt → Quản lý viện duyệt riêng (nếu có) rồi duyệt và chốt; Đã chốt → Kế toán xuất file, phát hành phiếu. Bộ lọc "Việc của tôi" mở sẵn theo vai trò; kỳ mở sẵn là kỳ đã kết thúc gần nhất còn bảng chưa chốt (Kế toán: kỳ đã kết thúc gần nhất). Đây là hiển thị, không chọn khoản hay bảng thay người dùng (Q-306, Q-307).
- Hệ thống nhắc hằng ngày: Hành chính khi kỳ đã qua mà thiếu bảng thường; Hành chính (bảng còn mở) hoặc Quản lý viện (bảng chờ chốt) khi tới hạn chốt. Bảng chốt xong thì người thân có quyền xem chi phí được báo kỳ, tổng tiền và việc số dư đã bị trừ.
- Khoản mua hộ có số tiền thực tế vượt số người đại diện đã đồng ý: vượt không quá [10%] (CFG-M11-06), hoặc số thực tế không quá CFG-M11-02, thì ghi được đã mua, Quản lý viện duyệt kèm lý do, người đại diện được báo; vượt hơn thì Hành chính xin đồng ý bổ sung, phải có đồng ý của người đại diện hoặc Quản lý viện duyệt trước khi ghi đã mua, trừ thuốc, vật tư y tế mua gấp.

---

## BF-10 – Kết thúc lưu trú

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | Hành chính (sửa 2026-12-02: bỏ đường Bác sĩ) | Lập hồ sơ kết thúc lưu trú: trường hợp, ngày kết thúc dự kiến, lý do, nơi chuyển đến | Sự kiện sau ngày kết thúc dự kiến không còn là sự kiện tính phí; lệnh tạo bảng kỳ cuối nháp | 6.8 bước 1, spec 004 FR-062, BR-M11-08 |
| 2 | Hệ thống | Hiển thị danh sách điều kiện: chi phí kỳ cuối đã chốt; không còn đồ gửi Đang giữ, Đang được sử dụng, Hư hỏng; không còn thuốc gia đình gửi hay lần giao thuốc mang theo chưa nhận lại; không còn cảnh báo, sự cố mở; đã bàn giao người cao tuổi; số dư và tiền cọc đã quyết toán (bước 6a) | Từng điều kiện: Đạt / Chưa đạt | 6.8 bước 2, 5.6, Q-148, Q-64, Q-222 |
| 3 | Hành chính; Quản lý viện | Hành chính kiểm tra, gửi chốt kỳ cuối; Quản lý viện duyệt và chốt (BF-09) | Điều kiện chi phí: Đạt | BR-M11-08, Q-21 |
| 4 | Hành chính, Điều dưỡng | Trả đồ gửi (đồ không có giá trị: Điều dưỡng được trả); hoàn trả thuốc gia đình gửi; Điều dưỡng ghi Nhận lại lần giao thuốc | Điều kiện đồ, thuốc: Đạt | 16.4, 19.3, Q-64 |
| 5 | Người phụ trách từng điều kiện | Điều kiện chưa đạt thì người phụ trách xử lý cho đạt: chi phí ở bước 3; đồ gửi, thuốc ở bước 4; cảnh báo, sự cố do Điều dưỡng, Trưởng tầng, Bác sĩ đóng; tiền ở bước 6a. Không điều kiện nào có ngoại lệ (sửa 2026-12-15, Q-536) | Hệ thống kiểm tra lại: Đạt | 6.8 bước 2, Q-536 |
| 6 | Hành chính | Ghi nhận bàn giao người cao tuổi (người nhận, thời điểm, nhân viên bàn giao) | Điều kiện bàn giao: Đạt | 6.8 bước 2 |
| 6a | Kế toán; Quản lý viện | Sau khi kỳ cuối đã chốt và trừ số dư: hoàn hoặc cấn trừ tiền cọc; hoàn số dư dương hoặc thu đủ số dư âm. Hoàn tiền có hiệu lực khi Quản lý viện duyệt. Không có ngoại lệ: còn nợ thì gia đình nộp đủ hoặc cấn trừ từ tiền cọc (Q-522). Kế toán thực hiện lệnh Xác nhận quyết toán, hệ thống dựng bảng quyết toán (PDF); bản ký của gia đình đính kèm sau nếu có. Số liệu đổi sau khi xác nhận thì xác nhận lại | Điều kiện "số dư và tiền cọc đã quyết toán": Đạt | 6.8, BR-M11-14, BR-M11-22, Q-222, Q-379, Q-385 |
| 6b | Hệ thống; Hành chính | Sau lệnh Kết thúc lưu trú ở bước 7: hệ thống nhắc Hành chính khai báo xóa tạm trú; không phải điều kiện kết thúc | Khai báo: Đã xác nhận → Đã xóa | BR-M02-13 |
| 7 | Hành chính | Thực hiện lệnh Kết thúc lưu trú trong ngày kết thúc dự kiến | Người cao tuổi: Kết thúc lưu trú. Hợp đồng: Kết thúc / Chấm dứt. Giường: Chờ sẵn sàng (BF-05). Lịch tương lai bị hủy. Tài khoản người thân khóa sau [30 ngày] | UC-17, 6.8 bước 3, 5.6, BR-M03-09 |
| 8 | Hệ thống | Quá ngày kết thúc dự kiến mà lệnh chưa thực hiện được: hồ sơ mang dấu "quá ngày dự kiến"; Hành chính lập được chi phí cho sự kiện sau ngày đó; điều kiện chi phí về Chưa đạt; Hành chính được nhắc hằng ngày đặt ngày mới | — | 6.8 bước 4, Q-26 |

**Nhánh ngoại lệ**

| Tình huống | Vai trò | Xử lý | Căn cứ |
| ---------- | ------- | ----- | ------ |
| Một điều kiện chưa đạt (chi phí, đồ gửi, thuốc, cảnh báo và sự cố, quyết toán) | Người phụ trách điều kiện | Không có ngoại lệ (sửa 2026-12-15, Q-536, Q-522): người phụ trách xử lý cho đạt, hệ thống kiểm tra lại; nút Xác nhận kết thúc chỉ mở khi các điều kiện đã đạt. Yêu cầu ngoại lệ đã duyệt trước đây giữ để tra cứu | 6.8, Q-536, Q-522 |
| Hủy hồ sơ kết thúc | Hành chính | Bắt buộc lý do; hồ sơ chuyển Đã hủy; Hành chính lập được chi phí cho sự kiện sau ngày kết thúc dự kiến cũ, theo spec 010 | 6.8, spec 004 FR-067, spec 010 FR-034 |
| Người cao tuổi qua đời khi hồ sơ kết thúc đang chuẩn bị | Hệ thống | Hồ sơ tự chuyển Đã hủy; các điều kiện chưa đạt chuyển sang danh sách việc sau qua đời (BF-11) | 6.8, spec 004 FR-067 |
| Kết thúc khi người cao tuổi đang Tạm vắng hoặc Điều trị tại bệnh viện | Hành chính | Lượt vắng đóng tại thời điểm kết thúc; người đã đón được ghi là người nhận trong bàn giao | spec 004 mục Edge Cases |
| Đổi ngày kết thúc dự kiến sau khi kỳ cuối đã chốt | Hành chính; Hệ thống | Chênh lệch thành khoản điều chỉnh mang dấu "ảnh hưởng kết thúc lưu trú"; điều kiện chi phí về Chưa đạt tới khi khoản đó được chốt | BR-M11-08, Q-134 |

**Điểm đã làm rõ**

- Lệnh Kết thúc lưu trú do **Hành chính thực hiện**, không phải hệ thống tự chạy. "Trong ngày kết thúc dự kiến" là ràng buộc thời điểm, không phải lịch tự động (UC-17, spec 004 US kịch bản 4).

---

## BF-11 – Ghi nhận qua đời

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | Bác sĩ (mất tại viện); Bác sĩ hoặc Hành chính kèm giấy tờ do cơ sở y tế hoặc cơ quan có thẩm quyền cấp (mất ngoài viện, Q-342) | Thực hiện lệnh Ghi nhận qua đời: thời điểm, địa điểm, người phát hiện, người xác nhận, nguyên nhân nếu đã xác định. Lệnh không bị chặn bởi đồ gửi, chi phí hay sự cố | Người cao tuổi: Qua đời. Hồ sơ chỉ đọc | UC-18, 5.6, 6.8 |
| 2 | Hệ thống | Chấm dứt hợp đồng; giải phóng giường; hủy lịch tương lai; dừng tính phí từ sau thời điểm qua đời (ngày qua đời vẫn tính phí trọn ngày) | Hợp đồng: Chấm dứt. Giường: Chờ sẵn sàng (BF-05) | 6.8, Q-141, BR-M03-09 |
| 3 | Hệ thống | Thông báo người liên hệ chính, mức Khẩn cấp. Công việc Đến hạn, Quá hạn chuyển Không thực hiện với lý do trạng thái cuối | — | 5.6, Q-38, Q-97 |
| 4 | Hệ thống | Mở danh sách việc sau qua đời: xử lý đồ gửi, hoàn trả thuốc gia đình gửi và lần giao thuốc chưa nhận lại, chốt chi phí kỳ cuối, xử lý cảnh báo, sự cố mở; quyết toán số dư và tiền cọc (Kế toán, Q-222). Nhắc Hành chính mỗi [1 ngày] (CFG-M02-09). Tạo việc khai báo xóa tạm trú (BR-M02-13) | — | 6.8, Q-64 |
| 5 | Theo từng mục: đồ gửi – Hành chính, Điều dưỡng; thuốc gia đình gửi và lần giao thuốc – Điều dưỡng; chi phí kỳ cuối – Hành chính gửi chốt, Quản lý viện chốt; cảnh báo, sự cố – Điều dưỡng, Trưởng tầng, Bác sĩ; quyết toán số dư và tiền cọc – Kế toán (không có ngoại lệ: còn nợ thì gia đình nộp đủ, Q-522) | Hoàn thành từng mục (các thao tác này được phép trên hồ sơ trạng thái cuối theo BR-M01-05). Hệ thống tự cập nhật trạng thái mục: Chưa hoàn thành / Hoàn thành / Không áp dụng | — | 6.8, BR-M01-05, spec 004 FR-071 |
| 6 | Hệ thống | Mọi mục Hoàn thành hoặc Không áp dụng | Hồ sơ lưu trú: Đã đóng, không mở lại | 6.8, spec 004 FR-072 |
| 7 | Người có quyền đính chính; Quản lý viện | Bổ sung nguyên nhân tử vong về sau bằng đính chính, có hiệu lực khi Quản lý viện duyệt | — | 6.8, BR-M01-05 |

**Điểm đã làm rõ**

- Không có ai "xác định" tại viện hay ngoài viện. Điều này **suy ra từ trạng thái hiện tại** của hồ sơ lúc ghi nhận:
  - Đang lưu trú: mất tại viện, chỉ Bác sĩ được ghi nhận.
  - Tạm vắng, Hoạt động bên ngoài hoặc Điều trị tại bệnh viện: mất ngoài viện. Bác sĩ hoặc Hành chính ghi nhận, bắt buộc kèm giấy tờ do cơ sở y tế hoặc cơ quan có thẩm quyền cấp (giấy báo tử, giấy chứng tử); giấy tờ này là xác nhận chuyên môn về tử vong (Q-342).
  - Hành chính ghi nhận khi hồ sơ đang ở Đang lưu trú thì hệ thống từ chối (spec 001 clarify, US kịch bản 11).
- Người chuyển viện hoặc qua đời trong chuyến đi ngoài viện được đánh dấu "rời đoàn", không bị tính là thiếu người (8.9).

---

## BF-12 – Người thân: quyền, thăm, đón, ở lại và phản hồi

Khởi phát: Hành chính lập quan hệ người thân cho một người cao tuổi. Luồng gồm năm phần nối tiếp theo nhu cầu của gia đình: A. quyền (bước 1–5); B. thăm (6–9); C. đón (10); D. ở lại (11–14); E. phản hồi (15–17). Phần F bản tin (bước 18–19) bỏ theo Q-396.

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | Hành chính | Lập hồ sơ người thân và quan hệ; đặt người đại diện đầu tiên kèm bằng chứng (không cần duyệt); đặt người liên hệ chính | Quan hệ: Hiệu lực; mọi quyền mặc định tắt, trừ: người liên hệ chính có "nhận thông báo khẩn"; người đại diện có "được yêu cầu thay đổi dịch vụ" và "xem chi phí" (Q-498) | 14.1, Q-127, Q-498, DBR-02 |
| 2 | Hành chính | Ghi nhận phiếu đăng ký người thân có chữ ký người đại diện, kèm bản scan. Mỗi quyền ghi trên phiếu có hiệu lực ngay. Quyền xem sức khỏe chỉ bật khi bản đồng ý chia sẻ dữ liệu bao gồm người thân đó | Quyền: bật theo phiếu | 14.1, Q-126, BR-M01-08 |
| 3 | Hành chính (hoặc Quản lý viện) | Tạo tài khoản cổng sau khi xác minh danh tính trực tiếp hoặc gọi lại số đã đăng ký | Tài khoản người thân: hoạt động | 19.1, Q-16 |
| 4 | Người đại diện (qua cổng); Hành chính | Lập yêu cầu: thêm/bỏ người được phép đón, đổi quyền của một người thân, bật/tắt dấu "được tự về", thêm/thôi người đại diện | Yêu cầu: Chờ xác nhận; quyền cũ vẫn áp dụng, riêng yêu cầu **bỏ** người được phép đón có hiệu lực ngay | BR-M10-07, Q-118 |
| 5 | Người đại diện khác người bị tác động (qua cổng hoặc bản ký); hoặc Quản lý viện | Xác nhận hoặc duyệt. Yêu cầu chờ lâu được nhắc theo CFG-M10-11. Khi yêu cầu có hiệu lực, các người đại diện còn lại được báo mức Nhẹ | Chờ xác nhận → Hiệu lực / Từ chối / Hủy | BR-M10-07, Q-127, Q-249 |
| 6 | Người thân có quyền "đăng ký thăm" (qua cổng); Hành chính (tại quầy) | Đăng ký thăm: ngày, khung giờ, người đi cùng (tối đa CFG-M10-06). Hệ thống kiểm tra khung giờ và sức chứa (CFG-M10-04), thời hạn đăng ký trước (CFG-M10-05), khoanh vùng, trạng thái người cao tuổi | Đạt: lượt thăm **Đã duyệt** ngay, giữ chỗ. Không đạt: từ chối kèm lý do, không tạo lượt | 14.2, BR-M10-02, Q-119 |
| 7 | Hành chính | Ghi Vào: kiểm tra lại khoanh vùng và trạng thái người cao tuổi; ghi danh sách người thực tế vào (không vượt số đã đăng ký) | Đã duyệt → Đã vào | 14.2, spec 012 FR-033 |
| 8 | Hành chính | Ghi Ra; quá giờ kết thúc khung cộng CFG-M10-07 mà chưa ghi thì được nhắc. Giờ ra thực tế không muộn hơn thời điểm ghi | Đã vào → Đã ra | 14.2, spec 012 FR-034 |
| 9 | Bộ lập lịch | Hết khung mà lượt chưa ghi Vào | Đã duyệt → Không đến | spec 012 FR-034 |
| 10 | Người có quyền lệnh nguồn: Hành chính, Trưởng tầng (Cho tạm vắng, đi chơi); Hành chính, Nhân viên chăm sóc, Điều dưỡng (Điểm danh về bán trú); Hành chính (Kết thúc lưu trú) | Quy trình đón, trực tuyến: chọn người đón → kiểm tra thuộc danh sách được phép đón hoặc có ngoại lệ Hiệu lực → xác minh danh tính → ghi thời điểm, nhân viên bàn giao | Bản ghi đón (nhóm 3), làm căn cứ cho lệnh nguồn trong CFG-M10-09. Loại "Viện đưa về" (bán trú): người đưa về (Hành chính, Nhân viên chăm sóc, Điều dưỡng) làm quy trình này tại nơi bàn giao; chưa bàn giao được thì vẫn Có mặt | 14.3, BR-M10-03, Q-121, Q-295, spec 012 FR-021 → FR-026 |
| 11 | Hành chính | Đăng ký lượt ở lại: người thân, vị trí, thời gian dự kiến, lý do, có đăng ký ăn hay không. Bị chặn khi phòng đang khoanh vùng hoặc cách ly, hoặc người cao tuổi không Đang lưu trú | Lượt ở lại: Chờ xác nhận; báo Trưởng tầng được giao | 14.4, spec 012 FR-040, FR-041 |
| 12 | Trưởng tầng được giao của tầng (không có thì Quản lý viện) | Xác nhận hoặc từ chối. Phòng có từ hai giường đang sử dụng: ghi đã hỏi ý kiến người cùng phòng và kết quả. Kiểm tra giới hạn CFG-M10-10 lượt chồng thời gian | Chờ xác nhận → Đã xác nhận / Từ chối | 14.4, Q-123, Q-128 |
| 13 | Hành chính, Trưởng tầng | Bắt đầu ở lại (kiểm tra lại điều kiện bước 11); Hành chính gia hạn được, có lý do | Đã xác nhận → Đang ở lại. Suất ăn tính vào số suất (BR-M08-01); mỗi đêm qua mốc 00:00 là một sự kiện tính phí (BF-09) | BR-M10-04, spec 012 FR-042, FR-043 |
| 14 | Hành chính, Trưởng tầng | Kết thúc ở lại | Đang ở lại → Đã kết thúc; dừng suất ăn và chi phí sau ngày kết thúc | spec 012 FR-045 |
| 15 | Người thân | Gửi phản hồi, khiếu nại. Hệ thống giao theo nhóm nội dung: chăm sóc, sinh hoạt, ăn uống, sức khỏe, thuốc cho Trưởng tầng được giao (không có thì Quản lý viện); chi phí, hợp đồng, khác cho Hành chính. Khiếu nại mặc định mức Cao, còn lại Thường | Phản hồi: Mới | 14.7, Q-122 |
| 16 | Người phụ trách | Nhận xử lý rồi trả lời kèm hướng xử lý. Hạn: mức Cao [24 giờ], Thường [72 giờ]; quá hạn thì leo thang lên Quản lý viện | Mới → Đang xử lý → Đã phản hồi | BR-M10-05 |
| 17 | Người gửi; Hệ thống | Người gửi đồng ý đóng, hoặc hệ thống tự đóng sau [7 ngày] (CFG-M10-02); người gửi mở lại được, có lý do, hạn tính mới | Đã phản hồi → Đóng / Mở lại | 14.7, spec 012 FR-061 |

**Nhánh ngoại lệ**

| Tình huống | Vai trò | Xử lý | Căn cứ |
| ---------- | ------- | ----- | ------ |
| Người đón không thuộc danh sách được phép đón, hoặc xác minh danh tính không đạt | Người thực hiện quy trình đón; Người đại diện; Quản lý viện | Lượt đón bị chặn, ghi "lần chặn đón", báo Trưởng tầng mức Nhẹ. Người thực hiện lập yêu cầu ngoại lệ đón; người đại diện xác nhận qua cổng hoặc Quản lý viện duyệt kèm lý do. Ngoại lệ dùng cho đúng một lượt đón trong CFG-M10-08 | BR-M10-03, spec 012 FR-023, FR-024 |
| Người bán trú có dấu "được tự về" đang bật | Hành chính, Nhân viên chăm sóc, Điều dưỡng | Điểm danh về không cần người đón; vẫn ghi bản ghi đón loại "Tự về" với nhân viên tiễn | 14.1, 14.3, Q-125 |
| Bản ghi đón không được lệnh nguồn dùng trong CFG-M10-09 | Hệ thống | Bản ghi chuyển "Không dùng", không còn là căn cứ | spec 012 FR-027 |
| Người cao tuổi Tạm vắng, Điều trị tại bệnh viện, trạng thái cuối, hoặc bán trú báo vắng | Hệ thống | Lượt thăm Đã duyệt trùng thời gian vắng tự Hủy, báo người đăng ký | spec 012 FR-036 |
| Khu bị khoanh vùng | Hệ thống | Lượt thăm Đã duyệt của người cao tuổi trong vùng tự Hủy, trả chỗ, báo người đăng ký mức Trung bình; gỡ vùng không khôi phục | 14.2, Q-120, BR-M05-11 |
| Đổi khung thăm hoặc không đến nữa | Người đăng ký, Hành chính | Hủy lượt trước giờ bắt đầu khung (Hành chính: có lý do); đổi khung bằng hủy rồi đăng ký lại | spec 012 FR-035 |
| Người cao tuổi chuyển Tạm vắng, Điều trị tại bệnh viện hoặc trạng thái cuối khi có lượt Đang ở lại | Hệ thống; Hành chính, Trưởng tầng | Hành chính và Trưởng tầng được nhắc kết thúc lượt; lượt không tự kết thúc | spec 012 FR-044 |
| Lượt ở lại chưa bắt đầu không còn cần | Hành chính | Hủy lượt Chờ xác nhận hoặc Đã xác nhận, có lý do | spec 012 FR-045 |

**Điểm đã làm rõ**

- Mọi quyền của người thân mặc định tắt khi lập quan hệ; quyền chỉ bật qua phiếu đăng ký có chữ ký người đại diện, hoặc qua yêu cầu BR-M10-07 (Q-126). Ngoại lệ: người liên hệ chính luôn nhận thông báo khẩn (Q-96); người đại diện tự có quyền "được yêu cầu thay đổi dịch vụ" và "xem chi phí" trong thời gian giữ vai trò (Q-498, sửa 2026-12-03).
- Lượt thăm không có bước duyệt tay và không có trạng thái "Đăng ký" hay "Từ chối" (Q-119).
- Người thực hiện quy trình đón là người có quyền thực hiện lệnh nguồn mà lượt đón phục vụ, không phải một vai trò riêng (Q-121).
- Phí người thân ở lại tính theo **đêm**, không theo ngày (Q-123, BR-M10-04).
- "Qua cổng" ở các bước trên gồm cả hai kênh của cổng người thân: web trên trình duyệt và ứng dụng di động người thân, cùng chức năng, cùng tài khoản và quyền (Q-305).
- Viện đưa về người bán trú là loại bản ghi đón "Viện đưa về" (bước 10): người nhận phải thuộc danh sách được phép đón hoặc có ngoại lệ đón; dùng xe của viện thì có lịch xe (7.7).

---

## BF-13 – Lịch ca, đổi ca, nghỉ đột xuất và bàn giao ca

Khởi phát: tới hạn lập lịch ca tháng kế tiếp, hoặc Quản lý viện giao Trưởng tầng cho tầng/khu vực. Kết thúc: ca đóng sau khi bàn giao được xác nhận. Ranh giới feature: spec 015 sở hữu đổi ca và nghỉ đột xuất (Q-397); spec 008 sở hữu giao Trưởng tầng, lịch ca, phân công, các lệnh trên ca và bàn giao (Q-77). *(Bổ sung 2026-11-29: bước 1a, 3a, 3b, 9a và ba nhánh ngoại lệ về phân công; đánh số chèn để giữ số bước cũ.)*

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | — | *(Bỏ theo Q-397: mẫu xoay ca, nhóm xoay ca, phủ tối thiểu)* | — | Q-397 |
| 1a | Quản lý viện | Giao Trưởng tầng phụ trách một hoặc nhiều tầng/khu vực, có ngày bắt đầu và ngày kết thúc (tùy chọn). Người được giao phải Đang làm việc, tài khoản Hoạt động, có vai trò Trưởng tầng. Hệ thống từ chối giao chồng thời gian với giao đang có của cùng tầng. Thay tạm: kết thúc hoặc rút ngắn giao hiện tại, rồi lập giao có thời hạn cho người thay, kèm lý do | Giao Trưởng tầng có hiệu lực trong khoảng đã ghi; Trưởng tầng có phạm vi dữ liệu của tầng không phụ thuộc ca và nhận thông báo dành cho Trưởng tầng của tầng | 13.3, Q-84, BR-M09-17, UC-104 |
| 2 | Trưởng tầng (tầng được giao) hoặc Quản lý viện (lịch toàn viện) | Lập lịch ca tháng bằng tay (feature 008); xếp nhân viên vào ngày đã nghỉ có duyệt thì hệ thống cảnh báo | Lịch: Nháp; ca: Nháp | BR-M09-09, Q-184, Q-397 |
| 3 | Trưởng tầng (tầng được giao); Quản lý viện (lịch toàn viện) | Chỉnh lịch Nháp, soạn phân công (bước 3a, 3b); hệ thống tính tỷ lệ phục vụ theo ngưỡng CFG-M09-01 và trọng số CFG-M09-12, chỉ cảnh báo | Lịch: Nháp | BR-M09-02, Q-79, Q-205 |
| 3a | Trưởng tầng (tầng của ca); Quản lý viện | Lập phân công trong ca: nhân viên có tên trong ca; đối tượng là tầng/khu vực, phòng hoặc người cao tuổi; vai trò phân công chính hoặc hỗ trợ; loại công việc giới hạn (tùy chọn); nhiệm vụ Điều dưỡng phụ trách (nếu có). Sao chép được phân công từ ca khác: hệ thống kiểm tra lại và liệt kê phân công không sao chép được kèm lý do | Phân công: Nháp (chưa tạo phạm vi dữ liệu, chưa gán công việc, liều) | 13.4, 8.4, UC-51, Q-82, Q-92 |
| 3b | Hệ thống | Khi lập phân công: chặn nếu nhiệm vụ cần giấy phép/đào tạo mà nhân viên không có bản còn hiệu lực trong toàn bộ khoảng phân công; chặn hai phân công chính cùng mức đối tượng, cùng vai trò, cùng loại công việc giới hạn cho một đối tượng trong khoảng chồng nhau. Nhân viên thiếu đào tạo của một loại công việc vẫn được phân công, kèm cảnh báo các công việc đó sẽ thành việc chung | Phân công được lập hoặc bị từ chối kèm lý do | BR-M09-01, DBR-21, 13.4 |
| 4 | Người lập lịch | Công bố. Bị chặn khi còn ca thiếu người phụ trách, tầng chưa có Trưởng tầng được giao cho cả tháng, hoặc còn phân công không hợp lệ. | Lịch, ca: Đã công bố; phân công soạn sẵn được kiểm tra lại và chuyển Tương lai hoặc Hiệu lực; nhân viên chính của mỗi người cao tuổi theo thứ tự người cao tuổi > phòng > tầng, cùng mức thì phân công giới hạn loại công việc thắng; công việc, liều được gán theo đó | 13.2, 13.4, Q-86, Q-82 |
| 5 | Người nhường ca; người nhận ca | Người nhường lập yêu cầu đổi ca (hai chiều hoặc nhận thay một chiều, cùng phạm vi); người nhận đồng ý | Yêu cầu đổi ca: Chờ người nhận đồng ý → Chờ duyệt | BR-M09-10, Q-179, Q-191 |
| 6 | Trưởng tầng được giao của phạm vi; Quản lý viện (ca toàn viện) | Duyệt: kiểm tra giấy phép, đào tạo (BR-M09-01), chồng giờ và giờ làm liên tục (BR-M09-03). Phân công của người nhường chuyển cho người nhận nếu đạt BR-M09-01, không đạt thì thành việc chung | Chờ duyệt → Đã áp dụng / Từ chối | BR-M09-10, Q-177, Q-187 |
| 7 | Nhân viên; Trưởng tầng lập thay cho nhân viên tầng mình; Quản lý viện lập thay cho ca toàn viện | Lập yêu cầu nghỉ đột xuất: "theo ca" cho ca đã công bố chưa bắt đầu, hoặc "theo ngày" cho tháng chưa công bố | Yêu cầu nghỉ: Chờ duyệt | 13.2, Q-184 |
| 8 | Người duyệt như bước 6 | Duyệt tất cả, duyệt một phần theo từng ca hoặc ngày, hoặc từ chối | Chờ duyệt → Đã áp dụng / Đã áp dụng một phần / Từ chối; người nghỉ ở "Nghỉ có duyệt", không tính phủ | 13.2, Q-182 |
| 9 | Trưởng tầng | Ca thiếu người (do nghỉ, đổi ca, vắng ca, nghỉ việc): Trưởng tầng tự bổ sung nhân viên vào ca (feature 008); không có cảnh báo thiếu phủ, lời mời nhận ca thay (Q-397) | Ca có thêm người | BR-M09-11, Q-397 |
| 9a | Trưởng tầng; Quản lý viện; Người phụ trách ca của ca đó (chỉ kết thúc, đang có mặt, trong giờ ca) | Trên lịch đã công bố: Trưởng tầng, Quản lý viện lập thêm hoặc hủy phân công; kết thúc phân công đang hiệu lực kèm lý do. Đổi người: kết thúc phân công cũ rồi lập phân công mới | Phân công: Tương lai → Đã hủy; Hiệu lực → Đã kết thúc; công việc, liều chưa đóng gán lại theo phân công còn lại hoặc thành việc chung, liều chung | 13.4, Q-35, Q-465 |
| 10 | Hệ thống | Tới giờ bắt đầu ca | Ca: Đã công bố → Đang diễn ra; phạm vi dữ liệu theo ca có hiệu lực từ [2 giờ] trước giờ ca (CFG-M15-07) | 13.2, BR-M15-02 |
| 11 | Trưởng tầng hoặc Người phụ trách ca của ca đó | Ghi nhận vắng ca, từ giờ bắt đầu ca trừ [2 giờ] tới giờ kết thúc ca; công việc của người vắng thành việc chung | Chỉ ảnh hưởng ca đó | 13.2, Q-80, Q-81, Q-91, BR-M04-13 |
| 12 | Người phụ trách ca; Hệ thống | Từ [30 phút] trước khi kết thúc ca (CFG-M09-04), lập bàn giao; chưa lập thì hệ thống nhắc. Bàn giao do người lập tự ghi, gồm: công việc chưa hoàn thành; liều Trễ, Bỏ lỡ, Từ chối, Mang theo chờ ghi nhận; chỉ số vượt ngưỡng; cảnh báo, sự cố đang mở; biến động người cao tuổi; giường Chờ sẵn sàng quá hạn; đồ có giá trị do nhân viên hết ca đang giữ. Hệ thống không lập sẵn mục | Bàn giao: Bản nháp; mục có nguồn đã kết thúc thì người lập ghi đã xử lý hoặc bỏ | BR-M09-06, Q-88, Q-158, Q-306, Q-307 |
| 13 | Người phụ trách ca (Trưởng tầng hoặc Điều dưỡng) | Hoàn tất bàn giao: nhận định chung và ghi chú cho từng mục nghiêm trọng (cảnh báo, sự cố mức Khẩn cấp hoặc Trung bình; liều Bỏ lỡ, Từ chối; công việc Bắt buộc đang Quá hạn). Tới giờ kết thúc mà chưa xong thì ca chuyển Chờ bàn giao | Bàn giao: Bản nháp → Đã lập; mục phát sinh sau đó vào phần "Phát sinh sau khi lập" | 13.5, Q-83, BR-M09-07 |
| 14 | Người phụ trách ca sau hoặc Trưởng tầng có tên và đủ điều kiện trong đúng ca sau đã xếp | Xác nhận bàn giao, hoặc gửi ý kiến về thiếu sót. Chưa xác nhận sau [30 phút] từ đầu ca thì nhắc Trưởng tầng | Đã lập → Đã xác nhận / Có ý kiến | 13.5, BR-M09-07, CFG-M09-09 |
| 15 | Hệ thống | Khi xác nhận: công việc tồn sang checklist ca mới; cảnh báo đang mở chuyển cho Điều dưỡng phụ trách người cao tuổi ở ca mới (không có thì Người phụ trách ca mới); việc Thường quá hạn còn là việc chung chưa ai nhận thì tự đóng | Ca trước: Đã đóng; bàn giao đã xác nhận không sửa được | BR-M09-08, BR-M05-05, Q-32, Q-93 |

**Nhánh ngoại lệ**

| Tình huống | Vai trò | Xử lý | Căn cứ |
| ---------- | ------- | ----- | ------ |
| Tới giờ bắt đầu ca sau mà bàn giao chưa được xác nhận | Người phụ trách ca sau (không có thì Trưởng tầng); Hệ thống | Cảnh báo, sự cố đang mở của người ca trước đã hết ca được tạm nhận; người tạm nhận là người nhận thông báo và bậc đầu của chuỗi leo thang. Công việc chưa đóng và liều chờ ghi nhận của họ tạm thành việc chung, liều chung của tầng | BR-M09-08, Q-78, Q-85, Q-94 |
| Bàn giao ở Có ý kiến | Người phụ trách ca | Coi như chưa lập xong: ca ở Chờ bàn giao; người phụ trách ca và Trưởng tầng được nhắc; người bàn giao bổ sung rồi gửi lại | 13.5, BR-M09-07, Q-87 |
| Không có ca sau cùng phạm vi trong [24 giờ] | Trưởng tầng của phạm vi | Chưa được xác nhận bàn giao; người xác nhận bắt buộc thuộc đúng ca sau đã xếp, không dùng ngoại lệ ngoài lịch | 13.5, CFG-M09-09; chủ dự án chốt 2026-11-05 |
| Người cao tuổi mới đến hoặc chuyển giường trong ca | Hệ thống | Phân công theo tầng/khu vực hoặc phòng tự áp cho người đang ở đó, không cần phân công lại; phân công theo người cao tuổi kết thúc khi người đó chuyển trạng thái cuối (Kết thúc lưu trú, Qua đời, Hủy tiếp nhận) | 13.4 |
| Người cao tuổi có mặt nhưng không có Điều dưỡng phụ trách hoặc nhân viên chăm sóc chính | Hệ thống; Trưởng tầng; Người phụ trách ca | Liệt kê cho Trưởng tầng và Người phụ trách ca từ lúc công bố lịch, nhắc lại đầu ca; công việc, liều của người đó là việc chung, liều chung của tầng | 8.4, BR-M04-13 |
| Giấy phép/đào tạo của nhân viên bị thu hồi khi đã có phân công | Hệ thống | Kết thúc các phân công cần giấy phép/đào tạo đó từ ngày hiệu lực; liều thành liều chung; Trưởng tầng được báo danh sách ca bị ảnh hưởng | BR-M09-01, 13.1 |
| Tầng tạm chưa có Trưởng tầng được giao | Quản lý viện; Người phụ trách ca | Quản lý viện được nhắc ngay để giao Trưởng tầng tạm (bước 1a); trong lúc chờ, Người phụ trách ca đang diễn ra thực hiện các lệnh bàn giao và tạm nhận của Trưởng tầng. Quản lý viện không làm thay | 13.3, Q-90 |
| Yêu cầu đổi ca chưa xong khi tới giờ ca, hoặc ca bị hủy, hoặc một bên không còn đủ điều kiện | Hệ thống | Yêu cầu hết hiệu lực; nhắc trước theo CFG-M09-11 | BR-M09-10 |
| Người nhận rút đồng ý hoặc từ chối; người nhường hủy | Người nhận; người nhường | Yêu cầu chuyển Người nhận từ chối / Đã hủy | spec 015 bảng trạng thái yêu cầu đổi ca |
| Người nhường là người phụ trách ca mà không ai đủ điều kiện thay | Người duyệt | Không duyệt được đổi ca. Nghỉ đột xuất vẫn duyệt được, kèm xử lý người phụ trách ca | BR-M09-10, BR-M09-11, Q-187 |
| Hủy ca đã công bố chưa bắt đầu | Quản lý viện | Chỉ Quản lý viện, có lý do | 13.2 |
| Nhân viên chuyển Nghỉ việc | Hệ thống | Khóa tài khoản ngay; công việc tương lai chuyển về việc chung | BR-M09-04 |

**Điểm đã làm rõ**

- Người lập bàn giao là **Người phụ trách ca** (Trưởng tầng hoặc Điều dưỡng có tên trong ca), không phải mọi Điều dưỡng (2.4, 13.5).
- Người duyệt đổi ca và nghỉ đột xuất là Trưởng tầng được giao của phạm vi; ca toàn viện do Quản lý viện duyệt (Q-177).
- Tỷ lệ phục vụ dùng hai tham số riêng: ngưỡng CFG-M09-01 và trọng số CFG-M09-12 (Q-205).

---

## BF-14 – Đồ gửi: tiếp nhận, giao sử dụng, trả và kiểm kê

Khởi phát: gia đình giao đồ cho viện. Kết thúc: mọi đồ gửi ở Đã trả hoặc Đã xử lý. Thuốc gia đình gửi không đi qua luồng này (11.4, BF-07).

| Bước | Vai trò | Hoạt động | Trạng thái đồ gửi / kết quả | Căn cứ |
| ---- | ------- | --------- | --------------------------- | ------ |
| 1 | Hành chính; Điều dưỡng (trong phạm vi) | Tiếp nhận: vật phẩm, số lượng, tình trạng theo danh mục mức tình trạng, người giao, vị trí lưu giữ, ảnh (bắt buộc với đồ có giá trị). Người cao tuổi phải ở Đang tiếp nhận, Đang lưu trú, Tạm vắng, Hoạt động bên ngoài hoặc Điều trị tại bệnh viện; trực tuyến | Đang giữ; bản ghi bàn giao loại Tiếp nhận | 16.2, BR-M12-05, Q-156 |
| 2 | Người giữ (Hành chính, Điều dưỡng) | Giao sử dụng cho người cao tuổi. Tiền mặt, trang sức cần người đại diện đồng ý cho tự giữ đúng đồ đó; điện thoại không cần đồng ý | Đang giữ → Đang được người cao tuổi sử dụng | 16.3, BR-M12-06, Q-155 |
| 3 | Người giữ; Hành chính | Thu lại; Chuyển giữ (đổi người giữ hoặc vị trí). Bàn giao một phần thì tách phần được bàn giao thành đồ gửi mới | Đang được sử dụng → Đang giữ; Đang giữ → Đang giữ | 16.3 |
| 4 | Người giữ; Hành chính | Ghi hư hỏng (bắt buộc ảnh); hệ thống báo người liên hệ chính và Hành chính; người ghi quyết định ghi nhận sự cố và liên kết với đồ | → Hư hỏng | BR-M12-02, BR-M12-05, Q-307 |
| 5 | Người phát hiện; Hành chính | Báo thất lạc; hệ thống báo người liên hệ chính và Hành chính; người báo quyết định ghi nhận sự cố và liên kết với đồ | → Thất lạc | BR-M12-01, BR-M12-02, Q-307 |
| 6 | Hành chính | Ghi Tìm thấy (bắt buộc ảnh với đồ có giá trị) | Thất lạc → Đang giữ | 16.4, BR-M12-05, Q-148 |
| 7 | Hành chính; Hệ thống | Theo chu kỳ CFG-M12-04, Hành chính lập phiếu kiểm kê cho mỗi vị trí có đồ có giá trị ở Đang giữ (chưa lập thì hệ thống nhắc), rồi kiểm kê từng đồ: Đúng / Lệch tình trạng / Không tìm thấy | Phiếu: Chờ kiểm kê → Hoàn thành; đồ không tìm thấy → Thất lạc | BR-M12-07; 16.6, Q-154, Q-306 |
| 8 | Hành chính (mọi đồ); Điều dưỡng (chỉ đồ không có giá trị) | Trả cho người có quyền nhận: người đại diện hoặc người thân có quyền "được phép đón" đang hiệu lực, xác minh danh tính như quy trình đón; người nhận ký, được ghi ý kiến không đồng ý về tình trạng. Ảnh bắt buộc với đồ có giá trị | Đang giữ, Đang được sử dụng, Hư hỏng → Đã trả | 16.4, BR-M12-04, Q-153 |
| 9 | Hệ thống | Khi kết thúc lưu trú: kiểm tra còn đồ ở Đang giữ, Đang được sử dụng hoặc Hư hỏng | Điều kiện đồ gửi của BF-10: Đạt / Chưa đạt | BR-M12-03, Q-148 |

**Nhánh ngoại lệ**

| Tình huống | Vai trò | Xử lý | Căn cứ |
| ---------- | ------- | ----- | ------ |
| Người nhận không có quyền nhận, kể cả chính người cao tuổi (trừ trường hợp ở dòng dưới) | Hành chính; Người đại diện; Quản lý viện | Hành chính lập yêu cầu xác nhận người nhận khác cho đúng người và đúng đồ. Người đại diện xác nhận qua cổng hoặc bản ký. Không liên hệ được sau CFG-M12-05, hoặc không còn người đại diện Hiệu lực: Quản lý viện duyệt thay kèm lý do và bằng chứng liên hệ; không duyệt thay khi người đại diện đã từ chối. Xác nhận dùng một lần trong CFG-M10-08 | 16.4, BR-M12-04, Q-149, Q-150, Q-157 |
| Người cao tuổi tự nhận lại đồ của chính mình, đồ không thuộc loại "cần đồng ý khi giao sử dụng" (tiền mặt, trang sức) | Hành chính (mọi đồ), Điều dưỡng (đồ không có giá trị) | Trả thẳng, không cần xác nhận người nhận khác; tiền mặt, trang sức vẫn theo BR-M12-06 | 16.4, BR-M12-04, Q-253 |
| Đồng ý cho tự giữ bị rút khi đồ đang được sử dụng | Hệ thống; Hành chính, Điều dưỡng phụ trách | Báo Hành chính và điều dưỡng phụ trách để thu lại | BR-M12-06 |
| Đếm thiếu khi bàn giao | Người ghi | Phần thiếu được tách và ghi Báo thất lạc trong cùng lệnh | 16.3 |
| Người giữ vắng mặt | Hành chính | Hành chính bàn giao thay theo điều kiện Q-158 | 16.3, Q-158 |
| Nhân viên giữ đồ có giá trị hết ca | Hệ thống | Người bàn giao ghi đồ vào bàn giao ca (BF-13); nhân viên được nhắc chuyển giữ | 16.6, Q-158 |
| Còn đồ khi kết thúc lưu trú | Hành chính, Điều dưỡng | Không có ngoại lệ (Q-536): trả hết đồ hoặc ghi Thất lạc, Đã xử lý thì điều kiện mới đạt (BF-10); đồ Thất lạc không chặn điều kiện đồ gửi nhưng sự cố của nó (nếu đã ghi nhận) chặn qua điều kiện "không còn sự cố mở" | BR-M12-03 |
| Người cao tuổi đã ở trạng thái cuối mà còn đồ | Hành chính | Vẫn thu lại, chuyển giữ, trả, báo thất lạc, ghi hư hỏng; Hành chính được nhắc theo CFG-M12-02 | 16.4, BR-M01-05 |
| Đồ không người nhận sau CFG-M12-03 kể từ trạng thái cuối | Hành chính; Quản lý viện | Hành chính lập đề nghị "Xử lý đồ không người nhận" kèm biên bản và bằng chứng liên hệ; Quản lý viện duyệt (không tự duyệt đề nghị do mình lập). Tiền mặt chỉ chuyển cơ quan có thẩm quyền | BR-M12-08; 16.6, Q-152, Q-159 |
| Kiểm kê phát hiện đồ thừa hoặc đồ không rõ chủ | Hành chính | Đồ Thất lạc thấy lại: ghi Tìm thấy. Số lượng nhiều hơn: đính chính lần tiếp nhận. Đồ không rõ chủ: ghi ở phiếu kèm ảnh, báo Quản lý viện | 16.6 |
| Bản ghi bàn giao gần nhất ghi sai | Người được đính chính | "Hủy ghi nhận" chỉ áp cho bản ghi gần nhất; trạng thái và sự cố liên quan được tính lại | 16.3, Q-160 |

**Điểm đã làm rõ**

- Hư hỏng **chặn** kết thúc lưu trú; Thất lạc không chặn điều kiện đồ gửi, nhưng sự cố của nó (nếu đã ghi nhận) chặn qua điều kiện sự cố mở (Q-148, Q-307).
- Điều dưỡng chỉ trả đồ **không có giá trị** cho người có quyền nhận; mọi trường hợp khác do Hành chính (Q-153).
- Trên cổng, đồ gửi chỉ hiển thị cho người đại diện và người có quyền "được phép đón" (BR-M12-09, Q-151).

---

## BF-15 – Hoạt động, chuyến đi ngoài viện và kiểm tra chất lượng

Khởi phát: Trưởng tầng khai báo hoạt động. Luồng gồm ba phần: A. hoạt động trong viện (bước 1–5); B. chuyến đi ngoài viện (6–12); C. kiểm tra chất lượng và cảnh báo cô lập (13–15).

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | Trưởng tầng | Khai báo hoạt động (loại, dấu "hoạt động nhóm", có thu phí hay không), mẫu lặp hoặc buổi lẻ; địa điểm là phòng hoặc khu vực gắn tầng | Hoạt động: hiệu lực | 8.8, Q-175 |
| 2 | Trưởng tầng | Tạo buổi từ mẫu lặp bằng lệnh "Tạo buổi từ mẫu" cho khoảng ngày tự chọn, hoặc tạo buổi lẻ; người tham gia thường xuyên đủ điều kiện được đăng ký sẵn | Buổi: Đã lên lịch | BR-M04-21, Q-306, spec 014 bảng trạng thái buổi |
| 3 | Trưởng tầng, Nhân viên chăm sóc, Điều dưỡng | Đăng ký người tham gia. Hệ thống chặn khi đủ số lượng, khu đang khoanh vùng, hoặc người mang dấu "nghi nhiễm" với hoạt động nhóm | Đăng ký: Đã đăng ký | BR-M04-15; 8.10 |
| 4 | Trưởng tầng, Nhân viên chăm sóc, Điều dưỡng | Điểm danh từ giờ bắt đầu: Có mặt (kèm mức độ tham gia, mức giao tiếp, tình trạng sau hoạt động) hoặc Vắng (kèm lý do); được thêm người chưa đăng ký nếu đủ điều kiện | Đăng ký: Đã điểm danh. Lượt Có mặt ở hoạt động có thu phí là sự kiện tính phí (BF-09) | 8.8, BR-M04-18 |
| 5 | Trưởng tầng, Nhân viên chăm sóc, Điều dưỡng | Hoàn tất điểm danh | Buổi: Đã lên lịch → Đã điểm danh | spec 014 bảng trạng thái buổi |
| 6 | Trưởng tầng | Tạo chuyến đi (buổi của hoạt động ngoài viện): điểm đến, giờ rời, giờ về dự kiến; phân công trưởng đoàn (Trưởng tầng, Nhân viên chăm sóc hoặc Điều dưỡng) và người đi cùng có ca chồng thời gian chuyến | Chuyến: Đã lên lịch | 8.9, Q-161, Q-172, Q-214 |
| 7 | Trưởng tầng của tầng người cao tuổi | Đánh giá khả năng tham gia (Đạt / Không đạt kèm lý do), kể cả với chuyến toàn viện | Đăng ký: Đã đăng ký → Được đi / Không đi | 8.9, Q-161 |
| 8 | Điều dưỡng (phụ trách hoặc đi cùng) | Với liều trong khoảng đi: ghi "Giao thuốc mang theo", hoặc quyết định "không mang thuốc" có lý do | Liều: Mang theo, hoặc Tạm dừng | 8.9, BR-M07-03, Q-58, Q-171 |
| 9 | Trưởng đoàn (Trưởng tầng làm thay được, có lý do) | Điểm danh rời viện, trực tuyến; sớm nhất trước giờ rời dự kiến CFG-M04-13; chỉ người Đang lưu trú (bán trú: đã điểm danh đến). Rời viện bị chặn khi còn liều chưa xử lý ở bước 8 | Chuyến: Đang đi; người cao tuổi: Đang lưu trú → Hoạt động bên ngoài; công việc trong khoảng đi chuyển Hủy | 5.6, BR-M01-06, BR-M04-16, Q-171 |
| 10 | Điều dưỡng đi cùng; không có thì Điều dưỡng phụ trách theo báo lại | Ghi nhận liều Mang theo | Liều: Mang theo → Đã dùng / Không thực hiện | 11.3, BR-M04-16, Q-54 |
| 11 | Trưởng đoàn, Trưởng tầng | Gia hạn giờ về (có lý do); điểm danh về từng người | Người cao tuổi: Hoạt động bên ngoài → Đang lưu trú; Người phụ trách ca được báo để lập lại công việc | 8.9, BR-M04-17 |
| 12 | Trưởng đoàn, Trưởng tầng | Kết thúc điểm danh về | Chuyến: Đang đi → Đã về | spec 014 bảng trạng thái chuyến đi |
| 13 | Trưởng tầng được giao của tầng (hoặc Người phụ trách ca theo bước 14); Hệ thống | Mỗi ca, lập danh sách kiểm tra chất lượng: tự chọn công việc Hoàn thành, Hoàn thành trễ, đủ ít nhất [5%] (CFG-M04-11); chưa có danh sách tại mốc CFG-M09-04 thì hệ thống nhắc | Danh sách kiểm tra chất lượng | BR-M04-23, Q-163, Q-306, Q-307 |
| 14 | Trưởng tầng được giao của tầng; Người phụ trách ca của tầng khi Trưởng tầng được giao không có tên trong ca | Ghi Đạt / Không đạt kèm ghi chú trước hết ca. Không đạt thì lập công việc làm lại trong chính ca; không tự đổi trạng thái giường | Tỷ lệ Đạt vào báo cáo chất lượng theo nhân viên (18.2) | BR-M04-23, Q-168, Q-174, Q-254 |
| 15 | — | *(Bỏ theo Q-407)* Không còn bước hệ thống xét chuỗi ngày không tham gia hoạt động nhóm; nhân viên tự theo dõi và báo cáo | — | BR-M04-22, Q-407 |

**Nhánh ngoại lệ**

| Tình huống | Vai trò | Xử lý | Căn cứ |
| ---------- | ------- | ----- | ------ |
| Quá giờ về dự kiến cộng CFG-M04-07 mà chưa kết thúc điểm danh về | Hệ thống | Chuyến mang dấu "quá giờ về"; báo trưởng đoàn và Trưởng tầng mức Trung bình; quá thêm một lần CFG-M04-07 mà chưa gia hạn thì báo Quản lý viện | BR-M04-17, Q-172 |
| Thiếu người trong chuyến | Trưởng đoàn, người đi cùng (kể cả Điều dưỡng), Trưởng tầng | "Báo thiếu người" ngay trong chuyến; khi kết thúc điểm danh về, người chưa về và không rời đoàn chuyển "thiếu khi về". "Báo thiếu người" là lệnh ghi nhận sự cố khẩn cấp loại "đi lạc hoặc không trở về" (BF-06); với người "thiếu khi về", hệ thống tạo cảnh báo Khẩn cấp và trưởng đoàn hoặc Trưởng tầng ghi nhận sự cố. Hai lệnh này bắt buộc trực tuyến; mất kết nối thì gọi Trưởng tầng làm thay | 8.9, BR-M04-17, Q-307 |
| Người tham gia chuyển viện hoặc qua đời trong chuyến | Hệ thống | Đánh dấu "rời đoàn", không bị tính là thiếu người | 8.9, spec 014 FR-045 |
| Người thân muốn đón thẳng từ điểm đến | Trưởng đoàn; Hành chính, Trưởng tầng | Người cao tuổi phải được điểm danh về viện trước, rồi mới Cho tạm vắng theo quy trình đón (BF-12) | 8.9, Q-166 |
| Chuyến bị hủy, hoặc người chuyển "Không đi" sau khi đã giao thuốc | Hệ thống; Điều dưỡng phụ trách | Điều dưỡng phụ trách được nhắc ghi Nhận lại thuốc | 8.9, BR-M07-03, Q-58 |
| Chuyến dời sang ngày khác | Trưởng tầng | Mọi đánh giá khả năng tham gia phải làm lại | 8.9 |
| Trưởng đoàn cần chuyển giữa chuyến | Trưởng đoàn, Trưởng tầng | Chuyển cho người đi cùng là Trưởng tầng, Nhân viên chăm sóc hoặc Điều dưỡng, có lý do; không còn ai đủ điều kiện thì Trưởng tầng tạm chịu trách nhiệm và Quản lý viện được báo | 8.9, Q-161, Q-172 |
| Người bán trú tham gia buổi kết thúc sau giờ về theo lịch | Hành chính; Người đại diện | Chỉ đăng ký được khi Hành chính đã ghi nhận đồng ý về muộn của người đại diện cho đúng buổi; giờ về dự kiến dời theo buổi. Rút đồng ý trước giờ bắt đầu thì đăng ký bị hủy | 3.4, Q-167, Q-176 |
| Hết ngày của buổi mà đăng ký chưa có kết quả | Hệ thống | Đăng ký nhận "Không ghi nhận"; buổi mang dấu "điểm danh không đủ", hoặc "Không điểm danh" nếu chưa có lượt nào; báo người phụ trách và Trưởng tầng | 8.8, Q-169 |
| Khu bị khoanh vùng; người được gắn dấu "nghi nhiễm" | Hệ thống | Buổi trong viện chưa điểm danh trong khu và đăng ký bị bao trùm tự hủy; gỡ không khôi phục. Chuyến đang diễn ra không bị ảnh hưởng | BR-M04-15, BR-M05-11, Q-164, Q-165 |
| Điểm danh rời hoặc về ghi sai | Trưởng tầng | Đính chính có lý do: sửa thời điểm thực tế, hoặc "Hủy ghi nhận" khi chuyến chưa về (người bị ghi đi nhầm về lại Đang lưu trú) | 8.9, Q-170 |
| Mục kiểm tra chất lượng chưa được kiểm tra khi hết ca | Hệ thống | Mục thành "Quá hạn kiểm tra", báo Quản lý viện | BR-M04-23 |

**Điểm đã làm rõ**

- Trưởng đoàn và người đi cùng giữ nhiệm vụ tới khi chuyến về, kể cả khi hết ca (Q-161).
- Điều dưỡng được làm Trưởng đoàn, người phụ trách buổi, đăng ký và điểm danh như Nhân viên chăm sóc. Chỉ người đi cùng không có vai trò Trưởng tầng, Nhân viên chăm sóc hoặc Điều dưỡng mới bị giới hạn ở lệnh "Báo thiếu người". Liều Mang theo vẫn chỉ do Điều dưỡng ghi (Q-54).
- Lượt "bỏ giữa chừng" vẫn là Có mặt: tính phí và tính tham gia (Q-173).
- Chỉ Trưởng tầng được giao của tầng ghi kết quả kiểm tra chất lượng; Người phụ trách ca không có quyền này (BR-M04-23). Ngoại lệ: ca mà Trưởng tầng được giao không có tên trong ca (ví dụ ca đêm) thì Người phụ trách ca của tầng cũng ghi được; công việc do chính Người phụ trách ca làm không được chọn vào mẫu. Ca không có Trưởng tầng gồm cả ca mà Trưởng tầng có tên nhưng đã được ghi nhận vắng ca hoặc nghỉ đột xuất đã duyệt (Q-262).
- Chuyến đi dùng xe của viện phải có lịch xe (UC-90, 7.7) trước khi điểm danh rời viện.
- Lịch xe của chuyến đi theo chuyến: người đầu tiên được điểm danh rời viện thì lịch chuyển Đang dùng; "Kết thúc điểm danh về" thì Đã hoàn thành; chuyến hủy thì lịch Đã hủy; chuyến đổi giờ thì lịch dời theo (7.7). Chuyến đang đi được gia hạn giờ về thì giờ về của lịch xe dời theo; chồng lịch kế tiếp của cùng xe không chặn gia hạn, Quản lý viện và người đặt lịch kế tiếp được báo. Dời chuyến bị chặn nếu lịch xe ở giờ mới chồng lịch khác của cùng xe. Mọi bản ghi rời viện bị Hủy ghi nhận thì chuyến quay về Đã lên lịch và lịch xe về Đã đặt.

---

## BF-16 – Số dư và báo sắp hết tiền

Khởi phát: hợp đồng đầu tiên của người cao tuổi chuyển Hiệu lực (Q-482), lúc đó sổ số dư và sổ tiền cọc được mở. Kết thúc: số dư và tiền cọc được quyết toán khi kết thúc lưu trú (BF-10 bước 6a).

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | Hệ thống | Khi hợp đồng đầu tiên chuyển Hiệu lực (Q-225, Q-482): mở sổ số dư và sổ tiền cọc; cấp mã nộp tiền không đổi | Số dư: 0 | 15.9, DBR-28, 29 |
| 2 | Người thân (qua cổng) | Xem số tài khoản của viện, mã nộp tiền, mã QR (VietQR) có sẵn nội dung; chuyển khoản | — | 15.9, 23 |
| 3 | Kế toán | Nộp tiền mặt hoặc thu cọc tiền mặt: ghi số tiền, người nộp, ghi chú (số chứng từ của phần mềm kế toán nếu có). Hệ thống không cấp số phiếu, không chốt quỹ (Q-385) | Giao dịch: Đã xác nhận; số dư hoặc sổ cọc tăng | UC-85; 15.9, BR-M11-16 |
| 4 | Kế toán | Thấy tiền chuyển khoản về tài khoản của viện: ghi nhận khoản nộp (người cao tuổi theo mã nộp tiền trong nội dung, sổ số dư hoặc cọc, số tiền, ngày, ảnh chụp hoặc bản scan bill chuyển khoản; không nhập mã giao dịch ngân hàng, Q-483). Chuyển khoản gộp cọc và tiền nộp thì ghi trong một lệnh, hai giao dịch cùng bill. Tiền mặt, chuyển khoản dùng một form chung với Thu tiền ban đầu: một số tiền nhận, hệ thống lấp đủ cọc còn thiếu trước, còn lại vào số dư; điền sẵn phần thiếu so với chi phí chưa chốt (Q-484, Q-499) | Giao dịch nộp tiền: Đã xác nhận; số dư hoặc sổ cọc tăng | UC-86, BR-M11-12, DBR-29, Q-385, Q-483 |
| 7 | Hệ thống | Bảng chi phí Đã chốt (BF-09 bước 7): tạo giao dịch thanh toán bằng tổng bảng | Số dư giảm; số dư âm hiện "còn nợ" | BR-M11-11, DBR-30 |
| 8 | Bộ lập lịch | Hằng ngày tính số ngày còn đủ tiền = (số dư − chi phí chưa chốt của mọi bảng chưa chốt) ÷ phí lưu trú ngày (Q-228, Q-223); chi phí chưa chốt chỉ gồm các khoản Hành chính đã lập, không ước tính (Q-334). Dưới [15 ngày] (CFG-M11-04) hoặc số dư âm: báo người đại diện mức Trung bình (người không có quyền xem chi phí chỉ nhận phần "chung") và Kế toán mức Nhẹ; nhắc lại mỗi [7 ngày] (CFG-M11-05); chiều tốt lên không báo ngay, trừ khi có giao dịch nộp tiền (Q-252): nộp làm số ngày vượt ngưỡng thì tính lại ngay, dừng nhắc và báo người đại diện mức Nhẹ "đã ghi nhận khoản nộp"; nộp chưa đủ thì vẫn báo "đã ghi nhận khoản nộp" kèm tình trạng, chu kỳ nhắc giữ nguyên (Q-257). Chuyển khoản tính tại lúc Kế toán ghi nhận; thông báo này vẫn gửi khi đang dừng nhắc; điều chỉnh giảm khoản nộp được duyệt thì tính lại ngay, tình trạng xấu đi thì báo như lần chuyển mới (Q-268). Còn nợ quá CFG-M11-05 thì báo thêm Quản lý viện | Thông báo "sắp hết tiền" / "còn nợ" / "đã ghi nhận khoản nộp" | UC-87, BR-M11-13, Q-252, Q-257, Q-268 |
| 9 | Kế toán | Theo dõi danh sách số dư thấp và liên hệ gia đình | — | 15.9 |
| 10 | Kế toán; Quản lý viện | Lập hoàn tiền (giữa kỳ không vượt số dư − chi phí chưa chốt), điều chỉnh (bắt buộc lý do; sửa sai một giao dịch thì trỏ giao dịch đó); Quản lý viện duyệt, lúc duyệt kiểm tra lại số tiền và người nhận | Giao dịch: Chờ duyệt → Đã xác nhận / Từ chối / Đã hủy | BR-M11-10, 14, Q-229 |
| 11 | Kế toán | Xuất sao kê số dư (gồm giao dịch tiền cọc), tổng hợp số dư ra Excel hoặc PDF (Q-381) | — | UC-88; 15.9 |

**Điểm đã làm rõ**

- Người báo "sắp hết tiền" là **hệ thống** (Bộ lập lịch). Kế toán là người theo dõi và liên hệ gia đình (Q-211).
- Số dư thấp hoặc âm không chặn chăm sóc, thuốc, suất ăn (Q-219).
- Tiền cọc theo dõi riêng, không vào số dư (Q-219). Hợp đồng bị hủy trước khi Hiệu lực hoặc Hủy tiếp nhận mà còn cọc: Kế toán được nhắc lập hoàn cọc có duyệt; Hủy tiếp nhận không bị chặn (Q-225).
- Bảng bổ sung chưa chốt không chặn điều kiện "số dư và tiền cọc đã quyết toán" (Q-230, nhất quán Q-134).
- Phiếu báo phí và bảng quyết toán là chứng từ cho gia đình, không thay hóa đơn; hóa đơn, phiếu thu, phiếu chi, quỹ tiền mặt, đối soát ngân hàng làm ở phần mềm kế toán bên ngoài (15.9a, Q-377, Q-385).
- Hệ thống không kết nối với ngân hàng và không nhập sao kê; chuyển khoản do Kế toán ghi nhận bằng tay (Q-385).

---

## BF-17 – Nguy kịch và thực hiện nguyện vọng cuối đời

Khởi phát: Bác sĩ nhận định người cao tuổi nguy kịch. Kết thúc: lựa chọn theo nguyện vọng đã được thực hiện và cảnh báo "nguy kịch" được đóng.

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | Bác sĩ; Điều dưỡng khi không có Bác sĩ trực (dấu tạm, Q-218) | Ghi dấu nguy kịch, bắt buộc nhận định | Dấu nguy kịch: đang mở | UC-83, 9.5 |
| 2 | Hệ thống | Tạo cảnh báo Khẩn cấp "nguy kịch – thực hiện nguyện vọng cuối đời" (không gộp); báo đồng thời Bác sĩ trực, Điều dưỡng phụ trách, Trưởng tầng, Quản lý viện; hiển thị nguyện vọng Hiệu lực hoặc "chưa có nguyện vọng" | Cảnh báo: Mới | BR-M05-15 |
| 3 | Hệ thống | Báo người liên hệ chính và người đại diện mức Khẩn cấp (nội dung tối thiểu theo Q-72 nếu không thuộc bản đồng ý); báo Bác sĩ trực và Điều dưỡng phụ trách gọi xác nhận lại nguyện vọng theo thứ tự gọi, bắt đầu từ người đại diện | Nhắc gọi điện | BR-M05-16, BR-M13-02, Q-307 |
| 4 | Điều dưỡng hoặc Bác sĩ | Gọi, ghi kết quả: giữ nguyện vọng / phiên bản nguyện vọng mới / không liên lạc được | Kết quả xác nhận (nhóm 3) | UC-84, BR-M05-16 |
| 5a | Điều dưỡng, Bác sĩ | Lựa chọn "chuyển bệnh viện điều trị tích cực": thực hiện Chuyển viện | Người cao tuổi: Điều trị tại bệnh viện; dấu nguy kịch tự gỡ | UC-16, BR-M05-14 |
| 5b | Hành chính hoặc Trưởng tầng | Lựa chọn "đưa về nhà": Cho tạm vắng lý do "về nhà theo nguyện vọng cuối đời", qua quy trình đón (BF-12); Hành chính lập hồ sơ kết thúc lưu trú khi gia đình quyết định (Q-218) | Người cao tuổi: Tạm vắng | 6.7, 6.8 |
| 5c | Bác sĩ | Lựa chọn "ở lại viện chăm sóc giảm nhẹ": ghi quyết định; Bác sĩ xem xét kế hoạch chăm sóc, Điều dưỡng phụ trách được báo để biết (Q-491) | Kế hoạch mới theo BF-08 bước 5–6 | BR-M04-20 |
| 6 | Bác sĩ, Điều dưỡng | Đóng cảnh báo kèm lựa chọn đã thực hiện. Chỉ đóng được khi đã có kết quả xác nhận lại nguyện vọng (bước 4) và đã ghi lựa chọn | Cảnh báo: Đã đóng | BR-M05-15 |
| 7 | Bác sĩ; Hệ thống | Bác sĩ gỡ dấu nguy kịch khi tình trạng ổn định, có lý do. Dấu tự gỡ khi người cao tuổi chuyển trạng thái cuối hoặc Điều trị tại bệnh viện. Ghi lại dấu sau khi đã gỡ thì tạo cảnh báo mới | Dấu nguy kịch: đã gỡ | 9.5 |

**Điểm đã làm rõ**

- Không liên lạc được ai: người xử lý làm theo nguyện vọng Hiệu lực. Chưa có nguyện vọng: Bác sĩ quyết định theo chuyên môn và ghi lý do (BR-M05-16).
- Nếu có sự cố khẩn cấp cùng lúc (ngừng thở, ngã…), BF-06 và thẻ thông tin khẩn cấp vẫn áp dụng, gồm cả xác nhận "đã đối chiếu nguyện vọng" (BR-M05-13).
- Phiếu nguyện vọng do người cao tuổi ký khi tự quyết được, không tự quyết được thì người đại diện của người bệnh ký; ý kiến khác nhau thì theo ý người cao tuổi (Q-216, Q-348). Bác sĩ ghi nhận việc người cao tuổi có tự quyết được quyết định này không, kèm ngày xem lại (BR-M01-15).

---

## BF-18 – Mua sắm của bộ phận

Khởi phát: một bộ phận cần mua nguyên liệu, tài sản hoặc thuê sửa chữa, bảo trì (loại "thuốc" bỏ từ 2026-11-28 vì viện không cấp thuốc, Q-461). Kết thúc: yêu cầu mua sắm Đã đối chiếu (hoặc Từ chối, Đã hủy).

| Bước | Vai trò | Hoạt động | Trạng thái / kết quả | Căn cứ |
| ---- | ------- | --------- | -------------------- | ------ |
| 1 | Bộ lập lịch | Tài sản tới hạn bảo trì: nhắc Phụ trách bộ phận (bếp tự theo dõi nguyên liệu ngoài hệ thống, Q-392) | — | BR-M03-17 |
| 2 | Phụ trách bộ phận | Lập yêu cầu mua sắm: loại, các dòng, số tiền dự kiến, lý do, ngày cần; gửi duyệt | Yêu cầu: Nháp → Chờ duyệt | UC-94; 15.10 |
| 3 | Quản lý viện | Duyệt về chi phí (được giảm số tiền, có lý do) hoặc từ chối có lý do. Phụ trách bộ phận không duyệt (Q-284) | Chờ duyệt → Đã duyệt / Từ chối | 15.10 |
| 4 | Bộ phận (Phụ trách bộ phận, nhân viên bộ phận) | Tự mua ngoài hệ thống; lưu chứng từ | — | 15.10 |
| 4a | Kế toán | Đường tạm ứng: ghi đã đưa tiền cho bộ phận: số tiền không quá số được duyệt, ngày, hình thức (tiền mặt hoặc chuyển khoản); ghi một lần; việc đưa tiền làm ngoài hệ thống | Đã duyệt (kèm ghi đã đưa tiền) | BR-M11-25, Q-470 |
| 4b | Phụ trách bộ phận | Mua gấp trước khi duyệt: chỉ khi mọi dòng chọn từ bảng Hàng được phép mua gấp của bộ phận (còn Hiệu lực, trong hạn mức, không phải tài sản), kèm lý do không chờ duyệt được, chứng từ, ngày mua không trước ngày lập yêu cầu. Yêu cầu mặc nhiên được duyệt theo bảng, là tự ứng, sang thẳng Chờ đối chiếu; Quản lý viện được báo. Ngoài bảng thì chặn, chờ duyệt | Nháp, Chờ duyệt → Chờ đối chiếu | BR-M11-24, Q-469 |
| 5 | Phụ trách bộ phận | Ghi vào hệ thống, gắn yêu cầu: ghi tăng tài sản, ghi kết quả bảo trì thuê ngoài. Nguyên liệu không nhập kho (Q-392) | Tài sản Sẵn sàng | BR-M11-17; 7.7 |
| 6 | Phụ trách bộ phận | Ghi đã mua: số tiền thực tế, ngày, nhà cung cấp, ảnh chứng từ. Vượt số được duyệt quá [10%] (CFG-M11-07) vẫn ghi được nhưng bắt buộc lý do; yêu cầu mang dấu "vượt" và Quản lý viện được báo (bước 7a); mua bằng tiền túi thì đánh dấu "tự ứng", chỉ khi chưa ghi đã đưa tiền (bước 4a) | Đã duyệt → Chờ đối chiếu | BR-M11-18, UC-95, Q-468 |
| 7 | Kế toán | Đối chiếu chứng từ với số đã ghi (loại tài sản: với tổng nguyên giá tài sản đã ghi tăng): xác nhận khớp (yêu cầu có phần vượt phải được Quản lý viện chấp nhận trước, bước 7a), trả lại (thiếu chứng từ) hoặc ghi lệch | Chờ đối chiếu → Đã đối chiếu (yêu cầu tự ứng: Chờ thanh toán cho người mua) / Đã duyệt / Lệch | BR-M11-19 |
| 7a | Quản lý viện | Chấp nhận phần vượt số được duyệt của yêu cầu đã ghi vượt, bắt buộc lý do | Chờ đối chiếu (Kế toán xác nhận khớp được) | BR-M11-18, Q-468 |
| 8 | Quản lý viện | Xử lý yêu cầu Lệch: chấp nhận lệch (đóng) hoặc yêu cầu bộ phận hoàn tiền (yêu cầu ở lại Lệch), có lý do | Lệch → Đã đối chiếu (yêu cầu tự ứng: Chờ thanh toán cho người mua, không có nhánh yêu cầu hoàn tiền), hoặc Lệch (chờ hoàn tiền) | 15.10, Q-468 |
| 8a | Kế toán | Xác nhận bộ phận đã hoàn tiền (việc hoàn tiền làm ngoài hệ thống) | Lệch (chờ hoàn tiền) → Đã đối chiếu | BR-M11-19, Q-468 |
| 8b | Kế toán | Yêu cầu tự ứng: xác nhận đã thanh toán cho người mua: số tiền không quá số đã ghi mua (ít hơn thì kèm lý do), ngày, hình thức; việc trả tiền làm ngoài hệ thống. Người ghi đã mua không tự xác nhận | Chờ thanh toán cho người mua → Đã đối chiếu | BR-M11-25, Q-470 |
| 9 | Bộ lập lịch | Đã duyệt quá [30 ngày] chưa ghi đã mua: nhắc Phụ trách bộ phận; Chờ đối chiếu quá [7 ngày]: nhắc Kế toán (nhắc Quản lý viện nếu còn phần vượt chờ chấp nhận); Lệch chờ hoàn tiền quá [7 ngày]: nhắc Kế toán; Chờ thanh toán cho người mua quá [7 ngày]: nhắc Kế toán | — | BR-M11-20, Q-468 |

**Điểm đã làm rõ**

- Quản lý viện không vận hành kho, tài sản; chỉ duyệt yêu cầu mua sắm, duyệt thanh lý, chuyển tài sản giữa bộ phận và xử lý lệch (Q-284, 7.7, 19.3).
- Yêu cầu mua sắm không sinh chi phí cho người cao tuổi. Mua hộ cho người cao tuổi theo đề nghị mua hộ (BF-09, BR-M11-07).
- Hàng được tặng hoặc chuyển từ nơi khác nhập không cần yêu cầu mua sắm, nhưng phải ghi nguồn.
- Yêu cầu Đã duyệt chỉ Hủy được khi chưa có tài sản hoặc kết quả bảo trì gắn vào; đã có thì phải ghi đã mua cho phần đã thực hiện (bước 6).
- Kế toán không lập, không duyệt yêu cầu và không được giao nhiệm vụ Phụ trách bộ phận; Phụ trách bộ phận Hành chính – Kế toán là Hành chính (Q-293). Người ghi đã mua không tự đối chiếu.
- Mỗi bộ phận luôn có một Phụ trách bộ phận; không ai làm thay, kể cả Quản lý viện. Bộ phận chưa có Phụ trách bộ phận thì bước 2, 5, 6 bị chặn và Quản lý viện được nhắc chỉ định (Q-292).
- Với yêu cầu loại tài sản, Kế toán đối chiếu chứng từ với tổng nguyên giá các tài sản gắn yêu cầu; nguyên giá bắt buộc khi ghi tăng tài sản mua mới (Q-294).
- Hóa đơn thực tế vượt quá mức cho phép không còn bị chặn (Q-468): bộ phận ghi kèm lý do, Quản lý viện chấp nhận phần vượt, nên một hóa đơn không phải tách thành hai yêu cầu như trước. Quản lý viện không chấp nhận thì Kế toán trả lại, bộ phận ghi đã mua lại.
- Yêu cầu hoàn tiền không đóng ngay: yêu cầu ở lại Lệch (hiện "chờ hoàn tiền") cho tới khi Kế toán xác nhận bộ phận đã hoàn, để không đóng yêu cầu khi tiền chưa về.
- Mua gấp (Q-469): Quản lý viện duyệt trước ở cấp danh mục bằng bảng Hàng được phép mua gấp của từng bộ phận. Mua trong bảng, trong hạn mức thì mặc nhiên được duyệt, nên nhân viên không bị từ chối sau khi đã chi tiền; ngoài bảng hoặc vượt hạn mức thì vẫn phải chờ duyệt. Màn lập dòng hiện các mục của bảng để chọn, không điền sẵn, không xếp hạng.
- Hai đường chi tiền (Q-470): tạm ứng (Kế toán ghi đã đưa tiền, bộ phận dùng tiền đó đi mua) và tự ứng (nhân viên bỏ tiền túi, Kế toán thanh toán lại sau khi đối chiếu). Hệ thống chỉ ghi nhận, việc đưa và trả tiền làm ngoài hệ thống (Q-385). Yêu cầu tự ứng không có nhánh hoàn tiền.
