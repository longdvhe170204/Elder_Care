-- Q-478: thời lượng dự kiến (phút) của loại công việc cho màn Phân công chăm sóc trong ca; loại đã có giá trị thì giữ
UPDATE catalog_item
SET attributes = JSON_SET(attributes, '$.estimatedMinutes',
        CASE JSON_UNQUOTE(JSON_EXTRACT(attributes, '$.group'))
            WHEN 'PERSONAL_HYGIENE' THEN 20
            WHEN 'BATHING' THEN 30
            WHEN 'DRESSING' THEN 10
            WHEN 'EATING_ASSISTANCE' THEN 20
            WHEN 'DRINKING_ASSISTANCE' THEN 5
            WHEN 'TOILETING_ASSISTANCE' THEN 10
            WHEN 'MOVEMENT' THEN 10
            WHEN 'REHABILITATION' THEN 30
            WHEN 'VITAL_SIGN_MEASUREMENT' THEN 10
            WHEN 'DIAPER_ITEM_CHANGE' THEN 10
            WHEN 'SHIFT_START_CHECK' THEN 10
            WHEN 'MEDICATION' THEN 10
            ELSE 5
        END)
WHERE catalog_type = 'M04.TASK_TYPE'
  AND (JSON_EXTRACT(attributes, '$.estimatedMinutes') IS NULL
       OR JSON_TYPE(JSON_EXTRACT(attributes, '$.estimatedMinutes')) = 'NULL');
