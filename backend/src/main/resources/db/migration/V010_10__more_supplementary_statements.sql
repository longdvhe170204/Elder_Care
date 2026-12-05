-- FR-002a (sửa 2026-12-05): bảng bổ sung của kỳ đã chốt thì lập bảng bổ sung kế tiếp, khóa thêm số thứ tự từ 2.
ALTER TABLE cost_statement
 DROP CHECK chk_cost_statement_key,
 ADD CONSTRAINT chk_cost_statement_key CHECK(
   unique_key=CASE WHEN kind='PERIOD'
     THEN CONCAT('PERIOD:',period_month)
     ELSE CONCAT('STATEMENT:',period_id,':',resident_id,':',statement_type) END
   OR (statement_type='SUPPLEMENTARY'
     AND unique_key REGEXP CONCAT('^STATEMENT:',period_id,':',resident_id,':SUPPLEMENTARY:([2-9]|[1-9][0-9]+)$')));
