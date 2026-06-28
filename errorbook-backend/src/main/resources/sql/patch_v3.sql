-- ===================================================================
-- 补丁脚本 v3：为错题表添加年级字段
-- 执行时间：2026-06-28
-- 说明：支持错题按年级筛选
-- ===================================================================

-- 为 error_question 表添加 grade 字段
ALTER TABLE `error_question` 
ADD COLUMN `grade` VARCHAR(20) DEFAULT NULL COMMENT '年级（创建时从用户配置继承）' 
AFTER `subject`;

-- 为现有错题填充年级（从用户表获取默认年级）
UPDATE `error_question` eq
INNER JOIN `stu_user` su ON eq.user_id = su.id
SET eq.grade = su.grade
WHERE eq.grade IS NULL;

-- 添加索引优化查询性能
CREATE INDEX idx_grade ON `error_question`(`grade`);
