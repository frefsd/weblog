package com.blog.controller.admin;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.blog.dto.*;
import com.blog.entity.Article;
import com.blog.result.PageResult;
import com.blog.result.Result;
import com.blog.service.IArticleService;
import com.blog.service.ISeriesService;
import com.blog.vo.ArticleDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台文章相关接口", description = "用于文章的修改和查看详情")
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/admin/article")
public class AdminArticleController {

    //依赖注入
    private final IArticleService articleService;
    private final ISeriesService seriesService;

    /**
     * 获取文章详情
     */
    @Operation(summary = "获取文章详情")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/detail")
    public Result<ArticleDetailVO> getArticleDetailForAdmin(@Valid @RequestBody ArticleDetailDTO query) {
        ArticleDetailVO detail = articleService.getArticleDetailForAdmin(query);
        return Result.ok(detail);
    }

    /**
     * 发布文章
     *
     * @param dto
     * @return
     */
    @Operation(summary = "发布文章")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/publish")
    public Result<Void> publishArticle(@Valid @RequestBody ArticlePublishDTO dto) {
        articleService.publishArticle(dto);
        return Result.ok();
    }

    /**
     * 文章分页查询
     *
     * @param query
     * @return
     */
    @Operation(summary = "分页查询")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/list")
    public Result<PageResult<Article>> getArticlePageList(@Valid @RequestBody ArticlePageDTO query) {
        IPage<Article> page = articleService.getArticlePageList(query);
        return Result.page(page);
    }

    /**
     * 删除文章
     *
     * @param dto
     * @return
     */
    @Operation(summary = "删除文章")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/delete")
    public Result<Void> deleteArticle(@Valid @RequestBody ArticleDeleteDTO dto) {
        articleService.deleteArticle(dto);
        return Result.ok();
    }

    /**
     * 修改文章详情
     *
     * @param dto
     * @return
     */
    @Operation(summary = "修改文章详情")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/update")
    public Result<Void> updateArticle(@Valid @RequestBody ArticleUpdateDTO dto) {
        articleService.updateArticle(dto);
        return Result.ok();
    }

    /**
     * 切换文章置顶状态
     */
    @Operation(summary = "切换文章置顶状态")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/top")
    public Result<Void> toggleArticleTop(@Valid @RequestBody ArticleTopDTO dto) {
        articleService.toggleArticleTop(dto.getArticleId());
        return Result.ok();
    }

    /**
     * 设置文章所属系列与顺序（独立端点，不影响现有发布/更新 DTO）
     */
    @Operation(summary = "设置文章所属系列与顺序")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/series")
    public Result<Void> setArticleSeries(@Valid @RequestBody ArticleSeriesDTO dto) {
        seriesService.setArticleSeries(dto);
        return Result.ok();
    }
}
