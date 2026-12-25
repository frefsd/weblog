package com.blog.vo;

import lombok.Data;

import java.util.List;

/** 前台脱敏博客观测台聚合数据 */
@Data
public class PublicDashboardVO {
    /** 未删除文章 read_num 之和 */
    private Long totalReads;
    /** statistics_article_pv.pv_count 之和 */
    private Long totalPv;
    /** 最近 12 个月 PV 趋势（缺失月份补 0） */
    private List<MonthlyPvVO> monthlyPv;
    /** 按 read_num 降序前 5 篇文章 */
    private List<PublicTopArticleVO> topArticles;
    /** 访客地域分布前 10（仅地区名+计数） */
    private List<RegionCountVO> regionDistribution;
}
