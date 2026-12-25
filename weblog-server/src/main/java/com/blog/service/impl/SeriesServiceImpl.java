package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.blog.dto.ArticleSeriesDTO;
import com.blog.dto.SeriesPageDTO;
import com.blog.dto.SeriesSaveDTO;
import com.blog.entity.Article;
import com.blog.entity.Series;
import com.blog.exception.BusinessException;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.SeriesMapper;
import com.blog.service.ISeriesService;
import com.blog.vo.SeriesArticleVO;
import com.blog.vo.SeriesDetailVO;
import com.blog.vo.SeriesVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SeriesServiceImpl extends ServiceImpl<SeriesMapper, Series> implements ISeriesService {

    private final ArticleMapper articleMapper;

    @Override
    public List<SeriesVO> getFrontendSeries() {
        List<Series> series = this.list(new LambdaQueryWrapper<Series>()
                .eq(Series::getIsDeleted, 0)
                .orderByDesc(Series::getCreateTime)
                .orderByDesc(Series::getId));
        if (series.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Long> counts = loadArticleCounts();
        return series.stream().map(s -> toVO(s, counts.getOrDefault(s.getId(), 0L))).collect(Collectors.toList());
    }

    @Override
    public SeriesDetailVO getSeriesDetail(Long id) {
        Series series = this.getById(id);
        if (series == null || (series.getIsDeleted() != null && series.getIsDeleted() == 1)) {
            throw new BusinessException("系列专栏不存在");
        }
        List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .eq(Article::getIsDeleted, 0)
                .eq(Article::getSeriesId, id)
                .orderByAsc(Article::getSeriesOrder)
                .orderByAsc(Article::getCreateTime)
                .orderByAsc(Article::getId));
        List<SeriesArticleVO> articleVOs = articles.stream().map(a -> {
            SeriesArticleVO vo = new SeriesArticleVO();
            vo.setArticleId(a.getId());
            vo.setTitle(a.getTitle());
            vo.setSeriesOrder(a.getSeriesOrder());
            vo.setCreateTime(a.getCreateTime());
            return vo;
        }).collect(Collectors.toList());

        SeriesDetailVO detail = new SeriesDetailVO();
        detail.setSeries(toVO(series, (long) articleVOs.size()));
        detail.setArticles(articleVOs);
        return detail;
    }

    @Override
    public IPage<SeriesVO> pageSeries(SeriesPageDTO dto) {
        String name = dto.getName();
        LambdaQueryWrapper<Series> query = new LambdaQueryWrapper<Series>()
                .eq(Series::getIsDeleted, 0)
                .orderByDesc(Series::getCreateTime)
                .orderByDesc(Series::getId);
        if (name != null && !name.trim().isEmpty()) {
            query.like(Series::getName, name.trim());
        }
        IPage<Series> page = this.page(new Page<>(dto.getCurrent(), dto.getSize()), query);
        Map<Long, Long> counts = loadArticleCounts();
        Page<SeriesVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(page.getRecords().stream()
                .map(s -> toVO(s, counts.getOrDefault(s.getId(), 0L)))
                .collect(Collectors.toList()));
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveSeries(SeriesSaveDTO dto) {
        String name = dto.getName() == null ? "" : dto.getName().trim();
        if (name.isEmpty()) {
            throw new BusinessException("系列名称不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        Series series;
        if (dto.getId() == null) {
            series = new Series();
            series.setIsDeleted(0);
            series.setCreateTime(now);
        } else {
            series = this.getById(dto.getId());
            if (series == null || (series.getIsDeleted() != null && series.getIsDeleted() == 1)) {
                throw new BusinessException("系列专栏不存在");
            }
        }
        series.setName(name);
        series.setDescription(dto.getDescription() == null ? "" : dto.getDescription().trim());
        series.setCover(dto.getCover() == null ? "" : dto.getCover().trim());
        series.setUpdateTime(now);
        if (dto.getId() == null) {
            this.save(series);
        } else {
            this.updateById(series);
        }
        return series.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSeries(Long id) {
        Series exist = this.getById(id);
        if (exist == null || (exist.getIsDeleted() != null && exist.getIsDeleted() == 1)) {
            throw new BusinessException("系列专栏不存在");
        }
        // 仅解除文章归属，不删除文章
        List<Article> related = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .select(Article::getId)
                .eq(Article::getSeriesId, id));
        for (Article article : related) {
            // updateById 默认忽略 null 字段，必须用 LambdaUpdateWrapper 显式置 NULL
            articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                    .set(Article::getSeriesId, null)
                    .set(Article::getSeriesOrder, null)
                    .eq(Article::getId, article.getId()));
        }
        Series update = new Series();
        update.setId(id);
        update.setIsDeleted(1);
        update.setUpdateTime(LocalDateTime.now());
        this.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setArticleSeries(ArticleSeriesDTO dto) {
        Article article = articleMapper.selectById(dto.getArticleId());
        if (article == null || (article.getIsDeleted() != null && article.getIsDeleted() == 1)) {
            throw new BusinessException("文章不存在");
        }
        if (dto.getSeriesId() != null) {
            Series series = this.getById(dto.getSeriesId());
            if (series == null || (series.getIsDeleted() != null && series.getIsDeleted() == 1)) {
                throw new BusinessException("系列专栏不存在");
            }
        }
        if (dto.getSeriesId() == null) {
            // 取消归属：显式将两列置 NULL
            articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                    .set(Article::getSeriesId, null)
                    .set(Article::getSeriesOrder, null)
                    .eq(Article::getId, dto.getArticleId()));
        } else {
            articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                    .set(Article::getSeriesId, dto.getSeriesId())
                    .set(Article::getSeriesOrder, dto.getSeriesOrder())
                    .eq(Article::getId, dto.getArticleId()));
        }
    }

    /** 统计每个系列下未删除文章数（series_id 非 NULL） */
    private Map<Long, Long> loadArticleCounts() {
        List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .select(Article::getSeriesId)
                .eq(Article::getIsDeleted, 0)
                .isNotNull(Article::getSeriesId));
        return articles.stream()
                .collect(Collectors.groupingBy(Article::getSeriesId, Collectors.counting()));
    }

    private SeriesVO toVO(Series series, long articleCount) {
        SeriesVO vo = new SeriesVO();
        vo.setId(series.getId());
        vo.setName(series.getName());
        vo.setDescription(series.getDescription());
        vo.setCover(series.getCover());
        vo.setArticleCount(articleCount);
        vo.setCreateTime(series.getCreateTime());
        return vo;
    }
}
