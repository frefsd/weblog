package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.NowEntry;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface NowEntryMapper extends BaseMapper<NowEntry> {
}
