package com.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 后台 Now 观测日志新增/更新（id 为空表示新增） */
@Data
public class NowSaveDTO {
    /** 为空则新增，非空则更新 */
    private Long id;

    /** 阅读/折腾/踩坑/随笔，默认 随笔 */
    @Size(max = 30, message = "类别不能超过30个字符")
    private String category;

    @NotBlank(message = "日志内容不能为空")
    private String content;
}
