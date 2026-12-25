package com.blog.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

/** 后台设置文章所属系列与顺序 */
@Data
public class ArticleSeriesDTO {
    @NotNull(message = "articleId不能为空")
    private Long articleId;

    /** 为空表示取消归属 */
    private Long seriesId;

    /** 系列内排序序号，>=0 */
    @PositiveOrZero(message = "seriesOrder必须>=0")
    private Integer seriesOrder;
}
