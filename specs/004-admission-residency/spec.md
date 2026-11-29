# Feature Specification: Tiếp nhận và lưu trú

**Feature Branch**: `004-admission-residency`

**Created**: 2026-09-25

**Status**: Draft

**Input**: User description: "Quản lý luồng tiếp nhận và lưu trú theo docs/business/nghiep-vu.md Module 02 (mục 6): đăng ký tiếp nhận; danh sách chờ với điểm ưu tiên tự tính và đề xuất người phù hợp khi có giường trống; hợp đồng khóa sau khi có hiệu lực, thay đổi qua yêu cầu thay đổi thành phụ lục có ngày hiệu lực; đặt cọc chỉ ghi nhận trạng thái; tạm vắng với bảng chính sách phí và giữ giường cấu hình được; kết thúc lưu trú và qua đời với danh sách điều kiện bắt buộc."

## Clarifications

### Session 2026-09-25

- Q: Khi kết thúc lưu trú, chi phí kỳ cuối phải được chốt trước khi thực hiện lệnh "Kết thúc lưu trú", hay chính lệnh đó tự chốt? → A: Hai bước — lập hồ sơ kết thúc với ngày dự kiến thì hệ thống dừng sinh chi phí từ ngày đó và tạo nháp kỳ cuối; hành chính kiểm tra, quản lý duyệt và chốt; chỉ sau đó mới thực hiện được lệnh Kết thúc lưu trú; đổi ngày kết thúc thì kỳ cuối được tính lại (đề xuất Q-21).
- Q: Khi hợp đồng đã qua ngày kết thúc nhưng người cao tuổi vẫn ở viện và chưa có quyết định gia hạn hay kết thúc lưu trú, hợp đồng ở trạng thái nào và phí tính theo căn cứ nào? → A: Hợp đồng vẫn Hiệu lực, gắn dấu "quá hạn hợp đồng", phí tính theo điều khoản cũ; hành chính được nhắc hằng ngày, quá CFG-M02-10 (đề xuất, mặc định 7 ngày) thì báo Quản lý viện; dấu gỡ khi có phụ lục gia hạn hoặc kết thúc lưu trú (đề xuất Q-20).
- Q: Nếu ngày bắt đầu hợp đồng khác ngày người cao tuổi thực sự vào ở ("Hoàn tất tiếp nhận"), phí lưu trú bắt đầu tính từ ngày nào? → A: Nội trú tính từ ngày bắt đầu hợp đồng kể cả khi vào muộn; "Hoàn tất tiếp nhận" không được sớm hơn ngày bắt đầu hợp đồng (vào sớm thì phải có phụ lục đổi ngày); bán trú tính theo buổi có lịch từ ngày bắt đầu (đề xuất Q-22).
- Q: Khi hành chính soạn hợp đồng có giá riêng hoặc chính sách phí vắng khác bảng chuẩn của cơ sở, có cần Quản lý viện duyệt trước khi gửi gia đình ký không? → A: Chỉ hợp đồng có điều khoản khác chuẩn (giá khác phiên bản đơn giá hiện hành, dòng ghi đè chính sách vắng hoặc giữ giường) mới cần Quản lý viện duyệt trước khi "Gửi ký"; hợp đồng khớp chuẩn gửi ký trực tiếp (đề xuất Q-23).
- Q: Khi người cao tuổi đang tạm vắng rồi phải nhập viện, số ngày vắng dùng để tra bảng phí được đếm lại từ ngày 1 hay đếm tiếp từ ngày đầu tiên rời viện? → A: Đếm lại từ ngày 1 theo dòng "Bệnh viện" kể từ lúc nhập viện; lượt vắng trước đóng, lượt vắng loại Bệnh viện mở; giường giữ liên tục (đề xuất Q-24).
- Q: Khi viện tạo bảng giá mới, giá trong các hợp đồng đang có hiệu lực có tự động đổi theo không, hay giữ nguyên giá lúc ký cho tới khi có phụ lục? → A: Giữ nguyên — hợp đồng ghi lại đơn giá của mọi khoản phí và dịch vụ trong hợp đồng khi ký; bảng giá mới chỉ áp cho hợp đồng ký sau; tăng giá cho hợp đồng đang hiệu lực phải qua yêu cầu thay đổi thành phụ lục; dịch vụ phát sinh ngoài hợp đồng tính theo bảng giá hiệu lực tại ngày phát sinh (đề xuất Q-25).
- Q: Khi đã qua ngày kết thúc dự kiến mà lệnh "Kết thúc lưu trú" chưa thực hiện được và người cao tuổi vẫn ở viện, hệ thống xử lý chi phí và ngày kết thúc thế nào? → A: Từ ngày liền sau ngày kết thúc dự kiến, hồ sơ kết thúc mang dấu "quá ngày dự kiến"; hệ thống sinh bù và tiếp tục sinh chi phí hằng ngày; điều kiện "chi phí đã chốt" về Chưa đạt; hành chính được nhắc hằng ngày đặt ngày kết thúc mới; có ngày mới thì kỳ cuối tính lại theo FR-066 (đề xuất Q-26).
- Q: Nếu người cao tuổi bị Hủy tiếp nhận sau ngày bắt đầu hợp đồng (đã có vài ngày tính phí "chưa vào ở"), phí của những ngày đó được giữ lại hay hủy bỏ? → A: Giữ phí từ ngày bắt đầu hợp đồng tới hết ngày Hủy tiếp nhận; hợp đồng Chấm dứt, phí dừng sau ngày hủy; miễn giảm chỉ qua khoản điều chỉnh có duyệt (đề xuất Q-27).
- Q: Với hợp đồng nội trú, có bắt buộc người cao tuổi phải có giường được phân bổ (kể cả phân bổ trước cho ngày vào) bắt đầu không muộn hơn ngày bắt đầu hợp đồng không? → A: Có — chặn "Ghi nhận đã ký" nếu chưa có phân bổ giường (đang hiệu lực hoặc tương lai) bắt đầu không muộn hơn ngày bắt đầu hợp đồng; nếu phân bổ đó bị hủy khi hợp đồng đã Hiệu lực thì cảnh báo và nhắc hành chính phân bổ lại (đề xuất Q-28).
- Q: Khi hồ sơ chờ chuyển Từ chối hoặc Hủy chờ (gia đình không còn muốn vào viện), hồ sơ người cao tuổi đang ở trạng thái Đang tiếp nhận và lượt đăng ký được xử lý thế nào? → A: Trong cùng một lần: lượt đăng ký chuyển Đã hủy và người cao tuổi được Hủy tiếp nhận với cùng lý do; hợp đồng Nháp/Chờ ký chuyển Đã hủy, phân bổ tương lai và giữ chỗ giường bị hủy (đề xuất Q-29).

### Cập nhật 2026-09-26 (đồng bộ với spec 009)

Spec 009 đã chốt khi clarify: chỉ thông báo mức Khẩn cấp được gửi người thân trong giờ yên tĩnh (Q-97), và mọi thông báo phải được module nguồn nêu mức (Q-108, spec 009 FR-043a). Thông báo người liên hệ chính khi ghi nhận qua đời được nêu là mức Khẩn cấp (User Story 8 kịch bản 1, FR-070). Thông báo đề xuất hồ sơ chờ cho Hành chính (FR-013) và nhắc danh sách việc sau qua đời (CFG-M02-09) chưa được nêu mức; spec 009 tạm gửi ở mức Nhẹ kèm dấu "thiếu mức" (spec 009 Điểm báo lại 14). Ngoại lệ "thông báo liên quan tới danh sách việc sau qua đời" của FR-073 khớp với spec 009 FR-015.

### Cập nhật 2026-09-26 (bổ sung nghiệp vụ vệ sinh vào tài liệu nguồn)

Tài liệu nguồn thêm trạng thái giường Chờ vệ sinh (7.2) và BR-M03-09, sửa BR-M03-06: giường vừa kết thúc một phân bổ (kết thúc lưu trú, qua đời, tạm vắng không giữ giường, giải phóng khi vắng, chuyển giường) chuyển Chờ vệ sinh, chỉ về Trống khi vệ sinh trả giường Hoàn thành; giường giữ tạm cho hồ sơ chờ hết hạn hoặc bị hủy giữ vẫn về thẳng Trống. Spec cập nhật: Phạm vi, User Story 2 kịch bản 10, FR-012, FR-054, FR-070.

### Cập nhật 2026-09-26 (đồng bộ với spec 012)

Spec 012 đã chốt khi clarify: quy trình đón do người có quyền lệnh nguồn thực hiện (Q-121) — Hành chính, Trưởng tầng với Cho tạm vắng; Hành chính với Kết thúc lưu trú — khớp FR-049 của spec này. Người đón của lượt vắng MUST có bản ghi đón hợp lệ của feature 012: thuộc danh sách được phép đón hoặc có ngoại lệ đón Hiệu lực (BR-M10-03, feature 012 FR-024, FR-026); FR-048 được sửa cho khớp.

### Cập nhật 2026-09-27 (đồng bộ với spec 010)

Spec 010 đã chốt các quyết định Q-131 → Q-141, và tài liệu nguồn đã được cập nhật theo. Spec này được sửa như sau:
- **FR-034:** danh mục có thêm thuốc nguồn viện, phí "buổi bán trú" cho buổi phát sinh, phí "người thân ở lại", suất ăn ngoài hợp đồng.
- **FR-035:** thêm phiên bản đơn giá hiệu lực lùi cho khoảng chưa có phiên bản nào (Q-135); User Story 9 có kịch bản 6.
- **FR-052:** cung cấp dữ liệu cho mọi ngày lưu trú, không chỉ ngày vắng; spec 010 tự lập "ngày lưu trú" (feature 010 FR-005a).
- **FR-060a (mới):** khai báo ngày khu bán trú nghỉ (Q-140).
- **FR-063 (a), FR-066, FR-066a:** điều kiện chi phí lấy theo feature 010 FR-034a (Q-134).
- **FR-070:** ngày qua đời vẫn tính phí lưu trú trọn ngày (Q-141).

### Cập nhật 2026-09-27 (đồng bộ với spec 011)

Spec 011 và tài liệu nguồn (BR-M08-01, Q-144) đã chốt: người Tạm vắng có thời điểm dự kiến trở lại không muộn hơn giờ bữa được tính suất sẵn; tới giờ bữa chưa trở về thì phát sinh "−1" chỉ để ghi nhận. Spec này cung cấp cho feature 011 lượt vắng, thời điểm dự kiến trở lại (bắt buộc với Tạm vắng) và mọi lần đổi thời điểm đó (FR-048), cùng ngày khu bán trú nghỉ (FR-060a). Danh mục có đơn giá "suất ăn ngoài hợp đồng" (FR-034) được feature 010 dùng cho suất ăn người thân do feature 011 ghi.

### Cập nhật 2026-09-27 (đồng bộ với spec 013)

Spec 013 và tài liệu nguồn (BR-M12-03, 5.6, 6.8, Q-148, Q-152) đã chốt:
- Điều kiện (b) của FR-063 là "không còn đồ gửi ở Đang giữ, Đang được người cao tuổi sử dụng hoặc **Hư hỏng**", do feature 013 FR-025 cung cấp kèm danh sách đồ làm căn cứ. Đồ **Thất lạc** không làm (b) Chưa đạt; sự cố của nó vẫn chặn qua điều kiện (d) cho tới khi đóng hoặc có ngoại lệ. Căn cứ của (b) liệt kê riêng đồ Thất lạc có sự cố mở với ghi chú "chặn qua điều kiện (d)".
- Mục "xử lý đồ gửi" của danh sách việc sau qua đời (FR-071) Hoàn thành khi mọi đồ ở Đã trả, Thất lạc hoặc Đã xử lý (trạng thái cuối mới, sau đề nghị "Xử lý đồ không người nhận" được duyệt); Không áp dụng khi không còn đồ chưa trả lúc qua đời (feature 013 FR-026).
- Đồ Thất lạc được tìm thấy sau khi hồ sơ lưu trú "Đã đóng" (FR-072) không làm mở lại mục hay hồ sơ; feature 013 tự theo dõi và nhắc (feature 013 FR-026a). Spec này không cần nhận sự kiện đó.
- Người đại diện xem trên cổng các đồ gửi cần nhận (FR-068) theo quy tắc hiển thị đồ gửi của feature 013 FR-030.

### Cập nhật 2026-09-28 (đồng bộ với spec 006, rà chéo)

Spec 006 và tài liệu nguồn (11.3, BR-M07-03, Q-58, Q-64) đã chốt nhưng spec này chưa phản ánh:
- Lượt vắng Tạm vắng ghi "có mang thuốc hay không" (FR-048); feature 006 dùng trường này để chuyển liều sang Mang theo hay Tạm dừng.
- Lần giao thuốc mang theo chưa Đã nhận lại chặn Kết thúc lưu trú như thuốc gia đình gửi (FR-063 (c), ngoại lệ theo FR-064) và là một mục của danh sách việc sau qua đời (FR-071).

### Cập nhật 2026-09-28 (đồng bộ với spec 017, góp ý nghiệp vụ Q-211, Q-212, Q-222)

Tài liệu nguồn (6.5, 6.8, 15.9, Q-211, Q-212, Q-222) và spec 017 (Clarification 2026-09-28: mở sổ khi hợp đồng Chờ ký) đã chốt, spec này được sửa theo checklist consistency của spec 017 (CHK009 → CHK013):
- Đặt cọc không còn lệnh "Xác nhận đặt cọc" của Hành chính. Kế toán ghi thu cọc ở feature 017; trạng thái đặt cọc là dẫn xuất do feature 017 cung cấp, bắt đầu từ khi hợp đồng Chờ ký (FR-030 → FR-033, User Story 4, bảng phân nhóm dữ liệu, Key Entities).
- Sửa sai tiền cọc bằng giao dịch điều chỉnh có duyệt của feature 017, không bằng đính chính (sửa 2026-10-22, Q-385).
- Thêm điều kiện (h) "số dư và tiền cọc đã quyết toán" vào danh sách điều kiện kết thúc (FR-063 → FR-065) và mục tương ứng trong danh sách việc sau qua đời (FR-071).
- Thêm FR-033a: các sự kiện hợp đồng gửi feature 017.

### Cập nhật 2026-09-29 (đồng bộ với spec 003, 018, 019; checklist cross-feature CHK041, CHK050)

Tài liệu nguồn (6.10, BR-M02-11, 14, BR-M03-06, 7.2, Q-215, Q-235) đã chốt, spec này được sửa:
- FR-012: giường Trống mang dấu "chờ chuyển người" (feature 019, Q-235) không kích hoạt đề xuất hồ sơ chờ; khi dấu được gỡ mà giường đang Trống thì đề xuất được kích hoạt.
- Thêm FR-033b: các sự kiện gửi feature 018 (khai báo tạm trú), gồm phụ lục gia hạn được áp dụng.

### Session 2026-10-01 (đánh giá checklist business-rules)

Các điểm dưới đây do nhóm phân tích quyết định khi đánh giá checklist business-rules; không đổi quy tắc ở tài liệu nguồn, trừ các đề xuất nêu ở mục "Điểm cần báo lại".

- Q: Giường của người vắng bị giải phóng, hoặc tạm vắng không giữ giường, chuyển sang trạng thái nào? → A: Chờ vệ sinh (BR-M03-09, feature 003 FR-011a). User Story 6 kịch bản 5, 7 và FR-056 còn ghi "Trống" nên được sửa cho khớp FR-054.
- Q: Trường nào của lượt đăng ký và hồ sơ chờ sửa được? → A: Lượt đăng ký sửa bằng lệnh "Cập nhật lượt đăng ký" kèm lý do khi Đang xử lý hoặc Đang chờ; ngày đăng ký không sửa sau khi đã có hồ sơ chờ. Hồ sơ chờ chỉ đổi tình huống đặc biệt bằng lệnh "Cập nhật tình huống đặc biệt" kèm lý do (CHK004, CHK027).
- Q: Đổi lịch đến của người bán trú có là thay đổi lưu trú không? → A: Có, loại "đổi lịch đến (bán trú)" (CHK005).
- Q: Hoạt động bên ngoài có tính là vắng mặt để tra phí vắng không? → A: Không; không mở lượt vắng, phí 100% (CHK007).
- Q: Dòng chính sách "Quản lý quyết định" ngay từ ngày vắng thứ nhất? → A: Giữ giường tạm, hệ số 100%, đánh dấu "chờ quyết định", tạo yêu cầu quyết định ngay khi cho tạm vắng (CHK013).
- Q: "Lượt trống hiện tại" của một giường là gì? → A: Từ lúc giường về Trống tới khi một phân bổ trên giường bắt đầu hiệu lực hoặc giường sang Đang bảo trì, Tạm ngừng sử dụng, Không sử dụng; thời gian giữ tạm cho hồ sơ chờ vẫn thuộc lượt đó (CHK015).
- Q: Điểm thời gian chờ tính từ đâu? → A: Từ ngày đăng ký của lượt đăng ký; số chu kỳ trọn vẹn là phần nguyên của (số ngày đã chờ / độ dài chu kỳ) (CHK016).
- Q: Tình huống "từng lưu trú tại viện" do ai xác định? → A: Hệ thống đánh dấu sẵn khi hồ sơ có liên kết tới hồ sơ cũ đã Kết thúc lưu trú; hành chính xác nhận hoặc bỏ kèm lý do (CHK017).
- Q: "Hồ sơ lưu trú Đã đóng" là gì? → A: Dấu kèm thời điểm trên lần lưu trú của hồ sơ người cao tuổi, không phải thực thể riêng; đặt khi Kết thúc lưu trú Hoàn tất, hoặc khi danh sách việc sau qua đời xong (CHK014).
- Q: Ai xem nguyên nhân tử vong? → A: Là thông tin sức khỏe: Quản lý viện, Bác sĩ, Điều dưỡng và Trưởng tầng trong phạm vi; Hành chính, Kế toán không xem; người thân theo bản đồng ý (CHK041).
- Q: Bộ lập lịch bỏ lỡ lần chạy hằng ngày? → A: Chạy bù cho từng ngày bị lỡ theo thứ tự ngày; tham số lấy giá trị hiện hành lúc chạy bù (CHK036).

### Cập nhật 2026-10-06 (đồng bộ Q-280 → Q-288, quyết định của chủ dự án)

- **Q-282**: hệ thống không quản lý vệ sinh. Giường vừa kết thúc phân bổ chuyển **Chờ sẵn sàng** (trước đây Chờ vệ sinh) và chỉ về Trống khi Trưởng tầng hoặc Người phụ trách ca của tầng "Xác nhận giường sẵn sàng" (feature 003 FR-044). Phạm vi, User Story 2, 6, 7, FR-012, FR-054, FR-056, FR-070 đã sửa theo; BR-M02-01 vẫn chỉ kích hoạt khi giường về Trống.
- **Q-286**: bán trú không qua đêm; lịch đến có giờ đến và giờ về trong cùng ngày. Người bán trú cần ở lại qua đêm được ghi bằng nội trú ngắn ngày kèm phân bổ giường, không ghi là bán trú; giá bán trú theo dịch vụ đăng ký trong hợp đồng (3.3). Bổ sung vào FR-019.

### Cập nhật 2026-10-06, lượt 2 (đồng bộ Q-292 → Q-299, quyết định của chủ dự án sau rà soát tài liệu nguồn)

- **Q-297**: danh mục dịch vụ có dịch vụ "chăm sóc" riêng cho từng mức chăm sóc (Chăm sóc cơ bản, Chăm sóc thường xuyên, Chăm sóc đặc biệt), mỗi dịch vụ có đơn giá theo phiên bản. Hợp đồng đăng ký dịch vụ chăm sóc ứng với mức chăm sóc hiện hành; phụ lục đổi mức chăm sóc đổi luôn dịch vụ chăm sóc sang dịch vụ của mức mới. Nhu cầu chăm sóc không có giá; dịch vụ đi kèm (phục hồi…) đăng ký riêng. Sửa FR-025, FR-034, FR-042.

### Cập nhật 2026-10-06, lượt 3 (rà tham chiếu tới tài liệu nguồn)

- **Q-289**: người bán trú chuyển sang nội trú (gồm nội trú ngắn ngày để ở lại qua đêm) phải khai báo tạm trú, lưu trú như khi Hoàn tất tiếp nhận nội trú (feature 018 FR-001a). FR-033b thêm sự kiện gửi feature 018: phụ lục đổi loại lưu trú được áp dụng; sự kiện hợp đồng mới Hiệu lực kèm loại lưu trú.
- User Story 1: căn cứ sửa "BF-01 bước 1, 3, 5" (bước 5 không có, bước 3 là hồ sơ sức khỏe) thành "BF-01 bước 1, 13, 14" (đăng ký tiếp nhận, Hoàn tất tiếp nhận, kiểm tra điều kiện).
- User Story 7: căn cứ sửa "BF-01 bước 9" (lập hợp đồng) thành "BF-10" (kết thúc lưu trú).
- Bổ sung mã truy vết, không đổi yêu cầu: Q-225 (FR-031), Q-276 (FR-042), Q-230 (FR-063 (h)), UC-84 (FR-048).

### Cập nhật 2026-10-06, lượt 4 (đồng bộ Q-300, quyết định của chủ dự án)

- **Q-300**: gia đình chọn loại lưu trú, mức chăm sóc và dịch vụ khi lập hợp đồng; hợp đồng lập được trước khi có đánh giá đầu vào. Bác sĩ vẫn đánh giá đầu vào, mức hiện hành vẫn lấy từ đánh giá (feature 001 FR-033). Thêm điều kiện tiếp nhận (e) "mức của hợp đồng Hiệu lực trùng mức hiện hành" (FR-004, FR-005, User Story 1 kịch bản 1, 3, 9); FR-025 nêu ai chọn mức và chỉ cảnh báo khi đã có mức hiện hành; thêm FR-025b báo Hành chính khi đánh giá đầu vào ra mức khác hợp đồng; Edge Cases thêm trường hợp hợp đồng đã Hiệu lực.
- **Q-301, Q-302**: giường được chọn cùng hợp đồng theo mức của hợp đồng khi chưa có đánh giá (feature 003 FR-018 (a)); thông báo lệch mức ở FR-025b là mức Trung bình.

### Cập nhật 2026-10-06, lượt 5 (đồng bộ Q-306, Q-307: hệ thống không tự sinh, tự tạo, tự gợi ý)

- **Q-307, danh sách chờ**: bỏ đề xuất CFG-M02-01 hồ sơ. Khi giường nội trú về Trống, hệ thống báo Hành chính; Hành chính tự chọn từ danh sách phù hợp đã lọc và sắp theo điểm (FR-012), chọn người không đứng đầu thì ghi lý do. Viết lại User Story 2, FR-013 → FR-015, bảng hồ sơ chờ, SC-003, SC-005.
- **Q-307, quyết định giữ giường**: không còn là yêu cầu phê duyệt do hệ thống tạo. Tới ngưỡng, hệ thống báo Quản lý viện; Quản lý viện ghi quyết định bằng lệnh "Quyết định giữ giường" trên lượt vắng (FR-055, FR-056, FR-061, User Story 6, bảng loại yêu cầu, Key Entities, SC-006).
- **Q-306, yêu cầu thay đổi lưu trú**: hệ thống không tự lập yêu cầu đổi mức (đánh giá lại) hay đổi phòng (chuyển giường gấp); Hành chính được báo và lập, chưa lập thì được nhắc theo CFG-M03-02 (FR-039, bảng loại yêu cầu, User Story 5). Phụ lục đổi mức có hiệu lực chỉ báo điều dưỡng phụ trách xem xét kế hoạch (FR-042).
- **Q-306, chi phí**: không còn "sinh chi phí tự động"; spec này cung cấp sự kiện tính phí (ngày lưu trú, ngày vắng) và mốc dừng tính phí, Hành chính lập khoản ở feature 010 (FR-052, FR-056, FR-066, FR-066a, FR-070, FR-074, User Story 6, 7, Edge Cases, SC-008).

### Cập nhật 2026-10-10, lượt 2 (đồng bộ Q-311, Q-313, Q-318 và câu chữ sau rà soát điểm báo lại của plan)

- **Q-311**: thêm FR-078 (mức thông báo).
- **Q-313**: Phụ lục 27 có chú thích ³⁹ cho quyền Kế toán lập ngoại lệ điều kiện (h). Sửa nguồn FR-064.
- FR-015 ghi việc trả giường do 003 làm; FR-039 ghi việc nhắc do 001, 003 làm.
- User Story 8 và kịch bản 1: bỏ cách nói "sinh chi phí" (Q-306). Câu dưới bảng loại yêu cầu nêu rõ hai loại có ngày hiệu lực là ngày duyệt.

### Cập nhật 2026-10-11 (đồng bộ Q-337 → Q-345 sau đối chiếu tài liệu gốc DOCX)

Chủ dự án chốt Q-337 → Q-345 (docs/business/nghiep-vu.md 24.2) sau khi đối chiếu với tài liệu gốc DOCX "nghiep-vu-quan-ly-vien-duong-lao.docx" (lưu ngoài kho mã từ 2026-10-15; bản cũ ở commit a2ff357); các Q đã chốt trước được giữ. Thay đổi ở spec này:

- **Q-343**: danh sách điều kiện tiếp nhận có thêm điều kiện (f): đúng một người liên hệ chính và ít nhất một người đại diện có quan hệ Hiệu lực (DBR-02); hồ sơ cơ bản đầy đủ bảo đảm bằng trường bắt buộc khi lập hồ sơ (FR-004, User Story 1 kịch bản 3).
- **Q-338**: thay đổi nhỏ (chỉ thêm/bớt dịch vụ thuộc gói, ảnh hưởng chi phí bằng 0) do Hành chính hoặc Quản lý viện duyệt; mọi yêu cầu khác chỉ Quản lý viện duyệt (FR-043, User Story 5 kịch bản 6, 9, Assumptions).

### Cập nhật 2026-10-18 (đồng bộ Q-356 và nguyên tắc nhân văn)

Chủ dự án chốt Q-356 (docs/business/nghiep-vu.md 6.1, 24.2): lượt đăng ký ghi ý kiến của chính người cao tuổi về việc vào ở; ý kiến không chặn tiếp nhận; chưa ghi thì cảnh báo; "Không đồng ý" thì lệnh Hoàn tất tiếp nhận bắt buộc lý do. Hợp đồng lưu trú vẫn do người đại diện ký với tư cách một bên (6.3, BR-M01-15 sau khi sửa câu chữ). Thay đổi ở spec này: FR-001, FR-004a, Key Entities.

### Cập nhật 2026-10-18, lượt 2 (đồng bộ feature 009 FR-001a)

Feature 009 FR-001a (Q-353, Q-354) yêu cầu mọi thông báo tới người thân khai đối tượng thông tin ("về người cao tuổi" hoặc "về việc của chính người thân"), và mang mã trường hợp Q-354 khi nội dung vượt phạm vi bản đồng ý. Thông báo "về người cao tuổi" chỉ tới người thân trong phạm vi "nhận thông báo" của bản đồng ý Hiệu lực (feature 009 FR-014). Thay đổi ở spec này: FR-078 khai đối tượng thông tin; không đổi người nhận, mức, loại thông tin hay nội dung.

### Cập nhật 2026-10-18, lượt 3 (đồng bộ Q-357 → Q-364)

Ngày 2026-10-18 chủ dự án ủy quyền chốt các điểm báo lại của lượt cập nhật nguyên tắc nhân văn; quyết định ghi ở docs/business/nghiep-vu.md 24.2 (Q-357 → Q-364). Thay đổi ở spec này:

- **Q-361**: lý do bắt buộc khi người cao tuổi "Không đồng ý" là lý do của lệnh Hoàn tất tiếp nhận (feature 001 FR-046), nhập sau khi hệ thống hiển thị ý kiến; không có trường riêng (FR-004a).

### Cập nhật 2026-10-22 (đồng bộ Q-379, Q-385)

- **Q-379, Q-385**: điều kiện (h) thêm ý "Kế toán đã xác nhận quyết toán" (feature 017 lệnh Xác nhận quyết toán, bảng quyết toán PDF); ngoại lệ (h) chỉ áp phần tiền (FR-063, FR-064); người đại diện xem bảng quyết toán trên cổng (FR-068). Sai sót tiền cọc sửa bằng giao dịch điều chỉnh có duyệt của feature 017 (không còn giao dịch đảo, số phiếu thu).
- **Q-387** (sau plan): người qua đời mà gia đình còn nợ thì mục quyết toán của danh sách việc sau qua đời được lập yêu cầu ngoại lệ như điều kiện (h) (FR-071a).
- **Q-380 (sửa theo Q-385)**: không có thời hạn báo trước riêng; phí chấm dứt sớm (nếu hợp đồng quy định) là khoản nhập tay của feature 010. Spec này không đổi yêu cầu.

### Cập nhật 2026-10-29 (đồng bộ Q-394, Q-395, quyết định của chủ dự án)

- **Q-394**: danh sách chờ không có điểm ưu tiên. Danh sách phù hợp xếp hồ sơ có dấu "Ưu tiên" trước, rồi theo ngày đăng ký; Hành chính đánh dấu, gỡ dấu kèm lý do. Bỏ CFG-M02-08, tính lại hằng ngày, lịch sử điểm, đề nghị điều chỉnh điểm. Sửa User Story 2, FR-007, FR-009 → FR-011, FR-013, FR-015, FR-077, bảng loại yêu cầu, Key Entities, SC-003, SC-004, Edge Cases.
- **Q-395**: phí khi vắng không có bảng hệ số. Nội trú: ngày vắng tính như ngày lưu trú, giữ giường; vắng tới CFG-M02-05 ngày thì báo Quản lý viện một lần; lệnh "Giải phóng giường"; từ ngày giải phóng không tính phí lưu trú; giảm phí bằng khoản điều chỉnh của 010. Bán trú giữ tỷ lệ có báo, không báo. Bỏ ghi đè theo hợp đồng, tra chính sách từng ngày, quyết định giữ giường, "chờ quyết định". Sửa User Story 6, FR-025a, FR-050 → FR-056, FR-061, FR-077, FR-078, Key Entities, SC-006, Edge Cases.

### Cập nhật 2026-11-25 (góp ý demo BF-10 của nhóm; E làm, **chờ B, chủ dự án duyệt khi review PR**)

- **Bổ sung FR-026**: nhắc Hành chính (`CONTRACT_EXPIRING`, `SHORT_TERM_CONTRACT`, `CONTRACT_OVERDUE`) nêu người cao tuổi, ngày hết hạn, số ngày còn lại hoặc đã quá hạn và việc cần làm ("Lập hồ sơ kết thúc lưu trú hoặc điều chỉnh hợp đồng"). Người đại diện được báo thêm mức Trung bình, phần "hợp đồng", một lần ở ngày đầu của khoảng CFG-M02-04 (dài hạn, bán trú), ngày kết thúc (ngắn ngày) và ngày đầu quá hạn; không lặp mỗi ngày. Không đổi API, data-model; vẫn không tự gia hạn.
- **Kết thúc lưu trú (US7)**: bỏ xin ngoại lệ trên màn; nút Xác nhận kết thúc ghi bàn giao (người nhận là người thân) rồi gửi lệnh Kết thúc lưu trú của 001; điều kiện hiện dạng bảng, dòng chưa đạt có nút mở màn xử lý. API ngoại lệ, bàn giao cho cơ sở tiếp nhận vẫn còn ở backend.
- Web: thông báo nhắc hợp đồng mở thẳng hợp đồng (`ContractsPage` nhận `contractId`).
- **Bổ sung 2026-11-26 (FR-065, FR-072)**: khi lệnh Kết thúc lưu trú thành công, người đại diện được báo (mức Trung bình, `M02_FAMILY_RESIDENCY_ENDED`, nguồn `M02.RESIDENCY_ENDING`): ngày kết thúc, lý do, bàn giao (người nhận, thời điểm, nhân viên bàn giao) và nơi xem bảng chi phí kỳ cuối, bảng quyết toán. Sự kiện `ResidencyEndingCompleted` (api/events) thêm `at`, `familyText` và mang yêu cầu thông báo; giữ hàm dựng ba tham số cũ. Quan hệ người thân giữ Hiệu lực sau kết thúc (FR-075) nên thông báo tới được. Test: `EndingConditionsIT`.
- **Bổ sung 2026-11-26 (web, form Lập hồ sơ kết thúc)**: Hành chính chỉ thấy hai trường hợp "Hết hạn hợp đồng" (đổi tên từ "Hết hợp đồng") và "Chấm dứt hợp đồng", không có ô "Vì lý do y tế", "Nơi chuyển đến"; Bác sĩ vẫn lập xuất viện, chuyển cơ sở kèm hai ô đó như cũ. API, backend không đổi (backend vẫn nhận đủ bốn trường hợp).
- **Bổ sung 2026-11-26 (web)**: bảng điều kiện ẩn (f) hợp đồng, (g) giường (tự động) và đưa (e) bàn giao xuống cuối; hồ sơ hiện người đại diện kèm số điện thoại, phòng và giường (api-012, api-003 có sẵn); nút Xử lý của (h) mở thẳng số dư của người đó.
- **Bổ sung 2026-11-26 (FR-062; yêu cầu kết thúc lưu trú của người thân)**: người đại diện hiện tại gửi được trên app yêu cầu kết thúc lưu trú gồm trường hợp (hết hạn hoặc chấm dứt hợp đồng), ngày mong muốn (không trước hôm nay) và lý do, khi người cao tuổi còn Đang lưu trú, Tạm vắng hoặc Điều trị tại bệnh viện, chưa có hồ sơ kết thúc Đang chuẩn bị; mỗi người tối đa một yêu cầu Chờ xử lý. Người đại diện hủy được khi còn Chờ xử lý. Hành chính được báo khi gửi và khi hủy; Hành chính từ chối kèm lý do hoặc lập hồ sơ từ yêu cầu (form điền sẵn). Yêu cầu chuyển Đã xử lý khi hồ sơ được lập, kể cả khi lập trực tiếp không đi từ yêu cầu (chốt 2026-11-27). Người đại diện được báo khi bị từ chối và khi yêu cầu đã xử lý. Yêu cầu không thay hồ sơ kết thúc: mọi điều kiện và lệnh Kết thúc lưu trú giữ nguyên.

### Cập nhật 2026-11-29 (Q-466, thông báo tới lượt của BF-01)

- **FR-004c**: Hệ thống MUST gửi thông báo tới lượt cho bốn bước bàn giao của BF-01 theo Q-466: lập lượt đăng ký thì báo Bác sĩ trực (nguồn là hồ sơ người cao tuổi); hợp đồng chuyển Chờ ký có yêu cầu đặt cọc thì báo Kế toán; đánh giá đầu vào được xác nhận, đặt cọc chuyển Đã đáp ứng thì báo Hành chính (nguồn là lượt đăng ký). Chỉ khi người cao tuổi còn Đang tiếp nhận và có lượt đăng ký mở; mức Thông thường, không leo thang, không nhắc lại; nội dung chỉ họ tên, mã hồ sơ. Việc vẫn hiện ở "Việc của tôi" của 000 tới khi làm xong.

## Phạm vi

**Trong phạm vi** (Module 02, mục 6; UC-08 phần điều kiện, UC-09 → UC-18):

1. Đăng ký tiếp nhận và danh sách điều kiện tiếp nhận theo quy trình 6.1 (UC-09; điều kiện của "Hoàn tất tiếp nhận" ở 5.6, UC-08).
2. Danh sách chờ: hồ sơ chờ có vòng đời, điểm ưu tiên tự tính và tính lại mỗi ngày, điều chỉnh điểm thủ công có duyệt, báo Hành chính và danh sách phù hợp khi có giường trống để Hành chính tự chọn, giữ chỗ tạm (6.2, UC-10, BR-M02-01, 02, 03, 10).
3. Hợp đồng lưu trú: vòng đời Nháp → Chờ ký → Hiệu lực → Kết thúc / Chấm dứt; khóa khi Hiệu lực; không chồng thời gian; nhắc hạn (6.3, UC-11, BR-M02-05, 08, 09, DBR-06).
4. Đặt cọc: khoản cần đặt cọc trên hợp đồng và việc dùng trạng thái đặt cọc (do feature 017 tính) làm điều kiện tiếp nhận (6.5, UC-12).
5. Danh mục dịch vụ và phiên bản đơn giá (6.4, DBR-08).
6. Yêu cầu thay đổi lưu trú và phụ lục hợp đồng có ngày hiệu lực; áp dụng tự động vào ngày hiệu lực (6.6, UC-13, UC-14, BR-M02-04, DBR-07).
7. Tạm vắng và điều trị tại bệnh viện: nội dung lượt vắng, bảng chính sách phí khi vắng cấu hình được và ghi đè theo hợp đồng, giữ giường, quyết định khi vượt ngưỡng giữ giường (6.7, UC-15, UC-16 phần nội dung lượt vắng, BR-M02-06, 07, CFG-M02-05).
8. Kết thúc lưu trú với danh sách điều kiện bắt buộc (6.8, 5.6, UC-17).
9. Ghi nhận qua đời: nội dung ghi nhận và danh sách việc bắt buộc sau qua đời (6.8, UC-18).

**Ngoài phạm vi** (spec này chỉ **cung cấp** dữ liệu/điều kiện hoặc **được kích hoạt** bởi feature sở hữu):

- Quy tắc dùng chung (nhóm dữ liệu, lý do bắt buộc, đính chính, vòng đời yêu cầu phê duyệt, nhật ký, tham số, "hoặc toàn bộ, hoặc không"): feature 000 — spec này kế thừa, không lặp lại.
- Hồ sơ người cao tuổi, đánh giá, tập trạng thái người cao tuổi và điều kiện chặn của từng lệnh chuyển trạng thái (5.5, 5.6): feature 001. Spec này quy định **nội dung** của lệnh Cho tạm vắng, Chuyển viện, Ghi nhận trở về, Kết thúc lưu trú, Ghi nhận qua đời và **cung cấp** các điều kiện hợp đồng, đặt cọc, danh sách kết thúc cho feature 001 kiểm tra.
- Phòng, giường, trạng thái giường, bản ghi phân bổ, giữ chỗ giường, chuyển giường (7.x): feature 003. Spec này kích hoạt giữ chỗ/giải phóng và nhận sự kiện "giường chuyển Trống". Giường vừa kết thúc phân bổ đi qua Chờ sẵn sàng và chỉ phát sự kiện "giường chuyển Trống" khi được Xác nhận giường sẵn sàng (sửa, 2026-10-06, Q-282) (feature 003 FR-011a).
- Người thân, người đại diện, người liên hệ chính, danh sách được phép đón (14.1, 14.3): feature 012.
- Lập và tính chi phí, chốt kỳ, kỳ cuối (Module 11): feature 010. Spec này cung cấp cho feature 010: ngày vắng, giải phóng giường (Q-395), đơn giá (kể cả phiên bản hiệu lực lùi), nội dung hợp đồng hiệu lực tại một ngày, dữ liệu mọi ngày lưu trú (FR-052), ngày khu bán trú nghỉ (FR-060a). Spec này nhận lại điều kiện "chi phí kỳ cuối đã chốt" (feature 010 FR-034a).
- Đồ gửi (Module 12): feature 013; thuốc gia đình gửi (11.4): feature 006; cảnh báo, sự cố (Module 05): feature 007; công việc, kế hoạch chăm sóc, điểm danh bán trú (Module 04): feature 005; suất ăn: feature 011; gửi thông báo: feature 009.
- Thu tiền cọc, hoàn cọc, số dư, quyết toán khi kết thúc lưu trú: feature 017 (Kế toán; 6.5, 15.9, Q-211, Q-212). Spec này nhận lại trạng thái đặt cọc và điều kiện "số dư và tiền cọc đã quyết toán". Hạch toán: phần mềm kế toán bên ngoài (1.2, 15.1).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Hành chính đăng ký tiếp nhận và theo dõi danh sách điều kiện tiếp nhận (Priority: P1)

Khi gia đình liên hệ gửi người cao tuổi, nhân viên hành chính lập một lượt đăng ký tiếp nhận gắn với hồ sơ người cao tuổi ở trạng thái Đang tiếp nhận (feature 001). Lượt đăng ký ghi ngày đăng ký, người liên hệ, nhu cầu, loại lưu trú mong muốn, mức chăm sóc dự kiến, ngày mong muốn vào ở. Hệ thống hiển thị tiến trình theo các bước của 6.1 và một danh sách điều kiện tiếp nhận (đánh giá đầu vào, hợp đồng Hiệu lực, đặt cọc đạt, giường với nội trú, mức chăm sóc của hợp đồng trùng mức hiện hành) với trạng thái từng điều kiện, để hành chính biết còn thiếu gì trước khi "Hoàn tất tiếp nhận". Nếu chưa có giường phù hợp, hành chính chuyển lượt đăng ký vào danh sách chờ.

**Why this priority**: Là điểm vào của toàn bộ hành trình lưu trú (BF-01 bước 1, 13, 14); không có nó thì không có hợp đồng, danh sách chờ hay tiếp nhận.

**Independent Test**: Tạo 3 lượt đăng ký: một người đủ mọi điều kiện, một người thiếu đặt cọc, một người nội trú chưa có giường; kiểm tra danh sách điều kiện của từng người và kết quả khi thực hiện "Hoàn tất tiếp nhận".

**Acceptance Scenarios**:

1. **Given** hồ sơ người cao tuổi A ở trạng thái Đang tiếp nhận, **When** hành chính lập lượt đăng ký tiếp nhận cho A với ngày đăng ký 01/10, loại lưu trú mong muốn "Nội trú dài hạn", mức chăm sóc dự kiến "Chăm sóc thường xuyên", ngày mong muốn vào 15/10, **Then** lượt đăng ký được lưu ở trạng thái Đang xử lý, gắn với A, và danh sách điều kiện tiếp nhận hiển thị năm điều kiện đều "Chưa đạt".
2. **Given** A đã có một lượt đăng ký Đang xử lý, **When** hành chính lập thêm lượt đăng ký thứ hai cho A, **Then** hệ thống chặn (mỗi hồ sơ chỉ có một lượt đăng ký đang mở).
3. **Given** A có đánh giá đầu vào Đã xác nhận, hợp đồng Hiệu lực, đặt cọc Đã đáp ứng, và phân bổ giường (feature 003), **When** hành chính xem danh sách điều kiện, **Then** cả sáu điều kiện hiển thị "Đạt" kèm căn cứ (lần đánh giá, số hợp đồng, thời điểm cọc đạt, giường, mức chăm sóc của hợp đồng và của lần đánh giá, người liên hệ chính và người đại diện) khi mức của hợp đồng trùng mức Bác sĩ chọn và A có đúng một người liên hệ chính, ít nhất một người đại diện (feature 012; sửa 2026-10-11, Q-343); **When** A chưa có người đại diện nào, **Then** điều kiện (f) Chưa đạt và lệnh Hoàn tất tiếp nhận bị chặn.
4. **Given** A thiếu đặt cọc, **When** hành chính thực hiện "Hoàn tất tiếp nhận" (feature 001), **Then** hệ thống từ chối và liệt kê "đặt cọc chưa đáp ứng" cùng mọi điều kiện chưa đạt khác trong một lần.
5. **Given** người cao tuổi B có loại lưu trú "Bán trú", **When** xem danh sách điều kiện, **Then** điều kiện "giường" không áp dụng (3.3).
6. **Given** A không có giường phù hợp, **When** hành chính chọn "Đưa vào danh sách chờ", **Then** hệ thống tạo hồ sơ chờ từ lượt đăng ký (ngày đăng ký, nhu cầu, loại lưu trú, mức chăm sóc lấy từ lượt đăng ký) (User Story 2).
7. **Given** A Hoàn tất tiếp nhận thành công, **When** kiểm tra lượt đăng ký, **Then** lượt đăng ký chuyển Đã tiếp nhận; **Given** A bị Hủy tiếp nhận (feature 001), **Then** lượt đăng ký chuyển Đã hủy và hồ sơ chờ liên quan chuyển Hủy chờ.
8. **Given** trưởng tầng, bác sĩ hoặc điều dưỡng, **When** cố lập lượt đăng ký tiếp nhận, **Then** hệ thống từ chối (Permission Matrix dòng "Tiếp nhận, hợp đồng, đặt cọc": HC T, QL X).
9. **(Bổ sung, 2026-10-06, Q-300)** **Given** hợp đồng Hiệu lực của A ghi "Chăm sóc thường xuyên" (gia đình chọn khi lập hợp đồng) và Bác sĩ xác nhận đánh giá đầu vào với mức "Chăm sóc đặc biệt", **When** Bác sĩ xác nhận, **Then** Hành chính nhận thông báo lệch mức (FR-025b); **When** hành chính thực hiện "Hoàn tất tiếp nhận", **Then** hệ thống từ chối và liệt kê "mức chăm sóc của hợp đồng khác mức hiện hành"; sau khi phụ lục đổi mức sang "Chăm sóc đặc biệt" được áp dụng, điều kiện chuyển Đạt.
10. **(Bổ sung 2026-10-18, Q-356)** **Given** lượt đăng ký của A, **When** hành chính ghi ý kiến của A "Đồng ý" với nguồn "người cao tuổi", rồi sau đó A đổi ý và hành chính ghi "Không đồng ý", **Then** ý kiến mới là hiện hành, ý kiến cũ vẫn xem được; không ai sửa được nội dung ý kiến đã ghi (FR-001).
11. **(Bổ sung 2026-10-18, Q-356)** **Given** B đủ mọi điều kiện tiếp nhận và lượt đăng ký chưa có ý kiến của B, **When** hành chính Hoàn tất tiếp nhận, **Then** lệnh thành công kèm cảnh báo "chưa ghi ý kiến của người cao tuổi về việc vào ở"; danh sách điều kiện không có dòng điều kiện cho ý kiến (FR-004a).
12. **(Bổ sung 2026-10-18, Q-356, Q-361)** **Given** ý kiến hiện hành của C là "Không đồng ý", **When** hành chính Hoàn tất tiếp nhận, **Then** hệ thống hiển thị ý kiến đó và lệnh chỉ thực hiện khi có lý do; lý do lưu ở lịch sử trạng thái (FR-004a).

---

### User Story 2 - Danh sách chờ có dấu Ưu tiên; Hành chính tự chọn người khi có giường trống (Priority: P1) *(sửa 2026-10-29, Q-394)*

Người chưa thể tiếp nhận được đưa vào danh sách chờ. Hành chính đánh dấu "Ưu tiên" cho hồ sơ có hoàn cảnh cần ưu tiên (từng lưu trú tại viện, sống một mình, vừa ra viện…), bắt buộc lý do; mỗi lần đánh dấu, gỡ dấu được ghi nhật ký. Khi một giường chuyển Trống, hệ thống báo hành chính; hành chính xem danh sách hồ sơ chờ phù hợp (hồ sơ Ưu tiên trước, rồi theo ngày đăng ký), tự chọn người để liên hệ (hệ thống không đề xuất, Q-307) và giữ chỗ trong thời hạn cấu hình.

**Why this priority**: Lấp giường trống nhanh và công bằng giữa các gia đình (BR-M02-10).

**Independent Test**: Tạo 5 hồ sơ chờ với ngày đăng ký, dấu Ưu tiên, giới tính, mức chăm sóc khác nhau; giải phóng một giường và kiểm tra thông báo, danh sách phù hợp, thứ tự, giữ chỗ, hết hạn giữ chỗ.

**Acceptance Scenarios**:

1. **Given** hồ sơ chờ của C, **When** hành chính đánh dấu "Ưu tiên" mà không có lý do, **Then** hệ thống từ chối; có lý do "sống một mình" thì hồ sơ mang dấu Ưu tiên và nhật ký ghi người, lý do, thời điểm (BR-M02-10).
2. **Given** giường P201-G1 (phòng nữ, cho phép "Chăm sóc thường xuyên" và "Chăm sóc đặc biệt", nội trú dài hạn) vừa chuyển Trống, và danh sách chờ có: C (nữ, đặc biệt, Ưu tiên, đăng ký 10/09), E (nữ, thường xuyên, đăng ký 01/09), F (nam, đặc biệt, Ưu tiên), H (nữ, cơ bản), K (nữ, thường xuyên, đăng ký 05/09), **When** hệ thống chạy BR-M02-01, **Then** hành chính được báo và danh sách phù hợp với G1 là C, E, K theo thứ tự đó (F bị loại vì giới tính, H vì mức chăm sóc).
3. **Given** hành chính chọn C và ghi nhận "Đã liên hệ" với G1, **When** lưu, **Then** hồ sơ C chuyển Đã liên hệ và G1 chuyển Đang giữ chỗ (hồ sơ chờ) với hạn = thời điểm liên hệ + CFG-M02-02 (mặc định \[48 giờ\]); chọn E thay C thì bắt buộc lý do (BR-M02-02, feature 003).
4. **Given** hồ sơ C Đã liên hệ, **When** quá hạn giữ chỗ mà chưa có phản hồi, **Then** G1 về Trống, hồ sơ C về Đang chờ (giữ ngày đăng ký và dấu Ưu tiên), hành chính được báo để chọn người tiếp theo; C không còn trong danh sách phù hợp của G1 ở lượt trống này.
5. **Given** hồ sơ C Đã liên hệ, **When** gia đình đồng ý và hành chính phân bổ G1 cho C (feature 003), **Then** hồ sơ C chuyển Đã tiếp nhận và giữ chỗ kết thúc.
6. **Given** hồ sơ chờ của K không có cập nhật nào trong CFG-M02-03 (mặc định \[30 ngày\]), **When** Bộ lập lịch kiểm tra, **Then** hành chính được nhắc xác nhận gia đình còn nhu cầu (BR-M02-03).
7. **Given** trưởng tầng, bác sĩ hoặc người thân, **When** cố xem hoặc thao tác danh sách chờ, **Then** hệ thống từ chối (Phụ lục 27 dòng "Danh sách chờ, dấu ưu tiên": QL X, HC T).
8. **Given** người cao tuổi M kết thúc lưu trú ở P201-G2 và danh sách chờ có hồ sơ phù hợp G2, **When** lệnh Kết thúc lưu trú hoàn tất, **Then** G2 chuyển Chờ sẵn sàng và hành chính chưa được báo; **When** G2 được Xác nhận giường sẵn sàng và chuyển Trống, **Then** hệ thống chạy BR-M02-01 cho G2 (BR-M03-06, BR-M03-09).

---

### User Story 3 - Hợp đồng lưu trú bị khóa khi có hiệu lực, không chồng thời gian (Priority: P1)

Hành chính lập hợp đồng lưu trú ở trạng thái Nháp với loại lưu trú, thời hạn, mức chăm sóc, dịch vụ, phòng/giường (nếu có), người đại diện, chính sách chi phí, điều kiện đặt cọc, chính sách giữ giường và chính sách khi tạm vắng (có thể ghi đè bảng của cơ sở), điều kiện chấm dứt. Hợp đồng chỉ sửa được khi Nháp; gửi ký thì khóa nội dung; khi ghi nhận đã ký, hợp đồng Hiệu lực và không còn thao tác sửa. Nội dung hợp đồng tại một ngày bất kỳ = hợp đồng gốc + các phụ lục đã áp dụng có ngày hiệu lực không muộn hơn ngày đó.

**Why this priority**: Hợp đồng Hiệu lực là điều kiện tiếp nhận (5.6) và là căn cứ của mọi chi phí (1.3); nếu sửa được hợp đồng hiệu lực thì mất căn cứ đối chiếu với gia đình.

**Independent Test**: Lập hợp đồng Nháp, sửa, gửi ký, thử sửa, ghi nhận đã ký, thử sửa lại; tạo hợp đồng thứ hai chồng thời gian; áp dụng hai phụ lục và hỏi nội dung hợp đồng tại ba ngày khác nhau.

**Acceptance Scenarios**:

1. **Given** người cao tuổi A Đang tiếp nhận có người đại diện (feature 012), **When** hành chính lập hợp đồng "Nội trú dài hạn" từ 15/10/2026 đến 14/10/2027, mức "Chăm sóc thường xuyên", gói dịch vụ, giá tháng theo phiên bản đơn giá hiện hành, khoản đặt cọc, chính sách phí vắng theo bảng cơ sở, **Then** hợp đồng ở trạng thái Nháp với số hợp đồng duy nhất.
2. **Given** hợp đồng Nháp, **When** hành chính sửa giá tháng, **Then** được lưu và ghi nhật ký; **When** hành chính "Gửi ký", **Then** hợp đồng chuyển Chờ ký và mọi thao tác sửa nội dung bị chặn; **When** cần sửa, **Then** hành chính "Trả về nháp" kèm lý do.
3. **Given** hợp đồng Chờ ký, **When** hành chính "Ghi nhận đã ký" kèm ngày ký, người đại diện đã ký và bản scan hợp đồng đã ký, **Then** hợp đồng chuyển Hiệu lực; **When** thiếu người đại diện ký hoặc bản scan, **Then** hệ thống từ chối; **When** hợp đồng nội trú bắt đầu 15/10 mà A chỉ có phân bổ giường tương lai từ 17/10 (hoặc chưa có phân bổ), **Then** hệ thống từ chối "chưa có giường từ ngày bắt đầu hợp đồng" (FR-021).
4. **Given** hợp đồng Hiệu lực, **When** bất kỳ ai (kể cả Quản lý viện) cố sửa bất kỳ nội dung nào, **Then** hệ thống không có thao tác đó và hướng tới lập yêu cầu thay đổi lưu trú (BR-M02-09).
5. **Given** A đã có hợp đồng Hiệu lực từ 15/10/2026 đến 14/10/2027, **When** hành chính "Ghi nhận đã ký" cho một hợp đồng khác của A có thời gian từ 01/06/2027, **Then** hệ thống chặn vì chồng thời gian (BR-M02-08, DBR-06).
6. **Given** hợp đồng gốc giá tháng 12.000.000 đồng; phụ lục PL1 đổi mức chăm sóc và giá tháng thành 15.000.000 đồng, hiệu lực 01/12, đã áp dụng; phụ lục PL2 thêm dịch vụ phục hồi, hiệu lực 01/01, đã duyệt nhưng chưa tới ngày, **When** hỏi nội dung hợp đồng tại 30/11, 01/12 và 01/01, **Then** lần lượt trả giá 12.000.000 đồng; giá 15.000.000 đồng và mức mới; và (sau khi PL2 được áp dụng vào 01/01) giá 15.000.000 đồng kèm dịch vụ phục hồi (BR-M02-09).
7. **Given** hợp đồng dài hạn kết thúc 14/10/2027 và CFG-M02-04 = \[30 ngày\], **When** Bộ lập lịch chạy ngày 14/09/2027, **Then** hành chính được nhắc hợp đồng sắp hết hạn (BR-M02-05).
8. **Given** hợp đồng ngắn ngày của B kết thúc 20/10 và tới ngày 20/10 chưa có yêu cầu gia hạn hay kết thúc lưu trú, **When** Bộ lập lịch chạy, **Then** hành chính được nhắc tạo "Kết thúc lưu trú" hoặc yêu cầu thay đổi lưu trú; hợp đồng không tự gia hạn (BR-M02-05); **When** tới ngày 21/10 vẫn chưa có quyết định, **Then** hợp đồng vẫn Hiệu lực với ngày kết thúc 20/10, mang dấu "quá hạn hợp đồng", phí ngày 21/10 tính theo điều khoản cũ, hành chính được nhắc mỗi ngày; **When** quá hạn vượt CFG-M02-10 (mặc định \[7 ngày\]), **Then** Quản lý viện được báo; **When** phụ lục gia hạn được áp dụng, **Then** dấu được gỡ (FR-029).
9. **Given** hợp đồng Nháp của A có giá tháng 10.000.000 đồng trong khi phiên bản đơn giá hiện hành là 12.000.000 đồng, **When** hành chính "Gửi ký", **Then** hệ thống chặn và yêu cầu gửi Quản lý viện duyệt điều khoản khác chuẩn; **When** Quản lý viện duyệt, **Then** hành chính gửi ký được; **When** hành chính trả hợp đồng về sửa giá thành 11.000.000 đồng sau khi đã duyệt, **Then** phải duyệt lại; **Given** hợp đồng khớp đơn giá và bảng chính sách chuẩn, **When** gửi ký, **Then** không cần duyệt (FR-025a).
10. **Given** người đại diện của A đăng nhập cổng người thân, **When** xem hợp đồng, **Then** thấy hợp đồng gốc, các phụ lục và trạng thái đặt cọc, không có thao tác sửa (Permission Matrix: NT X).
11. **(Bổ sung, CHK040)** **Given** A Đang lưu trú với hợp đồng Hiệu lực kết thúc 14/10/2027, **When** hành chính lập hợp đồng kế tiếp bắt đầu 15/10/2027 và "Ghi nhận đã ký" ngày 01/10/2027, **Then** hợp đồng mới chuyển Hiệu lực và không chồng thời gian; nội dung hợp đồng hiệu lực của A tại 14/10/2027 theo hợp đồng cũ, tại 15/10/2027 theo hợp đồng mới; hợp đồng cũ không mang dấu "quá hạn hợp đồng"; **When** hợp đồng kế tiếp bắt đầu 14/10/2027, **Then** hệ thống chặn vì chồng thời gian (FR-022, FR-024).

---

### User Story 4 - Đặt cọc là điều kiện tiếp nhận, trạng thái lấy từ việc thu cọc của Kế toán (Priority: P1)

Hợp đồng xác định khoản cần đặt cọc (có thể là "không yêu cầu"). Từ khi hợp đồng chuyển Chờ ký, Kế toán ghi thu cọc ở feature 017 (tiền mặt hoặc chuyển khoản đã đối soát). Feature 017 tính trạng thái đặt cọc và báo lại cho spec này; Hành chính không có lệnh "xác nhận đặt cọc". Trạng thái này là điều kiện (c) của "Hoàn tất tiếp nhận". *(Đã chỉnh sửa 2026-09-28 theo Q-211, Q-212)*

**Why this priority**: Là điều kiện tiếp nhận ở 5.6; người thu cọc chuyển từ Hành chính sang Kế toán (Q-212).

**Independent Test**: Với một hợp đồng có yêu cầu cọc và một hợp đồng không yêu cầu cọc, kiểm tra điều kiện đặt cọc trước và sau khi Kế toán thu cọc ở feature 017; đảo một lần thu cọc ghi nhầm.

**Acceptance Scenarios**:

1. **Given** hợp đồng Chờ ký của A có khoản cần đặt cọc 24.000.000 đồng, **When** chưa có giao dịch thu cọc, **Then** đặt cọc ở trạng thái "Chưa đáp ứng" và điều kiện "đặt cọc đạt" của A là "Chưa đạt".
2. **Given** Kế toán ghi thu cọc 24.000.000 đồng ở feature 017, **When** feature 017 báo trạng thái mới, **Then** đặt cọc là "Đã đáp ứng", căn cứ hiển thị thời điểm, Kế toán lập giao dịch và giao dịch nguồn.
3. **Given** hợp đồng của B ghi "không yêu cầu đặt cọc", **When** hợp đồng chuyển Chờ ký, **Then** điều kiện "đặt cọc đạt" của B là "Đạt (không yêu cầu)".
4. **Given** lần thu cọc của A ghi nhầm và được sửa bằng giao dịch điều chỉnh ở feature 017 (Quản lý viện duyệt; sửa 2026-10-22, Q-385: không còn giao dịch đảo), **When** feature 017 báo trạng thái về "Chưa đáp ứng", **Then** điều kiện (c) về "Chưa đạt"; nếu A đã Đang lưu trú, trạng thái lưu trú không bị ảnh hưởng và Quản lý viện được báo.
5. **Given** Hành chính, điều dưỡng hoặc trưởng tầng, **When** cố ghi thu hoặc xác nhận đặt cọc, **Then** hệ thống từ chối; Hành chính chỉ xem trạng thái đặt cọc (Phụ lục 27 ²⁶).

---

### User Story 5 - Thay đổi lưu trú qua yêu cầu có duyệt, trở thành phụ lục có ngày hiệu lực (Priority: P2)

*(2026-11-21, Q-425)* Tên hiển thị "Điều chỉnh hợp đồng" (Q-425, chủ dự án chốt 2026-11-21; trước đây gọi là "Thay đổi lưu trú"): yêu cầu gồm loại lưu trú, mức chăm sóc, dịch vụ, thời hạn, giường, lịch đến, kết quả là phụ lục hợp đồng. Tên trong mã, API, mã loại yêu cầu (`M02.RESIDENCY_CHANGE`) giữ nguyên.

Khi cần đổi loại lưu trú, mức chăm sóc, dịch vụ, thời gian (gia hạn, rút ngắn) hoặc phòng/giường của người đang có hợp đồng Hiệu lực, người có quyền lập yêu cầu thay đổi lưu trú ghi giá trị trước, giá trị sau, ngày hiệu lực mong muốn, lý do. Quản lý viện duyệt; thay đổi nhỏ (chỉ thêm/bớt dịch vụ thuộc gói, không đổi đơn giá, khoản phí) thì Hành chính cũng duyệt được (sửa 2026-10-11, Q-338). Khi được duyệt, yêu cầu tạo phụ lục gắn với hợp đồng gốc; vào ngày hiệu lực, hệ thống tự áp dụng: đổi mức chăm sóc, đổi đơn giá, chuyển giường. Chi phí trước ngày hiệu lực tính theo giá trị cũ.

**Why this priority**: Là con đường duy nhất để thay đổi hợp đồng đã khóa; cần hợp đồng (User Story 3) có trước.

**Independent Test**: Lập ba yêu cầu (đổi mức chăm sóc do đánh giá lại, gia hạn hợp đồng ngắn ngày, đổi giường sang phòng giá khác) với ngày hiệu lực tương lai; duyệt, dùng đồng hồ giả lập tới ngày hiệu lực, kiểm tra phụ lục, mức chăm sóc, giường, đơn giá và chi phí trước/sau ngày hiệu lực.

**Acceptance Scenarios**:

1. *(Sửa 2026-10-06, Q-306)* **Given** bác sĩ xác nhận đánh giá lại của A với mức "Chăm sóc đặc biệt" khác mức hiện hành (feature 001), **When** hành chính được báo và lập yêu cầu thay đổi lưu trú loại "Đổi mức chăm sóc" (BR-M01-03), **Then** yêu cầu ghi giá trị trước/sau, tham chiếu lần đánh giá, người yêu cầu là hành chính; hành chính điền giá tháng mới và ngày hiệu lực mong muốn rồi gửi duyệt; **When** chưa lập, **Then** hành chính được nhắc mỗi CFG-M03-02; hệ thống không tự tạo yêu cầu.
2. **Given** yêu cầu đổi mức chăm sóc của A hiệu lực 01/12 đã được Quản lý viện duyệt ngày 20/11, **When** duyệt, **Then** yêu cầu chuyển Đã duyệt (chờ hiệu lực) và phụ lục PL1 được tạo ở trạng thái Chờ hiệu lực, gắn hợp đồng gốc và yêu cầu (DBR-07); **When** tới 01/12, **Then** Bộ lập lịch áp dụng: mức chăm sóc hiện hành đổi (feature 001), giá mới áp dụng từ 01/12, điều dưỡng phụ trách được báo xem xét kế hoạch chăm sóc (feature 005, Q-306); PL1 chuyển Đã áp dụng; chi phí ngày 30/11 vẫn theo giá cũ (BR-M02-04).
3. **Given** yêu cầu đổi giường của A sang P305-G2 hiệu lực 05/12, **When** Quản lý viện duyệt, **Then** hệ thống kiểm tra điều kiện phân bổ cho G2 (feature 003) và tạo phân bổ tương lai từ 05/12; **When** tới 05/12 mà G2 thuộc phòng vừa cách ly, **Then** yêu cầu chuyển "Áp dụng không thành" (feature 000), phụ lục chuyển Không áp dụng, A giữ giường cũ, người duyệt và người yêu cầu được báo.
4. **Given** hợp đồng ngắn ngày của B kết thúc 20/10, **When** hành chính lập yêu cầu "Gia hạn thời gian" đến 20/11 và Quản lý viện duyệt với ngày hiệu lực 21/10, **Then** phụ lục đổi ngày kết thúc hợp đồng thành 20/11; ràng buộc không chồng thời gian (BR-M02-08) được kiểm tra với ngày kết thúc mới.
5. **Given** người đại diện của A, **When** gửi yêu cầu thêm dịch vụ phục hồi qua cổng người thân, **Then** yêu cầu được tạo ở Nháp, hành chính được báo để hoàn thiện và gửi duyệt; người đại diện không trực tiếp thay đổi hợp đồng (Permission Matrix: NT T²); người thân không phải người đại diện không có thao tác này.
6. **Given** yêu cầu đổi giường sang phòng cùng đơn giá và yêu cầu đổi loại lưu trú, **When** mỗi yêu cầu được gửi, **Then** cả hai đều phải được Quản lý viện duyệt trước khi áp dụng; Hành chính không duyệt được vì không phải thay đổi nhỏ (FR-043, sửa 2026-10-11, Q-338).
7. **Given** A đã có một yêu cầu "Đổi mức chăm sóc" Đã duyệt (chờ hiệu lực), **When** Quản lý viện duyệt một yêu cầu "Đổi mức chăm sóc" khác của A, **Then** hệ thống chặn và yêu cầu hủy yêu cầu trước (FR-046).
8. **Given** hành chính lập yêu cầu với ngày hiệu lực mong muốn sớm hơn ngày bắt đầu hợp đồng, **When** gửi duyệt, **Then** hệ thống chặn (DBR-07).
9. **(Bổ sung, 2026-10-11, Q-338)** **Given** hợp đồng của A có gói gồm dịch vụ "tập vận động nhóm" và "đọc báo" thuộc gói, **When** hành chính H lập yêu cầu chỉ bớt "đọc báo" và thêm "tập vận động nhóm" (đều thuộc gói, ảnh hưởng chi phí bằng 0) rồi gửi duyệt, **Then** yêu cầu được đánh dấu "thay đổi nhỏ"; H tự duyệt kèm lý do, nhật ký ghi "tự duyệt", phụ lục được tạo như mọi yêu cầu (DBR-07); **Given** yêu cầu thêm dịch vụ ngoài gói có thu phí, **When** H duyệt, **Then** hệ thống chặn, chỉ Quản lý viện duyệt được.

---

### User Story 6 - Tạm vắng: tính phí như ngày lưu trú, giữ giường, Quản lý viện giải phóng khi cần (Priority: P2) *(sửa 2026-10-29, Q-395)*

Khi người cao tuổi rời viện (về nhà, đi chơi với gia đình, đi khám trong ngày, lý do khác) hoặc chuyển viện, hệ thống ghi lượt vắng: thời gian rời, thời gian dự kiến trở lại, lý do, người đón, người bàn giao, có mang thuốc hay không. Với nội trú, ngày vắng tính phí như ngày lưu trú và giường được giữ; lượt vắng kéo dài tới CFG-M02-05 ngày thì Quản lý viện được báo một lần và có thể giải phóng giường. Với bán trú, buổi vắng có báo, vắng không báo tính theo hai tỷ lệ của CFG-M02-05.

**Why this priority**: Tạm vắng ảnh hưởng chi phí và giường trống (21: "Tạm vắng có chính sách tính phí khác nhau"); cần hợp đồng và giường có trước.

**Independent Test**: Cho một người nội trú về nhà 5 ngày, một người nằm viện 35 ngày; kiểm tra dữ liệu ngày lưu trú cung cấp cho 010, trạng thái giường, thông báo ở ngày 30 và lệnh giải phóng giường.

**Acceptance Scenarios**:

1. **Given** A (Nội trú dài hạn) Đang lưu trú ở G1, **When** hành chính "Cho tạm vắng" loại "Về nhà" với người đón thuộc danh sách được phép đón (feature 012), người bàn giao, rời 10:00 ngày 01/11, dự kiến trở lại 18:00 ngày 05/11, **Then** lượt vắng được tạo, G1 chuyển Đang giữ chỗ (người vắng) (feature 003), A chuyển Tạm vắng (feature 001).
2. **Given** A vắng từ 01/11 đến 05/11, **When** feature 010 lấy dữ liệu ngày lưu trú, **Then** mỗi ngày là ngày vắng tham chiếu lượt vắng và tính phí như ngày lưu trú (BR-M02-06, DBR-15, Q-306).
3. **Given** A cần ở nhà thêm, **When** hành chính "Gia hạn dự kiến trở lại" tới 18:00 ngày 07/11 kèm lý do, **Then** thời điểm mới được lưu cùng lịch sử, mốc cảnh báo quá hạn (BR-M01-01, feature 001) tính lại.
4. **Given** C (Nội trú dài hạn) chuyển viện ngày 01/11, CFG-M02-05 là 30 ngày, **When** tới ngày vắng thứ 30, **Then** Quản lý viện được báo một lần (mức Trung bình); hệ thống không tạo yêu cầu, giường vẫn giữ (BR-M02-07).
5. **Given** Quản lý viện đã được báo về C, **When** Quản lý viện thực hiện "Giải phóng giường" kèm lý do ngày 03/12, **Then** feature 003 đóng phân bổ, giường chuyển Chờ sẵn sàng (BR-M03-09); từ ngày 03/12 ngày vắng của C không tính phí lưu trú; khi C trở về, hành chính phân bổ giường mới (BR-M03-19).
6. **Given** gia đình C xin giảm phí cho đợt nằm viện, **When** Quản lý viện đồng ý, **Then** Hành chính lập khoản điều chỉnh có duyệt ở feature 010; dữ liệu ngày vắng không đổi.
7. **Given** A được "Ghi nhận trở về" lúc 16:00 ngày 05/11, **When** lưu, **Then** lượt vắng ghi thời điểm về, G1 chuyển lại Đang sử dụng, ngày 05/11 vẫn là ngày vắng (FR-058).
8. **Given** người bán trú E báo vắng trước CFG-M02-06 (mặc định \[24 giờ\]) cho buổi 06/10, **When** hành chính ghi nhận báo vắng, **Then** trạng thái có mặt ngày 06/10 là "Vắng có báo", tỷ lệ 0%; **Given** E không báo và quá CFG-M02-07 chưa điểm danh, **Then** "Vắng không báo" (feature 005), tỷ lệ 50% (CFG-M02-05).

---

### User Story 7 - Kết thúc lưu trú chỉ hoàn tất khi đủ danh sách điều kiện bắt buộc (Priority: P2)

Khi người cao tuổi hết hợp đồng, xuất viện, chuyển cơ sở hoặc chấm dứt hợp đồng, hành chính lập hồ sơ kết thúc lưu trú với trường hợp, ngày kết thúc, lý do. Hệ thống hiển thị danh sách điều kiện bắt buộc: chốt chi phí, hoàn trả đồ gửi, hoàn trả thuốc gia đình gửi, không còn cảnh báo/sự cố mở, bàn giao người cao tuổi; hệ thống tự kiểm tra từng điều kiện. Chỉ khi mọi điều kiện đạt (hoặc có ngoại lệ Quản lý viện duyệt) thì lệnh "Kết thúc lưu trú" mới được thực hiện; khi đó hợp đồng được xử lý, giường giải phóng, lịch tương lai hủy.

**Why this priority**: Là điểm kết thúc của hành trình lưu trú (BF-10); thiếu kiểm tra sẽ để sót đồ gửi, thuốc, chi phí chưa chốt.

**Independent Test**: Lập hồ sơ kết thúc cho một người còn 1 đồ gửi, 1 thuốc gửi, 1 cảnh báo mở; kiểm tra lệnh bị chặn với đủ lý do; lần lượt xử lý từng điều kiện; thử một ngoại lệ có duyệt.

**Acceptance Scenarios**:

1. **Given** A Đang lưu trú, **When** hành chính lập hồ sơ kết thúc lưu trú trường hợp "Xuất viện", ngày kết thúc 30/11, lý do, **Then** hệ thống tạo danh sách điều kiện kết thúc với trạng thái từng điều kiện và căn cứ (ví dụ "còn 1 đồ gửi: Điện thoại").
2. **Given** A còn 1 đồ gửi đang giữ và 1 cảnh báo mở, **When** hành chính thực hiện "Kết thúc lưu trú", **Then** hệ thống từ chối và liệt kê cả hai điều kiện chưa đạt trong một lần (5.6).
3. **Given** cảnh báo mở của A là cảnh báo theo dõi không thể đóng trước ngày đi, **When** hành chính lập yêu cầu ngoại lệ cho điều kiện "không còn cảnh báo/sự cố mở" kèm lý do và Quản lý viện duyệt, **Then** điều kiện đó hiển thị "Đạt (ngoại lệ)" kèm người duyệt; các điều kiện khác vẫn phải đạt.
4. **Given** mọi điều kiện đã đạt, **When** hành chính thực hiện "Kết thúc lưu trú" với thời điểm hiệu lực, **Then** trong cùng một lần: A chuyển Kết thúc lưu trú (feature 001), hợp đồng chuyển Kết thúc (nếu ngày kết thúc lưu trú không sớm hơn ngày kết thúc hợp đồng) hoặc Chấm dứt (nếu sớm hơn), phân bổ giường đóng và giường chuyển Chờ sẵn sàng, chỉ về Trống khi được Xác nhận giường sẵn sàng (feature 003, BR-M03-09), mọi lịch tương lai bị hủy (các ngày từ ngày liền sau ngày kết thúc dự kiến không còn là sự kiện tính phí, mốc này được đặt khi lập hồ sơ kết thúc, FR-066; ngày kết thúc vẫn được tính phí, FR-074), tài khoản người thân khóa sau CFG-M01-04 (feature 012).
5. **Given** hồ sơ kết thúc lưu trú của A với ngày kết thúc dự kiến 30/11 vừa được lập, **When** hệ thống xử lý, **Then** các ngày từ 01/12 không còn là sự kiện tính phí của A và bảng kỳ cuối nháp tính đến 30/11 được tạo; điều kiện "chi phí đã chốt" là Chưa đạt cho tới khi Quản lý viện chốt kỳ cuối; **When** hành chính dời ngày kết thúc dự kiến sang 05/12 sau khi kỳ cuối đã chốt, **Then** điều kiện trở về Chưa đạt, các ngày tới 05/12 lại là sự kiện tính phí, và chênh lệch được xử lý bằng khoản điều chỉnh mang dấu "ảnh hưởng kết thúc lưu trú"; điều kiện Đạt lại khi khoản đó được chốt (FR-066). **Given** kỳ cuối của A đã chốt đến 30/11 và ngày kết thúc không đổi, **When** sáng 30/11 A dùng một liều thuốc nguồn viện, **Then** hành chính lập khoản cho liều đó ở bảng bổ sung và điều kiện "chi phí đã chốt" vẫn Đạt (feature 010 FR-029, Q-134).
6. **Given** ngày kết thúc dự kiến của A là 30/11 và tới hết 30/11 vẫn còn đồ gửi chưa trả nên lệnh chưa thực hiện được, **When** Bộ lập lịch chạy ngày 01/12, **Then** hồ sơ kết thúc mang dấu "quá ngày dự kiến", ngày 01/12 là sự kiện tính phí để hành chính lập khoản, điều kiện "chi phí đã chốt" về Chưa đạt, hành chính được nhắc đặt ngày mới; **When** hành chính đặt ngày kết thúc mới 03/12, **Then** tính phí dừng sau 03/12 và kỳ cuối được tính lại tới 03/12 (FR-066a).
7. **Given** điều kiện "bàn giao người cao tuổi", **When** hành chính ghi nhận người nhận (người thân hoặc cơ sở tiếp nhận), thời điểm, nhân viên bàn giao, **Then** điều kiện đạt.
8. **Given** người đại diện của A, **When** xem cổng người thân, **Then** thấy tiến trình kết thúc lưu trú và các việc còn lại liên quan gia đình (nhận đồ gửi, thuốc gửi), không có thao tác thay đổi.
9. **(Bổ sung, CHK039)** **Given** B có hợp đồng ngắn ngày kết thúc 20/10, **When** hành chính lập hồ sơ kết thúc trường hợp "Hết hợp đồng" với ngày kết thúc dự kiến 20/10 và thực hiện "Kết thúc lưu trú" trong ngày 20/10 khi đủ điều kiện, **Then** hợp đồng chuyển Kết thúc (không phải Chấm dứt) và không mang dấu "quá hạn hợp đồng"; **Given** bác sĩ lập hồ sơ kết thúc trường hợp "Chuyển cơ sở" cho A vì lý do y tế, **When** thiếu nơi chuyển đến, **Then** hệ thống từ chối; **When** có nơi chuyển đến và điều kiện "bàn giao người cao tuổi" ghi người nhận là cơ sở tiếp nhận, thời điểm, nhân viên bàn giao, **Then** điều kiện (e) Đạt (FR-062, FR-063).

---

### User Story 8 - Ghi nhận qua đời và hoàn thành danh sách việc bắt buộc sau qua đời (Priority: P2)

Khi người cao tuổi qua đời, người có thẩm quyền (feature 001 FR-047b) ghi nhận thời điểm, địa điểm, người phát hiện, người xác nhận, thông tin nguyên nhân nếu đã xác định. Lệnh không bị chặn bởi đồ gửi, chi phí hay sự cố. Hệ thống ngay lập tức: chấm dứt hợp đồng, giải phóng giường, hủy lịch tương lai, dừng tính phí (các ngày sau thời điểm qua đời không là sự kiện tính phí, FR-070), thông báo người liên hệ chính; đồng thời mở một danh sách việc bắt buộc sau qua đời (xử lý đồ gửi, hoàn trả thuốc gửi, chốt chi phí, xử lý cảnh báo/sự cố mở) và nhắc hành chính tới khi hoàn thành để đóng hồ sơ lưu trú.

**Why this priority**: Là sự kiện nhạy cảm, cần thông tin chính xác và không được để gia đình nhận các thông báo, chi phí sai sau thời điểm mất.

**Independent Test**: Ghi nhận qua đời cho một người còn đồ gửi, thuốc gửi, chi phí chưa chốt; kiểm tra các tác động tức thời, danh sách việc, nhắc việc và việc đóng hồ sơ.

**Acceptance Scenarios**:

1. **Given** A Đang lưu trú, **When** bác sĩ "Ghi nhận qua đời" với thời điểm 03:20 ngày 12/11, địa điểm "Phòng P201", người phát hiện (nhân viên chăm sóc trực), người xác nhận (bác sĩ), nguyên nhân "chưa xác định", **Then** A chuyển Qua đời (feature 001); hợp đồng chuyển Chấm dứt với lý do "Qua đời"; giường giải phóng (feature 003); lịch công việc, liều thuốc, suất ăn sau 03:20 bị hủy; người liên hệ chính được thông báo ở mức Khẩn cấp (feature 009, Q-97); các ngày sau thời điểm qua đời không còn là sự kiện tính phí (FR-070).
2. **Given** A còn đồ gửi, thuốc gửi và chi phí kỳ chưa chốt, **When** lệnh được thực hiện, **Then** lệnh không bị chặn và danh sách việc sau qua đời được tạo với ba mục "Chưa hoàn thành" kèm căn cứ.
3. **Given** danh sách việc sau qua đời còn mục chưa hoàn thành, **When** mỗi chu kỳ CFG-M02-09 (đề xuất, mặc định \[1 ngày\]) trôi qua, **Then** hành chính được nhắc; **When** mọi mục hoàn thành, **Then** hồ sơ lưu trú của A chuyển "Đã đóng" và việc nhắc dừng.
4. **Given** nguyên nhân tử vong được xác định sau đó, **When** bác sĩ bổ sung, **Then** thông tin được ghi dưới dạng đính chính bản ghi qua đời (feature 000), bản gốc giữ nguyên.
5. **Given** A đang Điều trị tại bệnh viện và mất tại bệnh viện, **When** hành chính ghi nhận qua đời kèm bản scan giấy báo tử (feature 001 FR-047b), **Then** địa điểm ghi tên bệnh viện, lượt vắng đang mở được đóng tại thời điểm qua đời.
6. **Given** điều dưỡng, **When** cố ghi nhận qua đời, **Then** hệ thống từ chối (Permission Matrix dòng "Kết thúc lưu trú, qua đời": BS T, HC T).

---

### User Story 9 - Quản lý viện quản lý danh mục dịch vụ và phiên bản đơn giá (Priority: P3)

Dịch vụ (chăm sóc, phục hồi, hoạt động, đưa đi khám, tiêm, dịch vụ khác) có tên, đơn vị tính, trạng thái. Đơn giá theo phiên bản có ngày hiệu lực; đổi giá thì tạo phiên bản mới, không sửa phiên bản đã áp dụng. Hợp đồng ghi lại đơn giá khi ký và giữ nguyên tới khi có phụ lục; dịch vụ phát sinh ngoài hợp đồng lấy đơn giá hiệu lực tại ngày phát sinh.

**Why this priority**: Cần cho lập hợp đồng và chi phí, nhưng là danh mục ít thay đổi; có thể khởi tạo trước bằng dữ liệu mẫu.

**Independent Test**: Tạo dịch vụ, tạo hai phiên bản đơn giá liên tiếp, thử tạo phiên bản chồng khoảng, thử sửa phiên bản đã áp dụng.

**Acceptance Scenarios**:

1. **Given** dịch vụ "Đưa đi khám" đơn giá 300.000 đồng/lần từ 01/01, **When** Quản lý viện tạo phiên bản 350.000 đồng từ 01/12, **Then** phiên bản cũ tự kết thúc hiệu lực ngày 30/11; chi phí phát sinh ngày 30/11 dùng 300.000 đồng, ngày 01/12 dùng 350.000 đồng (BR-M11-02).
2. **Given** phiên bản đơn giá đã được một chi phí hoặc hợp đồng tham chiếu, **When** Quản lý viện cố sửa đơn giá hay ngày hiệu lực, **Then** hệ thống chặn; chỉ được tạo phiên bản mới.
3. **Given** hai phiên bản của cùng dịch vụ, **When** tạo phiên bản có khoảng hiệu lực chồng nhau, **Then** hệ thống chặn (DBR-08).
4. **Given** hợp đồng Hiệu lực của A ký với giá tháng 12.000.000 đồng và dịch vụ phục hồi 200.000 đồng/buổi trong hợp đồng, **When** Quản lý viện tạo phiên bản giá tháng 13.000.000 đồng và giá phục hồi 250.000 đồng từ 01/01, **Then** chi phí của A từ 01/01 vẫn tính 12.000.000 đồng và 200.000 đồng/buổi; một lần "Đưa đi khám" (không thuộc hợp đồng của A) ngày 02/01 tính theo phiên bản hiệu lực ngày 02/01; muốn áp giá mới cho A thì phải có phụ lục (FR-036).
5. **Given** dịch vụ đã được lịch sử tham chiếu, **When** Quản lý viện muốn bỏ, **Then** chỉ có "Ngừng hiệu lực"; dịch vụ ngừng hiệu lực không chọn được cho hợp đồng mới hoặc yêu cầu thay đổi mới.
6. **Given** thuốc X chưa có phiên bản đơn giá nào và có khoản chi phí "thiếu đơn giá" ngày 05/10, **When** Quản lý viện tạo phiên bản cho X hiệu lực từ 01/10, **Then** phiên bản được tạo và feature 010 tự tính lại khoản đó. **When** X đã có phiên bản từ 15/10 và Quản lý viện tạo phiên bản hiệu lực từ 01/10 không có ngày kết thúc, **Then** phiên bản mới chỉ được hiệu lực tới 14/10; nếu phải chồng lên phiên bản 15/10 thì bị chặn (FR-035, Q-135).

---

### Edge Cases

- **Đánh giá đầu vào quá hạn khi đang chờ lâu**: người trên danh sách chờ quá CFG-M01-02 kể từ lần đánh giá gần nhất thì điều kiện "đánh giá" trong danh sách điều kiện tiếp nhận hiển thị "Chưa đạt – cần đánh giá lại" (feature 001 FR-034a); điểm ưu tiên vẫn tính theo mức chăm sóc hiện hành.
- **Mức chăm sóc thay đổi khi người đó đang trên danh sách chờ hoặc đang có hợp đồng Nháp/Chờ ký** (đánh giá lại ở trạng thái Đang tiếp nhận, feature 001 FR-035): hồ sơ chờ nhận mức mới ngay; hợp đồng Nháp được hành chính sửa; hợp đồng Chờ ký phải "Trả về nháp"; hệ thống cảnh báo khi mức trên hợp đồng khác mức hiện hành. **(Bổ sung, 2026-10-06, Q-300)** Hợp đồng đã Hiệu lực trước khi có đánh giá đầu vào, rồi Bác sĩ chọn mức khác: Hành chính được báo (FR-025b), lập yêu cầu đổi mức chăm sóc.
- **Người cao tuổi vào ở muộn hoặc muốn vào sớm so với ngày bắt đầu hợp đồng**: vào muộn thì phí nội trú vẫn tính từ ngày bắt đầu, các ngày đó mang dấu "chưa vào ở" (FR-074); vào sớm thì lệnh Hoàn tất tiếp nhận bị chặn cho tới khi phụ lục đổi ngày bắt đầu được áp dụng (FR-075).
- **Hai giường trống cùng lúc cùng phù hợp một người**: một hồ sơ chờ chỉ ở Đã liên hệ với đúng một giường; khi E đã Đã liên hệ với G1, E không còn trong danh sách phù hợp của G2.
- **Giường trống có phân bổ tương lai** (feature 003): không báo hành chính.
- **Gia đình từ chối giường được giữ chỗ nhưng vẫn muốn chờ**: hành chính ghi nhận "Từ chối giường này" kèm lý do; hồ sơ về Đang chờ, giữ ngày đăng ký và dấu Ưu tiên, giường được trả về Trống và hành chính chọn người tiếp theo. Chỉ khi gia đình không tiếp tục chờ thì hồ sơ chuyển Từ chối, kéo theo Hủy tiếp nhận hồ sơ người cao tuổi (FR-002); nếu gia đình quay lại sau đó thì lập hồ sơ mới liên kết hồ sơ cũ (feature 001 FR-004).
- **Người trên danh sách chờ đăng ký bán trú**: BR-M02-01 chỉ kích hoạt theo giường; hồ sơ chờ bán trú được hành chính xét thủ công khi khu nghỉ còn chỗ (feature 003 FR-039).
- **Tạm vắng chuyển thành nằm viện** (Tạm vắng → Điều trị tại bệnh viện): lượt vắng về nhà đóng tại thời điểm chuyển viện, lượt vắng loại "Bệnh viện" mở từ thời điểm đó, đếm ngày vắng của dòng "Bệnh viện" bắt đầu lại từ 1; giữ giường nối tiếp không gián đoạn.
- *(Bỏ theo Q-395)* Không còn trường hợp loại vắng không có dòng chính sách.
- **Vắng trong ngày không qua đêm** (đi khám 8:00–11:00): tính là một ngày vắng theo FR-058, tính phí như ngày lưu trú.
- **Phụ lục có ngày hiệu lực rơi vào giữa một lượt vắng**: ngày vắng tính theo giá mới từ ngày hiệu lực của phụ lục.
- **Yêu cầu thay đổi lưu trú Đã duyệt khi người cao tuổi kết thúc lưu trú hoặc qua đời trước ngày hiệu lực**: yêu cầu chuyển "Áp dụng không thành" (feature 000 FR-038), phụ lục chuyển Không áp dụng.
- **Người cao tuổi vẫn ở viện sau ngày kết thúc dự kiến** vì còn điều kiện chưa đạt: hồ sơ kết thúc mang dấu "quá ngày dự kiến", các ngày sau đó tiếp tục là sự kiện tính phí, hành chính phải đặt ngày kết thúc mới trước khi thực hiện lệnh (FR-066a).
- **Kết thúc lưu trú khi đang Tạm vắng hoặc Điều trị tại bệnh viện**: lượt vắng đóng tại thời điểm kết thúc; điều kiện "bàn giao người cao tuổi" ghi nhận người đã đón là người nhận.
- **Qua đời trong lúc đang có hồ sơ kết thúc lưu trú chưa hoàn tất**: hồ sơ kết thúc lưu trú chuyển Đã hủy với lý do "Qua đời"; các điều kiện chưa đạt chuyển sang danh sách việc sau qua đời.
- **Ghi nhận qua đời với thời điểm trong quá khứ** (phát hiện muộn): khoản chi phí đã lập, công việc, liều thuốc sau thời điểm qua đời bị hủy theo feature sở hữu; bản ghi đã xác nhận sau thời điểm đó được đánh dấu để rà soát, không tự xóa.
- **Hai lệnh gần như đồng thời trên cùng một hợp đồng hoặc hồ sơ chờ** (ví dụ duyệt hai yêu cầu, hoặc hai hành chính cùng "Đã liên hệ"): chỉ lệnh đến trước được áp dụng; lệnh sau được kiểm tra lại trên trạng thái mới.
- **Hợp đồng đã ký nhưng người cao tuổi Hủy tiếp nhận trước khi vào ở**: hợp đồng Hiệu lực chuyển Chấm dứt với lý do "Hủy tiếp nhận"; nếu đã qua ngày bắt đầu hợp đồng thì phí "chưa vào ở" tới hết ngày hủy được giữ, miễn giảm chỉ qua khoản điều chỉnh có duyệt (FR-075a); tiền cọc đã thu được Kế toán hoàn theo feature 017 FR-015a; Hủy tiếp nhận không bị chặn vì cọc chưa hoàn.
- **Qua đời khi đang Hoạt động bên ngoài** (CHK038): không có lượt vắng nào để đóng; mọi tác động khác của FR-070 giữ nguyên, địa điểm ghi nơi xảy ra.
- **Qua đời hoặc kết thúc lưu trú khi yêu cầu ngoại lệ kết thúc còn Chờ duyệt** (CHK038): yêu cầu ngoại lệ được hệ thống chuyển Hủy với lý do là trạng thái cuối tương ứng. *(Phần "chờ quyết định giữ giường" bỏ theo Q-395.)*
- *(Bỏ theo Q-395)* Không còn dòng chính sách "Quản lý quyết định".
- **Bộ lập lịch bỏ lỡ một hoặc nhiều ngày** (CHK036): các việc theo ngày được chạy bù cho từng ngày bị lỡ, theo thứ tự ngày (FR-077).

## Requirements *(mandatory)*

### Functional Requirements

Mọi yêu cầu dưới đây kế thừa feature 000: nhóm dữ liệu (mục 1.5), lý do bắt buộc cho lệnh nhóm 2, đính chính cho bản ghi đã xác nhận, nhật ký cho mọi thay đổi, tham số theo mã CFG, vòng đời yêu cầu phê duyệt, nguyên tắc "hoặc toàn bộ, hoặc không" khi một lệnh có nhiều tác động. Phân nhóm dữ liệu của feature này:

| Dữ liệu | Nhóm (1.5) | Thao tác được phép |
| --- | --- | --- |
| Dịch vụ | 1 – Danh mục | Tạo, sửa, Ngừng hiệu lực (Quản lý viện) |
| Phiên bản đơn giá | 1 – Danh mục, theo phiên bản | Tạo phiên bản mới; không sửa phiên bản đã được tham chiếu (6.4, DBR-08) |
| Chính sách phí khi vắng (số ngày báo Quản lý viện, tỷ lệ bán trú; Q-395) | 1 – Tham số CFG-M02-05 | Cấu hình (Quản lý viện, feature 000) |
| Lượt đăng ký tiếp nhận | 2 | Lập; lệnh "Cập nhật lượt đăng ký" kèm lý do khi Đang xử lý hoặc Đang chờ (FR-001); chuyển trạng thái qua lệnh (mục A) |
| Hồ sơ chờ | 2 | Chỉ qua lệnh ở bảng mục B |
| Hợp đồng | 2 | Sửa chỉ ở Nháp; còn lại qua lệnh ở bảng mục C; không sửa khi Hiệu lực |
| Đặt cọc | 2 – trạng thái dẫn xuất từ feature 017 | Không có lệnh ở spec này; giao dịch thu cọc và sửa sai (giao dịch điều chỉnh có duyệt, Q-385) thuộc feature 017 |
| Yêu cầu thay đổi lưu trú | 2 – Yêu cầu phê duyệt (feature 000) | Theo bảng mục F |
| Phụ lục hợp đồng | 2 | Chỉ phát sinh từ yêu cầu đã duyệt; không sửa |
| Lượt vắng | 2 khi đang mở; bất biến khi đã đóng | Mở, gia hạn dự kiến trở lại, đóng qua lệnh; bản đã đóng chỉ đính chính |
| Ngày khu bán trú nghỉ | 2 | Khai báo, hủy khai báo (Hành chính, có lý do); khai báo cho ngày đã qua bắt buộc lý do (FR-060a) |
| Giải phóng giường khi vắng | Lệnh trên lượt vắng | Quản lý viện; ghi nhật ký (Q-395) |
| Hồ sơ kết thúc lưu trú, danh sách việc sau qua đời | 2 | Theo bảng mục H, I |
| Bản ghi qua đời, bàn giao người cao tuổi | 3 | Chỉ ghi thêm; đính chính |

#### A. Đăng ký tiếp nhận và danh sách điều kiện tiếp nhận

- **FR-001**: Hành chính MUST lập được lượt đăng ký tiếp nhận cho một hồ sơ người cao tuổi ở trạng thái Đang tiếp nhận (feature 001), gồm: ngày đăng ký, người liên hệ, nhu cầu, loại lưu trú mong muốn, mức chăm sóc dự kiến, ngày mong muốn vào ở, ghi chú. Mỗi hồ sơ người cao tuổi MUST có tối đa một lượt đăng ký ở trạng thái Đang xử lý hoặc Đang chờ. Thông tin của lượt đăng ký MUST chỉ thay đổi bằng lệnh "Cập nhật lượt đăng ký", kèm lý do, khi lượt ở Đang xử lý hoặc Đang chờ; lệnh sửa được người liên hệ, nhu cầu, loại lưu trú mong muốn, mức chăm sóc dự kiến, ngày mong muốn vào ở, ghi chú. Ngày đăng ký MUST NOT sửa được sau khi lượt đã có hồ sơ chờ, vì là căn cứ của điểm thời gian chờ (FR-009). Lượt ở Đã tiếp nhận, Đã hủy MUST NOT sửa (CHK004, CHK027). *(Nguồn: 6.1, UC-09, 1.5 nhóm 2)* **(Bổ sung 2026-10-18, Q-356)** Hành chính MUST ghi được ý kiến của chính người cao tuổi về việc vào ở trên lượt đăng ký: Đồng ý / Không đồng ý / Không bày tỏ được, kèm nguồn (feature 001 FR-023g), người ghi, thời điểm, ghi chú. Ý kiến MUST NOT bị sửa; ý kiến mới thay thế ý kiến cũ, ý kiến cũ vẫn tra cứu được.
- **FR-002**: Lượt đăng ký MUST có trạng thái: Đang xử lý → Đang chờ (khi có hồ sơ chờ) → Đã tiếp nhận / Đã hủy; Đang chờ → Đang xử lý khi hồ sơ chờ chuyển Đã tiếp nhận. Lượt đăng ký MUST chuyển Đã tiếp nhận khi người cao tuổi Hoàn tất tiếp nhận và Đã hủy khi người cao tuổi Hủy tiếp nhận (feature 001). Khi hành chính chuyển hồ sơ chờ sang Từ chối hoặc Hủy chờ, hệ thống MUST, trong cùng một lần với lệnh đó: chuyển lượt đăng ký sang Đã hủy và thực hiện lệnh "Hủy tiếp nhận" (feature 001) cho người cao tuổi với cùng lý do và người thực hiện, kéo theo các tác động của lệnh đó (hợp đồng Nháp/Chờ ký chuyển Đã hủy; phân bổ tương lai và giữ chỗ giường bị hủy, feature 003). Nếu "Hủy tiếp nhận" không thực hiện được (ví dụ người cao tuổi không còn ở Đang tiếp nhận), lệnh trên hồ sơ chờ MUST bị từ chối. Khi hồ sơ chờ chuyển Hủy chờ do chính lệnh Hủy tiếp nhận từ feature 001, hệ thống MUST NOT kích hoạt lại Hủy tiếp nhận. *(Nguồn: 6.1, 6.2, 5.6; Clarification 2026-09-25, đề xuất Q-29)*
- **FR-003**: Hệ thống MUST hiển thị tiến trình của lượt đăng ký theo các bước 6.1 (Đăng ký → Thu thập thông tin → Đánh giá → Xác định lưu trú → Xác định chăm sóc → Xác định dịch vụ → Kiểm tra điều kiện → Tiếp nhận), mỗi bước suy ra từ dữ liệu đã có (hồ sơ, lần đánh giá, hợp đồng), không nhập tay trạng thái bước. *(Nguồn: 6.1, 1.3)*
- **FR-004**: Hệ thống MUST cung cấp danh sách điều kiện tiếp nhận cho mỗi người Đang tiếp nhận, mỗi điều kiện có trạng thái Đạt / Chưa đạt / Không áp dụng và căn cứ: (a) đánh giá đầu vào Đã xác nhận và chưa quá CFG-M01-02 (feature 001); (b) hợp đồng Hiệu lực và thời điểm tiếp nhận không sớm hơn ngày bắt đầu hợp đồng (mục C, FR-075); (c) đặt cọc Đã đáp ứng hoặc Không yêu cầu, theo trạng thái do feature 017 cung cấp (mục D); (d) với nội trú: có phân bổ giường (feature 003); (e) **(bổ sung, 2026-10-06, Q-300)** mức chăm sóc của hợp đồng Hiệu lực trùng mức chăm sóc hiện hành (feature 001); chưa có mức hiện hành thì Chưa đạt; (f) **(bổ sung, 2026-10-11, Q-343)** có đúng một người liên hệ chính và ít nhất một người đại diện có quan hệ Hiệu lực (DBR-02, feature 012 FR-003). Hồ sơ cơ bản đầy đủ đã được bảo đảm bởi trường bắt buộc khi lập hồ sơ (feature 001), nên không là điều kiện riêng. Feature 001 MUST dùng đúng danh sách này khi kiểm tra lệnh "Hoàn tất tiếp nhận". *(Nguồn: 5.6, UC-08, BR-M02-22, DBR-02, Q-343)*
- **FR-004a**: **(Bổ sung 2026-10-18, Q-356)** Ý kiến của người cao tuổi về việc vào ở (FR-001) MUST NOT là điều kiện của FR-004. Danh sách điều kiện MUST hiển thị ý kiến hiện hành kèm nguồn. Khi Hoàn tất tiếp nhận (feature 001) mà lượt đăng ký chưa có ý kiến, hệ thống MUST cảnh báo người thực hiện (lệnh vẫn thực hiện được); khi ý kiến hiện hành là "Không đồng ý", lệnh MUST bắt buộc lý do và lý do được lưu cùng lịch sử trạng thái. **(Làm rõ, Q-361)** Lý do này là lý do của lệnh (feature 001 FR-046), nhập sau khi hệ thống hiển thị ý kiến "Không đồng ý"; không có trường lý do riêng. *(Nguồn: 6.1, Q-356, Q-361; Luật Người cao tuổi 2009 Điều 3)*
- **FR-005**: Hệ thống MUST cảnh báo trên danh sách điều kiện khi mức chăm sóc hoặc loại lưu trú trên hợp đồng khác mức chăm sóc hiện hành hoặc loại lưu trú của lượt đăng ký/phân bổ giường. Lệch mức chăm sóc với hợp đồng Hiệu lực còn làm điều kiện (e) của FR-004 Chưa đạt; lệch loại lưu trú chỉ cảnh báo.
- **FR-006**: Chỉ Hành chính MUST lập và cập nhật lượt đăng ký; Quản lý viện MUST xem được; người đại diện MUST xem được tiến trình của người mình đại diện qua cổng người thân. *(Nguồn: 4.4 dòng "Tiếp nhận, hợp đồng, đặt cọc": QL X, HC T, NT X)*

#### B. Danh sách chờ và dấu ưu tiên *(sửa 2026-10-29, Q-394)*

- **FR-007**: Hành chính MUST tạo được hồ sơ chờ từ lượt đăng ký Đang xử lý, gồm: ngày đăng ký (lấy từ lượt đăng ký), nhu cầu, loại lưu trú, mức chăm sóc, dấu Ưu tiên và lý do (Q-394), trạng thái. Mỗi người cao tuổi MUST có tối đa một hồ sơ chờ chưa ở trạng thái cuối. Trên hồ sơ chờ, chỉ dấu Ưu tiên đổi được, bằng lệnh "Đánh dấu ưu tiên" kèm lý do; ngày đăng ký, nhu cầu, loại lưu trú theo lượt đăng ký, mức chăm sóc theo FR-008 (CHK004). Khi hồ sơ người cao tuổi có liên kết tới một hồ sơ cũ ở Kết thúc lưu trú (feature 001 FR-004), hệ thống MUST hiển thị "từng lưu trú tại viện" để hành chính cân nhắc đánh dấu Ưu tiên; hệ thống MUST NOT tự đánh dấu (Q-307). *(Nguồn: 6.2, 3.2 HO_SO_CHO)*
- **FR-008**: Mức chăm sóc của hồ sơ chờ MUST lấy từ mức chăm sóc hiện hành của người cao tuổi nếu đã có đánh giá được chấp nhận (feature 001); nếu chưa, lấy mức chăm sóc dự kiến của lượt đăng ký và hiển thị "chưa đánh giá". Khi mức chăm sóc hiện hành thay đổi, hồ sơ chờ MUST nhận mức mới. *(Nguồn: 6.2)*
- **FR-009**: **(Sửa, 2026-10-29, Q-394)** Hành chính MUST thực hiện được lệnh "Đánh dấu ưu tiên" (đặt hoặc gỡ dấu) trên hồ sơ chờ chưa ở trạng thái cuối, bắt buộc lý do; mỗi lần MUST ghi nhật ký (feature 000) gồm người, lý do, thời điểm, giá trị trước và sau. Hệ thống MUST NOT tính điểm. *(Nguồn: 6.2, BR-M02-10, Q-394)*
- **FR-010**: **(Sửa, 2026-10-29, Q-394)** Danh sách phù hợp (FR-012) MUST xếp hồ sơ có dấu Ưu tiên trước, trong mỗi nhóm theo ngày đăng ký, rồi thời điểm tạo hồ sơ chờ. *(Nguồn: BR-M02-01, BR-M02-10, Q-394)*
- **FR-011**: *(Bỏ theo Q-394)* Không có đề nghị điều chỉnh điểm.
- **FR-012**: Khi một giường chuyển Trống, không có phân bổ tương lai và không mang dấu "chờ chuyển người" (feature 003 FR-013b, FR-014; giường Chờ sẵn sàng chưa được tính là Trống), hoặc khi dấu đó được gỡ trên một giường đang Trống và không có phân bổ tương lai, hệ thống MUST lọc hồ sơ chờ ở trạng thái Đang chờ thỏa đồng thời: loại lưu trú thuộc loại hình được phục vụ của loại phòng; mức chăm sóc thuộc danh sách mức được phép của phòng; giới tính phù hợp chính sách giới tính của phòng; phòng không đang chịu chặn cách ly; hồ sơ chưa từng được liên hệ và từ chối/hết hạn với chính giường này trong lượt trống hiện tại. Kết quả MUST sắp theo FR-010 (hồ sơ Ưu tiên trước, rồi ngày đăng ký, rồi thời điểm tạo hồ sơ chờ; Q-394). "Lượt trống hiện tại" của một giường bắt đầu khi giường về Trống và kết thúc khi một phân bổ trên giường bắt đầu hiệu lực, hoặc giường chuyển Đang bảo trì, Tạm ngừng sử dụng, Không sử dụng; khoảng giường Đang giữ chỗ cho hồ sơ chờ rồi về lại Trống vẫn thuộc cùng lượt đó (CHK015). *(Nguồn: BR-M02-01, BR-M02-10, BR-M03-06, feature 003 FR-018; dấu "chờ chuyển người": Q-235)*
- **FR-013**: **(Sửa, 2026-10-06, Q-307)** Hệ thống MUST báo hành chính (feature 009) khi có giường thỏa điều kiện ở FR-012 và hành chính MUST xem được toàn bộ danh sách hồ sơ phù hợp đã lọc, sắp theo FR-012, kèm dấu Ưu tiên và lý do. Hệ thống MUST NOT đề xuất, chọn sẵn hay giới hạn số hồ sơ; hành chính tự chọn người để liên hệ. Nếu không có hồ sơ phù hợp, thông báo MUST ghi "không có người phù hợp" cho giường đó. *(Nguồn: BR-M02-01, UC-10, Q-307)*
- **FR-014**: Hành chính MUST thực hiện được lệnh "Ghi nhận đã liên hệ" cho một hồ sơ Đang chờ với một giường Trống cụ thể mà hồ sơ đó thỏa FR-012; hồ sơ chuyển Đã liên hệ, giường chuyển Đang giữ chỗ (hồ sơ chờ) với hạn = thời điểm liên hệ + CFG-M02-02 (mặc định \[48 giờ\]) (feature 003). Mỗi hồ sơ chờ MUST giữ tối đa một giường tại một thời điểm. Nếu hành chính chọn hồ sơ không đứng đầu danh sách phù hợp của giường đó (trừ các hồ sơ đứng trước đã được liên hệ, từ chối hoặc hết hạn trong lượt trống hiện tại), lý do MUST bắt buộc và được lưu để bảo đảm công bằng. *(Nguồn: BR-M02-02, BR-M02-10)*
- **FR-015**: Khi quá hạn giữ chỗ mà hồ sơ vẫn Đã liên hệ, Bộ lập lịch hệ thống MUST chuyển hồ sơ về Đang chờ (giữ nguyên ngày đăng ký và dấu Ưu tiên), trả giường về Trống (feature 003), tính lại danh sách phù hợp (FR-012) và báo hành chính (FR-013) cho giường đó. Việc trả giường và trả hồ sơ do một lần chạy của Bộ lập lịch ở feature 003 thực hiện (feature 003 FR-015); feature này không chạy việc thứ hai. *(Nguồn: BR-M02-02, BR-M03-06)*
- **FR-016**: Hồ sơ chờ MUST chuyển Đã tiếp nhận khi người cao tuổi được phân bổ giường (feature 003), bất kể giường đó có phải giường đang giữ hay không; nếu hồ sơ đang giữ một giường khác, giữ chỗ đó MUST kết thúc và giường về Trống. *(Nguồn: 6.2)*
- **FR-017**: Khi hồ sơ chờ không có cập nhật nào (lệnh, thay đổi thông tin, xác nhận còn nhu cầu) trong CFG-M02-03 (mặc định \[30 ngày\]), hệ thống MUST nhắc hành chính xác nhận gia đình còn nhu cầu; lệnh "Xác nhận còn nhu cầu" MUST đặt lại mốc tính. Hệ thống MUST NOT tự hủy hồ sơ chờ vì quá hạn. *(Nguồn: BR-M02-03, CFG-M02-03)*
- **FR-018**: Chỉ Hành chính MUST thao tác và Quản lý viện MUST xem, duyệt danh sách chờ; các vai trò khác, kể cả người thân, MUST NOT xem danh sách chờ. Tình huống đặc biệt (sống một mình, vừa ra viện…) là thông tin hoàn cảnh, không phải thông tin sức khỏe; nó được bảo vệ bằng giới hạn vai trò trên, và lượt xem danh sách chờ không được ghi nhật ký (feature 000 FR-043a) (CHK042). *(Nguồn: 4.4)*

**Bảng trạng thái hồ sơ chờ** *(6.2, BR-M02-01, 02, 03; quyền theo 4.4)*:

| Trạng thái hiện tại | Lệnh / sự kiện | Trạng thái kế tiếp | Ai thực hiện | Điều kiện (chặn nếu không đạt) | Tác động |
| --- | --- | --- | --- | --- | --- |
| (chưa có) | Đưa vào danh sách chờ | Đang chờ | Hành chính | Lượt đăng ký Đang xử lý; người cao tuổi Đang tiếp nhận; chưa có hồ sơ chờ chưa ở trạng thái cuối (FR-007) | Lượt đăng ký chuyển Đang chờ; tính điểm lần đầu |
| Đang chờ | Ghi nhận đã liên hệ (kèm giường) | Đã liên hệ | Hành chính | Giường Trống, không có phân bổ tương lai; hồ sơ thỏa FR-012 với giường đó | Giường Đang giữ chỗ (hồ sơ chờ), hạn CFG-M02-02 (003) |
| Đã liên hệ | Hết hạn giữ chỗ | Đang chờ | Bộ lập lịch | Quá hạn giữ chỗ | Giường về Trống; báo hành chính chọn người tiếp theo (FR-015) |
| Đã liên hệ | Từ chối giường này | Đang chờ | Hành chính | Có lý do | Giường về Trống; báo hành chính chọn người tiếp theo |
| Đang chờ, Đã liên hệ | Phân bổ giường cho người này (003) | Đã tiếp nhận | Hệ thống, khi hành chính phân bổ | — | Kết thúc giữ chỗ; lượt đăng ký về Đang xử lý |
| Đang chờ, Đã liên hệ | Ghi nhận từ chối (gia đình không tiếp tục chờ) | Từ chối | Hành chính | Có lý do; người cao tuổi đang ở Đang tiếp nhận | Giường đang giữ (nếu có) về Trống; lượt đăng ký Đã hủy; Hủy tiếp nhận (001) cùng lý do (FR-002) |
| Đang chờ, Đã liên hệ | Hủy chờ | Hủy chờ | Hành chính; hệ thống khi người cao tuổi Hủy tiếp nhận (001) | Có lý do | Như trên; khi do hệ thống kích hoạt từ Hủy tiếp nhận thì không gọi lại Hủy tiếp nhận |
| Đang chờ | Xác nhận còn nhu cầu | Đang chờ | Hành chính | — | Đặt lại mốc CFG-M02-03 |

Đã tiếp nhận, Từ chối, Hủy chờ là trạng thái cuối.

#### C. Hợp đồng lưu trú

- **FR-019**: Hợp đồng MUST gồm: số hợp đồng (duy nhất), người cao tuổi, loại lưu trú, ngày bắt đầu, ngày kết thúc (bắt buộc với nội trú ngắn ngày; với dài hạn và bán trú là thời hạn hợp đồng), mức chăm sóc, danh sách dịch vụ đăng ký (đánh dấu dịch vụ thuộc gói), phòng/giường hoặc loại phòng (với nội trú), lịch đến theo buổi (với bán trú), người đại diện ký, chính sách chi phí (giá theo tháng / ngày / buổi và phiên bản đơn giá áp dụng), khoản cần đặt cọc hoặc "không yêu cầu", chính sách giữ giường và chính sách phí khi vắng (theo bảng cơ sở hoặc các dòng ghi đè), điều kiện chấm dứt. **(Bổ sung, 2026-10-06, Q-286)** Bán trú không qua đêm: mỗi lịch đến MUST có giờ đến và giờ về trong cùng một ngày (trước 00:00); hệ thống MUST chặn lịch đến vượt qua 00:00. Người bán trú cần ở lại viện qua đêm MUST được ghi bằng nội trú ngắn ngày, với hợp đồng hoặc phụ lục riêng (yêu cầu thay đổi lưu trú loại "đổi loại lưu trú", FR-037) và phân bổ giường (feature 003); khoảng thời gian đó không ghi là bán trú. Cách lập cụ thể cần người vận hành đối chiếu (24.4, Q-286). Người thân ở lại chăm sóc (14.4) không đổi loại hình lưu trú của người cao tuổi. *(Nguồn: 6.3, 3.1–3.3, 15.7; Q-286)* **(Bổ sung 2026-11-28, Q-462)** Kỳ tính phí lưu trú MUST hợp loại lưu trú: nội trú dài hạn chỉ giá tháng; nội trú ngắn ngày giá tháng hoặc giá ngày; bán trú giá tháng hoặc giá buổi; lập, sửa hợp đồng với tổ hợp khác MUST bị chặn 422 `BILLING_PERIOD_NOT_ALLOWED`. Dòng dịch vụ "buổi bán trú" của hợp đồng bán trú MUST có kỳ tính trùng kỳ tính phí của hợp đồng, nếu không thì Gửi ký bị chặn với điều kiện `CONTRACT_DAY_CARE_FEE_MISMATCH`. Dòng phí lưu trú của hợp đồng nội trú MUST có kỳ tính trùng kỳ tính phí của hợp đồng (cùng điều kiện `CONTRACT_RESIDENCY_FEE_MISMATCH` với loại phòng); mỗi loại phòng MAY có phí lưu trú kỳ tháng và kỳ ngày, `UnitPriceApi.residencyFeeServiceOf(loại phòng, kỳ)` tra theo cả hai. Hợp đồng đã Hiệu lực trước Q-462 giữ kỳ cũ.
- **FR-020**: Hợp đồng MUST có vòng đời theo bảng dưới đây; MUST NOT có thao tác "sửa trạng thái". Nội dung hợp đồng MUST chỉ sửa được ở trạng thái Nháp. *(Nguồn: 6.3, BR-M02-09, 1.5)*
- **FR-021**: Lệnh "Ghi nhận đã ký" MUST bắt buộc: ngày ký, người đại diện đã ký (phải là người đại diện hợp lệ của người cao tuổi theo feature 012, DBR-02), bản scan hợp đồng đã ký. Ngày ký MUST không sau hôm nay và không trước ngày lập hợp đồng, sai thì `SIGNED_DATE_INVALID` *(bổ sung 2026-11-25, chủ dự án chọn, như phụ lục FR-043d)*. Với hợp đồng nội trú, lệnh MUST bị chặn nếu người cao tuổi chưa có phân bổ giường (đang hiệu lực hoặc tương lai, feature 003) bắt đầu không muộn hơn ngày bắt đầu hợp đồng. Khi hợp đồng đã Hiệu lực mà phân bổ giường đó bị hủy hoặc đóng trước khi người cao tuổi vào ở, hệ thống MUST cảnh báo trên danh sách điều kiện tiếp nhận và nhắc hành chính mỗi ngày phân bổ lại cho tới khi có phân bổ hợp lệ; phí vẫn tính theo FR-074. *(Nguồn: 6.3, 2.4 "Người đại diện", FR-074; Clarification 2026-09-25, đề xuất Q-28)*
- **FR-022**: Hệ thống MUST NOT cho một người cao tuổi có hai hợp đồng Hiệu lực có khoảng thời gian [ngày bắt đầu, ngày kết thúc] chồng nhau, xét cả ngày kết thúc sau khi áp dụng phụ lục gia hạn; kiểm tra MUST thực hiện ở lệnh "Ghi nhận đã ký" và khi duyệt yêu cầu đổi thời gian. *(Nguồn: BR-M02-08, DBR-06)*
- **FR-023**: Hợp đồng Hiệu lực MUST NOT có bất kỳ thao tác sửa nào; mọi thay đổi MUST đi qua yêu cầu thay đổi lưu trú (mục F) và trở thành phụ lục. *(Nguồn: 6.3, BR-M02-09, DBR-06)*
- **FR-024**: Hệ thống MUST trả lời được "nội dung hợp đồng hiệu lực của người cao tuổi A tại ngày D" = hợp đồng gốc + các phụ lục Đã áp dụng có ngày hiệu lực không muộn hơn D, áp theo thứ tự ngày hiệu lực. Feature 001 (loại lưu trú hiện hành), 003 (giường), 005 (dịch vụ), 010 (đơn giá, chính sách vắng) MUST dùng kết quả này. *(Nguồn: BR-M02-09, 1.3)*
- **FR-025**: **(Bổ sung, 2026-10-06, Q-300)** Loại lưu trú, mức chăm sóc và dịch vụ của hợp đồng MUST do Hành chính chọn theo thỏa thuận với gia đình khi lập hợp đồng; hợp đồng MUST lập được khi người cao tuổi chưa có đánh giá đầu vào Đã xác nhận, khi đó hệ thống hiển thị "chưa đánh giá". Hệ thống MUST cảnh báo khi lập hoặc gửi ký hợp đồng mà người cao tuổi đã có mức chăm sóc hiện hành (feature 001) và mức trên hợp đồng khác mức đó, hoặc dịch vụ/đơn giá không còn hiệu lực tại ngày bắt đầu; cảnh báo không chặn gửi ký, việc chặn nằm ở điều kiện (e) của FR-004. **(Bổ sung, 2026-10-06, Q-297)** Hợp đồng MUST đăng ký đúng một dịch vụ chăm sóc theo mức, ứng với mức chăm sóc trên hợp đồng; thiếu hoặc lệch mức thì MUST NOT gửi ký. *(Nguồn: 6.3, 6.4, BR-M02-22)*
- **FR-025b** *(mới 2026-10-06, Q-300)*: Khi feature 001 báo một lần đánh giá đầu vào được xác nhận có mức chăm sóc khác mức của hợp đồng Nháp, Chờ ký hoặc Hiệu lực của người đó, hệ thống MUST thông báo Hành chính ở mức Trung bình (feature 009, Q-302), kèm mức của đánh giá, mức của hợp đồng và trạng thái hợp đồng. Hành chính xử lý: hợp đồng Nháp thì sửa mức và dịch vụ chăm sóc; Chờ ký thì Trả về nháp rồi sửa; Hiệu lực thì lập yêu cầu thay đổi lưu trú loại đổi mức chăm sóc (FR-037), Hoàn tất tiếp nhận chờ tới khi phụ lục được áp dụng. *(Nguồn: BR-M02-22, BR-M01-09, Q-302; mục 17)*
- **FR-025a**: Hệ thống MUST tự xác định các điều khoản khác chuẩn của hợp đồng Nháp: (a) giá khác phiên bản đơn giá hiện hành tại ngày bắt đầu hợp đồng (FR-036) *(Điều khoản (b) ghi đè chính sách phí vắng bỏ theo Q-395.)* Hợp đồng có ít nhất một điều khoản khác chuẩn MUST được Quản lý viện duyệt qua yêu cầu phê duyệt loại "Duyệt điều khoản hợp đồng" (vòng đời feature 000; nội dung liệt kê từng điều khoản khác chuẩn kèm giá trị chuẩn và giá trị đề xuất, lý do bắt buộc) trước khi "Gửi ký". Trong khi yêu cầu ở Chờ duyệt, nội dung hợp đồng MUST bị khóa; mọi sửa nội dung sau khi được duyệt MUST làm yêu cầu đã duyệt mất hiệu lực và phải duyệt lại nếu vẫn còn điều khoản khác chuẩn. Hợp đồng không có điều khoản khác chuẩn MUST gửi ký được trực tiếp. Hợp đồng Hiệu lực MUST lưu tham chiếu tới yêu cầu đã duyệt các điều khoản khác chuẩn. *(Nguồn: 6.3, 6.7, 6.6 "thay đổi ảnh hưởng chi phí cần phê duyệt"; Clarification 2026-09-25, đề xuất Q-23)*
- **FR-026**: Với hợp đồng dài hạn, Bộ lập lịch hệ thống MUST nhắc hành chính trước ngày kết thúc CFG-M02-04 (mặc định \[30 ngày\]). Với hợp đồng ngắn ngày, vào ngày kết thúc mà chưa có hồ sơ kết thúc lưu trú hoặc yêu cầu thay đổi thời gian đang mở, hệ thống MUST nhắc hành chính tạo một trong hai; hệ thống MUST NOT tự gia hạn bất kỳ hợp đồng nào. *(Nguồn: BR-M02-05, 3.2, CFG-M02-04)*
- **FR-027**: Hợp đồng MUST chuyển Kết thúc khi lệnh "Kết thúc lưu trú" có thời điểm hiệu lực không sớm hơn ngày kết thúc hợp đồng; MUST chuyển Chấm dứt khi lưu trú kết thúc sớm hơn ngày kết thúc hợp đồng, khi người cao tuổi qua đời, hoặc khi người cao tuổi Hủy tiếp nhận sau khi hợp đồng đã Hiệu lực; lý do chấm dứt MUST được lưu. *(Nguồn: 6.3, 6.8)*
- **FR-028**: Hành chính MUST thực hiện mọi lệnh trên hợp đồng; Quản lý viện MUST xem được và duyệt điều khoản khác chuẩn (FR-025a); người đại diện MUST xem được hợp đồng, phụ lục, trạng thái đặt cọc của người mình đại diện qua cổng; các vai trò khác MUST NOT xem nội dung tài chính của hợp đồng. "Nội dung tài chính" gồm: chính sách chi phí và đơn giá của từng khoản, khoản cần đặt cọc và trạng thái đặt cọc, dòng ghi đè chính sách phí khi vắng, phần "ảnh hưởng chi phí" của yêu cầu thay đổi và phụ lục. Loại lưu trú, thời hạn, mức chăm sóc và dịch vụ đăng ký không phải nội dung tài chính; các vai trò khác thấy chúng qua hồ sơ người cao tuổi và kế hoạch chăm sóc theo quyền của feature 001, 005 (CHK019). Kế toán xem hợp đồng theo 19.3 (Q-212). *(Nguồn: 4.4 dòng "Tiếp nhận, hợp đồng, đặt cọc")*
- **FR-029**: Khi hợp đồng (dài hạn hoặc ngắn ngày) qua ngày kết thúc mà người cao tuổi vẫn Đang lưu trú, Tạm vắng hoặc Điều trị tại bệnh viện và chưa có phụ lục gia hạn hay lệnh Kết thúc lưu trú, hợp đồng MUST giữ trạng thái Hiệu lực với ngày kết thúc không đổi (không coi là tự gia hạn) và MUST được gắn dấu "quá hạn hợp đồng" từ ngày liền sau ngày kết thúc. Trong thời gian quá hạn: nội dung hợp đồng hiệu lực (FR-024) và căn cứ tính phí MUST là điều khoản cuối cùng trước ngày kết thúc; hệ thống MUST nhắc hành chính mỗi ngày; khi số ngày quá hạn vượt CFG-M02-10 (đề xuất, mặc định \[7 ngày\]), hệ thống MUST báo Quản lý viện, một lần cho mỗi hợp đồng. Dấu "quá hạn hợp đồng" MUST hiển thị trên hồ sơ người cao tuổi, danh sách hợp đồng và cổng người thân của người đại diện, và MUST được gỡ khi một phụ lục gia hạn được áp dụng (các ngày quá hạn trước ngày hiệu lực của phụ lục vẫn tính theo điều khoản cũ, FR-044) hoặc khi lưu trú kết thúc (hợp đồng chuyển Kết thúc theo FR-027). Dấu này MUST NOT chặn các lệnh và yêu cầu thay đổi khác. *(Nguồn: BR-M02-05; Clarification 2026-09-25, đề xuất Q-20)*

**Bảng trạng thái hợp đồng** *(6.3, BR-M02-05, 08, 09; quyền theo 4.4)*:

| Trạng thái hiện tại | Lệnh / sự kiện | Trạng thái kế tiếp | Ai thực hiện | Điều kiện (chặn nếu không đạt) | Tác động |
| --- | --- | --- | --- | --- | --- |
| (chưa có) | Lập hợp đồng | Nháp | Hành chính | Người cao tuổi Đang tiếp nhận hoặc đang lưu trú (cho hợp đồng kế tiếp); có người đại diện (012) | Cấp số hợp đồng |
| Nháp | Sửa nội dung | Nháp | Hành chính | — | Ghi nhật ký trước/sau |
| Nháp | Gửi duyệt điều khoản khác chuẩn | Nháp (đang chờ duyệt điều khoản) | Hành chính | Có ít nhất một điều khoản khác chuẩn (FR-025a); có lý do | Khóa nội dung; tạo yêu cầu cho Quản lý viện |
| Nháp (đang chờ duyệt điều khoản) | Quản lý viện duyệt / từ chối | Nháp | Quản lý viện | Feature 000 | Duyệt: cho phép Gửi ký; từ chối: mở khóa để sửa |
| Nháp | Gửi ký | Chờ ký | Hành chính | Đủ nội dung bắt buộc FR-019; nếu có điều khoản khác chuẩn thì đã được duyệt và không sửa sau khi duyệt (FR-025a) | Khóa nội dung; cảnh báo theo FR-025 |
| Chờ ký | Trả về nháp | Nháp | Hành chính | Có lý do | Mở khóa nội dung |
| Chờ ký | Ghi nhận đã ký | Hiệu lực | Hành chính | FR-021 (với nội trú: có phân bổ giường bắt đầu không muộn hơn ngày bắt đầu hợp đồng); không chồng thời gian (FR-022) | Điều kiện (b) của FR-004 đạt; báo feature 017 (FR-033a). Trạng thái đặt cọc đã được theo dõi từ khi hợp đồng Chờ ký (mục D) |
| Nháp, Chờ ký | Hủy hợp đồng | Đã hủy | Hành chính; hệ thống khi người cao tuổi Hủy tiếp nhận (001) | Có lý do | — |
| Hiệu lực | Áp dụng phụ lục (mục F) | Hiệu lực | Bộ lập lịch / hệ thống | Yêu cầu Đã duyệt tới ngày hiệu lực | Nội dung hiệu lực đổi từ ngày hiệu lực (FR-024) |
| Hiệu lực | Kết thúc lưu trú với thời điểm không sớm hơn ngày kết thúc hợp đồng | Kết thúc | Hệ thống, khi lệnh của 001 thực hiện | Mục H | — |
| Hiệu lực | Kết thúc lưu trú sớm hơn ngày kết thúc / Ghi nhận qua đời / Hủy tiếp nhận | Chấm dứt | Hệ thống, khi lệnh của 001 thực hiện | Mục H, I | Lưu lý do chấm dứt |
| Hiệu lực | Qua ngày kết thúc, chưa có phụ lục gia hạn hay Kết thúc lưu trú | Hiệu lực (dấu "quá hạn hợp đồng") | Bộ lập lịch | — | Phí theo điều khoản cũ; nhắc hành chính hằng ngày; quá CFG-M02-10 báo Quản lý viện (FR-029) |

"Nháp (đang chờ duyệt điều khoản)" không phải một trạng thái riêng: hợp đồng vẫn ở Nháp và mang dấu "đang chờ duyệt điều khoản" trong khi yêu cầu "Duyệt điều khoản hợp đồng" ở Chờ duyệt, nên vòng đời vẫn là Nháp → Chờ ký → Hiệu lực như 6.3 và FR-020 (CHK028).

Kết thúc, Chấm dứt, Đã hủy là trạng thái cuối. Người cao tuổi đã Đang lưu trú MAY có hợp đồng kế tiếp ở Nháp/Chờ ký với ngày bắt đầu sau ngày kết thúc của hợp đồng hiện tại (tái ký), chịu FR-022.

#### D. Đặt cọc

- **FR-030** *(đã chỉnh sửa 2026-09-28)*: Spec này MUST quản lý khoản cần đặt cọc trên hợp đồng (hoặc "không yêu cầu"), kể cả khi phụ lục đổi khoản cọc. Việc thu cọc, hoàn cọc, cấn trừ cọc và sổ tiền cọc thuộc feature 017 (Kế toán). Spec này MUST NOT có lệnh thu, xác nhận hay hoàn cọc. Khoản cần đặt cọc là thuộc tính của từng hợp đồng: hợp đồng kế tiếp (tái ký) có khoản cọc riêng, và việc chuyển tiền cọc đã thu của hợp đồng trước sang hợp đồng kế tiếp do feature 017 thực hiện; khi phụ lục làm tăng khoản cần đặt cọc, trạng thái đặt cọc do feature 017 tính lại và FR-032 áp dụng (CHK006). *(Nguồn: 6.5, 15.9, Q-211, Q-212)*
- **FR-031** *(đã chỉnh sửa 2026-09-28)*: Trạng thái đặt cọc của hợp đồng đang Chờ ký hoặc Hiệu lực MUST lấy từ feature 017 (feature 017 FR-006): Chưa đáp ứng / Đã đáp ứng / Không yêu cầu (Không yêu cầu được coi là đạt), kèm căn cứ (thời điểm, giao dịch, Kế toán lập, số phiếu thu nếu có). *(Nguồn: 6.5, 5.6, Q-225; feature 017 Clarification 2026-09-28)*
- **FR-032** *(đã chỉnh sửa 2026-09-28)*: Khi feature 017 báo trạng thái đặt cọc về Chưa đáp ứng (ví dụ lần thu cọc bị đảo, phụ lục tăng khoản cọc) trong khi người cao tuổi đã Đang lưu trú, hệ thống MUST báo Quản lý viện và MUST NOT thay đổi trạng thái lưu trú. *(Nguồn: 6.5, 1.5)*
- **FR-033**: Trạng thái đặt cọc MUST là điều kiện (c) của danh sách điều kiện tiếp nhận (FR-004). *(Nguồn: 5.6, 6.5)*
- **FR-033a** *(mới 2026-09-28)*: Spec này MUST gửi cho feature 017: hợp đồng chuyển Chờ ký, Trả về nháp, Hiệu lực, Đã hủy, Kết thúc, Chấm dứt; khoản cần đặt cọc và mọi lần đổi; Hủy tiếp nhận; hồ sơ kết thúc lưu trú được lập, đổi ngày, hủy, Hoàn tất; ghi nhận qua đời và danh sách việc sau qua đời; ngoại lệ điều kiện (h) được duyệt. *(Nguồn: feature 017 mục H)*
- **FR-033b** *(mới 2026-09-29)*: Spec này MUST gửi cho feature 018: Hoàn tất tiếp nhận kèm loại lưu trú, ngày bắt đầu và ngày kết thúc dự kiến của hợp đồng Hiệu lực; mỗi phụ lục gia hạn thời gian được áp dụng, kèm ngày kết thúc dự kiến mới; hợp đồng mới Hiệu lực trong cùng hồ sơ, kèm loại lưu trú và việc có nối tiếp không gián đoạn với hợp đồng trước hay không (Q-241); mỗi phụ lục đổi loại lưu trú được áp dụng, kèm loại lưu trú mới và ngày hiệu lực (gồm bán trú chuyển sang nội trú, kể cả nội trú ngắn ngày để ở lại qua đêm, Q-289); Kết thúc lưu trú Hoàn tất. Feature 018 dùng các sự kiện này để tính tổng thời gian lưu trú dự kiến và tạo khai báo (feature 018 FR-001, FR-001a, FR-007). Việc khai báo MUST NOT là điều kiện của Hoàn tất tiếp nhận hay Kết thúc lưu trú. *(Nguồn: 6.10, BR-M02-11, BR-M02-14, 3.3, Q-215, Q-241, Q-289; feature 018 mục Giao tiếp)*

#### E. Dịch vụ và đơn giá

- **FR-034**: Quản lý viện MUST quản lý được danh mục dịch vụ (loại: chăm sóc, phục hồi, hoạt động, đưa đi khám, tiêm, dịch vụ khác; tên; đơn vị tính; trạng thái) và vật phẩm/phí lưu trú có đơn giá (giá tháng/ngày theo loại phòng hoặc mức chăm sóc, giá buổi bán trú). **(Sửa, 2026-10-06, Q-297)** Phần giá theo mức chăm sóc MUST là dịch vụ loại "chăm sóc" riêng cho từng mức (Chăm sóc cơ bản, Chăm sóc thường xuyên, Chăm sóc đặc biệt), mỗi dịch vụ gắn đúng một mức và có đơn giá theo phiên bản (FR-035); nhu cầu chăm sóc MUST NOT có đơn giá; dịch vụ đi kèm như phục hồi đăng ký riêng. Danh mục MUST gồm cả thuốc nguồn viện, phí "buổi bán trú" dùng cho buổi phát sinh ngoài lịch, phí "người thân ở lại" và suất ăn ngoài hợp đồng, để feature 010 lấy đơn giá (feature 010 FR-008, Q-140). Dịch vụ đã được tham chiếu MUST chỉ Ngừng hiệu lực, không xóa. *(Nguồn: 6.4, 15.2, 1.5 nhóm 1)* **(Bổ sung 2026-11-29, Q-464)** Danh mục MUST có loại "phụ phí chăm sóc" (`CARE_SUPPLEMENT`, kỳ tính tháng) cho chăm sóc người yếu (sonde ăn, sonde tiểu, thay băng, mở khí quản, oxy và hút đàm); loại "tiêm" (`INJECTION`) MUST NOT tạo mới (422), dịch vụ đã có chuyển Ngừng hiệu lực, giữ để đọc khoản cũ.
- **FR-035**: Đơn giá MUST được quản lý bằng phiên bản có ngày hiệu lực từ; tạo phiên bản mới MUST tự đặt ngày hiệu lực đến của phiên bản trước là ngày liền trước. Các phiên bản của cùng một dịch vụ MUST NOT chồng khoảng hiệu lực. Phiên bản đã được hợp đồng hoặc chi phí tham chiếu MUST NOT bị sửa. Quản lý viện MUST tạo được phiên bản có ngày hiệu lực trong quá khứ, chỉ cho khoảng thời gian mục đó chưa có phiên bản nào. Phiên bản như vậy MUST NOT làm rút ngắn hay chồng lên phiên bản đã có. Nó dùng để bổ sung giá cho khoản chi phí "thiếu đơn giá" (feature 010 FR-012). *(Nguồn: 6.4, DBR-08; feature 010, Q-135)*
- **FR-036**: Khi hợp đồng chuyển Hiệu lực, hợp đồng MUST ghi lại đơn giá của mọi khoản trong hợp đồng (phí lưu trú theo tháng/ngày/buổi và từng dịch vụ đăng ký), lấy từ giá riêng đã duyệt (FR-025a) hoặc phiên bản đơn giá hiệu lực tại ngày bắt đầu hợp đồng. Các khoản trong hợp đồng MUST được tính theo đơn giá đã ghi của nội dung hợp đồng hiệu lực tại ngày phát sinh (FR-024), không theo phiên bản đơn giá mới tạo sau khi ký; đơn giá này chỉ thay đổi qua phụ lục (mục F). Dịch vụ, vật phẩm phát sinh không thuộc hợp đồng MUST tính theo phiên bản đơn giá hiệu lực tại ngày phát sinh (BR-M11-02). Tạo phiên bản đơn giá mới MUST NOT tự tạo thay đổi nào cho hợp đồng đang hiệu lực; hệ thống MUST cho Quản lý viện xem danh sách hợp đồng đang hiệu lực có đơn giá khác phiên bản mới. *(Nguồn: 6.3, 6.4, BR-M02-09, BR-M11-02; Clarification 2026-09-25, đề xuất Q-25)*

#### F. Yêu cầu thay đổi lưu trú và phụ lục hợp đồng

- **FR-037**: Yêu cầu thay đổi lưu trú là một loại yêu cầu phê duyệt (vòng đời feature 000: Nháp → Chờ duyệt → Đã duyệt (chờ hiệu lực) → Đã áp dụng / Từ chối / Hủy / Áp dụng không thành). Mỗi yêu cầu MUST gắn với một hợp đồng Hiệu lực và thuộc một hoặc nhiều loại: đổi loại lưu trú, đổi mức chăm sóc, đổi dịch vụ (thêm/bớt), đổi thời gian (gia hạn/rút ngắn), đổi phòng/giường, đổi lịch đến theo buổi của người bán trú (lịch đến là nội dung hợp đồng theo FR-019; khi duyệt kiểm tra sức chứa khu nghỉ, feature 003 FR-039) (CHK005). *(Nguồn: 6.6, UC-13)* **(Bổ sung 2026-11-28, Q-462)** Loại thay đổi "Loại lưu trú" MAY mang `newValue.residencyFeeBillingPeriod` (kỳ tính phí mới); MUST mang khi kỳ hiện hành không hợp loại mới (422 `BILLING_PERIOD_NOT_ALLOWED`); kỳ mới cũng MUST hợp loại mới. Phụ lục áp dụng ghi kỳ mới vào nội dung hợp đồng.
- **FR-038**: Yêu cầu MUST lưu: giá trị trước (lấy tự động từ nội dung hợp đồng hiệu lực), giá trị sau, ảnh hưởng chi phí (đơn giá trước/sau do hệ thống tính), người yêu cầu, người duyệt, thời điểm, ngày hiệu lực mong muốn và thực tế, lý do. *(Nguồn: 6.6)*
- **FR-039**: Hành chính và Bác sĩ MUST lập được yêu cầu (bác sĩ chỉ với loại đổi mức chăm sóc). **(Sửa, 2026-10-06, Q-306)** Khi đánh giá lại cho mức khác mức hiện hành (BR-M01-03, feature 001 FR-036) hoặc khi chuyển giường gấp sang phòng khác giá (feature 003 FR-030), hệ thống MUST báo hành chính và MUST NOT tự lập yêu cầu; hành chính lập yêu cầu tham chiếu lần đánh giá hoặc lệnh chuyển giường, điền giá trị chi phí và ngày hiệu lực rồi gửi duyệt. Chưa có yêu cầu tương ứng thì hệ thống MUST nhắc hành chính mỗi CFG-M03-02 (mặc định \[1 ngày\]); việc nhắc do feature 001 (FR-036, kể cả sau khi yêu cầu bị Từ chối, Q-318) và feature 003 (FR-030) thực hiện, feature này không nhắc thêm. Người đại diện MUST gửi được yêu cầu qua cổng người thân; yêu cầu này được tạo ở Nháp và hành chính được báo để hoàn thiện, gửi duyệt. *(Nguồn: UC-13, 6.6, 7.4, 4.4 dòng "Yêu cầu thay đổi lưu trú": BS T, HC T, NT T²; Q-306)*
- **FR-040**: Ngày hiệu lực mong muốn MUST NOT sớm hơn ngày bắt đầu hợp đồng gốc. *(Nguồn: DBR-07)*
- **FR-041**: Khi duyệt, hệ thống MUST kiểm tra điều kiện của từng loại thay đổi: đổi phòng/giường — điều kiện phân bổ của feature 003 FR-018 cho giường mới và khoảng thời gian từ ngày hiệu lực; đổi thời gian — FR-022; đổi dịch vụ — dịch vụ Hiệu lực tại ngày hiệu lực; đổi loại lưu trú sang bán trú — kèm lịch đến và kiểm tra sức chứa khu nghỉ (feature 003 FR-039); đổi loại lưu trú từ bán trú sang nội trú — kèm giường mới. Vi phạm bất kỳ điều kiện nào thì MUST chặn duyệt và liệt kê mọi điều kiện vi phạm. *(Nguồn: 6.6, BR-M03-01)*
- **FR-042**: Khi yêu cầu được duyệt, hệ thống MUST tạo phụ lục hợp đồng ở trạng thái Chờ hiệu lực, gắn với hợp đồng gốc và yêu cầu (DBR-07); với đổi phòng/giường, feature 003 MUST tạo phân bổ tương lai. Khi yêu cầu được áp dụng (feature 000 FR-037), phụ lục MUST chuyển Đã áp dụng và các tác động MUST xảy ra trong cùng một lần: đổi mức chăm sóc hiện hành (feature 001 FR-052), đổi luôn dịch vụ chăm sóc của hợp đồng sang dịch vụ của mức mới (**bổ sung, 2026-10-06, Q-297**) và báo điều dưỡng phụ trách xem xét kế hoạch chăm sóc (feature 005; **sửa, 2026-10-06, Q-306:** không tạo yêu cầu xem xét); đổi đơn giá cho chi phí từ ngày hiệu lực (feature 010); chuyển giường (feature 003 FR-029); đổi ngày kết thúc hợp đồng; đổi dịch vụ đăng ký. Khi yêu cầu chuyển Áp dụng không thành, phụ lục MUST chuyển Không áp dụng. *(Nguồn: BR-M02-04, BR-M04-20, DBR-07, Q-276, Q-297; feature 000 FR-037 → FR-039)*
- **FR-043**: **(Sửa, 2026-10-11, Q-338)** Mọi yêu cầu thay đổi lưu trú MUST được duyệt trước khi áp dụng, kể cả khi không ảnh hưởng chi phí, vì mọi thay đổi đều tạo phụ lục và DBR-07 yêu cầu phụ lục gắn với yêu cầu đã duyệt. Quản lý viện MUST duyệt được mọi yêu cầu. Yêu cầu là **thay đổi nhỏ** khi chỉ thuộc loại đổi dịch vụ (thêm/bớt) và mọi dịch vụ được thêm, bớt đều thuộc gói của hợp đồng, nên đơn giá và khoản phí không đổi (ảnh hưởng chi phí ở FR-038 bằng 0); hệ thống MUST xác định và gắn dấu "thay đổi nhỏ" khi gửi duyệt và MUST kiểm tra lại khi duyệt. Hành chính MUST duyệt được yêu cầu mang dấu này; với yêu cầu khác, lệnh duyệt của Hành chính MUST bị chặn. **(Bổ sung 2026-11-20, Q-338, chủ dự án)** Dấu "thuộc gói" của dòng thêm dịch vụ MUST do hệ thống xác định theo hợp đồng hiện hành: dòng thêm chỉ thuộc gói khi hợp đồng hiện hành đã có dòng dịch vụ đó mang dấu thuộc gói; dịch vụ chưa có trong hợp đồng thì không thuộc gói; dấu người lập gửi lên MUST bị bỏ qua. Quy tắc tự duyệt theo feature 000 FR-035. *(Nguồn: 6.6, DBR-07, Phụ lục 27 ⁴², Q-338)*
- **FR-043a** *(sửa 2026-11-20 theo yêu cầu của chủ dự án, thay bản đề xuất của D ngày 2026-11-18; Q-415)*: yêu cầu do Hành chính hoặc Bác sĩ lập MUST có **xác nhận của Hành chính với người đại diện, kèm bằng chứng** (`representativeConfirmation`: cách xác nhận gặp trực tiếp, gọi điện hoặc tin nhắn; ngày xác nhận không sau hôm nay; tệp bằng chứng PDF, JPG, PNG gắn vào hợp đồng như bản scan hợp đồng; **người đại diện đã xác nhận** (bắt buộc, phải là người đại diện hiệu lực của người cao tuổi tại ngày xác nhận, sai thì `CONFIRMER_NOT_REPRESENTATIVE`; xác nhận ghi trước khi có trường này coi như thiếu, phải xác nhận lại); ghi chú tùy chọn; hệ thống ghi người lưu, thời điểm) trước khi gửi Quản lý viện duyệt; thiếu thì lệnh gửi duyệt MUST bị chặn với điều kiện `REPRESENTATIVE_CONFIRMATION_REQUIRED` (lệnh duyệt kiểm lại cùng điều kiện). Áp cho mọi yêu cầu trừ thay đổi nhỏ (Q-338: chỉ thêm, bớt dịch vụ thuộc gói, chi phí không đổi; viện tự quyết, không đổi nội dung pháp lý của hợp đồng; sửa 2026-11-20 theo đề nghị của D, chủ dự án đồng ý). Yêu cầu người đại diện tự gửi qua cổng không cần xác nhận thêm. Người đại diện đồng ý trên ứng dụng (FR-043c) thay cho xác nhận kèm bằng chứng. Chỉ Hành chính, Quản lý viện ghi được xác nhận; Bác sĩ lập yêu cầu thì Hành chính được báo (mức Nhẹ) để xác nhận và gửi duyệt, Bác sĩ không tự gửi duyệt được. Sửa nháp sau khi xác nhận mà không gửi lại xác nhận thì xác nhận cũ bị bỏ. Khi phụ lục được áp dụng, người đại diện MUST được báo (mức Nhẹ, nội dung loại thay đổi và ngày hiệu lực, không kèm giá). *(Lý do: hợp đồng gốc cần bản ký của người đại diện (FR-021); phụ lục làm đổi nội dung hợp đồng nên cũng cần người đại diện đồng ý; mua hộ, danh sách đón đều cần người đại diện xác nhận (BR-M11-07, BR-M10-07))*
- **FR-043c** *(bổ sung 2026-11-20, Q-416)*: Hành chính, Quản lý viện MUST gửi được yêu cầu ở Nháp cần xác nhận (FR-043a) cho người đại diện xác nhận trên ứng dụng người thân; người đại diện được báo (mức Nhẹ, không kèm giá trong thông báo), xem loại thay đổi, giá trị trước, giá trị mới, ảnh hưởng chi phí, ngày hiệu lực mong muốn rồi **Đồng ý** hoặc **Không đồng ý** kèm lý do bắt buộc; chỉ người đại diện hiện tại trả lời được. Đồng ý thay cho xác nhận kèm bằng chứng, Hành chính được báo và tự gửi Quản lý viện duyệt (không tự chuyển Chờ duyệt). Không đồng ý: Hành chính được báo, yêu cầu vẫn ở Nháp để sửa hoặc hủy. Sửa nháp hoặc gửi lại thì lần gửi đang chờ hoặc đã đồng ý thành Bị thay thế, phải gửi lại. Chưa trả lời quá CFG-M15-05 (dùng chung thời hạn nhắc yêu cầu phê duyệt chờ quá lâu, không thêm tham số) thì nhắc người đại diện và báo Hành chính đúng một lần; không tự hủy (Q-306). Thay đổi nhỏ và yêu cầu người đại diện tự gửi không gửi được (không cần xác nhận). Kênh cũ (Hành chính ghi gặp trực tiếp, gọi điện, tin nhắn kèm bằng chứng) giữ nguyên cho gia đình không dùng ứng dụng.
- **FR-043d** *(bổ sung 2026-11-20, Q-420)*: Duyệt yêu cầu không phải thay đổi nhỏ MUST tạo phụ lục ở **Chờ ký**; thay đổi nhỏ tạo phụ lục Chờ hiệu lực như FR-042. Phụ lục Chờ ký MUST NOT được áp dụng: Bộ lập lịch bỏ qua, yêu cầu giữ Đã duyệt, không chuyển Áp dụng không thành. Hành chính, Quản lý viện MUST ghi nhận được **phụ lục đã ký**: ngày ký (không sau hôm nay, không trước ngày duyệt, sai thì `SIGNED_DATE_INVALID`), người đại diện ký (người đại diện hiệu lực tại ngày ký, sai thì `SIGNER_NOT_REPRESENTATIVE`), tệp PDF, JPG, PNG gắn vào hợp đồng như bản scan hợp đồng, người ký phía viện (nhân viên đang làm việc, không bắt buộc), ghi chú; phụ lục chuyển Chờ hiệu lực; ghi lần hai bị chặn (`ADDENDUM_NOT_PENDING_SIGNATURE`). Ngày hiệu lực thực tế MUST là ngày muộn nhất trong ngày mong muốn, ngày duyệt, ngày ký; ký muộn hơn ngày hiệu lực đang có thì dời ngày hiệu lực của yêu cầu, phụ lục và giữ giường (nếu có); không tính phí lùi (FR-044). Mỗi phụ lục có **số phụ lục** tăng dần theo hợp đồng (01, 02, …), cấp khi tạo, không đổi, không tái sử dụng kể cả khi phụ lục Đã hủy, Không áp dụng; số phụ lục và người ký phía viện hiện trên API và bản in. Phụ lục Chờ ký: Hành chính được nhắc mỗi CFG-M02-17 (mặc định \[1 ngày\], mức Nhẹ); quá CFG-M02-18 (mặc định \[7 ngày\]) kể từ ngày duyệt thì Quản lý viện được báo đúng một lần (mức Trung bình). *(Nguồn: 6.6, Bộ luật Dân sự 2015 Điều 403, Q-420)*
- **FR-043e** *(bổ sung 2026-11-20, Q-419)*: Người duyệt MUST có lệnh **Trả về nháp** (Chờ duyệt → Nháp, bắt buộc lý do; cùng quyền như lệnh duyệt); người duyệt MUST NOT sửa nội dung trực tiếp. Trả về thì xác nhận người đại diện cũ MUST bị bỏ (cả xác nhận kèm bằng chứng lẫn lần gửi xác nhận trên ứng dụng); người lập và Hành chính được báo (mức Nhẹ). *(Nguồn: 6.6, Q-419; feature 000)*
- **FR-043f** *(bổ sung 2026-11-20, Q-421)*: Hủy (bắt buộc lý do): Nháp, Chờ duyệt do người lập, Hành chính, Quản lý viện; tài khoản người thân chỉ hủy yêu cầu do chính mình lập; Đã duyệt do người duyệt. Hủy khi phụ lục Chờ ký hoặc Chờ hiệu lực thì phụ lục MUST chuyển **Đã hủy**, thuộc tính bị khóa được nhả, giữ giường bị hủy. Áp dụng không thành, yêu cầu bị thay thế và người cao tuổi chuyển trạng thái cuối thì phụ lục Chờ ký, Chờ hiệu lực chuyển Không áp dụng (FR-042, FR-070). *(Nguồn: 6.6, Q-421)*
- **FR-043g** *(bổ sung 2026-11-20, Q-422)*: Người đại diện MUST được báo (mức Nhẹ, không kèm giá) khi yêu cầu liên quan tới gia đình (không phải thay đổi nhỏ, hoặc do người đại diện lập) bị Từ chối, Áp dụng không thành, Hủy và khi phụ lục Đã áp dụng. Có nhiều người đại diện: một người xác nhận và ký là đủ; khi gửi duyệt và khi áp dụng, mọi người đại diện hiệu lực được báo, khi gửi duyệt bỏ qua người đã xác nhận (FR-043a) và người đã Đồng ý trên ứng dụng (FR-043c). *(Nguồn: 6.6, Q-422)*
- **FR-043h** *(bổ sung 2026-11-20, Q-417)*: Hành chính, Điều dưỡng, Bác sĩ MUST ghi được **ý kiến người cao tuổi** về yêu cầu ở Nháp, Chờ duyệt (Đồng ý / Không đồng ý / Chưa nói được; nguồn: người cao tuổi tự nói hoặc nhân viên ghi nhận; ghi chú); ghi thêm được, bản mới nhất là hiện hành; ý kiến lưu dấu nội dung thực chất của yêu cầu lúc ghi. Gửi duyệt MUST NOT bị chặn khi thiếu ý kiến, phản hồi có cảnh báo `RESIDENT_OPINION_MISSING`; nội dung thực chất đã khác lúc ghi ý kiến thì cảnh báo `RESIDENT_OPINION_OUTDATED`; ý kiến hiện hành "Không đồng ý" thì gửi duyệt bắt buộc lý do (`RESIDENT_DISAGREE_REASON_REQUIRED`). Thay đổi nhỏ không cảnh báo, không bắt lý do. Quản lý viện thấy ý kiến khi duyệt. *(Nguồn: 1.3, BR-M01-14, BR-M01-15, Q-417)*
- **FR-043i** *(bổ sung 2026-11-20, Q-418)*: Yêu cầu người đại diện gửi qua cổng mà Hành chính đổi phần thực chất (loại thay đổi, giá trị mới, ngày hiệu lực mong muốn, giường, lịch đến, dịch vụ) MUST có xác nhận người đại diện (FR-043a hoặc FR-043c) mới gửi duyệt được; chỉ đổi ghi chú, tệp thì không cần. *(Nguồn: 6.6, Q-418)*
- **FR-043j** *(bổ sung 2026-11-20, BR-M01-03, BR-M02-22)*: Yêu cầu có loại đổi mức chăm sóc MUST có mức mới bằng mức của lần đánh giá gần nhất đã xác nhận, và mức đó khác mức của hợp đồng hiện hành; sai thì lệnh lập, sửa, gửi duyệt, duyệt bị chặn với `CARE_LEVEL_NOT_FROM_ASSESSMENT`. Phản hồi của yêu cầu có mức theo đánh giá để giao diện điền sẵn. *(Nguồn: BR-M01-03, Q-306)*
- **FR-043k** *(bổ sung 2026-11-21, Q-426)*: Loại thay đổi "Dịch vụ" MUST chỉ **thêm** được dịch vụ loại phục hồi chức năng (`REHABILITATION`), hoạt động đăng ký dài hạn (`ACTIVITY`), đưa đi khám (`MEDICAL_ESCORT`), phụ phí chăm sóc (`CARE_SUPPLEMENT`; sửa 2026-11-29 theo Q-464, bỏ tiêm theo y lệnh `INJECTION`); thêm loại khác MUST bị chặn 422 `SERVICE_TYPE_NOT_REGISTRABLE` khi lập, sửa (409 cùng mã khi gửi duyệt, duyệt, cho yêu cầu lập trước khi có quy tắc), mô tả chỉ đúng luồng cần dùng: dịch vụ chăm sóc qua loại Mức chăm sóc, phí lưu trú qua loại Giường, buổi bán trú qua Loại lưu trú, Lịch đến; suất ăn, người thân ở lại, thuốc nguồn viện, vật phẩm tiêu hao, vật tư y tế đi theo luồng riêng (15.2, BF-12, BR-M07-14, UC-79), không đăng ký trong hợp đồng. **Bớt** MUST được mọi dòng đang có trong hợp đồng (dọn dòng đăng ký sai trước đây). Không đổi cách tính phí: dịch vụ thuộc gói thì công việc, điểm danh không sinh phí riêng; ngoài gói tính theo lần. *(Nguồn: 6.4, 6.6, 15.2, Q-426)*
- **FR-043l** *(bổ sung 2026-11-23, Q-445, R22)*: Loại thay đổi mã `BED` MUST hiển thị là **"Loại phòng"** và MUST chỉ dùng khi giường mới thuộc **loại phòng khác** loại phòng của hợp đồng hiện hành (đổi phí lưu trú; đi đủ luồng, ký phụ lục). Giường mới cùng loại phòng thì lệnh lập, sửa MUST bị chặn 422 `BED_CHANGE_SAME_ROOM_TYPE`, mô tả hướng dẫn dùng Chuyển giường trực tiếp (7.4, không lập yêu cầu, không ký phụ lục); gửi duyệt, duyệt MUST kiểm lại (409 cùng mã). Không xét khi đổi giường đi kèm bán trú sang nội trú (giường đầu tiên, FR-041), khi yêu cầu lập sau chuyển giường gấp (003 FR-030), hoặc khi hợp đồng chưa ghi loại phòng. Web: chọn loại phòng mới (chỉ các loại khác loại phòng của hợp đồng còn giường trống) rồi chọn giường trống thuộc loại đó. *(Nguồn: 6.6, 7.4, Q-445)*
- **FR-044**: Chi phí của các ngày trước ngày hiệu lực thực tế MUST tính theo giá trị cũ; hệ thống MUST NOT tính lùi. *(Nguồn: BR-M02-04, feature 000 FR-037)*
- **FR-045**: Điều kiện áp dụng tại ngày hiệu lực MUST gồm: hợp đồng gốc vẫn Hiệu lực; người cao tuổi chưa ở trạng thái cuối; các điều kiện ở FR-041 còn thỏa. Không thỏa thì yêu cầu chuyển Áp dụng không thành (feature 000 FR-038). *(Nguồn: feature 000 FR-038)*
- **FR-046**: Hệ thống MUST chặn duyệt một yêu cầu nếu người cao tuổi đã có một yêu cầu khác Đã duyệt (chờ hiệu lực) thay đổi cùng thuộc tính (cùng loại thay đổi); người dùng phải hủy yêu cầu trước hoặc gộp nội dung. *(Suy ra từ BR-M02-09)*
- **FR-047**: Phụ lục MUST NOT bị sửa hay xóa; sai sót MUST xử lý bằng một yêu cầu thay đổi mới. *(Nguồn: 1.5, BR-M02-09)*

**Các loại yêu cầu phê duyệt của feature này** *(vòng đời chung của feature 000 FR-031; bổ sung 2026-10-01, CHK026)*:

| Loại | Nội dung | Người lập | Người duyệt | Điều kiện áp dụng | Tác động khi áp dụng |
| --- | --- | --- | --- | --- | --- |
| Thay đổi lưu trú (FR-037 → FR-046) | Giá trị trước/sau, ảnh hưởng chi phí, ngày hiệu lực, lý do | Hành chính (kể cả khi được báo theo BR-M01-03 hoặc chuyển giường gấp, feature 003 FR-030; Q-306); Bác sĩ (đổi mức chăm sóc); người đại diện tạo ở Nháp qua cổng | Quản lý viện | FR-045 | Phụ lục Đã áp dụng và các tác động ở FR-042 |
| Duyệt điều khoản hợp đồng (FR-025a) | Từng điều khoản khác chuẩn: giá trị chuẩn, giá trị đề xuất, lý do | Hành chính | Quản lý viện | Hợp đồng còn ở Nháp và nội dung không đổi sau khi duyệt | Cho phép "Gửi ký" |
| Ngoại lệ điều kiện kết thúc lưu trú (FR-064) | Điều kiện xin ngoại lệ, lý do | Hành chính; Kế toán với điều kiện (h) | Quản lý viện | Hồ sơ kết thúc lưu trú còn Đang chuẩn bị | Điều kiện chuyển Đạt (ngoại lệ) |

Loại "Ngoại lệ điều kiện kết thúc lưu trú" có ngày hiệu lực là ngày duyệt ("Điều chỉnh điểm ưu tiên" bỏ theo Q-394). *(Sửa 2026-10-06, Q-307: "Quyết định giữ giường khi vắng" không còn là loại yêu cầu phê duyệt, xem FR-055.)* Yêu cầu còn Chờ duyệt khi người cao tuổi chuyển trạng thái cuối được hệ thống chuyển Hủy (FR-065, FR-070).

#### G. Tạm vắng và chính sách phí khi vắng

- **FR-048**: Mỗi lần người cao tuổi chuyển sang Tạm vắng hoặc Điều trị tại bệnh viện (feature 001), hệ thống MUST mở một lượt vắng gồm: loại vắng (Về nhà, Đi chơi với gia đình, Đi khám trong ngày, Lý do khác, Bệnh viện), thời điểm rời viện, thời điểm dự kiến trở lại (bắt buộc với Tạm vắng; với Bệnh viện MAY để trống), lý do, người đón (MUST có bản ghi đón hợp lệ của feature 012 — thuộc danh sách được phép đón hoặc có ngoại lệ đón Hiệu lực, feature 012 FR-021, FR-024, FR-026; với Bệnh viện ghi người/đơn vị đưa đi, không qua quy trình đón), người bàn giao (nhân viên), tình trạng giường (giữ/không giữ), **có mang thuốc hay không** (bắt buộc với Tạm vắng; mặc định "không mang"; khi mang thuốc, lần giao thuốc do điều dưỡng ghi ở feature 006; đồng bộ spec 006, BR-M07-03), chính sách áp dụng (nguồn: bảng cơ sở hoặc hợp đồng; dòng chính sách). Lượt vắng (đang diễn ra và đã lên lịch), thời điểm dự kiến trở lại và mọi lần đổi thời điểm này MUST được cung cấp cho feature 011 để tính suất (người Tạm vắng có thời điểm dự kiến trở lại không muộn hơn giờ bữa được tính sẵn, Q-144, feature 011 FR-034 (a), FR-039). *(Nguồn: 6.7, 3.2 LUOT_VANG, 5.6; BR-M08-01, đồng bộ spec 011; lý do "về nhà theo nguyện vọng cuối đời": 9.5, UC-84, Q-218, BF-17)* **(Bổ sung 2026-09-28, Q-218)** Khi feature 007 yêu cầu thực hiện lựa chọn "đưa về nhà" của nguyện vọng cuối đời (feature 007 FR-050d), Hành chính hoặc Trưởng tầng thực hiện "Cho tạm vắng" với loại vắng "Về nhà" và lý do chuẩn "về nhà theo nguyện vọng cuối đời", qua quy trình đón như mọi lượt tạm vắng; chính sách phí tra theo dòng "Về nhà". Hành chính lập hồ sơ kết thúc lưu trú (FR-062) khi gia đình quyết định. Trạng thái Hoạt động bên ngoài (8.9) không phải vắng mặt theo mục này: không mở lượt vắng, không tra bảng chính sách phí khi vắng, phí lưu trú tính 100% (CHK007).
- **FR-049**: Hành chính và Trưởng tầng MUST thực hiện được "Cho tạm vắng", "Gia hạn dự kiến trở lại" (bắt buộc lý do; lưu lịch sử các mốc) và "Ghi nhận trở về" trực tiếp, không qua phê duyệt (feature 001 FR-047a); Điều dưỡng MUST xem được lượt vắng; người thân MUST xem được lượt vắng của người mình liên quan. *(Nguồn: UC-15, 4.4 dòng "Tạm vắng, trở về": QL D, TT T, ĐD X, HC T, NT X)*
- **FR-050**: **(Sửa, 2026-10-29, Q-395)** Với nội trú (dài hạn, ngắn ngày), mỗi ngày vắng MUST được tính như ngày lưu trú (hệ số 100%) và giường MUST được giữ cho tới khi trở về, kể cả khi Điều trị tại bệnh viện. Không có bảng hệ số theo loại vắng, số ngày vắng. *(Nguồn: 6.7, BR-M02-06)*
- **FR-051**: *(Bỏ theo Q-395)* Không có ghi đè chính sách vắng theo hợp đồng.
- **FR-052**: **(Sửa, 2026-10-29, Q-395)** Spec này MUST cung cấp cho feature 010 dữ liệu của mọi ngày trong thời gian tính phí (FR-074): có mặt hay vắng, lượt vắng, giường đã giải phóng hay chưa; từ chính ngày giải phóng giường, ngày vắng MUST được đánh dấu không tính phí lưu trú (câu chữ sửa 2026-11-04 theo BR-M02-07, Q-395; không đổi nghiệp vụ). Không có tra chính sách từng ngày. *(Nguồn: BR-M02-06, FR-074)*
- **FR-053**: *(Bỏ theo Q-395)* Không còn trường hợp "không có dòng chính sách".
- **FR-054**: **(Sửa, 2026-10-29, Q-395)** Khi lượt vắng của nội trú bắt đầu, feature 003 MUST chuyển giường sang Đang giữ chỗ (người vắng). *(Nguồn: 5.6, 6.7, feature 003 FR-024)*
- **FR-055**: **(Sửa, 2026-10-29, Q-395)** Khi lượt vắng của nội trú tới ngày vắng thứ CFG-M02-05 (mặc định \[30 ngày\]), hệ thống MUST báo Quản lý viện một lần (mức Trung bình) và MUST NOT tạo yêu cầu (Q-307). Quản lý viện MUST thực hiện được lệnh "Giải phóng giường" trên lượt vắng đang mở, bắt buộc lý do; trong cùng lệnh feature 003 đóng phân bổ, giường chuyển Chờ sẵn sàng; từ ngày giải phóng, ngày vắng không tính phí lưu trú (FR-052). *(Nguồn: BR-M02-07)*
- **FR-056**: *(Bỏ theo Q-395)* Không có "chờ quyết định" và tính lại hệ số. Giảm phí cho một lượt vắng đi qua khoản điều chỉnh có duyệt của feature 010.
- **FR-057**: Khi người đang Tạm vắng chuyển sang Điều trị tại bệnh viện, lượt vắng hiện tại MUST đóng tại thời điểm chuyển và lượt vắng loại Bệnh viện MUST mở từ cùng thời điểm; số thứ tự ngày vắng của lượt mới bắt đầu lại từ 1; nếu giường đang giữ thì tiếp tục giữ không gián đoạn. Ngày chuyển viện MUST thuộc lượt vắng loại Bệnh viện (ngày vắng thứ nhất của lượt mới) và MUST NOT được tính thêm lần nữa cho lượt vắng trước; ngưỡng giữ giường (FR-055) của lượt mới MUST tính theo số ngày của lượt mới. *(Nguồn: 5.5, 6.7; Clarification 2026-09-25, đề xuất Q-24)*
- **FR-058**: Ngày vắng là mỗi ngày dương lịch có ít nhất một phần thời gian vắng, tính từ ngày rời viện tới ngày trở về, cả hai đầu. Ngày rời viện là ngày vắng thứ nhất. *(Suy ra từ BR-M02-06; múi giờ theo DBR-25)*
- **FR-059**: "Ghi nhận trở về" MUST đóng lượt vắng với thời điểm về; nếu giường đang giữ, feature 003 MUST chuyển giường về Đang sử dụng; nếu giường đã được giải phóng, hệ thống MUST cảnh báo cần phân bổ giường mới và mở danh sách giường phù hợp (feature 003 FR-022). *(Nguồn: 5.6, feature 003 FR-024)*
- **FR-060**: Với bán trú, hệ số phí của một buổi có lịch đến MUST tra theo trạng thái có mặt (3.4): Vắng có báo (gia đình báo trước CFG-M02-06, mặc định \[24 giờ\]) và Vắng không báo (quá giờ đến dự kiến CFG-M02-07, mặc định \[2 giờ\] mà chưa điểm danh) theo dòng bán trú của CFG-M02-05 (mặc định 0% và 50%). Hành chính MUST ghi nhận được báo vắng bán trú kèm thời điểm gia đình báo; hệ thống MUST tự xác định "có báo trước đủ thời hạn" hay không. Điểm danh và trạng thái có mặt thuộc feature 005. Buổi có trạng thái Có mặt (kể cả đến muộn, về sớm) có hệ số 100%. Buổi chưa xác định được trạng thái có mặt chưa có hệ số; spec này chỉ cung cấp hệ số cho feature 010 khi feature 005 đã xác định trạng thái (CHK008). *(Nguồn: 3.4, 6.7, CFG-M02-06, CFG-M02-07)*
- **FR-060a**: Hành chính MUST khai báo được **ngày khu bán trú nghỉ** (ngày, lý do), trước hoặc trong ngày đó. Buổi có lịch trùng ngày nghỉ MUST NOT chuyển Vắng không báo (feature 005). Feature 010 không tính phí buổi đó và không đếm nó khi chia giá tháng (feature 010 FR-005b). Khai báo sau khi ngày đã qua MUST có lý do; khi đó feature 010 tính lại hoặc điều chỉnh các khoản đã lập. Ngày khu bán trú nghỉ, kể cả khi được khai báo sau thời điểm chốt suất, MUST được cung cấp cho feature 011 để không tính suất bán trú hoặc tạo phát sinh (feature 011 FR-034 (b), FR-039). *(Nguồn: 3.4; feature 010, Q-140; đồng bộ spec 011)*
- **FR-061**: **(Sửa, 2026-10-29, Q-395)** Lượt vắng đã đóng MUST NOT bị sửa; sai sót về thời điểm MUST xử lý bằng đính chính (feature 000), và đính chính MUST báo feature 010 để tính lại chi phí theo BR-M11-05. *(Nguồn: 1.5, BR-M11-05)*

#### H. Kết thúc lưu trú

- **FR-062**: Hành chính MUST lập được hồ sơ kết thúc lưu trú cho người cao tuổi đang ở Đang lưu trú, Tạm vắng hoặc Điều trị tại bệnh viện, gồm: trường hợp (Hết hợp đồng, Xuất viện, Chuyển cơ sở, Chấm dứt hợp đồng), ngày kết thúc dự kiến, lý do, người yêu cầu, nơi chuyển đến (với Chuyển cơ sở). Mỗi người MUST có tối đa một hồ sơ kết thúc lưu trú chưa ở trạng thái cuối. Bác sĩ MUST lập được hồ sơ với trường hợp Xuất viện hoặc Chuyển cơ sở vì lý do y tế. *(Nguồn: 6.8, UC-17, 4.4 dòng "Kết thúc lưu trú, qua đời": BS T, HC T)*
- **FR-063**: Hệ thống MUST tạo và tự kiểm tra danh sách điều kiện kết thúc, mỗi điều kiện có trạng thái Đạt / Chưa đạt / Đạt (ngoại lệ) và căn cứ:
  (a) chi phí kỳ cuối đã chốt, theo feature 010 FR-034a — xem FR-066;
  (b) không còn đồ gửi ở Đang giữ, Đang được người cao tuổi sử dụng hoặc Hư hỏng (feature 013 FR-025, BR-M12-03, Q-148); đồ Thất lạc không tính ở (b), sự cố của nó thuộc (d) (đồng bộ spec 013);
  (c) không còn thuốc gia đình gửi đang giữ, và không còn lần giao thuốc mang theo chưa Đã nhận lại (feature 006, Q-64);
  (d) không còn cảnh báo hoặc sự cố đang mở (feature 007);
  (e) đã ghi nhận bàn giao người cao tuổi: người nhận (người thân hoặc cơ sở tiếp nhận), thời điểm, nhân viên bàn giao;
  (f) hợp đồng được xử lý và (g) giường được giải phóng — do hệ thống thực hiện khi lệnh "Kết thúc lưu trú" chạy, hiển thị "Tự động";
  (h) *(mới 2026-09-28, Q-222)* số dư và tiền cọc đã quyết toán, theo feature 017 FR-022 (bảng kỳ cuối đã chốt và đã trừ số dư; sổ cọc và số dư bằng 0; không còn giao dịch chờ duyệt; **(bổ sung 2026-10-22, Q-379, Q-385)** Kế toán đã xác nhận quyết toán (feature 017 FR-034); bảng bổ sung chưa chốt không làm (h) Chưa đạt, nhất quán với Q-134, Q-230).
  *(Nguồn: 6.8, 5.6)*
- **FR-064**: Với mỗi điều kiện (a) → (d) và (h), hành chính MAY lập yêu cầu ngoại lệ (yêu cầu phê duyệt, feature 000) kèm lý do; với (h), Kế toán cũng MAY lập. Điều kiện chỉ chuyển Đạt (ngoại lệ) khi Quản lý viện duyệt. Điều kiện (e) MUST NOT có ngoại lệ. **(Bổ sung 2026-10-22, Q-379)** Ngoại lệ của (h) chỉ thay các ý về tiền; ý "đã xác nhận quyết toán" MUST NOT có ngoại lệ (Kế toán vẫn xác nhận, bảng quyết toán ghi số còn nợ hoặc còn phải hoàn). *(Nguồn: 5.6 "trừ khi quản lý duyệt ngoại lệ", 6.8, Q-222; Phụ lục 27 chú thích ³⁹, Q-313)*
- **FR-065**: Lệnh "Kết thúc lưu trú" (feature 001) MUST chỉ thực hiện được khi mọi điều kiện (a) → (e) và (h) Đạt hoặc Đạt (ngoại lệ); nếu không, MUST từ chối và liệt kê mọi điều kiện chưa đạt. Khi thành công, trong cùng một lần: hồ sơ kết thúc chuyển Hoàn tất; hợp đồng chuyển Kết thúc hoặc Chấm dứt (FR-027); lượt vắng đang mở (nếu có) đóng; hồ sơ chờ, yêu cầu thay đổi đang mở chuyển Hủy / Áp dụng không thành; feature 003 đóng phân bổ; các tác động còn lại theo feature 001 (hủy lịch tương lai, khóa tài khoản người thân sau CFG-M01-04). *(Nguồn: 5.6, 6.8, BR-M11-08)*
- **FR-066**: Chốt chi phí kỳ cuối MUST diễn ra trước lệnh "Kết thúc lưu trú", theo hai bước: (1) khi hồ sơ kết thúc lưu trú được lập, các ngày và sự kiện sau ngày kết thúc dự kiến MUST NOT còn là sự kiện tính phí, và lệnh lập hồ sơ MUST tạo bảng kỳ cuối nháp ở feature 010 tính đến ngày kết thúc dự kiến (tác động kèm lệnh; **sửa, 2026-10-06, Q-306**); (2) hành chính kiểm tra và gửi chốt, Quản lý viện duyệt và chốt bảng kỳ cuối theo vòng đời chi phí của feature 010. Điều kiện (a) do feature 010 FR-034a cung cấp: Đạt khi bảng kỳ cuối Đã chốt và không còn khoản điều chỉnh chưa chốt mang dấu "ảnh hưởng kết thúc lưu trú". Khoản lập cho sự kiện tính phí sau khi kỳ cuối đã chốt (ví dụ liều thuốc sáng ngày kết thúc) vào bảng bổ sung và MUST NOT làm điều kiện (a) về Chưa đạt (Q-134). Khi ngày kết thúc dự kiến thay đổi (FR-067), mốc dừng tính phí MUST dời theo ngày mới, kỳ cuối nháp MUST được tính lại. Nếu kỳ cuối đã chốt, phần chênh lệch là khoản điều chỉnh mang dấu "ảnh hưởng kết thúc lưu trú", nên điều kiện (a) về Chưa đạt tới khi khoản đó được chốt. Lệnh "Kết thúc lưu trú" MUST có thời điểm hiệu lực trong ngày kết thúc dự kiến; muốn kết thúc ngày khác thì phải đổi ngày kết thúc dự kiến trước. Nếu hồ sơ kết thúc bị hủy, các ngày sau mốc đã dừng MUST lại là sự kiện tính phí để hành chính lập khoản. *(Nguồn: 5.6, BR-M11-08, 15.7; Clarification 2026-09-25, đề xuất Q-21)*
- **FR-066a**: Khi hết ngày kết thúc dự kiến mà lệnh "Kết thúc lưu trú" chưa được thực hiện và hồ sơ kết thúc vẫn Đang chuẩn bị, Bộ lập lịch hệ thống MUST, từ ngày liền sau: gắn dấu "quá ngày dự kiến" cho hồ sơ kết thúc; coi các ngày từ ngày liền sau ngày kết thúc dự kiến là sự kiện tính phí như khi chưa có hồ sơ kết thúc; chuyển điều kiện (a) về Chưa đạt (với kỳ cuối đã chốt, hành chính lập khoản điều chỉnh mang dấu "ảnh hưởng kết thúc lưu trú" cho các ngày này, feature 010 FR-034a, FR-035); nhắc hành chính mỗi ngày đặt ngày kết thúc dự kiến mới. Lệnh "Kết thúc lưu trú" MUST bị chặn cho tới khi có ngày kết thúc dự kiến mới không sớm hơn hôm nay; khi ngày mới được đặt, dấu được gỡ và FR-066 áp dụng lại với ngày mới. *(Clarification 2026-09-25, đề xuất Q-26)*
- **FR-067**: Hồ sơ kết thúc lưu trú MUST có trạng thái: Đang chuẩn bị → Hoàn tất / Đã hủy (hủy bắt buộc lý do; tự hủy khi người cao tuổi qua đời, các điều kiện chưa đạt chuyển sang danh sách việc sau qua đời). Trong khi Đang chuẩn bị, ngày kết thúc dự kiến MAY được đổi kèm lý do. *(Nguồn: 6.8, UC-17)*
- **FR-068**: Người đại diện MUST xem được tiến trình kết thúc lưu trú và các điều kiện liên quan gia đình (nhận đồ gửi, thuốc gửi, chi phí kỳ cuối, quyết toán số dư và tiền cọc) qua cổng người thân; **(bổ sung 2026-10-22, Q-379)** kèm bảng quyết toán (feature 017 FR-038) với người có quyền xem chi phí. *(Nguồn: 4.4 NT X)*

#### I. Qua đời

- **FR-069**: Lệnh "Ghi nhận qua đời" (quyền và điều kiện theo feature 001 FR-047b) MUST ghi: thời điểm, địa điểm, người phát hiện, người xác nhận, thông tin nguyên nhân nếu đã xác định, bằng chứng (bắt buộc khi hành chính thực hiện). Bản ghi qua đời là nhóm 3; bổ sung nguyên nhân hay sửa sai MUST bằng đính chính. Thông tin nguyên nhân là thông tin sức khỏe: Quản lý viện, Bác sĩ, và Điều dưỡng, Trưởng tầng trong phạm vi xem được; Hành chính và Kế toán MUST NOT xem lại trường này (feature 002 FR-022), kể cả khi chính Hành chính đã ghi nhận lệnh, và chỉ thấy thời điểm, địa điểm, người phát hiện, người xác nhận cùng bằng chứng do mình tải lên; người thân chỉ xem nguyên nhân khi có bản đồng ý Hiệu lực bao gồm mình (BR-M01-08) (CHK041). *(Nguồn: 6.8, UC-18, 19.3)*
- **FR-070**: Lệnh "Ghi nhận qua đời" MUST NOT bị chặn bởi đồ gửi, thuốc gửi, chi phí, cảnh báo hay sự cố. Khi thành công, trong cùng một lần: hợp đồng chuyển Chấm dứt với lý do "Qua đời"; lượt vắng đang mở đóng tại thời điểm qua đời; hồ sơ kết thúc lưu trú đang mở chuyển Đã hủy; hồ sơ chờ, yêu cầu thay đổi đang mở chuyển Hủy / Áp dụng không thành; feature 003 đóng phân bổ và giải phóng giường (giường chuyển Chờ sẵn sàng, FR-011a của feature 003); sự kiện có thời điểm sau thời điểm qua đời và các ngày sau ngày qua đời MUST NOT là sự kiện tính phí; ngày qua đời vẫn được tính phí lưu trú trọn ngày (feature 010 FR-036, Q-141); các tác động còn lại theo feature 001 (hủy lịch tương lai, thông báo người liên hệ chính ở mức Khẩn cấp theo feature 009 Q-97, hồ sơ chỉ đọc). *(Nguồn: 5.6, 6.8; feature 009 Q-97)*
- **FR-071**: Khi ghi nhận qua đời, hệ thống MUST tạo danh sách việc bắt buộc sau qua đời gồm: xử lý đồ gửi (feature 013); hoàn trả thuốc gia đình gửi và xử lý lần giao thuốc mang theo chưa nhận lại (feature 006, Q-64); chốt chi phí kỳ cuối (feature 010); xử lý cảnh báo/sự cố đang mở (feature 007); *(mới 2026-09-28, Q-222)* quyết toán số dư và tiền cọc (feature 017 FR-023, Kế toán thực hiện). Mỗi mục có trạng thái Chưa hoàn thành / Hoàn thành / Không áp dụng, được hệ thống tự cập nhật từ feature sở hữu. Mục "xử lý đồ gửi" Hoàn thành khi mọi đồ gửi ở Đã trả, Thất lạc hoặc Đã xử lý (feature 013 FR-026, đồng bộ spec 013). *(Nguồn: 6.8)*
- **FR-071a** *(bổ sung 2026-10-22, Q-387)*: Với mục "quyết toán số dư và tiền cọc" của danh sách việc sau qua đời, Hành chính hoặc Kế toán MAY lập yêu cầu ngoại lệ (yêu cầu phê duyệt, feature 000) kèm lý do khi gia đình còn nợ; ngoại lệ có hiệu lực khi Quản lý viện duyệt và chỉ thay ba ý về tiền của điều kiện quyết toán (feature 017 FR-022), không thay ý không còn giao dịch chờ duyệt và ý Kế toán đã xác nhận quyết toán. Các mục khác của danh sách MUST NOT có ngoại lệ theo FR này. *(Nguồn: 6.8, Q-387)*
- **FR-072**: Khi danh sách việc sau qua đời còn mục Chưa hoàn thành, hệ thống MUST nhắc hành chính theo chu kỳ CFG-M02-09 (đề xuất, mặc định \[1 ngày\]); khi mọi mục Hoàn thành hoặc Không áp dụng, hồ sơ lưu trú MUST chuyển "Đã đóng". "Hồ sơ lưu trú Đã đóng" không phải thực thể riêng: đó là dấu "đã đóng" kèm thời điểm trên lần lưu trú của hồ sơ người cao tuổi, ứng với bước "Đóng hồ sơ" của luồng mục 20. Với Kết thúc lưu trú, dấu được đặt ngay khi hồ sơ kết thúc lưu trú chuyển Hoàn tất, vì mọi điều kiện đã Đạt trước lệnh (FR-065); với qua đời, dấu được đặt theo câu trên (CHK014). Các thao tác hoàn thành những mục này MUST được phép dù hồ sơ người cao tuổi ở trạng thái cuối, vì chúng thuộc đối tượng của feature sở hữu, không sửa hồ sơ người cao tuổi. Hồ sơ đã "Đã đóng" MUST NOT mở lại khi một đồ gửi Thất lạc được tìm thấy về sau (feature 013 FR-026a, đồng bộ spec 013). *(Nguồn: 6.8, BF-01 "đóng hồ sơ"; feature 001 FR-049)*
- **FR-073**: Nhắc việc, thông báo định kỳ và bản tin cho người thân về người đã qua đời MUST dừng từ thời điểm qua đời, trừ thông báo liên quan tới danh sách việc sau qua đời gửi người đại diện. *(Suy ra từ 6.8)*

#### J. Căn cứ tính phí lưu trú

- **FR-074**: Với nội trú, phí lưu trú định kỳ theo hợp đồng MUST được tính từ ngày bắt đầu hợp đồng, kể cả khi người cao tuổi Hoàn tất tiếp nhận muộn hơn ngày đó; các ngày từ ngày bắt đầu tới trước ngày Hoàn tất tiếp nhận MUST được đánh dấu "chưa vào ở" trên dữ liệu ngày lưu trú (FR-052) và trên khoản lập cho các ngày đó, để hành chính và gia đình đối chiếu. Với bán trú, phí buổi MUST tính cho các buổi có lịch đến từ ngày bắt đầu hợp đồng theo trạng thái có mặt và FR-060. Phí MUST dừng sau ngày kết thúc lưu trú (FR-066) hoặc từ thời điểm qua đời (FR-070). *(Nguồn: 6.3, 1.3, 15.7, BR-M11-08; Clarification 2026-09-25, đề xuất Q-22)*
- **FR-075**: Lệnh "Hoàn tất tiếp nhận" (feature 001) MUST NOT có thời điểm hiệu lực sớm hơn ngày bắt đầu của hợp đồng Hiệu lực; muốn vào ở sớm hơn thì phải có phụ lục đổi thời gian (mục F) được áp dụng trước. Điều kiện này MUST là một phần của điều kiện (b) trong FR-004. *(Clarification 2026-09-25, đề xuất Q-22)*
- **FR-075a**: Khi người cao tuổi bị Hủy tiếp nhận sau ngày bắt đầu của hợp đồng Hiệu lực, phí "chưa vào ở" từ ngày bắt đầu hợp đồng tới hết ngày Hủy tiếp nhận MUST được giữ nguyên; hợp đồng chuyển Chấm dứt (FR-027) và phí MUST dừng sau ngày Hủy tiếp nhận. Hệ thống MUST NOT tự hủy hay giảm các khoản này; miễn giảm MUST được thực hiện bằng khoản điều chỉnh có lý do và được duyệt theo feature 010. Hủy tiếp nhận trước hoặc đúng ngày bắt đầu hợp đồng thì không phát sinh phí lưu trú. *(Nguồn: FR-074, 15.6; Clarification 2026-09-25, đề xuất Q-27)*
- **FR-076**: Khi người cao tuổi nội trú chưa Hoàn tất tiếp nhận sau ngày bắt đầu hợp đồng, hệ thống MUST cảnh báo hành chính mỗi ngày trên danh sách điều kiện tiếp nhận rằng phí đang được tính cho ngày chưa vào ở. Cảnh báo MUST dừng khi người cao tuổi Hoàn tất tiếp nhận, bị Hủy tiếp nhận, hoặc một phụ lục đổi ngày bắt đầu được áp dụng làm ngày bắt đầu không còn ở quá khứ. Cảnh báo này không có mốc báo Quản lý viện riêng (CHK012). *(Suy ra từ FR-074)*

#### K. Việc theo lịch của Bộ lập lịch

- **FR-077** *(bổ sung, CHK036)*: Các việc Bộ lập lịch làm hằng ngày ở spec này — nhắc hồ sơ chờ (FR-017), nhắc và gắn dấu hợp đồng (FR-026, FR-029), báo Quản lý viện khi vắng tới CFG-M02-05 ngày (FR-055), gắn dấu "quá ngày dự kiến" (FR-066a), nhắc danh sách việc sau qua đời (FR-072), cảnh báo "chưa vào ở" (FR-076) — MUST chạy lại không tạo trùng (NFR-04). Khi Bộ lập lịch bỏ lỡ một hoặc nhiều ngày, lần chạy kế tiếp MUST xử lý bù từng ngày bị lỡ theo thứ tự ngày: dấu "quá hạn hợp đồng" và "quá ngày dự kiến" được gắn với đúng ngày lẽ ra phải gắn; các lần nhắc bị lỡ được gộp thành một lần nhắc. Tham số dùng khi chạy bù là giá trị hiện hành tại lúc chạy bù (FR-052, feature 000 FR-018). Hết hạn giữ chỗ và chuyển giường theo lịch chạy bù theo feature 003 FR-016a; áp dụng yêu cầu đã duyệt chạy bù theo feature 000 FR-037a. *(Nguồn: NFR-04, NFR-13; feature 000 FR-037a)*

**Bảng trạng thái các thực thể khác của feature** *(constitution IV; bổ sung 2026-10-01, CHK001)*. Đặt cọc không có bảng ở đây vì trạng thái của nó do feature 017 tính (FR-031); yêu cầu thay đổi lưu trú, duyệt điều khoản và ngoại lệ kết thúc theo vòng đời chung của feature 000 (điều chỉnh điểm, quyết định giữ giường bỏ theo Q-394, Q-395); lượt vắng (FR-055).

| Thực thể | Trạng thái hiện tại | Lệnh / sự kiện | Trạng thái kế tiếp | Ai thực hiện | Điều kiện (chặn nếu không đạt) | Tác động |
| --- | --- | --- | --- | --- | --- | --- |
| Lượt đăng ký | (chưa có) | Lập lượt đăng ký | Đang xử lý | Hành chính | Người cao tuổi Đang tiếp nhận; chưa có lượt đang mở (FR-001) | Tạo danh sách điều kiện tiếp nhận (FR-004) |
| Lượt đăng ký | Đang xử lý | Đưa vào danh sách chờ | Đang chờ | Hành chính | FR-007 | Tạo hồ sơ chờ |
| Lượt đăng ký | Đang chờ | Hồ sơ chờ chuyển Đã tiếp nhận | Đang xử lý | Hệ thống | — | — |
| Lượt đăng ký | Đang xử lý | Hoàn tất tiếp nhận (001) | Đã tiếp nhận (trạng thái cuối) | Hệ thống | FR-004 | — |
| Lượt đăng ký | Đang xử lý, Đang chờ | Hủy tiếp nhận (001); hồ sơ chờ chuyển Từ chối, Hủy chờ | Đã hủy (trạng thái cuối) | Hệ thống | — | FR-002 |
| Phụ lục hợp đồng | (chưa có) | Yêu cầu thay đổi lưu trú (không phải thay đổi nhỏ) được duyệt | Chờ ký | Hệ thống | FR-041 | Với đổi giường: phân bổ tương lai (003); FR-043d |
| Phụ lục hợp đồng | (chưa có) | Yêu cầu thay đổi nhỏ được duyệt | Chờ hiệu lực | Hệ thống | FR-041 | FR-043d |
| Phụ lục hợp đồng | Chờ ký | Ghi nhận phụ lục đã ký | Chờ hiệu lực | Hành chính, Quản lý viện | FR-043d | Dời ngày hiệu lực khi ký muộn |
| Phụ lục hợp đồng | Chờ hiệu lực | Yêu cầu được áp dụng | Đã áp dụng (trạng thái cuối) | Bộ lập lịch, hệ thống | FR-045 | FR-042 |
| Phụ lục hợp đồng | Chờ ký, Chờ hiệu lực | Yêu cầu chuyển Áp dụng không thành, Được thay thế; người cao tuổi chuyển trạng thái cuối | Không áp dụng (trạng thái cuối) | Hệ thống | — | — |
| Phụ lục hợp đồng | Chờ ký, Chờ hiệu lực | Yêu cầu bị Hủy | Đã hủy (trạng thái cuối) | Hệ thống | — | FR-043f: nhả thuộc tính, hủy giữ giường |
| Lượt vắng | (chưa có) | Cho tạm vắng; Chuyển viện (001) | Đang mở | Hành chính, Trưởng tầng; Điều dưỡng, Bác sĩ với Chuyển viện | FR-048; bản ghi đón hợp lệ với Tạm vắng (012) | Giường theo FR-054; tra chính sách từng ngày (FR-052) |
| Lượt vắng | Đang mở | Gia hạn dự kiến trở lại | Đang mở | Hành chính, Trưởng tầng | Có lý do | Lưu lịch sử mốc; báo feature 001, 011 |
| Lượt vắng | Đang mở | Ghi nhận trở về; Chuyển viện khi đang Tạm vắng (FR-057); Kết thúc lưu trú; Ghi nhận qua đời | Đã đóng (trạng thái cuối) | Người thực hiện lệnh tương ứng; hệ thống | — | FR-057, FR-059; bản đã đóng chỉ đính chính (FR-061) |
| Hồ sơ kết thúc lưu trú | (chưa có) | Lập hồ sơ kết thúc | Đang chuẩn bị | Hành chính; Bác sĩ (Xuất viện, Chuyển cơ sở vì lý do y tế) | FR-062 | Đặt mốc dừng tính phí; tạo kỳ cuối nháp (FR-066); tạo danh sách điều kiện (FR-063) |
| Hồ sơ kết thúc lưu trú | Đang chuẩn bị | Đổi ngày kết thúc dự kiến | Đang chuẩn bị | Hành chính | Có lý do | Tính lại kỳ cuối; gỡ dấu "quá ngày dự kiến" (FR-066, FR-066a) |
| Hồ sơ kết thúc lưu trú | Đang chuẩn bị | Kết thúc lưu trú (001) | Hoàn tất (trạng thái cuối) | Hành chính | FR-065, FR-066 | FR-065; đặt dấu "đã đóng" (FR-072) |
| Hồ sơ kết thúc lưu trú | Đang chuẩn bị | Hủy hồ sơ kết thúc; Ghi nhận qua đời | Đã hủy (trạng thái cuối) | Hành chính; hệ thống | Có lý do | Các ngày sau mốc lại là sự kiện tính phí (FR-066); khi qua đời: chuyển điều kiện chưa đạt sang danh sách việc (FR-067) |
| Mục của danh sách việc sau qua đời | Chưa hoàn thành | Feature sở hữu báo đã xong | Hoàn thành | Hệ thống | — | Mọi mục xong thì đặt dấu "đã đóng" (FR-072) |
| Mục của danh sách việc sau qua đời | (khi tạo danh sách) | Không có đối tượng cần xử lý | Không áp dụng | Hệ thống | — | — |

- **FR-078**: *(Bổ sung, 2026-10-10, Q-311)* Mức của các thông báo spec này chưa nêu mức (feature 009 FR-043a, FR-043b): **Trung bình** — báo Quản lý viện khi lượt vắng tới CFG-M02-05 ngày (FR-055), hợp đồng quá hạn báo Quản lý viện, đặt cọc về Chưa đáp ứng khi người cao tuổi đã lưu trú; **Nhẹ** — báo có giường Trống phù hợp với hồ sơ chờ (FR-013) và mọi lần nhắc theo chu kỳ (kể cả FR-076). *(Nguồn: Q-311, 17.1)* **(Bổ sung 2026-10-18, feature 009 FR-001a)** Đối tượng thông tin của thông báo tới người thân: thông báo của spec này tới người đại diện (hợp đồng, phụ lục, đặt cọc, yêu cầu do người đại diện lập qua cổng, tiến trình kết thúc lưu trú, danh sách việc sau qua đời theo FR-073) là "về việc của chính người thân". Thông báo qua đời tới người liên hệ chính (FR-070) do feature 001 phát, là "về người cao tuổi" và mang mã trường hợp Q-354 "qua đời".

**Truy vết use case** *(constitution I; bổ sung 2026-10-01, CHK047)*: mục A (FR-001 → FR-006) — UC-09, và UC-08 cho điều kiện tiếp nhận; mục B (FR-007 → FR-018) — UC-10; mục C (FR-019 → FR-029) — UC-11; mục D (FR-030 → FR-033b) — UC-12; mục F (FR-037 → FR-047) — UC-13, UC-14; mục G (FR-048 → FR-061) — UC-15, UC-16; mục H (FR-062 → FR-068) — UC-17; mục I (FR-069 → FR-073) — UC-18. Mục E (FR-034 → FR-036), mục J (FR-074 → FR-076) và mục K (FR-077) không có UC riêng: mục E là danh mục của 6.4 (quyền theo dòng "Dịch vụ, đơn giá" của Phụ lục 27), mục J và K là ràng buộc của 6.3, 15.7, NFR-04 áp lên các use case trên.

### Key Entities *(include if feature involves data)*

- **Lượt đăng ký tiếp nhận** – nhóm 2: người cao tuổi, ngày đăng ký, người liên hệ, nhu cầu, loại lưu trú mong muốn, mức chăm sóc dự kiến, ngày mong muốn vào, trạng thái, ý kiến của người cao tuổi về việc vào ở (các mục có nguồn, người ghi, thời điểm; Q-356).
- **Hồ sơ chờ (HO_SO_CHO)** – nhóm 2: lượt đăng ký, ngày đăng ký, loại lưu trú, mức chăm sóc, dấu Ưu tiên và lý do (Q-394), giường đang giữ, hạn giữ chỗ, mốc cập nhật gần nhất, trạng thái.
- **Hợp đồng (HOP_DONG)** – nhóm 2: số hợp đồng, người cao tuổi, loại lưu trú, ngày bắt đầu, ngày kết thúc, mức chăm sóc, dịch vụ đăng ký, phòng/giường hoặc loại phòng, lịch đến (bán trú), người đại diện ký, chính sách chi phí, đơn giá đã ghi khi ký của từng khoản (FR-036), khoản đặt cọc, (chính sách giữ giường, ghi đè chính sách vắng bỏ theo Q-395), điều kiện chấm dứt, ngày ký, bản scan, tham chiếu yêu cầu duyệt điều khoản khác chuẩn (FR-025a), dấu "quá hạn hợp đồng" (FR-029), trạng thái, lý do chấm dứt.
- **Phụ lục hợp đồng (PHU_LUC_HOP_DONG)** – nhóm 2: hợp đồng gốc, yêu cầu thay đổi, nội dung trước/sau, ngày hiệu lực, trạng thái (Chờ ký / Chờ hiệu lực / Đã áp dụng / Không áp dụng / Đã hủy), số phụ lục, thông tin ký (FR-043d).
- **Đặt cọc** – khoản cần đặt cọc là thuộc tính của hợp đồng; trạng thái và căn cứ lấy từ feature 017 (sổ tiền cọc, giao dịch thu cọc).
- **Dịch vụ (DICH_VU)** – nhóm 1: loại, tên, đơn vị tính, có trong gói, trạng thái.
- **Phiên bản đơn giá (PHIEN_BAN_DON_GIA)** – nhóm 1: dịch vụ/phí, đơn giá, hiệu lực từ, hiệu lực đến.
- **Yêu cầu thay đổi lưu trú** – nhóm 2 (YEU_CAU_PHE_DUYET, feature 000): hợp đồng, loại thay đổi, giá trị trước/sau, ảnh hưởng chi phí, ngày hiệu lực, lý do, người yêu cầu, người duyệt, trạng thái.
- **Lượt vắng (LUOT_VANG)** – nhóm 2, bất biến khi đóng: người cao tuổi, loại vắng, rời lúc, dự kiến về (và lịch sử gia hạn), về lúc, người đón, người bàn giao, tình trạng giường, thời điểm giải phóng giường nếu có (Q-395).
- **Ngày khu bán trú nghỉ** – nhóm 2: ngày, lý do, người khai báo, thời điểm khai báo (FR-060a).
- **Hồ sơ kết thúc lưu trú** – nhóm 2: người cao tuổi, trường hợp, ngày kết thúc dự kiến/thực tế, lý do, nơi chuyển đến, danh sách điều kiện và trạng thái, ngoại lệ đã duyệt, bàn giao người cao tuổi, mốc dừng tính phí và tham chiếu bảng kỳ cuối (FR-066), dấu "quá ngày dự kiến" (FR-066a), trạng thái (CHK025). Dấu "chưa vào ở" (FR-074) nằm trên dữ liệu ngày lưu trú cung cấp cho feature 010 (FR-052), không nằm trên hồ sơ này.
- **Bản ghi qua đời** – nhóm 3: người cao tuổi, thời điểm, địa điểm, người phát hiện, người xác nhận, nguyên nhân, bằng chứng.
- **Danh sách việc sau qua đời** – nhóm 2: bản ghi qua đời, các mục và trạng thái, thời điểm đóng hồ sơ lưu trú.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 0 trường hợp một người cao tuổi có hai hợp đồng Hiệu lực chồng thời gian, và 0 thao tác sửa thành công trên hợp đồng Hiệu lực hoặc phụ lục, trong mọi kịch bản kiểm thử.
- **SC-002**: Với bộ kiểm thử gồm hợp đồng có tới 5 phụ lục, 100% câu hỏi "nội dung hợp đồng tại ngày D" trả đúng giá trị tính tay theo BR-M02-09, và 100% chi phí trước ngày hiệu lực của phụ lục dùng giá trị cũ.
- **SC-003** *(sửa 2026-10-06, Q-307)*: 100% lần giường chuyển Trống (không có phân bổ tương lai) có thông báo cho hành chính trong vòng 5 phút; thứ tự danh sách phù hợp khớp 100% với thứ tự dấu Ưu tiên, ngày đăng ký (Q-394); 0 hồ sơ được hệ thống chọn sẵn. "5 phút" là chỉ tiêu nghiệm thu, đo từ lúc giường chuyển Trống tới lúc thông báo tới hành chính, với dữ liệu ở quy mô NFR-01 (CHK020, CHK049).
- **SC-004**: *(Sửa theo Q-394)* 100% lần đánh dấu, gỡ dấu Ưu tiên có lý do và có nhật ký.
- **SC-005**: 100% giường giữ chỗ cho hồ sơ chờ quá hạn CFG-M02-02 được trả về Trống và hành chính được báo chọn người tiếp theo trong đợt kiểm thử.
- **SC-006**: *(Sửa theo Q-395)* Với bộ 20 lượt vắng kiểm thử, 100% ngày vắng của nội trú được cung cấp cho 010 như ngày lưu trú (trừ các ngày từ chính ngày giải phóng giường); 100% lượt vắng tới CFG-M02-05 ngày có đúng một thông báo cho Quản lý viện; 0 yêu cầu do hệ thống tạo.
- **SC-007**: 0 lệnh "Kết thúc lưu trú" thành công khi còn đồ gửi, thuốc gửi, cảnh báo/sự cố mở, số dư hoặc tiền cọc chưa quyết toán, hoặc chưa bàn giao người cao tuổi mà không có ngoại lệ được duyệt.
- **SC-008**: 100% lần ghi nhận qua đời chấm dứt hợp đồng, giải phóng giường và dừng tính phí ngay trong cùng lệnh; 0 sự kiện tính phí, công việc hay thông báo định kỳ nào phát sinh cho người đã qua đời sau thời điểm qua đời (phí lưu trú của chính ngày qua đời là đúng quy tắc, Q-141) — trong phạm vi spec này, tiêu chí được kiểm bằng việc sự kiện qua đời kèm thời điểm được phát cho feature 005, 006, 009, 010, 011, 012 trong cùng lệnh; việc từng feature dừng đúng thuộc tiêu chí của feature đó (CHK033); 100% danh sách việc sau qua đời được nhắc cho tới khi đóng hồ sơ.
- **SC-009**: Hành chính xác định được người cao tuổi còn thiếu điều kiện tiếp nhận nào trong không quá 30 giây, không cần mở từng module khác; đo từ lúc mở lượt đăng ký của người đó tới lúc nêu đúng các điều kiện còn thiếu (CHK020).
- **SC-010**: Hành chính hoàn tất một lệnh "Cho tạm vắng" (gồm chọn người đón, người bàn giao, dự kiến trở lại) trong không quá 2 phút; đo từ lúc mở lệnh tới lúc lưu. SC-009 và SC-010 đo trên ít nhất 10 lần của hành chính đã được hướng dẫn, dữ liệu ở quy mô NFR-01, lấy trung vị (CHK020).
- **SC-011** *(bổ sung, CHK031)*: 0 hợp đồng có điều khoản khác chuẩn được "Gửi ký" khi chưa có yêu cầu "Duyệt điều khoản hợp đồng" Đã duyệt cho đúng nội dung đó (FR-025a); với đồng hồ giả lập, 100% hợp đồng qua ngày kết thúc mà chưa gia hạn hay kết thúc lưu trú mang dấu "quá hạn hợp đồng" từ ngày liền sau, và 100% hợp đồng quá hạn vượt CFG-M02-10 có đúng một lần báo Quản lý viện (FR-029).
- **SC-012** *(bổ sung, CHK032)*: Với đồng hồ giả lập, 100% yêu cầu thay đổi lưu trú Đã duyệt được áp dụng đúng một lần vào ngày hiệu lực, phụ lục chuyển Đã áp dụng trong cùng lần đó; 100% yêu cầu không còn thỏa điều kiện chuyển Áp dụng không thành và phụ lục chuyển Không áp dụng; 0 khoản chi phí của ngày trước ngày hiệu lực dùng giá trị mới (BR-M02-04, FR-042 → FR-045).

## Assumptions

- Số feature `004` theo bản đồ feature ở mục 4.2 `docs/phan-tich-yeu-cau.md` (UC-09 → UC-18) và trùng số tuần tự kế tiếp.
- Quy tắc dùng chung (nhóm dữ liệu, đính chính, vòng đời yêu cầu phê duyệt, nhật ký, tham số) theo feature 000; tập trạng thái người cao tuổi và điều kiện chặn theo feature 001; giường và phân bổ theo feature 003. Spec này không lặp lại các quy tắc đó.
- "Lượt đăng ký tiếp nhận" là một thực thể gắn với hồ sơ người cao tuổi Đang tiếp nhận (hồ sơ do feature 001 tạo trước); ERD 3.2 chưa có thực thể này (xem điểm báo lại 1).
- Thông báo giường Trống và danh sách phù hợp (BR-M02-01) áp dụng cho nội trú; hồ sơ chờ bán trú được xét thủ công theo sức chứa khu nghỉ.
- Hồ sơ chờ chuyển Đã tiếp nhận khi người đó được phân bổ giường (không đợi Hoàn tất tiếp nhận), vì từ lúc đó người đó không còn cần giường trống.
- "Từ chối" ở 6.2 được hiểu là gia đình không tiếp tục chờ (trạng thái cuối); từ chối một giường cụ thể nhưng vẫn chờ thì hồ sơ về Đang chờ.
- Hợp đồng có thêm trạng thái Đã hủy (từ Nháp hoặc Chờ ký) và lệnh "Trả về nháp" (Chờ ký → Nháp), không có ở 6.3.
- Kết thúc = lưu trú kết thúc tại/sau ngày kết thúc hợp đồng; Chấm dứt = kết thúc trước hạn, qua đời, hoặc hủy tiếp nhận sau khi hợp đồng Hiệu lực.
- Gia hạn hợp đồng dài hạn hoặc ngắn ngày được thực hiện bằng yêu cầu thay đổi "đổi thời gian" thành phụ lục; tái ký một hợp đồng mới là cách thay thế, chịu ràng buộc không chồng thời gian.
- Mọi yêu cầu thay đổi lưu trú đều cần duyệt (FR-043), không chỉ thay đổi ảnh hưởng chi phí hoặc loại lưu trú; Quản lý viện duyệt mọi yêu cầu, Hành chính chỉ duyệt thay đổi nhỏ (sửa 2026-10-11, Q-338).
- *(Đã chỉnh sửa 2026-09-28)* Hoàn cọc, cấn trừ cọc, số tiền thực nhận do feature 017 theo dõi (Kế toán); spec này chỉ dùng trạng thái đặt cọc và điều kiện quyết toán.
- Hành chính soạn giá riêng trong hợp đồng Nháp (ghi đè chính sách vắng bỏ theo Q-395); các điều khoản khác chuẩn này cần Quản lý viện duyệt trước khi gửi ký (FR-025a).
- Danh mục dịch vụ, đơn giá do Quản lý viện cấu hình (quyền C), vì Permission Matrix không có dòng riêng.
- Với loại vắng "Đi khám trong ngày" và "Lý do khác" không có dòng trong bảng ví dụ, hệ thống áp 100% và giữ giường (FR-053) cho tới khi cơ sở cấu hình.
- Ngày vắng tính theo ngày dương lịch, múi giờ Asia/Ho_Chi_Minh (DBR-25); ngày rời và ngày về đều là ngày vắng.
- Ghi nhận qua đời không bị chặn bởi điều kiện nào ngoài "có người xác nhận" (5.6); các việc còn lại được theo dõi bằng danh sách việc sau qua đời.
- "Bàn giao người cao tuổi" (6.8) là điều kiện bắt buộc không có ngoại lệ, vì liên quan an toàn người cao tuổi.
- Tham số mới đề xuất: CFG-M02-09 (chu kỳ nhắc danh sách việc sau qua đời, mặc định 1 ngày); CFG-M02-10 (số ngày quá hạn hợp đồng trước khi báo Quản lý viện, mặc định 7 ngày). **(Cập nhật 2026-10-01)** Q-20 → Q-29 và hai tham số này đã có ở mục 24.2 và Phụ lục 25, không còn là đề xuất; các chỗ còn ghi "đề xuất" trong spec là ghi nhận thời điểm clarify (CHK048).
- Tham số bổ sung 2026-11-20 (Q-420): CFG-M02-17 (chu kỳ nhắc ghi nhận phụ lục đã ký, mặc định 1 ngày); CFG-M02-18 (báo Quản lý viện khi phụ lục chưa ký sau ngày duyệt, mặc định 7 ngày). Không dùng lại CFG-M02-14 → 16 đã bỏ theo Q-380.
- Q-08 đã chốt theo mặc định (mục 24.2): bảng 6.7 là giá trị khởi tạo của CFG-M02-05; spec dùng giá trị đó và không cần nhãn [NEEDS CLARIFICATION] (Q-204) (CHK044).
- Bản scan hợp đồng đã ký, phụ lục, lượt vắng, bản ghi qua đời, bằng chứng và hồ sơ kết thúc lưu trú là dữ liệu gắn hồ sơ người cao tuổi, lưu giữ theo CFG-M15-03 (feature 000 FR-050); bằng chứng thu cọc thuộc feature 017 (CHK043).
- Dữ liệu spec này cung cấp cho feature 010, liệt kê tập trung (CHK045): với mỗi ngày trong thời gian tính phí — hợp đồng hiệu lực và đơn giá đã ghi (FR-024, FR-036), có mặt hay vắng, lượt vắng, đã giải phóng giường hay chưa, dấu "chưa vào ở" (FR-052, FR-074; Q-395); với bán trú — hệ số từng buổi (FR-060) và ngày khu bán trú nghỉ (FR-060a); phiên bản đơn giá, kể cả hiệu lực lùi (FR-035); mốc dừng tính phí, đổi ngày kết thúc dự kiến, hủy hồ sơ kết thúc, dấu "quá ngày dự kiến" (FR-066, FR-066a); thời điểm qua đời (FR-070); Hủy tiếp nhận sau ngày bắt đầu hợp đồng (FR-075a); mọi lần hệ số của một ngày đã cung cấp thay đổi (FR-056, FR-061).
- Bảng trạng thái của feature 001 dẫn điều kiện "hợp đồng Hiệu lực và đặt cọc đạt (004)"; điều kiện "không sớm hơn ngày bắt đầu hợp đồng" của FR-075 nằm trong điều kiện (b) của FR-004 mà feature 001 dùng nguyên, nên bảng của feature 001 không cần thêm dòng (CHK046).
- Các lần nhắc "mỗi ngày" ở FR-021, FR-029, FR-066a, FR-076 gắn với lần chạy hằng ngày của Bộ lập lịch, không phải ngưỡng nghiệp vụ; tài liệu nguồn không đặt mã CFG cho chu kỳ này (xem "Điểm cần báo lại") (CHK049).

## Điểm cần báo lại về tài liệu nguồn

Ngày 2026-09-25, các điểm đã chốt đã được đưa vào `docs/business/nghiep-vu.md` và `docs/phan-tich-yeu-cau.md` theo yêu cầu. Danh sách dưới đây ghi nơi đã phản ánh và các điểm còn mở.

**Đã phản ánh vào tài liệu nguồn**

1. Thực thể lượt đăng ký tiếp nhận, đặt cọc, hồ sơ kết thúc lưu trú, bản ghi qua đời: ERD miền B và mô tả thực thể ở 3.2.
2. Nghĩa của "Từ chối" và "Hủy chờ", hồ sơ chờ Đã tiếp nhận khi được phân bổ giường (Q-29); BR-M02-01 không đề xuất khi giường có phân bổ tương lai hoặc phòng cách ly: 6.2, BR-M02-01.
3. Vòng đời hợp đồng (Trả về nháp, Đã hủy, Kết thúc khác Chấm dứt): 6.3.
4. Hợp đồng quá hạn vẫn Hiệu lực, gắn dấu, báo Quản lý viện sau CFG-M02-10 (Q-20): BR-M02-05, Phụ lục 25.
5. Chốt chi phí kỳ cuối trước lệnh Kết thúc lưu trú; quá ngày kết thúc dự kiến thì sinh bù (Q-21, Q-26): BR-M11-08, 15.7, 6.8, dòng "→ Kết thúc lưu trú" của 5.6.
6. Mốc tính phí từ ngày bắt đầu hợp đồng (Q-22), giữ phí khi Hủy tiếp nhận muộn (Q-27), phải có giường từ ngày bắt đầu (Q-28): 6.3, dòng "Đang tiếp nhận → Đang lưu trú" của 5.6.
7. Quản lý viện duyệt điều khoản hợp đồng khác chuẩn (Q-23): 6.3, chú thích ⁶ của Permission Matrix 4.4; chỉ người đại diện xem hợp đồng: chú thích ⁷.
8. Mọi thay đổi lưu trú đều cần duyệt: 6.6.
9. Quy tắc tra bảng phí vắng (ngày vắng, loại vắng không có dòng, ngưỡng giữ giường) và đếm lại ngày khi nằm viện (Q-24): 6.7.
10. Hệ số phí khi giữ tiếp, khi giải phóng và khi chờ quyết định: BR-M02-07.
11. Dịch vụ và đơn giá do Quản lý viện cấu hình: dòng "Dịch vụ, đơn giá" của Permission Matrix 4.4.
12. Danh sách việc sau qua đời là ngoại lệ của BR-M01-05: BR-M01-05 (ngoại lệ 3) và 6.8.
13. Hợp đồng giữ đơn giá lúc ký (Q-25): 6.3, BR-M11-02, DBR-16, quan hệ HOP_DONG – CHI_PHI trong ERD miền E.
14. Mã Q-20 → Q-29 ở mục 24.2; tham số CFG-M02-09, CFG-M02-10 ở Phụ lục 25.

**Còn mở**

1. **Q-08 (giá trị bảng chính sách phí khi vắng)** vẫn mở ở mục 24.1; spec dùng bảng ví dụ 6.7 làm mặc định (FR-050). Quản lý viện cần chốt giá trị, gồm dòng cho "Đi khám trong ngày", "Lý do khác" và thời hạn giữ giường của dòng "Về nhà, đi chơi". **(Cập nhật, 2026-10-01)** Q-08 đã chốt theo mặc định và chuyển sang 24.2: bảng 6.7 là giá trị khởi tạo, viện nhập bảng thật qua cấu hình; trường hợp chưa có dòng chính sách vẫn xử lý bằng dấu "không có dòng chính sách". Cần Kế toán, Quản lý viện đối chiếu khi triển khai (24.4). Spec không đổi.
2. **Mã yêu cầu phê duyệt riêng của feature này** ("Duyệt điều khoản hợp đồng", "Quyết định giữ giường khi vắng", đề nghị điều chỉnh điểm, ngoại lệ kết thúc) chưa được liệt kê tập trung trong tài liệu nguồn; có thể bổ sung một bảng loại yêu cầu phê duyệt ở 6.6 khi các module khác cũng có đủ loại yêu cầu.

**(2026-09-28, checklist cross-feature CHK012)** Kịch bản 4 của User Story kết thúc lưu trú đã được sửa: giường chuyển Chờ vệ sinh, chỉ về Trống khi vệ sinh trả giường Hoàn thành (BR-M03-09), khớp FR-012, FR-070.

**(2026-09-28, góp ý nghiệp vụ Q-207 → Q-222) Tài liệu nguồn đã thay đổi, spec cần rà lại.** *(2026-09-29: mọi điểm dưới đây đã xử lý, xem nhãn "Đã xử lý" từng điểm.)* Các điểm dưới đây đã có trong `docs/business/nghiep-vu.md` và `docs/business/luong-nghiep-vu.md`; spec **chưa** được sửa theo, và cần chạy `/speckit-clarify` hoặc cập nhật FR tương ứng.

1. **[Đã xử lý 2026-09-28, đồng bộ spec 017]** **Đặt cọc do Kế toán thu và ghi nhận (Q-211, Q-212, Q-219; 6.5, UC-12).** User Story 4 ("không thu tiền"), mục Phạm vi dòng 73 và dòng 88 ("Thu tiền, hoàn cọc: hệ thống kế toán") không còn đúng. Kế toán ghi từng lần thu cọc (tiền mặt hoặc chuyển khoản đã đối soát). Đặt cọc tự chuyển Đã đáp ứng khi tổng tiền đã thu đủ. Tiền cọc theo dõi riêng, không vào số dư.
2. **[Đã xử lý 2026-09-28: FR-063 (h), FR-064, FR-065, FR-071, SC-007]** **Điều kiện kết thúc lưu trú mới (Q-222; 5.6, 6.8).** Thêm điều kiện "số dư và tiền cọc đã quyết toán" (Kế toán thực hiện, Quản lý viện được duyệt ngoại lệ). Khi qua đời, đây là một mục của danh sách việc sau qua đời.
3. **[Đã xử lý 2026-09-28: viết thành spec riêng 018-residence-registration theo lựa chọn của người dùng; spec này chỉ cung cấp sự kiện Hoàn tất tiếp nhận, phụ lục gia hạn, Kết thúc lưu trú, Qua đời]** **Khai báo tạm trú, lưu trú (Q-208, Q-215 còn mở; 6.10, BR-M02-11 → 14, UC-80, 81, DBR-33).** Chức năng mới của Module 02: Hành chính ghi khai báo với công an; hệ thống nhắc hạn, gia hạn và khai báo xóa khi kết thúc lưu trú, qua đời. Đề xuất đưa vào spec này dưới dạng User Story mới. Q-215 còn mở, dùng theo mặc định Q-215.
4. **[Đã xử lý 2026-09-28: FR-048]** **Nguy kịch – "đưa về nhà" (Q-218; 9.5, BF-17).** Cho tạm vắng có thêm lý do "về nhà theo nguyện vọng cuối đời"; Hành chính lập hồ sơ kết thúc lưu trú khi gia đình quyết định.

**(2026-10-01) Đánh giá checklist business-rules** – 50 mục được đối chiếu. Spec được sửa cho khớp tài liệu nguồn ở một điểm: giường giải phóng khi vắng và tạm vắng không giữ giường chuyển Chờ vệ sinh, không phải Trống (BR-M03-09; User Story 6 kịch bản 5, 7 và FR-056 trước đó còn ghi "Trống", trái FR-054). Bảy điểm là đề xuất mới chưa có trong tài liệu nguồn, cần ghi vào 6.1 → 6.8 khi rà lại nguồn: (a) lệnh "Cập nhật lượt đăng ký" và "Cập nhật tình huống đặc biệt", ngày đăng ký không sửa sau khi có hồ sơ chờ (FR-001, FR-007); (b) loại thay đổi lưu trú "đổi lịch đến (bán trú)" (FR-037); (c) dòng "Quản lý quyết định" ngay từ ngày vắng thứ nhất thì giữ tạm, 100%, chờ quyết định (FR-056); (d) đính chính lượt vắng vượt ngưỡng thì tạo yêu cầu chỉ để đặt hệ số (FR-061); (e) quyền xem nguyên nhân tử vong (FR-069; cần thêm vào 19.3); (f) chạy bù các việc hằng ngày của Bộ lập lịch (FR-077); (g) định nghĩa "lượt trống hiện tại", cách tính chu kỳ chờ, hệ thống đánh dấu sẵn "từng lưu trú tại viện" (FR-012, FR-009, FR-007). Một điểm cần mã CFG nếu viện muốn đổi: chu kỳ nhắc "mỗi ngày" ở FR-021, FR-029, FR-066a, FR-076. *(Đã xử lý 2026-10-01: Q-275 ở 24.2, các quy tắc mang mã BR-M02-15 → BR-M02-21; cuối các mục 6.8, 19.3. Mã CFG cho chu kỳ nhắc "mỗi ngày" chưa tạo, chỉ cần khi viện muốn đổi.)*

**(2026-10-05) Thay đổi do chủ dự án chốt Q-280 → Q-286.** *(Đã xử lý 2026-10-06: spec đã sửa theo các quyết định dưới đây, xem mục "Cập nhật 2026-10-06" ở Clarifications)*

- **Q-282** – bỏ vai trò Nhân viên vệ sinh và nghiệp vụ vệ sinh (7.5, BR-M03-08, 11, 12, 14, UC-71 → 73); giường kết thúc phân bổ chuyển "Chờ sẵn sàng", Trưởng tầng hoặc Người phụ trách ca "Xác nhận giường sẵn sàng" (nghi nhiễm thì bắt buộc xác nhận đã khử khuẩn) (BR-M03-09, 10, UC-74); nhân viên không dùng hệ thống chỉ có hồ sơ nhân viên. Ảnh hưởng: User Story 2, User Story 6, FR-012, FR-054, FR-056, FR-070 (giường Chờ vệ sinh).
- **Q-286** – bán trú không qua đêm; người cần ở lại qua đêm phải thuê giường bằng nội trú ngắn ngày; giá bán trú theo dịch vụ đăng ký (3.3). Ảnh hưởng: loại hình lưu trú và hợp đồng bán trú; người bán trú ở lại qua đêm phải có hợp đồng hoặc phụ lục nội trú ngắn ngày.

**(2026-10-06) Thay đổi do chủ dự án chốt Q-292 → Q-299 (rà soát tài liệu nguồn).** *(Đã xử lý 2026-10-06: spec đã viết lại, xem mục "Cập nhật 2026-10-06, lượt 2" ở Clarifications.)*

- **Q-297** – danh mục dịch vụ có dịch vụ "chăm sóc" riêng cho từng mức chăm sóc; hợp đồng đăng ký dịch vụ ứng với mức hiện hành; phụ lục đổi mức thì đổi luôn dịch vụ chăm sóc; nhu cầu chăm sóc không có giá (6.4, BR-M02-04, BF-08 bước 4). Ảnh hưởng: FR-034 → FR-036, FR-042 (danh mục dịch vụ chăm sóc theo mức; phụ lục đổi mức đổi luôn dịch vụ chăm sóc).

**(2026-10-06) Rà tham chiếu tới tài liệu nguồn.** *(Đã xử lý 2026-10-06: xem mục "Cập nhật 2026-10-06, lượt 3" ở Clarifications.)*

- **Q-289** – người bán trú chuyển sang nội trú (gồm nội trú ngắn ngày để ở lại qua đêm) phải khai báo tạm trú, lưu trú như khi Hoàn tất tiếp nhận nội trú (6.10, BR-M02-11, 3.3, BF-08). Ảnh hưởng: FR-033b (thêm sự kiện phụ lục đổi loại lưu trú được áp dụng; hợp đồng mới Hiệu lực kèm loại lưu trú), feature 018 FR-001a.
- Bổ sung mã truy vết, không đổi yêu cầu: Q-225 (FR-031), Q-276 (FR-042), Q-230 (FR-063 (h)), UC-84 (FR-048). Q-224 (số dư khác 0 sau trạng thái cuối) thuộc feature 017; spec này không có yêu cầu riêng.

**(2026-10-06) Thay đổi do chủ dự án chốt Q-300 (quy trình tiếp nhận thực tế).** *(Đã xử lý 2026-10-06: xem mục "Cập nhật 2026-10-06, lượt 4" ở Clarifications.)*

- **Q-300** – quy trình thực tế: đăng ký → lập hợp đồng (gia đình chọn loại lưu trú, mức chăm sóc, dịch vụ) → đặt cọc → Hoàn tất tiếp nhận. Bác sĩ vẫn đánh giá đầu vào, trước hoặc sau khi lập hợp đồng; mức của hợp đồng Hiệu lực phải trùng mức hiện hành mới Hoàn tất tiếp nhận được (4, 5.3, 5.6, 6.1, 6.3, 6.4, BR-M02-22, BF-01 bước 9, 14 và nhánh ngoại lệ). Ảnh hưởng: User Story 1, Edge Cases, FR-004 (e), FR-005, FR-025, FR-025b (mới). Mức của thông báo lệch mức ở FR-025b chưa được tài liệu nguồn nêu (spec 009 Q-108), cần chốt khi rà lại nguồn. *(Đã xử lý 2026-10-06: Q-302, Trung bình cho Hành chính; Q-301 cho phép chọn giường theo mức của hợp đồng trước khi đánh giá.)*

**(2026-10-06) Thay đổi do chủ dự án chốt Q-306 (hệ thống không tự sinh dữ liệu, công việc).** *(Đã xử lý 2026-10-06: spec đã viết lại, xem mục "Cập nhật 2026-10-06, lượt 5" ở Clarifications.)*

- **Q-306** – Yêu cầu đổi mức chăm sóc sau đánh giá lại do Hành chính lập (BR-M01-03). Phụ lục đổi mức có hiệu lực chỉ báo điều dưỡng phụ trách xem xét kế hoạch, không tạo yêu cầu (BR-M04-20). Hồ sơ kết thúc lưu trú: sự kiện sau ngày kết thúc dự kiến không còn là sự kiện tính phí, quá ngày thì sự kiện trở lại danh sách gợi ý chi phí, thay cho "dừng sinh", "sinh bù" (6.8, BR-M11-08, Q-21, Q-26 sửa). Khai báo tạm trú do Hành chính lập khi được nhắc (BR-M02-11, 13, 14). Nguyên tắc chung: mọi bản ghi do actor lập bằng lệnh; hệ thống chỉ gợi ý từ dữ liệu đã có, tự chuyển trạng thái theo thời gian, cảnh báo, leo thang, nhắc, kiểm tra và thực hiện tác động kèm theo lệnh (1.3, 24.2). FR cần rà (dò theo từ khóa, chưa đối chiếu từng FR): FR-036, FR-039, FR-056, FR-066, FR-066a, FR-070, FR-074.

**(2026-10-06) Thay đổi do chủ dự án chốt Q-307 (bỏ gợi ý, đề xuất, yêu cầu và sự cố do hệ thống tự tạo).** *(Đã xử lý 2026-10-06: spec đã viết lại, xem mục "Cập nhật 2026-10-06, lượt 5" ở Clarifications.)*

- **Q-307** – Danh sách chờ: bỏ đề xuất \[3\] hồ sơ và CFG-M02-01; khi giường nội trú về Trống, hệ thống báo Hành chính, Hành chính tự chọn từ danh sách phù hợp sắp theo điểm, chọn người không đứng đầu thì ghi lý do (6.2, BR-M02-01, 02, UC-10 đổi thành "Chọn hồ sơ chờ khi có giường trống"). Bỏ yêu cầu quyết định giữ giường: Quản lý viện được báo và ghi quyết định bằng lệnh trên lượt vắng (BR-M02-07, 17, 18). Chi phí khi kết thúc lưu trú: Hành chính tự lập khoản, không có danh sách gợi ý (6.8, BR-M11-08). Giữ: cảnh báo do hệ thống tạo và leo thang, nhắc, thông báo; bản ghi kèm lệnh của actor; số liệu tính để hiển thị (24.2).

**(2026-10-10) Plan 004, điểm báo lại 1 → 7.** *(Đã xử lý 2026-10-10: Q-312 (BR-M02-20), Q-313, Q-311, Q-322, Q-323; sửa FR-015, FR-039, FR-064, User Story 8, câu dưới bảng loại yêu cầu; thêm FR-078. Câu dẫn `docs/phan-tich-yeu-cau.md` giữ làm lịch sử.)*

**(2026-10-11) Đối chiếu tài liệu gốc DOCX và rà soát bổ sung (báo cáo audit 2026-10-11, không lưu trong kho mã).** *(Đã xử lý 2026-10-11: Q-337 → Q-345; sửa FR-004, FR-043, User Story 1 kịch bản 3, User Story 5 (đoạn mô tả, kịch bản 6, 9), Assumptions; xem mục "Cập nhật 2026-10-11" ở Clarifications.)*


**(2026-10-18) Đồng bộ Q-356.** *(Đã xử lý 2026-10-18: Clarifications "Cập nhật 2026-10-18", FR-001, FR-004a, Key Entities.)* Còn báo lại: plan, data-model, contracts, tasks chưa cập nhật theo FR-001, FR-004a; cần /speckit-plan và /speckit-tasks. *(Đã xử lý 2026-10-18: plan, research, data-model, contracts, quickstart, tasks đã cập nhật.)*

**(2026-10-18) Đồng bộ feature 009 FR-001a (đối tượng thông tin).** *(Đã xử lý 2026-10-18: Clarifications "Cập nhật 2026-10-18, lượt 2", FR-078.)* Còn báo lại: plan, contracts, tasks của 004 chưa khai đối tượng thông tin cho các sự kiện gửi người thân. *(Đã xử lý 2026-10-18: plan, research đã khai (004 không tự gửi người thân).)*

**(2026-10-18) Đồng bộ Q-357 → Q-364.** *(Đã xử lý 2026-10-18: Clarifications "Cập nhật 2026-10-18, lượt 3".)* Q-361 làm rõ FR-004a (lý do của lệnh, không có trường riêng).

**(2026-10-22) Đồng bộ Q-379, Q-385.** *(Đã xử lý 2026-10-22: Clarifications "Cập nhật 2026-10-22", Clarification 2026-09-28 về sửa sai tiền cọc, User Story 4 kịch bản 2, bảng nhóm dữ liệu, FR-063 (h), FR-064, FR-068.)* Còn báo lại: plan, contracts, tasks chưa cập nhật.

**(2026-10-22, sau plan) Câu chữ User Story 4 kịch bản 4.** *(Đã xử lý 2026-10-22: đổi "được đảo" thành "được sửa bằng giao dịch điều chỉnh", theo Q-385; plan 004 điểm báo lại 10.)*

**(2026-10-22) Q-387.** *(Đã xử lý 2026-10-22: Clarifications "Cập nhật 2026-10-22", FR-071a.)*
