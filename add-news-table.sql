-- 在现有数据库中添加新闻表
USE campusdonation;

-- 新闻表
CREATE TABLE IF NOT EXISTS news (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    cover_image VARCHAR(255),
    author_id BIGINT NOT NULL,
    view_count INT DEFAULT 0,
    is_published BOOLEAN DEFAULT FALSE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (author_id) REFERENCES users(id)
);

-- 插入测试新闻
INSERT INTO news (title, content, author_id, is_published) VALUES
('校园捐赠活动启动', '<p>我校启动校园闲置物品捐赠活动，欢迎广大师生积极参与</p>', 1, TRUE),
('捐赠流程说明', '<p>捐赠流程：1. 登录系统 2. 发布物品 3. 等待认领</p>', 1, TRUE);
