package com.blog.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.blog.dto.ProjectPageDTO;
import com.blog.dto.ProjectSaveDTO;
import com.blog.vo.ProjectVO;

import java.util.List;

public interface IProjectService {
    /** 前台项目列表：sort ASC, id DESC */
    List<ProjectVO> getFrontendProjects();

    /** 后台项目分页 */
    IPage<ProjectVO> pageProjects(ProjectPageDTO dto);

    /** 新增或更新，返回主键 */
    Long saveProject(ProjectSaveDTO dto);

    /** 逻辑删除 */
    void deleteProject(Long id);
}
