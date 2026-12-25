package com.blog.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 前台系列详情查询 */
@Data
public class SeriesDetailDTO {
    @NotNull(message = "id不能为空")
    private Long id;
}
