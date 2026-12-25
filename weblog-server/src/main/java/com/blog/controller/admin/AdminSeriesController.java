package com.blog.controller.admin;

import com.blog.dto.IdDeleteDTO;
import com.blog.dto.SeriesPageDTO;
import com.blog.dto.SeriesSaveDTO;
import com.blog.result.PageResult;
import com.blog.result.Result;
import com.blog.service.ISeriesService;
import com.blog.vo.SeriesVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台系列专栏接口", description = "用于系列专栏的后台增改删查")
@RequiredArgsConstructor
@RestController
@RequestMapping("/admin/series")
public class AdminSeriesController {

    private final ISeriesService seriesService;

    @Operation(summary = "分页查询系列专栏")
    @PostMapping("/list")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PageResult<SeriesVO>> getSeriesList(@Valid @RequestBody SeriesPageDTO dto) {
        return Result.page(seriesService.pageSeries(dto));
    }

    @Operation(summary = "新增或更新系列专栏")
    @PostMapping("/save")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Long> saveSeries(@Valid @RequestBody SeriesSaveDTO dto) {
        return Result.ok(seriesService.saveSeries(dto));
    }

    @Operation(summary = "逻辑删除系列专栏（不删文章）")
    @PostMapping("/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteSeries(@Valid @RequestBody IdDeleteDTO dto) {
        seriesService.deleteSeries(dto.getId());
        return Result.ok();
    }
}
