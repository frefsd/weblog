package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.blog.dto.NowPageDTO;
import com.blog.dto.NowSaveDTO;
import com.blog.entity.NowEntry;
import com.blog.exception.BusinessException;
import com.blog.mapper.NowEntryMapper;
import com.blog.service.INowService;
import com.blog.vo.NowVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NowServiceImpl extends ServiceImpl<NowEntryMapper, NowEntry> implements INowService {

    private static final int FRONTEND_LIMIT = 20;

    @Override
    public List<NowVO> getRecentEntries() {
        Page<NowEntry> page = new Page<>(1, FRONTEND_LIMIT);
        IPage<NowEntry> result = this.page(page, new LambdaQueryWrapper<NowEntry>()
                .eq(NowEntry::getIsDeleted, 0)
                .orderByDesc(NowEntry::getCreateTime)
                .orderByDesc(NowEntry::getId));
        return result.getRecords().stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public IPage<NowVO> pageEntries(NowPageDTO dto) {
        String category = dto.getCategory();
        LambdaQueryWrapper<NowEntry> query = new LambdaQueryWrapper<NowEntry>()
                .eq(NowEntry::getIsDeleted, 0)
                .orderByDesc(NowEntry::getCreateTime)
                .orderByDesc(NowEntry::getId);
        if (category != null && !category.trim().isEmpty()) {
            query.eq(NowEntry::getCategory, category.trim());
        }
        IPage<NowEntry> page = this.page(new Page<>(dto.getCurrent(), dto.getSize()), query);
        Page<NowVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(page.getRecords().stream().map(this::toVO).collect(Collectors.toList()));
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveEntry(NowSaveDTO dto) {
        String content = dto.getContent() == null ? "" : dto.getContent().trim();
        if (content.isEmpty()) {
            throw new BusinessException("日志内容不能为空");
        }
        String category = dto.getCategory() == null || dto.getCategory().trim().isEmpty()
                ? "随笔" : dto.getCategory().trim();
        LocalDateTime now = LocalDateTime.now();

        NowEntry entry;
        if (dto.getId() == null) {
            entry = new NowEntry();
            entry.setIsDeleted(0);
            entry.setCreateTime(now);
        } else {
            entry = this.getById(dto.getId());
            if (entry == null || (entry.getIsDeleted() != null && entry.getIsDeleted() == 1)) {
                throw new BusinessException("观测日志不存在");
            }
        }
        entry.setCategory(category);
        entry.setContent(content);
        entry.setUpdateTime(now);

        if (dto.getId() == null) {
            this.save(entry);
        } else {
            this.updateById(entry);
        }
        return entry.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteEntry(Long id) {
        NowEntry exist = this.getById(id);
        if (exist == null || (exist.getIsDeleted() != null && exist.getIsDeleted() == 1)) {
            throw new BusinessException("观测日志不存在");
        }
        NowEntry update = new NowEntry();
        update.setId(id);
        update.setIsDeleted(1);
        update.setUpdateTime(LocalDateTime.now());
        this.updateById(update);
    }

    private NowVO toVO(NowEntry entry) {
        NowVO vo = new NowVO();
        vo.setId(entry.getId());
        vo.setCategory(entry.getCategory());
        vo.setContent(entry.getContent());
        vo.setCreateTime(entry.getCreateTime());
        return vo;
    }
}
