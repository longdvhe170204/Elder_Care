-- Q-475 (chủ dự án 2026-12-01): công việc lập từ mốc sinh hoạt có loại công việc cho người cao tuổi chưa có kế hoạch chăm
-- sóc; căn cứ là mã mốc. Chỉ thêm giá trị cuối ENUM.
ALTER TABLE care_task MODIFY basis_type ENUM('CARE_PLAN_ITEM','MEASUREMENT','MEAL','ACTIVITY_SESSION','POST_FALL_MONITORING','CONTACT_MONITORING','WATER_INTAKE_ALERT','SHIFT_START_CHECK','SUPERVISION','AD_HOC','AD_HOC_RECORDING','REWORK','INCIDENT_FOLLOW_UP','DAILY_ROUTINE') NOT NULL;
