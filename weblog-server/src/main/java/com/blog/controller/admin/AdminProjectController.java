package com.blog.controller.admin;

import com.blog.dto.IdDeleteDTO;
import com.blog.dto.ProjectPageDTO;
import com.blog.dto.ProjectSaveDTO;
import com.blog.result.PageResult;
import com.blog.result.Result;
import com.blog.service.IProjectService;
import com.blog.vo.ProjectVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台星图项目接口", description = "用于星图项目的后台增改删查")
@RequiredArgsConstructor
@RestController
@RequestMapping("/admin/project")
public class AdminProjectController {

    private final IProjectService projectService;

    @Operation(summary = "分页查询项目")
    @PostMapping("/list")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PageResult<ProjectVO>> getProjectList(@Valid @RequestBody ProjectPageDTO dto) {
        return Result.page(projectService.pageProjects(dto));
    }

    @Operation(summary = "新增或更新项目")
    @PostMapping("/save")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Long> saveProject(@Valid @RequestBody ProjectSaveDTO dto) {
        return Result.ok(projectService.saveProject(dto));
    }

    @Operation(summary = "逻辑删除项目")
    @PostMapping("/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteProject(@Valid @RequestBody IdDeleteDTO dto) {
        projectService.deleteProject(dto.getId());
        return Result.ok();
    }
}
