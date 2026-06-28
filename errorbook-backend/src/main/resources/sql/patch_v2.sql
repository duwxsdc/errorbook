-- ===================================================================
-- 小学AI错题管理系统 二期补充脚本（patch_v2.sql）
-- 用途：补齐实体类新增但建表脚本遗漏的字段
-- 数据库：117.72.217.43:3306/errorbook
-- ===================================================================

-- 1. error_question 表：新增 archived 归档字段
ALTER TABLE `error_question` ADD COLUMN `archived` TINYINT DEFAULT 0 COMMENT '是否归档：0未归档/1已归档';

-- 2. error_ai_analysis 表：新增多个AI分析字段
ALTER TABLE `error_ai_analysis` ADD COLUMN `knowledge_concept` VARCHAR(500) DEFAULT NULL COMMENT '知识点核心概念解释';
ALTER TABLE `error_ai_analysis` ADD COLUMN `error_type` VARCHAR(50) DEFAULT NULL COMMENT '错误类型';
ALTER TABLE `error_ai_analysis` ADD COLUMN `error_analysis` TEXT COMMENT '错误详细分析';
ALTER TABLE `error_ai_analysis` ADD COLUMN `correct_answer` TEXT COMMENT '正确答案';
ALTER TABLE `error_ai_analysis` ADD COLUMN `summary` TEXT COMMENT '解题思路总结和方法归纳（举一反三）';
ALTER TABLE `error_ai_analysis` ADD COLUMN `similar_questions` TEXT COMMENT '类似练习题JSON数组';
ALTER TABLE `error_ai_analysis` ADD COLUMN `thought_process` TEXT COMMENT 'AI推理思考过程';
ALTER TABLE `error_ai_analysis` ADD COLUMN `model_display_name` VARCHAR(100) DEFAULT NULL COMMENT '模型中文展示名';

-- 3. stu_user 表：新增 user_config 用户配置JSON
ALTER TABLE `stu_user` ADD COLUMN `user_config` JSON DEFAULT NULL COMMENT '用户个性化配置JSON（名言设置、AI思考开关等）';
