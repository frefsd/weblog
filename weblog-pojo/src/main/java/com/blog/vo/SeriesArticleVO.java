package com.blog.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 系列内文章条目 VO */
@Data
public class SeriesArticleVO {
    private Long articleId;
    private String title;
    private Integer seriesOrder;
    private LocalDateTime createTime;
}
