# Feature Specification: Chi phí phát sinh

**Feature Branch**: `010-incurred-costs`

**Created**: 2026-09-26

**Status**: Draft

**Input**: User description: "Quản lý chi phí phát sinh của người cao tuổi theo docs/business/nghiep-vu.md Module 11 (mục 15): chi phí nháp được tự sinh từ sự kiện của các module khác (ngày lưu trú theo chính sách vắng, buổi bán trú, dịch vụ tính phí hoàn thành, vật phẩm tiêu hao, hoạt động có phí, liều thuốc nguồn viện, người thân ở lại) và luôn trỏ về bản ghi nguồn; đơn giá theo phiên bản tại ngày phát sinh; chi phí trong gói ghi số tiền 0; vòng đời Nháp → Đã kiểm tra → Đã duyệt → Đã chốt; sai sót sau chốt bằng khoản điều chỉnh; chia phí tháng theo ngày; xuất dữ liệu kỳ đã chốt cho kế toán. Không thu tiền, không hạch toán."

## Clarifications

### Session 2026-09-26

- Q: Chốt được thực hiện theo bảng chi phí của từng người cao tuổi hay một lần cho cả viện? → A: Theo bảng chi phí của từng người cao tuổi; kỳ chi phí của viện Đã chốt khi mọi bảng của kỳ đã chốt; kỳ cuối là một bảng bình thường có ngày kết thúc sớm (đề xuất Q-131).
- Q: Khoản chi phí loại Thuốc hiển thị tên thuốc cho ai? → A: Người xem chi phí chỉ thấy "Thuốc" + mã vật phẩm + số lượng + đơn giá + thành tiền; tên thuốc, hàm lượng chỉ hiện với người có quyền xem thuốc của người cao tuổi đó; file kế toán dùng mã vật phẩm (đề xuất Q-133).
- Q: CFG-M11-01 "Ngày chốt kỳ chi phí" là ranh giới kỳ hay hạn chốt? → A: Kỳ luôn là tháng dương lịch; CFG-M11-01 là hạn phải chốt xong các bảng của kỳ vừa kết thúc, dùng để nhắc (đề xuất Q-132).

### Session 2026-09-27

- Q: Nếu sau khi kỳ cuối đã chốt vẫn phát sinh chi phí trước lệnh Kết thúc lưu trú, điều kiện "chi phí đã chốt" xử lý thế nào? → A: Điều kiện vẫn Đạt; khoản phát sinh thêm thành khoản điều chỉnh bổ sung ở bảng sau kỳ cuối, hành chính được nhắc mỗi CFG-M02-09 tới khi bảng đó chốt (đề xuất Q-134).
- Q: Khoản "thiếu đơn giá" lấy đơn giá bằng cách nào? → A: Quản lý viện tạo phiên bản đơn giá có ngày hiệu lực lùi, chỉ cho khoảng chưa có phiên bản nào (không chồng khoảng, DBR-08); hệ thống tự tính lại các khoản thiếu đơn giá trong khoảng đó; không nhập đơn giá tay cho khoản (đề xuất Q-135).
- Q: "Chi phí tạm tính" hiển thị cho người thân được tính từ những khoản nào? → A: Mọi khoản chưa hủy, chưa chốt (Nháp, Đã kiểm tra, Đã duyệt), trừ khoản nhập tay và mua hộ chưa được Quản lý viện duyệt; chỉ hiện tổng theo loại, nhãn "tạm tính, chưa chốt" (đề xuất Q-136).
- Q: Khi số tiền mua hộ thực tế cao hơn số đã được đồng ý, khoản chi phí được xử lý thế nào? → A: Cho ghi đã mua; khoản mang dấu "vượt số tiền đã đồng ý"; Quản lý viện bắt buộc nhập lý do khi duyệt; người đại diện được báo phần vượt khi khoản được duyệt (đề xuất Q-137). *(Sửa ở Session 2026-09-30: chỉ áp khi vượt không quá CFG-M11-06, Q-251.)*
- Q: Với hợp đồng bán trú tính theo giá tháng, phí của từng buổi được tính thế nào? → A: Phí buổi = giá tháng / số buổi có lịch trong tháng × hệ số trạng thái có mặt; chênh lệch làm tròn dồn vào buổi có lịch cuối cùng của tháng (đề xuất Q-138).
- Q: Thuốc mua hộ sau đó được dùng theo liều có bị tính phí hai lần không? → A: Không; thuốc mua hộ được tiếp nhận ở feature 006 với nguồn "gia đình gửi", liều không sinh khoản Thuốc, chỉ tính một lần ở khoản Mua hộ (đề xuất Q-139).
- Q: Người bán trú đến vào ngày không có lịch, hoặc có lịch nhưng khu bán trú nghỉ, tính phí thế nào? → A: Ngày đến ngoài lịch tính một buổi phát sinh hệ số 100% theo đơn giá buổi, ngoài giá tháng; buổi trùng ngày nghỉ không tính và không đếm vào số buổi chia giá tháng (đề xuất Q-140).
- Q: Có tính phí lưu trú cho ngày người cao tuổi qua đời không? → A: Có, trọn ngày theo hệ số của ngày đó; "dừng từ thời điểm qua đời" áp cho sự kiện sau thời điểm đó (đề xuất Q-141).

### Cập nhật 2026-09-27 (đồng bộ với spec 011)

Spec 011 đã chốt nguồn "suất ăn người thân" (FR-043 của spec 011): mỗi suất của người thân ở lại có đăng ký ăn, chỉ khi lượt Đang ở lại, là một bản ghi nguồn; suất bị hủy trước giờ bữa thì khoản tương ứng bị hủy; sau giờ bữa không hủy vì người thân không ăn. Bảng nguồn FR-005 và bảng giao tiếp được cập nhật; điểm báo lại 14 phần 011 đã hoàn tất.

### Cập nhật 2026-09-27 (đồng bộ với spec 014)

Spec 014 và tài liệu nguồn (8.8, 8.9, 3.4, BR-M04-18, Q-167, Q-170, Q-173, Q-176) đã chốt:
- Nguồn "điểm danh có mặt ở buổi hoạt động có thu phí": với chuyến đi là bản ghi điểm danh rời viện, ngày tính phí là ngày rời viện thực tế; lượt "bỏ giữa chừng" vẫn tính; lượt Vắng và "Không ghi nhận" không tạo khoản (bảng nguồn được sửa).
- Hủy lượt đến từ đính chính điểm danh và từ Hủy ghi nhận điểm danh rời viện (bảng giao tiếp được sửa).
- Phí buổi của bán trú dùng giờ về theo ngày do feature 005 quản lý, có thể dời vì đồng ý về muộn; spec 014 không tạo khoản riêng cho phần giờ thêm (Q-138, Q-140 áp như cũ).

### Cập nhật 2026-09-28 (đồng bộ với spec 016, rà chéo)

Spec 016 (báo cáo chi phí 18.4) tính tỷ lệ tự sinh / nhập tay theo trường **nguồn sinh** của FR-014: tự sinh = tự động, mua hộ, điều chỉnh do hệ thống tạo (FR-027); nhập tay = nhập tay, điều chỉnh do Hành chính lập (UC-63). Khoản điều chỉnh tính vào kỳ của bảng chứa nó (FR-002a, FR-003); "bảng chưa chốt" gồm cả bảng thường và bảng bổ sung. Dòng giao tiếp "Gửi Module 14" đổi thành "Gửi 016" với đủ dữ liệu tối thiểu. Không có thay đổi về hành vi của spec này.

### Cập nhật 2026-09-28 (đồng bộ với spec 017, góp ý nghiệp vụ Q-211, Q-212, Q-219)

Tài liệu nguồn (1.2, 15.1, 15.6, 15.9, BR-M11-11, BR-M11-13, BR-M11-15) và spec 017 đã chốt; spec này được sửa theo checklist consistency của spec 017 (CHK014 → CHK019):
- Người xuất file kế toán đổi từ Hành chính sang **Kế toán** (FR-039, FR-041, FR-043, User Story 7). Hành chính vẫn kiểm tra và gửi chốt.
- FR-042 giới hạn lại: feature này không thu tiền, nhưng số dư, công nợ và trừ bảng chi phí vào số dư thuộc feature 017.
- Thêm FR-038a (tổng chi phí chưa chốt cho feature 017) và hai dòng giao tiếp "Gửi 017", "Nhận 017" (sự kiện bảng Đã chốt, dấu "số dư không đủ" cho đề nghị mua hộ).
- Q-134 giữ nguyên; feature 017 FR-022 đã được sửa để bảng bổ sung chưa chốt không chặn quyết toán, nhất quán với FR-034a.

### Session 2026-09-30 (rà soát vận hành)

- Q: Mua hộ có số tiền thực tế vượt nhiều so với số đã đồng ý thì sao? → A: Vượt không quá CFG-M11-06 (mặc định \[10%\]) hoặc số thực tế vẫn không quá CFG-M11-02: giữ như Q-137. Vượt hơn: Hành chính phải xin đồng ý bổ sung cho số tiền mới trước khi ghi đã mua (người đại diện hoặc Quản lý viện); riêng thuốc, vật tư y tế mua gấp được ghi đã mua trước với dấu "mua gấp vượt số tiền đã đồng ý", Quản lý viện duyệt kèm lý do, người đại diện được báo (Q-251).

### Session 2026-10-01 (/speckit-clarify, checklist cross-feature)

- Q: Sau khi đề nghị mua hộ đã có một lần đồng ý bổ sung, mức vượt CFG-M11-06 tính trên số tiền nào? → A: Trên số của lần đồng ý hoặc duyệt có hiệu lực gần nhất; không giới hạn số lần xin đồng ý bổ sung; mỗi lần đều được lưu (Q-259).
- Q: Ngoại lệ "mua gấp thuốc, vật tư y tế" dựa trên căn cứ nào, và lần đồng ý bổ sung theo vòng đời nào? → A: Chỉ dùng được khi mục mua thuộc loại thuốc hoặc vật tư y tế của danh mục vật phẩm và có tên Bác sĩ hoặc Điều dưỡng yêu cầu mua gấp. Lần đồng ý bổ sung theo quy tắc như lần đầu (FR-023a, nhắc chờ lâu); Hành chính rút được yêu cầu bổ sung khi chưa có quyết định, đề nghị về Được phép mua với số cũ (Q-269).

### Cập nhật 2026-10-06 (đồng bộ Q-280 → Q-288, quyết định của chủ dự án)

- **Q-284**: yêu cầu mua sắm của bộ phận (15.10, BR-M11-17 → 20, UC-94, UC-95) là nghiệp vụ khác với đề nghị mua hộ: do Phụ trách bộ phận lập, Quản lý viện duyệt chi phí, Kế toán đối chiếu chứng từ, và không sinh khoản chi phí cho người cao tuổi. Thêm vào Ngoài phạm vi và FR-023. Việc Quản lý viện duyệt từng khoản mua hộ (FR-015) không đổi.
- **Q-286**: bán trú không qua đêm. Buổi bán trú (kể cả buổi phát sinh) nằm trong ngày; người bán trú ở lại qua đêm được ghi bằng nội trú ngắn ngày nên khoảng đó tính phí lưu trú, không tính buổi bán trú. Giá bán trú theo dịch vụ đăng ký trong hợp đồng (FR-008 đã đúng). Bổ sung FR-005b (c).
- **Q-285**: không dùng cổng thanh toán; không ảnh hưởng spec này (thu tiền thuộc feature 017).

### Cập nhật 2026-10-06, lượt 2 (đồng bộ Q-292 → Q-299, quyết định của chủ dự án sau rà soát tài liệu nguồn)

- **Q-297**: giá theo mức chăm sóc là dịch vụ "chăm sóc" riêng của từng mức, đăng ký trong hợp đồng (feature 004 FR-034). Khoản phí chăm sóc là khoản thuộc hợp đồng, đơn giá theo FR-008; phụ lục đổi mức chăm sóc đổi dịch vụ từ ngày hiệu lực, chi phí trước ngày đó tính theo dịch vụ cũ (BR-M02-04). Nhu cầu chăm sóc không sinh chi phí. Sửa FR-008.

### Cập nhật 2026-10-06, lượt 3 (rà tham chiếu tới tài liệu nguồn)

- Bổ sung mã truy vết, không đổi yêu cầu: Q-228 ở FR-038a (tổng chi phí chưa chốt của mọi bảng chưa chốt); Q-230 ở FR-034a (bảng bổ sung chưa chốt không chặn quyết toán).

### Cập nhật 2026-10-06, lượt 4 (đồng bộ Q-306, Q-307: hệ thống không tự sinh khoản chi phí)

- **Q-306, Q-307**: Hành chính lập từng khoản theo kỳ (BR-M11-01). Mỗi khoản theo sự kiện tham chiếu đúng một **sự kiện tính phí** (bảng 15.2) làm bản ghi nguồn. Hành chính tìm bản ghi nguồn bằng tra cứu theo người cao tuổi, loại sự kiện, khoảng ngày, và lập được từng khoản hoặc hàng loạt. Hệ thống không đưa danh sách sự kiện chưa lập khoản, không gợi ý khoản, không có dấu "không tính". Việc chốt bảng không bị chặn vì còn sự kiện chưa lập khoản.
- Giữ các kiểm tra khi lập: sự kiện phải thuộc bảng 15.2, trong thời gian tính phí, chưa có khoản đang hiệu lực cho cùng đơn vị tính phí. Đơn giá, hệ số, số tiền của khoản theo sự kiện do hệ thống tính theo mục C khi lập (tác động kèm lệnh), người dùng không nhập.
- Giữ tính lại, đưa về Nháp, hủy khoản chưa chốt khi bản ghi nguồn đổi (BR-M11-05). Sau chốt, hệ thống chỉ báo Hành chính; Hành chính lập khoản điều chỉnh và tự nhập số tiền chênh lệch, hệ thống không tính sẵn số đó. Bỏ "khoản điều chỉnh do hệ thống tạo".
- Bỏ Bộ lập lịch sinh khoản, sinh bù, mở bảng đầu kỳ và danh sách "sự kiện không sinh chi phí". Ngày lưu trú là số liệu tính từ dữ liệu feature 004. Bảng thường được lập cùng khoản đầu tiên của người đó trong kỳ. Bảng bổ sung được lập cùng khoản điều chỉnh cần nó. Bảng kỳ cuối được tạo cùng lệnh lập hồ sơ kết thúc lưu trú (BR-M11-08). Kỳ của viện đổi trạng thái theo lịch.
- Kỳ cuối: Hành chính lập trước phí lưu trú tới ngày kết thúc dự kiến (dấu "lập trước"). Điều kiện "chi phí kỳ cuối đã chốt" thêm vế kiểm tra mọi ngày tới ngày kết thúc dự kiến, và mọi ngày đã qua khi quá ngày dự kiến, đều có khoản trong bảng đã chốt. Có thêm lời nhắc cho người có thời gian tính phí mà chưa có bảng thường sau ngày cuối kỳ.
- Viết lại: Phạm vi mục 2; User Story 1; các kịch bản của User Story 2 → 6 có Bộ lập lịch hoặc khoản tự sinh; Edge Cases; bảng nhóm dữ liệu; ba bảng trạng thái; FR-002, FR-004, FR-005 → 007, FR-011 → 014, FR-016, FR-020, FR-024, FR-027, FR-029, FR-031, FR-034 → 036, FR-043, FR-044; bảng giao tiếp; Key Entities; SC-001, 005, 006, 008, 010; Assumptions.

### Cập nhật 2026-10-10, lượt 2 (đồng bộ Q-311, Q-333 sau rà soát điểm báo lại của plan)

- **Q-333**: kỳ chi phí của viện chuyển Đang mở vào ngày 1 là chuyển trạng thái theo giờ, không lập bảng hay khoản. Ghi ở bảng trạng thái kỳ.
- **Q-311**: mức nhắc đề nghị mua hộ chờ đồng ý là Trung bình (bảng FR-044).
- User Story 5: kịch bản 7 đặt lại trước kịch bản 8, 9.

### Cập nhật 2026-10-11 (đồng bộ Q-337 → Q-345 sau đối chiếu tài liệu gốc DOCX)

Chủ dự án chốt Q-337 → Q-345 (docs/business/nghiep-vu.md 24.2) sau khi đối chiếu với tài liệu gốc DOCX "nghiep-vu-quan-ly-vien-duong-lao.docx" (lưu ngoài kho mã từ 2026-10-15; bản cũ ở commit a2ff357); các Q đã chốt trước được giữ. Thay đổi ở spec này:

- FR-013: nguồn không còn dẫn câu cũ "nhân viên chủ yếu xác nhận" của 1.3.
- **Q-341**: người thân không gửi yêu cầu mua hộ qua cổng; gia đình yêu cầu trực tiếp, Hành chính lập đề nghị (Assumptions).

### Cập nhật 2026-10-18 (đồng bộ feature 009 FR-001a)

Feature 009 FR-001a (Q-353, Q-354) yêu cầu mọi thông báo tới người thân khai đối tượng thông tin ("về người cao tuổi" hoặc "về việc của chính người thân"), và mang mã trường hợp Q-354 khi nội dung vượt phạm vi bản đồng ý. Thông báo "về người cao tuổi" chỉ tới người thân trong phạm vi "nhận thông báo" của bản đồng ý Hiệu lực (feature 009 FR-014). Thay đổi ở spec này: FR-044 khai đối tượng thông tin; không đổi người nhận, mức, loại thông tin hay nội dung.

### Cập nhật 2026-10-22 (đồng bộ Q-378, Q-380, Q-385)

- **Q-378**: phiếu báo phí phát hành từ bảng Đã chốt thuộc feature 017; spec này cung cấp chi tiết khoản (bảng giao tiếp "Gửi 017", FR-042).
- **Q-380 (sửa theo Q-385)**: hệ thống không tính thời hạn báo trước; hợp đồng có quy định phí chấm dứt sớm thì Hành chính lập khoản nhập tay có lý do vào bảng kỳ cuối (FR-021), Quản lý viện duyệt từng khoản. Không thêm yêu cầu mới.
- **Q-385**: feature 017 không còn đối soát chuyển khoản; sửa dòng Ngoài phạm vi.

### Cập nhật 2026-10-29 (đồng bộ Q-395: bỏ bảng hệ số phí khi vắng)

- Nội trú: ngày vắng tính như ngày lưu trú (hệ số 100%), có tham chiếu lượt vắng. Từ ngày Quản lý viện Giải phóng giường của lượt vắng (feature 004), ngày đó không còn là ngày tính phí lưu trú; lập khoản bị chặn kèm lý do "đã giải phóng giường".
- Bỏ dấu "chờ quyết định", "không có dòng chính sách", hệ số theo ngày vắng do 004 xác định và quyết định giữ giường. Giảm phí cho người vắng dài ngày dùng khoản điều chỉnh (mục F).
- Bán trú giữ hệ số theo trạng thái có mặt: Có mặt 100%; Vắng có báo và Vắng không báo theo hai tỷ lệ ở CFG-M02-05 (mặc định 0% và 50%).
- Sửa kịch bản US1-2, US1-7, US2-3, US4-5, Edge Cases, FR-005a, FR-007, FR-009, FR-014, FR-027, bảng chuyển trạng thái, bảng giao tiếp với 004, Key Entities, Assumptions. Các chỗ khác nhắc "chờ quyết định", "quyết định giữ giường" trong mục cập nhật cũ giữ nguyên làm lịch sử.

### Cập nhật 2026-11-25 (góp ý demo BF-10 của nhóm; E làm, **chờ chủ dự án duyệt khi review PR**)

- **Lệch Q-307** ("không đưa danh sách sự kiện chưa lập khoản, không gợi ý khoản"): màn "Gom chi phí phát sinh" (tên mới của "Lập khoản từ nguồn") có nút **Gom toàn bộ chi phí chưa lập**. Hành chính chọn người cao tuổi và khoảng ngày rồi bấm một lần; màn tra mọi loại nguồn ở bảng 15.2, lấy nguồn chưa có khoản và lập hàng loạt khoản Nháp bằng `POST /costs/items/from-events` theo từng loại. Lý do: trước khi xuất viện, chọn từng nguồn bằng tay dễ sót khoản.
- Vẫn giữ: khoản chỉ được lập khi Hành chính bấm lệnh (không tự lập theo lịch); backend vẫn kiểm FR-006, FR-007, FR-011 và bỏ qua nguồn không đạt kèm lý do; khoản đi đủ vòng đời mục D. Không đổi API, data-model; lọc "chưa có khoản" làm ở web theo `existingItemId`.
- Nếu chủ dự án không duyệt: bỏ nút gom, giữ tên mới hoặc trả lại tên cũ; không ảnh hưởng dữ liệu đã lập.
- **Lệch BR-M11-06, User Story 3, bảng trạng thái bảng chi phí (chỉ bảng kỳ cuối)**: lệnh Gửi chốt của Hành chính trên bảng kỳ cuối (`finalPeriod`) chốt luôn bảng: khoản theo sự kiện Đã kiểm tra và khoản Đã duyệt chuyển Đã chốt, không qua Đã duyệt; Quản lý viện nhận thông báo "Bảng chi phí kỳ cuối đã được Hành chính chốt" (mức Nhẹ). Giữ BR-M11-04: còn khoản nhập tay, mua hộ, điều chỉnh Đã kiểm tra chưa được Quản lý viện duyệt thì bảng vào Chờ chốt như cũ. Bảng thường, bảng bổ sung không đổi. Không đổi API, quyền (Gửi chốt vẫn là Chốt kỳ T của Hành chính), data-model. Web đổi nút thành "Chốt bảng kỳ cuối". Test: `CostWorkflowIT` (4 ca mới).
- **Bổ sung 2026-11-26 (cùng lệch trên, mở rộng sang bảng bổ sung của kết thúc lưu trú)**: đổi ngày kết thúc sau khi đã chốt bảng kỳ cuối thì ngày lưu trú gom thêm thành khoản bổ sung muộn (`LATE_ADDITION`) ở bảng bổ sung; trước đây bảng này phải chờ Quản lý viện và chặn quyết toán (gặp ở demo). Nay bảng bổ sung mà mọi khoản còn hiệu lực mang cờ "ảnh hưởng kết thúc lưu trú" cũng do Hành chính chốt luôn như bảng kỳ cuối; khoản bổ sung muộn do gom từ nguồn (có nguồn, không trỏ về khoản gốc) được xem như khoản theo sự kiện. Điều chỉnh tay, nhập tay, mua hộ vẫn chờ Quản lý viện duyệt (BR-M11-04). Không đổi API, data-model. Test: `CostWorkflowIT` (2 ca mới).
- **Bổ sung 2026-11-26 (thông báo Kế toán)**: bảng kỳ cuối chốt (Hành chính chốt luôn hoặc Quản lý viện chốt) thì Kế toán được báo (mức Nhẹ, `COST_FINAL_STATEMENT_FOR_ACCOUNTANT`) tên người cao tuổi, tổng bảng và việc tiếp theo (hoàn số dư, hoàn cọc hoặc ghi nộp, rồi xác nhận quyết toán). Nguồn của thông báo là số dư người cao tuổi (`M11.BALANCE`) để nút Xử lý ở web mở thẳng số dư. Không đổi API. Test: `CostWorkflowIT` (1 ca mới).

### Cập nhật 2026-11-28 (đồng bộ Q-472, chủ dự án duyệt; góp ý demo BF-10)

- **Dài hạn, tháng chứa mốc dừng tính phí** (FR-009): nội trú dài hạn chỉ có giá tháng, vẫn một khoản trọn tháng mỗi tháng (giữ Q-459, kể cả tháng đầu); riêng tháng chứa mốc dừng tính phí (ngày kết thúc dự kiến, ngày Kết thúc lưu trú, ngày qua đời) khoản tháng tính theo số ngày tới mốc dừng. Đổi ngày kết thúc dự kiến thì khoản tháng chứa mốc cũ, mốc mới được tính lại (FR-034).
- **Ngắn ngày giá tháng là gói 1 tháng** (FR-009): một khoản đủ giá tháng cho mỗi gói, ngày phát sinh là ngày bắt đầu gói; về sớm không trừ; qua đời trong gói thì chia theo ngày tới ngày qua đời. Ngày quá hạn hợp đồng vẫn tính theo ngày. Ngắn ngày giá ngày, bán trú không đổi.
- **Phạt vi phạm hợp đồng theo % tiền cọc** (FR-021b, mở rộng Q-380): khoản nhập tay trên bảng kỳ cuối, Hành chính nhập phần trăm tiền cọc đang giữ, hệ thống tính số tiền; Quản lý viện duyệt như khoản nhập tay. Hợp đồng API: `ManualCostItem` thêm `depositPercent`.
- Ràng buộc hợp đồng (dài hạn chỉ giá tháng; ngắn ngày giá tháng dài đúng 1 tháng, gia hạn đúng 1 tháng) thuộc feature 004, không thuộc feature này.

### Cập nhật 2026-11-29 (góp ý demo BF-10, E)

- **Thời điểm chốt khi kết thúc lưu trú**: bảng kỳ cuối không còn được chốt trước; Hành chính Gửi chốt bảng kỳ cuối và mọi bảng thường của người đó (kể cả tháng chưa hết) từ ngày kết thúc dự kiến, hoặc ngày qua đời. Phí các ngày tới ngày kết thúc vẫn lập trước được để rà (FR-034). Lý do: chốt trước thì chi phí phát sinh sau đó phải đi bảng bổ sung; bảng kỳ cuối chốt được mà bảng tháng trước chưa hết tháng thì không chốt được là ngược.
- **Điều kiện "chi phí kỳ cuối đã chốt"** (FR-034a ý 4): thêm điều kiện mọi bảng thường tới tháng chứa mốc dừng đã chốt; trước đây chỉ xét bảng kỳ cuối nên báo Đạt khi bảng tháng trước còn mở.

### Cập nhật 2026-12-06 (Q-505, leader chốt; E làm, chờ chủ dự án duyệt khi review PR)

- **Chấm dứt hợp đồng trước hạn thu đủ tháng cuối** (FR-009, SC-002): tháng chứa mốc dừng của nội trú dài hạn thu đủ giá tháng khi hồ sơ kết thúc là chấm dứt hợp đồng trước hạn (phạt vi phạm); hết hạn hợp đồng và qua đời vẫn theo số ngày. Khoản phạt theo % tiền cọc (FR-021b) giữ. Không đổi hợp đồng API.

## Phạm vi

**Trong phạm vi** (Module 11, mục 15; UC-61 → UC-64, UC-79):

1. Kỳ chi phí của viện, bảng chi phí thường của từng người cao tuổi theo kỳ, bảng bổ sung cho khoản điều chỉnh khi bảng thường đã chốt (15.6, 15.7, KY_CHI_PHI, Q-131, Q-134).
2. **(Sửa, 2026-10-06, Q-306, Q-307)** Hành chính lập khoản chi phí ở trạng thái Nháp theo sự kiện tính phí của các module khác (từng khoản hoặc hàng loạt). Mỗi khoản trỏ về đúng một bản ghi nguồn. Gồm cả ngày lưu trú tính từ dữ liệu feature 004, buổi bán trú phát sinh ngoài lịch, ngày khu bán trú nghỉ (15.2, 15.4, BR-M11-01, DBR-15, Q-140).
3. Xác định đơn giá và số tiền: đơn giá theo hợp đồng hiệu lực hoặc theo phiên bản đơn giá tại ngày phát sinh; khoản trong gói ghi số tiền 0; hệ số trạng thái có mặt của bán trú; chia phí tháng theo ngày và xử lý chênh lệch làm tròn (BR-M11-02, 03, 09, DBR-16, 15.7).
4. Vòng đời khoản chi phí Nháp → Đã kiểm tra → Đã duyệt → Đã chốt / Đã hủy (15.6, UC-61, UC-62).
5. Chi phí nhập tay cho khoản ngoài danh mục, và đề nghị mua hộ có đồng ý hoặc duyệt trước khi mua (BR-M11-04, 07).
6. Tính lại hoặc hủy khoản chưa chốt khi bản ghi nguồn thay đổi; khoản điều chỉnh cho sai sót sau chốt và cho miễn giảm có duyệt (BR-M11-05, DBR-17, UC-63).
7. Chốt kỳ, cảnh báo biến động chi phí, kỳ cuối khi kết thúc lưu trú hoặc qua đời (BR-M11-06, 07, 08, 15.7).
8. Cung cấp bảng chi phí và chi phí tạm tính cho người thân, có che tên thuốc. Xuất dữ liệu đã chốt cho kế toán (15.6, 23, UC-64, Q-133, Q-136).
9. Các thông báo của nghiệp vụ chi phí, gửi qua feature 009 (FR-044).

**Ngoài phạm vi** (spec này **nhận** sự kiện nguồn hoặc **cung cấp** dữ liệu cho feature sở hữu):

- Quy tắc dùng chung (nhóm dữ liệu, lý do bắt buộc, đính chính, vòng đời yêu cầu phê duyệt, nhật ký, tham số, "hoặc toàn bộ, hoặc không", Bộ lập lịch chạy lại không tạo trùng): feature 000. Spec này kế thừa và không lặp lại.
- Hợp đồng, phụ lục, nội dung hợp đồng hiệu lực tại một ngày, danh mục dịch vụ và phiên bản đơn giá, lượt vắng và ngày giải phóng giường (Q-395), hồ sơ kết thúc lưu trú, ghi nhận qua đời, mốc tính phí "chưa vào ở": feature 004. Spec này **dùng** các kết quả đó.
- Công việc có tính phí, số lượng vật phẩm đã dùng, trạng thái có mặt bán trú theo ngày: feature 005. Liều thuốc và lần dùng PRN nguồn viện, lần giao và nhận lại thuốc mang theo: feature 006. Lượt người thân ở lại: feature 012. Suất ăn của người ở lại: feature 011. Điểm danh hoạt động có thu phí: feature 014.
- Quyền xem chi phí của từng người thân, cổng người thân: feature 012. Gửi thông báo: feature 009.
- Báo cáo chi phí và dashboard (18.4, 18.5): feature báo cáo (Module 14). Spec này chỉ cung cấp dữ liệu.
- Thu tiền, hoàn cọc, số dư, trừ bảng chi phí vào số dư, quyết toán khi kết thúc lưu trú, phiếu báo phí: feature 017 (15.9, Q-211, Q-378). Hạch toán, hóa đơn, quỹ tiền mặt, đối soát ngân hàng: phần mềm kế toán bên ngoài (1.2, 15.1, Q-385).
- **(Bổ sung, 2026-10-06, Q-284)** Yêu cầu mua sắm của bộ phận (15.10, BR-M11-17 → 20, UC-94, UC-95): feature 019. Yêu cầu mua sắm không sinh khoản chi phí cho người cao tuổi; tổng chi mua sắm theo bộ phận ở báo cáo chi phí (18.4) thuộc feature 016.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Hành chính lập chi phí nháp theo sự kiện tính phí, mỗi khoản truy về đúng bản ghi nguồn (Priority: P1)

Hành chính lập chi phí theo kỳ cho từng người cao tuổi (Q-306). Mỗi khoản theo sự kiện tham chiếu một sự kiện tính phí của bảng 15.2 ở module khác: một ngày lưu trú, trạng thái có mặt bán trú, công việc có tính phí hoàn thành, vật phẩm được ghi dùng, lượt điểm danh hoạt động có thu phí, liều thuốc nguồn viện Đã dùng, một đêm người thân ở lại. Hành chính tìm bản ghi nguồn bằng tra cứu và lập từng khoản hoặc hàng loạt. Hệ thống kiểm tra điều kiện và tính đơn giá, số tiền, nhưng không đưa danh sách sự kiện chưa lập khoản và không gợi ý khoản (Q-307). Từ tổng chi phí của một người, hành chính mở được đến từng khoản và từ mỗi khoản mở được đến bản ghi nguồn.

**Why this priority**: Đây là nguyên tắc cốt lõi của Module 11 (15.1, 15.4, BR-M11-01). Mọi bước kiểm tra, duyệt, chốt, xuất phía sau đều dựa trên các khoản này.

**Independent Test**: Dựng một người nội trú có hợp đồng tính theo tháng và phát sinh trong 3 ngày: 1 ngày vắng về nhà, 1 lần thay tã 2 gói, 1 lần đưa đi khám, 1 liều thuốc nguồn viện, 1 buổi hoạt động có phí, 1 đêm người thân ở lại. Hành chính lập khoản cho từng sự kiện, thử lập trùng và thử lập cho sự kiện ngoài thời gian tính phí. Kiểm tra nguồn của từng khoản và các lệnh bị chặn.

**Acceptance Scenarios**:

1. **Given** A nội trú dài hạn có hợp đồng Hiệu lực và Đang lưu trú ngày 05/10, **When** sau khi ngày 05/10 kết thúc, Hành chính lập phí lưu trú cho A ngày 05/10, **Then** có đúng một khoản "Phí lưu trú" Nháp ngày 05/10 cho A, hệ số 100%, nguồn là ngày lưu trú 05/10 của hợp đồng A, người tạo là Hành chính (BR-M11-01, DBR-15). **When** Hành chính lập phí lưu trú cho ngày 07/10 khi ngày đó chưa kết thúc, **Then** hệ thống chặn (FR-007).
2. **(Sửa, 2026-10-29, Q-395)** **Given** A vắng về nhà ngày 06/10, giường chưa giải phóng, **When** Hành chính lập phí lưu trú ngày 06/10, **Then** khoản tính như ngày lưu trú (hệ số 100%) và trỏ về lượt vắng. Chỉ có một khoản phí lưu trú cho ngày 06/10 (BR-M02-06, 15.2).
3. **Given** nhân viên chăm sóc đã ghi hoàn thành công việc "thay tã" có tính phí của A với số lượng 2, **When** Hành chính tra cứu kết quả công việc có tính phí của A và lập khoản cho kết quả đó, **Then** có một khoản "Vật phẩm tiêu hao" Nháp: số lượng 2, đơn vị "gói", nguồn là kết quả ghi nhận đó; số lượng lấy từ kết quả, Hành chính không nhập (feature 005 FR-051).
4. **Given** A có 30 liều thuốc nguồn viện Đã dùng trong tháng 10, **When** Hành chính chọn cả 30 liều trong kết quả tra cứu và lập hàng loạt, **Then** có 30 khoản "Thuốc" Nháp, mỗi khoản trỏ về một liều. Liều đã có khoản bị bỏ qua kèm lý do "đã có khoản" (BR-M07-14, feature 006 FR-033, FR-005).
5. **Given** người thân M ở lại từ 18:00 ngày 01/11 tới 07:00 ngày 03/11, **When** Hành chính lập khoản cho lượt ở lại đó, **Then** có 2 khoản "Người thân ở lại" (đêm bắt đầu 01/11 và đêm bắt đầu 02/11), nguồn là lượt ở lại (feature 012 FR-042, FR-043).
6. **Given** Hành chính đã lập phí lưu trú ngày 05/10 cho A, **When** Hành chính (hoặc một Hành chính khác) lập lại khoản cho ngày 05/10, **Then** hệ thống chặn vì ngày đó đã có khoản đang hiệu lực (FR-006, DBR-15). **When** Hành chính lập khoản cho một liều có thời điểm trước ngày bắt đầu hợp đồng của A, **Then** hệ thống chặn vì sự kiện ngoài thời gian tính phí (FR-011).
7. **Given** khoản phí lưu trú ngày 06/10 của A (hệ số 100%, vắng về nhà) còn Nháp, **When** feature 004 đính chính lượt vắng thành "không vắng ngày 06/10", **Then** ngày lưu trú 06/10 tính lại thành có mặt và khoản được tính lại, lịch sử tính lại được lưu, bỏ tham chiếu lượt vắng. Nếu khoản đã chốt thì Hành chính được báo để lập khoản điều chỉnh theo FR-027 (FR-005a, FR-020).
8. **Given** tổng chi phí tháng 10 của A là 9.450.000 đồng, **When** hành chính mở bảng chi phí tháng 10 của A, **Then** hành chính xem được từng khoản cộng thành số đó, và từ mỗi khoản mở được bản ghi nguồn (công việc, liều, lượt vắng, lượt ở lại…) hoặc lý do nhập tay (15.4).

---

### User Story 2 - Đơn giá và số tiền được xác định đúng căn cứ (Priority: P1)

Khi Hành chính lập một khoản theo sự kiện, hệ thống xác định đơn giá và số tiền theo căn cứ; Hành chính không nhập. Khoản thuộc hợp đồng (phí lưu trú, dịch vụ đăng ký) dùng đơn giá đã ghi trong nội dung hợp đồng hiệu lực tại ngày phát sinh. Khoản ngoài hợp đồng dùng phiên bản đơn giá hiệu lực tại ngày phát sinh, không dùng giá tại ngày chốt. Khoản đã nằm trong gói có số tiền 0 nhưng vẫn được giữ để truy xuất. Với hợp đồng tính theo tháng, phí mỗi ngày bằng giá tháng chia số ngày của tháng; ngày vắng nội trú tính như ngày có mặt (Q-395). Một tháng không vắng ngày nào có tổng phí lưu trú đúng bằng giá tháng.

**Why this priority**: Sai đơn giá là nguồn tranh chấp trực tiếp với gia đình. Hai quyết định đã chốt (Q-25, Q-22) và quy tắc chia phí tháng (BR-M11-09) cần được kiểm thử độc lập.

**Independent Test**: Dựng hợp đồng giá tháng 9.300.000 đồng cho tháng 10 (31 ngày) có gói gồm "tã", một phiên bản đơn giá "đưa đi khám" đổi giữa tháng, và một phụ lục đổi giá tháng từ 20/11. Kiểm tra đơn giá và số tiền của từng khoản so với kết quả tính tay.

**Acceptance Scenarios**:

1. **Given** hợp đồng của A tính giá tháng 9.300.000 đồng và A Đang lưu trú cả tháng 10 (31 ngày) không vắng, **When** Hành chính lập phí lưu trú mọi ngày tháng 10, **Then** mỗi ngày có số tiền 300.000 đồng và tổng phí lưu trú tháng 10 đúng bằng 9.300.000 đồng (15.7, BR-M11-09).
2. **Given** hợp đồng giá tháng 10.000.000 đồng và tháng 11 có 30 ngày, **When** Hành chính lập phí mọi ngày tháng 11 không vắng, **Then** 29 ngày đầu mỗi ngày 333.333 đồng, ngày 30/11 là 333.343 đồng, và tổng đúng 10.000.000 đồng (chênh lệch làm tròn dồn vào ngày cuối, BR-M11-09).
3. **(Sửa, 2026-10-29, Q-395)** **Given** C nằm viện từ 01/10 và Quản lý viện Giải phóng giường ngày 05/11, **When** Hành chính lập phí các ngày 01/10 → 04/11, **Then** mỗi ngày có số tiền bằng phí ngày của tháng, trỏ về lượt vắng. **When** Hành chính lập phí ngày 05/11 trở đi, **Then** bị chặn kèm lý do "đã giải phóng giường".
4. **Given** "đưa đi khám" không thuộc hợp đồng của A, có phiên bản đơn giá 300.000 đồng hiệu lực tới 14/10 và 350.000 đồng từ 15/10, **When** A được đưa đi khám ngày 14/10, Hành chính lập khoản ngày 01/11 và bảng được chốt ngày 02/11, **Then** khoản có đơn giá 300.000 đồng, căn cứ là phiên bản hiệu lực ngày 14/10 (BR-M11-02, DBR-16).
5. **Given** hợp đồng của A có "tã" trong gói, **When** Hành chính lập khoản cho lần dùng 2 gói tã, **Then** khoản được lập với dấu "thuộc gói", số tiền 0, vẫn giữ số lượng và nguồn (BR-M11-03).
6. **Given** phụ lục đổi giá tháng của A từ 12.000.000 đồng lên 13.500.000 đồng được áp dụng, hiệu lực 20/11, **When** Hành chính lập phí tháng 11, **Then** các ngày 01/11 → 19/11 tính theo 12.000.000 / 30 và các ngày 20/11 → 30/11 tính theo 13.500.000 / 30 (BR-M02-04, BR-M02-09).
7. **Given** hợp đồng bán trú của E giá tháng 3.000.000 đồng, lịch đến thứ 2, 4, 6, tháng 11 có 13 buổi có lịch, **When** E Vắng có báo thứ 2 ngày 09/11, Vắng không báo thứ 4 ngày 11/11, và có mặt 11 buổi còn lại (kể cả buổi cuối tháng thứ 2 ngày 30/11), **Then** mỗi buổi có phí cơ sở 230.769 đồng, riêng buổi 30/11 là 230.772 đồng. Buổi 09/11 là 0 đồng; buổi 11/11 là 115.385 đồng (230.769 × 50% = 115.384,5, làm tròn nửa lên theo FR-013); nếu E có mặt đủ 13 buổi thì tổng đúng 3.000.000 đồng (BR-M11-09, Q-138). **When** khu bán trú nghỉ thứ 4 ngày 18/11, **Then** tháng 11 chỉ có 12 buổi có lịch, phí cơ sở là 250.000 đồng và buổi 18/11 không có khoản. **When** E đến thêm thứ 3 ngày 24/11 (ngoài lịch), **Then** có một khoản "buổi phát sinh" 100% theo phiên bản đơn giá buổi bán trú, không làm đổi phí cơ sở của 12 buổi (Q-140).
8. **Given** hợp đồng của A bắt đầu 10/10 nhưng A Hoàn tất tiếp nhận ngày 12/10, **When** Hành chính lập phí ngày 10/10 và 11/10, **Then** hai khoản được lập với dấu "chưa vào ở" (feature 004 FR-074, Q-22).
9. **Given** thuốc X nguồn viện chưa có phiên bản đơn giá nào hiệu lực tại ngày phát sinh, **When** Hành chính lập khoản cho một liều X Đã dùng, **Then** khoản Nháp vẫn được lập, có dấu "thiếu đơn giá" và chưa có số tiền. Hành chính được thông báo. Khoản không kiểm tra được cho tới khi có đơn giá. **When** Quản lý viện tạo phiên bản đơn giá cho X hiệu lực lùi từ ngày 01/10 (trước đó X chưa có phiên bản nào), **Then** khoản được tự tính lại, dấu "thiếu đơn giá" được gỡ. Nếu phiên bản mới chồng lên một phiên bản đã có, hệ thống chặn (DBR-08, Q-135).
10. **(Sửa, 2026-10-06, Q-307)** **Given** một khoản Nháp có số tiền 115.385 đồng (hệ số 50%, phí cơ sở 230.769 đồng), **When** trạng thái có mặt nguồn được đính chính làm hệ số thành 70%, **Then** khoản được tính lại thành 161.538 đồng (161.538,3 làm tròn). **When** hệ số được đính chính thành 30%, **Then** khoản được tính lại thành 69.231 đồng (69.230,7 làm tròn). **When** khoản đó đã chốt và nguồn đổi, **Then** Hành chính được báo; khoản điều chỉnh do Hành chính lập với số tiền do Hành chính nhập, và số âm cũng là số nguyên đồng (FR-013, FR-020, FR-027).

---

### User Story 3 - Hành chính kiểm tra, Quản lý viện duyệt và chốt bảng chi phí (Priority: P1)

Cuối kỳ, hành chính mở bảng chi phí của từng người cao tuổi, rà các khoản Nháp (lọc theo dấu như thiếu đơn giá, chưa vào ở; theo nguồn sinh như nhập tay, mua hộ, điều chỉnh; theo loại chi phí) và đánh dấu Đã kiểm tra, từng khoản hoặc hàng loạt. Khi mọi khoản đã được kiểm tra hoặc hủy, hành chính gửi chốt bảng. Quản lý viện duyệt các khoản, hoặc trả lại khoản sai về Nháp kèm lý do. Khi mọi khoản đã duyệt, Quản lý viện chốt bảng. Bảng đã chốt không sửa được và được gửi cho người thân có quyền xem chi phí.

**Why this priority**: Đây là quy trình 15.6 được nêu trực tiếp trong mô tả feature. Không có chốt thì không có dữ liệu cho kế toán và gia đình.

**Independent Test**: Với bảng tháng 10 của A gồm 40 khoản, kiểm tra hàng loạt 38 khoản, để 1 khoản Nháp và 1 khoản thiếu đơn giá. Thử gửi chốt, thử chốt, trả lại một khoản, hoàn tất rồi chốt. Thử sửa một khoản sau chốt.

**Acceptance Scenarios**:

1. **Given** bảng tháng 10 của A còn 1 khoản Nháp, **When** hành chính gửi chốt, **Then** hệ thống chặn và nêu khoản còn Nháp (BR-M11-06).
2. **Given** mọi khoản của bảng tháng 10 của A đã Đã kiểm tra hoặc Đã hủy và ngày 31/10 đã qua, **When** hành chính gửi chốt, **Then** bảng chuyển Chờ chốt và Quản lý viện được thông báo.
3. **Given** bảng Chờ chốt, **When** Quản lý viện trả lại một khoản "bỉm 5 gói" kèm lý do "số lượng sai", **Then** khoản về Nháp, bảng về Đang mở, và hành chính được thông báo kèm lý do.
4. **Given** bảng Chờ chốt còn 1 khoản nhập tay Đã kiểm tra chưa duyệt riêng và 2 khoản theo sự kiện Đã kiểm tra, **When** Quản lý viện bấm Duyệt và chốt, **Then** hệ thống chặn và nêu khoản nhập tay; bỏ khoản đó (duyệt riêng) thì cùng lệnh duyệt 2 khoản theo sự kiện, ghi người duyệt, rồi chốt (BR-M11-06, sửa 2026-12-03).
5. **Given** mọi khoản của bảng đã Đã duyệt hoặc Đã hủy, **When** Quản lý viện chốt, **Then** mọi khoản Đã duyệt chuyển Đã chốt, bảng chuyển Đã chốt. Người thân có quyền xem chi phí nhận thông báo "bảng chi phí tháng 10 đã chốt" (feature 009). Dữ liệu sẵn sàng để xuất cho kế toán.
6. **Given** một khoản Đã chốt, **When** bất kỳ ai, kể cả Quản lý viện, tìm cách sửa, xóa hoặc hủy khoản đó, **Then** không có thao tác nào như vậy. Chỉ có "Lập khoản điều chỉnh" (BR-M15-03, DBR-17).
7. **Given** tổng bảng tháng 10 của A là 13.200.000 đồng, tổng tháng 9 là 9.800.000 đồng và CFG-M11-03 mặc định \[30%\], **When** hành chính gửi chốt bảng tháng 10, **Then** hành chính nhận cảnh báo "tăng 34,7% so với kỳ trước" kèm các loại chi phí tăng nhiều nhất. Cảnh báo không chặn việc gửi chốt (BR-M11-07).
8. **Given** bảng tháng 10 của A đã đủ điều kiện, bảng tháng 10 của B còn 3 khoản Nháp, **When** Quản lý viện chốt bảng của A, **Then** bảng của A Đã chốt; kỳ tháng 10 của viện vẫn Chờ chốt. **When** bảng của B, là bảng cuối cùng của kỳ, Đã chốt, **Then** kỳ tháng 10 chuyển Đã chốt (Q-131, bảng trạng thái kỳ).
9. **Given** CFG-M11-01 được cấu hình là ngày 5 của tháng liền sau, **When** hết ngày 05/11 mà bảng tháng 10 của B vẫn Đang mở, **Then** từ ngày 06/11 hành chính được nhắc mỗi ngày; kỳ tháng 10 vẫn là 01/10 → 31/10, không đổi ranh giới (Q-132).
10. **Given** bảng tháng 10 của A có 60 khoản, trong đó 1 khoản "thiếu đơn giá" và 1 khoản nhập tay, **When** hành chính kiểm tra hàng loạt cả bảng, **Then** 59 khoản chuyển Đã kiểm tra, khoản thiếu đơn giá bị bỏ qua kèm lý do. **When** Quản lý viện duyệt hàng loạt, **Then** khoản nhập tay bị loại khỏi lần duyệt và phải được duyệt riêng (FR-015).
11. **Given** bảng tháng 10 của A đang Chờ chốt, **When** Hành chính lập khoản cho một lần thay tã ngày 31/10 được ghi muộn, **Then** khoản Nháp mới vào bảng tháng 10 và bảng về Đang mở. **When** thay vào đó một khoản Đã kiểm tra của bảng bị đưa về Nháp vì bản ghi nguồn bị đính chính, **Then** bảng về Đang mở và hành chính được thông báo (FR-004).
12. **Given** hành chính đã kiểm tra nhầm một khoản và bảng còn Đang mở, **When** hành chính Bỏ kiểm tra kèm lý do, **Then** khoản về Nháp. **When** bảng đã Chờ chốt, **Then** lệnh Bỏ kiểm tra bị chặn; chỉ Quản lý viện Trả lại được.

---

### User Story 4 - Sai sót được xử lý bằng tính lại trước chốt và khoản điều chỉnh sau chốt (Priority: P2)

Khi bản ghi nguồn bị đính chính hoặc hủy ghi nhận, hệ thống tính lại hoặc hủy khoản tương ứng nếu khoản chưa chốt. Nếu khoản đã chốt, hệ thống báo Hành chính; Hành chính lập khoản điều chỉnh cho phần chênh lệch, trỏ về khoản gốc (BR-M11-05, Q-307). Khoản điều chỉnh này đi lại đủ vòng đời kiểm tra, duyệt, chốt trong kỳ đang mở. Hành chính cũng lập được khoản điều chỉnh khi phát hiện sai sót hoặc khi cần miễn giảm. Khoản gốc luôn giữ nguyên.

**Why this priority**: Bảo đảm tính toàn vẹn của dữ liệu đã chốt (1.5 nhóm 3, DBR-17). Cần có vòng đời và chốt (User Story 3) trước.

**Independent Test**: Tạo 4 tình huống: đính chính số lượng tã khi bảng còn mở; hủy ghi nhận một liều sau khi bảng đã chốt; đính chính lượt vắng sau chốt; hành chính lập miễn giảm. Kiểm tra khoản gốc, khoản điều chỉnh, kỳ chứa khoản điều chỉnh và tổng.

**Acceptance Scenarios**:

1. **Given** khoản "tã 2 gói" của A còn Nháp, **When** trưởng tầng đính chính kết quả thành 1 gói, **Then** khoản được tính lại thành 1 gói, vẫn ở Nháp. Lịch sử tính lại lưu giá trị trước/sau và bản đính chính nguồn (BR-M11-05).
2. **Given** khoản "tã 2 gói" đã Đã kiểm tra (chưa chốt), **When** kết quả nguồn bị đính chính, **Then** hệ thống tính lại, đưa khoản về Nháp và báo hành chính (bảng Chờ chốt thì về Đang mở).
3. **Given** một liều nguồn viện có khoản Nháp, **When** liều bị đính chính "Hủy ghi nhận", **Then** khoản chuyển Đã hủy với lý do tham chiếu bản đính chính (BR-M11-05, feature 006).
4. **Given** bảng tháng 10 của A đã chốt, có khoản thuốc 2 viên × 15.000 đồng, **When** ngày 05/11 liều đó bị đính chính "Hủy ghi nhận", **Then** khoản gốc giữ nguyên và Hành chính được báo kèm khoản gốc và bản đính chính. **When** Hành chính lập khoản điều chỉnh −30.000 đồng kèm lý do, **Then** khoản ở Nháp, trỏ về khoản gốc và bản đính chính, thuộc bảng tháng 11 của A. Hệ thống không tự tạo khoản điều chỉnh (BR-M11-05, DBR-17, Q-307).
5. **(Sửa, 2026-10-29, Q-395)** **Given** bảng tháng 10 của C đã chốt và có phí lưu trú ngày 31/10 trỏ về lượt vắng, **When** ngày 03/11 Quản lý viện đính chính ngày Giải phóng giường về 31/10, **Then** Hành chính được báo và lập khoản điều chỉnh âm cho ngày 31/10 trong bảng tháng 11. Khoản ngày tháng 11 chưa chốt sau ngày giải phóng chuyển Đã hủy hoặc bị chặn khi lập (BR-M02-07, BR-M02-18).
6. **Given** A bị Hủy tiếp nhận ngày 12/10 và có 3 ngày phí "chưa vào ở", **When** hành chính lập khoản điều chỉnh miễn giảm −100% cho 3 khoản đó kèm lý do, **Then** các khoản điều chỉnh ở Nháp và chỉ có hiệu lực khi được kiểm tra, được Quản lý viện duyệt và được chốt (Q-27, feature 004 FR-075a).
7. **Given** một khoản gốc 300.000 đồng đã có điều chỉnh −300.000 đồng, **When** hành chính lập thêm điều chỉnh −50.000 đồng cho khoản đó, **Then** hệ thống chặn vì tổng của khoản gốc và các điều chỉnh không được âm.

---

### User Story 5 - Kỳ cuối khi kết thúc lưu trú hoặc qua đời (Priority: P2)

Lệnh lập hồ sơ kết thúc lưu trú với ngày kết thúc dự kiến tạo bảng kỳ cuối nháp tính đến ngày đó; sự kiện sau ngày đó không còn là sự kiện tính phí (BR-M11-08). Hành chính lập trước phí lưu trú tới ngày kết thúc dự kiến, kiểm tra, rồi Quản lý viện duyệt và chốt kỳ cuối trước lệnh Kết thúc lưu trú. Khi người cao tuổi qua đời, sự kiện sau thời điểm qua đời không lập được khoản, và việc chốt kỳ cuối nằm trong danh sách việc sau qua đời.

**Why this priority**: Đây là điều kiện bắt buộc của lệnh Kết thúc lưu trú (5.6, 6.8, Q-21, Q-26). Cần có vòng đời và chốt trước.

**Independent Test**: Lập hồ sơ kết thúc với ngày dự kiến 20/11, chốt kỳ cuối. Đổi ngày thành 22/11 trước và sau khi chốt. Để quá ngày dự kiến. Ghi nhận qua đời cho một người khác lúc 10:00 ngày 15/11 có một liều được ghi muộn.

**Acceptance Scenarios**:

1. **Given** hành chính lập hồ sơ kết thúc lưu trú cho A ngày 10/11 với ngày kết thúc dự kiến 20/11, **When** hồ sơ được lưu, **Then** bảng tháng 11 của A trở thành bảng kỳ cuối nháp tính đến 20/11 (tạo mới nếu chưa có). **When** Hành chính lập trước phí lưu trú các ngày 11/11 → 20/11, **Then** các khoản mang dấu "lập trước". **When** Hành chính lập phí cho ngày 21/11, **Then** hệ thống chặn vì ngày đó ngoài thời gian tính phí (BR-M11-08).
2. **Given** kỳ cuối của A đã được kiểm tra và duyệt đủ, **When** Quản lý viện chốt ngày 18/11, **Then** kỳ cuối Đã chốt và điều kiện "chi phí kỳ cuối đã chốt" của feature 004 chuyển Đạt.
3. **Given** kỳ cuối của A chưa chốt, **When** ngày kết thúc dự kiến đổi từ 20/11 sang 22/11, **Then** Hành chính được báo và lập được phí các ngày 21/11, 22/11 ở Nháp; điều kiện chi phí của feature 004 Chưa đạt cho tới khi hai ngày đó có khoản trong bảng đã chốt (FR-034a). Nếu ngày đổi sớm hơn, các khoản ngày nằm ngoài thời gian tính phí mới chuyển Đã hủy với lý do "đổi ngày kết thúc".
4. **Given** kỳ cuối của A đã chốt đến 20/11, **When** ngày kết thúc dự kiến đổi sang 22/11, **Then** Hành chính được báo; điều kiện chi phí của feature 004 trở về Chưa đạt. **When** Hành chính lập khoản cho hai ngày 21/11, 22/11, **Then** đó là khoản điều chỉnh bổ sung ở bảng bổ sung, mang dấu "ảnh hưởng kết thúc lưu trú"; điều kiện về Đạt khi bảng chứa hai khoản đó được chốt (FR-034a, feature 004 FR-066).
5. **Given** hết ngày 20/11 mà lệnh Kết thúc lưu trú chưa thực hiện, **When** ngày 21/11 kết thúc, **Then** Hành chính được báo, điều kiện chi phí của feature 004 về Chưa đạt, và Hành chính lập được phí ngày 21/11 cùng các ngày tiếp theo cho tới khi có ngày mới. Nếu kỳ cuối đã chốt, các khoản này là khoản điều chỉnh bổ sung mang dấu "ảnh hưởng kết thúc lưu trú" (BR-M11-08, Q-26, FR-035).
6. **Given** kỳ cuối của A đã chốt ngày 18/11, **When** ngày 20/11 A dùng một liều thuốc nguồn viện trước lệnh Kết thúc lưu trú và Hành chính lập khoản cho liều đó, **Then** khoản đó là khoản điều chỉnh bổ sung ở bảng bổ sung của A, không mang dấu "ảnh hưởng kết thúc lưu trú". Điều kiện chi phí của feature 004 vẫn Đạt. Hành chính được nhắc cho tới khi bảng đó được chốt (FR-029, FR-034a).
7. **Given** B qua đời lúc 10:00 ngày 15/11, **When** ghi nhận qua đời thành công, **Then** Hành chính không lập được khoản nào cho sự kiện có thời điểm sau 10:00 ngày 15/11 hoặc cho ngày sau 15/11. Ngày 15/11 vẫn lập được phí lưu trú. Một liều lúc 08:00 được ghi muộn lúc 11:00 vẫn lập được khoản. Mục "chốt chi phí kỳ cuối" trong danh sách việc sau qua đời chuyển Hoàn thành khi kỳ cuối của B Đã chốt (feature 004 FR-070, FR-071).
8. **Given** A đã Kết thúc lưu trú ngày 20/11, bảng tháng 11 và bảng bổ sung tháng 11 đều Đã chốt, **When** ngày 03/12 một liều thuốc ngày 20/11 bị đính chính "Hủy ghi nhận", **Then** Hành chính được báo. **When** Hành chính lập khoản điều chỉnh âm, **Then** khoản vào bảng bổ sung tháng 12 của A (lập cùng lệnh), và hành chính được nhắc mỗi CFG-M02-09 cho tới khi bảng được chốt (FR-002a, FR-029).
9. **Given** hồ sơ kết thúc của A có ngày dự kiến 20/11, **When** Hành chính lập khoản cho một liều nguồn viện có thời điểm 21/11 08:00, **Then** hệ thống chặn với lý do "ngoài thời gian tính phí". **When** ngày kết thúc dự kiến đổi sang 22/11, **Then** khoản cho liều đó lập được (FR-011).

---

### User Story 6 - Chi phí nhập tay và đề nghị mua hộ (Priority: P2)

Với khoản không có trong danh mục, hành chính lập khoản nhập tay, bắt buộc có lý do. Khoản nhập tay chỉ có hiệu lực khi được Quản lý viện duyệt. Với việc mua hộ (thuốc mua hộ, vật phẩm cá nhân), hành chính lập đề nghị mua hộ với số tiền dự kiến. Nếu số tiền vượt hạn mức, đề nghị phải được người đại diện đồng ý qua cổng hoặc được Quản lý viện duyệt trước khi mua. Sau khi mua, hành chính ghi số tiền thực tế; lệnh này lập khoản chi phí trỏ về đề nghị.

**Why this priority**: Là lối ra cho khoản không có sự kiện tính phí. Tần suất thấp hơn khoản theo sự kiện nhưng rủi ro tranh chấp cao.

**Independent Test**: Lập một khoản nhập tay cho một mục đã có trong danh mục (phải bị chặn) và một mục ngoài danh mục. Lập hai đề nghị mua hộ 300.000 đồng và 800.000 đồng. Cho người đại diện đồng ý một đề nghị và từ chối đề nghị kia. Ghi đã mua.

**Acceptance Scenarios**:

1. **Given** "bỉm" có trong danh mục, **When** hành chính lập khoản nhập tay "bỉm 1 gói", **Then** hệ thống chặn vì mục có trong danh mục; khoản này phải lập theo sự kiện ghi nhận dùng vật phẩm ở feature 005 (BR-M11-04).
2. **Given** "phí làm lại thẻ BHYT" không có trong danh mục, **When** hành chính lập khoản nhập tay 50.000 đồng mà không nhập lý do, **Then** hệ thống chặn. **When** có lý do, **Then** khoản được tạo ở Nháp, nguồn "nhập tay", và không được Quản lý viện duyệt hàng loạt (FR-015).
3. **Given** CFG-M11-02 mặc định \[500.000 đồng\], **When** hành chính lập đề nghị mua hộ "máy đo đường huyết" dự kiến 300.000 đồng, **Then** đề nghị chuyển Được phép mua ngay, không cần đồng ý.
4. **Given** đề nghị mua hộ dự kiến 800.000 đồng, **When** hành chính gửi đề nghị, **Then** đề nghị chuyển Chờ đồng ý. Người đại diện nhận yêu cầu trên cổng. Quản lý viện thấy đề nghị trong danh sách chờ duyệt. "Ghi đã mua" bị chặn cho tới khi có đồng ý hoặc duyệt (BR-M11-07).
5. **Given** người đại diện R từ chối đề nghị 800.000 đồng kèm lý do, **When** hành chính xem đề nghị, **Then** đề nghị chuyển Từ chối và không tạo chi phí.
6. **Given** đề nghị đã được đồng ý với số tiền dự kiến 800.000 đồng, **When** hành chính ghi đã mua với số tiền thực tế 820.000 đồng và ảnh hóa đơn, **Then** có một khoản "Mua hộ" Nháp 820.000 đồng trỏ về đề nghị, mang dấu "vượt số tiền đã đồng ý" để Quản lý viện xem khi duyệt. **When** Quản lý viện duyệt khoản mà không nhập lý do chấp nhận phần vượt, **Then** hệ thống chặn; **When** có lý do, **Then** khoản Đã duyệt và người đại diện nhận thông báo "đã mua 820.000 đồng, vượt 20.000 đồng so với số đã đồng ý" kèm lý do (Q-137).
7. **Given** đề nghị 800.000 đồng đang Chờ đồng ý, A có hai người đại diện R và S, **When** R đồng ý và gần như cùng lúc S từ chối, **Then** chỉ quyết định tới trước được ghi nhận, quyết định sau bị từ chối kèm thông báo đề nghị đã có quyết định (feature 000 FR-040). **When** S thôi làm người đại diện trong lúc đề nghị khác đang Chờ đồng ý, **Then** S không còn quyết định được đề nghị đó (FR-023a).
8. **Given** đề nghị mua hộ thuốc X đã chuyển Đã mua, **When** điều dưỡng tiếp nhận X ở feature 006 với nguồn "gia đình gửi" rồi cho dùng 30 liều, **Then** 30 liều đó không là sự kiện tính phí, lệnh lập khoản "Thuốc" cho chúng bị chặn; X chỉ được tính một lần ở khoản Mua hộ (Q-139).
9. **(Bổ sung, 2026-09-30)** **Given** đề nghị đã được đồng ý 800.000 đồng, **When** hành chính ghi đã mua 1.000.000 đồng (vượt 25%, quá CFG-M11-06), **Then** hệ thống chặn kèm lý do vượt quá CFG-M11-06; **When** hành chính xin đồng ý bổ sung 1.000.000 đồng và người đại diện đồng ý, **Then** ghi đã mua được, không mang dấu vượt. **When** thay vào đó món hàng là thuốc cần mua gấp và hành chính chọn lý do "mua gấp thuốc, vật tư y tế", **Then** ghi đã mua được, khoản mang dấu "mua gấp vượt số tiền đã đồng ý" và Quản lý viện phải nhập lý do khi duyệt (Q-251).

---

### User Story 7 - Người thân xem bảng chi phí, kế toán nhận dữ liệu kỳ đã chốt (Priority: P3)

Người thân có quyền xem chi phí xem được bảng chi phí đã chốt và chi phí tạm tính của kỳ đang mở trên cổng. Kế toán xuất dữ liệu các bảng đã chốt của một kỳ ra file cho phần mềm kế toán, theo đúng các cột ở mục 23 (Q-212). Mỗi lần xuất được ghi lại. Feature này không thu tiền và không hạch toán; thu tiền và số dư thuộc feature 017.

**Why this priority**: Đây là đầu ra của Module 11. Cần dữ liệu đã chốt có trước.

**Independent Test**: Chốt bảng tháng 10 của 3 người, để 1 người chưa chốt. Xuất kỳ tháng 10, xuất lại. Đối chiếu file với các bảng. Mở cổng bằng người thân có và không có quyền xem chi phí.

**Acceptance Scenarios**:

1. **Given** bảng tháng 10 của A, B, C đã chốt và của D chưa chốt, **When** Kế toán xuất kỳ tháng 10, **Then** file gồm mọi khoản đã chốt của A, B, C với đủ các cột ở FR-039, có dòng tổng kiểm soát. File ghi rõ D chưa chốt nên chưa có trong file (23, Q-05).
2. **Given** kỳ tháng 10 đã xuất một lần với phạm vi "toàn bộ bảng đã chốt", **When** Kế toán xuất lại cùng phạm vi mà không có bảng nào mới chốt, **Then** file có cùng nội dung, và mọi bảng được đánh dấu "đã xuất trước đó". Lần xuất được ghi nhật ký (người, thời điểm, kỳ, phạm vi, danh sách bảng, số khoản, tổng tiền) (FR-041).
3. **Given** sau lần xuất đầu, bảng tháng 10 của D được chốt, **When** Kế toán xuất phạm vi "chỉ bảng chưa từng xuất", **Then** file chỉ gồm bảng của D, đánh dấu "xuất lần đầu", và dòng tổng kiểm soát chỉ tính bảng này. **When** xuất phạm vi "toàn bộ", **Then** file gồm A, B, C (đã xuất trước đó) và D (xuất lần đầu) (FR-041).
4. **Given** một khoản điều chỉnh cho tháng 10 được chốt trong bảng tháng 11, **When** xuất kỳ tháng 11, **Then** khoản điều chỉnh nằm trong file tháng 11, trỏ về khoản gốc và kỳ gốc tháng 10. File tháng 10 không đổi.
5. **Given** R có quyền xem chi phí của A, **When** R mở cổng, **Then** R thấy bảng chi phí đã chốt từng kỳ và chi phí tạm tính của kỳ đang mở, có nhãn "tạm tính, chưa chốt". **When** N không có quyền xem chi phí mở cổng, **Then** N không thấy mục chi phí (feature 012 FR-046).
6. **Given** bảng tháng 10 của A chưa chốt, **When** Kế toán xuất kỳ tháng 10 chỉ để lấy riêng bảng của A, **Then** hệ thống không cho xuất bảng chưa chốt.
7. **Given** bảng tháng 10 của A có khoản thuốc "Amlodipin 5 mg, 30 viên", R có quyền xem chi phí và xem sức khỏe có tác dụng, N chỉ có quyền xem chi phí, **When** hành chính, Kế toán, R, N mở bảng và Kế toán xuất file, **Then** R thấy tên "Amlodipin 5 mg"; hành chính, Kế toán, N và file kế toán chỉ thấy "Thuốc", mã vật phẩm, 30 viên, đơn giá, thành tiền (Q-133).
8. **Given** kỳ tháng 11 đang mở, A có: phí lưu trú Nháp 3.000.000 đồng, thuốc Đã kiểm tra 150.000 đồng, khoản nhập tay Nháp 50.000 đồng, khoản mua hộ Đã duyệt 300.000 đồng, một khoản thuốc "thiếu đơn giá", **When** R mở chi phí tạm tính, **Then** R thấy Phí lưu trú 3.000.000, Thuốc 150.000, Mua hộ 300.000 và ghi chú "còn khoản chưa có đơn giá". Khoản nhập tay chưa duyệt không được cộng. Không có chi tiết từng khoản; có nhãn "tạm tính, chưa chốt" (FR-022, FR-038, Q-136).

---

### Edge Cases

- **Sự kiện nguồn có ngày phát sinh thuộc bảng đã chốt** (ghi nhận muộn, bản ghi ngoại tuyến đồng bộ muộn): khoản Hành chính lập cho sự kiện đó là khoản điều chỉnh bổ sung ở bảng chưa chốt của kỳ hiện tại, hoặc bảng bổ sung (FR-003), mang dấu "phát sinh thuộc kỳ đã chốt" và kỳ gốc.
- **Một ngày vừa có mặt vừa vắng** (rời viện 15:00): chỉ có một khoản phí lưu trú cho ngày đó, tính như ngày lưu trú (Q-395).
- **Hai hợp đồng nối tiếp, hoặc phụ lục đổi giá, trong cùng tháng**: mỗi ngày dùng nội dung hợp đồng hiệu lực ngày đó. Công thức ngày cuối tháng (FR-009) áp theo giá tháng hiệu lực ngày cuối tháng, và chỉ khi hợp đồng ngày đó tính theo tháng. Tháng có hai mức giá có tổng bằng tổng từng ngày; tổng này không bắt buộc bằng một giá tháng nào (User Story 2 kịch bản 6).
- **Chuyển từ nội trú sang bán trú giữa tháng** (chiều ngược với dòng dưới): các ngày trước ngày hiệu lực tính phí lưu trú ngày theo FR-009 với số ngày của tháng. Từ ngày hiệu lực, tính phí buổi. Nếu hợp đồng bán trú tính giá tháng, số buổi có lịch để chia chỉ đếm các buổi từ ngày hiệu lực tới cuối tháng, và buổi có lịch cuối cùng của tháng nhận chênh lệch làm tròn.
- **Chuyển giường sang phòng khác giá vì lý do y tế** (feature 003 FR-030): trong lúc yêu cầu thay đổi lưu trú chờ duyệt, và sau khi bị từ chối, phí ngày tính theo đơn giá của hợp đồng hiện hành. Khi yêu cầu được áp dụng, đơn giá mới áp từ ngày hiệu lực thực tế (feature 000 FR-037). **(Sửa, 2026-10-06, Q-307)** Khi yêu cầu được áp dụng, hệ thống MUST báo Hành chính lập khoản điều chỉnh cho phần chênh lệch từ ngày chuyển giường tới trước ngày hiệu lực thực tế; hệ thống không tự tạo khoản này. Việc lập là bắt buộc, không tùy viện, theo feature 003 FR-030 ("đơn giá mới áp dụng từ ngày chuyển"). Khoản điều chỉnh đi đủ vòng đời mục D.
- **Phụ lục được duyệt muộn hơn ngày hiệu lực mong muốn**: tác động tính từ ngày hiệu lực thực tế (feature 000 FR-037). Phần chênh lệch trước đó, nếu được chấp nhận, do hành chính lập khoản điều chỉnh (FR-026).
- **Người đại diện thôi làm đại diện khi đề nghị mua hộ đang Chờ đồng ý**: người đó mất quyền đồng ý; đề nghị chờ những người đại diện còn lại hoặc Quản lý viện (FR-023a).
- **Sự kiện nguồn tới sau khi lưu trú đã kết thúc và mọi bảng đã chốt** (bản ghi ngoại tuyến đồng bộ muộn, đính chính một liều cũ): khoản điều chỉnh do Hành chính lập vào bảng bổ sung của kỳ hiện tại (FR-002a), và hành chính được nhắc theo FR-029.
- **Vắng dài ngày mà gia đình đề nghị giảm phí** (sửa 2026-10-29, Q-395): hệ thống không có hệ số giảm; Hành chính lập khoản điều chỉnh có lý do theo thỏa thuận, Quản lý viện duyệt (mục F).
- **Bảng giá (CFG-M02-05) hoặc phiên bản đơn giá thay đổi sau khi khoản đã lập**: khoản đã lập không tự tính lại (feature 000 FR-017), trừ trường hợp khoản đang "thiếu đơn giá" và phiên bản mới bao trùm ngày phát sinh.
- **Bản ghi nguồn được đính chính nhiều lần**: khoản chưa chốt luôn theo giá trị hiện hành. Với khoản đã chốt, mỗi lần giá trị hiện hành đổi Hành chính được báo; khoản điều chỉnh do Hành chính lập theo chênh lệch so với tổng hiện tại (gốc + các điều chỉnh).
- **Khoản đã có điều chỉnh miễn giảm, sau đó bản ghi nguồn bị hủy ghi nhận**: Hành chính được báo và lập điều chỉnh đưa tổng về 0; điều chỉnh làm tổng âm bị chặn (FR-026).
- **Lần giao thuốc mang theo được nhận lại một phần**: khoản của lần giao được tính lại theo số viên thực dùng nếu chưa chốt; nếu đã chốt, Hành chính được báo để lập điều chỉnh (feature 006 FR-048a).
- **Hoạt động có thu phí bị hủy điểm danh** hoặc buổi bị hủy sau khi điểm danh: xử lý như bản ghi nguồn bị hủy.
- **Người cao tuổi đổi từ bán trú sang nội trú giữa tháng**: ngày trước ngày hiệu lực tính phí buổi theo trạng thái có mặt, từ ngày hiệu lực tính phí lưu trú ngày.
- **Bán trú đến muộn sau khi đã Vắng không báo**: trạng thái có mặt đổi thành Có mặt. Khoản buổi chưa chốt được tính lại theo hệ số 100%.
- **Dịch vụ trong gói nhưng vượt số lần của gói**: tài liệu nguồn không có hạn mức gói. Mọi lần dùng dịch vụ thuộc gói đều có số tiền 0 (xem Assumptions).
- **Khoản thiếu đơn giá khi tới lúc chốt**: khoản không kiểm tra được, nên chặn gửi chốt bảng. Hành chính được nhắc để Quản lý viện bổ sung phiên bản đơn giá.
- **Hai người cùng thao tác trên một bảng** (một hành chính gửi chốt trong lúc hành chính khác lập khoản mới, hoặc bản ghi nguồn đổi đưa một khoản về Nháp): khoản Nháp mới đưa bảng về Đang mở. Lệnh chốt dựa trên trạng thái cũ bị từ chối.
- **Qua đời khi đã có bảng kỳ cuối do hồ sơ kết thúc**: hồ sơ kết thúc chuyển Đã hủy (feature 004 FR-070). Kỳ cuối tính lại đến thời điểm qua đời. Các khoản ngày lập trước cho ngày sau ngày qua đời chuyển Đã hủy; nếu đã chốt, Hành chính được báo để lập điều chỉnh.
- **Người cao tuổi không có người đại diện có tài khoản cổng**: đề nghị mua hộ vượt hạn mức chỉ đi được qua đường Quản lý viện duyệt.

## Requirements *(mandatory)*

### Functional Requirements

Mọi yêu cầu dưới đây kế thừa feature 000: nhóm dữ liệu (mục 1.5), lý do bắt buộc cho lệnh nhóm 2, nhật ký cho mọi thay đổi, tham số theo mã CFG, vòng đời yêu cầu phê duyệt, "hoặc toàn bộ, hoặc không" khi một lệnh có nhiều tác động, Bộ lập lịch chạy lại không tạo trùng. Phân nhóm dữ liệu của feature này:

| Dữ liệu | Nhóm (1.5) | Thao tác được phép |
| --- | --- | --- |
| Kỳ chi phí | 2 | Chỉ qua sự kiện ở bảng mục A |
| Bảng chi phí (một người cao tuổi, một kỳ) | 2 → 3 khi Đã chốt | Chỉ qua lệnh ở bảng mục A; không sửa, không mở lại khi Đã chốt |
| Khoản chi phí (theo sự kiện, nhập tay, mua hộ, điều chỉnh) | 2 → 3 khi Đã chốt | Chỉ qua lệnh ở bảng mục D; khoản Đã chốt chỉ ghi thêm khoản điều chỉnh (DBR-17) |
| Ngày lưu trú | Số liệu tính | **(Sửa, 2026-10-06, Q-306)** Tính từ dữ liệu feature 004 (FR-005a); không có lệnh tạo hay sửa. Giá trị dùng để tính một khoản được lưu trong khoản và lịch sử tính lại. Khoản đã chốt dựa trên nó được bảo vệ bằng khoản điều chỉnh |
| Lịch sử tính lại của khoản | 3 | Chỉ ghi thêm |
| Đề nghị mua hộ | 2 | Theo bảng mục E |
| Lần xuất dữ liệu kế toán | 3 | Chỉ ghi thêm |
| Tham số CFG-M11-01, 02, 03 | 1 – Tham số | Cấu hình (Quản lý viện, feature 000) |

#### A. Kỳ chi phí và bảng chi phí

- **FR-001**: Kỳ chi phí MUST luôn là một tháng dương lịch (từ ngày 1 tới ngày cuối tháng); tham số MUST NOT làm thay đổi ranh giới kỳ. CFG-M11-01 là **hạn chốt**: ngày mà mọi bảng của kỳ vừa kết thúc phải Đã chốt. Giá trị mặc định \[Ngày cuối tháng\] được hiểu là ngày cuối của tháng liền sau kỳ; cơ sở có thể cấu hình ngắn hơn (ví dụ ngày 5 của tháng liền sau). Mỗi khoản chi phí MUST thuộc đúng một kỳ. *(Nguồn: 15.7, CFG-M11-01, DBR-17; Clarification 2026-09-26, đề xuất Q-132)*
- **FR-002**: Với mỗi kỳ và mỗi người cao tuổi có thời gian tính phí (FR-011) trong kỳ, MUST có tối đa một **bảng chi phí thường**, được lập cùng khoản đầu tiên Hành chính lập cho người đó trong kỳ, hoặc cùng lệnh lập hồ sơ kết thúc lưu trú với bảng kỳ cuối (**sửa, 2026-10-06, Q-306**). Bảng gồm mọi khoản **được ghi vào bảng** theo FR-003, kèm tổng theo loại chi phí và tổng cộng (bỏ qua khoản Đã hủy). Khoản được ghi vào bảng là khoản có ngày phát sinh trong kỳ, cộng với khoản điều chỉnh có kỳ gốc sớm hơn nhưng được ghi vào bảng này. Trong toàn spec, "khoản của bảng" và "khoản trong kỳ" hiểu theo định nghĩa này. Kỳ gốc của khoản điều chỉnh vẫn được lưu riêng (FR-025). Việc gửi chốt và chốt MUST được thực hiện trên từng bảng; điều kiện BR-M11-06 MUST xét trong phạm vi một bảng, nên khoản chưa duyệt của người này không chặn bảng của người khác. Kỳ chi phí của viện MUST chuyển Đã chốt khi mọi bảng của kỳ Đã chốt và mọi người có thời gian tính phí trong kỳ đã có bảng thường. Kỳ cuối (BR-M11-08) là bảng của kỳ chứa ngày kết thúc dự kiến, được chốt theo cùng quy tắc. *(Nguồn: 15.6, 15.7, BR-M11-06, BR-M11-08; Clarification 2026-09-26, đề xuất Q-131)*
- **FR-002a**: Ngoài bảng thường, mỗi người cao tuổi MAY có **bảng bổ sung** (trước đây gọi là "bảng sau kỳ cuối"), chỉ gồm khoản điều chỉnh. Bảng bổ sung của kỳ hiện tại MUST được lập cùng lệnh lập khoản điều chỉnh của Hành chính khi bảng thường của kỳ hiện tại đã chốt, hoặc người đó không có bảng thường trong kỳ hiện tại. Ví dụ: kỳ cuối đã chốt (FR-029), lưu trú đã kết thúc, hoặc người đó đã qua đời. Mỗi người cao tuổi MUST có tối đa một bảng bổ sung **chưa chốt** cho mỗi kỳ; khi bảng bổ sung của kỳ đã chốt mà còn khoản điều chỉnh mới, MUST lập thêm bảng bổ sung kế tiếp của kỳ đó (**sửa, 2026-12-05**: nếu không thì buổi, ngày phát sinh sau lần chốt không lập được phí và hồ sơ kết thúc lưu trú bị kẹt). Khoản điều chỉnh mới luôn vào bảng bổ sung chưa chốt của kỳ hiện tại. Bảng bổ sung của kỳ trước chưa chốt vẫn giữ các khoản đã có, không nhận thêm, và vẫn được nhắc theo FR-029. Bảng bổ sung có cùng vòng đời và điều kiện chốt như bảng thường. Nó MUST được tính khi xét kỳ của viện Đã chốt (bảng của kỳ nào thuộc kỳ đó), và MUST NOT được dùng làm kỳ so sánh ở FR-032. *(Nguồn: DBR-17, BR-M11-05, BR-M11-08; Clarification 2026-09-27, đề xuất Q-134)*
- **FR-003**: Khi một khoản có ngày phát sinh thuộc một bảng đã chốt, khoản đó MUST được ghi thành khoản điều chỉnh (mục F), không vào bảng đã chốt. Bảng nhận khoản là bảng chưa chốt của **kỳ hiện tại** (kỳ chứa ngày tạo khoản) của cùng người cao tuổi: bảng thường nếu chưa Đã chốt, ngược lại là bảng bổ sung (FR-002a). *(Nguồn: DBR-17, BR-M11-05)*
- **FR-004**: Khi một khoản Nháp mới được lập vào bảng đang Chờ chốt, hoặc một khoản của bảng bị hệ thống đưa về Nháp do bản ghi nguồn đổi (FR-020), bảng MUST trở về Đang mở; trường hợp sau Hành chính MUST được thông báo. *(Suy ra từ BR-M11-06, BR-M11-05)*

**Bảng trạng thái bảng chi phí** *(15.6, BR-M11-06; quyền theo 4.4 dòng "Chốt kỳ, xuất kế toán")*:

| Trạng thái hiện tại | Lệnh / sự kiện | Trạng thái kế tiếp | Ai thực hiện | Điều kiện (chặn nếu không đạt) | Tác động |
| --- | --- | --- | --- | --- | --- |
| (chưa có) | Lập khoản đầu tiên của người trong kỳ (FR-005, FR-021, Ghi đã mua) | Đang mở | Hành chính | Người có thời gian tính phí trong kỳ (FR-011); chưa có bảng thường của kỳ | Bảng thường được lập cùng lệnh |
| (chưa có) | Lập hồ sơ kết thúc lưu trú (feature 004) | Đang mở | Hành chính (lệnh ở feature 004) | Kỳ chứa ngày kết thúc dự kiến chưa có bảng thường | Bảng thường được lập cùng lệnh, đánh dấu kỳ cuối (FR-034) |
| (chưa có) | Lập khoản điều chỉnh cần bảng bổ sung | Đang mở | Hành chính | Theo FR-002a | Bảng bổ sung được lập cùng lệnh |
| Đang mở | Gửi chốt | Chờ chốt | Hành chính | Bảng thường: đã qua ngày cuối của bảng, hoặc người cao tuổi có kỳ cuối và hôm nay không trước mốc dừng (ngày kết thúc dự kiến, ngày qua đời) *(sửa 2026-11-29)*; bảng kỳ cuối: hôm nay không trước mốc dừng, không chốt trước *(sửa 2026-11-29)*; bảng bổ sung: bất kỳ lúc nào; không còn khoản Nháp | Kiểm tra biến động (FR-032); báo Quản lý viện |
| Chờ chốt | Trả lại | Đang mở | Quản lý viện | Có lý do | Khoản được chọn về Nháp; báo hành chính |
| Chờ chốt | Có khoản Nháp mới hoặc khoản bị đưa về Nháp | Đang mở | Hệ thống | — | Báo hành chính (FR-004) |
| Chờ chốt | Chốt | Đã chốt | Quản lý viện | Mọi khoản Đã duyệt hoặc Đã hủy (BR-M11-06) | Mọi khoản Đã duyệt → Đã chốt; lưu tổng, người chốt, thời điểm; báo người thân có quyền xem chi phí (FR-040); sẵn sàng xuất (FR-039, FR-041); với kỳ cuối hoặc bảng bổ sung: cập nhật điều kiện của feature 004 (FR-034a) |

Đã chốt là trạng thái cuối. Quản lý viện được Trả lại từng khoản Đã kiểm tra hoặc Đã duyệt cả khi bảng còn Đang mở (bảng trạng thái khoản chi phí); khi đó bảng giữ Đang mở.

**Bảng trạng thái kỳ chi phí của viện** *(15.6, 15.7, Q-131, Q-132)*:

| Trạng thái hiện tại | Lệnh / sự kiện | Trạng thái kế tiếp | Ai thực hiện | Điều kiện | Tác động |
| --- | --- | --- | --- | --- | --- |
| (chưa có) | Tới ngày 1 của tháng | Đang mở | Hệ thống (theo lịch; chuyển trạng thái theo giờ, không lập bảng hay khoản, Q-333) | — | — |
| Đang mở | Hết ngày cuối tháng | Chờ chốt | Bộ lập lịch | — | Bắt đầu tính hạn chốt CFG-M11-01 (FR-031) |
| Chờ chốt | Bảng cuối cùng của kỳ Đã chốt | Đã chốt | Hệ thống | Mọi bảng thường và bảng bổ sung thuộc kỳ Đã chốt; mọi người có thời gian tính phí trong kỳ đã có bảng thường (FR-002) | Kỳ sẵn sàng xuất trọn vẹn (FR-039) |

Đã chốt là trạng thái cuối. Một bảng bổ sung mở sau đó cho kỳ hiện tại không làm kỳ đã chốt mở lại, vì bảng bổ sung luôn thuộc kỳ hiện tại (FR-002a).

#### B. Lập chi phí theo sự kiện tính phí

- **FR-005**: **(Viết lại, 2026-10-06, Q-306, Q-307; bổ sung 2026-11-29: phí lưu trú do hệ thống tự lập khoản Nháp mỗi ngày cho ngày đã kết thúc, người tạo là hệ thống, nguồn đã có khoản thì bỏ qua theo FR-006; các loại nguồn khác giữ nguyên; sửa 2026-12-20, Q-570: khoản theo sự kiện hệ thống lập ngay khi sự kiện được ghi và quét bù hằng ngày, Hành chính hủy được kèm lý do và hệ thống không lập lại)** Hành chính MUST lập được khoản chi phí ở trạng thái Nháp cho một **sự kiện tính phí** ở bảng dưới của người cao tuổi đang trong thời gian tính phí (FR-011). Khoản ghi người tạo là Hành chính và tham chiếu đúng một bản ghi nguồn. Hành chính chọn bản ghi nguồn bằng tra cứu theo người cao tuổi, loại sự kiện và khoảng ngày; hệ thống MUST NOT đưa danh sách sự kiện chưa lập khoản, MUST NOT gợi ý khoản và không có dấu "không tính". Hành chính MUST lập được hàng loạt: chọn nhiều bản ghi nguồn cùng loại trong kết quả tra cứu (với phí lưu trú: một khoảng ngày) và lập một lần; bản ghi không đủ điều kiện (FR-006, FR-007, FR-011, ngày khu bán trú nghỉ) bị bỏ qua kèm lý do, các bản ghi còn lại vẫn được lập. Số lượng, đơn vị, hệ số lấy từ bản ghi nguồn; đơn giá và số tiền theo mục C; người dùng không nhập. *(Nguồn: BR-M11-01, 15.1, 15.2, DBR-15, Q-306, Q-307)*

| Sự kiện nguồn | Feature sở hữu | Loại chi phí | Bản ghi nguồn | Số lượng, đơn vị | Căn cứ đơn giá | Ngày phát sinh |
| --- | --- | --- | --- | --- | --- | --- |
| Một ngày lưu trú nội trú đã kết thúc (có mặt hoặc vắng) | 004 (dữ liệu), 010 (tính ngày lưu trú, FR-005a) | Phí lưu trú | Ngày lưu trú (FR-005a); ngày vắng kèm tham chiếu lượt vắng | 1 ngày, kèm hệ số (FR-009) | Hợp đồng hiệu lực ngày đó (FR-008) | Ngày đó |
| *(Bổ sung 2026-11-29, Q-464)* Ngày lưu trú nội trú hoặc buổi bán trú có lịch có dòng phí chăm sóc theo mức (`CARE`) hoặc phụ phí chăm sóc (`CARE_SUPPLEMENT`) trong nội dung hợp đồng ngày đó | 004 (dữ liệu), 010 | Dịch vụ | Cùng nguồn ngày lưu trú hoặc buổi bán trú, đơn vị `DAY:<dịch vụ>`, `MONTH:<dịch vụ>`, `SESSION:<dịch vụ>` | Như phí lưu trú: dài hạn trọn tháng khi dòng có hiệu lực mọi ngày tính phí của tháng; còn lại chia theo ngày; bán trú chia theo buổi có lịch kèm hệ số | Đơn giá ghi trong hợp đồng hiệu lực ngày đó (FR-008) | Ngày đó |
| Trạng thái có mặt của một buổi bán trú có lịch được xác định (Có mặt / Vắng có báo / Vắng không báo) (FR-005b) | 005, 004 | Phí buổi bán trú | Trạng thái có mặt bán trú theo ngày | 1 buổi, kèm hệ số theo CFG-M02-05 | Hợp đồng (giá buổi, hoặc giá tháng chia theo FR-009) | Ngày của buổi |
| Điểm danh đến bán trú vào ngày không có lịch (buổi phát sinh, FR-005b (a)) | 005 | Phí buổi bán trú | Trạng thái có mặt bán trú theo ngày | 1 buổi, hệ số 100% | Giá buổi trong hợp đồng (dòng "buổi bán trú" kỳ tính buổi); nếu không có, phiên bản đơn giá của dịch vụ "buổi bán trú" kỳ tính buổi (Q-462: hợp đồng giá tháng không dùng giá tháng cho buổi phát sinh) | Ngày đến |
| Công việc dịch vụ có tính phí Hoàn thành (đưa đi khám, phục hồi ngoài gói…; bỏ tiêm theo Q-464) | 005 | Dịch vụ | Kết quả ghi nhận công việc | Theo kết quả (mặc định 1 lần) | Hợp đồng nếu dịch vụ đăng ký; ngược lại phiên bản đơn giá | Thời điểm thực hiện (feature 005 FR-025), không phải thời điểm ghi |
| Ghi nhận dùng vật phẩm tiêu hao (tã, bỉm, sữa…) | 005 | Vật phẩm tiêu hao | Kết quả ghi nhận công việc | Số lượng đã ghi, đơn vị của vật phẩm | Như trên | Thời điểm thực hiện |
| Điểm danh có mặt ở buổi hoạt động có thu phí (chuyến đi: bản ghi điểm danh rời viện, đồng bộ spec 014) | 014 | Hoạt động | Lượt điểm danh | 1 lượt (kể cả mức "bỏ giữa chừng", Q-173; lượt Vắng, "Không ghi nhận" không lập được khoản) | Như trên | Ngày của buổi; chuyến đi: ngày rời viện thực tế |
| Liều nguồn viện Đã dùng; lần dùng PRN nguồn viện; trừ liều thuộc một lần giao mang theo đã tính phí (feature 006 FR-033) và liều nguồn gia đình gửi, kể cả thuốc mua hộ (Q-139) | 006 | Thuốc | Liều / lần dùng PRN | Số lượng theo liều | Như trên | Thời điểm dùng |
| Lần giao thuốc mang theo nguồn viện; nhận lại | 006 | Thuốc | Lần giao | Số lượng giao, trừ số nhận lại | Như trên | Thời điểm giao |
| Lượt ở lại đi qua một mốc 00:00 (mỗi mốc là một đêm, feature 012 FR-043); lượt kết thúc trước mốc 00:00 đầu tiên thì không có đêm tính phí | 012 | Người thân ở lại | Lượt ở lại | 1 đêm | Phiên bản đơn giá "Người thân ở lại" tại ngày bắt đầu của đêm | Ngày bắt đầu của đêm |
| Suất ăn của người thân ở lại có đăng ký ăn (chỉ khi lượt Đang ở lại; suất Đã hủy trước giờ bữa thì khoản bị hủy) | 011 | Suất ăn người thân | Suất ăn đã ghi nhận (feature 011 FR-043) | 1 suất | Phiên bản đơn giá suất ăn ngoài hợp đồng | Ngày của bữa |

- **FR-005a**: **(Sửa, 2026-10-06, Q-306)** Với người cao tuổi nội trú, **ngày lưu trú** của mỗi ngày trong thời gian tính phí là số liệu tính từ dữ liệu feature 004 (feature 004 FR-052), không do Bộ lập lịch lập và không có lệnh tạo hay sửa. Ngày lưu trú gồm: người cao tuổi, hợp đồng hiệu lực ngày đó (feature 004 FR-024), ngày, có mặt hay vắng, lượt vắng (nếu vắng), giường đã giải phóng hay chưa, dấu "chưa vào ở" (sửa 2026-10-29, Q-395). Ngày lưu trú là bản ghi nguồn của khoản phí lưu trú; khi Hành chính lập khoản, giá trị ngày lưu trú dùng để tính MUST được lưu trong khoản. Nếu dữ liệu của feature 004 cho ngày đó đổi (đính chính lượt vắng, giải phóng giường), giá trị ngày lưu trú đổi theo và khoản đã lập MUST được xử lý theo FR-020. *(Nguồn: 15.2, BR-M02-06, DBR-15, Q-306)* *(2026-11-27, Q-459: dài hạn giá tháng tính phí theo tháng, ngày lưu trú vẫn là số liệu xác định tháng nào có thu.)*
- **FR-005b**: Khoản phí buổi bán trú MUST chỉ lập được khi trạng thái có mặt của buổi có lịch đã được xác định (**sửa, 2026-10-06, Q-306**) (Có mặt khi điểm danh đến; Vắng có báo khi ghi báo vắng; Vắng không báo do Bộ lập lịch của feature 005 xác định sau CFG-M02-07, mặc định \[2 giờ\]; báo vắng trước CFG-M02-06, mặc định \[24 giờ\], là Vắng có báo). Khi trạng thái đổi sau đó, khoản MUST được xử lý theo FR-020 (tính lại khi chưa chốt; báo Hành chính lập điều chỉnh khi đã chốt). Vì feature 005 luôn xác định trạng thái cho mọi buổi có lịch, không có buổi có lịch nào ở cuối ngày mà chưa có trạng thái. Hai trường hợp riêng:
  - (a) Người bán trú được điểm danh đến vào ngày không có lịch: Hành chính lập khoản "buổi phát sinh", hệ số 100%. Đơn giá là giá buổi ghi trong hợp đồng; nếu hợp đồng tính giá tháng hoặc không ghi giá buổi, dùng phiên bản đơn giá "buổi bán trú" tại ngày đó. Khoản này nằm ngoài giá tháng và không được đếm vào số buổi có lịch ở FR-009.
  - (b) Buổi có lịch rơi vào ngày khu bán trú nghỉ (do feature 004 khai báo): buổi đó MUST NOT lập được khoản và MUST NOT được đếm vào số buổi có lịch để chia giá tháng.
  - (c) **(Bổ sung, 2026-10-06, Q-286)** Buổi bán trú, kể cả buổi phát sinh ở (a), nằm trong một ngày. Người bán trú ở lại viện qua đêm được ghi bằng nội trú ngắn ngày (feature 004 FR-019): khoảng đó MUST NOT lập được khoản phí buổi bán trú mà tính phí lưu trú theo hợp đồng hoặc phụ lục nội trú ngắn ngày (FR-009).

  *(Nguồn: 3.4, BR-M11-01, feature 005 bảng trạng thái có mặt bán trú; Clarification 2026-09-27, đề xuất Q-140)*
- **FR-006**: Mỗi bản ghi nguồn MUST có tối đa một khoản đang hiệu lực cho mỗi đơn vị tính phí (một ngày, một buổi, một đêm, một liều, một kết quả, một lượt điểm danh, một suất), không kể các khoản điều chỉnh trỏ về khoản đó. Lệnh lập khoản cho đơn vị đã có khoản đang hiệu lực MUST bị chặn, kể cả khi hai lệnh gần như đồng thời; lệnh tới sau bị từ chối. *(Nguồn: DBR-15, BR-M11-01, feature 000)*
- **FR-007**: **(Sửa, 2026-10-06, Q-306)** Phí lưu trú của một ngày MUST chỉ lập được sau khi ngày đó kết thúc, với hệ số 100% kể cả ngày vắng, kèm dấu "chưa vào ở" nếu có; từ chính ngày Giải phóng giường không lập được (sửa 2026-10-29, Q-395; câu chữ sửa 2026-11-02 cho khớp Q-395, BR-M02-07: "từ ngày giải phóng"). Ngoại lệ: với bảng kỳ cuối, Hành chính lập được trước phí lưu trú các ngày tới ngày kết thúc dự kiến (FR-034); khoản lập trước mang dấu "lập trước" và tính theo hợp đồng hiện biết. Khi ngày đó thật sự kết thúc, hệ thống MUST gỡ dấu "lập trước"; nếu ngày lưu trú thật (FR-005a) có hợp đồng khác hoặc đã giải phóng giường, khoản MUST được xử lý theo FR-020. *(Nguồn: BR-M02-06, BR-M11-08, feature 004 FR-052, FR-074)* *(2026-11-27, Q-459: với khoản tháng, điều kiện này áp cho ngày tính phí đầu tiên của tháng.)*

#### C. Đơn giá và số tiền

- **FR-008**: Đơn giá của khoản thuộc hợp đồng (phí lưu trú, phí buổi bán trú, dịch vụ đăng ký trong hợp đồng, gồm dịch vụ chăm sóc theo mức, **bổ sung, 2026-10-06, Q-297**) MUST là đơn giá ghi trong nội dung hợp đồng hiệu lực tại ngày phát sinh, lấy từ feature 004 FR-024 (hợp đồng gốc + phụ lục Đã áp dụng). Đơn giá của khoản ngoài hợp đồng MUST là phiên bản đơn giá hiệu lực tại ngày phát sinh (6.4, DBR-08). Ngày chốt hay ngày kiểm tra MUST NOT ảnh hưởng tới đơn giá. Mỗi khoản MUST lưu căn cứ đơn giá (hợp đồng/phụ lục nào, hoặc phiên bản đơn giá nào). Ngày sau ngày kết thúc hợp đồng mà hợp đồng vẫn Hiệu lực với dấu "quá hạn hợp đồng" MUST dùng đơn giá của chính hợp đồng đó (Q-20, feature 004 FR-029). Khoản "Mua hộ" không theo quy tắc này: số tiền là số thực tế trên chứng từ mua (FR-024), kể cả khi mục có trong danh mục. *(Nguồn: BR-M11-02, DBR-16, Q-20, Q-25)*
- **FR-009**: **(Sửa, 2026-11-27, Q-459)** Với hợp đồng nội trú **dài hạn** tính theo tháng, phí lưu trú MUST là **một khoản cho mỗi tháng dương lịch** có ít nhất một ngày trong thời gian tính phí, số tiền bằng đúng giá tháng, kể cả tháng đầu, tháng có vắng mặt và tháng có Giải phóng giường (tháng sau tháng giải phóng không có khoản nếu người đó chưa trở về). **(Sửa, 2026-11-28, Q-472)** Riêng tháng chứa mốc dừng tính phí (ngày kết thúc dự kiến của hồ sơ Đang chuẩn bị, ngày Kết thúc lưu trú, ngày qua đời; feature 004 `billingStopDate`), số tiền của khoản tháng MUST là giá tháng / số ngày của tháng × số ngày từ ngày phát sinh tới mốc dừng (tính cả hai đầu), làm tròn tới đồng; vẫn một khoản. **(Sửa, 2026-12-06, Q-505)** Trừ khi hồ sơ kết thúc là chấm dứt hợp đồng trước hạn và người cao tuổi chưa qua đời: khoản tháng chứa mốc dừng MUST bằng đủ giá tháng (phạt vi phạm), kể cả sau khi đã Kết thúc lưu trú; đổi ngày sang hết hạn hợp đồng hoặc ghi nhận qua đời thì về lại theo số ngày. Áp cả cho các dòng phí dịch vụ tháng của hợp đồng. Đơn vị tính phí là tháng (`MONTH`), ngày phát sinh là ngày tính phí đầu tiên của tháng; giá là đơn giá của hợp đồng hiệu lực tại ngày đó (phụ lục đổi giá giữa tháng áp từ tháng sau). Khoản của tháng lập được sau khi ngày phát sinh đã kết thúc. Tháng đã có khoản theo ngày lập trước thay đổi này thì không lập thêm khoản tháng. **(Sửa, 2026-11-28, Q-472)** Với nội trú ngắn ngày tính theo tháng, phí lưu trú MUST là **một khoản cho mỗi gói 1 tháng**: gói thứ k bắt đầu ngày bắt đầu hợp đồng + k tháng và kết thúc trước ngày bắt đầu gói k + 1; gói có ít nhất một ngày trong thời gian tính phí và trong thời hạn hợp đồng thì có khoản. Đơn vị tính phí là gói (`PACKAGE`), ngày phát sinh là ngày bắt đầu gói (khoản thuộc kỳ chứa ngày đó), số tiền bằng đúng giá tháng của hợp đồng hiệu lực ngày đó, lập được sau khi ngày phát sinh đã kết thúc; về sớm và ngày vắng không trừ. Người cao tuổi qua đời trong gói thì số tiền = giá tháng / số ngày của gói × số ngày từ ngày bắt đầu gói tới ngày qua đời, làm tròn tới đồng. Ngày ngắn ngày quá hạn hợp đồng, và ngày dài hạn của tháng có ngày ngắn ngày, MUST tính theo ngày; với các ngày đó, phí lưu trú của ngày D MUST là phí ngày cơ sở, kể cả ngày vắng (Q-395): giá tháng theo hợp đồng hiệu lực ngày D / số ngày của tháng chứa D, làm tròn tới đồng; riêng ngày cuối tháng bằng giá tháng − (số ngày của tháng − 1) × phí ngày cơ sở đã làm tròn. Với hợp đồng bán trú tính giá tháng: phí buổi của buổi có lịch B MUST là phí buổi cơ sở × hệ số trạng thái có mặt của B, làm tròn tới đồng. Phí buổi cơ sở = giá tháng / số buổi có lịch trong tháng chứa B (theo lịch đến của hợp đồng hiệu lực, trừ buổi trùng ngày khu bán trú nghỉ; không đếm buổi phát sinh, FR-005b), làm tròn tới đồng. Riêng buổi có lịch cuối cùng của tháng: phí buổi cơ sở = giá tháng − (số buổi có lịch − 1) × phí buổi cơ sở đã làm tròn. Với hợp đồng tính theo ngày hoặc theo buổi: số tiền = đơn giá trực tiếp (bán trú: × hệ số trạng thái có mặt), làm tròn tới đồng. *(Nguồn: 15.7, BR-M11-09; Clarification 2026-09-27, đề xuất Q-138)*
- **FR-010**: Khi dịch vụ hoặc vật phẩm của khoản nằm trong gói của hợp đồng hiệu lực tại ngày phát sinh, khoản MUST được tạo với dấu "thuộc gói" và số tiền 0. Khoản vẫn giữ số lượng, đơn vị, nguồn, và được kiểm tra, duyệt, chốt như mọi khoản khác. *(Nguồn: BR-M11-03, DBR-16)*
- **FR-011**: Thời gian tính phí của một người cao tuổi MUST: bắt đầu từ ngày bắt đầu hợp đồng với nội trú, kể cả khi vào ở muộn (các ngày trước ngày Hoàn tất tiếp nhận mang dấu "chưa vào ở" và có hệ số 100%, vì Q-22 tính phí đầy đủ từ ngày bắt đầu hợp đồng); bắt đầu từ buổi có lịch đầu tiên từ ngày bắt đầu hợp đồng với bán trú; kết thúc sau ngày kết thúc dự kiến của hồ sơ kết thúc lưu trú (FR-034), sau ngày Hủy tiếp nhận (feature 004 FR-075a), hoặc tại thời điểm qua đời (FR-036). **(Sửa, 2026-10-06, Q-306, Q-307)** Lệnh lập khoản cho sự kiện nguồn ngoài thời gian tính phí MUST bị chặn kèm lý do "ngoài thời gian tính phí". Khi thời gian tính phí thay đổi làm sự kiện rơi vào trong thời gian tính phí (ví dụ hồ sơ kết thúc bị hủy, ngày kết thúc dự kiến dời muộn hơn), Hành chính lập được khoản cho sự kiện đó và MUST được thông báo về thay đổi thời gian tính phí; hệ thống không lập khoản và không giữ danh sách sự kiện bị chặn. Nếu thời gian tính phí sai, phải sửa ở feature 004. *(Nguồn: Q-22, Q-27, BR-M11-08, feature 004 FR-074)*
- **FR-012**: Khi không xác định được đơn giá (không có phiên bản đơn giá hiệu lực tại ngày phát sinh, hoặc hợp đồng không ghi đơn giá cho khoản thuộc hợp đồng), khoản MUST vẫn được tạo ở Nháp với dấu "thiếu đơn giá" và chưa có số tiền. Hành chính MUST được thông báo (mức Nhẹ, feature 009). Quản lý viện MUST tạo được phiên bản đơn giá có ngày hiệu lực trong quá khứ, chỉ cho khoảng thời gian mà dịch vụ/vật phẩm đó chưa có phiên bản nào (không chồng khoảng, DBR-08); phiên bản đã có MUST NOT bị sửa hay rút ngắn. Khi có phiên bản bao trùm ngày phát sinh, hệ thống MUST tính lại khoản thiếu đơn giá chưa chốt (tác động kèm lệnh tạo phiên bản đơn giá). Khoản đã được lập bằng đơn giá khác thì không tính lại (feature 000 FR-017). Đơn giá của khoản theo sự kiện MUST NOT do người dùng nhập. Quy tắc này không áp cho khoản nhập tay (FR-021) và khoản mua hộ (FR-024), vốn do Hành chính nhập. *(Nguồn: BR-M11-01, BR-M11-02, 6.4; Clarification 2026-09-27, đề xuất Q-135)*
- **FR-013**: Mọi số tiền MUST tính bằng đồng, là số nguyên (NFR-11). Mọi phép "làm tròn tới đồng" trong spec MUST làm tròn nửa lên: phần lẻ từ 0,5 đồng trở lên làm tròn lên, dưới 0,5 đồng bỏ; với số âm, làm tròn theo giá trị tuyệt đối. Số tiền của khoản theo sự kiện MUST NOT được người dùng nhập hay sửa. Số tiền của khoản nhập tay, khoản mua hộ và khoản điều chỉnh do Hành chính nhập (**sửa, 2026-10-06, Q-307**). *(Nguồn: NFR-11, 15.2, Q-306, Q-307; sửa nguồn 2026-10-11 vì câu cũ "nhân viên chủ yếu xác nhận" của 1.3 đã bỏ)*

#### D. Vòng đời khoản chi phí

- **FR-014**: Mỗi khoản chi phí MUST gồm: người cao tuổi; kỳ và bảng; loại chi phí; dịch vụ/vật phẩm/hoạt động hoặc mô tả (với nhập tay); ngày phát sinh; số lượng; đơn vị; đơn giá; căn cứ đơn giá; hệ số (với phí lưu trú, phí buổi); dấu "thuộc gói"; số tiền; nguồn sinh (theo sự kiện / nhập tay / mua hộ / điều chỉnh, **sửa, 2026-10-06, Q-306**); tham chiếu bản ghi nguồn hoặc lý do nhập tay; người tạo; ghi chú; các dấu (thiếu đơn giá, chưa vào ở, lập trước, phát sinh thuộc kỳ đã chốt, vượt số tiền đã đồng ý, mua gấp vượt số tiền đã đồng ý (Q-251), ảnh hưởng kết thúc lưu trú); trạng thái; khoản gốc và kỳ gốc (với khoản điều chỉnh). *(Nguồn: 15.3, DBR-15, DBR-17)*
- **FR-014a**: Loại chi phí MUST thuộc danh sách chuẩn sau, dùng chung cho tổng theo loại (FR-002), cảnh báo biến động (FR-032), chi phí tạm tính (FR-038), file kế toán (FR-039) và báo cáo 18.4: Phí lưu trú; Phí buổi bán trú; Dịch vụ; Vật phẩm tiêu hao; Hoạt động; Thuốc; Người thân ở lại; Suất ăn người thân; Mua hộ; Khoản khác (nhập tay). "Điều chỉnh" là nguồn sinh, không phải loại chi phí. Khoản điều chỉnh mang loại của khoản gốc, hoặc loại của bản ghi nguồn nếu là điều chỉnh bổ sung. *(Nguồn: 15.2, 18.4)*
- **FR-015**: *(Thay 2026-12-18, Q-555: không còn lệnh kiểm tra, duyệt, trả lại từng khoản hay theo bộ lọc. Lệnh Gửi chốt chuyển mọi khoản Nháp của bảng sang Đã kiểm tra, bị chặn khi còn khoản chưa có đơn giá; lệnh Trả lại bảng có lý do đưa mọi khoản Đã kiểm tra, Đã duyệt về Nháp; khoản nhập tay, mua hộ, điều chỉnh được duyệt cùng lệnh chốt (FR-030). Đoạn dưới là bản cũ, giữ để tra cứu.)* Hành chính MUST kiểm tra được từng khoản hoặc hàng loạt theo bộ lọc (người cao tuổi, loại chi phí, dấu, nguồn sinh). Khi kiểm tra hàng loạt, khoản không đủ điều kiện MUST bị bỏ qua kèm lý do, các khoản còn lại vẫn được kiểm tra. Quản lý viện MUST duyệt được từng khoản hoặc hàng loạt theo bảng, cùng quy tắc bỏ qua. Riêng khoản nhập tay, khoản mua hộ và khoản điều chỉnh do Hành chính lập MUST bị loại khỏi duyệt hàng loạt. Quản lý viện MUST duyệt từng khoản loại này sau khi đã được hiển thị lý do và bằng chứng. *(Nguồn: 15.6, BR-M11-04 "phải được quản lý duyệt", 15.6 "khoản điều chỉnh phải có lý do, phải có người duyệt"; suy ra từ quy mô NFR-01 cho phần hàng loạt)*
- **FR-016**: **(Sửa, 2026-10-06, Q-306, Q-307)** Số lượng, đơn giá, hệ số, số tiền của khoản theo sự kiện MUST NOT bị người dùng sửa trực tiếp. Sai giá trị MUST được xử lý bằng đính chính bản ghi nguồn ở feature sở hữu (FR-020) hoặc bằng khoản điều chỉnh (mục F). Hành chính MUST hủy được khoản do Hành chính lập (theo sự kiện, nhập tay, mua hộ, điều chỉnh) khi khoản còn Nháp, bắt buộc có lý do, ví dụ khi chọn nhầm bản ghi nguồn. Hệ thống MUST NOT tạo khoản điều chỉnh. *(Nguồn: BR-M11-01, BR-M11-05, 1.5 nhóm 2, Q-307)*

**Bảng trạng thái khoản chi phí** *(15.6, BR-M11-04, 05, 06; quyền theo 4.4 dòng "Chi phí, khoản điều chỉnh", "Chốt kỳ, xuất kế toán")*:

| Trạng thái hiện tại | Lệnh / sự kiện | Trạng thái kế tiếp | Ai thực hiện | Điều kiện (chặn nếu không đạt) | Tác động |
| --- | --- | --- | --- | --- | --- |
| (chưa có) | Lập khoản theo sự kiện (từng khoản hoặc hàng loạt) | Nháp | Hành chính | Bản ghi nguồn thuộc bảng FR-005; trong thời gian tính phí (FR-011); chưa có khoản cho cùng đơn vị tính phí (FR-006); phí lưu trú theo FR-007 | Xác định đơn giá, số tiền (mục C); vào bảng theo FR-003; lập bảng nếu chưa có (FR-002, FR-002a) |
| (chưa có) | Lập khoản nhập tay | Nháp | Hành chính | Mục ngoài danh mục; có lý do (FR-021) | Không được duyệt hàng loạt (FR-015) |
| (chưa có) | Ghi đã mua (từ đề nghị mua hộ) | Nháp | Hành chính | Đề nghị ở trạng thái cho phép mua (mục E) | Nguồn là đề nghị mua hộ |
| (chưa có) | Lập khoản điều chỉnh | Nháp | Hành chính | Mục F | Trỏ về khoản gốc |
| Nháp | Tính lại | Nháp | Hệ thống | Một trong các nguyên nhân: bản ghi nguồn đổi giá trị hiện hành (FR-020); giá trị ngày lưu trú đổi (FR-005a), gồm đính chính lượt vắng; ngày lập trước kết thúc với giá trị khác (FR-007); trạng thái có mặt bán trú đổi, hoặc khai báo ngày khu nghỉ (FR-005b); nhận lại thuốc mang theo; có đơn giá cho khoản "thiếu đơn giá" (FR-012) | Lưu lịch sử trước/sau và căn cứ |
| Nháp | Kiểm tra | Đã kiểm tra | Hành chính | Có số tiền (không "thiếu đơn giá") | Ghi người kiểm tra, thời điểm |
| Đã kiểm tra | Bỏ kiểm tra | Nháp | Hành chính | Bảng Đang mở (không Chờ chốt); có lý do | Ghi người thực hiện, lý do |
| Nháp | Hủy | Đã hủy | Hệ thống (bản ghi nguồn bị hủy ghi nhận, bị hủy, nằm ngoài thời gian tính phí sau khi đổi ngày kết thúc hoặc qua đời); Hành chính (khoản do Hành chính lập, FR-016) | Có lý do hoặc tham chiếu sự kiện gây hủy | Loại khỏi tổng |
| Đã kiểm tra, Đã duyệt | Bản ghi nguồn thay đổi / bị hủy | Nháp (rồi Tính lại hoặc Hủy) | Hệ thống | Khoản chưa chốt | Báo hành chính; bảng về Đang mở (FR-004) |
| Đã kiểm tra | Duyệt | Đã duyệt | Quản lý viện | — | Ghi người duyệt, thời điểm; với nhập tay, mua hộ, điều chỉnh đây là lần duyệt bắt buộc (BR-M11-04, 15.6) |
| Đã kiểm tra | Trả lại | Nháp | Quản lý viện | Có lý do | Báo hành chính |
| Đã duyệt | Trả lại | Nháp | Quản lý viện | Bảng chưa chốt; có lý do | Báo hành chính |
| Đã duyệt | Chốt bảng | Đã chốt | Hệ thống, khi Quản lý viện chốt bảng | Mục A | Khoản thành nhóm 3 |

Đã chốt và Đã hủy là trạng thái cuối. Khoản Đã chốt MUST NOT có lệnh sửa, hủy, trả lại hay đính chính theo feature 000 FR-026 (c). Mọi thay đổi đi qua khoản điều chỉnh (BR-M15-03, DBR-17).

- **FR-017**: Quản lý viện MUST NOT thực hiện lệnh Kiểm tra, Bỏ kiểm tra, lập khoản nhập tay, lập khoản điều chỉnh, lập đề nghị mua hộ hay gửi chốt. Hành chính MUST NOT thực hiện lệnh Duyệt, Trả lại, Chốt. *(Nguồn: 4.4 dòng "Chi phí, khoản điều chỉnh" và "Chốt kỳ, xuất kế toán": HC T, QL D)*
- **FR-017a** *(bổ sung 2026-11-30, Q-486; ghi nhận theo mã đã cài `CostStatementBatch`, chờ chủ dự án xác nhận)*: Hành chính MUST gửi chốt được nhiều bảng chi phí bằng một lệnh (`POST /costs/statements/batch-submit-for-finalization`), Quản lý viện MUST chốt được nhiều bảng bằng một lệnh kèm tổng đã xem (`POST /costs/statements/batch-finalize`). Mỗi bảng MUST đi qua đúng lệnh của từng bảng (quyền, điều kiện, khóa, nhật ký); bảng không đủ điều kiện, hoặc có tổng khác tổng người dùng đã xem (`STATEMENT_CHANGED`), MUST bị bỏ qua kèm lý do mà không chặn các bảng khác. Hệ thống MUST NOT chọn bảng thay người dùng (Q-306, Q-307). Lệnh Trả lại vẫn làm từng bảng. *(Nguồn: BR-M11-06, Q-486)*
- **FR-018**: Hành chính MUST xem được lịch sử của một khoản: các lần tính lại (giá trị trước/sau, căn cứ), người kiểm tra, người duyệt, người trả lại kèm lý do, các khoản điều chỉnh trỏ về khoản đó và tổng hiện hành (gốc + điều chỉnh). *(Nguồn: 15.4, 19.4)*
- **FR-019**: Với khoản chi phí loại Thuốc (kể cả khoản điều chỉnh và khoản mua hộ là thuốc), mọi người xem chi phí MUST chỉ thấy: loại "Thuốc", mã vật phẩm, ngày phát sinh, số lượng, đơn vị, đơn giá, thành tiền, mã tham chiếu nguồn. Tên thuốc và hàm lượng MUST chỉ hiện với người đồng thời có quyền xem thuốc của người cao tuổi đó: Quản lý viện; người thân có quyền xem sức khỏe có tác dụng (feature 012 FR-011). Hành chính MUST NOT thấy tên thuốc, kể cả qua lịch sử tính lại, nhật ký, thông báo hay bộ lọc (19.3, feature 002). File kế toán MUST dùng mã vật phẩm trong cột mô tả. Hành chính kiểm tra khoản thuốc bằng đối chiếu mã, số lượng, đơn giá với bản ghi nguồn đã được che tên. *(Nguồn: 19.3, BR-M10-01, 23; Clarification 2026-09-26, đề xuất Q-133)*
- **FR-020**: Khi bản ghi nguồn bị đính chính, bị hủy ghi nhận hoặc bị hủy ở feature sở hữu, hệ thống MUST xử lý khoản tương ứng: nếu khoản chưa chốt thì tính lại theo giá trị hiện hành hoặc chuyển Đã hủy (theo bảng mục D); nếu khoản đã chốt thì báo Hành chính để lập khoản điều chỉnh (FR-027). *(Nguồn: BR-M11-05, feature 000 FR-030)*

#### E. Chi phí nhập tay và mua hộ

- **FR-021**: Hành chính MUST lập được khoản nhập tay chỉ khi mục không có trong danh mục dịch vụ, vật phẩm của viện (kể cả mục đã Ngừng hiệu lực). Khoản gồm: mô tả, ngày phát sinh (không muộn hơn hôm nay), số lượng, đơn vị, đơn giá, lý do bắt buộc, bằng chứng nếu có. *(Nguồn: BR-M11-04, 15.2 "Khoản phát sinh khác")*
- **FR-021b** *(mới 2026-11-28, Q-472; mở rộng Q-380)*: Khi lập khoản nhập tay cho người cao tuổi có hồ sơ kết thúc lưu trú Đang chuẩn bị hoặc danh sách việc sau qua đời đang mở, Hành chính MUST nhập được **phần trăm tiền cọc** (`depositPercent`, lớn hơn 0, tối đa 100, hai chữ số thập phân) thay cho đơn giá: khoản có số lượng 1, đơn giá = số dư cọc tại lúc lập × phần trăm / 100, làm tròn tới đồng; căn cứ (phần trăm, số dư cọc) lưu ở căn cứ đơn giá của khoản. Lý do bắt buộc như FR-021. Gửi cả đơn giá và phần trăm, không có hồ sơ kết thúc hoặc danh sách việc sau qua đời, hoặc số dư cọc bằng 0 thì MUST bị từ chối. Khoản đi vòng đời khoản nhập tay (Quản lý viện duyệt, BR-M11-04); số dư cọc đổi sau khi lập không tính lại khoản. *(Nguồn: Q-472, Q-380, 15.7 "Phạt vi phạm hợp đồng")*
- **FR-022**: Khoản nhập tay và khoản mua hộ MUST NOT được tính vào chi phí tạm tính hiển thị cho người thân khi chưa Đã duyệt. *(Nguồn: BR-M11-04 "phải được quản lý duyệt"; Clarification 2026-09-27, đề xuất Q-136)*
- **FR-023**: Hành chính MUST lập được **đề nghị mua hộ** cho người cao tuổi, gồm: mục cần mua (trong hoặc ngoài danh mục), số lượng, số tiền dự kiến, lý do, người yêu cầu (nhân viên hoặc người thân). Khi số tiền dự kiến vượt CFG-M11-02 (mặc định \[500.000 đồng\]), đề nghị MUST được người đại diện đồng ý qua cổng hoặc được Quản lý viện duyệt trước khi mua. Khi không vượt, đề nghị được phép mua ngay. Hạn mức xét theo giá trị CFG-M11-02 hiện hành lúc gửi đề nghị. Thay đổi tham số sau đó MUST NOT đổi trạng thái của đề nghị đã gửi (feature 000 FR-017, FR-018). Người thân không lập đề nghị qua cổng ở giai đoạn này: yêu cầu của người thân được gửi trực tiếp tới Hành chính, Hành chính lập đề nghị và ghi người thân là người yêu cầu. Thuốc mua hộ là thuốc của gia đình, được mua bằng khoản "Mua hộ". Khi đưa vào dùng, thuốc MUST được tiếp nhận ở feature 006 với nguồn "gia đình gửi", nên liều của nó không là sự kiện tính phí và MUST NOT lập được khoản "Thuốc". Thuốc chỉ được tính phí một lần, ở khoản Mua hộ. **(Bổ sung, 2026-10-06, Q-284)** Đề nghị mua hộ chỉ dùng cho việc mua cho một người cao tuổi và lập khoản "Mua hộ"; việc bộ phận mua nguyên liệu, tài sản, dịch vụ sửa chữa cho viện MUST đi qua yêu cầu mua sắm (15.10, feature 019), không lập đề nghị mua hộ và không có khoản chi phí cho người cao tuổi. *(Nguồn: BR-M11-07, UC-79, 15.2 "thuốc mua hộ", BR-M07-14 "liều có nguồn viện cung cấp"; Clarification 2026-09-27, đề xuất Q-139)*
- **FR-023a**: Yêu cầu đồng ý MUST được gửi tới mọi người đại diện Hiệu lực tại thời điểm gửi. Khi một người đại diện thôi làm đại diện, hoặc quan hệ của họ hết hiệu lực trong lúc đề nghị Chờ đồng ý, người đó MUST mất quyền đồng ý đề nghị này. Đề nghị giữ trạng thái Chờ đồng ý cho những người đại diện còn lại và Quản lý viện. Khi không còn người đại diện nào có tài khoản cổng, chỉ Quản lý viện quyết định được, và Hành chính MUST được thông báo. *(Suy ra từ BR-M11-07; feature 012 FR-005)*

**Bảng trạng thái đề nghị mua hộ** *(BR-M11-07)*:

| Trạng thái hiện tại | Lệnh / sự kiện | Trạng thái kế tiếp | Ai thực hiện | Điều kiện (chặn nếu không đạt) | Tác động |
| --- | --- | --- | --- | --- | --- |
| (chưa có) | Lập đề nghị | Nháp | Hành chính | — | — |
| Nháp | Gửi | Được phép mua | Hành chính | Số tiền dự kiến ≤ CFG-M11-02 | — |
| Nháp | Gửi | Chờ đồng ý | Hành chính | Số tiền dự kiến > CFG-M11-02 | Yêu cầu đồng ý gửi người đại diện qua cổng (feature 012, 009); vào danh sách chờ duyệt của Quản lý viện |
| Chờ đồng ý | Đồng ý | Được phép mua | Một người đại diện (qua cổng) hoặc Quản lý viện | Quyết định đầu tiên được ghi nhận (feature 000 FR-040) | Lưu người quyết định, kênh, thời điểm |
| Chờ đồng ý | Từ chối | Từ chối | Người đại diện hoặc Quản lý viện | Có lý do | Báo hành chính |
| Nháp, Chờ đồng ý, Được phép mua | Hủy | Hủy | Hành chính | Chưa ghi đã mua; có lý do | Báo người đã đồng ý (nếu có) |
| Được phép mua | **(Bổ sung, 2026-09-30, Q-251)** Xin đồng ý bổ sung (số tiền dự kiến mới) | Chờ đồng ý | Hành chính | Chưa ghi đã mua; số mới lớn hơn số được phép; có lý do | Yêu cầu đồng ý gửi người đại diện qua cổng; số được phép cũ giữ tới khi có quyết định |
| Chờ đồng ý (đồng ý bổ sung) | Từ chối | Được phép mua (số được phép cũ) | Người đại diện hoặc Quản lý viện | Có lý do | Báo hành chính |
| Chờ đồng ý (đồng ý bổ sung) | **(Q-269)** Rút yêu cầu bổ sung | Được phép mua (số được phép cũ) | Hành chính | Chưa có quyết định; có lý do | Báo người đại diện đã nhận yêu cầu |
| Được phép mua | Ghi đã mua | Đã mua | Hành chính | Số tiền thực tế, ngày mua; bằng chứng mua; **(Q-251)** FR-024 | Tạo khoản "Mua hộ" Nháp trỏ về đề nghị; gắn dấu "vượt số tiền đã đồng ý" nếu số thực tế lớn hơn số dự kiến đã được đồng ý hoặc duyệt |

Từ chối, Hủy, Đã mua là trạng thái cuối. Đề nghị mua hộ là đối tượng nhóm 2 riêng của feature này. Nó không phải một loại yêu cầu phê duyệt dùng chung của feature 000 FR-031, vì người quyết định có thể là người đại diện, và có trạng thái Được phép mua, Đã mua. Đề nghị mua hộ mượn hai quy tắc của feature 000: nhắc khi Chờ đồng ý quá CFG-M15-05 (mặc định \[48 giờ\]) và báo Quản lý viện khi quá CFG-M15-06 (mặc định \[96 giờ\]) theo FR-031a; chỉ ghi nhận quyết định đầu tiên theo FR-040. Tên "Chờ đồng ý" được giữ khác với "Chờ xác nhận" của feature 012, vì đây là đồng ý chi tiền, không phải xác nhận thay đổi quyền.

- **FR-024**: **(Sửa, 2026-09-30, Q-251)** "Ghi đã mua" MUST NOT bị chặn khi số tiền thực tế vượt số tiền được phép không quá CFG-M11-06 (mặc định \[10%\]), hoặc khi số thực tế không quá CFG-M11-02. Ngoài hai trường hợp đó, "Ghi đã mua" MUST bị chặn kèm lý do (Hành chính dùng lệnh "Xin đồng ý bổ sung", **sửa, 2026-10-06, Q-307**); ngoại lệ là Hành chính chọn lý do "mua gấp thuốc, vật tư y tế", khi đó khoản MUST mang thêm dấu "mua gấp vượt số tiền đã đồng ý". **(Làm rõ, 2026-10-01, Q-269)** Lý do này MUST chỉ chọn được khi mục cần mua là vật phẩm trong danh mục thuộc loại "thuốc" hoặc "vật tư y tế" (mục ngoài danh mục MUST NOT dùng được), và Hành chính MUST ghi Bác sĩ hoặc Điều dưỡng đã yêu cầu mua gấp (chọn từ nhân viên đang hoạt động). Các quy tắc sau áp cho mọi khoản vượt được ghi. Số tiền được phép là số dự kiến đã được đồng ý hoặc duyệt, hoặc số dự kiến với đề nghị được phép mua ngay. **(Làm rõ, 2026-10-01, Q-259)** Khi đề nghị đã có một hay nhiều lần "Xin đồng ý bổ sung" được chấp nhận, số tiền được phép là số của lần đồng ý hoặc duyệt có hiệu lực gần nhất; lần bổ sung bị từ chối không đổi số được phép. Số lần xin đồng ý bổ sung MUST NOT bị giới hạn; mỗi lần MUST lưu số cũ, số mới, lý do, người quyết định và thời điểm. **(Làm rõ, 2026-10-01, Q-269)** Đề nghị đang Chờ đồng ý cho một lần bổ sung được nhận biết bằng việc đã có số được phép; lần này MUST theo FR-023a và quy tắc nhắc chờ lâu như lần đồng ý đầu. Hành chính MUST rút được yêu cầu bổ sung khi chưa có quyết định ("Rút yêu cầu bổ sung", có lý do), đề nghị về Được phép mua với số được phép cũ; lệnh Hủy trong lúc chờ bổ sung hủy cả đề nghị như bảng trạng thái. Khi vượt, khoản "Mua hộ" MUST mang dấu "vượt số tiền đã đồng ý" và hiển thị số được phép bên cạnh số thực tế. Quản lý viện MUST nhập lý do chấp nhận phần vượt khi duyệt khoản đó; không có lý do thì lệnh Duyệt bị chặn. Khi khoản được duyệt, hệ thống MUST yêu cầu feature 009 báo người đại diện (mức Nhẹ, loại thông tin "chi phí") số được phép, số thực tế và lý do. Quy tắc áp dụng cả khi phần vượt làm số thực tế vượt CFG-M11-02 mà đề nghị trước đó không cần đồng ý. Hệ thống MUST NOT tự cắt số tiền về số được phép. *(Nguồn: BR-M11-07, CFG-M11-06; Clarification 2026-09-27, đề xuất Q-137; Q-251)*

#### F. Khoản điều chỉnh

- **FR-025**: Khoản điều chỉnh MUST là một khoản chi phí mới với số tiền âm hoặc dương, gồm: khoản gốc và kỳ gốc (bắt buộc, trừ khoản điều chỉnh bổ sung ở FR-003, FR-029, lúc đó là bản ghi nguồn và kỳ gốc), loại điều chỉnh (sửa sai sau chốt / theo bản ghi nguồn thay đổi / miễn giảm / bổ sung phát sinh muộn), lý do bắt buộc, số tiền chênh lệch. Khoản gốc MUST giữ nguyên. *(Nguồn: DBR-17, 15.6)*
- **FR-026**: Hành chính MUST lập được khoản điều chỉnh cho bất kỳ khoản chưa hủy nào, đã chốt hay chưa chốt (ví dụ miễn giảm theo Q-27). Tổng của khoản gốc và mọi khoản điều chỉnh chưa hủy trỏ về nó MUST NOT âm. Khoản điều chỉnh cho một khoản gốc chưa chốt MUST nằm trong cùng bảng với khoản gốc, để được chốt cùng nhau. Khoản điều chỉnh cho một khoản gốc đã chốt MUST theo FR-003. *(Nguồn: UC-63, Q-27, feature 004 FR-075a)*
- **FR-027**: **(Viết lại, 2026-10-06, Q-307)** Khi giá trị hiện hành của bản ghi nguồn đổi sau khi khoản gốc đã chốt (đính chính, hủy ghi nhận, giải phóng giường, nhận lại thuốc mang theo, đổi ngày kết thúc dự kiến, áp dụng yêu cầu đổi phòng/giường sau chuyển giường y tế theo feature 003 FR-030), hệ thống MUST báo Hành chính kèm khoản gốc, sự kiện gây ra và giá trị nguồn trước/sau. Hệ thống MUST NOT tự tạo khoản điều chỉnh và MUST NOT tính sẵn số tiền chênh lệch. Hành chính lập khoản điều chỉnh theo FR-025, FR-026: nhập số tiền chênh lệch so với tổng hiện hành (gốc + các điều chỉnh đã có) và lý do. Khoản trỏ về khoản gốc và sự kiện gây ra, và nằm ở bảng theo FR-003. Khoản bắt đầu ở Nháp, được Hành chính kiểm tra rồi Quản lý viện duyệt (15.6, BR-M11-05). *(Nguồn: BR-M11-05, DBR-17, 15.6, Q-307)*
- **FR-028**: Khoản điều chỉnh MUST đi đủ vòng đời mục D (kiểm tra, duyệt, chốt trong bảng chứa nó). Khoản điều chỉnh chưa Đã chốt MUST NOT thay đổi số liệu của kỳ gốc trong bảng, trong file kế toán hay trên cổng người thân. *(Nguồn: 15.6 "khoản Điều chỉnh mới đi lại vòng đời này")*

#### G. Chốt kỳ và kỳ cuối

- **FR-029**: Sau khi kỳ cuối đã chốt, khoản Hành chính lập cho sự kiện nguồn trong thời gian tính phí còn lại (tới thời điểm Kết thúc lưu trú hoặc qua đời) MUST là khoản điều chỉnh bổ sung ở **bảng bổ sung** (FR-002a) của người cao tuổi. Hành chính MUST được nhắc mỗi CFG-M02-09 (mặc định \[1 ngày\]) cho tới khi bảng đó được chốt. Quy tắc nhắc này áp cho mọi bảng bổ sung, kể cả bảng bổ sung mở sau khi lưu trú đã kết thúc. Các khoản này MUST NOT làm điều kiện "chi phí kỳ cuối đã chốt" của feature 004 trở về Chưa đạt và MUST NOT chặn lệnh Kết thúc lưu trú. Ngoại lệ là đổi ngày kết thúc dự kiến (FR-034) và quá ngày kết thúc dự kiến (FR-035): hai trường hợp này vẫn làm điều kiện về Chưa đạt, theo FR-034a. *(Nguồn: BR-M11-08; Clarification 2026-09-27, đề xuất Q-134)*
- **FR-030**: *(Sửa 2026-12-18, Q-555)* Lệnh Chốt (Duyệt và chốt) MUST duyệt cùng lệnh mọi khoản Đã kiểm tra của bảng, kể cả khoản nhập tay, mua hộ, điều chỉnh, rồi chốt. Bảng có khoản vượt số đã đồng ý (EXCEEDS_CONSENT, URGENT_EXCESS) MUST nhận một lý do chấp nhận phần vượt trong lệnh (`excessApprovalReason`), thiếu thì chặn EXCESS_APPROVAL_REASON_REQUIRED kèm các khoản đó; người đại diện được báo như lệnh duyệt khoản. Khi còn khoản Nháp, khoản thiếu đơn giá hoặc khoản do chính người chốt kiểm tra, lệnh MUST bị chặn, không duyệt khoản nào, và liệt kê các khoản đó. Bản trước Q-555: lệnh Chốt MUST duyệt cùng lệnh mọi khoản theo sự kiện Đã kiểm tra của bảng (ghi người duyệt, lịch sử, nhật ký như lệnh Duyệt) rồi chốt, cho mọi loại bảng. Khi còn khoản Nháp, khoản nhập tay, mua hộ, điều chỉnh Đã kiểm tra chưa duyệt riêng, khoản thiếu đơn giá, khoản vượt số đã đồng ý chưa duyệt kèm lý do, hoặc khoản do chính người chốt kiểm tra, lệnh MUST bị chặn, không duyệt khoản nào, và hệ thống MUST liệt kê các khoản đó. *(Nguồn: BR-M11-06, Q-467; sửa 2026-12-03: mở rộng cách chốt bảng kỳ cuối cho mọi bảng)*
- **FR-031**: Khi tới hạn chốt theo CFG-M11-01 (xem FR-001) mà bảng của một kỳ đã kết thúc chưa Đã chốt, Bộ lập lịch MUST nhắc hành chính (với bảng Đang mở) hoặc Quản lý viện (với bảng Chờ chốt) mỗi ngày cho tới khi chốt. Nếu bảng Đang mở còn khoản "thiếu đơn giá", Quản lý viện MUST cũng được nhắc mỗi ngày, vì chỉ Quản lý viện tạo được phiên bản đơn giá (FR-012). **(Bổ sung, 2026-10-06, Q-306)** Sau ngày cuối của kỳ, nếu một người có thời gian tính phí trong kỳ chưa có bảng thường, hệ thống MUST nhắc Hành chính mỗi ngày cho tới khi bảng được lập; đây là lời nhắc, không lập bảng hay khoản. *(Nguồn: CFG-M11-01, Q-132, Q-135)*
- **FR-032**: Khi hành chính gửi chốt một bảng, hệ thống MUST so sánh tổng của bảng với tổng của bảng kỳ liền trước của cùng người cao tuổi. Nếu tổng tăng quá CFG-M11-03 (mặc định \[30%\]), hệ thống MUST cảnh báo hành chính (mức Nhẹ, feature 009) kèm tỷ lệ tăng và ba loại chi phí tăng nhiều nhất. Tổng để so sánh là tổng các khoản chưa hủy của **bảng thường**, gồm khoản điều chỉnh có kỳ gốc là chính kỳ đó. Không gồm khoản điều chỉnh có kỳ gốc khác, không gồm bảng bổ sung. Không so sánh khi kỳ liền trước không có bảng thường, hoặc một trong hai bảng không đủ tháng. "Đủ tháng" nghĩa là thời gian tính phí (FR-011) phủ từ ngày 1 tới ngày cuối tháng; ngày vắng vẫn nằm trong thời gian tính phí. Ngưỡng là giá trị CFG-M11-03 hiện hành lúc gửi chốt. Cảnh báo MUST NOT chặn việc gửi chốt. *(Nguồn: BR-M11-07, feature 000 FR-018)*
- **FR-033**: Chốt bảng MUST theo "hoặc toàn bộ, hoặc không": mọi khoản Đã duyệt chuyển Đã chốt, tổng được lưu và bảng Đã chốt trong cùng một lần. Lệnh chốt dựa trên trạng thái bảng đã cũ MUST bị từ chối. *(Nguồn: feature 000)*
- **FR-034**: **(Viết lại, 2026-10-06, Q-306)** Khi feature 004 báo hồ sơ kết thúc lưu trú được lập với ngày kết thúc dự kiến E: sự kiện sau E không còn là sự kiện tính phí (FR-011); bảng của kỳ chứa E MUST được đánh dấu **kỳ cuối**, tính đến E (lập cùng lệnh nếu chưa có); Hành chính lập trước phí lưu trú các ngày tới E (FR-007) và MUST được thông báo. Khi E đổi: nếu kỳ cuối chưa chốt, khoản của các ngày sau E mới MUST chuyển Đã hủy với lý do "đổi ngày kết thúc", và khi E muộn hơn Hành chính được báo để lập khoản cho các ngày mới; nếu kỳ cuối đã chốt, Hành chính được báo để lập khoản điều chỉnh (E muộn hơn: khoản điều chỉnh bổ sung cho các ngày mới; E sớm hơn: khoản điều chỉnh cho các ngày bị bỏ), các khoản này mang dấu "ảnh hưởng kết thúc lưu trú", và điều kiện chi phí theo FR-034a. Khi hồ sơ kết thúc bị hủy, sự kiện sau E lại là sự kiện tính phí và Hành chính được báo để lập khoản. *(Nguồn: BR-M11-08, Q-21, feature 004 FR-066)*
- **FR-034a**: Feature này MUST cung cấp cho feature 004 trạng thái của điều kiện "chi phí kỳ cuối đã chốt". **(Sửa, 2026-10-06, Q-306)** Điều kiện Đạt khi đồng thời thỏa: (1) bảng kỳ cuối Đã chốt; (2) mọi ngày lưu trú trong kỳ cuối tới E, và mọi ngày đã kết thúc sau E khi lệnh Kết thúc lưu trú chưa thực hiện (FR-035), đều có khoản phí lưu trú (gốc hoặc điều chỉnh bổ sung) thuộc bảng Đã chốt; (3) không còn khoản điều chỉnh chưa chốt mang dấu "ảnh hưởng kết thúc lưu trú"; (4) *(bổ sung 2026-11-29, góp ý demo BF-10)* mọi bảng thường của người đó có kỳ không sau tháng chứa mốc dừng đều Đã chốt, lý do chưa đạt nêu từng tháng ("Bảng chi phí MM/yyyy chưa chốt"). Hệ thống MUST gắn dấu này cho khoản Hành chính lập do đổi ngày kết thúc dự kiến (FR-034) hoặc do quá ngày kết thúc dự kiến (FR-035), nhận biết theo ngày phát sinh nằm ngoài khoảng mà kỳ cuối đã chốt. Khoản điều chỉnh bổ sung theo FR-029 (sự kiện thường sau khi kỳ cuối đã chốt) MUST NOT mang dấu này. Điều kiện kiểm tra lại mỗi khi một bảng liên quan được chốt, E đổi, hoặc một ngày sau E kết thúc. *(Nguồn: BR-M11-08, Q-21, Q-26, Q-134, Q-230, feature 004 FR-066, FR-066a)* *(2026-11-27, Q-459: khoản tháng đã chốt tính là đã phủ mọi ngày của tháng đó.)*
- **FR-035**: **(Sửa, 2026-10-06, Q-306)** Khi hết ngày E mà lệnh Kết thúc lưu trú chưa thực hiện, các ngày từ E + 1 trở đi là sự kiện tính phí cho tới khi có ngày kết thúc dự kiến mới (BR-M11-08). Hệ thống MUST báo Hành chính khi ngày E kết thúc mà chưa có lệnh Kết thúc lưu trú; Hành chính lập phí các ngày đó theo FR-007. Nếu kỳ cuối đã chốt, các khoản này là khoản điều chỉnh bổ sung mang dấu "ảnh hưởng kết thúc lưu trú" (FR-034a). *(Nguồn: BR-M11-08, Q-26, feature 004 FR-066a)*
- **FR-036**: Khi người cao tuổi qua đời, sự kiện sau thời điểm qua đời MUST NOT lập được khoản (**sửa, 2026-10-06, Q-306**). Ngày qua đời vẫn được tính phí lưu trú trọn ngày, theo hệ số của ngày đó (Q-141). "Dừng từ thời điểm qua đời" áp cho mọi sự kiện nguồn có thời điểm (giờ) sau thời điểm qua đời, và cho mọi ngày lưu trú sau ngày qua đời. Phí lưu trú chỉ có ngày phát sinh, không có mốc giờ. Sự kiện nguồn có thời điểm phát sinh trước thời điểm qua đời nhưng được ghi sau vẫn lập được khoản. Khoản ngày đã lập trước cho các ngày sau ngày qua đời MUST chuyển Đã hủy; nếu đã chốt, Hành chính được báo để lập khoản điều chỉnh. Khi kỳ cuối và mọi bảng bổ sung **đang tồn tại tại thời điểm đó** Đã chốt, hệ thống MUST báo feature 004 để mục "chốt chi phí kỳ cuối" của danh sách việc sau qua đời chuyển Hoàn thành. Bảng bổ sung mở sau thời điểm này (sự kiện tới muộn) MUST NOT làm mục đó quay lại Chưa hoàn thành, vì hồ sơ lưu trú có thể đã đóng. Bảng đó chỉ được nhắc theo FR-029. *(Nguồn: BR-M11-08, 6.7, feature 004 FR-070, FR-071; Clarification 2026-09-27, đề xuất Q-141)*

#### H. Cung cấp cho người thân và kế toán

- **FR-037**: Hệ thống MUST cung cấp cho feature 012 **bảng chi phí** của mỗi bảng Đã chốt, gồm từng khoản (theo FR-019 với khoản thuốc), khoản điều chỉnh kèm kỳ gốc, tổng theo loại và tổng cộng. Chỉ người thân có quyền xem chi phí được xem (feature 012 FR-046). *(Nguồn: 15.6 "Gửi người thân", 14.5)*
- **FR-038**: Hệ thống MUST cung cấp **chi phí tạm tính** của một người cao tuổi cho một khoảng ngày bất kỳ trong kỳ đang mở (dùng cho cổng của feature 012; bản tin bỏ theo Q-396): tổng theo loại chi phí của các khoản chưa hủy, thuộc bảng chưa chốt, ở mọi trạng thái Nháp, Đã kiểm tra, Đã duyệt. Khoản được xếp vào khoảng ngày theo ngày phát sinh. Riêng khoản điều chỉnh có kỳ gốc đã chốt được xếp theo ngày tạo khoản, nên không làm đổi số của kỳ gốc (FR-028). Không cộng khoản nhập tay và mua hộ chưa Đã duyệt (FR-022). Tạm tính không kèm chi tiết từng khoản và có nhãn "tạm tính, chưa chốt". Khoản mang dấu "thiếu đơn giá" không có số tiền nên không được cộng; khi có, tổng MUST kèm ghi chú "còn khoản chưa có đơn giá". *(Nguồn: feature 012 FR-046, FR-052; Clarification 2026-09-27, đề xuất Q-136)*
- **FR-038a** *(mới 2026-09-28, đồng bộ spec 017)*: Hệ thống MUST cung cấp cho feature 017 **tổng chi phí chưa chốt** của một người cao tuổi: tổng các khoản thuộc **mọi** bảng chưa Đã chốt của người đó (bảng thường của kỳ hiện tại và kỳ trước còn Đang mở hoặc Chờ chốt, bảng bổ sung), theo cùng thành phần của FR-038 (Q-136): khoản chưa hủy, không cộng khoản nhập tay và mua hộ chưa Đã duyệt, không cộng khoản thiếu đơn giá. Giá trị MUST được tính lại mỗi khi một khoản được tạo, tính lại, hủy, hoặc một bảng Đã chốt. *(Nguồn: BR-M11-13, 15.9, Q-136, Q-228; feature 017 FR-016)*
- **FR-039** *(đã chỉnh sửa 2026-09-28, Q-212)*: **Kế toán** MUST xuất được dữ liệu cho kế toán theo kỳ, gồm mọi khoản Đã chốt của các bảng Đã chốt trong kỳ, với các cột: mã người cao tuổi, họ tên, kỳ, loại chi phí, mô tả (với khoản thuốc là mã vật phẩm, FR-019), ngày phát sinh, số lượng, đơn vị, đơn giá, thành tiền, dấu "thuộc gói", mã tham chiếu nguồn, và với khoản điều chỉnh: mã khoản gốc, kỳ gốc, loại điều chỉnh. Định dạng là Excel/CSV theo Q-05. Bốn cột ngày phát sinh, đơn vị, dấu "thuộc gói", loại điều chỉnh được thêm so với mục 23 và cần kế toán của cơ sở (người quyết định Q-05) xác nhận. File MUST ghi danh sách người cao tuổi có bảng chưa chốt trong kỳ. MUST NOT xuất khoản hoặc bảng chưa chốt. *(Nguồn: 23, UC-64, Q-05)* **(Bổ sung, 2026-12-14, NFR-DEF-019)** File MUST kèm phần "Tổng hợp vắng mặt trong kỳ" cho kế toán (Report 3, External Interfaces): mỗi người có bảng trong kỳ và có vắng, gồm mã, họ tên, kỳ, số ngày vắng nội trú, số buổi bán trú vắng có báo và không báo; tính theo bản ghi lưu trú, không phụ thuộc bảng đã chốt. Phần này chỉ có số ngày, số buổi, không có khoản tiền.
- **FR-040**: Khi một bảng Đã chốt, hệ thống MUST yêu cầu feature 009 thông báo mức Trung bình, loại thông tin "chi phí", tới người thân có quyền xem chi phí của người cao tuổi đó. *(Nguồn: 15.6, feature 009)*
- **FR-041**: Mỗi lần xuất MUST được ghi lại: người xuất, thời điểm, kỳ, phạm vi, danh sách bảng có trong file, số khoản, tổng số tiền. Mỗi bảng MUST lưu lần xuất đầu tiên có chứa nó. Kế toán MUST chọn được phạm vi xuất: (a) toàn bộ bảng đã chốt của kỳ; (b) chỉ các bảng đã chốt chưa từng được xuất. Mỗi file MUST có dòng tổng kiểm soát (số bảng, số khoản, tổng tiền) và đánh dấu từng bảng là "xuất lần đầu" hay "đã xuất trước đó", để kế toán không nhập trùng. Xuất lại cùng kỳ, cùng phạm vi (a), khi không có bảng mới chốt MUST cho cùng nội dung. *(Nguồn: 19.4, 23; suy ra từ 15.1 "cung cấp dữ liệu cho kế toán")*
- **FR-042** *(đã chỉnh sửa 2026-09-28, Q-211)*: **Feature này** MUST NOT ghi nhận thu tiền, công nợ, số đã thanh toán, hóa đơn hay bút toán, và đặt cọc không được trừ vào bảng chi phí. Việc thu tiền, số dư, công nợ ("còn nợ"), trừ bảng chi phí vào số dư và quyết toán thuộc **feature 017** (15.9): khi một bảng Đã chốt, feature này chỉ gửi sự kiện cho feature 017 (bảng giao tiếp "Gửi 017"). Hóa đơn và bút toán vẫn nằm ngoài hệ thống. *(Bổ sung 2026-10-22, Q-378)* Phiếu báo phí của bảng Đã chốt do feature 017 phát hành (feature 017 FR-031). *(Nguồn: 1.2, 6.5, 15.1, 15.9)*

#### I. Quyền

- **FR-043**: Quyền theo Permission Matrix 4.4. Đây là tập lệnh đầy đủ và MUST khớp cột "Ai thực hiện" của ba bảng trạng thái:
  - **Hành chính** (T, toàn viện): lập khoản theo sự kiện (từng khoản hoặc hàng loạt), Kiểm tra, Bỏ kiểm tra, lập khoản nhập tay, lập khoản điều chỉnh, Hủy khoản do mình lập, lập / gửi / hủy đề nghị mua hộ, Ghi đã mua, Gửi chốt.
  - **Kế toán** *(mới 2026-09-28, Q-212; Phụ lục 27 cột KT, chú thích ²⁸)*: xuất kế toán (FR-039, FR-041); xem bảng chi phí và khoản (X¹⁶, khoản thuốc chỉ thấy mã vật phẩm, FR-019).
  - **Quản lý viện** (D, toàn viện): Duyệt, Trả lại, Chốt bảng, đồng ý / từ chối đề nghị mua hộ, tạo phiên bản đơn giá (FR-012), xem toàn bộ. Quản lý viện MUST NOT xuất kế toán, vì ma trận chỉ cho D ở dòng "Chốt kỳ, xuất kế toán"; quyền xuất là T của Kế toán.
  - **Người thân** (X): xem theo FR-037, FR-038; người đại diện đồng ý hoặc từ chối đề nghị mua hộ (FR-023a).
  - **Hệ thống / Bộ lập lịch** (**sửa, 2026-10-06, Q-306, Q-307**): tính lại, đưa về Nháp hoặc hủy khoản chưa chốt khi bản ghi nguồn đổi; gỡ dấu "lập trước"; chuyển trạng thái kỳ theo lịch; nhắc và thông báo. Hệ thống không lập khoản, bảng hay khoản điều chỉnh, trừ tác động kèm lệnh của actor (FR-002, FR-002a, FR-034).

  Các vai trò khác MUST NOT xem chi phí. *(Nguồn: 4.4 dòng "Chi phí, khoản điều chỉnh", "Chốt kỳ, xuất kế toán"; UC-61 → UC-64; BR-M11-07)*

#### J. Thông báo

- **FR-044**: Feature này MUST yêu cầu feature 009 gửi đúng các thông báo ở bảng dưới, theo khuôn chung của feature 009 FR-001. Mọi thông báo tới người thân mang loại thông tin "chi phí", nên chỉ tới người có quyền xem chi phí (feature 009 FR-013). Nội dung thông báo MUST NOT chứa tên thuốc (FR-019). Thông báo không khẩn tới người thân chịu giờ yên tĩnh do feature 009 áp dụng (BR-M13-03); spec này không đặt ngoại lệ. Mọi "báo", "thông báo", "nhắc" trong FR và bảng trạng thái của spec này MUST có dòng tương ứng ở bảng dưới. *(Nguồn: 17, BR-M13-01, BR-M13-03, BR-M13-04, feature 009)* **(Bổ sung 2026-10-18, feature 009 FR-001a)** Mọi thông báo tới người thân ở bảng dưới (bảng Đã chốt, đề nghị mua hộ cần đồng ý, bị hủy sau khi đã đồng ý, khoản mua hộ vượt số đã đồng ý, đề nghị Chờ đồng ý quá hạn) là "về việc của chính người thân" (khoản phải trả, việc người thân phải quyết định); không thông báo nào cần mã Q-354.

| Sự kiện | Người nhận | Mức | Căn cứ |
| --- | --- | --- | --- |
| Khoản mang dấu "thiếu đơn giá" | Hành chính | Nhẹ | FR-012 |
| Khoản bị Quản lý viện trả lại; bảng về Đang mở do khoản bị hệ thống đưa về Nháp | Hành chính | Nhẹ | FR-004, bảng khoản |
| Bản ghi nguồn của khoản đã chốt đổi giá trị (cần lập khoản điều chỉnh); áp dụng đổi phòng/giường sau chuyển giường y tế | Hành chính | Nhẹ | FR-027, Edge Cases |
| Hồ sơ kết thúc được lập, đổi ngày kết thúc dự kiến, bị hủy; hết ngày E chưa Kết thúc lưu trú; thời gian tính phí thay đổi | Hành chính | Nhẹ | FR-011, FR-034, FR-035 |
| Người có thời gian tính phí chưa có bảng thường sau ngày cuối kỳ | Hành chính | Nhẹ | FR-031 |
| Điều kiện "chi phí kỳ cuối đã chốt" về Chưa đạt | Hành chính | Nhẹ | FR-034a |
| Bảng được gửi chốt | Quản lý viện | Nhẹ | Bảng trạng thái bảng chi phí |
| Cảnh báo biến động chi phí | Hành chính | Nhẹ | FR-032 |
| Quá hạn chốt; còn khoản thiếu đơn giá sau hạn | Hành chính / Quản lý viện | Nhẹ | FR-031 |
| Nhắc bảng bổ sung chưa chốt | Hành chính | Nhẹ | FR-029 |
| Bảng Đã chốt | Người thân có quyền xem chi phí | Trung bình | FR-040 |
| Đề nghị mua hộ cần đồng ý | Người đại diện Hiệu lực; Quản lý viện | Trung bình (người đại diện); Nhẹ (Quản lý viện) | FR-023, FR-023a |
| Đề nghị mua hộ được đồng ý hoặc bị từ chối; không còn người đại diện có tài khoản | Hành chính | Nhẹ | Bảng đề nghị mua hộ, FR-023a |
| Đề nghị mua hộ bị hủy sau khi đã được đồng ý | Người đã đồng ý | Nhẹ | Bảng đề nghị mua hộ |
| Khoản mua hộ vượt số đã đồng ý được duyệt | Người đại diện | Nhẹ | FR-024 |
| Đề nghị Chờ đồng ý quá CFG-M15-05 (mặc định \[48 giờ\]) / CFG-M15-06 (mặc định \[96 giờ\]) | Người có quyền quyết định / Quản lý viện | Trung bình (Q-311) | Bảng đề nghị mua hộ |

### Giao tiếp với feature khác

| Hướng | Feature | Nội dung | Dữ liệu tối thiểu |
| --- | --- | --- | --- |
| Nhận | 004 | Nội dung hợp đồng hiệu lực tại ngày D (đơn giá, cách tính giá, gói, loại lưu trú) | Hợp đồng, phụ lục, đơn giá từng khoản, dịch vụ thuộc gói |
| Nhận | 004 | Dữ liệu để feature này tính ngày lưu trú (FR-005a): trạng thái lưu trú theo ngày, ngày vắng, ngày giải phóng giường, dấu "chưa vào ở" (Q-395) | Người cao tuổi, ngày, lượt vắng, đã giải phóng giường, dấu |
| Nhận | 004 | Ngày khu bán trú nghỉ (Q-140) | Ngày, người khai báo |
| Nhận | 004 | Hồ sơ kết thúc lưu trú (lập, kèm việc lập hoặc đánh dấu bảng kỳ cuối; đổi ngày; hủy; quá ngày dự kiến); Hủy tiếp nhận; qua đời | Người cao tuổi, ngày kết thúc dự kiến, thời điểm |
| Nhận | 004 | Danh mục dịch vụ, vật phẩm và phiên bản đơn giá | Dịch vụ/vật phẩm, đơn vị, đơn giá, hiệu lực từ/đến |
| Gửi | 004 | Điều kiện "chi phí kỳ cuối đã chốt" (FR-034a); mục "chốt chi phí kỳ cuối" sau qua đời (FR-036) | Người cao tuổi, trạng thái, thời điểm chốt |
| Nhận | 005 | Kết quả có tính phí; đính chính hoặc hủy ghi nhận; trạng thái có mặt bán trú theo ngày, kể cả điểm danh đến ngoài lịch (Q-140) | Như bảng giao tiếp của feature 005 |
| Nhận | 006 | Liều và lần dùng PRN nguồn viện Đã dùng (không gồm liều thuộc lần giao đã tính phí, liều nguồn gia đình gửi); lần giao và nhận lại thuốc mang theo; đính chính | Liều/lần giao, thuốc, nguồn thuốc, số lượng, thời điểm |
| Gửi | 006 | Đề nghị mua hộ thuốc đã Đã mua, để tiếp nhận với nguồn "gia đình gửi" (Q-139) | Đề nghị, người cao tuổi, mục, số lượng, ngày mua |
| Nhận | 011 | Suất ăn của người thân ở lại: ghi và hủy (hủy trước giờ bữa; sau giờ bữa không hủy vì người thân không ăn) | Suất, người thân, lượt ở lại, người cao tuổi được gắn, bữa, ngày bữa, trạng thái (Đã ghi / Đã hủy) |
| Nhận | 012 | Đêm người thân ở lại; đồng ý hoặc từ chối đề nghị mua hộ của người đại diện | Lượt ở lại, đêm; đề nghị, người đại diện, quyết định |
| Gửi | 012 | Bảng chi phí đã chốt; chi phí tạm tính; đề nghị mua hộ cần đồng ý (kèm dấu "số dư không đủ" nhận từ 017) | Theo FR-037, FR-038, FR-023 |
| Gửi | 017 | *(mới 2026-09-28)* Bảng Đã chốt (thường hoặc bổ sung), gửi đúng một lần cho mỗi bảng, gửi lặp được nhận diện theo mã bảng; tổng chi phí chưa chốt (FR-038a); phí ngày cơ sở của hợp đồng tính theo tháng (FR-009); đề nghị mua hộ được gửi, được quyết định, bị hủy | Mã bảng (duy nhất), loại bảng, kỳ, người cao tuổi, tổng có dấu, thời điểm chốt; tổng chưa chốt; đề nghị, số tiền dự kiến, trạng thái |
| Gửi | 017 | *(bổ sung 2026-10-22, Q-378)* Chi tiết khoản Đã chốt của một bảng cho phiếu báo phí (khoản thuốc theo FR-019) | Bảng, khoản, loại, mô tả, ngày phát sinh, số lượng, đơn vị, đơn giá, thành tiền, khoản điều chỉnh kèm kỳ gốc |
| Nhận | 017 | *(mới 2026-09-28)* Dấu "số dư không đủ" của đề nghị mua hộ, tính lại tới khi đề nghị được quyết định (feature 017 FR-021, BR-M11-15). Dấu MUST hiển thị cho người đại diện và Quản lý viện khi đồng ý hoặc từ chối; dấu không chặn | Đề nghị, dấu, thời điểm tính |
| Nhận | 014 | Điểm danh hoạt động có thu phí và việc hủy lượt (đính chính điểm danh, Hủy ghi nhận điểm danh rời viện, feature 014 FR-031, FR-031a); giờ về theo ngày của bán trú lấy từ feature 005 (Q-176) | Buổi, người cao tuổi, hoạt động/dịch vụ, bản ghi điểm danh |
| Gửi | 009 | Các thông báo ở bảng FR-044 | Nguồn, mức, nhóm người nhận, loại thông tin "chi phí" |
| Gửi | 016 | Dữ liệu cho báo cáo chi phí 18.4 và dashboard 18.5 | Khoản (loại, nguồn sinh, người lập, dịch vụ/vật phẩm/thuốc/hoạt động, ngày phát sinh, số lượng, đơn giá, thành tiền, dấu "thiếu đơn giá", "thuộc gói", trạng thái); bảng (thường/bổ sung, kỳ, trạng thái, hạn chốt); khoản điều chỉnh (khoản gốc, kỳ gốc); kỳ của viện và trạng thái |

### Key Entities *(include if feature involves data)*

- **Kỳ chi phí (KY_CHI_PHI)** – nhóm 2: từ ngày, đến ngày, hạn chốt, trạng thái, thời điểm Đã chốt.
- **Bảng chi phí** – nhóm 2 → 3 khi chốt: kỳ, người cao tuổi, loại bảng (thường / bổ sung), là kỳ cuối, đến ngày (với kỳ cuối), tổng theo loại, tổng cộng, người gửi chốt, người chốt, thời điểm chốt, lần xuất đầu tiên, trạng thái. Mỗi người, mỗi kỳ có đúng một bảng thường; tối đa một bảng bổ sung chưa chốt mỗi kỳ, bảng đã chốt giữ nguyên (FR-002, FR-002a).
- **Ngày lưu trú** – số liệu tính từ dữ liệu feature 004, không có lệnh tạo (**sửa, 2026-10-06, Q-306**): người cao tuổi, hợp đồng, ngày, có mặt / vắng, lượt vắng, đã giải phóng giường, dấu "chưa vào ở" (FR-005a; Q-395). Giá trị dùng cho mỗi khoản được lưu trong khoản và lịch sử tính lại.
- **Khoản chi phí (CHI_PHI)** – nhóm 2 → 3 khi chốt: các trường ở FR-014, cộng với lý do chấp nhận phần vượt (khoản mua hộ, FR-024), người kiểm tra, người duyệt; khoản điều chỉnh là một khoản chi phí có khoản gốc (quan hệ "điều chỉnh cho" trong ERD).
- **Lịch sử tính lại** – nhóm 3: khoản, giá trị trước/sau (số lượng, đơn giá, hệ số, số tiền), căn cứ, sự kiện gây ra, thời điểm.
- **Đề nghị mua hộ** – nhóm 2: người cao tuổi, mục, số lượng, số tiền dự kiến, số tiền được phép, giá trị CFG-M11-02 lúc gửi, lý do, người yêu cầu (nhân viên hoặc người thân), những người đại diện được gửi yêu cầu đồng ý, người quyết định và kênh (cổng / Quản lý viện), số tiền thực tế, ngày mua, bằng chứng, tham chiếu lần tiếp nhận thuốc ở feature 006 (với thuốc, Q-139), trạng thái.
- **Lần xuất dữ liệu kế toán** – nhóm 3: kỳ, phạm vi, người xuất, thời điểm, danh sách bảng, số khoản, tổng số tiền.
- Dùng từ feature khác: **Hợp đồng**, **Phụ lục**, **Dịch vụ/vật phẩm (DICH_VU)**, **Phiên bản đơn giá (PHIEN_BAN_DON_GIA)**, **Lượt vắng (LUOT_VANG)** (feature 004); **Công việc/kết quả (CONG_VIEC)**, **Có mặt bán trú (CO_MAT_BAN_TRU)** (feature 005); **Liều thuốc (LIEU_THUOC)** (feature 006); **Lượt ở lại** (feature 012); **Điểm danh (DIEM_DANH)** (feature 014).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% khoản theo sự kiện trong đợt kiểm thử trỏ về đúng một bản ghi nguồn tồn tại. 100% lệnh lập trùng cho cùng đơn vị tính phí và lệnh lập cho sự kiện ngoài thời gian tính phí bị chặn. 0 khoản do hệ thống tự lập (Q-306, Q-307).
- **SC-002**: **(Sửa, 2026-11-27, Q-459; 2026-11-28, Q-472)** Với bộ kiểm thử 12 tháng (tháng 28, 29, 30, 31 ngày; vào, ra giữa tháng; có và không có vắng; có phụ lục đổi giá), mỗi tháng có ngày tính phí của hợp đồng nội trú dài hạn giá tháng có đúng một khoản phí lưu trú bằng giá tháng tại ngày tính phí đầu tiên, riêng tháng chứa mốc dừng tính phí khớp tính tay theo số ngày (chấm dứt trước hạn mà không qua đời thì đủ giá tháng, Q-505); mỗi gói của nội trú ngắn ngày giá tháng có đúng một khoản bằng giá tháng (qua đời thì theo số ngày); nội trú ngắn ngày, hợp đồng giá ngày và bán trú khớp tính tay theo FR-009.
- **SC-003**: 100% khoản trong bộ kiểm thử có đơn giá khớp căn cứ đúng (hợp đồng hiệu lực hoặc phiên bản đơn giá tại ngày phát sinh). 100% khoản thuộc gói có số tiền 0 và vẫn có nguồn.
- **SC-004**: 0 lệnh chốt thành công khi bảng còn khoản Nháp, hoặc khoản Đã kiểm tra không được duyệt cùng lệnh chốt theo FR-030. 0 thao tác sửa, xóa, hủy thành công trên khoản hoặc bảng Đã chốt.
- **SC-005**: 100% lần bản ghi nguồn thay đổi sau chốt có thông báo tới Hành chính, và 0 khoản điều chỉnh do hệ thống tự tạo. 100% lần bản ghi nguồn thay đổi trước chốt tính lại hoặc hủy đúng khoản. Cả hai việc xong trong vòng 5 phút kể từ khi bản đính chính nguồn được lưu. Tổng kỳ gốc trong bảng đã chốt và file đã xuất không đổi.
- **SC-006**: Lệnh lập hàng loạt phí lưu trú cả tháng (30 ngày) cho một người, hoặc 300 bản ghi nguồn cùng loại, xong trong không quá 30 giây (NFR-01).
- **SC-007**: Trong đợt thử với dữ liệu một tháng của 300 người cao tuổi, hành chính chỉ phải xem xét riêng từng khoản có dấu, khoản nhập tay, mua hộ, điều chỉnh (các khoản còn lại kiểm tra hàng loạt được). Toàn bộ bảng thường của kỳ được gửi chốt trong không quá 2 ngày làm việc sau ngày cuối kỳ. Đây là mục tiêu đo trong đợt thử để đánh giá lợi ích của kiểm tra hàng loạt, không phải tham số và không thay hạn chốt CFG-M11-01 (FR-001).
- **SC-008**: 100% khoản trong bảng đã chốt (trừ khoản nhập tay và khoản điều chỉnh miễn giảm) truy được về một bản ghi nguồn tồn tại mà không cần tra cứu ngoài hệ thống. 100% khoản nhập tay có lý do và người duyệt.
- **SC-009**: File xuất kỳ khớp 100% với các bảng đã chốt (số khoản, tổng theo người, tổng kỳ, dòng tổng kiểm soát). Xuất lại cùng phạm vi "toàn bộ" khi không có bảng mới chốt cho cùng nội dung. Tổng các file phạm vi "chỉ bảng chưa từng xuất" của một kỳ bằng file phạm vi "toàn bộ" của kỳ đó, không trùng bảng nào.
- **SC-010**: 0 khoản lập được cho sự kiện có thời điểm sau thời điểm qua đời, hoặc cho ngày sau ngày qua đời. Khoản phí lưu trú của chính ngày qua đời là đúng quy tắc (Q-141). 0 khoản lập được cho ngày sau ngày kết thúc dự kiến (khi chưa quá hạn). 100% kỳ cuối được chốt, và mọi ngày tới ngày kết thúc dự kiến có khoản phí lưu trú đã chốt, trước khi lệnh Kết thúc lưu trú thành công.
- **SC-011**: 0 lần mua hộ vượt CFG-M11-02 được ghi đã mua khi chưa có đồng ý của người đại diện hoặc duyệt của Quản lý viện.
- **SC-012**: 0 lần tên thuốc hoặc hàm lượng xuất hiện với Hành chính, với người thân không có quyền xem sức khỏe có tác dụng, hoặc trong file kế toán, kể cả qua lịch sử tính lại, nhật ký, thông báo và chi phí tạm tính (FR-019, Q-133).

## Assumptions

- Số feature `010` theo bản đồ feature ở mục 4.2 `docs/phan-tich-yeu-cau.md` (UC-61 → UC-64) và theo cách các spec 001, 004, 005, 006, 012 đã gọi Module 11.
- "Chốt kỳ" thuộc hai bước theo dòng "Chốt kỳ, xuất kế toán" của Permission Matrix (HC T, QL D): hành chính gửi chốt, Quản lý viện chốt. Cách hiểu này khớp UC-62 ("Duyệt và chốt kỳ chi phí", Quản lý viện) và BR-M11-08 ("quản lý duyệt và chốt").
- Kiểm tra và duyệt thực hiện được hàng loạt (trừ khoản do Hành chính lập, FR-015). Với quy mô 300 người, mỗi kỳ có hàng nghìn khoản, nên thao tác từng khoản là không khả thi.
- Phí lưu trú của một ngày chỉ lập được sau khi ngày kết thúc, để biết trạng thái có mặt, vắng và giải phóng giường của cả ngày. Riêng bảng kỳ cuối được lập trước theo yêu cầu của Q-21.
- Buổi bán trú "Vắng có báo" vẫn tạo khoản với hệ số 0% (số tiền 0) để truy xuất. Nguồn: bảng 6.7 cho dòng này hệ số 0%, không nói "không tính"; cùng cách với BR-M11-03 "vẫn giữ để truy xuất".
- Gói trong hợp đồng không có hạn mức số lần. Mọi lần dùng dịch vụ hoặc vật phẩm thuộc gói có số tiền 0. Nguồn: BR-M11-03 và DBR-16 không nêu hạn mức; hợp đồng (feature 004 FR-019) chỉ đánh dấu "dịch vụ thuộc gói". Nếu cơ sở cần hạn mức gói, phải bổ sung vào 6.3 trước.
- Khoản điều chỉnh và khoản điều chỉnh bổ sung nằm ở bảng chưa chốt của kỳ hiện tại, hoặc bảng bổ sung (FR-002a, FR-003); không mở lại bảng đã chốt.
- *(Bỏ theo Q-395)* Không còn dấu "chờ quyết định"; giảm phí khi vắng dài ngày bằng khoản điều chỉnh.
- Cảnh báo biến động (BR-M11-07) tính theo từng người cao tuổi, chỉ khi tổng tăng, và bỏ qua khi một trong hai bảng không đủ tháng (FR-032).
- Đơn giá thuốc nguồn viện nằm trong danh mục vật phẩm, phiên bản đơn giá do Quản lý viện quản lý (feature 004 FR-034, feature 006 FR-003).
- Đặt cọc không được khấu trừ hay hiển thị trong bảng chi phí; tiền cọc và cấn trừ cọc thuộc feature 017 (6.5, 15.9, đã chỉnh sửa 2026-09-28). *(2026-11-28, Q-472)* Khoản phạt FR-021b chỉ dùng số dư cọc làm căn cứ tính số tiền, không khấu trừ cọc.
- Người thân không gửi yêu cầu mua hộ qua cổng (FR-023): gia đình yêu cầu trực tiếp, Hành chính lập đề nghị; cổng chỉ nhận yêu cầu đồng ý (Q-341; sửa câu 2026-10-11).
- Làm tròn nửa lên (FR-013) là cách làm tròn thông dụng cho tiền đồng; tài liệu nguồn không quy định.
- Không đề xuất tham số mới. Chu kỳ nhắc bảng bổ sung dùng lại CFG-M02-09.
- **(Bổ sung, 2026-10-06, Q-306, Q-307)** Lập hàng loạt theo kết quả tra cứu do Hành chính chọn là lệnh của actor, không phải gợi ý; vì hệ thống không đối chiếu sự kiện chưa lập khoản, việc lập đủ khoản là trách nhiệm của Hành chính (bước kiểm tra) và Quản lý viện (bước duyệt).

## Điểm cần báo lại về tài liệu nguồn

**Trạng thái (2026-09-27):** theo yêu cầu của người dùng, các điểm dưới đây đã được đưa vào tài liệu nguồn và spec liên quan, trừ phần "Còn mở".

**Đã phản ánh vào tài liệu nguồn và spec liên quan**
- Điểm 1: 15.2 (bảng nguồn, danh sách không sinh chi phí), ERD miền E (NGAY_LUU_TRU, BANG_CHI_PHI, DE_NGHI_MUA_HO), mô tả thực thể 3.2, DBR-15.
- Điểm 2: sơ đồ và mục "Bảng chi phí và người chốt" ở 15.6.
- Điểm 3: 15.6, dòng UC-62, chú thích ¹⁷ của 4.4.
- Điểm 4: BR-M10-10, UC-79, dòng "Đề nghị mua hộ" của 4.4; feature 012 FR-046a, FR-067.
- Điểm 5: BR-M11-06, BANG_CHI_PHI.
- Điểm 6: BR-M11-09, DBR-17.
- Điểm 7: BR-M11-08; feature 004 FR-063, FR-066, FR-066a.
- Điểm 8: 6.4; feature 004 FR-035, User Story 9 kịch bản 6.
- Điểm 10: Q-131 → Q-141 ở mục 24.2.
- Điểm 11: CFG-M11-01 ở Phụ lục 25, 15.7.
- Điểm 12: 15.3, 19.3, 23, chú thích ¹⁶ của 4.4; feature 002 FR-022.
- Điểm 13: BR-M11-05.
- Điểm 15: feature 000 FR-026 (c), FR-031; 002 FR-022; 004 FR-034, FR-035, FR-052, FR-060a, FR-063, FR-066, FR-066a, FR-070, SC-008; 005 FR-013, FR-016; 006 FR-003, FR-033, FR-040; 012 FR-046, FR-046a, FR-052, FR-067. Mục 1.5 và 3.4, 11.4 của tài liệu nguồn cũng được sửa.
- Điểm 16: mục 23.

**Còn mở**
- Điểm 9: Q-05 và Q-08 vẫn chờ người quyết định. Các cột xuất và thời điểm xuất ở mục 23 cần kế toán của cơ sở xác nhận.
- Điểm 14: phần yêu cầu với feature 011 đã hoàn tất (2026-09-27, spec 011 FR-043); phần feature 014 chờ khi viết spec đó.

Nội dung gốc của từng điểm được giữ dưới đây để truy vết.

1. **DBR-15 và quan hệ nguồn của CHI_PHI (3.1)** chỉ liệt kê nguồn: công việc, liều thuốc, điểm danh, lượt vắng, có mặt bán trú, nhập tay. Còn thiếu:
   - các nguồn mà bảng 15.2 và các spec 006, 011, 012 đã dùng: lượt người thân ở lại, suất ăn của người ở lại, lần giao thuốc mang theo, đề nghị mua hộ, khoản điều chỉnh (trỏ khoản gốc);
   - **ngày lưu trú**: thực thể mới do feature này lập mỗi ngày (FR-005a), là nguồn của phí lưu trú cả ngày có mặt lẫn ngày vắng (lượt vắng chỉ là tham chiếu phụ);
   - buổi bán trú phát sinh ngoài lịch (FR-005b, Q-140).
   ERD miền E cần thêm NGAY_LUU_TRU, BANG_CHI_PHI, DE_NGHI_MUA_HO.
2. **Sơ đồ vòng đời 15.6** chỉ có Nháp → Hủy và Đã kiểm tra → Nháp (trả lại). Spec cần thêm:
   - Đã kiểm tra, Đã duyệt → Nháp khi bản ghi nguồn đổi trước chốt;
   - Đã duyệt → Nháp khi Quản lý viện trả lại, cả khi bảng còn Đang mở;
   - lệnh Bỏ kiểm tra của Hành chính (Đã kiểm tra → Nháp);
   - vòng đời **bảng chi phí** (Đang mở → Chờ chốt → Đã chốt), với hai loại bảng thường và bảng bổ sung (FR-002a);
   - vòng đời **kỳ chi phí của viện** (Đang mở → Chờ chốt → Đã chốt).
   Các vòng đời này chưa có trong tài liệu.
3. **UC-62** ghi actor là Quản lý viện cho "Duyệt và chốt kỳ", còn dòng "Chốt kỳ, xuất kế toán" của Permission Matrix ghi HC T, QL D. Spec đọc là: hành chính gửi chốt, Quản lý viện chốt (Assumptions). Nên ghi rõ ở 15.6 hoặc 4.4.
4. **BR-M11-07 (mua hộ)**: người đại diện "đồng ý qua cổng" vượt quyền X của người thân ở dòng "Chi phí, khoản điều chỉnh" (4.4). Chưa có use case cho mua hộ. Feature 012 chưa có luồng đồng ý đề nghị mua hộ. Đề xuất thêm UC mới (ví dụ UC-79 "Đề nghị và đồng ý mua hộ"), chú thích quyền cho người đại diện, và bổ sung vào feature 012.
5. **KY_CHI_PHI (3.2)** không gắn người cao tuổi. Theo Q-131, việc chốt diễn ra trên từng bảng chi phí, nên cần thêm thực thể "Bảng chi phí" (KY_CHI_PHI 1–n BANG_CHI_PHI 1–n CHI_PHI) vào ERD miền E. BR-M11-06 cần đổi "không thể chốt kỳ" thành "không thể chốt bảng chi phí".
6. **BR-M11-09** chỉ quy định chia giá tháng cho phí lưu trú hằng ngày. Đã chốt (Q-138) cách chia cho hợp đồng bán trú tính giá tháng theo số buổi có lịch (FR-009); cần bổ sung vào BR-M11-09. **DBR-17** yêu cầu khoản điều chỉnh "trỏ về khoản gốc", nhưng khoản bổ sung phát sinh muộn không có khoản gốc.
7. **Khoản phát sinh sau khi kỳ cuối đã chốt** (ví dụ liều thuốc sáng ngày kết thúc, trước lệnh Kết thúc lưu trú): feature 004 FR-066 chưa nêu các khoản này có làm điều kiện "chi phí đã chốt" về Chưa đạt không. Đã chốt (Q-134): không làm về Chưa đạt; các khoản vào bảng bổ sung có nhắc (FR-029). Cần đồng bộ feature 004 FR-066 và bổ sung BR-M11-08.
8. **Phiên bản đơn giá có hiệu lực lùi** (đã chốt, Q-135): được phép, chỉ cho khoảng chưa có phiên bản nào (FR-012). Cần bổ sung vào 6.4 và feature 004 FR-034 (mục E, User Story 9 về phiên bản đơn giá).
9. **Q-05** (định dạng xuất cho kế toán) và **Q-08** (bảng chính sách phí khi vắng) vẫn mở ở mục 24.1. Spec dùng mặc định đề xuất. **(Cập nhật, 2026-10-01)** Q-05 và Q-08 đã chốt theo mặc định và chuyển sang 24.2; cần Kế toán đối chiếu khi triển khai (24.4). Spec không đổi. Các cột xuất ở FR-039 thêm "ngày phát sinh", "đơn vị", "thuộc gói", "loại điều chỉnh" so với mục 23.
10. Đề xuất ghi vào mục 24.2 ba quyết định đã chốt ngày 2026-09-26: **Q-131** (chốt theo bảng chi phí từng người; kỳ của viện chốt khi mọi bảng chốt), **Q-132** (kỳ luôn là tháng dương lịch; CFG-M11-01 là hạn chốt), **Q-133** (tên thuốc trên khoản chi phí chỉ hiện với người có quyền xem thuốc; hành chính, người thân không có quyền sức khỏe và file kế toán thấy mã vật phẩm). Ngày 2026-09-27 chốt thêm: **Q-134** (khoản sau kỳ cuối đã chốt không chặn Kết thúc lưu trú), **Q-135** (phiên bản đơn giá hiệu lực lùi cho khoảng trống), **Q-136** (thành phần chi phí tạm tính), **Q-137** (mua hộ vượt số đã đồng ý), **Q-138** (chia giá tháng bán trú theo buổi có lịch), **Q-139** (thuốc mua hộ là nguồn gia đình gửi, không tính theo liều), **Q-140** (bán trú: buổi phát sinh ngoài lịch, ngày khu nghỉ), **Q-141** (tính phí ngày qua đời).
11. **CFG-M11-01 (Phụ lục 25)**: cần đổi mô tả thành "Hạn chốt bảng chi phí của kỳ vừa kết thúc" và làm rõ giá trị mặc định \[Ngày cuối tháng\] là ngày cuối của tháng liền sau kỳ (FR-001). Câu "ngày chốt kỳ là tham số cấu hình" ở 15.7 cần sửa theo.
12. **Mục 23 và 19.3**: cột "mô tả" trong file kế toán là mã vật phẩm với khoản thuốc (Q-133). Nên thêm vào 19.3 rằng giới hạn "hành chính không xem thuốc" áp cả cho khoản chi phí thuốc, và bổ sung chú thích cho dòng "Chi phí, khoản điều chỉnh" của 4.4 với cột NT.
13. **BR-M11-05** viết "hệ thống tạo khoản Điều chỉnh chờ duyệt", còn spec cho khoản bắt đầu ở Nháp theo câu "đi lại vòng đời này" ở 15.6 (FR-027). Nên sửa BR-M11-05 thành "tạo khoản Điều chỉnh ở trạng thái Nháp" cho khớp.
14. **Yêu cầu đối với feature chưa viết**, cần đưa vào khi làm các spec đó:
    - **011**: ghi suất ăn của người thân ở lại có đăng ký ăn làm bản ghi nguồn chi phí (người cao tuổi được gắn, ngày bữa, hủy suất). Cung cấp đơn giá suất ăn ngoài hợp đồng qua danh mục của feature 004. — *đã đưa vào spec 011 ngày 2026-09-27 (feature 011 FR-043, bảng giao tiếp).*
    - **014**: cung cấp lượt điểm danh có mặt ở buổi hoạt động có thu phí, và sự kiện hủy điểm danh hoặc hủy buổi. Đánh dấu hoạt động "có thu phí", kèm dịch vụ tương ứng trong danh mục.
15. **Cần đồng bộ ở feature đã viết**:
    - **004**:
      - FR-066, FR-066a: điều kiện (a) lấy theo FR-034a của spec này (kỳ cuối Đã chốt và không còn khoản mang dấu "ảnh hưởng kết thúc lưu trú" chưa chốt); khoản thường sau kỳ cuối không làm điều kiện về Chưa đạt (Q-134).
      - FR-034 và User Story 9: cho phép phiên bản đơn giá hiệu lực lùi (Q-135).
      - FR-052: cung cấp đủ dữ liệu cho mọi ngày lưu trú, không chỉ ngày vắng (FR-005a).
      - FR-070: diễn đạt lại "dừng sinh chi phí" cho khớp cách tính ngày qua đời (Q-141).
      - Cho khai báo ngày khu bán trú nghỉ (Q-140); mục E: có phiên bản đơn giá "buổi bán trú" dùng cho buổi phát sinh ngoài lịch.
    - **012**:
      - Luồng đồng ý đề nghị mua hộ trên cổng (FR-023, FR-023a).
      - Che tên thuốc trên bảng chi phí khi người thân không có quyền xem sức khỏe (Q-133).
      - Thành phần chi phí tạm tính trong bản tin (Q-136).
      - Thông báo phần mua hộ vượt số đã đồng ý (Q-137).
    - **000**: FR-026 (c) đang lấy "chi phí đã chốt" làm ví dụ cho đính chính qua yêu cầu phê duyệt "Đính chính". Theo 15.6 ("sai sót tạo khoản điều chỉnh") và DBR-17, khoản chi phí đã chốt chỉ sửa bằng khoản điều chỉnh (UC-63: Hành chính lập, Quản lý viện duyệt), không có bản đính chính (bảng trạng thái khoản, mục D). Cần bỏ "chi phí đã chốt" khỏi ví dụ của FR-026 (c) và ghi chi phí là ngoại lệ theo FR-030. Có thể thêm đề nghị mua hộ vào danh sách đối tượng tự có vòng đời riêng, không dùng FR-031.
    - **003**: FR-030 không cần sửa. Spec này đã nêu hệ thống tự tạo khoản điều chỉnh chênh lệch từ ngày chuyển giường (Edge Cases, FR-027).
    - **002**: giới hạn trường của Hành chính (FR-022 của feature 002) áp cả cho tên thuốc trên khoản chi phí, lịch sử tính lại và thông báo chi phí (Q-133).
    - **006**:
      - FR-003 và FR-033: đơn giá thuốc nguồn viện nằm trong danh mục vật phẩm có phiên bản đơn giá.
      - Mục 11.4 / tiếp nhận thuốc gia đình gửi: thuốc mua hộ được tiếp nhận với nguồn "gia đình gửi", có tham chiếu đề nghị mua hộ (Q-139).
    - **005**: điểm danh đến bán trú vào ngày không có lịch phải được phép và gửi sự kiện cho feature này; buổi trùng ngày khu nghỉ không chuyển Vắng không báo (Q-140).
16. **Mục 23 (tích hợp kế toán)** ghi "file tải về sau khi chốt kỳ". Spec cho xuất từng bảng đã chốt trước khi cả kỳ của viện Đã chốt, và có phạm vi "chỉ bảng chưa từng xuất" (FR-039, FR-041, Q-131). Cần sửa mục 23 thành "sau khi bảng chi phí được chốt", kèm yêu cầu dòng tổng kiểm soát. Việc này cần kế toán của cơ sở xác nhận cùng Q-05.

**(2026-09-28, góp ý nghiệp vụ Q-207 → Q-222) Tài liệu nguồn đã thay đổi, spec cần rà lại.** *(2026-09-29: mọi điểm dưới đây đã xử lý, xem nhãn "Đã xử lý" từng điểm.)* Các điểm dưới đây đã có trong `docs/business/nghiep-vu.md` và `docs/business/luong-nghiep-vu.md`; spec **chưa** được sửa theo, và cần chạy `/speckit-clarify` hoặc cập nhật FR tương ứng.

1. **[Đã xử lý 2026-09-28: FR-039, FR-041, FR-043, User Story 7]** **Xuất file kế toán chuyển sang Kế toán (Q-212; UC-64, 15.6, Phụ lục 27 ²⁸).** Mọi chỗ "hành chính xuất kỳ" (User Story xuất dữ liệu, FR-039 → FR-041, bảng quyền "Chốt kỳ, xuất kế toán") đổi người thực hiện thành Kế toán. Hành chính vẫn kiểm tra và gửi chốt.
2. **[Đã xử lý 2026-09-28: bảng giao tiếp "Gửi 017", FR-042, FR-038a]** **Chốt bảng tự trừ số dư (Q-211; BR-M11-11, DBR-30).** Khi bảng (thường hoặc bổ sung) Đã chốt, hệ thống tạo đúng một giao dịch "thanh toán bảng chi phí". Đây là sự kiện feature này phải phát ra cho chức năng số dư (spec 017).
3. **[Đã xử lý 2026-09-28: bảng giao tiếp "Nhận 017"]** **Mua hộ khi số dư không đủ (Q-219; BR-M11-15).** Đề nghị mua hộ mang dấu "số dư không đủ"; không chặn.
4. **[Đã xử lý 2026-09-28: Phạm vi, FR-042; spec riêng là 017]** **Phạm vi 1.2, 15.1 đã đổi.** Hệ thống nay quản lý số dư, thu chi, đối soát chuyển khoản của từng người cao tuổi (15.9). Đề xuất viết spec riêng cho 15.9 (BF-16), không gộp vào spec này.

**(2026-09-30)** 17. **Rà soát vận hành (B9.4)** – mua hộ vượt số đã đồng ý quá CFG-M11-06 phải xin đồng ý bổ sung trước khi ghi đã mua, trừ thuốc, vật tư y tế mua gấp (Q-251, sửa Q-137). *(Đã xử lý 2026-09-30: BR-M11-07, Phụ lục 25 CFG-M11-06, Q-251 ở 24.2, BF-09; bảng trạng thái đề nghị mua hộ, FR-024, User Story 6 kịch bản 9.)*

**(2026-10-01)** 18. **Checklist cross-feature CHK093** – CFG-M11-06 tính trên số được đồng ý gần nhất; không giới hạn số lần xin đồng ý bổ sung (Q-259, làm rõ Q-251). *(Đã xử lý 2026-10-01: BR-M11-07, Q-259 ở 24.2; FR-024.)*

**(2026-10-01)** 19. **Checklist cross-feature CHK091, CHK092** – căn cứ của ngoại lệ mua gấp; vòng đời lần đồng ý bổ sung và lệnh rút yêu cầu bổ sung (Q-269, làm rõ Q-251). *(Đã xử lý 2026-10-01: BR-M11-07, Q-269 ở 24.2; FR-024, bảng trạng thái đề nghị mua hộ.)*

**(2026-10-05) Thay đổi do chủ dự án chốt Q-280 → Q-286.** *(Đã xử lý 2026-10-06: spec đã sửa theo các quyết định dưới đây, xem mục "Cập nhật 2026-10-06" ở Clarifications)*

- **Q-284** – kho, tài sản do bộ phận tự quản lý qua Phụ trách bộ phận (13.1a); Quản lý viện chỉ duyệt chi phí qua yêu cầu mua sắm và duyệt thanh lý; bộ phận tự mua, Kế toán đối chiếu chứng từ (15.10, BR-M11-17 → 20, CFG-M11-07 → 09, UC-94, UC-95, DBR-36, BF-18). Ảnh hưởng: FR-015 (phân biệt đề nghị mua hộ với yêu cầu mua sắm của bộ phận; yêu cầu mua sắm không sinh chi phí cho người cao tuổi).
- **Q-286** – bán trú không qua đêm; người cần ở lại qua đêm phải thuê giường bằng nội trú ngắn ngày; giá bán trú theo dịch vụ đăng ký (3.3). Ảnh hưởng: phí bán trú theo dịch vụ đăng ký; buổi phát sinh không qua đêm.

**(2026-10-06) Thay đổi do chủ dự án chốt Q-292 → Q-299 (rà soát tài liệu nguồn).** *(Đã xử lý 2026-10-06: spec đã viết lại, xem mục "Cập nhật 2026-10-06, lượt 2" ở Clarifications.)*

- **Q-297** – danh mục dịch vụ có dịch vụ "chăm sóc" riêng cho từng mức chăm sóc; hợp đồng đăng ký dịch vụ ứng với mức hiện hành; phụ lục đổi mức thì đổi luôn dịch vụ chăm sóc; nhu cầu chăm sóc không có giá (6.4, BR-M02-04, BF-08 bước 4). Ảnh hưởng: đơn giá phí chăm sóc lấy theo dịch vụ chăm sóc của mức hiện hành (15.2).

**(2026-10-06) Thay đổi do chủ dự án chốt Q-306 (hệ thống không tự sinh dữ liệu, công việc).** *(Đã xử lý 2026-10-06: spec đã viết lại, xem mục "Cập nhật 2026-10-06, lượt 4" ở Clarifications.)*

- **Q-306** – Chi phí do Hành chính lập theo kỳ: hệ thống tính danh sách sự kiện tính phí (bảng 15.2) kèm đơn giá gợi ý; Hành chính chọn rồi lập khoản hoặc đánh dấu "không tính" kèm lý do (15.1 → 15.4, BR-M11-01). Bảng không chốt được khi còn sự kiện chưa lập khoản mà chưa đánh dấu (BR-M11-06). Khoản điều chỉnh sau chốt do Hành chính lập (BR-M11-05). Thay "dừng sinh", "sinh bù" bằng sự kiện ra hoặc vào danh sách gợi ý (BR-M11-08, 6.8). Nguồn khoản: theo sự kiện / nhập tay / điều chỉnh / mua hộ (15.3). Nguyên tắc chung: mọi bản ghi do actor lập bằng lệnh; hệ thống chỉ gợi ý từ dữ liệu đã có, tự chuyển trạng thái theo thời gian, cảnh báo, leo thang, nhắc, kiểm tra và thực hiện tác động kèm theo lệnh (1.3, 24.2). FR cần rà (dò theo từ khóa, chưa đối chiếu từng FR): FR-005, FR-006, FR-011, FR-012, FR-013, FR-016, FR-027, FR-034, FR-035, FR-036.

**(2026-10-06) Thay đổi do chủ dự án chốt Q-307 (bỏ gợi ý, đề xuất, yêu cầu và sự cố do hệ thống tự tạo).** *(Đã xử lý 2026-10-06: spec đã viết lại, xem mục "Cập nhật 2026-10-06, lượt 4" ở Clarifications.)*

- **Q-307** – Hành chính tự lập từng khoản, mỗi khoản tham chiếu một sự kiện tính phí; bỏ danh sách sự kiện gợi ý, đánh dấu "không tính" và điều kiện chặn chốt bảng khi còn sự kiện chưa lập khoản (15.1 → 15.3, BR-M11-01, 06, 08). Khoản điều chỉnh sau chốt: hệ thống chỉ báo, không gợi ý số chênh lệch (BR-M11-05). Giữ: cảnh báo do hệ thống tạo và leo thang, nhắc, thông báo; bản ghi kèm lệnh của actor; số liệu tính để hiển thị (24.2).

**(2026-10-10) Plan 010, điểm báo lại 1 → 4.** *(Đã xử lý 2026-10-10: Q-333, Q-311; sửa bảng trạng thái kỳ, bảng FR-044, thứ tự kịch bản User Story 5. BR-M11-05 ở tài liệu nguồn đã viết theo Q-307 (hệ thống báo Hành chính); điểm báo lại 13 giữ làm lịch sử.)*

**(2026-10-11) Đối chiếu tài liệu gốc DOCX và rà soát bổ sung (báo cáo audit 2026-10-11, không lưu trong kho mã).** *(Đã xử lý 2026-10-11: Q-337 → Q-345; sửa FR-013, Assumptions; xem mục "Cập nhật 2026-10-11" ở Clarifications.)*

**(2026-10-18) Đồng bộ feature 009 FR-001a (đối tượng thông tin).** *(Đã xử lý 2026-10-18: Clarifications "Cập nhật 2026-10-18", FR-044.)* Còn báo lại: plan, contracts, tasks chưa cập nhật. *(Đã xử lý 2026-10-18: plan, research, tasks đã khai.)*

**(2026-10-22) Đồng bộ Q-378, Q-380, Q-385.** *(Đã xử lý 2026-10-22: Clarifications "Cập nhật 2026-10-22", dòng Ngoài phạm vi về feature 017, FR-042, bảng giao tiếp.)* Còn báo lại: contracts, tasks chưa cập nhật dòng giao tiếp mới với 017.
