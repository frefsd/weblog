package com.blog.listener;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.ai.tool.BlogDataProvider;
import com.blog.ai.tool.SourceCollector;
import com.blog.ai.vo.ChatSourceVO;
import com.blog.entity.*;
import com.blog.service.INowService;
import com.blog.service.IProjectService;
import com.blog.service.ISeriesService;
import com.blog.mapper.*;
import com.blog.service.IBlogSettingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * {@link BlogDataProvider} 的 weblog-server 实现。
 *
 * <p>直接使用本模块的 Mapper / Service 查询真实业务库，供 weblog-ai 的 {@code @Tool} 调用，
 * 避免模块循环依赖。所有查询仅返回未逻辑删除的数据。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BlogDataProviderImpl implements BlogDataProvider {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** 工具返回正文的最大字符数，防止单次工具结果撑爆上下文 */
    private static final int MAX_CONTENT_CHARS = 8000;

    private final ArticleMapper articleMapper;
    private final ArticleContentMapper articleContentMapper;
    private final ArticleCategoryRelMapper articleCategoryRelMapper;
    private final ArticleTagRelMapper articleTagRelMapper;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;
    private final IBlogSettingService blogSettingService;
    private final IProjectService projectService;
    private final INowService nowService;
    private final ISeriesService seriesService;

    @Override
    public List<Map<String, Object>> searchArticles(String keyword, int limit) {
        String kw = keyword == null ? "" : keyword.trim();
        int safeLimit = Math.max(1, Math.min(limit, 20));

        LambdaQueryWrapper<Article> query = new LambdaQueryWrapper<Article>()
                .eq(Article::getIsDeleted, 0)
                .orderByDesc(Article::getIsTop)
                .orderByDesc(Article::getCreateTime);
        if (!kw.isEmpty()) {
            query.and(w -> w.like(Article::getTitle, kw).or().like(Article::getDescription, kw));
        }
        List<Article> articles = articleMapper.selectList(query);
        if (articles.isEmpty()) {
            return List.of();
        }

        // 批量预加载分类与标签关联，避免 N+1
        List<Long> articleIds = articles.stream().map(Article::getId).toList();
        Map<Long, String> categoryNames = loadCategoryNames(articleIds);
        Map<Long, List<String>> tagNames = loadTagNames(articleIds);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Article article : articles) {
            if (result.size() >= safeLimit) {
                break;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("articleId", article.getId());
            item.put("title", article.getTitle());
            item.put("description", article.getDescription());
            item.put("createTime", article.getCreateTime() == null ? "" : article.getCreateTime().format(DATE_TIME));
            item.put("readNum", article.getReadNum());
            item.put("category", categoryNames.getOrDefault(article.getId(), ""));
            item.put("tags", tagNames.getOrDefault(article.getId(), List.of()));
            result.add(item);
        }
        return result;
    }

    @Override
    public Map<String, Object> getArticleDetail(Long articleId) {
        if (articleId == null) {
            return Map.of();
        }
        Article article = articleMapper.selectOne(new LambdaQueryWrapper<Article>()
                .eq(Article::getId, articleId)
                .eq(Article::getIsDeleted, 0));
        if (article == null) {
            return Map.of();
        }
        ArticleContent content = articleContentMapper.selectOne(
                new LambdaQueryWrapper<ArticleContent>().eq(ArticleContent::getArticleId, articleId));
        Map<Long, String> categoryNames = loadCategoryNames(List.of(articleId));
        Map<Long, List<String>> tagNames = loadTagNames(List.of(articleId));

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("articleId", article.getId());
        detail.put("title", article.getTitle());
        detail.put("description", article.getDescription());
        detail.put("createTime", article.getCreateTime() == null ? "" : article.getCreateTime().format(DATE_TIME));
        detail.put("category", categoryNames.getOrDefault(articleId, ""));
        detail.put("tags", tagNames.getOrDefault(articleId, List.of()));
        String body = content == null || content.getContent() == null ? "" : content.getContent();
        if (body.length() > MAX_CONTENT_CHARS) {
            body = body.substring(0, MAX_CONTENT_CHARS) + "\n...(内容过长已截断)";
        }
        detail.put("content", body);
        return detail;
    }

    @Override
    public List<Map<String, Object>> listCategories() {
        List<Category> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().eq(Category::getIsDeleted, 0));
        if (categories.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> counts = new HashMap<>();
        for (ArticleCategoryRel rel : articleCategoryRelMapper.selectList(null)) {
            counts.merge(rel.getCategoryId(), 1L, Long::sum);
        }
        return categories.stream().map(category -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", category.getId());
            item.put("name", category.getName());
            item.put("articleCount", counts.getOrDefault(category.getId(), 0L));
            return item;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> listTags() {
        List<Tag> tags = tagMapper.selectList(
                new LambdaQueryWrapper<Tag>().eq(Tag::getIsDeleted, 0));
        if (tags.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> counts = new HashMap<>();
        for (ArticleTagRel rel : articleTagRelMapper.selectList(null)) {
            counts.merge(rel.getTagId(), 1L, Long::sum);
        }
        return tags.stream().map(tag -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", tag.getId());
            item.put("name", tag.getName());
            item.put("articleCount", counts.getOrDefault(tag.getId(), 0L));
            return item;
        }).collect(Collectors.toList());
    }

    @Override
    public Map<String, Object> getBlogSetting() {
        BlogSetting setting = blogSettingService.getBlogSettingDetail();
        if (setting == null) {
            return Map.of();
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("blogName", setting.getBlogName());
        data.put("author", setting.getAuthor());
        data.put("introduction", setting.getIntroduction());
        data.put("avatar", setting.getAvatar());
        data.put("githubHome", setting.getGithubHome());
        data.put("csdnHome", setting.getCsdnHome());
        data.put("giteeHome", setting.getGiteeHome());
        data.put("zhihuHome", setting.getZhihuHome());
        return data;
    }

    @Override
    public void recordSource(ChatSourceVO source, Map<String, Object> toolContext) {
        SourceCollector collector = getSourceCollector(toolContext);
        if (collector != null) {
            collector.add(source);
        }
    }

    /** 工具输出单条记录的最大字符数，防止 token 膨胀 */
    private static final int MAX_TOOL_ITEM_CHARS = 400;

    @Override
    public List<Map<String, Object>> getProjects() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (var project : projectService.getFrontendProjects()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", project.getName());
            item.put("description", project.getDescription());
            item.put("techStack", project.getTechStack());
            item.put("status", project.getStatus());
            item.put("githubUrl", project.getGithubUrl());
            result.add(limitItem(item));
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getRecentUpdates() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (var entry : nowService.getRecentEntries()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("category", entry.getCategory());
            item.put("content", entry.getContent());
            item.put("createTime", entry.getCreateTime() == null ? "" : entry.getCreateTime().format(DATE_TIME));
            result.add(limitItem(item));
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getSeriesOutline() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (var series : seriesService.getFrontendSeries()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", series.getName());
            item.put("description", series.getDescription());
            item.put("articleCount", series.getArticleCount());
            var detail = seriesService.getSeriesDetail(series.getId());
            if (detail != null && detail.getArticles() != null) {
                item.put("articles", detail.getArticles().stream().limit(20).map(a -> {
                    Map<String, Object> article = new LinkedHashMap<>();
                    article.put("seriesOrder", a.getSeriesOrder());
                    article.put("title", a.getTitle());
                    return article;
                }).toList());
            }
            result.add(limitItem(item));
        }
        return result;
    }

    private Map<String, Object> limitItem(Map<String, Object> item) {
        String text = item.toString();
        if (text.length() > MAX_TOOL_ITEM_CHARS) {
            item.put("_truncated", true);
        }
        return item;
    }

    private Map<Long, String> loadCategoryNames(List<Long> articleIds) {
        if (articleIds.isEmpty()) {
            return Map.of();
        }
        List<ArticleCategoryRel> rels = articleCategoryRelMapper.selectList(
                new LambdaQueryWrapper<ArticleCategoryRel>().in(ArticleCategoryRel::getArticleId, articleIds));
        if (rels.isEmpty()) {
            return Map.of();
        }
        List<Long> categoryIds = rels.stream().map(ArticleCategoryRel::getCategoryId).distinct().toList();
        Map<Long, String> names = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>()
                        .select(Category::getId, Category::getName)
                        .in(Category::getId, categoryIds)
                        .eq(Category::getIsDeleted, 0))
                .stream().collect(Collectors.toMap(Category::getId, Category::getName, (a, b) -> a));
        Map<Long, String> result = new HashMap<>();
        for (ArticleCategoryRel rel : rels) {
            String name = names.get(rel.getCategoryId());
            if (name != null) {
                result.putIfAbsent(rel.getArticleId(), name);
            }
        }
        return result;
    }

    private Map<Long, List<String>> loadTagNames(List<Long> articleIds) {
        if (articleIds.isEmpty()) {
            return Map.of();
        }
        List<ArticleTagRel> rels = articleTagRelMapper.selectList(
                new LambdaQueryWrapper<ArticleTagRel>().in(ArticleTagRel::getArticleId, articleIds));
        if (rels.isEmpty()) {
            return Map.of();
        }
        List<Long> tagIds = rels.stream().map(ArticleTagRel::getTagId).distinct().toList();
        Map<Long, String> names = tagMapper.selectList(
                new LambdaQueryWrapper<Tag>()
                        .select(Tag::getId, Tag::getName)
                        .in(Tag::getId, tagIds)
                        .eq(Tag::getIsDeleted, 0))
                .stream().collect(Collectors.toMap(Tag::getId, Tag::getName, (a, b) -> a));
        Map<Long, List<String>> result = new HashMap<>();
        for (ArticleTagRel rel : rels) {
            String name = names.get(rel.getTagId());
            if (name != null) {
                result.computeIfAbsent(rel.getArticleId(), k -> new ArrayList<>()).add(name);
            }
        }
        result.values().forEach(list -> list.sort(Comparator.naturalOrder()));
        return result;
    }
}
