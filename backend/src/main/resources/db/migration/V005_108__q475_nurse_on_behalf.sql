-- Q-475 (2026-12-01): Điều dưỡng phụ trách người cao tuổi trong ca ghi thay việc của Nhân viên chăm sóc.
ALTER TABLE care_task
    MODIFY COLUMN result_permission_basis ENUM('ASSIGNED','FLOOR_MANAGER_ROLE','SHIFT_LEAD_DUTY','NURSE_ON_BEHALF') NULL;
