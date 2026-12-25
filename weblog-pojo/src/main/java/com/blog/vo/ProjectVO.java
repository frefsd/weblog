package com.blog.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 星图项目 VO */
@Data
public class ProjectVO {
    private Long id;
    private String name;
    private String description;
    private List<String> techStack;
    private String status;
    private String githubUrl;
    private String cover;
    private Integer sort;
    private LocalDateTime createTime;
}
