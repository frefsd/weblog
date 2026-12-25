package com.blog.vo;

import lombok.Data;

import java.util.List;

/** 系列详情 VO：系列信息 + 按学习路径排序的文章列表 */
@Data
public class SeriesDetailVO {
    private SeriesVO series;
    private List<SeriesArticleVO> articles;
}
