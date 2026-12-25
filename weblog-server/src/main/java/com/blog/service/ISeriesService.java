package com.blog.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.blog.dto.ArticleSeriesDTO;
import com.blog.dto.SeriesPageDTO;
import com.blog.dto.SeriesSaveDTO;
import com.blog.vo.SeriesDetailVO;
import com.blog.vo.SeriesVO;

import java.util.List;

public interface ISeriesService {
    /** 前台系列列表（含文章数） */
    List<SeriesVO> getFrontendSeries();

    /** 前台系列详情（按 series_order ASC, create_time ASC 排序） */
    SeriesDetailVO getSeriesDetail(Long id);

    /** 后台分页 */
    IPage<SeriesVO> pageSeries(SeriesPageDTO dto);

    /** 新增或更新，返回主键 */
    Long saveSeries(SeriesSaveDTO dto);

    /** 逻辑删除系列，并把关联文章 series_id/series_order 置 NULL，不删文章 */
    void deleteSeries(Long id);

    /** 设置文章所属系列与顺序 */
    void setArticleSeries(ArticleSeriesDTO dto);
}
