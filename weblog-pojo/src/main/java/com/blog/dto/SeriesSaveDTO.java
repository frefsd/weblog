package com.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 后台系列专栏新增/更新（id 为空表示新增） */
@Data
public class SeriesSaveDTO {
    /** 为空则新增，非空则更新 */
    private Long id;

    @NotBlank(message = "系列名称不能为空")
    @Size(max = 120, message = "系列名称不能超过120个字符")
    private String name;

    @Size(max = 500, message = "系列简介不能超过500个字符")
    private String description;

    @Size(max = 300, message = "封面地址不能超过300个字符")
    private String cover;
}
