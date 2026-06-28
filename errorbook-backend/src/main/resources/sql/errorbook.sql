-- ===================================================================
-- 小学AI错题管理系统 一期 数据库建表脚本
-- 数据库：MySQL 8.0  字符集：utf8mb4
-- 一期单用户模式：stu_user 仅存一条默认记录(id=1, name='小明', grade='三年级')
-- 所有业务表 user_id 默认关联 1
-- ===================================================================

-- 1. 学生用户表（一期单用户）
CREATE TABLE IF NOT EXISTS `stu_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(50) NOT NULL COMMENT '学生姓名',
  `grade` VARCHAR(20) NOT NULL COMMENT '年级',
  `avatar_url` VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
  `user_config` JSON DEFAULT NULL COMMENT '用户个性化配置JSON（名言设置、AI思考开关等）',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生用户表';
INSERT INTO `stu_user`(`id`,`name`,`grade`,`avatar_url`) VALUES (1,'杜博容','三年级','/file/local/avatar.jpg') ON DUPLICATE KEY UPDATE `name`=`name`;

-- 2. 错题表
CREATE TABLE IF NOT EXISTS `error_question` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL DEFAULT 1 COMMENT '学生ID',
  `file_key` VARCHAR(255) NOT NULL COMMENT '存储文件标识(本地相对路径/MinIO objectKey)',
  `image_url` VARCHAR(500) DEFAULT NULL COMMENT '可访问URL(冗余,便于前端直显)',
  `ocr_text` TEXT COMMENT 'OCR识别题干文本',
  `title` VARCHAR(255) DEFAULT NULL COMMENT '错题标题(从内容提取或AI生成)',
  `subject` VARCHAR(20) NOT NULL COMMENT '学科: 语文/数学/英语/科学',
  `grade` VARCHAR(20) DEFAULT NULL COMMENT '年级（创建时从用户配置继承）',
  `scenario` VARCHAR(30) DEFAULT NULL COMMENT '场景: 日常作业/单元试卷/随堂练习',
  `error_type` VARCHAR(50) DEFAULT NULL COMMENT '错误类型(粗心计算/概念不清/审题失误/思路缺失)',
  `status_code` VARCHAR(20) NOT NULL DEFAULT 'UNMASTERED' COMMENT '状态码: UNMASTERED/REVIEWING/MASTERED/REPEAT',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `error_time` DATE DEFAULT NULL COMMENT '错题发生日期',
  `archived` TINYINT DEFAULT 0 COMMENT '是否归档：0未归档/1已归档',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_user_subject` (`user_id`,`subject`),
  KEY `idx_status` (`status_code`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='错题表';

-- 3. AI分析结果表
CREATE TABLE IF NOT EXISTS `error_ai_analysis` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `question_id` BIGINT NOT NULL,
  `knowledge` VARCHAR(200) NOT NULL COMMENT '知识点名称',
  `knowledge_concept` VARCHAR(500) DEFAULT NULL COMMENT '知识点核心概念解释',
  `error_type` VARCHAR(50) DEFAULT NULL COMMENT '错误类型',
  `error_root_cause` VARCHAR(500) DEFAULT NULL COMMENT '错误根源',
  `error_analysis` TEXT COMMENT '错误详细分析',
  `correct_answer` TEXT COMMENT '正确答案',
  `solve_steps` TEXT COMMENT '解题步骤JSON数组',
  `tip` VARCHAR(500) DEFAULT NULL COMMENT '易错提醒',
  `summary` TEXT COMMENT '解题思路总结和方法归纳（举一反三）',
  `similar_questions` TEXT COMMENT '类似练习题JSON数组',
  `thought_process` TEXT COMMENT 'AI推理思考过程',
  `model_used` VARCHAR(50) NOT NULL COMMENT '使用的AI模型',
  `model_display_name` VARCHAR(100) DEFAULT NULL COMMENT '模型中文展示名',
  `ocr_raw` TEXT COMMENT 'OCR原始返回',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_question_id` (`question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI分析结果表';

-- 4. 错题状态字典表
CREATE TABLE IF NOT EXISTS `error_status` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `status_code` VARCHAR(20) NOT NULL,
  `status_name` VARCHAR(30) NOT NULL COMMENT '未掌握/巩固中/已精通/反复错题',
  `color` VARCHAR(20) DEFAULT NULL COMMENT '展示颜色',
  `sort` INT DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_status_code` (`status_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='错题状态字典';
INSERT INTO `error_status`(`status_code`,`status_name`,`color`,`sort`) VALUES
('UNMASTERED','未掌握','gray',1),('REVIEWING','巩固中','orange',2),('MASTERED','已精通','green',3),('REPEAT','反复错题','red',4)
ON DUPLICATE KEY UPDATE `status_name`=VALUES(`status_name`);

-- 5. 复习任务表（艾宾浩斯1/3/7天）
CREATE TABLE IF NOT EXISTS `review_task` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `question_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL DEFAULT 1,
  `review_date` DATE NOT NULL COMMENT '本次应复习日期',
  `review_count` INT NOT NULL DEFAULT 0 COMMENT '已复习轮次',
  `next_review_date` DATE DEFAULT NULL COMMENT '下次复习日期',
  `priority` INT DEFAULT 50 COMMENT '优先级: 反复错题100>未掌握新错题70>普通50',
  `last_result` VARCHAR(20) DEFAULT NULL COMMENT '上次标记: UNDERSTOOD/STILL_NOT',
  `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/DONE',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_user_date` (`user_id`,`review_date`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='复习任务表';

-- 6. 知识点字典表
CREATE TABLE IF NOT EXISTS `knowledge_dict` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `subject` VARCHAR(20) NOT NULL,
  `knowledge_name` VARCHAR(100) NOT NULL,
  `grade` VARCHAR(20) DEFAULT NULL,
  `chapter` VARCHAR(100) DEFAULT NULL,
  `parent_id` BIGINT DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_subject` (`subject`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点字典';
INSERT INTO `knowledge_dict`(`subject`,`knowledge_name`,`grade`,`chapter`) VALUES
('数学','周长计算','三年级','几何与测量'),('数学','分数加减法','三年级','分数'),
('语文','古诗鉴赏','三年级','古诗词'),('英语','一般现在时','三年级','时态'),
('科学','光合作用','三年级','生命科学');

-- 7. 每日学习统计表
CREATE TABLE IF NOT EXISTS `study_stat_day` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL DEFAULT 1,
  `stat_date` DATE NOT NULL,
  `new_count` INT DEFAULT 0 COMMENT '当日新增错题',
  `mastered_count` INT DEFAULT 0 COMMENT '当日已掌握',
  `review_count` INT DEFAULT 0 COMMENT '当日复习数',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_date` (`user_id`,`stat_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日学习统计';
