-- Q-482 (chủ dự án chốt 2026-11-30): bỏ trạng thái Chờ ký của hợp đồng lưu trú. Lập hợp đồng xong thì Ghi nhận đã ký
-- (Nháp → Hiệu lực). Hợp đồng đang Chờ ký chuyển về Nháp; sổ cọc, tiền cọc đã thu giữ nguyên.
UPDATE contract
SET status = 'DRAFT'
WHERE status = 'PENDING_SIGNATURE';

ALTER TABLE contract
    MODIFY status ENUM ('DRAFT', 'ACTIVE', 'ENDED', 'TERMINATED', 'CANCELLED') NOT NULL DEFAULT 'DRAFT';
