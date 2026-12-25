package com.blog.controller.admin;

import com.blog.dto.IdDeleteDTO;
import com.blog.dto.NowPageDTO;
import com.blog.dto.NowSaveDTO;
import com.blog.result.PageResult;
import com.blog.result.Result;
import com.blog.service.INowService;
import com.blog.vo.NowVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台 Now 观测日志接口", description = "用于观测日志的后台增改删查")
@RequiredArgsConstructor
@RestController
@RequestMapping("/admin/now")
public class AdminNowController {

    private final INowService nowService;

    @Operation(summary = "分页查询观测日志")
    @PostMapping("/list")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PageResult<NowVO>> getNowList(@Valid @RequestBody NowPageDTO dto) {
        return Result.page(nowService.pageEntries(dto));
    }

    @Operation(summary = "新增或更新观测日志")
    @PostMapping("/save")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Long> saveEntry(@Valid @RequestBody NowSaveDTO dto) {
        return Result.ok(nowService.saveEntry(dto));
    }

    @Operation(summary = "逻辑删除观测日志")
    @PostMapping("/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteEntry(@Valid @RequestBody IdDeleteDTO dto) {
        nowService.deleteEntry(dto.getId());
        return Result.ok();
    }
}
