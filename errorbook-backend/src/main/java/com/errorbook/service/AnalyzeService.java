package com.errorbook.service;

import com.errorbook.dto.AnalyzeRequest;
import com.errorbook.storage.UploadResult;
import com.errorbook.vo.AnalyzeResultVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 错题上传与分析触发服务接口
 * <p>统一封装上传文件 + 创建错题记录 + 触发 AI 解析 的入口流程。</p>
 */
public interface AnalyzeService {

    /**
     * 上传错题图片（仅上传到存储，不创建错题记录）
     *
     * @param file 前端上传的 MultipartFile
     * @return 上传结果（含 fileKey 与可访问URL）
     */
    UploadResult upload(MultipartFile file);

    /**
     * 触发错题分析：创建错题记录（初始状态 UNMASTERED）→ 同步执行 OCR + AI 解析
     *
     * @param req 分析请求（fileKey / subject / scenario）
     * @return 新建错题ID
     */
    AnalyzeResultVO analyze(AnalyzeRequest req);
}
