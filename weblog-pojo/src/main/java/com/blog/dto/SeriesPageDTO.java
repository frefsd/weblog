package com.blog.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 后台系列专栏分页查询 */
@Data
public class SeriesPageDTO {
    @NotNull(message = "current不能为空")
    @Min(value = 1, message = "current必须>=1")
    private Long current;

    @NotNull(message = "size不能为空")
    @Min(value = 1, message = "size必须>=1")
    @Max(value = 200, message = "size不能超过200")
    private Long size;

    /** 名称模糊查询 */
    private String name;
}
