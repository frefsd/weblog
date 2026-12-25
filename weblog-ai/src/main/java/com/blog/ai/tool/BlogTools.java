package com.blog.ai.tool;

import com.blog.ai.vo.ChatSourceVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 小智的 Tool Calling 工具集：所有博客数据都通过真实数据库查询获得，不做向量检索。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BlogTools {

    /** ToolContext 中保存本次请求来源收集器的键 */
    public static final String SOURCE_COLLECTOR_KEY = "sourceCollector";

    private final BlogDataProvider blogDataProvider;

    @Tool(description = "按关键词搜索博客中已发布的文章，返回文章 ID、标题、摘要、发布时间、分类、标签。用户询问某主题或文章时优先调用。")
    public List<Map<String, Object>> searchArticles(
            @ToolParam(description = "搜索关键词，如文章标题或内容主题") String keyword,
            @ToolParam(description = "最多返回的文章数量，建议 3~10") int limit,
            ToolContext toolContext) {
        int safeLimit = Math.max(1, Math.min(limit, 20));
        List<Map<String, Object>> articles = blogDataProvider.searchArticles(keyword, safeLimit);
        for (Map<String, Object> article : articles) {
            recordSource(article, toolContext);
        }
        return articles;
    }

    @Tool(description = "根据文章 ID 获取指定文章的完整信息，包括标题、摘要与 Markdown 正文。需要回答文章具体内容时调用。")
    public Map<String, Object> getArticleDetail(
            @ToolParam(description = "文章 ID（来自 searchArticles）") Long articleId,
            ToolContext toolContext) {
        Map<String, Object> article = blogDataProvider.getArticleDetail(articleId);
        if (article != null && !article.isEmpty()) {
            recordSource(article, toolContext);
        }
        return article != null && !article.isEmpty() ? article : Map.of("error", "未找到该文章或文章已删除");
    }

    @Tool(description = "列出博客所有分类及每个分类下的文章数量。")
    public List<Map<String, Object>> listCategories() {
        return blogDataProvider.listCategories();
    }

    @Tool(description = "列出博客所有标签及每个标签下的文章数量。")
    public List<Map<String, Object>> listTags() {
        return blogDataProvider.listTags();
    }

    @Tool(description = "获取博客设置，如博客名称、作者、简介、社交链接。")
    public Map<String, Object> getBlogSetting() {
        return blogDataProvider.getBlogSetting();
    }

    @Tool(description = "获取博主公开的星图项目/作品列表，包含名称、简介、技术栈、开发状态与 GitHub 链接。仅用于回答项目相关问题，不得编造未列出的项目。")
    public String getProjects() {
        return formatToolResult(blogDataProvider.getProjects(), 3000, "暂无公开项目");
    }

    @Tool(description = "获取博主最近的 Now 观测日志（近期在读、在折腾、踩坑短动态）。仅用于回答博主近期动态，不得编造未记录的内容。")
    public String getRecentUpdates() {
        return formatToolResult(blogDataProvider.getRecentUpdates(), 3000, "暂无近期观测日志");
    }

    @Tool(description = "获取博客系列专栏大纲，包含系列名称、简介、文章数与按学习路径排序的文章标题/序号。仅用于回答学习路径或系列规划，不得编造未列出的系列。")
    public String getSeriesOutline() {
        return formatToolResult(blogDataProvider.getSeriesOutline(), 4000, "暂无系列专栏");
    }

    /** 截断工具输出，避免长文本撑爆模型上下文 */
    private String formatToolResult(List<Map<String, Object>> data, int maxChars, String emptyText) {
        if (data == null || data.isEmpty()) {
            return emptyText;
        }
        String text = data.stream()
                .map(item -> item == null ? "" : item.toString())
                .collect(java.util.stream.Collectors.joining("\n"));
        if (text.length() > maxChars) {
            return text.substring(0, maxChars) + "\n...(结果过长已截断)";
        }
        return text;
    }

    private void recordSource(Map<String, Object> article, ToolContext toolContext) {
        Object id = article.get("articleId");
        Object title = article.get("title");
        Object snippet = article.get("description");
        if (id == null || title == null) {
            return;
        }
        try {
            Long articleId = id instanceof Number n ? n.longValue() : Long.valueOf(String.valueOf(id));
            String snippetText = snippet == null ? "" : String.valueOf(snippet);
            if (snippetText.length() > 100) {
                snippetText = snippetText.substring(0, 100) + "...";
            }
            blogDataProvider.recordSource(new ChatSourceVO(articleId, String.valueOf(title), snippetText),
                    toolContext == null ? Map.of() : toolContext.getContext());
        } catch (Exception e) {
            log.warn("记录文章来源失败: articleId={}", id, e);
        }
    }
}
