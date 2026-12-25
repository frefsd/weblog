package com.blog.event;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 文章发布/更新/删除事件（事务提交后发布，供 SEO 自动重建等跨模块监听使用）。
 *
 * <p>放在 common 模块，避免 weblog-server 与 weblog-ai 互相依赖。</p>
 */
@Data
@AllArgsConstructor
public class ArticleChangeEvent {
    private Long articleId;
    private String title;
    private String content;
    private ChangeType type;

    public enum ChangeType {
        CREATED, UPDATED, DELETED
    }
}
