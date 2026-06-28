package com.errorbook.util;

import com.errorbook.constant.ErrorStatusConstant;
import com.errorbook.constant.ReviewPriorityConstant;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 艾宾浩斯复习曲线工具
 * <p>根据已复习轮次计算下次复习日期（1/3/7 天递进），根据状态码计算优先级。</p>
 */
@Component
public class EbbinghausUtil {

    /**
     * 计算下次复习日期
     * <ul>
     *   <li>reviewCount=0 → +1 天（首次复习）</li>
     *   <li>reviewCount=1 → +3 天</li>
     *   <li>reviewCount=2 → +7 天</li>
     *   <li>reviewCount≥3 → +7 天（巩固期）</li>
     * </ul>
     *
     * @param reviewCount 已复习轮次
     * @return 下次复习日期（基于今天）
     */
    public LocalDate calcNextReviewDate(int reviewCount) {
        int plusDays = switch (reviewCount) {
            case 0 -> 1;
            case 1 -> 3;
            case 2 -> 7;
            default -> 7; // 巩固期固定 7 天
        };
        return LocalDate.now().plusDays(plusDays);
    }

    /**
     * 计算复习优先级
     * <ul>
     *   <li>REPEAT 反复错题 → 100</li>
     *   <li>UNMASTERED 未掌握新错题且 reviewCount=0 → 70</li>
     *   <li>其他 → 50</li>
     * </ul>
     *
     * @param statusCode    错题状态码
     * @param reviewCount   已复习轮次
     * @return 优先级数值
     */
    public int calcPriority(String statusCode, int reviewCount) {
        if (ErrorStatusConstant.REPEAT.equals(statusCode)) {
            return ReviewPriorityConstant.REPEAT;
        }
        if (ErrorStatusConstant.UNMASTERED.equals(statusCode) && reviewCount == 0) {
            return ReviewPriorityConstant.NEW_UNMASTERED;
        }
        return ReviewPriorityConstant.NORMAL;
    }
}
