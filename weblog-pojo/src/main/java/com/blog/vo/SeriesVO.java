package com.blog.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 系列专栏 VO（含文章数） */
@Data
public class SeriesVO {
    private Long id;
    private String name;
    private String description;
    private String cover;
    private Long articleCount;
    private LocalDateTime createTime;
}
