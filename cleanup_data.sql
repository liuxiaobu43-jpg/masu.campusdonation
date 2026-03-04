-- 清理所有发布的数据（保留用户基本信息）
-- 执行前请备份数据库！

USE campusdonation;

-- 禁用外键检查
SET FOREIGN_KEY_CHECKS = 0;

-- 删除私信消息
DELETE FROM message;

-- 删除私信对话
DELETE FROM conversation;

-- 删除评价
DELETE FROM rating;

-- 删除评论点赞
DELETE FROM comment_like;

-- 删除评论
DELETE FROM comment;

-- 删除认领申请
DELETE FROM claim;

-- 删除物品收藏
DELETE FROM item_favorite;

-- 删除物品点赞
DELETE FROM item_like;

-- 删除审核记录
DELETE FROM audit_record;

-- 删除举报记录
DELETE FROM report;

-- 删除物品
DELETE FROM item;

-- 重新启用外键检查
SET FOREIGN_KEY_CHECKS = 1;

-- 查看删除结果
SELECT '清理完成！' AS status;
SELECT COUNT(*) AS remaining_users FROM user;
SELECT COUNT(*) AS remaining_items FROM item;
SELECT COUNT(*) AS remaining_claims FROM claim;
SELECT COUNT(*) AS remaining_messages FROM message;
SELECT COUNT(*) AS remaining_conversations FROM conversation;
