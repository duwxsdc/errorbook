package com.errorbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.errorbook.constant.ErrorStatusConstant;
import com.errorbook.context.RequestContext;
import com.errorbook.entity.ErrorQuestion;
import com.errorbook.entity.ErrorStatus;
import com.errorbook.entity.ReviewTask;
import com.errorbook.mapper.ErrorQuestionMapper;
import com.errorbook.mapper.ErrorStatusMapper;
import com.errorbook.mapper.ReviewTaskMapper;
import com.errorbook.service.HomeService;
import com.errorbook.vo.HomeSummaryVO;
import com.errorbook.vo.RecentActivityVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 首页服务实现
 * <p>聚合错题统计与最近活动，一期单用户从 RequestContext.USER_ID 取（默认 1）。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HomeServiceImpl implements HomeService {

    private final ErrorQuestionMapper questionMapper;
    private final ReviewTaskMapper reviewTaskMapper;
    private final ErrorStatusMapper statusMapper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd");
    private static final String[] WEEKDAYS = {"星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日"};

    @Override
    public HomeSummaryVO getSummary() {
        Long userId = RequestContext.USER_ID.orElse(1L);
        LocalDate today = LocalDate.now();

        HomeSummaryVO vo = new HomeSummaryVO();
        vo.setTodayDate(today.format(DATE_FMT));
        vo.setWeekday(WEEKDAYS[today.getDayOfWeek().getValue() - 1]);

        Long todayNew = questionMapper.selectCount(
                new LambdaQueryWrapper<ErrorQuestion>()
                        .eq(ErrorQuestion::getUserId, userId)
                        .eq(ErrorQuestion::getErrorTime, today)
        );
        vo.setTodayNewCount(todayNew == null ? 0L : todayNew);

        Long pendingReview = reviewTaskMapper.selectCount(
                new LambdaQueryWrapper<ReviewTask>()
                        .eq(ReviewTask::getUserId, userId)
                        .eq(ReviewTask::getStatus, "PENDING")
                        .le(ReviewTask::getReviewDate, today)
        );
        vo.setPendingReviewCount(pendingReview == null ? 0L : pendingReview);

        Long mastered = questionMapper.selectCount(
                new LambdaQueryWrapper<ErrorQuestion>()
                        .eq(ErrorQuestion::getUserId, userId)
                        .eq(ErrorQuestion::getStatusCode, ErrorStatusConstant.MASTERED)
        );
        vo.setMasteredCount(mastered == null ? 0L : mastered);

        log.info("[{}] HomeService.getSummary todayNew={} pendingReview={} mastered={}",
                RequestContext.REQUEST_ID.orElse("unknown"),
                vo.getTodayNewCount(), vo.getPendingReviewCount(), vo.getMasteredCount());
        return vo;
    }

    @Override
    public List<RecentActivityVO> getRecentActivities() {
        Long userId = RequestContext.USER_ID.orElse(1L);
        List<ErrorQuestion> questions = questionMapper.selectList(
                new LambdaQueryWrapper<ErrorQuestion>()
                        .eq(ErrorQuestion::getUserId, userId)
                        .orderByDesc(ErrorQuestion::getCreateTime)
                        .last("LIMIT 3")
        );
        if (questions == null || questions.isEmpty()) {
            return new ArrayList<>();
        }

        // 预加载状态字典，避免逐条查
        Map<String, ErrorStatus> statusMap = loadStatusMap();

        List<RecentActivityVO> result = new ArrayList<>(questions.size());
        for (ErrorQuestion q : questions) {
            RecentActivityVO vo = new RecentActivityVO();
            vo.setId(q.getId());
            vo.setTitle(q.getTitle() == null || q.getTitle().isBlank() ? "未命名错题" : q.getTitle());
            vo.setSubject(q.getSubject());
            vo.setStatusCode(q.getStatusCode());
            vo.setCreateTime(q.getCreateTime());
            ErrorStatus status = statusMap.get(q.getStatusCode());
            if (status != null) {
                vo.setTag(status.getStatusName());
                vo.setColor(status.getColor());
            } else {
                vo.setTag("新增错题");
                vo.setColor("#4CAF50");
            }
            result.add(vo);
        }
        return result;
    }

    /**
     * 加载全部状态字典，组成 statusCode -> ErrorStatus 映射
     */
    private Map<String, ErrorStatus> loadStatusMap() {
        List<ErrorStatus> all = statusMapper.selectList(null);
        Map<String, ErrorStatus> map = new HashMap<>(all == null ? 0 : all.size());
        if (all != null) {
            for (ErrorStatus s : all) {
                map.put(s.getStatusCode(), s);
            }
        }
        return map;
    }
}
