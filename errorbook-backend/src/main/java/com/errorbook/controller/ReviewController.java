package com.errorbook.controller;

import com.errorbook.common.Result;
import com.errorbook.dto.MarkReviewRequest;
import com.errorbook.service.ReviewService;
import com.errorbook.vo.ReviewTaskVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 复习任务控制器
 * <p>对外暴露 GET /api/v1/review/today 与 PUT /api/v1/review/{taskId}/mark。</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/review")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    /**
     * 获取今日待复习任务列表
     */
    @GetMapping("/today")
    public Result<List<ReviewTaskVO>> today() {
        return Result.ok(reviewService.getTodayTasks());
    }

    /**
     * 标记复习结果（UNDERSTOOD 已掌握 / STILL_NOT 仍不会）
     */
    @PutMapping("/{taskId}/mark")
    public Result<Void> mark(@PathVariable Long taskId, @Valid @RequestBody MarkReviewRequest req) {
        reviewService.markReview(taskId, req);
        return Result.ok(null, "复习结果已标记");
    }
}
