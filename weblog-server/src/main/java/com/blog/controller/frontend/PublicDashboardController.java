package com.blog.controller.frontend;

import com.blog.result.Result;
import com.blog.service.IPublicDashboardService;
import com.blog.vo.PublicDashboardVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "前台脱敏观测台接口", description = "展示脱敏后的总阅读量、月度PV、热门文章与访客地域分布")
@RestController
@RequiredArgsConstructor
@RequestMapping("/dashboard")
public class PublicDashboardController {

    private final IPublicDashboardService publicDashboardService;

    @Operation(summary = "获取脱敏观测台聚合数据")
    @PostMapping("/public")
    public Result<PublicDashboardVO> getPublicDashboard() {
        return Result.ok(publicDashboardService.getPublicDashboard());
    }
}
