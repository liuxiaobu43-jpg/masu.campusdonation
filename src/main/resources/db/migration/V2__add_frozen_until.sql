-- 添加账号冻结日期字段
ALTER TABLE users ADD COLUMN frozen_until TIMESTAMP NULL DEFAULT NULL COMMENT '账号冻结截止日期';

-- 添加索引以提高查询性能
CREATE INDEX idx_frozen_until ON users(frozen_until);
