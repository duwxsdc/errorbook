package com.errorbook.service;

import com.errorbook.vo.StatsOverviewVO;
import com.errorbook.vo.SubjectDistributionVO;
import com.errorbook.vo.TrendVO;
import com.errorbook.vo.WeakPointVO;

import java.util.List;

/**
 * 统计服务接口
 * <p>提供首页统计图表数据：概览 / 学科分布 / 薄弱知识点 / 学习趋势。</p>
 */
public interface StatsService {

    /**
     * 统计概览：错题总数 / 已精通 / 掌握率 / 进步率
     */
    StatsOverviewVO getOverview();

    /**
     * 学科分布：4 学科错题数
     */
    List<SubjectDistributionVO> getSubjectDistribution();

    /**
     * 薄弱知识点 TOP10（使用 StructuredTaskScope 并行查 4 学科后合并）
     */
    List<WeakPointVO> getWeakPoints();

    /**
     * 近 7 天学习趋势（每日新增错题数）
     */
    List<TrendVO> getTrend();
}
