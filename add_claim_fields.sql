-- 手动添加claims表缺失的字段
USE campusdonation;

-- 检查并添加接收者确认字段
SET @exist := (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_SCHEMA = 'campusdonation' 
AND TABLE_NAME = 'claims' 
AND COLUMN_NAME = 'receiver_confirmed');

SET @sql := IF(@exist = 0, 'ALTER TABLE claims ADD COLUMN receiver_confirmed BOOLEAN DEFAULT FALSE', 'SELECT "receiver_confirmed already exists"');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 添加接收者确认时间字段
SET @exist := (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_SCHEMA = 'campusdonation' 
AND TABLE_NAME = 'claims' 
AND COLUMN_NAME = 'receiver_confirmed_at');

SET @sql := IF(@exist = 0, 'ALTER TABLE claims ADD COLUMN receiver_confirmed_at TIMESTAMP NULL', 'SELECT "receiver_confirmed_at already exists"');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 添加捐赠者确认字段
SET @exist := (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_SCHEMA = 'campusdonation' 
AND TABLE_NAME = 'claims' 
AND COLUMN_NAME = 'donor_confirmed');

SET @sql := IF(@exist = 0, 'ALTER TABLE claims ADD COLUMN donor_confirmed BOOLEAN DEFAULT FALSE', 'SELECT "donor_confirmed already exists"');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 添加捐赠者确认时间字段
SET @exist := (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_SCHEMA = 'campusdonation' 
AND TABLE_NAME = 'claims' 
AND COLUMN_NAME = 'donor_confirmed_at');

SET @sql := IF(@exist = 0, 'ALTER TABLE claims ADD COLUMN donor_confirmed_at TIMESTAMP NULL', 'SELECT "donor_confirmed_at already exists"');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 添加接收者反馈字段
SET @exist := (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_SCHEMA = 'campusdonation' 
AND TABLE_NAME = 'claims' 
AND COLUMN_NAME = 'receiver_feedback');

SET @sql := IF(@exist = 0, 'ALTER TABLE claims ADD COLUMN receiver_feedback TEXT', 'SELECT "receiver_feedback already exists"');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 添加捐赠者反馈字段
SET @exist := (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_SCHEMA = 'campusdonation' 
AND TABLE_NAME = 'claims' 
AND COLUMN_NAME = 'donor_feedback');

SET @sql := IF(@exist = 0, 'ALTER TABLE claims ADD COLUMN donor_feedback TEXT', 'SELECT "donor_feedback already exists"');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 查看表结构
DESCRIBE claims;
