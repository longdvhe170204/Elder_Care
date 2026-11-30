-- Q-476, chủ dự án chốt 2026-12-01: Nhân viên chăm sóc lập/nhận đơn; Trưởng tầng duyệt/chỉ định.
-- Các điều kiện chính chủ, cùng tầng/ca, vai trò và chứng chỉ vẫn được kiểm tại lệnh 008.
INSERT INTO permission_matrix (role, function_code, operation, scope, footnote_codes, source)
VALUES ('AC-05', 'SHIFT_HANDOVER', 'CREATE', 'ASSIGNED', JSON_ARRAY('25'), 'APPENDIX_27'),
       ('AC-05', 'SHIFT_HANDOVER', 'UPDATE', 'ASSIGNED', JSON_ARRAY('25'), 'APPENDIX_27'),
       ('AC-05', 'SHIFT_HANDOVER', 'CONFIRM', 'ASSIGNED', JSON_ARRAY('25'), 'APPENDIX_27'),
       ('AC-02', 'SHIFT_HANDOVER', 'APPROVE', 'ASSIGNED', JSON_ARRAY(), 'APPENDIX_27');
