package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.entity.Article;
import com.blog.entity.StatisticsArticlePv;
import com.blog.entity.VisitorRecord;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.StatisticsArticlePvMapper;
import com.blog.mapper.VisitorRecordMapper;
import com.blog.service.IPublicDashboardService;
import com.blog.vo.MonthlyPvVO;
import com.blog.vo.PublicDashboardVO;
import com.blog.vo.PublicTopArticleVO;
import com.blog.vo.RegionCountVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 前台脱敏观测台聚合实现。
 *
 * <p>只读 statistics_article_pv / visitor_record / article；
 * 访客地域分布仅查询 ip_region 一列，绝不 SELECT ip_address / visitor / visit_time。</p>
 */
@Service
@RequiredArgsConstructor
public class PublicDashboardServiceImpl implements IPublicDashboardService {

    private static final int MONTHS = 12;
    private static final int TOP_ARTICLES = 5;
    private static final int TOP_REGIONS = 10;
    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private final ArticleMapper articleMapper;
    private final StatisticsArticlePvMapper statisticsArticlePvMapper;
    private final VisitorRecordMapper visitorRecordMapper;

    @Override
    public PublicDashboardVO getPublicDashboard() {
        PublicDashboardVO vo = new PublicDashboardVO();

        // 1. 未删除文章总阅读量 + Top 5
        List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .eq(Article::getIsDeleted, 0));
        long totalReads = 0L;
        for (Article article : articles) {
            totalReads += article.getReadNum() == null ? 0L : article.getReadNum().longValue();
        }
        vo.setTotalReads(totalReads);
        vo.setTopArticles(articles.stream()
                .sorted(Comparator.comparing(
                                (Article a) -> a.getReadNum() == null ? 0 : a.getReadNum(),
                                Comparator.reverseOrder())
                        .thenComparing(Article::getId, Comparator.reverseOrder()))
                .limit(TOP_ARTICLES)
                .map(a -> {
                    PublicTopArticleVO item = new PublicTopArticleVO();
                    item.setArticleId(a.getId());
                    item.setTitle(a.getTitle());
                    item.setReadNum(a.getReadNum());
                    item.setCreateTime(a.getCreateTime());
                    return item;
                })
                .collect(Collectors.toList()));

        // 2. PV 累计 + 最近 12 个月月度趋势（缺失月份补 0）
        List<StatisticsArticlePv> pvRows = statisticsArticlePvMapper.selectList(null);
        long totalPv = 0L;
        Map<String, Long> monthPv = new LinkedHashMap<>();
        for (StatisticsArticlePv row : pvRows) {
            long count = row.getPvCount() == null ? 0L : row.getPvCount();
            totalPv += count;
            if (row.getPvDate() != null) {
                String month = YearMonth.from(row.getPvDate()).format(MONTH_FORMATTER);
                monthPv.merge(month, count, Long::sum);
            }
        }
        vo.setTotalPv(totalPv);

        YearMonth current = YearMonth.now();
        List<MonthlyPvVO> monthlyPv = new ArrayList<>(MONTHS);
        for (int i = MONTHS - 1; i >= 0; i--) {
            String month = current.minusMonths(i).format(MONTH_FORMATTER);
            MonthlyPvVO item = new MonthlyPvVO();
            item.setMonth(month);
            item.setPv(monthPv.getOrDefault(month, 0L));
            monthlyPv.add(item);
        }
        vo.setMonthlyPv(monthlyPv);

        // 3. 访客地域分布（仅 ip_region 列，按地区名分组计数，前 10）
        List<VisitorRecord> regions = visitorRecordMapper.selectList(
                new LambdaQueryWrapper<VisitorRecord>().select(VisitorRecord::getIpRegion));
        Map<String, Long> regionCounts = new LinkedHashMap<>();
        for (VisitorRecord record : regions) {
            String region = record.getIpRegion();
            if (region == null || region.isBlank()) {
                region = "未知";
            }
            regionCounts.merge(region.trim(), 1L, Long::sum);
        }
        vo.setRegionDistribution(regionCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(TOP_REGIONS)
                .map(e -> {
                    RegionCountVO item = new RegionCountVO();
                    item.setRegion(e.getKey());
                    item.setCount(e.getValue());
                    return item;
                })
                .collect(Collectors.toList()));

        return vo;
    }
}
