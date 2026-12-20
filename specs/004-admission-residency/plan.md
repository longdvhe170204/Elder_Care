# Implementation Plan: Tiếp nhận và lưu trú

> **Sửa 2026-10-29 (Q-394, Q-395):** danh sách chờ không có điểm ưu tiên (dấu Ưu tiên kèm lý do); phí khi vắng không có bảng hệ số, ghi đè theo hợp đồng, ngưỡng và quyết định giữ giường (nội trú tính như ngày lưu trú, báo Quản lý viện khi vắng tới CFG-M02-05 ngày, lệnh Giải phóng giường). Các mục về `TinhDiemUuTien`, `lich_su_diem`, `TraChinhSachVang`, `ngay_vang`, `quyet_dinh_giu_giuong` trong tài liệu này không còn hiệu lực; xem spec 004 mục Cập nhật 2026-10-29.

**Branch**: `004-admission-residency` | **Date**: 2026-10-07, cập nhật 2026-10-18 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/004-admission-residency/spec.md`

## Summary

Feature 004 là module M02 (mục 6). Nó cung cấp:
1. Lượt đăng ký tiếp nhận, tiến trình và danh sách điều kiện tiếp nhận (mục A; UC-09, UC-08 phần điều kiện); từ 2026-10-11 có sáu điều kiện, thêm (f) DBR-02 (Q-343).
2. Danh sách chờ có điểm ưu tiên tự tính. Khi giường về Trống, Hành chính được báo và tự chọn hồ sơ; hệ thống giữ chỗ tạm cho hồ sơ được liên hệ (mục B; UC-10).
3. Hợp đồng: khóa khi Hiệu lực, không chồng thời gian, duyệt điều khoản khác chuẩn, quá hạn hợp đồng; khoản cần đặt cọc lấy trạng thái từ 017 (mục C, D; UC-11, UC-12).
4. Danh mục dịch vụ và phiên bản đơn giá (mục E).
5. Yêu cầu thay đổi lưu trú thành phụ lục có ngày hiệu lực (mục F; UC-13, UC-14). Từ 2026-10-11 Hành chính duyệt được thay đổi nhỏ (FR-043, Q-338) qua `gioiHanVaiTroDuyet` bổ sung vào SPI của 000 (research T-06).
6. Lượt vắng, bảng chính sách phí khi vắng, quyết định giữ giường; báo vắng và ngày nghỉ bán trú (mục G; UC-15, UC-16).
7. Kết thúc lưu trú với danh sách điều kiện, bàn giao, ngoại lệ (mục H; UC-17).
8. Ghi nhận qua đời và danh sách việc sau qua đời (mục I; UC-18).
9. Dữ liệu ngày lưu trú cho 010 tính phí (mục J), và việc hằng ngày có chạy bù (mục K).

Hướng kỹ thuật:
- Nội dung hợp đồng lưu thành phiên bản chỉ thêm: phiên bản 0 lúc ký, mỗi phụ lục thêm một phiên bản. "Nội dung tại ngày D" là một truy vấn có chỉ mục (research T-04).
- Ràng buộc đưa xuống MySQL:
  - khóa dòng `luu_tru_nct` cùng trigger chống chồng hợp đồng, chống chồng phiên bản đơn giá; *(R-15: `luu_tru_nct` → `trang_thai_nct`)*
  - trigger khóa nội dung hợp đồng ngoài Nháp;
  - cột sinh `UNIQUE` cho "một bản ghi mở mỗi người" (data-model mục 12).
- Mọi tác động lên trạng thái người cao tuổi đi qua SPI `ThamGiaChuyenTrangThai` của 001; bean của 004 chạy đầu tiên. Lệnh danh sách chờ dẫn tới Hủy tiếp nhận cũng đi qua 001, nên chỉ có một thứ tự khóa (T-03).
- Yêu cầu thay đổi lưu trú dùng vòng đời của 000:
  - phụ lục tạo và giường giữ trong transaction duyệt;
  - áp dụng bằng job của 000 vào ngày hiệu lực (T-06).
- Điều kiện kết thúc (a) → (d), (h) đọc lại qua `xemDieuKien` của 001, nên 004 không phụ thuộc năm module sở hữu (T-09).
- Module thấp hơn khai báo SPI để không có vòng phụ thuộc. Giao diện 001, 002 cần từ 004 chuyển thành SPI ở gói của 001, 002 (T-02).

Plan tuân theo FR-010a của 000 (Q-306, Q-307):
- 004 không tự lập yêu cầu, chi phí hay hồ sơ;
- không đề xuất hồ sơ chờ, không tạo yêu cầu quyết định giữ giường;
- job hằng ngày chỉ tính điểm, tính ngày vắng, đặt dấu theo thời gian, nhắc, báo;
- tạo bảng kỳ cuối nháp ở 010 là tác động kèm lệnh lập hồ sơ kết thúc (FR-066).

### Cập nhật 2026-10-18 (spec mục "Cập nhật 2026-10-18" và "Cập nhật 2026-10-18, lượt 2": Q-356, 009 FR-001a)

- **Ý kiến của người cao tuổi về việc vào ở** (FR-001, Q-356): bảng con `y_kien_vao_o` của lượt đăng ký (nhóm 2, nội dung bất biến, thay thế bằng bản mới) có nguồn theo mẫu 001 (`NguonYKienApi`); lệnh `POST /luot-dang-ky/{id}/y-kien-vao-o` của Hành chính (research T-09a, data-model mục 3). *(R-15: `y_kien_vao_o` → `ho_so_tiep_nhan`)*
- **Hoàn tất tiếp nhận** (FR-004a): ý kiến không là điều kiện. Danh sách điều kiện trả `yKienVaoO` hiện hành kèm nguồn; bean `ThamGiaM02` trả `canhBao` `CHUA_GHI_Y_KIEN_VAO_O` khi chưa có ý kiến và `NCT_KHONG_DONG_Y_VAO_O` khi ý kiến hiện hành là "Không đồng ý"; lý do của lệnh đã bắt buộc theo 001 FR-046 và lưu ở lịch sử trạng thái của 001 (plan 001, điểm báo lại 12). Tác động của lệnh ghi lại ý kiến hiện hành lúc tiếp nhận lên lượt đăng ký.
- **Đối tượng thông tin** (FR-078, 009 FR-001a): 004 không tự gửi thông báo nào tới người thân; thông báo qua đời do 001 phát (mã Q-354 `QUA_DOI`); dấu `viecSauQuaDoi` cho module khác giữ nguyên (research T-12).
- Không thêm thư viện, vai trò, trạng thái. Điểm báo lại 9 bên dưới.

### Cập nhật 2026-10-22 (spec mục "Cập nhật 2026-10-22": Q-379, Q-380, Q-385)

- **Điều kiện (h) tách hai ý** (FR-063 (h), FR-064, 017 FR-022): bean của 017 trả hai mã cho `KET_THUC_LUU_TRU`: `KT_H_QUYET_TOAN` (ba ý về tiền: kỳ cuối đã chốt và trừ, cọc 0, số dư 0; `coTheMien = true`) và `KT_H_XAC_NHAN_QUYET_TOAN` (không còn giao dịch Chờ duyệt, Kế toán đã xác nhận quyết toán và số liệu chưa đổi sau đó; `coTheMien = false`; theo BR-M11-22, chủ dự án chọn 2026-10-22, xem plan 017 điểm báo lại). Màn điều kiện vẫn hiện một dòng (h): Chưa đạt khi còn một trong hai mã; "Đạt (ngoại lệ)" khi chỉ `KT_H_QUYET_TOAN` được miễn; yêu cầu ngoại lệ (h) chỉ nhận `KT_H_QUYET_TOAN` (research T-09, module-interfaces mục 2.1).
- **Cho 017** (017 FR-022, FR-034, bảng giao tiếp "Nhận 004"): API đọc mới `HoSoKetThucDocApi` (hồ sơ kết thúc Đang chuẩn bị, thông tin cho bảng quyết toán, ngoại lệ (h) đã duyệt) và sự kiện `NgoaiLeKetThucDaDuyet` (module-interfaces mục 1.5b, 1.8).
- **Cổng người thân** (FR-068): `DieuKienTiepNhanApi.dieuKienKetThuc` giữ nguyên; bảng quyết toán do 012 lấy từ 017 (017 FR-038), 004 không lưu file quyết toán.
- **Sửa sai tiền cọc** (Q-385): không còn giao dịch đảo, số phiếu thu; 017 báo trạng thái đặt cọc mới sau điều chỉnh có duyệt, 004 xử lý như mọi lần đổi trạng thái (FR-032 giữ nguyên).
- **Q-380 (sửa theo Q-385)**: không có thời hạn báo trước, không thêm tham số; phí chấm dứt sớm là khoản nhập tay của 010. 004 không đổi.
- **Q-387** *(bỏ theo Q-522, 2026-12-11: xóa lệnh, `EndingExceptionHandler`, sự kiện `EndingExceptionApproved`; bảng `ngoai_le_dieu_kien` và đường đọc ngoại lệ giữ cho bản ghi cũ)* (FR-071a, chốt 2026-10-22 sau plan): ngoại lệ cho mục quyết toán của danh sách việc sau qua đời dùng cùng loại yêu cầu `M02.NGOAI_LE_KET_THUC` với mã `KT_H_QUYET_TOAN`; `ngoai_le_dieu_kien` thêm `nct_id`, `ho_so_ket_thuc_id` được rỗng khi căn cứ là danh sách việc sau qua đời; endpoint mới `POST /nguoi-cao-tuoi/{nctId}/viec-sau-qua-doi/yeu-cau-ngoai-le-quyet-toan` (Hành chính, Kế toán); `HoSoKetThucDocApi.coNgoaiLeQuyetToanDaDuyet` trả cả hai căn cứ; `NgoaiLeKetThucDaDuyet` mang `hoSoKetThucId` rỗng khi qua đời (research T-13). *(R-15: `ngoai_le_dieu_kien` → `su_kien_chung`)*
- Không thêm bảng, thư viện, vai trò, trạng thái.

## Technical Context

**Language/Version**: Java 25; JavaScript (JSX); Dart 3.x với Flutter stable 3.x (000 R-01).

**Primary Dependencies**: Như 000 → 003: Spring Boot 4.1.x, Spring Modulith 2.x, Flyway (bản do Spring Boot quản lý), springdoc-openapi 3.x, ShedLock, Spring Security 7. Web: React 19, TanStack Query. App: Flutter. Không thêm thư viện mới.

**Storage**: MySQL 8.0. Bảng ở [data-model.md](data-model.md). Tiền `DECIMAL(15,0)` VND. Bản scan, bằng chứng qua `common.tep` (001 H-13).

**Testing**:
- Như 000 R-14.
- Test đơn vị dạng bảng cho bốn hàm thuần: điểm ưu tiên, tra chính sách vắng, điều khoản khác chuẩn, nội dung tại ngày.
- Test tích hợp MySQL cho trigger, cột sinh.
- Test đồng thời cho DBR-06, FR-046 và "Đã liên hệ".
- Đồng hồ giả lập cho mọi CFG-M02, gồm chạy bù.
- Bản giả cho SPI của 005, 010, 012, 017 và bean điều kiện của 006, 007, 010, 013, 017 (research T-16).

**Target Platform**: Như 000.
- Web: mọi màn của 004.
- App nhân viên: Cho tạm vắng, Gia hạn dự kiến, Ghi nhận trở về cho Trưởng tầng; xem lượt vắng cho Điều dưỡng.
- App người thân: tiến trình tiếp nhận, hợp đồng và phụ lục (người đại diện), lượt vắng, tiến trình kết thúc, gửi yêu cầu thay đổi ở Nháp.
- Lệnh của 004 chỉ chạy trực tuyến (ngoài phạm vi 8.6).

**Project Type**: Web service (REST `/api/v1`), một web client và một mobile client chung (Q-346).

**Performance Goals**:
- Lệnh nằm trong 2 giây của NFR-02: mỗi lệnh khóa 1–3 dòng, vài truy vấn có chỉ mục.
- Danh sách hồ sơ phù hợp với một giường: lọc vài chục hồ sơ chờ trong bộ nhớ sau một truy vấn. Thông báo giường Trống đi qua outbox ngay sau commit của 003, dưới chỉ tiêu 5 phút của SC-003.
- Job hằng ngày cho 300 người, khoảng 30 lượt vắng: dưới 1 phút, trong NFR-04.

**Constraints**:
- Không có thao tác sửa trạng thái; mỗi lệnh một endpoint (constitution XI).
- Hợp đồng Hiệu lực, phụ lục, phiên bản nội dung, bản ghi nhóm 3 không bị `UPDATE`, `DELETE` (constitution XII).
- Nhật ký trong transaction (000 FR-047).
- CFG đọc lúc chạy (constitution XIII).
- Không tự sinh bản ghi nghiệp vụ (000 FR-010a).

**Scale/Scope**:
- 300 người cao tuổi, khoảng 100 hồ sơ chờ, khoảng 600 hợp đồng mỗi năm.
- 9 thực thể có vòng đời; 4 loại yêu cầu phê duyệt.
- 1 job hằng ngày với 5 việc.
- 52 đường dẫn REST (contracts/api-004.yaml).
- 6 SPI 004 khai báo; 6 SPI 004 cài cho module thấp hơn.

Không còn mục NEEDS CLARIFICATION. Các lựa chọn kỹ thuật đã chốt ở [research.md](research.md). Các điểm về tài liệu nguồn ghi ở "Điểm cần báo lại"; chúng không chặn thiết kế.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Nguyên tắc | Đánh giá | Bằng chứng |
| --- | --- | --- |
| I. Nguồn gốc, truy vết | Đạt | Mỗi quyết định dẫn FR, BR, DBR. Data-model mục 15 là bảng truy vết DBR-02, 06, 07, 08, 23, 25 và BR-M02-01 → 10, 15 → 22 |
| II. Spec không nêu công nghệ | Đạt | Spec không đổi; công nghệ chỉ ở plan, research |
| III. Không mặc định CRUD | Đạt | Dịch vụ theo mẫu nhóm 1, đơn giá theo phiên bản. Hợp đồng chỉ sửa ở Nháp. Mọi đối tượng nhóm 2 khác chỉ có lệnh. Phiên bản nội dung, lịch sử điểm, quyết định giữ giường, bàn giao, qua đời chỉ thêm và đính chính |
| IV. Trạng thái kiểm tra được | Đạt | Bảng chuyển ở data-model mục 3 → 10 khớp các bảng trạng thái của spec. Mỗi kịch bản có test (quickstart mục 4) |
| V. Không cố định giá trị | Đạt | CFG-M01-02, M02-02 → 10, M03-02 đọc từ `ThamSoApi`. Hệ số mặc định 0% khi giải phóng là giá trị điền sẵn trên quyết định (FR-055). Giờ chạy job 00:15 là thông số kỹ thuật (Complexity Tracking) |
| VI. Vai trò, quyền | Đạt | Khóa quyền theo dòng Phụ lục 27 (T-14); chú thích ², ⁶, ⁷, ⁸, ²⁶ được cài. Không thêm vai trò. Quyền Kế toán lập ngoại lệ (h) chỉ có ở spec, báo lại ở điểm 6 |
| VII. Điểm chưa rõ | Đạt | Không tự đoán nghiệp vụ. BR-M02-20 lệch FR-012: plan theo FR-012, báo lại ở điểm 1. Lệnh "đăng ký lịch đến" chưa rõ: plan chọn cách hẹp, báo lại ở điểm 4 |
| VIII. Tiêu chí thành công | Đạt | SC-001 → SC-012 có cách đo ở quickstart mục 5 |
| IX. Phạm vi giai đoạn | Đạt | Chỉ tài liệu thiết kế; không mã, không `src/`, không cấu hình build, không SQL; không đổi nghiệp vụ. Hợp đồng 000, 001, 002, 003 được bổ sung giao diện, không đổi hành vi đã thiết kế |
| X. Kiến trúc | Đạt | Một khối; gói `admission`; module khác chỉ dùng `admission.api`. Không có vòng phụ thuộc (T-02). REST `/api/v1`; MySQL; hai client (Q-346). NFR ở bảng bên dưới |
| XI. Nghiệp vụ ở backend | Đạt | Điều kiện, bảng chuyển, quyền, giới hạn trường ở backend. Mỗi lệnh có `POST …/{id}/<lenh>` riêng; lệnh trạng thái người cao tuổi dùng endpoint của 001 với `chiTiet` do 004 kiểm |
| XII. Dữ liệu | Đạt | DBR-06 có khóa và trigger; DBR-07 có `UNIQUE NOT NULL`; DBR-08 có khóa và trigger; nhóm 3 theo mẫu của 000; nhật ký trong transaction; thời gian theo `Clock` |
| XIII. Tham số | Đạt | Như V. Bảng CFG-M02-05, CFG-M02-08 đọc giá trị hiện hành tại lúc tính (FR-052, FR-077) |
| XIV. Ngoại tuyến, thông báo | Đạt | Lệnh của 004 chỉ trực tuyến. Mọi thông báo là sự kiện tới 009, có mức (T-12) |
| XV. Truy vết, kiểm thử | Đạt | Tên test theo BR, FR. Mỗi BR của 004 có test (data-model mục 15). Không có BR nào của 004 thực hiện ở client |

**Kiểm lại sau Phase 1 (2026-10-22)**: Đạt. Q-379, Q-385 chỉ thêm một mã điều kiện không miễn được do 017 trả, một API đọc và một sự kiện cho 017; không thêm bảng, trạng thái, vai trò. Điểm báo lại 10.

**Kiểm lại sau Phase 1**: Đạt. Thiết kế không thêm vai trò, trạng thái hay quy tắc nghiệp vụ ngoài spec. Có năm bổ sung kỹ thuật, giải thích ở Complexity Tracking:
1. Bảng `luu_tru_nct` làm đích khóa theo người. *(R-15: `luu_tru_nct` → `trang_thai_nct`)*
2. Phiên bản nội dung hợp đồng, cùng cột sao `ngay_ket_thuc_hien_hanh`.
3. Bảng kết quả tính `ngay_vang`, `muc_viec_sau_qua_doi`. *(R-15: `muc_viec_sau_qua_doi` → `trang_thai_nct`)*
4. Lệnh chuyển trạng thái không dùng `If-Match`.
5. Các giao diện bổ sung vào hợp đồng 000, 001, 002, 003.

### Đáp ứng yêu cầu phi chức năng (constitution X)

| NFR | 004 chịu ảnh hưởng | Cách đáp ứng |
| --- | --- | --- |
| NFR-01 Quy mô | Có | Vài trăm người, vài trăm hợp đồng, khoảng 100 hồ sơ chờ; chỉ mục ở data-model |
| NFR-02 Hiệu năng | Có | Lệnh khóa ít dòng; nội dung tại ngày là một truy vấn; danh sách điều kiện gộp từ API có chỉ mục |
| NFR-03 Thông báo khẩn cấp | Gián tiếp | Thông báo qua đời Khẩn cấp do 001, 009 gửi từ sự kiện của lệnh (Q-97); 004 không chặn đường đó |
| NFR-04 Tác vụ định kỳ | Có | `lan_chay_theo_ngay` bảo đảm mỗi việc mỗi ngày một lần; nhắc gộp; khóa sự kiện (T-11) *(R-15: `lan_chay_theo_ngay` → `moc_da_nhac`)* |
| NFR-05 Khả dụng | Có | Chạy bù từng ngày khi khởi động lại (FR-077) |
| NFR-06 Sao lưu | Gián tiếp | Dữ liệu ở MySQL; tệp theo 001 H-13 |
| NFR-07 Lưu trữ | Có | `LuuTruProvider` theo hồ sơ cho mọi bảng gắn người cao tuổi (data-model mục 14) |
| NFR-08 Bảo mật | Có | Trường tài chính `TAI_CHINH`; nguyên nhân tử vong `SUC_KHOE`; danh sách chờ chỉ Hành chính, Quản lý viện |
| NFR-09 Thời gian | Có | `Clock`; ngày vắng, ngày tính phí theo ngày dương lịch Asia/Ho_Chi_Minh (FR-058) |
| NFR-10 Thiết bị | Có | Web đủ chức năng; app nhân viên cho tạm vắng, trở về; app người thân xem và gửi yêu cầu |
| NFR-11 Ngôn ngữ | Có | Tiền VND, ngày dd/MM/yyyy ở client; thông báo từ chối liệt kê điều kiện kèm mã |
| NFR-12 Cấu hình | Có | Bảng chính sách vắng, bảng điểm, các hạn nhắc đổi qua tham số |
| NFR-13 Kiểm thử | Có | Đồng hồ giả lập; bản giả bật tắt được |

## Project Structure

### Documentation (this feature)

```text
specs/004-admission-residency/
├── plan.md                      # File này
├── research.md                  # Phase 0: T-01 → T-16
├── data-model.md                # Phase 1: bảng, bảng chuyển, bảo đảm ở cơ sở dữ liệu, truy vết
├── quickstart.md                # Phase 1: kịch bản kiểm chứng, truy vết kịch bản → test
├── contracts/
│   ├── api-004.yaml             # OpenAPI 3.1: đăng ký, danh sách chờ, hợp đồng, dịch vụ, thay đổi, vắng, kết thúc, qua đời
│   └── module-interfaces.md     # Giao diện Java: 004 cung cấp / 004 cần; chiTiet của lệnh trạng thái; mã điều kiện kết thúc
└── tasks.md                     # Phase 2 (/speckit-tasks)
```

### Source Code (repository root)

Cấu trúc dự kiến cho giai đoạn triển khai. Giai đoạn thiết kế không tạo các thư mục này (CLAUDE.md).

```text
backend/src/main/java/com/eldercare/backend/admission/
├── api/          # HopDongDocApi, DonGiaApi, NgayLuuTruApi, DieuKienTiepNhanApi, DanhSachViecSauQuaDoiApi,
│                 # SPI 004 khai báo (KyCuoiPort, TrangThaiDatCocPort, NguoiDaiDienPort, BanGhiDonPort,
│                 # TrangThaiCoMatBanTruPort, MucViecSauQuaDoiPort), sự kiện
├── dangky/       {internal, web}
├── danhsachcho/  {internal, web}   # TinhDiemUuTien, danh sách phù hợp, liên hệ giường
├── hopdong/      {internal, web}   # phiên bản nội dung, XacDinhKhacChuan, handler duyệt điều khoản
├── dichvu/       {internal, web}
├── thaydoi/      {internal, web}   # handler M02.THAY_DOI_LUU_TRU, phụ lục
├── vang/         {internal, web}   # TraChinhSachVang, ngày vắng, quyết định giữ giường, bán trú
├── ketthuc/      {internal, web}   # hồ sơ kết thúc, bàn giao, handler ngoại lệ
├── quadoi/       {internal, web}
├── tinhphi/      {internal}        # NgayLuuTruApi
├── trangthai/    {internal}        # bean ThamGiaChuyenTrangThai; cài SPI của 001, 002, 003
└── lich/                           # ViecHangNgayM02 (T-11)

frontend/src/tinh-nang/
├── dang-ky-tiep-nhan/       # lượt đăng ký, tiến trình, điều kiện tiếp nhận
├── danh-sach-cho/           # hồ sơ chờ, điểm, hồ sơ phù hợp với giường, liên hệ
├── hop-dong/                # nháp, điều khoản khác chuẩn, gửi ký, ghi nhận đã ký, nội dung tại ngày, phụ lục
├── dich-vu-don-gia/
├── yeu-cau-thay-doi/
├── vang-mat/                # lượt vắng, ngày vắng, quyết định giữ giường, báo vắng, ngày nghỉ bán trú
├── ket-thuc-luu-tru/
└── qua-doi/

mobile/lib/nhan-vien/vang-mat/      # Cho tạm vắng, Gia hạn, Ghi nhận trở về
mobile/lib/nguoi-than/
├── hop-dong/                # người đại diện: hợp đồng, phụ lục, đặt cọc
├── yeu-cau-thay-doi/        # gửi yêu cầu ở Nháp
└── luu-tru/                 # tiến trình tiếp nhận, lượt vắng, tiến trình kết thúc
```

**Structure Decision**: Theo R-02 của 000. Feature 004 nằm ở `backend/…/admission` với mười gói con nghiệp vụ, gói `trangthai` gom các SPI cài cho module thấp hơn, gói `lich` và gói `api`. Web có đủ chức năng. App nhân viên chỉ có các thao tác vắng mặt tại tầng. App người thân có phần xem và gửi yêu cầu của người đại diện.

## Complexity Tracking

| Điểm cần giải thích | Vì sao cần | Phương án đơn giản hơn bị loại vì |
| --- | --- | --- |
| Bảng `luu_tru_nct` (một dòng mỗi người) | Đích khóa tuần tự cho DBR-06 và cho các lệnh của 004 trên cùng người; giữ dấu "hồ sơ lưu trú đã đóng" (FR-072) | Khóa dòng `nguoi_cao_tuoi` của M01 là truy cập dữ liệu module khác *(R-15: `luu_tru_nct` → `trang_thai_nct`)* |
| Phiên bản nội dung hợp đồng, cùng cột sao `ngay_ket_thuc_hien_hanh` trên hợp đồng Hiệu lực | FR-024 đòi trả nội dung tại ngày bất kỳ cho 001, 003, 005, 010; DBR-06 cần ngày kết thúc sau gia hạn để kiểm chồng bằng trigger | Ghép phụ lục mỗi lần đọc thì mọi module đọc phải cài lại logic ghép; không có cột ngày kết thúc hiện hành thì trigger không kiểm được |
| Bảng kết quả tính `ngay_vang`, `muc_viec_sau_qua_doi`, được ghi lại khi có quyết định, đính chính hoặc module sở hữu báo | FR-052 đòi lưu kết quả theo ngày, dùng bảng hiện hành tại lúc tính và không đổi khi bảng đổi; FR-071 đòi trạng thái mục tự cập nhật. Mỗi lần ghi lại có nhật ký | Tính lại mỗi lần đọc thì không giữ được "bảng tại lúc tính" *(R-15: `muc_viec_sau_qua_doi` → `trang_thai_nct`)* |
| Lệnh chuyển trạng thái (hồ sơ chờ, hợp đồng, hồ sơ kết thúc) không dùng `If-Match` | Edge Case "lệnh đến sau được kiểm tra lại trên trạng thái mới" | `If-Match` từ chối cả lệnh còn hợp lệ. Cùng lý do với 001 H-02, 003 G-03 |
| Giao diện bổ sung vào hợp đồng 000 (`dongDoTrangThaiCuoi`), 001 (người gọi `HUY_TIEP_NHAN`; ba giao diện thành SPI), 002 (`KetThucLuuTruApi` thành SPI), 003 (`thuocTinhPhanBo`, `batDauLuotTrong`) | FR-065, FR-070 đóng yêu cầu khi trạng thái cuối; FR-002 Hủy tiếp nhận từ danh sách chờ; FR-012 cần thuộc tính phòng và lượt trống; Modulith cần một chiều phụ thuộc | Không bổ sung thì phải đọc dữ liệu module khác hoặc tạo vòng phụ thuộc |
| Một job hằng ngày lúc 00:15 và bảng `lan_chay_theo_ngay` | FR-077 đòi chạy bù từng ngày theo thứ tự và không trùng. Giờ chạy là thông số vận hành, không có trong Phụ lục 25; chạy sau job áp dụng yêu cầu 00:05 của 000 để ngày vắng dùng nội dung hợp đồng đã áp dụng | Mỗi việc một job riêng thì thứ tự giữa các việc của cùng ngày không bảo đảm *(R-15: `lan_chay_theo_ngay` → `moc_da_nhac`)* |

## Điểm cần báo lại về tài liệu nguồn

Plan không tự sửa các điểm dưới đây (constitution I, IX). Đề nghị chủ dự án quyết bằng mã Q mới khi cần, rồi sửa `docs/business/nghiep-vu.md` và spec liên quan.

1. **BR-M02-20 tính giường "Chờ sẵn sàng" vào "lượt trống hiện tại".** *(Đã xử lý 2026-10-10: Q-311 → Q-336; xem mục "Cập nhật 2026-10-10, lượt 2" và "Điểm cần báo lại" của spec.)*
   - BR-M02-20 ghi lượt trống là "một giường Trống hoặc Chờ sẵn sàng chưa có giữ chỗ".
   - Spec 004 FR-012 ghi rõ "giường Chờ sẵn sàng chưa được tính là Trống". BR-M02-01, BR-M03-06, BR-M03-09 cũng chỉ kích hoạt danh sách chờ khi giường về Trống.
   - Plan theo FR-012: lượt trống bắt đầu khi giường về Trống (003 `batDauLuotTrong`).
   - Đề nghị sửa BR-M02-20 bỏ chữ "hoặc Chờ sẵn sàng" (có thể là dấu vết của Q-282).

2. **Nhắc lập yêu cầu thay đổi lưu trú bị mô tả ở ba nơi.** *(Đã xử lý 2026-10-10: Q-311 → Q-336; xem mục "Cập nhật 2026-10-10, lượt 2" và "Điểm cần báo lại" của spec.)*
   - 004 FR-039 ghi "chưa có yêu cầu thì nhắc Hành chính mỗi CFG-M03-02" cho cả đổi mức và chuyển giường gấp.
   - 001 FR-036 đã có nhắc đổi mức (job của 001); 003 FR-030 đã có nhắc sau chuyển gấp (job của 003).
   - Plan không thêm job ở 004 để tránh nhắc trùng. 004 chỉ cài `coYeuCauDoiMucChuaKetThuc` và báo 003 khi yêu cầu được lập.
   - Không đổi nghiệp vụ; đề nghị ghi ở FR-039 rằng việc nhắc do 001, 003 thực hiện.

3. **(Đồng bộ câu chữ spec 004, không đổi nghiệp vụ)** *(Đã xử lý 2026-10-10: Q-311 → Q-336; xem mục "Cập nhật 2026-10-10, lượt 2" và "Điểm cần báo lại" của spec.)*
   - User Story 8 (đoạn mô tả) còn "dừng sinh chi phí"; US8 kịch bản 1 còn "sinh chi phí tự động dừng từ thời điểm qua đời", là cách nói trước Q-306. FR-070 đã viết đúng: các ngày sau ngày qua đời không là sự kiện tính phí.
   - Câu dưới bảng loại yêu cầu "Hai loại sau có ngày hiệu lực là ngày duyệt" không còn rõ là hai loại nào sau khi bỏ "Quyết định giữ giường" (Q-307). Plan hiểu là "Điều chỉnh điểm ưu tiên" và "Ngoại lệ điều kiện kết thúc".
   - Assumptions còn câu dẫn `docs/phan-tich-yeu-cau.md` mục 4.2 (đã bỏ); có thể giữ làm lịch sử.

4. **Lệnh nào của 004 là "đăng ký lịch đến" để kiểm sức chứa khu nghỉ (003 FR-039, BR-M03-03)?** *(Đã xử lý 2026-10-10: Q-311 → Q-336; xem mục "Cập nhật 2026-10-10, lượt 2" và "Điểm cần báo lại" của spec.)*
   - Spec 003 viết "khi đăng ký hoặc thay đổi lịch đến (feature 004/005)". Spec 004 coi lịch đến là nội dung hợp đồng (FR-019) và chỉ nêu việc kiểm khi duyệt yêu cầu thay đổi (FR-037, FR-041).
   - Plan kiểm ở "Ghi nhận đã ký" hợp đồng bán trú và khi duyệt yêu cầu đổi lịch đến hoặc đổi sang bán trú.
   - Số đăng ký của một buổi gồm lịch trong hợp đồng Hiệu lực và lịch của phụ lục chờ hiệu lực (research T-10).
   - Đề nghị xác nhận, hoặc chốt bằng Q nếu muốn kiểm sớm hơn (ví dụ lúc Gửi ký).

5. **Liên quan điểm báo lại 3 của plan 003.** Chuyển giường theo lịch bị hoãn vì giường chưa sẵn sàng làm yêu cầu thay đổi lưu trú đã "Đã áp dụng" (đơn giá mới) trong khi người cao tuổi chưa chuyển. Nếu sau đó việc chuyển không còn hợp lệ, 004 không có trạng thái nào cho phụ lục ngoài Đã áp dụng. Plan 004 giữ cách của plan 003 (Hành chính lập yêu cầu mới); cần chốt chung một mã Q. *(Đã xử lý 2026-10-10: Q-311 → Q-336; xem mục "Cập nhật 2026-10-10, lượt 2" và "Điểm cần báo lại" của spec.)*

6. **Quyền Kế toán lập ngoại lệ điều kiện (h).** FR-064 cho Kế toán lập yêu cầu ngoại lệ cho điều kiện (h) (Q-222). Nhưng Phụ lục 27 dòng "Kết thúc lưu trú, qua đời" có ô Kế toán là "—", và 19.3 chỉ ghi "quyết toán khi kết thúc lưu trú". Plan cài theo FR-064 bằng một dòng điều chỉnh theo 19.3 trong ma trận của 002. Test `MaTranQuyenKhopNguonTest` của 002 sẽ báo lệch tới khi nguồn có quyền này. Đề nghị thêm chú thích cho ô Kế toán của dòng này ở Phụ lục 27, hoặc ghi vào 19.3. *(Đã xử lý 2026-10-10: Q-311 → Q-336; xem mục "Cập nhật 2026-10-10, lượt 2" và "Điểm cần báo lại" của spec.)*

7. **Spec 004 chưa nêu mức của phần lớn thông báo (009 FR-043a, Q-108).** Chỉ FR-025b có mức (Trung bình, Q-302). Plan áp nguyên tắc 3 bậc (research T-12): báo cần quyết định giữ giường, hợp đồng quá hạn báo Quản lý viện, đặt cọc về Chưa đáp ứng khi đã lưu trú, không có dòng chính sách ở mức Trung bình; báo giường Trống và các lần nhắc ở mức Nhẹ. Đề nghị ghi vào spec 004 và bảng 009 FR-043b khi đồng bộ. *(Đã xử lý 2026-10-10: Q-311 → Q-336; xem mục "Cập nhật 2026-10-10, lượt 2" và "Điểm cần báo lại" của spec.)*

8. **(Đồng bộ với plan 000, 001, 002, 003, đã sửa trong plan này)** *(Đã xử lý 2026-10-10: Q-311 → Q-336; xem mục "Cập nhật 2026-10-10, lượt 2" và "Điểm cần báo lại" của spec.)*
   - [../000-shared-foundation/contracts/module-interfaces.md](../000-shared-foundation/contracts/module-interfaces.md): thêm `YeuCauPheDuyetApi.dongDoTrangThaiCuoi`.
   - [../001-elder-profile-assessment/contracts/module-interfaces.md](../001-elder-profile-assessment/contracts/module-interfaces.md):
     - thêm 004 (`HUY_TIEP_NHAN`) vào bảng người gọi `TrangThaiNguoiCaoTuoiApi.thucHien`;
     - ghi `YeuCauDoiMucApi`, `HopDongApi`, `LuotVangApi` là SPI khai báo ở `resident.api`, M02 cài.
   - [../002-account-permission/contracts/module-interfaces.md](../002-account-permission/contracts/module-interfaces.md): ghi `KetThucLuuTruApi` là SPI khai báo ở `administration.taikhoan.api`, M02 cài.
   - [../003-room-bed-allocation/contracts/module-interfaces.md](../003-room-bed-allocation/contracts/module-interfaces.md): thêm `PhongChoPhepApi.thuocTinhPhanBo`, `TinhTrangGiuongApi.batDauLuotTrong`, `ViTriApi.phanBoHienHanhHoacTuongLai`.

9. **(2026-10-18) Q-356 "bắt buộc lý do" đã có sẵn ở 001 FR-046.** Mọi lệnh chuyển trạng thái do người dùng thực hiện, gồm Hoàn tất tiếp nhận, đã bắt buộc lý do. Plan không thêm trường lý do riêng; cảnh báo `NCT_KHONG_DONG_Y_VAO_O` hiện ý kiến để người thực hiện ghi lý do nói tới nó. Nếu ý định là một lý do riêng cho ý kiến "Không đồng ý", cần sửa FR-004a cho rõ (cùng nội dung plan 001 điểm báo lại 12). *(Đã xử lý 2026-10-18: Q-361: lý do của lệnh; thiết kế giữ nguyên, spec FR-004a đã làm rõ)*

10. **(2026-10-22) Spec 004 User Story 4 kịch bản 4 còn chữ "được đảo ở feature 017".** Q-385 bỏ giao dịch đảo (sai sót bằng điều chỉnh có duyệt, 017 FR-011); Clarification 2026-09-28 và bảng nhóm dữ liệu của spec 004 đã sửa nhưng kịch bản 4 chưa. Plan, tasks theo điều chỉnh có duyệt (T039 sửa câu chữ). Đề nghị sửa kịch bản 4 của spec khi đồng bộ. *(Đã xử lý 2026-10-22: spec đã sửa.)*

## Gộp bảng theo R-15 *(bổ sung 2026-10-29, constitution XII 3.2.0)*

- Ánh xạ bảng ở data-model mục 0; task T110. Trước khi viết migration, viết data-model mục 0.1 theo mẫu của 001, 009 (bảng gộp, loại ở bảng chung kèm nội dung, ràng buộc chuyển về backend, bảo đảm và test), rồi sửa bảng DBR áp dụng.
- Bảo đảm DBR, BR (XII): như feature đã cài, mỗi ràng buộc của bảng cũ có nơi bảo đảm mới (`khoa_duy_nhat`, cột sinh, `CHECK` theo `kind`, trigger khóa theo dòng hoặc domain kèm test tích hợp).
- Task, plan, research nhắc bảng cũ có ghi chú "R-15:" chỉ bảng đích: tạo bảng đích hoặc dùng bảng chung thay cho bảng cũ.

## Tích hợp R-15 *(2026-11-02, nhánh `impl/004-admission-residency-r15` trong worktree riêng, chưa push)*

Nền là ảnh chụp merge 001 với develop đang dở (`wip/001-r15-merge-snapshot`) gộp thêm `origin/develop` 3163812. Mã `m02` cũ (0c7171c, gói `com.cambae.backend.m02`, bảng trước R-15, Q-394, Q-395) được chép có chọn lọc, không cherry-pick vì đổi gói và lược đồ.

- **Lược đồ**: `V004_01` → `V004_06`, `V004_94` viết mới, không chạy migration cũ. Bảng riêng: `admission_record`, `contract`, `contract_version`, `price_version`, `absence`, `residency_ending` (đúng 6 bảng của data-model mục 0). Dữ liệu con vào bảng chung theo glossary 10.19.
- **Lệch data-model 0.1 có lý do**: `yeu_cau_thay_doi_thuoc_tinh` ghi vào `simple_record` loại `M02.CHANGE_ATTRIBUTE`, không vào `technical_lock`: bảng này chỉ có khóa, không giữ được yêu cầu và hợp đồng, tài khoản ứng dụng không xóa được nên không nhả được thuộc tính. `unique_key` chỉ có giá trị khi chờ hiệu lực, giữ nguyên bảo đảm FR-046. Dịch vụ, lịch đến của hợp đồng Nháp nằm ở dòng `DRAFT` của `contract_version` vì Nháp chưa có phiên bản nội dung.
- **Khóa theo người**: `M02RunStore.lockResident` dùng `INSERT … ON DUPLICATE KEY UPDATE` rồi `FOR UPDATE` trên dòng `resident_module_state` của M02, không dùng `TechnicalLocks.lock`: `INSERT IGNORE` lấy khóa S nên hai lệnh đồng thời cùng nâng lên X sẽ bế tắc (phát hiện ở `EndingConcurrencyIT`). Báo A cùng lúc vì `TechnicalLocks` của `common.data` có cùng rủi ro.
- **Q-394**: bỏ `score_history`, tình huống đặc biệt, handler điều chỉnh điểm, việc `CALCULATE_SCORES`; thêm `priority`, `priority_reason`, lệnh `mark-priority`. "Từng lưu trú tại viện" chỉ hiển thị (`previouslyResided`), không tự đánh dấu (FR-007, Q-307); trường này chưa có ở api-004 bản tiếng Việt, cần chủ dự án duyệt.
- **Q-395**: bỏ `absence_day`, `bed_hold_decision`, `contract_absence_policy`, `absencePolicyOverrides`, việc `ABSENCE_DAYS`, ba sự kiện `BedHoldDecisionNeeded`, `BedHoldReviewDue`, `NoAbsencePolicyLine`; thêm việc `ABSENCE_NOTICE`, sự kiện `LongAbsenceManagerNotice`, lệnh `release-bed`. CFG-M02-05 đổi sang `{managerNoticeDays, dayCareNoticedPercent, dayCareUnnoticedPercent}` (`V004_06`, mặc định 30, 0, 50). CFG-M02-08 còn trong `ParameterCode`, 004 không đọc nữa; gỡ thuộc A.
- **Nối 003**: cài `AllocationResidencySource` (`M02AllocationResidencySource`, mở khóa `ALLOCATION_SOURCE_UNAVAILABLE` của Hoàn tất tiếp nhận, Ghi nhận trở về), `DayCareArrivalCounter` (`M02DayCareArrivalCounter`); nghe `BedBecameEmpty`; danh sách phù hợp qua `RoomPolicyApi`, `BedStatusApi`; kiểm sức chứa khi Ghi nhận đã ký và khi duyệt đổi lịch (`DayCareCapacityCheck`). **Giả định cần C xác nhận**: lịch theo thứ lặp vô hạn nên đếm trong 28 ngày từ ngày hỏi (đủ mọi thứ trong tuần), hoặc tới lịch theo ngày cụ thể xa nhất.
- **Chờ 003**: `BedAllocationCommandApi` chưa có bean production (plan 003 ghi "chưa đăng ký facade"). Lệnh của 004 gọi đúng hợp đồng và trả 503 `BED_COMMAND_UNAVAILABLE` hoặc điều kiện `BED_ALLOCATION_CHECK_UNAVAILABLE`, không có bản giả trong production; test dùng mock. *(Đã có bean thật 2026-11-09, xem mục 12.)*
- **Thêm vào `ResidentApi`** (module của B): `previousProfileId(residentId)` kèm `FakeResidents`. `FakeM02Config` của E giữ nguyên; bản giả SPI của 004 ở `FakeM02PortsConfig`.
- **Chờ 007, 019 khi phân bổ giường**: `AllocationChecker` của 003 cần cả `AllocationInfectionStatus` (D), `BedAssetPort` (C), hai cổng này chưa có bản cài production nên lệnh phân bổ trả 503 `SOURCE_UNAVAILABLE`. `AdmissionRealBedIT` dùng bản giả cho riêng hai cổng này, nguồn lưu trú của 004 là bean thật.
- **Test của module khác đổi theo**: `StatusTestBase` của 001 loại `m02StatusParticipant` (test 001 kiểm M01 với bản giả), như nhánh 004 cũ; `ParameterTableIT` của A chuyển sang CFG-M09-07 vì CFG-M02-05 không còn là bảng.
- **Bổ sung so với nhánh cũ**: sự kiện `ResidenceTypeChanged` (T004, T045 ghi, nhánh cũ thiếu; listener của C), `AbsenceScopeAssignment`, `ResidencyEndingScopeAssignment`, `DeathRecordScopeAssignment`, lưu giữ bốn loại bản ghi (`M02RetentionProviders`). `contract_version.content_version_id` không có khóa ngoại: phiên bản nội dung đã trỏ phụ lục, hai chiều `RESTRICT` thì job loại bỏ không xóa được.

## Triển khai tiếp *(2026-11-04, nhánh `impl/004-next` từ develop 62fdb4f2)*

- **Sửa Nháp yêu cầu thay đổi lưu trú (T043, T047)**: `PUT /residency-change-requests/{id}` gọi `ApprovalRequestApi.editDraft` trong transaction của lệnh, cùng kiểm như lệnh lập (FR-037, FR-040) và điền lại giá trị trước, ảnh hưởng chi phí (FR-038). `mayActOnDraft` của `M02.RESIDENCY_CHANGE`: người yêu cầu, hoặc Hành chính khi người yêu cầu là tài khoản người thân (`AccountApi.byId`, FR-039). Lệnh mang `@RequiresPermission` khóa Lập trên hợp đồng của nội dung mới như lệnh lập, vì `RequiresPermissionArchTest` đòi mọi `@BusinessCommand` có khóa quyền. Phản hồi 200 không có thân như `api-004.yaml`, kèm `ETag` mới. Chỉ mục thuộc tính (`M02.CHANGE_ATTRIBUTE`) không xóa được dòng của `simple_record`, nên thuộc tính bị bỏ khi sửa chuyển trạng thái `REMOVED` và không được đọc lại (`FR_039_EditDraftIT`); không cần migration.
- **Câu chữ ngày Giải phóng giường (Q-395)**: FR-052, SC-006 của spec, dòng mục tiêu Phase 8 của tasks, module-interfaces mục 1.4 sửa "sau giải phóng giường" thành "từ chính ngày giải phóng giường" theo BR-M02-07, Q-395 (team-plan mục 8 giao B, E rà 2026-11-02); không đổi nghiệp vụ. Mã đã đúng: `ResidencyDayService.bedReleasedOn` đánh dấu cả ngày giải phóng, `BR_11_ReleaseBedIT` kiểm ngày giải phóng là `bedReleased = true`.
11. **(2026-11-06) Triển khai tiếp theo quyết định của A ngày 2026-11-05.** (a) `pickupRecordId` vào thân bàn giao kết thúc lưu trú (ý 004-2): không bắt buộc, kiểm `PickupRecordPort.validPickupRecord(residentId, familyMemberId, handoverAt)` rồi `markUsed` trong transaction của lệnh; lưu ở `record_event` nên không có migration; bắt buộc có bản ghi khi bàn giao cho người thân chưa thành yêu cầu vì mọi test và quy trình hiện có bàn giao không kèm bản ghi, chờ chủ dự án nếu muốn bắt buộc. (b) `DayCareCalendarApi` (ý 004-3, module-interfaces mục 1.6a). (c) `ResidencyStatisticsApi.waitingList` trả `leftOn` là ngày theo giờ Việt Nam của `locked_at` khi hồ sơ chờ tới trạng thái cuối; bộ lọc theo ngày đăng ký giữ nguyên, 016 gọi khoảng rộng rồi tự lọc theo `leftOn`. (d) `RetentionProvider.referencing` và `expiredCandidates(cutoff, after, batch)` cho sáu provider M02 (hợp đồng, lượt vắng, hồ sơ kết thúc, bản ghi qua đời, lượt đăng ký, hồ sơ chờ), `referencing` theo `M01.RESIDENT`. (e) Web 004 ở `frontend/src/features/admissions/` theo G1 (DESIGN.md mục 13), app ở `mobile/lib/family/admissions/`, `mobile/lib/staff/absences/`. api-004 chưa có danh sách hồ sơ kết thúc, danh sách yêu cầu thay đổi nên hai màn đó mở theo mã (team-plan mục 8, đề xuất "Đổi api"). Ý 004-4 (đổi bán trú sang nội trú khi ngày hiệu lực đã điểm danh) chưa có trả lời, không cài.
12. **(2026-11-09) Nối bean thật.** `BedAllocationCommandApi` (003) đã có: 004 bỏ nhánh 503 `BED_COMMAND_UNAVAILABLE` và dùng `ObjectProvider.getObject()`; test giữ chỗ, giải phóng giường chạy giường thật (`FR_014_RealBedHoldIT`, `BR_11_ReleaseBedIT`). `DepositStatusListener` nghe `DepositStatusChanged` của 017 rồi gọi `DepositRecheckService` (FR-032). Test dùng `RepresentativePort`, `PickupRecordPort` thật của 012; `FakeDepositStatuses` giữ để đặt kịch bản Chưa đáp ứng. App có form Cho tạm vắng với chi tiết lượt vắng, bỏ dòng `ABS_PICKUP_RECORD` của xem trước điều kiện khi đã chọn bản ghi đón.

## Yêu cầu sau chuyển gấp — 2026-11-12

- Dùng trường có sẵn `reference` {`type`: `BED_TRANSFER_ORDER`, `id`: mã phân bổ của lần chuyển gấp} của `ResidencyChangeRequestInput` (mô tả POST đã ghi đúng mục đích, 003 FR-030) thay cho trường mới `urgentTransferAllocationId` (chủ dự án chọn 2026-11-12; không đổi hợp đồng). Chỉ có nghĩa khi `changeTypes` có `BED` (`ResidencyChangeContent.urgentTransferAllocationId`). `ResidencyChangeHandler.created`, `onApprove`, `rejected` gọi hai hàm FR-030 của `BedAllocationCommandApi`; `ResidencyChangeRules` bỏ kiểm giường, `apply` không gọi `applyScheduledTransfer`. Phụ lục của nhánh này đổi `roomTypeId` theo loại phòng của giường mới (`LocationStructureApi.roomTypeOfBed`, giá trị trước ghi cả `roomTypeId`) để đơn giá mới áp dụng từ ngày hiệu lực; chênh lệch trước ngày hiệu lực thực tế do 010 xử lý bằng khoản điều chỉnh. Đổi giường thường vẫn không đổi `roomTypeId` (dòng team-plan riêng). Web chưa có ô chọn tham chiếu lệnh chuyển gấp (`ChangeRequestsPage`).
- Yêu cầu sau chuyển gấp bị hủy (`ResidencyChangeListeners.onCancelled`) hoặc Áp dụng không thành (`checkApplyConditions`) (chủ dự án chốt 2026-11-12): `ResidencyChangeHandler.withdrawn` gọi `BedAllocationCommandApi.urgentTransferRequestWithdrawn` nếu không còn yêu cầu Nháp, Chờ duyệt, Đã duyệt, Đã áp dụng khác tham chiếu cùng phân bổ (Từ chối không tính: 003 đã đặt dấu chờ về phòng cùng giá). `FR_030_UrgentTransferRequestIT` ca hủy, Áp dụng không thành đỏ rồi xanh.

## Ghi chú triển khai – BF-08 sửa đổi *(2026-11-20, Phase 14, theo `plan-bf08.md`)*

Lệch so với `plan-bf08.md` và lý do:

1. **Tham số CFG-M02-17, CFG-M02-18** thay CFG-M02-15, 16: CFG-M02-14 → 16 đã bỏ theo Q-380 (nghiep-vu.md Q-385); chủ dự án chọn số mới 2026-11-20. Thêm hai hằng vào `ParameterCode` (000, ngoài bảng 0a; chủ dự án cho sửa), `ParameterCodeTest` 114 → 116.
2. **Số migration**: `V004_95__addendum_signature.sql`, `V004_96__residency_change_opinion.sql`, `V001_98__care_level_change_decision.sql` thay `V004_07/08/09`, `V001_<kế tiếp>`: `V004_94`, `V001_97` đã chạy, số nhỏ hơn phải bật out-of-order (team-plan mục 8). Tham số nạp cùng `V004_95`.
3. **SPI 000**: `onReturnToDraft(request, reason)` nhận cả lý do (cần cho thông báo, `ApprovalRequestView` không mang lý do trả về); thêm `onSubmit(submitted)` vì 004 không nghe được `RequestSubmitted` (sự kiện có thông báo, `M13ArchTest`). Thêm hằng `ApprovalCommands.RETURN_TO_DRAFT` (ngoài 0a, cần cho `allowedCommands`). Trả về nháp xóa `submitted_at`, `reminded_at`, `escalated_at` để lần gửi lại nhắc từ đầu.
4. **Bỏ xác nhận khi trả về nháp**: người duyệt không có quyền sửa Nháp nên không xóa `representativeConfirmation` khỏi nội dung; ghi dấu thời điểm ở `reminder_marker` (`M02.CONFIRMATION_VOID`, `ConfirmationVoidStore`), xác nhận ghi trước dấu này hết tác dụng và không hiện trong phản hồi.
5. **Thỏa thuận lựa chọn có rủi ro**: `care` đã phụ thuộc `resident`, nên thay `care.api.CareRiskAgreementApi` bằng SPI `resident.api.spi.CareRiskAgreementPort` do 005 cài (`CareRiskAgreementPortImpl`), tránh vòng module. Web đọc thỏa thuận qua `GET /residents/{id}/care-plans` có sẵn (W14), không thêm endpoint ở 005.
6. **Dừng nhắc lập yêu cầu đổi mức** (6.4): không thêm `stopReminding`; `CareLevelChangeRequestReminderService.run` bỏ qua lần đánh giá đã có quyết định. Thêm mã 409 `CARE_LEVEL_CHANGE_NOT_NEEDED` (lần đánh giá không ra mức khác mức hiện hành) và `DECISION_EXISTS`; 422 `REVIEW_DATE_INVALID`.
7. **Không báo lặp xem xét kế hoạch** (Bước 8): mốc là thời điểm xác nhận của lần đánh giá gần nhất (`AssessmentApi.latestConfirmed`), không cần dấu riêng; phiên bản kế hoạch Đã hủy không tính. Test dạng unit `CarePlanReviewDedupTest` (Mockito) thay `CarePlanReviewDedupIT`.
8. **Người đại diện đã xác nhận bị bỏ khỏi thông báo gửi duyệt** (R16): 009 chỉ bỏ được một tài khoản (`causedBy`, mức Nhẹ); dùng tài khoản người đồng ý trên ứng dụng, không có thì tài khoản của người đại diện ghi trong xác nhận 1a (nếu có tài khoản). Người đại diện chưa có tài khoản vẫn nhận (không có tài khoản thì không có hộp thông báo).
9. **Ký xong khi ngày hiệu lực đã tới**: phụ lục áp dụng ngay sau khi lệnh ghi nhận ký commit, qua `ApprovalRequestApi.applyAfterCommit` (sửa 2026-12-14, Q-534; trước đó chờ lượt kế tiếp của `ApplyDueRequestsJob`); ngày hiệu lực còn ở tương lai thì job áp dụng khi tới ngày. `ChangeTestBase.createAndApprove` ký ngay hôm duyệt rồi chạy job; job lúc đó không còn việc.
10. **Hủy vì người cao tuổi sang trạng thái cuối** không gửi `ResidencyChangeOutcomeNotice` (nhận biết bằng lý do đóng của 000).
11. **Test gộp**: `CareLevelLeaveDecisionIT` gộp vào `CareLevelKeepDecisionIT`; ca (h) "migration điền đúng số phụ lục có sẵn" (scratchFlyway) chưa viết; ca đổi giường dời giữ giường khi ký muộn chưa có IT riêng.
12. **Đợt 2 (R14, `billing`) chưa làm**; spec 010 chưa thêm FR (bảng 0a: 010 chỉ ở Đợt 2).
13. *(2026-11-21, chủ dự án yêu cầu khi test tay)* **Ý kiến người cao tuổi**: Quản lý viện chỉ xem, không ghi (đúng FR-043h; trước đó backend cho ghi, web hiện nút theo quyền VIEW). **Thông báo gửi duyệt** tới Quản lý viện nêu người cao tuổi, số hợp đồng, loại thay đổi, ngày hiệu lực mong muốn (SPI 000 `submittedNoticeSummary`, module-interfaces 000); nội dung rút gọn không nêu tên. **Danh sách yêu cầu** (`ResidencyChangeService.list`) bỏ transaction bao ngoài: `detail` 404 làm transaction chung rollback-only, người thân xem lịch sử bị 500; app người thân thêm màn "Yêu cầu thay đổi đã gửi" (`FR_039_FamilyRequestHistoryIT`).
14. *(2026-11-21, R21, Q-426, FR-043k)* Kiểm loại dịch vụ thêm được đặt ở `ResidencyChangeHandler.serviceTypeConditions` (không ở `ResidencyChangeRules` như plan-bf08 5.4a), vì phải chạy cả khi lập, sửa (`validateContent`, 422) lẫn gửi duyệt, duyệt (`checkOnSubmit`, 409; `checkOnApprove` gọi lại `checkOnSubmit`); danh sách 4 loại và mô tả theo loại ở `domain/RegistrableServiceTypes`. Nhánh chặn thêm dịch vụ `CARE` ở `ResidencyChangeRules.services` gộp vào quy tắc này (thêm `CARE` giờ báo `SERVICE_TYPE_NOT_REGISTRABLE`). **Bớt dòng dịch vụ chăm sóc vẫn bị chặn** (`CARE_SERVICE_NOT_ALLOWED`, Q-297), lệch với "bớt mọi dòng" của plan-bf08: bớt dịch vụ chăm sóc mà không đổi mức thì hợp đồng không còn đúng một dịch vụ chăm sóc của mức (`ContractService.hasExactlyOneMatchingCareService`); mọi loại khác bớt được. *(Sửa 2026-12-14, D chốt theo Q-464 (8) "phí lưu trú luôn thu")* Bớt dòng phí lưu trú (`RESIDENCY_FEE`) cũng bị chặn, mã `RESIDENCY_FEE_NOT_ALLOWED`, ở cả `serviceTypeConditions` và `ResidencyChangeRules.services`; đổi phí lưu trú qua loại Loại phòng hoặc Loại lưu trú. *(Sửa 2026-12-20, Q-566)* Bớt dòng phí bán trú (`DAY_CARE_SESSION`) bị chặn tương tự, mã `DAY_CARE_FEE_NOT_ALLOWED`, ở cả hai chỗ. Ảnh hưởng chi phí khi bớt phí cố định (phí lưu trú, buổi bán trú, phí chăm sóc, phụ phí chăm sóc) lấy đơn giá đã ghi dù dòng mang dấu thuộc gói. Mô tả lỗi ghi mã dịch vụ, không ghi tên (`ServiceKind` không có tên). 10 IT có sẵn dựng dịch vụ loại `OTHER` để thêm đổi sang `ACTIVITY`; `FR_043_MinorChangeIT` ca R19 "thêm lại dịch vụ thuộc gói" dùng dòng hoạt động thuộc gói thay cho suất ăn (chỉ sửa phần dựng dữ liệu).

## Q-482: bỏ Chờ ký, xuất bản hợp đồng PDF *(2026-11-30, nhánh `impl/q482-contract-signing`, chủ dự án chốt)*

1. **Vòng đời**: `ContractStatus` bỏ `PENDING_SIGNATURE`; bỏ `sendForSignature`, `returnToDraft` và hai endpoint `send-for-signature`, `return-to-draft`. `recordSigned` chạy từ `DRAFT` và kiểm `signConditions` (tên mới của `sendConditions`) trước các kiểm cũ (ngày ký, người đại diện, chồng thời gian, giường, sức chứa). `V004_102__contract_no_pending_signature.sql` chuyển dòng Chờ ký về Nháp rồi thu ENUM.
2. **Sổ cọc 017**: `LedgerOpening` mở sổ ở `ContractStatusChanged` → `ACTIVE` (sổ đã mở vẫn giữ); `DepositStatuses` chỉ xét hợp đồng Hiệu lực; `recordSigned` phát `DepositAmountChanged` sau sự kiện đổi trạng thái để 017 tính trạng thái đặt cọc. Sự kiện `ContractSentForSignature` đổi tên `ContractSigned` (Q-466 bước 2 báo Kế toán thu cọc khi hợp đồng Hiệu lực).
3. **PDF** (FR-020a): `GET /contracts/{id}/document` dựng bằng `common.document.PdfDocument` có sẵn (OpenPDF, không thêm thư viện); thêm `PdfDocument.agreement` (quốc hiệu, tiêu ngữ, tiêu đề, không in đầu trang viện); Bên A in tên hệ thống "Elder Care", thông tin khác của viện để dòng chấm ghi tay (chủ dự án chọn sau khi test demo) và `signatures(titles, notes)` (ô ký Bên A có "đóng dấu"). `ContractDocument` (hàm thuần), `ContractDocumentData` gom số liệu. Bên B cần thông tin người đại diện nên `RepresentativePort` thêm `activeRepresentatives` (012 cài bằng `FamilyRightsApi`; 004 không gọi thẳng 012 để tránh vòng phụ thuộc module).
4. **Thống kê**: `ResidencyStatisticsService.residenceTypeAtDate` bỏ nhánh "hợp đồng Chờ ký" (người chưa có hợp đồng đã ký không có dòng).
