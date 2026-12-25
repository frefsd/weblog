package com.blog.vo;

import lombok.Data;

import java.util.List;

/** 前台搜索体验元数据（热门词 / 年份 / 分类） */
@Data
public class SearchMetaVO {
    /** 基于真实文章标题/描述提取的热门词（最多 8 个，数据不足返回空列表） */
    private List<String> hotKeywords;
    /** 未删除文章的年份，降序去重 */
    private List<Integer> years;
    /** 未删除分类及 ID/名称 */
    private List<CategorySimpleVO> categories;
}
