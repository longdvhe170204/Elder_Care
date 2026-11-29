-- Số điện thoại thật cho tài khoản demo.dieuduong (hồ sơ nhân viên 9005, V900_01) để chủ dự án thử "Quên mật khẩu"
-- nhận mã qua eSMS thật (FR-052a, sửa 2026-11-29). Chỉ đổi số liên hệ, không đổi tài khoản hay mật khẩu.

UPDATE staff_profile
SET phone_number = '0867674841', normalized_phone = '0867674841', version = version + 1
WHERE id = 9005;
