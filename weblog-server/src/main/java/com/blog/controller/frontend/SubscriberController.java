package com.blog.controller.frontend;

import com.blog.dto.SubscriberSubscribeDTO;
import com.blog.exception.BusinessException;
import com.blog.result.Result;
import com.blog.service.ISubscriberService;
import com.blog.utils.IpUtil;
import com.blog.utils.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "前台邮件订阅接口", description = "匿名订阅与令牌退订")
@RestController
@RequiredArgsConstructor
@RequestMapping("/subscriber")
public class SubscriberController {

    /** 5 次 / 10 分钟 / IP，防止订阅接口被刷 */
    private static final int MAX_SUBSCRIBE_PER_WINDOW = 5;
    private static final long SUBSCRIBE_WINDOW_MS = 10 * 60 * 1000L;
    private static final String RATE_LIMIT_PREFIX = "subscriber:subscribe:";

    private final ISubscriberService subscriberService;
    private final RateLimiter rateLimiter;

    @Operation(summary = "匿名订阅新文章通知")
    @PostMapping("/subscribe")
    public Result<Void> subscribe(@Valid @RequestBody SubscriberSubscribeDTO dto, HttpServletRequest request) {
        String ip = IpUtil.getClientIp(request);
        if (!rateLimiter.tryAcquire(RATE_LIMIT_PREFIX + ip, MAX_SUBSCRIBE_PER_WINDOW, SUBSCRIBE_WINDOW_MS)) {
            return Result.fail("订阅操作过于频繁，请稍后再试");
        }
        subscriberService.subscribe(dto);
        return Result.ok();
    }

    @Operation(summary = "按令牌退订（GET 链接，兼容 POST）")
    @GetMapping(value = "/unsubscribe", produces = MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
    public String unsubscribeGet(@RequestParam(value = "token", required = false) String token) {
        if (!subscriberService.unsubscribeByToken(token)) {
            throw new BusinessException("退订链接无效或已退订");
        }
        return "<!doctype html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">"
                + "<title>退订成功 - WeBlog</title></head><body>"
                + "<h2>退订成功</h2><p>您已取消新文章邮件通知，后续不会再收到邮件。</p>"
                + "</body></html>";
    }

    @Operation(summary = "按令牌退订（POST 兼容）")
    @PostMapping("/unsubscribe")
    public Result<Void> unsubscribePost(@RequestBody(required = false) UnsubscribeDTO dto) {
        if (dto == null || !subscriberService.unsubscribeByToken(dto.getToken())) {
            throw new BusinessException("退订链接无效或已退订");
        }
        return Result.ok();
    }

    @lombok.Data
    public static class UnsubscribeDTO {
        private String token;
    }
}
