-- 修复对话表约束，允许同一对用户为不同物品创建多个对话
USE campusdonation;

-- 删除旧的唯一约束
ALTER TABLE conversations DROP INDEX unique_user_pair;

-- 添加新的唯一约束，包含物品ID
ALTER TABLE conversations ADD UNIQUE INDEX unique_user_pair_item (user1_id, user2_id, item_id);

-- 查看修改结果
SHOW INDEX FROM conversations;
