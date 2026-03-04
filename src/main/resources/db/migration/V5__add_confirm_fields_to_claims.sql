-- 添加认领确认相关字段到claims表

-- 添加接收者确认字段
ALTER TABLE claims
ADD COLUMN IF NOT EXISTS receiver_confirmed BOOLEAN DEFAULT FALSE,
ADD COLUMN IF NOT EXISTS receiver_confirmed_at TIMESTAMP NULL;

-- 添加捐赠者确认字段
ALTER TABLE claims
ADD COLUMN IF NOT EXISTS donor_confirmed BOOLEAN DEFAULT FALSE,
ADD COLUMN IF NOT EXISTS donor_confirmed_at TIMESTAMP NULL;

-- 添加反馈字段
ALTER TABLE claims
ADD COLUMN IF NOT EXISTS receiver_feedback TEXT,
ADD COLUMN IF NOT EXISTS donor_feedback TEXT;
