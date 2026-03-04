-- 添加认领确认相关字段到claims表
-- 使用DROP COLUMN IF EXISTS和ADD COLUMN（MySQL 5.7兼容）

-- 先尝试删除字段（如果存在）
SET @drop_receiver_confirmed = IF(
    EXISTS(SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS 
           WHERE TABLE_SCHEMA = 'campusdonation' 
           AND TABLE_NAME = 'claims' 
           AND COLUMN_NAME = 'receiver_confirmed'),
    'ALTER TABLE claims DROP COLUMN receiver_confirmed',
    'SELECT 1'
);
PREPARE stmt FROM @drop_receiver_confirmed;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 添加接收者确认字段
ALTER TABLE claims ADD COLUMN receiver_confirmed BOOLEAN DEFAULT FALSE;
ALTER TABLE claims ADD COLUMN receiver_confirmed_at TIMESTAMP NULL;
ALTER TABLE claims ADD COLUMN donor_confirmed BOOLEAN DEFAULT FALSE;
ALTER TABLE claims ADD COLUMN donor_confirmed_at TIMESTAMP NULL;
ALTER TABLE claims ADD COLUMN receiver_feedback TEXT;
ALTER TABLE claims ADD COLUMN donor_feedback TEXT;

-- 查看表结构
DESCRIBE claims;
