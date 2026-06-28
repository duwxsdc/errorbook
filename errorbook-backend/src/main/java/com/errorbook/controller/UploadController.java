package com.errorbook.controller;

import com.errorbook.common.Result;
import com.errorbook.dto.AnalyzeRequest;
import com.errorbook.service.AnalyzeService;
import com.errorbook.storage.UploadResult;
import com.errorbook.vo.AnalyzeResultVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 上传与错题分析触发控制器
 * <p>POST /api/v1/storage/upload 上传图片；POST /api/v1/questions/analyze 触发 OCR+AI 解析。</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class UploadController {

    private final AnalyzeService analyzeService;

    /**
     * 上传错题图片（仅上传，不创建错题记录）
     */
    @PostMapping("/storage/upload")
    public Result<UploadResult> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(analyzeService.upload(file), "上传成功");
    }

    /**
     * 触发错题分析：创建错题记录 + 同步 OCR + AI 解析 + 生成复习任务
     */
    @PostMapping("/questions/analyze")
    public Result<AnalyzeResultVO> analyze(@Valid @RequestBody AnalyzeRequest req) {
        return Result.ok(analyzeService.analyze(req), "分析完成");
    }
}
