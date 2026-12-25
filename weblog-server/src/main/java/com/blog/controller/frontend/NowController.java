package com.blog.controller.frontend;

import com.blog.result.Result;
import com.blog.service.INowService;
import com.blog.vo.NowVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "前台 Now 观测日志接口", description = "用于展示博主近期动态")
@RestController
@RequiredArgsConstructor
@RequestMapping("/now")
public class NowController {

    private final INowService nowService;

    @Operation(summary = "获取最近 20 条观测日志")
    @PostMapping("/list")
    public Result<List<NowVO>> getRecentEntries() {
        return Result.ok(nowService.getRecentEntries());
    }
}
