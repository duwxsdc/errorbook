package com.errorbook.controller;

import com.errorbook.common.Result;
import com.errorbook.dto.BatchDeleteRequest;
import com.errorbook.dto.BatchExportRequest;
import com.errorbook.dto.BatchStatusRequest;
import com.errorbook.dto.QuestionQueryRequest;
import com.errorbook.dto.UpdateRemarkRequest;
import com.errorbook.dto.UpdateStatusRequest;
import com.errorbook.service.QuestionService;
import com.errorbook.vo.PageResult;
import com.errorbook.vo.QuestionDetailVO;
import com.errorbook.vo.QuestionListVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 错题控制器
 * <p>对外暴露 /api/v1/questions 下的详情、状态变更、备注、PDF 导出、加入复习、分页、批量操作接口。</p>
 * <p>注意：@GetMapping("/{id:[0-9]+}") 限定数字 ID，避免与 /batch/* 路径冲突。</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    /**
     * 错题详情（含 AI 分析 + 状态字典）
     */
    @GetMapping("/{id:[0-9]+}")
    public Result<QuestionDetailVO> detail(@PathVariable Long id) {
        return Result.ok(questionService.getDetail(id));
    }

    /**
     * 更新错题状态
     */
    @PutMapping("/{id:[0-9]+}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateStatusRequest req) {
        questionService.updateStatus(id, req);
        return Result.ok(null, "状态已更新");
    }

    /**
     * 更新错题备注
     */
    @PutMapping("/{id:[0-9]+}/remark")
    public Result<Void> updateRemark(@PathVariable Long id, @RequestBody UpdateRemarkRequest req) {
        questionService.updateRemark(id, req);
        return Result.ok(null, "备注已更新");
    }

    /**
     * 单题导出 PDF
     */
    @PostMapping("/{id:[0-9]+}/export-pdf")
    public ResponseEntity<byte[]> exportSinglePdf(@PathVariable Long id) {
        byte[] pdf = questionService.exportSinglePdf(id);
        return pdfResponse(pdf, "error-question-" + id + ".pdf");
    }

    /**
     * 加入复习队列
     */
    @PostMapping("/{id:[0-9]+}/add-review")
    public Result<Void> addReview(@PathVariable Long id) {
        questionService.addReview(id);
        return Result.ok(null, "已加入复习队列");
    }

    /**
     * 归档错题（二期新增）
     */
    @PutMapping("/{id:[0-9]+}/archive")
    public Result<Void> archive(@PathVariable Long id) {
        questionService.archive(id);
        return Result.ok(null, "已归档");
    }

    /**
     * 取消归档（二期新增）
     */
    @PutMapping("/{id:[0-9]+}/unarchive")
    public Result<Void> unarchive(@PathVariable Long id) {
        questionService.unarchive(id);
        return Result.ok(null, "已取消归档");
    }

    /**
     * 重试解析（三期新增）
     * 对已归档或未归档的错题重新执行 AI 解析
     */
    @PostMapping("/{id:[0-9]+}/retry-analyze")
    public Result<Void> retryAnalyze(@PathVariable Long id) {
        questionService.retryAnalyze(id);
        return Result.ok(null, "解析已触发，请稍后刷新查看结果");
    }

    /**
     * 错题分页查询
     */
    @GetMapping
    public Result<PageResult<QuestionListVO>> pageQuery(QuestionQueryRequest req) {
        return Result.ok(questionService.pageQuery(req));
    }

    /**
     * 批量导出 PDF
     */
    @PostMapping("/batch/export-pdf")
    public ResponseEntity<byte[]> batchExportPdf(@RequestBody BatchExportRequest req) {
        byte[] pdf = questionService.batchExportPdf(req.getIds());
        return pdfResponse(pdf, "error-questions-batch.pdf");
    }

    /**
     * 批量更新状态
     */
    @PutMapping("/batch/status")
    public Result<Void> batchUpdateStatus(@Valid @RequestBody BatchStatusRequest req) {
        questionService.batchUpdateStatus(req);
        return Result.ok(null, "批量更新成功");
    }

    /**
     * 批量删除
     */
    @DeleteMapping("/batch")
    public Result<Void> batchDelete(@Valid @RequestBody BatchDeleteRequest req) {
        questionService.batchDelete(req.getIds());
        return Result.ok(null, "批量删除成功");
    }

    /**
     * 构造 PDF 响应（attachment 下载 + URL 编码文件名避免中文乱码）
     */
    private ResponseEntity<byte[]> pdfResponse(byte[] pdf, String filename) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded);
        headers.setContentLength(pdf.length);
        return ResponseEntity.ok().headers(headers).body(pdf);
    }
}
