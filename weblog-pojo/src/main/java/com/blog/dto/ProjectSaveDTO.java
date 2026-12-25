package com.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** 后台星图项目新增/更新（id 为空表示新增） */
@Data
public class ProjectSaveDTO {
    /** 为空则新增，非空则更新 */
    private Long id;

    @NotBlank(message = "项目名称不能为空")
    @Size(max = 120, message = "项目名称不能超过120个字符")
    private String name;

    @Size(max = 500, message = "项目简介不能超过500个字符")
    private String description;

    /** 技术栈列表，后端统一存为逗号串、输出 List<String> */
    private List<String> techStack;

    /** developing/maintained/completed/archived，默认 developing */
    private String status;

    @Size(max = 300, message = "GitHub 链接不能超过300个字符")
    private String githubUrl;

    @Size(max = 300, message = "封面地址不能超过300个字符")
    private String cover;

    /** 排序值（升序），默认 0 */
    private Integer sort;
}
