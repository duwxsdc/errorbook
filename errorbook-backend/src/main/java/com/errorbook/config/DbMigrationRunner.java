package com.errorbook.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 启动时自动执行数据库迁移，确保表结构与实体一致
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DbMigrationRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        try {
            // 1. 检查 error_question 表是否有 grade 列
            var cols = jdbcTemplate.queryForList(
                    "SHOW COLUMNS FROM error_question LIKE 'grade'");
            if (cols.isEmpty()) {
                jdbcTemplate.execute(
                        "ALTER TABLE error_question ADD COLUMN grade VARCHAR(20) DEFAULT NULL COMMENT '年级（创建时从用户配置继承）' AFTER subject");
                log.info("[迁移] error_question 表添加 grade 列成功");
            } else {
                log.info("[迁移] error_question.grade 列已存在，跳过");
            }

            // 2. 更新学生姓名为杜博容（如果当前是小明）
            jdbcTemplate.update(
                    "UPDATE stu_user SET name = '杜博容' WHERE id = 1 AND name = '小明'");
            log.info("[迁移] 更新学生姓名为杜博容");

            // 3. 设置默认头像路径
            jdbcTemplate.update(
                    "UPDATE stu_user SET avatar_url = '/file/local/avatar.jpg' WHERE id = 1 AND (avatar_url IS NULL OR avatar_url = '')");
            log.info("[迁移] 设置默认头像路径");

            // 4. 修复历史AI分析记录中的模型显示名称（京东→阿里云百炼）
            int updated = jdbcTemplate.update(
                    "UPDATE error_ai_analysis SET model_display_name = '阿里云百炼' WHERE model_display_name LIKE '%京东%'");
            log.info("[迁移] 修复AI模型显示名称，更新{}条记录", updated);

        } catch (Exception e) {
            log.warn("[迁移] 自动迁移失败: {}", e.getMessage());
        }
    }
}
