package com.blog.controller.frontend;

import com.blog.result.Result;
import com.blog.service.IProjectService;
import com.blog.vo.ProjectVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "前台星图项目接口", description = "用于前台项目作品展示")
@RestController
@RequiredArgsConstructor
@RequestMapping("/project")
public class ProjectController {

    private final IProjectService projectService;

    @Operation(summary = "获取项目列表")
    @PostMapping("/list")
    public Result<List<ProjectVO>> getProjects() {
        return Result.ok(projectService.getFrontendProjects());
    }
}
