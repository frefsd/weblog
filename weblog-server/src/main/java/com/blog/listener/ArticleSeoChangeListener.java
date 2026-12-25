package com.blog.listener;

import com.blog.event.ArticleChangeEvent;
import com.blog.event.SeoRebuildRequestedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 文章变更 → SEO 预渲染自动重建触发器。
 *
 * <p>只发 {@link SeoRebuildRequestedEvent}，由 {@code SeoRebuildService} 在防抖窗口后
 * 执行部署方配置的重建脚本，保证文章发布/更新/删除后前端静态页面与 sitemap 不回归。</p>
 *
 * <p>用 {@code AFTER_COMMIT} 保证只有数据库事务真正提交后才触发构建；
 * 不用 {@code @Async}，发事件本身没有 IO，SEO 重建在独立线程池执行，不会阻塞发布接口。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ArticleSeoChangeListener {

    private final ApplicationEventPublisher eventPublisher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleArticleChange(ArticleChangeEvent event) {
        log.info("文章变更触发 SEO 重建请求: articleId={}, type={}", event.getArticleId(), event.getType());
        eventPublisher.publishEvent(new SeoRebuildRequestedEvent(
                "文章变更: " + event.getType() + " id=" + event.getArticleId()));
    }
}
