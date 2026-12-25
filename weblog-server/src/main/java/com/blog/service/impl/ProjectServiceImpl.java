package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.blog.dto.ProjectPageDTO;
import com.blog.dto.ProjectSaveDTO;
import com.blog.entity.Project;
import com.blog.exception.BusinessException;
import com.blog.mapper.ProjectMapper;
import com.blog.service.IProjectService;
import com.blog.vo.ProjectVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectServiceImpl extends ServiceImpl<ProjectMapper, Project> implements IProjectService {

    /** 允许的项目状态，防止后台写入非法枚举值 */
    private static final Set<String> VALID_STATUS = Set.of("developing", "maintained", "completed", "archived");

    @Override
    public List<ProjectVO> getFrontendProjects() {
        List<Project> projects = this.list(new LambdaQueryWrapper<Project>()
                .eq(Project::getIsDeleted, 0)
                .orderByAsc(Project::getSortOrder)
                .orderByDesc(Project::getId));
        return projects.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public IPage<ProjectVO> pageProjects(ProjectPageDTO dto) {
        String name = dto.getName();
        String status = dto.getStatus();
        LambdaQueryWrapper<Project> query = new LambdaQueryWrapper<Project>()
                .eq(Project::getIsDeleted, 0)
                .orderByAsc(Project::getSortOrder)
                .orderByDesc(Project::getId);
        if (name != null && !name.trim().isEmpty()) {
            query.like(Project::getName, name.trim());
        }
        if (status != null && !status.trim().isEmpty()) {
            query.eq(Project::getStatus, status.trim());
        }
        IPage<Project> page = this.page(new Page<>(dto.getCurrent(), dto.getSize()), query);
        Page<ProjectVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(page.getRecords().stream().map(this::toVO).collect(Collectors.toList()));
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveProject(ProjectSaveDTO dto) {
        String name = dto.getName() == null ? "" : dto.getName().trim();
        if (name.isEmpty()) {
            throw new BusinessException("项目名称不能为空");
        }
        String status = dto.getStatus() == null || dto.getStatus().trim().isEmpty()
                ? "developing" : dto.getStatus().trim();
        if (!VALID_STATUS.contains(status)) {
            throw new BusinessException("项目状态不合法，仅允许 developing/maintained/completed/archived");
        }
        String techStack = serializeTechStack(dto.getTechStack());
        LocalDateTime now = LocalDateTime.now();

        Project project;
        if (dto.getId() == null) {
            project = new Project();
            project.setIsDeleted(0);
            project.setCreateTime(now);
        } else {
            project = this.getById(dto.getId());
            if (project == null || (project.getIsDeleted() != null && project.getIsDeleted() == 1)) {
                throw new BusinessException("项目不存在");
            }
        }
        project.setName(name);
        project.setDescription(dto.getDescription() == null ? "" : dto.getDescription().trim());
        project.setTechStack(techStack);
        project.setStatus(status);
        project.setGithubUrl(trimToEmpty(dto.getGithubUrl()));
        project.setCoverUrl(trimToEmpty(dto.getCover()));
        project.setSortOrder(dto.getSort() == null ? 0 : dto.getSort());
        project.setUpdateTime(now);

        if (dto.getId() == null) {
            this.save(project);
        } else {
            this.updateById(project);
        }
        return project.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteProject(Long id) {
        Project exist = this.getById(id);
        if (exist == null || (exist.getIsDeleted() != null && exist.getIsDeleted() == 1)) {
            throw new BusinessException("项目不存在");
        }
        Project update = new Project();
        update.setId(id);
        update.setIsDeleted(1);
        update.setUpdateTime(LocalDateTime.now());
        this.updateById(update);
    }

    private ProjectVO toVO(Project project) {
        ProjectVO vo = new ProjectVO();
        vo.setId(project.getId());
        vo.setName(project.getName());
        vo.setDescription(project.getDescription());
        vo.setTechStack(parseTechStack(project.getTechStack()));
        vo.setStatus(project.getStatus());
        vo.setGithubUrl(project.getGithubUrl());
        vo.setCover(project.getCoverUrl());
        vo.setSort(project.getSortOrder());
        vo.setCreateTime(project.getCreateTime());
        return vo;
    }

    private String serializeTechStack(List<String> techStack) {
        if (techStack == null || techStack.isEmpty()) {
            return "";
        }
        return techStack.stream()
                .filter(s -> s != null && !s.trim().isEmpty())
                .map(String::trim)
                .distinct()
                .collect(Collectors.joining(","));
    }

    private List<String> parseTechStack(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    private String trimToEmpty(String s) {
        return s == null ? "" : s.trim();
    }
}
