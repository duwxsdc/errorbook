package com.errorbook.controller;

import com.errorbook.common.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库补丁执行控制器（临时接口，仅用于执行补丁脚本）
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/patch")
@RequiredArgsConstructor
public class PatchController {

    private final JdbcTemplate jdbcTemplate;

    @PostMapping("/apply-v2")
    public Result<List<String>> applyPatchV2() {
        List<String> results = new ArrayList<>();
        
        // 1. error_question 表：新增 archived 归档字段
        executeSql(results, "ALTER TABLE `error_question` ADD COLUMN `archived` TINYINT DEFAULT 0");

        // 2. error_ai_analysis 表：新增多个AI分析字段
        executeSql(results, "ALTER TABLE `error_ai_analysis` ADD COLUMN `knowledge_concept` VARCHAR(500) DEFAULT NULL");
        executeSql(results, "ALTER TABLE `error_ai_analysis` ADD COLUMN `error_type` VARCHAR(50) DEFAULT NULL");
        executeSql(results, "ALTER TABLE `error_ai_analysis` ADD COLUMN `error_analysis` TEXT DEFAULT NULL");
        executeSql(results, "ALTER TABLE `error_ai_analysis` ADD COLUMN `correct_answer` TEXT DEFAULT NULL");
        executeSql(results, "ALTER TABLE `error_ai_analysis` ADD COLUMN `summary` TEXT DEFAULT NULL");
        executeSql(results, "ALTER TABLE `error_ai_analysis` ADD COLUMN `similar_questions` TEXT DEFAULT NULL");
        executeSql(results, "ALTER TABLE `error_ai_analysis` ADD COLUMN `thought_process` TEXT DEFAULT NULL");
        executeSql(results, "ALTER TABLE `error_ai_analysis` ADD COLUMN `model_display_name` VARCHAR(50) DEFAULT NULL");

        // 3. stu_user 表：新增 user_config 用户配置JSON
        executeSql(results, "ALTER TABLE `stu_user` ADD COLUMN `user_config` TEXT DEFAULT NULL");

        log.info("数据库补丁执行完成，共执行 {} 条SQL", results.size());
        return Result.ok(results, "补丁执行完成");
    }

    private void executeSql(List<String> results, String sql) {
        try {
            jdbcTemplate.execute(sql);
            results.add("✓ 成功: " + sql.substring(0, Math.min(60, sql.length())) + "...");
            log.info("补丁SQL执行成功: {}", sql);
        } catch (Exception e) {
            String msg = "✗ 失败: " + e.getMessage();
            results.add(msg);
            log.warn("补丁SQL执行失败: {} - {}", sql, e.getMessage());
        }
    }
}
