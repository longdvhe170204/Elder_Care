-- Q-508 (2026-12-10): việc của phụ phí chăm sóc trong hợp đồng (sonde, thay băng, oxy…) lập theo giờ làm của loại công
-- việc; căn cứ là mã loại công việc. Chỉ thêm giá trị cuối ENUM.
ALTER TABLE care_task MODIFY basis_type ENUM('CARE_PLAN_ITEM','MEASUREMENT','MEAL','ACTIVITY_SESSION','POST_FALL_MONITORING','CONTACT_MONITORING','WATER_INTAKE_ALERT','SHIFT_START_CHECK','SUPERVISION','AD_HOC','AD_HOC_RECORDING','REWORK','INCIDENT_FOLLOW_UP','DAILY_ROUTINE','CARE_SUPPLEMENT') NOT NULL;
