package com.errorbook.service;

import com.errorbook.dto.BatchStatusRequest;
import com.errorbook.dto.QuestionQueryRequest;
import com.errorbook.dto.UpdateRemarkRequest;
import com.errorbook.dto.UpdateStatusRequest;
import com.errorbook.vo.PageResult;
import com.errorbook.vo.QuestionDetailVO;
import com.errorbook.vo.QuestionListVO;

import java.util.List;

/**
 * 错题服务接口
 * <p>错题详情、状态/备注更新、PDF导出、加入复习、分页查询、批量操作。</p>
 */
public interface QuestionService {

    /**
     * 错题详情（含 AI 分析 + 状态字典翻译）
     */
    QuestionDetailVO getDetail(Long id);

    /**
     * 更新错题状态（同步更新 review_task 优先级）
     */
    void updateStatus(Long id, UpdateStatusRequest req);

    /**
     * 更新错题备注
     */
    void updateRemark(Long id, UpdateRemarkRequest req);

    /**
     * 单题导出 PDF 字节
     */
    byte[] exportSinglePdf(Long id);

    /**
     * 加入复习队列（创建/激活一条 PENDING 复习任务）
     */
    void addReview(Long id);

    /**
     * 分页查询错题列表
     */
    PageResult<QuestionListVO> pageQuery(QuestionQueryRequest req);

    /**
     * 批量导出 PDF 字节
     */
    byte[] batchExportPdf(List<Long> ids);

    /**
     * 批量更新状态
     */
    void batchUpdateStatus(BatchStatusRequest req);

    /**
     * 批量删除（逻辑删除 + 同步删除存储文件）
     * <p>归档状态的错题禁止删除，需先取消归档（二期新增拦截）。</p>
     */
    void batchDelete(List<Long> ids);

    /**
     * 归档错题（二期新增）
     *
     * @param id 错题ID
     */
    void archive(Long id);

    /**
     * 取消归档（二期新增）
     *
     * @param id 错题ID
     */
    void unarchive(Long id);

    /**
     * 重试解析（三期新增）
     * 对已归档或未归档的错题重新执行 AI 解析
     *
     * @param id 错题ID
     */
    void retryAnalyze(Long id);
}
