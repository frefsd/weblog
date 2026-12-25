package com.blog.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 观测台最受欢迎文章条目 */
@Data
public class PublicTopArticleVO {
    private Long articleId;
    private String title;
    private Integer readNum;
    private LocalDateTime createTime;
}
