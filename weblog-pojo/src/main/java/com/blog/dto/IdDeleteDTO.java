package com.blog.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 通用按 id 逻辑删除请求 */
@Data
public class IdDeleteDTO {
    @NotNull(message = "id不能为空")
    private Long id;
}
