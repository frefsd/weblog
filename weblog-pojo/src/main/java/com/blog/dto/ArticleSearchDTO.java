package com.blog.dto;

import lombok.Data;

@Data
public class ArticleSearchDTO {
    /**
     * 搜索关键词
     */
    private String keyword;
    
    /**
     * 当前页码（从1开始）
     */
    private Long current = 1L;
    
    /**
     * 每页大小
     */
    private Long size = 10L;

    /**
     * 可选：按文章创建年份筛选（老前端不传即原行为）
     */
    private Integer year;

    /**
     * 可选：按分类 ID 筛选（老前端不传即原行为）
     */
    private Long categoryId;
}
