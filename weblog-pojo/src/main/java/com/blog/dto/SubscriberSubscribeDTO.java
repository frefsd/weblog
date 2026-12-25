package com.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 匿名邮件订阅请求 */
@Data
public class SubscriberSubscribeDTO {
    @NotBlank(message = "邮箱不能为空")
    @Size(max = 255, message = "邮箱长度不能超过255个字符")
    private String email;
}
