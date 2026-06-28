package com.errorbook.service;

import com.errorbook.dto.MarkReviewRequest;
import com.errorbook.vo.ReviewTaskVO;

import java.util.List;

/**
 * 复习任务服务接口
 * <p>艾宾浩斯复习曲线：今日复习列表 + 标记复习结果（触发下一轮日期与状态变更）。</p>
 */
public interface ReviewService {

    /**
     * 获取今日待复习任务列表（按优先级降序、复习日期升序）
     */
    List<ReviewTaskVO> getTodayTasks();

    /**
     * 标记复习结果
     * <ul>
     *   <li>UNDERSTOOD 已掌握 → 任务 DONE，错题状态变 MASTERED</li>
     *   <li>STILL_NOT 仍不会 → 错题状态变 REPEAT，重新调度下次复习日期</li>
     * </ul>
     *
     * @param taskId 复习任务ID
     * @param req    复习结果
     */
    void markReview(Long taskId, MarkReviewRequest req);
}
