package com.blog.ai.tool;

import com.blog.ai.vo.ChatSourceVO;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 单次对话请求的工具命中来源收集器。
 *
 * <p>通过 {@code ToolContext} 传递给 {@code @Tool} 方法，线程封闭，不跨请求共享。</p>
 */
public class SourceCollector {

    private final Map<Long, ChatSourceVO> byArticleId = new LinkedHashMap<>();

    public void add(ChatSourceVO source) {
        if (source == null || source.getArticleId() == null) {
            return;
        }
        byArticleId.putIfAbsent(source.getArticleId(), source);
    }

    public List<ChatSourceVO> sources() {
        return new ArrayList<>(byArticleId.values());
    }
}
