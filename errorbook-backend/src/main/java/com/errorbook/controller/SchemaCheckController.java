package com.errorbook.controller;

import com.errorbook.common.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

/**
 * 数据库结构检查控制器（临时接口）
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/schema")
@RequiredArgsConstructor
public class SchemaCheckController {

    private final JdbcTemplate jdbcTemplate;

    @GetMapping("/check")
    public Result<Map<String, Object>> checkSchema() {
        Map<String, Object> result = new LinkedHashMap<>();
        
        // 1. 查询 error_question 表结构
        List<Map<String, Object>> errorQuestionColumns = jdbcTemplate.queryForList(
            "SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_COMMENT " +
            "FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'errorbook' AND TABLE_NAME = 'error_question' " +
            "ORDER BY ORDINAL_POSITION"
        );
        result.put("error_question", errorQuestionColumns);
        
        // 2. 查询 error_ai_analysis 表结构
        List<Map<String, Object>> errorAiAnalysisColumns = jdbcTemplate.queryForList(
            "SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_COMMENT " +
            "FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'errorbook' AND TABLE_NAME = 'error_ai_analysis' " +
            "ORDER BY ORDINAL_POSITION"
        );
        result.put("error_ai_analysis", errorAiAnalysisColumns);
        
        // 3. 查询 stu_user 表结构
        List<Map<String, Object>> stuUserColumns = jdbcTemplate.queryForList(
            "SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_COMMENT " +
            "FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'errorbook' AND TABLE_NAME = 'stu_user' " +
            "ORDER BY ORDINAL_POSITION"
        );
        result.put("stu_user", stuUserColumns);
        
        // 4. 查询 error_status 表结构
        List<Map<String, Object>> errorStatusColumns = jdbcTemplate.queryForList(
            "SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_COMMENT " +
            "FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'errorbook' AND TABLE_NAME = 'error_status' " +
            "ORDER BY ORDINAL_POSITION"
        );
        result.put("error_status", errorStatusColumns);
        
        // 5. 查询 review_task 表结构
        List<Map<String, Object>> reviewTaskColumns = jdbcTemplate.queryForList(
            "SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_COMMENT " +
            "FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'errorbook' AND TABLE_NAME = 'review_task' " +
            "ORDER BY ORDINAL_POSITION"
        );
        result.put("review_task", reviewTaskColumns);
        
        // 6. 查询 knowledge_dict 表结构
        List<Map<String, Object>> knowledgeDictColumns = jdbcTemplate.queryForList(
            "SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_COMMENT " +
            "FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'errorbook' AND TABLE_NAME = 'knowledge_dict' " +
            "ORDER BY ORDINAL_POSITION"
        );
        result.put("knowledge_dict", knowledgeDictColumns);
        
        // 7. 查询 study_stat_day 表结构
        List<Map<String, Object>> studyStatDayColumns = jdbcTemplate.queryForList(
            "SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_COMMENT " +
            "FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'errorbook' AND TABLE_NAME = 'study_stat_day' " +
            "ORDER BY ORDINAL_POSITION"
        );
        result.put("study_stat_day", studyStatDayColumns);
        
        return Result.ok(result, "数据库结构检查完成");
    }
}
