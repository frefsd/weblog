package com.blog.ai.tool;

import com.blog.ai.vo.ChatSourceVO;

import java.util.List;
import java.util.Map;

/**
 * 博客数据提供者接口。
 *
 * <p>由 {@code weblog-server} 注入实现，直接复用其 Service/Mapper 查询真实业务数据；
 * {@code weblog-ai} 只依赖此接口，避免模块循环依赖。</p>
 */
public interface BlogDataProvider {

    /** 按关键词检索已发布文章（标题或摘要模糊匹配） */
    List<Map<String, Object>> searchArticles(String keyword, int limit);

    /** 根据文章 ID 获取标题与正文（含 Markdown 正文） */
    Map<String, Object> getArticleDetail(Long articleId);

    /** 列出所有分类及文章数 */
    List<Map<String, Object>> listCategories();

    /** 列出所有标签及文章数 */
    List<Map<String, Object>> listTags();

    /** 获取博客名称、作者、简介等设置 */
    Map<String, Object> getBlogSetting();

    /** 获取星图项目列表（名称、简介、技术栈、状态、GitHub） */
    List<Map<String, Object>> getProjects();

    /** 获取最近 Now 观测日志（类别、内容、时间） */
    List<Map<String, Object>> getRecentUpdates();

    /** 获取系列专栏大纲（系列名、简介、文章数、文章标题与顺序） */
    List<Map<String, Object>> getSeriesOutline();

    /**
     * 记录一次工具调用命中的文章来源，供末尾 {@code ___META___.sources} 使用。
     * 工具方法通过 {@code ToolContext} 传入本次请求绑定的来源收集器。
     */
    void recordSource(ChatSourceVO source, Map<String, Object> toolContext);

    /** 构造单次请求独立的来源收集器 */
    default SourceCollector newSourceCollector() {
        return new SourceCollector();
    }

    /** 从 ToolContext 中取出来源收集器 */
    default SourceCollector getSourceCollector(Map<String, Object> toolContext) {
        if (toolContext == null) {
            return null;
        }
        Object collector = toolContext.get(BlogTools.SOURCE_COLLECTOR_KEY);
        return collector instanceof SourceCollector sc ? sc : null;
    }
}
