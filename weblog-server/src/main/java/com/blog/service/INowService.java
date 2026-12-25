package com.blog.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.blog.dto.NowPageDTO;
import com.blog.dto.NowSaveDTO;
import com.blog.vo.NowVO;

import java.util.List;

public interface INowService {
    /** 前台最近 20 条观测日志：create_time DESC */
    List<NowVO> getRecentEntries();

    /** 后台分页 */
    IPage<NowVO> pageEntries(NowPageDTO dto);

    /** 新增或更新，返回主键 */
    Long saveEntry(NowSaveDTO dto);

    /** 逻辑删除 */
    void deleteEntry(Long id);
}
