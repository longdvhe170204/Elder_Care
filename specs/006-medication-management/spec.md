# Feature Specification: Quản lý thuốc

**Feature Branch**: `006-medication-management`

**Created**: 2026-09-26

**Status**: Draft

**Input**: User description: "Quản lý đơn thuốc, liều và thực hiện thuốc theo docs/business/nghiep-vu.md Module 07 (mục 11): đơn thuốc không sửa liều, đổi liều bằng đơn thay thế; kiểm tra trùng hoạt chất và dị ứng; hệ thống sinh từng liều với cửa sổ thời gian; vòng đời liều (đúng giờ, trễ, bỏ lỡ, từ chối, tạm dừng, mang theo); thuốc khi cần có giới hạn khoảng cách và số lần; đối chiếu thuốc bắt buộc khi tiếp nhận và khi trở về từ bệnh viện; thuốc gia đình gửi phải đối chiếu trước khi dùng và được theo dõi số lượng. Không quản lý kho thuốc tổng thể."

## Clarifications

### Session 2026-09-26

- Q: Khi người cao tuổi đi hoạt động ngoài viện hoặc Tạm vắng có mang thuốc, ai ghi nhận liều Mang theo? → A: Chỉ Điều dưỡng (FR-026). Điều dưỡng đi cùng thì ghi tại chỗ; không có điều dưỡng đi cùng thì Điều dưỡng phụ trách ghi sau khi người cao tuổi trở về, theo báo lại của nhân viên đi cùng hoặc người thân, gắn căn cứ "ghi theo báo lại" và lưu người báo lại. Permission Matrix 4.4 giữ nguyên (đề xuất Q-54).
- Q: Ai được xác nhận phiếu đối chiếu thuốc, và người lập phiếu có được tự xác nhận không? → A: Bác sĩ hoặc Điều dưỡng lập, một Bác sĩ hoặc Điều dưỡng khác xác nhận (quy tắc hai người, không tự xác nhận), áp như nhau khi cơ sở có hay không có phạm vi khám chữa bệnh; phiếu có dòng tạo đơn nội bộ chỉ Bác sĩ có quyền kê đơn (FR-005) xác nhận (đề xuất Q-55). *(Sửa theo Q-461, 2026-11-27: viện có một Bác sĩ, không áp quy tắc hai người; phiếu Điều dưỡng lập do Bác sĩ xác nhận, Bác sĩ lập thì tự xác nhận; không còn đơn nội bộ.)* *(Sửa theo Q-473, 2026-11-30: chỉ Bác sĩ xác nhận, Điều dưỡng bị 403 `DOCTOR_REQUIRED`; bỏ điều kiện có quyền kê đơn hợp lệ.)*
- Q: Số lần tối đa mỗi ngày của thuốc khi cần (PRN) tính theo ngày dương lịch hay 24 giờ trượt? → A: 24 giờ trượt, đếm các lần Đã dùng trong 24 giờ liền trước thời điểm dùng mới (đề xuất Q-56).
- Q: Với người mới tiếp nhận, phiếu đối chiếu có được lập và xác nhận trước khi Hoàn tất tiếp nhận không? → A: Có; phiếu "tiếp nhận" được lập, gửi, xác nhận khi hồ sơ còn Đang tiếp nhận; đơn tạo ra chờ và có hiệu lực ngay tại lệnh Hoàn tất tiếp nhận; nếu tới lúc đó phiếu chưa xác nhận thì áp quy tắc cũ (không có liều, hạn CFG-M07-05 tính từ Hoàn tất tiếp nhận) (đề xuất Q-57).
- Q: Khi thuốc được giao mang theo lúc Tạm vắng hoặc đi hoạt động ngoài viện, số lượng thuốc gia đình gửi và chi phí thuốc viện được tính lúc giao hay theo từng liều? → A: Lúc giao: điều dưỡng ghi "Giao thuốc mang theo" (số lượng từng đơn), trừ số lượng thuốc gia đình gửi và tạo chi phí nháp thuốc viện ngay; khi trở về ghi "Nhận lại" để cộng lại / giảm chi phí; liều ghi sau đó không trừ hay tính phí lần nữa (đề xuất Q-58).

### Session 2026-09-26 (lượt 2, sau checklist business-rules)

- Sửa lỗi, không phải quyết định mới: bảng FR-021 bỏ việc khôi phục liều khi trở về từ Điều trị tại bệnh viện, để khớp BR-M07-09 và FR-034 (checklist CHK018).
- Q: Người thân không có bản đồng ý chia sẻ dữ liệu có được xem phiếu đối chiếu đã xác nhận và nhận thông báo nêu tên thuốc sắp hết không? → A: Thuốc gia đình gửi (tên, số lượng còn, hạn dùng, trạng thái) và thông báo sắp hết/hết hạn dùng không cần bản đồng ý; phiếu đối chiếu chỉ xem được khi có bản đồng ý đang hiệu lực bao gồm người thân đó (đề xuất Q-59).
- Q: Người cao tuổi trở về sớm, liều Mang theo chưa tới giờ đã thuộc một lần giao thuốc (đã trừ số lượng, đã tính phí); khi điều dưỡng cho dùng liều đó ở viện thì tính thế nào? → A: Liều thôi thuộc lần giao; điều dưỡng ghi "Nhận lại" gồm cả thuốc của liều chưa dùng, liều dùng ở viện trừ số lượng và tính phí như bình thường; nếu lần giao còn mở khi xác nhận liều thì hệ thống nhắc ghi nhận lại, không chặn (đề xuất Q-60).
- Q: Khi người cao tuổi không có điều dưỡng được phân công trong ca, ai thấy và ai được xác nhận liều của người đó? → A: Liều thành "liều chung của tầng": mọi Điều dưỡng có ca tại tầng thấy và người có giấy phép còn hiệu lực xác nhận được; Trưởng tầng và Người phụ trách ca được thông báo (đề xuất Q-61).
- Q: Khi mất kết nối đúng lúc cần phát thuốc kiểm soát đặc biệt (bắt buộc xác nhận trực tuyến) thì xử lý thế nào? → A: Vẫn cho dùng, ghi tạm ngoài hệ thống; ghi trực tuyến ngay khi có kết nối với thời điểm dùng thực tế, nhãn "ghi sau mất kết nối", luôn chuyển "chờ xem lại" cho một Điều dưỡng khác người ghi (Người phụ trách ca nếu là Điều dưỡng) (xem Q-66); trạng thái liều theo thời điểm dùng thực tế (đề xuất Q-62).
- Q: Ngoài bắt buộc xác nhận trực tuyến, hệ thống có cần kiểm soát pháp lý riêng cho thuốc gây nghiện, hướng thần (người chứng kiến, đếm số lượng còn) không? → A: Không bổ sung ở spec này; giữ phạm vi hiện tại (trực tuyến và xem lại khi mất kết nối) và đưa thành quyết định còn mở cho Quản lý viện và tư vấn pháp lý (đề xuất Q-63, mục 24.1).
- Q: Người cao tuổi qua đời hoặc kết thúc lưu trú khi lần giao thuốc mang theo còn Chờ nhận lại thì xử lý thế nào? → A: Như thuốc gia đình gửi: lần giao chưa Đã nhận lại chặn Kết thúc lưu trú (trừ ngoại lệ được duyệt) và là một mục của danh sách việc sau qua đời; Điều dưỡng ghi Nhận lại, kể cả số lượng 0 với lý do "người thân giữ lại" (đề xuất Q-64).
- Q: Khi người cao tuổi trở về sớm, điều dưỡng có được dùng viên thuốc đã giao mang theo cho liều ở viện không? → A: Chỉ sau khi đã ghi "Nhận lại" viên đó vào lô; liều ở viện luôn trừ lô và tính phí như bình thường (đề xuất Q-65).
- Q: Ai xem lại bản ghi thuốc kiểm soát đặc biệt "ghi sau mất kết nối"? → A: Chỉ Điều dưỡng khác người ghi: Điều dưỡng giữ nhiệm vụ Người phụ trách ca, nếu không có thì Điều dưỡng khác có ca tại tầng; người xem lại tự đính chính khi cần; Trưởng tầng chỉ được thông báo (đề xuất Q-66).

### Cập nhật 2026-09-26 (đồng bộ với spec 008)

Spec 008 đã chốt khi clarify (Q-85): từ giờ bắt đầu ca sau mà bàn giao chưa được xác nhận, liều chưa đóng và liều Mang theo chờ ghi nhận của điều dưỡng ca trước đã hết ca trở thành liều chung của tầng. FR-026a được bổ sung cho khớp.

### Cập nhật 2026-09-26 (đồng bộ với spec 009)

Spec 009 đã chốt mức cho các thông báo của spec này (spec 009 FR-043b): đơn thuốc sắp hết hạn (FR-017) là Nhẹ; nhắc liều Trễ, người cao tuổi chưa có điều dưỡng phụ trách (FR-026a), liều thuốc kiểm soát đặc biệt "chờ xem lại" (FR-029), phiếu đối chiếu cần hoàn thành là Trung bình; thuốc gia đình gửi sắp hết gửi người thân (FR-046) là Trung bình với nội dung chia phần "chung" và "sức khỏe" (Q-116); FR-046 được sửa cho khớp. Thông báo "người cao tuổi chưa có điều dưỡng phụ trách" của FR-026a gửi spec 009 với cách thay "không thay" vì spec này đã tự xử lý bằng liều chung (spec 009 FR-010, Q-110).

### Cập nhật 2026-09-27 (đồng bộ với spec 010)

Spec 010 và tài liệu nguồn (6.4, 11.4, 15.2) đã chốt hai điểm, và các FR của spec này được sửa theo:
- **Q-139, FR-040 và FR-033:** thuốc mua hộ được tiếp nhận như thuốc gia đình gửi, có tham chiếu tới đề nghị mua hộ; liều của nó không sinh chi phí.
- **FR-003:** đơn giá thuốc nguồn viện nằm trong danh mục vật phẩm có phiên bản đơn giá của feature 004 (FR-034, FR-035).

### Cập nhật 2026-11-26 (BF-07 Đợt 1 → Đợt 6)

- **Bỏ Nhận liều & Liều chung tầng:** bỏ endpoint `claim`/`release` và cơ chế tự giải phóng sau 15 phút; chỉ Điều dưỡng được phân công trong ca (hoặc phụ trách tạm theo BR-M07-31) mới xác nhận liều.
- **Đơn nhiều dòng thuốc & thời hạn:** hỗ trợ `POST /residents/{residentId}/prescriptions/batch` gom nhóm bằng `prescriptionGroupId`; bắt buộc `endedAt >= startedDate`; giữ nguyên luồng PRN hiện tại.
- **Không kê đơn nội bộ (Q-461, 2026-11-27):** viện không khám chữa bệnh, không kê đơn; mọi đơn là đơn của cơ sở y tế bên ngoài (FR-006). Bỏ kê nội bộ, chặn thuốc `specialControl`, cờ `allowInternalPrescribe`, `indication` bắt buộc và giới hạn 30/90 ngày của đơn nội bộ.
- **Điều kiện chỉ số & Tạm giữ 1 liều & Lịch sử liều:** bổ sung `measurementConditions` trên đơn; `POST /medication-doses/{doseKey}/hold` chuyển đúng 1 liều sang `SUSPENDED` không ngừng cả đơn; bổ sung `GET /medication-doses/history` phục vụ màn Theo dõi liều theo ngày.
- **Thiết kế lại Đối chiếu thuốc:** Điều dưỡng tự động lấy đơn hiện tại để so sánh song song và ghi nhận `nurseFinding` (lưu nháp / gửi bác sĩ, không tự chọn quyết định); Bác sĩ chọn 1 trong 4 quyết định (`CONTINUE`, `DISCONTINUE`, `CHANGE_DOSE`, `ADD_NEW`) hoặc trả lại kèm lý do; Bác sĩ trực tiếp lập phiếu được tự xác nhận; ghi nhận `lastHospitalDoseAt` khi trở về từ bệnh viện.
- **Thuốc gia đình gửi & Liều trễ/sự cố:** mở rộng kiểm tra tiếp nhận lên 8 tiêu chí, chặn `confirmUse` khi khác hàm lượng (`CONCENTRATION_MISMATCH`); phân biệt *Uống muộn thực tế* vs *Quên ghi nhận* và phân loại sự cố khi xác nhận liều.

### Cập nhật 2026-11-29 (Q-475, Nhận thuốc bắt buộc)

- **Nhận thuốc:** thay "Nhận liều" của Q-428 (đã bỏ ngày 2026-11-26). Điều dưỡng được xác nhận liều ghi Nhận thuốc (`POST /medication-doses/{doseKey}/receive`) cho liều Đến giờ, Trễ, Hoãn; hệ thống lưu người nhận, giờ nhận, không hết hạn. Đã dùng, Đã dùng muộn, Từ chối trả 409 `DOSE_NOT_RECEIVED` khi chưa nhận và 409 `DOSE_RECEIVED_BY_OTHER` khi người khác đã nhận; Hoãn, Không thực hiện, Tạm giữ không cần nhận. Người nhận Trả lại thuốc (`/return`, bắt buộc lý do) khi chưa có kết quả. Không áp PRN, Mang theo, ghi theo báo lại, đính chính Đã dùng muộn. Ngoại tuyến: nội dung `M07.DOSE_RESULT` mang `receivedAt`, máy chủ ghi lần nhận khi đồng bộ, bản tới trước thắng; thuốc kiểm soát đặc biệt nhận trực tuyến (FR-026, FR-029).

### Cập nhật 2026-09-27 (đồng bộ với spec 014)

Spec 014 và tài liệu nguồn (8.9, BR-M04-16, BR-M07-03, Q-54, Q-58, Q-171) đã chốt:
- Điều dưỡng ghi được lệnh "Không mang thuốc" cho người đi chuyến ngoài viện; liều trong khoảng đi chuyển Tạm dừng như Tạm vắng không mang thuốc. Feature 014 chặn điểm danh rời viện khi còn liều trong khoảng đi mà chưa có lần giao thuốc mang theo hoặc lệnh này (FR-048b mới).
- Chuyến bị hủy, người chuyển "Không đi", hoặc chuyến dời sang ngày khác sau khi đã giao thuốc thì điều dưỡng phụ trách được nhắc Nhận lại; đính chính thời điểm rời/về làm liều được tính lại (FR-048b).
- BR-M04-16 được làm rõ theo Q-54: liều Mang theo chỉ do Điều dưỡng ghi nhận (FR-027 không đổi).

### Cập nhật 2026-09-28 (đồng bộ với spec 016, rà chéo)

Spec 016 dùng dữ liệu liều và phiếu đối chiếu của spec này cho báo cáo sức khỏe. FR-051 được bổ sung đủ định nghĩa (tử số, mẫu số, liều bị loại, ca của liều, phiếu quá hạn) để là căn cứ cho feature 016 FR-043, FR-044; bảng giao tiếp có thêm dòng "Cung cấp 016". Không có thay đổi về hành vi của spec này.

### Session 2026-09-30 (rà soát vận hành)

- Q: Thuốc gia đình gửi sắp hết chỉ báo gia đình một lần có đủ không? → A: Không. Thêm mốc nhắc lần hai CFG-M07-07 (mặc định \[2 ngày\] dùng): gửi lại người liên hệ chính, người đại diện và báo thêm Điều dưỡng phụ trách, mức Trung bình; mỗi mốc một lần mỗi khi số ngày còn lại đi xuống qua mốc (Q-247).

### Session 2026-10-01 (/speckit-clarify, checklist cross-feature)

- Q: Số ngày dùng còn lại của thuốc gia đình gửi rơi qua cả hai mốc nhắc cùng lúc thì gửi một hay hai thông báo? → A: Một thông báo, của mốc CFG-M07-07 (người thân và Điều dưỡng phụ trách); mốc CFG-M07-06 coi như đã báo. Lần tiếp nhận đầu mà số ngày đã dưới mốc cũng tính là một lần vượt mốc (Q-264).
- Q: Hai lần nhắc thuốc gia đình gửi sắp hết dùng khóa sự kiện nào, và ai nhận khi chưa có Điều dưỡng phụ trách? → A: Khóa sự kiện là (thuốc gia đình gửi của đơn, mốc, số thứ tự lần vượt mốc); khi chưa có Điều dưỡng phụ trách thì người nhận thay theo feature 009 FR-010 (Người phụ trách ca của tầng, rồi Trưởng tầng).

### Session 2026-10-01 (đánh giá checklist business-rules)

Các điểm dưới đây do nhóm phân tích quyết định khi đánh giá checklist business-rules; không đổi quy tắc ở tài liệu nguồn, trừ các đề xuất nêu ở mục "Điểm cần báo lại".

- Q: Nhắc khi liều Trễ gửi một lần hay lặp lại; cảnh báo Bỏ lỡ do ai xử lý? → A: Một lần tại lúc chuyển Trễ; cảnh báo Bỏ lỡ do feature 007 giao người phụ trách theo quy tắc của nó (CHK003).
- Q: Ai đính chính phiếu đối chiếu Đã xác nhận? → A: Người thực hiện hoặc người xác nhận của phiếu lập; một Bác sĩ hoặc Điều dưỡng khác xác nhận (quy tắc hai người); đính chính không đổi đơn thuốc (CHK004).
- Q: Một lô thuốc gia đình gửi có gắn được nhiều đơn không? → A: Có, với các đơn cùng thuốc của cùng người (ví dụ một đơn định kỳ và một đơn PRN); số ngày dùng còn lại tính trên tổng lượng dùng mỗi ngày của các đơn dùng chung lô (CHK006).
- Q: Hủy thay đổi liều trước thời điểm hiệu lực của đơn thay thế? → A: Ngừng đơn thay thế khi nó còn Chờ hiệu lực thì, trong cùng lệnh, đơn cũ thôi bị ngừng và liều của đơn cũ được sinh lại; ngừng đơn cũ sớm hơn thì đơn thay thế vẫn có hiệu lực đúng hạn và người thực hiện được cảnh báo khoảng không có liều (CHK007).
- Q: "Cùng một thuốc" khi đếm từ chối liên tiếp? → A: Cùng mục trong danh mục thuốc, hoặc các đơn nối nhau qua chuỗi "thay thế cho" (CHK011).
- Q: Giới hạn PRN đếm qua mấy cấp thay thế? → A: Toàn bộ chuỗi thay thế (CHK012).
- Q: "Có căn cứ từ cơ sở kê" là gì? → A: Bắt buộc ghi cơ sở kê, người chỉ định, ngày và hình thức (đơn hoặc toa mới, giấy ra viện, hoặc xác nhận qua điện thoại kèm người gọi, người trả lời, thời điểm); có giấy tờ thì đính kèm ảnh (CHK016).
- Q: Hoàn trả ít hơn số lượng còn trên hệ thống? → A: Không; số lượng trả phải bằng số lượng còn của lô, thực tế khác thì Kiểm kê điều chỉnh trước (CHK017).
- Q: Hai thiết bị ngoại tuyến cùng xác nhận một liều? → A: Bản hệ thống nhận trước được giữ; bản sau bị từ chối và giữ nội dung; nếu cả hai đều là Đã dùng thì tạo cảnh báo mức Trung bình "nghi dùng trùng liều" (CHK032).
- Q: Tầng không có điều dưỡng nào trong ca? → A: Báo ngay Trưởng tầng và Quản lý viện để phân công; liều vẫn theo vòng đời thường (CHK044).
- Q: Một lượt vắng có nhiều lần giao thuốc mang theo không? → A: Có; mỗi lần giao có vòng đời riêng và được nhận lại riêng (CHK045).
- Q: Người thân nào xem được thuốc gia đình gửi? → A: Mọi người thân có quan hệ Hiệu lực với người cao tuổi và có tài khoản cổng (CHK051).

### Cập nhật 2026-10-06 (đồng bộ Q-280 → Q-288, quyết định của chủ dự án)

- **Q-282, Q-283**: bỏ vai trò Nhân viên vệ sinh và Dinh dưỡng viên khỏi danh sách vai trò không xem thông tin thuốc (FR-049). Bác sĩ vốn xem mọi đơn, liều nên không đổi quyền.

### Cập nhật 2026-10-06, lượt 3 (rà tham chiếu tới tài liệu nguồn)

- FR-048b: căn cứ trước đây trích nhãn "(Bổ sung, spec 014)" của BR-M07-03, nhãn này đã bị xóa khi làm sạch tài liệu nguồn; sửa thành BR-M07-03 "không mang thuốc", Q-58, Q-171. Không đổi yêu cầu.

### Cập nhật 2026-10-06, lượt 4 (đồng bộ Q-306, Q-307: hệ thống không tự sinh, tự tạo, tự gợi ý)

- **Q-306, lịch thuốc**: hệ thống không lập sẵn bản ghi liều; lịch thuốc tính các liều từ đơn Hiệu lực để hiển thị và để xét Đến giờ, Trễ, Bỏ lỡ. Bỏ CFG-M07-03. Các chỗ "sinh liều" đổi thành "lịch thuốc tính liều" (mục C, User Story 2, 3, 5, Edge Cases, SC-001).
- **Q-306, phiếu đối chiếu**: hệ thống không tự tạo phiếu và không tạo sẵn dòng. Khi Hoàn tất tiếp nhận hoặc Ghi nhận trở về, đơn chuyển Tạm dừng và hệ thống báo; Bác sĩ hoặc Điều dưỡng lập phiếu và tự thêm dòng; gửi xác nhận bị chặn khi còn đơn "chờ đối chiếu" hoặc thuốc đang dùng khi tiếp nhận chưa có dòng; hạn CFG-M07-05 tính từ lệnh (FR-034, FR-034a, bảng FR-035, User Story 4, SC-005).
- **Q-306, chi phí**: liều nguồn viện Đã dùng, lần dùng PRN nguồn viện và lần giao mang theo là sự kiện tính phí; Hành chính lập khoản ở feature 010 (FR-025a, FR-033, FR-048a).
- **Q-307**: bỏ "đề xuất lô hạn dùng sớm nhất": điều dưỡng tự chọn lô, hệ thống chỉ kiểm tra (FR-044). Phiếu còn Mở không tự thêm dòng khi thuốc đang dùng khi tiếp nhận thay đổi; hệ thống báo người thực hiện (FR-034a). Bỏ các câu "gợi ý" trong thông báo chặn. Liều cần ghi vào bàn giao do người bàn giao ghi (FR-028, FR-048a).

### Cập nhật 2026-10-10, lượt 2 (đồng bộ Q-311, Q-312, Q-327 → Q-329 và câu chữ sau rà soát điểm báo lại của plan)

- FR-046 tính số ngày còn lại theo nhóm dùng chung (BR-M07-18).
- **Q-312**: dấu "thuốc đã bỏ" tính khi hiển thị, người thực hiện tự sửa dòng (BR-M07-22). Sửa FR-034a.
- **Q-327**: Bỏ lỡ → Đã dùng khi đồng bộ muộn bằng bản đính chính. Sửa FR-029.
- **Q-328**: bàn giao không bị chặn bởi bản ghi chờ xem lại; SC-012 là chỉ tiêu theo dõi.
- **Q-329**: liều sau thời điểm qua đời chỉ hiện dấu "cần rà soát". Sửa Edge Case.
- **Q-311**: thêm FR-053 (mức thông báo). Edge Case "chuyển lại bệnh viện" sửa theo Q-306 (người thực hiện lập phiếu mới).

### Cập nhật 2026-10-11 (đồng bộ Q-337 → Q-345 sau đối chiếu tài liệu gốc DOCX)

Chủ dự án chốt Q-337 → Q-345 (docs/business/nghiep-vu.md 24.2) sau khi đối chiếu với tài liệu gốc DOCX "nghiep-vu-quan-ly-vien-duong-lao.docx" (lưu ngoài kho mã từ 2026-10-15; bản cũ ở commit a2ff357); các Q đã chốt trước được giữ. Thay đổi ở spec này:

- **Q-337**: thêm mục I (FR-054, FR-055): Điều dưỡng ghi lần tiếp nhận thuốc cung ứng theo yêu cầu mua sắm loại "thuốc" của feature 019 (Đạt / Không đạt kèm sai lệch); không tồn kho, không tính phí, không đổi đơn, liều. Phạm vi, bảng nhóm dữ liệu, bảng giao tiếp (019), FR-053, Key Entities, SC-015 sửa theo.
- **Q-340**: thêm phiếu đối chiếu lý do "theo yêu cầu chuyên môn" (FR-034b, bảng FR-035, User Story 4 kịch bản 11): bắt buộc lý do, không tạm dừng đơn, không có hạn, hệ thống không tự lập.
- Assumptions: câu "Q-63 là quyết định còn mở" sửa thành Q-63 đã chốt và nằm ở 24.4.

### Cập nhật 2026-10-11, lượt 2 (User Story 9 cho mục I)

Chủ dự án cho phép bổ sung User Story 9 từ FR-054, FR-055 để mục I có kịch bản Given/When/Then cho kiểm thử BR-M07-24 (constitution XV). Ba kịch bản chỉ diễn đạt lại FR-054, FR-055 và BR-M11-17; không thêm quy tắc nghiệp vụ.

### Cập nhật 2026-10-11, lượt 3 (người nhận khi tiếp nhận Không đạt)

Đồng bộ với 11.7 theo quyết định của chủ dự án: khi lần tiếp nhận Không đạt, người được báo là người lập yêu cầu và Phụ trách bộ phận **hiện tại** của bộ phận của yêu cầu (bộ phận gắn với yêu cầu lúc lập, feature 019 FR-008d), không cố định là người đã ghi đã mua. Sửa FR-055, User Story 9 kịch bản 2 và bảng giao tiếp (019). Không thêm quy tắc nghiệp vụ.

### Cập nhật 2026-10-18 (đồng bộ feature 009 FR-001a)

Feature 009 FR-001a (Q-353, Q-354) yêu cầu mọi thông báo tới người thân khai đối tượng thông tin ("về người cao tuổi" hoặc "về việc của chính người thân"), và mang mã trường hợp Q-354 khi nội dung vượt phạm vi bản đồng ý. Thông báo "về người cao tuổi" chỉ tới người thân trong phạm vi "nhận thông báo" của bản đồng ý Hiệu lực (feature 009 FR-014). Thay đổi ở spec này: FR-053 khai đối tượng thông tin; không đổi người nhận, mức, loại thông tin hay nội dung.

### Cập nhật 2026-10-29 (đồng bộ Q-393, quyết định của chủ dự án)

- **Q-393**: thuốc gia đình gửi làm đơn giản. Giữ tiếp nhận, đối chiếu trước khi dùng, các trạng thái, hết hạn dùng chuyển Chỉ giữ hộ. Bỏ trừ số lượng theo liều, PRN và lần giao mang theo; chọn lô mỗi liều; biến động số lượng, "Kiểm kê điều chỉnh"; tính số ngày còn và hai mốc nhắc (CFG-M07-06, CFG-M07-07). Thêm lệnh "Ghi dùng hết" và "Báo gia đình sắp hết" của Điều dưỡng. Hoàn trả, hủy ghi số lượng đếm thực tế. Sửa User Story 7, Edge Cases, FR-041, FR-043 → FR-046, FR-048a, FR-049, SC-007, Key Entities.

### Cập nhật 2026-10-18, lượt 2 (đồng bộ Q-357 → Q-364)

Ngày 2026-10-18 chủ dự án ủy quyền chốt các điểm báo lại của lượt cập nhật nguyên tắc nhân văn; quyết định ghi ở docs/business/nghiep-vu.md 24.2 (Q-357 → Q-364). Thay đổi ở spec này:

- **Q-362**: thông báo về thuốc gia đình gửi là "về việc của chính người thân" (FR-053), như đã khai.

## Phạm vi

**Trong phạm vi** (Module 07, mục 11.1 → 11.7; UC-39 → UC-44):

1. Danh mục thuốc làm căn cứ cho đơn: tên, hoạt chất, hàm lượng, dạng, đường dùng, đơn vị, cửa sổ thời gian riêng, đánh dấu kiểm soát đặc biệt (11.1, 11.2).
2. Đơn thuốc định kỳ và thuốc khi cần (PRN): nhập đơn từ cơ sở kê bên ngoài (viện không kê đơn, Q-461), kiểm tra trùng hoạt chất và dị ứng, vòng đời đơn, ngừng đơn, đơn thay thế khi đổi liều/đổi thuốc, gia hạn, hết hạn (11.1, UC-39, UC-40, BR-M07-05 → 08, DBR-14).
3. Lịch thuốc tính liều cụ thể từ đơn định kỳ với cửa sổ thời gian, không lập sẵn bản ghi liều (Q-306); vòng đời liều gồm Chưa đến giờ, Đến giờ, Trễ, Bỏ lỡ, Đã dùng, Từ chối, Không thực hiện, Tạm dừng, Mang theo (11.2, BR-M07-01 → 03, DBR-13).
4. Phát thuốc và xác nhận liều, ghi phản ứng, cảnh báo khi bất thường, đính chính (11.3, UC-41, BR-M07-12 → 14).
5. Dùng thuốc khi cần với khoảng cách tối thiểu và số lần tối đa mỗi ngày (UC-42, BR-M07-04).
6. Đối chiếu thuốc bắt buộc khi tiếp nhận, khi trở về từ bệnh viện và khi có thay đổi lớn về tình trạng điều trị theo quy trình của viện (phiếu "theo yêu cầu chuyên môn", bổ sung 2026-10-11, Q-340) (11.5, UC-43, BR-M07-09, BR-M07-25).
7. Thuốc gia đình gửi: tiếp nhận, đối chiếu, gắn với đơn, theo dõi số lượng, nhắc người thân khi sắp hết, chặn thuốc hết hạn dùng, hoàn trả, hủy theo yêu cầu gia đình (11.4, UC-44, BR-M07-10, 11).
8. **(Bổ sung, 2026-10-11, Q-337)** Tiếp nhận thuốc do viện cung cấp được cung ứng theo yêu cầu mua sắm loại "thuốc": Điều dưỡng kiểm tra và ghi lần tiếp nhận Đạt / Không đạt (11.7, BR-M07-24).

**Ngoài phạm vi** (spec này chỉ **cung cấp** dữ liệu hoặc **được kích hoạt** bởi feature sở hữu):

- Kho thuốc tổng thể của viện (nhập, xuất, tồn kho thuốc viện cung cấp): không thuộc hệ thống (1.2, mục 11). Số lượng chỉ được theo dõi với thuốc gia đình gửi. **(Sửa, 2026-10-11, Q-337)** Yêu cầu mua sắm loại "thuốc" (lập, gửi, duyệt, ghi đã mua, đối chiếu chứng từ) thuộc feature 019; spec này cung cấp đơn thuốc để gắn dòng yêu cầu và ghi lần tiếp nhận (mục I).
- Kiểm tra tương tác giữa hai thuốc khác hoạt chất, và kiểm tra liều tối đa theo cân nặng, tuổi hay chức năng thận, gan: tài liệu nguồn chỉ yêu cầu kiểm tra trùng hoạt chất và dị ứng (BR-M07-06); hai kiểm tra này là trách nhiệm chuyên môn của người kê (CHK009).
- Quy tắc dùng chung (nhóm dữ liệu, lý do bắt buộc, đính chính, nhật ký, tham số, "hoặc toàn bộ, hoặc không"): feature 000 — spec này kế thừa, không lặp lại.
- Mục dị ứng, danh mục dị nguyên, trạng thái người cao tuổi (Đang lưu trú, Tạm vắng, Điều trị tại bệnh viện, Hoạt động bên ngoài, trạng thái cuối), thuốc đang sử dụng khi tiếp nhận ghi trong hồ sơ sức khỏe ban đầu: feature 001. Khi có dị ứng mới, feature 001 FR-020 kích hoạt kiểm tra đơn thuốc ở spec này.
- Quyền, phạm vi dữ liệu, danh mục nghiệp vụ chuyên môn và điều kiện giấy phép (phát thuốc/xác nhận liều), kiểm tra quyền của bản ghi ngoại tuyến: feature 002.
- Lệnh Cho tạm vắng, Ghi nhận trở về, Hoàn tất tiếp nhận, Kết thúc lưu trú, Ghi nhận qua đời và điều kiện "không còn thuốc gia đình gửi đang giữ": feature 004 (và feature 001 cho bảng trạng thái).
- Checklist theo ca: liều thuốc được **hiển thị** trong checklist của điều dưỡng (feature 005 FR-029), không thành công việc.
- Cảnh báo, gộp cảnh báo, leo thang, sự cố, thẻ thông tin khẩn cấp và bản tóm tắt chuyển viện: feature 007. Spec này yêu cầu tạo cảnh báo và cung cấp "thuốc đang dùng".
- Phân công điều dưỡng phụ trách theo ca, bàn giao ca: feature 008. Spec này cho người lập bàn giao xem liều Trễ, Bỏ lỡ, Từ chối để ghi vào bàn giao (BR-M09-06, Q-307).
- Gửi thông báo (Module 13): feature 009. Lập chi phí từ sự kiện tính phí của liều nguồn viện và đơn giá thuốc: feature 010.
- Hồ sơ người thân, cổng người thân, danh sách được phép đón: feature 012. Đồ gửi không phải thuốc: feature 013.
- Hoạt động ngoài viện, điểm danh rời viện/trở về của chuyến đi: feature 014.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Nhập đơn thuốc, hệ thống kiểm tra trùng hoạt chất và dị ứng (Priority: P1)

Viện không kê đơn (Q-461). Toa của cơ sở y tế bên ngoài chỉ vào hệ thống qua phiếu đối chiếu thuốc: điều dưỡng ghi toa kèm thông tin cơ sở kê vào phiếu, Bác sĩ xác nhận thì đơn mới được tạo (Q-472); lệnh nhập đơn ngoài phiếu chỉ còn nhận hướng dẫn của gia đình cho thuốc không kê đơn dùng khi cần. Mỗi đơn có thuốc (chọn từ danh mục), hoạt chất, liều, đường dùng, loại đơn (định kỳ hoặc khi cần), tần suất và mốc giờ (với đơn định kỳ) hoặc khoảng cách tối thiểu và số lần tối đa mỗi ngày (với PRN), ngày bắt đầu, ngày kết thúc nếu có, nguồn thuốc, người kê, cơ sở kê, ghi chú. Trước khi lưu, hệ thống kiểm tra trùng hoạt chất với các đơn đang dùng và đối chiếu với dị ứng trong hồ sơ; có vấn đề thì cảnh báo và chỉ cho tiếp tục khi người nhập xác nhận lý do.

**Why this priority**: Đơn thuốc là căn cứ duy nhất của lịch thuốc (11.2); sai hoạt chất hoặc bỏ qua dị ứng có thể gây hại trực tiếp cho người cao tuổi.

**Independent Test**: Với người cao tuổi A có dị ứng Penicillin đang hiệu lực và đơn Amlodipin 5 mg đang hiệu lực, lần lượt nhập đơn Amoxicillin (xung đột dị ứng), đơn thuốc phối hợp chứa amlodipin (trùng hoạt chất) và đơn Metformin (không vấn đề); kiểm tra hai đơn đầu bị cảnh báo và chỉ lưu được khi có lý do, đơn thứ ba lưu ngay.

**Acceptance Scenarios**:

1. **Given** toa của Bệnh viện X kê Metformin 500 mg, uống, 2 lần/ngày lúc 07:00 và 19:00, từ 01/10, **When** bác sĩ B nhập đơn cho A, nguồn viện cung cấp, kèm tên cơ sở kê, người kê, ngày kê, **Then** đơn được lưu với cơ sở kê là Bệnh viện X và chuyển Hiệu lực vào 01/10 (BR-M07-05).
2. **Given** bác sĩ B, **When** B lưu đơn với cơ sở kê là viện (đơn nội bộ), **Then** hệ thống chặn: viện không kê đơn, mọi đơn phải có cơ sở kê bên ngoài (FR-005, Q-461).
3. **Given** đơn ra viện của Bệnh viện X, **When** điều dưỡng D nhập đơn từ Bệnh viện X mà bỏ trống cơ sở kê, **Then** hệ thống chặn (BR-M07-05); **When** D nhập đủ thông tin cơ sở kê, người kê, ngày kê, **Then** đơn được lưu.
4. **Given** A có mục dị ứng "Penicillin" đang Hiệu lực, **When** người nhập lưu đơn Amoxicillin, **Then** hệ thống cảnh báo xung đột dị ứng nêu rõ mục dị ứng và mức độ; **When** người nhập không ghi lý do, **Then** đơn không được lưu; **When** người nhập ghi lý do "đã test âm tính, bác sĩ chuyên khoa chỉ định", **Then** đơn được lưu kèm lý do xác nhận và cảnh báo được lưu lịch sử (BR-M07-06).
5. **Given** A đang có đơn Amlodipin 5 mg Hiệu lực, **When** người nhập lưu đơn thuốc phối hợp amlodipin + valsartan, **Then** hệ thống cảnh báo trùng hoạt chất "amlodipin" và nêu đơn đang có; chỉ lưu được khi có lý do (BR-M07-06).
6. **Given** A có mục dị ứng loại "khác" (ghi tự do, không chọn từ danh mục, feature 001 FR-018a), **When** nhập đơn mới, **Then** hệ thống hiển thị mục đó kèm dấu "không kiểm tra tự động" để người nhập tự xem xét, không chặn.
7. **Given** A có đơn Amoxicillin Hiệu lực, **When** điều dưỡng ghi thêm dị ứng "Penicillin" (feature 001), **Then** hệ thống kiểm tra lại mọi đơn Hiệu lực, Tạm dừng, Chờ hiệu lực của A và yêu cầu feature 007 tạo cảnh báo cho đơn Amoxicillin; đơn không tự ngừng (FR-012).
8. **Given** nhân viên chăm sóc S, **When** S mở danh sách đơn thuốc của A, **Then** hệ thống chặn vì vai trò không có quyền ở dòng "Đơn thuốc" (4.4).

---

### User Story 2 - Lịch thuốc tính liều từ đơn, điều dưỡng phát thuốc và xác nhận từng liều trong cửa sổ thời gian (Priority: P1)

Lịch thuốc tính các liều cụ thể từ các đơn định kỳ đang hiệu lực; hệ thống không lập sẵn bản ghi liều (sửa 2026-10-06, Q-306). Mỗi liều có thời điểm dự kiến và cửa sổ thời gian cho phép. Điều dưỡng phụ trách thấy liều trong checklist, phát thuốc và xác nhận Đã dùng, Từ chối hoặc Không thực hiện; mỗi liều chỉ xác nhận một lần. Quá cửa sổ mà chưa xác nhận thì liều chuyển Trễ và điều dưỡng được nhắc; quá thêm CFG-M07-02 thì chuyển Bỏ lỡ và có cảnh báo.

**Why this priority**: Phát thuốc đúng giờ là nghiệp vụ an toàn hằng ngày của điều dưỡng (BF-02 bước 4); không có liều thì không kiểm soát được việc dùng thuốc.

**Independent Test**: Tạo đơn định kỳ 08:00 và 20:00 cho A; kiểm tra lịch thuốc hiện liều 08:00, 20:00 các ngày tới, không trùng; xác nhận liều 08:00 lúc 08:10; để liều 20:00 không xác nhận và kiểm tra 20:30 chuyển Trễ, 21:00 chuyển Bỏ lỡ kèm cảnh báo trung bình.

**Acceptance Scenarios**:

1. **Given** đơn định kỳ Amlodipin 5 mg lúc 08:00 hằng ngày của A Hiệu lực từ 01/10, **When** điều dưỡng xem lịch thuốc của A, **Then** lịch hiện liều 08:00 mỗi ngày từ 01/10, mỗi (đơn, thời điểm dự kiến) đúng một liều; không có bản ghi liều nào được lập sẵn (BR-M07-01, DBR-13, Q-306).
2. **Given** Amlodipin không khai báo cửa sổ riêng, **When** lịch thuốc tính liều 08:00, **Then** cửa sổ là 07:30–08:30 theo CFG-M07-01 (mặc định \[±30 phút\]); **Given** danh mục khai báo Insulin nhanh có cửa sổ riêng ±15 phút, **Then** liều Insulin 11:30 có cửa sổ 11:15–11:45 (11.2).
3. **Given** liều 08:00 của A Chưa đến giờ, **When** tới 07:30, **Then** liều chuyển Đến giờ và nổi lên trong checklist của điều dưỡng phụ trách A trong ca (feature 005 FR-029).
4. **Given** liều Đến giờ, **When** điều dưỡng D có giấy phép còn hiệu lực, được phân công A, xác nhận Đã dùng lúc 08:10, **Then** liều chuyển Đã dùng, lưu người xác nhận, thời điểm dùng, thời điểm ghi, phản ứng (nếu có), ghi chú; liều nguồn viện cung cấp là sự kiện tính phí gửi feature 010 (BR-M07-14).
5. **Given** liều đã Đã dùng, **When** D hoặc người khác xác nhận lại liều đó, **Then** hệ thống chặn và báo liều đã được xác nhận bởi ai, lúc nào (BR-M07-12, DBR-13).
6. **Given** liều 20:00 Đến giờ không được xác nhận, **When** tới 20:30, **Then** liều chuyển Trễ và D được nhắc; **When** tới 21:00 (CFG-M07-02, mặc định \[30 phút\]) vẫn chưa xác nhận, **Then** liều chuyển Bỏ lỡ và feature 007 nhận yêu cầu tạo cảnh báo mức trung bình (BR-M07-02).
7. **Given** liều Trễ lúc 20:40, **When** D xác nhận Đã dùng với thời điểm dùng 20:40, **Then** liều chuyển Đã dùng kèm nhãn "dùng trễ".
8. **Given** A đã Từ chối liều Amlodipin 08:00 hôm qua, **When** D ghi A Từ chối liều 08:00 hôm nay kèm lý do, **Then** feature 007 nhận yêu cầu tạo cảnh báo mức trung bình trở lên do từ chối CFG-M05-04 (mặc định \[2\]) lần liên tiếp cùng một thuốc (BR-M07-13); **When** D ghi Từ chối mà không có lý do, **Then** hệ thống chặn.
9. **Given** D xác nhận Đã dùng và ghi phản ứng "nổi mẩn đỏ sau 15 phút", **When** lưu, **Then** feature 007 nhận yêu cầu tạo cảnh báo mức trung bình trở lên (BR-M07-13).
10. **Given** nhân viên chăm sóc S hoặc trưởng tầng T, **When** xác nhận một liều, **Then** hệ thống chặn (4.4 dòng "Phát thuốc, thuốc khi cần": chỉ ĐD thực hiện); **Given** điều dưỡng D2 có giấy phép hết hạn, **When** D2 xác nhận liều, **Then** hệ thống chặn (feature 002 FR-036).
11. **Given** điều dưỡng được phân công A trong ca ngày vắng ca và chưa có phân công thay, **When** liều 08:00 của A chuyển Đến giờ, **Then** liều hiển thị là "liều chung của tầng" cho mọi điều dưỡng có ca ngày tại tầng của A, Trưởng tầng và Người phụ trách ca nhận thông báo "A chưa có điều dưỡng phụ trách"; **When** điều dưỡng D4 có ca tại tầng xác nhận Đã dùng, **Then** liều chuyển Đã dùng với căn cứ "liều chung của tầng"; **When** điều dưỡng D5 có ca ở tầng khác xác nhận, **Then** hệ thống chặn (FR-026a).
12. **Given** liều Morphin 22:00 của A (thuốc kiểm soát đặc biệt) Đến giờ và thiết bị của điều dưỡng D mất kết nối, **When** D ghi Đã dùng trên thiết bị, **Then** hệ thống không lưu tạm bản ghi này; D cho A dùng lúc 22:05 và ghi tạm ngoài hệ thống; **When** có kết nối lại lúc 22:50 (liều đã Trễ) và D ghi Đã dùng với thời điểm dùng 22:05, **Then** liều chuyển Đã dùng không nhãn trễ, mang nhãn "ghi sau mất kết nối", chuyển "chờ xem lại" cho Người phụ trách ca, và feature 007 nhận yêu cầu đóng cảnh báo nếu đã có (FR-029, Q-62).
13. *(Bổ sung 2026-11-29, Q-475)* **Given** liều Amlodipin 08:00 của A Đến giờ, D được phân công A, **When** D ghi Đã dùng khi chưa Nhận thuốc, **Then** hệ thống chặn (`DOSE_NOT_RECEIVED`); **When** D Nhận thuốc lúc 07:52 rồi ghi Đã dùng, **Then** liều Đã dùng, lưu người nhận D lúc 07:52; **Given** D đã nhận, **When** D4 (điều dưỡng được phân công A sau khi đổi phân công) nhận hoặc xác nhận liều, **Then** hệ thống chặn và báo D nhận lúc 07:52 cho tới khi D Trả lại thuốc kèm lý do.

---

### User Story 3 - Đổi liều bằng đơn thay thế, ngừng đơn, gia hạn và hết hạn (Priority: P1)

Đơn đang hiệu lực không sửa thuốc, liều hay tần suất. Đổi liều hoặc đổi thuốc là ngừng đơn cũ và tạo đơn thay thế liên kết "thay thế cho" trong cùng một lệnh. Các liều chưa dùng từ thời điểm hiệu lực của thay đổi bị hủy và lịch thuốc tính lại theo đơn mới; liều đã dùng giữ nguyên. Đơn có ngày kết thúc được nhắc trước để bác sĩ gia hạn hoặc ngừng; tới ngày kết thúc thì tự Hết hạn.

**Why this priority**: 11.1 và DBR-14 là quy tắc toàn vẹn cốt lõi của module; sửa đè liều sẽ mất dấu vết điều trị và gây phát sai liều.

**Independent Test**: Với đơn Amlodipin 5 mg lúc 08:00, thử sửa liều thành 10 mg và kiểm tra bị chặn; dùng "Đổi liều" từ 14:00 hôm nay; kiểm tra đơn cũ Đã ngừng, đơn mới Hiệu lực trỏ về đơn cũ, liều 08:00 hôm nay đã dùng giữ nguyên, liều 08:00 ngày mai theo đơn cũ bị Đã hủy và có liều 10 mg mới.

**Acceptance Scenarios**:

1. **Given** đơn Amlodipin 5 mg Hiệu lực, **When** bất kỳ ai sửa liều, thuốc, tần suất hay mốc giờ của đơn, **Then** hệ thống chặn; thay đổi phải qua lệnh "Đổi liều / đổi thuốc" (11.1, DBR-14).
2. **Given** đơn trên, **When** người có quyền sửa ghi chú hướng dẫn "uống sau ăn", **Then** hệ thống cho phép và lưu lịch sử giá trị trước/sau (11.1).
3. **Given** đơn trên có liều 08:00 hôm nay Đã dùng và liều 08:00 ngày mai, ngày kia Chưa đến giờ, **When** bác sĩ "Đổi liều" thành 10 mg hiệu lực từ 14:00 hôm nay kèm lý do, **Then** trong cùng một lệnh: đơn cũ chuyển Đã ngừng với lý do "thay thế", đơn mới Hiệu lực có liên kết "thay thế cho" đơn cũ, hai liều Chưa đến giờ của đơn cũ chuyển Đã hủy, lịch thuốc tính liều 10 mg từ 14:00, liều đã dùng giữ nguyên (BR-M07-07, DBR-14).
4. **Given** đổi liều như trên, **When** hệ thống kiểm tra đơn thay thế, **Then** kiểm tra trùng hoạt chất bỏ qua chính đơn bị thay thế nhưng vẫn áp với các đơn khác và với dị ứng (BR-M07-06).
5. **Given** đơn Hiệu lực có liều đang Đến giờ lúc bác sĩ ngừng đơn, **When** ngừng có hiệu lực ngay, **Then** liều đang Đến giờ chuyển Đã hủy cùng các liều Chưa đến giờ sau đó; liều Trễ tiếp tục vòng đời để điều dưỡng xác nhận hoặc chuyển Bỏ lỡ (FR-021).
6. **Given** bác sĩ ngừng đơn mà không nhập lý do, **When** lưu, **Then** hệ thống chặn (UC-40, feature 000).
7. **Given** đơn có ngày kết thúc 10/10, **When** tới 07/10 (CFG-M07-04, mặc định \[3 ngày\] trước), **Then** các bác sĩ của cơ sở và điều dưỡng phụ trách nhận nhắc gia hạn hay ngừng (BR-M07-08); **When** bác sĩ "Gia hạn" tới 20/10 kèm lý do và căn cứ từ cơ sở kê (Q-461), **Then** ngày kết thúc mới là 20/10, lịch sử giữ ngày cũ, lịch thuốc tính liều tới ngày kết thúc mới.
8. **Given** không ai xử lý, **When** hết ngày 10/10, **Then** đơn chuyển Hết hạn và không còn liều nào sau thời điểm kết thúc (BR-M07-08).
9. **(Bổ sung, CHK029)** **Given** đơn có ngày kết thúc 10/10 đang Tạm dừng (bác sĩ tạm dừng ngày 08/10), **When** hết ngày 10/10 mà không được gia hạn, **Then** đơn chuyển Hết hạn từ Tạm dừng, các liều Tạm dừng sau thời điểm kết thúc chuyển Đã hủy, và lệnh "Tiếp tục đơn" không còn thực hiện được (BR-M07-08, bảng FR-011).
10. **(Bổ sung, CHK007)** **Given** bác sĩ đã "Đổi liều" Amlodipin 5 mg thành 10 mg hiệu lực từ 07:00 ngày mai, đơn 10 mg đang Chờ hiệu lực, **When** bác sĩ "Ngừng đơn" 10 mg trong hôm nay kèm lý do "hủy thay đổi", **Then** trong cùng lệnh đơn 10 mg chuyển Đã ngừng và liều của nó chuyển Đã hủy, đơn 5 mg không còn bị ngừng vào 07:00 ngày mai và lịch thuốc tính lại liều 5 mg từ thời điểm đó (FR-016).

---

### User Story 4 - Đối chiếu thuốc bắt buộc khi tiếp nhận và khi trở về từ bệnh viện (Priority: P1)

Khi người cao tuổi được tiếp nhận hoặc trở về từ Điều trị tại bệnh viện, mọi đơn cũ chuyển Tạm dừng và hệ thống báo cần lập phiếu đối chiếu; Bác sĩ hoặc Điều dưỡng lập phiếu (sửa 2026-10-06, Q-306). Người thực hiện thêm dòng cho từng thuốc trong danh sách hiện có và trong đơn ra viện hoặc thuốc đang dùng khi tiếp nhận, chọn Tiếp tục, Ngừng, Thay đổi liều hoặc Thêm mới; người xác nhận xác nhận phiếu. Lịch thuốc chỉ chạy lại khi phiếu được xác nhận; quá CFG-M07-05 chưa đối chiếu thì có cảnh báo.

**Why this priority**: Sai lệch thuốc khi chuyển tiếp chăm sóc (nhập viện, ra viện) là nguồn sai sót thuốc phổ biến nhất; BR-M07-09 bắt buộc bước này trước khi tiếp tục phát thuốc.

**Independent Test**: A có 3 đơn Hiệu lực, chuyển Điều trị tại bệnh viện rồi Ghi nhận trở về với đơn ra viện gồm 2 thuốc; kiểm tra 3 đơn cũ Tạm dừng và điều dưỡng được báo; lập phiếu, thử gửi khi thiếu dòng cho một đơn cũ và kiểm tra bị chặn; thêm đủ 5 dòng; chọn quyết định cho từng dòng, xác nhận; kiểm tra đơn và liều sau xác nhận đúng quyết định; lặp lại mà không xác nhận trong 4 giờ và kiểm tra có cảnh báo.

**Acceptance Scenarios**:

1. **Given** A có đơn Amlodipin, Metformin, Aspirin Hiệu lực và đang Điều trị tại bệnh viện, **When** hành chính Ghi nhận trở về lúc 10:00 (feature 004), **Then** trong cùng lệnh ba đơn chuyển Tạm dừng (lý do "chờ đối chiếu"), mọi liều chưa xác nhận của ba đơn từ 10:00 ở trạng thái Tạm dừng, và điều dưỡng phụ trách cùng các bác sĩ được báo cần lập phiếu đối chiếu; hệ thống không tự tạo phiếu; điều dưỡng lập phiếu lý do "trở về từ bệnh viện" và tự thêm ba dòng cho ba đơn (BR-M07-09, 11.5, Q-306).
2. **Given** phiếu Mở, **When** người thực hiện nhập đơn ra viện gồm "Amlodipin 10 mg" và "Clopidogrel 75 mg" rồi chọn: Amlodipin cũ – Thay đổi liều (theo đơn ra viện 10 mg); Metformin – Tiếp tục; Aspirin – Ngừng (lý do "thay bằng Clopidogrel"); Clopidogrel – Thêm mới, **Then** hệ thống kiểm tra trùng hoạt chất và dị ứng cho dòng Thay đổi liều và Thêm mới ngay trên phiếu (BR-M07-06); **When** mọi dòng đã có quyết định, **Then** người thực hiện gửi được phiếu sang Chờ xác nhận.
3. **Given** phiếu Chờ xác nhận, **When** người xác nhận hợp lệ (FR-038) xác nhận lúc 12:00, **Then** trong cùng lệnh: Metformin chuyển Hiệu lực và liều từ 12:00 được khôi phục; Aspirin chuyển Đã ngừng; Amlodipin 5 mg chuyển Đã ngừng và đơn Amlodipin 10 mg thay thế được tạo Hiệu lực (DBR-14); đơn Clopidogrel được tạo Hiệu lực; lịch thuốc tính liều của các đơn Hiệu lực từ 12:00; liều Tạm dừng có cửa sổ đã qua trước 12:00 giữ Tạm dừng, không bị tính Bỏ lỡ (BR-M07-09, FR-021).
4. **Given** phiếu còn một dòng chưa có quyết định, **When** gửi xác nhận, **Then** hệ thống chặn và chỉ ra dòng còn thiếu.
5. **Given** A được Ghi nhận trở về lúc 10:00 và chưa có phiếu Đã xác nhận (phiếu chưa lập, hoặc đang Mở), **When** tới 14:00 (CFG-M07-05, mặc định \[4 giờ\]), **Then** feature 007 nhận yêu cầu tạo cảnh báo mức trung bình "chưa đối chiếu thuốc" (BR-M07-09); phiếu (nếu có) vẫn Mở và vẫn xử lý được.
6. **Given** hồ sơ B Đang tiếp nhận có "thuốc đang sử dụng khi tiếp nhận" gồm 2 thuốc ghi trong hồ sơ sức khỏe ban đầu (feature 001 FR-017), và chưa ai lập phiếu trước, **When** hành chính Hoàn tất tiếp nhận, **Then** điều dưỡng phụ trách được báo cần lập phiếu "tiếp nhận"; khi lập, điều dưỡng tự thêm 2 dòng, và gửi xác nhận bị chặn nếu thiếu dòng cho thuốc nào trong danh sách đó; B chưa có liều nào cho tới khi phiếu được xác nhận.
7. **Given** phiếu Chờ xác nhận, **When** người xác nhận trả lại kèm lý do, **Then** phiếu về Mở và người thực hiện được thông báo; **When** trả lại không có lý do, **Then** hệ thống chặn.
8. **Given** phiếu đã Đã xác nhận, **When** bất kỳ ai sửa quyết định trên phiếu, **Then** hệ thống chặn; thay đổi sau đó phải qua lệnh đơn thuốc thông thường (ngừng, đổi liều, thêm đơn) hoặc bản đính chính của phiếu (1.5).
9. **Given** điều dưỡng D ghi nhận và gửi bác sĩ phiếu gồm dòng Tiếp tục, Ngừng và một dòng Thêm mới từ đơn ra viện của Bệnh viện X, **When** D tự xác nhận hoặc điều dưỡng D3 xác nhận, **Then** hệ thống chặn, phiếu Điều dưỡng gửi chỉ Bác sĩ xác nhận; **When** bác sĩ B xác nhận, **Then** phiếu chuyển Đã xác nhận; **Given** bác sĩ B tự lập phiếu, **When** B xác nhận, **Then** phiếu chuyển Đã xác nhận (FR-038, Q-461).
10. **Given** hồ sơ C Đang tiếp nhận, **When** điều dưỡng D lập trước phiếu "tiếp nhận" lúc 09:00 với Insulin – Tiếp tục (theo đơn bệnh viện, có cơ sở kê) và bác sĩ B xác nhận lúc 09:30, **Then** đơn Insulin ở Chờ hiệu lực dấu "chờ tiếp nhận", chưa có liều nào và không có cảnh báo quá hạn; **When** hành chính Hoàn tất tiếp nhận lúc 14:00, **Then** trong cùng lệnh đơn Insulin chuyển Hiệu lực từ 14:00, lịch thuốc tính liều từ 14:00, không có đơn nào bị tạm dừng và không cần phiếu mới (FR-034a); **Given** phiếu lập trước vẫn Mở lúc Hoàn tất tiếp nhận 14:00, **Then** phiếu đó được dùng tiếp với hạn 18:00 (CFG-M07-05).
11. **(Bổ sung, 2026-10-11, Q-340)** **Given** A Đang lưu trú có đơn Amlodipin và Metformin Hiệu lực, bác sĩ vừa ghi nhận A suy thận cấp sau khám, **When** điều dưỡng D lập phiếu đối chiếu loại "theo yêu cầu chuyên môn" mà không nhập lý do, **Then** hệ thống chặn; **When** có lý do, **Then** phiếu Mở, không đơn nào bị tạm dừng, liều vẫn chạy, phiếu không có hạn và không có cảnh báo quá hạn; D ghi Metformin – Ngừng (có lý do), Amlodipin – Tiếp tục rồi gửi; **When** bác sĩ B xác nhận, **Then** Metformin chuyển Đã ngừng, Amlodipin giữ Hiệu lực. Hệ thống không tự lập loại phiếu này và không nhắc lập (BR-M07-25).

---

### User Story 5 - Liều khi người cao tuổi vắng mặt: Tạm dừng hoặc Mang theo (Priority: P2)

Khi người cao tuổi Tạm vắng hoặc Điều trị tại bệnh viện, liều trong thời gian vắng chuyển Tạm dừng. Khi đi hoạt động ngoài viện hoặc Tạm vắng có mang thuốc, liều trong khoảng đi chuyển Mang theo và được ghi nhận Đã dùng hoặc Không thực hiện. Khi trở về, liều Tạm dừng còn ở tương lai được khôi phục.

**Why this priority**: Tránh báo Trễ, Bỏ lỡ và cảnh báo sai khi người cao tuổi không ở viện (BR-M07-03), đồng thời giữ dấu vết thuốc đã dùng bên ngoài.

**Independent Test**: A có liều 08:00, 12:00, 20:00; cho A Tạm vắng không mang thuốc 09:00–15:00 và kiểm tra liều 12:00 Tạm dừng, không có nhắc hay cảnh báo; cho A đi chuyến ngoài viện 07:00–13:00 hôm sau và kiểm tra liều 08:00, 12:00 Mang theo, ghi nhận được Đã dùng.

**Acceptance Scenarios**:

1. **Given** A có liều 12:00 Chưa đến giờ, **When** A được Cho tạm vắng lúc 09:00 và lệnh ghi "không mang thuốc" (feature 004), **Then** liều 12:00 và các liều sau đó trong khoảng vắng dự kiến chuyển Tạm dừng; không có nhắc, không Trễ, không Bỏ lỡ (BR-M07-03).
2. **Given** A Tạm vắng, **When** A được Ghi nhận trở về lúc 15:00, **Then** liều Tạm dừng có thời điểm dự kiến sau 15:00 chuyển Chưa đến giờ (hoặc Đến giờ nếu 15:00 đã trong cửa sổ); liều 12:00 giữ Tạm dừng và không vào bàn giao như liều bỏ lỡ.
3. **Given** A có liều 08:00 và 12:00 ngày 05/10, **When** trưởng đoàn điểm danh A rời viện lúc 07:00 cho chuyến đi dự kiến về 13:00 (feature 014, BR-M04-16), **Then** hai liều chuyển Mang theo và danh sách thuốc cần mang của A được hiển thị cho điều dưỡng phụ trách chuẩn bị (8.9).
4. **Given** liều 08:00 Mang theo và điều dưỡng D2 đi cùng chuyến, **When** D2 ghi Đã dùng lúc 08:15, **Then** liều chuyển Đã dùng với căn cứ "mang theo"; **Given** chuyến đi không có điều dưỡng, **When** nhân viên chăm sóc S (người đi cùng) ghi liều, **Then** hệ thống chặn; **When** A trở về và điều dưỡng phụ trách D ghi Đã dùng lúc 08:15 theo báo lại của S, **Then** liều chuyển Đã dùng với căn cứ "ghi theo báo lại", lưu S là người báo lại và D là người ghi (FR-027).
5. **Given** chuyến đi về lúc 11:00 và liều 12:00 Mang theo chưa ghi nhận, **When** trưởng đoàn điểm danh A trở về, **Then** liều 12:00 chuyển Chưa đến giờ (hoặc Đến giờ nếu đã trong cửa sổ) và quay lại checklist điều dưỡng (FR-021).
6. **Given** chuyến đi về lúc 13:30 và liều 12:00 Mang theo chưa ghi nhận, **When** A trở về, **Then** liều giữ Mang theo, được đánh dấu "chờ ghi nhận sau khi trở về" và xuất hiện trong checklist của điều dưỡng phụ trách và trong danh sách người lập bàn giao xem cho tới khi được ghi Đã dùng hoặc Không thực hiện (FR-028).
7. **Given** A đang Điều trị tại bệnh viện, **When** xem lịch thuốc ngày mai, **Then** các liều ở trạng thái Tạm dừng; không có liều nào ở Đến giờ trong suốt thời gian A nằm viện.
8. **Given** A có đơn Donepezil 5 mg 1 viên lúc 20:00 nguồn gia đình gửi (lô còn 20 viên) và đơn Amlodipin nguồn viện lúc 08:00, **When** A được Cho tạm vắng 3 ngày cùng con gái có mang thuốc và điều dưỡng D ghi "Giao thuốc mang theo" 3 viên Donepezil và 3 viên Amlodipin cho con gái, **Then** trong cùng lệnh lô Donepezil còn 17 viên và lần giao 3 viên Amlodipin là sự kiện tính phí gửi feature 010 (FR-048a); **When** A trở về sau 2 ngày, D ghi Đã dùng 2 liều mỗi thuốc theo báo lại và "Nhận lại" 1 viên mỗi thuốc, **Then** các liều Đã dùng không trừ số lượng và không là sự kiện tính phí thêm, lô Donepezil còn 18 viên, sự kiện tính phí của lần giao giảm còn 2 viên Amlodipin (feature 010 tính lại khoản đã lập).
9. **Given** A được Cho tạm vắng 07:00–19:00 cùng con gái có mang thuốc, liều Amlodipin 08:00 và 20:00 của hôm đó Mang theo và thuộc lần giao 2 viên (đã tính phí 2 viên), **When** A trở về lúc 15:00, **Then** lần giao chuyển Chờ nhận lại, liều 20:00 chuyển Chưa đến giờ và thôi thuộc lần giao; **When** điều dưỡng D ghi Đã dùng liều 08:00 theo báo lại và "Nhận lại" 1 viên, **Then** sự kiện tính phí của lần giao giảm còn 1 viên; **When** D xác nhận Đã dùng liều 20:00 ở viện, **Then** liều 20:00 là sự kiện tính phí 1 viên; **Given** D xác nhận liều 20:00 trước khi ghi "Nhận lại", **Then** hệ thống nhắc ghi nhận lại nhưng không chặn (FR-048a, Q-60).

---

### User Story 6 - Dùng thuốc khi cần (PRN) có giới hạn khoảng cách và số lần (Priority: P2)

Đơn PRN không sinh lịch. Khi người cao tuổi cần, điều dưỡng ghi một lần dùng kèm lý do. Hệ thống chặn nếu chưa đủ khoảng cách tối thiểu từ lần dùng trước hoặc đã đạt số lần tối đa trong 24 giờ liền trước.

**Why this priority**: Thuốc khi cần (giảm đau, an thần, hạ sốt) có nguy cơ quá liều nếu không kiểm soát khoảng cách và tổng số lần (BR-M07-04).

**Independent Test**: Đơn PRN Paracetamol 500 mg, khoảng cách tối thiểu 4 giờ, tối đa 4 lần/ngày; ghi lần dùng lúc 08:00; thử lúc 11:00 và kiểm tra bị chặn; ghi lúc 12:00, 16:00, 20:00; thử lúc 23:59 và kiểm tra bị chặn do đạt 4 lần.

**Acceptance Scenarios**:

1. **Given** đơn PRN Paracetamol 500 mg của A Hiệu lực, **When** xem lịch thuốc, **Then** không có liều nào từ đơn này (BR-M07-04).
2. **Given** A đau đầu, **When** điều dưỡng D ghi lần dùng lúc 08:00 mà không nhập lý do, **Then** hệ thống chặn; **When** nhập lý do "đau đầu, mức 5/10", **Then** lần dùng được lưu ở trạng thái Đã dùng với người dùng, thời điểm, liều, lý do.
3. **Given** lần dùng gần nhất lúc 08:00 và khoảng cách tối thiểu 4 giờ, **When** D ghi lần dùng lúc 11:00, **Then** hệ thống chặn và hiển thị thời điểm sớm nhất được dùng (12:00).
4. **Given** A đã có 4 lần dùng Paracetamol PRN lúc 08:00, 12:00, 16:00, 20:00 và số lần tối đa là 4, **When** D ghi lần thứ 5 lúc 00:30 hôm sau, **Then** hệ thống chặn dù đã sang ngày mới, vì 4 lần đều nằm trong 24 giờ liền trước; hệ thống hiển thị thời điểm sớm nhất được dùng là 08:00; D báo bác sĩ nếu cần (BR-M07-04, FR-025); **When** D ghi lúc 08:05 hôm sau, **Then** lần dùng được lưu vì lần 08:00 hôm trước đã ra khỏi khoảng 24 giờ.
5. **Given** đơn PRN nguồn viện cung cấp, **When** lần dùng được lưu, **Then** lần dùng là sự kiện tính phí gửi feature 010, trỏ về lần dùng (BR-M07-14).
6. **Given** đơn PRN đang Tạm dừng hoặc A đang Tạm vắng, **When** D ghi lần dùng, **Then** hệ thống chặn.

---

### User Story 7 - Thuốc gia đình gửi: đối chiếu trước khi dùng (Priority: P2) *(sửa 2026-10-29, Q-393)*

Điều dưỡng tiếp nhận thuốc gia đình gửi với tên thuốc, hàm lượng, số lượng, hạn dùng, bao bì, đơn thuốc/toa, người giao, người nhận. Thuốc ở trạng thái Chờ đối chiếu, không được dùng cho tới khi được đối chiếu với đơn hiện hành và xác nhận "Được sử dụng" (gắn với đơn) hoặc "Chỉ giữ hộ". Hệ thống không trừ số lượng theo liều; khi thấy thuốc sắp hết, Điều dưỡng ghi "Báo gia đình sắp hết" và người thân được thông báo; thuốc hết hạn dùng bị chặn. Thuốc được hoàn trả hoặc hủy theo yêu cầu gia đình.

**Why this priority**: Thuốc không rõ nguồn gốc hoặc không có căn cứ là rủi ro an toàn (11.4); thuốc gửi còn giữ là điều kiện để kết thúc lưu trú (feature 004).

**Independent Test**: Tiếp nhận 30 viên Donepezil 5 mg có toa, hạn dùng còn 1 năm; kiểm tra Chờ đối chiếu và không gắn được vào lịch; đối chiếu với đơn Donepezil 5 mg 1 viên/ngày nguồn gia đình gửi; xác nhận vài liều; ghi "Báo gia đình sắp hết" và kiểm tra người thân nhận thông báo; tiếp nhận một hộp không có toa và kiểm tra chỉ giữ hộ.

**Acceptance Scenarios**:

1. **Given** con gái của A mang tới 30 viên Donepezil 5 mg có toa của Bệnh viện X, hạn dùng 09/2027, **When** điều dưỡng D ghi nhận tiếp nhận đủ trường 11.4, **Then** thuốc ở trạng thái Chờ đối chiếu, số lượng lúc tiếp nhận 30, và không đơn nào gắn được với thuốc này cho tới khi đối chiếu (BR-M07-10).
2. **Given** thuốc Chờ đối chiếu và A có đơn Donepezil 5 mg 1 viên/ngày lúc 20:00 nguồn "gia đình gửi" Hiệu lực, **When** D đối chiếu và xác nhận "Được sử dụng" gắn với đơn đó, **Then** thuốc chuyển Được sử dụng và liều của đơn lấy nguồn từ thuốc này (11.4).
3. **Given** thuốc Được sử dụng, **When** D xác nhận Đã dùng liều 20:00 (1 viên), **Then** liều ghi nguồn "gia đình gửi", không chọn lô, số lượng của lô không đổi (FR-044, Q-393).
4. **Given** D thấy hộp Donepezil còn khoảng 4 viên, **When** D ghi "Báo gia đình sắp hết" kèm ghi chú "còn khoảng 4 ngày", **Then** feature 009 nhận yêu cầu thông báo người liên hệ chính và người đại diện của A, mức Trung bình (FR-046, Q-393).
5. **Given** thuốc Được sử dụng có hạn dùng 30/09, **When** tới 01/10, **Then** thuốc chuyển Chỉ giữ hộ với lý do "hết hạn dùng", các liều dùng nguồn này bị chặn xác nhận Đã dùng, điều dưỡng phụ trách, người liên hệ chính và người đại diện của A được thông báo (BR-M07-11, FR-046).
6. **Given** một hộp thuốc không có toa, không rõ người kê, **When** D đối chiếu, **Then** D chỉ chọn được "Chỉ giữ hộ" kèm lý do "không có căn cứ sử dụng"; thuốc không được gắn vào lịch dùng (11.4, BR-M07-10).
7. **Given** thuốc Chỉ giữ hộ còn 10 viên, **When** D ghi "Hoàn trả" cho người thân thuộc danh sách người thân của A với số lượng đếm thực tế 10, người nhận, người giao, thời điểm, **Then** thuốc chuyển Đã hoàn trả và không còn được tính là "thuốc gia đình gửi đang giữ" cho điều kiện kết thúc lưu trú (feature 004 FR-063 (c)).
8. **Given** liều Donepezil 20:00 Đến giờ và hộp thuốc gia đình gửi đã hết, D đã ghi "Ghi dùng hết" cho lô duy nhất của đơn, **When** D xác nhận Đã dùng, **Then** hệ thống chặn; D ghi Không thực hiện với lý do "hết thuốc gia đình gửi"; điều dưỡng phụ trách và bác sĩ được thông báo.
9. **Given** một người thân của A, dù có hay không có bản đồng ý chia sẻ dữ liệu, **When** người đó xem cổng người thân, **Then** người thân thấy danh sách thuốc gia đình gửi của A, trạng thái và số lượng lúc tiếp nhận (4.4 dòng "Đối chiếu thuốc, thuốc gia đình gửi": NT X), nhưng chỉ thấy đơn thuốc và phiếu đối chiếu đã xác nhận khi có bản đồng ý chia sẻ dữ liệu đang hiệu lực bao gồm người thân đó (4.4 chú thích ¹, DBR-03, FR-049).

---

### User Story 8 - Đính chính liều đã xác nhận và tra lịch sử thuốc (Priority: P3)

Liều đã xác nhận không sửa hay xóa. Khi xác nhận nhầm, người có quyền tạo bản đính chính có lý do; bản gốc vẫn giữ. Bác sĩ, điều dưỡng, trưởng tầng và quản lý viện tra được lịch sử đơn thuốc (chuỗi thay thế) và lịch sử liều của một người cao tuổi theo phạm vi.

**Why this priority**: Toàn vẹn hồ sơ thuốc (BR-M15-03, constitution III); không chặn vận hành hằng ngày nhưng cần cho truy vết khi có sự cố.

**Independent Test**: Xác nhận nhầm liều của A là Đã dùng; thử sửa trực tiếp và kiểm tra bị chặn; tạo đính chính "Không thực hiện" có lý do; kiểm tra trạng thái hiện hành, bản gốc còn xem được, feature 010 nhận sự kiện để tính lại chi phí và số lượng thuốc gia đình gửi được hoàn lại.

**Acceptance Scenarios**:

1. **Given** liều 08:00 của A đã Đã dùng, **When** D sửa trực tiếp trạng thái hoặc thời điểm, **Then** hệ thống chặn (BR-M07-12, BR-M15-03).
2. **Given** liều trên nguồn gia đình gửi, **When** D (người xác nhận gốc) tạo đính chính "Không thực hiện" với lý do "xác nhận nhầm người cao tuổi", **Then** bản đính chính trỏ bản gốc (DBR-23), trạng thái hiện hành của liều là Không thực hiện, số lượng thuốc gia đình gửi được cộng lại 1 kèm biến động trỏ về bản đính chính, bản gốc vẫn hiển thị trong lịch sử.
3. **Given** Hành chính đã lập khoản cho liều nguồn viện, **When** liều bị đính chính khỏi Đã dùng, **Then** feature 010 nhận sự kiện để hủy khoản chưa chốt, hoặc báo Hành chính lập khoản điều chỉnh nếu kỳ đã chốt (DBR-17).
4. **Given** liều Bỏ lỡ do hệ thống chuyển, nhưng D thực tế đã cho A uống lúc 08:20 mà quên ghi, **When** D (điều dưỡng phụ trách A trong ca của liều) tạo đính chính "Đã dùng lúc 08:20" có lý do, **Then** trạng thái hiện hành là Đã dùng kèm nhãn "dùng trễ" hoặc đúng giờ theo thời điểm dùng, và feature 007 nhận yêu cầu đóng cảnh báo bỏ lỡ liên quan.
5. **Given** nhân viên chăm sóc hoặc trưởng tầng, **When** tạo đính chính cho liều, **Then** hệ thống chặn (FR-030).
6. **Given** đơn Amlodipin 10 mg thay thế cho 5 mg, 5 mg thay thế cho 2,5 mg, **When** bác sĩ mở lịch sử đơn của A, **Then** thấy chuỗi thay thế theo thời gian, người kê, lý do từng lần.

---

### User Story 9 - Tiếp nhận thuốc cung ứng theo yêu cầu mua sắm loại "thuốc" (Priority: P3) *(bổ sung 2026-10-11, Q-337)*

Khi thuốc do viện cung cấp được giao theo một yêu cầu mua sắm loại "thuốc" đã ghi đã mua (feature 019), Điều dưỡng kiểm tra và ghi lần tiếp nhận cho từng dòng: Đạt, hoặc Không đạt kèm sai lệch và lý do. Lần tiếp nhận chỉ là bản ghi kiểm tra: không tạo tồn kho, không tính phí, không đổi đơn hay liều (11.7, BR-M07-24).

**Why this priority**: Giữ truy vết rằng thuốc viện cung cấp đã được kiểm khi nhận; không chặn việc phát thuốc nên ưu tiên thấp.

**Independent Test**: Bản giả 019 trả một yêu cầu loại "thuốc" đã ghi đã mua có hai dòng cho A; ghi Đạt dòng 1; ghi Không đạt dòng 2 khi thiếu rồi đủ sai lệch, lý do; ghi lần giao bù Đạt; kiểm tra đơn, liều, chi phí không đổi, thông báo và hiển thị "Đã nhận"; thử ghi cho yêu cầu Đã duyệt chưa ghi đã mua.

**Acceptance Scenarios**:

1. **Given** yêu cầu loại "thuốc" của A đã ghi đã mua có dòng Amlodipin 5 mg viên nén × 30 gắn đơn Amlodipin nguồn viện Hiệu lực, **When** điều dưỡng D ghi lần tiếp nhận dòng đó: đúng thuốc, hàm lượng, dạng, 30 viên, hạn dùng, tình trạng, kết quả Đạt, **Then** bản ghi được lưu gắn dòng đó và chỉ ghi thêm; đơn và liều của A không đổi; không có sự kiện tính phí; khi mọi dòng của yêu cầu đã có lần tiếp nhận Đạt, yêu cầu hiển thị "Đã nhận" (FR-054).
2. **Given** dòng thứ hai của yêu cầu được giao thiếu 10 viên, **When** D ghi Không đạt mà không mô tả sai lệch hoặc không có lý do, **Then** hệ thống chặn; **When** D ghi đủ sai lệch "thiếu 10 viên" và lý do, **Then** bản ghi được lưu, người lập yêu cầu và Phụ trách bộ phận hiện tại của bộ phận của yêu cầu nhận thông báo mức Nhẹ, hệ thống không tự lập yêu cầu mới hay tự hủy yêu cầu; **When** thuốc được giao bù, **Then** D ghi một lần tiếp nhận mới cho cùng dòng (FR-054, FR-055).
3. **Given** yêu cầu loại "thuốc" ở Đã duyệt, chưa ghi đã mua, **When** D ghi lần tiếp nhận, **Then** hệ thống chặn (BR-M11-17); **Given** đơn nguồn viện của A chưa có lần tiếp nhận nào, **When** D xác nhận liều của đơn đó, **Then** việc xác nhận không bị chặn (FR-054).

---

### Edge Cases

- **Đổi liều có hiệu lực trong tương lai** (ví dụ từ 07:00 ngày mai): đơn cũ giữ Hiệu lực tới thời điểm đó rồi chuyển Đã ngừng; đơn thay thế Chờ hiệu lực; liều đơn cũ từ thời điểm hiệu lực chuyển Đã hủy và lịch thuốc tính liều đơn mới ngay khi lệnh được lưu (FR-016, FR-018).
- **Đổi liều khi đơn đang Tạm dừng chờ đối chiếu**: không dùng lệnh đổi liều thông thường; quyết định đi qua phiếu đối chiếu (FR-037).
- **Hai điều dưỡng cùng xác nhận một liều gần như đồng thời**: chỉ lần đầu được chấp nhận; lần sau bị từ chối và được báo liều đã xác nhận bởi ai (DBR-13).
- **Liều Đến giờ lúc người cao tuổi rời viện**: liều không tự chuyển Tạm dừng (sơ đồ 11.2 chỉ cho Chưa đến giờ → Tạm dừng); điều dưỡng xác nhận Đã dùng trước khi đi hoặc ghi Không thực hiện có lý do "vắng mặt".
- **Người cao tuổi chuyển lại bệnh viện khi phiếu đối chiếu chưa xác nhận**: phiếu cũ chuyển Đã hủy (lý do "chuyển viện lại"); khi trở về, hệ thống báo và Bác sĩ hoặc Điều dưỡng lập phiếu mới (FR-034, Q-306); danh sách hiện có vẫn là các đơn đang Tạm dừng (FR-035).
- **Người cao tuổi chuyển trạng thái cuối** (Kết thúc lưu trú, Qua đời, Hủy tiếp nhận): đơn chưa kết thúc chuyển Đã ngừng, liều chưa xác nhận chuyển Đã hủy hoặc Không thực hiện (Hệ thống), phiếu đối chiếu đang mở chuyển Đã hủy; thuốc gia đình gửi giữ nguyên để hoàn trả (FR-047). Ghi nhận qua đời với thời điểm trong quá khứ: liều đã xác nhận sau thời điểm qua đời hiện dấu "cần rà soát" khi xem; bản ghi không đổi, không tự xóa, không có thông báo và không giao người rà soát (feature 004; Q-329).
- **Đơn định kỳ có ngày kết thúc**: lịch thuốc không có liều sau thời điểm kết thúc; liều cuối cùng là liều có thời điểm dự kiến không muộn hơn cuối ngày kết thúc.
- **Mốc giờ của đơn rơi đúng lúc chuyển ngày hoặc đổi cấu hình cửa sổ**: cửa sổ được chốt khi liều tới đầu cửa sổ; đổi CFG-M07-01 hay cửa sổ riêng của thuốc chỉ áp cho liều chưa tới đầu cửa sổ (feature 000).
- **Thuốc gia đình gửi gắn với đơn bị đổi liều**: nếu đơn thay thế cùng thuốc và nguồn gia đình gửi, liên kết chuyển sang đơn thay thế trong cùng lệnh; nếu không, thuốc chuyển Chỉ giữ hộ (FR-043).
- **Hai lô thuốc gia đình gửi cho cùng một đơn**: *(sửa, 2026-10-29, Q-393)* khi xác nhận liều, điều dưỡng không chọn lô; liều xác nhận được khi đơn còn ít nhất một lô Được sử dụng chưa hết hạn dùng (FR-044).
- **Số lượng thuốc gia đình gửi lúc hoàn trả khác số lúc tiếp nhận**: bình thường, vì hệ thống không theo dõi số lượng còn; Điều dưỡng ghi số lượng đếm thực tế lúc trả (FR-045, Q-393).
- **Thuốc gia đình gửi hết hạn dùng khi đang giữ hộ**: vẫn giữ hộ cho tới khi hoàn trả hoặc hủy theo yêu cầu gia đình.
- **Thuốc PRN dùng trong khi Hoạt động bên ngoài hoặc Tạm vắng có mang thuốc**: người ghi theo FR-027. Điều dưỡng đi cùng ghi tại chỗ và bị chặn bởi giới hạn khoảng cách, số lần như ở viện; lần dùng "ghi theo báo lại" là việc đã xảy ra nên vẫn được lưu kể cả khi vượt giới hạn, nhưng gắn dấu "vượt giới hạn" và feature 007 nhận yêu cầu tạo cảnh báo mức trung bình (FR-027).
- **Tạm vắng cùng người thân có mang thuốc mà người thân không báo lại khi trở về**: điều dưỡng phụ trách ghi Không thực hiện với lý do "không có thông tin từ người thân"; liều không bị tính Bỏ lỡ.
- **Xác nhận liều ngoại tuyến**: được phép theo Q-01 (mặc định), trừ thuốc có đánh dấu kiểm soát đặc biệt bắt buộc trực tuyến (8.6) — mất kết nối thì vẫn cho dùng và ghi trực tuyến ngay khi có mạng với nhãn "ghi sau mất kết nối", luôn chờ xem lại (FR-029); trạng thái liều xét theo thời điểm dùng ghi trên thiết bị; bản ghi quá CFG-M15-08 chuyển "chờ xem lại" (feature 002).
- **Đơn có ngày bắt đầu trước hôm nay khi nhập đơn bên ngoài**: đơn Hiệu lực ngay khi lưu; lịch thuốc không có liều cho quá khứ.
- **Hai thiết bị ngoại tuyến cùng xác nhận một liều rồi đồng bộ** (CHK032): bản ghi hệ thống nhận trước đóng liều; bản sau bị từ chối, người ghi được báo ai đã xác nhận, nội dung được giữ để chuyển thành đính chính. Nếu cả hai bản đều là Đã dùng, feature 007 nhận yêu cầu tạo cảnh báo mức Trung bình "nghi dùng trùng liều" (FR-029).
- **Người cao tuổi chuyển giường sang tầng khác khi đang có liều Đến giờ** (CHK033): từ thao tác kế tiếp sau lệnh chuyển giường, liều chưa đóng thuộc điều dưỡng được phân công ở tầng mới; nếu tầng mới chưa có điều dưỡng được phân công cho người đó thì là liều chung của tầng mới (FR-026a). Điều dưỡng tầng cũ không còn xác nhận được.
- **Phiếu "tiếp nhận" lập trước và người đó phải nhập viện trước khi Hoàn tất tiếp nhận** (CHK034): hồ sơ Đang tiếp nhận không có trạng thái Điều trị tại bệnh viện (feature 001), nên dòng "chuyển lại Điều trị tại bệnh viện" của bảng FR-035 chỉ áp cho người đã lưu trú; phiếu lập trước giữ nguyên tới khi Hoàn tất tiếp nhận hoặc Hủy tiếp nhận.
- **Các biên của lịch dùng** (CHK036): đơn PRN có số lần tối đa bằng 1 và khoảng cách tối thiểu lớn hơn 24 giờ thì lần kế tiếp bị chặn tới khi đủ khoảng cách tối thiểu (điều kiện chặt hơn trong hai điều kiện của FR-025). Liều có cửa sổ vượt qua nửa đêm thuộc ngày của thời điểm dự kiến; cửa sổ không bị cắt tại nửa đêm. Khi đổi liều một đơn "mỗi N giờ", mốc đầu của đơn thay thế do người kê nhập trên đơn thay thế (FR-004); hệ thống không tự nối chuỗi của đơn cũ.

## Requirements *(mandatory)*

### Functional Requirements

Mọi yêu cầu dưới đây kế thừa feature 000: nhóm dữ liệu (mục 1.5), lý do bắt buộc cho lệnh nhóm 2, đính chính cho bản ghi đã xác nhận, nhật ký cho mọi thay đổi, tham số theo mã CFG, "hoặc toàn bộ, hoặc không" khi một lệnh có nhiều tác động, mốc thời gian theo Asia/Ho_Chi_Minh (DBR-25), danh sách bản ghi bảo vệ (BR-M15-03, feature 000 FR-010). Phân nhóm dữ liệu của feature này:

| Dữ liệu | Nhóm (1.5) | Thao tác được phép |
| --- | --- | --- |
| Danh mục thuốc | 1 – Danh mục | Tạo, sửa, Ngừng hiệu lực; không xóa khi đã được đơn tham chiếu |
| Đơn thuốc | 2 | Chỉ qua lệnh ở bảng FR-011; chỉ sửa được ghi chú hướng dẫn (FR-014) |
| Liều thuốc (trước khi xác nhận) | 2 – do hệ thống điều khiển | Chỉ qua sự kiện và lệnh ở bảng FR-021 |
| Kết quả xác nhận liều, lần dùng PRN | 3 | Chỉ ghi thêm; sai sót xử lý bằng đính chính (thuộc danh sách bảo vệ BR-M15-03) |
| Phiếu đối chiếu thuốc | 2 khi Mở, Chờ xác nhận; 3 khi Đã xác nhận | Chỉ qua lệnh ở bảng FR-035; phiếu Đã xác nhận chỉ đính chính |
| Thuốc gia đình gửi | 2 | Chỉ qua lệnh ở bảng FR-041 |
| Lần tiếp nhận thuốc cung ứng *(bổ sung, 2026-10-11, Q-337)* | 3 | Chỉ ghi thêm; sai sót xử lý bằng đính chính (FR-054) |
| Lần tiếp nhận, hoàn trả, hủy thuốc gia đình gửi (biến động số lượng bỏ theo Q-393) | 3 | Chỉ ghi thêm |
| Lần giao thuốc mang theo, lần nhận lại | 3 | Chỉ ghi thêm; sai sót xử lý bằng đính chính |

#### A. Danh mục thuốc

- **FR-001**: Hệ thống MUST có danh mục thuốc, mỗi thuốc gồm: tên, một hoặc nhiều hoạt chất (liên kết danh mục dị nguyên của feature 001 FR-018a), hàm lượng, dạng bào chế, đường dùng mặc định, đơn vị dùng, cửa sổ thời gian riêng (nếu có, thay cho CFG-M07-01), đánh dấu "kiểm soát đặc biệt", trạng thái hiệu lực. *(Nguồn: 11.1, 11.2, 8.6, 1.5 nhóm 1)*
- **FR-002**: Quản lý viện và Bác sĩ MUST cấu hình được danh mục thuốc; thuốc đã có đơn tham chiếu MUST NOT bị xóa, chỉ Ngừng hiệu lực; thuốc Ngừng hiệu lực MUST NOT được chọn cho đơn mới nhưng đơn đang có vẫn giữ nguyên. Sửa hoạt chất hoặc cửa sổ riêng MUST chỉ áp cho đơn tạo sau và liều chưa tới đầu cửa sổ. *(Nguồn: 1.5 nhóm 1; Phụ lục 27)*
- **FR-003**: Đơn giá thuốc nguồn viện cung cấp MUST NOT được quản lý ở spec này. Thuốc nguồn viện có mục trong danh mục vật phẩm với phiên bản đơn giá do Quản lý viện quản lý (feature 004 FR-034, FR-035); feature 010 lấy đơn giá theo DBR-16. Mỗi thuốc nguồn viện trong danh mục thuốc của spec này MUST liên kết được tới mục vật phẩm tương ứng, để khoản chi phí mang mã vật phẩm (feature 010 FR-019). *(Nguồn: 6.4, 15.2, BR-M11-01; đồng bộ spec 010)*

#### B. Đơn thuốc

- **FR-004**: Mỗi đơn thuốc MUST gồm: người cao tuổi, thuốc (từ danh mục), hoạt chất, liều (số lượng và đơn vị dùng), đường dùng, loại đơn (định kỳ / khi cần – PRN), ngày bắt đầu, ngày kết thúc (nếu có), nguồn thuốc (viện cung cấp / gia đình gửi), người kê, cơ sở kê, ngày kê, ghi chú hướng dẫn, trạng thái, liên kết "thay thế cho" (nếu có). Với đơn định kỳ MUST có thêm tần suất (các mốc giờ trong ngày, hoặc mỗi N giờ từ một mốc, hoặc theo ngày trong tuần kèm mốc giờ). Với đơn PRN MUST có thêm khoảng cách tối thiểu giữa hai lần và số lần tối đa mỗi ngày. *(Nguồn: 11.1, DON_THUOC, UC-39)*
- **FR-005** *(sửa 2026-11-28, Q-461)*: Viện không kê đơn nội bộ: hệ thống MUST NOT cho tạo đơn nội bộ (Bác sĩ của viện kê); lệnh tạo hoặc đổi liều với căn cứ nội bộ MUST bị chặn 409 `INTERNAL_PRESCRIBING_DISABLED`. Viện không cấp thuốc: nguồn thuốc MUST luôn là gia đình gửi, nguồn viện cung cấp MUST bị chặn 409 `FACILITY_SUPPLY_DISABLED`. Đơn nội bộ, nguồn viện có từ trước MUST giữ để xem, tạm dừng, ngừng. *(Nguồn: BR-M07-05, Q-461)*
- **FR-006** *(sửa 2026-11-28, Q-461)*: Đơn có hai căn cứ. (a) Đơn theo toa của cơ sở kê bên ngoài MUST đi qua phiếu đối chiếu (FR-034 → FR-038), có tên cơ sở kê, người kê, ngày kê; MAY đính kèm ảnh đơn/toa. (b) Đơn dùng khi cần theo hướng dẫn của người đại diện (loại kê `FAMILY`) MUST do Điều dưỡng nhập, MUST là PRN có chỉ định, khoảng cách tối thiểu, số lần tối đa mỗi 24 giờ, người hướng dẫn và ngày hướng dẫn, MUST NOT yêu cầu cơ sở kê; thuốc MUST có dấu không kê đơn trong danh mục (cờ `allowInternalPrescribe`, nay là "không kê đơn") và MUST NOT là thuốc kiểm soát đặc biệt (409 `NOT_OVER_THE_COUNTER`). Bác sĩ không duyệt từng lô. Hệ thống không nhắc báo Bác sĩ khi dùng lặp lại; Điều dưỡng tự quyết (BR-M07-33). *(Nguồn: BR-M07-05, BR-M07-33, Q-461)*
- **FR-007**: Trước khi lưu một đơn mới (kể cả đơn thay thế và đơn tạo từ phiếu đối chiếu), hệ thống MUST kiểm tra: (a) trùng hoạt chất với mọi đơn Hiệu lực, Tạm dừng, Chờ hiệu lực của cùng người cao tuổi, trừ đơn đang được thay thế; (b) xung đột giữa hoạt chất của thuốc với các mục dị ứng đang Hiệu lực chọn từ danh mục dị nguyên. Có vấn đề thì hệ thống MUST hiển thị từng vấn đề (đơn trùng, mục dị ứng và mức độ) và MUST chỉ lưu khi người nhập ghi lý do xác nhận cho từng vấn đề; lý do và danh sách vấn đề MUST được lưu cùng đơn. *(Nguồn: BR-M07-06, BR-M01-07)*
- **FR-008**: Mục dị ứng loại "khác" (không chọn từ danh mục) MUST được hiển thị cho người nhập kèm dấu "không kiểm tra tự động" mỗi khi nhập đơn mới; hệ thống MUST NOT chặn vì mục này. *(Nguồn: feature 001 FR-018a, BR-M07-06)*
- **FR-009**: Đơn nguồn "gia đình gửi" MUST được lưu được khi chưa có thuốc gia đình gửi Được sử dụng; khi đó đơn MUST mang dấu "chưa có thuốc" và liều của đơn MUST NOT xác nhận Đã dùng được cho tới khi có thuốc gia đình gửi Được sử dụng gắn với đơn (FR-041). *(Nguồn: 11.4, BR-M07-10)*
- **FR-010**: Với đơn PRN, khoảng cách tối thiểu MUST lớn hơn 0 và số lần tối đa mỗi ngày MUST ít nhất là 1; đơn PRN MUST NOT có liều trong lịch thuốc. *(Nguồn: 11.1, BR-M07-04)*
- **FR-011**: Vòng đời đơn thuốc MUST theo bảng dưới; không có chuyển nào khác. *(Nguồn: 11.1, UC-39, UC-40, BR-M07-05 → 09, DBR-14, constitution IV)*

| Trạng thái hiện tại | Lệnh / sự kiện | Trạng thái mới | Người thực hiện | Điều kiện | Tác động |
| --- | --- | --- | --- | --- | --- |
| — | Nhập đơn | Hiệu lực (ngày bắt đầu không sau hôm nay) hoặc Chờ hiệu lực | Điều dưỡng (đơn dùng khi cần theo hướng dẫn gia đình, FR-006b); đơn theo toa ngoài do hệ thống tạo khi Bác sĩ xác nhận phiếu đối chiếu (FR-006a) | Người cao tuổi Đang lưu trú, Tạm vắng hoặc Điều trị tại bệnh viện và không có phiếu đối chiếu đang Mở/Chờ xác nhận (FR-037); đủ trường FR-004; qua kiểm tra FR-007 | Lịch thuốc tính liều (FR-018) |
| Chờ hiệu lực | Tới ngày giờ bắt đầu | Hiệu lực | Bộ lập lịch | Không mang dấu "chờ tiếp nhận" | — |
| — | Phiếu "tiếp nhận" lập trước được xác nhận (FR-034a) | Chờ hiệu lực (dấu "chờ tiếp nhận") | Hệ thống | Hồ sơ Đang tiếp nhận | Không có liều |
| Chờ hiệu lực (dấu "chờ tiếp nhận") | Hoàn tất tiếp nhận | Hiệu lực | Hệ thống | — | Ngày giờ bắt đầu = thời điểm lệnh; lịch thuốc tính liều (FR-018) |
| Hiệu lực | Tạm dừng đơn | Tạm dừng | Bác sĩ (không cần căn cứ bên ngoài, Q-461); Điều dưỡng chỉ khi có căn cứ từ cơ sở kê | Bắt buộc lý do | Liều Chưa đến giờ từ thời điểm tạm dừng chuyển Tạm dừng |
| Hiệu lực | Tiếp nhận hoặc trở về từ bệnh viện (BR-M07-09) | Tạm dừng | Hệ thống | — | Lý do "chờ đối chiếu"; gắn vào phiếu đối chiếu (FR-034) |
| Tạm dừng | Tiếp tục đơn | Hiệu lực | Bác sĩ hoặc Điều dưỡng *(Q-461, thay Q-413)* | Đơn không đang chờ đối chiếu; bắt buộc lý do và căn cứ từ cơ sở kê bên ngoài | Liều Tạm dừng có thời điểm dự kiến từ lúc tiếp tục trở lại Chưa đến giờ (FR-021) |
| Tạm dừng | Phiếu đối chiếu được xác nhận với quyết định Tiếp tục | Hiệu lực | Hệ thống | — | Như trên |
| Hiệu lực, Tạm dừng, Chờ hiệu lực | Ngừng đơn | Đã ngừng | Bác sĩ (không cần căn cứ bên ngoài, Q-461); Điều dưỡng chỉ khi có căn cứ từ cơ sở kê | Bắt buộc lý do; thời điểm ngừng không trước thời điểm lệnh | Hủy liều từ thời điểm ngừng (BR-M07-07) |
| Hiệu lực, Tạm dừng, Chờ hiệu lực | Đổi liều / đổi thuốc (FR-016) hoặc quyết định Thay đổi liều trên phiếu đối chiếu | Đã ngừng | Bác sĩ hoặc Điều dưỡng, bắt buộc căn cứ từ cơ sở kê; đơn thay thế là đơn bên ngoài (FR-006, Q-461) | Đơn thay thế qua FR-007; cùng một lệnh | Lý do "thay thế"; đơn thay thế trỏ về đơn này (DBR-14) |
| Tạm dừng | Phiếu đối chiếu được xác nhận với quyết định Ngừng | Đã ngừng | Hệ thống | — | Như "Ngừng đơn" |
| Hiệu lực, Tạm dừng | Hết ngày kết thúc | Hết hạn | Bộ lập lịch | Không được gia hạn | Không còn liều sau thời điểm kết thúc (BR-M07-08) |
| Hiệu lực, Tạm dừng, Chờ hiệu lực | Người cao tuổi chuyển trạng thái cuối | Đã ngừng | Hệ thống | — | Lý do là trạng thái cuối; FR-047 |

- **FR-012**: Khi feature 001 ghi thêm một mục dị ứng từ danh mục (feature 001 FR-020), hệ thống MUST kiểm tra mọi đơn Hiệu lực, Tạm dừng, Chờ hiệu lực của người cao tuổi đó và MUST yêu cầu feature 007 tạo một cảnh báo cho mỗi đơn xung đột; đơn MUST NOT tự ngừng. *(Nguồn: BR-M01-07, BR-M07-06)*
- **FR-013**: Đã ngừng và Hết hạn là trạng thái cuối; đơn ở trạng thái cuối MUST NOT chuyển sang trạng thái khác. Mọi lệnh ở bảng FR-011 MUST lưu người thực hiện, thời điểm, lý do (khi bảng yêu cầu) và căn cứ (đơn bên ngoài kèm cơ sở kê; Tạm dừng, Ngừng của Bác sĩ kèm lý do, Q-461). "Có căn cứ từ cơ sở kê" (bảng FR-011, FR-015) nghĩa là lệnh MUST ghi: tên cơ sở kê, người chỉ định, ngày, và hình thức — đơn hoặc toa mới, giấy ra viện, hoặc xác nhận qua điện thoại (kèm người gọi, người trả lời, thời điểm); khi có giấy tờ thì MUST đính kèm ảnh. Thiếu các trường này thì lệnh của Điều dưỡng trên đơn bên ngoài bị từ chối (CHK016). *(Nguồn: 11.1 "mọi thay đổi phải lưu lịch sử", 1.5)*
- **FR-014**: Đơn ở Hiệu lực, Tạm dừng, Chờ hiệu lực MUST NOT sửa được thuốc, hoạt chất, liều, đường dùng, tần suất, mốc giờ, loại đơn, khoảng cách tối thiểu, số lần tối đa, nguồn thuốc hay ngày bắt đầu; chỉ ghi chú hướng dẫn MUST sửa được, bởi người có quyền nhập đơn đó, và MUST lưu lịch sử giá trị trước/sau. *(Nguồn: 11.1, DBR-14)*
- **FR-015**: Lệnh "Gia hạn" MUST cho Bác sĩ hoặc Điều dưỡng, có căn cứ từ cơ sở kê (Q-461), đặt ngày kết thúc mới muộn hơn ngày kết thúc hiện tại, hoặc bỏ ngày kết thúc, kèm lý do; lịch thuốc tính liều theo ngày kết thúc mới. Rút ngắn ngày kết thúc MUST dùng lệnh Ngừng đơn với thời điểm ngừng trong tương lai. *(Nguồn: BR-M07-08; giả định: ngày kết thúc không thuộc nhóm trường bị khóa ở 11.1)*
- **FR-016**: Lệnh "Đổi liều / đổi thuốc" MUST tạo trong cùng một lần: đơn thay thế với thời điểm hiệu lực do người kê chọn (không trước thời điểm lệnh), liên kết "thay thế cho" đơn cũ; đơn cũ chuyển Đã ngừng tại đúng thời điểm hiệu lực của đơn thay thế. Nếu một phần thất bại (ví dụ đơn thay thế không qua FR-007 vì thiếu lý do) thì không phần nào được áp dụng. Khi đơn thay thế còn Chờ hiệu lực: lệnh "Ngừng đơn" trên đơn thay thế là cách hủy thay đổi — trong cùng lệnh, đơn cũ MUST thôi bị ngừng tại thời điểm đã hẹn và lịch thuốc MUST tính lại liều của đơn cũ từ thời điểm đó (FR-018); lệnh "Ngừng đơn" trên đơn cũ với thời điểm sớm hơn MUST NOT đổi đơn thay thế, và hệ thống MUST cảnh báo người thực hiện về khoảng thời gian không có liều giữa hai đơn (CHK007). *(Nguồn: 11.1, DBR-14, BR-M07-07, feature 000)*
- **FR-016a**: Mỗi đơn MUST bị thay thế bởi tối đa một đơn; lịch sử đơn của người cao tuổi MUST hiển thị được chuỗi thay thế theo thời gian với người kê và lý do từng lần. *(Nguồn: DBR-14, UC-39)*
- **FR-017**: Các Bác sĩ của cơ sở và Điều dưỡng phụ trách người cao tuổi MUST được nhắc khi đơn còn CFG-M07-04 (mặc định \[3 ngày\]) tới ngày kết thúc; hết ngày kết thúc mà không được gia hạn thì đơn MUST tự chuyển Hết hạn. "Các Bác sĩ của cơ sở" ở đây và ở bảng FR-035 là mọi tài khoản đang Hoạt động có vai trò Bác sĩ, vì vai trò này có phạm vi toàn viện (feature 002 FR-034); không giới hạn theo bác sĩ trực hay theo tầng (CHK014). *(Nguồn: BR-M07-08, CFG-M07-04)*

#### C. Lịch thuốc và vòng đời liều *(sửa 2026-10-06, Q-306)*

- **FR-018**: **(Viết lại, 2026-10-06, Q-306)** Lịch thuốc MUST tính các liều cụ thể từ mọi đơn định kỳ ở Hiệu lực, Chờ hiệu lực (trừ đơn mang dấu "chờ tiếp nhận", FR-034a) hoặc Tạm dừng, chỉ cho các thời điểm dự kiến nằm trong khoảng [ngày giờ bắt đầu, cuối ngày kết thúc] của đơn. Hệ thống MUST NOT lập sẵn bản ghi liều cho các ngày tới; trạng thái của liều chưa được ghi nhận được tính theo giờ và bảng FR-021, và được lưu khi liều đổi trạng thái theo bảng đó hoặc khi Điều dưỡng ghi nhận. Khi đơn mới được lưu, được gia hạn, được tiếp tục hoặc được tạo từ phiếu đối chiếu, lịch thuốc MUST phản ánh ngay. Lịch thuốc không có liều cho thời điểm trước ngày giờ bắt đầu của đơn. CFG-M07-03 không còn. *(Nguồn: BR-M07-01, 11.2, Q-306)*
- **FR-019**: Mỗi liều MUST là duy nhất theo (đơn thuốc, thời điểm dự kiến); lịch thuốc MUST NOT có hai liều cùng (đơn, thời điểm dự kiến). *(Nguồn: DBR-13, NFR-04)*
- **FR-020**: Mỗi liều MUST có: người cao tuổi, đơn thuốc, thuốc, liều, đường dùng, hướng dẫn, thời điểm dự kiến, cửa sổ thời gian (cửa sổ riêng của thuốc nếu có, nếu không thì CFG-M07-01, mặc định \[±30 phút\]; chốt khi liều tới đầu cửa sổ), nguồn thuốc, trạng thái, điều dưỡng phụ trách theo phân công của ca (feature 008), và sau khi xác nhận: người xác nhận, thời điểm dùng, thời điểm ghi (trên thiết bị và đồng bộ), phản ứng, lý do, ghi chú, nhãn "dùng trễ", lô thuốc gia đình gửi (nếu có). *(Nguồn: 11.2, 11.3, LIEU_THUOC, CFG-M07-01)*
- **FR-021**: Vòng đời liều MUST theo bảng dưới; không có chuyển nào khác. *(Nguồn: 11.2 sơ đồ, 11.3, BR-M07-02, 03, 07, 09, 12, BR-M04-16, constitution IV)*

| Trạng thái hiện tại | Lệnh / sự kiện | Trạng thái mới | Người thực hiện | Điều kiện | Tác động |
| --- | --- | --- | --- | --- | --- |
| — | Thời điểm dự kiến có trong lịch thuốc | Chưa đến giờ | Hệ thống (tính từ đơn) | FR-018; tại thời điểm dự kiến người cao tuổi không trong khoảng vắng đã biết và đơn Hiệu lực hoặc Chờ hiệu lực | — |
| — | Thời điểm dự kiến có trong lịch thuốc | Tạm dừng | Hệ thống (tính từ đơn) | Đơn Tạm dừng, hoặc người cao tuổi đang Tạm vắng không mang thuốc hay Điều trị tại bệnh viện | — |
| Chưa đến giờ | Tới đầu cửa sổ | Đến giờ | Bộ lập lịch | — | Liều nổi lên trong checklist điều dưỡng phụ trách (feature 005 FR-029) |
| Chưa đến giờ | Người cao tuổi Tạm vắng không mang thuốc, Điều trị tại bệnh viện; đơn Tạm dừng | Tạm dừng | Hệ thống | Thời điểm dự kiến từ lúc rời đi / tạm dừng | Không nhắc, không cảnh báo (BR-M07-03) |
| Chưa đến giờ | Điểm danh rời viện của chuyến đi; Tạm vắng có mang thuốc | Mang theo | Hệ thống | Thời điểm dự kiến trong khoảng đi dự kiến | Hiển thị trong danh sách thuốc cần mang (8.9) (BR-M07-03, BR-M04-16) |
| Tạm dừng | Trở về từ Tạm vắng; đơn Tiếp tục; phiếu đối chiếu xác nhận Tiếp tục | Chưa đến giờ, hoặc Đến giờ nếu thời điểm đó đã trong cửa sổ | Hệ thống | Cuối cửa sổ chưa qua; đơn của liều đang Hiệu lực. Trở về từ Điều trị tại bệnh viện không khôi phục liều: liều giữ Tạm dừng tới khi phiếu đối chiếu được xác nhận (FR-034, BR-M07-09) | — |
| Mang theo | Người cao tuổi trở về trước cuối cửa sổ, liều chưa được ghi nhận | Chưa đến giờ, hoặc Đến giờ nếu đã trong cửa sổ | Hệ thống | — | Liều quay lại checklist điều dưỡng và thôi thuộc lần giao thuốc mang theo (nếu có); khi xác nhận ở viện thì trừ số lượng và là sự kiện tính phí như bình thường (FR-048a) |
| Chưa đến giờ, Đến giờ, Tạm dừng, Mang theo (chưa ghi nhận) | Ngừng đơn, đổi liều, Hết hạn, quyết định Ngừng/Thay đổi liều trên phiếu | Đã hủy | Hệ thống | Thời điểm dự kiến từ thời điểm hiệu lực của thay đổi | Lý do theo nguyên nhân; lịch thuốc tính lại theo đơn thay thế (BR-M07-07) |
| Chưa đến giờ, Tạm dừng, Mang theo (chưa ghi nhận) | Người cao tuổi chuyển trạng thái cuối | Đã hủy | Hệ thống | — | FR-047 |
| Đến giờ | Xác nhận Đã dùng | Đã dùng | Điều dưỡng (FR-026) | Thời điểm dùng trong cửa sổ; FR-044 nếu nguồn gia đình gửi; FR-009 | Sự kiện tính phí nếu nguồn viện (BR-M07-14); trừ số lượng nếu nguồn gia đình gửi (BR-M07-11); FR-031 nếu có phản ứng |
| Đến giờ | Ghi Từ chối | Từ chối | Điều dưỡng (FR-026) | Bắt buộc lý do | Kiểm tra BR-M07-13 (FR-032) |
| Đến giờ | Ghi Không thực hiện | Không thực hiện | Điều dưỡng (FR-026) | Bắt buộc lý do | — |
| Đến giờ | Hết cửa sổ | Trễ | Bộ lập lịch | Chưa xác nhận | Nhắc điều dưỡng phụ trách (BR-M07-02) |
| Trễ | Xác nhận Đã dùng | Đã dùng (nhãn "dùng trễ") | Điều dưỡng (FR-026) | Thời điểm dùng sau cửa sổ và không sau thời điểm ghi | Như Đã dùng |
| Trễ | Ghi Từ chối / Không thực hiện | Từ chối / Không thực hiện | Điều dưỡng (FR-026) | Bắt buộc lý do | Như trên (bổ sung so với sơ đồ 11.2, xem Điểm cần báo lại 2) |
| Trễ | Quá CFG-M07-02 (mặc định \[30 phút\]) từ lúc Trễ | Bỏ lỡ | Bộ lập lịch | Chưa xác nhận | Cảnh báo mức trung bình (feature 007) (BR-M07-02) |
| Mang theo | Ghi nhận Đã dùng | Đã dùng | Điều dưỡng theo FR-027 | Thời điểm dùng trong khoảng đi; với "ghi theo báo lại": có người báo lại | Như Đã dùng; căn cứ "mang theo" hoặc "ghi theo báo lại" |
| Mang theo | Ghi nhận Không thực hiện | Không thực hiện | Điều dưỡng theo FR-027 | Bắt buộc lý do | — |
| Đến giờ, Trễ | Người cao tuổi chuyển trạng thái cuối | Không thực hiện | Hệ thống | — | Lý do là trạng thái cuối; không nhắc, không cảnh báo, không vào bàn giao (FR-047) |

- **FR-022**: Đã dùng, Từ chối, Không thực hiện, Bỏ lỡ, Đã hủy là trạng thái cuối. Liều Tạm dừng có cuối cửa sổ đã qua mà vẫn Tạm dừng MUST được coi là kết thúc ở trạng thái Tạm dừng: không tính Bỏ lỡ, không cảnh báo, không vào bàn giao như liều bị bỏ, và MUST NOT chuyển trạng thái nữa. Mỗi lần đóng liều MUST ghi người đóng là nhân viên (kèm căn cứ quyền) hoặc "Hệ thống" (kèm quy tắc). Lần nhắc khi liều chuyển Trễ (bảng FR-021) MUST chỉ gửi một lần cho mỗi liều, tại lúc chuyển Trễ, cho điều dưỡng phụ trách của ca chứa thời điểm đó; nếu người đó đã hết ca thì người nhận theo FR-026a. Sau lần nhắc là bước Bỏ lỡ kèm cảnh báo; người phụ trách cảnh báo Bỏ lỡ và việc leo thang do feature 007 xác định (CHK003). Liều Tạm dừng vì người cao tuổi vắng chỉ trở lại Chưa đến giờ khi đơn của nó đang Hiệu lực; nếu đơn đã bị tạm dừng bằng lệnh trong lúc vắng thì liều giữ Tạm dừng tới khi đơn được Tiếp tục, khớp dòng "Thời điểm dự kiến có trong lịch thuốc → Tạm dừng" và FR-018 (CHK055). *(Nguồn: 11.2, BR-M07-03, BR-M07-12)*
- **FR-023**: Liều đã ở Đến giờ hoặc Trễ lúc người cao tuổi rời viện tạm thời MUST NOT tự chuyển Tạm dừng hay Mang theo; điều dưỡng MUST đóng liều bằng xác nhận Đã dùng hoặc ghi Không thực hiện có lý do "vắng mặt", nếu không liều đi tiếp tới Bỏ lỡ. *(Nguồn: 11.2 sơ đồ: chỉ Chưa đến giờ → Tạm dừng / Mang theo)*

#### D. Thuốc khi cần (PRN)

- **FR-024**: Điều dưỡng MUST ghi được một lần dùng PRN cho đơn PRN Hiệu lực của người cao tuổi đang có mặt tại viện, với: thời điểm dùng, liều (không vượt liều của đơn), lý do (bắt buộc), phản ứng, ghi chú, lô thuốc gia đình gửi (nếu nguồn gia đình gửi). Lần dùng được lưu ở trạng thái Đã dùng và thuộc nhóm 3. Điều kiện "đang có mặt tại viện" có một ngoại lệ: lần dùng PRN trong khi Hoạt động bên ngoài hoặc Tạm vắng có mang thuốc được ghi theo FR-027 (CHK020). Đơn PRN cũng bị Tạm dừng khi tiếp nhận hoặc trở về từ bệnh viện và có dòng trên phiếu đối chiếu như đơn định kỳ (FR-034); trong lúc đơn Tạm dừng, không ghi được lần dùng (CHK022). *(Nguồn: BR-M07-04, UC-42, 11.3)*
- **FR-025**: Hệ thống MUST chặn lần dùng PRN khi: (a) khoảng cách từ lần dùng Đã dùng gần nhất của cùng đơn (kể cả đơn mà đơn này thay thế) nhỏ hơn khoảng cách tối thiểu; hoặc (b) số lần Đã dùng của cùng đơn (kể cả đơn mà đơn này thay thế) trong 24 giờ liền trước thời điểm dùng mới đã bằng số lần tối đa. "Số lần tối đa mỗi ngày" MUST được hiểu là số lần tối đa trong 24 giờ trượt, không phải theo ngày dương lịch; lần dùng đã bị đính chính khỏi Đã dùng không được đếm. "Kể cả đơn mà đơn này thay thế" áp cho toàn bộ chuỗi thay thế, không chỉ một cấp (FR-016a) (CHK012). Khi chặn, hệ thống MUST hiển thị thời điểm sớm nhất được dùng (thời điểm muộn hơn trong hai mốc: lần gần nhất + khoảng cách tối thiểu; lần cũ nhất trong 24 giờ + 24 giờ); hệ thống MUST NOT có thao tác vượt chặn. *(Nguồn: BR-M07-04; Clarification 2026-09-26, đề xuất Q-56)*
- **FR-025a**: Lần dùng PRN nguồn viện cung cấp MUST là sự kiện tính phí như liều Đã dùng (BR-M07-14, FR-033); lần dùng nguồn gia đình gửi MUST trừ số lượng như FR-044. Lần dùng PRN ghi sai MUST được xử lý bằng đính chính như FR-030. *(Nguồn: BR-M07-11, BR-M07-14, BR-M07-12)*

#### E. Phát thuốc, xác nhận, cảnh báo và đính chính

- **FR-026**: Xác nhận liều và ghi lần dùng PRN MUST chỉ được thực hiện bởi Điều dưỡng: (a) có giấy phép còn hiệu lực theo danh mục nghiệp vụ chuyên môn "phát thuốc và xác nhận liều" (feature 002 FR-036, 13.4); (b) được phân công người cao tuổi đó trong ca, hoặc giữ nhiệm vụ Người phụ trách ca của tầng/khu vực đó, hoặc — khi liều là "liều chung của tầng" — có ca tại tầng/khu vực đó, trong khoảng phạm vi của ca (feature 002 FR-032). Trưởng tầng, Bác sĩ, Quản lý viện MUST chỉ xem.
- **FR-026b**: *(Bổ sung 2026-11-29, Q-475)* Ghi Đã dùng, Đã dùng muộn hoặc Từ chối cho một liều định kỳ MUST đòi liều đó đã được chính người ghi "Nhận thuốc" trước, và thời điểm dùng MUST NOT trước phút Nhận thuốc; Nhận thuốc chỉ thực hiện được bởi người thỏa FR-026 cho liều Đến giờ, Trễ hoặc Hoãn, lưu người nhận và thời điểm nhận, không hết hạn, và MUST NOT đổi trạng thái hay các mốc Trễ, Bỏ lỡ của liều. Liều đã có người nhận MUST NOT được người khác nhận hay xác nhận. Người nhận MUST trả lại được khi liều chưa có kết quả, bắt buộc lý do; nhật ký MUST giữ mọi lần nhận, trả lại. Không áp cho liều Mang theo, PRN, ghi theo báo lại (FR-027, FR-028) và đính chính Đã dùng muộn. *(Nguồn: BR-M07-26, Q-475)*
- **FR-026a**: Khi người cao tuổi không có điều dưỡng được phân công trong ca (chưa phân công, điều dưỡng vắng ca hoặc nghỉ việc, feature 008), liều của người đó trong ca MUST trở thành "liều chung của tầng": hiển thị cho mọi Điều dưỡng có ca tại tầng/khu vực đó, và bất kỳ ai trong số họ đáp ứng FR-026 (a) MUST xác nhận được, với căn cứ "liều chung của tầng". Nhắc Trễ của liều chung MUST gửi cho các Điều dưỡng đó và Người phụ trách ca. Trưởng tầng và Người phụ trách ca MUST được thông báo một lần mỗi ca về người cao tuổi chưa có điều dưỡng phụ trách. Khi có phân công mới trong ca, liều chưa đóng MUST chuyển về điều dưỡng được phân công. Khi tầng/khu vực không có Điều dưỡng nào có ca (thiếu phủ theo CFG-M09-07), hệ thống MUST báo ngay Trưởng tầng và Quản lý viện mức Trung bình, kèm danh sách liều sắp tới giờ, để phân công một Điều dưỡng (feature 008); liều vẫn theo vòng đời thường (Trễ, Bỏ lỡ kèm cảnh báo) và không ai ngoài Điều dưỡng đáp ứng FR-026 được xác nhận (CHK044). Từ giờ bắt đầu ca sau, nếu bàn giao chưa được xác nhận (feature 008 FR-044a), liều Mang theo chờ ghi nhận và liều chưa đóng mà điều dưỡng được giao thuộc ca trước và không có tên trong ca nào đang diễn ra MUST cũng trở thành liều chung của tầng theo quy tắc này, mang dấu "tồn, chờ xác nhận bàn giao"; khi bàn giao được xác nhận, FR-028 áp như bình thường. *(Nguồn: 13.4, BR-M07-02, feature 005 FR-024; Clarification 2026-09-26, đề xuất Q-61; feature 008 Q-85)* *(Nguồn: 4.4 dòng "Phát thuốc, thuốc khi cần": ĐD T, TT X, BS X, QL X; BR-M07-12, 13.4)*
- **FR-027**: Liều Mang theo và lần dùng PRN trong khi Hoạt động bên ngoài hoặc Tạm vắng có mang thuốc MUST chỉ được ghi nhận bởi Điều dưỡng đáp ứng FR-026 (a): (a) Điều dưỡng đi cùng chuyến ghi tại chỗ với căn cứ "mang theo"; (b) nếu không có Điều dưỡng đi cùng (kể cả Tạm vắng cùng người thân), Điều dưỡng phụ trách người cao tuổi trong ca ghi sau khi người cao tuổi trở về, với căn cứ "ghi theo báo lại" và bắt buộc ghi người báo lại (nhân viên đi cùng, hoặc người thân kèm quan hệ). Nhân viên không phải Điều dưỡng MUST NOT ghi liều, kể cả khi là người đi cùng hay trưởng đoàn. Liều Mang theo chưa được ghi nhận khi người cao tuổi đã trở về sau cuối cửa sổ MUST được đánh dấu "chờ ghi nhận sau khi trở về". Lần dùng PRN "ghi theo báo lại" MUST được lưu kể cả khi vượt khoảng cách tối thiểu hoặc số lần tối đa (FR-025 chỉ chặn việc dùng tại chỗ), nhưng MUST gắn dấu "vượt giới hạn" và yêu cầu feature 007 tạo cảnh báo mức trung bình. *(Nguồn: BR-M07-03, BR-M04-16, 8.9, 4.4; Clarification 2026-09-26, đề xuất Q-54)*
- **FR-028**: Liều Trễ, Bỏ lỡ, Từ chối và liều Mang theo "chờ ghi nhận sau khi trở về" trong ca MUST hiện trong danh sách người lập bàn giao xem để ghi vào bàn giao; spec này không lập sẵn mục bàn giao (feature 008, BR-M09-06, Q-307); liều Mang theo chờ ghi nhận MUST hiển thị trong checklist của điều dưỡng phụ trách cho tới khi được ghi. "Điều dưỡng phụ trách" ở đây là người theo phân công hiện tại: trong khoảng từ giờ bắt đầu ca sau tới lúc bàn giao được xác nhận, liều là liều chung của tầng theo FR-026a và không còn hiện riêng cho điều dưỡng ca trước; sau khi xác nhận, liều hiện cho Điều dưỡng phụ trách của ca mới (feature 008 FR-044 (c)). Tại một thời điểm liều chỉ thuộc một trong các tập người nhận đó (làm rõ 2026-10-01, spec 008 checklist consistency CHK014). *(Nguồn: BR-M09-06, 13.5)*
- **FR-029**: Xác nhận liều của thuốc có đánh dấu "kiểm soát đặc biệt" MUST thực hiện trực tuyến, và MUST NOT được lưu tạm trên thiết bị để đồng bộ sau. Khi mất kết nối lúc cần phát thuốc loại này, điều dưỡng vẫn cho dùng, ghi tạm ngoài hệ thống, và MUST ghi liều trực tuyến ngay khi có kết nối với thời điểm dùng thực tế; bản ghi này MUST mang nhãn "ghi sau mất kết nối", MUST luôn chuyển "chờ xem lại" (bất kể thời gian mất kết nối) cho Điều dưỡng giữ nhiệm vụ Người phụ trách ca của tầng đó, hoặc nếu người đó là người ghi hay không phải Điều dưỡng thì cho một Điều dưỡng khác có ca tại tầng (người xem lại MUST khác người ghi và đáp ứng FR-026 (a)); Trưởng tầng chỉ được thông báo, và trạng thái liều xét theo thời điểm dùng thực tế như bản ghi đồng bộ muộn (liều đã Trễ/Bỏ lỡ nhưng thời điểm dùng trong cửa sổ thì chuyển Đã dùng không nhãn trễ, feature 007 nhận yêu cầu đóng cảnh báo liên quan). Việc xem lại chỉ gắn kết quả (chấp nhận / cần đính chính), không thay bản ghi; khi kết quả là cần đính chính, người xem lại hoặc người ghi gốc MUST tạo bản đính chính theo FR-030. "Ngay khi có kết nối" không có mốc thời gian riêng và không cần mã CFG: bản ghi lưu cả thời điểm dùng thực tế lẫn thời điểm ghi, người xem lại thấy khoảng chênh, và mọi bản ghi loại này đều chờ xem lại nên việc ghi chậm luôn được một người thứ hai xét (CHK048). *(Nguồn: 8.6; Clarification 2026-09-26, đề xuất Q-62, Q-66)* Với thuốc khác: các xác nhận liều khác MAY ghi ngoại tuyến theo Q-01 (mặc định) và feature 002 FR-041a; trạng thái liều khi đồng bộ muộn MUST xét theo thời điểm dùng ghi trên thiết bị (liều đã Trễ/Bỏ lỡ do mất kết nối nhưng thời điểm dùng trong cửa sổ thì chuyển Đã dùng không nhãn trễ, và feature 007 nhận yêu cầu đóng cảnh báo liên quan). *(Bổ sung, 2026-10-10, Q-327)* Với liều đã Bỏ lỡ (trạng thái cuối, FR-021), việc chuyển Đã dùng MUST thực hiện bằng một bản đính chính tạo kèm bản ghi đồng bộ, người tạo là người ghi; Bỏ lỡ vẫn là trạng thái cuối của bản gốc. Khi hai bản ghi ngoại tuyến cho cùng một liều được đồng bộ, bản hệ thống nhận trước MUST đóng liều (DBR-13); bản sau MUST bị từ chối, người ghi được báo ai đã xác nhận và nội dung được giữ để chuyển thành đính chính; nếu cả hai bản đều là Đã dùng, hệ thống MUST yêu cầu feature 007 tạo cảnh báo mức Trung bình "nghi dùng trùng liều" (CHK032). *(Nguồn: 8.6, Q-01, DBR-13, DBR-25)*
- **FR-030**: Liều đã xác nhận và lần dùng PRN MUST NOT sửa hay xóa (BR-M07-12, BR-M15-03). Đính chính MUST có lý do và chỉ do Điều dưỡng đáp ứng FR-026 (a) tạo, là: người xác nhận gốc; hoặc Điều dưỡng giữ nhiệm vụ Người phụ trách ca của tầng/khu vực đó; hoặc, với liều do Hệ thống đóng (Bỏ lỡ, Không thực hiện do trạng thái cuối), Điều dưỡng phụ trách người cao tuổi trong ca của liều. Spec này thu hẹp quy tắc đính chính của feature 000: Trưởng tầng không là Điều dưỡng MUST NOT đính chính liều. Đính chính làm thay đổi trạng thái Đã dùng MUST kích hoạt: sự kiện chi phí cho feature 010; biến động số lượng thuốc gia đình gửi tương ứng; yêu cầu đóng hoặc tạo cảnh báo liên quan ở feature 007. *(Nguồn: BR-M07-12, BR-M15-03, 1.5, DBR-23)*
- **FR-031**: Khi xác nhận liều hoặc lần dùng PRN có ghi phản ứng sau dùng, hệ thống MUST yêu cầu feature 007 tạo cảnh báo mức trung bình trở lên gắn liều đó. "Trở lên" ở đây và ở FR-032 nghĩa là spec này yêu cầu mức tối thiểu là Trung bình; việc nâng lên mức cao hơn do người tiếp nhận cảnh báo quyết định theo tiêu chí mức độ của feature 007 (9.3) (CHK010). *(Nguồn: BR-M07-13, 11.3)*
- **FR-032**: Khi một thuốc bị ghi Từ chối CFG-M05-04 (mặc định \[2\]) lần liên tiếp (tính trên các liều đã đóng của các đơn cùng thuốc của người cao tuổi, theo thứ tự thời điểm dự kiến; liều Tạm dừng, Đã hủy không tính và không làm đứt chuỗi), hệ thống MUST yêu cầu feature 007 tạo cảnh báo mức trung bình trở lên; gộp với cảnh báo cùng loại đang mở theo BR-M05-02. "Cùng thuốc" là cùng mục trong danh mục thuốc, hoặc các đơn nối với nhau qua chuỗi "thay thế cho" (kể cả khi đơn thay thế đổi sang biệt dược khác); đổi sang một đơn mới không nằm trong chuỗi thay thế thì chuỗi từ chối bắt đầu lại (CHK011). *(Nguồn: BR-M07-13, BR-M05-04, CFG-M05-04)*
- **FR-033**: **(Sửa, 2026-10-06, Q-306)** Liều nguồn viện cung cấp được xác nhận Đã dùng MUST là sự kiện tính phí gửi feature 010, trỏ về liều đó (DBR-15), để Hành chính lập khoản; trừ liều thuộc một lần "Giao thuốc mang theo" đã là sự kiện tính phí khi giao (FR-048a). Liều nguồn "gia đình gửi", kể cả thuốc mua hộ, MUST NOT là sự kiện tính phí (Q-139). Spec này cung cấp thuốc và số lượng, feature 010 quyết định đơn giá và việc khoản đó thuộc gói (DBR-16). *(Nguồn: BR-M07-14, BR-M11-01, 15.2, Q-306)*

#### F. Đối chiếu thuốc

- **FR-034a**: Khi hồ sơ người cao tuổi ở Đang tiếp nhận, Bác sĩ hoặc Điều dưỡng MUST lập được trước phiếu đối chiếu lý do "tiếp nhận" và tự thêm dòng cho mỗi thuốc trong "thuốc đang sử dụng khi tiếp nhận" của hồ sơ sức khỏe ban đầu (feature 001 FR-017); hệ thống không tạo sẵn dòng (Q-306). *(Sửa 2026-11-18, Q-411)* Hệ thống MUST NOT chặn tự động theo danh sách này vì đó là chữ tự do (feature 001 FR-017); người xác nhận MUST so phiếu với danh sách và trả lại phiếu khi còn thuốc chưa có dòng (FR-038). Phiếu MAY được gửi, xác nhận trước khi Hoàn tất tiếp nhận theo FR-038. Mỗi hồ sơ MUST có tối đa một phiếu lý do "tiếp nhận" chưa Đã hủy. Đơn tạo từ phiếu xác nhận trước MUST ở Chờ hiệu lực với dấu "chờ tiếp nhận", MUST NOT có liều, và chuyển Hiệu lực ngay tại lệnh Hoàn tất tiếp nhận (ngày giờ bắt đầu = thời điểm lệnh); lịch thuốc tính liều từ thời điểm đó (FR-018). Hạn CFG-M07-05 và cảnh báo quá hạn MUST chỉ tính từ thời điểm Hoàn tất tiếp nhận. Nếu hồ sơ chuyển Hủy tiếp nhận, phiếu lập trước còn Mở hoặc Chờ xác nhận MUST chuyển Đã hủy và các đơn "chờ tiếp nhận" MUST chuyển Đã ngừng (FR-047); phiếu đã Đã xác nhận giữ nguyên làm lịch sử. Khi "thuốc đang sử dụng khi tiếp nhận" của hồ sơ sức khỏe ban đầu thay đổi (feature 001) sau khi phiếu đã lập: phiếu còn Mở thì hệ thống MUST báo người thực hiện để thêm dòng cho thuốc mới và tự sửa dòng của thuốc đã bị bỏ; dấu "thuốc đã bỏ" chỉ tính khi hiển thị, hệ thống không tự sửa phiếu (BR-M07-22, Q-307, Q-312); phiếu Chờ xác nhận hoặc Đã xác nhận MUST NOT tự đổi, hệ thống báo người thực hiện và người xác nhận để Trả lại phiếu hoặc xử lý bằng lệnh đơn thuốc (CHK008). *(Nguồn: BR-M07-09, 11.5, 5.6; Clarification 2026-09-26, đề xuất Q-57)*
- **FR-034**: **(Sửa, 2026-10-06, Q-306)** Khi người cao tuổi được Hoàn tất tiếp nhận hoặc Ghi nhận trở về từ Điều trị tại bệnh viện (feature 004), trong cùng một lệnh hệ thống MUST (với tiếp nhận: chỉ khi chưa có phiếu "tiếp nhận" Đã xác nhận theo FR-034a; nếu đã có thì chỉ chuyển các đơn "chờ tiếp nhận" sang Hiệu lực, không tạm dừng, không cần phiếu mới; nếu đã có phiếu lập trước còn Mở hoặc Chờ xác nhận thì dùng phiếu đó): chuyển mọi đơn Hiệu lực, Chờ hiệu lực của người đó sang Tạm dừng với lý do "chờ đối chiếu"; chuyển liều chưa xác nhận của các đơn đó từ thời điểm lệnh sang Tạm dừng; báo Điều dưỡng phụ trách và các Bác sĩ của cơ sở cần lập phiếu đối chiếu (BR-M07-09). Hệ thống MUST NOT tự tạo phiếu hay tạo sẵn dòng. Bác sĩ hoặc Điều dưỡng lập phiếu với lý do (tiếp nhận / trở về từ bệnh viện) và tự thêm dòng; gửi xác nhận MUST bị chặn khi còn đơn "chờ đối chiếu" hoặc đơn Tạm dừng của người đó chưa có dòng trên phiếu (thuốc đang dùng khi tiếp nhận do người xác nhận kiểm, FR-034a, Q-411). Hạn CFG-M07-05 tính từ thời điểm lệnh; tới hạn mà người cao tuổi chưa có phiếu Đã xác nhận (kể cả khi chưa lập phiếu), hệ thống MUST yêu cầu feature 007 tạo cảnh báo mức trung bình "chưa đối chiếu thuốc". *(Nguồn: BR-M07-09, 11.5, 5.6, Q-306)*
- **FR-034b**: **(Bổ sung, 2026-10-11, Q-340)** Bác sĩ hoặc Điều dưỡng MUST lập được phiếu đối chiếu lý do "theo yêu cầu chuyên môn" cho người cao tuổi Đang lưu trú, Tạm vắng hoặc Hoạt động bên ngoài, bắt buộc lý do (thay đổi lớn về tình trạng điều trị theo quy trình của viện); hệ thống MUST NOT tự lập hay nhắc lập phiếu này (Q-307). Người thực hiện thêm dòng cho đơn hiện có; đơn MUST NOT bị tạm dừng khi lập phiếu; phiếu không có hạn CFG-M07-05 và không tạo cảnh báo quá hạn. Gửi xác nhận cần đủ dòng cho mọi đơn Hiệu lực, Tạm dừng, Chờ hiệu lực tại lúc gửi. Khi xác nhận, FR-036 áp như phiếu khác; dòng "Tiếp tục" với đơn đang Hiệu lực giữ nguyên đơn. FR-037 áp cho phiếu này. *(Nguồn: 11.5, BR-M07-25, Q-340, Q-55)*
- **FR-035**: Vòng đời phiếu đối chiếu MUST theo bảng dưới. *(Nguồn: 11.5, BR-M07-09, UC-43, PHIEU_DOI_CHIEU, constitution IV)*

| Trạng thái hiện tại | Lệnh / sự kiện | Trạng thái mới | Người thực hiện | Điều kiện | Tác động |
| --- | --- | --- | --- | --- | --- |
| — | Lập trước khi hồ sơ Đang tiếp nhận | Mở | Bác sĩ, Điều dưỡng | FR-034a | Chưa có hạn |
| — | Lập phiếu sau tiếp nhận (chưa có phiếu "tiếp nhận") hoặc sau trở về từ bệnh viện | Mở | Bác sĩ, Điều dưỡng | FR-034; chưa có phiếu Mở hoặc Chờ xác nhận khác của người đó | Hạn = thời điểm Hoàn tất tiếp nhận hoặc Ghi nhận trở về + CFG-M07-05 |
| — | Lập phiếu theo yêu cầu chuyên môn *(bổ sung, 2026-10-11, Q-340)* | Mở | Bác sĩ, Điều dưỡng | FR-034b; bắt buộc lý do; chưa có phiếu Mở hoặc Chờ xác nhận khác của người đó | Không có hạn; không tạm dừng đơn |
| Mở, Chờ xác nhận (lập trước) | Hoàn tất tiếp nhận | Giữ nguyên | Hệ thống | — | Hạn = thời điểm Hoàn tất tiếp nhận + CFG-M07-05; thông báo như dòng trên |
| Mở | Thêm dòng từ đơn ra viện / thuốc đang dùng; ghi quyết định từng dòng | Mở | Người thực hiện (FR-038) | Dòng Thay đổi liều, Thêm mới qua FR-007 và đủ trường FR-004; dòng Thay đổi liều, Thêm mới ghi căn cứ từ cơ sở kê bên ngoài (cơ sở, người, ngày) trong lý do, đơn thay thế là đơn bên ngoài có cơ sở kê (FR-006); dòng Ngừng do Bác sĩ quyết kèm lý do, người khác ghi căn cứ từ cơ sở kê *(Q-411, Q-461)* | Lưu lịch sử thay đổi của phiếu |
| Mở | Gửi xác nhận | Chờ xác nhận | Người thực hiện | Mọi dòng có quyết định; dòng Ngừng có lý do; đủ dòng cho đơn theo FR-034, FR-034b; phiếu không có dòng gửi được khi người cao tuổi không có đơn phải đối chiếu *(Q-411)* | Thông báo người xác nhận |
| Chờ xác nhận | Trả lại | Mở | Người xác nhận | Bắt buộc lý do | Thông báo người thực hiện |
| Chờ xác nhận | Xác nhận | Đã xác nhận | Người xác nhận (FR-038) | Phiếu Điều dưỡng gửi: người xác nhận là Bác sĩ; phiếu Bác sĩ lập: Bác sĩ đó tự xác nhận (không áp quy tắc hai người, Q-461); với dòng tạo đơn bên ngoài phải có cơ sở kê (FR-006); người xác nhận kiểm đủ dòng cho thuốc đang dùng khi tiếp nhận và căn cứ của dòng Ngừng, Thay đổi liều *(Q-411)* | Áp FR-036 trong cùng một lệnh |
| Mở, Chờ xác nhận | Tới hạn CFG-M07-05 (mặc định \[4 giờ\]) mà chưa Đã xác nhận | Giữ nguyên (gắn dấu "quá hạn") | Bộ lập lịch | Phiếu đã có hạn (không áp khi hồ sơ còn Đang tiếp nhận) | Cảnh báo mức trung bình (feature 007) (BR-M07-09) |
| Mở, Chờ xác nhận | Hủy phiếu *(bổ sung 2026-11-26, Q-447)* | Đã hủy | Bác sĩ, Điều dưỡng có quyền ghi phiếu đối chiếu | Bắt buộc lý do | Không đổi đơn nào (đơn đang Tạm dừng vẫn Tạm dừng); hạn CFG-M07-05 và cảnh báo quá hạn giữ mốc cũ, phiếu lập lại tiếp tục mốc đó |
| Mở, Chờ xác nhận | Người cao tuổi chuyển lại Điều trị tại bệnh viện | Đã hủy | Hệ thống | — | Lý do "chuyển viện lại"; các đơn giữ Tạm dừng |
| Mở, Chờ xác nhận | Người cao tuổi chuyển trạng thái cuối | Đã hủy | Hệ thống | — | FR-047 |

- **FR-036**: Khi phiếu được xác nhận, trong cùng một lần hệ thống MUST áp quyết định từng dòng: **Tiếp tục** – đơn Tạm dừng chuyển Hiệu lực; **Ngừng** – đơn chuyển Đã ngừng với lý do trên dòng; **Thay đổi liều** – đơn cũ chuyển Đã ngừng và đơn thay thế Hiệu lực trỏ về đơn cũ (DBR-14); **Thêm mới** – đơn mới Hiệu lực. Dòng từ đơn ra viện hoặc thuốc đang dùng khi tiếp nhận mà được chọn "Ngừng" (không dùng tiếp) MUST được lưu làm căn cứ, không tạo đơn. Sau đó lịch thuốc MUST tính liều hoặc khôi phục liều Tạm dừng từ thời điểm xác nhận (FR-018, FR-021); đồng thời gỡ dấu "quá hạn" và yêu cầu feature 007 đóng cảnh báo "chưa đối chiếu thuốc". Nếu một phần thất bại thì không phần nào được áp dụng. *(Nguồn: 11.5, BR-M07-09, DBR-14, feature 000)*
- **FR-037**: Khi người cao tuổi có phiếu đối chiếu Mở hoặc Chờ xác nhận, lệnh Nhập đơn, Tiếp tục đơn, Đổi liều ngoài phiếu MUST bị chặn; thay đổi phải ghi trên phiếu; lệnh Ngừng đơn vẫn được phép (và dòng tương ứng trên phiếu được đánh dấu "đã ngừng ngoài phiếu"). *(Nguồn: BR-M07-09 "lịch thuốc chỉ chạy lại khi phiếu được xác nhận")*
- **FR-038**: Mỗi phiếu MUST lưu người thực hiện, người xác nhận, thời điểm tạo, thời điểm gửi, thời điểm xác nhận và lịch sử. Người thực hiện (người ghi quyết định và gửi xác nhận) MUST là Bác sĩ hoặc Điều dưỡng trong phạm vi (4.4 dòng "Đối chiếu thuốc": BS T, ĐD T); người xác nhận MUST là Bác sĩ, Điều dưỡng không xác nhận *(sửa theo Q-473, 2026-11-30)*. *(Sửa theo Q-461, 2026-11-27)*: viện có một Bác sĩ nên không áp quy tắc hai người; phiếu do Điều dưỡng gửi MUST do Bác sĩ xác nhận; phiếu do Bác sĩ lập MAY do chính Bác sĩ đó xác nhận. Dòng Thay đổi liều, Thêm mới MUST tạo đơn bên ngoài có cơ sở kê (FR-006). *(Nguồn: 11.5, UC-43, BR-M07-05; Clarification 2026-09-26, Q-55, Q-461)*
- **FR-039**: Phiếu Đã xác nhận MUST NOT sửa; sai sót trên phiếu MUST xử lý bằng bản đính chính có lý do trỏ về phiếu, và thay đổi thuốc thực tế sau đó MUST qua lệnh đơn thuốc ở bảng FR-011. Bản đính chính của phiếu MUST do người thực hiện hoặc người xác nhận của chính phiếu đó lập, và MUST được một Bác sĩ hoặc Điều dưỡng khác người lập xác nhận trước khi có hiệu lực (quy tắc hai người của FR-038); nó chỉ sửa nội dung ghi trên phiếu, MUST NOT đổi trạng thái hay nội dung của đơn thuốc (CHK004). *(Nguồn: 1.5 nhóm 3, PHIEU_DOI_CHIEU)*

#### G. Thuốc gia đình gửi

- **FR-040**: Điều dưỡng MUST ghi nhận được việc tiếp nhận thuốc gia đình gửi với: người cao tuổi, tên thuốc (chọn từ danh mục nếu có, nếu không ghi tự do kèm hoạt chất nếu biết), hàm lượng, số lượng và đơn vị, hạn dùng, tình trạng bao bì, có đơn/toa hay không (kèm ảnh nếu có), người giao (người thân trong danh sách người thân của người cao tuổi, feature 012, hoặc ghi rõ họ tên và quan hệ), người nhận, thời điểm. Thuốc đã hết hạn dùng lúc tiếp nhận MUST được ghi nhận nhưng MUST NOT chuyển Được sử dụng. Thuốc mua hộ (feature 010, đề nghị mua hộ ở trạng thái Đã mua) MUST được tiếp nhận theo FR này, với nguồn "gia đình gửi", người giao là nhân viên đã mua, và tham chiếu tới đề nghị mua hộ. Liều dùng thuốc đó MUST NOT là sự kiện tính phí (FR-033), vì thuốc đã được tính ở khoản mua hộ. Với thuốc được ghi tên tự do (không có trong danh mục), người thực hiện lệnh "Xác nhận sử dụng" MUST chọn mục danh mục thuốc tương ứng sau khi đối chiếu toa và bao bì; điều kiện "cùng thuốc (hoặc cùng hoạt chất và hàm lượng)" của bảng FR-041 được xét trên mục đã chọn. Không xác định được mục tương ứng thì thuốc chỉ chuyển được sang Chỉ giữ hộ (CHK015). *(Nguồn: 11.4, UC-44, THUOC_GIA_DINH_GUI; đồng bộ spec 010, Q-139)*
- **FR-041**: Vòng đời thuốc gia đình gửi MUST theo bảng dưới. *(Nguồn: 11.4, BR-M07-10, 11, UC-44, constitution IV)*

| Trạng thái hiện tại | Lệnh / sự kiện | Trạng thái mới | Người thực hiện | Điều kiện | Tác động |
| --- | --- | --- | --- | --- | --- |
| — | Tiếp nhận | Chờ đối chiếu | Điều dưỡng | FR-040; người cao tuổi chưa ở trạng thái cuối | Lưu lần tiếp nhận và số lượng ban đầu |
| Chờ đối chiếu, Chỉ giữ hộ | Xác nhận sử dụng (gắn đơn) | Được sử dụng | Bác sĩ, Điều dưỡng | Có đơn Hiệu lực, Tạm dừng hoặc Chờ hiệu lực nguồn "gia đình gửi" cùng thuốc (hoặc cùng hoạt chất và hàm lượng); có đơn/toa hoặc đơn của viện làm căn cứ; chưa hết hạn dùng; bao bì còn nhận diện được | Liều của đơn lấy nguồn từ thuốc này; gỡ dấu "chưa có thuốc" của đơn (FR-009) |
| Chờ đối chiếu | Chỉ giữ hộ | Chỉ giữ hộ | Bác sĩ, Điều dưỡng | Bắt buộc lý do (không rõ nguồn gốc, không có căn cứ, không có đơn tương ứng, hết hạn dùng…) | Không gắn vào lịch dùng (BR-M07-10) |
| Được sử dụng | Ngừng sử dụng | Chỉ giữ hộ | Bác sĩ, Điều dưỡng | Bắt buộc lý do | Gỡ liên kết với đơn |
| Được sử dụng | Đơn gắn chuyển Đã ngừng/Hết hạn mà không có đơn thay thế cùng thuốc nguồn gia đình gửi | Chỉ giữ hộ | Hệ thống | — | Lý do theo đơn; thông báo Điều dưỡng phụ trách |
| Được sử dụng | Qua ngày hạn dùng | Chỉ giữ hộ | Bộ lập lịch | — | Lý do "hết hạn dùng"; thông báo Điều dưỡng phụ trách, người liên hệ chính và người đại diện (cùng tập người nhận với FR-046) (BR-M07-11) |
| Được sử dụng | Ghi dùng hết (Q-393) | Đã dùng hết | Điều dưỡng | — | Thông báo Điều dưỡng phụ trách (bổ sung, xem Điểm cần báo lại 5) |
| Chờ đối chiếu, Chỉ giữ hộ | Hoàn trả | Đã hoàn trả | Điều dưỡng | Người nhận thuộc danh sách người thân của người cao tuổi (feature 012) hoặc người được người đại diện chỉ định; ghi số lượng đếm thực tế lúc trả, người giao, người nhận, thời điểm | Không còn là "thuốc gia đình gửi đang giữ" (feature 004) |
| Chờ đối chiếu, Chỉ giữ hộ | Hủy theo yêu cầu gia đình | Đã hủy theo yêu cầu gia đình | Điều dưỡng | Có yêu cầu của người đại diện (ghi cách nhận yêu cầu); ghi số lượng đếm thực tế lúc hủy, người chứng kiến, lý do | Như trên |

- **FR-042**: Đã hoàn trả, Đã hủy theo yêu cầu gia đình và Đã dùng hết là trạng thái cuối. Thuốc ở Chờ đối chiếu hoặc Chỉ giữ hộ MUST NOT được gắn vào lịch dùng, và liều của đơn MUST NOT lấy nguồn từ thuốc đó. *(Nguồn: BR-M07-10, 11.4)*
- **FR-043**: Khi đơn gắn với thuốc gia đình gửi được thay thế (đổi liều) bởi đơn cùng thuốc và nguồn "gia đình gửi", liên kết MUST chuyển sang đơn thay thế trong cùng lệnh, thuốc giữ Được sử dụng. Một đơn MAY gắn với nhiều lô thuốc gia đình gửi Được sử dụng. Một lô MAY gắn với nhiều đơn cùng thuốc của cùng người cao tuổi (ví dụ một đơn định kỳ và một đơn PRN). *(Phần tính số ngày còn lại bỏ theo Q-393.)* *(Nguồn: 11.4, DBR-14)*
- **FR-044**: **(Sửa, 2026-10-29, Q-393)** Khi xác nhận Đã dùng một liều hoặc lần dùng PRN nguồn gia đình gửi, hệ thống MUST chặn khi đơn không còn lô thuốc gia đình gửi nào ở Được sử dụng và chưa hết hạn dùng. Hệ thống MUST NOT yêu cầu chọn lô và MUST NOT trừ số lượng của lô. *(Nguồn: BR-M07-10, BR-M07-11, Q-393)*
- **FR-045**: **(Sửa, 2026-10-29, Q-393)** Hệ thống chỉ lưu số lượng lúc tiếp nhận; không có biến động số lượng và không có lệnh "Kiểm kê điều chỉnh". Người thân gửi thêm cùng thuốc MUST được ghi như một lần tiếp nhận mới (lô mới). Hoàn trả và Hủy theo yêu cầu gia đình áp cho cả lô, MUST ghi số lượng đếm thực tế lúc trả hoặc hủy; không có hoàn trả một phần của một lô. Lô Được sử dụng chuyển Đã dùng hết khi Điều dưỡng ghi lệnh "Ghi dùng hết". *(Nguồn: BR-M07-11, BR-M07-19, Q-393)*
- **FR-046**: **(Sửa, 2026-10-29, Q-393)** Điều dưỡng MUST ghi được lệnh "Báo gia đình sắp hết" trên một lô Được sử dụng, kèm ghi chú. Trong cùng lệnh, hệ thống MUST yêu cầu feature 009 thông báo mức Trung bình (feature 009 FR-043b, Q-116; nội dung chia phần "chung" gồm việc thuốc sắp hết và ghi chú, phần "sức khỏe" gồm tên thuốc, hàm lượng) cho người liên hệ chính và người đại diện; lần báo được ghi nhật ký (feature 000). Hệ thống MUST NOT tự tính số ngày dùng còn lại và MUST NOT tự gửi nhắc theo mốc (bỏ CFG-M07-06, CFG-M07-07, Q-247, Q-264). Mỗi thông báo dùng khóa sự kiện (lô, lần báo) theo feature 009 FR-005. *(Nguồn: BR-M07-11, Q-393)*

#### H. Tác động từ trạng thái người cao tuổi, quyền xem và dữ liệu cung cấp

- **FR-047**: Khi người cao tuổi chuyển trạng thái cuối (Kết thúc lưu trú, Qua đời, Hủy tiếp nhận), trong cùng lệnh đó hệ thống MUST: chuyển mọi đơn Hiệu lực, Tạm dừng, Chờ hiệu lực sang Đã ngừng; chuyển liều Chưa đến giờ, Tạm dừng, Mang theo chưa ghi nhận sang Đã hủy; chuyển liều Đến giờ, Trễ sang Không thực hiện (người đóng là Hệ thống, lý do trạng thái cuối) và không nhắc, không cảnh báo, không đưa vào bàn giao; chuyển phiếu đối chiếu Mở hoặc Chờ xác nhận sang Đã hủy; yêu cầu feature 007 đóng cảnh báo bỏ lỡ liều và chưa đối chiếu thuốc đang mở. Thuốc gia đình gửi và lần giao thuốc mang theo chưa Đã nhận lại MUST giữ nguyên trạng thái để được hoàn trả, hủy hoặc nhận lại (feature 004 FR-063 (c), FR-071). *(Nguồn: 5.6, 6.8, feature 004 FR-070, FR-071)*
- **FR-048**: Khi người cao tuổi chuyển Tạm vắng, feature 004 MUST cho biết lệnh "có mang thuốc" hay "không mang thuốc" và khoảng vắng dự kiến; khi chuyển Hoạt động bên ngoài, feature 014 cho biết khoảng đi dự kiến. Spec này áp bảng FR-021 theo các thông tin đó; khi người cao tuổi trở về sớm hoặc muộn hơn dự kiến, liều MUST được tính lại theo thời điểm trở về thực tế. *(Nguồn: BR-M07-03, BR-M04-16, 5.6)*
- **FR-048a**: Khi người cao tuổi rời viện có mang thuốc, Điều dưỡng MUST ghi được lần "Giao thuốc mang theo" gồm: từng đơn (định kỳ có liều Mang theo, hoặc PRN), số lượng giao, lô thuốc gia đình gửi (với nguồn gia đình gửi; chỉ để biết đã giao lô nào), người nhận (nhân viên đi cùng, trưởng đoàn hoặc người thân kèm quan hệ), người giao, thời điểm. Trong cùng lệnh: với nguồn gia đình gửi, số lượng của lô không đổi (**sửa, 2026-10-29, Q-393**); với nguồn viện cung cấp, lần giao là sự kiện tính phí theo số lượng giao, trỏ về lần giao (feature 010, Q-306). Khi người cao tuổi trở về, Điều dưỡng MUST ghi được lần "Nhận lại thuốc mang theo" với số lượng trả lại từng đơn (không vượt số lượng đã giao); với nguồn viện, feature 010 nhận sự kiện để tính lại khoản chưa chốt, hoặc báo Hành chính lập khoản điều chỉnh nếu kỳ đã chốt. Liều Mang theo và lần dùng PRN thuộc một lần giao MUST NOT là sự kiện tính phí thêm khi được ghi Đã dùng (FR-033). Nếu người cao tuổi rời viện mà không có lần giao nào, liều Mang theo được ghi Đã dùng trừ số lượng và là sự kiện tính phí theo từng liều như bình thường. Lần giao đang mở (chưa ghi nhận lại) MUST xuất hiện trong checklist của điều dưỡng phụ trách sau khi người cao tuổi trở về và trong danh sách người lập bàn giao xem để ghi vào bàn giao cho tới khi được ghi nhận lại (kể cả nhận lại số lượng 0). Lần giao chỉ bao các liều Mang theo và lần dùng PRN có thời điểm dùng trong khoảng vắng: liều quay về Chưa đến giờ / Đến giờ khi người cao tuổi trở về sớm (bảng FR-021) MUST thôi thuộc lần giao, được trừ số lượng và là sự kiện tính phí theo FR-033, FR-044 khi xác nhận ở viện, và thuốc của liều đó MUST được tính trong số lượng nhận lại; thuốc đã giao chỉ được dùng lại cho liều ở viện sau khi đã được ghi "Nhận lại" vào lô (Q-65), liều ở viện luôn trừ lô và tính phí như bình thường; nếu lần giao còn mở khi điều dưỡng xác nhận liều đó, hệ thống MUST nhắc ghi "Nhận lại thuốc mang theo" trước nhưng MUST NOT chặn. Vòng đời lần giao MUST theo bảng dưới. *(Nguồn: BR-M07-11, BR-M07-14, 8.9 "kiểm tra thuốc cần mang"; Clarification 2026-09-26, đề xuất Q-58, Q-60)*
- **FR-048b**: **(Đồng bộ spec 014, Q-171)** Với người cao tuổi đã được đánh giá Đạt cho một chuyến đi (feature 014), Điều dưỡng MUST ghi được lệnh "Không mang thuốc" gồm người cao tuổi, chuyến, lý do; các liều trong khoảng đi dự kiến khi đó chuyển Tạm dừng như Tạm vắng không mang thuốc (bảng FR-021). Feature 014 đọc lần giao thuốc mang theo hoặc lệnh này để cho phép điểm danh rời viện. Khi feature 014 báo chuyến bị hủy, người chuyển "Không đi" hoặc chuyến dời sang ngày khác sau khi đã có lần giao thuốc, điều dưỡng phụ trách MUST được nhắc ghi Nhận lại (Q-58); khi feature 014 đính chính thời điểm rời/về, liều MUST được tính lại như FR-048. *(Nguồn: BR-M07-03 "không mang thuốc", Q-58, Q-171; feature 014 FR-038, FR-038a, FR-031a)*

| Trạng thái hiện tại | Lệnh / sự kiện | Trạng thái mới | Người thực hiện | Điều kiện | Tác động |
| --- | --- | --- | --- | --- | --- |
| — | Giao thuốc mang theo | Đang mang theo | Điều dưỡng (FR-026 (a)) | Người cao tuổi đang rời viện hoặc sắp rời viện có mang thuốc; lô gia đình gửi đủ số lượng, chưa hết hạn dùng | Trừ số lượng lô; với nguồn viện, lần giao là sự kiện tính phí theo số lượng giao |
| Đang mang theo | Người cao tuổi trở về | Chờ nhận lại | Hệ thống | — | Hiện trong checklist điều dưỡng phụ trách và danh sách người lập bàn giao xem |
| Đang mang theo, Chờ nhận lại | Nhận lại thuốc mang theo | Đã nhận lại | Điều dưỡng (FR-026 (a)) | Số lượng nhận lại từng đơn không vượt số lượng giao | Cộng lại vào lô; giảm số tính phí của lần giao, feature 010 tính lại khoản hoặc báo Hành chính lập khoản điều chỉnh |
| Đang mang theo, Chờ nhận lại | Người cao tuổi chuyển trạng thái cuối | Chờ nhận lại (giữ nguyên nếu đã Chờ nhận lại) | Hệ thống | — | Lần giao chưa Đã nhận lại là điều kiện chặn Kết thúc lưu trú (trừ ngoại lệ được Quản lý viện duyệt) và là một mục của danh sách việc sau qua đời, như thuốc gia đình gửi (FR-047); Điều dưỡng ghi Nhận lại, kể cả số lượng 0 với lý do "người thân giữ lại" (Q-64) |

Đã nhận lại là trạng thái cuối; sai sót của lần giao hoặc lần nhận lại MUST được xử lý bằng đính chính có lý do, do người ghi gốc hoặc Điều dưỡng giữ nhiệm vụ Người phụ trách ca tạo, kèm biến động số lượng và sự kiện chi phí tương ứng. Một lượt vắng hoặc một chuyến đi MAY có nhiều lần giao (giao bổ sung, hoặc giao cho người nhận khác); mỗi lần giao có vòng đời riêng theo bảng trên và được nhận lại riêng (CHK045). "Nhận lại" thuốc nguồn viện cung cấp chỉ ghi số lượng trả lại để giảm chi phí; thuốc được trả về nơi cấp phát của viện ngoài hệ thống, vì hệ thống không quản lý kho thuốc viện (1.2) (CHK050).
- **FR-049**: Quyền xem MUST theo 4.4: Bác sĩ, Quản lý viện xem mọi đơn, liều, phiếu đối chiếu, thuốc gia đình gửi; Điều dưỡng xem trong phạm vi phân công (theo feature 002); Trưởng tầng xem liều và trạng thái liều trong phạm vi (dòng "Phát thuốc": X) nhưng MUST NOT xem hay thao tác trên đơn thuốc và phiếu đối chiếu (dòng "Đơn thuốc", "Đối chiếu thuốc": —); Nhân viên chăm sóc, Nhân viên bếp, Nhân viên hành chính (sửa, 2026-10-06, Q-282, Q-283: bỏ Dinh dưỡng viên, Nhân viên vệ sinh) MUST NOT xem thông tin thuốc (19.3); Người thân xem đơn thuốc chỉ khi có bản đồng ý chia sẻ dữ liệu đang hiệu lực bao gồm người thân đó (chú thích ¹), luôn xem được thuốc gia đình gửi của người cao tuổi (tên thuốc, trạng thái, số lượng lúc tiếp nhận, hạn dùng) không cần bản đồng ý, xem phiếu đối chiếu đã xác nhận chỉ khi có bản đồng ý đang hiệu lực bao gồm người thân đó (như đơn thuốc), và không xem liều. "Người thân" xem thuốc gia đình gửi là mọi người thân có quan hệ Hiệu lực với người cao tuổi và có tài khoản cổng (feature 002 FR-045), không chỉ người liên hệ chính và người đại diện (CHK051). Giới hạn xem của FR này áp cả cho thông báo, nhật ký và báo cáo: nội dung nêu tên thuốc chỉ tới người có quyền xem thuốc; Trưởng tầng nhận thông báo về liều trong phạm vi quyền xem liều của mình; báo cáo tỷ lệ Bỏ lỡ, Từ chối (FR-051) không chứa tên thuốc với vai trò không được xem thuốc; thông báo cho người thân chia phần "chung" và "sức khỏe" theo FR-046 (CHK038). *(Nguồn: 4.4, 19.3, BR-M01-08, DBR-03; Clarification 2026-09-26, đề xuất Q-59)*
- **FR-050**: Hệ thống MUST cung cấp danh sách "thuốc đang dùng" (đơn Hiệu lực và Tạm dừng, kèm liều và mốc giờ) cho thẻ thông tin khẩn cấp và bản tóm tắt chuyển viện (feature 007, 9.5, BR-M05-14), và liều của người được phân công cho checklist điều dưỡng (feature 005 FR-029). *(Nguồn: 9.5, BR-M05-14, 8.3 "Làm rõ")*
- **FR-051**: Hệ thống MUST cung cấp cho báo cáo sức khỏe (18.3, feature 016): tỷ lệ liều Bỏ lỡ, Từ chối theo người cao tuổi và theo ca; số phiếu đối chiếu quá hạn. Định nghĩa là căn cứ cho feature 016:
  - tỷ lệ liều Bỏ lỡ (Từ chối) = số liều Bỏ lỡ (Từ chối) ÷ số liều có trạng thái cuối Đã dùng, Từ chối, Không thực hiện hoặc Bỏ lỡ, có thời điểm dự kiến trong khoảng;
  - liều Mang theo đã ghi Đã dùng hoặc Không thực hiện có vào mẫu số; liều Đã hủy, liều kết thúc ở Tạm dừng (FR-022) và liều Không thực hiện do người cao tuổi chuyển trạng thái cuối (FR-047, người đóng "Hệ thống") không vào mẫu số, loại cuối được đếm riêng; liều mang nhãn "dùng trễ" đếm riêng;
  - ca của một liều là ca của tầng người cao tuổi có khoảng giờ chứa thời điểm dự kiến của liều, kể cả liều chung của tầng (Q-61);
  - phiếu đối chiếu quá hạn là phiếu Mở hoặc Chờ xác nhận đang mang dấu "quá hạn" (bảng trạng thái phiếu, CFG-M07-05).

  *(Nguồn: 18.3; FR-022, FR-047; đồng bộ spec 016)*
- **FR-052**: Bảng tổng hợp giao tiếp với feature khác:

| Chiều | Feature | Sự kiện / dữ liệu |
| --- | --- | --- |
| Nhận | 001 | Dị ứng mới (FR-012); thuốc đang dùng khi tiếp nhận; trạng thái người cao tuổi |
| Nhận | 002 | Giấy phép, phạm vi dữ liệu, nhiệm vụ Người phụ trách ca, kiểm tra quyền ngoại tuyến |
| Nhận | 004 | Hoàn tất tiếp nhận, Cho tạm vắng (có/không mang thuốc), Ghi nhận trở về (từ Tạm vắng / từ bệnh viện), trạng thái cuối |
| Nhận | 008, 014 | Phân công điều dưỡng theo ca; điểm danh rời viện/trở về của chuyến đi |
| Cung cấp | 004 | Còn thuốc gia đình gửi đang giữ (Chờ đối chiếu, Được sử dụng, Chỉ giữ hộ) hoặc lần giao thuốc mang theo chưa Đã nhận lại |
| Cung cấp | 005, 008 | Liều cho checklist; liều Trễ, Bỏ lỡ, Từ chối, Mang theo chờ ghi nhận và lần giao thuốc Chờ nhận lại cho checklist và bàn giao |
| Cung cấp | 007 | Yêu cầu tạo/đóng cảnh báo: Bỏ lỡ, phản ứng, từ chối liên tiếp, xung đột dị ứng, chưa đối chiếu, lần dùng PRN "ghi theo báo lại" vượt giới hạn (FR-027); yêu cầu đóng cảnh báo khi bản ghi đồng bộ muộn hoặc "ghi sau mất kết nối" có thời điểm dùng trong cửa sổ (FR-029); thuốc đang dùng |
| Cung cấp | 009 | Nhắc hết hạn đơn, nhắc Trễ, thông báo thuốc gia đình gửi sắp hết/hết hạn dùng, thông báo phiếu đối chiếu, thông báo "người cao tuổi chưa có điều dưỡng phụ trách" và nhắc Trễ của liều chung của tầng (FR-026a), bản ghi thuốc kiểm soát đặc biệt "chờ xem lại" (FR-029) |
| Cung cấp | 010 | Liều và lần dùng PRN nguồn viện Đã dùng (ngoài lần giao mang theo; không gồm liều gia đình gửi, kể cả thuốc mua hộ); lần giao và nhận lại thuốc mang theo nguồn viện; đính chính liên quan |
| Cung cấp | 016 | Dữ liệu cho báo cáo sức khỏe 18.3 theo FR-051: liều (người cao tuổi, tầng, thời điểm dự kiến, trạng thái cuối, người đóng và quy tắc đóng, nhãn "dùng trễ", căn cứ "mang theo", dấu "chờ xem lại"/"ghi sau mất kết nối"); phiếu đối chiếu (người cao tuổi, lý do, trạng thái, hạn, dấu quá hạn) |
| Nhận | 010 | Đề nghị mua hộ thuốc đã Đã mua, để tiếp nhận với nguồn "gia đình gửi" (FR-040, Q-139) |
| Cung cấp | 019 | *(bổ sung, 2026-10-11, Q-337)* Đơn thuốc nguồn "viện cung cấp" Hiệu lực, Tạm dừng, Chờ hiệu lực của người cao tuổi để gắn dòng yêu cầu mua sắm loại "thuốc"; kết quả tiếp nhận từng dòng (Đạt / Không đạt) để hiển thị yêu cầu "Đã nhận" (FR-054) |
| Nhận | 019 | *(bổ sung, 2026-10-11, Q-337)* Yêu cầu mua sắm loại "thuốc" đã ghi đã mua (Chờ đối chiếu, Đã đối chiếu, Lệch): dòng, người cao tuổi, đơn thuốc, thuốc, số lượng, người lập, bộ phận của yêu cầu (FR-054, FR-055) |

- **FR-053**: *(Bổ sung, 2026-10-10, Q-311)* Mức của các thông báo spec này chưa nêu mức (feature 009 FR-043a, FR-043b): **Trung bình** — thuốc gia đình gửi hết hạn dùng, hết thuốc gia đình gửi khi đến liều, cần nhận lại thuốc mang theo; **Nhẹ** — phiếu gửi xác nhận hoặc trả lại, thuốc gửi đã dùng hết, chuyển Chỉ giữ hộ do đơn ngừng, thuốc đang dùng khi tiếp nhận đã đổi, lần tiếp nhận thuốc cung ứng Không đạt (FR-055; bổ sung 2026-10-11, Q-337). *(Nguồn: Q-311, 17.1)* **(Bổ sung 2026-10-18, feature 009 FR-001a)** Thông báo tới người liên hệ chính, người đại diện về thuốc gia đình gửi (sắp hết theo FR-046, hết khi đến liều, hết hạn dùng theo BR-M07-11, cần nhận lại thuốc mang theo) là "về việc của chính người thân", vì người thân là người gửi thuốc và phải gửi thêm hoặc nhận lại; phần "sức khỏe" (tên thuốc, hàm lượng) vẫn chỉ tới người có quyền xem sức khỏe theo bản đồng ý (feature 009 FR-013). Không thông báo nào của spec này cần mã Q-354.

#### I. Tiếp nhận thuốc cung ứng *(bổ sung 2026-10-11, Q-337)*

- **FR-054** *(bỏ 2026-11-28, Q-461: viện không cấp thuốc, lệnh ghi bị chặn 409 `FACILITY_SUPPLY_DISABLED`; dữ liệu cũ giữ để xem)*: Điều dưỡng MUST ghi được lần tiếp nhận thuốc cung ứng gắn một dòng của yêu cầu mua sắm loại "thuốc" đã ghi đã mua (feature 019): thuốc, hàm lượng, dạng, số lượng nhận, hạn dùng, tình trạng, người giao, người nhận, thời điểm; kết quả kiểm tra Đạt hoặc Không đạt; Không đạt MUST có mô tả sai lệch và lý do. Một dòng có thể có nhiều lần tiếp nhận (giao nhiều đợt, giao bù). Lần tiếp nhận là nhóm 3 (sai sót bằng đính chính), MUST NOT tạo tồn kho, MUST NOT là sự kiện tính phí và MUST NOT đổi trạng thái đơn hay liều; đơn nguồn viện MUST NOT bị chặn khi chưa có lần tiếp nhận (BR-M07-14, BR-M07-24). Yêu cầu có lần tiếp nhận Đạt cho mọi dòng được hiển thị "Đã nhận". *(Nguồn: 11.7, BR-M07-24, BR-M11-17, Q-337)*
- **FR-055** *(bỏ 2026-11-28, Q-461)*: Lần tiếp nhận Không đạt MUST yêu cầu feature 009 báo người lập yêu cầu và Phụ trách bộ phận hiện tại của bộ phận của yêu cầu (sửa 2026-10-11, lượt 3: không cố định là người đã ghi đã mua), mức Nhẹ, kèm sai lệch; hệ thống MUST NOT tự lập yêu cầu mới hay tự hủy yêu cầu (Q-307). Việc đổi, trả, giao bù làm theo quy trình của viện và được ghi bằng lần tiếp nhận mới. *(Nguồn: 11.7, Q-337, Q-307)*

**Truy vết use case** *(constitution I; bổ sung 2026-10-01)*: mục B (FR-004 → FR-017) — UC-39, UC-40; mục C và E (FR-018 → FR-023, FR-026 → FR-033) — UC-41; mục D (FR-024 → FR-025a) — UC-42; mục F (FR-034 → FR-039) — UC-43; mục G (FR-040 → FR-046) — UC-44; mục I (FR-054, FR-055) không có UC riêng, gắn UC-94, UC-95 của feature 019 (cung ứng qua yêu cầu mua sắm) và 11.7. Mục A (FR-001 → FR-003) và mục H (FR-047 → FR-052) không có UC riêng: mục A là danh mục của 11.1 (nhóm 1), mục H là ràng buộc của 5.6, 8.9, 19.3 áp lên các use case trên.

### Key Entities *(include if feature involves data)*

- **Thuốc (danh mục)** – nhóm 1: tên, hoạt chất (liên kết danh mục dị nguyên), hàm lượng, dạng, đường dùng mặc định, đơn vị dùng, cửa sổ thời gian riêng, kiểm soát đặc biệt, trạng thái hiệu lực.
- **Đơn thuốc (DON_THUOC)** – nhóm 2: người cao tuổi, thuốc, hoạt chất, liều, đường dùng, loại (định kỳ / PRN), tần suất và mốc giờ hoặc khoảng cách tối thiểu và số lần tối đa mỗi ngày, ngày bắt đầu, ngày kết thúc, nguồn thuốc, người kê, cơ sở kê, ngày kê, ghi chú hướng dẫn, trạng thái (Chờ hiệu lực / Hiệu lực / Tạm dừng / Đã ngừng / Hết hạn), "thay thế cho", vấn đề kiểm tra và lý do xác nhận, dấu "chưa có thuốc".
- **Liều thuốc (LIEU_THUOC)** – nhóm 3 sau khi xác nhận: đơn thuốc, thời điểm dự kiến, cửa sổ, trạng thái, điều dưỡng phụ trách, người xác nhận hoặc Hệ thống, thời điểm dùng, thời điểm ghi và đồng bộ, phản ứng, lý do, nhãn dùng trễ, nhãn "ghi sau mất kết nối" và kết quả xem lại (chấp nhận / cần đính chính, người xem lại, thời điểm) (FR-029), lần giao thuốc mang theo mà liều thuộc về (nếu có, FR-048a), căn cứ (được phân công, Người phụ trách ca, liều chung của tầng, mang theo, ghi theo báo lại), người báo lại, lô thuốc gia đình gửi, các bản đính chính. Duy nhất theo (đơn, thời điểm dự kiến).
- **Lần dùng PRN** – nhóm 3: đơn PRN, thời điểm dùng, liều, lý do, phản ứng, người dùng, lô thuốc gia đình gửi, các bản đính chính.
- **Lần tiếp nhận thuốc cung ứng** *(bổ sung 2026-10-11, Q-337)* – nhóm 3: yêu cầu mua sắm và dòng (feature 019), người cao tuổi, đơn thuốc, thuốc, hàm lượng, dạng, số lượng nhận, hạn dùng, tình trạng, kết quả (Đạt / Không đạt), sai lệch, lý do, người giao, người nhận, thời điểm.
- **Phiếu đối chiếu (PHIEU_DOI_CHIEU)** – nhóm 2 khi Mở/Chờ xác nhận, nhóm 3 khi Đã xác nhận: người cao tuổi, lý do (tiếp nhận / trở về từ bệnh viện / theo yêu cầu chuyên môn kèm lý do, Q-340), trạng thái, hạn, dấu quá hạn, người thực hiện, người xác nhận, các thời điểm; mỗi dòng gồm nguồn (đơn hiện có / đơn ra viện / thuốc đang dùng khi tiếp nhận), quyết định (Tiếp tục / Ngừng / Thay đổi liều / Thêm mới), lý do, đơn được tạo hoặc bị ngừng.
- **Thuốc gia đình gửi (THUOC_GIA_DINH_GUI)** – nhóm 2: người cao tuổi, tên thuốc, hoạt chất, hàm lượng, số lượng lúc tiếp nhận (không theo dõi số lượng còn, Q-393), đơn vị, hạn dùng, bao bì, có toa, người giao, người nhận, trạng thái (Chờ đối chiếu / Được sử dụng / Chỉ giữ hộ / Đã dùng hết / Đã hoàn trả / Đã hủy theo yêu cầu gia đình), đơn được gắn.
- **Lần giao thuốc mang theo** – nhóm 3: trạng thái (Đang mang theo / Chờ nhận lại / Đã nhận lại), người cao tuổi, lượt vắng hoặc chuyến đi, từng đơn và số lượng giao, lô thuốc gia đình gửi, người giao, người nhận, thời điểm; lần nhận lại: số lượng trả lại từng đơn, người nhận lại, thời điểm.
- **Biến động số lượng thuốc gia đình gửi** *(Bỏ theo Q-393)*: không theo dõi số lượng còn; lần "Báo gia đình sắp hết" lưu ở nhật ký (feature 000).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001** *(sửa 2026-10-06, Q-306)*: Với bộ kiểm thử 20 người cao tuổi và 60 đơn định kỳ (nhiều tần suất, có ngày kết thúc, có đổi liều, có vắng mặt) trong 7 ngày giả lập, 100% liều trong lịch thuốc khớp danh sách tính tay (thời điểm, cửa sổ, trạng thái); 0 liều trùng (đơn, thời điểm dự kiến); 0 bản ghi liều được lập sẵn cho ngày tới.
- **SC-002**: 0 đơn Hiệu lực bị thay đổi thuốc, liều, tần suất hay mốc giờ; 100% lần đổi liều tạo đơn thay thế trỏ về đơn cũ và đơn cũ Đã ngừng trong cùng lệnh; 0 liều Đã dùng bị thay đổi do đổi liều hay ngừng đơn.
- **SC-003**: Trong bộ 30 đơn kiểm thử có trùng hoạt chất hoặc xung đột dị ứng (theo danh mục), 100% bị cảnh báo trước khi lưu và 0 đơn được lưu mà không có lý do xác nhận; 0 cảnh báo sai với 30 đơn không có vấn đề.
- **SC-004**: 100% liều hết cửa sổ mà chưa xác nhận chuyển Trễ và điều dưỡng phụ trách nhận nhắc trong vòng 1 phút; mốc 1 phút này, đo từ thời điểm tới mốc theo đồng hồ hệ thống, cũng áp cho mọi chuyển trạng thái tự động khác theo mốc thời gian (Đến giờ, Bỏ lỡ, Hết hạn đơn, phiếu đối chiếu quá hạn, thuốc gia đình gửi hết hạn dùng) và là mục tiêu nghiệm thu (CHK028); 100% liều Trễ quá CFG-M07-02 chuyển Bỏ lỡ kèm cảnh báo mức trung bình; 0 liều Tạm dừng bị tính Bỏ lỡ hay sinh cảnh báo.
- **SC-005** *(sửa 2026-10-06, Q-306)*: 100% lần tiếp nhận và trở về từ bệnh viện có thông báo cần lập phiếu đối chiếu; 0 phiếu do hệ thống tự tạo; 0 liều ở trạng thái Đến giờ của người cao tuổi chưa có phiếu Đã xác nhận; 100% trường hợp chưa có phiếu Đã xác nhận sau CFG-M07-05 có cảnh báo.
- **SC-006**: 0 lần dùng PRN được lưu khi chưa đủ khoảng cách tối thiểu hoặc đã đạt số lần tối đa; 100% lần dùng PRN có lý do.
- **SC-007**: **(Sửa, 2026-10-29, Q-393)** 0 liều được xác nhận Đã dùng từ thuốc gia đình gửi khi đơn không còn lô Được sử dụng chưa hết hạn dùng; 0 lô bị đổi số lượng sau lần tiếp nhận; 100% lần ghi "Báo gia đình sắp hết" tạo đúng một thông báo cho người liên hệ chính và người đại diện.
- **SC-008**: 0 lần xác nhận liều thành công bởi người không phải điều dưỡng có giấy phép còn hiệu lực và được phân công (hoặc giữ nhiệm vụ Người phụ trách ca); 0 lần sửa hay xóa trực tiếp liều đã xác nhận.
- **SC-009**: Điều dưỡng phụ trách 15 người cao tuổi trong một vòng phát thuốc xác nhận một liều Đã dùng trong không quá 10 giây tính từ lúc chạm vào liều tới lúc lưu xong, và thấy toàn bộ liều của vòng trong không quá 3 giây tính từ lúc mở danh sách. Các con số này là mục tiêu nghiệm thu, không phải tham số cấu hình. Mục tiêu 10 giây áp cho liều nguồn viện không thuộc thuốc kiểm soát đặc biệt, ghi trực tuyến; liều nguồn gia đình gửi cần chọn lô, và liều thuốc kiểm soát đặc biệt, không tính vào mục tiêu này (CHK030).
- **SC-010**: Khi người cao tuổi chuyển trạng thái cuối, 100% đơn chưa kết thúc, liều chưa xác nhận và phiếu đối chiếu đang mở của người đó được đóng trong cùng lệnh; 0 liều của người đó xuất hiện trong checklist ca sau.
- **SC-011**: Trong bộ kiểm thử có người cao tuổi không có điều dưỡng được phân công trong ca, 0 liều bị Bỏ lỡ mà không hiển thị cho điều dưỡng nào có ca tại tầng; 100% trường hợp như vậy có thông báo cho Trưởng tầng và Người phụ trách ca trong ca đó (FR-026a).
- **SC-012**: 0 liều thuốc kiểm soát đặc biệt được lưu tạm trên thiết bị để đồng bộ sau; tỷ lệ bản ghi "ghi sau mất kết nối" có kết quả xem lại trước khi bàn giao của ca kế tiếp được xác nhận được theo dõi, mục tiêu 100%; việc xác nhận bàn giao không bị chặn bởi bản ghi chờ xem lại (FR-029; sửa, 2026-10-10, Q-328).
- **SC-013**: 0 lần người thân không có bản đồng ý chia sẻ dữ liệu đang hiệu lực xem được đơn thuốc hoặc phiếu đối chiếu; 100% người thân trong phạm vi FR-049 xem được thuốc gia đình gửi của người cao tuổi (FR-049).
- **SC-014** *(bổ sung, CHK026, CHK027)*: 0 phiếu đối chiếu do Điều dưỡng gửi được xác nhận bởi người không phải Bác sĩ; 0 đơn có cơ sở kê là viện (FR-005, FR-038, Q-461). Với người mới tiếp nhận có phiếu "tiếp nhận" đã xác nhận trước, 100% đơn "chờ tiếp nhận" chuyển Hiệu lực và có liều trong lịch thuốc ngay tại lệnh Hoàn tất tiếp nhận, 0 đơn bị tạm dừng lại (FR-034a).
- **SC-015** *(bổ sung 2026-10-11, Q-337, Q-340)*: 100% lần tiếp nhận thuốc cung ứng gắn đúng một dòng của yêu cầu mua sắm loại "thuốc" đã ghi đã mua; 0 lần tiếp nhận làm đổi trạng thái đơn, liều hay tạo khoản chi phí; 100% lần Không đạt có sai lệch, lý do và thông báo người lập; 0 phiếu đối chiếu "theo yêu cầu chuyên môn" do hệ thống tự lập hoặc làm tạm dừng đơn.

## Assumptions

- Số feature `006` theo bản đồ feature ở mục 4.2 `docs/phan-tich-yeu-cau.md` (UC-39 → UC-44) và trùng số tuần tự kế tiếp.
- Quy tắc dùng chung theo feature 000; mục dị ứng và trạng thái người cao tuổi theo feature 001; quyền, giấy phép và phạm vi theo feature 002; lệnh tiếp nhận, tạm vắng, trở về, kết thúc lưu trú theo feature 004. Spec này không lặp lại các quy tắc đó.
- Q-01 được dùng theo mặc định (cho ghi tạm, đồng bộ sau), với ngoại lệ bắt buộc trực tuyến của 8.6 cho thuốc kiểm soát đặc biệt (FR-029).
- Liều được tính theo đơn vị dùng của thuốc (viên, ml, ống…); số lượng thuốc gia đình gửi ghi theo cùng đơn vị để trừ trực tiếp.
- "Đến giờ" bắt đầu tại đầu cửa sổ, "Trễ" tại cuối cửa sổ; CFG-M07-02 tính từ lúc liều chuyển Trễ. Không cho xác nhận khi liều còn Chưa đến giờ.
- Liều trong khoảng vắng đã biết có trong lịch thuốc ở trạng thái Tạm dừng thay vì không có, để BR-M07-03 ("liều trong thời gian vắng chuyển Tạm dừng") kiểm tra được; liều Tạm dừng mà cửa sổ đã qua được coi là kết thúc (FR-022).
- Trạng thái đơn "Chờ hiệu lực" được thêm cho đơn có ngày bắt đầu trong tương lai và đơn thay thế có hiệu lực trong tương lai; tài liệu nguồn chỉ nêu Hiệu lực → Tạm dừng → Hiệu lực / Đã ngừng / Hết hạn.
- Kiểm tra trùng hoạt chất gồm cả đơn Tạm dừng và Chờ hiệu lực, vì chúng sẽ được dùng lại; kiểm tra dị ứng chỉ tự động với mục dị ứng chọn từ danh mục (feature 001 FR-018a).
- Gia hạn đơn (đổi ngày kết thúc) không thuộc nhóm trường "liều, thuốc, tần suất" bị khóa ở 11.1 nên được làm bằng lệnh riêng thay vì đơn thay thế.
- Danh mục thuốc do Quản lý viện cấu hình (quyền C), vì Permission Matrix không có dòng riêng; cách làm này giống danh mục loại công việc ở feature 005.
- Người nhận thông báo thuốc gia đình gửi sắp hết là người liên hệ chính và người đại diện; thông báo này (và thông báo thuốc gia đình gửi hết hạn dùng) chỉ nêu thuốc gia đình gửi và không đòi bản đồng ý chia sẻ dữ liệu (Clarification 2026-09-26, Q-59).
- Không có thao tác vượt chặn cho giới hạn PRN; trường hợp cần thêm liều phải qua bác sĩ (đơn mới hoặc đơn thay thế).
- Thuốc gây nghiện, hướng thần chỉ được kiểm soát bằng đánh dấu "kiểm soát đặc biệt" (bắt buộc trực tuyến, xem lại khi mất kết nối, FR-029). Spec chưa có người chứng kiến liều, sổ theo dõi hay đếm số lượng còn cho nhóm thuốc này; Q-63 đã chốt không bổ sung kiểm soát riêng và nằm ở 24.4, cần đối chiếu với dược sĩ, tư vấn pháp lý trước khi vận hành (sửa câu, 2026-10-11). Nếu kết quả đối chiếu Q-63 cần các kiểm soát đó, FR-001, FR-021, FR-029 và phạm vi "không quản lý kho" phải xem lại.
- **(Cập nhật 2026-10-01)** Q-01 và Q-63 đã được chốt theo đúng giá trị mặc định (mục 24.2), nên FR-029 và các Edge Cases về ngoại tuyến giữ nguyên; cả hai nằm trong danh sách cần đối chiếu trước khi triển khai (24.4): nếu kết quả đối chiếu khác thì FR-029 và phần ngoại tuyến phải xem lại (CHK040). Q-54 → Q-66 đã có ở mục 24.2; các chỗ còn ghi "đề xuất" trong spec là ghi nhận thời điểm clarify (CHK041).

## Điểm cần báo lại về tài liệu nguồn

*(Câu mở đầu lúc lập spec: "Chưa sửa `docs/`".)* **(2026-09-29, checklist cross-feature CHK026)** Tình trạng hiện tại của từng điểm ghi ở các đoạn có ngày bên dưới; điểm không được nhắc ở đoạn nào vẫn là "còn chờ chủ tài liệu xác nhận" (xem CHK027).

1. **Sơ đồ vòng đời liều 11.2 không có trạng thái Hủy**, trong khi BR-M07-07 nói liều "bị hủy và sinh lại" khi ngừng hoặc đổi liều; spec thêm trạng thái Đã hủy (FR-021). Sơ đồ cũng không có chuyển nào khi người cao tuổi chuyển trạng thái cuối.
2. **Sơ đồ 11.2 chỉ cho Trễ → Đã dùng / Bỏ lỡ**; spec thêm Trễ → Từ chối / Không thực hiện, vì điều dưỡng tới muộn vẫn có thể gặp người cao tuổi từ chối, và thêm Mang theo → Chưa đến giờ / Đến giờ khi trở về trước cuối cửa sổ. Sơ đồ cũng không có chuyển ra khỏi Tạm dừng khi cửa sổ đã qua; spec coi đó là kết thúc (FR-022).
3. **Vòng đời đơn thuốc 11.1** không nêu ai được Tạm dừng / Tiếp tục đơn thủ công, không có trạng thái cho đơn có ngày bắt đầu trong tương lai; spec thêm Chờ hiệu lực và lệnh Tạm dừng / Tiếp tục / Gia hạn (FR-011, FR-015).
4. **Người ghi nhận liều Mang theo** (BR-M04-16 "giao cho người đi cùng") mâu thuẫn với Permission Matrix 4.4, nơi chỉ Điều dưỡng có quyền "T" ở dòng "Phát thuốc, thuốc khi cần"; Tạm vắng có mang thuốc thì người đi cùng là người thân, không phải người dùng hệ thống. Đã chốt khi clarify (FR-027): chỉ Điều dưỡng ghi; không có điều dưỡng đi cùng thì ghi sau khi trở về theo báo lại. Cần sửa BR-M04-16 ("giao cho người đi cùng ghi nhận" → người đi cùng không phải điều dưỡng thì báo lại, điều dưỡng ghi nhận) và thêm Q-54 vào mục 24.2; việc lưu lần dùng PRN "ghi theo báo lại" dù vượt giới hạn là bổ sung cho BR-M07-04.
5. **Vòng đời thuốc gia đình gửi 11.4** không có trạng thái khi thuốc được dùng hết, không có chuyển từ Được sử dụng về Chỉ giữ hộ (đơn ngừng, hết hạn dùng) và không nói có hoàn trả thẳng từ Được sử dụng không; spec thêm Đã dùng hết, lệnh Ngừng sử dụng và chỉ cho hoàn trả từ Chờ đối chiếu / Chỉ giữ hộ (FR-041).
6. **Thuốc gia đình gửi xuất hiện ở hai nơi**: 16.1 (đồ gửi, Hành chính có quyền "T" ở dòng "Đồ gửi") và 11.4 / UC-44 (Điều dưỡng). Spec giao việc tiếp nhận cho Điều dưỡng vì Hành chính không được xem thông tin thuốc (19.3); cần ghi rõ ở 16.1 rằng thuốc gia đình gửi không đi qua quy trình đồ gửi của Hành chính.
7. **Permission Matrix không có dòng cho danh mục thuốc**; spec giao Quản lý viện (C) (FR-002).
8. **Người xác nhận phiếu đối chiếu** (11.5 chỉ nêu "người thực hiện, người xác nhận") chưa rõ vai trò và có tách người không. Đã chốt khi clarify (FR-038): Bác sĩ hoặc Điều dưỡng, quy tắc hai người, không tự xác nhận; dòng tạo đơn nội bộ cần Bác sĩ có quyền kê đơn. Cần ghi vào 11.5 và thêm Q-55 vào mục 24.2. *(Sửa theo Q-461: không áp quy tắc hai người, không còn đơn nội bộ.)*
9. **"Số lần tối đa mỗi ngày" của PRN** (11.1, BR-M07-04) chưa rõ là ngày dương lịch hay 24 giờ trượt. Đã chốt khi clarify (FR-025): 24 giờ trượt. Cần sửa BR-M07-04 ("số lần tối đa trong 24 giờ") và thêm Q-56 vào mục 24.2.
10. **Trưởng tầng có "X" ở dòng "Phát thuốc" nhưng "—" ở dòng "Đơn thuốc"**, trong khi 13.3 nói trưởng tầng "theo dõi thuốc"; spec cho trưởng tầng xem liều, không xem đơn (FR-049). Theo feature 000, trưởng tầng được đính chính bản ghi gắn tầng; spec thu hẹp: chỉ điều dưỡng có giấy phép đính chính liều (FR-030).
11. **Lệnh Cho tạm vắng (feature 004) chưa có thông tin "có mang thuốc"**, là đầu vào để chọn Tạm dừng hay Mang theo (BR-M07-03, FR-048); cần bổ sung vào 6.7 và feature 004.
12. **Các bổ sung khác của spec không có trong tài liệu nguồn**, cần chủ tài liệu xác nhận: chặn nhập đơn/đổi liều ngoài phiếu khi đang có phiếu đối chiếu mở (FR-037); phiếu đối chiếu bị hủy khi người cao tuổi chuyển viện lại (FR-035); cách tính số ngày dùng còn lại và chỉ thông báo một lần mỗi lần vượt ngưỡng (FR-046); đề xuất lô hạn dùng sớm nhất (FR-044); lệnh Kiểm kê điều chỉnh (FR-045); cách đếm "từ chối liên tiếp" qua các đơn cùng thuốc và bỏ qua liều Tạm dừng / Đã hủy (FR-032).
13. **Lập phiếu đối chiếu trước khi Hoàn tất tiếp nhận** (đã chốt khi clarify, FR-034a): BR-M07-09 nói phiếu được tạo "khi tiếp nhận" và mọi đơn cũ chuyển Tạm dừng; spec cho lập, xác nhận phiếu "tiếp nhận" khi hồ sơ còn Đang tiếp nhận, đơn "chờ tiếp nhận" có hiệu lực tại lệnh Hoàn tất tiếp nhận, hạn CFG-M07-05 tính từ lệnh đó. Cần ghi vào 11.5, BR-M07-09, dòng "Đang tiếp nhận → Đang lưu trú" của 5.6 (tác động "sinh lịch thuốc"), và thêm Q-57 vào mục 24.2.
14. **Giao và nhận lại thuốc mang theo** (đã chốt khi clarify, FR-048a): BR-M07-11 trừ số lượng "theo mỗi liều đã dùng" và BR-M07-14 tạo chi phí khi liều "được xác nhận Đã dùng"; spec đổi thời điểm trừ và tính phí sang lúc giao thuốc mang theo, cộng lại / giảm chi phí khi nhận lại. Cần ghi ngoại lệ này vào BR-M07-11, BR-M07-14, dòng "Liều thuốc nguồn viện xác nhận Đã dùng" của bảng 15.2, mục 8.9 ("kiểm tra thuốc cần mang"), và thêm Q-58 vào mục 24.2.
15. **Quyền xem của người thân với phiếu đối chiếu** (đã chốt khi clarify, FR-049): dòng "Đối chiếu thuốc, thuốc gia đình gửi" của 4.4 cho người thân "X" không kèm chú thích ¹, trong khi DBR-03 chỉ cho người thân xem sức khỏe khi có bản đồng ý. Spec giữ thuốc gia đình gửi không cần bản đồng ý, còn phiếu đối chiếu cần bản đồng ý. Cần tách dòng này trong 4.4 (hoặc thêm chú thích ¹ cho phần "Đối chiếu thuốc") và thêm Q-59 vào mục 24.2.
16. **Các quyết định clarify lượt 2 (2026-09-26)** cần phản ánh vào tài liệu nguồn và thêm vào mục 24.2: Q-60 liều Mang theo trở về sớm thôi thuộc lần giao và vòng đời lần giao thuốc mang theo (FR-021, FR-048a; bổ sung cho 8.9, BR-M07-11, BR-M07-14); Q-61 "liều chung của tầng" khi người cao tuổi không có điều dưỡng phụ trách (FR-026a; bổ sung cho 11.3, 13.4); Q-62 thuốc kiểm soát đặc biệt khi mất kết nối được ghi ngay khi có mạng, luôn chờ xem lại (FR-029; bổ sung cho 8.6 và Q-01). Ngoài ra bảng trạng thái liều FR-021 đã được sửa để trở về từ bệnh viện không khôi phục liều (khớp BR-M07-09).
17. **Kiểm soát pháp lý cho thuốc gây nghiện, hướng thần** chưa có trong tài liệu nguồn (8.6 chỉ nêu "xác nhận liều thuốc có kiểm soát đặc biệt" bắt buộc trực tuyến). Đề xuất thêm Q-63 vào mục 24.1 (quyết định còn mở): có cần người chứng kiến liều, sổ theo dõi, đếm số lượng còn cho nhóm thuốc này không; mặc định đề xuất: không bổ sung kiểm soát ngoài bắt buộc trực tuyến và xem lại khi mất kết nối (FR-029); người quyết định: Quản lý viện và tư vấn pháp lý; feature ảnh hưởng: 006.
18. **Các quyết định sau checklist business-rules lượt 2 (2026-09-26)** cần phản ánh vào tài liệu nguồn và thêm vào mục 24.2: Q-64 lần giao thuốc mang theo chưa nhận lại chặn Kết thúc lưu trú và vào danh sách việc sau qua đời (cần bổ sung vào 6.8, dòng "→ Kết thúc lưu trú" của 5.6 và feature 004 FR-063, FR-071); Q-65 thuốc đã giao chỉ được dùng lại sau khi ghi Nhận lại (8.9); Q-66 người xem lại bản ghi thuốc kiểm soát đặc biệt ghi sau mất kết nối là Điều dưỡng khác người ghi, Trưởng tầng chỉ được thông báo (8.6, Q-01).

**(2026-09-27)** Các quyết định Q-54 → Q-62, Q-64 → Q-66 của spec này đã được phản ánh vào `docs/business/nghiep-vu.md` (11.2 → 11.5) và nằm ở mục 24.2; Q-63 được ghi vào 24.1 (quyết định còn mở). **(Cập nhật, 2026-10-01)** Q-63 đã chốt theo mặc định (không bổ sung kiểm soát riêng) và chuyển sang 24.2; cần dược sĩ, tư vấn pháp lý đối chiếu trước khi triển khai (24.4). Spec không đổi.

**(2026-09-28, checklist cross-feature CHK015 → CHK017, CHK022, CHK023, CHK025)** Đã phản ánh vào `docs/business/nghiep-vu.md`: điểm 1, 2 (bảng bổ sung vòng đời liều ở 11.2, có Đã hủy); điểm 3 (bảng vòng đời đơn thuốc và lệnh Gia hạn ở 11.1); điểm 5 (bảng vòng đời thuốc gia đình gửi ở 11.4, có Đã dùng hết); điểm 9 (BR-M07-04 làm rõ 24 giờ trượt); điểm 11 (6.7 ghi "có mang thuốc hay không"); điểm 14 (BR-M07-11, BR-M07-14 nêu ngoại lệ lần giao thuốc mang theo).
**(2026-09-30)** 19. **Rà soát vận hành (B2.3)** – thuốc gia đình gửi thêm mốc nhắc lần hai CFG-M07-07, báo thêm Điều dưỡng phụ trách (Q-247). *(Đã xử lý 2026-09-30: BR-M07-11, 17, Phụ lục 25 CFG-M07-07, Q-247 ở 24.2, BF-07 bước 2a; FR-046.)*

**(2026-10-01)** 20. **Checklist cross-feature CHK083** – rơi qua cả hai mốc cùng lúc thì chỉ gửi thông báo của mốc CFG-M07-07; lần tiếp nhận đầu đã dưới mốc cũng tính là vượt mốc (Q-264, làm rõ Q-247). *(Đã xử lý 2026-10-01: BR-M07-11, Q-264 ở 24.2; FR-046.)*

**(2026-10-01)** 21. **Checklist cross-feature CHK080, CHK084** – khóa sự kiện của hai mốc nhắc và người nhận thay khi chưa có Điều dưỡng phụ trách. *(Không đổi tài liệu nguồn; FR-046.)*

**(2026-10-01)** 22. **Đánh giá checklist business-rules** – 59 mục được đối chiếu; phần lớn đã được clarify lượt 2 và các lượt đồng bộ đáp ứng. Một điểm lệch chưa từng báo: spec xếp phiếu đối chiếu vào nhóm 2 khi Mở, Chờ xác nhận và nhóm 3 khi Đã xác nhận, còn mô tả thực thể PHIEU_DOI_CHIEU ở tài liệu nguồn xếp nhóm 3 (CHK025); cần sửa mô tả thực thể. Tám điểm là đề xuất mới chưa có trong tài liệu nguồn, cần ghi vào 11.1 → 11.5 khi rà lại nguồn: (a) hủy thay đổi liều bằng cách ngừng đơn thay thế còn Chờ hiệu lực (FR-016); (b) nội dung bắt buộc của "căn cứ từ cơ sở kê" (FR-013); (c) đính chính phiếu đối chiếu theo quy tắc hai người (FR-039); (d) một lô gắn nhiều đơn cùng thuốc, cách tính lượng dùng mỗi ngày với tần suất không đều (FR-043, FR-046); (e) hoàn trả, hủy phải bằng số lượng còn của lô (FR-045); (f) cảnh báo "nghi dùng trùng liều" khi hai bản ghi ngoại tuyến cùng là Đã dùng (FR-029; cần đồng bộ loại cảnh báo sang spec 007); (g) báo Trưởng tầng, Quản lý viện khi tầng không có điều dưỡng trong ca (FR-026a); (h) nhiều lần giao thuốc mang theo cho một lượt vắng, cập nhật phiếu lập trước khi hồ sơ sức khỏe ban đầu đổi (FR-048a, FR-034a). Ngoài phạm vi được ghi rõ thêm: không kiểm tra tương tác thuốc – thuốc và liều tối đa. *(Đã xử lý 2026-10-01: Q-277 ở 24.2, các quy tắc mang mã BR-M07-15 → BR-M07-23; cuối mục 11.5, gồm nhóm dữ liệu của phiếu đối chiếu; đã đồng bộ loại cảnh báo "nghi dùng trùng liều" sang spec 007 FR-026.)*

**(2026-10-05) Thay đổi do chủ dự án chốt Q-280 → Q-286.** *(Đã xử lý 2026-10-06: spec đã sửa theo các quyết định dưới đây, xem mục "Cập nhật 2026-10-06" ở Clarifications)*

- **Q-282** – bỏ vai trò Nhân viên vệ sinh và nghiệp vụ vệ sinh (7.5, BR-M03-08, 11, 12, 14, UC-71 → 73); giường kết thúc phân bổ chuyển "Chờ sẵn sàng", Trưởng tầng hoặc Người phụ trách ca "Xác nhận giường sẵn sàng" (nghi nhiễm thì bắt buộc xác nhận đã khử khuẩn) (BR-M03-09, 10, UC-74); nhân viên không dùng hệ thống chỉ có hồ sơ nhân viên. Ảnh hưởng: FR-049 (danh sách vai trò).
- **Q-283** – gộp Dinh dưỡng viên vào Bác sĩ; bản gán chế độ ăn do Bác sĩ lập nên không còn bước duyệt riêng (BR-M08-03); cột DDV của Phụ lục 27 gộp vào cột BS. Ảnh hưởng: FR-049 (danh sách vai trò).

**(2026-10-06) Cập nhật căn cứ pháp lý (rà bảng 24.4).** Chỉ đổi trích dẫn, không đổi quy tắc; nội dung cần tư vấn pháp lý xác nhận ở 24.4.

- **Q-63** – Thông tư 20/2017/TT-BYT đã được sửa đổi bởi Thông tư 27/2024/TT-BYT (hiệu lực 30/01/2025); Luật Dược sửa đổi số 44/2024/QH15. Thông tư 27/2024 yêu cầu sổ nhập, xuất, tồn và biên bản nhận lại thuốc gây nghiện, hướng thần, khác với Q-63 (không đếm số lượng còn, không người chứng kiến). 24.4 đã đổi trích dẫn. Cần dược sĩ, tư vấn pháp lý xác nhận viện có thuộc diện áp dụng không; nếu có, phải mở Q mới và bổ sung yêu cầu ở spec này. **(Q-304)** Trong phạm vi đồ án, Q-63 được chấp nhận là giả định có rủi ro pháp lý; spec giữ nguyên yêu cầu hiện tại. Văn bản liên quan ghi ở Phụ lục 29.

**(2026-10-06) Thay đổi do chủ dự án chốt Q-306 (hệ thống không tự sinh dữ liệu, công việc).** *(Đã xử lý 2026-10-06: spec đã viết lại, xem mục "Cập nhật 2026-10-06, lượt 4" ở Clarifications.)*

- **Q-306** – Lịch thuốc tính từ đơn Hiệu lực, không lập sẵn bản ghi liều; Điều dưỡng ghi nhận từng liều; Trễ, Bỏ lỡ và cảnh báo giữ nguyên (11.2, BR-M07-01, 07; bỏ CFG-M07-03). Phiếu đối chiếu do Bác sĩ hoặc Điều dưỡng lập từ danh sách thuốc gợi ý (BR-M07-09). Liều thuốc viện Đã dùng và lần giao mang theo là sự kiện tính phí, không tự tạo chi phí nháp (BR-M07-14, 11.3, Q-58 sửa). Nguyên tắc chung: mọi bản ghi do actor lập bằng lệnh; hệ thống chỉ gợi ý từ dữ liệu đã có, tự chuyển trạng thái theo thời gian, cảnh báo, leo thang, nhắc, kiểm tra và thực hiện tác động kèm theo lệnh (1.3, 24.2). FR cần rà (dò theo từ khóa, chưa đối chiếu từng FR): FR-010, FR-016, FR-018, FR-022, FR-025a, FR-033, FR-034a, FR-040, FR-048a.

**(2026-10-06) Thay đổi do chủ dự án chốt Q-307 (bỏ gợi ý, đề xuất, yêu cầu và sự cố do hệ thống tự tạo).** *(Đã xử lý 2026-10-06: spec đã viết lại, xem mục "Cập nhật 2026-10-06, lượt 4" ở Clarifications.)*

- **Q-307** – Phiếu đối chiếu thuốc do Bác sĩ hoặc Điều dưỡng tự lập, không có danh sách thuốc gợi ý (BR-M07-09); phiếu còn Mở không tự thêm dòng khi thuốc đang dùng thay đổi, chỉ báo người thực hiện (BR-M07-22). Giữ: cảnh báo do hệ thống tạo và leo thang, nhắc, thông báo; bản ghi kèm lệnh của actor; số liệu tính để hiển thị (24.2).

**(2026-10-10) Plan 006, điểm báo lại 1 → 8.** *(Đã xử lý 2026-10-10: Q-311, Q-312, Q-327 → Q-329; sửa FR-029, FR-034a, FR-046, Edge Cases, SC-012; thêm FR-053. Điểm 9 (Thông tư 27/2024/TT-BYT) vẫn chờ tư vấn pháp lý ở 24.4.)*

**(2026-10-11) Đối chiếu tài liệu gốc DOCX và rà soát bổ sung (báo cáo audit 2026-10-11, không lưu trong kho mã).** *(Đã xử lý 2026-10-11: Q-337 → Q-345; sửa Phạm vi, User Story 4 kịch bản 11, FR-034b, bảng FR-035, bảng nhóm dữ liệu, FR-052, FR-053, mục I (FR-054, FR-055), truy vết use case, Key Entities, SC-015, Assumptions; xem mục "Cập nhật 2026-10-11" ở Clarifications.)*

**(2026-10-11, lượt 2) Mục I chưa có kịch bản Given/When/Then cho BR-M07-24.** *(Đã xử lý 2026-10-11: thêm User Story 9 từ FR-054, FR-055 theo cho phép của chủ dự án; xem mục "Cập nhật 2026-10-11, lượt 2" ở Clarifications.)*

**(2026-10-11, lượt 3) FR-055 thu hẹp người nhận thành "Phụ trách bộ phận đã ghi đã mua", khác 11.7 ("Phụ trách bộ phận").** *(Đã xử lý 2026-10-11: đồng bộ theo 11.7 và quyết định của chủ dự án, báo Phụ trách bộ phận hiện tại của bộ phận của yêu cầu; xem mục "Cập nhật 2026-10-11, lượt 3" ở Clarifications.)*

**(2026-10-18) Đồng bộ feature 009 FR-001a (đối tượng thông tin).** *(Đã xử lý 2026-10-18: Clarifications "Cập nhật 2026-10-18", FR-053.)* Cách xếp thông báo thuốc gia đình gửi đã được chốt ở Q-362. Plan, tasks đã khai (2026-10-18).
