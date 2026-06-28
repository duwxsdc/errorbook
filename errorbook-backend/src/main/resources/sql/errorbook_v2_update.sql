-- ===================================================================
-- 小学AI错题管理系统 二期迭代 数据库更新脚本 V2
-- 基于 errorbook.sql 一期建表脚本增量更新
-- 字符集：utf8mb4
-- 更新内容：
--   1. error_question 增加归档字段 archived
--   2. error_ai_analysis 增加思考过程字段 thought_process 与模型中文名 model_display_name
--   3. stu_user 增加 JSON 配置字段 user_config（名言配置 + AI思考开关 + 个性化设置）
--   4. 补充归档相关索引
-- 执行方式：在已执行 errorbook.sql 的库上执行本脚本即可
-- ===================================================================

-- 1. error_question 表新增归档字段
ALTER TABLE `error_question`
  ADD COLUMN `archived` TINYINT NOT NULL DEFAULT 0 COMMENT '是否归档：0未归档 / 1已归档' AFTER `deleted`;

-- 归档状态索引（支持"显示已归档"开关筛选）
ALTER TABLE `error_question` ADD INDEX `idx_archived` (`archived`);

-- 2. error_ai_analysis 表新增思考过程与模型中文名字段
ALTER TABLE `error_ai_analysis`
  ADD COLUMN `thought_process` TEXT DEFAULT NULL COMMENT 'AI推理思考过程文本（开关开启时返回）' AFTER `tip`,
  ADD COLUMN `model_display_name` VARCHAR(100) DEFAULT NULL COMMENT '当前使用AI模型中文名称（前端展示用）' AFTER `model_used`;

-- 3. stu_user 表新增 JSON 配置字段（存储名言配置、AI思考开关等个性化配置）
-- MySQL 8.0 原生支持 JSON 类型，配合 StuUserConfig DTO 解析
ALTER TABLE `stu_user`
  ADD COLUMN `user_config` JSON DEFAULT NULL COMMENT '用户个性化配置JSON：名言设置、AI思考开关等' AFTER `avatar_url`;

-- 4. 为现有学生记录初始化默认 user_config（一期单用户 id=1）
-- 配置结构说明（与前端 Pinia store + MySpaceController 对齐）：
-- {
--   "showMotto": true,              // 名言总开关
--   "mottoMode": "随机",            // 模式：随机(网络名人名言) / 自定义
--   "customMottos": [],             // 自定义短句数组（最多3条）
--   "mottoFontSize": "适中",        // 字体大小：小字 / 适中
--   "mottoTextAlign": "居中",       // 文字对齐：居左 / 居中
--   "showAiThought": false          // AI思考过程全局总开关
-- }
UPDATE `stu_user`
SET `user_config` = '{"showMotto":true,"mottoMode":"随机","customMottos":[],"mottoFontSize":"适中","mottoTextAlign":"居中","showAiThought":false}'
WHERE `id` = 1 AND `user_config` IS NULL;

-- 5. 补充 error_status 字典"已复习"状态（与原型熟练度枚举对齐）
-- 原型熟练度侧边条：未掌握(红) / 已复习(黄) / 已完全掌握(绿) / 反复错题(紫)
-- 一期字典 REVIEWING 名称为"巩固中"，更新为"已复习"以匹配原型文案
UPDATE `error_status`
SET `status_name` = '已复习', `color` = 'amber'
WHERE `status_code` = 'REVIEWING';

UPDATE `error_status`
SET `status_name` = '已完全掌握', `color` = 'green'
WHERE `status_code` = 'MASTERED';

-- 6. 补充 review_task 表索引（V2规范要求）
-- ALTER TABLE `review_task` ADD INDEX `idx_review_date` (`review_date`);
-- ALTER TABLE `review_task` ADD INDEX `idx_stu_review` (`user_id`,`review_date`,`status`);

-- 脚本执行完毕
-- 验证语句：
-- DESC error_question;          -- 应包含 archived 字段
-- DESC error_ai_analysis;       -- 应包含 thought_process、model_display_name 字段
-- DESC stu_user;                -- 应包含 user_config 字段
-- SELECT id, user_config FROM stu_user WHERE id = 1;  -- 应有默认 JSON 配置
