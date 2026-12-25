package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.entity.Article;
import com.blog.entity.ArticleCategoryRel;
import com.blog.entity.Category;
import com.blog.mapper.ArticleCategoryRelMapper;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.CategoryMapper;
import com.blog.service.ISearchMetaService;
import com.blog.vo.CategorySimpleVO;
import com.blog.vo.SearchMetaVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 搜索元数据：全部来自真实文章与分类表，不硬编码热门词。
 * 中文热门词按常见技术术语词典匹配真实标题/摘要出现频次；英文词按单词分词统计。
 */
@Service
@RequiredArgsConstructor
public class SearchMetaServiceImpl implements ISearchMetaService {

    private static final int MAX_HOT_KEYWORDS = 8;
    /** 中文技术词候选词典，仅用于从真实文章文本中识别高频词，绝不凭空输出未出现的词 */
    private static final List<String> CN_TERMS = List.of(
            "Spring Boot", "Spring AI", "DeepSeek", "MySQL", "Redis", "Java", "Vue", "Docker",
            "Linux", "Nginx", "索引", "事务", "缓存", "并发", "多线程", "JVM", "垃圾回收",
            "设计模式", "微服务", "分布式", "消息队列", "算法", "数据结构", "网络", "HTTP",
            "安全", "权限", "认证", "JWT", "OAuth", "正则表达式", "枚举", "反射", "注解",
            "泛型", "Lambda", "流式", "工具调用", "预渲染", "SEO", "监控", "告警", "日志",
            "前端", "后端", "数据库", "框架", "部署", "优化", "入门", "详解", "实战", "踩坑"
    );
    private static final Pattern EN_WORD = Pattern.compile("[A-Za-z][A-Za-z0-9+#.-]{1,19}");
    /** 过滤常见英文停用词 */
    private static final java.util.Set<String> STOP_WORDS = java.util.Set.of(
            "the", "and", "for", "with", "from", "this", "that", "you", "are", "not", "but",
            "can", "how", "what", "why", "when", "your", "our", "its", "into", "about", "using"
    );

    private final ArticleMapper articleMapper;
    private final ArticleCategoryRelMapper articleCategoryRelMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public SearchMetaVO getSearchMeta() {
        SearchMetaVO vo = new SearchMetaVO();
        List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .select(Article::getId, Article::getTitle, Article::getDescription, Article::getCreateTime)
                .eq(Article::getIsDeleted, 0));

        // 年份降序去重
        List<Integer> years = articles.stream()
                .filter(a -> a.getCreateTime() != null)
                .map(a -> a.getCreateTime().getYear())
                .distinct()
                .sorted(Comparator.reverseOrder())
                .collect(Collectors.toList());
        vo.setYears(years);

        // 分类列表（与 /category/list 同源）
        List<Category> categories = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(Category::getIsDeleted, 0)
                .orderByDesc(Category::getCreateTime));
        vo.setCategories(categories.stream().map(c -> {
            CategorySimpleVO item = new CategorySimpleVO();
            item.setId(c.getId());
            item.setName(c.getName());
            return item;
        }).collect(Collectors.toList()));

        // 热门词：从真实文章标题/描述中统计，标题权重 2，描述权重 1
        vo.setHotKeywords(extractHotKeywords(articles));
        return vo;
    }

    private List<String> extractHotKeywords(List<Article> articles) {
        if (articles.isEmpty()) {
            return List.of();
        }
        Map<String, Integer> scores = new LinkedHashMap<>();
        for (Article article : articles) {
            String title = article.getTitle() == null ? "" : article.getTitle();
            String desc = article.getDescription() == null ? "" : article.getDescription();
            String text = title + " " + desc;

            for (String term : CN_TERMS) {
                if (containsIgnoreCase(text, term)) {
                    int weight = (containsIgnoreCase(title, term) ? 2 : 0)
                            + (containsIgnoreCase(desc, term) ? 1 : 0);
                    scores.merge(term, weight, Integer::sum);
                }
            }
            var matcher = EN_WORD.matcher(text);
            while (matcher.find()) {
                String word = matcher.group();
                String lower = word.toLowerCase(Locale.ROOT);
                if (STOP_WORDS.contains(lower) || lower.length() < 2) {
                    continue;
                }
                // 统一英文词大小写，优先展示词典中的标准写法
                String canonical = CN_TERMS.stream()
                        .filter(t -> t.equalsIgnoreCase(word))
                        .findFirst().orElse(lower);
                scores.merge(canonical, 1, Integer::sum);
            }
        }
        // 至少在 1 篇文章中出现且得分>=2，避免偶然单篇生僻词占据热门位
        return scores.entrySet().stream()
                .filter(e -> e.getValue() >= 2)
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(MAX_HOT_KEYWORDS)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    private boolean containsIgnoreCase(String source, String target) {
        return source.toLowerCase(Locale.ROOT).contains(target.toLowerCase(Locale.ROOT));
    }
}
