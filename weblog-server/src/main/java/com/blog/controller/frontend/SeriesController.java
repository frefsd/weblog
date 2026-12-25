package com.blog.controller.frontend;

import com.blog.dto.SeriesDetailDTO;
import com.blog.result.Result;
import com.blog.service.ISeriesService;
import com.blog.vo.SeriesDetailVO;
import com.blog.vo.SeriesVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "前台系列专栏接口", description = "用于按学习路径组织文章")
@RestController
@RequiredArgsConstructor
@RequestMapping("/series")
public class SeriesController {

    private final ISeriesService seriesService;

    @Operation(summary = "获取全部系列（含文章数）")
    @PostMapping("/list")
    public Result<List<SeriesVO>> getSeriesList() {
        return Result.ok(seriesService.getFrontendSeries());
    }

    @Operation(summary = "获取系列详情与有序文章列表")
    @PostMapping("/detail")
    public Result<SeriesDetailVO> getSeriesDetail(@Valid @RequestBody SeriesDetailDTO dto) {
        return Result.ok(seriesService.getSeriesDetail(dto.getId()));
    }
}
