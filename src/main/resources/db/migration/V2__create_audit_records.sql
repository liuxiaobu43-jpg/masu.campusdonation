-- 创建审核记录表
CREATE TABLE IF NOT EXISTS audit_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    item_id BIGINT NOT NULL,
    audit_type VARCHAR(20) NOT NULL COMMENT 'AI, RULE, MANUAL',
    audit_content TEXT COMMENT '审核的内容',
    pass BOOLEAN NOT NULL,
    reason TEXT,
    confidence INT,
    optimization_suggestion TEXT,
    auditor_id BIGINT COMMENT '人工审核时的管理员ID',
    auditor_name VARCHAR(50) COMMENT '人工审核时的管理员名称',
    created_at DATETIME NOT NULL,
    INDEX idx_audit_item_id (item_id),
    INDEX idx_audit_created_at (created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审核记录表';

