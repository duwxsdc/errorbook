package com.errorbook.service.impl;

import com.errorbook.common.BizException;
import com.errorbook.constant.ErrorStatusConstant;
import com.errorbook.context.RequestContext;
import com.errorbook.dto.AnalyzeRequest;
import com.errorbook.entity.ErrorQuestion;
import com.errorbook.mapper.ErrorQuestionMapper;
import com.errorbook.service.AiAnalysisService;
import com.errorbook.service.AnalyzeService;
import com.errorbook.storage.StorageService;
import com.errorbook.storage.UploadResult;
import com.errorbook.vo.AnalyzeResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

/**
 * 错题上传与分析触发服务实现
 * <p>流程：upload 仅上传图片；analyze 创建错题记录后调用 AiAnalysisService 完整执行 OCR + AI 解析。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyzeServiceImpl implements AnalyzeService {

    private final StorageService storageService;
    private final ErrorQuestionMapper questionMapper;
    private final AiAnalysisService aiAnalysisService;

    @Override
    public UploadResult upload(MultipartFile file) {
        long start = System.currentTimeMillis();
        UploadResult result = storageService.uploadFile(file);
        log.info("[{}] AnalyzeService.upload fileKey={} 耗时 {}ms",
                RequestContext.REQUEST_ID.orElse("unknown"),
                result.getFileKey(), System.currentTimeMillis() - start);
        return result;
    }

    @Override
    public AnalyzeResultVO analyze(AnalyzeRequest req) {
        long start = System.currentTimeMillis();
        Long userId = RequestContext.USER_ID.orElse(1L);

        // 1. 创建错题记录（初始状态 UNMASTERED）
        ErrorQuestion q = new ErrorQuestion();
        q.setUserId(userId);
        q.setFileKey(req.getFileKey());
        q.setImageUrl(storageService.getAccessUrl(req.getFileKey()));
        q.setSubject(req.getSubject());
        q.setScenario(req.getScenario());
        q.setStatusCode(ErrorStatusConstant.UNMASTERED);
        q.setErrorTime(LocalDate.now());
        q.setTitle("待解析");
        q.setOcrText("");
        questionMapper.insert(q);
        log.info("[{}] AnalyzeService.analyze 创建错题记录 questionId={}",
                RequestContext.REQUEST_ID.orElse("unknown"), q.getId());

        // 2. 触发 AI 分析（同步执行：OCR + AI 解析 + 入库 + 生成复习任务）
        try {
            aiAnalysisService.analyzeQuestion(q.getId());
        } catch (Exception e) {
            // AI 解析失败不阻断错题创建，用户可后续重新分析
            log.error("[{}] 错题 {} AI 分析失败: {}",
                    RequestContext.REQUEST_ID.orElse("unknown"), q.getId(), e.getMessage(), e);
            throw new BizException("AI 分析失败: " + e.getMessage()
                    + "。错题已保存，请稍后重试解析。");
        }

        log.info("[{}] AnalyzeService.analyze 完成 questionId={} 总耗时 {}ms",
                RequestContext.REQUEST_ID.orElse("unknown"), q.getId(), System.currentTimeMillis() - start);
        return new AnalyzeResultVO(q.getId());
    }
}
