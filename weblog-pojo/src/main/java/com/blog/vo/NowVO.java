package com.blog.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** Now 观测日志 VO */
@Data
public class NowVO {
    private Long id;
    private String category;
    private String content;
    private LocalDateTime createTime;
}
